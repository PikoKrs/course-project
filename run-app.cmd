@echo off
rem Run the baggage handling app (course project, interactive menu).
rem UTF-8 console mode so Russian output and input work correctly.
rem Note: piping scripted input INTO this batch does not work (cmd quirk);
rem for scripted runs call java directly, see README.
chcp 65001 >nul
cd /d "%~dp0"

where javac >nul 2>nul
if errorlevel 1 (
    echo JDK not found. Install JDK 17+ and add javac to PATH.
    pause
    exit /b 1
)

if not exist out\baggage\BaggageApp.class (
    echo Building project...
    javac -encoding UTF-8 -d out java\src\baggage\*.java
    if errorlevel 1 (
        pause
        exit /b 1
    )
)

java -Dfile.encoding=UTF-8 -cp out baggage.BaggageApp
pause
