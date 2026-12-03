package com.proyecto.servicios.service.catalogo;

import com.proyecto.servicios.model.catalogo.CodigoPostalResponse;
import com.proyecto.servicios.model.catalogo.CorreoDisponibilidadResponse;
import com.proyecto.servicios.model.catalogo.EstadoMunicipiosItem;
import com.proyecto.servicios.model.catalogo.IngresoMensualItem;
import com.proyecto.servicios.model.catalogo.NacionalidadItem;

import java.util.List;

public interface CatalogoRegistroService {

    CodigoPostalResponse consultarCodigoPostal(String codigoPostal);

    CorreoDisponibilidadResponse verificarCorreoDisponible(String correo);

    List<EstadoMunicipiosItem> listarEstados();

    List<NacionalidadItem> listarNacionalidades();

    List<String> listarOcupaciones();

    List<IngresoMensualItem> listarIngresosMensuales();
}
