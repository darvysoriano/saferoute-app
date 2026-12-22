package mx.saferoute.application.service;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;
import mx.saferoute.application.dto.AccessToken;
import mx.saferoute.application.dto.ChildView;
import mx.saferoute.application.dto.CreateChildCommand;
import mx.saferoute.application.dto.DeviceCredentials;
import mx.saferoute.application.dto.IssuedPairingCode;
import mx.saferoute.application.dto.PairDeviceCommand;
import mx.saferoute.application.dto.TokenPair;
import mx.saferoute.application.dto.UpdateChildCommand;
import mx.saferoute.application.port.ChildRepository;
import mx.saferoute.application.port.DataErasureScheduler;
import mx.saferoute.application.port.DeviceRepository;
import mx.saferoute.application.port.DomainEventPublisher;
import mx.saferoute.application.port.FamilyGroupRepository;
import mx.saferoute.application.port.GeofenceSyncStore;
import mx.saferoute.application.port.GuardianRepository;
import mx.saferoute.application.port.OpaqueTokenGenerator;
import mx.saferoute.application.port.PairingAttemptLimiter;
import mx.saferoute.application.port.PairingCodeGenerator;
import mx.saferoute.application.port.PrincipalType;
import mx.saferoute.application.port.PrivacyNoticeRepository;
import mx.saferoute.application.port.QrCodeRenderer;
import mx.saferoute.application.port.RefreshToken;
import mx.saferoute.application.port.RefreshTokenStore;
import mx.saferoute.application.port.TokenService;
import mx.saferoute.application.port.UnitOfWork;
import mx.saferoute.domain.common.DisplayName;
import mx.saferoute.domain.common.DomainEvent;
import mx.saferoute.domain.common.Result;
import mx.saferoute.domain.common.UuidV7;
import mx.saferoute.domain.error.Errors;
import mx.saferoute.domain.model.child.BirthYear;
import mx.saferoute.domain.model.child.Child;
import mx.saferoute.domain.model.child.ChildId;
import mx.saferoute.domain.model.child.PairingCode;
import mx.saferoute.domain.model.device.Device;
import mx.saferoute.domain.model.device.DeviceId;
import mx.saferoute.domain.model.device.DeviceInfo;
import mx.saferoute.domain.model.family.FamilyGroup;
import mx.saferoute.domain.model.family.FamilyGroupId;
import mx.saferoute.domain.model.guardian.ConsentScope;
import mx.saferoute.domain.model.guardian.Guardian;
import mx.saferoute.domain.model.guardian.GuardianId;
import mx.saferoute.domain.rule.DevicePairingService;
import mx.saferoute.domain.rule.PairingOutcome;
import org.jspecify.annotations.Nullable;

/**
 * Casos de uso de los menores y de su dispositivo (SDD §7.5): perfil (RF-014), código de
 * vinculación con QR (RF-015), un solo dispositivo activo por menor (RF-016) y desvinculación
 * (RF-019).
 *
 * <p>Las operaciones del tutor aplican la política GuardianOfFamily ({@code FAM-004}); la baja, la
 * política FamilyOwner ({@code FAM-003}). El canje del código lo hace el dispositivo del menor, que
 * no tiene cuenta: el código es su credencial. Los eventos de dominio se publican después de
 * confirmar la transacción.
 */
public final class ChildService {

  private static final Pattern PAIRING_CODE = Pattern.compile("^\\d{6}$");
  private static final int MAX_CODE_GENERATION_ATTEMPTS = 10;

  private final FamilyGroupRepository familyGroups;
  private final GuardianRepository guardians;
  private final ChildRepository children;
  private final DeviceRepository devices;
  private final PrivacyNoticeRepository privacyNotices;
  private final RefreshTokenStore refreshTokens;
  private final TokenService tokenService;
  private final OpaqueTokenGenerator opaqueTokens;
  private final PairingCodeGenerator pairingCodes;
  private final QrCodeRenderer qrRenderer;
  private final PairingAttemptLimiter attemptLimiter;
  private final DataErasureScheduler erasureScheduler;
  private final GeofenceSyncStore syncStore;
  private final DomainEventPublisher eventPublisher;
  private final UnitOfWork unitOfWork;
  private final Clock clock;
  private final ChildSettings settings;

  public ChildService(
      FamilyGroupRepository familyGroups,
      GuardianRepository guardians,
      ChildRepository children,
      DeviceRepository devices,
      PrivacyNoticeRepository privacyNotices,
      RefreshTokenStore refreshTokens,
      TokenService tokenService,
      OpaqueTokenGenerator opaqueTokens,
      PairingCodeGenerator pairingCodes,
      QrCodeRenderer qrRenderer,
      PairingAttemptLimiter attemptLimiter,
      DataErasureScheduler erasureScheduler,
      GeofenceSyncStore syncStore,
      DomainEventPublisher eventPublisher,
      UnitOfWork unitOfWork,
      Clock clock,
      ChildSettings settings) {
    this.familyGroups = Objects.requireNonNull(familyGroups, "familyGroups");
    this.guardians = Objects.requireNonNull(guardians, "guardians");
    this.children = Objects.requireNonNull(children, "children");
    this.devices = Objects.requireNonNull(devices, "devices");
    this.privacyNotices = Objects.requireNonNull(privacyNotices, "privacyNotices");
    this.refreshTokens = Objects.requireNonNull(refreshTokens, "refreshTokens");
    this.tokenService = Objects.requireNonNull(tokenService, "tokenService");
    this.opaqueTokens = Objects.requireNonNull(opaqueTokens, "opaqueTokens");
    this.pairingCodes = Objects.requireNonNull(pairingCodes, "pairingCodes");
    this.qrRenderer = Objects.requireNonNull(qrRenderer, "qrRenderer");
    this.attemptLimiter = Objects.requireNonNull(attemptLimiter, "attemptLimiter");
    this.erasureScheduler = Objects.requireNonNull(erasureScheduler, "erasureScheduler");
    this.syncStore = Objects.requireNonNull(syncStore, "syncStore");
    this.eventPublisher = Objects.requireNonNull(eventPublisher, "eventPublisher");
    this.unitOfWork = Objects.requireNonNull(unitOfWork, "unitOfWork");
    this.clock = Objects.requireNonNull(clock, "clock");
    this.settings = Objects.requireNonNull(settings, "settings");
  }

  // -------------------------------------------------------------------------------------------
  // RF-014: perfil del menor
  // -------------------------------------------------------------------------------------------

  public Result<List<ChildView>> listChildren(GuardianId guardianId, FamilyGroupId familyGroupId) {
    return unitOfWork.inTransaction(() ->
        memberGroup(guardianId, familyGroupId)
            .map(group ->
                children.findByFamilyGroup(familyGroupId).stream()
                    .map(ChildService::view)
                    .toList()));
  }

  /**
   * Da de alta un menor. Exige correo verificado ({@code AUT-002}, RF-003) y el consentimiento
   * {@code child_location} de la versión vigente del aviso de privacidad ({@code PRV-001}, RF-060).
   */
  public Result<ChildView> createChild(
      GuardianId guardianId, FamilyGroupId familyGroupId, CreateChildCommand command) {
    Result<DisplayName> displayName = DisplayName.of(command.displayName());
    if (displayName.isFailure()) {
      return Result.failure(displayName.error());
    }
    Result<Optional<BirthYear>> birthYear = birthYear(command.birthYear());
    if (birthYear.isFailure()) {
      return Result.failure(birthYear.error());
    }
    List<DomainEvent> events = new ArrayList<>();
    Result<ChildView> result =
        unitOfWork.inTransaction(() -> {
          Instant now = clock.instant();
          Result<FamilyGroup> group = memberGroup(guardianId, familyGroupId);
          if (group.isFailure()) {
            return Result.failure(group.error());
          }
          Result<Void> canRegister = requireChildRegistrationAllowed(guardianId, now);
          if (canRegister.isFailure()) {
            return Result.failure(canRegister.error());
          }
          Child child =
              Child.register(
                  familyGroupId,
                  displayName.orElseThrow(),
                  birthYear.orElseThrow().orElse(null),
                  now);
          children.save(child);
          events.addAll(child.pullDomainEvents());
          return Result.success(view(child));
        });
    afterCommit(result, events);
    return result;
  }

  public Result<ChildView> getChild(GuardianId guardianId, ChildId childId) {
    return unitOfWork.inTransaction(
        () -> accessibleChild(guardianId, childId).map(access -> view(access.child())));
  }

  /** Edita el perfil del menor (política GuardianOfFamily). La foto no se cambia aquí. */
  public Result<ChildView> updateChild(
      GuardianId guardianId, ChildId childId, UpdateChildCommand command) {
    if (command.isBirthYearCleared() && command.birthYear() != null) {
      return Result.failure(
          Errors.Validation.INVALID_INPUT.withDescription(
              "No se puede indicar un año de nacimiento y borrarlo a la vez"));
    }
    DisplayName newName = null;
    if (command.displayName() != null) {
      Result<DisplayName> parsed = DisplayName.of(command.displayName());
      if (parsed.isFailure()) {
        return Result.failure(parsed.error());
      }
      newName = parsed.orElseThrow();
    }
    Result<Optional<BirthYear>> newBirthYear = birthYear(command.birthYear());
    if (newBirthYear.isFailure()) {
      return Result.failure(newBirthYear.error());
    }
    DisplayName optionalName = newName;
    return unitOfWork.inTransaction(() -> {
      Result<ChildAccess> access = accessibleChild(guardianId, childId);
      if (access.isFailure()) {
        return Result.failure(access.error());
      }
      Child child = access.orElseThrow().child();
      BirthYear birthYear =
          command.isBirthYearCleared()
              ? null
              : newBirthYear.orElseThrow().or(child::birthYear).orElse(null);
      child.updateProfile(
          optionalName == null ? child.displayName() : optionalName,
          birthYear,
          child.photoUrl().orElse(null));
      children.save(child);
      return Result.success(view(child));
    });
  }

  /**
   * Da de baja al menor (política FamilyOwner, RF-014). En la misma transacción el menor deja de
   * ser visible, sus códigos dejan de ser canjeables, se desvincula su dispositivo con sus tokens y
   * se programa el borrado físico de sus datos (RF-063, SDD §4.12).
   */
  public Result<Void> removeChild(GuardianId guardianId, ChildId childId) {
    List<DomainEvent> events = new ArrayList<>();
    Result<Void> result =
        unitOfWork.inTransaction(() -> {
          Instant now = clock.instant();
          Result<ChildAccess> access = accessibleChild(guardianId, childId);
          if (access.isFailure()) {
            return Result.failure(access.error());
          }
          Result<Void> owner = access.orElseThrow().group().requireOwner(guardianId);
          if (owner.isFailure()) {
            return owner;
          }
          Child child = access.orElseThrow().child();
          child.requestRemoval(now);
          children.save(child);
          unpairActiveDevice(childId, now, events);
          erasureScheduler.scheduleChildErasure(childId, now);
          events.addAll(child.pullDomainEvents());
          return Result.ok();
        });
    afterCommit(result, events);
    return result;
  }

  // -------------------------------------------------------------------------------------------
  // RF-015: código de vinculación y QR
  // -------------------------------------------------------------------------------------------

  /**
   * Emite un código de 6 dígitos de un solo uso, válido 15 minutos, con su QR. Emitirlo invalida el
   * código anterior del menor: solo hay uno vigente. Cualquier tutor del grupo puede emitirlo.
   */
  public Result<IssuedPairingCode> issuePairingCode(GuardianId guardianId, ChildId childId) {
    List<DomainEvent> events = new ArrayList<>();
    Result<IssuedPairingCode> result =
        unitOfWork.inTransaction(() -> {
          Result<ChildAccess> access = accessibleChild(guardianId, childId);
          if (access.isFailure()) {
            return Result.failure(access.error());
          }
          String rawCode = uniquePairingCode();
          Child child = access.orElseThrow().child();
          PairingCode code =
              child.issuePairingCode(opaqueTokens.hash(rawCode), guardianId, clock.instant());
          children.save(child);
          events.addAll(child.pullDomainEvents());
          String qrContent = settings.qrContentBase() + rawCode;
          return Result.success(
              new IssuedPairingCode(
                  rawCode, code.expiresAt(), qrContent, qrRenderer.toPngDataUri(qrContent)));
        });
    afterCommit(result, events);
    return result;
  }

  // -------------------------------------------------------------------------------------------
  // RF-015, RF-016: canje del código desde el dispositivo del menor
  // -------------------------------------------------------------------------------------------

  /**
   * Vincula el dispositivo que presenta el código y le entrega sus credenciales. Si el menor ya
   * tenía un dispositivo activo, ese queda desvinculado y sus tokens revocados: un solo dispositivo
   * por menor (RF-016). Un código inválido, usado o vencido responde {@code DEV-001}; tras el
   * límite de canjes fallidos del cliente, {@code DEV-003}; sin Google Play Services, {@code
   * DEV-004} sin consumir el código.
   */
  public Result<DeviceCredentials> pairDevice(PairDeviceCommand command) {
    Instant start = clock.instant();
    if (attemptLimiter.isBlocked(command.clientKey(), start)) {
      return Result.failure(Errors.Device.TOO_MANY_PAIRING_ATTEMPTS);
    }
    if (command.pairingCode() == null || !PAIRING_CODE.matcher(command.pairingCode()).matches()) {
      attemptLimiter.recordFailure(command.clientKey(), start);
      return Result.failure(Errors.Device.INVALID_PAIRING_CODE);
    }
    Result<DeviceInfo> deviceInfo = deviceInfo(command);
    if (deviceInfo.isFailure()) {
      return Result.failure(deviceInfo.error());
    }
    String codeHash = opaqueTokens.hash(command.pairingCode());
    List<DomainEvent> events = new ArrayList<>();
    Result<DeviceCredentials> result =
        unitOfWork.inTransaction(() -> {
          Instant now = clock.instant();
          Optional<Child> child = children.findByRedeemablePairingCodeHashForUpdate(codeHash);
          if (child.isEmpty()) {
            return Result.failure(Errors.Device.INVALID_PAIRING_CODE);
          }
          Result<PairingOutcome> outcome =
              DevicePairingService.pair(
                  child.get(),
                  devices.findActiveByChild(child.get().id()).orElse(null),
                  codeHash,
                  deviceInfo.orElseThrow(),
                  blankToNull(command.pushToken()),
                  command.hasGooglePlayServices(),
                  now);
          if (outcome.isFailure()) {
            return Result.failure(outcome.error());
          }
          children.save(child.get());
          Optional<Device> replaced = outcome.orElseThrow().replaced();
          if (replaced.isPresent()) {
            devices.save(replaced.get());
            refreshTokens.revokeAllForPrincipal(
                PrincipalType.DEVICE, replaced.get().id().value(), now);
            events.addAll(replaced.get().pullDomainEvents());
          }
          Device paired = outcome.orElseThrow().pairedDevice();
          devices.save(paired);
          events.addAll(child.get().pullDomainEvents());
          events.addAll(paired.pullDomainEvents());
          return Result.success(credentials(child.get(), paired, now));
        });
    if (result.isFailure()) {
      if (result.error().equals(Errors.Device.INVALID_PAIRING_CODE)) {
        attemptLimiter.recordFailure(command.clientKey(), start);
      }
    } else {
      attemptLimiter.reset(command.clientKey());
    }
    afterCommit(result, events);
    return result;
  }

  // -------------------------------------------------------------------------------------------
  // RF-019: desvinculación
  // -------------------------------------------------------------------------------------------

  /**
   * Cualquier tutor del grupo desvincula el dispositivo del menor y se revocan sus tokens; su
   * siguiente renovación de credenciales falla. Sin dispositivo activo no hace nada (idempotente).
   */
  public Result<Void> unpairDevice(GuardianId guardianId, ChildId childId) {
    List<DomainEvent> events = new ArrayList<>();
    Result<Void> result =
        unitOfWork.inTransaction(() -> {
          Result<ChildAccess> access = accessibleChild(guardianId, childId);
          if (access.isFailure()) {
            return Result.failure(access.error());
          }
          unpairActiveDevice(childId, clock.instant(), events);
          return Result.ok();
        });
    afterCommit(result, events);
    return result;
  }

  // -------------------------------------------------------------------------------------------
  // Auxiliares
  // -------------------------------------------------------------------------------------------

  private void unpairActiveDevice(ChildId childId, Instant now, List<DomainEvent> events) {
    Optional<Device> device = devices.findActiveByChild(childId);
    if (device.isEmpty()) {
      return;
    }
    device.get().unpair(now);
    devices.save(device.get());
    refreshTokens.revokeAllForPrincipal(PrincipalType.DEVICE, device.get().id().value(), now);
    events.addAll(device.get().pullDomainEvents());
  }

  /** Código que no coincide con otro vigente; con un millón de valores, los choques son raros. */
  private String uniquePairingCode() {
    for (int attempt = 0; attempt < MAX_CODE_GENERATION_ATTEMPTS; attempt++) {
      String candidate = pairingCodes.generate();
      if (!children.isPairingCodeHashInUse(opaqueTokens.hash(candidate))) {
        return candidate;
      }
    }
    throw new IllegalStateException("No se encontró un código de vinculación libre");
  }

  /**
   * Rota el token de refresco del dispositivo y emite un token de acceso nuevo (SDD §4.8). Sin esta
   * renovación, el dispositivo dejaría de autenticarse a los 15 minutos de vincularse. Reutilizar
   * un token rotado revoca toda su familia (AUT-003); un dispositivo desvinculado recibe AUT-001.
   */
  public Result<TokenPair> refreshDeviceTokens(String rawRefreshToken) {
    String tokenHash = opaqueTokens.hash(rawRefreshToken);
    return unitOfWork.inTransaction(() -> {
      Instant now = clock.instant();
      Optional<RefreshToken> found = refreshTokens.findByHash(tokenHash);
      if (found.isEmpty() || found.get().principalType() != PrincipalType.DEVICE) {
        return Result.failure(Errors.Auth.INVALID_CREDENTIALS);
      }
      RefreshToken current = found.get();
      if (current.isConsumed()) {
        refreshTokens.revokeFamily(current.familyId(), now);
        return Result.failure(Errors.Auth.REFRESH_TOKEN_REUSED);
      }
      DeviceId deviceId = new DeviceId(current.principalId());
      boolean isActive = devices.findById(deviceId).map(Device::isActive).orElse(false);
      if (current.isExpiredAt(now) || !isActive) {
        refreshTokens.revokeFamily(current.familyId(), now);
        return Result.failure(Errors.Auth.INVALID_CREDENTIALS);
      }
      String rawNext = opaqueTokens.generate();
      UUID nextId = UuidV7.next();
      refreshTokens.save(
          new RefreshToken(
              nextId,
              PrincipalType.DEVICE,
              deviceId.value(),
              opaqueTokens.hash(rawNext),
              current.familyId(),
              current.authenticatedAt(),
              null,
              null,
              null));
      refreshTokens.markReplaced(current.refreshTokenId(), nextId, now);
      AccessToken access =
          tokenService.issueAccessToken(
              PrincipalType.DEVICE, deviceId.value(), current.authenticatedAt(), now);
      return Result.success(
          new TokenPair(access, rawNext, now.plus(java.time.Duration.ofDays(3650))));
    });
  }

  private DeviceCredentials credentials(Child child, Device device, Instant now) {
    String rawRefreshToken = opaqueTokens.generate();
    // El token de refresco del dispositivo no vence por inactividad (expiresAt nulo, SDD §4.8).
    refreshTokens.save(
        new RefreshToken(
            UuidV7.next(),
            PrincipalType.DEVICE,
            device.id().value(),
            opaqueTokens.hash(rawRefreshToken),
            UuidV7.next(),
            now,
            null,
            null,
            null));
    return new DeviceCredentials(
        device.id(),
        child.id(),
        child.displayName(),
        tokenService.issueAccessToken(PrincipalType.DEVICE, device.id().value(), now, now),
        rawRefreshToken,
        syncStore.currentChildVersion(child.id()));
  }

  private static Result<DeviceInfo> deviceInfo(PairDeviceCommand command) {
    String[] values = {
      command.manufacturer(), command.model(), command.osVersion(), command.appVersion()
    };
    for (String value : values) {
      if (value == null || value.isBlank() || value.strip().length() > DeviceInfo.MAX_LENGTH) {
        return Result.failure(
            Errors.Validation.INVALID_INPUT.withDescription(
                "Los datos del dispositivo deben tener entre 1 y "
                    + DeviceInfo.MAX_LENGTH
                    + " caracteres"));
      }
    }
    return Result.success(
        new DeviceInfo(
            command.manufacturer().strip(),
            command.model().strip(),
            command.osVersion().strip(),
            command.appVersion().strip()));
  }

  private static @Nullable String blankToNull(@Nullable String value) {
    return value == null || value.isBlank() ? null : value;
  }

  /** Grupo existente ({@code FAM-001}) del que el tutor es miembro activo ({@code FAM-004}). */
  private Result<FamilyGroup> memberGroup(GuardianId guardianId, FamilyGroupId familyGroupId) {
    Optional<FamilyGroup> group = familyGroups.findById(familyGroupId);
    if (group.isEmpty()) {
      return Result.failure(Errors.Family.NOT_FOUND);
    }
    return group.get().requireMember(guardianId).map(ignored -> group.get());
  }

  /** Menor activo ({@code CHD-001}) de un grupo del que el tutor es miembro ({@code FAM-004}). */
  private Result<ChildAccess> accessibleChild(GuardianId guardianId, ChildId childId) {
    Optional<Child> child = children.findById(childId);
    if (child.isEmpty()) {
      return Result.failure(Errors.Child.NOT_FOUND);
    }
    Optional<FamilyGroup> group = familyGroups.findById(child.get().familyGroupId());
    if (group.isEmpty()) {
      return Result.failure(Errors.Child.NOT_FOUND);
    }
    return group
        .get()
        .requireMember(guardianId)
        .map(ignored -> new ChildAccess(child.get(), group.get()));
  }

  private Result<Void> requireChildRegistrationAllowed(GuardianId guardianId, Instant now) {
    Optional<Guardian> guardian = guardians.findById(guardianId);
    if (guardian.isEmpty()) {
      return Result.failure(Errors.Auth.INVALID_CREDENTIALS);
    }
    Result<Void> verified = guardian.get().requireVerifiedEmail();
    if (verified.isFailure()) {
      return verified;
    }
    Optional<String> noticeVersion = privacyNotices.findCurrentVersion(now);
    if (noticeVersion.isEmpty()) {
      return Result.failure(Errors.Privacy.CONSENT_REQUIRED);
    }
    return guardian.get().requireConsent(ConsentScope.CHILD_LOCATION, noticeVersion.get());
  }

  private static Result<Optional<BirthYear>> birthYear(@Nullable Integer value) {
    return value == null ? Result.success(Optional.empty()) : BirthYear.of(value).map(Optional::of);
  }

  static ChildView view(Child child) {
    return new ChildView(
        child.id(),
        child.familyGroupId(),
        child.displayName(),
        child.birthYear().orElse(null),
        child.photoUrl().orElse(null));
  }

  private void afterCommit(Result<?> result, List<DomainEvent> events) {
    if (result.isSuccess() && !events.isEmpty()) {
      eventPublisher.publish(List.copyOf(events));
    }
  }

  private record ChildAccess(Child child, FamilyGroup group) {}
}
