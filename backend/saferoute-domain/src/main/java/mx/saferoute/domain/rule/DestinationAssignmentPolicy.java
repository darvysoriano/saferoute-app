package mx.saferoute.domain.rule;

import java.util.Map;
import java.util.Set;
import mx.saferoute.domain.common.Result;
import mx.saferoute.domain.error.Errors;
import mx.saferoute.domain.model.child.ChildId;

/**
 * Límite de destinos activos por menor (RF-026). Cruza agregados (varios Destination por menor),
 * así que no lo puede garantizar un solo destino.
 */
public final class DestinationAssignmentPolicy {

  public static final int MAX_ACTIVE_DESTINATIONS_PER_CHILD = 10;

  private DestinationAssignmentPolicy() {}

  /**
   * Comprueba que cada menor que se agrega a un destino activo no supere el límite.
   *
   * @param childrenToAdd menores que el destino gana con la operación
   * @param activeDestinationsByChild destinos activos actuales de cada menor, sin contar este
   */
  public static Result<Void> checkCapacity(
      Set<ChildId> childrenToAdd, Map<ChildId, Long> activeDestinationsByChild) {
    for (ChildId childId : childrenToAdd) {
      long current = activeDestinationsByChild.getOrDefault(childId, 0L);
      if (current >= MAX_ACTIVE_DESTINATIONS_PER_CHILD) {
        return Result.failure(Errors.Destination.ACTIVE_LIMIT_REACHED);
      }
    }
    return Result.ok();
  }
}
