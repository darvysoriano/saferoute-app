package mx.saferoute.api.e2e;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.notNullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.ValidatableResponse;
import io.restassured.specification.RequestSpecification;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;
import mx.saferoute.application.port.AccountMailer;
import mx.saferoute.application.port.GoogleIdentity;
import mx.saferoute.application.port.GoogleIdentityVerifier;
import mx.saferoute.application.service.SafetyEventService;
import mx.saferoute.application.service.WatchSessionService;
import mx.saferoute.domain.model.guardian.Email;
import mx.saferoute.domain.model.session.WatchSessionId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * Validación E2E del API por HTTP real (RestAssured contra el servidor en un puerto aleatorio y
 * PostgreSQL 18.6 de Testcontainers), escenario por escenario de RF-001 a RF-046 (docs/qa). Los
 * correos y la verificación de Google se sustituyen con Mockito para leer el token de un solo uso
 * que recibiría el tutor; las tareas del Worker (apertura de ventana, plazo de llegada, silencio
 * del dispositivo) se disparan llamando a su servicio, como haría db-scheduler.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers(disabledWithoutDocker = true)
@Tag("e2e")
class SafeRouteE2ETest {

  static final String NOTICE = "2026-10";
  static final double LAT = 19.371234;
  static final double LON = -99.178456;

  @Container @ServiceConnection
  static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18.6");

  @LocalServerPort int port;
  @Autowired JdbcTemplate jdbc;
  @Autowired WatchSessionService watchSessions;
  @Autowired SafetyEventService safetyEvents;
  @Autowired mx.saferoute.application.service.VerificationService verification;
  @MockitoBean AccountMailer mailer;
  @MockitoBean GoogleIdentityVerifier google;

  @BeforeEach
  void setUp() {
    RestAssured.port = port;
    RestAssured.basePath = "/api/v1";
    RestAssured.enableLoggingOfRequestAndResponseIfValidationFails();
    jdbc.update(
        "INSERT INTO privacy_notice (version, published_at, url)"
            + " VALUES (?, '2026-10-01T00:00:00Z', 'https://example.com/aviso')"
            + " ON CONFLICT (version) DO NOTHING",
        NOTICE);
  }

  // ------------------------------------------------------------------------------ auxiliares

  /** Tutor registrado por el API; con {@code verified} también verifica el correo y acepta todo. */
  record Guardian(String email, String token, String refreshToken, String groupId) {
    RequestSpecification as() {
      return given().contentType(ContentType.JSON).header("Authorization", "Bearer " + token);
    }
  }

  static String uniqueEmail(String name) {
    return name.toLowerCase() + "." + UUID.randomUUID() + "@example.com";
  }

  Guardian register(String name) {
    String email = uniqueEmail(name);
    ValidatableResponse response =
        given()
            .contentType(ContentType.JSON)
            .body(
                Map.of(
                    "email", email,
                    "password", "Escuela2026",
                    "displayName", name,
                    "acceptedPrivacyNoticeVersion", NOTICE))
            .post("/auth/register")
            .then()
            .statusCode(201)
            .header("Cache-Control", containsString("no-store"));
    return new Guardian(
        email,
        response.extract().path("tokens.accessToken"),
        response.extract().path("tokens.refreshToken"),
        response.extract().path("familyGroupId"));
  }

  /** Token de verificación que recibiría el tutor por correo (RF-003). */
  String verificationToken(String email) {
    ArgumentCaptor<String> token = ArgumentCaptor.forClass(String.class);
    verify(mailer, timeout(5000).atLeastOnce())
        .sendEmailVerification(eq(new Email(email)), any(), token.capture(), any(Instant.class));
    return token.getValue();
  }

  Guardian verifiedGuardian(String name) {
    Guardian guardian = register(name);
    given()
        .contentType(ContentType.JSON)
        .body(Map.of("token", verificationToken(guardian.email())))
        .post("/auth/email/verify")
        .then()
        .statusCode(204);
    guardian
        .as()
        .body(Map.of("privacyNoticeVersion", NOTICE, "scopes", List.of("child_location")))
        .post("/me/consents")
        .then()
        .statusCode(200)
        .body("pendingConsents", hasSize(0));
    return guardian;
  }

  String createChild(Guardian guardian, String name) {
    return guardian
        .as()
        .body(Map.of("displayName", name, "birthYear", 2016))
        .post("/family-groups/{id}/children", guardian.groupId())
        .then()
        .statusCode(201)
        .extract()
        .path("childId");
  }

  /** Vincula un dispositivo con un código nuevo y devuelve su token de acceso (RF-015). */
  String pairDevice(Guardian guardian, String childId) {
    String code =
        guardian
            .as()
            .post("/children/{id}/pairing-codes", childId)
            .then()
            .statusCode(201)
            .body("qrImage", containsString("data:image/png;base64,"))
            .extract()
            .path("pairingCode");
    return given()
        .contentType(ContentType.JSON)
        .body(
            Map.of(
                "pairingCode",
                code,
                "device",
                Map.of(
                    "manufacturer", "motorola",
                    "model", "g54",
                    "osVersion", "14",
                    "appVersion", "1.0.0",
                    "hasGooglePlayServices", true)))
        .post("/device/pair")
        .then()
        .statusCode(200)
        .body("child.childId", equalTo(childId))
        .extract()
        .path("tokens.accessToken");
  }

  /**
   * Zona donde ahora es entre las 02:00 y las 21:00, para que la ventana 00:30–23:30 esté abierta.
   */
  static String zoneContainingNow() {
    return Stream.of("Etc/UTC", "Etc/GMT-8", "Etc/GMT+8")
        .filter(zone -> {
          int hour = Instant.now().atZone(ZoneId.of(zone)).getHour();
          return hour >= 2 && hour <= 21;
        })
        .findFirst()
        .orElseThrow();
  }

  static Map<String, Object> destination(
      String name, List<String> childIds, Object expectedArrival) {
    Map<String, Object> schedule = new java.util.HashMap<>();
    schedule.put("recurrenceType", "weekly");
    schedule.put(
        "daysOfWeek",
        List.of("MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY", "SATURDAY", "SUNDAY"));
    schedule.put("windowStartTime", "00:30");
    schedule.put("windowEndTime", "23:30");
    if (expectedArrival != null) {
      schedule.put("expectedArrivalTime", expectedArrival);
      schedule.put("toleranceMinutes", 5);
    }
    return Map.of(
        "name",
        name,
        "icon",
        "school",
        "latitude",
        LAT,
        "longitude",
        LON,
        "radiusMeters",
        150,
        "timeZoneId",
        zoneContainingNow(),
        "childIds",
        childIds,
        "schedules",
        List.of(schedule));
  }

  /** Abre la sesión en curso del destino, como la tarea window-opened del Worker (SDD §4.7). */
  String openCurrentSession(String destinationId) {
    UUID session =
        jdbc.queryForObject(
            "SELECT watch_session_id FROM watch_session WHERE destination_id = CAST(? AS uuid)"
                + " AND window_starts_at <= now() AND window_ends_at >= now()",
            UUID.class,
            destinationId);
    watchSessions.openSession(new WatchSessionId(session)).orElseThrow();
    return session.toString();
  }

  static String event(String type, String destinationId, Instant at) {
    return event(type, destinationId, at, LAT);
  }

  /** {@code latitude}: LAT + 0.003 queda ~330 m al norte, fuera del radio más la histéresis. */
  static String event(String type, String destinationId, Instant at, double latitude) {
    return """
    {"eventId":"%s","type":"%s","destinationId":"%s","occurredAt":"%s",
     "location":{"latitude":%s,"longitude":%s,"accuracyMeters":15.0,"isMock":false},"batteryLevel":64}\
    """
        .formatted(UUID.randomUUID(), type, destinationId, at, latitude, LON);
  }

  static Map<String, Object> heartbeat(String permission, int battery, Integer appliedVersion) {
    Map<String, Object> body = new java.util.HashMap<>();
    body.put("locationPermission", permission);
    body.put("isPreciseLocation", true);
    body.put("isBatteryOptimizationExempt", true);
    body.put("batteryLevel", battery);
    if (appliedVersion != null) {
      body.put("appliedConfigVersion", appliedVersion);
    }
    return body;
  }

  static RequestSpecification device(String token) {
    return given().contentType(ContentType.JSON).header("Authorization", "Bearer " + token);
  }

  static ValidatableResponse sendEvents(String deviceToken, String... events) {
    return device(deviceToken)
        .body("{\"events\":[" + String.join(",", events) + "]}")
        .post("/device/events")
        .then()
        .statusCode(202);
  }

  // ------------------------------------------------------------------------------ registro y login

  @Test
  @Tag("RF-001")
  @Tag("RF-005")
  @Tag("RF-010")
  @DisplayName("E2E-AUT-01 Registro con correo: reglas de contraseña, duplicado y grupo creado")
  void registro() {
    Guardian laura = register("Laura");
    assertThat(laura.groupId()).isNotBlank();
    laura.as().get("/family-groups").then().statusCode(200).body("[0].role", equalTo("owner"));

    Map<String, Object> body =
        new java.util.HashMap<>(
            Map.of(
                "email",
                laura.email(),
                "password",
                "Escuela2026",
                "displayName",
                "Laura",
                "acceptedPrivacyNoticeVersion",
                NOTICE));
    given()
        .contentType(ContentType.JSON)
        .body(body)
        .post("/auth/register")
        .then()
        .statusCode(409)
        .body("code", equalTo("AUT-004"));
    body.put("email", uniqueEmail("otra"));
    body.put("password", "sololetras");
    given()
        .contentType(ContentType.JSON)
        .body(body)
        .post("/auth/register")
        .then()
        .statusCode(400)
        .body("code", equalTo("VAL-001"));
    body.put("password", "Escuela2026");
    body.put("acceptedPrivacyNoticeVersion", "2025-01");
    given()
        .contentType(ContentType.JSON)
        .body(body)
        .post("/auth/register")
        .then()
        .statusCode(403)
        .body("code", equalTo("PRV-001"));
  }

  @Test
  @Tag("RF-001")
  @DisplayName(
      "E2E-AUT-02 Inicio de sesión, credenciales inválidas, rotación y reutilización de tokens")
  void login() {
    Guardian laura = register("Laura");
    given()
        .contentType(ContentType.JSON)
        .body(Map.of("email", laura.email(), "password", "Escuela2026"))
        .post("/auth/login")
        .then()
        .statusCode(200)
        .body("guardian.displayName", equalTo("Laura"));
    given()
        .contentType(ContentType.JSON)
        .body(Map.of("email", laura.email(), "password", "Otra2026x"))
        .post("/auth/login")
        .then()
        .statusCode(401)
        .body("code", equalTo("AUT-001"));

    String rotated =
        given()
            .contentType(ContentType.JSON)
            .body(Map.of("refreshToken", laura.refreshToken()))
            .post("/auth/refresh")
            .then()
            .statusCode(200)
            .extract()
            .path("refreshToken");
    given()
        .contentType(ContentType.JSON)
        .body(Map.of("refreshToken", laura.refreshToken()))
        .post("/auth/refresh")
        .then()
        .statusCode(401)
        .body("code", equalTo("AUT-003"));
    given()
        .contentType(ContentType.JSON)
        .body(Map.of("refreshToken", rotated))
        .post("/auth/logout")
        .then()
        .statusCode(204);
    given().get("/me").then().statusCode(401);
  }

  @Test
  @Tag("RF-002")
  @DisplayName("E2E-AUT-03 Registro e inicio con Google (identidad verificada por un doble)")
  void google() {
    String email = uniqueEmail("ana");
    when(google.verify("id-token-ana"))
        .thenReturn(Optional.of(new GoogleIdentity("google-" + email, email, true, "Ana")));
    given()
        .contentType(ContentType.JSON)
        .body(Map.of("idToken", "id-token-ana"))
        .post("/auth/google")
        .then()
        .statusCode(403)
        .body("code", equalTo("PRV-001"));
    given()
        .contentType(ContentType.JSON)
        .body(Map.of("idToken", "id-token-ana", "acceptedPrivacyNoticeVersion", NOTICE))
        .post("/auth/google")
        .then()
        .statusCode(200)
        .body("isNewAccount", equalTo(true))
        .body("guardian.isEmailVerified", equalTo(true));
    given()
        .contentType(ContentType.JSON)
        .body(Map.of("idToken", "id-token-ana"))
        .post("/auth/google")
        .then()
        .statusCode(200)
        .body("isNewAccount", equalTo(false));
    when(google.verify("falso")).thenReturn(Optional.empty());
    given()
        .contentType(ContentType.JSON)
        .body(Map.of("idToken", "falso"))
        .post("/auth/google")
        .then()
        .statusCode(401)
        .body("code", equalTo("AUT-001"));
  }

  @Test
  @Tag("RF-003")
  @DisplayName("E2E-AUT-04 Verificación de correo: sin verificar no se dan de alta menores")
  void verificacion() {
    Guardian laura = register("Laura");
    laura
        .as()
        .body(Map.of("privacyNoticeVersion", NOTICE, "scopes", List.of("child_location")))
        .post("/me/consents")
        .then()
        .statusCode(200);
    laura
        .as()
        .body(Map.of("displayName", "Sofía"))
        .post("/family-groups/{id}/children", laura.groupId())
        .then()
        .statusCode(403)
        .body("code", equalTo("AUT-002"));
    String token = verificationToken(laura.email());
    given()
        .contentType(ContentType.JSON)
        .body(Map.of("token", token))
        .post("/auth/email/verify")
        .then()
        .statusCode(204);
    given()
        .contentType(ContentType.JSON)
        .body(Map.of("token", token))
        .post("/auth/email/verify")
        .then()
        .statusCode(400)
        .body("code", equalTo("AUT-006"));
    laura.as().get("/me").then().body("isEmailVerified", equalTo(true));
    laura
        .as()
        .body(Map.of("displayName", "Sofía"))
        .post("/family-groups/{id}/children", laura.groupId())
        .then()
        .statusCode(201);
  }

  @Test
  @Tag("RF-004")
  @DisplayName(
      "E2E-AUT-05 Recuperación de contraseña por enlace: nueva contraseña y sesiones revocadas")
  void recuperacion() {
    Guardian laura = register("Laura");
    given()
        .contentType(ContentType.JSON)
        .body(Map.of("email", "nadie@example.com"))
        .post("/auth/password/forgot")
        .then()
        .statusCode(202);
    given()
        .contentType(ContentType.JSON)
        .body(Map.of("email", laura.email()))
        .post("/auth/password/forgot")
        .then()
        .statusCode(202);
    ArgumentCaptor<String> token = ArgumentCaptor.forClass(String.class);
    verify(mailer, timeout(5000))
        .sendPasswordReset(eq(new Email(laura.email())), any(), token.capture(), any());

    given()
        .contentType(ContentType.JSON)
        .body(Map.of("token", token.getValue(), "newPassword", "corta"))
        .post("/auth/password/reset")
        .then()
        .statusCode(400)
        .body("code", equalTo("VAL-001"));
    given()
        .contentType(ContentType.JSON)
        .body(Map.of("token", token.getValue(), "newPassword", "Nueva2026x"))
        .post("/auth/password/reset")
        .then()
        .statusCode(204);
    given()
        .contentType(ContentType.JSON)
        .body(Map.of("refreshToken", laura.refreshToken()))
        .post("/auth/refresh")
        .then()
        .statusCode(401);
    given()
        .contentType(ContentType.JSON)
        .body(Map.of("email", laura.email(), "password", "Escuela2026"))
        .post("/auth/login")
        .then()
        .statusCode(401);
    given()
        .contentType(ContentType.JSON)
        .body(Map.of("email", laura.email(), "password", "Nueva2026x"))
        .post("/auth/login")
        .then()
        .statusCode(200);
  }

  @Test
  @Tag("RF-006")
  @DisplayName("E2E-AUT-06 Eliminación de la cuenta con reautenticación reciente")
  void eliminacion() {
    Guardian laura = register("Laura");
    String fresh =
        given()
            .contentType(ContentType.JSON)
            .body(Map.of("email", laura.email(), "password", "Escuela2026"))
            .post("/auth/login")
            .then()
            .extract()
            .path("tokens.accessToken");
    given().header("Authorization", "Bearer " + fresh).delete("/me").then().statusCode(202);
    given()
        .contentType(ContentType.JSON)
        .body(Map.of("email", laura.email(), "password", "Escuela2026"))
        .post("/auth/login")
        .then()
        .statusCode(401);
  }

  // ------------------------------------------------------------------------------ grupo y menores

  @Test
  @Tag("RF-011")
  @Tag("RF-012")
  @Tag("RF-013")
  @DisplayName("E2E-FAM-01 Invitación de un tutor, varios grupos y revocación")
  void grupoFamiliar() {
    Guardian laura = verifiedGuardian("Laura");
    Guardian jorge = register("Jorge");
    String token =
        laura
            .as()
            .body(Map.of())
            .post("/family-groups/{id}/invitations", laura.groupId())
            .then()
            .statusCode(201)
            .body("inviteUrl", containsString("token="))
            .extract()
            .path("token");
    jorge.as().post("/invitations/{t}/accept", token).then().statusCode(200);
    jorge
        .as()
        .get("/family-groups")
        .then()
        .body("familyGroupId", hasItem(laura.groupId()))
        .body("$", hasSize(2));
    jorge
        .as()
        .get("/family-groups/{id}", laura.groupId())
        .then()
        .statusCode(200)
        .body("members", hasSize(2));
    jorge
        .as()
        .post("/invitations/{t}/accept", token)
        .then()
        .statusCode(org.hamcrest.Matchers.greaterThanOrEqualTo(400));

    String jorgeId = jorge.as().get("/me").then().extract().path("guardianId");
    jorge
        .as()
        .delete("/family-groups/{g}/members/{m}", laura.groupId(), jorgeId)
        .then()
        .statusCode(403)
        .body("code", equalTo("FAM-003"));
    laura
        .as()
        .delete("/family-groups/{g}/members/{m}", laura.groupId(), jorgeId)
        .then()
        .statusCode(204);
    jorge
        .as()
        .get("/family-groups/{id}", laura.groupId())
        .then()
        .statusCode(403)
        .body("code", equalTo("FAM-004"));
  }

  @Test
  @Tag("RF-014")
  @Tag("RF-015")
  @Tag("RF-016")
  @Tag("RF-019")
  @DisplayName(
      "E2E-CHD-01 Menor: alta, edición, código de vinculación, dispositivo único y desvinculación")
  void menorYDispositivo() {
    Guardian laura = verifiedGuardian("Laura");
    String sofia = createChild(laura, "Sofía");
    laura
        .as()
        .body(Map.of("displayName", "Sofía M."))
        .patch("/children/{id}", sofia)
        .then()
        .statusCode(200)
        .body("displayName", equalTo("Sofía M."));
    laura
        .as()
        .get("/family-groups/{id}/children", laura.groupId())
        .then()
        .body("childId", hasItem(sofia));

    String first = pairDevice(laura, sofia);
    device(first).get("/device/geofences").then().statusCode(200);
    String second = pairDevice(laura, sofia);
    device(first).get("/device/geofences").then().statusCode(401);
    device(second).get("/device/geofences").then().statusCode(200);
    given()
        .contentType(ContentType.JSON)
        .body(
            Map.of(
                "pairingCode",
                "000000",
                "device",
                Map.of(
                    "manufacturer",
                    "x",
                    "model",
                    "y",
                    "osVersion",
                    "14",
                    "appVersion",
                    "1",
                    "hasGooglePlayServices",
                    true)))
        .post("/device/pair")
        .then()
        .statusCode(400)
        .body("code", equalTo("DEV-001"));

    laura.as().delete("/children/{id}/device", sofia).then().statusCode(204);
    device(second).get("/device/geofences").then().statusCode(401);
    laura.as().delete("/children/{id}", sofia).then().statusCode(204);
    laura.as().get("/children/{id}", sofia).then().statusCode(404).body("code", equalTo("CHD-001"));
  }

  // ------------------------------------------------------------------------------ destinos

  @Test
  @Tag("RF-020")
  @Tag("RF-021")
  @Tag("RF-022")
  @Tag("RF-023")
  @Tag("RF-024")
  @Tag("RF-025")
  @Tag("RF-026")
  @Tag("RF-027")
  @Tag("RF-028")
  @DisplayName(
      "E2E-DST-01 Destinos: validación, límite de 10, pausa, edición y sincronización con el dispositivo")
  void destinos() {
    Guardian laura = verifiedGuardian("Laura");
    String sofia = createChild(laura, "Sofía");
    String deviceToken = pairDevice(laura, sofia);

    Map<String, Object> invalid =
        new java.util.HashMap<>(destination("Escuela", List.of(sofia), null));
    invalid.put("radiusMeters", 50);
    laura
        .as()
        .body(invalid)
        .post("/family-groups/{id}/destinations", laura.groupId())
        .then()
        .statusCode(400)
        .body("code", equalTo("VAL-001"));
    Map<String, Object> outside = destination("Escuela", List.of(sofia), "23:45");
    laura
        .as()
        .body(outside)
        .post("/family-groups/{id}/destinations", laura.groupId())
        .then()
        .statusCode(422)
        .body("code", equalTo("DST-003"));

    String school =
        laura
            .as()
            .body(destination("Escuela", List.of(sofia), null))
            .post("/family-groups/{id}/destinations", laura.groupId())
            .then()
            .statusCode(201)
            .body("radiusMeters", equalTo(150))
            .body("syncStatus[0].status", equalTo("pending"))
            .extract()
            .path("destinationId");
    int version =
        device(deviceToken)
            .get("/device/geofences")
            .then()
            .statusCode(200)
            .body("geofences.destinationId", hasItem(school))
            .extract()
            .path("configVersion");
    device(deviceToken)
        .body(heartbeat("always", 80, version))
        .post("/device/heartbeat")
        .then()
        .statusCode(200);
    laura
        .as()
        .get("/destinations/{id}", school)
        .then()
        .body("syncStatus[0].status", equalTo("synced"));

    for (int i = 2; i <= 10; i++) {
      laura
          .as()
          .body(destination("Destino " + i, List.of(sofia), null))
          .post("/family-groups/{id}/destinations", laura.groupId())
          .then()
          .statusCode(201);
    }
    laura
        .as()
        .body(destination("Once", List.of(sofia), null))
        .post("/family-groups/{id}/destinations", laura.groupId())
        .then()
        .statusCode(422)
        .body("code", equalTo("DST-002"));
    laura
        .as()
        .body(Map.of("status", "paused"))
        .patch("/destinations/{id}/status", school)
        .then()
        .statusCode(200)
        .body("status", equalTo("paused"));
    laura
        .as()
        .body(destination("Once", List.of(sofia), null))
        .post("/family-groups/{id}/destinations", laura.groupId())
        .then()
        .statusCode(201);
    laura
        .as()
        .body(destination("Escuela primaria", List.of(sofia), null))
        .put("/destinations/{id}", school)
        .then()
        .statusCode(200)
        .body("name", equalTo("Escuela primaria"));
    laura.as().delete("/destinations/{id}", school).then().statusCode(204);
    laura.as().get("/destinations/{id}", school).then().statusCode(404);
  }

  // ------------------------------------------------------------------------------ vigilancia

  @Test
  @Tag("RF-030")
  @Tag("RF-031")
  @Tag("RF-032")
  @Tag("RF-033")
  @Tag("RF-036")
  @Tag("RF-037")
  @Tag("RF-038")
  @Tag("RF-039")
  @DisplayName(
      "E2E-EVT-01 Watch session: llegada, deduplicación, salida y regreso con avisos a los tutores")
  void llegadaSalidaRegreso() {
    Guardian laura = verifiedGuardian("Laura");
    Guardian jorge = register("Jorge");
    String invitation =
        laura
            .as()
            .body(Map.of())
            .post("/family-groups/{id}/invitations", laura.groupId())
            .then()
            .extract()
            .path("token");
    jorge.as().post("/invitations/{t}/accept", invitation).then().statusCode(200);
    String sofia = createChild(laura, "Sofía");
    String deviceToken = pairDevice(laura, sofia);
    String school =
        laura
            .as()
            .body(destination("Escuela", List.of(sofia), null))
            .post("/family-groups/{id}/destinations", laura.groupId())
            .then()
            .statusCode(201)
            .extract()
            .path("destinationId");
    openCurrentSession(school);

    Instant now = Instant.now();
    String dwell = event("GEOFENCE_DWELL", school, now.minusSeconds(120));
    sendEvents(deviceToken, dwell).body("accepted", hasSize(1));
    sendEvents(deviceToken, dwell).body("duplicates", hasSize(1));
    sendEvents(deviceToken, event("GEOFENCE_DWELL", school, now.minusSeconds(110)))
        .body("accepted", hasSize(1));
    sendEvents(deviceToken, event("GEOFENCE_EXIT", school, now.minusSeconds(60), LAT + 0.003));
    sendEvents(deviceToken, event("GEOFENCE_DWELL", school, now.minusSeconds(10)));

    laura
        .as()
        .get("/children/{id}/events?sort=asc", sofia)
        .then()
        .statusCode(200)
        .body("items.type", equalTo(List.of("ARRIVAL", "DEPARTURE", "RETURN")));
    for (Guardian guardian : List.of(laura, jorge)) {
      guardian
          .as()
          .get("/me/notifications")
          .then()
          .statusCode(200)
          .body("items.type", hasItem("ARRIVAL"))
          .body("items.type", hasItem("DEPARTURE"))
          .body("items.childId", hasItem(sofia))
          .body("items.find { it.type == 'DEPARTURE' }.priority", equalTo("high"));
    }
    String notification =
        laura.as().get("/me/notifications").then().extract().path("items[0].notificationId");
    laura.as().post("/me/notifications/{id}/read", notification).then().statusCode(204);
  }

  @Test
  @Tag("RF-034")
  @Tag("RF-053")
  @DisplayName(
      "E2E-EVT-02 No llegada al vencer el plazo, llegada tardía y aviso omitido por preferencia")
  void noLlegada() {
    Guardian laura = verifiedGuardian("Laura");
    laura
        .as()
        .body(
            Map.of(
                "preferences",
                List.of(
                    Map.of("eventType", "LATE_ARRIVAL", "isEnabled", false, "isPriority", false))))
        .put("/me/notification-preferences")
        .then()
        .statusCode(200);
    String sofia = createChild(laura, "Sofía");
    String deviceToken = pairDevice(laura, sofia);
    String expected =
        Instant.now()
            .atZone(ZoneId.of(zoneContainingNow()))
            .minusMinutes(30)
            .toLocalTime()
            .withSecond(0)
            .withNano(0)
            .toString();
    String school =
        laura
            .as()
            .body(destination("Escuela", List.of(sofia), expected))
            .post("/family-groups/{id}/destinations", laura.groupId())
            .then()
            .statusCode(201)
            .extract()
            .path("destinationId");
    String session = openCurrentSession(school);

    safetyEvents.handleArrivalDeadline(new WatchSessionId(UUID.fromString(session))).orElseThrow();
    // El menor llega después del plazo: la lectura del dispositivo es posterior a la alerta.
    Instant arrivedAt = Instant.now().plusMillis(1500);
    org.awaitility.Awaitility.await().until(() -> Instant.now().isAfter(arrivedAt));
    sendEvents(deviceToken, event("GEOFENCE_DWELL", school, arrivedAt));

    laura
        .as()
        .get("/children/{id}/events?sort=asc", sofia)
        .then()
        .body("items.type", equalTo(List.of("NO_ARRIVAL", "LATE_ARRIVAL")));
    laura
        .as()
        .get("/me/notifications")
        .then()
        .body("items.find { it.type == 'NO_ARRIVAL' }.priority", equalTo("high"))
        .body("items.find { it.type == 'NO_ARRIVAL' }.status", not(equalTo("skipped")))
        .body("items.find { it.type == 'LATE_ARRIVAL' }.status", equalTo("skipped"));
  }

  // ------------------------------------------------------------------------------ dispositivo y
  // panel

  @Test
  @Tag("RF-040")
  @Tag("RF-041")
  @Tag("RF-042")
  @Tag("RF-043")
  @Tag("RF-055")
  @Tag("RF-052")
  @DisplayName(
      "E2E-DEV-01 Estado del dispositivo: permiso revocado, batería baja, silencio y panel")
  void estadoDelDispositivo() {
    Guardian laura = verifiedGuardian("Laura");
    String sofia = createChild(laura, "Sofía");
    String deviceToken = pairDevice(laura, sofia);
    String school =
        laura
            .as()
            .body(destination("Escuela", List.of(sofia), null))
            .post("/family-groups/{id}/destinations", laura.groupId())
            .then()
            .extract()
            .path("destinationId");
    openCurrentSession(school);

    device(deviceToken)
        .body(heartbeat("always", 80, 0))
        .post("/device/heartbeat")
        .then()
        .statusCode(200);
    device(deviceToken)
        .body(heartbeat("while_in_use", 12, 0))
        .post("/device/heartbeat")
        .then()
        .statusCode(200);
    device(deviceToken)
        .body(heartbeat("while_in_use", 10, 0))
        .post("/device/heartbeat")
        .then()
        .statusCode(200);
    jdbc.update(
        "UPDATE device SET last_seen_at = now() - interval '45 minutes' WHERE child_id = CAST(? AS uuid)",
        sofia);
    safetyEvents.detectSilentDevices();

    laura
        .as()
        .get("/children/{id}/events", sofia)
        .then()
        .body("items.type", hasItem("PERMISSION_REVOKED"))
        .body("items.findAll { it.type == 'BATTERY_LOW' }", hasSize(1))
        .body("items.type", hasItem("DEVICE_OFFLINE"));
    laura
        .as()
        .get("/family-groups/{id}/dashboard?timeZone=UTC", laura.groupId())
        .then()
        .statusCode(200)
        .body("children[0].device.locationPermission", equalTo("while_in_use"))
        .body("children[0].device.batteryLevel", equalTo(10))
        .body("children[0].status", notNullValue());
    laura
        .as()
        .get("/family-groups/{id}/statistics?period=week", laura.groupId())
        .then()
        .statusCode(200)
        .body("buckets", not(hasSize(0)));
    laura
        .as()
        .get("/family-groups/{id}/events?type=BATTERY_LOW&limit=1", laura.groupId())
        .then()
        .body("items", hasSize(1))
        .body("items[0].type", equalTo("BATTERY_LOW"));
  }

  @Test
  @Tag("RF-016")
  @DisplayName(
      "E2E-CHD-02 Renovación del token del dispositivo con rotación y detección de reutilización")
  void renovacionDelDispositivo() {
    Guardian laura = verifiedGuardian("Laura");
    String sofia = createChild(laura, "Sofía");
    String code =
        laura.as().post("/children/{id}/pairing-codes", sofia).then().extract().path("pairingCode");
    ValidatableResponse paired =
        given()
            .contentType(ContentType.JSON)
            .body(
                Map.of(
                    "pairingCode",
                    code,
                    "device",
                    Map.of(
                        "manufacturer",
                        "motorola",
                        "model",
                        "g54",
                        "osVersion",
                        "14",
                        "appVersion",
                        "1.0.0",
                        "hasGooglePlayServices",
                        true)))
            .post("/device/pair")
            .then()
            .statusCode(200);
    String refresh = paired.extract().path("tokens.refreshToken");

    ValidatableResponse rotated =
        given()
            .contentType(ContentType.JSON)
            .body(Map.of("refreshToken", refresh))
            .post("/device/token/refresh")
            .then()
            .statusCode(200)
            .header("Cache-Control", containsString("no-store"));
    device(rotated.extract().path("accessToken")).get("/device/geofences").then().statusCode(200);
    given()
        .contentType(ContentType.JSON)
        .body(Map.of("refreshToken", refresh))
        .post("/device/token/refresh")
        .then()
        .statusCode(401)
        .body("code", equalTo("AUT-003"));
    given()
        .contentType(ContentType.JSON)
        .body(Map.of("refreshToken", laura.refreshToken()))
        .post("/device/token/refresh")
        .then()
        .statusCode(401)
        .body("code", equalTo("AUT-001"));
  }

  // ------------------------------------------------------------------------------ verificación

  @Test
  @Tag("RF-044")
  @DisplayName(
      "E2E-VER-01 Verificación cada 20 min: solicitud por FCM, respuesta del dispositivo y llegada detectada")
  void verificacionPeriodica() {
    Guardian laura = verifiedGuardian("Laura");
    String sofia = createChild(laura, "Sofía");
    String deviceToken = pairDevice(laura, sofia);
    device(deviceToken).put("/device/push-token/{t}", "fcm-sofia").then().statusCode(204);
    device(deviceToken)
        .put("/device/push-token/{t}", "con espacio")
        .then()
        .statusCode(422)
        .body("code", equalTo("NTF-001"));
    String school =
        laura
            .as()
            .body(destination("Escuela", List.of(sofia), null))
            .post("/family-groups/{id}/destinations", laura.groupId())
            .then()
            .extract()
            .path("destinationId");
    String session = openCurrentSession(school);
    WatchSessionId sessionId = new WatchSessionId(UUID.fromString(session));

    verification.scheduleFirstCycle(sessionId);
    assertThat(
            jdbc.queryForObject(
                "SELECT count(*) FROM scheduled_tasks WHERE task_name = 'verification-due' AND task_instance = ?",
                Integer.class,
                session + ":1"))
        .isEqualTo(1);
    assertThat(verification.handleVerificationDue(sessionId, 1))
        .isEqualTo(mx.saferoute.application.dto.VerificationOutcome.LOCATION_REQUESTED);
    UUID request =
        jdbc.queryForObject(
            "SELECT location_request_id FROM location_request WHERE watch_session_id = CAST(? AS uuid) AND status = 'pending'",
            UUID.class,
            session);

    device(deviceToken)
        .body(
            Map.of(
                "locationRequestId",
                request.toString(),
                "latitude",
                LAT,
                "longitude",
                LON,
                "accuracyMeters",
                12.0,
                "capturedAt",
                Instant.now().minusSeconds(2).toString()))
        .post("/device/locations")
        .then()
        .statusCode(202);
    device(deviceToken)
        .body(
            Map.of(
                "latitude",
                200,
                "longitude",
                LON,
                "accuracyMeters",
                12.0,
                "capturedAt",
                Instant.now().toString()))
        .post("/device/locations")
        .then()
        .statusCode(400)
        .body("code", equalTo("VAL-001"));

    laura
        .as()
        .get("/children/{id}/events", sofia)
        .then()
        .body("items[0].type", equalTo("ARRIVAL"))
        .body("items[0].detectedBy", equalTo("verification"));
    assertThat(
            jdbc.queryForObject(
                "SELECT status FROM location_request WHERE location_request_id = ?",
                String.class,
                request))
        .isEqualTo("fulfilled");
    assertThat(
            jdbc.queryForObject(
                "SELECT count(*) FROM location_sample WHERE location_request_id = ?",
                Integer.class,
                request))
        .isEqualTo(1);
    assertThat(verification.handleVerificationTimeout(sessionId, 1, request))
        .isEqualTo(mx.saferoute.application.dto.VerificationOutcome.ANSWERED);
    assertThat(
            jdbc.queryForObject(
                "SELECT verification_cycle FROM watch_session WHERE watch_session_id = CAST(? AS uuid)",
                Integer.class,
                session))
        .isEqualTo(1);
  }

  @Test
  @DisplayName("E2E-OPS-01 Mantenimiento de particiones mensuales (partition-maintenance)")
  void particiones() {
    jdbc.queryForObject("SELECT ensure_monthly_partitions(6)", Integer.class);
    String future =
        java.time.YearMonth.now(java.time.ZoneOffset.UTC)
            .plusMonths(6)
            .toString()
            .replace("-", "_");
    assertThat(
            jdbc.queryForObject(
                "SELECT to_regclass(?) IS NOT NULL", Boolean.class, "location_sample_" + future))
        .isTrue();
    assertThat(
            jdbc.queryForObject(
                "SELECT to_regclass(?) IS NOT NULL", Boolean.class, "device_event_" + future))
        .isTrue();
    assertThat(jdbc.queryForObject("SELECT ensure_monthly_partitions(6)", Integer.class)).isZero();
  }

  // ------------------------------------------------------------------------------ configuraciones

  @Test
  @Tag("RF-053")
  @Tag("RF-054")
  @Tag("RF-060")
  @Tag("RF-061")
  @DisplayName(
      "E2E-CFG-01 Configuración: perfil, aviso de privacidad, consentimientos y preferencias")
  void configuracion() {
    given().get("/privacy/notice").then().statusCode(200).body("version", notNullValue());
    Guardian laura = register("Laura");
    laura.as().get("/me").then().body("pendingConsents", hasItem("child_location"));
    laura
        .as()
        .body(Map.of("privacyNoticeVersion", "2020-01", "scopes", List.of("child_location")))
        .post("/me/consents")
        .then()
        .statusCode(403)
        .body("code", equalTo("PRV-001"));
    laura
        .as()
        .body(Map.of("displayName", "Laura M.", "phoneNumber", "+5215512345678"))
        .patch("/me")
        .then()
        .statusCode(200)
        .body("displayName", equalTo("Laura M."));
    laura
        .as()
        .get("/me/notification-preferences")
        .then()
        .body("preferences.find { it.eventType == 'DEPARTURE' }.isPriority", equalTo(true))
        .body("preferences.find { it.eventType == 'ARRIVAL' }.isPriority", equalTo(false));
    laura
        .as()
        .body(
            Map.of(
                "preferences",
                List.of(Map.of("eventType", "DEPARTURE", "isEnabled", true, "isPriority", false))))
        .put("/me/notification-preferences")
        .then()
        .statusCode(200)
        .body("preferences.find { it.eventType == 'DEPARTURE' }.isDefault", equalTo(false));
    laura
        .as()
        .body(
            Map.of(
                "preferences",
                List.of(
                    Map.of("eventType", "LOCATION_QUERY", "isEnabled", true, "isPriority", false))))
        .put("/me/notification-preferences")
        .then()
        .statusCode(400);
    laura
        .as()
        .body(
            Map.of(
                "preferences",
                List.of(
                    Map.of(
                        "destinationId",
                        UUID.randomUUID().toString(),
                        "eventType",
                        "ARRIVAL",
                        "isEnabled",
                        true,
                        "isPriority",
                        false))))
        .put("/me/notification-preferences")
        .then()
        .statusCode(404)
        .body("code", equalTo("DST-001"));
    laura
        .as()
        .body(Map.of())
        .post("/me/push-tokens/{t}".replace("{t}", "token-fcm-1"))
        .then()
        .statusCode(org.hamcrest.Matchers.anyOf(equalTo(405), equalTo(204)));
    laura.as().put("/me/push-tokens/{t}", "token-fcm-1").then().statusCode(204);
    laura.as().delete("/me/push-tokens/{t}", "token-fcm-1").then().statusCode(204);
  }
}
