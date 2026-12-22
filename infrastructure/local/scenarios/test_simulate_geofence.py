"""Pruebas del simulador de geocercas, sin pila local: python3 -m unittest -v test_simulate_geofence."""

from __future__ import annotations

import json
import random
import threading
import unittest
from datetime import datetime, timedelta, timezone
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path
from tempfile import TemporaryDirectory

import simulate_geofence as sim

CENTER = (19.432608, -99.133209)
UTC = timezone.utc


class ClassifyTest(unittest.TestCase):
    def test_classify_vectorQaGps05_esAmbigua(self):
        # ETS QA-GPS-05: 334 m con precisión 140 m y radio 150 m → 334 − 140 = 194 ≤ 200.
        self.assertEqual(sim.classify(334, 150, 140), sim.AMBIGUOUS)

    def test_classify_dentroDelMargenMaximo_esInside(self):
        self.assertEqual(sim.classify(200, 150, 80), sim.INSIDE)  # margen tope de 50 m
        self.assertEqual(sim.classify(201, 150, 80), sim.AMBIGUOUS)

    def test_classify_fueraConHisteresis_esOutside(self):
        self.assertEqual(sim.classify(216, 150, 15), sim.OUTSIDE)  # 201 > 200
        self.assertEqual(sim.classify(215, 150, 15), sim.AMBIGUOUS)  # 200, no supera

    def test_classify_precisionMayorA150_esInsuficiente(self):
        self.assertEqual(sim.classify(10, 150, 151), sim.INSUFFICIENT_ACCURACY)


class GeometryTest(unittest.TestCase):
    def test_offset_cienMetrosAlNorte_distanciaCien(self):
        lat, lon = sim.offset(*CENTER, 100)
        self.assertAlmostEqual(sim.haversine_meters(*CENTER, lat, lon), 100, delta=0.01)

    def test_offset_haciaElEste_distanciaCorrecta(self):
        lat, lon = sim.offset(*CENTER, 0, 250)
        self.assertAlmostEqual(sim.haversine_meters(*CENTER, lat, lon), 250, delta=0.05)


class WindowTest(unittest.TestCase):
    SCHEDULE = {"recurrenceType": "weekly", "daysOfWeek": ["MONDAY"],
                "windowStartTime": "07:00", "windowEndTime": "14:00"}

    def test_windows_semanal_contieneSoloLaHoraLocal(self):
        monday = datetime(2026, 12, 21, 15, 0, tzinfo=UTC)  # 09:00 en la Ciudad de México
        windows = sim.windows_from_schedules([self.SCHEDULE], "America/Mexico_City", monday)
        self.assertEqual(len(windows), 1)
        self.assertTrue(windows[0].contains(monday))
        self.assertFalse(windows[0].contains(datetime(2026, 12, 21, 12, 59, tzinfo=UTC)))
        self.assertFalse(windows[0].contains(datetime(2026, 12, 21, 20, 0, tzinfo=UTC)))  # fin exclusivo

    def test_windows_horarioDeVerano_ajustaElDesfase(self):
        schedule = dict(self.SCHEDULE, daysOfWeek=["MONDAY"])
        summer = datetime(2026, 7, 6, 15, 0, tzinfo=UTC)  # Nueva York en verano: UTC−4
        window = sim.windows_from_schedules([schedule], "America/New_York", summer)[0]
        self.assertEqual(window.starts_at, datetime(2026, 7, 6, 11, 0, tzinfo=UTC))

    def test_windows_fechaUnica_soloEseDia(self):
        once = {"recurrenceType": "once", "specificDate": "2026-12-22",
                "windowStartTime": "07:00", "windowEndTime": "08:00"}
        windows = sim.windows_from_schedules([once], "Etc/UTC", datetime(2026, 12, 21, 12, tzinfo=UTC))
        self.assertEqual([w.starts_at.day for w in windows], [22])


class ValidateEventTest(unittest.TestCase):
    NOW = datetime(2026, 12, 21, 15, 0, tzinfo=UTC)
    WINDOWS = [sim.Window(NOW - timedelta(hours=1), NOW + timedelta(hours=1))]

    def test_validate_fueraDeVentana_prediceSoloHistorial(self):
        validation = sim.validate_event(sim.DWELL, self.NOW - timedelta(hours=2), 10, 150, 15,
                                        self.WINDOWS, self.NOW)
        self.assertFalse(validation.in_window)
        self.assertIn("fuera de ventana", validation.prediction(sim.DWELL))

    def test_validate_relojAdelantado_advierte(self):
        validation = sim.validate_event(sim.DWELL, self.NOW + timedelta(minutes=3), 10, 150, 15,
                                        self.WINDOWS, self.NOW)
        self.assertTrue(any("adelanta" in warning for warning in validation.warnings))

    def test_validate_masDeSieteDias_advierteRechazo(self):
        validation = sim.validate_event(sim.EXIT, self.NOW - timedelta(days=8), 400, 150, 15,
                                        self.WINDOWS, self.NOW)
        self.assertTrue(any("7 días" in warning for warning in validation.warnings))


# ------------------------------------------------------------------------------------------------
# Servidor falso de /device/events: deduplica por eventId como el API (RF-037).
# ------------------------------------------------------------------------------------------------


class FakeDeviceApi(BaseHTTPRequestHandler):
    script: list[tuple[int, dict | None, dict]] = []  # respuestas forzadas antes de la normal
    seen: set[str] = set()
    received: list[str] = []
    valid_token = "access-2"

    def log_message(self, *args):  # silencio en la salida de las pruebas
        pass

    def do_POST(self):
        body = json.loads(self.rfile.read(int(self.headers["Content-Length"])))
        if self.path == "/api/v1/device/token/refresh":
            return self._reply(200, {"accessToken": "access-2", "refreshToken": "refresh-2"})
        if self.headers.get("Authorization") != f"Bearer {self.valid_token}":
            return self._reply(401, {"code": "AUT-002"}, problem=True)
        if self.script:
            status, payload, headers = self.script.pop(0)
            return self._reply(status, payload, headers, problem=True)
        accepted, duplicates, rejected = [], [], []
        for event in body["events"]:
            self.received.append(event["eventId"])
            if event.get("destinationId") is None:
                rejected.append({"eventId": event["eventId"], "code": "VAL-001"})
            elif event["eventId"] in self.seen:
                duplicates.append(event["eventId"])
            else:
                self.seen.add(event["eventId"])
                accepted.append(event["eventId"])
        self._reply(200, {"accepted": accepted, "duplicates": duplicates, "rejected": rejected})

    def _reply(self, status, payload, headers=None, problem=False):
        raw = json.dumps(payload or {}).encode()
        self.send_response(status)
        self.send_header("Content-Type", "application/problem+json" if problem and status >= 400
                         else "application/json")
        for key, value in (headers or {}).items():
            self.send_header(key, value)
        self.send_header("Content-Length", str(len(raw)))
        self.end_headers()
        self.wfile.write(raw)


class QueueTest(unittest.TestCase):
    def setUp(self):
        FakeDeviceApi.script, FakeDeviceApi.seen, FakeDeviceApi.received = [], set(), []
        self.server = ThreadingHTTPServer(("127.0.0.1", 0), FakeDeviceApi)
        threading.Thread(target=self.server.serve_forever, daemon=True).start()
        self.tmp = TemporaryDirectory()
        self.store = sim.StateStore(Path(self.tmp.name) / "state.json")
        self.store.data = {"device": {"accessToken": "access-1", "refreshToken": "refresh-1"},
                           "queue": [], "destinations": []}
        self.faults = sim.FaultInjector(seed=7)
        http = sim.Http(f"http://127.0.0.1:{self.server.server_port}", self.faults)
        self.client = sim.Client(http, self.store, "device", "/api/v1/device/token/refresh")
        self.sleeps: list[float] = []
        self.queue = sim.EventQueue(
            self.store, lambda batch: self.client.call("POST", "/api/v1/device/events", {"events": batch}),
            sleeper=self.sleeps.append, max_attempts=4, rng=random.Random(1), log=lambda _: None)

    def tearDown(self):
        self.server.shutdown()
        self.server.server_close()
        self.tmp.cleanup()

    def event(self, destination="d1"):
        return {"eventId": str(sim.uuid.uuid4()), "type": sim.DWELL, "destinationId": destination,
                "occurredAt": "2026-12-21T15:00:00.000Z", "location": {}}

    def test_flush_sinConexion_conservaLaColaPersistida(self):
        self.faults.offline = True
        self.queue.enqueue(self.event())
        report = self.queue.flush()
        self.assertEqual((report.remaining, report.attempts), (1, 4))
        self.assertEqual(len(self.sleeps), 3)
        self.assertEqual(len(sim.StateStore(self.store.path).load().data["queue"]), 1)
        self.assertEqual(oct(self.store.path.stat().st_mode & 0o777), "0o600")

    def test_flush_alReconectar_enviaEnOrdenYVaciaLaCola(self):
        self.faults.offline = True
        events = [self.event() for _ in range(3)]
        for event in events:
            self.queue.enqueue(event)
        self.queue.flush()
        self.faults.offline = False
        report = self.queue.flush()
        self.assertEqual((report.accepted, report.remaining), (3, 0))
        self.assertEqual(FakeDeviceApi.received, [e["eventId"] for e in events])

    def test_flush_respuestaPerdida_reintentaYCuentaDuplicados(self):
        self.faults.lost_rate = 1.0
        self.queue.enqueue(self.event())
        self.queue.max_attempts = 1
        self.queue.flush()  # llega al servidor pero la respuesta se pierde
        self.faults.lost_rate = 0.0
        report = self.queue.flush()
        self.assertEqual((report.accepted, report.duplicates, report.remaining), (0, 1, 0))

    def test_flush_429ConRetryAfter_respetaLaEspera(self):
        FakeDeviceApi.script = [(429, {"code": "AUT-005"}, {"Retry-After": "7"})]
        self.queue.enqueue(self.event())
        report = self.queue.flush()
        self.assertEqual(self.sleeps, [7.0])
        self.assertEqual(report.remaining, 0)

    def test_flush_503_esperaExponencialAcotada(self):
        FakeDeviceApi.script = [(503, {"code": "INF-001"}, {})] * 3
        self.queue.enqueue(self.event())
        report = self.queue.flush()
        self.assertEqual(report.remaining, 0)
        for attempt, delay in enumerate(self.sleeps, start=1):
            self.assertLessEqual(delay, min(self.queue.max_delay, self.queue.base_delay * 2 ** (attempt - 1)))

    def test_flush_eventoRechazado_seDescartaSinReintentar(self):
        self.queue.enqueue(self.event(destination=None))
        report = self.queue.flush()
        self.assertEqual(report.rejected[0][1], "VAL-001")
        self.assertEqual((report.remaining, report.attempts), (0, 1))

    def test_flush_respuestaSinReconocerEventos_terminaYConservaLaCola(self):
        FakeDeviceApi.script = [(200, {"accepted": [], "duplicates": [], "rejected": []}, {})]
        self.queue.enqueue(self.event())
        report = self.queue.flush()
        self.assertEqual((report.remaining, report.attempts), (1, 1))

    def test_call_tokenVencido_renuevaYGuardaElNuevo(self):
        self.queue.enqueue(self.event())
        self.queue.flush()
        self.assertEqual(self.store.data["device"]["refreshToken"], "refresh-2")


class DeviceSimulatorTest(unittest.TestCase):
    """Modos del dispositivo con reloj virtual y una cola que solo registra."""

    def build(self, mode):
        start = datetime(2026, 12, 21, 14, 0, tzinfo=UTC)
        windows = [sim.Window(start - timedelta(hours=1), start + timedelta(hours=4))]
        geofence = sim.Geofence("d1", *CENTER, 150, windows)
        sent: list[dict] = []

        class RecordingQueue:
            pending: list = []

            def enqueue(self, event):
                sent.append(event)

            def flush(self):
                return sim.FlushReport()

        clock = sim.VirtualClock(start, real_now=lambda: start + timedelta(days=1))
        device = sim.DeviceSimulator(clock, geofence, RecordingQueue(), sim.FaultInjector(), mode,
                                     real_now=lambda: start + timedelta(minutes=30))
        return device, sent

    def test_leave_salidaBreveConfirmandoEnElTelefono_noEnviaExit(self):
        device, sent = self.build("phone-confirm")
        device.move_to(20)
        device.leave(330, back_after=90, expect_departure=False)
        self.assertEqual([e["type"] for e in sent], [])
        self.assertEqual(device.expected, [])

    def test_leave_salidaBreveModoApp_enviaExitAlCruzar(self):
        device, sent = self.build("app")
        device.move_to(20)
        device.leave(330, back_after=90, expect_departure=False)
        self.assertEqual([e["type"] for e in sent], [sim.EXIT])

    def test_leave_salidaConfirmada_exitConHoraDelCruce(self):
        device, sent = self.build("phone-confirm")
        crossed = device.clock.now()
        device.leave(330)
        self.assertEqual(sent[0]["occurredAt"], crossed.isoformat(timespec="milliseconds")
                         .replace("+00:00", "Z"))
        self.assertEqual(device.expected, [sim.Expected("DEPARTURE", crossed)])

    def test_leave_lecturaAmbiguaAlConfirmar_descartaSalida(self):
        device, sent = self.build("phone-confirm")
        device.leave(240, accuracy=80)  # cruza radio + 50, pero 240 − 80 = 160 ≤ 200
        self.assertEqual(sent, [])

    def test_leave_sinCruzarRadioMasHisteresis_noHayTransicion(self):
        device, sent = self.build("app")
        device.leave(195)
        self.assertEqual(sent, [])

    def test_stayInsideUntilDwell_dentro_enviaDwellTrasSesentaSegundos(self):
        device, sent = self.build("phone-confirm")
        start = device.clock.now()
        device.move_to(30)
        device.stay_inside_until_dwell(expect="ARRIVAL")
        self.assertEqual(device.expected, [sim.Expected("ARRIVAL", start + timedelta(seconds=60))])
        self.assertEqual(sent[0]["type"], sim.DWELL)

    def test_virtualClock_alcanzaLaHoraReal_detiene(self):
        start = datetime(2026, 12, 21, 14, 0, tzinfo=UTC)
        clock = sim.VirtualClock(start, real_now=lambda: start + timedelta(seconds=30))
        with self.assertRaises(SystemExit):
            clock.sleep(60, "prueba")


if __name__ == "__main__":
    unittest.main()
