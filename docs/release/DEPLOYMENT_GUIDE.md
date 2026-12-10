# Guía de despliegue — SafeRoute Android

| Campo | Valor |
|---|---|
| Documento | Guía de generación, firma, verificación y distribución de la app |
| Versión | 1.0 (app 1.0.0, `versionCode` 10000) |
| Fecha | 2026-11-24 |
| Relacionados | [CHANGELOG](../../CHANGELOG.md) · [Notas de versión](RELEASE_NOTES.md) · [SDD §15–16](../sdd/SDD-SafeRoute.md) · [Reporte técnico](../analysis/REPORTE-TECNICO-PRODUCCION.md) |

## 1. Requisitos

| Elemento | Versión |
|---|---|
| JDK | 17 o superior; el JBR de Android Studio sirve |
| Android SDK | Platform 37 y build-tools 36 |
| Gradle | 9.9 (`gradle` o Android Studio) |
| Backend | API y Worker 1.0.0 desplegados con el perfil `prod`; ver el [reporte técnico §6](../analysis/REPORTE-TECNICO-PRODUCCION.md) |

Todos los comandos se ejecutan desde `android/`.

## 2. Versionado

- La versión vive en `android/gradle.properties`: `saferoute.versionName=MAYOR.MENOR.PARCHE`.
- `versionCode` se calcula como `mayor·10000 + menor·100 + parche` (1.0.0 → 10000, 1.2.3 → 10203), así que siempre crece.
- El build falla si la versión no tiene tres partes o si el menor o el parche pasan de 99.
- Para una recompilación de la misma versión se fuerza con `-Psaferoute.versionCode=10001`.

Para publicar una versión:

1. Sube `saferoute.versionName` en `android/gradle.properties` según SemVer.
2. Pasa la sección «Sin publicar» del [CHANGELOG](../../CHANGELOG.md) a la versión nueva con su fecha.
3. Etiqueta el commit: `git tag v1.0.0`.

## 3. Firma

La app se firma con una **llave de subida (upload key)**.

- **Recomendado: Google Play App Signing.** Google guarda la llave de la app y nosotros solo la de subida. Si la llave de subida se pierde o se filtra, Google la reemplaza.
- **Sin Play App Signing:** perder la llave impide publicar actualizaciones para siempre.

### 3.1 Crear la llave de subida (una sola vez)

La crea el responsable de releases en su equipo, nunca en la CI ni en el repositorio:

```bash
keytool -genkeypair -v -keystore saferoute-upload.jks -storetype PKCS12 \
  -alias saferoute-upload -keyalg RSA -keysize 4096 -validity 10000 \
  -dname "CN=SafeRoute, O=<organización>, C=MX"
```

- Guarda el `.jks` y sus contraseñas en el gestor de secretos de la organización, con una copia de respaldo cifrada.
- Registra en el gestor la huella SHA-256 (`keytool -list -v -keystore saferoute-upload.jks`).

### 3.2 Darle la llave al build

El build busca la llave en este orden:

1. Archivo indicado con `-Psaferoute.keystoreProperties=<ruta>`.
2. `android/keystore.properties`, que git ignora.
3. Variables de entorno `SAFEROUTE_UPLOAD_STORE_FILE`, `SAFEROUTE_UPLOAD_STORE_PASSWORD`, `SAFEROUTE_UPLOAD_KEY_ALIAS` y `SAFEROUTE_UPLOAD_KEY_PASSWORD` (para la CI).

El formato del archivo está en [`android/keystore.properties.example`](../../android/keystore.properties.example). Sin llave, el release se genera **sin firmar**: se puede inspeccionar, pero no instalar.

> El equipo de desarrollo tiene una llave **de prueba** en `%USERPROFILE%\.saferoute\` (`upload-test.jks`, CN «SafeRoute Test Upload»). Sirvió para verificar este flujo. **No se usa para publicar**: un APK firmado con ella no podría actualizarse con la llave real.

## 4. R8 y ProGuard

- El release usa R8 en modo completo (`minifyEnabled`), elimina los recursos que no se usan (`shrinkResources`) y no es depurable.
- Las reglas propias están en [`app/proguard-rules.pro`](../../android/app/proguard-rules.pro):

| Regla | Motivo |
|---|---|
| `-keep` de las clases `*Dto` y `*Dtos$*` (campos y constructor) | Moshi lee y escribe los cuerpos del API por reflexión. Sin la regla, las peticiones salen vacías. |
| `-keepattributes Signature, InnerClasses, …` | Tipos genéricos de las listas en los DTO y de `Call<T>` en Retrofit. |
| `-assumenosideeffects` sobre `Log.v`, `Log.d`, `Log.i` | Sin registros de depuración en release (RNF-SEG-08). |
| `SourceFile` y `LineNumberTable` | Las trazas de fallos se pueden leer con el mapping. |

Cada build deja `app/build/outputs/mapping/<variante>/mapping.txt`. **Guárdalo junto con el artefacto de esa versión**: Play Console lo acepta en «App bundle explorer», y sin él las trazas quedan ofuscadas.

Si agregas un DTO, nómbralo `*Dto` o ponlo dentro de una clase `*Dtos`, o agrega su regla.

## 5. Generar APK y AAB

### 5.1 Configuración por ambiente

| Ambiente | Sufijo del paquete | URL del API | Firebase |
|---|---|---|---|
| `local` | `.local` | `http://10.0.2.2:8080/api/v1/` (emulador; HTTP solo para 10.0.2.2) | Opcional |
| `qa`, `uat` | `.qa`, `.uat` | `-Psaferoute.<ambiente>.apiBaseUrl=https://…/api/v1/` | `app/src/<ambiente>/google-services.json` |
| `prod` | — | `-Psaferoute.prod.apiBaseUrl=https://…/api/v1/` | `app/src/prod/google-services.json` |

- **URL:** cada ambiente también necesita `tilesBaseUrl`. `verifyReleaseUrls` detiene un release de `qa`, `uat` o `prod` si falta alguna de las dos URL o si no es HTTPS.
- **Firebase:** sin `google-services.json`, la app funciona pero no recibe avisos push (el tutor los ve en Eventos al abrirla). El archivo no se versiona.
- **Google:** para iniciar sesión con Google hay que pasar `-Psaferoute.googleServerClientId=<client-id-web>.apps.googleusercontent.com`. Sin él, el botón no aparece.

### 5.2 Comandos

```bash
# Producción: AAB para Google Play y APK para instalación directa (piloto)
gradle :app:bundleProdRelease :app:assembleProdRelease \
  -Psaferoute.keystoreProperties=/ruta/segura/keystore.properties \
  -Psaferoute.prod.apiBaseUrl=https://api.<dominio>/api/v1/ \
  -Psaferoute.prod.tilesBaseUrl=https://tiles.<dominio>/ \
  -Psaferoute.googleServerClientId=<client-id-web>
```

| Artefacto | Ruta | Tamaño (1.0.0) |
|---|---|---|
| AAB | `app/build/outputs/bundle/prodRelease/app-prod-release.aab` | 5.4 MB |
| APK | `app/build/outputs/apk/prod/release/app-prod-release.apk` | 4.9 MB |
| Mapping | `app/build/outputs/mapping/prodRelease/mapping.txt` | — |

Para el ambiente local (emulador y backend del equipo): `gradle :app:assembleLocalRelease -Psaferoute.keystoreProperties=…`.

## 6. Verificación antes de publicar

### 6.1 Automática

```bash
gradle :app:testLocalDebugUnitTest :app:jacocoCoverageVerification   # JVM y Robolectric, ≥ 80 %
gradle :app:testLocalDebugUnitTest -ProbolectricSdk=34                # Android 14
gradle :app:testLocalDebugUnitTest -ProbolectricSdk=35                # Android 15
gradle :app:testLocalDebugUnitTest -ProbolectricSdk=36                # Android 16
gradle :app:connectedLocalDebugAndroidTest                            # Espresso en dispositivo
```

`RobolectricSdkTest` falla si la matriz no corre con el nivel de API pedido.

### 6.2 Artefacto firmado

```bash
apksigner verify --verbose --print-certs app/build/outputs/apk/prod/release/app-prod-release.apk
aapt2 dump badging app/build/outputs/apk/prod/release/app-prod-release.apk | grep -E "package|targetSdk"
```

Debe mostrar:

- `Verified using v3 scheme: true`.
- El DN de la llave de subida, **no** «SafeRoute Test Upload».
- El `versionCode` esperado y `targetSdkVersion:'36'`.

### 6.3 Prueba de humo en dispositivo (Android 14, 15, 16 y 17)

Instala con `adb install -r app-prod-release.apk` y comprueba:

1. La app abre sin cerrarse.
2. Registro o inicio de sesión. Al entrar a Inicio pide el permiso de notificaciones.
3. Inicio muestra los conteos.
4. Alta de un menor y de un destino.
5. Al tocar un aviso push se abre Eventos.
6. En otro teléfono, el modo menor vincula con el QR, pide los cuatro permisos y muestra el aviso permanente.
7. Atrás regresa a Inicio y cierra la app desde Inicio.

### 6.4 Cambios de comportamiento revisados

| Versión | Cambio | Estado en la app |
|---|---|---|
| Android 14 (34) | El servicio en primer plano exige un tipo | `SystemForegroundService` declara `location` y la app tiene `FOREGROUND_SERVICE_LOCATION` |
| Android 14 | `PendingIntent` mutable con intent implícito prohibido | Los mutables (geocercas) son explícitos; los de notificaciones son `FLAG_IMMUTABLE` |
| Android 14 | Receptores registrados en código deben declarar exportación | No hay receptores en código; los del manifiesto declaran `exported` |
| Android 13+ | `POST_NOTIFICATIONS` en tiempo de ejecución | El tutor lo pide en Inicio; el menor, en el asistente (RF-017) |
| Android 15 (35) | Edge-to-edge obligatorio al apuntar a 35+ | `activity_main` aplica los márgenes con `fitsSystemWindows` |
| Android 16 (36) | Atrás predictivo activo por defecto y sin opción de desactivar edge-to-edge | La navegación usa `OnBackPressedDispatcher` con `NavHostFragment`; no hay `onBackPressed()` propio |
| Android 16 | En pantallas grandes se ignoran orientación y redimensionado | El manifiesto no fija orientación |
| Android 17 (37) | La app apunta a 36, así que no le aplican los cambios para apps con `targetSdk` 37 | Probada en el emulador API 37 (Espresso y prueba de humo del release) |

## 7. Distribución

1. **Google Play** (recomendado):
   - Crea la app con el paquete `mx.saferoute.app` y activa Play App Signing.
   - Sube el AAB a la pista de **pruebas internas** y después a pruebas cerradas para el piloto de 20 familias (ETS §5.14.2).
   - Llena la declaración de **ubicación en segundo plano**: el uso es mostrar al tutor la llegada y la salida del menor en las ventanas configuradas. El aviso permanente de RF-018 sirve como evidencia en el video de revisión.
   - Llena la declaración de seguridad de datos con la ubicación y el correo, ambos cifrados en tránsito.
2. **Instalación directa** (piloto sin Play): comparte el APK firmado por un canal controlado. En el teléfono hay que permitir «instalar apps desconocidas». Las actualizaciones deben ir firmadas con la misma llave.

Antes de publicar, el backend de producción debe cumplir las condiciones del [reporte técnico §6](../analysis/REPORTE-TECNICO-PRODUCCION.md):

- Clave JWT en el gestor de secretos.
- Puerto 9091 cerrado.
- URL HTTPS final (dominio pendiente, PT-06).

## 8. Reversión

- **Play**: detén el lanzamiento escalonado y vuelve a publicar el AAB anterior con un `versionCode` **mayor** (por ejemplo 10001 con el código de 1.0.0). Play no acepta códigos menores.
- **Instalación directa**: no se puede bajar de versión sin desinstalar, y desinstalar borra la vinculación del menor. Publica una corrección con un `versionCode` mayor.
- **Backend**: las migraciones de Flyway solo avanzan. Una reversión de la API debe ser compatible con el esquema actual.

## 9. Lista de verificación

- [ ] `saferoute.versionName` actualizado y CHANGELOG con la fecha.
- [ ] Pruebas JVM, matriz 34/35/36 y Espresso en verde; cobertura ≥ 80 %.
- [ ] AAB y APK firmados con la llave de subida real (`apksigner verify`).
- [ ] URL HTTPS de producción, `google-services.json` de prod y client ID de Google configurados.
- [ ] `mapping.txt` archivado con el artefacto.
- [ ] Prueba de humo (§6.3) en Android 14, 15, 16 y 17.
- [ ] Backend de producción listo (reporte técnico §6).
- [ ] Etiqueta `vX.Y.Z` en git.
