package com.proyecto.servicios.controller;

import com.proyecto.servicios.model.ApiResponse;
import com.proyecto.servicios.model.catalogo.CodigoPostalResponse;
import com.proyecto.servicios.model.catalogo.CorreoDisponibilidadResponse;
import com.proyecto.servicios.model.catalogo.EstadoMunicipiosItem;
import com.proyecto.servicios.model.catalogo.IngresoMensualItem;
import com.proyecto.servicios.model.catalogo.NacionalidadItem;
import com.proyecto.servicios.service.catalogo.CatalogoRegistroService;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/catalogos")
public class CatalogoRegistroController {

    private final CatalogoRegistroService catalogoRegistroService;

    public CatalogoRegistroController(CatalogoRegistroService catalogoRegistroService) {
        this.catalogoRegistroService = catalogoRegistroService;
    }

    @GetMapping(value = "/codigo-postal/{codigoPostal}", produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Consultar catálogo por código postal en México")
    public ResponseEntity<ApiResponse<CodigoPostalResponse>> consultarCodigoPostal(
            @PathVariable String codigoPostal
    ) {
        CodigoPostalResponse respuesta = catalogoRegistroService.consultarCodigoPostal(codigoPostal);
        String mensaje = respuesta.encontrado()
                ? "Código postal consultado correctamente."
                : "Código postal no encontrado en el catálogo externo.";
        return ResponseEntity.ok(ApiResponse.success(200, mensaje, respuesta));
    }

    @GetMapping(value = "/correo-disponible", produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Verificar disponibilidad de correo electrónico para registro")
    public ResponseEntity<ApiResponse<CorreoDisponibilidadResponse>> verificarCorreoDisponible(
            @RequestParam String correo
    ) {
        CorreoDisponibilidadResponse respuesta = catalogoRegistroService.verificarCorreoDisponible(correo);
        return ResponseEntity.ok(ApiResponse.success(200, respuesta.mensaje(), respuesta));
    }

    @GetMapping(value = "/estados", produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Listar estados de México y sus municipios")
    public ResponseEntity<ApiResponse<List<EstadoMunicipiosItem>>> listarEstados() {
        return ResponseEntity.ok(ApiResponse.success(
                200,
                "Catálogo de estados obtenido correctamente.",
                catalogoRegistroService.listarEstados()
        ));
    }

    @GetMapping(value = "/nacionalidades", produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Listar nacionalidades")
    public ResponseEntity<ApiResponse<List<NacionalidadItem>>> listarNacionalidades() {
        return ResponseEntity.ok(ApiResponse.success(
                200,
                "Catálogo de nacionalidades obtenido correctamente.",
                catalogoRegistroService.listarNacionalidades()
        ));
    }

    @GetMapping(value = "/ocupaciones", produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Listar ocupaciones y empleos")
    public ResponseEntity<ApiResponse<List<String>>> listarOcupaciones() {
        return ResponseEntity.ok(ApiResponse.success(
                200,
                "Catálogo de ocupaciones obtenido correctamente.",
                catalogoRegistroService.listarOcupaciones()
        ));
    }

    @GetMapping(value = "/ingresos-mensuales", produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Listar rangos de ingreso mensual")
    public ResponseEntity<ApiResponse<List<IngresoMensualItem>>> listarIngresosMensuales() {
        return ResponseEntity.ok(ApiResponse.success(
                200,
                "Catálogo de ingresos mensuales obtenido correctamente.",
                catalogoRegistroService.listarIngresosMensuales()
        ));
    }
}
