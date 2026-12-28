#!/usr/bin/env python3
"""1.96.0: the colossal dragon, what the small one of the Nether becomes, after Marco's reference sheet ("Ice Dragon (colossal)",
five views): six texels to a block, so from the snout to the tip of the tail it is some twenty-six blocks, its head fifteen up.
One model, two skins (ice, and red); the skin of the wings is a layer of its own, seen through, and so are the lights of the
eyes: textures <name> (all of it, the one edited in Blockbench), and what the game draws, <name>_body, _wings and _glow.

The wings are modelled spread, the neck straight ahead and the tail straight behind; the bones bend them. Then, inside Blockbench,
tools/colossal_dragon_196_model.js builds it with its animations, and
    python tools/bbmodel_to_java.py blockbench/colossal_dragon.bbmodel ColossalDragon colossal_ice_dragon
takes it (or whatever it was edited into by hand) to the mod. Running this and the .js again undoes edits made by hand; all the
textures but <name> of the ice are written by this script alone."""
import shutil

from mob_model import *

SKINS = {
    'colossal_ice_dragon': {
        'hide': ['#4677ae', '#5a8fc4', '#73a9d5', '#8cc0e1', '#a6d5ec', '#c4e8f5', '#e4f6fb'], 'belly': ['#6fa5d0', '#93c3e0', '#b3daec', '#cdeaf4', '#e6f6fa'],
        'horn': ['#5b93c8', '#79b0da', '#9acde9', '#c0e8f6', '#eafaff'], 'web': ['#4f8cc4', '#66a5d6', '#83bfe4', '#a5d8ef', '#cdeefa'], 'finger': '#5b91c5',
        'claw': ['#8db9d8', '#bfe0ef', '#eefaff'], 'tooth': ['#b9dcea', '#e6f6fb', '#ffffff'], 'dark': '#152a4c', 'gum': '#24477a', 'eye': ['#ffffff', '#c9f4ff'], 'clear': 'c8'},
    'colossal_red_dragon': {
        'hide': ['#470d14', '#651319', '#85201f', '#a22d27', '#bd4030', '#d4603f', '#eb9058'], 'belly': ['#8c3f27', '#b45c31', '#cf7c40', '#e39c55', '#f3c07a'],
        'horn': ['#5a2a28', '#8b4a3a', '#b8754f', '#dba878', '#f6dcb0'], 'web': ['#6d1b1c', '#8c2a24', '#ad3f2d', '#cc5e39', '#e8884e'], 'finger': '#701820',
        'claw': ['#7a5546', '#c49c78', '#f2dcb8'], 'tooth': ['#d9b993', '#f4e4c8', '#fffaf0'], 'dark': '#22060b', 'gum': '#5c1218', 'eye': ['#fff3b0', '#ffc02e'], 'clear': 'dc'},
}
INK = SKINS['colossal_ice_dragon']


def rim(b, x, y, z, n):
    """How many texels a place is from the edges of its side: (from either end across, from the top, from the bottom)."""
    (x0, y0, z0), (x1, y1, z1) = b['from'], b['to']
    if n in ('up', 'down'):
        return min(x - x0, x1 - x), z - z0, z1 - z
    across = min(x - x0, x1 - x) if n in ('north', 'south') else min(z - z0, z1 - z)
    return across, y1 - y, y - y0


def hide(b, x, y, z, n, lift=0.0):
    """Frosted ice (or scales): flat patches a few texels across, a slanting sheen here and there, the edges catching the light."""
    seed = sum(ord(c) for c in b['name'].rstrip('ED')) % 89
    a, c = flat(abs(x), y, z, n)
    # patches of two texels, gathered in clouds
    cloud = smooth(a / 6.0, c / 6.0, seed) - 0.5
    patch = h(math.floor(a / 2), math.floor(c / 2), seed + 3) - 0.5
    at = 2.25 + cloud * 3.6 + patch * 1.5 + lift
    if smooth(a / 9.0, c / 9.0, seed + 7) > 0.55 and (math.floor(a + c) % 11) in (0, 1):
        at += 1.0
    at += {'up': 0.9, 'down': -1.5, 'south': -0.3, 'north': 0.1}.get(n, 0.0)
    side, top, low = rim(b, x, y, z, n)
    if n not in ('up', 'down'):
        at += 0.7 * (1 - min(1.0, (y - b['from'][1]) / max(1.0, b['to'][1] - b['from'][1]))) * -1.0 + 0.35
        if top < 1:
            at += 1.5
        elif low < 1:
            at -= 2.0
        elif side < 1:
            at -= 1.1
        elif side < 2 or top < 2:
            at += 0.7
    elif n == 'up' and side < 1:
        at += 0.8
    return pick(INK['hide'], at)


def plates(b, x, y, z, n, along, deep=6):
    """The pale plates of the throat and the belly, {deep} texels each, a dark line under every one."""
    step = math.floor(along) % deep
    at = 2.6 + (-2.4 if step == 0 else 0.9 if step == deep - 1 else 0.0) + (h(math.floor(along / deep), 7) - 0.5) * 0.8
    at += (smooth(abs(x) / 3, along / 3, 5) - 0.5) * 1.4 - 0.05 * abs(x)
    return pick(INK['belly'], at)


def trunk(b, x, y, z, n):
    half, low = (b['to'][0] - b['from'][0]) / 2, b['from'][1]
    if n == 'down' and abs(x) < half - 2:
        return plates(b, x, y, z, n, z)
    if n == 'north' and abs(x) < half - 4 and y < low + 20:
        return plates(b, x, y, z, n, y)
    if n in ('east', 'west') and y < low + 4 + (1 if math.floor(z / 6) % 2 else 0):
        return plates(b, x, y, z, n, z)
    return hide(b, x, y, z, n)


def keel(b, x, y, z, n):
    return plates(b, x, y, z, n, z if n == 'down' else y, 5) if n in ('north', 'down') or n in ('east', 'west') and z < b['from'][2] + 5 else hide(b, x, y, z, n)


def throat(b, x, y, z, n):
    """A segment of the neck or the tail: its underside, and the lower part of its sides, one plate."""
    half, low, tall = (b['to'][0] - b['from'][0]) / 2, b['from'][1], b['to'][1] - b['from'][1]
    if n == 'down' and abs(x) < half - 1 or n in ('north', 'south') and y < low + tall * 0.3 and abs(x) < half - 1 or n in ('east', 'west') and y < low + tall * 0.3:
        return plates(b, x, y, z, n, z - b['from'][2], round(b['to'][2] - b['from'][2]))
    # the scales overlap: every segment ends in a lighter lip at its front... and is in the shade of the one before it behind
    back = b['to'][2] - z
    return hide(b, x, y, z, n, 0.8 if z - b['from'][2] < 1.0 else -1.0 if back < 1.5 else 0.0)


def shard(b, x, y, z, n):
    """A horn, a spike, a splinter: dark where it grows, clear at its tip, a line of light along it."""
    (x0, y0, z0), (x1, y1, z1) = b['from'], b['to']
    a, c = b['part']
    out = a + (c - a) * (z - z0) / (z1 - z0)
    at = 0.4 + out * 3.4 + {'up': 0.7, 'down': -0.7}.get(n, 0.0) + (h(math.floor(z / 2), math.floor(y), 5) - 0.5) * 0.9
    if n in ('east', 'west') and y1 - y < 1:
        at += 0.8
    return pick(INK['horn'], at)


def skull(b, x, y, z, n):
    if n == 'north' and abs(x) < 5 and y < b['from'][1] + 9:
        return INK['gum'] if y < b['from'][1] + 3 else hide(b, x, y, z, n, -0.6)
    # the hollow of the eye, under the brow
    if n in ('east', 'west') and z < b['from'][2] + 7 and b['from'][1] + 6 <= y < b['from'][1] + 11:
        return INK['dark'] if z < b['from'][2] + 6 else INK['hide'][0]
    return hide(b, x, y, z, n, 0.3)


def eye(b, x, y, z, n):
    """White in the middle, dark all round it."""
    (x0, y0, z0), (x1, y1, z1) = b['from'], b['to']
    if n in ('east', 'west'):
        return INK['eye'][0 if z < z1 - 2 else 1] if y0 + 1 <= y and z < z1 - 1 else INK['dark']
    if n == 'north':
        return INK['eye'][0] if y0 + 1 <= y else INK['dark']
    return INK['dark']


def snout(b, x, y, z, n):
    (x0, y0, z0), (x1, y1, z1) = b['from'], b['to']
    if n == 'down':
        return INK['gum'] if abs(x) < 3.5 else INK['dark']
    if n != 'up' and y < y0 + 1:
        return INK['hide'][0]  # the line of the lip
    if n in ('east', 'west') and y < y0 + 2:
        return pick(INK['hide'], 4.6)
    return hide(b, x, y, z, n, 0.5)


def nostril(b, x, y, z, n):
    if n == 'north':
        return INK['dark'] if y < b['to'][1] - 1 and abs(x) < 3 else INK['hide'][3]
    return hide(b, x, y, z, n, 0.8)


def jaw(b, x, y, z, n):
    if n == 'up':
        return INK['gum'] if abs(x) < 3 and z > b['from'][2] + 2 else INK['dark']
    if n == 'down':
        return plates(b, x, y, z, n, z)
    if n != 'south' and b['to'][1] - y < 1:
        return pick(INK['hide'], 4.4)
    return hide(b, x, y, z, n, -0.2)


def tooth(b, x, y, z, n):
    (x0, y0, z0), (x1, y1, z1) = b['from'], b['to']
    out = (y1 - y) / (y1 - y0) if b['name'].startswith('dente_c') else (y - y0) / (y1 - y0)
    return pick(INK['tooth'], out * 2.4)


def toe(b, x, y, z, n):
    near = (z - b['from'][2]) / (b['to'][2] - b['from'][2])
    return pick(INK['claw'], 2.3 - near * 2.2 + (0.4 if n == 'up' else -0.5 if n == 'down' else 0))


def finger(b, x, y, z, n):
    along = (abs(x) - abs(b['origin'][0])) / 8.0
    at = 1.6 + (smooth(along * 2, 0, 9) - 0.5) * 1.6 + {'up': 1.3, 'down': -1.2}.get(n, 0.0) + (1.0 if n in ('north',) and b['to'][1] - y < 1 else 0)
    return pick(INK['hide'], at)


# the fingers of a wing: how far each is turned back from the arm (degrees) and how long it is; the skin after each, to the next
FINGERS = [(6, 60), (30, 57), (55, 50), (82, 42)]


def ragged(edge, a, seed):
    """Torn: bites out of it, of two texels' width."""
    return edge - 5.0 * h(math.floor(a / 3.0), seed) ** 2 - 1.5 * h(math.floor(a), seed + 1)


def skin_of_wing(at, u, v, thin):
    """{thin}: 0 by the bones, 1 at the edge, where it is lighter and clearer."""
    streak = smooth(u / 7.0, v / 2.2, 33) - 0.5
    at = 0.7 + at + thin * 2.6 + streak * 2.2 + (h(math.floor(u / 2), math.floor(v / 2), 35) - 0.5) * 0.8
    return pick(INK['web'], at) + ('ff' if thin > 1 else INK['clear'])


def web(b, x, y, z, n):
    x0, z0 = abs(b['origin'][0]), b['origin'][2]
    u, v = abs(x) - x0, z - z0
    shade = 0.0 if n == 'up' else -0.4
    if b['name'].startswith('pele_dedo'):
        i = int(b['name'][9]) - 1
        (a0, l0), (a1, l1) = FINGERS[i], FINGERS[i + 1]
        far, angle = math.hypot(u, v), math.degrees(math.atan2(v, u))
        gap = a1 - a0
        if angle > gap + 1.5 or u < 0:
            return None
        t = min(1.0, angle / gap)
        edge = ragged(l0 + (l1 - l0) * t - 13.0 * math.sin(math.pi * t) ** 0.8, angle * 0.9, 41 + i)
        return None if far > edge else skin_of_wing(shade, far, angle * 0.6, min(1.0, far / 60.0))
    if b['name'].startswith('pele_antebraco'):
        t = u / 27.0  # 0 at the elbow, 1 at the wrist
        edge = 24.0 + 16.0 * t ** 1.6
    else:
        t = u / 22.0
        edge = 22.0 + 6.0 * abs(t - 0.45)
    edge = ragged(edge, u, 51)
    return None if v > edge else skin_of_wing(shade, v, u * 0.6, min(1.0, v / 44.0))


GROUPS = [['dragao', None, [0, 0, 0], [0, 0, 0]], ['corpo', 'dragao', [0, 42, 0], [0, 0, 0]]]
NECK = [(16, 18, 33), (14, 16, 26), (14, 15, 16), (12, 14, 0), (12, 13, -16), (10, 12, -28)]  # wide, tall, how far each is bent up from the one before
for i, (_, _, bend) in enumerate(NECK):
    GROUPS.append(['pescoco%d' % (i + 1), 'pescoco%d' % i if i else 'corpo', [0, 46, -22 - 8 * i], [bend, 0, 0]])
GROUPS += [['cabeca', 'pescoco6', [0, 46, -70], [-33, 0, 0]], ['mandibula', 'cabeca', [0, 43, -75], [0, 0, 0]]]
TAIL = [(16, 25), (14, 14), (12, 5), (10, -8), (8, -14), (6, -14), (5, -12), (4, -8)]  # how thick, how far each is bent down
for i, (_, bend) in enumerate(TAIL):
    GROUPS.append(['cauda%d' % (i + 1), 'cauda%d' % i if i else 'corpo', [0, 45, 20 + 9.5 * i], [bend, 0, 0]])
for s, k in ((1, 'E'), (-1, 'D')):
    GROUPS += [
        ['asa_' + k, 'corpo', [s * 10, 54, -14], [0, 0, 0]],
        ['antebraco_' + k, 'asa_' + k, [s * 31, 54, -14], [0, 0, 0]],
        ['mao_' + k, 'antebraco_' + k, [s * 57, 54, -14], [0, 0, 0]],
        *[['dedo%d_%s' % (i + 1, k), 'mao_' + k, [s * 57, 54, -14], [0, -s * a, 0]] for i, (a, _) in enumerate(FINGERS)],
        ['frente_' + k, 'corpo', [s * 12, 44, -14], [0, 0, 0]],
        ['canela_frente_' + k, 'frente_' + k, [s * 12.5, 25, -14], [0, 0, 0]],
        ['pata_frente_' + k, 'canela_frente_' + k, [s * 12.5, 5, -14], [0, 0, 0]],
        ['tras_' + k, 'corpo', [s * 11, 44, 12], [0, 0, 0]],
        ['canela_tras_' + k, 'tras_' + k, [s * 12, 25, 16], [0, 0, 0]],
        ['pata_tras_' + k, 'canela_tras_' + k, [s * 12, 5, 16], [0, 0, 0]],
    ]


def boxes():
    out = []

    def add(name, group, x0, x1, y0, y1, z0, z1, paint, inflate=0.0, rotation=None, pivot=None):
        out.append(box(name, group, [x0, y0, z0], [x1, y1, z1], paint, inflate, rotation, pivot))

    def chain(name, group, start, segments, paint=shard):
        """A horn of pieces end to end: each (thick, long, pitch, yaw): 0, 0 points straight behind, pitch lifts it, yaw turns it to the left."""
        p, total, done = list(start), sum(s[1] for s in segments), 0
        for i, (thick, long, pitch, yaw) in enumerate(segments):
            lo = [p[0] - thick / 2, p[1] - thick / 2, p[2] - 0.5]
            add('%s_%d' % (name, i + 1) if len(segments) > 1 else name, group, lo[0], lo[0] + thick, lo[1], lo[1] + thick, lo[2], lo[2] + long + 1, paint,
                -0.1, [-pitch, yaw, 0], list(p))
            out[-1]['part'] = (done / total, (done + long) / total)
            done += long
            a, b = math.radians(pitch), math.radians(yaw)
            p = [p[0] + long * math.cos(a) * math.sin(b), p[1] + long * math.sin(a), p[2] + long * math.cos(a) * math.cos(b)]

    add('peito', 'corpo', -11, 11, 27, 57, -24, 0, trunk)
    add('quadril', 'corpo', -10, 10, 30, 54, -1, 22, trunk, 0.03)
    add('quilha', 'corpo', -7, 7, 25, 45, -28, -20, keel, 0.02)
    add('dorso', 'corpo', -7, 7, 55, 59, -23, 2, hide, -0.05)
    for i, (wide, tall, _) in enumerate(NECK):
        z = -22 - 8 * i
        add('pescoco%d' % (i + 1), 'pescoco%d' % (i + 1), -wide / 2, wide / 2, 46 - tall / 2, 46 + tall / 2, z - 9, z + 3, throat, 0.02 * (i % 2))
        thick = 3 if i < 4 else 2
        if i:  # (none right before the eyes of whoever rides)
            chain('espinho_pescoco%d' % (i + 1), 'pescoco%d' % (i + 1), [0, 45.5 + tall / 2, z - 4], [(thick, 5, 50, 0), (thick - 1, 4, 36, 0)])

    # the head
    add('cranio', 'cabeca', -7, 7, 40, 53, -84, -69, skull)
    add('focinho', 'cabeca', -5, 5, 43, 50, -98, -83, snout, 0.05)
    add('ponte', 'cabeca', -3, 3, 49, 52, -92, -80, hide, 0.0, [-10, 0, 0], [0, 50, -80])
    add('lingua', 'mandibula', -2, 2, 43, 44, -92, -78, lambda b, x, y, z, n: INK['gum'], -0.1)
    add('mandibula', 'mandibula', -5, 5, 39, 43, -96, -73, jaw, -0.08)
    chain('crista', 'cabeca', [0, 52.5, -78], [(3, 5, 48, 0), (2, 4, 36, 0)])
    chain('crista_baixo', 'cabeca', [0, 52, -71.5], [(3, 5, 40, 0), (2, 3, 28, 0)])
    for i, x in enumerate((-3, 0, 3)):
        chain('barba%d' % (i + 1), 'mandibula', [x, 39.5, -94.5 + abs(x) * 0.5], [(2, 3, -62, 0), (1, 3 if x else 5, -48, 0)])
    for s, k in ((1, 'E'), (-1, 'D')):
        def m(name, group, x0, x1, *rest):
            lo, hi = (x0, x1) if s > 0 else (-x1, -x0)
            add(name + '_' + k, group, lo, hi, *rest)

        def c(name, group, start, segments, paint=shard):
            chain(name + '_' + k, group, [s * start[0], start[1], start[2]], [(t, l, p, s * y) for t, l, p, y in segments], paint)
        m('olho', 'cabeca', 4, 8, 47, 51, -86, -79, eye, -0.25)
        m('sobrancelha', 'cabeca', 2, 9, 50, 53, -88, -76, hide, 0.1, [-7, s * -5, s * 17], [s * 5, 51, -80])
        m('narina', 'cabeca', 1, 4, 49, 52, -98, -94, nostril, 0.12)
        m('bochecha', 'cabeca', 6, 8, 40, 46, -80, -71, hide, 0.0)
        c('chifre', 'cabeca', [4.5, 51.5, -74], [(5, 7, 42, 8), (4, 8, 50, 12), (3, 7, 40, 6), (2, 6, 30, 0)])
        c('chifre_lado', 'cabeca', [6.5, 49.5, -72], [(4, 5, 14, 30), (3, 5, 24, 26), (2, 4, 34, 18)])
        c('chifre_rosto', 'cabeca', [7, 44.5, -73], [(3, 5, -4, 38), (2, 5, 8, 28)])
        c('chifre_queixo', 'cabeca', [6.5, 41, -75], [(3, 4, -22, 34), (2, 4, -8, 24)])
        # teeth: along the lip and at the front, the fangs longest
        for i, (x, z, long) in enumerate(((4.2, -97.3, 5), (4.6, -93.6, 3), (4.6, -90.6, 4), (4.6, -87.6, 3), (4.6, -85, 2), (1.5, -97.6, 3))):
            m('dente_cima%d' % (i + 1), 'cabeca', x - 1 if i == 0 else x - 0.5, x + 1 if i == 0 else x + 0.5, 43.4 - long, 43.4, z - 1 if i == 0 else z - 0.5, z + 1 if i == 0 else z + 0.5, tooth, -0.12 if i == 0 else 0.05)
        for i, (x, z, long) in enumerate(((4.2, -95.2, 5), (4.5, -92, 3), (4.5, -89, 3), (4.5, -86, 2), (1.6, -95.4, 3))):
            m('dente_baixo%d' % (i + 1), 'mandibula', x - 0.5, x + 0.5, 42.8, 42.8 + long, z - 0.5, z + 0.5, tooth, 0.05)

        # the wings: upper arm, forearm, wrist with its hook, four fingers, and the skin between them
        m('ombro_asa', 'corpo', 7, 13, 45, 59, -21, -7, hide, 0.04)
        m('asa_osso', 'asa_' + k, 9, 32, 51, 57, -17, -11, hide, 0.05)
        m('antebraco', 'antebraco_' + k, 30, 58, 52, 57, -16, -11, hide, 0.0)
        m('punho', 'mao_' + k, 54, 60, 51, 57, -17, -11, hide, 0.0)
        c('gancho', 'mao_' + k, [58, 54, -16], [(4, 5, 10, 160), (3, 5, 0, 135), (2, 4, -12, 112)])
        c('lasca_cotovelo', 'antebraco_' + k, [31, 56, -13], [(3, 5, 30, 40), (2, 4, 20, 34)])
        out.append(box('pele_braco_' + k, 'asa_' + k, [9 if s > 0 else -32, 53.8, -14], [32 if s > 0 else -9, 53.8, 16], web, pivot=[s * 10, 54, -14]))
        out.append(box('pele_antebraco_' + k, 'antebraco_' + k, [31 if s > 0 else -58, 54, -14], [58 if s > 0 else -31, 54, 28], web, pivot=[s * 31, 54, -14]))
        for i, (_, long) in enumerate(FINGERS):
            bone, half = 'dedo%d_%s' % (i + 1, k), round(long * 0.5)
            pivot = [s * 57, 54, -14]
            m('dedo%d' % (i + 1), bone, 57, 57 + half, 52.5, 55.5, -15.5, -12.5, finger, 0.0, None, pivot)
            m('ponta_dedo%d' % (i + 1), bone, 56 + half, 57 + long, 53, 55, -15, -13, finger, 0.0, None, pivot)
            if i < 3:
                lo, hi = (57, 57 + long) if s > 0 else (-57 - long, -57)
                out.append(box('pele_dedo%d_%s' % (i + 1, k), bone, [lo, 53.9 - 0.06 * i, -14], [hi, 53.9 - 0.06 * i, 14 if i else 12], web, pivot=pivot))

        # the legs
        m('frente', 'frente_' + k, 8, 17, 22, 48, -21, -8, hide, 0.02)
        m('canela_frente', 'canela_frente_' + k, 9, 16, 4, 26, -18, -10, hide, 0.0)
        m('pata_frente', 'pata_frente_' + k, 7, 18, 0, 5, -22, -9, hide, 0.02)
        for i, x in enumerate((8.6, 12.5, 16.4)):
            m('dedo_frente%d' % (i + 1), 'pata_frente_' + k, x - 1.5, x + 1.5, 0, 4, -26, -21, hide, 0.0)
            m('garra_frente%d' % (i + 1), 'pata_frente_' + k, x - 1, x + 1, 0, 2, -30, -25, toe, 0.0, [-6, 0, 0], [s * x, 1, -25])
        c('lasca_frente1', 'canela_frente_' + k, [14, 22, -11], [(4, 7, 38, 20), (3, 7, 52, 16), (1, 4, 56, 12)])
        c('lasca_frente2', 'canela_frente_' + k, [14.5, 15, -11], [(4, 6, 30, 28), (2, 6, 46, 22)])
        c('lasca_frente3', 'canela_frente_' + k, [13.5, 9, -11], [(3, 5, 22, 22), (2, 4, 38, 16)])
        m('tras', 'tras_' + k, 7, 17, 21, 50, 3, 20, hide, 0.04)
        m('canela_tras', 'canela_tras_' + k, 8, 16, 4, 26, 11, 20, hide, 0.0)
        m('pata_tras', 'pata_tras_' + k, 6, 18, 0, 5, 7, 20, hide, 0.02)
        for i, x in enumerate((7.8, 12, 16.2)):
            m('dedo_tras%d' % (i + 1), 'pata_tras_' + k, x - 1.5, x + 1.5, 0, 4, 3, 8, hide, 0.0)
            m('garra_tras%d' % (i + 1), 'pata_tras_' + k, x - 1, x + 1, 0, 2, -1, 4, toe, 0.0, [-6, 0, 0], [s * x, 1, 4])
        c('lasca_tras', 'canela_tras_' + k, [12, 10, 19], [(3, 5, 30, 10), (2, 4, 46, 6)])
        # splinters by the wings' roots and along the flanks of the back
        c('lasca_ombro', 'corpo', [7, 58, -8], [(4, 6, 52, 18), (3, 5, 40, 14), (1, 3, 34, 10)])
        c('lasca_ombro2', 'corpo', [8, 56, 1], [(3, 5, 44, 24), (2, 4, 32, 18)])
    for i, z in enumerate((5, 11, 17)):  # (bare where one rides)
        chain('espinho_dorso%d' % (i + 1), 'corpo', [0, 58.5 if z < 2 else 53.5, z], [(4, 6, 56, 0), (3, 5, 42, 0)])
    for i, (thick, _) in enumerate(TAIL):
        z = 20 + 9.5 * i
        add('cauda%d' % (i + 1), 'cauda%d' % (i + 1), -thick / 2, thick / 2, 45 - thick / 2, 45 + thick / 2, math.floor(z) - 1, math.floor(z) + 10, throat, 0.02 * (i % 2))
        chain('espinho_cauda%d' % (i + 1), 'cauda%d' % (i + 1), [0, 44.6 + thick / 2, z + 3], [(3, 5, 48, 0), (2, 4, 34, 0)] if i < 4 else [(2, 5, 42, 0)])
    for i, (yaw, pitch, long) in enumerate(((-52, 4, 7), (-26, 14, 9), (0, 8, 12), (26, 14, 9), (52, 4, 7))):
        chain('ponta%d' % (i + 1), 'cauda8', [yaw / 26.0, 45, 94], [(3, long * 0.5, pitch, yaw * 0.8), (2, long * 0.6, pitch + 12, yaw * 0.6)])
    for b in out:  # whole texels only
        for i in range(3):
            size = max(0, round(b['to'][i] - b['from'][i]))
            mid = (b['to'][i] + b['from'][i]) / 2
            if abs(b['to'][i] - b['from'][i] - size) > 1e-6:
                b['from'][i], b['to'][i] = mid - size / 2, mid + size / 2
    return out


def skin(name, what):
    def paint(b, x, y, z, n):
        global INK
        INK = SKINS[name]
        wing, light = b['name'].startswith('pele_'), b['name'].startswith('olho')
        if what == 'wings':
            return b['paint'](b, x, y, z, n) if wing else None
        if what == 'glow':
            c = b['paint'](b, x, y, z, n) if light else None
            return c if c in INK['eye'] else None
        return None if wing and what == 'body' else b['paint'](b, x, y, z, n)
    return paint


if __name__ == '__main__':
    kinds = [(name + suffix, name, what) for name in SKINS for suffix, what in (('', 'all'), ('_body', 'body'), ('_wings', 'wings'), ('_glow', 'glow'))]
    write('colossal_dragon', 'DragaoColossal', GROUPS, boxes(), 512, {file: skin(name, what) for file, name, what in kinds})
    for file, _, _ in kinds:
        shutil.copy(os.path.join(ROOT, 'build/colossal_dragon', file + '.png'), os.path.join(ROOT, 'src/main/resources/assets/otherside/textures/entity', file + '.png'))
