package tn.com.agenceimmo.visite.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.*;
import tn.com.agenceimmo.tableaubord.dto.TableauBordDTO;
import tn.com.agenceimmo.visite.dto.VisitesParBienEtMoisDTO;
import tn.com.agenceimmo.visite.entity.StatutVisite;
import tn.com.agenceimmo.visite.entity.Visite;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface VisiteRepository extends JpaRepository<Visite, Long>, JpaSpecificationExecutor<Visite> {

    @Override
    @EntityGraph(attributePaths = {"bien", "client", "agent"})
    Page<Visite> findAll(Specification<Visite> specification, Pageable pageable);

    @Override
    @EntityGraph(attributePaths = {"bien", "client", "agent"})
    Optional<Visite> findById(Long id);

    // RG-B6 : un bien visité (ou demandé en visite) a un historique
    boolean existsByBienId(Long bienId);

    // RG-C3 : un client ayant au moins une visite (même une simple demande) a un historique
    boolean existsByClientId(Long clientId);

    // Un client n'a qu'une visite en cours (demandée ou planifiée) par bien
    boolean existsByClientIdAndBienIdAndStatutIn(Long clientId, Long bienId, Collection<StatutVisite> statuts);

    // Espace client : ses visites, et une visite à condition qu'elle soit la sienne
    @EntityGraph(attributePaths = {"bien", "client", "agent"})
    Page<Visite> findByClientId(Long clientId, Pageable pageable);

    @EntityGraph(attributePaths = {"bien", "client", "agent"})
    Optional<Visite> findByIdAndClientId(Long id, Long clientId);

    // Planning d'un agent sur une période (requête dérivée)
    @EntityGraph(attributePaths = {"bien", "client", "agent"})
    List<Visite> findByAgentIdAndDateHeureBetween(Long agentId, LocalDateTime debut, LocalDateTime fin, Sort sort);

    // Planning d'un bien : ses visites classées par date (requête dérivée)
    @EntityGraph(attributePaths = {"bien", "client", "agent"})
    List<Visite> findByBienIdOrderByDateHeureDesc(Long bienId);

    /**
     * RG-V2 et RG-V3 : visites planifiées ou effectuées du même bien ou du même agent dont le créneau
     * croise [debut, fin[. Deux créneaux se chevauchent si chacun commence avant la fin de l'autre.
     * Les demandes non confirmées n'occupent pas de créneau. agentId null : seul le bien est vérifié.
     * La visite en cours de modification (exclueId) est ignorée.
     */
    @Query("""
            select v from Visite v join fetch v.bien left join fetch v.agent a
            where v.statut in (tn.com.agenceimmo.visite.entity.StatutVisite.PLANIFIEE,
                               tn.com.agenceimmo.visite.entity.StatutVisite.EFFECTUEE)
              and (v.bien.id = :bienId or a.id = :agentId)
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

    // Statistiques : visites planifiées ou effectuées groupées par bien et par mois (agentId null : tous)
    @Query("""
            select new tn.com.agenceimmo.visite.dto.VisitesParBienEtMoisDTO(
                b.id, b.reference, year(v.dateHeure), month(v.dateHeure), count(v))
            from Visite v join v.bien b
            where v.statut in (tn.com.agenceimmo.visite.entity.StatutVisite.PLANIFIEE,
                               tn.com.agenceimmo.visite.entity.StatutVisite.EFFECTUEE)
              and (:agentId is null or v.agent.id = :agentId)
              and v.dateHeure >= :debut and v.dateHeure < :fin
            group by b.id, b.reference, year(v.dateHeure), month(v.dateHeure)
            order by year(v.dateHeure), month(v.dateHeure), count(v) desc""")
    List<VisitesParBienEtMoisDTO> compterParBienEtParMois(Long agentId, LocalDateTime debut, LocalDateTime fin);

    long countByStatutAndDateHeureGreaterThanEqual(StatutVisite statut, LocalDateTime depuis);

    // Tableau de bord : visites par mois et par statut, sur [debut, fin[
    @Query("""
            select new tn.com.agenceimmo.tableaubord.dto.TableauBordDTO$CompteMois(
                year(v.dateHeure), month(v.dateHeure), v.statut, count(v))
            from Visite v where v.dateHeure >= :debut and v.dateHeure < :fin
            group by year(v.dateHeure), month(v.dateHeure), v.statut""")
    List<TableauBordDTO.CompteMois> compterParMoisEtStatut(LocalDateTime debut, LocalDateTime fin);
}
