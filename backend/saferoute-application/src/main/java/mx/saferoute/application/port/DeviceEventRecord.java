package mx.saferoute.application.port;

import java.time.Instant;
import java.util.UUID;
import mx.saferoute.domain.common.LocationFix;
import mx.saferoute.domain.model.destination.DestinationId;
import mx.saferoute.domain.model.device.DeviceId;
import org.jspecify.annotations.Nullable;

/**
 * Evento reportado por el dispositivo (tabla device_event).
 *
 * @param occurredAt hora tal como la reportó el dispositivo; con el identificador deduplica los
 *     reintentos (RF-037)
 * @param effectiveOccurredAt hora corregida por desfase de reloj (SDD §8.2, regla 2)
 */
public record DeviceEventRecord(
    UUID eventId,
    DeviceId deviceId,
    String type,
    @Nullable DestinationId destinationId,
    Instant occurredAt,
    Instant effectiveOccurredAt,
    Instant receivedAt,
    @Nullable LocationFix location) {}
