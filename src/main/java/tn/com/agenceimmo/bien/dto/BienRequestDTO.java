package tn.com.agenceimmo.bien.dto;

import jakarta.validation.constraints.*;
import tn.com.agenceimmo.bien.entity.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Set;

// Le prix ou le loyer, selon le type d'offre, est vérifié dans BienService (RG-B3).
public record BienRequestDTO(
        @NotNull(message = "Le type de bien est obligatoire")
        TypeBien typeBien,

        @NotNull(message = "Le type d'offre est obligatoire")
        TypeOffre typeOffre,

        @NotBlank(message = "Le titre est obligatoire")
        @Size(min = 5, max = 150, message = "Le titre doit contenir entre 5 et 150 caractères")
        String titre,

        @Size(max = 5000, message = "5000 caractères maximum")
        String description,

        @Size(max = 255, message = "255 caractères maximum")
        String adresse,

        @NotBlank(message = "La ville est obligatoire")
        @Size(max = 255, message = "255 caractères maximum")
        String ville,

        @Pattern(regexp = "\\d{4}", message = "Le code postal doit contenir 4 chiffres")
        String codePostal,

        // Quartier, coordonnées ou lien Google Maps : voir EmplacementCarteService
        @Size(max = 2000, message = "2000 caractères maximum")
        String emplacement,

        @NotNull(message = "La superficie est obligatoire")
        @Positive(message = "La superficie doit être strictement positive")
        @Digits(integer = 8, fraction = 2, message = "2 décimales maximum")
        BigDecimal superficie,

        @PositiveOrZero(message = "La valeur doit être positive ou nulle")
        Integer nombrePieces,

        @PositiveOrZero(message = "La valeur doit être positive ou nulle")
        Integer nombreChambres,

        @PositiveOrZero(message = "La valeur doit être positive ou nulle")
        Integer etage,

        @PositiveOrZero(message = "La valeur doit être positive ou nulle")
        Integer nombreSallesBain,

        Set<Equipement> equipements,

        Boolean opportunite,

        Boolean prestige,

        @Digits(integer = 9, fraction = 3, message = "Montant invalide (3 décimales maximum)")
        BigDecimal prixVente,

        @Digits(integer = 9, fraction = 3, message = "Montant invalide (3 décimales maximum)")
        BigDecimal loyerMensuel,

        LocalDate dateMiseEnLigne,

        @NotNull(message = "Le propriétaire est obligatoire")
        Long proprietaireId
) {
}
