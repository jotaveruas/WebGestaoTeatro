package web.gestaoteatro.report;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class RelatorioController {
    private final RelatorioService service;

    public RelatorioController(RelatorioService service) {
        this.service = service;
    }

    @GetMapping("/relatorios/sessoes-inscricoes")
    public ResponseEntity<byte[]> sessoesComInscricoes() {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=GestaoTeatro-Sessoes-e-Inscricoes.pdf")
                .contentType(MediaType.APPLICATION_PDF)
                .body(service.sessoesComInscricoes());
    }
}
