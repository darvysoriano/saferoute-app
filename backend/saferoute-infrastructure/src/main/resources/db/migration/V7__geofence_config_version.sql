-- =====================================================================================================
-- V7 — Versión de la configuración de geocercas por menor (RF-027)
--
-- destination.config_version cuenta los cambios de un destino, pero el dispositivo del menor confirma
-- en el latido un solo número (device.applied_config_version) que cubre todas sus geocercas. Para que
-- la comparación tenga sentido, la versión que el dispositivo aplica es la del menor:
--   - child.geofence_config_version sube con cada cambio que afecta las geocercas del menor (alta,
--     edición, pausa, reanudación, baja o desasignación de un destino). GET /device/geofences la
--     devuelve y el dispositivo la confirma en el latido.
--   - destination_child.config_version guarda la versión del menor en la que entró en vigor el último
--     cambio de ese destino. El destino está sincronizado para ese menor cuando el dispositivo activo
--     confirmó una versión igual o mayor.
-- =====================================================================================================

ALTER TABLE child
    ADD COLUMN geofence_config_version integer NOT NULL DEFAULT 0,
    ADD CONSTRAINT ck_child_geofence_config_version CHECK (geofence_config_version >= 0);
COMMENT ON COLUMN child.geofence_config_version IS
    'Versión de la configuración de geocercas del menor; el dispositivo la confirma en el latido (RF-027).';

ALTER TABLE destination_child
    ADD COLUMN config_version integer NOT NULL DEFAULT 0,
    ADD CONSTRAINT ck_destination_child_config_version CHECK (config_version >= 0);
COMMENT ON COLUMN destination_child.config_version IS
    'Versión del menor en la que entró en vigor el último cambio del destino; sincronizado si el dispositivo confirmó una igual o mayor.';
