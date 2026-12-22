@echo off
cd /d "%~dp0"
start "Agence Plateau" java -cp "classes;lib/*" ci.esatic.agence.serveur.ServeurAgence PLT --gui
start "Agence Cocody" java -cp "classes;lib/*" ci.esatic.agence.serveur.ServeurAgence COC --gui
start "Agence Yamoussoukro" java -cp "classes;lib/*" ci.esatic.agence.serveur.ServeurAgence YAM --gui
