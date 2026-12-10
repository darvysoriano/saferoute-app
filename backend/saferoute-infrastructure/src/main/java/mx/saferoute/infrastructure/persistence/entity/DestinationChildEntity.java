package mx.saferoute.infrastructure.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

/**
 * Fila de la tabla destination_child. config_version no se mapea: la escribe GeofenceSyncStore con
 * SQL directo.
 */
@Entity
@Table(name = "destination_child")
public class DestinationChildEntity {

  @Id
  @Column(name = "destination_child_id", nullable = false, updatable = false)
  private UUID destinationChildId;

  @Column(name = "destination_id", nullable = false, updatable = false)
  private UUID destinationId;

  @Column(name = "child_id", nullable = false, updatable = false)
  private UUID childId;

  @Column(name = "is_active", nullable = false)
  private boolean isActive;

  public UUID getDestinationChildId() {
    return destinationChildId;
  }

  public void setDestinationChildId(UUID destinationChildId) {
    this.destinationChildId = destinationChildId;
  }

  public UUID getDestinationId() {
    return destinationId;
  }

  public void setDestinationId(UUID destinationId) {
    this.destinationId = destinationId;
  }

  public UUID getChildId() {
    return childId;
  }

  public void setChildId(UUID childId) {
    this.childId = childId;
  }

  public boolean isActive() {
    return isActive;
  }

  public void setIsActive(boolean isActive) {
    this.isActive = isActive;
  }
}
