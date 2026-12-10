# Changelog

Todos los cambios relevantes de SafeRoute. El formato sigue [Keep a Changelog](https://keepachangelog.com/es-ES/1.1.0/) y el proyecto usa [versionado semántico](https://semver.org/lang/es/). La versión de la app Android está en `android/gradle.properties` (`saferoute.versionName`); su `versionCode` se calcula como mayor·10000 + menor·100 + parche.

## [Sin publicar]

Nada todavía.

## [1.0.0] — 2026-11-24

Primera versión instalable de la app Android (`versionCode` 10000) y del backend.

### Agregado

- **App del tutor**:
  - Inicio de sesión con correo o con Google, registro y aviso de privacidad (RF-001 a RF-006, RF-060, RF-061).
  - Grupo familiar: invitar por enlace, aceptar la invitación, revocar tutores y renombrar el grupo (RF-010 a RF-013).
  - Menores, con código y QR de vinculación (RF-014 a RF-019).
  - Destinos con horarios, tolerancia y pausa (RF-020 a RF-028).
  - Inicio con estadísticas (RF-043, RF-055) e historial con filtros (RF-051, RF-052).
  - Eventos: bandeja de avisos con su estado de lectura (RF-038 a RF-040).
  - Ajustes: preferencias de aviso, cambio de grupo y eliminación de la cuenta (RF-053, RF-054).
- **Modo menor**:
  - Vinculación por código o QR (RF-015).
  - Asistente de permisos (RF-017) y aviso permanente de que la ubicación se usa (RF-018).
  - Geocercas de llegada y salida (RF-030, RF-032) y cola de eventos sin conexión (RF-036).
  - Latido cada 15 minutos (RF-040 a RF-042) y respuesta a las verificaciones de ubicación (RF-044).
- **Navegación**: Navigation Component, con deep links `saferoute://` para la notificación push, los enlaces del correo, las invitaciones y el QR de vinculación.
- **Backend**:
  - API REST con OpenAPI 3.1.
  - Worker con tareas programadas: apertura y cierre de ventanas, no llegada, verificación cada 20 minutos, avisos FCM y mantenimiento de particiones.
  - PostgreSQL 18 con Flyway.
- **Distribución**:
  - Release con R8 (reducción, optimización y ofuscación) y reducción de recursos.
  - Firma v3 con una llave de subida que vive fuera del repositorio.
  - Versionado automático.
  - URL por ambiente, con un bloqueo que impide generar un release con URL de ejemplo o con HTTP.
  - APK y Android App Bundle.
- **Documentación**: `docs/release/DEPLOYMENT_GUIDE.md`, `docs/release/RELEASE_NOTES.md` y `docs/analysis/REPORTE-TECNICO-PRODUCCION.md`.

### Cambiado

- La app pide `POST_NOTIFICATIONS` al entrar a Inicio en Android 13 o posterior.
- Se retiran de la app MapLibre y ACRA, que aún no se usaban: el APK de release baja de 55 MB a 4.9 MB. MapLibre vuelve cuando se integre el mapa del editor de destinos (SDD §11).
- El release ya no registra mensajes de depuración: R8 elimina `Log.v`, `Log.d` y `Log.i`.
- Los esquemas anidados del OpenAPI tienen nombres únicos (`InboxEntry`, `HistoryItem`, `PreferenceItem`, `AuthTokens`, …). El JSON que envía el API no cambia.

### Corregido

- **Release con R8**: los cuerpos JSON salían vacíos (`{}`) porque R8 quitaba los campos que Moshi lee por reflexión. Se agregaron las reglas de conservación de los DTO.
- **Avisos del tutor**: no se mostraban en Android 13 o posterior porque nunca se pedía el permiso de notificaciones.
- **Notificación push**: al tocarla no se abría la app (faltaba el filtro de `saferoute://events`).
- **Geocercas**: el latido y la vinculación marcaban como aplicada una versión que nunca se había registrado.
- **Editor de destinos**: con la navegación nueva podía cerrarse durante el guardado y fallar.

### Seguridad

- **API**:
  - Límite de intentos en autenticación y vinculación (429 `AUT-005`).
  - Circuit breaker frente a FCM.
  - Clave JWT obligatoria fuera de `dev`.
  - Puerto de gestión separado en producción.
  - Timeouts de PostgreSQL.
- **Dispositivo**: tokens del dispositivo renovables con detección de reutilización.
- **Firma**: llaves y contraseñas fuera de git (`*.jks`, `*.keystore` y `keystore.properties` ignorados). Solo se versiona `keystore.properties.example`.

[Sin publicar]: https://github.com/darvysoriano/saferoute-app/compare/v1.0.0...HEAD
[1.0.0]: https://github.com/darvysoriano/saferoute-app/releases/tag/v1.0.0
