
@echo off
setlocal
set WRAPPER_JAR=.mvn\wrapper\maven-wrapper.jar
set WRAPPER_URL=https://repo.maven.apache.org/maven2/org/apache/maven/wrapper/maven-wrapper/3.3.2/maven-wrapper-3.3.2.jar
if not exist "%WRAPPER_JAR%" (
  mkdir ".mvn\wrapper" 2>nul
  powershell -Command "Invoke-WebRequest -Uri '%WRAPPER_URL%' -OutFile '%WRAPPER_JAR%' -UseBasicParsing" || (
    echo Failed to download Maven Wrapper jar.
    exit /b 1
  )
)
java -classpath "%WRAPPER_JAR%" org.apache.maven.wrapper.MavenWrapperMain %*
