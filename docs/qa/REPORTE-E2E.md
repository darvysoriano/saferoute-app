# Reporte E2E — SafeRoute (RF-001 a RF-046)

| Campo | Valor |
|---|---|
| Documento | Reporte de validación E2E |
| Versión | 1.1 |
| Fecha de ejecución | 2026-11-23 |
| Responsable | QA Lead |
| Versión probada | Backend 0.1.0-SNAPSHOT · App `mx.saferoute.app.local` 0.1.0 (`localDebug`) |
| Relacionados | [Plan](PLAN-DE-PRUEBAS.md) · [Estrategia](ESTRATEGIA-DE-PRUEBAS.md) · [Matriz](MATRIZ-TRAZABILIDAD-QA.md) |

## 1. Resumen ejecutivo

**Todas las pruebas automatizadas aprobadas: 645 de 645** (corrida v1.1 del 2026-11-23, después de la preparación para producción). De los 42 requerimientos de RF-001 a RF-046, **22 quedan validados**, **18 validados en lo implementado** (parcial) y **2 no son validables** porque no están implementados (RF-045 y RF-046, ambos **Should**). Los tres **Must** que bloqueaban la liberación (RF-017, RF-018, RF-044) están implementados y validados; ver el [reporte técnico](../analysis/REPORTE-TECNICO-PRODUCCION.md). **La regla de bloqueo de la ETS §5.14.8 ya no aplica.**

No se encontraron defectos del producto en esta ejecución. Los fallos iniciales fueron de la prueba (datos o aserciones) o de la herramienta, y se corrigieron (§6).

| Suite | Herramientas | Pruebas | Aprobadas | Fallidas | Tiempo |
|---|---|---|---|---|---|
| Backend — dominio | JUnit 5 | 95 | 95 | 0 | — |
| Backend — aplicación | JUnit 5, Mockito, dobles en memoria | 216 | 216 | 0 | — |
| Backend — infraestructura | JUnit 5, Testcontainers (PostgreSQL 18.6) | 76 | 76 | 0 | — |
| Backend — API (integración) | JUnit 5, MockMvc, Testcontainers | 52 | 52 | 0 | — |
| **Backend — E2E API** | **RestAssured, Testcontainers, Mockito** | **16** | **16** | **0** | 17 s |
| Backend — Worker | JUnit 5, Testcontainers | 9 | 9 | 0 | — |
| Backend — arquitectura | ArchUnit | 4 | 4 | 0 | — |
| Android — JVM, contrato HTTP y Robolectric | JUnit 4, Mockito, MockWebServer, Robolectric, Hilt | 168 | 168 | 0 | — |
| **Android — E2E UI** | **Espresso, Hilt** (emulador API 37) | **9** | **9** | **0** | — |
| **Total** | | **645** | **645** | **0** | |

Cobertura de instrucciones (JaCoCo): dominio 81,5 %, aplicación 96,9 %, infraestructura 87,2 %, API 98,1 %, Worker 95,1 %; app Android 92,4 %. Todas superan el mínimo de 80 %.

## 2. Ambiente

| Elemento | Detalle |
|---|---|
| Sistema | Windows 11 con WSL2 (Ubuntu); Docker 29.9 |
| Backend | Java 25 (Temurin 25.0.5), Spring Boot 4, Maven 3.9; PostgreSQL 18.6 en contenedor efímero |
| App | Gradle 9.9 con el JBR de Android Studio; SDK de Windows (platform 37, build-tools 36) |
| Dispositivo | Emulador `Medium_Phone_API_37.0`, Android 17, x86_64, aceleración WHPX, animaciones desactivadas |
| Dobles | Correo y verificación de Google con `@MockitoBean`; servidor simulado `FakeBackend` en la app |

**Comandos.** `mvn -B clean verify` (backend completo, incluye E2E) · `gradlew :app:jacocoCoverageVerification` (pruebas JVM y cobertura) · `gradlew :app:connectedLocalDebugAndroidTest` (Espresso).

## 3. Escenarios E2E del API (RestAssured sobre HTTP real)

Servidor Spring Boot completo en un puerto aleatorio con PostgreSQL 18.6; cada escenario crea sus propios tutores por el API.

| ID | Escenario | RF | Verificaciones clave | Resultado |
|---|---|---|---|---|
| E2E-AUT-01 | Registro con correo | RF-001, RF-005, RF-010 | 201 con tokens y `no-store`; grupo propio con rol owner; 409 AUT-004 duplicado; 400 VAL-001 contraseña sin números; 403 PRV-001 aviso anterior | Aprobado |
| E2E-AUT-02 | Inicio de sesión y tokens | RF-001 | 401 AUT-001; rotación del refresh; reutilización → 401 AUT-003; logout 204; sin token → 401 | Aprobado |
| E2E-AUT-03 | Google | RF-002 | Cuenta nueva exige aviso (PRV-001); alta con correo verificado; segundo ingreso no crea cuenta; token falso → AUT-001 | Aprobado |
| E2E-AUT-04 | Verificación de correo | RF-003 | Alta de menor bloqueada (403 AUT-002); token del correo verifica (204); reutilizado → 400 AUT-006 | Aprobado |
| E2E-AUT-05 | Recuperación de contraseña | RF-004 | 202 aunque el correo no exista; reset con contraseña inválida → VAL-001; nueva contraseña funciona, la anterior no; sesiones revocadas | Aprobado |
| E2E-AUT-06 | Eliminación de cuenta | RF-006 | Con inicio de sesión reciente → 202; después no puede iniciar sesión | Aprobado |
| E2E-FAM-01 | Grupo familiar | RF-011, RF-012, RF-013 | Invitación con enlace; Jorge en dos grupos; invitación usada no se reutiliza; solo el owner revoca (FAM-003); revocado → FAM-004 | Aprobado |
| E2E-CHD-01 | Menor y dispositivo | RF-014, RF-015, RF-016, RF-019 | Alta y edición; código con QR PNG; vinculación; el segundo dispositivo invalida al primero (401); código inválido DEV-001; desvinculación y baja (404 CHD-001) | Aprobado |
| E2E-DST-01 | Destinos | RF-020 a RF-028 | Radio fuera de rango VAL-001; hora esperada fuera de la ventana DST-003; sincronización pending → synced al confirmar el dispositivo; límite de 10 (DST-002); un pausado no cuenta; edición y borrado | Aprobado |
| E2E-EVT-01 | Watch session con dos tutores | RF-030 a RF-033, RF-036 a RF-039 | Llegada; reenvío duplicado; segunda lectura sin evento nuevo; salida fuera del radio + histéresis; regreso; historial ARRIVAL → DEPARTURE → RETURN; ambos tutores reciben los avisos; salida con prioridad high; marcar leída | Aprobado |
| E2E-EVT-02 | No llegada | RF-034, RF-053 | Al vencer el plazo, NO_ARRIVAL con prioridad high; llegada posterior → LATE_ARRIVAL; aviso de LATE_ARRIVAL omitido (`skipped`) por la preferencia del tutor | Aprobado |
| E2E-DEV-01 | Estado del dispositivo y panel | RF-040 a RF-043, RF-052, RF-055 | Permiso reducido → PERMISSION_REVOKED; batería baja una sola vez; 45 min sin latido → DEVICE_OFFLINE; panel con permiso y batería; estadísticas por semana; filtro del historial | Aprobado |
| E2E-CFG-01 | Configuraciones | RF-053, RF-054, RF-060, RF-061 | Aviso público; consentimiento pendiente; versión anterior → PRV-001; perfil; prioridad por defecto (salida sí, llegada no); cambio guardado; tipo no configurable → 400; destino ajeno → DST-001; registro y retiro de token push | Aprobado |
| E2E-CHD-02 | Renovación del token del dispositivo (v1.1) | RF-015, RF-016 | El refresh rota el par (`no-store`) y el nuevo token accede a `/device/geofences`; reutilizar el token anterior → 401 AUT-003 y se revoca la familia | Aprobado |
| E2E-VER-01 | Ciclo de verificación por HTTP (v1.1) | RF-044, RF-041 | Registro del token FCM (204; inválido → 422 NTF-001); `verification-due` crea la solicitud; `POST /device/locations` (202) dentro del radio registra la llegada con `detectedBy = verification` y cumple la solicitud; coordenada inválida → 400 VAL-001; el plazo vencido después de la respuesta → ANSWERED | Aprobado |
| E2E-OPS-01 | Mantenimiento de particiones (v1.1) | — (RNF) | `ensure_monthly_partitions(n)` crea las particiones futuras de `device_event` y `location_sample` y es idempotente | Aprobado |

**Tareas del Worker.** El API no ejecuta db-scheduler: los escenarios disparan la apertura de la ventana, el plazo de llegada y la detección de silencio llamando al servicio de la tarea. La ejecución programada real está cubierta por `VigilanceTasksTest` (Worker con Testcontainers).

## 4. Escenarios E2E de interfaz (Espresso en el emulador)

App real con Hilt; la red y la base de datos se sustituyen por el servidor simulado y Room en memoria.

| Prueba | Flujo | RF | Resultado | Tiempo |
|---|---|---|---|---|
| `registro_avisoYConsentimiento_llegaAInicio` | Regla de contraseña, aceptación del aviso, consentimiento pendiente, Inicio con «Hoy: 3 eventos» | RF-001, RF-005, RF-010, RF-060, RF-061 | Aprobado | 2,4 s |
| `inicioDeSesion_erroresYEntrada` | Credenciales incorrectas muestran el mensaje; correctas entran a Inicio | RF-001 | Aprobado | 2,2 s |
| `recuperacionDeContrasena_muestraElAviso` | Aviso de enlace enviado | RF-004 | Aprobado | 1,3 s |
| `variosGrupos_seEligeUno` | Selector de grupo y entrada a Inicio | RF-013 | Aprobado | 1,5 s |
| `panelEHistorial` | Conteos de hoy, estadísticas por mes, historial con la llegada | RF-043, RF-052, RF-055 | Aprobado | 1,6 s |
| `menores_altaYCodigoDeVinculacion` | Alta por diálogo y código K7Q2M9 con QR | RF-014, RF-015 | Aprobado | 2,7 s |
| `destinos_altaPorCoordenadasYPausa` | Pausa; alta con coordenadas y menor asignado | RF-020 a RF-025 | Aprobado | 2,5 s |
| `ajustes_preferenciasGrupoYCierreDeSesion` | Cambio de preferencia, revocación de Jorge, cierre de sesión | RF-012, RF-053 | Aprobado | 4,4 s |
| `ChildModeEspressoTest.vinculacion_muestraElAvisoPermanenteYElAsistente` (v1.1) | Modo menor: código de vinculación, aviso permanente y primer paso del asistente de permisos | RF-015, RF-017, RF-018 | Aprobado | — |

## 5. Prueba exploratoria contra el backend real

Ejecutada el 2026-11-14 (prompt #22) en el mismo emulador, con PostgreSQL y Mailpit en Docker y el API en perfil `dev`. Se completó el flujo: registro → consentimiento → Inicio con estadísticas → alta de menor → código de vinculación con QR del servidor → destino «Pendiente de sincronizar» → ajustes con preferencias. Sin fallos en logcat. La verificación del correo se hizo con el enlace recibido en Mailpit, porque la app aún no abre ese enlace.

## 6. Hallazgos de la ejecución

| ID | Tipo | Descripción | Estado |
|---|---|---|---|
| H-QA-01 | Herramienta | RestAssured 5.5.7 falla (NullPointerException en Groovy) con Groovy 5.0.8 del BOM de Spring Boot 4; se usa RestAssured 6.0.1 | Resuelto |
| H-QA-02 | Prueba | La salida se enviaba en el centro del destino; el servidor exige la lectura fuera del radio más 50 m de histéresis (RF-032), como manda el SDD | Resuelto (dato de prueba) |
| H-QA-03 | Prueba | El latido exige `isPreciseLocation`, `isBatteryOptimizationExempt` y `appliedConfigVersion` según el contrato | Resuelto (dato de prueba) |
| H-QA-04 | Prueba | La alerta de permiso revocado se emite al reducir el permiso, no con el primer latido; la prueba reporta primero `always` | Resuelto (dato de prueba) |
| H-QA-05 | Prueba | La prioridad de las notificaciones viaja en minúsculas (`high`) | Resuelto (aserción) |
| H-QA-06 | Prueba | El selector de Espresso para campos de `TextInputLayout` era ambiguo; se escribe con una acción sobre el layout | Resuelto |
| H-QA-07 | Ambiente | El emulador dejó de responder durante una corrida; se reinició en frío y la corrida completa pasó | Riesgo de estabilidad |
| H-QA-08 | Ambiente | La extensión Java de VS Code (ECJ) escribe clases con errores en `target/classes`; siempre `mvn clean verify` | Riesgo conocido |

## 7. Requerimientos no validados y riesgos

| RF | Pri. | Motivo | Riesgo |
|---|---|---|---|
| RF-045 | Should | Canal WebSocket no implementado | Inicio no se actualiza en vivo |
| RF-046 | Should | Historial de ubicaciones puntuales no implementado | — |

Además, 18 RF están validados solo en lo implementado (detalle en la [matriz](MATRIZ-TRAZABILIDAD-QA.md)). Lo más relevante: la detección en el teléfono de llegada, salida y cola offline (RF-030, RF-032, RF-036) se validó en el servidor con eventos simulados, porque el modo menor todavía no registra geocercas en el teléfono (sí la verificación de RF-044); RF-035 no solicita una ubicación fresca por FCM; la app no ofrece inicio con Google (RF-002).

## 8. Recomendación

**Liberable, sujeto a las condiciones operativas del [reporte técnico](../analysis/REPORTE-TECNICO-PRODUCCION.md) §6** (645 pruebas aprobadas, ningún Must pendiente). *(v1.0 recomendaba no liberar por RF-017, RF-018 y RF-044, ya implementados.)* Siguientes pasos:

1. Implementar en el teléfono la detección por geocercas (RF-030, RF-032, RF-036) y el WebSocket (RF-045).
2. Agregar una corrida de Espresso contra el backend local en Docker (hoy la UI se prueba con el servidor simulado y el backend real solo de forma exploratoria).
3. Integrar `mvn verify` y las pruebas de Android en CI, con el emulador administrado por Gradle, para no depender del emulador de escritorio.
