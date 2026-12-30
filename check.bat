@echo off
cd /d "%~dp0"
call build.bat || exit /b 1
java -cp "out;lib\*" com.codealpha.gradetracker.GoldenSeedCheck || exit /b 1
java -cp "out;lib\*" com.codealpha.gradetracker.Phase3Check || exit /b 1
echo.
echo Both checks passed.
