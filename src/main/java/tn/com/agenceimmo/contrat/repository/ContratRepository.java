package tn.com.agenceimmo.contrat.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.*;
import tn.com.agenceimmo.contrat.entity.Contrat;
import tn.com.agenceimmo.contrat.entity.StatutContrat;

import java.util.Optional;

public interface ContratRepository extends JpaRepository<Contrat, Long>, JpaSpecificationExecutor<Contrat> {

    @Override
    @EntityGraph(attributePaths = {"bien.proprietaire", "client", "agent"})
    Page<Contrat> findAll(Specification<Contrat> specification, Pageable pageable);

    // RG-K1 : contrat actif d'un bien
    boolean existsByBienIdAndStatut(Long bienId, StatutContrat statut);

    // RG-B6 : un bien ayant au moins un contrat a un historique
    boolean existsByBienId(Long bienId);

    // RG-C3 : un client ayant au moins un contrat a un historique
    boolean existsByClientId(Long clientId);

    long countByStatut(StatutContrat statut);

    // Espace client : seuls les contrats signés sont visibles
    @EntityGraph(attributePaths = {"bien.proprietaire", "client", "agent"})
    Page<Contrat> findByClientIdAndStatutNot(Long clientId, StatutContrat statut, Pageable pageable);

    Optional<Contrat> findByIdAndClientIdAndStatutNot(Long id, Long clientId, StatutContrat statut);
}
