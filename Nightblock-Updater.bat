@echo off
rem Nightblock installer / updater. Download this one file once and double-click it whenever there is a new version.
rem  - In any normal folder (Desktop, Downloads): installs or updates Nightblock in your CurseForge instance "Nightblock".
rem    First time, it downloads the pack and tells you how to import it once.
rem  - Placed in a server folder (next to server.properties): updates that server's mods.
rem  - Modrinth App instead of CurseForge: run it as   Nightblock-Updater.bat -Modrinth
rem Close Minecraft (or stop the server) first. It fetches the newest updater script from GitHub each time.
setlocal
set "NB_PS1=%TEMP%\nightblock-update.ps1"
powershell -NoProfile -ExecutionPolicy Bypass -Command "[Net.ServicePointManager]::SecurityProtocol='Tls12'; try { Invoke-WebRequest -UseBasicParsing -Uri 'https://raw.githubusercontent.com/coreysdavis/nightblockmodjava/main/tools/update-nightblock.ps1' -OutFile $env:NB_PS1 } catch { Write-Host ('Could not reach GitHub: ' + $_.Exception.Message) -ForegroundColor Red; exit 1 }"
if errorlevel 1 goto end
if exist "%~dp0server.properties" (
    powershell -NoProfile -ExecutionPolicy Bypass -File "%NB_PS1%" -Server "%~dp0." %*
) else (
    powershell -NoProfile -ExecutionPolicy Bypass -File "%NB_PS1%" %*
)
:end
echo.
pause
