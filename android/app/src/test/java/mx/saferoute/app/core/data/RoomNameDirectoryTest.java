package mx.saferoute.app.core.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import java.time.ZoneId;
import org.junit.Test;

/** Nombres de los avisos desde la caché de Room (QA-NTF-02). */
public class RoomNameDirectoryTest {

  @Test
  public void nombres_enCache_seResuelvenYSinoSonNulos() {
    FakeDashboardDao dao = new FakeDashboardDao();
    ChildStatusEntity child = new ChildStatusEntity();
    child.childId = "c1";
    child.familyGroupId = "g";
    child.displayName = "Sofía";
    dao.children.put("c1", child);
    DestinationNameEntity school = new DestinationNameEntity();
    school.destinationId = "d1";
    school.familyGroupId = "g";
    school.name = "Escuela";
    school.timeZoneId = "America/Mexico_City";
    dao.destinations.put("d1", school);
    DestinationNameEntity broken = new DestinationNameEntity();
    broken.destinationId = "d2";
    broken.timeZoneId = "Marte/Olympus";
    dao.destinations.put("d2", broken);
    RoomNameDirectory directory = new RoomNameDirectory(dao);

    assertEquals("Sofía", directory.childName("c1"));
    assertEquals("Escuela", directory.destinationName("d1"));
    assertEquals(ZoneId.of("America/Mexico_City"), directory.destinationZone("d1"));
    assertNull(directory.destinationZone("d2"));
    assertNull(directory.childName("otro"));
    assertNull(directory.destinationName("otro"));
    assertNull(directory.destinationZone("otro"));
  }
}
