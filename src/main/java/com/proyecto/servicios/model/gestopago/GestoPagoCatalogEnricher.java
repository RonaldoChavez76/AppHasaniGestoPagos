package com.proyecto.servicios.model.gestopago;

import java.util.Locale;
import java.util.Map;
import java.util.Set;

public final class GestoPagoCatalogEnricher {

    public record CatalogMetadata(String servicio, String idServicio, String tipoFront) {
    }

    private static final Set<String> IDS_SERVICIO_LOGO_OFICIAL_VERIFICADOS = Set.of(
            "56", "71", "76", "79", "107", "108", "116", "128", "133", "166", "178", "187"
    );

    private static final Set<String> PRODUCTOS_ATT = Set.of(
            "577", "298", "299", "300", "301", "302", "495", "496", "578", "398", "272"
    );

    private static final Set<String> PRODUCTOS_TELCEL = Set.of(
            "582", "403", "404", "405", "406", "407", "408", "409", "410", "7222",
            "20246", "20247", "20302", "20303", "20304", "20305", "20319", "20320",
            "20321", "20322", "20323", "20324", "20325", "20326", "20327", "20328",
            "20329", "20330", "20331", "20332", "20333", "20334", "20335", "20336",
            "20337", "20338", "20339", "20340", "20341", "20342", "20349", "18723",
            "18467", "19598", "19599", "19600", "19602", "19603", "18841", "18842",
            "638", "639", "640", "641", "642", "643", "644", "5760", "7219",
            "543", "544", "545", "546", "547", "548", "552", "7033",
            "19721", "19722", "19723", "5880", "6671", "5878", "6668"
    );

    private static final Set<String> PRODUCTOS_UNEFON = Set.of(
            "579", "306", "307", "308", "309", "310", "499", "500", "580"
    );

    private static final Set<String> PRODUCTOS_MOVISTAR = Set.of(
            "373", "374", "375", "376", "377", "378", "379", "380",
            "381", "382", "383", "384", "385", "386", "387", "388",
            "5874", "217"
    );

    private static final Set<String> PRODUCTOS_APP_STORE = Set.of(
            "12718", "12721", "12724", "12727", "12730"
    );

    private static final Set<String> PRODUCTOS_AMAZON = Set.of(
            "200", "7513", "7516", "7519", "7522", "530", "9978", "9981"
    );

    private static final Set<String> PRODUCTOS_NETFLIX = Set.of(
            "7030", "10364", "10331", "7459", "10334", "533"
    );

    private static final Set<String> PRODUCTOS_CFE = Set.of("597", "7357");
    private static final Set<String> PRODUCTOS_TELMEX = Set.of("271", "7270");
    private static final Set<String> PRODUCTOS_IZZI = Set.of("205", "520");
    private static final Set<String> PRODUCTOS_PILLOFON = Set.of(
            "19137", "9840", "9843", "9846", "9849", "9852", "9855", "18126"
    );
    private static final Set<String> PRODUCTOS_KRISPY = Set.of(
            "460", "7210", "7213", "7216", "18035", "19386"
    );
    private static final Set<String> PRODUCTOS_CINEPOLIS = Set.of(
            "5896", "5907", "6433", "6436", "5898", "487", "469", "486", "488", "19387",
            "5950", "18867", "5949", "5900", "6251", "6248", "18866", "6722", "6245",
            "6242", "5912", "5913", "5914", "5915", "17242"
    );
    private static final Set<String> PRODUCTOS_CINEMEX = Set.of(
            "5276", "5269", "5270", "19639", "19640", "19641", "19642", "19643",
            "12658", "12751", "12661", "12754", "12664", "12667", "12121", "12223", "12226"
    );
    private static final Set<String> PRODUCTOS_XBOX = Set.of(
            "6046", "6047", "6048", "6049", "6050", "6051", "6052",
            "19821", "19822", "6680", "6683", "6403", "6406"
    );

    private static final Map<String, String> PRODUCTOS_SERVICIO_DIRECTO = Map.ofEntries(
            Map.entry("185", "56"),
            Map.entry("656", "187"),
            Map.entry("209", "79"),
            Map.entry("5265", "128")
    );

    private GestoPagoCatalogEnricher() {
    }

    public static boolean tieneLogoOficialVerificado(String idServicio) {
        return idServicio != null && IDS_SERVICIO_LOGO_OFICIAL_VERIFICADOS.contains(idServicio.trim());
    }

    public static CatalogMetadata enriquecer(
            String productIdRaw,
            String nameRaw,
            String servicioActual,
            String idServicioActual,
            String tipoFrontActual
    ) {
        String pid = productIdRaw != null ? productIdRaw.trim() : "";
        String nombre = nameRaw != null ? nameRaw.trim() : "";
        String upper = (nombre + " " + (servicioActual != null ? servicioActual : "")).toUpperCase(Locale.ROOT);

        String servicioInferido = inferirServicio(pid, upper);
        String idServicioInferido = inferirIdServicioVerificado(pid, upper, servicioInferido);
        String tipoFrontInferido = inferirTipoFront(pid, upper);

        String servicioFinal = noVacio(servicioActual) ? servicioActual.trim() : servicioInferido;
        String idServicioFinal = noVacio(idServicioActual) ? idServicioActual.trim() : idServicioInferido;
        String tipoFrontFinal = noVacio(tipoFrontActual) ? tipoFrontActual.trim() : tipoFrontInferido;

        return new CatalogMetadata(servicioFinal, idServicioFinal, tipoFrontFinal);
    }

    private static String inferirServicio(String pid, String upper) {
        if (PRODUCTOS_ATT.contains(pid) || upper.contains("AT&T") || upper.contains("AT-T")) {
            return "AT&T";
        }
        if (PRODUCTOS_TELCEL.contains(pid) || upper.contains("TELCEL") || upper.contains("AMIGO")) {
            return "Telcel";
        }
        if (PRODUCTOS_UNEFON.contains(pid) || upper.contains("UNEFON")) {
            return "Unefon";
        }
        if (PRODUCTOS_MOVISTAR.contains(pid) || upper.contains("MOVISTAR")) {
            return "Movistar";
        }
        if (PRODUCTOS_APP_STORE.contains(pid) || upper.contains("ITUNES") || upper.contains("APP STORE")) {
            return "App Store";
        }
        if (PRODUCTOS_AMAZON.contains(pid) || upper.contains("AMAZON")) {
            return "Amazon";
        }
        if (PRODUCTOS_NETFLIX.contains(pid) || upper.contains("NETFLIX")) {
            return "Netflix";
        }
        if (PRODUCTOS_CFE.contains(pid) || upper.contains("CFE")) {
            return "CFE";
        }
        if (PRODUCTOS_TELMEX.contains(pid) || upper.contains("TELMEX")) {
            return "Telmex";
        }
        if (PRODUCTOS_IZZI.contains(pid) || upper.contains("IZZI")) {
            return "Izzi Telecom";
        }
        if ("185".equals(pid) || upper.contains("AGUAKAN") || upper.contains("AGUA CANCUN")) {
            return "Aguakan";
        }
        if ("656".equals(pid) || upper.contains("AGUAS DE SALTILLO")) {
            return "Aguas de Saltillo";
        }
        if ("209".equals(pid) || upper.contains("AVON")) {
            return "Avon";
        }
        if ("5265".equals(pid) || upper.contains("ZETA GAS")) {
            return "Zeta Gas";
        }
        if (upper.contains("BAIT")) return "Bait";
        if (upper.contains("VIRGIN")) return "Virgin Mobile";
        if (PRODUCTOS_PILLOFON.contains(pid) || upper.contains("PILLOFON")) return "Pillofon";
        if (upper.contains("WIMO")) return "Wimo";
        if (upper.contains("ULTRACEL")) return "Ultracel";
        if (upper.contains("VALOR ")) return "Valor Telecom";
        if (upper.contains("MIMOVIL")) return "Mimovil";
        if (upper.contains("BIG ") || upper.contains("SUPER BIG")) return "Bigcel";
        if (upper.contains("PLAN LIKE")) return "Likephone";
        if (upper.contains("BIENESTAR")) return "Internet Bienestar";
        if (upper.contains("TELMOVIL")) return "Telmovil";
        if (upper.contains("CHIPMACROPAY")) return "Macropay";
        if (PRODUCTOS_CINEPOLIS.contains(pid) || upper.contains("CINEPOLIS")) return "Cinépolis";
        if (PRODUCTOS_CINEMEX.contains(pid) || upper.contains("CINEMEX") || upper.contains("SALA PLATINO")) return "Cinemex";
        if (upper.contains("CINEDOT")) return "CineDot";
        if (PRODUCTOS_XBOX.contains(pid) || upper.contains("XBOX") || upper.contains("GAME PASS") || upper.contains("MINECOINS")) return "Xbox";
        if (upper.contains("PLAYSTATION")) return "PlayStation";
        if (upper.contains("NINTENDO")) return "Nintendo";
        if (upper.contains("SPOTIFY")) return "Spotify";
        if (upper.contains("GOOGLE PLAY")) return "Google Play";
        if (upper.contains("YOUTUBE")) return "YouTube";
        if (upper.contains("VIX")) return "ViX";
        if (upper.contains("BLIZZARD")) return "Blizzard";
        if (upper.contains("FORTNITE")) return "Fortnite";
        if (upper.contains("FREE FIRE")) return "Free Fire";
        if (upper.contains("ROBLOX")) return "Roblox";
        if (upper.contains("RAZER")) return "Razer Gold";
        if (upper.contains("TINDER")) return "Tinder";
        if (upper.contains("STARBUCKS")) return "Starbucks";
        if (PRODUCTOS_KRISPY.contains(pid) || upper.contains("KRISPY") || upper.contains("GLASEADA")) return "Krispy Kreme";
        if (upper.contains("GANDHI")) return "Librerías Gandhi";
        if (upper.contains("ENVIAFLORES")) return "EnvíaFlores";
        if (upper.contains("UBER")) return "Uber";
        if (upper.contains("COPPEL")) return "Coppel";
        if (upper.contains("ELEKTRA")) return "Elektra";
        if (upper.contains("TOTALPLAY")) return "Totalplay";
        if (upper.contains("MEGACABLE")) return "Megacable";
        if (upper.contains("SKY") || upper.contains("VETV")) return "Sky";
        if (upper.contains("DISH") || "625".equals(pid)) return "Dish";
        if (upper.contains("STARTV")) return "StarTV";
        if (upper.contains("BLUETELECOM")) return "BlueTelecom";
        if (upper.contains("HUGHESNET")) return "HughesNet";
        if (upper.contains("AXTEL")) return "Axtel";
        if (upper.contains("TELEVIA")) return "Televía";
        if (upper.contains("EASYTRIP")) return "Easytrip";
        if (upper.contains("NATURGY") || "7276".equals(pid)) return "Naturgy";
        if (upper.contains("MAXIGAS") || upper.contains("ENGIE")) return "Engie MaxiGas";
        if (upper.contains("INFONAVIT") || "12541".equals(pid)) return "Infonavit";
        if (upper.contains("AFORE") || upper.contains("APORTACION")) return "AFORE";
        if (upper.contains("KASPERSKY")) return "Kaspersky";
        if (upper.contains("BITDEFENDER")) return "Bitdefender";
        if (upper.contains("NORTON")) return "Norton";
        if (upper.contains("MCAFEE")) return "McAfee";
        if (upper.contains("365 ")) return "Microsoft 365";
        if (upper.contains("FACTURAFIEL")) return "FacturaFiel";
        if (upper.contains("ABIB")) return "ABIB";
        if (upper.contains("CALIENTE")) return "Caliente";
        if (upper.contains("AGUA") || upper.contains("CAPA") || upper.contains("CESP")
                || upper.contains("SIAPA") || upper.contains("JMAS") || upper.contains("JAPAY")
                || upper.contains("JUMAPAM") || upper.contains("CMAS")) {
            return "Agua y Drenaje";
        }
        if (upper.contains("GOBIERNO") || upper.contains("TESORERIA") || upper.contains("SECRETARIA")
                || upper.contains("MUNICIPIO") || upper.contains("PREDIAL") || upper.contains("TENECIA")
                || upper.contains("INFRACCIONES") || upper.contains("IMPUESTOS")) {
            return "Gobierno y Tesorería";
        }
        if (upper.contains("UNIVERSIDAD") || upper.contains("COLEGIO") || upper.contains("BACHILLERATO")) {
            return "Educación";
        }
        if (upper.contains("RECARGA") || upper.contains("PAQUETE") || upper.contains("MIFI")) {
            return "Telefonía Móvil";
        }
        return "GestoPago Servicios";
    }

    private static String inferirIdServicioVerificado(String pid, String upper, String servicio) {
        if (PRODUCTOS_SERVICIO_DIRECTO.containsKey(pid)) {
            return PRODUCTOS_SERVICIO_DIRECTO.get(pid);
        }
        return switch (servicio) {
            case "Telcel" -> "133";
            case "AT&T" -> "108";
            case "Unefon" -> "116";
            case "CFE" -> "166";
            case "Telmex" -> "107";
            case "Izzi Telecom" -> "76";
            case "Amazon" -> "71";
            case "Netflix" -> "178";
            case "Aguakan" -> "56";
            case "Aguas de Saltillo" -> "187";
            case "Avon" -> "79";
            case "Zeta Gas" -> "128";
            default -> {
                if (upper.contains("TELCEL")) yield "133";
                if (upper.contains("UNEFON")) yield "116";
                if (upper.contains("CFE")) yield "166";
                if (upper.contains("TELMEX")) yield "107";
                if (upper.contains("IZZI")) yield "76";
                if (upper.contains("AMAZON")) yield "71";
                if (upper.contains("NETFLIX")) yield "178";
                yield null;
            }
        };
    }

    private static String inferirTipoFront(String pid, String upper) {
        if ("272".equals(pid) || "217".equals(pid) || "5878".equals(pid) || "6668".equals(pid)
                || upper.contains("PAGO DE RECIBO") || upper.contains("CONSULTA DE SALDO")
                || upper.contains("CONSULTA SALDO") || upper.contains("POSPAGO")) {
            return "2";
        }
        if (PRODUCTOS_ATT.contains(pid) || PRODUCTOS_TELCEL.contains(pid)
                || PRODUCTOS_UNEFON.contains(pid) || PRODUCTOS_MOVISTAR.contains(pid)
                || PRODUCTOS_APP_STORE.contains(pid) || PRODUCTOS_AMAZON.contains(pid)
                || PRODUCTOS_NETFLIX.contains(pid) || PRODUCTOS_PILLOFON.contains(pid)
                || PRODUCTOS_CINEPOLIS.contains(pid) || PRODUCTOS_CINEMEX.contains(pid)
                || PRODUCTOS_XBOX.contains(pid) || PRODUCTOS_KRISPY.contains(pid)) {
            return "1";
        }
        if (upper.contains("RECARGA") || upper.contains("PAQUETE") || upper.contains("AMIGO")
                || upper.contains("BAIT") || upper.contains("VIRGIN") || upper.contains("WIMO")
                || upper.contains("ULTRACEL") || upper.contains("VALOR ") || upper.contains("MIMOVIL")
                || upper.contains("TARJETA") || upper.contains("SPOTIFY") || upper.contains("GOOGLE PLAY")
                || upper.contains("PLAYSTATION") || upper.contains("NINTENDO") || upper.contains("YOUTUBE")
                || upper.contains("VIX") || upper.contains("STARBUCKS") || upper.contains("ROBLOX")
                || upper.contains("FREE FIRE") || upper.contains("FORTNITE") || upper.contains("BLIZZARD")) {
            return "1";
        }
        return "2";
    }

    private static boolean noVacio(String valor) {
        return valor != null && !valor.isBlank();
    }
}
