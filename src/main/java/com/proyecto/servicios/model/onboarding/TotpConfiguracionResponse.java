package com.proyecto.servicios.model.onboarding;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Datos generados para vincular la cuenta con Google Authenticator")
public record TotpConfiguracionResponse(
        @Schema(description = "Clave secreta en Base32 para captura manual", example = "JBSWY3DPEHPK3PXP")
        String secretoManual,

        @Schema(description = "URI estándar otpauth para escanear con Google Authenticator")
        String otpauthUri,

        @Schema(description = "Imagen del código QR codificada en Data URI PNG")
        String qrDataUri,

        @Schema(description = "Nombre del emisor mostrado en Google Authenticator", example = "GestoPago Digital")
        String emisor,

        @Schema(description = "Cuenta o correo mostrado en Google Authenticator", example = "ana.lopez@correo.com")
        String cuenta
) {
}
