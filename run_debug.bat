@echo off
setlocal EnableExtensions
 title CUBEVERSE Launcher Diagnostics
cd /d "%~dp0.."
echo ===== CUBEVERSE WINDOWS DIAGNOSTICS =====
echo Project directory: %CD%
echo Script directory: %~dp0
echo.
echo ----- Java / Javac -----
where java 2>&1
java -version 2>&1
where javac 2>&1
javac -version 2>&1
echo.
echo ----- Node / npm -----
where node 2>&1
node -v 2>&1
where npm 2>&1
npm -v 2>&1
echo.
echo ----- Required project paths -----
if exist "backend\src\main\java" (echo Backend source folder: OK) else (echo Backend source folder: MISSING)
if exist "frontend\package.json" (echo Frontend package.json: OK) else (echo Frontend package.json: MISSING)
echo.
echo ----- Ports -----
netstat -ano | findstr ":8080 :5173"
echo.
echo ----- Starting verified launcher -----
call "%~dp0run.bat"
echo.
echo Diagnostics finished. Press any key to close.
pause >nul
