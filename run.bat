@echo off
if not exist out mkdir out
dir /s /b src\*.java > sources.txt
javac -d out -cp "lib/*" @sources.txt
del sources.txt
if errorlevel 1 pause & exit /b 1
java -cp "out;lib/*" app.PrepTrailApp
pause
