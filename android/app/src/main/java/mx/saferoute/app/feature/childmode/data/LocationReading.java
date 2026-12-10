package mx.saferoute.app.feature.childmode.data;

import java.time.Instant;

/** Lectura del GPS del teléfono del menor. */
public record LocationReading(double latitude, double longitude, double accuracyMeters, Instant capturedAt, boolean isMock) {}
