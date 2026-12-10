package mx.saferoute.application.service;

import java.time.Instant;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import mx.saferoute.application.dto.HistoryItem;
import mx.saferoute.application.dto.InboxItem;
import mx.saferoute.application.dto.StatisticsBucket;
import mx.saferoute.application.port.ChildLock;
import mx.saferoute.application.port.ChildRepository;
import mx.saferoute.application.port.DataErasureScheduler;
import mx.saferoute.application.port.DestinationRepository;
import mx.saferoute.application.port.DeviceEventOutcome;
import mx.saferoute.application.port.DeviceEventRecord;
import mx.saferoute.application.port.DeviceEventStore;
import mx.saferoute.application.port.DeviceRepository;
import mx.saferoute.application.port.GeofenceSyncStore;
import mx.saferoute.application.port.NotificationPreferenceRepository;
import mx.saferoute.application.port.NotificationRepository;
import mx.saferoute.application.port.NotificationTaskScheduler;
import mx.saferoute.application.port.PairingAttemptLimiter;
import mx.saferoute.application.port.PairingCodeGenerator;
import mx.saferoute.application.port.PushMessage;
import mx.saferoute.application.port.PushResult;
import mx.saferoute.application.port.PushSender;
import mx.saferoute.application.port.PushTokenRepository;
import mx.saferoute.application.port.SafetyEventQueries;
import mx.saferoute.application.port.SafetyEventRepository;
import mx.saferoute.application.port.SessionTaskScheduler;
import mx.saferoute.application.port.WatchSessionRepository;
import mx.saferoute.domain.common.DisplayName;
import mx.saferoute.domain.common.LocationFix;
import mx.saferoute.domain.model.child.Child;
import mx.saferoute.domain.model.child.ChildId;
import mx.saferoute.domain.model.child.PairingCode;
import mx.saferoute.domain.model.destination.Destination;
import mx.saferoute.domain.model.destination.DestinationId;
import mx.saferoute.domain.model.device.Device;
import mx.saferoute.domain.model.device.DeviceId;
import mx.saferoute.domain.model.event.SafetyEvent;
import mx.saferoute.domain.model.event.SafetyEventId;
import mx.saferoute.domain.model.event.SafetyEventType;
import mx.saferoute.domain.model.family.FamilyGroup;
import mx.saferoute.domain.model.family.FamilyGroupId;
import mx.saferoute.domain.model.guardian.ConsentScope;
import mx.saferoute.domain.model.guardian.Email;
import mx.saferoute.domain.model.guardian.Guardian;
import mx.saferoute.domain.model.guardian.GuardianId;
import mx.saferoute.domain.model.notification.Notification;
import mx.saferoute.domain.model.notification.NotificationId;
import mx.saferoute.domain.model.notification.NotificationPreference;
import mx.saferoute.domain.model.session.VigilanceSettings;
import mx.saferoute.domain.model.session.WatchSession;
import mx.saferoute.domain.model.session.WatchSessionId;
import mx.saferoute.domain.model.session.WatchSessionStatus;
import org.jspecify.annotations.Nullable;

/**
 * Dobles en memoria de los puertos de FamilyService y ChildService; reutiliza los de
 * AccountService.
 */
final class FamilyServiceFakes {

  final AccountServiceFakes account = AccountServiceFakes.create();
  final InMemoryChildren children = new InMemoryChildren();
  final InMemoryDevices devices = new InMemoryDevices();
  final RecordingErasureScheduler erasureScheduler = new RecordingErasureScheduler();
  final QueuedPairingCodes pairingCodes = new QueuedPairingCodes();
  final CountingAttemptLimiter attemptLimiter = new CountingAttemptLimiter();
  final InMemoryDestinations destinations = new InMemoryDestinations();
  final InMemoryGeofenceSync geofenceSync = new InMemoryGeofenceSync();
  final InMemoryWatchSessions watchSessions = new InMemoryWatchSessions();
  final RecordingSessionTasks sessionTasks = new RecordingSessionTasks();
  final InMemorySafetyEvents safetyEvents = new InMemorySafetyEvents();
  final InMemoryDeviceEvents deviceEvents = new InMemoryDeviceEvents(devices);
  final RecordingChildLock childLock = new RecordingChildLock();
  final InMemoryNotifications notifications = new InMemoryNotifications(safetyEvents);
  final InMemoryPreferences preferences = new InMemoryPreferences();
  final InMemoryPushTokens pushTokens = new InMemoryPushTokens();
  final ScriptedPushSender pushSender = new ScriptedPushSender();
  final RecordingNotificationTasks notificationTasks = new RecordingNotificationTasks();
  final InMemorySafetyEventQueries eventQueries = new InMemorySafetyEventQueries(safetyEvents);
  final InMemoryLocationRequests locationRequests = new InMemoryLocationRequests();
  final InMemoryLocationSamples locationSamples = new InMemoryLocationSamples(deviceEvents);
  final RecordingVerificationTasks verificationTasks = new RecordingVerificationTasks();
  String currentNoticeVersion = AccountServiceFakes.NOTICE_VERSION;

  FamilyService service() {
    return new FamilyService(
        account.familyGroups,
        account.guardians,
        children,
        account.tokens,
        account.publisher,
        new AccountServiceFakes.DirectUnitOfWork(),
        account.clock);
  }

  ChildService childService() {
    return new ChildService(
        account.familyGroups,
        account.guardians,
        children,
        devices,
        now -> Optional.ofNullable(currentNoticeVersion),
        account.refreshTokens,
        account.tokenService,
        account.tokens,
        pairingCodes,
        content -> "data:image/png;base64,QR(" + content + ")",
        attemptLimiter,
        erasureScheduler,
        geofenceSync,
        account.publisher,
        new AccountServiceFakes.DirectUnitOfWork(),
        account.clock,
        ChildSettings.defaults());
  }

  VerificationService verificationService() {
    return new VerificationService(
        devices,
        destinations,
        watchSessions,
        deviceEvents,
        locationRequests,
        locationSamples,
        verificationTasks,
        pushSender,
        safetyEventService(),
        childLock,
        new AccountServiceFakes.DirectUnitOfWork(),
        account.clock,
        VigilanceSettings.defaults());
  }

  PreferenceService preferenceService() {
    return new PreferenceService(
        preferences,
        destinations,
        account.familyGroups,
        new AccountServiceFakes.DirectUnitOfWork());
  }

  ProfileService profileService() {
    return new ProfileService(
        account.guardians,
        now ->
            java.util.Optional.ofNullable(currentNoticeVersion)
                .map(version ->
                    new mx.saferoute.application.dto.PrivacyNoticeView(
                        version,
                        Instant.parse("2026-10-01T00:00:00Z"),
                        "https://example.com/aviso")),
        new AccountServiceFakes.DirectUnitOfWork(),
        account.clock);
  }

  /** Tutor dueño de un grupo con un menor y un destino semanal (escuela). */
  private int scenarioCount;

  record Scenario(Guardian guardian, FamilyGroup group, DestinationId destinationId) {}

  Scenario scenarioWithDestination() {
    Guardian owner = guardian("Owner" + (++scenarioCount));
    FamilyGroup group = groupOwnedBy(owner);
    var child =
        childService()
            .createChild(
                owner.id(),
                group.id(),
                new mx.saferoute.application.dto.CreateChildCommand("Sofía", 2016))
            .orElseThrow();
    var schedule =
        new mx.saferoute.application.dto.ScheduleCommand(
            "weekly",
            null,
            java.util.Set.of(java.time.DayOfWeek.MONDAY, java.time.DayOfWeek.FRIDAY),
            java.time.LocalTime.parse("07:00"),
            java.time.LocalTime.parse("14:00"),
            null,
            null);
    var destination =
        destinationService()
            .createDestination(
                owner.id(),
                group.id(),
                new mx.saferoute.application.dto.DestinationCommand(
                    "Escuela",
                    "school",
                    "Av. Insurgentes Sur 1234",
                    19.37,
                    -99.17,
                    null,
                    "America/Mexico_City",
                    List.of(child.childId().value()),
                    List.of(schedule)))
            .orElseThrow();
    return new Scenario(owner, group, destination.destinationId());
  }

  /** Tutor con correo verificado y consentimiento child_location de la versión vigente. */
  Guardian guardian(String name) {
    Instant now = account.clock.instant();
    Guardian guardian =
        Guardian.registerWithPassword(
            new Email(name.toLowerCase() + "@example.com"), "hashed", new DisplayName(name), now);
    guardian.verifyEmail(now);
    guardian.grantConsent(ConsentScope.TERMS, AccountServiceFakes.NOTICE_VERSION, now);
    guardian.grantConsent(ConsentScope.CHILD_LOCATION, AccountServiceFakes.NOTICE_VERSION, now);
    guardian.pullDomainEvents();
    account.guardians.save(guardian);
    return guardian;
  }

  /** Grupo con el tutor indicado como principal (lo que crea el registro, RF-010). */
  FamilyGroup groupOwnedBy(Guardian owner) {
    FamilyGroup group =
        FamilyGroup.create(
            new DisplayName("Familia " + owner.displayName().value()),
            owner.id(),
            account.clock.instant());
    group.pullDomainEvents();
    account.familyGroups.save(group);
    return group;
  }

  DestinationService destinationService() {
    return new DestinationService(
        account.familyGroups,
        children,
        destinations,
        devices,
        geofenceSync,
        watchSessionService(),
        account.publisher,
        new AccountServiceFakes.DirectUnitOfWork(),
        account.clock);
  }

  WatchSessionService watchSessionService() {
    return new WatchSessionService(
        destinations,
        watchSessions,
        sessionTasks,
        childLock,
        account.publisher,
        new AccountServiceFakes.DirectUnitOfWork(),
        account.clock);
  }

  SafetyEventService safetyEventService() {
    return new SafetyEventService(
        devices,
        destinations,
        watchSessions,
        safetyEvents,
        deviceEvents,
        childLock,
        notificationService(),
        account.publisher,
        new AccountServiceFakes.DirectUnitOfWork(),
        account.clock,
        VigilanceSettings.defaults());
  }

  HistoryService historyService() {
    return new HistoryService(
        account.familyGroups,
        children,
        eventQueries,
        new AccountServiceFakes.DirectUnitOfWork(),
        account.clock);
  }

  DashboardService dashboardService() {
    return new DashboardService(
        account.familyGroups,
        children,
        devices,
        watchSessions,
        eventQueries,
        new AccountServiceFakes.DirectUnitOfWork(),
        account.clock);
  }

  NotificationService notificationService() {
    return new NotificationService(
        safetyEvents,
        children,
        account.familyGroups,
        notifications,
        preferences,
        pushTokens,
        pushSender,
        notificationTasks,
        new AccountServiceFakes.DirectUnitOfWork(),
        account.clock);
  }

  DeviceService deviceService() {
    return new DeviceService(
        devices,
        geofenceSync,
        safetyEventService(),
        account.publisher,
        new AccountServiceFakes.DirectUnitOfWork(),
        account.clock);
  }

  static final class InMemoryDestinations implements DestinationRepository {
    final Map<DestinationId, Destination> byId = new LinkedHashMap<>();

    @Override
    public Optional<Destination> findById(DestinationId destinationId) {
      return Optional.ofNullable(byId.get(destinationId)).filter(Destination::isActive);
    }

    @Override
    public List<Destination> findByFamilyGroup(FamilyGroupId familyGroupId) {
      return byId.values().stream()
          .filter(Destination::isActive)
          .filter(destination -> destination.familyGroupId().equals(familyGroupId))
          .toList();
    }

    @Override
    public List<Destination> findAllWatchable() {
      return byId.values().stream().filter(Destination::isWatchable).toList();
    }

    @Override
    public List<Destination> findWatchableByChild(ChildId childId) {
      return byId.values().stream()
          .filter(Destination::isWatchable)
          .filter(destination -> destination.isAssignedTo(childId))
          .toList();
    }

    @Override
    public Map<ChildId, Long> countActiveByChild(
        Set<ChildId> childIds, @Nullable DestinationId excluding) {
      Map<ChildId, Long> counts = new HashMap<>();
      for (ChildId childId : childIds) {
        counts.put(
            childId,
            byId.values().stream()
                .filter(Destination::isWatchable)
                .filter(destination -> !destination.id().equals(excluding))
                .filter(destination -> destination.isAssignedTo(childId))
                .count());
      }
      return counts;
    }

    @Override
    public void save(Destination destination) {
      byId.put(destination.id(), destination);
    }
  }

  static final class InMemoryWatchSessions implements WatchSessionRepository {
    final Map<WatchSessionId, WatchSession> byId = new LinkedHashMap<>();

    @Override
    public Optional<WatchSession> findById(WatchSessionId watchSessionId) {
      return Optional.ofNullable(byId.get(watchSessionId));
    }

    @Override
    public Optional<ChildId> findChildId(WatchSessionId watchSessionId) {
      return findById(watchSessionId).map(WatchSession::childId);
    }

    @Override
    public Optional<WatchSession> findContaining(
        ChildId childId, DestinationId destinationId, Instant at) {
      return byId.values().stream()
          .filter(session -> session.childId().equals(childId))
          .filter(session -> session.destinationId().equals(destinationId))
          .filter(session -> session.window().contains(at))
          .min(Comparator.comparing((WatchSession session) -> !session.status().isOpen()));
    }

    @Override
    public List<WatchSession> findOpenByChild(ChildId childId) {
      return findOpen().stream().filter(session -> session.childId().equals(childId)).toList();
    }

    @Override
    public Optional<WatchSession> findNextScheduledByChild(ChildId childId, Instant after) {
      return byId.values().stream()
          .filter(session -> session.childId().equals(childId))
          .filter(session -> session.status() == WatchSessionStatus.SCHEDULED)
          .filter(session -> session.window().startsAt().isAfter(after))
          .min(Comparator.comparing(session -> session.window().startsAt()));
    }

    @Override
    public List<WatchSession> findOpen() {
      return byId.values().stream().filter(session -> session.status().isOpen()).toList();
    }

    @Override
    public List<WatchSession> findUnfinishedByDestination(DestinationId destinationId) {
      return byId.values().stream()
          .filter(session -> session.destinationId().equals(destinationId))
          .filter(session -> !session.status().isFinished())
          .toList();
    }

    @Override
    public boolean insertIfAbsent(WatchSession session) {
      boolean exists =
          byId.values().stream()
              .anyMatch(existing ->
                  existing.destinationScheduleId().equals(session.destinationScheduleId())
                      && existing.childId().equals(session.childId())
                      && existing.window().sessionDate().equals(session.window().sessionDate()));
      if (!exists) {
        byId.put(session.id(), session);
      }
      return !exists;
    }

    @Override
    public void save(WatchSession session) {
      byId.put(session.id(), session);
    }

    @Override
    public void delete(WatchSession session) {
      byId.remove(session.id());
    }
  }

  record ScheduledTask(String name, WatchSessionId watchSessionId, Instant at) {}

  static final class RecordingSessionTasks implements SessionTaskScheduler {
    final List<ScheduledTask> scheduled = new ArrayList<>();

    @Override
    public void scheduleWindowOpened(WatchSessionId watchSessionId, Instant at) {
      scheduled.add(new ScheduledTask("window-opened", watchSessionId, at));
    }

    @Override
    public void scheduleArrivalDeadline(WatchSessionId watchSessionId, Instant at) {
      scheduled.add(new ScheduledTask("arrival-deadline", watchSessionId, at));
    }

    @Override
    public void scheduleWindowClosed(WatchSessionId watchSessionId, Instant at) {
      scheduled.add(new ScheduledTask("window-closed", watchSessionId, at));
    }
  }

  static final class InMemorySafetyEvents implements SafetyEventRepository {
    final Map<String, SafetyEvent> byDedupKey = new LinkedHashMap<>();

    @Override
    public boolean insertIfAbsent(SafetyEvent event) {
      return byDedupKey.putIfAbsent(event.dedupKey().value(), event) == null;
    }

    @Override
    public Optional<SafetyEvent> findById(SafetyEventId safetyEventId) {
      return byDedupKey.values().stream()
          .filter(event -> event.id().equals(safetyEventId))
          .findFirst();
    }

    List<SafetyEvent> ofType(SafetyEventType type) {
      return byDedupKey.values().stream().filter(event -> event.type() == type).toList();
    }
  }

  static final class InMemoryDeviceEvents implements DeviceEventStore {
    final Map<UUID, DeviceEventRecord> records = new LinkedHashMap<>();
    final Map<UUID, DeviceEventOutcome> outcomes = new HashMap<>();
    private final InMemoryDevices devices;

    InMemoryDeviceEvents(InMemoryDevices devices) {
      this.devices = devices;
    }

    @Override
    public boolean insertIfAbsent(DeviceEventRecord event) {
      if (records.containsKey(event.eventId())) {
        return false;
      }
      records.put(event.eventId(), event);
      outcomes.put(event.eventId(), DeviceEventOutcome.PENDING);
      return true;
    }

    @Override
    public void markProcessed(UUID eventId, Instant occurredAt, DeviceEventOutcome outcome) {
      outcomes.put(eventId, outcome);
    }

    /** Lecturas de location_sample por menor (InMemoryLocationSamples). */
    final Map<ChildId, List<LocationFix>> samples = new HashMap<>();

    @Override
    public Optional<LocationFix> latestLocation(ChildId childId) {
      return java.util.stream.Stream.concat(
              records.values().stream()
                  .filter(record -> record.location() != null)
                  .filter(record -> devices.byId.get(record.deviceId()).childId().equals(childId))
                  .map(DeviceEventRecord::location),
              samples.getOrDefault(childId, List.of()).stream())
          .max(Comparator.comparing(LocationFix::capturedAt));
    }
  }

  static final class InMemoryNotifications implements NotificationRepository {
    final Map<NotificationId, Notification> byId = new LinkedHashMap<>();
    private final InMemorySafetyEvents events;

    InMemoryNotifications(InMemorySafetyEvents events) {
      this.events = events;
    }

    @Override
    public boolean insertIfAbsent(Notification notification) {
      boolean exists =
          byId.values().stream()
              .anyMatch(existing ->
                  existing.safetyEventId().equals(notification.safetyEventId())
                      && existing.guardianId().equals(notification.guardianId()));
      if (!exists) {
        byId.put(notification.id(), notification);
      }
      return !exists;
    }

    @Override
    public Optional<Notification> findById(NotificationId notificationId) {
      return Optional.ofNullable(byId.get(notificationId));
    }

    @Override
    public void save(Notification notification) {
      byId.put(notification.id(), notification);
    }

    @Override
    public List<InboxItem> findInbox(
        GuardianId guardianId, @Nullable NotificationId before, int limit) {
      return byId.values().stream()
          .filter(notification -> notification.guardianId().equals(guardianId))
          .filter(notification ->
              before == null || notification.id().value().compareTo(before.value()) < 0)
          .sorted(
              Comparator.comparing((Notification notification) -> notification.id().value())
                  .reversed())
          .limit(limit)
          .map(notification -> {
            SafetyEvent event = events.findById(notification.safetyEventId()).orElseThrow();
            return new InboxItem(
                notification.id(),
                event.id(),
                event.type(),
                event.childId(),
                event.destinationId().orElse(null),
                event.occurredAt(),
                notification.priority(),
                notification.status(),
                event.isLocationUnverified(),
                notification.readAt().orElse(null));
          })
          .toList();
    }

    List<Notification> forGuardian(GuardianId guardianId) {
      return byId.values().stream()
          .filter(notification -> notification.guardianId().equals(guardianId))
          .toList();
    }
  }

  /** Mismas reglas que las consultas SQL, sobre los eventos en memoria. */
  static final class InMemorySafetyEventQueries implements SafetyEventQueries {
    private final InMemorySafetyEvents events;

    InMemorySafetyEventQueries(InMemorySafetyEvents events) {
      this.events = events;
    }

    private java.util.stream.Stream<SafetyEvent> matching(
        Collection<ChildId> childIds,
        @Nullable DestinationId destinationId,
        Instant from,
        Instant to) {
      return events.byDedupKey.values().stream()
          .filter(event -> childIds.contains(event.childId()))
          .filter(event ->
              destinationId == null
                  || event.destinationId().map(destinationId::equals).orElse(false))
          .filter(event -> !event.occurredAt().isBefore(from) && event.occurredAt().isBefore(to));
    }

    @Override
    public List<HistoryItem> findHistory(
        Collection<ChildId> childIds,
        @Nullable DestinationId destinationId,
        Set<SafetyEventType> types,
        Instant from,
        Instant to,
        boolean isAscending,
        @Nullable Position after,
        int limit) {
      Comparator<SafetyEvent> order =
          Comparator.comparing(SafetyEvent::occurredAt).thenComparing(event -> event.id().value());
      if (!isAscending) {
        order = order.reversed();
      }
      Comparator<SafetyEvent> finalOrder = order;
      return matching(childIds, destinationId, from, to)
          .filter(event -> types.isEmpty() || types.contains(event.type()))
          .filter(event -> after == null || isAfter(event, after, isAscending))
          .sorted(finalOrder)
          .limit(limit)
          .map(event ->
              new HistoryItem(
                  event.id(),
                  event.type(),
                  event.childId(),
                  event.destinationId().orElse(null),
                  event.occurredAt(),
                  event
                      .detectedBy()
                      .map(by -> by.name().toLowerCase(java.util.Locale.ROOT))
                      .orElse(null),
                  event.isLocationUnverified(),
                  event.location().isPresent(),
                  event.actorGuardianId().orElse(null)))
          .toList();
    }

    private static boolean isAfter(SafetyEvent event, Position after, boolean isAscending) {
      int byTime = event.occurredAt().compareTo(after.occurredAt());
      int comparison = byTime != 0 ? byTime : event.id().value().compareTo(after.safetyEventId());
      return isAscending ? comparison > 0 : comparison < 0;
    }

    @Override
    public Map<SafetyEventType, Long> countByType(
        Collection<ChildId> childIds, Instant from, Instant to) {
      return matching(childIds, null, from, to)
          .collect(
              java.util.stream.Collectors.groupingBy(
                  SafetyEvent::type, java.util.stream.Collectors.counting()));
    }

    @Override
    public List<StatisticsBucket> countByPeriod(
        Collection<ChildId> childIds,
        @Nullable DestinationId destinationId,
        StatisticsBucket.Period period,
        java.time.ZoneId zone,
        Instant from,
        Instant to) {
      Map<java.time.LocalDate, Map<SafetyEventType, Long>> grouped =
          matching(childIds, destinationId, from, to)
              .collect(
                  java.util.stream.Collectors.groupingBy(
                      event ->
                          DashboardService.periodStart(
                              event.occurredAt().atZone(zone).toLocalDate(), period),
                      java.util.stream.Collectors.groupingBy(
                          SafetyEvent::type, java.util.stream.Collectors.counting())));
      return grouped.entrySet().stream()
          .map(entry -> new StatisticsBucket(entry.getKey(), entry.getValue()))
          .toList();
    }
  }

  static final class InMemoryPreferences implements NotificationPreferenceRepository {
    final List<NotificationPreference> stored = new ArrayList<>();

    @Override
    public List<NotificationPreference> findFor(
        Collection<GuardianId> guardianIds, SafetyEventType type) {
      return stored.stream()
          .filter(preference ->
              guardianIds.contains(preference.guardianId()) && preference.eventType() == type)
          .toList();
    }

    @Override
    public List<NotificationPreference> findByGuardian(GuardianId guardianId) {
      return stored.stream()
          .filter(preference -> preference.guardianId().equals(guardianId))
          .toList();
    }

    @Override
    public void saveAll(List<NotificationPreference> preferences) {
      for (NotificationPreference preference : preferences) {
        stored.removeIf(existing ->
            existing.guardianId().equals(preference.guardianId())
                && java.util.Objects.equals(existing.destinationId(), preference.destinationId())
                && existing.eventType() == preference.eventType());
        stored.add(preference);
      }
    }
  }

  static final class InMemoryPushTokens implements PushTokenRepository {
    final Map<String, GuardianId> owners = new LinkedHashMap<>();
    final Set<String> invalidated = new HashSet<>();

    @Override
    public void register(GuardianId guardianId, String token, Instant now) {
      owners.put(token, guardianId);
      invalidated.remove(token);
    }

    @Override
    public void unregister(GuardianId guardianId, String token) {
      owners.remove(token, guardianId);
    }

    @Override
    public List<String> findActive(GuardianId guardianId) {
      return owners.entrySet().stream()
          .filter(
              entry -> entry.getValue().equals(guardianId) && !invalidated.contains(entry.getKey()))
          .map(Map.Entry::getKey)
          .toList();
    }

    @Override
    public void invalidate(String token, Instant now) {
      invalidated.add(token);
    }
  }

  /** Responde SENT salvo para los tokens con un resultado programado. */
  static final class InMemoryLocationRequests
      implements mx.saferoute.application.port.LocationRequestStore {
    final Map<UUID, PendingRequest> pending = new LinkedHashMap<>();
    final Map<UUID, String> status = new LinkedHashMap<>();

    @Override
    public UUID create(ChildId childId, String reason, @Nullable WatchSessionId watchSessionId) {
      UUID id = UUID.randomUUID();
      pending.put(id, new PendingRequest(id, childId, reason, watchSessionId));
      status.put(id, "pending");
      return id;
    }

    @Override
    public Optional<PendingRequest> findPending(UUID locationRequestId) {
      return "pending".equals(status.get(locationRequestId))
          ? Optional.of(pending.get(locationRequestId))
          : Optional.empty();
    }

    @Override
    public boolean markFulfilled(UUID locationRequestId, Instant at) {
      return transition(locationRequestId, "fulfilled");
    }

    @Override
    public boolean markTimedOut(UUID locationRequestId, Instant at) {
      return transition(locationRequestId, "timed_out");
    }

    private boolean transition(UUID id, String next) {
      if (!"pending".equals(status.get(id))) {
        return false;
      }
      status.put(id, next);
      return true;
    }
  }

  static final class InMemoryLocationSamples
      implements mx.saferoute.application.port.LocationSampleStore {
    final List<String> sources = new ArrayList<>();
    private final InMemoryDeviceEvents events;

    InMemoryLocationSamples(InMemoryDeviceEvents events) {
      this.events = events;
    }

    @Override
    public void save(
        DeviceId deviceId,
        ChildId childId,
        @Nullable UUID locationRequestId,
        String source,
        LocationFix fix) {
      sources.add(source);
      events.samples.computeIfAbsent(childId, id -> new ArrayList<>()).add(fix);
    }
  }

  /** Tareas del ciclo de verificación programadas, en orden. */
  static final class RecordingVerificationTasks
      implements mx.saferoute.application.port.VerificationTaskScheduler {
    record Scheduled(
        String name,
        WatchSessionId watchSessionId,
        int cycle,
        @Nullable UUID requestId,
        Instant at) {}

    final List<Scheduled> scheduled = new ArrayList<>();

    @Override
    public void scheduleVerificationDue(WatchSessionId watchSessionId, int cycle, Instant at) {
      scheduled.add(new Scheduled("verification-due", watchSessionId, cycle, null, at));
    }

    @Override
    public void scheduleVerificationTimeout(
        WatchSessionId watchSessionId, int cycle, UUID locationRequestId, Instant at) {
      scheduled.add(
          new Scheduled("verification-timeout", watchSessionId, cycle, locationRequestId, at));
    }

    @Override
    public void scheduleDepartureConfirmation(WatchSessionId watchSessionId, Instant at) {
      scheduled.add(new Scheduled("departure-confirmation", watchSessionId, 0, null, at));
    }

    Scheduled last() {
      return scheduled.getLast();
    }
  }

  static final class ScriptedPushSender implements PushSender {
    final List<PushMessage> sent = new ArrayList<>();
    final Map<String, PushResult> scripted = new HashMap<>();
    private int counter;

    @Override
    public PushResult send(PushMessage message) {
      sent.add(message);
      return scripted.getOrDefault(message.token(), PushResult.sent("msg-" + ++counter));
    }
  }

  static final class RecordingNotificationTasks implements NotificationTaskScheduler {
    final List<NotificationId> scheduled = new ArrayList<>();

    @Override
    public void scheduleDispatch(NotificationId notificationId) {
      scheduled.add(notificationId);
    }
  }

  static final class RecordingChildLock implements ChildLock {
    final List<ChildId> locked = new ArrayList<>();

    @Override
    public void lock(ChildId childId) {
      locked.add(childId);
    }
  }

  static final class InMemoryGeofenceSync implements GeofenceSyncStore {
    final Map<ChildId, Integer> childVersions = new HashMap<>();
    final Map<DestinationId, Map<ChildId, Integer>> required = new HashMap<>();

    @Override
    public int bumpChildVersion(ChildId childId) {
      return childVersions.merge(childId, 1, Integer::sum);
    }

    @Override
    public int currentChildVersion(ChildId childId) {
      return childVersions.getOrDefault(childId, 0);
    }

    @Override
    public void recordRequiredVersion(
        DestinationId destinationId, ChildId childId, int childVersion) {
      required.computeIfAbsent(destinationId, id -> new HashMap<>()).put(childId, childVersion);
    }

    @Override
    public Map<ChildId, Integer> requiredVersions(DestinationId destinationId) {
      return Map.copyOf(required.getOrDefault(destinationId, Map.of()));
    }
  }

  static final class InMemoryChildren implements ChildRepository {
    final Map<ChildId, Child> byId = new LinkedHashMap<>();

    @Override
    public Optional<Child> findById(ChildId childId) {
      return Optional.ofNullable(byId.get(childId)).filter(child -> !child.isRemovalRequested());
    }

    @Override
    public List<Child> findByFamilyGroup(FamilyGroupId familyGroupId) {
      return byId.values().stream()
          .filter(child -> child.familyGroupId().equals(familyGroupId))
          .filter(child -> !child.isRemovalRequested())
          .toList();
    }

    @Override
    public Optional<Child> findByRedeemablePairingCodeHashForUpdate(String codeHash) {
      return byId.values().stream()
          .filter(child -> !child.isRemovalRequested())
          .filter(
              child -> child.pairingCodes().stream().anyMatch(code -> isRedeemable(code, codeHash)))
          .findFirst();
    }

    @Override
    public boolean isPairingCodeHashInUse(String codeHash) {
      return byId.values().stream()
          .flatMap(child -> child.pairingCodes().stream())
          .anyMatch(code -> isRedeemable(code, codeHash));
    }

    private static boolean isRedeemable(PairingCode code, String codeHash) {
      return code.codeHash().equals(codeHash) && code.isActive() && code.redeemedAt().isEmpty();
    }

    @Override
    public void save(Child child) {
      byId.put(child.id(), child);
    }
  }

  static final class InMemoryDevices implements DeviceRepository {
    final Map<DeviceId, Device> byId = new LinkedHashMap<>();

    @Override
    public Optional<Device> findById(DeviceId deviceId) {
      return Optional.ofNullable(byId.get(deviceId));
    }

    @Override
    public Optional<Device> findActiveByChild(ChildId childId) {
      return byId.values().stream()
          .filter(device -> device.childId().equals(childId) && device.isActive())
          .findFirst();
    }

    @Override
    public void save(Device device) {
      byId.put(device.id(), device);
    }

    long activeCount(ChildId childId) {
      return byId.values().stream()
          .filter(device -> device.childId().equals(childId) && device.isActive())
          .count();
    }
  }

  /** Devuelve los códigos encolados en orden y después una secuencia predecible. */
  static final class QueuedPairingCodes implements PairingCodeGenerator {
    final Deque<String> queued = new ArrayDeque<>();
    private int counter = 100_000;

    @Override
    public String generate() {
      return queued.isEmpty() ? String.valueOf(++counter) : queued.removeFirst();
    }
  }

  /**
   * Bloquea tras el máximo de fallos sin ventana de tiempo; la ventana se prueba en el adaptador.
   */
  static final class CountingAttemptLimiter implements PairingAttemptLimiter {
    final Map<String, Integer> failures = new HashMap<>();

    @Override
    public boolean isBlocked(String clientKey, Instant now) {
      return failures.getOrDefault(clientKey, 0) >= ChildSettings.defaults().maxPairingFailures();
    }

    @Override
    public void recordFailure(String clientKey, Instant now) {
      failures.merge(clientKey, 1, Integer::sum);
    }

    @Override
    public void reset(String clientKey) {
      failures.remove(clientKey);
    }
  }

  static final class RecordingErasureScheduler implements DataErasureScheduler {
    final List<ChildId> scheduled = new ArrayList<>();

    @Override
    public void scheduleChildErasure(ChildId childId, Instant now) {
      scheduled.add(childId);
    }
  }

  private FamilyServiceFakes() {}

  static FamilyServiceFakes create() {
    return new FamilyServiceFakes();
  }
}
