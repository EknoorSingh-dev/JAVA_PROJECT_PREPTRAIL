@echo off
REM Compile and run PrepTrail (needs JDK 17+)
if not exist out mkdir out
dir /s /b src\*.java > sources.txt
javac -d out -cp "lib/*" @sources.txt
if errorlevel 1 pause & exit /b 1
java -cp "out;lib/*" app.PrepTrailApp
pause
