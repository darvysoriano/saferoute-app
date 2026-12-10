package mx.saferoute.application.dto;

import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * Alta o reemplazo de un destino (RF-020 a RF-024).
 *
 * @param icon school, home, sports, music, family u other
 * @param radiusMeters nulo toma 150 m
 * @param timeZoneId zona IANA (p. ej. America/Mexico_City); no se aceptan desfases fijos
 */
public record DestinationCommand(
    String name,
    String icon,
    @Nullable String address,
    double latitude,
    double longitude,
    @Nullable Integer radiusMeters,
    String timeZoneId,
    List<UUID> childIds,
    List<ScheduleCommand> schedules) {}
