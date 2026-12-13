package tn.com.agenceimmo.paiement.dto;

import org.springframework.format.annotation.DateTimeFormat;
import tn.com.agenceimmo.paiement.entity.StatutPaiement;

import java.time.LocalDate;

/**
 * Critères des listes d'échéances, tous facultatifs et combinables.
 * du / au portent sur la date d'échéance ; impayes : EN_RETARD ou PARTIEL ; nonSoldees : tout sauf PAYE.
 */
public record EcheanceFiltreDTO(
        Long contratId,
        Long clientId,
        Long bienId,
        StatutPaiement statut,
        Integer mois,
        Integer annee,
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate du,
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate au,
        Boolean impayes,
        Boolean nonSoldees
) {

    public EcheanceFiltreDTO impayesSeulement() {
        return new EcheanceFiltreDTO(contratId, clientId, bienId, null, mois, annee, du, au, true, nonSoldees);
    }

    public EcheanceFiltreDTO nonSoldeesEntre(LocalDate debut, LocalDate fin) {
        return new EcheanceFiltreDTO(contratId, clientId, bienId, null, mois, annee, debut, fin, impayes, true);
    }
}
