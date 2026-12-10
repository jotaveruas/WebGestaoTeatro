package web.gestaoteatro;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static web.gestaoteatro.support.RequisicoesTeste.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static web.gestaoteatro.support.NegocioFixtures.*;
import java.time.LocalDate;
import org.jsoup.Jsoup;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.transaction.annotation.Transactional;
import web.gestaoteatro.common.enums.SituacaoInscricao;
import web.gestaoteatro.core.web.pagination.PageWrapper;
import web.gestaoteatro.espectador.Espectador;
import web.gestaoteatro.espectador.repository.EspectadorRepository;
import web.gestaoteatro.inscricao.repository.InscricaoRepository;
import web.gestaoteatro.inscricao.service.InscricaoService;
import web.gestaoteatro.peca.repository.PecaRepository;
import web.gestaoteatro.sessao.Sessao;
import web.gestaoteatro.sessao.repository.SessaoRepository;
import web.gestaoteatro.support.NegocioFixtures.TempoFixo;

@SpringBootTest
@AutoConfigureMockMvc
@WithMockUser(roles = "FUNCIONARIO")
@ActiveProfiles("test")
@Import(TempoFixo.class)
@Transactional
class InscricaoWebTest {
    @Autowired MockMvc mvc;
    @Autowired InscricaoService service;
    @Autowired InscricaoRepository inscricoes;
    @Autowired SessaoRepository sessoes;
    @Autowired PecaRepository pecas;
    @Autowired EspectadorRepository espectadores;
    Sessao sessao;
    Espectador ana;

    @BeforeEach
    void preparar() {
        sessao = sessoes.saveAndFlush(sessao(pecas.findAll().getFirst(), 20));
        ana = espectadores.saveAndFlush(espectador("Ana Souza"));
    }

    @Test
    void espectadorReservaSomenteParaSiEConsultaAPropriaInscricao() throws Exception {
        var outro = espectadores.saveAndFlush(espectador("Outro espectador"));
        var login = org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors
                .user(ana.getLogin()).roles("ESPECTADOR");
        Long id = sessao.getCodigo();
        service.reservar(id, outro.getCodigo());
        mvc.perform(get("/minhas-inscricoes").with(login)).andExpect(status().isOk())
                .andExpect(content().string(containsString("Você ainda não se inscreveu")));
        mvc.perform(get("/sessoes/{id}", id).with(login))
                .andExpect(content().string(containsString("Inscrever-me")));
        mvc.perform(post("/minhas-inscricoes/{id}", id).with(login)
                .param("codigoEspectador", outro.getCodigo().toString()))
                .andExpect(redirectedUrl("/minhas-inscricoes"));
        mvc.perform(get("/minhas-inscricoes").with(login)).andExpect(status().isOk())
                .andExpect(content().string(containsString("Pendente")));
        mvc.perform(get("/sessoes/{id}", id).with(login))
                .andExpect(content().string(containsString("Você já está inscrito")))
                .andExpect(content().string(not(containsString("Inscrever-me"))));
        mvc.perform(post("/minhas-inscricoes/{id}", id).with(login)).andExpect(flash().attributeExists("erro"));
        assertEquals(1, service.minhasInscricoes(ana.getLogin(), 0).getTotalElements());
    }

    @Test
    void listaVaziaENovaReservaUsamLayoutDoProjeto() throws Exception {
        mvc.perform(get("/inscricoes")).andExpect(status().isOk())
                .andExpect(content().string(containsString("Nenhuma inscrição encontrada")));
        mvc.perform(get("/sessoes/{id}/inscricoes/nova", sessao.getCodigo())).andExpect(status().isOk())
                .andExpect(content().string(containsString("Ana Souza")))
                .andExpect(content().string(containsString("Selecione o espectador")));
    }

    @Test
    void reservaConfirmaECancelaPelosControllers() throws Exception {
        mvc.perform(post("/sessoes/{id}/inscricoes", sessao.getCodigo()).param("codigoEspectador", ana.getCodigo().toString()))
                .andExpect(status().is3xxRedirection()).andExpect(flash().attributeExists("sucesso"));
        Long codigo = inscricoes.findAll().getFirst().getCodigo();
        mvc.perform(get("/inscricoes/{id}", codigo)).andExpect(status().isOk())
                .andExpect(content().string(containsString("Confirmar inscrição")));
        mvc.perform(post("/inscricoes/{id}/confirmar", codigo).param("versao", "0"))
                .andExpect(status().is3xxRedirection()).andExpect(flash().attribute("sucesso", "Inscrição confirmada."));
        mvc.perform(post("/inscricoes/{id}/cancelar", codigo).param("versao", service.buscarPorCodigo(codigo).versao().toString()))
                .andExpect(status().is3xxRedirection()).andExpect(flash().attributeExists("sucesso"));
        assertEquals(SituacaoInscricao.CANCELADA, service.buscarPorCodigo(codigo).situacao());
    }

    @Test
    void parametrosNaoPermitidosNaoAlteramPrecoOuSituacao() throws Exception {
        mvc.perform(post("/sessoes/{id}/inscricoes", sessao.getCodigo()).param("codigoEspectador", ana.getCodigo().toString())
                        .param("situacao", "CONFIRMADA").param("valorReservado", "0.00").param("dataInscricao", "2000-01-01T00:00"))
                .andExpect(status().is3xxRedirection());
        var salvo = service.buscarPorCodigo(inscricoes.findAll().getFirst().getCodigo());
        assertEquals(SituacaoInscricao.PENDENTE, salvo.situacao());
        assertEquals(0, salvo.valorReservado().compareTo(new java.math.BigDecimal("40.00")));
    }

    @Test
    void validaEspectadorAusenteOuTipoInvalido() throws Exception {
        mvc.perform(post("/sessoes/{id}/inscricoes", sessao.getCodigo())).andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("inscricaoForm", "codigoEspectador"));
        mvc.perform(post("/sessoes/{id}/inscricoes", sessao.getCodigo()).param("codigoEspectador", "abc")).andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("inscricaoForm", "codigoEspectador"));
        assertEquals(0, inscricoes.count());
    }

    @Test
    void duplicidadeRetornaMensagemSemCriarOutraReserva() throws Exception {
        reservar();
        mvc.perform(post("/sessoes/{id}/inscricoes", sessao.getCodigo()).param("codigoEspectador", ana.getCodigo().toString()))
                .andExpect(status().isOk()).andExpect(content().string(containsString("já possui uma inscrição ativa")));
        assertEquals(1, inscricoes.count());
    }

    @Test
    void lotacaoRemoveBotoesERetornaErroAoForcarPost() throws Exception {
        sessao.setCapacidade(1); sessoes.flush(); reservar();
        String html = mvc.perform(get("/sessoes/{id}/inscricoes/nova", sessao.getCodigo())).andExpect(status().isOk())
                .andExpect(content().string(containsString("Sessão lotada"))).andReturn().getResponse().getContentAsString();
        assertTrue(Jsoup.parse(html).select("button[aria-label^=Inscrever]").isEmpty());
        var bruno = espectadores.saveAndFlush(espectador("Bruno"));
        mvc.perform(post("/sessoes/{id}/inscricoes", sessao.getCodigo()).param("codigoEspectador", bruno.getCodigo().toString()))
                .andExpect(status().isOk()).andExpect(content().string(containsString("lotada")));
    }

    @Test
    void encerraBotoesDeAcaoDepoisDoInicio() throws Exception {
        Long codigo = reservar();
        sessao.setData(LocalDate.of(2030, 5, 31)); sessoes.flush();
        String html = mvc.perform(get("/inscricoes/{id}", codigo)).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        var doc = Jsoup.parse(html);
        assertTrue(doc.select("form[action$='/confirmar'],form[action$='/cancelar']").isEmpty());
        mvc.perform(post("/inscricoes/{id}/cancelar", codigo).param("versao", "0"))
                .andExpect(flash().attribute("erro", containsString("já começou")));
    }

    @Test
    void naoAlteraComVersaoAusenteInvalidaOuAntiga() throws Exception {
        Long codigo = reservar();
        mvc.perform(post("/inscricoes/{id}/confirmar", codigo)).andExpect(flash().attributeExists("erro"));
        mvc.perform(post("/inscricoes/{id}/confirmar", codigo).param("versao", "abc")).andExpect(flash().attributeExists("erro"));
        service.confirmar(codigo, 0L);
        mvc.perform(post("/inscricoes/{id}/cancelar", codigo).param("versao", "0")).andExpect(flash().attributeExists("erro"));
        assertEquals(SituacaoInscricao.CONFIRMADA, service.buscarPorCodigo(codigo).situacao());
    }

    @Test
    void paginacaoComFiltroEFragmentoHtmx() throws Exception {
        for (int n = 0; n < 12; n++) {
            var e = espectadores.saveAndFlush(espectador("Pessoa " + n));
            service.reservar(sessao.getCodigo(), e.getCodigo());
        }
            var resultado = mvc.perform(get("/inscricoes").queryParam("codigoSessao", sessao.getCodigo().toString()).queryParam("situacao", "PENDENTE")
                            .queryParam("termo", "Pessoa").queryParam("pagina", "1").header("HX-Request", "true"))
                .andExpect(status().isOk()).andExpect(view().name("inscricoes/resultado :: resultado"))
                .andExpect(content().string(not(containsString("<head>")))).andReturn();
        var pagina = (PageWrapper<?>) resultado.getModelAndView().getModel().get("pagina");
        assertEquals(12, pagina.getTotalElementos()); assertEquals(2, pagina.getConteudo().size());
        assertTrue(pagina.urlParaPagina(0).contains("situacao=PENDENTE"));
        mvc.perform(get("/inscricoes").header("HX-Request", "true").header("HX-History-Restore-Request", "true"))
                .andExpect(view().name("inscricoes/lista"));
    }

    @Test
    void paginaExtremaENegativaSaoAjustadas() throws Exception {
        reservar();
        for (String pagina : new String[]{"-1", "2147483647"}) {
            var resultado = mvc.perform(get("/inscricoes").param("pagina", pagina)).andExpect(status().isOk()).andReturn();
            assertEquals(0, ((PageWrapper<?>) resultado.getModelAndView().getModel().get("pagina")).getAtual());
        }
    }

    @Test
    void buscaDeEspectadoresEPaginacaoNaoMostramInativos() throws Exception {
        ana.setAtivo(false); espectadores.flush();
        for (int n = 0; n < 12; n++) espectadores.saveAndFlush(espectador("Visitante " + n));
        var resultado = mvc.perform(get("/sessoes/{id}/inscricoes/nova", sessao.getCodigo()).param("nome", "Visitante").param("pagina", "1"))
                .andExpect(status().isOk()).andExpect(content().string(not(containsString("Ana Souza")))).andReturn();
        var pagina = (PageWrapper<?>) resultado.getModelAndView().getModel().get("pagina");
        assertEquals(12, pagina.getTotalElementos()); assertEquals(2, pagina.getConteudo().size());
    }

    @Test
    void htmlEscapaNomesETrataIdsEFiltrosInvalidos() throws Exception {
        ana.setNome("<script>alert(1)</script>"); espectadores.flush();
        Long codigo = reservar();
        mvc.perform(get("/inscricoes/{id}", codigo)).andExpect(content().string(containsString("&lt;script&gt;")));
        mvc.perform(get("/inscricoes/99999999")).andExpect(status().isNotFound());
        mvc.perform(get("/sessoes/99999999/inscricoes/nova")).andExpect(status().isNotFound());
        mvc.perform(get("/inscricoes").param("codigoSessao", "99999999")).andExpect(status().isNotFound());
        mvc.perform(get("/inscricoes").param("situacao", "INVALIDA")).andExpect(status().isBadRequest());
        mvc.perform(get("/inscricoes/abc")).andExpect(status().isBadRequest());
    }

    private Long reservar() { return service.reservar(sessao.getCodigo(), ana.getCodigo()); }

    @Test
    void paginacaoDepoisDeErroNoPostRetornaAoFormularioGet() throws Exception {
        for (int n = 0; n < 11; n++) espectadores.saveAndFlush(espectador("Visitante " + n));
        var resultado = mvc.perform(post("/sessoes/{id}/inscricoes", sessao.getCodigo()))
                .andExpect(status().isOk()).andReturn();
        var pagina = (PageWrapper<?>) resultado.getModelAndView().getModel().get("pagina");
        assertEquals("/sessoes/" + sessao.getCodigo() + "/inscricoes/nova?pagina=1", pagina.urlParaPagina(1));
    }
}
