package web.gestaoteatro.inscricao.controller;

import java.time.Clock;
import java.time.LocalDateTime;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import web.gestaoteatro.common.enums.SituacaoInscricao;
import web.gestaoteatro.common.exception.RegraNegocioException;
import web.gestaoteatro.core.web.pagination.PageWrapper;
import web.gestaoteatro.inscricao.dto.AlteracaoInscricaoForm;
import web.gestaoteatro.inscricao.dto.InscricaoForm;
import web.gestaoteatro.inscricao.service.InscricaoService;
import web.gestaoteatro.sessao.service.SessaoService;

@Controller
public class InscricaoController {
    private final InscricaoService service;
    private final SessaoService sessoes;
    private final Clock relogio;

    public InscricaoController(InscricaoService service, SessaoService sessoes, Clock relogio) {
        this.service = service;
        this.sessoes = sessoes;
        this.relogio = relogio;
    }

    @InitBinder("inscricaoForm")
    void formularioReserva(WebDataBinder binder) { binder.setAllowedFields("codigoEspectador"); }
    @InitBinder("alteracaoInscricaoForm")
    void formularioAlteracao(WebDataBinder binder) { binder.setAllowedFields("versao"); }

    @GetMapping("/minhas-inscricoes")
    public String minhas(@RequestParam(defaultValue = "0") int pagina, Model model, HttpServletRequest request) {
        model.addAttribute("pagina", new PageWrapper<>(service.minhasInscricoes(request.getRemoteUser(), pagina), request));
        return "inscricoes/minhas";
    }

    @PostMapping("/minhas-inscricoes/{codigoSessao}")
    public String inscreverSe(@PathVariable Long codigoSessao, HttpServletRequest request, RedirectAttributes redirect) {
        try {
            service.inscreverSe(codigoSessao, request.getRemoteUser());
            redirect.addFlashAttribute("sucesso", "Vaga reservada. Aguarde a confirmação da equipe.");
            return "redirect:/minhas-inscricoes";
        } catch (RegraNegocioException ex) {
            redirect.addFlashAttribute("erro", ex.getMessage());
        } catch (DataIntegrityViolationException | ConcurrencyFailureException ex) {
            redirect.addFlashAttribute("erro", "A disponibilidade mudou. Confira suas inscrições antes de tentar novamente.");
        }
        return "redirect:/sessoes/" + codigoSessao;
    }

    @GetMapping("/inscricoes")
    public String listar(@RequestParam(defaultValue = "") String termo,
            @RequestParam(required = false) Long codigoSessao,
            @RequestParam(required = false) SituacaoInscricao situacao,
            @RequestParam(defaultValue = "0") int pagina, Model model,
            HttpServletRequest request, HttpServletResponse response) {
        response.addHeader("Vary", "HX-Request, HX-History-Restore-Request");
        String busca = limitar(termo);
        model.addAttribute("pagina", new PageWrapper<>(service.buscar(busca, codigoSessao, situacao, pagina), request));
        model.addAttribute("termo", busca);
        model.addAttribute("codigoSessao", codigoSessao);
        model.addAttribute("situacaoFiltro", situacao);
        model.addAttribute("situacoes", SituacaoInscricao.values());
        if (codigoSessao != null) {
            model.addAttribute("sessao", sessoes.buscarPorCodigo(codigoSessao));
            model.addAttribute("ocupacao", service.ocupacao(codigoSessao));
        }
        return parcial(request) ? "inscricoes/resultado :: resultado" : "inscricoes/lista";
    }

    @GetMapping("/sessoes/{codigoSessao}/inscricoes/nova")
    public String nova(@PathVariable Long codigoSessao, @RequestParam(defaultValue = "") String nome,
            @RequestParam(defaultValue = "0") int pagina, Model model, HttpServletRequest request) {
        model.addAttribute("inscricaoForm", new InscricaoForm());
        return formulario(codigoSessao, nome, pagina, model, request);
    }

    @PostMapping("/sessoes/{codigoSessao}/inscricoes")
    public String reservar(@PathVariable Long codigoSessao, @Valid @ModelAttribute InscricaoForm inscricaoForm,
            BindingResult result, Model model, HttpServletRequest request, HttpServletResponse response,
            RedirectAttributes redirect) {
        if (!result.hasErrors()) {
            try {
                Long codigo = service.reservar(codigoSessao, inscricaoForm.getCodigoEspectador());
                redirect.addFlashAttribute("sucesso", "Inscrição criada. A vaga está reservada, aguardando confirmação.");
                return "redirect:/inscricoes/" + codigo;
            } catch (RegraNegocioException ex) {
                if (ex.getCampo() == null) result.reject("regra", ex.getMessage());
                else result.rejectValue(ex.getCampo(), "regra", ex.getMessage());
            } catch (DataIntegrityViolationException | ConcurrencyFailureException ex) {
                response.setStatus(409);
                result.reject("conflito", "A disponibilidade mudou. Recarregue a página e confira as inscrições existentes.");
            }
        }
        return formulario(codigoSessao, "", 0, model, request);
    }

    @GetMapping("/inscricoes/{codigo}")
    public String detalhes(@PathVariable Long codigo, Model model) {
        var inscricao = service.buscarPorCodigo(codigo);
        model.addAttribute("inscricao", inscricao);
        model.addAttribute("aberta", inscricao.inicio().isAfter(LocalDateTime.now(relogio)));
        return "inscricoes/detalhes";
    }

    @PostMapping("/inscricoes/{codigo}/confirmar")
    public String confirmar(@PathVariable Long codigo, @Valid @ModelAttribute AlteracaoInscricaoForm form,
            BindingResult result, RedirectAttributes redirect) {
        return alterar(codigo, form, result, redirect, true);
    }

    @PostMapping("/inscricoes/{codigo}/cancelar")
    public String cancelar(@PathVariable Long codigo, @Valid @ModelAttribute AlteracaoInscricaoForm form,
            BindingResult result, RedirectAttributes redirect) {
        return alterar(codigo, form, result, redirect, false);
    }

    private String alterar(Long codigo, AlteracaoInscricaoForm form, BindingResult result,
            RedirectAttributes redirect, boolean confirmar) {
        service.buscarPorCodigo(codigo);
        if (result.hasErrors()) {
            redirect.addFlashAttribute("erro", "Recarregue a inscrição antes de continuar.");
        } else {
            try {
                if (confirmar) service.confirmar(codigo, form.getVersao());
                else service.cancelar(codigo, form.getVersao());
                redirect.addFlashAttribute("sucesso", confirmar ? "Inscrição confirmada." : "Inscrição cancelada. A vaga foi liberada.");
            } catch (RegraNegocioException ex) {
                redirect.addFlashAttribute("erro", ex.getMessage());
            } catch (DataIntegrityViolationException | ConcurrencyFailureException ex) {
                redirect.addFlashAttribute("erro", "A inscrição foi alterada. Confira os dados atuais antes de tentar novamente.");
            }
        }
        return "redirect:/inscricoes/" + codigo;
    }

    private String formulario(Long codigoSessao, String nome, int pagina, Model model, HttpServletRequest request) {
        model.addAttribute("sessao", sessoes.buscarPorCodigo(codigoSessao));
        model.addAttribute("ocupacao", service.ocupacao(codigoSessao));
        String busca = limitar(nome);
        model.addAttribute("nome", busca);
        model.addAttribute("pagina", new PageWrapper<>(service.buscarEspectadores(busca, pagina), request,
                "/sessoes/" + codigoSessao + "/inscricoes/nova"));
        return "inscricoes/formulario";
    }

    private boolean parcial(HttpServletRequest request) {
        return "true".equalsIgnoreCase(request.getHeader("HX-Request"))
                && !"true".equalsIgnoreCase(request.getHeader("HX-History-Restore-Request"));
    }
    private String limitar(String texto) {
        return texto == null ? "" : texto.substring(0, Math.min(texto.length(), 100));
    }
}
