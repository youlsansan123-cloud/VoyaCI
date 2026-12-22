#!/bin/sh
mkdir -p classes classes-tests
javac -encoding UTF-8 -d classes $(find src -name "*.java")
javac -encoding UTF-8 -cp classes -d classes-tests $(find tests -name "*.java")
echo "Compilation terminée."
