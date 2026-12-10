package mx.saferoute.app.testing;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import mx.saferoute.app.core.account.AccountDtos;
import mx.saferoute.app.core.account.AccountRemote;
import mx.saferoute.app.core.network.RemoteException;
import mx.saferoute.app.feature.children.data.ChildrenDtos;
import mx.saferoute.app.feature.children.data.ChildrenRemote;
import mx.saferoute.app.feature.dashboard.data.DashboardDtos;
import mx.saferoute.app.feature.dashboard.data.DashboardRemote;
import mx.saferoute.app.feature.destinations.data.DestinationDtos;
import mx.saferoute.app.feature.destinations.data.DestinationsRemote;
import mx.saferoute.app.feature.events.data.HistoryDto;
import mx.saferoute.app.feature.events.data.HistoryRemote;
import mx.saferoute.app.feature.family.data.FamilyDtos;
import mx.saferoute.app.feature.family.data.FamilyRemote;

/**
 * Servidor simulado en memoria con un tutor (Laura), un grupo, un menor (Sofía) y un destino. Las
 * fuentes remotas de la app lo consultan en las pruebas; {@link #failure} hace fallar todas las
 * llamadas, y {@link #calls} registra cada operación.
 */
public final class FakeBackend {

  public static final String GUARDIAN = "g-laura";
  public static final String GROUP = "fg-1";
  public static final String CHILD = "c-sofia";
  public static final String DESTINATION = "d-escuela";
  public static final String NOTICE = "2026-10";
  public static final String GOOGLE_ID_TOKEN = "google-id-token";
  public static final String EMAIL_TOKEN = "email-token";
  public static final String INVITATION_TOKEN = "inv-token";
  public static final String INVITED_GROUP = "fg-2";
  /** PNG válido de 1×1 píxeles. */
  public static final String PNG_1X1 =
      "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mNkYAAAAAYAAjCB0C8AAAAASUVORK5CYII=";

  public IOException failure;
  public final List<String> calls = new ArrayList<>();
  public List<String> pendingConsents = new ArrayList<>();
  public final List<FamilyDtos.GroupSummaryDto> groups = new ArrayList<>();
  public final List<ChildrenDtos.ChildDto> children = new ArrayList<>();
  public final List<DestinationDtos.DestinationDto> destinations = new ArrayList<>();
  public final List<AccountDtos.PreferenceDto> preferences = new ArrayList<>();
  public String displayName = "Laura";
  public boolean isEmailVerified = true;
  public boolean isGoogleAccountNew;
  public String groupName = "Familia Martínez";

  public FakeBackend() {
    groups.add(group(GROUP, "Familia Martínez", "owner"));
    children.add(child(CHILD, "Sofía", 2016));
    destinations.add(destination(DESTINATION, "Escuela", "active"));
    preferences.add(preference("ARRIVAL", true, false));
    preferences.add(preference("DEPARTURE", true, true));
  }

  public static FamilyDtos.GroupSummaryDto group(String id, String name, String role) {
    FamilyDtos.GroupSummaryDto dto = new FamilyDtos.GroupSummaryDto();
    dto.familyGroupId = id;
    dto.name = name;
    dto.role = role;
    dto.memberCount = 2;
    return dto;
  }

  public static ChildrenDtos.ChildDto child(String id, String name, Integer year) {
    ChildrenDtos.ChildDto dto = new ChildrenDtos.ChildDto();
    dto.childId = id;
    dto.displayName = name;
    dto.birthYear = year;
    return dto;
  }

  public static DestinationDtos.DestinationDto destination(String id, String name, String status) {
    DestinationDtos.DestinationDto dto = new DestinationDtos.DestinationDto();
    dto.destinationId = id;
    dto.name = name;
    dto.icon = "school";
    dto.latitude = 19.37;
    dto.longitude = -99.17;
    dto.radiusMeters = 150;
    dto.timeZoneId = "America/Mexico_City";
    dto.childIds = List.of(CHILD);
    dto.status = status;
    DestinationDtos.ScheduleDto schedule = new DestinationDtos.ScheduleDto();
    schedule.recurrenceType = "weekly";
    schedule.daysOfWeek = List.of("MONDAY", "FRIDAY");
    schedule.windowStartTime = "07:00:00";
    schedule.windowEndTime = "14:00:00";
    schedule.expectedArrivalTime = "07:45:00";
    schedule.toleranceMinutes = 15;
    dto.schedules = List.of(schedule);
    DestinationDtos.SyncDto sync = new DestinationDtos.SyncDto();
    sync.childId = CHILD;
    sync.status = "pending";
    dto.syncStatus = List.of(sync);
    return dto;
  }

  public static AccountDtos.PreferenceDto preference(String type, boolean enabled, boolean priority) {
    AccountDtos.PreferenceDto dto = new AccountDtos.PreferenceDto();
    dto.eventType = type;
    dto.isEnabled = enabled;
    dto.isPriority = priority;
    dto.isDefault = true;
    return dto;
  }

  private void check(String call) throws IOException {
    calls.add(call);
    if (failure != null) {
      throw failure;
    }
  }

  public static RemoteException http(int status, String code) {
    return new RemoteException(status, "HTTP " + status, code);
  }

  // --------------------------------------------------------------------------------- cuenta

  public final AccountRemote account =
      new AccountRemote() {
        @Override
        public AccountDtos.AuthResponse login(String email, String password) throws IOException {
          check("login");
          if (!"Escuela2026".equals(password)) {
            throw http(401, "AUT-001");
          }
          return auth(email);
        }

        @Override
        public AccountDtos.AuthResponse register(
            String name, String email, String password, String noticeVersion) throws IOException {
          check("register");
          displayName = name;
          return auth(email);
        }

        @Override
        public AccountDtos.TokensDto refresh(String refreshToken) throws IOException {
          check("refresh");
          return tokens("access-2", "refresh-2");
        }

        @Override
        public void logout(String refreshToken) throws IOException {
          check("logout");
        }

        @Override
        public AccountDtos.AuthResponse google(String idToken, String noticeVersion) throws IOException {
          check("google");
          if (!GOOGLE_ID_TOKEN.equals(idToken)) {
            throw http(401, "AUT-001");
          }
          if (isGoogleAccountNew && noticeVersion == null) {
            throw http(403, "PRV-001");
          }
          return auth("laura@example.com");
        }

        @Override
        public void verifyEmail(String token) throws IOException {
          check("verifyEmail:" + token);
          if (!EMAIL_TOKEN.equals(token)) {
            throw http(400, "AUT-006");
          }
          isEmailVerified = true;
        }

        @Override
        public void resetPassword(String token, String newPassword) throws IOException {
          check("resetPassword:" + token);
          if (!EMAIL_TOKEN.equals(token)) {
            throw http(400, "AUT-006");
          }
        }

        @Override
        public void forgotPassword(String email) throws IOException {
          check("forgot");
        }

        @Override
        public void resendVerification() throws IOException {
          check("resend");
        }

        @Override
        public AccountDtos.NoticeDto privacyNotice() throws IOException {
          check("notice");
          AccountDtos.NoticeDto dto = new AccountDtos.NoticeDto();
          dto.version = NOTICE;
          dto.url = "https://example.com/aviso";
          return dto;
        }

        @Override
        public AccountDtos.ProfileDto profile() throws IOException {
          check("profile");
          return profileDto();
        }

        @Override
        public AccountDtos.ProfileDto updateDisplayName(String name) throws IOException {
          check("rename");
          displayName = name;
          return profileDto();
        }

        @Override
        public void deleteAccount() throws IOException {
          check("delete");
        }

        @Override
        public AccountDtos.ProfileDto grantConsents(String version, List<String> scopes) throws IOException {
          check("consents");
          pendingConsents.removeAll(scopes);
          return profileDto();
        }

        @Override
        public AccountDtos.PreferencesDto preferences() throws IOException {
          check("preferences");
          return preferencesDto();
        }

        @Override
        public AccountDtos.PreferencesDto updatePreferences(List<AccountDtos.PreferenceDto> changes)
            throws IOException {
          check("updatePreferences");
          for (AccountDtos.PreferenceDto change : changes) {
            preferences.removeIf(p -> p.eventType.equals(change.eventType));
            change.isDefault = false;
            preferences.add(change);
          }
          return preferencesDto();
        }
      };

  public AccountDtos.AuthResponse auth(String email) {
    AccountDtos.AuthResponse response = new AccountDtos.AuthResponse();
    AccountDtos.GuardianDto guardian = new AccountDtos.GuardianDto();
    guardian.guardianId = GUARDIAN;
    guardian.email = email;
    guardian.displayName = displayName;
    guardian.isEmailVerified = isEmailVerified;
    response.guardian = guardian;
    response.familyGroupId = GROUP;
    response.tokens = tokens("access-1", "refresh-1");
    return response;
  }

  public static AccountDtos.TokensDto tokens(String access, String refresh) {
    AccountDtos.TokensDto dto = new AccountDtos.TokensDto();
    dto.accessToken = access;
    dto.accessTokenExpiresAt = "2026-11-14T12:15:00Z";
    dto.refreshToken = refresh;
    return dto;
  }

  public AccountDtos.ProfileDto profileDto() {
    AccountDtos.ProfileDto dto = new AccountDtos.ProfileDto();
    dto.guardianId = GUARDIAN;
    dto.email = "laura@example.com";
    dto.displayName = displayName;
    dto.isEmailVerified = isEmailVerified;
    dto.currentPrivacyNoticeVersion = NOTICE;
    dto.pendingConsents = List.copyOf(pendingConsents);
    return dto;
  }

  private AccountDtos.PreferencesDto preferencesDto() {
    AccountDtos.PreferencesDto dto = new AccountDtos.PreferencesDto();
    dto.preferences = List.copyOf(preferences);
    return dto;
  }

  // --------------------------------------------------------------------------------- grupo

  public final FamilyRemote family =
      new FamilyRemote() {
        @Override
        public List<FamilyDtos.GroupSummaryDto> groups() throws IOException {
          check("groups");
          return List.copyOf(groups);
        }

        @Override
        public FamilyDtos.GroupDetailDto group(String familyGroupId) throws IOException {
          check("group");
          FamilyDtos.GroupDetailDto dto = new FamilyDtos.GroupDetailDto();
          dto.familyGroupId = familyGroupId;
          dto.name = groupName;
          dto.ownerGuardianId = GUARDIAN;
          dto.members = List.of(member(GUARDIAN, "Laura", "owner"), member("g-jorge", "Jorge", "member"));
          return dto;
        }

        @Override
        public FamilyDtos.InvitationDto invite(String familyGroupId) throws IOException {
          check("invite");
          FamilyDtos.InvitationDto dto = new FamilyDtos.InvitationDto();
          dto.inviteUrl = "saferoute://invitations/accept?token=abc";
          dto.expiresAt = "2026-11-21T00:00:00Z";
          return dto;
        }

        @Override
        public void revoke(String familyGroupId, String guardianId) throws IOException {
          check("revoke:" + guardianId);
        }

        @Override
        public FamilyDtos.GroupDetailDto rename(String familyGroupId, String name) throws IOException {
          check("renameGroup:" + name);
          groupName = name;
          return group(familyGroupId);
        }

        @Override
        public FamilyDtos.GroupSummaryDto accept(String token) throws IOException {
          check("accept:" + token);
          if (!INVITATION_TOKEN.equals(token)) {
            throw http(410, "FAM-002");
          }
          FamilyDtos.GroupSummaryDto joined = FakeBackend.group(INVITED_GROUP, "Familia López", "member");
          groups.add(joined);
          return joined;
        }
      };

  private static FamilyDtos.MemberDto member(String id, String name, String role) {
    FamilyDtos.MemberDto dto = new FamilyDtos.MemberDto();
    dto.guardianId = id;
    dto.displayName = name;
    dto.role = role;
    return dto;
  }

  // --------------------------------------------------------------------------------- menores

  public final ChildrenRemote childrenRemote =
      new ChildrenRemote() {
        @Override
        public List<ChildrenDtos.ChildDto> children(String familyGroupId) throws IOException {
          check("children");
          return List.copyOf(children);
        }

        @Override
        public ChildrenDtos.ChildDto create(String familyGroupId, String name, Integer year) throws IOException {
          check("createChild");
          ChildrenDtos.ChildDto dto = child("c-" + name.toLowerCase(), name, year);
          children.add(dto);
          return dto;
        }

        @Override
        public ChildrenDtos.ChildDto update(String childId, String name, Integer year) throws IOException {
          check("updateChild");
          ChildrenDtos.ChildDto dto = child(childId, name, year);
          children.removeIf(c -> c.childId.equals(childId));
          children.add(dto);
          return dto;
        }

        @Override
        public void delete(String childId) throws IOException {
          check("deleteChild");
          children.removeIf(c -> c.childId.equals(childId));
        }

        @Override
        public ChildrenDtos.PairingCodeDto pairingCode(String childId) throws IOException {
          check("pairingCode");
          ChildrenDtos.PairingCodeDto dto = new ChildrenDtos.PairingCodeDto();
          dto.pairingCode = "K7Q2M9";
          dto.expiresAt = "2026-11-14T12:15:00Z";
          dto.qrImage = "data:image/png;base64," + PNG_1X1;
          return dto;
        }

        @Override
        public void unpair(String childId) throws IOException {
          check("unpair");
        }
      };

  // --------------------------------------------------------------------------------- destinos

  public final DestinationsRemote destinationsRemote =
      new DestinationsRemote() {
        @Override
        public List<DestinationDtos.DestinationDto> destinations(String familyGroupId) throws IOException {
          check("destinations");
          return List.copyOf(destinations);
        }

        @Override
        public DestinationDtos.DestinationDto create(String familyGroupId, DestinationDtos.DestinationRequest request)
            throws IOException {
          check("createDestination");
          DestinationDtos.DestinationDto dto = destination("d-" + destinations.size(), request.name, "active");
          destinations.add(dto);
          return dto;
        }

        @Override
        public DestinationDtos.DestinationDto update(String destinationId, DestinationDtos.DestinationRequest request)
            throws IOException {
          check("updateDestination");
          return destination(destinationId, request.name, "active");
        }

        @Override
        public DestinationDtos.DestinationDto changeStatus(String destinationId, String status) throws IOException {
          check("status:" + status);
          for (DestinationDtos.DestinationDto dto : destinations) {
            if (dto.destinationId.equals(destinationId)) {
              dto.status = status;
            }
          }
          return destination(destinationId, "Escuela", status);
        }

        @Override
        public void delete(String destinationId) throws IOException {
          check("deleteDestination");
          destinations.removeIf(d -> d.destinationId.equals(destinationId));
        }
      };

  // --------------------------------------------------------------------------------- modo menor

  public static final String DEVICE = "dev-1";
  public static final String PAIRING_CODE = "K7Q2M9";

  /** Lectura que devuelve la fuente de ubicación simulada; nula = sin GPS. */
  public mx.saferoute.app.feature.childmode.data.LocationReading location =
      new mx.saferoute.app.feature.childmode.data.LocationReading(19.37, -99.17, 12, java.time.Instant.parse("2026-11-14T18:00:00Z"), false);

  public final List<String> sentLocations = new ArrayList<>();
  public mx.saferoute.app.feature.childmode.data.ChildModeDtos.HeartbeatRequest lastHeartbeat;

  public final mx.saferoute.app.feature.childmode.data.ChildModeRemote childMode =
      new mx.saferoute.app.feature.childmode.data.ChildModeRemote() {
        @Override
        public mx.saferoute.app.feature.childmode.data.ChildModeDtos.PairResponse pair(
            mx.saferoute.app.feature.childmode.data.ChildModeDtos.PairRequest request) throws IOException {
          check("pair");
          if (!PAIRING_CODE.equals(request.pairingCode)) {
            throw http(400, "DEV-001");
          }
          var response = new mx.saferoute.app.feature.childmode.data.ChildModeDtos.PairResponse();
          response.deviceId = DEVICE;
          response.child = new mx.saferoute.app.feature.childmode.data.ChildModeDtos.ChildDto();
          response.child.childId = CHILD;
          response.child.displayName = "Sofía";
          response.tokens = new mx.saferoute.app.feature.childmode.data.ChildModeDtos.TokensDto();
          response.tokens.accessToken = "device-access";
          response.tokens.refreshToken = "device-refresh";
          response.geofenceConfigVersion = 3;
          return response;
        }

        @Override
        public mx.saferoute.app.feature.childmode.data.ChildModeDtos.TokensDto refresh(String refreshToken)
            throws IOException {
          check("deviceRefresh");
          var dto = new mx.saferoute.app.feature.childmode.data.ChildModeDtos.TokensDto();
          dto.accessToken = "device-access-2";
          dto.refreshToken = "device-refresh-2";
          return dto;
        }

        @Override
        public mx.saferoute.app.feature.childmode.data.ChildModeDtos.HeartbeatResponse heartbeat(
            mx.saferoute.app.feature.childmode.data.ChildModeDtos.HeartbeatRequest request) throws IOException {
          check("heartbeat");
          lastHeartbeat = request;
          var response = new mx.saferoute.app.feature.childmode.data.ChildModeDtos.HeartbeatResponse();
          response.configVersion = 4;
          return response;
        }

        @Override
        public void location(mx.saferoute.app.feature.childmode.data.ChildModeDtos.LocationRequest request)
            throws IOException {
          check("location");
          sentLocations.add(request.locationRequestId == null ? "spontaneous" : request.locationRequestId);
        }

        @Override
        public void pushToken(String token) throws IOException {
          check("devicePushToken:" + token);
        }

        @Override
        public mx.saferoute.app.feature.childmode.data.ChildModeDtos.GeofencesDto geofences() throws IOException {
          check("geofences");
          var dto = new mx.saferoute.app.feature.childmode.data.ChildModeDtos.GeofencesDto();
          dto.configVersion = 4;
          var school = new mx.saferoute.app.feature.childmode.data.ChildModeDtos.GeofenceDto();
          school.destinationId = DESTINATION;
          school.latitude = 19.371234;
          school.longitude = -99.178456;
          school.radiusMeters = 150;
          dto.geofences = List.of(school);
          return dto;
        }

        @Override
        public mx.saferoute.app.feature.childmode.data.ChildModeDtos.EventsResponse events(
            mx.saferoute.app.feature.childmode.data.ChildModeDtos.EventsRequest request) throws IOException {
          check("deviceEvents");
          var response = new mx.saferoute.app.feature.childmode.data.ChildModeDtos.EventsResponse();
          response.accepted = new ArrayList<>();
          response.duplicates = new ArrayList<>();
          for (var event : request.events) {
            if (sentEvents.stream().anyMatch(sent -> sent.eventId.equals(event.eventId))) {
              response.duplicates.add(event.eventId);
            } else {
              sentEvents.add(event);
              response.accepted.add(event.eventId);
            }
          }
          return response;
        }
      };

  public final List<mx.saferoute.app.feature.childmode.data.ChildModeDtos.EventDto> sentEvents = new ArrayList<>();
  public boolean isGeofencePermissionGranted = true;
  public boolean googleCancelled;
  public List<mx.saferoute.app.feature.childmode.data.GeofenceSpec> registeredGeofences = List.of();

  public final mx.saferoute.app.feature.childmode.data.GeofenceRegistrar geofences =
      new mx.saferoute.app.feature.childmode.data.GeofenceRegistrar() {
        @Override
        public boolean replaceAll(List<mx.saferoute.app.feature.childmode.data.GeofenceSpec> specs) {
          calls.add("registerGeofences:" + specs.size());
          if (!isGeofencePermissionGranted) {
            return false;
          }
          registeredGeofences = List.copyOf(specs);
          return true;
        }

        @Override
        public void clear() {
          calls.add("clearGeofences");
          registeredGeofences = List.of();
        }
      };

  // --------------------------------------------------------------------------------- eventos

  public final List<String> readNotifications = new ArrayList<>();

  public final mx.saferoute.app.feature.inbox.data.InboxRemote inbox =
      new mx.saferoute.app.feature.inbox.data.InboxRemote() {
        @Override
        public mx.saferoute.app.feature.inbox.data.InboxDtos.InboxDto inbox(String cursor, int limit)
            throws IOException {
          check("inbox:" + cursor);
          var dto = new mx.saferoute.app.feature.inbox.data.InboxDtos.InboxDto();
          if (cursor == null) {
            dto.items = List.of(
                entry("n-1", "e-2", "DEPARTURE", "high", null),
                entry("n-2", "e-1", "ARRIVAL", "normal", "2026-11-14T13:50:00Z"));
            dto.nextCursor = "c-2";
          } else {
            dto.items = List.of(entry("n-3", "e-0", "NO_ARRIVAL", "high", "2026-11-13T14:00:00Z"));
          }
          return dto;
        }

        @Override
        public void markRead(String notificationId) throws IOException {
          check("read:" + notificationId);
          readNotifications.add(notificationId);
        }
      };

  private static mx.saferoute.app.feature.inbox.data.InboxDtos.EntryDto entry(
      String id, String eventId, String type, String priority, String readAt) {
    var dto = new mx.saferoute.app.feature.inbox.data.InboxDtos.EntryDto();
    dto.notificationId = id;
    dto.safetyEventId = eventId;
    dto.type = type;
    dto.childId = CHILD;
    dto.destinationId = DESTINATION;
    dto.occurredAt = "2026-11-14T13:42:00Z";
    dto.priority = priority;
    dto.status = "sent";
    dto.readAt = readAt;
    return dto;
  }

  // --------------------------------------------------------------------------------- panel

  public final DashboardRemote dashboard =
      new DashboardRemote() {
        @Override
        public DashboardDtos.DashboardDto dashboard(String familyGroupId, String timeZone) throws IOException {
          check("dashboard");
          DashboardDtos.DashboardDto dto = new DashboardDtos.DashboardDto();
          dto.date = "2026-11-14";
          dto.timeZone = timeZone;
          DashboardDtos.EventCountsDto counts = new DashboardDtos.EventCountsDto();
          counts.total = 3;
          counts.arrivals = 1;
          counts.departures = 1;
          counts.reEntries = 1;
          dto.today = counts;
          DashboardDtos.ChildDto child = new DashboardDtos.ChildDto();
          child.childId = CHILD;
          child.displayName = "Sofía";
          child.status = "at_destination";
          child.currentDestinationId = DESTINATION;
          child.nextWindowStartsAt = "2026-11-16T13:00:00Z";
          DashboardDtos.DeviceDto device = new DashboardDtos.DeviceDto();
          device.locationPermission = "always";
          device.isPreciseLocation = true;
          device.isBatteryOptimizationExempt = true;
          device.pairingStatus = "complete";
          device.batteryLevel = 80;
          child.device = device;
          dto.children = List.of(child);
          return dto;
        }

        @Override
        public DashboardDtos.StatisticsDto statistics(
            String familyGroupId, String period, String timeZone, String childId, String destinationId)
            throws IOException {
          check("statistics:" + period);
          DashboardDtos.StatisticsDto dto = new DashboardDtos.StatisticsDto();
          dto.period = period;
          dto.timeZone = timeZone;
          dto.availableFrom = "2026-10-15T00:00:00Z";
          DashboardDtos.BucketDto bucket = new DashboardDtos.BucketDto();
          bucket.periodStart = "2026-11-09";
          bucket.counts = new DashboardDtos.EventCountsDto();
          bucket.counts.total = 4;
          dto.buckets = List.of(bucket);
          return dto;
        }

        @Override
        public List<DashboardDtos.DestinationDto> destinations(String familyGroupId) throws IOException {
          check("destinationNames");
          DashboardDtos.DestinationDto dto = new DashboardDtos.DestinationDto();
          dto.destinationId = DESTINATION;
          dto.name = "Escuela";
          dto.timeZoneId = "America/Mexico_City";
          return List.of(dto);
        }
      };

  public final HistoryRemote history =
      (familyGroupId, filter, zone, cursor, limit) -> {
        check("history");
        HistoryDto dto = new HistoryDto();
        HistoryDto.ItemDto item = new HistoryDto.ItemDto();
        item.safetyEventId = "e-1";
        item.type = "ARRIVAL";
        item.childId = CHILD;
        item.destinationId = DESTINATION;
        item.occurredAt = "2026-11-14T13:42:00Z";
        dto.items = List.of(item);
        dto.availableFrom = "2026-10-15T00:00:00Z";
        return dto;
      };
}
