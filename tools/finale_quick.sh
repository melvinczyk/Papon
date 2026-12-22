#!/bin/bash
# A rough look at a few scenes, fast: only those scenes are simulated and drawn (no film critic, small picture, 10 fps, with sound).
#   tools/finale_quick.sh lamp,greet          these takes (first to last), to build/finale/quick.mp4
#   tools/finale_quick.sh 8277 8465           these ticks
#   STILLS=1 tools/finale_quick.sh lamp,greet  eight stills in build/finale/strip.png instead
# Needs one full tools/finale_sim.sh on this machine first (the rest of the film comes from it). Take names and ticks: build/finale/act1_report.txt.
# A change that moves later beats (a new line, a changed constant in Ofrenda) needs the full tools/finale_sim.sh again.
set -e
cd "$(dirname "$0")/.."
if [ -n "$2" ]; then A=$1 B=$2; else
  F=${1%%,*} L=${1##*,}
  A=$(awk -v n="$F" '$2==n && $4 ~ /-/ {split($4,a,"-"); print a[1]; exit}' build/finale/act1_report.txt)
  B=$(awk -v n="$L" '$2==n && $4 ~ /-/ {split($4,a,"-"); print a[2]; exit}' build/finale/act1_report.txt)
fi
[ -n "$A" ] && [ -n "$B" ] || { echo "no such take: $1"; exit 1; }
cp build/finale/act1_report.txt build/finale/full_report.txt
tools/finale_sim.sh --from "$A" --to "$B" --no-critic > build/finale/quick.log 2>&1 || true
grep -A40 "^FAIL (" build/finale/act1_report.txt | sed '/^ *$/,$d' || true
cp build/finale/full_report.txt build/finale/act1_report.txt
if [ -n "$STILLS" ]; then
  python3.11 tools/finale_animatic.py --draft --strip "$(python3.11 -c "print(','.join(str(round($A+($B-$A)*(i+.5)/8)) for i in range(8)))")"
else
  python3.11 tools/finale_animatic.py --draft --from "$A" --to "$B" --crf 26 --out build/finale/quick.mp4
fi
