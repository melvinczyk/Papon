#!/usr/bin/env python3
"""The server's own players in the fight, in the whole pack (client/dev/Roster): each file of a folder of <name>.dat (playerdata pulled from the server, read only) is loaded onto the
test player and put through it. The pack instance is only read: its mods and configs are cloned (copy on write, no disk) into a game folder of its own.

    ./gradlew build -x test && python3 tools/roster.py <folder of .dat> <game folder> [name,name]
"""
import json, os, pathlib, re, shutil, subprocess, sys, uuid
ROOT = pathlib.Path(__file__).resolve().parent.parent
sys.path.insert(0, str(ROOT.parent / 'GroidBench'))
import bench as B
LEFT_OUT = ('fancymenu', 'essential_', 'dynamic-fps', 'dynamicfps', 'fpsreducer', 'cinematicengine', 'papon')


def main():
    dats, game = pathlib.Path(sys.argv[1]).resolve(), pathlib.Path(sys.argv[2]).resolve()
    if game.exists(): shutil.rmtree(game)
    (game / 'mods').mkdir(parents=True)
    for d in B.COPY_DIRS:
        if (B.INSTANCE / d).exists(): B.clone(B.INSTANCE / d, game / d)
    for j in (B.INSTANCE / 'mods').glob('*.jar'):
        if not j.name.lower().startswith(LEFT_OUT): B.clone(j, game / 'mods' / j.name)
    props = dict(l.split('=', 1) for l in (ROOT / 'gradle.properties').read_text().splitlines() if '=' in l and not l.startswith('#'))
    B.clone(ROOT / 'libs' / ('cinematicengine-%s.jar' % props['cinematicengine_version']), game / 'mods/cinematicengine.jar')
    B.clone(ROOT / 'build/libs' / ('papon-%s.jar' % props['mod_version']), game / 'mods/papon.jar')
    who = game / 'roster'
    who.mkdir()
    for d in dats.glob('*.dat'):
        if len(sys.argv) < 4 or d.stem in sys.argv[3].split(','): shutil.copy2(d, who / d.name)
    (game / 'saves').mkdir()
    B.clone(ROOT / 'run/saves/papon_shots', game / 'saves/papon_shots')
    (game / 'options.txt').write_text('pauseOnLostFocus:false\nrenderDistance:4\nsimulationDistance:5\nonboardAccessibility:false\ntutorialStep:none\nmaxFps:60\nsoundCategory_master:0.0\n')
    B.GAMEDIR = game
    run = subprocess.Popen
    B.subprocess.Popen = lambda cmd, **kw: run(cmd + ['--quickPlaySingleplayer', 'papon_shots'], **kw)
    log = game / 'game.log'
    B.launch({'papon.autoshot': 'roster', 'papon.roster': who}, log, 600)
    for l in log.read_text(errors='replace').splitlines():
        if '[roster]' in l: print(re.sub(r'^.*?\[roster\]', '', l)[:1500])


main()
