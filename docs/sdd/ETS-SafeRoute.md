# ETS — SafeRoute

**Especificación Técnica del Sistema**

| Campo | Valor |
|---|---|
| Producto | SafeRoute (aplicación móvil) |
| Documento | Especificación Técnica del Sistema: requisitos, arquitectura, contratos, modelo de datos y plan de QA |
| Versión | 1.15 |
| Estado | Borrador para revisión |
| Fecha | 2026-12-21 |
| Responsable | Darvy |
| Documentos base | [PRD-SafeRoute.md](../prd/PRD-SafeRoute.md) v0.5 · [SDD-SafeRoute.md](SDD-SafeRoute.md) v0.19 |
| Documento relacionado | [TRAZABILIDAD.md](../analysis/TRAZABILIDAD.md) v1.13 |

### Historial de cambios

| Versión | Fecha | Cambio |
|---|---|---|
| 1.0 | 2026-10-22 | Versión inicial. |
| 1.1 | 2026-11-09 | Corrección de los hallazgos de la matriz de trazabilidad: casos de prueba `QA-AUT`, `QA-FAM`, `QA-DST`, `QA-EVT`, `QA-NTF`, `QA-DEV`, `QA-HIS` y `QA-PRV` (§5.6 a §5.13; el plan de QA pasa a §5.14) (H-02); tabla `account_token` (H-03); retención de eventos a 30 días con agregado anónimo `safety_event_daily_stat` (H-06); se retira el origen `heartbeat` de `location_sample` (H-08); endpoint de reportes de fallos (§3.6, H-07); códigos `AUT-006` y `AUT-007`. |
| 1.1.1 | 2026-11-09 | Ajuste editorial: JUnit Jupiter 6, la versión que gestiona Spring Boot 4.1 (antes "JUnit 5"). |
| 1.1.2 | 2026-11-09 | Ajuste editorial: el perfil local se llama `dev` (SDD v0.5 §2.4). |
| 1.15 | 2026-12-21 | Atención de pendientes de la auditoría v1.14 sin cambio de comportamiento. D-11: se guarda el tutor que genera el código de vinculación. C-10: valores permitidos como `enum`. C-11: `required` en los esquemas de respuesta (`ResponseSchemaRequirements`). `openapi.yaml` regenerado con ejemplos, `201` en el registro y `application/json`. Siguen pendientes, porque cambiarían el comportamiento: D-10 (`audit_log`, `failed_task`, `safety_event_daily_stat`, `data_export`), C-09 y C-12 (§3.8, §4.6.1). |
| 1.14 | 2026-12-21 | Auditoría del modelo y del contrato frente al DDL de `V0_1` a `V8`, las entidades JPA y los controladores. **§4.6:** un diagrama entidad-relación único con las 29 tablas, PK, FK, únicas y cardinalidades; sustituye al de esta sección y al del SDD §6.2. **§4.6.1:** discrepancias D-01 a D-13. **§4.2:** cifras corregidas y migraciones V5 a V8. **§4.3:** describe las 17 entidades reales y retira los fragmentos de clases que no existen. **§3.1 a §3.3:** los fragmentos OpenAPI se consolidan en `docs/api/openapi.yaml`, con ejemplos validados por `OpenApiExamplesTest`. **§3.4 a §3.6:** marcadas como diseño pendiente. **§3.8:** discrepancias C-01 a C-13. |
| 1.13 | 2026-11-24 | App Android completa: pruebas nuevas `InboxViewModelTest`, `AccountLinkViewModelTest`, `GeofenceDataTest`, contratos HTTP de los endpoints nuevos (`RemotesHttpTest`, `ChildModeHttpTest`), deep links en `MainActivityTest` y `NavigationEspressoTest` en el emulador. Todos los endpoints del API tienen cliente en la app. |
| 1.12 | 2026-11-23 | Preparación para producción: RF-017, RF-018 y RF-044 implementados con pruebas automatizadas (`VerificationServiceTest`, E2E-VER-01, E2E-CHD-02, E2E-OPS-01, `ChildModeAndroidTest`, `ChildModeHttpTest`, `ChildModeEspressoTest`); la regla de bloqueo de la §5.14.8 ya no aplica a ningún Must. Contratos nuevos `POST /device/token/refresh` y `PUT /device/push-token/{token}`; `429 AUT-005` en los endpoints de autenticación. Hallazgos y correcciones en [`REPORTE-TECNICO-PRODUCCION.md`](../analysis/REPORTE-TECNICO-PRODUCCION.md). |
| 1.11 | 2026-11-23 | Validación QA de RF-001 a RF-046: plan, estrategia, matriz y reporte en `docs/qa/`; la §5.14 agrega las suites E2E del API (RestAssured sobre HTTP real con Testcontainers y Mockito) y de interfaz (Espresso con Hilt en el emulador). |
| 1.10 | 2026-11-14 | Contratos de la §3.2 implementados (registro, inicio de sesión, renovación, cierre, verificación y recuperación) junto con `/me`, `/me/consents`, `/me/notification-preferences` y `/privacy/notice`; la §5.14 agrega la medición de cobertura de la app Android (JaCoCo, mínimo 80 %). |
| 1.9 | 2026-11-11 | Historial, panel y estadísticas implementados (RF-043, RF-051 en su consulta, RF-052 y RF-055 nuevo del PRD v0.5): RF-055 en la §1.2, contrato en la §3.7 y casos QA-HIS-04 a QA-HIS-07; QA-HIS-02 incluye el orden ascendente. |
| 1.8 | 2026-11-11 | Notificaciones implementadas (RF-038 a RF-042): QA-NTF-01 a QA-NTF-05 y QA-NTF-07 tienen pruebas; los canales pasan a `CRITICAL`, `WARNING` e `INFO` (SDD §10.2) y se actualizan RF-054, QA-EVT-03, QA-NTF-06 y QA-NTF-07. |
| 1.7 | 2026-11-11 | Vigilancia implementada en el servidor (RF-030 a RF-037): QA-EVT-01, QA-EVT-02 (con dos hilos sobre PostgreSQL), QA-EVT-03 y QA-EVT-05 tienen pruebas; QA-EVT-04 se cubre con una lectura reciente, sin la solicitud de ubicación fresca por FCM. `POST /device/events` en [docs/api/openapi.yaml](../api/openapi.yaml). |
| 1.6 | 2026-11-11 | Destinos implementados (RF-020 a RF-028, salvo la búsqueda de direcciones): §3.3 conserva su contrato y la respuesta agrega por horario `scheduleId`, `nextWindowStartsAt` y `nextWindowEndsAt`. El documento OpenAPI completo, generado desde el código, está en [docs/api/openapi.yaml](../api/openapi.yaml). |
| 1.5 | 2026-11-09 | Vinculación implementada (RF-015, RF-016, RF-019 y la parte DEV-004 de RF-017): los casos QA-FAM-07, 08, 09, 11 y 13 tienen pruebas de servicio, integración y HTTP en la parte del servidor. En §3.2.3, `tokens` no lleva `refreshTokenExpiresAt` porque el token del dispositivo no vence. |
| 1.4 | 2026-11-09 | Grupo familiar y menores implementados (RF-010 a RF-014): los casos QA-FAM-01 a QA-FAM-06 tienen pruebas automatizadas de servicio, de integración y HTTP; el fragmento de `PersistableEnum` de la §4.3 queda como referencia, porque la implementación no usa convertidores. |
| 1.3 | 2026-11-09 | Cuenta y autenticación implementadas (RF-001 a RF-006): las entidades JPA se mapean al dominio a mano en cada repositorio y no con MapStruct (§4.3); los casos QA-AUT-01 a QA-AUT-12 tienen pruebas automatizadas etiquetadas con su RF. |
| 1.2 | 2026-11-09 | Migraciones Flyway generadas (V0_1 a V4 y R__): §4.2 remite a ellas en lugar de duplicar el DDL; `device_event` con clave `(device_event_id, occurred_at)` y columna `effective_occurred_at`; registro `audit_log`; `DestinationEntity` desactiva los horarios reemplazados en lugar de borrarlos (§4.3). |

---

## Índice

0. [Validación contra el PRD y el SDD](#0-validación-contra-el-prd-y-el-sdd)
1. [Especificación de requisitos de software (SRS)](#1-especificación-de-requisitos-de-software-srs)
2. [Arquitectura del sistema e infraestructura gratuita](#2-arquitectura-del-sistema-e-infraestructura-gratuita)
3. [Especificación de interfaces y contratos](#3-especificación-de-interfaces-y-contratos)
4. [Modelo de datos detallado](#4-modelo-de-datos-detallado)
5. [Casos de prueba críticos y plan de aseguramiento de calidad](#5-casos-de-prueba-críticos-y-plan-de-aseguramiento-de-calidad)

---

## 0. Validación contra el PRD y el SDD

Este documento detalla, sin contradecirlos, el PRD v0.3 y el SDD v0.3. La solicitud que lo originó proponía algunos componentes distintos de los ya validados; cada diferencia se resolvió a favor de la documentación aprobada, con estas equivalencias:

| Solicitud original | Documentación validada | Resolución en este documento |
|---|---|---|
| Backend Node.js/Express | Java 25 + Spring Boot 4 (PRD §3.4, SDD ADR-003) | Backend en Java/Spring Boot. |
| MongoDB Atlas Free M0 | PostgreSQL 18 autoalojado (SDD ADR-006). MongoDB usa licencia SSPL, prohibida por RNF-LIC-03; Atlas no se ejecuta en local (RNF-OPE-01) | Modelo en PostgreSQL con entidades JPA y DDL de Flyway (§4). |
| Esquemas Mongoose | Entidades JPA + migraciones Flyway | Código completo de entidades y DDL (§4). |
| Índice `2dsphere` | Las geocercas se evalúan por destino, sin consultas de cercanía | Se documenta por qué no hace falta índice espacial y cuál usar si aparece la necesidad (§4.4). |
| Índice TTL para no superar 512 MB de Atlas M0 | Retención de 30 días por partición mensual (RNF-PRI-03, SDD §4.12) | Purga por `DROP` de partición y estimación de almacenamiento (§4.5, §4.8). |
| Servidor WebSocket | No existía en el SDD v0.2 | **Se incorpora** un canal WebSocket **solo para la app del tutor** mientras está abierta (RF-045, SDD ADR-017). |
| Seguimiento cada 20 min con Foreground Service permanente | Verificación cada 20 min iniciada por el servidor con FCM (RF-044, SDD §9) | Se mantiene el ciclo iniciado por el servidor. El Foreground Service se usa solo durante cada lectura, de forma breve, a través de WorkManager (§2.4, SDD ADR-018). |
| Registro y login de padre e hijo | El menor no tiene cuenta: su dispositivo se vincula con un código (RF-015) | Login del tutor y "login" del menor por vinculación (§3.2). |
| `POST /api/v1/destinations` | `POST /api/v1/family-groups/{familyGroupId}/destinations` (SDD §7.6) | Se especifica la ruta validada. |
| `GET /api/v1/locations/history/:childId` (historial de rutas) | El PRD excluye el rastreo continuo de rutas (§3.2) | **Se incorpora** el historial de **ubicaciones puntuales** (eventos y consultas), no una ruta continua (RF-046). |
| Roles `TUTOR`, `CHILD` en una colección `User` | Tablas `guardian` y `child` + `device` (SDD §6.3) | Se explica la correspondencia de roles (§4.1). |

Cambios introducidos en la documentación base por esta especificación:

| Documento | Cambio |
|---|---|
| PRD v0.3 | F-13 y RF-045 (estado en tiempo real por WebSocket), RF-046 (historial de ubicaciones puntuales), RNF-PER-06 (latencia WebSocket), RNF-FIA-07 (tolerancia a pérdida de red), CA-13. |
| SDD v0.3 | Canal en tiempo real (§4.13), endpoint de historial de ubicaciones, tarea `partition-maintenance`, ADR-017 y ADR-018, cifrado en reposo autoalojado, identificadores UUID v7 generados en la aplicación. |

---

## 1. Especificación de requisitos de software (SRS)

### 1.1 Convenciones

- Los identificadores conservan la numeración del PRD (`RF-001`) para mantener la trazabilidad.
- Prioridad **MoSCoW**, con equivalencia directa a la prioridad del PRD:

| MoSCoW | PRD | Significado |
|---|---|---|
| **Must** | P0 | Imprescindible para el MVP |
| **Should** | P1 | Deseable en el MVP; se libera si el calendario lo permite |
| **Could** | P2 | Posterior |
| **Won't** | Fuera de alcance | No se construye en el MVP |

### 1.2 Requisitos funcionales

#### Cuenta y autenticación

| ID | Nombre | Descripción | Prioridad | Criterio de aceptación |
|---|---|---|---|---|
| RF-001 | Registro con correo | El tutor se registra con correo y contraseña. | Must | Con datos válidos se crea la cuenta (`201`) y se envía el correo de verificación; con un correo ya registrado responde `409` con `AUT-004`. |
| RF-002 | Acceso con Google | El tutor se registra o inicia sesión con su cuenta de Google. | Must | Un ID token válido de Google crea o recupera la cuenta y devuelve tokens; un token inválido responde `401` con `AUT-001`. |
| RF-003 | Verificación de correo | El correo se verifica antes de permitir el alta de menores. | Must | Sin verificar, `POST /children` responde `403` con `AUT-002`; tras verificar, la operación se permite. |
| RF-004 | Recuperación de contraseña | Restablecimiento mediante enlace enviado al correo. | Must | La respuesta es idéntica exista o no el correo; el enlace caduca a los 60 min y es de un solo uso. |
| RF-005 | Política de contraseña | Mínimo 8 caracteres con letras y números. | Must | Una contraseña que no cumple responde `400` con `VAL-001` y el detalle del campo. |
| RF-006 | Eliminación de cuenta | Eliminación tras reautenticación. | Must | Sin reautenticación en los últimos 5 min responde `401` con `AUT-007`; con ella, la cuenta queda marcada y sus datos se eliminan según RF-063. |

#### Grupo familiar y menores

| ID | Nombre | Descripción | Prioridad | Criterio de aceptación |
|---|---|---|---|---|
| RF-010 | Grupo familiar | Se crea un grupo al registrar al tutor principal. | Must | Tras el registro, `GET /family-groups` devuelve un grupo con el tutor como `owner`. |
| RF-011 | Invitación de tutores | El principal invita tutores con un enlace válido por 7 días. | Must | El enlace aceptado agrega al tutor como `member`; uno vencido responde `410` con `FAM-002`. |
| RF-012 | Revocación de tutores | El principal revoca a un tutor secundario. | Must | El tutor revocado pierde acceso de inmediato (`403` en la siguiente petición) y su WebSocket se cierra con `4403`. |
| RF-013 | Varios grupos | Un tutor pertenece a más de un grupo. | Should | Un tutor invitado a un segundo grupo ve ambos en `GET /family-groups`. |
| RF-014 | Perfiles de menores | Alta, edición y baja de menores. | Must | Las operaciones devuelven el perfil actualizado; la baja elimina sus datos según RF-063. |
| RF-015 | Código de vinculación | Código de un solo uso, 15 min de vigencia, como texto y QR. | Must | Un código usado o vencido responde `400` con `DEV-001`. |
| RF-016 | Un dispositivo por menor | Como máximo un dispositivo vinculado a la vez. | Must | Vincular un segundo dispositivo desvincula el anterior y revoca sus tokens. |
| RF-017 | Asistente de permisos | La app del menor guía los permisos de ubicación en segundo plano, notificaciones y batería. | Must | Si falta "Permitir todo el tiempo", la vinculación queda `incomplete` y el tutor recibe un aviso. |
| RF-018 | Transparencia | La app del menor muestra que su ubicación se usa para avisos. | Must | La pantalla principal del modo Menor muestra el aviso en todo momento. |
| RF-019 | Desvinculación | Cualquier tutor desvincula el dispositivo. | Must | Tras desvincular, el dispositivo recibe `401` y elimina sus geocercas. |

#### Destinos

| ID | Nombre | Descripción | Prioridad | Criterio de aceptación |
|---|---|---|---|---|
| RF-020 | Alta de destino | Por búsqueda de dirección o punto en el mapa. | Must | La búsqueda devuelve sugerencias en ≤ 1 s (p95); el destino se crea con sus coordenadas. |
| RF-021 | Radio de geocerca | Entre 100 y 1 000 m, 150 m por defecto. | Must | Fuera de rango responde `400` con `VAL-001`; la restricción `ck_destination_radius_meters` lo impide también en la base. |
| RF-022 | Asignación a menores | Un destino aplica a uno o varios menores. | Must | Cada menor asignado recibe la geocerca en su siguiente sincronización. |
| RF-023 | Ventana y hora esperada | Ventana de vigilancia y hora esperada opcional dentro de ella. | Must | Una hora esperada fuera de la ventana responde `422` con `DST-003`. |
| RF-024 | Recurrencia | Fecha única o días de la semana. | Must | Se materializan sesiones solo en los días configurados. |
| RF-025 | Gestión de destinos | Pausar, reanudar, editar y eliminar. | Must | Al pausar, las sesiones pendientes pasan a `cancelled` y no se envían más avisos. |
| RF-026 | Límite de destinos | Máximo 10 destinos activos por menor. | Must | El undécimo responde `422` con `DST-002`. |
| RF-027 | Sincronización | Los cambios llegan al dispositivo; si no hay conexión quedan pendientes. | Must | El tutor ve `syncStatus: pending` hasta que el dispositivo confirma la `configVersion`. |
| RF-028 | Zona horaria | Los horarios se evalúan en la zona del destino. | Must | Una sesión de 07:00 en `America/Mexico_City` abre a las 13:00 UTC. |

#### Eventos y notificaciones

| ID | Nombre | Descripción | Prioridad | Criterio de aceptación |
|---|---|---|---|---|
| RF-030 | Llegada | Se confirma con permanencia ≥ 60 s dentro de la geocerca y en ventana. | Must | Se registra `ARRIVAL` y se notifica a los tutores (p95 ≤ 60 s). |
| RF-031 | Llegada única | Una notificación de llegada por destino, menor y ventana. | Must | Un segundo `DWELL` en la misma sesión no genera notificación (`dedup_key`). |
| RF-032 | Salida | Tras la llegada, fuera del radio + 50 m durante ≥ 3 min dentro de la ventana. | Must | Se registra `DEPARTURE` con alerta prioritaria; una salida de menos de 3 min no genera alerta. |
| RF-033 | Reingreso | Se notifica el regreso al destino tras una salida. | Should | Tras `DEPARTURE`, un `DWELL` en el destino genera `RETURN`. |
| RF-034 | No llegada | Alerta si no hay llegada a la hora esperada + tolerancia (5–60 min). | Must | Se emite `NO_ARRIVAL` a más tardar a hora esperada + tolerancia + 2 min. |
| RF-035 | Confirmación antes de alertar | Antes de `NO_ARRIVAL` se pide una ubicación fresca. | Must | Si el menor está dentro, se registra `ARRIVAL` y no `NO_ARRIVAL`. |
| RF-036 | Cola sin conexión | El dispositivo encola eventos con su hora original. | Must | Tras reconectar, los eventos se procesan con su `occurredAt` original. |
| RF-037 | Idempotencia | Los reenvíos no duplican notificaciones. | Must | Reenviar el mismo `eventId` devuelve `duplicates` y no crea filas nuevas. |
| RF-038 | Contenido de notificación | Menor, destino, tipo y hora real. | Must | El texto construido en la app incluye los cuatro datos; el mensaje FCM no transporta nombres (RNF-PRI-07). |
| RF-039 | Destinatarios | Todos los tutores con el aviso activo. | Must | Con dos tutores y uno con el aviso desactivado, solo uno recibe el push; ambos lo ven en la bandeja. |

#### Estado del dispositivo, tiempo real y verificación

| ID | Nombre | Descripción | Prioridad | Criterio de aceptación |
|---|---|---|---|---|
| RF-040 | Permiso revocado | Alerta al revocar o reducir el permiso de ubicación. | Must | Alerta `PERMISSION_REVOKED` en < 15 min. |
| RF-041 | Dispositivo sin respuesta | Alerta si no reporta en > 30 min durante una ventana activa. | Must | `DEVICE_OFFLINE` una vez por sesión; al volver, `DEVICE_RECONNECTED`. |
| RF-042 | Batería baja | Alerta bajo 15 % en ventana activa, una vez por ventana. | Should | Una sola alerta `BATTERY_LOW` por sesión. |
| RF-043 | Estado del dispositivo | La app del tutor muestra permisos, última conexión y batería. | Must | El detalle del menor muestra los tres datos con su antigüedad; la tarjeta del menor en Inicio indica si falta un permiso, la ubicación precisa, la exención de batería o si la batería está baja. |
| RF-044 | Verificación cada 20 min | Comprobación periódica de la posición durante la ventana. | Must | Con la geocerca de salida deshabilitada, la salida se detecta en ≤ 23 min (CA-11). |
| RF-045 | Estado en tiempo real | Con la app del tutor abierta, los cambios de estado y alertas llegan por WebSocket sin recargar. | Should | Con la app abierta, un `ARRIVAL` aparece en pantalla en ≤ 2 s (p95) desde su registro en el servidor. |
| RF-046 | Historial de ubicaciones puntuales | El tutor consulta las ubicaciones asociadas a eventos y consultas de los últimos 30 días. | Should | `GET /locations/history/{childId}` devuelve solo puntos de origen `event` u `on_demand`; nunca lecturas de verificación ni puntos de más de 30 días. |

#### Ubicación, historial, preferencias y privacidad

| ID | Nombre | Descripción | Prioridad | Criterio de aceptación |
|---|---|---|---|---|
| RF-050 | Ubicación bajo demanda | Ubicación actual o, a los 30 s, la última conocida. | Should | Con conexión, ubicación de < 60 s en ≤ 30 s; sin respuesta, la última con `isFresh: false`. |
| RF-051 | Registro de consultas | Cada consulta queda en el historial con el tutor que la hizo. | Should | Se crea un `LOCATION_QUERY` visible para los demás tutores. |
| RF-052 | Historial de eventos | Lista cronológica con filtros por menor, destino, tipo y fechas. | Must | Los filtros devuelven solo coincidencias, en orden descendente. |
| RF-053 | Preferencias | Activar o desactivar cada tipo de aviso por destino. | Should | Un tipo desactivado se registra como `skipped` y no se envía push. |
| RF-054 | Alertas prioritarias | Salida, no llegada y permiso revocado como prioritarias. | Should | Llegan por el canal `CRITICAL`, que salta "No molestar" si el tutor lo autorizó. |
| RF-055 | Resumen del grupo | Eventos de hoy, estado de cada menor y estadísticas por día, semana o mes en la pantalla Inicio. | Should | "Hoy" es el día en la zona del tutor; las estadísticas solo cuentan eventos de los últimos 30 días y la respuesta indica desde cuándo hay datos. |
| RF-060 | Consentimiento | Registro con fecha y versión del aviso. | Must | Sin consentimiento vigente, el alta de menores responde `403` con `PRV-001`. |
| RF-061 | Nuevo consentimiento | Se pide al cambiar la versión del aviso. | Must | Tras publicar una versión nueva, la app la solicita antes de continuar. |
| RF-062 | Exportación | El principal exporta los datos del grupo en JSON. | Should | La exportación contiene todos los menores, destinos y eventos del grupo. |
| RF-063 | Eliminación de datos | Borrado de datos personales y de ubicación en ≤ 30 días. | Must | Auditoría de base de datos y respaldos sin datos del grupo a los 30 días. |

#### Fuera de alcance

| ID | Nombre | Prioridad | Motivo |
|---|---|---|---|
| W-01 | Rastreo continuo y reproducción de rutas | Won't | Principio "eventos, no vigilancia" (PRD §1.4) y RNF-PRI-04. |
| W-02 | App para iOS | Won't | Requiere el Apple Developer Program, de pago (PRD §3.2). |
| W-03 | Botón SOS | Won't | Posterior (PA-06). |
| W-04 | Chat tutor–menor | Won't | Posterior. |
| W-05 | Versión web para tutores | Won't | Posterior (PA-07). |

### 1.3 Requisitos no funcionales

Los RNF completos están en el PRD §8. Esta sección detalla los cuatro que la arquitectura debe garantizar de forma explícita.

#### 1.3.1 Rendimiento de batería

| ID | Requisito | Medición |
|---|---|---|
| RNF-PER-03 | Consumo adicional en el dispositivo del menor ≤ 5 % diario en un día escolar típico (2 destinos, 2 ventanas). | Batterystats (`adb shell dumpsys batterystats`) y Battery Historian en la prueba de campo, por fabricante. |

Presupuesto de energía:

| Fuente | Estimación diaria | Control de diseño |
|---|---|---|
| Geocercas de Google Play Services | 0,5–1,5 % | Geocercas nativas, sin GPS continuo; `setNotificationResponsiveness(30 s)`. |
| Verificación cada 20 min (≤ 21 lecturas por sesión) | 0,4–1,0 % | Solo en ventana; reutiliza lecturas de < 5 min; cada lectura dura ≤ 25 s. |
| Foreground Service breve por lectura | Incluido arriba | Solo durante la lectura; nunca permanente (§2.4). |
| Latido y sincronización | 0,1–0,3 % | WorkManager con restricción de red, 15 min solo en ventana. |
| Red (eventos, FCM) | 0,1–0,3 % | Lotes de eventos; ≤ 10 MB mensuales (RNF-PER-05). |
| **Total estimado** | **1,1–3,1 %** | Margen frente al límite de 5 %. |

La app del menor **no mantiene conexión WebSocket** ni servicio en primer plano permanente: son las dos causas más comunes de consumo excesivo en apps de localización.

#### 1.3.2 Seguridad de los datos de menores

| ID | Requisito | Implementación |
|---|---|---|
| RNF-PRI-02 | Ubicación del menor tratada como dato sensible, con consentimiento expreso del tutor. | `consent` con `scope = child_location`; sin él no se crea el menor (RF-060). |
| RNF-PRI-03 | Ubicaciones puntuales retenidas ≤ 30 días; más allá, solo eventos agregados. | Particiones mensuales y `DROP` de las vencidas; eventos, sesiones y notificaciones de más de 30 días se eliminan tras sumarse al agregado anónimo `safety_event_daily_stat` (§4.5). |
| RNF-PRI-04 | Sin rastreo continuo. | Solo geocercas, verificación en ventana y consultas bajo demanda. Las lecturas de verificación no se muestran al tutor (RF-046). |
| RNF-PRI-07 | El proveedor de push no recibe datos personales. | FCM solo transporta identificadores; el texto se construye en el dispositivo. |
| RNF-SEG-01 | TLS 1.2+ y *certificate pinning*. | Caddy con TLS 1.3 preferente; OkHttp `CertificatePinner` en las variantes no locales. Aplica también al WebSocket (`wss://`). |
| RNF-SEG-02 | Cifrado en reposo. | Volumen de datos de PostgreSQL con LUKS2 (AES-256-XTS); respaldos de pgBackRest cifrados (`repo-cipher-type=aes-256-cbc`). |
| RNF-SEG-04 | Autorización por pertenencia en cada operación. | Comprobación de grupo familiar en cada servicio y en cada suscripción WebSocket. |
| RNF-SEG-06 | Credenciales del dispositivo protegidas. | Tokens cifrados con Tink y clave en Android Keystore. |
| RNF-SEG-08 | Sin datos personales en logs. | Los logs usan identificadores; un filtro de Logback enmascara coordenadas y correos por si se cuelan. |
| — | Mínimo de datos del menor. | Solo alias, año de nacimiento opcional y foto opcional; sin teléfono, correo ni fecha de nacimiento completa. |
| — | Acceso del personal. | Acceso a la base de producción solo con rol de solo lectura auditado; ninguna consulta de soporte devuelve coordenadas sin ticket. |

#### 1.3.3 Latencia de WebSockets

| ID | Requisito | Valor |
|---|---|---|
| RNF-PER-06 | Latencia desde el registro de un evento en la base hasta su entrega por WebSocket a un tutor conectado. | p95 ≤ 2 s, p99 ≤ 5 s |
| RNF-PER-06a | Tiempo de establecimiento de la conexión (handshake + `connection:ready`). | p95 ≤ 1 s en 4G |
| RNF-PER-06b | Intervalo de latido de aplicación | 25 s; la conexión se cierra si no hay latido en 60 s |
| RNF-PER-06c | Capacidad por instancia del API | ≥ 10 000 conexiones simultáneas |
| RNF-PER-06d | Tamaño máximo de mensaje | 16 KB |

El WebSocket es un canal de **conveniencia**: la notificación push y la bandeja siguen siendo la vía garantizada. Si el canal falla, ninguna alerta se pierde.

#### 1.3.4 Tolerancia a pérdida de red móvil

| ID | Requisito | Implementación |
|---|---|---|
| RNF-FIA-07a | Ningún evento del dispositivo del menor se pierde por falta de red. | Cola Room persistente de hasta 7 días o 5 000 eventos; envío con reintento exponencial de WorkManager y restricción de red. |
| RNF-FIA-07b | Los eventos diferidos conservan su hora real. | `occurredAt` del dispositivo; corrección si supera la hora de recepción en más de 2 min. |
| RNF-FIA-07c | Los reenvíos no duplican efectos. | `eventId` UUID v7 generado en el dispositivo y deduplicación en el servidor (RF-037). |
| RNF-FIA-07d | La app del tutor se recupera de cortes sin perder avisos. | Reconexión con espera exponencial y `sync:request` desde el último cursor (§3.5.6); la bandeja es la fuente de verdad. |
| RNF-FIA-07e | La ausencia de red no se confunde con una salida. | Sin respuesta se clasifica como `no_response`, nunca como `outside`; tras 30 min sin contacto, `DEVICE_OFFLINE` (RF-041). |

### 1.4 Algoritmo de cálculo de geocercas

#### 1.4.1 Modelo

Un destino es un círculo sobre la superficie terrestre con centro $C = (\varphi_c, \lambda_c)$ y radio $r$ en metros. Una lectura de ubicación es $P = (\varphi_p, \lambda_p)$ con precisión horizontal $a$ en metros (radio del círculo de confianza del 68 % que reporta Android). Se modela la Tierra como una esfera de radio medio $R = 6\,371\,008{,}8$ m (radio medio IUGG).

#### 1.4.2 Fórmula de Haversine

Con las latitudes $\varphi$ y longitudes $\lambda$ en radianes:

$$
\Delta\varphi = \varphi_p - \varphi_c, \qquad \Delta\lambda = \lambda_p - \lambda_c
$$

$$
h = \sin^2\!\left(\frac{\Delta\varphi}{2}\right) + \cos\varphi_c \,\cos\varphi_p \,\sin^2\!\left(\frac{\Delta\lambda}{2}\right)
$$

$$
d = 2R \cdot \operatorname{atan2}\!\left(\sqrt{h},\ \sqrt{1-h}\right)
$$

donde $d$ es la distancia del círculo máximo entre $C$ y $P$. Se usa la forma con $\operatorname{atan2}$ en lugar de $2R\arcsin\sqrt{h}$ porque es numéricamente estable para cualquier $h \in [0, 1]$; además $h$ se acota a $[0, 1]$ para absorber errores de redondeo.

**Error del modelo esférico.** Frente al elipsoide WGS84, Haversine tiene un error relativo máximo de ~0,5 %. Para los radios del producto (100–1 000 m) eso son ≤ 5 m, muy por debajo de la precisión típica del GPS (5–50 m). Por eso no se justifica Vincenty ni Karney.

#### 1.4.3 Clasificación de una lectura

Constantes del sistema (SDD §8.2 y §9.3):

| Símbolo | Constante | Valor |
|---|---|---|
| $a_{max}$ | Precisión máxima aceptada | 150 m |
| $m_{max}$ | Margen máximo por precisión | 50 m |
| $h_{s}$ | Histéresis de salida | 50 m |

$$
\text{clasificar}(d, r, a) =
\begin{cases}
\textsf{INSUFFICIENT\_ACCURACY} & \text{si } a > a_{max} \\
\textsf{INSIDE} & \text{si } d \le r + \min(a,\, m_{max}) \\
\textsf{OUTSIDE} & \text{si } d - a > r + h_s \\
\textsf{AMBIGUOUS} & \text{en otro caso}
\end{cases}
$$

- **INSIDE** es tolerante: acepta la lectura si el círculo de confianza toca el destino, con un margen máximo de 50 m.
- **OUTSIDE** es estricto: el menor está fuera aun en el caso más favorable de error del GPS, y además supera la histéresis.
- **AMBIGUOUS** no cambia el estado de la sesión. Es la banda que evita los falsos positivos por fluctuación del GPS cerca del borde.

| Estado de la sesión | Clasificación que provoca transición | Transición |
|---|---|---|
| `awaiting`, `overdue` | `INSIDE` | → `present` (llegada) |
| `present` | `OUTSIDE` dos veces separadas ≥ 3 min | → `away` (salida) |
| `away` | `INSIDE` | → `present` (reingreso) |
| Cualquiera | `INSUFFICIENT_ACCURACY` | Se pide una lectura nueva; sin transición |

#### 1.4.4 Implementación en el backend (Java)

`saferoute-domain/src/main/java/mx/saferoute/domain/common/GeoPoint.java`

```java
package mx.saferoute.domain.common;

/**
 * Punto geográfico en grados decimales WGS84.
 *
 * <p>Valida los rangos al construirse para que ninguna regla reciba coordenadas imposibles.
 */
public record GeoPoint(double latitude, double longitude) {

  public GeoPoint {
    if (Double.isNaN(latitude) || latitude < -90.0 || latitude > 90.0) {
      throw new IllegalArgumentException("Latitud fuera de rango: " + latitude);
    }
    if (Double.isNaN(longitude) || longitude < -180.0 || longitude > 180.0) {
      throw new IllegalArgumentException("Longitud fuera de rango: " + longitude);
    }
  }
}
```

`saferoute-domain/src/main/java/mx/saferoute/domain/common/LocationFix.java`

```java
package mx.saferoute.domain.common;

import java.time.Instant;

/** Lectura de ubicación reportada por el dispositivo del menor. */
public record LocationFix(GeoPoint point, double accuracyMeters, Instant capturedAt, boolean isMock) {

  public LocationFix {
    if (Double.isNaN(accuracyMeters) || accuracyMeters < 0.0) {
      throw new IllegalArgumentException("Precisión inválida: " + accuracyMeters);
    }
  }
}
```

`saferoute-domain/src/main/java/mx/saferoute/domain/rule/GeofencePosition.java`

```java
package mx.saferoute.domain.rule;

/** Resultado de comparar una lectura con la geocerca de un destino. */
public enum GeofencePosition {
  INSIDE,
  OUTSIDE,
  AMBIGUOUS,
  INSUFFICIENT_ACCURACY
}
```

`saferoute-domain/src/main/java/mx/saferoute/domain/rule/GeofenceEvaluator.java`

```java
package mx.saferoute.domain.rule;

import mx.saferoute.domain.common.GeoPoint;
import mx.saferoute.domain.common.LocationFix;

/**
 * Cálculo de distancias y clasificación de lecturas respecto de una geocerca circular.
 *
 * <p>Función pura: no depende del reloj ni de infraestructura. Las constantes coinciden con las
 * que el backend entrega al dispositivo en {@code GET /device/geofences}.
 */
public final class GeofenceEvaluator {

  /** Radio medio de la Tierra (IUGG), en metros. */
  public static final double EARTH_MEAN_RADIUS_METERS = 6_371_008.8;

  /** Precisión horizontal a partir de la cual una lectura no se usa para decidir. */
  public static final double MAX_ACCEPTED_ACCURACY_METERS = 150.0;

  /** Margen máximo que la precisión puede sumar al radio para considerar al menor dentro. */
  public static final double MAX_ACCURACY_MARGIN_METERS = 50.0;

  /** Distancia adicional al radio que debe superarse para considerar una salida. */
  public static final double DEPARTURE_HYSTERESIS_METERS = 50.0;

  private GeofenceEvaluator() {}

  /** Distancia del círculo máximo entre dos puntos, en metros, con la fórmula de Haversine. */
  public static double distanceMeters(GeoPoint from, GeoPoint to) {
    double fromLatitude = Math.toRadians(from.latitude());
    double toLatitude = Math.toRadians(to.latitude());
    double deltaLatitude = toLatitude - fromLatitude;
    double deltaLongitude = Math.toRadians(to.longitude() - from.longitude());

    double sinHalfDeltaLatitude = Math.sin(deltaLatitude / 2.0);
    double sinHalfDeltaLongitude = Math.sin(deltaLongitude / 2.0);
    double haversine =
        sinHalfDeltaLatitude * sinHalfDeltaLatitude
            + Math.cos(fromLatitude)
                * Math.cos(toLatitude)
                * sinHalfDeltaLongitude
                * sinHalfDeltaLongitude;

    // Acota errores de redondeo para que sqrt(1 - h) nunca reciba un negativo.
    double boundedHaversine = Math.min(1.0, Math.max(0.0, haversine));
    double centralAngle =
        2.0 * Math.atan2(Math.sqrt(boundedHaversine), Math.sqrt(1.0 - boundedHaversine));
    return EARTH_MEAN_RADIUS_METERS * centralAngle;
  }

  /** Clasifica una lectura respecto de la geocerca de centro {@code center} y radio dado. */
  public static GeofencePosition classify(GeoPoint center, int radiusMeters, LocationFix fix) {
    double accuracy = fix.accuracyMeters();
    if (accuracy > MAX_ACCEPTED_ACCURACY_METERS) {
      return GeofencePosition.INSUFFICIENT_ACCURACY;
    }

    double distance = distanceMeters(center, fix.point());
    if (distance <= radiusMeters + Math.min(accuracy, MAX_ACCURACY_MARGIN_METERS)) {
      return GeofencePosition.INSIDE;
    }
    if (distance - accuracy > radiusMeters + DEPARTURE_HYSTERESIS_METERS) {
      return GeofencePosition.OUTSIDE;
    }
    return GeofencePosition.AMBIGUOUS;
  }
}
```

Pruebas unitarias (JUnit Jupiter 6 + AssertJ), con el nombrado `<unidad>_<escenario>_<resultado>`:

```java
package mx.saferoute.domain.rule;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import java.time.Instant;
import mx.saferoute.domain.common.GeoPoint;
import mx.saferoute.domain.common.LocationFix;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class GeofenceEvaluatorTest {

  private static final GeoPoint SCHOOL = new GeoPoint(19.371234, -99.178456);
  private static final int RADIUS = 150;

  /** Un grado de latitud sobre la esfera de radio medio mide R·π/180 ≈ 111 195,08 m. */
  @Test
  void distanceMeters_unGradoDeLatitud_mideRadioPorPiEntre180() {
    double distance = GeofenceEvaluator.distanceMeters(new GeoPoint(0, 0), new GeoPoint(1, 0));

    assertThat(distance).isCloseTo(111_195.08, within(0.1));
  }

  @Test
  void distanceMeters_mismoPunto_esCero() {
    assertThat(GeofenceEvaluator.distanceMeters(SCHOOL, SCHOOL)).isZero();
  }

  @Test
  void distanceMeters_cruceDelAntimeridiano_usaElCaminoCorto() {
    double distance =
        GeofenceEvaluator.distanceMeters(new GeoPoint(0, 179.9995), new GeoPoint(0, -179.9995));

    assertThat(distance).isCloseTo(111.195, within(0.01));
  }

  @ParameterizedTest(name = "desplazamiento {0}°, precisión {1} m → {2}")
  @CsvSource({
    "0.0010, 10.0, INSIDE",               // ~111 m del centro
    "0.0016, 30.0, INSIDE",               // ~178 m: dentro por el margen de precisión (150 + 30)
    "0.0019, 20.0, AMBIGUOUS",            // ~211 m: ni dentro ni fuera con histéresis
    "0.0030, 20.0, OUTSIDE",              // ~334 m: 334 − 20 > 150 + 50
    "0.0030, 140.0, AMBIGUOUS",           // ~334 m con mala precisión: no se puede afirmar la salida
    "0.0010, 200.0, INSUFFICIENT_ACCURACY"
  })
  void classify_desplazamientoYPrecision_clasificaSegunLasBandas(
      double latitudeOffset, double accuracy, GeofencePosition expected) {
    GeoPoint point = new GeoPoint(SCHOOL.latitude() + latitudeOffset, SCHOOL.longitude());
    LocationFix fix = new LocationFix(point, accuracy, Instant.EPOCH, false);

    assertThat(GeofenceEvaluator.classify(SCHOOL, RADIUS, fix)).isEqualTo(expected);
  }
}
```

#### 1.4.5 Coherencia entre backend y dispositivo

El dispositivo confirma las salidas localmente (SDD §5.5) con la misma clasificación. Para no duplicar el conocimiento en dos implementaciones que diverjan:

- Las constantes (`MAX_ACCEPTED_ACCURACY_METERS`, `MAX_ACCURACY_MARGIN_METERS`, `DEPARTURE_HYSTERESIS_METERS`) las entrega el backend en `GET /device/geofences`; la app no las codifica.
- Ambas implementaciones (`GeofenceEvaluator` en el backend y `GeoMath` en la app) se verifican con el mismo archivo de vectores de prueba versionado, `testing/geo-test-vectors.json`, que contiene pares de puntos, distancias esperadas y clasificaciones. Una diferencia rompe el build de cualquiera de los dos.

---

## 2. Arquitectura del sistema e infraestructura gratuita

### 2.1 Diagrama de contenedores (C4, nivel 2)

```text
                         ┌──────────────────────────┐          ┌──────────────────────────┐
                         │ [Persona] Tutor           │          │ [Persona] Menor           │
                         │ Padre, madre o tutor      │          │ Usuario del dispositivo   │
                         └────────────┬─────────────┘          └────────────┬─────────────┘
                                      │ usa                                  │ porta (sin interacción)
                                      ▼                                      ▼
┌──────────────────────────────────────────────────────────────────────────────────────────────────┐
│ [Sistema] SafeRoute                                                                              │
│                                                                                                  │
│  ┌──────────────────────────────┐                        ┌──────────────────────────────┐       │
│  │ [Contenedor] App Tutor        │                        │ [Contenedor] App Menor        │       │
│  │ Android · Java · Views        │                        │ Android · Java (mismo APK)    │       │
│  │ Destinos, historial, avisos,  │                        │ Geocercas, cola offline,      │       │
│  │ estado en vivo                │                        │ respuestas de ubicación       │       │
│  └───┬───────────┬──────────┬───┘                        └───────────┬──────────────┬───┘       │
│      │ HTTPS/JSON│ WSS/JSON │ HTTPS (teselas)                          │ HTTPS/JSON    │           │
│      │ REST      │ tiempo   │                                          │ REST          │           │
│      ▼           ▼ real     ▼                                          ▼               │           │
│  ┌────────────────────────────────────────┐     ┌──────────────────────────────┐     │           │
│  │ [Contenedor] Caddy                      │     │ [Contenedor] Martin           │     │           │
│  │ Proxy inverso, TLS (Let's Encrypt)      │────▶│ Teselas vectoriales OSM       │     │           │
│  └───────────────────┬────────────────────┘     └──────────────────────────────┘     │           │
│                      │ HTTP / WebSocket                                                │           │
│                      ▼                                                                 │           │
│  ┌──────────────────────────────────────────────────┐     ┌────────────────────────┐ │           │
│  │ [Contenedor] Backend API — saferoute-api          │────▶│ [Contenedor] Photon     │ │           │
│  │ Java 25 · Spring Boot 4                           │HTTP │ Geocodificador OSM      │ │           │
│  │ • REST /api/v1 (tutores y dispositivos)           │     └────────────────────────┘ │           │
│  │ • Servidor WebSocket /ws/v1 (solo tutores)        │                                 │           │
│  │ • Programa tareas en la cola de PostgreSQL        │◀────────────────────────────────┘           │
│  │ • LISTEN saferoute_realtime                       │                                             │
│  └───────────────┬───────────────────────────────────┘                                             │
│                  │ JDBC (SQL, LISTEN/NOTIFY)                                                       │
│                  ▼                                                                                  │
│  ┌──────────────────────────────────────────────────┐     ┌────────────────────────────────────┐  │
│  │ [Contenedor de datos] PostgreSQL 18               │◀────│ [Contenedor] Worker — saferoute-worker│  │
│  │ Datos transaccionales + scheduled_tasks           │JDBC │ Java 25 · Spring Boot · db-scheduler│  │
│  │ (cola de tareas) + canal NOTIFY                   │     │ Sesiones, verificación 20 min,      │  │
│  └──────────────────────────────────────────────────┘     │ despacho de notificaciones, NOTIFY  │  │
│                                                            └──────────────────┬─────────────────┘  │
└───────────────────────────────────────────────────────────────────────────────┼────────────────────┘
                                                                                │ HTTPS (FCM HTTP v1)
                                                                                ▼
                                              ┌───────────────────────────────────────────────────┐
                                              │ [Sistema externo] Firebase Cloud Messaging         │
                                              │ Plan gratuito · mensajes de datos                   │
                                              │ → App Tutor: avisos (texto construido en la app)    │
                                              │ → App Menor: LOCATION_REQUEST, CONFIG_CHANGED       │
                                              └───────────────────────────────────────────────────┘
```

Relaciones:

| Origen | Destino | Protocolo | Propósito |
|---|---|---|---|
| App Tutor | Backend API | HTTPS REST | Cuenta, grupo, menores, destinos, historial, consultas de ubicación |
| App Tutor | Backend API (servidor WebSocket) | WSS, JSON | Estado y alertas en vivo mientras la app está abierta (RF-045) |
| App Tutor | Martin (vía Caddy) | HTTPS | Teselas, estilo, fuentes |
| App Menor | Backend API | HTTPS REST | Vinculación, eventos, ubicaciones, latido, configuración de geocercas |
| Backend API | PostgreSQL | JDBC | Persistencia, programación de tareas, `LISTEN` |
| Backend API | Photon | HTTP | Búsqueda de direcciones (proxy con caché) |
| Worker | PostgreSQL | JDBC | Ejecución de tareas, `NOTIFY` de eventos en tiempo real |
| Worker | FCM | HTTPS | Push de datos a tutores y al menor |
| FCM | App Tutor / App Menor | Canal de Google Play Services | Entrega de mensajes |

**Por qué el servidor WebSocket vive en el contenedor del API.** Comparte autenticación, autorización y acceso a datos con el REST, y el volumen esperado (≤ 10 000 conexiones por instancia) no justifica un servicio aparte. Si hiciera falta escalarlo por separado, la misma imagen se despliega con el perfil `realtime`, que expone solo `/ws/v1`.

**Distribución de eventos entre instancias.** El Worker que registra un evento ejecuta `NOTIFY saferoute_realtime` con un mensaje mínimo (`{kind, familyGroupId, childId, refId}`). Cada instancia del API mantiene un `LISTEN` en una conexión dedicada, carga el detalle por identificador y lo envía a sus sesiones WebSocket suscritas. Así no hace falta un broker (SDD ADR-005) y PostgreSQL sigue siendo el único componente con estado.

### 2.2 Diagrama de contenedores en Mermaid

```mermaid
C4Container
    title SafeRoute — Diagrama de contenedores
    Person(tutor, "Tutor", "Padre, madre o tutor")
    Person(menor, "Menor", "Porta el dispositivo vinculado")

    System_Boundary(sr, "SafeRoute") {
        Container(appTutor, "App Tutor", "Android, Java", "Destinos, historial, avisos y estado en vivo")
        Container(appMenor, "App Menor", "Android, Java", "Geocercas, cola offline y respuestas de ubicación")
        Container(caddy, "Caddy", "Proxy inverso", "TLS y enrutamiento")
        Container(api, "Backend API", "Java 25, Spring Boot 4", "REST /api/v1 y servidor WebSocket /ws/v1")
        Container(worker, "Worker", "Java 25, Spring Boot, db-scheduler", "Sesiones, verificación cada 20 min, notificaciones")
        ContainerDb(db, "PostgreSQL 18", "Base de datos", "Datos, cola de tareas y canal NOTIFY")
        Container(martin, "Martin", "Servidor de teselas", "Mapa base OSM")
        Container(photon, "Photon", "Geocodificador Java", "Búsqueda de direcciones OSM")
    }
    System_Ext(fcm, "Firebase Cloud Messaging", "Plan gratuito")

    Rel(tutor, appTutor, "Usa")
    Rel(menor, appMenor, "Porta")
    Rel(appTutor, caddy, "REST, WSS, teselas", "HTTPS")
    Rel(appMenor, caddy, "REST", "HTTPS")
    Rel(caddy, api, "Proxy", "HTTP/WebSocket")
    Rel(caddy, martin, "Proxy", "HTTP")
    Rel(api, db, "SQL, LISTEN", "JDBC")
    Rel(api, photon, "Búsqueda", "HTTP")
    Rel(worker, db, "Tareas, NOTIFY", "JDBC")
    Rel(worker, fcm, "Push de datos", "HTTPS")
    Rel(fcm, appTutor, "Avisos")
    Rel(fcm, appMenor, "Solicitudes de ubicación")
```

### 2.3 Infraestructura gratuita

Todo el software es de código abierto o gratuito (SDD §14). Opciones de alojamiento, sin costo de licencia:

| Ambiente | Alojamiento | Costo | Observaciones |
|---|---|---|---|
| Local (`dev`) | Equipo del desarrollador: Docker Engine en WSL2 o Linux, o Podman (SDD §15) | Ninguno | Ejecución completa con un comando; emulador Android con Google Play. |
| QA / UAT | Servidor Linux existente de la organización, o una VM de un nivel gratuito permanente de nube (p. ej., Oracle Cloud Always Free, instancias Ampere A1) | Ninguno | El nivel gratuito exige registrar una cuenta y puede reclamar instancias inactivas; válido para QA, no recomendado para producción. |
| Producción | Servidores Linux propios (on-premise) o VPS | Solo infraestructura (hardware o VPS), sin licencias | Topología del SDD §3.3: Caddy, API ×2, Worker ×2, PostgreSQL primario + réplica, pgBackRest, Martin, Photon, Prometheus/Grafana/Loki. |
| Notificaciones | Firebase Cloud Messaging, plan Spark | Gratuito, sin límite de mensajes | Proyecto separado por ambiente. |
| TLS | Let's Encrypt vía Caddy | Gratuito | Renovación automática. |
| Mapas y búsqueda | Martin + Photon autoalojados con datos OSM | Gratuito | Atribución ODbL obligatoria. |

Dimensionamiento inicial (piloto de 20 familias y crecimiento hasta ~5 000):

| Recurso | Piloto | ~5 000 familias |
|---|---|---|
| API + Worker | 2 vCPU, 4 GB RAM | 4 vCPU, 8 GB RAM (2 instancias de cada uno) |
| PostgreSQL | 2 vCPU, 4 GB RAM, 20 GB SSD | 4 vCPU, 16 GB RAM, 200 GB SSD |
| Photon (índice de México) | 2 vCPU, 6 GB RAM, 15 GB SSD | Igual |
| Martin + teselas de México | 1 vCPU, 1 GB RAM, 3 GB SSD | Igual + caché de Caddy |

### 2.4 Persistencia y tareas en segundo plano en Android

#### 2.4.1 Restricciones del sistema operativo

| Restricción | Desde | Efecto sobre SafeRoute |
|---|---|---|
| Doze y App Standby | Android 6 | Sin red ni alarmas para apps en reposo, salvo FCM de prioridad alta y ventanas de mantenimiento. |
| Límites de ubicación en segundo plano | Android 8 | Unas pocas lecturas por hora en segundo plano; suficiente para 3 lecturas/hora. |
| Permiso `ACCESS_BACKGROUND_LOCATION` separado | Android 10 | Necesario para geocercas y lecturas con la app cerrada. |
| Prohibición de iniciar un Foreground Service desde segundo plano | Android 12 | Solo con exenciones: **mensaje FCM de prioridad alta**, **transición de geocerca**, trabajo *expedited* de WorkManager, entre otras. |
| Tipo obligatorio de Foreground Service y permiso `FOREGROUND_SERVICE_LOCATION` | Android 14 | El servicio debe declarar `foregroundServiceType="location"` y tener el permiso de ubicación concedido al iniciarse. |
| *Buckets* de App Standby | Android 9 | Limitan trabajos y alarmas según el uso; la app del menor casi no se abre, así que cae en buckets restrictivos. |
| Capas de ahorro de energía de fabricantes | Variable | Terminan procesos y bloquean el arranque automático (Xiaomi, Oppo, Vivo, Samsung). |

#### 2.4.2 Por qué no un Foreground Service permanente

Un servicio en primer plano de ubicación continuo evita que el sistema mate el proceso, pero:

- Muestra una notificación fija en el teléfono del menor todo el día.
- Mantiene el GPS o el proveedor fusionado activos y rompe el presupuesto de batería (§1.3.1).
- Contradice RNF-PRI-04 (sin rastreo continuo).
- Exige justificar ante Google Play una declaración de servicio de ubicación continua, con más riesgo de rechazo (R-04).

En su lugar, SafeRoute combina tres mecanismos que el sistema **no elimina** porque son las vías previstas para este caso:

| Mecanismo | Rol | Por qué sobrevive |
|---|---|---|
| Geocercas de Google Play Services | Señal principal de llegada y salida | Las gestiona el proceso de Play Services, no la app; despiertan la app con un `PendingIntent` aunque esté detenida. |
| FCM de prioridad alta | Disparador del ciclo de 20 min y de las consultas | Atraviesa Doze y es una exención para iniciar trabajo en primer plano. |
| WorkManager *expedited* con `ForegroundInfo` | Ejecución de cada lectura y envío | WorkManager persiste los trabajos en su base de datos, los reprograma tras reinicios y ejecuta el trabajo *expedited* como Foreground Service breve cuando el sistema lo requiere. |

El **Foreground Service sí se usa, pero solo durante cada lectura** (≤ 30 s), con tipo `location`, a través de `getForegroundInfo()` de WorkManager. El ciclo de 20 minutos lo marca el servidor (SDD §9), no un temporizador del dispositivo, así que no depende de que el proceso siga vivo.

#### 2.4.3 Ciclo de 20 minutos: secuencia en el dispositivo

```mermaid
sequenceDiagram
    autonumber
    participant W as saferoute-worker
    participant FCM as FCM
    participant MS as SafeRouteMessagingService
    participant WM as WorkManager
    participant LW as LocationRequestWorker<br/>(expedited, FGS tipo location)
    participant FLP as FusedLocationProviderClient
    participant API as saferoute-api

    W->>FCM: LOCATION_REQUEST (prioridad alta, ttl 300 s)
    FCM->>MS: onMessageReceived (app despertada aunque esté detenida)
    MS->>WM: enqueueUniqueWork("location-request", REPLACE, expedited)
    WM->>LW: Ejecuta; en Android < 12 o sin cuota, como Foreground Service
    LW->>LW: setForeground(ForegroundInfo tipo LOCATION)
    LW->>FLP: getCurrentLocation(PRIORITY_HIGH_ACCURACY, 25 s)
    FLP-->>LW: Location (lat, lon, accuracy, isMock)
    LW->>API: POST /device/locations
    alt Sin red
        LW->>LW: Guarda en Room y encola EventUploadWorker con restricción de red
    end
    LW-->>WM: Result.success() → termina el Foreground Service
```

#### 2.4.4 Activación y desactivación del ciclo

| Momento | Servidor | Dispositivo |
|---|---|---|
| Apertura de ventana | `window-opened` programa `verification-due` a +20 min. | Recibe `CONFIG_CHANGED` o ya tiene la ventana en `GET /device/geofences`; programa `HeartbeatWorker` único con `PeriodicWorkRequest` de 15 min. |
| Durante la ventana | Un ciclo cada 20 min (SDD §9.3). | Responde a cada `LOCATION_REQUEST`; envía latidos. |
| Cierre de ventana | `window-closed` cierra la sesión; las tareas de ciclo posteriores se descartan como obsoletas. | `HeartbeatWorker` comprueba que no queda ventana activa y se cancela con `cancelUniqueWork("heartbeat")`. |
| Destino pausado, editado o desasignado | Sesión `cancelled`; `CONFIG_CHANGED` al dispositivo. | Retira las geocercas del destino y recalcula sus ventanas. |
| Reinicio del dispositivo | Sin cambios; el ciclo sigue programado en el servidor. | `BootReceiver` vuelve a registrar las geocercas; WorkManager restaura sus trabajos. |
| Dispositivo desvinculado | Tokens revocados. | Elimina geocercas, cola y trabajos. |

#### 2.4.5 Implementación

`AndroidManifest.xml` (extracto)

```xml
<manifest xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:tools="http://schemas.android.com/tools">

    <uses-permission android:name="android.permission.INTERNET" />
    <uses-permission android:name="android.permission.ACCESS_FINE_LOCATION" />
    <uses-permission android:name="android.permission.ACCESS_COARSE_LOCATION" />
    <uses-permission android:name="android.permission.ACCESS_BACKGROUND_LOCATION" />
    <uses-permission android:name="android.permission.FOREGROUND_SERVICE" />
    <uses-permission android:name="android.permission.FOREGROUND_SERVICE_LOCATION" />
    <uses-permission android:name="android.permission.POST_NOTIFICATIONS" />
    <uses-permission android:name="android.permission.RECEIVE_BOOT_COMPLETED" />
    <uses-permission android:name="android.permission.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS" />
    <uses-permission android:name="android.permission.ACCESS_NOTIFICATION_POLICY" />

    <application android:name=".SafeRouteApplication" ...>

        <receiver
            android:name=".core.location.GeofenceBroadcastReceiver"
            android:exported="false" />

        <receiver
            android:name=".core.location.BootReceiver"
            android:exported="false">
            <intent-filter>
                <action android:name="android.intent.action.BOOT_COMPLETED" />
                <action android:name="android.intent.action.MY_PACKAGE_REPLACED" />
            </intent-filter>
        </receiver>

        <service
            android:name=".core.notifications.SafeRouteMessagingService"
            android:exported="false">
            <intent-filter>
                <action android:name="com.google.firebase.MESSAGING_EVENT" />
            </intent-filter>
        </service>

        <!-- Servicio de WorkManager que ejecuta los trabajos en primer plano: se declara el tipo location. -->
        <service
            android:name="androidx.work.impl.foreground.SystemForegroundService"
            android:foregroundServiceType="location"
            tools:node="merge" />
    </application>
</manifest>
```

`core/location/GeofenceManager.java` (registro de las dos geocercas por destino)

```java
package mx.saferoute.app.core.location;

import android.annotation.SuppressLint;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import com.google.android.gms.location.Geofence;
import com.google.android.gms.location.GeofencingClient;
import com.google.android.gms.location.GeofencingRequest;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.tasks.Task;
import java.util.ArrayList;
import java.util.List;

/** Registra en Google Play Services las geocercas de los destinos asignados al menor. */
public final class GeofenceManager {

  private static final int DWELL_DELAY_MILLIS = 60_000;
  private static final int RESPONSIVENESS_MILLIS = 30_000;

  private final Context context;
  private final GeofencingClient geofencingClient;

  public GeofenceManager(Context context) {
    this.context = context.getApplicationContext();
    this.geofencingClient = LocationServices.getGeofencingClient(this.context);
  }

  /** Reemplaza todas las geocercas por las de la configuración recibida del servidor. */
  @SuppressLint("MissingPermission") // El llamador verifica los permisos con PermissionChecker.
  public Task<Void> replaceAll(GeofenceConfig config) {
    List<Geofence> geofences = new ArrayList<>();
    for (GeofenceConfig.Destination destination : config.destinations()) {
      geofences.add(
          new Geofence.Builder()
              .setRequestId("dst:" + destination.destinationId() + ":in")
              .setCircularRegion(
                  destination.latitude(), destination.longitude(), destination.radiusMeters())
              .setTransitionTypes(Geofence.GEOFENCE_TRANSITION_DWELL)
              .setLoiteringDelay(DWELL_DELAY_MILLIS)
              .setNotificationResponsiveness(RESPONSIVENESS_MILLIS)
              .setExpirationDuration(Geofence.NEVER_EXPIRE)
              .build());
      geofences.add(
          new Geofence.Builder()
              .setRequestId("dst:" + destination.destinationId() + ":out")
              .setCircularRegion(
                  destination.latitude(),
                  destination.longitude(),
                  destination.radiusMeters() + (float) config.departureHysteresisMeters())
              .setTransitionTypes(Geofence.GEOFENCE_TRANSITION_EXIT)
              .setNotificationResponsiveness(RESPONSIVENESS_MILLIS)
              .setExpirationDuration(Geofence.NEVER_EXPIRE)
              .build());
    }

    if (geofences.isEmpty()) {
      return geofencingClient.removeGeofences(pendingIntent());
    }

    GeofencingRequest request =
        new GeofencingRequest.Builder()
            .setInitialTrigger(GeofencingRequest.INITIAL_TRIGGER_DWELL)
            .addGeofences(geofences)
            .build();

    return geofencingClient
        .removeGeofences(pendingIntent())
        .continueWithTask(ignored -> geofencingClient.addGeofences(request, pendingIntent()));
  }

  private PendingIntent pendingIntent() {
    Intent intent = new Intent(context, GeofenceBroadcastReceiver.class);
    // Play Services necesita un PendingIntent mutable para adjuntar los datos de la transición.
    return PendingIntent.getBroadcast(
        context, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_MUTABLE);
  }
}
```

`core/location/LocationRequestWorker.java` (lectura breve en primer plano)

```java
package mx.saferoute.app.core.location;

import android.annotation.SuppressLint;
import android.app.Notification;
import android.content.Context;
import android.content.pm.ServiceInfo;
import android.location.Location;
import android.os.Build;
import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;
import androidx.hilt.work.HiltWorker;
import androidx.work.ForegroundInfo;
import androidx.work.Worker;
import androidx.work.WorkerParameters;
import com.google.android.gms.location.CurrentLocationRequest;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.Priority;
import com.google.android.gms.tasks.CancellationTokenSource;
import com.google.android.gms.tasks.Tasks;
import dagger.assisted.Assisted;
import dagger.assisted.AssistedInject;
import java.util.concurrent.TimeUnit;
import mx.saferoute.app.R;
import mx.saferoute.app.core.notifications.NotificationChannels;

/**
 * Obtiene una ubicación de alta precisión en respuesta a un LOCATION_REQUEST y la envía al API.
 *
 * <p>Se encola como trabajo expedited. Cuando el sistema lo ejecuta como Foreground Service, la
 * notificación es silenciosa y dura solo lo que tarda la lectura.
 */
@HiltWorker
public final class LocationRequestWorker extends Worker {

  public static final String KEY_LOCATION_REQUEST_ID = "locationRequestId";
  private static final int NOTIFICATION_ID = 2001;
  private static final long LOCATION_TIMEOUT_SECONDS = 25;
  private static final long MAX_CACHED_AGE_MILLIS = 60_000;

  private final FusedLocationProviderClient locationClient;
  private final DeviceLocationUploader uploader;

  @AssistedInject
  public LocationRequestWorker(
      @Assisted @NonNull Context context,
      @Assisted @NonNull WorkerParameters params,
      FusedLocationProviderClient locationClient,
      DeviceLocationUploader uploader) {
    super(context, params);
    this.locationClient = locationClient;
    this.uploader = uploader;
  }

  @NonNull
  @Override
  public ForegroundInfo getForegroundInfo() {
    Notification notification =
        new NotificationCompat.Builder(getApplicationContext(), NotificationChannels.LOCATION_CHECK)
            .setSmallIcon(R.drawable.ic_location_check)
            .setContentTitle(getApplicationContext().getString(R.string.location_check_title))
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .setSilent(true)
            .build();
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      return new ForegroundInfo(
          NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION);
    }
    return new ForegroundInfo(NOTIFICATION_ID, notification);
  }

  @SuppressLint("MissingPermission") // El permiso se verifica antes de encolar el trabajo.
  @NonNull
  @Override
  public Result doWork() {
    String locationRequestId = getInputData().getString(KEY_LOCATION_REQUEST_ID);
    CancellationTokenSource cancellation = new CancellationTokenSource();
    CurrentLocationRequest request =
        new CurrentLocationRequest.Builder()
            .setPriority(Priority.PRIORITY_HIGH_ACCURACY)
            .setMaxUpdateAgeMillis(MAX_CACHED_AGE_MILLIS)
            .setDurationMillis(TimeUnit.SECONDS.toMillis(LOCATION_TIMEOUT_SECONDS))
            .build();
    try {
      Location location =
          Tasks.await(
              locationClient.getCurrentLocation(request, cancellation.getToken()),
              LOCATION_TIMEOUT_SECONDS + 5,
              TimeUnit.SECONDS);
      // Si el envío falla por red, el uploader deja la lectura en la cola Room para reintento.
      uploader.uploadOrEnqueue(locationRequestId, location);
      return Result.success();
    } catch (Exception e) {
      cancellation.cancel();
      uploader.reportUnavailable(locationRequestId);
      return Result.success(); // Sin lectura no se reintenta: el ciclo siguiente lo cubre.
    }
  }
}
```

`core/notifications/SafeRouteMessagingService.java` (extracto del modo Menor)

```java
@Override
public void onMessageReceived(@NonNull RemoteMessage message) {
  Map<String, String> data = message.getData();
  if ("LOCATION_REQUEST".equals(data.get("kind"))) {
    OneTimeWorkRequest work =
        new OneTimeWorkRequest.Builder(LocationRequestWorker.class)
            .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
            .setInputData(
                new Data.Builder()
                    .putString(
                        LocationRequestWorker.KEY_LOCATION_REQUEST_ID,
                        data.get("locationRequestId"))
                    .build())
            .build();
    WorkManager.getInstance(this)
        .enqueueUniqueWork("location-request", ExistingWorkPolicy.REPLACE, work);
  } else if ("CONFIG_CHANGED".equals(data.get("kind"))) {
    GeofenceSyncWorker.enqueueNow(this);
  }
}
```

#### 2.4.6 Medidas frente a capas de fabricantes

| Medida | Detalle |
|---|---|
| Exclusión de optimización de batería | `ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` en el asistente de vinculación, con explicación. Permitido por la política de Google Play para apps cuya función principal depende de ello; se justifica en la declaración de la ficha. |
| Guía por fabricante (`OemBatteryGuide`) | Pantallas específicas de "Inicio automático" y "Sin restricciones" para Xiaomi, Oppo, Vivo, Huawei y Samsung, con enlace directo a la pantalla del sistema cuando existe. |
| Detección | El servidor mide `saferoute.verification.outcome` y `device.reporting_gap` por fabricante y modelo; un menor sin respuesta repetida genera `DEVICE_OFFLINE` y la app del tutor muestra la guía. |
| Autorreparación | `HeartbeatWorker` vuelve a registrar las geocercas si detecta que no existen (`GEOFENCE_NOT_AVAILABLE`, borrado de datos de Play Services). |

---

## 3. Especificación de interfaces y contratos

### 3.1 Convenciones comunes

Según el SDD §7.1:

- **Formato:** base `/api/v1`, JSON en `camelCase` y fechas ISO 8601 en UTC.
- **Errores:** `application/problem+json` con `code` y `correlationId`.
- **Correlación:** cabecera `X-Correlation-Id`, aceptada y devuelta.

**Contrato único.** Desde la v1.14 el contrato de todas las operaciones implementadas está solo en [`docs/api/openapi.yaml`](../api/openapi.yaml) (OpenAPI 3.1). Esta especificación ya no copia fragmentos YAML: los fragmentos anteriores de las §3.1 a §3.3 se consolidaron en ese archivo y sus diferencias con el código están en la §3.8. Se construye así:

| Pieza | Dónde | Qué garantiza |
|---|---|---|
| Esquemas y operaciones | springdoc los genera desde los controladores y los DTO de `saferoute-api` | El contrato describe lo que el código hace |
| Campos obligatorios de las respuestas | `ResponseSchemaRequirements`, desde la nulabilidad JSpecify de los DTO | `required` en cada esquema de respuesta; los demás campos pueden ser `null` |
| Respuesta de error común | `OpenApiConfiguration`: respuesta `default` con el esquema `Problem` en cada operación | Todo error sigue el RFC 9457 |
| Ejemplos | [`openapi/examples.json`](../../backend/saferoute-api/src/main/resources/openapi/examples.json), agregados por `OpenApiExamples`. Cubren la petición, la respuesta exitosa y los errores del catálogo, por `operationId`. | Un ejemplo de una operación, respuesta o cuerpo inexistente detiene la generación |
| Validez de los ejemplos | `OpenApiExamplesTest`, prueba unitaria sin Docker | Cada petición se deserializa en su DTO y pasa Bean Validation. Cada respuesta se deserializa completa en el tipo que devuelve la operación, con su código HTTP y sin nulos en campos obligatorios. Cada error coincide con el catálogo `Errors` (`type`, `title`, `status` y `detail`). Toda operación con cuerpo tiene ejemplo. |
| Copia versionada | `OpenApiDocumentTest` | Compara `openapi.yaml` con el documento generado; se regenera con `-Dopenapi.update=true` |

**Esquemas comunes en `openapi.yaml`:**

| Esquema | Uso |
|---|---|
| `Problem` | Error con `type`, `title`, `status`, `code`, `correlationId`, y `detail` y `errors[]` solo en validación |
| `AuthResponse`, `Guardian`, `AuthTokens` | Registro e inicio de sesión del tutor; `AuthTokens` también en `refreshTokens` y `refreshDeviceTokens` |
| `DevicePairingResponse`, `DeviceTokens` | Vinculación del dispositivo del menor |
| `DestinationRequest`, `DestinationResponse`, `ScheduleRequest`, `ScheduleResponse`, `SyncStatus` | Destinos y horarios |

### 3.2 Autenticación de tutor y vinculación del menor

El tutor tiene cuenta (registro e inicio de sesión). El menor **no** tiene cuenta ni contraseña: su "inicio de sesión" es la vinculación del dispositivo con un código generado por el tutor (RF-015), que emite credenciales del principal `device`.

| Operación | `operationId` | Éxito | Petición → respuesta | Errores del catálogo |
|---|---|---|---|---|
| `POST /api/v1/auth/register` | `registerGuardian` | `201` | `Register` → `AuthResponse` con `familyGroupId` del grupo creado e `isNewAccount: true` | `VAL-001`, `AUT-004`, `PRV-001` |
| `POST /api/v1/auth/login` | `loginGuardian` | `200` | `Login` → `AuthResponse` | `VAL-001`, `AUT-001` (no distingue si el correo existe), `AUT-005` |
| `POST /api/v1/auth/google` | `loginWithGoogle` | `200` | `Google` (`idToken`; `acceptedPrivacyNoticeVersion` obligatorio si la cuenta es nueva) → `AuthResponse` | `AUT-001`, `PRV-001` |
| `POST /api/v1/device/pair` | `pairDevice` | `200` | `PairDeviceRequest` → `DevicePairingResponse` | `VAL-001`, `DEV-001`, `DEV-003`, `DEV-004` |

Reglas que el esquema no expresa:

- **Formato del código de vinculación:** el `pairingCode` debe tener 6 dígitos, pero el DTO no lo restringe. El servicio responde `DEV-001` y cuenta el intento fallido para el límite de `DEV-003`; un `@Pattern` en el DTO respondería `VAL-001` sin contar el intento.
- **Sin caché:** las respuestas con tokens llevan `Cache-Control: no-store`.
- **Tras vincularse:** el dispositivo descarga su configuración con `GET /api/v1/device/geofences` y renueva sus tokens con `POST /api/v1/device/token/refresh`.
- **Vigencia del refresco del dispositivo:** `DeviceTokens` no incluye `refreshTokenExpiresAt` porque el token de refresco del dispositivo no vence mientras siga vinculado. La renovación sí lo devuelve, con un plazo técnico de 10 años (§3.8, C-09).

### 3.3 `POST /api/v1/family-groups/{familyGroupId}/destinations` — creación de geocerca

La geocerca pertenece a un grupo familiar; por eso la ruta incluye el grupo. Operación `createDestination`: `DestinationRequest` → `201` con `DestinationResponse` y cabecera `Location`.

- **Errores:** `VAL-001` (datos, menor ajeno o zona no IANA), `FAM-001`, `FAM-004`, `DST-002` (menor con 10 destinos activos) y `DST-003` (hora esperada fuera de la ventana).
- **Horarios en la respuesta:** cada horario lleva `scheduleId` y la próxima ventana en UTC (`nextWindowStartsAt`, `nextWindowEndsAt`), calculada con la zona del destino. Ambas son nulas si el destino está pausado.
- **Zona horaria:** `timeZoneId` solo acepta identificadores IANA (`America/Mexico_City`), no desfases fijos.
- **Valores por defecto:** el radio es 150 m y la tolerancia, 15 minutos.
- **Sincronización:** `syncStatus` indica por menor si su teléfono ya aplicó la versión `configVersion` (`pending` o `synced`).

### 3.4 `GET /api/v1/locations/history/{childId}` — historial de ubicaciones puntuales

> **Diseño pendiente (RF-046).** Esta operación no está implementada y no forma parte de `openapi.yaml`. El fragmento se conserva como especificación de diseño hasta que se implemente; entonces se retirará de aquí y su contrato pasará al archivo generado.

Devuelve las ubicaciones asociadas a **eventos** (llegada, salida, reingreso, no llegada) y a **consultas bajo demanda** de los últimos 30 días. No incluye las lecturas de verificación periódica ni reconstruye trayectos: SafeRoute no hace rastreo continuo (W-01, RNF-PRI-04). Cada consulta del historial queda registrada como acceso en el log de auditoría.

```yaml
  /locations/history/{childId}:
    get:
      tags: [locations]
      summary: List point locations linked to events and on-demand queries (max 30 days)
      operationId: getLocationHistory
      security: [{ bearerAuth: [] }]
      parameters:
        - { name: childId, in: path, required: true, schema: { type: string, format: uuid } }
        - { name: from, in: query, required: false, schema: { type: string, format: date-time }, description: "Default: now - 7 days. Cannot be earlier than now - 30 days" }
        - { name: to, in: query, required: false, schema: { type: string, format: date-time }, description: "Default: now" }
        - { name: source, in: query, required: false, schema: { type: string, enum: [event, on_demand] } }
        - { name: limit, in: query, required: false, schema: { type: integer, minimum: 1, maximum: 200, default: 50 } }
        - { name: cursor, in: query, required: false, schema: { type: string } }
      responses:
        "200":
          description: Location history page
          content:
            application/json:
              schema:
                type: object
                required: [childId, items]
                properties:
                  childId: { type: string, format: uuid }
                  from: { type: string, format: date-time }
                  to: { type: string, format: date-time }
                  items:
                    type: array
                    items: { $ref: "#/components/schemas/LocationPoint" }
                  nextCursor: { type: [string, "null"] }
        "400": { description: Range exceeds retention (VAL-001) }
        "403": { description: Not a guardian of the child (FAM-004) }
        "404": { description: Child not found (CHD-001) }
components:
  schemas:
    LocationPoint:
      type: object
      required: [locationSampleId, capturedAt, latitude, longitude, accuracyMeters, source]
      properties:
        locationSampleId: { type: string, format: uuid }
        capturedAt: { type: string, format: date-time }
        latitude: { type: number }
        longitude: { type: number }
        accuracyMeters: { type: number }
        source: { type: string, enum: [event, on_demand] }
        isMock: { type: boolean }
        eventType: { type: [string, "null"], enum: [ARRIVAL, LATE_ARRIVAL, DEPARTURE, RETURN, NO_ARRIVAL, LOCATION_QUERY, null] }
        safetyEventId: { type: [string, "null"], format: uuid }
        destinationId: { type: [string, "null"], format: uuid }
        destinationName: { type: [string, "null"] }
```

Petición:

```http
GET /api/v1/locations/history/0192f3a8-0c4d-7e5f-a061-728394a5b6c7?from=2026-10-21T00:00:00Z&to=2026-10-22T00:00:00Z&limit=50
Authorization: Bearer eyJhbGciOiJFUzI1NiIs...
```

Respuesta `200 OK`:

```json
{
  "childId": "0192f3a8-0c4d-7e5f-a061-728394a5b6c7",
  "from": "2026-10-21T00:00:00Z",
  "to": "2026-10-22T00:00:00Z",
  "items": [
    {
      "locationSampleId": "0192ee10-9a01-7b22-8c33-44d55e66f770",
      "capturedAt": "2026-10-21T19:04:31Z",
      "latitude": 19.374410,
      "longitude": -99.178012,
      "accuracyMeters": 14.0,
      "source": "event",
      "isMock": false,
      "eventType": "DEPARTURE",
      "safetyEventId": "0192ee10-9a7f-7c01-9d12-3e4f5a6b7c8d",
      "destinationId": "0192f3c1-2e3f-7a40-b152-6374859a0b1c",
      "destinationName": "Escuela"
    },
    {
      "locationSampleId": "0192ec41-3b02-7d44-8e55-66f778899aab",
      "capturedAt": "2026-10-21T13:21:44Z",
      "latitude": 19.371301,
      "longitude": -99.178390,
      "accuracyMeters": 18.5,
      "source": "event",
      "isMock": false,
      "eventType": "ARRIVAL",
      "safetyEventId": "0192ec41-3b9e-7f00-a111-2b3c4d5e6f70",
      "destinationId": "0192f3c1-2e3f-7a40-b152-6374859a0b1c",
      "destinationName": "Escuela"
    }
  ],
  "nextCursor": null
}
```

### 3.5 Protocolo WebSocket

> **Diseño pendiente (RF-045).** No está implementado. OpenAPI no describe canales WebSocket, así que este protocolo seguirá documentado aquí.

#### 3.5.1 Alcance

- **Solo la app del tutor** se conecta, y solo mientras está en primer plano. Al pasar a segundo plano cierra la conexión con `1000` y los avisos siguen llegando por FCM.
- La app del menor **no** usa WebSocket (§1.3.1).
- El canal es de conveniencia: todo lo que se emite por WebSocket también queda en la bandeja y el historial.

#### 3.5.2 Conexión y autenticación

```http
GET /ws/v1 HTTP/1.1
Host: api.saferoute.example
Upgrade: websocket
Connection: Upgrade
Sec-WebSocket-Version: 13
Sec-WebSocket-Key: dGhlIHNhbXBsZSBub25jZQ==
Sec-WebSocket-Protocol: saferoute.v1
Authorization: Bearer eyJhbGciOiJFUzI1NiIs...
X-App-Version: 1.0.0
```

- El JWT de acceso del tutor se envía en el encabezado `Authorization` del handshake (OkHttp lo permite); nunca en la URL, para que no quede en logs del proxy.
- Un JWT inválido rechaza el handshake con `401`. Un token de dispositivo (`scope = device`) se rechaza con `403`.
- Antes de que caduque el token (15 min), la app envía `auth:refresh` con el nuevo token. Si caduca sin renovarse, el servidor cierra con `4401`.
- Implementación: `TextWebSocketHandler` de Spring WebSocket en `saferoute-api`, sin STOMP; Caddy hace proxy de la ruta `/ws/v1` con *keep-alive*.

#### 3.5.3 Sobre de mensaje

Todos los mensajes son texto JSON UTF-8 con esta estructura:

```json
{
  "v": 1,
  "type": "geofence:status",
  "id": "0192f400-1111-7aaa-8bbb-ccccdddd0001",
  "ts": "2026-10-22T13:21:46.120Z",
  "replyTo": null,
  "data": { }
}
```

| Campo | Tipo | Descripción |
|---|---|---|
| `v` | integer | Versión del protocolo (`1`) |
| `type` | string | Tipo de evento `dominio:acción` |
| `id` | uuid | Identificador único del mensaje (UUID v7) |
| `ts` | date-time | Hora de emisión en UTC |
| `replyTo` | uuid \| null | `id` del mensaje del cliente al que responde |
| `data` | object | Carga útil según el tipo |

Esquema JSON del sobre:

```json
{
  "$schema": "https://json-schema.org/draft/2020-12/schema",
  "$id": "https://api.saferoute.example/schemas/ws/envelope.json",
  "type": "object",
  "required": ["v", "type", "id", "ts", "data"],
  "properties": {
    "v": { "const": 1 },
    "type": { "type": "string", "pattern": "^[a-z]+:[a-z_]+$" },
    "id": { "type": "string", "format": "uuid" },
    "ts": { "type": "string", "format": "date-time" },
    "replyTo": { "type": ["string", "null"], "format": "uuid" },
    "data": { "type": "object" }
  },
  "additionalProperties": false
}
```

#### 3.5.4 Eventos del cliente al servidor

| Tipo | Propósito | `data` | Respuesta |
|---|---|---|---|
| `connection:ping` | Latido de aplicación cada 25 s | `{}` | `connection:pong` |
| `child:subscribe` | Recibir eventos de uno o varios menores | `{ "childIds": ["uuid"] }` | `child:subscribed` |
| `child:unsubscribe` | Dejar de recibirlos | `{ "childIds": ["uuid"] }` | `child:unsubscribed` |
| `location:request` | Pedir la ubicación actual (equivale a `POST /children/{id}/location-requests`, RF-050) | `{ "childId": "uuid" }` | `location:requested`, y después `location:ping` |
| `sync:request` | Recuperar eventos perdidos tras una reconexión | `{ "since": "<cursor>" }` | `sync:events` |
| `auth:refresh` | Renovar el token de acceso de la conexión | `{ "accessToken": "jwt" }` | `auth:refreshed` |

Ejemplos:

```json
{ "v": 1, "type": "child:subscribe", "id": "0192f401-0001-7000-8000-000000000001", "ts": "2026-10-22T13:20:00.000Z",
  "data": { "childIds": ["0192f3a8-0c4d-7e5f-a061-728394a5b6c7"] } }
```

```json
{ "v": 1, "type": "location:request", "id": "0192f401-0002-7000-8000-000000000002", "ts": "2026-10-22T13:42:00.000Z",
  "data": { "childId": "0192f3a8-0c4d-7e5f-a061-728394a5b6c7" } }
```

```json
{ "v": 1, "type": "sync:request", "id": "0192f401-0003-7000-8000-000000000003", "ts": "2026-10-22T13:50:02.000Z",
  "data": { "since": "c_0192ec41-3b9e-7f00-a111-2b3c4d5e6f70" } }
```

#### 3.5.5 Eventos del servidor al cliente

| Tipo | Cuándo | Relación con el dominio |
|---|---|---|
| `connection:ready` | Tras el handshake | — |
| `connection:pong` | Respuesta al latido | — |
| `child:subscribed` / `child:unsubscribed` | Confirmación de suscripción | Valida la pertenencia del tutor al grupo de cada menor |
| `geofence:status` | Cambio de estado de una sesión de vigilancia | Transiciones de `watch_session` (SDD §4.5) |
| `location:ping` | Llega una ubicación del menor solicitada por un tutor o asociada a un evento | `location_sample` con `source` `on_demand` o `event` |
| `location:requested` | Solicitud de ubicación aceptada | `location_request` creada |
| `alert:arrival` | Llegada o llegada tardía | `safety_event` `ARRIVAL`, `LATE_ARRIVAL`, `RETURN` |
| `alert:movement_detected` | Salida del destino tras la llegada | `safety_event` `DEPARTURE` |
| `alert:no_arrival` | El menor no llegó a tiempo | `safety_event` `NO_ARRIVAL` |
| `alert:device` | Estado del dispositivo | `PERMISSION_REVOKED`, `DEVICE_OFFLINE`, `DEVICE_RECONNECTED`, `BATTERY_LOW` |
| `sync:events` | Respuesta a `sync:request` | Eventos de seguridad posteriores al cursor |
| `auth:refreshed` | Token renovado | — |
| `error` | Mensaje inválido o no autorizado | Códigos del catálogo |

Las lecturas de la verificación periódica **no** generan `location:ping`: solo actualizan el estado si provocan una transición (`geofence:status`). Es la misma regla de privacidad que en el historial (RF-046).

**`connection:ready`**

```json
{
  "v": 1, "type": "connection:ready", "id": "0192f400-0000-7aaa-8bbb-000000000001",
  "ts": "2026-10-22T13:20:00.050Z", "replyTo": null,
  "data": {
    "connectionId": "0192f400-0000-7aaa-8bbb-00000000c0de",
    "guardianId": "0192f3a0-6b1c-7d2e-9f40-1a2b3c4d5e6f",
    "heartbeatIntervalSeconds": 25,
    "idleTimeoutSeconds": 60,
    "serverTime": "2026-10-22T13:20:00.050Z"
  }
}
```

**`geofence:status`**

```json
{
  "v": 1, "type": "geofence:status", "id": "0192f400-1111-7aaa-8bbb-ccccdddd0001",
  "ts": "2026-10-22T13:21:46.120Z", "replyTo": null,
  "data": {
    "childId": "0192f3a8-0c4d-7e5f-a061-728394a5b6c7",
    "watchSessionId": "0192f3d0-5a6b-7c8d-9e0f-102132435465",
    "destinationId": "0192f3c1-2e3f-7a40-b152-6374859a0b1c",
    "previousStatus": "awaiting",
    "status": "present",
    "changedAt": "2026-10-22T13:21:44Z",
    "cause": "geofence_dwell",
    "windowEndsAt": "2026-10-22T20:00:00Z",
    "cursor": "c_0192f3d0-77aa-7bbb-8ccc-ddddeeee0001"
  }
}
```

| Campo | Valores |
|---|---|
| `status`, `previousStatus` | `scheduled`, `awaiting`, `overdue`, `present`, `away`, `closed`, `cancelled` |
| `cause` | `window_opened`, `geofence_dwell`, `geofence_exit`, `verification`, `arrival_deadline`, `window_closed`, `destination_changed` |

**`location:ping`**

```json
{
  "v": 1, "type": "location:ping", "id": "0192f400-2222-7aaa-8bbb-ccccdddd0002",
  "ts": "2026-10-22T13:42:09.310Z", "replyTo": "0192f401-0002-7000-8000-000000000002",
  "data": {
    "childId": "0192f3a8-0c4d-7e5f-a061-728394a5b6c7",
    "locationRequestId": "0192f402-aaaa-7bbb-8ccc-dddd00000001",
    "locationSampleId": "0192f402-bbbb-7ccc-8ddd-eeee00000001",
    "source": "on_demand",
    "latitude": 19.371190,
    "longitude": -99.178501,
    "accuracyMeters": 12.0,
    "capturedAt": "2026-10-22T13:42:07Z",
    "isMock": false,
    "isFresh": true,
    "insideDestinationId": "0192f3c1-2e3f-7a40-b152-6374859a0b1c"
  }
}
```

**`alert:movement_detected`**

```json
{
  "v": 1, "type": "alert:movement_detected", "id": "0192f400-3333-7aaa-8bbb-ccccdddd0003",
  "ts": "2026-10-22T17:04:33.020Z", "replyTo": null,
  "data": {
    "safetyEventId": "0192ee10-9a7f-7c01-9d12-3e4f5a6b7c8d",
    "eventType": "DEPARTURE",
    "priority": "high",
    "childId": "0192f3a8-0c4d-7e5f-a061-728394a5b6c7",
    "watchSessionId": "0192f3d0-5a6b-7c8d-9e0f-102132435465",
    "destinationId": "0192f3c1-2e3f-7a40-b152-6374859a0b1c",
    "occurredAt": "2026-10-22T17:04:31Z",
    "detectedBy": "geofence_exit",
    "location": {
      "latitude": 19.374410,
      "longitude": -99.178012,
      "accuracyMeters": 14.0,
      "isMock": false
    },
    "cursor": "c_0192ee10-9a7f-7c01-9d12-3e4f5a6b7c8d"
  }
}
```

`detectedBy` vale `geofence_exit` (geocerca del dispositivo) o `verification` (ciclo de 20 min, SDD §9).

**`alert:arrival`**, **`alert:no_arrival`** y **`alert:device`** usan la misma forma que `alert:movement_detected`, con `eventType` según la tabla anterior. En `alert:no_arrival`, `location` es la última ubicación conocida y se agrega `lastSeenAt`; en `alert:device` se agregan `batteryLevel` o `locationPermission` cuando aplican, y `location` es `null`.

**`sync:events`**

```json
{
  "v": 1, "type": "sync:events", "id": "0192f400-4444-7aaa-8bbb-ccccdddd0004",
  "ts": "2026-10-22T13:50:02.200Z", "replyTo": "0192f401-0003-7000-8000-000000000003",
  "data": {
    "events": [
      { "type": "alert:arrival", "data": { "safetyEventId": "0192f3d0-77aa-7bbb-8ccc-ddddeeee0001", "eventType": "ARRIVAL", "childId": "0192f3a8-0c4d-7e5f-a061-728394a5b6c7", "occurredAt": "2026-10-22T13:21:44Z", "cursor": "c_0192f3d0-77aa-7bbb-8ccc-ddddeeee0001" } }
    ],
    "nextCursor": "c_0192f3d0-77aa-7bbb-8ccc-ddddeeee0001",
    "hasMore": false
  }
}
```

**`error`**

```json
{
  "v": 1, "type": "error", "id": "0192f400-5555-7aaa-8bbb-ccccdddd0005",
  "ts": "2026-10-22T13:20:01.000Z", "replyTo": "0192f401-0001-7000-8000-000000000001",
  "data": {
    "code": "FAM-004",
    "title": "Not a guardian of the child",
    "correlationId": "1f2e3d4c-5b6a-4978-8a9b-0c1d2e3f4a5b"
  }
}
```

#### 3.5.6 Reconexión y entrega

- El cursor (`c_<safetyEventId>`) es el identificador UUID v7 del último evento recibido; por ser ordenable en el tiempo, `sync:request` devuelve los eventos con identificador mayor, en orden, en páginas de 100.
- Reconexión con espera exponencial y variación aleatoria: 1, 2, 4, 8, 16 y 30 s como máximo.
- Tras reconectar, la app envía `child:subscribe` y `sync:request` con su último cursor.
- La entrega es "al menos una vez": la app descarta duplicados por `safetyEventId`.
- Con más de 24 h sin conexión, la app no usa `sync:request` y recarga el historial por REST.

#### 3.5.7 Códigos de cierre

| Código | Significado |
|---|---|
| `1000` | Cierre normal (app a segundo plano, cierre de sesión) |
| `1001` | El servidor se apaga (despliegue); el cliente reconecta |
| `1012` | Reinicio del servicio; el cliente reconecta |
| `4400` | Mensaje inválido (no cumple el esquema) |
| `4401` | Token caducado o inválido; el cliente renueva y reconecta |
| `4403` | Acceso revocado (tutor eliminado del grupo) |
| `4408` | Sin latido en 60 s |
| `4429` | Límite de mensajes superado (más de 30 por minuto) |

#### 3.5.8 Distribución entre instancias

```mermaid
sequenceDiagram
    participant W as saferoute-worker
    participant DB as PostgreSQL
    participant A1 as saferoute-api #1
    participant A2 as saferoute-api #2
    participant T as App Tutor (conectada a #2)

    W->>DB: COMMIT safety_event DEPARTURE
    W->>DB: NOTIFY saferoute_realtime, '{"kind":"safety_event","familyGroupId":"…","childId":"…","refId":"…"}'
    DB-->>A1: Notificación (sin suscriptores de ese menor → ignora)
    DB-->>A2: Notificación
    A2->>DB: Carga safety_event por refId
    A2->>T: alert:movement_detected
```

El `NOTIFY` se emite dentro de la misma transacción que el evento, así que solo se entrega si la transacción se confirma. Si una instancia pierde la conexión `LISTEN`, la reabre y los clientes recuperan lo perdido con `sync:request`.

### 3.6 `POST /api/v1/crash-reports` — reportes de fallos

> **Diseño pendiente.** El endpoint no existe en el API y no forma parte de `openapi.yaml` (§3.8, C-13).

Recibe los informes que ACRA envía desde la app (RNF-FIA-05; SDD §13.2), en lugar de usar un servicio de terceros.

| Aspecto | Especificación |
|---|---|
| Autenticación | Opcional: si la app tiene sesión envía su JWT (tutor o dispositivo); si no, se acepta sin autenticar. |
| Límite | 10 informes por dispositivo e IP cada hora (Bucket4j); el exceso responde `429`. |
| Contenido | Versión de la app, versión de Android, fabricante, modelo, traza de pila y estado de la app. ACRA se configura para **no** enviar registros del sistema, datos de entrada del usuario ni identificadores del dispositivo. |
| Tamaño máximo | 256 KB. |
| Respuesta | `202 Accepted` sin cuerpo. |
| Almacenamiento | Se registran en el log estructurado (Loki) con el `correlationId`; no se guardan en la base. |
| Métrica | `saferoute.crash_reports` por versión de app, para calcular las sesiones sin fallos (RNF-FIA-05). |

### 3.7 Historial, panel y estadísticas

Contrato completo en [`docs/api/openapi.yaml`](../api/openapi.yaml) (operaciones `listGroupEvents`, `listChildEvents`, `getDashboard` y `getStatistics`); diseño en SDD §7.7.

| Aspecto | Especificación |
|---|---|
| Rutas | `GET /api/v1/family-groups/{familyGroupId}/events`, `GET /api/v1/children/{childId}/events`, `GET /api/v1/family-groups/{familyGroupId}/dashboard`, `GET /api/v1/family-groups/{familyGroupId}/statistics` |
| Autorización | Tutor activo del grupo (`FAM-001` si no existe, `FAM-004` si no es miembro); un `childId` de otro grupo responde `404` con `CHD-001`. |
| Filtros del historial | `childId`, `destinationId`, `type` repetible (`ARRIVAL`, `LATE_ARRIVAL`, `DEPARTURE`, `RETURN`, `NO_ARRIVAL`, `PERMISSION_REVOKED`, `DEVICE_OFFLINE`, `DEVICE_RECONNECTED`, `BATTERY_LOW`, `LOCATION_QUERY`), `from` inclusivo y `to` exclusivo en ISO 8601. |
| Orden y paginación | `sort=desc` (por defecto) o `asc`; `limit` de 1 a 100 (50 por defecto); `cursor` opaco devuelto en `nextCursor`, nulo en la última página. |
| Retención | Un `from` anterior a 30 días se recorta y responde `isRangeTruncated: true`; `availableFrom` indica el inicio de la retención. |
| Zona horaria | `timeZone` IANA (UTC por defecto) define "hoy" en el panel y los límites de día, semana ISO y mes de las estadísticas; un desfase como `-06:00` responde `VAL-001`. |
| Estadísticas | `period=day\|week\|month` (`day` por defecto); todos los periodos desde `availableFrom` aparecen, con ceros si no hubo eventos. |
| Datos personales | El historial no lleva nombres ni coordenadas; el panel solo el nombre visible del menor, que el tutor ya conoce (RNF-PRI-07). |
| Errores | `400` con `VAL-001` por `sort`, `limit`, `type`, fechas, cursor, `period` o `timeZone` inválidos. |


### 3.8 Auditoría del contrato OpenAPI (v1.14)

Se compararon los fragmentos que tenían las §3.1 a §3.3 hasta la v1.13 con el documento que genera el código y con los controladores y DTO.

**Resultado de la consolidación:**

- **Ejemplos:** `openapi.yaml` tiene ejemplos para las 40 operaciones con cuerpo: 23 peticiones, 35 respuestas exitosas y 19 errores de 17 códigos del catálogo.
- **Operaciones sin ejemplo:** las 10 restantes de las 50 no tienen cuerpo de petición ni de respuesta (`204` y `202` sin contenido).
- **Origen de los ejemplos:** son los de los fragmentos anteriores, ajustados al código, más los nuevos de las demás operaciones.

**Corregido en el código y en el contrato:**

| # | Discrepancia | Corrección |
|---|---|---|
| C-01 | El registro responde `201`, pero el contrato publicaba `200`: springdoc no infiere el código de un `ResponseEntity`. | `@ResponseStatus(HttpStatus.CREATED)` en `AuthController.register`. El comportamiento no cambia. |
| C-02 | Las respuestas exitosas se publicaban como `*/*`, porque los controladores no declaran `produces`. | `springdoc.default-produces-media-type: application/json` en `application.yml`. |
| C-03 | El contrato generado solo tenía ejemplos en `Problem`. | `OpenApiExamples` con `openapi/examples.json`, validados por `OpenApiExamplesTest`. |
| C-10 | En `DestinationRequest.icon`, `ScheduleRequest.recurrenceType`, `DestinationStatusRequest.status` y `HeartbeatRequest.locationPermission`, el `@Pattern` se publicaba como `pattern` sin anclas (`school\|home\|…`). En JSON Schema eso admite valores que el API rechaza, como `schoolbus`. | v1.15: `@Schema(allowableValues = …)` en esos campos publica un `enum`. La validación del servidor no cambia. |
| C-11 | Los esquemas de respuesta no marcaban `required`: todo campo parecía opcional. | v1.15: `ResponseSchemaRequirements` marca como obligatorios los componentes de los records de respuesta que no son `@Nullable` (JSpecify). Un campo fuera de `required` puede venir `null`. Los esquemas de petición conservan el `required` de Bean Validation. Lo prueba `ResponseSchemaRequirementsTest`. |

**Diferencias de los fragmentos anteriores frente al código; el código es el vigente:**

| # | Fragmento anterior | Contrato generado |
|---|---|---|
| C-04 | Esquemas `TokenPair`, `Destination` (que extendía la petición) y `Schedule` | `AuthTokens` (agrega `refreshTokenExpiresAt`), `DeviceTokens`, `DestinationResponse` y `ScheduleRequest` y `ScheduleResponse`, este último con `scheduleId` y la próxima ventana |
| C-05 | `AuthResponse` sin `isNewAccount`; el login sin `familyGroupId` | Ambos campos existen en las dos respuestas |
| C-06 | Servidores con `/api/v1` en la URL y rutas relativas (`/auth/register`) | Servidores sin prefijo y rutas completas (`/api/v1/auth/register`) |
| C-07 | Respuestas de error explícitas por estado (`400`, `401`, `409`, `422`, `429`) | Una respuesta `default` con `Problem`. Los códigos posibles están en la descripción de cada operación y los ejemplos de error, nombrados por código, en `application/problem+json`. |
| C-08 | `Problem.correlationId` con `format: uuid` | Texto: el API acepta el `X-Correlation-Id` del cliente si tiene un formato seguro, aunque no sea UUID |
| C-09 | El token de refresco del dispositivo no vence | `pairDevice` no devuelve `refreshTokenExpiresAt`, pero `refreshDeviceTokens` reutiliza `AuthTokens` y devuelve uno a 10 años. `[PENDIENTE DE CONFIRMAR]`: unificar en `DeviceTokens` cambiaría el contrato de la app. |

**Pendientes (requieren una decisión, porque cambiarían el comportamiento):**

| # | Discrepancia | Propuesta |
|---|---|---|
| C-12 | El SDD §7.1 exige `Idempotency-Key` en los `POST` de creación y `X-App-Version` con `426`/`VAL-002`. El código no implementa ninguno de los dos, y el PRD no los pide (la idempotencia de RF-037 se cumple con el `eventId` del dispositivo). | `[PENDIENTE DE CONFIRMAR]`: implementarlos o retirarlos del SDD. |
| C-13 | Las §3.4 (RF-046), §3.5 (RF-045, WebSocket) y §3.6 (`crash-reports`) describen operaciones que no existen. La app tampoco llama a `crash-reports`. | Se conservan como diseño, marcadas como pendientes; no pueden estar en `openapi.yaml`, que se genera desde el código. |

---

## 4. Modelo de datos detallado

### 4.1 Correspondencia con la solicitud

| Entidad solicitada | Implementación en PostgreSQL | Motivo |
|---|---|---|
| `User` con roles `TUTOR`, `CHILD` | `guardian` (rol TUTOR), `child` + `device` (rol CHILD) | El tutor tiene credenciales y el menor no; separar las tablas evita columnas nulas y aplicar por error políticas de un rol al otro. El rol viaja como `scope` del JWT (`guardian` o `device`). |
| `Destination` con índice `2dsphere` | `destination` + `destination_schedule` + `destination_child` | Sin índice espacial (§4.4). |
| `LocationLog` con índice TTL | `location_sample`, particionada por mes | Purga por partición (§4.5). |
| `Alert` | `safety_event` (+ `cat_event_type`, `notification`) | Llegadas, salidas ("movimiento indebido"), no llegadas y alertas de dispositivo. |

Convenciones (SDD §6.1): `snake_case` singular, `uuid` como clave, `created_at`, `updated_at`, `is_active` en toda tabla, restricciones con nombre. Los identificadores son **UUID v7 generados en la aplicación** (`java-uuid-generator`), con `uuidv7()` como valor por defecto de respaldo en la base.

### 4.2 Migraciones Flyway

El DDL vigente vive en las migraciones del módulo de infraestructura y **no se duplica en este documento**: `backend/saferoute-infrastructure/src/main/resources/db/migration/`. Mantener dos copias del esquema garantiza que diverjan.

| Archivo | Contenido |
|---|---|
| `V0_1__scheduled_tasks.sql` | Tabla de la cola de tareas de db-scheduler, con el esquema que define la librería. |
| `V1__initial_schema.sql` | 27 tablas con columnas, tipos, nulabilidad, valores por defecto, claves primarias y comentarios; particiones iniciales de `device_event` y `location_sample` (mes en curso y dos siguientes, límites en UTC). |
| `V2__indexes.sql` | Un índice por cada clave foránea (PostgreSQL no los crea) e índices de las consultas principales, parciales cuando la consulta mira un subconjunto (pendientes, activos). |
| `V3__constraints.sql` | Claves foráneas con su política de borrado, restricciones de unicidad (incluidas dos únicas parciales) y de verificación, todas con nombre explícito. |
| `V4__audit.sql` | Mantenimiento de `updated_at` por disparador en todas las tablas y registro de auditoría `audit_log` de solo inserción. |
| `V5__refresh_token_authenticated_at.sql` | `refresh_token.authenticated_at`: último inicio de sesión con credenciales, que se conserva al rotar (RF-006). |
| `V6__pairing_code_active_hash.sql` | Sustituye la única `uq_pairing_code_code_hash` por el índice único parcial `uq_pairing_code_code_hash_active` (activo y sin canjear). |
| `V7__geofence_config_version.sql` | `child.geofence_config_version` y `destination_child.config_version`, con sus dos `ck_` (RF-027). |
| `V8__partition_maintenance.sql` | Función `ensure_monthly_partitions` que la tarea `partition-maintenance` llama a diario. |
| `R__cat_event_type.sql` | Catálogo de tipos de evento, identificado por `code`; repetible. |

Resultado de `V0_1` a `V8` sobre PostgreSQL 18.6: 29 tablas (27 de V1, `audit_log` de V4 y `scheduled_tasks` de V0_1), 6 particiones iniciales, 44 claves foráneas (todas con índice), 15 restricciones únicas más 3 índices únicos parciales, 60 restricciones de verificación, 54 índices y 28 disparadores. La prueba `FlywayMigrationsTest` aplica las migraciones en un contenedor y verifica las reglas principales.

Decisiones del modelo físico:

| Decisión | Motivo |
|---|---|
| Clave primaria `(device_event_id, occurred_at)` en `device_event`. | En una tabla particionada la clave debe incluir la columna de partición. `occurred_at` es la hora que reporta el dispositivo y no cambia entre reintentos, así que la clave sigue deduplicando (RF-037). La hora corregida por desfase de reloj va en `effective_occurred_at` (SDD §8.2). |
| Política de borrado de las claves foráneas: `CASCADE` dentro del agregado del grupo o del menor, `SET NULL` en referencias opcionales y `NO ACTION` para proteger historial. | `data-erasure` elimina un grupo o un menor con un solo `DELETE` (RF-063). Un horario con sesiones no se puede borrar suelto: se desactiva (`fk_watch_session_destination_schedule_destination_schedule_id`). |
| Un solo tutor principal activo por grupo (`uq_family_membership_family_group_id_owner`) y un solo dispositivo activo por menor (`uq_device_child_id_active`). | Índices únicos parciales: la unicidad solo aplica a las filas activas. |
| `audit_log` sin claves foráneas, de solo inserción, retención de 12 meses. | Debe sobrevivir al borrado de los datos que referencia; solo guarda identificadores seudónimos y nunca nombres, correos ni coordenadas. Un disparador impide `UPDATE` y el borrado de registros con menos de 12 meses. |
| `updated_at` mantenido por disparador además de JPA. | Garantiza el campo de control también en scripts y correcciones manuales. Es una regla técnica, no de negocio. |

### 4.3 Entidades JPA

Las entidades JPA viven en `saferoute-infrastructure/.../persistence/entity` y cada repositorio las mapea a mano a las entidades de dominio con `Agregado.rehydrate(...)` (SDD §4.2). Desde la v1.14 esta sección describe el código real; los fragmentos anteriores (`AuditedEntity`, `PersistableEnum`, asociaciones `@OneToMany` y `@ManyToOne`, y las clases `LocationSampleEntity`, `SafetyEventEntity` y `CatEventTypeEntity`) nunca existieron en el código y se retiraron (§4.6.1, D-09).

**Convenciones del mapeo:**

- **Claves foráneas:** son columnas `UUID` sin asociaciones JPA. Cada agregado se carga con su repositorio y no hay carga perezosa entre agregados.
- **Valores enumerados:** son `String` en minúsculas y los convierte el repositorio, sin `AttributeConverter`.
- **Control de concurrencia:** `@Version` en `DestinationEntity` y `WatchSessionEntity`, las tablas con transiciones de estado.
- **Campos de control:** la entidad no mapea `created_at` ni `updated_at`; los llenan el valor por defecto y el disparador de V4. La excepción es `FamilyMembershipEntity.created_at`, que el API muestra como `joinedAt`.
- **SQL nativo:** las tablas particionadas o de escritura masiva se acceden así, sin entidad.

| Tabla | Entidad JPA | Repositorio | Columnas sin mapear |
|---|---|---|---|
| `guardian`, `consent`, `privacy_notice` | `GuardianEntity`, `ConsentEntity`, `PrivacyNoticeEntity` | `JpaGuardianRepository`, `JpaPrivacyNoticeRepository` (con `CachedPrivacyNotices`) | — |
| `external_login` | `ExternalLoginEntity` | `JpaExternalLoginRepository` | — |
| `account_token` | `AccountTokenEntity` | `JpaAccountTokenStore` | — |
| `refresh_token` | `RefreshTokenEntity` | `JpaRefreshTokenStore` | — |
| `family_group`, `family_membership`, `invitation` | `FamilyGroupEntity`, `FamilyMembershipEntity`, `InvitationEntity` | `JpaFamilyGroupRepository` | — |
| `child`, `pairing_code` | `ChildEntity`, `PairingCodeEntity` | `JpaChildRepository` | `child.geofence_config_version` (la escribe `JpaGeofenceSyncStore`) |
| `device` | `DeviceEntity` | `JpaDeviceRepository` | — |
| `destination`, `destination_schedule`, `destination_child` | `DestinationEntity`, `DestinationScheduleEntity`, `DestinationChildEntity` | `JpaDestinationRepository` | `destination_child.config_version` (la escribe `JpaGeofenceSyncStore`) |
| `watch_session` | `WatchSessionEntity` | `JpaWatchSessionRepository` | — |
| `notification` | `NotificationEntity` | `JpaNotificationRepository` | — |
| `safety_event`, `cat_event_type` | — | `JpaSafetyEventRepository` y `JpaSafetyEventQueries` (SQL nativo) | — |
| `device_event`, `location_sample` | — | `JpaDeviceEventStore` y `JpaLocationSampleStore` (SQL nativo, tablas particionadas) | — |
| `location_request` | — | `JpaLocationRequestStore` (SQL nativo) | — |
| `guardian_push_token` | — | `JpaPushTokenRepository` (SQL nativo) | — |
| `notification_preference` | — | `JpaNotificationPreferenceRepository` (SQL nativo) | — |
| `scheduled_tasks` | — | db-scheduler (`DbScheduler*TaskScheduler`) | — |
| `safety_event_daily_stat`, `data_export`, `failed_task`, `audit_log` | — | Sin código que las use (D-10) | — |

### 4.4 Índice espacial: por qué no hace falta

El índice `2dsphere` de MongoDB sirve para consultas de cercanía ("destinos a menos de X metros"). SafeRoute no las necesita:

| Operación | Cómo se resuelve | Índice |
|---|---|---|
| ¿El menor está en su destino? | Se carga el destino por `destination_id` (≤ 10 por menor) y se aplica Haversine en Java (§1.4) | `pk_destination`, `ix_destination_child_child_id` |
| Geocercas de un dispositivo | Destinos activos del menor | `ix_destination_child_child_id` |
| Historial de ubicaciones de un menor | Rango de tiempo por menor | `ix_location_sample_child_id_captured_at` |

Si en el futuro se necesitara una consulta espacial (p. ej., sugerir destinos ya registrados cerca de un punto), se agregaría la extensión PostGIS (GPL-2.0, usada como servicio sin modificar, permitida por el SDD §14.1) con una columna `geography(Point, 4326)` y un índice GiST:

```sql
CREATE EXTENSION IF NOT EXISTS postgis;
ALTER TABLE destination ADD COLUMN location geography(Point, 4326)
    GENERATED ALWAYS AS (ST_SetSRID(ST_MakePoint(longitude::float8, latitude::float8), 4326)::geography) STORED;
CREATE INDEX ix_destination_location ON destination USING gist (location);
```

No se incluye en el MVP (KISS).

### 4.5 Purga automática (equivalente al índice TTL)

| Mecanismo MongoDB | Equivalente SafeRoute |
|---|---|
| Índice TTL (`expireAfterSeconds`) que borra documento a documento cada 60 s | Tarea `retention-purge` (diaria, 03:00 UTC) que hace `DETACH PARTITION ... CONCURRENTLY` y `DROP TABLE` de las particiones mensuales completamente vencidas |
| — | Tarea `partition-maintenance` (diaria) que crea las particiones de los dos meses siguientes |
| — | Para los días de la partición en curso que superan los 30 días, `DELETE` por lotes de 5 000 filas con `captured_at < now() - interval '30 days'` |
| — | Eventos de seguridad, notificaciones, solicitudes de ubicación y sesiones cerradas de más de 30 días: se suman por día y tipo a `safety_event_daily_stat` y se eliminan (PRD F-10, RNF-PRI-03) |

Ventajas sobre un TTL documento a documento: el borrado de una partición es instantáneo, no fragmenta los índices ni genera carga de escritura, y la retención se garantiza a nivel de día.

El historial que ve el tutor cubre los mismos 30 días que las ubicaciones. Más allá de ese plazo solo queda el agregado anónimo, que alimenta las métricas de producto (PRD §10) sin identificar a ningún menor.

```sql
-- Ejecutado por retention-purge para cada partición cuyo límite superior es anterior a now() - 30 días.
ALTER TABLE location_sample DETACH PARTITION location_sample_2026_08 CONCURRENTLY;
DROP TABLE location_sample_2026_08;

-- Recorte de la partición más antigua que sigue adjunta.
DELETE FROM location_sample
 WHERE ctid IN (
     SELECT ctid FROM location_sample
      WHERE captured_at < now() - interval '30 days'
      LIMIT 5000);

-- Eventos de más de 30 días: primero se agregan, después se eliminan, en la misma transacción.
INSERT INTO safety_event_daily_stat (stat_date, event_type_id, event_count)
SELECT (occurred_at AT TIME ZONE 'UTC')::date, event_type_id, count(*)
  FROM safety_event
 WHERE occurred_at < now() - interval '30 days'
 GROUP BY 1, 2
ON CONFLICT (stat_date, event_type_id) DO UPDATE
   SET event_count = safety_event_daily_stat.event_count + EXCLUDED.event_count,
       updated_at = now();

-- Las notificaciones se eliminan en cascada con su evento.
DELETE FROM safety_event WHERE occurred_at < now() - interval '30 days';

DELETE FROM location_request WHERE created_at < now() - interval '30 days';

DELETE FROM watch_session
 WHERE window_ends_at < now() - interval '30 days'
   AND status IN ('closed', 'cancelled');
```

En operación, cada `DELETE` se ejecuta por lotes de 5 000 filas, con el agregado del mismo lote en la misma transacción, para no bloquear tablas.

### 4.6 Diagrama entidad-relación

Diagrama único del modelo: sustituye los dos diagramas parciales que tenían esta sección y el SDD §6.2 (v1.14). Está tomado del esquema efectivo de las migraciones `V0_1` a `V8` y de las entidades JPA, no de documentos anteriores. Cubre las 29 tablas.

**Cómo leerlo:**

- **Atributos:** se muestran la clave primaria (`PK`), las claves foráneas (`FK`), las columnas con restricción única (`UK`) y las que usan las reglas del MVP. Los campos de control `created_at`, `updated_at` e `is_active` están en todas las tablas salvo `scheduled_tasks` y se omiten.
- **Línea continua:** clave foránea declarada en `V3__constraints.sql`. El lado del padre es `||` si la columna es `NOT NULL` y `|o` si admite nulos.
- **Línea punteada:** referencia lógica sin clave foránea. Son cuatro casos:
  - `safety_event.location_sample_id`: la clave de `location_sample` incluye `captured_at` por la partición.
  - `refresh_token.principal_id`: referencia polimórfica a un tutor o a un dispositivo.
  - `scheduled_tasks.task_instance`: identificador de la tarea de db-scheduler.
  - `failed_task`: copia de la tarea que agotó sus reintentos.
- **Tipos:** `numeric` es `numeric(9,6)` en coordenadas y `numeric(7,1)` en precisión. `smallint_array` es `smallint[]`.

**Flujo de referencia del MVP:** el núcleo es un tutor, un menor, su dispositivo y un destino con horario. Recorre `guardian` → `family_membership` → `family_group` → `child` → `device`, luego `destination_child` → `destination` → `destination_schedule` → `watch_session` → `safety_event` → `notification`, con la cola en `scheduled_tasks`.

```mermaid
erDiagram
    %% ── Cuenta del tutor ──────────────────────────────────────────────
    guardian {
        uuid guardian_id PK
        varchar email UK
        varchar password_hash "nulo si solo usa Google"
        varchar display_name
        varchar phone_number
        boolean is_email_verified
        timestamptz deletion_requested_at
    }
    external_login {
        uuid external_login_id PK
        uuid guardian_id FK
        varchar provider UK "uq con subject"
        varchar subject UK
    }
    account_token {
        uuid account_token_id PK
        uuid guardian_id FK
        varchar purpose
        varchar token_hash UK
        timestamptz expires_at
        timestamptz used_at
    }
    refresh_token {
        uuid refresh_token_id PK
        varchar principal_type "guardian o device"
        uuid principal_id "sin FK: tutor o dispositivo"
        varchar token_hash UK
        uuid family_id "familia de rotación"
        uuid replaced_by_token_id FK
        timestamptz authenticated_at
        timestamptz expires_at
        timestamptz revoked_at
    }
    privacy_notice {
        uuid privacy_notice_id PK
        varchar version UK
        timestamptz published_at
        varchar url
    }
    consent {
        uuid consent_id PK
        uuid guardian_id FK
        uuid privacy_notice_id FK
        varchar scope "terms, child_location"
        timestamptz granted_at
        timestamptz revoked_at
    }
    guardian_push_token {
        uuid guardian_push_token_id PK
        uuid guardian_id FK
        varchar token UK
        timestamptz invalidated_at
    }

    %% ── Grupo familiar ─────────────────────────────────────────────────
    family_group {
        uuid family_group_id PK
        varchar name
        uuid owner_guardian_id FK
    }
    family_membership {
        uuid family_membership_id PK
        uuid family_group_id FK "uq con guardian_id"
        uuid guardian_id FK
        varchar role "owner, member; un owner activo"
    }
    invitation {
        uuid invitation_id PK
        uuid family_group_id FK
        uuid invited_by_guardian_id FK
        uuid accepted_by_guardian_id FK
        varchar token_hash UK
        timestamptz expires_at
        timestamptz accepted_at
    }
    data_export {
        uuid data_export_id PK
        uuid family_group_id FK
        uuid requested_by_guardian_id FK
        varchar status
    }

    %% ── Menor y vínculo con su teléfono ───────────────────────────────
    child {
        uuid child_id PK
        uuid family_group_id FK
        varchar display_name
        smallint birth_year
        integer geofence_config_version "V7"
    }
    device {
        uuid device_id PK
        uuid child_id FK "UK parcial: un activo por menor"
        varchar push_token
        varchar location_permission
        varchar pairing_status
        smallint battery_level
        integer applied_config_version
        timestamptz last_seen_at
        timestamptz unpaired_at
    }
    pairing_code {
        uuid pairing_code_id PK
        uuid child_id FK
        uuid created_by_guardian_id FK
        varchar code_hash UK "parcial: activo y sin canjear"
        timestamptz expires_at
        timestamptz redeemed_at
    }

    %% ── Destino y horario ──────────────────────────────────────────────
    destination {
        uuid destination_id PK
        uuid family_group_id FK
        varchar name
        numeric latitude
        numeric longitude
        integer radius_meters "100 a 1000, 150 por defecto"
        varchar time_zone_id
        varchar status "active, paused"
        integer config_version
        bigint version "bloqueo optimista"
    }
    destination_child {
        uuid destination_child_id PK
        uuid destination_id FK "uq con child_id"
        uuid child_id FK
        integer config_version "V7"
    }
    destination_schedule {
        uuid destination_schedule_id PK
        uuid destination_id FK
        varchar recurrence_type "once, weekly"
        date specific_date
        smallint_array days_of_week
        time window_start_time
        time window_end_time
        time expected_arrival_time
        smallint tolerance_minutes "5 a 60, 15 por defecto"
    }

    %% ── Vigilancia y eventos ───────────────────────────────────────────
    watch_session {
        uuid watch_session_id PK
        uuid destination_schedule_id FK "uq con child_id y session_date"
        uuid destination_id FK
        uuid child_id FK
        date session_date
        timestamptz window_starts_at
        timestamptz window_ends_at
        timestamptz arrival_deadline_at
        varchar status
        timestamptz arrived_at
        timestamptz pending_departure_since
        integer verification_cycle
        bigint version "bloqueo optimista"
    }
    cat_event_type {
        uuid event_type_id PK
        varchar code UK
        boolean is_priority_by_default
    }
    safety_event {
        uuid safety_event_id PK
        uuid child_id FK
        uuid event_type_id FK
        uuid watch_session_id FK
        uuid destination_id FK
        uuid actor_guardian_id FK
        uuid location_sample_id "sin FK: tabla particionada"
        timestamptz occurred_at
        varchar detected_by
        boolean is_location_unverified
        varchar dedup_key UK "una llegada por sesión"
    }
    safety_event_daily_stat {
        uuid safety_event_daily_stat_id PK
        date stat_date UK "uq con event_type_id"
        uuid event_type_id FK
        integer event_count
    }

    %% ── Ubicación (eventos, no rastreo) ───────────────────────────────
    device_event {
        uuid device_event_id PK "PK con occurred_at"
        timestamptz occurred_at PK "partición mensual"
        uuid device_id FK
        uuid destination_id FK
        varchar type
        timestamptz effective_occurred_at
        numeric accuracy_meters
        varchar processing_status
    }
    location_request {
        uuid location_request_id PK
        uuid child_id FK
        uuid requested_by_guardian_id FK
        uuid watch_session_id FK
        varchar reason
        varchar status
    }
    location_sample {
        uuid location_sample_id PK "PK con captured_at"
        timestamptz captured_at PK "partición mensual"
        uuid device_id FK
        uuid child_id FK
        uuid location_request_id FK
        varchar source
        numeric latitude
        numeric longitude
        numeric accuracy_meters
    }

    %% ── Avisos ─────────────────────────────────────────────────────────
    notification {
        uuid notification_id PK
        uuid safety_event_id FK "uq con guardian_id"
        uuid guardian_id FK
        varchar priority
        varchar status
        smallint attempts
        timestamptz sent_at
        timestamptz read_at
    }
    notification_preference {
        uuid notification_preference_id PK
        uuid guardian_id FK
        uuid destination_id FK "nulo: preferencia global"
        uuid event_type_id FK
        boolean is_enabled
        boolean is_priority
    }

    %% ── Cola y operación ───────────────────────────────────────────────
    scheduled_tasks {
        text task_name PK
        text task_instance PK "id de la sesión, del aviso o del menor"
        timestamptz execution_time
        boolean picked
        bigint version
    }
    failed_task {
        uuid failed_task_id PK
        varchar task_name
        text task_instance
        varchar error_code
    }
    audit_log {
        uuid audit_log_id PK
        varchar actor_type
        uuid actor_id "sin FK: sobrevive al borrado"
        varchar action
        uuid subject_id
        uuid family_group_id
    }

    %% ── Relaciones con clave foránea ──────────────────────────────────
    guardian ||--o{ external_login : "se autentica con"
    guardian ||--o{ account_token : "recibe por correo"
    refresh_token |o--o{ refresh_token : "reemplazado por"
    guardian ||--o{ consent : "otorga"
    privacy_notice ||--o{ consent : "versión aceptada"
    guardian ||--o{ guardian_push_token : "registra"
    guardian ||--o{ family_group : "es dueño de"
    family_group ||--o{ family_membership : "tiene"
    guardian ||--o{ family_membership : "pertenece"
    family_group ||--o{ invitation : "emite"
    guardian |o--o{ invitation : "invita / acepta"
    family_group ||--o{ data_export : "exporta"
    guardian |o--o{ data_export : "solicita"
    family_group ||--o{ child : "agrupa"
    child ||--o{ device : "usa (uno activo)"
    child ||--o{ pairing_code : "se vincula con"
    guardian |o--o{ pairing_code : "genera"
    family_group ||--o{ destination : "define"
    destination ||--o{ destination_child : "se asigna"
    child ||--o{ destination_child : "tiene asignado"
    destination ||--o{ destination_schedule : "tiene horario"
    destination_schedule ||--o{ watch_session : "materializa"
    destination ||--o{ watch_session : "vigila"
    child ||--o{ watch_session : "es vigilado en"
    child ||--o{ safety_event : "protagoniza"
    cat_event_type ||--o{ safety_event : "clasifica"
    watch_session |o--o{ safety_event : "produce"
    destination |o--o{ safety_event : "ocurre en"
    guardian |o--o{ safety_event : "actúa en"
    cat_event_type ||--o{ safety_event_daily_stat : "agrega"
    device ||--o{ device_event : "reporta"
    destination |o--o{ device_event : "geocerca de"
    child ||--o{ location_request : "se consulta"
    guardian |o--o{ location_request : "pide"
    watch_session |o--o{ location_request : "verifica"
    device ||--o{ location_sample : "captura"
    child ||--o{ location_sample : "ubica a"
    location_request |o--o{ location_sample : "se responde con"
    safety_event ||--o{ notification : "se avisa con"
    guardian ||--o{ notification : "recibe"
    guardian ||--o{ notification_preference : "configura"
    destination |o--o{ notification_preference : "por destino"
    cat_event_type ||--o{ notification_preference : "por tipo"

    %% ── Referencias lógicas sin clave foránea ─────────────────────────
    location_sample |o..o{ safety_event : "location_sample_id"
    guardian |o..o{ refresh_token : "principal guardian"
    device |o..o{ refresh_token : "principal device"
    watch_session ||..o{ scheduled_tasks : "ventana, plazo, verificación, salida"
    notification ||..o{ scheduled_tasks : "dispatch-notification"
    scheduled_tasks ||..o{ failed_task : "agotó reintentos"
```

**Cardinalidades que fija la base, además de las del diagrama:**

| Regla | Restricción |
|---|---|
| Un tutor pertenece una sola vez a cada grupo, y cada grupo tiene un solo dueño activo | `uq_family_membership_family_group_id_guardian_id` y el índice único parcial `uq_family_membership_family_group_id_owner` |
| Un menor tiene un historial de dispositivos, pero solo uno activo | Índice único parcial `uq_device_child_id_active` |
| Un código de vinculación activo y sin canjear es único | Índice único parcial `uq_pairing_code_code_hash_active` (V6) |
| Un destino se asigna una sola vez a cada menor | `uq_destination_child_destination_id_child_id` |
| Una sesión por horario, menor y día | `uq_watch_session_schedule_child_date` |
| Una llegada por destino, menor y ventana (RF-031) | `uq_safety_event_dedup_key` |
| Un aviso por evento y tutor | `uq_notification_safety_event_id_guardian_id` |
| Una tarea por nombre e instancia | PK `(task_name, task_instance)` de `scheduled_tasks` |

**Tareas de la cola y su referencia** (`task_instance`):

| Tarea | Instancia |
|---|---|
| `window-opened`, `arrival-deadline`, `window-closed`, `departure-confirmation` | `watch_session_id` |
| `verification-due`, `verification-timeout` | `watch_session_id:ciclo[:location_request_id]` |
| `dispatch-notification` | `notification_id` |
| `data-erasure` | `child:<child_id>` y equivalentes por grupo o tutor |
| `session-materializer`, `device-silence-check`, `partition-maintenance` | Recurrentes, sin entidad |

#### 4.6.1 Auditoría del modelo (v1.14)

Comparación de los diagramas anteriores (SDD §6.2 y esta sección) y de la §4.2–4.3 con el DDL de `V0_1` a `V8` y las 17 entidades JPA.

**Diagramas anteriores frente al DDL (corregido en el diagrama único):**

| # | Discrepancia | Fuente | Esquema real |
|---|---|---|---|
| D-01 | `child \|\|--o\| device` (a lo sumo un dispositivo) | SDD §6.2 y ETS §4.6 | `\|\|--o{`: el historial guarda dispositivos desvinculados y solo uno puede estar activo (`uq_device_child_id_active`). |
| D-02 | `location_request \|\|--o\| location_sample` | SDD §6.2 | `\|o--o{`: `location_sample.location_request_id` admite nulos y no es única. |
| D-03 | Faltaban 15 tablas, entre ellas `watch_session`, `device_event`, `location_request` y la cola `scheduled_tasks` | ETS §4.6 | El diagrama único tiene las 29 tablas. |
| D-04 | Faltaban `refresh_token`, `data_export`, `failed_task`, `audit_log` y `scheduled_tasks` | SDD §6.2 | Incluidas. |
| D-05 | Faltaban 14 claves foráneas: dueño del grupo, invitación–tutor (2), código–tutor, destino–sesión, menor–evento, destino–evento, tutor actor–evento, destino–`device_event`, menor–`location_sample`, `location_request`–tutor y –sesión, y `data_export`–grupo y –tutor | SDD §6.2 | Las 44 claves foráneas están en el diagrama. |
| D-06 | Se mostraba `location_sample → safety_event` como relación sin indicar que no hay clave foránea | — | Referencia lógica punteada: la clave de `location_sample` incluye `captured_at`. |
| D-07 | `notification_preference` sin relación con `destination` ni con `cat_event_type` | SDD §6.2 | Agregadas. |

**Documentación frente al código:**

| # | Discrepancia | Estado real |
|---|---|---|
| D-08 | Corregido en la §4.2. Decía que V1 crea 28 tablas y que el esquema tiene 16 únicas, 2 índices únicos parciales y 58 `ck_`. | V1 crea 27 tablas; con `V4__audit` (`audit_log`) y `V0_1` (`scheduled_tasks`) son 29. Tras V6 hay 15 restricciones únicas, 3 índices únicos parciales y 60 `ck_` (V7 agrega 2). La tabla de migraciones de la §4.2 no lista V5 a V8. |
| D-09 | Corregido en la §4.3. Mostraba `AuditedEntity`, `PersistableEnum`, `@OneToMany`/`@ManyToOne` y las entidades `LocationSampleEntity`, `SafetyEventEntity` y `CatEventTypeEntity`. | No existen. Las 17 entidades mapean las FK como `UUID` sin asociaciones JPA, y los estados como `String`. Doce tablas no tienen entidad: siete se acceden con SQL nativo desde los repositorios (`cat_event_type`, `device_event`, `location_request`, `location_sample`, `safety_event`, `guardian_push_token` y `notification_preference`), `scheduled_tasks` la administra db-scheduler y cuatro no se usan (D-10). |
| D-10 | La §4.1 y la §4.7 dicen que `audit_log` registra cada consulta del historial de ubicaciones. | Ningún código escribe en `audit_log`, `safety_event_daily_stat`, `data_export` ni `failed_task`. Dependen de RF pendientes (RF-046, RF-050, RF-062) o de tareas no implementadas (estadística anónima, registro de tareas fallidas). `[PENDIENTE DE CONFIRMAR]` si `failed_task` debe llenarse ya en el MVP. Revisado en la v1.15 y sin cambios, porque no se puede llenar sin cambiar el comportamiento o sin definir reglas: `failed_task` exige limitar los reintentos de las tareas de vigilancia, que hoy son indefinidos. `audit_log` exige decidir el actor de cada acción, porque eventos como `DeviceUnpaired` no lo incluyen. `safety_event_daily_stat` depende de la purga de 30 días, y `data_export` de RF-062. |
| D-11 | — | Corregido en la v1.15. `PairingCodeEntity` no mapeaba `created_by_guardian_id` y la columna quedaba siempre nula. Ahora `Child.issuePairingCode` registra al tutor que genera el código y `JpaChildRepository` lo persiste. Los códigos anteriores conservan el nulo, que la columna ya admitía. Lo prueban `ChildServiceIntegrationTest.issuePairingCode_tutorDelGrupo_registraQuienGeneroElCodigo` y `DevicePairingServiceTest`. |
| D-12 | — | `ChildEntity` y `DestinationChildEntity` no mapean las columnas de V7 (`geofence_config_version` y `config_version`). Es intencional: las escribe `JpaGeofenceSyncStore` con SQL nativo. |
| D-13 | — | Las entidades no mapean `created_at` ni `updated_at` (salvo `FamilyMembershipEntity.created_at`). Los mantienen los valores por defecto y el disparador de V4; es coherente con la §4.2. |

### 4.7 Reglas de integridad que garantiza la base

| Regla | Restricción |
|---|---|
| Radio entre 100 y 1 000 m | `ck_destination_radius_meters` |
| Coordenadas válidas | `ck_destination_latitude`, `ck_destination_longitude`, `ck_location_sample_*` |
| Un dispositivo activo por menor | `uq_device_child_id_active` |
| Una llegada por sesión | `uq_safety_event_dedup_key` |
| Una notificación por evento y tutor | `uq_notification_safety_event_id_guardian_id` |
| Coherencia de horarios | `ck_destination_schedule_*` |
| Coordenadas completas o ausentes en eventos | `ck_safety_event_coordinates_together` |

### 4.8 Estimación de almacenamiento

Tamaño estimado por fila (datos + índices) y volumen a 30 días:

| Tabla | Bytes por fila | Piloto (20 familias) | 5 000 familias | 50 000 familias |
|---|---|---|---|---|
| `location_sample` (retenida 30 días) | ~200 | ~1 MB | ~1,4 GB | ~14 GB |
| `device_event` (retenida 30 días) | ~250 | ~1 MB | ~0,8 GB | ~7,5 GB |
| `safety_event` (retenida 30 días) | ~180 | < 1 MB | ~0,25 GB | ~2,4 GB |
| `watch_session` (retenida 30 días) | ~160 | < 1 MB | ~0,07 GB | ~0,7 GB |
| `safety_event_daily_stat` (por año) | ~100 | < 1 MB | < 1 MB | < 1 MB |
| Resto | — | < 10 MB | < 1 GB | ~5 GB |

Con PostgreSQL autoalojado no hay un límite de 512 MB: el piloto completo ocupa menos de 50 MB y el crecimiento lo absorbe el disco del servidor (dimensionamiento en §2.3). Como todas las tablas con datos de menores se purgan a los 30 días, el volumen se estabiliza y solo crece el agregado anónimo, de tamaño despreciable.

---

## 5. Casos de prueba críticos y plan de aseguramiento de calidad

### 5.1 Convenciones de la matriz

| Campo | Contenido |
|---|---|
| ID | `QA-<área>-<nn>`: `GPS` precisión, `NET` red, `CYC` ciclo de 20 minutos, `WS` WebSocket, `AUT` cuenta y autenticación, `FAM` grupo familiar, menores y vinculación, `DST` destinos, `EVT` eventos de vigilancia, `NTF` notificaciones y preferencias, `DEV` estado del dispositivo, `HIS` historial, `PRV` privacidad |
| Nivel | `U` unitaria, `I` integración (Testcontainers), `E` emulador (escenarios del SDD §15.4), `C` campo (dispositivo físico) |
| Trazabilidad | Requisitos que verifica |

Constantes usadas en los casos: radio 150 m, histéresis 50 m, margen máximo 50 m, precisión máxima 150 m, permanencia de llegada 60 s, confirmación de salida 3 min, ciclo 20 min, espera de respuesta 5 min, sin conexión a los 30 min.

### 5.2 Precisión GPS fluctuante o baja

| ID | Precondición | Pasos | Resultado esperado | Nivel | Trazabilidad |
|---|---|---|---|---|---|
| QA-GPS-01 | Sesión `awaiting`; destino de 150 m. | 1. El dispositivo envía `GEOFENCE_DWELL` con `accuracyMeters = 300`. | No se registra llegada. Se crea `location_request` (`arrival_confirmation`) y se envía `LOCATION_REQUEST`. | U, I | RF-030, §1.4.3 |
| QA-GPS-02 | Como QA-GPS-01. | 1. `DWELL` con precisión 300 m. 2. La ubicación fresca llega con precisión 15 m a 80 m del centro. | Se registra `ARRIVAL` con el `occurredAt` del `DWELL` original. | I | RF-030, RF-035 |
| QA-GPS-03 | Sesión `present`. | 1. Enviar 30 lecturas cada 10 s que oscilan entre 120 y 190 m del centro con precisión 20–40 m. | Ninguna lectura clasifica como `OUTSIDE`; no hay `DEPARTURE` ni `pending_departure_since`. | U, E | RF-032, RNF-FIA-03 |
| QA-GPS-04 | Sesión `present`. | 1. Verificación con una lectura atípica a 1,2 km con precisión 25 m. 2. A los 3 min, lectura a 60 m del centro. | Se fija `pending_departure_since` y luego se limpia. Sin `DEPARTURE`. | I | RF-032, RF-044 |
| QA-GPS-05 | Sesión `present`. | 1. Lectura a 334 m con precisión 140 m. | Clasificación `AMBIGUOUS` (334 − 140 = 194 ≤ 200); sin cambio de estado. | U | §1.4.3 |
| QA-GPS-06 | Sesión `present`. | 1. Lectura a 400 m con precisión 15 m. 2. A los 3 min, lectura a 420 m con precisión 12 m. | `DEPARTURE` con `detectedBy = verification`; alerta prioritaria y `alert:movement_detected` por WebSocket. | I, E | RF-032, RF-044, RF-045 |
| QA-GPS-07 | Sesión `awaiting`. | 1. `DWELL` con `isMock = true` dentro del destino. | `ARRIVAL` con `is_location_unverified = true`; la notificación indica "ubicación no verificada". | I, E | RT-04 |
| QA-GPS-08 | Sesión `present`; menor en interior sin señal GPS. | 1. Verificación: `getCurrentLocation` agota los 25 s sin lectura. | El ciclo se registra como `no_response`; **no** como salida. Se programa reintento a +10 min. | E, C | RNF-FIA-07e |
| QA-GPS-09 | Menor en el borde del destino (140–160 m) durante 2 h. | 1. Prueba de campo con el dispositivo estático junto a la reja de la escuela. | Cero alertas de salida. | C | RNF-FIA-03, CA-04 |
| QA-GPS-10 | Vectores de `testing/geo-test-vectors.json`. | 1. Ejecutar las pruebas del backend y de la app con los mismos vectores. | Distancias con diferencia ≤ 0,01 m y clasificaciones idénticas en ambas implementaciones. | U | §1.4.5 |

### 5.3 Pérdida y recuperación de señal celular

| ID | Precondición | Pasos | Resultado esperado | Nivel | Trazabilidad |
|---|---|---|---|---|---|
| QA-NET-01 | Sesión `awaiting`, hora esperada 07:30, tolerancia 15 min. | 1. Modo avión a las 07:10. 2. Entrar al destino a las 07:20. 3. Desactivar modo avión a las 07:40. | A las 07:47, como mucho, `NO_ARRIVAL` (sin respuesta). Al reconectar, `LATE_ARRIVAL` con `occurredAt` ≈ 07:21 y aviso a los tutores. | E | RF-034, RF-036 |
| QA-NET-02 | Como QA-NET-01, sin hora esperada. | 1. Modo avión antes de entrar. 2. Entrar. 3. Reconectar a los 10 min. | `ARRIVAL` con la hora real de entrada; sin `NO_ARRIVAL`. | E | RF-036, RNF-FIA-07b |
| QA-NET-03 | Sesión `present`. | 1. Modo avión durante 35 min. | `DEVICE_OFFLINE` una sola vez, a los 30–32 min del último contacto. Ninguna `DEPARTURE`. | I, E | RF-041, RNF-FIA-07e |
| QA-NET-04 | Tras QA-NET-03. | 1. Desactivar modo avión. | `DEVICE_RECONNECTED`; los ciclos siguientes vuelven a `inside`. | E | RF-041 |
| QA-NET-05 | Dispositivo con conexión intermitente (proxy que corta la respuesta del API). | 1. Enviar un lote de eventos; el servidor lo procesa pero la respuesta se pierde. 2. El dispositivo reintenta. | El segundo envío devuelve los `eventId` en `duplicates`; no hay filas ni notificaciones duplicadas. | I | RF-037 |
| QA-NET-06 | Dispositivo sin red. | 1. Generar 200 eventos (salidas y entradas simuladas). 2. Reconectar. | Los 200 se envían en lotes de 100, en orden de `occurredAt`; ninguno se pierde. | E | RNF-FIA-07a |
| QA-NET-07 | Ciclo de verificación en curso. | 1. El dispositivo recibe `LOCATION_REQUEST` sin red. 2. Reconecta a los 8 min. | La lectura se guarda en el historial interno; el ciclo vencido queda `no_response` y la lectura se reutiliza en el ciclo siguiente si tiene < 5 min. | I | §9.3, RNF-FIA-07 |
| QA-NET-08 | Ventana 07:00–14:00. | 1. Modo avión a las 13:50. 2. Salir del destino a las 13:55. 3. Reconectar a las 14:20. | La salida (13:58) está dentro de la ventana: `DEPARTURE` diferida con su hora real. Un evento posterior a las 14:00 solo queda en el historial. | E | RF-032, RF-036 |
| QA-NET-09 | App del tutor abierta con WebSocket. | 1. Cortar la red del emulador 2 min. 2. Durante el corte se registra un `ARRIVAL`. 3. Restaurar la red. | El cliente reconecta con espera exponencial, envía `sync:request` y recibe el `ARRIVAL` una sola vez. El push también llega; la app no duplica el aviso. | E | RF-045, RNF-FIA-07d |
| QA-NET-10 | Cola local con eventos de más de 7 días. | 1. Mantener el dispositivo sin red 8 días (reloj simulado). | Los eventos de más de 7 días se descartan localmente con un registro; el resto se envía. | U | RNF-FIA-07a |

### 5.4 Activación y desactivación del ciclo de 20 minutos

| ID | Precondición | Pasos | Resultado esperado | Nivel | Trazabilidad |
|---|---|---|---|---|---|
| QA-CYC-01 | Destino con ventana 07:00–14:00 materializado; reloj controlado. | 1. Avanzar el reloj a 07:00. | `window-opened` pone la sesión en `awaiting` y programa `verification-due:{id}:1` a las 07:20. | I | RF-044 |
| QA-CYC-02 | Como QA-CYC-01. | 1. Ejecutar el ciclo 1 con 4 min de retraso (07:24). | El ciclo 2 se programa a las 07:40 (hora planificada + 20), no a las 07:44. | U, I | RF-044, SDD §9.2 |
| QA-CYC-03 | Ventana que termina a las 14:00. | 1. Ejecutar el ciclo de las 13:40. | No se programa el ciclo de las 14:00 ni posteriores. | U | RF-044 |
| QA-CYC-04 | Sesión `present` con ciclos programados. | 1. El tutor pausa el destino a las 10:05. 2. Vence la tarea de las 10:20. | Sesión `cancelled`; la tarea de las 10:20 se descarta como obsoleta, sin `LOCATION_REQUEST`. El dispositivo recibe `CONFIG_CHANGED` y retira la geocerca. | I, E | RF-025 |
| QA-CYC-05 | Sesión en curso. | 1. El tutor cambia el radio de 150 a 300 m a las 09:10. | Se conserva la sesión en curso; los ciclos usan el radio nuevo; las sesiones futuras se rematerializan; `configVersion` aumenta y el dispositivo la confirma. | I | RF-025, RF-027 |
| QA-CYC-06 | Sesión `present`. | 1. Reiniciar el dispositivo. 2. Esperar al siguiente ciclo. | `BootReceiver` vuelve a registrar las geocercas; el ciclo recibe respuesta normal. | E, C | SDD §5.5 |
| QA-CYC-07 | Dos instancias del Worker. | 1. Programar 1 000 tareas `verification-due` a la misma hora. | Cada tarea se ejecuta exactamente una vez (`SKIP LOCKED`); ninguna sesión recibe dos `LOCATION_REQUEST` por el mismo ciclo. | I | SDD §4.7 |
| QA-CYC-08 | Ubicación de calidad recibida hace 3 min por una consulta del tutor. | 1. Vence el ciclo. | Se reutiliza la lectura; no se envía `LOCATION_REQUEST`. | U, I | SDD §9.3 |
| QA-CYC-09 | Destino en `America/Tijuana` (con horario de verano); ventana 07:00–14:00. | 1. Materializar las sesiones del día del cambio de horario. | Las sesiones abren a las 07:00 hora local antes y después del cambio; los ciclos se programan en UTC sin huecos ni duplicados. | U | RF-028 |
| QA-CYC-10 | Destino desasignado del menor durante la ventana. | 1. Quitar al menor del destino. | La sesión del menor pasa a `cancelled`; no se emiten más ciclos ni alertas para ese menor. | I | RF-022, RF-025 |
| QA-CYC-11 | Sesión cerrada (`closed`). | 1. Llega tarde una tarea `verification-due` de un ciclo anterior. | La tarea se descarta; sin efectos. | U | SDD §4.7 |
| QA-CYC-12 | Día escolar completo, dos ventanas. | 1. Prueba de campo de 5 días por fabricante. | Consumo atribuido a SafeRoute ≤ 5 % diario; ≥ 95 % de los ciclos con respuesta en Android sin capa agresiva de fabricante. | C | RNF-PER-03, RF-044 |
| QA-CYC-13 | Perfil `dev` con `saferoute.verification.interval=PT2M`. | 1. Repetir QA-CYC-01 a QA-CYC-03 con el intervalo reducido. | Mismo comportamiento con ciclos de 2 min. En cualquier otro perfil, la propiedad se rechaza al arrancar. | I | RNF-OPE-03 |

### 5.5 Canal WebSocket

| ID | Precondición | Pasos | Resultado esperado | Nivel | Trazabilidad |
|---|---|---|---|---|---|
| QA-WS-01 | Tutor autenticado. | 1. Handshake con JWT válido. | `connection:ready` en ≤ 1 s. | I | RNF-PER-06a |
| QA-WS-02 | — | 1. Handshake con JWT de dispositivo. | `403`; sin conexión. | I | RNF-SEG-04 |
| QA-WS-03 | Tutor conectado. | 1. `child:subscribe` con un menor de otro grupo. | `error` con `FAM-004`; la suscripción no se crea. | I | RNF-SEG-04 |
| QA-WS-04 | Dos instancias del API; tutor conectado a la 2. | 1. El Worker registra un `DEPARTURE`. | `alert:movement_detected` llega al tutor en ≤ 2 s (p95 en 1 000 repeticiones). | I | RF-045, RNF-PER-06 |
| QA-WS-05 | Tutor conectado. | 1. Revocar al tutor del grupo. | El servidor cierra con `4403` en ≤ 2 s. | I | RF-012 |
| QA-WS-06 | Tutor conectado sin enviar latidos. | 1. Esperar 60 s. | Cierre con `4408`. | I | RNF-PER-06b |
| QA-WS-07 | Ciclo de verificación con el menor dentro. | 1. Ejecutar el ciclo. | **No** se emite `location:ping` (las lecturas de verificación no se muestran al tutor). | I | RF-046, RNF-PRI-04 |

### 5.6 Cuenta y autenticación

| ID | Precondición | Pasos | Resultado esperado | Nivel | Trazabilidad |
|---|---|---|---|---|---|
| QA-AUT-01 | Correo sin cuenta; aviso de privacidad vigente publicado. | 1. `POST /auth/register` con datos válidos y `acceptedPrivacyNoticeVersion` vigente. | `201`; `guardian.is_email_verified = false`; se crean `family_group` y `family_membership` con rol `owner`; se registra `consent` con versión y fecha; el correo de verificación llega a Mailpit. | I, E | RF-001, RF-010, RF-060 |
| QA-AUT-02 | Cuenta existente con `laura@example.com`. | 1. Registrar `Laura@Example.com`. | `409` con `AUT-004`; no se crean filas nuevas (el correo se normaliza a minúsculas). | I | RF-001 |
| QA-AUT-03 | — | 1. Registrar con las contraseñas `abc12`, `abcdefgh`, `12345678` y `Escuela2026`. | Las tres primeras responden `400` con `VAL-001` y `errors[].field = password`; la cuarta se acepta. | U, I | RF-005 |
| QA-AUT-04 | Verificador de Google simulado que acepta un ID token con `sub` nuevo. | 1. `POST /auth/google`. 2. Repetir con el mismo `sub`. | 1: cuenta creada sin `password_hash`, con `external_login (google, sub)` e `is_email_verified = true`. 2: devuelve la misma cuenta, sin duplicados. | I | RF-002 |
| QA-AUT-05 | Verificador simulado. | 1. `POST /auth/google` con un token de otra audiencia. 2. Con un token vencido. | `401` con `AUT-001` en ambos casos. | U, I | RF-002 |
| QA-AUT-06 | Tutor registrado sin verificar. | 1. `POST /family-groups/{id}/children`. 2. Verificar con el enlace de Mailpit. 3. Repetir el paso 1. | 1: `403` con `AUT-002`. 3: `201`. El token queda con `used_at`. | I, E | RF-003 |
| QA-AUT-07 | Token de verificación usado, y otro emitido hace 24 h + 1 min (reloj controlado). | 1. `POST /auth/email/verify` con cada token. | `400` con `AUT-006` en ambos; la cuenta sigue sin verificar. | U, I | RF-003 |
| QA-AUT-08 | Un correo registrado y otro no. | 1. `POST /auth/password/forgot` con cada correo. | Misma respuesta (estado y cuerpo) en ambos; solo el registrado recibe el correo. | I | RF-004 |
| QA-AUT-09 | Token de recuperación vigente. | 1. `POST /auth/password/reset` con contraseña nueva. 2. Iniciar sesión con la anterior y con la nueva. | Contraseña cambiada; token con `used_at`; todos los tokens de refresco del tutor revocados; login antiguo `401`, nuevo `200`. | I | RF-004 |
| QA-AUT-10 | Token de recuperación usado, y otro emitido hace 61 min. | 1. `POST /auth/password/reset` con cada uno. | `400` con `AUT-006`; contraseña sin cambios. | U, I | RF-004 |
| QA-AUT-11 | Tutor con sesión iniciada hace 20 min. | 1. `DELETE /me` sin reautenticación reciente. | `401` con `AUT-007`; la cuenta no cambia. | I | RF-006 |
| QA-AUT-12 | Tutor reautenticado hace 1 min, con un menor vinculado y un tutor secundario. | 1. `DELETE /me`. | `deletion_requested_at` fijado; dispositivo desvinculado y sus tokens revocados de inmediato; tutor secundario notificado; tarea `data-erasure` programada. | I | RF-006, RF-063 |

### 5.7 Grupo familiar, menores y vinculación

| ID | Precondición | Pasos | Resultado esperado | Nivel | Trazabilidad |
|---|---|---|---|---|---|
| QA-FAM-01 | Tutor principal con grupo. | 1. Crear invitación por enlace. 2. Otro usuario la acepta. | El invitado queda como `member`; el principal recibe aviso; ambos ven el grupo en `GET /family-groups`. | I, E | RF-011 |
| QA-FAM-02 | Invitación emitida hace 7 días + 1 min. | 1. Aceptarla. | `410` con `FAM-002`. | U, I | RF-011 |
| QA-FAM-03 | Tutor secundario. | 1. `POST /family-groups/{id}/invitations`. | `403` con `FAM-003`. | I | RF-011 |
| QA-FAM-04 | Grupo con tutor secundario. | 1. El principal lo revoca. 2. El revocado consulta un menor del grupo. 3. Se registra una llegada. | 2: `403` con `FAM-004`. 3: el revocado no recibe push ni fila de `notification`. | I | RF-012 |
| QA-FAM-05 | Tutor miembro de dos grupos, cada uno con un menor. | 1. `GET /family-groups`. 2. Cambiar de grupo en el selector de la app. 3. Registrar una llegada en cada grupo. | 1: ambos grupos. 2: la app muestra solo los datos del grupo elegido. 3: el tutor recibe las dos llegadas; los demás miembros, solo las de su grupo. | I, E | RF-013 |
| QA-FAM-06 | Tutor verificado con consentimiento. | 1. Crear, editar y consultar un menor. 2. Un tutor de otro grupo consulta ese menor. | 1: operaciones correctas. 2: `403` con `FAM-004`. | I | RF-014 |
| QA-FAM-07 | Menor sin dispositivo. | 1. Generar código. 2. Canjearlo a los 10 min. 3. Canjearlo otra vez. 4. Generar otro y canjearlo a los 15 min + 1 s. | 2: `200` con tokens de dispositivo. 3 y 4: `400` con `DEV-001`. | I, E | RF-015 |
| QA-FAM-08 | — | 1. Seis canjes con códigos erróneos en 15 min desde el mismo dispositivo. | El sexto responde `429` con `DEV-003`. | I | RF-015 |
| QA-FAM-09 | Menor con dispositivo A vinculado. | 1. Vincular el dispositivo B. 2. A hace una petición. | Solo B queda activo (`uq_device_child_id_active`); A tiene `unpaired_at`; su siguiente petición recibe `401` y elimina geocercas, cola y trabajos. | I, E | RF-016, RF-019 |
| QA-FAM-10 | Emulador Android 14 con Google Play. | 1. Vincular y conceder solo "Mientras se usa la app". 2. Cambiar a "Permitir todo el tiempo". | 1: `pairing_status = incomplete`, el asistente indica cómo corregirlo y el tutor recibe un aviso. 2: `complete`. | E | RF-017 |
| QA-FAM-11 | Emulador sin Google Play Services. | 1. Abrir la app. 2. Intentar vincular por API con `hasGooglePlayServices = false`. | 1: pantalla de dispositivo no compatible. 2: `422` con `DEV-004`. | E, I | RF-017, R-15 |
| QA-FAM-12 | Modo Menor vinculado. | 1. Abrir la app, rotar, reiniciar el dispositivo y reabrir. 2. Recorrer la pantalla con TalkBack. | El aviso de transparencia está siempre visible y TalkBack lo lee. | E (Espresso) | RF-018 |
| QA-FAM-13 | Menor con dispositivo vinculado y geocercas registradas. | 1. Un tutor desvincula con `DELETE /children/{id}/device`. 2. El dispositivo envía su siguiente latido. | 2: `401`; la app retira todas las geocercas de `GeofencingClient`, vacía la cola y cancela sus trabajos. | I, E | RF-019 |

### 5.8 Destinos

| ID | Precondición | Pasos | Resultado esperado | Nivel | Trazabilidad |
|---|---|---|---|---|---|
| QA-DST-01 | Photon local con el índice de prueba. | 1. Buscar "insurgentes sur 1234". 2. Tocar un punto del mapa. | 1: sugerencias en ≤ 1 s (p95 en 100 repeticiones). 2: dirección por geocodificación inversa. | I, E | RF-020 |
| QA-DST-02 | Photon detenido. | 1. Buscar una dirección. 2. Colocar un marcador manual y guardar. | 1: `503` con `GEO-001` y aviso en la app. 2: el destino se guarda con las coordenadas del marcador. | I, E | RF-020 |
| QA-DST-03 | — | 1. Crear destinos con radio 99, 100, 1 000 y 1 001 m. 2. Insertar por SQL un destino con radio 99. | 1: `400` con `VAL-001` para 99 y 1 001. 2: la base lo rechaza por `ck_destination_radius_meters`. | I | RF-021 |
| QA-DST-04 | — | 1. Enviar horarios con fin ≤ inicio, hora esperada fuera de la ventana, `weekly` sin días y `once` sin fecha. 2. Repetir por SQL. | 1: `400` con `VAL-001` o `422` con `DST-003` según el caso. 2: rechazados por las restricciones `ck_destination_schedule_*`. | U, I | RF-023, RF-024 |
| QA-DST-05 | Menor con 10 destinos activos. | 1. Crear un undécimo. 2. Pausar uno y crear el undécimo. 3. Reanudar el pausado. | 1: `422` con `DST-002`. 2: `201`. 3: `422` con `DST-002`. | I | RF-026 |

### 5.9 Eventos de vigilancia

| ID | Precondición | Pasos | Resultado esperado | Nivel | Trazabilidad |
|---|---|---|---|---|---|
| QA-EVT-01 | Llegada notificada en la sesión. | 1. El menor sale menos de 3 min y vuelve (nuevo `DWELL`). | Ningún segundo `ARRIVAL`; un solo push de llegada en la sesión. | I | RF-031 |
| QA-EVT-02 | Sesión `awaiting`; dos instancias del Worker. | 1. Procesar en paralelo dos `DWELL` distintos de la misma sesión. | Un solo `ARRIVAL` (bloqueo por menor y `uq_safety_event_dedup_key`). | I | RF-031, RF-037 |
| QA-EVT-03 | Sesión `away`. | 1. El dispositivo envía `DWELL` del destino. | `away → present`, `RETURN` y aviso por el canal `INFO`. | I, E | RF-033 |
| QA-EVT-04 | Sesión `awaiting` con plazo de llegada vencido. | 1. La ubicación fresca llega dentro del destino 90 s después del `LOCATION_REQUEST`. | `ARRIVAL`; no se emite `NO_ARRIVAL`. | I | RF-035 |
| QA-EVT-05 | Como QA-EVT-04. | 1. El dispositivo no responde. | Al vencer los 2 min, `NO_ARRIVAL` con la última ubicación conocida, su antigüedad y la indicación de que no se obtuvo la actual. | I | RF-035 |

### 5.10 Notificaciones y preferencias

| ID | Precondición | Pasos | Resultado esperado | Nivel | Trazabilidad |
|---|---|---|---|---|---|
| QA-NTF-01 | App del tutor con caché de menores y destinos; destino en `America/Mexico_City`. | 1. Entregar a `NotificationRenderer` un mensaje de datos `ARRIVAL`. 2. Inspeccionar el mensaje enviado (`LogPushSender`). | 1: texto "Sofía llegó a Escuela · 07:21" con la hora en la zona del destino. 2: el mensaje no contiene nombres, direcciones ni coordenadas. | U (Robolectric), I | RF-038, RNF-PRI-07 |
| QA-NTF-02 | App sin caché del menor. | 1. Entregar un mensaje `ARRIVAL`. | Texto genérico y consulta a `GET /me/notifications` para completar el detalle. | U | RF-038 |
| QA-NTF-03 | Grupo con tres tutores: uno con dos tokens, uno con un token y uno con la llegada desactivada. | 1. Registrar una llegada. | Tres envíos a FCM; `notification` en `sent` para dos tutores y en `skipped` para el tercero; los tres la ven en la bandeja. | I | RF-039, RF-053 |
| QA-NTF-04 | FCM simulado devuelve `UNREGISTERED` para un token. | 1. Despachar una notificación. | `guardian_push_token.invalidated_at` fijado; sin reintento para ese token; los demás tokens se envían. | I | RF-039 |
| QA-NTF-05 | Llegada desactivada para el destino "Escuela" y activa como preferencia global. | 1. Llegada a "Escuela". 2. Llegada a "Casa". | 1: `skipped`. 2: enviada. | I | RF-053 |
| QA-NTF-06 | Tutor con acceso a "No molestar" concedido y otro sin él. | 1. Registrar una salida con el teléfono en "No molestar". | Primero: la alerta suena por el canal `CRITICAL`. Segundo: llega por el canal de prioridad alta sin saltar "No molestar". | E, C | RF-054 |
| QA-NTF-07 | Tutor con `is_priority = false` para `DEPARTURE`. | 1. Registrar una salida. | La alerta usa el canal `WARNING`, no `CRITICAL`. | U, I | RF-054 |

### 5.11 Estado del dispositivo

| ID | Precondición | Pasos | Resultado esperado | Nivel | Trazabilidad |
|---|---|---|---|---|---|
| QA-DEV-01 | Sesión activa. | 1. Latidos con batería 14 %, 13 % y 10 %. | Un solo `BATTERY_LOW` en la sesión. | I | RF-042 |
| QA-DEV-02 | Sin sesión activa. | 1. Latido con batería 10 %. | Ninguna alerta. | I | RF-042 |
| QA-DEV-03 | Dispositivo vinculado. | 1. Enviar un latido con permisos, batería y versión de configuración. 2. `GET /children/{id}` y pantalla Detalle de menor. | Permisos, última conexión y batería actualizados, con su antigüedad ("hace 2 min"). | I, E | RF-043 |

### 5.12 Historial

| ID | Precondición | Pasos | Resultado esperado | Nivel | Trazabilidad |
|---|---|---|---|---|---|
| QA-HIS-01 | Grupo con dos tutores. | 1. Jorge consulta la ubicación del menor. 2. Laura abre el historial. | `LOCATION_QUERY` con `actor_guardian_id` de Jorge, visible para Laura con su nombre. | I, E | RF-051 |
| QA-HIS-02 | 200 eventos de tres tipos en dos destinos. | 1. Filtrar por tipo, destino y rango de fechas. 2. Recorrer todas las páginas en orden descendente y luego ascendente. | Solo eventos coincidentes, en el orden pedido; la paginación por cursor no repite ni omite eventos, incluso con dos eventos en el mismo instante. | I | RF-052 |
| QA-HIS-03 | Eventos de hace 31 días. | 1. Ejecutar `retention-purge`. 2. Consultar el historial. | Los eventos de más de 30 días ya no existen; sus conteos se suman a `safety_event_daily_stat`. | I | RF-052, RNF-PRI-03 |
| QA-HIS-04 | Tutor en `America/Mexico_City`; una no llegada a las 03:00 UTC de hoy (21:00 de ayer en su zona), una llegada y una salida en su mañana. | 1. Abrir Inicio. | Los eventos de hoy cuentan la llegada y la salida, no la no llegada; con `timeZone=UTC` sí la cuentan. | U, I | RF-055 |
| QA-HIS-05 | Eventos en los últimos 30 días y uno de hace 40 días que aún no se purga. | 1. Estadísticas por día, semana y mes. | 31 días, las semanas ISO desde el lunes de `availableFrom` y el mes actual más el anterior; el evento de hace 40 días no cuenta; los periodos sin eventos aparecen en cero. | U, I | RF-055, RNF-PRI-03 |
| QA-HIS-06 | Menor con sesión abierta, plazo vencido y dispositivo sin latidos; otro sin ventana. | 1. Abrir Inicio. | El primero aparece `offline` (prioridad sobre `overdue`) con su próxima ventana; el segundo `no_window`; la tarjeta indica el permiso o la batería que falta (RF-043). | U, I | RF-043, RF-055 |
| QA-HIS-07 | App con un panel y una página de historial guardados; teléfono sin red. | 1. Abrir Inicio. 2. Abrir Historial con filtro de menor y tipo. | Inicio muestra el último panel con su antigüedad; el historial muestra los eventos guardados que cumplen el filtro, sin más páginas, y ninguno de más de 30 días. | U | RF-052, RF-055 |

### 5.13 Privacidad

| ID | Precondición | Pasos | Resultado esperado | Nivel | Trazabilidad |
|---|---|---|---|---|---|
| QA-PRV-01 | Tutor sin consentimiento `child_location`. | 1. Crear un menor. 2. `POST /me/consents`. 3. Repetir el paso 1. | 1: `403` con `PRV-001`. 3: `201`; `consent` con versión del aviso y fecha. | I | RF-060 |
| QA-PRV-02 | Se publica una versión nueva del aviso. | 1. `GET /me`. 2. Abrir la app. 3. Crear un menor sin aceptar. 4. Aceptar. | 1: consentimiento pendiente. 2: la app muestra "Nuevo aviso de privacidad" antes de continuar. 3: `403` con `PRV-001`. 4: operación permitida. | I, E | RF-061 |
| QA-PRV-03 | Grupo con dos menores, destinos y eventos. | 1. El principal solicita la exportación. 2. Un tutor secundario la solicita. | 1: `202`; la tarea `data-export` genera un JSON con todos los menores, destinos y eventos del grupo; el enlace caduca. 2: `403` con `FAM-003`. | I | RF-062 |
| QA-PRV-04 | Tutor con `deletion_requested_at` fijado. | 1. Ejecutar `data-erasure`. 2. Consulta de auditoría por `guardian_id` y `family_group_id` en todas las tablas. | Ninguna fila del grupo en ninguna tabla. | I | RF-063 |
| QA-PRV-05 | Borrado ejecutado hace 30 días. | 1. Listar los respaldos de pgBackRest. 2. Restaurar el más antiguo en un ambiente aislado. | Ningún respaldo anterior al borrado sigue disponible, o el restaurado no contiene datos del grupo. | C (operación, trimestral) | RF-063 |
| QA-PRV-06 | Grupo con dos menores. | 1. `DELETE /children/{id}` de uno. 2. Ejecutar `data-erasure`. | Datos del menor eliminados (perfil, dispositivo, sesiones, eventos, ubicaciones); el resto del grupo intacto. | I | RF-014, RF-063 |

### 5.14 Plan de aseguramiento de calidad

**Suites E2E (v1.11).** `SafeRouteE2ETest` (backend, etiqueta `e2e`) recorre por HTTP real los flujos de RF-001 a RF-046 con un servidor en puerto aleatorio y PostgreSQL de Testcontainers; el correo y Google se sustituyen con `@MockitoBean` para leer los tokens de un solo uso, y las tareas del Worker se disparan llamando a su servicio. `TutorFlowEspressoTest` (app, `src/androidTest`) recorre el modo tutor en el emulador con el `TestAppModule` compartido (`src/sharedTest`) y el ejecutor `HiltTestRunner`. Resultados y matriz en [`docs/qa/`](../qa/REPORTE-E2E.md).

**Cobertura de la app Android (v1.10).** `./gradlew :app:jacocoCoverageVerification` ejecuta las pruebas JVM y Robolectric de `localDebug` (`enableUnitTestCoverage`) y falla bajo 80 % de instrucciones. El informe usa las clases ya transformadas por Hilt (`transformLocalDebugClassesWithAsm`), porque las de javac no coinciden con los datos de ejecución de las clases `@AndroidEntryPoint`, y excluye el código generado (Hilt, Dagger, Room, view binding, `R`, `BuildConfig`). Las pantallas se prueban recorriendo `MainActivity` con Hilt (`TestAppModule` reemplaza red y datos por un servidor simulado y Room en memoria).

#### 5.14.1 Objetivo y alcance

Verificar que el MVP cumple los requisitos Must y Should de §1.2, los RNF del PRD §8 y los criterios de liberación CA-10, con énfasis en los tres riesgos con más impacto en la confianza del producto: falsas alertas, eventos perdidos y consumo de batería.

#### 5.14.2 Niveles de prueba

| Nivel | Responsable | Herramientas | Cuándo | Criterio de salida |
|---|---|---|---|---|
| Unitarias backend | Desarrollo | JUnit Jupiter 6, Mockito, AssertJ | Cada commit (CI) | 100 % en verde; cobertura ≥ 80 % en `domain/rule` |
| Arquitectura | Desarrollo | ArchUnit | Cada commit | Sin violaciones de capas |
| Integración backend | Desarrollo | Testcontainers (PostgreSQL 18) | Cada PR | 100 % en verde |
| Unitarias Android | Desarrollo | JUnit 4, Mockito, Robolectric | Cada PR | 100 % en verde |
| Instrumentadas | QA | Espresso en emulador con Google Play | Cada PR a la rama principal | 100 % en verde |
| Extremo a extremo | QA | Maestro CLI contra el ambiente local o QA | Diario y antes de cada liberación | Escenarios críticos en verde |
| Escenarios de ubicación | QA | Emulador + `adb emu geo fix` + GPX (SDD §15.4) | Antes de cada liberación | QA-GPS, QA-NET y QA-CYC de nivel `E` en verde |
| Carga | QA + Desarrollo | Gatling (Apache 2.0) o k6 (AGPL-3.0, herramienta sin distribuir) | Antes del piloto y de cada aumento de escala | RNF-PER-01, RNF-PER-02, RNF-PER-06 y RNF-ESC-02 con 10× el promedio |
| Seguridad | Seguridad | OWASP ZAP (Apache 2.0), MobSF (GPL-3.0), revisión MASVS L1 | Antes del lanzamiento | Sin hallazgos críticos ni altos abiertos |
| Accesibilidad | QA | Accessibility Scanner, comprobaciones de Espresso | Antes del lanzamiento | WCAG 2.1 AA en pantallas del tutor |
| Campo (piloto) | Producto + QA | Dispositivos reales, Battery Historian, métricas del backend | 2 semanas, 20 familias (CA-10) | RNF-FIA-02, RNF-FIA-03, RNF-PER-03 |

#### 5.14.3 Ambientes

| Ambiente | Uso | Datos |
|---|---|---|
| Local | Desarrollo y escenarios rápidos (intervalos reducidos) | Semilla `seed.sh` |
| QA | Integración continua, Maestro, carga | Datos sintéticos; nunca datos reales de menores |
| UAT | Validación de producto | Familias de prueba internas con consentimiento |
| Producción (piloto) | Prueba de campo | Familias reales con consentimiento expreso |

#### 5.14.4 Matriz de dispositivos

| Fabricante | Modelos de referencia | Versiones de Android | Motivo |
|---|---|---|---|
| Google | Pixel (emulador y físico) | 10, 14, 16 | Comportamiento de referencia de Android |
| Samsung | Gama A (A1x, A3x) | 12, 14 | Mayor cuota en México; *Device Care* |
| Motorola | Serie g | 12, 14 | Alta cuota en México; Android cercano al de referencia |
| Xiaomi / Redmi | Redmi Note | 12, 14 | Capa agresiva de ahorro de energía (MIUI/HyperOS) |
| Oppo / Realme | Gama media | 12, 14 | Restricción de inicio automático |
| Huawei (sin Google Play Services) | Modelo reciente | — | Verificar el rechazo con `DEV-004` (R-15) |

#### 5.14.5 Criterios de entrada y salida de la liberación

**Entrada a QA:** build verde en CI (incluidas la verificación de licencias y de vulnerabilidades), migraciones aplicadas en QA y notas de cambio con los requisitos afectados.

**Salida (liberación del MVP):**

- Todos los casos de §5.2 a §5.13 en verde en su nivel.
- Ningún defecto abierto de severidad crítica o alta.
- Piloto: detección de llegadas ≥ 98 %, falsas alertas de salida ≤ 2 %, latencia de notificación p95 ≤ 60 s, batería ≤ 5 % diario.
- Inventario de licencias sin incumplimientos (RNF-LIC-01 a RNF-LIC-03).
- Revisión MASVS L1 y aviso de privacidad aprobados.

#### 5.14.6 Severidad de defectos

| Severidad | Definición | Ejemplos |
|---|---|---|
| Crítica | Pérdida de una alerta, alerta falsa sistemática o exposición de datos de un menor | `DEPARTURE` no emitida; tutor de otro grupo ve la ubicación |
| Alta | Funcionalidad Must degradada sin alternativa | Vinculación imposible en un fabricante de la matriz |
| Media | Funcionalidad Should degradada o Must con alternativa | WebSocket no reconecta (el push sí llega) |
| Baja | Defecto visual o de texto | Hora mal formateada |

#### 5.14.7 Métricas de calidad

| Métrica | Fuente | Meta |
|---|---|---|
| Tasa de detección de llegadas | Piloto: llegadas registradas vs. llegadas reportadas por las familias | ≥ 98 % |
| Falsas alertas de salida | Piloto: salidas marcadas como falsas por los tutores | ≤ 2 % |
| Respuesta a la verificación | `saferoute.verification.outcome` | ≥ 95 % `inside`/`outside` por fabricante sin capa agresiva |
| Latencia de notificación | `saferoute.notification.latency` | p95 ≤ 60 s |
| Latencia WebSocket | Métrica `saferoute.realtime.delivery_latency` | p95 ≤ 2 s |
| Sesiones sin fallos | ACRA | ≥ 99,5 % |
| Defectos escapados a producción | Seguimiento de incidencias | 0 críticos en el piloto |

#### 5.14.8 Trazabilidad requisito ↔ prueba

Cada prueba automatizada lleva la etiqueta del requisito que verifica (`@Tag("RF-044")` en JUnit Jupiter; anotación `@Requirement("RF-044")` propia en Android), de modo que la suite puede filtrarse por requisito y el reporte de CI muestra la cobertura por requisito. Un requisito Must sin al menos una prueba etiquetada bloquea la liberación.
