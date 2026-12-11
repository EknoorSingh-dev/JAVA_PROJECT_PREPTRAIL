#!/bin/bash
# Compile and run PrepTrail (needs JDK 17+)
mkdir -p out
javac -d out -cp "lib/*" $(find src -name "*.java") && java -cp "out:lib/*" app.PrepTrailApp
