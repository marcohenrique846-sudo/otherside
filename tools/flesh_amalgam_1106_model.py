#!/usr/bin/env python3
"""1.106.0: the Flesh Amalgam, after Marco's sheet (front, three-quarter, side and rear): a mound of raw flesh in slabs that lie on one another
like folds, a great eye high in front with folds like a chin under it, smaller eyes all over, a lump on each side with an eye and a crest of
bone, two rows of teeth set askew in its front, sickly patches, a stepped puddle of flesh before each corner. A texel is a unit of the sheet's
five pixels; the game draws it larger (FleshAmalgamRenderer). Two tentacles lie folded in its mouths. Then flesh_amalgam_1106_model.js inside
Blockbench, and
    python tools/bbmodel_to_java.py blockbench/flesh_amalgam.bbmodel FleshAmalgam flesh_amalgam"""
from mob_model import *

FLESH = ['#6e1f33', '#8f2f45', '#ae4058', '#c9526b', '#db667d', '#e67f90', '#f09aa6']
RAW = ['#5c0d1c', '#861428', '#a81f35', '#c23048']
SICK = ['#8b8a62', '#a9a87c', '#c5c49a', '#dcdcb6']
BONE = ['#7f8060', '#a3a47e', '#c6c6a0', '#e0dfbe', '#f0efd6']
GOLD = '#a8863c'


def local(b, x, y, z, n):
    """The two ways across a side from its middle, and half its breadth and height."""
    (x0, y0, z0), (x1, y1, z1) = b['from'], b['to']
    cx, cy, cz = (x0 + x1) / 2, (y0 + y1) / 2, (z0 + z1) / 2
    if n in ('north', 'south'):
        return x - cx, y - cy, (x1 - x0) / 2, (y1 - y0) / 2
    if n in ('east', 'west'):
        return z - cz, y - cy, (z1 - z0) / 2, (y1 - y0) / 2
    return x - cx, z - cz, (x1 - x0) / 2, (z1 - z0) / 2


def flesh(b, x, y, z, n, lift=0.0):
    """Blotches two and three texels wide over broad pale and dark ones; raw along the lower edge, where the next fold begins; sickly patches
    with runs under them."""
    seed = sum(ord(c) * (i + 1) for i, c in enumerate(b['name'])) % 997
    a, c = flat(x, y, z, n)
    u, v, hw, hh = local(b, x, y, z, n)
    at = 3.7 + (smooth(a / 6.0, c / 5.0, seed) - 0.5) * 2.8 + (h(math.floor(a / 2), math.floor(c / 2), seed + 3) - 0.5) * 1.5 + lift
    if n == 'up':
        at += 0.5
    elif n == 'down':
        at -= 2.2
    elif n not in ('up', 'down'):
        edge = v + hh
        if edge < 1.0:
            at -= 1.3
        elif hh * 2 - edge < 1.0:
            at += 0.8
        if min(hw - abs(u), 9) < 1.0:
            at -= 0.5
    sick = smooth(a / 3.4 + 7, c / 3.0, seed + 51)
    run = n not in ('up', 'down') and smooth(a / 1.3, c / 7.0, seed + 77) > 0.84 and smooth(a / 3.4 + 7, (c + 2.5) / 3.0, seed + 51) > 0.74
    if sick > 0.865 or run:
        return pick(SICK, 1.6 + (h(math.floor(a), math.floor(c), seed + 5) - 0.5) * 2.4)
    if h(math.floor(a / 2), math.floor(c / 2), seed + 9) > 0.99:
        return pick(RAW, 1.5 + h(math.floor(a), math.floor(c), 2) * 1.5)
    return pick(FLESH, at)


def eyed(*eyes, back=False):
    """Flesh with raw rings round where its eyes are set ({x, y} from the middle of its front)."""
    def paint(b, x, y, z, n):
        if n == ('south' if back else 'north'):
            u, v, _, _ = local(b, x, y, z, n)
            for ex, ey, r in eyes:
                far = math.hypot(u - ex, v - ey)
                if far < r + 1.3:
                    return pick(RAW, 1.0 + (h(math.floor(x), math.floor(y), 8)) * 2)
                if far < r + 2.1 and h(math.floor(x), math.floor(y), 9) > 0.55:
                    return RAW[3]
        return flesh(b, x, y, z, n)
    return paint


WHITE = ['#b98d86', '#d6b8ac', '#eaddcf', '#f6efe4']


def eye(b, x, y, z, n):
    """White, veined at its rim; a ring of old gold round the pupil. Each is a few crossed boxes, so that it looks round."""
    u, v, hw, hh = local(b, x, y, z, n)
    if n == b.get('looks', 'north'):
        r, side = max(abs(u), abs(v)), b['across']
        if side == 2:
            return '#14090c' if u < 0 and v < 0 else GOLD if u < 0 or v < 0 else '#efe3d6'
        if side == 3:
            return '#14090c' if r < 0.6 else GOLD if v > 0.6 and abs(u) < 0.6 or u < -0.6 and abs(v) < 0.6 else '#efe3d6'
        if side == 5:
            return '#14090c' if r < 0.6 else GOLD if r < 1.6 else '#f3e9dc' if h(math.floor(x * 2), math.floor(y * 2), 4) > 0.25 else '#d9bdb2'
    return pick(WHITE, 2.3 + (h(math.floor(x), math.floor(y), math.floor(z)) - 0.5) * 1.6 - (0.9 if n == 'down' else 0))


def iris(b, x, y, z, n):
    u, v, hw, hh = local(b, x, y, z, n)
    if n == 'north':
        if max(abs(u), abs(v)) < 1.6:
            return '#0c0608' if not (u > 0.6 and v > 0.6) else '#4a3a30'
        return '#7a5c24' if v > 1.6 or u < -1.6 else '#b8934a'
    return pick(WHITE, 2)


def maw(b, x, y, z, n):
    return pick(['#1c0409', '#340810', '#4e0f1b'], 0.6 + (h(math.floor(x), math.floor(y), math.floor(z)) - 0.5) * 2)


def bone(b, x, y, z, n):
    u, v, hw, hh = local(b, x, y, z, n)
    at = 2.4 + (h(math.floor(x), math.floor(y), math.floor(z)) - 0.5) * 1.3 + (v / max(hh, 1)) * 1.1
    if b['name'].startswith('dente') and v > hh - 1.2 and n not in ('up', 'down'):
        return RAW[2]
    return pick(BONE, at)


def limb(b, x, y, z, n):
    """A tentacle: darker above, pale ridges across, suckers of bone beneath."""
    i = math.floor(z)
    u = x - (b['from'][0] + b['to'][0]) / 2
    if n == 'down':
        return pick(BONE, 2.4) if i % 3 == 0 and abs(abs(u) - 0.5 * (b['to'][0] - b['from'][0]) * 0.5) < 0.8 else pick(FLESH, 5.2)
    return pick(FLESH, (1.8 if n == 'up' else 2.9) + (1.5 if i % 3 == 0 else 0) + (h(math.floor(x), math.floor(y), i) - 0.5) * 1.4)


def spot(b, x, y, z, n):
    return b['paint'](b, x, y, z, n)


GROUPS = [
    ['raiz', None, [0, 0, 0], [0, 0, 0]],
    ['base', 'raiz', [0, 0, 0], [0, 0, 0]],
    ['dobra1', 'base', [0, 11, 0], [0, 0, 0]],
    ['dobra2', 'dobra1', [0, 17, 0], [0, 0, 0]],
    ['dobra3', 'dobra2', [0, 23, 0], [0, 0, 0]],
    ['tronco', 'dobra3', [0, 28, 1], [0, 0, 0]],
    ['cabeca', 'tronco', [0, 36, -2], [0, 0, 0]],
    ['papada', 'cabeca', [0, 37, -13], [0, 0, 0]],
    ['olho', 'cabeca', [0, 42.6, -13.5], [0, 0, 0]],
    ['palpebra', 'cabeca', [0, 42.6, -13.5], [0, 0, 0]],
    ['boca_E', 'dobra2', [12, 15.5, -19], [0, 0, 0]],
    ['boca_D', 'dobra2', [-13, 21, -18], [0, 0, 0]],
]
LINKS = 9
for s, k in ((1, 'E'), (-1, 'D')):
    GROUPS += [['ombro_' + k, 'tronco', [s * 13, 35, 1], [0, 0, 0]], ['poca_' + k, 'base', [s * 19, 0, -20], [0, 0, 0]]]
    x, y = (12, 15) if s > 0 else (-13, 20.5)
    for i in range(LINKS):
        GROUPS.append([f'tentaculo_{k}_{i}', f'tentaculo_{k}_{i - 1}' if i else 'dobra1', [x, y, -14 - 6 * i], [0, 0, 0]])


def boxes():
    out = []

    def slab(name, group, c, size, paint=flesh, rot=(0, 0, 0), grow=0.0, pivot=None):
        out.append(box(name, group, [c[i] - size[i] / 2 for i in range(3)], [c[i] + size[i] / 2 for i in range(3)], paint, grow, list(rot), pivot))

    def both(name, group, c, size, paint=flesh, rot=(0, 0, 0), grow=0.0):
        """The same on either side: turned about y and z the other way round."""
        for s, k in ((1, 'E'), (-1, 'D')):
            slab(f'{name}_{k}', group.replace('#', k), (s * c[0], c[1], c[2]), size, paint, (rot[0], s * rot[1], s * rot[2]), grow)

    # ------------------------------------------------ what lies on the floor
    slab('fundo', 'base', (0, 7.5, 0.5), (40, 13, 42))
    both('frente', 'base', (8, 5, -23.5), (17, 9, 8), rot=(0, -4, 0))
    both('quina', 'base', (20.5, 7.5, -19.5), (14, 13, 8), rot=(0, -40, 0))
    both('lado', 'base', (24.5, 7.5, -6), (8, 13, 16), rot=(0, -3, 0))
    both('lado_tras', 'base', (25.2, 8.4, 9.5), (8, 15, 15), rot=(0, 3, 0))
    both('quina_tras', 'base', (21.5, 8.1, 20.5), (11, 14, 8), rot=(0, 42, 0))
    both('tras', 'base', (10.4, 8.5, 23.5), (22, 16, 8), rot=(0, 7, 0))
    both('aba', 'base', (11, 11.2, -19.5), (23, 4, 11), rot=(4, -10, 3))
    # ------------------------------------------------ the folds, one on another
    slab('dobra1_miolo', 'dobra1', (0, 15, 0), (36, 9, 34))
    both('dobra1_frente', 'dobra1', (9.2, 14.2, -17.8), (20, 6, 9), rot=(3, -13, -7))
    both('dobra1_quina', 'dobra1', (20, 15, -11.5), (12, 7, 12), rot=(0, -44, -4))
    both('dobra1_lado', 'dobra1', (20.6, 16, 4), (8, 7, 24), rot=(0, 2, -6))
    both('dobra1_tras', 'dobra1', (10.4, 18.6, 17.5), (23, 6, 9), rot=(-10, 7, -8))
    slab('dobra2_miolo', 'dobra2', (0, 21, 0), (30, 8, 28))
    both('dobra2_frente', 'dobra2', (8.6, 20.2, -15.8), (19, 6, 8), rot=(4, -16, -9))
    both('dobra2_quina', 'dobra2', (17.4, 21, -9), (10, 7, 10), rot=(0, -46, -6))
    both('dobra2_lado', 'dobra2', (17.4, 22.4, 4), (8, 7, 22), rot=(0, 2, -9))
    both('dobra2_tras', 'dobra2', (9.4, 24.2, 15.4), (21, 7, 8), eyed((6, 0.6, 1.5), back=True), rot=(-15, 8, -9))
    slab('dobra3_miolo', 'dobra3', (0, 27, 0), (26, 8, 24))
    both('dobra3_frente', 'dobra3', (8.2, 25.6, -14), (18, 5, 8), rot=(5, -18, -11))
    both('dobra3_lado', 'dobra3', (14.6, 27.4, 3), (8, 7, 20), rot=(0, 2, -12))
    both('dobra3_tras', 'dobra3', (8.9, 30, 13.2), (20, 7, 8), eyed((5, 0.4, 1.5), back=True), rot=(-19, 8, -11))
    # ------------------------------------------------ the body above them
    slab('tronco', 'tronco', (0, 36, 1), (26, 17, 22))
    both('bochecha', 'tronco', (13, 30.9, -12.2), (15, 10, 8), eyed((1.2, -0.4, 2.5)), rot=(9, -22, -19))
    both('costas', 'tronco', (7.9, 39.4, 12), (17, 14, 7), eyed((-3.5, 2.6, 1.5), (3.2, 3, 2.5), (-3.2, -3.4, 1.5), (4, -3.2, 1.5), back=True), rot=(-22, 7, -7))
    both('flanco', 'tronco', (13, 40.6, 3), (7, 10, 17), rot=(0, 3, 24))
    both('ombro', 'ombro_#', (19, 36.4, 0.5), (14, 13, 16), eyed((0.6, 0.4, 2.5)), rot=(0, -5, -33))
    both('ombro_dobra', 'ombro_#', (16.5, 29.5, 0), (9, 5, 15), rot=(0, 0, -24))
    # ------------------------------------------------ the head
    slab('cabeca', 'cabeca', (0, 41.5, -5), (22, 15, 17))
    slab('testa', 'cabeca', (0, 49, -4), (17, 5, 17))
    slab('topo', 'cabeca', (0, 51.4, -2.4), (12, 3, 13))
    both('tempora', 'cabeca', (10.2, 43.4, -4.2), (7, 12, 14), rot=(0, -12, 20))
    both('nuca', 'cabeca', (5.5, 47.4, 7), (12, 6, 9), rot=(-22, 0, -14))
    # the brow over the eye: steps
    slab('sobrolho', 'cabeca', (0, 48.2, -11.8), (13, 3, 4), rot=(-14, 0, 0))
    both('sobrolho_lado', 'cabeca', (6.6, 45.2, -12.6), (4, 8, 4), rot=(0, -12, 16))
    slab('orbita', 'cabeca', (0, 42.6, -12.6), (11, 11, 3), lambda b, x, y, z, n: pick(RAW, 1.6 + (h(math.floor(x), math.floor(y), 6) - 0.5) * 2) if n == 'north' else flesh(b, x, y, z, n))
    # the folds under it: a U in a U
    for i in range(4):
        half = 4.2 + 1.5 * i
        y = 36.6 - 2.5 * i
        z = -16.0 + 0.55 * i
        slab(f'papada_{i}', 'papada', (0, y, z), (round(half * 2), 3, 6), lift(-0.2 * i), rot=(-6, 0, 0))
        both(f'papada_lado_{i}', 'papada', (half + 1.7, y + 1.7, z + 0.7), (5, 3, 6), lift(-0.2 * i), rot=(-6, -14, 40))
    # ------------------------------------------------ the great eye, and the lid that comes down over it
    for i, (w, t, d, z) in enumerate(((9, 5, 5, -14.3), (7, 7, 5, -14.5), (5, 9, 5, -14.3), (5, 5, 5, -14.8))):
        slab(f'olho_{i}', 'olho', (0, 42.6, z), (w, t, d), iris if i == 3 else eye)
        out[-1]['across'] = 0
    slab('palpebra', 'palpebra', (0, 49.1, -14.0), (10, 5, 7), lift(-0.4))
    # ------------------------------------------------ the smaller eyes: set in, standing out a little
    def small(name, group, at, size, rot=(0, 0, 0), back=False):
        for i, (w, t) in enumerate(((5, 3), (3, 5)) if size == 5 else ((size, size),)):
            slab(f'globo_{name}_{i}', group, at, (w, t, 2), eye, rot, 0.03 * i)
            out[-1]['across'] = size
            out[-1]['looks'] = 'south' if back else 'north'
    for i, (x, y, z, r) in enumerate(((-3.8, 49.6, -12.9, 2), (2.3, 52.2, -9.3, 3), (2.6, 48.6, -13.6, 2), (-7.6, 47.4, -12.8, 2), (-7.9, 42.4, -14.4, 2), (-10.2, 37.6, -13.0, 2), (6.9, 42.6, -14.7, 2), (9.4, 39, -13.2, 2), (-5.4, 51.4, -7.6, 2))):
        small(f'cabeca_{i}', 'cabeca', (x, y, z), r, (0 if y < 51 else 35, -12 if x > 4 else 12 if x < -4 else 0, 0))

    def set_in(name, group, c, size, rot, at, r, back=False):
        """An eye on the front (or the back) of the slab at {c}: placed as the slab is turned."""
        rx, ry, rz = (math.radians(v) for v in rot)
        p = [at[0], at[1], (size[2] / 2 + 0.1) * (1 if back else -1)]
        y, z = p[1] * math.cos(rx) - p[2] * math.sin(rx), p[1] * math.sin(rx) + p[2] * math.cos(rx)
        x = p[0]
        x, z = x * math.cos(ry) + z * math.sin(ry), -x * math.sin(ry) + z * math.cos(ry)
        x, y = x * math.cos(rz) - y * math.sin(rz), x * math.sin(rz) + y * math.cos(rz)
        small(name, group, (c[0] + x, c[1] + y, c[2] + z), r, rot, back)
    for s, k in ((1, 'E'), (-1, 'D')):
        m = lambda c: (s * c[0], c[1], c[2])
        t = lambda r: (r[0], s * r[1], s * r[2])
        set_in('bochecha_' + k, 'tronco', m((13, 30.9, -12.2)), (15, 10, 8), t((9, -22, -19)), (1.2, -0.4), 5)
        set_in('ombro_' + k, 'ombro_' + k, m((19, 36.4, 0.5)), (14, 13, 16), t((0, -5, -33)), (0.6, 0.4), 5)
        for i, (x, y, r) in enumerate(((-3.5, 2.6, 3), (3.2, 3, 5), (-3.2, -3.4, 3), (4, -3.2, 3))):
            set_in(f'costas_{i}_{k}', 'tronco', m((7.9, 39.4, 12)), (17, 14, 7), t((-22, 7, -7)), (x, y), r, True)
        set_in('dobra2_' + k, 'dobra2', m((9.4, 24.2, 15.4)), (21, 7, 8), t((-15, 8, -9)), (6, 0.6), 3, True)
        set_in('dobra3_' + k, 'dobra3', m((8.9, 30, 13.2)), (20, 7, 8), t((-19, 8, -11)), (5, 0.4), 3, True)
    # ------------------------------------------------ the two mouths, askew, and their teeth
    slab('goela_D', 'boca_D', (-13, 19.6, -18.2), (13, 5, 5), maw, (0, 16, 9))
    slab('goela_E', 'boca_E', (11.6, 14.8, -20.4), (12, 5, 5), maw, (0, -13, -7))
    for i in range(6):
        x = -18.4 + i * 2.1
        slab(f'dente_D_{i}', 'boca_D', (x, 20.6 + (i % 2) * 0.3 - (x + 13) * -0.16, -20.9 - (x + 13) * 0.28), (1, 7 if 0 < i < 5 else 5, 1), bone, (-10, 16, 9 + (i - 2.5) * 2.2), 0.28)
    for i in range(5):
        x = 7.6 + i * 2.1
        slab(f'dente_E_{i}', 'boca_E', (x, 16.2 - (x - 11.6) * 0.12 + (i % 2) * 0.3, -23.1 + (x - 11.6) * 0.23), (1, 7 if i < 4 else 6, 1), bone, (-10, -13, -7 + (i - 2) * 2.4), 0.3)
    slab('presa_D', 'boca_D', (-17.4, 25.4, -17.6), (2, 2, 5), bone, (20, 30, 20))
    slab('presa_E', 'boca_E', (17, 20.6, -18), (2, 5, 2), bone, (-10, 0, 30))
    # ------------------------------------------------ the puddles: three steps
    for i, (w, t, d, y) in enumerate(((17, 2, 11, 1.0), (13, 2, 8, 2.5), (8, 2, 5, 3.9))):
        both(f'poca_{i}', 'poca_#', (20.6 - 0.7 * i, y, -24.0 + 1.0 * i), (w, t, d), lift(0.3), rot=(0, -24, 0))
    # ------------------------------------------------ bones that stand out of it
    def spike(name, group, x, y, z, long, lean=0, tip=0, bend=True):
        """A thin one, its upper end broken over."""
        slab(name, group, (x, y + long / 2 - 1, z), (1, long, 1), bone, (tip, 0, lean), -0.1, [x, y, z])
        if bend and long > 4:
            a, b_ = math.radians(lean), math.radians(tip)
            top = (x - math.sin(a) * (long - 1), y + math.cos(a) * math.cos(b_) * (long - 1), z + math.sin(b_) * (long - 1))
            slab(name + '_ponta', group, (top[0], top[1] + 1, top[2]), (1, 2, 1), bone, (tip, 0, lean + (34 if lean <= 0 else -34)), -0.16, list(top))
    for i, (x, y, z, long, lean, tip) in enumerate(((0, 52, 0, 6, 2, 8), (-2, 52, 3, 4, 8, 14), (-9, 48, -4, 5, 32, 0), (-10.6, 46.6, -1, 6, 38, 6), (-7.6, 49, 2, 5, 24, 12), (-12, 45.6, 3, 5, 44, 12),
                                                    (6, 50, 1, 6, -16, 10), (8, 49, -2, 7, -24, 0), (9.6, 48, 2, 7, -30, 10), (11.2, 46.8, -3, 5, -36, -4), (4, 51.4, 5, 6, -8, 22), (7.6, 48.6, 6, 6, -20, 26), (12.6, 45, 4, 6, -42, 12), (-5, 50.4, 6, 6, 14, 26))):
        spike(f'espinho_{i}', 'cabeca', x, y, z, long, lean, tip)
    for s, k in ((1, 'E'), (-1, 'D')):
        for i, (x, y, z, long, lean, tip) in enumerate(((18.6, 42.6, -5, 6, 20, 0), (20.6, 41.6, -2.4, 7, 30, 0), (22.4, 40.4, -4.4, 6, 36, -8), (24, 39.2, 0, 7, 40, 0), (21.6, 41, 3.6, 7, 30, 14), (25.2, 38, -5.4, 5, 46, -10), (24.2, 39, 5, 6, 42, 16))):
            spike(f'crista_{i}_{k}', 'ombro_' + k, s * x, y, z, long, -s * lean, tip)
        # stubs, on its outer side
        for i, (x, y, z) in enumerate(((24.6, 36, -4), (26, 34, -1), (25, 35.4, 2.6), (26.6, 32.6, 4), (24, 37, 5.4), (27, 32, -4))):
            slab(f'toco_{i}_{k}', 'ombro_' + k, (s * x, y, z), (2, 2, 2), bone, (0, 0, -s * 33), -0.1 if i % 2 else 0.2)
        for i, (x, y, z, long, lean) in enumerate(((24, 14, -14, 5, 12), (16, 9, -25, 4, 6), (25, 15, 12, 5, 18))):
            spike(f'lasca_{i}_{k}', 'base', s * x, y, z, long, -s * lean, -6, False)
        # ------------------------------------------------ the tentacles, straight out (the game folds them)
        x, y = (12, 15) if s > 0 else (-13, 20.5)
        for i in range(LINKS):
            thick = (6, 6, 5, 5, 4, 4, 3, 3, 2)[i]
            slab(f'elo_{i}_{k}', f'tentaculo_{k}_{i}', (x, y, -17 - 6 * i), (thick, thick, 7 if i < LINKS - 1 else 8), limb, (0, 0, 0), 0.02 * (i % 2))
        slab(f'garra_{k}', f'tentaculo_{k}_{LINKS - 1}', (x, y + 0.6, -71), (1, 3, 5), bone, (16, 0, 0))
    return out


def lift(by):
    return lambda b, x, y, z, n: flesh(b, x, y, z, n, by)


def mirrored(items, groups):
    """All of it was measured on the sheet with its left as -x; the creature's left is +x."""
    swap = lambda n: n if n is None else '_'.join({'E': 'D', 'D': 'E'}.get(k, k) for k in n.split('_'))
    for b in items:
        b['name'], b['group'] = swap(b['name']), swap(b['group'])
        b['from'][0], b['to'][0] = -b['to'][0], -b['from'][0]
        b['origin'] = [-b['origin'][0], *b['origin'][1:]]
        b['rotation'] = [b['rotation'][0], -b['rotation'][1], -b['rotation'][2]]
    return items, [[swap(n), swap(p), [-o[0], *o[1:]], r] for n, p, o, r in groups]


if __name__ == '__main__':
    items, groups = mirrored(boxes(), GROUPS)
    write('flesh_amalgam', 'AmalgamaDeCarne', groups, items, 512, {'flesh_amalgam': spot})
