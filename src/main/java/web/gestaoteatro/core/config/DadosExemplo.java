package web.gestaoteatro.core.config;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import web.gestaoteatro.espectador.Espectador;
import web.gestaoteatro.espectador.repository.EspectadorRepository;
import web.gestaoteatro.peca.repository.PecaRepository;
import web.gestaoteatro.sessao.Sessao;
import web.gestaoteatro.sessao.repository.SessaoRepository;

// Perfil opcional para a apresentação da Etapa 5. Não cria credenciais utilizáveis.
@Component
@Profile({"demo", "dados-exemplo"})
public class DadosExemplo implements CommandLineRunner {
    private final EspectadorRepository espectadores;
    private final SessaoRepository sessoes;
    private final PecaRepository pecas;
    private final Clock relogio;

    public DadosExemplo(EspectadorRepository espectadores, SessaoRepository sessoes,
            PecaRepository pecas, Clock relogio) {
        this.espectadores = espectadores;
        this.sessoes = sessoes;
        this.pecas = pecas;
        this.relogio = relogio;
    }

    @Override
    @Transactional
    public void run(String... args) {
        boolean primeiraCarga = espectadores.count() == 0;
        var nomes = List.of("Ana Souza", "Bruno Lima", "Carla Mendes");
        for (int i = 0; i < nomes.size(); i++) {
            String login = "demo.espectador." + (i + 1);
            if (espectadores.findByLogin(login).isPresent()) continue;
            Espectador espectador = new Espectador();
            espectador.setNome(nomes.get(i));
            espectador.setLogin(login);
            espectador.setEmail("espectador" + (i + 1) + "@example.invalid");
            espectador.setSenha("!CONTA_DEMONSTRACAO_SEM_LOGIN");
            espectadores.save(espectador);
        }
        if (primeiraCarga && sessoes.count() == 0) {
            var peca = pecas.findAll().stream().findFirst().orElseThrow();
            Sessao sessao = new Sessao(null, LocalDate.now(relogio).plusDays(7), LocalTime.of(20, 0),
                    "Teatro Municipal", 2, new BigDecimal("40.00"), peca, List.of());
            sessoes.save(sessao);
        }
    }
}
