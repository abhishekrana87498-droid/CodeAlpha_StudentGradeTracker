@echo off
cd /d "%~dp0"
if not exist lib\sqlite-jdbc-3.54.1.0.jar (
  echo Jars missing. Run setup-lib.bat first.
  exit /b 1
)
if exist out rmdir /s /q out
mkdir out
dir /s /b src\*.java > sources.txt
javac --release 17 -encoding UTF-8 -Xlint:all -d out -cp "lib\*" @sources.txt || exit /b 1
echo Build OK
