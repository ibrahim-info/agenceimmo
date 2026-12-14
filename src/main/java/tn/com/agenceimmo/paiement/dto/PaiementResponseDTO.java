package tn.com.agenceimmo.paiement.dto;

import tn.com.agenceimmo.contrat.entity.Contrat;
import tn.com.agenceimmo.paiement.entity.ModePaiement;
import tn.com.agenceimmo.paiement.entity.Paiement;
import tn.com.agenceimmo.paiement.entity.StatutPaiement;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record PaiementResponseDTO(
        Long id,
        Long contratId,
        Long bienId,
        String referenceBien,
        String clientNomComplet,
        BigDecimal montant,
        LocalDate dateEcheance,
        LocalDate datePaiement,
        ModePaiement modePaiement,
        StatutPaiement statut,
        LocalDateTime dateCreation
) {
    public static PaiementResponseDTO de(Paiement paiement) {
        Contrat contrat = paiement.getContrat();
        return new PaiementResponseDTO(
                paiement.getId(),
                contrat.getId(),
                contrat.getBien().getId(),
                contrat.getBien().getReference(),
                (contrat.getClient().getPrenom() == null ? "" : contrat.getClient().getPrenom() + " ")
                        + (contrat.getClient().getNom() == null ? "" : contrat.getClient().getNom()),
                paiement.getMontant(),
                paiement.getDateEcheance(),
                paiement.getDatePaiement(),
                paiement.getModePaiement(),
                paiement.getStatut(),
                paiement.getDateCreation()
        );
    }
}
