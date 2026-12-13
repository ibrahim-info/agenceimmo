package tn.com.agenceimmo.visite.dto;

import jakarta.validation.constraints.*;

import java.time.LocalDateTime;

// Planification (POST) et reprogrammation (PUT) d'une visite par le back-office.
public record VisiteRequestDTO(
        @NotNull(message = "Le bien est obligatoire")
        Long bienId,

        @NotNull(message = "Le client est obligatoire")
        Long clientId,

        // Facultatif pour un agent (c'est lui) ; obligatoire pour un administrateur
        Long agentId,

        // RG-V4
        @NotNull(message = "La date est obligatoire")
        @Future(message = "La date doit être dans le futur")
        LocalDateTime dateHeure,

        // 45 minutes si absent
        @Min(value = 15, message = "La durée doit être comprise entre 15 et 180 minutes")
        @Max(value = 180, message = "La durée doit être comprise entre 15 et 180 minutes")
        Integer dureeMinutes,

        @Size(max = 5000, message = "5000 caractères maximum")
        String commentaire
) {
}
