#!/usr/bin/env python3
"""Simulador del modo Menor: eventos de geocerca contra el API local de SafeRoute.

Reproduce lo que hace la app del menor sin emulador ni GPS (SDD §5.5, CLAUDE.md §5):

- Llegada: ``GEOFENCE_DWELL`` tras 60 s dentro del radio (``setLoiteringDelay``, RF-030).
- Salida: ``GEOFENCE_EXIT`` al cruzar radio + 50 m, como la app actual; la confirmación de 3 min
  corresponde al servidor (SDD §5.5, «Diferencias con el diseño anterior»; RF-032). Con
  ``--device-mode phone-confirm`` el teléfono confirma a los 3 min, como el diseño anterior.
- Cola sin conexión: cada evento se guarda primero en disco con su ``eventId`` y su hora real, y
  se envía por lotes de hasta 100 con reintento exponencial; el servidor deduplica (RF-036, RF-037).
- Validación local antes de enviar: ventana de vigilancia, antigüedad máxima (7 días), reloj
  adelantado (2 min) y clasificación de la lectura con margen e histéresis (ETS §1.4.3).

Al terminar compara el historial del tutor (``GET /children/{childId}/events``) con lo que exige
el PRD para el escenario y sale con código 1 si no coincide.

Uso rápido (pila local de ``infrastructure/local`` levantada, incluido el Worker)::

    python3 simulate_geofence.py setup        # una vez: cuenta del tutor
    python3 simulate_geofence.py run full --replay
    python3 simulate_geofence.py run offline --replay --chaos-lost 0.5
    python3 simulate_geofence.py run brief-exit --replay   # expone la falta de confirmación (RF-032)

Solo usa datos sintéticos (correo ``@example.test`` y un punto público de la Ciudad de México).
El archivo de estado guarda los tokens de esa cuenta de prueba local con permisos 0600.
"""

from __future__ import annotations

import argparse
import json
import math
import os
import random
import re
import secrets
import sys
import time
import urllib.error
import urllib.parse
import urllib.request
import uuid
from dataclasses import dataclass, field
from datetime import date, datetime, timedelta, timezone
from pathlib import Path
from typing import Any, Callable
from zoneinfo import ZoneInfo

# ------------------------------------------------------------------------------------------------
# Reglas del sistema (PRD RF-021, RF-030, RF-032; ETS §1.4.3; SDD §8.2). No cambiar sin el PRD.
# ------------------------------------------------------------------------------------------------

EARTH_MEAN_RADIUS_METERS = 6_371_008.8
MAX_ACCEPTED_ACCURACY_METERS = 150.0
MAX_ACCURACY_MARGIN_METERS = 50.0
EXIT_HYSTERESIS_METERS = 50.0
DWELL_DELAY_SECONDS = 60
EXIT_CONFIRMATION_SECONDS = 180
CLOCK_SKEW_TOLERANCE = timedelta(minutes=2)
MAX_EVENT_AGE = timedelta(days=7)
BATCH_SIZE = 100
DEFAULT_RADIUS_METERS = 150

INSIDE = "INSIDE"
OUTSIDE = "OUTSIDE"
AMBIGUOUS = "AMBIGUOUS"
INSUFFICIENT_ACCURACY = "INSUFFICIENT_ACCURACY"

DWELL = "GEOFENCE_DWELL"
EXIT = "GEOFENCE_EXIT"

# Punto público (Zócalo, Ciudad de México): nunca coordenadas de una persona real.
DEFAULT_CENTER = (19.432608, -99.133209)
DEFAULT_API = "http://localhost:8080"
DEFAULT_MAILPIT = "http://localhost:8025"
DEFAULT_STATE = Path(os.environ.get("XDG_STATE_HOME", Path.home() / ".local" / "state")) / (
    "saferoute-sim/state.json"
)
WATCHED_TYPES = {"ARRIVAL", "LATE_ARRIVAL", "DEPARTURE", "RETURN", "NO_ARRIVAL"}
RETRYABLE_STATUSES = {408, 425, 429, 500, 502, 503, 504}


# ------------------------------------------------------------------------------------------------
# Geometría (ETS §1.4.2 y §1.4.3)
# ------------------------------------------------------------------------------------------------


def haversine_meters(lat1: float, lon1: float, lat2: float, lon2: float) -> float:
    """Distancia sobre la esfera de radio medio IUGG, igual que ``GeofenceEvaluator``."""
    phi1, phi2 = math.radians(lat1), math.radians(lat2)
    d_phi = phi2 - phi1
    d_lambda = math.radians(lon2 - lon1)
    h = math.sin(d_phi / 2) ** 2 + math.cos(phi1) * math.cos(phi2) * math.sin(d_lambda / 2) ** 2
    return 2 * EARTH_MEAN_RADIUS_METERS * math.asin(min(1.0, math.sqrt(h)))


def offset(lat: float, lon: float, north_meters: float, east_meters: float = 0.0) -> tuple[float, float]:
    """Punto desplazado ``north_meters`` al norte y ``east_meters`` al este."""
    d_lat = math.degrees(north_meters / EARTH_MEAN_RADIUS_METERS)
    d_lon = math.degrees(east_meters / (EARTH_MEAN_RADIUS_METERS * math.cos(math.radians(lat))))
    return lat + d_lat, lon + d_lon


def classify(distance: float, radius: float, accuracy: float) -> str:
    """Clasificación de una lectura (ETS §1.4.3): INSIDE tolerante, OUTSIDE estricto."""
    if accuracy > MAX_ACCEPTED_ACCURACY_METERS:
        return INSUFFICIENT_ACCURACY
    if distance <= radius + min(accuracy, MAX_ACCURACY_MARGIN_METERS):
        return INSIDE
    if distance - accuracy > radius + EXIT_HYSTERESIS_METERS:
        return OUTSIDE
    return AMBIGUOUS


# ------------------------------------------------------------------------------------------------
# Ventanas de vigilancia
# ------------------------------------------------------------------------------------------------


@dataclass(frozen=True)
class Window:
    starts_at: datetime
    ends_at: datetime

    def contains(self, instant: datetime) -> bool:
        return self.starts_at <= instant < self.ends_at


def windows_from_schedules(
    schedules: list[dict[str, Any]], time_zone: str, around: datetime
) -> list[Window]:
    """Ventanas de los horarios del destino entre el día anterior y el siguiente a ``around``.

    Sigue ``ScheduleResponse``: ``once`` con ``specificDate`` o ``weekly`` con ``daysOfWeek``, y
    horas locales ``HH:mm`` en la zona del destino (el horario de verano lo resuelve ``zoneinfo``).
    """
    zone = ZoneInfo(time_zone)
    local_day = around.astimezone(zone).date()
    windows = []
    for offset_days in (-1, 0, 1):
        day = local_day + timedelta(days=offset_days)
        for schedule in schedules:
            if schedule["recurrenceType"] == "once":
                applies = schedule.get("specificDate") == day.isoformat()
            else:
                applies = day.strftime("%A").upper() in (schedule.get("daysOfWeek") or [])
            if not applies:
                continue
            start = _local(day, schedule["windowStartTime"], zone)
            end = _local(day, schedule["windowEndTime"], zone)
            windows.append(Window(start.astimezone(timezone.utc), end.astimezone(timezone.utc)))
    return sorted(windows, key=lambda window: window.starts_at)


def _local(day: date, hh_mm: str, zone: ZoneInfo) -> datetime:
    hours, minutes = (int(part) for part in hh_mm.split(":"))
    return datetime(day.year, day.month, day.day, hours, minutes, tzinfo=zone)


# ------------------------------------------------------------------------------------------------
# Validación local de un evento antes de encolarlo
# ------------------------------------------------------------------------------------------------


@dataclass
class Validation:
    classification: str
    distance: float
    in_window: bool
    warnings: list[str] = field(default_factory=list)

    def prediction(self, event_type: str) -> str:
        """Qué hará el servidor con el evento según las reglas del SDD §8.2."""
        if not self.in_window:
            return "fuera de ventana: el servidor lo guarda en el historial del dispositivo, sin aviso"
        if event_type == DWELL:
            if self.classification == INSIDE:
                return "llegada o reingreso (o sin efecto si ya estaba presente)"
            return f"{self.classification}: no decide la llegada"
        if self.classification == OUTSIDE:
            return "salida (si el menor estaba presente)"
        return f"{self.classification}: no cuenta como salida (histéresis)"


def validate_event(
    event_type: str,
    occurred_at: datetime,
    distance: float,
    radius: float,
    accuracy: float,
    windows: list[Window],
    now: datetime,
) -> Validation:
    validation = Validation(
        classification=classify(distance, radius, accuracy),
        distance=distance,
        in_window=any(window.contains(occurred_at) for window in windows),
    )
    if occurred_at > now + CLOCK_SKEW_TOLERANCE:
        validation.warnings.append(
            "occurredAt adelanta más de 2 min: el servidor usará la hora de recepción"
        )
    if occurred_at < now - MAX_EVENT_AGE:
        validation.warnings.append("más de 7 días de antigüedad: el servidor lo rechazará")
    if event_type not in (DWELL, EXIT):
        validation.warnings.append(f"tipo {event_type} no es de geocerca")
    return validation


# ------------------------------------------------------------------------------------------------
# HTTP
# ------------------------------------------------------------------------------------------------


class TransientError(Exception):
    """Fallo de red o respuesta perdida: el lote se reintenta."""


class ApiError(Exception):
    """Respuesta de error con ``ProblemDetail``. Solo se conservan el estado y el ``code``."""

    def __init__(self, status: int, code: str | None, title: str | None, retry_after: float | None):
        super().__init__(f"HTTP {status} {code or ''} {title or ''}".strip())
        self.status = status
        self.code = code
        self.retry_after = retry_after

    @property
    def is_retryable(self) -> bool:
        return self.status in RETRYABLE_STATUSES


class FaultInjector:
    """Red del dispositivo simulado: sin conexión, fallos 503 y respuestas perdidas.

    Solo afecta al envío de eventos (``POST /device/events``), que es lo que pasa por la cola; la
    configuración, la renovación del token y las llamadas del tutor van por la red normal.
    """

    PATHS = frozenset({"/api/v1/device/events"})

    def __init__(self, fail_rate: float = 0.0, lost_rate: float = 0.0, seed: int | None = None):
        self.offline = False
        self.fail_rate = fail_rate
        self.lost_rate = lost_rate
        self._random = random.Random(seed)

    def before(self, path: str) -> None:
        if path not in self.PATHS:
            return
        if self.offline:
            raise TransientError("sin conexión (simulada)")
        if self._random.random() < self.fail_rate:
            raise ApiError(503, None, "fallo simulado", None)

    def after(self, path: str) -> None:
        if path in self.PATHS and self._random.random() < self.lost_rate:
            raise TransientError("respuesta perdida tras llegar al servidor (simulada)")


class Http:
    def __init__(self, base_url: str, faults: FaultInjector | None = None, timeout: float = 10.0):
        self.base_url = base_url.rstrip("/")
        self.faults = faults
        self.timeout = timeout

    def request(
        self,
        method: str,
        path: str,
        body: Any = None,
        token: str | None = None,
        query: dict[str, Any] | None = None,
    ) -> Any:
        if self.faults:
            self.faults.before(path)
        url = self.base_url + path
        if query:
            url += "?" + urllib.parse.urlencode({k: v for k, v in query.items() if v is not None})
        data = None if body is None else json.dumps(body).encode("utf-8")
        request = urllib.request.Request(url, data=data, method=method)
        request.add_header("Accept", "application/json, application/problem+json")
        if data is not None:
            request.add_header("Content-Type", "application/json")
        if token:
            request.add_header("Authorization", f"Bearer {token}")
        try:
            with urllib.request.urlopen(request, timeout=self.timeout) as response:
                raw = response.read()
        except urllib.error.HTTPError as error:
            raise _api_error(error) from None
        except (urllib.error.URLError, TimeoutError, ConnectionError) as error:
            raise TransientError(str(getattr(error, "reason", error))) from None
        if self.faults:
            self.faults.after(path)
        return json.loads(raw) if raw else None


def _api_error(error: urllib.error.HTTPError) -> ApiError:
    code = title = None
    try:
        problem = json.loads(error.read() or b"{}")
        code, title = problem.get("code"), problem.get("title")
    except (ValueError, AttributeError):
        pass
    finally:
        error.close()
    retry_after = error.headers.get("Retry-After") if error.headers else None
    try:
        seconds = float(retry_after) if retry_after else None
    except ValueError:
        seconds = None
    return ApiError(error.code, code, title, seconds)


# ------------------------------------------------------------------------------------------------
# Estado persistente (credenciales de la cuenta de prueba y cola sin conexión)
# ------------------------------------------------------------------------------------------------


class StateStore:
    def __init__(self, path: Path):
        self.path = path
        self.data: dict[str, Any] = {}

    def load(self) -> StateStore:
        if not self.path.exists():
            raise SystemExit(f"No hay estado en {self.path}. Ejecuta primero: setup")
        self.data = json.loads(self.path.read_text(encoding="utf-8"))
        self.data.setdefault("queue", [])
        self.data.setdefault("destinations", [])
        return self

    def save(self) -> None:
        self.path.parent.mkdir(parents=True, exist_ok=True)
        temporary = self.path.with_suffix(".tmp")
        temporary.write_text(json.dumps(self.data, indent=2), encoding="utf-8")
        os.chmod(temporary, 0o600)
        temporary.replace(self.path)


# ------------------------------------------------------------------------------------------------
# Clientes del tutor y del dispositivo (renuevan el token ante un 401)
# ------------------------------------------------------------------------------------------------


class Client:
    def __init__(self, http: Http, store: StateStore, key: str, refresh_path: str):
        self.http = http
        self.store = store
        self.key = key
        self.refresh_path = refresh_path

    @property
    def credentials(self) -> dict[str, Any]:
        return self.store.data[self.key]

    def call(self, method: str, path: str, body: Any = None, query: dict[str, Any] | None = None) -> Any:
        try:
            return self.http.request(method, path, body, self.credentials["accessToken"], query)
        except ApiError as error:
            if error.status != 401:
                raise
        self.refresh()
        return self.http.request(method, path, body, self.credentials["accessToken"], query)

    def refresh(self) -> None:
        """Rota el token de renovación y lo guarda antes de usarlo (reutilizarlo revoca la familia)."""
        tokens = self.http.request(
            "POST", self.refresh_path, {"refreshToken": self.credentials["refreshToken"]}
        )
        self.credentials["accessToken"] = tokens["accessToken"]
        self.credentials["refreshToken"] = tokens["refreshToken"]
        self.store.save()


# ------------------------------------------------------------------------------------------------
# Cola sin conexión con reintento exponencial (RF-036, RF-037, SDD §5.5)
# ------------------------------------------------------------------------------------------------


@dataclass
class FlushReport:
    accepted: int = 0
    duplicates: int = 0
    rejected: list[tuple[str, str]] = field(default_factory=list)
    attempts: int = 0
    remaining: int = 0


class EventQueue:
    """Cola persistente: un evento sale de ella solo cuando el servidor lo acepta, lo reconoce
    como duplicado o lo rechaza con un código (los rechazados no se reintentan)."""

    def __init__(
        self,
        store: StateStore,
        send: Callable[[list[dict[str, Any]]], dict[str, Any]],
        sleeper: Callable[[float], None] = time.sleep,
        max_attempts: int = 6,
        base_delay: float = 1.0,
        max_delay: float = 30.0,
        rng: random.Random | None = None,
        log: Callable[[str], None] = print,
    ):
        self.store = store
        self.send = send
        self.sleeper = sleeper
        self.max_attempts = max_attempts
        self.base_delay = base_delay
        self.max_delay = max_delay
        self.random = rng or random.Random()
        self.log = log

    @property
    def pending(self) -> list[dict[str, Any]]:
        return self.store.data["queue"]

    def enqueue(self, event: dict[str, Any]) -> None:
        self.pending.append(event)
        self.store.save()

    def flush(self) -> FlushReport:
        report = FlushReport()
        while self.pending:
            batch = self.pending[:BATCH_SIZE]
            response = self._send_with_retry(batch, report)
            if response is None:
                break
            done = set(response.get("accepted", [])) | set(response.get("duplicates", []))
            report.accepted += len(response.get("accepted", []))
            report.duplicates += len(response.get("duplicates", []))
            for rejected in response.get("rejected", []):
                done.add(rejected["eventId"])
                report.rejected.append((rejected["eventId"], rejected.get("code", "?")))
            sent = {event["eventId"] for event in batch}
            if not done & sent:
                self.log("  ! El servidor no reconoció ningún evento del lote; se conserva la cola.")
                break
            self.store.data["queue"] = [e for e in self.pending if e["eventId"] not in done]
            self.store.save()
        report.remaining = len(self.pending)
        return report

    def _send_with_retry(self, batch: list[dict[str, Any]], report: FlushReport) -> dict[str, Any] | None:
        for attempt in range(1, self.max_attempts + 1):
            report.attempts += 1
            try:
                return self.send(batch)
            except TransientError as error:
                reason, retry_after = str(error), None
            except ApiError as error:
                if not error.is_retryable:
                    raise
                reason, retry_after = str(error), error.retry_after
            if attempt == self.max_attempts:
                self.log(f"  ! {reason}. Sin más intentos: {len(self.pending)} evento(s) quedan en cola.")
                return None
            # Espera exponencial con jitter completo; Retry-After manda si el servidor lo indica.
            ceiling = min(self.max_delay, self.base_delay * 2 ** (attempt - 1))
            delay = retry_after if retry_after is not None else self.random.uniform(0, ceiling)
            self.log(f"  ↻ {reason}. Reintento {attempt}/{self.max_attempts - 1} en {delay:.1f} s.")
            self.sleeper(delay)
        return None


# ------------------------------------------------------------------------------------------------
# Relojes: tiempo real o reproducción con horas pasadas (como un dispositivo que estuvo sin red)
# ------------------------------------------------------------------------------------------------


class RealClock:
    def now(self) -> datetime:
        return datetime.now(timezone.utc)

    def sleep(self, seconds: float, reason: str) -> None:
        print(f"  … esperando {seconds:.0f} s ({reason})")
        end = time.monotonic() + seconds
        while (left := end - time.monotonic()) > 0:
            time.sleep(min(30.0, left))
            if end - time.monotonic() > 1:
                print(f"    quedan {end - time.monotonic():.0f} s")


class VirtualClock:
    """Avanza sin esperar. Las horas quedan en el pasado y nunca alcanzan la hora real."""

    def __init__(self, start: datetime, real_now: Callable[[], datetime] | None = None):
        self.current = start
        self.real_now = real_now or (lambda: datetime.now(timezone.utc))

    def now(self) -> datetime:
        return self.current

    def sleep(self, seconds: float, reason: str) -> None:
        self.current += timedelta(seconds=seconds)
        if self.current > self.real_now():
            raise SystemExit("La reproducción alcanzó la hora real: aumenta --replay-span.")
        print(f"  ⏩ +{seconds:.0f} s ({reason})")


# ------------------------------------------------------------------------------------------------
# Dispositivo simulado
# ------------------------------------------------------------------------------------------------


@dataclass
class Geofence:
    destination_id: str
    latitude: float
    longitude: float
    radius: float
    windows: list[Window]


@dataclass
class Expected:
    type: str
    occurred_at: datetime


class DeviceSimulator:
    """Comportamiento de la app del menor.

    ``device_mode='app'`` imita la app actual: EXIT al cruzar radio + 50 m; el servidor debe
    confirmar la salida a los 3 min (SDD §5.5, §9.6). ``device_mode='phone-confirm'`` sigue el
    diseño anterior: el teléfono confirma a los 3 min y solo entonces envía el EXIT.
    """

    def __init__(
        self,
        clock: RealClock | VirtualClock,
        geofence: Geofence,
        queue: EventQueue,
        faults: FaultInjector,
        device_mode: str = "app",
        real_now: Callable[[], datetime] | None = None,
    ):
        self.clock = clock
        self.geofence = geofence
        self.queue = queue
        self.faults = faults
        self.device_mode = device_mode
        self.real_now = real_now or (lambda: datetime.now(timezone.utc))
        self.distance = 5 * geofence.radius
        self.accuracy = 15.0
        self.expected: list[Expected] = []

    # -- posición ---------------------------------------------------------------------------

    def move_to(self, distance: float, accuracy: float = 15.0, label: str = "") -> None:
        self.distance, self.accuracy = distance, accuracy
        kind = classify(distance, self.geofence.radius, accuracy)
        print(f"• {self.clock.now():%H:%M:%S} {label or 'lectura'}: {distance:.0f} m del centro, "
              f"precisión {accuracy:.0f} m → {kind}")

    def fix(self) -> dict[str, Any]:
        lat, lon = offset(self.geofence.latitude, self.geofence.longitude, self.distance)
        return {"latitude": round(lat, 7), "longitude": round(lon, 7),
                "accuracyMeters": self.accuracy, "isMock": False}

    def set_offline(self, offline: bool) -> None:
        self.faults.offline = offline
        print(f"• {self.clock.now():%H:%M:%S} red del dispositivo: {'SIN CONEXIÓN' if offline else 'conectada'}")
        if not offline:
            self.flush()

    # -- comportamientos de Play Services y de la app ----------------------------------------

    def stay_inside_until_dwell(self, expect: str | None) -> None:
        """DWELL de Play Services: 60 s dentro del radio crudo (no el clasificado)."""
        self.clock.sleep(DWELL_DELAY_SECONDS, "permanencia de 60 s para DWELL")
        if self.distance > self.geofence.radius:
            print("  · No hay DWELL: la posición quedó fuera del radio.")
            return
        occurred_at = self.clock.now()
        self.emit(DWELL, occurred_at)
        if expect:
            self.expected.append(Expected(expect, occurred_at))

    def leave(self, distance: float, accuracy: float = 15.0, back_after: float | None = None,
              expect_departure: bool = True) -> None:
        """Sale a ``distance``. Con ``back_after`` < 180 s vuelve antes de la confirmación."""
        self.move_to(distance, accuracy, "sale del destino")
        if self.distance <= self.geofence.radius + EXIT_HYSTERESIS_METERS:
            print("  · No cruza la geocerca de salida (radio + 50 m): Play Services no avisa.")
            return
        crossed_at = self.clock.now()
        crossing_fix = self.fix()
        if self.device_mode == "app":
            print("  · App actual: EXIT al cruzar; la confirmación de 3 min es del servidor.")
            self.emit(EXIT, crossed_at, crossing_fix)
        if back_after is not None and back_after < EXIT_CONFIRMATION_SECONDS:
            self.clock.sleep(back_after, "fuera, antes de volver")
            self.move_to(self.geofence.radius * 0.3, 15.0, "vuelve al destino")
            self.clock.sleep(EXIT_CONFIRMATION_SECONDS - back_after, "resto de la confirmación de salida")
        else:
            self.clock.sleep(EXIT_CONFIRMATION_SECONDS, "confirmación de salida de 3 min")
        confirmation = classify(self.distance, self.geofence.radius, self.accuracy)
        # Lo que exige el PRD (RF-032, CA-04), sea cual sea el modo del dispositivo.
        if expect_departure and confirmation == OUTSIDE:
            self.expected.append(Expected("DEPARTURE", crossed_at))
        if self.device_mode == "app":
            return
        if confirmation != OUTSIDE:
            print(f"  · Confirmación a los 3 min: {confirmation}. La app descarta la salida.")
            return
        self.emit(EXIT, crossed_at, self.fix())

    # -- envío -------------------------------------------------------------------------------

    def emit(self, event_type: str, occurred_at: datetime, fix: dict[str, Any] | None = None,
             note: str = "") -> None:
        location = fix or self.fix()
        distance = haversine_meters(self.geofence.latitude, self.geofence.longitude,
                                    location["latitude"], location["longitude"])
        validation = validate_event(event_type, occurred_at, distance, self.geofence.radius,
                                    location["accuracyMeters"], self.geofence.windows, self.real_now())
        event = {
            "eventId": str(uuid.uuid7() if hasattr(uuid, "uuid7") else uuid.uuid4()),
            "type": event_type,
            "destinationId": self.geofence.destination_id,
            "occurredAt": occurred_at.astimezone(timezone.utc).isoformat(timespec="milliseconds")
            .replace("+00:00", "Z"),
            "location": location,
            "batteryLevel": 64,
        }
        print(f"  → {event_type} {event['occurredAt']} ({distance:.0f} m, {validation.classification}) "
              f"{note}\n    validación local: {validation.prediction(event_type)}")
        for warning in validation.warnings:
            print(f"    ⚠ {warning}")
        self.queue.enqueue(event)
        if not self.faults.offline:
            self.flush()
        else:
            print(f"    en cola sin conexión ({len(self.queue.pending)} pendiente(s))")

    def flush(self) -> FlushReport:
        report = self.queue.flush()
        if report.attempts:
            print(f"    lote: {report.accepted} aceptado(s), {report.duplicates} duplicado(s), "
                  f"{len(report.rejected)} rechazado(s), {report.remaining} en cola, "
                  f"{report.attempts} intento(s)")
            for event_id, code in report.rejected:
                print(f"    ✗ rechazado {event_id}: {code}")
        return report


# ------------------------------------------------------------------------------------------------
# Escenarios. ``expected`` es lo que exige el PRD, no lo que hace el código.
# ------------------------------------------------------------------------------------------------


def scenario_full(device: DeviceSimulator) -> None:
    """Llegada, estancia, salida confirmada y reingreso (RF-030, RF-032, RF-033)."""
    radius = device.geofence.radius
    device.move_to(4 * radius, label="en camino")
    device.clock.sleep(30, "camino al destino")
    device.move_to(0.2 * radius, label="entra al destino")
    device.stay_inside_until_dwell(expect="ARRIVAL")
    device.clock.sleep(60, "estancia")
    device.leave(radius + EXIT_HYSTERESIS_METERS + 15 + 120, accuracy=15)
    device.clock.sleep(60, "fuera del destino")
    device.move_to(0.3 * radius, label="regresa")
    device.stay_inside_until_dwell(expect="RETURN")


def scenario_brief_exit(device: DeviceSimulator) -> None:
    """Sale y vuelve antes de 3 min: el PRD (CA-04) exige que NO haya alerta de salida."""
    radius = device.geofence.radius
    device.move_to(0.2 * radius, label="ya está en el destino")
    device.stay_inside_until_dwell(expect="ARRIVAL")
    device.leave(radius + EXIT_HYSTERESIS_METERS + 15 + 100, accuracy=15, back_after=90,
                 expect_departure=False)
    # Al volver, Play Services repite el DWELL: con el menor presente no tiene efecto (RF-031).
    device.stay_inside_until_dwell(expect=None)


def scenario_edge_jitter(device: DeviceSimulator) -> None:
    """Fluctuación del GPS junto al borde: lecturas AMBIGUOUS no producen salida (histéresis)."""
    radius = device.geofence.radius
    device.move_to(0.2 * radius, label="en el destino")
    device.stay_inside_until_dwell(expect="ARRIVAL")
    for distance, accuracy in ((radius + 20, 35), (radius + 60, 60), (radius + 45, 40)):
        device.move_to(distance, accuracy, "deriva del GPS")
        device.clock.sleep(20, "siguiente lectura")
    # Cruza radio + 50 m pero con precisión pobre: la confirmación la clasifica AMBIGUOUS.
    device.leave(radius + EXIT_HYSTERESIS_METERS + 40, accuracy=80, expect_departure=False)
    # Prueba directa de la histéresis del servidor: un EXIT con una lectura AMBIGUOUS.
    device.emit(EXIT, device.clock.now(), device.fix(),
                note="(enviado a propósito: el servidor no debe registrar salida)")


def scenario_offline(device: DeviceSimulator) -> None:
    """Llegada y salida sin conexión; al reconectar se envían con su hora real (RF-036)."""
    radius = device.geofence.radius
    device.set_offline(True)
    device.move_to(0.2 * radius, label="entra al destino")
    device.stay_inside_until_dwell(expect="ARRIVAL")
    device.clock.sleep(60, "estancia")
    device.leave(radius + EXIT_HYSTERESIS_METERS + 15 + 150, accuracy=15)
    device.clock.sleep(30, "sigue sin red")
    device.set_offline(False)


def scenario_outside_window(device: DeviceSimulator) -> None:
    """DWELL ocurrido 5 min antes de abrir la ventana: solo historial, sin aviso (CA-03)."""
    window = device.geofence.windows[0]
    device.move_to(0.2 * device.geofence.radius, label="dentro, antes de la ventana")
    device.emit(DWELL, window.starts_at - timedelta(minutes=5),
                note="(hora anterior a la ventana)")


SCENARIOS: dict[str, tuple[Callable[[DeviceSimulator], None], int]] = {
    # nombre: (función, duración aproximada en segundos para la reproducción)
    "full": (scenario_full, 30 + 60 + 60 + 180 + 60 + 60),
    "brief-exit": (scenario_brief_exit, 60 + 180 + 60),
    "edge-jitter": (scenario_edge_jitter, 60 + 60 + 180),
    "offline": (scenario_offline, 60 + 60 + 180 + 30),
    "outside-window": (scenario_outside_window, 0),
}


# ------------------------------------------------------------------------------------------------
# Comandos
# ------------------------------------------------------------------------------------------------


def command_setup(args: argparse.Namespace) -> int:
    http = Http(args.api)
    store = StateStore(Path(args.state))
    try:
        notice = http.request("GET", "/api/v1/privacy/notice")["version"]
    except ApiError as error:
        print(f"No hay aviso de privacidad publicado ({error}). En la base local ejecuta:\n"
              "  docker compose exec postgres psql -U saferoute -d saferoute -c \"INSERT INTO "
              "privacy_notice (version, published_at, url) VALUES ('2026-10', now(), "
              "'https://example.com/aviso') ON CONFLICT (version) DO NOTHING\"")
        return 2
    except TransientError as error:
        print(f"El API no responde en {args.api}: {error}")
        return 2

    if args.tutor_email:
        auth = http.request("POST", "/api/v1/auth/login",
                            {"email": args.tutor_email, "password": args.tutor_password})
        email = args.tutor_email
    else:
        email = f"sim-{secrets.token_hex(4)}@example.test"
        password = f"Sim{secrets.token_urlsafe(9)}7a"
        auth = http.request("POST", "/api/v1/auth/register", {
            "email": email, "password": password, "displayName": "Tutor simulado",
            "acceptedPrivacyNoticeVersion": notice})
        token = verification_token(args.mailpit, email)
        http.request("POST", "/api/v1/auth/email/verify", {"token": token})
    store.data = {
        "api": args.api,
        "tutor": {"email": email, "familyGroupId": auth["familyGroupId"],
                  "accessToken": auth["tokens"]["accessToken"],
                  "refreshToken": auth["tokens"]["refreshToken"]},
        "center": {"latitude": args.lat, "longitude": args.lon},
        "radiusMeters": args.radius,
        "destinations": [],
        "queue": [],
    }
    store.save()
    tutor = Client(http, store, "tutor", "/api/v1/auth/refresh")
    try:
        tutor.call("POST", "/api/v1/me/consents",
                   {"privacyNoticeVersion": notice, "scopes": ["child_location"]})
    except ApiError as error:
        print(f"  (consentimiento: {error}; se continúa)")
    print(f"Listo: tutor {email}. Cada «run» crea su menor, dispositivo y destino. "
          f"Estado en {store.path}")
    return 0


def provision_child(http: Http, tutor: Client, store: StateStore, keep_previous: bool) -> None:
    """Menor y dispositivo nuevos por corrida: ninguna lectura de una corrida anterior influye.

    El servidor usa la última ubicación conocida del menor (verificación, RF-044); compartir el
    menor entre corridas haría que una lectura previa decidiera la sesión nueva.
    """
    previous = store.data.get("childId")
    if previous and not keep_previous:
        try:
            tutor.call("DELETE", f"/api/v1/children/{previous}")
            print(f"Menor de la corrida anterior eliminado ({previous}).")
        except ApiError as error:
            print(f"  (no se pudo eliminar el menor anterior: {error})")
    child = tutor.call("POST", f"/api/v1/family-groups/{store.data['tutor']['familyGroupId']}/children",
                       {"displayName": "Menor simulado", "birthYear": 2016})
    code = tutor.call("POST", f"/api/v1/children/{child['childId']}/pairing-codes")["pairingCode"]
    paired = http.request("POST", "/api/v1/device/pair", {
        "pairingCode": code,
        "device": {"manufacturer": "simulador", "model": "saferoute-sim", "osVersion": "14",
                   "appVersion": "sim", "hasGooglePlayServices": True}})
    store.data["childId"] = child["childId"]
    store.data["device"] = {"deviceId": paired["deviceId"],
                            "accessToken": paired["tokens"]["accessToken"],
                            "refreshToken": paired["tokens"]["refreshToken"]}
    store.save()


def verification_token(mailpit: str, email: str) -> str:
    """Token del correo de verificación capturado por Mailpit (RF-003)."""
    http = Http(mailpit)
    for _ in range(30):
        found = http.request("GET", "/api/v1/search", query={"query": f'to:"{email}"'})
        for message in found.get("messages", []):
            body = http.request("GET", f"/api/v1/message/{message['ID']}")
            text = (body.get("Text") or "") + (body.get("HTML") or "")
            match = re.search(r"verify-email\?token=([A-Za-z0-9._~%-]+)", text)
            if match:
                return urllib.parse.unquote(match.group(1))
        time.sleep(0.5)
    raise SystemExit("No llegó el correo de verificación a Mailpit en 15 s.")


def choose_time_zone(now: datetime) -> str:
    """Zona donde ahora es entre 01:00 y 19:00, para que la ventana quepa en el día local."""
    for zone in ("America/Mexico_City", "Etc/UTC", "Etc/GMT-8", "Etc/GMT+8", "Etc/GMT-12"):
        if 1 <= now.astimezone(ZoneInfo(zone)).hour <= 19:
            return zone
    return "Etc/GMT+8"


def command_run(args: argparse.Namespace) -> int:
    store = StateStore(Path(args.state)).load()
    faults = FaultInjector(args.chaos_fail, args.chaos_lost, args.seed)
    http = Http(store.data["api"], faults)
    tutor = Client(http, store, "tutor", "/api/v1/auth/refresh")
    device_api = Client(http, store, "device", "/api/v1/device/token/refresh")
    scenario, span_seconds = SCENARIOS[args.scenario]
    if store.data["queue"]:
        print(f"Hay {len(store.data['queue'])} evento(s) del dispositivo anterior en cola. "
              "Ejecuta primero: flush")
        return 2

    # 1. Menor, dispositivo y destino nuevos con la ventana abierta: la sesión parte de «awaiting».
    for previous in store.data["destinations"]:
        if previous.get("active"):
            try:
                tutor.call("PATCH", f"/api/v1/destinations/{previous['destinationId']}/status",
                           {"status": "paused"})
            except ApiError as error:
                if error.status != 404:
                    print(f"  (no se pudo pausar {previous['destinationId']}: {error})")
            previous["active"] = False
    provision_child(http, tutor, store, args.keep_previous)
    now = datetime.now(timezone.utc)
    zone = choose_time_zone(now)
    local_now = now.astimezone(ZoneInfo(zone))
    start_local = (local_now - timedelta(minutes=60)).replace(second=0, microsecond=0)
    start_local -= timedelta(minutes=start_local.minute % 5)
    end_local = min(local_now + timedelta(hours=4), local_now.replace(hour=23, minute=55))
    destination = tutor.call(
        "POST", f"/api/v1/family-groups/{store.data['tutor']['familyGroupId']}/destinations", {
            "name": f"Simulación {args.scenario} {local_now:%H:%M}",
            "icon": "school",
            "latitude": store.data["center"]["latitude"],
            "longitude": store.data["center"]["longitude"],
            "radiusMeters": store.data["radiusMeters"],
            "timeZoneId": zone,
            "childIds": [store.data["childId"]],
            "schedules": [{"recurrenceType": "once", "specificDate": local_now.date().isoformat(),
                           "windowStartTime": f"{start_local:%H:%M}",
                           "windowEndTime": f"{end_local:%H:%M}"}]})
    destination_id = destination["destinationId"]
    store.data["destinations"].append({"destinationId": destination_id, "active": True})
    store.save()
    print(f"Destino {destination_id}: radio {store.data['radiusMeters']} m, ventana "
          f"{start_local:%H:%M}–{end_local:%H:%M} ({zone}).")

    # 2. El Worker abre la sesión (window-opened); sin Worker no hay vigilancia.
    if not wait_for_session(tutor, store, destination_id, zone):
        print("La sesión no se abrió en 90 s. ¿Está corriendo saferoute-worker?")
        return 2

    # 3. Geocerca y horarios tal como los recibe el dispositivo.
    config = device_api.call("GET", "/api/v1/device/geofences")
    target = next(g for g in config["geofences"] if g["destinationId"] == destination_id)
    geofence = Geofence(destination_id, target["latitude"], target["longitude"],
                        target["radiusMeters"],
                        windows_from_schedules(target["schedules"], target["timeZoneId"], now))

    queue = EventQueue(store, lambda batch: device_api.call("POST", "/api/v1/device/events",
                                                             {"events": batch}),
                       max_attempts=args.max_attempts, rng=random.Random(args.seed))
    if args.replay:
        clock: RealClock | VirtualClock = VirtualClock(now - timedelta(seconds=span_seconds + 60))
        print(f"Reproducción: horas desde {clock.now():%H:%M:%S} UTC, sin esperas reales.")
    else:
        clock = RealClock()
        print(f"Tiempo real: el escenario dura unos {span_seconds / 60:.0f} min.")
    run_from = min(window.starts_at for window in geofence.windows) - timedelta(minutes=10)
    device = DeviceSimulator(clock, geofence, queue, faults, args.device_mode)

    # 4. Escenario y envío de lo que quede en cola.
    scenario(device)
    if queue.pending:
        faults.offline = False
        device.flush()

    # 5. Lo que registró el servidor frente a lo que exige el PRD.
    return verify(tutor, store, destination_id, run_from, device.expected)


def wait_for_session(tutor: Client, store: StateStore, destination_id: str, zone: str) -> bool:
    deadline = time.monotonic() + 90
    while time.monotonic() < deadline:
        dashboard = tutor.call("GET", f"/api/v1/family-groups/{store.data['tutor']['familyGroupId']}"
                               "/dashboard", query={"timeZone": zone})
        for child in dashboard["children"]:
            if child["childId"] == store.data["childId"] and child.get("currentDestinationId") == destination_id:
                print(f"Sesión abierta: estado del menor «{child['status']}».")
                return True
        time.sleep(3)
    return False


def verify(tutor: Client, store: StateStore, destination_id: str, run_from: datetime,
           expected: list[Expected]) -> int:
    history = tutor.call("GET", f"/api/v1/children/{store.data['childId']}/events", query={
        "destinationId": destination_id, "sort": "asc", "limit": 100,
        "from": run_from.isoformat().replace("+00:00", "Z")})
    actual = [item for item in history["items"] if item["type"] in WATCHED_TYPES]
    print("\nResultado (PRD frente al servidor):")
    ok = len(actual) == len(expected)
    for index in range(max(len(actual), len(expected))):
        want = expected[index] if index < len(expected) else None
        got = actual[index] if index < len(actual) else None
        match = (want is not None and got is not None and want.type == got["type"]
                 and abs(parse_instant(got["occurredAt"]) - want.occurred_at) <= timedelta(seconds=2))
        ok = ok and match
        left = f"{want.type} {want.occurred_at:%H:%M:%S}" if want else "—"
        right = f"{got['type']} {parse_instant(got['occurredAt']):%H:%M:%S} ({got.get('detectedBy')})" if got else "—"
        print(f"  {'OK   ' if match else 'FALLA'} esperado: {left:<24} servidor: {right}")
    if not expected and not actual:
        print("  OK    sin eventos de seguridad, como se esperaba")
    print("\nCoincide con el PRD." if ok else "\nNo coincide con el PRD: revisa la salida anterior.")
    return 0 if ok else 1


def parse_instant(text: str) -> datetime:
    return datetime.fromisoformat(text.replace("Z", "+00:00"))


def command_flush(args: argparse.Namespace) -> int:
    store = StateStore(Path(args.state)).load()
    if not store.data["queue"]:
        print("La cola está vacía.")
        return 0
    device_api = Client(Http(store.data["api"]), store, "device", "/api/v1/device/token/refresh")
    queue = EventQueue(store, lambda batch: device_api.call("POST", "/api/v1/device/events",
                                                             {"events": batch}),
                       max_attempts=args.max_attempts)
    report = queue.flush()
    print(f"{report.accepted} aceptado(s), {report.duplicates} duplicado(s), "
          f"{len(report.rejected)} rechazado(s), {report.remaining} en cola.")
    return 0 if report.remaining == 0 else 1


def command_status(args: argparse.Namespace) -> int:
    store = StateStore(Path(args.state)).load()
    tutor = Client(Http(store.data["api"]), store, "tutor", "/api/v1/auth/refresh")
    print(f"API: {store.data['api']}\nTutor: {store.data['tutor']['email']}\n"
          f"Menor actual: {store.data.get('childId', '—')}\n"
          f"Destinos creados: {len(store.data['destinations'])}\n"
          f"Eventos en cola: {len(store.data['queue'])}")
    dashboard = tutor.call("GET", f"/api/v1/family-groups/{store.data['tutor']['familyGroupId']}/dashboard")
    for child in dashboard["children"]:
        print(f"Menor {child['displayName']}: {child['status']}")
    return 0


def build_parser() -> argparse.ArgumentParser:
    parser = argparse.ArgumentParser(description="Simulador de geocercas del modo Menor de SafeRoute.")
    parser.add_argument("--state", default=str(DEFAULT_STATE), help="archivo de estado (0600)")
    commands = parser.add_subparsers(dest="command", required=True)

    setup = commands.add_parser("setup", help="crea tutor, menor y dispositivo vinculado")
    setup.add_argument("--api", default=DEFAULT_API)
    setup.add_argument("--mailpit", default=DEFAULT_MAILPIT)
    setup.add_argument("--tutor-email", help="usar un tutor ya verificado en lugar de registrar uno")
    setup.add_argument("--tutor-password")
    setup.add_argument("--lat", type=float, default=DEFAULT_CENTER[0])
    setup.add_argument("--lon", type=float, default=DEFAULT_CENTER[1])
    setup.add_argument("--radius", type=int, default=DEFAULT_RADIUS_METERS,
                       choices=range(100, 1001), metavar="100-1000")
    setup.set_defaults(handler=command_setup)

    run = commands.add_parser("run", help="ejecuta un escenario y verifica el resultado")
    run.add_argument("scenario", choices=sorted(SCENARIOS))
    run.add_argument("--replay", action="store_true",
                     help="horas pasadas sin esperas reales (como un dispositivo que estuvo sin red)")
    run.add_argument("--device-mode", choices=("app", "phone-confirm"), default="app",
                     help="app: EXIT al cruzar, como la app actual (por defecto); "
                          "phone-confirm: el teléfono confirma 3 min (diseño anterior)")
    run.add_argument("--chaos-fail", type=float, default=0.0, help="probabilidad de 503 simulado")
    run.add_argument("--chaos-lost", type=float, default=0.0,
                     help="probabilidad de perder la respuesta (provoca duplicados)")
    run.add_argument("--max-attempts", type=int, default=6)
    run.add_argument("--seed", type=int)
    run.add_argument("--keep-previous", action="store_true",
                     help="no eliminar el menor de la corrida anterior")
    run.set_defaults(handler=command_run)

    flush = commands.add_parser("flush", help="envía los eventos que quedaron en cola")
    flush.add_argument("--max-attempts", type=int, default=6)
    flush.set_defaults(handler=command_flush)

    status = commands.add_parser("status", help="muestra el estado sin tokens")
    status.set_defaults(handler=command_status)
    return parser


def main(argv: list[str] | None = None) -> int:
    args = build_parser().parse_args(argv)
    try:
        return args.handler(args)
    except ApiError as error:
        print(f"Error del API: {error}")
        return 2
    except TransientError as error:
        print(f"Sin conexión con el API: {error}")
        return 2


if __name__ == "__main__":
    sys.exit(main())
