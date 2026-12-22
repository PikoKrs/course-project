@echo off
rem Run the lab demo (baggage.Main), reference output: console_output_java.txt
rem UTF-8 console mode so Russian output works correctly.
chcp 65001 >nul
cd /d "%~dp0"

where javac >nul 2>nul
if errorlevel 1 (
    echo JDK not found. Install JDK 17+ and add javac to PATH.
    pause
    exit /b 1
)

if not exist out\baggage\Main.class (
    echo Building project...
    javac -encoding UTF-8 -d out java\src\baggage\*.java
    if errorlevel 1 (
        pause
        exit /b 1
    )
)

java -Dfile.encoding=UTF-8 -cp out baggage.Main
pause
