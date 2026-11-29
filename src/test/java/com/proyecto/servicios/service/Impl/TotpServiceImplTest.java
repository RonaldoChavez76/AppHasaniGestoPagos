package com.proyecto.servicios.service.Impl;

import com.proyecto.servicios.entity.onboarding.Cliente;
import com.proyecto.servicios.entity.onboarding.Cuenta;
import com.proyecto.servicios.entity.onboarding.RolUsuario;
import com.proyecto.servicios.entity.onboarding.Usuario;
import com.proyecto.servicios.model.onboarding.Login2faChallengeResponse;
import com.proyecto.servicios.model.onboarding.Login2faSolicitudRequest;
import com.proyecto.servicios.model.onboarding.Login2faVerificacionRequest;
import com.proyecto.servicios.model.onboarding.LoginResponse;
import com.proyecto.servicios.model.onboarding.TotpActivarRequest;
import com.proyecto.servicios.model.onboarding.TotpConfiguracionResponse;
import com.proyecto.servicios.model.onboarding.TotpDesactivarRequest;
import com.proyecto.servicios.model.onboarding.TotpEstadoResponse;
import com.proyecto.servicios.model.seguridad.TwoFactorOtpResponse;
import com.proyecto.servicios.repositorys.onboarding.CuentaRepository;
import com.proyecto.servicios.repositorys.onboarding.UsuarioRepository;
import com.proyecto.servicios.service.Impl.onboarding.AutenticacionServiceImpl;
import com.proyecto.servicios.service.onboarding.JwtTokenService;
import com.proyecto.servicios.service.seguridad.TwoFactorAuthService;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TotpServiceImplTest {

    @Test
    void generaSecretoCifradoQrYValidaCodigoRfc6238SinReutilizacion() {
        TotpServiceImpl totpService = new TotpServiceImpl(null, "clave-prueba-totp-256");

        String secreto = totpService.generarSecretoBase32();
        assertNotNull(secreto);
        assertTrue(secreto.matches("^[A-Z2-7]{32}$"));

        String cifrado = totpService.cifrarSecreto(secreto);
        assertTrue(cifrado.startsWith("GCM:"));
        assertNotEquals(secreto, cifrado);
        assertEquals(secreto, totpService.descifrarSecreto(cifrado));

        String uri = totpService.construirOtpAuthUri("ana.lopez@correo.com", secreto);
        assertTrue(uri.startsWith("otpauth://totp/"));
        assertTrue(uri.contains("secret=" + secreto));
        assertTrue(uri.contains("issuer=GestoPago%20Digital"));

        String qrDataUri = totpService.generarQrDataUri(uri);
        assertTrue(qrDataUri.startsWith("data:image/png;base64,"));
        assertTrue(qrDataUri.length() > 150);

        String codigoRfc = totpService.generarCodigoEnPaso("GEZDGNBVGY3TQOJQGEZDGNBVGY3TQOJQ", 1L);
        assertEquals("287082", codigoRfc);

        String codigoActual = totpService.generarCodigoActual(secreto);
        assertTrue(totpService.verificarCodigo(secreto, codigoActual));
        assertFalse(totpService.verificarCodigo(secreto, "000000".equals(codigoActual) ? "999999" : "000000"));

        totpService.validarYConsumirCodigoLogin(10L, cifrado, codigoActual);
        assertThrows(
                IllegalArgumentException.class,
                () -> totpService.validarYConsumirCodigoLogin(10L, cifrado, codigoActual)
        );
    }

    @Test
    void flujoCompletoConfigurarActivarLoginTotpYFallbackCorreoEnAutenticacionService() {
        UsuarioRepository usuarioRepository = Mockito.mock(UsuarioRepository.class);
        CuentaRepository cuentaRepository = Mockito.mock(CuentaRepository.class);
        TwoFactorAuthService twoFactorAuthService = Mockito.mock(TwoFactorAuthService.class);
        JwtTokenService jwtTokenService = Mockito.mock(JwtTokenService.class);
        PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
        TotpServiceImpl totpService = new TotpServiceImpl(null, "clave-prueba-totp-256");

        Cliente cliente = new Cliente();
        cliente.setId(7L);
        cliente.setCorreo("ana.lopez@correo.com");
        cliente.setPrimerNombre("Ana");
        cliente.setApellidoPaterno("López");
        cliente.setActivo(true);

        Usuario usuario = new Usuario();
        usuario.setId(15L);
        usuario.setCliente(cliente);
        usuario.setRol(RolUsuario.CLIENTE);
        usuario.setActivo(true);
        usuario.setPasswordHash(passwordEncoder.encode("Segura2026!"));

        Cuenta cuenta = new Cuenta();
        cuenta.setId(3L);
        cuenta.setCliente(cliente);
        cuenta.setNumeroCuenta("4229215075268914");
        cuenta.setSaldo(new BigDecimal("2480.00"));
        cuenta.setEstatus("ACTIVA");

        when(usuarioRepository.findById(15L)).thenReturn(Optional.of(usuario));
        when(usuarioRepository.findByCliente_Correo("ana.lopez@correo.com")).thenReturn(Optional.of(usuario));
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));
        when(cuentaRepository.findFirstByClienteIdAndEstatusIgnoreCaseOrderByIdAsc(7L, "ACTIVA"))
                .thenReturn(Optional.of(cuenta));
        when(jwtTokenService.validar("token-sesion"))
                .thenReturn(Optional.of(new JwtTokenService.AuthenticatedUser(15L, 7L, "ana.lopez@correo.com")));
        when(jwtTokenService.emit(anyString(), any(), any(), anyString(), anyString()))
                .thenReturn(new JwtTokenService.Token("jwt-nuevo", Instant.now().plusSeconds(900), 900));

        AutenticacionServiceImpl authService = new AutenticacionServiceImpl(
                usuarioRepository,
                passwordEncoder,
                jwtTokenService,
                null,
                twoFactorAuthService,
                cuentaRepository,
                totpService
        );

        TotpEstadoResponse estadoInicial = authService.consultarEstadoTotp("Bearer token-sesion");
        assertFalse(estadoInicial.habilitado());

        TotpConfiguracionResponse config = authService.configurarTotp("Bearer token-sesion");
        assertTrue(config.qrDataUri().startsWith("data:image/png;base64,"));
        assertFalse(usuario.isTotpHabilitado());
        assertNotNull(usuario.getTotpSecret());

        assertThrows(
                IllegalArgumentException.class,
                () -> authService.activarTotp("Bearer token-sesion", new TotpActivarRequest("000001"))
        );

        String codigoActivacion = totpService.generarCodigoActual(config.secretoManual());
        TotpEstadoResponse estadoActivo = authService.activarTotp(
                "Bearer token-sesion",
                new TotpActivarRequest(codigoActivacion)
        );
        assertTrue(estadoActivo.habilitado());
        assertTrue(usuario.isTotpHabilitado());

        Login2faChallengeResponse retoTotp = authService.solicitarLoginCon2FA(
                new Login2faSolicitudRequest("ana.lopez@correo.com", "Segura2026!", "WEB", false)
        );
        assertTrue(Boolean.TRUE.equals(retoTotp.totpHabilitado()));
        assertEquals("TOTP", retoTotp.metodoRecomendado());
        assertEquals(List.of("TOTP", "EMAIL"), retoTotp.metodosDisponibles());
        assertNull(retoTotp.codigoOtp());
        verify(twoFactorAuthService, never()).solicitarCodigo(any());

        String codigoLogin = totpService.generarCodigoActual(config.secretoManual());
        LoginResponse loginTotp = authService.verificarLoginCon2FA(
                new Login2faVerificacionRequest(
                        "ana.lopez@correo.com",
                        "Segura2026!",
                        codigoLogin,
                        "WEB",
                        false,
                        "TOTP"
                )
        );
        assertEquals("jwt-nuevo", loginTotp.accessToken());

        TwoFactorOtpResponse otpCorreo = TwoFactorOtpResponse.builder()
                .numeroCuenta("4229215075268914")
                .codigoOtp(null)
                .expiraEnSegundos(300)
                .correoEnviado(true)
                .correoDestinoEnmascarado("an***z@correo.com")
                .build();
        when(twoFactorAuthService.solicitarCodigo(any())).thenReturn(otpCorreo);

        Login2faChallengeResponse retoCorreo = authService.solicitarLoginCon2FA(
                new Login2faSolicitudRequest("ana.lopez@correo.com", "Segura2026!", "WEB", false, "EMAIL")
        );
        assertEquals("EMAIL", retoCorreo.metodoRecomendado());
        assertEquals(List.of("TOTP", "EMAIL"), retoCorreo.metodosDisponibles());
        assertTrue(Boolean.TRUE.equals(retoCorreo.correoEnviado()));

        assertThrows(
                IllegalArgumentException.class,
                () -> authService.desactivarTotp("Bearer token-sesion", new TotpDesactivarRequest("Incorrecta1!"))
        );
        TotpEstadoResponse estadoFinal = authService.desactivarTotp(
                "Bearer token-sesion",
                new TotpDesactivarRequest("Segura2026!")
        );
        assertFalse(estadoFinal.habilitado());
        assertFalse(usuario.isTotpHabilitado());
        assertNull(usuario.getTotpSecret());
    }
}
