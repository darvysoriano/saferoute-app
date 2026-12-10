package mx.saferoute.app.feature.children.data;

import java.time.Instant;
import org.jspecify.annotations.Nullable;

/**
 * Código de vinculación de un solo uso, vigente 15 minutos (RF-015). {@code qrPng} son los bytes
 * del PNG del QR, o nulo si el servidor no lo envió.
 */
public record PairingCode(String code, Instant expiresAt, byte @Nullable [] qrPng) {}
