-- =====================================================================================================
-- V2 — Índices
--
-- 1. Un índice por cada clave foránea: PostgreSQL no los crea solos, y sin ellos los borrados en
--    cascada (data-erasure, retención) y las uniones recorren tablas completas.
-- 2. Índices de las consultas principales del SDD y la ETS, con índices parciales cuando la consulta
--    solo mira un subconjunto (pendientes, activos).
-- Los índices únicos que expresan reglas del dato están en V3.
-- En tablas particionadas el índice se crea en la tabla padre y se propaga a cada partición.
-- =====================================================================================================

-- Identidad
CREATE INDEX ix_external_login_guardian_id ON external_login (guardian_id);
CREATE INDEX ix_account_token_guardian_id_purpose ON account_token (guardian_id, purpose) WHERE used_at IS NULL;
CREATE INDEX ix_refresh_token_principal_type_principal_id ON refresh_token (principal_type, principal_id) WHERE revoked_at IS NULL;
CREATE INDEX ix_refresh_token_family_id ON refresh_token (family_id);
CREATE INDEX ix_refresh_token_replaced_by_token_id ON refresh_token (replaced_by_token_id);

-- Grupo familiar
CREATE INDEX ix_family_group_owner_guardian_id ON family_group (owner_guardian_id);
CREATE INDEX ix_family_membership_guardian_id ON family_membership (guardian_id) WHERE is_active;
CREATE INDEX ix_invitation_family_group_id ON invitation (family_group_id);
CREATE INDEX ix_invitation_invited_by_guardian_id ON invitation (invited_by_guardian_id);
CREATE INDEX ix_invitation_accepted_by_guardian_id ON invitation (accepted_by_guardian_id);

-- Menores y dispositivos
CREATE INDEX ix_child_family_group_id ON child (family_group_id);
-- Todas las filas (no solo la activa): lo usan los borrados en cascada desde child.
CREATE INDEX ix_device_child_id ON device (child_id);
CREATE INDEX ix_pairing_code_child_id ON pairing_code (child_id);
CREATE INDEX ix_pairing_code_created_by_guardian_id ON pairing_code (created_by_guardian_id);

-- Destinos y sesiones
CREATE INDEX ix_destination_family_group_id ON destination (family_group_id) WHERE is_active;
CREATE INDEX ix_destination_child_child_id ON destination_child (child_id) WHERE is_active;
CREATE INDEX ix_destination_schedule_destination_id ON destination_schedule (destination_id) WHERE is_active;
CREATE INDEX ix_watch_session_child_id_status ON watch_session (child_id, status)
    WHERE status IN ('scheduled', 'awaiting', 'overdue', 'present', 'away');
CREATE INDEX ix_watch_session_destination_id ON watch_session (destination_id);
CREATE INDEX ix_watch_session_window_ends_at ON watch_session (window_ends_at);

-- Eventos y ubicaciones
CREATE INDEX ix_device_event_device_id_occurred_at ON device_event (device_id, occurred_at DESC);
CREATE INDEX ix_device_event_destination_id ON device_event (destination_id);
CREATE INDEX ix_device_event_processing_status ON device_event (received_at) WHERE processing_status = 'pending';
CREATE INDEX ix_location_request_child_id ON location_request (child_id);
CREATE INDEX ix_location_request_requested_by_guardian_id ON location_request (requested_by_guardian_id);
CREATE INDEX ix_location_request_watch_session_id ON location_request (watch_session_id);
CREATE INDEX ix_location_request_created_at ON location_request (created_at);
CREATE INDEX ix_location_sample_child_id_captured_at ON location_sample (child_id, captured_at DESC);
CREATE INDEX ix_location_sample_device_id_captured_at ON location_sample (device_id, captured_at DESC);
CREATE INDEX ix_location_sample_location_request_id ON location_sample (location_request_id);
-- Historial del tutor (RF-052): por menor y fecha descendente, con las columnas del filtro incluidas.
CREATE INDEX ix_safety_event_child_id_occurred_at ON safety_event (child_id, occurred_at DESC)
    INCLUDE (event_type_id, destination_id);
CREATE INDEX ix_safety_event_occurred_at ON safety_event (occurred_at);
CREATE INDEX ix_safety_event_event_type_id ON safety_event (event_type_id);
CREATE INDEX ix_safety_event_watch_session_id ON safety_event (watch_session_id);
CREATE INDEX ix_safety_event_destination_id ON safety_event (destination_id);
CREATE INDEX ix_safety_event_actor_guardian_id ON safety_event (actor_guardian_id);
CREATE INDEX ix_safety_event_daily_stat_event_type_id ON safety_event_daily_stat (event_type_id);

-- Notificaciones
CREATE INDEX ix_guardian_push_token_guardian_id ON guardian_push_token (guardian_id) WHERE invalidated_at IS NULL;
CREATE INDEX ix_notification_preference_destination_id ON notification_preference (destination_id);
CREATE INDEX ix_notification_preference_event_type_id ON notification_preference (event_type_id);
CREATE INDEX ix_notification_guardian_id_created_at ON notification (guardian_id, created_at DESC);
CREATE INDEX ix_notification_status ON notification (created_at) WHERE status = 'pending';

-- Privacidad y operación
CREATE INDEX ix_consent_guardian_id ON consent (guardian_id);
CREATE INDEX ix_consent_privacy_notice_id ON consent (privacy_notice_id);
CREATE INDEX ix_data_export_family_group_id ON data_export (family_group_id);
CREATE INDEX ix_data_export_requested_by_guardian_id ON data_export (requested_by_guardian_id);
CREATE INDEX ix_failed_task_failed_at ON failed_task (failed_at DESC);
