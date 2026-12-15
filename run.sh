#!/bin/bash
mkdir -p out
javac -d out -cp "lib/*" $(find src -name "*.java") && java -cp "out:lib/*" app.PrepTrailApp
