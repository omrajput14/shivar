"""Unit & HTTP integration tests for backend/assistant.py (Unified KrishiMitra /api/chat)."""
import base64
import io
import json
import sys
import threading
import types
import unittest
import urllib.error
import urllib.request
from http.server import ThreadingHTTPServer
from pathlib import Path
from unittest import mock

from PIL import Image

sys.path.insert(0, str(Path(__file__).parent))
import assistant  # noqa: E402
import scanner  # noqa: E402
import server  # noqa: E402


class FakeResponse:
    def __init__(self, obj):
        self.parsed = obj
        self.text = None


class FakeClient:
    def __init__(self, obj):
        self.last_contents = None
        self.models = types.SimpleNamespace(generate_content=self._gen)
        self._obj = obj

    def _gen(self, **kwargs):
        self.last_contents = kwargs.get("contents")
        return FakeResponse(self._obj)


def _sample_jpeg_b64() -> str:
    img = Image.new("RGB", (64, 64), (40, 140, 60))
    buf = io.BytesIO()
    img.save(buf, format="JPEG")
    return base64.b64encode(buf.getvalue()).decode("ascii")


def _mock_weather(_lat, _lon, _lang):
    return {
        "days": [
            {
                "date": "2026-12-25",
                "temp_max": 30.2,
                "temp_min": 14.5,
                "rain_prob_pct": 10,
                "rain_mm": 0.0,
                "wind_max_kmh": 9.4,
                "spray_status": "ok",
                "advisory": "फवारणी व शेतीच्या कामासाठी योग्य हवामान",
            },
            {
                "date": "2026-12-26",
                "temp_max": 31.0,
                "temp_min": 15.0,
                "rain_prob_pct": 5,
                "rain_mm": 0.0,
                "wind_max_kmh": 8.0,
                "spray_status": "ok",
            },
        ]
    }


def _mock_mandi(crop="banana", sort_by="distance"):
    return {
        "crop": crop,
        "records": [
            {
                "market_en": "Yawal",
                "market": {"en": "Yawal", "mr": "यावल", "hi": "यावल"},
                "state": "Maharashtra",
                "distance_km": 68,
                "min": 1450,
                "modal": 1800,
                "max": 2100,
                "stale": False,
            }
        ],
    }


def _mock_soil(lat=20.46, lon=75.01, lang="mr"):
    return {
        "region": "वाडे, चाळीसगाव",
        "soil_moisture_pct": 24.5,
        "rain_30d_mm": 12.0,
        "moisture_status": "optimal",
        "field_advisory": "मातीतील ओलावा योग्य पातळीवर आहे.",
        "soil": {"ph_range": "7.4 – 8.2"},
    }


class AssistantTests(unittest.TestCase):
    def setUp(self):
        server.AI_RATE_LIMITER.reset()

    def test_intent_detection(self):
        farm = {"plots": [{"name": "वाडे केळी", "crop": "banana", "acres": 2.0}], "preferred_crop": "banana"}
        i1 = assistant.detect_intents("माझ्या केळीचा आजचा बाजारभाव आणि नफा सांगा", [], False, farm)
        self.assertEqual(i1["crop"], "banana")
        self.assertTrue(i1["needs_mandi"])
        self.assertTrue(i1["needs_planner"])

        i2 = assistant.detect_intents("महाडीबीटी ठिबक अनुदान किती मिळते?", [], False, farm)
        self.assertTrue(i2["needs_schemes"])

        i3 = assistant.detect_intents("चाळीसगाव काळी माती ओलावा आणि सामू", [], False, farm)
        self.assertTrue(i3["needs_soil"])

        i4 = assistant.detect_intents("", [], True, farm)
        self.assertTrue(i4["needs_weather"])

    def test_live_farm_weather_mandi_planner_chat(self):
        fake_obj = assistant.ChatResponseInternal(
            answer="आज वाडे परिसरात हवामान फवारणीसाठी योग्य आहे आणि यावल बाजारात केळीचा भाव ₹1,800/क्विंटल आहे.",
            action_steps=["यावल बाजारात विक्रीपूर्वी ग्रेडिंग करा."],
            safety_note="",
            suggested_actions=[
                assistant.ChatSuggestedActionInternal(type="open_markets", label="केळी बाजारभाव", crop="banana"),
                assistant.ChatSuggestedActionInternal(type="open_url", label="Bad", url="javascript:alert(1)"),
            ],
            follow_up_chips=["उद्या पाऊस आहे का?"],
        )
        client = FakeClient(fake_obj)
        farm = {
            "plots": [
                {
                    "name": "वाडे ग्रँड नैन केळी",
                    "crop": "banana",
                    "acres": 2.0,
                    "days_since_sowing": 78,
                    "spent_inr": 18000,
                    "revenue_inr": 0,
                    "sold_qtl": 0,
                    "pending_tasks": ["ठिबक ॲसिड ट्रीटमेंट"],
                }
            ]
        }
        res = assistant.chat_with_krishimitra(
            message="आज हवामान फवारणीसाठी योग्य आहे का आणि माझ्या केळीला यावल बाजारभाव किती आहे?",
            lang="mr",
            farm_context=farm,
            weather_provider=_mock_weather,
            mandi_provider=_mock_mandi,
            soil_provider=_mock_soil,
            client=client,
            use_embeddings=False,
        )
        kinds = {c["kind"] for c in res["live_cards"]}
        self.assertIn("weather", kinds)
        self.assertIn("mandi", kinds)
        self.assertIn("planner", kinds)
        self.assertIn("weather", res["used_sources"])
        self.assertIn("mandi", res["used_sources"])
        self.assertIn("planner", res["used_sources"])
        # Unsafe javascript: URL filtered out
        self.assertEqual(len(res["suggested_actions"]), 1)
        self.assertEqual(res["suggested_actions"][0]["type"], "open_markets")
        self.assertIsNone(res["plant_assessment"])

    def test_scheme_query_attaches_citation_and_open_schemes_action(self):
        fake_obj = assistant.ChatResponseInternal(
            answer="महाडीबीटी ठिबक सिंचन योजनेअंतर्गत ७५ ते ८०% अनुदान मिळते.",
            action_steps=["mahadbt.maharashtra.gov.in वर अर्ज करा."],
            follow_up_chips=["कोणती कागदपत्रे लागतात?"],
        )
        res = assistant.chat_with_krishimitra(
            message="केळीसाठी महाडीबीटी ठिबक सिंचन अनुदान किती मिळते?",
            lang="mr",
            client=FakeClient(fake_obj),
            use_embeddings=False,
        )
        self.assertTrue(res["citations"])
        self.assertEqual(res["citations"][0]["doc_id"], "scheme-mahadbt-drip")
        self.assertIn("schemes", res["used_sources"])
        self.assertTrue(
            any(a["type"] == "open_schemes" and a["scheme_id"] == "mahadbt-drip" for a in res["suggested_actions"])
        )

    def test_multimodal_photo_diagnosis_merges_rag_and_planner_action(self):
        fake_obj = assistant.ChatResponseInternal(
            answer="हा केळीवरील सिगाटोका करपा (Sigatoka Leaf Spot) आहे. आज हवामान फवारणीसाठी योग्य आहे.",
            action_steps=[
                "खालची डागलेली पाने कापून शेताबाहेर नष्ट करा.",
                "प्रोपिकोनाझोल २५% ईसी (Propiconazole 25% EC) स्टिकरसह फवारा.",
            ],
            follow_up_chips=["फवारणी किती दिवसांनी रिपीट करू?"],
            plant_assessment=assistant.ChatPlantAssessmentInternal(
                is_plant=True,
                crop_name="केळी (Banana)",
                plant_health="Serious Issue",
                confidence_pct=86,
                uncertainty_note="पानाच्या खालच्या बाजूला तपकिरी रेघा तपासा.",
                diagnosis="सिगाटोका करपा (Sigatoka Leaf Spot)",
                why_it_happened="सकाळचे दव व जास्त आर्द्रतेमुळे बुरशी पसरते.",
                water_advice="ठिबकनेच पाणी द्या, पाने ओली करू नका.",
                fertilizer_advice="जास्त युरिया टाळा; पोटॅश ०:०:५० द्या.",
            ),
        )
        res = assistant.chat_with_krishimitra(
            message="",
            lang="mr",
            image_base64=_sample_jpeg_b64(),
            weather_provider=_mock_weather,
            client=FakeClient(fake_obj),
            use_embeddings=False,
        )
        self.assertIsNotNone(res["plant_assessment"])
        self.assertEqual(res["plant_assessment"]["confidence_level"], "High")
        self.assertTrue(any(c["doc_id"] == "banana-sigatoka" for c in res["citations"]))
        self.assertTrue(any(a["type"] == "add_planner_task" for a in res["suggested_actions"]))
        self.assertTrue(any(c["kind"] == "weather" for c in res["live_cards"]))

    def test_non_plant_photo_returns_graceful_retry_answer(self):
        fake_obj = assistant.ChatResponseInternal(
            answer="",
            action_steps=[],
            plant_assessment=assistant.ChatPlantAssessmentInternal(
                is_plant=False,
                crop_name="",
                plant_health="Healthy",
                confidence_pct=0,
                uncertainty_note="",
                diagnosis="",
                why_it_happened="",
                water_advice="",
                fertilizer_advice="",
            ),
        )
        res = assistant.chat_with_krishimitra(
            message="हे तपासा",
            lang="mr",
            image_base64=_sample_jpeg_b64(),
            client=FakeClient(fake_obj),
            use_embeddings=False,
        )
        self.assertIsNone(res["plant_assessment"])
        self.assertTrue(len(res["answer"]) > 10)

    def test_empty_message_without_image_raises_400(self):
        with self.assertRaises(scanner.ScanError) as ctx:
            assistant.chat_with_krishimitra(message="   ", lang="mr", client=FakeClient(None))
        self.assertEqual(ctx.exception.status, 400)

    def test_plot_field_filters_sanitized_and_passed_to_prompt(self):
        fake_obj = assistant.ChatResponseInternal(
            answer="पाटपाणी आणि हलक्या जमिनीनुसार युरिया विभागून द्या.",
            action_steps=["शेणखत २५% जास्त वापरा."],
            follow_up_chips=["फवारणी प्रमाण सांगा"],
        )
        client = FakeClient(fake_obj)
        farm = {
            "plots": [
                {
                    "name": "चाळीसगाव केळी",
                    "crop": "banana",
                    "acres": 2.0,
                    "days_since_sowing": 45,
                    "spent_inr": 15000,
                    "revenue_inr": 0,
                    "sold_qtl": 0,
                    "irrigation": "furrow",
                    "soil_type": "light",
                    "yield_goal": "high_yield",
                }
            ]
        }
        assistant.chat_with_krishimitra(
            message="माझ्या केळीसाठी संपूर्ण खत नियोजन द्या",
            lang="mr",
            farm_context=farm,
            client=client,
            use_embeddings=False,
        )
        sent_prompt = str(client.last_contents)
        self.assertIn("irrigation=furrow", sent_prompt)
        self.assertIn("soil=light", sent_prompt)
        self.assertIn("goal=high_yield", sent_prompt)

    def test_http_chat_endpoint(self):
        httpd = ThreadingHTTPServer(("127.0.0.1", 0), server.Handler)
        port = httpd.server_address[1]
        t = threading.Thread(target=httpd.serve_forever, daemon=True)
        t.start()
        try:
            # 400 on empty payload
            req_bad = urllib.request.Request(
                f"http://127.0.0.1:{port}/api/chat",
                data=json.dumps({"message": "", "lang": "mr"}).encode("utf-8"),
                headers={"Content-Type": "application/json"},
                method="POST",
            )
            with self.assertRaises(urllib.error.HTTPError) as ctx:
                urllib.request.urlopen(req_bad)
            self.assertEqual(ctx.exception.code, 400)

            fake_resp = {
                "message": "कांदा भाव",
                "lang": "mr",
                "answer": "लासलगाव येथे कांद्याचा भाव ₹2,200/क्विंटल आहे.",
                "action_steps": [],
                "safety_note": "",
                "plant_assessment": None,
                "live_cards": [{"kind": "mandi", "title": "लासलगाव", "value": "₹2,200/qtl", "subtitle": "", "tone": "positive"}],
                "suggested_actions": [],
                "follow_up_chips": [],
                "citations": [],
                "used_sources": ["mandi"],
                "retrieval_mode": "lexical",
            }
            with mock.patch.object(assistant, "chat_with_krishimitra", return_value=fake_resp):
                req_ok = urllib.request.Request(
                    f"http://127.0.0.1:{port}/api/chat",
                    data=json.dumps({"message": "कांदा भाव", "lang": "mr"}).encode("utf-8"),
                    headers={"Content-Type": "application/json"},
                    method="POST",
                )
                with urllib.request.urlopen(req_ok) as resp:
                    self.assertEqual(resp.status, 200)
                    body = json.loads(resp.read().decode("utf-8"))
                    self.assertEqual(body["live_cards"][0]["kind"], "mandi")
        finally:
            httpd.shutdown()
            httpd.server_close()


if __name__ == "__main__":
    unittest.main(verbosity=2)
