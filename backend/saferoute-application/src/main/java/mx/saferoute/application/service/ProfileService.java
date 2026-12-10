package mx.saferoute.application.service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import mx.saferoute.application.dto.GuardianProfile;
import mx.saferoute.application.dto.PrivacyNoticeView;
import mx.saferoute.application.port.GuardianRepository;
import mx.saferoute.application.port.PrivacyNoticeCatalog;
import mx.saferoute.application.port.UnitOfWork;
import mx.saferoute.domain.common.DisplayName;
import mx.saferoute.domain.common.Result;
import mx.saferoute.domain.error.Errors;
import mx.saferoute.domain.model.guardian.Consent;
import mx.saferoute.domain.model.guardian.ConsentScope;
import mx.saferoute.domain.model.guardian.Guardian;
import mx.saferoute.domain.model.guardian.GuardianId;
import mx.saferoute.domain.model.guardian.PhoneNumber;
import org.jspecify.annotations.Nullable;

/**
 * Perfil del tutor, aviso de privacidad vigente y consentimientos (SDD §7.3, §7.9; RF-060, RF-061).
 * El consentimiento {@code CHILD_LOCATION} es requisito para dar de alta menores (PRV-001).
 */
public final class ProfileService {

  private final GuardianRepository guardians;
  private final PrivacyNoticeCatalog notices;
  private final UnitOfWork unitOfWork;
  private final java.time.Clock clock;

  public ProfileService(
      GuardianRepository guardians,
      PrivacyNoticeCatalog notices,
      UnitOfWork unitOfWork,
      java.time.Clock clock) {
    this.guardians = Objects.requireNonNull(guardians, "guardians");
    this.notices = Objects.requireNonNull(notices, "notices");
    this.unitOfWork = Objects.requireNonNull(unitOfWork, "unitOfWork");
    this.clock = Objects.requireNonNull(clock, "clock");
  }

  public Optional<PrivacyNoticeView> currentNotice() {
    return notices.findCurrent(clock.instant());
  }

  public Result<GuardianProfile> profile(GuardianId guardianId) {
    return unitOfWork.inTransaction(() ->
        find(guardianId).map(this::toProfile).map(Result::success).orElseGet(ProfileService::gone));
  }

  /** Cambia el nombre visible y el teléfono; un argumento nulo conserva el valor actual. */
  public Result<GuardianProfile> updateProfile(
      GuardianId guardianId, @Nullable String displayName, @Nullable String phoneNumber) {
    Optional<DisplayName> name = Optional.empty();
    if (displayName != null) {
      Result<DisplayName> parsed = DisplayName.of(displayName);
      if (parsed.isFailure()) {
        return Result.failure(parsed.error());
      }
      name = Optional.of(parsed.orElseThrow());
    }
    PhoneNumber phone = null;
    boolean isPhoneCleared = phoneNumber != null && phoneNumber.isBlank();
    if (phoneNumber != null && !isPhoneCleared) {
      Result<PhoneNumber> parsed = PhoneNumber.of(phoneNumber);
      if (parsed.isFailure()) {
        return Result.failure(parsed.error());
      }
      phone = parsed.orElseThrow();
    }
    Optional<DisplayName> newName = name;
    PhoneNumber newPhone = phone;
    return unitOfWork.inTransaction(() -> {
      Optional<Guardian> found = find(guardianId);
      if (found.isEmpty()) {
        return gone();
      }
      Guardian guardian = found.get();
      PhoneNumber keptPhone =
          isPhoneCleared ? null : newPhone != null ? newPhone : guardian.phoneNumber().orElse(null);
      guardian.updateProfile(newName.orElse(guardian.displayName()), keptPhone);
      guardians.save(guardian);
      return Result.success(toProfile(guardian));
    });
  }

  /**
   * Registra los consentimientos de la versión vigente (RF-060). Una versión distinta de la vigente
   * responde PRV-001: el tutor debe leer el aviso nuevo (RF-061).
   */
  public Result<GuardianProfile> grantConsents(
      GuardianId guardianId, @Nullable String version, Set<ConsentScope> scopes) {
    if (scopes.isEmpty()) {
      return Result.failure(
          Errors.Validation.INVALID_INPUT.withDescription("Indica al menos un consentimiento"));
    }
    return unitOfWork.inTransaction(() -> {
      Instant now = clock.instant();
      Optional<String> current = notices.findCurrent(now).map(PrivacyNoticeView::version);
      if (current.isEmpty() || !current.get().equals(version)) {
        return Result.failure(Errors.Privacy.CONSENT_REQUIRED);
      }
      Optional<Guardian> found = find(guardianId);
      if (found.isEmpty()) {
        return gone();
      }
      Guardian guardian = found.get();
      for (ConsentScope scope : scopes) {
        if (!guardian.hasConsented(scope, current.get())) {
          guardian.grantConsent(scope, current.get(), now);
        }
      }
      guardians.save(guardian);
      return Result.success(toProfile(guardian));
    });
  }

  private Optional<Guardian> find(GuardianId guardianId) {
    return guardians.findById(guardianId).filter(guardian -> !guardian.isDeletionRequested());
  }

  private GuardianProfile toProfile(Guardian guardian) {
    String current =
        notices.findCurrent(clock.instant()).map(PrivacyNoticeView::version).orElse(null);
    List<GuardianProfile.ConsentView> consents = new ArrayList<>();
    for (Consent consent : guardian.consents()) {
      if (consent.revokedAt() == null) {
        consents.add(
            new GuardianProfile.ConsentView(
                consent.scope(), consent.privacyNoticeVersion(), consent.grantedAt()));
      }
    }
    List<ConsentScope> pending = new ArrayList<>();
    if (current != null) {
      for (ConsentScope scope : EnumSet.allOf(ConsentScope.class)) {
        if (!guardian.hasConsented(scope, current)) {
          pending.add(scope);
        }
      }
    }
    return new GuardianProfile(
        guardian.id(),
        guardian.email().value(),
        guardian.displayName().value(),
        guardian.phoneNumber().map(PhoneNumber::value).orElse(null),
        guardian.isEmailVerified(),
        current,
        consents,
        pending);
  }

  private static <T> Result<T> gone() {
    return Result.failure(Errors.Auth.INVALID_CREDENTIALS);
  }
}
