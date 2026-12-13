package tn.com.agenceimmo.visite.service;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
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
 * Module Visites (cahier des charges, section 8.4), complété par les demandes des clients :
 * DEMANDEE → PLANIFIEE (confirmation) ou REFUSEE ; PLANIFIEE → EFFECTUEE ou ANNULEE.
 * Droits (section 3.6) : l'administrateur gère toutes les visites, l'agent les siennes et les demandes
 * en attente ; le client ses propres demandes.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class VisiteService {

    private static final DateTimeFormatter HEURE = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter JOUR_HEURE = DateTimeFormatter.ofPattern("dd/MM/yyyy 'entre' HH:mm");

    private final VisiteRepository visiteRepository;
    private final EntityManager entityManager;

    // ------------------------------------------------------------------ Back-office : consultation

    public Page<VisiteResponseDTO> rechercher(VisiteFiltreDTO filtre, UtilisateurConnecte utilisateur,
            Pageable pageable) {
        Specification<Visite> critere = VisiteSpecifications.selon(filtre);
        if (estAgent(utilisateur)) {
            critere = critere.and(VisiteSpecifications.visiblesParAgent(utilisateur.id()));
        }
        return visiteRepository.findAll(critere, pageable).map(VisiteResponseDTO::de);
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

    // Historique des visites d'un bien, visible par tout le back-office (créneaux déjà pris, intérêt des clients)
    public List<VisiteResponseDTO> planningBien(Long bienId) {
        return visiteRepository.findByBienIdOrderByDateHeureDesc(bienId).stream()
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

    // ------------------------------------------------------------------ Back-office : actions

    // Planification directe par l'agence (visite organisée par téléphone, à l'agence…)
    @Transactional
    public VisiteResponseDTO planifier(VisiteRequestDTO dto, UtilisateurConnecte utilisateur) {
        Visite visite = new Visite();
        visite.setClient(chargerClientActif(dto.clientId()));
        Bien bien = chargerBienDisponible(dto.bienId());
        placer(visite, bien, agentDesigne(dto.agentId(), utilisateur), dto.dateHeure(), dto.dureeMinutes());
        visite.setStatut(StatutVisite.PLANIFIEE);
        if (dto.commentaire() != null) {
            visite.setCommentaire(dto.commentaire());
        }
        return VisiteResponseDTO.de(visiteRepository.save(visite));
    }

    // Reprogrammation d'une visite planifiée : mêmes contrôles qu'à la planification
    @Transactional
    public VisiteResponseDTO reprogrammer(Long id, VisiteRequestDTO dto, UtilisateurConnecte utilisateur) {
        Visite visite = chargerAutorisee(id, utilisateur);
        exigerStatut(visite, StatutVisite.PLANIFIEE, "Seule une visite planifiée peut être reprogrammée.");
        Long agentId = dto.agentId() != null ? dto.agentId() : visite.getAgent().getId();
        visite.setClient(chargerClientActif(dto.clientId()));
        Bien bien = chargerBienDisponible(dto.bienId());
        placer(visite, bien, agentDesigne(agentId, utilisateur), dto.dateHeure(), dto.dureeMinutes());
        if (dto.commentaire() != null) {
            visite.setCommentaire(dto.commentaire());
        }
        return VisiteResponseDTO.de(visite);
    }

    // Demande d'un client acceptée : le créneau retenu et l'agent sont contrôlés comme une planification
    @Transactional
    public VisiteResponseDTO confirmer(Long id, ConfirmationRequestDTO dto, UtilisateurConnecte utilisateur) {
        Visite visite = chargerAutorisee(id, utilisateur);
        exigerStatut(visite, StatutVisite.DEMANDEE, "Seule une demande en attente peut être confirmée.");
        verifierClientActif(visite.getClient());
        Bien bien = chargerBienDisponible(visite.getBien().getId());
        placer(visite, bien, agentDesigne(dto.agentId(), utilisateur), dto.dateHeure(), dto.dureeMinutes());
        visite.setStatut(StatutVisite.PLANIFIEE);
        return VisiteResponseDTO.de(visite);
    }

    // Demande d'un client déclinée, avec un motif que le client verra
    @Transactional
    public VisiteResponseDTO refuser(Long id, String motif, UtilisateurConnecte utilisateur) {
        Visite visite = chargerAutorisee(id, utilisateur);
        exigerStatut(visite, StatutVisite.DEMANDEE, "Seule une demande en attente peut être refusée.");
        visite.setStatut(StatutVisite.REFUSEE);
        visite.setMotifRefus(motif.trim());
        return VisiteResponseDTO.de(visite);
    }

    // RG-V5 et RG-V6
    @Transactional
    public VisiteResponseDTO cloturer(Long id, ClotureRequestDTO dto, UtilisateurConnecte utilisateur) {
        Visite visite = chargerAutorisee(id, utilisateur);
        exigerStatut(visite, StatutVisite.PLANIFIEE, "Seule une visite planifiée peut être marquée effectuée.");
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

    // RG-V5 : le motif est obligatoire (vérifié par MotifRequestDTO). Une demande se refuse, elle ne s'annule pas.
    @Transactional
    public VisiteResponseDTO annuler(Long id, String motif, UtilisateurConnecte utilisateur) {
        Visite visite = chargerAutorisee(id, utilisateur);
        exigerStatut(visite, StatutVisite.PLANIFIEE, "Seule une visite planifiée peut être annulée.");
        visite.setStatut(StatutVisite.ANNULEE);
        visite.setMotifAnnulation(motif.trim());
        return VisiteResponseDTO.de(visite);
    }

    // RG-V7 : seul le commentaire reste modifiable après la clôture, l'annulation ou le refus
    @Transactional
    public VisiteResponseDTO modifierCommentaire(Long id, String commentaire, UtilisateurConnecte utilisateur) {
        Visite visite = chargerAutorisee(id, utilisateur);
        visite.setCommentaire(commentaire);
        return VisiteResponseDTO.de(visite);
    }

    // Seule une visite planifiée par l'agence peut être supprimée (saisie erronée) ; le reste est de l'historique
    @Transactional
    public void supprimer(Long id, UtilisateurConnecte utilisateur) {
        Visite visite = chargerAutorisee(id, utilisateur);
        if (visite.getStatut() != StatutVisite.PLANIFIEE || visite.isDemandeeParClient()) {
            throw new RegleMetierException("Seule une visite planifiée par l'agence peut être supprimée ; "
                    + "une demande de client se refuse ou s'annule.");
        }
        visiteRepository.delete(visite);
    }

    // ------------------------------------------------------------------ Espace client

    public Page<VisiteResponseDTO> visitesDuClient(Long clientId, Pageable pageable) {
        return visiteRepository.findByClientId(clientId, pageable).map(VisiteResponseDTO::pourClient);
    }

    public VisiteResponseDTO visiteDuClient(Long id, Long clientId) {
        return VisiteResponseDTO.pourClient(chargerDuClient(id, clientId));
    }

    // RG-V1, RG-V2 (le créneau du bien doit être libre) et RG-V4 ; l'agent sera choisi à la confirmation
    @Transactional
    public VisiteResponseDTO demander(DemandeVisiteRequestDTO dto, Long clientId) {
        Client client = chargerClientActif(clientId);
        Bien bien = chargerBienDisponible(dto.bienId());
        if (visiteRepository.existsByClientIdAndBienIdAndStatutIn(clientId, bien.getId(), StatutVisite.EN_COURS)) {
            throw new RegleMetierException("Vous avez déjà une visite en cours pour ce bien : "
                    + "modifiez ou annulez-la plutôt que d'en demander une autre.");
        }
        Visite visite = new Visite();
        visite.setClient(client);
        visite.setStatut(StatutVisite.DEMANDEE);
        visite.setDemandeeParClient(true);
        visite.setMessageClient(texte(dto.message()));
        placer(visite, bien, null, dto.dateHeure(), null);
        return VisiteResponseDTO.pourClient(visiteRepository.save(visite));
    }

    // Tant que l'agence n'a pas répondu, le client peut changer le créneau souhaité et son message
    @Transactional
    public VisiteResponseDTO modifierDemande(Long id, DemandeVisiteRequestDTO dto, Long clientId) {
        Visite visite = chargerDuClient(id, clientId);
        exigerStatut(visite, StatutVisite.DEMANDEE,
                "Votre demande a déjà été traitée par l'agence : elle n'est plus modifiable.");
        if (!visite.getBien().getId().equals(dto.bienId())) {
            throw new RegleMetierException("Le bien d'une demande ne peut pas être changé : "
                    + "annulez-la et faites une demande pour l'autre bien.");
        }
        Bien bien = chargerBienDisponible(dto.bienId());
        visite.setMessageClient(texte(dto.message()));
        placer(visite, bien, null, dto.dateHeure(), visite.getDureeMinutes());
        return VisiteResponseDTO.pourClient(visite);
    }

    // Le client annule sa demande, ou sa visite planifiée tant qu'elle n'a pas commencé
    @Transactional
    public VisiteResponseDTO annulerParClient(Long id, String motif, Long clientId) {
        Visite visite = chargerDuClient(id, clientId);
        if (!StatutVisite.EN_COURS.contains(visite.getStatut())) {
            throw new RegleMetierException("Cette visite est déjà " + libelle(visite.getStatut()) + ".");
        }
        if (visite.getStatut() == StatutVisite.PLANIFIEE && !visite.getDateHeure().isAfter(LocalDateTime.now())) {
            throw new RegleMetierException("Une visite déjà commencée ne peut plus être annulée.");
        }
        visite.setStatut(StatutVisite.ANNULEE);
        visite.setAnnuleeParClient(true);
        visite.setMotifAnnulation(motif.trim());
        return VisiteResponseDTO.pourClient(visite);
    }

    // ------------------------------------------------------------------ Règles communes

    /**
     * Place la visite sur un créneau après avoir vérifié RG-V2 (bien libre) et, si un agent est donné,
     * RG-V3 (agent libre). Le bien et l'agent sont verrouillés au chargement : deux opérations simultanées
     * sur l'un d'eux sont traitées l'une après l'autre, la seconde voit donc la première.
     */
    private void placer(Visite visite, Bien bien, Agent agent, LocalDateTime debut, Integer dureeMinutes) {
        int duree = dureeMinutes != null ? dureeMinutes : Visite.DUREE_PAR_DEFAUT;
        verifierCreneauLibre(bien, agent, debut, debut.plusMinutes(duree), visite.getId());
        visite.setBien(bien);
        visite.setAgent(agent);
        visite.setDateHeure(debut);
        visite.setDureeMinutes(duree);
    }

    // RG-V2 et RG-V3
    private void verifierCreneauLibre(Bien bien, Agent agent, LocalDateTime debut, LocalDateTime fin,
            Long visiteExclue) {
        List<Visite> conflits = visiteRepository.trouverChevauchements(bien.getId(),
                agent == null ? null : agent.getId(), debut, fin, visiteExclue);
        if (conflits.isEmpty()) {
            return;
        }
        Visite conflit = conflits.getFirst();
        String creneau = " a déjà une visite le " + conflit.getDateHeure().format(JOUR_HEURE)
                + " et " + conflit.getDateHeureFin().format(HEURE) + ".";
        if (agent != null && conflit.getAgent() != null && conflit.getAgent().getId().equals(agent.getId())) {
            throw new RegleMetierException("L'agent " + VisiteResponseDTO.nomComplet(agent) + creneau);
        }
        throw new RegleMetierException("Le bien " + bien.getReference() + creneau);
    }

    // Un agent agit toujours en son nom ; un administrateur choisit l'agent qui accompagnera la visite
    private Agent agentDesigne(Long agentId, UtilisateurConnecte utilisateur) {
        if (estAgent(utilisateur)) {
            verifierAgentAutorise(agentId == null ? utilisateur.id() : agentId, utilisateur);
            return chargerAgentActif(utilisateur.id());
        }
        if (agentId == null) {
            throw new DonneesInvalidesException(Map.of("agentId", "Choisissez l'agent qui accompagnera la visite"));
        }
        return chargerAgentActif(agentId);
    }

    // RG-V1
    private Bien chargerBienDisponible(Long id) {
        Bien bien = entityManager.find(Bien.class, id, LockModeType.PESSIMISTIC_WRITE);
        if (bien == null) {
            throw new RessourceIntrouvableException("Bien introuvable : " + id);
        }
        if (!bien.getStatut().estVisitable()) {
            throw new RegleMetierException("Le bien " + bien.getReference() + " n'est plus disponible : "
                    + "seul un bien disponible peut être visité.");
        }
        return bien;
    }

    // Un agent devenu administrateur garde son entité Agent : son rôle est donc vérifié aussi
    private Agent chargerAgentActif(Long id) {
        Agent agent = entityManager.find(Agent.class, id, LockModeType.PESSIMISTIC_WRITE);
        if (agent == null || agent.getRole() != RoleUtilisateur.AGENT) {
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
        verifierClientActif(client);
        return client;
    }

    private static void verifierClientActif(Client client) {
        if (!client.isActif()) {
            throw new RegleMetierException("Ce client est désactivé : aucune visite ne peut être planifiée pour lui.");
        }
    }

    private static void exigerStatut(Visite visite, StatutVisite attendu, String message) {
        if (visite.getStatut() != attendu) {
            throw new RegleMetierException(message);
        }
    }

    // Un agent voit ses visites et les demandes en attente ; l'administrateur voit tout
    private Visite chargerAutorisee(Long id, UtilisateurConnecte utilisateur) {
        Visite visite = visiteRepository.findById(id)
                .orElseThrow(() -> new RessourceIntrouvableException("Visite introuvable : " + id));
        if (visite.getAgent() != null) {
            verifierAgentAutorise(visite.getAgent().getId(), utilisateur);
        }
        return visite;
    }

    // Un client ne voit que ses visites : celle d'un autre est « introuvable »
    private Visite chargerDuClient(Long id, Long clientId) {
        return visiteRepository.findByIdAndClientId(id, clientId)
                .orElseThrow(() -> new RessourceIntrouvableException("Visite introuvable : " + id));
    }

    // Un agent n'agit que sur ses propres visites
    private static void verifierAgentAutorise(Long agentId, UtilisateurConnecte utilisateur) {
        if (estAgent(utilisateur) && !utilisateur.id().equals(agentId)) {
            throw new AccessDeniedException("Un agent ne peut gérer que ses propres visites.");
        }
    }

    private static boolean estAgent(UtilisateurConnecte utilisateur) {
        return utilisateur.role() == RoleUtilisateur.AGENT;
    }

    private static void verifierPeriode(LocalDateTime debut, LocalDateTime fin) {
        if (debut.isAfter(fin)) {
            throw new DonneesInvalidesException(Map.of("fin", "La fin doit être postérieure au début"));
        }
    }

    private static String texte(String valeur) {
        return valeur == null || valeur.isBlank() ? null : valeur.trim();
    }

    private static String libelle(StatutVisite statut) {
        return switch (statut) {
            case EFFECTUEE -> "effectuée";
            case ANNULEE -> "annulée";
            case REFUSEE -> "refusée";
            default -> statut.name().toLowerCase();
        };
    }

    private List<VisiteResponseDTO> planifiees(Long agentId, LocalDateTime debut, LocalDateTime fin) {
        return visiteRepository.planifieesEntre(agentId, debut, fin).stream().map(VisiteResponseDTO::de).toList();
    }
}
