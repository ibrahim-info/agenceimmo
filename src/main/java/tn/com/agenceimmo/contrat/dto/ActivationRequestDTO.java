package tn.com.agenceimmo.contrat.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;

import java.time.LocalDate;

public record ActivationRequestDTO(
        @NotNull(message = "La date de signature est obligatoire")
        @PastOrPresent(message = "La date de signature ne peut pas être dans le futur")
        LocalDate dateSignature
) {
}
