"""Fetch daily APMC (bazar samiti) prices from MSAMB (msamb.com).

Public data published by Maharashtra State Agricultural Marketing Board.
Be polite: fetch at most a few times per day and cache the result.

Usage:
    python3 backend/msamb_fetch.py onion
    python3 backend/msamb_fetch.py banana --markets jalgaon,yawal
"""
import argparse
import http.cookiejar
import json
import re
import sys
import urllib.request
from html.parser import HTMLParser

BASE = "https://www.msamb.com"
PAGE = BASE + "/ApmcDetail/APMCPriceInformation"
GRID = BASE + "/ApmcDetail/DataGridBind?commodityCode={code}&apmcCode="
UA = "Mozilla/5.0 (KrishiMitra open-source farmer app)"

# MSAMB commodity codes (seen in the site's dropdown)
COMMODITIES = {
    "banana": "07014",
    "cotton": "01001",
    "maize": "02015",
    "bajra": "02002",
    "jowar": "02011",
    "soybean": "04017",
    "gram": "03006",
    "wheat": "02009",
    "tur": "03020",
    "onion": "08035",
    "tomato": "08071",
    "brinjal": "08078",
}

# Marathi market-name fragments for our region
DEFAULT_MARKETS = {
    "lasalgaon": "लासलगाव",
    "chalisgaon": "चाळीसगाव",
    "jalgaon": "जळगाव",
    "pachora": "पाचोरा",
    "yawal": "यावल",
    "raver": "रावेर",
    "dhule": "धुळे",
    "nashik": "नाशिक",
    "pimpalgaon": "पिंपळगाव",
    "yeola": "येवला",
}


class _Rows(HTMLParser):
    def __init__(self):
        super().__init__()
        self.rows, self._row, self._cell, self._in_cell = [], None, [], False

    def handle_starttag(self, tag, attrs):
        if tag == "tr":
            self._row = []
        elif tag in ("td", "th"):
            self._in_cell, self._cell = True, []

    def handle_endtag(self, tag):
        if tag in ("td", "th") and self._row is not None:
            self._row.append(" ".join("".join(self._cell).split()))
            self._in_cell = False
        elif tag == "tr" and self._row is not None:
            if self._row:
                self.rows.append(self._row)
            self._row = None

    def handle_data(self, d):
        if self._in_cell:
            self._cell.append(d)


def fetch_html(code: str) -> str:
    jar = http.cookiejar.CookieJar()
    op = urllib.request.build_opener(urllib.request.HTTPCookieProcessor(jar))
    op.addheaders = [("User-Agent", UA)]
    op.open(PAGE, timeout=20).read()  # obtain session cookie
    req = urllib.request.Request(
        GRID.format(code=code),
        headers={"User-Agent": UA, "X-Requested-With": "XMLHttpRequest", "Referer": PAGE},
    )
    return op.open(req, timeout=30).read().decode("utf-8", "ignore")


def parse(html: str):
    """Return list of dicts. Table layout: date row, then
    market | variety | unit | arrival | min | max | modal."""
    p = _Rows()
    p.feed(html)
    out, date = [], None
    for r in p.rows:
        if len(r) == 1 and re.fullmatch(r"\d{2}/\d{2}/\d{4}", r[0]):
            date = r[0]
        elif len(r) >= 7 and re.fullmatch(r"[\d,.]+", r[3] or "") and date:
            n = lambda s: float(s.replace(",", ""))
            out.append({
                "date": date, "market": r[0], "variety": r[1], "unit": r[2],
                "arrival": n(r[3]), "min": n(r[4]), "max": n(r[5]), "modal": n(r[6]),
            })
    return out


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("crop", choices=COMMODITIES)
    ap.add_argument("--markets", default=",".join(DEFAULT_MARKETS))
    ap.add_argument("--json", action="store_true")
    a = ap.parse_args()
    rows = parse(fetch_html(COMMODITIES[a.crop]))
    wanted = [DEFAULT_MARKETS[m] for m in a.markets.split(",") if m in DEFAULT_MARKETS]
    sel = [r for r in rows if any(w in r["market"] for w in wanted)]
    if a.json:
        json.dump(sel, sys.stdout, ensure_ascii=False, indent=2)
        return
    print(f"{a.crop}: {len(rows)} rows total, {len(sel)} for selected markets (Rs/quintal)")
    for r in sel:
        print(f'{r["date"]}  {r["market"]:<28} {r["variety"]:<8} arrival {r["arrival"]:>8.0f}  '
              f'min {r["min"]:>6.0f}  max {r["max"]:>6.0f}  modal {r["modal"]:>6.0f}')


if __name__ == "__main__":
    main()
