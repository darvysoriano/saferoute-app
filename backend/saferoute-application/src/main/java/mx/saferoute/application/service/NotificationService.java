package mx.saferoute.application.service;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import mx.saferoute.application.dto.DispatchOutcome;
import mx.saferoute.application.dto.InboxItem;
import mx.saferoute.application.dto.InboxPage;
import mx.saferoute.application.port.ChildRepository;
import mx.saferoute.application.port.FamilyGroupRepository;
import mx.saferoute.application.port.NotificationPreferenceRepository;
import mx.saferoute.application.port.NotificationRepository;
import mx.saferoute.application.port.NotificationTaskScheduler;
import mx.saferoute.application.port.PushMessage;
import mx.saferoute.application.port.PushResult;
import mx.saferoute.application.port.PushSender;
import mx.saferoute.application.port.PushTokenRepository;
import mx.saferoute.application.port.SafetyEventRepository;
import mx.saferoute.application.port.UnitOfWork;
import mx.saferoute.domain.common.Result;
import mx.saferoute.domain.error.Errors;
import mx.saferoute.domain.model.child.Child;
import mx.saferoute.domain.model.event.SafetyEvent;
import mx.saferoute.domain.model.family.FamilyGroup;
import mx.saferoute.domain.model.guardian.GuardianId;
import mx.saferoute.domain.model.notification.Notification;
import mx.saferoute.domain.model.notification.NotificationId;
import mx.saferoute.domain.model.notification.NotificationPriority;
import mx.saferoute.domain.rule.NotificationRecipientPolicy;
import org.jspecify.annotations.Nullable;

/**
 * Convierte los eventos de seguridad en avisos a los tutores (SDD §10; RF-038 a RF-042).
 *
 * <ul>
 *   <li>{@link #notify}: en la transacción del evento crea una notificación por tutor activo del
 *       grupo según sus preferencias ({@code NotificationRecipientPolicy}) y programa su despacho.
 *   <li>{@link #dispatch}: tarea dispatch-notification. Envía un mensaje de datos a cada teléfono
 *       del tutor; un token que FCM ya no reconoce se invalida y un error transitorio se reintenta
 *       con espera exponencial hasta {@code Notification.MAX_ATTEMPTS}.
 *   <li>Bandeja y tokens del tutor (GET /me/notifications, /me/push-tokens).
 * </ul>
 *
 * <p>El mensaje FCM no lleva nombres, direcciones ni coordenadas (RNF-PRI-07): la app construye el
 * texto de RF-038 con su caché (SDD §10.1).
 */
public final class NotificationService {

  public static final int MAX_INBOX_PAGE_SIZE = 100;
  public static final int MAX_PUSH_TOKEN_LENGTH = 500;

  /** Claves del mensaje de datos: el contrato con la app (SDD §10.1). */
  public static final String KIND = "kind";

  public static final String KIND_SAFETY_EVENT = "SAFETY_EVENT";

  private final SafetyEventRepository safetyEvents;
  private final ChildRepository children;
  private final FamilyGroupRepository familyGroups;
  private final NotificationRepository notifications;
  private final NotificationPreferenceRepository preferences;
  private final PushTokenRepository pushTokens;
  private final PushSender pushSender;
  private final NotificationTaskScheduler tasks;
  private final UnitOfWork unitOfWork;
  private final Clock clock;

  public NotificationService(
      SafetyEventRepository safetyEvents,
      ChildRepository children,
      FamilyGroupRepository familyGroups,
      NotificationRepository notifications,
      NotificationPreferenceRepository preferences,
      PushTokenRepository pushTokens,
      PushSender pushSender,
      NotificationTaskScheduler tasks,
      UnitOfWork unitOfWork,
      Clock clock) {
    this.safetyEvents = Objects.requireNonNull(safetyEvents, "safetyEvents");
    this.children = Objects.requireNonNull(children, "children");
    this.familyGroups = Objects.requireNonNull(familyGroups, "familyGroups");
    this.notifications = Objects.requireNonNull(notifications, "notifications");
    this.preferences = Objects.requireNonNull(preferences, "preferences");
    this.pushTokens = Objects.requireNonNull(pushTokens, "pushTokens");
    this.pushSender = Objects.requireNonNull(pushSender, "pushSender");
    this.tasks = Objects.requireNonNull(tasks, "tasks");
    this.unitOfWork = Objects.requireNonNull(unitOfWork, "unitOfWork");
    this.clock = Objects.requireNonNull(clock, "clock");
  }

  // -------------------------------------------------------------------------------------------
  // RF-039: destinatarios
  // -------------------------------------------------------------------------------------------

  /**
   * Crea las notificaciones del evento en la transacción en curso: una por tutor activo del grupo
   * del menor, pendiente si tiene el aviso activo y omitida si lo desactivó (queda en la bandeja).
   * Programa el despacho de las pendientes. Devuelve las notificaciones creadas.
   */
  public List<Notification> notify(SafetyEvent event) {
    return unitOfWork.inTransaction(() -> {
      Optional<FamilyGroup> group =
          children
              .findById(event.childId())
              .map(Child::familyGroupId)
              .flatMap(familyGroups::findById);
      if (group.isEmpty()) {
        return List.of();
      }
      List<GuardianId> guardians = group.get().activeGuardianIds();
      List<Notification> planned =
          NotificationRecipientPolicy.plan(
              event, guardians, preferences.findFor(guardians, event.type()));
      List<Notification> created = new ArrayList<>();
      for (Notification notification : planned) {
        if (notifications.insertIfAbsent(notification)) {
          created.add(notification);
          if (notification.isDispatchable()) {
            tasks.scheduleDispatch(notification.id());
          }
        }
      }
      return created;
    });
  }

  // -------------------------------------------------------------------------------------------
  // Tarea dispatch-notification
  // -------------------------------------------------------------------------------------------

  /**
   * Envía la notificación a todos los teléfonos activos del tutor. Basta con que uno la acepte para
   * darla por enviada: reintentarla duplicaría el aviso en los demás. {@link DispatchOutcome#RETRY}
   * indica a la tarea que se reprograme con espera exponencial.
   */
  public DispatchOutcome dispatch(NotificationId notificationId) {
    return unitOfWork.inTransaction(() -> {
      Optional<Notification> found = notifications.findById(notificationId);
      if (found.isEmpty() || !found.get().isDispatchable()) {
        return DispatchOutcome.OBSOLETE;
      }
      Notification notification = found.get();
      Optional<SafetyEvent> event = safetyEvents.findById(notification.safetyEventId());
      List<String> tokens = pushTokens.findActive(notification.guardianId());
      if (event.isEmpty() || tokens.isEmpty()) {
        notification.registerFailure(event.isEmpty() ? "EVENT_NOT_FOUND" : "NO_TOKEN", false);
        notifications.save(notification);
        return DispatchOutcome.FAILED;
      }
      Instant now = clock.instant();
      String messageId = null;
      String transientError = null;
      String permanentError = null;
      for (String token : tokens) {
        PushResult result = pushSender.send(message(token, notification, event.get()));
        switch (result.outcome()) {
          case SENT -> messageId = messageId == null ? result.messageId() : messageId;
          case UNREGISTERED -> {
            pushTokens.invalidate(token, now);
            permanentError = result.errorCode();
          }
          case REJECTED -> permanentError = result.errorCode();
          case TRANSIENT -> transientError = result.errorCode();
        }
      }
      DispatchOutcome outcome;
      if (messageId != null) {
        notification.markSent(messageId, now);
        outcome = DispatchOutcome.SENT;
      } else if (transientError != null) {
        outcome =
            notification.registerFailure(transientError, true)
                ? DispatchOutcome.RETRY
                : DispatchOutcome.FAILED;
      } else {
        notification.registerFailure(Objects.requireNonNullElse(permanentError, "REJECTED"), false);
        outcome = DispatchOutcome.FAILED;
      }
      notifications.save(notification);
      return outcome;
    });
  }

  /**
   * Mensaje de datos del contrato con la app (SDD §10.1). Solo identificadores, tipo, hora y
   * prioridad; el canal lo elige la app con el tipo y la prioridad.
   */
  static PushMessage message(String token, Notification notification, SafetyEvent event) {
    Map<String, String> data = new LinkedHashMap<>();
    data.put(KIND, KIND_SAFETY_EVENT);
    data.put("type", event.type().name());
    data.put("notificationId", notification.id().value().toString());
    data.put("safetyEventId", event.id().value().toString());
    data.put("childId", event.childId().value().toString());
    event.destinationId().ifPresent(id -> data.put("destinationId", id.value().toString()));
    data.put("occurredAt", event.occurredAt().toString());
    data.put("priority", notification.priority().name());
    data.put("isLocationUnverified", Boolean.toString(event.isLocationUnverified()));
    return new PushMessage(
        token,
        data,
        notification.priority() == NotificationPriority.HIGH || event.type().isPriorityByDefault(),
        event.childId().value() + ":" + event.type().name());
  }

  // -------------------------------------------------------------------------------------------
  // Bandeja del tutor
  // -------------------------------------------------------------------------------------------

  /** Página de la bandeja; el cursor es la última notificación de la página anterior. */
  public Result<InboxPage> inbox(
      GuardianId guardianId, @Nullable NotificationId cursor, int limit) {
    if (limit < 1 || limit > MAX_INBOX_PAGE_SIZE) {
      return Result.failure(
          Errors.Validation.INVALID_INPUT.withDescription(
              "El límite debe estar entre 1 y " + MAX_INBOX_PAGE_SIZE));
    }
    return unitOfWork.inTransaction(() -> {
      List<InboxItem> items = notifications.findInbox(guardianId, cursor, limit + 1);
      boolean hasMore = items.size() > limit;
      List<InboxItem> page = hasMore ? items.subList(0, limit) : items;
      return Result.success(new InboxPage(page, hasMore ? page.getLast().notificationId() : null));
    });
  }

  /**
   * Marca como leída una notificación propia; la de otro tutor responde NTF-002 como inexistente.
   */
  public Result<Void> markRead(GuardianId guardianId, NotificationId notificationId) {
    return unitOfWork.inTransaction(() -> {
      Optional<Notification> notification =
          notifications
              .findById(notificationId)
              .filter(found -> found.guardianId().equals(guardianId));
      if (notification.isEmpty()) {
        return Result.failure(Errors.Notification.NOT_FOUND);
      }
      notification.get().markRead(clock.instant());
      notifications.save(notification.get());
      return Result.ok();
    });
  }

  // -------------------------------------------------------------------------------------------
  // Tokens de la app del tutor (SDD §10.5)
  // -------------------------------------------------------------------------------------------

  /** Registro al iniciar sesión, al arrancar la app y en onNewToken (renovación). */
  public Result<Void> registerPushToken(GuardianId guardianId, String token) {
    Result<String> valid = validToken(token);
    if (valid.isFailure()) {
      return Result.failure(valid.error());
    }
    return unitOfWork.inTransaction(() -> {
      pushTokens.register(guardianId, valid.orElseThrow(), clock.instant());
      return Result.ok();
    });
  }

  /** Al cerrar sesión: el teléfono deja de recibir avisos de ese tutor. */
  public Result<Void> unregisterPushToken(GuardianId guardianId, String token) {
    Result<String> valid = validToken(token);
    if (valid.isFailure()) {
      return Result.failure(valid.error());
    }
    return unitOfWork.inTransaction(() -> {
      pushTokens.unregister(guardianId, valid.orElseThrow());
      return Result.ok();
    });
  }

  private static Result<String> validToken(@Nullable String token) {
    if (token == null
        || token.isBlank()
        || token.length() > MAX_PUSH_TOKEN_LENGTH
        || token.chars().anyMatch(Character::isWhitespace)) {
      return Result.failure(Errors.Notification.INVALID_PUSH_TOKEN);
    }
    return Result.success(token);
  }
}
