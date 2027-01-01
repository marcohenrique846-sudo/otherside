"""1.104.0: the textures of the Crimson Eden, 16x16 pixel art (light reds turned towards coral and cream in the light, towards plum in the shade).
Used by tools/eden_1104_assets.py; by itself it only makes a sheet to look at:

    python tools/eden_1104_textures.py sheet.png
"""
import math
import os
import random
import sys

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
T = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'otherside', 'textures')

# dark to light
BARK = ['7d3a47', '9f4e50', 'bb675b', 'd28370', 'e5a68b']
HEART = ['b0605a', 'd08472', 'e39d84', 'f0b596', 'f9cdac']
PLANK = ['a5544f', 'c8705f', 'dc8a72', 'eba386', 'f6bf9e']
LEAF = ['cb5960', 'de6c65', 'ec7c6c', 'f8937c', 'ffb093', 'ffd0b2']
BLOOM = ['e59a86', 'f7cdb0', 'fff0dc']
STONE = ['cfa79c', 'dfbfb0', 'ebd0c0', 'f4dfcf', 'fbecdd']
TURF = ['c85f62', 'e07d72', 'ee9683', 'f7ac94', 'ffcab0']
SAND = ['e0bfae', 'ecd2c0', 'f5e2d1', 'fdf1e3']
CAP = ['ab4460', 'cf5f6c', 'e67d7a', 'f39c8c', 'fbc0a8']
CREAM = ['eab89f', 'f9dcc2', 'fff3e0']
STEM = ['c79a93', 'dcb5a7', 'eccdbb', 'f7e2d0', 'fff2e3']
LUME = ['c9713f', 'eda050', 'ffcd78', 'ffe9ac', 'fffbe2']


def rgb(c, a=255):
    return int(c[0:2], 16), int(c[2:4], 16), int(c[4:6], 16), a


class Tile:
    """A tile whose every stroke goes on at the other side."""

    def __init__(self, base=None, w=16, h=16):
        self.w, self.h = w, h
        self.px = [[base] * w for _ in range(h)]

    def put(self, x, y, c):
        self.px[int(y) % self.h][int(x) % self.w] = c

    def get(self, x, y):
        return self.px[int(y) % self.h][int(x) % self.w]

    def image(self):
        img = Image.new('RGBA', (self.w, self.h))
        for y in range(self.h):
            for x in range(self.w):
                c = self.px[y][x]
                img.putpixel((x, y), (0, 0, 0, 0) if c is None else rgb(c))
        return img


def noise(seed, fx, fy, w=16, h=16):
    """A smooth noise (0..1) that tiles: fx by fy cells over the tile."""
    r = random.Random(seed)
    grid = [[r.random() for _ in range(fx)] for _ in range(fy)]

    def at(x, y):
        u, v = x * fx / w, y * fy / h
        i, j = math.floor(u), math.floor(v)
        u, v = u - i, v - j
        u, v = u * u * (3 - 2 * u), v * v * (3 - 2 * v)
        g = lambda a, b: grid[b % fy][a % fx]
        return (g(i, j) * (1 - u) + g(i + 1, j) * u) * (1 - v) + (g(i, j + 1) * (1 - u) + g(i + 1, j + 1) * u) * v
    return at


def spread(seed, n, gap, w=16, h=16):
    """Points well apart on the tile."""
    r = random.Random(seed)
    out = []
    for _ in range(4000):
        p = (r.randrange(w), r.randrange(h))
        if all(min(abs(p[0] - q[0]), w - abs(p[0] - q[0])) ** 2 + min(abs(p[1] - q[1]), h - abs(p[1] - q[1])) ** 2 >= gap * gap for q in out):
            out.append(p)
            if len(out) == n:
                break
    return out


def art(rows, colours, w=16, h=16):
    rows = rows.strip('\n').split('\n')
    assert len(rows) == h and all(len(r) == w for r in rows), (len(rows), [len(r) for r in rows])
    t = Tile(None, w, h)
    for y, row in enumerate(rows):
        for x, k in enumerate(row):
            if k != '.':
                t.put(x, y, colours[k])
    return t


# ------------------------------------------------------------------------------------------------------------------ the wood

def log_side():
    t = Tile(BARK[2])
    # ridges of bark running up, splitting and meeting, each lit on its left and dark in the furrow on its right
    r = random.Random(5)
    for x0, sway in ((0, 0.9), (4, 1.2), (8, 0.8), (12, 1.1)):
        ph = r.random() * 6.28
        for y in range(16):
            x = x0 + round(math.sin(y / 16 * 6.283 + ph) * sway)
            t.put(x, y, BARK[0] if (y + x0) % 16 not in (3, 4, 11) else BARK[1])
            t.put(x + 1, y, BARK[3])
            t.put(x - 1, y, BARK[1])
    for x, y, n in ((2, 2, 3), (6, 7, 4), (10, 12, 3), (14, 5, 3), (2, 10, 2), (10, 3, 2)):
        for i in range(n):
            t.put(x, y + i, BARK[4] if i == 0 else BARK[3])
        t.put(x, y + n, BARK[1])
    return t


def log_top(bark=True):
    t = Tile(HEART[2])
    for y in range(16):
        for x in range(16):
            dx, dy = x - 7.5, y - 7.5
            d = max(abs(dx), abs(dy)) * 0.55 + math.hypot(dx, dy) * 0.45
            d += 0.35 * math.sin(math.atan2(dy, dx) * 3 + 1)
            ring = int(d * 0.98)
            c = HEART[1] if ring % 2 else HEART[3]
            if d < 1.2:
                c = HEART[0]
            if ring >= 6:
                c = HEART[2]
            t.put(x, y, c)
    for i in range(16):
        for e, (x, y) in enumerate(((i, 0), (0, i), (i, 15), (15, i))):
            if bark:
                t.put(x, y, BARK[3 if (i * 7 + e) % 5 == 0 else 2] if e < 2 else BARK[1 if (i * 5 + e) % 4 else 2])
            else:
                t.put(x, y, HEART[3] if e < 2 else HEART[1])
    return t


def stripped_side():
    t = Tile(HEART[2])
    for x0, a, b, c in ((1, 0, 9, 1), (3, 5, 15, 3), (5, 11, 20, 1), (7, 1, 8, 4), (8, 9, 17, 1), (10, 3, 12, 3), (12, 12, 23, 1), (13, 2, 9, 1), (15, 6, 15, 4), (6, 4, 7, 3), (11, 0, 2, 3)):
        for y in range(a, b):
            t.put(x0, y, HEART[c])
    for x, y in ((2, 12), (9, 5)):
        t.put(x, y, HEART[0])
        t.put(x, y + 1, HEART[0])
        t.put(x - 1, y, HEART[1])
        t.put(x + 1, y + 1, HEART[3])
    return t


def planks():
    t = Tile(PLANK[2])
    grain = {0: [(1, 1, 5, 3), (8, 1, 13, 4), (3, 2, 7, 1), (11, 2, 15, 3)],
             1: [(0, 1, 4, 4), (6, 1, 10, 3), (9, 2, 14, 1), (2, 2, 5, 3)],
             2: [(3, 1, 9, 3), (11, 1, 15, 4), (0, 2, 3, 1), (6, 2, 11, 3)],
             3: [(0, 1, 3, 3), (5, 1, 11, 4), (12, 2, 16, 3), (3, 2, 7, 1)]}
    for row in range(4):
        for x in range(16):
            t.put(x, row * 4, PLANK[3])
            t.put(x, row * 4 + 3, PLANK[0])
        for a, y, b, c in grain[row]:
            for x in range(a, b):
                t.put(x, row * 4 + y, PLANK[c])
        for a in {0: (2, 3, 4, 12), 1: (7, 8, 9), 2: (0, 1, 13, 14), 3: (9, 10)}[row]:
            t.put(a, row * 4, PLANK[4])
        joint = (11, 4, 9, 14)[row]
        for y in range(3):
            t.put(joint, row * 4 + y, PLANK[0])
            t.put(joint + 1, row * 4 + y, PLANK[3 if y else 4])
    return t


def door(top):
    t = Tile(PLANK[2])
    for y in range(16):
        for x in range(16):
            plank = x // 4
            c = PLANK[(2, 3, 2, 3)[plank]]
            if x % 4 == 0 and x:
                c = PLANK[0]
            elif x % 4 == 1:
                c = PLANK[4] if (y + plank * 5) % 7 < 3 else PLANK[3]
            t.put(x, y, c)
    for y in range(16):
        t.put(0, y, PLANK[1])
        t.put(15, y, PLANK[0])
        t.put(1, y, PLANK[3])
        t.put(14, y, PLANK[1])
    rails = (0, 13) if top else (2, 12)
    for r in rails:
        for x in range(16):
            t.put(x, r, BARK[3] if x else BARK[2])
            t.put(x, r + 1, BARK[2])
            t.put(x, r + 2, BARK[0] if 0 < x < 15 else BARK[1])
    if top:
        # a round window with a blossom's five bars
        for y in range(3, 13):
            for x in range(3, 13):
                d = math.hypot(x - 7.5, y - 7.8)
                if d < 4.9:
                    t.put(x, y, BARK[3] if x + y < 15 else BARK[1])
                if d < 3.7:
                    t.put(x, y, None)
        for i in range(4, 12):
            for x, y, c in ((7, i, 3), (8, i, 1), (i, 7, 3), (i, 8, 1)):
                if math.hypot(x - 7.5, y - 7.8) < 3.7:
                    t.put(x, y, BARK[c])
        t.put(7, 7, BARK[4])
    else:
        for y, c in ((6, BARK[1]), (7, BARK[0])):
            t.put(2, y, c)
            t.put(3, y, c)
    return t


def trapdoor():
    t = Tile(None)
    for y in range(16):
        for x in range(16):
            edge = min(x, y, 15 - x, 15 - y)
            if edge < 3:
                lit = (y < 3 and y <= x and y <= 15 - x) or (x < 3 and x < y and x < 15 - y)
                t.put(x, y, (PLANK[4] if edge == 0 else PLANK[3]) if lit else (PLANK[0] if edge == 0 else PLANK[1]))
                if edge == 2:
                    t.put(x, y, BARK[1] if lit else BARK[0])
    for i in range(3, 13):
        for a, b in ((i, 7), (i, 8), (7, i), (8, i)):
            t.put(a, b, PLANK[3] if (b == 7 and a == i) or (a == 7 and b == i) else PLANK[1])
    for x, y in ((6, 6), (7, 6), (8, 6), (9, 6), (6, 7), (6, 8), (6, 9)):
        t.put(x, y, PLANK[4])
    for x, y in ((9, 7), (9, 8), (9, 9), (7, 9), (8, 9)):
        t.put(x, y, PLANK[1])
    return t


def leaves(bloom=False):
    """Bunches of round leaves one over the other, the gaps between them open."""
    t = Tile(None)
    n, deep = noise(31, 4, 4), noise(44, 5, 5)
    for y in range(16):
        for x in range(16):
            if n(x, y) > 0.26:
                t.put(x, y, LEAF[0 if deep(x, y) < 0.36 else 1])
    # each leaf lies its own way, its upper side in the light
    ways = ([((0, 0), 3), ((1, 0), 3), ((0, -1), 4), ((1, -1), 4), ((2, 0), 2), ((1, 1), 2)],
            [((0, 0), 3), ((0, 1), 2), ((-1, 0), 3), ((-1, -1), 4), ((0, -1), 4), ((1, 1), 2)],
            [((0, 0), 3), ((-1, 0), 3), ((-1, 1), 2), ((0, -1), 4), ((1, -1), 4), ((-2, 1), 2)])
    for i, (x, y) in enumerate(sorted(spread(19, 23, 2.6), key=lambda p: (p[1] * 7 + p[0] * 3) % 16)):
        tone = (0, 1, 0, -1, 0)[i % 5]
        for (dx, dy), c in ways[i % 3]:
            t.put(x + dx, y + dy, LEAF[max(1, min(5, c + tone))])
    if bloom:
        for x, y in spread(12, 7, 5.0):
            for dx, dy, c in ((0, 0, 2), (1, 0, 1), (0, 1, 1), (-1, 0, 1), (0, -1, 2), (1, 1, 0)):
                t.put(x + dx, y + dy, BLOOM[c])
            t.put(x, y, LUME[2])
    return t


SAPLING = """
................
......hh........
....hhlmh..h....
...hlmmdm.hlh...
...lmmd.dhlmmd..
....dd.thmmmd...
..hh...tdmdd....
.hlmh..t.t......
.lmmmd.tt..hhl..
..dmd.ttb.hlmm..
....t..tb.mmmd..
.....t.tbt.dd...
......ttb.......
.......tb.......
.......tb.......
......ttbb......
"""


# ------------------------------------------------------------------------------------------------------------------ the veilcaps

def cap():
    t = Tile(CAP[2])
    a, b = noise(3, 4, 4), noise(9, 8, 8)
    for y in range(16):
        for x in range(16):
            v = a(x, y) * 0.7 + b(x, y) * 0.3
            t.put(x, y, CAP[1] if v < 0.36 else CAP[2] if v < 0.56 else CAP[3])
    for x, y, big in ((3, 3, 1), (11, 5, 0), (6, 11, 0), (13, 12, 1)):
        spots = [(0, 0, 2), (1, 0, 2), (0, 1, 1), (1, 1, 1)] + ([(-1, 0, 2), (-1, 1, 1), (0, -1, 2), (1, -1, 2), (2, 0, 1), (2, 1, 0), (0, 2, 0), (1, 2, 0)] if big else [(0, 2, 0), (2, 1, 0)])
        for dx, dy, c in spots:
            t.put(x + dx, y + dy, CREAM[c])
    for x, y in ((8, 1), (9, 1), (1, 8), (2, 8), (15, 7), (9, 14), (10, 14)):
        t.put(x, y, CAP[4])
    return t


def stem_side():
    t = Tile(STEM[2])
    for x, c in ((0, 1), (1, 3), (2, 3), (4, 1), (5, 4), (6, 3), (8, 1), (9, 3), (11, 0), (12, 3), (13, 4), (15, 3)):
        for y in range(16):
            sway = 1 if (y + x * 3) % 16 in (4, 5, 6, 7) and c in (1, 0) else 0
            t.put(x + sway, y, STEM[c])
    for x, y in ((3, 2), (3, 3), (10, 7), (10, 8), (7, 12), (7, 13), (14, 10), (14, 11)):
        t.put(x, y, STEM[1])
    return t


def stem_top():
    t = Tile(STEM[3])
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - 7.5, y - 7.5)
            c = STEM[4] if d < 2 else STEM[3] if d < 4.2 else STEM[2] if d < 5.2 else STEM[3] if d < 7 else STEM[2]
            t.put(x, y, c)
            if min(x, y, 15 - x, 15 - y) == 0:
                t.put(x, y, STEM[1] if x == 15 or y == 15 else STEM[2])
    return t


VEIL = """
..a...bb....a...
..b...cb....b...
.bcb..cc...bc...
.ccd.bcdb..cdb..
..cb..cd...cc...
..b...cb....b...
..b..bcc....b...
.bcb.ccdb..bcb..
.cdc..cb...ccd..
..cb..b.....cb..
..b...b.....b...
..bb..cb...bb...
..cb.bcc...cc...
.ccd.ccdb.bcdb..
..cb..cb...cb...
..b...b.....b...
"""
VEIL_TIP = """
..a...bb....a...
..b...cb....b...
.bcb..cc...bc...
.ccd.bcdb..cdb..
..cb..cd...cc...
..b...cb....b...
..b..bcc....b...
.ccb.ccdb..bcb..
.cdd..cb...ccd..
..d...b.....cd..
......bb....d...
.....bcc........
.....cdd........
......dd........
......e.........
................
"""
VEILCAP = """
................
................
................
................
.......ll.......
.....llhhhm.....
....lhhmmwwm....
...lhwwmmmwmd...
...hmwwmmmmmd...
..lmmmmmmwmmdd..
..mmddssssddmd..
..d.v.sSSs.v.d..
....v..SSs.v....
.......SSs......
......sSSss.....
......ssss......
"""


def lume():
    """The sheet of the fruit: its sides at (0, 0) 6x7, its crown at (6, 0) 6x6, under it (6, 6); its leaf at (12, 0) 4x4; the stalk at (0, 8)."""
    t = Tile(None)
    for y in range(7):
        for x in range(6):
            c = 4 if (x, y) in ((1, 1), (2, 1), (1, 2), (2, 2), (1, 3)) else 3 if y < 4 and x < 5 else 2
            if y == 6 or x == 5 and y > 2:
                c = 1
            if y == 0:
                c = 2
            t.put(x, y, LUME[c])
    for y in range(6):
        for x in range(6):
            edge = min(x, y, 5 - x, 5 - y)
            t.put(6 + x, y, LUME[(2, 3, 2)[edge]])
            t.put(6 + x, 6 + y, LUME[(1, 2, 3)[edge]])
    for y in range(4):
        for x in range(4):
            if (x, y) not in ((0, 0), (3, 3), (0, 3), (3, 0)):
                t.put(12 + x, y, LEAF[4 if y < 2 else 2])
    for y in range(8):
        t.put(0, 8 + y, BARK[2])
        t.put(1, 8 + y, BARK[1])
    # the spread leaves over the fruit, 8 by 8 at (8, 8) as seen from above
    for y in range(8):
        for x in range(8):
            dx, dy = abs(x - 3.5), abs(y - 3.5)
            if min(dx, dy) < 1.1 and max(dx, dy) < 4 or max(dx, dy) < 2:
                t.put(8 + x, 8 + y, LEAF[4 if x + y < 7 else 3 if max(dx, dy) < 3 else 2])
    return t


LUME_ICON = """
................
.......t........
......tt........
..hh..t..hhh....
.hlmm.t.hlmmd...
..lmmmthlmmd....
...dmmmmmdd.....
.....2332.......
....234432......
...23444332.....
...24443332.....
...23433321.....
...22333221.....
....222211......
.....1111.......
................
"""

# ------------------------------------------------------------------------------------------------------------------ the ground


def stone():
    """Layered and soft: long flakes lying in it, lit above and shaded under."""
    t = Tile(STONE[2])
    a = noise(14, 3, 6)
    for y in range(16):
        for x in range(16):
            v = a(x, y)
            t.put(x, y, STONE[1] if v < 0.28 else STONE[2] if v < 0.62 else STONE[3])
    for x, y, n in ((1, 2, 5), (9, 1, 4), (5, 6, 6), (13, 5, 4), (0, 10, 4), (8, 10, 5), (3, 14, 5), (12, 13, 4)):
        for i in range(n):
            t.put(x + i, y, STONE[4])
            if 0 < i:
                t.put(x + i, y + 1, STONE[1 if i < n - 1 else 0])
    return t


def bricks():
    t = Tile(STONE[2])
    tone = {(0, 0): 3, (0, 1): 2, (1, 0): 2, (1, 1): 3, (1, 2): 2, (2, 0): 2, (2, 1): 3, (3, 0): 3, (3, 1): 2, (3, 2): 3}
    for row in range(4):
        off = 0 if row % 2 == 0 else 4
        for x in range(16):
            col, at = divmod(x + off, 8)
            base = tone[(row, col)]
            for y in range(4):
                c = STONE[base]
                if y == 3 or at == 7:
                    c = '#'
                elif y == 0 or at == 0:
                    c = STONE[min(4, base + 1)]
                elif y == 2:
                    c = STONE[base - 1]
                t.put(x, row * 4 + y, 'b98d86' if c == '#' else c)
    for x, y in ((3, 1), (4, 1), (10, 5), (11, 5), (6, 9), (1, 13), (13, 13)):
        t.put(x, y, STONE[1])
    return t


def turf_top():
    t = Tile(TURF[2])
    a = noise(21, 4, 4)
    for y in range(16):
        for x in range(16):
            v = a(x, y)
            t.put(x, y, TURF[1] if v < 0.30 else TURF[2] if v < 0.64 else TURF[3])
    # tufts: a light blade, a shade under it
    for i, (x, y) in enumerate(spread(4, 20, 3.0)):
        t.put(x, y, TURF[4 if i % 3 == 0 else 3])
        t.put(x + 1, y - 1 if i % 2 else y, TURF[3])
        t.put(x, y + 1, TURF[1])
        if i % 4 == 0:
            t.put(x + 1, y + 1, TURF[0])
    return t


def turf_side():
    t = stone()
    fall = (4, 5, 5, 3, 4, 6, 7, 5, 4, 3, 4, 6, 5, 3, 3, 4)
    for x, n in enumerate(fall):
        for y in range(n):
            c = TURF[4] if y == 0 and x % 5 in (0, 1) else TURF[3] if y < 1 + (x * 3 % 2) else TURF[2]
            if y == n - 1:
                c = TURF[1]
            if y == n - 1 and n > 4:
                c = TURF[0]
            t.put(x, y, c)
        t.put(x, n, STONE[0])
    return t


def sand():
    t = Tile(SAND[1])
    a = noise(17, 4, 5)
    for y in range(16):
        for x in range(16):
            v = a(x, y)
            t.put(x, y, SAND[1] if v < 0.38 else SAND[2])
    for i, (x, y) in enumerate(spread(6, 17, 3.3)):
        c = (3, 0, 3, 1)[i % 4]
        t.put(x, y, SAND[c])
        t.put(x + 1, y, SAND[c if i % 3 else 2])
    return t


# ------------------------------------------------------------------------------------------------------------------ the plants

def blades(seed, tips, through=False):
    """Blades of grass, one pixel wide, bending outwards; {@code tips}: (foot x, tip x, tip y), the far ones first. {@code through}: they go on upwards."""
    t = Tile(None)
    r = random.Random(seed)
    for i, (foot, tip, top) in enumerate(tips):
        n = 16 - top
        back = i < len(tips) * 0.4
        for k in range(n):
            u = k / max(1, n - 1)
            x = round(foot + (tip - foot) * u ** (1.9 if not through else 1.1))
            y = 15 - k
            if not 0 <= x < 16:
                continue
            c = LEAF[1] if u < 0.18 else LEAF[2] if u < 0.45 else LEAF[3] if u < 0.72 else LEAF[4]
            if back:
                c = LEAF[max(0, LEAF.index(c) - 1)]
            elif k == n - 1 and not through:
                c = LEAF[5]
            t.put(x, y, c)
    return t



TALL_TOP = """
................
........f.......
.......fFf......
....f...F.......
...fF..fF...f...
....F...Ff.fF...
...fF..fF...F...
....l...F..fF...
....Ff..l...F...
...fm...m..fl...
....m..hm...l...
.h..lm.lm..lm...
.l..lm..m..lm...
.ml.lm..m..l....
..m..m.hm.lm....
..lm.m.lm.lm....
"""
CORAL_STAR = """
................
................
................
......p..p......
.....pqppqp.....
.....pqqpqqp....
...ppqqyyqqpp...
...pqqyYYyqq....
....ppqyyqpo....
.....pqqqqpo....
.....pqopqpo....
......o.g.o.....
..g.....g.......
..gk...gk..gg...
...gk..gk.gk....
....kggkggk.....
"""
DAWN_BELL = """
................
........gg......
......ggk.g.....
.....gk....g....
...wwk....wwk...
..wWWw...wWWw...
..wWwu.g.wWwu...
..uWuu.g.uWuu...
...y..ggg.y.....
.....wwkg.......
....wWWwk.......
....wWwug..g....
....uWuug.gg....
.gg..y..ggk.....
..ggk...gk......
...kkggggk......
"""
REED_BOTTOM = """
...r...R....r...
...r...R....r...
...r...R.h..r...
..hr...R.l..r...
..lr...R.l..rh..
..lr...K.m..rl..
..mr...R.m.hrl..
...mr..R.m.lrm..
...mr..Rm..lrm..
.h.mr..Rm..mr...
.l.mr..Rm..mr...
.lm.r..Rm.mmr...
..m.K..Rmdm.K...
..mmr..Rmdm.r...
...mrd.Kdm.dr...
...dr..Rd..dr...
"""
REED_TOP = """
................
.......f........
......fF........
......fFf.......
......fFF...f...
...f..fFe..fF...
...fF.fFF..fFf..
..fF..fFe..fFe..
..fFe..F...fFF..
..fFF..R....Fe..
...Fe..R.h..r...
...r...R.l..r...
...r...R.l..r...
...r.h.R.m..r...
...r.l.R.m..r...
...r.m.R....r...
"""
LILY = """
................
.....llllll.....
...llmmmmmmll...
..lmmmwwmmmmml..
..lmmwWWwmmmmm..
.lmmmwWyWwmmmml.
.lmdmwwWWwwmmml.
.lmmdmwwwwmm....
.lmmmdmmmm......
.lmmmmdmm.......
.lmmmmmdmm......
.dmmmmmmdmmm....
..dmmmmmdmmmmd..
..ddmmmmmdmmd...
....ddmmmddd....
......dddd......
"""
PETALS = """
.pp.....pp.qq...
pPPp...pPPqQQq..
pPyPq..pyPpqyQ..
.pPqQ..pPPp.qq..
..qyQq..pp......
..qQQq.....qq...
...qq.....qQQq..
..........qyQq..
.qq....pp.qQQq..
qQQq..pPPp.qq...
qyQq..pPyPp.....
qQQq...pPPp..pp.
.qq.....pp..pPPp
....qq......pyPp
...qQyq.....pPPp
....qq.......pp.
"""
PETAL_ICON = """
................
................
.......pp.......
...qq.pPPp......
..qQQqpPyPp.....
..qQyQpPPPo.....
..rQQr.poo.qq...
...rr...g.qQQq..
..pp.g..g.qyQr..
.pPPpg.gk.rQQr..
.pyPpggk.g.rr...
.oPPo.gkgk......
..oo..ggk.......
......gk........
................
................
"""
PLANT = {'h': LEAF[5], 'l': LEAF[4], 'm': LEAF[3], 'd': LEAF[1], 'f': 'f9d3b5', 'F': 'fff0da'}
STALK = {'g': 'c9a45f', 'k': '9a7247'}


def door_icon():
    t = Tile(None)
    a, b = door(True), door(False)
    for y in range(14):
        for x in range(8):
            src = a if y < 7 else b
            c = src.get(1 + x * 14 // 8, (1 + y * 2) if y < 7 else (1 + (y - 7) * 2))
            t.put(4 + x, 1 + y, c)
    for y in range(1, 15):
        t.put(4, y, PLANK[1])
        t.put(11, y, PLANK[0])
    for x in range(4, 12):
        t.put(x, 1, BARK[3])
        t.put(x, 14, BARK[1])
        t.put(x, 8, BARK[2])
    return t


def all_textures():
    sap = {'h': LEAF[5], 'l': LEAF[4], 'm': LEAF[3], 'd': LEAF[1], 't': BARK[3], 'b': BARK[1]}
    veil = {'a': CREAM[0], 'b': CREAM[1], 'c': CREAM[2], 'd': 'f2b3a2', 'e': LUME[2]}
    fungus = {'l': CAP[3], 'h': CAP[4], 'm': CAP[2], 'd': CAP[0], 'w': CREAM[2], 's': STEM[1], 'S': STEM[3], 'v': CREAM[1]}
    flower = {'p': 'f58c7c', 'q': 'ffc0a8', 'o': 'c9505c', 'y': 'ffdf8e', 'Y': 'fff6cc', 'w': 'f6d8cc', 'W': 'fff6ea', 'u': 'e0a5a0', **STALK}
    reed = {**PLANT, 'r': 'e0a583', 'R': 'f0c09c', 'K': 'b57a66', 'f': 'd98a72', 'F': 'f3b394', 'e': 'b9635c'}
    petals = {'p': 'f58c7c', 'P': 'ffab96', 'q': 'f9cdb6', 'Q': 'fff0e0', 'y': 'ffd98a', 'o': 'd05f60', 'r': 'e5a590', **STALK}
    stalks = Tile(None)
    for x in range(16):
        for y in range(16):
            stalks.put(x, y, STALK['g' if x % 2 else 'k'])
    return {
        'block/blushwood_log': log_side(), 'block/blushwood_log_top': log_top(), 'block/stripped_blushwood_log': stripped_side(),
        'block/stripped_blushwood_log_top': log_top(False), 'block/blushwood_planks': planks(), 'block/blushwood_door_top': door(True),
        'block/blushwood_door_bottom': door(False), 'block/blushwood_trapdoor': trapdoor(), 'block/blushwood_leaves': leaves(),
        'block/flowering_blushwood_leaves': leaves(True), 'block/blushwood_sapling': art(SAPLING, sap), 'item/blushwood_door': door_icon(),
        'block/veilcap_block': cap(), 'block/veilcap_stem': stem_side(), 'block/veilcap_stem_top': stem_top(), 'block/blush_veil_plant': art(VEIL, veil),
        'block/blush_veil': art(VEIL_TIP, veil), 'block/veilcap': art(VEILCAP, fungus), 'block/lume': lume(),
        'item/lume': art(LUME_ICON, {**sap, '1': LUME[1], '2': LUME[2], '3': LUME[3], '4': LUME[4]}),
        'block/dawnstone': stone(), 'block/dawnstone_bricks': bricks(), 'block/blush_turf_top': turf_top(), 'block/blush_turf_side': turf_side(), 'block/blush_sand': sand(),
        'block/blush_grass': blades(1, ((4, 2, 8), (7, 8, 6), (11, 13, 8), (9, 6, 9), (13, 15, 10), (2, 0, 11), (3, 4, 9), (5, 1, 10), (6, 6, 5), (8, 11, 7),
                                        (10, 9, 9), (12, 15, 12), (12, 12, 7), (4, 5, 11), (14, 12, 12))),
        'block/tall_blush_grass_bottom': blades(2, ((3, 1, 0), (6, 7, 0), (10, 13, 0), (12, 11, 0), (8, 5, 0), (2, 0, 6), (4, 3, 0), (7, 8, 0), (9, 12, 0), (11, 15, 5), (5, 2, 4),
                                                    (13, 14, 8), (9, 8, 3), (6, 4, 7), (12, 13, 3)), True), 'block/tall_blush_grass_top': art(TALL_TOP, PLANT),
        'block/coral_star': art(CORAL_STAR, flower), 'block/dawn_bell': art(DAWN_BELL, flower), 'block/blush_reed_bottom': art(REED_BOTTOM, reed),
        'block/blush_reed_top': art(REED_TOP, reed), 'block/blush_lily': art(LILY, {**PLANT, 'w': 'f9cdb6', 'W': 'fff4e6', 'y': 'ffd98a'}),
        'block/blushwood_petals': art(PETALS, petals), 'block/blushwood_petals_stem': stalks, 'item/blushwood_petals': art(PETAL_ICON, petals),
    }


def save():
    for name, tile in all_textures().items():
        path = os.path.join(T, *name.split('/')) + '.png'
        os.makedirs(os.path.dirname(path), exist_ok=True)
        tile.image().save(path)
    for name, img in sky().items():
        path = os.path.join(T, *name.split('/')) + '.png'
        os.makedirs(os.path.dirname(path), exist_ok=True)
        img.save(path)


def sky():
    """The pale sun (a soft disc in a wide glow) and a strip across the ring (from its inner to its outer edge): light, white where it is thickest."""
    n = 128
    sun = Image.new('RGBA', (n, n))
    for y in range(n):
        for x in range(n):
            d = math.hypot(x - (n - 1) / 2, y - (n - 1) / 2) / (n / 2)
            disc = max(0.0, min(1.0, (0.34 - d) / 0.02))
            glow = max(0.0, 1 - d) ** 2.6 * 0.75
            a = max(disc, glow)
            sun.putpixel((x, y), (255, round(236 + 16 * disc), round(206 + 36 * disc), round(255 * a)))
    ring = Image.new('RGBA', (64, 4))
    r = random.Random(77)
    lanes = [r.random() for _ in range(17)]
    for x in range(64):
        u = x / 63
        i = u * 15
        v = lanes[int(i)] + (lanes[int(i) + 1] - lanes[int(i)]) * (i % 1)
        gap = min(1.0, abs(u - 0.62) / 0.035)
        edge = min(1.0, u / 0.10, (1 - u) / 0.05)
        a = (0.30 + 0.70 * v) * gap * edge
        for y in range(4):
            ring.putpixel((x, y), (255, round(232 + 18 * v), round(218 + 24 * v), round(255 * a)))
    return {'environment/eden_sun': sun, 'environment/eden_ring': ring}


def sheet(out):
    tiles = all_textures()
    solid = {'log', 'planks', 'stone', 'bricks', 'turf', 'sand', 'block/veilcap_block', 'stem', 'leaves'}
    cols = 9
    img = Image.new('RGBA', (cols * 200, (len(tiles) + cols - 1) // cols * 200), (120, 150, 150, 255))
    for i, (name, t) in enumerate(tiles.items()):
        one = t.image()
        if any(s in name for s in solid) and 'petals' not in name and 'top' not in name or 'turf_top' in name:
            big = Image.new('RGBA', (48, 48))
            for k in range(9):
                big.paste(one, (k % 3 * 16, k // 3 * 16))
            one = big.resize((192, 192), Image.NEAREST)
        else:
            one = one.resize((192, 192), Image.NEAREST)
        img.alpha_composite(one, (i % cols * 200 + 4, i // cols * 200 + 4))
    img.save(out)


if __name__ == '__main__':
    sheet(sys.argv[1])
