#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT"

PYTHON="$ROOT/backend/.venv/bin/python"
if [[ ! -x "$PYTHON" ]]; then
  PYTHON="python3"
fi

if [[ -z "${JAVA_HOME:-}" && -d "/Applications/Android Studio.app/Contents/jbr/Contents/Home" ]]; then
  export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
fi
if [[ -z "${ANDROID_HOME:-}" && -d "$HOME/Library/Android/sdk" ]]; then
  export ANDROID_HOME="$HOME/Library/Android/sdk"
fi
if [[ -n "${JAVA_HOME:-}" ]]; then
  export PATH="$JAVA_HOME/bin:$PATH"
fi
if [[ -n "${ANDROID_HOME:-}" ]]; then
  export PATH="$ANDROID_HOME/platform-tools:$PATH"
fi

echo "==> [1/3] Backend unit & HTTP tests"
"$PYTHON" -m unittest discover -s backend -p "test_*.py" -v

echo "==> [2/3] Unified RAG v3 lexical benchmark"
"$PYTHON" backend/eval_rag.py --mode lexical

echo "==> [3/3] Android unit tests, Debug APK & R8 Release APK"
(cd "$ROOT/android" && ./gradlew :app:testDebugUnitTest :app:assembleDebug :app:assembleRelease --no-daemon)

echo "==> All CI checks passed."
