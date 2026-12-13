package tn.com.agenceimmo.contrat.dto;

import jakarta.validation.constraints.PastOrPresent;

import java.time.LocalDate;

// Vente : date du transfert de propriété, obligatoire si elle n'a pas été saisie avant. Inutilisée pour une location.
public record TerminaisonRequestDTO(
        @PastOrPresent(message = "Le transfert de propriété ne peut pas être dans le futur")
        LocalDate dateTransfert
) {
}
