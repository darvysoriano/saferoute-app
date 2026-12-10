package mx.saferoute.application.service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;
import mx.saferoute.application.dto.AccessToken;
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
import mx.saferoute.application.port.RefreshToken;
import mx.saferoute.application.port.RefreshTokenStore;
import mx.saferoute.application.port.TokenService;
import mx.saferoute.application.port.UnitOfWork;
import mx.saferoute.domain.common.DisplayName;
import mx.saferoute.domain.common.DomainEvent;
import mx.saferoute.domain.model.family.FamilyGroup;
import mx.saferoute.domain.model.family.FamilyGroupId;
import mx.saferoute.domain.model.guardian.Email;
import mx.saferoute.domain.model.guardian.Guardian;
import mx.saferoute.domain.model.guardian.GuardianId;

/** Dobles en memoria de los puertos de AccountService. */
final class AccountServiceFakes {

  static final String NOTICE_VERSION = "2026-10";

  final MutableClock clock = new MutableClock(Instant.parse("2026-11-09T12:00:00Z"));
  final InMemoryGuardians guardians = new InMemoryGuardians();
  final InMemoryFamilyGroups familyGroups = new InMemoryFamilyGroups();
  final InMemoryExternalLogins externalLogins = new InMemoryExternalLogins();
  final InMemoryAccountTokens accountTokens = new InMemoryAccountTokens();
  final InMemoryRefreshTokens refreshTokens = new InMemoryRefreshTokens();
  final StubGoogleVerifier google = new StubGoogleVerifier();
  final RecordingMailer mailer = new RecordingMailer();
  final RecordingPublisher publisher = new RecordingPublisher();
  final SequentialTokens tokens = new SequentialTokens();
  final RecordingTokenService tokenService = new RecordingTokenService();

  AccountService service() {
    return new AccountService(
        guardians,
        familyGroups,
        externalLogins,
        now -> Optional.of(NOTICE_VERSION),
        accountTokens,
        refreshTokens,
        new PrefixPasswordHasher(),
        tokens,
        tokenService,
        google,
        mailer,
        publisher,
        new DirectUnitOfWork(),
        clock,
        AccountSettings.defaults());
  }

  static final class MutableClock extends Clock {
    private Instant now;

    MutableClock(Instant now) {
      this.now = now;
    }

    void advance(Duration duration) {
      now = now.plus(duration);
    }

    @Override
    public ZoneId getZone() {
      return ZoneOffset.UTC;
    }

    @Override
    public Clock withZone(ZoneId zone) {
      return this;
    }

    @Override
    public Instant instant() {
      return now;
    }
  }

  static final class DirectUnitOfWork implements UnitOfWork {
    @Override
    public <T> T inTransaction(Supplier<T> work) {
      return work.get();
    }
  }

  static final class InMemoryGuardians implements GuardianRepository {
    final Map<GuardianId, Guardian> byId = new HashMap<>();

    @Override
    public Optional<Guardian> findById(GuardianId guardianId) {
      return Optional.ofNullable(byId.get(guardianId));
    }

    @Override
    public Optional<Guardian> findByEmail(Email email) {
      return byId.values().stream().filter(g -> g.email().equals(email)).findFirst();
    }

    @Override
    public boolean existsByEmail(Email email) {
      return findByEmail(email).isPresent();
    }

    @Override
    public List<Guardian> findAllById(Collection<GuardianId> guardianIds) {
      return guardianIds.stream().map(byId::get).filter(Objects::nonNull).toList();
    }

    @Override
    public void save(Guardian guardian) {
      byId.put(guardian.id(), guardian);
    }
  }

  static final class InMemoryFamilyGroups implements FamilyGroupRepository {
    final Map<FamilyGroupId, FamilyGroup> byId = new LinkedHashMap<>();

    @Override
    public Optional<FamilyGroup> findById(FamilyGroupId familyGroupId) {
      return Optional.ofNullable(byId.get(familyGroupId));
    }

    @Override
    public List<FamilyGroup> findByActiveMember(GuardianId guardianId) {
      return byId.values().stream().filter(group -> group.isActiveMember(guardianId)).toList();
    }

    @Override
    public Optional<FamilyGroup> findByInvitationTokenHash(String tokenHash) {
      return byId.values().stream()
          .filter(group ->
              group.invitations().stream()
                  .anyMatch(invitation -> invitation.tokenHash().equals(tokenHash)))
          .findFirst();
    }

    @Override
    public void save(FamilyGroup familyGroup) {
      byId.put(familyGroup.id(), familyGroup);
    }
  }

  static final class InMemoryExternalLogins implements ExternalLoginRepository {
    final Map<String, GuardianId> links = new HashMap<>();

    @Override
    public Optional<GuardianId> findGuardianId(String provider, String subject) {
      return Optional.ofNullable(links.get(provider + ":" + subject));
    }

    @Override
    public void link(GuardianId guardianId, String provider, String subject) {
      links.put(provider + ":" + subject, guardianId);
    }
  }

  static final class InMemoryAccountTokens implements AccountTokenStore {
    final Map<UUID, AccountToken> byId = new HashMap<>();
    final List<UUID> invalidated = new ArrayList<>();

    @Override
    public void save(AccountToken token) {
      byId.put(token.accountTokenId(), token);
    }

    @Override
    public Optional<AccountToken> findByHash(AccountTokenPurpose purpose, String tokenHash) {
      return byId.values().stream()
          .filter(t -> t.purpose() == purpose && t.tokenHash().equals(tokenHash))
          .filter(t -> !invalidated.contains(t.accountTokenId()))
          .findFirst();
    }

    @Override
    public void markUsed(UUID accountTokenId, Instant usedAt) {
      AccountToken t = byId.get(accountTokenId);
      byId.put(
          accountTokenId,
          new AccountToken(
              t.accountTokenId(),
              t.guardianId(),
              t.purpose(),
              t.tokenHash(),
              t.expiresAt(),
              usedAt));
    }

    @Override
    public void invalidatePending(GuardianId guardianId, AccountTokenPurpose purpose) {
      byId.values().stream()
          .filter(t ->
              t.guardianId().equals(guardianId) && t.purpose() == purpose && t.usedAt() == null)
          .forEach(t -> invalidated.add(t.accountTokenId()));
    }
  }

  static final class InMemoryRefreshTokens implements RefreshTokenStore {
    final Map<UUID, RefreshToken> byId = new HashMap<>();

    @Override
    public void save(RefreshToken token) {
      byId.put(token.refreshTokenId(), token);
    }

    @Override
    public Optional<RefreshToken> findByHash(String tokenHash) {
      return byId.values().stream().filter(t -> t.tokenHash().equals(tokenHash)).findFirst();
    }

    @Override
    public void markReplaced(UUID refreshTokenId, UUID replacedByTokenId, Instant at) {
      RefreshToken t = byId.get(refreshTokenId);
      byId.put(refreshTokenId, copy(t, at, replacedByTokenId));
    }

    @Override
    public void revokeFamily(UUID familyId, Instant at) {
      byId.replaceAll((id, t) ->
          t.familyId().equals(familyId) && t.revokedAt() == null
              ? copy(t, at, t.replacedByTokenId())
              : t);
    }

    @Override
    public void revokeAllForPrincipal(PrincipalType principalType, UUID principalId, Instant at) {
      byId.replaceAll((id, t) ->
          t.principalType() == principalType
                  && t.principalId().equals(principalId)
                  && t.revokedAt() == null
              ? copy(t, at, t.replacedByTokenId())
              : t);
    }

    long activeCount(UUID principalId) {
      return byId.values().stream()
          .filter(t -> t.principalId().equals(principalId) && t.revokedAt() == null)
          .count();
    }

    private static RefreshToken copy(RefreshToken t, Instant revokedAt, UUID replacedBy) {
      return new RefreshToken(
          t.refreshTokenId(),
          t.principalType(),
          t.principalId(),
          t.tokenHash(),
          t.familyId(),
          t.authenticatedAt(),
          t.expiresAt(),
          revokedAt,
          replacedBy);
    }
  }

  /** Hash reconocible para las pruebas; el Argon2 real se prueba en infraestructura. */
  static final class PrefixPasswordHasher implements PasswordHasher {
    @Override
    public String hash(String rawPassword) {
      return "hashed:" + rawPassword;
    }

    @Override
    public boolean matches(String rawPassword, String passwordHash) {
      return passwordHash.equals("hashed:" + rawPassword);
    }
  }

  static final class SequentialTokens implements OpaqueTokenGenerator {
    private int counter;

    @Override
    public String generate() {
      return "token-" + ++counter;
    }

    @Override
    public String hash(String rawToken) {
      return "sha:" + rawToken;
    }
  }

  static final class RecordingTokenService implements TokenService {
    Instant lastAuthenticatedAt;

    @Override
    public AccessToken issueAccessToken(
        PrincipalType principalType, UUID principalId, Instant authenticatedAt, Instant now) {
      lastAuthenticatedAt = authenticatedAt;
      return new AccessToken("jwt-for-" + principalId, now.plus(Duration.ofMinutes(15)));
    }
  }

  static final class StubGoogleVerifier implements GoogleIdentityVerifier {
    final Map<String, GoogleIdentity> identities = new HashMap<>();

    @Override
    public Optional<GoogleIdentity> verify(String idToken) {
      return Optional.ofNullable(identities.get(idToken));
    }
  }

  record SentMail(String kind, Email to, String rawToken, Instant expiresAt) {}

  static final class RecordingMailer implements AccountMailer {
    final List<SentMail> sent = new ArrayList<>();

    @Override
    public void sendEmailVerification(
        Email to, DisplayName name, String rawToken, Instant expiresAt) {
      sent.add(new SentMail("verification", to, rawToken, expiresAt));
    }

    @Override
    public void sendPasswordReset(Email to, DisplayName name, String rawToken, Instant expiresAt) {
      sent.add(new SentMail("reset", to, rawToken, expiresAt));
    }

    SentMail last() {
      return sent.getLast();
    }
  }

  static final class RecordingPublisher implements DomainEventPublisher {
    final List<DomainEvent> published = new ArrayList<>();

    @Override
    public void publish(List<DomainEvent> events) {
      published.addAll(events);
    }
  }

  private AccountServiceFakes() {}

  static AccountServiceFakes create() {
    return new AccountServiceFakes();
  }
}
