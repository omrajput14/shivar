"""Unit and HTTP integration tests for NASA POWER & precision agrometeorology in weather.py."""
from __future__ import annotations

import io
import json
import os
import sys
import tempfile
import threading
import unittest
import urllib.request
from datetime import datetime, timezone
from http.server import ThreadingHTTPServer
from pathlib import Path
from unittest import mock

sys.path.insert(0, str(Path(__file__).parent))
import circuit_breaker  # noqa: E402
import server  # noqa: E402
import weather  # noqa: E402


def _mock_open_meteo_payload(rain_prob: int = 10, wind_midday: float = 12.0, temp_midday: float = 34.0):
    return {
        "latitude": 20.46,
        "longitude": 75.01,
        "timezone": "Asia/Kolkata",
        "daily": {
            "time": [
                "2026-12-25",
                "2026-12-26",
                "2026-12-27",
                "2026-12-28",
                "2026-12-29",
                "2026-12-30",
                "2026-12-31",
            ],
            "weather_code": [0, 1, 2, 0, 0, 1, 0],
            "temperature_2m_max": [30.0, 31.0, 29.0, 30.0, 31.0, 30.0, 29.0],
            "temperature_2m_min": [14.0, 15.0, 16.0, 15.0, 14.0, 15.0, 14.0],
            "precipitation_probability_max": [rain_prob, 5, 10, 0, 0, 5, 0],
            "precipitation_sum": [0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0],
            "wind_speed_10m_max": [11.0, 10.0, 9.0, 8.0, 10.0, 9.0, 8.0],
            "et0_fao_evapotranspiration": [4.4, 4.5, 4.2, 4.0, 4.1, 4.3, 4.2],
        },
        "hourly": {
            "time": [f"2026-12-25T{h:02d}:00" for h in range(24)],
            "temperature_2m": [
                20.0 if h < 11 else (temp_midday if h <= 15 else 26.0)
                for h in range(24)
            ],
            "relative_humidity_2m": [
                65.0 if h < 11 else (36.0 if h <= 15 else 52.0)
                for h in range(24)
            ],
            "precipitation_probability": [
                rain_prob if h <= 10 else 0
                for h in range(24)
            ],
            "wind_speed_10m": [
                7.0 if h < 11 else (wind_midday if h <= 15 else 9.0)
                for h in range(24)
            ],
        },
    }


def _mock_nasa_payload():
    return {
        "properties": {
            "parameter": {
                "GWETROOT": {"20261220": 0.50, "20261221": 0.52, "20261222": -999.0},
                "GWETTOP": {"20261220": 0.40, "20261221": 0.41, "20261222": -999.0},
                "ALLSKY_SFC_SW_DWN": {"20261220": 15.0, "20261221": 17.0, "20261222": -999.0},
                "PRECTOTCORR": {"20261220": 2.5, "20261221": 1.0, "20261222": -999.0},
                "RH2M": {"20261220": 48.0, "20261221": 51.0, "20261222": -999.0},
            }
        }
    }


class _FakeHttpResp(io.BytesIO):
    def __enter__(self):
        return self

    def __exit__(self, *args):
        self.close()


class WeatherEngineTests(unittest.TestCase):
    def setUp(self):
        circuit_breaker.reset_all()

    def test_parse_nasa_agro_filters_sentinel_and_computes_normal(self):
        ref = datetime(2026, 12, 25, tzinfo=timezone.utc)
        parsed = weather.parse_nasa_agro_payload(_mock_nasa_payload(), ref_date=ref)
        self.assertIsNotNone(parsed)
        self.assertEqual(parsed["obs_date"], "2026-12-21")
        self.assertEqual(parsed["root_zone_wetness_pct"], 52.0)
        self.assertEqual(parsed["topsoil_wetness_pct"], 41.0)
        self.assertEqual(parsed["solar_mj_m2"], 16.0)
        self.assertEqual(parsed["rain_30d_mm"], 3.5)
        self.assertEqual(parsed["rh_pct"], 51.0)
        self.assertGreater(parsed["imd_normal_30d_mm"], 0.0)

    def test_fetch_weather_with_nasa_and_spray_windows(self):
        with tempfile.TemporaryDirectory() as tmpdir:
            with mock.patch.dict(os.environ, {"SHIVAR_CACHE_DIR": tmpdir}):
                def fake_urlopen(req, timeout=20):
                    url = req.full_url if hasattr(req, "full_url") else str(req)
                    if "power.larc.nasa.gov" in url:
                        return _FakeHttpResp(json.dumps(_mock_nasa_payload()).encode("utf-8"))
                    return _FakeHttpResp(
                        json.dumps(_mock_open_meteo_payload(rain_prob=5, wind_midday=20.0, temp_midday=35.0)).encode("utf-8")
                    )

                with mock.patch("urllib.request.urlopen", side_effect=fake_urlopen):
                    res = weather.fetch_weather(20.46, 75.01, "en")

        self.assertEqual(len(res["days"]), 7)
        self.assertEqual(res["days"][0]["et0_mm"], 4.4)
        self.assertIsNotNone(res["nasa"])
        self.assertEqual(res["nasa"]["root_zone_wetness_pct"], 52.0)

        slots = {s["slot"]: s for s in res["spray_windows"]}
        self.assertEqual(slots["morning"]["status"], "ideal")
        self.assertEqual(slots["midday"]["status"], "avoid")
        self.assertEqual(slots["evening"]["status"], "ideal")
        self.assertIn("Morning", res["best_spray_summary"])

        wb = res["water_budget"]
        self.assertEqual(wb["today_et0_mm"], 4.4)
        self.assertEqual(wb["drip_hours_today"], 2.0)
        self.assertLess(wb["net_balance_mm"], 0.0)

        # 30 - 14 = 16°C diurnal swing and tmin 14°C => dew_mildew
        self.assertEqual(res["disease_radar"]["risk_key"], "dew_mildew")

    def test_nasa_failure_degrades_gracefully(self):
        with tempfile.TemporaryDirectory() as tmpdir:
            with mock.patch.dict(os.environ, {"SHIVAR_CACHE_DIR": tmpdir}):
                def fake_urlopen(req, timeout=20):
                    url = req.full_url if hasattr(req, "full_url") else str(req)
                    if "power.larc.nasa.gov" in url:
                        raise TimeoutError("NASA timeout")
                    return _FakeHttpResp(json.dumps(_mock_open_meteo_payload()).encode("utf-8"))

                with mock.patch("urllib.request.urlopen", side_effect=fake_urlopen):
                    res = weather.fetch_weather(20.46, 75.01, "mr")

        self.assertIsNone(res["nasa"])
        self.assertEqual(len(res["days"]), 7)
        self.assertEqual(len(res["spray_windows"]), 3)
        self.assertIsNotNone(res["water_budget"])
        self.assertIsNotNone(res["disease_radar"])

    def test_weather_http_endpoint_returns_v2_fields(self):
        with tempfile.TemporaryDirectory() as tmpdir:
            old_cache = server.CACHE_DIR
            server.CACHE_DIR = Path(tmpdir)
            httpd = ThreadingHTTPServer(("127.0.0.1", 0), server.Handler)
            port = httpd.server_address[1]
            t = threading.Thread(target=httpd.serve_forever, daemon=True)
            t.start()
            try:
                orig_urlopen = urllib.request.urlopen

                def fake_urlopen(req, timeout=20):
                    url = req.full_url if hasattr(req, "full_url") else str(req)
                    if "127.0.0.1" in url:
                        return orig_urlopen(req, timeout=timeout)
                    if "power.larc.nasa.gov" in url:
                        return _FakeHttpResp(json.dumps(_mock_nasa_payload()).encode("utf-8"))
                    return _FakeHttpResp(json.dumps(_mock_open_meteo_payload()).encode("utf-8"))

                with mock.patch.dict(os.environ, {"SHIVAR_CACHE_DIR": tmpdir}), \
                     mock.patch("urllib.request.urlopen", side_effect=fake_urlopen):
                    with urllib.request.urlopen(f"http://127.0.0.1:{port}/weather?lang=mr", timeout=10) as resp:
                        self.assertEqual(resp.status, 200)
                        body = json.load(resp)
                self.assertIn("spray_windows", body)
                self.assertIn("water_budget", body)
                self.assertIn("nasa", body)
                self.assertIn("disease_radar", body)
                self.assertEqual(body["nasa"]["root_zone_wetness_pct"], 52.0)
            finally:
                httpd.shutdown()
                httpd.server_close()
                server.CACHE_DIR = old_cache


if __name__ == "__main__":
    unittest.main()
