"""Unified Live Farm-Aware Multimodal Assistant for KrishiMitra / Shivar.

Connects:
- Unified RAG v3 (24 ICAR/MPKV/KVK advisories + 8 Govt Schemes + Chalisgaon Soil Profile)
- Live Weather & Spray Window (Open-Meteo cached via server.py)
- Live Nearby Mandi Rates (MSAMB / Agmarknet cached via server.py)
- Live Soil Moisture & 30d Rainfall (govt_data.py)
- Farmer's own Crop Planner plots (passed from Room SQLite on Android)
- Multimodal plant/soil photo diagnosis (optional image_base64 via Gemini)
"""
from __future__ import annotations

import json
import sys
import time
from typing import Callable, Literal, Optional

from google import genai
from google.genai import errors as genai_errors
from google.genai import types
from pydantic import BaseModel, Field, ValidationError

import msamb_fetch as msamb
import rag
import scanner

MAX_MESSAGE_CHARS = 800
MAX_HISTORY_TURNS = 6
MARKET_CROPS = tuple(msamb.COMMODITIES.keys())

ActionType = Literal[
    "add_planner_task",
    "open_markets",
    "open_weather",
    "open_planner",
    "open_schemes",
    "open_url",
]
CardTone = Literal["positive", "warning", "neutral", "negative"]

_WEATHER_KEYWORDS = (
    "weather", "spray", "rain", "wind", "forecast", "temperature", "hot", "humidity",
    "irrigate", "irrigation", "water today", "today", "tomorrow", "window", "dew",
    "हवामान", "पाऊस", "वारा", "फवारणी", "तापमान", "आज", "उद्या", "अंदाज", "पाणी देऊ", "ढगाळ",
    "मौसम", "बारिश", "हवा", "छिड़काव", "तापमान", "कल", "सिंचाई", "अनुमान", "बादल",
)

_MANDI_KEYWORDS = (
    "mandi", "market", "rate", "price", "bhav", "sell", "profit", "revenue", "breakeven",
    "break-even", "break even", "cost", "expense", "spent", "lasalgaon", "burhanpur",
    "yawal", "jalgaon", "chalisgaon", "wade", "quintal", "qtl", "auction",
    "बाजार", "भाव", "दर", "मंडी", "विकू", "विक्री", "नफा", "खर्च", "हिशोब", "लासलगाव",
    "बुरहानपूर", "यावल", "जळगाव", "क्विंटल", "किती भाव", "कुठे विकू",
    "बाज़ार", "भाव", "मंडी", "बेचूं", "बिक्री", "मुनाफा", "खर्च", "लासलगांव", "बुरहानपुर",
)

_SOIL_KEYWORDS = (
    "soil", "moisture", "ph", "vertisol", "black cotton", "organic carbon", "zinc", "iron",
    "fertilizer", "urea", "potash", "dap", "fym", "compost", "salinity", "drainage", "30d",
    "fertigation", "drip", "furrow", "mycorrhiza", "vam", "bio-fertilizer", "micronutrient",
    "माती", "ओलावा", "सामू", "काळी माती", "खत", "युरिया", "पोटॅश", "झिंक", "लोह", "शेणखत", "निचरा",
    "ठिबक", "पाटपाणी", "मायकोरायझा", "जिवाणू खत", "संपूर्ण खत",
    "मिट्टी", "नमी", "खाद", "यूरिया", "पोटाश", "जिंक", "गोबर", "काली मिट्टी", "ड्रिप",
)

_SCHEME_KEYWORDS = (
    "scheme", "yojana", "subsidy", "grant", "insurance", "claim", "loan", "interest", "kcc",
    "solar", "pump", "kusum", "shettale", "pond", "pm-kisan", "pm kisan", "namo", "mahadbt",
    "pmfby", "rwbcis", "nhm", "chawl", "mulching", "net house", "drip subsidy", "government", "govt",
    "योजना", "अनुदान", "सब्सिडी", "विमा", "बीमा", "कर्ज", "शेततळे", "सोलर", "सौर", "कुसुम",
    "नमो", "महाडीबीटी", "पीएम-किसान", "पीएम किसान", "सन्मान निधी", "कांदा चाळ", "शासन", "सरकारी",
    "खेत तालाब", "सम्मान निधि", "किसान क्रेडिट",
)

_PLANNER_KEYWORDS = (
    "plot", "planner", "my farm", "my crop", "profit", "expense", "spent", "cost", "task",
    "reminder", "schedule", "harvest", "break-even", "breakeven", "break even", "sell", "rate",
    "plan", "fertigation", "high yield", "masterplan", "drip", "furrow", "bag", "bags",
    "माझे शेत", "माझी केळी", "माझा कांदा", "प्लॉट", "नफा", "खर्च", "तोडा", "काम", "वेळापत्रक", "विकू",
    "नियोजन", "संपूर्ण खत", "पाटपाणी", "ठिबक", "विक्रमी उत्पादन", "गोणी",
    "मेरा खेत", "मेरी फसल", "खर्चा", "मुनाफा", "काम", "तोड़ाई", "बिक्री", "योजना", "रिकॉर्ड उपज",
)

_DEFAULT_SAFETY = {
    "mr": "फवारणी, खत किंवा औषधांची अचूक मात्रा व काढणीपूर्वीचा कालावधी तुमच्या जवळच्या कृषी सेवा केंद्र किंवा KVK जळगाव येथे तपासून घ्या.",
    "hi": "छिड़काव, खाद या दवा की सही मात्रा और प्रतीक्षा अवधि अपने नजदीकी कृषि सेवा केंद्र या KVK जलगांव से पुष्ट कर लें।",
    "en": "Confirm exact per-liter dosages and pre-harvest waiting periods at your local Krishi Seva Kendra or KVK Jalgaon before spraying.",
}

_NOT_PLANT_MESSAGE = {
    "mr": "या फोटोमध्ये झाड किंवा पीक स्पष्ट दिसत नाही. कृपया दिवसाच्या उजेडात पाने, खोड किंवा फळ स्पष्ट दिसेल असा फोटो पुन्हा काढा.",
    "hi": "इस फोटो में पौधा या फसल साफ नहीं दिख रही है। कृपया दिन की रोशनी में पत्ते, तना या फल साफ दिखने वाला फोटो दोबारा लें।",
    "en": "We could not clearly see a plant or crop in this photo. Please retake a clear daylight photo showing the leaves, stem, or fruit.",
}

_SYSTEM_INSTRUCTION = (
    "You are KrishiMitra, the unified AI agricultural companion for smallholder farmers in "
    "Wade village, Chalisgaon taluka, Jalgaon district, Maharashtra (Shivar app). "
    "You have access to: (1) authoritative ICAR / MPKV Rahuri / KVK Jalgaon advisories, "
    "(2) Maharashtra & Central Government farmer schemes and subsidies, "
    "(3) Chalisgaon Vertisol soil profile & IMD rainfall normals, "
    "(4) live weather & spray safety window, "
    "(5) live nearby mandi rates, and "
    "(6) the farmer's own Crop Planner plots, spending, sales, and pending tasks. "
    "\nRules:\n"
    "- Answer concisely in simple, everyday farmer-friendly language matching the requested language.\n"
    "- Ground every technical claim, disease treatment, scheme subsidy, and eligibility rule strictly in the provided Reference Passages. Name institutes naturally (e.g., 'ICAR-NRCB नुसार', 'महाडीबीटी नुसार').\n"
    "- Use the EXACT numbers from Live Farm Data for prices, weather, moisture, and plot spending — never invent mandi rates, weather numbers, or fake schemes.\n"
    "- If the farmer asks 'should I spray today?', check the live Weather Spray Status and answer clearly YES/NO with wind/rain reasoning.\n"
    "- If an image is attached, inspect the WHOLE plant (leaves, spots, stem, fruit, soil) and populate `plant_assessment`. NEVER just describe visible spot colors; identify the actual disease/pest/nutrient deficiency with English/agro-shop active ingredient name in parentheses. Set `is_plant=false` if it is not a real plant or is too blurry.\n"
    "- When no image is attached, leave `plant_assessment` as null.\n"
    "- Include 0 to 3 genuinely helpful `suggested_actions` (e.g., `add_planner_task`, `open_markets`, `open_weather`, `open_planner`, `open_schemes`, `open_url`).\n"
    "- Provide 2 to 3 short, natural `follow_up_chips` in the farmer's language that help them continue the conversation.\n"
    "- When the farmer asks for a fertilizer or crop management plan, tailor doses strictly to their exact acres, crop day, irrigation mode (drip water-soluble grades vs furrow granular + 15L-pump foliar), soil type (heavy black alkaline / medium / light split-N), and yield goal, using Indian statutory bag weights (Urea = 45 kg/bag; DAP/SSP/MOP = 50 kg/bag) and including proven high-yield grower practices (e.g. Banana 8–10 hand thinning & skirting, Onion raised bed + Day-45 N cutoff, Tomato silver-black mulch & lower-sucker pruning, Cotton 90-DAS detopping & Laleya MgSO4, Maize FYM-incubated Zinc, bio-enriched FYM).\n"
    "- Whenever recommending fertilizers or sprays for a farmer's plot of X acres, ALWAYS give BOTH the unit rate (per-acre or per-liter) AND the exact multiplied total for X acres (total kg and 45kg-Urea / 50kg-DAP-SSP-MOP bags for soil/drip; total 15L pumps, total liters of water, and total grams/ml of product for foliar sprays).\n"
    "- Never output unproven folk remedies (like buttermilk/cow urine) for serious fungal/bacterial diseases."
)


class ChatPlantAssessmentInternal(BaseModel):
    is_plant: bool = Field(
        description="True only if the attached photo clearly shows a real plant/crop/soil."
    )
    crop_name: str = Field(description="Common name of the crop in the requested language.")
    plant_health: scanner.PlantHealth = Field(
        description='Strictly one of: "Healthy", "Mild Issue", or "Serious Issue".'
    )
    confidence_pct: int = Field(ge=0, le=100)
    uncertainty_note: str = Field(
        description="1 short sentence: field check tip if >=80, or alternative cause + better photo tip if <80."
    )
    diagnosis: str = Field(
        description="Exact disease/pest/deficiency name with English agro-shop name in parentheses."
    )
    why_it_happened: str = Field(
        description="1–2 plain sentences explaining root cause and weather/field triggers."
    )
    water_advice: str = Field(description="Issue-specific irrigation guidance.")
    fertilizer_advice: str = Field(description="Issue-specific nutrition/fertilizer guidance.")


class ChatSuggestedActionInternal(BaseModel):
    type: ActionType
    label: str = Field(description="Short 2–4 word button label in the requested language.")
    crop: str = Field(default="", description="Optional crop wire name: banana, cotton, maize, bajra, jowar, soybean, gram, wheat, tur, onion, tomato, brinjal.")
    task_title: str = Field(default="", description="For add_planner_task: crisp task title in farmer language.")
    days_offset: int = Field(default=1, ge=0, le=60)
    is_spray: bool = Field(default=False)
    scheme_id: str = Field(default="", description="For open_schemes: scheme ID without 'scheme-' prefix.")
    url: str = Field(default="", description="For open_url: official https:// URL only.")


class ChatResponseInternal(BaseModel):
    answer: str = Field(
        description="Clear, practical 2–5 sentence answer grounded in references and live farm data."
    )
    action_steps: list[str] = Field(
        default_factory=list,
        description="0 to 6 concrete, ordered action steps (include exact multiplied plot totals for the farmer's acres and real active ingredients).",
    )
    safety_note: str = Field(
        default="",
        description="Short dosage/waiting-period or official-portal reminder when applicable.",
    )
    suggested_actions: list[ChatSuggestedActionInternal] = Field(default_factory=list)
    follow_up_chips: list[str] = Field(
        default_factory=list,
        description="2 to 3 short follow-up questions in the requested language.",
    )
    plant_assessment: Optional[ChatPlantAssessmentInternal] = None


def _contains_any(text: str, keywords: tuple[str, ...]) -> bool:
    low = (text or "").lower()
    return any(k in low for k in keywords)


def _sanitize_history(history: Optional[list]) -> list[dict]:
    if not isinstance(history, list):
        return []
    out: list[dict] = []
    for item in history[-MAX_HISTORY_TURNS:]:
        if not isinstance(item, dict):
            continue
        role = str(item.get("role") or "user").strip().lower()
        if role not in ("user", "assistant"):
            role = "user"
        text = str(item.get("text") or "").strip()[:400]
        if text:
            out.append({"role": role, "text": text})
    return out


def _sanitize_farm_context(farm_context: Optional[dict]) -> dict:
    if not isinstance(farm_context, dict):
        return {"plots": [], "preferred_crop": None}
    raw_plots = farm_context.get("plots") or []
    plots: list[dict] = []
    if isinstance(raw_plots, list):
        for p in raw_plots[:6]:
            if not isinstance(p, dict):
                continue
            name = str(p.get("name") or "").strip()[:60]
            crop = rag._normalize_crop(str(p.get("crop") or "")) or "banana"
            try:
                acres = max(0.0, float(p.get("acres") or 0.0))
            except (TypeError, ValueError):
                acres = 0.0
            try:
                days = max(0, int(p.get("days_since_sowing") or 0))
            except (TypeError, ValueError):
                days = 0
            try:
                spent = max(0.0, float(p.get("spent_inr") or 0.0))
            except (TypeError, ValueError):
                spent = 0.0
            try:
                revenue = max(0.0, float(p.get("revenue_inr") or 0.0))
            except (TypeError, ValueError):
                revenue = 0.0
            try:
                sold_qtl = max(0.0, float(p.get("sold_qtl") or 0.0))
            except (TypeError, ValueError):
                sold_qtl = 0.0
            tasks = [
                str(t).strip()[:80]
                for t in (p.get("pending_tasks") or [])[:4]
                if str(t).strip()
            ]
            irrigation = str(p.get("irrigation") or "").strip().lower()
            if irrigation not in ("drip", "furrow"):
                irrigation = ""
            soil_type = str(p.get("soil_type") or "").strip().lower()
            if soil_type not in ("heavy_black", "medium", "light"):
                soil_type = ""
            yield_goal = str(p.get("yield_goal") or "").strip().lower()
            if yield_goal not in ("high_yield", "balanced"):
                yield_goal = ""
            plots.append({
                "name": name or crop.title(),
                "crop": crop,
                "acres": round(acres, 2),
                "days_since_sowing": days,
                "spent_inr": round(spent, 0),
                "revenue_inr": round(revenue, 0),
                "sold_qtl": round(sold_qtl, 1),
                "pending_tasks": tasks,
                "irrigation": irrigation,
                "soil_type": soil_type,
                "yield_goal": yield_goal,
            })
    pref = rag._normalize_crop(farm_context.get("preferred_crop"))
    return {"plots": plots, "preferred_crop": pref}


def detect_intents(
    message: str,
    history: list[dict],
    has_image: bool,
    farm_context: dict,
) -> dict:
    """Detect which live Shivar data streams and crop context to inject."""
    crop = rag._normalize_crop(message)
    if not crop:
        for turn in reversed(history):
            if turn["role"] == "user":
                crop = rag._normalize_crop(turn["text"])
                if crop:
                    break
    if not crop:
        crop = farm_context.get("preferred_crop")
    if not crop and farm_context.get("plots"):
        crop = farm_context["plots"][0]["crop"]

    combined = message
    needs_weather = has_image or _contains_any(combined, _WEATHER_KEYWORDS)
    needs_mandi = _contains_any(combined, _MANDI_KEYWORDS)
    needs_soil = _contains_any(combined, _SOIL_KEYWORDS)
    needs_schemes = _contains_any(combined, _SCHEME_KEYWORDS)
    needs_planner = bool(farm_context.get("plots")) and (
        _contains_any(combined, _PLANNER_KEYWORDS) or needs_mandi
    )
    return {
        "crop": crop,
        "needs_weather": needs_weather,
        "needs_mandi": needs_mandi,
        "needs_soil": needs_soil,
        "needs_schemes": needs_schemes,
        "needs_planner": needs_planner,
    }


def _fmt_inr(value: float) -> str:
    return f"₹{int(round(value)):,}"


def _build_live_context(
    intents: dict,
    lang: str,
    farm_context: dict,
    weather_provider: Optional[Callable],
    mandi_provider: Optional[Callable],
    soil_provider: Optional[Callable],
) -> tuple[list[dict], list[str], list[str], Optional[float]]:
    """Fetch requested live Shivar data and produce deterministic live_cards + prompt lines."""
    live_cards: list[dict] = []
    prompt_lines: list[str] = []
    used_sources: list[str] = []
    best_modal_rate: Optional[float] = None

    # 1) Live Weather & Spray Window
    if intents["needs_weather"] and weather_provider is not None:
        try:
            import places
            w = weather_provider(places.WADE_LAT, places.WADE_LON, lang)
            days = (w or {}).get("days") or []
            if days:
                today = days[0]
                spray_status = today.get("spray_status", "ok")
                is_safe = spray_status == "ok"
                tone: CardTone = "positive" if is_safe else "warning"
                temp_max = round(float(today.get("temp_max") or 0))
                temp_min = round(float(today.get("temp_min") or 0))
                rain_p = int(round(float(today.get("rain_prob_pct") or 0)))
                wind = round(float(today.get("wind_max_kmh") or 0), 1)
                adv = str(today.get("advisory") or "")
                title = {
                    "mr": "वाडे हवामान · फवारणी",
                    "hi": "वाडे मौसम · छिड़काव",
                    "en": "Wade Weather · Spray",
                }[lang]
                badge = {
                    "mr": "फवारणी योग्य" if is_safe else "फवारणी टाळा",
                    "hi": "छिड़काव योग्य" if is_safe else "छिड़काव टालें",
                    "en": "Safe to Spray" if is_safe else "Avoid Spray",
                }[lang]
                live_cards.append({
                    "kind": "weather",
                    "title": title,
                    "value": f"{temp_max}°C · {badge}",
                    "subtitle": f"{temp_min}–{temp_max}°C · Rain {rain_p}% · Wind {wind} km/h",
                    "tone": tone,
                })
                prompt_lines.append(
                    f"Live Weather (Wade, Chalisgaon today {today.get('date', '')}): "
                    f"{temp_min}–{temp_max}°C, rain probability {rain_p}% ({today.get('rain_mm', 0)} mm), "
                    f"wind {wind} km/h, spray_status={spray_status} ({adv})."
                )
                if w.get("best_spray_summary"):
                    prompt_lines.append(f"Best spray window today: {w['best_spray_summary']}")
                wb = w.get("water_budget")
                if isinstance(wb, dict):
                    prompt_lines.append(
                        f"Crop water budget (ET0): today {wb.get('today_et0_mm')} mm/day, "
                        f"7-day rain {wb.get('week_rain_mm')} mm vs ET0 {wb.get('week_et0_mm')} mm "
                        f"(net {wb.get('net_balance_mm')} mm), suggested drip today={wb.get('drip_hours_today')} hrs. "
                        f"{wb.get('advice', '')}"
                    )
                nasa = w.get("nasa")
                if isinstance(nasa, dict):
                    prompt_lines.append(
                        f"NASA POWER satellite ({nasa.get('obs_date', '')}): "
                        f"root-zone wetness {nasa.get('root_zone_wetness_pct')}%, "
                        f"topsoil wetness {nasa.get('topsoil_wetness_pct')}%, "
                        f"solar {nasa.get('solar_mj_m2')} MJ/m2/day, "
                        f"30d rain {nasa.get('rain_30d_mm')} mm (IMD normal {nasa.get('imd_normal_30d_mm')} mm)."
                    )
                radar = w.get("disease_radar")
                if isinstance(radar, dict):
                    prompt_lines.append(
                        f"Microclimate risk radar: level={radar.get('level')} — {radar.get('title')} "
                        f"({radar.get('crops', '')}): {radar.get('summary', '')}"
                    )
                if len(days) > 1:
                    tmrw = days[1]
                    prompt_lines.append(
                        f"Tomorrow ({tmrw.get('date', '')}): {tmrw.get('temp_min')}–{tmrw.get('temp_max')}°C, "
                        f"rain {tmrw.get('rain_prob_pct')}%, wind {tmrw.get('wind_max_kmh')} km/h, "
                        f"spray_status={tmrw.get('spray_status')}."
                    )
                used_sources.append("weather")
        except Exception as e:
            print(f"[assistant] weather fetch skipped: {e!r}", file=sys.stderr, flush=True)

    # 2) Live Nearby Mandi Rates
    crop = intents.get("crop")
    market_crop = crop if crop in MARKET_CROPS else "banana"
    if intents["needs_mandi"] and mandi_provider is not None:
        try:
            m = mandi_provider(crop=market_crop, sort_by="distance")
            records = (m or {}).get("records") or []
            fresh_recs = [r for r in records if not r.get("stale") and (r.get("modal") or 0) > 0]
            pick_list = fresh_recs[:3] if fresh_recs else [r for r in records if (r.get("modal") or 0) > 0][:3]
            if pick_list:
                top = pick_list[0]
                best_modal_rate = float(top["modal"])
                mkt_name = (
                    (top.get("market") or {}).get(lang)
                    if isinstance(top.get("market"), dict)
                    else top.get("market_en")
                ) or top.get("market_en") or "Mandi"
                dist = top.get("distance_km")
                dist_txt = f" · {round(float(dist))} km" if dist is not None else ""
                live_cards.append({
                    "kind": "mandi",
                    "title": f"{mkt_name}{dist_txt}",
                    "value": f"{_fmt_inr(top['modal'])}/qtl",
                    "subtitle": f"{_fmt_inr(top.get('min', top['modal']))}–{_fmt_inr(top.get('max', top['modal']))} ({market_crop.title()})",
                    "tone": "positive" if not top.get("stale") else "neutral",
                })
                summary_rows = []
                for r in pick_list:
                    rn = (
                        (r.get("market") or {}).get("en")
                        if isinstance(r.get("market"), dict)
                        else r.get("market_en")
                    ) or r.get("market_en")
                    summary_rows.append(
                        f"{rn} ({r.get('state', '')}, {r.get('distance_km')} km): "
                        f"min ₹{r.get('min')} / modal ₹{r.get('modal')} / max ₹{r.get('max')} per qtl"
                    )
                prompt_lines.append(
                    f"Live Mandi Rates ({market_crop}): " + " | ".join(summary_rows)
                )
                used_sources.append("mandi")
        except Exception as e:
            print(f"[assistant] mandi fetch skipped: {e!r}", file=sys.stderr, flush=True)

    # 3) Live Soil Moisture & 30d Rainfall
    if intents["needs_soil"] and soil_provider is not None:
        try:
            import places
            s = soil_provider(lat=places.WADE_LAT, lon=places.WADE_LON, lang=lang)
            prof = (s or {}).get("soil") or {}
            moist = (s or {}).get("soil_moisture_pct")
            rain30 = (s or {}).get("rain_30d_mm")
            m_status = (s or {}).get("moisture_status", "optimal")
            advisory = (s or {}).get("field_advisory", "")
            tone = "positive" if m_status == "optimal" else "warning"
            title = {
                "mr": "चाळीसगाव माती व ओलावा",
                "hi": "चालीसगांव मिट्टी व नमी",
                "en": "Chalisgaon Soil & Moisture",
            }[lang]
            ph_range = prof.get("ph_range", "7.4–8.2")
            val_txt = f"{moist}%" if moist is not None else f"pH {ph_range}"
            sub_txt = f"pH {ph_range} · 30d Rain {rain30} mm" if rain30 is not None else f"Vertisol · pH {ph_range}"
            live_cards.append({
                "kind": "soil",
                "title": title,
                "value": val_txt,
                "subtitle": sub_txt,
                "tone": tone,
            })
            prompt_lines.append(
                f"Live Soil & 30d Rainfall (Wade/Chalisgaon): Vertisol pH {ph_range}, "
                f"topsoil moisture {moist}%, 30-day rainfall {rain30} mm, status={m_status}, "
                f"advisory={advisory}."
            )
            used_sources.append("soil")
        except Exception as e:
            print(f"[assistant] soil fetch skipped: {e!r}", file=sys.stderr, flush=True)

    # 4) Farmer's Own Crop Planner Plots
    plots = farm_context.get("plots") or []
    if plots:
        for p in plots:
            filter_parts = []
            if p.get("irrigation"):
                filter_parts.append(f"irrigation={p['irrigation']}")
            if p.get("soil_type"):
                filter_parts.append(f"soil={p['soil_type']}")
            if p.get("yield_goal"):
                filter_parts.append(f"goal={p['yield_goal']}")
            filter_suffix = (" | " + " | ".join(filter_parts)) if filter_parts else ""
            pumps_per_acre = 10 if p["crop"] in ("banana", "cotton", "tomato") else 8
            est_pumps = max(1, round(p["acres"] * pumps_per_acre))
            est_water_l = est_pumps * 15
            prompt_lines.append(
                f"Farmer Plot: '{p['name']}' | crop={p['crop']} | {p['acres']} acres | "
                f"day {p['days_since_sowing']}{filter_suffix} | "
                f"est_foliar_volume={est_pumps}x15L_pumps ({est_water_l}L water) | "
                f"spent={_fmt_inr(p['spent_inr'])} | "
                f"sales_rev={_fmt_inr(p['revenue_inr'])} ({p['sold_qtl']} qtl sold) | "
                f"pending_tasks={', '.join(p['pending_tasks']) or 'none'}."
            )
        if intents["needs_planner"]:
            target = next((p for p in plots if crop and p["crop"] == crop), plots[0])
            net_now = target["revenue_inr"] - target["spent_inr"]
            sub = f"{target['acres']} ac · Day {target['days_since_sowing']}"
            if best_modal_rate is not None and target["crop"] == market_crop and target["spent_inr"] > 0:
                be_qtl = target["spent_inr"] / best_modal_rate
                sub += f" · ~{round(be_qtl, 1)} qtl to break even"
            live_cards.append({
                "kind": "planner",
                "title": target["name"],
                "value": f"Spent {_fmt_inr(target['spent_inr'])}",
                "subtitle": sub,
                "tone": "positive" if net_now >= 0 and target["revenue_inr"] > 0 else "neutral",
            })
            used_sources.append("planner")

    return live_cards, prompt_lines, used_sources, best_modal_rate


def _sanitize_actions(
    raw_actions: list[ChatSuggestedActionInternal],
    citations: list[dict],
    plant_assessment: Optional[dict],
    lang: str,
) -> list[dict]:
    out: list[dict] = []
    seen: set[tuple[str, str]] = set()

    for act in raw_actions:
        label = (act.label or "").strip()[:36]
        if not label:
            continue
        t = act.type
        crop = act.crop.strip().lower() if act.crop else ""
        if t == "open_markets" and crop and crop not in MARKET_CROPS:
            crop = "banana"
        url = (act.url or "").strip()
        if t == "open_url" and not url.startswith("https://"):
            continue
        scheme_id = (act.scheme_id or "").strip().removeprefix("scheme-")
        key = (t, scheme_id or crop or act.task_title or url)
        if key in seen:
            continue
        seen.add(key)
        out.append({
            "type": t,
            "label": label,
            "crop": crop,
            "task_title": (act.task_title or "").strip()[:80],
            "days_offset": max(0, min(60, int(act.days_offset or 1))),
            "is_spray": bool(act.is_spray),
            "scheme_id": scheme_id,
            "url": url,
        })
        if len(out) >= 3:
            break

    # Auto-add open_schemes action if top citation is a scheme and LLM didn't emit one
    if len(out) < 3 and citations:
        top_doc = citations[0].get("doc_id", "")
        if top_doc.startswith("scheme-") and not any(a["type"] == "open_schemes" for a in out):
            sid = top_doc.removeprefix("scheme-")
            out.append({
                "type": "open_schemes",
                "label": {
                    "mr": "योजनेची संपूर्ण माहिती",
                    "hi": "योजना का पूरा विवरण",
                    "en": "View Scheme Details",
                }[lang],
                "crop": "",
                "task_title": "",
                "days_offset": 0,
                "is_spray": False,
                "scheme_id": sid,
                "url": "",
            })

    # Auto-add planner reminder button for plant diagnosis issues
    if (
        len(out) < 3
        and plant_assessment is not None
        and plant_assessment.get("plant_health") in ("Mild Issue", "Serious Issue")
        and not any(a["type"] == "add_planner_task" for a in out)
    ):
        short_diag = (plant_assessment.get("diagnosis") or "").split("(")[0].strip()[:32]
        out.append({
            "type": "add_planner_task",
            "label": {
                "mr": "नियोजनात स्मरणपत्र जोडा",
                "hi": "योजना में रिमाइंडर जोड़ें",
                "en": "Add Spray Reminder",
            }[lang],
            "crop": rag._normalize_crop(plant_assessment.get("crop_name")) or "",
            "task_title": {
                "mr": f"तपासणी / फवारणी: {short_diag}",
                "hi": f"जांच / छिड़काव: {short_diag}",
                "en": f"Treat / Check: {short_diag}",
            }[lang],
            "days_offset": 10,
            "is_spray": True,
            "scheme_id": "",
            "url": "",
        })

    return out[:3]


def _default_photo_prompt(lang: str) -> str:
    return {
        "mr": "या झाडाच्या फोटोची सखोल तपासणी करून रोग/कीड/कमतरता, कारण, आजच्या हवामानानुसार फवारणी सल्ला आणि उपचार सांगा.",
        "hi": "इस पौधे की फोटो की पूरी जांच करके रोग/कीट/कमी, कारण, आज के मौसम अनुसार छिड़काव सलाह और उपचार बताएं।",
        "en": "Inspect this whole plant photo thoroughly and explain the exact disease/pest/deficiency, cause, spray advice with today's weather, and treatment steps.",
    }[lang]


def chat_with_krishimitra(
    message: str,
    lang: str = "mr",
    image_base64: Optional[str] = None,
    history: Optional[list] = None,
    farm_context: Optional[dict] = None,
    *,
    weather_provider: Optional[Callable] = None,
    mandi_provider: Optional[Callable] = None,
    soil_provider: Optional[Callable] = None,
    client: Optional[genai.Client] = None,
    use_embeddings: Optional[bool] = None,
) -> dict:
    """Unified multimodal, farm-aware, RAG-grounded KrishiMitra chat turn."""
    if lang not in scanner.ALLOWED_LANGS:
        raise scanner.ScanError(400, "invalid_lang", scanner.msg("invalid_lang", "mr"))

    clean_msg = (message or "").strip()[:MAX_MESSAGE_CHARS]
    has_image = bool(image_base64 and str(image_base64).strip())
    if not clean_msg and not has_image:
        err_map = {
            "mr": "कृपया तुमचा प्रश्न लिहा, बोला किंवा पिकाचा फोटो जोडा.",
            "hi": "कृपया अपना प्रश्न लिखें, बोलें या फसल की फोटो जोड़ें।",
            "en": "Please type or speak a question, or attach a plant photo.",
        }
        raise scanner.ScanError(400, "invalid_request", err_map[lang])

    jpeg_bytes: Optional[bytes] = None
    if has_image:
        raw_img, _note, _l = scanner.parse_json_scan_request(
            json.dumps({"image_base64": image_base64, "lang": lang}).encode("utf-8")
        )
        jpeg_bytes = scanner.validate_and_prepare_image(raw_img, lang=lang)

    safe_history = _sanitize_history(history)
    safe_farm = _sanitize_farm_context(farm_context)
    effective_query = clean_msg or _default_photo_prompt(lang)
    intents = detect_intents(effective_query, safe_history, has_image, safe_farm)

    # Fetch live Shivar context deterministically
    live_cards, live_lines, used_sources, _best_rate = _build_live_context(
        intents=intents,
        lang=lang,
        farm_context=safe_farm,
        weather_provider=weather_provider,
        mandi_provider=mandi_provider,
        soil_provider=soil_provider,
    )

    # Retrieve grounded passages from unified 33-doc RAG v3
    should_embed = (client is None) if use_embeddings is None else use_embeddings
    citations: list[dict] = []
    retrieval_mode = "lexical"
    if clean_msg:
        citations, retrieval_mode = rag.retrieve(
            query=clean_msg,
            crop=intents["crop"] if not intents["needs_schemes"] else None,
            lang=lang,
            top_k=4,
            use_embeddings=should_embed,
        )
    if citations:
        if any(c["doc_id"].startswith("scheme-") for c in citations):
            if "schemes" not in used_sources:
                used_sources.append("schemes")
        if any(c["doc_id"] == "chalisgaon-soil-profile" for c in citations):
            if "soil" not in used_sources:
                used_sources.append("soil")
        if any(not c["doc_id"].startswith("scheme-") and c["doc_id"] != "chalisgaon-soil-profile" for c in citations):
            if "rag" not in used_sources:
                used_sources.append("rag")

    _h, docs, _chunks, _bm = rag._load_corpus()
    docs_by_id = {d["id"]: d for d in docs}
    ref_blocks: list[str] = []
    for idx, cite in enumerate(citations, start=1):
        doc = docs_by_id.get(cite["doc_id"])
        if not doc:
            continue
        ref_blocks.append(
            f"[Ref {idx}] ({doc['id']}) {doc['source_org']} — {doc['source_title']}\n"
            f"Summary: {doc['summary_en']}\n"
            f"Actions: {' ; '.join(doc.get('actions_en', []))}\n"
            f"Details: {doc['body']}\n"
            f"Note: {doc.get('dosage_note_en', '')}"
        )

    lang_rule = {
        "mr": "Respond strictly in simple everyday Marathi (मराठी), keeping standard English agro-shop active-ingredient/disease names in parentheses.",
        "hi": "Respond strictly in simple everyday Hindi (हिन्दी), keeping standard English agro-shop active-ingredient/disease names in parentheses.",
        "en": "Respond strictly in simple everyday English.",
    }[lang]

    history_block = "\n".join(
        f"{t['role'].upper()}: {t['text']}" for t in safe_history
    )
    prompt_parts = [lang_rule]
    if history_block:
        prompt_parts.append(f"Recent Conversation:\n{history_block}")
    if live_lines:
        prompt_parts.append("Live Shivar Farm Data:\n" + "\n".join(live_lines))
    prompt_parts.append(
        "Authoritative Reference Passages:\n"
        + ("\n\n".join(ref_blocks) if ref_blocks else "No matching reference passage found.")
    )
    if has_image:
        prompt_parts.append(
            "An image of the farmer's plant/field is attached. Inspect it carefully and populate `plant_assessment`."
        )
    else:
        prompt_parts.append("No image is attached; leave `plant_assessment` null.")
    prompt_parts.append(f"Farmer Message: {effective_query}")
    full_prompt = "\n\n".join(prompt_parts)

    is_real_client = client is None
    if client is None:
        api_key = scanner.load_gemini_api_key()
        if not api_key:
            raise scanner.ScanError(503, "missing_api_key", scanner.msg("missing_api_key", lang))
        client = rag._get_genai_client(api_key)

    contents: list = []
    if jpeg_bytes is not None:
        contents.append(types.Part.from_bytes(data=jpeg_bytes, mime_type="image/jpeg"))
    contents.append(full_prompt)

    model = scanner.get_scan_model()
    candidates = [model] + [m for m in scanner.FALLBACK_MODELS if m != model]
    config = types.GenerateContentConfig(
        system_instruction=_SYSTEM_INSTRUCTION,
        temperature=0.2,
        response_mime_type="application/json",
        response_schema=ChatResponseInternal,
    )

    response = None
    last_error: Optional[scanner.ScanError] = None
    t0 = time.perf_counter()
    used_model = model
    for idx, candidate in enumerate(candidates):
        if idx > 0 and is_real_client:
            time.sleep(0.35)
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
                last_error = scanner.ScanError(502, "model_not_found", scanner.msg("model_not_found", lang))
                continue
            if code in (401, 403):
                raise scanner.ScanError(503, "invalid_api_key", scanner.msg("invalid_api_key", lang))
            if code == 429:
                last_error = scanner.ScanError(503, "rate_limited", scanner.msg("rate_limited", lang))
                continue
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
        if isinstance(parsed, ChatResponseInternal):
            internal = parsed
        elif isinstance(parsed, dict):
            internal = ChatResponseInternal.model_validate(parsed)
        else:
            raw_text = getattr(response, "text", None)
            if not raw_text:
                raise ValueError("empty response")
            internal = ChatResponseInternal.model_validate(json.loads(raw_text))
    except (ValidationError, json.JSONDecodeError, ValueError, TypeError):
        raise scanner.ScanError(502, "upstream_error", scanner.msg("upstream_error", lang))

    plant_assessment_out: Optional[dict] = None
    answer_text = internal.answer.strip()
    if has_image and internal.plant_assessment is not None:
        pa = internal.plant_assessment
        if not pa.is_plant:
            plant_assessment_out = None
            answer_text = answer_text or _NOT_PLANT_MESSAGE[lang]
        else:
            conf = max(0, min(100, int(round(pa.confidence_pct))))
            conf_level = "High" if conf >= 80 else ("Medium" if conf >= 55 else "Low")
            plant_assessment_out = {
                "crop_name": pa.crop_name.strip(),
                "plant_health": pa.plant_health,
                "confidence_pct": conf,
                "confidence_level": conf_level,
                "uncertainty_note": pa.uncertainty_note.strip(),
                "diagnosis": pa.diagnosis.strip(),
                "why_it_happened": pa.why_it_happened.strip(),
                "water_advice": pa.water_advice.strip(),
                "fertilizer_advice": pa.fertilizer_advice.strip(),
            }
            # Merge ICAR/MPKV citations based on diagnosed crop + disease
            try:
                diag_query = f"{pa.crop_name} {pa.diagnosis} {pa.why_it_happened}"
                diag_cites, diag_mode = rag.retrieve(
                    query=diag_query,
                    crop=rag._normalize_crop(pa.crop_name),
                    lang=lang,
                    top_k=3,
                    use_embeddings=should_embed,
                )
                seen_ids = {c["doc_id"] for c in citations}
                for dc in diag_cites:
                    if dc["doc_id"] not in seen_ids:
                        citations.append(dc)
                        seen_ids.add(dc["doc_id"])
                if diag_cites and "rag" not in used_sources:
                    used_sources.append("rag")
                if not clean_msg:
                    retrieval_mode = diag_mode
            except Exception as e:
                print(f"[assistant] post-diagnosis rag lookup skipped: {e!r}", file=sys.stderr, flush=True)

    clean_citations = [
        {
            "doc_id": c["doc_id"],
            "source_org": c["source_org"],
            "source_title": c["source_title"],
            "title": c["title"],
            "crop": c["crop"],
            "topic": c["topic"],
            "snippet": c["snippet"],
            "url": c.get("url", ""),
        }
        for c in citations[:4]
    ]

    suggested_actions = _sanitize_actions(
        internal.suggested_actions, clean_citations, plant_assessment_out, lang
    )
    follow_ups = [f.strip()[:64] for f in internal.follow_up_chips if f and f.strip()][:3]
    action_steps = [s.strip() for s in internal.action_steps if s and s.strip()][:6]
    safety_note = internal.safety_note.strip()
    if (plant_assessment_out or action_steps) and not safety_note:
        safety_note = _DEFAULT_SAFETY[lang]

    elapsed_ms = (time.perf_counter() - t0) * 1000.0
    print(
        f"[assistant] model={used_model} lang={lang} img={has_image} "
        f"sources={used_sources} cites={len(clean_citations)} latency_ms={elapsed_ms:.0f}",
        file=sys.stderr,
        flush=True,
    )

    return {
        "message": clean_msg,
        "lang": lang,
        "answer": answer_text,
        "action_steps": action_steps,
        "safety_note": safety_note,
        "plant_assessment": plant_assessment_out,
        "live_cards": live_cards,
        "suggested_actions": suggested_actions,
        "follow_up_chips": follow_ups,
        "citations": clean_citations,
        "used_sources": used_sources,
        "retrieval_mode": retrieval_mode,
    }
