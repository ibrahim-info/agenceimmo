package tn.com.agenceimmo.contrat.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tn.com.agenceimmo.bien.entity.TypeOffre;
import tn.com.agenceimmo.contrat.entity.Contrat;
import tn.com.agenceimmo.contrat.entity.StatutContrat;

import java.util.Optional;

public interface ContratRepository extends JpaRepository<Contrat, Long> {

    @EntityGraph(attributePaths = {"bien", "client", "agent"})
    @Query("""
            select c from Contrat c
            where (:statut is null or c.statut = :statut)
              and (:bienId is null or c.bien.id = :bienId)
              and (:clientId is null or c.client.id = :clientId)
              and (:typeOffre is null or c.bien.typeOffre = :typeOffre)
            """)
    Page<Contrat> rechercher(@Param("statut") StatutContrat statut,
            @Param("bienId") Long bienId,
            @Param("clientId") Long clientId,
            @Param("typeOffre") TypeOffre typeOffre,
            Pageable pageable);

    @Override
    @EntityGraph(attributePaths = {"bien", "client", "agent"})
    Optional<Contrat> findById(Long id);

    boolean existsByBienIdAndStatut(Long bienId, StatutContrat statut);

    boolean existsByBienId(Long bienId);
}
