package com.proyecto.servicios.model.gestopago;

public final class GestoPagoLogoUrl {

    public static final String BASE_URL_DEFECTO =
            "https://gestopago.portalventas.net/sistema/images/gestopago/servicios";

    private GestoPagoLogoUrl() {
    }

    public static String construir(String baseUrl, String idServicio) {
        if (idServicio == null) {
            return null;
        }
        String idLimpio = idServicio.strip();
        if (idLimpio.isEmpty() || !idLimpio.matches("^[0-9]+$")) {
            return null;
        }
        int idNum;
        try {
            idNum = Integer.parseInt(idLimpio);
        } catch (NumberFormatException ex) {
            return null;
        }
        if (idNum <= 0) {
            return null;
        }
        String baseLimpia = baseUrl == null || baseUrl.isBlank() ? BASE_URL_DEFECTO : baseUrl.strip();
        while (baseLimpia.endsWith("/")) {
            baseLimpia = baseLimpia.substring(0, baseLimpia.length() - 1);
        }
        if (baseLimpia.isEmpty()) {
            baseLimpia = BASE_URL_DEFECTO;
        }
        return baseLimpia + "/" + idLimpio + ".png";
    }

    public static String construirSeguro(String baseUrl, String idServicio, String productId) {
        if (idServicio == null || idServicio.isBlank()) {
            return null;
        }
        String idServLimpio = idServicio.strip();
        String prodLimpio = productId != null ? productId.strip() : "";
        if (!prodLimpio.isEmpty() && idServLimpio.equals(prodLimpio) && !GestoPagoCatalogEnricher.tieneLogoOficialVerificado(idServLimpio)) {
            return null;
        }
        return construir(baseUrl, idServLimpio);
    }
}
