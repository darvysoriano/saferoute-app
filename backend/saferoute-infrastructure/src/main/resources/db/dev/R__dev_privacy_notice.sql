-- Solo ambiente dev (SPRING_FLYWAY_LOCATIONS incluye classpath:db/dev): aviso de privacidad de prueba
-- para poder registrar cuentas en local. En qa, uat y prod la versión la publica el área legal.
INSERT INTO privacy_notice (version, published_at, url)
VALUES ('dev-2026-11', '2026-11-01T00:00:00Z', 'http://localhost:8080/privacy/dev')
ON CONFLICT (version) DO NOTHING;
