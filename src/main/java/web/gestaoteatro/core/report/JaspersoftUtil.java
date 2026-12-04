package web.gestaoteatro.core.report;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;
import javax.sql.DataSource;
import net.sf.jasperreports.engine.JRException;
import net.sf.jasperreports.engine.JasperCompileManager;
import net.sf.jasperreports.engine.JasperExportManager;
import net.sf.jasperreports.engine.JasperFillManager;
import net.sf.jasperreports.engine.JasperReport;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

@Component
public class JaspersoftUtil {
    private static final Logger logger = LoggerFactory.getLogger(JaspersoftUtil.class);
    private final DataSource dataSource;

    public JaspersoftUtil(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    public byte[] gerarRelatorio(String relatorioPrincipal, String subRelatorio,
            Map<String, Object> parametros) {
        try (Connection conexao = dataSource.getConnection();
                InputStream principal = new ClassPathResource(relatorioPrincipal).getInputStream();
                InputStream sub = new ClassPathResource(subRelatorio).getInputStream()) {
            JasperReport compiladoPrincipal = JasperCompileManager.compileReport(principal);
            JasperReport compiladoSub = JasperCompileManager.compileReport(sub);
            Map<String, Object> valores = parametros == null ? new HashMap<>() : new HashMap<>(parametros);
            valores.put("SUBREPORT_SESSAO", compiladoSub);
            return JasperExportManager.exportReportToPdf(
                    JasperFillManager.fillReport(compiladoPrincipal, valores, conexao));
        } catch (JRException | IOException | SQLException ex) {
            logger.error("Falha ao gerar o relatório {}.", relatorioPrincipal, ex);
            throw new IllegalStateException("Não foi possível gerar o relatório PDF.", ex);
        }
    }
}
