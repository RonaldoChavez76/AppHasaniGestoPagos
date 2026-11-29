package com.proyecto.servicios.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class AntiScriptRequestFilterTest {

    @Test
    void detectaPayloadsMaliciososYPermiteDatosValidos() {
        assertTrue(AntiScriptValidator.contieneScriptMalicioso("<script>alert(1)</script>"));
        assertTrue(AntiScriptValidator.contieneScriptMalicioso("<img src=x onerror=alert(1)>"));
        assertTrue(AntiScriptValidator.contieneScriptMalicioso("javascript:alert(1)"));
        assertTrue(AntiScriptValidator.contieneScriptMalicioso("'; DROP TABLE usuarios; --"));
        assertTrue(AntiScriptValidator.contieneScriptMalicioso("eval(document.cookie)"));

        assertFalse(AntiScriptValidator.contieneScriptMalicioso("Ana María López"));
        assertFalse(AntiScriptValidator.contieneScriptMalicioso("Segura2026!"));
        assertFalse(AntiScriptValidator.contieneScriptMalicioso("AT&T"));
        assertFalse(AntiScriptValidator.contieneScriptMalicioso("Av. Reforma #100"));
        assertFalse(AntiScriptValidator.contieneScriptMalicioso("ana.lopez@correo.com"));
    }

    @Test
    void bloqueaPostJsonConScriptSinInvocarFilterChain() throws Exception {
        AntiScriptRequestFilter filtro = new AntiScriptRequestFilter(new ObjectMapper());
        MockHttpServletRequest req = new MockHttpServletRequest("POST", "/clientes");
        req.setContentType("application/json");
        req.setContent("{\"primerNombre\":\"<script>alert(1)</script>\"}".getBytes(StandardCharsets.UTF_8));
        MockHttpServletResponse res = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);

        filtro.doFilter(req, res, chain);

        assertEquals(400, res.getStatus());
        assertTrue(res.getContentAsString().contains("contenido no permitido"));
        verify(chain, never()).doFilter(any(ServletRequest.class), any(ServletResponse.class));
    }

    @Test
    void permitePostJsonValidoYConservaElCuerpoParaControlador() throws Exception {
        AntiScriptRequestFilter filtro = new AntiScriptRequestFilter(new ObjectMapper());
        MockHttpServletRequest req = new MockHttpServletRequest("POST", "/clientes");
        req.setContentType("application/json");
        String payload = "{\"primerNombre\":\"Ana\",\"password\":\"Segura2026!\"}";
        req.setContent(payload.getBytes(StandardCharsets.UTF_8));
        MockHttpServletResponse res = new MockHttpServletResponse();

        AtomicReference<String> cuerpoLeidoEnChain = new AtomicReference<>();
        FilterChain chain = (request, response) -> {
            HttpServletRequest httpReq = (HttpServletRequest) request;
            cuerpoLeidoEnChain.set(new String(httpReq.getInputStream().readAllBytes(), StandardCharsets.UTF_8));
        };

        filtro.doFilter(req, res, chain);

        assertEquals(200, res.getStatus());
        assertEquals(payload, cuerpoLeidoEnChain.get());
    }
}
