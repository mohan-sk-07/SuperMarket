@echo off
if not exist supermarket.jar call build.bat
echo Starting FreshMart on http://localhost:8080
java -jar supermarket.jar
