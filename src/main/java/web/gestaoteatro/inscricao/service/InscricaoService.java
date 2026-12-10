package web.gestaoteatro.inscricao.service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Objects;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import web.gestaoteatro.common.enums.SituacaoInscricao;
import web.gestaoteatro.common.exception.EntidadeNaoEncontradaException;
import web.gestaoteatro.common.exception.RegraNegocioException;
import web.gestaoteatro.espectador.Espectador;
import web.gestaoteatro.espectador.dto.EspectadorOpcao;
import web.gestaoteatro.espectador.repository.EspectadorRepository;
import web.gestaoteatro.inscricao.Inscricao;
import web.gestaoteatro.inscricao.dto.InscricaoDados;
import web.gestaoteatro.inscricao.dto.OcupacaoSessao;
import web.gestaoteatro.inscricao.repository.InscricaoRepository;
import web.gestaoteatro.sessao.Sessao;
import web.gestaoteatro.sessao.repository.SessaoRepository;

@Service
@Transactional(readOnly = true)
public class InscricaoService {
    private final InscricaoRepository inscricoes;
    private final SessaoRepository sessoes;
    private final EspectadorRepository espectadores;
    private final Clock relogio;

    public InscricaoService(InscricaoRepository inscricoes, SessaoRepository sessoes,
            EspectadorRepository espectadores, Clock relogio) {
        this.inscricoes = inscricoes;
        this.sessoes = sessoes;
        this.espectadores = espectadores;
        this.relogio = relogio;
    }

    public Page<InscricaoDados> minhasInscricoes(String login, int pagina) {
        Specification<Inscricao> minhas = (root, query, builder) ->
                builder.equal(root.get("espectador").get("login"), login);
        return paginar(minhas, pagina);
    }

    public boolean possuiInscricaoAtiva(Long sessao, String login) {
        return espectadores.findByLogin(login).map(e ->
                inscricoes.existsBySessaoCodigoAndEspectadorCodigoAndSituacaoNot(
                        sessao, e.getCodigo(), SituacaoInscricao.CANCELADA)).orElse(false);
    }

    @Transactional
    public void inscreverSe(Long sessao, String login) {
        var espectador = espectadores.findByLogin(login).orElseThrow(() ->
                new RegraNegocioException("Conta de espectador não encontrada."));
        reservar(sessao, espectador.getCodigo());
    }

    public Page<InscricaoDados> buscar(String termo, Long codigoSessao, SituacaoInscricao situacao, int pagina) {
        Specification<Inscricao> filtro = (root, query, builder) -> builder.conjunction();
        if (codigoSessao != null)
            filtro = filtro.and((root, query, builder) -> builder.equal(root.get("sessao").get("codigo"), codigoSessao));
        if (situacao != null)
            filtro = filtro.and((root, query, builder) -> builder.equal(root.get("situacao"), situacao));
        String texto = normalizar(termo);
        if (!texto.isBlank()) {
            String padrao = padraoBusca(texto);
            filtro = filtro.and((root, query, builder) -> builder.or(
                    builder.like(builder.lower(root.get("espectador").get("nome")), padrao, '\\'),
                    builder.like(builder.lower(root.get("sessao").get("peca").get("nome")), padrao, '\\')));
        }
        return paginar(filtro, pagina);
    }

    private Page<InscricaoDados> paginar(Specification<Inscricao> filtro, int pagina) {
        var ordem = Sort.by(Sort.Order.desc("dataInscricao"), Sort.Order.desc("codigo"));
        var resultado = inscricoes.findAll(filtro, PageRequest.of(paginaSegura(pagina), 10, ordem));
        if (resultado.getTotalPages() > 0 && resultado.getNumber() >= resultado.getTotalPages())
            resultado = inscricoes.findAll(filtro, PageRequest.of(resultado.getTotalPages() - 1, 10, ordem));
        return resultado.map(InscricaoDados::de);
    }

    public Page<EspectadorOpcao> buscarEspectadores(String nome, int pagina) {
        Specification<Espectador> filtro = (root, query, builder) -> builder.isTrue(root.get("ativo"));
        String texto = normalizar(nome);
        if (!texto.isBlank()) {
            String padrao = padraoBusca(texto);
            filtro = filtro.and((root, query, builder) -> builder.like(builder.lower(root.get("nome")), padrao, '\\'));
        }
        var ordem = Sort.by("nome", "codigo");
        var resultado = espectadores.findAll(filtro, PageRequest.of(paginaSegura(pagina), 10, ordem));
        if (resultado.getTotalPages() > 0 && resultado.getNumber() >= resultado.getTotalPages())
            resultado = espectadores.findAll(filtro, PageRequest.of(resultado.getTotalPages() - 1, 10, ordem));
        return resultado.map(EspectadorOpcao::de);
    }

    public InscricaoDados buscarPorCodigo(Long codigo) { return InscricaoDados.de(encontrar(codigo)); }

    public OcupacaoSessao ocupacao(Long codigoSessao) {
        Sessao sessao = sessoes.findById(codigoSessao).orElseThrow(() -> new EntidadeNaoEncontradaException("Sessão não encontrada."));
        return new OcupacaoSessao(sessao.getCapacidade(),
                inscricoes.countBySessaoCodigoAndSituacao(codigoSessao, SituacaoInscricao.PENDENTE),
                inscricoes.countBySessaoCodigoAndSituacao(codigoSessao, SituacaoInscricao.CONFIRMADA),
                inscricoes.countBySessaoCodigoAndSituacao(codigoSessao, SituacaoInscricao.CANCELADA),
                inicio(sessao).isAfter(LocalDateTime.now(relogio)));
    }

    @Transactional
    public Long reservar(Long codigoSessao, Long codigoEspectador) {
        Sessao sessao = bloquearSessao(codigoSessao);
        exigirSessaoFutura(sessao);
        if (codigoEspectador == null || codigoEspectador <= 0)
            throw new RegraNegocioException("codigoEspectador", "Selecione um espectador válido.");
        Espectador espectador = espectadores.findById(codigoEspectador).orElseThrow(() ->
                new RegraNegocioException("codigoEspectador", "Espectador não encontrado."));
        if (!espectador.isAtivo())
            throw new RegraNegocioException("codigoEspectador", "O espectador está inativo.");
        if (inscricoes.existsBySessaoCodigoAndEspectadorCodigoAndSituacaoNot(
                codigoSessao, codigoEspectador, SituacaoInscricao.CANCELADA))
            throw new RegraNegocioException("O espectador já possui uma inscrição ativa nesta sessão.");
        long ocupadas = inscricoes.countBySessaoCodigoAndSituacaoNot(codigoSessao, SituacaoInscricao.CANCELADA);
        if (ocupadas >= sessao.getCapacidade())
            throw new RegraNegocioException("Esta sessão está lotada.");
        Inscricao inscricao = new Inscricao(null, LocalDateTime.now(relogio), SituacaoInscricao.PENDENTE, espectador, sessao);
        inscricao.setValorReservado(sessao.getValor());
        return inscricoes.saveAndFlush(inscricao).getCodigo();
    }

    @Transactional
    public void confirmar(Long codigo, Long versao) {
        Inscricao inscricao = prepararAlteracao(codigo, versao);
        if (inscricao.getSituacao() == SituacaoInscricao.CANCELADA)
            throw new RegraNegocioException("Uma inscrição cancelada não pode ser confirmada. Faça uma nova inscrição.");
        if (!inscricao.getEspectador().isAtivo())
            throw new RegraNegocioException("O espectador está inativo.");
        inscricao.setSituacao(SituacaoInscricao.CONFIRMADA);
        inscricoes.flush();
    }

    @Transactional
    public void cancelar(Long codigo, Long versao) {
        Inscricao inscricao = prepararAlteracao(codigo, versao);
        inscricao.setSituacao(SituacaoInscricao.CANCELADA);
        inscricoes.flush();
    }

    private Inscricao prepararAlteracao(Long codigo, Long versao) {
        // Consulta apenas o ID da sessão antes da trava, evitando reutilizar uma inscrição desatualizada.
        Long codigoSessao = inscricoes.buscarCodigoSessao(codigo).orElseThrow(() ->
                new EntidadeNaoEncontradaException("Inscrição não encontrada."));
        Sessao sessao = bloquearSessao(codigoSessao);
        Inscricao inscricao = encontrar(codigo);
        if (versao == null || !Objects.equals(inscricao.getVersao(), versao))
            throw new ObjectOptimisticLockingFailureException(Inscricao.class, codigo);
        exigirSessaoFutura(sessao);
        return inscricao;
    }

    private Inscricao encontrar(Long codigo) {
        return inscricoes.findById(codigo).orElseThrow(() -> new EntidadeNaoEncontradaException("Inscrição não encontrada."));
    }

    private Sessao bloquearSessao(Long codigo) {
        return sessoes.buscarComBloqueio(codigo).orElseThrow(() -> new EntidadeNaoEncontradaException("Sessão não encontrada."));
    }

    private void exigirSessaoFutura(Sessao sessao) {
        if (!inicio(sessao).isAfter(LocalDateTime.now(relogio)))
            throw new RegraNegocioException("As inscrições desta sessão estão encerradas, pois a apresentação já começou.");
    }

    private int paginaSegura(int pagina) { return Math.min(Math.max(0, pagina), Integer.MAX_VALUE / 10); }
    private LocalDateTime inicio(Sessao sessao) { return LocalDateTime.of(sessao.getData(), sessao.getHorario()); }
    private String normalizar(String texto) { return texto == null ? "" : texto.trim().toLowerCase(Locale.ROOT); }
    private String padraoBusca(String texto) { return "%" + texto.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%"; }
}
