@echo off
chcp 65001 > nul
cd /d "%~dp0"

echo [1/2] Compilation via Maven...
call mvn -q compile
if errorlevel 1 (
    echo [ERREUR] Echec de la compilation Maven.
    pause
    exit /b 1
)

echo [2/2] Execution de PatientQrGenerator...
call mvn -q exec:java -Dexec.mainClass="PatientQrGenerator" -Dexec.args="%*"
if errorlevel 1 (
    echo [ERREUR] Echec lors de l'execution de PatientQrGenerator.
    pause
    exit /b 1
)

pause