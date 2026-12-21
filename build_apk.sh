#!/usr/bin/env bash
set -e

echo "=================================================="
echo "  GlassHome - Infinix GT 50 Pro APK Builder"
echo "=================================================="

if [ ! -f "./debug.keystore" ]; then
  echo "[INFO] Membuat debug.keystore lokal..."
  keytool -genkeypair -v -keystore ./debug.keystore -storepass android -alias androiddebugkey -keypass android -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Android Debug,O=Android,C=US"
fi

chmod +x ./gradlew
./gradlew assembleDebug --no-daemon

echo ""
echo "[SUKSES] APK siap di: app/build/outputs/apk/debug/app-debug.apk"
