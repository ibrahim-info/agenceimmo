package tn.com.agenceimmo.visite.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

// Passage d'une visite à EFFECTUEE
public record ClotureRequestDTO(
        @NotNull(message = "Indiquez si le client est intéressé")
        Boolean interesse,

        @Size(max = 5000, message = "5000 caractères maximum")
        String commentaire
) {
}
