#!/usr/bin/env python3.11
"""The fight's cutscenes as films with sound, no game: every tick drawn (tools/fight_draw.py) and the sound mixed as the game plays it.

    tools/fight_draw.sh writes the ticks first:  SIM_NONE=1 tools/fight_sim.sh --draw "salt:@0-99999"
    tools/fight_film.py salt [storm ...]         build/fight/film/<scene>.mp4 (960x540, 20 pictures a second)
    --sound: the pictures as they are, only the sound again;  --procs=5

Heard: his voice and the band's, the song, the stands, the server's sounds (SOUNDS: PaponBossEntity's tick methods; keep in step), the clips' own
cues (entity/npc/SoundCues), at the camera's distance and ducked as client/{VoiceDuck,SoundMix,SongPlayer,CrowdSounds} do."""
import json
import multiprocessing as mp
import os
import subprocess
import sys
import time

import numpy as np

import fight_draw as D

FILM = os.path.join(D.OUT, 'film')
SIZE = (960, 540)


def film(name, procs):
    t0 = time.time()
    geo = os.path.join(D.DRAW, name + '_geo.bin')
    scene = json.load(open(os.path.join(D.DRAW, name + '.json')))
    D.AA = 1
    D.SCENES[name] = scene, D.F.Poses(D.DRAW, name), np.memmap(geo, np.uint8, 'r') if os.path.getsize(geo) else b''
    D.STOCK = D.Stock([name])
    frames = scene['frames']
    out = os.path.join(FILM, name + '_silent.mp4')
    enc = subprocess.Popen(['ffmpeg', '-y', '-loglevel', 'error', '-f', 'rawvideo', '-pix_fmt', 'rgb24', '-s', '%dx%d' % SIZE, '-framerate', '20', '-i', '-', '-c:v', 'libx264', '-preset', 'fast',
                            '-crf', '19', '-pix_fmt', 'yuv420p', '-movflags', '+faststart', out], stdin=subprocess.PIPE)
    at = frames[0]['time']
    with mp.get_context('fork').Pool(procs) as pool:
        for _, i, im, _ in pool.imap(D.shoot, ((name, i, SIZE) for i in range(len(frames))), 4):
            while at <= frames[i]['time']:              # (a tick with no picture holds the last)
                enc.stdin.write(im.tobytes())
                at += 1
    enc.stdin.close()
    if enc.wait():
        raise SystemExit('ffmpeg failed: ' + name)
    print('%s: %d pictures in %.0f s' % (name, len(frames), time.time() - t0), flush=True)


def main():
    os.makedirs(FILM, exist_ok=True)
    names = [a for a in sys.argv[1:] if not a.startswith('--')]
    procs = int(next((a[8:] for a in sys.argv if a.startswith('--procs=')), 5))
    for n in names:
        if '--sound' not in sys.argv:
            film(n, procs)
        if '--silent' in sys.argv:
            continue
        import fight_sound
        wav = os.path.join(FILM, n + '.wav')
        fight_sound.mix(json.load(open(os.path.join(D.DRAW, n + '.json'))), wav)
        out = os.path.join(FILM, n + '.mp4')
        subprocess.run(['ffmpeg', '-y', '-loglevel', 'error', '-i', os.path.join(FILM, n + '_silent.mp4'), '-i', wav, '-c:v', 'copy', '-c:a', 'aac', '-b:a', '192k', '-movflags', '+faststart', out], check=True)
        print(out, flush=True)


if __name__ == '__main__':
    main()
