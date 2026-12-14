package tn.com.agenceimmo.paiement.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Digits;

import java.math.BigDecimal;
import java.time.LocalDate;

public record PaiementRequestDTO(
        @NotNull(message = "Le contrat est obligatoire")
        @Positive(message = "Identifiant de contrat invalide")
        Long contratId,

        @NotNull(message = "Le montant est obligatoire")
        @Positive(message = "Le montant doit être strictement positif")
        @Digits(integer = 9, fraction = 3, message = "Le montant ne peut pas dépasser 3 décimales")
        BigDecimal montant,

        @NotNull(message = "La date d'échéance est obligatoire")
        LocalDate dateEcheance
) {
}
