"""Grounded Agricultural RAG Engine for KrishiMitra / Shivar.

Provides:
- Curated ICAR / MPKV Rahuri / KVK Jalgaon advisory corpus (`backend/knowledge/corpus.json`)
- Deterministic paragraph/sentence chunking
- Persistent SQLite vector cache powered by `gemini-embedding-001` (output_dimensionality=768)
- Hybrid multilingual retrieval (Marathi / Hindi / English -> semantic + lexical)
- Grounded `ask_agronomist()` Q&A with Pydantic structured output & real source citations
- Offline `get_knowledge_pack()` bundle for Room SQLite on Android
"""
from __future__ import annotations

import hashlib
import json
import math
import re
import sqlite3
import struct
import sys
from pathlib import Path
from typing import Literal, Optional

from google import genai
from google.genai import errors as genai_errors
from google.genai import types
from pydantic import BaseModel, Field, ValidationError

import scanner

CORPUS_PATH = Path(__file__).parent / "knowledge" / "corpus.json"
DEFAULT_VECTOR_DB_PATH = Path(__file__).parent / ".cache" / "rag_vectors.db"
EMBEDDING_MODEL = "gemini-embedding-001"
EMBEDDING_DIM = 768
PACK_VERSION = "1.0"
MAX_QUESTION_CHARS = 500
ALLOWED_CROPS = ("banana", "onion", "tomato", "cotton", "maize")

# Multilingual farming glossary to boost Marathi/Hindi lexical overlap with English chunk bodies
_TERM_EXPANSIONS: dict[str, list[str]] = {
    "केळी": ["banana", "grand naine"],
    "केली": ["banana"],
    "केला": ["banana"],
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
    "सिगाटोका": ["sigatoka", "leaf spot"],
    "करपा": ["sigatoka", "blight", "purple blotch"],
    "झुलसा": ["blight", "sigatoka"],
    "पनामा": ["panama", "wilt", "fusarium"],
    "मर": ["wilt", "fusarium", "damping off"],
    "उकटा": ["wilt", "fusarium"],
    "बंची": ["bbtv", "bunchy top"],
    "विषाणू": ["virus", "bbtv", "tolcv"],
    "वायरस": ["virus", "bbtv", "tolcv"],
    "फुलकिडे": ["thrips"],
    "थ्रिप्स": ["thrips"],
    "बोंडअळी": ["pink bollworm", "bollworm"],
    "डोमकळी": ["rosette", "pink bollworm"],
    "सुंडी": ["bollworm", "borer", "armyworm"],
    "अळी": ["borer", "armyworm", "caterpillar"],
    "लष्करी": ["fall armyworm", "armyworm"],
    "पांढरी माशी": ["whitefly"],
    "सफेद मक्खी": ["whitefly"],
    "तुडतुडे": ["jassid", "leafhopper"],
    "हरा तेला": ["jassid"],
    "मावा": ["aphid"],
    "माहू": ["aphid"],
    "लाल्या": ["reddening", "laleya", "magnesium"],
    "लाल": ["reddening", "laleya"],
    "पोटॅश": ["potash", "potassium", "00:00:50"],
    "पालाश": ["potash", "potassium", "00:00:50"],
    "पोटाश": ["potash", "potassium"],
    "युरिया": ["urea", "nitrogen"],
    "कॅल्शियम": ["calcium", "blossom end rot"],
    "बोरॉन": ["boron"],
    "झिंक": ["zinc"],
    "साठवणूक": ["storage", "curing"],
    "चाळ": ["storage", "curing"],
    "चुरडा": ["leaf curl", "tolcv"],
    "बोकड्या": ["leaf curl", "tolcv"],
    "खोडकीडा": ["weevil", "pseudostem"],
    "सड": ["rot", "damping off", "basal rot"],
    "फवारणी": ["spray", "fungicide", "insecticide"],
    "छिड़काव": ["spray", "fungicide", "insecticide"],
}

_STOPWORDS = {
    "the", "and", "for", "with", "that", "this", "from", "are", "was", "were",
    "have", "has", "not", "but", "into", "your", "what", "how", "why", "can",
    "should", "please", "tell", "give", "about", "crop", "plant", "leaf",
    "leaves", "काय", "कसे", "कशी", "आहे", "आणि", "वर", "त्या", "माझ्या",
    "क्या", "कैसे", "है", "और", "पर", "मेरा", "मेरे", "में",
}

_DEFAULT_ASK_SAFETY = {
    "mr": "कोणतीही फवारणी करण्यापूर्वी जवळच्या कृषी सेवा केंद्र किंवा KVK जळगाव येथे प्रति लिटर अचूक प्रमाण व काढणीपूर्वीचा कालावधी (waiting period) तपासून घ्या.",
    "hi": "कोई भी छिड़काव करने से पहले नजदीकी कृषि सेवा केंद्र या KVK जलगांव से प्रति लीटर सही मात्रा और प्रतीक्षा अवधि पुष्ट करें।",
    "en": "Confirm exact per-liter dosage, protective gear, and pre-harvest waiting period at your local Krishi Seva Kendra or KVK Jalgaon before applying any spray.",
}

_ASK_SYSTEM_INSTRUCTION = (
    "You are KrishiMitra, an experienced Maharashtra agricultural extension officer. "
    "Answer the farmer's question strictly using ONLY the provided ICAR, MPKV Rahuri, "
    "ICAR-DOGR, ICAR-IIHR, ICAR-CICR, ICAR-IIMR, and KVK Jalgaon reference passages. "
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


_CORPUS_CACHE: tuple[str, list[dict], list[dict]] | None = None


def _load_corpus() -> tuple[str, list[dict], list[dict]]:
    """Return (corpus_sha256, docs, chunks), cached in-process by file content."""
    global _CORPUS_CACHE
    raw = CORPUS_PATH.read_bytes()
    digest = hashlib.sha256(raw).hexdigest()[:16]
    if _CORPUS_CACHE is not None and _CORPUS_CACHE[0] == digest:
        return _CORPUS_CACHE
    docs = json.loads(raw.decode("utf-8"))
    chunks = chunk_corpus(docs)
    _CORPUS_CACHE = (digest, docs, chunks)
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
                # Start overlap at a word boundary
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
    model: str = EMBEDDING_MODEL,
    dim: int = EMBEDDING_DIM,
) -> list[list[float]]:
    client = genai.Client(
        api_key=api_key,
        http_options=types.HttpOptions(timeout=20_000),
    )
    cfg = types.EmbedContentConfig(output_dimensionality=dim)
    resp = client.models.embed_content(model=model, contents=texts, config=cfg)
    embeddings = getattr(resp, "embeddings", None) or []
    return [list(e.values) for e in embeddings]


def _ensure_chunk_vectors(
    chunks: list[dict],
    corpus_hash: str,
    db_path: Optional[Path] = None,
) -> dict[str, list[float]]:
    """Load cached chunk vectors from SQLite, computing via Gemini once per corpus hash."""
    api_key = scanner.load_gemini_api_key()
    conn = _connect_vector_db(db_path)
    try:
        meta_row = conn.execute("SELECT value FROM meta WHERE key = 'corpus_hash'").fetchone()
        model_row = conn.execute("SELECT value FROM meta WHERE key = 'model'").fetchone()
        if (
            meta_row
            and model_row
            and meta_row[0] == corpus_hash
            and model_row[0] == EMBEDDING_MODEL
        ):
            rows = conn.execute("SELECT chunk_id, vector FROM chunk_vectors").fetchall()
            if len(rows) == len(chunks):
                return {cid: _unpack_vector(blob) for cid, blob in rows}

        if not api_key:
            return {}

        texts = [
            f"{c['crop']} | {c['title_en']} | {' '.join(c['tags'][:10])} | {c['text']}"
            for c in chunks
        ]
        vectors: list[list[float]] = []
        batch_size = 24
        for i in range(0, len(texts), batch_size):
            vectors.extend(_embed_texts(texts[i : i + batch_size], api_key))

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
            conn.execute(
                "INSERT OR REPLACE INTO meta (key, value) VALUES ('corpus_hash', ?)",
                (corpus_hash,),
            )
            conn.execute(
                "INSERT OR REPLACE INTO meta (key, value) VALUES ('model', ?)",
                (EMBEDDING_MODEL,),
            )
        return {c["chunk_id"]: vec for c, vec in zip(chunks, vectors)}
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
    # Infer from Marathi/Hindi/English crop name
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
    return None


def _expand_query_terms(query: str) -> tuple[str, set[str]]:
    q_low = (query or "").strip().lower()
    extras: list[str] = []
    for key, expansions in _TERM_EXPANSIONS.items():
        if key in q_low:
            extras.extend(expansions)
    expanded_text = f"{q_low} {' '.join(extras)}".strip()
    tokens = {
        tok for tok in re.findall(r"[\w\u0900-\u097F]+", expanded_text)
        if len(tok) >= 2 and tok not in _STOPWORDS
    }
    return expanded_text, tokens


def _lexical_score(chunk: dict, expanded_query: str, q_tokens: set[str], crop_filter: Optional[str]) -> float:
    if not q_tokens:
        return 0.0
    tags_low = " ".join(str(t).lower() for t in chunk.get("tags", []))
    title_blob = " ".join([
        str(chunk.get("title_en", "")).lower(),
        str(chunk.get("title_mr", "")).lower(),
        str(chunk.get("title_hi", "")).lower(),
    ])
    text_low = chunk.get("text", "").lower()

    score = 0.0
    for tok in q_tokens:
        if tok in tags_low:
            score += 3.0
        if tok in title_blob:
            score += 2.5
        if tok in text_low:
            score += 1.0

    # Extra boost for multi-word phrase matches in tags/title
    for key in _TERM_EXPANSIONS:
        if len(key) >= 4 and key in expanded_query and key in tags_low:
            score += 1.5

    if crop_filter and chunk.get("crop") == crop_filter:
        score += 2.0
    elif crop_filter and chunk.get("crop") != crop_filter:
        score *= 0.45

    # Normalize into [0, 1]
    denom = max(6.0, len(q_tokens) * 3.2)
    return min(1.0, score / denom)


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
    db_path: Optional[Path] = None,
) -> tuple[list[dict], str]:
    """Retrieve top-k deduplicated ICAR/MPKV/KVK citations for a multilingual query.

    Returns (citations, retrieval_mode) where retrieval_mode is "hybrid" or "lexical".
    """
    clean_query = (query or "").strip()
    if not clean_query:
        return [], "lexical"

    corpus_hash, _docs, chunks = _load_corpus()
    norm_crop = _normalize_crop(crop) or _normalize_crop(clean_query)
    expanded_text, q_tokens = _expand_query_terms(clean_query)

    mode = "lexical"
    chunk_vecs: dict[str, list[float]] = {}
    q_vec: Optional[list[float]] = None

    if use_embeddings:
        api_key = scanner.load_gemini_api_key()
        if api_key:
            chunk_vecs = _ensure_chunk_vectors(chunks, corpus_hash, db_path=db_path)
            if chunk_vecs:
                try:
                    q_vecs = _embed_texts([f"{clean_query} ({expanded_text[:200]})"], api_key)
                    if q_vecs:
                        q_vec = q_vecs[0]
                        mode = "hybrid"
                except Exception as e:
                    print(f"[rag] query embedding failed, using lexical: {e!r}", file=sys.stderr, flush=True)

    scored: list[tuple[float, dict]] = []
    for chunk in chunks:
        lex = _lexical_score(chunk, expanded_text, q_tokens, norm_crop)
        if mode == "hybrid" and q_vec is not None and chunk["chunk_id"] in chunk_vecs:
            vec = max(0.0, _cosine_similarity(q_vec, chunk_vecs[chunk["chunk_id"]]))
            # Mild crop alignment boost for hybrid ranking
            crop_bonus = 0.08 if (norm_crop and chunk["crop"] == norm_crop) else 0.0
            final = min(1.0, 0.65 * vec + 0.35 * lex + crop_bonus)
            if norm_crop and chunk["crop"] != norm_crop:
                final *= 0.72
        else:
            final = lex
        scored.append((final, chunk))

    scored.sort(key=lambda item: item[0], reverse=True)

    # Deduplicate by doc_id keeping best chunk per document
    seen_docs: set[str] = set()
    citations: list[dict] = []
    min_threshold = 0.25 if mode == "hybrid" else 0.14
    for sc, chunk in scored:
        if sc < min_threshold:
            continue
        doc_id = chunk["doc_id"]
        if doc_id in seen_docs:
            continue
        seen_docs.add(doc_id)
        citations.append(_format_citation(chunk, lang, sc))
        if len(citations) >= top_k:
            break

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
    citations, retrieval_mode = retrieve(
        clean_q, crop=norm_crop, lang=lang, top_k=4, use_embeddings=should_embed
    )

    if client is None:
        api_key = scanner.load_gemini_api_key()
        if not api_key:
            raise scanner.ScanError(503, "missing_api_key", scanner.msg("missing_api_key", lang))
        client = scanner._create_client(api_key)

    _hash, docs, _chunks = _load_corpus()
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

    # Strip internal chunk_id/score fields cleanly for API consistency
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
    }


def get_knowledge_pack(lang: str = "mr", crop: Optional[str] = None) -> dict:
    """Return offline-ready localized ICAR/MPKV/KVK advisory pack."""
    safe_lang = lang if lang in scanner.ALLOWED_LANGS else "mr"
    norm_crop = _normalize_crop(crop)
    corpus_hash, docs, _chunks = _load_corpus()

    articles: list[dict] = []
    for d in docs:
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
    """Pre-compute and persist Gemini embeddings for all corpus chunks."""
    corpus_hash, _docs, chunks = _load_corpus()
    vecs = _ensure_chunk_vectors(chunks, corpus_hash)
    return len(vecs)
