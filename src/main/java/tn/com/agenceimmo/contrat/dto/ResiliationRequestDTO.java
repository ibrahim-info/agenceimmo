package tn.com.agenceimmo.contrat.dto;

import jakarta.validation.constraints.*;

import java.time.LocalDate;

// RG-K9 : la résiliation d'une location exige une date et un motif
public record ResiliationRequestDTO(
        @NotNull(message = "La date de résiliation est obligatoire")
        @PastOrPresent(message = "La date de résiliation ne peut pas être dans le futur")
        LocalDate dateResiliation,

        @NotBlank(message = "Le motif est obligatoire")
        @Size(max = 500, message = "500 caractères maximum")
        String motif
) {
}
