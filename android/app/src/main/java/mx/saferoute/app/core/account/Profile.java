package mx.saferoute.app.core.account;

import java.util.List;
import org.jspecify.annotations.Nullable;

/** Perfil del tutor (GET /me); {@code pendingConsents}: terms, child_location (RF-061). */
public record Profile(
    String guardianId,
    String email,
    String displayName,
    boolean isEmailVerified,
    @Nullable String noticeVersion,
    List<String> pendingConsents) {

  public static final String CHILD_LOCATION = "child_location";
  public static final String TERMS = "terms";

  /** Falta aceptar el aviso vigente: la app lo pide antes de continuar (RF-061). */
  public boolean needsConsent() {
    return !pendingConsents.isEmpty();
  }
}
