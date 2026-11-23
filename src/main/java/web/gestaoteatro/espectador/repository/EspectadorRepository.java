package web.gestaoteatro.espectador.repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import web.gestaoteatro.espectador.Espectador;

public interface EspectadorRepository extends JpaRepository<Espectador, Long>, JpaSpecificationExecutor<Espectador> {
    Optional<Espectador> findByLogin(String login);
}
