-- Hora del último inicio de sesión con credenciales. Se conserva al rotar el token de refresco para que
-- el token de acceso lleve el claim auth_time original y la eliminación de la cuenta pueda exigir una
-- reautenticación reciente (RF-006, AUT-007).
ALTER TABLE refresh_token ADD COLUMN authenticated_at timestamptz;
UPDATE refresh_token SET authenticated_at = created_at WHERE authenticated_at IS NULL;
ALTER TABLE refresh_token ALTER COLUMN authenticated_at SET NOT NULL;
COMMENT ON COLUMN refresh_token.authenticated_at IS 'Último inicio de sesión con credenciales; se conserva al rotar (RF-006).';
