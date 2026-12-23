#!/bin/bash
# The fight's cutscenes in the Cinematic Engine's simulator, without Gradle or the game: the engine's critic on client/fight/FightTakes.
#   tools/fight_sim.sh [scene ...]      (none: all of them; he and his challengers on their marks, boss/Marks)
# Out: build/fight/<scene>_report.txt. ./gradlew simClasspath again after changing anything the takes use outside client/fight.
set -e
cd "$(dirname "$0")/.."
export JAVA_HOME="${JAVA_HOME:-$(/usr/libexec/java_home -v 17)}"
CPF=build/finale/sim.classpath
OUT=build/fight/classes
if [ ! -f "$CPF" ] || [ build.gradle -nt "$CPF" ]; then ./gradlew -q simClasspath; fi
mkdir -p "$OUT"
# GeckoLib's MoLang values ride nested in its jar (as tools/finale_sim.sh)
MCLIB=build/finale/lib/mclib-20.jar
if [ ! -f "$MCLIB" ]; then mkdir -p build/finale/lib; unzip -o -q -j "$(tr ':' '\n' < "$CPF" | grep -m1 geckolib)" 'META-INF/jarjar/mclib-*.jar' -d build/finale/lib; fi
CP="$OUT:src/main/resources:$MCLIB:$(cat "$CPF")"
E=../GroidCinematics/CinematicEngine/src/main/java/com/groid/cine      # the engine as it is worked on, when its checkout is beside this one
SRC=(src/main/java/com/groid/papon/boss/{Marks,Coliseum}.java src/main/java/com/groid/papon/client/BodyGuard.java src/main/java/com/groid/papon/client/fight/{Stage,Take,Film,Lens,FightTakes}.java src/test/java/com/groid/papon/fight/{FightSim,HarshRules,FightDraw,FightSets}.java)
if [ -d "$E" ]; then SRC+=("$E"/client/{Cam,Frame}.java "$E"/perform/ClipDriver.java "$E"/sim/*.java "$E"/sim/geo/*.java); fi
[ -n "$SIM_BUILT" ] || "$JAVA_HOME/bin/javac" -nowarn -proc:none -d "$OUT" -cp "$CP" "${SRC[@]}" 2> >(grep -v "^Note:" >&2)
[ "$1" = --compile ] && exit 0      # then several runs side by side with SIM_BUILT=1
# the sets' blocks, for the pictures (tools/fight_draw.sh)
if [ -n "$SIM_NONE" ] && { [ ! -f build/fight/set_truck.json ] || [ "$CPF" -nt build/fight/set_truck.json ] || [ src/test/java/com/groid/papon/fight/FightSets.java -nt build/fight/set_truck.json ]; }; then
  "$JAVA_HOME/bin/java" -Xmx3g -cp "$CP" com.groid.papon.fight.FightSets 2>&1 | grep "^build/fight" || true
fi
"$JAVA_HOME/bin/java" -Xmx3g -cp "$CP" com.groid.papon.fight.FightSim "$@" 2>&1 | grep -v "Advanced terminal\|Keyframe found for Actor"
exit "${PIPESTATUS[0]}"
