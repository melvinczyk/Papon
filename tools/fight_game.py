"""A cutscene as the game played it (./gradlew runClient -Pautoshot=scene:truck -> run/screenshots/scene/) beside the same ticks as drawn without the game
(tools/fight_draw.sh "truck:@0-99999" -> build/fight/truck_clip.mp4): three pairs a shot, the game's above.
    python3.11 tools/fight_game.py truck                build/fight/truck_game_<n>.jpg
    python3.11 tools/fight_game.py truck 1150-1180      a stretch, every frame of it (scene ticks): build/fight/truck_game_part.jpg
"""
import glob
import json
import os
import re
import subprocess
import sys

from PIL import Image, ImageDraw

HERE = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SHOTS, OUT = os.path.join(HERE, 'run/screenshots/scene'), os.path.join(HERE, 'build/fight')
W, H = 480, 270


def drawn(scene):
    clip = next((p for p in (f'{OUT}/{scene}_clip.mp4', f'{OUT}/entrance.mp4') if os.path.exists(p)), None)
    if not clip:
        return []
    raw = subprocess.run(['ffmpeg', '-v', 'error', '-i', clip, '-vf', f'scale={W}:{H}', '-f', 'rawvideo', '-pix_fmt', 'rgb24', '-'], capture_output=True).stdout
    n = W * H * 3
    return [raw[i:i + n] for i in range(0, len(raw) - n + 1, n)]


def main():
    scene, part = sys.argv[1], sys.argv[2] if len(sys.argv) > 2 else None
    cuts = []           # (state, from, to), and each state's start on the scene's clock
    starts, end = {}, 0
    frames = json.load(open(f'{OUT}/draw/{scene}.json'))['frames'] if os.path.exists(f'{OUT}/draw/{scene}.json') else []
    order = list(dict.fromkeys(f['key'] for f in frames))
    for f in frames:                    # (each state's first tick, from the drawing itself)
        starts.setdefault(f['key'], f['time'] - f['tick'])
    for line in open(f'{OUT}/{scene}_shots.txt'):
        m = re.match(r'\s*(\d+) (\w+)\s+(\d+)-(\d+)\s+([\d.]+) s', line)
        if not m:
            continue
        s, a, b = m[2], int(m[3]), int(m[4])
        if s not in starts:
            starts[s] = end - a
        length = round(float(m[5]) * 20) if b < a else b - a + 1               # (it begins in one state and ends in the next, which is that one's start)
        if b < a:
            starts.setdefault(order[order.index(s) + 1], starts[s] + a + length - b - 1)
        cuts.append((s, starts[s] + a, starts[s] + a + length - 1))
        end = starts[s] + a + length
    game = {}
    for p in glob.glob(f'{SHOTS}/{scene}_*.png'):
        m = re.match(rf'{scene}_\d+_(?!after)(\w+)_(\d+)\.png', os.path.basename(p))
        if m and m[1] in starts:
            game[starts[m[1]] + int(m[2])] = p
    ticks = sorted(game)
    film = drawn(scene)
    near = lambda t: min(ticks, key=lambda q: abs(q - t))
    if part:
        a, b = map(int, part.split('-'))
        rows = [[t for t in ticks if a <= t <= b]]
        rows = [rows[0][i:i + 6] for i in range(0, len(rows[0]), 6)]
        pages, cols = [rows], 6
    else:
        trio = [[near(a + (b - a) * f) for f in (0.12, 0.5, 0.9)] for _, a, b in cuts]
        rows = [trio[i] + (trio[i + 1] if i + 1 < len(trio) else []) for i in range(0, len(trio), 2)]
        pages, cols = [rows[i:i + 4] for i in range(0, len(rows), 4)], 6
    for n, page in enumerate(pages, 1):
        sheet = Image.new('RGB', (cols * W, len(page) * (2 * H + 22)), 'white')
        d = ImageDraw.Draw(sheet)
        for r, row in enumerate(page):
            for c, t in enumerate(row):
                x, y = c * W, r * (2 * H + 22)
                s = max((q for q in starts if starts[q] <= t), key=lambda q: starts[q])
                d.text((x + 4, y + 5), f'{t}  {s} {t - starts[s]}', fill='black')
                sheet.paste(Image.open(game[t]).convert('RGB').resize((W, H)), (x, y + 20))
                if t < len(film):
                    sheet.paste(Image.frombytes('RGB', (W, H), film[t]), (x, y + 20 + H))
        name = f'{OUT}/{scene}_game_{"part" if part else n}.jpg'
        sheet.save(name, quality=88)
        print(name, sheet.size)


if __name__ == '__main__':
    main()
