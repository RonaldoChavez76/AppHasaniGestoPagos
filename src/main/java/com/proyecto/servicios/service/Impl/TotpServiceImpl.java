package com.proyecto.servicios.service.Impl;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.proyecto.servicios.service.seguridad.TotpService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import javax.crypto.Cipher;
import javax.crypto.Mac;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.Base64;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class TotpServiceImpl implements TotpService {

    private static final String ALFABETO_BASE32 = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567";
    private static final int BYTES_SECRETO = 20;
    private static final long PERIODO_SEGUNDOS = 30L;
    private static final int DIGITOS_TOTP = 6;
    private static final int VENTANA_PASOS = 1;
    private static final int GCM_IV_LEN = 12;
    private static final int GCM_TAG_BITS = 128;
    private static final String PREFIJO_GCM = "GCM:";
    private static final String REDIS_TOTP_USED_PREFIX = "2fa:totp:used:";
    private static final Duration TTL_REPLAY = Duration.ofSeconds(60);

    private final StringRedisTemplate redisTemplate;
    private final SecretKeySpec claveCifrado;
    private final SecureRandom secureRandom = new SecureRandom();
    private final Map<String, Instant> codigosUsadosLocal = new ConcurrentHashMap<>();

    @Autowired
    public TotpServiceImpl(
            @Autowired(required = false) StringRedisTemplate redisTemplate,
            @Value("${app.totp.encryption-key:${app.jwt.secret:gestopago-totp-local-key}}") String llaveBase
    ) {
        this.redisTemplate = redisTemplate;
        this.claveCifrado = derivarClaveAes(llaveBase);
    }

    public TotpServiceImpl(StringRedisTemplate redisTemplate) {
        this(redisTemplate, "gestopago-totp-local-key");
    }

    @Override
    public String generarSecretoBase32() {
        byte[] buffer = new byte[BYTES_SECRETO];
        secureRandom.nextBytes(buffer);
        return codificarBase32(buffer);
    }

    @Override
    public String cifrarSecreto(String secretoPlano) {
        if (secretoPlano == null || secretoPlano.isBlank()) {
            throw new IllegalArgumentException("El secreto TOTP no puede estar vacío.");
        }
        try {
            byte[] iv = new byte[GCM_IV_LEN];
            secureRandom.nextBytes(iv);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, claveCifrado, new GCMParameterSpec(GCM_TAG_BITS, iv));
            byte[] cifrado = cipher.doFinal(secretoPlano.trim().getBytes(StandardCharsets.UTF_8));
            return PREFIJO_GCM
                    + Base64.getEncoder().encodeToString(iv)
                    + ":"
                    + Base64.getEncoder().encodeToString(cifrado);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("No se pudo cifrar el secreto TOTP.", e);
        }
    }

    @Override
    public String descifrarSecreto(String secretoCifrado) {
        if (secretoCifrado == null || secretoCifrado.isBlank()) {
            throw new IllegalArgumentException("No hay secreto TOTP configurado para este usuario.");
        }
        String limpio = secretoCifrado.trim();
        if (!limpio.startsWith(PREFIJO_GCM)) {
            return limpio;
        }
        String[] partes = limpio.substring(PREFIJO_GCM.length()).split(":", 2);
        if (partes.length != 2) {
            throw new IllegalStateException("Formato inválido en el secreto TOTP almacenado.");
        }
        try {
            byte[] iv = Base64.getDecoder().decode(partes[0]);
            byte[] cifrado = Base64.getDecoder().decode(partes[1]);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, claveCifrado, new GCMParameterSpec(GCM_TAG_BITS, iv));
            byte[] plano = cipher.doFinal(cifrado);
            return new String(plano, StandardCharsets.UTF_8);
        } catch (GeneralSecurityException | IllegalArgumentException e) {
            throw new IllegalStateException("No se pudo descifrar el secreto TOTP.", e);
        }
    }

    @Override
    public String construirOtpAuthUri(String correo, String secretoPlano) {
        String cuenta = (correo == null || correo.isBlank()) ? "cliente" : correo.trim();
        String emisorCodificado = codificarUrl(EMISOR_DEFECTO);
        String etiquetaCodificada = codificarUrl(EMISOR_DEFECTO + ":" + cuenta);
        return "otpauth://totp/"
                + etiquetaCodificada
                + "?secret=" + secretoPlano.trim().toUpperCase(Locale.ROOT)
                + "&issuer=" + emisorCodificado
                + "&algorithm=SHA1&digits=" + DIGITOS_TOTP
                + "&period=" + PERIODO_SEGUNDOS;
    }

    @Override
    public String generarQrDataUri(String otpauthUri) {
        if (otpauthUri == null || otpauthUri.isBlank()) {
            throw new IllegalArgumentException("La URI TOTP es obligatoria para generar el código QR.");
        }
        try {
            QRCodeWriter writer = new QRCodeWriter();
            BitMatrix matrix = writer.encode(
                    otpauthUri,
                    BarcodeFormat.QR_CODE,
                    260,
                    260,
                    Map.of(EncodeHintType.MARGIN, 1)
            );
            int width = matrix.getWidth();
            int height = matrix.getHeight();
            BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    image.setRGB(x, y, matrix.get(x, y) ? 0x0F172A : 0xFFFFFF);
                }
            }
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            ImageIO.write(image, "png", baos);
            return "data:image/png;base64," + Base64.getEncoder().encodeToString(baos.toByteArray());
        } catch (WriterException | IOException e) {
            throw new IllegalStateException("No se pudo generar la imagen QR para Google Authenticator.", e);
        }
    }

    @Override
    public String generarCodigoActual(String secretoPlano) {
        long pasoActual = Instant.now().getEpochSecond() / PERIODO_SEGUNDOS;
        return generarCodigoEnPaso(secretoPlano, pasoActual);
    }

    @Override
    public String generarCodigoEnPaso(String secretoPlano, long pasoTiempo) {
        byte[] llave = decodificarBase32(secretoPlano);
        byte[] contador = ByteBuffer.allocate(8).putLong(pasoTiempo).array();
        try {
            Mac mac = Mac.getInstance("HmacSHA1");
            mac.init(new SecretKeySpec(llave, "HmacSHA1"));
            byte[] hmac = mac.doFinal(contador);
            int offset = hmac[hmac.length - 1] & 0x0F;
            int binario = ((hmac[offset] & 0x7F) << 24)
                    | ((hmac[offset + 1] & 0xFF) << 16)
                    | ((hmac[offset + 2] & 0xFF) << 8)
                    | (hmac[offset + 3] & 0xFF);
            int otp = binario % 1_000_000;
            return String.format(Locale.ROOT, "%06d", otp);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Error al calcular el código TOTP.", e);
        }
    }

    @Override
    public boolean verificarCodigo(String secretoPlano, String codigo) {
        if (secretoPlano == null || secretoPlano.isBlank() || codigo == null) {
            return false;
        }
        String codigoLimpio = codigo.trim();
        if (!codigoLimpio.matches("^[0-9]{6}$")) {
            return false;
        }
        byte[] entradaBytes = codigoLimpio.getBytes(StandardCharsets.UTF_8);
        long pasoActual = Instant.now().getEpochSecond() / PERIODO_SEGUNDOS;
        boolean coincide = false;
        for (long delta = -VENTANA_PASOS; delta <= VENTANA_PASOS; delta++) {
            String esperado = generarCodigoEnPaso(secretoPlano, pasoActual + delta);
            if (MessageDigest.isEqual(entradaBytes, esperado.getBytes(StandardCharsets.UTF_8))) {
                coincide = true;
            }
        }
        return coincide;
    }

    @Override
    public void validarYConsumirCodigoLogin(Long usuarioId, String secretoCifrado, String codigo) {
        if (codigo == null || !codigo.trim().matches("^[0-9]{6}$")) {
            throw new IllegalArgumentException("El código de Google Authenticator debe contener 6 dígitos numéricos.");
        }
        String codigoLimpio = codigo.trim();
        String secretoPlano = descifrarSecreto(secretoCifrado);
        if (!verificarCodigo(secretoPlano, codigoLimpio)) {
            throw new IllegalArgumentException("El código de Google Authenticator es inválido o expiró.");
        }
        registrarUsoUnico(usuarioId, codigoLimpio);
    }

    private void registrarUsoUnico(Long usuarioId, String codigo) {
        String clave = REDIS_TOTP_USED_PREFIX + (usuarioId != null ? usuarioId : "anon") + ":" + codigo;
        if (redisTemplate != null) {
            try {
                Boolean guardado = redisTemplate.opsForValue().setIfAbsent(clave, "USED", TTL_REPLAY);
                if (Boolean.FALSE.equals(guardado)) {
                    throw new IllegalArgumentException(
                            "Este código de Google Authenticator ya fue utilizado. Espera al siguiente código."
                    );
                }
                return;
            } catch (IllegalArgumentException e) {
                throw e;
            } catch (Exception ignored) {
            }
        }

        Instant ahora = Instant.now();
        codigosUsadosLocal.entrySet().removeIf(entry -> entry.getValue().isBefore(ahora));
        Instant expira = ahora.plus(TTL_REPLAY);
        Instant previo = codigosUsadosLocal.putIfAbsent(clave, expira);
        if (previo != null && previo.isAfter(ahora)) {
            throw new IllegalArgumentException(
                    "Este código de Google Authenticator ya fue utilizado. Espera al siguiente código."
            );
        }
        if (previo != null) {
            codigosUsadosLocal.put(clave, expira);
        }
    }

    private SecretKeySpec derivarClaveAes(String llaveBase) {
        String semilla = (llaveBase == null || llaveBase.isBlank()) ? "gestopago-totp-local-key" : llaveBase.trim();
        try {
            MessageDigest sha256 = MessageDigest.getInstance("SHA-256");
            byte[] digest = sha256.digest(semilla.getBytes(StandardCharsets.UTF_8));
            return new SecretKeySpec(digest, "AES");
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("No se pudo derivar la clave de cifrado TOTP.", e);
        }
    }

    private String codificarUrl(String texto) {
        return URLEncoder.encode(texto, StandardCharsets.UTF_8).replace("+", "%20");
    }

    private String codificarBase32(byte[] datos) {
        StringBuilder resultado = new StringBuilder((datos.length * 8 + 4) / 5);
        int buffer = datos[0] & 0xFF;
        int indice = 1;
        int bitsRestantes = 8;
        while (bitsRestantes > 0 || indice < datos.length) {
            if (bitsRestantes < 5) {
                if (indice < datos.length) {
                    buffer <<= 8;
                    buffer |= (datos[indice++] & 0xFF);
                    bitsRestantes += 8;
                } else {
                    int pad = 5 - bitsRestantes;
                    buffer <<= pad;
                    bitsRestantes += pad;
                }
            }
            int valor = (buffer >> (bitsRestantes - 5)) & 0x1F;
            bitsRestantes -= 5;
            resultado.append(ALFABETO_BASE32.charAt(valor));
        }
        return resultado.toString();
    }

    private byte[] decodificarBase32(String textoBase32) {
        String limpio = textoBase32
                .trim()
                .replace("=", "")
                .replace(" ", "")
                .toUpperCase(Locale.ROOT);
        if (limpio.isEmpty()) {
            throw new IllegalArgumentException("El secreto Base32 no puede estar vacío.");
        }
        byte[] bytes = new byte[limpio.length() * 5 / 8];
        int buffer = 0;
        int bitsRestantes = 0;
        int outIndex = 0;
        for (int i = 0; i < limpio.length(); i++) {
            int val = ALFABETO_BASE32.indexOf(limpio.charAt(i));
            if (val < 0) {
                throw new IllegalArgumentException("Carácter Base32 inválido en el secreto TOTP.");
            }
            buffer = (buffer << 5) | val;
            bitsRestantes += 5;
            if (bitsRestantes >= 8) {
                bytes[outIndex++] = (byte) ((buffer >> (bitsRestantes - 8)) & 0xFF);
                bitsRestantes -= 8;
            }
        }
        return Arrays.copyOf(bytes, outIndex);
    }
}
