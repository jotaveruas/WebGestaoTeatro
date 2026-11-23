package web.gestaoteatro;

import static org.junit.jupiter.api.Assertions.*;
import static web.gestaoteatro.support.NegocioFixtures.*;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.support.TransactionTemplate;
import web.gestaoteatro.common.enums.SituacaoInscricao;
import web.gestaoteatro.common.exception.RegraNegocioException;
import web.gestaoteatro.espectador.repository.EspectadorRepository;
import web.gestaoteatro.inscricao.repository.InscricaoRepository;
import web.gestaoteatro.inscricao.service.InscricaoService;
import web.gestaoteatro.peca.repository.PecaRepository;
import web.gestaoteatro.sessao.repository.SessaoRepository;
import web.gestaoteatro.sessao.service.SessaoService;
import web.gestaoteatro.support.NegocioFixtures.TempoFixo;

@SpringBootTest
@ActiveProfiles("test")
@Import(TempoFixo.class)
class InscricaoConcorrenciaTest {
    @Autowired InscricaoService service;
    @Autowired SessaoService sessaoService;
    @Autowired InscricaoRepository inscricoes;
    @Autowired SessaoRepository sessoes;
    @Autowired EspectadorRepository espectadores;
    @Autowired PecaRepository pecas;
    @Autowired TransactionTemplate transacao;
    Long sessaoId;
    Long anaId;
    Long brunoId;

    @BeforeEach
    void preparar() {
        transacao.executeWithoutResult(status -> {
            sessaoId = sessoes.saveAndFlush(sessao(pecas.findAll().getFirst(), 1)).getCodigo();
            anaId = espectadores.saveAndFlush(espectador("Concorrência Ana")).getCodigo();
            brunoId = espectadores.saveAndFlush(espectador("Concorrência Bruno")).getCodigo();
        });
    }

    @AfterEach
    void limpar() {
        transacao.executeWithoutResult(status -> {
            inscricoes.findAll().stream().filter(i -> i.getSessao().getCodigo().equals(sessaoId)).forEach(inscricoes::delete);
            inscricoes.flush();
            sessoes.deleteById(sessaoId); sessoes.flush();
            espectadores.deleteById(anaId); espectadores.deleteById(brunoId); espectadores.flush();
        });
    }

    @Test
    void duasReservasSimultaneasNaoVendemUltimaVagaDuasVezes() throws Exception {
        var resultados = simultaneas(() -> service.reservar(sessaoId, anaId), () -> service.reservar(sessaoId, brunoId));
        assertEquals(1, resultados.stream().filter(Boolean::booleanValue).count());
        assertEquals(1, service.ocupacao(sessaoId).ocupadas());
    }

    @Test
    void duplaSubmissaoSimultaneaNaoDuplicaInscricao() throws Exception {
        var form = sessaoService.prepararEdicao(sessaoId); form.setCapacidade(2); sessaoService.salvar(sessaoId, form);
        var resultados = simultaneas(() -> service.reservar(sessaoId, anaId), () -> service.reservar(sessaoId, anaId));
        assertEquals(1, resultados.stream().filter(Boolean::booleanValue).count());
        assertEquals(1, inscricoes.countBySessaoCodigoAndSituacaoNot(sessaoId, SituacaoInscricao.CANCELADA));
    }

    @Test
    void reducaoDeCapacidadeConcorrenteComReservaMantemLimite() throws Exception {
        var form = sessaoService.prepararEdicao(sessaoId); form.setCapacidade(2); sessaoService.salvar(sessaoId, form);
        service.reservar(sessaoId, anaId);
        var reduzir = sessaoService.prepararEdicao(sessaoId); reduzir.setCapacidade(1);
        simultaneas(() -> service.reservar(sessaoId, brunoId), () -> sessaoService.salvar(sessaoId, reduzir));
        var ocupacao = service.ocupacao(sessaoId);
        assertTrue(ocupacao.ocupadas() <= ocupacao.capacidade());
    }

    private List<Boolean> simultaneas(Callable<Long> primeira, Callable<Long> segunda) throws Exception {
        CountDownLatch prontas = new CountDownLatch(2);
        CountDownLatch inicio = new CountDownLatch(1);
        try (var pool = Executors.newFixedThreadPool(2)) {
            var tarefas = List.of(primeira, segunda).stream().map(operacao -> pool.submit(() -> {
                prontas.countDown();
                if (!inicio.await(10, TimeUnit.SECONDS)) throw new IllegalStateException("Tempo de início excedido");
                try { operacao.call(); return true; }
                catch (RegraNegocioException ex) { return false; }
            })).toList();
            assertTrue(prontas.await(10, TimeUnit.SECONDS));
            inicio.countDown();
            var resultados = new ArrayList<Boolean>();
            for (var tarefa : tarefas) resultados.add(tarefa.get(20, TimeUnit.SECONDS));
            return resultados;
        }
    }
}
