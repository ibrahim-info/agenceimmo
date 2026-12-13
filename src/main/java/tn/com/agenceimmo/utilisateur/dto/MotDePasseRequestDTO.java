package tn.com.agenceimmo.utilisateur.dto;

import jakarta.validation.constraints.NotBlank;

// Changement de son propre mot de passe. La longueur du nouveau est vérifiée dans UtilisateurService.
public record MotDePasseRequestDTO(
        @NotBlank(message = "Le mot de passe actuel est obligatoire")
        String motDePasseActuel,

        String motDePasse
) {
}
