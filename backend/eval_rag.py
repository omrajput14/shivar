"""Golden 30-query multilingual RAG evaluation harness (+ 3 OOD negative queries).

Usage:
    backend/.venv/bin/python backend/eval_rag.py --mode lexical
    backend/.venv/bin/python backend/eval_rag.py --mode hybrid --alpha 0.65
    backend/.venv/bin/python backend/eval_rag.py --mode both
"""
from __future__ import annotations

import argparse
import math
import statistics
import sys
import time
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent))
import rag  # noqa: E402

# (expected_doc_id, query, crop_filter, lang)
GOLDEN_QUERIES: list[tuple[str, str, str | None, str]] = [
    ("banana-sigatoka", "केळीच्या पानावर पिवळे काळे डाग करपा पडलाय", "banana", "mr"),
    ("banana-panama-wilt", "केळीचे झाड पिवळे पडून खोड फाटतेय मर रोग", "banana", "mr"),
    ("banana-bbtv", "केळीचा शेंडा आखूड आणि ताठ झाला आहे मावा दिसतोय", "banana", "mr"),
    ("banana-fertigation", "केळीचा घड भरण्यासाठी ठिबकने कोणते खत द्यावे", "banana", "mr"),
    ("banana-weevil", "केळीच्या खोडातून चिकट स्त्राव निघतोय भुंगा लागलाय", "banana", "mr"),
    ("banana-drip-maintenance", "केळीच्या बागेतील ठिबकचे ड्रीपर बंद पडलेत ॲसिड ट्रीटमेंट", "banana", "mr"),
    ("onion-purple-blotch", "कांद्याची पात सुकतेय जांभळट डाग पडलेत", "onion", "mr"),
    ("onion-thrips", "कांद्यावर पांढरे चंदेरी चट्टे पडलेत शेंडे वाकलेत", "onion", "mr"),
    ("onion-curing-storage", "कांदा चाळीत सडू नये म्हणून काढणीपूर्वी पाणी कधी बंद करावे", "onion", "mr"),
    ("onion-basal-rot", "कांद्याची रोपवाटिका जमिनीलगत कुजून मरतेय", "onion", "mr"),
    ("onion-soil-testing", "शेतातील मातीचा नमुना तपासणीसाठी कसा घ्यावा", "onion", "mr"),
    ("tomato-blight", "टोमॅटोच्या पानावर गोल तपकिरी डाग आलेत", "tomato", "mr"),
    ("tomato-leaf-curl", "टोमॅटोची पाने वर वळून आकसली आहेत पांढरी माशी आहे", "tomato", "mr"),
    ("tomato-borer-ipm", "टोमॅटोच्या फळाला गोल छिद्रे पडत आहेत अळी लागली", "tomato", "mr"),
    ("tomato-ber-calcium", "टोमॅटो फळाच्या खालच्या बाजूला काळा डाग पडलाय", "tomato", "mr"),
    ("cotton-pink-bollworm", "कापसाच्या बोंडामध्ये गुलाबी अळी व डोमकळी दिसतेय", "cotton", "mr"),
    ("cotton-sucking-pests", "कापसाच्या पानाच्या कडा पिवळ्या लाल होऊन खाली वळल्यात तुडतुडे", "cotton", "mr"),
    ("cotton-reddening", "कपास की पत्तियां अक्टूबर में अचानक लाल पड़ रही हैं", "cotton", "hi"),
    ("cotton-weed-management", "कापूस शेतात तण व गवत खूप वाढले आहे कोणते तणनाशक फवारावे", "cotton", "mr"),
    ("maize-fall-armyworm", "मक्याच्या पोंग्यात भुसा साचलाय पाने खाल्लीत", "maize", "mr"),
    ("maize-irrigation-zinc", "मक्याच्या नवीन पानांवर मध्यशिरेजवळ पांढरे पट्टे आलेत", "maize", "mr"),
    ("soybean-girdle-beetle-rust", "सोयाबीनच्या फांदीवर दोन खाचा चक्रभुंगा दिसतोय", "soybean", "mr"),
    ("gram-wilt-pod-borer", "हरभऱ्याच्या घाट्याला छिद्र पडून हिरवी अळी खात आहे", "gram", "mr"),
    ("pomegranate-telya-blight", "डाळिंबाच्या फळांवर तेलकट काळे डाग आणि भेगा तेल्या रोग", "pomegranate", "mr"),
    # Hard cross-crop / no explicit filter queries
    ("tomato-ber-calcium", "why is the bottom of my tomato turning black and leathery", None, "en"),
    ("cotton-reddening", "लाल्या रोग कापूस उपाय", None, "mr"),
    ("banana-sigatoka", "केले के पत्ते पर काले धब्बे और पीला किनारा", None, "hi"),
    ("banana-drip-maintenance", "borewell salt clogging drip emitters acid flush", None, "en"),
    ("pomegranate-telya-blight", "अनार के फल पर तेल जैसे काले धब्बे तेलिया रोग", None, "hi"),
    ("soybean-girdle-beetle-rust", "soybean rust reddish pustules underneath leaf", None, "en"),
    # Unified v3: Government schemes & Chalisgaon soil profile
    ("scheme-pm-kisan", "पीएम किसान सन्मान निधी ६००० हप्ता e-KYC कसे करावे", None, "mr"),
    ("scheme-namo-shetkari", "नमो शेतकरी महासन्मान निधी महाराष्ट्र हप्ता स्थिती", None, "mr"),
    ("scheme-mahadbt-drip", "केळीसाठी महाडीबीटी ठिबक सिंचन अनुदान किती मिळते", None, "mr"),
    ("scheme-pmfby-rwbcis", "गारपीट किंवा पावसाने नुकसान झाल्यास पीक विमा क्लेम कसा करावा", None, "mr"),
    ("scheme-magel-tyala-shettale", "मागेल त्याला शेततळे अनुदान व कागदपत्रे", None, "mr"),
    ("scheme-pm-kusum-solar", "सोलर कृषी पंप कुसुम योजना ९० टक्के अनुदान", None, "mr"),
    ("scheme-kcc-panjabrao", "किसान क्रेडिट कार्ड पीक कर्ज शून्य टक्के व्याज", None, "hi"),
    ("chalisgaon-soil-profile", "चाळीसगाव काळी माती सामू pH आणि झिंक कमतरता उपाय", None, "mr"),
    # Progressive high-yield masterplans
    ("banana-export-bunch-masterplan", "केळी कमळ तोडणे फण्या विरळणी आणि स्कर्टिंग बॅग ३५ किलो घड", "banana", "mr"),
    ("onion-high-yield-fertigation", "कांदा १२० सेमी गादीवाफा विक्रमी उत्पादन १५० क्विंटल", "onion", "mr"),
    ("tomato-high-yield-fertigation", "टोमॅटो सिल्व्हर ब्लॅक मल्चिंग आणि खालचे फुटवे काढणे", "tomato", "mr"),
    ("cotton-high-yield-fertigation", "कापसाचा शेंडा खुडणे आणि पातेगळ थांबवण्यासाठी उपाय", "cotton", "mr"),
    ("maize-high-yield-fertigation", "मक्याचे कणीस टोकापर्यंत भरण्यासाठी तुरा येण्यापूर्वी फवारणी", "maize", "mr"),
    ("jalgaon-soil-bio-unlock", "शेणखतात मायकोरायझा PSB KMB जिवाणू खत मुरवणे", None, "mr"),
    # Jalgaon district expanded crops (14 new docs)
    ("bajra-downy-mildew-ergot", "बाजरी गोसावी रोग कणसात हिरवी पाने अर्गट उपाय", "bajra", "mr"),
    ("bajra-jalgaon-agronomy-pest", "चाळीसगाव बाजरी धनशक्ती वाण आणि खत व्यवस्थापन", "bajra", "mr"),
    ("jowar-shootfly-borer-smut", "ज्वारी खोडमाशी पोंगेमर आणि काणी रोग बीजप्रक्रिया", "jowar", "mr"),
    ("jowar-khandesh-dadar-agronomy", "खानदेश दादर मालदांडी ज्वारी पाणी व कोळपणी नियोजन", "jowar", "mr"),
    ("soybean-stemfly-semilooper-mosaic", "सोयाबीन खोडमाशी उंटअळी आणि पिवळा मोझॅक नियंत्रण", "soybean", "mr"),
    ("soybean-jalgaon-high-yield", "सोयाबीन फुले संगम KDS 726 BBF आणि FIR बीजप्रक्रिया", "soybean", "mr"),
    ("gram-jalgaon-nipping-fertility", "हरभरा ३५ दिवसांनी शेंडा खुडणे दिग्विजय फुलोरा पाणी नियम", "gram", "mr"),
    ("wheat-rust-aphid-blight", "गेहूं तांबेरा रतुआ और बाली पर माहू का उपचार", "wheat", "hi"),
    ("wheat-tapi-girna-agronomy", "गहू २१ दिवसांचे मुकुट मुळे CRI पाणी आणि झिंक सल्फेट", "wheat", "mr"),
    ("tur-wilt-smd-pod-borer", "तूर वांझपणा मर आणि मारुका शेंगा अळी उपाय", "tur", "mr"),
    ("tur-khandesh-intercrop-agronomy", "कपास और सोयाबीन में तुअर अंतरफसल और 45 दिन पिंचिंग", "tur", "hi"),
    ("brinjal-shoot-fruit-borer-little-leaf", "वांगी शेंडा अळी आणि पर्णगुच्छ सापळे नियंत्रण", "brinjal", "mr"),
    ("brinjal-jalgaon-bharit-gi-agronomy", "Jalgaon GI tagged Bharit brinjal Asoda Bamnod spacing and neem cake", "brinjal", "en"),
    ("cotton-parawilt-blight-heritage", "कापूस आकस्मिक मर parawilt पावसानंतर कोमेजणे १३:००:४५ आळवणी", "cotton", "mr"),
]

OOD_QUERIES: list[tuple[str, str | None, str]] = [
    ("क्रिकेट मॅचचा आजचा स्कोर काय आहे", None, "mr"),
    ("motorcycle engine oil change interval", None, "en"),
    ("आज का ट्रेन का टिकट कैसे बुक करें", None, "hi"),
]


def evaluate(use_embeddings: bool, alpha: float = rag.DEFAULT_ALPHA, top_k: int = 3) -> dict:
    r1 = 0.0
    r3 = 0.0
    mrr = 0.0
    ndcg3 = 0.0
    latencies: list[float] = []
    misses: list[tuple[str, str, list[str]]] = []

    for expected, query, crop, lang in GOLDEN_QUERIES:
        t0 = time.perf_counter()
        cites, _mode = rag.retrieve(
            query,
            crop=crop,
            lang=lang,
            top_k=top_k,
            use_embeddings=use_embeddings,
            alpha=alpha,
            log_telemetry=False,
        )
        latencies.append((time.perf_counter() - t0) * 1000.0)
        ids = [c["doc_id"] for c in cites]
        if ids and ids[0] == expected:
            r1 += 1
        if expected in ids:
            rank = ids.index(expected) + 1
            r3 += 1
            mrr += 1.0 / rank
            ndcg3 += 1.0 / math.log2(rank + 1)
        else:
            misses.append((expected, query, ids))

    abstained = 0
    ood_leaks: list[tuple[str, list[str]]] = []
    for query, crop, lang in OOD_QUERIES:
        cites, _mode = rag.retrieve(
            query,
            crop=crop,
            lang=lang,
            top_k=top_k,
            use_embeddings=use_embeddings,
            alpha=alpha,
            log_telemetry=False,
        )
        if not cites:
            abstained += 1
        else:
            ood_leaks.append((query, [c["doc_id"] for c in cites]))

    n = len(GOLDEN_QUERIES)
    lat_sorted = sorted(latencies)
    p50 = statistics.median(lat_sorted) if lat_sorted else 0.0
    p95 = lat_sorted[min(len(lat_sorted) - 1, int(math.ceil(len(lat_sorted) * 0.95)) - 1)] if lat_sorted else 0.0

    return {
        "mode": "hybrid" if use_embeddings else "lexical",
        "alpha": alpha,
        "n_queries": n,
        "recall_at_1": r1 / n,
        "recall_at_3": r3 / n,
        "mrr": mrr / n,
        "ndcg_at_3": ndcg3 / n,
        "ood_abstained": abstained,
        "ood_total": len(OOD_QUERIES),
        "p50_ms": p50,
        "p95_ms": p95,
        "misses": misses,
        "ood_leaks": ood_leaks,
    }


def _print_report(res: dict) -> None:
    print(
        f"MODE={res['mode']:7s} alpha={res['alpha']:.2f} | "
        f"R@1={res['recall_at_1']:.2%} R@3={res['recall_at_3']:.2%} "
        f"MRR={res['mrr']:.3f} NDCG@3={res['ndcg_at_3']:.3f} | "
        f"OOD={res['ood_abstained']}/{res['ood_total']} | "
        f"p50={res['p50_ms']:.1f}ms p95={res['p95_ms']:.1f}ms"
    )
    for m in res["misses"]:
        print("  MISS:", m)
    for leak in res["ood_leaks"]:
        print("  OOD_LEAK:", leak)


if __name__ == "__main__":
    ap = argparse.ArgumentParser()
    ap.add_argument("--mode", choices=("lexical", "hybrid", "both"), default="both")
    ap.add_argument("--alpha", type=float, default=rag.DEFAULT_ALPHA)
    args = ap.parse_args()

    _h, docs, chunks, _bm = rag._load_corpus()
    print(f"CORPUS: {len(docs)} docs, {len(chunks)} chunks")

    if args.mode in ("lexical", "both"):
        _print_report(evaluate(use_embeddings=False, alpha=args.alpha))
    if args.mode in ("hybrid", "both"):
        print("--- Hybrid (cold query cache) ---")
        _print_report(evaluate(use_embeddings=True, alpha=args.alpha))
        print("--- Hybrid (warm LRU query cache) ---")
        _print_report(evaluate(use_embeddings=True, alpha=args.alpha))
