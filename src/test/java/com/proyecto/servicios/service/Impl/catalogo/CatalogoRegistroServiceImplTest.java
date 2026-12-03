package com.proyecto.servicios.service.Impl.catalogo;

import com.proyecto.servicios.model.catalogo.CodigoPostalResponse;
import com.proyecto.servicios.model.catalogo.CorreoDisponibilidadResponse;
import com.proyecto.servicios.model.catalogo.EstadoMunicipiosItem;
import com.proyecto.servicios.model.catalogo.IngresoMensualItem;
import com.proyecto.servicios.model.catalogo.NacionalidadItem;
import com.proyecto.servicios.repositorys.onboarding.ClienteRepository;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class CatalogoRegistroServiceImplTest {

    private static final Pattern PATRON_SOLO_LETRAS = Pattern.compile("^[\\p{L}]+(?: [\\p{L}]+)*$");
    private static final Pattern PATRON_LUGAR = Pattern.compile("^[\\p{L}.\\-]+(?: [\\p{L}.\\-]+)*$");
    private static final Pattern PATRON_OCUPACION = Pattern.compile("^[\\p{L}.\\-/]+(?: [\\p{L}.\\-/]+)*$");

    @Test
    void consultarCodigoPostal37600DebeDevolverSanFelipeGuanajuatoYColonias() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        CatalogoRegistroServiceImpl service = new CatalogoRegistroServiceImpl(
                builder.build(),
                "https://api.zippopotam.us/mx"
        );

        String json = """
                {
                  "country": "Mexico",
                  "country abbreviation": "MX",
                  "post code": "37600",
                  "places": [
                    { "place name": "San Felipe", "state": "Guanajuato" },
                    { "place name": "La Conchita", "state": "Guanajuato" },
                    { "place name": "Revolucion", "state": "Guanajuato" }
                  ]
                }
                """;

        server.expect(requestTo("https://api.zippopotam.us/mx/37600"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess(json, MediaType.APPLICATION_JSON));

        CodigoPostalResponse response = service.consultarCodigoPostal("37600");

        assertTrue(response.encontrado());
        assertEquals("37600", response.codigoPostal());
        assertEquals("México", response.pais());
        assertEquals("Guanajuato", response.estado());
        assertEquals("San Felipe", response.municipioSugerido());
        assertTrue(response.municipiosEstado().contains("San Felipe"));
        assertTrue(response.colonias().contains("La Conchita"));
        server.verify();
    }

    @Test
    void consultarCodigoPostalDebeDevolverNoEncontradoSiApiExternaFalla() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        CatalogoRegistroServiceImpl service = new CatalogoRegistroServiceImpl(
                builder.build(),
                "https://api.zippopotam.us/mx"
        );

        server.expect(requestTo("https://api.zippopotam.us/mx/99999"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withStatus(HttpStatus.NOT_FOUND));

        CodigoPostalResponse response = service.consultarCodigoPostal("99999");

        assertFalse(response.encontrado());
        assertEquals("99999", response.codigoPostal());
        assertTrue(response.colonias().isEmpty());
        server.verify();
    }

    @Test
    void consultarCodigoPostalInvalidoDebeLanzarIllegalArgument() {
        CatalogoRegistroServiceImpl service = new CatalogoRegistroServiceImpl(
                RestClient.builder().build(),
                "https://api.zippopotam.us/mx"
        );

        assertThrows(IllegalArgumentException.class, () -> service.consultarCodigoPostal("123"));
    }

    @Test
    void todosLosCatalogosDebenCumplirLosPatronesDeValidacionDelRegistro() {
        CatalogoRegistroServiceImpl service = new CatalogoRegistroServiceImpl(
                RestClient.builder().build(),
                "https://api.zippopotam.us/mx"
        );

        List<EstadoMunicipiosItem> estados = service.listarEstados();
        assertEquals(32, estados.size());
        for (EstadoMunicipiosItem item : estados) {
            assertTrue(PATRON_LUGAR.matcher(item.estado()).matches(), item.estado());
            assertTrue(item.estado().length() >= 2 && item.estado().length() <= 60);
            assertFalse(item.municipios().isEmpty());
            for (String mun : item.municipios()) {
                assertTrue(PATRON_LUGAR.matcher(mun).matches(), mun);
                assertTrue(mun.length() >= 3 && mun.length() <= 80);
            }
        }

        List<NacionalidadItem> nacionalidades = service.listarNacionalidades();
        assertFalse(nacionalidades.isEmpty());
        assertEquals("Mexicana", nacionalidades.get(0).nacionalidad());
        for (NacionalidadItem item : nacionalidades) {
            assertTrue(PATRON_SOLO_LETRAS.matcher(item.nacionalidad()).matches(), item.nacionalidad());
            assertTrue(item.nacionalidad().length() >= 3 && item.nacionalidad().length() <= 40);
            assertTrue(PATRON_SOLO_LETRAS.matcher(item.pais()).matches(), item.pais());
            assertTrue(item.pais().length() >= 3 && item.pais().length() <= 50);
        }

        List<String> ocupaciones = service.listarOcupaciones();
        assertFalse(ocupaciones.isEmpty());
        for (String ocupacion : ocupaciones) {
            assertTrue(PATRON_OCUPACION.matcher(ocupacion).matches(), ocupacion);
            assertTrue(ocupacion.length() >= 3 && ocupacion.length() <= 80);
        }

        List<IngresoMensualItem> ingresos = service.listarIngresosMensuales();
        assertEquals(8, ingresos.size());
        for (IngresoMensualItem ingreso : ingresos) {
            assertNotNull(ingreso.etiqueta());
            assertFalse(ingreso.etiqueta().isBlank());
            assertNotNull(ingreso.valor());
            assertTrue(ingreso.valor().signum() > 0);
        }
    }

    @Test
    void verificarCorreoDisponibleDebeReportarSiYaExisteONo() {
        ClienteRepository repo = Mockito.mock(ClienteRepository.class);
        Mockito.when(repo.existsByCorreoIgnoreCase("existente@correo.com")).thenReturn(true);
        Mockito.when(repo.existsByCorreoIgnoreCase("nuevo@correo.com")).thenReturn(false);

        CatalogoRegistroServiceImpl service = new CatalogoRegistroServiceImpl(
                RestClient.builder().build(),
                "https://api.zippopotam.us/mx",
                repo
        );

        CorreoDisponibilidadResponse ocupado = service.verificarCorreoDisponible("existente@correo.com");
        assertFalse(ocupado.disponible());
        assertTrue(ocupado.mensaje().contains("ya está registrado"));

        CorreoDisponibilidadResponse libre = service.verificarCorreoDisponible("nuevo@correo.com");
        assertTrue(libre.disponible());
        assertTrue(libre.mensaje().contains("disponible"));

        CorreoDisponibilidadResponse invalido = service.verificarCorreoDisponible("mal");
        assertFalse(invalido.disponible());
    }
}
