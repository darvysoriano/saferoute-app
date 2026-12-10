package mx.saferoute.application.port;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import mx.saferoute.domain.model.child.ChildId;
import mx.saferoute.domain.model.destination.Destination;
import mx.saferoute.domain.model.destination.DestinationId;
import mx.saferoute.domain.model.family.FamilyGroupId;
import org.jspecify.annotations.Nullable;

/** Persistencia del agregado Destination, con sus menores y horarios. */
public interface DestinationRepository {

  /** Destino no eliminado; uno con baja lógica ya no se encuentra. */
  Optional<Destination> findById(DestinationId destinationId);

  /** Destinos no eliminados del grupo, en orden de alta. */
  List<Destination> findByFamilyGroup(FamilyGroupId familyGroupId);

  /** Todos los destinos vigilables, para materializar sesiones (SDD §4.6). */
  List<Destination> findAllWatchable();

  /** Destinos vigilables (no eliminados ni pausados) asignados al menor: sus geocercas. */
  List<Destination> findWatchableByChild(ChildId childId);

  /**
   * Destinos activos (no eliminados ni pausados) de cada menor, para el límite de RF-026.
   *
   * @param excluding destino que no se cuenta, el que se está editando o reanudando
   */
  Map<ChildId, Long> countActiveByChild(Set<ChildId> childIds, @Nullable DestinationId excluding);

  void save(Destination destination);
}
