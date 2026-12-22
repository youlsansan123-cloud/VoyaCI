@echo off
chcp 65001 > nul
setlocal enabledelayedexpansion
cd /d "%~dp0"
where javac >nul 2>nul || (echo [ERREUR] javac introuvable : installez un JDK 17 ou plus recent. & pause & exit /b 1)
if not exist classes mkdir classes
if not exist classes-tests mkdir classes-tests
(for /r src %%f in (*.java) do (set "p=%%f" & set "p=!p:\=/!" & echo "!p!")) > sources.txt
javac -encoding UTF-8 -d classes @sources.txt || (echo [ERREUR] compilation & del sources.txt & pause & exit /b 1)
(for /r tests %%f in (*.java) do (set "p=%%f" & set "p=!p:\=/!" & echo "!p!")) > sources.txt
javac -encoding UTF-8 -cp classes -d classes-tests @sources.txt || (echo [ERREUR] compilation des tests & del sources.txt & pause & exit /b 1)
del sources.txt
echo Compilation terminee.
pause
