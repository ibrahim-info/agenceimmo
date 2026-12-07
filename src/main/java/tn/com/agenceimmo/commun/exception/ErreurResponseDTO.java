package tn.com.agenceimmo.commun.exception;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.LocalDateTime;
import java.util.Map;

// Format d'erreur unique de l'API
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ErreurResponseDTO(LocalDateTime timestamp, int status, String error, String message, String path,
                                Map<String, String> fieldErrors) {
}
