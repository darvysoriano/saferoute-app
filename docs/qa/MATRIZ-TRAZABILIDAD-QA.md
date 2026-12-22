# Matriz de trazabilidad QA — RF-001 a RF-046

| Campo | Valor |
|---|---|
| Documento | Matriz de validación de requerimientos (QA) |
| Versión | 1.2 |
| Fecha | 2026-12-21 (v1.2: las brechas de RF-020 y RF-035 se enlazan a sus tickets en `docs/tickets/`; v1.1, 2026-11-23: RF-017, RF-018 y RF-044 validados) |
| Fuentes | PRD v0.5 §7, ETS v1.10 §5, [TRAZABILIDAD](../analysis/TRAZABILIDAD.md) v1.9 §8, resultados del [Reporte E2E](REPORTE-E2E.md) |

## Convenciones

| Resultado | Significado |
|---|---|
| **Validado** | Todas las pruebas automatizadas del RF aprobadas, incluida al menos una E2E (API o UI). |
| **Validado (parcial)** | Las pruebas aprobadas cubren lo implementado; una parte del RF no existe todavía (ver observación). |
| **No validable** | El RF no está implementado: hay casos especificados en la ETS, pero nada que ejecutar. |

Columnas: *Unidad/Integración* = pruebas del backend (JUnit 5, Mockito, Testcontainers) según la matriz del proyecto; *E2E API* = escenarios de `SafeRouteE2ETest` (RestAssured); *Android* = pruebas JVM, MockWebServer y Robolectric; *Espresso* = `TutorFlowEspressoTest` y `ChildModeEspressoTest` en el emulador.

## Matriz

| RF | Requerimiento | Pri. | Casos ETS | Unidad / Integración | E2E API | Android | Espresso | Resultado | Observación |
|---|---|---|---|---|---|---|---|---|---|
| RF-001 | El sistema debe permitir el registro de tutores con correo y contraseñ | M | QA-AUT-01, QA-AUT-02 | `AccountServiceTest` (`Register`, `Login`, `RefreshTokens`), `Argon2PasswordHasherTest`, ` | E2E-AUT-01, E2E-AUT-02 | AccountRepositoryTest, AuthViewModelTest, MainActivityTest | registro, inicio de sesión | **Validado** |  |
| RF-002 | El sistema debe permitir el registro e inicio de sesión con cuenta de | M | QA-AUT-04, QA-AUT-05 | `AccountServiceTest.Google`, `NimbusGoogleIdentityVerifierTest`, `AccountServiceIntegratio | E2E-AUT-03 | — | — | **Validado (parcial)** | Validado en el API con la verificación de Google simulada; la app aún no ofrece inicio con Google. |
| RF-003 | El sistema debe verificar el correo electrónico antes de permitir el a | M | QA-AUT-06, QA-AUT-07 | `AccountServiceTest.EmailVerification`, `SmtpAccountMailerTest`, `AccountServiceIntegratio | E2E-AUT-04 | SettingsViewModelTest | — | **Validado** |  |
| RF-004 | El sistema debe permitir recuperar la contraseña mediante enlace envia | M | QA-AUT-08, QA-AUT-09, QA-AUT-10 | `AccountServiceTest.PasswordReset`, `Sha256OpaqueTokenGeneratorTest`, `AccountServiceInteg | E2E-AUT-05 | AuthViewModelTest | recuperación | **Validado** |  |
| RF-005 | El sistema debe exigir contraseñas de al menos 8 caracteres con letras | M | QA-AUT-03 | `PasswordPolicyTest`, `AccountServiceTest.Register` | E2E-AUT-01 | AuthViewModelTest (CredentialRules) | registro | **Validado** |  |
| RF-006 | El sistema debe permitir eliminar la cuenta tras reautenticación. | M | QA-AUT-11, QA-AUT-12 | `AccountServiceTest.AccountDeletion`, `AccountServiceIntegrationTest` | E2E-AUT-06 | SettingsViewModelTest, AccountRepositoryTest | — | **Validado** |  |
| RF-010 | El sistema debe crear un grupo familiar al registrar un tutor principa | M | QA-AUT-01 | `AccountServiceTest.Register`, `FamilyServiceTest.Groups`, `FamilyApiIntegrationTest` | E2E-AUT-01 | MainViewModelTest | registro | **Validado** |  |
| RF-011 | El tutor principal debe poder invitar tutores secundarios mediante enl | M | QA-FAM-01, QA-FAM-02, QA-FAM-03 | `FamilyServiceTest.Invitations`, `FamilyServiceIntegrationTest`, `FamilyApiIntegrationTest | E2E-FAM-01 | FamilyRepositoryTest, FamilyViewModelTest | — | **Validado** |  |
| RF-012 | El tutor principal debe poder revocar el acceso de un tutor secundario | M | QA-FAM-04, QA-WS-05 | `FamilyServiceTest.Revocation`, `FamilyServiceIntegrationTest`, `FamilyApiIntegrationTest` | E2E-FAM-01 | FamilyViewModelTest | ajustes (revocación) | **Validado (parcial)** | La revocación inmediata del canal WebSocket (QA-WS-05) no existe. |
| RF-013 | Un tutor debe poder pertenecer a varios grupos familiares. | S | QA-FAM-05 | `FamilyServiceTest.Groups`, `FamilyServiceIntegrationTest`, `FamilyApiIntegrationTest` | E2E-FAM-01 | MainViewModelTest | selector de grupo | **Validado** |  |
| RF-014 | El sistema debe permitir crear, editar y eliminar perfiles de menores. | M | QA-FAM-06, QA-PRV-06 | `ChildServiceTest.Profiles`, `ChildServiceIntegrationTest`, `FamilyApiIntegrationTest` (el | E2E-CHD-01 | ChildrenRepositoryTest, ChildrenViewModelTest | menores | **Validado (parcial)** | El borrado físico depende de data-erasure (RF-063), sin manejador en el Worker. |
| RF-015 | El sistema debe generar códigos de vinculación de un solo uso, con vig | M | QA-FAM-07, QA-FAM-08 | `ChildServiceTest` (`PairingCodes`, `Pairing`), `ChildServiceIntegrationTest`, `ZxingQrCod | E2E-CHD-01 | ChildrenRepositoryTest | menores (código y QR) | **Validado (parcial)** | Código y QR validados; el canje desde el teléfono del menor (escaneo) es del modo menor. |
| RF-016 | Un menor debe tener como máximo un dispositivo vinculado a la vez. | M | QA-FAM-09 | `ChildServiceTest.SingleDevice`, `ChildServiceIntegrationTest`, `PairingApiIntegrationTest | E2E-CHD-01 | — | — | **Validado (parcial)** | Validado en servidor; la app del menor no existe. |
| RF-017 | La app del menor debe verificar y guiar el otorgamiento de los permiso | M | QA-FAM-10, QA-FAM-11 | `ChildServiceTest.Pairing` y `PairingApiIntegrationTest` (`DEV-004`) | E2E-CHD-02 | ChildModeDataTest (`PermissionGuide`), MainActivityTest | ChildModeEspressoTest | **Validado** | Asistente de 4 pasos (`PermissionGuide`, `ChildHomeFragment`); el servidor valida DEV-004. |
| RF-018 | La app del menor debe mostrar permanentemente que su ubicación se usa | M | QA-FAM-12 | — | — | ChildModeAndroidTest (`ChildStatusNotifier`), MainActivityTest | ChildModeEspressoTest | **Validado** | Notificación continua del canal `child_status` y tarjeta fija en la pantalla del menor. |
| RF-019 | Cualquier tutor del grupo debe poder desvincular el dispositivo de un | M | QA-FAM-09, QA-FAM-13 | `ChildServiceTest.Unpairing`, `ChildServiceIntegrationTest`, `PairingApiIntegrationTest` ( | E2E-CHD-01 | ChildrenViewModelTest | — | **Validado (parcial)** | El retiro de geocercas en el teléfono es del modo menor. |
| RF-020 | El tutor debe poder crear un destino por búsqueda de dirección o selec | M | QA-DST-01, QA-DST-02 | `DestinationServiceTest.Creation`, `DestinationServiceIntegrationTest`, `DestinationApiInt | E2E-DST-01 | DestinationsRepositoryTest | destinos | **Validado (parcial)** | La app crea destinos por coordenadas; mapa y búsqueda de direcciones pendientes. Brecha: [T-003](../tickets/T-003-editor-destino-mapa.md). |
| RF-021 | El radio de la geocerca debe ser configurable entre 100 m y 1 000 m, c | M | QA-DST-03 | `DestinationServiceTest.Creation`, `DestinationApiIntegrationTest`, `FlywayMigrationsTest` | E2E-DST-01 | DestinationFormTest | destinos | **Validado** |  |
| RF-022 | Un destino debe poder asignarse a uno o varios menores. | M | QA-CYC-10 | `DestinationServiceTest.Creation`, `DestinationServiceIntegrationTest` | E2E-DST-01 | DestinationFormTest | destinos | **Validado** |  |
| RF-023 | Un destino debe tener una ventana de vigilancia y, opcionalmente, una | M | QA-DST-04 | `DestinationServiceTest.Windows`, `DestinationApiIntegrationTest` | E2E-DST-01 | DestinationFormTest | destinos | **Validado** |  |
| RF-024 | Un destino debe admitir recurrencia por fecha única o por días de la s | M | QA-CYC-01, QA-CYC-09, QA-DST-04 | `ScheduleWindowTest`, `DestinationServiceTest.Windows`, `DestinationServiceIntegrationTest | E2E-DST-01 | DestinationFormTest | destinos | **Validado (parcial)** | La app maneja un horario semanal por destino; fecha única solo por API. |
| RF-025 | El tutor debe poder pausar, reanudar, editar y eliminar destinos. | M | QA-CYC-04, QA-CYC-05 | `DestinationServiceTest.Management`, `DestinationServiceIntegrationTest`, `DestinationApiI | E2E-DST-01 | DestinationsViewModelTest | destinos (pausa) | **Validado (parcial)** | Pausa, edición y borrado validados; la cancelación de sesiones abiertas se prueba en integración, no en E2E. |
| RF-026 | El sistema debe limitar a 10 los destinos activos por menor. | M | QA-DST-05 | `DestinationServiceTest.ActiveLimit`, `DestinationServiceIntegrationTest`, `DestinationApi | E2E-DST-01 | — | — | **Validado** |  |
| RF-027 | Los cambios en destinos deben sincronizarse con los dispositivos de lo | M | QA-CYC-05 | `DestinationServiceTest.DeviceSync`, `DestinationServiceIntegrationTest`, `DestinationApiI | E2E-DST-01 | DestinationsRepositoryTest (pendiente de sincronizar) | — | **Validado (parcial)** | La sincronización se valida con un dispositivo simulado por API. |
| RF-028 | Los horarios deben evaluarse en la zona horaria del destino. | M | QA-CYC-09 | `ScheduleWindowTest`, `DestinationServiceTest.TimeZones` (próxima ventana en UTC | E2E-DST-01 | — | — | **Validado (parcial)** | Validado en el servidor (zona del destino). |
| RF-030 | El sistema debe confirmar una llegada cuando el menor permanece dentro | M | QA-GPS-01, QA-GPS-02, QA-GPS-07, QA-GPS-10 | `GeofenceEvaluatorTest`, `SafetyEventServiceTest.Arrival`, `SafetyEventServiceIntegrationT | E2E-EVT-01 | — | — | **Validado (parcial)** | Servidor validado con eventos simulados; detección en el teléfono pendiente. |
| RF-031 | El sistema debe emitir como máximo una notificación de llegada por des | M | QA-EVT-01, QA-EVT-02 | `WatchSessionStateMachineTest`, `SafetyEventServiceTest.Arrival`, `SafetyEventServiceInteg | E2E-EVT-01 | — | — | **Validado** |  |
| RF-032 | El sistema debe confirmar una salida cuando, tras una llegada, el meno | M | QA-GPS-03, QA-GPS-04, QA-GPS-05, QA-GPS-06, QA-GPS-09, QA-NET-08 | `GeofenceEvaluatorTest`, `SafetyEventServiceTest.Departure`, `SafetyEventServiceIntegratio | E2E-EVT-01 | — | — | **Validado (parcial)** | Servidor validado (histéresis); confirmación de 3 min en el teléfono pendiente. |
| RF-033 | El sistema debe notificar el reingreso al destino tras una salida. | S | QA-EVT-03 | `SafetyEventServiceTest.ReEntry`, `SafetyEventServiceIntegrationTest` | E2E-EVT-01 | — | — | **Validado** |  |
| RF-034 | El sistema debe emitir una alerta de no llegada si no hay llegada conf | M | QA-NET-01 | `SafetyEventServiceTest.NoArrival`, `SafetyEventServiceIntegrationTest`, `VigilanceTasksTe | E2E-EVT-02 | — | — | **Validado** |  |
| RF-035 | Antes de emitir una alerta de no llegada, el sistema debe solicitar un | M | QA-EVT-04, QA-EVT-05 | `SafetyEventServiceTest.NoArrival` (lectura reciente | — | — | — | **Validado (parcial)** | Sin solicitud de ubicación fresca por FCM; el servidor usa la última lectura reciente. Sin escenario E2E propio; cubierto por integración. Brecha: [T-002](../tickets/T-002-rf035-ubicacion-fresca-no-llegada.md). |
| RF-036 | El dispositivo del menor debe encolar eventos sin conexión con su marc | M | QA-NET-01, QA-NET-02, QA-NET-06, QA-NET-08, QA-NET-10 | `SafetyEventServiceTest.Arrival` (evento diferido y corrección de reloj) | E2E-EVT-01 | — | — | **Validado (parcial)** | Servidor conserva la hora original; la cola offline del teléfono no existe. |
| RF-037 | El sistema debe procesar los eventos de forma idempotente, de modo que | M | QA-NET-05, QA-CYC-07, QA-EVT-02 | `SafetyEventServiceTest.Batch`, `SafetyEventServiceIntegrationTest`, `VigilanceApiIntegrat | E2E-EVT-01 | — | — | **Validado** |  |
| RF-038 | Las notificaciones deben incluir nombre del menor, nombre del destino, | M | QA-NTF-01, QA-NTF-02 | `NotificationServiceTest.MessageContract`, `NotificationApiIntegrationTest` (contrato sin | E2E-EVT-01 | AlertTextBuilderTest, NotificationsAndroidTest | — | **Validado (parcial)** | Texto con nombres validado en la app; falta el porcentaje de batería. |
| RF-039 | Las notificaciones deben enviarse a todos los tutores del grupo que te | M | QA-NTF-03, QA-NTF-04 | `NotificationServiceTest` (`Recipients`, `Dispatch`), `NotificationServiceIntegrationTest` | E2E-EVT-01 | AlertMessageTest | — | **Validado** |  |
| RF-040 | El sistema debe alertar a los tutores si se revoca o reduce el permiso | M | — | `SafetyEventServiceTest.DeviceAlerts`, `NotificationServiceIntegrationTest` | E2E-DEV-01 | AlertKindTest | — | **Validado** |  |
| RF-041 | El sistema debe alertar si el dispositivo no reporta durante más de 30 | M | QA-NET-03, QA-NET-04, QA-GPS-08 | `WatchSessionTest`, `SafetyEventServiceTest.DeviceAlerts`, `NotificationServiceIntegration | E2E-DEV-01 | AlertKindTest | — | **Validado (parcial)** | Detección por device-silence-check; el ciclo de verificación de RF-044 alerta además si el teléfono no responde. |
| RF-042 | El sistema debe alertar si la batería del dispositivo baja del 15 % de | S | QA-DEV-01, QA-DEV-02 | `SafetyEventServiceTest.DeviceAlerts`, `NotificationServiceIntegrationTest` | E2E-DEV-01 | AlertKindTest | — | **Validado** |  |
| RF-043 | La app del tutor debe mostrar el estado de cada dispositivo vinculado: | M | QA-DEV-03, QA-HIS-06 | `DashboardServiceTest.ChildCards`, `HistoryAndDashboardApiIntegrationTest`, `ResponseMappe | E2E-DEV-01 | DashboardMapperTest, StatisticsTest, MainActivityTest | panel | **Validado (parcial)** | La pantalla Detalle de menor no existe; el estado se ve en Inicio. |
| RF-044 | Durante una ventana de vigilancia activa, el sistema debe verificar ca | M | QA-CYC-01 a QA-CYC-13, QA-GPS-04, QA-GPS-06, QA-NET-07 | `VerificationServiceTest` (13), `VigilanceTasksTest` | E2E-VER-01 | ChildModeAndroidTest (`LocationRequestWorker`), ChildModeHttpTest | — | **Validado** | Ciclo del servidor y respuesta del teléfono probados de punta a punta; queda la prueba de campo de batería del piloto (ETS §5.14.2), que es condición operativa y no parte faltante. |
| RF-045 | Con la app del tutor abierta, los cambios de estado de las sesiones y | S | QA-WS-01 a QA-WS-06, QA-NET-09 | — | — | — | — | **No validable** | Canal WebSocket: no implementado. |
| RF-046 | El tutor debe poder consultar las ubicaciones puntuales asociadas a ev | S | QA-WS-07 | — | — | — | — | **No validable** | Historial de ubicaciones puntuales: no implementado. |

## Resumen

| Resultado | RF | % |
|---|---|---|
| Validado | 22 | 52 % |
| Validado (parcial) | 18 | 43 % |
| No validable | 2 | 5 % |
| **Total** | **42** | 100 % |

Los dos RF no validables (RF-045, RF-046) son **Should** y no bloquean la liberación. Los tres **Must** que la bloqueaban (RF-017, RF-018, RF-044) quedaron implementados el 2026-11-23; detalle en el [reporte técnico](../analysis/REPORTE-TECNICO-PRODUCCION.md).
