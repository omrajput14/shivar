# Shivar (KrishiMitra) — Production Deployment Guide

This guide covers deploying the always-on HTTPS backend (Render or Docker VPS), monitoring operational health, and building a signed production Android APK for farmers in Wade / Chalisgaon.

---

## 1. Backend Environment Variables

Copy `.env.example` to `.env` for local/VPS use (never commit `.env`):

| Variable | Purpose | Recommended Production Value |
| --- | --- | --- |
| `GEMINI_API_KEY` | Gemini generation, vision, and embeddings | Secret (never expose in Android) |
| `DATA_GOV_IN_KEY` | Agmarknet / data.gov.in mandi rates | Secret |
| `GEMINI_SCAN_MODEL` | Primary Gemini model | `gemini-3.5-flash-lite` |
| `PORT` | HTTP listen port | `8080` (auto-set by Render) |
| `SHIVAR_CACHE_DIR` | Persistent cache & SQLite directory (`mandi_history.db`, `rag_vectors.db`) | `/data/cache` |
| `SHIVAR_SYNC_INTERVAL_MIN` | Background cache refresh interval (weather + mandi + soil) | `180` |

> **Before wide rollout:** Verify current Gemini API pricing and free-tier rate limits (`gemini-embedding-001` free tier enforces 100 req/min). Chunk embeddings are cached permanently in `rag_vectors.db` inside `SHIVAR_CACHE_DIR`, and queries use a 128-entry LRU cache.

---

## 2. Option A — Render Deploy (Recommended, 1-Click HTTPS)

1. Push the repository to GitHub.
2. In Render, choose **New → Blueprint** and point it to this repo — it reads `render.yaml` automatically.
3. Supply `GEMINI_API_KEY` and `DATA_GOV_IN_KEY` when prompted.
4. Render builds `backend/Dockerfile`, mounts a 1 GB persistent disk at `/data/cache`, enables automatic TLS (HTTPS), and monitors `/health`.
5. Note your live HTTPS URL (for example, `https://shivar-krishimitra-api.onrender.com`).

---

## 3. Option B — Self-Hosted Docker / VPS

```bash
cp .env.example .env
# Edit .env with GEMINI_API_KEY and DATA_GOV_IN_KEY
docker compose up -d --build
curl http://127.0.0.1:8080/health
```

Put Caddy, Nginx, or Cloudflare Tunnel in front of port `8080` for HTTPS. Persistent mandi history and RAG vector caches live in the `shivar_cache` volume mounted at `/data/cache`.

---

## 4. Monitoring & Observability

- **Health probe:** `GET /health` → returns `status`, `uptime_sec`, `gemini_configured`, `rag_docs` (33), `last_sync_at`, and `last_sync_ok`.
- **JSON metrics:** `GET /metrics` → request counts, 4xx/5xx totals, background sync stats, and per-endpoint `p50_ms` / `p95_ms`.
- **Prometheus format:** `GET /metrics?format=prom` (or `Accept: text/plain`) → Prometheus counters and gauges (`shivar_http_requests_total`, `shivar_sync_runs_total`, etc.).

---

## 5. Building a Signed Release Android APK

### Create a permanent release keystore (one time — keep safe & backed up!)

```bash
keytool -genkeypair -v \
  -keystore shivar-release.jks \
  -alias shivar \
  -keyalg RSA -keysize 2048 -validity 10000
```

> Never commit `shivar-release.jks` or `keystore.properties` (both are gitignored).

### Build locally

Create `android/keystore.properties`:

```properties
storeFile=/absolute/path/to/shivar-release.jks
storePassword=YOUR_STORE_PASSWORD
keyAlias=shivar
keyPassword=YOUR_KEY_PASSWORD
```

Then build the R8-minified release APK pointed at your live HTTPS backend:

```bash
cd android
./gradlew :app:testDebugUnitTest :app:assembleRelease \
  -PshivarApiBaseUrl=https://shivar-krishimitra-api.onrender.com
```

Output APK: `android/app/build/outputs/apk/release/app-release.apk`.

### Automated GitHub Actions Release

Add these GitHub repository **Secrets / Variables**:
- **Variable:** `SHIVAR_API_BASE_URL` = `https://your-live-backend.example.com`
- **Secrets:**
  - `SHIVAR_KEYSTORE_BASE64` = `base64 -i shivar-release.jks | tr -d '\n'`
  - `SHIVAR_KEYSTORE_PASSWORD`
  - `SHIVAR_KEY_ALIAS`
  - `SHIVAR_KEY_PASSWORD`

Tag a release to trigger `.github/workflows/release-apk.yml` automatically:

```bash
git tag v1.0.0
git push origin v1.0.0
```
