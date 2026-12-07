package tn.com.agenceimmo.bien.dto;

import jakarta.validation.constraints.NotNull;
import tn.com.agenceimmo.bien.entity.StatutBien;

public record StatutRequestDTO(@NotNull(message = "Le statut est obligatoire") StatutBien statut) {
}
