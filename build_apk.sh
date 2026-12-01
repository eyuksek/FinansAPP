#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$SCRIPT_DIR"

if [ ! -f debug.keystore ] && [ -f debug.keystore.base64 ]; then
  echo "debug.keystore oluşturuluyor..."
  base64 -d debug.keystore.base64 > debug.keystore
fi

echo "OneVault APK derleniyor..."
if command -v gradle >/dev/null 2>&1; then
  gradle :app:assembleDebug
elif [ -x ./gradlew ]; then
  ./gradlew :app:assembleDebug
else
  echo "Hata: Sistemde 'gradle' bulunamadı. Lütfen Gradle 9.3.1 kurun veya GitHub Actions üzerinden çalıştırın." >&2
  exit 1
fi

cp app/build/outputs/apk/debug/app-debug.apk ./OneVault.apk
echo "APK hazır: $(pwd)/OneVault.apk"
