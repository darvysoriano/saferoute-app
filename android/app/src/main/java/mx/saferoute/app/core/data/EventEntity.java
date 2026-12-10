package mx.saferoute.app.core.data;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;
import org.jspecify.annotations.Nullable;

/**
 * Evento del historial guardado para consultarlo sin red (RF-052). Solo identificadores, tipo y
 * hora, como la respuesta del API; se borra al salir de la retención de 30 días.
 */
@Entity(
    tableName = "cached_event",
    indices = {
      @Index({"familyGroupId", "occurredAtMillis"}),
      @Index({"childId", "occurredAtMillis"})
    })
public class EventEntity {

  @PrimaryKey @NonNull public String safetyEventId = "";
  @NonNull public String familyGroupId = "";
  @NonNull public String childId = "";
  @NonNull public String type = "";
  public @Nullable String destinationId;
  public long occurredAtMillis;
  public @Nullable String detectedBy;
  public boolean isLocationUnverified;
  public boolean hasLocation;
  public @Nullable String actorGuardianId;
}
