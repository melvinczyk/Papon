#!/bin/bash
# See a change to the finale, fast: the one command to use while working on it. Simulates and draws only what is asked (rough picture, 10 fps, sound).
#   tools/finale_quick.sh lamp,greet          these takes (first to last), to build/finale/quick.mp4
#   tools/finale_quick.sh 8277 8465           these ticks
#   tools/finale_quick.sh act4                the whole of Act IV (or act1, act2, act3, all)
#   STILLS=1 tools/finale_quick.sh lamp,greet  eight stills in build/finale/strip.png instead (STILLS=12: twelve)
#   DRAW=1 ...                                 nothing in the Java changed: only draw (the renderer, a texture, a sound)
# It says which rules the stretch breaks. If the change moved other takes it simulates the whole film by itself. The critic is left out: run
# tools/finale_sim.sh for it before calling anything done. Take names and ticks: build/finale/act1_report.txt.
set -e
cd "$(dirname "$0")/.."
T0=$SECONDS
R=build/finale/act1_report.txt
if [ ! -f "$R" ] || [ ! -f build/finale/act1_heard_0.json ]; then echo "no full run here yet: simulating the whole film"; tools/finale_sim.sh --no-critic > build/finale/quick.log 2>&1 || true; fi
# where every take is: what decides whether a stretch is enough
plan() { python3.11 - "$@" <<'P'
import hashlib, json, sys
t = json.load(open('build/finale/act1_timeline.json'))
k, c = {x['name']: x for x in t['takes']}, t['cues']
if len(sys.argv) < 2:
    print(hashlib.md5(json.dumps([[(x['name'], x['from'], x['to']) for x in t['takes']], c, t['lines'], t['said'], t['end']]).encode()).hexdigest())
    sys.exit()
w = sys.argv[1:]
acts = {'act1': (0, c['road']), 'act2': (c['road'], c['out']), 'act3': (c['out'], c['room']), 'act4': (c['room'], t['end']), 'all': (0, t['end'])}
if len(w) == 2:
    a, b = float(w[0]), float(w[1])
elif w[0] in acts:
    a, b = acts[w[0]]
else:
    n = w[0].split(',')
    bad = [x for x in n if x not in k]
    if bad:
        sys.exit('no such take: ' + ', '.join(bad))
    a, b = min(k[x]['from'] for x in n), max(k[x]['to'] for x in n)
print('%g %g' % (a, b))
P
}
AB=$(plan "$@"); read -r A B <<< "$AB"
sim() { tools/finale_sim.sh --no-critic "$@" > build/finale/quick.log 2>&1 || true
  # it did not compile: nothing below would be this change
  [ -f build/finale/simclasses/.stamp ] || { cat build/finale/quick.log; exit 1; }; }
if [ -z "$DRAW" ]; then
  WAS=$(plan)
  cp "$R" build/finale/full_report.txt
  if [ "$(python3.11 -c "print(int($B-$A > 3000))")" = 1 ]; then sim; AB=$(plan "$@"); read -r A B <<< "$AB"; else
    sim --from "$A" --to "$B"
    if [ "$(plan)" != "$WAS" ]; then
      echo "(this moved other takes: the whole film again)"; sim; AB=$(plan "$@"); read -r A B <<< "$AB"
    else
      cp "$R" build/finale/stretch_report.txt; cp build/finale/full_report.txt "$R"; R=build/finale/stretch_report.txt
    fi
  fi
  if grep -q "Exception in thread" build/finale/quick.log; then cat build/finale/quick.log; exit 1; fi
  sed -n '/^FAIL (/,/^ *$/p' "$R"
  echo "simulated: $((SECONDS-T0)) s"
fi
T1=$SECONDS
if [ -n "$STILLS" ]; then
  N=$STILLS; [ "$N" -gt 1 ] || N=8
  python3.11 tools/finale_animatic.py --draft --strip "$(python3.11 -c "print(','.join(str(round($A+($B-$A)*(i+.5)/$N)) for i in range($N)))")"
else
  python3.11 tools/finale_animatic.py --draft --from "$A" --to "$B" --crf 26 --out build/finale/quick.mp4
fi
echo "ticks $A-$B drawn: $((SECONDS-T1)) s; all of it: $((SECONDS-T0)) s"
