package mx.saferoute.domain.rule;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import java.time.Instant;
import mx.saferoute.domain.common.GeoPoint;
import mx.saferoute.domain.common.LocationFix;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class GeofenceEvaluatorTest {

  private static final GeoPoint SCHOOL = new GeoPoint(19.371234, -99.178456);
  private static final int RADIUS = 150;

  /** Un grado de latitud sobre la esfera de radio medio mide R·π/180 ≈ 111 195,08 m. */
  @Test
  void distanceMeters_unGradoDeLatitud_mideRadioPorPiEntre180() {
    double distance = GeofenceEvaluator.distanceMeters(new GeoPoint(0, 0), new GeoPoint(1, 0));

    assertThat(distance).isCloseTo(111_195.08, within(0.1));
  }

  @Test
  void distanceMeters_mismoPunto_esCero() {
    assertThat(GeofenceEvaluator.distanceMeters(SCHOOL, SCHOOL)).isZero();
  }

  @Test
  void distanceMeters_cruceDelAntimeridiano_usaElCaminoCorto() {
    double distance =
        GeofenceEvaluator.distanceMeters(new GeoPoint(0, 179.9995), new GeoPoint(0, -179.9995));

    assertThat(distance).isCloseTo(111.195, within(0.01));
  }

  @ParameterizedTest(name = "desplazamiento {0}°, precisión {1} m → {2}")
  @CsvSource({
    "0.0010, 10.0, INSIDE",
    "0.0016, 30.0, INSIDE",
    "0.0019, 20.0, AMBIGUOUS",
    "0.0030, 20.0, OUTSIDE",
    "0.0030, 140.0, AMBIGUOUS",
    "0.0010, 200.0, INSUFFICIENT_ACCURACY"
  })
  void classify_desplazamientoYPrecision_clasificaSegunLasBandas(
      double latitudeOffset, double accuracy, GeofencePosition expected) {
    GeoPoint point = new GeoPoint(SCHOOL.latitude() + latitudeOffset, SCHOOL.longitude());
    LocationFix fix = new LocationFix(point, accuracy, Instant.EPOCH, false);

    assertThat(GeofenceEvaluator.classify(SCHOOL, RADIUS, fix)).isEqualTo(expected);
  }
}
