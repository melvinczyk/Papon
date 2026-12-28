#!/bin/bash
# The fight's cutscenes drawn with no game: the game's own camera and poses (src/test: fight/FightDraw), the real set. About a minute a scene.
#   tools/fight_draw.sh tale                      three pictures a shot: build/fight/tale_sheet_<n>.jpg; its shots: tale_shots.txt
#   tools/fight_draw.sh tale:P4_IGNIS,P4_THRONE   some states (tale_pick_<n>.jpg)
#   tools/fight_draw.sh tale:P4_IGNIS@100-140     every tick of a stretch: build/fight/tale_clip.mp4 (@100: one tick)
#   --pose: everything but the pictures (then tools/fight_try.py <scene> every=12: a page of every twelfth tick, in seconds)
#   --list: only the shots, nothing drawn; --big: pictures 960 wide, each its own png
#   drawn on the GPU (tools/fight_gpu.py); --cpu: the old way
# Scenes: fight/Story. Not drawn: particles, spell effects. After changing anything but client/Cinematic and the scenes' own classes: ./gradlew simClasspath
set -e
cd "$(dirname "$0")/.."
export JAVA_HOME="${JAVA_HOME:-$(/usr/libexec/java_home -v 17)}"
CPF=build/finale/sim.classpath OUT=build/fight/classes
PICK=() OPT=()
for a in "$@"; do case "$a" in --*) OPT+=("$a");; *) PICK+=("$a");; esac; done
if [ ! -f "$CPF" ] || [ build.gradle -nt "$CPF" ]; then ./gradlew -q simClasspath; fi
MCLIB=build/finale/lib/mclib-20.jar
if [ ! -f "$MCLIB" ]; then mkdir -p build/finale/lib; unzip -o -q -j "$(tr ':' '\n' < "$CPF" | grep -m1 geckolib)" 'META-INF/jarjar/mclib-*.jar' -d build/finale/lib; fi
CP="$OUT:src/main/resources:$MCLIB:$(cat "$CPF")"
mkdir -p "$OUT" build/fight/draw
"$JAVA_HOME/bin/javac" -nowarn -proc:none -d "$OUT" -cp "$CP" src/main/java/com/groid/papon/client/{Cinematic,BossFace,MoonFace,MariachiModel,BandHands,PaponRenderTypes,AuraCrowd,AuraFx,ColiseumCrowdRenderer,GodFx,GodShow,TaleFx,GuardianFx,DeathFx,DeathAir,FanFace,Wounds,EndPose,YearFx,ShopFx,SaltFx,WakeFx,TitleCard}.java src/main/java/com/groid/papon/boss/{Dusk,Audience,AuraScene,AuraCues,GodScene,GodCues,TaleScene,TaleCues,GuardianScene,GuardianCues,GuardianBand,DeathScene,DeathCues,Ruin,ShopScene,ShopCues,SaltScene,SaltCues,WakeScene,WakeCues}.java src/test/java/com/groid/papon/fight/*.java 2> >(grep -v "^Note:\|sun.misc.Unsafe\|UNSAFE\|^ *^$\|^[0-9]* warnings" >&2)
case " ${OPT[*]} " in *" --list "*) LIST=true;; *) LIST=false;; esac
java() { "$JAVA_HOME/bin/java" -Xmx5g -Dfight.list=$LIST -cp "$CP" "$@" 2>&1 | grep -v "Advanced terminal\|Keyframe found for Actor"; return "${PIPESTATUS[0]}"; }
if [ ! -f build/fight/set_papa.json ] || [ src/main/java/com/groid/papon/boss/Coliseum.java -nt build/fight/set_papa.json ]; then java com.groid.papon.fight.FightSets | grep "^build/fight"; fi
[ ${#PICK[@]} -gt 0 ] || PICK=(truck salt wake apology god tale guardian death open)
PIDS=()
for p in "${PICK[@]}"; do java com.groid.papon.fight.FightDraw "$p" > "build/fight/draw/${p%%:*}.log" & PIDS+=($!); done
BAD=0; for p in "${PIDS[@]}"; do wait "$p" || BAD=1; done
for p in "${PICK[@]}"; do cat "build/fight/draw/${p%%:*}.log"; done
[ $BAD = 0 ]
case " ${PICK[*]} " in *" apology:@0-99999 "*) python3.11 tools/fight_band.py apology || BAD=1;; esac      # (nobody in the band stands idle)
case " ${OPT[*]} " in *" --list "*|*" --pose "*) exit 0;; esac
exec python3.11 tools/fight_draw.py "${OPT[@]}" "${PICK[@]}"
