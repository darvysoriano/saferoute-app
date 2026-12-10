package mx.saferoute.app.core.data;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import java.util.List;

/** Cola de eventos del dispositivo: se envía en orden de ocurrencia en lotes de hasta 100. */
@Dao
public interface DeviceEventDao {

  @Insert(onConflict = OnConflictStrategy.IGNORE)
  void insert(DeviceEventEntity event);

  @Query("SELECT * FROM device_event_outbox ORDER BY occurredAtMillis LIMIT :limit")
  List<DeviceEventEntity> oldest(int limit);

  @Query("DELETE FROM device_event_outbox WHERE eventId IN (:eventIds)")
  void delete(List<String> eventIds);

  @Query("SELECT COUNT(*) FROM device_event_outbox")
  int count();

  @Query("DELETE FROM device_event_outbox")
  void clear();
}
