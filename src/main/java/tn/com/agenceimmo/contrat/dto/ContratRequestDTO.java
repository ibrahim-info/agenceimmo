package tn.com.agenceimmo.contrat.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Digits;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ContratRequestDTO(
        @NotNull(message = "Le bien est obligatoire")
        @Positive(message = "Identifiant de bien invalide")
        Long bienId,

        @NotNull(message = "Le client est obligatoire")
        @Positive(message = "Identifiant de client invalide")
        Long clientId,

        @NotNull(message = "L'agent est obligatoire")
        @Positive(message = "Identifiant d'agent invalide")
        Long agentId,

        @NotNull(message = "Le montant est obligatoire")
        @Positive(message = "Le montant doit être strictement positif")
        @Digits(integer = 9, fraction = 3, message = "Le montant ne peut pas dépasser 3 décimales")
        BigDecimal montant,

        @NotNull(message = "La date de début est obligatoire")
        LocalDate dateDebut,

        LocalDate dateFin,

        @Size(max = 5000, message = "5000 caractères maximum")
        String notes
) {
}
