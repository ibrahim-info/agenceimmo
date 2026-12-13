package tn.com.agenceimmo.visite.dto;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

// Demande de visite envoyée par un client depuis son espace (création et modification).
public record DemandeVisiteRequestDTO(
        @NotNull(message = "Le bien est obligatoire")
        Long bienId,

        // RG-V4 : créneau souhaité, dans le futur
        @NotNull(message = "La date souhaitée est obligatoire")
        @Future(message = "La date doit être dans le futur")
        LocalDateTime dateHeure,

        @Size(max = 1000, message = "1000 caractères maximum")
        String message
) {
}
