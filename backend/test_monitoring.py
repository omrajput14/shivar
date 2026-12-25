"""Unit and HTTP tests for backend/monitoring.py and server /health + /metrics."""
import json
import sys
import threading
import unittest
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
                health = json.loads(r.read().decode("utf-8"))
                self.assertEqual(health["status"], "ok")
                self.assertEqual(health["service"], "shivar-krishimitra")
                self.assertEqual(health["rag_docs"], 33)
                self.assertIn("gemini_configured", health)
                self.assertIn("uptime_sec", health)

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
        finally:
            httpd.shutdown()
            httpd.server_close()


if __name__ == "__main__":
    unittest.main(verbosity=2)
