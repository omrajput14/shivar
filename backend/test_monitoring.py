"""Unit and HTTP tests for backend/monitoring.py and server /health + /metrics."""
import contextlib
import gzip
import io
import json
import os
import sys
import tempfile
import threading
import unittest
import urllib.error
import urllib.request
from http.server import ThreadingHTTPServer
from pathlib import Path
from unittest.mock import patch

sys.path.insert(0, str(Path(__file__).parent))
import circuit_breaker  # noqa: E402
import compare  # noqa: E402
import monitoring  # noqa: E402
import server  # noqa: E402
import weather  # noqa: E402


class MonitoringTests(unittest.TestCase):
    def tearDown(self):
        circuit_breaker.reset_all()
        server.AI_RATE_LIMITER.reset()
    def test_record_request_and_prometheus_format(self):
        before = monitoring.get_metrics()["requests_total"]
        monitoring.record_request("GET", "/weather?lang=mr", 200, 12.5)
        monitoring.record_request("GET", "/weather?lang=en", 200, 38.0)
        monitoring.record_request("POST", "/api/chat", 400, 5.0)
        monitoring.record_sync(True, "ok")

        m = monitoring.get_metrics()
        self.assertGreaterEqual(m["requests_total"], before + 3)
        self.assertGreaterEqual(m["errors_4xx"], 1)
        self.assertIn("GET /weather", m["endpoints"])
        self.assertGreaterEqual(m["endpoints"]["GET /weather"]["p95_ms"], m["endpoints"]["GET /weather"]["p50_ms"])
        self.assertTrue(m["last_sync_ok"])
        self.assertIsNotNone(m["last_sync_at"])

        prom = monitoring.format_prometheus()
        self.assertIn("shivar_http_requests_total", prom)
        self.assertIn("shivar_sync_runs_total", prom)
        self.assertIn("shivar_uptime_seconds", prom)

    def test_http_health_and_metrics_endpoints(self):
        httpd = ThreadingHTTPServer(("127.0.0.1", 0), server.Handler)
        port = httpd.server_address[1]
        t = threading.Thread(target=httpd.serve_forever, daemon=True)
        t.start()
        try:
            with urllib.request.urlopen(f"http://127.0.0.1:{port}/health") as r:
                self.assertEqual(r.status, 200)
                self.assertEqual(r.headers.get("Cache-Control"), "no-store")
                self.assertEqual(r.headers.get("X-Content-Type-Options"), "nosniff")
                health = json.loads(r.read().decode("utf-8"))
                self.assertEqual(health["status"], "ok")
                self.assertEqual(health["service"], "shivar-krishimitra")
                self.assertEqual(health["rag_docs"], 39)
                self.assertIn("gemini_configured", health)
                self.assertIn("uptime_sec", health)
                self.assertIn("circuits_open", health)

            req_gz = urllib.request.Request(
                f"http://127.0.0.1:{port}/api/knowledge/pack?lang=mr",
                headers={"Accept-Encoding": "gzip"},
            )
            with urllib.request.urlopen(req_gz) as r:
                self.assertEqual(r.status, 200)
                self.assertEqual(r.headers.get("Content-Encoding"), "gzip")
                self.assertEqual(r.headers.get("Vary"), "Accept-Encoding")
                self.assertEqual(r.headers.get("X-Content-Type-Options"), "nosniff")
                self.assertEqual(r.headers.get("Cache-Control"), "public, max-age=300")
                raw_gz = r.read()
                decompressed = gzip.decompress(raw_gz)
                self.assertLess(len(raw_gz), len(decompressed) * 0.5)
                pack = json.loads(decompressed.decode("utf-8"))
                self.assertGreater(len(pack.get("articles", [])), 0)

            with urllib.request.urlopen(f"http://127.0.0.1:{port}/metrics") as r:
                self.assertEqual(r.status, 200)
                metrics = json.loads(r.read().decode("utf-8"))
                self.assertIn("requests_total", metrics)
                self.assertIn("endpoints", metrics)
                self.assertIn("circuits", metrics)

            with urllib.request.urlopen(f"http://127.0.0.1:{port}/metrics?format=prom") as r:
                self.assertEqual(r.status, 200)
                self.assertIn("text/plain", r.headers.get("Content-Type", ""))
                text = r.read().decode("utf-8")
                self.assertIn("shivar_http_requests_total", text)

            bad_coord_paths = [
                "/weather?lat=nan&lon=75",
                "/weather?lat=abc",
                "/mandi?crop=banana&lat=999",
                "/api/soil-rainfall?lon=-250",
            ]
            for path in bad_coord_paths:
                with self.assertRaises(urllib.error.HTTPError) as ctx:
                    urllib.request.urlopen(f"http://127.0.0.1:{port}{path}")
                self.assertEqual(ctx.exception.code, 400, f"Expected 400 for {path}")
                err_body = json.loads(ctx.exception.read().decode("utf-8"))
                self.assertIn("lat/lon", err_body.get("error", ""))
                ctx.exception.close()
        finally:
            httpd.shutdown()
            httpd.server_close()

    def test_rate_limiter_window_expiry(self):
        now = [100.0]
        limiter = server.RateLimiter(max_requests=2, window_sec=60, time_fn=lambda: now[0])
        self.assertEqual(limiter.allow("1.2.3.4"), (True, 0))
        now[0] = 110.0
        self.assertEqual(limiter.allow("1.2.3.4"), (True, 0))
        allowed, retry = limiter.allow("1.2.3.4")
        self.assertFalse(allowed)
        self.assertEqual(retry, 50)
        # Separate IP unaffected
        self.assertEqual(limiter.allow("5.6.7.8"), (True, 0))
        # After window expires, first IP allowed again
        now[0] = 161.0
        self.assertEqual(limiter.allow("1.2.3.4"), (True, 0))

    def test_ai_endpoints_per_ip_rate_limiting(self):
        orig = server.AI_RATE_LIMITER
        server.AI_RATE_LIMITER = server.RateLimiter(max_requests=2, window_sec=60)
        httpd = ThreadingHTTPServer(("127.0.0.1", 0), server.Handler)
        port = httpd.server_address[1]
        t = threading.Thread(target=httpd.serve_forever, daemon=True)
        t.start()
        try:
            def post_ask(ip: str):
                req = urllib.request.Request(
                    f"http://127.0.0.1:{port}/api/ask",
                    data=b"{}",
                    method="POST",
                    headers={"Content-Type": "application/json", "X-Forwarded-For": ip},
                )
                try:
                    with urllib.request.urlopen(req) as r:
                        return r.status, r.headers, json.loads(r.read().decode("utf-8"))
                except urllib.error.HTTPError as e:
                    body = json.loads(e.read().decode("utf-8"))
                    hdrs = e.headers
                    code = e.code
                    e.close()
                    return code, hdrs, body

            s1, _, _ = post_ask("203.0.113.10")
            s2, _, _ = post_ask("203.0.113.10")
            self.assertEqual(s1, 400)
            self.assertEqual(s2, 400)

            s3, h3, b3 = post_ask("203.0.113.10")
            self.assertEqual(s3, 429)
            self.assertEqual(b3.get("error"), "rate_limited")
            self.assertTrue(h3.get("Retry-After"))

            # Different client IP is not blocked
            s_other, _, _ = post_ask("203.0.113.20")
            self.assertEqual(s_other, 400)
        finally:
            server.AI_RATE_LIMITER = orig
            httpd.shutdown()
            httpd.server_close()

    def test_circuit_breaker_lifecycle(self):
        now = [100.0]
        cb = circuit_breaker.CircuitBreaker(
            "test_upstream",
            failure_threshold=3,
            recovery_timeout_sec=300.0,
            time_fn=lambda: now[0],
        )
        calls = [0]

        def fail():
            calls[0] += 1
            raise RuntimeError("boom")

        def succeed():
            calls[0] += 1
            return "ok"

        for _ in range(3):
            with self.assertRaises(RuntimeError):
                cb.call(fail)
        self.assertEqual(calls[0], 3)
        self.assertEqual(cb.snapshot()["state"], "open")

        # While open, function must NOT be invoked
        with self.assertRaises(circuit_breaker.CircuitOpenError):
            cb.call(succeed)
        self.assertEqual(calls[0], 3)

        # Past recovery timeout -> half_open; probe fails -> re-opens
        now[0] = 401.0
        self.assertEqual(cb.snapshot()["state"], "half_open")
        with self.assertRaises(RuntimeError):
            cb.call(fail)
        self.assertEqual(calls[0], 4)
        self.assertEqual(cb.snapshot()["state"], "open")

        # Past recovery timeout again -> half_open; probe succeeds -> closed
        now[0] = 702.0
        self.assertEqual(cb.call(succeed), "ok")
        self.assertEqual(calls[0], 5)
        self.assertEqual(cb.snapshot()["state"], "closed")
        self.assertEqual(cb.snapshot()["failures"], 0)

    def test_weather_stale_cache_when_circuit_open(self):
        with tempfile.TemporaryDirectory() as tmp:
            cache_dir = Path(tmp)
            cache_file = cache_dir / "weather_v2_20.46_75.01_mr.json"
            cache_file.write_text(
                json.dumps({"location": {"lat": 20.46, "lon": 75.01}, "days": [], "fetched_at": 1}),
                encoding="utf-8",
            )
            old_ts = 1000.0
            os.utime(cache_file, (old_ts, old_ts))

            breaker = circuit_breaker.get_breaker("open_meteo_weather", 3, 300.0)
            for _ in range(3):
                breaker.record_failure()

            with patch.object(server, "CACHE_DIR", cache_dir), \
                 patch.object(weather, "fetch_weather", side_effect=AssertionError("should not call upstream")):
                result = server.get_weather_cached(20.46, 75.01, "mr")

            self.assertTrue(result["cached"])
            self.assertTrue(result["stale_cache"])

    def test_mandi_does_not_poison_cache_on_total_upstream_failure(self):
        with patch.object(compare, "load_key", return_value="dummy-key"), \
             patch.object(compare, "from_msamb", side_effect=RuntimeError("msamb down")), \
             patch.object(compare, "from_agmarknet", side_effect=RuntimeError("agmarknet down")):
            with self.assertRaises(RuntimeError):
                compare.build("banana")

    def test_structured_json_request_log(self):
        httpd = ThreadingHTTPServer(("127.0.0.1", 0), server.Handler)
        port = httpd.server_address[1]
        t = threading.Thread(target=httpd.serve_forever, daemon=True)
        t.start()
        buf = io.StringIO()
        logged = threading.Event()
        real_log_event = server.log_event

        def _wrapped_log_event(level, event, **fields):
            try:
                real_log_event(level, event, **fields)
            finally:
                if event == "http_request":
                    logged.set()

        try:
            with patch.dict(os.environ, {"SHIVAR_LOG_FORMAT": "json"}), \
                 patch.object(server, "log_event", side_effect=_wrapped_log_event), \
                 contextlib.redirect_stdout(buf):
                with urllib.request.urlopen(f"http://127.0.0.1:{port}/health?foo=bar") as r:
                    self.assertEqual(r.status, 200)
                self.assertTrue(
                    logged.wait(timeout=2.0),
                    "timed out waiting for http_request log",
                )
            lines = [ln for ln in buf.getvalue().splitlines() if ln.strip()]
            self.assertGreaterEqual(len(lines), 1)
            entry = json.loads(lines[-1])
            self.assertEqual(entry["event"], "http_request")
            self.assertEqual(entry["method"], "GET")
            self.assertEqual(entry["path"], "/health")
            self.assertEqual(entry["status"], 200)
            self.assertGreaterEqual(entry["latency_ms"], 0.0)
            self.assertIn("ts", entry)
            self.assertIn("level", entry)
        finally:
            httpd.shutdown()
            httpd.server_close()


if __name__ == "__main__":
    unittest.main(verbosity=2)
