package com.proyecto.servicios.model.catalogo;

public record CorreoDisponibilidadResponse(
        String correo,
        boolean disponible,
        String mensaje
) {
}
