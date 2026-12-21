#!/usr/bin/env bash
set -e

echo "=================================================="
echo "  GlassHome - Infinix GT 50 Pro APK Builder"
echo "=================================================="

chmod +x ./gradlew
./gradlew assembleDebug --no-daemon

echo ""
echo "[SUKSES] APK siap di: app/build/outputs/apk/debug/app-debug.apk"
