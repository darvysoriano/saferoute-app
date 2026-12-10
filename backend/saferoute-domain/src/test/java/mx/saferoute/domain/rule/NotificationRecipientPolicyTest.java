package mx.saferoute.domain.rule;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import mx.saferoute.domain.common.DetectedBy;
import mx.saferoute.domain.model.child.ChildId;
import mx.saferoute.domain.model.destination.DestinationId;
import mx.saferoute.domain.model.event.DedupKey;
import mx.saferoute.domain.model.event.SafetyEvent;
import mx.saferoute.domain.model.event.SafetyEventType;
import mx.saferoute.domain.model.guardian.GuardianId;
import mx.saferoute.domain.model.notification.Notification;
import mx.saferoute.domain.model.notification.NotificationPreference;
import mx.saferoute.domain.model.notification.NotificationPriority;
import mx.saferoute.domain.model.notification.NotificationStatus;
import org.junit.jupiter.api.Test;

class NotificationRecipientPolicyTest {

  private final Instant now = Instant.parse("2026-11-09T14:00:00Z");
  private final ChildId childId = ChildId.newId();
  private final DestinationId school = DestinationId.newId();
  private final GuardianId laura = GuardianId.newId();
  private final GuardianId jorge = GuardianId.newId();

  private SafetyEvent event(SafetyEventType type) {
    return SafetyEvent.record(
        type,
        childId,
        null,
        school,
        now,
        null,
        DetectedBy.GEOFENCE_DWELL,
        DedupKey.perSource(type, UUID.randomUUID()));
  }

  private Notification forGuardian(List<Notification> plan, GuardianId guardianId) {
    return plan.stream().filter(n -> n.guardianId().equals(guardianId)).findFirst().orElseThrow();
  }

  @Test
  void plan_sinPreferencias_notificaATodosConLaPrioridadDelTipo() {
    List<Notification> plan =
        NotificationRecipientPolicy.plan(
            event(SafetyEventType.DEPARTURE), List.of(laura, jorge), List.of());

    assertThat(plan)
        .hasSize(2)
        .allSatisfy(n -> {
          assertThat(n.status()).isEqualTo(NotificationStatus.PENDING);
          assertThat(n.priority()).isEqualTo(NotificationPriority.HIGH);
        });
  }

  @Test
  void plan_avisoDesactivadoParaElDestino_quedaOmitidoAunqueElGlobalEsteActivo() {
    List<NotificationPreference> preferences =
        List.of(
            new NotificationPreference(laura, null, SafetyEventType.ARRIVAL, true, false),
            new NotificationPreference(laura, school, SafetyEventType.ARRIVAL, false, false));

    List<Notification> plan =
        NotificationRecipientPolicy.plan(
            event(SafetyEventType.ARRIVAL), List.of(laura, jorge), preferences);

    assertThat(forGuardian(plan, laura).status()).isEqualTo(NotificationStatus.SKIPPED);
    assertThat(forGuardian(plan, jorge).status()).isEqualTo(NotificationStatus.PENDING);
  }

  @Test
  void plan_tutorQuitaLaPrioridad_usaPrioridadNormal() {
    List<NotificationPreference> preferences =
        List.of(new NotificationPreference(laura, null, SafetyEventType.DEPARTURE, true, false));

    List<Notification> plan =
        NotificationRecipientPolicy.plan(
            event(SafetyEventType.DEPARTURE), List.of(laura), preferences);

    assertThat(plan.getFirst().priority()).isEqualTo(NotificationPriority.NORMAL);
  }

  @Test
  void plan_consultaDeUbicacion_excluyeAQuienConsultoYSoloVaALaBandeja() {
    SafetyEvent query =
        SafetyEvent.locationQuery(
            childId,
            jorge,
            now,
            DedupKey.perSource(SafetyEventType.LOCATION_QUERY, UUID.randomUUID()));

    List<Notification> plan =
        NotificationRecipientPolicy.plan(query, List.of(laura, jorge), List.of());

    assertThat(plan)
        .singleElement()
        .satisfies(n -> {
          assertThat(n.guardianId()).isEqualTo(laura);
          assertThat(n.status()).isEqualTo(NotificationStatus.SKIPPED);
        });
  }
}
