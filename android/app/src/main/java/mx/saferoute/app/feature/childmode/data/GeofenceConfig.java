package mx.saferoute.app.feature.childmode.data;

import java.util.List;

/** Geocercas vigentes y su versión, que el latido reporta como aplicada (RF-027). */
public record GeofenceConfig(int version, List<GeofenceSpec> geofences) {}
