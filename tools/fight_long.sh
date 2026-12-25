#!/bin/bash
# A scene too long to hold at once (his death: five minutes), 960 wide, a state at a time, and one sound over all of it.
#   tools/fight_long.sh death P5_FALL,P5_YOU,...      build/fight/<scene>_long_sound.mp4 (parts kept in build/fight/long: only the states named again are drawn again with ONLY=P5_YOU)
set -e
cd "$(dirname "$0")/.."
S=$1 L=build/fight/long; mkdir -p "$L"; : > "$L/list.txt"
for q in ${2//,/ }; do
  if [ -z "$ONLY" ] || [[ ",$ONLY," == *",$q,"* ]]; then
    SECONDS=0
    bash tools/fight_draw.sh --big "$S:$q@0-99999" > "$L/$q.log" 2>&1 || { tail -5 "$L/$q.log"; exit 1; }
    mv "build/fight/${S}_clip.mp4" "$L/$q.mp4"
    (python3.11 tools/band_body.py "$S" > "$L/$q.body" 2>&1 || true) & (python3.11 tools/fight_seen.py "$S" > "$L/$q.seen" 2>&1 || true) & wait
    echo "$q ${SECONDS}s: $(tail -1 "$L/$q.log") | arms: $(tail -2 "$L/$q.body" | tr '\n' ' ') | face: $(tail -2 "$L/$q.seen" | tr '\n' ' ')"
  fi
  echo "file '$q.mp4'" >> "$L/list.txt"
done
ffmpeg -v error -y -f concat -safe 0 -i "$L/list.txt" -c copy "build/fight/${S}_long.mp4"
cd tools && python3.11 - "$S" "${2%%,*}" <<'P'
import sys, cv2, json
import fight_sound as F
p = '../build/fight/%s_long.mp4' % sys.argv[1]
n = int(cv2.VideoCapture(p).get(cv2.CAP_PROP_FRAME_COUNT))
print(n, 'pictures', F.onto(p, sys.argv[1], 0, n - 1))
P
