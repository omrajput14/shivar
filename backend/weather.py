"""7-day agricultural weather forecast from Open-Meteo (free, no key required).

Default location: Wade / Chalisgaon, Jalgaon (20.46 N, 75.01 E).
"""
import argparse
import json
import sys
import urllib.parse
import urllib.request

from places import WADE_LAT, WADE_LON

OPEN_METEO = "https://api.open-meteo.com/v1/forecast"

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


def fetch_weather(lat: float = WADE_LAT, lon: float = WADE_LON, lang: str = "en"):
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
        ]),
        "timezone": "Asia/Kolkata",
        "forecast_days": 7,
    }
    url = OPEN_METEO + "?" + urllib.parse.urlencode(params)
    req = urllib.request.Request(url, headers={"User-Agent": "KrishiMitra/1.0"})
    with urllib.request.urlopen(req, timeout=20) as resp:
        raw = json.load(resp)

    d = raw["daily"]
    days = []
    adv_map = ADVISORY.get(lang, ADVISORY["en"])
    for i, dt in enumerate(d["time"]):
        rain_p = d["precipitation_probability_max"][i] or 0
        wind = d["wind_speed_10m_max"][i] or 0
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
        })
    return {
        "location": {"lat": raw.get("latitude", lat), "lon": raw.get("longitude", lon)},
        "timezone": raw.get("timezone", "Asia/Kolkata"),
        "days": days,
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
                  f"wind {day['wind_max_kmh']:>4.1f} km/h  | {day['advisory']}")
