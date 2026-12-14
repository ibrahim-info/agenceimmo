package tn.com.agenceimmo.paiement.dto;

import jakarta.validation.constraints.NotNull;
import tn.com.agenceimmo.paiement.entity.ModePaiement;
import tn.com.agenceimmo.paiement.entity.StatutPaiement;

public record StatutPaiementRequestDTO(
        @NotNull(message = "Le statut est obligatoire")
        StatutPaiement statut,

        ModePaiement modePaiement
) {
}
