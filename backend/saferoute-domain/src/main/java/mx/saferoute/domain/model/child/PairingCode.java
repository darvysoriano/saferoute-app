package mx.saferoute.domain.model.child;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import mx.saferoute.domain.common.UuidV7;
import org.jspecify.annotations.Nullable;

/**
 * Código de vinculación de un solo uso, vigente 15 minutos (RF-015). Solo se guarda su hash.
 * Entidad del agregado Child.
 */
public final class PairingCode {

  public static final Duration VALIDITY = Duration.ofMinutes(15);

  private final UUID pairingCodeId;
  private final String codeHash;
  private final Instant expiresAt;
  private @Nullable Instant redeemedAt;
  private boolean isActive;

  PairingCode(
      UUID pairingCodeId,
      String codeHash,
      Instant expiresAt,
      @Nullable Instant redeemedAt,
      boolean isActive) {
    this.pairingCodeId = Objects.requireNonNull(pairingCodeId, "pairingCodeId");
    this.codeHash = Objects.requireNonNull(codeHash, "codeHash");
    this.expiresAt = Objects.requireNonNull(expiresAt, "expiresAt");
    this.redeemedAt = redeemedAt;
    this.isActive = isActive;
  }

  static PairingCode issue(String codeHash, Instant now) {
    return new PairingCode(UuidV7.next(), codeHash, now.plus(VALIDITY), null, true);
  }

  /** Reconstruye el código desde persistencia. */
  public static PairingCode rehydrate(
      UUID pairingCodeId,
      String codeHash,
      Instant expiresAt,
      @Nullable Instant redeemedAt,
      boolean isActive) {
    return new PairingCode(pairingCodeId, codeHash, expiresAt, redeemedAt, isActive);
  }

  boolean isRedeemableAt(Instant now) {
    return isActive && redeemedAt == null && now.isBefore(expiresAt);
  }

  void redeem(Instant now) {
    redeemedAt = now;
    isActive = false;
  }

  void invalidate() {
    isActive = false;
  }

  public UUID pairingCodeId() {
    return pairingCodeId;
  }

  public String codeHash() {
    return codeHash;
  }

  public Instant expiresAt() {
    return expiresAt;
  }

  public Optional<Instant> redeemedAt() {
    return Optional.ofNullable(redeemedAt);
  }

  public boolean isActive() {
    return isActive;
  }
}
