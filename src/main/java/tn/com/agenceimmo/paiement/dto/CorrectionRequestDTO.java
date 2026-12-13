package tn.com.agenceimmo.paiement.dto;

import jakarta.validation.constraints.*;
import tn.com.agenceimmo.paiement.entity.ModePaiementLoyer;

import java.math.BigDecimal;
import java.time.LocalDate;

// RG-L7 : correction d'un paiement par un administrateur, toujours justifiée
public record CorrectionRequestDTO(
        @NotNull(message = "Le montant est obligatoire")
        @Positive(message = "Le montant doit être strictement positif")
        @Digits(integer = 9, fraction = 3, message = "Montant invalide (3 décimales maximum)")
        BigDecimal montant,

        @NotNull(message = "La date de paiement est obligatoire")
        @PastOrPresent(message = "La date de paiement ne peut pas être dans le futur")
        LocalDate datePaiement,

        @NotNull(message = "Le mode de paiement est obligatoire")
        ModePaiementLoyer modePaiement,

        @NotBlank(message = "Le motif de la correction est obligatoire")
        @Size(max = 500, message = "500 caractères maximum")
        String motif
) {
}
