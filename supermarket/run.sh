#!/bin/sh
# Starts the server on http://localhost:8080  (set PORT to change it)
[ -f supermarket.jar ] || ./build.sh
java -jar supermarket.jar
