"""Lightweight stdlib-only operational telemetry for KrishiMitra / Shivar."""
from __future__ import annotations

import math
import threading
import time
from collections import deque
from pathlib import Path
from typing import Optional

import circuit_breaker
import scanner

SERVICE_NAME = "shivar-krishimitra"
SERVICE_VERSION = "1.0.0"

_STARTED_AT = time.time()
_LOCK = threading.Lock()
_REQUESTS_TOTAL = 0
_ERRORS_4XX = 0
_ERRORS_5XX = 0
_SYNC_RUNS = 0
_SYNC_FAILURES = 0
_LAST_SYNC_AT: Optional[int] = None
_LAST_SYNC_OK: Optional[bool] = None
_LAST_SYNC_DETAIL = ""
_ENDPOINT_STATS: dict[str, dict] = {}


def _normalize_path(path: str) -> str:
    clean = (path or "/").split("?", 1)[0]
    known = {
        "/health",
        "/metrics",
        "/weather",
        "/mandi",
        "/mandi/history",
        "/api/knowledge/pack",
        "/api/schemes",
        "/api/soil-rainfall",
        "/api/scan",
        "/api/ask",
        "/api/chat",
    }
    return clean if clean in known else "/other"


def record_request(method: str, path: str, status: int, latency_ms: float) -> None:
    global _REQUESTS_TOTAL, _ERRORS_4XX, _ERRORS_5XX
    route = f"{method.upper()} {_normalize_path(path)}"
    ms = max(0.0, float(latency_ms))
    with _LOCK:
        _REQUESTS_TOTAL += 1
        if 400 <= status < 500:
            _ERRORS_4XX += 1
        elif status >= 500:
            _ERRORS_5XX += 1
        entry = _ENDPOINT_STATS.setdefault(
            route,
            {"count": 0, "errors": 0, "latencies": deque(maxlen=200)},
        )
        entry["count"] += 1
        if status >= 400:
            entry["errors"] += 1
        entry["latencies"].append(ms)


def record_sync(ok: bool, detail: str = "") -> None:
    global _SYNC_RUNS, _SYNC_FAILURES, _LAST_SYNC_AT, _LAST_SYNC_OK, _LAST_SYNC_DETAIL
    with _LOCK:
        _SYNC_RUNS += 1
        if not ok:
            _SYNC_FAILURES += 1
        _LAST_SYNC_AT = int(time.time())
        _LAST_SYNC_OK = bool(ok)
        _LAST_SYNC_DETAIL = (detail or "")[:160]


def get_health(rag_doc_count: int, cache_dir: Path) -> dict:
    with _LOCK:
        last_sync_at = _LAST_SYNC_AT
        last_sync_ok = _LAST_SYNC_OK
    circuits_open = sum(
        1 for c in circuit_breaker.snapshot_all().values() if c["state"] == "open"
    )
    return {
        "status": "ok",
        "service": SERVICE_NAME,
        "version": SERVICE_VERSION,
        "uptime_sec": round(time.time() - _STARTED_AT, 1),
        "gemini_configured": bool(scanner.load_gemini_api_key()),
        "rag_docs": int(rag_doc_count),
        "cache_dir": str(cache_dir),
        "last_sync_at": last_sync_at,
        "last_sync_ok": last_sync_ok,
        "circuits_open": circuits_open,
    }


def _percentile(sorted_vals: list[float], q: float) -> float:
    if not sorted_vals:
        return 0.0
    idx = min(len(sorted_vals) - 1, max(0, math.ceil(len(sorted_vals) * q) - 1))
    return round(sorted_vals[idx], 1)


def get_metrics() -> dict:
    with _LOCK:
        endpoints: dict[str, dict] = {}
        for route, entry in sorted(_ENDPOINT_STATS.items()):
            vals = sorted(entry["latencies"])
            endpoints[route] = {
                "count": entry["count"],
                "errors": entry["errors"],
                "p50_ms": _percentile(vals, 0.50),
                "p95_ms": _percentile(vals, 0.95),
            }
        return {
            "service": SERVICE_NAME,
            "version": SERVICE_VERSION,
            "uptime_sec": round(time.time() - _STARTED_AT, 1),
            "requests_total": _REQUESTS_TOTAL,
            "errors_4xx": _ERRORS_4XX,
            "errors_5xx": _ERRORS_5XX,
            "sync_runs": _SYNC_RUNS,
            "sync_failures": _SYNC_FAILURES,
            "last_sync_at": _LAST_SYNC_AT,
            "last_sync_ok": _LAST_SYNC_OK,
            "last_sync_detail": _LAST_SYNC_DETAIL,
            "circuits": circuit_breaker.snapshot_all(),
            "endpoints": endpoints,
        }


def format_prometheus() -> str:
    m = get_metrics()
    lines = [
        "# HELP shivar_uptime_seconds Process uptime in seconds.",
        "# TYPE shivar_uptime_seconds gauge",
        f"shivar_uptime_seconds {m['uptime_sec']}",
        "# HELP shivar_http_requests_total Total HTTP requests handled.",
        "# TYPE shivar_http_requests_total counter",
        f"shivar_http_requests_total {m['requests_total']}",
        "# HELP shivar_http_errors_4xx_total Total HTTP 4xx responses.",
        "# TYPE shivar_http_errors_4xx_total counter",
        f"shivar_http_errors_4xx_total {m['errors_4xx']}",
        "# HELP shivar_http_errors_5xx_total Total HTTP 5xx responses.",
        "# TYPE shivar_http_errors_5xx_total counter",
        f"shivar_http_errors_5xx_total {m['errors_5xx']}",
        "# HELP shivar_sync_runs_total Total background cache sync attempts.",
        "# TYPE shivar_sync_runs_total counter",
        f"shivar_sync_runs_total {m['sync_runs']}",
        "# HELP shivar_sync_failures_total Total background cache sync failures.",
        "# TYPE shivar_sync_failures_total counter",
        f"shivar_sync_failures_total {m['sync_failures']}",
    ]
    return "\n".join(lines) + "\n"
