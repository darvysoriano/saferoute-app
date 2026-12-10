package mx.saferoute.application.port;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import mx.saferoute.domain.common.LocationFix;
import mx.saferoute.domain.model.child.ChildId;

/** Eventos del dispositivo y su estado de procesamiento (tabla particionada device_event). */
public interface DeviceEventStore {

  /** Inserta el evento como pendiente; devuelve falso si ya existía (reintento, RF-037). */
  boolean insertIfAbsent(DeviceEventRecord event);

  void markProcessed(UUID eventId, Instant occurredAt, DeviceEventOutcome outcome);

  /** Última ubicación reportada por cualquier dispositivo del menor, por hora efectiva. */
  Optional<LocationFix> latestLocation(ChildId childId);
}
