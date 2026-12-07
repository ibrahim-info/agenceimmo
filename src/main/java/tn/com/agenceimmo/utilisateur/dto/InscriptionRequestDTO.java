package tn.com.agenceimmo.utilisateur.dto;

import jakarta.validation.constraints.*;

public record InscriptionRequestDTO(
        @NotBlank(message = "Le nom est obligatoire")
        @Size(max = 255, message = "255 caractères maximum")
        String nom,

        @NotBlank(message = "Le prénom est obligatoire")
        @Size(max = 255, message = "255 caractères maximum")
        String prenom,

        @NotBlank(message = "L'email est obligatoire")
        @Email(message = "L'adresse email est invalide")
        @Size(max = 255, message = "255 caractères maximum")
        String email,

        @Size(max = 20, message = "20 caractères maximum")
        String telephone,

        // Longueur vérifiée dans UtilisateurService
        String motDePasse
) {
}
