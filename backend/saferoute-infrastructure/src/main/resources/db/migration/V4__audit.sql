-- =====================================================================================================
-- V4 — Auditoría
--
-- 1. updated_at mantenido por la base en toda tabla con campos de control. La aplicación también lo
--    fija (JPA @PreUpdate), pero la base lo garantiza para scripts, correcciones manuales y bajas
--    lógicas: dar de baja un registro sin actualizar su fecha está prohibido por el estándar de datos.
--    Es una regla técnica, no de negocio (SDD §16.5).
-- 2. audit_log: registro de solo inserción de las acciones relevantes para la privacidad de los
--    menores (accesos a ubicaciones, consentimientos, exportaciones, borrados, vinculaciones).
-- =====================================================================================================

-- -----------------------------------------------------------------------------------------------------
-- 1. Mantenimiento de updated_at
-- -----------------------------------------------------------------------------------------------------

CREATE FUNCTION set_updated_at() RETURNS trigger
    LANGUAGE plpgsql AS
$$
BEGIN
    NEW.updated_at := now();
    RETURN NEW;
END
$$;
COMMENT ON FUNCTION set_updated_at() IS 'Fija updated_at en cada UPDATE (campo de control, SDD §6.1).';

-- Se aplica a toda tabla del esquema con columna updated_at. En las tablas particionadas el disparador
-- se define en la tabla padre y PostgreSQL lo replica en cada partición, presente o futura.
DO $$
DECLARE
    target regclass;
BEGIN
    FOR target IN
        SELECT c.oid::regclass
          FROM pg_class c
          JOIN pg_namespace n ON n.oid = c.relnamespace
          JOIN pg_attribute a ON a.attrelid = c.oid AND a.attname = 'updated_at' AND NOT a.attisdropped
         WHERE n.nspname = current_schema()
           AND c.relkind IN ('r', 'p')
           AND NOT c.relispartition
    LOOP
        EXECUTE format(
            'CREATE TRIGGER tr_%s_set_updated_at BEFORE UPDATE ON %s FOR EACH ROW EXECUTE FUNCTION set_updated_at()',
            target::text, target);
    END LOOP;
END
$$;

-- -----------------------------------------------------------------------------------------------------
-- 2. Registro de auditoría
-- -----------------------------------------------------------------------------------------------------

CREATE TABLE audit_log (
    audit_log_id     uuid         NOT NULL DEFAULT uuidv7(),
    occurred_at      timestamptz  NOT NULL DEFAULT now(),
    actor_type       varchar(50)  NOT NULL,
    actor_id         uuid,
    action           varchar(50)  NOT NULL,
    subject_type     varchar(50)  NOT NULL,
    subject_id       uuid         NOT NULL,
    family_group_id  uuid,
    correlation_id   varchar(50),
    details          jsonb,
    created_at       timestamptz  NOT NULL DEFAULT now(),
    updated_at       timestamptz  NOT NULL DEFAULT now(),
    is_active        boolean      NOT NULL DEFAULT true,
    CONSTRAINT pk_audit_log PRIMARY KEY (audit_log_id),
    CONSTRAINT ck_audit_log_actor_type CHECK (actor_type IN ('guardian', 'device', 'system', 'operator')),
    CONSTRAINT ck_audit_log_action CHECK (action IN (
        'LOCATION_REQUESTED',
        'LOCATION_HISTORY_VIEWED',
        'CONSENT_GRANTED',
        'CONSENT_REVOKED',
        'DATA_EXPORT_REQUESTED',
        'DATA_EXPORT_DOWNLOADED',
        'DATA_ERASURE_REQUESTED',
        'DATA_ERASED',
        'GUARDIAN_INVITED',
        'GUARDIAN_REVOKED',
        'OWNERSHIP_TRANSFERRED',
        'DEVICE_PAIRED',
        'DEVICE_UNPAIRED',
        'PASSWORD_RESET',
        'REFRESH_TOKEN_REUSE_DETECTED')),
    CONSTRAINT ck_audit_log_subject_type CHECK (subject_type IN ('guardian', 'child', 'family_group', 'device')),
    CONSTRAINT ck_audit_log_details_object CHECK (details IS NULL OR jsonb_typeof(details) = 'object')
);
COMMENT ON TABLE audit_log IS
    'Acciones relevantes para la privacidad. Sin FK a propósito: sobrevive al borrado de los datos que referencia '
    '(solo guarda identificadores seudónimos). Nunca contiene nombres, correos ni coordenadas. Retención 12 meses.';
COMMENT ON COLUMN audit_log.details IS 'Contexto adicional sin datos personales (p. ej., rango de fechas consultado).';

CREATE INDEX ix_audit_log_subject_type_subject_id_occurred_at ON audit_log (subject_type, subject_id, occurred_at DESC);
CREATE INDEX ix_audit_log_family_group_id_occurred_at ON audit_log (family_group_id, occurred_at DESC);
CREATE INDEX ix_audit_log_actor_id_occurred_at ON audit_log (actor_id, occurred_at DESC);
CREATE INDEX ix_audit_log_occurred_at ON audit_log (occurred_at);

-- Solo inserción: no se modifica, y solo se borra lo que superó la retención de 12 meses.
CREATE FUNCTION prevent_audit_log_mutation() RETURNS trigger
    LANGUAGE plpgsql AS
$$
BEGIN
    IF TG_OP = 'UPDATE' THEN
        RAISE EXCEPTION 'audit_log es de solo inserción: no se permite UPDATE'
            USING ERRCODE = 'integrity_constraint_violation';
    END IF;
    IF OLD.occurred_at > now() - interval '12 months' THEN
        RAISE EXCEPTION 'audit_log: solo se pueden borrar registros con más de 12 meses'
            USING ERRCODE = 'integrity_constraint_violation';
    END IF;
    RETURN OLD;
END
$$;
COMMENT ON FUNCTION prevent_audit_log_mutation() IS 'Hace audit_log de solo inserción, salvo la purga por retención.';

-- audit_log se crea después de aplicar set_updated_at, así que solo lleva este disparador.
CREATE TRIGGER tr_audit_log_prevent_mutation
    BEFORE UPDATE OR DELETE ON audit_log
    FOR EACH ROW EXECUTE FUNCTION prevent_audit_log_mutation();
