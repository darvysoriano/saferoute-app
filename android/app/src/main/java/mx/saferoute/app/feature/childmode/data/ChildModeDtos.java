package mx.saferoute.app.feature.childmode.data;

import java.util.List;
import org.jspecify.annotations.Nullable;

/** Cuerpos JSON de los endpoints del dispositivo (SDD §7.8). */
public final class ChildModeDtos {

  private ChildModeDtos() {}

  public static final class PairRequest {
    public String pairingCode = "";
    public DeviceInfo device = new DeviceInfo();
  }

  public static final class DeviceInfo {
    public String manufacturer = "";
    public String model = "";
    public String osVersion = "";
    public String appVersion = "";
    public @Nullable String pushToken;
    public boolean hasGooglePlayServices = true;
  }

  public static final class PairResponse {
    public @Nullable String deviceId;
    public @Nullable ChildDto child;
    public @Nullable TokensDto tokens;
    public int geofenceConfigVersion;
  }

  public static final class ChildDto {
    public @Nullable String childId;
    public @Nullable String displayName;
  }

  public static final class TokensDto {
    public @Nullable String accessToken;
    public @Nullable String accessTokenExpiresAt;
    public @Nullable String refreshToken;
  }

  public static final class HeartbeatRequest {
    public String locationPermission = "denied";
    public boolean isPreciseLocation;
    public boolean isBatteryOptimizationExempt;
    public @Nullable Integer batteryLevel;
    public int appliedConfigVersion;
  }

  public static final class HeartbeatResponse {
    public int configVersion;
  }

  public static final class LocationRequest {
    public @Nullable String locationRequestId;
    public double latitude;
    public double longitude;
    public double accuracyMeters;
    public String capturedAt = "";
    public boolean isMock;
  }

  /** GET /device/geofences: destinos vigilables asignados al menor (RF-027). */
  public static final class GeofencesDto {
    public int configVersion;
    public @Nullable List<GeofenceDto> geofences;
  }

  public static final class GeofenceDto {
    public @Nullable String destinationId;
    public double latitude;
    public double longitude;
    public int radiusMeters;
  }

  /** POST /device/events: lote de hasta 100 eventos (RF-030, RF-032, RF-036). */
  public static final class EventsRequest {
    public List<EventDto> events = java.util.List.of();
  }

  public static final class EventDto {
    public String eventId = "";
    public String type = "";
    public @Nullable String destinationId;
    public String occurredAt = "";
    public @Nullable EventLocationDto location;
    public @Nullable Integer batteryLevel;
  }

  public static final class EventLocationDto {
    public double latitude;
    public double longitude;
    public double accuracyMeters;
    public boolean isMock;
  }

  public static final class EventsResponse {
    public @Nullable List<String> accepted;
    public @Nullable List<String> duplicates;
    public @Nullable List<RejectedDto> rejected;
  }

  public static final class RejectedDto {
    public @Nullable String eventId;
    public @Nullable String code;
  }

  public static final class RefreshRequest {
    public String refreshToken = "";
  }
}
