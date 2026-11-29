package com.proyecto.servicios.model.onboarding;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Estado de vinculación de Google Authenticator (TOTP) del usuario")
public record TotpEstadoResponse(
        @Schema(description = "Indica si Google Authenticator está activado para el usuario", example = "true")
        boolean habilitado,

        @Schema(description = "Correo del usuario vinculado", example = "ana.lopez@correo.com")
        String correo
) {
}
