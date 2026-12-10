package mx.saferoute.application.port;

import java.util.Optional;

/**
 * Verifica un ID token de Google: firma con las claves públicas de Google, emisor, audiencia (el
 * client ID de SafeRoute) y vigencia. Un token inválido devuelve vacío.
 */
public interface GoogleIdentityVerifier {

  Optional<GoogleIdentity> verify(String idToken);
}
