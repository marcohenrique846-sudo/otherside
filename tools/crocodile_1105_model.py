#!/usr/bin/env python3
"""1.105.0: the crocodile, after Marco's sheet (F:/Mod/assets/CrocodiloReferencia.webp, six views on black): its boxes, and its skin with the
colours read off the sheet's side, front and top views, texel by texel where nothing stands before them. The red one of the Crimson Eden is
the same skin in embers. A texel is a unit (16 to a block). Then crocodile_1105_model.js inside Blockbench, and
    python tools/bbmodel_to_java.py blockbench/crocodile.bbmodel Crocodile crocodile"""
import colorsys

from mob_model import *

SHEET = Image.open('F:/Mod/assets/CrocodiloReferencia.webp').convert('RGB')
SAND = ['#6d5c34', '#857241', '#9c8a50', '#b3a263', '#c5b573', '#d5c88a']
GREEN = ['#2f321b', '#3c4122', '#4a5129', '#5a6433', '#6b773c', '#7e8a46', '#949c52', '#a9ab5d']
TOOTH = ['#b9a98f', '#d8cdbb', '#ece6da']
MOUTH = ['#33231a', '#4a3424', '#63482f', '#7d5d3b']


def side_of(ox, oy, lift):
    """Reads a grid of texels off a rectangle of the sheet, given in fourfold pixels from (ox, oy)."""
    def read(x0, y0, x1, y1, cols, rows):
        out = []
        for j in range(rows):
            line = []
            for i in range(cols):
                a, b = x0 + (x1 - x0) * (i + 0.28) / cols, x0 + (x1 - x0) * (i + 0.72) / cols
                c, d = y0 + (y1 - y0) * (j + 0.28) / rows, y0 + (y1 - y0) * (j + 0.72) / rows
                got = [SHEET.getpixel((int(ox + a / 4 + (b - a) / 4 * u / 4), int(oy + c / 4 + (d - c) / 4 * v / 4))) for u in range(5) for v in range(5)]
                line.append('#%02x%02x%02x' % tuple(min(255, round(sorted(p[k] for p in got)[12] * lift)) for k in range(3)))
            out.append(line)
        return out
    return read


side = side_of(465, 140, 1.22)
front = side_of(1050, 95, 1.3)

BODY = side(678, 132, 1410, 407, 22, 8)
for j in range(8):                                                     # (behind the legs: what is seen beside them)
    for i in range(22):
        if 1 <= i <= 6 and j >= 3:
            BODY[j][i] = BODY[j][7 + (i * 2 + j) % 8]
        if i >= 15 and j >= 2:
            BODY[j][i] = BODY[j][7 + (i * 3 + j) % 8]
TAIL = [side(1414, 167, 1652, 375, 7, 6), side(1656, 170, 1858, 367, 6, 6), side(1864, 182, 2060, 343, 6, 5), side(2066, 232, 2220, 327, 5, 3)]
HEAD = side(382, 142, 690, 248, 9, 3)
NECK = side(592, 142, 678, 392, 3, 7)
SNOUT = [side(45, 168, 145, 268, 3, 3), side(145, 180, 212, 268, 2, 3), side(212, 177, 382, 270, 5, 3)]
JAW = [side(45, 268, 212, 333, 5, 2), side(212, 270, 385, 338, 5, 2)]
CHEEK = side(387, 248, 590, 368, 6, 4)
LEG = side(725, 264, 852, 500, 4, 7)
THIGH = side(1210, 228, 1372, 406, 5, 5)
SHIN = side(1250, 410, 1372, 500, 4, 3)
TIP = front(350, 520, 668, 668, 6, 3)
CHIN = front(350, 672, 668, 770, 6, 2)


def spread(grid):
    """The same grid, mirrored in z for a painter: [row][texel from the front]."""
    return lambda row, along: grid[max(0, min(len(grid) - 1, row))][max(0, min(len(grid[0]) - 1, along))]


def back(x, z, seed, lift=0.0):
    """The top of it: a lighter band down the middle, barred, with dark seams, mottled at the sides."""
    i, k = math.floor(abs(x)), math.floor(z)
    at = 4.0 if i >= 1 else 5.7
    if i == 1:
        at = 4.6
    at += -1.0 if k % 2 == 0 and h(k, seed, 3) > 0.35 else 0.4
    at += (h(math.floor(x), k, seed) - 0.5) * (2.2 if i >= 1 else 1.0)
    if i >= 2 and h(math.floor(x), k // 2, seed + 5) > 0.72:
        at -= 1.2
    return pick(GREEN, at + lift)


def mottle(b, x, y, z, n, lift=0.0):
    seed = sum(ord(c) for c in b['name'].rstrip('ED')) % 89
    a, c = flat(abs(x) if n in ('up', 'down') else x, y, z, n)
    return pick(GREEN, 3.5 + lift + (h(math.floor(a), math.floor(c), seed) - 0.5) * 2.4 + (h(math.floor(a / 2), math.floor(c / 2), seed + 1) - 0.5) * 1.6)


def sand(b, x, y, z, n, lift=0.0):
    a, c = flat(x, y, z, n)
    return pick(SAND, 3.3 + lift + (h(math.floor(a), math.floor(c), 21) - 0.5) * 1.8)


def hide(grid, seed, belly):
    """A piece of the body: its sides as the sheet has them, the back barred, {belly} rows of sand below."""
    read = spread(grid)

    def paint(b, x, y, z, n):
        row, along = math.floor(b['to'][1] - y), math.floor(z - b['from'][2])
        if n == 'up':
            return back(x, z + 40, seed)
        if n == 'down':
            return sand(b, x, y, z, n, -0.6)
        if n in ('east', 'west'):
            return read(row, along)
        rows = len(grid)
        if row >= rows - belly:
            return sand(b, x, y, z, n, -0.5 if row == rows - belly else 0.2)
        return mottle(b, x, y, z, n, -0.5 if row == rows - belly - 1 else 0.0)
    return paint


def neck(b, x, y, z, n):
    if n == 'north':
        return pick(MOUTH, 0.3 + h(math.floor(x), math.floor(y), 2)) if y < 11 else mottle(b, x, y, z, n)
    return hide(NECK, 7, 3)(b, x, y, z, n)


def skull(b, x, y, z, n):
    row, along = math.floor(b['to'][1] - y), math.floor(z - b['from'][2])
    if n == 'down':
        return palate(x, z)
    if n == 'up':
        return back(x, z + 40, 11, 0.2)
    if n in ('east', 'west'):
        return spread(HEAD)(row, max(3, along)) if row < 3 else pick(GREEN, 2.4 + h(along, 3, 4))
    return mottle(b, x, y, z, n, -0.4)


def palate(x, z):
    return pick(MOUTH, 2.2 + (h(math.floor(x), math.floor(z), 9) - 0.5) * 1.2 - (0.8 if abs(x) < 1 else 0) + (-1.3 if z > -18 else 0))


def brow(b, x, y, z, n):
    row, along = math.floor(b['to'][1] - y), math.floor(z - b['from'][2])
    if n in ('east', 'west'):
        if row == 1:
            return ['#4f5a2d', '#050504', '#e8c93a'][along]
        return pick(GREEN, 4.1 - 0.9 * (row == 2) + (h(along, row, 12) - 0.5) * 1.4)
    if n == 'up':
        return pick(GREEN, 4.6 + (h(math.floor(abs(x)), math.floor(z), 13) - 0.5) * 2)
    return pick(GREEN, (3.0 if math.floor(abs(x)) == 2 else 4.2) + (h(math.floor(abs(x)), row, 15) - 0.5))


def snout(grid, seed):
    read = spread(grid)

    def paint(b, x, y, z, n):
        row, along = math.floor(b['to'][1] - y), math.floor(z - b['from'][2])
        if n == 'up':
            return back(x, z + 40, seed, -0.1)
        if n == 'down':
            return palate(x, z)
        if n in ('east', 'west'):
            c = read(row, along)
            # the teeth that stand before it on the sheet are teeth of their own here
            return pick(GREEN, 2.2 + h(along, row, seed)) if bright(c) else c
        if n == 'north' and b['name'] == 'narinas':
            if row == 1 and 1 <= abs(x) < 2:
                return GREEN[1]                                       # the nostrils
            return TIP[row][5 - max(0, min(5, math.floor(x + 3)))]
        return mottle(b, x, y, z, n)
    return paint


def bright(c):
    r, g, b = (int(c[i:i + 2], 16) for i in (1, 3, 5))
    return r > g + 8 or r + g + b > 400 and b > 0x50


def jaw(grid, tip):
    read = spread(grid)

    def paint(b, x, y, z, n):
        row, along = math.floor(b['to'][1] - y), math.floor(z - b['from'][2])
        if n == 'up':
            rim = abs(x) >= 2 or tip and along < 1
            return sand(b, x, y, z, n, 0.4) if rim else pick(MOUTH, 2.9 - (0.9 if abs(x) < 1 else 0) + (h(math.floor(x), math.floor(z), 8) - 0.5) * 0.9 - max(0, z + 25) * 0.16)
        if n == 'down':
            return sand(b, x, y, z, n, -0.7)
        if n in ('east', 'west'):
            r, g, bl = (int(read(row, along)[i:i + 2], 16) for i in (1, 3, 5))
            return pick(SAND, 3.6 + (h(along, row, 30) - 0.5) * 1.4) if r + g + bl > 560 else read(row, along)
        if n == 'north' and tip:
            c = CHIN[row][5 - max(0, min(5, math.floor(x + 3)))]
            return pick(SAND, 3.5) if sum(int(c[i:i + 2], 16) for i in (1, 3, 5)) > 560 else c
        return sand(b, x, y, z, n)
    return paint


def cheek(b, x, y, z, n):
    row, along = math.floor(9 - y), math.floor(z + 20)
    if n in ('east', 'west'):
        outside = (x > 0) == (n == 'east')
        return spread(CHEEK)(row, along) if outside else pick(MOUTH, 1.4 + h(along, row, 6))
    if n == 'up' and b['name'] == 'queixo':
        return pick(MOUTH, 1.2 - 0.6 * (abs(x) < 1) + (h(math.floor(x), math.floor(z), 8) - 0.5) * 0.8)
    return sand(b, x, y, z, n, 0.3 if n == 'up' else -0.6 if n == 'down' else 0.0)


def limb(grid):
    read = spread(grid)

    def paint(b, x, y, z, n):
        row, along = math.floor(b['to'][1] - y), math.floor(z - b['from'][2])
        if n in ('east', 'west'):
            return read(row, along)
        if n in ('north', 'south'):
            return read(row, min(len(grid[0]) - 1, math.floor(abs(x) - 5) + (1 if n == 'south' else 0)))
        if n == 'up':
            edge = along in (0, len(grid[0]) - 1) or math.floor(abs(x)) != 6
            return pick(GREEN, (4.3 if edge else 6.3) + (h(math.floor(abs(x)), along, 19) - 0.5) * 1.4)
        return pick(GREEN, 1.8)
    return paint


def foot(b, x, y, z, n):
    toe = b['name'].startswith('dedo')
    return mottle(b, x, y, z, n, 1.5 if toe else 0.9 if n == 'up' else 0.2)


def scute(b, x, y, z, n):
    top = y > b['to'][1] - 1
    return pick(GREEN, (3.4 if top else 2.2) + (0.9 if n == 'up' else -0.5 if n == 'south' else 0) + (h(math.floor(z), math.floor(y), 17) - 0.5) * 1.2)


def tooth(b, x, y, z, n):
    return pick(TOOTH, 1.6 + (h(math.floor(z), math.floor(y * 2), 3) - 0.5) * 1.2)


GROUPS = [
    ['crocodilo', None, [0, 0, 0], [0, 0, 0]],
    ['corpo', 'crocodilo', [0, 8, 0], [0, 0, 0]],
    ['cabeca', 'corpo', [0, 8, -11], [0, 0, 0]],
    ['cranio', 'cabeca', [0, 8, -14], [0, 0, 0]],
    ['mandibula', 'cabeca', [0, 7.4, -14], [0, 0, 0]],
    ['cauda1', 'corpo', [0, 8, 11], [0, 0, 0]],
    ['cauda2', 'cauda1', [0, 8, 18], [0, 0, 0]],
    ['cauda3', 'cauda2', [0, 8, 24], [0, 0, 0]],
    ['cauda4', 'cauda3', [0, 8, 30], [0, 0, 0]],
]
for s, k in ((1, 'E'), (-1, 'D')):
    GROUPS += [
        ['braco_' + k, 'corpo', [s * 5.4, 7, -7.5], [0, 0, 0]],
        ['mao_' + k, 'braco_' + k, [s * 6.5, 1, -7.2], [0, 0, 0]],
        ['coxa_' + k, 'corpo', [s * 5.4, 7.8, 7], [0, 0, 0]],
        ['canela_' + k, 'coxa_' + k, [s * 6.5, 4, 7.5], [0, 0, 0]],
        ['pe_' + k, 'canela_' + k, [s * 6.5, 1, 7.6], [0, 0, 0]],
    ]


def boxes():
    out = [
        box('corpo', 'corpo', [-5, 4, -11], [5, 12, 11], hide(BODY, 1, 3)),
        box('pescoco', 'cabeca', [-4, 4.5, -14], [4, 11.5, -11], neck),
        box('cranio', 'cranio', [-4, 7.5, -20], [4, 11.5, -14], skull),
        box('focinho_1', 'cranio', [-3, 8, -25], [3, 11, -20], snout(SNOUT[2], 23), 0.3),
        box('focinho_2', 'cranio', [-3, 8, -28], [3, 11, -25], snout([r[:] + [r[-1]] for r in SNOUT[1]], 25)),
        box('narinas', 'cranio', [-3, 8.2, -29.8], [3, 11.2, -26.8], snout(SNOUT[0], 27), 0.2),
        box('mandibula_1', 'mandibula', [-3, 6, -25], [3, 8, -20], jaw(JAW[1], False), 0.15),
        box('mandibula_2', 'mandibula', [-3, 6, -30], [3, 8, -25], jaw(JAW[0], True)),
        box('queixo', 'mandibula', [-4, 5, -20], [4, 8, -14], cheek, 0.35),
        box('cauda_1', 'cauda1', [-4, 5, 11], [4, 11, 18], hide(TAIL[0], 2, 2)),
        box('cauda_2', 'cauda2', [-3, 4.9, 18], [3, 10.9, 24], hide(TAIL[1], 3, 2)),
        box('cauda_3', 'cauda3', [-2, 5.7, 24], [2, 10.7, 30], hide(TAIL[2], 4, 2)),
        box('cauda_4', 'cauda4', [-1, 6.4, 30], [1, 9.4, 35], hide(TAIL[3], 5, 1)),
    ]
    for s, k in ((1, 'E'), (-1, 'D')):
        def b(name, group, x0, x1, y0, y1, z0, z1, paint, inflate=0.0, rotation=None, pivot=None):
            lo, hi = (x0, x1) if s > 0 else (-x1, -x0)
            out.append(box(name + '_' + k, group, [lo, y0, z0], [hi, y1, z1], paint, inflate, rotation, pivot))
        b('sobrancelha', 'cranio', 2, 4, 9.5, 12.5, -20, -17, brow, 0.06)
        b('bochecha', 'mandibula', 3, 4, 5, 9, -19, -14, cheek, 0.42)
        # the scutes: a slab that leans back before an upright one, as wedges
        for i, (group, x, top, z) in enumerate((('cabeca', 1.5, 11.5, -12.6), ('corpo', 2, 12, -7.8), ('corpo', 2, 12, -3.7), ('corpo', 2, 12, -0.4), ('corpo', 2, 12, 2.9), ('corpo', 2, 12, 6.6))):
            b(f'escama_{i}', group, x, x + 1, top - 0.35, top + 1.65, z - 0.1, z + 0.9, scute, 0.02)
            b(f'lasca_{i}', group, x, x + 1, top - 0.6, top + 1.4, z - 0.9, z + 0.1, scute, 0.0, [-24, 0, 0], [s * (x + 0.5), top, z - 0.1])
        # thin ones along the tail
        for i, (group, x, top, z) in enumerate((('cauda1', 3.4, 11, 13.1), ('cauda1', 3.3, 11, 16.2), ('cauda2', 2.5, 10.9, 19.6), ('cauda2', 2.4, 10.9, 22.6), ('cauda3', 1.6, 10.7, 25.3), ('cauda3', 1.5, 10.7, 28.1))):
            b(f'crista_{i}', group, x, x, top - 0.4, top + 1.6, z - 1, z + 1, scute, 0.0, [-20, 0, -s * 9], [s * x, top, z])
        b('braco', 'braco_' + k, 5, 8, 1, 8, -9.5, -5.5, limb(LEG))
        b('mao', 'mao_' + k, 5, 8, 0, 1, -11, -6, foot, 0.04)
        b('coxa', 'coxa_' + k, 5, 8, 4, 9, 4.5, 9.5, limb(THIGH), 0.02)
        b('canela', 'canela_' + k, 5, 8, 1, 4, 5.5, 9.5, limb(SHIN), -0.1)
        b('pe', 'pe_' + k, 5, 8, 0, 1, 3.4, 9.4, foot, 0.04)
        for name, group, z in (('dedo_m', 'mao_' + k, -11), ('dedo_p', 'pe_' + k, 3.4)):
            for i, (x, turn, far) in enumerate(((5.1, 4, 1.1), (6.4, -6, 1.5), (7.4, -34, 1.5))):
                b(f'{name}{i}', group, x, x + 1, 0, 1, z - far, z - far + 2, foot, 0.08, [0, s * turn, 0], [s * (x + 0.5), 0.5, z + 0.8])
        # teeth: those that lie over the other jaw when it is shut, and those that show only when it opens
        for i, (x, z, long, out_) in enumerate(((3.1, -29.0, 2, 1), (2.7, -27.5, 1, 0), (2.7, -26.3, 1, 0), (3.36, -25.0, 2, 1), (3.36, -23.0, 1, 1), (2.7, -21.9, 1, 0), (3.36, -21.0, 1, 1))):
            b(f'dente_c{i}', 'cranio', x, x, 8.05 - long, 8.05, z, z + 1, tooth)
        for i, (x, z, long) in enumerate(((3.24, -28.0, 1), (3.24, -26.0, 1), (2.6, -24.6, 1), (2.6, -22.8, 1), (3.38, -20.9, 1))):
            b(f'dente_b{i}', 'mandibula', x, x, 7.95, 7.95 + long, z, z + 1, tooth)
        b('dente_f', 'cranio', 2, 3, 7.05, 8.05, -30.06, -30.06, tooth)
        b('dente_g', 'mandibula', 2, 3, 7.95, 9.95, -29.4, -29.4, tooth)
    out.append(box('crista_6', 'cauda4', [0, 9, 31], [0, 11, 33], scute, 0.0, [-20, 0, 0], [0, 9.4, 32]))
    return out


def ember(c):
    """The same skin for the Eden's red lands: greens to deep and bright reds, the sand to hot cream, the eye to white gold."""
    r, g, b = (int(c[i:i + 2], 16) / 255 for i in (1, 3, 5))
    hue, sat, val = colorsys.rgb_to_hsv(r, g, b)
    if c in TOOTH or val < 0.05:
        return c
    if c == '#e8c93a':
        return '#fff3a0'
    if c in MOUTH:
        return ['#5a1408', '#8a2208', '#c8480e', '#f08a24'][MOUTH.index(c)]
    if 0.155 < hue < 0.45:                                             # the green of its hide
        t = min(1.0, max(0.0, (val - 0.18) / 0.5))
        ramp = [(0x1e, 0x06, 0x0c), (0x3c, 0x0a, 0x12), (0x62, 0x12, 0x18), (0x88, 0x1e, 0x1e), (0xaa, 0x34, 0x26), (0xcc, 0x5c, 0x34)]
    else:
        t = min(1.0, max(0.0, (val - 0.38) / 0.5))
        ramp = [(0x6a, 0x30, 0x2a), (0x8c, 0x48, 0x38), (0xaa, 0x66, 0x4a), (0xc2, 0x86, 0x5e), (0xd6, 0xa6, 0x78), (0xe6, 0xc2, 0x94)]
    at = t * (len(ramp) - 1)
    i = min(len(ramp) - 2, int(at))
    return '#%02x%02x%02x' % tuple(round(ramp[i][k] + (ramp[i + 1][k] - ramp[i][k]) * (at - i)) for k in range(3))


def embers(b, x, y, z, n):
    """What of the red one shines by itself: its eyes, and the inside of its mouth."""
    c = b['paint'](b, x, y, z, n)
    if c == '#e8c93a':
        return '#ffe27a'
    if c in MOUTH[1:]:
        return ['#5a1a06', '#8c3208', '#c25a12'][MOUTH.index(c) - 1]
    return None


if __name__ == '__main__':
    plain = lambda b, x, y, z, n: b['paint'](b, x, y, z, n)
    write('crocodile', 'Crocodilo', GROUPS, boxes(), 128, {'crocodile': plain, 'crimson_crocodile': lambda b, x, y, z, n: ember(plain(b, x, y, z, n)),
                                                                    'crimson_crocodile_glow': embers})
