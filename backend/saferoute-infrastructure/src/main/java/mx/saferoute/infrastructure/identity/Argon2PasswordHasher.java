package mx.saferoute.infrastructure.identity;

import mx.saferoute.application.port.PasswordHasher;
import org.springframework.security.crypto.argon2.Argon2PasswordEncoder;

/** Contraseñas con Argon2id (RNF-SEG-05), con los parámetros recomendados por Spring Security. */
public final class Argon2PasswordHasher implements PasswordHasher {

  private final Argon2PasswordEncoder encoder =
      Argon2PasswordEncoder.defaultsForSpringSecurity_v5_8();

  @Override
  public String hash(String rawPassword) {
    return encoder.encode(rawPassword);
  }

  @Override
  public boolean matches(String rawPassword, String passwordHash) {
    return encoder.matches(rawPassword, passwordHash);
  }
}
