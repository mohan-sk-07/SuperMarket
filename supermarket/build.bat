@echo off
if exist out rmdir /s /q out
mkdir out
dir /s /b src\*.java > sources.txt
javac -d out @sources.txt || exit /b 1
del sources.txt
echo Main-Class: com.supermarket.server.ApiServer> manifest.txt
jar cfm supermarket.jar manifest.txt -C out .
echo Built supermarket.jar
