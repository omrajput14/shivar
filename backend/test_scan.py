"""Unit & HTTP integration tests for POST /api/scan and existing endpoints.

Run with:
    backend/.venv/bin/python backend/test_scan.py
"""
from __future__ import annotations

import io
import json
import os
import sys
import threading
import unittest
import urllib.error
import urllib.request
from http.server import ThreadingHTTPServer
from pathlib import Path
from types import SimpleNamespace
from unittest.mock import patch

from google.genai import errors as genai_errors
from PIL import Image

sys.path.insert(0, str(Path(__file__).parent))
import scanner  # noqa: E402
import server  # noqa: E402

EXPECTED_KEYS = {
    "crop_name",
    "plant_health",
    "problem",
    "water_advice",
    "fertilizer_advice",
    "treatment_steps",
    "safety_note",
}


def make_image_bytes(fmt: str = "PNG", size: tuple[int, int] = (32, 24), mode: str = "RGB") -> bytes:
    color = (60, 140, 80, 200) if mode == "RGBA" else (60, 140, 80)
    img = Image.new(mode, size, color)
    buf = io.BytesIO()
    img.save(buf, format=fmt)
    return buf.getvalue()


def encode_multipart(
    fields: dict[str, str],
    file_field: tuple[str, str, str, bytes] | None = None,
    boundary: str = "----KrishiMitraTestBoundary",
) -> tuple[str, bytes]:
    parts: list[bytes] = []
    for k, v in fields.items():
        parts.append(
            (
                f"--{boundary}\r\n"
                f'Content-Disposition: form-data; name="{k}"\r\n'
                f"Content-Type: text/plain; charset=utf-8\r\n\r\n"
            ).encode("utf-8")
            + v.encode("utf-8")
            + b"\r\n"
        )
    if file_field is not None:
        name, filename, mime, data = file_field
        parts.append(
            (
                f"--{boundary}\r\n"
                f'Content-Disposition: form-data; name="{name}"; filename="{filename}"\r\n'
                f"Content-Type: {mime}\r\n\r\n"
            ).encode("utf-8")
            + data
            + b"\r\n"
        )
    parts.append(f"--{boundary}--\r\n".encode("utf-8"))
    return f"multipart/form-data; boundary={boundary}", b"".join(parts)


class _QuietHandler(server.Handler):
    def log_message(self, format, *args):
        pass


class FakeModels:
    def __init__(self, response=None, exc: Exception | None = None):
        self.response = response
        self.exc = exc
        self.calls: list[dict] = []

    def generate_content(self, *, model, contents, config):
        self.calls.append({"model": model, "contents": contents, "config": config})
        if self.exc is not None:
            raise self.exc
        return self.response


class FakeClient:
    def __init__(self, response=None, exc: Exception | None = None):
        self.models = FakeModels(response=response, exc=exc)


class ScanEndpointTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.httpd = ThreadingHTTPServer(("127.0.0.1", 0), _QuietHandler)
        cls.port = cls.httpd.server_address[1]
        cls.base_url = f"http://127.0.0.1:{cls.port}"
        cls.thread = threading.Thread(target=cls.httpd.serve_forever, daemon=True)
        cls.thread.start()

    @classmethod
    def tearDownClass(cls):
        cls.httpd.shutdown()
        cls.httpd.server_close()

    def _request(self, method: str, path: str, body: bytes | None = None, headers: dict | None = None):
        req = urllib.request.Request(
            self.base_url + path,
            data=body,
            headers=headers or {},
            method=method,
        )
        try:
            with urllib.request.urlopen(req, timeout=10) as resp:
                raw = resp.read()
                return resp.status, dict(resp.headers), json.loads(raw.decode("utf-8")) if raw else None
        except urllib.error.HTTPError as e:
            raw = e.read()
            return e.code, dict(e.headers), json.loads(raw.decode("utf-8")) if raw else None

    def _post_scan(self, fields: dict[str, str], file_bytes: bytes | None, filename="plant.jpg", mime="image/jpeg"):
        file_field = ("image", filename, mime, file_bytes) if file_bytes is not None else None
        ctype, body = encode_multipart(fields, file_field=file_field)
        return self._request("POST", "/api/scan", body=body, headers={"Content-Type": ctype})

    def test_health_and_cors_options(self):
        status, headers, data = self._request("GET", "/health")
        self.assertEqual(status, 200)
        self.assertEqual(data, {"status": "ok"})
        self.assertEqual(headers.get("Access-Control-Allow-Origin"), "*")

        status, headers, _ = self._request("OPTIONS", "/api/scan")
        self.assertEqual(status, 204)
        self.assertEqual(headers.get("Access-Control-Allow-Origin"), "*")
        self.assertIn("POST", headers.get("Access-Control-Allow-Methods", ""))
        self.assertIn("OPTIONS", headers.get("Access-Control-Allow-Methods", ""))
        self.assertIn("Content-Type", headers.get("Access-Control-Allow-Headers", ""))

    def test_valid_mocked_scan_mr_hi_en_and_resize(self):
        samples = {
            "mr": {
                "is_plant": True,
                "crop_name": "केळी",
                "plant_health": "Mild Issue",
                "problem": "खालची पाने थोडी पिवळी पडली आहेत आणि माती कोरडी आहे.",
                "water_advice": "पाणी कमी आहे; आज संध्याकाळी मुळांजवळ हलके पाणी द्या.",
                "fertilizer_advice": "थोड्या प्रमाणात युरिया किंवा चांगले कुजलेले शेणखत द्या.",
                "treatment_steps": [
                    "खराब झालेली जुनी पाने काढून टाका.",
                    "कडुलिंबाच्या तेलाची हलकी फवारणी करा.",
                    "वाढ थांबल्यास कृषी केंद्राच्या सल्ल्याने फवारणी घ्या.",
                ],
                "safety_note": "कोणत्याही फवारणीपूर्वी जवळच्या कृषी सेवा केंद्रात अचूक प्रमाण तपासा.",
            },
            "hi": {
                "is_plant": True,
                "crop_name": "केला",
                "plant_health": "Healthy",
                "problem": "पूरा पौधा स्वस्थ और हरा दिख रहा है।",
                "water_advice": "पानी ठीक है; मिट्टी सूखने पर ही अगली सिंचाई करें।",
                "fertilizer_advice": "अभी किसी खाद की जरूरत नहीं है।",
                "treatment_steps": [
                    "पौधे के आसपास खरपतवार साफ रखें।",
                    "महीने में एक बार थोड़ी जैविक खाद डालें।",
                ],
                "safety_note": "कोई भी दवा डालने से पहले नजदीकी कृषि सेवा केंद्र से मात्रा जरूर पूछें।",
            },
            "en": {
                "is_plant": True,
                "crop_name": "Tomato",
                "plant_health": "Serious Issue",
                "problem": "Lower leaves are curling and turning brown with very damp soil.",
                "water_advice": "Watering looks too high; stop watering for 2 to 3 days so soil can dry.",
                "fertilizer_advice": "None needed right now until the roots recover.",
                "treatment_steps": [
                    "Trim heavily damaged lower leaves to improve airflow.",
                    "Spray mild neem oil in the cool evening.",
                    "Ask your local shop for a standard blight spray if spots spread.",
                ],
                "safety_note": "Confirm exact dosage at your local Krishi Seva Kendra before spraying.",
            },
        }
        wide_png = make_image_bytes(fmt="PNG", size=(1600, 900), mode="RGBA")
        notes = {
            "mr": "३ दिवसांपूर्वी पाणी दिले",
            "hi": "3 दिन पहले पानी दिया",
            "en": "watered 3 days ago",
        }
        for lang, payload in samples.items():
            parsed = scanner.PlantScanInternal.model_validate(payload)
            fake_client = FakeClient(response=SimpleNamespace(parsed=parsed, text=json.dumps(payload)))
            with patch.object(scanner, "load_gemini_api_key", return_value="test-dummy-key"), \
                 patch.object(scanner, "_create_client", return_value=fake_client):
                status, _, data = self._post_scan(
                    {"lang": lang, "note": notes[lang]},
                    wide_png,
                    filename="plant.png",
                    mime="image/png",
                )
            self.assertEqual(status, 200, f"failed for lang={lang}: {data}")
            self.assertEqual(set(data.keys()), EXPECTED_KEYS)
            self.assertNotIn("is_plant", data)
            self.assertEqual(data["plant_health"], payload["plant_health"])
            self.assertEqual(data["crop_name"], payload["crop_name"])
            self.assertGreaterEqual(len(data["treatment_steps"]), 2)
            self.assertLessEqual(len(data["treatment_steps"]), 3)

            # Verify resized RGB JPEG <= 1024px wide and farmer note included in prompt
            call = fake_client.models.calls[0]
            self.assertEqual(call["model"], scanner.get_scan_model())
            img_part, prompt_text = call["contents"]
            self.assertEqual(img_part.inline_data.mime_type, "image/jpeg")
            with Image.open(io.BytesIO(img_part.inline_data.data)) as sent_img:
                self.assertEqual(sent_img.mode, "RGB")
                self.assertEqual(sent_img.format, "JPEG")
                self.assertLessEqual(sent_img.width, 1024)
            self.assertIn(notes[lang], prompt_text)

    def test_valid_webp_and_json_text_fallback(self):
        webp_bytes = make_image_bytes(fmt="WEBP", size=(400, 300), mode="RGB")
        payload = {
            "is_plant": True,
            "crop_name": "Onion",
            "plant_health": "Healthy",
            "problem": "Plant looks healthy.",
            "water_advice": "Watering is okay; keep soil lightly moist.",
            "fertilizer_advice": "None needed right now.",
            "treatment_steps": ["Keep checking leaves weekly.", "Remove weeds around the base."],
            "safety_note": "Confirm dosage at your local Krishi Seva Kendra.",
        }
        fake_client = FakeClient(response=SimpleNamespace(parsed=None, text=json.dumps(payload)))
        with patch.object(scanner, "load_gemini_api_key", return_value="test-dummy-key"), \
             patch.object(scanner, "_create_client", return_value=fake_client):
            status, _, data = self._post_scan(
                {"lang": "en"},
                webp_bytes,
                filename="onion.webp",
                mime="image/webp",
            )
        self.assertEqual(status, 200)
        self.assertEqual(set(data.keys()), EXPECTED_KEYS)

    def test_non_plant_or_blurry_returns_400(self):
        payload = {
            "is_plant": False,
            "crop_name": "",
            "plant_health": "Healthy",
            "problem": "",
            "water_advice": "",
            "fertilizer_advice": "",
            "treatment_steps": [],
            "safety_note": "",
        }
        img = make_image_bytes(fmt="JPEG")
        for lang in ("mr", "hi", "en"):
            fake_client = FakeClient(response=SimpleNamespace(parsed=scanner.PlantScanInternal.model_validate(payload)))
            with patch.object(scanner, "load_gemini_api_key", return_value="test-dummy-key"), \
                 patch.object(scanner, "_create_client", return_value=fake_client):
                status, _, data = self._post_scan({"lang": lang}, img)
            self.assertEqual(status, 400)
            self.assertEqual(data["error"], "not_a_plant")
            self.assertTrue(data["message"])

    def test_corrupt_and_empty_image_return_400(self):
        for lang in ("mr", "hi", "en"):
            status, _, data = self._post_scan({"lang": lang}, b"not-an-image-at-all")
            self.assertEqual(status, 400)
            self.assertEqual(data["error"], "invalid_image")
            self.assertTrue(data["message"])

        status, _, data = self._post_scan({"lang": "en"}, b"")
        self.assertEqual(status, 400)
        self.assertEqual(data["error"], "invalid_image")

        # GIF is unsupported
        gif_bytes = make_image_bytes(fmt="GIF")
        status, _, data = self._post_scan({"lang": "en"}, gif_bytes, filename="x.gif", mime="image/gif")
        self.assertEqual(status, 400)
        self.assertEqual(data["error"], "invalid_image")

    def test_missing_image_field_and_invalid_lang_return_400(self):
        status, _, data = self._post_scan({"lang": "en"}, None)
        self.assertEqual(status, 400)
        self.assertEqual(data["error"], "invalid_image")

        img = make_image_bytes(fmt="JPEG")
        status, _, data = self._post_scan({"lang": "fr"}, img)
        self.assertEqual(status, 400)
        self.assertEqual(data["error"], "invalid_lang")

    def test_oversized_image_returns_413(self):
        # 10 MB + 1 byte (fits inside 11 MB envelope so localized lang is preserved)
        too_big = b"\xff\xd8\xff" + b"0" * (scanner.MAX_IMAGE_BYTES)
        status, _, data = self._post_scan({"lang": "en"}, too_big)
        self.assertEqual(status, 413)
        self.assertEqual(data["error"], "image_too_large")
        self.assertIn("10 MB", data["message"])

        # Envelope > 11 MB rejected before reading full body
        huge_body_len = scanner.MAX_MULTIPART_BYTES + 1024
        with self.assertRaises((OSError, urllib.error.HTTPError)):
            req = urllib.request.Request(
                self.base_url + "/api/scan",
                data=b"x" * huge_body_len,
                headers={"Content-Type": "multipart/form-data; boundary=abc"},
                method="POST",
            )
            try:
                urllib.request.urlopen(req, timeout=5)
            except urllib.error.HTTPError as e:
                self.assertEqual(e.code, 413)
                payload = json.loads(e.read().decode("utf-8"))
                self.assertEqual(payload["error"], "image_too_large")
                raise

    def test_missing_api_key_returns_503(self):
        img = make_image_bytes(fmt="PNG")
        with patch.object(scanner, "load_gemini_api_key", return_value=None):
            status, _, data = self._post_scan({"lang": "mr"}, img, filename="p.png", mime="image/png")
        self.assertEqual(status, 503)
        self.assertEqual(data["error"], "missing_api_key")
        self.assertIn("GEMINI_API_KEY", data["message"])

    def test_upstream_errors_and_timeout_mapped_cleanly(self):
        img = make_image_bytes(fmt="JPEG")
        cases = [
            (genai_errors.ClientError(404, {"error": {"message": "not found"}}), 502, "model_not_found"),
            (genai_errors.ClientError(429, {"error": {"message": "quota"}}), 503, "rate_limited"),
            (genai_errors.ClientError(401, {"error": {"message": "bad key"}}), 503, "invalid_api_key"),
            (genai_errors.ServerError(500, {"error": {"message": "boom"}}), 503, "upstream_unavailable"),
            (TimeoutError("timed out"), 503, "timeout"),
            (RuntimeError("unexpected secret-key-leak"), 502, "upstream_error"),
        ]
        for exc, expected_status, expected_code in cases:
            fake_client = FakeClient(exc=exc)
            with patch.object(scanner, "load_gemini_api_key", return_value="test-dummy-key"), \
                 patch.object(scanner, "_create_client", return_value=fake_client):
                status, _, data = self._post_scan({"lang": "en"}, img)
            self.assertEqual(status, expected_status, f"for {exc}: got {status} {data}")
            self.assertEqual(data["error"], expected_code)
            self.assertNotIn("secret-key-leak", data["message"])


    def test_env_loading_respects_process_env(self):
        with patch.dict(os.environ, {"GEMINI_SCAN_MODEL": "gemini-custom-test"}):
            self.assertEqual(scanner.get_scan_model(), "gemini-custom-test")


if __name__ == "__main__":
    unittest.main(verbosity=2)
