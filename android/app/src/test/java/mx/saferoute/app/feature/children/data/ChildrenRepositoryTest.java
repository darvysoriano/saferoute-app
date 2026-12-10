package mx.saferoute.app.feature.children.data;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.io.IOException;
import java.time.Instant;
import java.util.List;
import mx.saferoute.app.core.data.ChildStatusEntity;
import mx.saferoute.app.core.data.FakeDashboardDao;
import mx.saferoute.app.core.data.LoadError;
import mx.saferoute.app.testing.FakeBackend;
import org.junit.Test;

/** Menores y vinculación (RF-014 a RF-016, RF-019). */
public class ChildrenRepositoryTest {

  private final FakeBackend backend = new FakeBackend();
  private final FakeDashboardDao dao = new FakeDashboardDao();
  private final ChildrenRepository repository = new ChildrenRepository(backend.childrenRemote, dao);

  @Test
  public void children_vinculacionSaleDelPanelGuardado() {
    ChildStatusEntity status = new ChildStatusEntity();
    status.childId = FakeBackend.CHILD;
    status.hasDevice = true;
    dao.children.put(status.childId, status);
    backend.children.add(new ChildrenDtos.ChildDto());

    List<Child> children = repository.children(FakeBackend.GROUP).value();

    assertEquals(1, children.size());
    assertTrue(children.get(0).isPaired());
    assertEquals(Integer.valueOf(2016), children.get(0).birthYear());
  }

  @Test
  public void save_creaEditaYBorra() {
    Child leo = repository.save(FakeBackend.GROUP, null, " Leo ", null).value();
    assertEquals("Leo", leo.displayName());
    assertFalse(leo.isPaired());
    Child edited = repository.save(FakeBackend.GROUP, leo.childId(), "Leonardo", 2018).value();
    assertEquals(Integer.valueOf(2018), edited.birthYear());
    assertTrue(repository.delete(leo.childId()).value());
    assertTrue(repository.unpair(FakeBackend.CHILD).value());
    assertEquals(List.of("createChild", "updateChild", "deleteChild", "unpair"), backend.calls);
  }

  @Test
  public void pairingCode_decodificaElQr() {
    PairingCode code = repository.pairingCode(FakeBackend.CHILD).value();
    assertEquals("K7Q2M9", code.code());
    assertEquals(Instant.parse("2026-11-14T12:15:00Z"), code.expiresAt());
    assertArrayEquals(
        new byte[] {(byte) 0x89, 'P', 'N', 'G', 13, 10, 26, 10}, java.util.Arrays.copyOf(code.qrPng(), 8));
    assertNull(ChildrenRepository.png(null));
    assertNull(ChildrenRepository.png("https://x"));
    assertNull(ChildrenRepository.png("data:image/png;base64,@@@"));
  }

  @Test
  public void errores_seDevuelvenComoOutcome() {
    backend.failure = FakeBackend.http(403, "PRV-001");
    assertEquals("PRV-001", repository.save(FakeBackend.GROUP, null, "Leo", null).problemCode());
    backend.failure = new IOException("sin red");
    assertEquals(LoadError.OFFLINE, repository.children(FakeBackend.GROUP).error());
    assertFalse(repository.delete("c").isSuccess());
    assertFalse(repository.unpair("c").isSuccess());
    assertFalse(repository.pairingCode("c").isSuccess());
  }

  @Test
  public void respuestasIncompletas_sonErrorDeServidor() {
    ChildrenRemote broken =
        new ChildrenRemote() {
          @Override
          public List<ChildrenDtos.ChildDto> children(String familyGroupId) {
            return List.of();
          }

          @Override
          public ChildrenDtos.ChildDto create(String familyGroupId, String displayName, Integer birthYear) {
            return new ChildrenDtos.ChildDto();
          }

          @Override
          public ChildrenDtos.ChildDto update(String childId, String displayName, Integer birthYear) {
            return new ChildrenDtos.ChildDto();
          }

          @Override
          public void delete(String childId) {}

          @Override
          public ChildrenDtos.PairingCodeDto pairingCode(String childId) {
            ChildrenDtos.PairingCodeDto dto = new ChildrenDtos.PairingCodeDto();
            dto.pairingCode = "X";
            dto.expiresAt = "mañana";
            return dto;
          }

          @Override
          public void unpair(String childId) {}
        };
    ChildrenRepository repository = new ChildrenRepository(broken, dao);
    assertEquals(LoadError.SERVER, repository.save("g", null, "Leo", null).error());
    assertEquals(LoadError.SERVER, repository.pairingCode("c").error());
    ChildrenRemote noCode =
        new ChildrenRemote() {
          @Override
          public List<ChildrenDtos.ChildDto> children(String familyGroupId) {
            return List.of();
          }

          @Override
          public ChildrenDtos.ChildDto create(String familyGroupId, String displayName, Integer birthYear) {
            return new ChildrenDtos.ChildDto();
          }

          @Override
          public ChildrenDtos.ChildDto update(String childId, String displayName, Integer birthYear) {
            return new ChildrenDtos.ChildDto();
          }

          @Override
          public void delete(String childId) {}

          @Override
          public ChildrenDtos.PairingCodeDto pairingCode(String childId) {
            return new ChildrenDtos.PairingCodeDto();
          }

          @Override
          public void unpair(String childId) {}
        };
    assertEquals(LoadError.SERVER, new ChildrenRepository(noCode, dao).pairingCode("c").error());
  }
}
