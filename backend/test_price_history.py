"""Unit and HTTP integration tests for backend/price_history.py and /mandi/history."""
import json
import sys
import tempfile
import threading
import unittest
import urllib.error
import urllib.request
from http.server import ThreadingHTTPServer
from pathlib import Path
from unittest import mock

sys.path.insert(0, str(Path(__file__).parent))
import price_history  # noqa: E402
import server  # noqa: E402


class PriceHistoryTests(unittest.TestCase):
    def setUp(self):
        self._tmp = tempfile.TemporaryDirectory()
        self.db_path = Path(self._tmp.name) / "test_history.db"

    def tearDown(self):
        self._tmp.cleanup()

    def test_record_rows_upsert_idempotent(self):
        rows = [
            {
                "market": "Yawal",
                "market_en": "Yawal",
                "state": "Maharashtra",
                "variety": "No. 1",
                "variety_key": "No. 1",
                "date": "20/12/2026",
                "min": 950,
                "modal": 1000,
                "max": 1150,
                "arrival": 120,
                "source": "MSAMB",
            },
            # Duplicate same key with updated modal price
            {
                "market": "Yawal",
                "market_en": "Yawal",
                "state": "Maharashtra",
                "variety": "No. 1",
                "variety_key": "No. 1",
                "date": "20/12/2026",
                "min": 980,
                "modal": 1080,
                "max": 1200,
                "arrival": None,
                "source": "MSAMB",
            },
        ]
        written = price_history.record_rows("banana", rows, db_path=self.db_path)
        self.assertEqual(written, 2)
        hist = price_history.get_history("banana", "Yawal", "Maharashtra", "No. 1", db_path=self.db_path)
        self.assertEqual(len(hist["points"]), 1)
        self.assertEqual(hist["points"][0]["modal"], 1080.0)
        # COALESCE preserves earlier non-null arrival
        self.assertEqual(hist["points"][0]["arrival"], 120.0)

    def test_sparklines_chronological_and_capped(self):
        rows = [
            {
                "market_en": "Yawal",
                "state": "Maharashtra",
                "variety_key": "No. 1",
                "date": f"{d:02d}/12/2026",
                "min": 900 + d * 10,
                "modal": 1000 + d * 10,
                "max": 1100 + d * 10,
                "source": "MSAMB",
            }
            for d in range(1, 11)
        ]
        price_history.record_rows("banana", rows, db_path=self.db_path)
        sp = price_history.get_sparklines("banana", max_points=7, db_path=self.db_path)
        vals = sp[("Yawal", "Maharashtra", "No. 1")]
        self.assertEqual(len(vals), 7)
        self.assertEqual(vals, [1040.0, 1050.0, 1060.0, 1070.0, 1080.0, 1090.0, 1100.0])

    def test_get_history_stats_and_variety_fallback(self):
        rows = [
            {
                "market_en": "Lasalgaon",
                "state": "Maharashtra",
                "variety_key": "Red",
                "date": "18/12/2026",
                "min": 1200,
                "modal": 1400,
                "max": 1600,
                "arrival": 500,
                "source": "MSAMB",
            },
            {
                "market_en": "Lasalgaon",
                "state": "Maharashtra",
                "variety_key": "Red",
                "date": "20/12/2026",
                "min": 1300,
                "modal": 1540,
                "max": 1700,
                "arrival": 620,
                "source": "MSAMB",
            },
            {
                "market_en": "Lasalgaon",
                "state": "Maharashtra",
                "variety_key": "Red",
                "date": "22/12/2026",
                "min": 1450,
                "modal": 1680,
                "max": 1850,
                "arrival": 580,
                "source": "MSAMB",
            },
            # Sparse requested variety should fall back to "Red" (3 points > 1 point)
            {
                "market_en": "Lasalgaon",
                "state": "Maharashtra",
                "variety_key": "Other",
                "date": "22/12/2026",
                "min": 1000,
                "modal": 1100,
                "max": 1200,
                "arrival": 20,
                "source": "Agmarknet",
            },
        ]
        price_history.record_rows("onion", rows, db_path=self.db_path)
        hist = price_history.get_history(
            "onion", "lasalgaon", state="maharashtra", variety_key="Other", days=30, db_path=self.db_path
        )
        self.assertEqual(hist["variety"], "Red")
        self.assertEqual(len(hist["points"]), 3)
        self.assertEqual(hist["min_modal"], 1400.0)
        self.assertEqual(hist["max_modal"], 1680.0)
        self.assertEqual(hist["avg_modal"], 1540.0)
        self.assertEqual(hist["change_pct"], 20.0)
        self.assertEqual(hist["points"][0]["label"], "18/12")

    def test_http_history_endpoint(self):
        rows = [
            {
                "market_en": "Yawal",
                "state": "Maharashtra",
                "variety_key": "No. 1",
                "date": "23/12/2026",
                "min": 1000,
                "modal": 1085,
                "max": 1350,
                "arrival": 4490,
                "source": "MSAMB",
            },
            {
                "market_en": "Yawal",
                "state": "Maharashtra",
                "variety_key": "No. 1",
                "date": "24/12/2026",
                "min": 1050,
                "modal": 1120,
                "max": 1380,
                "arrival": 4100,
                "source": "MSAMB",
            },
        ]
        price_history.record_rows("banana", rows, db_path=self.db_path)

        with mock.patch.object(price_history, "DEFAULT_DB_PATH", self.db_path):
            httpd = ThreadingHTTPServer(("127.0.0.1", 0), server.Handler)
            port = httpd.server_address[1]
            t = threading.Thread(target=httpd.serve_forever, daemon=True)
            t.start()
            try:
                # 200 valid request
                with urllib.request.urlopen(
                    f"http://127.0.0.1:{port}/mandi/history?crop=banana&market=Yawal&days=30"
                ) as resp:
                    self.assertEqual(resp.status, 200)
                    data = json.loads(resp.read().decode("utf-8"))
                    self.assertEqual(data["market"], "Yawal")
                    self.assertEqual(len(data["points"]), 2)
                    self.assertEqual(data["avg_modal"], 1102.5)

                # 400 missing market
                with self.assertRaises(urllib.error.HTTPError) as ctx:
                    urllib.request.urlopen(f"http://127.0.0.1:{port}/mandi/history?crop=banana")
                self.assertEqual(ctx.exception.code, 400)

                # 400 invalid crop
                with self.assertRaises(urllib.error.HTTPError) as ctx:
                    urllib.request.urlopen(
                        f"http://127.0.0.1:{port}/mandi/history?crop=mango&market=Yawal"
                    )
                self.assertEqual(ctx.exception.code, 400)
            finally:
                httpd.shutdown()
                httpd.server_close()


if __name__ == "__main__":
    unittest.main(verbosity=2)
