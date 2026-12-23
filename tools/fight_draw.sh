#!/bin/bash
# The fight's cutscenes drawn with no game: the films (client/fight/FightTakes) through the simulator, him and the band posed by the game's own
# code, the real sets. A few seconds a scene. Instead of a game run (tools/retake.py) for everything a picture can show.
#   tools/fight_draw.sh                               every scene, three pictures a take: build/fight/<scene>_sheet_<n>.jpg
#   tools/fight_draw.sh guardian siempre:P3_TOSS,P3_CRUSH.an_upgrade      some scenes, some states or takes (<scene>_pick_1.jpg)
#   tools/fight_draw.sh guardian:P4_IGNIS.throw@100-140       every tick of a stretch: build/fight/<scene>_clip.mp4 (@100: one tick)
#   tools/fight_draw.sh last_song:P4_HONOR@70 --around=him --tall=1.4 [--fov=60 --tilt=3]    one moment from every side (him, a BandRole's number, dancer0):
#       pick the angle for view(tall, angle, tilt): build/fight/<scene>_around.jpg
#   options: --big (pictures 960 wide, each its own png), --from <other>: see tools/fight_draw.py
set -e
cd "$(dirname "$0")/.."
PICK=() OPT=()
for a in "$@"; do case "$a" in --*) OPT+=("$a");; *) PICK+=("$a");; esac; done
SIM_NONE=1 tools/fight_sim.sh --draw "${PICK[@]}"
exec python3.11 tools/fight_draw.py "${OPT[@]}" "${PICK[@]}"
