package mx.saferoute.app.feature.destinations.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.io.IOException;
import java.time.DayOfWeek;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import mx.saferoute.app.core.data.LoadError;
import mx.saferoute.app.testing.FakeBackend;
import org.junit.Test;

/** Destinos del grupo (RF-020 a RF-027). */
public class DestinationsRepositoryTest {

  private final FakeBackend backend = new FakeBackend();
  private final DestinationsRepository repository = new DestinationsRepository(backend.destinationsRemote);

  @Test
  public void destinations_conviertenHorarioYSincronizacion() {
    backend.destinations.add(new DestinationDtos.DestinationDto());

    List<Destination> destinations = repository.destinations(FakeBackend.GROUP).value();

    assertEquals(1, destinations.size());
    Destination school = destinations.get(0);
    assertTrue(school.isPendingSync());
    assertFalse(school.isPaused());
    assertEquals(EnumSet.of(DayOfWeek.MONDAY, DayOfWeek.FRIDAY), school.schedule().days());
    assertEquals("07:00", school.schedule().windowStart());
    assertEquals("07:45", school.schedule().expectedArrival());
  }

  @Test
  public void save_pausaYBorrado() {
    DestinationForm form = DestinationFormTest.valid();
    assertEquals("Casa", repository.save(FakeBackend.GROUP, null, form).value().name());
    assertEquals("Casa", repository.save(FakeBackend.GROUP, FakeBackend.DESTINATION, form).value().name());
    assertTrue(repository.setPaused(FakeBackend.DESTINATION, true).value().isPaused());
    assertFalse(repository.setPaused(FakeBackend.DESTINATION, false).value().isPaused());
    assertTrue(repository.delete(FakeBackend.DESTINATION).value());
    assertEquals(
        List.of("createDestination", "updateDestination", "status:paused", "status:active", "deleteDestination"),
        backend.calls);
  }

  @Test
  public void errores_seDevuelvenComoOutcome() {
    backend.failure = FakeBackend.http(409, "DST-002");
    assertEquals("DST-002", repository.save(FakeBackend.GROUP, null, DestinationFormTest.valid()).problemCode());
    backend.failure = new IOException("sin red");
    assertEquals(LoadError.OFFLINE, repository.destinations(FakeBackend.GROUP).error());
    assertFalse(repository.setPaused("d", true).isSuccess());
    assertFalse(repository.delete("d").isSuccess());
  }

  @Test
  public void toModel_datosParcialesYHorariosNoSemanales() {
    DestinationDtos.DestinationDto sparse = new DestinationDtos.DestinationDto();
    sparse.destinationId = "d";
    sparse.name = "Club";
    Destination club = DestinationsRepository.toModel(sparse);
    assertEquals("other", club.icon());
    assertEquals("UTC", club.timeZoneId());
    assertEquals("active", club.status());
    assertNull(club.schedule());
    DestinationDtos.ScheduleDto once = new DestinationDtos.ScheduleDto();
    once.recurrenceType = "once";
    assertNull(DestinationsRepository.schedule(List.of(once)));
    DestinationDtos.ScheduleDto weekly = new DestinationDtos.ScheduleDto();
    weekly.recurrenceType = "weekly";
    weekly.daysOfWeek = List.of("MONDAY", "FUNDAY");
    weekly.windowStartTime = "08:00";
    weekly.windowEndTime = "09:00";
    DestinationForm.Schedule schedule = DestinationsRepository.schedule(List.of(weekly));
    assertEquals(Set.of(DayOfWeek.MONDAY), schedule.days());
    assertEquals("", schedule.expectedArrival());
    assertEquals(DestinationForm.DEFAULT_TOLERANCE, schedule.toleranceMinutes());
    assertNull(DestinationsRepository.toModel(new DestinationDtos.DestinationDto()));
  }

  @Test
  public void respuestaIncompleta_esErrorDeServidor() {
    DestinationsRepository broken =
        new DestinationsRepository(
            new DestinationsRemote() {
              @Override
              public List<DestinationDtos.DestinationDto> destinations(String familyGroupId) {
                return List.of();
              }

              @Override
              public DestinationDtos.DestinationDto create(String g, DestinationDtos.DestinationRequest r) {
                return new DestinationDtos.DestinationDto();
              }

              @Override
              public DestinationDtos.DestinationDto update(String d, DestinationDtos.DestinationRequest r) {
                return new DestinationDtos.DestinationDto();
              }

              @Override
              public DestinationDtos.DestinationDto changeStatus(String d, String s) {
                return new DestinationDtos.DestinationDto();
              }

              @Override
              public void delete(String destinationId) {}
            });
    assertEquals(LoadError.SERVER, broken.save("g", null, DestinationFormTest.valid()).error());
  }
}
