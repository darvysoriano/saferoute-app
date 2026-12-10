package mx.saferoute.domain.model.destination;

/** Estado operativo del destino. Un destino pausado no genera sesiones de vigilancia. */
public enum DestinationStatus {
  ACTIVE,
  PAUSED
}
