"""The items' sprites of 1.99.0, since 1.100.0 at 16 by 16 as the game's own (but for the Adventure Book, 32 by 32), in the manner of the Adventure Book's (Marco's picture): rich
ramps whose shadows turn to violet and whose lights turn to yellow, light from the upper left, a dark line round each part.

    python tools/items_199_sprites.py [name...]        draws them (all of them, or those named)
    python tools/items_199_sprites.py --sheet out.png  only a sheet to look at

Each sprite is parts laid one over another. A part has a shape and a relief; its light comes from the relief, is cut
into six tones and has its lone pixels taken away; a line of its darkest tone parts it from what is under it.
Not here: the textures of 3D models (the two atlases, the grimoire, the shield, the battery pack).
"""
import math
import os
import sys

import numpy as np
from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
TEX = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'otherside', 'textures')
N = 16        # texels
W = 32        # the plan the shapes are given on: two units to a texel
FIT = 0.93    # drawn a little smaller, so that the line round them fits
Y, X = ((np.mgrid[0:N, 0:N] + 0.5) * W / N - W / 2) / FIT + W / 2
THIN = 1.0    # nothing thinner than a texel
LIGHT = np.array([-0.52, -0.66, 0.54])
LIGHT = LIGHT / np.linalg.norm(LIGHT)
SPRITES = {}


def rgb(h):
    return np.array([int(h[i:i + 2], 16) for i in (0, 2, 4)], float)


def ramp(base, dark='1c1040', light='fff0c0', depth=1.0):
    """Seven tones round a base: the line, deep, shadow, base, light, bright, glint."""
    b, d, l = rgb(base), rgb(dark), rgb(light)
    mix = lambda a, c, t: a + (c - a) * t
    out = [mix(b, d, 0.86) * 0.72, mix(b, d, 0.60 * depth) * 0.86, mix(b, d, 0.32 * depth) * 0.94, b, mix(b, l, 0.30), mix(b, l, 0.62), mix(b, rgb('fffef4'), 0.90)]
    return [tuple(int(v) for v in np.clip(c, 0, 255)) for c in out]


R = {
    'copper': ramp('d8743c', '3a1030'), 'steel': ramp('8e9cb0', '161c40', 'f0f8ff'), 'iron': ramp('c2c6ca', '2a2c50', 'ffffff'),
    'gold': ramp('eca420', '5a1a18', 'fff4a0'), 'alloy': ramp('9a72e0', '1c0c50', 'ffd8ff'), 'wood': ramp('a8703a', '2c1028', 'ffe0a0'),
    'dark': ramp('6a4226', '1a0820', 'f0c088'), 'leather': ramp('96582c', '260a20', 'ffd098'), 'bone': ramp('e2d6b2', '4a3048', 'fffff0'),
    'linen': ramp('d2ac70', '4a2430', 'fff4cc'), 'violet': ramp('5a34a0', '100428', 'd8a8ff'), 'navy': ramp('333c78', '080824', 'a8b8ff'),
    'soul': ramp('38c4cc', '06203c', 'e0fff4'), 'weave': ramp('2e8c9c', '08183c', 'a8fff0'), 'blood': ramp('b8262e', '2a0428', 'ffb088'),
    'green': ramp('3c9a44', '06203a', 'e8ff98'), 'emerald': ramp('28c468', '043038', 'dcffc0'), 'black': ramp('343a48', '08081a', 'a8b8d0'),
    'glass': ramp('9cc8dc', '2c3c70', 'ffffff'), 'ice': ramp('7ab8ec', '1c2470', 'ffffff'), 'pink': ramp('f03cb0', '3c0450', 'ffe0f0'),
    'cyan': ramp('30d0f4', '082860', 'f0ffff'), 'lilac': ramp('c4a0f8', '3c2080', 'fff4ff'), 'white': ramp('dcdce8', '3c3868', 'ffffff'),
    'orange': ramp('f08424', '4c0c24', 'ffe890'), 'fire': ramp('ff7a28', '7a0c20', 'fff080'), 'teal': ramp('1f9080', '04183c', 'c0ffd8'),
    'blue': ramp('3a78d8', '0a1048', 'c8f0ff'), 'red': ramp('dc3a34', '3c0430', 'ffc898'), 'stone': ramp('8c8478', '241c38', 'fff4dc'),
    'crimson': ramp('a02634', '200826', 'ff9a78'), 'maroon': ramp('5c1a30', '14061c', 'd06068'), 'vesper': ramp('8a3ee0', '12062e', 'f0c8ff'),
    'moss': ramp('6c8c3c', '101c30', 'f0f0a0'), 'coal': ramp('26222e', '06040e', '8c7c9c'), 'sand': ramp('e4c078', '5a2c30', 'fffce0'),
}


def noise(x, y, seed=0):
    h = math.sin(x * 127.1 + y * 311.7 + seed * 74.7) * 43758.5453
    return h - math.floor(h)


# ----- shapes: (where, relief)

def seg(ax, ay, bx, by):
    dx, dy = bx - ax, by - ay
    t = np.clip(((X - ax) * dx + (Y - ay) * dy) / max(1e-6, dx * dx + dy * dy), 0, 1)
    return np.hypot(X - ax - dx * t, Y - ay - dy * t), t


def ell(cx, cy, rx, ry=None, h=None):
    ry = rx if ry is None else ry
    d = np.hypot((X - cx) / rx, (Y - cy) / ry)
    m = d <= 1
    return m, np.where(m, (min(rx, ry) if h is None else h) * np.sqrt(np.clip(1 - d * d, 0, 1)), 0)


def poly(pts, bevel=1.6, k=0.9):
    m = np.zeros((N, N), bool)
    dist = np.full((N, N), 99.0)
    for (ax, ay), (bx, by) in zip(pts, pts[1:] + pts[:1]):
        cross = ((ay > Y) != (by > Y)) & (X < (bx - ax) * (Y - ay) / ((by - ay) if by != ay else 1e-9) + ax)
        m ^= cross
        dist = np.minimum(dist, seg(ax, ay, bx, by)[0])
    return m, np.where(m, np.minimum(dist, bevel) * k, 0)


def rect(x0, y0, x1, y1, bevel=1.4, k=0.9):
    return poly([(x0, y0), (x1, y0), (x1, y1), (x0, y1)], bevel, k)


def tube(pts, r0, r1=None):
    r1 = max(THIN, r0 if r1 is None else r1)
    r0 = max(THIN, r0)
    m, h = np.zeros((N, N), bool), np.zeros((N, N))
    n = len(pts) - 1
    for i in range(n):
        d, t = seg(*pts[i], *pts[i + 1])
        r = r0 + (r1 - r0) * (i + t) / n
        inside = d <= r
        m |= inside
        h = np.maximum(h, np.where(inside, np.sqrt(np.clip(r * r - d * d, 0, None)), 0))
    return m, h


def ring(cx, cy, rx, ry=None, w=2.0):
    ry = rx if ry is None else ry
    w = max(w, 2 * THIN)
    d = np.hypot((X - cx) / rx, (Y - cy) / ry)
    away = (d - 1) * min(rx, ry)
    m = np.abs(away) <= w / 2
    return m, np.where(m, np.sqrt(np.clip(w * w / 4 - away * away, 0, None)), 0)


def join(*shapes):
    m, h = np.zeros((N, N), bool), np.zeros((N, N))
    for a, b in shapes:
        m |= a
        h = np.maximum(h, b)
    return m, h


def cut(shape, *others):
    m = shape[0].copy()
    for o in others:
        m &= ~o[0]
    return m, np.where(m, shape[1], 0)


def within(shape, other):
    m = shape[0] & other[0]
    return m, np.where(m, shape[1], 0)


def turn(pts, deg, cx=16, cy=16):
    c, s = math.cos(math.radians(deg)), math.sin(math.radians(deg))
    return [(cx + (x - cx) * c - (y - cy) * s, cy + (x - cx) * s + (y - cy) * c) for x, y in pts]


def arc(cx, cy, r, a0, a1, n=24, ry=None):
    ry = r if ry is None else ry
    return [(cx + r * math.cos(math.radians(a0 + (a1 - a0) * i / n)), cy + ry * math.sin(math.radians(a0 + (a1 - a0) * i / n))) for i in range(n + 1)]


def mirror(pts):
    return [(W - x, y) for x, y in pts]


class Sprite:
    def __init__(self):
        self.img = np.zeros((N, N, 4), np.uint8)
        self.line = np.zeros((N, N), bool)

    def put(self, shape, mat, tone=0.0, line=True, pattern=None, soft=1.0):
        m, h = shape
        r = R[mat] if isinstance(mat, str) else mat
        gy, gx = np.gradient(h, W / N / FIT)
        nz = 1.0 / np.sqrt(gx * gx + gy * gy + 1)
        lam = (-gx * LIGHT[0] - gy * LIGHT[1] + LIGHT[2]) * nz
        light = 0.10 + 0.78 * np.clip(lam, 0, 1) * soft + (1 - soft) * 0.42 + tone
        if pattern is not None:
            light = light + pattern
        at = np.clip((light * 6).astype(int), 0, 5) + 1
        at = np.where((at == 6) & (lam < 0.90) & (light < 1.02), 5, at)
        # no lone pixels
        for _ in range(2):
            p = np.pad(np.where(m, at, -1), 1, constant_values=-1)
            around = np.stack([p[:-2, 1:-1], p[2:, 1:-1], p[1:-1, :-2], p[1:-1, 2:]])
            alone = m & ~(around == at).any(0) & (around >= 0).any(0) & (at != 6)
            mean = np.where((around >= 0).any(0), np.where(around >= 0, around, 0).sum(0) / np.maximum(1, (around >= 0).sum(0)), at)
            at = np.where(alone, np.round(mean).astype(int), at)
        if line:
            p = np.pad(m, 1)
            edge = (p[:-2, 1:-1] | p[2:, 1:-1] | p[1:-1, :-2] | p[1:-1, 2:]) & ~m
            self.img[edge, :3] = r[0]
            self.img[edge, 3] = 255
            self.line |= edge
        self.img[m, :3] = np.array(r, np.uint8)[at[m]]
        self.img[m, 3] = 255
        self.line &= ~m
        return self

    def dots(self, mat, tone, *at):
        r = R[mat] if isinstance(mat, str) else mat
        for x, y in at:
            x, y = (((v + 0.5 - W / 2) * FIT + W / 2) * N / W for v in (math.floor(x), math.floor(y)))
            if 0 <= x < N and 0 <= y < N and self.img[int(y), int(x), 3]:
                self.img[int(y), int(x)] = (*r[tone], 255)
        return self

    def glow(self, shape, mat):
        """Light round something: only where there is something to light."""
        return self.put(shape, mat, 0.25, line=False, soft=0.4)

    def image(self):
        # the outer line is a little lighter where the light falls on it
        img = self.img.astype(float)
        solid = self.img[..., 3] > 0
        p = np.pad(solid, 1)
        out = self.line & ~(p[:-2, 1:-1] & p[1:-1, :-2])
        img[out, :3] = np.minimum(255, img[out, :3] * 1.35 + 8)
        return Image.fromarray(img.astype(np.uint8))


def sprite(*names):
    def deco(f):
        for n in names:
            SPRITES[n] = (f, n)
        return f
    return deco


# ----- metals and powders

def metal_of(name):
    return {'alloy': 'alloy', 'copper': 'copper', 'gold': 'gold', 'iron': 'iron', 'steel': 'steel', 'wooden': 'wood'}[name.split('_')[0]]


@sprite('alloy_blend', 'copper_dust', 'gold_dust', 'iron_dust')
def pile(s, name):
    mat = metal_of(name)
    k = sum(name.encode()) % 7
    grain = np.array([[0.16 * (noise(x // 2, y // 2, k) - 0.5) for x in range(N)] for y in range(N)])
    s.put(join(ell(16, 26, 14, 4.6, 4), ell(9.5, 24, 7, 5, 4)), mat, -0.12, pattern=grain)
    s.put(join(ell(16.5, 22, 9.5, 7.5, 7), ell(20.5, 23.5, 7.5, 5.5, 5)), mat, -0.02, line=False, pattern=grain)
    s.put(poly([(16, 9), (20, 14), (25, 21), (7, 21), (12, 14)], 6, 0.5), mat, 0.05, line=False, pattern=grain)
    r = R[mat]
    for x, y in ((4, 28), (28, 27), (25, 16), (8, 17)):
        s.put(rect(x, y, x + 2, y + 1.6, 0.5), mat, 0.1)
    s.dots(mat, 6, (13, 13), (14, 13), (10, 21), (19, 18), (20, 18)).dots(mat, 1, (17, 24), (18, 24), (22, 26), (11, 26), (12, 26))
    if name == 'alloy_blend':
        s.dots('gold', 4, (9, 23), (10, 23), (9, 24), (18, 21), (19, 21), (23, 25), (24, 25), (14, 17), (14, 18), (15, 27), (16, 27))
        s.dots('copper', 4, (12, 20), (13, 20), (20, 24), (21, 23), (6, 26), (7, 26), (17, 15), (17, 16))


def spiral(cx, cy, r0, r1, turns, start=0.0, n=70):
    return [(cx + (r0 + (r1 - r0) * i / n) * math.cos(start + turns * 2 * math.pi * i / n),
             cy + (r0 + (r1 - r0) * i / n) * math.sin(start + turns * 2 * math.pi * i / n)) for i in range(n + 1)]


@sprite('alloy_spring', 'copper_spring', 'steel_spring', 'wooden_spring')
def spring(s, name):
    mat = metal_of(name)
    pts = spiral(16, 15.5, 1.6, 12.0, 2.55, 0.4)
    s.put(tube([(x + 1.2, y + 1.8) for x, y in pts], 1.35), mat, -0.34)  # its thickness, behind
    s.put(tube(pts, 1.45), mat, 0.04)
    ex, ey = pts[-1]
    s.put(ell(ex, ey, 2.4), mat, 0.05).dots(mat, 0, (ex, ey))
    s.put(ell(16, 15.5, 2.2), 'gold' if mat != 'gold' else 'steel', 0.1)


@sprite('alloy_drum', 'copper_drum', 'steel_drum', 'wooden_drum')
def drum(s, name):
    mat = metal_of(name)
    for i in range(5, -1, -1):  # the barrel, going back to the lower right
        s.put(ell(14 + i, 14 + i * 0.9, 11.8, 11.8, 1.5), 'dark' if i in (2, 3) else mat, -0.30 + 0.02 * (5 - i), line=i == 5)
    s.put(ell(14, 14, 12.4, 12.4, 1.4), mat, 0.02)
    s.put(ell(14, 14, 7.4, 7.4, 0.4), 'coal', 0.0, line=False)
    s.put(ring(14, 14, 5.2, w=2.0), 'steel' if mat != 'steel' else 'iron', 0.10, line=False)  # the spring coiled in it
    s.put(ell(14, 14, 2.6), 'gold', 0.05, line=False)
    s.dots('gold', 6, (13, 13))
    for a in (45, 225):
        x, y = 14 + 10 * math.cos(math.radians(a)), 14 + 10 * math.sin(math.radians(a))
        s.dots(mat, 1 if a == 45 else 6, (x, y))


@sprite('alloy_ingot', 'steel_ingot')
def ingot(s, name):
    mat = metal_of(name)
    s.put(poly([(2, 21), (7, 13.4), (19.4, 19.4), (17, 29.4)], 1.0), mat, -0.06)      # long side
    s.put(poly([(19.4, 19.4), (27, 11), (30, 17), (17, 29.4)], 1.0), mat, -0.34)      # end
    s.put(poly([(7, 13.4), (15.6, 5.6), (27, 11), (19.4, 19.4)], 1.6), mat, 0.16)     # top
    s.dots(mat, 6, (15, 7), (14, 8), (13, 9), (12, 10), (4, 20), (5, 18), (5, 19)).dots(mat, 5, (17, 9), (18, 9), (19, 10), (20, 10), (16, 9))


@sprite('alloy_plate', 'copper_plate', 'iron_plate', 'steel_plate')
def plate(s, name):
    mat = metal_of(name)
    s.put(poly([(2.5, 23), (22, 25.5), (22, 28.5), (2.5, 26)], 0.8), mat, -0.26)
    s.put(poly([(22, 25.5), (29.5, 6.5), (29.5, 9.5), (22, 28.5)], 0.8), mat, -0.38)
    band = np.where(np.abs(X + Y * 0.9 - 28) < 2.2, 0.20, 0) + np.where(np.abs(X + Y * 0.9 - 33) < 0.8, 0.18, 0)
    s.put(poly([(2.5, 23), (10, 4), (29.5, 6.5), (22, 25.5)], 1.2), mat, 0.02, pattern=band)
    for x, y in ((10, 7), (25, 9), (6, 20), (20, 22)):
        s.dots(mat, 1, (x, y), (x + 1, y), (x, y + 1)).dots(mat, 6, (x - 1, y - 1)).dots(mat, 2, (x + 1, y + 1))


@sprite('steel_gear', 'wooden_gear')
def gear(s, name):
    mat = metal_of(name)

    def teeth(dx, dy):
        parts = [ell(15.5 + dx, 15.5 + dy, 9.6, 9.6, 1.6)]
        for i in range(8):
            a = 22.5 + i * 45
            parts.append(poly(turn([(13 + dx, 2.4 + dy), (18 + dx, 2.4 + dy), (19 + dx, 8 + dy), (12 + dx, 8 + dy)], a, 15.5 + dx, 15.5 + dy), 1.2))
        return join(*parts)
    s.put(teeth(1.4, 1.8), mat, -0.36)
    s.put(teeth(0, 0), mat, 0.02)
    s.put(ring(15.5, 15.5, 6.6, w=1.6), mat, -0.20, line=False)
    s.put(ell(15.5, 15.5, 4.4, 4.4, 2), 'gold' if mat == 'steel' else 'steel', 0.05)
    s.put(ell(15.5, 15.5, 1.8, 1.8, 0.2), 'coal', -0.1)
    if mat == 'wood':
        s.dots(mat, 1, (9, 11), (10, 10), (11, 9), (21, 21), (20, 22), (8, 18), (9, 19)).dots(mat, 5, (10, 12), (11, 11))


# ----- keys, tools and weapons (the grip at the lower left, the head at the upper right)

def shaft(s, mat, x0, y0, x1, y1, r=1.3, bands=()):
    s.put(tube([(x0, y0), (x1, y1)], r), mat, 0.02)
    for t in bands:
        x, y = x0 + (x1 - x0) * t, y0 + (y1 - y0) * t
        dx, dy = (y1 - y0), -(x1 - x0)
        n = math.hypot(dx, dy)
        s.put(tube([(x - dx / n * 1.7, y - dy / n * 1.7), (x + dx / n * 1.7, y + dy / n * 1.7)], 0.9), mat, 0.12)


def bits(s, mat, x, y, *cuts):
    """The key's teeth, going down to the right from the shaft."""
    for d, l in cuts:
        ax, ay = x + d * 0.707, y - d * 0.707
        s.put(tube([(ax, ay), (ax + l * 0.707, ay + l * 0.707)], 1.15), mat, 0.0)


@sprite('archmage_key')
def archmage_key(s, name):
    bits(s, 'gold', 6, 26, (0, 5), (4.4, 4))
    shaft(s, 'gold', 5, 27, 18, 14, 1.4, (0.55, 0.9))
    s.put(ring(22, 10, 6, w=3), 'gold', 0.04)
    s.put(poly([(22, 4.6), (24, 8), (27.4, 10), (24, 12), (22, 15.4), (20, 12), (16.6, 10), (20, 8)], 1.4), 'cyan', 0.10)
    s.dots('cyan', 6, (21, 9), (22, 9), (21, 10))
    s.put(ell(26.6, 5.4, 1.5), 'violet', 0.2)


@sprite('astral_key')
def astral_key(s, name):
    bits(s, 'iron', 16, 28.5, (0, 0))
    for y, l in ((22, 5), (26, 6)):
        s.put(rect(16, y, 16 + l + 1, y + 2.2, 0.8), 'iron', 0.0)
    s.put(tube([(16, 14), (16, 29)], 1.5), 'iron', 0.02)
    s.put(rect(12.6, 15, 19.4, 17.2, 0.8), 'gold', 0.1)
    star = []
    for i in range(10):
        a, q = math.radians(-90 + i * 36), 10.2 if i % 2 == 0 else 4.4
        star.append((16 + q * math.cos(a), 10.6 + q * 0.95 * math.sin(a)))
    s.put(poly(star, 4, 0.8), 'alloy', 0.08)
    s.put(ell(16, 10.6, 2.2), 'lilac', 0.2)
    s.dots('lilac', 6, (15, 9), (16, 9), (15, 10), (15, 3))


@sprite('celestial_key')
def celestial_key(s, name):
    for side in (0, 1):
        for i, (l, dy) in enumerate(((11, -5), (9.4, -1.8), (7, 1.2))):
            pts = [(18, 9), (18 + l * 0.6, 8 + dy * 0.9), (18 + l, 6.2 + dy)]
            s.put(tube(pts if side else mirror(pts), 2.0 - 0.2 * i, 0.8), 'white', 0.10 - 0.08 * i)
    for y, l in ((22, 6), (26, 7)):
        s.put(rect(16, y, 16 + l, y + 2.4, 0.8), 'gold', 0.0)
    s.put(tube([(16, 14), (16, 29)], 1.7), 'gold', 0.03)
    s.put(ell(16, 9.5, 5.8, 5.8, 3), 'gold', 0.03)
    s.put(ell(16, 9.5, 2.9), 'cyan', 0.08)
    s.dots('cyan', 6, (15, 8), (14, 9), (15, 9))
    s.put(ring(16, 3.0, 3.6, 1.3, 1.1), 'gold', 0.25)


@sprite('portal_key')
def portal_key(s, name):
    for d in (0, 4.6):
        ax, ay = 7 + d * 0.707, 6.2 + d * 0.707
        s.put(tube([(ax, ay), (ax + 3.6, ay - 3.6)], 1.2), 'violet', 0.10)
    s.put(tube([(5, 4.4), (18, 17.4)], 1.7), 'violet', 0.08)
    s.dots('lilac', 5, (8, 7), (9, 8), (13, 12), (14, 13))
    s.put(poly([(16.4, 15), (29.6, 15), (29.6, 29.6), (16.4, 29.6)], 1.8), 'alloy', -0.02)
    s.put(rect(19.4, 18.2, 26.6, 26.6, 0.6, -0.8), 'blue', -0.1)
    s.put(tube(spiral(23, 22.4, 0.4, 3.4, 1.5), 0.75), 'cyan', 0.25, line=False)
    s.dots('lilac', 6, (17, 16), (18, 16), (17, 17), (28, 28))


@sprite('void_key')
def void_key(s, name):
    bits(s, 'black', 26, 27, (0, 0))
    for d in (0, 4.4):
        ax, ay = 25 - d * 0.707, 26 - d * 0.707
        s.put(tube([(ax, ay), (ax + 3.2, ay - 3.2)], 1.2), 'black', 0.05)
    s.put(tube([(13, 13.6), (26.4, 27)], 1.5), 'black', 0.05)
    s.dots('soul', 5, (15, 15), (16, 16), (20, 20), (21, 21), (24, 25))
    s.put(ring(9.5, 9.5, 6.4, w=2.6), 'black', 0.05)
    s.put(ell(9.5, 9.5, 4.4), 'teal', 0.05)
    s.put(ell(9.6, 9.6, 1.2, 3.2, 0.3), 'coal', -0.1, line=False)
    s.dots('soul', 6, (7, 7), (8, 6), (7, 8))
    for a in (200, 270, 340):
        x, y = 9.5 + 8.2 * math.cos(math.radians(a)), 9.5 + 8.2 * math.sin(math.radians(a))
        s.put(ell(x, y, 1.1), 'black', 0.2)


@sprite('builder_hammer')
def builder_hammer(s, name):
    s.put(tube([(4.5, 27.5), (18.5, 13.5)], 1.7), 'wood', 0.0)
    s.put(tube([(4.5, 27.5), (9.5, 22.5)], 2.1), 'leather', -0.02)
    s.dots('leather', 1, (5, 25), (6, 26), (7, 24), (8, 25), (8, 22), (9, 23))
    s.put(poly(turn([(8.5, 8), (23.5, 8), (23.5, 15.4), (8.5, 15.4)], 45, 16, 11.7), 1.8), 'steel', 0.02)
    s.put(poly(turn([(6.4, 7), (10, 7), (10, 16.4), (6.4, 16.4)], 45, 16, 11.7), 1.4), 'steel', 0.12)
    s.put(poly(turn([(22, 7), (25.6, 7), (25.6, 16.4), (22, 16.4)], 45, 16, 11.7), 1.4), 'steel', -0.05)
    s.put(poly(turn([(14, 7.4), (18, 7.4), (18, 16), (14, 16)], 45, 16, 11.7), 1.2), 'gold', 0.05)


@sprite('grappling_hook')
def grappling_hook(s, name):
    s.put(tube([(3.5, 28.5), (6, 24.5), (9.5, 24), (9, 20.4), (12, 19)], 1.0), 'linen', -0.05)
    s.dots('linen', 1, (4, 27), (6, 25), (9, 23), (10, 20))
    s.put(tube([(10.5, 21.5), (20.5, 11.5)], 1.7), 'black', 0.08)
    s.put(tube([(12.4, 19.6), (14, 18)], 2.3), 'gold', 0.02)
    for pts in ([(19, 11), (16.6, 6.5), (19.6, 2.8)], [(21, 13), (25.5, 15.4), (29.2, 12.4)], [(20.5, 11.5), (26, 6)]):
        s.put(tube(pts, 1.7, 0.8), 'steel', 0.05)
    s.put(ell(20.4, 11.6, 2.8), 'steel', 0.0)
    s.dots('steel', 6, (19, 10), (20, 10), (24, 7))


@sprite('otherside')
def shears(s, name):
    s.put(poly([(15, 18), (18.4, 13), (29.4, 1.8), (28.6, 7), (19, 19)], 1.6), 'white', 0.06)
    s.put(poly([(13.4, 16.6), (17, 11), (25, 2.2), (25.4, 5.6), (18, 16)], 1.4), 'lilac', 0.0)
    s.put(ring(7.6, 14.4, 4.4, w=2.6), 'alloy', 0.02)
    s.put(ring(15.4, 25, 4.4, w=2.6), 'violet', 0.16)
    s.put(tube([(11, 16.6), (16.6, 17.4)], 1.4), 'alloy', 0.05)
    s.put(tube([(16.2, 21), (17, 17)], 1.4), 'violet', 0.18)
    s.put(ell(16.4, 17, 1.7), 'gold', 0.1)


@sprite('ancient_sword')
def ancient_sword(s, name):
    s.put(tube([(4, 28), (9.6, 22.4)], 1.5), 'dark', 0.05)
    s.dots('gold', 4, (6, 25), (7, 26), (8, 23), (9, 24))
    s.put(ell(3.8, 28.2, 1.9), 'gold', 0.05)
    s.put(poly([(9.4, 20.4), (11.6, 22.6), (28.6, 6.4), (30, 2), (25.6, 3.4)], 1.9, 1.0), 'steel', 0.12)
    s.dots('cyan', 5, (14, 18), (15, 17), (18, 14), (19, 13), (22, 10), (23, 9)).dots('cyan', 6, (15, 18), (19, 14), (23, 10))
    s.put(tube([(6.6, 17.4), (9, 19), (13, 23), (14.6, 25.4)], 1.5), 'gold', 0.05)
    s.put(ell(10.8, 21.2, 1.8), 'cyan', 0.15)


def gun(s, body, plasma, barrel, grip, fat=0):
    s.put(poly([(8, 17), (13.4, 17), (12, 28), (5.4, 28)], 1.5), grip, 0.0)
    s.dots(grip, 1, (8, 21), (9, 21), (10, 21), (7, 24), (8, 24), (9, 24))
    s.put(tube(arc(15.6, 18.6, 3.2, 0, 180, 10), 0.8), body, 0.0)
    s.put(rect(17, 9.6 - fat, 17 + barrel, 13.6 + fat, 1.6), 'steel', 0.02)
    s.put(poly([(4.6, 8.4), (20, 8.4), (22.4, 11), (22.4, 16), (19, 18.4), (5.6, 18.4), (3.4, 14)], 1.8), body, 0.06)
    s.put(rect(8, 11, 19.4, 13.4, 0.8), plasma, 0.16)
    s.dots(plasma, 6, (9, 11), (10, 11), (11, 11))


@sprite('pulse_pistol')
def pulse_pistol(s, name):
    gun(s, 'steel', 'cyan', 10, 'black')
    s.put(ell(27.6, 11.6, 1.9, 2.6), 'cyan', 0.2)
    s.put(rect(9, 5.8, 12, 8.4, 0.8), 'black', 0.05)


@sprite('scatter_blaster')
def scatter_blaster(s, name):
    gun(s, 'black', 'orange', 8, 'wood', 1.4)
    s.put(poly([(23, 8), (29.6, 5.4), (29.6, 17.4), (23, 15)], 1.6), 'steel', 0.05)
    s.put(ell(28.8, 11.4, 1.5, 4.0, 0.4), 'orange', 0.1)


@sprite('plasma_rifle')
def plasma_rifle(s, name):
    s.put(poly([(1.6, 14), (8, 13), (8, 19), (5, 24), (1.6, 24)], 1.5), 'black', 0.05)
    s.put(poly([(11, 18), (15.4, 18), (14, 27), (9.4, 27)], 1.4), 'black', 0.0)
    s.put(poly([(6, 11), (20, 9.6), (24, 12), (24, 17), (20, 19.6), (7, 19.6)], 1.8), 'steel', 0.05)
    s.put(rect(22, 11.4, 30.4, 13, 0.8), 'black', 0.1)
    s.put(rect(22, 15, 30.4, 16.6, 0.8), 'black', 0.1)
    s.put(tube([(9, 14.4), (28.6, 14)], 1.25), 'pink', 0.14)
    s.put(rect(11, 5, 19, 8.2, 1.2), 'black', 0.05)
    s.put(ell(18.6, 6.6, 1.1, 1.5), 'pink', 0.2)
    s.dots('pink', 6, (11, 14), (12, 14), (13, 14), (20, 13), (21, 13))


# ----- garments

SETS = {'archmage': ('crimson', 'gold', 'leather'), 'bone_mail': ('bone', 'stone', 'leather'), 'padded': ('linen', 'leather', 'leather'),
        'spirit_weave': ('weave', 'soul', 'weave')}
KIND = {}


def weave(kind):
    if kind == 'bone_mail':  # rings
        return np.where((X.astype(int) + Y.astype(int) * 2) % 4 == 0, -0.20, 0) + np.where((X.astype(int) + Y.astype(int) * 2) % 4 == 1, 0.06, 0)
    if kind == 'padded':  # quilting
        return np.where((X + Y).astype(int) % 6 == 0, -0.20, 0) + np.where((X - Y).astype(int) % 6 == 0, -0.20, 0)
    if kind == 'spirit_weave':  # flowing folds
        return 0.13 * np.sin(X * 1.1 + np.sin(Y * 0.35) * 2.0)
    return 0.10 * np.sin(X * 0.9 + 1.0)


@sprite('archmage_robe', 'bone_mail_shirt', 'gambeson', 'spirit_weave_robe')
def shirt(s, name):
    kind = 'archmage' if name.startswith('arch') else 'bone_mail' if name.startswith('bone') else 'padded' if name == 'gambeson' else 'spirit_weave'
    main, trim, belt = SETS[kind]
    low = 29.5 if kind in ('archmage', 'spirit_weave') else 26.5
    flare = 2.5 if kind in ('archmage', 'spirit_weave') else 0
    for m in (0, 1):
        arm = [(10, 5), (4, 8), (1.8, 16.4), (6.6, 18), (10.5, 12)]
        s.put(poly(mirror(arm) if m else arm, 3, 0.7), main, -0.04, pattern=weave(kind))
        cuff = [(1.8, 15.2), (6.8, 16.8)]
        s.put(tube(mirror(cuff) if m else cuff, 1.0), trim, 0.05)
    s.put(poly([(9.4, 4), (22.6, 4), (23.4, 14), (23.4 + flare, low), (8.6 - flare, low), (8.6, 14)], 4, 0.55), main, 0.04, pattern=weave(kind))
    s.put(ell(16, 4.2, 4.4, 3.4, 0.3), 'coal', -0.12)
    s.put(tube(arc(16, 4.2, 4.8, 0, 180, 14, 3.9), 0.9), trim, 0.08)
    if kind == 'archmage':                                              # guards on the shoulders, the strap and its buckle, the sash, the belt
        s.put(rect(9.6, 15.6, 22.4, 18, 0.9), 'gold', -0.02)
        s.put(tube([(8.8, 17), (23.4, 9.6)], 1.7), 'dark', 0.06)
        s.put(rect(13, 10.6, 18.6, 15.6, 1.0), 'gold', 0.14)
        s.put(rect(15, 12.4, 16.8, 13.8, 0.4), 'dark', -0.1, line=False)
        s.put(rect(8.4, 20.4, 23.6, 22.6, 0.9), 'dark', 0.05)
        s.put(poly([(16, 18.6), (19.4, 21.8), (16, 25.4), (12.6, 21.8)], 1.4), 'gold', 0.14)
        s.put(rect(6.4, low - 1.8, 25.6, low, 0.8), trim, -0.02, line=False)
        for m in (0, 1):
            pad = [(10.4, 3.6), (4.4, 5.4), (2.2, 10.4), (9.2, 11.4)]
            s.put(poly(mirror(pad) if m else pad, 2.4, 0.7), 'crimson', 0.10)
            s.put(tube(mirror([(2.2, 10.4), (9.2, 11.6)]) if m else [(2.2, 10.4), (9.2, 11.6)], 1.0), 'gold', 0.1)
    elif kind == 'bone_mail':
        for y in (11, 15, 19):
            s.put(tube([(10.6, y), (15.4, y + 1.4)], 0.8), 'bone', 0.22)
            s.put(tube([(21.4, y), (16.6, y + 1.4)], 0.8), 'bone', 0.22)
        s.put(rect(8.8, 23, 23.2, 25.2, 0.9), belt, 0.05)
    elif kind == 'padded':
        s.put(rect(15.2, 8.4, 16.8, 26, 0.6), belt, 0.0)
        for y in (11, 15, 19, 23):
            s.put(ell(16, y, 1.2), 'gold', 0.1)
        s.put(rect(8.8, 20, 23.2, 22, 0.9), belt, 0.05)
    else:
        s.put(ell(16, 14, 2.6, 3.4), 'soul', 0.12)
        s.dots('soul', 6, (15, 12), (15, 13), (10, 25), (11, 25), (21, 27), (22, 22))
        s.put(tube([(16, 17.4), (13, 22), (15, 28)], 0.7), 'soul', 0.15, line=False)


@sprite('archmage_trousers', 'bone_mail_leggings', 'padded_trousers', 'spirit_weave_leggings')
def trousers(s, name):
    kind = 'archmage' if name.startswith('arch') else 'bone_mail' if name.startswith('bone') else 'padded' if name.startswith('padded') else 'spirit_weave'
    main, trim, belt = SETS[kind]
    main = 'maroon' if kind == 'archmage' else main
    s.put(poly([(7, 4), (25, 4), (26, 28), (18.4, 28), (16.8, 15), (15.2, 15), (13.6, 28), (6, 28)], 3.4, 0.6), main, 0.03, pattern=weave(kind))
    s.put(rect(6.6, 3, 25.4, 6.6, 1.2), belt if kind != 'archmage' else 'dark', 0.05)
    s.put(rect(14, 3, 18, 6.6, 0.8), 'gold' if kind != 'spirit_weave' else 'soul', 0.08)
    for m in (0, 1):
        knee = (10, 17)
        kx = W - knee[0] if m else knee[0]
        if kind == 'bone_mail':
            s.put(ell(kx, knee[1], 2.8, 2.6), 'bone', 0.10)
        elif kind == 'padded':
            s.put(ell(kx, knee[1], 2.8, 3.2), 'leather', 0.02)
        elif kind == 'spirit_weave':
            s.put(ell(kx, knee[1], 1.5, 2.2), 'soul', 0.15)
        else:
            s.put(rect(kx - 3.6, 9, kx + 3.6, 13, 1), 'gold', 0.02)
            s.put(ell(kx, 19, 2.6, 3.6), 'gold', 0.12)
        x0 = 18.6 if m else 6.2
        s.put(rect(x0, 25.6, x0 + 7.2, 28.2, 1), trim if kind != 'archmage' else 'dark', 0.03)
    if kind == 'archmage':                                              # the tabard
        s.put(poly([(13.4, 6.6), (18.6, 6.6), (18.6, 18), (16, 22), (13.4, 18)], 1.2), 'gold', 0.06)
        s.put(poly([(14.8, 7.4), (17.2, 7.4), (17.2, 17), (16, 19), (14.8, 17)], 0.8), 'crimson', 0.1, line=False)


@sprite('archmage_boots', 'bone_mail_boots', 'padded_boots', 'spirit_weave_shoes')
def boots(s, name):
    kind = 'archmage' if name.startswith('arch') else 'bone_mail' if name.startswith('bone') else 'padded' if name.startswith('padded') else 'spirit_weave'
    main, trim, belt = SETS[kind]
    main = 'dark' if kind == 'archmage' else main
    for x, y in ((15, -3), (2, 2)):
        s.put(poly([(x + 3, y + 6), (x + 10, y + 6), (x + 9.6, y + 16), (x + 13.6, y + 20), (x + 13.6, y + 24.4), (x + 2, y + 24.4), (x + 2.4, y + 16)], 2.8, 0.75), main, 0.02, pattern=weave(kind))
        s.put(rect(x + 1.6, y + 24, x + 14, y + 26.4, 0.8), 'coal' if kind != 'spirit_weave' else 'soul', 0.05)
        s.put(rect(x + 2, y + 5, x + 11, y + 8.4, 1.2), trim, 0.05)
        s.put(rect(x + 2.4, y + 15, x + 10.6, y + 17, 0.8), belt if kind != 'archmage' else 'leather', 0.05)
        s.put(ell(x + 7.6, y + 16, 1.4), 'gold' if kind != 'spirit_weave' else 'soul', 0.12)
        if kind == 'archmage':
            s.put(rect(x + 2.6, y + 19, x + 12, y + 20.6, 0.6), 'leather', 0.12, line=False)


@sprite('archmage_hat')
def archmage_hat(s, name):
    """The hood: a peak, straight sides opening down, its golden border round the dark."""
    s.put(poly([(16, 2), (24, 5.6), (29.6, 21), (24, 29), (8, 29), (2.4, 21), (8, 5.6)], 4, 0.6), 'crimson', 0.04, pattern=np.where((X.astype(int) // 5 + Y.astype(int) // 6) % 2 == 0, -0.08, 0.05))
    inner = poly([(16, 9), (20.6, 11), (24, 20.6), (20, 25), (12, 25), (8, 20.6), (11.4, 11)], 0.6, -0.4)
    s.put(cut(poly([(16, 5.6), (22.6, 8.4), (27, 21), (21.4, 28), (10.6, 28), (5, 21), (9.4, 8.4)], 1.2), inner), 'gold', 0.10)
    s.put(inner, 'coal', -0.16)
    for m in (0, 1):
        tab = [(8.6, 20.6), (13, 20.6), (13, 27.6), (8.6, 27.6)]
        s.put(poly(mirror(tab) if m else tab, 1.2), 'gold', 0.16)


@sprite('bone_mail_coif', 'padded_cap', 'spirit_weave_hood')
def coif(s, name):
    kind = 'bone_mail' if name.startswith('bone') else 'padded' if name.startswith('padded') else 'spirit_weave'
    main, trim, _ = SETS[kind]
    s.put(poly([(16, 3), (23, 5), (27, 11), (28, 25), (24, 29), (8, 29), (4, 25), (5, 11), (9, 5)], 5, 0.7), main, 0.04, pattern=weave(kind))
    face = poly([(16, 10), (20.6, 12), (22, 18), (20.6, 24), (16, 25.6), (11.4, 24), (10, 18), (11.4, 12)], 0.5, -0.5)
    s.put(face, 'coal', -0.14)
    s.put(cut(poly([(16, 8), (22, 10.4), (24, 18), (22, 25.4), (16, 27.6), (10, 25.4), (8, 18), (10, 10.4)], 1.0), face), trim, 0.06)
    if kind == 'spirit_weave':
        s.dots('soul', 6, (13, 17), (14, 17), (18, 17), (19, 17)).dots('soul', 4, (13, 18), (14, 18), (18, 18), (19, 18))
        s.put(ell(16, 7.4, 1.8), 'soul', 0.15)
    if kind == 'padded':
        s.put(tube([(12, 28), (12.6, 31)], 0.8), 'leather', 0.0)
        s.put(tube([(20, 28), (19.4, 31)], 0.8), 'leather', 0.0)


# ----- chips

def chip(s, board, pins='gold'):
    for i in range(5):
        p = 6 + i * 4.5
        for x0, y0, x1, y1 in ((p, 1.2, p + 2, 5), (p, 27, p + 2, 30.8), (1.2, p, 5, p + 2), (27, p, 30.8, p + 2)):
            s.put(rect(x0, y0, x1, y1, 0.7), pins, 0.02 if y0 < 20 else -0.12)
    s.put(rect(4.4, 4.4, 27.6, 27.6, 1.8), board, 0.0)
    r = R[board]
    for a, b in (((7, 7), (7, 12)), ((7, 12), (10, 12)), ((24, 7), (19, 7)), ((24, 24), (24, 19)), ((24, 19), (21, 19)), ((7, 24), (12, 24)), ((12, 24), (12, 21)), ((24, 10), (21, 10)), ((7, 20), (9, 20))):
        n = max(abs(a[0] - b[0]), abs(a[1] - b[1]))
        for i in range(n + 1):
            s.dots(board, 5, (a[0] + (b[0] - a[0]) * i / n, a[1] + (b[1] - a[1]) * i / n))
    for x, y in ((6, 6), (24, 6), (6, 24), (24, 24)):
        s.dots(pins, 5, (x, y), (x + 1, y), (x, y + 1)).dots(pins, 2, (x + 1, y + 1))


CHIPS = {'basic_processor': 'black', 'creative_chip': 'pink', 'economy_chip': 'teal', 'efficiency_chip': 'green', 'speed_chip': 'orange',
         'thermal_chip': 'blue', 'saf_processor': 'moss'}


@sprite(*CHIPS)
def chips(s, name):
    chip(s, CHIPS[name])
    if name == 'saf_processor':
        s.put(rect(9.4, 9.4, 22.6, 22.6, 1.2), 'emerald', 0.02)
        s.dots('emerald', 0, (13, 13), (13, 14), (19, 13), (19, 14), (12, 17), (13, 18), (14, 19), (15, 19), (16, 19), (17, 19), (18, 19), (19, 18), (20, 17))
        s.dots('emerald', 6, (10, 10), (11, 10), (10, 11))
        return
    s.put(rect(9.4, 9.4, 22.6, 22.6, 1.4), 'coal', 0.06)
    s.dots('coal', 6, (10, 10), (11, 10), (10, 11))
    if name == 'basic_processor':
        s.put(rect(12, 12, 20, 20, 1.2), 'blue', 0.05).dots('blue', 6, (13, 13), (14, 13), (13, 14))
    elif name == 'creative_chip':
        s.put(poly([(16, 10.6), (17.6, 14.4), (21.4, 16), (17.6, 17.6), (16, 21.4), (14.4, 17.6), (10.6, 16), (14.4, 14.4)], 1.2), 'lilac', 0.18)
    elif name == 'economy_chip':
        s.put(ell(16, 16, 4.6, 4.6, 1.5), 'gold', 0.05)
        s.dots('gold', 0, (16, 13), (15, 14), (16, 15), (17, 16), (16, 17), (15, 18), (16, 18), (17, 14))
    elif name == 'efficiency_chip':
        s.put(poly([(12, 20), (12, 15), (15, 12), (20.4, 11.4), (20, 17), (17, 20)], 2, 0.6), 'emerald', 0.08)
        s.dots('emerald', 1, (12, 20), (13, 19), (14, 18), (15, 17), (16, 16), (17, 15))
    elif name == 'speed_chip':
        for x in (11.4, 16):
            s.put(poly([(x, 11.6), (x + 2.4, 11.6), (x + 5.4, 16), (x + 2.4, 20.4), (x, 20.4), (x + 2.6, 16)], 0.8), 'gold', 0.12)
    else:
        s.put(poly([(16, 10.4), (19, 14), (20.6, 17.6), (18.6, 21), (13.4, 21), (11.4, 17.6), (13.4, 15.4), (14, 13)], 1.8), 'fire', 0.05)
        s.dots('fire', 6, (15, 18), (16, 18), (16, 17), (16, 19))


# ----- the rest, one by one

@sprite('drive_strap')
def drive_strap(s, name):
    s.put(tube([(16, 27.4), (29, 27.4)], 1.9), 'leather', 0.02)
    s.dots('gold', 5, (22, 27), (25, 27), (28, 27))
    s.put(ell(14.5, 16, 12.4, 12.4, 1.5), 'leather', -0.12)
    s.put(tube(spiral(14.5, 16, 1.4, 11.4, 3.6, 0.6, 120), 1.05), 'leather', 0.10, line=False)
    s.put(ell(14.5, 16, 1.7, 1.7, 0.3), 'coal', -0.1)
    s.put(rect(12, 4, 17, 8.6, 1), 'gold', 0.03).dots('gold', 0, (14, 6), (15, 6))


@sprite('low_voltage_wire')
def low_voltage_wire(s, name):
    s.put(tube([(22, 23), (26, 25), (27.4, 29.4)], 1.2), 'orange', 0.0)
    s.dots('copper', 6, (27, 30), (27, 29))
    s.put(rect(8.4, 7, 23.6, 25, 5, 0.9), 'orange', 0.0, pattern=np.where((Y + X * 0.2).astype(int) % 3 == 0, -0.22, 0.04))
    for y in (3, 24):
        s.put(ell(16, y + 2.6, 12, 3.2, 1.6), 'wood', -0.08)
        s.put(ell(16, y + 1.4, 12, 3.2, 1.0), 'wood', 0.10)
    s.put(ell(16, 4.4, 3.4, 1.2, 0.2), 'coal', -0.1)


@sprite('bat_wings')
def bat_wings(s, name):
    for m in (0, 1):
        f = mirror if m else (lambda p: p)
        s.put(poly(f([(15, 12), (10, 6), (4, 2.6), (1.4, 11), (1.4, 25), (5.4, 20.6), (8.6, 28.6), (11.4, 21.6), (15, 26)]), 2.4, 0.5), 'blood', 0.0)
        for end in ((2.6, 22), (8.6, 26), (14, 23.4)):
            s.put(tube(f([(4.8, 5.4), end]), 0.75, 0.5), 'blood', -0.42, line=False)
        s.put(tube(f([(15, 13.4), (10, 7), (4.4, 4)]), 1.4, 1.1), 'blood', 0.16)
        s.put(poly(f([(3, 5), (2.2, 1.4), (6, 3.4)]), 0.8), 'bone', 0.1)
    s.put(ell(16, 14, 3.2, 4.4), 'coal', 0.1)
    s.put(ell(16, 13.6, 1.9, 2.4), 'alloy', 0.12)


@sprite('red_bat_wing')
def red_bat_wing(s, name):
    s.put(poly([(4, 4), (15, 5), (28.6, 13), (30.4, 29), (24.4, 24), (20.4, 30.4), (16.6, 22.4), (10.6, 26.4), (10.4, 17), (3.6, 15)], 2.4, 0.5), 'blood', 0.0)
    for end in ((28.4, 25.4), (20.2, 27.4), (11.6, 23)):
        s.put(tube([(6, 6), end], 0.8, 0.5), 'blood', -0.42, line=False)
    s.put(tube([(4, 13), (5.2, 6), (15, 6.4), (28, 13.6)], 1.5, 0.9), 'blood', 0.16)
    s.put(poly([(3.6, 7), (2.4, 1.8), (8, 4)], 0.8), 'bone', 0.1)


@sprite('butterfly_body')
def butterfly_body(s, name):
    for m in (0, 1):
        f = mirror if m else (lambda p: p)
        s.put(tube(f([(14.6, 7), (12, 3.6), (8.6, 1.8)]), 0.6), 'dark', 0.1)
        s.put(ell(*f([(8.4, 2)])[0], 1.2), 'cyan', 0.15)
        for y0, x1, y1 in ((12, 6, 9), (15.4, 5, 16.4), (18.6, 6.6, 23)):
            s.put(tube(f([(13.6, y0), (9.4, (y0 + y1) / 2 - 1.4), (x1, y1)]), 0.65), 'dark', 0.1)
    s.put(ell(16, 23, 3.4, 7), 'copper', -0.04, pattern=np.where(Y.astype(int) % 4 == 1, -0.20, 0))
    s.put(ell(16, 14, 4.2, 4.6), 'copper', 0.04)
    s.put(ell(16, 7.8, 3.4, 3.2), 'copper', 0.08)
    s.put(ell(13.8, 7.6, 1.3, 1.6), 'cyan', 0.1)
    s.put(ell(18.2, 7.6, 1.3, 1.6), 'cyan', 0.1)


@sprite('fairy', 'fairy_dark')
def fairy(s, name):
    wing, body, crown = ('white', 'lilac', 'gold') if name == 'fairy' else ('violet', 'alloy', 'pink')
    for m in (0, 1):
        f = mirror if m else (lambda p: p)
        s.put(poly(f([(14, 16), (12, 7), (6, 2), (1.8, 4), (2.6, 11), (8, 16)]), 2.4, 0.6), wing, 0.06)
        s.put(poly(f([(14, 18), (7, 18), (3, 23), (4, 29), (9, 28), (13.6, 23)]), 2.4, 0.6), wing, -0.02)
        s.put(tube(f([(13, 15), (7, 8.4), (4.6, 5)]), 0.6), 'cyan' if name == 'fairy' else 'pink', 0.16, line=False)
        s.put(tube(f([(12.6, 19.6), (8, 23), (6.4, 26.4)]), 0.6), 'cyan' if name == 'fairy' else 'pink', 0.12, line=False)
    s.put(ell(16, 17, 5.8), body, 0.02)
    s.put(ell(16, 17, 3.2, 3.2, 1), 'pink' if name == 'fairy' else 'violet', 0.24, line=False)
    s.dots(body, 6, (13, 14), (14, 13), (13, 15), (14, 14))
    s.put(poly([(12.6, 11), (12, 6.6), (14.4, 8.4), (16, 5), (17.6, 8.4), (20, 6.6), (19.4, 11)], 1), crown, 0.10)


@sprite('fairy_crystal')
def fairy_crystal(s, name):
    s.put(poly([(8, 20), (5.4, 24), (8.4, 29), (11.4, 27), (11.4, 22)], 1.4), 'lilac', -0.02)
    s.put(poly([(24, 17), (27, 21), (24.4, 28), (20.4, 27), (20, 20)], 1.4), 'lilac', -0.06)
    s.put(poly([(16, 2), (22.4, 9.4), (21.4, 23), (16, 30), (10.6, 23), (9.6, 9.4)], 1.0), 'blue', 0.02)
    s.put(poly([(16, 2), (9.6, 9.4), (14, 12.4)], 0.6), 'lilac', 0.22, line=False)
    s.put(poly([(9.6, 9.4), (14, 12.4), (13.6, 24), (16, 30), (10.6, 23)], 0.6), 'alloy', 0.10, line=False)
    s.put(poly([(16, 2), (22.4, 9.4), (14, 12.4)], 0.6), 'cyan', 0.10, line=False)
    s.dots('lilac', 6, (12, 10), (12, 11), (12, 12), (13, 7), (14, 6), (18, 15), (18, 16), (19, 14))


@sprite('vesperite')
def vesperite(s, name):
    """A bar of it: as the other metals' bars, with the ore's cyan thread along the top."""
    s.put(poly([(2, 21), (7, 13.4), (19.4, 19.4), (17, 29.4)], 1.0), 'vesper', -0.06)      # long side
    s.put(poly([(19.4, 19.4), (27, 11), (30, 17), (17, 29.4)], 1.0), 'vesper', -0.32)      # end
    s.put(poly([(7, 13.4), (15.6, 5.6), (27, 11), (19.4, 19.4)], 1.6), 'vesper', 0.18)     # top
    s.dots('vesper', 6, (15, 7), (14, 8), (13, 9), (12, 10), (4, 20), (5, 18)).dots('vesper', 5, (17, 9), (18, 9), (16, 9))
    s.dots('cyan', 5, (17, 13), (19, 14), (15, 12)).dots('cyan', 6, (21, 13)).dots('cyan', 3, (9, 21), (11, 23))


@sprite('raw_vesperite')
def raw_vesperite(s, name):
    """A lump as it comes out of the rock: three rough faces, a cyan vein across them."""
    s.put(poly([(4, 14), (5, 20), (9, 27), (13, 28), (22, 28), (27, 22), (28, 12), (23, 5), (13, 5), (8, 8)], 1.2), 'vesper', -0.10)
    s.put(poly([(8, 8), (13, 5), (23, 5), (21, 12), (12, 14)], 1.0), 'vesper', 0.18, line=False)
    s.put(poly([(4, 14), (8, 8), (12, 14), (13, 22), (9, 27), (5, 20)], 1.0), 'vesper', 0.04, line=False)
    s.put(poly([(21, 12), (28, 12), (27, 22), (22, 28), (18, 20)], 1.0), 'vesper', -0.30, line=False)
    s.dots('vesper', 6, (13, 7), (15, 6), (11, 9), (8, 14)).dots('vesper', 1, (12, 16), (14, 15), (18, 21), (19, 23), (13, 20))
    s.dots('cyan', 5, (16, 17), (18, 15), (15, 19), (15, 21)).dots('cyan', 6, (20, 14))


@sprite('colossal_heart')
def colossal_heart(s, name):
    heart = join(ell(9.8, 11.4, 7.6, 7.4, 5), ell(22.2, 11.4, 7.6, 7.4, 5), poly([(2.8, 14), (16, 7), (29.2, 14), (24, 22), (16, 30), (8, 22)], 5, 0.8))
    s.put(heart, 'ice', 0.0)
    s.put(poly([(16, 9), (18.6, 12.6), (23, 11.6), (21.4, 16), (23.4, 20), (18.8, 20.4), (16, 25), (13.4, 20.4), (8.6, 20.4), (10.8, 16), (9, 11.6), (13.4, 12.6)], 2), 'fire', 0.02)
    s.put(ell(16, 16.4, 2.6), 'gold', 0.18)
    s.dots('ice', 6, (6, 8), (7, 7), (8, 6), (9, 6), (6, 9), (5, 10)).dots('ice', 1, (25, 20), (24, 21), (23, 22), (26, 17), (27, 16))
    s.dots('ice', 6, (24, 7), (25, 8))


@sprite('divine_seal')
def divine_seal(s, name):
    s.put(poly([(9, 5), (23, 5), (23, 28), (20, 26), (16, 29.6), (12, 26), (9, 28)], 1.2), 'bone', 0.0)
    s.put(rect(7, 2, 25, 6.4, 1.8, 0.9), 'blood', 0.05)
    s.put(ell(7, 4.2, 1.6, 2.6), 'gold', 0.05)
    s.put(ell(25, 4.2, 1.6, 2.6), 'gold', 0.05)
    s.put(ring(16, 13.6, 4.6, w=1.4), 'violet', 0.05, line=False)
    s.put(ell(16, 13.6, 2.4), 'alloy', 0.10)
    s.put(tube([(16, 8), (16, 24)], 0.7), 'violet', 0.05, line=False)
    s.put(tube([(12.4, 20.4), (19.6, 20.4)], 0.7), 'violet', 0.05, line=False)
    s.put(tube([(13.4, 23.4), (18.6, 23.4)], 0.6), 'violet', 0.05, line=False)
    s.dots('cyan', 6, (15, 12), (15, 13))


@sprite('druid_necklace')
def druid_necklace(s, name):
    pts = [(16, 21.4), (8, 17), (3.4, 10.4), (5, 4.6), (10.4, 3), (16, 7.4), (21.6, 3), (27, 4.6), (28.6, 10.4), (24, 17), (16, 21.4)]
    s.put(tube(pts, 0.8), 'gold', 0.0)
    for (ax, ay), (bx, by) in zip(pts, pts[1:]):
        s.dots('gold', 6, ((ax + bx) / 2, (ay + by) / 2)).dots('gold', 1, (bx, by))
    for m in (0, 1):
        f = mirror if m else (lambda p: p)
        s.put(poly(f([(12, 22), (8, 20.6), (5.4, 23.4), (9, 25.6)]), 1), 'moss', 0.05)
    s.put(poly([(16, 17.6), (21, 21), (20.4, 27), (16, 30.4), (11.6, 27), (11, 21)], 1.2), 'gold', 0.02)
    s.put(poly([(16, 19.6), (19.4, 22), (18.8, 26.4), (16, 28.4), (13.2, 26.4), (12.6, 22)], 2), 'emerald', 0.06)
    s.dots('emerald', 6, (14, 22), (15, 21), (14, 23))


@sprite('dune_core')
def dune_core(s, name):
    for i in range(8):
        a = i * 45 + 22.5
        s.put(poly(turn([(14, 5), (16, 0.8), (18, 5)], a), 0.9), 'gold', 0.0)
    s.put(ell(16, 16, 11.4, 11.4, 2.4), 'gold', 0.0)
    s.put(ring(16, 16, 8.8, w=1.0), 'gold', -0.32, line=False)
    for i in range(8):
        a = math.radians(i * 45)
        s.dots('red' if i % 2 else 'blue', 4, (16 + 9.6 * math.cos(a), 16 + 9.6 * math.sin(a)))
    s.put(ell(16, 16, 6.6), 'cyan', 0.02)
    s.put(ell(16, 16, 3.4, 3.4, 1.4), 'cyan', 0.22, line=False)
    s.dots('cyan', 6, (13, 12), (14, 12), (12, 13), (13, 13), (12, 14))


@sprite('energy_cell')
def energy_cell(s, name):
    s.put(rect(12, 1.6, 20, 5.6, 1.4), 'gold', 0.03)
    s.put(rect(9, 7, 23, 26, 4, 0.8), 'cyan', 0.04)
    s.put(poly([(17.4, 8.6), (12, 17.4), (15.4, 17.4), (14, 24.6), (20, 14.8), (16.6, 14.8)], 0.8), 'white', 0.26, line=False)
    s.put(rect(7, 4.4, 25, 9, 2.0), 'steel', 0.02)
    s.put(rect(7, 24, 25, 29, 2.0), 'steel', -0.04)
    for x in (8.4, 22):
        s.put(rect(x, 8.6, x + 1.6, 24.4, 0.6), 'steel', 0.0)
    s.dots('cyan', 6, (11, 11), (11, 12), (11, 13), (11, 14))


def goggles(s, rim, lens, strap, wild):
    s.put(tube([(2, 13), (8, 12)], 1.9), strap, 0.0)
    s.put(tube([(24, 12), (30, 13)], 1.9), strap, -0.05)
    s.put(tube(arc(16, 16, 2.8, 200, 340, 8), 1.2), rim, 0.05)
    for cx in (9.4, 22.6):
        s.put(ell(cx, 16, 7, 7, 2.2), rim, 0.02)
        s.put(ell(cx, 16, 4.7), lens, 0.04, line=False)
        s.dots(lens, 6, (cx - 2.4, 13), (cx + 2, 18))


@sprite('ethereal_goggles')
def ethereal_goggles(s, name):
    goggles(s, 'gold', 'soul', 'leather', False)


@sprite('cyber_optics')
def cyber_optics(s, name):
    goggles(s, 'steel', 'gold', 'black', True)
    for cx in (9.4, 22.6):
        s.dots('red', 4, (cx, 16), (cx, 18)).dots('red', 5, (cx - 2, 16))


@sprite('scanner_eye')
def scanner_eye(s, name):
    s.put(tube([(16, 24), (17, 28), (22, 30)], 0.9), 'red', 0.0)
    s.put(tube([(13, 24), (11, 28.6)], 0.9), 'blue', 0.0)
    s.put(ell(16, 14, 12.4, 12), 'white', 0.02)
    s.put(ring(16, 14, 10.4, 10, 1.0), 'steel', -0.2, line=False)
    s.put(ell(16, 14, 7.6, 7.6, 1.6), 'black', 0.05)
    s.put(ell(16, 14, 5.6), 'cyan', 0.03)
    s.put(ell(16, 14, 2.2, 2.2, 0.4), 'coal', -0.05, line=False)
    s.dots('cyan', 6, (13, 11), (14, 11), (13, 12)).dots('red', 5, (16, 14), (15, 14))
    for a in (0, 90, 180, 270):
        s.dots('cyan', 6, (15.5 + 7 * math.cos(math.radians(a)), 13.5 + 7 * math.sin(math.radians(a))))


@sprite('rebirth_core')
def rebirth_core(s, name):
    for i in range(6):
        s.put(poly(turn([(13.4, 4.4), (14.2, 1.4), (17.8, 1.4), (18.6, 4.4)], i * 60), 1), 'black', 0.06)
    s.put(ell(16, 16, 12, 12, 3), 'steel', 0.0)
    s.put(ell(16, 16, 8.8, 8.8, 0.5), 'coal', -0.05)
    s.put(join(ell(13.2, 14, 3.5, 3.4), ell(18.8, 14, 3.5, 3.4), poly([(9.9, 15), (16, 12), (22.1, 15), (16, 22.6)], 3, 0.8)), 'pink', 0.06)
    s.dots('pink', 6, (12, 12), (11, 13), (12, 13))
    for a in (30, 150, 270):
        s.dots('cyan', 6, (15.5 + 10.2 * math.cos(math.radians(a)), 15.5 + 10.2 * math.sin(math.radians(a))))


@sprite('neural_accelerator')
def neural_accelerator(s, name):
    for i in range(6):
        y = 4 + i * 4.8
        w = 8.6 - abs(i - 2.2) * 0.8
        for m in (0, 1):
            f = mirror if m else (lambda p: p)
            s.put(tube(f([(14, y), (16 - w, y + 1.6), (15 - w, y + 3.4)]), 1.1, 0.7), 'steel', 0.0)
        s.put(rect(11.6, y - 2, 20.4, y + 1.8, 1.4), 'steel', 0.06)
    s.put(tube([(16, 2), (16, 30)], 1.4), 'emerald', 0.10)
    s.dots('emerald', 6, *[(15, y) for y in (3, 4, 9, 10, 15, 16, 21, 22, 27)])


@sprite('hydraulic_arms')
def hydraulic_arms(s, name):
    s.put(tube([(5, 28), (13, 17)], 3.4, 3.0), 'steel', 0.0)
    s.put(tube([(9.4, 28.4), (16.6, 18.6)], 1.0), 'cyan', 0.1)
    s.put(tube([(13.4, 16.4), (22, 8.6)], 2.8, 2.4), 'black', 0.08)
    s.put(tube([(16.8, 17.6), (23, 11.4)], 0.9), 'red', 0.05)
    s.put(ell(13.4, 16.6, 3.7), 'gold', 0.02).dots('gold', 0, (13, 16), (12, 17))
    for pts in ([(23, 7), (22, 3.4), (25, 1.8)], [(24, 8), (28, 5.4), (29.4, 2.6)], [(24, 9.6), (28.4, 10.4), (30, 8.4)]):
        s.put(tube(pts, 1.4, 0.9), 'steel', 0.08)
    s.put(ell(23, 8.4, 2.8), 'steel', 0.03)


@sprite('reinforced_tendons')
def reinforced_tendons(s, name):
    for i, x in enumerate((10.4, 16, 21.6)):
        s.put(tube([(x, 5), (x, 27)], 2.5), 'red', 0.04, pattern=np.where((Y - X * 0.8 + 40).astype(int) % 5 == 0, -0.26, 0) + np.where((Y - X * 0.8 + 40).astype(int) % 5 == 1, 0.14, 0))
    s.put(rect(6, 14.4, 26, 17.8, 1.2), 'steel', 0.05)
    for y in (4, 28):
        s.put(rect(5, y - 2.4, 27, y + 2.2, 1.6), 'gold', 0.02)
        s.dots('gold', 0, (8, y), (23, y)).dots('gold', 6, (7, y - 2), (8, y - 2), (9, y - 2))


@sprite('subdermal_plating')
def subdermal_plating(s, name):
    for i, (x, y) in enumerate(((16, 5.6), (9, 10), (23, 10), (16, 14.4), (9, 18.8), (23, 18.8), (16, 23.4))):
        hexa = [(x + 5.2 * math.cos(math.radians(a)), y + 4.6 * math.sin(math.radians(a))) for a in (30, 90, 150, 210, 270, 330)]
        s.put(poly(hexa, 1.4), 'steel', 0.03 - 0.02 * (y > 15))
        inner = [(x + 2.6 * math.cos(math.radians(a)), y + 2.3 * math.sin(math.radians(a))) for a in (30, 90, 150, 210, 270, 330)]
        s.put(poly(inner, 1), 'cyan' if i in (0, 3, 6) else 'black', 0.10, line=False)
    s.dots('steel', 6, (12, 4), (13, 3), (5, 9), (6, 8))


@sprite('glass_door')
def glass_door(s, name):
    s.put(poly([(8, 3), (22, 1.4), (22, 30.4), (8, 28.6)], 1.2), 'steel', 0.02)
    s.put(poly([(22, 1.4), (24.6, 2.6), (24.6, 29.6), (22, 30.4)], 0.8), 'steel', -0.28)
    glare = np.where(np.abs(X * 1.3 + Y - 30) < 2.4, 0.26, 0) + np.where(np.abs(X * 1.3 + Y - 36) < 0.9, 0.22, 0)
    s.put(poly([(10, 5), (20, 3.8), (20, 28), (10, 26.6)], 0.4), 'glass', 0.0, pattern=glare)
    s.put(tube([(18.4, 13), (18.4, 19)], 0.8), 'iron', 0.1)


@sprite('heater_1', 'heater_2', 'heater_3')
def heater(s, name):
    mat = {'1': 'copper', '2': 'fire', '3': 'cyan'}[name[-1]]
    s.put(tube([(5, 25), (5, 4), (27, 4), (27, 25)], 1.3), 'black', 0.08)
    pts = [(9, 24), (9, 20), (23, 20), (23, 15.6), (9, 15.6), (9, 11.2), (23, 11.2), (23, 7), (12, 7)]
    s.put(tube([(x + 0.6, y + 0.8) for x, y in pts], 1.4), mat, -0.32)
    s.put(tube(pts, 1.4), mat, 0.06)
    for x, y in ((13, 6), (18, 6), (13, 10), (19, 10), (12, 15), (17, 15), (13, 19), (20, 19)):
        s.dots(mat, 6, (x, y), (x + 1, y))
    s.put(rect(2.6, 24, 29.4, 29, 1.6), 'stone', 0.04)
    for x in (6, 24):
        s.put(rect(x, 28.6, x + 3, 30.6, 0.6), 'black', 0.0)
    s.put(ell(24, 26.4, 1.2), mat, 0.15)


@sprite('holo_projector')
def holo_projector(s, name):
    beam = poly([(9, 24), (23, 24), (26, 4), (6, 4)], 9, 0.1)
    s.put(beam, 'blue', -0.22, line=False, pattern=np.where(Y.astype(int) % 3 == 0, 0.10, 0))
    s.put(ell(16, 8.6, 3.4, 3.8), 'cyan', 0.10, line=False)
    s.put(poly([(10, 21), (11.4, 14.4), (14, 12.8), (18, 12.8), (20.6, 14.4), (22, 21)], 2), 'cyan', 0.05, line=False)
    s.dots('cyan', 1, (14, 8), (15, 8), (17, 8), (18, 8)).dots('cyan', 6, (14, 6), (13, 7), (12, 15))
    s.put(ell(16, 26, 13, 4.4, 2), 'black', 0.0)
    s.put(ell(16, 24.8, 10, 2.8, 0.8), 'steel', 0.04)
    s.put(ell(16, 24.6, 6.4, 1.6, 0.4), 'cyan', 0.24)


@sprite('ice_ball')
def ice_ball(s, name):
    s.put(ell(16, 16, 12), 'ice', 0.0)
    s.put(poly([(7, 13), (12, 6.4), (18, 8), (15, 14.4)], 1), 'ice', 0.14, line=False)
    s.put(poly([(18, 8), (25, 12), (22, 18), (15, 14.4)], 1), 'ice', -0.04, line=False)
    s.put(poly([(15, 14.4), (22, 18), (18, 25), (10, 21)], 1), 'ice', -0.12, line=False)
    s.dots('white', 6, (9, 9), (10, 8), (11, 8), (10, 9), (9, 10), (12, 12), (20, 13), (21, 13), (13, 19), (24, 20), (17, 22))
    s.dots('ice', 1, (15, 15), (16, 16), (17, 17), (18, 18))


@sprite('lab_keycard')
def lab_keycard(s, name):
    f = lambda p: turn(p, -14)
    s.put(poly(f([(3, 8), (29, 8), (29, 25), (3, 25)]), 1.4), 'white', 0.02)
    s.put(within(poly(f([(3, 8), (29, 8), (29, 12.6), (3, 12.6)]), 0.6), poly(f([(3.6, 8.6), (28.4, 8.6), (28.4, 24), (3.6, 24)]))), 'blue', 0.02, line=False)
    s.put(poly(f([(6, 14.4), (12, 14.4), (12, 21.4), (6, 21.4)]), 1), 'gold', 0.05)
    for y, x1 in ((16, 26), (19, 23), (22, 25)):
        s.put(tube(f([(15, y), (x1, y)]), 0.7), 'red' if y == 16 else 'steel', 0.0, line=False)
    s.put(ell(*f([(16, 6.4)])[0], 1.6), 'steel', 0.05)


@sprite('magic_book')
def magic_book(s, name):
    s.put(poly([(4, 17), (17, 28), (17, 31), (4, 21)], 0.8), 'blood', -0.18)
    s.put(poly([(17, 27), (29, 14), (29, 17.4), (17, 31)], 0.8), 'bone', -0.02, pattern=np.where((X + Y).astype(int) % 2 == 0, -0.12, 0))
    s.put(poly([(4, 17), (15.4, 4), (29, 14), (17, 28)], 1.6), 'blood', 0.05)
    s.put(poly([(8, 16.8), (15.6, 8), (25, 14.6), (17, 24)], 0.6), 'violet', -0.02)
    s.put(ring(16.4, 15.8, 4.6, 4.6, 1.2), 'cyan', 0.05, line=False)
    s.put(poly([(16.4, 11.4), (17.6, 14.8), (20.6, 15.8), (17.6, 17), (16.4, 20.4), (15.2, 17), (12.2, 15.8), (15.2, 14.8)], 1), 'cyan', 0.24, line=False)
    for x, y in ((15.4, 5.6), (5.8, 17), (27, 14.2), (17, 26.2)):
        s.put(ell(x, y, 1.9), 'gold', 0.05)
    s.dots('blood', 6, (10, 11), (11, 10), (12, 9))


@sprite('mystic_sap')
def mystic_sap(s, name):
    s.put(rect(12.6, 6, 19.4, 13, 1.6), 'glass', 0.0)
    s.put(ell(16, 20.4, 10.6, 9.6), 'glass', 0.0)
    s.put(within(ell(16, 20.6, 8.8, 7.8, 5), rect(5, 16.4, 27, 30, 0.2)), 'alloy', 0.02)
    s.put(ell(16, 16.6, 8.0, 1.5, 0.3), 'lilac', 0.12, line=False)
    s.put(ell(12.6, 21.6, 1.9), 'cyan', 0.12, line=False)
    s.put(ell(19.4, 23.4, 2.3), 'pink', 0.08, line=False)
    s.put(ell(20.6, 19, 1.2), 'cyan', 0.18, line=False)
    s.put(rect(11.4, 5, 20.6, 7.6, 1), 'glass', 0.10)
    s.put(rect(13, 1.4, 19, 5.8, 1.4), 'wood', 0.03)
    s.dots('white', 6, (8, 16), (8, 17), (8, 18), (9, 15), (9, 14), (14, 8), (14, 9), (14, 10))


@sprite('power_bribe')
def power_bribe(s, name):
    s.put(ell(17.4, 17.6, 12.4, 12.4, 1.5), 'gold', -0.34)
    s.put(ell(15.6, 15.4, 12.6, 12.6, 1.8), 'gold', 0.02)
    s.put(ring(15.6, 15.4, 9.8, w=1.2), 'gold', -0.30, line=False)
    s.put(poly([(9.4, 20.4), (8.6, 11), (12.4, 14.6), (15.6, 8.4), (18.8, 14.6), (22.6, 11), (21.8, 20.4)], 1.4), 'gold', 0.14)
    s.put(ell(15.6, 17.6, 1.8), 'alloy', 0.12)
    s.dots('gold', 6, (6, 10), (7, 9), (8, 8), (9, 7), (8, 10), (15, 8), (22, 10))


@sprite('scrap')
def scrap(s, name):
    s.put(poly([(4, 24), (10, 18), (15, 21), (13, 28), (6, 29)], 1.4), 'copper', -0.05)
    s.put(tube([(9, 27), (25, 7)], 1.7), 'steel', 0.0)
    s.put(tube([(6, 9), (24, 25)], 1.5), 'black', 0.10)
    s.put(poly([(18, 19), (26, 18), (29, 24), (24, 29), (17, 27)], 1.6), 'steel', 0.02)
    s.put(ell(23, 23.6, 1.9, 1.9, 0.3), 'coal', 0.0)
    s.put(poly([(3, 6), (9, 3), (12, 7), (8, 12), (3, 11)], 1.4), 'steel', 0.04)
    s.put(poly([(20, 4), (26, 2.6), (29, 7), (25, 10.4), (20.4, 9)], 1.4), 'copper', 0.02)
    s.put(ell(15.6, 15.6, 3.4), 'iron', 0.02)
    s.dots('iron', 0, (14, 16), (15, 16), (16, 16), (17, 16)).dots('copper', 1, (22, 6), (23, 7), (8, 23), (9, 24))


@sprite('solid_soul')
def solid_soul(s, name):
    s.put(poly([(3.4, 10), (16, 15.4), (16, 30), (3.4, 24)], 1.4), 'soul', -0.06)
    s.put(poly([(16, 15.4), (28.6, 10), (28.6, 24), (16, 30)], 1.4), 'soul', -0.30)
    s.put(poly([(3.4, 10), (16, 3), (28.6, 10), (16, 15.4)], 1.2), 'soul', 0.26)
    s.dots('soul', 0, (7, 17), (7, 18), (12, 19), (12, 20), (9, 23), (10, 23)).dots('soul', 6, (14, 5), (15, 5), (13, 6), (12, 6), (5, 12), (5, 13))
    s.put(tube([(20, 25), (22, 20), (20.4, 17.6), (24.6, 14.6)], 0.7), 'soul', 0.12, line=False)


@sprite('soul')
def soul(s, name):
    s.put(poly([(17, 1.8), (20, 6), (25, 11), (26, 18), (22.4, 24), (18, 26.4), (20.4, 30.4), (14.4, 28.6), (11, 25), (6.6, 20.4), (6, 13), (10, 8), (14.6, 6)], 5, 0.7), 'soul', 0.04)
    s.put(ell(16, 15.6, 6.4, 7, 2), 'soul', 0.28, line=False)
    s.dots('soul', 0, (13, 14), (13, 15), (13, 16), (18, 14), (18, 15), (18, 16), (14, 15), (19, 15), (15, 19), (16, 19), (17, 19))
    s.put(ell(27.4, 5, 1.3), 'soul', 0.2)
    s.put(ell(4.4, 26, 1.2), 'soul', 0.15)


@sprite('tentacle_pack')
def tentacle_pack(s, name):
    for m in (0, 1):
        f = mirror if m else (lambda p: p)
        for pts in ([(10, 9), (6, 6), (5, 2.4), (1.8, 3)], [(9, 22), (4.6, 24), (4.4, 28.6), (1.8, 29.4)]):
            s.put(tube(f(pts), 1.9, 0.9), 'black', 0.12)
            x, y = f([pts[-1]])[0]
            s.put(ell(x, y, 1.5), 'gold', 0.1)
    s.put(poly([(8, 7), (24, 7), (26, 12), (26, 28), (6, 28), (6, 12)], 2.2), 'black', 0.02)
    s.put(poly([(7.4, 7), (24.6, 7), (25.4, 16), (16, 19), (6.6, 16)], 1.6), 'black', 0.12)
    s.put(rect(9, 21, 23, 26.4, 1.2), 'black', 0.10)
    s.put(ell(16, 17.4, 2.6), 'gold', 0.04).dots('cyan', 6, (15, 17), (16, 17), (15, 16)).dots('cyan', 4, (16, 18), (15, 18))
    s.put(tube(arc(16, 6.4, 3, 180, 360, 10), 0.9), 'leather', 0.05)


@sprite('training_dummy')
def training_dummy(s, name):
    s.put(rect(14, 20, 18, 29, 1.4), 'dark', 0.05)
    s.put(tube([(9, 29.4), (23, 29.4)], 1.4), 'dark', 0.05)
    s.put(tube([(3, 13.4), (29, 13.4)], 1.7), 'wood', 0.0)
    for x in (4, 25):
        s.put(rect(x, 10.6, x + 3, 16.4, 1.2), 'linen', 0.0)
    s.put(poly([(10, 11), (22, 11), (22.4, 23), (9.6, 23)], 2.4), 'sand', 0.0, pattern=np.where(X.astype(int) % 4 == 0, -0.14, 0))
    s.put(ell(16, 16.8, 4.4, 4.4, 0.8), 'red', 0.03)
    s.put(ell(16, 16.8, 2.8, 2.8, 0.4), 'white', 0.10, line=False)
    s.put(ell(16, 16.8, 1.3, 1.3, 0.3), 'red', 0.05, line=False)
    s.put(ell(16, 5.8, 4.4, 4.6), 'sand', 0.03)
    s.put(tube([(12.4, 10), (19.6, 10)], 1.0), 'leather', 0.0)
    s.dots('dark', 0, (13, 5), (14, 6), (14, 4), (13, 7), (17, 5), (18, 6), (18, 4), (17, 7), (15, 8), (16, 8))


@sprite('xray_monocle')
def xray_monocle(s, name):
    s.put(tube([(20, 10), (26, 6), (28, 2)], 0.8), 'gold', 0.0)
    s.dots('gold', 6, (23, 7), (27, 3), (26, 5))
    for i in range(6):
        s.put(ell(6 - i * 0.6, 22 + i * 1.5, 0.95), 'gold', 0.05)
    s.put(ell(15.4, 17, 10.4, 10.4, 3), 'black', 0.05)
    s.put(ring(15.4, 17, 8.6, w=1.1), 'gold', 0.10, line=False)
    s.put(ell(15.4, 17, 6.8), 'alloy', 0.02)
    s.put(ell(15.4, 17, 2.4, 2.4, 0.6), 'pink', 0.16, line=False)
    s.dots('alloy', 6, (11, 13), (12, 12), (13, 12), (11, 14), (12, 13))
    s.put(rect(22.6, 8.6, 26.6, 12, 1), 'gold', 0.03)


DOORS = {'arcane_door': 'violet', 'celestial_arcane_door': 'white', 'druid_arcane_door': 'moss', 'infernal_arcane_door': 'coal'}


@sprite(*DOORS)
def arcane_door(s, name):
    """The door itself, seen a little from the side: its face from the block's texture, its thickness, a line round it."""
    mat = DOORS[name]
    s.put(poly([(8, 2.4), (21.6, 1), (21.6, 31), (8, 29.4)], 0.6), mat, 0.0)
    s.put(poly([(21.6, 1), (24.8, 2.8), (24.8, 29.6), (21.6, 31)], 0.8), mat, -0.24)
    face = Image.new('RGB', (32, 64))
    for k, half in enumerate(('top', 'bottom')):
        face.paste(Image.open(os.path.join(TEX, 'block', '%s_%s.png' % (name, half))).convert('RGB'), (0, 32 * k))
    face = np.asarray(face).astype(float)
    for i in range(5, 10):
        for y in range(1, 15):
            u, v = (i - 5) / 5 * 32, (y - 1) / 14 * 64
            part = face[int(v):int(v + 4.6), int(u):int(u + 6.4)].reshape(-1, 3)
            color = part[np.argsort(part.sum(1))[int(len(part) * (0.72 if (i + y) % 3 else 0.4))]]  # (one of its own colours, not a mean)
            s.img[y, i] = (*np.clip(color * (1.15 if i == 5 else 1.0), 0, 255).astype(int), 255)


# ----- by hand: those whose shapes say too little at this size, and the one that was a picture (the wing)

# (the Archmage's attire, after its sheet)
ARCHMAGE = {'k': '1c0a18', 'd': '4c1228', 'm': '7a1a30', 'r': 'a4282f', 'R': 'c83a36', 'h': 'ee6a54', 'o': 'a8601c',
            'g': 'dc982e', 'y': 'f6c84e', 'w': 'fff0a4', 'x': '120a18', 'b': '3c1c28', 'B': '6c3834', 'l': '9a5638'}

HAND = {
    'archmage_hat': (ARCHMAGE, """
        .......kk.......
        ......khhk......
        ....kkRRRRkk....
        ...khRwwwyRmk...
        ..khRwwkkyyRmk..
        ..kRwykxxkygrk..
        ..kRwkxxxxkgrk..
        .khwykxxxxkygmk.
        .kRwkxxxxxxkgmk.
        .kRykxxxxxxkgmk.
        .krykxxxxxxkomk.
        kRrgwwkxxkwwomdk
        krmkgykxxkgykmdk
        .kdmkggkkggokdk.
        ..kddmmrrmmddk..
        ...kkkkkkkkkk..."""),
    'archmage_robe': (ARCHMAGE, """
        ...kkkk..kkkk...
        ..khRRkkkkRRmk..
        .khRrrRRRRrrmmk.
        .kRrrkRrrmkmmdk.
        kwyygkrrmbBkyygk
        kkkkkkybBBbkkkkk
        kBbkwwwwwbrmkBbk
        kyygkwbbygrmkygk
        krdkBwbbygrmkRdk
        krmkbyyyygodkrmk
        .kk.kddddddk.kk.
        ....kBbwyBbk....
        ....kRwggomk....
        ...khRrgomrmk...
        ...kyyyyyyggk...
        ....kkkkkkkk...."""),
    'archmage_trousers': (ARCHMAGE, """
        ................
        ...kkkkkkkkkk...
        ..klBbwyygBbbk..
        ..kBbwwyggobbk..
        ..kyyygwyogggk..
        ..kwyykyrgkygk..
        ..kbBokyrgkbBk..
        ..kyygkyRgkygk..
        ..kbBbkgrokbbk..
        ..krwykkgkkwyk..
        ..krwyk.k.kwyk..
        ..kRygk...kygk..
        ..krmdk...krdk..
        ..kyygk...kygk..
        ..kkkkk...kkkk..
        ................"""),
    'archmage_boots': (ARCHMAGE, """
        ................
        ................
        .......kkkkkk...
        ......kllBBBbk..
        ......kkwykkkk..
        ..kkkkkkygBbbk..
        .kllBBBbkBBbbk..
        .kkwykkkkbbbbk..
        ..kygBbbkllBbkk.
        ..kBBbbbkBBBbbbk
        ..kbbbbbkddddddk
        ..kllBbkkkkkkkkk
        ..kBBBbbbk......
        ..kbbbbbbbk.....
        ..kddddddddk....
        ..kkkkkkkkkk...."""),
    'banana': ({'k': '4a2410', 'b': '7a5a1c', 'w': 'fff6a0', 'y': 'ffdc3c', 'g': 'eaae1c', 'o': 'b8700f'}, """
        ................
        ............kk..
        ...........kbk..
        ..........kbbk..
        ..........kyyk..
        ..kk.....kwyygk.
        .kbbk....kwyygk.
        .kwyyk..kwyyygk.
        .kwyyykkwyyygok.
        ..kyyyyyyyyygok.
        ..kgyyyyyyygook.
        ...kgyyyyggook..
        ....kgggggook...
        .....kkooookk...
        .......kkkk.....
        ................"""),
    'pineapple': ({'k': '2c2410', 'L': '9cd45c', 'G': '3c8c3c', 'w': 'fff09a', 'y': 'ffcf40', 'g': 'eea024', 'o': 'c4701a', 'd': '8c4414'}, """
        ...k...k..k.....
        ..kLk.kLkkLk....
        ..kGLkkLkGLk.kk.
        .kkGGLkGLGk.kLk.
        kLGkGGGGLGkkLGk.
        .kGGkGLGGGkGGk..
        ..kkGGGLGGGGk...
        ....kkgygkgk....
        ....kwyogyok....
        ...kwyogyogok...
        ...kyogyogodk...
        ...kogyogyodk...
        ...kgyogyoodk...
        ...kyogyogodk...
        ....kgyogodk....
        .....kkkkkk....."""),
    'seraph_wing': ({'k': '1a1410', 'g': 'd9a53c', 'y': 'fbe08a', 'w': 'e2d8bc', 's': '4c4c60', 'c': '38c8e8', 'C': 'd8ffff'}, """
        ....k......k....
        ...kgk.kk.kgk...
        .kkyyk.kk.kyykk.
        kyygggkyykgggyyk
        kgwwwggyyggwwwgk
        kwwkwwggggwwkwwk
        kwkwwkwCcwkwwkwk
        kkwkwwwccwwwkwkk
        kgkwkwkggkwkwkgk
        kgskskkggkkskskg
        kksskskkkksksskk
        .kgskskkkkskskgk
        .kgksksk.ksksgk.
        ..kgkgkk.kkgkgk.
        ..kykyk...kykyk.
        ...k.k.....k.k.."""),
    'spirit_weave_hood': ({'k': '06283c', 'd': '1a5a6c', 'b': '2e8c9c', 'l': '5cc4c8', 'w': 'c8fff4', 'x': '0a1826', 'e': 'e8fffa', 'f': '58d8d8'}, """
        ................
        ......kkkk......
        ....kkllwlkk....
        ...klllwllbbk...
        ..kllbkkkkbbdk..
        ..klbkxxxxkbdk..
        .kllkxxxxxxkbdk.
        .klbkxxxxxxkbdk.
        .klbkxexxexkbdk.
        .klbkxfxxfxkbdk.
        .klbbkxxxxkbbdk.
        .kblbkxxxxkbbdk.
        .kbllbkxxkbbddk.
        ..kblbbkkbbddk..
        ..kkbbblbbbdkk..
        ....kkkkkkkk...."""),
}


# ----- the Adventure Book, alone at 32 by 32 (1.102.0): the book of client/book as it lies closed, a little open to the light

BOOK = {'k': '1e0b0c', 'K': '3a1512', 'd': '55220f', 'b': '7a3617', 'B': '8f431d', 'l': 'a95426', 'h': 'c66d34', 'o': '9a5410', 'g': 'd8921c', 'y': 'f6c53c', 'w': 'fff0a6',
        'q': '8c6a44', 'p': 'b99868', 'P': 'e2cb9a', 'W': 'fbf0cf', 't': '0c3a48', 'c': '1f8f9e', 'C': '4fd6d8', 'e': 'd8fffa', 'r': 'b3261f', 'R': 'e0482c', 's': '70140f'}


def adventure_book():
    n = 32
    img = Image.new('RGBA', (n, n))
    at = {}

    def dot(x, y, k):
        at[x, y] = k
    # its leaves: under the cover to the right and at the foot, line on line
    for y in range(4, 29):
        for x in range(22, 28):
            dot(x, y, 'WPPpPq'[x - 22] if y % 3 else 'PpPqpq'[x - 22])
    for y in range(24, 29):
        for x in range(6, 27):
            dot(x, y, ('W', 'P', 'p', 'P', 'q')[y - 24] if (x + y) % 7 else ('P', 'p', 'q', 'p', 'q')[y - 24])
    # the back cover, seen past them
    for x in range(5, 29):
        dot(x, 29, 'b' if x < 26 else 'd')
        dot(x, 30, 'K')
    for y in range(5, 30):
        dot(28, y, 'b' if y < 20 else 'd')
    # the spine, round, with three golden bands
    for y in range(2, 30):
        for x, k in zip(range(2, 6), 'dlBd'):
            band = y in (6, 7, 14, 15, 23, 24)
            dot(x, y, ('oywg' if y in (6, 14, 23) else 'dgyo')[x - 2] if band else k)
    # the front cover
    for y in range(2, 25):
        for x in range(6, 25):
            mottle = math.sin(x * 0.9 + y * 0.35) + math.sin(y * 0.8 - x * 0.3 + 2)
            k = 'B' if mottle > 0.55 else 'b' if mottle > -1.1 else 'd'
            if y == 2 or x == 6:
                k = 'h' if y == 2 else 'K'
            elif y == 3 or x == 7:
                k = 'l' if y == 3 else 'd'
            elif y == 24 or x == 24:
                k = 'd'
            dot(x, y, k)
    # a golden line round it and corners of gold
    for x in range(9, 23):
        dot(x, 5, 'g' if x % 5 else 'y')
        dot(x, 22, 'o' if x % 5 else 'g')
    for y in range(5, 23):
        dot(9, y, 'g' if y % 5 else 'y')
        dot(22, y, 'o' if y % 5 else 'g')
    for cx, cy, sx, sy in ((7, 2, 1, 1), (24, 2, -1, 1), (7, 24, 1, -1), (24, 24, -1, -1)):
        for a in range(5):
            for b in range(5 - a):
                k = 'w' if a + b == 0 or (a, b) == (1, 1) and sy > 0 else 'o' if a + b == 4 else 'y' if (sy > 0) == (b < 2) else 'g'
                dot(cx + sx * a, cy + sy * b, k)
    # the eye, open, with its rays
    eye = {9: '....wyyyyw....', 10: '..yygKKKKgyy..', 11: '.ygKKcCCcKKgy.', 12: 'wgKWcCttCcWKgw', 13: '.ogKPctecPKgo.', 14: '..oogKccKgoo..', 15: '....oggggo....'}
    for y, row in eye.items():
        for i, k in enumerate(row):
            if k != '.':
                dot(9 + i, y + 1, k)
    for x, y in ((15, 7), (16, 7), (15, 8), (16, 8), (11, 7), (12, 8), (20, 7), (19, 8), (15, 18), (16, 18), (15, 19), (16, 19), (12, 18), (11, 19), (19, 18), (20, 19)):
        dot(x, y, 'y' if y < 12 else 'g')
    # the strap round the fore edge and its clasp
    for y, row in ((11, 'gyyyg'), (12, 'ywwyo'), (13, 'yKkyo'), (14, 'yKkgo'), (15, 'gyygo'), (16, 'ooooK')):
        for i, k in enumerate(row):
            dot(24 + i, y, k)
    # the ribbon, out at the foot
    for x, y, k in ((17, 25, 'R'), (18, 25, 'r'), (17, 26, 'R'), (18, 26, 'r'), (17, 27, 'R'), (18, 27, 'r'), (17, 28, 'R'), (18, 28, 'r'), (17, 29, 'R'), (18, 29, 'r'), (17, 30, 'R'), (18, 30, 'r'),
                    (16, 31, 'r'), (19, 31, 's'), (17, 31, 's')):
        dot(x, y, k)
    solid = dict(at)
    for (x, y) in list(solid):                                          # a dark line round it all
        for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            if (x + a, y + b) not in solid and 0 <= x + a < n and 0 <= y + b < n:
                at[x + a, y + b] = 'k'
    for x, y in ((1, 1), (1, 30), (2, 2), (2, 30)):                     # the spine's round ends
        at.pop((x, y), None)
    for (x, y), k in at.items():
        img.putpixel((x, y), (*(int(BOOK[k][i:i + 2], 16) for i in (0, 2, 4)), 255))
    return img


def by_hand(s, name):
    colors, rows = HAND[name]
    for y, row in enumerate(rows.split()):
        assert len(row) == N, (name, y, row)
        for x, c in enumerate(row):
            if c != '.':
                s.img[y, x] = (*(int(colors[c][i:i + 2], 16) for i in (0, 2, 4)), 255)


for _n in HAND:
    SPRITES[_n] = (by_hand, _n)
SPRITES['adventure_book'] = (adventure_book, None)


def draw(name):
    f, n = SPRITES[name]
    if n is None:
        return f()
    s = Sprite()
    f(s, n)
    return s.image()


def sheet(names, out, k=4, cols=16):
    cell = N * k + 8
    rows = -(-len(names) // cols)
    w = Image.new('RGB', (cols * cell, rows * cell), (86, 86, 96))
    for i, n in enumerate(names):
        im = draw(n).resize((N * k, N * k), 0)
        w.paste(im, (i % cols * cell + 4, i // cols * cell + 4), im)
    w.save(out)


if __name__ == '__main__':
    args = sys.argv[1:]
    if args[:1] == ['--sheet']:
        names = args[2:] or sorted(SPRITES)
        sheet(names, args[1], 6 if len(names) < 30 else 4, 10 if len(names) < 30 else 14)
        sys.exit()
    for n in args or SPRITES:
        path = os.path.join(TEX, 'item', n + '.png')
        draw(n).save(path)
    print(len(args or SPRITES), 'sprites')
