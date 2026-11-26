@echo off
rem Compiles the application and runs the console demonstration of UC01 (Windows, JDK 17+).
setlocal enabledelayedexpansion
cd /d "%~dp0.."
if exist target\classes rmdir /s /q target\classes
mkdir target\classes
(for /r src\main\java %%f in (*.java) do (set "p=%%f" & echo "!p:\=/!")) > target\main-sources.txt
javac --release 17 -encoding UTF-8 -Xlint:all -Werror -d target\classes @target\main-sources.txt || exit /b 1
java -cp target\classes uk.ac.uwl.lhm.app.Main
