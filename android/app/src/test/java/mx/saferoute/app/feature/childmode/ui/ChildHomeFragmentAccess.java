package mx.saferoute.app.feature.childmode.ui;

import mx.saferoute.app.feature.childmode.data.PermissionGuide;

/** Acceso de prueba a los textos de ayuda del asistente de permisos. */
public final class ChildHomeFragmentAccess {

  private ChildHomeFragmentAccess() {}

  public static int hint(PermissionGuide.Step step) {
    return ChildHomeFragment.hint(step);
  }

  public static int hintWhenComplete() {
    return ChildHomeFragment.hint(null);
  }
}
