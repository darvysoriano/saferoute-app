package mx.saferoute.application.port;

import java.util.List;
import java.util.Optional;
import mx.saferoute.domain.model.family.FamilyGroup;
import mx.saferoute.domain.model.family.FamilyGroupId;
import mx.saferoute.domain.model.guardian.GuardianId;

/** Persistencia del agregado FamilyGroup, con membresías e invitaciones. */
public interface FamilyGroupRepository {

  Optional<FamilyGroup> findById(FamilyGroupId familyGroupId);

  /**
   * Grupos en los que el tutor tiene una membresía activa, del más antiguo al más reciente
   * (RF-013).
   */
  List<FamilyGroup> findByActiveMember(GuardianId guardianId);

  /** Grupo dueño de la invitación con ese hash de token, vigente o no. */
  Optional<FamilyGroup> findByInvitationTokenHash(String tokenHash);

  void save(FamilyGroup familyGroup);
}
