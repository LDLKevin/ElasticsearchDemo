
@echo off
setlocal

REM App needs Java 21; system default is 1.8, so point at the STS-bundled JDK 21
set "JAVA_HOME=D:\IDE\sts-4.30.0.RELEASE\plugins\org.eclipse.justj.openjdk.hotspot.jre.full.win32.x86_64_21.0.6.v20250130-0529\jre"
set "PATH=%JAVA_HOME%\bin;%PATH%"

set JAVA_EXE=java
for /f "delims=" %%i in ('where %JAVA_EXE% 2^>NUL') do set JAVA_FOUND=%%i
if not defined JAVA_FOUND (
  echo [APP] Java not found in PATH. Please install Java 21+ and try again.
  pause
  exit /b 1
)

cd /d "%~dp0\..\spring-app"

REM Prefer mvnw.cmd, else mvn
if exist mvnw.cmd (
  call mvnw.cmd -q spring-boot:run
) else (
  mvn -q -DskipTests spring-boot:run
)

endlocal
