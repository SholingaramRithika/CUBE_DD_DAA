@echo off
setlocal EnableExtensions
 title CUBEVERSE Launcher
cd /d "%~dp0.."
echo ==============================================
echo   CUBEVERSE  ROLL - COLLECT - CONQUER
echo ==============================================
echo Project: %CD%
echo.
powershell.exe -NoLogo -NoProfile -ExecutionPolicy Bypass -File "%~dp0run.ps1"
set "RC=%ERRORLEVEL%"
echo.
if not "%RC%"=="0" (
  echo CUBEVERSE DID NOT START. Read the error above.
) else (
  echo CUBEVERSE startup checks passed. Keep the Backend and Frontend windows open.
)
echo.
echo This is only the launcher window. Press any key to close it.
pause >nul
exit /b %RC%
