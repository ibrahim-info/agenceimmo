package tn.com.agenceimmo.actualite.dto;

import jakarta.validation.constraints.*;
import tn.com.agenceimmo.actualite.entity.TypeActualite;

import java.time.LocalDate;

// Les règles propres aux événements (date et lieu obligatoires) sont vérifiées dans ActualiteService.
public record ActualiteRequestDTO(
        @NotNull(message = "Le type est obligatoire")
        TypeActualite type,

        @NotBlank(message = "Le titre est obligatoire")
        @Size(max = 150, message = "150 caractères maximum")
        String titre,

        @NotBlank(message = "Le texte est obligatoire")
        @Size(max = 2000, message = "2000 caractères maximum")
        String texte,

        LocalDate dateDebut,

        LocalDate dateFin,

        @Size(max = 255, message = "255 caractères maximum")
        String lieu,

        @Size(max = 255, message = "255 caractères maximum")
        String infosPratiques,

        @NotNull(message = "Indiquez si le texte est publié ou en brouillon")
        Boolean publiee
) {
}
