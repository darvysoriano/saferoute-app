package mx.saferoute.app.core.notifications;

import java.time.ZoneId;
import org.jspecify.annotations.Nullable;

/**
 * Nombres y zonas horarias sincronizados en la caché local (Room). El push no los trae: la app los
 * resuelve aquí y, si no los tiene, muestra un texto genérico (QA-NTF-02).
 */
public interface NameDirectory {

  @Nullable String childName(String childId);

  @Nullable String destinationName(String destinationId);

  /** Zona del destino para mostrar la hora real del evento (RF-038). */
  @Nullable ZoneId destinationZone(String destinationId);

  /** Sin caché todavía: todos los avisos usan el texto genérico. */
  NameDirectory EMPTY =
      new NameDirectory() {
        @Override
        public @Nullable String childName(String childId) {
          return null;
        }

        @Override
        public @Nullable String destinationName(String destinationId) {
          return null;
        }

        @Override
        public @Nullable ZoneId destinationZone(String destinationId) {
          return null;
        }
      };
}
