# Estructura del proyecto — SafeRoute

| Campo | Valor |
|---|---|
| Producto | SafeRoute (aplicación móvil) |
| Documento | Estructura de carpetas y archivos base del proyecto |
| Versión | 1.19 |
| Fecha | 2026-12-21 |
| Responsable | Darvy |
| Arquitectura de referencia | [SDD-SafeRoute.md](docs/sdd/SDD-SafeRoute.md) v0.20 · [ETS-SafeRoute.md](docs/sdd/ETS-SafeRoute.md) v1.15 · [PRD-SafeRoute.md](docs/prd/PRD-SafeRoute.md) v0.5 |

### Historial de cambios

| Versión | Fecha | Cambio |
|---|---|---|
| 1.0 | 2026-11-09 | Estructura inicial con carpetas y archivos base. |
| 1.1 | 2026-11-09 | Bootstrap del backend: perfiles `dev`, `qa`, `uat` y `prod`, `Dockerfile`, `docker-compose.yml` con *healthchecks*, seguridad mínima del actuator, migración de la tabla de tareas y prueba de arranque. |
| 1.2 | 2026-11-09 | Migraciones Flyway del esquema completo (`V1` a `V4` y `R__cat_event_type`) y prueba `FlywayMigrationsTest`. |
| 1.3 | 2026-11-09 | Modelo de dominio: 9 agregados, 36 eventos de dominio y 6 servicios de dominio en `saferoute-domain`, con 92 pruebas unitarias; reglas de arquitectura con ArchUnit y umbral de cobertura con JaCoCo. |
| 1.4 | 2026-11-09 | Cuenta y autenticación (RF-001 a RF-006): `AccountService` con sus puertos y DTO en `saferoute-application`; adaptadores JPA, Argon2id, JWT ES256, verificación de Google y correo SMTP en `saferoute-infrastructure`; migración `V5` y aviso de privacidad de prueba en `db/dev`; 57 pruebas nuevas, incluida una de integración con Testcontainers. |
| 1.5 | 2026-11-09 | Grupo familiar y menores (RF-010 a RF-014): `FamilyService`, sus puertos y DTO; repositorio de menores, revocación del dispositivo y programación de `data-erasure` en `saferoute-infrastructure`; primeros controladores REST, validación de JWT y problem+json en `saferoute-api`; se retiran MapStruct y los paquetes vacíos `mapper` y `converter`; 53 pruebas nuevas (33 de servicio, 3 de integración y 17 HTTP). |
| 1.6 | 2026-11-09 | Menores y vinculación (RF-014 a RF-016, RF-019): `ChildService` con sus puertos; repositorio de dispositivos, generador de códigos, límite de intentos y QR con ZXing en `saferoute-infrastructure`; migración `V6`; `DevicePairingController` público; se retira el puerto `DeviceAccessRevoker`; 35 pruebas nuevas. |
| 1.7 | 2026-11-11 | Destinos (RF-020 a RF-028): `DestinationService` y `DeviceService` con sus puertos; entidades y repositorio de destinos y `JpaGeofenceSyncStore` en `saferoute-infrastructure`; migración `V7`; `DestinationController`, `DeviceController` y el paquete `openapi` en `saferoute-api`; contrato `docs/api/openapi.yaml`; 41 pruebas nuevas. |
| 1.8 | 2026-11-11 | Vigilancia (RF-030 a RF-037): `SafetyEventService` y `WatchSessionService` con sus puertos; repositorios de sesiones, eventos de seguridad y eventos del dispositivo, bloqueo por menor y programación de tareas de sesión en `saferoute-infrastructure`; `POST /device/events` en `saferoute-api`; tareas `VigilanceTasks` y `SchedulerConfiguration` en `saferoute-worker` (primeras clases y pruebas del Worker); 49 pruebas nuevas. |
| 1.9 | 2026-11-11 | Notificaciones (RF-038 a RF-042): `NotificationService` y sus puertos; repositorios de notificaciones, preferencias y tokens, `FcmPushSender`, `LogPushSender` y `NotificationConfiguration` en `saferoute-infrastructure`; `NotificationController` en `saferoute-api`; tareas `dispatch-notification` y `device-silence-check` en `saferoute-worker`; en `android/`, `core/notifications` (servicio FCM, canales, texto y registro del token), `PushTokenApi`, `AuthInterceptor`, `AccessTokenProvider` y `NetworkModule`, sin compilar; 49 pruebas nuevas en el backend y 5 clases de prueba en Android. |

| 1.10 | 2026-11-11 | Historial, panel y estadísticas (RF-043, RF-051, RF-052, RF-055): `HistoryService`, `DashboardService`, el puerto `SafetyEventQueries` y `TimeZones` en `saferoute-application`; `JpaSafetyEventQueries` y `HistoryConfiguration` en `saferoute-infrastructure`; `HistoryController`, `DashboardController` y sus DTO en `saferoute-api`; en `android/`, `feature/dashboard`, `feature/events`, la caché Room de `core/data`, `DataModule`, layouts, menú e íconos, sin compilar; 26 pruebas nuevas en el backend y 10 clases de prueba en Android. |
| 1.11 | 2026-11-14 | Fase 1 del modo tutor: `ProfileService`, `PreferenceService` y `PrivacyNoticeCatalog` en `saferoute-application`; `ProfileConfiguration` en `saferoute-infrastructure`; `AuthController`, `MeController`, `PrivacyController` y sus DTO en `saferoute-api`; en `android/`, `core/account`, sesión cifrada y renovación de tokens en `core/auth` y `core/network`, `feature/auth`, `feature/children`, `feature/destinations`, `feature/family`, `feature/settings`, `RowAdapter` y `Navigator`, layouts e íconos, y pruebas JVM, MockWebServer y Robolectric con Hilt (`testing/`); 13 pruebas nuevas en el backend y 94 en Android. |
| 1.12 | 2026-11-23 | Validación QA: `docs/qa/` (plan, estrategia, matriz RF-001 a RF-046 y reporte E2E); `saferoute-api/src/test/java/.../e2e/SafeRouteE2ETest` con RestAssured; en `android/`, `src/sharedTest` (servidor simulado y módulo de Hilt compartidos), `src/androidTest` con `HiltTestRunner` y `TutorFlowEspressoTest`. |
| 1.13 | 2026-11-23 | Preparación para producción: modo menor en `android/.../feature/childmode` (datos, *workers*, asistente de permisos y aviso permanente) y `core/di/ChildModeModule`; `RetryInterceptor` y `TokenHolder`; en el backend, `VerificationService` (RF-044), migración `V8__partition_maintenance.sql`, `CircuitBreakerPushSender`, `CachedPrivacyNotices`, `AuthRateLimitFilter` y los adaptadores de `location_request` y `location_sample`; reporte `docs/analysis/REPORTE-TECNICO-PRODUCCION.md`. |
| 1.14 | 2026-11-24 | App Android completa: `res/navigation/nav_graph.xml` (Navigation Component), `feature/inbox` (Eventos), `AccountLinkFragment`, `GoogleIdTokenSource` y `core/di/AuthModule`, `FamilyMapper`, geocercas y cola offline del modo menor (`PlayGeofenceRegistrar`, `GeofenceBroadcastReceiver`, `GeofenceSyncWorker`, `DeviceEventsWorker`, `BootReceiver`, `DeviceEventEntity`), `StartupFragment`; pruebas `InboxViewModelTest`, `AccountLinkViewModelTest`, `GeofenceDataTest` y `NavigationEspressoTest`. |
| 1.15 | 2026-11-24 | Release 1.0.0: `CHANGELOG.md`, `docs/release/` (`DEPLOYMENT_GUIDE.md`, `RELEASE_NOTES.md`), `android/keystore.properties.example`, versión en `android/gradle.properties`, reglas de R8 en `app/proguard-rules.pro` y `RobolectricSdkTest`. Llaves, `keystore.properties`, APK y AAB quedan fuera de git. |
| 1.16 | 2026-12-21 | Ejemplos del contrato OpenAPI: `OpenApiExamples` y `resources/openapi/examples.json` en `saferoute-api`, y `OpenApiExamplesTest` (ETS v1.14 §3.1). |
| 1.17 | 2026-12-21 | `ResponseSchemaRequirements` y su prueba en `saferoute-api/openapi` (ETS v1.15 §3.8, C-11). |
| 1.18 | 2026-12-21 | `docs/tickets/` con el índice y los tickets T-001 (retención de 30 días), T-002 (RF-035) y T-003 (editor de destino sobre mapa) (prompt #33). |
| 1.19 | 2026-12-21 | `infrastructure/local/scenarios/simulate_geofence.py` y `test_simulate_geofence.py` (prompt #34); `__pycache__/` y `*.pyc` en `.gitignore`. |
---

## 1. Propósito

Este documento muestra la estructura inicial del repositorio y explica de qué parte de la arquitectura sale cada carpeta. La estructura contiene **solo carpetas y archivos base**: configuración de build, puntos de entrada, descripción de cada paquete, plantillas de configuración y el bootstrap técnico del backend (salud, seguridad mínima, empaquetado y ambiente local). El modelo de dominio está implementado, igual que la cuenta y la autenticación (`AccountService`, sin controladores todavía) el grupo familiar (`FamilyService`), los menores con la vinculación de su dispositivo (`ChildService`) los destinos con su sincronización (`DestinationService`, `DeviceService`) la vigilancia con sus eventos de seguridad (`WatchSessionService`, `SafetyEventService`) y las notificaciones (`NotificationService`), todos con su API REST, y las tareas del Worker. En Android están escritos los avisos (`core/notifications`), todavía sin compilar; el resto de los casos de uso todavía no tiene lógica.

## 2. Vista general

| Carpeta | Contenido | Referencia |
|---|---|---|
| `backend/` | Proyecto Maven multimódulo en Java 25 + Spring Boot 4.1: dominio, aplicación, infraestructura, API, Worker y pruebas de arquitectura. | SDD §4 |
| `android/` | Proyecto Gradle de la app Android en Java: un módulo `app` con los paquetes `core`, `shared` y `feature`. | SDD §5 |
| `infrastructure/` | Ambiente local con contenedores, observabilidad, plantillas de servidores y lista de licencias permitidas. | SDD §3.3, §14.4, §15 |
| `docs/` | PRD, SDD, ETS, matriz de trazabilidad, tickets del MVP y registros de IA. | — |
| `testing/` | Vectores de prueba compartidos entre backend y app para el cálculo de geocercas. | ETS §1.4.5 |

## 3. Árbol completo

```text
saferoute-app/
├── android/
│   ├── app/
│   │   ├── src/
│   │   │   ├── androidTest/
│   │   │   │   └── java/
│   │   │   │       └── mx/
│   │   │   │           └── saferoute/
│   │   │   │               └── app/
│   │   │   │                   ├── ChildModeEspressoTest.java
│   │   │   │                   ├── HiltTestRunner.java
│   │   │   │                   ├── NavigationEspressoTest.java
│   │   │   │                   └── TutorFlowEspressoTest.java
│   │   │   ├── local/
│   │   │   │   ├── res/
│   │   │   │   │   └── xml/
│   │   │   │   │       └── network_security_config.xml
│   │   │   │   └── AndroidManifest.xml
│   │   │   ├── main/
│   │   │   │   ├── java/
│   │   │   │   │   └── mx/
│   │   │   │   │       └── saferoute/
│   │   │   │   │           └── app/
│   │   │   │   │               ├── core/
│   │   │   │   │               │   ├── account/
│   │   │   │   │               │   │   ├── AccountApi.java
│   │   │   │   │               │   │   ├── AccountDtos.java
│   │   │   │   │               │   │   ├── AccountMapper.java
│   │   │   │   │               │   │   ├── AccountRemote.java
│   │   │   │   │               │   │   ├── AccountRepository.java
│   │   │   │   │               │   │   ├── package-info.java
│   │   │   │   │               │   │   ├── Preference.java
│   │   │   │   │               │   │   ├── PrivacyNotice.java
│   │   │   │   │               │   │   ├── Profile.java
│   │   │   │   │               │   │   └── PushRegistration.java
│   │   │   │   │               │   ├── auth/
│   │   │   │   │               │   │   ├── AccessTokenProvider.java
│   │   │   │   │               │   │   ├── CurrentFamilyGroup.java
│   │   │   │   │               │   │   ├── EncryptedKeyValueStore.java
│   │   │   │   │               │   │   ├── KeyValueStore.java
│   │   │   │   │               │   │   ├── package-info.java
│   │   │   │   │               │   │   ├── Session.java
│   │   │   │   │               │   │   ├── SessionManager.java
│   │   │   │   │               │   │   ├── TokenHolder.java
│   │   │   │   │               │   │   └── TokenRefresher.java
│   │   │   │   │               │   ├── data/
│   │   │   │   │               │   │   ├── AppExecutors.java
│   │   │   │   │               │   │   ├── ChildStatusEntity.java
│   │   │   │   │               │   │   ├── DashboardDao.java
│   │   │   │   │               │   │   ├── DashboardSummaryEntity.java
│   │   │   │   │               │   │   ├── DestinationNameEntity.java
│   │   │   │   │               │   │   ├── DeviceEventDao.java
│   │   │   │   │               │   │   ├── DeviceEventEntity.java
│   │   │   │   │               │   │   ├── EventDao.java
│   │   │   │   │               │   │   ├── EventEntity.java
│   │   │   │   │               │   │   ├── Loaded.java
│   │   │   │   │               │   │   ├── LoadError.java
│   │   │   │   │               │   │   ├── Outcome.java
│   │   │   │   │               │   │   ├── package-info.java
│   │   │   │   │               │   │   ├── RoomNameDirectory.java
│   │   │   │   │               │   │   └── SafeRouteDatabase.java
│   │   │   │   │               │   ├── di/
│   │   │   │   │               │   │   ├── AuthModule.java
│   │   │   │   │               │   │   ├── ChildModeModule.java
│   │   │   │   │               │   │   ├── DataModule.java
│   │   │   │   │               │   │   ├── NetworkModule.java
│   │   │   │   │               │   │   └── package-info.java
│   │   │   │   │               │   ├── location/
│   │   │   │   │               │   │   └── package-info.java
│   │   │   │   │               │   ├── network/
│   │   │   │   │               │   │   ├── ApiCalls.java
│   │   │   │   │               │   │   ├── AuthInterceptor.java
│   │   │   │   │               │   │   ├── package-info.java
│   │   │   │   │               │   │   ├── PushTokenApi.java
│   │   │   │   │               │   │   ├── RemoteException.java
│   │   │   │   │               │   │   ├── RetryInterceptor.java
│   │   │   │   │               │   │   └── TokenAuthenticator.java
│   │   │   │   │               │   ├── notifications/
│   │   │   │   │               │   │   ├── AlertChannel.java
│   │   │   │   │               │   │   ├── AlertKind.java
│   │   │   │   │               │   │   ├── AlertMessage.java
│   │   │   │   │               │   │   ├── AlertText.java
│   │   │   │   │               │   │   ├── AlertTextBuilder.java
│   │   │   │   │               │   │   ├── NameDirectory.java
│   │   │   │   │               │   │   ├── NotificationChannels.java
│   │   │   │   │               │   │   ├── NotificationRenderer.java
│   │   │   │   │               │   │   ├── package-info.java
│   │   │   │   │               │   │   ├── PushRetryPolicy.java
│   │   │   │   │               │   │   ├── PushTokenRegistrar.java
│   │   │   │   │               │   │   ├── PushTokenWorker.java
│   │   │   │   │               │   │   └── SafeRouteMessagingService.java
│   │   │   │   │               │   ├── permissions/
│   │   │   │   │               │   │   └── package-info.java
│   │   │   │   │               │   ├── realtime/
│   │   │   │   │               │   │   └── package-info.java
│   │   │   │   │               │   └── package-info.java
│   │   │   │   │               ├── feature/
│   │   │   │   │               │   ├── auth/
│   │   │   │   │               │   │   ├── data/
│   │   │   │   │               │   │   │   ├── CredentialManagerGoogleIdTokenSource.java
│   │   │   │   │               │   │   │   ├── GoogleIdTokenSource.java
│   │   │   │   │               │   │   │   └── package-info.java
│   │   │   │   │               │   │   └── ui/
│   │   │   │   │               │   │       ├── AccountLinkFragment.java
│   │   │   │   │               │   │       ├── AccountLinkUiState.java
│   │   │   │   │               │   │       ├── AccountLinkViewModel.java
│   │   │   │   │               │   │       ├── AppScreen.java
│   │   │   │   │               │   │       ├── AuthFragment.java
│   │   │   │   │               │   │       ├── AuthUiState.java
│   │   │   │   │               │   │       ├── AuthViewModel.java
│   │   │   │   │               │   │       ├── ConsentFragment.java
│   │   │   │   │               │   │       ├── CredentialRules.java
│   │   │   │   │               │   │       ├── MainUiState.java
│   │   │   │   │               │   │       ├── MainViewModel.java
│   │   │   │   │               │   │       └── package-info.java
│   │   │   │   │               │   ├── childmode/
│   │   │   │   │               │   │   ├── data/
│   │   │   │   │               │   │   │   ├── BootReceiver.java
│   │   │   │   │               │   │   │   ├── ChildModeApi.java
│   │   │   │   │               │   │   │   ├── ChildModeDtos.java
│   │   │   │   │               │   │   │   ├── ChildModeMapper.java
│   │   │   │   │               │   │   │   ├── ChildModeRemote.java
│   │   │   │   │               │   │   │   ├── ChildModeRepository.java
│   │   │   │   │               │   │   │   ├── ChildModeScheduler.java
│   │   │   │   │               │   │   │   ├── ChildStatusNotifier.java
│   │   │   │   │               │   │   │   ├── DeviceEventQueue.java
│   │   │   │   │               │   │   │   ├── DeviceEventsWorker.java
│   │   │   │   │               │   │   │   ├── DevicePushTokenWorker.java
│   │   │   │   │               │   │   │   ├── DeviceSession.java
│   │   │   │   │               │   │   │   ├── DeviceSessionStore.java
│   │   │   │   │               │   │   │   ├── DeviceTokenRefresher.java
│   │   │   │   │               │   │   │   ├── FusedLocationSource.java
│   │   │   │   │               │   │   │   ├── GeofenceBroadcastReceiver.java
│   │   │   │   │               │   │   │   ├── GeofenceConfig.java
│   │   │   │   │               │   │   │   ├── GeofenceIds.java
│   │   │   │   │               │   │   │   ├── GeofenceRegistrar.java
│   │   │   │   │               │   │   │   ├── GeofenceSpec.java
│   │   │   │   │               │   │   │   ├── GeofenceSyncWorker.java
│   │   │   │   │               │   │   │   ├── HeartbeatWorker.java
│   │   │   │   │               │   │   │   ├── LocationReading.java
│   │   │   │   │               │   │   │   ├── LocationRequestWorker.java
│   │   │   │   │               │   │   │   ├── LocationSource.java
│   │   │   │   │               │   │   │   ├── package-info.java
│   │   │   │   │               │   │   │   ├── PermissionChecker.java
│   │   │   │   │               │   │   │   ├── PermissionGuide.java
│   │   │   │   │               │   │   │   ├── PermissionSnapshot.java
│   │   │   │   │               │   │   │   └── PlayGeofenceRegistrar.java
│   │   │   │   │               │   │   └── ui/
│   │   │   │   │               │   │       ├── ChildHomeFragment.java
│   │   │   │   │               │   │       ├── ChildModeUiState.java
│   │   │   │   │               │   │       ├── ChildModeViewModel.java
│   │   │   │   │               │   │       ├── ChildPairingFragment.java
│   │   │   │   │               │   │       └── package-info.java
│   │   │   │   │               │   ├── children/
│   │   │   │   │               │   │   ├── data/
│   │   │   │   │               │   │   │   ├── Child.java
│   │   │   │   │               │   │   │   ├── ChildrenApi.java
│   │   │   │   │               │   │   │   ├── ChildrenDtos.java
│   │   │   │   │               │   │   │   ├── ChildrenRemote.java
│   │   │   │   │               │   │   │   ├── ChildrenRepository.java
│   │   │   │   │               │   │   │   ├── package-info.java
│   │   │   │   │               │   │   │   └── PairingCode.java
│   │   │   │   │               │   │   └── ui/
│   │   │   │   │               │   │       ├── ChildrenFragment.java
│   │   │   │   │               │   │       ├── ChildrenUiState.java
│   │   │   │   │               │   │       ├── ChildrenViewModel.java
│   │   │   │   │               │   │       └── package-info.java
│   │   │   │   │               │   ├── dashboard/
│   │   │   │   │               │   │   ├── data/
│   │   │   │   │               │   │   │   ├── ChildState.java
│   │   │   │   │               │   │   │   ├── ChildStatus.java
│   │   │   │   │               │   │   │   ├── Dashboard.java
│   │   │   │   │               │   │   │   ├── DashboardApi.java
│   │   │   │   │               │   │   │   ├── DashboardDtos.java
│   │   │   │   │               │   │   │   ├── DashboardMapper.java
│   │   │   │   │               │   │   │   ├── DashboardRemote.java
│   │   │   │   │               │   │   │   ├── DashboardRepository.java
│   │   │   │   │               │   │   │   ├── EventCounts.java
│   │   │   │   │               │   │   │   ├── NamedOption.java
│   │   │   │   │               │   │   │   ├── package-info.java
│   │   │   │   │               │   │   │   ├── Statistics.java
│   │   │   │   │               │   │   │   └── StatisticsPeriod.java
│   │   │   │   │               │   │   └── ui/
│   │   │   │   │               │   │       ├── ChildStatusAdapter.java
│   │   │   │   │               │   │       ├── DashboardFormatter.java
│   │   │   │   │               │   │       ├── DashboardFragment.java
│   │   │   │   │               │   │       ├── DashboardUiState.java
│   │   │   │   │               │   │       ├── DashboardViewModel.java
│   │   │   │   │               │   │       ├── package-info.java
│   │   │   │   │               │   │       └── StatisticsAdapter.java
│   │   │   │   │               │   ├── destinations/
│   │   │   │   │               │   │   ├── data/
│   │   │   │   │               │   │   │   ├── Destination.java
│   │   │   │   │               │   │   │   ├── DestinationDtos.java
│   │   │   │   │               │   │   │   ├── DestinationForm.java
│   │   │   │   │               │   │   │   ├── DestinationsApi.java
│   │   │   │   │               │   │   │   ├── DestinationsRemote.java
│   │   │   │   │               │   │   │   ├── DestinationsRepository.java
│   │   │   │   │               │   │   │   └── package-info.java
│   │   │   │   │               │   │   └── ui/
│   │   │   │   │               │   │       ├── DestinationEditorFragment.java
│   │   │   │   │               │   │       ├── DestinationsFragment.java
│   │   │   │   │               │   │       ├── DestinationsUiState.java
│   │   │   │   │               │   │       ├── DestinationsViewModel.java
│   │   │   │   │               │   │       ├── package-info.java
│   │   │   │   │               │   │       └── ScheduleFormatter.java
│   │   │   │   │               │   ├── events/
│   │   │   │   │               │   │   ├── data/
│   │   │   │   │               │   │   │   ├── EventType.java
│   │   │   │   │               │   │   │   ├── HistoryApi.java
│   │   │   │   │               │   │   │   ├── HistoryDto.java
│   │   │   │   │               │   │   │   ├── HistoryEvent.java
│   │   │   │   │               │   │   │   ├── HistoryFilter.java
│   │   │   │   │               │   │   │   ├── HistoryMapper.java
│   │   │   │   │               │   │   │   ├── HistoryPage.java
│   │   │   │   │               │   │   │   ├── HistoryRemote.java
│   │   │   │   │               │   │   │   ├── HistoryRepository.java
│   │   │   │   │               │   │   │   └── package-info.java
│   │   │   │   │               │   │   └── ui/
│   │   │   │   │               │   │       ├── EventTypeLabels.java
│   │   │   │   │               │   │       ├── HistoryAdapter.java
│   │   │   │   │               │   │       ├── HistoryFragment.java
│   │   │   │   │               │   │       ├── HistoryUiState.java
│   │   │   │   │               │   │       ├── HistoryViewModel.java
│   │   │   │   │               │   │       └── package-info.java
│   │   │   │   │               │   ├── family/
│   │   │   │   │               │   │   ├── data/
│   │   │   │   │               │   │   │   ├── FamilyApi.java
│   │   │   │   │               │   │   │   ├── FamilyDtos.java
│   │   │   │   │               │   │   │   ├── FamilyGroup.java
│   │   │   │   │               │   │   │   ├── FamilyMapper.java
│   │   │   │   │               │   │   │   ├── FamilyRemote.java
│   │   │   │   │               │   │   │   ├── FamilyRepository.java
│   │   │   │   │               │   │   │   ├── GroupDetail.java
│   │   │   │   │               │   │   │   └── package-info.java
│   │   │   │   │               │   │   └── ui/
│   │   │   │   │               │   │       ├── FamilyFragment.java
│   │   │   │   │               │   │       ├── FamilyUiState.java
│   │   │   │   │               │   │       ├── FamilyViewModel.java
│   │   │   │   │               │   │       ├── GroupPickerFragment.java
│   │   │   │   │               │   │       └── package-info.java
│   │   │   │   │               │   ├── inbox/
│   │   │   │   │               │   │   ├── data/
│   │   │   │   │               │   │   │   ├── InboxApi.java
│   │   │   │   │               │   │   │   ├── InboxDtos.java
│   │   │   │   │               │   │   │   ├── InboxEntry.java
│   │   │   │   │               │   │   │   ├── InboxMapper.java
│   │   │   │   │               │   │   │   ├── InboxPage.java
│   │   │   │   │               │   │   │   ├── InboxRemote.java
│   │   │   │   │               │   │   │   ├── InboxRepository.java
│   │   │   │   │               │   │   │   └── package-info.java
│   │   │   │   │               │   │   └── ui/
│   │   │   │   │               │   │       ├── InboxAdapter.java
│   │   │   │   │               │   │       ├── InboxFragment.java
│   │   │   │   │               │   │       ├── InboxUiState.java
│   │   │   │   │               │   │       ├── InboxViewModel.java
│   │   │   │   │               │   │       └── package-info.java
│   │   │   │   │               │   ├── location/
│   │   │   │   │               │   │   ├── data/
│   │   │   │   │               │   │   │   └── package-info.java
│   │   │   │   │               │   │   └── ui/
│   │   │   │   │               │   │       └── package-info.java
│   │   │   │   │               │   ├── settings/
│   │   │   │   │               │   │   ├── data/
│   │   │   │   │               │   │   │   └── package-info.java
│   │   │   │   │               │   │   └── ui/
│   │   │   │   │               │   │       ├── package-info.java
│   │   │   │   │               │   │       ├── PreferenceAdapter.java
│   │   │   │   │               │   │       ├── SettingsFragment.java
│   │   │   │   │               │   │       ├── SettingsUiState.java
│   │   │   │   │               │   │       └── SettingsViewModel.java
│   │   │   │   │               │   └── package-info.java
│   │   │   │   │               ├── shared/
│   │   │   │   │               │   ├── map/
│   │   │   │   │               │   │   └── package-info.java
│   │   │   │   │               │   ├── ui/
│   │   │   │   │               │   │   ├── ErrorMessages.java
│   │   │   │   │               │   │   ├── HistoryNavigator.java
│   │   │   │   │               │   │   ├── LoadErrorMessages.java
│   │   │   │   │               │   │   ├── Navigator.java
│   │   │   │   │               │   │   ├── package-info.java
│   │   │   │   │               │   │   ├── RowAdapter.java
│   │   │   │   │               │   │   └── StartupFragment.java
│   │   │   │   │               │   ├── util/
│   │   │   │   │               │   │   └── package-info.java
│   │   │   │   │               │   └── package-info.java
│   │   │   │   │               ├── DeepLinks.java
│   │   │   │   │               ├── MainActivity.java
│   │   │   │   │               └── SafeRouteApplication.java
│   │   │   │   ├── res/
│   │   │   │   │   ├── drawable/
│   │   │   │   │   │   ├── ic_children.xml
│   │   │   │   │   │   ├── ic_history.xml
│   │   │   │   │   │   ├── ic_home.xml
│   │   │   │   │   │   ├── ic_place.xml
│   │   │   │   │   │   ├── ic_settings.xml
│   │   │   │   │   │   └── unread_dot.xml
│   │   │   │   │   ├── layout/
│   │   │   │   │   │   ├── activity_main.xml
│   │   │   │   │   │   ├── dialog_child.xml
│   │   │   │   │   │   ├── dialog_pairing.xml
│   │   │   │   │   │   ├── fragment_account_link.xml
│   │   │   │   │   │   ├── fragment_auth.xml
│   │   │   │   │   │   ├── fragment_child_home.xml
│   │   │   │   │   │   ├── fragment_child_pairing.xml
│   │   │   │   │   │   ├── fragment_consent.xml
│   │   │   │   │   │   ├── fragment_dashboard.xml
│   │   │   │   │   │   ├── fragment_destination_editor.xml
│   │   │   │   │   │   ├── fragment_history.xml
│   │   │   │   │   │   ├── fragment_list.xml
│   │   │   │   │   │   ├── fragment_settings.xml
│   │   │   │   │   │   ├── item_child_status.xml
│   │   │   │   │   │   ├── item_history_event.xml
│   │   │   │   │   │   ├── item_inbox_entry.xml
│   │   │   │   │   │   ├── item_preference.xml
│   │   │   │   │   │   ├── item_row.xml
│   │   │   │   │   │   └── item_statistics_bucket.xml
│   │   │   │   │   ├── menu/
│   │   │   │   │   │   └── main_navigation.xml
│   │   │   │   │   ├── navigation/
│   │   │   │   │   │   └── nav_graph.xml
│   │   │   │   │   └── values/
│   │   │   │   │       ├── strings.xml
│   │   │   │   │       └── themes.xml
│   │   │   │   └── AndroidManifest.xml
│   │   │   ├── sharedTest/
│   │   │   │   └── java/
│   │   │   │       └── mx/
│   │   │   │           └── saferoute/
│   │   │   │               └── app/
│   │   │   │                   └── testing/
│   │   │   │                       ├── FakeBackend.java
│   │   │   │                       ├── InMemoryKeyValueStore.java
│   │   │   │                       └── TestAppModule.java
│   │   │   └── test/
│   │   │       ├── java/
│   │   │       │   └── mx/
│   │   │       │       └── saferoute/
│   │   │       │           └── app/
│   │   │       │               ├── core/
│   │   │       │               │   ├── account/
│   │   │       │               │   │   └── AccountRepositoryTest.java
│   │   │       │               │   ├── auth/
│   │   │       │               │   │   ├── EncryptedKeyValueStoreTest.java
│   │   │       │               │   │   └── SessionManagerTest.java
│   │   │       │               │   ├── data/
│   │   │       │               │   │   ├── FakeDashboardDao.java
│   │   │       │               │   │   ├── FakeEventDao.java
│   │   │       │               │   │   ├── LoadErrorTest.java
│   │   │       │               │   │   └── RoomNameDirectoryTest.java
│   │   │       │               │   ├── network/
│   │   │       │               │   │   └── RemotesHttpTest.java
│   │   │       │               │   └── notifications/
│   │   │       │               │       ├── AlertKindTest.java
│   │   │       │               │       ├── AlertMessageTest.java
│   │   │       │               │       ├── AlertTextBuilderTest.java
│   │   │       │               │       ├── NotificationChannelsTest.java
│   │   │       │               │       ├── NotificationsAndroidTest.java
│   │   │       │               │       └── PushRetryPolicyTest.java
│   │   │       │               ├── feature/
│   │   │       │               │   ├── auth/
│   │   │       │               │   │   └── ui/
│   │   │       │               │   │       ├── AccountLinkViewModelTest.java
│   │   │       │               │   │       ├── AuthViewModelTest.java
│   │   │       │               │   │       └── MainViewModelTest.java
│   │   │       │               │   ├── childmode/
│   │   │       │               │   │   ├── data/
│   │   │       │               │   │   │   ├── ChildModeDataTest.java
│   │   │       │               │   │   │   ├── ChildModeHttpTest.java
│   │   │       │               │   │   │   ├── FusedLocationSourceAccess.java
│   │   │       │               │   │   │   └── GeofenceDataTest.java
│   │   │       │               │   │   ├── ui/
│   │   │       │               │   │   │   └── ChildHomeFragmentAccess.java
│   │   │       │               │   │   └── ChildModeAndroidTest.java
│   │   │       │               │   ├── children/
│   │   │       │               │   │   ├── data/
│   │   │       │               │   │   │   └── ChildrenRepositoryTest.java
│   │   │       │               │   │   └── ui/
│   │   │       │               │   │       └── ChildrenViewModelTest.java
│   │   │       │               │   ├── dashboard/
│   │   │       │               │   │   ├── data/
│   │   │       │               │   │   │   ├── DashboardFixtures.java
│   │   │       │               │   │   │   ├── DashboardMapperTest.java
│   │   │       │               │   │   │   ├── DashboardRepositoryTest.java
│   │   │       │               │   │   │   └── StatisticsTest.java
│   │   │       │               │   │   └── ui/
│   │   │       │               │   │       └── DashboardUiStateTest.java
│   │   │       │               │   ├── destinations/
│   │   │       │               │   │   ├── data/
│   │   │       │               │   │   │   ├── DestinationFormTest.java
│   │   │       │               │   │   │   └── DestinationsRepositoryTest.java
│   │   │       │               │   │   └── ui/
│   │   │       │               │   │       └── DestinationsViewModelTest.java
│   │   │       │               │   ├── events/
│   │   │       │               │   │   ├── data/
│   │   │       │               │   │   │   ├── HistoryFilterTest.java
│   │   │       │               │   │   │   ├── HistoryFixtures.java
│   │   │       │               │   │   │   ├── HistoryMapperTest.java
│   │   │       │               │   │   │   └── HistoryRepositoryTest.java
│   │   │       │               │   │   └── ui/
│   │   │       │               │   │       └── HistoryUiStateTest.java
│   │   │       │               │   ├── family/
│   │   │       │               │   │   ├── data/
│   │   │       │               │   │   │   └── FamilyRepositoryTest.java
│   │   │       │               │   │   └── ui/
│   │   │       │               │   │       └── FamilyViewModelTest.java
│   │   │       │               │   ├── inbox/
│   │   │       │               │   │   └── InboxViewModelTest.java
│   │   │       │               │   └── settings/
│   │   │       │               │       └── ui/
│   │   │       │               │           └── SettingsViewModelTest.java
│   │   │       │               ├── shared/
│   │   │       │               │   └── ui/
│   │   │       │               │       └── ErrorMessagesTest.java
│   │   │       │               ├── testing/
│   │   │       │               │   ├── MainLooper.java
│   │   │       │               │   └── TestGraph.java
│   │   │       │               ├── MainActivityTest.java
│   │   │       │               ├── RobolectricSdkTest.java
│   │   │       │               └── SafeRouteApplicationTest.java
│   │   │       └── resources/
│   │   │           └── robolectric.properties
│   │   ├── build.gradle
│   │   └── proguard-rules.pro
│   ├── e2e/
│   │   └── .gitkeep
│   ├── gradle/
│   │   ├── wrapper/
│   │   │   └── gradle-wrapper.properties
│   │   └── libs.versions.toml
│   ├── build.gradle
│   ├── gradle.properties
│   ├── keystore.properties.example
│   ├── README.md
│   └── settings.gradle
├── backend/
│   ├── saferoute-api/
│   │   ├── src/
│   │   │   ├── main/
│   │   │   │   ├── java/
│   │   │   │   │   └── mx/
│   │   │   │   │       └── saferoute/
│   │   │   │   │           └── api/
│   │   │   │   │               ├── controller/
│   │   │   │   │               │   ├── dto/
│   │   │   │   │               │   │   ├── AuthRequests.java
│   │   │   │   │               │   │   ├── AuthResponse.java
│   │   │   │   │               │   │   ├── ChildResponse.java
│   │   │   │   │               │   │   ├── CreateChildRequest.java
│   │   │   │   │               │   │   ├── CreateInvitationRequest.java
│   │   │   │   │               │   │   ├── DashboardResponse.java
│   │   │   │   │               │   │   ├── DestinationRequest.java
│   │   │   │   │               │   │   ├── DestinationResponse.java
│   │   │   │   │               │   │   ├── DestinationStatusRequest.java
│   │   │   │   │               │   │   ├── DeviceEventsRequest.java
│   │   │   │   │               │   │   ├── DeviceEventsResponse.java
│   │   │   │   │               │   │   ├── DeviceGeofencesResponse.java
│   │   │   │   │               │   │   ├── DeviceLocationRequest.java
│   │   │   │   │               │   │   ├── DevicePairingResponse.java
│   │   │   │   │               │   │   ├── EventCounts.java
│   │   │   │   │               │   │   ├── FamilyGroupDetailResponse.java
│   │   │   │   │               │   │   ├── FamilyGroupSummaryResponse.java
│   │   │   │   │               │   │   ├── HeartbeatRequest.java
│   │   │   │   │               │   │   ├── HeartbeatResponse.java
│   │   │   │   │               │   │   ├── HistoryResponse.java
│   │   │   │   │               │   │   ├── InboxResponse.java
│   │   │   │   │               │   │   ├── InvitationResponse.java
│   │   │   │   │               │   │   ├── MeRequests.java
│   │   │   │   │               │   │   ├── package-info.java
│   │   │   │   │               │   │   ├── PairDeviceRequest.java
│   │   │   │   │               │   │   ├── PairingCodeResponse.java
│   │   │   │   │               │   │   ├── PreferencesResponse.java
│   │   │   │   │               │   │   ├── PrivacyNoticeResponse.java
│   │   │   │   │               │   │   ├── ProfileResponse.java
│   │   │   │   │               │   │   ├── RenameFamilyGroupRequest.java
│   │   │   │   │               │   │   ├── ScheduleRequest.java
│   │   │   │   │               │   │   ├── ScheduleResponse.java
│   │   │   │   │               │   │   ├── StatisticsResponse.java
│   │   │   │   │               │   │   └── UpdateChildRequest.java
│   │   │   │   │               │   ├── AuthController.java
│   │   │   │   │               │   ├── ChildController.java
│   │   │   │   │               │   ├── DashboardController.java
│   │   │   │   │               │   ├── DestinationController.java
│   │   │   │   │               │   ├── DeviceController.java
│   │   │   │   │               │   ├── DevicePairingController.java
│   │   │   │   │               │   ├── FamilyGroupController.java
│   │   │   │   │               │   ├── HistoryController.java
│   │   │   │   │               │   ├── InvitationController.java
│   │   │   │   │               │   ├── MeController.java
│   │   │   │   │               │   ├── NotificationController.java
│   │   │   │   │               │   ├── package-info.java
│   │   │   │   │               │   └── PrivacyController.java
│   │   │   │   │               ├── error/
│   │   │   │   │               │   ├── ApiExceptionHandler.java
│   │   │   │   │               │   ├── CorrelationIdFilter.java
│   │   │   │   │               │   ├── package-info.java
│   │   │   │   │               │   └── ProblemDetails.java
│   │   │   │   │               ├── openapi/
│   │   │   │   │               │   ├── OpenApiConfiguration.java
│   │   │   │   │               │   ├── OpenApiExamples.java
│   │   │   │   │               │   ├── package-info.java
│   │   │   │   │               │   └── ResponseSchemaRequirements.java
│   │   │   │   │               ├── realtime/
│   │   │   │   │               │   └── package-info.java
│   │   │   │   │               ├── security/
│   │   │   │   │               │   ├── AuthRateLimitFilter.java
│   │   │   │   │               │   ├── CurrentDevice.java
│   │   │   │   │               │   ├── CurrentGuardian.java
│   │   │   │   │               │   ├── package-info.java
│   │   │   │   │               │   └── SecurityConfiguration.java
│   │   │   │   │               └── SafeRouteApiApplication.java
│   │   │   │   └── resources/
│   │   │   │       ├── application-dev.yml.example
│   │   │   │       ├── application-prod.yml.example
│   │   │   │       ├── application-qa.yml.example
│   │   │   │       ├── application-uat.yml.example
│   │   │   │       ├── application.yml
│   │   │   │       └── openapi/
│   │   │   │           └── examples.json          Ejemplos del contrato, agregados a openapi.yaml
│   │   │   └── test/
│   │   │       ├── java/
│   │   │       │   └── mx/
│   │   │       │       └── saferoute/
│   │   │       │           └── api/
│   │   │       │               ├── controller/
│   │   │       │               │   ├── dto/
│   │   │       │               │   │   └── ResponseMappersTest.java
│   │   │       │               │   ├── AccountApiIntegrationTest.java
│   │   │       │               │   ├── DestinationApiIntegrationTest.java
│   │   │       │               │   ├── FamilyApiIntegrationTest.java
│   │   │       │               │   ├── HistoryAndDashboardApiIntegrationTest.java
│   │   │       │               │   ├── NotificationApiIntegrationTest.java
│   │   │       │               │   ├── PairingApiIntegrationTest.java
│   │   │       │               │   └── VigilanceApiIntegrationTest.java
│   │   │       │               ├── e2e/
│   │   │       │               │   └── SafeRouteE2ETest.java
│   │   │       │               ├── openapi/
│   │   │       │               │   ├── OpenApiDocumentTest.java
│   │   │       │               │   ├── OpenApiExamplesTest.java
│   │   │       │               │   └── ResponseSchemaRequirementsTest.java
│   │   │       │               ├── security/
│   │   │       │               │   └── AuthRateLimitFilterTest.java
│   │   │       │               └── SafeRouteApiApplicationTests.java
│   │   │       └── resources/
│   │   │           └── application.properties
│   │   └── pom.xml
│   ├── saferoute-application/
│   │   ├── src/
│   │   │   ├── main/
│   │   │   │   └── java/
│   │   │   │       └── mx/
│   │   │   │           └── saferoute/
│   │   │   │               └── application/
│   │   │   │                   ├── dto/
│   │   │   │                   │   ├── AccessToken.java
│   │   │   │                   │   ├── AuthenticationResult.java
│   │   │   │                   │   ├── ChildView.java
│   │   │   │                   │   ├── CreateChildCommand.java
│   │   │   │                   │   ├── DashboardView.java
│   │   │   │                   │   ├── DestinationCommand.java
│   │   │   │                   │   ├── DestinationView.java
│   │   │   │                   │   ├── DeviceCredentials.java
│   │   │   │                   │   ├── DeviceEventBatchResult.java
│   │   │   │                   │   ├── DeviceEventCommand.java
│   │   │   │                   │   ├── DeviceGeofences.java
│   │   │   │                   │   ├── DeviceLocationCommand.java
│   │   │   │                   │   ├── DeviceStatusCommand.java
│   │   │   │                   │   ├── DispatchOutcome.java
│   │   │   │                   │   ├── FamilyGroupDetail.java
│   │   │   │                   │   ├── FamilyGroupSummary.java
│   │   │   │                   │   ├── FamilyMemberView.java
│   │   │   │                   │   ├── GoogleLoginCommand.java
│   │   │   │                   │   ├── GuardianProfile.java
│   │   │   │                   │   ├── HistoryItem.java
│   │   │   │                   │   ├── HistoryPage.java
│   │   │   │                   │   ├── HistoryQuery.java
│   │   │   │                   │   ├── InboxItem.java
│   │   │   │                   │   ├── InboxPage.java
│   │   │   │                   │   ├── IssuedInvitation.java
│   │   │   │                   │   ├── IssuedPairingCode.java
│   │   │   │                   │   ├── package-info.java
│   │   │   │                   │   ├── PairDeviceCommand.java
│   │   │   │                   │   ├── PreferenceView.java
│   │   │   │                   │   ├── PrivacyNoticeView.java
│   │   │   │                   │   ├── RegisterGuardianCommand.java
│   │   │   │                   │   ├── ScheduleCommand.java
│   │   │   │                   │   ├── ScheduleView.java
│   │   │   │                   │   ├── StatisticsBucket.java
│   │   │   │                   │   ├── StatisticsView.java
│   │   │   │                   │   ├── TokenPair.java
│   │   │   │                   │   ├── UpdateChildCommand.java
│   │   │   │                   │   └── VerificationOutcome.java
│   │   │   │                   ├── port/
│   │   │   │                   │   ├── AccountMailer.java
│   │   │   │                   │   ├── AccountToken.java
│   │   │   │                   │   ├── AccountTokenPurpose.java
│   │   │   │                   │   ├── AccountTokenStore.java
│   │   │   │                   │   ├── ChildLock.java
│   │   │   │                   │   ├── ChildRepository.java
│   │   │   │                   │   ├── DataErasureScheduler.java
│   │   │   │                   │   ├── DestinationRepository.java
│   │   │   │                   │   ├── DeviceEventOutcome.java
│   │   │   │                   │   ├── DeviceEventRecord.java
│   │   │   │                   │   ├── DeviceEventStore.java
│   │   │   │                   │   ├── DeviceRepository.java
│   │   │   │                   │   ├── DomainEventPublisher.java
│   │   │   │                   │   ├── ExternalLoginRepository.java
│   │   │   │                   │   ├── FamilyGroupRepository.java
│   │   │   │                   │   ├── GeofenceSyncStore.java
│   │   │   │                   │   ├── GoogleIdentity.java
│   │   │   │                   │   ├── GoogleIdentityVerifier.java
│   │   │   │                   │   ├── GuardianRepository.java
│   │   │   │                   │   ├── LocationRequestStore.java
│   │   │   │                   │   ├── LocationSampleStore.java
│   │   │   │                   │   ├── NotificationPreferenceRepository.java
│   │   │   │                   │   ├── NotificationRepository.java
│   │   │   │                   │   ├── NotificationTaskScheduler.java
│   │   │   │                   │   ├── OpaqueTokenGenerator.java
│   │   │   │                   │   ├── package-info.java
│   │   │   │                   │   ├── PairingAttemptLimiter.java
│   │   │   │                   │   ├── PairingCodeGenerator.java
│   │   │   │                   │   ├── PasswordHasher.java
│   │   │   │                   │   ├── PrincipalType.java
│   │   │   │                   │   ├── PrivacyNoticeCatalog.java
│   │   │   │                   │   ├── PrivacyNoticeRepository.java
│   │   │   │                   │   ├── PushMessage.java
│   │   │   │                   │   ├── PushResult.java
│   │   │   │                   │   ├── PushSender.java
│   │   │   │                   │   ├── PushTokenRepository.java
│   │   │   │                   │   ├── QrCodeRenderer.java
│   │   │   │                   │   ├── RefreshToken.java
│   │   │   │                   │   ├── RefreshTokenStore.java
│   │   │   │                   │   ├── SafetyEventQueries.java
│   │   │   │                   │   ├── SafetyEventRepository.java
│   │   │   │                   │   ├── SessionTaskScheduler.java
│   │   │   │                   │   ├── TokenService.java
│   │   │   │                   │   ├── UnitOfWork.java
│   │   │   │                   │   ├── VerificationTaskScheduler.java
│   │   │   │                   │   └── WatchSessionRepository.java
│   │   │   │                   ├── service/
│   │   │   │                   │   ├── AccountService.java
│   │   │   │                   │   ├── AccountSettings.java
│   │   │   │                   │   ├── ChildService.java
│   │   │   │                   │   ├── ChildSettings.java
│   │   │   │                   │   ├── DashboardService.java
│   │   │   │                   │   ├── DestinationService.java
│   │   │   │                   │   ├── DeviceService.java
│   │   │   │                   │   ├── FamilyService.java
│   │   │   │                   │   ├── HistoryService.java
│   │   │   │                   │   ├── NotificationService.java
│   │   │   │                   │   ├── package-info.java
│   │   │   │                   │   ├── PreferenceService.java
│   │   │   │                   │   ├── ProfileService.java
│   │   │   │                   │   ├── SafetyEventService.java
│   │   │   │                   │   ├── VerificationService.java
│   │   │   │                   │   └── WatchSessionService.java
│   │   │   │                   └── validation/
│   │   │   │                       ├── package-info.java
│   │   │   │                       ├── PasswordPolicy.java
│   │   │   │                       └── TimeZones.java
│   │   │   └── test/
│   │   │       └── java/
│   │   │           └── mx/
│   │   │               └── saferoute/
│   │   │                   └── application/
│   │   │                       ├── service/
│   │   │                       │   ├── AccountServiceFakes.java
│   │   │                       │   ├── AccountServiceTest.java
│   │   │                       │   ├── ChildServiceTest.java
│   │   │                       │   ├── DashboardServiceTest.java
│   │   │                       │   ├── DestinationServiceTest.java
│   │   │                       │   ├── FamilyServiceFakes.java
│   │   │                       │   ├── FamilyServiceTest.java
│   │   │                       │   ├── HistoryServiceTest.java
│   │   │                       │   ├── NotificationServiceTest.java
│   │   │                       │   ├── PreferenceServiceTest.java
│   │   │                       │   ├── ProfileServiceTest.java
│   │   │                       │   ├── SafetyEventServiceTest.java
│   │   │                       │   ├── VerificationServiceTest.java
│   │   │                       │   ├── VigilanceScenario.java
│   │   │                       │   └── WatchSessionServiceTest.java
│   │   │                       └── validation/
│   │   │                           └── PasswordPolicyTest.java
│   │   └── pom.xml
│   ├── saferoute-architecture-tests/
│   │   ├── src/
│   │   │   └── test/
│   │   │       └── java/
│   │   │           └── mx/
│   │   │               └── saferoute/
│   │   │                   └── architecture/
│   │   │                       └── LayerDependenciesTest.java
│   │   └── pom.xml
│   ├── saferoute-domain/
│   │   ├── src/
│   │   │   ├── main/
│   │   │   │   └── java/
│   │   │   │       └── mx/
│   │   │   │           └── saferoute/
│   │   │   │               └── domain/
│   │   │   │                   ├── common/
│   │   │   │                   │   ├── AggregateRoot.java
│   │   │   │                   │   ├── DetectedBy.java
│   │   │   │                   │   ├── DisplayName.java
│   │   │   │                   │   ├── DomainEvent.java
│   │   │   │                   │   ├── GeoPoint.java
│   │   │   │                   │   ├── LocationFix.java
│   │   │   │                   │   ├── package-info.java
│   │   │   │                   │   ├── Result.java
│   │   │   │                   │   └── UuidV7.java
│   │   │   │                   ├── error/
│   │   │   │                   │   ├── ErrorCategory.java
│   │   │   │                   │   ├── ErrorDefinition.java
│   │   │   │                   │   ├── Errors.java
│   │   │   │                   │   ├── package-info.java
│   │   │   │                   │   ├── SemanticException.java
│   │   │   │                   │   └── Severity.java
│   │   │   │                   ├── model/
│   │   │   │                   │   ├── child/
│   │   │   │                   │   │   ├── BirthYear.java
│   │   │   │                   │   │   ├── Child.java
│   │   │   │                   │   │   ├── ChildId.java
│   │   │   │                   │   │   ├── ChildRegistered.java
│   │   │   │                   │   │   ├── ChildRemovalRequested.java
│   │   │   │                   │   │   ├── package-info.java
│   │   │   │                   │   │   ├── PairingCode.java
│   │   │   │                   │   │   └── PairingCodeIssued.java
│   │   │   │                   │   ├── destination/
│   │   │   │                   │   │   ├── Destination.java
│   │   │   │                   │   │   ├── DestinationConfigurationChanged.java
│   │   │   │                   │   │   ├── DestinationCreated.java
│   │   │   │                   │   │   ├── DestinationIcon.java
│   │   │   │                   │   │   ├── DestinationId.java
│   │   │   │                   │   │   ├── DestinationPaused.java
│   │   │   │                   │   │   ├── DestinationRemoved.java
│   │   │   │                   │   │   ├── DestinationResumed.java
│   │   │   │                   │   │   ├── DestinationSchedule.java
│   │   │   │                   │   │   ├── DestinationScheduleId.java
│   │   │   │                   │   │   ├── DestinationStatus.java
│   │   │   │                   │   │   ├── package-info.java
│   │   │   │                   │   │   ├── Radius.java
│   │   │   │                   │   │   ├── Recurrence.java
│   │   │   │                   │   │   └── ToleranceMinutes.java
│   │   │   │                   │   ├── device/
│   │   │   │                   │   │   ├── BatteryLevel.java
│   │   │   │                   │   │   ├── Device.java
│   │   │   │                   │   │   ├── DeviceBatteryLowReported.java
│   │   │   │                   │   │   ├── DeviceId.java
│   │   │   │                   │   │   ├── DeviceInfo.java
│   │   │   │                   │   │   ├── DeviceLocationPermissionRevoked.java
│   │   │   │                   │   │   ├── DevicePaired.java
│   │   │   │                   │   │   ├── DeviceStatusReport.java
│   │   │   │                   │   │   ├── DeviceUnpaired.java
│   │   │   │                   │   │   ├── LocationPermission.java
│   │   │   │                   │   │   ├── package-info.java
│   │   │   │                   │   │   └── PairingStatus.java
│   │   │   │                   │   ├── event/
│   │   │   │                   │   │   ├── DedupKey.java
│   │   │   │                   │   │   ├── package-info.java
│   │   │   │                   │   │   ├── SafetyEvent.java
│   │   │   │                   │   │   ├── SafetyEventId.java
│   │   │   │                   │   │   ├── SafetyEventRecorded.java
│   │   │   │                   │   │   └── SafetyEventType.java
│   │   │   │                   │   ├── family/
│   │   │   │                   │   │   ├── FamilyGroup.java
│   │   │   │                   │   │   ├── FamilyGroupCreated.java
│   │   │   │                   │   │   ├── FamilyGroupId.java
│   │   │   │                   │   │   ├── FamilyOwnershipTransferred.java
│   │   │   │                   │   │   ├── GuardianInvited.java
│   │   │   │                   │   │   ├── GuardianJoinedFamily.java
│   │   │   │                   │   │   ├── GuardianRevoked.java
│   │   │   │                   │   │   ├── Invitation.java
│   │   │   │                   │   │   ├── InvitationId.java
│   │   │   │                   │   │   ├── Membership.java
│   │   │   │                   │   │   ├── MembershipRole.java
│   │   │   │                   │   │   └── package-info.java
│   │   │   │                   │   ├── guardian/
│   │   │   │                   │   │   ├── Consent.java
│   │   │   │                   │   │   ├── ConsentGranted.java
│   │   │   │                   │   │   ├── ConsentRevoked.java
│   │   │   │                   │   │   ├── ConsentScope.java
│   │   │   │                   │   │   ├── Email.java
│   │   │   │                   │   │   ├── Guardian.java
│   │   │   │                   │   │   ├── GuardianDeletionRequested.java
│   │   │   │                   │   │   ├── GuardianEmailVerified.java
│   │   │   │                   │   │   ├── GuardianId.java
│   │   │   │                   │   │   ├── GuardianPasswordChanged.java
│   │   │   │                   │   │   ├── GuardianRegistered.java
│   │   │   │                   │   │   ├── package-info.java
│   │   │   │                   │   │   └── PhoneNumber.java
│   │   │   │                   │   ├── location/
│   │   │   │                   │   │   ├── LocationRequest.java
│   │   │   │                   │   │   ├── LocationRequested.java
│   │   │   │                   │   │   ├── LocationRequestFulfilled.java
│   │   │   │                   │   │   ├── LocationRequestId.java
│   │   │   │                   │   │   ├── LocationRequestReason.java
│   │   │   │                   │   │   ├── LocationRequestStatus.java
│   │   │   │                   │   │   ├── LocationRequestTimedOut.java
│   │   │   │                   │   │   └── package-info.java
│   │   │   │                   │   ├── notification/
│   │   │   │                   │   │   ├── Notification.java
│   │   │   │                   │   │   ├── NotificationId.java
│   │   │   │                   │   │   ├── NotificationPreference.java
│   │   │   │                   │   │   ├── NotificationPriority.java
│   │   │   │                   │   │   ├── NotificationStatus.java
│   │   │   │                   │   │   └── package-info.java
│   │   │   │                   │   ├── session/
│   │   │   │                   │   │   ├── ArrivalOverdue.java
│   │   │   │                   │   │   ├── ArrivalRecorded.java
│   │   │   │                   │   │   ├── DepartureRecorded.java
│   │   │   │                   │   │   ├── DeviceOfflineDetected.java
│   │   │   │                   │   │   ├── DeviceReconnected.java
│   │   │   │                   │   │   ├── package-info.java
│   │   │   │                   │   │   ├── ReturnRecorded.java
│   │   │   │                   │   │   ├── SessionWindow.java
│   │   │   │                   │   │   ├── VerificationFailureOutcome.java
│   │   │   │                   │   │   ├── VigilanceSettings.java
│   │   │   │                   │   │   ├── WatchSession.java
│   │   │   │                   │   │   ├── WatchSessionCancelled.java
│   │   │   │                   │   │   ├── WatchSessionClosed.java
│   │   │   │                   │   │   ├── WatchSessionId.java
│   │   │   │                   │   │   ├── WatchSessionOpened.java
│   │   │   │                   │   │   ├── WatchSessionStateMachine.java
│   │   │   │                   │   │   └── WatchSessionStatus.java
│   │   │   │                   │   └── package-info.java
│   │   │   │                   └── rule/
│   │   │   │                       ├── DestinationAssignmentPolicy.java
│   │   │   │                       ├── DevicePairingService.java
│   │   │   │                       ├── GeofenceEvaluator.java
│   │   │   │                       ├── GeofencePosition.java
│   │   │   │                       ├── NotificationRecipientPolicy.java
│   │   │   │                       ├── package-info.java
│   │   │   │                       ├── PairingOutcome.java
│   │   │   │                       ├── PositionDecision.java
│   │   │   │                       ├── ScheduleWindow.java
│   │   │   │                       └── SessionPositionEvaluator.java
│   │   │   └── test/
│   │   │       └── java/
│   │   │           └── mx/
│   │   │               └── saferoute/
│   │   │                   └── domain/
│   │   │                       ├── error/
│   │   │                       │   └── ErrorsTest.java
│   │   │                       ├── model/
│   │   │                       │   ├── destination/
│   │   │                       │   │   └── DestinationTest.java
│   │   │                       │   ├── device/
│   │   │                       │   │   └── DeviceTest.java
│   │   │                       │   ├── event/
│   │   │                       │   │   └── SafetyEventTest.java
│   │   │                       │   ├── family/
│   │   │                       │   │   └── FamilyGroupTest.java
│   │   │                       │   ├── guardian/
│   │   │                       │   │   └── GuardianTest.java
│   │   │                       │   ├── location/
│   │   │                       │   │   └── LocationRequestTest.java
│   │   │                       │   ├── notification/
│   │   │                       │   │   └── NotificationTest.java
│   │   │                       │   └── session/
│   │   │                       │       ├── VigilanceSettingsTest.java
│   │   │                       │       ├── WatchSessionStateMachineTest.java
│   │   │                       │       └── WatchSessionTest.java
│   │   │                       ├── rule/
│   │   │                       │   ├── DestinationAssignmentPolicyTest.java
│   │   │                       │   ├── DevicePairingServiceTest.java
│   │   │                       │   ├── GeofenceEvaluatorTest.java
│   │   │                       │   ├── NotificationRecipientPolicyTest.java
│   │   │                       │   ├── ScheduleWindowTest.java
│   │   │                       │   └── SessionPositionEvaluatorTest.java
│   │   │                       └── TestData.java
│   │   └── pom.xml
│   ├── saferoute-infrastructure/
│   │   ├── src/
│   │   │   ├── main/
│   │   │   │   ├── java/
│   │   │   │   │   └── mx/
│   │   │   │   │       └── saferoute/
│   │   │   │   │           └── infrastructure/
│   │   │   │   │               ├── config/
│   │   │   │   │               │   ├── AccountConfiguration.java
│   │   │   │   │               │   ├── FamilyConfiguration.java
│   │   │   │   │               │   ├── HistoryConfiguration.java
│   │   │   │   │               │   ├── NotificationConfiguration.java
│   │   │   │   │               │   ├── package-info.java
│   │   │   │   │               │   ├── ProfileConfiguration.java
│   │   │   │   │               │   ├── SafeRouteMailProperties.java
│   │   │   │   │               │   ├── SafeRouteSecurityProperties.java
│   │   │   │   │               │   └── VerificationConfiguration.java
│   │   │   │   │               ├── event/
│   │   │   │   │               │   ├── package-info.java
│   │   │   │   │               │   └── SpringDomainEventPublisher.java
│   │   │   │   │               ├── geocoding/
│   │   │   │   │               │   └── package-info.java
│   │   │   │   │               ├── identity/
│   │   │   │   │               │   ├── Argon2PasswordHasher.java
│   │   │   │   │               │   ├── CaffeinePairingAttemptLimiter.java
│   │   │   │   │               │   ├── JwtTokenService.java
│   │   │   │   │               │   ├── NimbusGoogleIdentityVerifier.java
│   │   │   │   │               │   ├── package-info.java
│   │   │   │   │               │   ├── SecurePairingCodeGenerator.java
│   │   │   │   │               │   ├── Sha256OpaqueTokenGenerator.java
│   │   │   │   │               │   └── ZxingQrCodeRenderer.java
│   │   │   │   │               ├── mail/
│   │   │   │   │               │   ├── DisabledAccountMailer.java
│   │   │   │   │               │   ├── package-info.java
│   │   │   │   │               │   └── SmtpAccountMailer.java
│   │   │   │   │               ├── persistence/
│   │   │   │   │               │   ├── entity/
│   │   │   │   │               │   │   ├── AccountTokenEntity.java
│   │   │   │   │               │   │   ├── ChildEntity.java
│   │   │   │   │               │   │   ├── ConsentEntity.java
│   │   │   │   │               │   │   ├── DestinationChildEntity.java
│   │   │   │   │               │   │   ├── DestinationEntity.java
│   │   │   │   │               │   │   ├── DestinationScheduleEntity.java
│   │   │   │   │               │   │   ├── DeviceEntity.java
│   │   │   │   │               │   │   ├── ExternalLoginEntity.java
│   │   │   │   │               │   │   ├── FamilyGroupEntity.java
│   │   │   │   │               │   │   ├── FamilyMembershipEntity.java
│   │   │   │   │               │   │   ├── GuardianEntity.java
│   │   │   │   │               │   │   ├── InvitationEntity.java
│   │   │   │   │               │   │   ├── NotificationEntity.java
│   │   │   │   │               │   │   ├── package-info.java
│   │   │   │   │               │   │   ├── PairingCodeEntity.java
│   │   │   │   │               │   │   ├── PrivacyNoticeEntity.java
│   │   │   │   │               │   │   ├── RefreshTokenEntity.java
│   │   │   │   │               │   │   └── WatchSessionEntity.java
│   │   │   │   │               │   ├── repository/
│   │   │   │   │               │   │   ├── CachedPrivacyNotices.java
│   │   │   │   │               │   │   ├── JpaAccountTokenStore.java
│   │   │   │   │               │   │   ├── JpaChildRepository.java
│   │   │   │   │               │   │   ├── JpaDestinationRepository.java
│   │   │   │   │               │   │   ├── JpaDeviceEventStore.java
│   │   │   │   │               │   │   ├── JpaDeviceRepository.java
│   │   │   │   │               │   │   ├── JpaExternalLoginRepository.java
│   │   │   │   │               │   │   ├── JpaFamilyGroupRepository.java
│   │   │   │   │               │   │   ├── JpaGeofenceSyncStore.java
│   │   │   │   │               │   │   ├── JpaGuardianRepository.java
│   │   │   │   │               │   │   ├── JpaLocationRequestStore.java
│   │   │   │   │               │   │   ├── JpaLocationSampleStore.java
│   │   │   │   │               │   │   ├── JpaNotificationPreferenceRepository.java
│   │   │   │   │               │   │   ├── JpaNotificationRepository.java
│   │   │   │   │               │   │   ├── JpaPrivacyNoticeRepository.java
│   │   │   │   │               │   │   ├── JpaPushTokenRepository.java
│   │   │   │   │               │   │   ├── JpaRefreshTokenStore.java
│   │   │   │   │               │   │   ├── JpaSafetyEventQueries.java
│   │   │   │   │               │   │   ├── JpaSafetyEventRepository.java
│   │   │   │   │               │   │   ├── JpaWatchSessionRepository.java
│   │   │   │   │               │   │   ├── package-info.java
│   │   │   │   │               │   │   └── PostgresChildLock.java
│   │   │   │   │               │   ├── package-info.java
│   │   │   │   │               │   └── SpringUnitOfWork.java
│   │   │   │   │               ├── push/
│   │   │   │   │               │   ├── CircuitBreakerPushSender.java
│   │   │   │   │               │   ├── FcmPushSender.java
│   │   │   │   │               │   ├── LogPushSender.java
│   │   │   │   │               │   └── package-info.java
│   │   │   │   │               ├── realtime/
│   │   │   │   │               │   └── package-info.java
│   │   │   │   │               └── scheduling/
│   │   │   │   │                   ├── DbSchedulerDataErasureScheduler.java
│   │   │   │   │                   ├── DbSchedulerNotificationTaskScheduler.java
│   │   │   │   │                   ├── DbSchedulerSessionTaskScheduler.java
│   │   │   │   │                   ├── DbSchedulerVerificationTaskScheduler.java
│   │   │   │   │                   ├── package-info.java
│   │   │   │   │                   ├── SessionTaskNames.java
│   │   │   │   │                   └── VerificationTaskIds.java
│   │   │   │   └── resources/
│   │   │   │       └── db/
│   │   │   │           ├── dev/
│   │   │   │           │   └── R__dev_privacy_notice.sql
│   │   │   │           └── migration/
│   │   │   │               ├── R__cat_event_type.sql
│   │   │   │               ├── V0_1__scheduled_tasks.sql
│   │   │   │               ├── V1__initial_schema.sql
│   │   │   │               ├── V2__indexes.sql
│   │   │   │               ├── V3__constraints.sql
│   │   │   │               ├── V4__audit.sql
│   │   │   │               ├── V5__refresh_token_authenticated_at.sql
│   │   │   │               ├── V6__pairing_code_active_hash.sql
│   │   │   │               ├── V7__geofence_config_version.sql
│   │   │   │               └── V8__partition_maintenance.sql
│   │   │   └── test/
│   │   │       ├── java/
│   │   │       │   └── mx/
│   │   │       │       └── saferoute/
│   │   │       │           └── infrastructure/
│   │   │       │               ├── config/
│   │   │       │               │   ├── AccountServiceIntegrationTest.java
│   │   │       │               │   ├── ChildServiceIntegrationTest.java
│   │   │       │               │   ├── DestinationServiceIntegrationTest.java
│   │   │       │               │   ├── FamilyServiceIntegrationTest.java
│   │   │       │               │   ├── HistoryAndDashboardIntegrationTest.java
│   │   │       │               │   ├── JwtKeyGuardTest.java
│   │   │       │               │   ├── NotificationConfigurationTest.java
│   │   │       │               │   ├── NotificationServiceIntegrationTest.java
│   │   │       │               │   └── SafetyEventServiceIntegrationTest.java
│   │   │       │               ├── identity/
│   │   │       │               │   ├── Argon2PasswordHasherTest.java
│   │   │       │               │   ├── CaffeinePairingAttemptLimiterTest.java
│   │   │       │               │   ├── JwtTokenServiceTest.java
│   │   │       │               │   ├── NimbusGoogleIdentityVerifierTest.java
│   │   │       │               │   ├── SecurePairingCodeGeneratorTest.java
│   │   │       │               │   ├── Sha256OpaqueTokenGeneratorTest.java
│   │   │       │               │   └── ZxingQrCodeRendererTest.java
│   │   │       │               ├── mail/
│   │   │       │               │   └── SmtpAccountMailerTest.java
│   │   │       │               ├── persistence/
│   │   │       │               │   ├── CachedPrivacyNoticesTest.java
│   │   │       │               │   └── FlywayMigrationsTest.java
│   │   │       │               ├── push/
│   │   │       │               │   ├── CircuitBreakerPushSenderTest.java
│   │   │       │               │   └── FcmPushSenderTest.java
│   │   │       │               └── InfrastructureTestApplication.java
│   │   │       └── resources/
│   │   │           └── application.properties
│   │   └── pom.xml
│   ├── saferoute-worker/
│   │   ├── src/
│   │   │   ├── main/
│   │   │   │   ├── java/
│   │   │   │   │   └── mx/
│   │   │   │   │       └── saferoute/
│   │   │   │   │           └── worker/
│   │   │   │   │               ├── task/
│   │   │   │   │               │   ├── package-info.java
│   │   │   │   │               │   ├── SchedulerConfiguration.java
│   │   │   │   │               │   └── VigilanceTasks.java
│   │   │   │   │               └── SafeRouteWorkerApplication.java
│   │   │   │   └── resources/
│   │   │   │       ├── application-dev.yml.example
│   │   │   │       ├── application-prod.yml.example
│   │   │   │       ├── application-qa.yml.example
│   │   │   │       ├── application-uat.yml.example
│   │   │   │       └── application.yml
│   │   │   └── test/
│   │   │       ├── java/
│   │   │       │   └── mx/
│   │   │       │       └── saferoute/
│   │   │       │           └── worker/
│   │   │       │               ├── task/
│   │   │       │               │   └── VigilanceTasksTest.java
│   │   │       │               └── SafeRouteWorkerApplicationTests.java
│   │   │       └── resources/
│   │   │           └── application.properties
│   │   └── pom.xml
│   ├── .dockerignore
│   ├── Dockerfile
│   ├── pom.xml
│   └── README.md
├── docs/
│   ├── ai/
│   │   ├── generation-logs.md
│   │   └── prompts-history.md
│   ├── analysis/
│   │   ├── REPORTE-TECNICO-PRODUCCION.md
│   │   └── TRAZABILIDAD.md
│   ├── api/
│   │   └── openapi.yaml
│   ├── prd/
│   │   ├── ETS-SafeRoute.md:Zone.Identifier
│   │   ├── PRD-SafeRoute.md
│   │   └── SDD-SafeRoute.md:Zone.Identifier
│   ├── qa/
│   │   ├── ESTRATEGIA-DE-PRUEBAS.md
│   │   ├── MATRIZ-TRAZABILIDAD-QA.md
│   │   ├── PLAN-DE-PRUEBAS.md
│   │   └── REPORTE-E2E.md
│   ├── release/
│   │   ├── DEPLOYMENT_GUIDE.md
│   │   └── RELEASE_NOTES.md
│   ├── sdd/
│   │   ├── ETS-SafeRoute.md
│   │   └── SDD-SafeRoute.md
│   ├── tickets/
│   │   ├── README.md
│   │   ├── T-001-retencion-30-dias.md
│   │   ├── T-002-rf035-ubicacion-fresca-no-llegada.md
│   │   └── T-003-editor-destino-mapa.md
│   └── README.md
├── infrastructure/
│   ├── ci/
│   │   └── licenses-allowlist.json
│   ├── local/
│   │   ├── data/
│   │   │   └── .gitkeep
│   │   ├── photon/
│   │   │   └── Dockerfile
│   │   ├── scenarios/
│   │   │   ├── README.md
│   │   │   ├── simulate_geofence.py
│   │   │   └── test_simulate_geofence.py
│   │   ├── scripts/
│   │   │   └── README.md
│   │   ├── secrets/
│   │   │   └── .gitkeep
│   │   ├── .env.example
│   │   └── docker-compose.yml
│   ├── observability/
│   │   └── prometheus/
│   │       └── prometheus.yml
│   ├── server/
│   │   ├── caddy/
│   │   │   └── Caddyfile.example
│   │   └── pgbackrest/
│   │       └── pgbackrest.conf.example
│   └── README.md
├── testing/
│   └── geo-test-vectors.json
├── .editorconfig
├── .gitignore
├── CHANGELOG.md
├── Prompts.md
├── README.md
└── TREE.md
```

**Totales:** 827 archivos y 273 carpetas, sin contar `.git` ni las carpetas generadas e ignoradas por git (`target/`, `.gradle/`).

## 4. Correspondencia con la arquitectura

### 4.1 Backend

| Módulo | Paquetes | Depende de | Referencia |
|---|---|---|---|
| `saferoute-domain` | `model`, `common`, `error`, `rule` | Nada de Spring ni JPA (solo JSpecify y el generador de UUID v7) | SDD §4.2, §4.3; ADR-019 |
| `saferoute-application` | `dto`, `port`, `service`, `validation` | `saferoute-domain` | SDD §4.2, §4.4 |
| `saferoute-infrastructure` | `persistence` (`entity`, `repository`), `scheduling`, `push`, `geocoding`, `identity`, `mail`, `realtime`, `config` | `saferoute-application` | SDD §4.2, §4.7, §4.8; ETS §4.3 |
| `saferoute-api` | `controller` (y `controller/dto`), `security`, `error`, `openapi`, `realtime` | `saferoute-infrastructure` | SDD §4.2, §4.13 |
| `saferoute-worker` | `task` | `saferoute-infrastructure` | SDD §4.7 |
| `saferoute-architecture-tests` | `LayerDependenciesTest`: el dominio no usa Spring, JPA ni Jakarta ni conoce las capas exteriores; la aplicación no conoce la infraestructura; los paquetes del dominio no forman ciclos | Todos los módulos, solo en pruebas | SDD §3.1 |

### 4.2 Android

| Paquete | Contenido previsto | Referencia |
|---|---|---|
| `core/network` | `ApiClient`, `AuthInterceptor`, `TokenAuthenticator`, `ProblemParser` | SDD §5.2, §5.6 |
| `core/auth` | `SessionManager`, `SecureTokenStore` | SDD §5.2 |
| `core/location` | Geocercas, receptores y workers del modo Menor, `GeoMath` | SDD §5.5; ETS §2.4 |
| `core/realtime` | `RealtimeClient` (WebSocket, solo modo Tutor) | SDD §4.13 |
| `core/notifications` | `SafeRouteMessagingService`, `NotificationChannels`, `NotificationRenderer` | SDD §10 |
| `core/permissions`, `core/data`, `core/di` | Permisos, Room y módulos de Hilt | SDD §5.2 |
| `shared/ui`, `shared/map`, `shared/util` | Componentes reutilizables, MapLibre, formato | SDD §5.2, §11 |
| `feature/<funcionalidad>/ui` y `/data` | `auth`, `family`, `children`, `dashboard`, `destinations`, `events`, `location`, `settings`, `childmode` | SDD §5.2, §5.4 |

### 4.3 Infraestructura

| Carpeta | Contenido | Referencia |
|---|---|---|
| `local/docker-compose.yml` | PostgreSQL, API y Worker construidos con `backend/Dockerfile` y con *healthchecks* encadenados; Martin, Mailpit; Photon con el perfil `geo`; Prometheus y Grafana con el perfil `observability` | SDD §15.2 |
| `local/photon/Dockerfile` | Imagen de Photon desde el JAR oficial | SDD §11 |
| `local/scripts/`, `local/scenarios/` | Descripción de los scripts y escenarios. `scenarios/simulate_geofence.py` simula los eventos de geocerca del modo Menor contra el API local, con su prueba `test_simulate_geofence.py`. | SDD §15.3, §15.4 |
| `observability/prometheus/` | Recolección de métricas del API y el Worker | SDD §4.11 |
| `server/caddy/`, `server/pgbackrest/` | Plantillas de proxy inverso y respaldos (retención de 21 días) | SDD §3.3, §4.12 |
| `ci/licenses-allowlist.json` | Licencias permitidas y excepciones de SDK gratuitos de Google | SDD §14.4 |

## 5. Decisiones de estructura

| Decisión | Motivo |
|---|---|
| **Android con un solo módulo `app`.** `core`, `shared` y `feature` son paquetes dentro de `app`, no módulos Gradle separados. | Es la estructura que define el SDD §5.2. La regla "un feature no importa de otro" se verificará con ArchUnit, como indica el SDD. Separar en módulos Gradle es posible más adelante si los tiempos de compilación lo justifican. |
| **`infrastructure/` en la raíz** para el ambiente local y las plantillas de servidores. | La solicitud pide esa carpeta; el SDD la llamaba `deploy/local/`. El SDD v0.4.1 se actualizó para usar `infrastructure/local/`. No se confunde con el módulo Maven `saferoute-infrastructure`, que es una capa del backend. |
| **Un `package-info.java` por paquete**, con la responsabilidad del paquete y `@NullMarked`. | Documenta cada capa desde el primer commit y activa la nulabilidad de JSpecify que exige el SDD §16.4, sin agregar lógica. |
| **Configuración base más plantillas `.example` por ambiente.** | Estándar de ambientes de Ryndem: el archivo base tiene defaults cerrados (Swagger y trazas desactivados) y los archivos reales de cada ambiente no se versionan. |
| **Imágenes del backend con `backend/Dockerfile`** multietapa, un argumento `MODULE` para API o Worker. | Solicitud del bootstrap; el SDD v0.5 §4.1 se actualizó (antes preveía Buildpacks). |
| **Perfiles `dev`, `qa`, `uat` y `prod`.** | Decisión del proyecto, registrada en el SDD v0.5 §2.4; se aparta de los valores del estándar de ambientes de Ryndem (`Development`, `Production`). |
| **Actuator en el puerto 8080** con solo `health`, `info` y `prometheus` expuestos, sin autenticar; el proxy bloquea `/actuator/*`. | Las sondas y las métricas se consultan desde la red interna (Docker, Prometheus) y nunca desde internet (SDD §4.11). |
| **Flyway solo en el API**; el Worker arranca cuando el API está sano. | Evita dos procesos migrando a la vez. `V0_1` crea la tabla de db-scheduler; `V1` a `V4` crean el esquema del dominio, sus índices, restricciones y auditoría (ETS §4.2). |
| **Sabores de Android por ambiente** (`local`, `qa`, `uat`, `prod`). | Variante `localDebug` del SDD §15.3; el tráfico HTTP sin TLS solo se permite en `local`. |
| **Versiones fijadas el 2026-11-09** consultando Maven Central, el repositorio de Google y Docker Hub; solo versiones estables. | SDD §13: se fijan al crear el proyecto. Spring Boot 4.1.2 trae JUnit Jupiter 6; el SDD y la ETS se ajustaron. |

## 6. Estado de validación

| Parte | Verificación | Resultado |
|---|---|---|
| Backend | `mvn verify` con Temurin 25.0.5 y Maven 3.9.16 (descargados temporalmente, sin instalar en el sistema) | **BUILD SUCCESS** en los seis módulos: todas las dependencias se resuelven, compila y pasa la verificación de formato de Spotless. |
| Android | Sin verificar | No hay Android SDK en el equipo de generación. Se valida al abrir `android/` en Android Studio. |
| Prueba de arranque | `SafeRouteApiApplicationTests` con Testcontainers y PostgreSQL 18.6 | **Pasa:** el contexto arranca, Flyway aplica `V0_1` y la salud responde `UP`. |
| Docker | `docker compose up --build --wait postgres api worker` | **Los tres contenedores quedan *healthy*.** Liveness, readiness, info y métricas responden `200`; `/actuator/env` y las rutas de negocio responden `401`; cero errores y advertencias en los logs. |
| Migraciones | `FlywayMigrationsTest` con Testcontainers y PostgreSQL 18.6 (9 pruebas) | **Pasa:** se aplican las 6 migraciones, existen las 29 tablas y las particiones, y se cumplen las restricciones, el disparador de `updated_at`, la protección de `audit_log` y el borrado en cascada del agregado. Ninguna clave foránea queda sin índice. |
| Dominio | 92 pruebas unitarias en 17 clases y verificación de cobertura de JaCoCo | **Pasa.** Cobertura de líneas: 95 % en `rule` y 84 % en `model.session` (el build exige ≥ 80 %); 79 % en todo el dominio. |
| Arquitectura | `LayerDependenciesTest` (4 reglas de ArchUnit) | **Pasa.** Detectó un ciclo entre `model.event` y `model.session`, que se corrigió antes de cerrar. |
| Martin, Photon, Mailpit, Prometheus, Grafana | Sin verificar | Requieren los datos de mapas o no forman parte del bootstrap. |

## 7. Qué no incluye

- Casos de uso de la capa de aplicación, adaptadores de infraestructura (entidades JPA, repositorios, FCM, Photon), controladores REST, manejadores de tareas ni pantallas. El dominio sí está implementado.
- Entidades JPA y repositorios: el esquema existe en la base, pero el código que lo mapea (ETS §4.3) no se ha implementado.
- Pruebas: dominio, migraciones, arquitectura y arranque; los casos funcionales de extremo a extremo están especificados en la ETS §5.
- Wrappers de build: el de Maven se genera con `mvn wrapper:wrapper` y el de Gradle con `gradle wrapper` (la versión 9.9.0 ya está fijada).
- Scripts del ambiente local y pipeline de CI: descritos, pendientes de implementar (la plataforma de CI es la pregunta abierta PT-08 del SDD).
- Archivos con secretos: `google-services.json`, `.env` y `application-<ambiente>.yml` reales se excluyen en `.gitignore`.

## 8. Próximos pasos

1. Abrir `android/` en Android Studio, generar el wrapper de Gradle y confirmar que el proyecto sincroniza con AGP 9.5.1.
2. Generar el wrapper de Maven.
3. Implementar la capa de aplicación (casos de uso y puertos) sobre el dominio, y los adaptadores de persistencia con las entidades JPA de la ETS §4.3 (Hibernate valida el mapeo al arrancar con `ddl-auto: validate`).
4. Agregar a ArchUnit la regla de que un feature de Android no importa de otro (SDD §5.2).
5. Dar de alta el repositorio en los estándares de Ryndem (`/ryndem-standards:adopt`, SDD §16.1).
