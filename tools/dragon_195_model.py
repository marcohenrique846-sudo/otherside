#!/usr/bin/env python3
"""1.95.0: the small dragon of the Nether, after Marco's reference sheet ("Small red dragon", six views): a texel to a unit, a unit
a sixteenth of a block, so it is a block and a half tall. One model, two skins: red, and the colour of snow.

The wings are modelled spread; standing, the animations fold them. The neck too is modelled straight ahead and bent up by its bones.
Then, inside Blockbench, tools/dragon_195_model.js builds it, and
    python tools/bbmodel_to_java.py blockbench/nether_dragon.bbmodel NetherDragon red_dragon
takes it (or whatever it was edited into by hand) to the mod. Running this and the .js again undoes edits made by hand; the skin of
the snow one is written by this script alone."""
import shutil

from mob_model import *

SKINS = {
    'red_dragon': {'hide': ['#651319', '#7f1a20', '#972326', '#ac2c2b', '#bd3a34', '#ca4d42'], 'belly': ['#97402a', '#b45a33', '#cb7440', '#d98b50', '#e4a466'],
                   'horn': ['#a94841', '#c0645a', '#d38177', '#e39f93'], 'web': ['#93382f', '#ab4a3e', '#bf5d4d', '#cd715d'], 'finger': '#7a1a20',
                   'claw': ['#d8b49a', '#efd9c2'], 'eye': ['#ffd83a', '#e8a21f'], 'dark': '#2b0a10'},
    'snow_dragon': {'hide': ['#6f8fb0', '#8fb0c9', '#aecadb', '#c8dde8', '#deecf2', '#f2f9fb'], 'belly': ['#5f97c2', '#7db4d6', '#9bcbe4', '#b6dcee', '#d0ebf6'],
                    'horn': ['#4a86bd', '#69a6d4', '#8fc6e8', '#bfe5f7'], 'web': ['#5b95c2', '#73add3', '#8dc3e1', '#a8d6ec'], 'finger': '#4a76a3',
                    'claw': ['#7fa3bd', '#b9d3e2'], 'eye': ['#58e4ff', '#249ad6'], 'dark': '#16283f'},
}
INK = SKINS['red_dragon']


def hide(b, x, y, z, n, lift=0.0):
    """Mottled scales: patches a unit or two across, lighter above."""
    (x0, y0, z0), (x1, y1, z1) = b['from'], b['to']
    seed = sum(ord(c) for c in b['name'].rstrip('ED')) % 89
    a, c = flat(abs(x), y, z, n)
    mottle = smooth(a / 1.7, c / 1.7, seed) - 0.5
    at = 2.5 + mottle * 2.9 + ((y - y0) / max(1.0, y1 - y0) - 0.5) * 1.1 + lift
    at += {'up': 0.9, 'down': -1.3, 'south': -0.2}.get(n, 0.0)
    return pick(INK['hide'], at)


def belly(b, x, y, z, n, across=None):
    """The plates under it: bands two units deep, each with a dark edge."""
    along = z if across is None else across
    step = math.floor(along) % 3
    return pick(INK['belly'], 2.4 - (1.5 if step == 0 else 0) + (0.5 if step == 2 else 0) + (h(math.floor(along / 3), 7) - 0.5) * 0.8 + (smooth(x / 2, along / 2, 3) - 0.5) * 1.2)


def trunk(b, x, y, z, n):
    if n == 'down' and abs(x) < 4:
        return belly(b, x, y, z, n)
    if n == 'north' and (y < b['from'][1] + 3 or abs(x) < 3):
        return belly(b, x, y, z, n, y)
    if n in ('east', 'west') and y < b['from'][1] + 2 and -8 < z < 8:
        return belly(b, x, y, z, n)
    return hide(b, x, y, z, n)


def under(deep, half):
    """A neck's or tail's segment: its underside, and {deep} rows of its sides, are plates."""
    def paint(b, x, y, z, n):
        low = y < b['from'][1] + deep
        if n == 'down' and abs(x) < half or n in ('north', 'south') and low and abs(x) < half or n in ('east', 'west') and low:
            return belly(b, x, y, z, n)
        return hide(b, x, y, z, n)
    return paint


def horn(b, x, y, z, n):
    (x0, y0, z0), (x1, y1, z1) = b['from'], b['to']
    long = z1 - z0 > 3
    out = (z - z0) / (z1 - z0) if long else (y - y0) / (y1 - y0)
    return pick(INK['horn'], 0.3 + out * 2.6 + (0.5 if n == 'up' else -0.4 if n in ('down', 'north') else 0.0) + (h(math.floor(z), math.floor(y), 5) - 0.5) * 0.8)


def head(b, x, y, z, n):
    top = b['to'][1]
    down, out = math.floor(top - y), math.floor(abs(x))
    if n == 'north':
        # the eyes, at the outer edge of the face: yellow, a dark slit on the inner side, a heavy brow above
        if down in (3, 4) and out in (2, 3, 4):
            return INK['dark'] if out == 2 else INK['eye'][0 if down == 3 else 1]
        if down == 2 and out in (2, 3, 4):
            return INK['hide'][0]
        if down == 5 and out in (2, 3, 4):
            return INK['hide'][1]
    if n in ('east', 'west') and z < b['from'][2] + 2:
        first = z < b['from'][2] + 1
        if down in (3, 4):
            return INK['eye'][0 if down == 3 else 1] if first else INK['dark']
        if down == 2:
            return INK['hide'][0]
    return hide(b, x, y, z, n, 0.2)


def snout(b, x, y, z, n):
    top = b['to'][1]
    if n == 'north' and math.floor(top - y) == 1 and math.floor(abs(x) + 0.5) == 2:
        return INK['dark']
    if n == 'up' and z < b['from'][2] + 1 and math.floor(abs(x) + 0.5) == 2:
        return INK['hide'][0]
    if n != 'up' and y < b['from'][1] + 1:
        return INK['hide'][1]  # the line of the lip
    return hide(b, x, y, z, n, 0.3)


def jaw(b, x, y, z, n):
    if n == 'up':
        inside = abs(x) < 2.6 and z > b['from'][2] + 1
        return INK['dark'] if inside else INK['claw'][1] if (math.floor(z) + math.floor(abs(x))) % 2 == 0 else INK['hide'][1]
    if n == 'down':
        return belly(b, x, y, z, n)
    return hide(b, x, y, z, n, -0.3)


def foot(b, x, y, z, n):
    x0, z0, y0 = b['from'][0], b['from'][2], b['from'][1]
    toe = math.floor(x - x0) % 2 == 0
    if n == 'north' and y < y0 + 2:
        return INK['claw'][0 if y < y0 + 1 else 1] if toe else INK['hide'][0]
    if n == 'up' and z < z0 + 1 and not toe:
        return INK['hide'][1]
    return hide(b, x, y, z, n, 0.1)


FINGERS = [(4.0, 15.5), (29.0, 15.0), (56.0, 14.0), (86.0, 13.0)]


def ragged(edge, u, v, seed):
    return edge + (h(math.floor(u), math.floor(v), seed) - 0.5) * 1.3


def web(b, x, y, z, n):
    """The skin of the wing: fingers spread from the wrist, the skin hung between them, torn at its edge."""
    x0, z0 = min(abs(b['from'][0]), abs(b['to'][0])), b['from'][2]
    u, v = abs(x) - x0, z - z0
    shade = (0.0 if n == 'up' else -0.5)
    if 'braco' in b['name']:
        wide = b['size'][0]
        t = u / wide
        edge = 9.0 + 3.4 * t - 3.2 * math.sin(math.pi * t)
        if v > ragged(edge, u, v, 31):
            return None
        if abs(u - wide * 0.45 - v * 0.18) < 0.5 and v < edge - 1:
            return INK['finger']
        return pick(INK['web'], 1.7 + shade + (smooth(u / 2.5, v / 4, 33) - 0.5) * 2.6 - 0.7 * (v < 1.5))
    far, angle = math.hypot(u, v), math.degrees(math.atan2(v, u))
    for a, long in FINGERS:
        off = far * math.sin(math.radians(angle - a))
        if abs(off) < 0.62 and far * math.cos(math.radians(angle - a)) < long:
            return INK['finger']
    for (a0, l0), (a1, l1) in zip(FINGERS, FINGERS[1:]):
        if a0 <= angle < a1:
            t = (angle - a0) / (a1 - a0)
            edge = l0 + (l1 - l0) * t - 3.3 * math.sin(math.pi * t)
            if far > ragged(edge, u, v, 41):
                return None
            return pick(INK['web'], 1.6 + shade + (smooth(u / 2.5, v / 2.5, 43) - 0.5) * 2.4 + 0.9 * (far / edge - 0.5))
    return None


GROUPS = [
    ['dragao', None, [0, 0, 0], [0, 0, 0]],
    ['corpo', 'dragao', [0, 11, 0], [0, 0, 0]],
    ['pescoco', 'corpo', [0, 12.5, -6], [48, 0, 0]],
    ['pescoco2', 'pescoco', [0, 12.5, -11], [-8, 0, 0]],
    ['cabeca', 'pescoco2', [0, 12.5, -15], [-40, 0, 0]],
    ['mandibula', 'cabeca', [0, 11, -20.5], [0, 0, 0]],
    ['cauda1', 'corpo', [0, 12, 8.5], [14, 0, 0]],
    ['cauda2', 'cauda1', [0, 12, 13], [7, 0, 0]],
    ['cauda3', 'cauda2', [0, 12, 17.5], [-3, 0, 0]],
    ['cauda4', 'cauda3', [0, 12, 21.5], [-8, 0, 0]],
    ['cauda5', 'cauda4', [0, 12, 25], [-8, 0, 0]],
]
for s, k in ((1, 'E'), (-1, 'D')):
    GROUPS += [
        ['asa_' + k, 'corpo', [s * 3, 15.5, -4], [0, 0, 0]],
        ['mao_' + k, 'asa_' + k, [s * 12, 15.5, -4], [0, 0, 0]],
        ['frente_' + k, 'corpo', [s * 5.5, 11, -5], [0, 0, 0]],
        ['pata_frente_' + k, 'frente_' + k, [s * 5.5, 5, -5], [0, 0, 0]],
        ['tras_' + k, 'corpo', [s * 5.5, 11.5, 5.5], [0, 0, 0]],
        ['pata_tras_' + k, 'tras_' + k, [s * 5.5, 6, 7.5], [0, 0, 0]],
    ]


def boxes():
    out = [
        box('tronco', 'corpo', [-5, 7, -9], [5, 16, 9], trunk),
        box('pescoco', 'pescoco', [-4, 8, -12], [4, 16, -5], under(2, 3), -0.05),
        box('pescoco2', 'pescoco2', [-3.5, 9, -16], [3.5, 16, -10], under(2, 3), -0.02),
        box('cabeca', 'cabeca', [-5, 9.5, -21], [5, 18.5, -12], head),
        box('focinho', 'cabeca', [-3.5, 11, -26], [3.5, 15, -21], snout),
        box('mandibula', 'mandibula', [-3.5, 9, -26], [3.5, 11, -20], jaw, -0.04),
    ]

    def spike(name, group, y, z, tall=2):
        out.append(box(name, group, [-0.5, y, z], [0.5, y + tall, z + 2], horn, 0.12, [-24, 0, 0], [0, y, z + 1]))
    spike('espinho_nuca', 'cabeca', 17.5, -13.2)
    spike('espinho_pescoco', 'pescoco2', 15.5, -13.4)
    spike('espinho_pescoco2', 'pescoco', 15.4, -9.6)
    for i, z in enumerate((-6.5, -1.5, 3.5)):
        spike('espinho_dorso%d' % (i + 1), 'corpo', 15.6, z)
    for i, (wide, tall, z0, z1) in enumerate(((7, 7, 8, 13), (6, 6, 13, 18), (5, 5, 17, 22), (4, 4, 21, 25), (3, 3, 25, 28))):
        low = 12.3 - tall * 0.5
        out.append(box('cauda%d' % (i + 1), 'cauda%d' % (i + 1), [-wide / 2, low, z0], [wide / 2, low + tall, z1], under(2 if tall > 4 else 1, wide / 2 - 0.5), 0.02 * (i % 2)))
        if i < 4:
            spike('espinho_cauda%d' % (i + 1), 'cauda%d' % (i + 1), low + tall - 0.4, z0 + 1.2)
    out += [
        box('ponta', 'cauda5', [-2.5, 10.8, 27], [2.5, 13.8, 31], hide, 0.0),
        box('ponta2', 'cauda5', [-1.5, 10.3, 28], [1.5, 14.3, 33], hide, -0.02),
        box('ponta3', 'cauda5', [-3.5, 11.3, 28], [3.5, 13.3, 30], hide, -0.04),
    ]
    for s, k in ((1, 'E'), (-1, 'D')):
        def b(name, group, x0, x1, y0, y1, z0, z1, paint, inflate=0.0, rotation=None, pivot=None):
            lo, hi = (x0, x1) if s > 0 else (-x1, -x0)
            out.append(box(name + '_' + k, group, [lo, y0, z0], [hi, y1, z1], paint, inflate, rotation, pivot))
        b('chifre_base', 'cabeca', 2.4, 4.4, 17.2, 19.2, -16.5, -13.5, hide, 0.15, [-30, s * 6, 0], [s * 3.4, 18, -16])
        b('chifre', 'cabeca', 2.4, 4.4, 17.2, 19.2, -14, -9, horn, -0.1, [-30, s * 6, 0], [s * 3.4, 18, -16])
        b('bochecha', 'cabeca', 4.6, 5.6, 14, 16, -14, -10, horn, 0.0, [0, s * 22, 0], [s * 5, 15, -14])
        b('bochecha2', 'cabeca', 4.6, 5.6, 10.5, 12.5, -13.5, -10.5, horn, 0.0, [0, s * 22, 0], [s * 5, 11.5, -13.5])
        b('asa_osso', 'asa_' + k, 2.5, 12.5, 14.5, 16.5, -5, -3, hide, 0.05)
        b('asa_braco_pele', 'asa_' + k, 3, 12, 15.55, 15.55, -4, 9, web)
        b('mao_osso', 'mao_' + k, 11.5, 19.5, 14.5, 16.5, -5, -3, hide, -0.15)
        b('mao_osso2', 'mao_' + k, 19, 27, 15, 16, -4.5, -3.5, hide, 0.05)
        b('mao_pele', 'mao_' + k, 12, 28, 15.45, 15.45, -4, 12, web)
        b('frente', 'frente_' + k, 3, 8, 4, 13, -8, -3, hide, 0.02)
        b('canela_frente', 'pata_frente_' + k, 3.5, 7.5, 1, 6, -7.5, -3.5, hide, 0.1)
        b('pata_frente', 'pata_frente_' + k, 3, 8, 0, 2, -10, -4, foot, 0.04)
        b('tras', 'tras_' + k, 3, 8, 5, 14, 2, 9, hide, 0.04)
        b('canela_tras', 'pata_tras_' + k, 3.5, 7.5, 1, 7, 5.5, 9.5, hide, 0.1)
        b('pata_tras', 'pata_tras_' + k, 3, 8, 0, 3, 3, 9, foot, 0.0)
    return out


def skin(name):
    def paint(b, x, y, z, n):
        global INK
        INK = SKINS[name]
        return b['paint'](b, x, y, z, n)
    return paint


if __name__ == '__main__':
    write('nether_dragon', 'DragaoDoNether', GROUPS, boxes(), 128, {name: skin(name) for name in SKINS})
    shutil.copy(os.path.join(ROOT, 'build/nether_dragon/snow_dragon.png'), os.path.join(ROOT, 'src/main/resources/assets/otherside/textures/entity/snow_dragon.png'))
