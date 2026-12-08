package tn.com.agenceimmo.visite.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AnnulationRequestDTO(
        @NotBlank(message = "Le motif d'annulation est obligatoire")
        @Size(max = 255, message = "255 caractères maximum")
        String motif
) {
}
