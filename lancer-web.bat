@echo off
chcp 65001 > nul
cd /d "%~dp0"
if not exist classes\ci\esatic\agence\serveur\PasserelleHttp.class (
    echo Compilation Java requise...
    call compiler.bat
)
echo Demarrage de la passerelle Java (3 agences + API REST sur http://localhost:8080)...
start "VoyaCI API (PLT/COC/YAM)" java -cp "classes;lib/*" ci.esatic.agence.serveur.PasserelleHttp 8080
timeout /t 3 /nobreak > nul
echo Demarrage de l'interface Web Next.js (http://localhost:3000)...
start "VoyaCI Web (Next.js)" cmd /k "cd /d %~dp0web && npm run dev"
timeout /t 4 /nobreak > nul
start "" http://localhost:3000
