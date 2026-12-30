@echo off
cd /d "%~dp0"
if not exist lib mkdir lib
curl -L -o lib\sqlite-jdbc-3.54.1.0.jar https://repo1.maven.org/maven2/org/xerial/sqlite-jdbc/3.54.1.0/sqlite-jdbc-3.54.1.0.jar
curl -L -o lib\slf4j-api-2.0.17.jar https://repo1.maven.org/maven2/org/slf4j/slf4j-api/2.0.17/slf4j-api-2.0.17.jar
curl -L -o lib\slf4j-nop-2.0.17.jar https://repo1.maven.org/maven2/org/slf4j/slf4j-nop/2.0.17/slf4j-nop-2.0.17.jar
curl -L -o lib\flatlaf-3.5.4.jar https://repo1.maven.org/maven2/com/formdev/flatlaf/3.5.4/flatlaf-3.5.4.jar
echo.
echo Done. sqlite-jdbc should be about 16 MB (it bundles the native libraries).
dir lib
