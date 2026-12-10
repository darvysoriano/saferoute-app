package mx.saferoute.app.feature.children.data;

import java.io.IOException;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import javax.inject.Inject;
import javax.inject.Singleton;
import mx.saferoute.app.core.data.ChildStatusEntity;
import mx.saferoute.app.core.data.DashboardDao;
import mx.saferoute.app.core.data.LoadError;
import mx.saferoute.app.core.data.Outcome;
import mx.saferoute.app.core.network.RemoteException;
import mx.saferoute.app.feature.children.data.ChildrenDtos.ChildDto;
import mx.saferoute.app.feature.children.data.ChildrenDtos.PairingCodeDto;
import org.jspecify.annotations.Nullable;

/** Alta, edición, baja y vinculación de menores (RF-014 a RF-016, RF-019). Métodos bloqueantes. */
@Singleton
public class ChildrenRepository {

  private static final String PNG_DATA_URI = "data:image/png;base64,";

  private final ChildrenRemote remote;
  private final DashboardDao dashboard;

  @Inject
  public ChildrenRepository(ChildrenRemote remote, DashboardDao dashboard) {
    this.remote = remote;
    this.dashboard = dashboard;
  }

  public Outcome<List<Child>> children(String familyGroupId) {
    try {
      List<Child> children = new ArrayList<>();
      for (ChildDto dto : remote.children(familyGroupId)) {
        Child child = toModel(dto);
        if (child != null) {
          children.add(child);
        }
      }
      return Outcome.success(List.copyOf(children));
    } catch (IOException e) {
      return RemoteException.outcomeOf(e);
    }
  }

  /** Crea o, con {@code childId}, edita el perfil del menor. */
  public Outcome<Child> save(
      String familyGroupId, @Nullable String childId, String displayName, @Nullable Integer birthYear) {
    try {
      ChildDto dto =
          childId == null
              ? remote.create(familyGroupId, displayName.trim(), birthYear)
              : remote.update(childId, displayName.trim(), birthYear);
      Child child = toModel(dto);
      return child == null ? Outcome.failure(LoadError.SERVER, null) : Outcome.success(child);
    } catch (IOException e) {
      return RemoteException.outcomeOf(e);
    }
  }

  public Outcome<Boolean> delete(String childId) {
    try {
      remote.delete(childId);
      return Outcome.success(true);
    } catch (IOException e) {
      return RemoteException.outcomeOf(e);
    }
  }

  /** RF-015: un código nuevo invalida el anterior. */
  public Outcome<PairingCode> pairingCode(String childId) {
    try {
      PairingCodeDto dto = remote.pairingCode(childId);
      if (dto.pairingCode == null || dto.expiresAt == null) {
        return Outcome.failure(LoadError.SERVER, null);
      }
      return Outcome.success(
          new PairingCode(dto.pairingCode, Instant.parse(dto.expiresAt), png(dto.qrImage)));
    } catch (IOException e) {
      return RemoteException.outcomeOf(e);
    } catch (DateTimeParseException e) {
      return Outcome.failure(LoadError.SERVER, null);
    }
  }

  /** RF-019: cualquier tutor del grupo puede desvincular el dispositivo. */
  public Outcome<Boolean> unpair(String childId) {
    try {
      remote.unpair(childId);
      return Outcome.success(true);
    } catch (IOException e) {
      return RemoteException.outcomeOf(e);
    }
  }

  private @Nullable Child toModel(ChildDto dto) {
    if (dto.childId == null || dto.displayName == null) {
      return null;
    }
    ChildStatusEntity status = dashboard.findChild(dto.childId);
    return new Child(dto.childId, dto.displayName, dto.birthYear, status != null && status.hasDevice);
  }

  static byte @Nullable [] png(@Nullable String dataUri) {
    if (dataUri == null || !dataUri.startsWith(PNG_DATA_URI)) {
      return null;
    }
    try {
      return Base64.getDecoder().decode(dataUri.substring(PNG_DATA_URI.length()));
    } catch (IllegalArgumentException e) {
      return null;
    }
  }
}
