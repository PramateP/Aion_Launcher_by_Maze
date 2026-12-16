@echo off
chcp 65001 >nul
echo ==========================================================
echo   AION V Cockpit Launcher - Auto Install ^& Grant All
echo ==========================================================
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0gac-bridge\install-aibox-autogrant.ps1" %*
echo.
pause
