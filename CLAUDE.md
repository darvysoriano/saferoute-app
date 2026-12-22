# CLAUDE.md — SafeRoute

Guía para trabajar en este repositorio. Responde y documenta en español. Este archivo resume los documentos vigentes; si algo de aquí contradice a `docs/`, aplica la sección 4.

> **No uses el README anterior a diciembre de 2026 ni ningún material que mencione Flutter, React Native, Node/Express, Firestore o MongoDB.** Esa arquitectura no se construyó.

---

## 1. Resumen del producto y alcance MVP

SafeRoute avisa a los tutores cuando un menor **llega** a un destino y cuando **sale** de él dentro de la ventana de vigilancia. También avisa cuando **no llega** a la hora esperada.

**Flujo de referencia para cada ticket:** un tutor, un menor vinculado y un destino con radio y ventana horaria. Verifica siempre ese flujo primero.

> El alcance real del MVP es más amplio ([PRD](docs/prd/PRD-SafeRoute.md) §3.1) y ya está implementado: grupo familiar con varios tutores y menores, varios destinos por menor (máximo 10 activos, RF-026) y alertas de estado del dispositivo. No simplifiques el modelo a «1 tutor, 1 menor, 1 destino».

**Principios de producto (PRD §1.4).** Úsalos para decidir:

- **Eventos, no vigilancia.**
  - No agregues rastreo continuo, trayectos ni envío periódico de ubicación.
  - La ubicación solo se lee ante una transición de geocerca, en la verificación de RF-044 o en una consulta bajo demanda.
- **Pocas alertas, pero confiables.**
  - Ante la duda, no alertes: una falsa alarma cuesta más que un aviso con un minuto de retraso.
  - Respeta la deduplicación: una llegada por destino, menor y ventana (RF-031).
- **Cero fricción para el menor:** tras vincularse, su teléfono no requiere interacción.
- **Privacidad por diseño:** datos mínimos, 30 días de retención y aviso permanente en el teléfono del menor (RF-018).

**Reglas que no debes cambiar sin un cambio en el PRD:**

| Regla | Valor | Fuente |
|---|---|---|
| Radio del destino | 100 a 1000 m, 150 por defecto | RF-021 |
| Llegada | Permanencia ≥ 60 s dentro de la geocerca, en la ventana | RF-030 |
| Salida | Fuera del radio + 50 m de histéresis durante ≥ 3 min, tras una llegada | RF-032 |
| No llegada | Hora esperada + tolerancia (5–60 min, 15 por defecto), y antes una lectura fresca | RF-034, RF-035 |
| Verificación periódica | Cada 20 min dentro de la ventana | RF-044 |
| Clasificación de una lectura | `INSIDE` / `OUTSIDE` / `AMBIGUOUS` / `INSUFFICIENT_ACCURACY`; precisión máxima 150 m, margen 50 m. `AMBIGUOUS` no cambia el estado. | ETS §1.4 |

**Fuera del MVP (PRD §3.2):** iOS, dispositivos sin Google Play Services, trayectos, botón de pánico, chat, versión web y monetización. No los implementes.

---

## 2. Stack tecnológico oficial

| Capa | Usa | Evita |
|---|---|---|
| App | Android nativo en **Java 17** con **vistas XML** y ViewBinding, Material Design 3, MVVM, Hilt, Navigation Component, Retrofit, Moshi, OkHttp, Room y WorkManager. `minSdk` 29, `targetSdk` 36, `compileSdk` 37. | Kotlin, Jetpack Compose, Flutter, React Native |
| Ubicación | **Geocercas en el dispositivo** con `GeofencingClient` de Play Services (DWELL en el radio, EXIT en radio + 50 m) y lecturas puntuales con `FusedLocationProviderClient` | Servicios en primer plano permanentes, GPS continuo |
| Push | **FCM** con mensajes de datos: el texto se arma en el dispositivo y el payload no lleva datos personales (RNF-PRI-07) | Mensajes de notificación de FCM con nombres o coordenadas |
| Backend | **Java 25**, **Spring Boot 4.1**, Spring Security con JWT ES256 y springdoc OpenAPI 3.1 | Node/Express, frameworks reactivos |
| Base de datos | **PostgreSQL 18** con migraciones **Flyway** y particiones mensuales en `device_event` y `location_sample` | Firestore, MongoDB, Redis, brokers de mensajería |
| Cola de tareas | **PostgreSQL como cola** con db-scheduler (tabla `scheduled_tasks`). La tarea se crea en la misma transacción que el cambio de estado (ADR-005). | RabbitMQ, Kafka, colas en memoria |
| Pruebas | JUnit 5, Mockito, AssertJ, Testcontainers, RestAssured, ArchUnit y JaCoCo en el backend; JUnit 4, Robolectric, MockWebServer y Espresso en la app | — |

---

## 3. Arquitectura y convenciones

### Backend: monolito modular hexagonal (SDD §2.2, §4.2–4.3)

- **Módulos Maven:** `saferoute-domain` → `saferoute-application` → `saferoute-infrastructure` → `saferoute-api` y `saferoute-worker`. `saferoute-architecture-tests` verifica las dependencias con ArchUnit.
- **Dos puntos de entrada:** el **API** (REST) y el **Worker** (manejadores de db-scheduler). Ambos delegan en los servicios de `application`.

| Capa | Pon aquí | No pongas aquí |
|---|---|---|
| `domain` | Agregados, invariantes, reglas puras (`GeofenceEvaluator`, `WatchSessionStateMachine`), catálogo `Errors` | Spring, JPA, HTTP, `Clock` del sistema |
| `application` | Casos de uso, transacciones (`UnitOfWork`), puertos, DTO | Implementaciones de infraestructura |
| `infrastructure` | Adaptadores: JPA, db-scheduler, FCM, JWT, correo | Reglas de negocio |
| `api` / `worker` | Controllers y manejadores de tareas que traducen y delegan | Reglas de negocio, `try/catch` para traducir errores |

- **Entidades JPA:** viven en `infrastructure/persistence` y se mapean a mano al dominio (`Agregado.rehydrate(...)`). El dominio no conoce JPA.
- **Concurrencia:** usa el candado consultivo por menor (`ChildLock`) en todo cambio de sesión. Publica los eventos de dominio **después** del commit.

### App Android (SDD §5.2)

- **Paquetes:**
  - `core/`: red, sesión, datos (Room), notificaciones y DI.
  - `shared/`: UI y utilidades comunes.
  - `feature/<funcionalidad>/{data,ui}`: auth, family, children, destinations, dashboard, events, inbox, settings y childmode.
- **Dependencias:** un feature **no importa** clases de otro feature; lo compartido sube a `core` o `shared`.
- **Capas de un feature:**
  - `data/`: API de Retrofit, `*Dtos`, `*Remote`, `*Mapper` y `*Repository`.
  - `ui/`: Fragment, ViewModel, `*UiState` inmutable y adaptadores.
- **Hilos:** los repositorios son bloqueantes y se llaman desde `AppExecutors.io()`. No hagas trabajo en el hilo principal.
- **Navegación:** un solo grafo (`res/navigation/nav_graph.xml`). `MainViewModel` decide la pantalla raíz, y los fragmentos navegan mediante la interfaz `Navigator`.

### Nomenclatura (SDD §16.3–16.4, §6.1)

- **Idioma:**
  - En inglés: identificadores, rutas de API, propiedades JSON, tablas y columnas.
  - En español: comentarios, Javadoc, logs, textos al usuario y la prosa de los nombres de prueba.
  - No mezcles idiomas en un identificador.
- **Java:** Google Java Style, aplicado con Spotless en el backend. Clases `PascalCase`, métodos `camelCase` y constantes `UPPER_SNAKE_CASE`. DTO como `record` en el backend. Nulabilidad con JSpecify (`@NullMarked` por paquete).
- **Reloj:** inyecta `java.time.Clock`; nunca uses `Instant.now()` ni `System.currentTimeMillis()` en la lógica.
- **SQL:**
  - `snake_case` en singular. PK `<tabla>_id uuid`.
  - Campos `created_at`, `updated_at` e `is_active`. Catálogos con prefijo `cat_`.
  - Restricciones con nombre (`pk_`, `fk_`, `uq_`, `ck_`, `ix_`).
- **Pruebas:** nombre `<unidad>_<escenarioEnEspañol>_<resultado>`, por ejemplo `isInside_precisionMayorAlMargen_usaMargenMaximo`.
- **DTO de Android:** nómbralos `*Dto` o ponlos dentro de una clase `*Dtos`. Las reglas de R8 solo conservan esos nombres; si no los sigues, el release envía JSON vacío.

### Manejo de errores (SDD §4.9)

- **Catálogo único** `Errors` con códigos `PREFIJO-NNN` (`AUT`, `FAM`, `CHD`, `DEV`, `DST`, `SES`, `LOC`, `NTF`, `PRV`, `VAL`, `INF`, `INT`, `UNX`). No declares códigos en línea; `ErrorsTest` verifica que sean únicos.
- **Flujo esperado:** `Result<T>` (`Success` | `Failure`).
- **Flujo inesperado:** `SemanticException` con su `ErrorDefinition`.
- **HTTP:** `ProblemDetail` (RFC 9457) con `code` y `correlationId`.
- **App:** extrae solo el `code` (`ApiCalls`) y tradúcelo en `ErrorMessages`. No muestres ni registres el cuerpo del error.
- **Logs:** nunca registres tokens, correos, nombres ni coordenadas (RNF-SEG-08).

### Licencias (PRD §3.4, SDD §14)

- **Usa** solo componentes OSI permisivos (Apache 2.0, MIT, BSD, PostgreSQL, EPL, MPL) o servicios de Google gratuitos sin facturación: FCM, Play Services Location e Identity.
- **Evita** cualquier cosa de pago o *source-available*: Google Maps SDK o Places, Mapbox v10+, Liquibase 5+, Redis 7.4+, Elasticsearch, Vault (BSL) y Docker Desktop en empresa.
- **Antes de agregar una dependencia,** verifica su licencia y regístrala en el SDD §13–14.

### Seguridad

- **Secretos:** ninguno en git. Solo se versionan plantillas `.example`.
- **Firma de la app:** fuera del repositorio (`keystore.properties`); `*.jks` y `*.keystore` están ignorados.
- **Autorización:** por operación en el servidor. Comprueba siempre que el tutor pertenece al grupo del recurso (`FAM-004`).

---

## 4. Fuentes de verdad

| Tema | Fuente | Nota |
|---|---|---|
| Qué debe hacer el sistema | [`docs/prd/PRD-SafeRoute.md`](docs/prd/PRD-SafeRoute.md) | RF, RNF, CU y CA |
| Cómo se diseña | [`docs/sdd/SDD-SafeRoute.md`](docs/sdd/SDD-SafeRoute.md) | Arquitectura, ADR, flujos (§8 llegada, §9 verificación), estándares (§16) |
| Detalle técnico y QA | [`docs/sdd/ETS-SafeRoute.md`](docs/sdd/ETS-SafeRoute.md) | Reglas de geocerca (§1.4), contratos (§3), DDL y entidades (§4), casos de prueba (§5) |
| Modelo de datos | **Migraciones Flyway** en `backend/saferoute-infrastructure/src/main/resources/db/migration/` | Es el esquema vigente; ETS §4 y SDD §6 lo describen |
| Contrato del API | [`docs/api/openapi.yaml`](docs/api/openapi.yaml) | Se genera desde el código y `OpenApiDocumentTest` falla si no coincide; regenéralo con `-Dopenapi.update=true` |
| Trazabilidad | [`docs/analysis/TRAZABILIDAD.md`](docs/analysis/TRAZABILIDAD.md) y [`docs/qa/MATRIZ-TRAZABILIDAD-QA.md`](docs/qa/MATRIZ-TRAZABILIDAD-QA.md) | RF → CU → entidades → endpoints → Android → pruebas, con su estado |
| Release | [`docs/release/DEPLOYMENT_GUIDE.md`](docs/release/DEPLOYMENT_GUIDE.md), [`CHANGELOG.md`](CHANGELOG.md) | Versión, firma, R8 y verificación |
| Estructura | [`TREE.md`](TREE.md) | Árbol completo con el origen de cada carpeta |

**Si dos fuentes no coinciden:**

1. **No elijas en silencio.** Señala la discrepancia al usuario con las rutas y secciones exactas.
2. **El requisito lo define el PRD; el comportamiento actual, el código y sus pruebas.** Si el código cumple el PRD y el documento de diseño quedó atrás, corrige el documento. Si el código contradice el PRD, es un defecto: corrígelo con una prueba que falle antes.
3. **Al cambiar un documento,** sube su versión y agrega una fila a su historial de cambios. Actualiza también la matriz de trazabilidad.
4. **Nunca edites una migración ya aplicada:** crea una nueva `V<n>__descripcion.sql`.

**Discrepancias conocidas entre la documentación y el repositorio** (no las uses como instrucciones):

- **Wrappers:** el SDD §15.5 menciona `./mvnw`, `./gradlew` y `maestro test e2e/`, pero no hay wrappers ni flujos de Maestro (`android/e2e/` está vacío). Usa `mvn` y `gradle` 9.9 instalados. `[PENDIENTE DE CONFIRMAR]` si se agregan los wrappers.
- **Scripts locales:** el SDD §15.3–15.4 cita `seed.sh`, `fetch-map-data.sh` y la automatización en `infrastructure/local/scenarios/`. De ellos solo existe `scenarios/simulate_geofence.py` (eventos de geocerca contra el API); los demás solo tienen su `README.md`. `[PENDIENTE DE CONFIRMAR]`
- **Intervalos en `dev`:** el SDD §15.4 dice que los intervalos (verificación, tolerancia, sin conexión) se acortan en el perfil `dev`, pero son constantes en `VigilanceSettings`. `[PENDIENTE DE CONFIRMAR]`
- **Vectores de geocercas:** la ETS §1.4.5 dice que `testing/geo-test-vectors.json` verifica el backend y la app, y que la app tiene `GeoMath`; hoy ninguna prueba lee ese archivo y la app no clasifica lecturas (lo hace el servidor). `[PENDIENTE DE CONFIRMAR]`
- **Estándares de Ryndem:** el SDD §16.1 pide adoptarlos, pero no existe `.claude/ryndem.json`. `[PENDIENTE DE CONFIRMAR]`
- **Checkstyle y StrictMode:** el SDD §16.4 los exige, pero no están configurados (Spotless solo existe en el backend). `[PENDIENTE DE CONFIRMAR]`
- **Pendientes del PRD:** RF-045 (WebSocket), RF-046, RF-050, RF-062 y RF-063 no están implementados. El SDD los describe (`RealtimeService`, `LocationRequestService`, etc.) como diseño, no como código existente.

---

## 5. Flujo de trabajo con tickets y pruebas

### Al tomar un ticket

1. **Identifica el RF.** Usa el o los RF del PRD; si el ticket no tiene uno, pídelo. El sistema de tickets es `[PENDIENTE DE CONFIRMAR]`.
2. **Ubica el RF en `TRAZABILIDAD.md`:** su caso de uso, entidades, endpoint, pantalla y casos QA de la ETS §5.
3. **Lee el código existente** del módulo (servicio en `application/service`, controller y feature de Android) antes de escribir. Respeta los patrones que ya existen.
4. **Escribe primero la prueba** de la regla (dominio o servicio). Si corriges un defecto, la prueba debe fallar antes del arreglo.
5. **Implementa por capas:** dominio → aplicación → infraestructura → API o Worker → Android.
6. **Si cambias el contrato,** regenera `openapi.yaml`.
7. **Si cambias el esquema,** crea una migración nueva y ajusta `FlywayMigrationsTest`.
8. **Actualiza la documentación:**
   - SDD y ETS si cambió el diseño, cada uno con una fila en su historial.
   - `TRAZABILIDAD.md` y la matriz QA con el estado del RF y sus pruebas.
   - `TREE.md` si agregaste archivos o carpetas.
9. **Registra el prompt** en `docs/ai/prompts-history.md` (fila de índice y sección con el texto exacto) y en `docs/ai/generation-logs.md` (hora de término, archivos C/M, duración y observaciones).
10. **Commit:** con el ID del RF en el scope, según `ryndem-process`. El formato exacto es `[PENDIENTE DE CONFIRMAR]`. No hagas commit ni push sin que te lo pidan.

### Simular geocercas y ubicación sin salir a la calle

| Nivel | Cómo |
|---|---|
| Dominio y servicios (JVM) | `VigilanceScenario` en `saferoute-application/src/test`: reloj controlable (`at(Instant)`), `openWindow()`, eventos `dwellInside()` / `exitOutside()` y `send(...)`. Úsalo para llegada, salida, reingreso, no llegada y verificación (`VerificationServiceTest`). Controla siempre el reloj y la zona horaria, incluido el horario de verano. |
| API e integración | `SafeRouteE2ETest` (RestAssured con Testcontainers): vincula un dispositivo y envía `POST /api/v1/device/events` (`GEOFENCE_DWELL`, `GEOFENCE_EXIT`) y `POST /api/v1/device/locations`. El API no ejecuta db-scheduler: dispara las tareas llamando al servicio correspondiente (`openSession`, `handleVerificationDue`, …). |
| Contra el API local | `infrastructure/local/scenarios/simulate_geofence.py` (`setup` y luego `run full --replay`): simula al menor con cola sin conexión, reintentos y validación de ventana e histéresis, y compara el historial con el PRD. Con `curl`: obtén el token de dispositivo con `POST /api/v1/device/pair` y envía los eventos con coordenadas dentro del radio (llegada) o a más de radio + 50 m + precisión (salida). Respeta los tiempos de RF-030 y RF-032 con `occurredAt`. |
| App (Robolectric y Espresso) | `FakeBackend` y `TestAppModule` (`src/sharedTest`) sustituyen la red, la ubicación (`backend.location`) y las geocercas (`backend.geofences`). `GeofenceDataTest` construye el `Intent` de Play Services con DWELL, EXIT y `GEOFENCE_NOT_AVAILABLE`. |
| Emulador | Ubicación simulada con `adb emu geo fix <lon> <lat>` o una ruta GPX desde los controles extendidos. Espera 60–90 s para la llegada y 3–4 min para la salida. La verificación (20 min) y el aviso de sin conexión (30 min) no se pueden acortar hoy: `[PENDIENTE DE CONFIRMAR]`. |

### Antes de dar una tarea por cerrada

```bash
# Backend (JDK 25). Usa siempre clean: el compilador de VS Code puede dejar clases rotas en target/.
cd backend
mvn -B -ntp spotless:apply
mvn -B -ntp clean verify                    # unitarias, ArchUnit, Testcontainers, E2E, JaCoCo
mvn -B -ntp clean verify -Dopenapi.update=true   # solo si cambió el contrato; versiona openapi.yaml

# App (Gradle 9.9, JDK 17+)
cd android
gradle :app:testLocalDebugUnitTest :app:jacocoCoverageVerification   # JVM + Robolectric, cobertura ≥ 80 %
gradle :app:testLocalDebugUnitTest -ProbolectricSdk=34               # y 35, 36 si tocaste permisos, notificaciones o servicios del sistema
gradle :app:connectedLocalDebugAndroidTest                           # Espresso, si cambiaste pantallas o navegación
gradle :app:assembleLocalRelease                                     # si agregaste DTO o dependencias (R8)
```

**Para cerrar, verifica que:**

- [ ] Todo esté en verde; no desactives ni borres pruebas para lograrlo.
- [ ] La cobertura cumpla los umbrales: ≥ 80 % en `domain/rule` y `domain/model/session` (build del backend) y ≥ 80 % en la app.
- [ ] Haya pruebas nuevas nombradas `<unidad>_<escenario>_<resultado>` y que cubran el camino feliz y los errores con su código.
- [ ] No haya `TODO` ni `FIXME` sin ticket, ni secretos o datos personales en código, logs o pruebas.
- [ ] La documentación y la trazabilidad estén actualizadas y el prompt registrado en `docs/ai/`.
