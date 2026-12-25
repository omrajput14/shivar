"""Unit, retrieval regression, and HTTP integration tests for backend/rag.py v2."""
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
import eval_rag  # noqa: E402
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
    def setUp(self):
        server.AI_RATE_LIMITER.reset()

    def test_corpus_integrity_and_multilingual_fields(self):
        corpus_hash, docs, chunks, _bm25 = rag._load_corpus()
        self.assertTrue(len(corpus_hash) >= 8)
        self.assertEqual(len(docs), 53)
        self.assertGreaterEqual(len(chunks), 53)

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

        self.assertEqual(crop_counts["banana"], 7)
        self.assertEqual(crop_counts["onion"], 6)
        self.assertEqual(crop_counts["tomato"], 5)
        self.assertEqual(crop_counts["cotton"], 6)
        self.assertEqual(crop_counts["maize"], 3)
        self.assertEqual(crop_counts["bajra"], 2)
        self.assertEqual(crop_counts["jowar"], 2)
        self.assertEqual(crop_counts["soybean"], 3)
        self.assertEqual(crop_counts["gram"], 2)
        self.assertEqual(crop_counts["wheat"], 2)
        self.assertEqual(crop_counts["tur"], 2)
        self.assertEqual(crop_counts["brinjal"], 2)
        self.assertEqual(crop_counts["pomegranate"], 1)
        self.assertEqual(crop_counts["general"], 10)

    def test_golden_30_query_lexical_regression(self):
        res = eval_rag.evaluate(use_embeddings=False)
        self.assertGreaterEqual(res["recall_at_1"], 0.85, f"Recall@1 regressed: {res['misses']}")
        self.assertGreaterEqual(res["recall_at_3"], 0.95, f"Recall@3 regressed: {res['misses']}")
        self.assertGreaterEqual(res["mrr"], 0.90, f"MRR regressed: {res['misses']}")
        self.assertGreaterEqual(res["ood_abstained"], 2, f"OOD leaks: {res['ood_leaks']}")

    def test_rrf_fusion_and_query_lru_cache(self):
        # Under symmetric RRF (alpha=0.5, k=30), rank (2,2) beats rank (1,4) and (4,1)
        vec = [0.95, 0.85, 0.2, 0.1]
        sparse = [0.1, 0.85, 0.2, 0.95]
        fused = rag._rrf_fuse(vec, sparse, alpha=0.5, k_rrf=30)
        self.assertGreater(fused[1], fused[0])
        self.assertGreater(fused[1], fused[3])

        # Verify query embedding LRU cache avoids repeated API calls
        rag._clear_query_cache()
        calls = []

        def fake_embed(texts, _key, **_kw):
            calls.append(texts[0])
            return [[0.1, 0.2, 0.3]]

        with mock.patch.object(rag, "_embed_texts", side_effect=fake_embed):
            v1, hit1 = rag._embed_query_cached("banana sigatoka test", "fake-key")
            v2, hit2 = rag._embed_query_cached("banana sigatoka test", "fake-key")
        self.assertEqual(v1, v2)
        self.assertFalse(hit1)
        self.assertTrue(hit2)
        self.assertEqual(len(calls), 1)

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
        self.assertIn("retrieval_latency_ms", res)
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
            with urllib.request.urlopen(
                f"http://127.0.0.1:{port}/api/knowledge/pack?lang=mr"
            ) as resp:
                self.assertEqual(resp.status, 200)
                pack = json.loads(resp.read().decode("utf-8"))
                self.assertEqual(pack["count"], 43)
                self.assertEqual(len(pack["articles"]), 43)

            with urllib.request.urlopen(
                f"http://127.0.0.1:{port}/api/knowledge/pack?lang=en&crop=onion"
            ) as resp:
                pack_onion = json.loads(resp.read().decode("utf-8"))
                self.assertEqual(pack_onion["count"], 6)

            req = urllib.request.Request(
                f"http://127.0.0.1:{port}/api/ask",
                data=json.dumps({"question": "", "lang": "mr"}).encode("utf-8"),
                headers={"Content-Type": "application/json"},
                method="POST",
            )
            with self.assertRaises(urllib.error.HTTPError) as ctx:
                urllib.request.urlopen(req)
            self.assertEqual(ctx.exception.code, 400)

            fake_payload = {
                "question": "कांदा फुलकिडे उपाय",
                "crop": "onion",
                "lang": "mr",
                "answer": "ICAR-DOGR नुसार निळे चिकट सापळे लावावेत.",
                "action_steps": ["एकरी १५–२० निळे सापळे लावा."],
                "safety_note": "कृषी सेवा केंद्रात तपासा.",
                "citations": [],
                "retrieval_mode": "lexical",
                "retrieval_latency_ms": 1.2,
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
