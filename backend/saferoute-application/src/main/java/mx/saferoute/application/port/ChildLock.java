package mx.saferoute.application.port;

import mx.saferoute.domain.model.child.ChildId;

/**
 * Bloqueo por menor hasta el final de la transacción (pg_advisory_xact_lock, SDD §4.7): una llegada
 * y un plazo de no llegada del mismo menor nunca se procesan en paralelo.
 */
public interface ChildLock {

  void lock(ChildId childId);
}
