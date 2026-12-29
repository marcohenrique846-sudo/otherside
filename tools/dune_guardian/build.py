"""1.98.0: builds the Dune Guardian (see shape.py) into build/dune_guardian/, from where tools/dune_guardian/model.js makes the
Generic Model in Blockbench:  python tools/dune_guardian/build.py"""
import json
import math
import os

from PIL import Image

import shape
from shape import (IMAGE, PARTS, RAMP, box, cloth, h, mesh, rgb, sheet, sides, skin, soft, sprite, tone, tube, unfold)

ROOT = os.path.normpath(os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..'))
OUT = os.path.join(ROOT, 'build', 'dune_guardian')

PELE_FRIA = cloth('pele', 2.4, 0.8)
PELE, OURO, TEAL = cloth('pele', 3.3, 1.0, 4, 4), cloth('ouro', 3.0, 2.2, 1.6, 1.6), cloth('teal', 2.6, 2.4, 1.8, 1.8)
COURO, LINHO, CHIFRE = cloth('couro', 2.6, 1.8, 1.5, 3), cloth('linho', 3.0, 1.0, 1, 6), cloth('chifre', 2.6, 2.4, 2, 1.5)
OSSO = cloth('ouro', 3.8, 1.9, 1.6, 1.2)


def hair(x, y, z, n):
    """Strands, some of them braided."""
    a = x if n in 'fb' else z if n in 'rl' else x
    k = math.floor(a * 0.9)
    f = a * 0.9 - k
    braid = 0.9 if (math.floor(y * 0.8 + k * 0.5) % 2 == 0) else 0
    return tone('cabelo', 1.0 + (1.6 if 0.3 < f < 0.8 else 0) * (0.5 + 0.5 * braid) + 0.8 * soft(k, y / 5, 5) + (0.7 if n == 'u' else 0))


def bands(marks, base):
    """Gold bands over {base}: marks of (low, high, ramp, tone) in y."""
    def paint(x, y, z, n):
        for lo, hi, what, at in marks:
            if lo <= y < hi:
                return tone(what, at + (0.8 if y > hi - 0.5 else -0.8 if y < lo + 0.5 else 0) + 0.6 * (soft(x + z, y, 8) - 0.5))
        return base(x, y, z, n)
    return paint


# 1.99.0: what each stuff looks like on the sheet itself: a view, the kinds of stuff kept, where on it
BRACO_F = sheet('f', 'qualquer', (85, 250, 107, 293), 'R', dx=-2)
BRACO_S = sheet('s', 'qualquer', (251, 240, 263, 294))
MAO_F = sheet('f', 'pele', (95, 280, 107, 295), 'R', dx=-2)
PES_F = sheet('f', 'pele ouro', (52, 355, 67, 364), 'L', dy=1)
PERNA_B = sheet('b', 'qualquer', (446, 331, 461, 364), 'R')
PERNA_F = sheet('f', 'qualquer', (52, 316, 67, 364), 'L', dy=1)
PERNA_S = sheet('s', 'qualquer', (235, 316, 264, 365))
SAIA_F = sheet('f', 'linho', (46, 286, 92, 320), 'R')
SAIA_S = sheet('s', 'linho', (244, 298, 268, 324))
SAIA_B = sheet('b', 'linho', (417, 280, 470, 322), 'R')


GROUPS = [
    ['guardia', None, [0, 0, 0]], ['corpo', 'guardia', [0, 43, 0]], ['tronco', 'corpo', [0, 47, 0]], ['pescoco', 'tronco', [0, 62, 0]], ['cabeca', 'pescoco', [0, 66, 0]],
    ['cabelo', 'cabeca', [0, 66, 4]], ['saia_frente', 'corpo', [0, 41.5, -6]], ['saia_tras', 'corpo', [0, 43, 3]],
    ['cauda1', 'corpo', [0, 40, 4]],
]


# ---------------------------------------------------------------- the head

def head():
    face_box = (55, 217, 85, 236)

    def face(x, y, z, n):
        if n != 'f':
            return tone('pele', 3.2 + 0.6 * soft(z, y / 2, 4) - (0.8 if n == 'd' else 0))
        a, row = abs(x), y - 66
        # the whites of the eyes, and the small lash under each
        if 2.5 <= a < 7 and 3.5 <= row < 6.5:
            return rgb('#c9b09d') if row >= 6 else tone('pele', 3.6) if a >= 6.5 else rgb('#f8eadb') if a >= 5 and row >= 4 else rgb('#e3cfbd')
        if 5 <= a < 7 and 3 <= row < 3.5:
            return rgb('#6e4238')
        if a < 1 and 3 <= row < 3.5:
            return rgb('#c9977f')
        t = 3.25 + 0.7 * (soft(x / 3, y / 2.5, 11) - 0.5) - (0.9 if row < 0.5 else 0) - (0.7 if row > 9 else 0)
        c = tone('pele', t)
        if a > 4.6 and 1 <= row < 3:
            c = rgb('#dda592') if a > 5.4 else c
        return c
    box('rosto', 'cabeca', (-7.6, 66, -8), (7.6, 81, 1), face)

    # the parts that move
    def plate(name, group, x0, x1, y1, z, rows, key, flip=False):
        def paint(x, y, zz, n):
            i, j = int((y1 - y) * 2), int((x1 - x) * 2)
            if not (0 <= i < len(rows) and 0 <= j < len(rows[0])):
                return None
            return key.get(rows[i][len(rows[0]) - 1 - j if flip else j])
        y0 = y1 - len(rows) / 2
        mesh(name, group, [(x1, y1, z), (x0, y1, z), (x0, y0, z), (x1, y0, z)], [(0, 1, 2, 3)], paint, outward=False, side='f')
    key = {'k': rgb('#0f090b'), 'D': rgb('#4a1a04'), 'd': rgb('#7a3206'), 'o': rgb('#c9701a'), 'g': rgb('#e39b2e'), 'y': rgb('#f7c860'), 's': tone('pele', 4), 't': tone('pele', 3),
           'b': rgb('#5b3029'), 'B': rgb('#7d4a3e'), 'm': rgb('#a9786a'), 'M': rgb('#5a2220'), 'r': rgb('#96404a'), 'w': rgb('#fbf0e2')}
    # as the sheet shows them on her right (the left of the picture)
    IRIS = [".odDo", "ooDDo", "oddDo", "ggogy", ".gyyg"]
    LID = ["sssssssss"] * 7 + ["sttttttts", "kkkkkkkkk"]
    BROW = ["BBBBb...", ".bbbbbbb"]
    for s, k in ((1, 'D'), (-1, 'E')):
        flip = s < 0
        lo = lambda a, b: (a, b) if s > 0 else (-b, -a)
        GROUPS.append(['iris_' + k, 'cabeca', [s * 3.75, 71, -8]])
        GROUPS.append(['palpebra_' + k, 'cabeca', [s * 4.7, 72.5, -8]])
        GROUPS.append(['sobrancelha_' + k, 'cabeca', [s * 4.8, 73.5, -8]])
        plate('iris_' + k, 'iris_' + k, *lo(2.5, 5), 72.5, -8.04, IRIS, key, flip)
        plate('palpebra_' + k, 'palpebra_' + k, *lo(2.4, 6.9), 76.7, -8.1, LID, key, flip)
        plate('sobrancelha_' + k, 'sobrancelha_' + k, *lo(2.9, 6.9), 74.1, -8.18, BROW, key, flip)
    MOUTHS = {'boca': ["mmmmm"], 'boca_aberta': [".MMM.", "MrrrM", "MrrrM", ".MMM."], 'boca_dentes': ["MwMwMwM", "wMwMwMw", "MMMMMMM"], 'boca_sorriso': ["......m", "m....m.", ".mmmm.."]}
    for i, (m, rows) in enumerate(MOUTHS.items()):
        GROUPS.append([m, 'cabeca', [0, 67.6, -8]])
        w = len(rows[0]) / 4
        plate(m, m, -w, w, 67.6 + len(rows) / 4, -8.06 if i == 0 else -7.0, rows, key)

    # hair: the crown of the head, the sides before the ears, the back
    back = sheet('b', 'cabelo', (426, 196, 461, 238), gain=0.95)
    crown = [[(-w, y, z0), (w, y, z0), (w, y, z1), (-w, y, z1)] for y, w, z0, z1 in ((78, 9.4, -9, 9), (81.6, 9.2, -8.9, 8.9), (84.0, 7.4, -7.0, 7.4), (84.8, 4.4, -4.4, 5))]
    v = [p for r in crown for p in r]
    mesh('cabelo_topo', 'cabeca', v, [(i * 4 + j, i * 4 + (j + 1) % 4, i * 4 + 4 + (j + 1) % 4, i * 4 + 4 + j) for i in range(3) for j in range(4)] + [(12, 13, 14, 15), (0, 1, 2, 3)],
         sides(b=back, other=hair))
    box('cabelo_tras', 'cabelo', (-9.7, 64, 1), (9.7, 78, 9.6), sides(b=back, other=hair), top=(-9.4, 9.4, 1, 9))
    # the fringe, as the sheet cuts it: how far down each half unit hangs, from her right to her left
    HANG = [16, 14, 12, 10, 9, 9, 8, 8, 8, 9, 10, 8, 7, 8, 11, 12, 8, 6, 7, 9, 9, 8, 7, 8, 9, 9, 10, 12, 14, 16]

    def fringe(x, y, z, n):
        i = int((7.6 - x) * 2)
        i = max(0, min(29, i))
        down = (79 - y) * 2
        if down > HANG[i] - 1:
            return None
        return tone('cabelo', 0.4 + (1.4 if i % 5 in (1, 2) else 0) + (0.9 if down < 4 else 0))
    mesh('franja', 'cabeca', [(7.6, 79, -8.7), (-7.6, 79, -8.7), (-7.6, 70, -8.45), (7.6, 70, -8.45)], [(0, 1, 2, 3)], fringe, outward=False, side='f')
    for s, k in ((1, 'D'), (-1, 'E')):
        lo = lambda a, b: (a, b) if s > 0 else (-b, -a)
        x0, x1 = lo(7.4, 9.3)
        box('cabelo_lado_' + k, 'cabeca', (x0, 66, -9), (x1, 78, 1), hair)
        GROUPS.append(['tranca_' + k, 'cabeca', [s * 8.8, 66, -6.5]])
        x0, x1 = lo(7.6, 9.9)
        box('tranca_' + k, 'tranca_' + k, (x0, 57.6, -8.4), (x1, 66.2, -4.6), hair)
        for i, y in enumerate((64.8, 63, 61.2)):
            box('anel%d_%s' % (i, k), 'tranca_' + k, (x0 - 0.3, y - 0.45, -8.7), (x1 + 0.3, y + 0.45, -4.3), OSSO)

        # the ear: a root that hangs down to an earring, and its point drawn out
        def inner(x, y, z, n):
            a = abs(x)
            if n == 'f' and a > 10.6 and y < 73 and y > 69.6 + (a - 11) * 0.75:
                return rgb('#b8766c') if a < 12.4 else rgb('#cb8f82')
            return tone('pele', 4.6 if y > 73 else 3.6)
        def side(x, y, z, n):
            return tone('ouro', 4.2) if y < 70.5 and z > 1.6 else tone('pele', 3.9 - (0.9 if y < 69 else 0))
        x0, x1 = lo(9.8, 11.5)
        box('orelha_raiz_' + k, 'cabeca', (x0, 66, -1.2), (x1, 74, 3.6), sides(f=inner, s=side, other=PELE))
        a = s * 11.5
        b = s * 16
        mesh('orelha_ponta_' + k, 'cabeca', [(a, 74, -1.2), (a, 74, 2.8), (a, 69, 2.6), (a, 69, -1), (b, 74, 0), (b, 74, 1.4), (b, 73, 1.4), (b, 73, 0)],
             [(0, 1, 2, 3), (4, 5, 6, 7), (0, 1, 5, 4), (1, 2, 6, 5), (2, 3, 7, 6), (3, 0, 4, 7)], sides(f=inner, other=PELE))
        box('brinco_' + k, 'cabeca', (lo(10, 11.7)[0], 63.6, 0.6), (lo(10, 11.7)[1], 66.6, 2.6), OURO)

        # horns: a square stick turned a corner to the front, banded twice, bent out, in and out again
        hr = CHIFRE
        path = [(7.4, 77.5, -5.2, 2.7), (7.9, 82, -4.6, 2.65), (8.4, 86.4, -2.6, 2.5), (10.0, 90.2, 0.8, 2.4), (8.7, 93.2, 3.4, 1.85), (9.0, 95.4, 5.0, 1.45), (10.1, 97.8, 6.8, 1.05), (11.5, 101.2, 8.8, 0.7)]
        GROUPS.append(['chifre_' + k, 'cabeca', [s * 8, 78, -2.6]])
        tube('chifre_' + k, 'chifre_' + k, [(s * p[0],) + p[1:] for p in path], hr, yaw=s * 28)

        def ringed(lo_, hi_, name, group, wide, pts, turn):
            # a band: gold, teal, gold along the stick
            (ax, ay, az), (bx, by, bz) = pts
            for i, (t0, t1, paint, w) in enumerate(((0, 0.24, OSSO, wide + 0.12), (0.2, 0.8, TEAL, wide), (0.76, 1, OSSO, wide + 0.12))):
                q = [(s * (ax + (bx - ax) * t), ay + (by - ay) * t, az + (bz - az) * t, w) for t in (t0, t1)]
                tube('%s%d_%s' % (name, i, k), group, q, paint, yaw=turn)
        ringed(0, 0, 'faixa_a', 'chifre_' + k, 2.85, ((7.95, 82.2, -4.5), (8.45, 86.8, -2.2)), s * 28)
        ringed(0, 0, 'faixa_b', 'chifre_' + k, 2.15, ((9.0, 92.3, 2.6), (8.9, 95.4, 5.0)), s * 28)
        path = [(8.4, 77.4, -0.5, 2.3), (11.8, 77.2, 1.8, 2.15), (14.2, 79.4, 4.8, 1.8), (15.0, 82.2, 6.8, 1.5), (15.1, 85.0, 8.0, 1.15), (15.2, 88.0, 9.0, 0.55)]
        tube('chifrinho_' + k, 'chifre_' + k, [(s * p[0],) + p[1:] for p in path], hr, yaw=s * 10)
        tube('aro_' + k, 'chifre_' + k, [(s * 12.3, 77.6, 2.4, 2.35), (s * 12.9, 78.2, 3.2, 2.25)], OURO, yaw=s * 10)
        ringed(0, 0, 'faixa_c', 'chifre_' + k, 1.65, ((14.95, 82.0, 6.7), (15.1, 84.9, 8.0)), s * 10)

    # braids behind, the middle ones lower, each with two rings
    for i in range(7):
        x = (i - 3) * 2.95
        low = 57.2 + 0.28 * (i - 3) ** 2
        box('trancinha%d' % i, 'cabelo', (x - 1.3, low, 6.6), (x + 1.3, 64.4, 9.7), hair)
        for j, y in enumerate((low + 6.0, low + 3.7)):
            box('conta%d_%d' % (i, j), 'cabelo', (x - 1.55, y - 0.45, 6.3), (x + 1.55, y + 0.45, 10), OSSO)

    # the circlet, stepped, and the crown at its front: cut from the sheet
    g = sides(other=OSSO)
    for s in (1, -1):
        lo = lambda a, b: (a, b) if s > 0 else (-b, -a)
        box('diadema3', 'cabeca', (lo(9.2, 9.9)[0], 77.8, -9.6), (lo(9.2, 9.9)[1], 79.1, 9.6), g)
        box('diadema4', 'cabeca', (lo(3, 9.9)[0], 77.9, 9), (lo(3, 9.9)[1], 79.2, 9.8), g)
    box('diadema5', 'cabeca', (-3.2, 76.9, 9), (3.2, 78.4, 9.9), g)
    cut = lambda x0, y0, x1, y1, ok: [[tuple(int(v) for v in shape.ART[py, px]) if (shape.CLASS['ouro'][py, px] or shape.CLASS['teal'][py, px]) and ok(px, py) else None
                                      for px in range(x0, x1)] for py in range(y0, y1)]
    crown = cut(48, 193, 92, 214, lambda px, py: py >= 205 or abs(px - 69.5) < 6 and py >= 199)
    for i in range(14):
        for x0 in (61, 76):
            for d in range(2):
                crown[i][x0 - 48 + d] = RAMP['ouro'][5 if d == 0 else 3] if i else RAMP['ouro'][6]
    sprite('coroa', 'cabeca', crown, 0.5, ((69.8 - 48) / 2, (366 - 193) / 2, -10.6), (-1, 0, 0), (0, -1, 0), (0, 0, 1.0))
    box('joia_coroa', 'cabeca', (-0.95, 78.7, -11.0), (0.95, 82, -10.4), cloth('teal', 2.4, 2.2, 1.5, 1.2, 9), top=(-0.7, 0.7, -10.9, -10.4))


# ---------------------------------------------------------------- the trunk

def squarish(v, p=0.62):
    return math.copysign(abs(v) ** p, v)


def around(rx, zf, zb, y, steps=16, p=0.8):
    """Points of a rounded square about her: from the middle of the front, by her right, to the back and round."""
    out = []
    for i in range(steps):
        a = 2 * math.pi * i / steps
        x, z = squarish(math.sin(a), p) * rx, -squarish(math.cos(a), p)
        out.append((x, y(a) if callable(y) else y, z * zf if z < 0 else z * zb))
    return out


def trunk():
    box('pescoco', 'pescoco', (-3.4, 60, -3.4), (3.4, 67, 2.8), cloth('pele', 1.6, 0.8))
    chest = lambda x, y, z, n: tone('pele', 3.6 + 0.06 * (y - 58) - 0.1 * abs(x) + 0.5 * (soft(x / 2, y / 2, 6) - 0.5))
    rear = lambda x, y, z, n: tone('pele', 3.4 - 0.13 * abs(x) - (0.8 if abs(x) < 0.5 else 0) + 0.5 * (soft(x / 2, y / 2, 16) - 0.5))
    belly = lambda x, y, z, n: tone('pele', 3.7 - 0.14 * abs(x) + (0.5 if abs(x) < 0.5 and y > 47 else 0) - (0.8 if y > 50.5 else 0) + 0.5 * (soft(x / 2, y / 2, 6) - 0.5) - (0.9 if abs(x) < 0.5 and 46 < y < 47 else 0))
    box('peito', 'tronco', (-7.3, 52, -5), (7.3, 64.4, 3.6), sides(f=chest, b=rear, other=PELE), top=(-8.0, 8.0, -4, 3.2))
    v = shape.ring(-7.6, 7.6, 43, -4.8, 3.6) + shape.ring(-6.2, 6.2, 47.5, -4.3, 3.2) + shape.ring(-7.0, 7.0, 52.4, -4.8, 3.5)
    mesh('cintura', 'tronco', v, [(i * 4 + j, i * 4 + (j + 1) % 4, i * 4 + 4 + (j + 1) % 4, i * 4 + 4 + j) for i in range(2) for j in range(4)] + [(0, 1, 2, 3), (8, 9, 10, 11)],
         sides(f=sheet('f', 'pele', (55, 262, 85, 270)), b=sheet('b', 'pele', (428, 260, 460, 274)), other=PELE))

    # the linen top: a faceted cup each side, a leather piece between them, a gold band below
    linen = lambda x, y, z, n: tone('linho', 4.0 - 0.4 * math.hypot(abs(x) - 4.4, (y - 57.2) * 1.2) - (0.5 if y < 53.4 else 0) + 0.7 * (soft(x / 1.5, y / 3, 12) - 0.5))
    for s, k in ((1, 'D'), (-1, 'E')):
        xs, ys = (1.6, 3.4, 6.2, 8.0), (52.3, 54, 57, 59.6)
        out = [[-4.9, -5.4, -5.4, -4.4], [-5.6, -6.9, -6.8, -4.8], [-5.4, -6.7, -6.4, -4.6], [-4.6, -4.8, -4.6, -4.0]]
        rows = [[(s * xs[j], ys[i], out[i][j]) for j in range(4)] for i in range(4)]
        if s > 0:
            rows = [r[::-1] for r in rows]
        skin('linho_' + k, 'tronco', rows, linen, away=(s * 4.6, 56, 0))
        lo = (8.0, 8.8) if s > 0 else (-8.8, -8.0)
        box('linho_lado_' + k, 'tronco', (lo[0], 52.4, -4.6), (lo[1], 58, 3.4), linen)
    box('couro_peito', 'tronco', (-2.0, 53, -6.2), (2.0, 58, -4.6), COURO)
    box('faixa_peito', 'tronco', (-7.7, 51.2, -5.5), (7.7, 52.6, 4), OURO)
    box('linho_costas', 'tronco', (-2.6, 52.8, 3.2), (2.6, 56.4, 4.3), LINHO)
    PEND = [".oyo.", "yTTTo", "oTUTO", "oTtTO", "yoTtO", ".oOO.", "..O.."]
    ck = {'o': RAMP['ouro'][4], 'O': RAMP['ouro'][2], 'y': RAMP['ouro'][5], 'T': RAMP['teal'][4], 't': RAMP['teal'][2], 'U': RAMP['teal'][5], '.': None}
    sprite('pingente', 'tronco', [[ck[c] for c in r] for r in PEND], 0.7, (1.75, 54, -6.9), (-1, 0, 0), (0, -1, 0), (0, 0, 1.2))

    # the collar: rows of beads laid on the shoulders, lowest before and behind
    n = 20
    rows = []
    for t in range(6):
        q = t / 5
        def low(a, q=q):
            c = math.cos(a)
            return 65.8 - q * (0.7 + (7.4 if c > 0 else 6.4) * abs(c) ** 1.9)
        rows.append(around(5.0 + 3.6 * q, 5.0 + 2.2 * q, 3.8 + 1.9 * q, low, n, 0.9))
    COLAR = [('ouro', 3.8), ('teal', 2.6), ('ouro', 4.6), ('teal', 2.0), ('ouro', 3.8)]
    for i in range(5):
        what, at = COLAR[i]

        def bead(x, y, z, n_, what=what, at=at):
            a = math.atan2(x, -z)
            return tone(what, at + (0.5 if math.floor(a * 9) % 2 else -0.4) + (1.0 if abs(x) < 2.2 and n_ == 'f' else 0))
        r = [[(p[0], p[1], p[2]) for p in rows[i]], [(p[0], p[1], p[2]) for p in rows[i + 1]]]
        skin('colar%d' % i, 'tronco', [r[0], r[1]], sides(f=sheet('f', 'qualquer', (54, 236, 86, 253)), other=bead), closed=True, away=(0, 50, 0))
    skin('colar_borda', 'tronco', [rows[5], [(p[0] * 0.95, p[1] - 0.7, p[2] * 0.95) for p in rows[5]]], cloth('ouro', 2.6), closed=True, away=(0, 60, 0))


def hips():
    # the girdle: teal between gold, dipping before and behind
    def y(top):
        return lambda a: top - (2.6 if math.cos(a) > 0 else 1.6) * abs(math.cos(a)) ** 1.5
    rows = [around(7.5, 5.7, 4.4, y(48.0), 20), around(8.1, 6.2, 4.7, y(47.2), 20), around(8.2, 6.3, 4.7, y(44.8), 20), around(8.3, 6.4, 4.8, y(43.8), 20)]
    cf, cb = sheet('f', '!teal ouro', (51, 268, 89, 281), 'R'), sheet('b', '!teal ouro', (423, 268, 464, 280))
    skin('cinto1', 'corpo', rows[:2], sides(b=cb, other=OSSO), closed=True, away=(0, 44, 0))
    skin('cinto2', 'corpo', rows[1:3], sides(b=cb, other=cloth('teal', 2.7, 2.0, 1.5, 3)), closed=True, away=(0, 44, 0))
    skin('cinto3', 'corpo', rows[2:], OURO, closed=True, away=(0, 44, 0))
    box('quadril', 'corpo', (-6.6, 36, -4.4), (6.6, 44, 3.4), PELE)

    # the scarab: a jewel between two sprays of golden feathers
    cut = [[tuple(int(v) for v in shape.ART[py, px]) if (shape.CLASS['ouro'][py, px] or shape.CLASS['teal'][py, px]) and abs(px - 69.5) < 13 - max(0, py - 283) * 2.2 else None
            for px in range(57, 83)] for py in range(270, 290)]
    sprite('escaravelho', 'corpo', cut, 0.5, ((69.8 - 57) / 2, (366 - 270) / 2, -7.9), (-1, 0, 0), (0, -1, 0), (0, 0, 1.0))
    box('joia_cinto', 'corpo', (-1.2, 40.8, -8.5), (1.2, 44.2, -7.8), cloth('teal', 2.6, 2.4, 1.5, 1.4, 9), top=(-0.9, 0.9, -8.4, -7.8))

    # the tabard: leather between golden borders, crossed by three bars
    def tabard(x, y, z, n):
        a, d = abs(x), y - 24
        if n in 'rl':
            return tone('ouro', 3.2)
        if a > 2.7 or d < 0.8:
            return tone('ouro', 4.6 if a > 3.2 else 3.0)
        if a > 2.3:
            return tone('couro', 0)
        for bar in (8.6, 4.6):
            if bar <= d < bar + 1.4:
                return tone('ouro', 5.4 - 0.5 * a if d > bar + 0.5 else 3.2)
        return tone('couro', 2.6 + 1.2 * (1.6 - a) * 0.5 + 0.8 * (soft(x, y / 2, 4) - 0.5) - (0.9 if 0 <= (d - 10) < 0.5 or 0 <= (d - 6) < 0.5 else 0))
    box('avental', 'saia_frente', (-3.7, 24, -7.9), (3.7, 41.5, -7.1), sides(f=sheet('f', 'qualquer', (62, 284, 78, 319)), other=tabard), top=(-3.5, 3.5, -7.4, -6.4))
    tail_cloth = lambda x, y, z, n: tone('linho', 2.4)

    # the linen skirt, open before, falling lower behind; pleat by pleat, a border of golden beads at its hem
    def outer(x, y, z, n):
        t = (abs(x) if n in 'fb' else z) * 0.85
        k, t = math.floor(t), t - math.floor(t)
        return tone('linho', 2.5 + (1.1 if 0.2 < t < 0.75 else 0) + 0.05 * (y - 28) + 0.8 * (soft(k, y / 6, 9) - 0.5) - (0.5 if n in 'rl' else 0.3 if n == 'b' else 0))

    def beads(x, y, z, n):
        k = math.floor((abs(x) if n in 'fb' else z) * 1.1)
        return tone('ouro', (4.7 if (k + math.floor(y * 0.9)) % 2 else 3.0) + 0.4 * (h(k, y) - 0.5))

    def hem(a):
        """a: 0 before .. pi behind."""
        k = a / math.pi
        return 31.5 - 9.5 * min(1, k * 1.9) ** 0.9 - 2.6 * max(0, k - 0.5) * 2

    def cloth_(name, group, a0, a1, n, s):
        top, low = [], []
        for i in range(n + 1):
            a = a0 + (a1 - a0) * i / n
            pleat = 0.45 if i % 2 else -0.15
            c, q = squarish(math.cos(a)), squarish(math.sin(a))
            y = hem(a)
            wide = (43 - y) / 24
            top.append((s * q * 8.0, 43.4, -c * (5.6 if c > 0 else 4.5)))
            low.append((s * q * (7.7 + 4.8 * wide + pleat), y, -c * ((5.6 + 2.2 * wide) if c > 0 else (4.5 + 3.6 * wide)) - c * pleat))
        part = lambda q: [tuple(t[i] + (l[i] - t[i]) * (q if q < 1 else 1) for i in range(3)) for t, l in zip(top, low)]
        rim = [tuple(l[i] + (t[i] - l[i]) * 2.4 / (t[1] - l[1]) for i in range(3)) for t, l in zip(top, low)]
        rows = [top, part(0.5), rim]
        last = [[(p[0] * 1.015, p[1], p[2] * 1.015) for p in rim], [(p[0] * 1.015, p[1], p[2] * 1.015) for p in low]]
        if s > 0:
            pass
        else:
            rows = [r[::-1] for r in rows]
            last = [r[::-1] for r in last]
        skin(name + '_barra', group, last, beads, cloth('ouro', 2.0), away=(0, 32, 0))
        inner = lambda x, y, z, n_: tone('linho', 1.2 + 0.8 * (math.floor(x + z) % 2))
        skin(name, group, rows, sides(f=SAIA_F, s=SAIA_S, b=SAIA_B, other=outer), inner, away=(0, 32, 0))
    for s, k in ((1, 'D'), (-1, 'E')):
        GROUPS.append(['saia_' + k, 'corpo', [s * 5.5, 43, -1]])
        cloth_('saia_' + k, 'saia_' + k, 0.22, 2.05, 12, s)
        cloth_('saia_tras_' + k, 'saia_tras', 2.0, math.pi, 8, s)

        # a golden border along the opening, and the leather plate on the hip
        q = [(3.8, 43, -6.0, 0.4), (4.3, 31, -8.1, 0.4)]
        tube('barra_' + k, 'saia_' + k, [(s * p[0],) + p[1:] for p in q], OSSO)

        def hip(x, y, z, n, s=s):
            d = y - 33.4
            if n in 'ud':
                return tone('ouro', 3.4)
            if d < 1 or d > 10.4:
                return tone('ouro', 4.6)
            if n in 'rl':
                if z > 5.6 or z < -6.4:
                    return tone('ouro', 4)
                if 5 < d < 6:
                    return tone('ouro', 6 if math.floor(z * 1.2) % 2 else 4)
                return tone('couro', 2.3 + 1.4 * math.sin(min(1, max(0, (d % 5.4) / 5.4)) * math.pi) + 0.8 * (soft(z / 2, y, 6) - 0.5))
            if 5 < d < 6:
                return tone('ouro', 6 if math.floor(x * 2) % 2 else 4)
            t = abs(x) - (7.4 + (44 - y) * 0.38)
            return tone('ouro', 4.4) if t < 0.9 else tone('couro', 2.6)
        GROUPS.append(['placa_' + k, 'corpo', [s * 8, 44, 0]])
        x0, x1 = (7.6, 11.6) if s > 0 else (-11.6, -7.6)
        box('placa_' + k, 'placa_' + k, (x0, 33.4, -7), (x1, 44.6, 6.2), hip, turn=(0, 0, s * 21), at=(s * 7.6, 44.6, 0))


# ---------------------------------------------------------------- arms and legs

def limbs():
    for s, k in ((1, 'D'), (-1, 'E')):
        limb(s, k)


def limb(s, k):
    TILT = 16.5
    if True:
        at = (s * 9.9, 64.4, 0)
        turn = (0, 0, s * TILT)
        def b(name, group, half, deep, t0, t1, paint, bulge=0.0, z=0.0):
            box(name + '_' + k, group + '_' + k, (at[0] - half - bulge, at[1] - t1, z - deep - bulge), (at[0] + half + bulge, at[1] - t0, z + deep + bulge), paint, turn=turn, at=at)
        def joint(t):
            p = shape.rotate((at[0], at[1] - t, 0), turn, at)
            return [round(float(v), 2) for v in p]
        GROUPS.extend([['braco_' + k, 'tronco', joint(2)], ['antebraco_' + k, 'braco_' + k, joint(13)], ['mao_' + k, 'antebraco_' + k, joint(23.4)]])

        # colours straight from the arm that hangs free on the sheet
        def flesh(x, y, z, n):
            # lit from above and before; darker toward the edges and under each band
            p = shape.rotate((x, y, z), (0, 0, -s * TILT), at)
            a, d = (p[0] - at[0]) if n in 'fb' else z, at[1] - p[1]
            t = 3.9 - 0.05 * d - 0.28 * max(0, abs(a) - 1.4) + 0.8 * (soft(a / 2, d / 3, 13) - 0.5) - (0.9 if 10.8 < d < 11.6 or 18 < d < 18.8 else 0)
            return tone('pele', t - (0.9 if n == 'b' else 0) + (0.8 if n == 'u' else 0))
        arm = sides(f=BRACO_F, b=BRACO_F, s=BRACO_S, other=flesh)
        b('ombro', 'braco', 3.3, 3.5, 0, 7.4, sides(s=BRACO_S, other=flesh))
        b('braco', 'braco', 3.35, 3.55, 7, 13.4, arm)

        def band(x, y, z, n):
            p = shape.rotate((x, y, z), (0, 0, -s * TILT), at)
            d = at[1] - p[1] - 7.4
            if d < 0.8 or d > 2.6:
                return tone('ouro', 4.6 if d < 0.8 else 3.2)
            a = p[0] if n in 'fb' else z
            return tone('teal', 3.2) if math.floor(a / 1.3) % 2 else tone('ouro', 2.4)
        b('bracadeira', 'braco', 3.35, 3.55, 6.6, 9.8, sides(f=BRACO_F, b=BRACO_F, s=BRACO_S, other=band), 0.35)
        b('cotovelo', 'antebraco', 3.3, 3.5, 13, 19, arm)

        def cuff(x, y, z, n):
            p = shape.rotate((x, y, z), (0, 0, -s * TILT), at)
            d = at[1] - p[1] - 18.8
            if n in 'ud':
                return tone('ouro', 3)
            if d < 1.5 or d > 6.1:
                return tone('ouro', (4.8 if d < 1 or 6.1 < d < 6.8 else 3.2) + 0.8 * (soft(x, z, 5) - 0.5))
            return tone('couro', 2.2 + 1.6 * (soft(x / 3, y / 2, 8) - 0.3))
        b('punho', 'antebraco', 3.4, 3.6, 17.2, 24.0, sides(f=BRACO_F, b=BRACO_F, other=cuff), 0.5)
        x0 = 3.4
        gem = lambda x, y, z, n: (lambda q: tone('teal', 3.6 + 1.6 * (soft(z, y, 4) - 0.2)) if abs(z) < 1.4 and 20 < at[1] - q[1] < 25.4 else tone('ouro', 4.6 if abs(z) > 2 else 2.8))(shape.rotate((x, y, z), (0, 0, -s * TILT), at)) if n in 'rl' else tone('ouro', 3.4)
        cx = at[0] + s * 4.1
        box('joia_punho_' + k, 'antebraco_' + k, (cx - 0.5, at[1] - 24.6, -2.7), (cx + 0.5, at[1] - 16.4, 2.7), sides(s=BRACO_S, other=gem), turn=turn, at=at)
        def fingers(x, y, z, n):
            p = shape.rotate((x, y, z), (0, 0, -s * TILT), at)
            d = at[1] - p[1] - 25.6
            if n in 'rl':
                f = (z + 3.7) % 1.85
                return tone('pele', 2.2 if f < 0.5 and d > 3.4 else 4.4 - 0.18 * d)
            if n == 'f' and abs(p[0] - at[0] + s * 0.4) < 0.8 and 3 < d < 4.8:
                return rgb('#c98d7d')
            return tone('pele', (4.3 if n == 'f' else 3.4) - 0.12 * d - (1.4 if n == 'd' else 0))
        b('mao', 'mao', 3.4, 3.6, 23.6, 30.2, sides(f=MAO_F, b=MAO_F, s=BRACO_S, other=fingers))

        # a leg: the thigh, the knee's jewel, the bound shin, the sandal
        x = s * 5.2
        GROUPS.extend([['perna_' + k, 'corpo', [x, 41, 0]], ['canela_' + k, 'perna_' + k, [x, 21, 0]], ['pe_' + k, 'canela_' + k, [x, 7, 1]]])
        def g(name, group, half, z0, z1, y0, y1, paint, bulge=0.0, top=None):
            box(name + '_' + k, group + '_' + k, (x - half - bulge, y0, z0 - bulge), (x + half + bulge, y1, z1 + bulge), paint, top=top)
        g('coxa', 'perna', 3.3, -4.4, 3.4, 20, 41, lambda px, y, z, n: tone('pele', 3.9 - 0.3 * max(0, abs(px - x) - 1.6) + 0.7 * (soft(px / 2, y / 3, 15) - 0.5) - (1.3 if y > 29 else 0) - (0.9 if n == 'b' else 0.3 if n in 'rl' else 0)), top=(x - 3.6, x + 3.6, -4.4, 3.4))
        leg = lambda other: sides(f=PERNA_F, s=PERNA_S, b=PERNA_B, other=other)

        def shin(px, y, z, n):
            if 15.6 <= y < 16.8:
                return tone('ouro', 4 if y > 16.2 else 3)
            if n in 'rlb' and (10.4 <= y < 11.2 or 18.8 <= y < 19.6):
                return tone('ouro', 3.4)
            return tone('couro', 2.1 + 1.4 * (soft(px / 2 + z / 2, y / 1.5, 7) - 0.4) + (0.5 if n == 'f' else 0))
        g('canela', 'canela', 3.3, -4.3, 3.4, 7, 21, leg(shin))

        def knee(px, y, z, n):
            a, d = abs(px - x), y - 15.8
            if n != 'f':
                return tone('ouro', 2.6)
            if a < 1.9 and 0.4 < d < 4.4:
                return tone('teal', 2.4 + 1.3 * (d - 1.5) / 2.5 - 0.4 * a + 0.8 * (soft(px, y, 3) - 0.5))
            return tone('ouro', 4.7 if d > 4.2 else 3.8 if a > 2.8 else 2.6)
        g('joelho', 'canela', 3.45, -5.0, -3.6, 15.8, 21.8, sides(f=PERNA_F, other=knee))
        greave = lambda px, y, z, n: (tone('teal', 2.6) if abs(px - x) < 1 and 14.8 < y < 16.8 else tone('teal', 3) if abs(px - x) < 0.8 and y < 11.4 else tone('ouro', 4.8 - 1.4 * abs(px - x) + 0.6 * (soft(px, y, 2) - 0.5))) if n == 'f' else tone('ouro', 2.6)
        g('grevas', 'canela', 1.6, -5.0, -4.0, 8.4, 16, sides(f=PERNA_F, other=greave))

        # the foot: bare toes on a golden sole, a band with a stone over the instep, brown leather at the heel
        def toes(px, y, z, n):
            if y < 1.1:
                return tone('ouro', 3.6 if n in 'frlb' else 2)
            if n == 'f':
                f = (px - x + 3.2) % 1.6
                return tone('pele', (1.6 if f < 0.5 else 4.4) - (1.0 if y < 2.2 else 0))
            if n == 'u':
                return tone('pele', 4.4 if (px - x + 3.2) % 1.6 >= 0.4 else 3)
            return tone('pele', 3.2)
        g('dedos', 'pe', 3.2, -10.4, -4, 0, 3.8, sides(f=PES_F, s=PERNA_S, other=toes))

        def boot(px, y, z, n):
            if y < 1.1:
                return tone('ouro', 3.8)
            if n in 'rl' and abs(y - 2.2 - (z + 4) * 0.75) < 1:
                return tone('ouro', 4.4)
            if y > 7.2:
                return tone('ouro', 3.6)
            return tone('couro', 2.4 + 1.2 * (soft(px + z, y, 9) - 0.4))
        g('calcanhar', 'pe', 3.3, -4.4, 3.7, 0, 8.2, sides(s=PERNA_S, b=PERNA_B, other=boot))

        def strap(px, y, z, n):
            q = abs(px - x)
            if n in 'fu' and q < 1.7 and 5.0 < y < 7.2:
                return tone('teal', 4 - 0.4 * q + 0.6 * (soft(px, y, 2) - 0.5))
            return tone('ouro', 4.6 - 0.3 * q)
        box('tira_' + k, 'pe_' + k, (x - 3.6, 3.6, -8.0), (x + 3.6, 7.8, -4.4), sides(f=PERNA_F, s=PERNA_S, other=strap), top=(x - 3.6, x + 3.6, -6.0, -3.6))
        # the golden fin that rises behind each ankle
        gold = shape.CLASS['ouro']
        fin = [[tuple(int(v) for v in shape.ART[py, px]) if gold[py, px] and px - 247 > (366 - py) * 0.75 - 14 and px - 247 < (366 - py) * 0.75 + 4 else None
                for px in range(247, 265)] for py in range(339, 362)]
        sprite('aleta_' + k, 'pe_' + k, fin, 0.5, (x + s * 3.4, 12.4, -5), (0, 0, 1), (0, -1, 0), (s * 0.9, 0, 0))


# ---------------------------------------------------------------- wings, tail, sword

ASA = lambda x, y, z, n: tone('ouro', {'u': 4.9, 'f': 3.5, 'b': 3.8}.get(n, 2.9) + 2.0 * (soft((abs(x) + y) / 2, (abs(x) - y) / 5, 41) - 0.5))


def wings():
    import numpy as np
    OSSOS = sheet('b', 'ouro', (446, 219, 502, 291), 'R')
    bone = sides(f=OSSOS, b=OSSOS, other=ASA)
    root, bend, elbow, wrist = (2.4, 55.2, 4.6), (10.4, 56.4, 7.6), (16.6, 67.6, 11.2), (26.6, 56, 14.8)
    claw, low, tip = (18.2, 72.4, 11.6), (26.8, 43.5, 15.2), (26.8, 37.4, 15.4)
    for s, k in ((1, 'D'), (-1, 'E')):
        m = lambda p, *w: (s * p[0], p[1], p[2]) + w
        GROUPS.extend([['asa_' + k, 'tronco', [s * 3, 55.4, 4.6]], ['ponta_' + k, 'asa_' + k, [s * elbow[0], elbow[1], elbow[2]]]])
        tube('osso1_' + k, 'asa_' + k, [m(root, 1.2), m(bend, 1.1), m(elbow, 1.0)], bone, yaw=45)
        tube('garra_' + k, 'asa_' + k, [m(elbow, 1.05), m((16.9, 70.6, 11.4), 0.95), m(claw, 0.75), m((19.3, 72.9, 11.6), 0.5)], bone, yaw=45)
        tube('osso2_' + k, 'ponta_' + k, [m(elbow, 1.1), m(wrist, 1.2), m(low, 1.0)], bone, yaw=45)
        tube('dedo_' + k, 'ponta_' + k, [m((26.8, 44.6, 15.2), 1.3), m((26.8, 41.4, 15.3), 1.25)], cloth('teal', 2.6, 1.2), yaw=45)
        tube('unha_' + k, 'ponta_' + k, [m((26.8, 41, 15.3), 0.95), m(tip, 0.8)], cloth('teal', 4.2, 1.2), yaw=45)

        # the web: hung from the bones, dark above, breaking into golden tongues that end in teal
        def top(x):
            pts = (root, bend, elbow, wrist)
            for a, b in zip(pts, pts[1:]):
                if x <= b[0]:
                    t = max(0, (x - a[0]) / (b[0] - a[0]))
                    return [a[i] + (b[i] - a[i]) * t for i in range(3)]
            return list(wrist)
        TONGUES = [(24.0, 38.8), (21.0, 42.6), (18.2, 39.4), (14.8, 43.6), (11.6, 41.6), (8.2, 46), (4.6, 46.6)]

        def hang(x):
            """How low the web reaches at x."""
            return min(b + 2.2 * max(0, abs(x - a) - 0.5) ** 1.25 for a, b in TONGUES)

        there = shape.CLASS['corpo'] & ~shape.CLASS['pele']
        wing = sheet('b', 'qualquer', (446, 226, 502, 293), 'R')

        def web(x, y, z, n):
            a = abs(x)
            px, py = int(443 + 2 * a), int(363.4 - 2 * y)
            if py > 268 and (py > 291 or not there[py, min(511, px)] or (px < 484 and py > 276) or (px < 461 and py > 262)):
                return None
            c = [wing(x, y + d, z, n) for d in (-1.5, -0.75, 0, 0.75, 1.5)]
            return tuple(int(sum(q[i] for q in c) / 5 * (0.86 if n == 'f' else 1)) for i in range(3))
        def sheet_of(name, group, xs):
            up = [top(x) for x in xs]
            dn = [[x, 38.5, u[2] + 0.6] for x, u in zip(xs, up)]
            mid = [[x, (u[1] + 38.5) / 2, u[2] + 0.9] for x, u in zip(xs, up)]
            rows = [[(s * p[0], p[1], p[2]) for p in r] for r in (up, mid, dn)]
            if s > 0:
                rows = [r[::-1] for r in rows]
            skin(name + '_' + k, group + '_' + k, rows, web, web)
        sheet_of('teia1', 'asa', (1.6, 6, 10.4, 13.5, 16.6))
        sheet_of('teia2', 'ponta', (16.6, 20, 23.4, 26.6))


def tail():
    # the way it goes: down and back, then level and off to her left
    path = [(0, 41, 4, 3.7, 3.3), (0, 36, 7.2, 3.7, 3.4), (0, 30.4, 10.8, 3.65, 3.3), (-0.2, 24.8, 15.0, 3.5, 3.1), (-0.6, 19.6, 20.0, 3.3, 2.9), (-1.2, 15.8, 25.8, 3.0, 2.7),
            (-2.0, 13.6, 31.8, 2.7, 2.4), (-2.9, 13.2, 37.6, 2.3, 2.1), (-3.6, 14.0, 42.6, 1.9, 1.8)]
    import numpy as np
    for i in range(len(path) - 1):
        g = 'cauda%d' % (i + 1)
        if i:
            GROUPS.append([g, 'cauda%d' % i, list(path[i][:3])])
        a, b = np.array(path[i][:3], float), np.array(path[i + 1][:3], float)
        d = (b - a) / np.linalg.norm(b - a)
        long = np.linalg.norm(b - a)
        up = np.cross(d, np.cross(np.array([0, 1.0, 0]), d))
        up /= np.linalg.norm(up)
        right = np.cross(up, d)

        def scale(x, y, z, n, a=a, d=d, up=up, right=right, long=long):
            p = np.array([x, y, z]) - a
            t, v, u = p @ d, p @ up, p @ right
            q = t
            if q < 0.6:
                return tone('ouro', 1.8)
            if v < -1.9:
                return tone('pele', 4.2 if q > 1.2 else 3) if v < -2.4 else tone('ouro', 2.4)
            if v > 2.4 and abs(u) < 2.6:
                return tone('ouro', 4.9 - 0.4 * abs(u) + 2.0 * (soft(u + 9, t, 31) - 0.5))
            return tone('ouro', 3.5 + 0.36 * v + 2.0 * (soft(t / 1.4, v / 1.4, 17) - 0.5))
        p0, p1 = path[i], path[i + 1]
        tube(g, g, [tuple(a - d * 0.5) + p0[3:], tuple(b + d * 0.5) + (p1[3] - 0.12, p1[4] - 0.12)], scale)
        for j, t in enumerate((0.45,)):
            c = a + d * long * t + up * (p0[4] - 0.4)
            w = 1.25 - i * 0.07
            tube('espinho%d_%d' % (i + 1, j), g, [tuple(c - d * 0.4) + (w, w * 1.2), tuple(c + up * 1.7 + d * 0.7) + (w * 0.75, w * 0.9), tuple(c + up * 2.7 + d * 1.0) + (w * 0.55, w * 0.55)],
                 cloth('ouro', 3.0, 2.2, 1.2, 1.2))
    # the crest at its end: a point, and spikes flung out round it
    a = np.array(path[-1][:3], float)
    d = a - np.array(path[-2][:3], float)
    d /= np.linalg.norm(d)
    up = np.cross(d, np.cross(np.array([0, 1.0, 0]), d))
    up /= np.linalg.norm(up)
    right = np.cross(up, d)
    GROUPS.append(['ponta_cauda', 'cauda8', list(path[-1][:3])])
    pale = cloth('ouro', 4.6, 2.2, 1.2, 1.2)
    tube('ponta_cauda', 'ponta_cauda', [tuple(a - d) + (2.1, 2.0), tuple(a + d * 3) + (1.8, 1.7), tuple(a + d * 7) + (1.1, 1.0), tuple(a + d * 10.5) + (0.3, 0.3)], pale)
    for i in range(12):
        t = math.radians(i * 30 + 15)
        o = up * math.cos(t) + right * math.sin(t)
        l = 4.9 if i % 2 == 0 else 3.7
        b = a + d * (0.2 + (i % 4) * 1.6)
        tube('espeto%d' % i, 'ponta_cauda', [tuple(b + o * 1.0) + (0.8, 0.8), tuple(b + o * (l * 0.7) + d * 1.2) + (0.7, 0.7), tuple(b + o * l + d * 2.2) + (0.6, 0.6)], pale)


def sword():
    import numpy as np
    GROUPS.append(['espada', 'mao_D', [17.8, 38.2, 0]])
    # cut from the sheet's three-quarter view: there a unit forward goes 1.32 pixels to the left
    # rows from py 281 to 337, columns from px 94 to 148
    x0, y0, x1, y1 = 94, 281, 149, 338
    cut = IMAGE[y0:y1, x0:x1]
    v = cut.max(-1)
    sat = (v - cut.min(-1)) / np.maximum(v, 1)
    keep = (v > 58) & (sat > 0.14)
    # what is not the sword: the hand and the cloth right of it, her wing's tip above, the other view's hand
    for i in range(keep.shape[0]):
        for j in range(keep.shape[1]):
            px, py = x0 + j, y0 + i
            if px > 146 or py < 288 and px > 138 or py < 293 and px > 144 or py > 300 and px > 146 or px < 112 and py < 322 or px > 145 and py > 296 or px < 126 and py < 300 and not (py < 290 and px > 123):
                keep[i, j] = False
    # only the largest piece of it stays
    lab, best = np.zeros(keep.shape, int), (0, 0)
    n = 0
    for i, j in zip(*np.nonzero(keep)):
        if lab[i, j]:
            continue
        n += 1
        todo, size = [(i, j)], 0
        lab[i, j] = n
        while todo:
            a, b = todo.pop()
            size += 1
            for q, w in ((a + 1, b), (a - 1, b), (a, b + 1), (a, b - 1)):
                if 0 <= q < keep.shape[0] and 0 <= w < keep.shape[1] and keep[q, w] and not lab[q, w]:
                    lab[q, w] = n
                    todo.append((q, w))
        best = max(best, (size, n))
    keep = lab == best[1]
    pal = [np.array(c, float) for c in RAMP['ouro'][1:] + RAMP['teal'][1:5]]

    def colour(i, j):
        c = cut[i, j]
        if c[1] > c[0] * 0.98 and c[2] > c[0] * 0.7 and 290 <= y0 + i < 304 and 132 < x0 + j < 146:
            return tone('teal', 1.2 + c.max() / 48)
        out = sum(not (0 <= i + a < keep.shape[0] and 0 <= j + b < keep.shape[1] and keep[i + a, j + b]) for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1)))
        return tone('ouro', (c @ [0.35, 0.5, 0.15] - 40) / 30 + (1.6 if out else 0.3))
    grid = [[colour(i, j) if keep[i, j] else None for j in range(cut.shape[1])] for i in range(cut.shape[0])]
    # a column of it is 0.66 units long (the view is turned), a row half a unit: made square again by drawing it wider
    wide = 0.66 / 0.5
    W = int(cut.shape[1] * wide)
    grid = [[r[min(len(r) - 1, int(j / wide))] for j in range(W)] for r in grid]
    ahead = np.array([math.sin(math.radians(14)), 0, -math.cos(math.radians(14))])
    # the grip (px 146, py 288) sits in the fist
    grip = np.array([17.8, 38.2, 0])
    corner = grip + ahead * ((146 - x0) * wide * 0.5) + np.array([0, (288 - y0) * 0.5, 0])
    side = np.cross(-ahead, np.array([0, -1.0, 0]))
    side /= np.linalg.norm(side)
    sprite('lamina', 'espada', grid, 0.5, corner - side * 0.6, -ahead, (0, -1, 0), side * 1.2)
    tube('cabo', 'espada', [tuple(grip + ahead * 5.4) + (0.9, 0.9), tuple(grip - ahead * 5.0) + (0.9, 0.9)], cloth('couro', 1.6, 1.4))
    tube('pomo', 'espada', [tuple(grip - ahead * 4.6) + (1.3, 1.3), tuple(grip - ahead * 6.6) + (1.1, 1.1)], OURO)


def turquoise(c):
    r, g, b_ = c
    return g > r * 1.35 and b_ > r * 1.1 and g > 50


def main():
    head()
    trunk()
    hips()
    limbs()
    wings()
    tail()
    sword()
    img = unfold()
    os.makedirs(OUT, exist_ok=True)
    img.save(os.path.join(OUT, 'dune_guardian.png'))
    # what shines: the turquoise, the irises, the golden light on the blade's edge; and, once she is enraged, all of it in embers
    teal, iris = set(RAMP['teal']) | {rgb('#0d4c63')}, {rgb(c): e for c, e in (('#4a1a04', '#7a0a00'), ('#7a3206', '#b01500'), ('#c9701a', '#f03a0c'), ('#e39b2e', '#ff7a22'), ('#f7c860', '#ffd27a'))}
    ember = [rgb(c) for c in ('#3a0a06', '#6b1206', '#a82408', '#e2500e', '#ff9130', '#ffdc8c')]
    glow, hot, rage = [Image.new('RGBA', img.size, (0, 0, 0, 0)) for _ in range(3)]
    rage = img.copy()
    # (not the collar: a glowing curve under her face looks like a grin)
    cool = set()
    for p in PARTS:
        if p['name'].startswith('colar'):
            for f in p['faces']:
                us, vs = zip(*f['uv'])
                cool |= {(x, y) for x in range(int(min(us)), int(max(us)) + 1) for y in range(int(min(vs)), int(max(vs)) + 1)}
    for y in range(img.height):
        for x in range(img.width):
            c = img.getpixel((x, y))
            if c[3] == 0:
                continue
            c = c[:3]
            if (c in teal or turquoise(c)) and (x, y) in cool:
                continue
            if c in teal or turquoise(c):
                i = RAMP['teal'].index(c) if c in RAMP['teal'] else max(0, min(5, int(max(c) / 38) - 1))
                e = ember[i]
                rage.putpixel((x, y), e + (255,))
                if i >= 2:
                    glow.putpixel((x, y), tuple(int(v * 0.55) for v in c) + (255,))
                hot.putpixel((x, y), tuple(int(v * 0.85) for v in e) + (255,))
            elif c in iris:
                e = rgb(iris[c])
                rage.putpixel((x, y), e + (255,))
                glow.putpixel((x, y), tuple(int(v * 0.7) for v in c) + (255,))
                hot.putpixel((x, y), e + (255,))
    skins = os.path.join(ROOT, 'src/main/resources/assets/otherside/textures/entity')
    for name, im in (('dune_guardian', img), ('dune_guardian_enraged', rage), ('dune_guardian_glow', glow), ('dune_guardian_glow_enraged', hot)):
        im.save(os.path.join(skins, name + '.png'))
    r = lambda v: [round(float(a), 3) for a in v]
    names = [g[0] for g in GROUPS]
    assert len(set(names)) == len(names), names
    # parents first
    done, order = set([None]), []
    while len(order) < len(GROUPS):
        for g in GROUPS:
            if g[0] not in done and g[1] in done:
                done.add(g[0])
                order.append(g)
    data = {'name': 'dune_guardian', 'texture': list(img.size), 'groups': [{'name': g[0], 'parent': g[1], 'origin': r(g[2])} for g in order],
            'parts': [{'name': p['name'], 'group': p['group'], 'verts': [r(v) for v in p['verts']], 'faces': [{'v': f['v'], 'uv': f['uv']} for f in p['faces']]} for p in PARTS]}
    assert all(p['group'] in done for p in PARTS)
    with open(os.path.join(OUT, 'dune_guardian.json'), 'w', encoding='utf-8', newline='\n') as f:
        json.dump(data, f)
    print(len(PARTS), 'meshes', sum(len(p['faces']) for p in PARTS), 'faces', len(order), 'bones, texture', img.size)


if __name__ == '__main__':
    main()
