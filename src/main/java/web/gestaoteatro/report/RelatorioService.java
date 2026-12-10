package web.gestaoteatro.report;

import java.util.Locale;
import java.util.Map;
import net.sf.jasperreports.engine.JRParameter;
import org.springframework.stereotype.Service;
import web.gestaoteatro.core.report.JaspersoftUtil;

@Service
public class RelatorioService {
    private final JaspersoftUtil jasper;

    public RelatorioService(JaspersoftUtil jasper) {
        this.jasper = jasper;
    }

    public byte[] minhasInscricoes(String login) {
        return jasper.gerarRelatorio("relatorios/MinhasInscricoes.jrxml", null,
                Map.of("LOGIN", login, JRParameter.REPORT_LOCALE, Locale.forLanguageTag("pt-BR")));
    }

    public byte[] sessoesComInscricoes() {
        return jasper.gerarRelatorio("relatorios/SessoesInscricoes.jrxml",
                "relatorios/InscricoesPorSessao.jrxml",
                Map.of("TITULO", "Sessões e inscrições",
                        JRParameter.REPORT_LOCALE, Locale.forLanguageTag("pt-BR")));
    }
}
