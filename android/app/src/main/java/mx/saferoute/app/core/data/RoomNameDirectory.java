package mx.saferoute.app.core.data;

import java.time.DateTimeException;
import java.time.ZoneId;
import mx.saferoute.app.core.notifications.NameDirectory;
import org.jspecify.annotations.Nullable;

/**
 * Directorio de nombres sobre la caché de Room. Se consulta fuera del hilo principal (servicio de
 * mensajería e historial).
 */
public final class RoomNameDirectory implements NameDirectory {

  private final DashboardDao dao;

  public RoomNameDirectory(DashboardDao dao) {
    this.dao = dao;
  }

  @Override
  public @Nullable String childName(String childId) {
    ChildStatusEntity child = dao.findChild(childId);
    return child == null ? null : child.displayName;
  }

  @Override
  public @Nullable String destinationName(String destinationId) {
    DestinationNameEntity destination = dao.findDestination(destinationId);
    return destination == null ? null : destination.name;
  }

  @Override
  public @Nullable ZoneId destinationZone(String destinationId) {
    DestinationNameEntity destination = dao.findDestination(destinationId);
    if (destination == null) {
      return null;
    }
    try {
      return ZoneId.of(destination.timeZoneId);
    } catch (DateTimeException e) {
      return null;
    }
  }
}
