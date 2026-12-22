@echo off
cd /d "%~dp0"
start "VoyaCI" javaw -cp "classes;lib/*" ci.esatic.agence.client.ApplicationClient
