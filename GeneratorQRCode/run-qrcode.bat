@echo off
chcp 65001 > nul

:: Se positionner dans le dossier du script
cd /d "%~dp0"

set "BIN_DIR=bin"
set "CP=lib\core-3.5.3.jar;lib\javase-3.5.3.jar;lib\gson-2.10.1.jar"

:: Nettoyage et creation du dossier bin temporaire
if exist "%BIN_DIR%" rmdir /s /q "%BIN_DIR%"
mkdir "%BIN_DIR%"

echo [1/2] Compilation de PatientQrGenerator.java...
javac -encoding UTF-8 -d "%BIN_DIR%" -cp "%CP%" src\PatientQrGenerator.java
if errorlevel 1 (
    echo [ERREUR] Echec de la compilation.
    pause
    exit /b 1
)

echo [2/2] Execution de PatientQrGenerator...
java -Dfile.encoding=UTF-8 -cp "%BIN_DIR%;%CP%" PatientQrGenerator
if errorlevel 1 (
    echo [ERREUR] Echec lors de l'execution.
    pause
    exit /b 1
)

pause