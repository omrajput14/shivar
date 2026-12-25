#!/usr/bin/env bash
# Safe online SQLite backup (mandi_history.db + rag_vectors.db) to AWS S3.
# Usage:
#   SHIVAR_BACKUP_BUCKET=my-shivar-backups ./scripts/backup_sqlite_s3.sh
#   ./scripts/backup_sqlite_s3.sh --dry-run
set -euo pipefail

DRY_RUN=0
if [[ "${1:-}" == "--dry-run" ]]; then
  DRY_RUN=1
fi

BUCKET="${SHIVAR_BACKUP_BUCKET:-}"
AWS_REGION="${AWS_REGION:-ap-south-1}"
CONTAINER="${SHIVAR_API_CONTAINER:-shivar-krishimitra-api}"
CACHE_DIR="${SHIVAR_CACHE_DIR:-/data/cache}"
DATE_UTC="$(date -u +%Y-%m-%d)"
TMP_LOCAL="$(mktemp -d)"
TMP_CONTAINER="/tmp/shivar_backup_$$"

cleanup() {
  rm -rf "$TMP_LOCAL"
  docker exec "$CONTAINER" rm -rf "$TMP_CONTAINER" >/dev/null 2>&1 || true
}
trap cleanup EXIT

if [[ "$DRY_RUN" -eq 0 && -z "$BUCKET" ]]; then
  echo "ERROR: SHIVAR_BACKUP_BUCKET is required (or pass --dry-run)." >&2
  exit 1
fi

if ! docker inspect "$CONTAINER" >/dev/null 2>&1; then
  echo "ERROR: Container '$CONTAINER' is not running." >&2
  exit 1
fi

echo "Creating online SQLite snapshots from ${CONTAINER}:${CACHE_DIR}..."
docker exec -i "$CONTAINER" python - "$CACHE_DIR" "$TMP_CONTAINER" <<'PY'
import os
import sqlite3
import sys

cache_dir, out_dir = sys.argv[1], sys.argv[2]
os.makedirs(out_dir, exist_ok=True)
found = 0
for name in ("mandi_history.db", "rag_vectors.db"):
    src_path = os.path.join(cache_dir, name)
    if not os.path.exists(src_path):
        print(f"skip {name} (not found)")
        continue
    dst_path = os.path.join(out_dir, name)
    src = sqlite3.connect(src_path)
    dst = sqlite3.connect(dst_path)
    try:
        src.backup(dst)
    finally:
        dst.close()
        src.close()
    found += 1
    print(f"snapshotted {name} ({os.path.getsize(dst_path)} bytes)")
if found == 0:
    print("WARNING: No SQLite databases found to back up.")
PY

uploaded=0
for name in mandi_history.db rag_vectors.db; do
  if ! docker exec "$CONTAINER" test -f "${TMP_CONTAINER}/${name}"; then
    continue
  fi
  docker cp "${CONTAINER}:${TMP_CONTAINER}/${name}" "${TMP_LOCAL}/${name}"
  gzip -9 "${TMP_LOCAL}/${name}"
  gz_path="${TMP_LOCAL}/${name}.gz"
  if [[ "$DRY_RUN" -eq 1 ]]; then
    echo "[dry-run] would upload ${name}.gz ($(wc -c < "$gz_path" | tr -d ' ') bytes) -> s3://${BUCKET:-<bucket>}/shivar-backups/${DATE_UTC}/${name}.gz"
  else
    aws s3 cp "$gz_path" "s3://${BUCKET}/shivar-backups/${DATE_UTC}/${name}.gz" \
      --region "$AWS_REGION" \
      --only-show-errors
    echo "Uploaded s3://${BUCKET}/shivar-backups/${DATE_UTC}/${name}.gz"
  fi
  uploaded=$((uploaded + 1))
done

echo "Backup complete (${uploaded} file(s))."
