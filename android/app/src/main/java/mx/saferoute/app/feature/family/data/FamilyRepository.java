package mx.saferoute.app.feature.family.data;

import java.io.IOException;
import java.util.List;
import javax.inject.Inject;
import javax.inject.Singleton;
import mx.saferoute.app.core.data.LoadError;
import mx.saferoute.app.core.data.Outcome;
import mx.saferoute.app.core.network.RemoteException;

/**
 * Grupos, tutores, invitaciones, revocación y nombre del grupo (RF-010 a RF-013). Métodos
 * bloqueantes.
 */
@Singleton
public class FamilyRepository {

  private final FamilyRemote remote;

  @Inject
  public FamilyRepository(FamilyRemote remote) {
    this.remote = remote;
  }

  public Outcome<List<FamilyGroup>> groups() {
    try {
      return Outcome.success(FamilyMapper.groups(remote.groups()));
    } catch (IOException e) {
      return RemoteException.outcomeOf(e);
    }
  }

  public Outcome<GroupDetail> group(String familyGroupId) {
    try {
      return detail(remote.group(familyGroupId));
    } catch (IOException e) {
      return RemoteException.outcomeOf(e);
    }
  }

  /** RF-010: cambia el nombre del grupo; solo el tutor principal (FAM-003 para los demás). */
  public Outcome<GroupDetail> rename(String familyGroupId, String name) {
    try {
      return detail(remote.rename(familyGroupId, name.trim()));
    } catch (IOException e) {
      return RemoteException.outcomeOf(e);
    }
  }

  /** RF-011: enlace de invitación con vigencia de 7 días para compartirlo. */
  public Outcome<String> invite(String familyGroupId) {
    try {
      FamilyDtos.InvitationDto dto = remote.invite(familyGroupId);
      return dto.inviteUrl == null
          ? Outcome.failure(LoadError.SERVER, null)
          : Outcome.success(dto.inviteUrl);
    } catch (IOException e) {
      return RemoteException.outcomeOf(e);
    }
  }

  /** RF-011: acepta una invitación recibida por enlace y devuelve el grupo al que se unió. */
  public Outcome<FamilyGroup> accept(String token) {
    try {
      FamilyGroup group = FamilyMapper.group(remote.accept(token));
      return group == null ? Outcome.failure(LoadError.SERVER, null) : Outcome.success(group);
    } catch (IOException e) {
      return RemoteException.outcomeOf(e);
    }
  }

  /** RF-012: solo el tutor principal; el servidor responde FAM-003 a los demás. */
  public Outcome<Boolean> revoke(String familyGroupId, String guardianId) {
    try {
      remote.revoke(familyGroupId, guardianId);
      return Outcome.success(true);
    } catch (IOException e) {
      return RemoteException.outcomeOf(e);
    }
  }

  private static Outcome<GroupDetail> detail(FamilyDtos.GroupDetailDto dto) {
    GroupDetail detail = FamilyMapper.detail(dto);
    return detail == null ? Outcome.failure(LoadError.SERVER, null) : Outcome.success(detail);
  }
}
