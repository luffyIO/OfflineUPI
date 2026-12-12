@echo off
echo Building Offline UPI APK...
echo.

REM Check if Android SDK is installed
if "%ANDROID_HOME%"=="" (
    echo ERROR: ANDROID_HOME environment variable is not set!
    echo Please install Android Studio and set ANDROID_HOME to your SDK path.
    pause
    exit /b 1
)

echo Android SDK found at: %ANDROID_HOME%
echo.

REM Clean previous builds
echo Cleaning previous builds...
call gradlew.bat clean
if errorlevel 1 (
    echo ERROR: Clean failed!
    pause
    exit /b 1
)

REM Build debug APK
echo Building debug APK...
call gradlew.bat assembleDebug
if errorlevel 1 (
    echo ERROR: Build failed!
    pause
    exit /b 1
)

echo.
echo ==========================================
echo BUILD SUCCESSFUL!
echo ==========================================
echo.
echo APK Location: app\build\outputs\apk\debug\app-debug.apk
echo.
pause