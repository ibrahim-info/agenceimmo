package tn.com.agenceimmo.paiement.service;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import lombok.RequiredArgsConstructor;
import org.hibernate.Hibernate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import tn.com.agenceimmo.commun.exception.*;
import tn.com.agenceimmo.commun.service.NumerotationService;
import tn.com.agenceimmo.contrat.entity.*;
import tn.com.agenceimmo.contrat.repository.ContratRepository;
import tn.com.agenceimmo.paiement.dto.*;
import tn.com.agenceimmo.paiement.dto.EcheanceResponseDTO.EncaissementDTO;
import tn.com.agenceimmo.paiement.entity.*;
import tn.com.agenceimmo.paiement.repository.EncaissementRepository;
import tn.com.agenceimmo.paiement.repository.PaiementLoyerRepository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.function.Function;

/**
 * Paiements reçus par l'agence :
 * - loyers : échéances d'un contrat de location (section 8.6), réglées par un ou plusieurs encaissements ;
 * - ventes : paiements du prix convenu d'un contrat de vente signé, cumulés jusqu'à ce prix.
 * Chaque paiement reçoit un reçu numéroté (RG-L6) ; seul un administrateur le corrige (RG-L7).
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PaiementService {

    // Contrats sur lesquels un paiement peut être reçu : signés
    private static final Set<StatutContrat> SIGNES = Set.of(StatutContrat.ACTIF, StatutContrat.TERMINE,
            StatutContrat.RESILIE);

    private final PaiementLoyerRepository paiementLoyerRepository;
    private final EncaissementRepository encaissementRepository;
    private final ContratRepository contratRepository;
    private final NumerotationService numerotationService;
    private final EntityManager entityManager;

    // ------------------------------------------------------------------ Échéances des locations

    // RG-K5, RG-L1, RG-L2 : une échéance par mois de location, dans la transaction de l'activation (RG-K8)
    @Transactional(propagation = Propagation.MANDATORY)
    public void genererEcheances(ContratLocation contrat) {
        YearMonth premierMois = YearMonth.from(contrat.getDateDebut());
        LocalDate aujourdhui = LocalDate.now();
        for (int i = 0; i < contrat.getDureeMois(); i++) {
            YearMonth mois = premierMois.plusMonths(i);
            PaiementLoyer echeance = new PaiementLoyer();
            echeance.setContratLocation(contrat);
            echeance.setMois(mois.getMonthValue());
            echeance.setAnnee(mois.getYear());
            echeance.setMontantDu(contrat.getLoyerMensuel());
            echeance.setDateEcheance(mois.atDay(contrat.getJourEcheance()));
            // Bail commencé avant sa signature : les échéances déjà passées sont tout de suite en retard (RG-L3)
            echeance.actualiserStatut(aujourdhui);
            paiementLoyerRepository.save(echeance);
        }
    }

    // RG-K9 : les échéances postérieures à la résiliation et sans aucun règlement sont annulées
    @Transactional(propagation = Propagation.MANDATORY)
    public void annulerEcheancesFutures(ContratLocation contrat, LocalDate dateResiliation) {
        paiementLoyerRepository.deleteAll(paiementLoyerRepository
                .findByContratLocationIdOrderByAnneeAscMoisAsc(contrat.getId()).stream()
                .filter(e -> e.getDateEcheance().isAfter(dateResiliation) && e.getMontantPaye().signum() == 0)
                .toList());
    }

    // RG-L3 : appelée chaque nuit et au démarrage (TacheRetardsLoyers)
    @Transactional
    public int marquerRetards() {
        return paiementLoyerRepository.marquerRetards(LocalDate.now(), LocalDateTime.now());
    }

    public EcheancierDTO echeancier(Long contratId) {
        return echeancier(chargerContrat(contratId));
    }

    // Espace client : uniquement pour un contrat signé du client connecté
    public EcheancierDTO echeancierClient(Long contratId, Long clientId) {
        return echeancier(chargerContratDuClient(contratId, clientId));
    }

    public EcheanceDetailDTO echeance(Long id) {
        return EcheanceDetailDTO.de(paiementLoyerRepository.findWithContexteById(id)
                .orElseThrow(() -> new RessourceIntrouvableException("Échéance introuvable : " + id)));
    }

    // RG-L4 à RG-L6 : chaque règlement, même partiel, est cumulé et reçoit un reçu
    @Transactional
    public EcheanceResponseDTO encaisser(Long echeanceId, EncaissementRequestDTO dto) {
        PaiementLoyer echeance = paiementLoyerRepository.findById(echeanceId)
                .orElseThrow(() -> new RessourceIntrouvableException("Échéance introuvable : " + echeanceId));
        if (echeance.getStatut() == StatutPaiement.PAYE) {
            throw new RegleMetierException("Cette échéance est déjà entièrement payée.");
        }
        // RG-L5
        if (dto.montant().compareTo(echeance.getResteAPayer()) > 0) {
            throw new RegleMetierException("Le montant dépasse le reste à payer de cette échéance ("
                    + echeance.getResteAPayer().toPlainString() + " TND).");
        }

        Encaissement encaissement = nouveauPaiement(echeance.getContratLocation(), dto);
        encaissement.setPaiementLoyer(echeance);
        echeance.getEncaissements().add(encaissement);
        echeance.setMontantPaye(echeance.getMontantPaye().add(dto.montant()));
        actualiser(echeance);
        paiementLoyerRepository.flush(); // attribue l'identifiant de l'encaissement
        return EcheanceResponseDTO.de(echeance);
    }

    // ------------------------------------------------------------------ Paiements des ventes

    public SituationVenteDTO situationVente(Long contratId) {
        return situationVente(vente(chargerContrat(contratId)));
    }

    public SituationVenteDTO situationVenteClient(Long contratId, Long clientId) {
        return situationVente(vente(chargerContratDuClient(contratId, clientId)));
    }

    /**
     * Paiement du prix d'une vente signée. Comme pour les loyers, les paiements partiels se cumulent
     * et le total ne dépasse jamais le prix convenu (RG-L4, RG-L5 appliquées à la vente).
     * Le contrat est verrouillé : deux paiements simultanés ne peuvent pas dépasser le prix ensemble.
     */
    @Transactional
    public SituationVenteDTO encaisserVente(Long contratId, EncaissementRequestDTO dto) {
        Contrat contrat = entityManager.find(Contrat.class, contratId, LockModeType.PESSIMISTIC_WRITE);
        if (contrat == null) {
            throw new RessourceIntrouvableException("Contrat introuvable : " + contratId);
        }
        ContratVente vente = vente(contrat);
        if (!SIGNES.contains(vente.getStatut())) {
            throw new RegleMetierException("Le contrat doit être signé avant d'enregistrer un paiement.");
        }
        BigDecimal reste = vente.getPrixConvenu().subtract(encaissementRepository.totalPaye(contratId));
        if (reste.signum() == 0) {
            throw new RegleMetierException("Le prix de cette vente est déjà entièrement payé.");
        }
        if (dto.montant().compareTo(reste) > 0) {
            throw new RegleMetierException("Le montant dépasse le reste à payer de cette vente ("
                    + reste.toPlainString() + " TND).");
        }
        encaissementRepository.saveAndFlush(nouveauPaiement(vente, dto));
        return situationVente(vente);
    }

    // ------------------------------------------------------------------ Reçus et corrections

    public RecuDTO recu(Long encaissementId) {
        return recu(chargerEncaissement(encaissementId), PaiementDTO::de);
    }

    // Espace client : le reçu d'un de ses paiements, sans les notes internes de l'agence
    public RecuDTO recuClient(Long encaissementId, Long clientId) {
        Encaissement paiement = chargerEncaissement(encaissementId);
        if (!paiement.getContrat().getClient().getId().equals(clientId)) {
            throw new RessourceIntrouvableException("Paiement introuvable : " + encaissementId);
        }
        return recu(paiement, PaiementDTO::pourClient);
    }

    /**
     * RG-L7 : seul un administrateur corrige un paiement (montant, date, mode), avec un motif.
     * Le numéro de reçu ne change pas ; l'échéance ou la vente est recalculée et le total
     * ne peut toujours pas dépasser le montant dû (RG-L5).
     */
    @Transactional
    public RecuDTO corriger(Long encaissementId, CorrectionRequestDTO dto) {
        Encaissement paiement = chargerEncaissement(encaissementId);
        BigDecimal ecart = dto.montant().subtract(paiement.getMontant());
        if (paiement.isLoyer()) {
            PaiementLoyer echeance = paiement.getPaiementLoyer();
            if (ecart.compareTo(echeance.getResteAPayer()) > 0) {
                throw new RegleMetierException("Après correction, le total payé dépasserait le montant dû de "
                        + "l'échéance (" + echeance.getMontantDu().toPlainString() + " TND).");
            }
            echeance.setMontantPaye(echeance.getMontantPaye().add(ecart));
        } else {
            ContratVente vente = vente(entityManager.find(Contrat.class, paiement.getContrat().getId(),
                    LockModeType.PESSIMISTIC_WRITE));
            BigDecimal total = encaissementRepository.totalPaye(vente.getId()).add(ecart);
            if (total.compareTo(vente.getPrixConvenu()) > 0) {
                throw new RegleMetierException("Après correction, le total payé dépasserait le prix convenu ("
                        + vente.getPrixConvenu().toPlainString() + " TND).");
            }
        }
        paiement.setMontant(dto.montant());
        paiement.setDatePaiement(dto.datePaiement());
        paiement.setModePaiement(dto.modePaiement());
        paiement.setDateCorrection(LocalDateTime.now());
        paiement.setMotifCorrection(dto.motif().trim());
        if (paiement.isLoyer()) {
            actualiser(paiement.getPaiementLoyer());
        }
        encaissementRepository.flush();
        return recu(paiement, PaiementDTO::de);
    }

    // ------------------------------------------------------------------ Règles communes

    private Encaissement nouveauPaiement(Contrat contrat, EncaissementRequestDTO dto) {
        Encaissement paiement = new Encaissement();
        paiement.setContrat(contrat);
        paiement.setNumeroRecu(numerotationService.prochainNumero("REC"));
        paiement.setMontant(dto.montant());
        paiement.setDatePaiement(dto.datePaiement());
        paiement.setModePaiement(dto.modePaiement());
        paiement.setObservation(dto.observation());
        return paiement;
    }

    // Statut et date du dernier règlement d'une échéance, après un encaissement ou une correction
    private static void actualiser(PaiementLoyer echeance) {
        echeance.setDatePaiement(echeance.getEncaissements().stream().map(Encaissement::getDatePaiement)
                .max(Comparator.naturalOrder()).orElse(null));
        echeance.actualiserStatut(LocalDate.now());
    }

    private RecuDTO recu(Encaissement paiement, Function<Encaissement, PaiementDTO> vue) {
        Contrat contrat = paiement.getContrat();
        String agent = contrat.getAgent().getPrenom() + " " + contrat.getAgent().getNom();
        if (paiement.isLoyer()) {
            PaiementLoyer echeance = paiement.getPaiementLoyer();
            return new RecuDTO(vue.apply(paiement), echeance.getMontantDu(), echeance.getMontantPaye(),
                    echeance.getResteAPayer(), agent);
        }
        BigDecimal prix = vente(contrat).getPrixConvenu();
        BigDecimal paye = encaissementRepository.totalPaye(contrat.getId());
        return new RecuDTO(vue.apply(paiement), prix, paye, prix.subtract(paye), agent);
    }

    private SituationVenteDTO situationVente(ContratVente vente) {
        List<Encaissement> paiements = encaissementRepository.findByContratIdOrderByDatePaiementAscIdAsc(vente.getId());
        BigDecimal paye = paiements.stream().map(Encaissement::getMontant).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal reste = vente.getPrixConvenu().subtract(paye);
        StatutPaiement statut = reste.signum() == 0 ? StatutPaiement.PAYE
                : paye.signum() > 0 ? StatutPaiement.PARTIEL : StatutPaiement.EN_ATTENTE;
        return new SituationVenteDTO(vente.getPrixConvenu(), paye, reste, statut,
                paiements.stream().map(EncaissementDTO::de).toList());
    }

    private EcheancierDTO echeancier(Contrat contrat) {
        if (!(Hibernate.unproxy(contrat) instanceof ContratLocation)) {
            throw new RegleMetierException("Seuls les contrats de location ont un échéancier.");
        }
        return EcheancierDTO.de(paiementLoyerRepository.findByContratLocationIdOrderByAnneeAscMoisAsc(contrat.getId())
                .stream().map(EcheanceResponseDTO::de).toList());
    }

    // Un contrat chargé en différé est un proxy de Contrat : son type réel est lu après Hibernate.unproxy
    private static ContratVente vente(Contrat contrat) {
        if (!(Hibernate.unproxy(contrat) instanceof ContratVente vente)) {
            throw new RegleMetierException("Ce contrat est une location : ses loyers se règlent dans l'échéancier.");
        }
        return vente;
    }

    private Contrat chargerContrat(Long id) {
        return contratRepository.findById(id)
                .orElseThrow(() -> new RessourceIntrouvableException("Contrat introuvable : " + id));
    }

    private Contrat chargerContratDuClient(Long contratId, Long clientId) {
        return contratRepository.findByIdAndClientIdAndStatutNot(contratId, clientId, StatutContrat.BROUILLON)
                .orElseThrow(() -> new RessourceIntrouvableException("Contrat introuvable : " + contratId));
    }

    private Encaissement chargerEncaissement(Long id) {
        return encaissementRepository.findById(id)
                .orElseThrow(() -> new RessourceIntrouvableException("Paiement introuvable : " + id));
    }
}
