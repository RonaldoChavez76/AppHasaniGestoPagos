package com.proyecto.servicios.service.seguridad;

import java.math.BigDecimal;

public interface EmailService {

    record ResultadoEnvioCorreo(
            boolean enviado,
            String correoDestinoEnmascarado,
            String mensaje
    ) {
    }

    record DatosTicketPago(
            String correoDestino,
            String nombreCliente,
            String tipoOperacion,
            String nombreProducto,
            BigDecimal monto,
            String comision,
            String upc,
            String idTx,
            String numAutorizacion,
            String telefono,
            String referencia,
            String pin,
            String legend,
            String numeroCuenta,
            BigDecimal nuevoSaldoCuenta,
            String fecha
    ) {
    }

    boolean estaHabilitado();

    ResultadoEnvioCorreo enviarCodigo2FA(
            String correoDestino,
            String nombreCliente,
            String codigoOtp,
            String numeroCuenta,
            String motivo,
            long minutosVigencia
    );

    default ResultadoEnvioCorreo enviarTicketPago(DatosTicketPago ticket) {
        String enmascarado = enmascararCorreo(ticket != null ? ticket.correoDestino() : "");
        return new ResultadoEnvioCorreo(false, enmascarado, "Envío de ticket no configurado.");
    }

    String enmascararCorreo(String correo);
}
