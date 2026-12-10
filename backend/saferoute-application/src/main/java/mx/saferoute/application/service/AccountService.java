package mx.saferoute.application.service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import mx.saferoute.application.dto.AccessToken;
import mx.saferoute.application.dto.AuthenticationResult;
import mx.saferoute.application.dto.GoogleLoginCommand;
import mx.saferoute.application.dto.RegisterGuardianCommand;
import mx.saferoute.application.dto.TokenPair;
import mx.saferoute.application.port.AccountMailer;
import mx.saferoute.application.port.AccountToken;
import mx.saferoute.application.port.AccountTokenPurpose;
import mx.saferoute.application.port.AccountTokenStore;
import mx.saferoute.application.port.DomainEventPublisher;
import mx.saferoute.application.port.ExternalLoginRepository;
import mx.saferoute.application.port.FamilyGroupRepository;
import mx.saferoute.application.port.GoogleIdentity;
import mx.saferoute.application.port.GoogleIdentityVerifier;
import mx.saferoute.application.port.GuardianRepository;
import mx.saferoute.application.port.OpaqueTokenGenerator;
import mx.saferoute.application.port.PasswordHasher;
import mx.saferoute.application.port.PrincipalType;
import mx.saferoute.application.port.PrivacyNoticeRepository;
import mx.saferoute.application.port.RefreshToken;
import mx.saferoute.application.port.RefreshTokenStore;
import mx.saferoute.application.port.TokenService;
import mx.saferoute.application.port.UnitOfWork;
import mx.saferoute.application.validation.PasswordPolicy;
import mx.saferoute.domain.common.DisplayName;
import mx.saferoute.domain.common.DomainEvent;
import mx.saferoute.domain.common.Result;
import mx.saferoute.domain.common.UuidV7;
import mx.saferoute.domain.error.Errors;
import mx.saferoute.domain.model.family.FamilyGroup;
import mx.saferoute.domain.model.guardian.ConsentScope;
import mx.saferoute.domain.model.guardian.Email;
import mx.saferoute.domain.model.guardian.Guardian;
import mx.saferoute.domain.model.guardian.GuardianId;
import mx.saferoute.domain.model.guardian.PhoneNumber;
import org.jspecify.annotations.Nullable;

/**
 * Casos de uso de la cuenta del tutor (RF-001 a RF-006, SDD §4.8): registro, inicio de sesión con
 * contraseña o con Google, rotación de tokens, verificación de correo, recuperación de contraseña y
 * eliminación de la cuenta.
 *
 * <p>Los correos y los eventos de dominio salen después de confirmar la transacción, para no enviar
 * nada de una operación que se revirtió.
 */
public final class AccountService {

  static final String GOOGLE_PROVIDER = "google";

  private final GuardianRepository guardians;
  private final FamilyGroupRepository familyGroups;
  private final ExternalLoginRepository externalLogins;
  private final PrivacyNoticeRepository privacyNotices;
  private final AccountTokenStore accountTokens;
  private final RefreshTokenStore refreshTokens;
  private final PasswordHasher passwordHasher;
  private final OpaqueTokenGenerator opaqueTokens;
  private final TokenService tokenService;
  private final GoogleIdentityVerifier googleVerifier;
  private final AccountMailer mailer;
  private final DomainEventPublisher eventPublisher;
  private final UnitOfWork unitOfWork;
  private final Clock clock;
  private final AccountSettings settings;
  private final String timingEqualizerHash;

  public AccountService(
      GuardianRepository guardians,
      FamilyGroupRepository familyGroups,
      ExternalLoginRepository externalLogins,
      PrivacyNoticeRepository privacyNotices,
      AccountTokenStore accountTokens,
      RefreshTokenStore refreshTokens,
      PasswordHasher passwordHasher,
      OpaqueTokenGenerator opaqueTokens,
      TokenService tokenService,
      GoogleIdentityVerifier googleVerifier,
      AccountMailer mailer,
      DomainEventPublisher eventPublisher,
      UnitOfWork unitOfWork,
      Clock clock,
      AccountSettings settings) {
    this.guardians = Objects.requireNonNull(guardians, "guardians");
    this.familyGroups = Objects.requireNonNull(familyGroups, "familyGroups");
    this.externalLogins = Objects.requireNonNull(externalLogins, "externalLogins");
    this.privacyNotices = Objects.requireNonNull(privacyNotices, "privacyNotices");
    this.accountTokens = Objects.requireNonNull(accountTokens, "accountTokens");
    this.refreshTokens = Objects.requireNonNull(refreshTokens, "refreshTokens");
    this.passwordHasher = Objects.requireNonNull(passwordHasher, "passwordHasher");
    this.opaqueTokens = Objects.requireNonNull(opaqueTokens, "opaqueTokens");
    this.tokenService = Objects.requireNonNull(tokenService, "tokenService");
    this.googleVerifier = Objects.requireNonNull(googleVerifier, "googleVerifier");
    this.mailer = Objects.requireNonNull(mailer, "mailer");
    this.eventPublisher = Objects.requireNonNull(eventPublisher, "eventPublisher");
    this.unitOfWork = Objects.requireNonNull(unitOfWork, "unitOfWork");
    this.clock = Objects.requireNonNull(clock, "clock");
    this.settings = Objects.requireNonNull(settings, "settings");
    // Hash de referencia: un inicio de sesión con correo inexistente cuesta lo mismo que uno real.
    this.timingEqualizerHash = passwordHasher.hash(UuidV7.next().toString());
  }

  // -------------------------------------------------------------------------------------------
  // RF-001, RF-005: registro con correo y contraseña
  // -------------------------------------------------------------------------------------------

  /**
   * Registra al tutor, crea su grupo familiar (RF-010), registra la aceptación de términos (RF-060)
   * y envía el correo de verificación (RF-003). Devuelve tokens: la cuenta puede iniciar sesión,
   * pero no dar de alta menores hasta verificar el correo.
   */
  public Result<AuthenticationResult> register(RegisterGuardianCommand command) {
    Result<Email> email = Email.of(command.email());
    if (email.isFailure()) {
      return Result.failure(email.error());
    }
    Result<DisplayName> displayName = DisplayName.of(command.displayName());
    if (displayName.isFailure()) {
      return Result.failure(displayName.error());
    }
    PhoneNumber phoneNumber = null;
    if (command.phoneNumber() != null && !command.phoneNumber().isBlank()) {
      Result<PhoneNumber> parsed = PhoneNumber.of(command.phoneNumber());
      if (parsed.isFailure()) {
        return Result.failure(parsed.error());
      }
      phoneNumber = parsed.orElseThrow();
    }
    Result<Void> password = PasswordPolicy.check(command.password());
    if (password.isFailure()) {
      return Result.failure(password.error());
    }
    String passwordHash = passwordHasher.hash(command.password());
    PhoneNumber optionalPhone = phoneNumber;

    PendingMail mail = new PendingMail();
    List<DomainEvent> events = new ArrayList<>();
    Result<AuthenticationResult> result =
        unitOfWork.inTransaction(() -> {
          Instant now = clock.instant();
          Result<String> noticeVersion =
              requireCurrentNotice(command.acceptedPrivacyNoticeVersion(), now);
          if (noticeVersion.isFailure()) {
            return Result.failure(noticeVersion.error());
          }
          if (guardians.existsByEmail(email.orElseThrow())) {
            return Result.failure(Errors.Auth.EMAIL_ALREADY_REGISTERED);
          }
          Guardian guardian =
              Guardian.registerWithPassword(
                  email.orElseThrow(), passwordHash, displayName.orElseThrow(), now);
          guardian.updateProfile(displayName.orElseThrow(), optionalPhone);
          FamilyGroup familyGroup =
              createAccount(guardian, noticeVersion.orElseThrow(), now, events);
          mail.verification =
              issueAccountToken(guardian, AccountTokenPurpose.EMAIL_VERIFICATION, now);
          return Result.success(
              new AuthenticationResult(
                  guardian.id(),
                  familyGroup.id(),
                  false,
                  true,
                  issueTokens(guardian.id(), now, now)));
        });
    afterCommit(result, mail, events);
    return result;
  }

  // -------------------------------------------------------------------------------------------
  // Inicio de sesión con contraseña
  // -------------------------------------------------------------------------------------------

  /** Inicio de sesión con correo y contraseña. Cualquier fallo responde igual: AUT-001. */
  public Result<AuthenticationResult> login(String rawEmail, String rawPassword) {
    Result<Email> email = Email.of(rawEmail);
    Optional<Guardian> guardian =
        email.isSuccess() ? guardians.findByEmail(email.orElseThrow()) : Optional.empty();
    Optional<String> storedHash = guardian.flatMap(Guardian::passwordHash);
    boolean isPasswordValid =
        passwordHasher.matches(
                rawPassword == null ? "" : rawPassword, storedHash.orElse(timingEqualizerHash))
            && storedHash.isPresent();
    if (guardian.isEmpty() || !isPasswordValid || guardian.get().isDeletionRequested()) {
      return Result.failure(Errors.Auth.INVALID_CREDENTIALS);
    }
    Guardian authenticated = guardian.get();
    return unitOfWork.inTransaction(() -> {
      Instant now = clock.instant();
      return Result.success(
          new AuthenticationResult(
              authenticated.id(),
              null,
              authenticated.isEmailVerified(),
              false,
              issueTokens(authenticated.id(), now, now)));
    });
  }

  // -------------------------------------------------------------------------------------------
  // RF-002: Google
  // -------------------------------------------------------------------------------------------

  /**
   * Inicio de sesión o registro con Google. Si el correo ya tiene cuenta, se vincula a la identidad
   * de Google; si no, se crea una cuenta verificada, que exige aceptar el aviso vigente.
   */
  public Result<AuthenticationResult> loginWithGoogle(GoogleLoginCommand command) {
    Optional<GoogleIdentity> verified = googleVerifier.verify(command.idToken());
    if (verified.isEmpty() || !verified.get().isEmailVerified()) {
      return Result.failure(Errors.Auth.INVALID_CREDENTIALS);
    }
    GoogleIdentity identity = verified.get();
    Result<Email> email = Email.of(identity.email());
    if (email.isFailure()) {
      return Result.failure(Errors.Auth.INVALID_CREDENTIALS);
    }

    List<DomainEvent> events = new ArrayList<>();
    Result<AuthenticationResult> result =
        unitOfWork.inTransaction(() -> {
          Instant now = clock.instant();
          Optional<Guardian> existing =
              externalLogins
                  .findGuardianId(GOOGLE_PROVIDER, identity.subject())
                  .flatMap(guardians::findById)
                  .or(() -> guardians.findByEmail(email.orElseThrow()));
          if (existing.isPresent()) {
            Guardian guardian = existing.get();
            if (guardian.isDeletionRequested()) {
              return Result.failure(Errors.Auth.INVALID_CREDENTIALS);
            }
            if (externalLogins.findGuardianId(GOOGLE_PROVIDER, identity.subject()).isEmpty()) {
              externalLogins.link(guardian.id(), GOOGLE_PROVIDER, identity.subject());
            }
            // Google ya verificó que el usuario controla ese correo.
            guardian.verifyEmail(now);
            guardians.save(guardian);
            events.addAll(guardian.pullDomainEvents());
            return Result.success(
                new AuthenticationResult(
                    guardian.id(), null, true, false, issueTokens(guardian.id(), now, now)));
          }

          Result<String> noticeVersion =
              requireCurrentNotice(command.acceptedPrivacyNoticeVersion(), now);
          if (noticeVersion.isFailure()) {
            return Result.failure(noticeVersion.error());
          }
          Guardian guardian =
              Guardian.registerWithGoogle(email.orElseThrow(), googleDisplayName(identity), now);
          FamilyGroup familyGroup =
              createAccount(guardian, noticeVersion.orElseThrow(), now, events);
          externalLogins.link(guardian.id(), GOOGLE_PROVIDER, identity.subject());
          return Result.success(
              new AuthenticationResult(
                  guardian.id(),
                  familyGroup.id(),
                  true,
                  true,
                  issueTokens(guardian.id(), now, now)));
        });
    afterCommit(result, new PendingMail(), events);
    return result;
  }

  // -------------------------------------------------------------------------------------------
  // Tokens de refresco
  // -------------------------------------------------------------------------------------------

  /**
   * Rota el token de refresco (RNF-SEG-03). Reutilizar un token ya rotado revoca toda su familia:
   * es la señal de un posible robo (AUT-003).
   */
  public Result<TokenPair> refresh(String rawRefreshToken) {
    String tokenHash = opaqueTokens.hash(rawRefreshToken);
    return unitOfWork.inTransaction(() -> {
      Instant now = clock.instant();
      Optional<RefreshToken> found = refreshTokens.findByHash(tokenHash);
      if (found.isEmpty()) {
        return Result.failure(Errors.Auth.INVALID_CREDENTIALS);
      }
      RefreshToken current = found.get();
      if (current.isConsumed()) {
        refreshTokens.revokeFamily(current.familyId(), now);
        return Result.failure(Errors.Auth.REFRESH_TOKEN_REUSED);
      }
      if (current.isExpiredAt(now) || current.principalType() != PrincipalType.GUARDIAN) {
        return Result.failure(Errors.Auth.INVALID_CREDENTIALS);
      }
      GuardianId guardianId = new GuardianId(current.principalId());
      boolean isUsable =
          guardians
              .findById(guardianId)
              .map(guardian -> !guardian.isDeletionRequested())
              .orElse(false);
      if (!isUsable) {
        refreshTokens.revokeFamily(current.familyId(), now);
        return Result.failure(Errors.Auth.INVALID_CREDENTIALS);
      }
      IssuedRefreshToken next =
          issueRefreshToken(guardianId, current.familyId(), current.authenticatedAt(), now);
      refreshTokens.markReplaced(current.refreshTokenId(), next.refreshTokenId(), now);
      AccessToken accessToken =
          tokenService.issueAccessToken(
              PrincipalType.GUARDIAN, guardianId.value(), current.authenticatedAt(), now);
      return Result.success(new TokenPair(accessToken, next.rawToken(), next.expiresAt()));
    });
  }

  /** Cierra la sesión: revoca la familia del token presentado. Un token desconocido no falla. */
  public void logout(String rawRefreshToken) {
    String tokenHash = opaqueTokens.hash(rawRefreshToken);
    unitOfWork.inTransaction(() -> {
      refreshTokens
          .findByHash(tokenHash)
          .ifPresent(token -> refreshTokens.revokeFamily(token.familyId(), clock.instant()));
      return null;
    });
  }

  // -------------------------------------------------------------------------------------------
  // RF-003: verificación de correo
  // -------------------------------------------------------------------------------------------

  /** Verifica el correo con el token del enlace. Usado, vencido o desconocido: AUT-006. */
  public Result<Void> verifyEmail(String rawToken) {
    String tokenHash = opaqueTokens.hash(rawToken);
    List<DomainEvent> events = new ArrayList<>();
    Result<Void> result =
        unitOfWork.inTransaction(() -> {
          Instant now = clock.instant();
          Optional<AccountToken> token =
              accountTokens
                  .findByHash(AccountTokenPurpose.EMAIL_VERIFICATION, tokenHash)
                  .filter(candidate -> candidate.isUsableAt(now));
          Optional<Guardian> guardian =
              token.flatMap(found -> guardians.findById(found.guardianId()));
          if (token.isEmpty() || guardian.isEmpty()) {
            return Result.failure(Errors.Auth.INVALID_ONE_TIME_TOKEN);
          }
          guardian.get().verifyEmail(now);
          guardians.save(guardian.get());
          accountTokens.markUsed(token.get().accountTokenId(), now);
          events.addAll(guardian.get().pullDomainEvents());
          return Result.ok();
        });
    afterCommit(result, new PendingMail(), events);
    return result;
  }

  /** Reenvía el correo de verificación; el enlace anterior deja de valer. */
  public Result<Void> resendEmailVerification(GuardianId guardianId) {
    PendingMail mail = new PendingMail();
    Result<Void> result =
        unitOfWork.inTransaction(() -> {
          Optional<Guardian> guardian = guardians.findById(guardianId);
          if (guardian.isEmpty()) {
            return Result.failure(Errors.Auth.INVALID_CREDENTIALS);
          }
          if (!guardian.get().isEmailVerified()) {
            mail.verification =
                issueAccountToken(
                    guardian.get(), AccountTokenPurpose.EMAIL_VERIFICATION, clock.instant());
          }
          return Result.ok();
        });
    afterCommit(result, mail, List.of());
    return result;
  }

  // -------------------------------------------------------------------------------------------
  // RF-004: recuperación de contraseña
  // -------------------------------------------------------------------------------------------

  /**
   * Envía el enlace de recuperación si el correo tiene cuenta. No informa si existe: el resultado y
   * el comportamiento visible son los mismos (QA-AUT-08).
   */
  public void requestPasswordReset(String rawEmail) {
    Result<Email> email = Email.of(rawEmail);
    if (email.isFailure()) {
      return;
    }
    PendingMail mail = new PendingMail();
    unitOfWork.inTransaction(() -> {
      guardians
          .findByEmail(email.orElseThrow())
          .filter(guardian -> !guardian.isDeletionRequested())
          .ifPresent(guardian ->
              mail.passwordReset =
                  issueAccountToken(guardian, AccountTokenPurpose.PASSWORD_RESET, clock.instant()));
      return null;
    });
    mail.send(mailer);
  }

  /**
   * Restablece la contraseña con el token del enlace y revoca todas las sesiones del tutor
   * (QA-AUT-09).
   */
  public Result<Void> resetPassword(String rawToken, String newPassword) {
    Result<Void> policy = PasswordPolicy.check(newPassword);
    if (policy.isFailure()) {
      return policy;
    }
    String tokenHash = opaqueTokens.hash(rawToken);
    String newHash = passwordHasher.hash(newPassword);
    List<DomainEvent> events = new ArrayList<>();
    Result<Void> result =
        unitOfWork.inTransaction(() -> {
          Instant now = clock.instant();
          Optional<AccountToken> token =
              accountTokens
                  .findByHash(AccountTokenPurpose.PASSWORD_RESET, tokenHash)
                  .filter(candidate -> candidate.isUsableAt(now));
          Optional<Guardian> guardian =
              token.flatMap(found -> guardians.findById(found.guardianId()));
          if (token.isEmpty() || guardian.isEmpty() || guardian.get().isDeletionRequested()) {
            return Result.failure(Errors.Auth.INVALID_ONE_TIME_TOKEN);
          }
          guardian.get().changePasswordHash(newHash, now);
          guardians.save(guardian.get());
          accountTokens.markUsed(token.get().accountTokenId(), now);
          refreshTokens.revokeAllForPrincipal(
              PrincipalType.GUARDIAN, guardian.get().id().value(), now);
          events.addAll(guardian.get().pullDomainEvents());
          return Result.ok();
        });
    afterCommit(result, new PendingMail(), events);
    return result;
  }

  // -------------------------------------------------------------------------------------------
  // RF-006: eliminación de la cuenta
  // -------------------------------------------------------------------------------------------

  /**
   * Solicita la eliminación de la cuenta. Exige un inicio de sesión con credenciales en los últimos
   * 5 minutos (AUT-007). Revoca todas las sesiones y publica {@code GuardianDeletionRequested}, que
   * dispara el borrado de los datos (RF-063).
   *
   * @param authenticatedAt claim auth_time del token de acceso de la petición
   */
  public Result<Void> requestAccountDeletion(GuardianId guardianId, Instant authenticatedAt) {
    List<DomainEvent> events = new ArrayList<>();
    Result<Void> result =
        unitOfWork.inTransaction(() -> {
          Instant now = clock.instant();
          if (Duration.between(authenticatedAt, now).compareTo(settings.reauthenticationWindow())
              > 0) {
            return Result.failure(Errors.Auth.REAUTHENTICATION_REQUIRED);
          }
          Optional<Guardian> guardian = guardians.findById(guardianId);
          if (guardian.isEmpty()) {
            return Result.failure(Errors.Auth.INVALID_CREDENTIALS);
          }
          guardian.get().requestDeletion(now);
          guardians.save(guardian.get());
          refreshTokens.revokeAllForPrincipal(PrincipalType.GUARDIAN, guardianId.value(), now);
          events.addAll(guardian.get().pullDomainEvents());
          return Result.ok();
        });
    afterCommit(result, new PendingMail(), events);
    return result;
  }

  // -------------------------------------------------------------------------------------------
  // Auxiliares
  // -------------------------------------------------------------------------------------------

  private Result<String> requireCurrentNotice(@Nullable String acceptedVersion, Instant now) {
    Optional<String> current = privacyNotices.findCurrentVersion(now);
    if (current.isEmpty() || acceptedVersion == null || !current.get().equals(acceptedVersion)) {
      return Result.failure(Errors.Privacy.CONSENT_REQUIRED);
    }
    return Result.success(current.get());
  }

  /** Consentimiento de términos (RF-060), grupo familiar (RF-010) y persistencia del alta. */
  private FamilyGroup createAccount(
      Guardian guardian, String noticeVersion, Instant now, List<DomainEvent> events) {
    guardian.grantConsent(ConsentScope.TERMS, noticeVersion, now);
    FamilyGroup familyGroup =
        FamilyGroup.create(new DisplayName(settings.defaultFamilyName()), guardian.id(), now);
    guardians.save(guardian);
    familyGroups.save(familyGroup);
    events.addAll(guardian.pullDomainEvents());
    events.addAll(familyGroup.pullDomainEvents());
    return familyGroup;
  }

  private OutgoingToken issueAccountToken(
      Guardian guardian, AccountTokenPurpose purpose, Instant now) {
    Duration ttl =
        purpose == AccountTokenPurpose.EMAIL_VERIFICATION
            ? settings.emailVerificationTtl()
            : settings.passwordResetTtl();
    String rawToken = opaqueTokens.generate();
    Instant expiresAt = now.plus(ttl);
    accountTokens.invalidatePending(guardian.id(), purpose);
    accountTokens.save(
        new AccountToken(
            UuidV7.next(), guardian.id(), purpose, opaqueTokens.hash(rawToken), expiresAt, null));
    return new OutgoingToken(guardian.email(), guardian.displayName(), rawToken, expiresAt);
  }

  private TokenPair issueTokens(GuardianId guardianId, Instant authenticatedAt, Instant now) {
    IssuedRefreshToken refresh = issueRefreshToken(guardianId, UuidV7.next(), authenticatedAt, now);
    AccessToken access =
        tokenService.issueAccessToken(
            PrincipalType.GUARDIAN, guardianId.value(), authenticatedAt, now);
    return new TokenPair(access, refresh.rawToken(), refresh.expiresAt());
  }

  private IssuedRefreshToken issueRefreshToken(
      GuardianId guardianId, UUID familyId, Instant authenticatedAt, Instant now) {
    String rawToken = opaqueTokens.generate();
    Instant expiresAt = now.plus(settings.refreshTokenTtl());
    UUID refreshTokenId = UuidV7.next();
    refreshTokens.save(
        new RefreshToken(
            refreshTokenId,
            PrincipalType.GUARDIAN,
            guardianId.value(),
            opaqueTokens.hash(rawToken),
            familyId,
            authenticatedAt,
            expiresAt,
            null,
            null));
    return new IssuedRefreshToken(refreshTokenId, rawToken, expiresAt);
  }

  private void afterCommit(Result<?> result, PendingMail mail, List<DomainEvent> events) {
    if (result.isSuccess()) {
      mail.send(mailer);
      if (!events.isEmpty()) {
        eventPublisher.publish(List.copyOf(events));
      }
    }
  }

  /** Nombre de Google si es válido; si no, la parte local del correo. */
  private static DisplayName googleDisplayName(GoogleIdentity identity) {
    if (identity.name() != null) {
      Result<DisplayName> name = DisplayName.of(identity.name());
      if (name.isSuccess()) {
        return name.orElseThrow();
      }
    }
    return new DisplayName(localPart(identity.email()));
  }

  private static String localPart(String email) {
    String local = email.substring(0, Math.max(1, email.indexOf('@')));
    return local.length() > DisplayName.MAX_LENGTH
        ? local.substring(0, DisplayName.MAX_LENGTH)
        : local;
  }

  private record IssuedRefreshToken(UUID refreshTokenId, String rawToken, Instant expiresAt) {}

  private record OutgoingToken(Email to, DisplayName name, String rawToken, Instant expiresAt) {}

  /** Correos que se envían solo si la transacción se confirma. */
  private static final class PendingMail {
    private @Nullable OutgoingToken verification;
    private @Nullable OutgoingToken passwordReset;

    void send(AccountMailer mailer) {
      if (verification != null) {
        mailer.sendEmailVerification(
            verification.to(),
            verification.name(),
            verification.rawToken(),
            verification.expiresAt());
      }
      if (passwordReset != null) {
        mailer.sendPasswordReset(
            passwordReset.to(),
            passwordReset.name(),
            passwordReset.rawToken(),
            passwordReset.expiresAt());
      }
    }
  }
}
