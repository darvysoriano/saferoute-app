# SDD — SafeRoute

| Campo | Valor |
|---|---|
| Producto | SafeRoute (aplicación móvil) |
| Documento | Software Design Document |
| Versión | 0.20 |
| Estado | Borrador para revisión |
| Fecha | 2026-12-21 |
| Responsable | Darvy |
| Documento de origen | [PRD-SafeRoute.md](../prd/PRD-SafeRoute.md) v0.5 |
| Documentos relacionados | [ETS-SafeRoute.md](ETS-SafeRoute.md) v1.14: requisitos detallados, contratos OpenAPI, protocolo WebSocket, DDL y plan de QA · [TRAZABILIDAD.md](../analysis/TRAZABILIDAD.md) v1.2 |

### Historial de cambios

| Versión | Fecha | Cambio |
|---|---|---|
| 0.1 | 2026-10-20 | Versión inicial: React Native, .NET, Azure SQL, Azure Service Bus, Google Maps. |
| 0.2 | 2026-10-20 | Rediseño con **Java** y **componentes gratuitos sin costo de licencia**: Android nativo en Java, Spring Boot, PostgreSQL, cola de tareas sobre PostgreSQL, FCM, OpenStreetMap con teselas y geocodificador autoalojados. Se agregan el análisis de licenciamiento (§14) y la guía de ejecución local (§15). iOS sale del alcance del MVP. |
| 0.3 | 2026-10-22 | Alineación con la ETS: canal WebSocket para la app del tutor (§4.13, ADR-017), uso breve de Foreground Service vía WorkManager (ADR-018), historial de ubicaciones puntuales (`GET /locations/history/{childId}`), tarea `partition-maintenance`, `child_id` en `location_sample`, nuevos códigos de error, UUID v7 generados en la aplicación y cifrado en reposo autoalojado. |
| 0.4 | 2026-11-09 | Corrección de los hallazgos de la matriz de trazabilidad: tabla `account_token` (H-03); tarea `data-erasure` y retención de respaldos ≤ 30 días (H-04); caducidad de la consulta bajo demanda (H-05); retención de eventos, sesiones y notificaciones a 30 días con agregado anónimo, alineada con el PRD F-10 (H-06); endpoint de reportes de fallos (H-07); se retira el origen `heartbeat` (H-08); servicios `RealtimeService` y `LocationHistoryService` y tarea `partition-maintenance` en los diagramas (H-09); `GeoMath`, `GeofenceSyncWorker` y `RealtimeClient` en la estructura Android (H-10); pantallas de selección de grupo y de nuevo aviso de privacidad (H-11); tarea `data-export` (H-12). |
| 0.4.1 | 2026-11-09 | Ajustes al crear la estructura del proyecto ([TREE.md](../../TREE.md)): el ambiente local vive en `infrastructure/local/` (antes `deploy/local/`); paquetes `realtime/` en el API y la infraestructura y subpaquetes de `persistence/`; las imágenes del backend se construyen con Buildpacks y el compose las usa por nombre; JUnit Jupiter 6, la versión que gestiona Spring Boot 4.1. |
| 0.5 | 2026-11-09 | Bootstrap del backend: perfiles `dev`, `qa`, `uat` y `prod` (§2.4); empaquetado con `backend/Dockerfile` en lugar de Buildpacks (§4.1); registro estructurado nativo de Spring Boot en lugar de logstash-logback-encoder (§4.11, §13.1); exposición de actuator y bloqueo de `/actuator/*` en el proxy (§4.11, §7.11); `infrastructure/local/docker-compose.yml` con *healthchecks* (§15). |
| 0.6 | 2026-11-09 | Migraciones Flyway del esquema completo (§6.1); `device_event` con clave `(device_event_id, occurred_at)` y `effective_occurred_at` (§6.3, §8.2); tabla `audit_log` y su retención de 12 meses (§4.12, §6.3); funciones técnicas permitidas en la base (§16.5). |
| 0.15 | 2026-11-14 | Fase 1 del modo tutor de punta a punta. API: `AuthController` (§7.2), `MeController` con perfil, consentimientos, preferencias y eliminación (§7.3, §7.9) y `PrivacyController`; servicios `ProfileService` y `PreferenceService`; puerto `PrivacyNoticeCatalog`. App: sesión cifrada con Tink, renovación del token ante un 401, flujo de arranque (inicio de sesión, consentimiento, selector de grupo), menores con código QR, destinos por coordenadas, ajustes y grupo familiar (§5.2, §5.4); cobertura con JaCoCo (§16). |
| 0.16 | 2026-11-23 | Preparación para producción ([reporte técnico](../analysis/REPORTE-TECNICO-PRODUCCION.md)). Implementados RF-017, RF-018 (modo menor, §5) y RF-044 (§9.6). API: `POST /device/token/refresh`, `POST /device/locations` y `PUT /device/push-token/{token}` (§7.8). Endurecimiento: límite de intentos en autenticación (`429 AUT-005`), circuit breaker frente a FCM, caché del aviso de privacidad, timeouts de PostgreSQL y Hikari, clave JWT obligatoria fuera de `dev`, puerto de gestión separado en producción, orden de candados por menor, migración `V8` y tarea `partition-maintenance`. |
| 0.17 | 2026-11-24 | App Android completa: Navigation Component con un grafo y deep links (§5.3), pantallas Eventos (bandeja de avisos) y enlaces del correo, inicio de sesión con Google, renombrar el grupo y aceptar invitaciones (§5.4), y geocercas con cola offline en el modo menor (§5.5). Todos los endpoints del API tienen cliente en la app. OpenAPI: nombres de esquema únicos para los registros anidados (`InboxEntry`, `HistoryItem`, `PreferenceItem`, …). |
| 0.18 | 2026-11-24 | Release 1.0.0 de la app (§16.9): versionado, firma fuera del repositorio, reglas de R8 para los DTO de Moshi, URL por ambiente con verificación, AAB y APK firmados, y matriz de Android 14 a 17. El tutor pide `POST_NOTIFICATIONS` al entrar a Inicio. |
| 0.19 | 2026-12-21 | Diagrama entidad-relación único: el de la §6.2 se retira en favor del de la ETS v1.14 §4.6, porque divergía del DDL (D-01 a D-07). La §6.1 agrega `V8__partition_maintenance`. El contrato publicado responde `201` en el registro y `application/json` en las respuestas, y tiene ejemplos (ETS §3.8). Quedan pendientes `Idempotency-Key` y `X-App-Version` de la §7.1, que no están implementados (C-12). |
| 0.20 | 2026-12-21 | §15.4: simulador `simulate_geofence.py` de eventos de geocerca con cola sin conexión, reintentos y validación de ventana e histéresis. §5.5: el párrafo «Recepción» y el árbol de paquetes dejan el `ExitConfirmationWorker` del diseño anterior; se documenta la brecha de la confirmación de 3 min en el servidor (TRAZABILIDAD O-10). |
| 0.14.1 | 2026-11-11 | Primera compilación real de la app Android (Gradle 9.9 y el SDK de Android Studio): `compileSdk` 37, porque okhttp-android 5.5, ACRA 5.14 y AboutLibraries 15.3 lo exigen; `targetSdk` sigue en 36 (§5.1). |
| 0.14 | 2026-11-11 | `HistoryService` y `DashboardService` (RF-043, RF-051, RF-052 y RF-055 del PRD v0.5): historial del grupo y del menor con filtros, orden y paginación por cursor sobre `(occurred_at, safety_event_id)`; panel de la pantalla Inicio con el estado de cada menor y de su dispositivo y los eventos de hoy en la zona del tutor; estadísticas por día, semana o mes limitadas a la retención de 30 días (§7.7). App Android: `DashboardFragment` e `HistoryFragment` en `MainActivity` con navegación inferior, view models, repositorios con Retrofit y caché en Room (§5.2, §5.4). `NameDirectory` usa la caché de Room. |
| 0.13 | 2026-11-11 | `NotificationService` (RF-038 a RF-042): notificaciones por tutor según preferencias, despacho a FCM con reintentos exponenciales, bandeja y tokens (§7.3, §10.3 a §10.6); alertas de permiso revocado, batería baja, sin conexión y reconexión (§10.7); canales Android CRITICAL, WARNING e INFO en lugar de los cuatro anteriores (§10.2); sin topics para eventos, solo el topic `announcements` (§10.5); tareas `dispatch-notification` y `device-silence-check` (§4.7); código `NTF-002` (§4.9). El código Android se escribió sin compilar: no hay Android SDK en el entorno. |
| 0.12 | 2026-11-11 | `SafetyEventService` y `WatchSessionService` (RF-030 a RF-037): llegada, salida, reingreso y no llegada sobre `WatchSessionStateMachine` (§8); materialización, apertura, cierre y cancelación de sesiones (§4.6); `POST /device/events` (§7.8); tareas del Worker `window-opened`, `arrival-deadline`, `window-closed` y `session-materializer` (§4.7). Se reemplaza db-scheduler-spring-boot-starter, que no crea el `Scheduler` con Spring Boot 4, por la librería base configurada en el Worker (§4.7, §13). Los eventos del dispositivo se procesan en la petición, sin la tarea `process-device-event` (§4.7, §8.1). |
| 0.11 | 2026-11-11 | `DestinationService` y `DeviceService` (RF-020 a RF-028): contratos de destinos y de sincronización con el dispositivo (§7.6, §7.8); versión de configuración por menor con la migración `V7`, porque el dispositivo confirma un solo número para todas sus geocercas (§6.1, §6.3); límite de destinos activos sin contar los pausados (§7.6); documento OpenAPI versionado en `docs/api/openapi.yaml` y verificado por una prueba (§7.1). |
| 0.10 | 2026-11-09 | `ChildService` (RF-014 a RF-016 y RF-019): perfil de los menores separado de `FamilyService`, código de vinculación con QR en PNG, canje público con bloqueo de fila y límite de intentos, un solo dispositivo activo y desvinculación (§4.4, §7.5, §7.8); `PairingService` se integra en `ChildService`; migración `V6` con unicidad de `pairing_code.code_hash` solo entre códigos canjeables (§6.1, §6.3); ZXing core para el QR (§13, §14); límite de intentos de vinculación en memoria por ahora (§4.8). |
| 0.9 | 2026-11-09 | `FamilyService` y primeros controladores REST (RF-010 a RF-014): contratos de grupo, invitaciones y menores (§7.4, §7.5); validación de JWT con el *resource server* y problem+json común para errores de seguridad, validación y negocio (§4.8, §7.1); baja del menor en una transacción con desvinculación del dispositivo y programación de `data-erasure` (§4.12); se retiran MapStruct y los paquetes `mapper` y `converter` (§4.2). |
| 0.8 | 2026-11-09 | `AccountService` implementado (RF-001 a RF-006): verificación del ID token de Google con Nimbus JOSE + JWT en lugar de google-api-client (§4.8, §13); clave de firma como archivo JWK y claim `auth_time` (§4.8); migración `V5` con `refresh_token.authenticated_at` (§6.1, §6.3); mapeo manual entidad ↔ dominio en lugar de MapStruct (§4.2, §13); correos con SMTP y Mailpit en local (§4.8, §15). |
| 0.7 | 2026-11-09 | Modelo de dominio implementado: estructura de `saferoute-domain` por agregado (§4.2); `WatchSessionStateMachine` y `VigilanceSettings` en `model/session` para evitar un ciclo entre paquetes; servicios de dominio en `rule` (§3.1, §4.5); cancelación desde cualquier estado abierto de la sesión, como exige QA-CYC-04 (§4.5); código `FAM-005` (§4.9). |

---

## Índice

1. [Introducción](#1-introducción)
2. [Arquitectura general del sistema](#2-arquitectura-general-del-sistema)
3. [Diagramas de componentes](#3-diagramas-de-componentes)
4. [Diseño del backend](#4-diseño-del-backend)
5. [Diseño del frontend móvil](#5-diseño-del-frontend-móvil)
6. [Modelo de datos](#6-modelo-de-datos)
7. [APIs y endpoints](#7-apis-y-endpoints)
8. [Flujo de validación de llegada](#8-flujo-de-validación-de-llegada)
9. [Flujo de verificación cada 20 minutos](#9-flujo-de-verificación-cada-20-minutos)
10. [Manejo de notificaciones](#10-manejo-de-notificaciones)
11. [Mapas y búsqueda de direcciones](#11-mapas-y-búsqueda-de-direcciones)
12. [Decisiones técnicas](#12-decisiones-técnicas)
13. [Dependencias](#13-dependencias)
14. [Análisis de licenciamiento](#14-análisis-de-licenciamiento)
15. [Ejecución en ambiente local](#15-ejecución-en-ambiente-local)
16. [Estándares de desarrollo](#16-estándares-de-desarrollo)
17. [Trazabilidad con el PRD](#17-trazabilidad-con-el-prd)
18. [Riesgos técnicos y preguntas abiertas](#18-riesgos-técnicos-y-preguntas-abiertas)

---

## 1. Introducción

### 1.1 Propósito

Este documento describe el diseño técnico de SafeRoute: arquitectura, componentes, modelo de datos, contratos de API, flujos críticos, análisis de licenciamiento y ejecución local. Es la referencia para el desarrollo, las pruebas y la revisión técnica del MVP.

### 1.2 Alcance

Cubre el MVP del PRD v0.3: la app Android (modos Tutor y Menor, con canal en tiempo real para el tutor), el backend (API y Worker), la base de datos, las notificaciones push, los mapas y la búsqueda de direcciones.

### 1.3 Restricciones de diseño

| ID | Restricción | Origen |
|---|---|---|
| RD-01 | Todo el código propio se escribe en **Java**: backend en Java 25 LTS y app Android en Java (nivel de lenguaje 17). | PRD §3.4 |
| RD-02 | Todo componente es de **código abierto con licencia OSI** o un **servicio gratuito** sin costo de licencia ni de uso en el volumen del MVP. | RNF-LIC-01, RNF-LIC-03 |
| RD-03 | El sistema completo se ejecuta **en local** con contenedores y un emulador Android, sin cuentas de pago. | RNF-OPE-01 |
| RD-04 | Plataforma móvil única: **Android 10+ con Google Play Services**. | PRD §3.3 |

### 1.4 Convenciones del documento

- Los identificadores `RF-xxx`, `RNF-xxx`, `F-xx`, `CU-xx` y `CA-xx` remiten al PRD.
- Las decisiones técnicas se numeran `ADR-xxx` (§12).
- Los diagramas usan Mermaid.
- Todas las horas persistidas están en **UTC** (`timestamptz`). Las horas de un horario de destino se expresan en la zona horaria IANA del destino.

### 1.5 Términos técnicos

| Término | Definición |
|---|---|
| **Sesión de vigilancia** | Instancia concreta de un horario de destino para un menor y una fecha (p. ej., "Escuela, Sofía, 2026-10-21, 07:00–14:00"). Es la unidad sobre la que se evalúan llegada, salida y no llegada. |
| **Evento de dispositivo** | Hecho crudo reportado por el dispositivo del menor: permanencia o salida de geocerca, cambio de permisos, batería, latido. |
| **Evento de seguridad** | Hecho validado por el backend que puede generar notificación: llegada, salida, reingreso, no llegada, alertas de dispositivo. |
| **Tarea** | Unidad de trabajo asíncrona persistida en PostgreSQL y ejecutada por el Worker (db-scheduler), inmediata o programada para una hora futura. |
| **Ciclo de verificación** | Comprobación programada cada 20 minutos durante una sesión de vigilancia activa (§9). |

---

## 2. Arquitectura general del sistema

### 2.1 Visión general

```mermaid
flowchart LR
    subgraph Moviles["Dispositivos Android"]
        TA["App SafeRoute<br/>modo Tutor (Java)"]
        MA["App SafeRoute<br/>modo Menor (Java)"]
    end

    subgraph Servidor["Servidor Linux con contenedores (local, on-premise o VPS)"]
        RP["Caddy<br/>proxy inverso + TLS"]
        API["saferoute-api<br/>Spring Boot"]
        WRK["saferoute-worker<br/>Spring Boot + db-scheduler"]
        DB[("PostgreSQL 18<br/>datos + cola de tareas")]
        TILES["Martin<br/>teselas vectoriales OSM"]
        GEO["Photon<br/>geocodificador OSM"]
        SMTP["SMTP<br/>(Mailpit en local)"]
        OBS["Prometheus + Grafana + Loki"]
    end

    FCM["Firebase Cloud Messaging<br/>(gratuito)"]

    TA -- "HTTPS REST" --> RP
    TA -- "WSS (tiempo real,<br/>app abierta)" --> RP
    MA -- "HTTPS REST" --> RP
    TA -- "teselas, estilo" --> RP
    RP --> API
    RP --> TILES
    API --> DB
    API -- "búsqueda (proxy + caché)" --> GEO
    WRK --> DB
    WRK -- "HTTP v1" --> FCM
    API --> SMTP
    FCM -- "push de datos" --> TA
    FCM -- "push de datos alta prioridad" --> MA
    API -. "métricas, logs" .-> OBS
    WRK -. "métricas, logs" .-> OBS
```

| Componente | Tecnología | Licencia | Responsabilidad |
|---|---|---|---|
| App móvil | Android nativo en Java, Android Views + Material Components | Código propio; dependencias Apache 2.0 / BSD | Modo Tutor y modo Menor en un solo APK. |
| API | Java 25 + Spring Boot 4 | Apache 2.0 | Operaciones de tutores, recepción de eventos de dispositivos y servidor WebSocket `/ws/v1` para la app del tutor (§4.13). |
| Worker | Java 25 + Spring Boot 4 + db-scheduler | Apache 2.0 | Máquina de estados de las sesiones, temporizadores, verificación cada 20 minutos y despacho de notificaciones. |
| Base de datos | PostgreSQL 18 | PostgreSQL License | Datos transaccionales y cola persistente de tareas. |
| Notificaciones | Firebase Cloud Messaging | Servicio gratuito | Push a tutores y push silencioso al dispositivo del menor. |
| Mapas | MapLibre Native Android + Martin + teselas Protomaps de OpenStreetMap | BSD-2 / Apache 2.0 / datos ODbL | Visualización de mapas sin proveedor comercial. |
| Búsqueda de direcciones | Photon (Java) sobre datos de OpenStreetMap | Apache 2.0 / datos ODbL | Autocompletado y geocodificación inversa. |
| Proxy inverso | Caddy | Apache 2.0 | TLS automático (Let's Encrypt), enrutamiento. |
| Observabilidad | Micrometer, Prometheus, Grafana, Loki | Apache 2.0 / AGPL-3.0 (sin modificar) | Métricas, paneles y logs. |

### 2.2 Estilo arquitectónico

| Aspecto | Decisión |
|---|---|
| Backend | Monolito modular en Clean Architecture (hexagonal) con dos puntos de entrada, API y Worker, que comparten `domain`, `application` e `infrastructure`. |
| Comunicación móvil → backend | REST sobre HTTPS, JSON, versionado por ruta (`/api/v1`). |
| Comunicación interna | Asíncrona mediante **tareas persistidas en PostgreSQL** (db-scheduler). La tarea se crea en la misma transacción que el cambio de estado que la origina, de modo que no se pierde. Sin broker de mensajería en el MVP (ADR-005). |
| Comunicación backend → móvil | Mensajes de datos FCM: el contenido visible se construye en el dispositivo (RNF-PRI-07). Además, con la app del tutor abierta, WebSocket para el estado en vivo (§4.13); la app del menor nunca abre WebSocket. |
| Detección de geocercas | En el dispositivo, con `GeofencingClient` de Google Play Services. El backend **valida**, no detecta. |
| Fuente de verdad | El backend. La app consulta el historial y la bandeja del servidor; el push es un aviso. |

### 2.3 Por qué la detección ocurre en el dispositivo

Enviar ubicaciones continuas al servidor consumiría batería y datos por encima de RNF-PER-03 y RNF-PER-05, y contradice RNF-PRI-04. Las geocercas de Google Play Services despiertan la app aunque esté cerrada, con bajo costo energético. El backend aporta lo que el dispositivo no puede garantizar: validación de horarios, deduplicación, temporizadores (no llegada, verificación cada 20 minutos) y envío a varios tutores.

### 2.4 Ambientes

Ambientes y perfiles de Spring: `dev` (local), `qa`, `uat` y `prod`. Los nombres cortos `dev` y `prod` son una decisión del proyecto que se aparta de los valores del estándar de ambientes de Ryndem (`Development`, `Production`); el resto del estándar se mantiene. El ambiente lo selecciona **una sola variable**, `SPRING_PROFILES_ACTIVE`, común a API y Worker. La imagen de contenedor es idéntica entre QA, UAT y producción; solo cambian la variable y la configuración.

| Ambiente | Infraestructura | Push | Mapas y búsqueda |
|---|---|---|---|
| `dev` | Docker Engine o Podman en el equipo del desarrollador (§15) | Proyecto Firebase de desarrollo, o proveedor `log` sin push | Extracto regional local (CDMX) o servicios públicos de prueba |
| `qa`, `uat` | Servidor Linux con contenedores | Proyecto Firebase de pruebas | Extracto de México autoalojado |
| `prod` | Servidores Linux con contenedores, on-premise o VPS | Proyecto Firebase de producción | Extracto de México autoalojado |

---

## 3. Diagramas de componentes

### 3.1 Componentes del backend

```mermaid
flowchart TB
    subgraph Api["saferoute-api"]
        CTRL["Controllers<br/>Auth, Me, FamilyGroups, Children,<br/>Destinations, Events, LocationRequests,<br/>Device, Geocoding, Privacy"]
        ADV["GlobalExceptionHandler<br/>@RestControllerAdvice → ProblemDetail"]
        WS["RealtimeWebSocketHandler /ws/v1<br/>+ PgNotificationListener (LISTEN)"]
        SEC["Spring Security<br/>JWT, políticas de autorización"]
        RL["Bucket4j<br/>límite de peticiones"]
    end

    subgraph Worker["saferoute-worker"]
        TASKS["Tareas db-scheduler<br/>ProcessDeviceEvent, WindowOpened,<br/>ArrivalDeadline, VerificationDue,<br/>VerificationTimeout, DepartureConfirmation,<br/>WindowClosed, DispatchNotification,<br/>DataErasure, DataExport"]
        REC["Tareas recurrentes<br/>SessionMaterializer, RetentionPurge,<br/>PartitionMaintenance, PushTokenCleanup"]
    end

    subgraph Application["saferoute-application"]
        UC["Casos de uso<br/>AccountService, FamilyService,<br/>ChildService,<br/>DestinationService, DeviceEventService,<br/>WatchSessionService, VerificationService,<br/>LocationRequestService, LocationHistoryService,<br/>NotificationService, RealtimeService,<br/>GeocodingService, PrivacyService"]
        PORTS["Puertos de salida<br/>repositorios, TaskScheduler,<br/>PushSender, Geocoder, Mailer, Clock"]
        DTO["DTOs (records)"]
    end

    subgraph Domain["saferoute-domain"]
        ENT["Entidades<br/>Guardian, FamilyGroup, Child, Device,<br/>Destination, DestinationSchedule,<br/>WatchSession, SafetyEvent, Notification"]
        RULES["Servicios de dominio<br/>GeofenceEvaluator, ScheduleWindow,<br/>SessionPositionEvaluator, DevicePairingService,<br/>DestinationAssignmentPolicy, NotificationRecipientPolicy"]
        ERR["Catálogo de errores<br/>Errors, ErrorDefinition,<br/>Result, SemanticException"]
    end

    subgraph Infrastructure["saferoute-infrastructure"]
        PERS["persistence<br/>Spring Data JPA, Hibernate, Flyway"]
        SCH["scheduling<br/>adaptador db-scheduler"]
        PUSH["push<br/>FcmPushSender, LogPushSender"]
        GEOA["geocoding<br/>PhotonGeocoder"]
        IDP["identity<br/>JWT (Nimbus), Argon2, Google ID token"]
        MAIL["mail<br/>Spring Mail (SMTP)"]
    end

    CTRL --> UC
    WS --> UC
    TASKS --> UC
    REC --> UC
    UC --> ENT
    UC --> RULES
    UC --> PORTS
    PERS -. implementa .-> PORTS
    SCH -. implementa .-> PORTS
    PUSH -. implementa .-> PORTS
    GEOA -. implementa .-> PORTS
    IDP -. implementa .-> PORTS
    MAIL -. implementa .-> PORTS
```

La dirección de dependencias (`domain` no depende de nada; `infrastructure` depende de `application` y `domain`) se verifica con pruebas de **ArchUnit** en el build, no solo en revisión.

### 3.2 Componentes de la app Android

```mermaid
flowchart TB
    subgraph App["App SafeRoute (Android, Java)"]
        MAIN["MainActivity<br/>selección de modo + Navigation Component"]

        subgraph Tutor["Modo Tutor"]
            FT["feature/<br/>auth, family, children,<br/>destinations, events,<br/>location, settings"]
        end

        subgraph Menor["Modo Menor"]
            FM["feature/childmode<br/>vinculación (QR), permisos,<br/>pantalla de transparencia"]
            LE["core/location<br/>GeofenceManager, GeofenceReceiver,<br/>LocationRequestWorker, GeofenceSyncWorker,<br/>EventUploadWorker, BootReceiver, GeoMath"]
        end

        subgraph Core["core"]
            NET["network<br/>Retrofit, OkHttp, refresco de token,<br/>problem+json"]
            AUTH["auth<br/>sesión, tokens cifrados con Tink"]
            NOTIF["notifications<br/>SafeRouteMessagingService,<br/>canales, construcción local"]
            DATA["data<br/>Room (cola offline, caché)"]
            RT["realtime<br/>RealtimeClient (WebSocket, solo modo Tutor)"]
        end

        subgraph Shared["shared"]
            UI["ui<br/>componentes Material reutilizables"]
            MAP["map<br/>MapLibre + estilo OSM"]
        end
    end

    GMS["Google Play Services<br/>Location (Geofencing, Fused)"]
    FCMC["Firebase Messaging"]
    KS["Android Keystore"]

    MAIN --> Tutor
    MAIN --> Menor
    FT --> Core
    FT --> Shared
    FM --> Core
    FM --> LE
    LE --> GMS
    LE --> DATA
    LE --> NET
    NOTIF --> FCMC
    AUTH --> KS
```

### 3.3 Despliegue

```mermaid
flowchart LR
    subgraph Host1["Servidor de aplicación (Linux + Docker Engine o Podman)"]
        CADDY["Caddy :443"]
        API1["saferoute-api ×2"]
        WRK1["saferoute-worker ×2"]
        MARTIN["Martin"]
        PHOTON["Photon"]
    end
    subgraph Host2["Servidor de datos"]
        PG1[("PostgreSQL primario")]
        PG2[("PostgreSQL réplica<br/>streaming")]
        BR["pgBackRest<br/>WAL + respaldos"]
    end
    subgraph Host3["Observabilidad"]
        PROM["Prometheus"]
        GRAF["Grafana"]
        LOKI["Loki"]
    end

    CADDY --> API1
    CADDY --> MARTIN
    API1 --> PG1
    WRK1 --> PG1
    API1 --> PHOTON
    PG1 -- "replicación" --> PG2
    PG1 -- "archivado WAL<br/>RPO ≤ 1 h" --> BR
    PROM --> API1
    PROM --> WRK1
```

Todos los componentes de esta topología son de código abierto. La infraestructura (servidores propios o VPS) tiene costo de operación, no de licencia de software.

---

## 4. Diseño del backend

### 4.1 Plataforma

| Aspecto | Elección |
|---|---|
| Lenguaje | Java 25 LTS |
| JDK | Eclipse Temurin (OpenJDK, GPLv2 + Classpath Exception) |
| Framework | Spring Boot 4.x (Spring Framework 7, Spring Security 7) |
| Build | Maven 3.9 multimódulo |
| Persistencia | Spring Data JPA + Hibernate ORM 7 (Apache 2.0) |
| Migraciones | Flyway Community (Apache 2.0) |
| Tareas asíncronas | db-scheduler (Apache 2.0) sobre PostgreSQL |
| Empaquetado | `backend/Dockerfile` multietapa (compilación con `maven:3.9-eclipse-temurin-25`, ejecución con `eclipse-temurin:25-jre`, capas de Spring Boot, usuario sin privilegios, `HEALTHCHECK` de liveness); el argumento `MODULE` elige API o Worker |

Las versiones exactas de cada dependencia se fijan al crear el proyecto (última estable con soporte) y se gestionan con el BOM de Spring Boot.

### 4.2 Estructura de la solución

```
backend/
├── pom.xml                         POM padre (BOM de Spring Boot, versiones, plugins)
├── saferoute-domain/               Java puro, sin Spring ni JPA
│   └── src/main/java/mx/saferoute/domain/
│       ├── common/                 AggregateRoot, DomainEvent, Result<T>, UuidV7, GeoPoint,
│       │                           LocationFix, DisplayName, DetectedBy
│       ├── error/                  Errors (catálogo), ErrorDefinition, SemanticException
│       ├── model/                  un paquete por agregado, con su identificador, objetos de
│       │   │                       valor, entidades internas y eventos de dominio:
│       │   ├── guardian/           Guardian (+ Consent), Email, PhoneNumber
│       │   ├── family/             FamilyGroup (+ Membership, Invitation)
│       │   ├── child/              Child (+ PairingCode), BirthYear
│       │   ├── device/             Device, DeviceInfo, BatteryLevel, DeviceStatusReport
│       │   ├── destination/        Destination (+ DestinationSchedule), Radius, Recurrence,
│       │   │                       ToleranceMinutes
│       │   ├── session/            WatchSession, SessionWindow, WatchSessionStateMachine,
│       │   │                       VigilanceSettings
│       │   ├── location/           LocationRequest
│       │   ├── event/              SafetyEvent, SafetyEventType, DedupKey
│       │   └── notification/       Notification, NotificationPreference
│       └── rule/                   servicios de dominio: GeofenceEvaluator, ScheduleWindow,
│                                   SessionPositionEvaluator, DevicePairingService,
│                                   DestinationAssignmentPolicy, NotificationRecipientPolicy
├── saferoute-application/          casos de uso y puertos, sin dependencias de infraestructura
│   └── src/main/java/mx/saferoute/application/
│       ├── dto/
│       ├── port/                   repositorios, TaskScheduler, PushSender, Geocoder,
│       │                           Mailer, TokenService
│       ├── service/
│       └── validation/
├── saferoute-infrastructure/
│   └── src/main/java/mx/saferoute/infrastructure/
│       ├── persistence/            entity/, repository/ (ETS §4.3)
│       ├── scheduling/             definiciones de tareas db-scheduler, adaptador TaskScheduler
│       ├── push/                   FcmPushSender, LogPushSender
│       ├── geocoding/              PhotonGeocoder (cliente HTTP con Resilience4j)
│       ├── identity/               JwtTokenService, Argon2PasswordHasher, GoogleIdTokenVerifier
│       ├── mail/
│       ├── realtime/               escucha LISTEN/NOTIFY para el canal en tiempo real (§4.13)
│       └── config/                 @ConfigurationProperties tipadas
│   └── src/main/resources/db/migration/   scripts Flyway V1__*.sql
├── saferoute-api/                  aplicación Spring Boot web
│   └── src/main/java/mx/saferoute/api/
│       ├── controller/
│       ├── security/
│       ├── error/                  GlobalExceptionHandler
│       ├── realtime/               servidor WebSocket /ws/v1 (§4.13)
│       └── SafeRouteApiApplication.java
├── saferoute-worker/               aplicación Spring Boot que solo expone actuator (salud y métricas)
│   └── src/main/java/mx/saferoute/worker/
│       ├── task/                   manejadores de tareas: traducen y delegan en servicios
│       └── SafeRouteWorkerApplication.java
└── saferoute-architecture-tests/   pruebas ArchUnit de dependencias entre módulos
```

El paquete raíz `mx.saferoute` es provisional hasta confirmar el dominio (PT-06).

El esquema es nuevo, así que hay **dos niveles de modelo**: entidad de dominio y DTO. Las entidades JPA viven en `infrastructure/persistence` y se mapean a las entidades de dominio a mano en cada repositorio (`Agregado.rehydrate(...)`), sin generador de código: el mapeo es explícito y lo valida la prueba de integración; `domain` no conoce JPA.

### 4.3 Responsabilidades por capa

| Capa | Contiene | No contiene | Ejemplos SafeRoute |
|---|---|---|---|
| `domain` | Entidades, invariantes, reglas puras, catálogo de errores | Spring, JPA, HTTP, java.time.Clock del sistema | `WatchSession.recordArrival(at, detectedBy, fix)`, `GeofenceEvaluator.classify(center, radius, fix)` |
| `application` | Orquestación, transacciones, validación de entrada, DTOs, puertos | Implementaciones de infraestructura | `DeviceEventService.register(...)`, `VerificationService.runCycle(...)` |
| `infrastructure` | Adaptadores de los puertos | Reglas de negocio | `FcmPushSender`, `PhotonGeocoder`, `DbSchedulerTaskScheduler` |
| `api` | Controllers, seguridad, traducción de errores | Reglas de negocio, `try/catch` para HTTP | `DeviceController`, `DestinationController` |
| `worker` | Manejadores de tareas | Reglas de negocio | `VerificationDueTaskHandler` delega en `VerificationService` |

### 4.4 Módulos funcionales

| Módulo | Servicio principal | Requerimientos |
|---|---|---|
| Cuenta e identidad | `AccountService` | RF-001 – RF-006 |
| Grupo familiar | `FamilyService` | RF-010 – RF-013 |
| Menores y vinculación | `ChildService` (perfil, código de vinculación con QR, canje, dispositivo único y desvinculación; el canje se apoya en el servicio de dominio `DevicePairingService`) | RF-014 – RF-019 |
| Destinos y horarios | `DestinationService` (destinos, horarios, límite y geocercas del dispositivo) y `DeviceService` (latido con la versión aplicada) | RF-020 – RF-028 |
| Sesiones de vigilancia | `WatchSessionService` (materialización, apertura, cierre y cancelación) y `SafetyEventService` (llegada, salida, reingreso y no llegada) | RF-030 – RF-037 |
| Eventos de dispositivo | `DeviceEventService` | RF-036, RF-037, RF-040 – RF-043 |
| Verificación periódica | `VerificationService` | RF-044 |
| Ubicación bajo demanda | `LocationRequestService` | RF-050, RF-051 |
| Historial de ubicaciones | `LocationHistoryService` | RF-046 |
| Notificaciones | `NotificationService` | RF-038, RF-039, RF-053, RF-054 |
| Tiempo real | `RealtimeService` (suscripciones, `LISTEN`, `sync:request`) | RF-045 |
| Búsqueda de direcciones | `GeocodingService` | RF-020 |
| Privacidad | `PrivacyService` (consentimiento, exportación y borrado) | RF-060 – RF-063 |

### 4.5 Máquina de estados de la sesión de vigilancia

La lógica de llegada, salida y no llegada vive en el agregado `WatchSession` (`domain/model/session`). Las transiciones permitidas las define `WatchSessionStateMachine`, una función pura en el mismo paquete; el agregado aplica además sus invariantes y emite los eventos de dominio. Los métodos reciben la hora como parámetro: el dominio nunca consulta el reloj. Qué significa una lectura de ubicación para la sesión lo decide el servicio de dominio `SessionPositionEvaluator` (§9.3).

```mermaid
stateDiagram-v2
    [*] --> Scheduled: materialización
    Scheduled --> Awaiting: abre la ventana
    Awaiting --> Present: llegada validada
    Awaiting --> Overdue: hora esperada + tolerancia<br/>sin llegada (alerta de no llegada)
    Overdue --> Present: llegada validada (llegada tardía)
    Present --> Away: salida validada (alerta de salida)
    Away --> Present: reingreso validado
    Awaiting --> Closed: cierra la ventana
    Overdue --> Closed: cierra la ventana
    Present --> Closed: cierra la ventana
    Away --> Closed: cierra la ventana
    Scheduled --> Cancelled: destino pausado o eliminado
    Awaiting --> Cancelled: destino pausado o eliminado
    Overdue --> Cancelled: destino pausado o eliminado
    Present --> Cancelled: destino pausado o eliminado
    Away --> Cancelled: destino pausado o eliminado
    Closed --> [*]
    Cancelled --> [*]
```

| Estado | Significado | Tareas programadas activas |
|---|---|---|
| `scheduled` | Sesión creada, ventana sin abrir. | `window-opened` |
| `awaiting` | Ventana abierta, sin llegada. | `arrival-deadline` (si hay hora esperada), `verification-due`, `window-closed` |
| `overdue` | Se emitió la alerta de no llegada. | `verification-due`, `window-closed` |
| `present` | El menor está en el destino. | `verification-due`, `window-closed` |
| `away` | El menor salió tras haber llegado. | `verification-due`, `window-closed` |
| `closed` | Ventana terminada. | — |
| `cancelled` | Destino pausado, editado o eliminado. | — |

Invariantes:

- Como máximo una llegada notificada por sesión (RF-031). `overdue → present` notifica porque es la primera llegada.
- `present → away` solo dentro de la ventana (RF-032).
- Editar un destino cancela y vuelve a materializar las sesiones futuras; la sesión en curso se conserva si el horario sigue vigente.

### 4.6 Materialización de sesiones

La tarea recurrente `session-materializer` corre cada hora y garantiza las sesiones de las próximas 36 horas:

1. Calcula las ocurrencias de cada horario activo en la zona del destino con `java.time` (`ZoneId`, `ZonedDateTime`), que usa la base IANA del JDK y resuelve los cambios de horario de verano.
2. Inserta las sesiones faltantes con `INSERT ... ON CONFLICT DO NOTHING` sobre la restricción única `(destination_schedule_id, child_id, session_date)`.
3. Por cada sesión nueva programa las tareas `window-opened`, `arrival-deadline` (si aplica) y `window-closed`, en la misma transacción.

Un cambio de destino u horario ejecuta la misma materialización en línea para la entidad afectada.

### 4.7 Procesamiento asíncrono con db-scheduler

db-scheduler persiste las tareas en la tabla `scheduled_tasks` de PostgreSQL. El API solo **programa** tareas (cliente sin ejecutor); el Worker las **ejecuta**.

| Tarea | Tipo | Identificador de instancia | Programada por | Acción |
|---|---|---|---|---|
| `process-device-event` | Única, inmediata | `{deviceEventId}` | API al recibir un evento | Valida y aplica el evento a la sesión (§8). v0.12: no se usa; el API aplica cada evento en su propia transacción al recibirlo (ver abajo). |
| `window-opened` | Única, programada | `{watchSessionId}` | Materializador | `scheduled → awaiting`; programa el primer ciclo de verificación. |
| `arrival-deadline` | Única, programada | `{watchSessionId}` | Materializador | Plazo de llegada (§8.5). |
| `verification-due` | Única, programada | `{watchSessionId}:{cycle}` | Worker | Ciclo de verificación (§9). |
| `verification-timeout` | Única, programada | `{locationRequestId}` | Worker o API | Vence la espera de una ubicación solicitada y marca la `location_request` como `timed_out`: 2 min para `arrival_confirmation` y `arrival_deadline`, 5 min para `verification` y 30 s para `on_demand` (la programa el API al crear la consulta del tutor). |
| `departure-confirmation` | Única, programada | `{watchSessionId}:{cycle}` | Worker | Confirma una salida sospechada a los 3 min. |
| `window-closed` | Única, programada | `{watchSessionId}` | Materializador | Cierra la sesión. |
| `dispatch-notification` | Única, inmediata | `{notificationId}` | Servicios de dominio | Envío a FCM (§10). v0.13: un error transitorio reprograma la tarea con espera exponencial (30 s, 60 s, 120 s…) hasta 5 intentos. |
| `device-silence-check` | Recurrente, cada 5 min | — | — | v0.13: `DEVICE_OFFLINE` para las sesiones abiertas cuyo dispositivo no reporta desde hace más de 30 min (RF-041), mientras no exista el ciclo de verificación de §9. |
| `data-erasure` | Única, inmediata | `guardian:{guardianId}` o `child:{childId}` | API (`DELETE /me`, `DELETE /children/{id}`) | Borrado físico de los datos del titular (§4.12, RF-063). |
| `data-export` | Única, inmediata | `{dataExportId}` | API (`POST /family-groups/{id}/exports`) | Genera el JSON del grupo, lo guarda con caducidad de 7 días y marca `data_export` como listo (RF-062). |
| `session-materializer` | Recurrente, cada hora | — | — | §4.6 |
| `retention-purge` | Recurrente, diaria 03:00 UTC | — | — | §4.12 |
| `partition-maintenance` | Recurrente, diaria | — | — | Crea las particiones mensuales de `location_sample` y `device_event` de los dos meses siguientes. |
| `push-token-cleanup` | Recurrente, diaria | — | — | Invalida tokens sin renovar en 60 días. |

Reglas:

- **Transaccionalidad.** El cliente de db-scheduler usa el mismo `DataSource` transaccional de Spring: la tarea se inserta en la misma transacción que el cambio de estado. Si la transacción se revierte, la tarea no existe. Esto cumple la función de un outbox sin tabla adicional (RNF-FIA-04).
- **Idempotencia.** El identificador de instancia es determinista: programar dos veces la misma tarea no la duplica. Cada manejador además comprueba el estado y el ciclo vigente de la sesión, y descarta las tareas obsoletas.
- **Orden por menor.** Todo manejador que modifica sesiones de un menor toma primero `pg_advisory_xact_lock(hashtext(child_id))`. Así una llegada y un plazo de no llegada del mismo menor nunca se procesan en paralelo, y menores distintos sí.
- **Recogida.** Estrategia `lock-and-fetch` (`SELECT ... FOR UPDATE SKIP LOCKED`), intervalo de sondeo de 1 s, 20 hilos por instancia. Varias instancias del Worker se reparten las tareas sin coordinación adicional.
- **Configuración (v0.12).** db-scheduler-spring-boot-starter 17.0.0 depende de clases de Spring Boot 3 y con Spring Boot 4 no crea el `Scheduler`: el Worker lo construye en `SchedulerConfiguration` con la librería base (`saferoute.scheduler.threads` y `saferoute.scheduler.polling-interval`) y lo arranca al quedar listo el contexto. Las tareas sin manejador se conservan un año (`deleteUnresolvedAfter`) para no perder un `data-erasure` programado antes de que exista su manejador. Implementadas: `window-opened`, `arrival-deadline`, `window-closed` y `session-materializer`.
- **Fallos.** Errores transitorios (`isTransient`) se reintentan con espera exponencial (5 s, 30 s, 2 min, 10 min, 30 min). Agotados los reintentos, la tarea se registra en `failed_task` con el código del catálogo y se elimina de la cola; `failed_task` alimenta una alerta operativa.
- **Cancelación.** No se cancelan tareas programadas al cambiar el estado: el manejador las descarta por obsoletas. Es más simple y no depende de mantener referencias.

Capacidad: el volumen estimado (~12 tareas/s de media, ~120/s en picos de entrada escolar) está holgadamente dentro de lo que db-scheduler procesa sobre PostgreSQL. Si la medición en pruebas de carga lo contradice, el puerto `TaskScheduler` permite introducir RabbitMQ (MPL 2.0) sin cambiar los servicios (ADR-005).

### 4.8 Identidad y autorización

| Principal | Credencial | Alcance |
|---|---|---|
| Tutor | JWT de acceso (15 min) + token de refresco rotativo (30 días, de un solo uso) | `guardian` |
| Dispositivo del menor | JWT de acceso (15 min) + token de refresco de dispositivo rotativo (sin expiración por inactividad mientras esté vinculado) | `device`, con `deviceId` y `childId` en las claims |

- JWT firmados con ES256 mediante Nimbus JOSE + JWT; validados con el *resource server* de Spring Security. Las claves se rotan y se publican en `/.well-known/jwks.json`.
- La clave privada se lee de un archivo JWK (JSON, EC P-256) indicado en `saferoute.security.jwt-signing-key-path`; en qa, uat y prod lo entrega OpenBao. Si la ruta no está configurada (solo dev y pruebas) se genera una clave efímera al arrancar y los tokens dejan de valer al reiniciar.
- Claims del access token: `iss`, `sub` (identificador del principal), `scope` (`guardian` | `device`), `auth_time` (momento del último ingreso con credenciales), `iat`, `exp` y `jti`. `auth_time` se conserva al rotar el token de refresco (`refresh_token.authenticated_at`) y es lo que mide la ventana de reautenticación de 5 minutos.
- Contraseñas con `Argon2PasswordEncoder` de Spring Security (BouncyCastle, MIT).
- Inicio de sesión con Google: la app obtiene un ID token con Credential Manager; el API verifica su firma RS256 con Nimbus JOSE + JWT (Apache 2.0) contra las claves públicas de Google (`https://www.googleapis.com/oauth2/v3/certs`, en caché), el emisor (`accounts.google.com` o `https://accounts.google.com`), la audiencia (`client_id` configurado) y la vigencia, con 60 s de tolerancia. Se descartó google-api-client: arrastra dependencias pesadas para una sola verificación que Nimbus ya resuelve. Si el correo ya tiene cuenta, se vincula la identidad de Google y el correo queda verificado; una cuenta nueva exige aceptar el aviso de privacidad vigente (`PRV-001`). El proyecto de Google Cloud y el cliente OAuth son gratuitos.
- Tokens de refresco guardados como hash SHA-256; reutilizar un token ya rotado revoca toda su familia (detección de robo).
- Los tokens enviados por correo (verificación de correo, 24 h; recuperación de contraseña, 60 min) se guardan como hash en `account_token`, son de un solo uso y un token usado o vencido responde `AUT-006`. Emitir uno nuevo invalida los pendientes del mismo propósito. Los correos salen por SMTP (Jakarta Mail) después de confirmar la transacción; en local los captura Mailpit. Solicitar la recuperación con un correo inexistente responde igual que con uno existente, y el inicio de sesión con un correo desconocido calcula un hash de igual costo, para no revelar qué cuentas existen. Restablecer la contraseña revoca todos los tokens de refresco del tutor.
- Eliminar la cuenta exige reautenticación en los últimos 5 minutos; si no, `AUT-007`.
- Políticas de autorización, evaluadas en el servicio de aplicación por consulta de pertenencia (RNF-SEG-04):
  - `GuardianOfFamily`: el tutor pertenece al grupo del recurso.
  - `FamilyOwner`: operaciones reservadas al tutor principal.
  - `ChildDevice`: solo `/api/v1/device/**`; el `deviceId` de la claim debe ser el dispositivo vinculado y activo.
- Desvincular un dispositivo revoca de inmediato sus tokens de refresco.

### 4.9 Modelo de errores

Se traslada a Java el modelo de errores de los estándares de Ryndem:

| Elemento | Implementación Java |
|---|---|
| `ErrorDefinition` | `record ErrorDefinition(String code, String title, String description, ErrorCategory category, Severity severity, int httpStatus, boolean isTransient)` |
| Catálogo | Clase final `Errors` con constantes agrupadas en clases anidadas (`Errors.Destination.NOT_FOUND`). Ningún código se declara en línea. |
| Flujo esperado | `sealed interface Result<T> permits Success, Failure`. El dominio falla con un solo error; solo la validación de entrada produce una lista. |
| Flujo inesperado | `SemanticException extends RuntimeException`, única base, con su `ErrorDefinition`. |
| Respuesta HTTP | `GlobalExceptionHandler` (`@RestControllerAdvice`) produce `ProblemDetail` (RFC 9457, nativo de Spring) con las propiedades `code` y `correlationId`. |
| Nivel de log | Derivado de `Severity`. |

Prefijos de dominio, además de los transversales `VAL` (`VAL-001` entrada inválida, `VAL-002` versión de app no soportada), `INF` (`INF-001` base de datos no disponible), `INT` (`INT-001` proveedor de push no disponible) y `UNX` (`UNX-001` no clasificado):

| Prefijo | Dominio | Ejemplos |
|---|---|---|
| `AUT` | Autenticación | `AUT-001` credenciales inválidas, `AUT-002` correo no verificado, `AUT-003` token de refresco reutilizado, `AUT-004` correo ya registrado, `AUT-005` demasiados intentos, `AUT-006` token de un solo uso inválido o vencido, `AUT-007` reautenticación requerida |
| `FAM` | Grupo familiar | `FAM-001` grupo no encontrado, `FAM-002` invitación expirada, `FAM-003` operación reservada al tutor principal, `FAM-004` el tutor no pertenece al grupo del recurso, `FAM-005` el tutor principal no se puede revocar |
| `CHD` | Menores | `CHD-001` menor no encontrado |
| `DEV` | Dispositivos y vinculación | `DEV-001` código inválido o expirado, `DEV-002` dispositivo no vinculado, `DEV-003` demasiados intentos, `DEV-004` dispositivo sin Google Play Services |
| `DST` | Destinos | `DST-001` destino no encontrado, `DST-002` límite de destinos activos, `DST-003` hora esperada fuera de la ventana |
| `SES` | Sesiones | `SES-001` sesión no encontrada, `SES-002` transición no permitida |
| `LOC` | Ubicación | `LOC-001` solicitud no encontrada, `LOC-002` precisión insuficiente |
| `GEO` | Búsqueda de direcciones | `GEO-001` geocodificador no disponible |
| `NTF` | Notificaciones | `NTF-001` token push inválido; `NTF-002` notificación inexistente o de otro tutor (v0.13) |
| `PRV` | Privacidad | `PRV-001` consentimiento vigente requerido |

La unicidad de los códigos se verifica con una prueba (`ErrorsTest`).

### 4.10 Validación y límites

- Validación de forma con Jakarta Bean Validation (Hibernate Validator, Apache 2.0) sobre los DTOs; todo fallo se devuelve como `VAL-001` con la lista `errors[]`.
- Reglas de negocio (límite de destinos, coherencia de horarios) en el dominio, con su código.
- Límite de peticiones con Bucket4j (Apache 2.0) respaldado en PostgreSQL para que valga entre instancias: `/device/pair` 5 intentos por dispositivo e IP cada 15 min (implementado en v0.10 en memoria con Caffeine, por instancia: basta con una instancia del API y pasa a Bucket4j-PostgreSQL al escalar; solo cuentan los canjes fallidos y un canje correcto reinicia la cuenta; la IP sale de `X-Forwarded-For` únicamente si la petición llega de una red interna, `server.forward-headers-strategy: native`); `/auth/login` 10 por cuenta e IP cada 15 min; `/geocoding/*` 30 por usuario y minuto.

### 4.11 Observabilidad

- Logs JSON a la salida estándar con el registro estructurado nativo de Spring Boot (formato `logstash`); recolectados por Loki. En el perfil `dev` se desactiva para leerlos en consola.
- `correlationId` por petición (filtro + MDC), guardado en los datos de cada tarea y restaurado en el MDC del Worker.
- **Nunca se registran coordenadas, tokens, correos ni nombres** (RNF-SEG-08).
- Métricas con Micrometer expuestas en `/actuator/prometheus`:

| Métrica | Uso |
|---|---|
| `saferoute.notification.latency` (evento en el dispositivo → aceptado por FCM) | RNF-PER-01 |
| `saferoute.notification.failed` por motivo | R-08 |
| `saferoute.verification.outcome` (`inside`, `outside`, `no_response`) | Salud de la verificación periódica |
| `saferoute.device.reporting_gap` | Dispositivos silenciosos |
| `saferoute.task.lag` (hora programada → inicio de ejecución) por tarea | RNF-ESC-02 |
| `saferoute.task.failed` | Alerta operativa |
| `saferoute.realtime.delivery_latency` (commit del evento → envío por WebSocket) | RNF-PER-06 |
| `saferoute.realtime.connections` | Capacidad del canal en tiempo real |

- Salud: `/actuator/health/liveness` (proceso vivo) y `/actuator/health/readiness` (base de datos; Photon se agregará como indicador degradable que no bloquea el arranque). Las usan el `HEALTHCHECK` de la imagen y los *healthchecks* del docker-compose.
- Exposición: solo `health`, `info` (versión y fecha de build) y `prometheus`, sin autenticar en el API. El proxy inverso responde `404` a `/actuator/*` desde internet, así que solo se consultan desde la red interna.
- `/api/v1/version` con versión, commit y ambiente del artefacto.

### 4.12 Retención y borrado

`retention-purge` corre cada noche:

- Elimina `location_sample` y `device_event` con más de 30 días (RNF-PRI-03) con `DROP` de las particiones mensuales vencidas y borrado por lotes del resto (§6.4, ETS §4.5).
- Suma por día y tipo los `safety_event` de más de 30 días en `safety_event_daily_stat` (sin menor, grupo ni coordenadas) y los elimina junto con sus `notification`, las `location_request` y las `watch_session` cerradas o canceladas de más de 30 días. Así el historial dura 30 días, como fija el PRD F-10, y más allá solo quedan eventos agregados (RNF-PRI-03).
- Borra en lotes de 5 000 filas para no bloquear tablas.
- Elimina los registros de `audit_log` con más de 12 meses (el disparador de solo inserción solo permite ese borrado).

**Derecho de cancelación (RF-063, CU-09).** Elimina físicamente los datos del titular, como excepción explícita al borrado lógico (ADR-010):

1. Al recibir `DELETE /me` o `DELETE /children/{id}`, en la misma transacción: se fija `deletion_requested_at` (cuenta), se desvinculan los dispositivos, se revocan sus tokens y se programa la tarea `data-erasure`.
2. `data-erasure` borra físicamente, en el orden de las claves foráneas, todas las filas del titular: para una cuenta de tutor principal, el grupo completo (salvo que haya transferido el rol, CU-09 3a); para un menor, su perfil, dispositivo, sesiones, eventos, ubicaciones y solicitudes. Se ejecuta en minutos.
3. La réplica de PostgreSQL recibe el borrado por replicación.
4. **Respaldos:** pgBackRest conserva respaldos completos semanales con retención por tiempo de 21 días (`repo1-retention-full-type=time`, `repo1-retention-full=21`). Como pgBackRest mantiene además el respaldo completo previo necesario para recuperar el inicio de esa ventana, el respaldo más antiguo que puede contener los datos borrados caduca a más tardar a los 28 días. Esto cumple el plazo de 30 días de RF-063 y conserva la recuperación a un punto en el tiempo exigida por RNF-FIA-06. Se verifica trimestralmente (ETS QA-PRV-05).
5. Los logs no contienen datos personales (RNF-SEG-08), así que no requieren borrado.

### 4.13 Canal en tiempo real (WebSocket)

Con la app del tutor en primer plano, el estado de las sesiones y las alertas llegan por WebSocket sin recargar (RF-045). El protocolo completo (eventos, payloads, códigos de cierre) está en la [ETS §3.5](ETS-SafeRoute.md#35-protocolo-websocket).

| Aspecto | Decisión |
|---|---|
| Usuarios | Solo la app del tutor, solo en primer plano. La app del menor no abre WebSocket (batería, ADR-017). |
| Implementación | `TextWebSocketHandler` de Spring WebSocket en `saferoute-api`, ruta `/ws/v1`, subprotocolo `saferoute.v1`, sin STOMP. |
| Autenticación | JWT del tutor en el encabezado `Authorization` del handshake; renovación con el mensaje `auth:refresh`. |
| Autorización | Cada `child:subscribe` comprueba la pertenencia al grupo; la revocación cierra la conexión con `4403`. |
| Distribución entre instancias | El Worker ejecuta `NOTIFY saferoute_realtime` en la misma transacción que el evento; cada instancia del API escucha con `LISTEN` en una conexión dedicada y envía a sus sesiones suscritas. Sin broker. |
| Recuperación | Reconexión con espera exponencial y `sync:request` desde el último cursor (identificador UUID v7 del último `safety_event`). |
| Garantía | Canal de conveniencia: el push y la bandeja siguen siendo la vía garantizada. |
| Privacidad | Las lecturas de la verificación cada 20 min no se emiten como `location:ping`; solo las consultas del tutor y las ubicaciones de eventos. |
| Latencia | p95 ≤ 2 s desde el commit del evento (RNF-PER-06). |

---

## 5. Diseño del frontend móvil

### 5.1 Plataforma

| Aspecto | Elección |
|---|---|
| Lenguaje | Java, nivel de lenguaje 17 con *core library desugaring* |
| SDK | `minSdk` 29 (Android 10), `targetSdk` 36 y `compileSdk` 37 (v0.14.1: okhttp-android 5.5, ACRA 5.14 y AboutLibraries 15.3 exigen compilar contra la API 37) |
| Build | Gradle + Android Gradle Plugin |
| IDE | Android Studio (gratuito) |
| Interfaz | Android Views con XML, ViewBinding y Material Components (Jetpack Compose requiere Kotlin, fuera de RD-01) |
| Arquitectura de presentación | MVVM: `Fragment` + `ViewModel` + `LiveData` |
| Navegación | Navigation Component con un *nav graph* por modo |
| Inyección de dependencias | Hilt |
| Red | Retrofit + OkHttp + Moshi; WebSocket de OkHttp para el canal en tiempo real del modo Tutor |
| Persistencia local | Room (cola offline de eventos, caché de menores y destinos) |
| Trabajo en segundo plano | WorkManager |
| Ubicación | Google Play Services Location: `GeofencingClient`, `FusedLocationProviderClient` |
| Push | Firebase Cloud Messaging |
| Mapas | MapLibre Native Android con teselas propias (§11) |
| Almacenamiento seguro | Tink con clave maestra en Android Keystore |
| Escaneo de QR | ZXing Android Embedded |
| Inicio de sesión con Google | AndroidX Credential Manager + Google Identity Services |

### 5.2 Estructura del proyecto

```
android/
├── settings.gradle
├── build.gradle
└── app/
    └── src/
        ├── main/java/mx/saferoute/app/
        │   ├── SafeRouteApplication.java
        │   ├── MainActivity.java
        │   ├── core/
        │   │   ├── network/        ApiClient, AuthInterceptor, TokenAuthenticator, ProblemParser
        │   │   ├── auth/           SessionManager, SecureTokenStore (Tink)
        │   │   ├── location/       GeofenceManager, GeofenceBroadcastReceiver, BootReceiver,
        │   │   │                   LocationRequestWorker,
        │   │   │                   EventUploadWorker, HeartbeatWorker, GeofenceSyncWorker,
        │   │   │                   GeoMath (Haversine y clasificación, ETS §1.4.5)
        │   │   ├── realtime/       RealtimeClient (WebSocket de OkHttp, solo modo Tutor)
        │   │   ├── notifications/  SafeRouteMessagingService, NotificationChannels,
        │   │   │                   NotificationRenderer
        │   │   ├── permissions/    PermissionChecker, OemBatteryGuide
        │   │   ├── data/           SafeRouteDatabase (Room), DAOs, RoomNameDirectory,
        │   │   │                   Loaded y LoadError (resultado de carga con caché)
        │   │   └── di/             módulos Hilt
        │   ├── shared/
        │   │   ├── ui/             vistas y estilos Material reutilizables
        │   │   ├── map/            MapViewFactory, GeofenceOverlay
        │   │   └── util/           formato de fechas y distancias
        │   └── feature/
        │       ├── auth/           ui/, data/
        │       ├── family/
        │       ├── children/
        │       ├── dashboard/      pantalla Inicio: panel y estadísticas (v0.14)
        │       ├── destinations/
        │       ├── events/         historial con filtros y paginación (v0.14)
        │       ├── location/
        │       ├── settings/
        │       └── childmode/
        ├── main/res/
        ├── test/                   pruebas unitarias JVM (JUnit, Mockito, Robolectric)
        └── androidTest/            pruebas instrumentadas (Espresso)
```

Cada feature contiene `ui/` (fragments, view models, adaptadores) y `data/` (servicio Retrofit, DTOs, repositorio y mapeo). Un feature no importa clases de otro feature; lo compartido sube a `core` o `shared`. Se verifica con ArchUnit sobre las clases compiladas en las pruebas unitarias.

### 5.3 Modo de la app

Al primer arranque se elige **Soy tutor** o **Soy menor**. El modo se guarda cifrado y determina el *nav graph*. Cambiar de modo exige cerrar sesión o desvincular el dispositivo.

```mermaid
flowchart TD
    A["Arranque"] --> P{"¿Google Play Services disponible?"}
    P -- "No" --> X["Pantalla de dispositivo no compatible<br/>(DEV-004)"]
    P -- "Sí" --> B{"¿Modo guardado?"}
    B -- "No" --> C["Selección de modo"]
    B -- "Tutor" --> D{"¿Sesión válida?"}
    B -- "Menor" --> E{"¿Dispositivo vinculado?"}
    C -- "Soy tutor" --> D
    C -- "Soy menor" --> E
    D -- "No" --> F["Inicio de sesión / registro"]
    D -- "Sí" --> CS{"¿Consentimiento de la versión<br/>vigente del aviso?"}
    CS -- "No" --> CN["Nuevo aviso de privacidad"]
    CS -- "Sí" --> GS{"¿Pertenece a más de un grupo<br/>y no hay grupo elegido?"}
    CN --> GS
    GS -- "Sí" --> GP["Selector de grupo familiar"]
    GS -- "No" --> G["Navegación Tutor<br/>Inicio · Destinos · Historial · Ajustes"]
    GP --> G
    E -- "No" --> H["Vinculación: escaneo de QR o código"]
    E -- "Sí" --> I{"¿Permisos completos?"}
    H --> I
    I -- "No" --> J["Asistente de permisos"]
    I -- "Sí" --> K["Pantalla de transparencia<br/>+ geocercas registradas"]
    J --> K
```

**Navegación (v0.17).** La actividad única usa Navigation Component con un solo grafo (`res/navigation/nav_graph.xml`) para los dos modos. `MainViewModel` sigue decidiendo la pantalla raíz según el flujo de arriba y `MainActivity` la abre limpiando la pila (`popUpTo(nav_graph, inclusive)`). Las pestañas (Inicio, Historial, Menores, Destinos, Ajustes) tienen los mismos ids que el menú, y `NavigationUI` marca la pestaña activa. Elegir una pestaña regresa a Inicio en la pila (`popUpTo(nav_dashboard)`, `launchSingleTop`), y el editor de destinos, el grupo familiar, Eventos y los enlaces del correo se apilan encima. `NavHostFragment` (`defaultNavHost`) atiende el botón Atrás. Los fragmentos navegan mediante la interfaz `Navigator`, que `MainActivity` implementa con el `NavController`.

| Deep link (`saferoute://`) | Origen | Destino | Condición |
|---|---|---|---|
| `events/{safetyEventId}` | Toque en la notificación push (`NotificationRenderer`) | Eventos; marca como leído el aviso de ese evento | Sesión de tutor; si no la hay, se aplica al iniciarla |
| `auth/verify-email?token=` | Correo de verificación (RF-003) | `AccountLinkFragment`, que verifica al abrir | Cualquier estado |
| `auth/reset-password?token=` | Correo de recuperación (RF-004) | `AccountLinkFragment`, que pide la nueva contraseña | Cualquier estado |
| `invitations/accept?token=` | Enlace de invitación (RF-011) | Acepta la invitación y cambia al grupo nuevo | Sesión de tutor |
| `pair?code=` | QR de vinculación leído con la cámara del sistema (RF-015) | Vinculación del modo menor con el código prellenado | Sin sesión o en la vinculación |

`DeepLinks` resuelve los enlaces de `auth/` y `events/` hacia los destinos del grafo y sus argumentos. `MainActivity` los guarda y los aplica cuando el estado lo permite. No se declaran como `<deepLink>` en el grafo, porque `NavController` los abriría solo al crear la actividad y, con `FLAG_ACTIVITY_NEW_TASK`, reiniciaría la tarea con una pila que la pantalla raíz descartaría. La actividad es `singleTop`, así que un enlace con la app abierta llega por `onNewIntent`. Un enlace desconocido se ignora.

### 5.4 Pantallas del modo Tutor

| Pantalla | Contenido | Requerimientos |
|---|---|---|
| Inicio | Eventos de hoy en la zona del teléfono (llegadas, salidas, no llegadas, regresos); tarjeta por menor: estado (en destino, en camino, no ha llegado, fuera, sin conexión, sin vigilancia), próxima ventana, estado del dispositivo; estadísticas por día, semana o mes de los últimos 30 días con los periodos parciales marcados. Tocar una tarjeta abre el historial del menor. Se actualiza en vivo por WebSocket (pendiente, RF-045) | RF-043, RF-045, RF-055 |
| Detalle de menor | Destinos, eventos recientes, botón "Ver ubicación actual" | RF-050 |
| Lista de destinos | Estado: activo, pausado, pendiente de sincronizar | RF-025, RF-027 |
| Editor de destino | Mapa MapLibre, búsqueda de dirección (Photon vía API), control del radio con vista previa del círculo, menores, horario, tolerancia | RF-020 – RF-024 |
| Historial | Lista con filtros por tipo (chips), menor, destino y días (selector limitado a 30 días), orden ascendente o descendente y carga de la página siguiente al desplazarse; detalle con mapa mientras la ubicación siga disponible; vista de ubicaciones puntuales de los últimos 30 días | RF-052, RF-051, RF-046 |
| Grupo familiar | Tutores, invitaciones, menores, generación del QR de vinculación | RF-010 – RF-019 |
| Selector de grupo familiar | Lista de los grupos del tutor; se muestra al arrancar si pertenece a varios y no hay uno elegido, y desde la barra superior en cualquier momento. El grupo elegido se recuerda en el dispositivo. | RF-013 |
| Nuevo aviso de privacidad | Resumen de cambios, enlace al aviso completo y aceptación; bloquea el resto de la app hasta aceptar | RF-061 |
| Ajustes | Preferencias de notificación, alertas prioritarias, privacidad, exportación, licencias de código abierto, eliminar cuenta | RF-053, RF-054, RF-060 – RF-063, RNF-LIC-04 |
| Eventos (v0.17) | Bandeja de avisos recibidos (`GET /me/notifications`), con los no leídos marcados y los prioritarios señalados, paginada. Tocar un aviso lo marca como leído (`POST /me/notifications/{id}/read`) y abre el historial del menor. Se abre desde Inicio o desde la notificación push. | RF-038 – RF-040 |
| Enlace del correo (v0.17) | Verificación del correo al abrir el enlace, o formulario de nueva contraseña con la regla de RF-005 | RF-003, RF-004 |

**Modo tutor, fase 1 (v0.15).** `MainActivity` decide la pantalla raíz con `MainViewModel`: sin sesión, `AuthFragment` (registro e inicio de sesión en una pantalla con dos modos; el registro envía la versión del aviso aceptada); con consentimientos pendientes, `ConsentFragment` (RF-061); con varios grupos y ninguno válido elegido, `GroupPickerFragment` (RF-013); si no, la navegación inferior con Inicio, Historial, Menores, Destinos y Ajustes. El editor de destinos y el grupo familiar se apilan sobre la pestaña. Sin red y con un grupo ya elegido, la app entra a Inicio con la caché.

| Pieza | Diseño |
|---|---|
| Sesión | `SessionManager` guarda tokens, identidad y grupo en `EncryptedKeyValueStore` (AES-256-GCM de Tink con clave del Android Keystore; la clave del valor es dato asociado). Es `AccessTokenProvider` y `CurrentFamilyGroup`, y avisa por `LiveData` cuando la sesión termina. |
| Renovación | `TokenAuthenticator` (OkHttp) renueva con `/auth/refresh` ante un 401 y repite la petición una vez; si otro hilo ya renovó, usa el token nuevo; si la renovación falla, cierra la sesión. La cuenta usa un cliente sin renovación para no llamarse a sí misma. |
| Errores | `ApiCalls` extrae solo el `code` del problem+json; `ErrorMessages` lo traduce (AUT-001, AUT-004, PRV-001, DST-002, …) y, sin código, usa el tipo de error. |
| Hilos | `AppExecutors` (fondo y principal); las pruebas usan ejecutores directos. |
| Destinos | `DestinationForm` aplica las reglas de RF-021 a RF-024 y RF-034 antes de enviar; un horario semanal por destino en la app. La ubicación se escribe en coordenadas hasta integrar MapLibre y Photon (§11). |
| Push | `PushTokenRegistrar` implementa `PushRegistration`; sin `google-services.json` (ambiente local) no llama a Firebase. |
| Google (v0.17) | `GoogleIdTokenSource` obtiene el ID token con Credential Manager (`GetGoogleIdOption`) y `POST /auth/google` lo canjea. El client ID de servidor llega por `-Psaferoute.googleServerClientId` (`BuildConfig.GOOGLE_SERVER_CLIENT_ID`); sin él, el botón no aparece. Una cuenta nueva sin aviso aceptado recibe PRV-001 y la pantalla pasa a registro para aceptarlo. |
| Grupo familiar (v0.17) | El tutor principal toca el título para renombrar el grupo (`PATCH /family-groups/{id}`, RF-010). La invitación por enlace se acepta con `POST /invitations/{token}/accept` (RF-011). |
| Mapeo (v0.17) | Cada característica convierte JSON a modelo en su `*Mapper` (`AccountMapper`, `FamilyMapper`, `DashboardMapper`, `HistoryMapper`, `InboxMapper`, `ChildModeMapper`) y descarta los elementos incompletos. |

**Inicio e Historial (v0.14).** `MainActivity` aloja `DashboardFragment` y `HistoryFragment` con una `BottomNavigationView`; la selección de modo y las demás pantallas se agregan después. Cada pantalla tiene un view model de Hilt que ejecuta el repositorio en un hilo de fondo y aplica el resultado en el hilo principal sobre el estado vigente (`DashboardUiState`, `HistoryUiState`: transiciones puras, probadas sin Android). Una respuesta de un filtro o periodo anterior se descarta.

| Caché Room (`SafeRouteDatabase`) | Contenido | Uso sin red |
|---|---|---|
| `dashboard_summary` | Conteos de hoy y hora de obtención por grupo | Último panel con su antigüedad |
| `child_status` | Tarjeta de cada menor y estado de su dispositivo | Último panel; nombres para historial y avisos |
| `destination_name` | Nombre y zona de cada destino del grupo | Filtro de destino; nombres para historial y avisos |
| `cached_event` | Eventos recibidos del historial (solo identificadores, tipo y hora) | Primera página con los mismos filtros, sin paginación |

La caché no guarda más que el servidor: los eventos de más de 30 días se borran al recibir cada página. Es reconstruible, por lo que un cambio de esquema la recrea (`fallbackToDestructiveMigration`). Las estadísticas no se guardan. `RoomNameDirectory` implementa `NameDirectory` (§10.1) sobre `child_status` y `destination_name`.

### 5.5 Modo Menor: geocercas y ubicación

**Geocercas por destino.** `GeofenceManager` registra dos geocercas por destino asignado con `GeofencingClient`:

| `requestId` | Radio | Transición | Parámetros | Uso |
|---|---|---|---|---|
| `dst:{destinationId}:in` | Radio del destino | `GEOFENCE_TRANSITION_DWELL` | `setLoiteringDelay(60_000)` | Llegada (RF-030) |
| `dst:{destinationId}:out` | Radio + 50 m | `GEOFENCE_TRANSITION_EXIT` | `setNotificationResponsiveness(30_000)` | Inicio de una posible salida (RF-032) |

Con 10 destinos por menor son 20 geocercas, dentro del límite de 100 por app. `setInitialTrigger(INITIAL_TRIGGER_DWELL)` detecta si el menor ya está dentro al registrar.

**Recepción.** Las transiciones llegan a `GeofenceBroadcastReceiver` mediante un `PendingIntent` mutable. El receptor no hace trabajo largo: escribe el evento en la cola Room y encola un `EventUploadWorker` *expedited*. El `EXIT` se envía al cruzar radio + 50 m. La confirmación de 3 minutos (RF-032) corresponde al servidor (`departure-confirmation`, §9.6), como indica la tabla de implementación de esta sección; el teléfono no la hace. **Brecha (v0.20):** hoy el servidor registra la salida de inmediato al recibir un `GEOFENCE_EXIT` con lectura `OUTSIDE` (`SafetyEventService.applyExit`); solo las salidas detectadas por la verificación pasan por `departure-confirmation`. Ver TRAZABILIDAD O-10.

**Reregistro obligatorio.** Android elimina las geocercas en varios casos, y la app debe volver a registrarlas:

| Disparador | Mecanismo |
|---|---|
| Reinicio del dispositivo | `BootReceiver` (`BOOT_COMPLETED`) |
| Actualización de la app | `BootReceiver` (`MY_PACKAGE_REPLACED`) |
| Ubicación desactivada y reactivada | `GEOFENCE_NOT_AVAILABLE` en el receptor + comprobación en `HeartbeatWorker` |
| Datos de Google Play Services borrados | Comprobación en `HeartbeatWorker` |
| Cambio de configuración en el servidor | Push de datos `CONFIG_CHANGED` |

**Cola offline.** Todo evento se guarda primero en Room con un `eventId` UUID v7 generado en el dispositivo y la hora real del hecho. `EventUploadWorker` envía lotes con restricción de red, con reintento exponencial de WorkManager. El backend deduplica por `eventId` (RF-036, RF-037).

**Sincronización de geocercas.** `GET /api/v1/device/geofences` al arrancar, al recibir `CONFIG_CHANGED` y cada 6 horas (`PeriodicWorkRequest`). La respuesta trae `configVersion`; el dispositivo confirma la versión aplicada en el latido, y el backend sabe qué destinos siguen "pendientes de sincronizar".

**Permisos.** En Android 10 se solicita `ACCESS_BACKGROUND_LOCATION` tras `ACCESS_FINE_LOCATION`; en Android 11+ el usuario debe elegir "Permitir todo el tiempo" en la configuración del sistema, y el asistente lo lleva a esa pantalla con una explicación previa. También se verifican `POST_NOTIFICATIONS` (Android 13+), ubicación precisa y la exclusión de optimización de batería, con una guía específica por fabricante (`OemBatteryGuide`). Cualquier cambio se reporta con `PERMISSION_CHANGED` (RF-040).

**Solicitudes de ubicación.** Un mensaje FCM de datos de prioridad alta `LOCATION_REQUEST` llega a `SafeRouteMessagingService.onMessageReceived`, que encola `LocationRequestWorker` *expedited*. El worker llama a `getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, token)` con 25 s de tiempo máximo y envía el resultado a `POST /api/v1/device/locations`. 3 lecturas por hora están dentro de los límites de ubicación en segundo plano de Android. Cuando el sistema ejecuta el trabajo como Foreground Service (Android < 12 o sin cuota de trabajos *expedited*), lo hace con `getForegroundInfo()` de tipo `location` y una notificación silenciosa que dura solo la lectura; nunca hay un servicio en primer plano permanente (ADR-018, [ETS §2.4](ETS-SafeRoute.md#24-persistencia-y-tareas-en-segundo-plano-en-android)).

**Ubicación simulada.** `Location.isMock()` se envía en cada lectura (RT-04).

**Latido.** `HeartbeatWorker` envía batería, permisos y `configVersion` cada 15 minutos (mínimo de WorkManager) mientras haya una ventana activa conocida por el dispositivo, y en cada respuesta a una verificación.

**Implementación (v0.17).**

| Pieza | Implementación |
|---|---|
| Registro | `PlayGeofenceRegistrar` (implementa `GeofenceRegistrar`) registra las dos geocercas de la tabla anterior por destino. Requiere ubicación precisa y «todo el tiempo»; sin ellas no registra nada. |
| Sincronización | `GeofenceSyncWorker` descarga `GET /device/geofences` y, solo si las geocercas quedaron registradas, guarda la versión que el latido reporta como `appliedConfigVersion`. Se programa al vincular, al reiniciar o actualizar la app (`BootReceiver`), tras conceder un permiso, y cuando el latido recibe una `configVersion` mayor que la aplicada. |
| Recepción | `GeofenceBroadcastReceiver` convierte DWELL en `dst:{id}:in` a `GEOFENCE_DWELL` y EXIT en `dst:{id}:out` a `GEOFENCE_EXIT`, con la posición que disparó la transición (incluido `isMock`) y la batería. Si el sistema reporta `GEOFENCE_NOT_AVAILABLE`, encola ese evento. |
| Cola offline | `DeviceEventQueue` guarda cada evento en `device_event_outbox` (Room) con un `eventId` generado en el teléfono. `DeviceEventsWorker` envía lotes de hasta 100 a `POST /device/events` con restricción de red y espera exponencial, y borra lo aceptado, lo repetido y lo rechazado. |

Diferencias con el diseño anterior:

- La confirmación de salida a los 3 minutos la hace el servidor (`departure-confirmation`, §9.6), no un `ExitConfirmationWorker` en el teléfono.
- El latido de 15 minutos sustituye a la sincronización periódica de 6 horas y al push `CONFIG_CHANGED`.
- El `eventId` es UUID v4.
- Ya no se guarda como aplicada la versión que el servidor envía en el latido o en la vinculación: el tutor ve «pendiente de sincronizar» hasta que el teléfono registra las geocercas.

### 5.6 Manejo de errores en la app

- `ProblemParser` interpreta `application/problem+json`: `code` decide el mensaje (recursos de cadenas por código) y `errors[]` se asigna a los campos del formulario con `VAL-001`.
- La opción "Reportar un problema" incluye `code` y `correlationId`.
- Sin red, se muestra un estado sin conexión y se conserva lo capturado.

### 5.7 Accesibilidad

WCAG 2.1 AA (RNF-USA-02): `contentDescription` en todo control, objetivos de toque ≥ 48 dp, tamaños en `sp`, contraste ≥ 4,5:1 y una alternativa numérica al control del radio para TalkBack. Se revisa con Accessibility Scanner y las comprobaciones de accesibilidad de Espresso.

---

## 6. Modelo de datos

### 6.1 Convenciones

PostgreSQL 18, base de datos nueva y en inglés. Se conservan los principios del estándar de base de datos de Ryndem y se adapta la forma de los nombres a PostgreSQL (ADR-009):

| Regla | Aplicación |
|---|---|
| Nombres | `snake_case`, singular: `watch_session`, `safety_event`. PostgreSQL convierte a minúsculas los identificadores sin comillas, y `camelCase` obligaría a entrecomillar cada nombre. |
| Clave primaria | `<tabla>_id uuid NOT NULL DEFAULT uuidv7()` |
| Campos de control | `created_at` y `updated_at` (`timestamptz NOT NULL DEFAULT now()`), `is_active` (`boolean NOT NULL DEFAULT true`) en toda tabla |
| Catálogos | Prefijo `cat_` y clave de negocio estable `code` |
| Cadenas | `varchar(50)`, `varchar(500)` o `text` |
| Coordenadas | `numeric(9,6)` (resolución ~0,1 m) |
| Restricciones | Con nombre explícito: `pk_`, `fk_`, `uq_`, `ck_`, `ix_` |
| Concurrencia | Columna `version bigint` con `@Version` de JPA en tablas con transiciones de estado |
| Migraciones | Flyway en `saferoute-infrastructure/src/main/resources/db/migration/`: `V0_1` (db-scheduler), `V1__initial_schema`, `V2__indexes`, `V3__constraints`, `V4__audit`, `V5__refresh_token_authenticated_at`, `V6__pairing_code_active_hash`, `V7__geofence_config_version`, `V8__partition_maintenance` y `R__cat_event_type` (repetible). `db/dev/R__dev_privacy_notice` publica un aviso de privacidad de prueba y solo se incluye en dev (`spring.flyway.locations`). Toda migración nueva es un archivo versionado nuevo, revisado en el PR; nunca se edita una ya aplicada |

### 6.2 Diagrama entidad-relación

El diagrama entidad-relación es único y está en la [ETS §4.6](ETS-SafeRoute.md#46-diagrama-entidad-relación). Incluye las 29 tablas de las migraciones `V0_1` a `V8`, con PK, FK, restricciones únicas, cardinalidades y las referencias lógicas sin clave foránea, como la cola `scheduled_tasks`.

Hasta la v0.18 esta sección tenía su propio diagrama. Lo retiró la v0.19 porque divergía del DDL: mostraba un solo dispositivo por menor, omitía 5 tablas y 14 claves foráneas, y no mostraba la cola. La auditoría completa está en la ETS §4.6.1.

### 6.3 Diccionario de datos

Los campos de control (`created_at`, `updated_at`, `is_active`) están en todas las tablas y se omiten abajo.

#### Identidad y grupo familiar

**`guardian`**

| Columna | Tipo | Nulo | Descripción |
|---|---|---|---|
| `guardian_id` | `uuid` | No | PK |
| `email` | `varchar(500)` | No | Único (`uq_guardian_email`), en minúsculas |
| `password_hash` | `varchar(500)` | Sí | Argon2id; nulo si solo usa Google |
| `display_name` | `varchar(50)` | No | |
| `phone_number` | `varchar(50)` | Sí | E.164 |
| `photo_url` | `varchar(500)` | Sí | |
| `is_email_verified` | `boolean` | No | |
| `deletion_requested_at` | `timestamptz` | Sí | Previo al borrado físico |

**`external_login`** — `external_login_id`, `guardian_id` (FK), `provider` (`varchar(50)`, `ck_external_login_provider`: `google`), `subject` (`varchar(500)`). Único `(provider, subject)`.

**`account_token`** — `account_token_id`, `guardian_id` (FK), `purpose` (`ck_account_token_purpose`: `email_verification`, `password_reset`), `token_hash` (único), `expires_at` (24 h o 60 min según el propósito), `used_at`. Tokens de un solo uso enviados por correo; solo se guarda su hash.

**`refresh_token`** — `refresh_token_id`, `principal_type` (`guardian` | `device`), `principal_id`, `token_hash` (único), `family_id`, `authenticated_at` (momento del ingreso con credenciales que originó la familia; se copia al rotar), `expires_at` (nulo para dispositivo), `revoked_at`, `replaced_by_token_id`.

**`family_group`** — `family_group_id`, `name` (`varchar(50)`), `owner_guardian_id` (FK).

**`family_membership`** — `family_membership_id`, `family_group_id` (FK), `guardian_id` (FK), `role` (`ck_family_membership_role`: `owner`, `member`). Único `(family_group_id, guardian_id)`.

**`invitation`** — `invitation_id`, `family_group_id` (FK), `invited_by_guardian_id` (FK), `email` (nulo si es por enlace), `token_hash` (único), `expires_at`, `accepted_at`, `accepted_by_guardian_id`.

#### Menores y dispositivos

**`child`** — `child_id`, `family_group_id` (FK), `display_name` (`varchar(50)`), `birth_year` (`smallint`, `ck_child_birth_year`), `photo_url`, `geofence_config_version` (V7: versión de la configuración de geocercas del menor, la que su dispositivo confirma en el latido).

**`device`**

| Columna | Tipo | Nulo | Descripción |
|---|---|---|---|
| `device_id` | `uuid` | No | PK |
| `child_id` | `uuid` | No | FK; índice único parcial `WHERE is_active` (RF-016) |
| `manufacturer`, `model` | `varchar(50)` | No | Para diagnóstico por fabricante |
| `os_version`, `app_version` | `varchar(50)` | No | |
| `push_token` | `varchar(500)` | Sí | Token FCM |
| `location_permission` | `varchar(50)` | No | `always`, `while_in_use`, `denied` |
| `is_precise_location` | `boolean` | No | |
| `is_battery_optimization_exempt` | `boolean` | No | |
| `pairing_status` | `varchar(50)` | No | `complete`, `incomplete` |
| `battery_level` | `smallint` | Sí | 0–100 |
| `applied_config_version` | `integer` | No | |
| `last_seen_at` | `timestamptz` | Sí | |
| `paired_at` | `timestamptz` | No | |
| `unpaired_at` | `timestamptz` | Sí | |

**`pairing_code`** — `pairing_code_id`, `child_id` (FK), `code_hash` (único solo entre códigos activos sin canjear, `uq_pairing_code_code_hash_active`, V6: con 6 dígitos los choques con códigos ya usados serían frecuentes), `expires_at` (+15 min), `redeemed_at`, `is_active` (falso al canjearlo o al emitir otro), `created_by_guardian_id`.

#### Destinos y sesiones

**`destination`**

| Columna | Tipo | Nulo | Descripción |
|---|---|---|---|
| `destination_id` | `uuid` | No | PK |
| `family_group_id` | `uuid` | No | FK |
| `name` | `varchar(50)` | No | |
| `icon` | `varchar(50)` | No | |
| `address` | `varchar(500)` | Sí | |
| `latitude` | `numeric(9,6)` | No | `ck_destination_latitude` (−90 a 90) |
| `longitude` | `numeric(9,6)` | No | `ck_destination_longitude` (−180 a 180) |
| `radius_meters` | `integer` | No | `ck_destination_radius_meters` (100 a 1 000) |
| `time_zone_id` | `varchar(50)` | No | IANA, p. ej. `America/Mexico_City` |
| `status` | `varchar(50)` | No | `active`, `paused` |
| `config_version` | `integer` | No | Se incrementa en cada cambio |

**`destination_child`** — `destination_child_id`, `destination_id` (FK), `child_id` (FK), `config_version` (V7: versión del menor en la que entró en vigor el último cambio del destino). Único `(destination_id, child_id)`: quitar un menor desactiva su fila y volver a asignarlo la reactiva. El límite de 10 destinos activos por menor se valida en el servicio con `DestinationAssignmentPolicy`.

**`destination_schedule`**

| Columna | Tipo | Nulo | Descripción |
|---|---|---|---|
| `destination_schedule_id` | `uuid` | No | PK |
| `destination_id` | `uuid` | No | FK |
| `recurrence_type` | `varchar(50)` | No | `once`, `weekly` |
| `specific_date` | `date` | Sí | Requerido si `once` (`ck_destination_schedule_recurrence`) |
| `days_of_week` | `smallint[]` | Sí | ISO 1 = lunes … 7 = domingo; requerido si `weekly` |
| `window_start_time` | `time` | No | Hora local del destino |
| `window_end_time` | `time` | No | `ck_destination_schedule_window_order` |
| `expected_arrival_time` | `time` | Sí | `ck_destination_schedule_expected_arrival_in_window` |
| `tolerance_minutes` | `smallint` | No | 5–60, por defecto 15 |

**`watch_session`**

| Columna | Tipo | Nulo | Descripción |
|---|---|---|---|
| `watch_session_id` | `uuid` | No | PK |
| `destination_schedule_id` | `uuid` | No | FK |
| `destination_id` | `uuid` | No | FK (desnormalizado) |
| `child_id` | `uuid` | No | FK |
| `session_date` | `date` | No | Fecha civil en la zona del destino |
| `window_starts_at`, `window_ends_at` | `timestamptz` | No | |
| `arrival_deadline_at` | `timestamptz` | Sí | Hora esperada + tolerancia |
| `status` | `varchar(50)` | No | `scheduled`, `awaiting`, `overdue`, `present`, `away`, `closed`, `cancelled` (`ck_watch_session_status`) |
| `arrived_at` | `timestamptz` | Sí | Primera llegada |
| `last_departed_at` | `timestamptz` | Sí | |
| `verification_cycle` | `integer` | No | Ciclo vigente |
| `last_verified_at` | `timestamptz` | Sí | |
| `pending_departure_since` | `timestamptz` | Sí | Salida sospechada pendiente de confirmar |
| `consecutive_failed_checks` | `smallint` | No | |
| `is_offline_alerted` | `boolean` | No | Alerta de sin conexión ya emitida en la sesión |
| `version` | `bigint` | No | Bloqueo optimista |

Restricción `uq_watch_session_schedule_child_date` sobre `(destination_schedule_id, child_id, session_date)`. Índice `ix_watch_session_child_id_status`.

#### Eventos y ubicación

**`device_event`** (retención 30 días)

| Columna | Tipo | Nulo | Descripción |
|---|---|---|---|
| `device_event_id` | `uuid` | No | **Generado en el dispositivo** (UUID v7). Clave primaria `(device_event_id, occurred_at)` por el particionado |
| `device_id` | `uuid` | No | FK |
| `type` | `varchar(50)` | No | `GEOFENCE_DWELL`, `GEOFENCE_EXIT`, `PERMISSION_CHANGED`, `BATTERY_LOW`, `GEOFENCE_NOT_AVAILABLE` |
| `destination_id` | `uuid` | Sí | |
| `occurred_at` | `timestamptz` | No | Hora del hecho tal como la reporta el dispositivo; inmutable y clave de partición |
| `effective_occurred_at` | `timestamptz` | No | Hora que usan las reglas: `occurred_at` corregida si supera `received_at` + 2 min (§8.2) |
| `received_at` | `timestamptz` | No | |
| `latitude`, `longitude` | `numeric(9,6)` | Sí | |
| `accuracy_meters` | `numeric(7,1)` | Sí | |
| `is_mock` | `boolean` | No | |
| `payload` | `jsonb` | Sí | Datos específicos del tipo |
| `processing_status` | `varchar(50)` | No | `pending`, `processed`, `ignored` |

**`location_sample`** (retención 30 días, particionada por mes) — `location_sample_id`, `device_id` (FK), `child_id` (FK, para el historial aunque cambie el dispositivo), `location_request_id` (nulo), `source` (`on_demand`, `verification`, `event`; el latido no transporta ubicación), `captured_at`, `latitude`, `longitude`, `accuracy_meters`, `is_mock`. Clave primaria `(location_sample_id, captured_at)` por el particionado. Índices `ix_location_sample_child_id_captured_at` e `ix_location_sample_device_id_captured_at`. DDL completo en la [ETS §4.2](ETS-SafeRoute.md#42-migraciones-flyway).

**`location_request`** — `location_request_id`, `child_id` (FK), `requested_by_guardian_id` (FK, nulo si lo pide el sistema), `reason` (`on_demand`, `verification`, `arrival_deadline`, `arrival_confirmation`), `watch_session_id` (FK, nulo), `status` (`pending`, `fulfilled`, `timed_out`), `responded_at`.

**`cat_event_type`** — `event_type_id`, `code` (`ARRIVAL`, `LATE_ARRIVAL`, `DEPARTURE`, `RETURN`, `NO_ARRIVAL`, `PERMISSION_REVOKED`, `DEVICE_OFFLINE`, `DEVICE_RECONNECTED`, `BATTERY_LOW`, `LOCATION_QUERY`), `is_priority_by_default`, `description`. Se llena con un script Flyway que identifica cada fila por `code`.

**`safety_event`**

| Columna | Tipo | Nulo | Descripción |
|---|---|---|---|
| `safety_event_id` | `uuid` | No | PK |
| `child_id` | `uuid` | No | FK |
| `event_type_id` | `uuid` | No | FK → `cat_event_type` |
| `watch_session_id` | `uuid` | Sí | FK |
| `destination_id` | `uuid` | Sí | FK |
| `location_sample_id` | `uuid` | Sí | Muestra asociada, sin FK (la muestra se purga a los 30 días) |
| `occurred_at` | `timestamptz` | No | Hora real del hecho |
| `latitude`, `longitude` | `numeric(9,6)` | Sí | El evento completo se elimina a los 30 días (§4.12) |
| `accuracy_meters` | `numeric(7,1)` | Sí | |
| `is_location_unverified` | `boolean` | No | Ubicación simulada detectada |
| `detected_by` | `varchar(50)` | Sí | `geofence_dwell`, `geofence_exit`, `verification`, `arrival_deadline`, `device_report`, `on_demand` |
| `actor_guardian_id` | `uuid` | Sí | Tutor que consultó la ubicación |
| `dedup_key` | `varchar(500)` | No | Único; p. ej. `ARRIVAL:{watch_session_id}` |

Índice `ix_safety_event_child_id_occurred_at` (`occurred_at DESC`) para el historial, el panel y las estadísticas (v0.14).

**`safety_event_daily_stat`** — `safety_event_daily_stat_id`, `stat_date`, `event_type_id` (FK), `event_count`. Único `(stat_date, event_type_id)`. Agregado anónimo que conserva los conteos por día y tipo cuando los eventos se purgan a los 30 días; no contiene menor, grupo ni coordenadas.

#### Notificaciones

**`guardian_push_token`** — `guardian_push_token_id`, `guardian_id` (FK), `token` (único), `last_registered_at`, `invalidated_at`.

**`notification_preference`** — `notification_preference_id`, `guardian_id` (FK), `destination_id` (FK, nulo = global), `event_type_id` (FK), `is_enabled`, `is_priority`. Único `(guardian_id, destination_id, event_type_id)` con `NULLS NOT DISTINCT`.

**`notification`** — `notification_id`, `safety_event_id` (FK), `guardian_id` (FK), `priority` (`normal`, `high`), `status` (`pending`, `sent`, `failed`, `skipped`), `attempts`, `provider_message_id`, `last_error_code`, `sent_at`, `read_at`. Único `(safety_event_id, guardian_id)`.

#### Privacidad y operación

**`privacy_notice`** — `privacy_notice_id`, `version` (único), `published_at`, `url`.

**`consent`** — `consent_id`, `guardian_id` (FK), `privacy_notice_id` (FK), `scope` (`terms`, `child_location`), `granted_at`, `revoked_at`.

**`data_export`** — `data_export_id`, `family_group_id` (FK), `requested_by_guardian_id` (FK), `status`, `file_path`, `expires_at`.

**`scheduled_tasks`** — tabla propia de db-scheduler (esquema definido por la librería, creado con Flyway).

**`failed_task`** — `failed_task_id`, `task_name`, `task_instance`, `error_code`, `error_detail`, `failed_at`, `correlation_id`.

**`audit_log`** — `audit_log_id`, `occurred_at`, `actor_type` (`guardian`, `device`, `system`, `operator`), `actor_id`, `action` (accesos a ubicaciones, consentimientos, exportaciones, borrados, revocaciones, vinculaciones, restablecimiento de contraseña, reutilización de tokens), `subject_type`, `subject_id`, `family_group_id`, `correlation_id`, `details` (`jsonb` sin datos personales). Sin claves foráneas, para sobrevivir al borrado de lo que referencia; de solo inserción por disparador; retención de 12 meses.

### 6.4 Estimación de volumen

Para 50 000 familias (RNF-ESC-01), 1,5 menores por familia y 2 sesiones diarias por menor:

| Tabla | Filas por día | Filas retenidas | Nota |
|---|---|---|---|
| `watch_session` | 150 000 | ~4,5 M | Retención 30 días |
| `device_event` | ~1 M | ~30 M | Retención 30 días |
| `location_sample` | ~2,3 M | ~70 M | Incluye verificación cada 20 min |
| `safety_event` | ~450 000 | ~13,5 M | Retención 30 días; después, solo `safety_event_daily_stat` |
| `notification` | ~700 000 | ~21 M | Se elimina con su evento (30 días) |
| `scheduled_tasks` | ~3 M ejecuciones | Decenas de miles vivas | Las tareas ejecutadas se eliminan |

`location_sample` y `device_event` se definen como **tablas particionadas por mes** (particionado declarativo nativo de PostgreSQL) desde la primera migración; la purga se hace con `DROP` de la partición vencida.

---

## 7. APIs y endpoints

### 7.1 Convenciones

| Aspecto | Convención |
|---|---|
| Base | `https://<dominio>/api/v1` (local: `http://10.0.2.2:8080/api/v1` desde el emulador) |
| Formato | JSON, propiedades `camelCase`, fechas ISO 8601 en UTC con `Z` |
| Versionado | Por ruta (`/v1`); un cambio incompatible crea `/v2` |
| Autenticación | `Authorization: Bearer <jwt>` |
| Errores | `application/problem+json` con `code` y `correlationId`. `detail` solo se llena en errores de validación (`VAL-*`), junto con `errors[]` por campo; en el resto la descripción del catálogo es interna. Sin token, con un token inválido o vencido, o con el token de otro principal (un dispositivo en una ruta de tutor) se responde `401` con `AUT-001` |
| Paginación | Por cursor: `?limit=50&cursor=<opaco>` → `{ "items": [...], "nextCursor": "..." }` |
| Idempotencia | `Idempotency-Key` en los `POST` de creación (**no implementado**, ETS §3.8 C-12); los eventos del dispositivo usan su `eventId` |
| Correlación | `X-Correlation-Id` aceptado y devuelto |
| Versión mínima de app | `X-App-Version`; si es inferior a la mínima, `426` con `VAL-002` (**no implementado**, ETS §3.8 C-12) |
| Documentación | OpenAPI 3.1 con springdoc-openapi; Swagger UI solo en `dev` y `qa`. La copia versionada está en [`docs/api/openapi.yaml`](../api/openapi.yaml): la prueba `OpenApiDocumentTest` la compara con la que genera el código y falla si el contrato cambió sin regenerarla (`-Dopenapi.update=true`). Cada operación tiene `operationId`, los códigos del catálogo en su descripción y la respuesta `default` con el esquema `Problem` |

### 7.2 Autenticación

v0.15: implementados en `AuthController` todos los de esta tabla salvo `/.well-known/jwks.json`. Las respuestas con tokens llevan `Cache-Control: no-store`; `/auth/password/forgot` responde `202` siempre, exista o no el correo; `/auth/email/resend` requiere sesión.

| Método | Ruta | Descripción | Auth | RF |
|---|---|---|---|---|
| `POST` | `/auth/register` | Registro con correo y contraseña | Pública | RF-001, RF-005 |
| `POST` | `/auth/login` | Inicio de sesión | Pública | RF-001 |
| `POST` | `/auth/google` | Inicio de sesión o registro con ID token de Google | Pública | RF-002 |
| `POST` | `/auth/refresh` | Rotación de tokens | Token de refresco | RNF-SEG-03 |
| `POST` | `/auth/logout` | Revoca el token de refresco | Tutor o dispositivo | |
| `POST` | `/auth/email/verify` | Verifica el correo | Pública | RF-003 |
| `POST` | `/auth/email/resend` | Reenvía la verificación | Tutor | RF-003 |
| `POST` | `/auth/password/forgot` | Envía el enlace de recuperación (respuesta idéntica exista o no el correo) | Pública | RF-004 |
| `POST` | `/auth/password/reset` | Restablece la contraseña | Pública | RF-004 |
| `GET` | `/.well-known/jwks.json` | Claves públicas de firma | Pública | |

### 7.3 Perfil del tutor y preferencias

| Método | Ruta | Descripción | RF |
|---|---|---|---|
| `GET` | `/me` | Perfil, grupos y estado de consentimiento | |
| `PATCH` | `/me` | Actualiza el perfil | F-01 |
| `DELETE` | `/me` | Elimina la cuenta (reautenticación reciente) | RF-006, RF-063 |
| `PUT` | `/me/push-tokens/{token}` | Registra o renueva el token FCM (v0.13: `204`; un token de otro tutor pasa a este; `NTF-001` si es inválido) | RF-039 |
| `DELETE` | `/me/push-tokens/{token}` | Elimina el token | |
| `GET` | `/me/notification-preferences` | Preferencias | RF-053 |
| `PUT` | `/me/notification-preferences` | Reemplaza preferencias | RF-053, RF-054 |
| `GET` | `/me/notifications` | Bandeja (v0.13: `?limit=1..100&cursor=`, de la más reciente a la más antigua, sin nombres; incluye los avisos `skipped`) | RF-038, RF-039 |
| `POST` | `/me/notifications/{notificationId}/read` | Marca como leída | |

### 7.4 Grupo familiar

| Método | Ruta | Descripción | Política | RF |
|---|---|---|---|---|
| `GET` | `/family-groups` | Grupos del tutor | Tutor | RF-013 |
| `GET` | `/family-groups/{familyGroupId}` | Tutores y menores | `GuardianOfFamily` | |
| `PATCH` | `/family-groups/{familyGroupId}` | Renombra | `FamilyOwner` | |
| `POST` | `/family-groups/{familyGroupId}/invitations` | Crea invitación | `FamilyOwner` | RF-011 |
| `POST` | `/invitations/{token}/accept` | Acepta invitación | Tutor | RF-011 |
| `DELETE` | `/family-groups/{familyGroupId}/members/{guardianId}` | Revoca a un tutor | `FamilyOwner` | RF-012 |
| `POST` | `/family-groups/{familyGroupId}/ownership-transfer` | Transfiere el rol de principal | `FamilyOwner` | CU-09 |

Contratos implementados (v0.9):

- `GET /family-groups` responde un arreglo con `familyGroupId`, `name`, `role` del tutor que consulta (`owner` | `member`), `ownerGuardianId` y `memberCount`. Un tutor revocado deja de ver el grupo.
- `GET /family-groups/{id}` devuelve los tutores activos (`guardianId`, `displayName`, `role`, `joinedAt`; sin correo) y los menores. Un tutor ajeno recibe `403` con `FAM-004`; un grupo inexistente, `404` con `FAM-001`.
- `POST /family-groups/{id}/invitations` acepta un cuerpo opcional `{ "email" }`, solo informativo, y responde `201` con `invitationId`, `token`, `inviteUrl` y `expiresAt` (7 días). El enlace se arma con `saferoute.family.invitation-link-base` (por defecto `saferoute://invitations/accept?token=`). El token se entrega una sola vez; la base guarda su hash SHA-256. Un tutor secundario recibe `403` con `FAM-003`.
- `POST /invitations/{token}/accept` responde `200` con el grupo visto por el invitado; una invitación vencida, usada o desconocida responde `410` con `FAM-002`. Un tutor revocado puede volver a entrar con una invitación nueva.
- `DELETE /family-groups/{id}/members/{guardianId}` responde `204`. Revocar al principal responde `409` con `FAM-005`. El revocado pierde el acceso en su siguiente petición porque cada operación consulta la pertenencia; el cierre de su WebSocket con `4403` queda para el canal en tiempo real (§4.13).

### 7.5 Menores y vinculación

| Método | Ruta | Descripción | Política | RF |
|---|---|---|---|---|
| `GET` | `/family-groups/{familyGroupId}/children` | Menores con estado | `GuardianOfFamily` | RF-043 |
| `POST` | `/family-groups/{familyGroupId}/children` | Crea un menor | `GuardianOfFamily` | RF-014 |
| `GET` | `/children/{childId}` | Detalle, estado del dispositivo y sesión actual | `GuardianOfFamily` | RF-043 |
| `PATCH` | `/children/{childId}` | Actualiza perfil | `GuardianOfFamily` | RF-014 |
| `DELETE` | `/children/{childId}` | Elimina menor y datos | `FamilyOwner` | RF-063 |
| `POST` | `/children/{childId}/pairing-codes` | Genera código de vinculación (texto + contenido del QR) | `GuardianOfFamily` | RF-015 |
| `DELETE` | `/children/{childId}/device` | Desvincula | `GuardianOfFamily` | RF-019 |

Contratos implementados (v0.10):

- `POST /children/{id}/pairing-codes` (cualquier tutor del grupo) responde `201` con `pairingCode` (6 dígitos), `expiresAt` (15 min), `qrContent` (`saferoute://pair?code=<código>`, configurable con `saferoute.pairing.qr-content-base`) y `qrImage` (PNG como data URI, generado con ZXing), con `Cache-Control: no-store`. Emitir un código invalida el anterior del menor. La base guarda solo el hash.
- `DELETE /children/{id}/device` (cualquier tutor del grupo) responde `204`: el dispositivo activo queda con `unpaired_at` y sus tokens de refresco revocados. Sin dispositivo activo también responde `204`.

Contratos implementados (v0.9):

- Perfil del menor: `childId`, `familyGroupId`, `displayName`, `birthYear` y `photoUrl`, los dos últimos opcionales. El estado del dispositivo y la sesión actual (RF-043) se agregan con la vinculación.
- `POST /family-groups/{id}/children` con `{ "displayName", "birthYear"? }` responde `201` con `Location: /api/v1/children/{id}`. Exige correo verificado (`403`, `AUT-002`) y el consentimiento `child_location` de la versión vigente del aviso (`403`, `PRV-001`). Cualquier tutor activo del grupo puede dar de alta.
- `PATCH /children/{id}` es una edición parcial: un campo ausente o nulo conserva su valor y el año se borra con `"clearBirthYear": true`, que no se combina con `birthYear`. La foto no se edita aquí.
- `DELETE /children/{id}` (solo el principal; un secundario recibe `403` con `FAM-003`) responde `204`. En la misma transacción el menor queda con `is_active = false` y deja de encontrarse (`404`, `CHD-001`), su dispositivo se desvincula, se revocan los tokens de refresco del dispositivo y se programa `data-erasure` con la instancia `child:{childId}`. El cliente de db-scheduler del API escribe con un `DataSource` que participa de la transacción, así que una baja revertida no deja tarea programada.

### 7.6 Destinos y búsqueda de direcciones

| Método | Ruta | Descripción | RF |
|---|---|---|---|
| `GET` | `/family-groups/{familyGroupId}/destinations` | Lista con estado de sincronización | RF-027 |
| `POST` | `/family-groups/{familyGroupId}/destinations` | Crea destino con horarios y menores | RF-020 – RF-024, RF-026 |
| `GET` | `/destinations/{destinationId}` | Detalle | |
| `PUT` | `/destinations/{destinationId}` | Reemplaza destino y horarios | RF-025 |
| `PATCH` | `/destinations/{destinationId}/status` | Pausa o reanuda | RF-025 |
| `DELETE` | `/destinations/{destinationId}` | Elimina (borrado lógico) | RF-025 |
| `GET` | `/geocoding/search?q=&lat=&lon=` | Autocompletado de direcciones (proxy a Photon, sesgado por cercanía) | RF-020 |
| `GET` | `/geocoding/reverse?lat=&lon=` | Dirección de un punto del mapa | RF-020 |

**Ejemplo — crear destino**

```http
POST /api/v1/family-groups/0192b6b0-.../destinations
Content-Type: application/json
Idempotency-Key: 0192b6c4-7d1e-7a8b-9c2d-1e3f4a5b6c7d
```

```json
{
  "name": "Escuela",
  "icon": "school",
  "address": "Av. Insurgentes Sur 1234, Ciudad de México",
  "latitude": 19.371234,
  "longitude": -99.178456,
  "radiusMeters": 150,
  "timeZoneId": "America/Mexico_City",
  "childIds": ["0192b6b2-..."],
  "schedules": [
    {
      "recurrenceType": "weekly",
      "daysOfWeek": ["MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY"],
      "windowStartTime": "07:00",
      "windowEndTime": "14:00",
      "expectedArrivalTime": "07:30",
      "toleranceMinutes": 15
    }
  ]
}
```

Respuesta `201 Created` con el destino, `configVersion` y `syncStatus` por menor (`pending` hasta que el dispositivo confirme).

Contratos implementados (v0.11):

- Cualquier tutor activo del grupo administra los destinos (`GuardianOfFamily`, `FAM-004`).
- Validación: nombre de 1 a 50 caracteres; icono `school`, `home`, `sports`, `music`, `family` u `other`; radio de 100 a 1 000 m (150 por defecto, RF-021); zona horaria IANA de la base del JDK, sin desfases fijos como `-06:00` (RF-028); al menos un menor activo del mismo grupo (RF-022) y un horario. Horario `once` con `specificDate` y sin días; `weekly` con al menos un día y sin fecha (RF-024); ventana HH:mm con fin posterior al inicio; hora esperada dentro de la ventana (`422 DST-003`, RF-023); tolerancia de 5 a 60 min (15 por defecto). Cualquier otra falla responde `400 VAL-001` con `errors[]`.
- Límite (RF-026): cuentan los destinos no eliminados y no pausados de cada menor. El undécimo, un `PUT` que agrega un menor que ya está en el límite, o reanudar un destino pausado con un menor en el límite, responden `422 DST-002`.
- La respuesta agrega por horario `scheduleId` y la próxima ventana en UTC (`nextWindowStartsAt`, `nextWindowEndsAt`), calculada con la zona del destino en los próximos 8 días; es nula si el destino está pausado. Ejemplo: 07:00–14:00 en `America/Mexico_City` abre a las 13:00 UTC.
- `PUT` reemplaza datos, menores y horarios; los horarios anteriores quedan inactivos y los menores quitados con su fila inactiva. `PATCH …/status` con `{"status": "active" | "paused"}` es idempotente. `DELETE` responde `204` y es lógico; después el destino responde `404 DST-001`.
- Sincronización (RF-027): cada cambio sube `child.geofence_config_version` de cada menor afectado, incluidos los que el destino pierde, y guarda en `destination_child.config_version` la versión del menor en la que entró en vigor. `syncStatus` de un menor es `synced` cuando su dispositivo activo confirmó esa versión o una posterior; sin dispositivo, `pending`.
- Sesiones (v0.12): crear o reanudar un destino materializa sus sesiones en línea; pausar o eliminar cancela las abiertas y borra las que nunca se abrieron; editar conserva la sesión en curso y rehace las programadas con los horarios nuevos (QA-CYC-05). Pendiente: el aviso `CONFIG_CHANGED` por FCM al dispositivo tampoco existe aún: mientras tanto el dispositivo descarga al arrancar, cada 6 horas y cuando el latido le devuelve una versión mayor. La cabecera `Idempotency-Key` no está implementada.

### 7.7 Historial y ubicación

| Método | Ruta | Descripción | RF |
|---|---|---|---|
| `GET` | `/family-groups/{familyGroupId}/events` | Historial del grupo; filtros `childId`, `destinationId`, `type` (repetible), `from`, `to` (fin exclusivo); `sort=desc\|asc`; `limit` (1 a 100, 50 por defecto) y `cursor`. Incluye las consultas de ubicación con el tutor que las hizo (`actorGuardianId`) | RF-052, RF-051 |
| `GET` | `/children/{childId}/events` | Historial de un menor; mismos filtros salvo `childId` | RF-052 |
| `GET` | `/family-groups/{familyGroupId}/dashboard?timeZone=` | Panel de la pantalla Inicio: tarjeta por menor con estado y dispositivo, y conteos de hoy en la zona IANA del tutor (UTC por defecto) | RF-043, RF-055 |
| `GET` | `/family-groups/{familyGroupId}/statistics?period=&timeZone=&childId=&destinationId=` | Conteos por día (por defecto), semana ISO o mes de los últimos 30 días, sin huecos | RF-055 |
| `GET` | `/children/{childId}/watch-sessions?date=` | Sesiones del día | |
| `POST` | `/children/{childId}/location-requests` | Solicita ubicación; `202` con `locationRequestId`. Programa `verification-timeout` a 30 s, que marca la solicitud `timed_out` si no hay respuesta | RF-050, RF-051 |
| `GET` | `/location-requests/{locationRequestId}` | Estado y resultado; con WebSocket conectado llega como `location:ping`, sin consultar | RF-050 |
| `GET` | `/locations/history/{childId}` | Ubicaciones puntuales de eventos y consultas de los últimos 30 días; nunca lecturas de verificación ni trayectos | RF-046 |

```json
{
  "locationRequestId": "0192b6d0-...",
  "status": "fulfilled",
  "location": {
    "latitude": 19.371190,
    "longitude": -99.178501,
    "accuracyMeters": 12.0,
    "capturedAt": "2026-10-21T13:42:07Z",
    "isFresh": true
  }
}
```

Con `status: timed_out`, `location` es la última conocida con `isFresh: false`.

**Historial (v0.14).** `HistoryService` valida la pertenencia al grupo (`FAM-001`, `FAM-004`; un menor ajeno responde `CHD-001`) y los parámetros (`VAL-001`). Un `from` anterior a la retención se recorta a `ahora − 30 días` y la respuesta lo indica con `isRangeTruncated`; sin `to` el rango llega a `ahora + 1 día`, para incluir eventos registrados en el mismo instante. La paginación es por llave (keyset) sobre `(occurred_at, safety_event_id)`: el cursor opaco es `occurredAt|safetyEventId` en Base64 URL y la consulta pide `limit + 1` filas para saber si hay otra página. Usa `ix_safety_event_child_id_occurred_at`. La respuesta no lleva nombres ni coordenadas: la app resuelve los nombres con su caché y los puntos con `/locations/history` (RF-046).

```json
{
  "items": [
    {
      "safetyEventId": "0192b6d0-...",
      "type": "ARRIVAL",
      "childId": "0192b6c1-...",
      "destinationId": "0192b6c4-...",
      "occurredAt": "2026-11-09T13:42:07Z",
      "detectedBy": "geofence",
      "isLocationUnverified": false,
      "hasLocation": true,
      "actorGuardianId": null
    }
  ],
  "nextCursor": "MjAyNi0xMS0wOVQxMzo0MjowN1p8MDE5MmI2ZDAtLi4u",
  "availableFrom": "2026-10-10T18:00:00Z",
  "isRangeTruncated": false
}
```

**Panel y estadísticas (v0.14).** `DashboardService` arma una tarjeta por menor activo. El estado sigue esta prioridad: `offline` (dispositivo sin conexión durante una ventana abierta) > `overdue` (pasó el plazo de llegada) > `away` (salió durante la ventana) > `on_the_way` > `at_destination`; sin ventana abierta es `no_window`. La tarjeta incluye la próxima ventana programada y el estado del dispositivo (RF-043). Los conteos de hoy usan el día de la zona del tutor. Las estadísticas agrupan con `date_trunc` en esa zona, solo desde `ahora − 30 días`: día = los últimos 30 días, semana = las semanas ISO de ese lapso y mes = el mes actual más la parte del anterior dentro de la retención. Todos los periodos aparecen aunque no tengan eventos, y `availableFrom` indica desde cuándo hay datos. `safety_event_daily_stat` no sirve para periodos más largos: es anónimo (sin menor ni grupo) por diseño. `EventCounts` agrupa los tipos: `arrivals` incluye `LATE_ARRIVAL` (también contado aparte), `reEntries` = `RETURN` y `deviceAlerts` = permiso revocado, sin conexión y batería baja.

### 7.8 Endpoints del dispositivo del menor

Política `ChildDevice`, salvo `pair`.

Contrato implementado de `POST /device/pair` (v0.10): ruta pública; el cuerpo es el de la ETS §3.2.3. Responde `200` con `deviceId`, `child { childId, displayName }`, `tokens { tokenType, accessToken, accessTokenExpiresAt, refreshToken }` y `geofenceConfigVersion` (0 mientras no haya destinos), con `Cache-Control: no-store`. El token de acceso lleva `sub` = `deviceId` y `scope` = `device`; el menor se resuelve por consulta, no por claim. El token de refresco del dispositivo no vence (`expires_at` nulo). El código se busca entre los canjeables con `SELECT … FOR UPDATE`, así que dos canjes simultáneos del mismo código no pueden tener éxito ambos. Si el menor ya tenía un dispositivo activo, en la misma transacción queda con `unpaired_at` y sus tokens de refresco revocados antes de dar de alta el nuevo (RF-016). Errores: `400 DEV-001` (código mal formado, desconocido, usado o vencido; cuenta para el límite), `422 DEV-004` (sin Google Play Services; no consume el código), `429 DEV-003` (límite de intentos) y `400 VAL-001` (datos del dispositivo).

| Método | Ruta | Descripción | RF |
|---|---|---|---|
| `POST` | `/device/pair` | Canjea el código; devuelve tokens de dispositivo | RF-015, RF-016 |
| `GET` | `/device/geofences` | Geocercas y ventanas vigentes con `configVersion` (v0.11: destinos vigilables asignados al menor con sus horarios y la versión del menor; `401 DEV-002` si el dispositivo está desvinculado) | RF-027 |
| `POST` | `/device/events` | Lote de eventos (máx. 100). v0.12: responde `202` con `accepted`, `duplicates` y `rejected`; aplica `GEOFENCE_DWELL` y `GEOFENCE_EXIT` (§8.6); los demás tipos quedan `pending` hasta que exista su procesador | RF-030, RF-032, RF-036, RF-040, RF-042 |
| `POST` | `/device/token/refresh` | v0.16: ruta pública; rota el token de refresco del dispositivo en su familia y devuelve un par nuevo con `no-store`; la reutilización revoca la familia (`401 AUT-003`) | RF-015 |
| `POST` | `/device/locations` | Ubicación en respuesta a una solicitud (v0.16: `202`; cuerpo `locationRequestId` opcional, `latitude`, `longitude`, `accuracyMeters`, `capturedAt`, `isMock`; `400 VAL-001` si la coordenada es inválida) | RF-044, RF-050 |
| `POST` | `/device/heartbeat` | Batería, permisos y versión de configuración (v0.11: cuerpo `locationPermission`, `isPreciseLocation`, `isBatteryOptimizationExempt`, `batteryLevel` y `appliedConfigVersion`; responde la `configVersion` vigente para que el dispositivo descargue si quedó atrás) | RF-041, RF-043 |
| `PUT` | `/device/push-token/{token}` | Registra o renueva el token FCM del dispositivo (v0.16: `204`; `422 NTF-001` si es inválido) | RF-044 |

**Ejemplo — lote de eventos**

```json
{
  "events": [
    {
      "eventId": "0192b6c8-1a2b-7c3d-8e4f-5a6b7c8d9e0f",
      "type": "GEOFENCE_DWELL",
      "destinationId": "0192b6b5-...",
      "occurredAt": "2026-10-21T13:21:44Z",
      "location": {
        "latitude": 19.371301,
        "longitude": -99.178390,
        "accuracyMeters": 18.5,
        "isMock": false
      },
      "batteryLevel": 64
    }
  ]
}
```

Respuesta `202 Accepted`:

```json
{ "accepted": ["0192b6c8-..."], "duplicates": [], "rejected": [] }
```

Los duplicados se devuelven en `duplicates` para que el dispositivo los retire de su cola. `rejected` trae los eventos inválidos con su `code`; el dispositivo los descarta sin reintentar.

### 7.9 Privacidad

| Método | Ruta | Descripción | RF |
|---|---|---|---|
| `GET` | `/privacy/notice` | Aviso vigente | RF-060 |
| `POST` | `/me/consents` | Registra consentimiento | RF-060, RF-061 |
| `POST` | `/family-groups/{familyGroupId}/exports` | Solicita exportación JSON | RF-062 |
| `GET` | `/exports/{dataExportId}` | Estado y descarga temporal | RF-062 |

### 7.10 Canal WebSocket

| Ruta | Descripción | RF |
|---|---|---|
| `GET /ws/v1` (upgrade) | Canal en tiempo real del tutor: `geofence:status`, `location:ping`, `alert:*`, `sync:events` | RF-045 |

Especificación completa en la [ETS §3.5](ETS-SafeRoute.md#35-protocolo-websocket).

### 7.11 Operación

| Método | Ruta | Descripción |
|---|---|---|
| `GET` | `/actuator/health/liveness` | Proceso vivo (red interna) |
| `GET` | `/actuator/health/readiness` | Dependencias disponibles (red interna) |
| `GET` | `/actuator/info` | Versión y fecha de build (red interna) |
| `GET` | `/actuator/prometheus` | Métricas (red interna) |
| `GET` | `/api/v1/version` | Versión, commit y ambiente |
| `POST` | `/api/v1/crash-reports` | Reportes de fallos de ACRA, sin datos personales; autenticación opcional, límite de 10 por dispositivo e IP por hora ([ETS §3.6](ETS-SafeRoute.md#36-post-apiv1crash-reports--reportes-de-fallos)) |

---

## 8. Flujo de validación de llegada

### 8.1 Visión general

La llegada se detecta en el dispositivo y se **valida** en el backend.

```mermaid
sequenceDiagram
    autonumber
    participant GMS as Google Play Services<br/>(GeofencingClient)
    participant R as GeofenceBroadcastReceiver
    participant Q as Cola Room
    participant UW as EventUploadWorker
    participant API as saferoute-api
    participant DB as PostgreSQL
    participant W as saferoute-worker
    participant FCM as FCM
    participant T as Apps de tutores

    GMS->>R: DWELL en dst:{id}:in (60 s dentro)
    R->>Q: Guarda GEOFENCE_DWELL con eventId y ubicación del disparo
    R->>UW: Encola trabajo expedited
    UW->>API: POST /device/events
    API->>API: JWT de dispositivo + validación de esquema
    API->>DB: INSERT device_event + tarea process-device-event (una transacción)
    Note over API,DB: eventId existente → duplicado, sin efecto
    API-->>UW: 202 accepted
    UW->>Q: Retira el evento
    W->>DB: Recoge la tarea (SKIP LOCKED)
    W->>DB: pg_advisory_xact_lock(child) y carga la sesión activa
    W->>W: Reglas de validación (§8.2)
    alt Llegada válida
        W->>DB: watch_session → present, safety_event ARRIVAL,<br/>notification por tutor, tareas dispatch-notification
        W->>FCM: (tarea dispatch-notification) mensaje de datos por tutor
        FCM->>T: Datos {type: ARRIVAL, safetyEventId, ...}
        T->>T: Construye "Sofía llegó a Escuela · 07:21"
    else Fuera de ventana o duplicada
        W->>DB: device_event → ignored (solo historial)
    else Precisión insuficiente o punto fuera
        W->>DB: location_request (arrival_confirmation) + tarea verification-timeout
        W->>FCM: LOCATION_REQUEST al dispositivo
    end
```

### 8.2 Reglas de validación

`WatchSessionService.handleGeofenceDwell` aplica las reglas en orden y se detiene en la primera que no se cumple:

| # | Regla | Si no se cumple |
|---|---|---|
| 1 | El dispositivo está vinculado y activo, y el destino está asignado al menor. | `ignored` (log `WARN` con `DEV-002` o `DST-001`). |
| 2 | Corrección de reloj: si `occurredAt` > `receivedAt` + 2 min, se usa `receivedAt`. El valor corregido se guarda en `effective_occurred_at`; `occurred_at` conserva lo que reportó el dispositivo para que los reintentos se dedupliquen. | Se corrige y continúa. |
| 3 | Hay una sesión del menor para ese destino cuya ventana contiene `occurredAt`, en `awaiting` u `overdue`. | `present`: sin efecto. `away`: reingreso (§8.4). Sin sesión: solo historial. |
| 4 | La ubicación no es simulada (`isMock = false`). | Se registra con `is_location_unverified` y la notificación lo indica. |
| 5 | Precisión suficiente: `accuracyMeters` ≤ 150 m. | Confirmación con ubicación fresca (§8.3). |
| 6 | El punto está dentro: `distancia(centro, punto) ≤ radio + min(precisión, 50 m)`. | Confirmación con ubicación fresca (§8.3). |
| 7 | No existe ya un `ARRIVAL` para la sesión (`dedup_key = ARRIVAL:{watchSessionId}`). | Sin efecto (RF-031). |

La distancia se calcula con Haversine en `GeofenceEvaluator`, función pura con pruebas unitarias.

Si todas se cumplen, en una sola transacción:

1. `watch_session.status = present`, `arrived_at = occurredAt`.
2. `safety_event` `ARRIVAL`, o `LATE_ARRIVAL` si la sesión estaba en `overdue`.
3. Una fila de `notification` por tutor según sus preferencias.
4. Una tarea `dispatch-notification` por notificación.

### 8.3 Confirmación con ubicación fresca

Cuando la señal es dudosa (reglas 5 y 6):

1. Se crea una `location_request` con `reason = arrival_confirmation`.
2. Se envía `LOCATION_REQUEST` al dispositivo.
3. Se programa `verification-timeout` a 2 minutos.
4. Al llegar la ubicación (`POST /device/locations`) se reevalúan las reglas 5 y 6; si se cumplen, se registra la llegada con el `occurredAt` del evento original.
5. Si vence el plazo sin una lectura válida, el evento queda `ignored` y el siguiente ciclo de verificación volverá a comprobar (§9).

### 8.4 Llegadas por vías alternas

| Vía | Cuándo | Tratamiento |
|---|---|---|
| Disparo inicial | El menor ya está dentro al registrar la geocerca. | `INITIAL_TRIGGER_DWELL` produce un `DWELL`; mismo flujo. |
| Ciclo de verificación | La geocerca no se disparó. | La verificación detecta al menor dentro y registra la llegada (§9.3). |
| Plazo de llegada | En `arrival-deadline`, antes de alertar. | Ubicación fresca; si está dentro, se registra la llegada en lugar de la alerta (RF-035). |
| Evento diferido | El dispositivo estuvo sin conexión. | Se procesa con el `occurredAt` original. Ventana cerrada: solo historial. Tras una alerta de no llegada: `LATE_ARRIVAL` con la hora real. |
| Reingreso | `DWELL` con la sesión en `away`. | `away → present`, `RETURN` (RF-033). |

### 8.5 Plazo de llegada (no llegada)

```mermaid
sequenceDiagram
    autonumber
    participant W as saferoute-worker
    participant DB as PostgreSQL
    participant FCM as FCM
    participant M as App modo Menor
    participant T as Apps de tutores

    W->>DB: Tarea arrival-deadline vence (hora esperada + tolerancia)
    W->>DB: Bloqueo por menor, carga watch_session
    alt Estado distinto de awaiting
        W->>W: Tarea obsoleta → descartar
    else awaiting
        W->>DB: location_request (arrival_deadline) + verification-timeout (+2 min)
        W->>FCM: LOCATION_REQUEST
        FCM->>M: LOCATION_REQUEST
        alt Ubicación dentro del destino antes de 2 min
            M->>W: (vía API) ubicación
            W->>DB: present + ARRIVAL
            W->>FCM: Aviso de llegada a tutores
        else Fuera o sin respuesta
            W->>DB: verification-timeout → overdue + NO_ARRIVAL con última ubicación
            W->>FCM: Alerta prioritaria
            FCM->>T: Datos {type: NO_ARRIVAL, ...}
        end
    end
```

La alerta de no llegada se emite como máximo a hora esperada + tolerancia + 2 minutos (CA-05).

### 8.6 Implementación (v0.12)

- `SafetyEventService.registerDeviceEvents` atiende `POST /device/events` (§7.8). Cada evento se guarda en `device_event` y se aplica en su propia transacción en la misma petición, con las reglas de §8.2; no se usa la tarea `process-device-event`. Un error vuelve al dispositivo, que reintenta, y el reintento se reconoce por su `eventId` en cualquier partición (RF-037), aunque llegue con otra hora. Los eventos con más de 7 días se rechazan (`VAL-001`): ya no pueden afectar una sesión y su partición mensual podría no existir.
- `GEOFENCE_DWELL` decide con `SessionPositionEvaluator`: llegada desde `awaiting` (`ARRIVAL`) u `overdue` (`LATE_ARRIVAL`), reingreso desde `away` (`RETURN`), y con el menor ya presente, sin efecto (RF-031). `GEOFENCE_EXIT` llega ya confirmado por el dispositivo tras 3 minutos (§5.5): el servidor registra `DEPARTURE` si la sesión está en `present` y la lectura está fuera del radio más 50 m. Una transición que `WatchSessionStateMachine` no permite deja el evento `ignored`.
- Deduplicación: la llegada (incluida la tardía) y la no llegada usan `{tipo}:{watchSessionId}`; la salida y el reingreso, que pueden repetirse, usan el `eventId` de origen. La inserción usa `ON CONFLICT (dedup_key) DO NOTHING`.
- `SafetyEventService.handleArrivalDeadline` (tarea `arrival-deadline`) actúa solo con la sesión en `awaiting`. Antes de alertar comprueba la última lectura del menor: si tiene 5 minutos o menos, precisión ≤ 150 m y está dentro, registra la llegada (RF-035). Si no, la sesión pasa a `overdue` con `NO_ARRIVAL` y la última ubicación conocida.
- Pendiente: la confirmación con ubicación fresca de §8.3 y la de §8.5 (`LOCATION_REQUEST` por FCM y `verification-timeout`). Hoy una lectura dudosa queda `ignored` y la no llegada usa solo la última lectura disponible. También están pendientes las notificaciones de §10 (el evento `SafetyEventRecorded` se publica sin consumidor) y el ciclo de verificación de §9.

---

## 9. Flujo de verificación cada 20 minutos

### 9.1 Propósito

Las geocercas no son infalibles: Android puede retrasar o perder transiciones (ahorro de energía de fabricantes, geocercas eliminadas, GPS degradado en interiores). La verificación cada 20 minutos es una **red de seguridad del lado del servidor** (RF-044) que, mientras una sesión está abierta:

1. Confirma que el menor sigue en el destino y detecta salidas no reportadas (`present`).
2. Detecta llegadas no reportadas (`awaiting`, `overdue`).
3. Confirma el regreso (`away`).
4. Detecta dispositivos silenciosos y alimenta la alerta de sin conexión (RF-041).

Son como máximo 3 lecturas GPS por hora y solo durante ventanas de vigilancia.

### 9.2 Programación

- `window-opened` programa `verification-due` con instancia `{watchSessionId}:1` a `window_starts_at + 20 min`.
- Cada ciclo programa el siguiente a +20 min de la **hora planificada** del anterior, para no acumular retrasos.
- No se programa un ciclo posterior a `window_ends_at`.
- Una tarea cuyo ciclo no coincide con `watch_session.verification_cycle` se descarta.

### 9.3 Algoritmo del ciclo

```mermaid
flowchart TD
    A["verification-due<br/>(sesión, ciclo n)"] --> B{"¿Sesión en awaiting, overdue,<br/>present o away<br/>y ciclo vigente?"}
    B -- "No" --> Z["Descartar (obsoleta)"]
    B -- "Sí" --> C{"¿Ubicación con precisión ≤ 150 m<br/>de menos de 5 min?"}
    C -- "Sí" --> E["Evaluar posición"]
    C -- "No" --> D["location_request (verification)<br/>LOCATION_REQUEST por FCM<br/>verification-timeout +5 min"]
    D --> D1{"¿Respuesta antes de 5 min?"}
    D1 -- "Sí" --> E
    D1 -- "No" --> F["Sin respuesta<br/>consecutive_failed_checks + 1"]

    E --> G{"Estado de la sesión"}
    G -- "awaiting / overdue" --> H{"¿Dentro?"}
    H -- "Sí" --> H1["Registrar llegada<br/>(ARRIVAL o LATE_ARRIVAL)"]
    H -- "No" --> N["Sin cambio"]
    G -- "present" --> I{"¿Fuera del radio<br/>+ 50 m de histéresis?"}
    I -- "No" --> I0["Confirmado en destino<br/>limpiar pending_departure_since"]
    I -- "Sí" --> I2["Fijar pending_departure_since<br/>programar departure-confirmation +3 min"]
    I2 --> I3{"¿Sigue fuera a los 3 min?"}
    I3 -- "Sí" --> I4["Registrar salida (DEPARTURE)<br/>alerta prioritaria"]
    I3 -- "No" --> I0
    G -- "away" --> J{"¿Dentro?"}
    J -- "Sí" --> J1["Registrar reingreso (RETURN)"]
    J -- "No" --> N

    F --> K{"¿last_seen_at hace más de 30 min?"}
    K -- "Sí" --> K1["DEVICE_OFFLINE<br/>(una vez por sesión)"]
    K -- "No" --> K2["Reintento a +10 min"]

    H1 --> R["consecutive_failed_checks = 0<br/>last_verified_at = ahora"]
    N --> R
    I0 --> R
    I4 --> R
    J1 --> R
    R --> S["Programar ciclo n+1<br/>(si cae dentro de la ventana)"]
    K1 --> S
    K2 --> S
```

Reglas del algoritmo:

- **Reutilización de lecturas.** Una ubicación de calidad recibida en los últimos 5 minutos (evento, consulta del tutor, confirmación) se usa sin despertar al dispositivo.
- **Criterio "dentro".** El de la validación de llegada: `distancia ≤ radio + min(precisión, 50 m)`.
- **Criterio "fuera" para salida.** Más estricto: `distancia − precisión > radio + 50 m`, es decir, fuera aun en el caso más favorable de error del GPS. Una lectura ambigua no cuenta como salida.
- **Confirmación de salida.** `departure-confirmation` solicita una nueva lectura a los 3 minutos (coherente con RF-032). Si entretanto llega un `GEOFENCE_EXIT` confirmado por el dispositivo, la salida se registra por esa vía y la confirmación queda obsoleta.
- **Reintento por falta de respuesta.** Un ciclo sin respuesta programa un reintento a +10 min, de modo que la alerta de sin conexión se evalúa a los 30 minutos del último contacto y no a los 40 (RF-041). `DEVICE_OFFLINE` se emite una vez por sesión (`is_offline_alerted`); si el dispositivo vuelve a reportar, se emite `DEVICE_RECONNECTED`.
- **Tiempo máximo de detección de una salida no reportada:** 23 minutos (un ciclo de 20 + confirmación de 3), según CA-11.

### 9.4 Comportamiento en el dispositivo

Al recibir `LOCATION_REQUEST`:

1. `SafeRouteMessagingService.onMessageReceived` encola `LocationRequestWorker` *expedited* con el `locationRequestId`.
2. El worker solicita `getCurrentLocation(PRIORITY_HIGH_ACCURACY)` con 25 s de tiempo máximo y acepta una lectura en caché de hasta 60 s.
3. Envía `POST /device/locations` con posición, precisión, `isMock`, batería y permisos.
4. Sin red, encola la respuesta; si llega tarde, se usa para el historial y el ciclo siguiente, no para el ciclo vencido.

Los mensajes FCM de prioridad alta se entregan de inmediato incluso en Doze y permiten trabajo *expedited*. Android puede rebajar la prioridad de los mensajes de una app que no muestra notificaciones con ellos; las solicitudes de ubicación al menor se consideran legítimas por ser datos que disparan trabajo inmediato, y se monitorean con `saferoute.verification.outcome` por fabricante y modelo.

### 9.6 Estado de implementación (v0.16)

| Elemento | Implementación |
|---|---|
| Programación | `window-opened` llama a `VerificationService.scheduleFirstCycle`; tareas `verification-due`, `verification-timeout` y `departure-confirmation` en `VigilanceTasks`, con instancias `sesión:ciclo[:solicitud]` (`VerificationTaskIds`). |
| Ciclo | `handleVerificationDue` reutiliza una lectura de menos de 5 min con precisión ≤ 150 m o crea un `location_request` y envía `LOCATION_REQUEST` después del commit; plazo de 5 min. |
| Plazo vencido | `handleVerificationTimeout` marca `timed_out` con un `UPDATE` condicional; primer vencimiento reintenta a +10 min, el segundo alerta sin conexión (RF-041). |
| Respuesta | `recordDeviceLocation` guarda `location_sample` y evalúa todas las sesiones abiertas del menor con `SessionPositionEvaluator` bajo el candado por menor; la salida sospechosa se confirma a los 3 min. |
| Dispositivo | `LocationRequestWorker` (*expedited*, `ForegroundInfo` de tipo `location`, hasta 3 intentos de WorkManager) y `FusedLocationSource` (alta precisión, antigüedad ≤ 60 s, espera ≤ 25 s). El token FCM se registra con `DevicePushTokenWorker`. |
| Pruebas | `VerificationServiceTest` (13), `VigilanceTasksTest`, E2E-VER-01, `ChildModeAndroidTest`, `ChildModeHttpTest`. |

### 9.5 Costo estimado

| Concepto | Valor |
|---|---|
| Lecturas por sesión de 7 h | ≤ 21 (menos si hay lecturas reutilizables) |
| Tareas por sesión de 7 h | ~25 |
| Mensajes FCM al menor por día (2 sesiones) | ≤ 35 |
| Batería por lectura de alta precisión | 0,02–0,05 % |
| Batería de la verificación en un día escolar | 0,4–1,0 % (dentro de RNF-PER-03) |

Los valores de batería se validan en la prueba de campo.

---

## 10. Manejo de notificaciones

### 10.1 Principio: datos por FCM, texto en el dispositivo

FCM es gratuito y no tiene límite de mensajes, pero es un servicio de Google. Para cumplir RNF-PRI-07, el backend envía **solo mensajes de datos** sin nombres, direcciones ni coordenadas. La app construye la notificación visible con los datos de su caché local (nombres de menores y destinos sincronizados) y, si no los tiene, muestra un texto genérico y consulta el detalle al API.

```json
{
  "message": {
    "token": "<fcm-token>",
    "android": { "priority": "HIGH", "ttl": "3600s", "collapse_key": "0192b6b2:ARRIVAL" },
    "data": {
      "kind": "SAFETY_EVENT",
      "type": "ARRIVAL",
      "safetyEventId": "0192b6e1-...",
      "childId": "0192b6b2-...",
      "destinationId": "0192b6b5-...",
      "occurredAt": "2026-10-21T13:21:44Z"
    }
  }
}
```

### 10.2 Tipos de notificación

| Tipo | Destinatario | Canal Android | Prioridad FCM | Texto construido en la app |
|---|---|---|---|---|
| `ARRIVAL` | Tutores | `INFO` | Alta | **Sofía llegó a Escuela** · 07:21 |
| `LATE_ARRIVAL` | Tutores | `WARNING` | Alta | **Sofía llegó a Escuela** con retraso · 07:52 |
| `DEPARTURE` | Tutores | `CRITICAL` | Alta | **Sofía salió de Escuela** · 11:04. Toca para ver su ubicación. |
| `RETURN` | Tutores | `INFO` | Alta | **Sofía regresó a Escuela** · 11:20 |
| `NO_ARRIVAL` | Tutores | `CRITICAL` | Alta | **Sofía no ha llegado a Escuela** (esperada 07:30). |
| `PERMISSION_REVOKED` | Tutores | `CRITICAL` | Alta | **SafeRoute no puede ver la ubicación de Sofía.** |
| `DEVICE_OFFLINE` | Tutores | `WARNING` | Alta | **El teléfono de Sofía no responde** desde las 10:15. |
| `DEVICE_RECONNECTED` | Tutores | `INFO` | Normal | El teléfono de Sofía volvió a conectarse. |
| `BATTERY_LOW` | Tutores | `INFO` | Normal | **Batería baja en el teléfono de Sofía** (el porcentaje se ve en el detalle). |
| `LOCATION_QUERY` | Otros tutores | Solo bandeja | — | Jorge consultó la ubicación de Sofía · 13:42 |
| `LOCATION_REQUEST` | Dispositivo del menor | Sin notificación visible | Alta | — |
| `CONFIG_CHANGED` | Dispositivo del menor | Sin notificación visible | Normal | — |

**Canales:**

| Canal | Importancia | Comportamiento |
|---|---|---|
| `CRITICAL` (`critical`) | Alta | Categoría alarma; `setBypassDnd(true)`, efectivo si el tutor concede acceso a "No molestar" (RF-054) |
| `WARNING` (`warning`) | Alta | Aviso emergente |
| `INFO` (`info`) | Por defecto | Sonido estándar |

v0.13: los cuatro canales anteriores (`arrivals`, `alerts`, `priority_alerts`, `device_status`) se reemplazan por tres. El canal sale del tipo y de la prioridad que el servidor resolvió con las preferencias del tutor: un aviso marcado como prioritario va a `CRITICAL`; uno crítico al que el tutor quitó la prioridad baja a `WARNING` (QA-NTF-07). Sin nombres en la caché, la app muestra un título genérico por tipo y la hora (QA-NTF-02).

La hora se formatea en la zona horaria del destino. La notificación lleva un `PendingIntent` al detalle del evento (`saferoute://events/{safetyEventId}`).

### 10.3 Flujo de despacho

```mermaid
sequenceDiagram
    autonumber
    participant SVC as Servicio de dominio
    participant DB as PostgreSQL
    participant ND as Tarea dispatch-notification
    participant FCM as FCM HTTP v1
    participant T as App del tutor

    SVC->>DB: safety_event + notification (pending) por tutor + tarea (una transacción)
    ND->>DB: Recoge la tarea; si notification ya no está pending → descartar
    ND->>DB: Tokens activos del tutor
    loop Por cada token
        ND->>FCM: messages:send (Firebase Admin SDK)
        alt Éxito
            FCM-->>ND: messageId
        else UNREGISTERED / INVALID_ARGUMENT
            ND->>DB: guardian_push_token.invalidated_at = ahora
        else QUOTA_EXCEEDED / UNAVAILABLE / INTERNAL
            ND->>ND: Error transitorio → reintento de la tarea con espera exponencial
        end
    end
    ND->>DB: notification → sent (o failed tras agotar reintentos)
    FCM->>T: Mensaje de datos
    T->>T: NotificationRenderer construye y muestra la notificación
    T->>T: Toque → detalle del evento
```

### 10.4 Reglas de entrega

- **Una notificación por evento y tutor:** restricción única `(safety_event_id, guardian_id)` e instancia de tarea `{notificationId}`.
- **Preferencias:** por destino, si no global, si no el valor por defecto del catálogo. Si el tipo está desactivado, `status = skipped` y queda en la bandeja.
- **Reintentos:** errores transitorios de FCM con espera exponencial y circuit breaker de Resilience4j (apertura con 50 % de errores en 30 s).
- **Errores permanentes:** `UNREGISTERED` invalida el token; `INVALID_ARGUMENT` se registra como `ERROR` sin reintento.
- **Varios dispositivos por tutor:** se envía a todos los tokens activos.
- **Bandeja:** `GET /me/notifications` es la fuente de verdad; un push perdido sigue visible al abrir la app.
- **Tiempo real:** si el tutor tiene la app abierta, el evento llega además por WebSocket (`alert:*`); la app descarta el duplicado por `safetyEventId` y no muestra dos veces el mismo aviso.
- **Latencia:** desde `occurredAt` (o `receivedAt` si fue diferido) hasta la aceptación de FCM, contra RNF-PER-01.

### 10.5 Gestión de tokens

- La app registra el token al iniciar sesión, al arrancar y en `onNewToken`.
- Al cerrar sesión lo elimina.
- `push-token-cleanup` invalida los tokens sin renovar en 60 días.
- En el dispositivo del menor, un token invalidado sin reemplazo durante una ventana activa es señal de desinstalación y contribuye a `DEVICE_OFFLINE`.

- v0.13: la app registra el token y su renovación con un `OneTimeWorkRequest` de WorkManager con red requerida y espera exponencial desde 30 s; los errores 401 y 422 no se reintentan. Los eventos se envían solo por token; la app se suscribe únicamente al topic `announcements`, para avisos del sistema sin datos de menores. Un topic por grupo se descartó: lo recibe cualquier app suscrita sin control del servidor, y un tutor revocado seguiría recibiendo avisos (RF-012).

### 10.6 Ejecución sin FCM

El puerto `PushSender` tiene dos implementaciones, elegidas por la propiedad `saferoute.push.provider`:

| Valor | Implementación | Uso |
|---|---|---|
| `fcm` | `FcmPushSender` (Firebase Admin SDK) | QA, UAT, producción y desarrollo con proyecto Firebase propio |
| `log` | `LogPushSender`: registra el mensaje y lo marca como enviado | Desarrollo sin credenciales de Firebase; los eventos se ven en el historial y la bandeja |

### 10.7 Implementación (v0.13)

- `NotificationService.notify` corre en la transacción del evento (`SafetyEventService`): una notificación por tutor activo del grupo con `NotificationRecipientPolicy`, `pending` o `skipped` según la preferencia del destino, la global o el valor por defecto del tipo, y una tarea `dispatch-notification` por cada pendiente. La inserción usa `ON CONFLICT` sobre `(safety_event_id, guardian_id)`.
- `dispatch` envía a todos los tokens activos del tutor. Basta con que un teléfono acepte para marcarla `sent`: reintentarla duplicaría el aviso en los demás. `UNREGISTERED` invalida el token; `INVALID_ARGUMENT`, `SENDER_ID_MISMATCH` y `THIRD_PARTY_AUTH_ERROR` no se reintentan; `QUOTA_EXCEEDED`, `UNAVAILABLE` e `INTERNAL` se reintentan. Sin tokens, la notificación queda `failed` con `NO_TOKEN`, visible en la bandeja.
- Mensaje de datos: `kind`, `type`, `notificationId`, `safetyEventId`, `childId`, `destinationId`, `occurredAt`, `priority` e `isLocationUnverified`; prioridad FCM alta para avisos `HIGH` o prioritarios por defecto; `collapse_key` `{childId}:{type}` y TTL de 1 hora. Una prueba de contrato comprueba que no lleva nombres, correos ni coordenadas.
- Alertas del dispositivo: `PERMISSION_REVOKED` cuando el latido baja el permiso de "todo el tiempo" (con o sin ventana); `BATTERY_LOW` con batería < 15 % y una ventana abierta, una vez por sesión; `DEVICE_OFFLINE` desde la tarea `device-silence-check`, contando 30 min desde el último contacto o desde la apertura si fue antes, una vez por sesión; `DEVICE_RECONNECTED` con el siguiente latido o lote de eventos.
- `saferoute.push.provider=fcm` sin `firebase-credentials-path` hace fallar el arranque: no se pierden avisos en silencio. Con `log` solo se registra el tipo de aviso.
- Pendiente: los endpoints de preferencias (RF-053), el texto con el porcentaje de batería, la limpieza de tokens de 60 días (`push-token-cleanup`), el circuit breaker de Resilience4j y la validación en un dispositivo real del código Android.

---

## 11. Mapas y búsqueda de direcciones

### 11.1 Elección

Google Maps exige una cuenta de facturación y Mapbox SDK v10+ tiene licencia propietaria; ambos quedan fuera de RD-02. Se usa **OpenStreetMap** con componentes autoalojados:

| Necesidad | Componente | Licencia |
|---|---|---|
| Renderizado en la app | MapLibre Native Android | BSD-2-Clause |
| Teselas vectoriales | Mapa base de Protomaps en formato PMTiles, extracto de México | Software BSD-3; datos ODbL |
| Servidor de teselas | Martin (proyecto MapLibre), sirve PMTiles como teselas XYZ, glifos y sprites | Apache 2.0 / MIT |
| Estilo | Estilos del mapa base de Protomaps, fuentes Noto | BSD-3 / SIL OFL |
| Autocompletado y geocodificación inversa | Photon (Java) con índice de OpenStreetMap de México | Apache 2.0; datos ODbL |

### 11.2 Flujo

```mermaid
sequenceDiagram
    participant T as App modo Tutor
    participant C as Caddy
    participant MT as Martin
    participant API as saferoute-api
    participant PH as Photon

    T->>C: GET /tiles/style.json
    C->>MT: proxy
    MT-->>T: Estilo (fuentes y teselas apuntan a /tiles/...)
    T->>C: GET /tiles/mexico/{z}/{x}/{y}
    C->>MT: proxy (caché HTTP de 7 días)
    MT-->>T: Tesela vectorial
    T->>API: GET /api/v1/geocoding/search?q=insurgentes sur 1234&lat=..&lon=..
    API->>API: Límite de peticiones + caché (Caffeine, 24 h)
    API->>PH: GET /api?q=...&lat=..&lon=..&lang=es&bbox=<México>
    PH-->>API: GeoJSON
    API-->>T: Sugerencias normalizadas (nombre, dirección, lat, lon)
```

- La app no llama a Photon directamente: el API normaliza el contrato, aplica límites y caché, y permite cambiar de geocodificador sin publicar otra versión de la app.
- El círculo de la geocerca se dibuja en la app con una capa GeoJSON de MapLibre.

### 11.3 Datos y actualización

| Recurso | Fuente | Tamaño aproximado | Actualización |
|---|---|---|---|
| `mexico.pmtiles` | `pmtiles extract` sobre la compilación diaria de Protomaps con el *bounding box* de México | 1–2 GB | Mensual |
| `cdmx.pmtiles` (local) | Ídem con el *bounding box* de la Ciudad de México | 50–150 MB | Bajo demanda |
| Índice de Photon | Volcado por país (México) publicado por el proyecto Photon/GraphHopper, o importación propia desde un extracto `.osm.pbf` | Varios GB | Mensual |

### 11.4 Atribución

La licencia ODbL exige atribución: el mapa muestra siempre "© OpenStreetMap contributors" (control de atribución de MapLibre) y la pantalla de licencias lista OpenStreetMap, Protomaps y Photon (RNF-LIC-04).

### 11.5 Opción para desarrollo sin descargas pesadas

En `dev` se puede usar, con volumen mínimo y respetando sus políticas de uso, la instancia pública de Photon (`photon.komoot.io`) y las teselas raster de `tile.openstreetmap.org` con un `User-Agent` identificable. **Están prohibidas en QA, UAT y producción**: sus políticas no admiten uso de producción. Se controlan con `saferoute.geocoding.base-url` y la URL del estilo en la configuración de la app por *build variant*.

---

## 12. Decisiones técnicas

| ID | Decisión | Alternativas consideradas | Motivo |
|---|---|---|---|
| ADR-001 | **App Android nativa en Java**, una sola app con modos Tutor y Menor. | Kotlin; React Native; Flutter; Codename One o Gluon para iOS. | Restricción RD-01. Java es lenguaje de primera clase en Android con las API de ubicación y FCM. Las herramientas Java para iOS son de pago o requieren el Apple Developer Program, por lo que iOS sale del MVP. |
| ADR-002 | **Android Views + Material Components** con MVVM. | Jetpack Compose. | Compose solo puede escribirse en Kotlin. |
| ADR-003 | **Java 25 LTS + Spring Boot 4** con Clean Architecture en Maven multimódulo. | Quarkus; Micronaut; Jakarta EE. | Ecosistema más amplio, Apache 2.0, soporte nativo de ProblemDetail (RFC 9457), integración directa con db-scheduler, Flyway, Micrometer y Spring Security. |
| ADR-004 | **Detección en el dispositivo, validación en el servidor.** | Envío continuo de ubicaciones. | Batería, datos y privacidad (§2.3). |
| ADR-005 | **Cola de tareas en PostgreSQL con db-scheduler**, sin broker. | RabbitMQ (MPL 2.0); Kafka (Apache 2.0); Quartz (Apache 2.0); JobRunr (versión Pro de pago). | Un solo componente con estado (PostgreSQL) simplifica la operación y el ambiente local. Las tareas se crean en la misma transacción (sin outbox aparte), admiten programación futura para los temporizadores y se reparten entre instancias con `SKIP LOCKED`. Si la carga lo exige, el puerto `TaskScheduler` permite introducir RabbitMQ. |
| ADR-006 | **PostgreSQL 18.** | SQL Server (Express limitada a 10 GB; Developer no admite producción); MySQL (GPL, propiedad de Oracle); MariaDB. | Licencia permisiva, sin límites, particionado declarativo, `uuidv7()`, `jsonb`, `SKIP LOCKED` y arreglos nativos. |
| ADR-007 | **FCM con mensajes solo de datos**; el texto se construye en la app. | ntfy o UnifiedPush autoalojados (Apache 2.0 / GPL). | FCM es gratuito, ilimitado y es el único canal que despierta de forma confiable una app Android en Doze. Las alternativas autoalojadas requieren conexión persistente y servicio en primer plano, con mayor consumo de batería. Enviar solo datos evita que el proveedor reciba datos personales (RNF-PRI-07). |
| ADR-008 | **OpenStreetMap autoalojado**: MapLibre + Martin + PMTiles de Protomaps + Photon. | Google Maps (requiere facturación); Mapbox (propietario); osmdroid (raster, menos fluido); Nominatim (sin autocompletado, GPL). | Sin costo ni licencia comercial; teselas vectoriales; Photon está escrito en Java y ofrece autocompletado. |
| ADR-009 | **Nombres en `snake_case`** en PostgreSQL, conservando los demás principios del estándar de base de datos de Ryndem (UUID, campos de control, restricciones con nombre, borrado lógico). | `camelCase` del estándar SQL Server de Ryndem. | PostgreSQL convierte a minúsculas los identificadores sin comillas; `camelCase` obligaría a entrecomillarlos en cada consulta. El estándar de Ryndem cubre SQL Server; se registra la adaptación en su buzón. |
| ADR-010 | **Borrado físico** al ejercer el derecho de cancelación y purga física de ubicaciones a 30 días. | Borrado lógico. | Obligación legal (LFPDPPP, derechos ARCO) y RNF-PRI-03. Excepción explícita; el resto de las bajas es lógico. Requiere validación legal. |
| ADR-011 | **Despliegue en contenedores** sobre Linux con Docker Engine o Podman, on-premise o VPS. | Nube administrada (Azure, AWS); Kubernetes. | Sin licencias de plataforma y la misma topología en local y en servidores. Docker Desktop requiere suscripción de pago en empresas de más de 250 empleados o más de 10 M USD de ingresos, por lo que se usa Docker Engine (Apache 2.0) en Linux o WSL2, o Podman. |
| ADR-012 | **Autenticación propia con JWT** (Spring Security + Nimbus) y Google como proveedor externo. | Keycloak (Apache 2.0). | Modelo de dos principales (tutor y dispositivo) con rotación de tokens del dispositivo, sin otro servicio que operar. Keycloak es la alternativa si se necesita federación o administración de identidades. |
| ADR-013 | **`java.time`** para zonas horarias y horarios. | Joda-Time. | Incluido en el JDK, con base IANA. |
| ADR-014 | **Verificación cada 20 minutos iniciada por el servidor** con FCM de prioridad alta. | Solo geocercas; ubicación periódica iniciada por el dispositivo. | Red de seguridad sin rastreo continuo; la cadencia no depende del mínimo de 15 min ni de los aplazamientos de WorkManager. |
| ADR-015 | **Versionado de API por ruta** (`/api/v1`) con versión mínima de app. | Encabezado; sin versionado. | Las versiones instaladas de la app conviven; política pendiente en los estándares de Ryndem. |
| ADR-016 | **Eclipse Temurin** como distribución del JDK en desarrollo, build e imágenes. | Oracle JDK. | Oracle JDK cambia a licencia comercial cuando su versión deja de ser la última LTS; Temurin es OpenJDK sin costo. |
| ADR-017 | **WebSocket solo para la app del tutor**, en `saferoute-api`, con distribución entre instancias por `LISTEN/NOTIFY` de PostgreSQL. | WebSocket también en la app del menor; servidor WebSocket aparte; STOMP sobre RabbitMQ; Server-Sent Events. | Estado en vivo para el tutor sin costo de batería en el menor: una conexión persistente en el dispositivo del menor rompería RNF-PER-03. `LISTEN/NOTIFY` evita introducir un broker. Sin STOMP para mantener el protocolo simple y explícito. |
| ADR-018 | **Foreground Service solo durante cada lectura**, mediante trabajos *expedited* de WorkManager con `ForegroundInfo` de tipo `location`. | Foreground Service de ubicación permanente para el ciclo de 20 min. | Un servicio permanente muestra una notificación fija al menor, consume batería, contradice RNF-PRI-04 y complica la aprobación en Google Play. El ciclo lo marca el servidor por FCM (ADR-014), así que no hace falta mantener vivo el proceso. |
| ADR-019 | **Identificadores UUID v7 generados en la aplicación** (`java-uuid-generator`), con `uuidv7()` como respaldo en la base. | Generación solo en la base; UUID v4. | El dominio conoce el identificador antes de persistir; UUID v7 es ordenable en el tiempo (índices compactos y cursores de sincronización del WebSocket). |

---

## 13. Dependencias

Versiones exactas: se fijan al crear los proyectos (última estable con soporte) y se actualizan solo por obsolescencia, vulnerabilidad o funcionalidad necesaria.

### 13.1 Backend

| Dependencia | Uso | Licencia |
|---|---|---|
| Eclipse Temurin 25 (JDK/JRE) | Plataforma | GPLv2 + Classpath Exception |
| Spring Boot 4 (Web MVC, WebSocket, Validation, Data JPA, Security, OAuth2 Resource Server, Actuator, Mail) | Framework | Apache 2.0 |
| java-uuid-generator | UUID v7 | Apache 2.0 |
| Hibernate ORM 7, Hibernate Validator | JPA y validación | Apache 2.0 |
| PostgreSQL JDBC | Controlador | BSD-2-Clause |
| HikariCP | Pool de conexiones | Apache 2.0 |
| Flyway Community | Migraciones | Apache 2.0 |
| db-scheduler (librería base; el starter 17.0.0 no es compatible con Spring Boot 4) | Tareas persistidas | Apache 2.0 |
| Nimbus JOSE + JWT | Firma de JWT y verificación del ID token de Google | Apache 2.0 |
| ZXing core | Imagen QR del código de vinculación | Apache 2.0 |
| BouncyCastle | Argon2id | MIT |
| Firebase Admin SDK for Java | FCM HTTP v1 | Apache 2.0 |
| Resilience4j | Reintentos y circuit breaker | Apache 2.0 |
| Bucket4j (+ módulo PostgreSQL) | Límite de peticiones | Apache 2.0 |
| Caffeine | Caché en memoria | Apache 2.0 |
| springdoc-openapi | OpenAPI y Swagger UI | Apache 2.0 |
| Micrometer + registry Prometheus | Métricas | Apache 2.0 |
| Logback | Logging | EPL 1.0 / LGPL 2.1 |
| JUnit Jupiter 6 (gestionado por Spring Boot) | Pruebas | EPL 2.0 |
| Mockito | Dobles de prueba | MIT |
| AssertJ | Aserciones | Apache 2.0 |
| ArchUnit | Reglas de arquitectura | Apache 2.0 |
| Testcontainers (PostgreSQL) | Integración | MIT |
| Spotless + google-java-format | Formato | Apache 2.0 |
| CycloneDX Maven Plugin | SBOM e inventario de licencias | Apache 2.0 |
| OWASP Dependency-Check | Vulnerabilidades | Apache 2.0 |

### 13.2 App Android

| Dependencia | Uso | Licencia |
|---|---|---|
| Android SDK, Android Gradle Plugin, Android Studio | Plataforma y build | Términos del Android SDK (gratuito) / Apache 2.0 |
| AndroidX (AppCompat, Fragment, Lifecycle, Navigation, Room, WorkManager, Credentials) | Base | Apache 2.0 |
| Material Components for Android | Interfaz | Apache 2.0 |
| Hilt (Dagger) | Inyección de dependencias | Apache 2.0 |
| Retrofit, OkHttp, Moshi | Red | Apache 2.0 |
| Google Play Services Location | Geocercas y ubicación | Propietario, gratuito |
| Firebase Cloud Messaging (Firebase BoM) | Push | Propietario, gratuito |
| Google Identity Services (`googleid`) | Inicio de sesión con Google | Propietario, gratuito |
| MapLibre Native Android | Mapas | BSD-2-Clause |
| ZXing Android Embedded | Escaneo de QR | Apache 2.0 |
| Tink for Android | Cifrado de tokens con Keystore | Apache 2.0 |
| AboutLibraries | Pantalla de licencias de código abierto | Apache 2.0 |
| ACRA | Reporte de fallos hacia el backend propio | Apache 2.0 |
| JUnit 4, Mockito, Robolectric | Pruebas unitarias | EPL 1.0 / MIT / MIT |
| Espresso, AndroidX Test | Pruebas instrumentadas | Apache 2.0 |
| Maestro CLI | Pruebas de extremo a extremo | Apache 2.0 |
| Checkstyle | Estilo | LGPL 2.1 (herramienta de build, no se distribuye) |
| CycloneDX Gradle Plugin | SBOM | Apache 2.0 |

Para el reporte de fallos (RNF-FIA-05) se usa ACRA, que envía los informes a un endpoint propio (`POST /api/v1/crash-reports`, sin datos personales), en lugar de Firebase Crashlytics, para no enviar más telemetría a terceros.

### 13.3 Servicios e infraestructura

| Componente | Uso | Licencia / costo |
|---|---|---|
| PostgreSQL 18 | Base de datos | PostgreSQL License |
| pgBackRest | Respaldos y archivado WAL | MIT |
| Caddy | Proxy inverso, TLS automático | Apache 2.0 |
| Let's Encrypt | Certificados TLS | Gratuito |
| Martin | Servidor de teselas | Apache 2.0 / MIT |
| Photon | Geocodificador | Apache 2.0 |
| PMTiles CLI | Extracción de teselas | BSD-3-Clause |
| Prometheus | Métricas | Apache 2.0 |
| Grafana, Loki | Paneles y logs | AGPL-3.0 (uso sin modificar) |
| OpenBao | Bóveda de secretos en servidores | MPL 2.0 |
| Mailpit | Servidor SMTP de pruebas en local | MIT |
| Docker Engine / Podman | Contenedores | Apache 2.0 |
| Firebase (plan Spark) | FCM | Gratuito |
| Google Cloud (cliente OAuth) | Inicio de sesión con Google | Gratuito |
| Google Play Console | Publicación | Cuota única de registro (no es licencia; no se requiere para pruebas locales) |

---

## 14. Análisis de licenciamiento

### 14.1 Criterios

| Categoría | Criterio | Ejemplos |
|---|---|---|
| **Permitida** | Licencia OSI permisiva: Apache 2.0, MIT, BSD, PostgreSQL, EPL, MPL 2.0 | Spring Boot, PostgreSQL, MapLibre, Photon |
| **Permitida con condiciones** | Copyleft usado como servicio separado y sin modificar (GPL, AGPL), o de herramientas de build que no se distribuyen (LGPL) | Grafana, Loki (AGPL); Checkstyle (LGPL) |
| **Permitida con condiciones** | Servicio o SDK propietario **gratuito**, sin cuota de licencia ni de uso en el volumen del MVP | FCM, Google Play Services Location, Google Identity Services |
| **No permitida** | Licencias de pago por uso comercial, *source-available* (BSL, FSL, SSPL, RSAL), SDK que exigen facturación | Oracle JDK fuera de su periodo gratuito, Docker Desktop en empresa grande, HashiCorp Vault (BSL), Liquibase 5+ (FSL), Redis 7.4+ (RSAL/SSPL), Elasticsearch (SSPL/ELv2), Google Maps SDK, Mapbox SDK v10+, JobRunr Pro |

### 14.2 Inventario por capa

| Capa | Componente | Licencia | Categoría | Obligaciones |
|---|---|---|---|---|
| Lenguaje | Eclipse Temurin (OpenJDK) | GPLv2 + CPE | Permitida | La excepción de enlace permite distribuir aplicaciones sin efecto copyleft. |
| Backend | Spring Boot y ecosistema | Apache 2.0 | Permitida | Conservar avisos `NOTICE` en las imágenes. |
| Backend | Hibernate ORM 7 | Apache 2.0 | Permitida | — |
| Backend | ZXing core (QR) | Apache 2.0 | Permitida | — |
| Backend | Logback | EPL 1.0 / LGPL 2.1 | Permitida | Uso como librería sin modificar. |
| Base de datos | PostgreSQL | PostgreSQL License | Permitida | — |
| Tareas | db-scheduler | Apache 2.0 | Permitida | — |
| Migraciones | Flyway Community | Apache 2.0 | Permitida | No usar funciones de las ediciones Teams/Enterprise. |
| App | AndroidX, Material, Hilt, Retrofit, OkHttp, Room, WorkManager, Tink, ZXing | Apache 2.0 | Permitida | Mostrar licencias en la app (AboutLibraries). |
| App | MapLibre Native Android | BSD-2 | Permitida | Aviso de copyright en la pantalla de licencias. |
| App | Google Play Services Location | Propietario gratuito | Con condiciones | Términos de las API de Google; dependencia de Google (R-15). |
| Notificaciones | Firebase Cloud Messaging | Propietario gratuito | Con condiciones | Términos de Firebase; declarar a Google como encargado en el aviso de privacidad; no enviar datos personales (ADR-007). |
| Identidad | Google Identity Services | Propietario gratuito | Con condiciones | Política de datos de usuario de las API de Google. |
| Mapas | Datos de OpenStreetMap | ODbL 1.0 | Con condiciones | Atribución visible "© OpenStreetMap contributors"; si se distribuye una base derivada, compartirla bajo ODbL (no aplica al uso como teselas). |
| Mapas | Protomaps basemap, PMTiles | BSD-3 | Permitida | Atribución a Protomaps. |
| Mapas | Martin | Apache 2.0 / MIT | Permitida | — |
| Mapas | Fuentes Noto | SIL OFL 1.1 | Permitida | — |
| Geocodificación | Photon | Apache 2.0 | Permitida | Datos ODbL: atribución. |
| Observabilidad | Prometheus | Apache 2.0 | Permitida | — |
| Observabilidad | Grafana, Loki | AGPL-3.0 | Con condiciones | Uso interno sin modificar; si se modificaran y ofrecieran a terceros por red, habría que publicar los cambios. |
| Secretos | OpenBao | MPL 2.0 | Permitida | — |
| Contenedores | Docker Engine, Podman | Apache 2.0 | Permitida | **No usar Docker Desktop** salvo que la organización califique para su uso gratuito. |
| Herramientas | Android Studio, Android SDK | Términos del SDK (gratuito) | Con condiciones | Aceptar los términos del SDK. |
| Herramientas | Maestro CLI | Apache 2.0 | Permitida | No usar Maestro Cloud (de pago). |

### 14.3 Componentes excluidos y su sustituto

| Excluido | Motivo | Sustituto |
|---|---|---|
| Google Maps SDK / Places API | Requiere cuenta de facturación | MapLibre + Martin + Photon |
| Mapbox SDK v10+ | Licencia propietaria con cuota | MapLibre Native |
| Oracle JDK | Licencia comercial fuera del periodo gratuito | Eclipse Temurin |
| Docker Desktop | Suscripción en empresas grandes | Docker Engine en WSL2/Linux, Podman |
| SQL Server Standard/Enterprise | Licencia por núcleo | PostgreSQL |
| Azure Service Bus, Azure SQL, App Service | Servicios de pago | db-scheduler sobre PostgreSQL, contenedores propios |
| HashiCorp Vault | BSL 1.1 | OpenBao |
| Liquibase 5+ | FSL | Flyway Community |
| Elasticsearch | SSPL / ELv2 | OpenSearch embebido en Photon (Apache 2.0) |
| Firebase Crashlytics | Gratuito, pero envía telemetría a terceros | ACRA hacia backend propio |
| Apple Developer Program (iOS) | Cuota anual | iOS fuera del MVP (PA-07) |
| `react-native-background-geolocation` | Licencia comercial para Android | Google Play Services Location en Java |

### 14.4 Verificación automática

Según el principio de Ryndem "lo verificable vence a lo documentado", el cumplimiento se comprueba en el pipeline:

1. **SBOM**: CycloneDX genera la lista de materiales del backend (Maven) y de la app (Gradle) en cada build.
2. **Lista de licencias permitidas**: un paso del pipeline compara las licencias del SBOM con la lista de §14.1 y **falla** si aparece una licencia no permitida o desconocida. Las excepciones (SDK gratuitos de Google) se declaran por coordenada en un archivo versionado `licenses-allowlist.json`.
3. **Imágenes de contenedor**: se usan solo imágenes base de código abierto (`eclipse-temurin`, `postgres`, `caddy`, Martin, Photon construida desde el JAR oficial).
4. **Pantalla de licencias**: AboutLibraries se genera desde las dependencias reales del build.

---

## 15. Ejecución en ambiente local

### 15.1 Requisitos del equipo

| Herramienta | Versión | Licencia |
|---|---|---|
| Linux o Windows 11 con WSL2 | — | — |
| Docker Engine con Compose v2 (dentro de WSL2 o Linux), o Podman con `podman compose` | Última estable | Apache 2.0 |
| Eclipse Temurin JDK | 25 (backend) y 17+ (Android Gradle) | GPLv2 + CPE |
| Maven | 3.9+ (o el *wrapper* `mvnw` incluido) | Apache 2.0 |
| Android Studio con imagen de emulador **"Google Play"** (API 34 o superior) | Última estable | Gratuito |
| Git | — | GPL-2.0 |

Opcional: proyecto Firebase gratuito (plan Spark) para recibir push reales en el emulador. Sin él, el backend usa `saferoute.push.provider=log` (§10.6).

### 15.2 Servicios del ambiente local

```yaml
# infrastructure/local/docker-compose.yml (extracto)
services:
  postgres:
    image: postgres:18
    environment:
      POSTGRES_DB: saferoute
      POSTGRES_USER: saferoute
      POSTGRES_PASSWORD: ${POSTGRES_PASSWORD:?definir en infrastructure/local/.env}
    ports: ["5432:5432"]
    volumes: [pgdata:/var/lib/postgresql]

  api:
    build: { context: ../../backend, args: { MODULE: saferoute-api } }
    environment:
      SPRING_PROFILES_ACTIVE: dev
      SAFEROUTE_PUSH_PROVIDER: ${SAFEROUTE_PUSH_PROVIDER:-log}
      SAFEROUTE_GEOCODING_BASE_URL: http://photon:2322
    ports: ["8080:8080"]
    depends_on: [postgres]

  worker:
    build: { context: ../../backend, args: { MODULE: saferoute-worker } }
    environment:
      SPRING_PROFILES_ACTIVE: dev
      SAFEROUTE_PUSH_PROVIDER: ${SAFEROUTE_PUSH_PROVIDER:-log}
    depends_on: [postgres]

  martin:
    image: ghcr.io/maplibre/martin
    command: ["/data/cdmx.pmtiles", "--font", "/fonts", "--sprite", "/sprites"]
    volumes: ["./data/maps:/data", "./data/fonts:/fonts", "./data/sprites:/sprites"]
    ports: ["3000:3000"]

  photon:
    build: ./photon          # Dockerfile que descarga el JAR oficial de Photon
    volumes: ["./data/photon:/photon/photon_data"]
    ports: ["2322:2322"]
    profiles: ["geo"]        # opcional: requiere el índice de México

  mailpit:
    image: axllent/mailpit
    ports: ["8025:8025", "1025:1025"]

  prometheus:
    image: prom/prometheus
    profiles: ["observability"]
  grafana:
    image: grafana/grafana-oss
    profiles: ["observability"]

volumes:
  pgdata:
```

Las versiones de imagen se fijan por etiqueta exacta en el archivo real. Las credenciales locales son de desarrollo y no se reutilizan en otros ambientes; los secretos de QA, UAT y producción viven en OpenBao.

### 15.3 Pasos

1. **Clonar** el repositorio.
2. **Datos de mapas (una vez):** ejecutar `infrastructure/local/scripts/fetch-map-data.sh`, que descarga con `pmtiles extract` el extracto de la Ciudad de México, las fuentes y los sprites en `infrastructure/local/data/`. Opcional: `fetch-photon-index.sh` para el índice de Photon.
3. **Arrancar el backend:** `docker compose -f infrastructure/local/docker-compose.yml up -d --build` (o `--profile geo --profile observability` para los servicios opcionales). Flyway crea el esquema al arrancar el API.
4. **Datos de prueba:** `infrastructure/local/scripts/seed.sh` crea un tutor (`tutor@saferoute.local` / contraseña de desarrollo), un menor, un destino "Escuela de prueba" con ventana desde la hora actual y un código de vinculación impreso en consola.
5. **App:** abrir `android/` en Android Studio y ejecutar la variante `localDebug` en un emulador con Google Play. Esta variante apunta a `http://10.0.2.2:8080` y a `http://10.0.2.2:3000` para teselas, y permite tráfico sin TLS solo en esa variante (`network_security_config`).
6. **Push real (opcional):** colocar `google-services.json` del proyecto Firebase de desarrollo en `android/app/src/localDebug/` y la cuenta de servicio en `infrastructure/local/secrets/firebase.json`, y arrancar con `SAFEROUTE_PUSH_PROVIDER=fcm`.
7. **Correo:** los correos de verificación y recuperación se ven en Mailpit (`http://localhost:8025`).
8. **Documentación de API:** Swagger UI en `http://localhost:8080/swagger-ui.html`.

**Red en WSL2.** Con el backend en WSL2 y el emulador en Windows, el emulador alcanza el host con `10.0.2.2`, y Windows reenvía `localhost` a WSL2 (comportamiento por defecto; con el modo de red `mirrored` de WSL2 también funciona). Si se usa un dispositivo físico, se conecta por `adb reverse tcp:8080 tcp:8080` y `adb reverse tcp:3000 tcp:3000`.

### 15.4 Escenarios reproducibles

Los escenarios usan ubicación simulada del emulador (`adb emu geo fix <lon> <lat>` o rutas GPX desde los controles extendidos) y se automatizan en `infrastructure/local/scenarios/`:

| Escenario | Pasos | Resultado esperado |
|---|---|---|
| Llegada | Vincular el emulador como menor; ubicar fuera del destino; mover al centro del destino y esperar 60–90 s. | `ARRIVAL` en el historial; push o registro en el log del Worker. |
| Salida | Tras la llegada, mover a 300 m del borde y esperar 3–4 min. | `DEPARTURE`. |
| Salida no reportada (RF-044) | Tras la llegada, desactivar las geocercas con la opción de depuración "Desactivar geocercas" y mover fuera. | `DEPARTURE` en el siguiente ciclo de verificación + 3 min. Para acelerar, el perfil `dev` admite `saferoute.verification.interval=PT2M`. |
| No llegada | Destino con hora esperada = ahora + 2 min y tolerancia mínima; mantener fuera. | `NO_ARRIVAL` al vencer el plazo + 2 min. |
| Sin conexión | Tras la llegada, activar el modo avión del emulador. | `DEVICE_OFFLINE` a los 30 min (o al intervalo reducido en `dev`). |
| Permiso revocado | Cambiar el permiso de ubicación a "Solo mientras se usa la app". | `PERMISSION_REVOKED`. |
| Evento diferido | Activar modo avión, entrar al destino, esperar, desactivar modo avión. | `ARRIVAL` con la hora real de entrada. |

**Simulador sin emulador (v0.20).** [`infrastructure/local/scenarios/simulate_geofence.py`](../../infrastructure/local/scenarios/simulate_geofence.py) se comporta como el modo Menor contra el API local: `GEOFENCE_DWELL` tras 60 s, `GEOFENCE_EXIT` al cruzar radio + 50 m, cola persistente con reintento exponencial y deduplicación, y validación local de la ventana y de la clasificación con histéresis (ETS §1.4.3). Cubre los escenarios Llegada, Salida y Evento diferido, además de la histéresis en el borde, un evento fuera de la ventana y una salida breve. Al final compara el historial del tutor con el PRD. Uso y escenarios en su [README](../../infrastructure/local/scenarios/README.md).

Los intervalos (verificación, tolerancia mínima, sin conexión) son configurables solo en el perfil `dev`, para que las pruebas locales no tarden 20 o 30 minutos; en los demás perfiles se fijan los valores del PRD.

### 15.5 Pruebas automatizadas en local

| Comando | Qué ejecuta |
|---|---|
| `./mvnw verify` (en `backend/`) | Pruebas unitarias, ArchUnit, integración con Testcontainers (PostgreSQL real en contenedor), cobertura, SBOM y verificación de licencias |
| `./gradlew testLocalDebugUnitTest` (en `android/`) | Pruebas unitarias JVM y Robolectric |
| `./gradlew connectedLocalDebugAndroidTest` | Pruebas instrumentadas en el emulador |
| `maestro test e2e/` | Flujos de extremo a extremo del tutor contra el backend local |

---

## 16. Estándares de desarrollo

SafeRoute se desarrolla bajo los **estándares de Ryndem** (v0.63.2). Ryndem no tiene aún capítulos de stack para Java, Android ni PostgreSQL; por eso aplican completas las **políticas transversales** (`core/engineering` y `core/process`) y, de los capítulos de stack existentes, los principios que no dependen de la tecnología. Las adaptaciones se registran como propuesta en el buzón de estándares.

### 16.1 Alta del repositorio

Antes del primer desarrollo se ejecuta `/ryndem-standards:adopt` declarando `class: product`, `language.default: en` y los stacks del proyecto, señalando que Java, Android y PostgreSQL no tienen capítulo propio.

### 16.2 Principios aplicables

- Orden de prioridad: correcto, legible, simple, explícito, consistente con el código circundante.
- SOLID, DRY (tres ocurrencias antes de abstraer) y KISS.
- Lo verificable vence a lo documentado: ArchUnit para capas, prueba de unicidad del catálogo de errores, verificación de licencias en el pipeline, Spotless y Checkstyle en el build.
- Deuda técnica declarada: todo `TODO` o `FIXME` con ticket.

### 16.3 Idioma y nombrado

| Elemento | Idioma |
|---|---|
| Identificadores (Java, SQL, recursos de Android), rutas de API, DTOs, propiedades JSON | Inglés |
| Comentarios, Javadoc, mensajes de log, textos al usuario | Español |
| Prosa de los nombres de prueba (escenario y resultado) | Español |
| Documentación OpenAPI y campos del catálogo que viajan al cliente | Inglés |

Nunca se mezclan idiomas en un identificador.

### 16.4 Java (backend y Android)

- Estilo de Google Java Style, aplicado con Spotless (`google-java-format`) y Checkstyle; el build falla si no se cumple.
- Clases y records `PascalCase`; métodos y variables `camelCase`; constantes `UPPER_SNAKE_CASE`; paquetes en minúsculas.
- DTOs como `record` inmutables; `Optional` solo como tipo de retorno.
- Anotaciones de nulabilidad JSpecify (`@NullMarked` por paquete).
- `java.time.Clock` inyectado: ninguna lógica usa `Instant.now()`, `LocalDateTime.now()` ni `System.currentTimeMillis()` directamente.
- Configuración con `@ConfigurationProperties` validadas al arrancar; ninguna lectura de claves sueltas.
- Controllers y manejadores de tareas sin reglas de negocio ni `try/catch` para traducir errores.
- Modelo de errores de §4.9.
- En Android: sin trabajo en el hilo principal (StrictMode activo en `debug`), sin `Log` en `release` (reglas de R8), y recursos de cadenas en español para todo texto visible.

### 16.5 Base de datos

- Convenciones de §6.1.
- Toda modificación de esquema por migración Flyway, revisada en el PR; nunca cambios manuales en ambientes.
- Restricciones `CHECK` para las invariantes del dato.
- Sin reglas de negocio en funciones o *triggers*. Las únicas funciones son técnicas: `set_updated_at` (campo de control) y `prevent_audit_log_mutation` (solo inserción de `audit_log`), en `V4__audit.sql`.

### 16.6 Pruebas

| Nivel | Alcance | Herramienta |
|---|---|---|
| Unitarias backend | `GeofenceEvaluator`, `ScheduleWindow`, `WatchSessionStateMachine`, servicios, validadores, catálogo | JUnit Jupiter 6, Mockito, AssertJ |
| Arquitectura | Dependencias entre módulos y paquetes | ArchUnit |
| Integración backend | Repositorios, tareas db-scheduler, migraciones | Testcontainers |
| Unitarias Android | View models, repositorios, `NotificationRenderer`, lógica de geocercas con `GeofencingClient` simulado | JUnit 4, Mockito, Robolectric |
| Instrumentadas | Flujos de pantalla | Espresso |
| Extremo a extremo | Flujos del tutor contra el backend local | Maestro CLI |
| Campo | Detección real, batería, verificación de 20 min, por fabricante | Piloto (CA-10) |

Reglas:

- Nombre de prueba `<unidad>_<escenario>_<resultado>`: la unidad es el identificador verbatim y el escenario y el resultado van en español en `camelCase` (p. ej., `isInside_precisionMayorAlMargen_usaMargenMaximo`). `@DisplayName` opcional en español natural.
- Cobertura ≥ 80 % en `domain/rule` (RNF-MAN-01), exigida con JaCoCo (EPL 2.0) en el build.
- Toda corrección de defecto llega con una prueba que fallaba antes.
- Reloj y zona horaria controlados en toda prueba de horarios, incluido el cambio de horario de verano.
- Ninguna prueba unitaria toca la base de datos real; las de integración usan Testcontainers.

### 16.7 Seguridad

- Ningún secreto en el repositorio: en local, archivos en `infrastructure/local/secrets/` excluidos por `.gitignore` y plantillas `.example`; en servidores, OpenBao.
- Validación de toda entrada en el borde (Bean Validation) y autorización por operación en el servidor (§4.8).
- *Certificate pinning* en las variantes de QA, UAT y producción (RNF-SEG-01), con pin actual y de respaldo, también para el WebSocket (`wss://`); desactivado en `localDebug`.
- Cifrado en reposo (RNF-SEG-02) sin servicios de pago: volumen de datos de PostgreSQL con LUKS2 (AES-256-XTS) y respaldos de pgBackRest cifrados con `aes-256-cbc`.
- OWASP Dependency-Check en el pipeline; una vulnerabilidad conocida bloquea.
- Revisión OWASP MASVS L1 antes del lanzamiento (RNF-SEG-09).

### 16.8 Proceso

- Ramas, tipos de cambio, formato de commit con scope del requisito, Pull Requests con labels y Definition of Done según `ryndem-process`.
- SemVer derivado de los commits; la app publica `versionName` SemVer y `versionCode` incremental.
- Pipeline de CI con herramientas libres (p. ej., Gitea Actions o Jenkins, ambos MIT, o el CI incluido en la plataforma de repositorios de Ryndem): compilación, Spotless, Checkstyle, pruebas, cobertura, ArchUnit, SBOM, verificación de licencias, Dependency-Check y build del APK.

### 16.9 Release de la app (v0.18)

El procedimiento completo está en la [guía de despliegue](../release/DEPLOYMENT_GUIDE.md). Las decisiones de diseño:

| Tema | Decisión |
|---|---|
| Versión | `saferoute.versionName` (SemVer) en `android/gradle.properties`; `versionCode` = mayor·10000 + menor·100 + parche. La 1.0.0 es el código 10000. |
| Firma | La llave de subida vive fuera del repositorio: `keystore.properties` indicado con `-Psaferoute.keystoreProperties` o variables `SAFEROUTE_UPLOAD_*` en la CI. Firma v3 (minSdk 29). Se recomienda Play App Signing. |
| R8 | Modo completo con `shrinkResources`, sin depuración. Se conservan los DTO (`*Dto`, `*Dtos$*`) que Moshi usa por reflexión y las firmas genéricas, y se eliminan `Log.v`, `Log.d` y `Log.i`. Cada versión archiva su `mapping.txt`. |
| Ambientes | Las URL de qa, uat y prod llegan como propiedades. `verifyReleaseUrls` impide un release con URL de ejemplo o HTTP. HTTP solo se permite hacia `10.0.2.2` en la variante `local`. |
| Artefactos | AAB para Google Play y APK para instalación directa en el piloto. |
| Dependencias | MapLibre y ACRA salen de la app hasta que se usen: el APK pasa de 55 MB a 4.9 MB. |
| Compatibilidad | Pruebas JVM con Robolectric en SDK 34, 35 y 36 (`-ProbolectricSdk`, verificado por `RobolectricSdkTest`). Espresso y prueba de humo del release en el emulador API 37. Revisión de los cambios de comportamiento de Android 14 a 17 en la guía, §6.4. |

---

## 17. Trazabilidad con el PRD

| Funcionalidad o requerimiento | Diseño |
|---|---|
| F-01 Cuenta | §4.8, §7.2, §7.3 |
| F-02 Grupo familiar | §6.3, §7.4 |
| F-03 Vinculación | §5.3, §5.5, §7.5, §7.8 |
| F-04 Destinos | §4.6, §6.3, §7.6, §11 |
| F-05 Llegada | §4.5, §8 |
| F-06 Salida | §4.5, §5.5, §9.3 |
| F-07 No llegada | §8.5 |
| F-08 Estado del dispositivo | §5.5, §9.3, §10.5 |
| F-09 Ubicación bajo demanda | §7.7, §9.4 |
| F-10 Historial y resumen del grupo (RF-052, RF-055) | §5.4, §6.3, §7.7 |
| F-11 Preferencias | §10.2, §10.4 |
| F-12 Privacidad | §4.7 (`data-erasure`, `data-export`), §4.12, §7.9, ADR-010 |
| F-13 Estado en tiempo real | §4.13, §5.2 (`RealtimeClient`) |
| RF-044 Verificación periódica | §9 |
| RF-045 Estado en tiempo real | §4.13, §7.10, ETS §3.5 |
| RF-046 Historial de ubicaciones puntuales | §7.7, ETS §3.4 |
| RNF-PER-06 Latencia WebSocket | §4.11, §4.13 |
| RNF-FIA-07 Tolerancia a pérdida de red | §5.5, §8.4, ETS §1.3.4 |
| RNF-PER-01 | §4.11, §10.4 |
| RNF-PER-03 | §5.5, §9.5 |
| RNF-FIA-04 | §4.7 |
| RNF-SEG-* | §4.8, §16.7 |
| RNF-PRI-03, RNF-PRI-04 | §2.3, §4.12 |
| RNF-PRI-07 | §10.1, ADR-007 |
| RNF-LIC-01 – RNF-LIC-04 | §13, §14 |
| RNF-OPE-01 – RNF-OPE-03 | §15 |

---

## 18. Riesgos técnicos y preguntas abiertas

### 18.1 Riesgos técnicos

| ID | Riesgo | Mitigación en el diseño |
|---|---|---|
| RT-01 | Capas de ahorro de energía de fabricantes Android terminan procesos o eliminan geocercas. | Reregistro en todos los disparadores conocidos (§5.5); guía por fabricante; verificación del servidor (§9); métricas por fabricante y modelo. |
| RT-02 | Android rebaja la prioridad de los mensajes FCM de alta prioridad que no muestran notificación. | Monitorear `saferoute.verification.outcome`; si se degrada, mostrar una notificación silenciosa de baja importancia al responder la verificación. |
| RT-03 | La cola de tareas en PostgreSQL se convierte en cuello de botella. | Pruebas de carga con 10× el promedio; índices de db-scheduler; puerto `TaskScheduler` para migrar a RabbitMQ. |
| RT-04 | Ubicaciones simuladas por el menor. | `isMock` registrado y comunicado en la notificación. |
| RT-05 | Crecimiento de `location_sample` y `device_event`. | Particionado mensual desde el inicio y purga por partición. |
| RT-06 | Recursos de servidor para Photon y teselas (memoria y disco). | Extracto solo de México; Photon con ~4–8 GB de RAM; caché HTTP de teselas en Caddy. |
| RT-07 | Dependencia de servicios gratuitos de Google (FCM, Play Services) cuyas condiciones pueden cambiar. | Puertos `PushSender` y encapsulamiento de la ubicación en `core/location`; alternativas documentadas (ADR-007). |
| RT-08 | Ausencia de estándares de Ryndem para Java, Android y PostgreSQL. | Convenciones de §16 explícitas y verificables; propuesta al buzón de estándares. |

### 18.2 Preguntas abiertas

| ID | Pregunta | Responsable |
|---|---|---|
| PT-01 | ¿Dónde se aloja el ambiente de QA/UAT/producción (servidores on-premise de Ryndem con Linux o VPS)? | Infraestructura |
| PT-02 | ¿La organización califica para el uso gratuito de Docker Desktop, o se estandariza Docker Engine en WSL2 / Podman? | Infraestructura |
| PT-03 | ¿El intervalo de 20 minutos es fijo o configurable por destino? | Producto |
| PT-04 | ¿Se confirma OpenBao como bóveda de secretos? | Infraestructura |
| PT-05 | ¿La verificación de 20 minutos aplica desde la apertura de la ventana o solo desde la hora esperada? (Diseño actual: desde la apertura.) | Producto |
| PT-06 | Dominio definitivo del API, del enlace profundo de invitaciones y del paquete Java. | Producto |
| PT-07 | Validación legal del borrado físico (ADR-010), del consentimiento del menor (PA-01) y de la declaración de Google como encargado (FCM). | Legal |
| PT-08 | Plataforma de CI disponible en Ryndem para proyectos Java y Android. | Infraestructura |
