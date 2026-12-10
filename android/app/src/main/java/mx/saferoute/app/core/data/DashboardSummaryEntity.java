package mx.saferoute.app.core.data;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

/** Conteos de hoy del último panel recibido (RF-055). */
@Entity(tableName = "dashboard_summary")
public class DashboardSummaryEntity {

  @PrimaryKey @NonNull public String familyGroupId = "";
  @NonNull public String date = "";
  @NonNull public String timeZone = "";
  public long total;
  public long arrivals;
  public long lateArrivals;
  public long departures;
  public long noArrivals;
  public long reEntries;
  public long deviceAlerts;
  public long fetchedAtMillis;
}
