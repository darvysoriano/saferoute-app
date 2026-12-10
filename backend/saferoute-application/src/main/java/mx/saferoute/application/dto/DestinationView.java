package mx.saferoute.application.dto;

import java.time.Instant;
import java.util.List;
import mx.saferoute.domain.model.child.ChildId;
import mx.saferoute.domain.model.destination.DestinationId;
import mx.saferoute.domain.model.family.FamilyGroupId;
import org.jspecify.annotations.Nullable;

/**
 * Destino con su estado de sincronización por menor (RF-027).
 *
 * @param icon y {@code status} en minúsculas, como en el contrato
 */
public record DestinationView(
    DestinationId destinationId,
    FamilyGroupId familyGroupId,
    String name,
    String icon,
    @Nullable String address,
    double latitude,
    double longitude,
    int radiusMeters,
    String timeZoneId,
    String status,
    int configVersion,
    List<ChildId> childIds,
    List<ScheduleView> schedules,
    List<ChildSyncStatus> syncStatus,
    Instant createdAt) {

  public DestinationView {
    childIds = List.copyOf(childIds);
    schedules = List.copyOf(schedules);
    syncStatus = List.copyOf(syncStatus);
  }

  /**
   * {@code isSynced}: el dispositivo activo del menor confirmó la versión que incluye el cambio.
   */
  public record ChildSyncStatus(ChildId childId, boolean isSynced) {}
}
