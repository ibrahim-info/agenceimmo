package tn.com.agenceimmo.contrat.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.com.agenceimmo.bien.entity.Bien;
import tn.com.agenceimmo.bien.entity.StatutBien;
import tn.com.agenceimmo.bien.entity.TypeOffre;
import tn.com.agenceimmo.bien.repository.BienRepository;
import tn.com.agenceimmo.commun.exception.DonneesInvalidesException;
import tn.com.agenceimmo.commun.exception.RegleMetierException;
import tn.com.agenceimmo.commun.exception.RessourceIntrouvableException;
import tn.com.agenceimmo.contrat.dto.*;
import tn.com.agenceimmo.contrat.entity.Contrat;
import tn.com.agenceimmo.contrat.entity.StatutContrat;
import tn.com.agenceimmo.contrat.repository.ContratRepository;
import tn.com.agenceimmo.utilisateur.entity.Agent;
import tn.com.agenceimmo.utilisateur.entity.Client;
import tn.com.agenceimmo.utilisateur.entity.RoleUtilisateur;
import tn.com.agenceimmo.utilisateur.entity.Utilisateur;
import tn.com.agenceimmo.utilisateur.repository.UtilisateurRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ContratService {

    private final ContratRepository contratRepository;
    private final BienRepository bienRepository;
    private final UtilisateurRepository utilisateurRepository;

    public Page<ContratResponseDTO> rechercher(ContratFiltreDTO filtre, Pageable pageable) {
        return contratRepository.rechercher(filtre.statut(), filtre.bienId(), filtre.clientId(),
                filtre.typeOffre(), pageable).map(ContratResponseDTO::de);
    }

    public ContratResponseDTO consulter(Long id) {
        return ContratResponseDTO.de(charger(id));
    }

    public ContratReferencesDTO references() {
        List<ContratReferencesDTO.BienOption> biens = bienRepository.findAllByStatutIn(
                        List.of(StatutBien.DISPONIBLE, StatutBien.RESERVE))
                .stream()
                .map(bien -> new ContratReferencesDTO.BienOption(
                        bien.getId(),
                        bien.getReference(),
                        bien.getTitre(),
                        bien.getTypeOffre(),
                        bien.getTypeOffre() == TypeOffre.VENTE ? bien.getPrixVente() : bien.getLoyerMensuel()))
                .toList();
        return new ContratReferencesDTO(
                biens,
                personnesActives(RoleUtilisateur.CLIENT),
                personnesActives(RoleUtilisateur.AGENT));
    }

    @Transactional
    public ContratResponseDTO creer(ContratRequestDTO dto) {
        Contrat contrat = new Contrat();
        appliquer(dto, contrat);
        return ContratResponseDTO.de(contratRepository.save(contrat));
    }

    @Transactional
    public ContratResponseDTO modifier(Long id, ContratRequestDTO dto) {
        Contrat contrat = charger(id);
        if (contrat.getStatut() != StatutContrat.BROUILLON) {
            throw new RegleMetierException("Seul un contrat brouillon peut être modifié.");
        }
        appliquer(dto, contrat);
        return ContratResponseDTO.de(contrat);
    }

    @Transactional
    public ContratResponseDTO changerStatut(Long id, StatutContrat nouveauStatut) {
        Contrat contrat = charger(id);
        StatutContrat actuel = contrat.getStatut();
        if (actuel == nouveauStatut) {
            return ContratResponseDTO.de(contrat);
        }

        if (actuel == StatutContrat.BROUILLON && nouveauStatut == StatutContrat.SIGNE) {
            signer(contrat);
        } else if (actuel == StatutContrat.BROUILLON && nouveauStatut == StatutContrat.RESILIE) {
            contrat.setStatut(StatutContrat.RESILIE);
        } else if (actuel == StatutContrat.SIGNE && nouveauStatut == StatutContrat.TERMINE) {
            terminer(contrat);
        } else if (actuel == StatutContrat.SIGNE && nouveauStatut == StatutContrat.RESILIE) {
            resilier(contrat);
        } else {
            throw new RegleMetierException("Transition de statut de contrat impossible : "
                    + actuel + " vers " + nouveauStatut + ".");
        }
        return ContratResponseDTO.de(contrat);
    }

    @Transactional
    public void supprimer(Long id) {
        Contrat contrat = charger(id);
        if (contrat.getStatut() != StatutContrat.BROUILLON) {
            throw new RegleMetierException("Seul un contrat brouillon peut être supprimé.");
        }
        contratRepository.delete(contrat);
    }

    private void signer(Contrat contrat) {
        Bien bien = contrat.getBien();
        if (!bien.getStatut().estContractualisable()) {
            throw new RegleMetierException("Ce bien n'est plus disponible pour un contrat.");
        }
        if (bien.getTypeOffre() != contrat.getTypeOffre()) {
            throw new RegleMetierException("Le type d'offre du bien a changé depuis la préparation du contrat.");
        }
        if (contratRepository.existsByBienIdAndStatut(bien.getId(), StatutContrat.SIGNE)) {
            throw new RegleMetierException("Un contrat signé existe déjà pour ce bien.");
        }

        contrat.setStatutBienAvantSignature(bien.getStatut());
        contrat.setDateSignature(LocalDate.now());
        contrat.setStatut(StatutContrat.SIGNE);
        bien.setStatut(contrat.getTypeOffre() == TypeOffre.VENTE ? StatutBien.VENDU : StatutBien.LOUE);
    }

    private void terminer(Contrat contrat) {
        if (contrat.getTypeOffre() != TypeOffre.LOCATION) {
            throw new RegleMetierException("Seul un contrat de location peut être terminé.");
        }
        if (contrat.getDateFin().isAfter(LocalDate.now())) {
            throw new RegleMetierException("Le contrat ne peut être terminé avant sa date de fin.");
        }
        contrat.setStatut(StatutContrat.TERMINE);
        contrat.getBien().setStatut(StatutBien.DISPONIBLE);
    }

    private void resilier(Contrat contrat) {
        contrat.setStatut(StatutContrat.RESILIE);
        if (contrat.getDateSignature() != null) {
            StatutBien statutAvant = contrat.getStatutBienAvantSignature();
            contrat.getBien().setStatut(statutAvant == null ? StatutBien.DISPONIBLE : statutAvant);
        }
    }

    private void appliquer(ContratRequestDTO dto, Contrat contrat) {
        Bien bien = bienRepository.findById(dto.bienId())
                .orElseThrow(() -> new RessourceIntrouvableException("Bien introuvable : " + dto.bienId()));
        if (!bien.getStatut().estContractualisable()) {
            throw new RegleMetierException("Le bien doit être disponible ou réservé pour préparer un contrat.");
        }
        verifierDates(dto, bien.getTypeOffre());

        contrat.setBien(bien);
        contrat.setClient(chargerClient(dto.clientId()));
        contrat.setAgent(chargerAgent(dto.agentId()));
        contrat.setTypeOffre(bien.getTypeOffre());
        contrat.setMontant(dto.montant());
        contrat.setDateDebut(dto.dateDebut());
        contrat.setDateFin(dto.dateFin());
        contrat.setNotes(dto.notes() == null || dto.notes().isBlank() ? null : dto.notes().trim());
    }

    private void verifierDates(ContratRequestDTO dto, TypeOffre typeOffre) {
        if (typeOffre == TypeOffre.LOCATION) {
            if (dto.dateFin() == null || !dto.dateFin().isAfter(dto.dateDebut())) {
                throw new DonneesInvalidesException(Map.of("dateFin",
                        "La date de fin d'une location doit être postérieure à la date de début."));
            }
        } else if (dto.dateFin() != null) {
            throw new DonneesInvalidesException(Map.of("dateFin",
                    "Un contrat de vente ne possède pas de date de fin."));
        }
    }

    private Client chargerClient(Long id) {
        Utilisateur utilisateur = utilisateurRepository.findById(id)
                .orElseThrow(() -> new RessourceIntrouvableException("Client introuvable : " + id));
        if (!(utilisateur instanceof Client client)) {
            throw new RegleMetierException("L'utilisateur indiqué n'est pas un client.");
        }
        if (!client.isActif()) {
            throw new RegleMetierException("Un client inactif ne peut pas être associé à un contrat.");
        }
        return client;
    }

    private Agent chargerAgent(Long id) {
        Utilisateur utilisateur = utilisateurRepository.findById(id)
                .orElseThrow(() -> new RessourceIntrouvableException("Agent introuvable : " + id));
        if (!(utilisateur instanceof Agent agent)) {
            throw new RegleMetierException("L'utilisateur indiqué n'est pas un agent.");
        }
        if (!agent.isActif()) {
            throw new RegleMetierException("Un agent inactif ne peut pas être associé à un contrat.");
        }
        return agent;
    }

    private List<ContratReferencesDTO.PersonneOption> personnesActives(RoleUtilisateur role) {
        return utilisateurRepository.findAllByRoleAndActifTrue(role).stream()
                .map(utilisateur -> new ContratReferencesDTO.PersonneOption(
                        utilisateur.getId(),
                        (utilisateur.getPrenom() == null ? "" : utilisateur.getPrenom() + " ")
                                + (utilisateur.getNom() == null ? "" : utilisateur.getNom()),
                        utilisateur.getEmail()))
                .toList();
    }

    private Contrat charger(Long id) {
        return contratRepository.findById(id)
                .orElseThrow(() -> new RessourceIntrouvableException("Contrat introuvable : " + id));
    }
}
