"""7-day agricultural weather & NASA POWER satellite intelligence engine.

Combines:
- Open-Meteo (free, keyless) for 7-day forecast, hourly spray windows, and FAO-56 ET0
  evapotranspiration (daily crop water loss in mm/day).
- NASA POWER Agroclimatology (MERRA-2 / CERES, free, keyless) for observed satellite
  root-zone soil wetness (GWETROOT, 0-100 cm), topsoil wetness (GWETTOP, 0-5 cm),
  solar crop photosynthesis energy (ALLSKY_SFC_SW_DWN, MJ/m^2/day), bias-corrected
  30-day rainfall (PRECTOTCORR), and relative humidity (RH2M).

Default location: Wade / Chalisgaon, Jalgaon (20.46 N, 75.01 E).
"""
from __future__ import annotations

import argparse
import json
import os
import sys
import time
import urllib.parse
import urllib.request
from datetime import datetime, timedelta, timezone
from pathlib import Path
from typing import Optional

import circuit_breaker
from places import WADE_LAT, WADE_LON

OPEN_METEO = "https://api.open-meteo.com/v1/forecast"
NASA_POWER = "https://power.larc.nasa.gov/api/temporal/daily/point"
CACHE_DIR = Path(os.environ.get("SHIVAR_CACHE_DIR") or (Path(__file__).parent / ".cache"))
NASA_TTL_SEC = 12 * 3600  # 12 hours (satellite reanalysis updates daily)

# IMD Jalgaon district monthly normal rainfall (mm, ~680 mm annual normal)
_IMD_MONTHLY_NORMALS_MM = {
    1: 4.0,
    2: 2.0,
    3: 4.0,
    4: 3.0,
    5: 12.0,
    6: 126.0,
    7: 198.0,
    8: 162.0,
    9: 112.0,
    10: 40.0,
    11: 12.0,
    12: 5.0,
}

ADVISORY = {
    "en": {
        "rain": "Rain likely — avoid spraying pesticides/fertilizer",
        "wind": "High wind — avoid spraying (drift risk)",
        "ok": "Good window for spraying & field work",
    },
    "hi": {
        "rain": "बारिश की संभावना — छिड़काव न करें",
        "wind": "तेज़ हवा — छिड़काव टालें",
        "ok": "छिड़काव और खेती के लिए अच्छा समय",
    },
    "mr": {
        "rain": "पावसाची शक्यता — फवारणी टाळा",
        "wind": "जोराचा वारा — फवारणी टाळा",
        "ok": "फवारणी व शेतीच्या कामासाठी योग्य हवामान",
    },
}

_SHIFT_DEFS = (
    ("morning", (6, 10), "6–10 AM", {"mr": "सकाळ", "hi": "सुबह", "en": "Morning"}),
    ("midday", (11, 15), "11–3 PM", {"mr": "दुपार", "hi": "दोपहर", "en": "Midday"}),
    ("evening", (16, 19), "4–7 PM", {"mr": "संध्याकाळ", "hi": "शाम", "en": "Evening"}),
)


def _valid_nasa_series(raw_dict: dict) -> list[tuple[str, float]]:
    """Return sorted (YYYYMMDD, value) pairs filtering out -999.0 missing sentinels."""
    out: list[tuple[str, float]] = []
    if not isinstance(raw_dict, dict):
        return out
    for k in sorted(raw_dict.keys()):
        try:
            v = float(raw_dict[k])
        except (TypeError, ValueError):
            continue
        if v <= -900.0:
            continue
        out.append((k, v))
    return out


def _fmt_yyyymmdd(key: str) -> str:
    if len(key) == 8 and key.isdigit():
        return f"{key[0:4]}-{key[4:6]}-{key[6:8]}"
    return key


def _imd_normal_30d_mm(ref_date: datetime) -> float:
    """Compute approximate 30-day IMD normal rainfall for Jalgaon ending on ref_date."""
    total = 0.0
    for delta in range(30):
        d = ref_date - timedelta(days=delta)
        month_norm = _IMD_MONTHLY_NORMALS_MM.get(d.month, 5.0)
        # Approximate days per month without calendar edge cases
        days_in_m = 28.0 if d.month == 2 else (30.0 if d.month in (4, 6, 9, 11) else 31.0)
        total += month_norm / days_in_m
    return round(total, 1)


def parse_nasa_agro_payload(raw: dict, ref_date: Optional[datetime] = None) -> Optional[dict]:
    """Parse NASA POWER daily point JSON into a clean Shivar agro snapshot."""
    params = ((raw or {}).get("properties") or {}).get("parameter") or {}
    gwetroot = _valid_nasa_series(params.get("GWETROOT") or {})
    gwettop = _valid_nasa_series(params.get("GWETTOP") or {})
    solar = _valid_nasa_series(params.get("ALLSKY_SFC_SW_DWN") or {})
    precip = _valid_nasa_series(params.get("PRECTOTCORR") or {})
    rh = _valid_nasa_series(params.get("RH2M") or {})

    if not (gwetroot or gwettop or solar or precip):
        return None

    obs_key = (
        gwetroot[-1][0]
        if gwetroot
        else (gwettop[-1][0] if gwettop else (solar[-1][0] if solar else precip[-1][0]))
    )
    obs_date = _fmt_yyyymmdd(obs_key)
    root_wet = round(max(0.0, min(100.0, gwetroot[-1][1] * 100.0)), 1) if gwetroot else None
    top_wet = round(max(0.0, min(100.0, gwettop[-1][1] * 100.0)), 1) if gwettop else None

    recent_solar = [v for _, v in solar[-7:]]
    solar_mean = round(sum(recent_solar) / len(recent_solar), 1) if recent_solar else None
    rh_val = round(max(0.0, min(100.0, rh[-1][1])), 0) if rh else None
    rain_30d = round(sum(max(0.0, v) for _, v in precip[-30:]), 1) if precip else 0.0
    now_dt = ref_date or datetime.now(timezone.utc)

    return {
        "source": "NASA POWER · MERRA-2 / CERES",
        "obs_date": obs_date,
        "root_zone_wetness_pct": root_wet,
        "topsoil_wetness_pct": top_wet,
        "solar_mj_m2": solar_mean,
        "rain_30d_mm": rain_30d,
        "imd_normal_30d_mm": _imd_normal_30d_mm(now_dt),
        "rh_pct": rh_val,
    }


def fetch_nasa_agro(lat: float = WADE_LAT, lon: float = WADE_LON) -> Optional[dict]:
    """Fetch observed NASA POWER agroclimatology satellite metrics (keyless)."""
    today_utc = datetime.now(timezone.utc)
    start_utc = today_utc - timedelta(days=32)
    params = {
        "parameters": "PRECTOTCORR,GWETROOT,GWETTOP,ALLSKY_SFC_SW_DWN,RH2M",
        "community": "AG",
        "longitude": f"{lon:.2f}",
        "latitude": f"{lat:.2f}",
        "start": start_utc.strftime("%Y%m%d"),
        "end": today_utc.strftime("%Y%m%d"),
        "format": "JSON",
    }
    url = NASA_POWER + "?" + urllib.parse.urlencode(params)
    req = urllib.request.Request(url, headers={"User-Agent": "KrishiMitra/1.0"})
    with urllib.request.urlopen(req, timeout=8) as resp:
        raw = json.load(resp)
    return parse_nasa_agro_payload(raw, ref_date=today_utc)


def get_nasa_agro_cached(lat: float = WADE_LAT, lon: float = WADE_LON) -> Optional[dict]:
    """Return NASA POWER snapshot with 12h disk cache, circuit breaker & graceful None fallback."""
    cache_dir = Path(os.environ.get("SHIVAR_CACHE_DIR") or CACHE_DIR)
    cache_file = cache_dir / f"nasa_agro_{lat:.2f}_{lon:.2f}.json"
    cached: Optional[dict] = None
    if cache_file.exists():
        try:
            age = time.time() - cache_file.stat().st_mtime
            cached = json.loads(cache_file.read_text(encoding="utf-8"))
            if isinstance(cached, dict) and age <= NASA_TTL_SEC:
                return cached
        except Exception:
            cached = None

    try:
        fresh = circuit_breaker.get_breaker(
            "nasa_power", failure_threshold=3, recovery_timeout_sec=300.0
        ).call(fetch_nasa_agro, lat=lat, lon=lon)
        if fresh is not None:
            cache_dir.mkdir(parents=True, exist_ok=True)
            cache_file.write_text(json.dumps(fresh, ensure_ascii=False), encoding="utf-8")
            return fresh
    except Exception:
        pass
    return cached


def _classify_shift(
    temp_c: float,
    wind_kmh: float,
    rain_prob_pct: int,
    humidity_pct: float,
    lang: str,
) -> tuple[str, str]:
    reasons = {
        "en": {
            "rain": "Rain wash-off risk",
            "wind": "High wind drift",
            "hot": "Extreme heat scorch",
            "caution_heat": "Warm evaporation",
            "caution_wind": "Moderate breeze",
            "caution_dry": "Dry air loss",
            "ideal": "Calm & best uptake",
        },
        "hi": {
            "rain": "बारिश से धुलने का खतरा",
            "wind": "तेज़ हवा से बहाव",
            "hot": "तेज़ धूप व झुलसन",
            "caution_heat": "गर्मी से वाष्पीकरण",
            "caution_wind": "मध्यम हवा",
            "caution_dry": "शुष्क हवा",
            "ideal": "शांत व उत्तम अवशोषण",
        },
        "mr": {
            "rain": "पावसाने धुऊन जाईल",
            "wind": "वाऱ्याने औषध उडेल",
            "hot": "कडक उन्हात पानं जळतील",
            "caution_heat": "उन्हाने बाष्पीभवन",
            "caution_wind": "मध्यम वारा",
            "caution_dry": "कोरडी हवा",
            "ideal": "शांत व उत्तम शोषण",
        },
    }
    r = reasons.get(lang, reasons["en"])
    if rain_prob_pct >= 40:
        return "avoid", r["rain"]
    if wind_kmh >= 18.0:
        return "avoid", r["wind"]
    if temp_c >= 36.0:
        return "avoid", r["hot"]
    if temp_c >= 31.5:
        return "caution", r["caution_heat"]
    if wind_kmh >= 14.0:
        return "caution", r["caution_wind"]
    if humidity_pct < 32.0:
        return "caution", r["caution_dry"]
    return "ideal", r["ideal"]


def _build_spray_windows(raw_hourly: dict, today: dict, lang: str) -> tuple[list[dict], str]:
    times = raw_hourly.get("time") or []
    temps = raw_hourly.get("temperature_2m") or []
    hums = raw_hourly.get("relative_humidity_2m") or []
    rains = raw_hourly.get("precipitation_probability") or []
    winds = raw_hourly.get("wind_speed_10m") or []

    today_str = today.get("date", "")
    hour_rows: dict[int, tuple[float, float, int, float]] = {}
    for i, ts in enumerate(times):
        if not isinstance(ts, str) or not ts.startswith(today_str) or "T" not in ts:
            continue
        try:
            hr = int(ts.split("T", 1)[1].split(":", 1)[0])
        except ValueError:
            continue
        t_val = float(temps[i]) if i < len(temps) and temps[i] is not None else float(today["temp_max"])
        h_val = float(hums[i]) if i < len(hums) and hums[i] is not None else 50.0
        r_val = int(rains[i]) if i < len(rains) and rains[i] is not None else int(today["rain_prob_pct"])
        w_val = float(winds[i]) if i < len(winds) and winds[i] is not None else float(today["wind_max_kmh"])
        hour_rows[hr] = (t_val, h_val, r_val, w_val)

    slots: list[dict] = []
    for slot_id, (hr_start, hr_end), time_range, labels in _SHIFT_DEFS:
        picks = [hour_rows[h] for h in range(hr_start, hr_end + 1) if h in hour_rows]
        if picks:
            avg_t = round(sum(p[0] for p in picks) / len(picks), 1)
            avg_h = round(sum(p[1] for p in picks) / len(picks), 0)
            max_r = max(p[2] for p in picks)
            max_w = round(max(p[3] for p in picks), 1)
        else:
            # Sensible fallback derived from today's daily range if hourly missing
            if slot_id == "morning":
                avg_t = round(today["temp_min"] + (today["temp_max"] - today["temp_min"]) * 0.35, 1)
                avg_h = 62.0
                max_w = round(today["wind_max_kmh"] * 0.65, 1)
            elif slot_id == "midday":
                avg_t = round(today["temp_max"], 1)
                avg_h = 36.0
                max_w = round(today["wind_max_kmh"], 1)
            else:
                avg_t = round(today["temp_min"] + (today["temp_max"] - today["temp_min"]) * 0.65, 1)
                avg_h = 48.0
                max_w = round(today["wind_max_kmh"] * 0.8, 1)
            max_r = int(today["rain_prob_pct"])

        status, reason = _classify_shift(avg_t, max_w, max_r, avg_h, lang)
        slots.append({
            "slot": slot_id,
            "label": labels.get(lang, labels["en"]),
            "time_range": time_range,
            "status": status,
            "temp_c": avg_t,
            "wind_kmh": max_w,
            "rain_prob_pct": int(max_r),
            "humidity_pct": float(avg_h),
            "reason": reason,
        })

    ideal_slots = [s for s in slots if s["status"] == "ideal"]
    caution_slots = [s for s in slots if s["status"] == "caution"]
    if ideal_slots:
        names = " / ".join(f"{s['label']} ({s['time_range']})" for s in ideal_slots)
        summary = {
            "mr": f"आजची सर्वोत्तम फवारणी वेळ: {names}",
            "hi": f"आज छिड़काव का सर्वोत्तम समय: {names}",
            "en": f"Best spray window today: {names}",
        }.get(lang, f"Best spray window today: {names}")
    elif caution_slots:
        names = " / ".join(f"{s['label']} ({s['time_range']})" for s in caution_slots)
        summary = {
            "mr": f"सावधपणे फवारणी करा (फक्त {names})",
            "hi": f"सावधानी से छिड़काव करें (केवल {names})",
            "en": f"Spray with caution only during {names}",
        }.get(lang, f"Spray with caution only during {names}")
    else:
        summary = {
            "mr": "आज तीनही सत्रांत फवारणीसाठी हवामान प्रतिकूल आहे — उद्या सकाळी तपासा.",
            "hi": "आज तीनों सत्रों में छिड़काव प्रतिकूल है — कल सुबह जांचें।",
            "en": "Conditions are unsuitable for spraying all day — recheck tomorrow morning.",
        }.get(lang, "Conditions are unsuitable for spraying all day — recheck tomorrow morning.")

    return slots, summary


def _build_water_budget(days: list[dict], nasa: Optional[dict], lang: str) -> dict:
    today = days[0] if days else {"et0_mm": 0.0, "rain_mm": 0.0}
    today_et0 = round(float(today.get("et0_mm") or 0.0), 1)
    today_rain = round(float(today.get("rain_mm") or 0.0), 1)
    week_rain = round(sum(float(d.get("rain_mm") or 0.0) for d in days), 1)
    week_et0 = round(sum(float(d.get("et0_mm") or 0.0) for d in days), 1)
    net_balance = round(week_rain - week_et0, 1)

    root_wet = nasa.get("root_zone_wetness_pct") if isinstance(nasa, dict) else None
    effective_need = max(0.0, today_et0 - today_rain)

    if (root_wet is not None and root_wet >= 78.0) or effective_need <= 0.3:
        drip_hours = 0.0
    else:
        base_hours = effective_need / 2.2  # standard Jalgaon inline drip delivery (mm/hr)
        if root_wet is not None and root_wet <= 35.0:
            base_hours *= 1.15
        drip_hours = round(max(0.5, min(6.0, base_hours)), 1)

    if drip_hours == 0.0:
        advice = {
            "mr": "मुळांच्या पातळीवर पुरेसा ओलावा/पाऊस आहे — आज ठिबक सिंचन थांबवा.",
            "hi": "जड़ क्षेत्र में पर्याप्त नमी/बारिश है — आज ड्रिप सिंचाई रोकें।",
            "en": "Root-zone moisture or rain is sufficient today — pause drip irrigation.",
        }.get(lang, "Root-zone moisture or rain is sufficient today — pause drip irrigation.")
    elif root_wet is not None and root_wet <= 38.0:
        advice = {
            "mr": f"NASA उपग्रह डेटानुसार मुळांशी ओलावा कमी ({root_wet:.0f}%) आहे — आज {drip_hours:.1f} तास ठिबक चालवा.",
            "hi": f"NASA सैटेलाइट अनुसार जड़ नमी कम ({root_wet:.0f}%) है — आज {drip_hours:.1f} घंटे ड्रिप चलाएं।",
            "en": f"NASA root-zone wetness is low ({root_wet:.0f}%) — run drip about {drip_hours:.1f} hrs today.",
        }.get(lang, f"NASA root-zone wetness is low ({root_wet:.0f}%) — run drip about {drip_hours:.1f} hrs today.")
    else:
        advice = {
            "mr": f"आज पिकाची पाण्याची गरज {today_et0:.1f} मिमी — साधारण {drip_hours:.1f} तास ठिबक सिंचन पुरेसे राहील.",
            "hi": f"आज फसल की पानी मांग {today_et0:.1f} मिमी — लगभग {drip_hours:.1f} घंटे ड्रिप सिंचाई पर्याप्त है।",
            "en": f"Today's crop water loss is {today_et0:.1f} mm — run drip about {drip_hours:.1f} hrs.",
        }.get(lang, f"Today's crop water loss is {today_et0:.1f} mm — run drip about {drip_hours:.1f} hrs.")

    return {
        "today_et0_mm": today_et0,
        "week_rain_mm": week_rain,
        "week_et0_mm": week_et0,
        "net_balance_mm": net_balance,
        "drip_hours_today": drip_hours,
        "advice": advice,
    }


def _build_disease_radar(
    today: dict,
    spray_windows: list[dict],
    nasa: Optional[dict],
    lang: str,
) -> dict:
    tmax = float(today.get("temp_max") or 0.0)
    tmin = float(today.get("temp_min") or 0.0)
    rain_p = int(today.get("rain_prob_pct") or 0)
    diurnal_swing = tmax - tmin

    hourly_rhs = [float(s.get("humidity_pct") or 0.0) for s in spray_windows if s.get("humidity_pct")]
    avg_rh = sum(hourly_rhs) / len(hourly_rhs) if hourly_rhs else 50.0
    nasa_rh = nasa.get("rh_pct") if isinstance(nasa, dict) else None
    solar = nasa.get("solar_mj_m2") if isinstance(nasa, dict) else None
    effective_rh = max(avg_rh, float(nasa_rh)) if nasa_rh is not None else avg_rh

    # 1) Fungal blight / Sigatoka / Purple Blotch
    if rain_p >= 50 or (solar is not None and solar < 14.5 and effective_rh >= 65.0) or effective_rh >= 78.0:
        return {
            "risk_key": "fungal_blight",
            "level": "high" if (rain_p >= 60 or effective_rh >= 82.0) else "moderate",
            "title": {
                "mr": "बुरशीजन्य करपा व सिगाटोका धोका",
                "hi": "फफूंद झुलसा व सिगाटोका खतरा",
                "en": "Fungal Blight & Sigatoka Risk",
            }.get(lang, "Fungal Blight & Sigatoka Risk"),
            "crops": {
                "mr": "केळी · कांदा · टोमॅटो",
                "hi": "केला · प्याज · टमाटर",
                "en": "Banana · Onion · Tomato",
            }.get(lang, "Banana · Onion · Tomato"),
            "summary": {
                "mr": "जास्त आर्द्रता व कमी सूर्यप्रकाशामुळे पानांवरील बुरशी वेगाने वाढू शकते.",
                "hi": "अधिक नमी व कम धूप से पत्तियों पर फफूंद तेजी से फैल सकती है।",
                "en": "High humidity and lower sunlight favor rapid leaf-spot and blight spread.",
            }.get(lang, "High humidity and lower sunlight favor rapid leaf-spot and blight spread."),
            "action_tip": {
                "mr": "पानांवर पाणी उडू देऊ नका आणि तळाची जुनी खराब पाने काढून संरक्षणात्मक फवारणीची तयारी ठेवा.",
                "hi": "पत्तियों पर पानी न पड़ने दें और नीचे की खराब पत्तियां हटाकर सुरक्षात्मक स्प्रे तैयार रखें।",
                "en": "Avoid wet foliage, remove lower infected leaves, and keep a preventive fungicide plan ready.",
            }.get(lang, "Avoid wet foliage, remove lower infected leaves, and keep a preventive fungicide plan ready."),
        }

    # 2) Dry-heat sucking pests (Thrips / Whitefly / Mites)
    if tmax >= 33.0 and effective_rh < 45.0 and rain_p < 20:
        return {
            "risk_key": "sucking_pests",
            "level": "high" if tmax >= 36.5 else "moderate",
            "title": {
                "mr": "फुलकिडे व रसशोषक किडींचा धोका",
                "hi": "थ्रिप्स व रसचूसक कीट खतरा",
                "en": "Thrips & Whitefly Risk",
            }.get(lang, "Thrips & Whitefly Risk"),
            "crops": {
                "mr": "कांदा · कापूस · टोमॅटो",
                "hi": "प्याज · कपास · टमाटर",
                "en": "Onion · Cotton · Tomato",
            }.get(lang, "Onion · Cotton · Tomato"),
            "summary": {
                "mr": "कोरड्या उष्णतेमुळे रसशोषक किडींची संख्या झपाट्याने वाढण्याची शक्यता आहे.",
                "hi": "शुष्क गर्मी से थ्रिप्स व सफेद मक्खी तेजी से बढ़ सकते हैं।",
                "en": "Hot, dry air accelerates thrips, whitefly, and mite populations.",
            }.get(lang, "Hot, dry air accelerates thrips, whitefly, and mite populations."),
            "action_tip": {
                "mr": "पिवळे/निळे चिकट सापळे लावा व सकाळी पानांच्या खालच्या बाजूची तपासणी करा.",
                "hi": "पीले/नीले चिपचिपे ट्रैप लगाएं और सुबह पत्तियों के निचले हिस्से की जांच करें।",
                "en": "Set yellow/blue sticky traps and scout leaf undersides early morning.",
            }.get(lang, "Set yellow/blue sticky traps and scout leaf undersides early morning."),
        }

    # 3) Cool-night morning dew / powdery mildew
    if diurnal_swing >= 14.0 and tmin <= 15.5:
        return {
            "risk_key": "dew_mildew",
            "level": "moderate",
            "title": {
                "mr": "दवबिंदू व भुरीचा धोका",
                "hi": "सुबह की ओस व चूर्णी फफूंद खतरा",
                "en": "Morning Dew & Mildew Watch",
            }.get(lang, "Morning Dew & Mildew Watch"),
            "crops": {
                "mr": "कांदा · टोमॅटो · केळी",
                "hi": "प्याज · टमाटर · केला",
                "en": "Onion · Tomato · Banana",
            }.get(lang, "Onion · Tomato · Banana"),
            "summary": {
                "mr": f"थंड रात्र ({tmin:.0f}°C) व उबदार दिवसातील फरकामुळे पहाटे जास्त दव साचू शकतो.",
                "hi": f"ठंडी रात ({tmin:.0f}°C) और गर्म दिन के अंतर से सुबह अधिक ओस जम सकती है।",
                "en": f"Cool nights ({tmin:.0f}°C) with warm days trigger heavy morning dew on leaves.",
            }.get(lang, f"Cool nights ({tmin:.0f}°C) with warm days trigger heavy morning dew on leaves."),
            "action_tip": {
                "mr": "फवारणी सकाळचे दव सुकल्यावरच (७ नंतर) आणि स्टिकरसह करा.",
                "hi": "छिड़काव सुबह की ओस सूखने के बाद (7 बजे के बाद) स्टिकर मिलाकर करें।",
                "en": "Apply sprays only after morning dew dries (after 7 AM) with a sticker.",
            }.get(lang, "Apply sprays only after morning dew dries (after 7 AM) with a sticker."),
        }

    # 4) Favorable balanced microclimate
    return {
        "risk_key": "favorable",
        "level": "low",
        "title": {
            "mr": "कमी रोग व कीड दबाव",
            "hi": "कम रोग व कीट दबाव",
            "en": "Low Disease & Pest Pressure",
        }.get(lang, "Low Disease & Pest Pressure"),
        "crops": {
            "mr": "सर्व पिके",
            "hi": "सभी फसलें",
            "en": "All Crops",
        }.get(lang, "All Crops"),
        "summary": {
            "mr": "सध्याचे हवामान व सूर्यप्रकाश पिकांच्या प्रकाशसंश्लेषणासाठी संतुलित व पोषक आहे.",
            "hi": "वर्तमान मौसम और धूप फसल की बढ़वार और प्रकाश संश्लेषण के लिए अनुकूल हैं।",
            "en": "Balanced temperature and sunlight support healthy crop photosynthesis.",
        }.get(lang, "Balanced temperature and sunlight support healthy crop photosynthesis."),
        "action_tip": {
            "mr": "नियमित शेतीची कामे, विद्राव्य खते व आठवड्यातून दोनदा बांधावरील पाहणी सुरू ठेवा.",
            "hi": "नियमित खेती कार्य, घुलनशील खाद और सप्ताह में दो बार खेत निरीक्षण जारी रखें।",
            "en": "Continue scheduled fertigation and routine twice-weekly field scouting.",
        }.get(lang, "Continue scheduled fertigation and routine twice-weekly field scouting."),
    }


def fetch_weather(
    lat: float = WADE_LAT,
    lon: float = WADE_LON,
    lang: str = "en",
    include_nasa: bool = True,
):
    params = {
        "latitude": lat,
        "longitude": lon,
        "daily": ",".join([
            "weather_code",
            "temperature_2m_max",
            "temperature_2m_min",
            "precipitation_probability_max",
            "precipitation_sum",
            "wind_speed_10m_max",
            "et0_fao_evapotranspiration",
        ]),
        "hourly": ",".join([
            "temperature_2m",
            "relative_humidity_2m",
            "precipitation_probability",
            "wind_speed_10m",
        ]),
        "timezone": "Asia/Kolkata",
        "forecast_days": 7,
    }
    url = OPEN_METEO + "?" + urllib.parse.urlencode(params)
    req = urllib.request.Request(url, headers={"User-Agent": "KrishiMitra/1.0"})
    with urllib.request.urlopen(req, timeout=20) as resp:
        raw = json.load(resp)

    d = raw["daily"]
    et0_list = d.get("et0_fao_evapotranspiration") or []
    days = []
    adv_map = ADVISORY.get(lang, ADVISORY["en"])
    for i, dt in enumerate(d["time"]):
        rain_p = d["precipitation_probability_max"][i] or 0
        wind = d["wind_speed_10m_max"][i] or 0
        et0_val = round(float(et0_list[i]), 1) if i < len(et0_list) and et0_list[i] is not None else 0.0
        if rain_p >= 40:
            status, adv = "rain", adv_map["rain"]
        elif wind >= 20:
            status, adv = "wind", adv_map["wind"]
        else:
            status, adv = "ok", adv_map["ok"]
        days.append({
            "date": dt,
            "temp_max": d["temperature_2m_max"][i],
            "temp_min": d["temperature_2m_min"][i],
            "rain_prob_pct": rain_p,
            "rain_mm": d["precipitation_sum"][i] or 0,
            "wind_max_kmh": wind,
            "weather_code": d["weather_code"][i],
            "spray_status": status,
            "advisory": adv,
            "et0_mm": et0_val,
        })

    nasa = get_nasa_agro_cached(lat=lat, lon=lon) if include_nasa else None
    spray_windows, best_spray_summary = (
        _build_spray_windows(raw.get("hourly") or {}, days[0], lang)
        if days
        else ([], "")
    )
    water_budget = _build_water_budget(days, nasa, lang)
    disease_radar = _build_disease_radar(days[0], spray_windows, nasa, lang) if days else None

    return {
        "location": {"lat": raw.get("latitude", lat), "lon": raw.get("longitude", lon)},
        "timezone": raw.get("timezone", "Asia/Kolkata"),
        "days": days,
        "best_spray_summary": best_spray_summary,
        "spray_windows": spray_windows,
        "nasa": nasa,
        "water_budget": water_budget,
        "disease_radar": disease_radar,
    }


if __name__ == "__main__":
    ap = argparse.ArgumentParser()
    ap.add_argument("--lat", type=float, default=WADE_LAT)
    ap.add_argument("--lon", type=float, default=WADE_LON)
    ap.add_argument("--lang", choices=("en", "hi", "mr"), default="en")
    ap.add_argument("--json", action="store_true")
    a = ap.parse_args()
    res = fetch_weather(a.lat, a.lon, a.lang)
    if a.json:
        json.dump(res, sys.stdout, ensure_ascii=False, indent=2)
    else:
        for day in res["days"]:
            print(f"{day['date']}  {day['temp_min']:.0f}-{day['temp_max']:.0f}°C  "
                  f"rain {day['rain_prob_pct']:>2}% ({day['rain_mm']:.1f}mm)  "
                  f"ET0 {day['et0_mm']:.1f}mm  "
                  f"wind {day['wind_max_kmh']:>4.1f} km/h  | {day['advisory']}")
        if res.get("nasa"):
            n = res["nasa"]
            print(f"\nNASA ({n['obs_date']}): root={n['root_zone_wetness_pct']}%  "
                  f"top={n['topsoil_wetness_pct']}%  solar={n['solar_mj_m2']} MJ/m2  "
                  f"30d_rain={n['rain_30d_mm']}mm (normal {n['imd_normal_30d_mm']}mm)")
