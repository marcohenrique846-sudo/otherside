"""1.106.0: the Rift Compass, the sheet on the hollow earth (its pictures, its pages and the script it is written in) and the roused Bat Wings.

    python tools/curios_1106_assets.py                         (from the root of the repository)
    python tools/curios_1106_assets.py glyphs <alphabet.png>   cuts the 28 letters anew from Marco's sheet of the alphabet

The script is font otherside:depths: A-Z, Ç and Æ have letters of their own, small and capital alike, and an accent falls away.
"""
import json
import math
import os
import sys

import numpy as np
from PIL import Image, ImageDraw, ImageFilter

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from violet_1102_assets import A, D, write  # noqa: E402

TEX = os.path.join(A, 'textures')
FONT = os.path.join(TEX, 'font', 'depths.png')
CELL = 48
LETTERS = ['ABCDEFG', 'HIJKLMN', 'OPQRSTU', 'VWXYZÇÆ']


# ------------------------------------------------------------------------------------------------------------------ the script

def glyphs(path):
    """Each letter off the sheet: only its ink (the guides are pale, the arrows red), as tall as the line, set on its left edge."""
    im = Image.open(path).convert('RGB')
    a = np.asarray(im).astype(float)
    k = im.width / 1344
    out = Image.new('RGBA', (CELL * 7, CELL * 4), (255, 255, 255, 0))
    lum = a.mean(2)
    red = (a[..., 0] - a[..., 2]) > 34
    ink = np.clip((150 - lum) / 80, 0, 1) * ~red
    for r in range(4):
        for c in range(7):
            cx, cy = (159 + 171 * c) * k, (205.5 + 142 * r) * k
            h = 48 * k
            box = tuple(int(round(v)) for v in (cx - h, cy - h, cx + h, cy + h))
            cut = ink[box[1]:box[3], box[0]:box[2]].copy()
            # bits that are no part of the letter: small islands of weak ink
            solid = cut > 0.55
            seen = np.zeros(solid.shape, bool)
            keep = np.zeros(solid.shape, bool)
            for y0, x0 in zip(*np.nonzero(solid)):
                if seen[y0, x0]:
                    continue
                todo, part = [(y0, x0)], []
                seen[y0, x0] = True
                while todo:
                    y, x = todo.pop()
                    part.append((y, x))
                    for dy in (-1, 0, 1):
                        for dx in (-1, 0, 1):
                            v, u = y + dy, x + dx
                            if 0 <= v < solid.shape[0] and 0 <= u < solid.shape[1] and solid[v, u] and not seen[v, u]:
                                seen[v, u] = True
                                todo.append((v, u))
                if len(part) >= 7 * k * k:
                    for y, x in part:
                        keep[y, x] = True
            near = np.asarray(Image.fromarray((keep * 255).astype(np.uint8)).filter(ImageFilter.MaxFilter(3))) > 0
            cut = np.where(near, cut, 0)
            xs = np.nonzero(cut.max(0) > 0.3)[0]
            cut = cut[:, max(0, xs[0] - 1):xs[-1] + 2]
            size = (CELL - 4) / (2 * h) * 1.08
            g = Image.fromarray((cut * 255).astype(np.uint8)).resize((max(1, round(cut.shape[1] * size)), round(cut.shape[0] * size)), Image.LANCZOS)
            g = g.filter(ImageFilter.GaussianBlur(0.45))
            # a little bolder: it is read small
            v = np.clip(np.asarray(g).astype(float) * 1.35, 0, 255).astype(np.uint8)
            v = v[:CELL, :CELL]
            cell = np.zeros((CELL, CELL, 4), np.uint8)
            cell[..., :3] = 255
            top = (CELL - v.shape[0]) // 2
            cell[max(0, top):max(0, top) + v.shape[0], :v.shape[1], 3] = v
            out.paste(Image.fromarray(cell), (c * CELL, r * CELL))
    os.makedirs(os.path.dirname(FONT), exist_ok=True)
    out.save(FONT)


PLAIN = {'Á': 'A', 'À': 'A', 'Â': 'A', 'Ã': 'A', 'Ä': 'A', 'É': 'E', 'È': 'E', 'Ê': 'E', 'Ë': 'E', 'Í': 'I', 'Ì': 'I', 'Î': 'I', 'Ï': 'I', 'Ó': 'O', 'Ò': 'O', 'Ô': 'O', 'Õ': 'O', 'Ö': 'O',
         'Ú': 'U', 'Ù': 'U', 'Û': 'U', 'Ü': 'U', 'Ñ': 'N'}


def font():
    """The rows of the picture, once for the capitals, once for the small letters, and once for each row of letters with an accent."""
    def rows(f):
        return [''.join(f(ch) for ch in row) for row in LETTERS]
    wanted = [rows(lambda c: c), rows(lambda c: c.lower())]
    for n in range(5):
        for low in (False, True):
            def other(c, n=n, low=low):
                of = [k for k, v in PLAIN.items() if v == c]
                return (of[n].lower() if low else of[n]) if n < len(of) else '\u0000'
            wanted.append(rows(other))
    write(os.path.join(A, 'font', 'depths.json'), {'providers': [
        {'type': 'space', 'advances': {' ': 5}},
        *({'type': 'bitmap', 'file': 'otherside:font/depths.png', 'height': 12, 'ascent': 10, 'chars': w} for w in wanted),
        {'type': 'reference', 'id': 'minecraft:include/default'}]})


# ------------------------------------------------------------------------------------------------------------------ the pictures

INK = (52, 36, 40)
S = 4          # drawn this much larger
U = 3          # texels to one pixel of the menu


class Pen:
    def __init__(self, w, h, seed=7):
        self.w, self.h = w, h
        self.img = Image.new('L', (w * U * S, h * U * S), 0)
        self.d = ImageDraw.Draw(self.img)
        self.rng = np.random.default_rng(seed)
        self.k = U * S

    def line(self, pts, w=0.5, v=255, wobble=0.12):
        out = []
        for (x0, y0), (x1, y1) in zip(pts, pts[1:]):
            n = max(1, int(math.hypot(x1 - x0, y1 - y0) / 1.6))
            for i in range(n):
                t = i / n
                out.append((x0 + (x1 - x0) * t, y0 + (y1 - y0) * t))
        out.append(pts[-1])
        o = self.rng.normal(0, wobble, (len(out), 2))
        out = [((x + a) * self.k, (y + b) * self.k) for (x, y), (a, b) in zip(out, o)]
        self.d.line(out, fill=v, width=max(1, round(w * self.k)), joint='curve')
        r = w * self.k / 2
        for x, y in (out[0], out[-1]):
            self.d.ellipse((x - r, y - r, x + r, y + r), fill=v)

    def arc(self, cx, cy, r, a0, a1, w=0.5, v=255, wobble=0.08, ry=None):
        n = max(6, int(abs(a1 - a0) * r / 90))
        self.line([(cx + math.cos(math.radians(a0 + (a1 - a0) * i / n)) * r, cy + math.sin(math.radians(a0 + (a1 - a0) * i / n)) * (ry or r)) for i in range(n + 1)], w, v, wobble)

    def dot(self, x, y, r, v=255):
        self.d.ellipse(((x - r) * self.k, (y - r) * self.k, (x + r) * self.k, (y + r) * self.k), fill=v)

    def blob(self, cx, cy, rx, ry, turn=0.0, v=0, line=0.45, rough=0.22, hatch=True):
        """A land: a ragged shape, inked along its edge, hatched on one side."""
        n = 26
        raw = self.rng.normal(0, rough, n)
        raw = (raw + np.roll(raw, 1) + np.roll(raw, -1)) / 2
        pts = []
        for i in range(n):
            a = math.tau * i / n
            x, y = math.cos(a) * rx * (1 + raw[i]), math.sin(a) * ry * (1 + raw[i])
            pts.append((cx + x * math.cos(turn) - y * math.sin(turn), cy + x * math.sin(turn) + y * math.cos(turn)))
        if hatch:
            mask = Image.new('L', self.img.size, 0)
            ImageDraw.Draw(mask).polygon([(x * self.k, y * self.k) for x, y in pts], fill=255)
            lines = Image.new('L', self.img.size, 0)
            ld = ImageDraw.Draw(lines)
            size = max(rx, ry) * 2
            for i in range(int(size * 2 / 1.5)):
                o = -size + i * 1.5
                ld.line(((cx + o - size) * self.k, (cy + size) * self.k, (cx + o + size) * self.k, (cy - size) * self.k), fill=105, width=round(0.3 * self.k))
            self.img.paste(lines, (0, 0), mask)
            self.d = ImageDraw.Draw(self.img)
        self.line(pts + [pts[0]], line, 255, 0.05)

    def arrow(self, pts, w=0.5):
        self.line(pts, w)
        (x0, y0), (x1, y1) = pts[-2:]
        a = math.atan2(y1 - y0, x1 - x0)
        for s in (-1, 1):
            self.line([(x1, y1), (x1 - math.cos(a + s * 0.45) * 3.4, y1 - math.sin(a + s * 0.45) * 3.4)], w)

    def save(self, name):
        v = self.img.resize((self.w * U, self.h * U), Image.LANCZOS)
        out = Image.new('RGBA', v.size, INK + (0,))
        out.putalpha(v)
        path = os.path.join(TEX, 'gui', 'hollow_earth', name + '.png')
        os.makedirs(os.path.dirname(path), exist_ok=True)
        out.save(path)
        write(path + '.mcmeta', {'texture': {'blur': True, 'clamp': True}})


def section():
    """The earth cut through: its crust open at both ends, the lands on the inside of it, the sun in the middle."""
    p = Pen(150, 150, 3)
    c, R = 75, 68
    gap = 13
    for side in (0, 180):
        a0, a1 = -90 + gap + side, 90 - gap + side
        for r, w in ((R, 1.1), (R - 3.2, 0.4), (R - 8.4, 0.9)):
            p.arc(c, c, r, a0, a1, w)
        for i in range(210):  # the rock
            a = math.radians(a0 + (a1 - a0) * i / 209)
            r0, r1 = (R - 8.2, R - 3.4) if i % 3 else (R - 8.2, R - 5.0)
            p.line([(c + math.cos(a) * r0, c + math.sin(a) * r0), (c + math.cos(a + 0.05) * r1, c + math.sin(a + 0.05) * r1)], 0.32, 200, 0.05)
        for a in (a0, a1):  # the lips of the openings
            a = math.radians(a)
            p.line([(c + math.cos(a) * R, c + math.sin(a) * R), (c + math.cos(a) * (R - 8.4), c + math.sin(a) * (R - 8.4))], 1.1)
    for r in range(54, 59):  # the air under the crust
        for _ in range(7):
            a = p.rng.uniform(0, 360)
            p.arc(c, c, r, a, a + p.rng.uniform(8, 26), 0.25, 120)
    for a, r, rx, ry in ((200, 47, 11, 5), (238, 47, 9, 5), (290, 46, 12, 5.5), (335, 48, 9, 5), (18, 47, 12, 5), (62, 46, 10, 5.5), (118, 47, 12, 5), (160, 48, 8, 4.5),
                         (265, 35, 6, 2.6), (40, 34, 7, 2.8), (100, 34, 7, 2.6), (180, 34, 6, 2.4), (318, 33, 6, 2.6)):
        t = math.radians(a)
        p.blob(c + math.cos(t) * r, c + math.sin(t) * r, rx * 0.86, ry * 0.86, t + math.pi / 2)
    for a, r in ((312, 41), (138, 42)):  # two storms
        t = math.radians(a)
        x, y = c + math.cos(t) * r, c + math.sin(t) * r
        p.d.ellipse(((x - 7) * p.k, (y - 7) * p.k, (x + 7) * p.k, (y + 7) * p.k), fill=0)
        for s in (0, 180):
            p.line([(x + math.cos(math.radians(s + q * 20)) * (0.6 + q * 0.34), y + math.sin(math.radians(s + q * 20)) * (0.6 + q * 0.34)) for q in range(20)], 0.55)
    # the sun within
    p.d.ellipse(((c - 24) * p.k, (c - 24) * p.k, (c + 24) * p.k, (c + 24) * p.k), fill=0)
    p.arc(c, c, 10, 0, 360, 0.9)
    p.arc(c, c, 8.2, 200, 300, 0.35, 160)
    for i in range(40):
        a = math.tau * i / 40
        r1 = 22 if i % 2 == 0 else 17
        p.line([(c + math.cos(a) * 12.4, c + math.sin(a) * 12.4), (c + math.cos(a) * r1, c + math.sin(a) * r1)], 0.45 if i % 2 == 0 else 0.3, 230, 0.05)
    p.save('section')


def pole():
    """One opening of the crust, and the ways through it."""
    p = Pen(120, 56, 5)
    cx, cy, R = 60, 92, 84
    for a0, a1 in ((-158, -101), (-79, -22)):
        for r, w in ((R, 1.0), (R - 3, 0.35), (R - 12, 0.9)):
            p.arc(cx, cy, r, a0, a1, w)
        for i in range(90):
            a = math.radians(a0 + (a1 - a0) * i / 89)
            p.line([(cx + math.cos(a) * (R - 11.6), cy + math.sin(a) * (R - 11.6)), (cx + math.cos(a + 0.05) * (R - 3.4), cy + math.sin(a + 0.05) * (R - 3.4))], 0.3, 190, 0.05)
    for a in (-101, -79):
        a = math.radians(a)
        p.line([(cx + math.cos(a) * R, cy + math.sin(a) * R), (cx + math.cos(a) * (R - 12), cy + math.sin(a) * (R - 12))], 1.0)
    for y in range(2, 54, 5):
        p.line([(cx, y), (cx, y + 2.6)], 0.3, 200)
    p.arrow([(cx - 5, 48), (cx - 6, 30), (cx - 9, 16), (cx - 20, 4)], 0.7)
    p.arrow([(cx + 18, 4), (cx + 9, 16), (cx + 6, 30), (cx + 5, 50)], 0.7)
    for x, y, s in ((18, 19.3, 1), (25, 15.6, 0.8), (101, 18.7, 1), (95, 15.6, 0.8), (88, 12.6, 0.7)):  # trees on the outside
        p.line([(x, y), (x, y - 5 * s)], 0.5)
        for k in range(3):
            p.line([(x - 2.4 * s + k * 0.5, y - 2.6 * s - k * 1.4), (x, y - 5.6 * s - k * 1.0), (x + 2.4 * s - k * 0.5, y - 2.6 * s - k * 1.4)], 0.45)
    p.save('pole')


def rift():
    """The hole of light among the birches, the long way down, and the trees that stand in the other sky."""
    p = Pen(150, 118, 9)
    def birch(x, y, h, down=1):
        s = down
        p.line([(x - 0.9, y), (x - 0.7, y - h * s)], 0.45)
        p.line([(x + 0.9, y), (x + 0.7, y - h * s)], 0.45)
        for k in range(int(h / 2.6)):
            yy = y - (k * 2.6 + 1.4) * s
            p.line([(x - 0.8, yy), (x + (0.2 if k % 2 else 0.6), yy)], 0.4)
        for ox, oy, r in ((-3.2, 0.5, 3.4), (3.2, 0.2, 3.4), (0, 3.2, 3.9), (0, -0.4, 3.2)):
            cx_, cy_ = x + ox, y - (h + oy) * s
            p.d.ellipse(((cx_ - r) * p.k, (cy_ - r) * p.k, (cx_ + r) * p.k, (cy_ + r) * p.k), fill=0)
        for ox, oy, r, a, b in ((-3.2, 0.5, 3.4, 60, 300), (3.2, 0.2, 3.4, -120, 120), (0, 3.2, 3.9, 190, 350), (0, -0.4, 3.2, 20, 160)):
            p.arc(x + ox, y - (h + oy) * s, r, a * s, b * s, 0.5)
    top, low = 30, 88
    for side in (-1, 1):
        edge = [(75 + side * x, y) for x, y in ((74, top + 1), (46, top), (24, top + 1), (15, top + 5), (11, top + 16), (13, 58), (10, 70), (14, low - 5), (25, low), (50, low + 1), (74, low))]
        p.line(edge, 0.9)
        for i in range(120):  # the rock between the worlds
            y = p.rng.uniform(top + 4, low - 4)
            x = p.rng.uniform(19, 72)
            n = p.rng.uniform(2, 6)
            p.line([(75 + side * x, y), (75 + side * (x + n), y + p.rng.uniform(-0.6, 0.6))], 0.3, 170, 0.1)
    for x in (-5, -2.4, 0, 2.4, 5):  # the light in it
        y = top + 6
        while y < low - 2:
            n = p.rng.uniform(4, 11)
            p.line([(75 + x, y), (75 + x, min(low, y + n))], 0.35, 210, 0.04)
            y += n + p.rng.uniform(2, 5)
    for x, h in ((-62, 13), (-50, 16), (-36, 12), (-25, 15), (27, 16), (39, 13), (51, 17), (64, 12)):
        birch(75 + x, top, h)
    for x, h in ((-58, 12), (-43, 15), (-29, 11), (32, 14), (47, 11), (61, 15)):
        birch(75 + x, low + 1, h, -1)
    # the one who falls
    p.dot(75, 57, 1.5)
    p.line([(75, 58.4), (75.3, 62.6)], 0.9)
    p.line([(71.6, 57.2), (75, 60), (78.6, 56.8)], 0.7)
    p.line([(73.2, 66.6), (75.2, 62.6), (77.6, 66.2)], 0.7)
    p.arrow([(88, 48), (90, 58), (88, 69)], 0.55)
    p.save('rift')


def paper():
    """One leaf: old, pale, torn along its outer edge, worn and burnt at the corners."""
    w, h = 176 * U, 232 * U
    rng = np.random.default_rng(42)

    def noise(n):
        g = Image.fromarray((rng.random((h // n + 2, w // n + 2)) * 255).astype(np.uint8)).resize((w, h), Image.BICUBIC)
        return np.asarray(g).astype(float) / 255
    n = noise(90) * 0.5 + noise(36) * 0.3 + noise(10) * 0.2
    fib = np.asarray(Image.fromarray((rng.random((h, w // 12)) * 255).astype(np.uint8)).resize((w, h), Image.BICUBIC)).astype(float) / 255
    y, x = np.mgrid[0:h, 0:w]
    rag = noise(26) * 7 + noise(8) * 4 + noise(3) * 1.6
    edge = np.minimum(np.minimum(x + 0.0, y + 2.0), h - 1 - y + 2.0)
    corner = np.minimum(np.hypot(x, y), np.hypot(x, h - 1 - y))
    edge = np.minimum(edge, corner * 0.62 - 9)
    d = edge - rag
    light = 0.90 + (n - 0.5) * 0.13 + (fib - 0.5) * 0.035
    light -= 0.30 * np.exp(-np.clip(d, 0, None) / 9) + 0.12 * np.exp(-np.clip(d, 0, None) / 46)
    light -= 0.20 * np.exp(-(w - 1 - x) / 20.0)       # the fold
    stain = np.abs(np.hypot(x - w * 0.70, y - h * 0.84) - 46 - noise(30) * 9)
    light -= 0.035 * np.exp(-(stain / 3.0) ** 2)
    col = np.stack([light * 250, light * 236 - (1 - light) * 20, light * 212 - (1 - light) * 46], 2)
    out = np.zeros((h, w, 4), np.uint8)
    out[..., :3] = np.clip(col, 0, 255)
    out[..., 3] = np.clip(d * 160 + 60, 0, 255) * (d > -0.4)
    path = os.path.join(TEX, 'gui', 'hollow_earth', 'leaf.png')
    os.makedirs(os.path.dirname(path), exist_ok=True)
    Image.fromarray(out).save(path)
    write(path + '.mcmeta', {'texture': {'blur': True, 'clamp': True}})


# ------------------------------------------------------------------------------------------------------------------ the items

def pixels(rows, colours):
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    for y, row in enumerate(rows):
        for x, c in enumerate(row):
            if c in colours:
                h = colours[c]
                img.putpixel((x, y), tuple(int(h[i:i + 2], 16) for i in (0, 2, 4)) + (255,))
    return img


SHEET = ['................',
         '...oooooooooo...',
         '..oabbbbbbbaco..',
         '..obbbbbbbbacco.',
         '..obiibiibbaooo.',
         '..obbbbbbbbbbno.',
         '..obiibibiibbno.',
         '..obbbriirbbbno.',
         '..obbribbirbbno.',
         '..obbibssbibbno.',
         '..obbibssbibbno.',
         '..obbribbirbbno.',
         '..obbbriirbbnno.',
         '...obbbbbbbnno..',
         '....oonoonoo....',
         '................']
SHEET_C = {'o': '4a2f2a', 'a': 'fff6dc', 'b': 'efdcb4', 'c': 'd9bd8a', 'n': 'cba878', 'i': '6b4240', 'r': 'a8323e', 's': 'f2566a'}

CASE = ['................',
        '.....oooooo.....',
        '...oohhhhmmoo...',
        '..ohhlffffdmmo..',
        '..ohlfFFFFfdmo..',
        '.ohlfFFFFFFfdmo.',
        '.ohfFFFFFFFFfmo.',
        '.ohfFFFFFFFFfmo.',
        '.ohfFFFFFFFFfmo.',
        '.omfFFFFFFFFfko.',
        '.omdfFFFFFFfdko.',
        '..omdfFFFFfdko..',
        '..ommddffddkko..',
        '...oommkkkkoo...',
        '.....oooooo.....',
        '................']
CASE_C = {'o': '2a1238', 'h': 'e6b8ff', 'm': '9a5ccf', 'k': '64309a', 'l': '3a1c52', 'd': '22102f', 'f': '351a49', 'F': '4a2463'}


def compass():
    """32 pictures of the needle, as the game's own compass has them (16: straight up)."""
    folder = os.path.join(TEX, 'item')
    for i in range(32):
        img = pixels(CASE, CASE_C)
        a = math.tau * (i - 16) / 32  # clockwise from straight up
        ux, uy = math.sin(a), -math.cos(a)
        seen = {}
        for k in range(-30, 41):
            t = k / 10
            x, y = int(math.floor(8 + ux * t)), int(math.floor(8 + uy * t))
            seen[(x, y)] = t
        for (x, y), t in seen.items():
            img.putpixel((x, y), (255, 214, 220, 255) if t > 3.1 else (255, 86, 110, 255) if t > 0.9 else (190, 34, 66, 255) if t > -0.4 else (150, 120, 178, 255))
        img.putpixel((8, 8), (255, 240, 250, 255))
        img.save(os.path.join(folder, f'rift_compass_{i:02d}.png'))
        write(os.path.join(A, 'models', 'item', f'rift_compass_{i:02d}.json'), {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'otherside:item/rift_compass_{i:02d}'}})
    over = [{'predicate': {'angle': 0.0}, 'model': 'otherside:item/rift_compass_16'}]
    for i in range(32):
        n = (17 + i) % 32
        over.append({'predicate': {'angle': (2 * i + 1) / 64}, 'model': f'otherside:item/rift_compass_{n:02d}'})
    write(os.path.join(A, 'models', 'item', 'rift_compass.json'), {'parent': 'minecraft:item/generated', 'textures': {'layer0': 'otherside:item/rift_compass_16'}, 'overrides': over})


def items():
    folder = os.path.join(TEX, 'item')
    pixels(SHEET, SHEET_C).save(os.path.join(folder, 'hollow_earth_sheet.png'))
    write(os.path.join(A, 'models', 'item', 'hollow_earth_sheet.json'), {'parent': 'minecraft:item/generated', 'textures': {'layer0': 'otherside:item/hollow_earth_sheet'}})
    compass()
    # the wings once roused: the same skins, violet, with Vesperite in the clasp
    im = Image.open(os.path.join(folder, 'bat_wings.png')).convert('RGBA')
    a = np.asarray(im).astype(float)
    red = a[..., 0] - a[..., 1] > 24
    v = a[..., :3].max(2)
    tint = np.stack([v * 0.66, v * 0.30, v * 1.06], 2)
    a[..., :3] = np.where(red[..., None], np.clip(tint + 12, 0, 255), a[..., :3])
    Image.fromarray(a.astype(np.uint8)).save(os.path.join(folder, 'bat_wings_roused.png'))
    # the same on one's back: what is red turns violet, a little brighter; bones and claws stay as they are
    worn = np.asarray(Image.open(os.path.join(A, 'textures', 'entity', 'bat_wings.png')).convert('RGBA')).astype(float)
    r, g_, b = worn[..., 0], worn[..., 1], worn[..., 2]
    red = np.clip((r - np.maximum(g_, b)) / np.maximum(r, 1) * 1.8 - 0.35, 0, 1)[..., None]
    violet = np.stack([r * 0.66 + 10, g_ * 0.8 + r * 0.16, r * 1.08 + 26], -1)
    worn[..., :3] = np.clip(worn[..., :3] * (1 - red) + violet * red, 0, 255)
    Image.fromarray(worn.astype(np.uint8)).save(os.path.join(A, 'textures', 'entity', 'bat_wings_roused.png'))
    write(os.path.join(A, 'models', 'item', 'bat_wings_roused.json'), {'parent': 'minecraft:item/generated', 'textures': {'layer0': 'otherside:item/bat_wings_roused'}})
    write(os.path.join(A, 'models', 'item', 'bat_wings.json'), {'parent': 'minecraft:item/generated', 'textures': {'layer0': 'otherside:item/bat_wings'},
                                                               'overrides': [{'predicate': {'otherside:roused': 1}, 'model': 'otherside:item/bat_wings_roused'}]})


def data():
    bench = os.path.join(D, 'recipe', 'bench')
    write(os.path.join(bench, 'bat_wings_roused.json'), {'type': 'otherside:soul_bench', 'ingredients': [
        {'item': 'otherside:bat_wings', 'count': 1}, {'item': 'otherside:vesperite', 'count': 12}], 'result': {'id': 'otherside:bat_wings', 'count': 1, 'components': {'otherside:roused': True}}})
    write(os.path.join(bench, 'rift_compass.json'), {'type': 'otherside:soul_bench', 'ingredients': [
        {'item': 'minecraft:compass', 'count': 1}, {'item': 'otherside:soul', 'count': 2}, {'item': 'otherside:vesperite', 'count': 1}], 'result': {'id': 'otherside:rift_compass', 'count': 1}})


TEXTS = {
    'item.otherside.bat_wings.name_roused': ('Asas de Morcego Despertas', 'Roused Bat Wings'),
    'item.otherside.bat_wings.desc': ('Equipe nas Costas, no painel de acessórios do inventário', 'Worn on the Back, in the accessory panel of the inventory'),
    'item.otherside.bat_wings.desc2': ('No ar, aperte %s para planar como com uma elytra (de novo para parar)', 'In the air, press %s to glide as with an elytra (again to stop)'),
    'item.otherside.bat_wings.desc2_roused': ('Pule duas vezes para voar, sem limite de tempo. No ar, %s plana, ganhando velocidade a cada batida', 'Jump twice to fly, with no limit of time. In the air, %s glides, faster with every beat'),
    'item.otherside.bat_wings.asleep': ('Só planam. Com 12 Vesperitas na Bancada das Almas, voam', 'They only glide. With 12 Vesperite at the Soul Bench, they fly'),
    'item.otherside.bat_wings.roused': ('Despertas com Vesperita: voam', 'Roused with Vesperite: they fly'),
    'item.otherside.rift_compass': ('Bússola da Fenda', 'Rift Compass'),
    'item.otherside.rift_compass.desc': ('Aponta para a Fenda Rubra mais próxima. Use para saber a distância', 'Points to the nearest Crimson Rift. Use it to know how far'),
    'message.otherside.rift_compass.far': ('Fenda Rubra a %s blocos', 'Crimson Rift %s blocks away'),
    'message.otherside.rift_compass.back': ('Fenda de volta a %s blocos', 'The rift back is %s blocks away'),
    'message.otherside.rift_compass.looking': ('A agulha ainda procura...', 'The needle is still searching...'),
    'message.otherside.rift_compass.none': ('Nenhuma Fenda ao alcance deste mundo.', 'No rift within reach in this world.'),
    'item.otherside.hollow_earth_sheet': ('Folha da Terra Oca', 'Sheet of the Hollow Earth'),
    'item.otherside.hollow_earth_sheet.desc': ('Duas folhas arrancadas de um livro, numa escrita que não é deste lado', 'Two leaves torn from a book, in a script that is not of this side'),
    'screen.otherside.hollow_earth.hint': ('Segure SHIFT para decifrar', 'Hold SHIFT to decipher'),
    'screen.otherside.hollow_earth.turn': ('Clique para virar', 'Click to turn'),
    'hollow_earth.otherside.title1': ('A Terra Oca', 'The Hollow Earth'),
    'hollow_earth.otherside.text1': ('Chamam de chão o que é só uma casca. Debaixo dela há outro céu.|Medi a rocha de poço em poço. Ela esquenta, fica rubra, e então acaba. Do outro lado da pedra corre água e crescem árvores.|'
                                     'Quem vive lá anda com os pés virados para os nossos.',
                                     'What they call the ground is but a shell. Under it there is another sky.|I measured the rock from well to well. It grows warm, then red, and then it ends. Beyond the stone water runs and trees grow.|'
                                     'Those who live there walk with their feet against ours.'),
    'hollow_earth.otherside.fig1': ('A terra cortada ao meio', 'The earth cut in half'),
    'hollow_earth.otherside.north': ('Abertura norte', 'North opening'),
    'hollow_earth.otherside.south': ('Abertura sul', 'South opening'),
    'hollow_earth.otherside.crust': ('Casca', 'Shell'),
    'hollow_earth.otherside.sun': ('Sol de dentro', 'Inner sun'),
    'hollow_earth.otherside.lands': ('Terras', 'Lands'),
    'hollow_earth.otherside.title2': ('As Entradas', 'The Ways In'),
    'hollow_earth.otherside.text2': ('Os velhos mapas põem as entradas nos polos. Procurei. Só achei gelo.|A casca rachou onde as bétulas são violeta. Ali um buraco de luz desce sem fim. Quem cai nele não morre: sai do outro lado, caindo do céu.',
                                     'The old maps set the ways in at the poles. I looked. I found only ice.|The shell cracked where the birches are violet. There a hole of light goes down without end. Who falls in it does not die: they come out on the other side, falling from the sky.'),
    'hollow_earth.otherside.title3': ('O Éden Rubro', 'The Crimson Eden'),
    'hollow_earth.otherside.text3': ('Lá o sol não se põe. No brejo a água ferve e os bichos cospem brasa.|Escrevo na língua de lá, para que só leia quem já desceu.',
                                     'There the sun does not set. In the fen the water boils and the beasts spit embers.|I write in their tongue, so that only those who went down may read.'),
}


def texts():
    for i, lang in enumerate(('pt_br', 'en_us')):
        path = os.path.join(A, 'lang', lang + '.json')
        table = json.load(open(path, encoding='utf-8'))
        for key, both in TEXTS.items():
            table[key] = both[i]
        write(path, table)


if __name__ == '__main__':
    if sys.argv[1:2] == ['glyphs']:
        glyphs(sys.argv[2])
    font()
    section()
    pole()
    rift()
    paper()
    items()
    data()
    texts()
