# T-002 · Ubicación fresca por FCM antes de la alerta de no llegada

| Campo | Valor |
|---|---|
| Requisitos | RF-035 (P0); RF-034; CU-06 (flujo 2, 2a, 2b); CA-05 |
| Diseño | SDD §8.5 (Plazo de llegada), §4.7 (tareas `arrival-deadline`, `verification-timeout`), §9.4; ETS §1.4 (clasificación de lecturas), QA-EVT-04, QA-EVT-05 |
| Capas | Dominio, aplicación, infraestructura, Worker y API (`POST /api/v1/device/locations`, sin cambio de contrato) |
| Prioridad | P0: alerta de seguridad |
| Estimación | `[PENDIENTE DE CONFIRMAR]` |
| Estado | Por hacer |

## 1. Contexto

RF-035 exige: «Antes de emitir una alerta de no llegada, el sistema debe **solicitar una ubicación fresca** y registrar la llegada en lugar de alertar si el menor está dentro de la geocerca».

El SDD §8.5 lo diseña así:

1. Al vencer `arrival-deadline`, se crea una `location_request` con motivo `arrival_deadline`.
2. Se envía `LOCATION_REQUEST` por FCM.
3. Se espera hasta 2 minutos.
4. La respuesta, o el vencimiento del plazo, decide.

**El código no hace la solicitud.** `SafetyEventService.handleArrivalDeadline` (`saferoute-application/.../service/SafetyEventService.java`, línea 190) decide en el momento con `deviceEvents.latestLocation(childId)`:

- Si la última lectura es reutilizable (≤ 5 min y precisión ≤ 150 m) y está dentro, registra la llegada.
- **En cualquier otro caso marca `overdue` y emite `NO_ARRIVAL` sin preguntar al dispositivo.**

Consecuencia: si el menor llegó y su geocerca no disparó (evento perdido, el caso que RF-035 corrige), recibe una **falsa alarma**. Esto contradice el principio «pocas alertas, pero confiables» (PRD §1.4).

**Lo que ya existe y se reutiliza:**

| Pieza | Dónde | Uso actual |
|---|---|---|
| `LocationRequestReason.ARRIVAL_DEADLINE` | `domain/model/location` | Declarado y no usado. |
| `VigilanceSettings.arrivalConfirmationTimeout()` (2 min) | `domain/model/session` | Declarado para este caso. |
| Envío de `LOCATION_REQUEST` (`kind` + `locationRequestId`, sin datos personales) | `VerificationService.send` | Verificación periódica (RF-044) y confirmación de salida. |
| `LocationRequestStore`, `verification-timeout` | `application/port`, Worker | Ciclos de verificación. |
| `POST /api/v1/device/locations` con `locationRequestId` | `DeviceController` → `VerificationService.recordDeviceLocation` | Marca la solicitud como atendida y evalúa las sesiones abiertas del menor. |
| App: `SafeRouteMessagingService` → `LocationRequestWorker` | `android/.../childmode/data` | Ya responde cualquier `LOCATION_REQUEST`. **No requiere cambios.** |
| `TRAZABILIDAD.md`, RF-035 | Matriz §8 | «Implementado (parcial): la solicitud de ubicación fresca por FCM sigue pendiente». |

## 2. Alcance

**Nuevo flujo de `arrival-deadline`** para una sesión en `awaiting`, bajo `ChildLock`:

| Situación al vencer el plazo | Decisión |
|---|---|
| La última lectura es reutilizable, está dentro y es **posterior** al vencimiento menos `readingReuseWindow` | Registrar la llegada (como hoy). No se pide nada. |
| El menor tiene un dispositivo activo con `pushToken` | Crear la `location_request` (`arrival_deadline`, `watch_session_id`) y programar el plazo de 2 min **en la misma transacción** (ADR-005). Enviar `LOCATION_REQUEST` **después del commit**. La sesión sigue en `awaiting`. |
| Sin dispositivo activo o sin `pushToken` | Marcar `overdue` y emitir `NO_ARRIVAL` con la última ubicación y su antigüedad, o con «ubicación no disponible» (CU-06 2b). |

**Respuesta en `POST /device/locations`** con un `locationRequestId` de motivo `arrival_deadline`, sesión aún en `awaiting`. La lectura se clasifica según la ETS §1.4:

| Clasificación | Decisión |
|---|---|
| `INSIDE` | Registrar la llegada con `DetectedBy.ARRIVAL_DEADLINE`, la hora de la lectura y el aviso de llegada. **No se emite `NO_ARRIVAL`** (CU-06 2a). |
| `OUTSIDE` | Marcar `overdue` y emitir `NO_ARRIVAL` **de inmediato** con esa lectura, sin esperar el vencimiento. |
| `AMBIGUOUS` o `INSUFFICIENT_ACCURACY` | No cambia el estado (ETS §1.4). Decide el vencimiento del plazo. |

**Vencimiento a los 2 min, sesión aún en `awaiting`:**

- Marcar `overdue` y emitir `NO_ARRIVAL` con la mejor lectura disponible y su antigüedad.
- Si no hay lectura, indicar «no fue posible obtener la ubicación actual» (CU-06 2b).
- Si la sesión ya no está en `awaiting`, la tarea es obsoleta: se descarta y la `location_request` pasa a `timed_out`.

**Límite de tiempo:** la alerta sale como máximo a la hora esperada + tolerancia + 2 min (SDD §8.5, CA-05).

**Deduplicación:** se mantiene `DedupKey.oncePerSession(NO_ARRIVAL, sesión)` (RF-031). Si llega tarde una respuesta `INSIDE` después de la alerta, se aplica el flujo existente de `LATE_ARRIVAL`.

## 3. Fuera de alcance

- Cambios en la app Android: el receptor de `LOCATION_REQUEST` ya existe. Solo se verifica con la prueba E2E.
- Cola de eventos sin conexión en la app (RF-036).
- WebSocket `alert:no_arrival` (RF-045, pendiente).
- Hacer configurables los plazos en el perfil `dev` (discrepancia conocida de `VigilanceSettings`).

## 4. Criterios de aceptación

Escenario base (CA-05): destino con hora esperada 07:30 y tolerancia de 15 min, sesión en `awaiting` y dispositivo vinculado con `pushToken`.

| # | Dado | Cuando | Entonces |
|---|---|---|---|
| CA-1 | ninguna lectura reutilizable a las 07:45 | vence `arrival-deadline` | se crea una `location_request` `arrival_deadline` en `pending`, se programa el plazo para las 07:47, se envía un `LOCATION_REQUEST` cuyo payload solo lleva `kind` y `locationRequestId`, y **no** se emite `NO_ARRIVAL` |
| CA-2 | la solicitud de CA-1 | a las 07:46 llega una lectura **dentro** de la geocerca | la sesión pasa a `present`, se emite `ARRIVAL` con `detected_by = arrival_deadline`, la solicitud pasa a `fulfilled` y a las 07:47 la tarea de plazo se descarta sin alertar |
| CA-3 | la solicitud de CA-1 | a las 07:46 llega una lectura **fuera** (más allá del radio + 50 m + precisión) | se emite `NO_ARRIVAL` a las 07:46 con esa lectura y su antigüedad, y la sesión pasa a `overdue` |
| CA-4 | la solicitud de CA-1 | el dispositivo no responde | a las 07:47 se emite `NO_ARRIVAL` con la última ubicación conocida y su antigüedad, o con la marca «sin ubicación actual», y la solicitud pasa a `timed_out` |
| CA-5 | la solicitud de CA-1 | llega una lectura `AMBIGUOUS` | el estado no cambia y la decisión ocurre a las 07:47 (CA-4) |
| CA-6 | un menor sin dispositivo activo | vence `arrival-deadline` | se emite `NO_ARRIVAL` de inmediato, sin `location_request` |
| CA-7 | una lectura reutilizable dentro de la geocerca (07:42) | vence `arrival-deadline` | se registra la llegada sin pedir ubicación (comportamiento actual) |
| CA-8 | un `NO_ARRIVAL` ya emitido (CA-3) | a las 07:47 vence el plazo | no se emite un segundo `NO_ARRIVAL` |
| CA-9 | un fallo de FCM al enviar | — | la `location_request` existe y el plazo decide a las 07:47: la alerta no se pierde |

## 5. Pruebas que se escriben primero

Usa `VigilanceScenario` (`saferoute-application/src/test`) con reloj controlable (`at(Instant)`) y zona `America/Mexico_City`.

| Prueba | Verifica | ¿Falla hoy? |
|---|---|---|
| `SafetyEventServiceTest.NoArrival.handleArrivalDeadline_sinLecturaReciente_pideUbicacionSinAlertar` | CA-1 | Sí |
| `SafetyEventServiceTest.NoArrival.recordDeviceLocation_respuestaDentro_registraLlegadaSinAlerta` | CA-2 | Sí |
| `SafetyEventServiceTest.NoArrival.recordDeviceLocation_respuestaFuera_alertaDeInmediato` | CA-3 | Sí |
| `SafetyEventServiceTest.NoArrival.handleArrivalDeadlineTimeout_sinRespuesta_alertaConUltimaUbicacion` | CA-4 | Sí |
| `SafetyEventServiceTest.NoArrival.recordDeviceLocation_lecturaAmbigua_noCambiaEstado` | CA-5 | Sí |
| `SafetyEventServiceTest.NoArrival.handleArrivalDeadline_sinDispositivo_alertaDeInmediato` | CA-6 | No (protege el comportamiento) |
| `SafetyEventServiceTest.NoArrival.handleArrivalDeadline_lecturaReutilizableDentro_registraLlegada` | CA-7 | No (ya existe un caso similar; se conserva) |
| `SafetyEventServiceTest.NoArrival.handleArrivalDeadlineTimeout_alertaYaEmitida_noDuplica` | CA-8 | Sí |
| `SafetyEventServiceIntegrationTest` (Testcontainers) | `location_request` y la tarea programada en la misma transacción | Sí |
| `VigilanceTasksTest` | El manejador del plazo de 2 min registrado en el Worker | Sí |
| `SafeRouteE2ETest.noLlegada_dispositivoRespondeDentro_registraLlegada` | Flujo HTTP: el API dispara `handleArrivalDeadline` y luego `POST /api/v1/device/locations` con `locationRequestId` | Sí |

Al corregir un defecto, cada prueba marcada «Sí» debe **fallar antes** del cambio.

## 6. Implementación por capas

1. **Dominio** (`domain/model/session`):
   - Revisar que `WatchSession` permita registrar la llegada desde `awaiting` con `DetectedBy.ARRIVAL_DEADLINE` usando una lectura recibida después del plazo.
   - Sin cambios de estados: `WatchSessionStateMachine` ya tiene `awaiting → present` y `awaiting → overdue`.
2. **Aplicación:**
   - `SafetyEventService.handleArrivalDeadline`: aplica la tabla de la §2. Reutiliza el envío de `VerificationService` (extrae un colaborador común para pedir la ubicación y enviar el push, en lugar de duplicarlo).
   - Puerto `VerificationTaskScheduler` o `SessionTaskScheduler`: `scheduleArrivalDeadlineTimeout(WatchSessionId, UUID locationRequestId, Instant at)`. Como alternativa, extender `verification-timeout` por motivo, según la tabla del SDD §4.7. Elegir una y documentarla.
   - `VerificationService.recordDeviceLocation`: si la solicitud atendida tiene motivo `ARRIVAL_DEADLINE`, decide según la §2 (llegada o `NO_ARRIVAL` inmediato). Todo bajo el `ChildLock` que ya toma.
3. **Infraestructura:** `DbSchedulerSessionTaskScheduler` programa la nueva tarea en la misma transacción.
4. **Worker:** `VigilanceTasks.arrivalDeadlineTimeoutTask(...)` (o la extensión elegida), con `logFailure` como las demás.
5. **API:** sin cambio de contrato en `POST /api/v1/device/locations`. Si cambia, regenerar `openapi.yaml` con `-Dopenapi.update=true` y agregar el ejemplo en `openapi/examples.json`.

## 7. Documentación por actualizar

- **SDD:**
  - §8.5 y §4.7: la tarea efectiva y la decisión inmediata ante `OUTSIDE`. El diagrama actual solo decide en `verification-timeout`.
  - Una fila en el historial.
- **ETS:**
  - §5: QA-EVT-04 y QA-EVT-05 con sus pruebas automatizadas.
  - Una fila en el historial.
- **TRAZABILIDAD:**
  - RF-035 pasa a «Implementado» con las pruebas de la §5.
  - RF-034 con la nueva prueba E2E.
  - Una fila en el historial.
- **Registro del prompt:** `docs/ai/prompts-history.md` y `docs/ai/generation-logs.md`.

## 8. Definición de terminado

- [ ] Las pruebas de la §5 marcadas «Sí» fallaron antes del cambio y ahora pasan.
- [ ] `mvn -B -ntp spotless:apply` y `mvn -B -ntp clean verify` pasan en `backend/`.
- [ ] Cobertura ≥ 80 % en `domain/rule` y `domain/model/session`.
- [ ] El payload FCM no lleva datos personales (RNF-PRI-07), los logs no tienen coordenadas ni identificadores del menor (RNF-SEG-08) y el push sale después del commit.
- [ ] Verificación manual en el emulador (opcional): destino con hora esperada cercana, `adb emu geo fix` dentro del radio sin esperar el DWELL, y comprobar que llega «llegada» y no «no llegada».
- [ ] La documentación de la §7 está actualizada y el estado se refleja en [`README.md`](README.md).
- [ ] Commit con `RF-035` en el scope. Formato `[PENDIENTE DE CONFIRMAR]`; solo cuando se pida.

## 9. Preguntas abiertas

- **Lectura `AMBIGUOUS` al vencer el plazo.** Este ticket propone emitir `NO_ARRIVAL` (RF-034 obliga a avisar). La alternativa es un reintento más, lo que retrasaría la alerta. Confirmar con producto: «ante la duda, no alertes» frente a la obligación de RF-034. `[PENDIENTE DE CONFIRMAR]`
- **Texto de la alerta sin ubicación (CU-06 2b).** ¿El payload lleva una marca (`locationUnavailable`) para que la app arme el texto, o basta con la ausencia de ubicación? Ver `NotificationRenderer` en la app. `[PENDIENTE DE CONFIRMAR]`
