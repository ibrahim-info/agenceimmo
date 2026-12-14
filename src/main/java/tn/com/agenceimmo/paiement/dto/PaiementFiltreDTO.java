package tn.com.agenceimmo.paiement.dto;

import tn.com.agenceimmo.paiement.entity.StatutPaiement;

import java.time.LocalDate;

public record PaiementFiltreDTO(
        Long contratId,
        StatutPaiement statut,
        LocalDate dateDebut,
        LocalDate dateFin
) {
}
