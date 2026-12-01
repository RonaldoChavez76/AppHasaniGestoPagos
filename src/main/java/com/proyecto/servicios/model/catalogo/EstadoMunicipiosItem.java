package com.proyecto.servicios.model.catalogo;

import java.util.List;

public record EstadoMunicipiosItem(
        String estado,
        List<String> municipios
) {
}
