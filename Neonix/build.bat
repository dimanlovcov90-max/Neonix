@echo off
cd /d "%~dp0"
for /d %%D in ("%ProgramFiles%\Eclipse Adoptium\jdk-25*" "%ProgramFiles%\Java\jdk-25*") do set "JAVA_HOME=%%~fD"
echo Using JAVA_HOME=%JAVA_HOME%
call gradlew.bat --stop >nul 2>&1
call gradlew.bat build
if errorlevel 1 (
  echo.
  echo BUILD FAILED. Send a screenshot of this window.
  echo If it says "Java 21", install Temurin JDK 25 from adoptium.net
  pause
  exit /b 1
)
echo.
echo DONE. Your mod is in build\libs
start "" "%~dp0build\libs"
pause
