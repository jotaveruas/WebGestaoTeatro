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

    @GetMapping("/minhas-inscricoes/relatorio")
    public ResponseEntity<byte[]> minhasInscricoes(java.security.Principal conta) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=Minhas-Inscricoes.pdf")
                .header(HttpHeaders.CACHE_CONTROL, "private, no-store")
                .contentType(MediaType.APPLICATION_PDF)
                .body(service.minhasInscricoes(conta.getName()));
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
