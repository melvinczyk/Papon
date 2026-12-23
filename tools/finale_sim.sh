#!/bin/bash
# The finale's Act I simulator in a few seconds, without Gradle (./gradlew test --tests '*OfrendaSimTest*' does the same in ~40 s).
#   tools/finale_sim.sh [--self] [--from T --to T | --take NAME]
#     --self: also the self-test (each rule must catch a take broken on purpose)
#     --from/--to, --take: check only that stretch (fast); its frames go into the last full timeline
#     --no-critic, --no-poses: leave that part out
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
# GeckoLib's MoLang values (mclib) ride nested in its jar: the simulator's actors (the engine's GeoSim) need them on the class path
MCLIB=build/finale/lib/mclib-20.jar
if [ ! -f "$MCLIB" ]; then mkdir -p build/finale/lib; unzip -o -q -j "$(tr ':' '\n' < "$CPF" | grep -m1 geckolib)" 'META-INF/jarjar/mclib-*.jar' -d build/finale/lib; fi
CP="$OUT:src/main/resources:$MCLIB:$(cat "$CPF")"
SRC=(src/main/java/com/groid/papon/finale/Ofrenda.java src/main/java/com/groid/papon/finale/OfrendaBlocking.java
     src/main/java/com/groid/papon/finale/FinaleSet.java src/main/java/com/groid/papon/finale/OfrendaFace.java
     src/main/java/com/groid/papon/finale/OfrendaFx.java src/main/java/com/groid/papon/finale/Road.java
     src/main/java/com/groid/papon/finale/Rope.java src/main/java/com/groid/papon/finale/Room.java src/main/java/com/groid/papon/finale/Sky.java src/main/java/com/groid/papon/finale/MobSizes.java src/main/java/com/groid/papon/finale/HeldAt.java src/main/java/com/groid/papon/finale/NeckAt.java src/main/java/com/groid/papon/finale/Card.java src/main/java/com/groid/papon/finale/Vanilla.java src/main/java/com/groid/papon/finale/FinaleLook.java src/main/java/com/groid/papon/finale/Acting.java src/main/java/com/groid/papon/finale/Posing.java
     src/main/java/com/groid/papon/finale/Beat.java src/main/java/com/groid/papon/finale/Puppet.java src/main/java/com/groid/papon/finale/Band.java src/main/java/com/groid/papon/finale/Horns.java src/main/java/com/groid/papon/finale/Show.java
     src/main/java/com/groid/papon/finale/Wisps.java src/main/java/com/groid/papon/finale/Texts.java src/main/java/com/groid/papon/finale/Lamps.java src/main/java/com/groid/papon/finale/Bosses.java src/main/java/com/groid/papon/finale/Body.java src/main/java/com/groid/papon/finale/Rigs.java src/main/java/com/groid/papon/finale/Ghosts.java
     src/main/java/com/groid/papon/finale/client/OfrendaCamera.java src/main/java/com/groid/papon/finale/client/ShowCamera.java
     src/test/java/com/groid/papon/finale/OfrendaSimTest.java src/test/java/com/groid/papon/finale/FinalePoses.java src/test/java/com/groid/papon/finale/FinaleScene.java)
# the engine's camera and acting sources, when its checkout is beside this one (newer than the jar while they are worked on)
ENGINE=../GroidCinematics/CinematicEngine/src/main/java/com/groid/cine
if [ -d "$ENGINE" ]; then SRC+=("$ENGINE/client/Cam.java" "$ENGINE/client/Frame.java" "$ENGINE/perform/Gaze.java" "$ENGINE/perform/Life.java" "$ENGINE/perform/Noise.java" "$ENGINE/perform/Spring.java" "$ENGINE/perform/Motion.java" "$ENGINE/perform/Talk.java" "$ENGINE/perform/Chain.java" "$ENGINE/perform/Envelope.java" "$ENGINE/perform/Ik.java" "$ENGINE/perform/Ease.java" "$ENGINE/perform/ClipDriver.java" "$ENGINE"/sim/*.java "$ENGINE"/sim/geo/*.java); fi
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
# the checks, the timeline's frames, the poses, the critic and the self-test side by side, each its own process (they share nothing); their words
# in the order they always had
sim() { "$JAVA_HOME/bin/java" -Xmx3g -XX:+UseParallelGC -XX:ParallelGCThreads=2 -Dpapon.sim.out=build/finale -cp "$CP" com.groid.papon.finale.OfrendaSimTest "$@"; }
PIDS=()
ARGS=(); for x in "$@"; do [ "$x" = --self ] || ARGS+=("$x"); done
for part in frames poses critic self; do
  : > "$OUT/$part.log"
  case "$part, $* " in self,*" --self "*) ;; self,*|*" --no-$part "*) continue;; esac
  sim --only $part "${ARGS[@]}" > "$OUT/$part.log" 2>&1 & PIDS+=($!)
done
BAD=0
sim --only check "${ARGS[@]}" > "$OUT/check.log" 2>&1 || BAD=1
for p in "${PIDS[@]}"; do wait "$p" || BAD=1; done
cat "$OUT/check.log" "$OUT/self.log" "$OUT/frames.log" "$OUT/poses.log" "$OUT/critic.log" | grep -v "WARN Advanced terminal"
exit $BAD
