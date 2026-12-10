-- =====================================================================================================
-- V1 — Esquema inicial de SafeRoute (PostgreSQL 18)
--
-- Tablas con sus columnas, tipos, nulabilidad, valores por defecto y claves primarias.
-- Los índices están en V2, las claves foráneas, únicas y restricciones de verificación en V3,
-- y la auditoría en V4. El catálogo de tipos de evento se llena con R__cat_event_type.sql.
--
-- Convenciones (SDD §6.1): snake_case singular; clave primaria <tabla>_id uuid con uuidv7() como
-- respaldo (la aplicación genera el UUID v7, ADR-019); campos de control created_at, updated_at e
-- is_active en toda tabla; horas en timestamptz (UTC).
-- =====================================================================================================

-- -----------------------------------------------------------------------------------------------------
-- Identidad
-- -----------------------------------------------------------------------------------------------------

CREATE TABLE guardian (
    guardian_id            uuid          NOT NULL DEFAULT uuidv7(),
    email                  varchar(500)  NOT NULL,
    password_hash          varchar(500),
    display_name           varchar(50)   NOT NULL,
    phone_number           varchar(50),
    photo_url              varchar(500),
    is_email_verified      boolean       NOT NULL DEFAULT false,
    deletion_requested_at  timestamptz,
    created_at             timestamptz   NOT NULL DEFAULT now(),
    updated_at             timestamptz   NOT NULL DEFAULT now(),
    is_active              boolean       NOT NULL DEFAULT true,
    CONSTRAINT pk_guardian PRIMARY KEY (guardian_id)
);
COMMENT ON TABLE guardian IS 'Tutor: usuario con cuenta (rol TUTOR).';
COMMENT ON COLUMN guardian.password_hash IS 'Argon2id; nulo si solo inicia sesión con Google.';
COMMENT ON COLUMN guardian.deletion_requested_at IS 'Solicitud de eliminación; la tarea data-erasure borra físicamente (ADR-010).';

CREATE TABLE external_login (
    external_login_id  uuid          NOT NULL DEFAULT uuidv7(),
    guardian_id        uuid          NOT NULL,
    provider           varchar(50)   NOT NULL,
    subject            varchar(500)  NOT NULL,
    created_at         timestamptz   NOT NULL DEFAULT now(),
    updated_at         timestamptz   NOT NULL DEFAULT now(),
    is_active          boolean       NOT NULL DEFAULT true,
    CONSTRAINT pk_external_login PRIMARY KEY (external_login_id)
);
COMMENT ON TABLE external_login IS 'Identidad externa del tutor (Google).';

CREATE TABLE account_token (
    account_token_id  uuid          NOT NULL DEFAULT uuidv7(),
    guardian_id       uuid          NOT NULL,
    purpose           varchar(50)   NOT NULL,
    token_hash        varchar(500)  NOT NULL,
    expires_at        timestamptz   NOT NULL,
    used_at           timestamptz,
    created_at        timestamptz   NOT NULL DEFAULT now(),
    updated_at        timestamptz   NOT NULL DEFAULT now(),
    is_active         boolean       NOT NULL DEFAULT true,
    CONSTRAINT pk_account_token PRIMARY KEY (account_token_id)
);
COMMENT ON TABLE account_token IS 'Tokens de un solo uso enviados por correo: verificación (24 h) y recuperación (60 min). Solo el hash.';

CREATE TABLE refresh_token (
    refresh_token_id      uuid          NOT NULL DEFAULT uuidv7(),
    principal_type        varchar(50)   NOT NULL,
    principal_id          uuid          NOT NULL,
    token_hash            varchar(500)  NOT NULL,
    family_id             uuid          NOT NULL,
    expires_at            timestamptz,
    revoked_at            timestamptz,
    replaced_by_token_id  uuid,
    created_at            timestamptz   NOT NULL DEFAULT now(),
    updated_at            timestamptz   NOT NULL DEFAULT now(),
    is_active             boolean       NOT NULL DEFAULT true,
    CONSTRAINT pk_refresh_token PRIMARY KEY (refresh_token_id)
);
COMMENT ON TABLE refresh_token IS 'Tokens de refresco rotativos de tutores y dispositivos (SDD §4.8). principal_id es polimórfico: sin FK.';
COMMENT ON COLUMN refresh_token.family_id IS 'Familia de rotación: reutilizar un token rotado revoca toda la familia.';

-- -----------------------------------------------------------------------------------------------------
-- Grupo familiar
-- -----------------------------------------------------------------------------------------------------

CREATE TABLE family_group (
    family_group_id    uuid         NOT NULL DEFAULT uuidv7(),
    name               varchar(50)  NOT NULL,
    owner_guardian_id  uuid         NOT NULL,
    created_at         timestamptz  NOT NULL DEFAULT now(),
    updated_at         timestamptz  NOT NULL DEFAULT now(),
    is_active          boolean      NOT NULL DEFAULT true,
    CONSTRAINT pk_family_group PRIMARY KEY (family_group_id)
);

CREATE TABLE family_membership (
    family_membership_id  uuid         NOT NULL DEFAULT uuidv7(),
    family_group_id       uuid         NOT NULL,
    guardian_id           uuid         NOT NULL,
    role                  varchar(50)  NOT NULL,
    created_at            timestamptz  NOT NULL DEFAULT now(),
    updated_at            timestamptz  NOT NULL DEFAULT now(),
    is_active             boolean      NOT NULL DEFAULT true,
    CONSTRAINT pk_family_membership PRIMARY KEY (family_membership_id)
);
COMMENT ON COLUMN family_membership.is_active IS 'false = tutor revocado (RF-012, baja lógica).';

CREATE TABLE invitation (
    invitation_id            uuid          NOT NULL DEFAULT uuidv7(),
    family_group_id          uuid          NOT NULL,
    invited_by_guardian_id   uuid,
    email                    varchar(500),
    token_hash               varchar(500)  NOT NULL,
    expires_at               timestamptz   NOT NULL,
    accepted_at              timestamptz,
    accepted_by_guardian_id  uuid,
    created_at               timestamptz   NOT NULL DEFAULT now(),
    updated_at               timestamptz   NOT NULL DEFAULT now(),
    is_active                boolean       NOT NULL DEFAULT true,
    CONSTRAINT pk_invitation PRIMARY KEY (invitation_id)
);
COMMENT ON COLUMN invitation.email IS 'Nulo si la invitación es por enlace.';

-- -----------------------------------------------------------------------------------------------------
-- Menores y dispositivos
-- -----------------------------------------------------------------------------------------------------

CREATE TABLE child (
    child_id         uuid          NOT NULL DEFAULT uuidv7(),
    family_group_id  uuid          NOT NULL,
    display_name     varchar(50)   NOT NULL,
    birth_year       smallint,
    photo_url        varchar(500),
    created_at       timestamptz   NOT NULL DEFAULT now(),
    updated_at       timestamptz   NOT NULL DEFAULT now(),
    is_active        boolean       NOT NULL DEFAULT true,
    CONSTRAINT pk_child PRIMARY KEY (child_id)
);
COMMENT ON TABLE child IS 'Menor (rol CHILD). Datos mínimos: alias, año de nacimiento y foto opcionales.';

CREATE TABLE device (
    device_id                       uuid          NOT NULL DEFAULT uuidv7(),
    child_id                        uuid          NOT NULL,
    manufacturer                    varchar(50)   NOT NULL,
    model                           varchar(50)   NOT NULL,
    os_version                      varchar(50)   NOT NULL,
    app_version                     varchar(50)   NOT NULL,
    push_token                      varchar(500),
    location_permission             varchar(50)   NOT NULL DEFAULT 'denied',
    is_precise_location             boolean       NOT NULL DEFAULT false,
    is_battery_optimization_exempt  boolean       NOT NULL DEFAULT false,
    pairing_status                  varchar(50)   NOT NULL DEFAULT 'incomplete',
    battery_level                   smallint,
    applied_config_version          integer       NOT NULL DEFAULT 0,
    last_seen_at                    timestamptz,
    paired_at                       timestamptz   NOT NULL DEFAULT now(),
    unpaired_at                     timestamptz,
    created_at                      timestamptz   NOT NULL DEFAULT now(),
    updated_at                      timestamptz   NOT NULL DEFAULT now(),
    is_active                       boolean       NOT NULL DEFAULT true,
    CONSTRAINT pk_device PRIMARY KEY (device_id)
);
COMMENT ON TABLE device IS 'Dispositivo vinculado del menor. Como máximo uno activo por menor (RF-016).';

CREATE TABLE pairing_code (
    pairing_code_id         uuid          NOT NULL DEFAULT uuidv7(),
    child_id                uuid          NOT NULL,
    code_hash               varchar(500)  NOT NULL,
    expires_at              timestamptz   NOT NULL,
    redeemed_at             timestamptz,
    created_by_guardian_id  uuid,
    created_at              timestamptz   NOT NULL DEFAULT now(),
    updated_at              timestamptz   NOT NULL DEFAULT now(),
    is_active               boolean       NOT NULL DEFAULT true,
    CONSTRAINT pk_pairing_code PRIMARY KEY (pairing_code_id)
);
COMMENT ON TABLE pairing_code IS 'Código de vinculación de un solo uso, vigente 15 minutos (RF-015).';

-- -----------------------------------------------------------------------------------------------------
-- Destinos y sesiones de vigilancia
-- -----------------------------------------------------------------------------------------------------

CREATE TABLE destination (
    destination_id   uuid          NOT NULL DEFAULT uuidv7(),
    family_group_id  uuid          NOT NULL,
    name             varchar(50)   NOT NULL,
    icon             varchar(50)   NOT NULL,
    address          varchar(500),
    latitude         numeric(9,6)  NOT NULL,
    longitude        numeric(9,6)  NOT NULL,
    radius_meters    integer       NOT NULL DEFAULT 150,
    time_zone_id     varchar(50)   NOT NULL,
    status           varchar(50)   NOT NULL DEFAULT 'active',
    config_version   integer       NOT NULL DEFAULT 1,
    version          bigint        NOT NULL DEFAULT 0,
    created_at       timestamptz   NOT NULL DEFAULT now(),
    updated_at       timestamptz   NOT NULL DEFAULT now(),
    is_active        boolean       NOT NULL DEFAULT true,
    CONSTRAINT pk_destination PRIMARY KEY (destination_id)
);
COMMENT ON COLUMN destination.time_zone_id IS 'Zona IANA en la que se evalúan los horarios (RF-028).';
COMMENT ON COLUMN destination.config_version IS 'Se incrementa en cada cambio; el dispositivo confirma la versión aplicada (RF-027).';
COMMENT ON COLUMN destination.version IS 'Bloqueo optimista (@Version de JPA).';

CREATE TABLE destination_child (
    destination_child_id  uuid         NOT NULL DEFAULT uuidv7(),
    destination_id        uuid         NOT NULL,
    child_id              uuid         NOT NULL,
    created_at            timestamptz  NOT NULL DEFAULT now(),
    updated_at            timestamptz  NOT NULL DEFAULT now(),
    is_active             boolean      NOT NULL DEFAULT true,
    CONSTRAINT pk_destination_child PRIMARY KEY (destination_child_id)
);
COMMENT ON TABLE destination_child IS 'Asignación de destinos a menores. El límite de 10 activos por menor se valida en el dominio (RF-026).';

CREATE TABLE destination_schedule (
    destination_schedule_id  uuid         NOT NULL DEFAULT uuidv7(),
    destination_id           uuid         NOT NULL,
    recurrence_type          varchar(50)  NOT NULL,
    specific_date            date,
    days_of_week             smallint[],
    window_start_time        time         NOT NULL,
    window_end_time          time         NOT NULL,
    expected_arrival_time    time,
    tolerance_minutes        smallint     NOT NULL DEFAULT 15,
    created_at               timestamptz  NOT NULL DEFAULT now(),
    updated_at               timestamptz  NOT NULL DEFAULT now(),
    is_active                boolean      NOT NULL DEFAULT true,
    CONSTRAINT pk_destination_schedule PRIMARY KEY (destination_schedule_id)
);
COMMENT ON COLUMN destination_schedule.days_of_week IS 'Días ISO 8601: 1 = lunes … 7 = domingo.';
COMMENT ON COLUMN destination_schedule.is_active IS 'Un horario reemplazado se desactiva, no se borra: conserva el historial de sesiones.';

CREATE TABLE watch_session (
    watch_session_id           uuid         NOT NULL DEFAULT uuidv7(),
    destination_schedule_id    uuid         NOT NULL,
    destination_id             uuid         NOT NULL,
    child_id                   uuid         NOT NULL,
    session_date               date         NOT NULL,
    window_starts_at           timestamptz  NOT NULL,
    window_ends_at             timestamptz  NOT NULL,
    arrival_deadline_at        timestamptz,
    status                     varchar(50)  NOT NULL DEFAULT 'scheduled',
    arrived_at                 timestamptz,
    last_departed_at           timestamptz,
    verification_cycle         integer      NOT NULL DEFAULT 0,
    last_verified_at           timestamptz,
    pending_departure_since    timestamptz,
    consecutive_failed_checks  smallint     NOT NULL DEFAULT 0,
    is_offline_alerted         boolean      NOT NULL DEFAULT false,
    version                    bigint       NOT NULL DEFAULT 0,
    created_at                 timestamptz  NOT NULL DEFAULT now(),
    updated_at                 timestamptz  NOT NULL DEFAULT now(),
    is_active                  boolean      NOT NULL DEFAULT true,
    CONSTRAINT pk_watch_session PRIMARY KEY (watch_session_id)
);
COMMENT ON TABLE watch_session IS 'Instancia de un horario para un menor y una fecha (SDD §4.5). Retención 30 días.';
COMMENT ON COLUMN watch_session.session_date IS 'Fecha civil en la zona horaria del destino.';

-- -----------------------------------------------------------------------------------------------------
-- Eventos, ubicaciones y notificaciones
-- -----------------------------------------------------------------------------------------------------

CREATE TABLE cat_event_type (
    event_type_id           uuid          NOT NULL DEFAULT uuidv7(),
    code                    varchar(50)   NOT NULL,
    description             varchar(500)  NOT NULL,
    is_priority_by_default  boolean       NOT NULL DEFAULT false,
    created_at              timestamptz   NOT NULL DEFAULT now(),
    updated_at              timestamptz   NOT NULL DEFAULT now(),
    is_active               boolean       NOT NULL DEFAULT true,
    CONSTRAINT pk_cat_event_type PRIMARY KEY (event_type_id)
);
COMMENT ON TABLE cat_event_type IS 'Catálogo de tipos de evento; se identifica por code (R__cat_event_type.sql).';

-- Eventos crudos del dispositivo. Particionada por mes sobre occurred_at; retención 30 días.
CREATE TABLE device_event (
    device_event_id        uuid          NOT NULL,
    device_id              uuid          NOT NULL,
    type                   varchar(50)   NOT NULL,
    destination_id         uuid,
    occurred_at            timestamptz   NOT NULL,
    effective_occurred_at  timestamptz   NOT NULL,
    received_at            timestamptz   NOT NULL DEFAULT now(),
    latitude               numeric(9,6),
    longitude              numeric(9,6),
    accuracy_meters        numeric(7,1),
    is_mock                boolean       NOT NULL DEFAULT false,
    payload                jsonb,
    processing_status      varchar(50)   NOT NULL DEFAULT 'pending',
    created_at             timestamptz   NOT NULL DEFAULT now(),
    updated_at             timestamptz   NOT NULL DEFAULT now(),
    is_active              boolean       NOT NULL DEFAULT true,
    -- La clave de partición forma parte de la clave primaria. occurred_at es la hora tal como la
    -- reporta el dispositivo y no cambia entre reintentos, así que (device_event_id, occurred_at)
    -- sigue deduplicando (RF-037).
    CONSTRAINT pk_device_event PRIMARY KEY (device_event_id, occurred_at)
) PARTITION BY RANGE (occurred_at);
COMMENT ON COLUMN device_event.device_event_id IS 'UUID v7 generado en el dispositivo (deduplicación).';
COMMENT ON COLUMN device_event.occurred_at IS 'Hora reportada por el dispositivo, inmutable. Clave de partición.';
COMMENT ON COLUMN device_event.effective_occurred_at IS 'Hora usada por las reglas: occurred_at corregida si supera received_at + 2 min (SDD §8.2).';

CREATE TABLE location_request (
    location_request_id       uuid         NOT NULL DEFAULT uuidv7(),
    child_id                  uuid         NOT NULL,
    requested_by_guardian_id  uuid,
    reason                    varchar(50)  NOT NULL,
    watch_session_id          uuid,
    status                    varchar(50)  NOT NULL DEFAULT 'pending',
    responded_at              timestamptz,
    created_at                timestamptz  NOT NULL DEFAULT now(),
    updated_at                timestamptz  NOT NULL DEFAULT now(),
    is_active                 boolean      NOT NULL DEFAULT true,
    CONSTRAINT pk_location_request PRIMARY KEY (location_request_id)
);
COMMENT ON COLUMN location_request.requested_by_guardian_id IS 'Nulo si la solicita el sistema (verificación, plazo de llegada).';

-- Ubicaciones puntuales. Particionada por mes sobre captured_at; retención 30 días.
CREATE TABLE location_sample (
    location_sample_id   uuid          NOT NULL DEFAULT uuidv7(),
    device_id            uuid          NOT NULL,
    child_id             uuid          NOT NULL,
    location_request_id  uuid,
    source               varchar(50)   NOT NULL,
    captured_at          timestamptz   NOT NULL,
    latitude             numeric(9,6)  NOT NULL,
    longitude            numeric(9,6)  NOT NULL,
    accuracy_meters      numeric(7,1)  NOT NULL,
    is_mock              boolean       NOT NULL DEFAULT false,
    created_at           timestamptz   NOT NULL DEFAULT now(),
    updated_at           timestamptz   NOT NULL DEFAULT now(),
    is_active            boolean       NOT NULL DEFAULT true,
    CONSTRAINT pk_location_sample PRIMARY KEY (location_sample_id, captured_at)
) PARTITION BY RANGE (captured_at);
COMMENT ON COLUMN location_sample.child_id IS 'Desnormalizado para el historial aunque cambie el dispositivo (RF-046).';

CREATE TABLE safety_event (
    safety_event_id         uuid          NOT NULL DEFAULT uuidv7(),
    child_id                uuid          NOT NULL,
    event_type_id           uuid          NOT NULL,
    watch_session_id        uuid,
    destination_id          uuid,
    location_sample_id      uuid,
    occurred_at             timestamptz   NOT NULL,
    latitude                numeric(9,6),
    longitude               numeric(9,6),
    accuracy_meters         numeric(7,1),
    is_location_unverified  boolean       NOT NULL DEFAULT false,
    detected_by             varchar(50),
    actor_guardian_id       uuid,
    dedup_key               varchar(500)  NOT NULL,
    created_at              timestamptz   NOT NULL DEFAULT now(),
    updated_at              timestamptz   NOT NULL DEFAULT now(),
    is_active               boolean       NOT NULL DEFAULT true,
    CONSTRAINT pk_safety_event PRIMARY KEY (safety_event_id)
);
COMMENT ON TABLE safety_event IS 'Evento validado (llegada, salida, no llegada, estado del dispositivo). Retención 30 días.';
COMMENT ON COLUMN safety_event.location_sample_id IS 'Sin FK: location_sample está particionada y su clave incluye captured_at.';
COMMENT ON COLUMN safety_event.dedup_key IS 'Garantiza un evento por regla, p. ej. ARRIVAL:{watch_session_id} (RF-031).';

CREATE TABLE safety_event_daily_stat (
    safety_event_daily_stat_id  uuid         NOT NULL DEFAULT uuidv7(),
    stat_date                   date         NOT NULL,
    event_type_id               uuid         NOT NULL,
    event_count                 integer      NOT NULL DEFAULT 0,
    created_at                  timestamptz  NOT NULL DEFAULT now(),
    updated_at                  timestamptz  NOT NULL DEFAULT now(),
    is_active                   boolean      NOT NULL DEFAULT true,
    CONSTRAINT pk_safety_event_daily_stat PRIMARY KEY (safety_event_daily_stat_id)
);
COMMENT ON TABLE safety_event_daily_stat IS 'Agregado anónimo que sobrevive a la purga de 30 días (RNF-PRI-03): sin menor, grupo ni coordenadas.';

CREATE TABLE guardian_push_token (
    guardian_push_token_id  uuid          NOT NULL DEFAULT uuidv7(),
    guardian_id             uuid          NOT NULL,
    token                   varchar(500)  NOT NULL,
    last_registered_at      timestamptz   NOT NULL DEFAULT now(),
    invalidated_at          timestamptz,
    created_at              timestamptz   NOT NULL DEFAULT now(),
    updated_at              timestamptz   NOT NULL DEFAULT now(),
    is_active               boolean       NOT NULL DEFAULT true,
    CONSTRAINT pk_guardian_push_token PRIMARY KEY (guardian_push_token_id)
);

CREATE TABLE notification_preference (
    notification_preference_id  uuid         NOT NULL DEFAULT uuidv7(),
    guardian_id                 uuid         NOT NULL,
    destination_id              uuid,
    event_type_id               uuid         NOT NULL,
    is_enabled                  boolean      NOT NULL DEFAULT true,
    is_priority                 boolean      NOT NULL DEFAULT false,
    created_at                  timestamptz  NOT NULL DEFAULT now(),
    updated_at                  timestamptz  NOT NULL DEFAULT now(),
    is_active                   boolean      NOT NULL DEFAULT true,
    CONSTRAINT pk_notification_preference PRIMARY KEY (notification_preference_id)
);
COMMENT ON COLUMN notification_preference.destination_id IS 'Nulo = preferencia global del tutor.';

CREATE TABLE notification (
    notification_id      uuid          NOT NULL DEFAULT uuidv7(),
    safety_event_id      uuid          NOT NULL,
    guardian_id          uuid          NOT NULL,
    priority             varchar(50)   NOT NULL,
    status               varchar(50)   NOT NULL DEFAULT 'pending',
    attempts             smallint      NOT NULL DEFAULT 0,
    provider_message_id  varchar(500),
    last_error_code      varchar(50),
    sent_at              timestamptz,
    read_at              timestamptz,
    created_at           timestamptz   NOT NULL DEFAULT now(),
    updated_at           timestamptz   NOT NULL DEFAULT now(),
    is_active            boolean       NOT NULL DEFAULT true,
    CONSTRAINT pk_notification PRIMARY KEY (notification_id)
);
COMMENT ON TABLE notification IS 'Una notificación por evento y tutor; se elimina con su evento (30 días).';

-- -----------------------------------------------------------------------------------------------------
-- Privacidad y operación
-- -----------------------------------------------------------------------------------------------------

CREATE TABLE privacy_notice (
    privacy_notice_id  uuid          NOT NULL DEFAULT uuidv7(),
    version            varchar(50)   NOT NULL,
    published_at       timestamptz   NOT NULL,
    url                varchar(500)  NOT NULL,
    created_at         timestamptz   NOT NULL DEFAULT now(),
    updated_at         timestamptz   NOT NULL DEFAULT now(),
    is_active          boolean       NOT NULL DEFAULT true,
    CONSTRAINT pk_privacy_notice PRIMARY KEY (privacy_notice_id)
);

CREATE TABLE consent (
    consent_id         uuid         NOT NULL DEFAULT uuidv7(),
    guardian_id        uuid         NOT NULL,
    privacy_notice_id  uuid         NOT NULL,
    scope              varchar(50)  NOT NULL,
    granted_at         timestamptz  NOT NULL DEFAULT now(),
    revoked_at         timestamptz,
    created_at         timestamptz  NOT NULL DEFAULT now(),
    updated_at         timestamptz  NOT NULL DEFAULT now(),
    is_active          boolean      NOT NULL DEFAULT true,
    CONSTRAINT pk_consent PRIMARY KEY (consent_id)
);

CREATE TABLE data_export (
    data_export_id            uuid          NOT NULL DEFAULT uuidv7(),
    family_group_id           uuid          NOT NULL,
    requested_by_guardian_id  uuid,
    status                    varchar(50)   NOT NULL DEFAULT 'pending',
    file_path                 varchar(500),
    expires_at                timestamptz,
    created_at                timestamptz   NOT NULL DEFAULT now(),
    updated_at                timestamptz   NOT NULL DEFAULT now(),
    is_active                 boolean       NOT NULL DEFAULT true,
    CONSTRAINT pk_data_export PRIMARY KEY (data_export_id)
);

CREATE TABLE failed_task (
    failed_task_id  uuid          NOT NULL DEFAULT uuidv7(),
    task_name       varchar(500)  NOT NULL,
    task_instance   text          NOT NULL,
    error_code      varchar(50)   NOT NULL,
    error_detail    text,
    failed_at       timestamptz   NOT NULL DEFAULT now(),
    correlation_id  varchar(50),
    created_at      timestamptz   NOT NULL DEFAULT now(),
    updated_at      timestamptz   NOT NULL DEFAULT now(),
    is_active       boolean       NOT NULL DEFAULT true,
    CONSTRAINT pk_failed_task PRIMARY KEY (failed_task_id)
);
COMMENT ON TABLE failed_task IS 'Tareas de db-scheduler que agotaron sus reintentos (SDD §4.7). Alimenta una alerta operativa.';

-- -----------------------------------------------------------------------------------------------------
-- Particiones iniciales: mes en curso y dos siguientes. La tarea partition-maintenance crea las
-- posteriores (SDD §4.7) y retention-purge elimina las vencidas (SDD §4.12).
-- -----------------------------------------------------------------------------------------------------

DO $$
DECLARE
    month_start date;
    month_end   date;
    parent      text;
BEGIN
    FOREACH parent IN ARRAY ARRAY['device_event', 'location_sample'] LOOP
        FOR i IN 0..2 LOOP
            month_start := (date_trunc('month', now() AT TIME ZONE 'UTC') + make_interval(months => i))::date;
            month_end   := (month_start + interval '1 month')::date;
            EXECUTE format(
                'CREATE TABLE IF NOT EXISTS %I PARTITION OF %I FOR VALUES FROM (%L) TO (%L)',
                parent || '_' || to_char(month_start, 'YYYY_MM'), parent,
                -- Límites a medianoche UTC, sin depender de la zona horaria de la sesión.
                month_start::timestamp AT TIME ZONE 'UTC', month_end::timestamp AT TIME ZONE 'UTC');
        END LOOP;
    END LOOP;
END
$$;
