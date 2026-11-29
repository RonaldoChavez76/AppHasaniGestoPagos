package com.proyecto.servicios.model.onboarding;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

@Schema(description = "Código de 6 dígitos para confirmar la activación de Google Authenticator")
public record TotpActivarRequest(
        @Schema(description = "Código actual de 6 dígitos generado por Google Authenticator", example = "123456")
        @NotBlank @Pattern(regexp = "^[0-9]{6}$") String codigo
) {
    public TotpActivarRequest {
        codigo = OnboardingText.strip(codigo);
    }
}
