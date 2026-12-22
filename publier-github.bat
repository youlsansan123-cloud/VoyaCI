@echo off
chcp 65001 > nul
cd /d "%~dp0"
set DEPOT=voyaci-agence-voyages-distribuee
set BINOME=youlsansan123-cloud

where git >nul 2>nul || (echo [ERREUR] Git n'est pas installe : https://git-scm.com/download/win & pause & exit /b 1)
where gh >nul 2>nul || (echo [ERREUR] GitHub CLI absent. Installez-le avec : winget install GitHub.cli  puis rouvrez le terminal. & pause & exit /b 1)
gh auth status >nul 2>nul || gh auth login --web

if not exist .git git init -b main
git config user.name >nul 2>nul || git config user.name "YEO Nangbele Ivan"
git config user.email >nul 2>nul || git config user.email "yeonangbelefoundanhanivan@gmail.com"
git add .
git commit -m "Projet Java no 14 - VoyaCI : agence de voyages distribuee"

gh repo create %DEPOT% --private --source . --remote origin --push --description "Projet Java no 14 (ESATIC M1 SIGL) - gestion d'une agence de voyages distribuee"
if errorlevel 1 (echo [ERREUR] creation du depot impossible & pause & exit /b 1)

gh api -X PUT repos/{owner}/{repo}/collaborators/%BINOME% -f permission=push >nul
if errorlevel 1 (echo [ERREUR] invitation de %BINOME% impossible) else (echo Invitation envoyee a %BINOME% : il doit l'accepter sur GitHub.)
gh repo view --web
pause
