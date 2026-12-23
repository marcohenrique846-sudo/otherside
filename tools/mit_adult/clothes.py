"""What she wears in Marco's sheet, each piece shaped after the outlines measured in his views and coloured from them (tracing.py): blouse and
laced corset, short blue jacket with puffed sleeves, black skirt, the two long panels with their fringe, stockings, boots; the golden wheel, the great
key, the halo and the stars."""
import numpy as np
from PIL import Image

import tracing as drawing
from cel import metal, ramp, sheet, solid
from figure import LEG, SIDES, SKIN, angles, around, leg, section, torso
from low import CHARTS, PI, Chart, Mesh, arr, catmull, gem, grid, lerp_rows, normal, oriented, tube, unit

BLUE, DARK = '#A9C8F0', '#2A2836'
BLACK = ('#3A3949', '#2A2836', '#1C1A27', '#13111C')
GEM = ('#B4F6FF', '#34C6E8', '#1290BE', '#0C6C9C')
GOLD = ('#FFE79A', '#E3AE45', '#B47C26', '#7E5318')
ICE = ('#E9FAFF', '#B5E6FA', '#7FC4E8', '#5596C4')
ARM_X, ARM_Z = 5.0, 1.3


def box(x0, y0, x1, y1):
    return [(x0, y0), (x1, y0), (x1, y1), (x0, y1)]


# her left arm and hand, where they stand before the body
HAND_0 = [(178, 374), (176, 350), (180, 336), (183, 322), (230, 322), (230, 376)]
ARM_2 = [(690, 226), (668, 227), (662, 229), (663, 243), (666, 258), (675, 272), (678, 282), (689, 289), (687, 299), (676, 319), (690, 335), (760, 335), (760, 226)]


def corset():
    solid('Colo', 'tronco', tube([(0, 47.9, .6), (0, 48.35, .6), (0, 48.6, .6), (0, 48.8, .6)], [2.5, 1.98, 1.56, 1.3], [1.6, 1.62, 1.45, 1.2], sides=14, up=(0, 0, -1)), ('#FBE9E0', '#F8E1D7', '#F0CFC4', '#E2B7AE'))
    ys = [48.65, 48.4, 48.0, 47.5, 46.9, 46.2, 45.4, 44.7, 44.0, 43.3, 42.6, 41.8, 41.0, 40.3, 39.4, 38.4, 37.4, 36.4, 35.4]
    sheet('Espartilho', 'tronco', torso(ys, angles(40)), None, DARK, density=38, shade=0,
          traced=dict(kind='corset', views=(0, 2, 4), thin=3, skip={0: [HAND_0, box(60, 318, 117.5, 346), box(182.5, 318, 240, 346)], 2: [box(626, 200, 800, 322), box(638.5, 200, 800, 720), box(570, 345, 800, 720)], 4: [box(1040, 222, 1344, 317.5), box(1040, 300, 1172, 420), box(1228, 300, 1344, 420)]}))


#          y   edge x  edge z  half  back
JACKET = [(48.3, 2.5, -1.05, 2.66, 2.38), (48.02, 2.8, -1.35, 3.7, 2.62), (47.66, 3.12, -1.70, 4.45, 2.88), (47.3, 3.3, -1.95, 4.98, 3.05), (46.9, 3.55, -2.15, 5.12, 3.2), (46.2, 3.85, -2.45, 5.12, 3.38), (45.4, 4.12, -2.7, 4.98, 3.5), (44.4, 4.32, -2.8, 4.82, 3.55),
          (43.2, 4.32, -2.8, 4.74, 3.55), (42.0, 4.15, -2.8, 4.68, 3.5), (40.6, 3.85, -2.75, 4.62, 3.42), (39.4, 3.6, -2.75, 4.6, 3.36), (38.4, 3.5, -2.75, 4.6, 3.32)]


def jacket():
    def row(y, off=0.0):
        xe, ze, h, b = lerp_rows(JACKET, [y])[0]
        h, b = h + off, b + off
        z = (ze + b) / 2 + .3
        side = catmull([(xe, y, ze - off), (max(h * .955, xe + .06), y, (ze + z) / 2 - .30), (h, y, z), (h * .90, y, z + (b - z) * .68), (h * .55, y, b * .96), (0, y, b)], 15)
        return np.vstack([side, side[-2::-1] * [-1, 1, 1]])
    ys = [r[0] for r in JACKET]
    p = np.array([row(y) for y in ys])
    way = dict(kind='cloth', views=(0, 2, 4), thin=3, skip={0: [HAND_0, box(20, 215, 98, 400), box(203, 215, 300, 400)], 2: [ARM_2], 4: [box(1040, 200, 1150, 420), box(1240.5, 200, 1344, 420)]})
    sheet('Jaqueta', 'tronco', p, None, BLUE, closed=False, density=38, out=(0, 43, 0), shade=0, traced=way)
    q = np.array([row(y, -.10) for y in ys])
    sheet('Jaqueta dentro', 'tronco', q, None, '#7C9FD4', closed=False, density=3, out=(0, 43, 0), inside=True, shade=0)
    # the white frill that stands out from its front edges
    for s in (1, -1):
        rows = []
        for y in np.linspace(47.2, 39.1, 28):
            e = row(y)[0]
            wide = np.interp(y, [39.1, 39.8, 43.5, 45.4, 46.4, 47.2], [.15, .60, .90, .70, .30, .05]) * (1 + .13 * np.sin(y * 7.5))
            rows.append([(s * (e[0] - .52 * wide * k ** 1.4 + .05), y, e[2] - wide * k) for k in (0, .35, .7, 1)])
        sheet('Babado', 'tronco', np.array(rows), lambda p: [p.rect(0, v, 1, v + .010, '#C6CCE4') for v in np.arange(.03, 1, .104)], '#EDF0FB', closed=False, density=24, out=(0, 43, 0), shade=.12)
    # its cloth has a thickness along the edges
    m = Mesh('Jaqueta borda', 'tronco')
    for a, b in ((p[:, 0], q[:, 0]), (p[:, -1], q[:, -1]), (p[-1], q[-1])):
        n = len(a)
        solid('', '', (np.vstack([a, b]), [(i, i + 1, n + i + 1, n + i) for i in range(n - 1)]), ('#FFFFFF', '#EEF2FC', '#C6D4EE', '#9DB4DA'), None, mesh=m)
        solid('', '', (np.vstack([a, b]), [(n + i, n + i + 1, i + 1, i) for i in range(n - 1)]), ('#FFFFFF', '#EEF2FC', '#C6D4EE', '#9DB4DA'), None, mesh=m)


# ------------------------------------------------------------------ arms

def rounds(x, rows, n, s, flat=1.0):
    a = angles(n)
    return np.array([around(a, r, r * flat, r * flat, x + s * c, ARM_Z, y, 1) for y, r, c in rows])


def sleeves():
    for n, s in SIDES:
        g, h, x = 'braco_' + n, 'antebraco_' + n, s * ARM_X
        way = dict(kind='sleeve', views=(0, 4) if s > 0 else (0, 2, 4), mirror=False, thin=2, least=.22 if s > 0 else .06, sharp=12, rows=True,
                   skip={0: [box(102, 200, 199, 400)], 2: [[(570, 200), (662, 229), (663, 243), (666, 258), (675, 272), (678, 282), (689, 289), (687, 299), (676, 319), (570, 330)]], 4: [box(1150.5, 200, 1239, 420)]})
        solid('Braco', g, tube([(x, 46, ARM_Z), (x, 42, ARM_Z), (x, 38.4, ARM_Z)], [.8, 1.0, 1.1], sides=10), ('#C4DEFB', '#A3C6F2', '#7FA6DC', '#6187C2'))
        v = rounds(x, [(47.92, .34, -.95), (47.7, .92, -.62), (47.0, 1.16, -.22), (46.2, 1.30, -.03), (45.4, 1.42, 0), (44.5, 1.55, 0), (43.6, 1.70, 0), (43.05, 1.78, 0), (42.72, 1.74, 0), (42.62, 1.52, 0), (41.62, 1.50, 0),
                       (41.5, 1.68, 0), (41.1, 1.95, .03), (40.5, 2.06, .06), (39.9, 1.98, .05), (39.3, 1.72, .02), (38.9, 1.40, 0), (38.6, .85, 0)], 16, s)
        # gathered cloth is not round
        k = np.arange(16)
        c = arr(x, 0, ARM_Z)
        for i, d in ((4, .02), (5, .05), (6, .06), (12, .04), (13, .07), (14, .06)):
            v[i] = c * [1, 0, 1] + (v[i] - c) * (1 + d * np.where((k + i) % 2 == 0, 1, -1))[:, None] ** np.array([1, 0, 1])
        sheet('Manga', g, v, None, BLUE, density=36, shade=0, traced=way)
        # the flare of points over the elbow (on the bent arm it lies under the fold)
        m = 14
        rows = rounds(x, [(40.1, 1.80, .04), (39.6, 1.98, .06), (39.35, 2.18, .08)], m, s)
        q = np.arange(m)
        tip = np.where(q % 3 == 0, 1.0 + (.10 if s > 0 else .05), np.where(q % 3 == 1, .95, .90))
        rows[-1] = c * [1, 0, 1] + (rows[-1] - c * [1, 0, 1]) * tip[:, None] ** np.array([1, 0, 1]) + np.where(q % 3 == 0, .20 if s > 0 else .05, -.10)[:, None] * [0, 1, 0]
        for side in (False, True) if s > 0 else ():
            sheet('Manga barra', g, rows - (unit((rows - c) * [1, 0, 1]) * .04 if side else 0), lambda p: p.rect(0, .80, 1, 1, '#F2F6FE'), '#BFD8F8' if not side else '#8AAEE2', density=30, inside=side, shade=.17 if not side else 0,
                  traced=None if side else dict(way, wash=.75))
        sheet('Manga justa', h, rounds(x, [(39.05, 1.30, 0), (38.85, 1.44, 0), (38.42, 1.44, 0), (38.35, 1.30, 0), (37.3, 1.30, 0), (36.0, 1.25, 0), (34.72, 1.26, 0)], 14, s), None, BLUE, density=36, shade=0, traced=way)
        low = dict(way, kind='dark', skip={0: [box(100, 200, 180, 400), HAND_0 if s > 0 else box(0, 0, 1, 1)], 2: [box(570, 200, 664, 400)], 4: [box(1165, 200, 1239, 420)]})
        sheet('Luva cano', h, rounds(x, [(34.95, 1.10, 0), (34.0, 1.06, 0), (33.0, .94, 0), (32.2, .86, 0), (31.7, .84, 0)], 12, s), None, '#211F2C', density=36, shade=0, traced=low)
        solid('Manga boca', h, (np.vstack([rounds(x, [(34.72, 1.26, 0)], 14, s)[0], rounds(x, [(34.8, 1.05, 0)], 14, s)[0]]), [(i, (i + 1) % 14, 14 + (i + 1) % 14, 14 + i) for i in range(14)]), ('#FFFFFF', '#EEF2FC', '#C6D4EE', '#9DB4DA'), None)
        hand(n, s, x)


def placed(group, v):
    """Places where she stands -> the group's own, before its stance turns it."""
    from build import stance_of
    turn, moved = stance_of(group)
    return (np.asarray(v, float) - moved) @ turn


def palm(g, rows):
    """A glove lofted through ovals: (middle, long half axis, short half axis)."""
    a = np.linspace(0, 2 * PI, 12, endpoint=False)
    v = np.array([arr(*c) + np.cos(a)[:, None] * arr(*u) + np.sin(a)[:, None] * arr(*w) for c, u, w in rows])
    v = placed(g, v.reshape(-1, 3))
    k = len(rows)
    ends = placed(g, [rows[0][0], rows[-1][0]])
    solid('Luva', g, (np.vstack([v, ends]), grid(k, 12, True) + [(i, (i + 1) % 12, k * 12) for i in range(12)] + [((k - 1) * 12 + i, (k - 1) * 12 + (i + 1) % 12, k * 12 + 1) for i in range(12)]), BLACK)


def digits(n):
    """The fingers, built hanging straight; round at every joint, so that they bend without a gap."""
    from build import FINGERS, GROUPS
    for (m, name), (a, b, c, r) in FINGERS.items():
        if m != n:
            continue
        g = '%s_%s' % (name, n)
        h = g.replace('_', '_ponta_')
        o, p = np.array(GROUPS[g][1]), np.array(GROUPS[h][1])
        k, l = o[1] - p[1], float(np.linalg.norm(np.array(c) - b))
        solid('Dedo', g, tube([o + [0, r * .35, 0], o + [0, r * .2, 0], o, p + [0, k * .3, 0], p, p - [0, r * .5, 0], p - [0, r * .85, 0]], [r * .5, r * .85, r * 1.0, r, r * .97, r * .84, r * .45], sides=8), SKIN)
        solid('Dedo ponta', h, tube([p + [0, r * .8, 0], p + [0, r * .5, 0], p, p - [0, l * .55, 0], p - [0, l * .82, 0], p - [0, l * .95, 0], p - [0, l, 0]], [r * .45, r * .8, r * .96, r * .92, r * .76, r * .5, r * .2], sides=8), SKIN)
        if n == 'D' or name == 'polegar':  # the glove ends over the first bone
            solid('Dedo luva', g, tube([o + [0, r * .8, 0], o + [0, r * .4, 0], o, o - [0, k * (.28 if name != 'polegar' else .42), 0]], [r * .6, r * 1.02, r * 1.16, r * 1.13], sides=8), BLACK)


def hand(n, s, x):
    """Placed as the sheet shows them; half gloves with a small blue stone on the back."""
    g, z = 'mao_' + n, ARM_Z
    solid('Pulseira', g, tube([(x, 32.02, z), (x, 31.88, z)], [.92, .92], sides=12), ('#D8BE7A', '#B49A5C', '#8E7644', '#6B5832'))
    digits(n)
    if s < 0:  # a loose fist on the hip, the thumb behind
        palm(g, [((-6.66, 35.72, .50), (-.22, -.66, .26), (-.62, .20, -.42)), ((-6.36, 35.45, -.08), (-.24, -.80, .28), (-.62, .20, -.42)), ((-5.98, 35.15, -.80), (-.33, -1.12, .30), (-.56, .18, -.40)),
                 ((-5.65, 34.85, -1.60), (-.42, -1.45, .30), (-.46, .15, -.36)), ((-5.32, 34.60, -2.10), (-.46, -1.60, .30), (-.40, .12, -.34)), ((-5.12, 34.52, -2.36), (-.44, -1.52, .30), (-.32, .08, -.26))])
        stone, out = (-6.62, 35.68, -.70), (-.80, .25, -.55)
    else:  # hanging, its back to the front and the thumb toward her
        palm(g, [((7.72, 31.95, -1.08), (.82, .12, 0), (0, 0, .78)), ((7.85, 31.0, -1.10), (.88, .12, 0), (0, 0, .66)), ((8.05, 30.0, -1.15), (1.0, .12, 0), (0, 0, .58)), ((8.25, 29.0, -1.20), (1.08, .12, 0), (0, 0, .54)),
                 ((8.40, 28.2, -1.22), (1.04, .12, 0), (0, 0, .48)), ((8.45, 27.85, -1.22), (.92, .10, 0), (0, 0, .36))])
        return
    turn = placed(g, [stone, arr(*stone) + unit(out)])
    solid('Luva pedra', g, gem(tuple(turn[0]), tuple(turn[1] - turn[0]), .27, .35, 8), ('#CDEBFA', '#8CC6E6', '#5B9CC8', '#3E78A4'))


# ------------------------------------------------------------------ skirt and panels

#        y    half  front  back
SKIRT = [(37.4, 3.95, -4.55, 2.6), (36.6, 4.15, -4.72, 2.65), (35.6, 4.42, -4.88, 2.75), (34.4, 4.75, -5.05, 2.95), (33.0, 5.1, -5.22, 3.25), (31.0, 5.6, -5.5, 3.7), (29.0, 6.05, -5.76, 4.1), (27.0, 6.5, -6.05, 4.5),
         (25.9, 6.80, -6.22, 4.75), (24.6, 7.05, -6.42, 4.95), (23.6, 7.25, -6.6, 5.1), (22.4, 7.45, -6.8, 5.25)]


def skirt():
    a = angles(60)

    def cloth(off=0.0, rows=SKIRT):
        v = []
        for y, x, f, b in rows:
            deep = .045 * np.clip((35.5 - y) / 12, 0, 1)
            w = np.cos(a * 12) * deep + deep * .6
            v.append(section(a, x + off, f - off, b + off, y) * (1 + w)[:, None] ** np.array([1, 0, 1]))
        return np.array(v)
    def plain(c, q):  # the belt has one buckle only
        side = np.abs((np.arange(c.shape[1]) + .5) / c.shape[1] - .5) > .17
        c[(q[..., 1] > 36.3) & side[None], :3] = [42, 40, 54]
        return c
    way = dict(kind='dark', views=(0,), fold=1.02 / (2 * PI), thin=2, skip={0: [HAND_0, box(60, 318, 119, 338), box(181, 318, 240, 338), box(166, 356, 236, 442), box(182, 440, 236, 456)]}, cut=lambda q, v: v > .9, after=plain)
    sheet('Saia', 'saia', cloth(), None, DARK, density=36, shade=0, traced=way)
    sheet('Saia dentro', 'saia', cloth(-.10), None, '#16141E', density=30, inside=True, shade=0, traced=dict(way, tone=(.5, .5, .56)))
    # fitted shorts beneath
    sheet('Short', 'quadril', torso([36.8, 35, 33, 31.5, 30.0], angles(16), -.25), None, '#201E2A', density=3)
    solid('Short fundo', 'quadril', tube([(0, 30.9, 2.4), (0, 29.7, 1.4), (0, 29.5, 0), (0, 29.8, -1.6), (0, 30.8, -2.9)], [2.3, 2.1, 2.0, 2.0, 2.0], .9, sides=6, up=(0, 1, 0)), BLACK)


def cloak(t, k):
    """A place on her right panel: t from its front edge (0) to the slit behind (1), k from the waist down to the end of the fringe."""
    t, k = np.broadcast_arrays(np.asarray(t, float), np.asarray(k, float))
    n = 60
    top = catmull([(3.98, 36.9, -1.15), (4.12, 36.9, .5), (3.35, 36.9, 2.2), (1.8, 36.9, 2.75), (.10, 36.9, 2.9)], n)
    end = catmull([(10.35, 3.6, -1.0), (13.75, 4.3, 1.3), (14.0, 5.9, 4.6), (11.6, 7.5, 8.3), (7.4, 8.9, 10.8), (2.85, 9.5, 11.7)], n)

    def on(c):
        return np.stack([np.interp(t, np.linspace(0, 1, n), c[:, i]) for i in range(3)], -1)
    a, b = on(top), on(end)
    belly = k + .7 * np.clip(k, 0, 1) ** 1.5 * (1 - k)  # it swells below the hips
    v = np.stack([a[..., 0] + (b - a)[..., 0] * (belly * (1 - t) + k * t), a[..., 1] + (b - a)[..., 1] * k, a[..., 2] + (b - a)[..., 2] * np.clip(k, 0, None) ** 1.08], -1)
    w = unit(np.stack([v[..., 0], 0 * k, v[..., 2] - .5], -1))
    return v + w * (.20 * k ** 2 * np.sin(t * PI * 9 + .4))[..., None]


def panels():
    """From the hips to the slit at the middle of the back, lowest at their front corners; a white fringe with open slits."""
    t = np.linspace(0, 1, 27)
    ks = np.concatenate([np.linspace(0, .86, 10), [.93, 1]])
    for n, s in SIDES:
        out = cloak(t[None], ks[:, None]) * [s, 1, 1]
        way = dict(kind='blue', views=(2, 4), thin=2, sharp=6, cut=lambda q, v: v > .86, skip={2: [box(570, 200, 700, 336), box(570, 330, 657.5, 720), box(570, 325, 692, 352)], 4: [box(1040, 200, 1344, 345), [(1190, 400), (1201, 400), (1214.5, 484), (1175.5, 484)]]})
        sheet('Painel ' + n, 'painel_' + n, out, None, '#7FA3DA', closed=False, density=34, out=(0, 20, 0), shade=0, traced=way)
        low = out - unit((out - arr(0, 0, .5)) * [1, 0, 1]) * .08
        up = low + (np.interp(t, [0, .12, .45, 1], [0, 0, 1.5, 2.5])[None] * ks[:, None] ** 2)[..., None] * [0, 1, 0]  # seen from the front its far hem hangs higher
        sheet('Painel dentro ' + n, 'painel_' + n, up, None, '#6E95CD', closed=False, density=34, out=(0, 20, 0), inside=True, shade=0, traced=dict(way, at=low, tone=(.84, .87, .93)))
        # the dark strap that crosses its top
        p = cloak(np.linspace(0, .72, 12), np.linspace(.110, .080, 12)) * [s, 1, 1]
        solid('Correia', 'painel_' + n, tube(p + unit((p - arr(0, 0, .5)) * [1, 0, 1]) * .05, .08, .19, sides=6, up=(0, 1, 0)), BLACK)
    # from the front the cloth closes between her legs; from behind the slit stays open
    v = []
    for k in np.linspace(.35, 1, 8):
        p = cloak(1.0, k)
        v.append([(x * p[0] * 1.04, p[1] + 2.5 * k ** 2, p[2] + .03) for x in np.linspace(-1, 1, 5)])

    def hem(c, q):
        x, d = q[..., 0], ((np.arange(c.shape[0]) + .5) / c.shape[0] * .65 + .35)[:, None] * np.ones(c.shape[1])
        c[..., :3] = np.where((np.abs(x) % 1.3 < .10)[..., None], [94, 131, 190], [104, 142, 199])
        c[(d > .872) & (d < .888), :3] = [214, 224, 246]
        c[d > .905, :3] = [198, 206, 232]
        slit = np.abs((x / .46) % 1 - .5) < .22
        c[..., 3] = np.where(slit & ((d > .966) | (d > .922) & (d < .944)), 0, 255)
        return c
    sheet('Painel meio', 'saia', np.array(v), None, '#6E95CD', closed=False, density=34, out=(0, 20, 40), shade=0, traced=dict(kind='blue', views=(0,), wash=0, after=hem))


# ------------------------------------------------------------------ legs

def knee(rows, start, way):
    """Closes the end of a leg piece with half a ball round the joint."""
    end = rows[-1] if way < 0 else rows[0]
    c = (end.max(0) + end.min(0)) / 2
    caps = [c + (end - c) * f + [0, y - end[0, 1], 0] for y, f in start]
    return np.vstack([rows, caps]) if way < 0 else np.vstack([caps[::-1], rows])


def legs():
    drawing_skin = (251, 228, 218)
    way = dict(kind='leg', views=(0, 4), mirror=False, thin=2, least=.28, sharp=4, rows=True)
    for n, s in SIDES:
        g, h, f = 'coxa_' + n, 'canela_' + n, 'pe_' + n
        a = angles(20)
        mine = box(150, 440, 240, 720) if s > 0 else box(60, 440, 150, 720)
        behind = box(1040, 440, 1195, 720) if s > 0 else box(1195, 440, 1344, 720)
        over = dict(way, skip={0: [box(60, 300, 260, 474.5), mine], 4: [box(1040, 300, 1344, 480), behind]})

        def bare(c, q):  # what the skirt always covers in the sheet
            c[q[..., 1] > 22.2, :3] = drawing_skin
            return c
        sheet('Perna', g, knee(leg([31, 29, 27, 25, 23.6, 22.5, 21.6, 20.6, 19.4, 18.4, 17.4, 17.0], a, s), ((16.3, .92), (15.85, .74), (15.6, .42), (15.52, .03)), -1), None, SKIN[1], density=36, shade=0, traced=dict(over, after=bare))
        sheet('Bota', h, knee(leg([17.8, 17.2, 16.2, 15.2, 14.2, 13.4, 12.4, 11.2, 9.8, 8.4, 7.0, 5.8, 4.4], a, s, -.02), ((18.5, .92), (18.95, .74), (19.2, .42), (19.28, .03)), 1), None, '#373642', density=36, shade=0, traced=dict(over, kind='boot'))
        # the shoe: heel to toe, square in front; two silver bars; a grey sole with its heel
        x = s * 2.27
        rows = [(2.16, .95, 3.2), (1.9, 1.16, 4.3), (1.35, 1.25, 5.3), (.2, 1.27, 5.55), (-.9, 1.27, 5.35), (-1.6, 1.29, 4.7), (-2.3, 1.33, 4.05), (-3.2, 1.38, 3.45), (-4.2, 1.38, 3.1), (-4.85, 1.30, 2.75), (-5.12, 1.10, 2.1)]
        v = []
        for z, w, y1 in rows:
            b = 1.15 if z > -.6 else .72
            v.append([(x - w, b, z), (x - w * 1.02, b + (y1 - b) * .55, z), (x - w * .80, y1 - .12, z), (x - w * .35, y1, z), (x + w * .35, y1, z), (x + w * .80, y1 - .12, z), (x + w * 1.02, b + (y1 - b) * .55, z), (x + w, b, z)])
        k, m = len(rows), 8
        v = np.array(v, float)
        v = np.concatenate([v[:1].mean(1, keepdims=True) + (v[:1] - v[:1].mean(1, keepdims=True)) * .03, v, v[-1:].mean(1, keepdims=True) + (v[-1:] - v[-1:].mean(1, keepdims=True)) * .03])  # closed at heel and toe
        sheet('Sapato', f, v, None, '#2F2D39', density=36, shade=0, traced=dict(kind='leg', views=(0, 2, 4), thin=2, least=.05, sharp=4, skip={0: [mine, box(60, 693, 240, 720)], 2: [box(655, 300, 800, 720), box(570, 300, 800, 655), box(570, 692, 800, 720)], 4: [behind, box(1040, 688, 1344, 720)]}))
        v = []
        for z, w, _ in rows:
            w, z = w + .07, z * 1.015
            low, high = (.78, 1.12) if z > -.6 else (.02, .66)
            low = .62 if -1.1 < z < -.6 else low
            v.append([(x - w, low, z), (x + w, low, z), (x + w, high, z), (x - w, high, z)])
        solid('Sola', f, (np.array(v, float).reshape(-1, 3), grid(k, 4, True) + [(0, 1, 2, 3), tuple((k - 1) * 4 + j for j in range(4))]), ('#9496AE', '#7A7C95', '#5E6078', '#484A5F'), smooth=False)
        w = 1.24
        solid('Salto', f, (np.array([(x + i * w, y, z) for y in (0, .95) for i, z in ((-1, 2.14), (1, 2.14), (1, .15), (-1, .15))]), [(0, 1, 2, 3), (4, 5, 6, 7)] + [(i, (i + 1) % 4, 4 + (i + 1) % 4, 4 + i) for i in range(4)]),
              ('#9496AE', '#7A7C95', '#5E6078', '#484A5F'), smooth=False)


# ------------------------------------------------------------------ gold, taken from the drawing as it is

class Cast:
    """Pieces drawn on a plate of the sheet: places are (x, y) in the pixels of a view and a height over the plate; world() sets them up."""

    def __init__(self, name, group, view, frame, world):
        self.m, self.world = Mesh(name, group), world
        x0, y0, x1, y1 = frame
        a = drawing.image(view)
        k, left = drawing.K, drawing.VIEWS[view][0]
        i0, j0 = int((x0 - left) * k), int((y0 - drawing.TOP) * k)
        q = a[max(j0, 0):int((y1 - drawing.TOP) * k), i0:int((x1 - left) * k)]
        self.o = (i0 / k + left, max(j0, 0) / k + drawing.TOP)
        ok = drawing.worn(drawing.accepts('metal', q), 1)
        c = Chart(q.shape[1], q.shape[0])
        c.img = Image.fromarray(np.clip(drawing.fill(q, ok), 0, 255).astype(np.uint8), 'RGB').convert('RGBA')
        CHARTS.append(c)
        self.c = c
        self.n = unit(world(np.array([[x0, y0, 1.0]]))[0] - world(np.array([[x0, y0, 0.0]]))[0])

    def add(self, v, f, seen=None, orient='volume', rim=GOLD, flat=.30):
        v = np.asarray(v, float).reshape(-1, 3)
        w = self.world(v)
        seen = v if seen is None else np.asarray(seen, float).reshape(-1, 3)
        k = self.m.add(w)
        side = ramp(tuple(rim))
        for x in oriented(w, f, orient):
            nn = normal(w[list(x)])
            if abs(nn @ self.n) > flat:
                uv = [(float(np.clip((seen[i][0] - self.o[0]) * drawing.K, .5, self.c.img.size[0] - .5)), float(np.clip((seen[i][1] - self.o[1]) * drawing.K, .5, self.c.img.size[1] - .5))) for i in x]
                self.m.f.append((tuple(i + k for i in x), self.c, uv))
            else:
                g = float(metal(nn))
                self.m.f.append((tuple(i + k for i in x), side, [((g + .4) / 1.7 * 96, 1.5 + 3 * (j // 2 % 2)) for j in range(len(x))]))

    def hoop(self, cx, cy, inner, outer, thick, seg, dips=(), dip=.17):
        """A ring, rounded over: inner and outer are (across, down). dips: places where its outer edge gives way to an eye."""
        a = np.linspace(0, 2 * PI, seg, endpoint=False) + PI / seg
        prof = [(0, -.5), (0, .5), (.28, 1), (.72, 1), (1, .5), (1, -.5), (.72, -1), (.28, -1)]
        (ax, ay), (bx, by) = inner, outer
        far = np.ones(seg)
        for x, y in dips:
            u = np.angle(np.exp(1j * (a - np.arctan2(y - cy, x - cx))))
            far -= dip * np.exp(-(u / .155) ** 4)

        def spot(t, d, r):
            return cx + np.cos(t) * (ax + (bx * d - ax) * r), cy + np.sin(t) * (ay + (by * d - ay) * r)
        v = [(*spot(t, d, r), z * thick) for t, d in zip(a, far) for r, z in prof]
        see = [(*spot(t, d, np.clip(r, .04, .95)), 0) for t, d in zip(a, far) for r, z in prof]
        n = len(prof)
        self.add(v, [(i * n + k, i * n + (k + 1) % n, ((i + 1) % seg) * n + (k + 1) % n, ((i + 1) % seg) * n + k) for i in range(seg) for k in range(n)], see)

    def rod(self, p, q, r, z, sides=8):
        p, q = np.array([*p, 0.0]), np.array([*q, 0.0])
        d = unit(q - p)
        s = np.array([-d[1], d[0], 0])
        a = np.linspace(0, 2 * PI, sides, endpoint=False) + PI / sides
        v = [c + s * np.cos(t) * r + np.array([0, 0, np.sin(t) * z]) for c in (p, q) for t in a]
        see = [c + s * np.cos(t) * r * .86 for c in (p, q) for t in a]
        self.add(v, grid(2, sides, True), see, orient=None if sides < 3 else 'volume')

    def turned(self, line, rows, sides=12, deep=1.0):
        """Turned on a lathe along line = (start, end) of the view: rows (how far along 0..1, half width)."""
        p, q = np.array([*line[0], 0.0]), np.array([*line[1], 0.0])
        s = unit(np.array([-(q - p)[1], (q - p)[0], 0]))
        a = np.linspace(0, 2 * PI, sides, endpoint=False)
        v = [p + (q - p) * t + s * np.cos(b) * r + np.array([0, 0, np.sin(b) * r / 10 * deep]) for t, r in rows for b in a]
        see = [p + (q - p) * t + s * np.cos(b) * r * (.52 if abs(np.cos(b)) > .95 else .84) for t, r in rows for b in a]
        n, k = len(rows), len(v)
        v += [p + (q - p) * rows[0][0], p + (q - p) * rows[-1][0]]
        see += v[-2:]
        self.add(v, grid(n, sides, True) + [(j, (j + 1) % sides, k) for j in range(sides)] + [((n - 1) * sides + j, (n - 1) * sides + (j + 1) % sides, k + 1) for j in range(sides)], see, flat=-1)

    def stud(self, base, tip, r, z):
        """A small faceted point on the rim."""
        b, t = np.array([*base, 0.0]), np.array([*tip, 0.0])
        d = unit(t - b)
        s = np.array([-d[1], d[0], 0]) * r
        m = b + (t - b) * .55
        v = [b - s * .55, b + s * .55, m + s, t, m - s, m + [0, 0, z], m - [0, 0, z]]
        self.add(v, [(i, (i + 1) % 5, 5) for i in range(5)] + [(i, (i + 1) % 5, 6) for i in range(5)])

    def stone(self, cx, cy, rx, ry, z):
        a = np.linspace(0, 2 * PI, 16, endpoint=False)
        for w in (1, -1):
            v = [(cx + np.cos(t) * rx * r, cy + np.sin(t) * ry * r, w * z * h) for r, h in ((1, .55), (.72, .9), (.35, 1.05)) for t in a] + [(cx, cy, w * z * 1.1)]
            self.add(v, grid(3, 16, True) + [(32 + j, 32 + (j + 1) % 16, 48) for j in range(16)], orient=None, flat=0)
            if normal(self.world(np.array([v[0], v[1], v[17]]))) @ self.n * w < 0:
                n = 48 + 16
                self.m.f[-n:] = [(f[::-1], c, uv[::-1]) for f, c, uv in self.m.f[-n:]]


def key():
    """Over her right shoulder to her left calf; the plate is the back view."""
    def shaft_x(y):
        return -9.0 + (y - 25.6) * .7145

    def world(v):
        x, y = (v[:, 0] - 1195.3) / 10, (702 - v[:, 1]) / 10
        turn = np.clip((33 - y) / 4, 0, 1)  # only the wheel is turned aside
        return np.stack([x, y, 8.55 - .166 * (y - 25.6) - .28 * (x - shaft_x(y)) * turn + v[:, 2]], -1)
    k = Cast('Chave', 'chave', 4, (1041, 124, 1340, 516), world)

    def at(x, y):  # places of the enlargement the wheel was measured in
        return 1040 + x / 4.6, 300 + y / 4.6
    cx, cy = at(300, 670)
    eyes = [at(*p) for p in ((270, 428), (75, 698), (337, 900), (532, 635))]
    k.hoop(cx, cy, (37.5, 39.5), (51.5, 54.5), .78, 56, eyes)
    k.hoop(cx, cy, (35.5, 37.5), (39, 41), .5, 40)
    for p in eyes:
        k.hoop(*p, (6.9, 7.1), (13.6, 13.8), .60, 18)
    for b, t in (((112, 535), (62, 482)), ((160, 862), (116, 912)), ((503, 812), (548, 852))):
        k.stud(at(*b), at(*t), 5.4, .5)
    for a, b in (((165, 565), (238, 620)), ((205, 822), (262, 735)), ((440, 765), (368, 712)), ((408, 545), (350, 610))):
        k.rod(at(*a), at(*b), 4.6, .42)
    k.hoop(cx, cy, (14, 14), (18.6, 18.6), .66, 24)
    k.stone(cx, cy, 14.6, 14.6, .55)

    # the shaft, from the wheel's rim to the ball at its tip
    p, q = np.array(at(440, 470)), np.array([1040 + 1318 / 4.6, 120 + 72 / 4.6])

    def bit(t, n):  # the bit's own measures: along the shaft, across it
        return 1040 + (.58 * t + .81 * n) / 4.6, 120 + (-.81 * t + .58 * n) / 4.6
    d = unit(np.array([.58, -.81]))
    whole = (q - p) @ d

    def along(x, y, top):
        return float((np.array([1040 + x / 4.6, top + y / 4.6]) - p) @ d / whole)
    rows = [(0, 11.5), (along(470, 440, 300), 11.8), (along(492, 408, 300), 10.6), (along(505, 385, 300), 11.6), (along(520, 365, 300), 11.6), (along(530, 350, 300), 9.6), (along(700, 130, 300), 9.4), (along(905, 668, 120), 9.6),
            (along(908, 655, 120), 11.2), (along(925, 628, 120), 11.2), (along(932, 618, 120), 9.8), (along(985, 545, 120), 10.4), (along(1000, 520, 120), 11.8), (along(1012, 503, 120), 11.6), (along(1018, 494, 120), 9.9),
            (along(1040, 462, 120), 10.6), (along(1245, 172, 120), 10.8), (along(1262, 146, 120), 11.6), (along(1275, 128, 120), 11.8), (along(1290, 106, 120), 9.5), (along(1300, 95, 120), 5.0), (along(1303, 92, 120), 4.6),
            (along(1309, 84, 120), 6.0), (along(1318, 72, 120), 6.4), (along(1327, 60, 120), 5.0), (along(1332, 53, 120), 1.5)]
    end = p + (q - p)
    k.turned((p, end), rows)
    for t0, t1, n0, n1 in ((214, 551, 1001, 1100), (516, 551, 785, 1001), (440, 516, 837, 966), (414, 440, 793, 966), (378, 414, 916, 966), (327, 378, 784, 966), (268, 327, 869, 966), (214, 268, 782, 966), (214, 288, 966, 1001)):
        v = [(*bit(t, n), z) for z in (-.36, .36) for t, n in ((t0, n0), (t1, n0), (t1, n1), (t0, n1))]
        see = [(*bit(np.clip(t, t0 + 4, t1 - 4), np.clip(n, n0 + 4, n1 - 4)), 0) for _ in (0, 1) for t, n in ((t0, n0), (t1, n0), (t1, n1), (t0, n1))]
        k.add(v, [(0, 1, 2, 3), (4, 5, 6, 7)] + [(i, (i + 1) % 4, 4 + (i + 1) % 4, 4 + i) for i in range(4)], see)


def wheel():
    """The little wheel at her left hip, as the second view shows it from the front."""
    t = np.radians(45)
    right, n = arr(-np.cos(t), 0, np.sin(t)), arr(-np.sin(t), 0, -np.cos(t))
    o = arr(-4.78, 29.95, -4.35)

    def world(v):
        return o + right * ((v[:, :1] - 425.8) / 9.4) + arr(0, -1, 0) * ((v[:, 1:2] - 404.2) / 10) + n * v[:, 2:3]
    k = Cast('Roda', 'roda', 1, (384, 362, 466, 446), world)
    cx, cy = 425.0, 404.3
    eyes = ((421.1, 374.6), (396.6, 405.3), (452.6, 402.0), (428.7, 432.2))
    k.hoop(cx, cy, (22.0, 21.8), (27.6, 27.9), .30, 48, eyes, .10)
    k.hoop(cx, cy, (21.4, 21.2), (23.6, 23.4), .20, 40)
    for x, y in eyes:
        k.hoop(x, y, (3.9, 3.6), (7.4, 7.1), .27, 16)
    for a in ((397.9, 383.4), (445.1, 378.1), (451.9, 424.9), (405.1, 429.1)):
        d = unit(np.array(a) - (cx, cy))
        o2 = np.array((cx, cy))
        far = np.linalg.norm(np.array(a) - o2)
        k.turned((o2 + d * 25, o2 + d * (far + 3.2)), [(0, 2.0), ((far - 28.0) / (far - 21.8), 1.9), ((far - 26.4) / (far - 21.8), 2.9), ((far - 23.6) / (far - 21.8), 2.7), (1, 1.0)], 8)
    for x, y, r in ((-87, -82, 2.1), (78, -92, 2.1), (93, 78, 2.1), (-72, 78, 2.1), (-9, -112, 1.0), (10, 108, 1.0)):
        d = unit(np.array([x, y], float))
        k.rod(np.array((cx, cy)) + d * 9.8, np.array((cx, cy)) + d * 22.2, r, .14, 6)
    k.hoop(cx, cy, (7.9, 7.9), (10.8, 10.8), .27, 20)
    k.stone(cx, cy, 8.3, 8.3, .25)


def halo():
    """A ring of thorns, leaning back over her head; its places are (right, up) in its own plane."""
    side, up = unit(arr(-1, 0, .16)), arr(0, .7071, -.7071)
    up = unit(up - side * (up @ side))
    n = np.cross(up, side)
    o = arr(0, 60.6, 4.0)
    m = Mesh('Aureola', 'halo')

    def at(x, y):  # as seen from the front: x to the right of the picture
        return o + side * x + up * y

    def branch(pts, rs, k=6):
        q = np.array([at(*p) for p in pts])
        solid('', '', tube(catmull(q, k) if len(q) > 2 else q, np.interp(np.linspace(0, 1, k if len(q) > 2 else 2), np.linspace(0, 1, len(rs)), rs), sides=6, up=n), ICE, mesh=m)
    a = np.linspace(0, 2 * PI, 40, endpoint=False)
    r = 3.72
    c = np.array([at(np.sin(t) * r, np.cos(t) * r) for t in a])
    out = unit(c - o)
    b = np.linspace(0, 2 * PI, 6, endpoint=False)
    wire = .26 + .03 * np.sin(a * 9)
    v = c[:, None] + (out[:, None] * np.cos(b)[None, :, None] + n * np.sin(b)[None, :, None]) * wire[:, None, None]
    solid('', '', (v.reshape(-1, 3), [(i * 6 + j, i * 6 + (j + 1) % 6, ((i + 1) % 40) * 6 + (j + 1) % 6, ((i + 1) % 40) * 6 + j) for i in range(40) for j in range(6)]), ICE, mesh=m)
    for s in (1, -1):
        for e in (1, -1):
            branch([(s * .38, e * 3.45), (s * .62, e * 4.15), (s * .55, e * 4.75), (s * .34, e * 5.15)], [.20, .19, .16, .06])  # the horns above and below
        branch([(s * 2.35, 2.65), (s * 2.95, 3.55)], [.20, .13])
        branch([(s * 2.98, 3.6), (s * 3.12, 3.8)], [.19, .06])
        branch([(s * 3.5, .30), (s * 4.55, .36)], [.17, .11])
        branch([(s * 4.5, .36), (s * 4.85, .40)], [.17, .08])
        branch([(s * 3.35, 1.15), (s * 2.75, 1.45), (s * 2.25, 1.35)], [.20, .15, .05])
        branch([(s * 3.05, -1.75), (s * 3.85, -2.45)], [.18, .12])
        branch([(s * 3.82, -2.42), (s * 4.12, -2.68)], [.17, .05])
        branch([(s * 2.05, -2.9), (s * 2.65, -3.85)], [.19, .06])


def stars():
    """Soft four-pointed lights: two crossed pictures each, the drawing's own."""
    n = 128
    x, y = np.abs(np.meshgrid((np.arange(n) + .5) / n * 34 - 17, (np.arange(n) + .5) / n * 34 - 17))
    long, wide = np.maximum(x, y), np.minimum(x, y)
    out = np.where(long < 13.2, 2.0 + 4.4 * np.exp(-(long / 4.6) ** 1.7), 2.0 * np.sqrt(np.clip(1 - ((long - 13.2) / 1.6) ** 2, 0, 1)))
    out[long > 14.8] = 0
    t = np.clip(1 - wide / np.maximum(out, 1e-6), 0, 1) * np.clip(1.25 - long / 15, 0, 1)
    ramp = np.array([(62, 176, 208), (84, 206, 236), (104, 224, 250), (150, 240, 255)], float)
    step = np.digitize(t, (.16, .42, .80))
    c = Chart(n, n)
    c.img = Image.fromarray(np.dstack([ramp[step], np.where(wide < out, 255, 0)]).astype(np.uint8), 'RGBA')
    CHARTS.append(c)
    for i, (p, s) in enumerate((((-6.7, 59.4, 3.0), 1.15), ((-6.05, 55.05, 5.0), 1.7), ((11.75, 48.05, 5.0), 1.7))):
        m = Mesh('Estrela %d' % (i + 1), 'estrelas')
        for e in (arr(1, 0, 0), arr(0, 0, 1)):
            v = [np.array(p) + e * s * sx + arr(0, s * sy, 0) for sx, sy in ((-1, 1), (1, 1), (1, -1), (-1, -1))]
            for f in ((0, 1, 2, 3), (3, 2, 1, 0)):
                o = m.add(v)
                uv = [(0, 0), (n, 0), (n, n), (0, n)]
                m.f.append((tuple(t + o for t in f), c, [uv[t] for t in f]))


def clothes(part=''):
    for f in (corset, jacket, sleeves, skirt, panels, legs, key, wheel, halo, stars):
        if not part or f.__name__ in part:
            f()


__all__ = ['GEM', 'LEG', 'clothes']
