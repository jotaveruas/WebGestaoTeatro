package web.gestaoteatro;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.jsoup.Jsoup;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;
import web.gestaoteatro.common.enums.Papel;
import web.gestaoteatro.espectador.Espectador;
import web.gestaoteatro.usuario.Usuario;
import web.gestaoteatro.usuario.repository.UsuarioRepository;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class SegurancaWebTest {
    private static final String SENHA = "Teatro!Vaga2026";
    @Autowired MockMvc mvc;
    @Autowired UsuarioRepository usuarios;
    @Autowired PasswordEncoder encoder;

    @Test
    void visitanteVaiAoLoginEFormIncluiCsrf() throws Exception {
        mvc.perform(get("/sessoes")).andExpect(redirectedUrl("/entrar"));
        mvc.perform(get("/sessoes").header("HX-Request", "true"))
                .andExpect(status().isUnauthorized()).andExpect(header().string("HX-Redirect", "/entrar"));
        var html = mvc.perform(get("/entrar")).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertNotNull(Jsoup.parse(html).selectFirst("form[action=/entrar] input[name=_csrf]"));
    }

    @Test
    void funcionarioOperaMasNaoAdministraUsuarios() throws Exception {
        var funcionario = user("operador").roles("FUNCIONARIO");
        mvc.perform(get("/sessoes/nova").with(funcionario)).andExpect(status().isOk());
        mvc.perform(get("/inscricoes").with(funcionario)).andExpect(status().isOk());
        mvc.perform(get("/usuarios/novo").with(funcionario)).andExpect(status().isForbidden());
        mvc.perform(cadastro().with(funcionario)).andExpect(status().isForbidden());
    }

    @Test
    void espectadorConsultaSessoesMasNaoAlteraNemVeInscricoes() throws Exception {
        var espectador = user("visitante").roles("ESPECTADOR");
        var html = mvc.perform(get("/sessoes").with(espectador)).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        var pagina = Jsoup.parse(html);
        assertNull(pagina.selectFirst("a[href=/sessoes/nova], a[href=/usuarios], a[href=/inscricoes]"));
        for (String rota : new String[]{"/sessoes/nova", "/sessoes/1/editar",
                "/sessoes/1/inscricoes/nova", "/inscricoes", "/usuarios"}) {
            mvc.perform(get(rota).with(espectador)).andExpect(status().isForbidden());
        }
        for (String rota : new String[]{"/sessoes", "/sessoes/1", "/sessoes/1/excluir",
                "/sessoes/1/inscricoes", "/inscricoes/1/confirmar", "/inscricoes/1/cancelar"}) {
            mvc.perform(post(rota).with(espectador).with(csrf())).andExpect(status().isForbidden());
        }
    }

    @Test
    void adminCadastraEspectadorComHashEContaFazLogin() throws Exception {
        var admin = user("admin").roles("ADMIN");
        mvc.perform(get("/usuarios/novo").with(admin)).andExpect(status().isOk());
        mvc.perform(cadastro().with(admin)).andExpect(redirectedUrl("/usuarios"));
        Usuario novo = usuarios.findByLoginIgnoreCase("VISITANTE").getFirst();
        assertInstanceOf(Espectador.class, novo);
        assertEquals("visitante", novo.getLogin());
        assertNotEquals(SENHA, novo.getSenha());
        assertTrue(encoder.matches(SENHA, novo.getSenha()));
        assertTrue(novo.possuiPapel(Papel.ESPECTADOR));

        var resposta = mvc.perform(entrar("VISITANTE", SENHA)).andExpect(redirectedUrl("/sessoes")).andReturn();
        var sessao = (MockHttpSession) resposta.getRequest().getSession(false);
        mvc.perform(get("/sessoes").session(sessao)).andExpect(status().isOk());
        mvc.perform(get("/usuarios").session(sessao)).andExpect(status().isForbidden());
        mvc.perform(post("/sair").session(sessao).with(csrf())).andExpect(redirectedUrl("/entrar?saiu"));
        assertTrue(sessao.isInvalid());
    }

    @Test
    void cadastroValidaSenhaConfirmacaoEDuplicidadeSemDevolverSegredo() throws Exception {
        var admin = user("admin").roles("ADMIN");
        var resultado = mvc.perform(cadastro().with(admin).with(request -> {
            request.setParameter("senha", "curta");
            request.setParameter("confirmacao", "curta");
            return request;
        })).andExpect(model().attributeHasFieldErrors("usuarioForm", "senha")).andReturn();
        var html = Jsoup.parse(resultado.getResponse().getContentAsString());
        assertTrue(html.select("input[type=password][value]").isEmpty());

        mvc.perform(cadastro().with(admin).with(request -> {
            request.setParameter("confirmacao", SENHA + "x");
            return request;
        })).andExpect(model().attributeHasFieldErrors("usuarioForm", "confirmacao"));
        mvc.perform(cadastro().with(admin)).andExpect(redirectedUrl("/usuarios"));
        mvc.perform(cadastro().with(admin)).andExpect(model().attributeHasFieldErrors("usuarioForm", "login"));
        mvc.perform(cadastro().with(admin).with(request -> {
            request.setParameter("login", "outro");
            return request;
        })).andExpect(model().attributeHasFieldErrors("usuarioForm", "email"));
        assertEquals(1, usuarios.findByLoginIgnoreCase("visitante").size());
    }

    @Test
    void rejeitaSenhaErradaContaInativaERegistroSemHash() throws Exception {
        Usuario ativo = conta("operador", true, encoder.encode(SENHA));
        conta("inativo", false, ativo.getSenha());
        conta("legado", true, "!CONTA_DEMONSTRACAO_SEM_LOGIN");
        mvc.perform(entrar("operador", SENHA + "x")).andExpect(redirectedUrl("/entrar?erro"));
        mvc.perform(entrar("inativo", SENHA)).andExpect(redirectedUrl("/entrar?erro"));
        mvc.perform(entrar("legado", "!CONTA_DEMONSTRACAO_SEM_LOGIN")).andExpect(redirectedUrl("/entrar?erro"));
        mvc.perform(entrar("operador", SENHA)).andExpect(redirectedUrl("/sessoes"));
    }

    @Test
    void postSemCsrfNaoExecutaCadastroNemLogout() throws Exception {
        var admin = user("admin").roles("ADMIN");
        mvc.perform(post("/usuarios").with(admin)).andExpect(status().isForbidden());
        mvc.perform(post("/sair").with(admin)).andExpect(status().isForbidden());
        mvc.perform(post("/entrar")).andExpect(status().isForbidden());
    }

    private MockHttpServletRequestBuilder cadastro() {
        return post("/usuarios").with(csrf()).param("nome", "Pessoa visitante")
                .param("login", "Visitante").param("email", "visitante@example.invalid")
                .param("senha", SENHA).param("confirmacao", SENHA).param("papel", "ESPECTADOR");
    }

    private MockHttpServletRequestBuilder entrar(String login, String senha) {
        return post("/entrar").with(csrf()).param("login", login).param("senha", senha);
    }

    private Usuario conta(String login, boolean ativa, String hash) {
        var usuario = new Usuario();
        usuario.setNome(login);
        usuario.setLogin(login);
        usuario.setEmail(login + "@example.invalid");
        usuario.setAtivo(ativa);
        usuario.setSenha(hash);
        usuario.addPapel(Papel.FUNCIONARIO);
        return usuarios.saveAndFlush(usuario);
    }
}
