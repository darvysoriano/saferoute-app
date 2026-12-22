# Historial de prompts — SafeRoute

Registro de los prompts usados con asistentes de IA para generar y modificar el proyecto. Se agrega una entrada por cada prompt ejecutado, en orden cronológico.

| Campo | Contenido |
|---|---|
| Fecha | Día de ejecución (AAAA-MM-DD) |
| Descripción | Qué se pidió y qué produjo |
| Archivos afectados | Archivos creados o modificados |
| Prompt | Texto exacto, sin corregir |

## Índice

| # | Fecha | Descripción | Archivos afectados |
|---|---|---|---|
| 1 | 2026-10-20 | Estructura de carpetas de documentación | `docs/`, `docs/prd/`, `docs/sdd/`, `docs/ai/` |
| 2 | 2026-10-20 | Generación del PRD | `docs/prd/PRD-SafeRoute.md` |
| 3 | 2026-10-20 | Generación del SDD | `docs/sdd/SDD-SafeRoute.md` |
| 4 | 2026-10-20 | Cambio de arquitectura a Java y componentes sin licencia | `docs/sdd/SDD-SafeRoute.md`, `docs/prd/PRD-SafeRoute.md` |
| 5 | 2026-10-20 | Creación de este historial de prompts | `docs/ai/prompts-history.md` |
| 6 | 2026-10-20 | Creación del registro de logs de generación | `docs/ai/generation-logs.md` |
| 7 | 2026-10-22 | Especificación técnica (SRS, arquitectura, contratos, modelo de datos, QA) y validación contra PRD/SDD | `docs/sdd/ETS-SafeRoute.md`, `docs/sdd/SDD-SafeRoute.md`, `docs/prd/PRD-SafeRoute.md` |
| 8 | 2026-11-06 | Matriz de trazabilidad de requerimientos funcionales | `docs/analysis/TRAZABILIDAD.md` |
| 9 | 2026-11-09 | Corrección de los hallazgos de la matriz de trazabilidad | `docs/sdd/ETS-SafeRoute.md`, `docs/sdd/SDD-SafeRoute.md`, `docs/prd/PRD-SafeRoute.md`, `docs/analysis/TRAZABILIDAD.md` |
| 10 | 2026-11-09 | Estructura base del proyecto (backend, android, infrastructure, docs) y TREE.md | `TREE.md`, `backend/`, `android/`, `infrastructure/`, `testing/`, `docs/README.md`, `.gitignore`, `.editorconfig`, `docs/sdd/SDD-SafeRoute.md`, `docs/sdd/ETS-SafeRoute.md`, `docs/analysis/TRAZABILIDAD.md` |
| 11 | 2026-11-09 | Bootstrap del backend (perfiles, Dockerfile, docker-compose, salud y actuator) | `backend/`, `infrastructure/`, `android/app/build.gradle`, `TREE.md`, `docs/sdd/SDD-SafeRoute.md`, `docs/sdd/ETS-SafeRoute.md`, `docs/analysis/TRAZABILIDAD.md` |
| 12 | 2026-11-09 | Migraciones Flyway del esquema de base de datos | `backend/saferoute-infrastructure/src/main/resources/db/migration/`, `FlywayMigrationsTest.java`, `backend/saferoute-infrastructure/pom.xml`, `docs/sdd/ETS-SafeRoute.md`, `docs/sdd/SDD-SafeRoute.md`, `docs/analysis/TRAZABILIDAD.md`, `TREE.md` |
| 13 | 2026-11-09 | Modelo de dominio (DDD) | `backend/saferoute-domain/`, `backend/saferoute-architecture-tests/`, `docs/sdd/SDD-SafeRoute.md`, `docs/analysis/TRAZABILIDAD.md`, `TREE.md` |
| 14 | 2026-11-09 | AccountService: cuenta y autenticación (RF-001 a RF-006) | `backend/saferoute-application/`, `backend/saferoute-infrastructure/`, `backend/saferoute-api/src/main/resources/`, `infrastructure/local/docker-compose.yml`, `docs/sdd/SDD-SafeRoute.md`, `docs/sdd/ETS-SafeRoute.md`, `docs/analysis/TRAZABILIDAD.md`, `TREE.md` |
| 15 | 2026-11-09 | FamilyService: grupo familiar y menores (RF-010 a RF-014) | `backend/saferoute-application/`, `backend/saferoute-infrastructure/`, `backend/saferoute-api/`, `backend/pom.xml`, `docs/sdd/SDD-SafeRoute.md`, `docs/sdd/ETS-SafeRoute.md`, `docs/analysis/TRAZABILIDAD.md`, `TREE.md` |
| 16 | 2026-11-09 | ChildService: menores, código de vinculación, QR y dispositivo único | `backend/saferoute-application/`, `backend/saferoute-infrastructure/`, `backend/saferoute-api/`, `backend/pom.xml`, `docs/sdd/SDD-SafeRoute.md`, `docs/sdd/ETS-SafeRoute.md`, `docs/analysis/TRAZABILIDAD.md`, `TREE.md` |
| 17 | 2026-11-11 | DestinationService: destinos, ventanas, recurrencias, zonas horarias, límite, sincronización y OpenAPI | `backend/saferoute-domain/` (`UuidV7`), `backend/saferoute-application/`, `backend/saferoute-infrastructure/`, `backend/saferoute-api/`, `docs/api/openapi.yaml`, `docs/sdd/SDD-SafeRoute.md`, `docs/sdd/ETS-SafeRoute.md`, `docs/analysis/TRAZABILIDAD.md`, `docs/README.md`, `TREE.md` |
| 18 | 2026-11-11 | SafetyEventService: llegada, salida, reingreso y no llegada con WatchSessionStateMachine | `backend/saferoute-application/`, `backend/saferoute-infrastructure/`, `backend/saferoute-api/`, `backend/saferoute-worker/`, `backend/pom.xml`, `docs/api/openapi.yaml`, `docs/sdd/SDD-SafeRoute.md`, `docs/sdd/ETS-SafeRoute.md`, `docs/analysis/TRAZABILIDAD.md`, `TREE.md` |
| 19 | 2026-11-11 | NotificationService: alertas a tutores y FCM (RF-038 a RF-042) | `backend/saferoute-domain/`, `backend/saferoute-application/`, `backend/saferoute-infrastructure/`, `backend/saferoute-api/`, `backend/saferoute-worker/`, `android/app/`, `docs/api/openapi.yaml`, `docs/sdd/SDD-SafeRoute.md`, `docs/sdd/ETS-SafeRoute.md`, `docs/analysis/TRAZABILIDAD.md`, `TREE.md` |
| 20 | 2026-11-11 | Historial, panel y estadísticas (RF-043, RF-051, RF-052 y RF-055 nuevo) | `backend/saferoute-application/`, `backend/saferoute-infrastructure/`, `backend/saferoute-api/`, `android/app/`, `docs/api/openapi.yaml`, `docs/prd/PRD-SafeRoute.md`, `docs/sdd/SDD-SafeRoute.md`, `docs/sdd/ETS-SafeRoute.md`, `docs/analysis/TRAZABILIDAD.md`, `TREE.md` |
| 21 | 2026-11-11 | Prueba de la app Android en el emulador de Android Studio | `android/app/build.gradle`, `android/app/src/main/res/layout/fragment_dashboard.xml`, `android/app/src/main/java/mx/saferoute/app/feature/dashboard/ui/DashboardFragment.java`, `docs/sdd/SDD-SafeRoute.md` |
| 22 | 2026-11-14 | Análisis de requerimientos faltantes y fase 1 del modo tutor de punta a punta | `backend/saferoute-application/`, `backend/saferoute-infrastructure/`, `backend/saferoute-api/`, `android/`, `docs/api/openapi.yaml`, `docs/sdd/SDD-SafeRoute.md`, `docs/sdd/ETS-SafeRoute.md`, `docs/analysis/TRAZABILIDAD.md`, `TREE.md` |
| 23 | 2026-11-23 | Validación QA de RF-001 a RF-046: plan, estrategia, matriz, pruebas E2E y reporte | `docs/qa/`, `backend/saferoute-api/pom.xml`, `backend/saferoute-api/src/test/java/mx/saferoute/api/e2e/`, `android/app/build.gradle`, `android/gradle/libs.versions.toml`, `android/app/src/sharedTest/`, `android/app/src/androidTest/`, `docs/README.md`, `docs/sdd/ETS-SafeRoute.md`, `docs/analysis/TRAZABILIDAD.md`, `TREE.md` |
| 24 | 2026-11-23 | Preparación para producción: RF-017, RF-018 y RF-044, auditoría y endurecimiento | `backend/saferoute-application/`, `backend/saferoute-infrastructure/`, `backend/saferoute-api/`, `backend/saferoute-worker/`, `android/app/`, `docs/api/openapi.yaml`, `docs/analysis/REPORTE-TECNICO-PRODUCCION.md`, `docs/analysis/TRAZABILIDAD.md`, `docs/qa/MATRIZ-TRAZABILIDAD-QA.md`, `docs/qa/REPORTE-E2E.md`, `docs/sdd/SDD-SafeRoute.md`, `docs/sdd/ETS-SafeRoute.md`, `docs/README.md`, `TREE.md` |
| 25 | 2026-11-24 | App Android completa: Navigation Component, Eventos, Google, enlaces del correo, invitaciones y geocercas del modo menor | `android/app/`, `backend/saferoute-api/src/main/java/mx/saferoute/api/controller/dto/`, `docs/api/openapi.yaml`, `docs/sdd/SDD-SafeRoute.md`, `docs/sdd/ETS-SafeRoute.md`, `docs/analysis/TRAZABILIDAD.md`, `TREE.md` |
| 26 | 2026-11-24 | Release 1.0.0 instalable: firma, versionado, R8, APK y AAB, matriz Android 14–17 y documentos de entrega | `android/app/build.gradle`, `android/app/proguard-rules.pro`, `android/gradle.properties`, `android/keystore.properties.example`, `android/app/src/main/java/mx/saferoute/app/MainActivity.java`, `android/app/src/test/`, `android/app/src/androidTest/`, `.gitignore`, `CHANGELOG.md`, `docs/release/`, `docs/sdd/SDD-SafeRoute.md`, `docs/README.md`, `TREE.md` |
| 27 | 2026-11-24 | Ejecución de la app en el emulador local y ruta del APK | — (sin cambios de código; corrección de tamaños en `CHANGELOG.md` y `docs/release/`) |
| 28 | 2026-12-14 | README del proyecto actualizado al avance real | `README.md` |
| 29 | 2026-12-14 | Borrador de CLAUDE.md con fuentes de verdad, convenciones y flujo de tickets | `CLAUDE.md` |
| 30 | 2026-12-21 | README alineado a la plantilla del curso, con autor, stack real y enlaces a docs/ | `README.md`, `docs/ai/prompts-history.md`, `docs/ai/generation-logs.md` |
| 31 | 2026-12-21 | Auditoría de los DER y del contrato: diagrama entidad-relación único y ejemplos OpenAPI validados | `docs/sdd/ETS-SafeRoute.md`, `docs/sdd/SDD-SafeRoute.md`, `docs/analysis/TRAZABILIDAD.md`, `TREE.md`, `backend/saferoute-api/` (`AuthController`, `OpenApiConfiguration`, `OpenApiExamples`, `application.yml`, `openapi/examples.json`, `OpenApiExamplesTest`) |
| 32 | 2026-12-21 | Validación con JDK y Docker, y atención de los pendientes de la auditoría que no cambian el comportamiento | `backend/` (`PairingCode`, `Child`, `ChildService`, `PairingCodeEntity`, `JpaChildRepository`, DTO con `@Schema`, `ResponseSchemaRequirements`, `OpenApiConfiguration`, pruebas), `docs/api/openapi.yaml`, `docs/sdd/ETS-SafeRoute.md`, `docs/analysis/TRAZABILIDAD.md`, `TREE.md` |
| 33 | 2026-12-21 | Tres tickets accionables del MVP sobre brechas reales: retención de 30 días, RF-035 y editor de destino sobre mapa | `docs/tickets/` (README, T-001, T-002, T-003), `docs/README.md`, `docs/analysis/TRAZABILIDAD.md`, `docs/qa/MATRIZ-TRAZABILIDAD-QA.md`, `TREE.md` |
| 34 | 2026-12-21 | Simulador de eventos de geocerca contra el API local: cola sin conexión, reintentos, validación de ventana e histéresis | `infrastructure/local/scenarios/` (`simulate_geofence.py`, `test_simulate_geofence.py`, `README.md`), `.gitignore`, `CLAUDE.md`, `docs/sdd/SDD-SafeRoute.md`, `docs/analysis/TRAZABILIDAD.md`, `TREE.md` |
| 35 | 2026-12-21 | Instalación de la app en un teléfono físico (S26) para pruebas reales, con el backend local publicado por un túnel HTTPS | Fuera del repositorio; `docs/ai/prompts-history.md`, `docs/ai/generation-logs.md` |
| 36 | 2026-12-21 | Cuenta de tutor, menor, destino en el lugar de prueba y código de vinculación para el S26 | Fuera del repositorio; `docs/ai/prompts-history.md`, `docs/ai/generation-logs.md` |

---

## 1. Estructura de carpetas de documentación

- **Fecha:** 2026-10-20
- **Descripción:** Creación de los directorios de documentación del proyecto, sin contenido.
- **Archivos afectados:** `docs/`, `docs/prd/`, `docs/sdd/`, `docs/ai/`

```text
Crea dentro del proyecto las carpetas /docs, /docs/prd, /docs/sdd y /docs/ai. No generes contenido aún, solo la estructura de directorios.
```

## 2. Generación del PRD

- **Fecha:** 2026-10-20
- **Descripción:** Product Requirements Document v0.1: visión, objetivos, alcance, funcionalidades, casos de uso, requerimientos funcionales y no funcionales, criterios de aceptación, métricas y riesgos.
- **Archivos afectados:** `docs/prd/PRD-SafeRoute.md`

```text
Genera el archivo /docs/prd/PRD-SafeRoute.md con un PRD completo que incluya: visión del producto, objetivos, alcance, funcionalidades detalladas, casos de uso, requerimientos funcionales, requerimientos no funcionales, criterios de aceptación, métricas de éxito y riesgos del proyecto. Usa lenguaje técnico claro y estructura profesional.
```

## 3. Generación del SDD

- **Fecha:** 2026-10-20
- **Descripción:** Software Design Document v0.1: arquitectura, componentes, backend, app móvil, modelo de datos, APIs, flujo de validación de llegada, verificación cada 20 minutos, notificaciones, decisiones técnicas, dependencias y estándares (stack inicial React Native, .NET y Azure).
- **Archivos afectados:** `docs/sdd/SDD-SafeRoute.md`

```text
Genera el archivo /docs/sdd/SDD-SafeRoute.md con un SDD completo que incluya: arquitectura general del sistema, diagramas de componentes, diseño del backend, diseño del frontend móvil, modelo de datos, APIs y endpoints, flujo de validación de llegada, flujo de verificación cada 20 minutos, manejo de notificaciones, decisiones técnicas, dependencias y estándares de desarrollo. Usa formato técnico profesional.
```

## 4. Cambio de arquitectura a Java y componentes sin licencia

- **Fecha:** 2026-10-20
- **Descripción:** Rediseño del SDD a v0.2 con Android nativo en Java, Spring Boot, PostgreSQL, db-scheduler, FCM y OpenStreetMap autoalojado; se agregan el análisis de licenciamiento y la guía de ejecución local. El PRD pasa a v0.2: MVP solo Android, sin inicio de sesión con Apple, RF-044 y requerimientos de licenciamiento y ejecución local.
- **Archivos afectados:** `docs/sdd/SDD-SafeRoute.md`, `docs/prd/PRD-SafeRoute.md`

```text
La arquitectura general debe ser con Java y servicios gratuitos sin licencia para poder llevar acabo su ejecución tanto en frontend movil, backend, base de datos, notificaciones, mapas, realiza estas modificaciones en la documentación y el analisis para realizar la ejecución sin problemas de licenciamiento al momento de ser ejecutados y poder llevar a pruebas en un ambiente local.  continua usando un formato técnico profesional
```

## 5. Creación de este historial de prompts

- **Fecha:** 2026-10-20
- **Descripción:** Creación de este archivo con los prompts anteriores. Se establece que se actualiza con cada prompt nuevo.
- **Archivos afectados:** `docs/ai/prompts-history.md`

```text
Crea el archivo /docs/ai/prompts-history.md y registra los prompts utilizados hasta ahora, incluyendo fecha, descripción y el prompt exacto. Este archivo debe actualizarse cada vez que se ejecute un nuevo prompt.
```

## 6. Creación del registro de logs de generación

- **Fecha:** 2026-10-20
- **Descripción:** Creación de `generation-logs.md` con el formato de registro (fecha, archivo generado, tiempo de ejecución, observaciones) y las ejecuciones 1 a 6.
- **Archivos afectados:** `docs/ai/generation-logs.md`, `docs/ai/prompts-history.md`

```text
Crea el archivo /docs/ai/generation-logs.md y agrega una sección para registrar logs de cada ejecución, incluyendo: fecha, archivo generado, tiempo de ejecución y observaciones.
```

## 7. Especificación técnica y validación contra PRD/SDD

- **Fecha:** 2026-10-22
- **Descripción:** Generación de la Especificación Técnica del Sistema (ETS): SRS con RF en MoSCoW, RNF de batería, seguridad de menores, latencia WebSocket y pérdida de red, algoritmo Haversine en Java; diagrama C4 de contenedores; Foreground Service y WorkManager; contratos OpenAPI y protocolo WebSocket; DDL y entidades JPA; matriz de QA y plan de aseguramiento. Antes de generar se consultó al usuario por las contradicciones con la documentación validada (Node.js/MongoDB frente a Java/PostgreSQL; WebSocket y Foreground Service); se eligió alinear todo al SDD y agregar WebSocket solo para la app del tutor. PRD y SDD pasan a v0.3.
- **Archivos afectados:** `docs/sdd/ETS-SafeRoute.md`, `docs/sdd/SDD-SafeRoute.md`, `docs/prd/PRD-SafeRoute.md`

```text
Genera un documento técnico formal, estructurado en Markdown profesional, que contenga las siguientes secciones completas y detalladas:

1. ESPECIFICACIÓN DE REQUISITOS DE SOFTWARE (SRS)
   - Tabla de Requisitos Funcionales (RF-01 a RF-XX) con ID, Nombre, Descripción, Prioridad (MoSCoW) y Criterio de Aceptación.
   - Requisitos No Funcionales (RNF): Rendimiento de batería, seguridad de datos (menores de edad), latencia de WebSockets y tolerancia a pérdida de red móvil.
   - Definición formal del algoritmo de cálculo de geocercas (especificar la fórmula matemática de Haversine y su implementación en código backend para calcular distancias entre coordenadas).

2. ARQUITECTURA DEL SISTEMA Y DISEÑO DE INFRAESTRUCTURA GRATUITA
   - Diagrama de componentes textual (estilo C4 Model - Nivel Contenedores) que ilustre la relación entre: App Padre (Android), App Hijo (Android), Backend API (Node.js/Express), Servidor WebSocket, Base de Datos (MongoDB Atlas Free M0) y Servicio de Notificaciones (Firebase Cloud Messaging - Plan Gratuito).
   - Manejo de persistencia y tareas en background en Android (explicación técnica de la implementación de Foreground Service y WorkManager para el tracking cada 20 min sin que el sistema operativo elimine el proceso).

3. ESPECIFICACIÓN DE INTERFACES Y CONTRATOS (APIs & WEBSOCKETS)
   - Contratos RESTful en formato OpenAPI/JSON con ejemplos completos de Request y Response para:
     * POST /api/v1/auth/register y login (padre e hijo).
     * POST /api/v1/destinations (creación de geovalla con radio).
     * GET /api/v1/locations/history/:childId (historial de rutas).
   - Protocolo de WebSockets:
     * Especificación de eventos entrantes y salientes (ej. `location:ping`, `geofence:status`, `alert:movement_detected`).
     * Estructura exacta de los JSON payloads.

4. MODELO DE DATOS DETALLADO (MONGODB / MONGOOSE SCHEMAS)
   - Código completo de esquemas en Mongoose para:
     * User (roles: TUTOR, CHILD).
     * Destination (con índice geoespacial `2dsphere`).
     * LocationLog (historial con TTL index para purgar datos automáticamente y no sobrepasar el límite de 512 MB del tier gratuito de MongoDB Atlas).
     * Alert (registro de eventos de llegada y de movimiento indebido).

5. CASOS DE PRUEBA CRÍTICOS Y PLAN DE ASEGURAMIENTO (QA)
   - Matriz de Casos de Prueba (ID, Precondición, Pasos, Resultado Esperado) cubriendo:
     * Precisión GPS fluctuante o baja precisión (evitar falsos positivos de movimiento).
     * Pérdida y recuperación de señal celular en el trayecto.
     * Activación y desactivación del ciclo de 20 minutos.


    Valida los doucmentos ya documentados que son el PRD-SafeRoute.md y SDD-SafeRoute.md que todo la documentación este relacionada con lo ya documentado y validado.
```

## 8. Matriz de trazabilidad

- **Fecha:** 2026-11-06
- **Descripción:** Lectura completa del PRD v0.3, el SDD v0.3 y la ETS v1.0, y generación de la matriz de trazabilidad de los 51 RF hacia casos de uso, entidades, endpoints, componentes Android y pruebas, con resumen de cobertura y 12 hallazgos. Sin código.
- **Archivos afectados:** `docs/analysis/TRAZABILIDAD.md`

```text
Lee completamente:

docs/prd/PRD-SafeRoute.md
docs/sdd/SDD-SafeRoute.md
docs/sdd/ETS-SafeRoute.md

Genera:

docs/analysis/TRAZABILIDAD.md

Incluye:

- RF → Caso de Uso
- RF → Entidades
- RF → Endpoints
- RF → Android
- RF → Tests

No generar código.

 Entraga este documento de forma profesional
```

## 9. Corrección de los hallazgos de la matriz de trazabilidad

- **Fecha:** 2026-11-09
- **Descripción:** Aplicación de los 12 hallazgos (H-01 a H-12), empezando por los casos de prueba de los RF Must: 54 casos nuevos en la ETS, casos de uso CU-10 a CU-19 en el PRD, tabla `account_token`, tareas `data-erasure` y `data-export`, retención de respaldos, retención de eventos a 30 días con agregado anónimo, endpoint de reportes de fallos y componentes y pantallas faltantes en el SDD. Matriz actualizada a v1.1 con los hallazgos cerrados.
- **Archivos afectados:** `docs/sdd/ETS-SafeRoute.md`, `docs/sdd/SDD-SafeRoute.md`, `docs/prd/PRD-SafeRoute.md`, `docs/analysis/TRAZABILIDAD.md`

```text
aplica las as correcciones de los hallazgos, empezando por los casos de prueba que faltan para los requerimientos Must.
```

## 10. Estructura base del proyecto

- **Fecha:** 2026-11-09
- **Descripción:** Creación de la estructura del proyecto según el SDD: backend Maven multimódulo (seis módulos), app Android con un módulo `app` y paquetes `core`, `shared` y `feature`, carpeta `infrastructure/` con el ambiente local y plantillas, y `TREE.md`. Solo carpetas y archivos base, sin lógica. Versiones consultadas en los repositorios oficiales; el backend se compiló con éxito. SDD a v0.4.1 y ETS a v1.1.1 por ajustes de rutas y de JUnit.
- **Archivos afectados:** `TREE.md`, `backend/`, `android/`, `infrastructure/`, `testing/`, `docs/README.md`, `.gitignore`, `.editorconfig`, `docs/sdd/SDD-SafeRoute.md`, `docs/sdd/ETS-SafeRoute.md`, `docs/analysis/TRAZABILIDAD.md`

```text
Actúa como Arquitecto Senior.

Lee completamente:

docs/prd/PRD-SafeRoute.md
docs/sdd/SDD-SafeRoute.md
docs/sdd/ETS-SafeRoute.md

Genera una estructura de proyecto completa para SafeRoute siguiendo exactamente la arquitectura definida.

Crear:

backend/
android/
infrastructure/
docs/

backend:
- saferoute-domain
- saferoute-application
- saferoute-infrastructure
- saferoute-api
- saferoute-worker

android:
- app
- core
- shared
- feature

Genera únicamente carpetas y archivos base.

No implementar lógica.

Crear TREE.md mostrando la estructura.
```

## 11. Bootstrap del backend

- **Fecha:** 2026-11-09
- **Descripción:** Bootstrap técnico sin negocio: configuración base y perfiles `dev`, `qa`, `uat` y `prod` (nombres elegidos por el usuario frente a los del estándar de Ryndem), `Dockerfile` multietapa, `docker-compose.yml` con *healthchecks*, sondas de Actuator, seguridad mínima, migración de la tabla de db-scheduler y prueba de arranque con Testcontainers. Validado con `mvn verify` y levantando PostgreSQL, API y Worker en Docker. SDD a v0.5.
- **Archivos afectados:** `backend/`, `infrastructure/`, `android/app/build.gradle`, `TREE.md`, `docs/sdd/SDD-SafeRoute.md`, `docs/sdd/ETS-SafeRoute.md`, `docs/analysis/TRAZABILIDAD.md`

```text
Implementa el bootstrap de backend.

Tecnologías:

Java 25
Spring Boot 4
PostgreSQL
Flyway

Generar:

pom.xml

application.yml

profiles:

dev
qa
uat
prod

Dockerfile

docker-compose.yml

HealthCheck

Spring Actuator

No generar negocio.
```

## 12. Migraciones Flyway del esquema de base de datos

- **Fecha:** 2026-11-09
- **Descripción:** Análisis de DBA y generación de las migraciones `V1__initial_schema.sql`, `V2__indexes.sql`, `V3__constraints.sql`, `V4__audit.sql` y `R__cat_event_type.sql` para el esquema completo del SDD (29 tablas: las nueve entidades de dominio y sus tablas de apoyo), con UUID v7, índices, claves foráneas, restricciones y auditoría. Prueba de integración `FlywayMigrationsTest` contra PostgreSQL 18.6. La ETS deja de duplicar el DDL y corrige `DestinationEntity` para desactivar horarios en lugar de borrarlos.
- **Archivos afectados:** `backend/saferoute-infrastructure/src/main/resources/db/migration/`, `FlywayMigrationsTest.java`, `backend/saferoute-infrastructure/pom.xml`, `docs/sdd/ETS-SafeRoute.md`, `docs/sdd/SDD-SafeRoute.md`, `docs/analysis/TRAZABILIDAD.md`, `TREE.md`

```text
Actua como un DBA y realiza el análisis para generar la BD correspondiente a la documentación del proyecto considerando lo siguiente: Genera todas las migraciones Flyway.

Entidades:

Guardian
FamilyGroup
Child
Device
Destination
DestinationSchedule
WatchSession
SafetyEvent
Notification

Usar:

UUIDv7

Índices

Foreign Keys

Constraints

Generar:

V1__initial_schema.sql

V2__indexes.sql

V3__constraints.sql

V4__audit.sql
```

## 13. Modelo de dominio

- **Fecha:** 2026-11-09
- **Descripción:** Implementación del modelo de dominio en `saferoute-domain` con DDD, SOLID y Clean Architecture: 9 agregados con identificadores tipados, objetos de valor, entidades internas y 36 eventos de dominio; 6 servicios de dominio; catálogo de errores y `Result`. Sin controladores REST. 92 pruebas unitarias, umbral de cobertura con JaCoCo y reglas de arquitectura con ArchUnit.
- **Archivos afectados:** `backend/saferoute-domain/`, `backend/saferoute-architecture-tests/`, `docs/sdd/SDD-SafeRoute.md`, `docs/analysis/TRAZABILIDAD.md`, `TREE.md`

```text
Implementa el modelo de dominio completo.

Generar:

Entities
ValueObjects
Aggregates
DomainEvents
DomainServices

Aplicar:

DDD
SOLID
Clean Architecture

No generar REST Controllers.
```

## 14. AccountService: cuenta y autenticación

- **Fecha:** 2026-11-09
- **Descripción:** Validación de RF-001 a RF-006 contra el PRD, el SDD y la ETS, e implementación de `AccountService` (registro, inicio de sesión con contraseña y con Google, verificación de correo, recuperación de contraseña, rotación de tokens de refresco y eliminación de cuenta con reautenticación). Adaptadores: JPA, Argon2id, JWT ES256 con Nimbus, verificación del ID token de Google y correo SMTP. Migración `V5`. 57 pruebas nuevas etiquetadas con su RF, incluida una de integración con PostgreSQL 18.6.
- **Archivos afectados:** `backend/saferoute-application/`, `backend/saferoute-infrastructure/`, `backend/saferoute-api/src/main/resources/`, `infrastructure/local/docker-compose.yml`, `docs/sdd/SDD-SafeRoute.md`, `docs/sdd/ETS-SafeRoute.md`, `docs/analysis/TRAZABILIDAD.md`, `TREE.md`

```text
Lee completamente para la validación de los RF existentes en la documentación:

docs/prd/PRD-SafeRoute.md
docs/sdd/SDD-SafeRoute.md
docs/sdd/ETS-SafeRoute.md

Implementa AccountService.

RF001
RF002
RF003
RF004
RF005
RF006

Generar:

JWT

Argon2

Google Login

Password Reset

Email Verification

Tests completos.
```

## 15. FamilyService: grupo familiar y menores

- **Fecha:** 2026-11-09
- **Descripción:** Implementación de `FamilyService` para RF-010 a RF-014: grupos del tutor, invitaciones por enlace de 7 días, revocación de tutores secundarios y alta, consulta, edición y baja de menores. API REST con DTO de petición y respuesta, validación de JWT y errores problem+json; repositorios JPA de menores, revocación del dispositivo y programación de `data-erasure` en la misma transacción. 53 pruebas nuevas etiquetadas con su RF.
- **Archivos afectados:** `backend/saferoute-application/`, `backend/saferoute-infrastructure/`, `backend/saferoute-api/`, `backend/pom.xml`, `docs/sdd/SDD-SafeRoute.md`, `docs/sdd/ETS-SafeRoute.md`, `docs/analysis/TRAZABILIDAD.md`, `TREE.md`

```text
Implementa FamilyService.

RF010
RF011
RF012
RF013
RF014

Generar:

REST API

DTOs

Repositories

Tests
```

## 16. ChildService: menores, código de vinculación, QR y dispositivo único

- **Fecha:** 2026-11-09
- **Descripción:** Implementación de `ChildService`: alta, edición y baja de menores (separadas de `FamilyService`), código de vinculación de 6 dígitos válido 15 minutos con QR en PNG, canje público desde el dispositivo del menor con límite de intentos, un solo dispositivo activo por menor y desvinculación. Migración `V6` para la unicidad del hash entre códigos canjeables. 35 pruebas nuevas etiquetadas con su RF.
- **Archivos afectados:** `backend/saferoute-application/`, `backend/saferoute-infrastructure/`, `backend/saferoute-api/`, `backend/pom.xml`, `docs/sdd/SDD-SafeRoute.md`, `docs/sdd/ETS-SafeRoute.md`, `docs/analysis/TRAZABILIDAD.md`, `TREE.md`

```text
Implementa ChildService.

Alta menor

Editar menor

Eliminar menor

Crear código vinculación

Generar QR

Control dispositivo único
```

## 17. DestinationService: destinos, ventanas, recurrencias, zonas horarias, límite, sincronización y OpenAPI

- **Fecha:** 2026-11-11
- **Descripción:** Implementación de `DestinationService`: CRUD de destinos con pausa y reanudación, ventanas de vigilancia con hora esperada, recurrencia única o semanal, zonas horarias IANA con la próxima ventana en UTC, límite de 10 destinos activos por menor y sincronización destino–dispositivo (`GET /device/geofences` y latido con la versión aplicada, en `DeviceService`). Migración `V7` con la versión de configuración por menor. Documento OpenAPI 3.1 generado desde el código en `docs/api/openapi.yaml`, verificado por una prueba. 41 pruebas nuevas etiquetadas con su RF.
- **Archivos afectados:** `backend/saferoute-domain/` (`UuidV7`), `backend/saferoute-application/`, `backend/saferoute-infrastructure/`, `backend/saferoute-api/`, `docs/api/openapi.yaml`, `docs/sdd/SDD-SafeRoute.md`, `docs/sdd/ETS-SafeRoute.md`, `docs/analysis/TRAZABILIDAD.md`, `docs/README.md`, `TREE.md`

```text
Implementa DestinationService.

CRUD destinos

Ventanas vigilancia

Recurrencias

Timezones

Límite 10 destinos

Sincronización destino-dispositivo

Generar OpenAPI.
```

## 18. SafetyEventService: llegada, salida, reingreso y no llegada

- **Fecha:** 2026-11-11
- **Descripción:** Implementación de `SafetyEventService` (llegada, salida, reingreso y no llegada) sobre `WatchSessionStateMachine`, con `WatchSessionService` para materializar, abrir, cerrar y cancelar sesiones, `POST /device/events` y las tareas del Worker (`window-opened`, `arrival-deadline`, `window-closed`, `session-materializer`). Se configuró db-scheduler a mano en el Worker, porque el starter no crea el `Scheduler` con Spring Boot 4. 49 pruebas nuevas etiquetadas con su RF.
- **Archivos afectados:** `backend/saferoute-application/`, `backend/saferoute-infrastructure/`, `backend/saferoute-api/`, `backend/saferoute-worker/`, `backend/pom.xml`, `docs/api/openapi.yaml`, `docs/sdd/SDD-SafeRoute.md`, `docs/sdd/ETS-SafeRoute.md`, `docs/analysis/TRAZABILIDAD.md`, `TREE.md`

```text
Implementa SafetyEventService.

Arrival

Departure

ReEntry

NoArrival

Utilizar:

WatchSessionStateMachine

Generar pruebas completas.
```

## 19. NotificationService: alertas a tutores y FCM

- **Fecha:** 2026-11-11
- **Descripción:** Implementación de `NotificationService` para transformar los eventos de `SafetyEventService` en alertas (RF-038 a RF-042, alcance confirmado por el usuario): notificación por tutor según preferencias, despacho a FCM con reintentos exponenciales, bandeja y tokens; alertas de permiso revocado, batería baja, sin conexión y reconexión; `NotificationController`, OpenAPI y tareas del Worker. En Android: `FirebaseMessagingService`, canales CRITICAL, WARNING e INFO (elegidos por el usuario en lugar de los del SDD), registro y renovación del token con reintentos y suscripción solo al topic `announcements` (sin topics para eventos, por decisión del usuario). El código Android se escribió sin compilar por falta de Android SDK. 49 pruebas nuevas en el backend y 5 clases de prueba en Android.
- **Archivos afectados:** `backend/saferoute-domain/`, `backend/saferoute-application/`, `backend/saferoute-infrastructure/`, `backend/saferoute-api/`, `backend/saferoute-worker/`, `android/app/`, `docs/api/openapi.yaml`, `docs/sdd/SDD-SafeRoute.md`, `docs/sdd/ETS-SafeRoute.md`, `docs/analysis/TRAZABILIDAD.md`, `TREE.md`

```text
Actúa como Arquitecto Senior Android + Backend.

Lee toda la documentación.

Implementa completamente RF039-RF042.

Objetivo:

Transformar eventos de SafetyEventService en alertas.

Implementar:

NotificationService

Tipos:

ArrivalNotification
DepartureNotification
ReEntryNotification
NoArrivalNotification
BatteryLowNotification
ConnectivityLostNotification

Backend:

NotificationAggregate
NotificationRepository
NotificationController

Android:

FirebaseMessagingService

Configurar:

Firebase Cloud Messaging

Implementar:

token registration
token refresh
topic subscriptions
retry mechanism

Crear notification channels:

CRITICAL
WARNING
INFO

Generar OpenAPI.

Generar:

Unit Tests
Integration Tests
Contract Tests

Cobertura mínima: 80%
```

## 20. Historial, panel y estadísticas

- **Fecha:** 2026-11-11
- **Descripción:** Validación de los RF del panel y el historial: RF-043 a RF-045 son estado del dispositivo, verificación periódica y tiempo real; el historial es RF-052 (con RF-051) y el panel no tenía RF. Con las respuestas del usuario se implementaron RF-052 y RF-043 y se agregó RF-055 (resumen y estadísticas del grupo) al PRD v0.5, con estadísticas limitadas a la retención de 30 días. Backend: `HistoryService` y `DashboardService` con consultas nativas sobre el índice del historial, filtros, orden, paginación por cursor, panel por menor y estadísticas por día, semana o mes; `HistoryController`, `DashboardController`, DTO, mapeadores y OpenAPI. Android: `DashboardFragment` e `HistoryFragment` en `MainActivity` (en lugar de dos actividades, por decisión del usuario), view models, repositorios con Retrofit y caché en Room, escritos sin compilar. 26 pruebas nuevas en el backend y 40 en Android.
- **Archivos afectados:** `backend/saferoute-application/`, `backend/saferoute-infrastructure/`, `backend/saferoute-api/`, `android/app/`, `docs/api/openapi.yaml`, `docs/prd/PRD-SafeRoute.md`, `docs/sdd/SDD-SafeRoute.md`, `docs/sdd/ETS-SafeRoute.md`, `docs/analysis/TRAZABILIDAD.md`, `TREE.md`

```text
Actúa como Senior Full Stack Engineer.

Valida que RF son los que trabajan sobre el dashboard e historial ( RF043-RF045) e implementalos

Crear:

DashboardService
HistoryService

Generar:

DashboardController
HistoryController

Funcionalidades:

Consultar historial

Filtros:

fecha
menor
evento
destino

Dashboard:

Eventos hoy
Llegadas
Salidas
NoArrival
ReEntry

Estadísticas:

Por día
Por semana
Por mes

Backend:

Queries optimizadas
Paginación
Ordenamiento

Android:

DashboardActivity
HistoryActivity

Persistencia:

Room
API REST

Generar:

DTOs
Mappers
OpenAPI

Tests completos.
```

## 21. Prueba de la app Android en el emulador

- **Fecha:** 2026-11-11
- **Descripción:** Validación de la conexión con Android Studio desde WSL y primera compilación y prueba real de la app Android: compilación con Gradle 9.9, el JBR de Android Studio y el SDK de Windows (elegido por el usuario), 54 pruebas unitarias, instalación en el emulador `Medium_Phone_API_37.0` y revisión de las pantallas Inicio e Historial. Se corrigieron `compileSdk` (37) y el estado vacío de Inicio.
- **Archivos afectados:** `android/app/build.gradle`, `android/app/src/main/res/layout/fragment_dashboard.xml`, `android/app/src/main/java/mx/saferoute/app/feature/dashboard/ui/DashboardFragment.java`, `docs/sdd/SDD-SafeRoute.md`

```text
Valida si puedes conectarte con android estudio y realizar pruebas de la aplicación. si es posible realizamos una prueba para revisar las apps que se han generado.
```

## 22. Análisis de requerimientos faltantes y fase 1 del modo tutor

- **Fecha:** 2026-11-14
- **Descripción:** Análisis de lo implementado frente al PRD, el SDD y la ETS: el backend tenía 30 de los 67 endpoints de la §7 (sin `/auth` ni `/me`, aunque `AccountService` existía) y la app solo Inicio, Historial y notificaciones. Con las respuestas del usuario se desarrolló la fase 1 (modo tutor de punta a punta) y la cobertura se midió sobre todo el código de la app. Backend: API de cuenta, perfil, consentimientos, aviso de privacidad y preferencias. Android: sesión cifrada, renovación del token, inicio de sesión, registro, consentimiento, selector de grupo, menores con código QR, destinos, ajustes y grupo familiar. Cobertura de la app: 93 % de instrucciones. Se probó en el emulador contra el backend local.
- **Archivos afectados:** `backend/saferoute-application/`, `backend/saferoute-infrastructure/`, `backend/saferoute-api/`, `android/`, `docs/api/openapi.yaml`, `docs/sdd/SDD-SafeRoute.md`, `docs/sdd/ETS-SafeRoute.md`, `docs/analysis/TRAZABILIDAD.md`, `TREE.md`

```text
Actua como Senior Full Stack Engineer Android expert
Lee completamente:

docs/prd/PRD-SafeRoute.md
docs/sdd/SDD-SafeRoute.md
docs/sdd/ETS-SafeRoute.md

 y relaiza un analisis completo del app, valida que req faltan y realiza el desarrollo necesario para completar los requerimientos documentados, para realizar una prueba en android studio mino al 80$ de cobertura
```

## 23. Validación QA de RF-001 a RF-046

- **Fecha:** 2026-11-23
- **Descripción:** Validación completa como QA Lead. Documentos en `docs/qa/`: plan de pruebas, estrategia, matriz de RF-001 a RF-046 con resultado por requerimiento y reporte E2E. Pruebas nuevas: 13 escenarios E2E del API con RestAssured sobre HTTP real, PostgreSQL en Testcontainers y Mockito para correo y Google; 8 pruebas de interfaz con Espresso y Hilt en el emulador. Las fixtures de Android se comparten entre Robolectric y Espresso desde `src/sharedTest`. Resultado: 597 de 597 pruebas aprobadas; 19 RF validados, 18 validados en lo implementado y 5 no validables por no estar implementados.
- **Archivos afectados:** `docs/qa/`, `backend/saferoute-api/pom.xml`, `backend/saferoute-api/src/test/java/mx/saferoute/api/e2e/`, `android/app/build.gradle`, `android/gradle/libs.versions.toml`, `android/app/src/sharedTest/`, `android/app/src/androidTest/`, `docs/README.md`, `docs/sdd/ETS-SafeRoute.md`, `docs/analysis/TRAZABILIDAD.md`, `TREE.md`

```text
Actúa como QA Lead.

Genera validación completa SafeRoute.

Casos:

RF001-RF046

Validar:

Registro
Login
Recuperación contraseña
Grupo familiar
Menor
Dispositivos
Destinos
Watch Sessions
Eventos
Notificaciones
Dashboard
Configuraciones

Generar:

Test Plan

Test Strategy

Matriz trazabilidad.

Implementar:

JUnit
Mockito
Testcontainers
RestAssured
Espresso

Generar:

Reporte E2E completo.
```

## 24. Preparación para producción: RF-017, RF-018 y RF-044, auditoría y endurecimiento

- **Fecha:** 2026-11-23
- **Descripción:** Como Principal Engineer se confirmó que los tres RF Must no estaban implementados y se implementaron: el modo menor en Android (vinculación, asistente de permisos de cuatro pasos, aviso permanente, latido, respuesta a solicitudes de ubicación y registro del token FCM) y el ciclo de verificación cada 20 minutos en el servidor (`VerificationService`, tareas del Worker, `POST /device/locations`). La auditoría de fugas de memoria, ANR, deadlocks, N+1, conexiones a BD, concurrencia, OWASP Top 10, JWT y roles dejó 20 hallazgos (3 críticos, 4 altos, 6 medios corregidos). Se aplicaron caché, reintento, circuit breaker y límite de intentos. Resultado: 645 de 645 pruebas aprobadas. Reporte en `docs/analysis/REPORTE-TECNICO-PRODUCCION.md`.
- **Archivos afectados:** `backend/saferoute-application/`, `backend/saferoute-infrastructure/`, `backend/saferoute-api/`, `backend/saferoute-worker/`, `android/app/`, `docs/api/openapi.yaml`, `docs/analysis/REPORTE-TECNICO-PRODUCCION.md`, `docs/analysis/TRAZABILIDAD.md`, `docs/qa/MATRIZ-TRAZABILIDAD-QA.md`, `docs/qa/REPORTE-E2E.md`, `docs/sdd/SDD-SafeRoute.md`, `docs/sdd/ETS-SafeRoute.md`, `docs/README.md`, `TREE.md`

```text
Actúa como Principal Engineer.

Objetivo: Preparar SafeRoute para producción. Valida los Tres requerimientos Must no están implementados (RF-017, RF-018 y RF-044)  y aplicalos.

Analizar: 
Memory Leaks

ANR

Deadlocks

N+1 Queries

Conexiones a BD

Concurrencia

Optimizar:

GPS

Red

Batería

Aplicar:

Caching

Retry Pattern

Circuit Breaker

Rate Limiting

Auditar:

OWASP Top 10

JWT Security

Role Security

Responsabilidad:

entregar hallazgos
implementar correcciones

Generar reporte técnico.
```

## 25. App Android completa: Navigation Component, Eventos, Google, enlaces del correo, invitaciones y geocercas

- **Fecha:** 2026-11-24
- **Descripción:** Como Android Lead Engineer se compararon los endpoints del backend con los clientes Retrofit de la app y se conectaron los que faltaban: bandeja de avisos (`/me/notifications`, pantalla Eventos), inicio de sesión con Google, verificación de correo y nueva contraseña por enlace, renombrar el grupo, aceptar invitaciones, y geocercas con cola offline en el modo menor (`/device/geofences`, `/device/events`). La navegación pasó a Navigation Component con un grafo y deep links `saferoute://`. Se corrigieron tres defectos: el toque en la notificación push no abría la app, el latido marcaba como aplicadas geocercas nunca registradas, y en el OpenAPI los registros anidados `Item` colisionaban. Resultado: 203 pruebas JVM (92,0 % de cobertura), 12 de Espresso en el emulador, 468 del backend; APK debug y release (R8) compilan.
- **Archivos afectados:** `android/app/`, `backend/saferoute-api/src/main/java/mx/saferoute/api/controller/dto/`, `docs/api/openapi.yaml`, `docs/sdd/SDD-SafeRoute.md`, `docs/sdd/ETS-SafeRoute.md`, `docs/analysis/TRAZABILIDAD.md`, `TREE.md`

```text
Actúa como Android Lead Engineer.

Objetivo:

Conectar todos los servicios backend.

Implementar aplicación Android completa.

Generar:

Login
Registro
Dashboard
Destinos
Menores
Eventos
Historial
Configuración

Implementar:

Retrofit
Room
WorkManager
Firebase

Patrón:

MVVM

Navigation Component

Material Design 3

Generar:

Pantallas
ViewModels
Repositories
Mappers
Adapters

Aplicación compilable.

Resolver errores de compilación.
```

## 26. Release 1.0.0 instalable: firma, versionado, R8, APK y AAB, matriz Android 14–17

- **Fecha:** 2026-11-24
- **Descripción:** Como Android Release Manager se configuró:
  - Versionado SemVer con `versionCode` calculado (1.0.0 → 10000).
  - Firma con la llave de subida fuera del repositorio (`keystore.properties` o variables de la CI; llave de prueba en `%USERPROFILE%\.saferoute`).
  - R8 con `shrinkResources`.
  - URL por ambiente, con un bloqueo que impide un release con URL de ejemplo o HTTP.

  Se encontraron y corrigieron dos defectos que impedían distribuir:
  - R8 quitaba los campos de los DTO que Moshi usa por reflexión: las peticiones salían vacías.
  - El tutor nunca pedía `POST_NOTIFICATIONS`, así que en Android 13+ no veía avisos.

  Se retiraron MapLibre y ACRA, que no se usaban (APK de 55 MB a 4.9 MB).

  Verificación (el usuario eligió Robolectric más el emulador 17, sin instalar imágenes):
  - 206 pruebas JVM en SDK 34, 35 y 36.
  - 12 de Espresso y prueba de humo del release firmado contra el backend real en Android 17.
- **Archivos afectados:** `android/app/build.gradle`, `android/app/proguard-rules.pro`, `android/gradle.properties`, `android/keystore.properties.example`, `android/app/src/main/java/mx/saferoute/app/MainActivity.java`, `android/app/src/test/`, `android/app/src/androidTest/`, `.gitignore`, `CHANGELOG.md`, `docs/release/`, `docs/sdd/SDD-SafeRoute.md`, `docs/README.md`, `TREE.md`

```text
Actúa como Android Release Manager.

Objetivo:

Generar versión final instalable.

Configurar:

release build

versionado

signing config

keystore

Proguard

R8

Generar:

APK Release

Android App Bundle (AAB)

Verificar:

Android 14
Android 15
Android 16
Android 17

Eliminar:

logs innecesarios
debug code

Generar:

CHANGELOG.md
RELEASE_NOTES.md
DEPLOYMENT_GUIDE.md

Resultado: Proyecto listo para distribución.
```

## 27. Ejecución de la app en el emulador local y ruta del APK

- **Fecha:** 2026-11-24
- **Descripción:** Se levantaron PostgreSQL y Mailpit (Docker), el API local en el perfil `dev` y el emulador API 37. Se instaló el APK `localRelease` 1.0.0 firmado con la llave de prueba y se abrió en la pantalla de inicio de sesión. Los artefactos se copiaron a `%USERPROFILE%\.saferoute\dist\1.0.0`, porque la carpeta de compilación de Windows es temporal. Se corrigieron los tamaños publicados: APK 4.9 MB y AAB 5.4 MB en MB decimales.
- **Archivos afectados:** `CHANGELOG.md`, `docs/release/RELEASE_NOTES.md`, `docs/release/DEPLOYMENT_GUIDE.md`, `docs/sdd/SDD-SafeRoute.md`

```text
ejecuta la app en el emulador locar para validar funcionalidad, muestrame la ruta donde se genero el APK
```

## 28. README del proyecto actualizado al avance real

- **Fecha:** 2026-12-14
- **Descripción:** El README describía una arquitectura que no se construyó: Flutter o React Native, Node.js, Firebase o MongoDB y rastreo continuo. Se reescribió con:
  - Ficha del proyecto y funcionamiento del producto con sus principios de privacidad.
  - Estado por funcionalidad del PRD: 47 de 52 RF implementados y los pendientes.
  - Cifras de pruebas, arquitectura con diagrama, tecnologías reales y tablas del modelo de datos.
  - Estructura del repositorio, ejecución en local (base de datos, API, Worker y app), pruebas, release, seguridad y documentación.
- **Archivos afectados:** `README.md`

```text
validemos la información que necesita el documento Readme.md y ayudame a llenarlo conforme al avance del proyecto
```

## 29. Borrador de CLAUDE.md

- **Fecha:** 2026-12-14
- **Descripción:** Se creó `CLAUDE.md` con las cinco secciones pedidas, a partir del PRD v0.5, el SDD v0.18 (incluidos los estándares de §16), la ETS v1.13 y TRAZABILIDAD.
  - Se verificó contra el repositorio cada instrucción tomada del SDD.
  - Se marcaron como `[PENDIENTE DE CONFIRMAR]` las que no existen en el código:
    - Wrappers `mvnw` y `gradlew`, y flujos de Maestro.
    - Scripts `seed.sh` y escenarios automatizados.
    - Intervalos acortados en `dev`.
    - Uso de `testing/geo-test-vectors.json`.
    - Adopción de Ryndem, Checkstyle y StrictMode.
    - Sistema de tickets y formato de commit.
  - Se aclaró que el alcance del MVP en el PRD es más amplio que «1 tutor, 1 menor, 1 destino»; ese caso se dejó como flujo de referencia.
- **Archivos afectados:** `CLAUDE.md`

```text
Actúa como un ingeniero de software senior y arquitecto de sistemas. Voy a crear el archivo `CLAUDE.md` en la raíz del repositorio de SafeRoute (`darvysoriano/saferoute-app`).

Lee únicamente los documentos vigentes de `docs/` (PRD, SDD, especificación técnica, estándares de desarrollo y `docs/analysis/TRAZABILIDAD.md`) y NO uses información obsoleta del README anterior (ignora Flutter, React Native, Node/Express, Firestore o MongoDB).

Genera un borrador de `CLAUDE.md` en español que incluya estas secciones exactas:
1. **Resumen del producto y alcance MVP**: enfocado en un tutor, un menor, un destino (radio y ventana horaria) y alertas de llegada, salida y (si aplica) no llegada, respetando los principios de "eventos, no vigilancia" y "pocas alertas, pero confiables".
2. **Stack tecnológico oficial**: Android nativo en Java con vistas XML, backend en Spring Boot, base de datos PostgreSQL (incluyendo uso de PostgreSQL como cola de tareas y migraciones con Flyway), FCM y geocercas en dispositivo.
3. **Arquitectura y convenciones**: monolito modular con arquitectura hexagonal en backend, estructura de módulos Android, reglas de nomenclatura, manejo de errores y restricciones de licencias sin costo.
4. **Fuentes de verdad**: rutas exactas de documentación, modelo de datos único, contrato OpenAPI y matriz de trazabilidad; indica qué hacer si hay discrepancias entre archivos.
5. **Flujo de trabajo con tickets y pruebas**: cómo abordar cada ticket del MVP, cómo simular eventos de geocerca/ubicación para pruebas sin salir a la calle y qué tests unitarios/de integración ejecutar antes de dar una tarea por cerrada.

Sé directo, imperativo ("Usa...", "Evita...", "Verifica...") y evita párrafos largos de relleno. Si falta algún dato en los documentos, marca `[PENDIENTE DE CONFIRMAR]` en vez de inventarlo.
```

## 30. README alineado a la plantilla del curso

- **Fecha:** 2026-12-21
- **Descripción:** Se reorganizó `README.md` con las secciones de la plantilla del curso (la del README de `99ca772`): ficha del proyecto, descripción general (objetivo, características principales, funcionalidades y estado del avance), arquitectura del sistema (arquitectura general, flujo de datos y tecnologías) y modelo de datos, seguidas de estructura, ejecución local, pruebas, release, seguridad y documentación.
  - Autor corregido a «Darvy Josue Soriano».
  - Sin referencias a Flutter, React Native, Node/Express, Firestore ni MongoDB; los 6 bloques de código quedan cerrados (el JSON sin cerrar de la versión anterior ya no existe).
  - Stack real: Android nativo en Java 17 con vistas XML y ViewBinding, Spring Boot 4.1, PostgreSQL 18 con Flyway y cola db-scheduler, monolito modular hexagonal y FCM con mensajes de datos.
  - Nuevo flujo de datos según el SDD §8–9 y la ETS §1.4, y enlaces a todos los documentos vigentes de `docs/` (QA, matriz QA, OpenAPI, release) y a `CLAUDE.md`. Se verificó que cada enlace local existe.
  - Se quitó la afirmación de que `testing/` lo usan backend y app (discrepancia conocida de la ETS §1.4.5).
- **Archivos afectados:** `README.md`

```text
Actualiza README.md siguiendo la plantilla oficial del curso para SafeRoute (darvysoriano/saferoute-app), autor: Darvy Josue Soriano. Elimina toda referencia a Flutter, React Native, Node/Express, Firestore o MongoDB. Corrige el bloque de código sin cerrar, resume el stack real (Android nativo Java + XML, Spring Boot, PostgreSQL + Flyway, arquitectura hexagonal, FCM) y enlaza a los archivos vigentes en docs/.
```

## 31. Auditoría de los DER y consolidación del contrato OpenAPI

- **Fecha:** 2026-12-21
- **Descripción:** Se auditaron los DER del SDD §6.2 y de la ETS §4.6 frente al DDL de `V0_1` a `V8` y las 17 entidades JPA, y los fragmentos OpenAPI de la ETS §3 frente a los controladores y DTO.
  - **DER único** en la ETS §4.6. Tiene las 29 tablas con PK, FK, únicas y cardinalidades, y en punteado las referencias lógicas sin FK, como la cola `scheduled_tasks`. Se validó con el parser de Mermaid 11 y con un script que cruza las 44 FK y su nulabilidad. El SDD §6.2 ahora remite a ese diagrama.
  - **Discrepancias del modelo** D-01 a D-13 en la ETS §4.6.1. Se corrigieron la ETS §4.2 (cifras y migraciones V5 a V8) y la §4.3, que describía clases JPA inexistentes. Quedan pendientes:
    - Cuatro tablas sin uso: `safety_event_daily_stat`, `data_export`, `failed_task` y `audit_log`.
    - `pairing_code.created_by_guardian_id`, que siempre queda nulo.
  - **Contrato consolidado** en `docs/api/openapi.yaml`:
    - Ejemplos de 40 operaciones en `saferoute-api/src/main/resources/openapi/examples.json`, que `OpenApiExamples` agrega al documento.
    - `OpenApiExamplesTest`, una prueba unitaria que valida cada ejemplo contra su DTO, Bean Validation y el catálogo `Errors`.
    - Correcciones: el registro se publica con `201` (antes `200`) y las respuestas con `application/json` (antes `*/*`).
    - Discrepancias C-01 a C-13 en la ETS §3.8. Las §3.4 a §3.6 quedan marcadas como diseño pendiente.
  - **Versiones:** ETS v1.14, SDD v0.19, TRAZABILIDAD v1.13 (observaciones O-04 a O-08) y TREE v1.16.
- **Archivos afectados:** `docs/sdd/ETS-SafeRoute.md`, `docs/sdd/SDD-SafeRoute.md`, `docs/analysis/TRAZABILIDAD.md`, `TREE.md`, `backend/saferoute-api/src/main/java/mx/saferoute/api/controller/AuthController.java`, `backend/saferoute-api/src/main/java/mx/saferoute/api/openapi/OpenApiConfiguration.java`, `backend/saferoute-api/src/main/java/mx/saferoute/api/openapi/OpenApiExamples.java`, `backend/saferoute-api/src/main/resources/application.yml`, `backend/saferoute-api/src/main/resources/openapi/examples.json`, `backend/saferoute-api/src/test/java/mx/saferoute/api/openapi/OpenApiExamplesTest.java`

```text
Audita los DER del SDD y la especificación técnica frente al DDL de Flyway y entidades JPA. Genera un único diagrama entidad-relación (Mermaid) con PK, FK y cardinalidades del MVP (1 tutor, 1 menor, vínculo, destino, eventos, notificaciones, cola) y consolida los fragmentos OpenAPI 3.1 en docs/api/openapi.yaml con ejemplos válidos. Señala discrepancias detectadas. Realiza el analisis completo para que sea un sólo entidad-relación
```

## 32. Validación y atención de los pendientes de la auditoría

- **Fecha:** 2026-12-21
- **Descripción:** Con el JDK instalado y Docker activo se validó el trabajo del prompt 31 y se atendieron los pendientes que no cambian el comportamiento de la aplicación.
  - **Validación de `OpenApiExamplesTest`:** 6 de 6 en verde. Una prueba de mutación confirmó que detecta un radio inválido, un código HTTP incorrecto y un `title` distinto del catálogo.
  - **D-11 corregido:** se guarda el tutor que genera el código de vinculación (`pairing_code.created_by_guardian_id`). La prueba de integración falló antes del arreglo.
  - **C-10 corregido:** los valores permitidos se publican como `enum`.
  - **C-11 corregido:** los esquemas de respuesta marcan sus campos obligatorios con `ResponseSchemaRequirements` y su prueba.
  - **`openapi.yaml` regenerado:** `201` en el registro, `application/json`, 35 respuestas y 23 peticiones con ejemplo, y 19 ejemplos de error.
  - **Sin cambios, por requerir una decisión o porque cambiarían el comportamiento:**
    - `failed_task`: hoy los reintentos son indefinidos.
    - `audit_log`: los eventos no incluyen al actor.
    - `safety_event_daily_stat`: depende de la purga de 30 días, no implementada.
    - `data_export`: depende de RF-062.
    - C-09 (vigencia del token del dispositivo) y C-12 (`Idempotency-Key` y `X-App-Version`).
  - **Versiones:** ETS v1.15, TRAZABILIDAD v1.14 (se cierran O-05 y O-08) y TREE v1.17.
- **Archivos afectados:** `backend/saferoute-domain/.../child/PairingCode.java`, `Child.java`, `DevicePairingServiceTest.java`, `backend/saferoute-application/.../ChildService.java`, `backend/saferoute-infrastructure/.../PairingCodeEntity.java`, `JpaChildRepository.java`, `ChildServiceIntegrationTest.java`, `backend/saferoute-api/.../dto/DestinationRequest.java`, `ScheduleRequest.java`, `DestinationStatusRequest.java`, `HeartbeatRequest.java`, `openapi/OpenApiConfiguration.java`, `openapi/ResponseSchemaRequirements.java`, `ResponseSchemaRequirementsTest.java`, `docs/api/openapi.yaml`, `docs/sdd/ETS-SafeRoute.md`, `docs/analysis/TRAZABILIDAD.md`, `TREE.md`

```text
ya se ha instalado JDK, realiza las validaciones y adecuaciones para la atención de los puntos que dejaste abierto siempre y cuando no afecte la funcionalidad del aplicativo
```

## 33. Tickets accionables del MVP

- **Fecha:** 2026-12-21
- **Descripción:** Se crearon en `docs/tickets/` tres tickets accionables para el MVP.
  - **Enfoque:** la migración del modelo base (V1–V8) y `POST /api/v1/device/events` ya existen. El usuario eligió «Brechas reales» para los tickets 1 y 2, así que cada ticket atiende lo que falta, con evidencia del código:
    - **T-001:** migración `V9__retention_purge.sql` y tarea `retention-purge`. Cubre la purga de 30 días de `location_sample` y `device_event` (particiones), y de `safety_event`, `location_request` y `watch_session`, con el agregado anónimo en `safety_event_daily_stat` (RNF-PRI-03, ETS §4.5, SDD §4.12). `DETACH PARTITION … CONCURRENTLY` va fuera de transacción.
    - **T-002:** RF-035. `handleArrivalDeadline` decide hoy con la última lectura reutilizable y nunca pide una ubicación fresca. El ticket diseña la `location_request` `arrival_deadline`, el `LOCATION_REQUEST` por FCM, la decisión al recibir `POST /device/locations` y el plazo de 2 min (SDD §8.5, CA-05).
    - **T-003:** editor de destino con MapLibre (ya declarado en `libs.versions.toml` y sin usar), búsqueda con Photon vía `GET /api/v1/geocoding/*` (no implementado; `GEO-001` ya existe) y vista previa del radio (RF-020, RF-021, SDD §11).
  - **Contenido de cada ticket:** contexto con evidencia, alcance, fuera de alcance, criterios Dado/Cuando/Entonces, pruebas que se escriben primero, capas, documentación por actualizar, definición de terminado y preguntas abiertas marcadas `[PENDIENTE DE CONFIRMAR]`.
  - **Versiones:** TRAZABILIDAD v1.15 (O-09 y enlaces de RF-020, RF-035 y O-04), matriz QA v1.2 y TREE v1.18. No cambia ningún estado de RF.
- **Archivos afectados:** `docs/tickets/README.md`, `docs/tickets/T-001-retencion-30-dias.md`, `docs/tickets/T-002-rf035-ubicacion-fresca-no-llegada.md`, `docs/tickets/T-003-editor-destino-mapa.md`, `docs/README.md`, `docs/analysis/TRAZABILIDAD.md`, `docs/qa/MATRIZ-TRAZABILIDAD-QA.md`, `TREE.md`, `docs/ai/prompts-history.md`, `docs/ai/generation-logs.md`

```text
Crea en docs/tickets/ tres tickets accionables para el MVP de SafeRoute: (1) migración Flyway de tablas de menor, destino y evento; (2) endpoint en Spring Boot que reciba eventos del dispositivo y decida notificaciones; (3) pantalla en Android (Java/XML) para crear el destino sobre el mapa.
```

## 34. Simulador de eventos de geocerca

- **Fecha:** 2026-12-21
- **Descripción:** Script en Python, solo con la biblioteca estándar, que simula la app del menor contra el API de SafeRoute.
  - **Comandos:**
    - `setup`: registra un tutor sintético, toma el token de verificación de Mailpit y da el consentimiento.
    - `run <escenario>`: crea un menor, un dispositivo vinculado y un destino nuevos con la ventana abierta, y espera a que el Worker abra la sesión.
    - `flush` y `status`.
  - **Simulación del dispositivo:**
    - `GEOFENCE_DWELL` tras 60 s y `GEOFENCE_EXIT` al cruzar radio + 50 m.
    - Cola persistente (0600) con lotes de 100, espera exponencial con *jitter*, `Retry-After`, renovación del token ante un 401 y deduplicación.
    - Fallas simuladas: sin conexión, 503 y respuesta perdida.
  - **Validación local antes de enviar:** ventana (con horario de verano), antigüedad de 7 días, reloj adelantado y clasificación `INSIDE`/`OUTSIDE`/`AMBIGUOUS`/`INSUFFICIENT_ACCURACY` con margen e histéresis (ETS §1.4.3).
  - **Verificación final:** compara el historial del tutor con el PRD.
  - **Escenarios:** `full`, `offline`, `edge-jitter`, `outside-window` y `brief-exit`. Hay modo `--replay` (horas pasadas, sin esperas) y tiempo real.
  - **Discrepancia (O-10):** el servidor registra la salida por geocerca sin la confirmación de 3 min que el SDD §5.5 le asigna. `brief-exit` lo reproduce.
  - **Versiones:** SDD v0.20 (§5.5 y §15.4), TRAZABILIDAD v1.16 y TREE v1.19.
- **Archivos afectados:** `infrastructure/local/scenarios/simulate_geofence.py`, `infrastructure/local/scenarios/test_simulate_geofence.py`, `infrastructure/local/scenarios/README.md`, `.gitignore`, `CLAUDE.md`, `docs/sdd/SDD-SafeRoute.md`, `docs/analysis/TRAZABILIDAD.md`, `TREE.md`, `docs/ai/prompts-history.md`, `docs/ai/generation-logs.md`

```text
Genera un script (curl o Python) que simule eventos de entrada y salida de geocerca contra el endpoint de SafeRoute, incluyendo cola offline/reintentos y validación de ventana horaria y margen de histéresis.
```

## 35. Instalación en el teléfono físico para pruebas reales

- **Fecha:** 2026-12-21
- **Descripción:** Se instaló la app en un Samsung SM-S948B con Android 17 (API 37) y Play Services.
  - **Decisiones del usuario:** activar la depuración USB y publicar el backend local con un túnel HTTPS temporal, para probar geocercas lejos de la computadora.
  - **Backend:** API y Worker desde los JAR de `clean verify` con el perfil `dev`, más PostgreSQL y Mailpit de compose. El túnel es `cloudflared` 2026.12.2 (Apache 2.0, SHA-256 verificado contra el release) hacia el puerto 8080.
  - **APK:** variante `qaDebug` con `-Psaferoute.qa.apiBaseUrl=<URL del túnel>`, sin cambiar código. Se compiló con Gradle 9.9 y el JBR de Android Studio en una copia en `%TEMP%\saferoute-android-s26`, porque Gradle de Windows no compila sobre `\\wsl.localhost`. Se instala como `mx.saferoute.app.qa`, junto a la 1.0.0 `prod` que ya estaba instalada.
  - **Límites:** sin `google-services.json` no hay FCM, así que no llegan notificaciones push ni solicitudes de ubicación. La URL del túnel cambia si se reinicia, y entonces hay que recompilar. Por el túnel, `/actuator/prometheus` responde sin autenticación.
- **Archivos afectados:** ninguno del código. Fuera del repositorio: `~/.local/bin/cloudflared` y `%TEMP%\saferoute-android-s26`. Registro: `docs/ai/prompts-history.md`, `docs/ai/generation-logs.md`.

```text
instala la app en el s26 conectado para realizar pruebas reales
```

## 36. Cuenta, destino y código de vinculación para la prueba real

- **Fecha:** 2026-12-21
- **Descripción:** Se preparó en el backend local, que el S26 alcanza por el túnel, todo lo necesario para la prueba de campo.
  - **Tutor:** correo sintético `@example.test`, verificado con el token de Mailpit y con consentimiento `child_location`.
  - **Menor:** «Menor de prueba».
  - **Destino:** «Prueba S26» en el punto indicado por el usuario, radio de 150 m, ventana diaria de 06:00 a 22:00 en `America/Mexico_City` y sin hora esperada, para no generar alertas de no llegada.
  - **Código de vinculación:** vigencia de 15 min.
  - **Sesión:** la de hoy quedó abierta; el tablero muestra `offline` porque aún no hay un dispositivo vinculado.
  - **Datos sensibles:** la contraseña y los identificadores están solo en un archivo 0600 del scratchpad de la sesión. Las coordenadas del lugar de prueba se omiten en este registro (RNF-SEG-08).
- **Archivos afectados:** ninguno del código. Registro: `docs/ai/prompts-history.md`, `docs/ai/generation-logs.md`.

```text
Crea la cuenta, un destino en el lugar donde vas a probar y el código de vinculación; la dirección es [coordenadas omitidas en el registro]
```
