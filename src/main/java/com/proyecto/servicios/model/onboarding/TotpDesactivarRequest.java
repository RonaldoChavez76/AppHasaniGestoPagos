package com.proyecto.servicios.model.onboarding;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

@Schema(description = "Confirmación de contraseña para desactivar Google Authenticator")
public record TotpDesactivarRequest(
        @Schema(description = "Contraseña actual del usuario", example = "Segura2026!")
        @NotBlank String password
) {
}
