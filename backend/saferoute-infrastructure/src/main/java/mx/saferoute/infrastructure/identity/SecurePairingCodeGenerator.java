package mx.saferoute.infrastructure.identity;

import java.security.SecureRandom;
import mx.saferoute.application.port.PairingCodeGenerator;

/** Códigos de 6 dígitos uniformes en 000000–999999 (RF-015). */
public final class SecurePairingCodeGenerator implements PairingCodeGenerator {

  private static final int BOUND = 1_000_000;

  private final SecureRandom random = new SecureRandom();

  @Override
  public String generate() {
    return String.format("%06d", random.nextInt(BOUND));
  }
}
