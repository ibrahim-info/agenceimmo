package tn.com.agenceimmo.contrat.dto;

import jakarta.validation.constraints.*;
import tn.com.agenceimmo.bien.entity.TypeOffre;
import tn.com.agenceimmo.contrat.entity.ModePaiementVente;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Création ou modification d'un contrat en brouillon.
 * Les champs propres à la vente ou à la location sont vérifiés dans ContratService selon le type.
 * L'agent n'est pas transmis : c'est toujours l'agent connecté qui établit le contrat.
 */
public record ContratRequestDTO(
        @NotNull(message = "Le type de contrat est obligatoire")
        TypeOffre type,

        @NotNull(message = "Le bien est obligatoire")
        Long bienId,

        @NotNull(message = "Le client est obligatoire")
        Long clientId,

        @Size(max = 5000, message = "5000 caractères maximum")
        String observations,

        // Vente
        @Positive(message = "Le prix convenu doit être strictement positif")
        @Digits(integer = 9, fraction = 3, message = "Montant invalide (3 décimales maximum)")
        BigDecimal prixConvenu,

        ModePaiementVente modePaiement,

        LocalDate dateTransfert,

        // Location
        @Positive(message = "Le loyer mensuel doit être strictement positif")
        @Digits(integer = 9, fraction = 3, message = "Montant invalide (3 décimales maximum)")
        BigDecimal loyerMensuel,

        @PositiveOrZero(message = "La caution doit être positive ou nulle")
        @Digits(integer = 9, fraction = 3, message = "Montant invalide (3 décimales maximum)")
        BigDecimal caution,

        LocalDate dateDebut,

        LocalDate dateFin,

        @Min(value = 1, message = "Le jour d'échéance doit être compris entre 1 et 28")
        @Max(value = 28, message = "Le jour d'échéance doit être compris entre 1 et 28")
        Integer jourEcheance
) {
}
