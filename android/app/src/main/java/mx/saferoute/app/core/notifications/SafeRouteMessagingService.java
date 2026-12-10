package mx.saferoute.app.core.notifications;

import androidx.annotation.NonNull;
import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;
import mx.saferoute.app.feature.childmode.data.ChildModeScheduler;
import mx.saferoute.app.feature.childmode.data.DeviceSessionStore;
import dagger.hilt.android.AndroidEntryPoint;
import javax.inject.Inject;

/**
 * Recibe los mensajes de datos de FCM (SDD §10.1). Los eventos de seguridad se muestran en su canal
 * con el texto construido localmente; un mensaje que la app no reconoce se ignora (la bandeja lo
 * mostrará al abrirla). LOCATION_REQUEST y CONFIG_CHANGED del modo Menor se atienden en su módulo.
 */
@AndroidEntryPoint
public final class SafeRouteMessagingService extends FirebaseMessagingService {

  @Inject PushTokenRegistrar registrar;
  @Inject NameDirectory names;
  @Inject DeviceSessionStore deviceSession;
  @Inject ChildModeScheduler childMode;

  /** Tipo del mensaje con el que el servidor pide la ubicación al teléfono del menor (RF-044). */
  static final String KIND_LOCATION_REQUEST = "LOCATION_REQUEST";

  @Override
  public void onMessageReceived(@NonNull RemoteMessage remoteMessage) {
    java.util.Map<String, String> data = remoteMessage.getData();
    if (KIND_LOCATION_REQUEST.equals(data.get("kind"))) {
      String requestId = data.get("locationRequestId");
      if (requestId != null && deviceSession.session() != null) {
        childMode.requestLocation(requestId);
      }
      return;
    }
    AlertMessage message = AlertMessage.parse(data);
    if (message != null) {
      new NotificationRenderer(this, names).render(message);
    }
  }

  @Override
  public void onNewToken(@NonNull String token) {
    if (deviceSession.session() != null) {
      childMode.updatePushToken(token);
    } else {
      registrar.register(token);
    }
  }
}
