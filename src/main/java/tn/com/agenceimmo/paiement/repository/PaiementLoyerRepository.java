package tn.com.agenceimmo.paiement.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.*;
import tn.com.agenceimmo.paiement.entity.PaiementLoyer;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface PaiementLoyerRepository extends JpaRepository<PaiementLoyer, Long>, JpaSpecificationExecutor<PaiementLoyer> {

    // Échéancier d'un contrat de location, dans l'ordre chronologique
    @EntityGraph(attributePaths = "encaissements")
    List<PaiementLoyer> findByContratLocationIdOrderByAnneeAscMoisAsc(Long contratId);

    // Listes filtrées (échéances, impayés, prochaines échéances) avec le contrat, son bien et son locataire
    @Override
    @EntityGraph(attributePaths = {"contratLocation.bien.proprietaire", "contratLocation.client"})
    Page<PaiementLoyer> findAll(Specification<PaiementLoyer> specification, Pageable pageable);

    @EntityGraph(attributePaths = {"contratLocation.bien.proprietaire", "contratLocation.client", "encaissements"})
    Optional<PaiementLoyer> findWithContexteById(Long id);

    /**
     * RG-L3 : échéances dont la date est dépassée et qui ne sont pas soldées. Même règle que
     * PaiementLoyer.actualiserStatut ; la version et la date de modification avancent comme pour une mise à jour.
     */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update PaiementLoyer p
            set p.statut = tn.com.agenceimmo.paiement.entity.StatutPaiement.EN_RETARD,
                p.version = p.version + 1, p.dateModification = :maintenant
            where p.statut in (tn.com.agenceimmo.paiement.entity.StatutPaiement.EN_ATTENTE,
                               tn.com.agenceimmo.paiement.entity.StatutPaiement.PARTIEL)
              and p.dateEcheance < :aujourdhui""")
    int marquerRetards(LocalDate aujourdhui, LocalDateTime maintenant);

    // Loyers dus et payés pour les échéances d'une période : { total dû, total payé }
    @Query("""
            select coalesce(sum(p.montantDu), 0), coalesce(sum(p.montantPaye), 0)
            from PaiementLoyer p where p.dateEcheance between :du and :au""")
    List<Object[]> totauxSurPeriode(LocalDate du, LocalDate au);

    // Échéances d'une période par statut : { statut, nombre, total dû, total payé }
    @Query("""
            select p.statut, count(p), coalesce(sum(p.montantDu), 0), coalesce(sum(p.montantPaye), 0)
            from PaiementLoyer p where p.dateEcheance between :du and :au
            group by p.statut""")
    List<Object[]> parStatutSurPeriode(LocalDate du, LocalDate au);

    // Loyers dus et payés par mois d'échéance : { année, mois, total dû, total payé }
    @Query("""
            select year(p.dateEcheance), month(p.dateEcheance), coalesce(sum(p.montantDu), 0), coalesce(sum(p.montantPaye), 0)
            from PaiementLoyer p where p.dateEcheance between :du and :au
            group by year(p.dateEcheance), month(p.dateEcheance)""")
    List<Object[]> totauxParMoisEcheance(LocalDate du, LocalDate au);

    // Impayés à ce jour (en retard ou partiels) : { nombre, reste à payer }
    @Query("""
            select count(p), coalesce(sum(p.montantDu - p.montantPaye), 0)
            from PaiementLoyer p
            where p.statut in (tn.com.agenceimmo.paiement.entity.StatutPaiement.EN_RETARD,
                               tn.com.agenceimmo.paiement.entity.StatutPaiement.PARTIEL)""")
    List<Object[]> impayes();
}
