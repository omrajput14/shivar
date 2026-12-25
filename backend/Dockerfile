FROM python:3.12-slim

ENV PYTHONDONTWRITEBYTECODE=1 \
    PYTHONUNBUFFERED=1 \
    PORT=8080 \
    SHIVAR_CACHE_DIR=/data/cache \
    SHIVAR_SYNC_INTERVAL_MIN=180

WORKDIR /app

COPY backend/requirements.txt /app/backend/requirements.txt
RUN pip install --no-cache-dir -r /app/backend/requirements.txt

COPY backend/ /app/backend/

RUN mkdir -p /data/cache \
    && useradd --create-home --shell /usr/sbin/nologin shivar \
    && chown -R shivar:shivar /app /data/cache

USER shivar

EXPOSE 8080

HEALTHCHECK --interval=30s --timeout=5s --start-period=10s --retries=3 \
  CMD python -c "import os, urllib.request; urllib.request.urlopen(f'http://127.0.0.1:{os.environ.get(\"PORT\", \"8080\")}/health', timeout=4)"

CMD ["sh", "-c", "python /app/backend/server.py --host 0.0.0.0 --port ${PORT:-8080}"]
