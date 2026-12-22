# SafeRoute

Aplicación Android para que padres, madres y tutores reciban un aviso cuando sus hijos llegan a un destino (la escuela, una clase, la casa de un familiar) y cuando salen de él, dentro de los horarios que la familia define. Si el menor no llega a tiempo, también avisa.

## Ficha del proyecto

| Campo | Valor |
|---|---|
| Nombre | SafeRoute |
| Descripción | Avisos de llegada, salida y no llegada de un menor a sus destinos, basados en geocercas del dispositivo y sin rastreo continuo |
| Autor | Darvy Josue Soriano Ursúa |
| Repositorio | https://github.com/darvysoriano/saferoute-app |
| Versión | 1.0.0 (app Android `versionCode` 10000) |
| Estado | MVP construido y probado; listo para piloto, con las condiciones de [Estado del avance](#estado-del-avance) |
| Plataformas | Android 10 a 17 (API 29–37) con Google Play Services. iOS está fuera del alcance del MVP. |
| Requerimientos y diseño | [PRD](docs/prd/PRD-SafeRoute.md) v0.5 · [SDD](docs/sdd/SDD-SafeRoute.md) v0.18 · [ETS](docs/sdd/ETS-SafeRoute.md) v1.13 |

---

## Descripción general del producto

### Objetivo

Dar a las familias un aviso confiable de que el menor llegó a su destino o salió de él, sin vigilar su ubicación todo el tiempo y sin que el menor tenga que hacer nada en su teléfono después de vincularlo.

### Características principales

- **Eventos, no vigilancia:** la ubicación solo se lee ante una transición de geocerca, en la verificación periódica o en una consulta puntual. No hay trayectos ni envío periódico de ubicación.
- **Pocas alertas, pero confiables:** una llegada exige 60 s de permanencia dentro del radio y una salida, 3 min fuera del radio más 50 m de margen. Cada llegada se avisa una sola vez por destino, menor y ventana.
- **Cero fricción para el menor:** tras vincular el teléfono con un código o QR, no requiere interacción.
- **Privacidad por diseño:** datos mínimos, retención de 30 días, aviso permanente en el teléfono del menor y notificaciones push sin datos personales (la app arma el texto con su caché local).

### Funcionalidades

| Funcionalidad (PRD) | Estado |
|---|---|
| F-01 Cuenta del tutor: correo o Google, verificación, recuperación de contraseña, eliminación | Implementada |
| F-02 Grupo familiar: varios tutores, invitación por enlace, revocación, cambio de grupo | Implementada |
| F-03 Menores y vinculación del teléfono con código o QR, asistente de permisos | Implementada |
| F-04 Destinos con radio de 100 a 1000 m, horarios, tolerancia, pausa y sincronización al teléfono | Implementada (coordenadas; falta el mapa con búsqueda de dirección) |
| F-05 Aviso de llegada · F-06 Aviso de salida · F-07 Aviso de no llegada | Implementadas |
| F-08 Estado del dispositivo: permisos, batería, sin conexión | Implementada |
| F-09 Ubicación bajo demanda (RF-050) | Pendiente |
| F-10 Historial de eventos y estadísticas de 30 días | Implementada (falta la ubicación puntual, RF-046) |
| F-11 Preferencias de aviso y avisos prioritarios | Implementada |
| F-12 Privacidad: aviso, consentimientos, eliminación de cuenta | Implementada (falta la exportación de datos, RF-062) |
| F-13 Estado en tiempo real por WebSocket (RF-045) | Pendiente |

### Estado del avance

- **Requerimientos:** 47 de los 52 RF del PRD están implementados y con pruebas automatizadas. El detalle por RF está en la [matriz de trazabilidad](docs/analysis/TRAZABILIDAD.md) y en la [matriz QA](docs/qa/MATRIZ-TRAZABILIDAD-QA.md).
- **Pendientes:** RF-045 (tiempo real), RF-046 (ubicación puntual en el historial), RF-050 (ubicación bajo demanda), RF-062 (exportación de datos) y RF-063 (borrado completo en 30 días, incluidas las copias de respaldo).
- **Pruebas:**

| Parte | Pruebas | Cobertura de instrucciones |
|---|---|---|
| Backend (incluye 16 E2E con RestAssured) | 468 | 81 % a 98 % por módulo |
| App, JVM y Robolectric (verificadas con API 34, 35 y 36) | 206 | 92 % |
| App, Espresso en el emulador Android 17 | 12 | — |

- **Release 1.0.0:** APK y AAB generados con R8 y firmados, con prueba de humo contra el backend real en Android 17. Ver [notas de versión](docs/release/RELEASE_NOTES.md) y [CHANGELOG](CHANGELOG.md).
- **Antes de publicar** (detalle en la [guía de despliegue](docs/release/DEPLOYMENT_GUIDE.md)): llave de firma de producción, dominio HTTPS definitivo, Firebase y Google del ambiente de producción, pruebas en dispositivos reales con Android 14 a 16, las condiciones del [reporte técnico](docs/analysis/REPORTE-TECNICO-PRODUCCION.md) §6 y la prueba de campo de batería con el piloto de 20 familias.

---

## Arquitectura del sistema

### Arquitectura general

```mermaid
flowchart LR
    T["App Android<br/>modo tutor"] -- "REST + JWT" --> API
    M["App Android<br/>modo menor"] -- "eventos de geocerca, latido,<br/>lectura puntual" --> API
    API["API REST<br/>Spring Boot"] --> DB[("PostgreSQL<br/>+ cola de tareas")]
    W["Worker<br/>db-scheduler"] --> DB
    W -- "mensajes de datos:<br/>avisos y solicitudes de lectura" --> FCM["Firebase Cloud<br/>Messaging"]
    FCM --> T
    FCM --> M
```

| Componente | Responsabilidad |
|---|---|
| App Android (una sola app con dos modos) | **Tutor:** inicio, historial, eventos, menores, destinos, ajustes y grupo familiar. **Menor:** vinculación, asistente de permisos, aviso permanente, geocercas, latido cada 15 minutos y respuesta a las verificaciones. |
| API (`saferoute-api`) | Cuenta, grupo, menores, destinos, eventos del dispositivo, historial, panel y avisos. Contrato en [openapi.yaml](docs/api/openapi.yaml). |
| Worker (`saferoute-worker`) | Tareas programadas: apertura y cierre de ventanas, plazo de llegada, verificación cada 20 minutos, confirmación de salida, envío de avisos, silencio del dispositivo y mantenimiento de particiones. |
| PostgreSQL | Datos y cola de tareas (db-scheduler) en la misma base, sin broker aparte. La tarea se crea en la misma transacción que el cambio de estado. |

- **Backend:** monolito modular con **arquitectura hexagonal** (puertos y adaptadores) en módulos Maven: `domain` (agregados y reglas puras) → `application` (casos de uso y puertos) → `infrastructure` (adaptadores JPA, db-scheduler, FCM, JWT, correo) → `api` y `worker` (puntos de entrada). ArchUnit verifica las dependencias entre capas.
- **App:** Android nativo en Java con vistas XML y ViewBinding, MVVM, Hilt, Navigation Component, Room y WorkManager, organizada en `core/`, `shared/` y `feature/<funcionalidad>/{data,ui}`.

El diseño completo está en el [SDD](docs/sdd/SDD-SafeRoute.md) (§8 llegada, §9 verificación).

### Flujo de datos

1. **El tutor registra un destino** (ubicación, radio, días, horario, hora esperada y tolerancia) → el API lo guarda y el teléfono del menor sincroniza sus geocercas.
2. **Al abrir la ventana de vigilancia**, el Worker crea la sesión del menor y programa el plazo de llegada y la verificación.
3. **El teléfono del menor detecta la llegada** con una geocerca DWELL (≥ 60 s dentro del radio) y envía el evento con una lectura puntual → el servidor la clasifica (`INSIDE`, `OUTSIDE`, `AMBIGUOUS` o `INSUFFICIENT_ACCURACY`) y, si corresponde, registra la llegada.
4. **El Worker envía el aviso** por FCM como mensaje de datos, sin nombres ni coordenadas; la app de cada tutor arma el texto con su caché local.
5. **Salida:** una geocerca EXIT (radio + 50 m) abre una confirmación; si el menor sigue fuera a los 3 minutos, se avisa la salida.
6. **Verificación cada 20 minutos:** durante la ventana, el servidor pide al teléfono una lectura puntual para detectar llegadas o salidas que las geocercas no reportaron.
7. **No llegada:** al vencer la hora esperada más la tolerancia (5 a 60 min, 15 por defecto), el servidor pide antes una lectura fresca y solo avisa si el menor no está en el destino.

### Tecnologías

Todos los componentes tienen licencia libre o son servicios gratuitos de Google (RNF-LIC-03); el análisis está en el SDD §14.

| Capa | Tecnologías |
|---|---|
| App | Android nativo en **Java 17** con **vistas XML** y ViewBinding; SDK 37 (`minSdk` 29, `targetSdk` 36), Material Design 3, Hilt, Retrofit y Moshi, OkHttp, Room, WorkManager, Navigation Component, Credential Manager, Tink, ZXing |
| Ubicación | Geocercas en el dispositivo (`GeofencingClient`) y lecturas puntuales (`FusedLocationProviderClient`) de Play Services Location |
| Push | **Firebase Cloud Messaging** con mensajes de datos |
| Backend | **Java 25, Spring Boot 4.1**, Spring Security (JWT ES256), db-scheduler, springdoc OpenAPI 3.1, Caffeine |
| Base de datos | **PostgreSQL 18** con migraciones **Flyway** y particiones mensuales para eventos y ubicaciones |
| Pruebas | JUnit 5, Mockito, AssertJ, Testcontainers, RestAssured, ArchUnit, JaCoCo, Robolectric, MockWebServer, Espresso |
| Ambiente local | Docker Compose: PostgreSQL, Mailpit, Prometheus y Grafana |

---

## Modelo de datos

El esquema vigente son las migraciones Flyway en [`backend/saferoute-infrastructure/src/main/resources/db/migration`](backend/saferoute-infrastructure/src/main/resources/db/migration) (`V0_1` a `V8` y el catálogo repetible `R__cat_event_type`). El DDL comentado y las entidades están en la [ETS](docs/sdd/ETS-SafeRoute.md) §4.

| Dominio | Tablas principales |
|---|---|
| Cuenta | `guardian`, `external_login`, `refresh_token`, `account_token`, `privacy_notice`, `consent` |
| Grupo familiar | `family_group`, `family_membership`, `invitation` |
| Menores y dispositivos | `child`, `device`, `pairing_code` |
| Destinos | `destination`, `destination_child`, `destination_schedule` |
| Vigilancia | `watch_session`, `safety_event`, `safety_event_daily_stat`, `cat_event_type` |
| Ubicación | `device_event`, `location_sample` y `location_request` (las dos primeras particionadas por mes) |
| Avisos | `notification`, `notification_preference`, `guardian_push_token` |
| Operación | `scheduled_tasks`, `failed_task`, `audit_log`, `data_export` |

---

## Estructura del repositorio

```text
saferoute-app/
├── android/          App Android (módulo app: core, shared, feature/*)
├── backend/          Maven multimódulo: domain, application, infrastructure, api, worker y pruebas de arquitectura
├── infrastructure/   Ambiente local con Docker Compose y observabilidad
├── testing/          Vectores de prueba de geocercas
├── docs/             PRD, SDD, ETS, trazabilidad, QA, release, OpenAPI y registro de IA
├── CHANGELOG.md      Cambios por versión
└── TREE.md           Árbol completo con el origen de cada carpeta
```

## Ejecución en local

Requisitos:

- JDK 25 para el backend.
- Docker.
- Android Studio con SDK 37, o Gradle 9.9 con JDK 17+.
- Un emulador o un teléfono con Google Play Services.

### 1. Base de datos y correo

```bash
cp infrastructure/local/.env.example infrastructure/local/.env   # define POSTGRES_PASSWORD
cd infrastructure/local && docker compose up -d postgres mailpit
```

Mailpit muestra los correos de verificación y recuperación en http://localhost:8025.

### 2. Backend

```bash
cd backend
mvn -B clean verify                                   # compila y ejecuta todas las pruebas
mvn -B -DskipTests package -pl saferoute-api -am      # solo el JAR del API

# Desde la raíz, con las variables de infrastructure/local/.env:
set -a; . infrastructure/local/.env; set +a
SPRING_PROFILES_ACTIVE=dev \
SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/saferoute \
SPRING_DATASOURCE_USERNAME=saferoute SPRING_DATASOURCE_PASSWORD="$POSTGRES_PASSWORD" \
SPRING_MAIL_HOST=localhost SPRING_MAIL_PORT=1025 \
SPRING_FLYWAY_LOCATIONS=classpath:db/migration,classpath:db/dev \
SERVER_ADDRESS=0.0.0.0 \
java -Djava.net.preferIPv4Stack=true -jar backend/saferoute-api/target/saferoute-api-0.1.0-SNAPSHOT.jar
```

- **Aviso de privacidad de prueba:** `db/dev` publica uno para poder registrar cuentas en local.
- **Ejecución en WSL:** `preferIPv4Stack` y `SERVER_ADDRESS=0.0.0.0` hacen que el emulador de Windows alcance el API en `10.0.2.2:8080`.
- **Worker:** se ejecuta igual con `saferoute-worker`, agregando `SERVER_PORT=8081` porque también usa el 8080. Sin él no corren las tareas programadas: plazos, verificación y avisos.

### 3. App Android

```bash
cd android
gradle :app:installLocalDebug        # variante local: API en http://10.0.2.2:8080/api/v1/
```

- **Variantes:** `local` (backend del equipo), `qa`, `uat` y `prod`. Las URL de qa, uat y prod se pasan como propiedades al generar el release.
- **Avisos push:** sin `google-services.json` la app funciona, pero no recibe push. Los avisos se ven en **Eventos**.
- **Inicio con Google:** necesita `-Psaferoute.googleServerClientId=…`.

## Pruebas

```bash
cd backend && mvn -B clean verify                                       # unitarias, integración (Testcontainers) y E2E
cd android && gradle :app:testLocalDebugUnitTest :app:jacocoCoverageVerification   # JVM y Robolectric, mínimo 80 %
cd android && gradle :app:testLocalDebugUnitTest -ProbolectricSdk=34    # también 35 y 36 (Android 14 a 16)
cd android && gradle :app:connectedLocalDebugAndroidTest                # Espresso en dispositivo o emulador
```

La [estrategia](docs/qa/ESTRATEGIA-DE-PRUEBAS.md), el [plan](docs/qa/PLAN-DE-PRUEBAS.md) y el [último reporte E2E](docs/qa/REPORTE-E2E.md) están en `docs/qa/`.

## Release

El procedimiento para versionar, firmar, generar APK y AAB, verificar y publicar está en la [guía de despliegue](docs/release/DEPLOYMENT_GUIDE.md).

- **Firma:** la llave nunca entra al repositorio; solo se versiona [`android/keystore.properties.example`](android/keystore.properties.example).
- **Versión:** la versión de la app vive en `android/gradle.properties`.

## Seguridad y privacidad

- **Contraseñas y tokens:** contraseñas con Argon2id; tokens de acceso de 15 minutos (ES256) con rotación de refresh y detección de reutilización.
- **Límites y resiliencia:** límite de intentos en autenticación y vinculación, y circuit breaker frente a FCM.
- **En el teléfono:** sesión cifrada con Tink y el Android Keystore.
- **Registros:** sin datos personales ni coordenadas en los logs (RNF-SEG-08), y el release de la app elimina los registros de depuración.
- **Secretos:** solo se versionan plantillas `.example`.
- **Auditoría:** la auditoría OWASP Top 10 y sus correcciones están en el [reporte técnico](docs/analysis/REPORTE-TECNICO-PRODUCCION.md).

## Documentación

| Documento | Contenido |
|---|---|
| [docs/README.md](docs/README.md) | Índice de toda la documentación |
| [PRD](docs/prd/PRD-SafeRoute.md) | Producto: visión, funcionalidades, casos de uso y requerimientos |
| [SDD](docs/sdd/SDD-SafeRoute.md) | Diseño técnico, decisiones de arquitectura (ADR) y estándares |
| [ETS](docs/sdd/ETS-SafeRoute.md) | Especificación técnica: reglas de geocerca, contratos, modelo de datos y casos de prueba |
| [Trazabilidad](docs/analysis/TRAZABILIDAD.md) | Requerimiento → caso de uso → entidades → endpoint → pantalla → prueba |
| [Matriz QA](docs/qa/MATRIZ-TRAZABILIDAD-QA.md) | Estado de las pruebas por requerimiento |
| [Reporte técnico de producción](docs/analysis/REPORTE-TECNICO-PRODUCCION.md) | Hallazgos de la auditoría y sus correcciones |
| [Guía de despliegue](docs/release/DEPLOYMENT_GUIDE.md) · [Notas de versión](docs/release/RELEASE_NOTES.md) · [CHANGELOG](CHANGELOG.md) | Release 1.0.0 |
| [OpenAPI](docs/api/openapi.yaml) | Contrato del API, generado desde el código y verificado en cada build |
| [CLAUDE.md](CLAUDE.md) | Guía para trabajar en el repositorio con asistentes de IA |

## Desarrollo asistido por IA

El proyecto se construyó con prompts documentados. Cada uno queda registrado en [docs/ai/prompts-history.md](docs/ai/prompts-history.md), con el texto exacto y los archivos afectados, y en [docs/ai/generation-logs.md](docs/ai/generation-logs.md), con la duración y las observaciones. Los prompts de origen están en [Prompts.md](Prompts.md).
