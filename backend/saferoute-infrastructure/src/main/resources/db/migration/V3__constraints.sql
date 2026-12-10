-- =====================================================================================================
-- V3 — Restricciones: claves foráneas, unicidad y verificación
--
-- Todas las restricciones llevan nombre explícito (pk_, fk_, uq_, ck_), para que el nombre diga qué
-- regla se violó y sea idéntico en todos los ambientes (SDD §6.1).
--
-- Política de borrado de las claves foráneas:
--   CASCADE   El hijo no tiene sentido sin el padre. Permite que data-erasure elimine el agregado
--             completo de un grupo o de un menor con un solo DELETE (RF-063, ADR-010).
--   SET NULL  Referencia opcional que debe sobrevivir al padre (p. ej., el tutor que generó un código).
--   NO ACTION Protege historial: el padre no se puede borrar mientras existan hijos, salvo que ambos
--             se borren en la misma sentencia (cascada del agregado). En operación normal los
--             padres se desactivan (is_active = false), no se borran.
-- =====================================================================================================

-- -----------------------------------------------------------------------------------------------------
-- Identidad
-- -----------------------------------------------------------------------------------------------------

ALTER TABLE guardian
    ADD CONSTRAINT uq_guardian_email UNIQUE (email),
    ADD CONSTRAINT ck_guardian_email_lowercase CHECK (email = lower(email)),
    ADD CONSTRAINT ck_guardian_phone_number_e164 CHECK (phone_number IS NULL OR phone_number ~ '^\+[1-9][0-9]{7,14}$');

ALTER TABLE external_login
    ADD CONSTRAINT fk_external_login_guardian_guardian_id
        FOREIGN KEY (guardian_id) REFERENCES guardian (guardian_id) ON DELETE CASCADE,
    ADD CONSTRAINT uq_external_login_provider_subject UNIQUE (provider, subject),
    ADD CONSTRAINT ck_external_login_provider CHECK (provider IN ('google'));

ALTER TABLE account_token
    ADD CONSTRAINT fk_account_token_guardian_guardian_id
        FOREIGN KEY (guardian_id) REFERENCES guardian (guardian_id) ON DELETE CASCADE,
    ADD CONSTRAINT uq_account_token_token_hash UNIQUE (token_hash),
    ADD CONSTRAINT ck_account_token_purpose CHECK (purpose IN ('email_verification', 'password_reset')),
    ADD CONSTRAINT ck_account_token_expires_after_creation CHECK (expires_at > created_at);

ALTER TABLE refresh_token
    ADD CONSTRAINT fk_refresh_token_refresh_token_replaced_by_token_id
        FOREIGN KEY (replaced_by_token_id) REFERENCES refresh_token (refresh_token_id) ON DELETE SET NULL,
    ADD CONSTRAINT uq_refresh_token_token_hash UNIQUE (token_hash),
    ADD CONSTRAINT ck_refresh_token_principal_type CHECK (principal_type IN ('guardian', 'device')),
    -- Los tokens de tutor caducan (30 días); los de dispositivo no caducan por inactividad (SDD §4.8).
    ADD CONSTRAINT ck_refresh_token_expires_at_by_principal CHECK (principal_type = 'device' OR expires_at IS NOT NULL);

-- -----------------------------------------------------------------------------------------------------
-- Grupo familiar
-- -----------------------------------------------------------------------------------------------------

ALTER TABLE family_group
    -- NO ACTION: el tutor principal transfiere el rol o se elimina el grupo antes que su cuenta (CU-09).
    ADD CONSTRAINT fk_family_group_guardian_owner_guardian_id
        FOREIGN KEY (owner_guardian_id) REFERENCES guardian (guardian_id);

ALTER TABLE family_membership
    ADD CONSTRAINT fk_family_membership_family_group_family_group_id
        FOREIGN KEY (family_group_id) REFERENCES family_group (family_group_id) ON DELETE CASCADE,
    ADD CONSTRAINT fk_family_membership_guardian_guardian_id
        FOREIGN KEY (guardian_id) REFERENCES guardian (guardian_id) ON DELETE CASCADE,
    ADD CONSTRAINT uq_family_membership_family_group_id_guardian_id UNIQUE (family_group_id, guardian_id),
    ADD CONSTRAINT ck_family_membership_role CHECK (role IN ('owner', 'member'));

-- Un solo tutor principal activo por grupo.
CREATE UNIQUE INDEX uq_family_membership_family_group_id_owner
    ON family_membership (family_group_id) WHERE role = 'owner' AND is_active;

ALTER TABLE invitation
    ADD CONSTRAINT fk_invitation_family_group_family_group_id
        FOREIGN KEY (family_group_id) REFERENCES family_group (family_group_id) ON DELETE CASCADE,
    ADD CONSTRAINT fk_invitation_guardian_invited_by_guardian_id
        FOREIGN KEY (invited_by_guardian_id) REFERENCES guardian (guardian_id) ON DELETE SET NULL,
    ADD CONSTRAINT fk_invitation_guardian_accepted_by_guardian_id
        FOREIGN KEY (accepted_by_guardian_id) REFERENCES guardian (guardian_id) ON DELETE SET NULL,
    ADD CONSTRAINT uq_invitation_token_hash UNIQUE (token_hash),
    ADD CONSTRAINT ck_invitation_email_lowercase CHECK (email IS NULL OR email = lower(email)),
    ADD CONSTRAINT ck_invitation_expires_after_creation CHECK (expires_at > created_at);

-- -----------------------------------------------------------------------------------------------------
-- Menores y dispositivos
-- -----------------------------------------------------------------------------------------------------

ALTER TABLE child
    ADD CONSTRAINT fk_child_family_group_family_group_id
        FOREIGN KEY (family_group_id) REFERENCES family_group (family_group_id) ON DELETE CASCADE,
    ADD CONSTRAINT ck_child_birth_year CHECK (birth_year IS NULL OR birth_year BETWEEN 2000 AND 2100);

ALTER TABLE device
    ADD CONSTRAINT fk_device_child_child_id
        FOREIGN KEY (child_id) REFERENCES child (child_id) ON DELETE CASCADE,
    ADD CONSTRAINT ck_device_location_permission CHECK (location_permission IN ('always', 'while_in_use', 'denied')),
    ADD CONSTRAINT ck_device_pairing_status CHECK (pairing_status IN ('complete', 'incomplete')),
    ADD CONSTRAINT ck_device_battery_level CHECK (battery_level IS NULL OR battery_level BETWEEN 0 AND 100),
    ADD CONSTRAINT ck_device_unpaired_inactive CHECK (unpaired_at IS NULL OR NOT is_active);

-- RF-016: como máximo un dispositivo activo por menor.
CREATE UNIQUE INDEX uq_device_child_id_active ON device (child_id) WHERE is_active;

ALTER TABLE pairing_code
    ADD CONSTRAINT fk_pairing_code_child_child_id
        FOREIGN KEY (child_id) REFERENCES child (child_id) ON DELETE CASCADE,
    ADD CONSTRAINT fk_pairing_code_guardian_created_by_guardian_id
        FOREIGN KEY (created_by_guardian_id) REFERENCES guardian (guardian_id) ON DELETE SET NULL,
    ADD CONSTRAINT uq_pairing_code_code_hash UNIQUE (code_hash),
    ADD CONSTRAINT ck_pairing_code_expires_after_creation CHECK (expires_at > created_at);

-- -----------------------------------------------------------------------------------------------------
-- Destinos y sesiones de vigilancia
-- -----------------------------------------------------------------------------------------------------

ALTER TABLE destination
    ADD CONSTRAINT fk_destination_family_group_family_group_id
        FOREIGN KEY (family_group_id) REFERENCES family_group (family_group_id) ON DELETE CASCADE,
    ADD CONSTRAINT ck_destination_latitude CHECK (latitude BETWEEN -90 AND 90),
    ADD CONSTRAINT ck_destination_longitude CHECK (longitude BETWEEN -180 AND 180),
    ADD CONSTRAINT ck_destination_radius_meters CHECK (radius_meters BETWEEN 100 AND 1000),
    ADD CONSTRAINT ck_destination_status CHECK (status IN ('active', 'paused')),
    ADD CONSTRAINT ck_destination_config_version CHECK (config_version >= 1);

ALTER TABLE destination_child
    ADD CONSTRAINT fk_destination_child_destination_destination_id
        FOREIGN KEY (destination_id) REFERENCES destination (destination_id) ON DELETE CASCADE,
    ADD CONSTRAINT fk_destination_child_child_child_id
        FOREIGN KEY (child_id) REFERENCES child (child_id) ON DELETE CASCADE,
    ADD CONSTRAINT uq_destination_child_destination_id_child_id UNIQUE (destination_id, child_id);

ALTER TABLE destination_schedule
    ADD CONSTRAINT fk_destination_schedule_destination_destination_id
        FOREIGN KEY (destination_id) REFERENCES destination (destination_id) ON DELETE CASCADE,
    ADD CONSTRAINT ck_destination_schedule_recurrence CHECK (
        (recurrence_type = 'once' AND specific_date IS NOT NULL AND days_of_week IS NULL)
        OR (recurrence_type = 'weekly' AND specific_date IS NULL
            AND cardinality(days_of_week) BETWEEN 1 AND 7
            AND days_of_week <@ ARRAY[1, 2, 3, 4, 5, 6, 7]::smallint[])),
    ADD CONSTRAINT ck_destination_schedule_window_order CHECK (window_end_time > window_start_time),
    ADD CONSTRAINT ck_destination_schedule_expected_arrival_in_window CHECK (
        expected_arrival_time IS NULL OR expected_arrival_time BETWEEN window_start_time AND window_end_time),
    ADD CONSTRAINT ck_destination_schedule_tolerance_minutes CHECK (tolerance_minutes BETWEEN 5 AND 60);

ALTER TABLE watch_session
    -- NO ACTION: un horario con sesiones no se borra; al reemplazarlo se desactiva y se conserva el historial.
    ADD CONSTRAINT fk_watch_session_destination_schedule_destination_schedule_id
        FOREIGN KEY (destination_schedule_id) REFERENCES destination_schedule (destination_schedule_id),
    ADD CONSTRAINT fk_watch_session_destination_destination_id
        FOREIGN KEY (destination_id) REFERENCES destination (destination_id) ON DELETE CASCADE,
    ADD CONSTRAINT fk_watch_session_child_child_id
        FOREIGN KEY (child_id) REFERENCES child (child_id) ON DELETE CASCADE,
    ADD CONSTRAINT uq_watch_session_schedule_child_date UNIQUE (destination_schedule_id, child_id, session_date),
    ADD CONSTRAINT ck_watch_session_status CHECK (
        status IN ('scheduled', 'awaiting', 'overdue', 'present', 'away', 'closed', 'cancelled')),
    ADD CONSTRAINT ck_watch_session_window_order CHECK (window_ends_at > window_starts_at),
    ADD CONSTRAINT ck_watch_session_arrival_deadline_in_window CHECK (
        arrival_deadline_at IS NULL OR arrival_deadline_at >= window_starts_at),
    ADD CONSTRAINT ck_watch_session_present_has_arrival CHECK (
        status NOT IN ('present', 'away') OR arrived_at IS NOT NULL),
    ADD CONSTRAINT ck_watch_session_counters CHECK (verification_cycle >= 0 AND consecutive_failed_checks >= 0);

-- -----------------------------------------------------------------------------------------------------
-- Eventos, ubicaciones y notificaciones
-- -----------------------------------------------------------------------------------------------------

ALTER TABLE cat_event_type
    ADD CONSTRAINT uq_cat_event_type_code UNIQUE (code);

ALTER TABLE device_event
    ADD CONSTRAINT fk_device_event_device_device_id
        FOREIGN KEY (device_id) REFERENCES device (device_id) ON DELETE CASCADE,
    ADD CONSTRAINT fk_device_event_destination_destination_id
        FOREIGN KEY (destination_id) REFERENCES destination (destination_id) ON DELETE SET NULL,
    ADD CONSTRAINT ck_device_event_type CHECK (
        type IN ('GEOFENCE_DWELL', 'GEOFENCE_EXIT', 'PERMISSION_CHANGED', 'BATTERY_LOW', 'GEOFENCE_NOT_AVAILABLE')),
    ADD CONSTRAINT ck_device_event_processing_status CHECK (processing_status IN ('pending', 'processed', 'ignored')),
    ADD CONSTRAINT ck_device_event_latitude CHECK (latitude IS NULL OR latitude BETWEEN -90 AND 90),
    ADD CONSTRAINT ck_device_event_longitude CHECK (longitude IS NULL OR longitude BETWEEN -180 AND 180),
    ADD CONSTRAINT ck_device_event_accuracy_meters CHECK (accuracy_meters IS NULL OR accuracy_meters >= 0),
    ADD CONSTRAINT ck_device_event_coordinates_together CHECK (
        (latitude IS NULL) = (longitude IS NULL) AND (latitude IS NULL) = (accuracy_meters IS NULL));

ALTER TABLE location_request
    ADD CONSTRAINT fk_location_request_child_child_id
        FOREIGN KEY (child_id) REFERENCES child (child_id) ON DELETE CASCADE,
    ADD CONSTRAINT fk_location_request_guardian_requested_by_guardian_id
        FOREIGN KEY (requested_by_guardian_id) REFERENCES guardian (guardian_id) ON DELETE SET NULL,
    ADD CONSTRAINT fk_location_request_watch_session_watch_session_id
        FOREIGN KEY (watch_session_id) REFERENCES watch_session (watch_session_id) ON DELETE SET NULL,
    ADD CONSTRAINT ck_location_request_reason CHECK (
        reason IN ('on_demand', 'verification', 'arrival_deadline', 'arrival_confirmation')),
    ADD CONSTRAINT ck_location_request_status CHECK (status IN ('pending', 'fulfilled', 'timed_out'));

ALTER TABLE location_sample
    ADD CONSTRAINT fk_location_sample_device_device_id
        FOREIGN KEY (device_id) REFERENCES device (device_id) ON DELETE CASCADE,
    ADD CONSTRAINT fk_location_sample_child_child_id
        FOREIGN KEY (child_id) REFERENCES child (child_id) ON DELETE CASCADE,
    ADD CONSTRAINT fk_location_sample_location_request_location_request_id
        FOREIGN KEY (location_request_id) REFERENCES location_request (location_request_id) ON DELETE SET NULL,
    ADD CONSTRAINT ck_location_sample_source CHECK (source IN ('on_demand', 'verification', 'event')),
    ADD CONSTRAINT ck_location_sample_latitude CHECK (latitude BETWEEN -90 AND 90),
    ADD CONSTRAINT ck_location_sample_longitude CHECK (longitude BETWEEN -180 AND 180),
    ADD CONSTRAINT ck_location_sample_accuracy_meters CHECK (accuracy_meters >= 0);

ALTER TABLE safety_event
    ADD CONSTRAINT fk_safety_event_child_child_id
        FOREIGN KEY (child_id) REFERENCES child (child_id) ON DELETE CASCADE,
    ADD CONSTRAINT fk_safety_event_cat_event_type_event_type_id
        FOREIGN KEY (event_type_id) REFERENCES cat_event_type (event_type_id),
    ADD CONSTRAINT fk_safety_event_watch_session_watch_session_id
        FOREIGN KEY (watch_session_id) REFERENCES watch_session (watch_session_id) ON DELETE SET NULL,
    ADD CONSTRAINT fk_safety_event_destination_destination_id
        FOREIGN KEY (destination_id) REFERENCES destination (destination_id) ON DELETE SET NULL,
    ADD CONSTRAINT fk_safety_event_guardian_actor_guardian_id
        FOREIGN KEY (actor_guardian_id) REFERENCES guardian (guardian_id) ON DELETE SET NULL,
    ADD CONSTRAINT uq_safety_event_dedup_key UNIQUE (dedup_key),
    ADD CONSTRAINT ck_safety_event_detected_by CHECK (
        detected_by IS NULL OR detected_by IN
            ('geofence_dwell', 'geofence_exit', 'verification', 'arrival_deadline', 'device_report', 'on_demand')),
    ADD CONSTRAINT ck_safety_event_latitude CHECK (latitude IS NULL OR latitude BETWEEN -90 AND 90),
    ADD CONSTRAINT ck_safety_event_longitude CHECK (longitude IS NULL OR longitude BETWEEN -180 AND 180),
    ADD CONSTRAINT ck_safety_event_coordinates_together CHECK (
        (latitude IS NULL) = (longitude IS NULL) AND (latitude IS NULL) = (accuracy_meters IS NULL));

ALTER TABLE safety_event_daily_stat
    ADD CONSTRAINT fk_safety_event_daily_stat_cat_event_type_event_type_id
        FOREIGN KEY (event_type_id) REFERENCES cat_event_type (event_type_id),
    ADD CONSTRAINT uq_safety_event_daily_stat_stat_date_event_type_id UNIQUE (stat_date, event_type_id),
    ADD CONSTRAINT ck_safety_event_daily_stat_event_count CHECK (event_count >= 0);

ALTER TABLE guardian_push_token
    ADD CONSTRAINT fk_guardian_push_token_guardian_guardian_id
        FOREIGN KEY (guardian_id) REFERENCES guardian (guardian_id) ON DELETE CASCADE,
    ADD CONSTRAINT uq_guardian_push_token_token UNIQUE (token);

ALTER TABLE notification_preference
    ADD CONSTRAINT fk_notification_preference_guardian_guardian_id
        FOREIGN KEY (guardian_id) REFERENCES guardian (guardian_id) ON DELETE CASCADE,
    ADD CONSTRAINT fk_notification_preference_destination_destination_id
        FOREIGN KEY (destination_id) REFERENCES destination (destination_id) ON DELETE CASCADE,
    ADD CONSTRAINT fk_notification_preference_cat_event_type_event_type_id
        FOREIGN KEY (event_type_id) REFERENCES cat_event_type (event_type_id),
    -- NULLS NOT DISTINCT: una sola preferencia global (destination_id nulo) por tutor y tipo.
    ADD CONSTRAINT uq_notification_preference_guardian_destination_event_type
        UNIQUE NULLS NOT DISTINCT (guardian_id, destination_id, event_type_id);

ALTER TABLE notification
    ADD CONSTRAINT fk_notification_safety_event_safety_event_id
        FOREIGN KEY (safety_event_id) REFERENCES safety_event (safety_event_id) ON DELETE CASCADE,
    ADD CONSTRAINT fk_notification_guardian_guardian_id
        FOREIGN KEY (guardian_id) REFERENCES guardian (guardian_id) ON DELETE CASCADE,
    ADD CONSTRAINT uq_notification_safety_event_id_guardian_id UNIQUE (safety_event_id, guardian_id),
    ADD CONSTRAINT ck_notification_priority CHECK (priority IN ('normal', 'high')),
    ADD CONSTRAINT ck_notification_status CHECK (status IN ('pending', 'sent', 'failed', 'skipped')),
    ADD CONSTRAINT ck_notification_attempts CHECK (attempts >= 0),
    ADD CONSTRAINT ck_notification_sent_has_timestamp CHECK (status <> 'sent' OR sent_at IS NOT NULL);

-- -----------------------------------------------------------------------------------------------------
-- Privacidad y operación
-- -----------------------------------------------------------------------------------------------------

ALTER TABLE privacy_notice
    ADD CONSTRAINT uq_privacy_notice_version UNIQUE (version);

ALTER TABLE consent
    ADD CONSTRAINT fk_consent_guardian_guardian_id
        FOREIGN KEY (guardian_id) REFERENCES guardian (guardian_id) ON DELETE CASCADE,
    ADD CONSTRAINT fk_consent_privacy_notice_privacy_notice_id
        FOREIGN KEY (privacy_notice_id) REFERENCES privacy_notice (privacy_notice_id),
    ADD CONSTRAINT ck_consent_scope CHECK (scope IN ('terms', 'child_location')),
    ADD CONSTRAINT ck_consent_revoked_after_granted CHECK (revoked_at IS NULL OR revoked_at >= granted_at);

ALTER TABLE data_export
    ADD CONSTRAINT fk_data_export_family_group_family_group_id
        FOREIGN KEY (family_group_id) REFERENCES family_group (family_group_id) ON DELETE CASCADE,
    ADD CONSTRAINT fk_data_export_guardian_requested_by_guardian_id
        FOREIGN KEY (requested_by_guardian_id) REFERENCES guardian (guardian_id) ON DELETE SET NULL,
    ADD CONSTRAINT ck_data_export_status CHECK (status IN ('pending', 'ready', 'failed', 'expired'));
