package mx.saferoute.app.core.account;

/** Registro del token FCM al iniciar y cerrar sesión (SDD §10.5); lo implementa PushTokenRegistrar. */
public interface PushRegistration {

  void onSignedIn();

  void onSignedOut();

  PushRegistration NONE =
      new PushRegistration() {
        @Override
        public void onSignedIn() {}

        @Override
        public void onSignedOut() {}
      };
}
