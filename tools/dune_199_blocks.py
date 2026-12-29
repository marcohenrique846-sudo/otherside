"""1.99.0: the blocks of the Pyramid of the Sun, drawn pixel by pixel: bricks, carved signs (four), trim, floor, pillar, lamp, the
Sand Seal (moving light) and the Sun Throne; with their models, states, loot, recipes and tags.
Run at the root: python tools/dune_199_blocks.py [preview.png]"""
import json
import os
import sys

from PIL import Image

ROOT = 'src/main/resources/'
ASSETS, DATA = ROOT + 'assets/otherside/', ROOT + 'data/otherside/'

# shadow to light; the shadows lean to violet, the lights to yellow
SAND = ['#4b2f35', '#7d5440', '#a87a4e', '#c99c63', '#e0bb7c', '#f0d69b', '#fbebbd']
GOLD = ['#5a2418', '#96501c', '#cc8022', '#f0ae38', '#fcd764', '#fff6b4']
TEAL = ['#12283f', '#17505e', '#1f7c7c', '#3cab9c', '#84dcc0']
LAPIS = ['#1b1c50', '#28388c', '#3f62c4', '#76a0ee']


def rgb(c):
    return tuple(int(c[i:i + 2], 16) for i in (1, 3, 5)) + (255,)


class Art:
    def __init__(self, w=16, h=16, fill=None):
        self.im = Image.new('RGBA', (w, h), rgb(fill) if fill else (0, 0, 0, 0))
        self.w, self.h = w, h

    def set(self, x, y, c):
        self.im.putpixel((x % self.w, y % self.h), rgb(c))

    def rect(self, x0, y0, x1, y1, c):
        for x in range(x0, x1 + 1):
            for y in range(y0, y1 + 1):
                self.set(x, y, c)

    def stone(self, x0, y0, x1, y1, base=4, pal=SAND, chips=()):
        """A dressed stone: lit from above, its foot in shade; chips: (x, y, w) worn places."""
        self.rect(x0, y0, x1, y1, pal[base])
        self.rect(x0, y0, x1, y0, pal[min(base + 1, len(pal) - 1)])
        self.rect(x0, y1, x1, y1, pal[base - 1])
        self.set(x1, y0, pal[base])
        self.set(x0, y1, pal[base - 2])
        for x, y, w in chips:
            self.rect(x, y, x + w - 1, y, pal[base - 1])
            self.rect(x, y + 1, x + max(1, w - 1) - 1, y + 1, pal[min(base + 1, len(pal) - 1)])

    def map(self, x, y, rows, key):
        for j, row in enumerate(rows):
            for i, c in enumerate(row):
                if c in key:
                    self.set(x + i, y + j, key[c])

    def carve(self, x, y, rows, pal=SAND, deep=1, lit=6):
        """Signs cut into the stone: dark in the cut, light on its lower lip."""
        cells = {(i, j) for j, row in enumerate(rows) for i, c in enumerate(row) if c != '.'}
        for i, j in cells:
            if (i, j + 1) not in cells:
                self.set(x + i, y + j + 1, pal[lit])
        for j, row in enumerate(rows):
            for i, c in enumerate(row):
                if c == '#':
                    self.set(x + i, y + j, pal[deep] if (i, j - 1) in cells else pal[deep - 1])
                elif c == 't':
                    self.set(x + i, y + j, TEAL[2] if (i, j - 1) in cells else TEAL[1])
                elif c == 'g':
                    self.set(x + i, y + j, GOLD[3] if (i, j - 1) in cells else GOLD[1])
                elif c == 'l':
                    self.set(x + i, y + j, LAPIS[2] if (i, j - 1) in cells else LAPIS[1])


def bricks():
    a = Art(fill=SAND[2])
    a.stone(0, 0, 14, 6, 4, chips=((3, 3, 3), (10, 4, 2)))
    a.stone(8, 8, 15, 14, 4, chips=((11, 11, 3),))
    a.stone(0, 8, 6, 14, 5, chips=((1, 11, 2),))
    # the joint, darker under the stones
    for x in range(16):
        a.set(x, 7, SAND[1] if x % 5 else SAND[2])
        a.set(x, 15, SAND[1] if (x + 2) % 6 else SAND[2])
    for y in range(7):
        a.set(15, y, SAND[2])
        a.set(7, y + 8, SAND[2])
    return a.im


SIGNS = {
    'ankh': ['..##..', '.#..#.', '.#..#.', '..##..', '######', '..##..', '..##..', '..##..', '..##..'],
    'eye': ['.######.', '#..tt..#', '#.tggt.#', '.######.', '..#..#..', '..#...##', '.##.....'],
    'bird': ['..##....', '.#g##...', '#.###...', '..####..', '..#tt##.', '..#ttt##', '...###.#', '...#.#..', '..##.##.'],
    'scarab': ['..gg..', '.#gg#.', '#.##.#', '.tttt.', '#tttt#', '.tttt.', '#.tt.#', '.#..#.'],
    'water': ['#...#...', '.#.#.#.#', '..#...#.', '........', 'l...l...', '.l.l.l.l', '..l...l.'],
    'sun': ['..gg..', '.gggg.', 'gggggg', 'gggggg', '.gggg.', '..gg..', '......', '#.##.#'],
    'reed': ['.#..#.', '##.##.', '##.##.', '.#..#.', '.#..#.', '.#..#.', '.#..#.', '.#..#.', '######'],
    'snake': ['.##.....', '#..#....', '...#....', '..#...#.', '.#...#.#', '.#..#..#', '..##....'],
}


def glyphs(left, right):
    a = Art(fill=SAND[4])
    # a course of gold over it and under it
    for y, row in ((0, 1), (1, 3), (2, 0), (13, 0), (14, 4), (15, 2)):
        pass
    a.rect(0, 0, 15, 0, GOLD[4])
    a.rect(0, 1, 15, 1, GOLD[2])
    a.rect(0, 2, 15, 2, SAND[1])
    a.rect(0, 3, 15, 3, SAND[5])
    a.rect(0, 13, 15, 13, SAND[3])
    a.rect(0, 14, 15, 14, GOLD[3])
    a.rect(0, 15, 15, 15, GOLD[1])
    for x in (3, 4, 11, 12):
        a.set(x, 0, GOLD[5])
    for x, name in ((0, left), (8, right)):
        rows = SIGNS[name]
        w, h = max(map(len, rows)), len(rows)
        a.carve(x + (8 - w) // 2, 4 + (9 - h) // 2, rows)
    return a.im


def trim():
    a = Art(fill=TEAL[2])
    a.rect(0, 0, 15, 0, GOLD[4]); a.rect(0, 1, 15, 1, GOLD[2]); a.rect(0, 2, 15, 2, GOLD[0])
    a.rect(0, 13, 15, 13, GOLD[4]); a.rect(0, 14, 15, 14, GOLD[2]); a.rect(0, 15, 15, 15, GOLD[0])
    # lotus petals: turquoise and lapis by turns, each lit on its left
    for k in range(4):
        pal = TEAL if k % 2 == 0 else LAPIS + ['#a8c8f8']
        x = k * 4
        shape = ['.##.', '####', '####', '####', '####', '####', '####', '.##.', '.##.', '....']
        a.rect(x, 3, x + 3, 12, SAND[4] if k % 2 == 0 else SAND[5])
        for j, row in enumerate(shape):
            for i, c in enumerate(row):
                if c == '#':
                    a.set(x + i, 3 + j, pal[4 if j == 0 else 3 if i == 0 or i == 1 and row[0] == '.' else 1 if i == 3 or j > 6 else 2])
        a.set(x + 1, 12, GOLD[3]); a.set(x + 2, 12, GOLD[2])
    return a.im


def tile():
    a = Art(fill=SAND[4])
    a.stone(0, 0, 15, 15, 4)
    for i in range(16):
        a.set(i, 0, SAND[5]); a.set(0, i, SAND[5]); a.set(i, 15, SAND[2]); a.set(15, i, SAND[2])
    # a star of turquoise in gold
    for y in range(16):
        for x in range(16):
            d = abs(x - 7.5) + abs(y - 7.5)
            if d <= 6:
                up = (y < 8) + (x < 8)
                a.set(x, y, GOLD[4] if d > 5 and up else GOLD[2] if d > 5 else TEAL[3] if d > 3 and up == 2 else TEAL[1] if d > 3 and up == 0 else TEAL[2] if d > 1 else GOLD[4])
    for x, y in ((2, 2), (13, 2), (2, 13), (13, 13)):
        a.set(x, y, GOLD[3]); a.set(x + (1 if x < 8 else -1), y, GOLD[2]); a.set(x, y + (1 if y < 8 else -1), GOLD[2])
    a.rect(4, 13, 6, 13, SAND[3]); a.rect(10, 2, 11, 2, SAND[3])
    return a.im


def pillar():
    a = Art(fill=SAND[4])
    # a bundle of reeds
    for k in range(4):
        for i, s in enumerate((5, 6, 4, 2)):
            a.rect(k * 4 + i, 0, k * 4 + i, 15, SAND[s])
    # bound, with gold and turquoise
    a.rect(0, 6, 15, 6, SAND[1]); a.rect(0, 11, 15, 11, SAND[1])
    for x in range(16):
        a.set(x, 7, GOLD[5 if x % 4 == 1 else 4]); a.set(x, 8, TEAL[3 if x % 4 < 2 else 2]); a.set(x, 9, TEAL[2 if x % 4 < 2 else 1]); a.set(x, 10, GOLD[2 if x % 4 != 1 else 3])
    end = Art(fill=SAND[4])
    end.stone(0, 0, 15, 15, 4)
    for y in range(16):
        for x in range(16):
            d = max(abs(x - 7.5), abs(y - 7.5))
            r = ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5
            if d < 7 and r < 6.6:
                end.set(x, y, SAND[2] if r > 5.6 else GOLD[4] if 4.4 < r and y < 8 else GOLD[2] if 4.4 < r else SAND[5] if r > 2.6 else TEAL[2] if r > 1.2 else GOLD[4])
    return a.im, end.im


def lamp():
    a = Art(fill=GOLD[2])
    a.stone(0, 0, 15, 15, 3, GOLD)
    a.rect(0, 0, 0, 15, GOLD[4]); a.rect(15, 1, 15, 15, GOLD[1]); a.rect(1, 15, 15, 15, GOLD[1])
    hot = ['#ffb030', '#ffd050', '#ffe98a', '#fffbd8']
    for y in range(16):
        for x in range(16):
            dx, dy = x - 7.5, y - 7.5
            r = (dx * dx + dy * dy) ** 0.5
            if r < 5.8:
                a.set(x, y, hot[0] if r > 4.9 else hot[1] if r > 3.8 else hot[2] if r > 2.2 else hot[3])
            elif r < 6.8:
                a.set(x, y, GOLD[0])
    for x, y in ((1, 1), (14, 1), (1, 14), (14, 14)):
        a.set(x, y, TEAL[3]); a.set(x + (1 if x < 8 else -1), y, TEAL[2]); a.set(x, y + (1 if y < 8 else -1), TEAL[2])
    return a.im


def seal():
    """Sand held shut: a scarab under the sun, round which the light runs (16 frames)."""
    base = Art(fill=SAND[3])
    base.stone(0, 0, 15, 15, 3)
    # the sand, in ripples
    for y, x, w in ((2, 1, 4), (2, 11, 3), (5, 0, 2), (6, 13, 3), (9, 1, 1), (12, 0, 3), (13, 12, 3)):
        base.rect(x, y, x + w - 1, y, SAND[4]); base.rect(x, y + 1, x + w - 1, y + 1, SAND[2])
    base.carve(4, 1, ['..####..', '.#gggg#.', '.#gggg#.', '..####..', '#..##..#', '.##tt##.', '#.tttt.#', '.#tttt#.', '#.tttt.#', '.#.tt.#.', '#..##..#'], lit=5)
    ring = [(x, 0) for x in range(16)] + [(15, y) for y in range(1, 16)] + [(x, 15) for x in range(14, -1, -1)] + [(0, y) for y in range(14, 0, -1)]
    frames = 15
    out = Image.new('RGBA', (16, 16 * frames))
    for f in range(frames):
        a = Art(); a.im = base.im.copy()
        for i, (x, y) in enumerate(ring):
            k = min((i - f * 2) % 30, (f * 2 - i) % 30)
            a.set(x, y, GOLD[5] if k < 1 else GOLD[4] if k < 3 else GOLD[3] if k < 5 else GOLD[1])
        glow = [2, 2, 3, 3, 4, 4, 5, 5, 5, 4, 4, 3, 3, 2, 2][f]
        for x in range(6, 10):
            for y in (2, 3):
                a.set(x, y, GOLD[min(5, glow + (1 if x in (6, 7) and y == 2 else 0))])
        out.paste(a.im, (0, 16 * f))
    return out


# --- the throne: boxes in a block's pixels (its middle at 8, 8; it looks to +z), each with the picture it wears

THRONE = [
    # x0 y0 z0 x1 y1 z1, picture
    (-3, 0, -1, 19, 2, 13, 'plinth'),
    (0, 2, 0, 16, 6.5, 11.5, 'seat'),
    (2.5, 6.5, 2, 13.5, 7.5, 11, 'cushion'),
    (-1, 2, 0, 2.5, 12.5, 12, 'arm'), (13.5, 2, 0, 17, 12.5, 12, 'arm'),
    (-1.5, 12.5, -0.5, 3, 14, 12.5, 'rest'), (13, 12.5, -0.5, 17.5, 14, 12.5, 'rest'),
    (-0.5, 9, 12.5, 2, 13, 14, 'head'), (14, 9, 12.5, 16.5, 13, 14, 'head'),
    (0.5, 6.5, -0.5, 15.5, 27, 1.5, 'back'),
    (-1, 6.5, -1, 0.5, 28, 2, 'post'), (15.5, 6.5, -1, 17, 28, 2, 'post'),
    (-1.5, 28, -1.5, 1, 30, 2.5, 'tip'), (15, 28, -1.5, 17.5, 30, 2.5, 'tip'),
    (3, 26, -1, 13, 32, 1, 'sun'),
    (-7, 24, -0.8, 3, 31, 0.8, 'wing'), (13, 24, -0.8, 23, 31, 0.8, 'wingr'),
]


def throne():
    """One 64 x 64 sheet: where each picture is, in its pixels."""
    t = Art(64, 64)
    at = {}

    def put(name, x, y, im):
        t.im.paste(im, (x, y))
        at[name] = (x, y, im.width, im.height)

    b = Art(16, 16); b.im = bricks(); put('plinth', 0, 0, b.im)
    s = Art(16, 16, SAND[4])
    s.stone(0, 0, 15, 15, 4)
    s.rect(0, 0, 15, 0, GOLD[4]); s.rect(0, 1, 15, 1, GOLD[2]); s.rect(0, 14, 15, 14, GOLD[3]); s.rect(0, 15, 15, 15, GOLD[1])
    for k in range(4):
        s.rect(k * 4, 2, k * 4, 13, SAND[2]); s.rect(k * 4 + 1, 2, k * 4 + 1, 13, SAND[5])
        s.rect(k * 4 + 2, 4, k * 4 + 2, 11, TEAL[2]); s.rect(k * 4 + 3, 4, k * 4 + 3, 11, TEAL[1])
    put('seat', 16, 0, s.im)
    c = Art(16, 16, LAPIS[1])
    c.rect(0, 0, 15, 15, LAPIS[2]); c.rect(1, 1, 14, 2, LAPIS[3]); c.rect(0, 12, 15, 15, LAPIS[1])
    for i in range(16):
        c.set(i, 0, GOLD[4]); c.set(i, 15, GOLD[2]); c.set(0, i, GOLD[4]); c.set(15, i, GOLD[2])
    for x, y in ((4, 5), (11, 5), (4, 10), (11, 10)):
        c.set(x, y, GOLD[4]); c.set(x, y + 1, LAPIS[0]); c.set(x - 1, y, LAPIS[3])
    put('cushion', 32, 0, c.im)
    m = Art(16, 16, SAND[4])
    m.stone(0, 0, 15, 15, 4)
    for i in range(16):
        m.set(i, 0, GOLD[4]); m.set(i, 15, GOLD[1]); m.set(0, i, GOLD[4]); m.set(15, i, GOLD[2])
    m.rect(2, 2, 13, 13, SAND[3]); m.rect(2, 13, 13, 13, SAND[5]); m.rect(2, 2, 13, 2, SAND[1]); m.rect(2, 2, 2, 13, SAND[2])
    m.carve(4, 4, SIGNS['eye'])
    put('arm', 48, 0, m.im)
    g = Art(16, 16, GOLD[3])
    g.stone(0, 0, 15, 15, 3, GOLD); g.rect(1, 1, 5, 2, GOLD[5]); g.rect(0, 11, 15, 14, GOLD[2]); g.rect(7, 5, 9, 5, GOLD[2])
    put('rest', 0, 16, g.im); at['tip'] = at['post'] = at['rest']
    h = Art(8, 8, GOLD[3])
    h.map(0, 0, ['tttttttt', 'tGGGGGGt', 'tGkGGkGt', 'tGGHHGGt', 'tgGHHGgt', 'tggnnggt', 'TggGGggT', 'TTggggTT'],
          {'t': TEAL[3], 'T': TEAL[1], 'G': GOLD[4], 'g': GOLD[2], 'H': GOLD[5], 'n': GOLD[0], 'k': '#2a1020'})
    put('head', 16, 16, h.im)
    # the back: she who holds the sun, between two pillars of signs
    k = Art(16, 32, SAND[4])
    k.rect(0, 0, 15, 31, SAND[3])
    for i in range(32):
        k.set(0, i, GOLD[2]); k.set(15, i, GOLD[1]); k.set(1, i, SAND[1]); k.set(14, i, SAND[5])
    k.rect(0, 0, 15, 0, GOLD[4]); k.rect(1, 1, 14, 1, SAND[1])
    k.carve(5, 3, SIGNS['sun'][:6])
    k.carve(2, 10, ['#....##....#', '##..#gg#..##', 'ttt.####.ttt', '.tttt##tttt.', '..ll.##.ll..', '....####....', '....#gg#....', '....####....', '....#..#....', '...##..##...'])
    k.carve(3, 22, SIGNS['water'])
    k.carve(11, 22, ['#', '#', '#', '#', '#', '#', '#'])
    put('back', 24, 16, k.im)
    u = Art(16, 16, GOLD[2])
    for y in range(16):
        for x in range(16):
            r = ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5
            if r < 7.9:
                up = x + y < 13
                u.set(x, y, GOLD[1] if r > 6.9 and not up else GOLD[4] if r > 6.9 else '#c8401c' if r > 5.6 else '#ee6a22' if r > 4 and not up else '#ff9a30' if r > 2.4 else '#ffcf58')
    put('sun', 40, 16, u.im)
    w = Art(16, 12)
    for j in range(12):
        for i in range(16):
            # feathers: from the root (right) out and down, in three rows
            reach = 15 - max(0, j - 2) * 1.35
            if 15 - i <= reach:
                row = 0 if j < 3 else 1 if j < 7 else 2
                pal = [GOLD[2:], TEAL, LAPIS + ['#a8c8f8']][row]
                f = (i + j) % 3
                w.set(i, j, GOLD[4] if j == 0 else pal[3 if f == 0 else 2 if f == 1 else 1])
    put('wing', 0, 48, w.im)
    put('wingr', 16, 48, w.im.transpose(Image.FLIP_LEFT_RIGHT))
    elements = []
    for x0, y0, z0, x1, y1, z1, name in THRONE:
        ax, ay, aw, ah = at[name]
        dx, dy, dz = x1 - x0, y1 - y0, z1 - z0
        whole = name in ('head', 'back', 'sun', 'wing', 'wingr', 'cushion', 'arm')
        faces = {}
        for face, (fw, fh) in {'north': (dx, dy), 'south': (dx, dy), 'east': (dz, dy), 'west': (dz, dy), 'up': (dx, dz), 'down': (dx, dz)}.items():
            broad = {'arm': ('east', 'west'), 'cushion': ('up',)}.get(name, ('north', 'south'))
            if whole and face in broad:
                uv = [ax, ay, ax + aw, ay + ah]
                if name in ('wing', 'wingr') and face == 'north':
                    uv = [ax + aw, ay, ax, ay + ah]
            elif name in ('wing', 'wingr', 'sun'):
                uv = [0, 16, min(16, fw), 16 + min(16, max(1, fh))]
            elif name in ('head',):
                uv = [1, 24, 3, 28]
            else:
                uw, uh = min(aw, max(1, fw)), min(ah, max(1, fh))
                uv = [ax, ay, ax + uw, ay + uh]
            faces[face] = {'uv': [round(v / 4, 4) for v in uv], 'texture': '#all'}
        elements.append({'from': [x0, y0, z0], 'to': [x1, y1, z1], 'faces': faces})
    model = {'parent': 'minecraft:block/block', 'textures': {'all': 'otherside:block/sun_throne', 'particle': 'otherside:block/dune_bricks'}, 'elements': elements,
             'display': {'gui': {'rotation': [22, 215, 0], 'translation': [0, -3.4, 0], 'scale': [0.42, 0.42, 0.42]}, 'ground': {'translation': [0, 2, 0], 'scale': [0.2, 0.2, 0.2]},
                         'fixed': {'translation': [0, -4, 0], 'scale': [0.4, 0.4, 0.4]}, 'thirdperson_righthand': {'rotation': [75, 45, 0], 'translation': [0, 1.5, 0], 'scale': [0.25, 0.25, 0.25]},
                         'firstperson_righthand': {'rotation': [0, 45, 0], 'translation': [0, 0, 0], 'scale': [0.25, 0.25, 0.25]}}}
    return t.im, model


def write(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    if isinstance(data, Image.Image):
        data.save(path)
    else:
        with open(path, 'w', encoding='utf8', newline='\n') as f:
            json.dump(data, f, ensure_ascii=False, indent=2)
            f.write('\n')


CUBES = ['dune_bricks', 'dune_glyphs', 'dune_trim', 'dune_tile', 'dune_pillar', 'dune_lamp']
PAIRS = [('ankh', 'eye'), ('bird', 'water'), ('scarab', 'reed'), ('sun', 'snake')]


def main():
    tex = {'dune_bricks': bricks(), 'dune_trim': trim(), 'dune_tile': tile(), 'dune_lamp': lamp(), 'sand_seal': seal()}
    tex['dune_pillar'], tex['dune_pillar_top'] = pillar()
    for i, pair in enumerate(PAIRS):
        tex['dune_glyphs_%d' % i] = glyphs(*pair)
    tex['sun_throne'], model = throne()
    for name, im in tex.items():
        write(ASSETS + 'textures/block/%s.png' % name, im)
    write(ASSETS + 'textures/block/sand_seal.png.mcmeta', {'animation': {'frametime': 3, 'interpolate': True}})

    all_of = lambda t: {'parent': 'minecraft:block/cube_all', 'textures': {'all': 'otherside:block/' + t}}
    for name in ('dune_bricks', 'dune_lamp', 'sand_seal'):
        write(ASSETS + 'models/block/%s.json' % name, all_of(name))
    for name, side, end in (('dune_trim', 'dune_trim', 'dune_bricks'), ('dune_tile', 'dune_bricks', 'dune_tile')):
        write(ASSETS + 'models/block/%s.json' % name, {'parent': 'minecraft:block/cube_bottom_top', 'textures': {'top': 'otherside:block/' + end, 'bottom': 'otherside:block/' + end, 'side': 'otherside:block/' + side}})
    for i in range(4):
        write(ASSETS + 'models/block/dune_glyphs_%d.json' % i, {'parent': 'minecraft:block/cube_bottom_top', 'textures': {'top': 'otherside:block/dune_bricks', 'bottom': 'otherside:block/dune_bricks', 'side': 'otherside:block/dune_glyphs_%d' % i}})
    write(ASSETS + 'models/block/dune_pillar.json', {'parent': 'minecraft:block/cube_column', 'textures': {'end': 'otherside:block/dune_pillar_top', 'side': 'otherside:block/dune_pillar'}})
    write(ASSETS + 'models/block/dune_pillar_horizontal.json', {'parent': 'minecraft:block/cube_column_horizontal', 'textures': {'end': 'otherside:block/dune_pillar_top', 'side': 'otherside:block/dune_pillar'}})
    write(ASSETS + 'models/block/sun_throne.json', model)

    for name in ('dune_bricks', 'dune_trim', 'dune_tile', 'dune_lamp'):
        write(ASSETS + 'blockstates/%s.json' % name, {'variants': {'': {'model': 'otherside:block/' + name}}})
    write(ASSETS + 'blockstates/dune_glyphs.json', {'variants': {'': [{'model': 'otherside:block/dune_glyphs_%d' % i} for i in range(4)]}})
    write(ASSETS + 'blockstates/dune_pillar.json', {'variants': {'axis=y': {'model': 'otherside:block/dune_pillar'}, 'axis=x': {'model': 'otherside:block/dune_pillar_horizontal', 'x': 90, 'y': 90}, 'axis=z': {'model': 'otherside:block/dune_pillar_horizontal', 'x': 90}}})
    write(ASSETS + 'blockstates/sun_throne.json', {'variants': {'facing=' + f: ({'model': 'otherside:block/sun_throne', 'y': y} if y else {'model': 'otherside:block/sun_throne'}) for f, y in (('south', 0), ('west', 90), ('north', 180), ('east', 270))}})
    for name in CUBES + ['sun_throne']:
        write(ASSETS + 'models/item/%s.json' % name, {'parent': 'otherside:block/' + ('dune_glyphs_0' if name == 'dune_glyphs' else name)})

    for name in CUBES:
        write(DATA + 'loot_table/blocks/%s.json' % name, {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': 'otherside:' + name}], 'conditions': [{'condition': 'minecraft:survives_explosion'}]}]})

    def recipe(name, count, pattern, key):
        write(DATA + 'recipe/%s.json' % name, {'type': 'minecraft:crafting_shaped', 'category': 'building', 'pattern': pattern, 'key': {k: {'item': v} for k, v in key.items()}, 'result': {'id': 'otherside:' + name, 'count': count}})
    recipe('dune_bricks', 4, ['SS', 'SS'], {'S': 'minecraft:cut_sandstone'})
    recipe('dune_glyphs', 4, ['BB', 'BB'], {'B': 'otherside:dune_bricks'})
    recipe('dune_trim', 8, ['BBB', 'TGL', 'BBB'], {'B': 'otherside:dune_bricks', 'T': 'minecraft:cyan_dye', 'G': 'minecraft:gold_ingot', 'L': 'minecraft:lapis_lazuli'})
    recipe('dune_tile', 8, ['BBB', 'BTB', 'BBB'], {'B': 'otherside:dune_bricks', 'T': 'minecraft:cyan_dye'})
    recipe('dune_pillar', 2, ['B', 'B'], {'B': 'otherside:dune_bricks'})
    recipe('dune_lamp', 4, ['BGB', 'GTG', 'BGB'], {'B': 'otherside:dune_bricks', 'G': 'minecraft:gold_ingot', 'T': 'minecraft:glowstone'})

    if len(sys.argv) > 1:
        names = [n for n in tex if n != 'sun_throne']
        k = 8
        sheet = Image.new('RGBA', (len(names) * 16 * k * 2 // 2 + 0, 0 + 48 * k // 1 + 64 * 8), (40, 40, 48, 255))
        for i, n in enumerate(names):
            im = tex[n].crop((0, 0, 16, 16))
            grid = Image.new('RGBA', (32, 32))
            for a in range(2):
                for b in range(2):
                    grid.paste(im, (a * 16, b * 16))
            sheet.paste(grid.resize((15 * k, 15 * k), 0) if False else im.resize((15 * k, 15 * k), 0), (i * 16 * k, 0))
            sheet.paste(grid.resize((32 * 4 - 8, 32 * 4 - 8), 0), (i * 16 * k, 16 * k))
        t = tex['sun_throne'].resize((512, 512), 0)
        sheet.paste(t, (0, 36 * k), t)
        sheet.save(sys.argv[1])


if __name__ == '__main__':
    main()
