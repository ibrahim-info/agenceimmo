package tn.com.agenceimmo.contrat.dto;

import jakarta.validation.constraints.NotNull;
import tn.com.agenceimmo.contrat.entity.StatutContrat;

public record StatutContratRequestDTO(
        @NotNull(message = "Le statut est obligatoire")
        StatutContrat statut
) {
}
