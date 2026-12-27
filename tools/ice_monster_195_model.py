#!/usr/bin/env python3
"""1.95.0: the ice monster, after Marco's reference sheet (five views): a gaunt giant of pale blue ice, its skull wider than its
neck, black sockets with square white eyes, a long hanging jaw, plates on its shoulders, arms, back and legs, hooked claws.

A texel is one unit, as fine as on the sheet, so it is some 77 units tall; the renderer draws it at half. Then, inside
Blockbench, tools/ice_monster_195_model.js builds it, and
    python tools/bbmodel_to_java.py blockbench/ice_monster.bbmodel IceMonster ice_monster
takes it (or whatever it was edited into by hand) to the mod. Running this and the .js again undoes edits made by hand."""
import shutil

from mob_model import *

ICE = ['#3d5681', '#496a96', '#5b7fac', '#6d92ba', '#82a3c2', '#98b3c5', '#abbfc8', '#bccdd0']
VOID = ['#070d16', '#0f1c2c', '#1b2f48']
WHITE = '#ffffff'

# the face, from its left (the sheet's right) to its right: E white of the eye, # black, + dark, - shaded, . ice
SKULL = [
    "..............",
    "..............",
    "..............",
    "..............",
    "-+++-....-+++-",
    "+####-..-####+",
    "#####+..+#####",
    "##EEE#..#EEE##",
    "##EEE#..#EEE##",
    "##EEE#..#EEE##",
    "+####+..+####+",
    "-+++-....-+++-",
    ".--...--...--.",
    "......--......"]
JAW = [
    "-..-.++.-..-",
    ".-..+##+..-.",
    ".t+t+##+t+t.",
    "-t#t####t#t-",
    "-t#t#++#t#t-",
    ".t#t####t#t.",
    ".t+t+##+t+t.",
    "-t.t+##+t.t-",
    "-..t-++-t..-",
    "--..-..-..--"]


def ice(b, x, y, z, n, lift=0.0, seed=0):
    """Brushed ice: paler at the top of each piece, darker below, with slanting strokes across."""
    (x0, y0, z0), (x1, y1, z1) = b['from'], b['to']
    seed += sum(ord(c) for c in b['name']) % 97
    a, c = flat(x, y, z, n)
    tall = max(1.0, y1 - y0)
    up = (y - y0) / tall
    stroke = smooth((a + c * 0.9) / 2.2, (c - a * 0.6) / 6.5, seed) - 0.5
    patch = smooth(a / 4.5, c / 4.5, seed + 5) - 0.5
    at = 3.2 + (up - 0.45) * 2.3 + stroke * 3.2 + patch * 2.2 + lift
    if n == 'up':
        at = 5.4 + patch * 2.4 + stroke
    elif n == 'down':
        at = 0.8 + patch * 1.5
    elif n in ('east', 'west'):
        at -= 0.35
    elif n == 'south':
        at -= 0.2
    if n not in ('up', 'down'):
        if y1 - y < 1.0 and tall > 3:
            at += 1.0  # the light on its upper edge
        if y - y0 < 1.0 and tall > 3:
            at -= 0.9
    return pick(ICE, at)


def letter(rows, i, j, b, x, y, z, n, eyes):
    c = rows[max(0, min(len(rows) - 1, j))][max(0, min(len(rows[0]) - 1, i))]
    if eyes:
        return WHITE if c == 'E' else None
    return {'E': WHITE, '#': VOID[0], '+': VOID[2], '-': ice(b, x, y, z, n, -1.7), '.': ice(b, x, y, z, n), 't': pick(ICE, 6.2 - j * 0.18)}[c]


def skull(b, x, y, z, n, eyes=False):
    y0, y1, z0 = 63, 77, -10
    if n == 'north':
        return letter(SKULL, math.floor(7 - x), math.floor(y1 - y), b, x, y, z, n, eyes)
    if eyes:
        return None
    if n in ('east', 'west'):
        deep, down = z - z0, y1 - y
        if deep < 3.2 and 5 <= down < 10.5:
            return VOID[0] if deep < 2.2 and 5.5 < down < 10 else VOID[2]
        # the temple is sunk, the cheekbone stands out
        return ice(b, x, y, z, n, -1.3 if 4 < deep < 9 and 6 < down < 11 else 0.4 if down < 5 else 0.0)
    if n == 'south':
        # the round back of the head, pale in the middle
        return ice(b, x, y, z, n, 1.6 - 0.33 * math.hypot(x, y - (y0 + y1) / 2 - 1.5))
    return ice(b, x, y, z, n)


def jaw(b, x, y, z, n):
    (x0, y0, z0), (x1, y1, z1) = b['from'], b['to']
    if n == 'north':
        return letter(JAW, math.floor(x1 - x) + (len(JAW[0]) - b['size'][0]) // 2, math.floor(y1 - y), b, x, y, z, n, False)
    if n in ('east', 'west'):
        deep, down = z - z0, y1 - y
        # the teeth go on round the corner, and the dark behind them
        if deep < 3 and 2 <= down < 7:
            return pick(ICE, 5.8 - down * 0.15) if math.floor(deep) % 2 == 0 else VOID[1]
    return ice(b, x, y, z, n)


def dark(b, x, y, z, n):
    """The neck and what is under the plates."""
    return ice(b, x, y, z, n, -1.4)


def torso(b, x, y, z, n):
    lift = 0.0
    if n == 'north':
        # ribs and the hollow of the belly
        lift = -1.6 if abs(abs(x) - 4.5) < 0.6 and y < 57 else 0.7 if abs(x) < 1.1 else 0.0
        if y > 50 and math.floor(y + abs(x) * 0.6) % 4 == 0:
            lift -= 1.1
    return ice(b, x, y, z, n, lift)


def plate(b, x, y, z, n):
    return ice(b, x, y, z, n, 0.7)


GROUPS = [
    ['monstro', None, [0, 0, 0], [0, 0, 0]],
    ['corpo', 'monstro', [0, 36, 0], [0, 0, 0]],
    ['tronco', 'corpo', [0, 40, 0], [0, 0, 0]],
    ['pescoco', 'tronco', [0, 59, -1], [0, 0, 0]],
    ['cabeca', 'pescoco', [0, 63, -2], [0, 0, 0]],
    ['mandibula', 'cabeca', [0, 63, -4], [0, 0, 0]],
]
for s, k in ((1, 'E'), (-1, 'D')):
    GROUPS += [
        ['braco_' + k, 'tronco', [s * 9.5, 59, 0], [0, 0, s * 5]],
        ['antebraco_' + k, 'braco_' + k, [s * 11.5, 43, 0], [0, 0, 0]],
        ['mao_' + k, 'antebraco_' + k, [s * 12.5, 28.5, 0], [0, 0, 0]],
        ['perna_' + k, 'corpo', [s * 5, 36, 0], [0, 0, 0]],
        ['canela_' + k, 'perna_' + k, [s * 5.5, 24, 0], [0, 0, 0]],
    ]


def boxes():
    out = [
        box('quadril', 'corpo', [-5, 32, -3], [5, 38, 3], dark),
        box('quadril_placa', 'corpo', [-6, 33, 2], [6, 38, 5], plate),
        box('barriga', 'tronco', [-6, 37, -3], [6, 49, 4], torso),
        box('peito', 'tronco', [-8, 47, -5], [8, 61, 4], torso, 0.02),
        box('pescoco', 'pescoco', [-4, 58, -6], [4, 65, 2], dark, 0.0, [14, 0, 0], [0, 59, -1]),
        box('cranio', 'cabeca', [-7, 63, -10], [7, 75, 4], skull),
        box('testa', 'cabeca', [-6, 75, -10], [6, 77, 3], skull),
        box('faces', 'cabeca', [-6, 60, -9], [6, 63, 0], dark, -0.05),
        box('mandibula', 'mandibula', [-5, 53, -10.4], [5, 63, -4.4], jaw, 0.05),
    ]
    for i, y in enumerate((57.5, 54, 50.5, 46.5, 43, 39.5)):
        out.append(box('vertebra_%d' % (i + 1), 'tronco', [-1, y, 4], [1, y + 2, 6 if y > 45 else 5], plate, 0.05))
    for s, k in ((1, 'E'), (-1, 'D')):
        def b(name, group, x0, x1, y0, y1, z0, z1, paint, inflate=0.0, rotation=None, pivot=None):
            lo, hi = (x0, x1) if s > 0 else (-x1, -x0)
            out.append(box(name + '_' + k, group, [lo, y0, z0], [hi, y1, z1], paint, inflate, rotation, pivot))
        b('escapula', 'tronco', 1.6, 9.6, 52, 60, 4, 5, plate)
        b('costela', 'tronco', 1.6, 7.6, 46.5, 51.5, 3.6, 4.6, plate, 0.0, [0, 0, s * 6])
        b('braco', 'braco_' + k, 8, 15, 42, 62, -4, 5, ice)
        b('ombro', 'braco_' + k, 9, 14, 61.5, 63.5, -3, 4, plate)
        b('ombreira', 'braco_' + k, 14, 16, 51, 60, -3.5, 4.5, plate)
        b('antebraco', 'antebraco_' + k, 7.5, 16.5, 28, 43, -5, 5, ice, 0.05)
        b('punho', 'antebraco_' + k, 7.8, 10.8, 24.5, 28.5, -4.6, -0.6, dark)
        for i, (z, long) in enumerate(((-4.6, 5), (-2.0, 6), (0.6, 6), (3.0, 5))):
            b('dedo_%d' % (i + 1), 'mao_' + k, 13, 15, 28.5 - long, 28.5, z, z + 2, ice, 0.0, [0, 0, s * 8], [s * 14, 28.5, z + 1])
            b('garra_%d' % (i + 1), 'mao_' + k, 13.2, 15.2, 23.6 - long, 28.6 - long, z, z + 2, dark, -0.12, [0, 0, -s * 30], [s * 14.8, 28.5 - long, z + 1])
        b('coxa', 'perna_' + k, 1, 8, 23, 38, -4, 4, ice)
        b('coxa_placa', 'perna_' + k, 8, 9, 29, 37, -3.5, 3.5, plate)
        b('canela', 'canela_' + k, 0.7, 10.7, 0, 24, -5, 5, ice)
        b('canela_placa', 'canela_' + k, 10.7, 11.7, 7, 19, -3.5, 2.5, plate)
        b('pe', 'canela_' + k, 1.5, 8.5, 0, 7, -10, -5, ice, 0.0)
        b('dedao', 'canela_' + k, 8.3, 11.3, 0, 4, -8.5, -4.5, ice, -0.02)
    return out


if __name__ == '__main__':
    write('ice_monster', 'MonstroDeGelo', GROUPS, boxes(), 256, {
        'ice_monster': lambda b, x, y, z, n: b['paint'](b, x, y, z, n),
        'ice_monster_eyes': lambda b, x, y, z, n: skull(b, x, y, z, n, True) if b['name'] == 'cranio' else None})
    shutil.copy(os.path.join(ROOT, 'build/ice_monster/ice_monster_eyes.png'), os.path.join(ROOT, 'src/main/resources/assets/otherside/textures/entity/ice_monster_eyes.png'))
