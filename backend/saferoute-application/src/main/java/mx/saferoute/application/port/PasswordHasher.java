package mx.saferoute.application.port;

/** Derivación y comprobación de contraseñas (Argon2id, RNF-SEG-05). */
public interface PasswordHasher {

  String hash(String rawPassword);

  boolean matches(String rawPassword, String passwordHash);
}
