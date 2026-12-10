package mx.saferoute.app.feature.childmode.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.content.Intent;
import android.location.Location;
import android.os.Parcel;
import android.os.Parcelable;
import androidx.room.Room;
import androidx.test.core.app.ApplicationProvider;
import com.google.android.gms.location.Geofence;
import com.google.android.gms.location.GeofenceStatusCodes;
import com.google.android.gms.location.GeofencingEvent;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import mx.saferoute.app.core.data.AppExecutors;
import mx.saferoute.app.core.data.DeviceEventEntity;
import mx.saferoute.app.core.data.SafeRouteDatabase;
import mx.saferoute.app.testing.FakeBackend;
import mx.saferoute.app.testing.TestAppModule;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;

/**
 * Geocercas y cola de eventos del modo menor (RF-027, RF-030, RF-032, RF-036): identificadores,
 * conversión de transiciones, cola en Room y mapeo al contrato de POST /device/events.
 */
@RunWith(RobolectricTestRunner.class)
public class GeofenceDataTest {

  private final Context context = ApplicationProvider.getApplicationContext();
  private SafeRouteDatabase database;
  private DeviceEventQueue queue;

  @Before
  public void setUp() {
    database = Room.inMemoryDatabaseBuilder(context, SafeRouteDatabase.class).allowMainThreadQueries().build();
    queue = new DeviceEventQueue(database.deviceEventDao());
  }

  @After
  public void tearDown() {
    database.close();
  }

  private static LocationReading fix() {
    return new LocationReading(19.371234, -99.178456, 18, Instant.parse("2026-11-14T13:40:00Z"), false);
  }

  @Test
  public void identificadores_deEntradaYSalida() {
    assertEquals("dst:d-1:in", GeofenceIds.inside("d-1"));
    assertEquals("dst:d-1:out", GeofenceIds.outside("d-1"));
    assertEquals("d-1", GeofenceIds.destinationOf("dst:d-1:in"));
    assertEquals("d-1", GeofenceIds.destinationOf("dst:d-1:out"));
    assertNull(GeofenceIds.destinationOf("dst:d-1"));
    assertNull(GeofenceIds.destinationOf("otra"));
  }

  @Test
  public void registro_creaPermanenciaYSalidaConHisteresis() {
    List<Geofence> geofences =
        PlayGeofenceRegistrar.geofences(List.of(new GeofenceSpec("d-1", 19.37, -99.17, 150)));
    assertEquals(2, geofences.size());
    assertEquals("dst:d-1:in", geofences.get(0).getRequestId());
    assertEquals(150f, geofences.get(0).getRadius(), 0.01);
    assertEquals(Geofence.GEOFENCE_TRANSITION_DWELL, geofences.get(0).getTransitionTypes());
    assertEquals(PlayGeofenceRegistrar.DWELL_DELAY_MILLIS, geofences.get(0).getLoiteringDelay());
    assertEquals("dst:d-1:out", geofences.get(1).getRequestId());
    assertEquals(200f, geofences.get(1).getRadius(), 0.01);
    assertEquals(Geofence.GEOFENCE_TRANSITION_EXIT, geofences.get(1).getTransitionTypes());
    // Sin permiso de ubicación no se registra nada y la versión no se reporta como aplicada.
    assertFalse(new PlayGeofenceRegistrar(context).replaceAll(List.of()));
  }

  @Test
  public void cola_guardaEnOrdenYBorraLoProcesado() {
    queue.enqueue(DeviceEventQueue.GEOFENCE_EXIT, "d-1", Instant.parse("2026-11-14T14:00:00Z"), fix(), 70);
    queue.enqueue(DeviceEventQueue.GEOFENCE_DWELL, "d-1", Instant.parse("2026-11-14T13:40:00Z"), fix(), 72);
    queue.enqueue(DeviceEventQueue.GEOFENCE_NOT_AVAILABLE, null, Instant.parse("2026-11-14T15:00:00Z"), null, null);
    assertEquals(3, queue.size());

    List<DeviceEventEntity> batch = queue.nextBatch();
    assertEquals(DeviceEventQueue.GEOFENCE_DWELL, batch.get(0).type);

    ChildModeDtos.EventsRequest request = ChildModeMapper.events(batch);
    assertEquals(3, request.events.size());
    assertEquals("2026-11-14T13:40:00Z", request.events.get(0).occurredAt);
    assertEquals(19.371234, request.events.get(0).location.latitude, 1e-9);
    assertEquals(Integer.valueOf(72), request.events.get(0).batteryLevel);
    assertNull(request.events.get(2).location);

    ChildModeDtos.EventsResponse response = new ChildModeDtos.EventsResponse();
    response.accepted = List.of(batch.get(0).eventId);
    response.duplicates = List.of(batch.get(1).eventId);
    ChildModeDtos.RejectedDto rejected = new ChildModeDtos.RejectedDto();
    rejected.eventId = batch.get(2).eventId;
    rejected.code = "VAL-001";
    ChildModeDtos.RejectedDto anonymous = new ChildModeDtos.RejectedDto();
    response.rejected = List.of(rejected, anonymous);
    List<String> processed = ChildModeMapper.processed(response);
    assertEquals(3, processed.size());
    assertTrue(ChildModeMapper.processed(new ChildModeDtos.EventsResponse()).isEmpty());

    queue.remove(List.of());
    queue.remove(processed);
    assertEquals(0, queue.size());
    queue.enqueue(DeviceEventQueue.GEOFENCE_DWELL, "d-1", Instant.EPOCH, null, null);
    queue.clear();
    assertEquals(0, queue.size());
  }

  @Test
  public void mapeoDeGeocercas_omiteLasIncompletas() {
    ChildModeDtos.GeofencesDto dto = new ChildModeDtos.GeofencesDto();
    dto.configVersion = 7;
    assertTrue(ChildModeMapper.geofences(dto).geofences().isEmpty());
    ChildModeDtos.GeofenceDto valid = new ChildModeDtos.GeofenceDto();
    valid.destinationId = "d-1";
    valid.radiusMeters = 120;
    ChildModeDtos.GeofenceDto noId = new ChildModeDtos.GeofenceDto();
    noId.radiusMeters = 120;
    ChildModeDtos.GeofenceDto noRadius = new ChildModeDtos.GeofenceDto();
    noRadius.destinationId = "d-2";
    dto.geofences = List.of(valid, noId, noRadius);
    GeofenceConfig config = ChildModeMapper.geofences(dto);
    assertEquals(7, config.version());
    assertEquals(List.of(new GeofenceSpec("d-1", 0, 0, 120)), config.geofences());
  }

  @Test
  public void receptor_encolaPermanenciaSalidaYGeocercasNoDisponibles() {
    GeofenceBroadcastReceiver receiver = new GeofenceBroadcastReceiver();
    receiver.queue = queue;
    receiver.permissions = new PermissionChecker(context);
    receiver.clock = TestAppModule.CLOCK;
    receiver.executors = AppExecutors.direct();

    Intent unavailable = new Intent().putExtra("gms_error_code", GeofenceStatusCodes.GEOFENCE_NOT_AVAILABLE);
    assertTrue(receiver.handle(GeofencingEvent.fromIntent(unavailable)));
    Intent otherError = new Intent().putExtra("gms_error_code", GeofenceStatusCodes.GEOFENCE_TOO_MANY_GEOFENCES);
    assertFalse(receiver.handle(GeofencingEvent.fromIntent(otherError)));
    assertEquals(1, queue.size());
    assertEquals(DeviceEventQueue.GEOFENCE_NOT_AVAILABLE, queue.nextBatch().get(0).type);
    queue.clear();

    Location location = new Location("fused");
    location.setLatitude(19.371234);
    location.setLongitude(-99.178456);
    location.setAccuracy(15);
    location.setTime(Instant.parse("2026-11-14T13:41:00Z").toEpochMilli());
    Intent dwell = transition(Geofence.GEOFENCE_TRANSITION_DWELL, location, GeofenceIds.inside(FakeBackend.DESTINATION), "ajena");
    GeofencingEvent event = GeofencingEvent.fromIntent(dwell);
    assertTrue(receiver.handle(event));
    DeviceEventEntity queued = queue.nextBatch().get(0);
    assertEquals(DeviceEventQueue.GEOFENCE_DWELL, queued.type);
    assertEquals(FakeBackend.DESTINATION, queued.destinationId);
    assertEquals(Instant.parse("2026-11-14T13:41:00Z").toEpochMilli(), queued.occurredAtMillis);
    assertEquals(15.0, queued.accuracyMeters, 0.01);
    assertEquals(1, queue.size());

    assertTrue(receiver.handle(GeofencingEvent.fromIntent(
        transition(Geofence.GEOFENCE_TRANSITION_EXIT, null, GeofenceIds.outside(FakeBackend.DESTINATION)))));
    assertFalse(receiver.handle(GeofencingEvent.fromIntent(
        transition(Geofence.GEOFENCE_TRANSITION_ENTER, location, GeofenceIds.inside(FakeBackend.DESTINATION)))));
    assertEquals(2, queue.size());
    assertNull(GeofenceBroadcastReceiver.reading(null));
    assertFalse(GeofenceBroadcastReceiver.reading(location).isMock());
  }

  /** Intent con el formato con el que Play Services entrega una transición. */
  private static Intent transition(int type, Location location, String... requestIds) {
    ArrayList<byte[]> geofences = new ArrayList<>();
    for (String requestId : requestIds) {
      Geofence geofence =
          new Geofence.Builder()
              .setRequestId(requestId)
              .setCircularRegion(19.37, -99.17, 150)
              .setTransitionTypes(type)
              .setLoiteringDelay(1)
              .setExpirationDuration(Geofence.NEVER_EXPIRE)
              .build();
      Parcel parcel = Parcel.obtain();
      ((Parcelable) geofence).writeToParcel(parcel, 0);
      geofences.add(parcel.marshall());
      parcel.recycle();
    }
    return new Intent()
        .putExtra("com.google.android.location.intent.extra.transition", type)
        .putExtra("com.google.android.location.intent.extra.geofence_list", geofences)
        .putExtra("com.google.android.location.intent.extra.triggering_location", location);
  }
}
