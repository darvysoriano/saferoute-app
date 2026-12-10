package mx.saferoute.application.dto;

import mx.saferoute.domain.common.DisplayName;
import mx.saferoute.domain.model.child.ChildId;
import mx.saferoute.domain.model.device.DeviceId;

/**
 * Credenciales del dispositivo recién vinculado. El token de refresco del dispositivo no vence por
 * inactividad mientras siga vinculado (SDD §4.8).
 *
 * @param geofenceConfigVersion versión de la configuración de geocercas del menor
 */
public record DeviceCredentials(
    DeviceId deviceId,
    ChildId childId,
    DisplayName childDisplayName,
    AccessToken accessToken,
    String refreshToken,
    int geofenceConfigVersion) {}
