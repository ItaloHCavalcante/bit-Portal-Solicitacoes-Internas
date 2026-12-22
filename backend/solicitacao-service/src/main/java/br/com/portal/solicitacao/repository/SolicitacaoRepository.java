package br.com.portal.solicitacao.repository;

import br.com.portal.solicitacao.model.Solicitacao;
import br.com.portal.solicitacao.model.StatusSolicitacao;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SolicitacaoRepository extends JpaRepository<Solicitacao, Long>, JpaSpecificationExecutor<Solicitacao> {

    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Solicitacao s where s.id = :id")
    java.util.Optional<Solicitacao> buscarParaAtualizar(@Param("id") Long id);

    List<Solicitacao> findAllBySolicitanteId(Long solicitanteId);

    //Contagens especificas
    long countByStatus(StatusSolicitacao status);
    long countBySolicitanteId(Long solicitanteId);
    long countBySolicitanteIdAndStatus(Long solicitanteId, StatusSolicitacao status);

    @Query("""
        SELECT s FROM Solicitacao s 
        WHERE (:dono IS NULL OR s.solicitanteId = :dono)
           AND (
              (:id IS NOT NULL AND s.id = :id) 
              OR LOWER(s.titulo) LIKE LOWER(CONCAT('%', :termo, '%'))
              OR LOWER(s.solicitanteNome) LIKE LOWER(CONCAT('%', :termo, '%'))
           )
    """)
    List<Solicitacao> buscarPorIdOuTermo(
            @Param("id") Long id,
            @Param("termo") String termo,
            @Param("dono") Long dono);
}