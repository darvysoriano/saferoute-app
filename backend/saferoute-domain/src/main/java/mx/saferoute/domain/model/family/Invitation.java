package mx.saferoute.domain.model.family;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import mx.saferoute.domain.model.guardian.Email;
import mx.saferoute.domain.model.guardian.GuardianId;
import org.jspecify.annotations.Nullable;

/** Invitación a un tutor secundario, válida 7 días (RF-011). Entidad del agregado FamilyGroup. */
public final class Invitation {

  public static final Duration VALIDITY = Duration.ofDays(7);

  private final InvitationId id;
  private final String tokenHash;
  private final @Nullable Email email;
  private final @Nullable GuardianId invitedBy;
  private final Instant expiresAt;
  private @Nullable Instant acceptedAt;
  private @Nullable GuardianId acceptedBy;

  Invitation(
      InvitationId id,
      String tokenHash,
      @Nullable Email email,
      @Nullable GuardianId invitedBy,
      Instant expiresAt,
      @Nullable Instant acceptedAt,
      @Nullable GuardianId acceptedBy) {
    this.id = Objects.requireNonNull(id, "id");
    this.tokenHash = Objects.requireNonNull(tokenHash, "tokenHash");
    this.email = email;
    this.invitedBy = invitedBy;
    this.expiresAt = Objects.requireNonNull(expiresAt, "expiresAt");
    this.acceptedAt = acceptedAt;
    this.acceptedBy = acceptedBy;
  }

  /** Reconstruye la invitación desde persistencia. */
  public static Invitation rehydrate(
      InvitationId id,
      String tokenHash,
      @Nullable Email email,
      @Nullable GuardianId invitedBy,
      Instant expiresAt,
      @Nullable Instant acceptedAt,
      @Nullable GuardianId acceptedBy) {
    return new Invitation(id, tokenHash, email, invitedBy, expiresAt, acceptedAt, acceptedBy);
  }

  boolean isUsableAt(Instant now) {
    return acceptedAt == null && now.isBefore(expiresAt);
  }

  void accept(GuardianId guardianId, Instant now) {
    acceptedAt = now;
    acceptedBy = guardianId;
  }

  public InvitationId id() {
    return id;
  }

  public String tokenHash() {
    return tokenHash;
  }

  public Optional<Email> email() {
    return Optional.ofNullable(email);
  }

  public Optional<GuardianId> invitedBy() {
    return Optional.ofNullable(invitedBy);
  }

  public Instant expiresAt() {
    return expiresAt;
  }

  public Optional<Instant> acceptedAt() {
    return Optional.ofNullable(acceptedAt);
  }

  public Optional<GuardianId> acceptedBy() {
    return Optional.ofNullable(acceptedBy);
  }
}
