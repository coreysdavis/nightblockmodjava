@echo off
rem Updates Nightblock in the CurseForge instance "Nightblock" to the newest version on GitHub.
rem For a Modrinth App profile: add -Modrinth after the .ps1 below. Close the game first.
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0update-nightblock.ps1" %*
pause
