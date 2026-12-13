package tn.com.agenceimmo.visite.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// Annulation (RG-V5 : motif obligatoire) et refus d'une demande
public record MotifRequestDTO(
        @NotBlank(message = "Le motif est obligatoire")
        @Size(max = 255, message = "255 caractères maximum")
        String motif
) {
}
