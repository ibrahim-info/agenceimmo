package tn.com.agenceimmo.visite.dto;

import jakarta.validation.constraints.*;

import java.time.LocalDateTime;

// Confirmation d'une demande de client : créneau retenu (celui demandé ou un autre) et agent.
public record ConfirmationRequestDTO(
        // Facultatif pour un agent (c'est lui) ; obligatoire pour un administrateur
        Long agentId,

        @NotNull(message = "La date est obligatoire")
        @Future(message = "La date doit être dans le futur")
        LocalDateTime dateHeure,

        @Min(value = 15, message = "La durée doit être comprise entre 15 et 180 minutes")
        @Max(value = 180, message = "La durée doit être comprise entre 15 et 180 minutes")
        Integer dureeMinutes
) {
}
