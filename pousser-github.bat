@echo off
chcp 65001 > nul
cd /d "%~dp0"
set URL=https://github.com/roiblanc/voyaci-agence-voyages-distribuee.git
where git >nul 2>nul || (echo [ERREUR] Git introuvable & pause & exit /b 1)
if not exist .git git init -b main
git config user.name >nul 2>nul || git config user.name "YEO Nangbele Ivan"
git config user.email >nul 2>nul || git config user.email "yeonangbelefoundanhanivan@gmail.com"
git add -A
git commit -q -m "Projet Java no 14 - VoyaCI : agence de voyages distribuee"
git remote remove origin 2>nul
git remote add origin %URL%
git push -u origin main > push-github.log 2>&1
type push-github.log
git log --oneline -1 >> push-github.log
pause
