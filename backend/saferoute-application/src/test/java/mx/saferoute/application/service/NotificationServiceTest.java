package mx.saferoute.application.service;

import static mx.saferoute.application.service.VigilanceScenario.SCHOOL_LATITUDE;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import java.time.Duration;
import java.util.List;
import java.util.Set;
import mx.saferoute.application.dto.DispatchOutcome;
import mx.saferoute.application.dto.InboxItem;
import mx.saferoute.application.dto.InboxPage;
import mx.saferoute.application.port.PushMessage;
import mx.saferoute.application.port.PushResult;
import mx.saferoute.domain.model.event.SafetyEventType;
import mx.saferoute.domain.model.guardian.Guardian;
import mx.saferoute.domain.model.notification.Notification;
import mx.saferoute.domain.model.notification.NotificationId;
import mx.saferoute.domain.model.notification.NotificationPreference;
import mx.saferoute.domain.model.notification.NotificationPriority;
import mx.saferoute.domain.model.notification.NotificationStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

class NotificationServiceTest {

  private VigilanceScenario scenario;
  private NotificationService service;
  private Guardian jorge;

  @BeforeEach
  void setUp() {
    scenario = new VigilanceScenario();
    service = scenario.fakes.notificationService();
    jorge = scenario.fakes.guardian("Jorge");
    FamilyService family = scenario.fakes.service();
    String token =
        family
            .createInvitation(scenario.laura.id(), scenario.group.id(), null)
            .orElseThrow()
            .token();
    family.acceptInvitation(jorge.id(), token).orElseThrow();
    service.registerPushToken(scenario.laura.id(), "laura-phone").orElseThrow();
    service.registerPushToken(jorge.id(), "jorge-phone").orElseThrow();
  }

  private void arrive() {
    scenario.openWindow();
    scenario.send(scenario.dwellInside());
  }

  private void leave() {
    scenario.at(scenario.now().plus(Duration.ofMinutes(30)));
    scenario.send(scenario.exitOutside());
  }

  private List<Notification> notificationsOf(Guardian guardian) {
    return scenario.fakes.notifications.forGuardian(guardian.id());
  }

  private Notification only(Guardian guardian) {
    return notificationsOf(guardian).getFirst();
  }

  @Nested
  @Tag("RF-039")
  class Recipients {

    /** RF-039: el evento llega a todos los tutores activos del grupo y se programa su envío. */
    @Test
    void llegada_dosTutoresActivos_creaUnaNotificacionPendientePorTutor() {
      arrive();

      assertThat(notificationsOf(scenario.laura))
          .singleElement()
          .satisfies(n -> assertThat(n.status()).isEqualTo(NotificationStatus.PENDING));
      assertThat(notificationsOf(jorge))
          .singleElement()
          .satisfies(n -> assertThat(n.status()).isEqualTo(NotificationStatus.PENDING));
      assertThat(scenario.fakes.notificationTasks.scheduled)
          .containsExactlyInAnyOrder(only(scenario.laura).id(), only(jorge).id());
    }

    /** QA-NTF-03: un tutor con el aviso desactivado no recibe el push pero lo ve en la bandeja. */
    @Test
    @Tag("RF-053")
    void llegada_avisoDesactivado_quedaOmitidaPeroEnLaBandeja() {
      scenario.fakes.preferences.stored.add(
          new NotificationPreference(jorge.id(), null, SafetyEventType.ARRIVAL, false, false));

      arrive();

      assertThat(only(jorge).status()).isEqualTo(NotificationStatus.SKIPPED);
      assertThat(scenario.fakes.notificationTasks.scheduled)
          .containsExactly(only(scenario.laura).id());
      assertThat(service.inbox(jorge.id(), null, 20).orElseThrow().items())
          .singleElement()
          .satisfies(item -> assertThat(item.status()).isEqualTo(NotificationStatus.SKIPPED));
    }

    /** QA-NTF-05: la preferencia del destino prevalece sobre la global. */
    @Test
    @Tag("RF-053")
    void llegada_desactivadaSoloParaEseDestino_seOmite() {
      scenario.fakes.preferences.stored.add(
          new NotificationPreference(
              jorge.id(), scenario.school.destinationId(), SafetyEventType.ARRIVAL, false, false));
      scenario.fakes.preferences.stored.add(
          new NotificationPreference(jorge.id(), null, SafetyEventType.ARRIVAL, true, false));

      arrive();

      assertThat(only(jorge).status()).isEqualTo(NotificationStatus.SKIPPED);
    }

    /** RF-012: un tutor revocado deja de recibir avisos de inmediato. */
    @Test
    @Tag("RF-012")
    void llegada_tutorRevocado_noRecibeNotificacion() {
      scenario
          .fakes
          .service()
          .revokeMember(scenario.laura.id(), scenario.group.id(), jorge.id())
          .orElseThrow();

      arrive();

      assertThat(notificationsOf(jorge)).isEmpty();
      assertThat(notificationsOf(scenario.laura)).hasSize(1);
    }

    /** QA-NTF-07: la salida es prioritaria salvo que el tutor lo desactive. */
    @Test
    @Tag("RF-054")
    void salida_prioridadPorDefectoYPreferencia_seRespetan() {
      scenario.fakes.preferences.stored.add(
          new NotificationPreference(jorge.id(), null, SafetyEventType.DEPARTURE, true, false));
      arrive();

      leave();

      List<Notification> departures =
          scenario.fakes.notifications.byId.values().stream()
              .filter(n ->
                  scenario.fakes.safetyEvents.findById(n.safetyEventId()).orElseThrow().type()
                      == SafetyEventType.DEPARTURE)
              .toList();
      assertThat(departures)
          .extracting(Notification::guardianId, Notification::priority)
          .containsExactlyInAnyOrder(
              tuple(scenario.laura.id(), NotificationPriority.HIGH),
              tuple(jorge.id(), NotificationPriority.NORMAL));
    }

    @Test
    void notify_mismoEventoDosVeces_noDuplicaNotificaciones() {
      arrive();
      var arrival = scenario.fakes.safetyEvents.ofType(SafetyEventType.ARRIVAL).getFirst();

      assertThat(service.notify(arrival)).isEmpty();
      assertThat(scenario.fakes.notifications.byId).hasSize(2);
    }
  }

  @Nested
  @Tag("RF-038")
  class MessageContract {

    /** RF-038, RNF-PRI-07: el mensaje FCM solo lleva identificadores, tipo, hora y prioridad. */
    @Test
    void mensaje_llegada_soloDatosSinNombresNiCoordenadas() {
      arrive();

      service.dispatch(only(scenario.laura).id());

      PushMessage message = scenario.fakes.pushSender.sent.getFirst();
      assertThat(message.data().keySet())
          .isEqualTo(
              Set.of(
                  "kind",
                  "type",
                  "notificationId",
                  "safetyEventId",
                  "childId",
                  "destinationId",
                  "occurredAt",
                  "priority",
                  "isLocationUnverified"));
      assertThat(message.data())
          .containsEntry("kind", "SAFETY_EVENT")
          .containsEntry("type", "ARRIVAL")
          .containsEntry("childId", scenario.sofia.childId().value().toString())
          .containsEntry("priority", "NORMAL");
      assertThat(message.data().values())
          .noneMatch(value ->
              value.contains("Sofía")
                  || value.contains("Escuela")
                  || value.contains("Laura")
                  || value.contains(String.valueOf(SCHOOL_LATITUDE))
                  || value.contains("@"));
      assertThat(message.collapseKey()).isEqualTo(scenario.sofia.childId().value() + ":ARRIVAL");
      assertThat(message.isHighPriority()).isFalse();
    }

    @Test
    void mensaje_salida_esDePrioridadAlta() {
      arrive();
      leave();
      Notification departure =
          notificationsOf(scenario.laura).stream()
              .filter(n ->
                  scenario.fakes.safetyEvents.findById(n.safetyEventId()).orElseThrow().type()
                      == SafetyEventType.DEPARTURE)
              .findFirst()
              .orElseThrow();

      service.dispatch(departure.id());

      PushMessage message = scenario.fakes.pushSender.sent.getLast();
      assertThat(message.isHighPriority()).isTrue();
      assertThat(message.data())
          .containsEntry("type", "DEPARTURE")
          .containsEntry("priority", "HIGH");
    }
  }

  @Nested
  @Tag("RF-039")
  class Dispatch {

    /** QA-NTF-03: un tutor con dos teléfonos recibe el aviso en ambos. */
    @Test
    void dispatch_variosTelefonos_enviaATodosYMarcaEnviada() {
      service.registerPushToken(scenario.laura.id(), "laura-tablet").orElseThrow();
      arrive();

      assertThat(service.dispatch(only(scenario.laura).id())).isEqualTo(DispatchOutcome.SENT);

      assertThat(scenario.fakes.pushSender.sent)
          .extracting(PushMessage::token)
          .containsExactlyInAnyOrder("laura-phone", "laura-tablet");
      assertThat(only(scenario.laura).status()).isEqualTo(NotificationStatus.SENT);
      assertThat(only(scenario.laura).providerMessageId()).isPresent();
    }

    /** QA-NTF-04: UNREGISTERED invalida el token y no impide el envío a los demás. */
    @Test
    void dispatch_tokenNoRegistrado_loInvalidaYEnviaALosDemas() {
      service.registerPushToken(scenario.laura.id(), "laura-old").orElseThrow();
      scenario.fakes.pushSender.scripted.put(
          "laura-old", PushResult.failed(PushResult.Outcome.UNREGISTERED, "UNREGISTERED"));
      arrive();

      assertThat(service.dispatch(only(scenario.laura).id())).isEqualTo(DispatchOutcome.SENT);

      assertThat(scenario.fakes.pushTokens.invalidated).containsExactly("laura-old");
      assertThat(scenario.fakes.pushTokens.findActive(scenario.laura.id()))
          .containsExactly("laura-phone");
    }

    /** Reintentos: un error transitorio se reintenta hasta cinco intentos y después falla. */
    @Test
    void dispatch_errorTransitorio_reintentaHastaAgotarLosIntentos() {
      scenario.fakes.pushSender.scripted.put(
          "laura-phone", PushResult.failed(PushResult.Outcome.TRANSIENT, "UNAVAILABLE"));
      arrive();
      NotificationId id = only(scenario.laura).id();

      for (int attempt = 1; attempt < Notification.MAX_ATTEMPTS; attempt++) {
        assertThat(service.dispatch(id)).isEqualTo(DispatchOutcome.RETRY);
      }
      assertThat(service.dispatch(id)).isEqualTo(DispatchOutcome.FAILED);

      assertThat(only(scenario.laura).status()).isEqualTo(NotificationStatus.FAILED);
      assertThat(only(scenario.laura).attempts()).isEqualTo(Notification.MAX_ATTEMPTS);
      assertThat(only(scenario.laura).lastErrorCode()).contains("UNAVAILABLE");
    }

    @Test
    void dispatch_errorTransitorioYLuegoExito_quedaEnviada() {
      scenario.fakes.pushSender.scripted.put(
          "laura-phone", PushResult.failed(PushResult.Outcome.TRANSIENT, "QUOTA_EXCEEDED"));
      arrive();
      NotificationId id = only(scenario.laura).id();
      assertThat(service.dispatch(id)).isEqualTo(DispatchOutcome.RETRY);
      scenario.fakes.pushSender.scripted.clear();

      assertThat(service.dispatch(id)).isEqualTo(DispatchOutcome.SENT);
      assertThat(only(scenario.laura).attempts()).isEqualTo(2);
    }

    @Test
    void dispatch_sinTelefonosOErrorPermanente_fallaSinReintento() {
      service.unregisterPushToken(scenario.laura.id(), "laura-phone").orElseThrow();
      scenario.fakes.pushSender.scripted.put(
          "jorge-phone", PushResult.failed(PushResult.Outcome.REJECTED, "INVALID_ARGUMENT"));
      arrive();

      assertThat(service.dispatch(only(scenario.laura).id())).isEqualTo(DispatchOutcome.FAILED);
      assertThat(service.dispatch(only(jorge).id())).isEqualTo(DispatchOutcome.FAILED);

      assertThat(only(scenario.laura).lastErrorCode()).contains("NO_TOKEN");
      assertThat(only(jorge).lastErrorCode()).contains("INVALID_ARGUMENT");
    }

    @Test
    void dispatch_notificacionYaEnviadaOInexistente_esObsoleta() {
      arrive();
      NotificationId id = only(scenario.laura).id();
      service.dispatch(id);

      assertThat(service.dispatch(id)).isEqualTo(DispatchOutcome.OBSOLETE);
      assertThat(service.dispatch(NotificationId.newId())).isEqualTo(DispatchOutcome.OBSOLETE);
      assertThat(scenario.fakes.pushSender.sent).hasSize(1);
    }
  }

  @Nested
  class Inbox {

    @Test
    void inbox_paginas_deLaMasRecienteALaMasAntiguaConCursor() {
      arrive();
      leave();
      scenario.at(scenario.now().plus(Duration.ofMinutes(10)));
      scenario.send(scenario.dwellInside());

      InboxPage first = service.inbox(scenario.laura.id(), null, 2).orElseThrow();
      InboxPage second = service.inbox(scenario.laura.id(), first.nextCursor(), 2).orElseThrow();

      assertThat(first.items())
          .extracting(InboxItem::type)
          .containsExactly(SafetyEventType.RETURN, SafetyEventType.DEPARTURE);
      assertThat(second.items())
          .extracting(InboxItem::type)
          .containsExactly(SafetyEventType.ARRIVAL);
      assertThat(second.nextCursor()).isNull();
      assertThat(first.items().getFirst().childId()).isEqualTo(scenario.sofia.childId());
    }

    @Test
    void inbox_limiteFueraDeRango_respondeVal001() {
      assertThat(service.inbox(scenario.laura.id(), null, 0).error().code()).isEqualTo("VAL-001");
      assertThat(service.inbox(scenario.laura.id(), null, 101).error().code()).isEqualTo("VAL-001");
    }

    @Test
    void markRead_propiaYAjena_marcaSoloLaPropia() {
      arrive();
      NotificationId lauraNotification = only(scenario.laura).id();

      assertThat(service.markRead(scenario.laura.id(), lauraNotification).isSuccess()).isTrue();
      assertThat(service.markRead(jorge.id(), lauraNotification).error().code())
          .isEqualTo("NTF-002");

      assertThat(only(scenario.laura).readAt()).contains(scenario.now());
      assertThat(
              service
                  .inbox(scenario.laura.id(), null, 10)
                  .orElseThrow()
                  .items()
                  .getFirst()
                  .readAt())
          .isEqualTo(scenario.now());
    }
  }

  @Nested
  class PushTokens {

    /** SDD §10.5: renovar (onNewToken) reactiva un token invalidado y lo pasa al tutor actual. */
    @Test
    void registerPushToken_renovacionYCambioDeTutor_dejanUnSoloDueno() {
      scenario.fakes.pushTokens.invalidate("laura-phone", scenario.now());

      service.registerPushToken(scenario.laura.id(), "laura-phone").orElseThrow();
      service.registerPushToken(jorge.id(), "laura-phone").orElseThrow();

      assertThat(scenario.fakes.pushTokens.findActive(scenario.laura.id())).isEmpty();
      assertThat(scenario.fakes.pushTokens.findActive(jorge.id())).contains("laura-phone");
    }

    @Test
    void unregisterPushToken_alCerrarSesion_dejaDeRecibir() {
      service.unregisterPushToken(scenario.laura.id(), "laura-phone").orElseThrow();

      assertThat(scenario.fakes.pushTokens.findActive(scenario.laura.id())).isEmpty();
    }

    @Test
    void registerPushToken_tokenInvalido_respondeNtf001() {
      for (String token : new String[] {" ", "con espacio", "x".repeat(501)}) {
        assertThat(service.registerPushToken(scenario.laura.id(), token).error().code())
            .isEqualTo("NTF-001");
      }
      assertThat(service.unregisterPushToken(scenario.laura.id(), "").error().code())
          .isEqualTo("NTF-001");
    }
  }
}
