# Reporte técnico de preparación para producción — SafeRoute

| Campo | Valor |
|---|---|
| Documento | Reporte técnico de preparación para producción |
| Versión | 1.0 |
| Fecha | 2026-11-23 |
| Rol | Principal Engineer |
| Alcance | Backend (Java 25, Spring Boot 4: `api`, `worker`, `application`, `infrastructure`, `domain`) y app Android (Java, Hilt) |
| Relacionados | [SDD](../sdd/SDD-SafeRoute.md) · [ETS](../sdd/ETS-SafeRoute.md) · [Trazabilidad](TRAZABILIDAD.md) · [Reporte E2E](../qa/REPORTE-E2E.md) |

## 1. Resumen ejecutivo

- **Los tres RF Must que bloqueaban la liberación quedan implementados y probados de punta a punta:**
  - RF-017: asistente de permisos del modo menor.
  - RF-018: aviso permanente de que la ubicación se usa.
  - RF-044: ciclo de verificación cada 20 minutos.
- **La auditoría encontró 20 hallazgos:**
  - 3 críticos, 4 altos y 6 medios: **corregidos los 13**. El F-11 está mitigado.
  - 7 bajos o informativos: aceptados o enviados al backlog (§4).
- **Validación final, todo en verde:**

| Suite | Pruebas | Fallidas | Cobertura |
|---|---|---|---|
| Backend — dominio | 95 | 0 | 81.5 % |
| Backend — aplicación | 216 | 0 | 96.9 % |
| Backend — infraestructura (Testcontainers, PostgreSQL 18) | 76 | 0 | 87.2 % |
| Backend — API, integración y E2E RestAssured | 68 (16 E2E) | 0 | 98.1 % |
| Backend — Worker | 9 | 0 | 95.1 % |
| Backend — pruebas de arquitectura | 4 | 0 | — |
| Android — JVM y Robolectric | 168 | 0 | 92.4 % (umbral 80 %) |
| Android — Espresso (emulador API 37) | 9 | 0 | — |
| **Total** | **645** | **0** | |

La cobertura es de instrucciones según JaCoCo. Las clases nuevas críticas tienen cobertura alta:

- `VerificationService`: 95.3 %.
- `CircuitBreakerPushSender`, `AuthRateLimitFilter` y `CachedPrivacyNotices`: 100 %.

**Dictamen:** la regla de bloqueo de la ETS §5.14.8 ya no aplica a RF-017, RF-018 ni RF-044. Antes de producción quedan cuatro condiciones operativas (§6):

- Clave JWT en un gestor de secretos.
- Puerto de gestión cerrado en la red.
- Escaneo de dependencias.
- Prueba de campo de batería.

## 2. RF Must implementados

### 2.1 Validación previa

Antes de este trabajo, la [matriz QA](../qa/MATRIZ-TRAZABILIDAD-QA.md) marcaba los tres RF como **No validables**. Se confirmó en el código:

- No existía el paquete `feature/childmode` en Android.
- En el servidor no había `POST /device/locations`, no se usaban `location_request` ni `location_sample`, y no existían las tareas `verification-*`.

### 2.2 RF-017 — Asistente de permisos (app del menor)

- **`PermissionGuide`** calcula el siguiente paso pendiente, en orden:
  1. Ubicación precisa.
  2. Ubicación «siempre».
  3. Notificaciones.
  4. Exención de optimización de batería.
- **`PermissionChecker`** lee el estado real del sistema.
- **`ChildHomeFragment`** muestra un paso a la vez y abre la pantalla del sistema que corresponde.
- **`PermissionSnapshot`** viaja en cada `POST /device/heartbeat`. El tutor ve así el estado y el servidor aplica `DEV-004`.

### 2.3 RF-018 — Transparencia permanente

- **`ChildStatusNotifier`** publica una notificación continua y silenciosa: id 4401, canal `child_status`, no descartable mientras el modo menor está activo.
- **`ChildHomeFragment`** muestra una tarjeta fija: «Tu familia puede ver tu ubicación durante los horarios de tus destinos».
- **`LocationRequestWorker`** declara `ForegroundInfo` de tipo `location`. Android muestra así el indicador del sistema cuando se toma una posición.

### 2.4 RF-044 — Ciclo de verificación cada 20 minutos

**Flujo:**

1. La tarea `window-opened` agenda el primer `verification-due`.
2. En cada ciclo, `VerificationService.handleVerificationDue`:
   - **Reutiliza** una lectura de menos de 5 minutos y como máximo 150 m de precisión, si existe.
   - Si no, **crea** un `location_request`, envía un push FCM de alta prioridad `{kind: LOCATION_REQUEST, locationRequestId}` después del commit y agenda `verification-timeout` a +5 minutos.
3. El teléfono responde con `LocationRequestWorker`, que toma una sola posición con `FusedLocationSource` (precisión alta, antigüedad máxima 60 s, espera máxima 25 s). La envía por `POST /device/locations`.
4. `recordDeviceLocation` guarda la muestra y evalúa todas las sesiones abiertas del menor con `SessionPositionEvaluator`. Puede:
   - Registrar la llegada o el regreso (`DetectedBy.VERIFICATION`).
   - Marcar una salida sospechosa y agendar `departure-confirmation` a +3 minutos.
   - Confirmar la salida.
5. Si vence el plazo, `handleVerificationTimeout` marca la solicitud como `timed_out`:
   - Primero reintenta a +10 minutos (`RETRY_LATER`).
   - Si vuelve a vencer, alerta al tutor que el dispositivo no responde (`OFFLINE_ALERTED`, vinculado a RF-041).
6. La tarea `partition-maintenance` es diaria y crea las particiones mensuales que hacen falta (ver F-02).

**Garantías:**

| Garantía | Cómo se cumple |
|---|---|
| Idempotencia | Los ids de instancia de db-scheduler tienen la forma `sesión:ciclo[:solicitud]`. El `UPDATE … WHERE status='pending'` es condicional. |
| Exclusión mutua | El candado consultivo por menor (`ChildLock`). |
| Eventos consistentes | Se publican después del commit. |
| Privacidad | El push no lleva datos personales (RNF-PRI-07). |

## 3. Hallazgos y correcciones

Severidad: **C** crítica, **A** alta, **M** media, **B** baja o informativa.

| ID | Sev. | Área | Hallazgo | Corrección | Prueba |
|---|---|---|---|---|---|
| F-01 | C | JWT, dispositivo | El token del dispositivo dura 15 minutos y no había cómo renovarlo: el modo menor dejaba de funcionar al cuarto de hora. | `POST /api/v1/device/token/refresh`: rota el token en su familia. Si un token se reutiliza, revoca toda la familia (`AUT-003`). En Android, `DeviceTokenRefresher` lo llama desde `TokenAuthenticator` cuando recibe un 401. | `ChildServiceTest.DeviceTokenRefresh`, E2E-CHD-02, `ChildModeHttpTest` |
| F-02 | C | BD | Solo había particiones de `device_event` y `location_sample` para 3 meses: al cuarto mes los INSERT fallaban. | Migración `V8__partition_maintenance.sql` con la función `ensure_monthly_partitions(n)` y la tarea diaria `partition-maintenance`. | `FlywayMigrationsTest`, E2E-OPS-01, `VigilanceTasksTest` |
| F-03 | C | JWT | Si faltaba la clave de firma, se generaba una efímera en cualquier perfil. En producción con varias réplicas, los tokens se invalidaban entre réplicas y en cada reinicio. | `AccountConfiguration.jwtTokenService` falla al arrancar sin `saferoute.security.jwt-signing-key-path` en los perfiles `prod`, `uat` y `qa`. | `JwtKeyGuardTest` |
| F-04 | A | OWASP A07 | Login, registro, refresh, recuperación de contraseña y vinculación no tenían límite de intentos: permitían fuerza bruta y relleno de credenciales. | `AuthRateLimitFilter`: ventana fija de 1 minuto por IP y ruta, con Caffeine. Al excederla responde 429 `AUT-005` con `Retry-After: 60`. El límite se configura con `saferoute.rate-limit.auth-per-minute` (20 por omisión). | `AuthRateLimitFilterTest` |
| F-05 | A | OWASP A05 | `/actuator/prometheus` quedaba expuesto en el mismo puerto público que la API. | En producción el puerto de gestión pasa a 9091 (`management.server.port`), que no se publica en el balanceador. | Revisión de configuración |
| F-06 | A | Resiliencia | Si FCM se caía, cada notificación esperaba su propio timeout y saturaba el Worker. | `CircuitBreakerPushSender` envuelve a `FcmPushSender`. Estados cerrado, abierto y semiabierto: se abre tras 5 errores transitorios seguidos, durante 60 s. Mientras está abierto devuelve `TRANSIENT/CIRCUIT_OPEN` y la entrega se reintenta con el outbox. | `CircuitBreakerPushSenderTest` |
| F-07 | A | Funcional | El teléfono del menor no tenía cómo registrar su token FCM, así que RF-044 no podía despertarlo. | `PUT /api/v1/device/push-token/{token}` responde 204, o 422 `NTF-001` si el token no es válido. En Android lo registra `DevicePushTokenWorker`, que se lanza desde `onNewToken`. | E2E-VER-01, `ChildModeAndroidTest` |
| F-08 | M | Deadlocks | `cancelForDestination` y `replanForDestination` tomaban candados de varios menores en orden arbitrario: dos transacciones concurrentes podían bloquearse entre sí. | `WatchSessionService.byChild()` ordena por `childId` antes de tomar los candados, así el orden es siempre el mismo. | Revisión de código; `WatchSessionServiceTest` como regresión |
| F-09 | M | Conexiones a BD | Sin timeouts de sentencia ni de candado, una consulta colgada retenía la conexión y agotaba el pool de Hikari. | Hikari: `max-lifetime` 30 min y `leak-detection-threshold` 20 s. PostgreSQL: `statement_timeout` 30 s, `lock_timeout` 10 s e `idle_in_transaction_session_timeout` 60 s, en `api` y `worker`. | Suite de integración completa |
| F-10 | M | Fugas de memoria (Android) | Los fragmentos conservaban el adapter del `RecyclerView` después de `onDestroyView`, y con él la vista destruida. | `setAdapter(null)` en `onDestroyView` de History, Settings, Dashboard, Destinations, Children, GroupPicker y Family. | Robolectric (`MainActivityTest`) |
| F-11 | M | ANR | `SessionManager` iniciaba el Keystore y `EncryptedSharedPreferences` en el hilo principal en el primer acceso: tarda 200–600 ms en equipos de gama baja. | **Mitigado:** `SafeRouteApplication` lo precarga en el executor de I/O mediante `dagger.Lazy`. | Espresso |
| F-12 | M | Red | El cliente HTTP no tenía timeouts explícitos ni reintentos. | Timeouts de 10 s para conectar, 20 s de lectura y 30 s por llamada. `RetryInterceptor` reintenta 2 veces con espera de 300 ms ante IOException o 502/503/504, **solo en métodos idempotentes**. Los POST nunca se reintentan. | `ChildModeHttpTest` |
| F-13 | M | Caché | El aviso de privacidad vigente se leía de la BD en cada registro y en cada consentimiento. | `CachedPrivacyNotices`: Caffeine con vigencia de 5 minutos. Actúa a la vez como repositorio y como catálogo. | `CachedPrivacyNoticesTest` |
| F-14 | B | Consultas N+1 | `DashboardService` hace una consulta por menor. | Aceptado: está acotado por el número de menores del grupo familiar y cada consulta usa índice. | — |
| F-15 | B | Concurrencia | Se revisaron el candado consultivo por menor, el `UPDATE` condicional de `location_request`, las tareas idempotentes y los eventos después del commit. | Correcto, sin cambios. | `VerificationServiceTest` |
| F-16 | B | JWT | ES256, `iss`, `exp`, TTL de 15 minutos, rotación con detección de reutilización y `auth_time`: correcto. No se valida `aud`. | Recomendación: añadir `aud` para separar los tokens del tutor y del dispositivo. Hoy ya se separan por `scope`. | — |
| F-17 | B | Seguridad de roles | Los scopes `guardian` y `device` están separados, cada caso de uso comprueba la membresía al grupo y las acciones sensibles son solo del propietario. | Correcto, sin cambios. | Pruebas de API (403/404) |
| F-18 | B | OWASP A06 | No hay escaneo automático de dependencias. | Recomendación: OWASP Dependency-Check o `osv-scanner` en la CI. | — |
| F-19 | B | Batería y GPS | Se revisó el consumo. | Correcto por diseño. Se toma una sola posición bajo demanda, como máximo 3 por hora y solo dentro de las ventanas de vigilancia. El heartbeat es cada 15 minutos, sin GPS y solo con red (WorkManager). No hay seguimiento continuo. | `ChildModeAndroidTest` |
| F-20 | B | Funcional | Siguen pendientes las geocercas en el dispositivo (RF-030, RF-032, RF-036), el WebSocket, el inicio de sesión con Google en la app y los deep links. | Backlog de la fase 3. | — |

## 4. Auditoría OWASP Top 10 (2021)

| Categoría | Estado | Evidencia |
|---|---|---|
| A01 Control de acceso | OK | Scopes `guardian` y `device`, membresía comprobada en cada caso de uso, 404 para recursos de otro grupo (F-17). |
| A02 Fallas criptográficas | OK | Argon2id para contraseñas. Los tokens de refresh, verificación y recuperación se guardan con hash. ES256. Solo TLS. |
| A03 Inyección | OK | JPA y `JdbcTemplate` con parámetros. Ningún SQL se arma concatenando texto. |
| A04 Diseño inseguro | OK | Rotación de refresh con detección de reutilización. Códigos de vinculación de un solo uso con TTL. |
| A05 Configuración insegura | Corregido | F-03 y F-05. Los secretos solo existen como plantillas `.example`. |
| A06 Componentes vulnerables | Pendiente | F-18. |
| A07 Autenticación | Corregido | F-01 y F-04. |
| A08 Integridad | OK | Firma JWT. Migraciones Flyway versionadas con checksum. |
| A09 Registro y monitoreo | OK | Los logs no llevan tokens, correos, nombres ni coordenadas (RNF-SEG-08). Métricas en Prometheus. |
| A10 SSRF | No aplica | El servidor no hace peticiones a URL que controle el usuario. |

## 5. Patrones aplicados

| Patrón | Dónde |
|---|---|
| Caché | `CachedPrivacyNotices` (servidor); caché Room del panel y del historial (app). |
| Reintento | `RetryInterceptor` (app, solo métodos idempotentes); outbox de notificaciones; `RETRY_LATER` del ciclo de verificación; hasta 3 intentos de `LocationRequestWorker` en WorkManager. |
| Circuit breaker | `CircuitBreakerPushSender` frente a FCM. |
| Límite de intentos | `AuthRateLimitFilter` en los endpoints de autenticación y vinculación. |

## 6. Condiciones para pasar a producción

1. **Clave JWT** en un gestor de secretos, montada en `saferoute.security.jwt-signing-key-path`. El arranque falla sin ella (F-03).
2. **Red:** no publicar el puerto 9091. Prometheus lo consulta por la red interna.
3. **Límite de intentos:** si hay más de una réplica de la API, añadir también un límite en el balanceador. El filtro cuenta por instancia.
4. **Dependencias:** activar el escaneo en la CI (F-18).
5. **Prueba de campo:** medir el consumo de batería en el piloto de 20 familias (ETS §5.14.2, PRD CA-10) en dispositivos Xiaomi, Samsung y Motorola, que cierran procesos en segundo plano de forma agresiva.

## 7. Cómo reproducir

```bash
# Backend (JDK 25)
cd backend && mvn -B -ntp clean verify

# Android: pruebas JVM, Robolectric y umbral de cobertura
cd android && ./gradlew :app:testLocalDebugUnitTest :app:jacocoCoverageVerification

# Android: Espresso (emulador con la API local en 0.0.0.0:8080)
./gradlew :app:connectedLocalDebugAndroidTest
```
