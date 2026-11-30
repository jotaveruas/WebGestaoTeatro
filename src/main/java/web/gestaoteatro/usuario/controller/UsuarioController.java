package web.gestaoteatro.usuario.controller;

import java.util.Objects;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import web.gestaoteatro.common.enums.Papel;
import web.gestaoteatro.common.exception.RegraNegocioException;
import web.gestaoteatro.core.web.pagination.PageWrapper;
import web.gestaoteatro.usuario.dto.UsuarioForm;
import web.gestaoteatro.usuario.service.UsuarioService;

@Controller
@RequestMapping("/usuarios")
public class UsuarioController {
    private final UsuarioService service;

    public UsuarioController(UsuarioService service) {
        this.service = service;
    }

    @InitBinder("usuarioForm")
    void campos(WebDataBinder binder) {
        binder.setAllowedFields("nome", "login", "email", "senha", "confirmacao", "papel");
    }

    @ModelAttribute("papeis")
    public Papel[] papeis() {
        return Papel.values();
    }

    @GetMapping
    public String listar(@RequestParam(defaultValue = "0") int pagina, HttpServletRequest request, Model model) {
        model.addAttribute("pagina", new PageWrapper<>(service.listar(pagina), request));
        return "usuarios/lista";
    }

    @GetMapping("/novo")
    public String novo(Model model) {
        model.addAttribute("usuarioForm", new UsuarioForm());
        return "usuarios/formulario";
    }

    @PostMapping
    public String cadastrar(@Valid @ModelAttribute UsuarioForm usuarioForm, BindingResult resultado,
            RedirectAttributes redirect) {
        if (!resultado.hasFieldErrors("senha") && !resultado.hasFieldErrors("confirmacao")
                && !Objects.equals(usuarioForm.getSenha(), usuarioForm.getConfirmacao())) {
            resultado.rejectValue("confirmacao", "diferente", "As senhas devem ser iguais.");
        }
        if (!resultado.hasErrors()) {
            try {
                service.cadastrar(usuarioForm);
                redirect.addFlashAttribute("sucesso", "Usuário cadastrado.");
                return "redirect:/usuarios";
            } catch (RegraNegocioException ex) {
                resultado.rejectValue(ex.getCampo(), "regra", ex.getMessage());
            } catch (DataIntegrityViolationException ex) {
                resultado.reject("duplicado", "O login ou e-mail já está em uso.");
            }
        }
        usuarioForm.setSenha(null);
        usuarioForm.setConfirmacao(null);
        return "usuarios/formulario";
    }
}
