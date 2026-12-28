"""1.98.0: the older Mit again, in blocks and pixels, after Marco's second sheet (five views, the way a figure of the game is built).
    python tools/mit_block/build.py   -> build/mit_block/, from where tools/mit_block/model.js makes the Generic Model in Blockbench.
The skeleton and the movements are those of tools/mit_adult (build.py, motion.py); the shapes' tools those of tools/dune_guardian/shape.py.
Space: her front is -z, up +y, her right hand at +x; a texel is a fifth of a unit. Her arms are built hanging and rest in a T."""
import importlib.util
import json
import math
import os
import sys

import numpy as np

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.normpath(os.path.join(HERE, '..', '..'))
OUT = os.path.join(ROOT, 'build', 'mit_block')


def load(name, path):
    spec = importlib.util.spec_from_file_location(name, path)
    m = importlib.util.module_from_spec(spec)
    sys.modules[name] = m
    spec.loader.exec_module(m)
    return m


sys.argv = sys.argv[:1]
shape = load('shape', os.path.join(HERE, '..', 'dune_guardian', 'shape.py'))
adult = load('build', os.path.join(HERE, '..', 'mit_adult', 'build.py'))
GROUPS, STANCE = adult.GROUPS, adult.STANCE
# her shoulders are wider set than they were, and her arms hang straight, a little away from her
for g, (parent, (x, y, z), rest) in list(GROUPS.items()):
    if g[-2:] in ('_D', '_E') and g.split('_')[0] in ('braco', 'antebraco', 'mao', 'indicador', 'medio', 'anelar', 'minimo', 'polegar'):
        GROUPS[g] = (parent, (round(x + (.9 if x > 0 else -.9), 4), y, round(z - .3, 4)), rest)
GROUPS['roda'] = ('saia', (-4.9, 34.2, -5.2), (0, 0, 0))
for s, n in ((1, 'D'), (-1, 'E')):
    STANCE['braco_' + n] = (1, 0, s * 9)
    STANCE['antebraco_' + n] = (4, 0, -s * 1)
    STANCE['mao_' + n] = (0, 0, -s * 2)
    for i, f in enumerate(('indicador', 'medio', 'anelar', 'minimo')):
        STANCE['%s_%s' % (f, n)] = (0, 0, -s * (6 + 3 * i))
        STANCE['%s_ponta_%s' % (f, n)] = (0, 0, -s * (10 + 4 * i))
    STANCE['polegar_' + n] = (20, 0, -s * 8)
    STANCE['polegar_ponta_' + n] = (-10, 0, -s * 8)
motion = load('motion', os.path.join(HERE, '..', 'mit_adult', 'motion.py'))
motion.KEY_RING, motion.KEY_TIP = np.array((-10.5, 24.8, 8.6)), np.array((15.6, 58.4, 4.6))

from shape import PARTS, box, h, mesh, rgb, skin, soft, sprite, tube  # noqa: E402

shape.DENSITY = 5
RAMP = {
    'pele': ['#a97a70', '#cf9f90', '#e6bba9', '#f3d0be', '#fbe0d0', '#fff0e4'],
    'cabelo': ['#8a8bab', '#a6a7c6', '#bfc0dc', '#d3d4ea', '#e4e5f4', '#f6f7fd'],
    'azul': ['#33507f', '#47699f', '#5f86bd', '#7299cf', '#86addd', '#a2c3ea', '#c9def5'],
    'claro': ['#6d92bf', '#86abd6', '#9cc0e6', '#b0d1f0', '#c6e0f6', '#e2f1fc'],
    'preto': ['#0c0c12', '#14141d', '#1c1c28', '#262634', '#323243', '#444457'],
    'branco': ['#9c9fb8', '#bcbfd3', '#d8dae8', '#ecedf5', '#ffffff'],
    'meia': ['#2a1e22', '#3a2a2d', '#4a3638', '#5a4344', '#6b5251'],
    'bota': ['#17161d', '#211f2a', '#2c2a37', '#393745', '#4b4858', '#6a6679'],
    'ouro': ['#5c3308', '#8a520f', '#b87416', '#d99522', '#efb638', '#fbd766', '#fff2ae'],
    'teal': ['#07434c', '#0b6d74', '#12979a', '#2cc3bf', '#7be8dc', '#d8fff6'],
    'halo': ['#0f5570', '#15708f', '#1f8fb0', '#36b2cf', '#7fdcec'],
}
RAMP = {k: [rgb(c) for c in v] for k, v in RAMP.items()}


def tone(name, at):
    r = RAMP[name]
    return r[max(0, min(len(r) - 1, math.floor(at + .5)))]


def cell(v, size=.4):
    return math.floor(v / size)


def plane(x, y, z, n):
    return (x, y) if n in 'fb' else (z, y) if n in 'rl' else (x, z)


def stuff(name, at, grain=1.0, sx=1.6, sy=2.6, seed=3, size=.4):
    """A plain stuff in soft patches of whole pixels, lighter above, darker below and behind."""
    def paint(x, y, z, n):
        a, b = plane(x, y, z, n)
        a, b = (cell(a, size) + .5) * size, (cell(b, size) + .5) * size
        lift = {'u': .9, 'd': -1.3, 'b': -.2, 'r': -.3, 'l': -.3}.get(n, 0)
        return tone(name, at + lift + grain * (soft(a / sx, b / sy, seed) - .5) * 1.7)
    return paint


PELE, PRETO, AZUL, CLARO, BOTA = stuff('pele', 3.6, .5), stuff('preto', 2.0, .8), stuff('azul', 3.4, .9, 1.2, 5), stuff('claro', 3.0, .7), stuff('bota', 2.2, .7)
SIDES = ((1, 'D'), (-1, 'E'))


def lo(s, a, b):
    return (a, b) if s > 0 else (-b, -a)


def art(rows, key, x, y, size=.2, flip=False):
    """A small picture whose top left (as one looks at her) is at x, y: a function of (x, y) giving a colour or None."""
    w = len(rows[0])

    def at(px, py):
        i, j = math.floor((y - py) / size + 1e-6), math.floor((x - px) / size + 1e-6)
        if flip:
            j = w - 1 - j
        if 0 <= i < len(rows) and 0 <= j < w and rows[i][j] not in '. ':
            return key[rows[i][j]]
        return None
    return at


# ------------------------------------------------------------------ the head

FRONT = -3.5  # the face's plane
KEY = {'k': rgb('#17131c'), 'K': rgb('#2b2430'), 'w': rgb('#ffffff'), 'W': rgb('#dfe0ee'), 'b': rgb('#6e5a12'), 'd': rgb('#3f3208'), 'y': rgb('#c9ab22'), 'Y': rgb('#ecd550'), 'g': rgb('#a88c14'),
       'm': rgb('#5b3b3c'), 'p': rgb('#cf9288'), 'P': rgb('#b8786f'), 'r': rgb('#8c3f45'), 'R': rgb('#d98583'), 's': RAMP['pele'][3], 't': RAMP['pele'][2]}
# her right eye, as one looks at her: its outer end first
EYE = [".kkkkkkkkkk.",
       "kkkkkkkkkkkk",
       "kkWWWbbbbbbW",
       "k.wwwgbddbgw",
       "..wwwygddgyw",
       "..wwwyYddYyw",
       "..wwwyYYYYyw",
       "...WWgyyyygW"]
LID = ["ssssssssssss"] * 5 + ["kssssssssssk", "kkkkkkkkkkkk", ".kkkkkkkkkk."]


def head():
    eyes = [art(EYE, KEY, 3.6, 54.8), art(EYE, KEY, -1.2, 54.8, flip=True)]
    mouth = art(["pppp"], KEY, .4, 51.4)

    def face(x, y, z, n):
        if n != 'f':
            return tone('pele', 3.2 - (1.0 if n == 'd' else 0) + .5 * soft(z, y, 5))
        for e in eyes:
            c = e(x, y)
            if c:
                return c
        c = mouth(x, y)
        if c:
            return c
        a = abs(x)
        if 3.0 <= a < 3.2 and 52.8 <= y < 53.0:
            return KEY['m']  # the small mark under each eye
        if a < .2 and 53.0 <= y < 53.2:
            return KEY['p']
        if 1.2 <= a < 2.2 and 55.4 <= y < 55.6:
            return KEY['P']
        shade = 3.7 - (.9 if y > 56 else 0) - (.8 if y < 50.3 else 0) - (.8 if a > 3.5 else 0)
        return tone('pele', shade)
    box('rosto', 'cabeca', (-3.9, 49.9, FRONT), (3.9, 58.6, 4.3), face)
    # what comes forward: shut eyes, an open mouth
    for s, n in SIDES:
        x = 3.6 if s > 0 else -1.2
        e = art(LID, KEY, x, 54.8, flip=s < 0)
        z = FRONT + .4
        mesh('palpebra_' + n, 'palpebras', [(x, 54.8, z), (x - 2.4, 54.8, z), (x - 2.4, 53.2, z), (x, 53.2, z)], [(0, 1, 2, 3)], lambda px, py, pz, k, e=e: e(px, py) or tone('pele', 3), outward=False, side='f')
    m = art([".mmmm.", "mrrrrm", "mrRRrm", ".mmmm."], KEY, .6, 51.7)
    mesh('boca_aberta', 'boca', [(.6, 51.7, FRONT + .4), (-.6, 51.7, FRONT + .4), (-.6, 50.9, FRONT + .4), (.6, 50.9, FRONT + .4)], [(0, 1, 2, 3)], lambda x, y, z, k: m(x, y), outward=False, side='f')


def lock(j, i, high, salt, dark=0.0):
    """The colour of hair in strand j, i cells down of {high}."""
    k = (i + .5) / max(1, high)
    strand = h(j // 2, salt) * 1.3 + h(j, salt, 7) * .7
    gleam = 1.1 * math.exp(-((k - .16 - .1 * h(j // 3, salt, 9)) / .13) ** 2)
    return tone('cabelo', 2.5 + strand + gleam - 1.4 * k * k - dark)


def hair():
    c = .4

    def top(x, y, z, n):
        a, b = plane(x, y, z, n)
        if n == 'u':
            r = math.hypot(x, z - .4)
            return tone('cabelo', 3.4 + 1.2 * h(cell(math.atan2(z - .4, x) * 5, 1), 2) - .12 * r + .3 * h(cell(x), cell(z)))
        return lock(cell(a) + 40, cell(60 - y), 9, 11 + 'fbrl'.find(n), -.2)
    box('cabelo_topo', 'cabeca', (-4.6, 57.2, -4.15), (4.6, 59.4, 5.0), top)
    box('cabelo_coroa', 'cabeca', (-4.1, 59.4, -3.6), (4.1, 60.1, 4.5), top)

    def curtain(name, group, corner, across, thick, hang, salt, high=22, dark=0.0):
        grid = [[None if i >= hang(j) else lock(j, i, hang(j), salt, dark) for j in range(hang.w)] for i in range(high)]
        sprite(name, group, grid, c, corner, across, (0, -1, 0), thick, edge=lambda q, k: tuple(int(v * (.80 if k in 'dr' else .96)) for v in q))

    class Hang:
        def __init__(self, cells):
            self.cells, self.w = cells, len(cells)

        def __call__(self, j):
            return self.cells[j]
    # rows are .4 high from y 57.4; an eye's top lash lies at row 6.5, its lower rim at row 10
    fringe = [22, 21, 22, 20, 6, 6, 5, 3, 2, 3, 6, 8, 9, 8, 7, 6, 3, 2, 3, 5, 6, 6, 20, 22, 21, 22]
    curtain('franja', 'cabeca', (5.2, 57.4, -4.35), (-1, 0, 0), (0, 0, .55), Hang(fringe), 21)
    side = [22, 22, 20, 21, 19, 22, 23, 21, 22, 20, 21, 23, 22, 20, 21, 22, 23, 21, 22, 20, 22, 21, 23]
    curtain('lado_D', 'cabeca', (5.25, 57.4, 5.0), (0, 0, -1), (-.55, 0, 0), Hang(side), 22, 23)
    curtain('lado_E', 'cabeca', (-5.25, 57.4, -4.2), (0, 0, 1), (.55, 0, 0), Hang(side[::-1]), 23, 23)
    back = [21, 22, 23, 21, 20, 22, 23, 23, 21, 22, 20, 21, 23, 22, 21, 23, 22, 20, 21, 22, 23, 21, 22, 23, 21, 22]
    curtain('nuca', 'cabeca', (-5.2, 57.4, 5.3), (1, 0, 0), (0, 0, -.55), Hang(back), 24, 23)
    curtain('nuca_dentro', 'cabeca', (-4.6, 57.0, 4.75), (1, 0, 0), (0, 0, -.4), Hang([22, 23, 22, 24, 23, 22, 24, 22, 23, 24, 22, 23] * 2), 25, 24, 1.3)
    # what closes the curtains above, where they stand out from the crown
    ring = lambda r0x, z0, z1, y: [(-r0x, y, z0), (r0x, y, z0), (r0x, y, z1), (-r0x, y, z1)]
    mesh('cabelo_aba', 'cabeca', ring(5.25, -4.35, 5.3, 57.4) + ring(4.6, -4.15, 5.0, 57.75), [(0, 1, 5, 4), (1, 2, 6, 5), (2, 3, 7, 6), (3, 0, 4, 7)], lambda x, y, z, n: tone('cabelo', 3.9 + .9 * h(cell(x + z), 31)))
    # loose ends
    for s, n in SIDES:
        tube('mecha_' + n, 'cabeca', [(s * 5.1, 54.6, .6, .28), (s * 5.75, 52.6, .7, .24), (s * 6.0, 51.2, .7, .14)], stuff('cabelo', 3.4, .8))
        tube('ponta_' + n, 'cabeca', [(s * 5.1, 50.6, 3.4, .3), (s * 5.6, 49.0, 3.7, .24), (s * 5.7, 48.0, 3.8, .14)], stuff('cabelo', 2.8, .8))
        # an ear between the locks
        x = lo(s, 5.2, 5.4)
        box('orelha_' + n, 'cabeca', (x[0], 52.2, -1.2), (x[1], 54.0, -.4), PELE)
    tube('mecha_topo', 'cabeca', [(-.1, 59.9, -1.0, .24), (-.25, 61.2, -1.0, .22), (1.3, 61.8, -1.1, .2)], stuff('cabelo', 4.2, .5))
    # the halo: a ring of light with rays, leaning back behind her head
    N = 27
    grid = [[None] * N for _ in range(N)]
    m = (N - 1) / 2
    for i in range(N):
        for j in range(N):
            dx, dy = j - m, i - m
            r = math.hypot(dx, dy)
            if 9.0 <= r < 11.4:
                grid[i][j] = tone('halo', 1.6 + (1.2 if r < 10.0 else 0) + .9 * h(i, j, 61))
            ang = math.degrees(math.atan2(dy, dx)) % 45
            ang = min(ang, 45 - ang)
            if 11.0 <= r < 13.8 and r * math.sin(math.radians(ang)) < .9:
                grid[i][j] = tone('halo', 3.4 if r > 12.6 else 2.4)
    t = math.radians(42)
    down = np.array((0, -math.sin(t), math.cos(t)))
    across = np.array((-1.0, 0, 0))
    normal = np.array((0, math.cos(t), math.sin(t)))
    size = .4
    centre = np.array((0, 60.6, 4.0))
    sprite('halo', 'halo', grid, size, centre - across * N * size / 2 - down * N * size / 2 + normal * .25, across, down, -normal * .5, edge=lambda q, k: tuple(int(v * .9) for v in q))


# ------------------------------------------------------------------ her body and her dress

def body():
    box('pescoco', 'pescoco', (-1.6, 47.6, -1.3), (1.6, 50.6, 2.0), lambda x, y, z, n: tone('pele', 2.6 - (.8 if y > 49.4 else 0)))
    box('gargantilha', 'pescoco', (-1.75, 48.7, -1.45), (1.75, 49.5, 2.15), lambda x, y, z, n: tone('preto', 3.4 if y > 49.3 else 1.8))
    bow = art(["..kkkk..kk..kkkk..",
               ".kk..kkkkkkkk..kk.",
               "kk.....kkkk.....kk",
               "kk....kkkkkk....kk",
               ".kk..kkk..kkk..kk.",
               "..kkkkk....kkkkk..",
               ".....kk....kk.....",
               "....kk......kk....",
               "....kk......kk....",
               "...kk........kk...",
               "...kk........kk...",
               "...kk........kk...",
               "...k..........k..."], KEY, 1.8, 47.5)

    def front(x, y, z, n):
        a = abs(x)
        edge = 44.0 + a * .72  # the neck of the dress
        if n == 'f':
            c = bow(x, y)
            if c and y > 44.6:
                return c
            if y > edge + .42 and y > 44.0:
                return tone('pele', 3.7 - (.8 if y > 47.6 else 0) - .4 * soft(x, y, 4))
            if y > edge - .2 and y > 43.8:
                i = cell(a, .2)
                return tone('branco', 4 if (i + cell(y, .2)) % 3 else 2)
        # the lacing down the middle, crossed cords
        if n == 'f' and a < .8 and 38.0 < y < 43.6:
            k = (y - 38.0) % 1.1
            if abs(k - .55 - (a - .4) * 1.0) < .13 or abs(k - .55 + (a - .4) * 1.0) < .13 or (.6 <= a and abs(k - .1) < .12):
                return tone('branco', 3)
            return tone('preto', .6)
        t = 2.0 + 1.0 * (soft(cell(x) / 5, cell(y) / 6, 7) - .5)
        if n in 'fb' and 2.4 <= a < 2.6 and y < 42.4:
            t += 1.6
        if y > 43.2 and n == 'f':
            t += .8
        if 40.6 < y < 41.6 and n == 'f' and a < 4:
            t -= 1.0
        return tone('preto', t)
    rings = [  # y, half width, front, back
        (37.6, 3.95, -2.3, 2.5), (40.8, 3.9, -2.4, 2.4), (43.2, 4.85, -3.9, 2.5), (45.6, 4.6, -2.7, 2.5), (48.2, 4.3, -1.7, 2.4)]
    v = [p for y, w, f, b in rings for p in ((-w, y, f), (w, y, f), (w, y, b), (-w, y, b))]
    faces = [(i * 4 + j, i * 4 + (j + 1) % 4, i * 4 + 4 + (j + 1) % 4, i * 4 + 4 + j) for i in range(len(rings) - 1) for j in range(4)]
    mesh('corpete', 'tronco', v, faces + [(0, 1, 2, 3)], front)
    mesh('ombros', 'tronco', [(-4.3, 48.2, -1.7), (4.3, 48.2, -1.7), (4.3, 48.2, 2.4), (-4.3, 48.2, 2.4)], [(0, 3, 2, 1)], lambda x, y, z, n: tone('pele', 3.4), outward=False, side='u')
    PARTS[-1]['faces'][0]['v'] = PARTS[-1]['faces'][0]['v'] if PARTS[-1]['faces'][0]['n'][1] > 0 else PARTS[-1]['faces'][0]['v'][::-1]
    PARTS[-1]['faces'][0]['n'] = np.array((0, 1.0, 0))

    # the belt with its buckle
    def belt(x, y, z, n):
        a = abs(x)
        if n == 'f' and a < .7:
            return tone('branco', 3) if a >= .45 or y > 38.0 or y < 37.3 else tone('preto', 0)
        return tone('preto', 4.4 if y > 38.05 else 3.4 if y > 37.3 else 2.4)
    box('cinto', 'tronco', (-4.15, 37.1, -2.55), (4.15, 38.25, 2.7), belt)

    # the corset below it: two points edged with lace, and chains that cross
    def hem(a):
        """How low the corset reaches at |x| = a."""
        return 34.6 - a * .62 if a < 2.9 else 32.8 + (a - 2.9) * .95

    def over(x, y, z, n):
        a = abs(x) if n in 'fb' else 5.0 - abs(z) * .5
        low = hem(a)
        if y < low:
            return None
        if y < low + .5:
            return tone('branco', 4 if (cell(a, .2) + cell(y, .2)) % 3 else 2)
        if n == 'f':
            # cords from the buckle
            if a < 1.9 and abs(y - (37.1 - (a - .3) * 1.25)) < .22:
                return tone('branco', 3 if cell(y, .2) % 2 else 2)
            for d in (1, -1):
                line = 34.75 - d * x * .42 + .02 * x * x
                if abs(y - line) < .2:
                    return tone('claro', 1.4 if cell(x, .2) % 3 else 3.2)
        if n in 'rlb' and abs(y - 35.6 - .5 * math.sin(plane(x, y, z, n)[0])) < .2:
            return tone('claro', 1.4 if cell(plane(x, y, z, n)[0], .2) % 3 else 3.2)
        return tone('preto', 1.9 + 1.0 * (soft(cell(x + z) / 4, cell(y) / 5, 8) - .5) + (1.4 if n in 'fb' and 2.4 <= a < 2.6 else 0))
    r = [(37.3, 4.0, -2.4, 2.55), (34.4, 5.3, -3.75, 3.7), (31.6, 6.3, -4.7, 4.7)]
    v = [p for y, w, f, b in r for p in ((-w, y, f), (w, y, f), (w, y, b), (-w, y, b))]
    mesh('corpete_barra', 'saia', v, [(i * 4 + j, i * 4 + (j + 1) % 4, i * 4 + 4 + (j + 1) % 4, i * 4 + 4 + j) for i in range(2) for j in range(4)], over)
    box('quadril', 'quadril', (-4.1, 26.4, -2.4), (4.1, 37.3, 2.5), stuff('preto', 1.4, .5))


def around(w, f, b, n=28):
    """Points round a soft-cornered oblong: half width, front, back."""
    out = []
    for i in range(n):
        a = 2 * math.pi * i / n
        c, s = math.cos(a), math.sin(a)
        k = 1 / max(abs(c), abs(s)) ** .55
        out.append((w * c * k * .92, (b if s > 0 else -f) * s * k * .92))
    return out


def skirt():
    n = 28
    rows = []
    for y, w, f, b, fold in ((36.4, 4.2, -2.9, 2.8, 0), (31.0, 5.5, -4.2, 4.0, .16), (25.6, 6.9, -5.7, 5.3, .32), (23.4, 7.4, -6.2, 5.7, .4)):
        rows.append([(x * (1 + (fold if i % 2 else -fold) / w), y, z * (1 + (fold if i % 2 else -fold) / w)) for i, (x, z) in enumerate(around(w, f, b, n))])

    def cloth(x, y, z, k):
        a = math.atan2(z, x) / (2 * math.pi) * n
        fold = math.floor(a) % 2
        f = a - math.floor(a)
        if y < 24.3:
            return tone('branco', 3.4 - fold * .9 + (.8 if cell(a, .25) % 2 else 0) - (.8 if y < 23.6 else 0))
        if 25.5 <= y < 25.9:
            return tone('branco', 3.2 - fold)
        return tone('preto', 2.3 - fold * .6 + (.6 if .1 < f < .35 else 0) - (.7 if y > 34 else 0) + .5 * (soft(a, y / 3, 13) - .5))
    skin('saia', 'saia', rows, cloth, lambda x, y, z, k: tone('branco', 1) if y < 24.3 else tone('preto', .6), closed=True)


# ------------------------------------------------------------------ the coat

def coat():
    def back(x, y, z, n):
        a = abs(x)
        t = 3.4 + 1.1 * (soft(cell(x) / 3, cell(y) / 9, 41) - .5) - (.4 if y < 41 else 0)
        if n == 'b':
            if 46.6 <= y < 46.9 and a < 3.6 or 3.4 <= a < 3.6 and y < 46.9:
                t -= 1.0
            if y > 47.8:
                t += .8
        if y < 39.4:
            t += 1.0
        return tone('azul', t)
    box('casaco_costas', 'tronco', (-4.95, 38.9, 1.9), (4.95, 48.5, 3.05), back, top=(-4.7, 4.7, 1.7, 2.75))
    for s, n in SIDES:
        x = lambda v: s * v

        def flap(px, py, pz, k):
            a = abs(px)
            inner = 3.05 + (48.5 - py) * .284 if py > 43.4 else 4.2 + (py - 39) * .068
            if k == 'f' and pz < -1.0:
                d = a - inner
                if d < (.5 if py > 43.4 else .25):
                    return tone('branco', 4 if d < .3 else 3)
                if d < .8:
                    return tone('azul', 5)
                if d < 1.15 and py > 44:
                    return tone('branco', 3)
            return tone('azul', 3.5 + .9 * (soft(cell(pz) / 3, cell(py) / 8, 44) - .5))
        v = [(x(3.05), 48.5, -2.0), (x(4.95), 48.4, -2.0), (x(4.95), 48.4, 2.0), (x(3.05), 48.5, 2.0),
             (x(4.5), 43.4, -2.9), (x(5.25), 43.4, -2.7), (x(5.2), 43.4, 2.2), (x(4.5), 43.4, 2.2),
             (x(4.2), 39.0, -2.0), (x(4.95), 39.0, -1.8), (x(4.95), 39.0, 2.4), (x(4.2), 39.0, 2.4)]
        faces = [(0, 1, 2, 3), (0, 1, 5, 4), (1, 2, 6, 5), (3, 0, 4, 7), (4, 5, 9, 8), (5, 6, 10, 9), (7, 4, 8, 11), (8, 9, 10, 11)]
        mesh('casaco_frente_' + n, 'tronco', v, faces, flap)

    # its tail: a middle piece behind her, and one from there round each side to its open front
    def strip(name, group, top, middle, low, first=0.0):
        """Three rows of (x, z) at the waist, below the knee and the hem."""
        along = first
        for i in range(len(top) - 1):
            a, b = np.array(low[i], float), np.array(low[i + 1], float)
            wide = np.linalg.norm(b - a)
            d = (b - a) / wide

            def shade(x, y, z, inside, a=a, d=d, along=along, wide=wide, i=i):
                u = (np.array((x, z)) - a) @ d + along
                if y < 6.7:
                    if y < 5.9 and cell(u, .45) % 2:
                        return None
                    return tone('branco', (3.6 if y > 5.9 else 3.0) - (2.0 if inside else 0) - (.6 if cell(u, .45) % 4 == 0 else 0))
                if 7.7 <= y < 8.2:
                    return tone('branco', 1.3 if inside else 4)
                t = 3.4 if not inside else 1.0
                t += (.35 if i % 2 else -.15)
                if y < 7.7:
                    return tone('azul', t - 1.0)
                streak = soft(cell(u, .6) * 1.7, 3, 47)
                depth = 9 + 9 * h(cell(u, .6), 48)
                if streak > .62 and y < depth and not inside:
                    t -= 1.0 * (streak - .4) * 2
                if 18.4 <= y < 18.6:
                    t += 1.1
                if y > 30 and not inside:
                    t -= .4
                return tone('azul', t + .5 * (soft(cell(u) / 3, cell(y) / 8, 49) - .5))
            q = [(top[i], 36.4), (top[i + 1], 36.4), (middle[i], 18.6), (middle[i + 1], 18.6), (low[i], 4.6), (low[i + 1], 4.6)]
            v = [(p[0], y, p[1]) for p, y in q]
            mid = np.array([0, 20, 0.5])
            for r in range(2):
                f = [r * 2, r * 2 + 1, r * 2 + 3, r * 2 + 2]
                pts = [np.array(v[k]) for k in f]
                nn = np.cross(pts[2] - pts[0], pts[3] - pts[1])
                if nn @ (sum(pts) / 4 - mid) < 0:
                    f = f[::-1]
                mesh('%s_%d%d' % (name, i, r), group, v, [f], lambda x, y, z, k, w=shade: w(x, y, z, False), outward=False)
                mesh('%s_%d%d_dentro' % (name, i, r), group, v, [f[::-1]], lambda x, y, z, k, w=shade: w(x, y, z, True), outward=False)
            along += wide
    for s, n in SIDES:
        # (just outside the middle piece, that it may swing over it)
        strip('aba_' + n, 'painel_' + n, [(s * 4.0, -2.7), (s * 4.6, -1.0), (s * 4.4, 2.0), (s * 2.0, 2.95)], [(s * 8.7, -3.7), (s * 10.2, -1.6), (s * 9.5, 5.0), (s * 4.0, 7.45)],
              [(s * 11.2, -4.3), (s * 13.4, -1.8), (s * 12.4, 6.6), (s * 5.2, 10.3)])
    strip('aba_meio', 'saia', [(-2.6, 2.65), (0, 2.8), (2.6, 2.65)], [(-4.8, 7.0), (0, 7.5), (4.8, 7.0)], [(-6.2, 9.8), (0, 10.4), (6.2, 9.8)])


def arms():
    for s, n in SIDES:
        X, Z = s * 5.9, 1.0

        def around_(w, y0, y1, d=None, top=None):
            d = d or w
            t = top or w
            return dict(lo=(X - w, y0, Z - d), hi=(X + w, y1, Z + d), top=(X - t, X + t, Z - t * d / w, Z + t * d / w))
        g = 'braco_' + n
        a = around_(1.6, 43.3, 48.2, 1.75, 1.3)
        box('manga_' + n, g, a['lo'], a['hi'], AZUL, top=a['top'])
        a = around_(1.7, 42.2, 43.4, 1.85)
        box('faixa_' + n, g, a['lo'], a['hi'], lambda x, y, z, k: tone('preto', 3.4 if y > 43.1 else 2.0))
        a = around_(2.15, 40.3, 42.3, 2.3, 1.95)
        box('fofo_' + n, g, a['lo'], a['hi'], stuff('azul', 3.8, 1.2, .9, 6), top=a['top'])
        a = around_(2.4, 39.1, 40.4, 2.55, 1.7)

        def frill(x, y, z, k):
            u = plane(x, y, z, k)[0]
            if k == 'd':
                return tone('azul', 1)
            return tone('branco', 3.4) if y < 39.5 else tone('claro', 3.6 if cell(u) % 2 else 2.4)
        box('babado_' + n, g, a['lo'], a['hi'], frill, top=a['top'])
        g = 'antebraco_' + n
        a = around_(1.4, 34.9, 39.6, 1.5, 1.3)

        def lower(x, y, z, k, s=s, X=X):
            u = plane(x, y, z, k)[0]
            if y < 35.4:
                return tone('branco', 4 if y > 35.1 else 3)
            star = art([".g.g.", "g.g.g", ".ggg.", "g.g.g", ".g.g."], {'g': rgb('#dfe3d0')}, X + .5 if k == 'f' else 99, 37.9)
            c = star(x, y) if k == 'f' else None
            return c or tone('claro', 2.7 + 1.1 * (soft(cell(u) / 2, cell(y) / 6, 52) - .5) + (.7 if y > 38.6 else 0))
        box('manga_baixo_' + n, g, a['lo'], a['hi'], lower, top=a['top'])
        a = around_(1.25, 31.7, 35.1, 1.35, 1.2)

        def glove(x, y, z, k, s=s, X=X):
            u, _ = plane(x, y, z, k)
            if 32.4 <= y < 32.6:
                return tone('ouro', 3)
            if s < 0 and k in 'fl' and y > 32.7:
                # the chain she wears on it: links down the forearm
                v = (u - (X if k == 'f' else Z)) / .2
                i, j = math.floor((34.8 - y) / .2), math.floor(v + 2.5)
                link = [".www.", "w...w", "w...w", ".www.", "..w..", "..w.."][i % 6]
                if 0 <= j < 5 and 0 <= i < 11 and link[j] == 'w':
                    return tone('branco', 3)
            return tone('preto', 2.2 + .9 * (soft(cell(u) / 2, cell(y) / 3, 53) - .5) + (1.2 if y > 34.7 else 0))
        box('luva_' + n, g, a['lo'], a['hi'], glove, top=a['top'])
        g = 'mao_' + n
        wx, wy, wz = GROUPS[g][1]
        box('palma_' + n, g, (wx - .55, wy - 2.3, wz - 1.05), (wx + .55, wy + .1, wz + 1.05), stuff('preto', 2.4, .8))
        for f, (at, one, two, thick, _, _) in adult.FINGERS.items():
            t = .25
            for k, long, name in ((GROUPS['%s_%s' % (f, n)][1], one, '%s_%s' % (f, n)), (GROUPS['%s_ponta_%s' % (f, n)][1], two, '%s_ponta_%s' % (f, n))):
                box('dedo_' + name, name, (k[0] - .3, k[1] - long, k[2] - t), (k[0] + .3, k[1] + .08, k[2] + t),
                    lambda x, y, z, q: tone('pele', 3.4 - (.8 if q in 'db' else 0) + (.5 if q == 'u' else 0)))
        for name, long in (('polegar_' + n, .95), ('polegar_ponta_' + n, .86)):
            k = GROUPS[name][1]
            box('dedo_' + name, name, (k[0] - .3, k[1] - long, k[2] - .3), (k[0] + .3, k[1] + .1, k[2] + .3), stuff('preto', 2.4, .5) if 'ponta' not in name else lambda x, y, z, q: tone('pele', 3.4))


def legs():
    for s, n in SIDES:
        X = s * 2.45

        def thigh(x, y, z, k, s=s, X=X):
            u = plane(x, y, z, k)[0]
            if s < 0:  # the straps, and the chain that hangs from them
                i, j = math.floor((22.4 - y) / .2), math.floor((X - x) / .2 + 2.5)
                chain = [".www.", "w.w.w", ".www.", "w.w.w", ".www.", "..w..", ".w.w.", ".w.w.", "..w..", ".www.", ".w.w.", ".www."]
                if k == 'f' and 0 <= i < 12 and 0 <= j < 5 and chain[i][j] == 'w':
                    return tone('branco', 4 if i % 2 else 3)
                if 21.6 <= y < 22.4:
                    return tone('preto', 2 if y < 22.2 else 3.2)
            if y >= 21.4:
                return tone('pele', 3.3 - (.8 if k in 'rlb' else 0) - (.8 if y > 23.4 else 0))
            if y >= 20.5:
                return tone('preto', 3.0 if y > 21.2 else 1.6)
            return tone('meia', 2.6 + 1.0 * (soft(cell(u) / 2, cell(y) / 3, 61) - .5) - (.9 if k in 'rlb' else 0) - (.9 if y < 18.0 and k == 'f' else 0) + (.6 if y > 20.2 else 0))
        box('coxa_' + n, 'coxa_' + n, (X - 1.75, 17.2, -1.75), (X + 1.75, 29.5, 1.85), thigh, top=(X - 1.9, X + 1.9, -1.95, 2.05))

        def shin(x, y, z, k, X=X):
            u = plane(x, y, z, k)[0]
            if y > 13.0 or y > 12.6 and cell(u) % 2:
                return tone('meia', 2.7 + .9 * (soft(cell(u) / 2, cell(y) / 3, 62) - .5) - (.9 if k in 'rlb' else 0) + (.8 if y > 17.0 else 0))
            if k == 'f':
                a, b = cell(x - X + .2, .4), cell(y, .5)
                if abs(x - X) < 1.0:
                    return tone('bota', 4.0 if (a + b) % 2 else .6)
            return tone('bota', 2.0 + .8 * (soft(cell(u) / 2, cell(y) / 4, 63) - .5) + (1.4 if y > 12.2 else 0))
        box('canela_' + n, 'canela_' + n, (X - 1.45, 4.6, -1.45), (X + 1.45, 17.5, 1.6), shin, top=(X - 1.68, X + 1.68, -1.68, 1.78))

        # the boot: an ankle, a slope down to the toe, a pale sole
        def boot(x, y, z, k, X=X):
            if y < .5:
                return tone('branco', 1.6 if k != 'd' else 0)
            if y < .8:
                return tone('bota', 0)
            if k in 'fu' and abs(x - X) < 1.1 and (-2.5 <= z < -2.1 or -3.2 <= z < -2.8):
                return tone('branco', 3)
            return tone('bota', 2.4 + (.9 if k == 'u' else 0) - (.5 if k in 'rl' else 0) + .7 * (soft(x, z + y, 64) - .5) + (.8 if y > 5.6 else 0))
        w = 1.75
        prof = [(1.95, 0), (1.95, 6.2), (-1.7, 6.2), (-1.9, 4.6), (-3.6, 3.3), (-4.8, 2.4), (-4.9, 0)]  # z, y
        v = [(X - w, y, z) for z, y in prof] + [(X + w, y, z) for z, y in prof]
        m = len(prof)
        faces = [(i, (i + 1) % m, (i + 1) % m + m, i + m) for i in range(m)]
        # its sides in pieces of four corners
        faces += [(0, 1, 2, 3), (0, 3, 4, 6), (4, 5, 6)] + [(m, m + 1, m + 2, m + 3), (m, m + 3, m + 4, m + 6), (m + 4, m + 5, m + 6)]
        mesh('bota_' + n, 'pe_' + n, v, faces, boot)


# ------------------------------------------------------------------ what is gold

def golden(mask, salt):
    """A picture of the mask in gold: light on the edges that look up and left, dark on the others."""
    H, W = len(mask), len(mask[0])
    on = lambda i, j: 0 <= i < H and 0 <= j < W and mask[i][j]
    out = [[None] * W for _ in range(H)]
    for i in range(H):
        for j in range(W):
            if on(i, j):
                t = 3.2 + 1.1 * (soft(i / 2.5, j / 2.5, salt) - .5)
                if not on(i - 1, j) or not on(i, j - 1):
                    t += 1.6
                elif not on(i + 1, j) or not on(i, j + 1):
                    t -= 1.5
                out[i][j] = tone('ouro', t)
    return out


def wheel(name, group, R, w, thick, spoke, stud, hole):
    """An eight-sided wheel of bars: pierced studs on four sides, plain ones on the other four, spokes aslant to its middle."""
    def bar(px, py, pz, k, w=w):
        u = plane(px, py, pz, k)[0]
        return tone('ouro', 3.1 + (1.5 if k == 'u' else -1.3 if k == 'd' else -.5 if k in 'rl' else 0) + 1.3 * (soft(cell(u) / 2, cell(py + pz) / 2, 73) - .5)
                    + (1.2 if k in 'fb' and py > R + w / 2 - .4 else -.9 if k in 'fb' and py < R - w / 2 + .4 else 0))
    metal = stuff('ouro', 3.4, 1.4, 1.0, 1.0)
    L = (R + w / 2) * math.tan(math.pi / 8)
    for k in range(8):
        a = k * math.pi / 4
        turn = [[math.cos(a), -math.sin(a), 0], [math.sin(a), math.cos(a), 0], [0, 0, 1]]
        first = len(PARTS)
        box('%s_aro%d' % (name, k), group, (-L, R - w / 2, -thick / 2), (L, R + w / 2, thick / 2), bar)
        t = thick * .56
        if k % 2:
            box('%s_pino%d' % (name, k), group, (-stud * .55, R, -t), (stud * .55, R + w / 2 + stud * .75, t), metal)
            box('%s_raio%d' % (name, k), group, (-spoke, 0, -thick * .3), (spoke, R, thick * .3), lambda px, py, pz, q: tone('ouro', 2.6 + (1.3 if px < -spoke * .2 and q in 'fb' else 0) + (soft(cell(px), cell(py) / 3, 75) - .5)))
        else:
            c = R + stud * .55
            for i, (x0, y0, x1, y1) in enumerate(((-stud, c + hole, stud, c + stud), (-stud, c - stud, stud, c - hole), (-stud, c - hole, -hole, c + hole), (hole, c - hole, stud, c + hole))):
                box('%s_furo%d_%d' % (name, k, i), group, (x0, y0, -t), (x1, y1, t), metal)
        framed(first, turn, (0, 0, 0))


def gem(name, group, at, r, thick):
    x, y, z = at
    v = [(x + r, y, z), (x, y + r * 1.2, z), (x - r, y, z), (x, y - r * 1.2, z), (x, y, z - thick), (x, y, z + thick)]
    lit = {}

    def paint(px, py, pz, k):
        d = abs(px - x) / r + abs(py - y) / (r * 1.2)
        t = 3.0 + (1.2 if py - y > px - x else -1.0) - (1.4 if d > .82 else 0) + (1.6 if d < .3 else 0)
        return tone('teal', t)
    mesh(name, group, v, [(0, 1, 4), (1, 2, 4), (2, 3, 4), (3, 0, 4), (0, 1, 5), (1, 2, 5), (2, 3, 5), (3, 0, 5)], paint)


def framed(first, r, t):
    """Everything made since {first} was drawn in a frame of its own."""
    r, t = np.array(r, float), np.array(t, float)
    for p in PARTS[first:]:
        a, b = p.get('frame', (np.eye(3), np.zeros(3)))
        p['frame'] = (r @ a, r @ b + t)


def gold():
    # the wheel on her left hip, turned a little outward
    first = len(PARTS)
    wheel('roda', 'roda', 2.55, .9, 1.1, .3, .82, .32)
    gem('roda_gema', 'roda', (0, 0, 0), 1.25, 1.0)
    a = math.radians(24)
    framed(first, [[math.cos(a), 0, math.sin(a)], [0, 1, 0], [-math.sin(a), 0, math.cos(a)]], (-5.3, 30.0, -6.9))
    box('roda_elo', 'roda', (-5.3, 33.6, -6.5), (-4.7, 34.6, -5.0), stuff('ouro', 3, 1))

    # the great key on her back, drawn upright: its ring below, its bit above and to one side
    first = len(PARTS)
    ring, tip = motion.KEY_RING, motion.KEY_TIP
    long = float(np.linalg.norm(tip - ring))
    wheel('chave_anel', 'chave', 5.0, 1.5, 1.7, .55, 1.3, .5)
    a = -math.atan2(.62, .785)  # its pierced studs look up and to the sides as she wears it
    framed(first, [[math.cos(a), -math.sin(a), 0], [math.sin(a), math.cos(a), 0], [0, 0, 1]], (0, 0, 0))
    gem('chave_gema', 'chave', (0, 0, 0), 2.0, 1.5)

    def shaft(x, y, z, k):
        u = x if k in 'fb' else z
        return tone('ouro', 3.3 + (1.3 if u > .6 else 0) - (1.1 if u < -.6 else 0) + 1.0 * (soft(cell(u) / 2, cell(y) / 5, 73) - .5) - (.8 if k in 'rl' else 0))
    bright = stuff('ouro', 3.8, 1.3, 1.0, 1.0)
    box('chave_haste', 'chave', (-1.0, 5.0, -1.0), (1.0, long, 1.0), shaft)
    for i, (y, high, w) in enumerate(((6.4, 1.0, 1.5), (14.0, 1.0, 1.35), (26.0, 1.2, 1.45), (long - 2.6, 1.7, 1.6), (long, 1.2, .8))):
        box('chave_colar%d' % i, 'chave', (-w, y, -w), (w, y + high, w), bright)
    #   the bit, a slot in it, its teeth away from the shaft
    long_ = [20] * 3 + [14] * 3 + [17] * 2 + [14] * 3 + [19] * 3 + [14] * 3 + [18] * 3
    bit = [''.join('#' if q < w and not (q in (5, 6) and 4 <= i < 16) else '.' for q in range(20)) for i, w in enumerate(long_)]
    m = golden([[q == '#' for q in r] for r in bit], 74)
    way = 1.0
    sprite('chave_dente', 'chave', m, .5, (way * .9, long - 2.8, -.7), (way, 0, 0), (0, -1, 0), (0, 0, 1.4))
    y = (tip - ring) / long
    x = np.array((-.785, .62, 0))
    x = x - y * (x @ y)
    x /= np.linalg.norm(x)
    framed(first, np.stack([x, y, np.cross(x, y)], 1), ring)


def main():
    head()
    hair()
    body()
    skirt()
    coat()
    arms()
    legs()
    gold()
    os.makedirs(OUT, exist_ok=True)
    img = shape.unfold(1024)
    img.save(os.path.join(OUT, 'mit_older.png'))
    parts = []
    for p in PARTS:
        r, t = p.get('frame', (np.eye(3), np.zeros(3)))
        flip = np.linalg.det(r) < 0
        parts.append({'name': p['name'], 'group': p['group'], 'verts': [[round(float(c), 4) for c in r @ v + t] for v in p['verts']],
                      'faces': [{'v': f['v'][::-1] if flip else f['v'], 'uv': f['uv'][::-1] if flip else f['uv']} for f in p['faces']]})
    anims = [{'name': a, 'length': length, 'loop': loop, 'tracks': {g: {c: [[round(float(t), 4), [round(float(q), 3) for q in v]] for t, v in ks] for c, ks in ch.items()} for g, ch in tr.items()}}
             for a, length, loop, tr in motion.animations()]
    with open(os.path.join(OUT, 'mit_older_model.json'), 'w', encoding='utf-8') as f:
        json.dump({'texture': img.size, 'groups': [{'name': g, 'parent': p, 'origin': list(o), 'rotation': list(r)} for g, (p, o, r) in GROUPS.items()], 'parts': parts, 'animations': anims}, f)
    print(len(parts), 'meshes,', sum(len(p['faces']) for p in parts), 'faces, texture', img.size)


main()
