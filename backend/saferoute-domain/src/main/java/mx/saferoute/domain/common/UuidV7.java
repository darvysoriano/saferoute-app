package mx.saferoute.domain.common;

import com.fasterxml.uuid.Generators;
import com.fasterxml.uuid.impl.TimeBasedEpochGenerator;
import java.time.Instant;
import java.util.UUID;

/** Generador de identificadores UUID v7, ordenables en el tiempo (ADR-019). */
public final class UuidV7 {

  private static final TimeBasedEpochGenerator GENERATOR = Generators.timeBasedEpochGenerator();

  private UuidV7() {}

  public static UUID next() {
    return GENERATOR.generate();
  }

  /** Momento de creación codificado en los primeros 48 bits de un UUID v7 (RFC 9562). */
  public static Instant timestampOf(UUID uuid) {
    if (uuid.version() != 7) {
      throw new IllegalArgumentException("No es un UUID v7");
    }
    return Instant.ofEpochMilli(uuid.getMostSignificantBits() >>> 16);
  }
}
