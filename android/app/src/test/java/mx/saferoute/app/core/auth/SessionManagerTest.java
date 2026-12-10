package mx.saferoute.app.core.auth;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import androidx.arch.core.executor.testing.InstantTaskExecutorRule;
import java.time.Instant;
import mx.saferoute.app.testing.InMemoryKeyValueStore;
import org.junit.Rule;
import org.junit.Test;

/** Sesión del tutor: tokens, grupo elegido y aviso de inicio y fin (SDD §5.2). */
public class SessionManagerTest {

  @Rule public InstantTaskExecutorRule instant = new InstantTaskExecutorRule();

  private final InMemoryKeyValueStore store = new InMemoryKeyValueStore();

  private static Session laura(String group) {
    return new Session("g-1", "Laura", "laura@example.com", "a1", Instant.parse("2026-11-14T12:00:00Z"), "r1", group);
  }

  @Test
  public void start_guardaYRecuperaLaSesion() {
    SessionManager manager = new SessionManager(store);
    assertFalse(manager.signedIn().getValue());
    assertNull(manager.session());

    manager.start(laura("fg-1"));

    assertTrue(manager.signedIn().getValue());
    assertEquals(laura("fg-1"), manager.session());
    assertEquals("a1", manager.currentAccessToken());
    assertEquals("r1", manager.refreshToken());
    assertEquals("fg-1", manager.familyGroupId());
    assertTrue(new SessionManager(store).signedIn().getValue());
  }

  @Test
  public void tokensNombreYGrupo_seActualizan() {
    SessionManager manager = new SessionManager(store);
    manager.start(laura(null));

    manager.updateTokens("a2", Instant.parse("2026-11-14T13:00:00Z"), "r2");
    manager.updateDisplayName("Laura M.");
    manager.selectGroup("fg-2");

    Session session = manager.session();
    assertEquals("a2", session.accessToken());
    assertEquals("r2", session.refreshToken());
    assertEquals("Laura M.", session.displayName());
    assertEquals("fg-2", session.familyGroupId());
  }

  @Test
  public void clear_borraYAvisaSoloSiHabiaSesion() {
    SessionManager manager = new SessionManager(store);
    manager.clear();
    assertFalse(manager.signedIn().getValue());

    manager.start(laura("fg-1"));
    manager.clear();

    assertFalse(manager.signedIn().getValue());
    assertNull(manager.session());
    assertTrue(store.values.isEmpty());
  }

  @Test
  public void session_datosIncompletosOCorruptos_esNula() {
    SessionManager manager = new SessionManager(store);
    manager.start(laura("fg-1"));
    store.values.put(SessionManager.ACCESS_EXPIRES_AT, "mañana");
    assertNull(manager.session());
    store.values.remove(SessionManager.ACCESS_EXPIRES_AT);
    assertNull(manager.session());
    store.values.put(SessionManager.ACCESS_EXPIRES_AT, "2026-11-14T12:00:00Z");
    store.values.remove(SessionManager.DISPLAY_NAME);
    store.values.remove(SessionManager.EMAIL);
    assertEquals("", manager.session().displayName());
    assertEquals("", manager.session().email());
  }
}
