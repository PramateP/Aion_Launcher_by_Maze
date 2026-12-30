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
if not exist "%GRADLE_BAT%" (
    echo [ERROR] Portable Gradle 8.7 not found at "%GRADLE_BAT%"
    pause
    exit /b 1
)

set "PATH=%JAVA_HOME%\bin;%ANDROID_SDK_ROOT%\platform-tools;%ANDROID_SDK_ROOT%\build-tools\34.0.0;%PATH%"

echo ==========================================================
echo   Building Signed AION V Cockpit Launcher APK...
echo   Project : %~dp0
echo ==========================================================

cd /d "%~dp0android"
call "%GRADLE_BAT%" assembleRelease --no-daemon
if errorlevel 1 (
    echo [ERROR] Gradle build failed!
    pause
    exit /b 1
)

copy /y "%~dp0android\app\build\outputs\apk\release\app-release.apk" "%~dp0AION-V-Cockpit-Launcher-v2.14.0.apk" >nul
echo.
echo [SUCCESS] Updated: "%~dp0AION-V-Cockpit-Launcher-v2.14.0.apk"
pause
