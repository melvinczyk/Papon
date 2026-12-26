"""Chef Papon's four tacos and the board they are ordered from. python3.11 tools/tacos.py [preview.png]
  textures/item/taco_<kind>.png + models/item/taco_<kind>.json     (gen_items.py calls icons())
  textures/gui/taco_menu.png                                       (client/TacoMenuScreen)
The tacos he hands over are the same four in blocks: end_props/src/model.py, end_taco_<kind>."""
import os
import sys

import numpy as np
from PIL import Image, ImageDraw

from gen_items import ROOT, save, save_json

KINDS = ('al_pastor', 'carne_asada', 'pollo', 'papa')

# dark to light, cool to warm
CORN = ['7a4524', 'a5662f', 'cd8f3f', 'e8b558', 'f6d37a', 'ffe9a6']
FLOUR = ['7d553c', 'b08158', 'd4ad7c', 'ebcfa0', 'f7e4bf', 'fff6dc']
INK = {
    # pork off the spit, r R o: its crust, its middle, its lit edge
    'r': '8e2a22', 'R': 'c4472a', 'o': 'ea7238',
    # beef: b B n
    'b': '3f221d', 'B': '6b3a28', 'n': '95603c',
    # chicken: k K w
    'k': 'b3743a', 'K': 'dda658', 'w': 'f5d796',
    # potato: p P y
    'p': 'b9742a', 'P': 'e6ab3d', 'y': 'fbd877',
    # pineapple, leaf (three), onion or crema (two), tomato (two), cheese, lime
    'a': 'e0a326', 'A': 'ffd84a', 'd': '2c6b35', 'g': '4c9a3b', 'G': '86c94c', 'c': 'cfc9bd', 'W': 'fdf8ea', 't': 'a52a2c', 'T': 'e2493b', 'L': 'c4e07a',
    's': '5d2f22',          # the dark down in the fold
}

# the near side of the tortilla: 0 dark .. 5 lit; the light is up and to the left. One shape for all four, only what is in it differs.
SHELL = [
    '................',
    '................',
    '................',
    '................',
    '................',
    '.....44444......',
    '...4455554443...',
    '..445443344433..',
    '.44444433444432.',
    '.44432444443332.',
    '4444224444433322',
    '4443344442333221',
    '4433344433332211',
    '.33333333322211.',
    '................',
    '................',
]
# the far side of it, seen past the filling
FAR = [(13, 5, 2), (14, 6, 2), (14, 7, 1), (15, 8, 2), (15, 9, 1)]

FILL = {
    'al_pastor': (CORN, [
        '................',
        '......oR.AA.....',
        '...GooRRoAaRo...',
        '..goRRrGoRRrRG..',
        '.oRAArRWgRrAAgR.',
        '.RrAarsssssaaRr.',
        'gRrs........srg.',
        'dr............r.',
        'r...............',
    ]),
    'carne_asada': (CORN, [
        '................',
        '.....nB.nnG.....',
        '...nBBbnBBbGW...',
        '..nBbGnBbWnBBG..',
        '.WBbnBBbGgBbnBL.',
        '.gbBbbsssssbBbL.',
        'nBbs........sbg.',
        'Bb............b.',
        'b...............',
    ]),
    'pollo': (FLOUR, [
        '................',
        '....G.wK.TT.G...',
        '..GGwKKkwTtwGg..',
        '..gwKkGwKKkwKGG.',
        '.GGKkTTGKkGgKkg.',
        '.gdktTssssssdTt.',
        'GgdsS.......sdg.',
        'gd............d.',
        'd...............',
    ]),
    'papa': (CORN, [
        '................',
        '....yyP..yyP....',
        '...yyPPpyyPPpG..',
        '..WyPPpWyPPpWT..',
        '.TWWppWWWppWWtG.',
        '.tgWWssssssWWdg.',
        'gdts........std.',
        'dt............t.',
        't...............',
    ]),
}


def rgb(h): return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4)) + (255,)


def icon(kind):
    ramp, fill = FILL[kind]
    im = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    for x, y, tone in FAR: im.putpixel((x, y), rgb(ramp[tone]))
    for y, row in enumerate(fill):
        for x, ch in enumerate(row):
            if ch in INK: im.putpixel((x, y), rgb(INK[ch]))
    for y, row in enumerate(SHELL):
        for x, ch in enumerate(row):
            if ch != '.': im.putpixel((x, y), rgb(ramp[int(ch)]))
    return im


def icons():
    for k in KINDS:
        print(save(icon(k), 'textures/item/taco_%s.png' % k))
        print(save_json({'parent': 'minecraft:item/generated', 'textures': {'layer0': 'papon:item/taco_%s' % k}}, 'models/item/taco_%s.json' % k))


# ------------------------------------------------------------------ the board (client/TacoMenuScreen: the same numbers)
W, H, ROW_W, ROW_H, BTN_W, BTN_H = 256, 212, 236, 32, 54, 16
WOOD = ['3a2220', '55302a', '744334', '935a3c', 'b2754a', 'cd945c']
SLATE = ['141d1b', '1b2725', '1f2e2a', '22322e', '263834']
CHALK = 'f0ebdc'
PICADO = [('1f8a4c', '156238'), ('f2ecdd', 'cbc2b4'), ('d6352f', '9c2130'), ('f2a516', 'bb6f1c'), ('d8408c', '9a2a72'), ('2f8fc4', '1f5f96')]
# one flag of the string: x its paper, . a hole cut in it
FLAG = ['xxxxxxxxxxxxxxxxxxx', 'xxxxxxxxxxxxxxxxxxx', 'xx.xx.xxxxxxx.xx.xx', 'xxxxxxx.....xxxxxxx', 'xx.xxx.......xxx.xx', 'xxxxx.........xxxxx', 'xx.xx.........xx.xx', 'xxxxxxxxxxxxxxxxxxx',
        'xxx.xxx.x.x.xxx.xxx', 'xxxxxxxxxxxxxxxxxxx', 'xxxx.xxxx.xxxx.xxxx', '.xx...xx...xx...xx.']


def noise(w, h, cell, seed):
    """Soft, 0 to 1: a coarse grid of numbers, eased between."""
    r = np.random.default_rng(seed).random((h // cell[1] + 2, w // cell[0] + 2))
    y, x = np.mgrid[0:h, 0:w]
    u, v = x / cell[0], y / cell[1]
    i, j = u.astype(int), v.astype(int)
    f, g = u - i, v - j
    f, g = f * f * (3 - 2 * f), g * g * (3 - 2 * g)
    return (r[j, i] * (1 - f) + r[j, i + 1] * f) * (1 - g) + (r[j + 1, i] * (1 - f) + r[j + 1, i + 1] * f) * g


def board():
    im = Image.new('RGBA', (512, 256), (0, 0, 0, 0))
    px = im.load()
    # the slate: wiped more often than washed
    n = 0.7 * noise(W, H, (70, 9), 3) + 0.3 * noise(W, H, (23, 5), 4)
    for y in range(H):
        for x in range(W):
            d = min(x - 8, y - 8, W - 9 - x, H - 9 - y)
            px[x, y] = rgb(SLATE[0 if d < 2 else 1 if d < 4 else 2 + int(min(2, max(0, (n[y, x] - 0.25) * 5)))])
    # four planks round it, the grain along each, the lower and right ones in their own shade
    for side in range(4):
        long = W if side < 2 else H
        g = 0.7 * noise(long, 8, (26, 2), 10 + side) + 0.3 * noise(long, 8, (7, 1), 20 + side)
        for u in range(long):
            for v in range(8):
                if side >= 2 and not v <= min(u, H - 1 - u): continue
                if side < 2 and v > min(u, W - 1 - u): continue
                x, y = ((u, v), (u, H - 1 - v), (v, u), (W - 1 - v, u))[side]
                t = 2 + int(g[v, u] * 2.4) + (1 if side in (0, 2) else 0) - (1 if v == 7 else 0) + (1 if v == 0 and side in (0, 2) else 0) - (1 if v == 0 and side in (1, 3) else 0)
                px[x, y] = rgb(WOOD[max(0, min(5, t))])
    for x, y in ((4, 4), (W - 6, 4), (4, H - 6), (W - 6, H - 6)):
        for i, j, c in ((0, 0, 'e8dcc0'), (1, 0, '9a8f88'), (0, 1, '9a8f88'), (1, 1, '4a3f42')): px[x + i, y + j] = rgb(c)
    # papel picado along the top, on its string
    for k in range(12):
        x0, c = 8 + 20 * k, PICADO[k % 6]
        sag = round(1.6 * (1 - ((k - 5.5) / 5.5) ** 2))
        for i in range(-1, 20):
            if 8 <= x0 + i < W - 8: px[x0 + i, 9 + sag] = rgb('cbb892')
        for j, row in enumerate(FLAG):
            for i, ch in enumerate(row):
                if ch == 'x' and x0 + i < W - 8: px[x0 + i, 10 + sag + j] = rgb(c[1] if i in (9,) and j < 2 or i >= 17 or j == 9 else c[0])

    def chalk(x, y, a):
        r = px[x, y]
        c = rgb(CHALK)
        px[x, y] = tuple(round(r[q] * (1 - a) + c[q] * a) for q in range(3)) + (max(r[3], round(255 * a)),)
    r = np.random.default_rng(8)
    # a line under the title, one between each two
    for x in range(20, W - 20):
        if r.random() < 0.93: chalk(x, 50 + int(x in range(90, 150)), 0.75)
    for k in range(1, 4):
        for x in range(56, W - 18):
            if x % 7 < 4: chalk(x, 53 + 33 * k - 1, 0.22)

    def box(x0, y0, w, h, line, fill):
        """Somebody's hand: corners not quite closed, the stroke thinner in places."""
        for y in range(1, h - 1):
            for x in range(1, w - 1): px[x0 + x, y0 + y] = fill if isinstance(fill, tuple) else fill(x, y)
        c = rgb(line)[:3]
        for x in range(w):
            for y in (0, h - 1):
                if 1 <= x < w - 1: px[x0 + x, y0 + y] = c + (255 if r.random() < 0.88 else 150,)
        for y in range(h):
            for x in (0, w - 1):
                if 1 <= y < h - 1: px[x0 + x, y0 + y] = c + (255 if r.random() < 0.88 else 150,)
    box(260, 0, ROW_W, ROW_H, 'f4d35e', (244, 211, 94, 26))
    box(260, 40, BTN_W, BTN_H, CHALK, (240, 235, 220, 18))
    box(260, 60, BTN_W, BTN_H, 'ffe9a6', lambda x, y: rgb('f7d65f' if y < 4 else 'efbe3f' if y < 11 else 'd99a2c'))
    return im


def preview(path):
    old = [Image.open(os.path.join(ROOT, 'src/main/resources/assets/papon/textures/item/taco_%s.png' % k)).convert('RGBA') for k in KINDS]
    o = Image.new('RGB', (4 * 330, 700), (139, 139, 139))
    for i, k in enumerate(KINDS):
        for j, a in enumerate((old[i], icon(k))):
            for size, at in ((320, (i * 330, 5 + 340 * j)),) if j else ((160, (i * 330, 5)),):
                b = a.resize((size, size), 0)
                o.paste(b, at, b)
        for q, s in enumerate((16, 32, 48)):
            b = icon(k).resize((s, s), 0)
            o.paste(b, (i * 330 + 170 + q * 50, 60), b)
    o.save(path)


if __name__ == '__main__':
    if len(sys.argv) > 1: preview(sys.argv[1])
    else:
        icons()
        print(save(board(), 'textures/gui/taco_menu.png'))
