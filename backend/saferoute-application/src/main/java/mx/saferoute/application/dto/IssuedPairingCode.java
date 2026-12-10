package mx.saferoute.application.dto;

import java.time.Instant;

/**
 * Código de vinculación recién emitido (RF-015). El código en claro solo se devuelve aquí; la base
 * guarda su hash.
 *
 * @param qrContent enlace que codifica el QR; la app del menor lo lee y extrae el código
 * @param qrImage PNG del QR como data URI
 */
public record IssuedPairingCode(
    String pairingCode, Instant expiresAt, String qrContent, String qrImage) {}
