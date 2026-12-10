-- -----------------------------------------------------------------------------------------------------
-- V8: mantenimiento de particiones (SDD §4.7, tarea partition-maintenance).
-- V1 solo creó el mes en curso y los dos siguientes de device_event y location_sample: sin esta
-- función, a los tres meses de aplicar la migración los INSERT fallarían por falta de partición.
-- La tarea del Worker la llama a diario; es idempotente.
-- -----------------------------------------------------------------------------------------------------

CREATE OR REPLACE FUNCTION ensure_monthly_partitions(months_ahead integer DEFAULT 3)
RETURNS integer
LANGUAGE plpgsql
AS $$
DECLARE
    month_start date;
    month_end   date;
    parent      text;
    partition   text;
    created     integer := 0;
BEGIN
    FOREACH parent IN ARRAY ARRAY['device_event', 'location_sample'] LOOP
        FOR i IN 0..months_ahead LOOP
            month_start := (date_trunc('month', now() AT TIME ZONE 'UTC') + make_interval(months => i))::date;
            month_end   := (month_start + interval '1 month')::date;
            partition   := parent || '_' || to_char(month_start, 'YYYY_MM');
            IF to_regclass(partition) IS NULL THEN
                EXECUTE format(
                    'CREATE TABLE %I PARTITION OF %I FOR VALUES FROM (%L) TO (%L)',
                    partition, parent,
                    month_start::timestamp AT TIME ZONE 'UTC', month_end::timestamp AT TIME ZONE 'UTC');
                created := created + 1;
            END IF;
        END LOOP;
    END LOOP;
    RETURN created;
END
$$;

COMMENT ON FUNCTION ensure_monthly_partitions(integer) IS
    'Crea las particiones mensuales faltantes de device_event y location_sample (mes en curso y siguientes).';

SELECT ensure_monthly_partitions(3);
