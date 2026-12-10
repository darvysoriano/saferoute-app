package mx.saferoute.app.feature.childmode.data;

import android.location.Location;

/** Acceso de prueba a la conversión de FusedLocationSource (paquete del adaptador). */
public final class FusedLocationSourceAccess {

  private FusedLocationSourceAccess() {}

  public static LocationReading toReading(Location location) {
    return FusedLocationSource.toReading(location);
  }
}
