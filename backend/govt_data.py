"""Government Farmer Schemes + Jalgaon/Chalisgaon Soil & Rainfall Data Engine.

Combines:
- Curated trilingual Maharashtra & Central farmer schemes (`backend/knowledge/schemes.json`)
- Live Open-Meteo 30-day observed rainfall, soil moisture (%), and soil temperature (°C)
  cached locally in `backend/.cache/` (3-hour TTL, graceful stale fallback)
- Authoritative ICAR-NBSS&LUP / Soil Health Card profile for Chalisgaon taluka, Jalgaon
- IMD Jalgaon monthly normal rainfall calendar (Jan–Dec, ~680 mm annual normal)
"""
from __future__ import annotations

import json
import os
import time
import urllib.parse
import urllib.request
from datetime import datetime
from pathlib import Path
from typing import Optional

import circuit_breaker
import places

SCHEMES_PATH = Path(__file__).parent / "knowledge" / "schemes.json"
CACHE_DIR = Path(os.environ.get("SHIVAR_CACHE_DIR") or (Path(__file__).parent / ".cache"))
SOIL_RAIN_TTL = 3 * 3600  # 3 hours
ALLOWED_LANGS = ("mr", "hi", "en")
SCHEME_CATEGORIES = ("income", "irrigation", "insurance", "machinery", "horticulture")
OPEN_METEO_URL = "https://api.open-meteo.com/v1/forecast"

# IMD Jalgaon district monthly normal rainfall (mm, total ~680 mm)
_MONTHLY_NORMALS_MM = [
    (1, "Jan", "जाने", "जन", 4.0, "rabi"),
    (2, "Feb", "फेब्रु", "फ़र", 2.0, "rabi"),
    (3, "Mar", "मार्च", "मार्च", 4.0, "summer"),
    (4, "Apr", "एप्रिल", "अप्रै", 3.0, "summer"),
    (5, "May", "मे", "मई", 12.0, "summer"),
    (6, "Jun", "जून", "जून", 126.0, "kharif"),
    (7, "Jul", "जुलै", "जुला", 198.0, "kharif"),
    (8, "Aug", "ऑगस्ट", "अग", 162.0, "kharif"),
    (9, "Sep", "सप्टें", "सित", 112.0, "kharif"),
    (10, "Oct", "ऑक्टो", "अक्टू", 40.0, "rabi"),
    (11, "Nov", "नोव्हें", "नव", 12.0, "rabi"),
    (12, "Dec", "डिसें", "दिस", 5.0, "rabi"),
]


def get_schemes(lang: str = "mr", category: Optional[str] = None) -> dict:
    safe_lang = lang if lang in ALLOWED_LANGS else "mr"
    cat = (category or "").strip().lower()
    if cat in ("all", "any", ""):
        cat = ""

    raw = json.loads(SCHEMES_PATH.read_text(encoding="utf-8"))
    out: list[dict] = []
    for item in raw:
        if cat and item.get("category") != cat:
            continue
        out.append({
            "id": item["id"],
            "category": item["category"],
            "level": item["level"],
            "name": item.get(f"name_{safe_lang}") or item["name_en"],
            "benefit_badge": item.get(f"benefit_badge_{safe_lang}") or item["benefit_badge_en"],
            "deadline": item.get(f"deadline_{safe_lang}") or item["deadline_en"],
            "summary": item.get(f"summary_{safe_lang}") or item["summary_en"],
            "eligibility": item.get(f"eligibility_{safe_lang}") or item.get("eligibility_en", []),
            "documents": item.get(f"documents_{safe_lang}") or item.get("documents_en", []),
            "apply_steps": item.get(f"apply_steps_{safe_lang}") or item.get("apply_steps_en", []),
            "portal_url": item.get("portal_url", ""),
            "helpline": item.get("helpline", ""),
            "tags": item.get("tags", []),
        })
    return {
        "version": "1.0",
        "count": len(out),
        "schemes": out,
    }


def _fetch_open_meteo_soil_rain(lat: float, lon: float) -> dict:
    params = urllib.parse.urlencode({
        "latitude": f"{lat:.2f}",
        "longitude": f"{lon:.2f}",
        "daily": "precipitation_sum",
        "hourly": "soil_temperature_0cm,soil_moisture_0_to_1cm",
        "past_days": "30",
        "forecast_days": "1",
        "timezone": "Asia/Kolkata",
    })
    req = urllib.request.Request(
        f"{OPEN_METEO_URL}?{params}",
        headers={"User-Agent": "KrishiMitra/1.0 (open-source farmer app)"},
    )
    with urllib.request.urlopen(req, timeout=15) as resp:
        data = json.load(resp)

    precip = (data.get("daily") or {}).get("precipitation_sum") or []
    rain_30d_mm = round(sum(float(x) for x in precip if x is not None), 1)

    hourly = data.get("hourly") or {}
    sm_vals = [float(x) for x in (hourly.get("soil_moisture_0_to_1cm") or []) if x is not None]
    st_vals = [float(x) for x in (hourly.get("soil_temperature_0cm") or []) if x is not None]
    soil_moisture_pct = round(sm_vals[-1] * 100.0, 1) if sm_vals else None
    soil_temp_c = round(st_vals[-1], 1) if st_vals else None

    return {
        "rain_30d_mm": rain_30d_mm,
        "soil_moisture_pct": soil_moisture_pct,
        "soil_temp_c": soil_temp_c,
        "fetched_at": int(time.time()),
    }


def _cached_live_metrics(lat: float, lon: float) -> tuple[dict, bool]:
    CACHE_DIR.mkdir(parents=True, exist_ok=True)
    cache_file = CACHE_DIR / f"soil_rain_{lat:.2f}_{lon:.2f}.json"
    cached = None
    if cache_file.exists():
        try:
            cached = json.loads(cache_file.read_text(encoding="utf-8"))
            if (time.time() - cache_file.stat().st_mtime) <= SOIL_RAIN_TTL:
                return cached, True
        except Exception:
            cached = None

    try:
        fresh = circuit_breaker.get_breaker(
            "open_meteo_soil", failure_threshold=3, recovery_timeout_sec=300.0
        ).call(_fetch_open_meteo_soil_rain, lat, lon)
        cache_file.write_text(json.dumps(fresh), encoding="utf-8")
        return fresh, False
    except Exception:
        if cached is not None:
            return cached, True
        return {
            "rain_30d_mm": 0.0,
            "soil_moisture_pct": None,
            "soil_temp_c": None,
            "fetched_at": int(time.time()),
        }, True


def _build_soil_profile(lang: str) -> dict:
    region = {
        "mr": "वाडे, चाळीसगाव तालुका (जळगाव जिल्हा)",
        "hi": "वाडे, चालीसगांव तहसील (जलगांव जिला)",
        "en": "Wade, Chalisgaon Taluka (Jalgaon District)",
    }[lang]
    soil_type = {
        "mr": "मध्यम ते खोल काळी कसदार माती (Vertisol)",
        "hi": "मध्यम से गहरी काली कपास मिट्टी (Vertisol)",
        "en": "Medium-to-Deep Black Cotton Soil (Vertisol)",
    }[lang]
    source = {
        "mr": "ICAR-NBSS&LUP व मृदा आरोग्य पत्रिका (जळगाव)",
        "hi": "ICAR-NBSS&LUP एवं मृदा स्वास्थ्य कार्ड (जलगांव)",
        "en": "ICAR-NBSS&LUP & Soil Health Card (Jalgaon)",
    }[lang]

    nutrients = [
        {
            "nutrient": {"mr": "सेंद्रिय कर्ब (OC)", "hi": "जैविक कार्बन (OC)", "en": "Organic Carbon"}[lang],
            "level": {"mr": "कमी–मध्यम", "hi": "कम–मध्यम", "en": "Low–Medium"}[lang],
            "status": "low",
        },
        {
            "nutrient": {"mr": "नत्र (N)", "hi": "नाइट्रोजन (N)", "en": "Nitrogen (N)"}[lang],
            "level": {"mr": "कमी", "hi": "कम", "en": "Low"}[lang],
            "status": "low",
        },
        {
            "nutrient": {"mr": "स्फुरद (P)", "hi": "फॉस्फोरस (P)", "en": "Phosphorus (P)"}[lang],
            "level": {"mr": "कमी–मध्यम", "hi": "कम–मध्यम", "en": "Low–Medium"}[lang],
            "status": "medium",
        },
        {
            "nutrient": {"mr": "पालाश (K)", "hi": "पोटाश (K)", "en": "Potash (K)"}[lang],
            "level": {"mr": "भरपूर", "hi": "अधिक", "en": "High"}[lang],
            "status": "high",
        },
        {
            "nutrient": {"mr": "झिंक (Zn)", "hi": "जिंक (Zn)", "en": "Zinc (Zn)"}[lang],
            "level": {"mr": "कमतरता शक्य", "hi": "कमी संभावित", "en": "Watch / Low"}[lang],
            "status": "low",
        },
        {
            "nutrient": {"mr": "लोह (Fe)", "hi": "लौह (Fe)", "en": "Iron (Fe)"}[lang],
            "level": {"mr": "कमतरता शक्य", "hi": "कमी संभावित", "en": "Watch / Low"}[lang],
            "status": "medium",
        },
    ]

    tips = {
        "mr": [
            "काळ्या मातीचा पोत सुधारण्यासाठी दरवर्षी एकरी ४–५ टन कुजलेले शेणखत किंवा गांडूळ खत वापरा.",
            "जळगावच्या मातीत सामू (pH 7.4–8.2) जास्त असल्याने केळी/मक्यासाठी झिंक व फेरस सल्फेटचा गरजेनुसार वापर करा.",
            "अति पाणी साचू नये म्हणून सरी-वरंबा किंवा ठिबक सिंचन पद्धतीचा अवलंब करा.",
            "दर ३ वर्षांनी KVK जळगाव किंवा तालुका प्रयोगशाळेतून माती परीक्षण करून अचूक खत मात्रा ठरवा.",
        ],
        "hi": [
            "काली मिट्टी की उर्वरता बढ़ाने हेतु हर साल 4–5 टन सड़ी गोबर खाद या वर्मीकम्पोस्ट डालें।",
            "मिट्टी का पीएच (7.4–8.2) अधिक होने के कारण केला/मक्का में आवश्यकतानुसार जिंक व आयरन सल्फेट दें।",
            "जलभराव रोकने के लिए मेड़-नाली या ड्रिप सिंचाई प्रणाली अपनाएं।",
            "हर 3 साल में KVK जलगांव से मिट्टी जांच कराकर सटीक खाद मात्रा तय करें।",
        ],
        "en": [
            "Add 4–5 tons/acre well-decomposed FYM or vermicompost yearly to lift organic carbon in black cotton soils.",
            "With alkaline pH (7.4–8.2), watch for Zinc and Iron chlorosis in banana, onion, and maize.",
            "Prefer drip irrigation and raised beds to prevent waterlogging in deep Vertisols.",
            "Test plot soil every 3 years via Soil Health Card / KVK Jalgaon to cut wasted fertilizer spend.",
        ],
    }[lang]

    return {
        "region": region,
        "soil_type": soil_type,
        "ph_range": "7.4 – 8.2",
        "source": source,
        "portal_url": "https://soilhealth.dac.gov.in/",
        "nutrients": nutrients,
        "tips": tips,
    }


def _moisture_advisory(moisture_pct: Optional[float], rain_30d_mm: float, lang: str) -> tuple[str, str]:
    if moisture_pct is None:
        status = "optimal"
        text = {
            "mr": "सध्याची ओलावा पातळी उपलब्ध नाही — ठिबक सुरू करण्यापूर्वी जमिनीत हाताने ओल तपासा.",
            "hi": "नमी डेटा अभी उपलब्ध नहीं है — सिंचाई से पहले मिट्टी में हाथ से नमी जांचें।",
            "en": "Live moisture unavailable — check root-zone soil moisture by hand before irrigating.",
        }[lang]
        return status, text

    if moisture_pct < 18.0:
        status = "dry"
        text = {
            "mr": f"मातीचा वरचा थर कोरडा आहे ({moisture_pct}%). केळी व भाजीपाला पिकांना हलके नियमित ठिबक पाणी व मल्चिंग उपयुक्त ठरेल.",
            "hi": f"मिट्टी की ऊपरी परत सूखी है ({moisture_pct}%)। केला व सब्जी फसलों को हल्की नियमित ड्रिप सिंचाई दें।",
            "en": f"Topsoil is dry ({moisture_pct}%). Schedule light regular drip irrigation and keep mulch cover on banana/vegetable beds.",
        }[lang]
    elif moisture_pct > 36.0 or rain_30d_mm >= 120.0:
        status = "wet"
        text = {
            "mr": f"जमिनीत भरपूर ओल आहे ({moisture_pct}%). पाणी देणे कमी करा व निचऱ्याच्या चाऱ्या स्वच्छ ठेवा जेणेकरून मूळकुज टळेल.",
            "hi": f"मिट्टी में अधिक नमी है ({moisture_pct}%)। सिंचाई रोकें और जल निकासी नालियां साफ रखें।",
            "en": f"Soil moisture is high ({moisture_pct}%). Pause extra watering and clear drainage furrows to prevent root rot.",
        }[lang]
    else:
        status = "optimal"
        text = {
            "mr": f"मातीतील ओलावा सध्या योग्य पातळीवर आहे ({moisture_pct}%). वाढीच्या टप्प्यानुसार नेहमीचे ठिबक वेळापत्रक सुरू ठेवा.",
            "hi": f"मिट्टी की नमी अभी संतुलित है ({moisture_pct}%)। फसल अवस्था अनुसार सामान्य ड्रिप समय-सारणी जारी रखें।",
            "en": f"Soil moisture is optimal ({moisture_pct}%). Continue normal stage-wise drip irrigation schedule.",
        }[lang]
    return status, text


def get_soil_rainfall(
    lat: float = places.WADE_LAT,
    lon: float = places.WADE_LON,
    lang: str = "mr",
) -> dict:
    safe_lang = lang if lang in ALLOWED_LANGS else "mr"
    live, is_cached = _cached_live_metrics(lat, lon)
    moisture_pct = live.get("soil_moisture_pct")
    rain_30d_mm = float(live.get("rain_30d_mm") or 0.0)
    status, advisory = _moisture_advisory(moisture_pct, rain_30d_mm, safe_lang)

    label_idx = {"en": 1, "mr": 2, "hi": 3}[safe_lang]
    monthly = [
        {
            "month": row[0],
            "label": row[label_idx],
            "normal_mm": row[4],
            "season": row[5],
        }
        for row in _MONTHLY_NORMALS_MM
    ]
    annual_normal = round(sum(row[4] for row in _MONTHLY_NORMALS_MM), 1)
    region = {
        "mr": "वाडे, चाळीसगाव · जळगाव",
        "hi": "वाडे, चालीसगांव · जलगांव",
        "en": "Wade, Chalisgaon · Jalgaon",
    }[safe_lang]

    return {
        "region": region,
        "rain_30d_mm": rain_30d_mm,
        "annual_normal_mm": annual_normal,
        "soil_moisture_pct": moisture_pct,
        "soil_temp_c": live.get("soil_temp_c"),
        "moisture_status": status,
        "field_advisory": advisory,
        "current_month": datetime.now().month,
        "soil": _build_soil_profile(safe_lang),
        "monthly_normals": monthly,
        "cached": is_cached,
        "offline": False,
    }
