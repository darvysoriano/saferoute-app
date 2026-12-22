# Escenarios reproducibles

Escenarios de ubicación simulada del SDD §15.4: llegada, salida, salida no reportada, no llegada, sin conexión, permiso revocado y evento diferido.

Hay dos formas de reproducirlos:

| Forma | Cuándo usarla |
|---|---|
| Emulador con `adb emu geo fix <lon> <lat>` o rutas GPX | Para probar la app real, con sus geocercas de Play Services. |
| [`simulate_geofence.py`](simulate_geofence.py) | Para probar el backend sin emulador ni GPS. El script se comporta como la app del menor. |

## `simulate_geofence.py`

Simulador del modo Menor en Python 3.11 o posterior. Solo usa la biblioteca estándar: no tiene dependencias ni licencias que registrar.

### Qué simula

| Aspecto | Comportamiento | Fuente |
|---|---|---|
| Llegada | `GEOFENCE_DWELL` tras 60 s dentro del radio. | RF-030, SDD §5.5 (`setLoiteringDelay`) |
| Salida | `GEOFENCE_EXIT` al cruzar radio + 50 m, con la posición del cruce, como la app actual. La confirmación de 3 min corresponde al servidor. Con `--device-mode phone-confirm`, el teléfono espera 3 min y envía el EXIT solo si la lectura nueva sigue `OUTSIDE`, como el diseño anterior. | RF-032, SDD §5.5 («Diferencias con el diseño anterior»), §9.6 |
| Cola sin conexión | Cada evento se guarda primero en disco con su `eventId` (UUID v7) y la hora real del hecho. Se envía en lotes de hasta 100. | RF-036, SDD §5.5 |
| Reintentos | Espera exponencial con *jitter* completo (1, 2, 4… s, tope de 30 s). Respeta `Retry-After`. Reintenta fallos de red, 408, 425, 429 y 5xx. Ante un 401 renueva el token. Los eventos rechazados se descartan sin reintentar. | SDD §5.5, §7.8 |
| Deduplicación | Un reintento tras una respuesta perdida vuelve `duplicates`. El evento sale de la cola y no se duplica el aviso. | RF-037 |
| Validación local | Antes de encolar cada evento, el script revisa:<ul><li>la ventana de vigilancia (calculada con los horarios que recibe el dispositivo y la zona del destino, horario de verano incluido);</li><li>la antigüedad máxima de 7 días;</li><li>el reloj adelantado más de 2 min;</li><li>la clasificación de la lectura: `INSIDE` / `OUTSIDE` / `AMBIGUOUS` / `INSUFFICIENT_ACCURACY`, con margen máximo de 50 m e histéresis de 50 m.</li></ul>Imprime qué debería hacer el servidor. | ETS §1.4.3, SDD §8.2 |
| Verificación | Al terminar compara el historial del tutor (`GET /children/{childId}/events`) con lo que exige el PRD para el escenario. Sale con código 1 si no coincide. | PRD CA-03, CA-04 |

### Requisitos

- **Pila local:** `docker compose -f infrastructure/local/docker-compose.yml up -d`.
- **Worker en marcha:** sin él no se abren las sesiones de vigilancia y el script se detiene tras 90 s.
- **Mailpit:** el script lee de ahí el token de verificación del correo del tutor.
- **Aviso de privacidad publicado:** el perfil `dev` lo carga con `db/dev/R__dev_privacy_notice.sql`. Si falta, el script imprime el `INSERT` que hay que ejecutar.

### Uso

```bash
cd infrastructure/local/scenarios
python3 simulate_geofence.py setup                      # una vez: crea la cuenta del tutor
python3 simulate_geofence.py run full --replay          # llegada, salida y reingreso
python3 simulate_geofence.py run offline --replay --chaos-lost 0.5 --chaos-fail 0.3
python3 simulate_geofence.py run edge-jitter --replay   # histéresis: sin salida falsa
python3 simulate_geofence.py run outside-window         # solo historial, sin aviso
python3 simulate_geofence.py run brief-exit --replay    # sale menos de 3 min: sin alerta
python3 simulate_geofence.py status                     # estado, sin tokens
python3 simulate_geofence.py flush                      # envía lo que quedó en cola
```

Cada `run` crea un menor, un dispositivo vinculado y un destino nuevos, con la ventana abierta, y elimina el menor de la corrida anterior (`--keep-previous` lo conserva). Así ninguna lectura de una corrida previa decide la sesión nueva: el servidor usa la última ubicación conocida del menor en la verificación (RF-044).

| Escenario | Qué hace | Resultado que exige el PRD |
|---|---|---|
| `full` | Llega, se queda, sale más allá de radio + 50 m + precisión y regresa. | `ARRIVAL`, `DEPARTURE` y `RETURN`, con sus horas reales. |
| `offline` | Llega y sale sin conexión; reconecta al final. | `ARRIVAL` y `DEPARTURE` con la hora real del hecho, sin duplicados. |
| `edge-jitter` | Lecturas `AMBIGUOUS` junto al borde. Al final envía **a propósito** un EXIT con una lectura ambigua. | Solo `ARRIVAL`: la histéresis evita la salida falsa. |
| `outside-window` | DWELL 5 min antes de abrir la ventana. | Ningún evento de seguridad. |
| `brief-exit` | Sale 90 s y vuelve. | Solo `ARRIVAL` (CA-04: sin alerta si regresa antes de 3 min). **Hoy falla:** ver la discrepancia. |

**Opciones de `run`:**

| Opción | Efecto |
|---|---|
| `--replay` | Reproduce el escenario con horas pasadas y sin esperas, como un dispositivo que estuvo sin red. Sin la opción, corre en tiempo real: `full` tarda unos 7,5 min. |
| `--device-mode phone-confirm` | El teléfono confirma la salida a los 3 min antes de enviar el EXIT, como el diseño anterior del SDD. El valor por defecto, `app`, imita la app actual. |
| `--chaos-fail P` | Probabilidad de un 503 simulado en `POST /device/events`. |
| `--chaos-lost P` | Probabilidad de que la respuesta se pierda después de que el servidor procesó el lote. |
| `--seed N` | Hace reproducibles las fallas simuladas. |
| `--max-attempts N` | Número máximo de intentos por lote. |

**Estado:** se guarda en `~/.local/state/saferoute-sim/state.json` con permisos 0600 (cámbialo con `--state`). Contiene los tokens de la cuenta de prueba local y la cola. Los datos son sintéticos: correo `@example.test` y un punto público de la Ciudad de México. La salida muestra distancias, no coordenadas.

### Discrepancia detectada: nadie confirma los 3 min de una salida por geocerca (RF-032)

| Pieza | Qué hace |
|---|---|
| SDD §5.5, «Diferencias con el diseño anterior» | La confirmación de 3 min la hace el servidor (`departure-confirmation`, §9.6), no un `ExitConfirmationWorker` en el teléfono. |
| App (`GeofenceBroadcastReceiver`) | Cumple esa nota: envía el EXIT al cruzar radio + 50 m. |
| Servidor (`SafetyEventService.applyExit`) | Registra `DEPARTURE` de inmediato si la lectura es `OUTSIDE`. Su Javadoc todavía supone que el teléfono ya confirmó los 3 min. Solo las salidas que detecta la verificación (RF-044) pasan por `departure-confirmation`. |
| SDD §5.5, párrafo «Recepción» y árbol de paquetes | Todavía describen el `ExitConfirmationWorker` del diseño anterior. |

`run brief-exit --replay` lo reproduce contra el servidor real: una salida de 90 s produce `DEPARTURE` y `RETURN`, que el PRD CA-04 prohíbe. Con `--device-mode phone-confirm` el escenario pasa, lo que muestra dónde falta la confirmación.

Está registrada como O-10 en [TRAZABILIDAD](../../../docs/analysis/TRAZABILIDAD.md).

### Pruebas del script

```bash
python3 -m unittest -v test_simulate_geofence
```

Corren sin la pila local. Cubren:

- la clasificación con los vectores de la ETS (QA-GPS-05);
- la geometría;
- las ventanas, incluido el horario de verano;
- la validación local;
- la cola contra un servidor HTTP falso: sin conexión, reconexión en orden, respuesta perdida con duplicados, 429 con `Retry-After`, 503, rechazo, respuesta sin reconocer eventos y renovación del token;
- los dos modos del dispositivo.
