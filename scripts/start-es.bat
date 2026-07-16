
@echo off
setlocal enabledelayedexpansion

REM Anchor to this script's folder so double-click / any cwd both work
cd /d "%~dp0"

REM === Config ===
set ES_VERSION=9.1.2
set ES_ZIP=elasticsearch-%ES_VERSION%-windows-x86_64.zip
set ES_DIR=elasticsearch-%ES_VERSION%
set ES_URL=https://artifacts.elastic.co/downloads/elasticsearch/%ES_ZIP%

echo [ES] Checking Elasticsearch in current directory...
if exist "%ES_DIR%\bin\elasticsearch.bat" (
  echo [ES] Found %ES_DIR%.
) else (
  if exist "%ES_ZIP%" (
    echo [ES] Found local %ES_ZIP%, extracting...
  ) else (
    echo [ES] Downloading %ES_ZIP% from official site...
    powershell -Command "try { Invoke-WebRequest -Uri '%ES_URL%' -OutFile '%ES_ZIP%' -UseBasicParsing } catch { Write-Error $_; exit 1 }"
    if errorlevel 1 (
      echo [ES] Download failed. Please download manually and place %ES_ZIP% next to this script.
      exit /b 1
    )
  )
  powershell -Command "Expand-Archive -Path '%ES_ZIP%' -DestinationPath '.' -Force"
)

REM === Configure single-node and disable security for demo ===
echo xpack.security.enabled: false> "%ES_DIR%\config\elasticsearch.yml"
echo discovery.type: single-node>> "%ES_DIR%\config\elasticsearch.yml"

REM === Reduce heap for demo ===
powershell -Command "(Get-Content '%ES_DIR%\config\jvm.options') | ForEach-Object { $_ -replace '^-Xms.*', '-Xms512m' } | ForEach-Object { $_ -replace '^-Xmx.*', '-Xmx512m' } | Set-Content '%ES_DIR%\config\jvm.options'"

echo [ES] Starting Elasticsearch...
start "%ES_DIR%" "%CD%\%ES_DIR%\bin\elasticsearch.bat"

echo.
echo [ES] Launched. Open http://localhost:9200 to verify.
echo.
pause
