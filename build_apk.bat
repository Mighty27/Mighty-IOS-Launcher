@echo off
echo ==================================================
echo   GlassHome - Infinix GT 50 Pro APK Builder
echo ==================================================
if not exist "debug.keystore" (
    echo [INFO] Membuat debug.keystore lokal...
    keytool -genkeypair -v -keystore debug.keystore -storepass android -alias androiddebugkey -keypass android -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Android Debug,O=Android,C=US"
)
call gradlew.bat assembleDebug --no-daemon
if %errorlevel% neq 0 (
    echo [ERROR] Build gagal. Periksa pesan error di atas.
    exit /b %errorlevel%
)
echo.
echo [SUKSES] APK siap di:
echo app\build\outputs\apk\debug\app-debug.apk
pause
