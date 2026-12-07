package tn.com.agenceimmo.proprietaire.dto;

import jakarta.validation.constraints.*;
import tn.com.agenceimmo.proprietaire.entity.TypePersonne;

// Les champs obligatoires selon le type de personne sont vérifiés dans ProprietaireService.
public record ProprietaireRequestDTO(
        @NotNull(message = "Le type de personne est obligatoire")
        TypePersonne typePersonne,

        @Size(max = 255, message = "255 caractères maximum")
        String nom,

        @Size(max = 255, message = "255 caractères maximum")
        String prenom,

        @Size(max = 255, message = "255 caractères maximum")
        String raisonSociale,

        @Pattern(regexp = "\\d{8}", message = "Le CIN doit contenir 8 chiffres")
        String cin,

        @Size(max = 30, message = "30 caractères maximum")
        String matriculeFiscal,

        @Email(message = "L'adresse email est invalide")
        @Size(max = 255, message = "255 caractères maximum")
        String email,

        @NotBlank(message = "Le téléphone est obligatoire")
        @Pattern(regexp = "(\\+216 ?)?[2-57-9]\\d ?\\d{3} ?\\d{3}",
                message = "Numéro tunisien attendu, par exemple 22 123 456 ou +216 22 123 456")
        String telephone,

        @Size(max = 255, message = "255 caractères maximum")
        String adresse
) {
}
