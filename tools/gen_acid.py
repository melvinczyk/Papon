"""The acid under the serpent walk (client/VivaRenderer): eight pictures of it, 64 x 64 for four blocks, tiling every way and round in time. python3.11 tools/gen_acid.py [--sheet out.png]"""
import os, sys
import numpy as np
from PIL import Image

N, FRAMES, CELLS = 64, 8, 9
OUT = os.path.join(os.path.dirname(__file__), '../src/main/resources/assets/papon/textures/entity')
# from the bottom of it to the skin of a bubble
RAMP = np.array([[38, 74, 8], [62, 112, 10], [98, 158, 14], [142, 204, 22], [186, 236, 44], [228, 255, 112], [250, 255, 206]], float)


def frame(f):
    r = np.random.default_rng(5)
    at, turn, wide = r.random((CELLS, 2)) * N, r.random(CELLS) * 2 * np.pi, 2 + 3 * r.random(CELLS)
    a = 2 * np.pi * f / FRAMES + turn
    p = at + np.stack([np.cos(a), np.sin(a)], 1) * wide[:, None]
    y, x = np.mgrid[0:N, 0:N] + 0.5
    w = 2 * np.pi / N                                          # (its seams bent: straight, it was stained glass)
    x, y = x + 2.6 * np.sin(w * y * 2 + a[0]) + 1.4 * np.sin(w * (y * 3 + x)), y + 2.6 * np.sin(w * x * 2 + a[1]) + 1.4 * np.cos(w * (x * 3 - y))
    d = np.stack([np.hypot((x - q[0] + N / 2) % N - N / 2, (y - q[1] + N / 2) % N - N / 2) for q in p])
    near = np.sort(d, 0)
    edge = near[1] - near[0]                                   # 0 on the seam between two cells
    k = np.select([edge < 0.9, edge < 2.4, edge < 5, edge < 10], [4, 3, 2, 1], 0)
    y, x = np.mgrid[0:N, 0:N] + 0.5
    # bubbles coming up and going
    for i in range(9):
        c, born = r.random(2) * N, r.integers(FRAMES)
        age = (f - born) % FRAMES
        if age > 4: continue
        rad = 1.2 + age * 0.75
        e = np.hypot((x - c[0] + N / 2) % N - N / 2, (y - c[1] + N / 2) % N - N / 2)
        if age < 4:
            k = np.where(e < rad, 2, k)
            k = np.where(np.abs(e - rad) < 0.6, 5, k)
            k = np.where(np.hypot((x - c[0] + 1 + N / 2) % N - N / 2, (y - c[1] + 1 + N / 2) % N - N / 2) < 0.8, 6, k)
        else: k = np.where(np.abs(e - rad - 0.6) < 0.5, 4, k)
    return Image.fromarray(np.dstack([RAMP[k], np.full((N, N), 255.)]).astype('uint8'), 'RGBA')


if __name__ == '__main__':
    fs = [frame(f) for f in range(FRAMES)]
    for i, im in enumerate(fs): im.save(os.path.join(OUT, f'acid_{i}.png'), optimize=True)
    if '--sheet' in sys.argv:
        s = Image.new('RGB', (4 * 256, 512))
        for i, im in enumerate(fs[:4]):
            two = Image.new('RGB', (128, 128)); [two.paste(im, (a, b)) for a in (0, 64) for b in (0, 64)]
            s.paste(two.resize((256, 256), 0), (256 * i, 0)); s.paste(fs[i + 4].convert('RGB').resize((256, 256), 0), (256 * i, 256))
        s.save(sys.argv[sys.argv.index('--sheet') + 1])
