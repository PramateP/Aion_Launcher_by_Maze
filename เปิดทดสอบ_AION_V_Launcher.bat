@echo off
chcp 65001 >nul
echo Starting GAC AION V Cockpit Launcher & API Bridge on http://localhost:8787 ...
start "" "http://localhost:8787"
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0gac-bridge\start-launcher-server.ps1" -Port 8787
