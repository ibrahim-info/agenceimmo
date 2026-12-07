package tn.com.agenceimmo.bien.dto;

import jakarta.validation.constraints.*;

public record PhotoRequestDTO(
        @NotBlank(message = "L'URL est obligatoire")
        @Size(max = 500, message = "500 caractères maximum")
        @Pattern(regexp = "https?://\\S+", message = "L'URL doit commencer par http:// ou https://")
        String url
) {
}
