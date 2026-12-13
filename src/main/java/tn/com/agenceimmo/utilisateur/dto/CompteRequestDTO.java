package tn.com.agenceimmo.utilisateur.dto;

import jakarta.validation.constraints.*;
import tn.com.agenceimmo.utilisateur.entity.RoleUtilisateur;

import java.time.LocalDate;

// Compte géré par l'administrateur. Le mot de passe n'est utilisé qu'à la création : ensuite, l'administrateur
// peut seulement le réinitialiser, et le titulaire du compte le change depuis son profil.
public record CompteRequestDTO(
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

        @NotNull(message = "Le rôle est obligatoire")
        RoleUtilisateur role,

        @Size(max = 255, message = "255 caractères maximum")
        String matricule,

        // Obligatoire pour un agent
        @PastOrPresent(message = "La date d'embauche ne peut pas être dans le futur")
        LocalDate dateEmbauche,

        String motDePasse
) {
}
