"""Unit and HTTP tests for backend/monitoring.py and server /health + /metrics."""
import gzip
import json
import sys
import threading
import unittest
import urllib.error
import urllib.request
from http.server import ThreadingHTTPServer
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent))
import monitoring  # noqa: E402
import server  # noqa: E402


class MonitoringTests(unittest.TestCase):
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
                self.assertEqual(health["rag_docs"], 33)
                self.assertIn("gemini_configured", health)
                self.assertIn("uptime_sec", health)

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


if __name__ == "__main__":
    unittest.main(verbosity=2)
