#!/usr/bin/env python3
"""The finale's props (docs/FINALE.md, Act I: his ofrenda at the Taco Truck).

Writes, under src/main/resources/assets/papon/:
  textures/entity/finale_portrait.png   his photo on the altar: the taquero as everyone knew him (toque, mustache), rendered from
                                        the taco_vendor model (tools/geo_render.py) on a warm studio backdrop, a little faded
  textures/entity/finale_ticket.png     the ticket that drifts down onto the altar: gold card, a torn stub, FINALE
  models/item/fin_frame.json (+png)     the photo's frame: dark carved wood with a stand at the back, the portrait's quad
                                        drawn inside it by finale/client/OfrendaScript
  models/item/fin_toque.json (+png)     the toque he took off in the unmasking
  models/item/fin_mustache.json (+png)  the fake mustache he ripped off
  models/item/fin_plate.json (+png)     a plate of three tacos a mourner leaves him

  python3 tools/gen_finale.py
"""
import json
import math
import os

from PIL import Image, ImageDraw, ImageFilter, ImageFont

import geo_render
from gen_props import ASSETS, Model, solid, tone

PORTRAIT_W, PORTRAIT_H = 96, 128
# the frame's opening, in model units (16 = a block): the portrait's quad fills it
FRAME_W, FRAME_H, OPEN_W, OPEN_H = 9.0, 11.5, 7.0, 9.5


# =========================================================== the portrait
HIDE = {'pencil', 'notepad', 'spatula', 'served_taco', 'fraud_coupon', 'magnifier', 'hair', 'wisps', 'sweat', 'blush', 'tears'}


def portrait():
    geo = json.load(open(os.path.join(ASSETS, 'geo/entity/taco_vendor.geo.json')))['minecraft:geometry'][0]
    names = {b['name']: b for b in geo['bones']}

    def hidden(b):
        while b:
            if b['name'] in HIDE:
                return True
            b = names.get(b.get('parent'))
        return False

    geo = dict(geo, bones=[b for b in geo['bones'] if not hidden(b)])
    tex = Image.open(os.path.join(ASSETS, 'textures/entity/taco_vendor.png'))
    shot = geo_render.render(geo, tex, 14, 6, size=(600, 600)).convert('RGB')
    # the renderer's grey backdrop becomes a warm studio sweep, darker at the edges
    W, H = shot.size
    px = shot.load()
    bg = Image.new('RGB', (W, H))
    bp = bg.load()
    for y in range(H):
        for x in range(W):
            d = math.hypot((x - W / 2) / W, (y - H * 0.42) / H)
            k = max(0.0, 1 - d * 1.5)
            bp[x, y] = (int(120 + 70 * k), int(66 + 48 * k), int(40 + 30 * k))
    for y in range(H):
        for x in range(W):
            r, g, b = px[x, y]
            if abs(r - 226) < 3 and abs(g - 230) < 3 and abs(b - 236) < 3:
                px[x, y] = bp[x, y]
    # head and shoulders: the model fills the render, its head the top half
    box = (int(W * 0.18), int(H * 0.02), int(W * 0.82), int(H * 0.02 + W * 0.64 * PORTRAIT_H / PORTRAIT_W))
    im = shot.crop(box).resize((PORTRAIT_W, PORTRAIT_H), Image.LANCZOS)
    # an old print: warmed, a little faded and soft, a white border, the corners worn
    im = im.filter(ImageFilter.GaussianBlur(0.4))
    p = im.load()
    for y in range(PORTRAIT_H):
        for x in range(PORTRAIT_W):
            r, g, b = p[x, y]
            l = 0.3 * r + 0.59 * g + 0.11 * b
            r, g, b = (r * 0.75 + l * 0.25 + 14, g * 0.75 + l * 0.25 + 6, b * 0.75 + l * 0.25 - 6)
            p[x, y] = (min(255, int(r * 0.92 + 18)), min(255, int(g * 0.92 + 14)), min(255, int(b * 0.92 + 8)))
    d = ImageDraw.Draw(im)
    d.rectangle([0, 0, PORTRAIT_W - 1, PORTRAIT_H - 1], outline=(236, 228, 210), width=4)
    for cx, cy in ((0, 0), (PORTRAIT_W - 1, 0), (0, PORTRAIT_H - 1), (PORTRAIT_W - 1, PORTRAIT_H - 1)):
        d.point([(cx, cy)], fill=(200, 190, 170))
    path = os.path.join(ASSETS, 'textures/entity/finale_portrait.png')
    im.save(path)
    return path


# =========================================================== the ticket
def ticket():
    W, H = 128, 64
    im = Image.new('RGBA', (W, H), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    gold, gold_dk, gold_lt, ink = (232, 184, 64), (170, 116, 30), (252, 226, 140), (92, 38, 22)
    d.rectangle([0, 0, W - 1, H - 1], fill=gold)
    # a soft sheen across it
    for x in range(W):
        for y in range(H):
            k = math.sin((x + y * 0.6) / W * math.pi * 1.6)
            if k > 0.75:
                im.putpixel((x, y), gold_lt)
    d.rectangle([3, 3, W - 4, H - 4], outline=gold_dk, width=2)
    d.rectangle([7, 7, W - 8, H - 8], outline=ink, width=1)
    # the stub: a dotted tear line, ADMIT ONE across it
    stub = W - 28
    for y in range(3, H - 3, 4):
        d.rectangle([stub, y, stub, y + 1], fill=ink)
    small = ImageFont.load_default(size=9)
    stub_im = Image.new('RGBA', (H - 16, 14), (0, 0, 0, 0))
    ImageDraw.Draw(stub_im).text(((H - 16) / 2, 7), 'ADMIT ONE', font=small, fill=ink, anchor='mm')
    im.alpha_composite(stub_im.rotate(90, expand=True), (stub + 6, 8))
    # FINALE, big
    big = ImageFont.load_default(size=22)
    d.text(((stub + 8) / 2 + 2, H / 2 + 1), 'FINALE', font=big, fill=ink, anchor='mm', stroke_width=1, stroke_fill=ink)
    # notched corners (a torn-off ticket)
    for cx, cy in ((0, 0), (W - 1, 0), (0, H - 1), (W - 1, H - 1)):
        d.ellipse([cx - 4, cy - 4, cx + 4, cy + 4], fill=(0, 0, 0, 0))
    path = os.path.join(ASSETS, 'textures/entity/finale_ticket.png')
    im.save(path)
    return path


# =========================================================== the frame, the toque, the mustache, the plate
WOOD, WOOD_DK, WOOD_LT = (78, 44, 26), (48, 26, 16), (112, 68, 38)


def grain(f, r, m):
    m.fill(r, WOOD, 0.05)
    x0, y0, x1, y1 = r
    for y in range(y0, y1):
        for x in range(x0, x1):
            if (x * 3 + y) % 7 == 0:
                m.put(x, y, WOOD_DK)
            elif (x + y * 5) % 11 == 0:
                m.put(x, y, WOOD_LT)


def frame():
    """Standing on its foot at y 0, the opening facing south (+z), centred on x 8; leaning on a stand at the back."""
    m = Model('fin_frame', 64, 11)
    x0, x1 = 8 - FRAME_W / 2, 8 + FRAME_W / 2
    ox0, ox1 = 8 - OPEN_W / 2, 8 + OPEN_W / 2
    oy0, oy1 = (FRAME_H - OPEN_H) / 2, (FRAME_H + OPEN_H) / 2
    z0, z1 = 7.5, 8.5
    m.box([x0, 0, z0], [x1, oy0, z1], grain)              # bottom rail
    m.box([x0, oy1, z0], [x1, FRAME_H, z1], grain)        # top rail
    m.box([x0, oy0, z0], [ox0, oy1, z1], grain)           # left stile
    m.box([ox1, oy0, z0], [x1, oy1, z1], grain)           # right stile
    m.box([ox0, oy0, z0], [ox1, oy1, z0 + 0.2], solid((40, 30, 24)))   # the backing
    # a carved crest on top and a stand behind
    m.box([7, FRAME_H, 7.6], [9, FRAME_H + 1, 8.4], grain)
    m.box([7.5, 0, 4.6], [8.5, 0.6, 7.5], grain)
    m.box([7.5, 0.6, 6.8], [8.5, 7, 7.5], grain, rot={'angle': -22.5, 'axis': 'x', 'origin': [8, 0.6, 7.5]})
    return m.save()


def toque():
    """The chef's hat, upright as he set it down: a band and a big pleated puff."""
    m = Model('fin_toque', 128, 12)
    white, shade = (244, 242, 236), (214, 210, 204)

    def pleats(f, r, mm):
        mm.fill(r, white, 0.03)
        x0, y0, x1, y1 = r
        if f not in ('up', 'down'):
            for x in range(x0, x1):
                if (x - x0) % 3 == 0:
                    for y in range(y0, y1):
                        mm.put(x, y, shade)

    m.box([4.5, 0, 4.5], [11.5, 2.5, 11.5], solid(white, 0.03))
    m.box([4, 2.5, 4], [12, 8, 12], pleats)
    m.box([4.5, 8, 4.5], [11.5, 9, 11.5], solid(white, 0.03))
    m.box([4, 2.5, 4], [12, 8, 12], pleats, rot={'angle': 45, 'axis': 'y', 'origin': [8, 0, 8]})
    return m.save()


def mustache():
    """The fake mustache: a bushy black handlebar, ends curled up."""
    m = Model('fin_mustache', 32, 13)
    black, hi = (30, 22, 18), (62, 48, 40)

    def bushy(f, r, mm):
        mm.fill(r, black, 0.08)
        x0, y0, x1, y1 = r
        for y in range(y0, y1):
            for x in range(x0, x1):
                if mm.rng.random() < 0.18:
                    mm.put(x, y, hi)

    m.box([5, 0, 7.5], [11, 1.6, 8.5], bushy)
    m.box([3, 0.4, 7.5], [5, 1.6, 8.5], bushy, rot={'angle': -22.5, 'axis': 'z', 'origin': [5, 0.4, 8]})
    m.box([11, 0.4, 7.5], [13, 1.6, 8.5], bushy, rot={'angle': 22.5, 'axis': 'z', 'origin': [11, 0.4, 8]})
    m.box([2.2, 1.2, 7.6], [3.2, 2.6, 8.4], bushy)
    m.box([12.8, 1.2, 7.6], [13.8, 2.6, 8.4], bushy)
    return m.save()


def plate():
    """A clay plate with three tacos on it (shells, meat, lettuce, cheese)."""
    m = Model('fin_plate', 128, 14)
    clay, clay_dk, shell, shell_dk = (196, 110, 64), (150, 76, 42), (238, 196, 92), (204, 150, 56)

    def rim(f, r, mm):
        mm.fill(r, clay, 0.05)
        x0, y0, x1, y1 = r
        if f == 'up':
            for x in range(x0, x1):
                mm.put(x, y0, clay_dk)
                mm.put(x, y1 - 1, clay_dk)

    for rot in (None, {'angle': 45, 'axis': 'y', 'origin': [8, 0, 8]}):
        m.box([3, 0, 3], [13, 0.6, 13], rim, rot=rot)

    def filling(f, r, mm):
        mm.fill(r, (110, 60, 36), 0.12)
        x0, y0, x1, y1 = r
        for y in range(y0, y1):
            for x in range(x0, x1):
                k = mm.rng.random()
                if k < 0.3:
                    mm.put(x, y, (96, 170, 60))
                elif k < 0.42:
                    mm.put(x, y, (250, 214, 90))
                elif k < 0.5:
                    mm.put(x, y, (200, 50, 40))

    for i, x in enumerate((4.6, 7.4, 10.2)):
        rot = {'angle': 22.5 if i != 1 else -22.5, 'axis': 'y', 'origin': [x + 0.6, 0.6, 8]}
        m.box([x, 0.6, 5], [x + 0.5, 2.8, 11], solid(shell, 0.06), rot=rot)
        m.box([x + 0.9, 0.6, 5], [x + 1.4, 2.8, 11], solid(shell_dk, 0.06), rot=rot)
        m.box([x + 0.5, 1.4, 5.2], [x + 0.9, 3.0, 10.8], filling, rot=rot)
    return m.save()


if __name__ == '__main__':
    for fn in (portrait, ticket, frame, toque, mustache, plate):
        print(fn())
