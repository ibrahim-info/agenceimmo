package tn.com.agenceimmo.auth.dto;

import jakarta.validation.constraints.NotBlank;

public record ConnexionRequestDTO(
        @NotBlank(message = "L'email est obligatoire") String email,
        @NotBlank(message = "Le mot de passe est obligatoire") String motDePasse
) {
}
