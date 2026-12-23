@REM Maven Wrapper startup script for Windows
@echo off
setlocal
cd /d "%~dp0"

if not exist "%CD%\.mvn\wrapper\maven-wrapper.jar" (
    echo Maven Wrapper jar not found: %CD%\.mvn\wrapper\maven-wrapper.jar >&2
    exit /b 1
)

java "-Dmaven.multiModuleProjectDirectory=%CD%" "-classpath" "%CD%\.mvn\wrapper\maven-wrapper.jar" org.apache.maven.wrapper.MavenWrapperMain %*
exit /b %ERRORLEVEL%
