#!/usr/bin/env python3
"""1.101.0: the monster of the Spirit Dimension's night, after Marco's sheet (five views on white): dark as bark, bent under its own hump, a
deer's skull hung before it with the jaw open, antlers like bare trees, ribs one sees under it, legs that bend like a beast's, long thin
claws, blue lights that circle it. A texel is a unit (six pixels of the sheet). The antlers are read off the sheet itself, front view.
Then hollow_stalker_1101_model.js inside Blockbench, and
    python tools/bbmodel_to_java.py blockbench/hollow_stalker.bbmodel HollowStalker hollow_stalker"""
import shutil

from mob_model import *

BARK = ['#110d10', '#1a1519', '#241d22', '#2e262c', '#393037', '#463b42']
SKULL = ['#7d7274', '#a0969a', '#bdb3b6', '#d2cacb', '#e3dddc', '#f1eeec']
ANTLER = ['#8c8478', '#a89f92', '#c2bbae', '#d8d3c8', '#e8e5dd']
VOID = '#050305'
BLUE = ['#1414a0', '#2222e6', '#4c5cff']


def bark(b, x, y, z, n, lift=0.0):
    """Fur that has set like wood: strokes along each limb, light and dark in patches."""
    seed = sum(ord(c) for c in b['name']) % 97
    a, c = flat(x, y, z, n)
    at = 2.4 + (h(math.floor(a), math.floor((c + 3 * h(math.floor(a), seed)) / 4), seed) - 0.5) * 2.4 + (smooth(a / 5, c / 7, seed + 2) - 0.5) * 2.2 + lift
    if n == 'up':
        at += 0.5
    elif n == 'down':
        at -= 1.0
    return pick(BARK, at)


def torso(b, x, y, z, n):
    """Its strokes run along the body, row by row as shingles."""
    seed = 11
    a, c = flat(x, y, z, n)
    row = math.floor(c / 2)
    at = 2.3 + (h(math.floor((a + row * 1.7) / 3), row, seed) - 0.5) * 3.2 + (-0.9 if c - row * 2 < 1 else 0.5)
    return pick(BARK, at + (0.4 if n == 'up' else -0.9 if n == 'down' else 0))


def bone(b, x, y, z, n, lift=0.0):
    a, c = flat(x, y, z, n)
    seed = sum(ord(k) for k in b['name']) % 31
    return pick(SKULL, 3.2 + (smooth(a / 2.4, c / 2.4, seed) - 0.5) * 2.4 + (h(math.floor(a), math.floor(c), seed) - 0.5) * 0.9 + lift + (0.7 if n == 'up' else -1.6 if n == 'down' else 0))


def cranium(b, x, y, z, n):
    (x0, y0, z0), (x1, y1, z1) = b['from'], b['to']
    down = math.floor(y1 - y)
    if n in ('east', 'west'):
        deep = math.floor(z - z0)
        if deep <= 3 and 1 <= down <= 4 and not (deep == 3 and down in (1, 4)):
            return VOID
        if deep == 5 and 2 <= down <= 4:
            return pick(SKULL, 0.6)
    if n == 'north':
        i = abs(x)
        if i > 2 and 1 <= down <= 4:
            return VOID
        return bone(b, x, y, z, n, -0.4 if i > 1 else 0.3)
    if n == 'up' and abs(x) < 0.9 and h(math.floor(z), 7) > 0.4:
        return pick(SKULL, 1.4)                                       # the seam
    return bone(b, x, y, z, n)


def snout(b, x, y, z, n):
    (x0, y0, z0), (x1, y1, z1) = b['from'], b['to']
    if n == 'north':
        return VOID if abs(x) < 0.6 and y1 - y < 3 or abs(x) < 1.6 and 1 < y1 - y < 2 else bone(b, x, y, z, n)
    if n == 'up' and z < z0 + 3 and abs(x) < 1.1:
        return VOID if z < z0 + 2 else pick(SKULL, 0.6)
    if n in ('east', 'west') and 1 <= y1 - y < 2 and z > z0 + 4:
        return pick(SKULL, 1.2)
    return bone(b, x, y, z, n)


def antler(b, x, y, z, n):
    return pick(ANTLER, 2.4 + (y - 60) * 0.05 + (h(math.floor(x), math.floor(y), math.floor(z)) - 0.5) * 1.6 + (0.7 if n == 'up' else -1.1 if n == 'down' else -0.4 if n in ('east', 'west') else 0))


def orb(b, x, y, z, n):
    a, c = flat(x, y, z, n)
    return pick(BLUE, 1 + (0.8 if n == 'up' else -0.8 if n == 'down' else 0) + (h(math.floor(a), math.floor(c), 3) - 0.5))


GROUPS = [
    ['espreitador', None, [0, 0, 0], [0, 0, 0]],
    ['corpo', 'espreitador', [0, 32, 7], [0, 0, 0]],
    ['tronco', 'corpo', [0, 35, 6], [0, 0, 0]],
    ['peito', 'tronco', [0, 46, 2], [0, 0, 0]],
    ['pescoco', 'peito', [0, 50, -15], [0, 0, 0]],
    ['cabeca', 'pescoco', [0, 50, -23], [0, 0, 0]],
    ['mandibula', 'cabeca', [0, 46.4, -25], [0, 0, 0]],
    ['orbe_1', 'espreitador', [0, 40, 0], [0, 0, 0]],
    ['orbe_2', 'espreitador', [0, 40, 0], [0, 0, 0]],
    ['orbe_3', 'espreitador', [0, 40, 0], [0, 0, 0]],
]
for s, k in ((1, 'E'), (-1, 'D')):
    GROUPS += [
        ['galhada_' + k, 'cabeca', [s * 3, 52.5, -25], [0, 0, 0]],
        ['braco_' + k, 'peito', [s * 10.5, 54, -13], [0, 0, 0]],
        ['cotovelo_' + k, 'braco_' + k, [s * 12.5, 37.5, -14.5], [0, 0, 0]],
        ['antebraco_' + k, 'cotovelo_' + k, [s * 13.6, 28.8, -5.5], [0, 0, 0]],
        ['mao_' + k, 'antebraco_' + k, [s * 14, 14.4, -15.8], [0, 0, 0]],
        ['dedos_' + k, 'mao_' + k, [s * 14, 13, -16.6], [0, 0, 0]],
        ['perna_' + k, 'corpo', [s * 5.8, 31, 8], [0, 0, 0]],
        ['canela_' + k, 'perna_' + k, [s * 6.4, 20.6, -1.2], [0, 0, 0]],
        ['jarrete_' + k, 'canela_' + k, [s * 6.5, 12.6, 6.2], [0, 0, 0]],
        ['pe_' + k, 'jarrete_' + k, [s * 6.5, 1.6, 1.8], [0, 0, 0]],
    ]


def antlers(out):
    """The front view's left antler (the creature's right), cell by cell, its runs of bone joined; turned back as the side view shows."""
    img = Image.open('F:/Mod/assets/Imagens/MonstroEspiritual.png').convert('RGB')
    sx, sy = 4.4, 6.0
    left, top, foot = 7, 161, 291
    cols, rows = int((116 - left) / sx) + 1, int((foot - top) / sy)
    cell = {}
    for j in range(rows):
        for i in range(cols):
            hit = all_ = 0
            for py in range(int(top + j * sy), int(top + (j + 1) * sy)):
                for px in range(int(left + i * sx), int(left + (i + 1) * sx)):
                    r, g, b = img.getpixel((px, py))
                    all_ += 1
                    hit += 90 < r < 236 and abs(r - b) < 45
            cell[i, j] = hit > all_ * 0.42
    done = set()
    n = 0
    for j in range(rows):
        for i in range(cols):
            if not cell[i, j] or (i, j) in done:
                continue
            w = 1
            while cell.get((i + w, j)) and (i + w, j) not in done:
                w += 1
            t = 1
            while cell.get((i, j + t)) and (i, j + t) not in done:
                t += 1
            if w >= t:
                t = 1
            else:
                w = 1
            done |= {(i + a, j + b) for a in range(w) for b in range(t)}
            # from the burr (the last column) outwards
            x1 = 3.4 + (cols - i)
            y1 = 52.6 + (rows - j)
            for s, k in ((1, 'E'), (-1, 'D')):
                lo, hi = (x1 - w, x1) if s > 0 else (-x1, -x1 + w)
                out.append(box(f'galho_{n}_{k}', 'galhada_' + k, [lo, y1 - t, -25.5], [hi, y1, -24.5], antler, 0.06, [0, -s * 46, 0], [s * 3, 52.5, -25]))
            n += 1


def boxes():
    out = [
        box('quadril', 'corpo', [-6.5, 28.5, 2.5], [6.5, 34.5, 12.5], bark, 0.0, [8, 0, 0], [0, 31, 8]),
        rod('lombo', 'tronco', (0, 33, 7.6), (0, 47, 3.2), 7, 8, bark),
        box('peito', 'peito', [-8, 44.5, -16], [8, 56.5, 7], torso, 0.0, [-7, 0, 0], [0, 50, -4]),
        box('nuca', 'pescoco', [-5, 45, -24], [5, 54, -14], torso, 0.0, [-10, 0, 0], [0, 50, -15]),
        box('corcova', 'peito', [-5, 50.6, -9.6], [5, 60.6, 0.4], bark, 0.0, [45, 0, 0], [0, 55.6, -4.6]),
        box('corcova_alta', 'peito', [-2, 55.6, -8.4], [2, 62, -2], bark, 0.0, [45, 0, 0], [0, 58.8, -5.2]),
        box('cranio', 'cabeca', [-4, 46, -31], [4, 53, -23], cranium, 0.0, [-4, 0, 0], [0, 50, -23]),
        box('focinho', 'cabeca', [-2.5, 45.6, -40], [2.5, 49.6, -31], snout, 0.0, [-4, 0, 0], [0, 50, -23]),
        box('palato', 'cabeca', [-3, 48.8, -34], [3, 50.8, -30], bone, 0.0, [-4, 0, 0], [0, 50, -23]),
        rod('mandibula', 'mandibula', (0, 46.6, -25), (0, 37.8, -33.4), 4, 2, bone, 0.0),
    ]
    for i, (x, z, t) in enumerate(((-2.5, -40, 3), (1.5, -40, 3), (-0.9, -40, 1), (0, -40, 2), (-2.6, -38, 2), (1.6, -38, 2), (-2.6, -36, 1), (1.6, -36, 2), (-2.6, -34, 2), (1.6, -34, 1), (-3, -32, 1), (2, -32, 1))):
        out.append(box(f'dente_{i}', 'cabeca', [x, 45.7 - t, z], [x + 1, 45.7, z + 1], bone, 0.0, [-4, 0, 0], [0, 50, -23]))
    way = (0, -8.8, -8.4)
    for i in range(5):
        t = 0.32 + i * 0.16
        for s in (1, -1):
            c = (s * 1.5, 46.6 + way[1] * t + 0.6, -25 + way[2] * t - 0.6)
            out.append(rod(f'dente_baixo_{i}_{s}', 'mandibula', c, (c[0], c[1] + 1.0, c[2] - 1.0), 1, 1, bone, -0.08, 0.6 if i == 4 else 0))
    # strips that stand off the back, from the hips to the hump; the back's bones between them
    strips = [(33, 12, 4, 6), (36.6, 10.4, 4, 4), (40, 9.4, 4, 2), (43.4, 8.6, 4, 0), (47, 8.4, 5, -4), (50.6, 7.6, 5, -8), (54, 5.8, 5, -14), (57.4, 2.8, 5, -22), (60.4, -0.6, 5, -32), (62.6, -4.4, 4, -44)]
    for i, (y, z, long, tilt) in enumerate(strips):
        g = 'peito' if y > 45 else 'tronco' if y > 34 else 'corpo'
        for j in range(2):
            a = math.radians(-tilt + 10 * j)
            cz, cy = z + math.cos(a) * (long / 2 * (0.5 + j)), y + math.sin(a) * (long / 2 * (0.5 + j)) + j * 0.5
            out.append(box(f'tira_{i}_{j}', g, [-0.5, cy - 0.5, cz - 1.5], [0.5, cy + 0.5, cz + 1.5], bark, 0.12 - 0.1 * j, [tilt - 10 * j, 0, 0]))
    for i, (y, z) in enumerate(((52.4, 7.2), (48.6, 7.2), (43.4, 7.9), (39.4, 9.1))):
        out.append(box(f'vertebra_{i}', 'peito' if y > 45 else 'tronco', [-1, y - 1, z - 1], [1, y + 1, z + 1], bone, 0.0 if i < 2 else -0.2))
    for i, (x, z) in enumerate(((-3, -14), (2.4, -16.5), (-1.4, -18), (3.8, -11.6))):
        out.append(rod(f'eriçado_{i}'.replace('ç', 'c'), 'peito', (x, 55.6, z), (x, 60.4 - i % 2, z + 1.4), 1, 1, bark))
    # the ribs under it
    for i in range(5):
        z = 3.4 - i * 3.0
        for s, k in ((1, 'E'), (-1, 'D')):
            out.append(rod(f'costela_{i}_{k}', 'peito', (s * 6.6, 45.4, z), (s * 5.4, 41, z - 3.4), 1, 1, bark, 0.05))
            out.append(rod(f'costela_ponta_{i}_{k}', 'peito', (s * 5.4, 41.2, z - 3.3), (s * 3.6, 38.6, z - 5.4), 1, 1, bark, -0.1))
    for s, k in ((1, 'E'), (-1, 'D')):
        P = lambda x, y, z: (s * x, y, z)
        out.append(rod('braco_' + k, 'braco_' + k, P(12.6, 36.6, -14.2), P(10.8, 57, -13.4), 8, 11, bark))
        out.append(rod('cotovelo_' + k, 'cotovelo_' + k, P(13.6, 28.4, -5.2), P(12.6, 38.4, -15), 5, 6, bark, 0.0, 1))
        out.append(rod('antebraco_' + k, 'antebraco_' + k, P(14, 14, -16), P(13.6, 29.4, -5.2), 4, 5, bark, 0.0))
        out.append(rod('punho_' + k, 'mao_' + k, P(14, 12.6, -16.9), P(14, 14.4, -15.7), 8, 6, bark, 0.0))
        for i, dx in enumerate((-3.2, -1.1, 1.0, 3.1)):
            a, b_, c = P(14 + dx, 13.2, -17.6), P(14 + dx * 1.12, 7.6, -20.4), P(14 + dx * 1.05, 3.4, -18.6)
            out.append(rod(f'dedo_{i}_{k}', 'dedos_' + k, a, b_, 1, 1, bark, 0.05, 0.4))
            out.append(rod(f'garra_{i}_{k}', 'dedos_' + k, b_, c, 1, 1, bark, -0.12, 0.3))
        out.append(rod('polegar_' + k, 'dedos_' + k, P(10.6, 13, -15), P(8.6, 11.6, -16), 1, 1, bark, 0.0, 0.5))
        out.append(rod('garra_polegar_' + k, 'dedos_' + k, P(8.6, 11.8, -16), P(8.4, 8.4, -16.4), 1, 1, bark, -0.1))
        out.append(rod('coxa_' + k, 'perna_' + k, P(6.4, 20.2, -1.6), P(5.8, 33, 9.4), 7, 9, bark))
        out.append(rod('canela_' + k, 'canela_' + k, P(6.5, 11.8, 7), P(6.4, 22, -2.2), 5, 6, bark, -0.1))
        out.append(rod('jarrete_' + k, 'jarrete_' + k, P(6.5, 1.4, 1.7), P(6.5, 13.8, 6.4), 3, 3, bark))
        out.append(box('pe_' + k, 'pe_' + k, [s * 6.5 - 2.5, 0, -5], [s * 6.5 + 2.5, 2, 3], bark))
        for i, dx in enumerate((-2.2, 0, 2.2)):
            x = 6.5 + dx
            out.append(rod(f'artelho_{i}_{k}', 'pe_' + k, P(x, 1.4, -4.6), P(x + dx * 0.2, 2.8, -7), 1, 1, bark, 0.0))
            out.append(rod(f'unha_{i}_{k}', 'pe_' + k, P(x + dx * 0.2, 2.8, -6.8), P(x + dx * 0.3, 0.4, -8.6), 1, 1, bark, -0.12))
        # tufts at the joints
        for i, (y, z) in enumerate(((16, 7.8), (13.6, 8.6), (4.6, 4.8), (6.2, 5.6))):
            out.append(box(f'tufo_{i}_{k}', 'jarrete_' + k if i else 'canela_' + k, [s * 6.5 - 0.5, y, z], [s * 6.5 + 0.5, y + 1, z + 2], bark, 0.1, [-20, 0, 0]))
    for i, (x, y, z) in enumerate(((-6, 58, -20), (10, 47, 8), (-11, 33, -14))):
        out.append(box(f'orbe_{i + 1}', f'orbe_{i + 1}', [x - 1, y - 1, z - 1], [x + 1, y + 1, z + 1], orb))
    antlers(out)
    return out


if __name__ == '__main__':
    paint = lambda b, x, y, z, n: b['paint'](b, x, y, z, n)
    write('hollow_stalker', 'MonstroEspiritual', GROUPS, boxes(), 256, {'hollow_stalker': paint, 'hollow_stalker_eyes': lambda b, x, y, z, n: orb(b, x, y, z, n) if b['name'].startswith('orbe') else None})
    shutil.copy(os.path.join(ROOT, 'build/hollow_stalker/hollow_stalker_eyes.png'), os.path.join(ROOT, 'src/main/resources/assets/otherside/textures/entity/hollow_stalker_eyes.png'))
