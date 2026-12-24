"""Unit and HTTP integration tests for backend/rag.py, /api/knowledge/pack, and /api/ask."""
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

sys.path.insert(0, str(Path(__file__).parent))
import rag  # noqa: E402
import server  # noqa: E402


class FakeAskResponse:
    def __init__(self, answer_obj):
        self.parsed = answer_obj
        self.text = None


class FakeGenaiClient:
    def __init__(self, answer_obj):
        self.models = types.SimpleNamespace(
            generate_content=lambda **_kwargs: FakeAskResponse(answer_obj),
        )


class RagEngineTests(unittest.TestCase):
    def test_corpus_integrity_and_multilingual_fields(self):
        corpus_hash, docs, chunks = rag._load_corpus()
        self.assertTrue(len(corpus_hash) >= 8)
        self.assertEqual(len(docs), 18)
        self.assertGreaterEqual(len(chunks), 18)

        seen_ids = set()
        crop_counts = {}
        for d in docs:
            self.assertNotIn(d["id"], seen_ids)
            seen_ids.add(d["id"])
            crop_counts[d["crop"]] = crop_counts.get(d["crop"], 0) + 1
            for lang in ("en", "mr", "hi"):
                self.assertTrue(d.get(f"title_{lang}", "").strip(), f"missing title_{lang} in {d['id']}")
                self.assertTrue(d.get(f"summary_{lang}", "").strip(), f"missing summary_{lang} in {d['id']}")
                self.assertGreaterEqual(len(d.get(f"actions_{lang}", [])), 3, f"few actions_{lang} in {d['id']}")
                self.assertTrue(d.get(f"dosage_note_{lang}", "").strip(), f"missing dosage_note_{lang} in {d['id']}")
            self.assertTrue(d.get("source_org", "").strip())
            self.assertTrue(d.get("url", "").startswith("https://"))

        self.assertEqual(crop_counts["banana"], 5)
        self.assertEqual(crop_counts["onion"], 4)
        self.assertEqual(crop_counts["tomato"], 4)
        self.assertEqual(crop_counts["cotton"], 3)
        self.assertEqual(crop_counts["maize"], 2)

    def test_multilingual_lexical_retrieval_accuracy(self):
        # Marathi Banana Sigatoka query
        cites_mr, mode = rag.retrieve(
            "केळीच्या पानावर काळे डाग सिगाटोका करपा",
            crop="banana",
            lang="mr",
            top_k=3,
            use_embeddings=False,
        )
        self.assertEqual(mode, "lexical")
        self.assertTrue(len(cites_mr) >= 1)
        self.assertEqual(cites_mr[0]["doc_id"], "banana-sigatoka")
        self.assertEqual(cites_mr[0]["source_org"], "ICAR-NRCB")

        # Marathi Onion Thrips query
        cites_onion, _ = rag.retrieve(
            "कांद्यावर फुलकिडे पांढरे चट्टे",
            crop=None,
            lang="mr",
            top_k=3,
            use_embeddings=False,
        )
        self.assertEqual(cites_onion[0]["doc_id"], "onion-thrips")
        self.assertEqual(cites_onion[0]["source_org"], "ICAR-DOGR")

        # Marathi Maize Fall Armyworm query
        cites_maize, _ = rag.retrieve(
            "मक्यावर लष्करी अळी उपाय",
            crop="maize",
            lang="mr",
            top_k=3,
            use_embeddings=False,
        )
        self.assertEqual(cites_maize[0]["doc_id"], "maize-fall-armyworm")
        self.assertEqual(cites_maize[0]["source_org"], "ICAR-IIMR")

        # Hindi Cotton Laleya query
        cites_cotton, _ = rag.retrieve(
            "कपास में पत्तियां लाल हो रही हैं मैग्नीशियम",
            crop="cotton",
            lang="hi",
            top_k=3,
            use_embeddings=False,
        )
        self.assertEqual(cites_cotton[0]["doc_id"], "cotton-reddening")

    def test_ask_agronomist_grounded_mocked(self):
        fake_answer = rag.AskAnswerInternal(
            answer="ICAR-NRCB नुसार केळीच्या सिगाटोका करप्यासाठी डागलेली खालची पाने कापून प्रोपिकोनाझोल फवारावे.",
            action_steps=[
                "खालची डागलेली पाने कापून नष्ट करा.",
                "प्रोपिकोनाझोल २५% ईसी (१ मिली/लिटर) स्टिकरसह फवारा.",
            ],
            safety_note="कृषी सेवा केंद्रात अचूक प्रमाण तपासून घ्या.",
        )
        res = rag.ask_agronomist(
            question="केळीच्या सिगाटोका करप्यावर काय फवारावे?",
            crop="banana",
            lang="mr",
            client=FakeGenaiClient(fake_answer),
            use_embeddings=False,
        )
        self.assertEqual(res["crop"], "banana")
        self.assertEqual(res["lang"], "mr")
        self.assertEqual(res["retrieval_mode"], "lexical")
        self.assertIn("ICAR-NRCB", res["answer"])
        self.assertEqual(len(res["action_steps"]), 2)
        self.assertGreaterEqual(len(res["citations"]), 1)
        self.assertEqual(res["citations"][0]["doc_id"], "banana-sigatoka")

    def test_http_knowledge_pack_and_ask_validation(self):
        httpd = ThreadingHTTPServer(("127.0.0.1", 0), server.Handler)
        port = httpd.server_address[1]
        t = threading.Thread(target=httpd.serve_forever, daemon=True)
        t.start()
        try:
            # Knowledge pack all crops in Marathi
            with urllib.request.urlopen(
                f"http://127.0.0.1:{port}/api/knowledge/pack?lang=mr"
            ) as resp:
                self.assertEqual(resp.status, 200)
                pack = json.loads(resp.read().decode("utf-8"))
                self.assertEqual(pack["count"], 18)
                self.assertEqual(len(pack["articles"]), 18)

            # Filtered by crop
            with urllib.request.urlopen(
                f"http://127.0.0.1:{port}/api/knowledge/pack?lang=en&crop=onion"
            ) as resp:
                pack_onion = json.loads(resp.read().decode("utf-8"))
                self.assertEqual(pack_onion["count"], 4)

            # POST /api/ask empty question -> 400
            req = urllib.request.Request(
                f"http://127.0.0.1:{port}/api/ask",
                data=json.dumps({"question": "", "lang": "mr"}).encode("utf-8"),
                headers={"Content-Type": "application/json"},
                method="POST",
            )
            with self.assertRaises(urllib.error.HTTPError) as ctx:
                urllib.request.urlopen(req)
            self.assertEqual(ctx.exception.code, 400)

            # POST /api/ask valid mocked call -> 200
            fake_payload = {
                "question": "कांदा फुलकिडे उपाय",
                "crop": "onion",
                "lang": "mr",
                "answer": "ICAR-DOGR नुसार निळे चिकट सापळे लावावेत.",
                "action_steps": ["एकरी १५–२० निळे सापळे लावा."],
                "safety_note": "कृषी सेवा केंद्रात तपासा.",
                "citations": [],
                "retrieval_mode": "lexical",
            }
            with mock.patch.object(rag, "ask_agronomist", return_value=fake_payload):
                req_ok = urllib.request.Request(
                    f"http://127.0.0.1:{port}/api/ask",
                    data=json.dumps({"question": "कांदा फुलकिडे उपाय", "crop": "onion", "lang": "mr"}).encode("utf-8"),
                    headers={"Content-Type": "application/json"},
                    method="POST",
                )
                with urllib.request.urlopen(req_ok) as resp:
                    self.assertEqual(resp.status, 200)
                    out = json.loads(resp.read().decode("utf-8"))
                    self.assertIn("ICAR-DOGR", out["answer"])
        finally:
            httpd.shutdown()
            httpd.server_close()


if __name__ == "__main__":
    unittest.main(verbosity=2)
