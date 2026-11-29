package com.proyecto.servicios.service.seguridad;

public interface TotpService {

    String EMISOR_DEFECTO = "GestoPago Digital";

    String generarSecretoBase32();

    String cifrarSecreto(String secretoPlano);

    String descifrarSecreto(String secretoCifrado);

    String construirOtpAuthUri(String correo, String secretoPlano);

    String generarQrDataUri(String otpauthUri);

    String generarCodigoActual(String secretoPlano);

    String generarCodigoEnPaso(String secretoPlano, long pasoTiempo);

    boolean verificarCodigo(String secretoPlano, String codigo);

    void validarYConsumirCodigoLogin(Long usuarioId, String secretoCifrado, String codigo);
}
