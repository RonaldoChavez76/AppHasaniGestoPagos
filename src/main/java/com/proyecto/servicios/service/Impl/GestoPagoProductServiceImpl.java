package com.proyecto.servicios.service.Impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.proyecto.servicios.client.GestoPagoXmlProductsClient;
import com.proyecto.servicios.entity.gestopago.GestoPagoToken;
import com.proyecto.servicios.model.gestopago.GestoPagoCatalogEnricher;
import com.proyecto.servicios.model.gestopago.GestoPagoLogoUrl;
import com.proyecto.servicios.model.gestopago.GestoPagoProductDto;
import com.proyecto.servicios.model.gestopago.GestoPagoProductListResponse;
import com.proyecto.servicios.model.gestopago.GestoPagoProductXmlItem;
import com.proyecto.servicios.model.gestopago.GestoPagoProductXmlResponse;
import com.proyecto.servicios.service.GestoPagoTokenService;
import com.proyecto.servicios.service.GestoPagoProductService;
import feign.FeignException;
import feign.RetryableException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public class GestoPagoProductServiceImpl implements GestoPagoProductService {

    private final GestoPagoXmlProductsClient productsClient;
    private final GestoPagoTokenService tokenService;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final Integer idDistribuidor;
    private final String codigoDispositivo;
    private final String apiKey;
    private final String logoBaseUrl;

    public GestoPagoProductServiceImpl(
            GestoPagoXmlProductsClient productsClient,
            GestoPagoTokenService tokenService,
            Integer idDistribuidor,
            String codigoDispositivo,
            String apiKey) {
        this(productsClient, tokenService, idDistribuidor, codigoDispositivo, apiKey, GestoPagoLogoUrl.BASE_URL_DEFECTO);
    }

    @Autowired
    public GestoPagoProductServiceImpl(
            GestoPagoXmlProductsClient productsClient,
            GestoPagoTokenService tokenService,
            @Value("${gestopago.auth.id-distribuidor}") Integer idDistribuidor,
            @Value("${gestopago.auth.codigo-dispositivo}") String codigoDispositivo,
            @Value("${gestopago.auth.api-key}") String apiKey,
            @Value("${gestopago.products.logo-base-url:" + GestoPagoLogoUrl.BASE_URL_DEFECTO + "}") String logoBaseUrl) {
        this.productsClient = productsClient;
        this.tokenService = tokenService;
        this.idDistribuidor = idDistribuidor;
        this.codigoDispositivo = codigoDispositivo;
        this.apiKey = apiKey;
        this.logoBaseUrl = logoBaseUrl;
    }

    @Override
    public GestoPagoProductListResponse obtenerProductos() {
        log.info("Iniciando consulta de productos en GestoPago");
        try {
            String token = obtenerToken();
            GestoPagoProductXmlResponse xmlResponse = productsClient.getProductListXml(
                    "Bearer " + token, apiKey, "application/xml");
            GestoPagoProductListResponse response = mapXmlResponse(xmlResponse);
            log.info("Consulta de productos en GestoPago finalizada correctamente");
            return response;
        } catch (RetryableException exception) {
            log.error("Timeout o error de comunicación al consultar productos en GestoPago");
            throw new GestoPagoIntegrationException("No fue posible comunicarse con GestoPago", HttpStatus.GATEWAY_TIMEOUT, exception);
        } catch (FeignException exception) {
            if (exception.status() == HttpStatus.UNAUTHORIZED.value()) {
                log.error("Error de autenticación al consultar productos en GestoPago");
                throw new GestoPagoIntegrationException("La autenticación con GestoPago fue rechazada", HttpStatus.UNAUTHORIZED, exception);
            }
            log.error("GestoPago respondió con estado HTTP {} al consultar productos", exception.status(), exception);
            throw new GestoPagoIntegrationException("GestoPago rechazó la consulta de productos", exception);
        } catch (Exception exception) {
            log.error("Error inesperado al consultar productos en GestoPago", exception);
            throw new GestoPagoIntegrationException("Error al consultar productos en GestoPago", exception);
        }
    }

    private String obtenerToken() {
        GestoPagoToken token = tokenService.obtenerTokenActivo(idDistribuidor, codigoDispositivo)
                .orElseGet(() -> {
                    tokenService.renovarToken();
                    return tokenService.obtenerTokenActivo(idDistribuidor, codigoDispositivo).orElse(null);
                });

        if (token == null || token.getToken() == null || token.getToken().isBlank()) {
            throw new GestoPagoIntegrationException(
                    "No fue posible obtener el token de GestoPago", HttpStatus.UNAUTHORIZED, null);
        }
        return token.getToken();
    }

    private GestoPagoProductListResponse mapXmlResponse(GestoPagoProductXmlResponse xmlResponse) {
        GestoPagoProductListResponse response = new GestoPagoProductListResponse();
        if (xmlResponse == null) {
            return response;
        }

        if (xmlResponse.getMensaje() != null) {
            response.setCode(parseCode(xmlResponse.getMensaje().getCodigo()));
            response.setMessage(xmlResponse.getMensaje().getTexto());
        }

        ArrayNode products = objectMapper.createArrayNode();
        for (GestoPagoProductXmlItem item : xmlResponse.getItems()) {
            GestoPagoProductDto product = new GestoPagoProductDto();

            GestoPagoCatalogEnricher.CatalogMetadata meta = GestoPagoCatalogEnricher.enriquecer(
                    item.getIdProducto(),
                    item.getProducto(),
                    item.getServicio(),
                    item.getIdServicio(),
                    item.getTipoFront()
            );
            product.setServicio(meta.servicio());
            product.setProducto(item.getProducto());
            product.setIdServicio(meta.idServicio());
            product.setIdProducto(item.getIdProducto());
            product.setIdCatTipoServicio(item.getIdCatTipoServicio());
            product.setTipoFront(meta.tipoFront());
            product.setHasDigitoVerificador(item.getHasDigitoVerificador());
            product.setTipoReferencia(item.getTipoReferencia());
            product.setPrecio(item.getPrecio());
            product.setShowAyuda(item.getShowAyuda());
            product.setLegend(GestoPagoCatalogEnricher.resolverLeyendaPorServicio(
                    item.getIdProducto(),
                    item.getProducto(),
                    meta.servicio(),
                    meta.idServicio(),
                    meta.tipoFront(),
                    item.getLegend()
            ));
            product.setLogoUrl(GestoPagoLogoUrl.construirSeguro(logoBaseUrl, meta.idServicio(), item.getIdProducto()));

            // Campos estándar y de compatibilidad
            String id = item.getIdProducto() != null && !item.getIdProducto().isBlank()
                    ? item.getIdProducto()
                    : item.getIdServicio();
            product.setId(id);
            product.setCode(id);
            product.setName(item.getProducto() != null && !item.getProducto().isBlank()
                    ? item.getProducto()
                    : item.getServicio());
            product.setPrice(item.getPrecio());
            product.setActive(true);

            products.add(objectMapper.valueToTree(product));
        }
        response.setData(products);
        return response;
    }

    private Integer parseCode(String code) {
        try {
            return code == null ? null : Integer.valueOf(code);
        } catch (NumberFormatException exception) {
            return null;
        }
    }
}