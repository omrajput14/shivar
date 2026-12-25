"""Lightweight cached HTTP API for KrishiMitra (stdlib only).

Endpoints:
    GET /health
    GET /weather?lat=20.46&lon=75.01&lang=mr
    GET /mandi?crop=banana&lang=mr&search=...&state=...&sort=price|distance
    GET /mandi/history?crop=banana&market=Yawal&state=Maharashtra&variety=...&days=30
    GET /api/knowledge/pack?lang=mr|hi|en&crop=all|banana|onion|tomato|cotton|maize
    GET /api/schemes?lang=mr|hi|en&category=all|income|irrigation|insurance|machinery|horticulture
    GET /api/soil-rainfall?lat=20.46&lon=75.01&lang=mr|hi|en
    POST /api/scan  (application/json: image_base64, note?, lang? OR multipart/form-data: image, note?, lang?)
    POST /api/ask   (application/json: question, crop?, lang?)
    POST /api/chat  (application/json: message?, lang?, image_base64?, history?, farm_context?)
    OPTIONS /api/scan

Run:
    backend/.venv/bin/python backend/server.py --port 8080
    backend/.venv/bin/python backend/server.py --warm   # pre-populate cache without starting server
"""
import argparse
import collections
import gzip
import json
import math
import os
import signal
import sys
import threading
import time
from datetime import datetime, timezone
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path
from typing import Optional
from urllib.parse import parse_qs, urlparse

sys.path.insert(0, str(Path(__file__).parent))
import assistant  # noqa: E402
import circuit_breaker  # noqa: E402
import compare  # noqa: E402
import govt_data  # noqa: E402
import monitoring  # noqa: E402
import msamb_fetch as msamb  # noqa: E402
import names  # noqa: E402
import places  # noqa: E402
import price_history  # noqa: E402
import rag  # noqa: E402
import scanner  # noqa: E402
import weather  # noqa: E402

CACHE_DIR = Path(os.environ.get("SHIVAR_CACHE_DIR") or (Path(__file__).parent / ".cache"))
WEATHER_TTL = 3 * 3600   # 3 hours
MANDI_TTL = 6 * 3600     # 6 hours

AI_RATE_LIMIT = int(os.environ.get("SHIVAR_AI_RATE_LIMIT", "20"))
AI_RATE_WINDOW_SEC = int(os.environ.get("SHIVAR_AI_RATE_WINDOW_SEC", "60"))
LOG_FORMAT = os.environ.get("SHIVAR_LOG_FORMAT", "json").strip().lower()


def log_event(level: str, event: str, **fields) -> None:
    """Emit structured 1-line JSON (or text) logs for CloudWatch / docker logs."""
    ts = datetime.now(timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ")
    fmt = (os.environ.get("SHIVAR_LOG_FORMAT") or LOG_FORMAT).strip().lower()
    if fmt == "text":
        extras = " ".join(f"{k}={v}" for k, v in fields.items())
        print(f"{ts} [{level.upper()}] {event} {extras}".strip(), file=sys.stderr, flush=True)
        return
    record = {"ts": ts, "level": level.lower(), "event": event, **fields}
    print(json.dumps(record, ensure_ascii=False), file=sys.stdout, flush=True)


class RateLimiter:
    """Thread-safe sliding-window per-IP rate limiter for Gemini-backed endpoints."""

    def __init__(self, max_requests: int = 20, window_sec: int = 60, time_fn=time.monotonic):
        self.max_requests = max_requests
        self.window_sec = window_sec
        self._time_fn = time_fn
        self._lock = threading.Lock()
        self._buckets: dict[str, collections.deque] = {}

    def allow(self, key: str) -> tuple[bool, int]:
        if self.max_requests <= 0:
            return True, 0
        now = self._time_fn()
        cutoff = now - self.window_sec
        with self._lock:
            dq = self._buckets.get(key)
            if dq is None:
                dq = collections.deque()
                self._buckets[key] = dq
            while dq and dq[0] <= cutoff:
                dq.popleft()
            if len(dq) >= self.max_requests:
                retry_after = max(1, int(math.ceil(dq[0] + self.window_sec - now)))
                return False, retry_after
            dq.append(now)
            # Opportunistically prune stale empty buckets when table grows large
            if len(self._buckets) > 2048:
                stale = [k for k, v in self._buckets.items() if not v or v[-1] <= cutoff]
                for k in stale:
                    del self._buckets[k]
            return True, 0

    def reset(self):
        with self._lock:
            self._buckets.clear()


AI_RATE_LIMITER = RateLimiter(max_requests=AI_RATE_LIMIT, window_sec=AI_RATE_WINDOW_SEC)


def _parse_coords(q: dict) -> tuple[float, float]:
    lat = float(q.get("lat", places.WADE_LAT))
    lon = float(q.get("lon", places.WADE_LON))
    if not (math.isfinite(lat) and math.isfinite(lon)):
        raise ValueError("non-finite coordinates")
    if not (-90.0 <= lat <= 90.0 and -180.0 <= lon <= 180.0):
        raise ValueError("coordinates out of bounds")
    return lat, lon


def _cache_get(key: str, ttl: int):
    p = CACHE_DIR / f"{key}.json"
    if not p.exists():
        return None, False
    age = time.time() - p.stat().st_mtime
    try:
        data = json.loads(p.read_text(encoding="utf-8"))
        return data, age <= ttl
    except Exception:
        return None, False


def _cache_set(key: str, data):
    CACHE_DIR.mkdir(parents=True, exist_ok=True)
    p = CACHE_DIR / f"{key}.json"
    p.write_text(json.dumps(data, ensure_ascii=False), encoding="utf-8")


def get_weather_cached(lat: float, lon: float, lang: str):
    key = f"weather_v2_{lat:.2f}_{lon:.2f}_{lang}"
    cached, fresh = _cache_get(key, WEATHER_TTL)
    if fresh and cached is not None:
        return {**cached, "cached": True, "stale_cache": False}
    try:
        data = circuit_breaker.get_breaker(
            "open_meteo_weather", failure_threshold=3, recovery_timeout_sec=300.0
        ).call(weather.fetch_weather, lat=lat, lon=lon, lang=lang)
        data["fetched_at"] = int(time.time())
        _cache_set(key, data)
        return {**data, "cached": False, "stale_cache": False}
    except Exception as e:
        if cached is not None:
            return {**cached, "cached": True, "stale_cache": True, "warning": str(e)}
        raise


def get_mandi_cached(crop: str, search=None, state=None, lat=places.WADE_LAT, lon=places.WADE_LON, sort_by="price"):
    key = f"mandi_{crop}"
    cached, fresh = _cache_get(key, MANDI_TTL)
    if fresh and cached is not None:
        rows, notes, fetched_at, is_cached, stale_cache = (
            cached["rows"], cached["notes"], cached.get("fetched_at"), True, False
        )
    else:
        try:
            rows, notes = compare.build(crop, lat=lat, lon=lon, sort_by="price")
            fetched_at = int(time.time())
            _cache_set(key, {"rows": rows, "notes": notes, "fetched_at": fetched_at})
            is_cached, stale_cache = False, False
        except Exception as e:
            if cached is not None:
                rows, notes, fetched_at, is_cached, stale_cache = (
                    cached["rows"], cached["notes"] + [str(e)], cached.get("fetched_at"), True, True
                )
            else:
                raise

    # Seed SQLite history when serving cached JSON and attach sparklines
    try:
        if not price_history.has_rows_for_crop(crop):
            price_history.record_rows(crop, rows)
        sparklines = price_history.get_sparklines(crop, max_points=7)
    except Exception:
        sparklines = {}

    # Apply query filters and distance/sort on the cached full list
    if state:
        rows = [r for r in rows if r["state"].lower() == state.lower()]
    if search:
        s = names.norm(search)
        rows = [r for r in rows if any(s in n for n in names.all_names(r["market"]))
                or s in names.norm(r.get("district") or "")]
    # Always recompute lat/lon/distance from places.py so state/boundary fixes apply immediately
    enriched = []
    for r in rows:
        coords = places.coords_for(r["market_en"], state=r["state"])
        sp = sparklines.get((r["market_en"], r["state"], r.get("variety_key", "---"))) or r.get("sparkline") or [r["modal"]]
        trend_pct = r.get("trend_pct")
        if trend_pct is None and len(sp) >= 2 and sp[0] > 0:
            trend_pct = round((sp[-1] - sp[0]) / sp[0] * 100)
        r = {
            **r,
            "lat": coords[0] if coords else None,
            "lon": coords[1] if coords else None,
            "distance_km": places.distance_km(r["market_en"], lat=lat, lon=lon, state=r["state"]),
            "sparkline": sp,
            "trend_pct": trend_pct,
        }
        enriched.append(r)
    rows = enriched
    if sort_by == "distance":
        rows = sorted(rows, key=lambda r: (r.get("distance_km") is None, r.get("distance_km") or 0, r["stale"], -r["modal"]))
    return {
        "crop": crop,
        "count": len(rows),
        "fetched_at": fetched_at,
        "cached": is_cached,
        "stale_cache": stale_cache,
        "notes": notes,
        "records": rows,
    }


class Handler(BaseHTTPRequestHandler):
    def log_message(self, format, *args):
        return

    def _send_cors_headers(self):
        self.send_header("Access-Control-Allow-Origin", "*")
        self.send_header("Access-Control-Allow-Methods", "GET, POST, OPTIONS")
        self.send_header("Access-Control-Allow-Headers", "Content-Type")

    def _client_ip(self) -> str:
        xff = self.headers.get("X-Forwarded-For") or ""
        if xff:
            first = xff.split(",", 1)[0].strip()
            if first:
                return first
        if self.client_address:
            return str(self.client_address[0])
        return "unknown"

    def _send_raw(
        self,
        code: int,
        body: bytes,
        content_type: str,
        cache_control: Optional[str] = None,
        extra_headers: Optional[dict[str, str]] = None,
    ):
        accept_enc = (self.headers.get("Accept-Encoding") or "").lower()
        use_gzip = code == 200 and len(body) >= 512 and "gzip" in accept_enc
        wire_body = gzip.compress(body, compresslevel=6) if use_gzip else body
        self.send_response(code)
        self.send_header("Content-Type", content_type)
        if use_gzip:
            self.send_header("Content-Encoding", "gzip")
            self.send_header("Vary", "Accept-Encoding")
        self.send_header("X-Content-Type-Options", "nosniff")
        self.send_header("Cache-Control", cache_control or "no-store")
        if extra_headers:
            for k, v in extra_headers.items():
                self.send_header(k, v)
        self.send_header("Content-Length", str(len(wire_body)))
        self._send_cors_headers()
        self.end_headers()
        self.wfile.write(wire_body)
        elapsed_ms = (time.perf_counter() - getattr(self, "_req_t0", time.perf_counter())) * 1000.0
        method = self.command or "GET"
        path_only = urlparse(self.path or "/").path
        monitoring.record_request(method, self.path or "/", code, elapsed_ms)
        level = "error" if code >= 500 else ("warn" if code >= 400 else "info")
        log_event(
            level,
            "http_request",
            method=method,
            path=path_only,
            status=code,
            latency_ms=round(elapsed_ms, 1),
            ip=self._client_ip(),
            gzip=use_gzip,
        )

    def _send(
        self,
        code: int,
        payload,
        cache_control: Optional[str] = None,
        extra_headers: Optional[dict[str, str]] = None,
    ):
        body = json.dumps(payload, ensure_ascii=False).encode("utf-8")
        self._send_raw(
            code,
            body,
            "application/json; charset=utf-8",
            cache_control=cache_control,
            extra_headers=extra_headers,
        )

    def do_OPTIONS(self):
        self._req_t0 = time.perf_counter()
        self.send_response(204)
        self._send_cors_headers()
        self.send_header("Content-Length", "0")
        self.end_headers()
        elapsed_ms = (time.perf_counter() - self._req_t0) * 1000.0
        path_only = urlparse(self.path or "/").path
        monitoring.record_request("OPTIONS", self.path or "/", 204, elapsed_ms)
        log_event(
            "info",
            "http_request",
            method="OPTIONS",
            path=path_only,
            status=204,
            latency_ms=round(elapsed_ms, 1),
            ip=self._client_ip(),
            gzip=False,
        )

    def _read_request_body(self, max_bytes: int) -> bytes:
        transfer_encoding = (self.headers.get("Transfer-Encoding") or "").lower()
        if "chunked" in transfer_encoding:
            chunks = bytearray()
            while True:
                size_line = self.rfile.readline()
                if not size_line:
                    raise scanner.ScanError(
                        400, "invalid_request", scanner.msg("invalid_request")
                    )
                size_token = size_line.split(b";", 1)[0].strip()
                try:
                    chunk_size = int(size_token, 16)
                except ValueError:
                    raise scanner.ScanError(
                        400, "invalid_request", scanner.msg("invalid_request")
                    )
                if chunk_size < 0:
                    raise scanner.ScanError(
                        400, "invalid_request", scanner.msg("invalid_request")
                    )
                if chunk_size == 0:
                    while True:
                        trailer = self.rfile.readline()
                        if trailer in (b"", b"\r\n", b"\n"):
                            break
                    break
                if len(chunks) + chunk_size > max_bytes:
                    self.close_connection = True
                    raise scanner.ScanError(
                        413, "image_too_large", scanner.msg("image_too_large")
                    )
                data = self.rfile.read(chunk_size)
                if len(data) != chunk_size:
                    raise scanner.ScanError(
                        400, "invalid_request", scanner.msg("invalid_request")
                    )
                crlf = self.rfile.readline()
                if crlf not in (b"\r\n", b"\n"):
                    raise scanner.ScanError(
                        400, "invalid_request", scanner.msg("invalid_request")
                    )
                chunks.extend(data)
            return bytes(chunks)

        raw_length = self.headers.get("Content-Length")
        if raw_length is None:
            raise scanner.ScanError(
                400, "invalid_request", scanner.msg("invalid_request")
            )
        try:
            content_length = int(raw_length)
        except ValueError:
            raise scanner.ScanError(
                400, "invalid_request", scanner.msg("invalid_request")
            )
        if content_length <= 0:
            raise scanner.ScanError(
                400, "invalid_request", scanner.msg("invalid_request")
            )
        if content_length > max_bytes:
            self.close_connection = True
            raise scanner.ScanError(
                413, "image_too_large", scanner.msg("image_too_large")
            )
        body = self.rfile.read(content_length)
        if len(body) != content_length:
            raise scanner.ScanError(
                400, "invalid_request", scanner.msg("invalid_request")
            )
        return body

    def do_POST(self):
        self._req_t0 = time.perf_counter()
        u = urlparse(self.path)
        if u.path in ("/api/chat", "/api/scan", "/api/ask"):
            allowed, retry_after = AI_RATE_LIMITER.allow(self._client_ip())
            if not allowed:
                self.close_connection = True
                return self._send(
                    429,
                    {
                        "error": "rate_limited",
                        "message": "Too many requests. Please wait a moment and try again.",
                        "retry_after_sec": retry_after,
                    },
                    extra_headers={"Retry-After": str(retry_after)},
                )
        if u.path == "/api/chat":
            try:
                body = self._read_request_body(scanner.MAX_JSON_BODY_BYTES)
                payload = json.loads(body.decode("utf-8"))
                if not isinstance(payload, dict):
                    raise scanner.ScanError(400, "invalid_request", scanner.msg("invalid_request"))
                message = str(payload.get("message") or "")
                lang = str(payload.get("lang") or scanner.DEFAULT_LANG).strip().lower()
                image_base64 = payload.get("image_base64")
                history = payload.get("history")
                farm_context = payload.get("farm_context")
                result = assistant.chat_with_krishimitra(
                    message=message,
                    lang=lang,
                    image_base64=image_base64,
                    history=history,
                    farm_context=farm_context,
                    weather_provider=get_weather_cached,
                    mandi_provider=get_mandi_cached,
                    soil_provider=govt_data.get_soil_rainfall,
                )
                self._send(200, result)
            except scanner.ScanError as e:
                self._send(e.status, {"error": e.code, "message": e.message})
            except (UnicodeDecodeError, json.JSONDecodeError):
                self._send(400, {"error": "invalid_request", "message": scanner.msg("invalid_request")})
            except Exception as e:
                log_event("error", "chat_error", error=repr(e))
                self._send(502, {"error": "upstream_error", "message": scanner.msg("upstream_error")})
            return

        if u.path == "/api/ask":
            try:
                body = self._read_request_body(64 * 1024)
                payload = json.loads(body.decode("utf-8"))
                if not isinstance(payload, dict):
                    raise scanner.ScanError(400, "invalid_request", "invalid JSON body")
                question = str(payload.get("question") or "")
                crop = payload.get("crop")
                lang = str(payload.get("lang") or scanner.DEFAULT_LANG).strip().lower()
                result = rag.ask_agronomist(question=question, crop=crop, lang=lang)
                self._send(200, result)
            except scanner.ScanError as e:
                self._send(e.status, {"error": e.code, "message": e.message})
            except (UnicodeDecodeError, json.JSONDecodeError):
                self._send(400, {"error": "invalid_request", "message": scanner.msg("invalid_request")})
            except Exception as e:
                log_event("error", "ask_error", error=repr(e))
                self._send(502, {"error": "upstream_error", "message": scanner.msg("upstream_error")})
            return

        if u.path != "/api/scan":
            return self._send(404, {"error": "not_found", "message": "not found"})

        raw_content_type = self.headers.get("Content-Type", "")
        is_json = "application/json" in raw_content_type.lower()
        max_bytes = scanner.MAX_JSON_BODY_BYTES if is_json else scanner.MAX_MULTIPART_BYTES

        try:
            body = self._read_request_body(max_bytes)
            if is_json:
                image_bytes, note, lang = scanner.parse_json_scan_request(body)
            else:
                image_bytes, note, lang = scanner.parse_multipart_form(raw_content_type, body)
            result = scanner.scan_plant(image_bytes, note=note, lang=lang)
            self._send(200, result)
        except scanner.ScanError as e:
            self._send(e.status, {"error": e.code, "message": e.message})
        except Exception as e:
            log_event("error", "scan_error", error=repr(e))
            self._send(
                502,
                {"error": "upstream_error", "message": scanner.msg("upstream_error")},
            )

    def do_GET(self):
        self._req_t0 = time.perf_counter()
        u = urlparse(self.path)
        q = {k: v[0] for k, v in parse_qs(u.query).items()}
        try:
            if u.path == "/health":
                try:
                    _h, docs, _ch, _bm = rag._load_corpus()
                    rag_count = len(docs)
                except Exception:
                    rag_count = 0
                self._send(200, monitoring.get_health(rag_doc_count=rag_count, cache_dir=CACHE_DIR))
            elif u.path == "/metrics":
                accept = (self.headers.get("Accept") or "").lower()
                if q.get("format") == "prom" or "text/plain" in accept:
                    prom = monitoring.format_prometheus().encode("utf-8")
                    self._send_raw(200, prom, "text/plain; version=0.0.4; charset=utf-8")
                else:
                    self._send(200, monitoring.get_metrics())
            elif u.path == "/weather":
                try:
                    lat, lon = _parse_coords(q)
                except ValueError:
                    return self._send(400, {"error": "lat/lon must be valid coordinates"})
                lang = q.get("lang", "en")
                if lang not in names.LANGS:
                    return self._send(400, {"error": "lang must be en, hi, or mr"})
                self._send(200, get_weather_cached(lat, lon, lang), cache_control="public, max-age=300")
            elif u.path == "/mandi":
                crop = q.get("crop", "banana")
                if crop not in msamb.COMMODITIES:
                    return self._send(400, {"error": f"crop must be one of {list(msamb.COMMODITIES)}"})
                try:
                    lat, lon = _parse_coords(q)
                except ValueError:
                    return self._send(400, {"error": "lat/lon must be valid coordinates"})
                sort_by = q.get("sort", "price")
                if sort_by not in ("price", "distance"):
                    sort_by = "price"
                self._send(
                    200,
                    get_mandi_cached(
                        crop, search=q.get("search"), state=q.get("state"),
                        lat=lat, lon=lon, sort_by=sort_by,
                    ),
                    cache_control="public, max-age=300",
                )
            elif u.path == "/mandi/history":
                crop = q.get("crop", "banana")
                if crop not in msamb.COMMODITIES:
                    return self._send(400, {"error": f"crop must be one of {list(msamb.COMMODITIES)}"})
                market = (q.get("market") or "").strip()
                if not market:
                    return self._send(400, {"error": "market query parameter is required"})
                try:
                    days = max(7, min(90, int(q.get("days", "30"))))
                except ValueError:
                    days = 30
                state = (q.get("state") or "").strip() or None
                variety = (q.get("variety") or "").strip() or None
                hist = price_history.get_history(
                    crop=crop,
                    market_en=market,
                    state=state,
                    variety_key=variety,
                    days=days,
                )
                if not hist["points"]:
                    try:
                        get_mandi_cached(crop)
                        hist = price_history.get_history(
                            crop=crop,
                            market_en=market,
                            state=state,
                            variety_key=variety,
                            days=days,
                        )
                    except Exception:
                        pass
                self._send(200, hist, cache_control="public, max-age=300")
            elif u.path == "/api/knowledge/pack":
                lang = q.get("lang", "mr")
                if lang not in names.LANGS:
                    return self._send(400, {"error": "lang must be en, hi, or mr"})
                crop = q.get("crop")
                self._send(200, rag.get_knowledge_pack(lang=lang, crop=crop), cache_control="public, max-age=300")
            elif u.path == "/api/schemes":
                lang = q.get("lang", "mr")
                if lang not in names.LANGS:
                    return self._send(400, {"error": "lang must be en, hi, or mr"})
                category = q.get("category")
                self._send(200, govt_data.get_schemes(lang=lang, category=category), cache_control="public, max-age=300")
            elif u.path == "/api/soil-rainfall":
                lang = q.get("lang", "mr")
                if lang not in names.LANGS:
                    return self._send(400, {"error": "lang must be en, hi, or mr"})
                try:
                    lat, lon = _parse_coords(q)
                except ValueError:
                    return self._send(400, {"error": "lat/lon must be valid coordinates"})
                self._send(200, govt_data.get_soil_rainfall(lat=lat, lon=lon, lang=lang), cache_control="public, max-age=300")
            else:
                self._send(404, {"error": "not found"})
        except Exception as e:
            self._send(502, {"error": str(e)})


def warm_cache():
    for lang in names.LANGS:
        try:
            get_weather_cached(places.WADE_LAT, places.WADE_LON, lang)
        except Exception as e:
            log_event("warn", "warm_cache_skip", target=f"weather:{lang}", error=repr(e))
    for crop in msamb.COMMODITIES:
        try:
            get_mandi_cached(crop)
        except Exception as e:
            log_event("warn", "warm_cache_skip", target=f"mandi:{crop}", error=repr(e))
    try:
        govt_data.get_soil_rainfall(places.WADE_LAT, places.WADE_LON, "mr")
    except Exception as e:
        log_event("warn", "warm_cache_skip", target="soil_rainfall", error=repr(e))


def start_background_sync(interval_minutes: int) -> Optional[threading.Event]:
    """Periodically warm weather, mandi, and soil caches without blocking requests."""
    if interval_minutes <= 0:
        return None
    stop_event = threading.Event()
    interval_sec = max(60, int(interval_minutes) * 60)

    def _loop():
        while not stop_event.is_set():
            try:
                warm_cache()
                monitoring.record_sync(True, "ok")
                log_event("info", "bg_sync", status="ok")
            except Exception as e:
                monitoring.record_sync(False, str(e))
                log_event("error", "bg_sync", status="failed", error=repr(e))
            stop_event.wait(interval_sec)

    thread = threading.Thread(target=_loop, name="shivar-bg-sync", daemon=True)
    thread.start()
    return stop_event


if __name__ == "__main__":
    ap = argparse.ArgumentParser()
    ap.add_argument("--host", default="0.0.0.0")
    ap.add_argument("--port", type=int, default=int(os.environ.get("PORT", "8080")))
    ap.add_argument(
        "--sync-interval-min",
        type=int,
        default=int(os.environ.get("SHIVAR_SYNC_INTERVAL_MIN", "0")),
        help="Background cache refresh interval in minutes (0 disables)",
    )
    ap.add_argument("--warm", action="store_true", help="Pre-populate cache and exit")
    a = ap.parse_args()
    if a.warm:
        warm_cache()
        print("Cache warmed in", CACHE_DIR)
    else:
        httpd = ThreadingHTTPServer((a.host, a.port), Handler)
        stop_sync = start_background_sync(a.sync_interval_min)

        def _handle_shutdown(signum, _frame):
            log_event("info", "server_shutdown", signal=signum)
            if stop_sync is not None:
                stop_sync.set()
            threading.Thread(target=httpd.shutdown, daemon=True).start()

        signal.signal(signal.SIGTERM, _handle_shutdown)
        signal.signal(signal.SIGINT, _handle_shutdown)

        log_event(
            "info",
            "server_start",
            host=a.host,
            port=a.port,
            sync_interval_min=a.sync_interval_min,
            cache_dir=str(CACHE_DIR),
        )
        try:
            httpd.serve_forever()
        finally:
            if stop_sync is not None:
                stop_sync.set()
            httpd.server_close()
