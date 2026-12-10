package mx.saferoute.app.core.data;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** DashboardDao en memoria; los métodos por defecto (transacciones) se heredan de la interfaz. */
public class FakeDashboardDao implements DashboardDao {

  public final Map<String, DashboardSummaryEntity> summaries = new LinkedHashMap<>();
  public final Map<String, ChildStatusEntity> children = new LinkedHashMap<>();
  public final Map<String, DestinationNameEntity> destinations = new LinkedHashMap<>();

  @Override
  public DashboardSummaryEntity findSummary(String familyGroupId) {
    return summaries.get(familyGroupId);
  }

  @Override
  public List<ChildStatusEntity> findChildren(String familyGroupId) {
    return children.values().stream()
        .filter(c -> c.familyGroupId.equals(familyGroupId))
        .sorted(Comparator.comparingInt(c -> c.position))
        .toList();
  }

  @Override
  public ChildStatusEntity findChild(String childId) {
    return children.get(childId);
  }

  @Override
  public List<DestinationNameEntity> findDestinations(String familyGroupId) {
    return destinations.values().stream()
        .filter(d -> d.familyGroupId.equals(familyGroupId))
        .sorted(Comparator.comparing(d -> d.name))
        .toList();
  }

  @Override
  public DestinationNameEntity findDestination(String destinationId) {
    return destinations.get(destinationId);
  }

  @Override
  public void upsertSummary(DashboardSummaryEntity summary) {
    summaries.put(summary.familyGroupId, summary);
  }

  @Override
  public void upsertChildren(List<ChildStatusEntity> list) {
    list.forEach(c -> children.put(c.childId, c));
  }

  @Override
  public void upsertDestinations(List<DestinationNameEntity> list) {
    list.forEach(d -> destinations.put(d.destinationId, d));
  }

  @Override
  public void deleteChildren(String familyGroupId) {
    children.values().removeIf(c -> c.familyGroupId.equals(familyGroupId));
  }

  @Override
  public void deleteDestinations(String familyGroupId) {
    destinations.values().removeIf(d -> d.familyGroupId.equals(familyGroupId));
  }
}
