package mx.saferoute.application.port;

import java.util.Map;
import java.util.Objects;

/**
 * Mensaje de datos para FCM (SDD §10.1). Sin nombres, direcciones ni coordenadas (RNF-PRI-07): solo
 * identificadores, el tipo y la hora; la app construye el texto con su caché.
 *
 * @param isHighPriority prioridad alta de FCM: entrega inmediata incluso en Doze
 * @param collapseKey agrupa los avisos repetidos del mismo menor y tipo
 */
public record PushMessage(
    String token, Map<String, String> data, boolean isHighPriority, String collapseKey) {

  public PushMessage {
    Objects.requireNonNull(token, "token");
    data = Map.copyOf(data);
    Objects.requireNonNull(collapseKey, "collapseKey");
  }
}
