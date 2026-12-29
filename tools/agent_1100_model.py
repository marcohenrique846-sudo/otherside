#!/usr/bin/env python3
"""1.100.0: the Agent B-75 redone after Marco's sheet of five views (assets/Imagens/AgenteB75Folha.png): a colossus of dark steel in
grey, plates with pale lines in relief, two red eyes over a grille, great shoulder pads with teeth under them, gauntlets with a rune.

A texel is one unit, as on the sheet: 64 units tall. What is pale on the sheet stands out: rows of letters say where, and each run
of them becomes a thin box over the plate ({relief}). Then, in Blockbench, tools/agent_1100_model.js builds it with its moves, and
    python tools/bbmodel_to_java.py blockbench/agent_b75.bbmodel AgentB75 agent_b75
takes it to the mod. Running this and the .js again undoes edits made by hand."""
import shutil

from mob_model import *

STEEL = ['#141212', '#231f20', '#322e2e', '#433f3e', '#54504e', '#65605e', '#78736f', '#8e8986', '#a5a09d', '#bcb7b4', '#d1cdc9', '#e6e2de']
RED = ['#1a0606', '#2e0a0a', '#4a0f0f', '#7a1414', '#b81e1c', '#e8362e', '#ff6a58', '#ffb0a0', '#fff0e8']


def steel(b, x, y, z, n, lift=0.0, seed=0):
    """Worn plate: patches of a few texels a tone apart, a lighter edge above, a darker one below."""
    (x0, y0, z0), (x1, y1, z1) = b['from'], b['to']
    seed += sum(ord(c) for c in b['name'].rstrip('ED')) % 97
    a, c = flat(abs(x), y, z, n)
    at = 4.0 + lift + (smooth(a / 2.3, c / 2.9, seed) - 0.5) * 2.6 + (h(math.floor(a / 2), math.floor(c / 2), seed) - 0.5) * 1.5
    tall = y1 - y0
    if n == 'up':
        at += 1.0
    elif n == 'down':
        at -= 1.8
    else:
        if n in ('east', 'west'):
            at -= 0.45
        if tall > 4:
            at += 0.9 if y1 - y < 1 else -0.9 if y - y0 < 1 else 0
    return pick(STEEL, at)


def dark(b, x, y, z, n):
    return steel(b, x, y, z, n, -1.7)


def plate(b, x, y, z, n):
    return steel(b, x, y, z, n, 0.9)


def pale(b, x, y, z, n):
    """What stands out: pale, darker where it turns from the light."""
    a, c = flat(abs(x), y, z, n)
    at = 9.2 + (h(math.floor(a), math.floor(c), 3) - 0.5) * 1.9
    return pick(STEEL, at + (0.6 if n == 'up' else -3.4 if n == 'down' else -1.6 if n in ('east', 'west') else 0))


def dim(b, x, y, z, n):
    a, c = flat(abs(x), y, z, n)
    return pick(STEEL, 7.3 + (h(math.floor(a), math.floor(c), 5) - 0.5) * 1.6 + (0.6 if n == 'up' else -2.6 if n == 'down' else -1.0 if n in ('east', 'west') else 0))


def rows_at(rows, i, j):
    return rows[j][i] if 0 <= j < len(rows) and 0 <= i < len(rows[j]) else '.'


# Letters: L pale, in relief; l a dimmer one, in relief; # a hole; - a shade; r a dull red seam; R the red of the core; . steel.
# Halves are given from the middle outwards.
CHEST = [
    "-......ll",
    "--....lL.",
    "R-.LLLl..",
    "R-...l..L",
    "r-.l...L.",
    "R-LLLLL..",
    "RL......l",
    "r-...LLLL",
    "R-.LLL...",
    "RlLL...l.",
    "-r......."]
BELLY = [
    "ll.-l-",
    "l-.l-.",
    "-#-l.-",
    "L#--L.",
    "l#-r#-",
    "l-#-.l",
    "L#-r-L",
    "-##-L-",
    "--#L-.",
    "Ll-L.-"]
PELVIS = ["LL..-..", ".l.-...", "-......", "--....-"]
THIGH = [   # from the outer side inwards, eight wide
    "........",
    ".L....L.",
    "L.LLLL.L",
    "l..--..l",
    ".L....L.",
    "..LLLL..",
    "...--...",
    ".-....-.",
    "-.-..-.-",
    "........",
    "........",
    "........",
    "........",
    "........"]
SHIN = [
    "....L...",
    "....L...",
    "...LLL..",
    "..L#L#L.",
    "..LLLLL.",
    "..L.L.L.",
    "....L..."]
BOOT = ["....L....", "....L....", "....l....", ".........", ".........", "LLLLLLLLL"]
GAUNTLET = [    # outer to inner, nine wide
    "l-l-.....",
    ".-.-.....",
    ".-.r.LLLL",
    ".-.-.LL..",
    ".-.-.L...",
    ".-.-.LLL.",
    ".-.-.L...",
    ".-.r.L...",
    ".-.r.L...",
    ".-.-.L...",
    ".-.-LLL..",
    ".-......."]
GLYPH = [       # the side of the gauntlet, ten wide
    "..........",
    "..L....L..",
    "..L.ll.L..",
    "...LLLL...",
    ".LLLLLLLL.",
    ".L#----#L.",
    ".L##--##L.",
    ".LLLLLLLL.",
    "...LLLL...",
    "....LL....",
    "..L....L..",
    "..L....L.."]
UPPER = [       # the upper arm, eight wide, from the outer side
    "........",
    "........",
    "........",
    "........",
    "........",
    "........",
    "--.--..-",
    ".-LLL.--",
    "-....-..",
    "LLLL.LLL",
    "-..-....",
    "...-LLLL",
    "........",
    "........"]
FIST = ["........", ".......-", "...---..", "..-##-#.", "..-#r-#-", ".LL-##-.", ".LL.....", "--......"]
FIST_SIDE = ["-..--..-", ".--..-..", "..-..--.", "-..-....", ".-..-..-", "..--..-.", "-l-l-l-l", "........"]
MASK = ["LLLLL", "L#l#L", "L#l#L", "LlllL", "L#l#L", "LLLLL"]
PADFRONT = ["..........", ".LL...LL..", ".LL...LL..", "..........", "..-.......", ".......l..", "...l....l."]
PADSIDE = ["..........", ".L..LL..L.", ".L..LL..L.", "..........", "...-......", "..........", "..l.ll.l.."]
BACKSHIN = ["LLLLLLLL", ".......-", "--...--.", ".l....l.", "........", ".--...-.", "..-.....", "........"]


def letters(rows, base, column, row):
    """A painter: the letters' holes, shades and seams (what is in relief is a box of its own, steel under it)."""
    def paint(b, x, y, z, n):
        c = '.'
        if n in column:
            c = rows_at(rows.get(n, rows.get('north')) if isinstance(rows, dict) else rows, column[n](x, z), row(y))
        if c == '#':
            return STEEL[0]
        if c == 'R':
            return pick(RED, h(math.floor(y), math.floor(x), 9) * 1.4)
        if c == 'r':
            return RED[1]
        if c == 'l' and base is dim:
            return pick(STEEL, 5.4)
        return base(b, x, y, z, n) if c == '.' else pick(STEEL, 2.2 + h(math.floor(x), math.floor(y), 4)) if c == '-' else dark(b, x, y, z, n)
    return paint


def runs(rows, chars):
    """The rows' runs of these letters, as (letter, column, row, wide, tall): upright ones first, then level ones."""
    seen = set()
    out = []
    at = lambda i, j: rows_at(rows, i, j)
    for j in range(len(rows)):
        for i in range(len(rows[j])):
            c = at(i, j)
            if c not in chars or (i, j) in seen:
                continue
            tall = 1
            while at(i, j + tall) == c and (i, j + tall) not in seen:
                tall += 1
            wide = 1
            while at(i + wide, j) == c and (i + wide, j) not in seen:
                wide += 1
            if tall > wide:
                wide = 1
            else:
                tall = 1
            seen |= {(i + a, j + d) for a in range(wide) for d in range(tall)}
            out.append((c, i, j, wide, tall))
    return out


GROUPS = [
    ['agent', None, [0, 0, 0], [0, 0, 0]],
    ['body', 'agent', [0, 28, 0], [0, 0, 0]],
    ['up', 'body', [0, 30, 0], [0, 0, 0]],
    ['head', 'up', [0, 51, 0], [0, 0, 0]],
    ['mask', 'head', [0, 57, -6], [0, 0, 0]],
]
for s, k in ((1, 'E'), (-1, 'D')):
    GROUPS += [
        ['vent_' + k, 'up', [s * 3, 47, 5], [0, 0, 0]],
        ['arm_' + k, 'up', [s * 12, 48, 0], [0, 0, s * 5]],
        ['pad_' + k, 'arm_' + k, [s * 11, 49, 0], [0, 0, -s * 7]],
        ['fore_' + k, 'arm_' + k, [s * 13, 38, 0], [0, 0, 0]],
        ['hand_' + k, 'fore_' + k, [s * 13, 26, 0], [0, 0, 0]],
        ['leg_' + k, 'body', [s * 4.5, 27, 0], [0, 0, s * 5]],
        ['shin_' + k, 'leg_' + k, [s * 4.5, 15, 0], [0, 0, 0]],
        ['foot_' + k, 'shin_' + k, [s * 4.5, 3, 0], [0, 0, 0]],
    ]


def boxes():
    out = []
    count = [0]

    def raise_(group, rows, left, top, side, face, deep=0.5, chars='Ll', mirror=1, inflate=0.0, twist=None):
        """What stands out of a side: {left}, {top} the corner of the rows' first letter, going towards {side}'s (+1: +x or +z)."""
        for c, i, j, w, t in runs(rows, chars):
            count[0] += 1
            a, b = left + side * i, left + side * (i + w)
            lo, hi = min(a, b), max(a, b)
            y1, y0 = top - j, top - j - t
            axis, at, out_ = face
            start = at if out_ > 0 else at - 1
            start -= out_ * (1 - deep)
            if axis == 'z':
                f, to = [lo, y0, start], [hi, y1, start + 1]
            else:
                f, to = [start, y0, lo], [start + 1, y1, hi]
            out.append(box('relevo_%d' % count[0], group, f, to, pale if c == 'L' else dim, inflate, *(twist or (None, None))))

    def both(group, rows, top, z, front=True, back=False, first=0):
        """Rows given from the middle outwards, on both halves."""
        full = [''.join(reversed(r)) + r for r in rows]
        w = len(rows[0])
        if front:
            raise_(group, full, w, top, -1, ('z', z, -1))
        if back:
            raise_(group, full, w, top, -1, ('z', back, 1))

    mid = lambda rows: letters(rows, steel, {'north': lambda x, z: math.floor(abs(x))}, None)

    def half(rows, top, base=steel, sides=('north',)):
        return letters(rows, base, {n: (lambda x, z: math.floor(abs(x))) for n in sides}, lambda y: math.floor(top - y))

    front = half(CHEST, 50)

    def chest(b, x, y, z, n):
        # behind, the groove the spine runs in
        return pick(STEEL, 0.6 + h(math.floor(x), math.floor(y))) if n == 'south' and abs(x) < 3 else front(b, x, y, z, n)

    out += [
        box('bacia', 'body', [-8, 26, -5], [8, 30, 5], half(PELVIS, 30, dark, ('north', 'south'))),
        box('barriga', 'up', [-6, 29, -4], [6, 40, 4], half(BELLY, 39, dark, ('north', 'south'))),
        box('peito', 'up', [-9, 39, -5], [9, 50, 5], chest),
        box('gola', 'up', [-7, 50, -4], [7, 52, 5], dark),
        box('pescoco', 'up', [-3, 50, -3], [3, 54, 4], dark, -0.05),
        # the head
        box('cabeca', 'head', [-6, 51, -6], [6, 63, 6], head),
        box('crista', 'head', [-1.5, 61, -7], [1.5, 64, 7], plate, 0.05),
        box('correia', 'head', [-1.5, 60, 6], [1.5, 64, 7], plate, 0.0),
        box('fivela', 'head', [-1.5, 56, 6], [1.5, 60, 7], dim, 0.25),
        box('nuca', 'head', [-6, 57, 6], [6, 58, 7], pale, -0.1),
        box('mascara', 'mask', [-2.5, 51, -8], [2.5, 57, -6], letters(MASK, dim, {'north': lambda x, z: math.floor(2.5 - x)}, lambda y: math.floor(57 - y)), 0.02),
        box('ponte', 'head', [-1.5, 59, -7], [1.5, 60, -6], pale),
        box('nariz', 'head', [-1.5, 57, -7], [1.5, 58, -6], dim),
    ]
    raise_('mask', MASK, 2.5, 57, -1, ('z', -8, -1), 0.3, 'L')
    both('up', CHEST, 50, -5)
    both('up', BELLY, 39, -4)
    both('body', PELVIS, 30, -5, back=5)
    # the spine: a vertebra after another
    for i in range(9):
        y = 49.6 - i * 2.6
        out.append(box('vertebra_%d' % (i + 1), 'up' if i < 8 else 'body', [-1.5, y, 5 if i < 4 else 4], [1.5, y + 2, 7 if i < 4 else 5], pale, 0.0))
    # the ribs that stick out at the waist, over the dark
    for i, (y, w, m) in enumerate(((37.4, 2, dim), (35.4, 2, pale), (33.4, 2, pale), (31.4, 2, dim))):
        for s, k in ((1, 'E'), (-1, 'D')):
            lo, hi = (5, 5 + w) if s > 0 else (-5 - w, -5)
            out.append(box('costela_%d_%s' % (i, k), 'up', [lo, y, -3], [hi, y + 1, 3], m, 0.1))
    for s, k in ((1, 'E'), (-1, 'D')):
        def b(name, group, x0, x1, y0, y1, z0, z1, paint, inflate=0.0, rotation=None, pivot=None):
            lo, hi = (x0, x1) if s > 0 else (-x1, -x0)
            out.append(box(name + '_' + k, group, [lo, y0, z0], [hi, y1, z1], paint, inflate, rotation, pivot))

        def stand(group, rows, inner, wide, top, face, back=None):
            """Rows from the outer side inwards, on the front (and the back)."""
            raise_(group, rows, s * (inner + wide), top, -s, ('z', face, -1))
            if back is not None:
                raise_(group, rows, s * (inner + wide), top, -s, ('z', back, 1))
        outer = 'east' if s > 0 else 'west'

        def sheet(front, inner, wide, top, base=steel, side=None, back=None, z0=-4, deep=8):
            rows = {'north': front, 'south': back if back is not None else front, outer: side or ['.']}
            at = lambda x, z: math.floor(inner + wide - abs(x))
            return letters(rows, base, {'north': at, 'south': at, outer: lambda x, z: math.floor(z - z0)}, lambda y: math.floor(top - y))
        # the head's side: the band, the box over the ear, the cheek
        b('faixa', 'head', 6, 7, 57, 58, -6, 6, pale, -0.1)
        b('orelha', 'head', 6, 7, 56, 60, -1, 3, ear, 0.25)
        b('bochecha', 'head', 5, 7, 52, 55, -6, -3, steel, -0.15)
        b('macaneta', 'mask', 3, 5, 52, 54, -7.4, -5.4, pale, -0.05, [12, 0, s * -28], [s * 4, 53, -6.4])
        b('friso', 'head', 2.5, 5.5, 60.6, 63.6, -6.4, 6.4, steel, 0.0)
        b('sobrancelha', 'head', 1.4, 6.4, 60, 61, -7, -6, pale, 0.0)
        b('canto', 'head', 5.4, 6.4, 57, 60, -7, -6, dim, 0.0)
        b('olheira', 'head', 1.4, 5.4, 56, 57, -6.6, -5.6, dim, -0.02)
        # the upright plate between neck and pad, the plates of the back
        b('gorjal', 'up', 8, 10, 45, 54, -5, 5, plate, 0.05, [0, 0, -s * 4], [s * 9, 45, 0])
        b('placa', 'vent_' + k, 3, 9, 42.5, 51.5, 5, 7, plate)
        b('respiro', 'up', 3.5, 8.5, 43, 51, 4.2, 5.2, vent)
        # the arm
        b('braco', 'arm_' + k, 9, 17, 36, 50, -4, 4, sheet(UPPER, 9, 8, 50, dark, ['........'] * 9 + ['LLLLLLLL']))
        stand('arm_' + k, UPPER, 9, 8, 50, -4, 4)
        raise_('arm_' + k, ['LLLLLLLL'], -4, 41, 1, ('x', s * 17, s))
        b('ombreira', 'pad_' + k, 9, 19, 45, 52, -5, 5, sheet(PADFRONT, 9, 10, 52, steel, PADSIDE, None, -5, 10), 0.15)
        stand('pad_' + k, PADFRONT, 9, 10, 52.1, -5.1, 5.1)
        raise_('pad_' + k, PADSIDE, -5, 52.1, 1, ('x', s * 19.1, s))
        b('dentes', 'pad_' + k, 10, 18, 43, 45, -5, 5, teeth, 0.0)
        # the gauntlet, the fist
        b('manopla', 'fore_' + k, 8.5, 17.5, 26, 38, -5, 5, sheet(GAUNTLET, 8.5, 9, 38, steel, GLYPH, None, -5, 10))
        stand('fore_' + k, GAUNTLET, 8.5, 9, 38, -5, 5)
        raise_('fore_' + k, GLYPH, -5, 38, 1, ('x', s * 17.5, s))
        b('tira', 'fore_' + k, 14.5, 17.5, 26, 38, -6, 6, sheet(['.-.'] * 12, 14.5, 3, 38, plate, ['.'], None, -6, 12), -0.35)
        b('punho', 'hand_' + k, 9, 17, 18, 26, -4, 4, sheet(FIST, 9, 8, 26, steel, FIST_SIDE), 0.0)
        raise_('hand_' + k, FIST, s * 17, 26, -s, ('z', -4, -1), 0.25, 'L')
        b('polegar', 'hand_' + k, 7.6, 9.6, 21.6, 23.6, -4, -2, plate, 0.35, [0, 0, s * 38], [s * 8.6, 22.6, -3])
        # the leg
        b('coxa', 'leg_' + k, 0.5, 8.5, 14, 28, -4, 4, sheet(THIGH, 0.5, 8, 27, dark))
        stand('leg_' + k, THIGH, 0.5, 8, 27, -4, 4)
        b('canela', 'shin_' + k, 0.5, 8.5, 3, 15, -4, 4, sheet(['........'] * 3 + SHIN, 0.5, 8, 15, steel, ['-..-....', '..-..--.', '........', '.l.-..-.', '..l...--', '-..-.l..', '..--....', '.-...-..', '...-..l.'], BACKSHIN), 0.05)
        stand('shin_' + k, ['........'] * 3 + SHIN, 0.5, 8, 15, -4)
        raise_('shin_' + k, BACKSHIN[:1], s * 8.5, 14, -s, ('z', 4, 1))
        b('joelho', 'shin_' + k, 1.5, 7.5, 12, 17, -6, -4, knee, 0.0)
        for j, y in enumerate((15.4, 12.8)):
            b('pino_%d' % j, 'shin_' + k, 7.5, 9.5, y, y + 1, -4.4, -1.4, dim, 0.1)
            b('pino_%d_' % j, 'shin_' + k, -0.5, 1.5, y, y + 1, -4.4, -1.4, dim, 0.1)
        b('bota', 'foot_' + k, 0, 9, 0, 6, -5, 5, sheet(BOOT, 0, 9, 6, dark, ['..........', '...LLLL...', '...L##L...', '...L##L...', '...LLLL...', 'LLLLLLLLLL'], ['.........'] * 5 + ['LLLLLLLLL']), 0.1)
        stand('foot_' + k, BOOT[:5], 0, 9, 6, -5)
        raise_('foot_' + k, ['..........', '...LLLL...', '...L..L...', '...L..L...', '...LLLL...'], -5, 6, 1, ('x', s * 9, s))
        b('sola', 'foot_' + k, 0, 9, 0, 1, -5, 5, pale, 0.35)
    return out


# -------------------------------------------------------------------------- the pieces with a look of their own

EYES = ["##ee", "eEWe", "----"]     # from the inner corner outwards


def head(b, x, y, z, n):
    down = math.floor(63 - y)
    if n == 'north':
        i = math.floor(abs(x) - 1.4)
        if 3 <= down < 5 and 0 <= i < 4:
            c = EYES[down - 3][i]
            return {'#': STEEL[1], 'e': RED[1], 'E': RED[2], 'W': RED[3]}[c]  # (out: what lights them is glow())
        if down == 5:
            return STEEL[1]
        if down < 2:
            return steel(b, x, y, z, n, 0.5)
        return dark(b, x, y, z, n) if down > 5 or down in (3, 4) else steel(b, x, y, z, n)
    if n == 'south':
        return steel(b, x, y, z, n, -0.9 if down > 6 else 0.2)
    if n in ('east', 'west'):
        return steel(b, x, y, z, n, -0.9 if down > 6 else 0.1)
    return steel(b, x, y, z, n)


def ear(b, x, y, z, n):
    if n in ('east', 'west'):
        i, j = math.floor(z + 1), math.floor(60 - y)
        if 1 <= i < 3 and 2 <= j < 3 or 1 <= i < 3 and j == 1:
            return STEEL[0] if j == 2 else STEEL[2]
        return dim(b, x, y, z, n)
    return dim(b, x, y, z, n)


def vent(b, x, y, z, n):
    """Under the plates of the back: the heat of the core behind a grille."""
    if n == 'south':
        return RED[4] if math.floor(y) % 2 and 4 < abs(x) < 8 else STEEL[1]
    return STEEL[1]


def teeth(b, x, y, z, n):
    if n in ('up', 'down'):
        return None if n == 'down' else STEEL[1]
    a = math.floor(abs(x) - 10) if n in ('north', 'south') else math.floor(z + 5)
    j = math.floor(45 - y)
    if n in ('north', 'south'):
        c = ["L.LL.LL.", "LLLLLLL."][j][a] if 0 <= a < 8 else '.'
    else:
        c = ".L.L.L.L.L"[a] if 0 <= a < 10 else '.'
    if c == '.':
        return STEEL[1] if j == 0 else None
    return pick(STEEL, 9.4 - j * 0.8 + h(a, j, 6))


def knee(b, x, y, z, n):
    if n != 'north':
        return steel(b, x, y, z, n, 0.2)
    i, j = math.floor(abs(x) - 1.5), math.floor(17 - y)
    if i in (0, 5) or j in (0, 4):
        return steel(b, x, y, z, n, 1.6 if j == 0 or i == 0 else 0.6)
    return pick(STEEL, 8.0 if i in (2, 3) and j == 2 else 6.4 if i in (2, 3) else 3.4)


def glow(hot):
    """Only what shines: the eyes and thin lines of the core; when enraged all the seams, the grille and the palms too."""
    def paint(b, x, y, z, n):
        name = b['name']
        c = b['paint'](b, x, y, z, n)
        if c is None:
            return None
        if name == 'cabeca':
            if n == 'north' and c in RED:
                return RED[{1: 4, 2: 6, 3: 7}[RED.index(c)] + hot]
            return RED[3] + '90' if n == 'north' and math.floor(63 - y) == 5 and 1.4 < abs(x) < 5.4 else None
        if name.startswith('respiro'):
            return (RED[6] if hot else RED[4]) if c == RED[4] else None
        if c not in RED:
            return RED[4] + '90' if hot and name == 'mascara' and c == STEEL[0] else None
        i = RED.index(c)
        if hot:
            return RED[min(6, i + 4)]
        return RED[1] + '50'  # (at rest hardly there, as on the sheet)
    return paint


if __name__ == '__main__':
    write('agent_b75', 'AgentB75Entity', GROUPS, boxes(), 256, {
        'agent_b75': lambda b, x, y, z, n: b['paint'](b, x, y, z, n), 'agent_b75_glow': glow(False), 'agent_b75_glow_enraged': glow(True)})
    for skin in ('agent_b75_glow', 'agent_b75_glow_enraged'):
        shutil.copy(os.path.join(ROOT, 'build/agent_b75', skin + '.png'), os.path.join(ROOT, 'src/main/resources/assets/otherside/textures/entity', skin + '.png'))
