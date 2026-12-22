# T-003 · Editor de destino sobre mapa MapLibre con búsqueda de direcciones

| Campo | Valor |
|---|---|
| Requisitos | RF-020 (P0: crear el destino por búsqueda de dirección o selección en el mapa); RF-021 (radio de 100 a 1000 m, 150 por defecto); CU-03; CA-02 |
| Diseño | SDD §11 (Mapas y búsqueda), §5.4 tabla de pantallas («Editor de destino»), §7.6 (`GET /geocoding/search`, `GET /geocoding/reverse`), §13–14 (licencias) |
| Capas | API (proxy a Photon) y app Android (Java 17, vistas XML, ViewBinding, MVVM, Hilt) |
| Prioridad | P0 por RF-020. El flujo actual funciona, pero la experiencia no cumple RF-020. |
| Estimación | `[PENDIENTE DE CONFIRMAR]`. Si el equipo lo prefiere, se puede dividir en **T-003a** (proxy del backend) y **T-003b** (pantalla). |
| Estado | Por hacer |

## 1. Contexto

RF-020 pide crear el destino «por búsqueda de dirección o selección en el mapa». El SDD §5.4 describe la pantalla con «mapa MapLibre, búsqueda de dirección (Photon vía API) y control del radio con vista previa del círculo». Hoy el tutor **escribe la latitud y la longitud a mano**. El propio SDD lo reconoce: «La ubicación se escribe en coordenadas hasta integrar MapLibre y Photon (§11)».

| Evidencia | Estado actual |
|---|---|
| `android/.../feature/destinations/ui/DestinationEditorFragment.java`, `res/layout/fragment_destination_editor.xml` | Campos de texto `latitude_layout` y `longitude_layout`, un campo `address` libre y un `Slider` `radius_slider`. Sin mapa. |
| `android/.../feature/destinations/data/DestinationForm.java` | Valida RF-021 a RF-024 y recibe la latitud y la longitud como `String`. |
| `android/gradle/libs.versions.toml` | `maplibre = "13.7.1"` (`org.maplibre.gl:android-sdk`) está declarado, pero **`app/build.gradle` no lo usa**. |
| `android/app/build.gradle` | `TILES_BASE_URL` por ambiente (local `http://10.0.2.2:3000/`). |
| `android/.../shared/map/package-info.java` | Solo el Javadoc «MapViewFactory y GeofenceOverlay sobre MapLibre». Sin clases. |
| `backend/saferoute-infrastructure/.../geocoding/package-info.java` | Solo el Javadoc del adaptador Photon. Sin clases. No existe `GET /api/v1/geocoding/*` en [`openapi.yaml`](../api/openapi.yaml). |
| `Errors.Geocoding.UNAVAILABLE` (`GEO-001`) | Ya está en el catálogo. |
| `infrastructure/local/docker-compose.yml` | Servicios `martin` (teselas) y `photon` (perfil `geo`), y la variable `SAFEROUTE_GEOCODING_BASE_URL`. |

## 2. Alcance

### Parte A: backend, proxy de geocodificación (SDD §11.2)

1. **Aplicación:**
   - Puerto `Geocoder` con `search(String query, @Nullable Coordinates near)` y `reverse(Coordinates)`.
   - Record `AddressSuggestion(name, address, latitude, longitude)`.
   - `GeocodingService` que valida la consulta (3 a 200 caracteres) con `Result<T>`.
2. **Infraestructura:** `PhotonGeocoder` (cliente HTTP) contra `SAFEROUTE_GEOCODING_BASE_URL`:
   - Parámetros `lang=es` y `bbox` de México.
   - Tiempo de espera corto.
   - Caché Caffeine de 24 h (Caffeine ya se usa en el límite de `/device/pair`).
   - Ante un fallo o un tiempo agotado, `SemanticException(GEO-001)`.
   - Resilience4j, como dice el SDD: verificar la licencia (Apache 2.0) y registrarla en el SDD §13–14 **antes** de agregarlo. Si no se agrega, basta un tiempo de espera simple.
3. **API:** `GeocodingController`, con un tutor autenticado:
   - `GET /api/v1/geocoding/search?q=&lat=&lon=`
   - `GET /api/v1/geocoding/reverse?lat=&lon=`
   - Respuesta: lista de `AddressSuggestionResponse`.
   - Límite de peticiones por tutor `[PENDIENTE DE CONFIRMAR]` (propuesta: 30 por minuto).
   - Ejemplos en `openapi/examples.json`. Regenerar `openapi.yaml`.
4. **Privacidad:** no registrar en logs el texto buscado ni las coordenadas (RNF-SEG-08). Photon es autoalojado, así que la consulta no sale a terceros (RNF-PRI-06).

### Parte B: Android, pantalla del editor

1. **Dependencia:** `implementation libs.maplibre` en `app/build.gradle`. La licencia es BSD-2 y ya figura en el SDD §11.1 y §13.2.
2. **`shared/map`:**
   - `MapViewFactory`: crea el `MapView` con el estilo `TILES_BASE_URL + "style.json"` y lo enlaza al ciclo de vida del Fragment (`onStart`/`onStop`/`onDestroyView`).
   - `GeofenceOverlay`: dibuja el círculo del radio con una capa GeoJSON (polígono de 64 vértices calculado en la app) y el marcador del centro.
   - Una interfaz `MapController` que el Fragment usa, para poder sustituirla en las pruebas (MapLibre necesita bibliotecas nativas que Robolectric no carga).
3. **`feature/destinations/ui`:**
   - **Mapa** en la parte superior del editor, con el marcador del centro.
   - **Cámara inicial:**
     - Al editar, el destino guardado.
     - Al crear, la última ubicación conocida del teléfono del tutor si ya tiene permiso. **No se pide permiso solo para esto.**
     - Si no la hay, el centro de la Ciudad de México.
   - **Selección en el mapa:** una pulsación larga o mover el mapa bajo un marcador fijo `[PENDIENTE DE CONFIRMAR]` fija el centro. Después se llama a `reverse` para proponer la dirección; si falla, se deja el campo de dirección vacío y editable.
   - **Búsqueda:** campo con sugerencias (`MaterialAutoCompleteTextView` o `SearchView` de Material 3) que llama a `search` con *debounce* de 400 ms y al menos 3 caracteres, sesgada por la posición del mapa. Al elegir una sugerencia, se centra el mapa y se rellena la dirección.
   - **Radio:** el `Slider` existente (100–1000 m, paso de 10 m, 150 por defecto) actualiza el círculo en vivo y ajusta el zoom para que el círculo quepa.
   - **Coordenadas:** los campos de texto de latitud y longitud se retiran de la vista principal. `[PENDIENTE DE CONFIRMAR]`: si se conservan en una sección «Ingresar coordenadas» como alternativa accesible (TalkBack), lo que se recomienda.
   - **Errores:**
     - `GEO-001` → mensaje en `ErrorMessages`: «La búsqueda de direcciones no está disponible; selecciona el punto en el mapa».
     - Sin red → el mapa muestra el estado de error y se puede usar la entrada de coordenadas.
4. **`feature/destinations/data`:**
   - `GeocodingApi` (Retrofit) y `GeocodingDtos` (`AddressSuggestionDto`). Los nombres deben terminar en `*Dto` o vivir en `*Dtos`: R8 solo conserva esos.
   - Si la búsqueda se reutiliza en otro feature, el cliente sube a `core/`. Un feature no importa otro.
   - `DestinationForm` recibe la latitud y la longitud como `double` desde el mapa y mantiene la validación de rango.
5. **Accesibilidad:** el mapa lleva un `contentDescription` con la dirección elegida y el radio, y el resto de la pantalla es operable sin el mapa.

## 3. Fuera de alcance

- Google Maps SDK, Places o Mapbox v10+: prohibidos por licencia (CLAUDE.md, SDD §11.1).
- Generar `mexico.pmtiles` y el índice de Photon. Es operación (SDD §11.3) y `fetch-map-data.sh` sigue `[PENDIENTE DE CONFIRMAR]`.
- Mostrar el mapa en el tablero o en el historial (RF-046).
- Caché de teselas sin conexión en la app.
- Cambios en `POST`/`PUT` de destinos: el contrato no cambia.

## 4. Criterios de aceptación

| # | Dado | Cuando | Entonces |
|---|---|---|---|
| CA-1 | un tutor con un menor vinculado, en el editor | escribe «insurgentes sur 1234» y elige una sugerencia | el mapa se centra en ese punto, la dirección se rellena y el círculo de 150 m se dibuja |
| CA-2 | el editor abierto | el tutor selecciona un punto en el mapa | el centro se mueve allí y se propone la dirección del punto (reverse) |
| CA-3 | el editor con un centro elegido | el tutor mueve el control del radio a 400 m | el círculo se redibuja en vivo con 400 m y el texto del radio lo indica |
| CA-4 | un destino válido elegido en el mapa | el tutor guarda | se envía `POST /family-groups/{familyGroupId}/destinations` con las coordenadas del marcador y el radio, y el destino aparece activo (CA-02 del PRD) |
| CA-5 | Photon no responde | el tutor busca | se muestra el mensaje de `GEO-001` y aún puede elegir el punto en el mapa y guardar |
| CA-6 | un destino existente | el tutor lo edita | el mapa abre centrado en él, con su radio |
| CA-7 | un radio fuera de 100–1000 m (forzado por la API) | el tutor guarda | el servidor responde `VAL-…` y la app muestra el error de validación sin guardar (CA-02 del PRD) |
| CA-8 | el backend | recibe `GET /api/v1/geocoding/search` sin token, con un token de dispositivo o con `q` de menos de 3 caracteres | responde 401, 403 o 400 con `ProblemDetail` y su `code` |
| CA-9 | cualquier búsqueda | — | ni el log del API ni el de la app contienen el texto buscado ni coordenadas |

## 5. Pruebas que se escriben primero

| Prueba | Capa | Verifica |
|---|---|---|
| `GeocodingServiceTest.search_consultaCorta_devuelveErrorDeValidacion` | Aplicación | Validación de `q`. |
| `PhotonGeocoderTest.search_respuestaGeoJson_normalizaSugerencias` | Infraestructura (servidor HTTP simulado) | Mapeo de GeoJSON a `AddressSuggestion`, `lang=es` y `bbox`. |
| `PhotonGeocoderTest.search_photonCaido_lanzaGeo001` | Infraestructura | CA-5 del lado del servidor. |
| `GeocodingControllerTest` / `GeocodingApiIntegrationTest` | API | CA-8 y el contrato. |
| `OpenApiExamplesTest` (existente) | API | Los ejemplos nuevos de `geocoding` son válidos. |
| `GeofenceOverlayTest.circlePolygon_radio150_verticesAMetrosDelCentro` | Android (JVM) | Geometría del círculo, con un error menor de 1 m. |
| `DestinationsViewModelTest.search_sugerenciaElegida_actualizaCentroYDireccion` | Android (Robolectric) | CA-1 con `FakeBackend`. |
| `DestinationsViewModelTest.search_geo001_muestraMensajeYPermiteMapa` | Android | CA-5. |
| `DestinationsViewModelTest.radius_cambio_actualizaEstadoDelCirculo` | Android | CA-3. |
| `GeocodingRepositoryTest` (MockWebServer) | Android | DTO, errores y *debounce*. |
| `TutorFlowEspressoTest.crearDestino_busquedaYMapa_guardaDestino` | Android (Espresso, con `MapController` falso en `TestAppModule`) | CA-4 de extremo a extremo. |

Agregar en `FakeBackend` las respuestas de `geocoding/search` y `geocoding/reverse`.

## 6. Implementación por capas

1. **Backend:**
   - Puerto y servicio en `application`.
   - `PhotonGeocoder` en `infrastructure/geocoding`.
   - `GeocodingController` y DTO `record` en `api`.
   - Propiedad `saferoute.geocoding.base-url` en `application.yml`, sin secretos.
   - Ejemplos y regeneración de `openapi.yaml`.
2. **Android:**
   - Dependencia MapLibre.
   - `shared/map` (`MapViewFactory`, `GeofenceOverlay`, `MapController`).
   - `feature/destinations/data` (`GeocodingApi`, `GeocodingDtos`, repositorio).
   - `DestinationsViewModel` y `DestinationsUiState` (centro, dirección, sugerencias, error), `DestinationEditorFragment` y su layout.
   - Textos en `res/values/strings.xml`, en español.
3. **R8:** `gradle :app:assembleLocalRelease` y una prueba manual en release, porque se agregan DTO y una biblioteca nativa. MapLibre trae sus reglas de *consumer*; verificar que la carga del estilo funcione con R8.

## 7. Documentación por actualizar

- **SDD:**
  - §5.4: quitar «La ubicación se escribe en coordenadas hasta integrar MapLibre y Photon».
  - §7.6: marcar `geocoding` como implementado.
  - §13–14: Resilience4j, si se agrega (MapLibre ya figura en §13.2).
  - Una fila en el historial.
- **ETS:**
  - §3: tabla de las operaciones `geocoding`.
  - §3.8: actualizar C-13 (endpoints no implementados).
  - Una fila en el historial.
- **TRAZABILIDAD:**
  - RF-020: endpoint, pantalla y pruebas. Quitar «la búsqueda de direcciones con Photon, `/geocoding/*`, sigue pendiente».
  - Una fila en el historial.
- **`docs/api/openapi.yaml`:** regenerado con `-Dopenapi.update=true`.
- **TREE.md:** los nuevos archivos.
- **Registro del prompt:** `docs/ai/prompts-history.md` y `docs/ai/generation-logs.md`.

## 8. Definición de terminado

- [ ] Backend: `mvn -B -ntp spotless:apply` y `mvn -B -ntp clean verify` pasan, y `OpenApiDocumentTest` coincide con el contrato regenerado.
- [ ] App: `gradle :app:testLocalDebugUnitTest :app:jacocoCoverageVerification` (cobertura ≥ 80 %) y `gradle :app:connectedLocalDebugAndroidTest` pasan.
- [ ] `gradle :app:assembleLocalRelease` compila, y en release la búsqueda devuelve sugerencias, lo que prueba que R8 conserva los DTO.
- [ ] Prueba manual en el emulador con `docker compose --profile geo up` (Martin y Photon locales): crear un destino con búsqueda y otro con selección en el mapa.
- [ ] Ninguna dependencia de pago o *source-available*. Licencias registradas en el SDD §13–14.
- [ ] La documentación de la §7 está actualizada y el estado se refleja en [`README.md`](README.md).
- [ ] Commit con `RF-020` en el scope. Formato `[PENDIENTE DE CONFIRMAR]`; solo cuando se pida.

## 9. Preguntas abiertas

- **Gesto para fijar el centro:** pulsación larga o marcador fijo con el mapa en movimiento. `[PENDIENTE DE CONFIRMAR]` con diseño.
- **Entrada de coordenadas:** ¿se conserva como alternativa accesible? Se recomienda que sí. `[PENDIENTE DE CONFIRMAR]`
- **Límite de peticiones del proxy:** cuántas por tutor y por minuto. `[PENDIENTE DE CONFIRMAR]`
- **Atribución de OpenStreetMap:** el estilo de Protomaps la incluye. Confirmar que el aviso «© OpenStreetMap» es visible en la pantalla, como exige ODbL.
