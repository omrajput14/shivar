"""Grounded Agricultural RAG Engine v2 for KrishiMitra / Shivar.

Upgrades from eval-driven RAG engineering:
- 24 curated ICAR / MPKV Rahuri / KVK Jalgaon advisory docs (`backend/knowledge/corpus.json`)
- Deterministic sentence-aligned overlapping chunker with precomputed BM25 IDF statistics
- True Okapi BM25 (k1=1.5, b=0.75) + Devanagari/English character-trigram sparse scoring
- Asymmetric multilingual Gemini embeddings (`RETRIEVAL_DOCUMENT` / `RETRIEVAL_QUERY`,
  schema `v2-multilingual`, embedding title_en + title_mr + title_hi + tags + text)
- Thread-safe singleton `genai.Client`, in-memory vector cache, and LRU query-embedding cache
- Reciprocal Rank Fusion (RRF, k_rrf=30, alpha=0.65) + soft crop alignment + OOD abstention gate
- Telemetry logging (`[rag] mode=... top1=... score=... latency_ms=... q_cache=...`)
- Offline `get_knowledge_pack()` bundle for Room SQLite on Android
"""
from __future__ import annotations

import hashlib
import json
import math
import os
import re
import sqlite3
import struct
import sys
import threading
import time
from collections import Counter, OrderedDict
from pathlib import Path
from typing import Optional

from google import genai
from google.genai import errors as genai_errors
from google.genai import types
from pydantic import BaseModel, Field, ValidationError

import scanner

CORPUS_PATH = Path(__file__).parent / "knowledge" / "corpus.json"
SCHEMES_PATH = Path(__file__).parent / "knowledge" / "schemes.json"
DEFAULT_VECTOR_DB_PATH = Path(os.environ.get("SHIVAR_CACHE_DIR") or (Path(__file__).parent / ".cache")) / "rag_vectors.db"
EMBEDDING_MODEL = "gemini-embedding-001"
EMBEDDING_DIM = 768
EMBEDDING_SCHEMA_VERSION = "v3-unified"
PACK_VERSION = "3.0"
MAX_QUESTION_CHARS = 500
QUERY_CACHE_MAX = 128
RRF_K = 30
DEFAULT_ALPHA = 0.65

ALLOWED_CROPS = (
    "banana",
    "onion",
    "tomato",
    "cotton",
    "maize",
    "bajra",
    "jowar",
    "soybean",
    "gram",
    "wheat",
    "tur",
    "brinjal",
    "pomegranate",
)

# Multilingual farming glossary mapping colloquial Marathi/Hindi symptom & practice phrases
# to canonical English terms so sparse BM25 stays strong even when embeddings are unavailable.
_TERM_EXPANSIONS: dict[str, list[str]] = {
    # Crops
    "केळी": ["banana", "grand naine"],
    "केली": ["banana"],
    "केला": ["banana"],
    "केले": ["banana", "grand naine"],
    "काले धब्बे": ["sigatoka", "leaf spot", "blight"],
    "कांदा": ["onion", "bulb"],
    "कांद": ["onion"],
    "प्याज": ["onion", "bulb"],
    "टोमॅटो": ["tomato"],
    "टमाटर": ["tomato"],
    "कापूस": ["cotton"],
    "कापस": ["cotton"],
    "कपास": ["cotton"],
    "मका": ["maize", "corn"],
    "मक्या": ["maize", "corn"],
    "मक्का": ["maize", "corn"],
    "सोयाबीन": ["soybean"],
    "हरभरा": ["gram", "chickpea", "harbhara"],
    "हरभऱ्या": ["gram", "chickpea", "harbhara"],
    "चना": ["gram", "chickpea", "chana"],
    "चने": ["gram", "chickpea", "chana"],
    "डाळिंब": ["pomegranate"],
    "अनार": ["pomegranate"],
    "बाजरी": ["bajra", "pearl millet"],
    "बाजरा": ["bajra", "pearl millet"],
    "धनशक्ती": ["dhanshakti", "bajra", "biofortified"],
    "ज्वारी": ["jowar", "sorghum", "dadar"],
    "ज्वार": ["jowar", "sorghum", "dadar"],
    "दादर": ["dadar", "jowar", "maldandi", "rabi sorghum"],
    "मालदांडी": ["maldandi", "jowar"],
    "गहू": ["wheat", "lokwan"],
    "गव्हा": ["wheat", "lokwan"],
    "गेहूं": ["wheat", "lokwan"],
    "लोकवन": ["lokwan", "wheat"],
    "तूर": ["tur", "pigeon pea", "arhar"],
    "तुरी": ["tur", "pigeon pea", "arhar"],
    "तुअर": ["tur", "pigeon pea", "arhar"],
    "अरहर": ["tur", "pigeon pea", "arhar"],
    "वांगी": ["brinjal", "eggplant", "bharit"],
    "वांगे": ["brinjal", "eggplant", "bharit"],
    "भरीत": ["bharit", "brinjal", "gi jalgaon"],
    "बैंगन": ["brinjal", "eggplant", "bharit"],
    "गोसावी": ["downy mildew", "gosavi", "bajra", "metalaxyl"],
    "अर्गट": ["ergot", "bajra"],
    "काणी": ["smut", "grain smut", "jowar"],
    "पर्णगुच्छ": ["little leaf", "brinjal", "phytoplasma"],
    "वांझपणा": ["sterility mosaic", "tur", "mite"],
    "मारुका": ["maruca", "pod borer", "tur"],
    "आकस्मिक मर": ["parawilt", "cotton", "sudden wilt"],
    "कोनीय करपा": ["bacterial blight", "angular leaf spot", "cotton"],
    "मुकुट मुळे": ["cri", "crown root initiation", "wheat", "21 das"],
    "शेंडा अळी": ["shoot and fruit borer", "leucinodes", "brinjal"],
    "उंटअळी": ["semilooper", "spodoptera", "soybean"],
    "पिवळा मोझॅक": ["yellow mosaic", "soybean", "whitefly"],
    # Diseases & symptoms
    "सिगाटोका": ["sigatoka", "leaf spot"],
    "करपा": ["sigatoka", "blight", "purple blotch"],
    "झुलसा": ["blight", "sigatoka"],
    "काळा डाग": ["blossom end rot", "calcium", "black bottom", "sigatoka"],
    "काळे डाग": ["sigatoka", "blight", "telya"],
    "खालच्या": ["blossom end rot", "calcium", "bottom"],
    "खालून काळे": ["blossom end rot", "calcium", "black bottom"],
    "फळ तडकणे": ["blossom end rot", "calcium", "boron", "cracking"],
    "गोल तपकिरी": ["early blight", "target", "alternaria"],
    "जांभळट": ["purple blotch", "stemphylium"],
    "पनामा": ["panama", "wilt", "fusarium"],
    "मर": ["wilt", "fusarium", "damping off"],
    "मुळकुज": ["damping off", "basal rot", "root rot"],
    "रोपवाटिका": ["nursery", "damping off", "basal rot"],
    "कुजून": ["damping off", "basal rot", "rot"],
    "उकटा": ["wilt", "fusarium"],
    "बंची": ["bbtv", "bunchy top"],
    "आखूड": ["bbtv", "bunchy top", "stunted"],
    "विषाणू": ["virus", "bbtv", "tolcv"],
    "वायरस": ["virus", "bbtv", "tolcv"],
    "तेल्या": ["telya", "bacterial blight", "oily spot"],
    "तेलिया": ["telya", "bacterial blight", "oily spot"],
    "तांबेरा": ["rust", "soybean rust"],
    "रतुआ": ["rust", "soybean rust"],
    "चुरडा": ["leaf curl", "tolcv"],
    "बोकड्या": ["leaf curl", "tolcv"],
    "सड": ["rot", "damping off", "basal rot"],
    # Pests
    "फुलकिडे": ["thrips"],
    "थ्रिप्स": ["thrips"],
    "चंदेरी": ["thrips", "silvery"],
    "चट्टे": ["thrips", "silvery"],
    "वाकले": ["thrips", "curling"],
    "बोंडअळी": ["pink bollworm", "bollworm"],
    "डोमकळी": ["rosette", "pink bollworm"],
    "सुंडी": ["bollworm", "borer", "armyworm"],
    "घाटे अळी": ["pod borer", "helicoverpa", "gram"],
    "अळी": ["borer", "armyworm", "caterpillar"],
    "लष्करी": ["fall armyworm", "armyworm"],
    "भुसा": ["whorl", "fall armyworm", "sawdust"],
    "पोंगा": ["whorl", "fall armyworm"],
    "पोंग्यात": ["whorl", "fall armyworm"],
    "पांढरी माशी": ["whitefly"],
    "सफेद मक्खी": ["whitefly"],
    "तुडतुडे": ["jassid", "leafhopper"],
    "हरा तेला": ["jassid"],
    "मावा": ["aphid"],
    "माहू": ["aphid"],
    "खोडकीडा": ["weevil", "pseudostem"],
    "चिकट स्त्राव": ["weevil", "pseudostem", "jelly ooze"],
    "भुंगा": ["weevil", "girdle beetle"],
    "चक्रभुंगा": ["girdle beetle", "soybean"],
    "खोडमाशी": ["stem fly", "soybean"],
    "गोल छिद्रे": ["fruit borer", "helicoverpa", "borer"],
    # Nutrition, soil, irrigation, weeds
    "लाल्या": ["reddening", "laleya", "magnesium"],
    "लाल पड़": ["reddening", "laleya", "magnesium"],
    "लाल पड": ["reddening", "laleya", "magnesium"],
    "पोटॅश": ["potash", "potassium", "00:00:50"],
    "पालाश": ["potash", "potassium", "00:00:50"],
    "पोटाश": ["potash", "potassium"],
    "युरिया": ["urea", "nitrogen"],
    "कॅल्शियम": ["calcium", "blossom end rot"],
    "बोरॉन": ["boron"],
    "झिंक": ["zinc", "deficiency"],
    "पांढरे पट्टे": ["zinc", "deficiency", "yellow bands"],
    "मध्यशिरे": ["zinc", "midrib"],
    "साठवणूक": ["storage", "curing"],
    "चाळीत": ["storage", "curing"],
    "चाळ": ["storage", "curing"],
    "ठिबक बंद": ["drip", "clogging", "acid flush", "emitter"],
    "चोकअप": ["drip", "clogging", "acid flush", "emitter"],
    "ॲसिड": ["acid flush", "drip", "clogging"],
    "फिल्टर": ["filter", "drip", "backwash"],
    "ड्रीपर": ["emitter", "drip", "clogging"],
    "तण": ["weed", "herbicide", "pendimethalin"],
    "तणनाशक": ["weed", "herbicide", "pendimethalin"],
    "गवत": ["weed", "grassy", "herbicide"],
    "खरपतवार": ["weed", "herbicide", "pendimethalin"],
    "माती तपासणी": ["soil test", "soil health card", "sample"],
    "माती नमुना": ["soil test", "soil sample", "soil health card"],
    "मृदा परीक्षण": ["soil test", "soil health card", "sample"],
    "फवारणी": ["spray", "fungicide", "insecticide"],
    "छिड़काव": ["spray", "fungicide", "insecticide"],
    "घड": ["bunch", "fertigation"],
    # Government schemes, subsidies & Chalisgaon soil profile
    "योजना": ["scheme", "yojana", "subsidy", "government"],
    "अनुदान": ["subsidy", "scheme", "mahadbt", "grant"],
    "सब्सिडी": ["subsidy", "scheme", "grant"],
    "पीएम किसान": ["pm kisan", "samman nidhi", "6000", "income"],
    "पीएम-किसान": ["pm kisan", "samman nidhi", "6000", "income"],
    "सन्मान निधी": ["pm kisan", "namo shetkari", "6000"],
    "नमो शेतकरी": ["namo shetkari", "maharashtra", "6000"],
    "महाडीबीटी": ["mahadbt", "drip", "sprinkler", "subsidy"],
    "ठिबक अनुदान": ["mahadbt", "drip", "pmksy", "subsidy"],
    "पीक विमा": ["pmfby", "rwbcis", "crop insurance", "insurance"],
    "फसल बीमा": ["pmfby", "rwbcis", "crop insurance", "insurance"],
    "गारपीट": ["hailstorm", "pmfby", "rwbcis", "crop insurance", "insurance"],
    "शेततळे": ["shettale", "farm pond", "magel tyala"],
    "खेत तालाब": ["shettale", "farm pond"],
    "सोलर पंप": ["pm kusum", "solar pump", "kusum"],
    "सौर पंप": ["pm kusum", "solar pump", "kusum"],
    "सौर कृषी पंप": ["pm kusum", "solar pump", "kusum"],
    "कुसुम": ["pm kusum", "solar pump", "kusum"],
    "किसान क्रेडिट": ["kcc", "kisan credit card", "crop loan", "panjabrao", "interest"],
    "पीक कर्ज": ["kcc", "kisan credit card", "crop loan", "panjabrao", "interest"],
    "फळबाग": ["horticulture", "nhm", "midh", "onion chawl", "mulching", "net house"],
    "कांदा चाळ अनुदान": ["nhm", "horticulture", "onion chawl", "subsidy"],
    "काळी माती": ["vertisol", "black cotton soil", "chalisgaon", "ph", "organic carbon"],
    "काली मिट्टी": ["vertisol", "black cotton soil", "chalisgaon", "ph"],
    "सामू": ["ph", "alkaline", "vertisol", "soil"],
    "चाळीसगाव": ["chalisgaon", "jalgaon", "vertisol", "soil"],
    # Progressive high-yield practices & bio-inputs
    "कमळ": ["male bud", "denavelling", "export", "bunch"],
    "कमळ तोडणे": ["male bud", "denavelling", "hand thinning", "banana"],
    "फण्या": ["hand thinning", "hands", "export", "banana"],
    "स्कर्टिंग": ["skirting bag", "bunch cover", "export", "banana"],
    "शेंडा खुडणे": ["detopping", "shenda khudne", "boll load", "cotton"],
    "पातेगळ": ["square drop", "pategal", "boron", "cotton"],
    "गादीवाफा": ["raised bed", "broad bed", "gadiwafa", "onion"],
    "फुटवे": ["sucker pruning", "mulching", "tomato"],
    "मल्चिंग": ["mulching", "silver black mulch", "tomato"],
    "मायकोरायझा": ["mycorrhiza", "vam", "bio-fertilizer", "enriched fym"],
    "जिवाणू खत": ["bio-fertilizer", "psb", "kmb", "enriched fym", "mycorrhiza"],
    "समृद्ध शेणखत": ["enriched fym", "bio-fertilizer", "trichoderma", "psb"],
    "ग्रेड २": ["grade 2", "micronutrient", "chelated"],
    "ग्रेड-२": ["grade 2", "micronutrient", "chelated"],
    "टोकापर्यंत": ["tip filling", "cob", "pre-tasseling", "maize"],
    "अॅझोस्पिरिलम": ["azospirillum", "maize", "bio-fertilizer"],
}

_GENERAL_INTENT_KEYWORDS = (
    "scheme", "yojana", "subsidy", "grant", "insurance", "claim", "loan", "interest",
    "solar", "pump", "pond", "chawl", "mulching", "net house", "pm-kisan", "pm kisan",
    "namo", "mahadbt", "pmfby", "rwbcis", "kusum", "kcc", "shettale", "ph", "vertisol",
    "black cotton", "organic carbon", "soil profile", "soil health", "rainfall",
    "योजना", "अनुदान", "सब्सिडी", "विमा", "बीमा", "कर्ज", "शेततळे", "सोलर", "सौर",
    "कुसुम", "नमो", "महाडीबीटी", "पीएम-किसान", "पीएम किसान", "सन्मान", "सामू",
    "काळी माती", "काली मिट्टी", "पाऊस", "चाळीसगाव",
)

_STOPWORDS = {
    "the", "and", "for", "with", "that", "this", "from", "are", "was", "were",
    "have", "has", "not", "but", "into", "your", "what", "how", "why", "can",
    "should", "please", "tell", "give", "about", "crop", "plant", "leaf",
    "leaves", "does", "turn", "turning", "when", "which", "where",
    "काय", "कसे", "कशी", "कधी", "आहे", "आणि", "वर", "त्या", "माझ्या", "कोणते", "द्यावे",
    "करावे", "करावा", "पडलाय", "पडलेत", "झाला", "आला", "आलेत", "येत",
    "क्या", "कैसे", "कब", "है", "हैं", "और", "पर", "मेरा", "मेरे", "में", "के", "की", "का",
    "करें", "करे", "आज",
}

_DEFAULT_ASK_SAFETY = {
    "mr": "कोणतीही फवारणी करण्यापूर्वी जवळच्या कृषी सेवा केंद्र किंवा KVK जळगाव येथे प्रति लिटर अचूक प्रमाण व काढणीपूर्वीचा कालावधी (waiting period) तपासून घ्या.",
    "hi": "कोई भी छिड़काव करने से पहले नजदीकी कृषि सेवा केंद्र या KVK जलगांव से प्रति लीटर सही मात्रा और प्रतीक्षा अवधि पुष्ट करें।",
    "en": "Confirm exact per-liter dosage, protective gear, and pre-harvest waiting period at your local Krishi Seva Kendra or KVK Jalgaon before applying any spray.",
}

_ASK_SYSTEM_INSTRUCTION = (
    "You are KrishiMitra, an experienced Maharashtra agricultural extension officer. "
    "Answer the farmer's question strictly using ONLY the provided ICAR, MPKV Rahuri, "
    "ICAR-DOGR, ICAR-IIHR, ICAR-CICR, ICAR-IIMR, ICAR-IISR, ICAR-IIPR, ICAR-NRCP, "
    "and KVK Jalgaon reference passages. "
    "Mention the relevant institute name naturally (for example, 'ICAR-NRCB नुसार...'). "
    "Never invent chemical dosages or claims that are not present in the reference passages. "
    "If the provided references do not adequately cover the question, state that honestly "
    "and advise consulting the local KVK Jalgaon or Krishi Seva Kendra. "
    "Write in simple, everyday language suited for smallholder farmers."
)


class AskAnswerInternal(BaseModel):
    answer: str = Field(
        description=(
            "Direct, clear 2–4 sentence answer strictly grounded in the provided "
            "institutional reference passages, naming the source institute naturally."
        )
    )
    action_steps: list[str] = Field(
        description="2 to 4 short, actionable steps from the reference passages in logical order."
    )
    safety_note: str = Field(
        description="Short dosage/waiting-period safety reminder citing Krishi Seva Kendra or KVK."
    )


# Thread-safe in-process caches
_LOCK = threading.Lock()
_CORPUS_CACHE: tuple[str, list[dict], list[dict], dict] | None = None
_VECTOR_MEM_CACHE: dict[tuple[str, str], dict[str, list[float]]] = {}
_QUERY_VEC_CACHE: OrderedDict[str, list[float]] = OrderedDict()
_CLIENT_CACHE: tuple[str, genai.Client] | None = None


def _get_genai_client(api_key: str) -> genai.Client:
    """Reuse a singleton GenAI client per API key to avoid per-query HTTP/TLS setup."""
    global _CLIENT_CACHE
    with _LOCK:
        if _CLIENT_CACHE is not None and _CLIENT_CACHE[0] == api_key:
            return _CLIENT_CACHE[1]
        client = genai.Client(
            api_key=api_key,
            http_options=types.HttpOptions(timeout=20_000),
        )
        _CLIENT_CACHE = (api_key, client)
        return client


def _tokenize(text: str) -> list[str]:
    return [
        tok for tok in re.findall(r"[\w\u0900-\u097F]+", (text or "").lower())
        if len(tok) >= 2 and tok not in _STOPWORDS
    ]


def _char_trigrams(tokens: list[str]) -> set[str]:
    grams: set[str] = set()
    for tok in tokens:
        if len(tok) < 3:
            if len(tok) >= 2:
                grams.add(tok)
            continue
        for i in range(len(tok) - 2):
            grams.add(tok[i : i + 3])
    return grams


def _build_bm25_index(chunks: list[dict]) -> dict:
    """Precompute weighted term frequencies, doc lengths, IDF, and trigrams for BM25."""
    doc_freqs: Counter[str] = Counter()
    chunk_entries: list[dict] = []
    total_len = 0.0

    for c in chunks:
        tf: Counter[str] = Counter()
        tag_toks = _tokenize(" ".join(str(t) for t in c.get("tags", [])))
        title_toks = _tokenize(
            f"{c.get('title_en', '')} {c.get('title_mr', '')} {c.get('title_hi', '')}"
        )
        sum_toks = _tokenize(
            f"{c.get('summary_en', '')} {c.get('summary_mr', '')} {c.get('summary_hi', '')}"
        )
        body_toks = _tokenize(c.get("text", ""))

        for t in tag_toks:
            tf[t] += 3.0
        for t in title_toks:
            tf[t] += 2.5
        for t in sum_toks:
            tf[t] += 1.5
        for t in body_toks:
            tf[t] += 1.0

        dl = sum(tf.values())
        total_len += dl
        for term in tf:
            doc_freqs[term] += 1

        # Trigrams over titles + tags + summaries catch Marathi/Hindi inflections
        trigram_src = tag_toks + title_toks + sum_toks
        chunk_entries.append({
            "tf": tf,
            "dl": dl,
            "trigrams": _char_trigrams(trigram_src),
        })

    n_docs = max(1, len(chunks))
    avgdl = max(1.0, total_len / n_docs)
    idf: dict[str, float] = {
        term: math.log(1.0 + (n_docs - df + 0.5) / (df + 0.5))
        for term, df in doc_freqs.items()
    }
    return {
        "n_docs": n_docs,
        "avgdl": avgdl,
        "idf": idf,
        "entries": chunk_entries,
    }


def _build_scheme_and_soil_docs() -> list[dict]:
    """Convert schemes.json (8 schemes) + Chalisgaon Vertisol profile into unified RAG docs."""
    docs: list[dict] = []
    if SCHEMES_PATH.exists():
        raw_schemes = json.loads(SCHEMES_PATH.read_text(encoding="utf-8"))
        for s in raw_schemes:
            sid = s["id"]
            level = s.get("level", "Central")
            source_org = "Govt of Maharashtra" if level == "Maharashtra" else "Govt of India"
            category = s.get("category", "general")
            badge_en = s.get("benefit_badge_en", "")
            badge_mr = s.get("benefit_badge_mr", badge_en)
            badge_hi = s.get("benefit_badge_hi", badge_en)
            elig_en = "; ".join(s.get("eligibility_en", []))
            docs_en = "; ".join(s.get("documents_en", []))
            steps_en = s.get("apply_steps_en", [])
            deadline_en = s.get("deadline_en", "")
            deadline_mr = s.get("deadline_mr", deadline_en)
            deadline_hi = s.get("deadline_hi", deadline_en)
            helpline = s.get("helpline", "")
            body = (
                f"{s.get('name_en', '')}. Benefit: {badge_en}. {s.get('summary_en', '')} "
                f"Eligibility: {elig_en}. Documents required: {docs_en}. "
                f"How to apply: {' '.join(steps_en)} "
                f"Deadline: {deadline_en}. Helpline: {helpline}."
            ).strip()
            tags = list(dict.fromkeys(
                list(s.get("tags", [])) + [category, "scheme", "subsidy", "yojana", "government", "govt"]
            ))
            docs.append({
                "id": f"scheme-{sid}",
                "crop": "general",
                "topic": f"scheme_{category}",
                "source_org": source_org,
                "source_title": s.get("name_en", sid),
                "url": s.get("portal_url", ""),
                "tags": tags,
                "title_en": s.get("name_en", sid),
                "title_mr": s.get("name_mr", s.get("name_en", sid)),
                "title_hi": s.get("name_hi", s.get("name_en", sid)),
                "summary_en": f"{badge_en} — {s.get('summary_en', '')}".strip(" —"),
                "summary_mr": f"{badge_mr} — {s.get('summary_mr', s.get('summary_en', ''))}".strip(" —"),
                "summary_hi": f"{badge_hi} — {s.get('summary_hi', s.get('summary_en', ''))}".strip(" —"),
                "actions_en": steps_en or ["Visit the official portal or nearest CSC center."],
                "actions_mr": s.get("apply_steps_mr") or steps_en or ["अधिकृत पोर्टल किंवा जवळच्या CSC केंद्राला भेट द्या."],
                "actions_hi": s.get("apply_steps_hi") or steps_en or ["आधिकारिक पोर्टल या नजदीकी CSC केंद्र पर जाएं।"],
                "dosage_note_en": f"{deadline_en}. Helpline: {helpline}".strip(". "),
                "dosage_note_mr": f"{deadline_mr}. हेल्पलाइन: {helpline}".strip(". "),
                "dosage_note_hi": f"{deadline_hi}. हेल्पलाइन: {helpline}".strip(". "),
                "body": body,
            })

    # Chalisgaon black cotton soil (Vertisol) & IMD Jalgaon rainfall profile
    docs.append({
        "id": "chalisgaon-soil-profile",
        "crop": "general",
        "topic": "soil_health",
        "source_org": "ICAR-NBSS&LUP",
        "source_title": "Chalisgaon Black Cotton Soil (Vertisol) & IMD Jalgaon Rainfall Profile",
        "url": "https://soilhealth.dac.gov.in/",
        "tags": [
            "chalisgaon", "jalgaon", "wade", "vertisol", "black cotton soil", "soil profile",
            "ph", "alkaline", "7.4", "8.2", "organic carbon", "zinc", "iron", "potash",
            "rainfall", "680 mm", "imd", "fym", "drip",
            "चाळीसगाव", "जळगाव", "काळी माती", "सामू", "झिंक", "लोह", "पाऊस", "सेंद्रिय कर्ब",
            "चालीसगांव", "जलगांव", "काली मिट्टी", "जिंक", "बारिश",
        ],
        "title_en": "Chalisgaon Black Cotton Soil (Vertisol) & Rainfall Profile",
        "title_mr": "चाळीसगाव काळी कसदार माती (Vertisol) व पर्जन्यमान माहिती",
        "title_hi": "चालीसगांव काली कपास मिट्टी (Vertisol) एवं वर्षा प्रोफाइल",
        "summary_en": (
            "Wade/Chalisgaon soils are medium-to-deep alkaline black cotton Vertisols (pH 7.4–8.2): "
            "low in organic carbon & nitrogen, high in potash, watch for Zinc & Iron deficiency. "
            "IMD Jalgaon annual rainfall normal is ~680 mm (mainly June–September)."
        ),
        "summary_mr": (
            "वाडे/चाळीसगाव परिसरात मध्यम ते खोल काळी कसदार माती (Vertisol, सामू pH 7.4–8.2) आढळते. "
            "यात सेंद्रिय कर्ब व नत्र कमी, पालाश भरपूर, तर झिंक व लोहाची कमतरता शक्य असते. "
            "जळगाव जिल्ह्याचा वार्षिक सरासरी पाऊस ~६८० मिमी (मुख्यतः जून–सप्टेंबर) आहे."
        ),
        "summary_hi": (
            "वाडे/चालीसगांव में मध्यम से गहरी काली कपास मिट्टी (Vertisol, pH 7.4–8.2) है। "
            "इसमें जैविक कार्बन व नाइट्रोजन कम, पोटाश अधिक तथा जिंक/लोहे की कमी हो सकती है। "
            "जलगांव जिले की वार्षिक औसत वर्षा ~680 मिमी (मुख्यतः जून–सितंबर) है।"
        ),
        "actions_en": [
            "Apply 4–5 tons/acre well-decomposed FYM or vermicompost yearly to boost organic carbon.",
            "Watch for Zinc and Iron chlorosis in banana, onion, and maize under alkaline pH 7.4–8.2.",
            "Use drip irrigation and raised beds to avoid waterlogging in deep black soil.",
            "Test soil every 3 years via Soil Health Card or KVK Jalgaon before heavy fertilizer spend.",
        ],
        "actions_mr": [
            "सेंद्रिय कर्ब वाढवण्यासाठी दरवर्षी एकरी ४–५ टन कुजलेले शेणखत किंवा गांडूळ खत द्या.",
            "सामू (pH 7.4–8.2) जास्त असल्याने केळी, कांदा व मक्यामध्ये झिंक व फेरस सल्फेट गरजेनुसार वापरा.",
            "खोल काळ्या मातीत पाणी साचू नये म्हणून ठिबक सिंचन व सरी-वरंबा पद्धत वापरा.",
            "खतांचा अनावश्यक खर्च वाचवण्यासाठी दर ३ वर्षांनी KVK जळगाव येथे माती परीक्षण करा.",
        ],
        "actions_hi": [
            "जैविक कार्बन बढ़ाने के लिए हर साल 4–5 टन/एकड़ सड़ी गोबर खाद या वर्मीकम्पोस्ट डालें।",
            "अधिक pH (7.4–8.2) होने से केला, प्याज और मक्का में जिंक व आयरन सल्फेट जरूरत अनुसार दें।",
            "गहरी काली मिट्टी में जलभराव रोकने हेतु ड्रिप सिंचाई व मेड़-नाली अपनाएं।",
            "हर 3 वर्ष में KVK जलगांव या मृदा स्वास्थ्य कार्ड पोर्टल से मिट्टी जांच कराएं।",
        ],
        "dosage_note_en": "Confirm exact micronutrient doses from your plot's Soil Health Card report or KVK Jalgaon.",
        "dosage_note_mr": "सूक्ष्म अन्नद्रव्यांची अचूक मात्रा तुमच्या शेताच्या मृदा आरोग्य पत्रिका किंवा KVK जळगावच्या सल्ल्यानुसार ठरवा.",
        "dosage_note_hi": "सूक्ष्म पोषक तत्वों की सटीक मात्रा अपनी मृदा स्वास्थ्य कार्ड रिपोर्ट या KVK जलगांव से पुष्ट करें।",
        "body": (
            "Wade village, Chalisgaon taluka, Jalgaon district has medium-to-deep black cotton soil (Vertisol) "
            "with alkaline pH 7.4 to 8.2. Typical nutrient status from ICAR-NBSS&LUP and Jalgaon Soil Health Cards: "
            "Organic Carbon is Low-Medium, Nitrogen (N) is Low, Phosphorus (P) is Low-Medium, Potash (K) is High, "
            "Zinc (Zn) is Watch/Low, and Iron (Fe) is Watch/Low. IMD Jalgaon monthly rainfall normals total ~680 mm per year: "
            "June 126 mm, July 198 mm, August 162 mm, September 112 mm, October 40 mm, rest light dry months. "
            "Add 4-5 tons/acre FYM yearly, use Zinc and Ferrous sulphate for chlorosis under high pH, prefer drip irrigation "
            "and raised beds to prevent waterlogging, and get soil tested every 3 years at KVK Jalgaon."
        ),
    })
    return docs


def _has_general_intent(query: str) -> bool:
    q_low = (query or "").lower()
    return any(kw in q_low for kw in _GENERAL_INTENT_KEYWORDS)


def _load_corpus() -> tuple[str, list[dict], list[dict], dict]:
    """Return (corpus_sha256, docs, chunks, bm25_index), cached in-process by file content."""
    global _CORPUS_CACHE
    raw_corpus = CORPUS_PATH.read_bytes()
    raw_schemes = SCHEMES_PATH.read_bytes() if SCHEMES_PATH.exists() else b""
    digest = hashlib.sha256(raw_corpus + raw_schemes + b"chalisgaon-soil-v1").hexdigest()[:16]
    with _LOCK:
        if _CORPUS_CACHE is not None and _CORPUS_CACHE[0] == digest:
            return _CORPUS_CACHE
    crop_docs = json.loads(raw_corpus.decode("utf-8"))
    docs = crop_docs + _build_scheme_and_soil_docs()
    chunks = chunk_corpus(docs)
    bm25_idx = _build_bm25_index(chunks)
    with _LOCK:
        _CORPUS_CACHE = (digest, docs, chunks, bm25_idx)
        return _CORPUS_CACHE


def chunk_corpus(
    docs: list[dict],
    max_chars: int = 520,
    overlap_chars: int = 80,
) -> list[dict]:
    """Deterministically split advisory bodies into overlapping sentence-aligned chunks."""
    out: list[dict] = []
    for doc in docs:
        body = (doc.get("body") or "").strip()
        if not body:
            continue
        sentences = [s.strip() for s in re.split(r"(?<=[.!?])\s+", body) if s.strip()]
        buf = ""
        chunk_idx = 0
        for sent in sentences:
            if not buf:
                buf = sent
            elif len(buf) + 1 + len(sent) <= max_chars:
                buf = f"{buf} {sent}"
            else:
                out.append(_make_chunk(doc, chunk_idx, buf))
                chunk_idx += 1
                tail = buf[-overlap_chars:].strip() if overlap_chars > 0 else ""
                if " " in tail:
                    tail = tail.split(" ", 1)[1]
                buf = f"{tail} {sent}".strip() if tail else sent
        if buf:
            out.append(_make_chunk(doc, chunk_idx, buf))
    return out


def _make_chunk(doc: dict, idx: int, text: str) -> dict:
    return {
        "chunk_id": f"{doc['id']}#c{idx}",
        "doc_id": doc["id"],
        "crop": doc["crop"],
        "topic": doc.get("topic", "general"),
        "source_org": doc.get("source_org", "ICAR"),
        "source_title": doc.get("source_title", ""),
        "url": doc.get("url", ""),
        "tags": doc.get("tags", []),
        "title_en": doc.get("title_en", ""),
        "title_mr": doc.get("title_mr", doc.get("title_en", "")),
        "title_hi": doc.get("title_hi", doc.get("title_en", "")),
        "summary_en": doc.get("summary_en", ""),
        "summary_mr": doc.get("summary_mr", doc.get("summary_en", "")),
        "summary_hi": doc.get("summary_hi", doc.get("summary_en", "")),
        "text": text,
    }


def _pack_vector(vec: list[float]) -> bytes:
    return struct.pack(f"<{len(vec)}f", *vec)


def _unpack_vector(blob: bytes) -> list[float]:
    count = len(blob) // 4
    return list(struct.unpack(f"<{count}f", blob))


def _cosine_similarity(a: list[float], b: list[float]) -> float:
    if not a or not b or len(a) != len(b):
        return 0.0
    dot = 0.0
    na = 0.0
    nb = 0.0
    for x, y in zip(a, b):
        dot += x * y
        na += x * x
        nb += y * y
    denom = math.sqrt(na) * math.sqrt(nb)
    return (dot / denom) if denom > 0 else 0.0


def _connect_vector_db(db_path: Optional[Path] = None) -> sqlite3.Connection:
    path = Path(db_path) if db_path is not None else DEFAULT_VECTOR_DB_PATH
    path.parent.mkdir(parents=True, exist_ok=True)
    conn = sqlite3.connect(str(path), timeout=10)
    conn.execute("PRAGMA journal_mode=WAL;")
    conn.executescript(
        """
        CREATE TABLE IF NOT EXISTS meta (
            key TEXT PRIMARY KEY,
            value TEXT NOT NULL
        );
        CREATE TABLE IF NOT EXISTS chunk_vectors (
            chunk_id TEXT PRIMARY KEY,
            doc_id TEXT NOT NULL,
            crop TEXT NOT NULL,
            model TEXT NOT NULL,
            dim INTEGER NOT NULL,
            vector BLOB NOT NULL
        );
        """
    )
    return conn


def _embed_texts(
    texts: list[str],
    api_key: str,
    *,
    task_type: str = "RETRIEVAL_DOCUMENT",
    model: str = EMBEDDING_MODEL,
    dim: int = EMBEDDING_DIM,
) -> list[list[float]]:
    client = _get_genai_client(api_key)
    cfg = types.EmbedContentConfig(output_dimensionality=dim, task_type=task_type)
    resp = client.models.embed_content(model=model, contents=texts, config=cfg)
    embeddings = getattr(resp, "embeddings", None) or []
    return [list(e.values) for e in embeddings]


def _embed_query_cached(query_text: str, api_key: str) -> tuple[Optional[list[float]], bool]:
    """Thread-safe LRU cache for query embeddings. Returns (vector, cache_hit)."""
    cache_key = f"{EMBEDDING_MODEL}:{EMBEDDING_SCHEMA_VERSION}:{query_text.strip().lower()}"
    with _LOCK:
        hit = _QUERY_VEC_CACHE.get(cache_key)
        if hit is not None:
            _QUERY_VEC_CACHE.move_to_end(cache_key)
            return hit, True

    vecs = _embed_texts([query_text], api_key, task_type="RETRIEVAL_QUERY")
    if not vecs:
        return None, False
    vec = vecs[0]
    with _LOCK:
        _QUERY_VEC_CACHE[cache_key] = vec
        _QUERY_VEC_CACHE.move_to_end(cache_key)
        while len(_QUERY_VEC_CACHE) > QUERY_CACHE_MAX:
            _QUERY_VEC_CACHE.popitem(last=False)
    return vec, False


def _clear_query_cache() -> None:
    with _LOCK:
        _QUERY_VEC_CACHE.clear()


def _ensure_chunk_vectors(
    chunks: list[dict],
    corpus_hash: str,
    db_path: Optional[Path] = None,
) -> dict[str, list[float]]:
    """Load chunk vectors from memory -> SQLite -> Gemini once per (corpus_hash, schema)."""
    resolved_path = str(Path(db_path) if db_path is not None else DEFAULT_VECTOR_DB_PATH)
    mem_key = (resolved_path, f"{corpus_hash}:{EMBEDDING_SCHEMA_VERSION}")
    with _LOCK:
        cached_mem = _VECTOR_MEM_CACHE.get(mem_key)
        if cached_mem is not None and len(cached_mem) == len(chunks):
            return cached_mem

    api_key = scanner.load_gemini_api_key()
    conn = _connect_vector_db(db_path)
    try:
        meta = dict(conn.execute("SELECT key, value FROM meta").fetchall())
        if (
            meta.get("corpus_hash") == corpus_hash
            and meta.get("model") == EMBEDDING_MODEL
            and meta.get("schema_version") == EMBEDDING_SCHEMA_VERSION
        ):
            rows = conn.execute("SELECT chunk_id, vector FROM chunk_vectors").fetchall()
            if len(rows) == len(chunks):
                loaded = {cid: _unpack_vector(blob) for cid, blob in rows}
                with _LOCK:
                    _VECTOR_MEM_CACHE[mem_key] = loaded
                return loaded

        if not api_key:
            return {}

        # Rich multilingual document text improves direct Marathi/Hindi semantic retrieval
        texts = [
            f"{c['crop']} | {c['topic']} | {c['title_en']} | {c['title_mr']} | {c['title_hi']} | "
            f"{' '.join(str(t) for t in c['tags'][:14])} | {c['text']}"
            for c in chunks
        ]
        vectors: list[list[float]] = []
        batch_size = 24
        for i in range(0, len(texts), batch_size):
            vectors.extend(
                _embed_texts(texts[i : i + batch_size], api_key, task_type="RETRIEVAL_DOCUMENT")
            )

        if len(vectors) != len(chunks):
            return {}

        with conn:
            conn.execute("DELETE FROM chunk_vectors")
            conn.executemany(
                "INSERT INTO chunk_vectors (chunk_id, doc_id, crop, model, dim, vector) VALUES (?, ?, ?, ?, ?, ?)",
                [
                    (
                        c["chunk_id"],
                        c["doc_id"],
                        c["crop"],
                        EMBEDDING_MODEL,
                        len(vec),
                        _pack_vector(vec),
                    )
                    for c, vec in zip(chunks, vectors)
                ],
            )
            conn.executemany(
                "INSERT OR REPLACE INTO meta (key, value) VALUES (?, ?)",
                [
                    ("corpus_hash", corpus_hash),
                    ("model", EMBEDDING_MODEL),
                    ("schema_version", EMBEDDING_SCHEMA_VERSION),
                ],
            )
        loaded = {c["chunk_id"]: vec for c, vec in zip(chunks, vectors)}
        with _LOCK:
            _VECTOR_MEM_CACHE[mem_key] = loaded
        return loaded
    except Exception as e:
        print(f"[rag] embedding cache unavailable, falling back to lexical: {e!r}", file=sys.stderr, flush=True)
        return {}
    finally:
        conn.close()


def _normalize_crop(crop: Optional[str]) -> Optional[str]:
    if not crop:
        return None
    s = crop.strip().lower()
    if s in ("all", "any", ""):
        return None
    if s in ALLOWED_CROPS:
        return s
    if any(k in s for k in ("banana", "केळ", "केल")):
        return "banana"
    if any(k in s for k in ("onion", "कांद", "प्याज")):
        return "onion"
    if any(k in s for k in ("tomato", "टोम", "टमाट")):
        return "tomato"
    if any(k in s for k in ("cotton", "काप", "कपास")):
        return "cotton"
    if any(k in s for k in ("maize", "corn", "मक")):
        return "maize"
    if any(k in s for k in ("soybean", "सोयाबीन")):
        return "soybean"
    if any(k in s for k in ("gram", "chickpea", "harbhara", "chana", "हरभर", "चना", "चने")):
        return "gram"
    if any(k in s for k in ("bajra", "pearl millet", "बाजरी", "बाजरा")):
        return "bajra"
    if any(k in s for k in ("jowar", "sorghum", "dadar", "ज्वार", "दादर")):
        return "jowar"
    if any(k in s for k in ("wheat", "lokwan", "गहू", "गव्हा", "गेहूं")):
        return "wheat"
    if any(k in s for k in ("tur", "arhar", "pigeon pea", "तूर", "तुरी", "तुअर", "अरहर")):
        return "tur"
    if any(k in s for k in ("brinjal", "eggplant", "bharit", "वांगी", "वांगे", "भरीत", "बैंगन")):
        return "brinjal"
    if any(k in s for k in ("pomegranate", "डाळिंब", "अनार")):
        return "pomegranate"
    return None


def _expand_query_terms(query: str) -> tuple[str, list[str]]:
    q_low = (query or "").strip().lower()
    extras: list[str] = []
    for key, expansions in _TERM_EXPANSIONS.items():
        if key in q_low:
            extras.extend(expansions)
    expanded_text = f"{q_low} {' '.join(extras)}".strip()
    tokens = list(dict.fromkeys(_tokenize(expanded_text)))
    return expanded_text, tokens


def _bm25_and_trigram_scores(
    chunks: list[dict],
    bm25_idx: dict,
    q_tokens: list[str],
    q_trigrams: set[str],
    crop_filter: Optional[str],
    k1: float = 1.5,
    b: float = 0.75,
    general_intent: bool = False,
) -> list[float]:
    """Compute normalized Okapi BM25 + Devanagari/English character-trigram overlap scores."""
    if not q_tokens:
        return [0.0] * len(chunks)

    idf = bm25_idx["idf"]
    avgdl = bm25_idx["avgdl"]
    entries = bm25_idx["entries"]

    raw_bm25: list[float] = []
    trigram_bonuses: list[float] = []

    for chunk, entry in zip(chunks, entries):
        tf = entry["tf"]
        dl = entry["dl"]
        s = 0.0
        matched_tokens = 0
        for tok in q_tokens:
            f = tf.get(tok, 0.0)
            if f <= 0.0:
                continue
            matched_tokens += 1
            tok_idf = idf.get(tok, 0.0)
            denom = f + k1 * (1.0 - b + b * (dl / avgdl))
            s += tok_idf * ((f * (k1 + 1.0)) / denom)

        # Prevent unrelated multi-word OOD queries from matching on a single generic word (e.g., "oil")
        if len(q_tokens) >= 4 and matched_tokens < 2 and not (crop_filter and chunk["crop"] == crop_filter):
            raw_bm25.append(0.0)
            trigram_bonuses.append(0.0)
            continue

        # Character 3-gram overlap helps Marathi/Hindi inflections (e.g., पानावर vs पाने)
        ctri = entry["trigrams"]
        if q_trigrams and ctri:
            overlap = len(q_trigrams & ctri)
            tri_score = min(1.0, overlap / max(4.0, len(q_trigrams) * 0.45))
        else:
            tri_score = 0.0

        if crop_filter:
            if chunk["crop"] == crop_filter:
                if general_intent:
                    s *= 1.05
                    tri_score *= 1.05
                else:
                    s *= 1.35
                    tri_score *= 1.15
            elif chunk["crop"] == "general" and general_intent:
                s *= 1.15
                tri_score *= 1.05
            elif chunk["crop"] == "general":
                s *= 0.85
                tri_score *= 0.85
            else:
                s *= 0.45
                tri_score *= 0.55

        raw_bm25.append(s)
        trigram_bonuses.append(tri_score)

    # Normalize BM25 smoothly so a single weak hit doesn't become 1.0
    max_possible = max(6.0, sum(idf.get(t, 0.0) for t in q_tokens) * 1.4)
    return [
        min(1.0, (bm / max_possible) + 0.22 * tb)
        for bm, tb in zip(raw_bm25, trigram_bonuses)
    ]


def _rrf_fuse(
    vec_scores: list[float],
    sparse_scores: list[float],
    *,
    alpha: float = DEFAULT_ALPHA,
    k_rrf: int = RRF_K,
) -> list[float]:
    """Reciprocal Rank Fusion (RRF) of dense vector and sparse BM25 rankings."""
    n = len(sparse_scores)
    if n == 0:
        return []
    vec_order = sorted(range(n), key=lambda i: vec_scores[i], reverse=True)
    sparse_order = sorted(range(n), key=lambda i: sparse_scores[i], reverse=True)

    vec_rank = [0] * n
    sparse_rank = [0] * n
    for r, idx in enumerate(vec_order, start=1):
        vec_rank[idx] = r
    for r, idx in enumerate(sparse_order, start=1):
        sparse_rank[idx] = r

    max_rrf = 1.0 / (k_rrf + 1.0)
    return [
        (alpha / (k_rrf + vec_rank[i]) + (1.0 - alpha) / (k_rrf + sparse_rank[i])) / max_rrf
        for i in range(n)
    ]


def _format_citation(chunk: dict, lang: str, score: float) -> dict:
    safe_lang = lang if lang in scanner.ALLOWED_LANGS else "mr"
    return {
        "chunk_id": chunk["chunk_id"],
        "doc_id": chunk["doc_id"],
        "source_org": chunk["source_org"],
        "source_title": chunk["source_title"],
        "title": chunk.get(f"title_{safe_lang}") or chunk["title_en"],
        "crop": chunk["crop"],
        "topic": chunk["topic"],
        "snippet": chunk.get(f"summary_{safe_lang}") or chunk["text"][:220],
        "url": chunk["url"],
        "score": round(float(score), 4),
    }


def retrieve(
    query: str,
    crop: Optional[str] = None,
    lang: str = "mr",
    top_k: int = 3,
    use_embeddings: bool = True,
    alpha: float = DEFAULT_ALPHA,
    db_path: Optional[Path] = None,
    log_telemetry: bool = True,
) -> tuple[list[dict], str]:
    """Retrieve top-k deduplicated ICAR/MPKV/KVK citations via BM25 + Gemini RRF."""
    t0 = time.perf_counter()
    clean_query = (query or "").strip()
    if not clean_query:
        return [], "lexical"

    corpus_hash, _docs, chunks, bm25_idx = _load_corpus()
    general_intent = _has_general_intent(clean_query)
    norm_crop = _normalize_crop(crop) or _normalize_crop(clean_query)
    expanded_text, q_tokens = _expand_query_terms(clean_query)
    q_trigrams = _char_trigrams(q_tokens)

    sparse_scores = _bm25_and_trigram_scores(
        chunks, bm25_idx, q_tokens, q_trigrams, norm_crop, general_intent=general_intent
    )

    mode = "lexical"
    q_cache_hit = False
    vec_scores: list[float] = [0.0] * len(chunks)

    if use_embeddings:
        api_key = scanner.load_gemini_api_key()
        if api_key:
            chunk_vecs = _ensure_chunk_vectors(chunks, corpus_hash, db_path=db_path)
            if chunk_vecs:
                try:
                    q_text = f"{clean_query} ({expanded_text[:220]})"
                    q_vec, q_cache_hit = _embed_query_cached(q_text, api_key)
                    if q_vec is not None:
                        vec_scores = []
                        for c in chunks:
                            sim = max(0.0, _cosine_similarity(q_vec, chunk_vecs[c["chunk_id"]]))
                            if norm_crop and c["crop"] != norm_crop:
                                if c["crop"] == "general" and general_intent:
                                    sim *= 1.0
                                elif c["crop"] == "general":
                                    sim *= 0.90
                                else:
                                    sim *= 0.78
                            vec_scores.append(sim)
                        mode = "hybrid"
                except Exception as e:
                    print(f"[rag] query embedding failed, using lexical: {e!r}", file=sys.stderr, flush=True)

    if mode == "hybrid":
        fused_scores = _rrf_fuse(vec_scores, sparse_scores, alpha=alpha)
    else:
        fused_scores = sparse_scores

    ranked_indices = sorted(range(len(chunks)), key=lambda i: fused_scores[i], reverse=True)

    # Deduplicate by doc_id and apply strict out-of-domain abstention gate
    seen_docs: set[str] = set()
    citations: list[dict] = []
    for idx in ranked_indices:
        chunk = chunks[idx]
        if mode == "hybrid":
            # Reject unrelated queries where BOTH semantic similarity and BM25 are below calibrated margins
            if vec_scores[idx] < 0.58 and sparse_scores[idx] < 0.55:
                continue
        else:
            if sparse_scores[idx] < 0.55:
                continue
        doc_id = chunk["doc_id"]
        if doc_id in seen_docs:
            continue
        seen_docs.add(doc_id)
        citations.append(_format_citation(chunk, lang, fused_scores[idx]))
        if len(citations) >= top_k:
            break

    elapsed_ms = (time.perf_counter() - t0) * 1000.0
    if log_telemetry:
        top1 = citations[0]["doc_id"] if citations else "none"
        top_sc = citations[0]["score"] if citations else 0.0
        print(
            f"[rag] mode={mode} top1={top1} score={top_sc:.3f} k={len(citations)} "
            f"latency_ms={elapsed_ms:.1f} q_cache={q_cache_hit}",
            file=sys.stderr,
            flush=True,
        )

    return citations, mode


def ask_agronomist(
    question: str,
    crop: Optional[str] = None,
    lang: str = "mr",
    *,
    client: Optional[genai.Client] = None,
    use_embeddings: Optional[bool] = None,
) -> dict:
    """Answer a farmer's question strictly grounded in retrieved ICAR/MPKV/KVK passages."""
    if lang not in scanner.ALLOWED_LANGS:
        raise scanner.ScanError(400, "invalid_lang", scanner.msg("invalid_lang", "mr"))

    clean_q = (question or "").strip()[:MAX_QUESTION_CHARS]
    if len(clean_q) < 3:
        msg_map = {
            "mr": "कृपया तुमचा शेतीविषयक प्रश्न लिहा किंवा बोलून सांगा.",
            "hi": "कृपया अपना खेती संबंधी प्रश्न लिखें या बोलकर बताएं।",
            "en": "Please enter or speak your farming question.",
        }
        raise scanner.ScanError(400, "invalid_question", msg_map[lang])

    norm_crop = _normalize_crop(crop)
    should_embed = (client is None) if use_embeddings is None else use_embeddings
    t_ret = time.perf_counter()
    citations, retrieval_mode = retrieve(
        clean_q, crop=norm_crop, lang=lang, top_k=4, use_embeddings=should_embed
    )
    retrieval_latency_ms = round((time.perf_counter() - t_ret) * 1000.0, 1)

    if client is None:
        api_key = scanner.load_gemini_api_key()
        if not api_key:
            raise scanner.ScanError(503, "missing_api_key", scanner.msg("missing_api_key", lang))
        client = _get_genai_client(api_key)

    _hash, docs, _chunks, _bm25 = _load_corpus()
    docs_by_id = {d["id"]: d for d in docs}

    context_blocks: list[str] = []
    for idx, cite in enumerate(citations, start=1):
        doc = docs_by_id.get(cite["doc_id"])
        if not doc:
            continue
        context_blocks.append(
            f"[Reference {idx}] {doc['source_org']} — {doc['source_title']}\n"
            f"Crop: {doc['crop']} | Topic: {doc['topic']}\n"
            f"Summary: {doc['summary_en']}\n"
            f"Recommended Actions: {' ; '.join(doc.get('actions_en', []))}\n"
            f"Details: {doc['body']}\n"
            f"Safety Note: {doc.get('dosage_note_en', '')}"
        )

    lang_rule = {
        "mr": "Respond strictly in simple everyday Marathi (मराठी), keeping standard English agro-shop active ingredient names in parentheses.",
        "hi": "Respond strictly in simple everyday Hindi (हिन्दी), keeping standard English agro-shop active ingredient names in parentheses.",
        "en": "Respond strictly in simple everyday English.",
    }[lang]

    context_text = (
        "\n\n".join(context_blocks)
        if context_blocks
        else "No closely matching ICAR/MPKV/KVK advisory passage was found for this question."
    )
    prompt = (
        f"{lang_rule}\n\n"
        f"Farmer Question: {clean_q}\n\n"
        f"Authoritative Reference Passages:\n{context_text}"
    )

    model = scanner.get_scan_model()
    candidates = [model] + [m for m in scanner.FALLBACK_MODELS if m != model]
    config = types.GenerateContentConfig(
        system_instruction=_ASK_SYSTEM_INSTRUCTION,
        temperature=0.2,
        response_mime_type="application/json",
        response_schema=AskAnswerInternal,
    )

    response = None
    last_error: Optional[scanner.ScanError] = None
    for candidate in candidates:
        try:
            response = client.models.generate_content(
                model=candidate,
                contents=[prompt],
                config=config,
            )
            last_error = None
            break
        except genai_errors.ClientError as e:
            code = getattr(e, "code", 0)
            if code == 404:
                last_error = scanner.ScanError(502, "model_not_found", scanner.msg("model_not_found", lang))
                continue
            if code in (401, 403):
                raise scanner.ScanError(503, "invalid_api_key", scanner.msg("invalid_api_key", lang))
            if code == 429:
                raise scanner.ScanError(503, "rate_limited", scanner.msg("rate_limited", lang))
            raise scanner.ScanError(502, "upstream_error", scanner.msg("upstream_error", lang))
        except genai_errors.ServerError as e:
            code = getattr(e, "code", 0)
            last_error = scanner.ScanError(503, "upstream_unavailable", scanner.msg("upstream_unavailable", lang))
            if code in (503, 504):
                continue
            raise last_error
        except genai_errors.APIError:
            raise scanner.ScanError(502, "upstream_error", scanner.msg("upstream_error", lang))
        except Exception as e:
            if scanner._is_timeout_error(e):
                last_error = scanner.ScanError(503, "timeout", scanner.msg("timeout", lang))
                continue
            raise scanner.ScanError(502, "upstream_error", scanner.msg("upstream_error", lang))

    if last_error is not None or response is None:
        raise last_error or scanner.ScanError(502, "upstream_error", scanner.msg("upstream_error", lang))

    try:
        parsed = getattr(response, "parsed", None)
        if isinstance(parsed, AskAnswerInternal):
            internal = parsed
        elif isinstance(parsed, dict):
            internal = AskAnswerInternal.model_validate(parsed)
        else:
            raw_text = getattr(response, "text", None)
            if not raw_text:
                raise ValueError("empty response")
            internal = AskAnswerInternal.model_validate(json.loads(raw_text))
    except (ValidationError, json.JSONDecodeError, ValueError, TypeError):
        raise scanner.ScanError(502, "upstream_error", scanner.msg("upstream_error", lang))

    clean_citations = [
        {
            "doc_id": c["doc_id"],
            "source_org": c["source_org"],
            "source_title": c["source_title"],
            "title": c["title"],
            "crop": c["crop"],
            "topic": c["topic"],
            "snippet": c["snippet"],
            "url": c["url"],
        }
        for c in citations
    ]

    return {
        "question": clean_q,
        "crop": norm_crop,
        "lang": lang,
        "answer": internal.answer.strip(),
        "action_steps": [s.strip() for s in internal.action_steps if s and s.strip()][:5],
        "safety_note": internal.safety_note.strip() or _DEFAULT_ASK_SAFETY[lang],
        "citations": clean_citations,
        "retrieval_mode": retrieval_mode,
        "retrieval_latency_ms": retrieval_latency_ms,
    }


def get_knowledge_pack(
    lang: str = "mr",
    crop: Optional[str] = None,
    include_general: bool = False,
) -> dict:
    """Return offline-ready localized ICAR/MPKV/KVK advisory pack."""
    safe_lang = lang if lang in scanner.ALLOWED_LANGS else "mr"
    norm_crop = _normalize_crop(crop)
    corpus_hash, docs, _chunks, _bm25 = _load_corpus()

    articles: list[dict] = []
    for d in docs:
        if d["crop"] == "general" and not include_general:
            continue
        if norm_crop and d["crop"] != norm_crop:
            continue
        articles.append({
            "id": d["id"],
            "crop": d["crop"],
            "topic": d.get("topic", "general"),
            "source_org": d.get("source_org", "ICAR"),
            "source_title": d.get("source_title", ""),
            "title": d.get(f"title_{safe_lang}") or d["title_en"],
            "summary": d.get(f"summary_{safe_lang}") or d["summary_en"],
            "actions": d.get(f"actions_{safe_lang}") or d.get("actions_en", []),
            "dosage_note": d.get(f"dosage_note_{safe_lang}") or d.get("dosage_note_en", ""),
            "tags": d.get("tags", []),
            "url": d.get("url", ""),
        })

    return {
        "version": PACK_VERSION,
        "corpus_hash": corpus_hash,
        "count": len(articles),
        "articles": articles,
    }


def warm_embeddings() -> int:
    """Pre-compute and persist v2 multilingual Gemini embeddings for all corpus chunks."""
    corpus_hash, _docs, chunks, _bm25 = _load_corpus()
    vecs = _ensure_chunk_vectors(chunks, corpus_hash)
    return len(vecs)
