package tn.com.agenceimmo.visite.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.*;
import tn.com.agenceimmo.visite.dto.VisitesParBienEtMoisDTO;
import tn.com.agenceimmo.visite.entity.Visite;

import java.time.LocalDateTime;
import java.util.List;

public interface VisiteRepository extends JpaRepository<Visite, Long>, JpaSpecificationExecutor<Visite> {

    @Override
    @EntityGraph(attributePaths = {"bien", "client", "agent"})
    Page<Visite> findAll(Specification<Visite> specification, Pageable pageable);

    boolean existsByBienId(Long bienId);

    // Planning d'un agent sur une période (requête dérivée)
    @EntityGraph(attributePaths = {"bien", "client", "agent"})
    List<Visite> findByAgentIdAndDateHeureBetween(Long agentId, LocalDateTime debut, LocalDateTime fin, Sort sort);

    // Planning d'un bien : ses visites classées par date (requête dérivée)
    @EntityGraph(attributePaths = {"bien", "client", "agent"})
    List<Visite> findByBienIdOrderByDateHeureAsc(Long bienId);

    /**
     * RG-V2 et RG-V3 : visites non annulées du même bien ou du même agent dont le créneau croise [debut, fin[.
     * Deux créneaux se chevauchent si chacun commence avant la fin de l'autre.
     * La visite en cours de reprogrammation (exclueId) est ignorée.
     */
    @Query("""
            select v from Visite v join fetch v.bien join fetch v.agent
            where v.statut <> tn.com.agenceimmo.visite.entity.StatutVisite.ANNULEE
              and (v.bien.id = :bienId or v.agent.id = :agentId)
              and (:exclueId is null or v.id <> :exclueId)
              and v.dateHeure < :fin
              and :debut < v.dateHeure + (v.dureeMinutes) minute
            order by v.dateHeure""")
    List<Visite> trouverChevauchements(Long bienId, Long agentId, LocalDateTime debut, LocalDateTime fin,
            Long exclueId);

    // Visites planifiées entre deux instants, pour la page d'accueil (agentId null : toutes)
    @Query("""
            select v from Visite v join fetch v.bien join fetch v.client join fetch v.agent
            where v.statut = tn.com.agenceimmo.visite.entity.StatutVisite.PLANIFIEE
              and (:agentId is null or v.agent.id = :agentId)
              and v.dateHeure >= :debut and v.dateHeure < :fin
            order by v.dateHeure""")
    List<Visite> planifieesEntre(Long agentId, LocalDateTime debut, LocalDateTime fin);

    // Statistiques : visites non annulées groupées par bien et par mois (agentId null : tous les agents)
    @Query("""
            select new tn.com.agenceimmo.visite.dto.VisitesParBienEtMoisDTO(
                b.id, b.reference, year(v.dateHeure), month(v.dateHeure), count(v))
            from Visite v join v.bien b
            where v.statut <> tn.com.agenceimmo.visite.entity.StatutVisite.ANNULEE
              and (:agentId is null or v.agent.id = :agentId)
              and v.dateHeure >= :debut and v.dateHeure < :fin
            group by b.id, b.reference, year(v.dateHeure), month(v.dateHeure)
            order by year(v.dateHeure), month(v.dateHeure), count(v) desc""")
    List<VisitesParBienEtMoisDTO> compterParBienEtParMois(Long agentId, LocalDateTime debut, LocalDateTime fin);
}
