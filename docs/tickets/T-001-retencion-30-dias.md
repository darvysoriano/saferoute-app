# T-001 · Migración V9 y tarea `retention-purge`: purga de 30 días con agregado anónimo

| Campo | Valor |
|---|---|
| Requisitos | RNF-PRI-03 (retención máxima de 30 días); PRD F-10 (historial de 30 días); RF-052 (historial) |
| Diseño | SDD §4.12 (Retención y borrado), §6.4; ETS §4.5 (purga); ETS §4.6.1 D-10; TRAZABILIDAD §9.1 O-04 |
| Capas | Base de datos (Flyway), infraestructura, Worker |
| Prioridad | P0: necesario antes de producción |
| Estimación | `[PENDIENTE DE CONFIRMAR]` |
| Estado | Por hacer |

## 1. Contexto

RNF-PRI-03 exige retener las ubicaciones puntuales **un máximo de 30 días** y conservar después solo eventos agregados. El SDD §4.12 y la ETS §4.5 diseñan una tarea nocturna, `retention-purge`, que no existe en el código:

| Evidencia | Estado actual |
|---|---|
| `VigilanceTasks` (`saferoute-worker/.../task/VigilanceTasks.java`) | Tiene `partition-maintenance`, que **crea** particiones a diario (V8, `ensure_monthly_partitions`). Ninguna tarea las **elimina**. |
| `safety_event_daily_stat` (V1, con `uq_safety_event_daily_stat_stat_date_event_type_id` en V3) | La tabla existe y ningún código escribe en ella (ETS D-10, O-04). |
| `location_sample`, `device_event` | Particionadas por mes (`captured_at` y `occurred_at`). Crecen sin límite. |
| `safety_event`, `notification`, `location_request`, `watch_session` | Nada las borra. El historial que ve el tutor supera los 30 días que fija F-10. |
| `audit_log` (V4) | El disparador `tr_audit_log_prevent_mutation` solo permite borrar filas con más de 12 meses. Nadie las borra. |

**Impacto:** hoy el sistema incumple RNF-PRI-03 y RNF-PRI-01 (LFPDPPP), y las tablas particionadas crecen sin tope.

## 2. Alcance

1. **Migración `V9__retention_purge.sql`** con funciones idempotentes, siguiendo el patrón de V8:
   - `expired_monthly_partitions(retention interval DEFAULT '30 days') RETURNS SETOF regclass`: devuelve las particiones de `device_event` y `location_sample` cuyo **límite superior** es anterior a `now() - retention`.
     - Se calcula con `pg_inherits` y `pg_get_expr(relpartbound, oid)`. No se infiere del nombre.
   - `purge_safety_events(cutoff timestamptz, batch_size integer DEFAULT 5000) RETURNS integer`: en **una sola sentencia** (CTE con `DELETE … RETURNING`) borra hasta `batch_size` eventos anteriores a `cutoff` y suma esas mismas filas en `safety_event_daily_stat` con `ON CONFLICT (stat_date, event_type_id) DO UPDATE`.
     - Las `notification` caen en cascada (`ON DELETE CASCADE`, V3).
     - Devuelve el número de filas borradas.
   - Un `COMMENT ON FUNCTION` en español para cada función.
2. **Tarea recurrente `retention-purge`** en el Worker, diaria a las 03:00 UTC (SDD §4.12). Ejecuta en este orden, porque las FK lo exigen:

   | Paso | Operación | Nota |
   |---|---|---|
   | 1 | Por cada partición de `expired_monthly_partitions()`: `ALTER TABLE <padre> DETACH PARTITION <p> CONCURRENTLY`, luego `DROP TABLE <p>` | `DETACH … CONCURRENTLY` **no se puede ejecutar dentro de una transacción ni de una función**: va en una conexión con *autocommit*, fuera de `UnitOfWork`. Si un `DETACH` quedó a medias, se completa con `DETACH PARTITION <p> FINALIZE`. |
   | 2 | `DELETE` por lotes de 5 000 en la partición adjunta más antigua de `location_sample` y de `device_event`, para las filas con más de 30 días | Patrón `ctid IN (SELECT … LIMIT 5000)` de la ETS §4.5. |
   | 3 | `purge_safety_events(now() - 30 days)` en bucle hasta que devuelva 0 | Agregado y borrado en la misma transacción por lote. |
   | 4 | `DELETE` por lotes de `location_request` con `created_at` de más de 30 días | `location_sample.location_request_id` pasa a `NULL` (`ON DELETE SET NULL`). |
   | 5 | `DELETE` por lotes de `watch_session` con `window_ends_at` de más de 30 días y `status IN ('closed', 'cancelled')` | Va después de los pasos 3 y 4, que también la referencian. |
   | 6 | `DELETE` por lotes de `audit_log` con `occurred_at` de más de 12 meses | Único borrado que permite el disparador de V4. |

3. **Puerto y adaptador:** `RetentionPurger` en `application/port`, con su implementación JDBC en `infrastructure/persistence`.
   - El plazo (30 días) y el tamaño del lote (5 000) son constantes con nombre y no se leen de la configuración.
   - Usa el `Clock` inyectado.
4. **Log al terminar** cada ejecución: número de particiones eliminadas y de filas por tabla, en español. Sin identificadores de menores ni coordenadas (RNF-SEG-08).

## 3. Fuera de alcance

- `data-erasure` (RF-063, borrado por cancelación de cuenta o de menor). Es otra tarea; ver SDD §4.12.
- Escribir en `failed_task` y `data_export` (resto de O-04).
- Retención de respaldos con pgBackRest (operación, SDD §4.12 punto 4).
- Mostrar en la app las estadísticas agregadas.

## 4. Criterios de aceptación

| # | Dado | Cuando | Entonces |
|---|---|---|---|
| CA-1 | particiones de `location_sample` y `device_event` cuyo límite superior tiene más de 30 días | corre `retention-purge` | se separan y eliminan, y las del mes en curso y las futuras siguen intactas |
| CA-2 | lecturas de `location_sample` de hace 31 días y de hace 29 días en la misma partición | corre `retention-purge` | solo quedan las de hace 29 días |
| CA-3 | 3 `ARRIVAL` y 1 `NO_ARRIVAL` del mismo día UTC, con más de 30 días | corre `retention-purge` | `safety_event_daily_stat` tiene `(día, ARRIVAL, 3)` y `(día, NO_ARRIVAL, 1)`, los eventos y sus `notification` ya no existen, y el agregado no guarda menor, grupo, destino ni coordenadas |
| CA-4 | un agregado previo `(día, ARRIVAL, 2)` | se purgan 3 llegadas más de ese día | el contador queda en 5 (suma, no reemplazo) |
| CA-5 | una `watch_session` `awaiting` o `present` con más de 30 días (dato inconsistente) | corre `retention-purge` | **no** se borra y aparece en el log como omitida |
| CA-6 | una ejecución interrumpida a medias (falla en el paso 3) | corre de nuevo | termina sin duplicar contadores ni fallar: es idempotente |
| CA-7 | `audit_log` con filas de hace 13 y de hace 11 meses | corre `retention-purge` | solo se borran las de hace 13 meses |
| CA-8 | un historial del tutor (`GET /api/v1/children/{childId}/events`) | han pasado 30 días desde un evento | el evento ya no aparece (F-10) |

## 5. Pruebas que se escriben primero

| Prueba | Tipo | Verifica |
|---|---|---|
| `FlywayMigrationsTest.expired_monthly_partitions_particionVencida_laDevuelve` | Testcontainers | Las funciones de V9 existen y calculan el límite por `relpartbound`. |
| `FlywayMigrationsTest.purge_safety_events_eventosAntiguos_agregaYBorraEnLote` | Testcontainers | CA-3 y CA-4 directamente sobre SQL. |
| `RetentionPurgerIntegrationTest.purge_particionVencida_laSeparaYElimina` | Testcontainers | CA-1, incluida la ejecución con *autocommit*. |
| `RetentionPurgerIntegrationTest.purge_lecturasMixtas_conservaLasRecientes` | Testcontainers | CA-2. |
| `RetentionPurgerIntegrationTest.purge_sesionAbiertaAntigua_noLaBorra` | Testcontainers | CA-5. |
| `RetentionPurgerIntegrationTest.purge_segundaEjecucion_esIdempotente` | Testcontainers | CA-6. |
| `RetentionPurgerIntegrationTest.purge_auditLog_soloBorraMayorADoceMeses` | Testcontainers | CA-7 junto con el disparador de V4. |
| `VigilanceTasksTest.retentionPurgeTask_registro_correDiariaALas3Utc` | Unitaria | El horario y el registro de la tarea recurrente. |

Las fechas se controlan con `Clock` fijo. Para las particiones antiguas, la prueba las crea explícitamente, porque `ensure_monthly_partitions` solo crea el mes en curso y los siguientes.

## 6. Implementación por capas

1. `backend/saferoute-infrastructure/src/main/resources/db/migration/V9__retention_purge.sql`. **No edites V1–V8.**
2. `saferoute-application/.../port/RetentionPurger.java` y un `RetentionPurgeResult` (record con contadores).
3. `saferoute-infrastructure/.../persistence/JdbcRetentionPurger.java`, con `DataSource` propio en *autocommit* para el paso 1.
4. `saferoute-worker/.../task/VigilanceTasks.java`: `RecurringTask<Void> retentionPurgeTask(RetentionPurger)` con `Schedules.daily(UTC, LocalTime.of(3, 0))`, junto a `partitionMaintenanceTask`.
5. Ajustar `FlywayMigrationsTest` (lista de funciones o versiones esperadas).

## 7. Documentación por actualizar

- **ETS:**
  - §4.5: SQL definitivo y orden de los pasos.
  - §4.6.1: D-10 queda parcialmente atendida (`safety_event_daily_stat`).
  - §4.2: V9 en la lista de migraciones.
  - Una fila en el historial.
- **SDD:**
  - §4.12 y §6.1: V9 y el horario efectivo.
  - Tabla de tareas (§4.7): la columna «Implementación».
  - Una fila en el historial.
- **TRAZABILIDAD:**
  - RNF-PRI-03 con sus pruebas.
  - O-04: indicar que `safety_event_daily_stat` queda atendida.
  - Una fila en el historial.
- **TREE.md:** los nuevos archivos.
- **Registro del prompt:** `docs/ai/prompts-history.md` y `docs/ai/generation-logs.md`.

## 8. Definición de terminado

- [ ] Las pruebas de la §5 se escribieron primero y fallaron antes de implementar.
- [ ] `mvn -B -ntp spotless:apply` y `mvn -B -ntp clean verify` pasan en `backend/`. Testcontainers corre y la cobertura de JaCoCo cumple los umbrales.
- [ ] Ninguna migración aplicada se modificó.
- [ ] Los logs no tienen datos personales.
- [ ] La documentación de la §7 está actualizada y el estado se refleja en [`README.md`](README.md).
- [ ] Commit con el RNF en el scope. Formato `[PENDIENTE DE CONFIRMAR]` (ryndem-process); solo cuando se pida.

## 9. Preguntas abiertas

- **Zona del día agregado.** El `stat_date` se agrega por día **UTC**, como en la ETS §4.5. Si las métricas de producto (PRD §10) lo requieren por la zona de México, hay que decidirlo antes de implementar. `[PENDIENTE DE CONFIRMAR]`
- **Volumen del lote.** ¿Cuántos lotes por ejecución como máximo, para acotar la duración de la tarea? Propuesta: sin tope, con un *log* cada 50 lotes. `[PENDIENTE DE CONFIRMAR]`
