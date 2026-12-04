package web.gestaoteatro;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.lowagie.text.pdf.PdfReader;
import com.lowagie.text.pdf.parser.PdfTextExtractor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class RelatorioWebTest {
    private static final String ROTA = "/relatorios/sessoes-inscricoes";

    @Autowired MockMvc mvc;

    @Test
    void protegeODownloadDoRelatorio() throws Exception {
        mvc.perform(get(ROTA)).andExpect(redirectedUrl("/entrar"));
        mvc.perform(get(ROTA).with(user("visitante").roles("ESPECTADOR")))
                .andExpect(status().isForbidden());
    }

    @Test
    @Sql(statements = {
            "insert into peca (codigo, nome) values (-70, 'Peca de Teste')",
            """
            insert into sessao (codigo, codigo_peca, data, horario, local, capacidade, valor)
            values (-70, -70, date '2099-12-13', time '20:00:00', 'Sala de Teste', 10, 40.00);
            """,
            """
            insert into usuario (codigo, nome, login, email, senha, ativo)
            values (-70, 'Pessoa do Subrelatorio', 'relatorio.teste', 'relatorio@example.invalid', 'sem-login', true);
            """,
            "insert into espectador (codigo) values (-70)",
            """
            insert into inscricao (codigo, data_inscricao, situacao, codigo_espectador, codigo_sessao,
                                   valor_reservado, reserva_ativa)
            values (-70, timestamp '2099-12-01 10:00:00', 'CONFIRMADA', -70, -70, 40.00, true);
            """
    })
    @Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, statements = {
            "delete from inscricao where codigo = -70",
            "delete from espectador where codigo = -70",
            "delete from usuario where codigo = -70",
            "delete from sessao where codigo = -70",
            "delete from peca where codigo = -70"
    })
    void geraPdfComDadosDaSessaoEDaInscricao() throws Exception {
        byte[] pdf = mvc.perform(get(ROTA).with(user("operador").roles("FUNCIONARIO")))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=GestaoTeatro-Sessoes-e-Inscricoes.pdf"))
                .andReturn().getResponse().getContentAsByteArray();
        PdfReader leitor = new PdfReader(pdf);
        try {
            var extrator = new PdfTextExtractor(leitor);
            var texto = new StringBuilder();
            for (int pagina = 1; pagina <= leitor.getNumberOfPages(); pagina++) {
                texto.append(extrator.getTextFromPage(pagina)).append('\n');
            }
            assertTrue(texto.toString().contains("Peca de Teste"), texto::toString);
            assertTrue(texto.toString().contains("Pessoa do Subrelatorio"), texto::toString);
            assertTrue(texto.toString().contains("CONFIRMADA"), texto::toString);
        } finally {
            leitor.close();
        }
    }
}
