package web.gestaoteatro;

import static org.junit.jupiter.api.Assertions.*;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.FlywayException;
import org.junit.jupiter.api.Test;

class MigracaoEtapa5Test {
    @Test
    void atualizaBancoDaEtapa4PreservandoInscricoesEValor() throws Exception {
        try (var banco = bancoEtapa4()) {
            try (var con = banco.getConnection(); var sql = con.createStatement()) {
                sql.executeUpdate("insert into inscricao values (1, timestamp '2030-05-01 10:00:00', 'CONFIRMADA', 1, 1)");
                sql.executeUpdate("insert into inscricao values (2, timestamp '2030-05-01 10:05:00', 'CANCELADA', 1, 1)");
            }
            Flyway.configure().dataSource(banco).load().migrate();
            try (var con = banco.getConnection(); var sql = con.createStatement();
                    var registros = sql.executeQuery("select codigo, versao, valor_reservado, reserva_ativa from inscricao order by codigo")) {
                assertTrue(registros.next());
                assertEquals(1, registros.getLong("codigo"));
                assertEquals(0, registros.getLong("versao"));
                assertEquals("35.50", registros.getBigDecimal("valor_reservado").toPlainString());
                assertEquals(Boolean.TRUE, registros.getObject("reserva_ativa"));
                assertTrue(registros.next());
                assertEquals(2, registros.getLong("codigo"));
                assertNull(registros.getObject("reserva_ativa"));
                assertFalse(registros.next());
            }
        }
    }

    @Test
    void interrompeMigracaoSeBancoAntigoTemReservasAtivasDuplicadas() throws Exception {
        try (var banco = bancoEtapa4()) {
            try (var con = banco.getConnection(); var sql = con.createStatement()) {
                sql.executeUpdate("insert into inscricao values (1, timestamp '2030-05-01 10:00:00', 'PENDENTE', 1, 1)");
                sql.executeUpdate("insert into inscricao values (2, timestamp '2030-05-01 10:01:00', 'CONFIRMADA', 1, 1)");
            }
            assertThrows(FlywayException.class, () -> Flyway.configure().dataSource(banco).load().migrate());
            try (var con = banco.getConnection(); var sql = con.createStatement();
                    var registros = sql.executeQuery("select count(*) from inscricao")) {
                assertTrue(registros.next());
                assertEquals(2, registros.getInt(1));
            }
        }
    }

    private HikariDataSource bancoEtapa4() throws Exception {
        String url = "jdbc:h2:mem:upgrade-" + UUID.randomUUID() + ";MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1";
        var config = new HikariConfig();
        config.setJdbcUrl(url);
        config.setUsername("sa");
        config.setPassword("");
        config.setMaximumPoolSize(2);
        var banco = new HikariDataSource(config);
        Flyway.configure().dataSource(banco).target("2").load().migrate();
        try (var con = banco.getConnection(); var sql = con.createStatement()) {
            sql.executeUpdate("insert into usuario values (1, 'Ana', 'ana', 'ana@example.invalid', '!SEM_LOGIN', true)");
            sql.executeUpdate("insert into espectador (codigo) values (1)");
            sql.executeUpdate("insert into sessao (codigo, codigo_peca, data, horario, local, capacidade, valor) values "
                    + "(1, 1, date '2030-06-02', time '20:00:00', 'Teatro', 10, 35.50)");
        }
        return banco;
    }
}
