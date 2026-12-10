package mx.saferoute.infrastructure.persistence.repository;

import jakarta.persistence.EntityManager;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import mx.saferoute.application.port.GeofenceSyncStore;
import mx.saferoute.domain.model.child.ChildId;
import mx.saferoute.domain.model.destination.DestinationId;

/**
 * Versiones de geocercas en child.geofence_config_version y destination_child.config_version (V7).
 * La versión del menor sube con un UPDATE atómico: dos cambios simultáneos obtienen versiones
 * distintas.
 */
public final class JpaGeofenceSyncStore implements GeofenceSyncStore {

  private final EntityManager entityManager;

  public JpaGeofenceSyncStore(EntityManager entityManager) {
    this.entityManager = entityManager;
  }

  @Override
  public int bumpChildVersion(ChildId childId) {
    Object version =
        entityManager
            .createNativeQuery(
                "UPDATE child SET geofence_config_version = geofence_config_version + 1"
                    + " WHERE child_id = :childId RETURNING geofence_config_version")
            .setParameter("childId", childId.value())
            .getSingleResult();
    return ((Number) version).intValue();
  }

  @Override
  public int currentChildVersion(ChildId childId) {
    List<?> rows =
        entityManager
            .createNativeQuery(
                "SELECT geofence_config_version FROM child WHERE child_id = :childId")
            .setParameter("childId", childId.value())
            .getResultList();
    return rows.isEmpty() ? 0 : ((Number) rows.getFirst()).intValue();
  }

  @Override
  public void recordRequiredVersion(
      DestinationId destinationId, ChildId childId, int childVersion) {
    entityManager
        .createNativeQuery(
            "UPDATE destination_child SET config_version = :version"
                + " WHERE destination_id = :destinationId AND child_id = :childId")
        .setParameter("version", childVersion)
        .setParameter("destinationId", destinationId.value())
        .setParameter("childId", childId.value())
        .executeUpdate();
  }

  @Override
  public Map<ChildId, Integer> requiredVersions(DestinationId destinationId) {
    List<?> rows =
        entityManager
            .createNativeQuery(
                "SELECT child_id, config_version FROM destination_child"
                    + " WHERE destination_id = :destinationId AND is_active")
            .setParameter("destinationId", destinationId.value())
            .getResultList();
    Map<ChildId, Integer> versions = new HashMap<>();
    for (Object row : rows) {
      Object[] columns = (Object[]) row;
      versions.put(new ChildId((UUID) columns[0]), ((Number) columns[1]).intValue());
    }
    return versions;
  }
}
