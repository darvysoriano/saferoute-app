package mx.saferoute.app.feature.dashboard.data;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/** Panel del grupo; {@code fetchedAt} indica la antigüedad de la copia en caché. */
public record Dashboard(
    LocalDate date,
    String timeZone,
    EventCounts today,
    List<ChildStatus> children,
    Instant fetchedAt) {}
