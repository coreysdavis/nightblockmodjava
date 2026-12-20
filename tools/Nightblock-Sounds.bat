@echo off
rem Nightblock Sound Manager: file your own music and sound effects into Nightblock, and move them between computers.
rem Keep this next to nightblock-sounds.ps1. Another game folder: add  -Instance "<folder>"  after the .ps1 below.
start "" powershell -NoProfile -ExecutionPolicy Bypass -WindowStyle Hidden -File "%~dp0nightblock-sounds.ps1" %*
