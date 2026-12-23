#!/bin/sh
# Testy jadra; vyzaduje JDK 8 (javac/java v PATH alebo JAVA_HOME).
set -e
cd "$(dirname "$0")"
BIN="${JAVA_HOME:+$JAVA_HOME/bin/}"
OUT=$(mktemp -d)
# LUAJ = priecinok so zdrojakmi github.com/luaj/luaj, alebo jar v LUAJ_JAR
if [ -n "$LUAJ_JAR" ]; then DEP="-cp $LUAJ_JAR"; else DEP="-sourcepath ${LUAJ:?nastav LUAJ alebo LUAJ_JAR}/src/core:$LUAJ/src/jse"; fi
"${BIN}javac" -nowarn -encoding UTF-8 $DEP -d "$OUT" src/main/java/sk/x4yl0n/railcatenary/core/*.java src/test/java/CoreTests.java
"${BIN}java" -Dfile.encoding=UTF-8 -cp "$OUT${LUAJ_JAR:+:$LUAJ_JAR}" CoreTests "$@"
rm -rf "$OUT"
