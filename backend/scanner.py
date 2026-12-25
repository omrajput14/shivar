"""AI Whole-Plant Scanner powered by Google Gemini (google-genai SDK).

Validates and preprocesses uploaded plant photos (JPEG/PNG/WebP), calls Gemini
with Pydantic structured JSON output, and returns plain-language farming advice
in Marathi (mr), Hindi (hi), or English (en).
"""
from __future__ import annotations

import base64
import binascii
import io
import json
import os
import sys
from email.parser import BytesParser
from email.policy import default as email_default_policy
from pathlib import Path
from typing import Literal, Optional

from google import genai
from google.genai import errors as genai_errors
from google.genai import types
from PIL import Image, ImageOps, UnidentifiedImageError
from pydantic import BaseModel, Field, ValidationError

MAX_IMAGE_BYTES = 10 * 1024 * 1024  # 10 MB
MAX_MULTIPART_BYTES = MAX_IMAGE_BYTES + 1024 * 1024  # 11 MB envelope limit
MAX_JSON_BODY_BYTES = 15 * 1024 * 1024  # 15 MB raw JSON envelope limit (base64 overhead)
MAX_NOTE_CHARS = 500
MAX_IMAGE_WIDTH = 1024
ALLOWED_IMAGE_FORMATS = {"JPEG", "PNG", "WEBP"}
ALLOWED_LANGS = ("mr", "hi", "en")
DEFAULT_LANG = "mr"
DEFAULT_MODEL = "gemini-3.5-flash-lite"
FALLBACK_MODELS = ("gemini-3.8-flash", "gemini-3.6-flash")
REQUEST_TIMEOUT_MS = 30_000

PlantHealth = Literal["Healthy", "Mild Issue", "Serious Issue"]
ConfidenceLevel = Literal["High", "Medium", "Low"]


class SourceCitation(BaseModel):
    doc_id: str
    source_org: str
    source_title: str
    title: str
    crop: str
    topic: str
    snippet: str
    url: str = ""


class PlantScanResult(BaseModel):
    """Exact HTTP 200 JSON payload returned by POST /api/scan."""

    crop_name: str
    plant_health: PlantHealth
    confidence_pct: int
    confidence_level: ConfidenceLevel
    uncertainty_note: str
    diagnosis: str
    why_it_happened: str
    problem: str
    water_advice: str
    fertilizer_advice: str
    treatment_steps: list[str]
    safety_note: str
    citations: list[SourceCitation] = Field(default_factory=list)


class PlantScanInternal(BaseModel):
    """Structured schema requested from Gemini (includes is_plant gate)."""

    is_plant: bool = Field(
        description=(
            "True only if the photo clearly shows a real plant, crop, or tree "
            "(leaves, stem, fruit, or base/soil) recognizable enough to inspect. "
            "False if it is not a plant, or is too blurry, dark, or unrecognizable."
        )
    )
    crop_name: str = Field(
        description="Common everyday name of the crop or plant in the requested language."
    )
    plant_health: PlantHealth = Field(
        description=(
            'Overall plant health. MUST be strictly one of the exact English strings: '
            '"Healthy", "Mild Issue", or "Serious Issue".'
        )
    )
    confidence_pct: int = Field(
        ge=0,
        le=100,
        description=(
            "Honest 0 to 100 confidence score for this diagnosis based on photo clarity, "
            "lighting, how much of the plant is visible, and how distinctive the symptoms are. "
            "Never blindly output 95-100 on partial, blurry, or ambiguous photos."
        ),
    )
    uncertainty_note: str = Field(
        description=(
            "One short plain-language sentence in the requested language. "
            "If confidence >= 80, give 1 quick physical field check to confirm the diagnosis "
            "(e.g., check leaf undersides or cut stem). If confidence < 80, clearly state one "
            "possible alternative cause and what closer/clearer photo angle would improve accuracy."
        ),
    )
    diagnosis: str = Field(
        description=(
            "Specific name of the most likely disease, pest, or nutrient deficiency in the "
            "requested language WITH the widely recognized English/agro-shop name in parentheses. "
            'Examples: "सिगाटोका करपा (Sigatoka Leaf Spot — बुरशीजन्य रोग)", '
            '"फुलकिडे (Thrips)", "पोटॅशची कमतरता (Potash Deficiency)", '
            'or "निरोगी पीक (Healthy)" when healthy. '
            "NEVER merely describe colors or spots."
        )
    )
    why_it_happened: str = Field(
        description=(
            "1 to 2 plain sentences explaining the root cause (fungus, bacteria, virus, insect, "
            "waterlogging, or nutrient shortage) and the exact field or weather triggers that "
            "caused it to start and spread (e.g., morning dew, high humidity, wet foliage, "
            "infected old leaves, poor drainage, or dry heat)."
        )
    )
    problem: str = Field(
        description=(
            "1 to 2 plain sentences explaining what this diagnosed issue is doing to the plant "
            "and the crop yield or quality risk if left untreated. "
            "NEVER just repeat visible symptoms like 'black and yellow spots on leaves'."
        )
    )
    water_advice: str = Field(
        description=(
            "Specific watering guidance tied directly to the diagnosed issue "
            "(e.g., stop overhead watering and avoid wet foliage for fungal spots, "
            "or improve drainage for wilt/root rot), followed by one clear action."
        )
    )
    fertilizer_advice: str = Field(
        description=(
            "Specific nutrition guidance tied directly to the diagnosed issue "
            "(e.g., avoid excess Urea/Nitrogen during fungal attack; apply Potash / 00:00:50 "
            "or balanced micronutrients to build resistance, or name the exact deficient nutrient)."
        )
    )
    treatment_steps: list[str] = Field(
        description=(
            "3 to 4 concrete, practical steps in order: "
            "1) Immediate field action to stop spread right now (e.g., cut and remove heavily infected lower leaves away from the field, improve airflow/drainage). "
            "2) Specific proven Krishi Seva Kendra spray/medicine — MUST name concrete standard active ingredients used in Indian farming for this exact issue "
            "(e.g., Propiconazole 25% EC, Mancozeb 75% WP, Carbendazim + Mancozeb, Copper Oxychloride, Imidacloprid, Spinosad, Sulphur, etc. with English active name in parentheses so the farmer can match the bottle label), "
            "plus when to spray (cool morning/evening, add sticker on waxy leaves like banana) and repeat interval (10–14 days). "
            "NEVER write vague advice like 'ask shopkeeper for a fungicide' without naming the specific active ingredient(s). "
            "3) Proven biological/organic option used in real farming (e.g., Neem Oil 1500–3000 PPM, Trichoderma viride, Pseudomonas fluorescens, Bordeaux mixture, sticky traps). "
            "Avoid unproven folk advice like buttermilk or cow urine for severe diseases. "
            "4) Prevention step to protect new leaves and nearby healthy plants."
        )
    )
    safety_note: str = Field(
        description=(
            "Short reminder to confirm exact per-liter dosage, spray waiting period, "
            "and protective gear at the local Krishi Seva Kendra before applying any spray."
        )
    )


class ScanError(Exception):
    """HTTP-mapped error with localized user-facing message."""

    def __init__(self, status: int, code: str, message: str):
        super().__init__(message)
        self.status = status
        self.code = code
        self.message = message


_MESSAGES: dict[str, dict[str, str]] = {
    "missing_api_key": {
        "mr": "स्कॅन सेवा सध्या तयार नाही (GEMINI_API_KEY सेट नाही). कृपया नंतर प्रयत्न करा.",
        "hi": "स्कैन सेवा अभी तैयार नहीं है (GEMINI_API_KEY सेट नहीं है)। कृपया बाद में प्रयास करें।",
        "en": "The plant scanner is not configured yet (GEMINI_API_KEY is missing). Please try again later.",
    },
    "invalid_api_key": {
        "mr": "स्कॅन सेवेची की वैध नाही. कृपया व्यवस्थापकाशी संपर्क साधा.",
        "hi": "स्कैन सेवा की कुंजी मान्य नहीं है। कृपया व्यवस्थापक से संपर्क करें।",
        "en": "The scanner API key is invalid or unauthorized. Please check server configuration.",
    },
    "invalid_request": {
        "mr": "फोटो पाठवताना त्रुटी आली. कृपया पुन्हा फोटो निवडा.",
        "hi": "फोटो भेजने में समस्या आई। कृपया फिर से फोटो चुनें।",
        "en": "Could not read the scan request. Please select a photo and try again.",
    },
    "invalid_lang": {
        "mr": "कृपया मराठी (mr), हिंदी (hi) किंवा इंग्रजी (en) भाषा निवडा.",
        "hi": "कृपया मराठी (mr), हिंदी (hi) या अंग्रेजी (en) भाषा चुनें।",
        "en": "Language must be one of: mr, hi, or en.",
    },
    "invalid_image": {
        "mr": "हा फोटो वाचता आला नाही. कृपया स्पष्ट JPEG, PNG किंवा WebP फोटो निवडा.",
        "hi": "यह फोटो पढ़ा नहीं जा सका। कृपया साफ JPEG, PNG या WebP फोटो चुनें।",
        "en": "This file could not be read as an image. Please upload a valid JPEG, PNG, or WebP photo.",
    },
    "image_too_large": {
        "mr": "फोटो खूप मोठा आहे (कमाल 10 MB). कृपया लहान फोटो निवडा किंवा पुन्हा काढा.",
        "hi": "फोटो बहुत बड़ा है (अधिकतम 10 MB)। कृपया छोटा फोटो चुनें या दोबारा लें।",
        "en": "The photo is too large (maximum 10 MB). Please choose a smaller photo or retake it.",
    },
    "not_a_plant": {
        "mr": "या फोटोमध्ये संपूर्ण झाड स्पष्ट दिसत नाही. कृपया दिवसाच्या उजेडात पाने, खोड आणि माती दिसेल असा स्पष्ट फोटो काढा.",
        "hi": "इस फोटो में पूरा पौधा साफ नहीं दिख रहा है। कृपया दिन की रोशनी में पत्ते, तना और मिट्टी दिखे ऐसा साफ फोटो लें।",
        "en": "We could not clearly see a plant in this photo. Please take a clear daylight photo showing the whole plant (leaves, stem, and soil).",
    },
    "model_not_found": {
        "mr": "स्कॅन मॉडेल सध्या उपलब्ध नाही. कृपया नंतर पुन्हा प्रयत्न करा.",
        "hi": "स्कैन मॉडल अभी उपलब्ध नहीं है। कृपया बाद में फिर प्रयास करें।",
        "en": "The configured Gemini scan model is not available. Please check GEMINI_SCAN_MODEL.",
    },
    "rate_limited": {
        "mr": "सध्या खूप लोक स्कॅन करत आहेत. कृपया थोड्या वेळाने पुन्हा प्रयत्न करा.",
        "hi": "अभी बहुत से लोग स्कैन कर रहे हैं। कृपया थोड़ी देर बाद फिर प्रयास करें।",
        "en": "The scanner is busy right now. Please wait a moment and try again.",
    },
    "timeout": {
        "mr": "फोटो तपासण्यास जास्त वेळ लागला. कृपया इंटरनेट तपासून पुन्हा प्रयत्न करा.",
        "hi": "फोटो जांचने में अधिक समय लगा। कृपया इंटरनेट जांचकर फिर प्रयास करें।",
        "en": "Scanning took too long. Please check your connection and try again.",
    },
    "upstream_unavailable": {
        "mr": "स्कॅन सेवा सध्या तात्पुरती बंद आहे. कृपया थोड्या वेळाने पुन्हा प्रयत्न करा.",
        "hi": "स्कैन सेवा अभी अस्थायी रूप से उपलब्ध नहीं है। कृपया थोड़ी देर बाद फिर प्रयास करें।",
        "en": "The AI scan service is temporarily unavailable. Please try again shortly.",
    },
    "upstream_error": {
        "mr": "फोटो तपासताना तांत्रिक अडचण आली. कृपया पुन्हा प्रयत्न करा.",
        "hi": "फोटो जांचते समय तकनीकी समस्या आई। कृपया फिर प्रयास करें।",
        "en": "Something went wrong while analyzing the photo. Please try again.",
    },
}

_LANGUAGE_INSTRUCTIONS = {
    "mr": (
        "Write ALL human-readable fields (crop_name, diagnosis, uncertainty_note, why_it_happened, problem, "
        "water_advice, fertilizer_advice, treatment_steps, safety_note) in simple, direct, "
        "everyday Marathi (मराठी) spoken by farmers, keeping recognized English disease and "
        "active-ingredient names in parentheses so the farmer can match them at the Krishi Seva Kendra."
    ),
    "hi": (
        "Write ALL human-readable fields (crop_name, diagnosis, uncertainty_note, why_it_happened, problem, "
        "water_advice, fertilizer_advice, treatment_steps, safety_note) in simple, direct, "
        "everyday Hindi (हिन्दी) spoken by farmers, keeping recognized English disease and "
        "active-ingredient names in parentheses so the farmer can match them at the Krishi Seva Kendra."
    ),
    "en": (
        "Write ALL human-readable fields (crop_name, diagnosis, uncertainty_note, why_it_happened, problem, "
        "water_advice, fertilizer_advice, treatment_steps, safety_note) in simple, direct, "
        "everyday English."
    ),
}

_DEFAULT_SAFETY_NOTE = {
    "mr": "कोणतीही फवारणी करण्यापूर्वी जवळच्या कृषी सेवा केंद्रात प्रति लिटर अचूक प्रमाण, सुरक्षिततेची साधने आणि काढणीपूर्वीचा कालावधी (waiting period) तपासा.",
    "hi": "कोई भी छिड़काव करने से पहले नजदीकी कृषि सेवा केंद्र से प्रति लीटर सही मात्रा, सुरक्षा उपाय और तुड़ाई से पहले का समय (waiting period) जरूर पूछें।",
    "en": "Confirm the exact per-liter dosage, protective gear, and pre-harvest waiting period at your local Krishi Seva Kendra before spraying.",
}

_SYSTEM_INSTRUCTION = (
    "You are an experienced Maharashtra / Indian agricultural extension officer (Agronomist) "
    "advising smallholder farmers. "
    "Inspect ALL visible parts of the plant in the photo — leaves (upper and lower), lesions/spots, "
    "stem/branches, fruits/flowers if any, AND visible soil/moisture around the base. "
    "NEVER just describe what the farmer can already see in the photo (for example, do NOT say "
    "'there are black and yellow spots on the leaf' as the diagnosis or problem). "
    "Always identify the actual disease, pest, or nutrient deficiency in `diagnosis` with the "
    "commonly recognized English/agro-shop name in parentheses, give an honest `confidence_pct` "
    "(never inflate to 95-100 on partial or blurry shots) and practical `uncertainty_note` "
    "(field check if >= 80, or alternative cause + better photo tip if < 80), explain WHY it happened and how it "
    "spreads in `why_it_happened`, explain what it does to the plant and yield risk in `problem`, "
    "and give concrete, actionable Indian Krishi Seva Kendra treatments in `treatment_steps` naming "
    "real active ingredients (e.g., Propiconazole 25% EC, Mancozeb 75% WP, Carbendazim + Mancozeb, "
    "Copper Oxychloride, Imidacloprid, Spinosad, Sulphur, etc.), spray timing, sticker tip for waxy "
    "leaves like banana, and repeat interval (10–14 days). "
    "Use proven biological/organic options (Neem Oil 1500–3000 PPM, Trichoderma viride, "
    "Pseudomonas fluorescens, Bordeaux mixture, sticky traps) and AVOID unproven folk advice like "
    "buttermilk or cow urine for serious diseases. "
    "Keep every field crisp, practical, and easy to understand when read aloud. "
    "Avoid unnecessary Latin scientific names, but DO keep real disease names and active-ingredient "
    "names that farmers can actually ask for at an agro shop. "
    "If the image is NOT a real plant/crop, or is too blurry, dark, or unclear to safely assess, "
    "set is_plant=false. "
    "Even when responding in Marathi or Hindi, keep plant_health strictly as one of the exact "
    'English strings: "Healthy", "Mild Issue", or "Serious Issue".'
)


def msg(code: str, lang: str = DEFAULT_LANG) -> str:
    safe_lang = lang if lang in ALLOWED_LANGS else DEFAULT_LANG
    table = _MESSAGES.get(code) or _MESSAGES["upstream_error"]
    return table.get(safe_lang) or table["en"]


def _load_env_var(name: str) -> Optional[str]:
    """Read a variable from process env, falling back to root .env (same pattern as compare.py)."""
    val = os.environ.get(name)
    if val:
        return val.strip()
    env_path = Path(__file__).resolve().parent.parent / ".env"
    if env_path.exists():
        try:
            for line in env_path.read_text(encoding="utf-8").splitlines():
                stripped = line.strip()
                if not stripped or stripped.startswith("#"):
                    continue
                if stripped.startswith(f"{name}="):
                    v = stripped.split("=", 1)[1].strip().strip("\"'")
                    if v:
                        return v
        except Exception:
            return None
    return None


def load_gemini_api_key() -> Optional[str]:
    return _load_env_var("GEMINI_API_KEY")


def get_scan_model() -> str:
    return _load_env_var("GEMINI_SCAN_MODEL") or DEFAULT_MODEL


def parse_multipart_form(
    content_type: str, body: bytes
) -> tuple[Optional[bytes], str, str]:
    """Parse multipart/form-data using stdlib email.parser (Python 3.12+ safe, no cgi).

    Returns (image_bytes, note, lang).
    """
    if not content_type or "multipart/form-data" not in content_type.lower():
        raise ScanError(400, "invalid_request", msg("invalid_request"))
    if "boundary=" not in content_type.lower():
        raise ScanError(400, "invalid_request", msg("invalid_request"))

    raw_message = (
        f"Content-Type: {content_type}\r\nMIME-Version: 1.0\r\n\r\n".encode("latin-1")
        + body
    )
    try:
        parsed = BytesParser(policy=email_default_policy).parsebytes(raw_message)
    except Exception:
        raise ScanError(400, "invalid_request", msg("invalid_request"))

    if not parsed.is_multipart():
        raise ScanError(400, "invalid_request", msg("invalid_request"))

    image_bytes: Optional[bytes] = None
    note = ""
    lang = DEFAULT_LANG
    raw_lang: Optional[str] = None

    for part in parsed.iter_parts():
        if part.get_content_disposition() != "form-data":
            continue
        field_name = part.get_param("name", header="content-disposition")
        if field_name == "image":
            payload = part.get_payload(decode=True)
            if payload is None:
                raw_payload = part.get_payload()
                payload = raw_payload.encode("latin-1") if isinstance(raw_payload, str) else b""
            image_bytes = payload
        elif field_name == "note":
            payload = part.get_payload(decode=True)
            if payload is not None:
                note = payload.decode("utf-8", errors="replace").strip()
            else:
                raw_payload = part.get_payload()
                note = str(raw_payload).strip() if raw_payload else ""
        elif field_name == "lang":
            payload = part.get_payload(decode=True)
            if payload is not None:
                raw_lang = payload.decode("utf-8", errors="replace").strip().lower()
            else:
                raw_payload = part.get_payload()
                raw_lang = str(raw_payload).strip().lower() if raw_payload else ""

    if raw_lang:
        if raw_lang not in ALLOWED_LANGS:
            raise ScanError(400, "invalid_lang", msg("invalid_lang", DEFAULT_LANG))
        lang = raw_lang

    if len(note) > MAX_NOTE_CHARS:
        note = note[:MAX_NOTE_CHARS]

    return image_bytes, note, lang


def parse_json_scan_request(body: bytes) -> tuple[Optional[bytes], str, str]:
    """Parse application/json scan body ({image_base64, note?, lang?}).

    Returns (image_bytes, note, lang).
    """
    try:
        payload = json.loads(body.decode("utf-8"))
    except (UnicodeDecodeError, json.JSONDecodeError, ValueError):
        raise ScanError(400, "invalid_request", msg("invalid_request"))

    if not isinstance(payload, dict):
        raise ScanError(400, "invalid_request", msg("invalid_request"))

    lang = DEFAULT_LANG
    raw_lang = payload.get("lang")
    if raw_lang is not None:
        if not isinstance(raw_lang, str):
            raise ScanError(400, "invalid_lang", msg("invalid_lang", DEFAULT_LANG))
        norm_lang = raw_lang.strip().lower()
        if norm_lang:
            if norm_lang not in ALLOWED_LANGS:
                raise ScanError(400, "invalid_lang", msg("invalid_lang", DEFAULT_LANG))
            lang = norm_lang

    raw_note = payload.get("note")
    note = "" if raw_note is None else str(raw_note).strip()
    if len(note) > MAX_NOTE_CHARS:
        note = note[:MAX_NOTE_CHARS]

    raw_b64 = payload.get("image_base64")
    if not isinstance(raw_b64, str) or not raw_b64.strip():
        return None, note, lang

    cleaned = raw_b64.strip()
    if cleaned.lower().startswith("data:"):
        comma_idx = cleaned.find(",")
        if comma_idx == -1 or ";base64" not in cleaned[:comma_idx].lower():
            raise ScanError(400, "invalid_image", msg("invalid_image", lang))
        cleaned = cleaned[comma_idx + 1 :]

    cleaned = "".join(cleaned.split())
    if not cleaned:
        return None, note, lang

    try:
        image_bytes = base64.b64decode(cleaned, validate=True)
    except (ValueError, binascii.Error):
        raise ScanError(400, "invalid_image", msg("invalid_image", lang))

    if len(image_bytes) > MAX_IMAGE_BYTES:
        raise ScanError(413, "image_too_large", msg("image_too_large", lang))

    return image_bytes, note, lang


def validate_and_prepare_image(image_bytes: Optional[bytes], lang: str = DEFAULT_LANG) -> bytes:
    """Validate uploaded image bytes with Pillow and return RGB JPEG (max 1024px wide)."""
    if not image_bytes:
        raise ScanError(400, "invalid_image", msg("invalid_image", lang))
    if len(image_bytes) > MAX_IMAGE_BYTES:
        raise ScanError(413, "image_too_large", msg("image_too_large", lang))

    try:
        with Image.open(io.BytesIO(image_bytes)) as probe:
            img_format = (probe.format or "").upper()
            if img_format not in ALLOWED_IMAGE_FORMATS:
                raise ScanError(400, "invalid_image", msg("invalid_image", lang))
            probe.verify()
    except ScanError:
        raise
    except (UnidentifiedImageError, OSError, SyntaxError, ValueError):
        raise ScanError(400, "invalid_image", msg("invalid_image", lang))

    try:
        with Image.open(io.BytesIO(image_bytes)) as img:
            img = ImageOps.exif_transpose(img)
            if img.mode in ("RGBA", "LA") or (img.mode == "P" and "transparency" in img.info):
                rgba = img.convert("RGBA")
                bg = Image.new("RGB", rgba.size, (255, 255, 255))
                bg.paste(rgba, mask=rgba.split()[3])
                img = bg
            elif img.mode != "RGB":
                img = img.convert("RGB")

            if img.width > MAX_IMAGE_WIDTH:
                new_height = max(1, round(img.height * (MAX_IMAGE_WIDTH / img.width)))
                img = img.resize((MAX_IMAGE_WIDTH, new_height), Image.Resampling.LANCZOS)

            out = io.BytesIO()
            img.save(out, format="JPEG", quality=85, optimize=True)
            return out.getvalue()
    except ScanError:
        raise
    except Exception:
        raise ScanError(400, "invalid_image", msg("invalid_image", lang))


def _build_user_prompt(note: str, lang: str) -> str:
    lines = [
        _LANGUAGE_INSTRUCTIONS[lang],
        "Diagnose the real disease, pest, or nutrient deficiency visible in this plant photo (inspect leaves, lesions, stem, fruits/flowers, and soil).",
        "Do NOT merely describe visible spot colors. Tell the farmer: (1) exact diagnosis with agro-shop English name in parentheses, (2) why it happened and what conditions spread it, (3) impact on crop/yield if untreated, (4) issue-specific water and fertilizer advice, and (5) 3–4 concrete steps including proven Krishi Seva Kendra active ingredients, spray timing/repeat interval, a proven organic/bio option, and prevention.",
    ]
    if note:
        lines.append(
            f"Farmer's note (factor this in carefully as extra context): {note}"
        )
    return "\n".join(lines)


def _create_client(api_key: str) -> genai.Client:
    return genai.Client(
        api_key=api_key,
        http_options=types.HttpOptions(timeout=REQUEST_TIMEOUT_MS),
    )


def _extract_structured_result(response, lang: str) -> PlantScanInternal:
    parsed = getattr(response, "parsed", None)
    if isinstance(parsed, PlantScanInternal):
        return parsed
    if isinstance(parsed, dict):
        return PlantScanInternal.model_validate(parsed)

    text = getattr(response, "text", None)
    if not text:
        raise ScanError(502, "upstream_error", msg("upstream_error", lang))
    raw = json.loads(text)
    return PlantScanInternal.model_validate(raw)


def _is_timeout_error(exc: Exception) -> bool:
    if isinstance(exc, TimeoutError):
        return True
    name = type(exc).__name__.lower()
    return "timeout" in name


def scan_plant(
    image_bytes: Optional[bytes],
    note: str = "",
    lang: str = DEFAULT_LANG,
    *,
    client: Optional[genai.Client] = None,
) -> dict:
    """Validate image, query Gemini with structured output, and return exact 7-key dict."""
    if lang not in ALLOWED_LANGS:
        raise ScanError(400, "invalid_lang", msg("invalid_lang", DEFAULT_LANG))

    clean_note = (note or "").strip()[:MAX_NOTE_CHARS]

    # Validate image first so corrupt/oversized files get 400/413 immediately
    jpeg_bytes = validate_and_prepare_image(image_bytes, lang=lang)

    is_real_client = client is None
    if client is None:
        api_key = load_gemini_api_key()
        if not api_key:
            raise ScanError(503, "missing_api_key", msg("missing_api_key", lang))
        client = _create_client(api_key)

    model = get_scan_model()
    candidates = [model] + [m for m in FALLBACK_MODELS if m != model]
    prompt = _build_user_prompt(clean_note, lang)
    config = types.GenerateContentConfig(
        system_instruction=_SYSTEM_INSTRUCTION,
        temperature=0.2,
        response_mime_type="application/json",
        response_schema=PlantScanInternal,
    )
    contents = [
        types.Part.from_bytes(data=jpeg_bytes, mime_type="image/jpeg"),
        prompt,
    ]

    response = None
    used_model = model
    last_error: Optional[ScanError] = None
    for idx, candidate in enumerate(candidates):
        if idx > 0 and is_real_client:
            import time as _time
            _time.sleep(0.35)
        try:
            response = client.models.generate_content(
                model=candidate,
                contents=contents,
                config=config,
            )
            used_model = candidate
            last_error = None
            break
        except genai_errors.ClientError as e:
            code = getattr(e, "code", 0)
            if code == 404:
                last_error = ScanError(502, "model_not_found", msg("model_not_found", lang))
                continue
            if code in (401, 403):
                raise ScanError(503, "invalid_api_key", msg("invalid_api_key", lang))
            if code == 429:
                last_error = ScanError(503, "rate_limited", msg("rate_limited", lang))
                continue
            raise ScanError(502, "upstream_error", msg("upstream_error", lang))
        except genai_errors.ServerError as e:
            code = getattr(e, "code", 0)
            last_error = ScanError(503, "upstream_unavailable", msg("upstream_unavailable", lang))
            if code in (503, 504):
                continue
            raise last_error
        except genai_errors.APIError:
            raise ScanError(502, "upstream_error", msg("upstream_error", lang))
        except Exception as e:
            if _is_timeout_error(e):
                last_error = ScanError(503, "timeout", msg("timeout", lang))
                continue
            raise ScanError(502, "upstream_error", msg("upstream_error", lang))

    if last_error is not None or response is None:
        raise last_error or ScanError(502, "upstream_error", msg("upstream_error", lang))

    try:
        internal = _extract_structured_result(response, lang)
    except ScanError:
        raise
    except (ValidationError, json.JSONDecodeError, ValueError, TypeError):
        raise ScanError(502, "upstream_error", msg("upstream_error", lang))

    if not internal.is_plant:
        raise ScanError(400, "not_a_plant", msg("not_a_plant", lang))

    steps = [s.strip() for s in internal.treatment_steps if s and s.strip()][:4]
    safety = internal.safety_note.strip() or _DEFAULT_SAFETY_NOTE[lang]
    conf = max(0, min(100, int(round(internal.confidence_pct))))
    conf_level: ConfidenceLevel = "High" if conf >= 80 else ("Medium" if conf >= 55 else "Low")

    # Ground diagnosis with curated ICAR / MPKV Rahuri / KVK Jalgaon citations
    citations: list[SourceCitation] = []
    if not internal.plant_health == "Healthy":
        try:
            import rag as rag_engine
            raw_citations, _mode = rag_engine.retrieve(
                query=f"{internal.crop_name} {internal.diagnosis} {internal.problem}",
                crop=internal.crop_name,
                lang=lang,
                top_k=3,
                use_embeddings=(client is None),
            )
            citations = [
                SourceCitation(
                    doc_id=c["doc_id"],
                    source_org=c["source_org"],
                    source_title=c["source_title"],
                    title=c["title"],
                    crop=c["crop"],
                    topic=c["topic"],
                    snippet=c["snippet"],
                    url=c.get("url", ""),
                )
                for c in raw_citations
            ]
        except Exception as e:
            print(f"[scan] rag citation lookup skipped: {e!r}", file=sys.stderr, flush=True)

    result = PlantScanResult(
        crop_name=internal.crop_name.strip(),
        plant_health=internal.plant_health,
        confidence_pct=conf,
        confidence_level=conf_level,
        uncertainty_note=internal.uncertainty_note.strip(),
        diagnosis=internal.diagnosis.strip(),
        why_it_happened=internal.why_it_happened.strip(),
        problem=internal.problem.strip(),
        water_advice=internal.water_advice.strip(),
        fertilizer_advice=internal.fertilizer_advice.strip(),
        treatment_steps=steps,
        safety_note=safety,
        citations=citations,
    )
    print(
        f"[scan] model={used_model} lang={lang} health={result.plant_health} conf={conf}%",
        file=sys.stderr,
        flush=True,
    )
    return result.model_dump()
