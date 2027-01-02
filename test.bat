@echo off
setlocal
 title CUBEVERSE Tests
powershell.exe -NoLogo -NoProfile -ExecutionPolicy Bypass -File "%~dp0test.ps1" %*
set "RC=%ERRORLEVEL%"
if not "%RC%"=="0" echo TESTS FAILED. See the error above.
exit /b %RC%
