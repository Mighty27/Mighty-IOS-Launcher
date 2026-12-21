@echo off
echo ==================================================
echo   GlassHome - Infinix GT 50 Pro APK Builder
echo ==================================================
call gradlew.bat assembleDebug --no-daemon
if %errorlevel% neq 0 (
    echo [ERROR] Build gagal. Periksa pesan error di atas.
    exit /b %errorlevel%
)
echo.
echo [SUKSES] APK siap di:
echo app\build\outputs\apk\debug\app-debug.apk
pause
