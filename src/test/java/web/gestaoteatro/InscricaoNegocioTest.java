package web.gestaoteatro;

import static org.junit.jupiter.api.Assertions.*;
import static web.gestaoteatro.support.NegocioFixtures.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import web.gestaoteatro.common.enums.SituacaoInscricao;
import web.gestaoteatro.common.exception.EntidadeNaoEncontradaException;
import web.gestaoteatro.common.exception.RegraNegocioException;
import web.gestaoteatro.espectador.Espectador;
import web.gestaoteatro.espectador.repository.EspectadorRepository;
import web.gestaoteatro.inscricao.Inscricao;
import web.gestaoteatro.inscricao.repository.InscricaoRepository;
import web.gestaoteatro.inscricao.service.InscricaoService;
import web.gestaoteatro.peca.repository.PecaRepository;
import web.gestaoteatro.sessao.Sessao;
import web.gestaoteatro.sessao.repository.SessaoRepository;
import web.gestaoteatro.sessao.service.SessaoService;
import web.gestaoteatro.support.NegocioFixtures.TempoFixo;

@SpringBootTest
@ActiveProfiles("test")
@Import(TempoFixo.class)
@Transactional
class InscricaoNegocioTest {
    @Autowired InscricaoService service;
    @Autowired SessaoService sessaoService;
    @Autowired InscricaoRepository inscricoes;
    @Autowired SessaoRepository sessoes;
    @Autowired EspectadorRepository espectadores;
    @Autowired PecaRepository pecas;
    @Autowired EntityManager manager;
    Sessao sessao;
    Espectador ana;
    Espectador bruno;

    @BeforeEach
    void preparar() {
        sessao = sessoes.saveAndFlush(sessao(pecas.findAll().getFirst(), 2));
        ana = espectadores.saveAndFlush(espectador("Ana Souza"));
        bruno = espectadores.saveAndFlush(espectador("Bruno Lima"));
    }

    @Test
    void reservaPendenteOcupaVagaERegistraValorEDataDoServidor() {
        var salvo = service.buscarPorCodigo(reservarAna());
        assertEquals(SituacaoInscricao.PENDENTE, salvo.situacao());
        assertEquals(LocalDateTime.of(2030, 6, 1, 9, 0), salvo.dataInscricao());
        assertEquals(0L, salvo.versao());
        assertEquals(new BigDecimal("40.00"), salvo.valorReservado());
        assertEquals(1, service.ocupacao(sessao.getCodigo()).disponiveis());
    }

    @Test
    void confirmaSemOcuparOutraVaga() {
        Long id = reservarAna();
        service.confirmar(id, versao(id));
        var ocupacao = service.ocupacao(sessao.getCodigo());
        assertEquals(0, ocupacao.pendentes());
        assertEquals(1, ocupacao.confirmadas());
        assertEquals(1, ocupacao.disponiveis());
    }

    @Test
    void cancelaELiberaLugarMantendoRegistro() {
        Long id = reservarAna();
        service.cancelar(id, versao(id));
        assertEquals(SituacaoInscricao.CANCELADA, service.buscarPorCodigo(id).situacao());
        assertEquals(2, service.ocupacao(sessao.getCodigo()).disponiveis());
        assertEquals(1, service.ocupacao(sessao.getCodigo()).canceladas());
        assertTrue(inscricoes.existsById(id));
    }

    @Test
    void cancelamentoDeConfirmadaTambemLiberaVaga() {
        Long id = reservarAna();
        service.confirmar(id, versao(id));
        service.cancelar(id, versao(id));
        assertEquals(0, service.ocupacao(sessao.getCodigo()).ocupadas());
    }

    @Test
    void novaInscricaoAposCancelarPreservaHistorico() {
        Long antiga = reservarAna();
        service.cancelar(antiga, versao(antiga));
        Long nova = reservarAna();
        assertNotEquals(antiga, nova);
        assertEquals(SituacaoInscricao.CANCELADA, service.buscarPorCodigo(antiga).situacao());
        assertEquals(SituacaoInscricao.PENDENTE, service.buscarPorCodigo(nova).situacao());
    }

    @Test
    void rejeitaDuplicidadePendenteEConfirmada() {
        Long id = reservarAna();
        assertThrows(RegraNegocioException.class, this::reservarAna);
        service.confirmar(id, versao(id));
        assertThrows(RegraNegocioException.class, this::reservarAna);
        assertEquals(1, inscricoes.count());
    }

    @Test
    void rejeitaLotacaoSomandoPendentesEConfirmadas() {
        Long id = reservarAna();
        service.confirmar(id, versao(id));
        service.reservar(sessao.getCodigo(), bruno.getCodigo());
        var carla = espectadores.saveAndFlush(espectador("Carla"));
        var erro = assertThrows(RegraNegocioException.class, () -> service.reservar(sessao.getCodigo(), carla.getCodigo()));
        assertTrue(erro.getMessage().contains("lotada"));
        assertEquals(0, service.ocupacao(sessao.getCodigo()).disponiveis());
    }

    @Test
    void cancelamentoPermiteQueOutroEspectadorOcupeUltimaVaga() {
        sessao.setCapacidade(1);
        sessoes.flush();
        Long id = reservarAna();
        service.cancelar(id, versao(id));
        assertNotNull(service.reservar(sessao.getCodigo(), bruno.getCodigo()));
        assertEquals(1, service.ocupacao(sessao.getCodigo()).ocupadas());
    }

    @Test
    void rejeitaReservaExatamenteNoInicioDaSessao() {
        sessao.setData(LocalDate.of(2030, 6, 1));
        sessao.setHorario(LocalTime.of(9, 0));
        sessoes.flush();
        assertThrows(RegraNegocioException.class, this::reservarAna);
        assertFalse(service.ocupacao(sessao.getCodigo()).aberta());
    }

    @Test
    void rejeitaAlteracoesDeInscricaoAposInicio() {
        Long id = reservarAna();
        sessao.setData(LocalDate.of(2030, 5, 31));
        sessoes.flush();
        assertThrows(RegraNegocioException.class, () -> service.confirmar(id, versao(id)));
        assertThrows(RegraNegocioException.class, () -> service.cancelar(id, versao(id)));
    }

    @Test
    void rejeitaEspectadorInativoOuInexistente() {
        ana.setAtivo(false);
        espectadores.flush();
        assertThrows(RegraNegocioException.class, this::reservarAna);
        assertThrows(RegraNegocioException.class, () -> service.reservar(sessao.getCodigo(), 9999999L));
        assertThrows(RegraNegocioException.class, () -> service.reservar(sessao.getCodigo(), null));
    }

    @Test
    void naoConfirmaEspectadorInativoMasPermiteCancelar() {
        Long id = reservarAna();
        ana.setAtivo(false);
        espectadores.flush();
        assertThrows(RegraNegocioException.class, () -> service.confirmar(id, versao(id)));
        service.cancelar(id, versao(id));
        assertEquals(SituacaoInscricao.CANCELADA, service.buscarPorCodigo(id).situacao());
    }

    @Test
    void rejeitaConfirmarInscricaoCancelada() {
        Long id = reservarAna();
        service.cancelar(id, versao(id));
        assertThrows(RegraNegocioException.class, () -> service.confirmar(id, versao(id)));
    }

    @Test
    void rejeitaAcaoDePaginaDesatualizada() {
        Long id = reservarAna();
        Long antiga = versao(id);
        service.confirmar(id, antiga);
        assertThrows(ObjectOptimisticLockingFailureException.class, () -> service.cancelar(id, antiga));
        assertEquals(SituacaoInscricao.CONFIRMADA, service.buscarPorCodigo(id).situacao());
    }

    @Test
    void repeticaoDaAcaoAtualNaoDuplicaReserva() {
        Long id = reservarAna();
        service.confirmar(id, versao(id));
        service.confirmar(id, versao(id));
        service.cancelar(id, versao(id));
        service.cancelar(id, versao(id));
        assertEquals(1, inscricoes.count());
        assertEquals(0, service.ocupacao(sessao.getCodigo()).ocupadas());
    }

    @Test
    void valorDaReservaNaoMudaComPrecoDaSessao() {
        Long id = reservarAna();
        var form = sessaoService.prepararEdicao(sessao.getCodigo());
        form.setValor(new BigDecimal("70.00"));
        sessaoService.salvar(sessao.getCodigo(), form);
        assertEquals(new BigDecimal("40.00"), service.buscarPorCodigo(id).valorReservado());
    }

    @Test
    void impedeCapacidadeAbaixoDasReservas() {
        reservarAna();
        service.reservar(sessao.getCodigo(), bruno.getCodigo());
        var form = sessaoService.prepararEdicao(sessao.getCodigo());
        form.setCapacidade(1);
        var erro = assertThrows(RegraNegocioException.class, () -> sessaoService.salvar(sessao.getCodigo(), form));
        assertEquals("capacidade", erro.getCampo());
    }

    @Test
    void permiteReduzirCapacidadeAoTotalOcupado() {
        reservarAna();
        var form = sessaoService.prepararEdicao(sessao.getCodigo());
        form.setCapacidade(1);
        sessaoService.salvar(sessao.getCodigo(), form);
        assertEquals(0, service.ocupacao(sessao.getCodigo()).disponiveis());
    }

    @Test
    void impedeTrocarPecaEAnteciparParaPassadoComInscricoes() {
        reservarAna();
        var form = sessaoService.prepararEdicao(sessao.getCodigo());
        form.setCodigoPeca(pecas.findAll().get(1).getCodigo());
        assertThrows(RegraNegocioException.class, () -> sessaoService.salvar(sessao.getCodigo(), form));
        form.setCodigoPeca(sessao.getPeca().getCodigo());
        form.setData(LocalDate.of(2030, 5, 31));
        assertThrows(RegraNegocioException.class, () -> sessaoService.salvar(sessao.getCodigo(), form));
    }

    @Test
    void preservaSessaoComHistoricoDeCancelamento() {
        Long id = reservarAna();
        service.cancelar(id, versao(id));
        assertThrows(RegraNegocioException.class, () -> sessaoService.excluir(sessao.getCodigo()));
    }

    @Test
    void sessaoOuInscricaoInexistenteNaoViraErroInterno() {
        assertThrows(EntidadeNaoEncontradaException.class, () -> service.reservar(9999999L, ana.getCodigo()));
        assertThrows(EntidadeNaoEncontradaException.class, () -> service.confirmar(9999999L, 0L));
        assertThrows(EntidadeNaoEncontradaException.class, () -> service.buscarPorCodigo(9999999L));
    }

    @Test
    void bancoImpedeDuplicidadeMesmoSemUsarService() {
        reservarAna();
        Inscricao duplicada = new Inscricao(null, LocalDateTime.of(2030, 6, 1, 9, 0),
                SituacaoInscricao.CONFIRMADA, ana, sessao);
        assertThrows(DataIntegrityViolationException.class, () -> inscricoes.saveAndFlush(duplicada));
    }

    @Test
    void permiteMaisDeUmCancelamentoNoHistoricoDoMesmoEspectador() {
        Long primeira = reservarAna();
        service.cancelar(primeira, versao(primeira));
        Long segunda = reservarAna();
        service.cancelar(segunda, versao(segunda));
        reservarAna();
        assertEquals(2, service.ocupacao(sessao.getCodigo()).canceladas());
        assertEquals(1, service.ocupacao(sessao.getCodigo()).ocupadas());
    }

    @Test
    void buscaFiltraNomeSituacaoESessaoETrataCuringasComoTexto() {
        Long id = reservarAna();
        service.confirmar(id, versao(id));
        service.reservar(sessao.getCodigo(), bruno.getCodigo());
        assertEquals(1, service.buscar("ana", sessao.getCodigo(), SituacaoInscricao.CONFIRMADA, 0).getTotalElements());
        assertEquals(0, service.buscar("%", null, null, 0).getTotalElements());
        assertEquals(1, service.buscar("", sessao.getCodigo(), SituacaoInscricao.PENDENTE, 0).getTotalElements());
    }

    private Long reservarAna() { return service.reservar(sessao.getCodigo(), ana.getCodigo()); }
    private Long versao(Long id) { return service.buscarPorCodigo(id).versao(); }
}
