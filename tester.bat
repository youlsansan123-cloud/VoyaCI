@echo off
chcp 65001 > nul
cd /d "%~dp0"
if exist donnees-tests rmdir /s /q donnees-tests
java -Dstdout.encoding=UTF-8 -cp "classes;classes-tests;lib/*" ci.esatic.agence.tests.TestsIntegration donnees-tests > resultats-tests-windows.txt 2>&1
type resultats-tests-windows.txt
pause
