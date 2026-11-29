@echo off
rem TV-Apps starten (Endless) - je kunt ook APK-bestanden op dit bestand slepen
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0TV-Apps.ps1" %*
