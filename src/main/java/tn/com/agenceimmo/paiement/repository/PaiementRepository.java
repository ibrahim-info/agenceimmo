package tn.com.agenceimmo.paiement.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tn.com.agenceimmo.paiement.entity.Paiement;
import tn.com.agenceimmo.paiement.entity.StatutPaiement;

import java.time.LocalDate;

public interface PaiementRepository extends JpaRepository<Paiement, Long> {

    @EntityGraph(attributePaths = {"contrat", "contrat.bien", "contrat.client"})
    @Query("""
            select p from Paiement p
            where (:contratId is null or p.contrat.id = :contratId)
              and (:statut is null or p.statut = :statut)
              and (:dateDebut is null or p.dateEcheance >= :dateDebut)
              and (:dateFin is null or p.dateEcheance <= :dateFin)
            """)
    Page<Paiement> rechercher(@Param("contratId") Long contratId,
            @Param("statut") StatutPaiement statut,
            @Param("dateDebut") LocalDate dateDebut,
            @Param("dateFin") LocalDate dateFin,
            Pageable pageable);

    @Override
    @EntityGraph(attributePaths = {"contrat", "contrat.bien", "contrat.client"})
    java.util.Optional<Paiement> findById(Long id);
}
