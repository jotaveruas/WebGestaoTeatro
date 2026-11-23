package web.gestaoteatro.sessao.repository;

import java.util.Optional;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import web.gestaoteatro.sessao.Sessao;

public interface SessaoRepository extends JpaRepository<Sessao, Long>, JpaSpecificationExecutor<Sessao> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Sessao s where s.codigo = :codigo")
    Optional<Sessao> buscarComBloqueio(@Param("codigo") Long codigo);

    @Override
    @EntityGraph(attributePaths = "peca")
    Page<Sessao> findAll(Specification<Sessao> filtro, Pageable pageable);
}
