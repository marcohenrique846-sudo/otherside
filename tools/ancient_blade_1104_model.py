#!/usr/bin/env python3
"""1.104.0: the Ancient Blade after Marco's sheet (assets/LaminaAncestralReferencia.webp): a blade of crystal, pale blue at the
guard and orange at the point, over a dark bronze core engraved in gold; serrated shoulders; a golden guard with diamond ends;
a leather grip and a diamond pommel; five cyan gems. Shapes in the sheet's own pixels (front view), depths from its edge view, the
texture taken from it pixel by pixel, without the ribbons of light that cross it there.
Writes blockbench/ancient_blade.bbmodel (free meshes, to open and edit), the game's mesh (mesh/ancient_blade.json: bones "body", the
solid metal, and "crystal"), its textures (also burning, for the second phase) and the small ghost swords that go round it.
To take an edit made in Blockbench to the game: tools/ancient_blade_1104_model.js. Running this again undoes edits made by hand.
Run at the root: python tools/ancient_blade_1104_model.py [sheet]"""
import base64
import io
import json
import os
import sys
import uuid

import numpy as np
from PIL import Image, ImageDraw, ImageFilter

ASSETS = 'src/main/resources/assets/otherside/'
U = 51.0 / 362.0                       # model pixels to one of the sheet's
CX, TIP = 194.3, 723.8                 # the sword's middle line and its point in the front view
POINT = -24.0                          # where the point is in the model (y up, the middle of the sword near 0)
TW, TH = 192, 384
FX, FY = 4, 6                          # the front view in the texture: sheet (142, 358) is here
SX, SY = 142, 358
LEFT, RIGHT = 142, 248

# the front view, half of it: (y, half width of the crystal, of the core)
ROWS = [(470, 16.5, 9.5), (476, 18.5, 9.8), (479.5, 22.5, 10), (482.5, 19.4, 10.2), (486.5, 17.8, 10.7), (492, 17.8, 10.8), (497, 19.2, 11.6), (502, 21.8, 13.6), (506.5, 26.2, 15.9), (511, 23.2, 14),
        (517, 20.6, 11.8), (524, 18.8, 10.8), (532, 17.9, 10.2), (542, 17.5, 9.9), (560, 17.5, 9.8), (580, 17.5, 9.6), (600, 17.5, 9.6), (620, 17.5, 9.6), (640, 17.5, 9.4), (653, 17.4, 9.2),
        (663, 17.2, 8.2), (672, 16.5, 5.9), (679, 15.3, 3.6), (685.5, 13.7, 0.0), (693, 11.7, 0), (701, 9.2, 0), (709, 6.3, 0), (716.5, 3.5, 0), (723.8, 0.0, 0)]
# half of its thickness there
DEPTH = [(470, 7.0), (500, 7.4), (540, 7.0), (650, 6.8), (685, 6.2), (700, 5.0), (712, 3.2), (723.8, 0.4)]
STEP = 1.3                             # the core stands so far over the crystal

GUARD = [(0, 444.2), (3.5, 444.6), (7.5, 447), (9.8, 451), (12.5, 455.6), (18.2, 454.6), (20.6, 454.8), (23.6, 459), (33.5, 459.2), (36.4, 455.2), (39.6, 451.4), (52, 464),
         (40.4, 477.6), (37, 473.6), (34.5, 469.4), (23.8, 469.8), (20.3, 474.6), (18, 474.6), (13.4, 472), (9.8, 474), (6.4, 479), (3.2, 486.5), (0, 489)]
GUARD_IN = [(0, 446.6), (2.8, 447), (6, 449), (8.4, 453), (12.2, 457.8), (18.4, 457), (19.8, 457), (22.8, 461.2), (34.5, 461.4), (37.8, 457.2), (39.8, 454.6), (49, 464),
            (40.2, 474.2), (38.4, 472), (35.5, 467.4), (22.9, 467.6), (19.6, 472.2), (18.4, 472.2), (13.6, 469.6), (8.6, 471.8), (5, 477), (2, 484.6), (0, 486.4)]
PLATE = [(0, 448.5), (3.4, 454.5), (9.6, 463.5), (4.6, 472.5), (2.0, 480), (0, 485.5)]
PLATE_IN = [(0, 451.5), (2.6, 456.5), (8, 463.5), (3.6, 471.2), (1.4, 477.4), (0, 480)]
POMMEL = [(0, 361.6), (15, 378.4), (8.2, 385), (7.5, 390.6), (0, 390.6)]
POMMEL_IN = [(0, 364.6), (12.2, 378.4), (6.6, 384), (6.2, 389.4), (0, 389.4)]
GRIP = (390.2, 446, 7.3, 7.0)


def lerp_rows(table, y):
    return float(np.interp(y, [r[0] for r in table], [r[1] for r in table]))


class Shape:
    """One mesh: quads of (x, y, z, u, v), in sheet pixels from the middle line, y down; turned outward as they are added."""

    def __init__(self, name, bone):
        self.name, self.bone, self.quads = name, bone, []

    def quad(self, pts, uvs, out):
        p = np.array(pts, float)
        n = np.cross(p[2] - p[0], p[3] - p[1])
        q = [(*pts[i], *uvs[i]) for i in range(4)]
        # (the model mirrors all three axes, so what turns outward there turns inward here)
        if np.dot(n, out) > 0:
            q.reverse()
        self.quads.append(q)

    def front(self, pts, out, side):
        """Painted with the front view, wherever it turns (both faces alike, each side of the world its own colours)."""
        self.quad(pts, [(FX + CX + x - SX, FY + y - SY) for x, y, _ in pts], out)


def whole(half):
    """The outline from half of it: clockwise from the top."""
    left = [(-x, y) for x, y in reversed(half) if x > 0]
    return list(half) + left


def triangles(poly):
    """Ears cut off one by one."""
    pts = list(range(len(poly)))
    area = sum(poly[i][0] * poly[(i + 1) % len(poly)][1] - poly[(i + 1) % len(poly)][0] * poly[i][1] for i in pts)
    sign = 1 if area > 0 else -1
    cross = lambda a, b, c: ((b[0] - a[0]) * (c[1] - a[1]) - (b[1] - a[1]) * (c[0] - a[0])) * sign
    out = []
    while len(pts) > 3:
        for k in range(len(pts)):
            i, j, l = pts[k - 1], pts[k], pts[(k + 1) % len(pts)]
            a, b, c = poly[i], poly[j], poly[l]
            if cross(a, b, c) <= 1e-9:
                continue
            if any(cross(a, b, poly[m]) > -1e-9 and cross(b, c, poly[m]) > -1e-9 and cross(c, a, poly[m]) > -1e-9 for m in pts if m not in (i, j, l)):
                continue
            out.append((i, j, l))
            pts.pop(k)
            break
        else:
            break
    if len(pts) == 3:
        out.append(tuple(pts))
    return out


WALLS = {'up': (124, 8), 'side': (124, 32), 'down': (124, 56), 'bronze': (124, 80)}   # 24 wide, 16 high each
LEATHER = (124, 104)                                                                  # the grip's side, 16 x 58


def plate(shape, half, half_in, z0, z1, wall_to=None):
    """A piece of gold cut to an outline: its wall from back to front, a bevel, and its faces."""
    poly, inner = whole(half), whole(half_in)
    n = len(poly)
    low = -z0 if wall_to is None else wall_to
    for i in range(n):
        j = (i + 1) % n
        (x0, y0), (x1, y1) = poly[i], poly[j]
        normal = np.array([y1 - y0, -(x1 - x0), 0.0])
        mid = np.array([(x0 + x1) / 2, (y0 + y1) / 2, 0])
        length = np.hypot(x1 - x0, y1 - y0)
        # clockwise on the screen (y down): outward is (dy, -dx)
        up = -normal[1] / max(length, 1e-6)
        u, v = WALLS['up' if up > 0.35 else 'down' if up < -0.35 else 'side']
        w = min(23.0, max(2.0, length))
        for s in (1, -1) if wall_to is not None else (0,):
            a, b = (-z0, z0) if s == 0 else (low * s, z0 * s)
            v0, v1 = (0.5, 15.5) if s == 0 else (8, 0.5)
            shape.quad([(x0, y0, a), (x1, y1, a), (x1, y1, b), (x0, y0, b)], [(u + 0.5, v + v0), (u + w, v + v0), (u + w, v + v1), (u + 0.5, v + v1)], normal)
        for s in (1, -1):
            shape.front([(x0, y0, z0 * s), (x1, y1, z0 * s), (*inner[j], z1 * s), (*inner[i], z1 * s)], normal * 0.5 + np.array([0, 0, 40.0 * s]), s)
    for s in (1, -1):
        for i, j, k in triangles(inner):
            pts = [(*inner[i], z1 * s), (*inner[j], z1 * s), (*inner[k], z1 * s)]
            shape.front([*pts, pts[2]], np.array([0, 0, s]), s)


def gem(shape, x, y, a, b, z0, z1, flat=0.42):
    """A cut stone: a diamond rising to a small flat top."""
    rim = [(x, y - b), (x + a, y), (x, y + b), (x - a, y)]
    top = [(x, y - b * flat), (x + a * flat, y), (x, y + b * flat), (x - a * flat, y)]
    for s in (1, -1):
        for i in range(4):
            j = (i + 1) % 4
            mid = np.array([(rim[i][0] + rim[j][0]) / 2 - x, (rim[i][1] + rim[j][1]) / 2 - y, 6.0 * s])
            shape.front([(*rim[i], z0 * s), (*rim[j], z0 * s), (*top[j], z1 * s), (*top[i], z1 * s)], mid, s)
        shape.front([(*p, z1 * s) for p in top], np.array([0, 0, s]), s)


def build():
    shapes = []
    core = Shape('nucleo', 'body')
    crystal = Shape('cristal', 'crystal')
    for (y0, o0, c0), (y1, o1, c1) in zip(ROWS, ROWS[1:]):
        t0, t1 = lerp_rows(DEPTH, y0), lerp_rows(DEPTH, y1)
        s0, s1 = min(STEP, t0 * 0.3) * (1 if c0 > 0 else 0), min(STEP, t1 * 0.3) * (1 if c1 > 0 else 0)
        for s in (1, -1):
            if c0 > 0:
                core.front([(-c0, y0, t0 * s), (c0, y0, t0 * s), (c1, y1, t1 * s), (-c1, y1, t1 * s)], np.array([0, 0, s]), s)
            for e in (1, -1):
                if c0 > 0:
                    u, v = WALLS['bronze']
                    k0, k1 = 0.5 + (y0 - 470) / 216 * 23, 0.5 + (y1 - 470) / 216 * 23
                    core.quad([(c0 * e, y0, t0 * s), (c1 * e, y1, t1 * s), (c1 * e, y1, (t1 - s1) * s), (c0 * e, y0, (t0 - s0) * s)],
                              [(u + k0, v + 0.5), (u + k1, v + 0.5), (u + k1, v + 2.5), (u + k0, v + 2.5)], np.array([e, 0, 0.0]))
                crystal.front([(c0 * e, y0, (t0 - s0) * s), (o0 * e, y0, 0), (o1 * e, y1, 0), (c1 * e, y1, (t1 - s1) * s)], np.array([e, 0, 1.5 * s]), s)
    shapes += [core, crystal]
    guard = Shape('guarda', 'body')
    plate(guard, GUARD, GUARD_IN, 4.4, 6.0)
    shapes.append(guard)
    middle = Shape('placa', 'body')
    plate(middle, PLATE, PLATE_IN, 9.0, 10.0, wall_to=5.5)
    shapes.append(middle)
    for e, name in ((1, 'ponta_direita'), (-1, 'ponta_esquerda')):
        end = Shape(name, 'body')
        gem(end, 40.0 * e, 463.6, 3.4, 3.6, 5.9, 7.2)
        shapes.append(end)
    stone = Shape('gema', 'body')
    gem(stone, 0.1, 464.0, 7.6, 9.4, 9.8, 13.4)
    shapes.append(stone)
    grip = Shape('cabo', 'body')
    y0, y1, a, b = GRIP
    ring = [(a * np.cos(np.pi / 8 + k * np.pi / 4) / np.cos(np.pi / 8), b * np.sin(np.pi / 8 + k * np.pi / 4) / np.cos(np.pi / 8)) for k in range(8)]
    for k in range(8):
        (x0, z0), (x1, z1) = ring[k], ring[(k + 1) % 8]
        out = np.array([x0 + x1, 0, z0 + z1])
        pts = [(x0, y0, z0), (x1, y0, z1), (x1, y1, z1), (x0, y1, z0)]
        if abs(out[2]) > abs(out[0]) * 0.5:
            grip.front(pts, out, 1)
        else:
            u, v = LEATHER
            grip.quad(pts, [(u + 0.5 + (z + 7) / 14 * 15, v + 0.5 + (y - y0) / (y1 - y0) * 57) for _, y, z in pts], out)
    shapes.append(grip)
    pommel = Shape('pomo', 'body')
    plate(pommel, POMMEL, POMMEL_IN, 5.0, 6.4)
    shapes.append(pommel)
    top = Shape('gema_pomo', 'body')
    gem(top, 0.1, 377.8, 6.6, 7.4, 6.3, 9.0)
    shapes.append(top)
    return shapes


# ---------------------------------------------------------------------------------------------------------------- the texture

def smooth(a, b, x):
    t = np.clip((x - a) / (b - a), 0, 1)
    return t * t * (3 - 2 * t)


def mask(polys, k=4):
    im = Image.new('L', (TW * k, TH * k))
    d = ImageDraw.Draw(im)
    for p in polys:
        d.polygon([((FX + CX + x - SX) * k, (FY + y - SY) * k) for x, y in p], fill=255)
    return np.asarray(im.resize((TW, TH), Image.BOX)).astype(float) / 255


def grow(rgb, known, n):
    """The colours at the rim go on outward, so no edge shows what was beside it in the sheet."""
    rgb, known = rgb.copy(), known.copy()
    for _ in range(n):
        total, count = np.zeros_like(rgb), np.zeros(known.shape)
        for dy, dx in ((0, 1), (0, -1), (1, 0), (-1, 0)):
            k = np.roll(known, (dy, dx), (0, 1))
            total += np.roll(rgb, (dy, dx), (0, 1)) * k[..., None]
            count += k
        new = ~known & (count > 0)
        rgb[new] = total[new] / count[new][:, None]
        known |= new
    return rgb, known


def paint(path):
    sheet = np.asarray(Image.open(path).convert('RGBA')).astype(float)[..., :3]
    tex = np.zeros((TH, TW, 3))
    h, w = TIP + 2 - SY, RIGHT - LEFT
    h = int(h)
    tex[FY:FY + h, FX:FX + w] = sheet[SY:SY + h, LEFT:RIGHT]
    gy, gx = np.mgrid[0:TH, 0:TW]
    sy, sx = gy - FY + SY + 0.5, gx - FX + SX + 0.5 - CX           # sheet row, and how far from the middle line
    half_o = np.interp(sy, [r[0] for r in ROWS], [r[1] for r in ROWS])
    half_c = np.interp(sy, [r[0] for r in ROWS], [r[2] for r in ROWS])
    blade = (sy >= 488) | ((sy > 470) & (np.abs(sx) > 9))
    front = gx < 120
    inside_c = front & blade & (np.abs(sx) < half_c)
    inside_o = front & blade & (np.abs(sx) < half_o) & ~inside_c

    # --- the crystal: by rows, how the sheet has it at so much of the way from the core to the edge, without the ribbon
    at = np.clip((np.abs(sx) - half_c) / np.maximum(half_o - half_c, 0.01), 0, 1)
    source = tex.copy()
    steps = np.linspace(0.06, 0.94, 9)
    table = {}
    for e in (-1, 1):
        rows = np.arange(471, 723)
        got = np.zeros((len(rows), 9, 3))
        for i, y in enumerate(rows):
            o, c = np.interp(y + 0.5, [r[0] for r in ROWS], [r[1] for r in ROWS]), np.interp(y + 0.5, [r[0] for r in ROWS], [r[2] for r in ROWS])
            for k, t in enumerate(steps):
                x = CX + e * (c + (o - c) * t)
                got[i, k] = sheet[y, int(np.clip(np.floor(x), 0, sheet.shape[1] - 1))]
        # where the ribbons of light cross it: from what is above and below
        for y0, y1 in ((526, 612) if e < 0 else (538, 622),):
            i0, i1 = y0 - 471, y1 - 471
            a, b = np.median(got[i0 - 6:i0], axis=0), np.median(got[i1:i1 + 6], axis=0)
            k = np.linspace(0, 1, i1 - i0)[:, None, None]
            got[i0:i1] = a * (1 - k) + b * k
        table[e] = got
    for e in (-1, 1):
        part = inside_o & (np.sign(sx) == e)
        ys, xs = np.nonzero(part)
        i = np.clip(sy[ys, xs].astype(int) - 471, 0, table[e].shape[0] - 1)
        k = np.clip(np.round((at[ys, xs] - 0.06) / 0.11), 0, 8).astype(int)
        tex[ys, xs] = table[e][i, k]
    # facets in it: pale planes that slant across, and its two bright edges
    slant = (sy * 0.5 + np.abs(sx) * 1.15 + (sx > 0) * 9) % 31
    facet = smooth(0, 1.5, slant) * smooth(7, 5.5, slant) * 0.16 + smooth(14, 15, slant) * smooth(17.5, 16.5, slant) * 0.1
    facet *= inside_o * smooth(505, 535, sy)
    tex += (255 - tex) * facet[..., None]
    rim = inside_o & (np.abs(sx) > half_o - 1.1)
    near = inside_o & (np.abs(sx) < half_c + 1.1) & (half_c > 0)
    ridge = inside_o & (half_c <= 0.3) & (np.abs(sx) < 0.9)
    warm = smooth(560, 650, sy)[..., None]
    edge = np.array([236, 246, 255]) * (1 - warm) + np.array([255, 244, 205]) * warm
    tex[rim] = tex[rim] * 0.4 + edge[rim] * 0.6
    gilt = np.array([232, 226, 214]) * (1 - warm) + np.array([255, 232, 170]) * warm
    tex[near] = tex[near] * 0.45 + gilt[near] * 0.55
    tex[ridge] = tex[ridge] * 0.3 + edge[ridge] * 0.7

    # --- the core: the sheet's own where no light crosses it
    hidden = smooth(558, 565, sy) * smooth(596, 588, sy)
    bronze = np.array([58, 34, 26]) * (1 - smooth(520, 690, sy)[..., None]) + np.array([118, 62, 42]) * smooth(520, 690, sy)[..., None]
    grain = np.random.default_rng(1104).normal(0, 1, (TH, TW))
    grain = (grain + np.roll(grain, 1, 0) + np.roll(grain, 2, 0) + np.roll(grain, 1, 1)) * 2.2
    bronze = bronze + grain[..., None] * np.array([1.0, 0.8, 0.7])
    # (the cool haze of the light over it, elsewhere)
    cool = smooth(-14, 8, tex[..., 2] - tex[..., 0] * 0.78) * smooth(528, 545, sy) * smooth(640, 615, sy) * inside_c
    hidden = np.maximum(hidden, cool)
    both = tex.copy()
    near_c = inside_c & (hidden > 0)
    tex[near_c] = (bronze * hidden[..., None] + both * (1 - hidden[..., None]))[near_c]
    # the engraving goes on through it: the last lozenge closes, a drop of gold runs down from it
    draw = Image.new('L', (TW * 4, TH * 4))
    d = ImageDraw.Draw(draw)
    pt = lambda x, y: ((FX + CX + x - SX) * 4, (FY + y - SY) * 4)
    for e in (-1, 1):
        d.line([pt(6.4 * e, 556), pt(3.3 * e, 562), pt(0.2 * e, 568.5)], fill=255, width=5)
    d.line([pt(0, 568), pt(0, 596)], fill=255, width=7)
    for e, y in ((1, 574), (-1, 579), (1, 584)):
        d.line([pt(0, y + 5), pt(4.2 * e, y), pt(6.4 * e, y - 5)], fill=210, width=4)
    line = np.asarray(draw.resize((TW, TH), Image.BOX)).astype(float) / 255 * inside_c * smooth(552, 558, sy) * smooth(602, 594, sy)
    gold = np.array([250, 214, 120])
    tex += (gold - tex) * np.clip(line * 1.15, 0, 1)[..., None]

    # --- the hilt: as it is, its dark outline kept inside the shape
    hilt = mask([whole(GUARD), whole(POMMEL), [(-7.3, 388), (7.3, 388), (7.3, 448), (-7.3, 448)]]) > 0.5
    known = (hilt & front) | inside_c | inside_o
    tex, known = grow(tex, known, 5)

    # --- its walls: the gold of the edge view, lit from above and not
    view = {'up': (1194, 367, 1206, 378), 'side': (1194, 452, 1206, 466), 'down': (1194, 468, 1206, 477)}
    for name, box in view.items():
        u, v = WALLS[name]
        part = Image.fromarray(sheet[box[1]:box[3], box[0]:box[2]].astype(np.uint8)).resize((24, 16), Image.BICUBIC)
        part = np.asarray(part).astype(float)
        shade = np.ones((16, 1, 1))
        shade[0], shade[15], shade[1], shade[14] = 0.5, 0.5, 1.12, 0.86
        tex[v:v + 16, u:u + 24] = np.clip(part * shade, 0, 255)
    u, v = WALLS['bronze']
    k = np.linspace(0, 1, 24)[None, :, None]
    tex[v:v + 16, u:u + 24] = np.array([40, 24, 20]) * (1 - k) + np.array([112, 56, 34]) * k
    u, v = LEATHER
    part = Image.fromarray(sheet[392:447, 1193:1208].astype(np.uint8)).resize((16, 58), Image.BICUBIC)
    tex[v:v + 58, u:u + 16] = np.asarray(part)
    tex = np.clip(tex, 0, 255)

    # --- what shines: the engraving, the gems, the crystal a little
    v, lowest = tex.max(2), tex.min(2)
    r, g, b = tex[..., 0], tex[..., 1], tex[..., 2]
    runes = inside_c * smooth(135, 215, v) * smooth(20, 60, r - b)
    gems = np.zeros((TH, TW))
    for x, y, a, c in ((0.1, 464, 7.6, 9.4), (0.1, 377.8, 6.6, 7.4), (40, 463.6, 3.4, 3.6), (-40, 463.6, 3.4, 3.6)):
        gems = np.maximum(gems, (np.abs(sx - x) / a + np.abs(sy - y) / c < 0.98) * front * smooth(70, 190, np.maximum(g, b)))
    glass = inside_o * (0.34 + 0.34 * at ** 3)
    glow = tex * np.maximum(runes, gems * 0.62)[..., None]
    # (the crystal's own light is ice by the shoulders and fire at the point, as the sheet's: this is the part no shader recolours)
    hue = np.dstack([np.interp(sy, (480, 560, 625, 720), c) for c in ((70, 165, 255, 255), (165, 218, 232, 182), (232, 240, 186, 96))])
    glow = np.where(inside_o[..., None], hue * (0.35 + 0.65 * v / 255)[..., None] * (glass * 1.5)[..., None], glow)
    alpha = np.where(known | (gx >= 120), 255, 0).astype(float)
    alpha[inside_o] = 214 + 41 * np.maximum(at[inside_o] ** 2, near[inside_o])
    return tex, alpha, glow, dict(runes=runes, gems=gems, crystal=inside_o, sy=sy, core=inside_c)


def burning(tex, glow, masks):
    """The second phase: the gems red, the engraving and the crystal as if out of a forge."""
    out, g2 = tex.copy(), glow.copy()
    v = tex.max(2, keepdims=True)
    k = np.clip(masks['gems'], 0, 1)[..., None]
    red = np.concatenate([v * 1.02, v * 0.22 + np.clip(v - 205, 0, 99) * 2.2, v * 0.2 + np.clip(v - 215, 0, 99) * 2.0], 2)
    out = out * (1 - k) + np.clip(red, 0, 255) * k
    g2 = g2 * (1 - k) + np.clip(red, 0, 255) * k * 0.8
    c = masks['crystal'][..., None]
    lum = tex.mean(2, keepdims=True)
    hot = np.concatenate([np.clip(lum * 1.12 + 14, 0, 255), np.clip(lum * 1.22 - 82, 0, 255), np.clip(lum * 1.35 - 176, 0, 255)], 2)
    t = smooth(0, 1, np.interp(masks['sy'], (480, 720), (1.0, 0.55)))[..., None]
    out = np.where(c, tex * (1 - t) + hot * t, out)
    g2 = np.where(c, out * (glow.max(2, keepdims=True) / np.maximum(v, 1)) * 1.15, g2)
    rn = masks['runes'][..., None]
    lava = np.concatenate([v, v * 0.52, v * 0.16], 2)
    out = out * (1 - rn * 0.75) + lava * rn * 0.75
    g2 = g2 * (1 - rn) + np.clip(lava * 1.1, 0, 255) * rn
    return np.clip(out, 0, 255), np.clip(g2, 0, 255)


def rgba(rgb, a):
    return Image.fromarray(np.dstack([np.clip(rgb, 0, 255), np.clip(a, 0, 255)]).round().astype(np.uint8), 'RGBA')


def ghost(path):
    """The small sword at the lower right of the front view, set upright, point down: what goes round the blade (32 x 64)."""
    im = Image.open(path).convert('RGBA').crop((216, 588, 256, 662))
    im = im.resize((im.width * 4, im.height * 4), Image.BICUBIC).rotate(11.0, Image.BICUBIC).resize((im.width, im.height), Image.LANCZOS)
    a = np.asarray(im).astype(float)
    al = np.clip((a[..., 3] - 110) / 100, 0, 1) * np.clip((a[..., 2] - a[..., 0] + 30) / 60, 0, 1)
    # (only what hangs together with it)
    seen, todo = np.zeros(al.shape, bool), [tuple(np.argwhere(al > 0.9)[len(np.argwhere(al > 0.9)) // 2])]
    while todo:
        y, x = todo.pop()
        if 0 <= y < al.shape[0] and 0 <= x < al.shape[1] and al[y, x] > 0.2 and not seen[y, x]:
            seen[y, x] = True
            todo += [(y + 1, x), (y - 1, x), (y, x + 1), (y, x - 1)]
    al = al * seen
    ys, xs = np.nonzero(seen)
    part = np.dstack([a[..., :3], al * 255])[ys.min():ys.max() + 1, xs.min():xs.max() + 1]
    middle = int(round((al.sum(0) * np.arange(al.shape[1])).sum() / al.sum())) - xs.min()
    out = np.zeros((64, 32, 4))
    h, x0 = min(64, part.shape[0]), 16 - middle
    for y in range(h):
        for x in range(part.shape[1]):
            if 0 <= x + x0 < 32:
                out[(64 - h) // 2 + y, x + x0] = part[y, x]
    return Image.fromarray(out.round().astype(np.uint8), 'RGBA')


def main(path):
    shapes = build()
    tex, alpha, glow, masks = paint(path)
    hot, hot_glow = burning(tex, glow, masks)
    folder = ASSETS + 'textures/entity/'
    rgba(tex, alpha).save(folder + 'ancient_blade.png', optimize=True)
    rgba(hot, alpha).save(folder + 'ancient_blade_enraged.png', optimize=True)
    for name, g in (('ancient_blade_glow', glow), ('ancient_blade_glow_enraged', hot_glow)):
        rgba(g, np.where(g.max(2) > 6, 255, 0)).save(folder + name + '.png', optimize=True)

    def model(p):
        x, y, z = p[:3]
        return [round(-x * U, 4), round(POINT + (TIP - y) * U, 4), round(-z * U, 4)]
    bones = []
    for bone in ('body', 'crystal'):
        quads = [[round(c, 5) for p in q for c in (*model(p), p[3] / TW, p[4] / TH)] for s in shapes if s.bone == bone for q in s.quads]
        bones.append({'name': bone, 'parent': -1, 'pivot': [0, 0, 0], 'quads': quads})
    with open(ASSETS + 'mesh/ancient_blade.json', 'w', newline='\n') as f:
        json.dump({'bones': bones}, f, separators=(',', ':'))

    # --- the Blockbench source
    def uid(text):
        return str(uuid.uuid5(uuid.NAMESPACE_URL, 'otherside/ancient_blade/' + text))
    elements, children = [], {'body': [], 'crystal': []}
    for s in shapes:
        vertices, index, faces = {}, {}, {}
        for n, q in enumerate(s.quads):
            ids, uv = [], {}
            for p in q:
                at = tuple(model(p))
                key = index.setdefault(at, 'v%d' % len(index))
                vertices[key] = list(at)
                if key not in ids:
                    ids.append(key)
                    uv[key] = [round(p[3], 3), round(p[4], 3)]
            if len(ids) > 2:
                faces['f%d' % n] = {'uv': uv, 'vertices': ids, 'texture': 0}
        elements.append({'name': s.name, 'color': 0, 'origin': [0, 0, 0], 'rotation': [0, 0, 0], 'shading': 'flat', 'export': True, 'visibility': True, 'locked': False,
                         'render_order': 'default', 'scope': 0, 'allow_mirror_modeling': True, 'vertices': vertices, 'faces': faces, 'type': 'mesh', 'uuid': uid(s.name)})
        children[s.bone].append(uid(s.name))
    groups = [{'name': b, 'uuid': uid('bone/' + b), 'export': True, 'locked': False, 'scope': 0, 'visibility': True, 'origin': [0, 0, 0], 'rotation': [0, 0, 0], 'color': 0, 'children': []} for b in children]
    png = io.BytesIO()
    rgba(tex, alpha).save(png, 'PNG')
    textures = [{'name': 'ancient_blade.png', 'path': '', 'folder': '', 'namespace': '', 'id': '0', 'width': TW, 'height': TH, 'uv_width': TW, 'uv_height': TH, 'particle': False, 'render_mode': 'default',
                 'render_sides': 'front', 'frame_time': 1, 'visible': True, 'internal': True, 'saved': False, 'uuid': uid('texture'),
                 'source': 'data:image/png;base64,' + base64.b64encode(png.getvalue()).decode()}]
    project = {'meta': {'format_version': '5.0', 'model_format': 'free', 'box_uv': False}, 'name': 'LaminaAncestral', 'model_identifier': '', 'visible_box': [1, 1, 0],
               'resolution': {'width': TW, 'height': TH}, 'elements': elements, 'groups': groups,
               'outliner': [{'uuid': uid('bone/' + b), 'isOpen': True, 'children': c} for b, c in children.items()], 'textures': textures}
    for out in ('blockbench/ancient_blade.bbmodel', 'F:/Mod/assets/LaminaAncestral.bbmodel'):
        if os.path.isdir(os.path.dirname(out)):
            with open(out, 'w', newline='\n') as f:
                json.dump(project, f)

    ghost(path).save(folder + 'ancient_blade_ghost.png', optimize=True)
    # a soft light, for what is added to the picture
    gy, gx = np.mgrid[0:64, 0:64] - 31.5
    soft = np.clip(1 - np.hypot(gx, gy) / 31.0, 0, 1) ** 2 * 255
    rgba(np.repeat(soft[..., None], 3, 2), np.where(soft > 1, 255, 0)).save(folder + 'ancient_blade_halo.png', optimize=True)
    print('quads', [len(s.quads) for s in shapes], sum(len(s.quads) for s in shapes))


if __name__ == '__main__':
    main(sys.argv[1] if len(sys.argv) > 1 else 'F:/Mod/assets/LaminaAncestralReferencia.webp')
