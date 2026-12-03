package com.proyecto.servicios.service.Impl.catalogo;

import com.fasterxml.jackson.databind.JsonNode;
import com.proyecto.servicios.model.catalogo.CodigoPostalResponse;
import com.proyecto.servicios.model.catalogo.CorreoDisponibilidadResponse;
import com.proyecto.servicios.model.catalogo.EstadoMunicipiosItem;
import com.proyecto.servicios.model.catalogo.IngresoMensualItem;
import com.proyecto.servicios.model.catalogo.NacionalidadItem;
import com.proyecto.servicios.repositorys.onboarding.ClienteRepository;
import com.proyecto.servicios.service.catalogo.CatalogoRegistroService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

@Service
@Slf4j
public class CatalogoRegistroServiceImpl implements CatalogoRegistroService {

    private static final Pattern PATRON_CODIGO_POSTAL = Pattern.compile("^[0-9]{5}$");
    private static final Pattern PATRON_CORREO = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
    private static final Pattern PATRON_DIACRITICOS = Pattern.compile("\\p{M}+");

    private static final List<EstadoMunicipiosItem> ESTADOS_MEXICO = List.of(
            new EstadoMunicipiosItem("Aguascalientes", List.of("Aguascalientes", "Jesús María", "Calvillo", "Rincón de Romos", "Pabellón de Arteaga")),
            new EstadoMunicipiosItem("Baja California", List.of("Tijuana", "Mexicali", "Ensenada", "Playas de Rosarito", "Tecate")),
            new EstadoMunicipiosItem("Baja California Sur", List.of("La Paz", "Los Cabos", "Comondú", "Mulegé", "Loreto")),
            new EstadoMunicipiosItem("Campeche", List.of("Campeche", "Carmen", "Champotón", "Escárcega", "Calkiní")),
            new EstadoMunicipiosItem("Chiapas", List.of("Tuxtla Gutiérrez", "Tapachula", "San Cristóbal de las Casas", "Comitán de Domínguez", "Palenque")),
            new EstadoMunicipiosItem("Chihuahua", List.of("Chihuahua", "Juárez", "Cuauhtémoc", "Delicias", "Hidalgo del Parral")),
            new EstadoMunicipiosItem("Ciudad de México", List.of("Álvaro Obregón", "Azcapotzalco", "Benito Juárez", "Coyoacán", "Cuajimalpa de Morelos", "Cuauhtémoc", "Gustavo A. Madero", "Iztacalco", "Iztapalapa", "Magdalena Contreras", "Miguel Hidalgo", "Milpa Alta", "Tláhuac", "Tlalpan", "Venustiano Carranza", "Xochimilco")),
            new EstadoMunicipiosItem("Coahuila", List.of("Saltillo", "Torreón", "Monclova", "Piedras Negras", "Acuña", "Ramos Arizpe")),
            new EstadoMunicipiosItem("Colima", List.of("Colima", "Manzanillo", "Tecomán", "Villa de Álvarez", "Armería")),
            new EstadoMunicipiosItem("Durango", List.of("Durango", "Gómez Palacio", "Lerdo", "Pueblo Nuevo", "Santiago Papasquiaro")),
            new EstadoMunicipiosItem("Estado de México", List.of("Toluca", "Ecatepec de Morelos", "Naucalpan de Juárez", "Nezahualcóyotl", "Tlalnepantla de Baz", "Atizapán de Zaragoza", "Metepec", "Cuautitlán Izcalli", "Texcoco")),
            new EstadoMunicipiosItem("Guanajuato", List.of("San Felipe", "León", "Guanajuato", "Irapuato", "Celaya", "Salamanca", "Dolores Hidalgo", "San Miguel de Allende", "Silao", "Pénjamo", "Valle de Santiago", "Acámbaro")),
            new EstadoMunicipiosItem("Guerrero", List.of("Acapulco de Juárez", "Chilpancingo de los Bravo", "Iguala de la Independencia", "Zihuatanejo de Azueta", "Taxco de Alarcón")),
            new EstadoMunicipiosItem("Hidalgo", List.of("Pachuca de Soto", "Tulancingo de Bravo", "Tula de Allende", "Mineral de la Reforma", "Huejutla de Reyes")),
            new EstadoMunicipiosItem("Jalisco", List.of("Guadalajara", "Zapopan", "San Pedro Tlaquepaque", "Tlajomulco de Zúñiga", "Tonalá", "Puerto Vallarta", "Lagos de Moreno")),
            new EstadoMunicipiosItem("Michoacán", List.of("Morelia", "Uruapan", "Zamora", "Lázaro Cárdenas", "Zitácuaro", "Pátzcuaro")),
            new EstadoMunicipiosItem("Morelos", List.of("Cuernavaca", "Jiutepec", "Cuautla", "Temixco", "Yautepec")),
            new EstadoMunicipiosItem("Nayarit", List.of("Tepic", "Bahía de Banderas", "Santiago Ixcuintla", "Compostela", "Xalisco")),
            new EstadoMunicipiosItem("Nuevo León", List.of("Monterrey", "Guadalupe", "Apodaca", "San Nicolás de los Garza", "San Pedro Garza García", "Santa Catarina", "General Escobedo")),
            new EstadoMunicipiosItem("Oaxaca", List.of("Oaxaca de Juárez", "San Juan Bautista Tuxtepec", "Salina Cruz", "Juchitán de Zaragoza", "Santa Cruz Xoxocotlán")),
            new EstadoMunicipiosItem("Puebla", List.of("Puebla", "Tehuacán", "San Andrés Cholula", "San Pedro Cholula", "Atlixco", "San Martín Texmelucan")),
            new EstadoMunicipiosItem("Querétaro", List.of("Querétaro", "San Juan del Río", "Corregidora", "El Marqués", "Tequisquiapan")),
            new EstadoMunicipiosItem("Quintana Roo", List.of("Benito Juárez", "Solidaridad", "Othón P. Blanco", "Cozumel", "Tulum", "Cancún")),
            new EstadoMunicipiosItem("San Luis Potosí", List.of("San Luis Potosí", "Soledad de Graciano Sánchez", "Ciudad Valles", "Matehuala", "Rioverde")),
            new EstadoMunicipiosItem("Sinaloa", List.of("Culiacán", "Mazatlán", "Ahome", "Guasave", "Navolato")),
            new EstadoMunicipiosItem("Sonora", List.of("Hermosillo", "Cajeme", "Nogales", "San Luis Río Colorado", "Guaymas")),
            new EstadoMunicipiosItem("Tabasco", List.of("Centro", "Cárdenas", "Comalcalco", "Huimanguillo", "Macuspana")),
            new EstadoMunicipiosItem("Tamaulipas", List.of("Reynosa", "Matamoros", "Nuevo Laredo", "Tampico", "Victoria", "Ciudad Madero")),
            new EstadoMunicipiosItem("Tlaxcala", List.of("Tlaxcala", "Apizaco", "Huamantla", "Chiautempan", "Zacatelco")),
            new EstadoMunicipiosItem("Veracruz", List.of("Veracruz", "Xalapa", "Coatzacoalcos", "Córdoba", "Orizaba", "Poza Rica de Hidalgo", "Boca del Río")),
            new EstadoMunicipiosItem("Yucatán", List.of("Mérida", "Kanasín", "Valladolid", "Progreso", "Tizimín")),
            new EstadoMunicipiosItem("Zacatecas", List.of("Zacatecas", "Guadalupe", "Fresnillo", "Jerez", "Río Grande"))
    );

    private static final List<NacionalidadItem> NACIONALIDADES = List.of(
            new NacionalidadItem("Mexicana", "México"),
            new NacionalidadItem("Estadounidense", "Estados Unidos"),
            new NacionalidadItem("Canadiense", "Canadá"),
            new NacionalidadItem("Colombiana", "Colombia"),
            new NacionalidadItem("Argentina", "Argentina"),
            new NacionalidadItem("Española", "España"),
            new NacionalidadItem("Chilena", "Chile"),
            new NacionalidadItem("Peruana", "Perú"),
            new NacionalidadItem("Brasileña", "Brasil"),
            new NacionalidadItem("Ecuatoriana", "Ecuador"),
            new NacionalidadItem("Venezolana", "Venezuela"),
            new NacionalidadItem("Guatemalteca", "Guatemala"),
            new NacionalidadItem("Hondureña", "Honduras"),
            new NacionalidadItem("Salvadoreña", "El Salvador"),
            new NacionalidadItem("Costarricense", "Costa Rica"),
            new NacionalidadItem("Panameña", "Panamá"),
            new NacionalidadItem("Cubana", "Cuba"),
            new NacionalidadItem("Dominicana", "República Dominicana"),
            new NacionalidadItem("Uruguaya", "Uruguay"),
            new NacionalidadItem("Paraguaya", "Paraguay"),
            new NacionalidadItem("Boliviana", "Bolivia"),
            new NacionalidadItem("Alemana", "Alemania"),
            new NacionalidadItem("Francesa", "Francia"),
            new NacionalidadItem("Italiana", "Italia"),
            new NacionalidadItem("Británica", "Reino Unido"),
            new NacionalidadItem("Portuguesa", "Portugal"),
            new NacionalidadItem("Suiza", "Suiza"),
            new NacionalidadItem("Neerlandesa", "Países Bajos"),
            new NacionalidadItem("Japonesa", "Japón"),
            new NacionalidadItem("Coreana", "Corea del Sur"),
            new NacionalidadItem("China", "China"),
            new NacionalidadItem("India", "India"),
            new NacionalidadItem("Australiana", "Australia"),
            new NacionalidadItem("Marroquí", "Marruecos"),
            new NacionalidadItem("Sudafricana", "Sudáfrica")
    );

    private static final List<String> OCUPACIONES = List.of(
            "Estudiante",
            "Empleado de sector privado",
            "Servidor público",
            "Comerciante",
            "Empresario / Independiente",
            "Ingeniero en sistemas / Tecnología",
            "Docente / Académico",
            "Profesional de la salud",
            "Contador / Finanzas",
            "Abogado / Jurídico",
            "Arquitecto / Diseño",
            "Técnico / Oficio",
            "Agricultor / Ganadero",
            "Transportista / Logística",
            "Ventas / Atención a clientes",
            "Administración / Recursos Humanos",
            "Mercadotecnia / Comunicación",
            "Trabajo del hogar",
            "Jubilado / Pensionado"
    );

    private static final List<IngresoMensualItem> INGRESOS_MENSUALES = List.of(
            new IngresoMensualItem("Menos de $5,000 MXN", new BigDecimal("4000.00")),
            new IngresoMensualItem("$5,000 a $10,000 MXN", new BigDecimal("7500.00")),
            new IngresoMensualItem("$10,001 a $15,000 MXN", new BigDecimal("12500.00")),
            new IngresoMensualItem("$15,001 a $25,000 MXN", new BigDecimal("20000.00")),
            new IngresoMensualItem("$25,001 a $40,000 MXN", new BigDecimal("32500.00")),
            new IngresoMensualItem("$40,001 a $60,000 MXN", new BigDecimal("50000.00")),
            new IngresoMensualItem("$60,001 a $100,000 MXN", new BigDecimal("80000.00")),
            new IngresoMensualItem("Más de $100,000 MXN", new BigDecimal("120000.00"))
    );

    private static final Map<String, String> ALIAS_ESTADOS = crearAliasEstados();

    private final RestClient restClient;
    private final String zippopotamBaseUrl;
    private final ClienteRepository clienteRepository;

    @Autowired
    public CatalogoRegistroServiceImpl(
            @Value("${app.catalogos.zippopotam-base-url:https://api.zippopotam.us/mx}") String zippopotamBaseUrl,
            @Autowired(required = false) ClienteRepository clienteRepository
    ) {
        this(crearRestClientPorDefecto(), zippopotamBaseUrl, clienteRepository);
    }

    public CatalogoRegistroServiceImpl(RestClient restClient, String zippopotamBaseUrl) {
        this(restClient, zippopotamBaseUrl, null);
    }

    public CatalogoRegistroServiceImpl(
            RestClient restClient,
            String zippopotamBaseUrl,
            ClienteRepository clienteRepository
    ) {
        this.restClient = restClient;
        this.zippopotamBaseUrl = zippopotamBaseUrl != null ? zippopotamBaseUrl.trim() : "https://api.zippopotam.us/mx";
        this.clienteRepository = clienteRepository;
    }

    private static RestClient crearRestClientPorDefecto() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(3000);
        factory.setReadTimeout(4000);
        return RestClient.builder().requestFactory(factory).build();
    }

    @Override
    public CodigoPostalResponse consultarCodigoPostal(String codigoPostal) {
        String cp = codigoPostal != null ? codigoPostal.trim() : "";
        if (!PATRON_CODIGO_POSTAL.matcher(cp).matches()) {
            throw new IllegalArgumentException("El código postal debe contener exactamente 5 dígitos.");
        }

        String base = zippopotamBaseUrl.endsWith("/")
                ? zippopotamBaseUrl.substring(0, zippopotamBaseUrl.length() - 1)
                : zippopotamBaseUrl;

        try {
            JsonNode raiz = restClient.get()
                    .uri(base + "/" + cp)
                    .retrieve()
                    .body(JsonNode.class);

            if (raiz == null || !raiz.has("places") || !raiz.get("places").isArray() || raiz.get("places").isEmpty()) {
                return new CodigoPostalResponse(cp, false, "México", "", "", List.of(), List.of());
            }

            Set<String> coloniasSet = new LinkedHashSet<>();
            String estadoCrudo = "";
            for (JsonNode lugar : raiz.get("places")) {
                if (estadoCrudo.isBlank() && lugar.hasNonNull("state")) {
                    estadoCrudo = lugar.get("state").asText("");
                }
                if (lugar.hasNonNull("place name")) {
                    String colonia = lugar.get("place name").asText("").trim();
                    if (!colonia.isBlank()) {
                        coloniasSet.add(colonia);
                    }
                }
            }

            String estadoNormalizado = normalizarNombreEstado(estadoCrudo);
            List<String> municipiosEstado = obtenerMunicipiosPorEstado(estadoNormalizado);
            List<String> colonias = new ArrayList<>(coloniasSet);
            String municipioSugerido = resolverMunicipioSugerido(cp, estadoNormalizado, municipiosEstado, colonias);

            return new CodigoPostalResponse(
                    cp,
                    true,
                    "México",
                    estadoNormalizado,
                    municipioSugerido,
                    municipiosEstado,
                    colonias
            );
        } catch (Exception ex) {
            log.warn("No fue posible consultar el código postal {} en el catálogo externo: {}", cp, ex.getMessage());
            return new CodigoPostalResponse(cp, false, "México", "", "", List.of(), List.of());
        }
    }

    @Override
    public CorreoDisponibilidadResponse verificarCorreoDisponible(String correo) {
        String limpio = correo != null ? correo.trim() : "";
        if (limpio.length() < 6 || limpio.length() > 100 || !PATRON_CORREO.matcher(limpio).matches()) {
            return new CorreoDisponibilidadResponse(
                    limpio,
                    false,
                    "Ingresa un correo electrónico válido (6 a 100 caracteres)."
            );
        }
        boolean existe = clienteRepository != null && clienteRepository.existsByCorreoIgnoreCase(limpio);
        if (existe) {
            return new CorreoDisponibilidadResponse(
                    limpio,
                    false,
                    "Este correo electrónico ya está registrado en GestoPago."
            );
        }
        return new CorreoDisponibilidadResponse(
                limpio,
                true,
                "Correo electrónico disponible."
        );
    }

    @Override
    public List<EstadoMunicipiosItem> listarEstados() {
        return ESTADOS_MEXICO;
    }

    @Override
    public List<NacionalidadItem> listarNacionalidades() {
        return NACIONALIDADES;
    }

    @Override
    public List<String> listarOcupaciones() {
        return OCUPACIONES;
    }

    @Override
    public List<IngresoMensualItem> listarIngresosMensuales() {
        return INGRESOS_MENSUALES;
    }

    private String normalizarNombreEstado(String estadoCrudo) {
        if (estadoCrudo == null || estadoCrudo.isBlank()) {
            return "";
        }
        String clave = normalizarTextoComparacion(estadoCrudo);
        String mapeado = ALIAS_ESTADOS.get(clave);
        if (mapeado != null) {
            return mapeado;
        }
        for (EstadoMunicipiosItem item : ESTADOS_MEXICO) {
            if (normalizarTextoComparacion(item.estado()).equals(clave)) {
                return item.estado();
            }
        }
        return estadoCrudo.trim();
    }

    private List<String> obtenerMunicipiosPorEstado(String estado) {
        String clave = normalizarTextoComparacion(estado);
        for (EstadoMunicipiosItem item : ESTADOS_MEXICO) {
            if (normalizarTextoComparacion(item.estado()).equals(clave)) {
                return item.municipios();
            }
        }
        return List.of();
    }

    private String resolverMunicipioSugerido(
            String cp,
            String estado,
            List<String> municipiosEstado,
            List<String> colonias
    ) {
        for (String colonia : colonias) {
            String coloniaNorm = normalizarTextoComparacion(colonia);
            for (String municipio : municipiosEstado) {
                if (normalizarTextoComparacion(municipio).equals(coloniaNorm)) {
                    return municipio;
                }
            }
        }

        int codigo = Integer.parseInt(cp);
        String porRango = resolverMunicipioPorRango(codigo, estado);
        if (!porRango.isBlank()) {
            return porRango;
        }
        for (String colonia : colonias) {
            String coloniaNorm = normalizarTextoComparacion(colonia);
            if (coloniaNorm.equals(normalizarTextoComparacion(estado))) {
                return estado;
            }
        }
        return "";
    }

    private String resolverMunicipioPorRango(int codigo, String estado) {
        if (codigo >= 37600 && codigo <= 37639) return "San Felipe";
        if (codigo >= 37000 && codigo <= 37599) return "León";
        if (codigo >= 36000 && codigo <= 36299) return "Guanajuato";
        if (codigo >= 36500 && codigo <= 36699) return "Irapuato";
        if (codigo >= 36700 && codigo <= 36899) return "Salamanca";
        if (codigo >= 38000 && codigo <= 38199) return "Celaya";
        if (codigo >= 37800 && codigo <= 37849) return "Dolores Hidalgo";
        if (codigo >= 37700 && codigo <= 37799) return "San Miguel de Allende";
        if (codigo >= 6000 && codigo <= 6999) return "Cuauhtémoc";
        if (codigo >= 1000 && codigo <= 1999) return "Álvaro Obregón";
        if (codigo >= 3000 && codigo <= 3999) return "Benito Juárez";
        if (codigo >= 4000 && codigo <= 4999) return "Coyoacán";
        if (codigo >= 11000 && codigo <= 11999) return "Miguel Hidalgo";
        if (codigo >= 44100 && codigo <= 44999) return "Guadalajara";
        if (codigo >= 45000 && codigo <= 45249) return "Zapopan";
        if (codigo >= 64000 && codigo <= 64999) return "Monterrey";
        if (codigo >= 66200 && codigo <= 66299) return "San Pedro Garza García";
        if (codigo >= 72000 && codigo <= 72699) return "Puebla";
        if (codigo >= 76000 && codigo <= 76299) return "Querétaro";
        if (codigo >= 20000 && codigo <= 20399) return "Aguascalientes";
        if (codigo >= 58000 && codigo <= 58399) return "Morelia";
        if (codigo >= 78000 && codigo <= 78499) return "San Luis Potosí";
        if (codigo >= 97000 && codigo <= 97399) return "Mérida";
        if (codigo >= 77500 && codigo <= 77539) return "Benito Juárez";
        if (codigo >= 22000 && codigo <= 22699) return "Tijuana";
        if (codigo >= 32000 && codigo <= 32699) return "Juárez";
        if (codigo >= 50000 && codigo <= 50299) return "Toluca";
        if (codigo >= 54000 && codigo <= 54199) return "Tlalnepantla de Baz";
        if (codigo >= 53000 && codigo <= 53999) return "Naucalpan de Juárez";
        if (codigo >= 62000 && codigo <= 62499) return "Cuernavaca";
        if ("Ciudad de México".equals(estado)) return "Cuauhtémoc";
        return "";
    }

    private static String normalizarTextoComparacion(String texto) {
        if (texto == null) {
            return "";
        }
        String descompuesto = Normalizer.normalize(texto.trim(), Normalizer.Form.NFD);
        return PATRON_DIACRITICOS.matcher(descompuesto).replaceAll("").toLowerCase(Locale.ROOT);
    }

    private static Map<String, String> crearAliasEstados() {
        Map<String, String> alias = new LinkedHashMap<>();
        alias.put("distrito federal", "Ciudad de México");
        alias.put("ciudad de mexico", "Ciudad de México");
        alias.put("cdmx", "Ciudad de México");
        alias.put("mexico", "Estado de México");
        alias.put("estado de mexico", "Estado de México");
        alias.put("nuevo leon", "Nuevo León");
        alias.put("queretaro", "Querétaro");
        alias.put("queretaro de arteaga", "Querétaro");
        alias.put("michoacan", "Michoacán");
        alias.put("michoacan de ocampo", "Michoacán");
        alias.put("san luis potosi", "San Luis Potosí");
        alias.put("yucatan", "Yucatán");
        alias.put("coahuila de zaragoza", "Coahuila");
        alias.put("veracruz de ignacio de la llave", "Veracruz");
        return alias;
    }
}
