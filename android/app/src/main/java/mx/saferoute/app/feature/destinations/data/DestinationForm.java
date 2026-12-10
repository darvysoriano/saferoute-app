package mx.saferoute.app.feature.destinations.data;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.jspecify.annotations.Nullable;

/**
 * Datos del editor de destinos con las reglas del PRD: radio de 100 a 1 000 m con 150 por defecto
 * (RF-021), al menos un menor (RF-022), ventana con hora esperada contenida en ella y tolerancia
 * de 5 a 60 minutos (RF-023, RF-034), recurrencia semanal (RF-024) y zona del destino (RF-028).
 * {@link #validate()} devuelve los campos con error; vacío = válido.
 */
public record DestinationForm(
    String name,
    String icon,
    @Nullable String address,
    String latitude,
    String longitude,
    int radiusMeters,
    String timeZoneId,
    Set<String> childIds,
    Schedule schedule) {

  public static final int MIN_RADIUS = 100;
  public static final int MAX_RADIUS = 1000;
  public static final int DEFAULT_RADIUS = 150;
  public static final int MIN_TOLERANCE = 5;
  public static final int MAX_TOLERANCE = 60;
  public static final int DEFAULT_TOLERANCE = 15;

  /** Campos del formulario que pueden tener error. */
  public enum Field {
    NAME,
    LATITUDE,
    LONGITUDE,
    RADIUS,
    CHILDREN,
    DAYS,
    WINDOW,
    EXPECTED_ARRIVAL,
    TOLERANCE
  }

  /** Error de validación de un campo. */
  public enum Problem {
    REQUIRED,
    OUT_OF_RANGE,
    INVALID_FORMAT,
    OUTSIDE_WINDOW
  }

  /** Horario semanal: horas como HH:mm; {@code expectedArrival} vacío = sin hora esperada. */
  public record Schedule(
      Set<DayOfWeek> days, String windowStart, String windowEnd, String expectedArrival, int toleranceMinutes) {}

  public static DestinationForm empty(String timeZoneId) {
    return new DestinationForm(
        "",
        "school",
        null,
        "",
        "",
        DEFAULT_RADIUS,
        timeZoneId,
        Set.of(),
        new Schedule(
            EnumSet.range(DayOfWeek.MONDAY, DayOfWeek.FRIDAY), "07:00", "14:00", "", DEFAULT_TOLERANCE));
  }

  public Map<Field, Problem> validate() {
    Map<Field, Problem> problems = new LinkedHashMap<>();
    if (name.isBlank()) {
      problems.put(Field.NAME, Problem.REQUIRED);
    } else if (name.trim().length() > 50) {
      problems.put(Field.NAME, Problem.OUT_OF_RANGE);
    }
    coordinate(latitude, 90, Field.LATITUDE, problems);
    coordinate(longitude, 180, Field.LONGITUDE, problems);
    if (radiusMeters < MIN_RADIUS || radiusMeters > MAX_RADIUS) {
      problems.put(Field.RADIUS, Problem.OUT_OF_RANGE);
    }
    if (childIds.isEmpty()) {
      problems.put(Field.CHILDREN, Problem.REQUIRED);
    }
    if (schedule.days().isEmpty()) {
      problems.put(Field.DAYS, Problem.REQUIRED);
    }
    LocalTime start = time(schedule.windowStart());
    LocalTime end = time(schedule.windowEnd());
    if (start == null || end == null) {
      problems.put(Field.WINDOW, Problem.INVALID_FORMAT);
    } else if (!start.isBefore(end)) {
      problems.put(Field.WINDOW, Problem.OUT_OF_RANGE);
    }
    if (!schedule.expectedArrival().isBlank()) {
      LocalTime expected = time(schedule.expectedArrival());
      if (expected == null) {
        problems.put(Field.EXPECTED_ARRIVAL, Problem.INVALID_FORMAT);
      } else if (start != null
          && end != null
          && start.isBefore(end)
          && (expected.isBefore(start) || expected.isAfter(end))) {
        problems.put(Field.EXPECTED_ARRIVAL, Problem.OUTSIDE_WINDOW);
      }
    }
    if (schedule.toleranceMinutes() < MIN_TOLERANCE || schedule.toleranceMinutes() > MAX_TOLERANCE) {
      problems.put(Field.TOLERANCE, Problem.OUT_OF_RANGE);
    }
    return problems;
  }

  /** Cuerpo para POST/PUT; solo se llama con un formulario válido. */
  public DestinationDtos.DestinationRequest toRequest() {
    DestinationDtos.DestinationRequest request = new DestinationDtos.DestinationRequest();
    request.name = name.trim();
    request.icon = icon;
    request.address = address == null || address.isBlank() ? null : address.trim();
    request.latitude = Double.parseDouble(latitude.trim());
    request.longitude = Double.parseDouble(longitude.trim());
    request.radiusMeters = radiusMeters;
    request.timeZoneId = timeZoneId;
    request.childIds = List.copyOf(childIds);
    DestinationDtos.ScheduleDto dto = new DestinationDtos.ScheduleDto();
    dto.recurrenceType = "weekly";
    dto.daysOfWeek = schedule.days().stream().sorted().map(DayOfWeek::name).toList();
    dto.windowStartTime = schedule.windowStart();
    dto.windowEndTime = schedule.windowEnd();
    dto.expectedArrivalTime = schedule.expectedArrival().isBlank() ? null : schedule.expectedArrival();
    dto.toleranceMinutes = schedule.toleranceMinutes();
    request.schedules = List.of(dto);
    return request;
  }

  /** Formulario con los datos de un destino existente. */
  public static DestinationForm of(Destination destination) {
    Schedule schedule = destination.schedule();
    return new DestinationForm(
        destination.name(),
        destination.icon(),
        destination.address(),
        Double.toString(destination.latitude()),
        Double.toString(destination.longitude()),
        destination.radiusMeters(),
        destination.timeZoneId(),
        Set.copyOf(destination.childIds()),
        schedule != null ? schedule : empty(destination.timeZoneId()).schedule());
  }

  private static void coordinate(String value, double limit, Field field, Map<Field, Problem> problems) {
    if (value.isBlank()) {
      problems.put(field, Problem.REQUIRED);
      return;
    }
    try {
      double parsed = Double.parseDouble(value.trim());
      if (Double.isNaN(parsed) || parsed < -limit || parsed > limit) {
        problems.put(field, Problem.OUT_OF_RANGE);
      }
    } catch (NumberFormatException e) {
      problems.put(field, Problem.INVALID_FORMAT);
    }
  }

  static @Nullable LocalTime time(String value) {
    try {
      return LocalTime.parse(value.trim());
    } catch (DateTimeParseException e) {
      return null;
    }
  }
}
