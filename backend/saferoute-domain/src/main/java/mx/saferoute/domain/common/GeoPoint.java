package mx.saferoute.domain.common;

import mx.saferoute.domain.error.Errors;

/** Punto geográfico en grados decimales WGS84 (ETS §1.4.4). */
public record GeoPoint(double latitude, double longitude) {

  public GeoPoint {
    if (!isValidLatitude(latitude)) {
      throw new IllegalArgumentException("Latitud fuera de rango: " + latitude);
    }
    if (!isValidLongitude(longitude)) {
      throw new IllegalArgumentException("Longitud fuera de rango: " + longitude);
    }
  }

  /** Crea el punto a partir de datos de entrada, devolviendo VAL-001 si está fuera de rango. */
  public static Result<GeoPoint> of(double latitude, double longitude) {
    if (!isValidLatitude(latitude) || !isValidLongitude(longitude)) {
      return Result.failure(
          Errors.Validation.INVALID_INPUT.withDescription("Coordenadas fuera de rango"));
    }
    return Result.success(new GeoPoint(latitude, longitude));
  }

  private static boolean isValidLatitude(double latitude) {
    return !Double.isNaN(latitude) && latitude >= -90.0 && latitude <= 90.0;
  }

  private static boolean isValidLongitude(double longitude) {
    return !Double.isNaN(longitude) && longitude >= -180.0 && longitude <= 180.0;
  }
}
