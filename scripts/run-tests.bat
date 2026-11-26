@echo off
rem Compiles the application and runs every JUnit 5 test (Windows).
rem Needs a JDK 17+ and the JUnit console jar; set JUNIT_JAR to use another location.
setlocal enabledelayedexpansion
cd /d "%~dp0.."
if "%JUNIT_JAR%"=="" set "JUNIT_JAR=lib\junit-platform-console-standalone-1.10.1.jar"
if not exist "%JUNIT_JAR%" (
  echo JUnit console jar not found at %JUNIT_JAR% ^(see README.md, Option B^).
  exit /b 2
)
if exist target rmdir /s /q target
mkdir target\classes target\test-classes
(for /r src\main\java %%f in (*.java) do (set "p=%%f" & echo "!p:\=/!")) > target\main-sources.txt
(for /r src\test\java %%f in (*.java) do (set "p=%%f" & echo "!p:\=/!")) > target\test-sources.txt
javac --release 17 -encoding UTF-8 -Xlint:all -Werror -d target\classes @target\main-sources.txt || exit /b 1
javac --release 17 -encoding UTF-8 -Xlint:all -Werror -d target\test-classes -cp "target\classes;%JUNIT_JAR%" @target\test-sources.txt || exit /b 1
java -jar "%JUNIT_JAR%" execute --class-path "target\classes;target\test-classes" --scan-class-path target\test-classes --disable-banner --details=tree %*
