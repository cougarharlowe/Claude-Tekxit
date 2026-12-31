#!/bin/bash
# Builds build/homebrewfixes-$V.jar with the JDK already on this PC (no Gradle, no downloads).
# Compile classpath: SRG-named Minecraft/Forge classes dumped from a staging boot (build/srg-classes.jar, see README),
# plus the staging server's mod jars, Forge jar and libraries. Output targets Java 8.
set -e
P=/c/Users/Cougar/Desktop/Tekxit-update/homebrew/patch-mod
ST=/c/Users/Cougar/Desktop/Tekxit-update/staging-server
J=/c/Users/Cougar/Desktop/Tekxit-update/homebrew/java/jdk8u504-b01/bin
OUT=$P/build
V=$(grep -oE "VERSION = \"[0-9.]+\"" $P/src/main/java/homebrewfixes/HomebrewFixes.java | grep -oE "[0-9.]+")
[ -f "$OUT/srg-classes.jar" ] || { echo "missing $OUT/srg-classes.jar (run the class dump boot first)"; exit 1; }
CP="$(cygpath -w "$OUT/srg-classes.jar")"
# client-only compile classpath (never packed): SRG-remapped client classes (tools/RemapClient.java) + LWJGL 2
for f in "$OUT"/compile-only/*.jar; do CP="$CP;$(cygpath -w "$f")"; done
for f in "$ST"/mods/*.jar "$ST"/forge-1.12.2-14.23.5.2860.jar $(find "$ST/libraries" -name '*.jar'); do CP="$CP;$(cygpath -w "$f")"; done
rm -rf "$OUT/classes"; mkdir -p "$OUT/classes"
find "$P/src/main/java" -name "*.java" | while read -r s; do cygpath -m "$s"; done > "$OUT/sources.txt"
"$J/javac" -nowarn -encoding UTF-8 -source 1.8 -target 1.8 -proc:none -g -cp "$CP" -d "$(cygpath -w "$OUT/classes")" @"$(cygpath -w "$OUT/sources.txt")"
cp -r "$P"/src/main/resources/. "$OUT/classes/"
rm -f "$OUT/homebrewfixes-$V.jar"
(cd "$OUT/classes" && "$J/jar" cf ../homebrewfixes-$V.jar .)
"$J/jar" tf "$OUT/homebrewfixes-$V.jar"
ls -la "$OUT/homebrewfixes-$V.jar"
