"""SQLite storage for daily mandi price snapshots (stdlib only).

Stores daily min/modal/max/arrival snapshots per (crop, market_en, state, variety_key)
under `backend/.cache/mandi_history.db` (already gitignored).
"""
from __future__ import annotations

import os
import sqlite3
import time
from collections import defaultdict
from datetime import datetime, timedelta
from pathlib import Path
from typing import Optional

import names

DEFAULT_DB_PATH = Path(os.environ.get("SHIVAR_CACHE_DIR") or (Path(__file__).parent / ".cache")) / "mandi_history.db"

SCHEMA_SQL = """
CREATE TABLE IF NOT EXISTS mandi_prices (
    crop TEXT NOT NULL,
    market_en TEXT NOT NULL,
    state TEXT NOT NULL,
    variety_key TEXT NOT NULL,
    date_iso TEXT NOT NULL,
    min_price REAL NOT NULL,
    modal_price REAL NOT NULL,
    max_price REAL NOT NULL,
    arrival REAL,
    source TEXT NOT NULL,
    updated_at INTEGER NOT NULL,
    PRIMARY KEY (crop, market_en, state, variety_key, date_iso)
);
CREATE INDEX IF NOT EXISTS idx_mandi_prices_lookup
    ON mandi_prices (crop, market_en, state, date_iso);
"""


def _connect(db_path: Optional[Path] = None) -> sqlite3.Connection:
    path = Path(db_path) if db_path is not None else DEFAULT_DB_PATH
    path.parent.mkdir(parents=True, exist_ok=True)
    conn = sqlite3.connect(str(path), timeout=10)
    conn.execute("PRAGMA journal_mode=WAL;")
    conn.executescript(SCHEMA_SQL)
    return conn


def _to_iso_date(raw: str) -> Optional[str]:
    if not raw:
        return None
    s = str(raw).strip()
    for fmt in ("%d/%m/%Y", "%Y-%m-%d"):
        try:
            return datetime.strptime(s, fmt).strftime("%Y-%m-%d")
        except ValueError:
            continue
    return None


def _iso_to_label(date_iso: str) -> str:
    try:
        return datetime.strptime(date_iso, "%Y-%m-%d").strftime("%d/%m")
    except ValueError:
        return date_iso


def record_rows(crop: str, rows: list[dict], db_path: Optional[Path] = None) -> int:
    """Upsert mandi price rows into SQLite in a single transaction.

    Returns the number of valid rows written.
    """
    if not rows:
        return 0
    now_ts = int(time.time())
    params: list[tuple] = []
    for r in rows:
        try:
            date_iso = _to_iso_date(r.get("date", ""))
            if not date_iso:
                continue
            raw_market = r.get("market_en") or names.market_name(r.get("market", ""), "en")
            market_en = str(raw_market).strip()
            state = str(r.get("state") or "").strip()
            if not market_en or not state:
                continue
            raw_variety = r.get("variety_key") or names.variety_name(r.get("variety") or "---", "en")
            variety_key = str(raw_variety).strip() or "---"
            min_p = float(r.get("min", 0))
            modal_p = float(r.get("modal", 0))
            max_p = float(r.get("max", 0))
            if modal_p <= 0:
                continue
            arrival_val = r.get("arrival")
            arrival = float(arrival_val) if arrival_val is not None else None
            source = str(r.get("source") or "MSAMB").strip()
            params.append((
                crop, market_en, state, variety_key, date_iso,
                min_p, modal_p, max_p, arrival, source, now_ts,
            ))
        except (TypeError, ValueError):
            continue

    if not params:
        return 0

    conn = _connect(db_path)
    try:
        with conn:
            conn.executemany(
                """
                INSERT INTO mandi_prices (
                    crop, market_en, state, variety_key, date_iso,
                    min_price, modal_price, max_price, arrival, source, updated_at
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                ON CONFLICT(crop, market_en, state, variety_key, date_iso)
                DO UPDATE SET
                    min_price = excluded.min_price,
                    modal_price = excluded.modal_price,
                    max_price = excluded.max_price,
                    arrival = COALESCE(excluded.arrival, mandi_prices.arrival),
                    source = excluded.source,
                    updated_at = excluded.updated_at
                """,
                params,
            )
    finally:
        conn.close()
    return len(params)


def has_rows_for_crop(crop: str, db_path: Optional[Path] = None) -> bool:
    conn = _connect(db_path)
    try:
        row = conn.execute(
            "SELECT 1 FROM mandi_prices WHERE crop = ? LIMIT 1",
            (crop,),
        ).fetchone()
        return row is not None
    finally:
        conn.close()


def get_sparklines(
    crop: str,
    max_points: int = 7,
    db_path: Optional[Path] = None,
) -> dict[tuple[str, str, str], list[float]]:
    """Return last `max_points` chronological modal prices per (market_en, state, variety_key)."""
    conn = _connect(db_path)
    try:
        cur = conn.execute(
            """
            SELECT market_en, state, variety_key, date_iso, modal_price
            FROM mandi_prices
            WHERE crop = ?
            ORDER BY date_iso ASC
            """,
            (crop,),
        )
        grouped: dict[tuple[str, str, str], list[float]] = defaultdict(list)
        for market_en, state, variety_key, _date_iso, modal_price in cur.fetchall():
            grouped[(market_en, state, variety_key)].append(round(float(modal_price), 2))
    finally:
        conn.close()

    limit = max(1, int(max_points))
    return {k: vals[-limit:] for k, vals in grouped.items()}


def get_history(
    crop: str,
    market_en: str,
    state: Optional[str] = None,
    variety_key: Optional[str] = None,
    days: int = 30,
    db_path: Optional[Path] = None,
) -> dict:
    """Return chronological price history and summary stats for a market."""
    days = max(7, min(90, int(days)))
    market_q = (market_en or "").strip()
    state_q = (state or "").strip() or None
    variety_q = (variety_key or "").strip() or None

    conn = _connect(db_path)
    try:
        def _query_rows(use_variety: Optional[str], use_state: Optional[str]):
            clauses = ["crop = ?", "LOWER(market_en) = LOWER(?)"]
            args: list = [crop, market_q]
            if use_state:
                clauses.append("LOWER(state) = LOWER(?)")
                args.append(use_state)
            if use_variety:
                clauses.append("LOWER(variety_key) = LOWER(?)")
                args.append(use_variety)
            sql = (
                "SELECT market_en, state, variety_key, date_iso, "
                "min_price, modal_price, max_price, arrival "
                f"FROM mandi_prices WHERE {' AND '.join(clauses)} "
                "ORDER BY date_iso ASC"
            )
            return conn.execute(sql, args).fetchall()

        matched_rows = _query_rows(variety_q, state_q)
        if not matched_rows and state_q:
            matched_rows = _query_rows(variety_q, None)

        # If a specific variety was requested and has < 2 points, fall back to the
        # variety with the most recorded points for this market (and state if present).
        if variety_q and len(matched_rows) < 2:
            all_market_rows = _query_rows(None, state_q)
            if not all_market_rows and state_q:
                all_market_rows = _query_rows(None, None)
            if all_market_rows:
                by_variety: dict[str, list[tuple]] = defaultdict(list)
                for row in all_market_rows:
                    by_variety[row[2]].append(row)
                best_variety_rows = max(
                    by_variety.values(),
                    key=lambda grp: (len(grp), grp[-1][3]),
                )
                if len(best_variety_rows) > len(matched_rows):
                    matched_rows = best_variety_rows
        elif not variety_q and matched_rows:
            # Pick the variety with the most data points for a clean single series
            by_variety = defaultdict(list)
            for row in matched_rows:
                by_variety[row[2]].append(row)
            matched_rows = max(
                by_variety.values(),
                key=lambda grp: (len(grp), grp[-1][3]),
            )
    finally:
        conn.close()

    if not matched_rows:
        return {
            "crop": crop,
            "market": market_q,
            "state": state_q or "",
            "variety": variety_q or "",
            "days": days,
            "points": [],
            "min_modal": None,
            "max_modal": None,
            "avg_modal": None,
            "change_pct": None,
        }

    # Filter to last `days` calendar days relative to the latest recorded date (or today).
    try:
        latest_dt = datetime.strptime(matched_rows[-1][3], "%Y-%m-%d")
    except ValueError:
        latest_dt = datetime.now()
    anchor_dt = max(latest_dt, datetime.now().replace(hour=0, minute=0, second=0, microsecond=0))
    cutoff_iso = (anchor_dt - timedelta(days=days)).strftime("%Y-%m-%d")

    windowed = [r for r in matched_rows if r[3] >= cutoff_iso]
    if not windowed:
        windowed = matched_rows[-days:]
    windowed = windowed[-90:]

    matched_market_en = windowed[-1][0]
    matched_state = windowed[-1][1]
    matched_variety = windowed[-1][2]

    points = [
        {
            "date": date_iso,
            "label": _iso_to_label(date_iso),
            "min": round(float(min_p), 2),
            "modal": round(float(modal_p), 2),
            "max": round(float(max_p), 2),
            "arrival": round(float(arr), 2) if arr is not None else None,
        }
        for _m, _s, _v, date_iso, min_p, modal_p, max_p, arr in windowed
    ]

    modals = [p["modal"] for p in points]
    min_modal = round(min(modals), 2)
    max_modal = round(max(modals), 2)
    avg_modal = round(sum(modals) / len(modals), 2)
    change_pct = (
        round((modals[-1] - modals[0]) / modals[0] * 100.0, 1)
        if len(modals) >= 2 and modals[0] > 0
        else None
    )

    return {
        "crop": crop,
        "market": matched_market_en,
        "state": matched_state,
        "variety": matched_variety,
        "days": days,
        "points": points,
        "min_modal": min_modal,
        "max_modal": max_modal,
        "avg_modal": avg_modal,
        "change_pct": change_pct,
    }
