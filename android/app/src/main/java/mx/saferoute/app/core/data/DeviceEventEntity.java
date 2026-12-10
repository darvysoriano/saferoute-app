package mx.saferoute.app.core.data;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;
import org.jspecify.annotations.Nullable;

/**
 * Evento del teléfono del menor pendiente de enviar (cola offline, RF-036). El {@code eventId} se
 * genera en el teléfono y hace idempotente el reenvío: el servidor responde los repetidos como
 * {@code duplicates}.
 */
@Entity(tableName = "device_event_outbox", indices = {@Index("occurredAtMillis")})
public class DeviceEventEntity {

  @PrimaryKey @NonNull public String eventId = "";
  @NonNull public String type = "";
  public @Nullable String destinationId;
  public long occurredAtMillis;
  public @Nullable Double latitude;
  public @Nullable Double longitude;
  public @Nullable Double accuracyMeters;
  public boolean isMock;
  public @Nullable Integer batteryLevel;
}
