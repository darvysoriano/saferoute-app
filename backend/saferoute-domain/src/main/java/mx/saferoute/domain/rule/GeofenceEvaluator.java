package mx.saferoute.domain.rule;

import mx.saferoute.domain.common.GeoPoint;
import mx.saferoute.domain.common.LocationFix;

/**
 * Cálculo de distancias y clasificación de lecturas respecto de una geocerca circular (ETS §1.4).
 *
 * <p>Función pura: no depende del reloj ni de infraestructura. Las constantes coinciden con las que
 * el backend entrega al dispositivo en {@code GET /device/geofences}.
 */
public final class GeofenceEvaluator {

  /** Radio medio de la Tierra (IUGG), en metros. */
  public static final double EARTH_MEAN_RADIUS_METERS = 6_371_008.8;

  /** Precisión horizontal a partir de la cual una lectura no se usa para decidir. */
  public static final double MAX_ACCEPTED_ACCURACY_METERS = 150.0;

  /** Margen máximo que la precisión puede sumar al radio para considerar al menor dentro. */
  public static final double MAX_ACCURACY_MARGIN_METERS = 50.0;

  /** Distancia adicional al radio que debe superarse para considerar una salida. */
  public static final double DEPARTURE_HYSTERESIS_METERS = 50.0;

  private GeofenceEvaluator() {}

  /** Distancia del círculo máximo entre dos puntos, en metros, con la fórmula de Haversine. */
  public static double distanceMeters(GeoPoint from, GeoPoint to) {
    double fromLatitude = Math.toRadians(from.latitude());
    double toLatitude = Math.toRadians(to.latitude());
    double deltaLatitude = toLatitude - fromLatitude;
    double deltaLongitude = Math.toRadians(to.longitude() - from.longitude());

    double sinHalfDeltaLatitude = Math.sin(deltaLatitude / 2.0);
    double sinHalfDeltaLongitude = Math.sin(deltaLongitude / 2.0);
    double haversine =
        sinHalfDeltaLatitude * sinHalfDeltaLatitude
            + Math.cos(fromLatitude)
                * Math.cos(toLatitude)
                * sinHalfDeltaLongitude
                * sinHalfDeltaLongitude;

    // Acota errores de redondeo para que sqrt(1 - h) nunca reciba un negativo.
    double boundedHaversine = Math.min(1.0, Math.max(0.0, haversine));
    double centralAngle =
        2.0 * Math.atan2(Math.sqrt(boundedHaversine), Math.sqrt(1.0 - boundedHaversine));
    return EARTH_MEAN_RADIUS_METERS * centralAngle;
  }

  /** Clasifica una lectura respecto de la geocerca de centro {@code center} y radio dado. */
  public static GeofencePosition classify(GeoPoint center, int radiusMeters, LocationFix fix) {
    double accuracy = fix.accuracyMeters();
    if (accuracy > MAX_ACCEPTED_ACCURACY_METERS) {
      return GeofencePosition.INSUFFICIENT_ACCURACY;
    }

    double distance = distanceMeters(center, fix.point());
    if (distance <= radiusMeters + Math.min(accuracy, MAX_ACCURACY_MARGIN_METERS)) {
      return GeofencePosition.INSIDE;
    }
    if (distance - accuracy > radiusMeters + DEPARTURE_HYSTERESIS_METERS) {
      return GeofencePosition.OUTSIDE;
    }
    return GeofencePosition.AMBIGUOUS;
  }
}
