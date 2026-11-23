package web.gestaoteatro.inscricao.repository;

import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import web.gestaoteatro.common.enums.SituacaoInscricao;
import web.gestaoteatro.inscricao.Inscricao;

public interface InscricaoRepository extends JpaRepository<Inscricao, Long>, JpaSpecificationExecutor<Inscricao> {
    boolean existsBySessaoCodigo(Long codigo);
    long countBySessaoCodigoAndSituacao(Long codigo, SituacaoInscricao situacao);
    long countBySessaoCodigoAndSituacaoNot(Long codigo, SituacaoInscricao situacao);
    boolean existsBySessaoCodigoAndEspectadorCodigoAndSituacaoNot(
            Long sessao, Long espectador, SituacaoInscricao situacao);

    @Query("select i.sessao.codigo from Inscricao i where i.codigo = :codigo")
    Optional<Long> buscarCodigoSessao(@Param("codigo") Long codigo);

    @Override
    @EntityGraph(attributePaths = {"espectador", "sessao", "sessao.peca"})
    Page<Inscricao> findAll(Specification<Inscricao> filtro, Pageable pageable);
}
