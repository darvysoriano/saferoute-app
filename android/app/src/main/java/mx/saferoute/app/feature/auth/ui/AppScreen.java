package mx.saferoute.app.feature.auth.ui;

/** Pantalla raíz del modo tutor según la sesión, los consentimientos y el grupo elegido. */
public enum AppScreen {
  LOADING,
  SIGN_IN,
  CONSENT,
  GROUP_PICKER,
  HOME,
  /** Modo menor: vinculación del teléfono (RF-015). */
  CHILD_PAIRING,
  /** Modo menor vinculado: aviso permanente y asistente de permisos (RF-017, RF-018). */
  CHILD_HOME
}
