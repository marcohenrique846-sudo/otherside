#!/usr/bin/env python3
"""1.101.0: what a Flesh Rat becomes after ten meals, after Marco's sheet (four views on black): a stooping giant of raw flesh with a rat's
head and broken ears, a caved-in belly under a wide ribbed chest, arms that hang to its knees, bone breaking out of its shoulders and all
along its spine. A texel is a unit; drawn at full size (16 units to a block). Then flesh_brute_1101_model.js inside Blockbench, and
    python tools/bbmodel_to_java.py blockbench/flesh_brute.bbmodel FleshBrute flesh_brute"""
from mob_model import *

FLESH = ['#74283a', '#8d364a', '#a4455a', '#b95468', '#c96678', '#d47c8a', '#de949d']
BONE = ['#8f8468', '#b3a888', '#cfc6a6', '#e2dcc2', '#f0ecd8']
VOID = ['#0c0508', '#2a0c14', '#4a1420']


def flesh(b, x, y, z, n, lift=0.0):
    """Mottled: patches two texels wide over broad ones, as if skinned."""
    seed = sum(ord(c) for c in b['name']) % 97
    a, c = flat(x, y, z, n)
    (x0, y0, z0), (x1, y1, z1) = b['from'], b['to']
    at = 3.1 + (smooth(a / 4.5, c / 6.0, seed) - 0.5) * 3.4 + (h(math.floor(a / 2), math.floor(c / 2), seed + 3) - 0.5) * 2.0 + lift
    if h(math.floor(a / 2), math.floor(c / 3), seed + 9) > 0.93:
        at -= 1.7                                                     # a wound
    if n == 'up':
        at += 0.7
    elif n == 'down':
        at -= 1.4
    elif n == 'south':
        at -= 0.3
    elif n in ('east', 'west'):
        at -= 0.2
    return pick(FLESH, at)


def bone(b, x, y, z, n):
    a, c = flat(x, y, z, n)
    return pick(BONE, 2.6 + (h(math.floor(a), math.floor(c), 5) - 0.5) * 1.6 + (0.9 if n == 'up' else -1.4 if n == 'down' else 0))


def chest(b, x, y, z, n):
    (x0, y0, z0), (x1, y1, z1) = b['from'], b['to']
    up = y - y0
    if n in ('north', 'east', 'west') and up < 7.5:
        # ribs: dark hollows that fall away from the breastbone
        off = abs(x) * 0.35 if n == 'north' else 1.9 + (z - z0) * 0.12
        if (up + off) % 3 < 1 and not (n == 'north' and abs(x) < 1):
            return pick(FLESH, 0.4 + h(math.floor(x), math.floor(y), math.floor(z)) * 0.9)
    if n == 'south' and h(math.floor(x), math.floor(y), 31) > (0.66 if up > 5 else 0.84) - (0.35 if abs(x) < 1 else 0) \
            or n in ('east', 'west') and z > z0 + 3 and up > 6 and h(math.floor(z), math.floor(y), 33 if n == 'east' else 34) > 0.66 \
            or n == 'up' and h(math.floor(x), math.floor(z), 35) > 0.6:
        return bone(b, x, y, z, n)
    return flesh(b, x, y, z, n)


def belly(b, x, y, z, n):
    if n == 'south' and h(math.floor(x), math.floor(y), 37) > 0.8 - (0.3 if abs(x) < 1 else 0):
        return bone(b, x, y, z, n)
    return flesh(b, x, y, z, n, -0.5 if n in ('east', 'west') else 0.0)


def shoulder(b, x, y, z, n):
    if y > b['to'][1] - 5 and n not in ('up', 'down') and (n != 'north') and h(math.floor(x), math.floor(y), math.floor(z)) > 0.62:
        return bone(b, x, y, z, n)
    return flesh(b, x, y, z, n)


def skull(b, x, y, z, n):
    (x0, y0, z0), (x1, y1, z1) = b['from'], b['to']
    if n in ('east', 'west'):
        deep, down = math.floor(z - z0), math.floor(y1 - y)
        if deep == 1 and down == 2:
            return VOID[0]
        if deep <= 2 and 1 <= down <= 3:
            return pick(FLESH, 0.4 if down == 1 else 1.2)
    if n == 'north' and abs(x) > 3 and math.floor(y1 - y) == 2:
        return VOID[0]
    if n == 'south' and y < y0 + 5 and h(math.floor(x), math.floor(y), 41) > 0.72:
        return bone(b, x, y, z, n)
    return flesh(b, x, y, z, n)


def snout(b, x, y, z, n):
    (x0, y0, z0), (x1, y1, z1) = b['from'], b['to']
    if n == 'north':
        across, down = abs(x), math.floor(y1 - y)
        if down == 1 and 0.6 < across < 1.5:
            return VOID[2]                                            # the nostrils
        if down == 0:
            return pick(FLESH, 4.6)
    if n == 'down':
        return VOID[2] if abs(x) < 1.5 else pick(FLESH, 1.0)
    return flesh(b, x, y, z, n, 0.2)


def jaw(b, x, y, z, n):
    (x0, y0, z0), (x1, y1, z1) = b['from'], b['to']
    if n == 'up' and x0 + 1 < x < x1 - 1 and z > z0 + 1:
        return pick(['#4a1420', '#7c2436', '#9c3448'], 1 + (h(math.floor(x), math.floor(z / 2), 3) - 0.5) * 2)
    return flesh(b, x, y, z, n, -0.3)


def drool(b, x, y, z, n):
    return '#e6e2dc' if h(math.floor(y), 3, 1) > 0.3 else '#c8b8b8'


GROUPS = [
    ['bruto', None, [0, 0, 0], [0, 0, 0]],
    ['corpo', 'bruto', [0, 29, 2], [0, 0, 0]],
    ['tronco', 'corpo', [0, 32, 2.5], [0, 0, 0]],
    ['peito', 'tronco', [0, 38, 2.5], [0, 0, 0]],
    ['pescoco', 'peito', [0, 46, -3], [0, 0, 0]],
    ['cabeca', 'pescoco', [0, 49, -7], [0, 0, 0]],
    ['mandibula', 'cabeca', [0, 46.6, -8], [0, 0, 0]],
]
for s, k in ((1, 'E'), (-1, 'D')):
    GROUPS += [
        ['orelha_' + k, 'cabeca', [s * 3.2, 52, -7], [0, 0, 0]],
        ['ponta_' + k, 'orelha_' + k, [s * 4.8, 56, -7], [0, 0, 0]],
        ['braco_' + k, 'peito', [s * 7.3, 46, -0.8], [0, 0, 0]],
        ['antebraco_' + k, 'braco_' + k, [s * 8.6, 31.5, -0.4], [0, 0, 0]],
        ['mao_' + k, 'antebraco_' + k, [s * 9.6, 17, -3.5], [0, 0, 0]],
        ['dedos_' + k, 'mao_' + k, [s * 9.8, 13, -3.6], [0, 0, 0]],
        ['perna_' + k, 'corpo', [s * 4.4, 29.5, 1.4], [0, 0, 0]],
        ['canela_' + k, 'perna_' + k, [s * 4.4, 15.4, -1.3], [0, 0, 0]],
        ['pe_' + k, 'canela_' + k, [s * 4.4, 2.6, 1.3], [0, 0, 0]],
    ]


def boxes():
    out = [
        box('quadril', 'corpo', [-4.5, 26.8, -0.5], [4.5, 32.8, 5.5], flesh, 0.05, [-6, 0, 0], [0, 30, 2.5]),
        rod('barriga', 'tronco', (0, 31, 3), (0, 39.5, 2.2), 7, 5, belly, 0.1),
        rod('peito', 'peito', (0, 36.6, 3.4), (0, 47.2, -1.8), 12, 9, chest),
        rod('pescoco', 'pescoco', (0, 45.2, -2.2), (0, 49.5, -7.2), 7, 6, skull_neck, 0.05, 1),
        box('cranio', 'cabeca', [-4, 46, -12], [4, 53, -5], skull, 0.0, [4, 0, 0], [0, 49, -7]),
        box('testa', 'cabeca', [-4, 50.6, -13], [4, 52.6, -11], flesh, 0.12, [4, 0, 0], [0, 49, -7]),
        box('focinho', 'cabeca', [-2.5, 46.8, -18], [2.5, 50.8, -11.5], snout, 0.0, [5, 0, 0], [0, 49, -11.5]),
        box('mandibula', 'mandibula', [-2.5, 44.6, -15], [2.5, 46.6, -7], jaw, 0.0, [-24, 0, 0], [0, 46.6, -8]),
    ]
    # the teeth: above, along the snout; below, on the jaw
    up = dict(rotation=[5, 0, 0], pivot=[0, 49, -11.5])
    low = dict(rotation=[-24, 0, 0], pivot=[0, 46.6, -8])
    for i, (x, z, t) in enumerate(((-2.4, -17.9, 2), (-0.9, -18, 1), (0.1, -18, 1), (1.4, -17.9, 2), (-2.5, -15.6, 1), (1.5, -15.6, 1), (-2.5, -13.4, 2), (1.5, -13.4, 2))):
        out.append(box(f'dente_{i}', 'cabeca', [x, 46.9 - t, z], [x + 1, 46.9, z + 1], bone, 0.02, **up))
    for i, (x, z, t) in enumerate(((-2.5, -15, 2), (-1, -15, 1), (0.2, -15, 1), (1.5, -15, 2), (-2.5, -12.8, 1), (1.5, -12.8, 1), (-2.5, -10.8, 1), (1.5, -10.8, 1))):
        out.append(box(f'dente_baixo_{i}', 'mandibula', [x, 46.5, z], [x + 1, 46.5 + t, z + 1], bone, 0.02, **low))
    for i, (x, y, z, t, g) in enumerate(((-2.3, 45, -16.4, 3, 'cabeca'), (1.6, 45.4, -14, 4, 'cabeca'), (-1.8, 41.6, -14, 4, 'mandibula'), (2.0, 41.8, -13, 3, 'mandibula'))):
        out.append(box(f'baba_{i}', g, [x - 0.5, y - t, z - 0.5], [x + 0.5, y, z + 0.5], drool, -0.36))
    # the spine: a row of bones that stand out of the back, from the nape to the hips
    spine = [(51.6, -2.6), (50.8, 0.6), (48.6, 3.0), (46.0, 4.2), (43.4, 5.5), (40.8, 6.8), (38.2, 7.6), (35.4, 6.2), (32.8, 6.2), (30.2, 6.2)]
    for i, (y, z) in enumerate(spine):
        g = 'peito' if y > 36.5 else 'tronco' if y > 32 else 'corpo'
        big = 2 if i < 7 else 1
        out.append(box(f'espinho_{i}', g, [-1, y - big / 2, z - 1], [1, y + big / 2, z + 1], bone, 0.0, [-28 if i < 7 else -4, 0, 0]))
    # splinters on the shoulders and the back
    for i, (x, y, z) in enumerate(((3, 48.4, -0.6), (4.8, 49, 1.2), (2.6, 48.6, 2.6), (4.2, 47, 3.4), (2.6, 45, 4.4), (5, 44, 4.9), (3.6, 41.6, 6), (5.2, 47.4, -2.8), (5.7, 46, 3.8), (2.6, 39.4, 7.2))):
        for s in (1, -1):
            j = s * (0.0 if s > 0 else 0.4)
            out.append(box(f'lasca_{i}_{"E" if s > 0 else "D"}', 'peito', [s * x - 0.5, y - 0.5 + j, z - 0.5], [s * x + 0.5, y + 0.5 + j, z + 0.5], bone, 0.12 if i % 3 else 0.35, [-28, 0, s * 12 * (i % 3 - 1)]))
    for s, k in ((1, 'E'), (-1, 'D')):
        P = lambda x, y, z: (s * x, y, z)

        def b(name, group, x0, x1, y0, y1, z0, z1, paint, inflate=0.0, rotation=None, pivot=None):
            lo, hi = (x0, x1) if s > 0 else (-x1, -x0)
            out.append(box(name + '_' + k, group, [lo, y0, z0], [hi, y1, z1], paint, inflate, rotation, pivot))
        out.append(rod('orelha_' + k, 'orelha_' + k, P(3.0, 51.6, -7), P(5.0, 56, -7), 2, 4, flesh, 0.0, 0.6))
        out.append(rod('ponta_' + k, 'ponta_' + k, P(4.7, 56.1, -7), P(8.2, 51.8, -7.3), 2, 4, flesh, -0.08, 0.4))
        out.append(rod('braco_' + k, 'braco_' + k, P(8.6, 31.5, -0.4), P(7.3, 47, -0.8), 3, 4, shoulder, 0.1))
        out.append(rod('antebraco_' + k, 'antebraco_' + k, P(9.6, 17, -3.5), P(8.6, 32, -0.4), 3, 4, flesh))
        b('palma', 'mao_' + k, 8.1, 11.1, 13, 17.4, -5.6, -1.6, flesh, 0.12)
        for i, (z, out_x) in enumerate(((-5.4, 10.6), (-4.1, 10.9), (-2.8, 10.6))):
            out.append(rod(f'dedo_{i}_{k}', 'dedos_' + k, P(out_x, 13.4, z + 0.4), P(out_x - 0.3, 10.2, z), 1, 1, flesh, 0.1))
            out.append(rod(f'garra_{i}_{k}', 'dedos_' + k, P(out_x - 0.3, 10.4, z), P(out_x - 1.8, 8.2, z - 0.2), 1, 1, bone, 0.08))
        out.append(rod('polegar_' + k, 'dedos_' + k, P(8.4, 15.2, -5.2), P(7.6, 12, -6), 1, 1, flesh, 0.12))
        out.append(rod('garra_polegar_' + k, 'dedos_' + k, P(7.6, 12.1, -6), P(7.8, 10, -6.2), 1, 1, bone, 0.08))
        out.append(rod('coxa_' + k, 'perna_' + k, P(4.4, 15, -1.4), P(4.3, 30, 1.6), 4, 5, flesh, 0.15))
        out.append(rod('canela_' + k, 'canela_' + k, P(4.4, 1.6, 1.4), P(4.4, 16, -1.2), 3, 4, flesh))
        b('pe', 'pe_' + k, 2.2, 7.2, 0, 3, -4, 3.5, flesh, 0.0, [0, -s * 6, 0], [s * 4.6, 1.5, 1.5])
        for i, (x, far) in enumerate(((2.0, 6.0), (4.1, 6.8), (6.2, 6.2))):
            b(f'artelho_{i}', 'pe_' + k, x, x + 1, 0, 2, -far, -3.8, flesh, 0.25, [0, -s * (2 + 5 * i), 0], [s * 4.6, 1.5, 1.5])
            b(f'unha_{i}', 'pe_' + k, x, x + 1, 0, 2, -far - 1.4, -far + 0.6, bone, 0.2, [0, -s * (2 + 5 * i), 0], [s * 4.6, 1.5, 1.5])
    return out


def skull_neck(b, x, y, z, n):
    if n == 'south' and h(math.floor(x), math.floor(y), 43) > 0.6:
        return bone(b, x, y, z, n)
    return flesh(b, x, y, z, n, -0.3)


if __name__ == '__main__':
    write('flesh_brute', 'RatoDeCarneEvoluido', GROUPS, boxes(), 128, {'flesh_brute': lambda b, x, y, z, n: b['paint'](b, x, y, z, n)})
