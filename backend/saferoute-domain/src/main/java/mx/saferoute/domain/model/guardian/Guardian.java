package mx.saferoute.domain.model.guardian;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import mx.saferoute.domain.common.AggregateRoot;
import mx.saferoute.domain.common.DisplayName;
import mx.saferoute.domain.common.Result;
import mx.saferoute.domain.error.Errors;
import org.jspecify.annotations.Nullable;

/** Agregado Guardian: tutor con cuenta (rol TUTOR). */
public final class Guardian extends AggregateRoot<GuardianId> {

  private final GuardianId id;
  private Email email;
  private @Nullable String passwordHash;
  private DisplayName displayName;
  private @Nullable PhoneNumber phoneNumber;
  private boolean isEmailVerified;
  private @Nullable Instant deletionRequestedAt;
  private final List<Consent> consents;

  private Guardian(
      GuardianId id,
      Email email,
      @Nullable String passwordHash,
      DisplayName displayName,
      @Nullable PhoneNumber phoneNumber,
      boolean isEmailVerified,
      @Nullable Instant deletionRequestedAt,
      List<Consent> consents) {
    this.id = Objects.requireNonNull(id, "id");
    this.email = Objects.requireNonNull(email, "email");
    this.passwordHash = passwordHash;
    this.displayName = Objects.requireNonNull(displayName, "displayName");
    this.phoneNumber = phoneNumber;
    this.isEmailVerified = isEmailVerified;
    this.deletionRequestedAt = deletionRequestedAt;
    this.consents = new ArrayList<>(consents);
  }

  /** Registro con correo y contraseña (RF-001): el correo queda pendiente de verificar. */
  public static Guardian registerWithPassword(
      Email email, String passwordHash, DisplayName displayName, Instant now) {
    Objects.requireNonNull(passwordHash, "passwordHash");
    Guardian guardian =
        new Guardian(
            GuardianId.newId(), email, passwordHash, displayName, null, false, null, List.of());
    guardian.raise(new GuardianRegistered(guardian.id, email, false, now));
    return guardian;
  }

  /** Registro con Google (RF-002): Google ya verificó el correo y no hay contraseña. */
  public static Guardian registerWithGoogle(Email email, DisplayName displayName, Instant now) {
    Guardian guardian =
        new Guardian(GuardianId.newId(), email, null, displayName, null, true, null, List.of());
    guardian.raise(new GuardianRegistered(guardian.id, email, true, now));
    return guardian;
  }

  /** Reconstruye el agregado desde persistencia, sin emitir eventos. */
  public static Guardian rehydrate(
      GuardianId id,
      Email email,
      @Nullable String passwordHash,
      DisplayName displayName,
      @Nullable PhoneNumber phoneNumber,
      boolean isEmailVerified,
      @Nullable Instant deletionRequestedAt,
      List<Consent> consents) {
    return new Guardian(
        id,
        email,
        passwordHash,
        displayName,
        phoneNumber,
        isEmailVerified,
        deletionRequestedAt,
        consents);
  }

  public void verifyEmail(Instant now) {
    if (!isEmailVerified) {
      isEmailVerified = true;
      raise(new GuardianEmailVerified(id, now));
    }
  }

  public void changePasswordHash(String newPasswordHash, Instant now) {
    passwordHash = Objects.requireNonNull(newPasswordHash, "newPasswordHash");
    raise(new GuardianPasswordChanged(id, now));
  }

  public void updateProfile(DisplayName newDisplayName, @Nullable PhoneNumber newPhoneNumber) {
    displayName = Objects.requireNonNull(newDisplayName, "newDisplayName");
    phoneNumber = newPhoneNumber;
  }

  /** Exige el correo verificado antes de dar de alta menores (RF-003). */
  public Result<Void> requireVerifiedEmail() {
    return isEmailVerified ? Result.ok() : Result.failure(Errors.Auth.EMAIL_NOT_VERIFIED);
  }

  /**
   * Otorga el consentimiento de la versión indicada; si ya existe y está vigente, no cambia nada.
   */
  public void grantConsent(ConsentScope scope, String privacyNoticeVersion, Instant now) {
    if (hasConsented(scope, privacyNoticeVersion)) {
      return;
    }
    consents.add(Consent.grant(scope, privacyNoticeVersion, now));
    raise(new ConsentGranted(id, scope, privacyNoticeVersion, now));
  }

  public void revokeConsent(ConsentScope scope, Instant now) {
    boolean isRevoked = false;
    for (int i = 0; i < consents.size(); i++) {
      Consent consent = consents.get(i);
      if (consent.scope() == scope && consent.isEffective()) {
        consents.set(i, consent.revoke(now));
        isRevoked = true;
      }
    }
    if (isRevoked) {
      raise(new ConsentRevoked(id, scope, now));
    }
  }

  public boolean hasConsented(ConsentScope scope, String currentNoticeVersion) {
    return consents.stream().anyMatch(consent -> consent.covers(scope, currentNoticeVersion));
  }

  /** Exige el consentimiento de la versión vigente del aviso (RF-060, RF-061). */
  public Result<Void> requireConsent(ConsentScope scope, String currentNoticeVersion) {
    return hasConsented(scope, currentNoticeVersion)
        ? Result.ok()
        : Result.failure(Errors.Privacy.CONSENT_REQUIRED);
  }

  /** Solicitud de eliminación de la cuenta (RF-006); idempotente. */
  public void requestDeletion(Instant now) {
    if (deletionRequestedAt == null) {
      deletionRequestedAt = now;
      raise(new GuardianDeletionRequested(id, now));
    }
  }

  @Override
  public GuardianId id() {
    return id;
  }

  public Email email() {
    return email;
  }

  public Optional<String> passwordHash() {
    return Optional.ofNullable(passwordHash);
  }

  public DisplayName displayName() {
    return displayName;
  }

  public Optional<PhoneNumber> phoneNumber() {
    return Optional.ofNullable(phoneNumber);
  }

  public boolean isEmailVerified() {
    return isEmailVerified;
  }

  public Optional<Instant> deletionRequestedAt() {
    return Optional.ofNullable(deletionRequestedAt);
  }

  public boolean isDeletionRequested() {
    return deletionRequestedAt != null;
  }

  public List<Consent> consents() {
    return List.copyOf(consents);
  }
}
