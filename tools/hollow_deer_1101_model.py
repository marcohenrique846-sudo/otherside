#!/usr/bin/env python3
"""1.101.0: the deer of the Spirit Dimension's night, after Marco's sheet (four views on white): a great black stag, its muscles drawn in
lines, a mane of feathers about the neck, a bare skull with square sockets and a point of light in each, wide antlers of angled prisms. A texel
is a unit (six pixels of the sheet). Then hollow_deer_1101_model.js inside Blockbench, and
    python tools/bbmodel_to_java.py blockbench/hollow_deer.bbmodel HollowDeer hollow_deer"""
import shutil

from mob_model import *

COAT = ['#0a0c10', '#11141a', '#181c23', '#20252e', '#2a303b', '#38404d', '#4a5362']
SKULL = ['#4b4142', '#6d6060', '#8c7d7c', '#a69896', '#bfb4b2', '#d5cfd0']
SILVER = ['#7c8794', '#9aa7b4', '#b9c5d0', '#d3dde6', '#eaf1f6']
ANTLER = ['#5d5051', '#7b6c6b', '#978684', '#b09f9b', '#c7bab5']
VOID = '#120a0a'


def coat(b, x, y, z, n, lift=0.0):
    seed = sum(ord(c) for c in b['name']) % 97
    a, c = flat(x, y, z, n)
    (x0, y0, z0), (x1, y1, z1) = b['from'], b['to']
    at = 2.2 + (smooth(a / 3.5, c / 5, seed) - 0.5) * 1.8 + (h(math.floor(a), math.floor(c / 2), seed) - 0.5) * 0.9 + lift
    if n not in ('up', 'down') and y1 - y < 1:
        at += 0.8
    return pick(COAT, at + (0.6 if n == 'up' else -1.2 if n == 'down' else 0))


def lined(lines):
    """A coat with its muscles drawn: polylines on the outer side, (z, y) from the box's front top; lit above, dark below."""
    def near(p, a, c):
        (az, ay), (bz, by) = a, c
        vz, vy = bz - az, by - ay
        t = max(0, min(1, ((p[0] - az) * vz + (p[1] - ay) * vy) / max(1e-6, vz * vz + vy * vy)))
        return math.hypot(p[0] - az - vz * t, p[1] - ay - vy * t)

    def paint(b, x, y, z, n):
        if n in ('east', 'west') and (n == 'east') == (b['name'][-1] != 'D') or n in ('east', 'west') and b['name'][-2] != '_':
            p = (z - b['from'][2], b['to'][1] - y)
            for line in lines:
                for i in range(len(line) - 1):
                    if near(p, line[i], line[i + 1]) < 0.55:
                        return COAT[5]
                    if near((p[0], p[1] - 1), line[i], line[i + 1]) < 0.55:
                        return COAT[0]
        return coat(b, x, y, z, n)
    return paint


def feather(b, x, y, z, n):
    (x0, y0, z0), (x1, y1, z1) = b['from'], b['to']
    seed = sum(ord(c) * (i + 1) for i, c in enumerate(b['name'])) % 211
    down = y1 - y
    if n in ('north', 'south'):
        mid = abs(x - (x0 + x1) / 2)
        if down > (y1 - y0) - 1 and mid > 0.6:
            return None                                               # its point
        return pick(COAT, 1.6 + h(seed, 5) * 1.6 + (0.9 if mid < 0.6 else 0) + (1.0 if down > (y1 - y0) - 2 else -0.5 if down < 2 else 0))
    return pick(COAT, 1.4)


def bone(b, x, y, z, n, lift=0.0):
    a, c = flat(x, y, z, n)
    seed = sum(ord(k) for k in b['name']) % 31
    return pick(SKULL, 3.0 + (smooth(a / 2.6, c / 2.0, seed) - 0.5) * 2.4 + lift + (0.6 if n == 'up' else -1.6 if n == 'down' else 0))


def silver(b, x, y, z, n, lift=0.0):
    a, c = flat(x, y, z, n)
    return pick(SILVER, 2.4 + (smooth(a / 2.2, c / 2.2, 9) - 0.5) * 2.4 + lift)


def cranium(b, x, y, z, n, eyes=False):
    (x0, y0, z0), (x1, y1, z1) = b['from'], b['to']
    if n in ('east', 'west'):
        deep, down = math.floor(z - z0), math.floor(y1 - y)
        if 1 <= deep <= 5 and 1 <= down <= 5:
            if deep in (1, 5) or down in (1, 5):
                return None if eyes else pick(SKULL, 4.6 if down == 1 or deep == 1 else 1.0)      # the rim
            if deep in (2, 3) and down == 3:
                return '#fff6e0'
            return None if eyes else ('#3a1e16' if deep == 4 or down == 2 else VOID)
    if eyes:
        return None
    if n == 'up' or n == 'north':
        return silver(b, x, y, z, n, -0.8 if abs(x) > x1 - 1 else 0.4 if abs(x) < 1 else 0)
    return bone(b, x, y, z, n)


def muzzle(b, x, y, z, n):
    (x0, y0, z0), (x1, y1, z1) = b['from'], b['to']
    if n == 'up':
        return silver(b, x, y, z, n, 0.5 if abs(x) < 1 else -0.4)
    if n == 'north':
        down = y1 - y
        if 1 <= down < 4 and abs(x) < 2 and (down < 2 or abs(x) > 1):
            return '#050507'
        return silver(b, x, y, z, n, 0.3)
    if n in ('east', 'west') and 2 <= y1 - y < 3 and z > z0 + 2:
        return pick(SKULL, 0.9)
    return bone(b, x, y, z, n)


def horn(b, x, y, z, n):
    a, c = flat(x, y, z, n)
    (x0, y0, z0), (x1, y1, z1) = b['from'], b['to']
    seed = sum(ord(k) for k in b['name']) % 53
    at = 2.2 + (h(math.floor(a), math.floor(c / 3), seed) - 0.5) * 1.8 + {'up': 1.4, 'down': -1.2, 'north': 0.4, 'south': -0.4}.get(n, 0)
    return pick(ANTLER, at)


def hoof(b, x, y, z, n):
    return pick(['#050608', '#0c0e12', '#171a20', '#242932'], 1.2 + (1.2 if n == 'up' else 0) + (h(math.floor(x + z), math.floor(y), 3) - 0.5))


GROUPS = [
    ['veado', None, [0, 0, 0], [0, 0, 0]],
    ['corpo', 'veado', [0, 32, 5], [0, 0, 0]],
    ['pescoco', 'corpo', [0, 34, -9], [0, 0, 0]],
    ['cabeca', 'pescoco', [0, 47, -18], [0, 0, 0]],
    ['mandibula', 'cabeca', [0, 42, -21], [0, 0, 0]],
    ['cauda', 'corpo', [0, 39, 20], [0, 0, 0]],
]
for s, k in ((1, 'E'), (-1, 'D')):
    GROUPS += [
        ['galhada_' + k, 'cabeca', [s * 3.4, 50, -19.5], [0, 0, 0]],
        ['frente_' + k, 'corpo', [s * 5, 31, -9], [0, 0, 0]],
        ['frente_canela_' + k, 'frente_' + k, [s * 5, 17, -10], [0, 0, 0]],
        ['frente_casco_' + k, 'frente_canela_' + k, [s * 5, 5, -11.5], [0, 0, 0]],
        ['tras_' + k, 'corpo', [s * 5, 32, 14], [0, 0, 0]],
        ['tras_canela_' + k, 'tras_' + k, [s * 5, 17, 20.6], [0, 0, 0]],
        ['tras_casco_' + k, 'tras_canela_' + k, [s * 5, 5, 21.6], [0, 0, 0]],
    ]

RIBS = lined([[(4, 5), (5, 9), (4, 13)], [(6.5, 4), (7.5, 8), (6.5, 13)], [(9, 4), (10, 8), (9, 12)], [(11, 5), (11.5, 9), (10.5, 12)]])


def boxes():
    out = [
        box('peito', 'corpo', [-6.5, 23.5, -13], [6.5, 39.5, 0], coat, 0.0),
        box('tronco', 'corpo', [-6, 24.5, -4], [6, 39.5, 19], RIBS),
        box('garupa', 'corpo', [-6.5, 27.5, 9], [6.5, 39.5, 22], coat, 0.0),
        rod('pescoco', 'pescoco', (0, 31, -8), (0, 49, -16.4), 9, 11, coat),
        box('cranio', 'cabeca', [-4.5, 43, -28], [4.5, 50, -18], cranium, 0.0, [-8, 0, 0], [0, 47, -18]),
        box('fronte', 'cabeca', [-3.5, 49.4, -26.5], [3.5, 51.4, -18.5], lambda b, x, y, z, n: silver(b, x, y, z, n, 0.4 if n == 'up' else -0.8), 0.0, [-8, 0, 0], [0, 47, -18]),
        box('focinho', 'cabeca', [-3, 42.2, -34], [3, 47.2, -27], muzzle, 0.0, [-15, 0, 0], [0, 47, -24]),
        box('ponte', 'cabeca', [-2, 47, -32], [2, 49, -26], lambda b, x, y, z, n: silver(b, x, y, z, n, 0.2), 0.0, [-18, 0, 0], [0, 47, -25]),
        box('mandibula', 'mandibula', [-2.5, 38, -32], [2.5, 40, -20], bone, 0.0, [-5, 0, 0], [0, 40, -21]),
        box('mandibula_fundo', 'mandibula', [-3.5, 38.6, -24], [3.5, 43.6, -19], bone, -0.05),
        box('bigode', 'corpo', [-4, 20.5, -12.5], [4, 24.5, -8.5], coat),
    ]
    for i in range(6):
        for s in (1, -1):
            z = -32.2 + i * 1.9
            out.append(box(f'dente_{i}_{s}', 'cabeca', [s * 2.4 - 0.5, 39.8 + i * 0.12, z], [s * 2.4 + 0.5, 41.8 + i * 0.12, z + 1], lambda b, x, y, z, n: pick(SKULL, 4.5), 0.04))
            if i < 5:
                out.append(box(f'dente_baixo_{i}_{s}', 'mandibula', [s * 2 - 0.5, 38.2 + i * 0.12, z + 0.9], [s * 2 + 0.5, 40.2 + i * 0.12, z + 1.9], lambda b, x, y, z, n: pick(SKULL, 4.2), -0.02))
    # the mane: rows of feathers, each over the next, from the chest to the nape
    n = 0
    for row in range(9):
        t = row / 8
        cy, cz = 31.5 + 18.5 * t, -9.2 - 6.6 * t
        rx, rz = 6.5 - 1.3 * t, 7.6 - 2.2 * t
        many = 14 if row < 6 else 12
        for i in range(many):
            a = 2 * math.pi * (i + (row % 2) * 0.5) / many
            ox, oz = -math.sin(a), -math.cos(a)
            if row < 3 and oz > 0.35:
                continue                                              # the back begins there
            if row > 6 and oz < -0.45:
                continue                                              # the skull is there
            long = 7 if row < 7 else 5
            top = (rx * ox, cy + (1.5 if oz > 0 else 0) + h(row, i) * 1.2, cz + rz * oz)
            out.append(box(f'pena_{n}', 'pescoco', [top[0] - 1.5, top[1] - long, top[2] - 0.5], [top[0] + 1.5, top[1], top[2] + 0.5], feather, 0.0,
                           [12 + 12 * h(row, i, 2), math.degrees(a), (h(row, i, 4) - 0.5) * 10], list(top)))
            n += 1
    for i in range(9):                                                # those that hang before the chest
        x = (i % 5 - 2) * 2.3 + (i // 5) * 1.1
        top = (x, 31 - (i // 5) * 3.4, -14.2 + abs(x) * 0.25)
        out.append(box(f'pena_{n + i}', 'pescoco', [x - 1.5, top[1] - 7, top[2] - 0.5], [x + 1.5, top[1], top[2] + 0.5], feather, 0.0, [7, x * -4, 0], list(top)))
    for i in range(12):                                               # the tail
        x, k = (i % 3 - 1) * 1.6, i // 3
        top = (x, 40.6 - k * 0.6, 19.4 + k * 1.5)
        out.append(box(f'pena_cauda_{i}', 'cauda', [x - 1.5, top[1] - 6, top[2] - 0.5], [x + 1.5, top[1], top[2] + 0.5], feather, 0.0, [-(66 - k * 14), x * 10, 0], list(top)))
    haunch = lined([[(3, 3), (6, 5), (7, 10)], [(5.5, 2), (9, 5), (9.5, 11)], [(8, 1.5), (11.5, 5), (11.5, 11)]])
    shoulder = lined([[(3, 4), (4, 9), (7, 15)], [(5, 3), (6.5, 9), (9, 14)], [(2, 7), (3, 12), (5, 16)]])
    for s, k in ((1, 'E'), (-1, 'D')):
        P = lambda x, y, z: (s * x, y, z)

        def b(name, group, x0, x1, y0, y1, z0, z1, paint, inflate=0.0, rotation=None, pivot=None):
            lo, hi = (x0, x1) if s > 0 else (-x1, -x0)
            out.append(box(name + '_' + k, group, [lo, y0, z0], [hi, y1, z1], paint, inflate, rotation, pivot))
        # before
        b('ombro', 'frente_' + k, 2.6, 7.6, 20, 34, -14.5, -4.5, shoulder, 0.0, [5, 0, 0], [s * 5, 27, -9])
        out.append(rod('frente_braco_' + k, 'frente_' + k, P(5, 15.6, -10), P(5, 22, -9.4), 5, 7, coat, -0.05))
        out.append(rod('frente_canela_' + k, 'frente_canela_' + k, P(5, 4.4, -11.4), P(5, 17, -9.9), 4, 5, coat))
        out.append(rod('frente_osso_' + k, 'frente_canela_' + k, P(7, 6, -11.2), P(7, 16, -10), 1, 2, lambda b, x, y, z, n: pick(COAT, 4.4), -0.1))
        b('frente_boleto', 'frente_casco_' + k, 2.6, 7.4, 3, 7, -14, -9, coat, -0.05, [8, 0, 0], [s * 5, 5, -11.5])
        for i, x in enumerate((2.6, 5.1)):
            b(f'frente_casco_{i}', 'frente_casco_' + k, x, x + 2, 0, 3, -15.5, -10.5, hoof, 0.1)
        # behind
        b('anca', 'tras_' + k, 2.4, 7.4, 23, 38, 7.5, 21.5, haunch, 0.0, [-6, 0, 0], [s * 5, 32, 14])
        out.append(rod('tras_coxa_' + k, 'tras_' + k, P(5, 16.4, 20.6), P(5, 28, 12.4), 5, 8, coat, -0.05, 1))
        b('jarrete', 'tras_canela_' + k, 2.7, 7.3, 14.4, 18.4, 17.6, 23.6, coat, 0.0, [-20, 0, 0], [s * 5, 16.4, 20.6])
        out.append(rod('tras_canela_' + k, 'tras_canela_' + k, P(5, 4.4, 21.8), P(5, 16.4, 20.4), 4, 5, coat))
        out.append(rod('tras_osso_' + k, 'tras_canela_' + k, P(7, 6, 21.6), P(7, 15, 20.6), 1, 2, lambda b, x, y, z, n: pick(COAT, 4.4), -0.1))
        b('tras_boleto', 'tras_casco_' + k, 2.6, 7.4, 3, 7, 18.8, 23.8, coat, -0.05, [8, 0, 0], [s * 5, 5, 21.6])
        for i, x in enumerate((2.6, 5.1)):
            b(f'tras_casco_{i}', 'tras_casco_' + k, x, x + 2, 0, 3, 17.8, 22.8, hoof, 0.1)
        # the antlers: prisms end to end, read off the front view (x, y) and the side view (z)
        beam = [((3, 50, -19.6), (7, 52.6, -18.4), 3), ((7, 52.6, -18.4), (16, 55.4, -15.4), 3), ((16, 55.4, -15.4), (21.4, 62, -14), 3), ((21.4, 62, -14), (21.2, 72.4, -18.6), 2),
                ((9.6, 53.4, -17.6), (12, 58.4, -18.6), 2), ((12, 58.4, -18.6), (10, 62.4, -19.6), 1),
                ((21.6, 62.4, -14), (24.6, 66.4, -12.4), 2), ((24.6, 66.4, -12.4), (28, 70.2, -13), 2),
                ((22.6, 63.6, -13.6), (22.8, 68, -10.8), 2), ((22.8, 68, -10.8), (22.4, 71.4, -11), 1),
                ((16.4, 55.6, -15.2), (19.8, 57.2, -11.8), 2), ((19.8, 57.2, -11.8), (20.4, 60.2, -10.4), 1)]
        for i, (a, c, w) in enumerate(beam):
            out.append(rod(f'galho_{i}_{k}', 'galhada_' + k, P(*a), P(*c), w, w, horn, 0.15 if w == 1 else 0.0, 1.0 if w > 1 else 0.4))
    return out


if __name__ == '__main__':
    write('hollow_deer', 'VeadoEspiritual', GROUPS, boxes(), 256, {
        'hollow_deer': lambda b, x, y, z, n: b['paint'](b, x, y, z, n),
        'hollow_deer_eyes': lambda b, x, y, z, n: cranium(b, x, y, z, n, True) if b['name'] == 'cranio' else None})
    shutil.copy(os.path.join(ROOT, 'build/hollow_deer/hollow_deer_eyes.png'), os.path.join(ROOT, 'src/main/resources/assets/otherside/textures/entity/hollow_deer_eyes.png'))
