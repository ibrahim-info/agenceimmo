package tn.com.agenceimmo.visite.service;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.com.agenceimmo.bien.entity.Bien;
import tn.com.agenceimmo.commun.exception.*;
import tn.com.agenceimmo.security.UtilisateurConnecte;
import tn.com.agenceimmo.utilisateur.entity.Agent;
import tn.com.agenceimmo.utilisateur.entity.Client;
import tn.com.agenceimmo.utilisateur.entity.RoleUtilisateur;
import tn.com.agenceimmo.visite.dto.*;
import tn.com.agenceimmo.visite.entity.StatutVisite;
import tn.com.agenceimmo.visite.entity.Visite;
import tn.com.agenceimmo.visite.repository.VisiteRepository;
import tn.com.agenceimmo.visite.repository.VisiteSpecifications;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.Map;

/**
 * Module Visites (cahier des charges, section 8.4).
 * Droits (section 3.6) : l'administrateur gère toutes les visites, l'agent uniquement les siennes.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class VisiteService {

    private static final DateTimeFormatter HEURE = DateTimeFormatter.ofPattern("HH:mm");

    private final VisiteRepository visiteRepository;
    private final EntityManager entityManager;

    public Page<VisiteResponseDTO> rechercher(VisiteFiltreDTO filtre, UtilisateurConnecte utilisateur,
            Pageable pageable) {
        VisiteFiltreDTO filtreApplique = estAgent(utilisateur) ? filtre.avecAgent(utilisateur.id()) : filtre;
        return visiteRepository.findAll(VisiteSpecifications.selon(filtreApplique), pageable)
                .map(VisiteResponseDTO::de);
    }

    public VisiteResponseDTO consulter(Long id, UtilisateurConnecte utilisateur) {
        return VisiteResponseDTO.de(chargerAutorisee(id, utilisateur));
    }

    // Planning d'un agent sur une période
    public List<VisiteResponseDTO> planningAgent(Long agentId, LocalDateTime debut, LocalDateTime fin,
            UtilisateurConnecte utilisateur) {
        verifierAgentAutorise(agentId, utilisateur);
        verifierPeriode(debut, fin);
        return visiteRepository.findByAgentIdAndDateHeureBetween(agentId, debut, fin, Sort.by("dateHeure"))
                .stream().map(VisiteResponseDTO::de).toList();
    }

    // Planning d'un bien : visible par tout le back-office pour repérer les créneaux déjà pris
    public List<VisiteResponseDTO> planningBien(Long bienId) {
        return visiteRepository.findByBienIdOrderByDateHeureAsc(bienId).stream()
                .map(VisiteResponseDTO::de).toList();
    }

    // Visites planifiées du jour et de la semaine en cours (lundi à dimanche)
    public AgendaDTO agenda(UtilisateurConnecte utilisateur) {
        Long agentId = estAgent(utilisateur) ? utilisateur.id() : null;
        LocalDate aujourdhui = LocalDate.now();
        LocalDate lundi = aujourdhui.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        return new AgendaDTO(
                planifiees(agentId, aujourdhui.atStartOfDay(), aujourdhui.plusDays(1).atStartOfDay()),
                planifiees(agentId, lundi.atStartOfDay(), lundi.plusWeeks(1).atStartOfDay()));
    }

    // Visites par bien et par mois ; un agent ne voit que les siennes
    public List<VisitesParBienEtMoisDTO> statistiquesParBienEtMois(LocalDateTime debut, LocalDateTime fin,
            UtilisateurConnecte utilisateur) {
        verifierPeriode(debut, fin);
        Long agentId = estAgent(utilisateur) ? utilisateur.id() : null;
        return visiteRepository.compterParBienEtParMois(agentId, debut, fin);
    }

    @Transactional
    public VisiteResponseDTO planifier(VisiteRequestDTO dto, UtilisateurConnecte utilisateur) {
        Visite visite = new Visite();
        appliquer(dto, visite, utilisateur);
        return VisiteResponseDTO.de(visiteRepository.save(visite));
    }

    // Reprogrammation : mêmes contrôles qu'à la planification
    @Transactional
    public VisiteResponseDTO reprogrammer(Long id, VisiteRequestDTO dto, UtilisateurConnecte utilisateur) {
        Visite visite = chargerAutorisee(id, utilisateur);
        verifierModifiable(visite);
        appliquer(dto, visite, utilisateur);
        return VisiteResponseDTO.de(visite);
    }

    // RG-V5 et RG-V6
    @Transactional
    public VisiteResponseDTO cloturer(Long id, ClotureRequestDTO dto, UtilisateurConnecte utilisateur) {
        Visite visite = chargerAutorisee(id, utilisateur);
        verifierModifiable(visite);
        if (visite.getDateHeure().isAfter(LocalDateTime.now())) {
            throw new RegleMetierException("Une visite ne peut être marquée effectuée qu'une fois son créneau commencé.");
        }
        visite.setStatut(StatutVisite.EFFECTUEE);
        visite.setInteresse(dto.interesse());
        if (dto.commentaire() != null) {
            visite.setCommentaire(dto.commentaire());
        }
        return VisiteResponseDTO.de(visite);
    }

    // RG-V5 : le motif est obligatoire (vérifié par AnnulationRequestDTO)
    @Transactional
    public VisiteResponseDTO annuler(Long id, String motif, UtilisateurConnecte utilisateur) {
        Visite visite = chargerAutorisee(id, utilisateur);
        verifierModifiable(visite);
        visite.setStatut(StatutVisite.ANNULEE);
        visite.setMotifAnnulation(motif.trim());
        return VisiteResponseDTO.de(visite);
    }

    // RG-V7 : seul le commentaire reste modifiable après la clôture ou l'annulation
    @Transactional
    public VisiteResponseDTO modifierCommentaire(Long id, String commentaire, UtilisateurConnecte utilisateur) {
        Visite visite = chargerAutorisee(id, utilisateur);
        visite.setCommentaire(commentaire);
        return VisiteResponseDTO.de(visite);
    }

    // Seule une visite PLANIFIEE peut être supprimée ; les autres font partie de l'historique
    @Transactional
    public void supprimer(Long id, UtilisateurConnecte utilisateur) {
        Visite visite = chargerAutorisee(id, utilisateur);
        if (visite.getStatut() != StatutVisite.PLANIFIEE) {
            throw new RegleMetierException("Seule une visite planifiée peut être supprimée.");
        }
        visiteRepository.delete(visite);
    }

    private void appliquer(VisiteRequestDTO dto, Visite visite, UtilisateurConnecte utilisateur) {
        verifierAgentAutorise(dto.agentId(), utilisateur);
        // Verrou sur le bien puis sur l'agent : deux planifications simultanées sur l'un d'eux
        // sont traitées l'une après l'autre, la seconde voit donc la première (RG-V2, RG-V3)
        Bien bien = chargerBienDisponible(dto.bienId());
        Agent agent = chargerAgentActif(dto.agentId());
        Client client = chargerClientActif(dto.clientId());
        int duree = dto.dureeMinutes() != null ? dto.dureeMinutes() : Visite.DUREE_PAR_DEFAUT;

        verifierCreneauLibre(bien, agent, dto.dateHeure(), dto.dateHeure().plusMinutes(duree), visite.getId());

        visite.setBien(bien);
        visite.setAgent(agent);
        visite.setClient(client);
        visite.setDateHeure(dto.dateHeure());
        visite.setDureeMinutes(duree);
        if (dto.commentaire() != null) {
            visite.setCommentaire(dto.commentaire());
        }
    }

    // RG-V2 et RG-V3
    private void verifierCreneauLibre(Bien bien, Agent agent, LocalDateTime debut, LocalDateTime fin,
            Long visiteExclue) {
        List<Visite> conflits = visiteRepository.trouverChevauchements(bien.getId(), agent.getId(), debut, fin,
                visiteExclue);
        if (conflits.isEmpty()) {
            return;
        }
        Visite conflit = conflits.getFirst();
        String creneau = " a déjà une visite entre " + conflit.getDateHeure().format(HEURE)
                + " et " + conflit.getDateHeureFin().format(HEURE) + ".";
        if (conflit.getAgent().getId().equals(agent.getId())) {
            throw new RegleMetierException("L'agent " + VisiteResponseDTO.nomComplet(agent).trim() + creneau);
        }
        throw new RegleMetierException("Le bien " + bien.getReference() + creneau);
    }

    // RG-V1
    private Bien chargerBienDisponible(Long id) {
        Bien bien = entityManager.find(Bien.class, id, LockModeType.PESSIMISTIC_WRITE);
        if (bien == null) {
            throw new RessourceIntrouvableException("Bien introuvable : " + id);
        }
        if (!bien.getStatut().estVisitable()) {
            throw new RegleMetierException("Le bien " + bien.getReference() + " est au statut " + bien.getStatut()
                    + " : seul un bien disponible peut être visité.");
        }
        return bien;
    }

    private Agent chargerAgentActif(Long id) {
        Agent agent = entityManager.find(Agent.class, id, LockModeType.PESSIMISTIC_WRITE);
        if (agent == null) {
            throw new RessourceIntrouvableException("Agent introuvable : " + id);
        }
        if (!agent.isActif()) {
            throw new RegleMetierException("Cet agent est désactivé : aucune visite ne peut lui être attribuée.");
        }
        return agent;
    }

    private Client chargerClientActif(Long id) {
        Client client = entityManager.find(Client.class, id);
        if (client == null) {
            throw new RessourceIntrouvableException("Client introuvable : " + id);
        }
        if (!client.isActif()) {
            throw new RegleMetierException("Ce client est désactivé : aucune visite ne peut être planifiée pour lui.");
        }
        return client;
    }

    // RG-V5 et RG-V7
    private void verifierModifiable(Visite visite) {
        if (!visite.getStatut().estModifiable()) {
            throw new RegleMetierException("Une visite au statut " + visite.getStatut()
                    + " n'est plus modifiable, sauf son commentaire.");
        }
    }

    private Visite chargerAutorisee(Long id, UtilisateurConnecte utilisateur) {
        Visite visite = visiteRepository.findById(id)
                .orElseThrow(() -> new RessourceIntrouvableException("Visite introuvable : " + id));
        verifierAgentAutorise(visite.getAgent().getId(), utilisateur);
        return visite;
    }

    // Un agent n'agit que sur ses propres visites
    private void verifierAgentAutorise(Long agentId, UtilisateurConnecte utilisateur) {
        if (estAgent(utilisateur) && !utilisateur.id().equals(agentId)) {
            throw new AccessDeniedException("Un agent ne peut gérer que ses propres visites.");
        }
    }

    private boolean estAgent(UtilisateurConnecte utilisateur) {
        return utilisateur.role() == RoleUtilisateur.AGENT;
    }

    private void verifierPeriode(LocalDateTime debut, LocalDateTime fin) {
        if (debut.isAfter(fin)) {
            throw new DonneesInvalidesException(Map.of("fin", "La fin doit être postérieure au début"));
        }
    }

    private List<VisiteResponseDTO> planifiees(Long agentId, LocalDateTime debut, LocalDateTime fin) {
        return visiteRepository.planifieesEntre(agentId, debut, fin).stream().map(VisiteResponseDTO::de).toList();
    }
}
