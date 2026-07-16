@echo off
setlocal

where npm >NUL 2>&1
if errorlevel 1 (
  echo [WEB] npm not found. Install Node.js 18+ first.
  pause
  exit /b 1
)

cd /d "%~dp0\..\frontend"

if not exist node_modules (
  echo [WEB] Installing dependencies...
  call npm install
)

echo [WEB] Starting Vite dev server at http://localhost:5173
echo [WEB] Other devices on the LAN: use http://^<this-machine-IP^>:5173
call npm run dev

endlocal
