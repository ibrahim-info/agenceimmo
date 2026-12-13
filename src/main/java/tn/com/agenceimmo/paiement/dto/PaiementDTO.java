package tn.com.agenceimmo.paiement.dto;

import tn.com.agenceimmo.paiement.entity.Encaissement;
import tn.com.agenceimmo.paiement.entity.ModePaiementLoyer;
import tn.com.agenceimmo.paiement.entity.PaiementLoyer;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

// Ligne du journal des paiements (loyers et ventes), de l'historique d'un client et de l'export CSV
public record PaiementDTO(
        Long id,
        String numeroRecu,
        BigDecimal montant,
        LocalDate datePaiement,
        ModePaiementLoyer modePaiement,
        String observation,
        LocalDateTime dateCorrection,
        String motifCorrection,
        // Loyer seulement : échéance réglée
        Long echeanceId,
        Integer mois,
        Integer annee,
        ContexteContratDTO contrat
) {

    public static PaiementDTO de(Encaissement e) {
        PaiementLoyer echeance = e.getPaiementLoyer();
        return new PaiementDTO(e.getId(), e.getNumeroRecu(), e.getMontant(), e.getDatePaiement(), e.getModePaiement(),
                e.getObservation(), e.getDateCorrection(), e.getMotifCorrection(),
                echeance == null ? null : echeance.getId(),
                echeance == null ? null : echeance.getMois(),
                echeance == null ? null : echeance.getAnnee(),
                ContexteContratDTO.de(e.getContrat()));
    }

    // Le client ne voit pas les notes internes de l'agence
    public static PaiementDTO pourClient(Encaissement e) {
        PaiementDTO d = de(e);
        return new PaiementDTO(d.id, d.numeroRecu, d.montant, d.datePaiement, d.modePaiement, null,
                d.dateCorrection, null, d.echeanceId, d.mois, d.annee, d.contrat);
    }
}
