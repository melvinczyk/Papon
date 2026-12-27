#!/bin/bash
# El Gigante drawn without the game: his own bones, skin and poses (src/test: fight/GiantView), a person beside him for scale. A few seconds.
#   tools/giant_view.sh out [view ...]      out_1.png, out_2.png ...
#   a view: pose:yaw,pitch,dist[,x,y,z]     poses: rest slam clap apart reel; yaw 0 in front of him; x,y,z what is looked at
set -e
cd "$(dirname "$0")/.."
export JAVA_HOME="${JAVA_HOME:-$(/usr/libexec/java_home -v 17)}"
CPF=build/finale/sim.classpath OUT=build/fight/giant
[ -f "$CPF" ] || ./gradlew -q simClasspath
CP="$OUT:$(cat "$CPF")"
mkdir -p "$OUT"
"$JAVA_HOME/bin/javac" -nowarn -proc:none -d "$OUT" -cp "$CP" src/main/java/com/groid/papon/client/{GiantMesh,GiantBody}.java src/main/java/com/groid/papon/boss/SpiritGiantEntity.java src/test/java/com/groid/papon/fight/GiantView.java 2>&1 | grep -v "^Note:" || true
O="$1"; shift
[ $# -gt 0 ] || set -- rest:25,2,52 rest:0,-4,30,0,25,0 rest:150,8,55 rest:-70,5,34,0,20,0
exec "$JAVA_HOME/bin/java" -cp "$CP" com.groid.papon.fight.GiantView "$O" "$@"
