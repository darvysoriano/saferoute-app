package mx.saferoute.application.port;

import java.time.Instant;
import mx.saferoute.domain.model.child.ChildId;

/**
 * Programa el borrado físico de los datos de un titular (tarea data-erasure, SDD §4.7, RF-063).
 * Debe unirse a la transacción en curso: si se revierte, la tarea no queda programada.
 */
public interface DataErasureScheduler {

  void scheduleChildErasure(ChildId childId, Instant now);
}
