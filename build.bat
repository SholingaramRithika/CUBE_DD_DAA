@echo off
setlocal
 title CUBEVERSE Build
powershell.exe -NoLogo -NoProfile -ExecutionPolicy Bypass -File "%~dp0build.ps1" %*
set "RC=%ERRORLEVEL%"
if not "%RC%"=="0" echo BUILD FAILED. See the error above.
exit /b %RC%
