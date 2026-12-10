package mx.saferoute.app.feature.auth.ui;

import java.util.regex.Pattern;

/** Reglas de los formularios de cuenta, iguales a las del servidor (RF-005, ETS §3.2.1). */
public final class CredentialRules {

  public static final int MIN_PASSWORD = 8;
  public static final int MAX_PASSWORD = 128;
  public static final int MAX_NAME = 50;

  private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

  private CredentialRules() {}

  public static boolean isValidEmail(String email) {
    String trimmed = email.trim();
    return trimmed.length() <= 500 && EMAIL.matcher(trimmed).matches();
  }

  /** RF-005: al menos 8 caracteres con letras y números. */
  public static boolean isValidPassword(String password) {
    return password.length() >= MIN_PASSWORD
        && password.length() <= MAX_PASSWORD
        && password.chars().anyMatch(Character::isLetter)
        && password.chars().anyMatch(Character::isDigit);
  }

  public static boolean isValidName(String name) {
    String trimmed = name.trim();
    return !trimmed.isEmpty() && trimmed.length() <= MAX_NAME;
  }
}
