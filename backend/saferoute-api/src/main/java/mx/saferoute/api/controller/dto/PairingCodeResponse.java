package mx.saferoute.api.controller.dto;

import java.time.Instant;

/**
 * Código de vinculación emitido (RF-015). {@code qrContent} es el enlace que codifica el QR y
 * {@code qrImage} el PNG como data URI, listo para mostrarse. El código solo se devuelve aquí.
 */
public record PairingCodeResponse(
    String pairingCode, Instant expiresAt, String qrContent, String qrImage) {}
