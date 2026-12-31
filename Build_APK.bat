@echo off
chcp 65001 >nul
setlocal enabledelayedexpansion

set "TOOLS_ROOT=C:\Users\prama\.gemini\antigravity\scratch\.build-tools"
set "ANDROID_SDK_ROOT=%TOOLS_ROOT%\android-sdk"
set "ANDROID_HOME=%ANDROID_SDK_ROOT%"
set "GRADLE_BAT=%TOOLS_ROOT%\gradle\gradle-8.7\bin\gradle.bat"

for /d %%D in ("%TOOLS_ROOT%\jdk17\jdk-*") do set "JAVA_HOME=%%D"

if not exist "%JAVA_HOME%\bin\java.exe" (
    echo [ERROR] Portable JDK 17 not found under "%TOOLS_ROOT%\jdk17"
    pause
    exit /b 1
)
if not exist "%ANDROID_SDK_ROOT%" (
    echo [ERROR] Android SDK not found at "%ANDROID_SDK_ROOT%"
    pause
    exit /b 1
)
if not exist "%GRADLE_BAT%" (
    echo [ERROR] Portable Gradle 8.7 not found at "%GRADLE_BAT%"
    pause
    exit /b 1
)

set "APP_VERSION="
for /f "tokens=2 delims==" %%V in ('findstr /r /c:"versionName[ ]*=" "%~dp0android\app\build.gradle.kts"') do (
    set "RAW_VER=%%~V"
    set "RAW_VER=!RAW_VER: =!"
    set "APP_VERSION=!RAW_VER:"=!"
)
if not defined APP_VERSION (
    echo [ERROR] Could not parse versionName from "%~dp0android\app\build.gradle.kts"
    pause
    exit /b 1
)

set "PATH=%JAVA_HOME%\bin;%ANDROID_SDK_ROOT%\platform-tools;%ANDROID_SDK_ROOT%\build-tools\34.0.0;%PATH%"

echo ==========================================================
echo   Building Signed AION V Cockpit Launcher APK...
echo   Project : %~dp0
echo   Version : v%APP_VERSION%
echo ==========================================================

cd /d "%~dp0android"
call "%GRADLE_BAT%" assembleRelease --no-daemon
if errorlevel 1 (
    echo [ERROR] Gradle build failed!
    pause
    exit /b 1
)

set "APK_SRC=%~dp0android\app\build\outputs\apk\release\app-release.apk"
set "APK_UNSIGNED=%~dp0android\app\build\outputs\apk\release\app-release-unsigned.apk"
set "APK_OUT=%~dp0AION-V-Cockpit-Launcher-v%APP_VERSION%.apk"

if not exist "%APK_SRC%" (
    if exist "%APK_UNSIGNED%" (
        echo [ERROR] Build produced app-release-unsigned.apk — signing keystore "android\aion-v-release.jks" is missing!
    ) else (
        echo [ERROR] Expected APK not found: "%APK_SRC%"
    )
    pause
    exit /b 1
)

copy /y "%APK_SRC%" "%APK_OUT%" >nul
if errorlevel 1 (
    echo [ERROR] Failed to copy APK to "%APK_OUT%"
    pause
    exit /b 1
)
echo.
echo [SUCCESS] Updated: "%APK_OUT%"
pause
