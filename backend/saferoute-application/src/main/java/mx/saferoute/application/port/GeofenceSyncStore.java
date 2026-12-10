package mx.saferoute.application.port;

import java.util.Map;
import mx.saferoute.domain.model.child.ChildId;
import mx.saferoute.domain.model.destination.DestinationId;

/**
 * Versiones de la configuración de geocercas (RF-027). El dispositivo confirma la versión del
 * menor; cada asignación destino–menor recuerda la versión en la que entró en vigor su último
 * cambio, y está sincronizada cuando el dispositivo confirmó esa versión o una posterior.
 */
public interface GeofenceSyncStore {

  /** Sube la versión del menor y la devuelve; se llama una vez por menor afectado por un cambio. */
  int bumpChildVersion(ChildId childId);

  int currentChildVersion(ChildId childId);

  /** La asignación debe existir: se llama después de guardar el destino. */
  void recordRequiredVersion(DestinationId destinationId, ChildId childId, int childVersion);

  /** Versión requerida de cada menor asignado al destino. */
  Map<ChildId, Integer> requiredVersions(DestinationId destinationId);
}
