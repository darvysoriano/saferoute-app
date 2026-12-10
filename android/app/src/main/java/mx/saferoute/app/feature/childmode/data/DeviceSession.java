package mx.saferoute.app.feature.childmode.data;

/** Sesión del teléfono del menor tras la vinculación (RF-015): credenciales del principal device. */
public record DeviceSession(
    String deviceId, String childId, String childName, String accessToken, String refreshToken, int configVersion) {}
