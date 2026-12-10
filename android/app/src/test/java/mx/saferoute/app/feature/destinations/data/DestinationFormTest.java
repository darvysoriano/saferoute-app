package mx.saferoute.app.feature.destinations.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.time.DayOfWeek;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import mx.saferoute.app.feature.destinations.data.DestinationForm.Field;
import mx.saferoute.app.feature.destinations.data.DestinationForm.Problem;
import org.junit.Test;

/** Reglas del editor de destinos (RF-021 a RF-024, RF-034). */
public class DestinationFormTest {

  static DestinationForm valid() {
    return new DestinationForm(
        "Casa",
        "home",
        " Calle 1 ",
        "19.37",
        "-99.17",
        200,
        "America/Mexico_City",
        Set.of("c-sofia"),
        new DestinationForm.Schedule(
            EnumSet.of(DayOfWeek.FRIDAY, DayOfWeek.MONDAY), "07:00", "14:00", "07:30", 15));
  }

  private static DestinationForm with(String lat, String lon, int radius, Set<String> children, DestinationForm.Schedule s) {
    return new DestinationForm("Casa", "home", null, lat, lon, radius, "UTC", children, s);
  }

  @Test
  public void validate_formularioCorrecto_sinProblemasYRequest() {
    assertTrue(valid().validate().isEmpty());
    DestinationDtos.DestinationRequest request = valid().toRequest();
    assertEquals("Calle 1", request.address);
    assertEquals(19.37, request.latitude, 0.0);
    assertEquals(List.of("MONDAY", "FRIDAY"), request.schedules.get(0).daysOfWeek);
    assertEquals("07:30", request.schedules.get(0).expectedArrivalTime);
    assertEquals(Integer.valueOf(15), request.schedules.get(0).toleranceMinutes);
  }

  @Test
  public void validate_camposFaltantesYFueraDeRango() {
    DestinationForm.Schedule noDays = new DestinationForm.Schedule(Set.of(), "14:00", "07:00", "15:00", 3);
    Map<Field, Problem> problems = with("", "200", 50, Set.of(), noDays).validate();
    assertEquals(Problem.REQUIRED, problems.get(Field.LATITUDE));
    assertEquals(Problem.OUT_OF_RANGE, problems.get(Field.LONGITUDE));
    assertEquals(Problem.OUT_OF_RANGE, problems.get(Field.RADIUS));
    assertEquals(Problem.REQUIRED, problems.get(Field.CHILDREN));
    assertEquals(Problem.REQUIRED, problems.get(Field.DAYS));
    assertEquals(Problem.OUT_OF_RANGE, problems.get(Field.WINDOW));
    assertEquals(Problem.OUT_OF_RANGE, problems.get(Field.TOLERANCE));
    assertNull(problems.get(Field.EXPECTED_ARRIVAL));
    assertEquals(
        Problem.REQUIRED,
        new DestinationForm(" ", "home", null, "1", "1", 150, "UTC", Set.of("c"), valid().schedule())
            .validate()
            .get(Field.NAME));
    assertEquals(
        Problem.OUT_OF_RANGE,
        new DestinationForm("x".repeat(51), "home", null, "1", "1", 150, "UTC", Set.of("c"), valid().schedule())
            .validate()
            .get(Field.NAME));
  }

  @Test
  public void validate_formatosInvalidosYHoraFueraDeLaVentana() {
    DestinationForm.Schedule badTimes = new DestinationForm.Schedule(Set.of(DayOfWeek.MONDAY), "7am", "14:00", "x", 70);
    Map<Field, Problem> problems = with("abc", "NaN", 150, Set.of("c"), badTimes).validate();
    assertEquals(Problem.INVALID_FORMAT, problems.get(Field.LATITUDE));
    assertEquals(Problem.OUT_OF_RANGE, problems.get(Field.LONGITUDE));
    assertEquals(Problem.INVALID_FORMAT, problems.get(Field.WINDOW));
    assertEquals(Problem.INVALID_FORMAT, problems.get(Field.EXPECTED_ARRIVAL));
    DestinationForm.Schedule late = new DestinationForm.Schedule(Set.of(DayOfWeek.MONDAY), "07:00", "08:00", "09:00", 15);
    assertEquals(Problem.OUTSIDE_WINDOW, with("1", "1", 150, Set.of("c"), late).validate().get(Field.EXPECTED_ARRIVAL));
  }

  @Test
  public void emptyYOf_rellenanValoresPorDefectoYExistentes() {
    DestinationForm empty = DestinationForm.empty("UTC");
    assertEquals(DestinationForm.DEFAULT_RADIUS, empty.radiusMeters());
    assertEquals(5, empty.schedule().days().size());
    DestinationForm.Schedule noExpected = new DestinationForm.Schedule(Set.of(DayOfWeek.MONDAY), "07:00", "08:00", "", 15);
    assertNull(with("1", "1", 150, Set.of("c"), noExpected).toRequest().schedules.get(0).expectedArrivalTime);
    assertNull(with("1", "1", 150, Set.of("c"), noExpected).toRequest().address);
    Destination destination =
        new Destination("d", "Club", "sports", null, 1.5, 2.5, 300, "UTC", List.of("c"), null, "active", false);
    DestinationForm form = DestinationForm.of(destination);
    assertEquals("1.5", form.latitude());
    assertEquals("", form.address() == null ? "" : form.address());
    assertEquals(empty.schedule(), form.schedule());
  }
}
