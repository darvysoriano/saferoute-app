-- Catálogo de tipos de evento (SDD §6.3). Migración repetible: Flyway la vuelve a aplicar cuando cambia
-- su contenido. Identifica cada fila por su clave de negocio (code), nunca por el identificador,
-- que difiere entre ambientes.
INSERT INTO cat_event_type (code, description, is_priority_by_default) VALUES
    ('ARRIVAL',            'Llegada al destino',                          false),
    ('LATE_ARRIVAL',       'Llegada posterior a la alerta de no llegada', false),
    ('DEPARTURE',          'Salida del destino tras la llegada',          true),
    ('RETURN',             'Regreso al destino tras una salida',          false),
    ('NO_ARRIVAL',         'Sin llegada a la hora esperada',              true),
    ('PERMISSION_REVOKED', 'Permiso de ubicación revocado o reducido',    true),
    ('DEVICE_OFFLINE',     'Dispositivo sin respuesta',                   false),
    ('DEVICE_RECONNECTED', 'Dispositivo reconectado',                     false),
    ('BATTERY_LOW',        'Batería baja',                                false),
    ('LOCATION_QUERY',     'Consulta de ubicación por un tutor',          false)
ON CONFLICT (code) DO UPDATE
    SET description            = EXCLUDED.description,
        is_priority_by_default = EXCLUDED.is_priority_by_default,
        is_active              = true;
