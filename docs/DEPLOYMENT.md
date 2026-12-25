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

## 2. Option A — AWS Mumbai (`ap-south-1`) EC2 / Lightsail (Recommended for Persistent SQLite)

Best low-cost production setup for persistent `mandi_history.db`, `rag_vectors.db`, automatic HTTPS, and `zstd`/`gzip` compression via Caddy.

1. Launch an Ubuntu 22.04/24.04 **EC2 `t3.micro` (Free Tier)** or **Lightsail (`$5/mo`)** instance in **Mumbai (`ap-south-1`)**. Open inbound TCP ports **80** and **443** (plus **22** for SSH) in the security group/firewall.
2. Install Docker + Docker Compose plugin and AWS CLI on the server, clone this repo, and create `.env`:
   ```bash
   cp .env.example .env
   # Set GEMINI_API_KEY, DATA_GOV_IN_KEY, and SHIVAR_DOMAIN=api.yourdomain.in
   ```
3. Point your domain's DNS `A` record at the instance IP (leave `SHIVAR_DOMAIN` unset for plain HTTP on port 80 while testing). Caddy automatically provisions Let's Encrypt HTTPS and serves `zstd`/`gzip` compression via `deploy/Caddyfile`.
4. Deploy with automatic health-check verification and rollback:
   ```bash
   chmod +x scripts/deploy_aws.sh scripts/backup_sqlite_s3.sh
   ./scripts/deploy_aws.sh
   ```
   If `GET /health` fails to report `"status": "ok"` within 30s, the script prints the last 50 log lines and automatically rolls back to the previous `shivar-api:latest` image.
5. Schedule daily online SQLite backups to an S3 bucket in `ap-south-1` (attach an IAM role with `s3:PutObject` on the bucket prefix):
   ```cron
   # 02:30 IST daily (21:00 UTC)
   0 21 * * * SHIVAR_BACKUP_BUCKET=your-shivar-backups AWS_REGION=ap-south-1 /home/ubuntu/shivar/scripts/backup_sqlite_s3.sh >> /var/log/shivar-backup.log 2>&1
   ```
6. Inspect structured JSON logs and metrics:
   ```bash
   docker logs -f shivar-krishimitra-api
   curl -s http://127.0.0.1:8080/health
   curl -s http://127.0.0.1:8080/metrics
   ```

> **Note on caching & Redis:** Shivar already uses a 3-layer cache (on-device Room SQLite, OkHttp 10 MB HTTP disk cache, and backend persistent disk/SQLite cache with 3h–6h TTLs + permanent RAG embeddings). Redis is intentionally omitted until you run 2+ backend instances behind a load balancer.

---

## 3. Option B — Render Deploy (1-Click Managed HTTPS)

1. Push the repository to GitHub.
2. In Render, choose **New → Blueprint** and point it to this repo — it reads `render.yaml` automatically.
3. Supply `GEMINI_API_KEY` and `DATA_GOV_IN_KEY` when prompted.
4. Render builds `backend/Dockerfile`, mounts a 1 GB persistent disk at `/data/cache`, enables automatic TLS (HTTPS), and monitors `/health`.
5. Note your live HTTPS URL (for example, `https://shivar-krishimitra-api.onrender.com`).

---

## 4. Option C — Simple Local Docker

```bash
cp .env.example .env
# Edit .env with GEMINI_API_KEY and DATA_GOV_IN_KEY
docker compose up -d --build
curl http://127.0.0.1:8080/health
```

Put Caddy, Nginx, or Cloudflare Tunnel in front of port `8080` for HTTPS. Persistent mandi history and RAG vector caches live in the `shivar_cache` volume mounted at `/data/cache`.

---

## 5. Monitoring & Observability

- **Health probe:** `GET /health` → returns `status`, `uptime_sec`, `gemini_configured`, `rag_docs` (33), `last_sync_at`, `last_sync_ok`, and `circuits_open`.
- **JSON metrics:** `GET /metrics` → request counts, 4xx/5xx totals, background sync stats, upstream `circuits` state (`closed`/`open`/`half_open`), and per-endpoint `p50_ms` / `p95_ms`.
- **Prometheus format:** `GET /metrics?format=prom` (or `Accept: text/plain`) → Prometheus counters and gauges (`shivar_http_requests_total`, `shivar_sync_runs_total`, etc.).
- **Structured logs:** `SHIVAR_LOG_FORMAT=json` (default) emits 1-line JSON access/error logs to stdout for CloudWatch Logs or `docker logs`.

---

## 6. Building a Signed Release Android APK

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
