#!/bin/bash
# The finale's Act I simulator in a few seconds, without Gradle (./gradlew test --tests '*OfrendaSimTest*' does the same in ~40 s).
#   tools/finale_sim.sh [--self] [--from T --to T | --take NAME]
#     --self: also the self-test (each rule must catch a take broken on purpose)
#     --from/--to, --take: check only that stretch (fast); its frames go into the last full timeline
# Compiles only the finale's timeline (Ofrenda, OfrendaBlocking, Road, OfrendaFace, OfrendaFx, FinaleSet, OfrendaCamera) and the test with javac against the last
# Gradle build's classes; run ./gradlew simClasspath again after changing dependencies or anything else the timeline uses.
# Out: build/finale/act1_report.txt and act1_timeline.json (for tools/finale_animatic.py).
set -e
cd "$(dirname "$0")/.."
export JAVA_HOME="${JAVA_HOME:-$(/usr/libexec/java_home -v 17)}"
CPF=build/finale/sim.classpath
OUT=build/finale/simclasses
if [ ! -f "$CPF" ] || [ build.gradle -nt "$CPF" ]; then ./gradlew -q simClasspath; fi
# the source resources first: the animations, sounds and lang as generated now, not as the last Gradle build copied them
CP="$OUT:src/main/resources:$(cat "$CPF")"
SRC=(src/main/java/com/groid/papon/finale/Ofrenda.java src/main/java/com/groid/papon/finale/OfrendaBlocking.java
     src/main/java/com/groid/papon/finale/FinaleSet.java src/main/java/com/groid/papon/finale/OfrendaFace.java
     src/main/java/com/groid/papon/finale/OfrendaFx.java src/main/java/com/groid/papon/finale/Road.java
     src/main/java/com/groid/papon/finale/Rope.java src/main/java/com/groid/papon/finale/FinaleLook.java
     src/main/java/com/groid/papon/finale/client/OfrendaCamera.java
     src/test/java/com/groid/papon/finale/OfrendaSimTest.java)
STAMP="$OUT/.stamp"
mkdir -p "$OUT"
for f in "${SRC[@]}"; do if [ ! -f "$STAMP" ] || [ "$f" -nt "$STAMP" ]; then NEED=1; fi; done
if [ -n "$NEED" ]; then
  # never run stale classes: a compile error stops here
  rm -rf "$OUT/com" "$STAMP"
  if ! "$JAVA_HOME/bin/javac" -nowarn -proc:none -d "$OUT" -cp "$CP" "${SRC[@]}" 2> "$OUT/javac.log"; then
    grep -v "^Note:" "$OUT/javac.log" >&2; exit 1
  fi
  touch "$STAMP"
fi
"$JAVA_HOME/bin/java" -Dpapon.sim.out=build/finale -cp "$CP" com.groid.papon.finale.OfrendaSimTest "$@" | grep -v "WARN Advanced terminal"
