package tn.com.agenceimmo.visite.dto;

import jakarta.validation.constraints.Size;

// RG-V7 : le commentaire reste modifiable quel que soit le statut
public record CommentaireRequestDTO(
        @Size(max = 5000, message = "5000 caractères maximum")
        String commentaire
) {
}
