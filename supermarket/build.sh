#!/bin/sh
# Compiles the Java source and packs it into supermarket.jar (needs JDK 11 or newer).
set -e
rm -rf out && mkdir out
javac -d out $(find src -name "*.java")
printf "Main-Class: com.supermarket.server.ApiServer\n" > manifest.txt
jar cfm supermarket.jar manifest.txt -C out .
echo "Built supermarket.jar"
