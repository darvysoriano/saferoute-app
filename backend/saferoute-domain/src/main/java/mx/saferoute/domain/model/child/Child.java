package mx.saferoute.domain.model.child;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import mx.saferoute.domain.common.AggregateRoot;
import mx.saferoute.domain.common.DisplayName;
import mx.saferoute.domain.common.Result;
import mx.saferoute.domain.error.Errors;
import mx.saferoute.domain.model.family.FamilyGroupId;
import mx.saferoute.domain.model.guardian.GuardianId;
import org.jspecify.annotations.Nullable;

/**
 * Agregado Child: menor del grupo (rol CHILD). Guarda los datos mínimos que fija el PRD: alias, año
 * de nacimiento y foto opcionales. Invariante: como máximo un código de vinculación vigente.
 */
public final class Child extends AggregateRoot<ChildId> {

  private final ChildId id;
  private final FamilyGroupId familyGroupId;
  private DisplayName displayName;
  private @Nullable BirthYear birthYear;
  private @Nullable String photoUrl;
  private boolean isRemovalRequested;
  private final List<PairingCode> pairingCodes;

  private Child(
      ChildId id,
      FamilyGroupId familyGroupId,
      DisplayName displayName,
      @Nullable BirthYear birthYear,
      @Nullable String photoUrl,
      boolean isRemovalRequested,
      List<PairingCode> pairingCodes) {
    this.id = Objects.requireNonNull(id, "id");
    this.familyGroupId = Objects.requireNonNull(familyGroupId, "familyGroupId");
    this.displayName = Objects.requireNonNull(displayName, "displayName");
    this.birthYear = birthYear;
    this.photoUrl = photoUrl;
    this.isRemovalRequested = isRemovalRequested;
    this.pairingCodes = new ArrayList<>(pairingCodes);
  }

  public static Child register(
      FamilyGroupId familyGroupId,
      DisplayName displayName,
      @Nullable BirthYear birthYear,
      Instant now) {
    Child child =
        new Child(ChildId.newId(), familyGroupId, displayName, birthYear, null, false, List.of());
    child.raise(new ChildRegistered(child.id, familyGroupId, now));
    return child;
  }

  /** Reconstruye el agregado desde persistencia, sin emitir eventos. */
  public static Child rehydrate(
      ChildId id,
      FamilyGroupId familyGroupId,
      DisplayName displayName,
      @Nullable BirthYear birthYear,
      @Nullable String photoUrl,
      List<PairingCode> pairingCodes) {
    return new Child(id, familyGroupId, displayName, birthYear, photoUrl, false, pairingCodes);
  }

  public void updateProfile(
      DisplayName newDisplayName, @Nullable BirthYear newBirthYear, @Nullable String newPhotoUrl) {
    displayName = Objects.requireNonNull(newDisplayName, "newDisplayName");
    birthYear = newBirthYear;
    photoUrl = newPhotoUrl;
  }

  /**
   * Emite un código nuevo e invalida el anterior no usado: solo hay un código vigente. Registra el
   * tutor que lo generó.
   */
  public PairingCode issuePairingCode(String codeHash, GuardianId issuedBy, Instant now) {
    pairingCodes.forEach(PairingCode::invalidate);
    PairingCode code = PairingCode.issue(codeHash, issuedBy, now);
    pairingCodes.add(code);
    raise(new PairingCodeIssued(id, code.expiresAt(), now));
    return code;
  }

  /** Canjea un código vigente (RF-015); un código usado, vencido o desconocido devuelve DEV-001. */
  public Result<Void> redeemPairingCode(String codeHash, Instant now) {
    Optional<PairingCode> code =
        pairingCodes.stream()
            .filter(candidate -> candidate.codeHash().equals(codeHash))
            .filter(candidate -> candidate.isRedeemableAt(now))
            .findFirst();
    if (code.isEmpty()) {
      return Result.failure(Errors.Device.INVALID_PAIRING_CODE);
    }
    code.get().redeem(now);
    return Result.ok();
  }

  public void requestRemoval(Instant now) {
    if (!isRemovalRequested) {
      isRemovalRequested = true;
      raise(new ChildRemovalRequested(id, familyGroupId, now));
    }
  }

  @Override
  public ChildId id() {
    return id;
  }

  public FamilyGroupId familyGroupId() {
    return familyGroupId;
  }

  public DisplayName displayName() {
    return displayName;
  }

  public Optional<BirthYear> birthYear() {
    return Optional.ofNullable(birthYear);
  }

  public Optional<String> photoUrl() {
    return Optional.ofNullable(photoUrl);
  }

  public List<PairingCode> pairingCodes() {
    return List.copyOf(pairingCodes);
  }

  public boolean isRemovalRequested() {
    return isRemovalRequested;
  }
}
