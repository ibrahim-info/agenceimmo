package tn.com.agenceimmo.utilisateur.dto;

import jakarta.validation.constraints.*;

public record ProfilRequestDTO(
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

        // Clients seulement (obligatoire pour eux, vérifié dans UtilisateurService) ; ignoré pour les comptes pro
        @Pattern(regexp = "\\d{8}", message = "Le CIN doit contenir exactement 8 chiffres")
        String cin
) {
}
