package tn.com.agenceimmo.contrat.service;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.com.agenceimmo.bien.entity.*;
import tn.com.agenceimmo.bien.repository.BienRepository;
import tn.com.agenceimmo.commun.exception.*;
import tn.com.agenceimmo.commun.service.NumerotationService;
import tn.com.agenceimmo.contrat.dto.*;
import tn.com.agenceimmo.contrat.entity.*;
import tn.com.agenceimmo.contrat.repository.ContratRepository;
import tn.com.agenceimmo.contrat.repository.ContratSpecifications;
import tn.com.agenceimmo.paiement.service.PaiementService;
import tn.com.agenceimmo.security.UtilisateurConnecte;
import tn.com.agenceimmo.utilisateur.entity.*;
import tn.com.agenceimmo.utilisateur.repository.UtilisateurRepository;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.TreeMap;

// Chaque opération publique est une transaction : contrat, statut du bien et échéances changent ensemble (RG-K8).
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ContratService {

    private final ContratRepository contratRepository;
    private final BienRepository bienRepository;
    private final UtilisateurRepository utilisateurRepository;
    private final PaiementService paiementService;
    private final NumerotationService numerotationService;

    // RG-K6 : taux paramétrables dans application.properties
    @Value("${app.commission.taux-vente:0.03}")
    private BigDecimal tauxCommissionVente;

    @Value("${app.commission.mois-loyer:1}")
    private BigDecimal moisLoyerCommission;

    public Page<ContratResponseDTO> rechercher(ContratFiltreDTO filtre, Pageable pageable) {
        return contratRepository.findAll(ContratSpecifications.selon(filtre), pageable).map(ContratResponseDTO::de);
    }

    public ContratResponseDTO consulter(Long id) {
        return ContratResponseDTO.de(charger(id));
    }

    // Espace client : ses contrats signés, sans les brouillons
    public Page<ContratResponseDTO> contratsDuClient(Long clientId, Pageable pageable) {
        return contratRepository.findByClientIdAndStatutNot(clientId, StatutContrat.BROUILLON, pageable)
                .map(ContratResponseDTO::pourClient);
    }

    public ContratResponseDTO contratDuClient(Long id, Long clientId) {
        return contratRepository.findByIdAndClientIdAndStatutNot(id, clientId, StatutContrat.BROUILLON)
                .map(ContratResponseDTO::pourClient)
                .orElseThrow(() -> new RessourceIntrouvableException("Contrat introuvable : " + id));
    }

    // Le contrat est établi au nom de l'agent connecté, jamais au nom d'un autre
    @Transactional
    public ContratResponseDTO creer(ContratRequestDTO dto, UtilisateurConnecte auteur) {
        Contrat contrat = dto.type() == TypeOffre.VENTE ? new ContratVente() : new ContratLocation();
        appliquer(dto, contrat);
        contrat.setAgent(verifierAgent(chargerUtilisateur(auteur.id(), "Agent")));
        contrat.setNumero(numerotationService.prochainNumero("CTR"));
        return ContratResponseDTO.de(contratRepository.save(contrat));
    }

    // Seul l'agent qui a établi le brouillon peut le modifier ; l'agent du contrat ne change jamais
    @Transactional
    public ContratResponseDTO modifier(Long id, ContratRequestDTO dto, UtilisateurConnecte auteur) {
        Contrat contrat = charger(id);
        exigerBrouillon(contrat, "Seul un contrat en brouillon peut être modifié.");
        if (!contrat.getAgent().getId().equals(auteur.id())) {
            throw new RegleMetierException("Seul l'agent qui a établi ce brouillon peut le modifier.");
        }
        if (dto.type() != contrat.getType()) {
            throw new RegleMetierException("Le type d'un contrat ne peut pas être modifié : "
                    + "supprimez ce brouillon et créez un nouveau contrat.");
        }
        appliquer(dto, contrat);
        return ContratResponseDTO.de(contrat);
    }

    // RG-K7 : seul un brouillon peut être supprimé ; un contrat signé est terminé ou résilié
    @Transactional
    public void supprimer(Long id) {
        Contrat contrat = charger(id);
        exigerBrouillon(contrat, "Un contrat signé ne peut pas être supprimé : il doit être terminé ou résilié.");
        contratRepository.delete(contrat);
    }

    // Signature : RG-K1, RG-K3, RG-K5
    @Transactional
    public ContratResponseDTO activer(Long id, LocalDate dateSignature) {
        Contrat contrat = charger(id);
        exigerBrouillon(contrat, "Seul un contrat en brouillon peut être signé.");
        // Le bien, le client ou l'agent ont pu changer depuis la création du brouillon
        verifierBien(contrat.getBien(), contrat.getType());
        verifierClient(contrat.getClient());
        verifierAgent(contrat.getAgent());
        if (contratRepository.existsByBienIdAndStatut(contrat.getBien().getId(), StatutContrat.ACTIF)) {
            throw new RegleMetierException("Ce bien a déjà un contrat actif.");
        }
        if (contrat instanceof ContratVente vente && vente.getDateTransfert() != null
                && !vente.getDateTransfert().isAfter(dateSignature)) {
            throw new DonneesInvalidesException(Map.of("dateSignature",
                    "La signature doit précéder la date de transfert de propriété"));
        }

        contrat.setDateSignature(dateSignature);
        contrat.setStatut(StatutContrat.ACTIF);
        if (contrat instanceof ContratLocation location) {
            contrat.getBien().setStatut(StatutBien.LOUE);
            paiementService.genererEcheances(location);
        } else {
            contrat.getBien().setStatut(StatutBien.VENDU);
        }
        return ContratResponseDTO.de(contrat);
    }

    // Vente : transfert de propriété effectué, le bien reste VENDU. Location : terme atteint, RG-K4.
    @Transactional
    public ContratResponseDTO terminer(Long id, LocalDate dateTransfert) {
        Contrat contrat = charger(id);
        exigerActif(contrat, "Seul un contrat actif peut être terminé.");
        if (contrat instanceof ContratVente vente) {
            LocalDate transfert = dateTransfert != null ? dateTransfert : vente.getDateTransfert();
            if (transfert == null || !transfert.isAfter(vente.getDateSignature())) {
                throw new DonneesInvalidesException(Map.of("dateTransfert",
                        "La date de transfert de propriété est obligatoire et doit suivre la signature"));
            }
            vente.setDateTransfert(transfert);
        } else {
            ContratLocation location = (ContratLocation) contrat;
            if (location.getDateFin().isAfter(LocalDate.now())) {
                throw new RegleMetierException("Le bail court jusqu'au " + location.getDateFin()
                        + " : pour l'arrêter avant son terme, résiliez-le.");
            }
            contrat.getBien().setStatut(StatutBien.DISPONIBLE);
        }
        contrat.setStatut(StatutContrat.TERMINE);
        return ContratResponseDTO.de(contrat);
    }

    // RG-K4 et RG-K9
    @Transactional
    public ContratResponseDTO resilier(Long id, ResiliationRequestDTO dto) {
        Contrat contrat = charger(id);
        exigerActif(contrat, "Seul un contrat actif peut être résilié.");
        if (!(contrat instanceof ContratLocation location)) {
            throw new RegleMetierException("Un contrat de vente ne peut pas être résilié : la vente est définitive.");
        }
        if (dto.dateResiliation().isBefore(location.getDateSignature())) {
            throw new DonneesInvalidesException(Map.of("dateResiliation",
                    "La résiliation ne peut pas précéder la signature"));
        }
        location.setDateResiliation(dto.dateResiliation());
        location.setMotifResiliation(dto.motif().trim());
        location.setStatut(StatutContrat.RESILIE);
        location.getBien().setStatut(StatutBien.DISPONIBLE);
        paiementService.annulerEcheancesFutures(location, dto.dateResiliation());
        return ContratResponseDTO.de(location);
    }

    private void appliquer(ContratRequestDTO dto, Contrat contrat) {
        Map<String, String> erreurs = new TreeMap<>();
        if (contrat instanceof ContratVente vente) {
            exiger(erreurs, "prixConvenu", dto.prixConvenu(), "Le prix convenu est obligatoire");
            exiger(erreurs, "modePaiement", dto.modePaiement(), "Le mode de paiement est obligatoire");
            if (erreurs.isEmpty()) {
                vente.setPrixConvenu(dto.prixConvenu());
                vente.setModePaiement(dto.modePaiement());
                vente.setDateTransfert(dto.dateTransfert());
                // RG-K6 : pourcentage du prix de vente
                vente.setCommissionAgence(arrondir(dto.prixConvenu().multiply(tauxCommissionVente)));
            }
        } else {
            ContratLocation location = (ContratLocation) contrat;
            exiger(erreurs, "loyerMensuel", dto.loyerMensuel(), "Le loyer mensuel est obligatoire");
            exiger(erreurs, "dateDebut", dto.dateDebut(), "La date de début est obligatoire");
            exiger(erreurs, "dateFin", dto.dateFin(), "La date de fin est obligatoire");
            exiger(erreurs, "jourEcheance", dto.jourEcheance(), "Le jour d'échéance est obligatoire");
            if (dto.dateDebut() != null && dto.dateFin() != null && !dto.dateFin().isAfter(dto.dateDebut())) {
                erreurs.put("dateFin", "La date de fin doit être postérieure à la date de début");
            }
            if (erreurs.isEmpty()) {
                location.setLoyerMensuel(dto.loyerMensuel());
                location.setCaution(dto.caution() != null ? dto.caution() : BigDecimal.ZERO);
                location.setDateDebut(dto.dateDebut());
                location.setDateFin(dto.dateFin());
                location.setDureeMois(dureeEnMois(dto.dateDebut(), dto.dateFin()));
                location.setJourEcheance(dto.jourEcheance());
                // RG-K6 : un (ou plusieurs) mois de loyer
                location.setCommissionAgence(arrondir(dto.loyerMensuel().multiply(moisLoyerCommission)));
            }
        }
        if (!erreurs.isEmpty()) {
            throw new DonneesInvalidesException(erreurs);
        }

        Bien bien = bienRepository.findById(dto.bienId())
                .orElseThrow(() -> new RessourceIntrouvableException("Bien introuvable : " + dto.bienId()));
        verifierBien(bien, contrat.getType());
        contrat.setBien(bien);
        contrat.setClient(verifierClient(chargerUtilisateur(dto.clientId(), "Client")));
        contrat.setObservations(dto.observations());
    }

    // RG-B4 et RG-K2
    private void verifierBien(Bien bien, TypeOffre type) {
        if (bien.getTypeOffre() != type) {
            throw new RegleMetierException("Le bien " + bien.getReference() + " est proposé à la "
                    + (bien.getTypeOffre() == TypeOffre.VENTE ? "vente" : "location")
                    + " : le contrat doit être du même type.");
        }
        if (!bien.getStatut().estContractualisable()) {
            throw new RegleMetierException("Le bien " + bien.getReference() + " a le statut " + bien.getStatut()
                    + " : aucun contrat ne peut être établi.");
        }
    }

    private Client verifierClient(Utilisateur utilisateur) {
        if (!(utilisateur instanceof Client client) || !client.isActif()) {
            throw new RegleMetierException("Le client doit être un compte client actif.");
        }
        return client;
    }

    // Un agent devenu administrateur garde son entité Agent : son rôle est donc vérifié aussi
    private Agent verifierAgent(Utilisateur utilisateur) {
        if (!(utilisateur instanceof Agent agent) || agent.getRole() != RoleUtilisateur.AGENT || !agent.isActif()) {
            throw new RegleMetierException("L'agent doit être un compte agent actif.");
        }
        return agent;
    }

    private Utilisateur chargerUtilisateur(Long id, String libelle) {
        return utilisateurRepository.findById(id)
                .orElseThrow(() -> new RessourceIntrouvableException(libelle + " introuvable : " + id));
    }

    private Contrat charger(Long id) {
        return contratRepository.findById(id)
                .orElseThrow(() -> new RessourceIntrouvableException("Contrat introuvable : " + id));
    }

    private static void exigerBrouillon(Contrat contrat, String message) {
        if (contrat.getStatut() != StatutContrat.BROUILLON) {
            throw new RegleMetierException(message);
        }
    }

    private static void exigerActif(Contrat contrat, String message) {
        if (contrat.getStatut() != StatutContrat.ACTIF) {
            throw new RegleMetierException(message);
        }
    }

    private static void exiger(Map<String, String> erreurs, String champ, Object valeur, String message) {
        if (valeur == null) {
            erreurs.put(champ, message);
        }
    }

    // Un mois commencé compte pour un mois : du 01/01 au 31/12 → 12 mois, du 15/01 au 20/02 → 2 mois
    static int dureeEnMois(LocalDate debut, LocalDate fin) {
        LocalDate finExclue = fin.plusDays(1);
        int mois = (int) ChronoUnit.MONTHS.between(debut, finExclue);
        return debut.plusMonths(mois).isBefore(finExclue) ? mois + 1 : mois;
    }

    private static BigDecimal arrondir(BigDecimal montant) {
        return montant.setScale(3, RoundingMode.HALF_UP);
    }
}
