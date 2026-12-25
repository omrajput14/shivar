"""Compare crop prices across ALL markets (Maharashtra via MSAMB + all-India via Agmarknet).

Usage:
    python3 backend/compare.py banana                       # rank every market (English)
    python3 backend/compare.py banana --lang hi             # Hindi  (en | hi | mr)
    python3 backend/compare.py banana --search yawal        # search in ANY language
    python3 backend/compare.py banana --search यावल
    python3 backend/compare.py banana --state "Madhya Pradesh"
    python3 backend/compare.py banana --json

Agmarknet (all India, incl. Burhanpur) needs a free key from data.gov.in:
    export DATA_GOV_IN_KEY=...      (or put DATA_GOV_IN_KEY=... in a .env file)
Without a key, only Maharashtra (MSAMB) markets are shown.
"""
import argparse
import json
import os
import sys
import time
import urllib.parse
import urllib.request
from datetime import datetime
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent))
import circuit_breaker  # noqa: E402
import msamb_fetch as msamb  # noqa: E402
import names  # noqa: E402
import places  # noqa: E402
import price_history  # noqa: E402

AGMARKNET_URL = "https://api.data.gov.in/resource/9ef84268-d588-465a-a308-a864a43d0070"
AGMARKNET_NAME = {
    "banana": "Banana",
    "cotton": "Cotton",
    "maize": "Maize",
    "bajra": "Bajra(Pearl Millet/Cumbu)",
    "jowar": "Jowar(Sorghum)",
    "soybean": "Soyabean",
    "gram": "Bengal Gram(Gram)(Whole)",
    "wheat": "Wheat",
    "tur": "Arhar (Tur/Red Gram)(Whole)",
    "onion": "Onion",
    "tomato": "Tomato",
    "brinjal": "Brinjal",
}
STALE_DAYS = 3  # older than this => flagged as old data


def load_key():
    k = os.environ.get("DATA_GOV_IN_KEY")
    env = Path(__file__).resolve().parent.parent / ".env"
    if not k and env.exists():
        for line in env.read_text().splitlines():
            if line.startswith("DATA_GOV_IN_KEY="):
                k = line.split("=", 1)[1].strip().strip("\"'")
    return k


def _d(s):
    return datetime.strptime(s, "%d/%m/%Y")


def from_msamb(crop):
    return [{**r, "crop": crop, "state": "Maharashtra", "source": "MSAMB"}
            for r in msamb.parse(msamb.fetch_html(msamb.COMMODITIES[crop]))]


def _get_json(url, tries=3):
    last = None
    req = urllib.request.Request(url, headers={
        "User-Agent": "Mozilla/5.0 (KrishiMitra open-source farmer app)",
        "Accept": "application/json",
    })
    for i in range(tries):
        try:
            with urllib.request.urlopen(req, timeout=20) as resp:
                return json.load(resp)
        except Exception as e:  # timeouts / rate limit: wait and retry
            last = e
            time.sleep(2 * (i + 1))
    raise last


def from_agmarknet(crop, key, state=None, limit=100):
    """Agmarknet via data.gov.in. Field names differ between dataset versions,
    so keys are matched case-insensitively."""
    out, offset = [], 0
    while True:
        q = {"api-key": key, "format": "json", "limit": limit, "offset": offset,
             "filters[commodity]": AGMARKNET_NAME[crop]}
        if state:
            q["filters[state.keyword]"] = state  # the API only exposes state as 'state.keyword'
        data = _get_json(AGMARKNET_URL + "?" + urllib.parse.urlencode(q))
        recs = data.get("records", [])
        for rec in recs:
            g = {k.lower(): v for k, v in rec.items()}
            try:
                date = g.get("arrival_date") or g.get("date")
                _d(date)
                num = lambda x: float(str(x).replace(",", ""))
                out.append({
                    "crop": crop, "market": g["market"], "state": g["state"],
                    "district": g.get("district"), "variety": g.get("variety") or "---",
                    "date": date, "unit": "Quintal", "arrival": None,
                    "min": num(g.get("min_price") or g.get("min_x0020_price")),
                    "max": num(g.get("max_price") or g.get("max_x0020_price")),
                    "modal": num(g.get("modal_price") or g.get("modal_x0020_price")),
                    "source": "Agmarknet",
                })
            except (KeyError, ValueError, TypeError):
                continue
        if len(recs) < limit:
            return out
        offset += limit


def latest_per_market(rows):
    """Keep only the newest row for each (state, market, variety)."""
    best = {}
    for r in rows:
        k = (r["state"], r["market"], r["variety"])
        if k not in best or _d(r["date"]) > _d(best[k]["date"]):
            best[k] = r
    return list(best.values())


def trend(rows, row):
    """Modal price change over the days we have, same market + variety."""
    key = (row["market"], row["variety"], row["state"])
    same = sorted((x for x in rows if (x["market"], x["variety"], x["state"]) == key),
                  key=lambda x: _d(x["date"]))
    if len(same) < 2 or not same[0]["modal"]:
        return None
    return round((same[-1]["modal"] - same[0]["modal"]) / same[0]["modal"] * 100)


def build(crop, search=None, state=None, lat=places.WADE_LAT, lon=places.WADE_LON, sort_by="price"):
    rows, notes = [], []
    upstream_errors = 0
    try:
        rows += circuit_breaker.get_breaker(
            "msamb", failure_threshold=3, recovery_timeout_sec=300.0
        ).call(from_msamb, crop)
    except circuit_breaker.CircuitOpenError:
        upstream_errors += 1
        notes.append("MSAMB circuit open (serving fallback)")
    except Exception as e:  # keep going if one source is down
        upstream_errors += 1
        notes.append(f"MSAMB unavailable: {e}")
    key = load_key()
    if key:
        try:
            rows += circuit_breaker.get_breaker(
                "agmarknet", failure_threshold=3, recovery_timeout_sec=300.0
            ).call(
                from_agmarknet,
                crop,
                key,
                state if state and state != "Maharashtra" else None,
            )
        except circuit_breaker.CircuitOpenError:
            upstream_errors += 1
            notes.append("Agmarknet circuit open (serving fallback)")
        except Exception as e:
            upstream_errors += 1
            notes.append(f"Agmarknet unavailable: {e}")
    else:
        notes.append("NO_KEY")
    if not rows and upstream_errors > 0:
        raise RuntimeError("; ".join(notes))
    # Persist all fetched daily snapshots before filtering/deduplicating
    try:
        price_history.record_rows(crop, rows)
    except Exception:
        pass
    try:
        sparklines = price_history.get_sparklines(crop, max_points=7)
    except Exception:
        sparklines = {}
    if state:
        rows = [r for r in rows if r["state"].lower() == state.lower()]
    if search:
        s = names.norm(search)
        rows = [r for r in rows if any(s in n for n in names.all_names(r["market"]))
                or s in names.norm(r.get("district") or "")]
    newest = latest_per_market(rows)
    now = datetime.now()
    for r in newest:
        r["age_days"] = (now - _d(r["date"])).days
        r["stale"] = r["age_days"] > STALE_DAYS
        r["trend_pct"] = trend(rows, r)
        for l in names.LANGS:
            r[f"market_{l}"] = names.market_name(r["market"], l)
            r[f"variety_{l}"] = names.variety_name(r["variety"], l)
            r[f"state_{l}"] = names.state_name(r["state"], l)
        r["variety_key"] = names.variety_name(r["variety"], "en")
        sp = sparklines.get((r["market_en"], r["state"], r["variety_key"])) or [r["modal"]]
        r["sparkline"] = sp
        if r["trend_pct"] is None and len(sp) >= 2 and sp[0] > 0:
            r["trend_pct"] = round((sp[-1] - sp[0]) / sp[0] * 100)
        coords = places.coords_for(r["market_en"], state=r["state"])
        r["lat"] = coords[0] if coords else None
        r["lon"] = coords[1] if coords else None
        r["distance_km"] = places.distance_km(r["market_en"], lat=lat, lon=lon, state=r["state"])
    if sort_by == "distance":
        newest.sort(key=lambda r: (r["distance_km"] is None, r["distance_km"] or 0, r["stale"], -r["modal"]))
    else:
        newest.sort(key=lambda r: (r["stale"], -r["modal"]))
    return newest, notes


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("crop", choices=msamb.COMMODITIES)
    ap.add_argument("--search", help="market name, in English, Hindi or Marathi")
    ap.add_argument("--state")
    ap.add_argument("--lang", choices=names.LANGS, default="en")
    ap.add_argument("--sort", choices=("price", "distance"), default="price")
    ap.add_argument("--json", action="store_true")
    a = ap.parse_args()
    L, ui = a.lang, names.UI[a.lang]

    newest, notes = build(a.crop, a.search, a.state, sort_by=a.sort)
    if a.json:
        json.dump(newest, sys.stdout, ensure_ascii=False, indent=2)
        return

    print(f"{names.crop_name(a.crop, L)} - {ui['unit']}\n")
    if not newest:
        print(ui["none"])
    # Compare like with like: group by variety, biggest groups first.
    groups = {}
    for r in newest:
        groups.setdefault(r["variety_key"], []).append(r)
    for _, grp in sorted(groups.items(), key=lambda kv: -len(kv[1])):
        print(f"== {ui['group']}: {grp[0]['variety_' + L]}  ({len(grp)})")
        key_fn = (
            (lambda r: (r["distance_km"] is None, r["distance_km"] or 0, r["stale"], -r["modal"]))
            if a.sort == "distance"
            else (lambda r: (r["stale"], -r["modal"]))
        )
        for r in sorted(grp, key=key_fn):
            dist = f" ~{r['distance_km']}km" if r.get("distance_km") is not None else ""
            arr = f" | {ui['arrival']} {r['arrival']:.0f}" if r["arrival"] is not None else ""
            tr = f" | {ui['trend']} {r['trend_pct']:+d}%" if r["trend_pct"] is not None else ""
            old = f"  [{ui['old']}]" if r["stale"] else ""
            print(f"  {r['market_' + L]} ({r['state_' + L]}){dist}  Rs {r['modal']:.0f}  "
                  f"({r['min']:.0f}-{r['max']:.0f}){arr}{tr} | {r['date'][:5]}{old}")
        print()
    if "NO_KEY" in notes:
        print("NOTE: No DATA_GOV_IN_KEY set -> Maharashtra (MSAMB) only. "
              "Add a free data.gov.in key to include Burhanpur and all India.")
    for n in notes:
        if n != "NO_KEY":
            print("NOTE:", n)


if __name__ == "__main__":
    main()
