package mx.saferoute.app.core.data;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;
import org.jspecify.annotations.Nullable;

/**
 * Tarjeta de un menor del último panel recibido (RF-043, RF-055). También sirve de directorio de
 * nombres para el historial y los avisos (QA-NTF-02).
 */
@Entity(tableName = "child_status", indices = @Index("familyGroupId"))
public class ChildStatusEntity {

  @PrimaryKey @NonNull public String childId = "";
  @NonNull public String familyGroupId = "";
  public int position;
  @NonNull public String displayName = "";
  @NonNull public String status = "";
  public @Nullable String currentDestinationId;
  public @Nullable String nextDestinationId;
  public @Nullable Long nextWindowStartsAtMillis;
  public boolean hasDevice;
  public @Nullable String locationPermission;
  public boolean isPreciseLocation;
  public boolean isBatteryOptimizationExempt;
  public @Nullable String pairingStatus;
  public @Nullable Integer batteryLevel;
  public @Nullable Long lastSeenAtMillis;
}
