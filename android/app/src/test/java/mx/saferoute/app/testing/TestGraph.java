package mx.saferoute.app.testing;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import mx.saferoute.app.core.account.AccountRepository;
import mx.saferoute.app.core.account.PushRegistration;
import mx.saferoute.app.core.auth.Session;
import mx.saferoute.app.core.auth.SessionManager;
import mx.saferoute.app.core.data.AppExecutors;
import mx.saferoute.app.core.data.FakeDashboardDao;
import mx.saferoute.app.feature.children.data.ChildrenRepository;
import mx.saferoute.app.feature.destinations.data.DestinationsRepository;
import mx.saferoute.app.feature.family.data.FamilyRepository;

/** Repositorios reales sobre {@link FakeBackend}, con ejecutores directos. */
public final class TestGraph {

  public static final Clock CLOCK = TestAppModule.CLOCK;

  public final FakeBackend backend = new FakeBackend();
  public final InMemoryKeyValueStore store = new InMemoryKeyValueStore();
  public final SessionManager session = new SessionManager(store);
  public final List<String> pushEvents = new ArrayList<>();
  public final PushRegistration push =
      new PushRegistration() {
        @Override
        public void onSignedIn() {
          pushEvents.add("in");
        }

        @Override
        public void onSignedOut() {
          pushEvents.add("out");
        }
      };
  public final AppExecutors executors = AppExecutors.direct();
  public final mx.saferoute.app.feature.childmode.data.DeviceSessionStore deviceSession =
      new mx.saferoute.app.feature.childmode.data.DeviceSessionStore(store);
  public final FakeDashboardDao dashboardDao = new FakeDashboardDao();
  public final AccountRepository account = new AccountRepository(backend.account, session, push);
  public final FamilyRepository family = new FamilyRepository(backend.family);
  public final ChildrenRepository children = new ChildrenRepository(backend.childrenRemote, dashboardDao);
  public final DestinationsRepository destinations = new DestinationsRepository(backend.destinationsRemote);

  /** Sesión iniciada de Laura con el grupo elegido. */
  public TestGraph signedIn() {
    session.start(
        new Session(
            FakeBackend.GUARDIAN,
            "Laura",
            "laura@example.com",
            "access-1",
            Instant.parse("2026-11-14T18:15:00Z"),
            "refresh-1",
            FakeBackend.GROUP));
    return this;
  }
}
