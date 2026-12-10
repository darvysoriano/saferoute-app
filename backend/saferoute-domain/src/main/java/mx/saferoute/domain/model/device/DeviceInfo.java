package mx.saferoute.domain.model.device;

import java.util.Objects;

/** Datos del equipo, para diagnóstico por fabricante y modelo. */
public record DeviceInfo(String manufacturer, String model, String osVersion, String appVersion) {

  public static final int MAX_LENGTH = 50;

  public DeviceInfo {
    requireText(manufacturer, "manufacturer");
    requireText(model, "model");
    requireText(osVersion, "osVersion");
    requireText(appVersion, "appVersion");
  }

  private static void requireText(String value, String field) {
    Objects.requireNonNull(value, field);
    if (value.isBlank() || value.length() > MAX_LENGTH) {
      throw new IllegalArgumentException(
          field + " debe tener entre 1 y " + MAX_LENGTH + " caracteres");
    }
  }
}
