package com.proyecto.servicios.model.catalogo;

import java.util.List;

public record CodigoPostalResponse(
        String codigoPostal,
        boolean encontrado,
        String pais,
        String estado,
        String municipioSugerido,
        List<String> municipiosEstado,
        List<String> colonias
) {
}
