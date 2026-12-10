package mx.saferoute.app.core.data;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/** Nombre y zona de un destino, para filtros, historial y avisos (QA-NTF-02). */
@Entity(tableName = "destination_name", indices = @Index("familyGroupId"))
public class DestinationNameEntity {

  @PrimaryKey @NonNull public String destinationId = "";
  @NonNull public String familyGroupId = "";
  @NonNull public String name = "";
  @NonNull public String timeZoneId = "";
}
