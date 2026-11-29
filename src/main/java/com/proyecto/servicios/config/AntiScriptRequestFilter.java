package com.proyecto.servicios.config;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ReadListener;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletInputStream;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.Iterator;
import java.util.Map;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class AntiScriptRequestFilter extends OncePerRequestFilter {

    private static final String MENSAJE_RECHAZO =
            "{\"success\":false,\"message\":\"Se detect\\u00f3 contenido no permitido en los datos enviados.\",\"data\":null}";

    private final ObjectMapper objectMapper;

    public AntiScriptRequestFilter(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String metodo = request.getMethod();
        if ("OPTIONS".equalsIgnoreCase(metodo)) {
            return true;
        }
        String uri = request.getRequestURI();
        if (uri == null) {
            return false;
        }
        return uri.startsWith("/swagger-ui")
                || uri.startsWith("/v3/api-docs")
                || uri.startsWith("/actuator");
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain)
            throws ServletException, IOException {

        if (contieneParametrosMaliciosos(request.getParameterMap())) {
            escribirError(response);
            return;
        }

        String metodo = request.getMethod();
        String contentType = request.getContentType();
        boolean esJsonConCuerpo = ("POST".equalsIgnoreCase(metodo)
                        || "PUT".equalsIgnoreCase(metodo)
                        || "PATCH".equalsIgnoreCase(metodo))
                && contentType != null
                && contentType.toLowerCase().contains(MediaType.APPLICATION_JSON_VALUE);

        if (!esJsonConCuerpo) {
            filterChain.doFilter(request, response);
            return;
        }

        byte[] cuerpo = request.getInputStream().readAllBytes();
        if (cuerpo.length > 0 && jsonContieneScript(cuerpo)) {
            escribirError(response);
            return;
        }

        HttpServletRequest envuelta = new CachedBodyHttpServletRequest(request, cuerpo);
        filterChain.doFilter(envuelta, response);
    }

    private boolean contieneParametrosMaliciosos(Map<String, String[]> parametros) {
        if (parametros == null || parametros.isEmpty()) {
            return false;
        }
        for (Map.Entry<String, String[]> entrada : parametros.entrySet()) {
            if (AntiScriptValidator.contieneScriptMalicioso(entrada.getKey())) {
                return true;
            }
            String[] valores = entrada.getValue();
            if (valores != null) {
                for (String valor : valores) {
                    if (AntiScriptValidator.contieneScriptMalicioso(valor)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private boolean jsonContieneScript(byte[] cuerpo) {
        try {
            JsonNode raiz = objectMapper.readTree(cuerpo);
            return nodoContieneScript(raiz);
        } catch (IOException ex) {
            String crudo = new String(cuerpo, StandardCharsets.UTF_8);
            return AntiScriptValidator.contieneScriptMalicioso(crudo);
        }
    }

    private boolean nodoContieneScript(JsonNode nodo) {
        if (nodo == null || nodo.isNull()) {
            return false;
        }
        if (nodo.isTextual()) {
            return AntiScriptValidator.contieneScriptMalicioso(nodo.asText());
        }
        if (nodo.isArray()) {
            for (JsonNode hijo : nodo) {
                if (nodoContieneScript(hijo)) {
                    return true;
                }
            }
            return false;
        }
        if (nodo.isObject()) {
            Iterator<Map.Entry<String, JsonNode>> campos = nodo.fields();
            while (campos.hasNext()) {
                Map.Entry<String, JsonNode> entrada = campos.next();
                if (AntiScriptValidator.contieneScriptMalicioso(entrada.getKey())
                        || nodoContieneScript(entrada.getValue())) {
                    return true;
                }
            }
        }
        return false;
    }

    private void escribirError(HttpServletResponse response) throws IOException {
        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write(MENSAJE_RECHAZO);
    }

    private static final class CachedBodyHttpServletRequest extends HttpServletRequestWrapper {

        private final byte[] cuerpo;

        private CachedBodyHttpServletRequest(HttpServletRequest request, byte[] cuerpo) {
            super(request);
            this.cuerpo = cuerpo;
        }

        @Override
        public ServletInputStream getInputStream() {
            final ByteArrayInputStream bais = new ByteArrayInputStream(cuerpo);
            return new ServletInputStream() {
                @Override
                public boolean isFinished() {
                    return bais.available() == 0;
                }

                @Override
                public boolean isReady() {
                    return true;
                }

                @Override
                public void setReadListener(ReadListener readListener) {
                }

                @Override
                public int read() {
                    return bais.read();
                }
            };
        }

        @Override
        public BufferedReader getReader() {
            String encoding = getCharacterEncoding();
            Charset charset = encoding != null ? Charset.forName(encoding) : StandardCharsets.UTF_8;
            return new BufferedReader(new InputStreamReader(getInputStream(), charset));
        }
    }
}
