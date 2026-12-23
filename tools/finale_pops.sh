#!/bin/bash
# Who snaps from one pose to another within a shot (FinalePops): five of the scene at once, worst first; all of it takes two or three minutes, a part of it less. Run tools/finale_sim.sh first.
#   tools/finale_pops.sh [from to]
cd "$(dirname "$0")/.."
export JAVA_HOME="${JAVA_HOME:-$(/usr/libexec/java_home -v 17)}"
OUT=build/finale/simclasses
CP="$OUT:src/main/resources:build/finale/lib/mclib-20.jar:$(cat build/finale/sim.classpath)"
"$JAVA_HOME/bin/javac" -nowarn -proc:none -d "$OUT" -cp "$CP" src/test/java/com/groid/papon/finale/FinalePops.java 2>&1 | grep -A3 error:
A=${1:-0}; B=${2:-17200}; N=5
for i in $(seq 0 $((N - 1))); do
  "$JAVA_HOME/bin/java" -Xmx1500m -XX:+UseSerialGC -cp "$CP" com.groid.papon.finale.FinalePops $((A + (B - A) * i / N)) $((A + (B - A) * (i + 1) / N)) 2>&1 | grep -v "WARN\|SLF4J" &
done | sort -rn
