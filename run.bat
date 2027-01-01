@echo off
cd /d "%~dp0"
dir /s /B src\*.java > sources.txt
javac -d out @sources.txt
if errorlevel 1 (pause & exit /b)
java -cp "out;lib/postgresql.jar" Main
pause