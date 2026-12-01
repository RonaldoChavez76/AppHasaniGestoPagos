package com.proyecto.servicios.service.Impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.proyecto.servicios.client.GestoPagoTransactionClient;
import com.proyecto.servicios.entity.gestopago.GestoPagoTransaccion;
import com.proyecto.servicios.entity.onboarding.Cliente;
import com.proyecto.servicios.entity.onboarding.Cuenta;
import com.proyecto.servicios.model.gestopago.EstadoTransaccion;
import com.proyecto.servicios.model.gestopago.GestoPagoSendTxXmlMensaje;
import com.proyecto.servicios.model.gestopago.GestoPagoSendTxXmlResponse;
import com.proyecto.servicios.model.gestopago.GestoPagoTransaccionResponse;
import com.proyecto.servicios.model.gestopago.RecargaTelefonicaRequest;
import com.proyecto.servicios.repositorys.gestopago.GestoPagoCatalogProductRepository;
import com.proyecto.servicios.repositorys.gestopago.GestoPagoTransaccionRepository;
import com.proyecto.servicios.repositorys.onboarding.CuentaRepository;
import com.proyecto.servicios.service.GestoPagoCryptoService;
import com.proyecto.servicios.service.GestoPagoTokenService;
import com.proyecto.servicios.service.seguridad.EmailService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class GestoPagoTicketEmailTest {

    @Mock
    private GestoPagoTransactionClient transactionClient;

    @Mock
    private GestoPagoTokenService tokenService;

    @Mock
    private GestoPagoCryptoService cryptoService;

    @Mock
    private GestoPagoCatalogProductRepository catalogProductRepository;

    @Mock
    private GestoPagoTransaccionRepository transaccionRepository;

    @Mock
    private CuentaRepository cuentaRepository;

    @Mock
    private EmailService emailService;

    private Cuenta cuentaActiva;

    @BeforeEach
    void setUp() {
        Cliente cliente = new Cliente();
        cliente.setPrimerNombre("Ana");
        cliente.setSegundoNombre("María");
        cliente.setApellidoPaterno("López");
        cliente.setCorreo("ana.lopez@correo.com");
        cliente.setActivo(true);

        cuentaActiva = new Cuenta();
        cuentaActiva.setNumeroCuenta("4229215075268914");
        cuentaActiva.setEstatus("ACTIVA");
        cuentaActiva.setSaldo(new BigDecimal("1000.00"));
        cuentaActiva.setCliente(cliente);

        lenient().when(cuentaRepository.findByNumeroCuentaForUpdate("4229215075268914"))
                .thenReturn(Optional.of(cuentaActiva));
        lenient().when(transaccionRepository.save(any(GestoPagoTransaccion.class)))
                .thenAnswer(inv -> {
                    GestoPagoTransaccion entidad = inv.getArgument(0);
                    entidad.setId(1L);
                    entidad.setCreatedAt(LocalDateTime.now());
                    return entidad;
                });
    }

    @Test
    void transaccionExitosaDebeEnviarTicketAlCorreoYMarcarBandera() {
        GestoPagoTransactionServiceImpl service = new GestoPagoTransactionServiceImpl(
                transactionClient,
                tokenService,
                cryptoService,
                catalogProductRepository,
                transaccionRepository,
                null,
                cuentaRepository,
                null,
                emailService,
                new ObjectMapper(),
                83,
                "GPS83-TPV-17",
                "test-api-key",
                "083",
                true,
                false
        );

        when(emailService.enviarTicketPago(any()))
                .thenReturn(new EmailService.ResultadoEnvioCorreo(true, "an***z@correo.com", "Enviado"));

        RecargaTelefonicaRequest request = new RecargaTelefonicaRequest();
        request.setIdProducto(582);
        request.setIdServicio(133);
        request.setTelefono("5512345678");
        request.setMonto(new BigDecimal("50.00"));
        request.setNumeroCuenta("4229215075268914");
        request.setSimular(true);

        GestoPagoTransaccionResponse response = service.procesarRecarga(request);

        assertEquals(EstadoTransaccion.EXITOSA, response.getEstado());
        assertEquals(Boolean.TRUE, response.getTicketEnviadoPorCorreo());

        ArgumentCaptor<EmailService.DatosTicketPago> captor = ArgumentCaptor.forClass(EmailService.DatosTicketPago.class);
        verify(emailService, times(1)).enviarTicketPago(captor.capture());
        assertEquals("ana.lopez@correo.com", captor.getValue().correoDestino());
        assertEquals("Ana María López", captor.getValue().nombreCliente());
        assertEquals(new BigDecimal("950.00"), captor.getValue().nuevoSaldoCuenta());
    }

    @Test
    void transaccionRechazadaNoDebeEnviarTicketAlCorreo() {
        GestoPagoTransactionServiceImpl service = new GestoPagoTransactionServiceImpl(
                transactionClient,
                tokenService,
                cryptoService,
                catalogProductRepository,
                transaccionRepository,
                null,
                cuentaRepository,
                null,
                emailService,
                new ObjectMapper(),
                83,
                "GPS83-TPV-17",
                "test-api-key",
                "083",
                false,
                false
        );

        var token = new com.proyecto.servicios.entity.gestopago.GestoPagoToken();
        token.setToken("jwt-token-mock");
        when(tokenService.obtenerTokenActivo(83, "GPS83-TPV-17")).thenReturn(Optional.of(token));
        when(cryptoService.encrypt(anyString())).thenReturn("signed-data");

        GestoPagoSendTxXmlResponse xmlRechazado = new GestoPagoSendTxXmlResponse();
        GestoPagoSendTxXmlMensaje mensajeXml = new GestoPagoSendTxXmlMensaje();
        mensajeXml.setCodigo("44");
        mensajeXml.setTexto("Servicio no asignado");
        xmlRechazado.setMensaje(mensajeXml);
        when(transactionClient.sendTxForm(anyString(), anyString(), any())).thenReturn(xmlRechazado);

        RecargaTelefonicaRequest request = new RecargaTelefonicaRequest();
        request.setIdProducto(582);
        request.setIdServicio(133);
        request.setTelefono("5512345678");
        request.setMonto(new BigDecimal("50.00"));
        request.setNumeroCuenta("4229215075268914");

        GestoPagoTransaccionResponse response = service.procesarRecarga(request);

        assertEquals(EstadoTransaccion.RECHAZADA, response.getEstado());
        assertEquals(Boolean.FALSE, response.getTicketEnviadoPorCorreo());
        verify(emailService, never()).enviarTicketPago(any());
    }

    @Test
    void falloAlEnviarTicketNoDebeFallarLaTransaccionExitosa() {
        GestoPagoTransactionServiceImpl service = new GestoPagoTransactionServiceImpl(
                transactionClient,
                tokenService,
                cryptoService,
                catalogProductRepository,
                transaccionRepository,
                null,
                cuentaRepository,
                null,
                emailService,
                new ObjectMapper(),
                83,
                "GPS83-TPV-17",
                "test-api-key",
                "083",
                true,
                false
        );

        when(emailService.enviarTicketPago(any())).thenThrow(new RuntimeException("Error SMTP temporal"));

        RecargaTelefonicaRequest request = new RecargaTelefonicaRequest();
        request.setIdProducto(582);
        request.setIdServicio(133);
        request.setTelefono("5512345678");
        request.setMonto(new BigDecimal("50.00"));
        request.setNumeroCuenta("4229215075268914");
        request.setSimular(true);

        GestoPagoTransaccionResponse response = service.procesarRecarga(request);

        assertEquals(EstadoTransaccion.EXITOSA, response.getEstado());
        assertEquals(Boolean.FALSE, response.getTicketEnviadoPorCorreo());
    }
}
