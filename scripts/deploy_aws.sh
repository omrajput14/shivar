#!/usr/bin/env bash
# Health-checked AWS EC2/Lightsail deploy script with automatic rollback.
set -euo pipefail

COMPOSE_FILE="${COMPOSE_FILE:-docker-compose.prod.yml}"
HEALTH_URL="${HEALTH_URL:-http://127.0.0.1:8080/health}"
CONTAINER="${SHIVAR_API_CONTAINER:-shivar-krishimitra-api}"
MAX_ATTEMPTS=15
SLEEP_SEC=2

check_health() {
  local body
  body="$(curl -fsS --max-time 4 "$HEALTH_URL" 2>/dev/null)" || return 1
  grep -q '"status": *"ok"' <<<"$body"
}

PREV_IMAGE_ID="$(docker image inspect -f '{{.Id}}' shivar-api:latest 2>/dev/null || true)"
NEW_TAG="$(git rev-parse --short HEAD 2>/dev/null || date -u +%Y%m%d%H%M%S)"

echo "Building shivar-api:${NEW_TAG} (previous: ${PREV_IMAGE_ID:-none})..."
docker build -f backend/Dockerfile -t "shivar-api:${NEW_TAG}" -t shivar-api:latest .

echo "Deploying stack via ${COMPOSE_FILE}..."
docker compose -f "$COMPOSE_FILE" up -d

for i in $(seq 1 "$MAX_ATTEMPTS"); do
  if check_health; then
    echo "Health check passed on attempt ${i}/${MAX_ATTEMPTS} (tag: ${NEW_TAG})."
    exit 0
  fi
  sleep "$SLEEP_SEC"
done

echo "ERROR: Health check failed after $((MAX_ATTEMPTS * SLEEP_SEC))s." >&2
echo "--- Last 50 lines of ${CONTAINER} ---" >&2
docker logs --tail 50 "$CONTAINER" >&2 || true

if [[ -n "$PREV_IMAGE_ID" ]]; then
  echo "Rolling back shivar-api:latest -> ${PREV_IMAGE_ID}..." >&2
  docker tag "$PREV_IMAGE_ID" shivar-api:latest
  docker compose -f "$COMPOSE_FILE" up -d --no-deps api
  for i in $(seq 1 "$MAX_ATTEMPTS"); do
    if check_health; then
      echo "Rollback succeeded on attempt ${i}/${MAX_ATTEMPTS}." >&2
      exit 1
    fi
    sleep "$SLEEP_SEC"
  done
  echo "CRITICAL: Rollback health check also failed!" >&2
else
  echo "No previous image found to roll back to." >&2
fi

exit 1
