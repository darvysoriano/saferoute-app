# SafeRoute

Aplicación móvil para que padres, madres y tutores reciban un aviso cuando sus hijos llegan a un destino (la escuela, una clase, la casa de un familiar) y cuando salen de él, dentro de los horarios que la familia define. Si el menor no llega a tiempo, también avisa.

## Ficha del proyecto

| Campo | Valor |
|---|---|
| Nombre | SafeRoute |
| Versión | 1.0.0 (app Android `versionCode` 10000) |
| Estado | MVP construido y probado; listo para piloto, con las condiciones de la sección [Estado del avance](#estado-del-avance) |
| Plataformas | Android 10 a 17 (API 29–37). iOS está fuera del alcance del MVP. |
| Repositorio | https://github.com/darvysoriano/saferoute-app |
| Responsable | Darvy Josue Soriano ursuá|
| Requerimientos | [PRD](docs/prd/PRD-SafeRoute.md) v0.5 · [SDD](docs/sdd/SDD-SafeRoute.md) v0.18 · [ETS](docs/sdd/ETS-SafeRoute.md) v1.13 |

## Qué hace

1. **El tutor registra destinos** con su ubicación, un radio de 100 a 1000 m, los días y el horario de vigilancia, la hora esperada de llegada y una tolerancia.
2. **El teléfono del menor detecta la llegada y la salida** con geocercas del sistema, sin rastrear su ubicación todo el tiempo.
3. **El servidor decide y avisa:**
   - Llegada.
   - Salida (confirmada a los 3 minutos).
   - Regreso.
   - No llegada al vencer la tolerancia.
   - Permiso retirado, batería baja y teléfono sin conexión.

   Los avisos llegan por notificación push a todos los tutores del grupo familiar.
4. **Verificación cada 20 minutos:** durante el horario de vigilancia, el servidor pide al teléfono del menor una lectura puntual para detectar llegadas o salidas que las geocercas no reportaron.

Principios de privacidad del diseño:
- La ubicación solo se usa dentro de los horarios configurados y se conserva 30 días.
- El teléfono del menor muestra siempre un aviso permanente de que su ubicación se usa.
- Las notificaciones no llevan datos personales: la app arma el texto con su caché local.

## Funcionalidades

| Funcionalidad (PRD) | Estado |
|---|---|
| F-01 Cuenta del tutor: correo o Google, verificación, recuperación de contraseña, eliminación | Implementada |
| F-02 Grupo familiar: varios tutores, invitación por enlace, revocación, cambio de grupo | Implementada |
| F-03 Menores y vinculación del teléfono con código o QR, asistente de permisos | Implementada |
| F-04 Destinos con horarios, tolerancia, pausa y sincronización al teléfono | Implementada (coordenadas; falta el mapa con búsqueda de dirección) |
| F-05 Aviso de llegada · F-06 Aviso de salida · F-07 Aviso de no llegada | Implementadas |
| F-08 Estado del dispositivo: permisos, batería, sin conexión | Implementada |
| F-09 Ubicación bajo demanda (RF-050) | Pendiente |
| F-10 Historial de eventos y estadísticas de 30 días | Implementada (falta la ubicación puntual, RF-046) |
| F-11 Preferencias de aviso y avisos prioritarios | Implementada |
| F-12 Privacidad: aviso, consentimientos, eliminación de cuenta | Implementada (falta la exportación de datos, RF-062) |
| F-13 Estado en tiempo real por WebSocket (RF-045) | Pendiente |

## Estado del avance

- **Requerimientos:** 47 de los 52 RF del PRD están implementados y con pruebas automatizadas. El detalle por RF está en la [matriz de trazabilidad](docs/analysis/TRAZABILIDAD.md) y en la [matriz QA](docs/qa/MATRIZ-TRAZABILIDAD-QA.md).
- **Pendientes:**
  - RF-045: tiempo real.
  - RF-046: ubicación puntual en el historial.
  - RF-050: ubicación bajo demanda.
  - RF-062: exportación de datos.
  - RF-063: borrado completo en 30 días, incluidas las copias de respaldo.
- **Pruebas:**

| Parte | Pruebas | Cobertura de instrucciones |
|---|---|---|
| Backend (incluye 16 E2E con RestAssured) | 468 | 81 % a 98 % por módulo |
| App, JVM y Robolectric (verificadas con API 34, 35 y 36) | 206 | 92 % |
| App, Espresso en el emulador Android 17 | 12 | — |

- **Release 1.0.0:**
  - APK y AAB generados con R8 y firmados.
  - Prueba de humo del release contra el backend real en Android 17.
  - Ver [notas de versión](docs/release/RELEASE_NOTES.md) y [CHANGELOG](CHANGELOG.md).
- **Antes de publicar** (detalle en la [guía de despliegue](docs/release/DEPLOYMENT_GUIDE.md)):
  - Llave de firma de producción.
  - Dominio HTTPS definitivo.
  - Configuración de Firebase y de Google del ambiente de producción.
  - Pruebas en dispositivos reales con Android 14, 15 y 16.
  - Condiciones del backend del [reporte técnico](docs/analysis/REPORTE-TECNICO-PRODUCCION.md) §6.
  - Prueba de campo de batería con el piloto de 20 familias.

## Arquitectura

```mermaid
flowchart LR
    T["App Android<br/>modo tutor"] -- "REST + JWT" --> API
    M["App Android<br/>modo menor"] -- "eventos, latido,<br/>ubicación puntual" --> API
    API["API REST<br/>Spring Boot"] --> DB[("PostgreSQL<br/>+ cola de tareas")]
    W["Worker<br/>db-scheduler"] --> DB
    W -- "avisos y solicitudes<br/>de ubicación" --> FCM["Firebase Cloud<br/>Messaging"]
    FCM --> T
    FCM --> M
```

| Componente | Responsabilidad |
|---|---|
| App Android (una sola app con dos modos) | **Tutor:** inicio, historial, eventos, menores, destinos, ajustes y grupo familiar. **Menor:** vinculación, asistente de permisos, aviso permanente, geocercas, latido cada 15 minutos y respuesta a las verificaciones. |
| API (`saferoute-api`) | Cuenta, grupo, menores, destinos, eventos del dispositivo, historial, panel y avisos. Contrato en [openapi.yaml](docs/api/openapi.yaml). |
| Worker (`saferoute-worker`) | Tareas programadas: apertura y cierre de ventanas, plazo de llegada, verificación cada 20 minutos, confirmación de salida, envío de avisos, silencio del dispositivo y mantenimiento de particiones. |
| PostgreSQL | Datos y cola de tareas (db-scheduler) en la misma base, sin broker aparte. |

El backend sigue Clean Architecture con DDD en módulos Maven (`domain`, `application`, `infrastructure`, `api` y `worker`); ArchUnit verifica las dependencias entre capas. La app usa MVVM con Hilt, Navigation Component, Room y WorkManager. El diseño completo está en el [SDD](docs/sdd/SDD-SafeRoute.md).

## Tecnologías

Todos los componentes tienen licencia libre (RNF-LIC-03); el análisis está en el SDD §14.

| Capa | Tecnologías |
|---|---|
| Backend | Java 25, Spring Boot 4.1, Spring Security (JWT ES256), Flyway, db-scheduler, springdoc OpenAPI 3.1, Caffeine |
| Base de datos | PostgreSQL 18 con particiones mensuales para eventos y ubicaciones |
| App | Java 17 sobre Android SDK 37 (`minSdk` 29, `targetSdk` 36), Hilt, Retrofit y Moshi, OkHttp, Room, WorkManager, Navigation Component, Material Design 3, Play Services Location, Firebase Messaging, Credential Manager, Tink, ZXing |
| Pruebas | JUnit 5, Mockito, Testcontainers, RestAssured, ArchUnit, JaCoCo, Robolectric, MockWebServer, Espresso |
| Ambiente local | Docker Compose: PostgreSQL, Mailpit, Prometheus y Grafana |

## Modelo de datos

El esquema completo está en `backend/saferoute-infrastructure/src/main/resources/db/migration` (migraciones `V0_1` a `V8`) y en la ETS §4.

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

## Estructura del repositorio

```text
saferoute-app/
├── android/          App Android (módulo app: core, shared, feature/*)
├── backend/          Maven multimódulo: domain, application, infrastructure, api, worker y pruebas de arquitectura
├── infrastructure/   Ambiente local con Docker Compose y observabilidad
├── testing/          Vectores de geocercas compartidos por backend y app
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

La estrategia, el plan y el último reporte están en [docs/qa](docs/qa/).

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
| [SDD](docs/sdd/SDD-SafeRoute.md) | Diseño técnico y decisiones de arquitectura |
| [ETS](docs/sdd/ETS-SafeRoute.md) | Especificación técnica: contratos, modelo de datos y plan de QA |
| [Trazabilidad](docs/analysis/TRAZABILIDAD.md) | Requerimiento → caso de uso → endpoint → pantalla → prueba |
| [Reporte técnico de producción](docs/analysis/REPORTE-TECNICO-PRODUCCION.md) | Hallazgos de la auditoría y sus correcciones |
| [Guía de despliegue](docs/release/DEPLOYMENT_GUIDE.md) · [Notas de versión](docs/release/RELEASE_NOTES.md) · [CHANGELOG](CHANGELOG.md) | Release 1.0.0 |
| [OpenAPI](docs/api/openapi.yaml) | Contrato del API, generado desde el código y verificado en cada build |

## Desarrollo asistido por IA

El proyecto se construyó con prompts documentados. Cada uno queda registrado en [docs/ai/prompts-history.md](docs/ai/prompts-history.md), con el texto exacto y los archivos afectados, y en [docs/ai/generation-logs.md](docs/ai/generation-logs.md), con la duración y las observaciones. Los prompts de origen están en [Prompts.md](Prompts.md).
