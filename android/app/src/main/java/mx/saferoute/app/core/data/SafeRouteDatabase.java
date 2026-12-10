package mx.saferoute.app.core.data;

import androidx.room.Database;
import androidx.room.RoomDatabase;

/**
 * Base de datos local (SDD §5.4): caché del panel, del historial y de los nombres (modo tutor) y
 * cola de eventos del dispositivo (modo menor). La caché se puede volver a descargar y por eso un
 * cambio de versión reconstruye la base; v2 agrega la cola. Al publicar la app, todo cambio de
 * esquema posterior debe llevar una migración para no perder eventos pendientes.
 */
@Database(
    entities = {
      EventEntity.class,
      ChildStatusEntity.class,
      DashboardSummaryEntity.class,
      DestinationNameEntity.class,
      DeviceEventEntity.class
    },
    version = 2,
    exportSchema = false)
public abstract class SafeRouteDatabase extends RoomDatabase {

  public static final String NAME = "saferoute.db";

  public abstract EventDao eventDao();

  public abstract DashboardDao dashboardDao();

  public abstract DeviceEventDao deviceEventDao();
}
