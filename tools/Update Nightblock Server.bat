@echo off
rem Updates the Nightblock server in this folder to the newest version on GitHub. Stop the server first.
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0update-nightblock.ps1" -Server "%~dp0."
pause
