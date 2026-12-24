"""Unit and HTTP integration tests for backend/govt_data.py, /api/schemes, and /api/soil-rainfall."""
import json
import sys
import threading
import unittest
import urllib.error
import urllib.request
from http.server import ThreadingHTTPServer
from pathlib import Path
from unittest import mock

sys.path.insert(0, str(Path(__file__).parent))
import govt_data  # noqa: E402
import server  # noqa: E402


class GovtDataTests(unittest.TestCase):
    def test_schemes_trilingual_integrity_and_filtering(self):
        for lang in ("en", "mr", "hi"):
            res = govt_data.get_schemes(lang=lang)
            self.assertEqual(res["count"], 8)
            self.assertEqual(len(res["schemes"]), 8)
            for s in res["schemes"]:
                self.assertTrue(s["name"].strip())
                self.assertTrue(s["benefit_badge"].strip())
                self.assertTrue(s["summary"].strip())
                self.assertGreaterEqual(len(s["eligibility"]), 2)
                self.assertGreaterEqual(len(s["documents"]), 3)
                self.assertGreaterEqual(len(s["apply_steps"]), 3)
                self.assertTrue(s["portal_url"].startswith("https://"))

        irrig = govt_data.get_schemes(lang="mr", category="irrigation")
        self.assertEqual(irrig["count"], 2)
        self.assertEqual({s["id"] for s in irrig["schemes"]}, {"mahadbt-drip", "magel-tyala-shettale"})

    def test_soil_rainfall_mocked_live_metrics(self):
        fake_live = {
            "rain_30d_mm": 14.5,
            "soil_moisture_pct": 24.2,
            "soil_temp_c": 21.0,
            "fetched_at": 1735000000,
        }
        with mock.patch.object(govt_data, "_cached_live_metrics", return_value=(fake_live, False)):
            res = govt_data.get_soil_rainfall(lang="mr")
            self.assertEqual(res["rain_30d_mm"], 14.5)
            self.assertEqual(res["soil_moisture_pct"], 24.2)
            self.assertEqual(res["moisture_status"], "optimal")
            self.assertEqual(res["annual_normal_mm"], 680.0)
            self.assertEqual(len(res["monthly_normals"]), 12)
            self.assertEqual(len(res["soil"]["nutrients"]), 6)
            self.assertTrue(res["soil"]["portal_url"].startswith("https://"))

        # Dry threshold check
        dry_live = {**fake_live, "soil_moisture_pct": 12.0}
        with mock.patch.object(govt_data, "_cached_live_metrics", return_value=(dry_live, True)):
            res_dry = govt_data.get_soil_rainfall(lang="en")
            self.assertEqual(res_dry["moisture_status"], "dry")
            self.assertTrue(res_dry["cached"])

    def test_http_endpoints(self):
        fake_live = {
            "rain_30d_mm": 0.0,
            "soil_moisture_pct": 22.0,
            "soil_temp_c": 20.5,
            "fetched_at": 1735000000,
        }
        httpd = ThreadingHTTPServer(("127.0.0.1", 0), server.Handler)
        port = httpd.server_address[1]
        t = threading.Thread(target=httpd.serve_forever, daemon=True)
        t.start()
        try:
            with urllib.request.urlopen(f"http://127.0.0.1:{port}/api/schemes?lang=mr") as resp:
                self.assertEqual(resp.status, 200)
                data = json.loads(resp.read().decode("utf-8"))
                self.assertEqual(data["count"], 8)

            with self.assertRaises(urllib.error.HTTPError) as ctx:
                urllib.request.urlopen(f"http://127.0.0.1:{port}/api/schemes?lang=xx")
            self.assertEqual(ctx.exception.code, 400)

            with mock.patch.object(govt_data, "_cached_live_metrics", return_value=(fake_live, False)):
                with urllib.request.urlopen(f"http://127.0.0.1:{port}/api/soil-rainfall?lang=en") as resp:
                    self.assertEqual(resp.status, 200)
                    sr = json.loads(resp.read().decode("utf-8"))
                    self.assertEqual(sr["annual_normal_mm"], 680.0)
                    self.assertEqual(len(sr["monthly_normals"]), 12)
        finally:
            httpd.shutdown()
            httpd.server_close()


if __name__ == "__main__":
    unittest.main(verbosity=2)
