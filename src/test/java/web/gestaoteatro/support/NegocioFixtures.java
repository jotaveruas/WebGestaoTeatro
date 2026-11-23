package web.gestaoteatro.support;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import web.gestaoteatro.espectador.Espectador;
import web.gestaoteatro.peca.Peca;
import web.gestaoteatro.sessao.Sessao;

public final class NegocioFixtures {
    private NegocioFixtures() {}

    @TestConfiguration(proxyBeanMethods = false)
    public static class TempoFixo {
        @Bean @Primary
        Clock relogioFixo() {
            return Clock.fixed(Instant.parse("2030-06-01T12:00:00Z"), ZoneId.of("America/Sao_Paulo"));
        }
    }

    public static Espectador espectador(String nome) {
        Espectador e = new Espectador();
        String unico = UUID.randomUUID().toString();
        e.setNome(nome);
        e.setLogin(unico);
        e.setEmail(unico + "@example.invalid");
        e.setSenha("!SEM_LOGIN_TESTE");
        return e;
    }

    public static Sessao sessao(Peca peca, int capacidade) {
        return new Sessao(null, LocalDate.of(2030, 6, 2), LocalTime.of(20, 0), "Teatro Municipal",
                capacidade, new BigDecimal("40.00"), peca, List.of());
    }
}
