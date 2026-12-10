package mx.saferoute.app.feature.childmode.data;

/** Geocerca circular de un destino tal como la registra el teléfono (RF-027). */
public record GeofenceSpec(String destinationId, double latitude, double longitude, int radiusMeters) {}
