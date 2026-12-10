package mx.saferoute.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.output.MigrateResult;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * Verifica las migraciones Flyway contra un PostgreSQL 18 real: que se apliquen completas y que el
 * esquema haga cumplir las reglas del dato (restricciones, disparadores y borrados en cascada).
 */
@Testcontainers(disabledWithoutDocker = true)
class FlywayMigrationsTest {

  @Container static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18.6");

  private static MigrateResult migrateResult;

  @BeforeAll
  static void migrate() {
    Flyway flyway =
        Flyway.configure()
            .dataSource(postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword())
            .locations("classpath:db/migration")
            .load();
    migrateResult = flyway.migrate();
    flyway.validate();
  }

  @Test
  void migrate_esquemaVacio_aplicaTodasLasMigraciones() throws SQLException {
    assertThat(migrateResult.success).isTrue();
    assertThat(migrateResult.migrationsExecuted).isEqualTo(10);
    assertThat(
            queryStrings(
                "SELECT c.relname FROM pg_class c JOIN pg_namespace n ON n.oid = c.relnamespace"
                    + " WHERE n.nspname = 'public' AND c.relkind IN ('r', 'p') AND NOT c.relispartition"
                    + " AND c.relname <> 'flyway_schema_history'"))
        .containsExactlyInAnyOrder(
            "scheduled_tasks",
            "guardian",
            "external_login",
            "account_token",
            "refresh_token",
            "family_group",
            "family_membership",
            "invitation",
            "child",
            "device",
            "pairing_code",
            "destination",
            "destination_child",
            "destination_schedule",
            "watch_session",
            "cat_event_type",
            "device_event",
            "location_request",
            "location_sample",
            "safety_event",
            "safety_event_daily_stat",
            "guardian_push_token",
            "notification_preference",
            "notification",
            "privacy_notice",
            "consent",
            "data_export",
            "failed_task",
            "audit_log");
  }

  @Test
  /**
   * V1 crea tres meses; V8 (ensure_monthly_partitions) agrega el cuarto y la tarea los siguientes.
   */
  void device_event_particionesIniciales_existenCuatroMesesPorTabla() throws SQLException {
    assertThat(
            queryLong(
                "SELECT count(*) FROM pg_inherits WHERE inhparent = 'device_event'::regclass"))
        .isEqualTo(4);
    assertThat(
            queryLong(
                "SELECT count(*) FROM pg_inherits WHERE inhparent = 'location_sample'::regclass"))
        .isEqualTo(4);
  }

  @Test
  void cat_event_type_migracionRepetible_cargaLosDiezTipos() throws SQLException {
    assertThat(queryLong("SELECT count(*) FROM cat_event_type")).isEqualTo(10);
  }

  @Test
  void set_updated_at_actualizacionDeFila_renuevaLaFecha() throws SQLException {
    UUID guardianId = insertGuardian();
    execute(
        "UPDATE guardian SET updated_at = '2000-01-01T00:00:00Z' WHERE guardian_id = '"
            + guardianId
            + "'");
    execute("UPDATE guardian SET is_active = false WHERE guardian_id = '" + guardianId + "'");

    assertThat(
            queryLong(
                "SELECT count(*) FROM guardian WHERE guardian_id = '"
                    + guardianId
                    + "' AND updated_at > '2020-01-01'"))
        .isEqualTo(1);
  }

  @Test
  void ck_destination_radius_meters_radioFueraDeRango_esRechazado() throws SQLException {
    UUID familyGroupId = insertFamilyGroup(insertGuardian());

    assertThatThrownBy(() -> insertDestination(familyGroupId, 99))
        .isInstanceOf(SQLException.class)
        .hasMessageContaining("ck_destination_radius_meters");
    assertThatThrownBy(() -> insertDestination(familyGroupId, 1001))
        .hasMessageContaining("ck_destination_radius_meters");
  }

  @Test
  void uq_device_child_id_active_segundoDispositivoActivo_esRechazado() throws SQLException {
    UUID childId = insertChild(insertFamilyGroup(insertGuardian()));
    UUID firstDeviceId = insertDevice(childId);

    assertThatThrownBy(() -> insertDevice(childId))
        .hasMessageContaining("uq_device_child_id_active");

    execute(
        "UPDATE device SET is_active = false, unpaired_at = now() WHERE device_id = '"
            + firstDeviceId
            + "'");
    insertDevice(childId);
  }

  @Test
  void uq_pairing_code_code_hash_active_hashRepetido_soloChocaEntreCodigosCanjeables()
      throws SQLException {
    UUID childId = insertChild(insertFamilyGroup(insertGuardian()));
    String insert =
        "INSERT INTO pairing_code (child_id, code_hash, expires_at) VALUES ('"
            + childId
            + "', 'hash-482913', now() + interval '15 minutes')";
    execute(insert);

    assertThatThrownBy(() -> execute(insert))
        .hasMessageContaining("uq_pairing_code_code_hash_active");

    execute(
        "UPDATE pairing_code SET redeemed_at = now(), is_active = false WHERE child_id = '"
            + childId
            + "'");
    execute(insert);
  }

  @Test
  void fk_watch_session_destination_schedule_destination_schedule_id_horarioConSesiones_noSeBorra()
      throws SQLException {
    UUID familyGroupId = insertFamilyGroup(insertGuardian());
    UUID childId = insertChild(familyGroupId);
    UUID destinationId = insertDestination(familyGroupId, 150);
    UUID scheduleId = insertSchedule(destinationId);
    insertWatchSession(scheduleId, destinationId, childId);

    assertThatThrownBy(() ->
            execute(
                "DELETE FROM destination_schedule WHERE destination_schedule_id = '"
                    + scheduleId
                    + "'"))
        .hasMessageContaining("fk_watch_session_destination_schedule_destination_schedule_id");
  }

  @Test
  void fk_child_family_group_family_group_id_borradoDelGrupo_eliminaElAgregadoCompleto()
      throws SQLException {
    UUID guardianId = insertGuardian();
    UUID familyGroupId = insertFamilyGroup(guardianId);
    UUID childId = insertChild(familyGroupId);
    insertDevice(childId);
    UUID destinationId = insertDestination(familyGroupId, 150);
    UUID sessionId = insertWatchSession(insertSchedule(destinationId), destinationId, childId);
    UUID eventId = insertSafetyEvent(childId, sessionId);
    execute(
        "INSERT INTO notification (safety_event_id, guardian_id, priority) VALUES ('"
            + eventId
            + "', '"
            + guardianId
            + "', 'normal')");

    execute("DELETE FROM family_group WHERE family_group_id = '" + familyGroupId + "'");

    assertThat(queryLong("SELECT count(*) FROM child WHERE child_id = '" + childId + "'")).isZero();
    assertThat(queryLong("SELECT count(*) FROM device WHERE child_id = '" + childId + "'"))
        .isZero();
    assertThat(
            queryLong(
                "SELECT count(*) FROM destination WHERE destination_id = '" + destinationId + "'"))
        .isZero();
    assertThat(
            queryLong(
                "SELECT count(*) FROM watch_session WHERE watch_session_id = '" + sessionId + "'"))
        .isZero();
    assertThat(
            queryLong(
                "SELECT count(*) FROM safety_event WHERE safety_event_id = '" + eventId + "'"))
        .isZero();
    assertThat(
            queryLong(
                "SELECT count(*) FROM notification WHERE safety_event_id = '" + eventId + "'"))
        .isZero();
  }

  @Test
  void prevent_audit_log_mutation_actualizacionOBorradoReciente_esRechazado() throws SQLException {
    execute(
        "INSERT INTO audit_log (actor_type, action, subject_type, subject_id)"
            + " VALUES ('system', 'DATA_ERASED', 'child', uuidv7())");

    assertThatThrownBy(() -> execute("UPDATE audit_log SET action = 'DEVICE_PAIRED'"))
        .hasMessageContaining("solo inserción");
    assertThatThrownBy(() -> execute("DELETE FROM audit_log"))
        .hasMessageContaining("más de 12 meses");
  }

  // ---------------------------------------------------------------------------------------------
  // Datos de prueba
  // ---------------------------------------------------------------------------------------------

  private static UUID insertGuardian() throws SQLException {
    return insertReturningId(
        "INSERT INTO guardian (email, display_name) VALUES ('"
            + UUID.randomUUID()
            + "@example.com', 'Tutor') RETURNING guardian_id");
  }

  private static UUID insertFamilyGroup(UUID guardianId) throws SQLException {
    return insertReturningId(
        "INSERT INTO family_group (name, owner_guardian_id) VALUES ('Familia', '"
            + guardianId
            + "') RETURNING family_group_id");
  }

  private static UUID insertChild(UUID familyGroupId) throws SQLException {
    return insertReturningId(
        "INSERT INTO child (family_group_id, display_name) VALUES ('"
            + familyGroupId
            + "', 'Menor') RETURNING child_id");
  }

  private static UUID insertDevice(UUID childId) throws SQLException {
    return insertReturningId(
        "INSERT INTO device (child_id, manufacturer, model, os_version, app_version) VALUES ('"
            + childId
            + "', 'google', 'pixel', '16', '0.1.0') RETURNING device_id");
  }

  private static UUID insertDestination(UUID familyGroupId, int radiusMeters) throws SQLException {
    return insertReturningId(
        "INSERT INTO destination (family_group_id, name, icon, latitude, longitude, radius_meters,"
            + " time_zone_id) VALUES ('"
            + familyGroupId
            + "', 'Escuela', 'school', 19.371234, -99.178456, "
            + radiusMeters
            + ", 'America/Mexico_City') RETURNING destination_id");
  }

  private static UUID insertSchedule(UUID destinationId) throws SQLException {
    return insertReturningId(
        "INSERT INTO destination_schedule (destination_id, recurrence_type, days_of_week,"
            + " window_start_time, window_end_time, expected_arrival_time) VALUES ('"
            + destinationId
            + "', 'weekly', '{1,2,3,4,5}', '07:00', '14:00', '07:30')"
            + " RETURNING destination_schedule_id");
  }

  private static UUID insertWatchSession(UUID scheduleId, UUID destinationId, UUID childId)
      throws SQLException {
    return insertReturningId(
        "INSERT INTO watch_session (destination_schedule_id, destination_id, child_id,"
            + " session_date, window_starts_at, window_ends_at) VALUES ('"
            + scheduleId
            + "', '"
            + destinationId
            + "', '"
            + childId
            + "', current_date, now(), now() + interval '7 hours') RETURNING watch_session_id");
  }

  private static UUID insertSafetyEvent(UUID childId, UUID sessionId) throws SQLException {
    return insertReturningId(
        "INSERT INTO safety_event (child_id, event_type_id, watch_session_id, occurred_at,"
            + " dedup_key) SELECT '"
            + childId
            + "', event_type_id, '"
            + sessionId
            + "', now(), 'ARRIVAL:"
            + sessionId
            + "' FROM cat_event_type WHERE code = 'ARRIVAL' RETURNING safety_event_id");
  }

  // ---------------------------------------------------------------------------------------------
  // Acceso JDBC
  // ---------------------------------------------------------------------------------------------

  private static Connection connect() throws SQLException {
    return DriverManager.getConnection(
        postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword());
  }

  private static void execute(String sql) throws SQLException {
    try (Connection connection = connect();
        Statement statement = connection.createStatement()) {
      statement.execute(sql);
    }
  }

  private static UUID insertReturningId(String sql) throws SQLException {
    try (Connection connection = connect();
        Statement statement = connection.createStatement();
        ResultSet resultSet = statement.executeQuery(sql)) {
      resultSet.next();
      return resultSet.getObject(1, UUID.class);
    }
  }

  private static long queryLong(String sql) throws SQLException {
    try (Connection connection = connect();
        Statement statement = connection.createStatement();
        ResultSet resultSet = statement.executeQuery(sql)) {
      resultSet.next();
      return resultSet.getLong(1);
    }
  }

  private static List<String> queryStrings(String sql) throws SQLException {
    List<String> values = new ArrayList<>();
    try (Connection connection = connect();
        Statement statement = connection.createStatement();
        ResultSet resultSet = statement.executeQuery(sql)) {
      while (resultSet.next()) {
        values.add(resultSet.getString(1));
      }
    }
    return values;
  }
}
