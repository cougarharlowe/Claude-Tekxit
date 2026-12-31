#!/bin/bash
# Builds build/hbfpsfixes-$V.jar with the JDK already on this PC (no Gradle, no downloads).
# Same compile classpath as patch-mod: SRG-named MC/Forge classes + the staging server's mods, Forge and libraries.
set -e
B=/c/Users/Cougar/Desktop/Tekxit-update/homebrew/fps-fixes
PM=/c/Users/Cougar/Desktop/Tekxit-update/homebrew/patch-mod/build
ST=/c/Users/Cougar/Desktop/Tekxit-update/staging-server
J=/c/Users/Cougar/Desktop/Tekxit-update/homebrew/java/jdk8u504-b01/bin
OUT=$B/build
V=$(grep -oE "VERSION = \"[0-9.]+\"" $B/src/main/java/hbfpsfixes/HBFpsFixes.java | grep -oE "[0-9.]+")
CP="$(cygpath -w "$PM/srg-classes.jar")"
for f in "$PM"/compile-only/*.jar; do CP="$CP;$(cygpath -w "$f")"; done
for f in "$ST"/mods/*.jar "$ST"/forge-1.12.2-14.23.5.2860.jar $(find "$ST/libraries" -name '*.jar'); do CP="$CP;$(cygpath -w "$f")"; done
rm -rf "$OUT/classes"; mkdir -p "$OUT/classes"
find "$B/src/main/java" -name "*.java" | while read -r s; do cygpath -m "$s"; done > "$OUT/sources.txt"
"$J/javac" -nowarn -encoding UTF-8 -source 1.8 -target 1.8 -proc:none -g -cp "$CP" -d "$(cygpath -w "$OUT/classes")" @"$(cygpath -w "$OUT/sources.txt")"
cp -r "$B"/src/main/resources/. "$OUT/classes/"
rm -f "$OUT/hbfpsfixes-$V.jar"
(cd "$OUT/classes" && "$J/jar" cf ../hbfpsfixes-$V.jar .)
"$J/jar" tf "$OUT/hbfpsfixes-$V.jar"
ls -la "$OUT/hbfpsfixes-$V.jar"
