# Plan de pruebas — SafeRoute (RF-001 a RF-046)

| Campo | Valor |
|---|---|
| Producto | SafeRoute (aplicación móvil y backend) |
| Documento | Plan de pruebas (estructura basada en IEEE 829) |
| Versión | 1.0 |
| Fecha | 2026-11-23 |
| Responsable | QA Lead |
| Relacionados | [Estrategia](ESTRATEGIA-DE-PRUEBAS.md) · [Matriz](MATRIZ-TRAZABILIDAD-QA.md) · [Reporte E2E](REPORTE-E2E.md) · ETS §5 |

## 1. Alcance

**Incluido.** Requerimientos funcionales RF-001 a RF-046 del PRD v0.5, agrupados en las áreas pedidas:

| Área | RF | Componentes |
|---|---|---|
| Registro | RF-001, RF-002, RF-005, RF-010 | `AuthController`, `AccountService`, `AuthFragment` |
| Login y sesión | RF-001, RF-002 | `/auth/login`, `/auth/refresh`, `/auth/logout`, `SessionManager`, `TokenAuthenticator` |
| Recuperación de contraseña | RF-004 | `/auth/password/forgot`, `/auth/password/reset` |
| Verificación y eliminación de cuenta | RF-003, RF-006 | `/auth/email/verify`, `DELETE /me` |
| Grupo familiar | RF-010 a RF-013 | `FamilyService`, `FamilyFragment`, `GroupPickerFragment` |
| Menor | RF-014, RF-018 | `ChildService`, `ChildrenFragment` |
| Dispositivos | RF-015 a RF-017, RF-019 | `/device/pair`, `/device/heartbeat`, `/device/geofences` |
| Destinos | RF-020 a RF-028 | `DestinationService`, `DestinationsFragment`, `DestinationEditorFragment` |
| Watch sessions | RF-024, RF-028, RF-030 a RF-035, RF-044 | `WatchSessionService`, `WatchSessionStateMachine`, tareas del Worker |
| Eventos | RF-030 a RF-037 | `SafetyEventService`, `POST /device/events` |
| Notificaciones | RF-038 a RF-042 | `NotificationService`, `SafeRouteMessagingService` |
| Dashboard | RF-043, RF-045 (y RF-055 como complemento) | `DashboardService`, `DashboardFragment` |
| Configuraciones | RF-053, RF-054, RF-060, RF-061 (complemento de las áreas anteriores) | `MeController`, `SettingsFragment` |

**Excluido.** Requerimientos no funcionales de rendimiento, carga y batería (requieren el piloto de campo, ETS §5.14.2); el modo menor de la app (no implementado); RF-050 en adelante salvo donde complementan un flujo.

## 2. Elementos a probar

| Elemento | Versión |
|---|---|
| Backend `saferoute-*` | 0.1.0-SNAPSHOT (Java 25, Spring Boot 4) |
| App Android `mx.saferoute.app.local` | 0.1.0, variante `localDebug`, compileSdk 37 |
| Base de datos | PostgreSQL 18.6 con migraciones V1 a V7 |

## 3. Enfoque

Ver la [estrategia](ESTRATEGIA-DE-PRUEBAS.md). Resumen por área:

| Área | Unidad | Integración (Testcontainers) | E2E API (RestAssured) | Android (JUnit/Mockito/Robolectric) | E2E UI (Espresso) |
|---|---|---|---|---|---|
| Registro y login | `AccountServiceTest` | `AccountServiceIntegrationTest`, `AccountApiIntegrationTest` | E2E-AUT-01 a 03 | `AccountRepositoryTest`, `AuthViewModelTest` | registro, inicio de sesión |
| Recuperación | `AccountServiceTest.PasswordReset` | `AccountApiIntegrationTest` | E2E-AUT-05 | `AuthViewModelTest` | recuperación |
| Verificación y baja | `AccountServiceTest` | idem | E2E-AUT-04, E2E-AUT-06 | `SettingsViewModelTest` | — |
| Grupo familiar | `FamilyServiceTest` | `FamilyApiIntegrationTest` | E2E-FAM-01 | `FamilyViewModelTest`, `MainViewModelTest` | selector de grupo, revocación |
| Menor y dispositivo | `ChildServiceTest` | `PairingApiIntegrationTest` | E2E-CHD-01 | `ChildrenViewModelTest` | alta y código QR |
| Destinos | `DestinationServiceTest`, `ScheduleWindowTest` | `DestinationApiIntegrationTest` | E2E-DST-01 | `DestinationFormTest`, `DestinationsViewModelTest` | alta y pausa |
| Watch sessions y eventos | `WatchSessionTest`, `SafetyEventServiceTest` | `VigilanceApiIntegrationTest`, `VigilanceTasksTest` | E2E-EVT-01, E2E-EVT-02 | — | — |
| Notificaciones | `NotificationServiceTest` | `NotificationApiIntegrationTest` | E2E-EVT-01, E2E-EVT-02 | `NotificationsAndroidTest` | — |
| Estado del dispositivo y panel | `DashboardServiceTest` | `HistoryAndDashboardApiIntegrationTest` | E2E-DEV-01 | `DashboardUiStateTest` | panel e historial |
| Configuraciones | `ProfileServiceTest`, `PreferenceServiceTest` | `AccountApiIntegrationTest` | E2E-CFG-01 | `SettingsViewModelTest` | preferencias, cierre de sesión |

## 4. Criterios

**Entrada.** El código compila (`mvn clean verify`, `assembleLocalDebug`); Docker disponible; emulador arrancado para Espresso.

**Aprobación de un caso.** El resultado coincide con el esperado de la ETS §5 y del PRD; en E2E también el código HTTP y el `code` del problem+json.

**Salida.**
1. 100 % de las pruebas automatizadas aprobadas.
2. Cobertura ≥ 80 % en backend y app.
3. Ningún defecto crítico o alto abierto.
4. Cada RF Must de RF-001 a RF-046 validado de forma automatizada, o marcado explícitamente como no implementado con su riesgo aceptado por Producto.

**Suspensión.** Falla de infraestructura (Docker, emulador) o un defecto que bloquee más del 30 % de los casos de un área.

## 5. Entregables

| Entregable | Ubicación |
|---|---|
| Estrategia y plan | `docs/qa/` |
| Matriz RF-001 a RF-046 | [MATRIZ-TRAZABILIDAD-QA.md](MATRIZ-TRAZABILIDAD-QA.md) |
| Pruebas E2E del API (RestAssured) | `backend/saferoute-api/src/test/java/mx/saferoute/api/e2e/SafeRouteE2ETest.java` |
| Pruebas de UI (Espresso) | `android/app/src/androidTest/java/mx/saferoute/app/TutorFlowEspressoTest.java` |
| Reporte E2E | [REPORTE-E2E.md](REPORTE-E2E.md) |

## 6. Roles

| Rol | Responsabilidad |
|---|---|
| QA Lead | Plan, estrategia, matriz, reporte y criterio de salida |
| Desarrollo | Pruebas de unidad e integración; corrección de defectos |
| Producto | Aceptación de riesgos de los RF no implementados |

## 7. Riesgos y contingencias

| Riesgo | Impacto | Contingencia |
|---|---|---|
| Modo menor sin implementar | RF-017, RF-018 y la parte de dispositivo de RF-030, RF-032, RF-036 no se validan de punta a punta | Validar el servidor con eventos simulados del dispositivo; programar la fase 2 |
| RF-044 a RF-046 sin implementar | Requerimientos Must/Should sin validar | Bloquean la liberación del MVP según la ETS §5.14.8 |
| Dependencia de la hora | Falsos negativos en E2E | Zona horaria dinámica |
