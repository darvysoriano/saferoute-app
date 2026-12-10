package mx.saferoute.domain.model.destination;

import static mx.saferoute.domain.TestData.MEXICO_CITY;
import static mx.saferoute.domain.TestData.SCHOOL;
import static mx.saferoute.domain.TestData.WINDOW_START;
import static org.assertj.core.api.Assertions.assertThat;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import mx.saferoute.domain.TestData;
import mx.saferoute.domain.common.DisplayName;
import mx.saferoute.domain.common.Result;
import mx.saferoute.domain.model.child.ChildId;
import mx.saferoute.domain.model.family.FamilyGroupId;
import org.junit.jupiter.api.Test;

class DestinationTest {

  private final ChildId childId = ChildId.newId();

  @Test
  void create_sinMenoresAsignados_devuelveVal001() {
    Result<Destination> result =
        Destination.create(
            FamilyGroupId.newId(),
            new DisplayName("Escuela"),
            DestinationIcon.SCHOOL,
            null,
            SCHOOL,
            Radius.DEFAULT,
            MEXICO_CITY,
            Set.of(),
            List.of(TestData.weekdaySchedule()),
            WINDOW_START);

    assertThat(result.error().code()).isEqualTo("VAL-001");
  }

  @Test
  void radiusOf_fueraDeRango_devuelveVal001() {
    assertThat(Radius.of(99).error().code()).isEqualTo("VAL-001");
    assertThat(Radius.of(1001).error().code()).isEqualTo("VAL-001");
    assertThat(Radius.of(100).isSuccess()).isTrue();
  }

  @Test
  void define_horaEsperadaFueraDeLaVentana_devuelveDst003() {
    Result<DestinationSchedule> result =
        DestinationSchedule.define(
            new Recurrence.Weekly(EnumSet.of(DayOfWeek.MONDAY)),
            LocalTime.of(7, 0),
            LocalTime.of(14, 0),
            LocalTime.of(15, 0),
            ToleranceMinutes.DEFAULT);

    assertThat(result.error().code()).isEqualTo("DST-003");
  }

  @Test
  void replace_nuevosHorarios_desactivaLosAnterioresEIncrementaLaVersion() {
    Destination destination = TestData.school(childId);
    DestinationSchedule previous = destination.activeSchedules().getFirst();
    ChildId newChild = ChildId.newId();
    destination.pullDomainEvents();

    destination.replace(
        new DisplayName("Escuela nueva"),
        DestinationIcon.SCHOOL,
        null,
        SCHOOL,
        new Radius(300),
        MEXICO_CITY,
        Set.of(newChild),
        List.of(TestData.weekdaySchedule()),
        WINDOW_START);

    assertThat(destination.configVersion()).isEqualTo(2);
    assertThat(destination.activeSchedules()).hasSize(1).doesNotContain(previous);
    assertThat(destination.schedules()).hasSize(2);
    assertThat(destination.pullDomainEvents())
        .singleElement()
        .isInstanceOfSatisfying(
            DestinationConfigurationChanged.class,
            event ->
                assertThat(event.affectedChildIds()).containsExactlyInAnyOrder(childId, newChild));
  }

  @Test
  void pause_destinoActivo_dejaDeSerVigilableYEmiteUnSoloEvento() {
    Destination destination = TestData.school(childId);
    destination.pullDomainEvents();

    destination.pause(WINDOW_START);
    destination.pause(WINDOW_START);

    assertThat(destination.isWatchable()).isFalse();
    assertThat(destination.pullDomainEvents())
        .singleElement()
        .isInstanceOf(DestinationPaused.class);
  }
}
