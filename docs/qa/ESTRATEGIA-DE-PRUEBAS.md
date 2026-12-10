# Estrategia de pruebas — SafeRoute

| Campo | Valor |
|---|---|
| Producto | SafeRoute (aplicación móvil y backend) |
| Documento | Estrategia de pruebas |
| Versión | 1.0 |
| Fecha | 2026-11-23 |
| Responsable | QA Lead |
| Documentos base | [PRD](../prd/PRD-SafeRoute.md) v0.5 · [SDD](../sdd/SDD-SafeRoute.md) v0.15 · [ETS](../sdd/ETS-SafeRoute.md) v1.10 (§5) · [TRAZABILIDAD](../analysis/TRAZABILIDAD.md) v1.9 |
| Relacionados | [Plan de pruebas](PLAN-DE-PRUEBAS.md) · [Matriz RF-001 a RF-046](MATRIZ-TRAZABILIDAD-QA.md) · [Reporte E2E](REPORTE-E2E.md) |

## 1. Objetivo

Definir cómo se verifica que SafeRoute cumple los requerimientos funcionales RF-001 a RF-046 del PRD: qué se prueba en cada nivel, con qué herramienta, sobre qué ambiente y con qué criterio se da por bueno. La estrategia sigue la ETS §5 y la regla de liberación de la ETS §5.14.8: un requerimiento **Must** sin prueba automatizada etiquetada bloquea la liberación.

## 2. Principios

1. **Pirámide de pruebas.** La mayor parte de la lógica se prueba en unidades rápidas (dominio, servicios, view models); la integración con PostgreSQL real se prueba con Testcontainers; los recorridos completos, con pocas pruebas E2E de alto valor.
2. **Una prueba, un RF.** Toda prueba lleva su RF con `@Tag("RF-xxx")` (JUnit 5) o se nombra en la matriz; el reporte agrupa por etiqueta.
3. **Base de datos real.** Las pruebas de integración y E2E del backend usan PostgreSQL 18.6 (la misma versión de producción), nunca H2.
4. **Sin servicios externos.** Firebase, el correo y Google se sustituyen con dobles (Mockito o implementaciones de prueba). Las pruebas no requieren credenciales ni red externa.
5. **Datos sin identificar.** Los datos de prueba son ficticios (Laura, Jorge, Sofía, `@example.com`); ningún log de prueba contiene tokens reales ni coordenadas de personas (RNF-SEG-08).
6. **Reloj controlado.** La lógica de ventanas y plazos se prueba con relojes fijos; las pruebas E2E eligen una zona horaria en la que la ventana de vigilancia esté abierta en el momento de ejecución.

## 3. Niveles y herramientas

| Nivel | Qué valida | Herramientas | Dónde | Ejecución |
|---|---|---|---|---|
| Unidad — dominio | Agregados, máquina de estados de la sesión, geocercas, reglas de horarios | JUnit 5, AssertJ | `backend/saferoute-domain` | `mvn verify` |
| Unidad — aplicación | Casos de uso con puertos simulados | JUnit 5, AssertJ, dobles en memoria y Mockito | `backend/saferoute-application` | `mvn verify` |
| Integración — persistencia | Repositorios JPA y SQL nativo, migraciones Flyway, tareas de db-scheduler | JUnit 5, **Testcontainers** (PostgreSQL 18.6) | `backend/saferoute-infrastructure`, `backend/saferoute-worker` | `mvn verify` (requiere Docker) |
| Integración — API | Controladores, seguridad, problem+json, contrato OpenAPI | JUnit 5, MockMvc, Testcontainers | `backend/saferoute-api` | `mvn verify` |
| **E2E — API** | Recorridos por HTTP real (servidor en puerto aleatorio) de RF-001 a RF-046: registro, sesión, grupo, menores, dispositivos, destinos, watch sessions, eventos, notificaciones, panel y configuración | JUnit 5, **RestAssured**, **Testcontainers**, **Mockito** (`@MockitoBean` para correo y Google) | `backend/saferoute-api/src/test/java/.../e2e` | `mvn -pl saferoute-api verify -Dtest=SafeRouteE2ETest` |
| Unidad — Android | Repositorios, mapeadores, reglas de formularios, view models, estado de UI | JUnit 4, **Mockito**, InstantTaskExecutorRule | `android/app/src/test` | `gradlew :app:testLocalDebugUnitTest` |
| Contrato HTTP — Android | Rutas, cuerpos JSON (Moshi), token y renovación ante 401 | JUnit 4, MockWebServer | `android/app/src/test` | idem |
| Componentes Android | Pantallas y navegación en la app real con Hilt, Room en memoria | Robolectric, Hilt testing | `android/app/src/test` | idem |
| **E2E — UI** | Recorridos del tutor en el dispositivo | **Espresso**, Hilt testing, emulador API 37 | `android/app/src/androidTest` | `gradlew :app:connectedLocalDebugAndroidTest` |
| Exploratoria en emulador | App contra el backend local (Docker) | Emulador, Mailpit | Manual | Ver [Reporte E2E](REPORTE-E2E.md) |
| Campo | Precisión GPS, batería, fabricantes | Piloto de 20 familias (ETS §5.14.2) | Pendiente | — |

**Dobles de prueba.** En el backend, `AccountMailer` y `GoogleIdentityVerifier` se reemplazan con `@MockitoBean`: la prueba lee con `ArgumentCaptor` el token que recibiría el tutor por correo. En Android, `TestAppModule` (`src/sharedTest`) sustituye red y datos por un servidor simulado (`FakeBackend`) y Room en memoria, y lo comparten Robolectric y Espresso.

**Tareas del Worker en E2E.** El API no ejecuta db-scheduler. Las pruebas E2E llaman al servicio que invocaría la tarea (`WatchSessionService.openSession` para window-opened, `SafetyEventService.handleArrivalDeadline` para arrival-deadline, `detectSilentDevices` para device-silence-check). La ejecución real de las tareas se cubre en `VigilanceTasksTest` (Worker con Testcontainers).

## 4. Ambientes

| Ambiente | Uso | Datos |
|---|---|---|
| Local de pruebas automatizadas | Unidad, integración y E2E del API | Contenedor PostgreSQL efímero por clase de prueba |
| Emulador `Medium_Phone_API_37.0` (Android 17) | Espresso y prueba exploratoria | Servidor simulado (Espresso) o backend local |
| Local con Docker (`infrastructure/local`) | Prueba exploratoria de punta a punta | PostgreSQL y Mailpit en contenedores; API con perfil `dev` |
| QA / UAT | Regresión antes de liberar (SDD §2.4) | Pendiente de habilitar |

## 5. Criterios de calidad

| Métrica | Umbral | Medición |
|---|---|---|
| Pruebas automatizadas | 100 % aprobadas para liberar | Maven Surefire, Gradle |
| Cobertura backend | ≥ 80 % de instrucciones por módulo (aplicación ≥ 90 %) | JaCoCo (`mvn verify`) |
| Cobertura app Android | ≥ 80 % de instrucciones (`jacocoCoverageVerification` falla debajo) | JaCoCo sobre pruebas JVM y Robolectric |
| RF Must | Cada uno con al menos una prueba automatizada etiquetada | Matriz QA |
| Defectos | Ningún defecto crítico o alto abierto | Registro de defectos del reporte |

## 6. Gestión de defectos

Cada defecto se registra con: identificador, RF afectado, severidad (crítica, alta, media, baja), pasos, resultado esperado y obtenido, y versión. Se distingue **defecto del producto** de **defecto de la prueba** (datos o aserciones incorrectas): ambos se corrigen, pero solo el primero cuenta para el criterio de salida.

## 7. Riesgos de la estrategia

| Riesgo | Mitigación |
|---|---|
| Los requerimientos que dependen del modo menor (RF-017, RF-018, RF-036 en el dispositivo) y de RF-044 a RF-046 no tienen implementación | Se reportan como **no validables** en la matriz; no se dan por cubiertos con pruebas especificadas |
| El emulador en WSL es lento y comparte CPU con la compilación | Animaciones desactivadas, arranque en frío, pruebas sin esperas arbitrarias (ejecutores directos) |
| Las pruebas E2E dependen de la hora actual (ventanas de vigilancia) | Zona horaria elegida en tiempo de ejecución y ventana de 00:30 a 23:30 |
| La IDE (ECJ de VS Code) sobrescribe `target/classes` | Ejecutar siempre `mvn clean verify` antes de reportar |
