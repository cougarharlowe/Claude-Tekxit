#!/bin/bash
# build.sh <srcdir> <out.jar> : same compiler and classpath as patch-mod/build.sh
set -e
SRC=$1; OUTJ=$2
P=/c/Users/Cougar/Desktop/Tekxit-update/homebrew/patch-mod
ST=/c/Users/Cougar/Desktop/Tekxit-update/staging-server
J=/c/Users/Cougar/Desktop/Tekxit-update/homebrew/java/jdk8u504-b01/bin
OUT=$(mktemp -d)
CP="$(cygpath -w "$P/build/srg-classes.jar")"
for f in "$P"/build/compile-only/*.jar; do CP="$CP;$(cygpath -w "$f")"; done
for f in "$ST"/mods/*.jar "$ST"/forge-1.12.2-14.23.5.2860.jar $(find "$ST/libraries" -name '*.jar'); do case "$f" in *homebrewfixes*|*hbsteptest*) continue;; esac; CP="$CP;$(cygpath -w "$f")"; done
mkdir -p "$OUT/classes"
find "$SRC/main/java" -name "*.java" | while read -r s; do cygpath -m "$s"; done > "$OUT/sources.txt"
"$J/javac" -nowarn -encoding UTF-8 -source 1.8 -target 1.8 -proc:none -g -cp "$CP" -d "$(cygpath -w "$OUT/classes")" @"$(cygpath -w "$OUT/sources.txt")"
cp -r "$SRC"/main/resources/. "$OUT/classes/"
rm -f "$OUTJ"; (cd "$OUT/classes" && "$J/jar" cf "$(cygpath -w "$OUTJ")" .)
rm -rf "$OUT"; ls -la "$OUTJ"
