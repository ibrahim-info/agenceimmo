package tn.com.agenceimmo.paiement.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.*;
import tn.com.agenceimmo.paiement.entity.Encaissement;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface EncaissementRepository extends JpaRepository<Encaissement, Long>, JpaSpecificationExecutor<Encaissement> {

    // Journal des paiements (historique, export CSV) avec le contrat, son bien et son client
    @Override
    @EntityGraph(attributePaths = {"contrat.bien.proprietaire", "contrat.client", "paiementLoyer"})
    Page<Encaissement> findAll(Specification<Encaissement> specification, Pageable pageable);

    @Override
    @EntityGraph(attributePaths = {"contrat.bien.proprietaire", "contrat.client", "paiementLoyer"})
    List<Encaissement> findAll(Specification<Encaissement> specification, Sort sort);

    @Override
    @EntityGraph(attributePaths = {"contrat.bien.proprietaire", "contrat.client", "contrat.agent", "paiementLoyer"})
    Optional<Encaissement> findById(Long id);

    // Paiements du prix d'une vente, dans l'ordre chronologique
    List<Encaissement> findByContratIdOrderByDatePaiementAscIdAsc(Long contratId);

    // Total déjà réglé sur un contrat (prix d'une vente)
    @Query("select coalesce(sum(e.montant), 0) from Encaissement e where e.contrat.id = :contratId")
    BigDecimal totalPaye(Long contratId);

    // Montants reçus sur une période, par mois ; loyer = true pour les loyers, false pour les ventes
    @Query("""
            select year(e.datePaiement), month(e.datePaiement), sum(e.montant)
            from Encaissement e
            where e.datePaiement between :du and :au
              and ((:loyer = true and e.paiementLoyer is not null) or (:loyer = false and e.paiementLoyer is null))
            group by year(e.datePaiement), month(e.datePaiement)""")
    List<Object[]> totauxParMois(boolean loyer, LocalDate du, LocalDate au);

    // Loyers reçus sur une période, par propriétaire, du plus grand au plus petit
    @Query("""
            select p, sum(e.montant)
            from Encaissement e join e.contrat c join c.bien b join b.proprietaire p
            where e.paiementLoyer is not null and e.datePaiement between :du and :au
            group by p
            order by sum(e.montant) desc""")
    List<Object[]> loyersParProprietaire(LocalDate du, LocalDate au, Pageable limite);
}
