package mx.saferoute.app.core.auth;

import org.jspecify.annotations.Nullable;

/**
 * Grupo familiar activo del tutor. Lo implementará SessionManager tras el inicio de sesión (RF-010);
 * sin grupo, el panel y el historial muestran el estado vacío.
 */
public interface CurrentFamilyGroup {

  @Nullable String familyGroupId();
}
