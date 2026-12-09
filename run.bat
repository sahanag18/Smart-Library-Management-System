@echo off
setlocal

cd /d "%~dp0"

if exist "%~dp0oracleJdk-27\bin\java.exe" (
    set "JAVA_EXE=%~dp0oracleJdk-27\bin\java.exe"
) else (
    set "JAVA_EXE=java"
)

set "JAR=%~dp0target\smart-library-management-system-1.0.0-jar-with-dependencies.jar"

if not exist "%JAR%" (
    echo The executable JAR was not found.
    echo Run mvnw.cmd clean package first.
    pause
    exit /b 1
)

"%JAVA_EXE%" -jar "%JAR%"
exit /b %errorlevel%
