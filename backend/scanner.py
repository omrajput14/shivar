"""AI Whole-Plant Scanner powered by Google Gemini (google-genai SDK).

Validates and preprocesses uploaded plant photos (JPEG/PNG/WebP), calls Gemini
with Pydantic structured JSON output, and returns plain-language farming advice
in Marathi (mr), Hindi (hi), or English (en).
"""
from __future__ import annotations

import io
import json
import os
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
MAX_NOTE_CHARS = 500
MAX_IMAGE_WIDTH = 1024
ALLOWED_IMAGE_FORMATS = {"JPEG", "PNG", "WEBP"}
ALLOWED_LANGS = ("mr", "hi", "en")
DEFAULT_LANG = "mr"
DEFAULT_MODEL = "gemini-3.8-flash"
FALLBACK_MODELS = ("gemini-3.5-flash-lite",)
REQUEST_TIMEOUT_MS = 30_000

PlantHealth = Literal["Healthy", "Mild Issue", "Serious Issue"]


class PlantScanResult(BaseModel):
    """Exact HTTP 200 JSON payload returned by POST /api/scan."""

    crop_name: str
    plant_health: PlantHealth
    problem: str
    water_advice: str
    fertilizer_advice: str
    treatment_steps: list[str]
    safety_note: str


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
    problem: str = Field(
        description=(
            "One short plain-language sentence describing the main problem visible "
            "(or confirming the plant looks healthy). Zero scientific jargon."
        )
    )
    water_advice: str = Field(
        description=(
            "State clearly whether watering looks too low, too high, or okay, "
            "followed by one simple instruction."
        )
    )
    fertilizer_advice: str = Field(
        description=(
            "Simple suggestion using everyday inputs like Urea, DAP, Potash, "
            "organic compost/FYM, or clearly say none needed right now."
        )
    )
    treatment_steps: list[str] = Field(
        description=(
            "2 to 3 short, practical steps in order: immediate action, "
            "organic/low-cost option, and standard spray/care option if needed."
        )
    )
    safety_note: str = Field(
        description=(
            "Short reminder to confirm the exact dosage at the local "
            "Krishi Seva Kendra before applying any spray or chemical."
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
        "Write ALL human-readable fields (crop_name, problem, water_advice, "
        "fertilizer_advice, treatment_steps, safety_note) in very simple, everyday "
        "Marathi (मराठी) that a farmer uses in daily speech."
    ),
    "hi": (
        "Write ALL human-readable fields (crop_name, problem, water_advice, "
        "fertilizer_advice, treatment_steps, safety_note) in very simple, everyday "
        "Hindi (हिन्दी) that a farmer uses in daily speech."
    ),
    "en": (
        "Write ALL human-readable fields (crop_name, problem, water_advice, "
        "fertilizer_advice, treatment_steps, safety_note) in very simple, everyday "
        "English."
    ),
}

_DEFAULT_SAFETY_NOTE = {
    "mr": "कोणतीही फवारणी किंवा औषध वापरण्यापूर्वी जवळच्या कृषी सेवा केंद्रात अचूक प्रमाण तपासा.",
    "hi": "कोई भी छिड़काव या दवा उपयोग करने से पहले नजदीकी कृषि सेवा केंद्र से सही मात्रा की पुष्टि करें।",
    "en": "Please confirm the exact dosage at your local Krishi Seva Kendra before applying any spray or chemical.",
}

_SYSTEM_INSTRUCTION = (
    "You are a helpful farm advisor assisting Indian smallholder farmers. "
    "Inspect the WHOLE plant visible in the photo — leaves (top and lower), "
    "stem/branches, fruits/flowers if any, AND visible soil/moisture around the base — "
    "not just a single leaf. "
    "Use ZERO scientific jargon, ZERO Latin crop/disease names, and NO textbook terminology. "
    "Keep every field short, direct, and easy to understand when read aloud. "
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
        "Examine the entire plant in this photo: leaves, stem, visible fruits/flowers, and soil.",
        "Return practical, simple advice for water, fertilizer/inputs, 2–3 treatment steps, and a short Krishi Seva Kendra safety reminder.",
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
    last_error: Optional[ScanError] = None
    for candidate in candidates:
        try:
            response = client.models.generate_content(
                model=candidate,
                contents=contents,
                config=config,
            )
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
                raise ScanError(503, "rate_limited", msg("rate_limited", lang))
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
                raise ScanError(503, "timeout", msg("timeout", lang))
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

    steps = [s.strip() for s in internal.treatment_steps if s and s.strip()][:3]
    safety = internal.safety_note.strip() or _DEFAULT_SAFETY_NOTE[lang]

    result = PlantScanResult(
        crop_name=internal.crop_name.strip(),
        plant_health=internal.plant_health,
        problem=internal.problem.strip(),
        water_advice=internal.water_advice.strip(),
        fertilizer_advice=internal.fertilizer_advice.strip(),
        treatment_steps=steps,
        safety_note=safety,
    )
    return result.model_dump()
