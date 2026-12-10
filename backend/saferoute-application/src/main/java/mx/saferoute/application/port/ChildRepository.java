package mx.saferoute.application.port;

import java.util.List;
import java.util.Optional;
import mx.saferoute.domain.model.child.Child;
import mx.saferoute.domain.model.child.ChildId;
import mx.saferoute.domain.model.family.FamilyGroupId;

/** Persistencia del agregado Child, con sus códigos de vinculación. */
public interface ChildRepository {

  /** Menor activo; uno con baja solicitada ya no se encuentra. */
  Optional<Child> findById(ChildId childId);

  /** Menores activos del grupo, en orden de alta. */
  List<Child> findByFamilyGroup(FamilyGroupId familyGroupId);

  /**
   * Menor activo con un código activo y sin canjear con ese hash, vigente o vencido (el agregado
   * decide). Bloquea el código hasta el final de la transacción: dos canjes simultáneos del mismo
   * código no pueden tener éxito ambos.
   */
  Optional<Child> findByRedeemablePairingCodeHashForUpdate(String codeHash);

  /** Si ya hay un código activo y sin canjear con ese hash (uq_pairing_code_code_hash_active). */
  boolean isPairingCodeHashInUse(String codeHash);

  void save(Child child);
}
