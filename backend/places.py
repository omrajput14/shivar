"""Approximate coordinates and Haversine distance from Wade (Chalisgaon, Jalgaon).

Distances are straight-line (air) km from Wade/Chalisgaon (20.46 N, 75.01 E).
Road distance is typically ~15-25% longer; this is meant for quick comparison.

Every coordinate is scoped to its state and matched on word boundaries so e.g.
Rajnandgaon (Chhattisgarh) never matches Nandgaon (Maharashtra) and Islampur (WB)
never matches Islampur (MH).
"""
from __future__ import annotations
import math
import re

WADE_LAT = 20.46
WADE_LON = 75.01

# (lat, lon, state) keyed by lowercase English market token
COORDS = {
    # Maharashtra
    "chalisgaon": (20.46, 75.01, "Maharashtra"),
    "pachora": (20.67, 75.35, "Maharashtra"),
    "jalgaon": (21.01, 75.56, "Maharashtra"),
    "bhusawal": (21.05, 75.78, "Maharashtra"),
    "yawal": (21.17, 75.70, "Maharashtra"),
    "raver": (21.25, 76.03, "Maharashtra"),
    "amalner": (21.04, 75.06, "Maharashtra"),
    "chopda": (21.25, 75.30, "Maharashtra"),
    "jamner": (20.81, 75.77, "Maharashtra"),
    "muktainagar": (21.05, 76.06, "Maharashtra"),
    "parola": (20.88, 75.11, "Maharashtra"),
    "bhadgaon": (20.66, 75.23, "Maharashtra"),
    "dharangaon": (21.02, 75.27, "Maharashtra"),
    "bodwad": (20.89, 75.99, "Maharashtra"),
    "erandol": (20.92, 75.33, "Maharashtra"),
    "nandurbar": (21.37, 74.24, "Maharashtra"),
    "shahada": (21.55, 74.47, "Maharashtra"),
    "dondaicha": (21.33, 74.57, "Maharashtra"),
    "khamgaon": (20.71, 76.57, "Maharashtra"),
    "dhule": (20.90, 74.77, "Maharashtra"),
    "shirpur": (21.35, 74.88, "Maharashtra"),
    "malegaon": (20.55, 74.53, "Maharashtra"),
    "manmad": (20.25, 74.44, "Maharashtra"),
    "yeola": (20.04, 74.49, "Maharashtra"),
    "lasalgaon": (20.14, 74.24, "Maharashtra"),
    "niphad": (20.08, 74.11, "Maharashtra"),
    "pimpalgaon": (20.17, 73.99, "Maharashtra"),
    "nashik": (19.99, 73.79, "Maharashtra"),
    "nasik": (19.99, 73.79, "Maharashtra"),
    "chandwad": (20.33, 74.24, "Maharashtra"),
    "satana": (20.60, 74.20, "Maharashtra"),
    "kalwan": (20.49, 74.03, "Maharashtra"),
    "sinnar": (19.85, 74.00, "Maharashtra"),
    "chhatrapati sambhajinagar": (19.88, 75.34, "Maharashtra"),
    "kannad": (20.26, 75.14, "Maharashtra"),
    "vaijapur": (19.92, 74.73, "Maharashtra"),
    "gangapur": (19.70, 75.01, "Maharashtra"),
    "kopargaon": (19.88, 74.48, "Maharashtra"),
    "shrirampur": (19.62, 74.66, "Maharashtra"),
    "ahilyanagar": (19.09, 74.74, "Maharashtra"),
    "ahmednagar": (19.09, 74.74, "Maharashtra"),
    "sangamner": (19.57, 74.21, "Maharashtra"),
    "manchar": (19.00, 73.94, "Maharashtra"),
    "junnar": (19.20, 73.88, "Maharashtra"),
    "baramati": (18.15, 74.58, "Maharashtra"),
    "phaltan": (17.99, 74.43, "Maharashtra"),
    "pandharpur": (17.68, 75.33, "Maharashtra"),
    "karad": (17.29, 74.18, "Maharashtra"),
    "islampur": (17.05, 74.27, "Maharashtra"),
    "vita": (17.27, 74.54, "Maharashtra"),
    "ratnagiri": (16.99, 73.31, "Maharashtra"),
    "khed": (18.85, 73.89, "Maharashtra"),
    "panvel": (18.99, 73.12, "Maharashtra"),
    "deola": (20.46, 74.17, "Maharashtra"),
    "dindori": (20.20, 73.83, "Maharashtra"),
    "nandgaon": (20.31, 74.66, "Maharashtra"),
    "rahuri": (19.39, 74.65, "Maharashtra"),
    "rahata": (19.72, 74.48, "Maharashtra"),
    "nevasa": (19.55, 74.93, "Maharashtra"),
    "shevgaon": (19.35, 75.22, "Maharashtra"),
    "pathardi": (19.17, 75.17, "Maharashtra"),
    "parner": (19.00, 74.44, "Maharashtra"),
    "jamkhed": (18.73, 75.31, "Maharashtra"),
    "shrigonda": (18.62, 74.70, "Maharashtra"),
    "daund": (18.46, 74.58, "Maharashtra"),
    "shirur": (18.83, 74.37, "Maharashtra"),
    "pune": (18.52, 73.86, "Maharashtra"),
    "mumbai": (19.08, 72.88, "Maharashtra"),
    "kalyan": (19.24, 73.13, "Maharashtra"),
    "nagpur": (21.15, 79.09, "Maharashtra"),
    "hingna": (21.08, 78.96, "Maharashtra"),
    "kamptee": (21.22, 79.20, "Maharashtra"),
    "kalmeshwar": (21.23, 78.91, "Maharashtra"),
    "ramtek": (21.39, 79.33, "Maharashtra"),
    "anjangaon surji": (21.16, 77.31, "Maharashtra"),
    "amravati": (20.93, 77.75, "Maharashtra"),
    "akola": (20.70, 77.00, "Maharashtra"),
    "malkapur": (20.89, 76.20, "Maharashtra"),
    "chandrapur": (19.96, 79.30, "Maharashtra"),
    "dharashiv": (18.19, 76.04, "Maharashtra"),
    "paranda": (18.27, 75.45, "Maharashtra"),
    "akluj": (17.89, 75.02, "Maharashtra"),
    "mangalwedha": (17.51, 75.45, "Maharashtra"),
    "kurduwadi": (18.08, 75.43, "Maharashtra"),
    "vaduj": (17.59, 74.45, "Maharashtra"),
    "wai": (17.95, 73.89, "Maharashtra"),
    "lonand": (18.04, 74.18, "Maharashtra"),
    "patan": (17.37, 73.90, "Maharashtra"),
    "palus": (17.10, 74.45, "Maharashtra"),
    "navapur": (21.17, 73.80, "Maharashtra"),
    "nampur": (20.69, 74.19, "Maharashtra"),
    "umrane": (20.53, 74.17, "Maharashtra"),
    "ghoti": (19.72, 73.63, "Maharashtra"),
    "lasur": (19.91, 75.05, "Maharashtra"),
    "solapur": (17.66, 75.91, "Maharashtra"),
    "kolhapur": (16.70, 74.24, "Maharashtra"),
    "satara": (17.69, 74.00, "Maharashtra"),
    "sangli": (16.85, 74.58, "Maharashtra"),
    # Madhya Pradesh
    "burhanpur": (21.31, 76.23, "Madhya Pradesh"),
    "khandwa": (21.82, 76.35, "Madhya Pradesh"),
    "indore": (22.72, 75.86, "Madhya Pradesh"),
    "khargone": (21.82, 75.61, "Madhya Pradesh"),
    "bhopal": (23.26, 77.41, "Madhya Pradesh"),
    "khurai": (24.04, 78.33, "Madhya Pradesh"),
    "sagar": (23.84, 78.74, "Madhya Pradesh"),
    # Gujarat
    "surat": (21.17, 72.83, "Gujarat"),
    "navsari": (20.95, 72.95, "Gujarat"),
    "vadhvan": (22.73, 71.67, "Gujarat"),
    "ahmedabad": (23.02, 72.57, "Gujarat"),
    "mehsana": (23.59, 72.37, "Gujarat"),
}

_SORTED_PATTERNS = [
    (k, re.compile(r"(?<![a-z])" + re.escape(k) + r"(?![a-z])"), COORDS[k])
    for k in sorted(COORDS, key=len, reverse=True)
]


def _haversine_km(lat1, lon1, lat2, lon2):
    r = 6371.0
    p1, p2 = math.radians(lat1), math.radians(lat2)
    dp = math.radians(lat2 - lat1)
    dl = math.radians(lon2 - lon1)
    a = math.sin(dp / 2) ** 2 + math.cos(p1) * math.cos(p2) * math.sin(dl / 2) ** 2
    return round(2 * r * math.asin(math.sqrt(a)))


def coords_for(market_en: str, state: str | None = None):
    """Return (lat, lon) tuple matching whole-word key and state, or None."""
    text = re.sub(r"[-_()/,]+", " ", (market_en or "").lower())
    st = (state or "").strip().lower()
    for _k, pat, (mlat, mlon, mstate) in _SORTED_PATTERNS:
        if st and mstate.lower() != st:
            continue
        if pat.search(text):
            return (mlat, mlon)
    return None


def distance_km(market_en: str, lat: float = WADE_LAT, lon: float = WADE_LON, state: str | None = None):
    """Return approximate straight-line distance in km, or None if market is unmapped."""
    c = coords_for(market_en, state=state)
    if c is None:
        return None
    return _haversine_km(lat, lon, c[0], c[1])
