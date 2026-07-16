@echo off
setlocal enabledelayedexpansion

REM === Locate a Java 17+ JDK (required by Spring Boot) ===
REM Priority:
REM   1) APP_JAVA_HOME environment variable
REM   2) scripts\java-home.local.txt (first line = JDK path; not committed to git)
REM   3) system JAVA_HOME
REM   4) java on PATH

set "APP_JDK="

if defined APP_JAVA_HOME set "APP_JDK=%APP_JAVA_HOME%"

if not defined APP_JDK if exist "%~dp0java-home.local.txt" (
  for /f "usebackq delims=" %%p in ("%~dp0java-home.local.txt") do if not defined APP_JDK set "APP_JDK=%%p"
)

if not defined APP_JDK if defined JAVA_HOME set "APP_JDK=%JAVA_HOME%"

if defined APP_JDK (
  if not exist "!APP_JDK!\bin\java.exe" (
    echo [APP] Invalid JDK path, bin\java.exe not found: !APP_JDK!
    pause
    exit /b 1
  )
  set "JAVA_HOME=!APP_JDK!"
  set "PATH=!APP_JDK!\bin;!PATH!"
)

where java >NUL 2>&1
if errorlevel 1 (
  echo [APP] java not found. Install Java 17+, or set APP_JAVA_HOME, or put the JDK path in scripts\java-home.local.txt.
  pause
  exit /b 1
)

REM === Require Java major version >= 17 ===
set "RAWVER="
for /f "tokens=3" %%v in ('java -version 2^>^&1 ^| findstr /i "version"') do if not defined RAWVER set "RAWVER=%%~v"

set "JAVA_MAJOR="
for /f "tokens=1,2 delims=." %%a in ("%RAWVER%") do (
  if "%%a"=="1" (set "JAVA_MAJOR=%%b") else (set "JAVA_MAJOR=%%a")
)

if not defined JAVA_MAJOR (
  echo [APP] Could not detect Java version from: %RAWVER% -- trying to start anyway...
) else (
  if !JAVA_MAJOR! LSS 17 (
    echo [APP] Detected Java !JAVA_MAJOR! but this project needs Java 17+ ^(21 recommended^).
    echo [APP] Point the script to a newer JDK using either:
    echo [APP]   - set APP_JAVA_HOME=^<path-to-jdk^>
    echo [APP]   - write the JDK path into scripts\java-home.local.txt
    pause
    exit /b 1
  )
)

echo [APP] Using Java !JAVA_MAJOR! ^(JAVA_HOME=%JAVA_HOME%^)

cd /d "%~dp0\..\spring-app"

REM Prefer mvnw.cmd, else mvn
REM NOTE: use an explicit .\ path -- this machine sets NoDefaultCurrentDirectoryInExePath,
REM so cmd will NOT find mvnw.cmd via the current directory.
if exist mvnw.cmd (
  call .\mvnw.cmd -q spring-boot:run
) else (
  call mvn -q -DskipTests spring-boot:run
)

if errorlevel 1 (
  echo.
  echo [APP] Backend exited with an error. See messages above.
  pause
)

endlocal
