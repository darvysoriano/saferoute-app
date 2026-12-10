package mx.saferoute.app.core.data;

import androidx.room.Dao;
import androidx.room.Query;
import androidx.room.Transaction;
import androidx.room.Upsert;
import java.util.List;
import org.jspecify.annotations.Nullable;

/** Caché del panel y de los nombres de menores y destinos del grupo. */
@Dao
public interface DashboardDao {

  @Query("SELECT * FROM dashboard_summary WHERE familyGroupId = :familyGroupId")
  @Nullable DashboardSummaryEntity findSummary(String familyGroupId);

  @Query("SELECT * FROM child_status WHERE familyGroupId = :familyGroupId ORDER BY position")
  List<ChildStatusEntity> findChildren(String familyGroupId);

  @Query("SELECT * FROM child_status WHERE childId = :childId")
  @Nullable ChildStatusEntity findChild(String childId);

  @Query("SELECT * FROM destination_name WHERE familyGroupId = :familyGroupId ORDER BY name")
  List<DestinationNameEntity> findDestinations(String familyGroupId);

  @Query("SELECT * FROM destination_name WHERE destinationId = :destinationId")
  @Nullable DestinationNameEntity findDestination(String destinationId);

  @Upsert
  void upsertSummary(DashboardSummaryEntity summary);

  @Upsert
  void upsertChildren(List<ChildStatusEntity> children);

  @Upsert
  void upsertDestinations(List<DestinationNameEntity> destinations);

  @Query("DELETE FROM child_status WHERE familyGroupId = :familyGroupId")
  void deleteChildren(String familyGroupId);

  @Query("DELETE FROM destination_name WHERE familyGroupId = :familyGroupId")
  void deleteDestinations(String familyGroupId);

  /** Sustituye el panel del grupo: un menor dado de baja desaparece de la caché. */
  @Transaction
  default void replaceDashboard(
      DashboardSummaryEntity summary, List<ChildStatusEntity> children) {
    deleteChildren(summary.familyGroupId);
    upsertChildren(children);
    upsertSummary(summary);
  }

  @Transaction
  default void replaceDestinations(
      String familyGroupId, List<DestinationNameEntity> destinations) {
    deleteDestinations(familyGroupId);
    upsertDestinations(destinations);
  }
}
