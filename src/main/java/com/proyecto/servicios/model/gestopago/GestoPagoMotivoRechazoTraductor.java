package com.proyecto.servicios.model.gestopago;

import java.util.Locale;

public final class GestoPagoMotivoRechazoTraductor {

    private GestoPagoMotivoRechazoTraductor() {
    }

    public static boolean esTextoAmbiguoOGenerico(String texto) {
        if (texto == null || texto.isBlank()) {
            return true;
        }
        String norm = texto.trim().toLowerCase(Locale.ROOT);
        return norm.equals("origen valido")
                || norm.equals("origen válido")
                || norm.equals("servicio no asignado")
                || norm.equals("error")
                || norm.equals("rechazada")
                || norm.equals("transaccion rechazada")
                || norm.equals("transacción rechazada")
                || norm.contains("validationcompleted=false")
                || norm.contains("isvalid=false")
                || norm.contains("validips=")
                || norm.equals("rechazo de gestopago (código 55): origen valido")
                || norm.equals("rechazo de gestopago (código 55): origen válido")
                || norm.equals("rechazo de gestopago (código 44): servicio no asignado");
    }

    public static String traducirDesdeXml(
            String codigoRaw,
            String textoRaw,
            String numAutorizacionRaw,
            Integer idProducto,
            Integer idServicio
    ) {
        String codigo = codigoRaw != null ? codigoRaw.trim() : "";
        String texto = textoRaw != null ? textoRaw.trim() : "";
        String numAuth = numAutorizacionRaw != null ? numAutorizacionRaw.trim() : "";
        boolean textoAmbiguo = esTextoAmbiguoOGenerico(texto);
        boolean servicioIgualAProducto = idProducto != null
                && idServicio != null
                && idProducto > 0
                && idProducto.equals(idServicio);

        if ("55".equals(codigo)) {
            String base;
            if (!textoAmbiguo && texto.toLowerCase(Locale.ROOT).contains("ip origen")) {
                base = "Rechazo de GestoPago (código 55 - IP de origen no autorizada): "
                        + texto
                        + ". La dirección IP pública del servidor debe registrarse en la lista blanca del distribuidor GestoPago. No se realizó ningún cargo a tu cuenta.";
            } else {
                base = "Rechazo de GestoPago (código 55 - IP de origen no autorizada): Aunque el portal devolvió 'Origen Valido', el código 55 con autorización "
                        + (numAuth.isEmpty() ? "-1" : numAuth)
                        + " indica que la dirección IP pública actual del servidor no está autorizada en la lista blanca del distribuidor GestoPago. No se realizó ningún cargo a tu cuenta.";
            }
            if (servicioIgualAProducto) {
                base += " Adicionalmente, el identificador de servicio coincidía con el ID de producto (" + idProducto + ").";
            }
            return base;
        }

        if (("05".equals(codigo) || "5".equals(codigo)) && textoAmbiguo) {
            return "Rechazo de GestoPago (código 05 - Dispositivo o IP no autorizados): La dirección IP pública desde donde se envió la operación no está dada de alta para el dispositivo del distribuidor en GestoPago. No se realizó ningún cargo a tu cuenta.";
        }

        if ("44".equals(codigo)) {
            String detalleId = idServicio != null && idServicio > 0 ? " (ID servicio " + idServicio + ")" : "";
            return "Rechazo de GestoPago (código 44 - Servicio no asignado al distribuidor): El servicio solicitado"
                    + detalleId
                    + " no está habilitado en el contrato del distribuidor GestoPago o el identificador de servicio no corresponde a un proveedor activo. No se realizó ningún cargo a tu cuenta.";
        }

        if ("02".equals(codigo)) {
            if (!textoAmbiguo && !texto.equalsIgnoreCase("Saldo insuficiente")) {
                return "Rechazo de GestoPago (código 02): " + texto + ". No se realizó ningún cargo a tu cuenta.";
            }
            return "Rechazo de GestoPago (código 02 - Saldo insuficiente en bolsa del distribuidor): La cuenta maestra del comercio en GestoPago no dispone de saldo prepago suficiente para completar la venta. Tu cuenta bancaria no sufrió ningún cargo.";
        }

        if ("03".equals(codigo) && textoAmbiguo) {
            return "Rechazo de GestoPago (código 03 - Número o referencia inválida): El teléfono o referencia proporcionada no tiene un formato válido para el operador.";
        }

        if ("04".equals(codigo) && textoAmbiguo) {
            return "Rechazo de GestoPago (código 04 - Operador fuera de línea): El proveedor del servicio no se encuentra disponible temporalmente. Intenta más tarde.";
        }

        if ("06".equals(codigo)) {
            if (!textoAmbiguo) {
                return "Operación duplicada en GestoPago (código 06): " + texto.replaceAll("\\s+", " ");
            }
            return "Operación duplicada en GestoPago (código 06): Esta recarga o pago de servicio ya fue procesado recientemente. Espera 15 minutos antes de volver a intentar.";
        }

        if ("07".equals(codigo) && textoAmbiguo) {
            return "Rechazo de GestoPago (código 07 - Monto no permitido): El importe solicitado no corresponde a una denominación activa del operador.";
        }

        if ("08".equals(codigo) && textoAmbiguo) {
            return "Rechazo de GestoPago (código 08 - Producto fuera de servicio): El paquete o servicio seleccionado se encuentra inactivo temporalmente en GestoPago.";
        }

        if (("12".equals(codigo) || "13".equals(codigo)) && textoAmbiguo) {
            return "Rechazo de GestoPago (código " + codigo + " - Parámetros inválidos): Los datos enviados al proveedor fueron rechazados por formato incorrecto.";
        }

        if ("14".equals(codigo) && textoAmbiguo) {
            return "Rechazo de GestoPago (código 14 - Destino inexistente): El número telefónico o contrato indicado no existe en el operador.";
        }

        if ("51".equals(codigo) && textoAmbiguo) {
            return "Rechazo de GestoPago (código 51 - Fondos insuficientes del distribuidor): El distribuidor GestoPago no cuenta con saldo operativo disponible.";
        }

        if ("70".equals(codigo)) {
            return "Operación no aplicada en GestoPago (código 70): La transacción fue verificada con el proveedor y se confirmó que no fue registrada; no se efectuó ningún cargo.";
        }

        if ("82".equals(codigo)) {
            if (!textoAmbiguo) {
                return "Tiempo de espera agotado con el operador (código 82): " + texto;
            }
            return "Tiempo de espera agotado con el operador (código 82): El proveedor externo superó los 62 segundos sin confirmar la operación.";
        }

        if (("91".equals(codigo) || "96".equals(codigo)) && textoAmbiguo) {
            return "Error operativo del proveedor (código " + codigo + "): El sistema del operador presenta intermitencia o mantenimiento temporal.";
        }

        if ("100".equals(codigo) && textoAmbiguo) {
            return "Rechazo de GestoPago (código 100 - Código promocional insuficiente): El monto de los códigos promocionales no cubre el importe total.";
        }

        if ("101".equals(codigo) && textoAmbiguo) {
            return "Rechazo de GestoPago (código 101 - Código promocional inválido): El certificado o código promocional ingresado no es válido.";
        }

        if (!codigo.isEmpty() && !textoAmbiguo) {
            return "Rechazo de GestoPago (código " + codigo + "): " + texto;
        }

        if (!textoAmbiguo) {
            return texto;
        }

        if (!codigo.isEmpty()) {
            return "Rechazo de GestoPago (código " + codigo + "): El proveedor externo rechazó la operación (autorización "
                    + (numAuth.isEmpty() ? "-1" : numAuth)
                    + ") sin aplicar ningún cargo a tu cuenta.";
        }

        return "Transacción rechazada por GestoPago sin aplicar cargos a tu cuenta.";
    }

    public static String enriquecerMotivoRegistrado(
            String codigoRaw,
            String textoRaw,
            String motivoGuardado,
            String numAutorizacion,
            Integer idProducto,
            Integer idServicio
    ) {
        if (motivoGuardado != null && !motivoGuardado.isBlank() && !esTextoAmbiguoOGenerico(motivoGuardado)) {
            return motivoGuardado.trim();
        }
        return traducirDesdeXml(codigoRaw, textoRaw, numAutorizacion, idProducto, idServicio);
    }

    public static String enriquecerMensajePublico(
            boolean exitoso,
            String codigoRaw,
            String textoRaw,
            String motivoEnriquecido
    ) {
        if (exitoso) {
            return textoRaw != null && !textoRaw.isBlank() ? textoRaw : "Operación realizada con éxito";
        }
        if (textoRaw != null && !textoRaw.isBlank() && !esTextoAmbiguoOGenerico(textoRaw)) {
            return textoRaw.trim();
        }
        if (motivoEnriquecido != null && !motivoEnriquecido.isBlank()) {
            return motivoEnriquecido;
        }
        if (codigoRaw != null && !codigoRaw.isBlank()) {
            return "Operación rechazada (código " + codigoRaw.trim() + ")";
        }
        return "Operación rechazada sin cargos aplicados";
    }
}
