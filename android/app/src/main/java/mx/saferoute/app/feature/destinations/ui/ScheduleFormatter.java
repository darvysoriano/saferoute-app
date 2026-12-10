package mx.saferoute.app.feature.destinations.ui;

import java.time.DayOfWeek;
import java.time.format.TextStyle;
import java.util.Locale;
import java.util.stream.Collectors;
import mx.saferoute.app.feature.destinations.data.DestinationForm;
import org.jspecify.annotations.Nullable;

/** Resumen legible de un horario semanal: «lun, mar, mié · 07:00–14:00». */
public final class ScheduleFormatter {

  private ScheduleFormatter() {}

  public static String summary(DestinationForm.@Nullable Schedule schedule, Locale locale) {
    if (schedule == null) {
      return "";
    }
    String days =
        schedule.days().stream()
            .sorted()
            .map(day -> shortName(day, locale))
            .collect(Collectors.joining(", "));
    return days + " · " + schedule.windowStart() + "–" + schedule.windowEnd();
  }

  public static String shortName(DayOfWeek day, Locale locale) {
    return day.getDisplayName(TextStyle.SHORT, locale).replace(".", "");
  }
}
