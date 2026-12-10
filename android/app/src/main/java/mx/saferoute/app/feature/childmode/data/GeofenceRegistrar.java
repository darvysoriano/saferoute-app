package mx.saferoute.app.feature.childmode.data;

import java.util.List;

/** Registro de geocercas en el sistema; aísla Google Play Services para las pruebas. */
public interface GeofenceRegistrar {

  /**
   * Reemplaza todas las geocercas. Bloqueante (se llama desde un worker). Devuelve falso si falta
   * el permiso de ubicación o el sistema las rechazó; la versión no se reporta como aplicada.
   */
  boolean replaceAll(List<GeofenceSpec> geofences);

  /** Quita todas las geocercas (desvinculación). */
  void clear();
}
