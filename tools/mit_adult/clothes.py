"""What she wears in Marco's sheet, each piece shaped after the outlines measured in his views and drawn anew in clean lines (ink.py): blouse and
laced corset, short blue jacket with puffed sleeves, black skirt, the two long panels with their fringe, stockings, boots; the golden wheel, the great
key, the halo and the stars."""
import numpy as np
from PIL import Image

from cel import metal, ramp, sheet, solid
from gold import Gold
from figure import LEG, SIDES, SKIN, angles, around, leg, section, torso
from low import CHARTS, PI, Chart, Mesh, arr, catmull, gem, grid, lerp_rows, tube, unit

BLUE, DARK = '#AFCDF4', '#282634'
BLACK = ('#3A3949', '#2A2836', '#1C1A27', '#13111C')
ICE = ('#E9FAFF', '#B5E6FA', '#7FC4E8', '#5596C4')
WHITE = ('#FFFFFF', '#F1F4FD', '#CDD7EF', '#A9B8DC')
ARM_X, ARM_Z = 5.0, 1.3
H = lambda y: (702 - y) / 10  # noqa: E731  (a height from a place down the sheet)


def both(b, f):
    """Draws a thing on one side and mirrored on the other: f(where), where(view, places)."""
    for m in (False, True):
        f(lambda v, q, m=m: b.see(v, q, m))


def belt(b):
    """A black belt with a silver buckle."""
    y = 702 - 10 * b.y
    b.wash((y > 326.6) & (y < 335.6), '#2E2C3A')
    for q, h, c in ((327.2, .8, '#55536A'), (329.8, .5, '#3F3D4E'), (332.4, .5, '#3F3D4E'), (335.2, 1.1, '#121019')):
        b.wash(np.abs(y - q) < h / 2, c)
    for q in (-150, -120, -92, -64, 64, 92, 120, 150):
        b.dot(b.ay([(q, H(331.4))])[0], .11, '#9A97AE')
    r = b.see(0, [(144.2, 328.6), (155.8, 328.6), (155.8, 335), (144.2, 335), (144.2, 328.6)])
    for w, c in ((.30, '#121019'), (.17, '#F4F3FA')):
        for i in range(4):
            b.line(r[i:i + 2], w, c)
    b.line(r[2:4], .06, '#A8A6BC')
    b.line(b.see(0, [(150, 328.8), (150, 334)]), .10, '#D5D3E3')


def blouse(b):
    """The white blouse with its bow, the laced corset, the belt with a silver buckle."""
    y = 702 - 10 * b.y
    b.wash(1 - np.clip((y - 246) / 14, 0, 1), '#FDFAFC')
    b.c[..., :3] = np.where((y < 246)[..., None], [253, 250, 252], [246, 244, 251])
    neck = np.vstack([b.ay([(-180, H(221)), (-60, H(222))]), b.see(0, [(134, 223.5), (142, 225.6), (150, 226.3), (158, 225.6), (166, 223.5)]), b.ay([(60, H(222)), (180, H(221))])])
    white = b.c.copy()
    b.c[..., :3] = [253, 232, 222]
    keep = b.c.copy()
    keep[..., 3] = 0
    b.below(neck, '#000000')
    m = 1 - b.c[..., :1] / 253
    b.c[..., :3] = keep[..., :3] * (1 - m) + white[..., :3] * m
    b.line(b.see(0, [(127, 220), (134, 223.5), (142, 225.6), (150, 226.3), (158, 225.6), (166, 223.5), (173, 220)]), .07, '#D8C3CC')

    def cloth(q):
        b.line(q(0, [(113, 252), (119, 249.6), (126, 248.6), (133, 249.8), (138.6, 252.4)]), .17, '#D6D4E6', (.2, 1, 1, .5, .1))
        b.line(q(0, [(118, 239), (124, 235.4), (131, 232.6)]), .07, '#D9D5DF', (.2, 1, .3))
        b.line(q(0, [(121, 241.4), (127, 238), (133, 236)]), .05, '#E3DFE8', (.2, 1, .3))
        b.line(q(0, [(148.6, 262), (143, 256), (139, 255)]), .08, '#DDDAE9', (.3, 1, .1))
        b.shape(q(0, [(150, 244), (147.4, 252), (146.2, 262), (150, 270)]), '#F0EDF6')
    both(b, cloth)
    # ---- the corset: two cups, bones, a darker fold beneath
    edge = [(149.7, 285), (148, 279), (147, 272), (145.6, 268.2), (142, 265.4), (136, 262), (129.6, 259.2), (122.6, 257.2), (116.4, 258.4), (111.4, 261.6)]
    right, left = b.see(0, edge), b.see(0, edge, True)
    top = np.vstack([b.ay([(-180, H(262)), (-100, H(264.6))]), right[::-1], left, b.ay([(100, H(264.6)), (180, H(262))])])
    b.below(top, '#292736')

    def bones(q):
        b.shape(q(0, [(107, 279), (115, 280.6), (124, 280), (133, 280.6), (141, 283), (150.2, 289), (150.2, 294), (141, 292.6), (133, 294.8), (125, 296.6), (117, 298), (109, 299)]), '#1A1824')
        b.line(q(0, [(122.4, 257.6), (121.4, 268), (121.2, 280), (123.4, 289), (126.4, 297), (127.2, 312), (127, 327)]), .20, '#403E50', n=70)
        b.line(q(0, [(121.4, 258), (120.3, 268), (120, 280), (122.4, 290), (125.2, 297), (126, 312), (125.8, 327)]), .05, '#5B586C', n=70)
        b.line(q(0, [(113, 262), (117, 259.8), (122.6, 258.6), (130, 260.6), (136, 263.4), (142, 266.8)]), .05, '#4A4759', (.2, 1, 1, .3))
        b.shape(q(0, [(141.6, 292), (150.2, 293), (150.2, 327), (141.6, 327)]), '#1C1A27')
        b.line(q(0, [(141.6, 291), (141.6, 327)]), .06, '#3A3849')
        for o in (296.4, 305.6, 314.8):  # eyelets
            b.dot(q(0, [(142.7, o)])[0], .10, '#6B687C')
    both(b, bones)
    b.wash((y > 298) & (np.abs(b.a) > 62), '#211F2C')
    for t, c in ((286.6, '#B9B7C9'), (296.4, '#F4F2FA'), (305.6, '#F4F2FA'), (314.8, '#F4F2FA'), (323.2, '#F4F2FA')):
        for m in (False, True):
            b.line(b.see(0, [(142.8, t - 3), (150, t), (157.2, t + 3)], m), .17, '#14121C', n=16)
        for m in (False, True):
            b.line(b.see(0, [(142.8, t - 3), (150, t), (157.2, t + 3)], m), .105, c, n=16)
        b.dot(b.see(0, [(150, t)])[0], .11, c, .09)

    def bows(q):
        # the two little ones at the top of the lacing
        b.shape(q(0, [(148.2, 268), (142.6, 263.6), (137.2, 265.4), (138.4, 270.6), (142.8, 272.4)]), '#12101A')
        b.shape(q(0, [(147.2, 268.2), (142.4, 264.8), (138.2, 266.2), (139.2, 270), (142.6, 271.4)]), '#F6F4FB')
        b.shape(q(0, [(146.6, 270), (142, 271), (138.6, 276.6), (141.2, 276.2), (142.2, 278.4), (145.4, 273)]), '#F0EEF8')
        b.shape(q(0, [(146.8, 268.6), (142.6, 267), (141.6, 268.6), (143, 270)]), '#C9C6DA')
        # the black one at her neck, white between its edges
        b.shape(q(0, [(149.4, 235.6), (145.6, 230.8), (131.2, 234.6), (136.2, 243.4), (142.2, 241.8)]), '#262333')
        b.shape(q(0, [(145.4, 233.4), (144.4, 233), (134.8, 235.8), (138.2, 241.4), (142, 240)]), '#FBF9FD')
        b.shape(q(0, [(145, 234), (139, 236), (138.6, 241.2), (142, 240)]), '#E0DDEC')
        b.shape(q(0, [(149.6, 235), (146.2, 235.4), (143.2, 243), (139.8, 253.6), (141.6, 255.4), (143.4, 254.2), (145.8, 246)]), '#2B2838')
        b.line(q(0, [(147, 237.4), (144.6, 243.6), (141.8, 253)]), .05, '#5A566C', (.4, 1, .3))
    both(b, bows)
    c = b.see(0, [(150, 235.6)])[0]
    b.dot(c, .19, '#1B1926', .24)
    b.dot(c - (.05 * b.k, .07 * b.k), .07, '#5A566C', .09)
    belt(b)
    b.wash(y > 335.6, '#22202D')


def corset():
    solid('Colo', 'tronco', tube([(0, 47.9, .6), (0, 48.35, .6), (0, 48.6, .6), (0, 48.8, .6)], [2.5, 1.98, 1.56, 1.3], [1.6, 1.62, 1.45, 1.2], sides=14, up=(0, 0, -1)), ('#FDE8DE', '#FDE8DE', '#F6D3C9', '#E8BDB2'))
    ys = [48.65, 48.4, 48.0, 47.5, 46.9, 46.2, 45.4, 44.7, 44.0, 43.3, 42.6, 41.8, 41.0, 40.3, 39.4, 38.4, 37.4, 36.4, 35.4]
    sheet('Espartilho', 'tronco', torso(ys, angles(40)), None, DARK, density=44, shade=0, ink=blouse)


#          y   edge x  edge z  half  back
JACKET = [(48.3, 2.5, -1.05, 2.66, 2.38), (48.02, 2.8, -1.35, 3.7, 2.62), (47.66, 3.12, -1.70, 4.45, 2.88), (47.3, 3.3, -1.95, 4.98, 3.05), (46.9, 3.55, -2.15, 5.12, 3.2), (46.2, 3.85, -2.45, 5.12, 3.38), (45.4, 4.12, -2.7, 4.98, 3.5), (44.4, 4.32, -2.8, 4.82, 3.55),
          (43.2, 4.32, -2.8, 4.74, 3.55), (42.0, 4.15, -2.8, 4.68, 3.5), (40.6, 3.85, -2.75, 4.62, 3.42), (39.4, 3.6, -2.75, 4.6, 3.36), (38.4, 3.5, -2.75, 4.6, 3.32)]


def coat(b):
    """The jacket: a white and grey-blue border round its opening and its neck, a seam down the back, shade under the arms."""
    from ink import ground
    y = 702 - 10 * b.y
    b.c[..., :3] = ground(y, [(218, (182, 209, 246)), (262, (173, 203, 243)), (286, (156, 186, 235)), (312, (143, 173, 228))])
    side = lambda q, c, a=1.0, fade=None, soft=80: both(b, lambda at: b.shape(at(4, q), c, a, fade, soft))  # noqa: E731
    # under the arms, seen from behind and from the side
    side([(1154, 262), (1159, 270), (1163, 282), (1168, 292), (1176, 298), (1168, 298), (1164, 304), (1168, 322), (1140, 322), (1140, 270)], '#7898D2', soft=110)
    side([(1150, 248), (1156, 262), (1160, 248), (1161, 256), (1157, 268), (1151, 270)], '#86A5DB')
    side([(1176, 291), (1186, 294.6), (1195.6, 295), (1195.6, 299), (1184, 298.6)], '#86A5DB')
    side([(1160, 272), (1172, 281), (1184, 286), (1195.6, 288), (1195.6, 291), (1180, 289), (1168, 284)], '#93B4E6', .8)
    for m in (False, True):
        at = lambda q, m=m: b.see(2, q, m)  # noqa: E731
        b.shape(at([(655, 330), (653, 300), (655, 276), (660, 263), (666, 260), (672, 266), (680, 279), (690, 290), (697, 304), (700, 330)]), '#6F90CC', soft=90)
        b.shape(at([(674, 330), (673, 300), (674, 278), (680, 282), (690, 293), (696, 306), (698, 330)]), '#7F9FD8', soft=90)
        b.line(at([(671, 268), (671.6, 284), (673.4, 316)]), .06, '#5674B0', (.2, 1, 1))
        b.line(at([(664, 232), (663, 243), (661, 255)]), .07, '#7C96C9', (.2, 1, .3))
        b.line(at([(674, 240), (680, 236.6), (685, 235)]), .05, '#8BA6D8', (.1, 1, .1))
    for m in (False, True):  # pale over the shoulder, before the sleeve
        at = lambda q, m=m: b.see(0, q, m)  # noqa: E731
        b.shape(at([(97, 229), (101, 224), (112, 220), (120, 218), (117, 232), (112, 246), (108, 256), (106.4, 246), (104, 237)]), '#DCE8FA', soft=60)
        b.line(at([(112, 226), (109, 236), (107.6, 248)]), .06, '#A3B7DF', (.1, 1, .2))
    # the hem
    b.wash((y > 313) & (y < 314), '#6786C2')
    b.wash(y > 316.4, '#A9C4EF')
    b.line(b.see(4, [(1195.3, 224), (1195.3, 260), (1195.3, 317)]), .075, '#7087B8')
    b.line(b.see(4, [(1194.5, 231), (1194.5, 317)]), .035, '#C6DBF8')
    # the border: by how far a place is from the opening, round the corner at the neck
    p = b.p
    n = np.vstack([np.zeros((1, b.w)), np.cumsum(np.linalg.norm(np.diff(p, axis=0), axis=-1), 0)])  # measured on the cloth itself
    n = n / np.interp(p[..., 2], [-2.5, 0, 2.2, 3.2], [1, 1, 1.1, 1.3])
    f = np.hstack([np.zeros((b.h, 1)), np.cumsum(np.linalg.norm(np.diff(p, axis=1), axis=-1), 1)])
    f = np.minimum(f, f[:, -1:] - f) * np.interp(y, [222, 236, 262, 300, 318], [1, .92, 1.25, 1.35, 1.2])
    k = 1.4
    d = np.where((f < k) & (n < k), k - np.hypot(np.clip(k - f, 0, None), np.clip(k - n, 0, None)), np.minimum(f, n))
    e = .5 / b.k
    for a, z, c in ((.94, 1.01, '#7088BC'), (-1, .95, '#EDF3FD'), (.36, .66, '#A3B7DF'), (.33, .37, '#8399C8'), (.65, .69, '#8399C8'), (-1, .33, '#FBFCFF')):
        b.wash(np.clip((d - a) / e + .5, 0, 1) * np.clip((z - d) / e + .5, 0, 1), c)


def pleats(b):
    """The frill: gathered at the edge of the jacket, loose outside."""
    n = 9
    for i in range(n):
        v = (i + .5) / n
        b.shape(b.uv([(0, v - .012), (.55, v - .004), (1, v + .02), (1, v + .052), (.5, v + .018)]), '#D3DAF0')
        b.line(b.uv([(0, v - .012), (.5, v - .004), (.92, v + .018)]), .045, '#A9B6DA', (1, .8, .1))
    b.shape(b.uv([(0, 0), (.10, 0), (.10, 1), (0, 1)]), '#C3CDE8')
    b.shape(b.uv([(.94, 0), (1, 0), (1, 1), (.94, 1)]), '#FFFFFF')


def jacket():
    def row(y, off=0.0):
        xe, ze, h, b = lerp_rows(JACKET, [y])[0]
        h, b = h + off, b + off
        z = (ze + b) / 2 + .3
        side = catmull([(xe, y, ze - off), (max(h * .955, xe + .06), y, (ze + z) / 2 - .30), (h, y, z), (h * .90, y, z + (b - z) * .68), (h * .55, y, b * .96), (0, y, b)], 15)
        return np.vstack([side, side[-2::-1] * [-1, 1, 1]])
    ys = [r[0] for r in JACKET]
    p = np.array([row(y) for y in ys])
    sheet('Jaqueta', 'tronco', p, None, BLUE, closed=False, density=42, out=(0, 43, 0), shade=0, ink=coat)
    q = np.array([row(y, -.10) for y in ys])
    sheet('Jaqueta dentro', 'tronco', q, None, '#7C9FD4', closed=False, density=3, out=(0, 43, 0), inside=True, shade=0)
    # the white frill that stands out from its front edges
    for s in (1, -1):
        rows = []
        for y in np.linspace(47.2, 39.1, 28):
            e = row(y)[0]
            wide = np.interp(y, [39.1, 39.8, 43.5, 45.4, 46.4, 47.2], [.12, .44, .62, .52, .24, .05]) * (1 + .13 * np.sin(y * 7.5))
            rows.append([(s * (e[0] - .52 * wide * k ** 1.4 + .05), y, e[2] - wide * k) for k in (0, .35, .7, 1)])
        sheet('Babado', 'tronco', np.array(rows), None, '#F8F9FE', closed=False, density=40, out=(0, 43, 0), shade=.12, ink=pleats)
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


def worn(s):
    """Painters for the pieces of an arm. Angles go round it with + outward (0 its front), heights as it hangs."""
    LIT, SOFT, SHADE, DEEP = '#B3D0F5', '#A0C0EE', '#86A6DE', '#718FCB'

    def on(b, q):
        return b.ay([(-s * a, y) for a, y in q])

    def tint(b, stops):
        """Cel shade by the angle: (from, to, colour), with a soft step of a few degrees."""
        o = -s * b.a
        for a, z, c in stops:
            d = np.abs((o - (a + z) / 2 + 180) % 360 - 180)
            b.wash(np.clip(((z - a) / 2 - d) / 2.5 + .5, 0, 1), c)

    def upper(b):
        y = b.y
        b.wash(np.ones_like(y), LIT)
        tint(b, [(-165, -58, SOFT), (-140, -78, SHADE)])
        cuff, strap = (y < 43.7) & (y > 42.62), (y <= 42.66) & (y >= 41.56)
        b.shape(on(b, [(-150, 45.6), (-128, 44.6), (-96, 43.6), (-66, 44.8), (-74, 43.4), (-60, 42.6), (-160, 42.6)]), DEEP, .8, soft=60)
        for q, w in (([(-52, 45.9), (-34, 45.1), (-22, 44.5)], .075), ([(-34, 44.3), (-12, 44.0), (8, 43.5)], .06), ([(28, 45.4), (46, 44.9), (60, 44.2)], .055), ([(62, 46.2), (84, 45.8), (100, 45.2)], .05), ([(96, 44.4), (120, 44.0), (140, 43.4)], .06),
                     ([(150, 45.8), (170, 45.0), (188, 44.2)], .07), ([(6, 46.3), (18, 45.9), (26, 45.2)], .05)):
            b.line(on(b, q), w, '#7E99D0', (.1, 1, .7, .1))
        b.shape(on(b, [(-50, 45.8), (-32, 45.0), (-24, 44.4), (-40, 43.9), (-58, 44.6)]), '#9DBCEC')
        b.wash(np.clip((np.abs(y - 47.0) < .035).astype(float), 0, 1), '#7088BC')  # where it is set in
        b.wash(cuff & (y < 43.06), '#C9DEFA')
        b.wash(cuff & (np.abs(y - 43.08) < .03), '#7E99D0')
        b.wash(cuff & (y < 42.76), '#7F9AD0')
        # the strap and its slider
        b.wash(strap, '#2A2736')
        b.wash(strap & (np.abs(y - 42.1) < .27), '#3A3547')
        b.wash(strap & (np.abs(np.abs(y - 42.1) - .30) < .03), '#17151F')
        for a in (-20, 4):
            b.line(on(b, [(a, 42.60), (a, 41.64)]), .17, '#F2F4FC')
            b.line(on(b, [(a + 4, 42.60), (a + 4, 41.64)]), .05, '#9AA0BE')
        for h in (42.58, 41.66):
            b.line(on(b, [(-20, h), (4, h)]), .10, '#DDE1F1')
        # the puff
        puff = y < 41.56
        b.wash(puff, LIT)
        for k, a in enumerate(range(-180, 180, 40)):
            t = 6 * np.sin(k * 2.3)
            b.shape(on(b, [(a - 5, 41.5), (a + 5, 41.5), (a + 15 + t, 40.4), (a + 19 + t, 39.4), (a + 8 + t, 38.5), (a + 2 + t, 39.6)]), SOFT, soft=50)
            b.line(on(b, [(a, 41.5), (a + 7 + t / 2, 40.8), (a + 9 + t, 40.0)]), .07, '#7E99D0', (1, .7, .1))
        b.shape(on(b, [(-150, 41.4), (-126, 40.6), (-104, 41.2), (-84, 40.3), (-62, 41.0), (-52, 39.6), (-60, 38.4), (-158, 38.4)]), SHADE, .9)
        wave = 39.62 + .16 * np.sin(np.radians(b.a) * 5 + 1) + .10 * np.sin(np.radians(b.a) * 9)
        b.wash(np.clip((wave - y) * b.k + .5, 0, 1) * puff, '#7F9FD9', .9)

    def flare(b):
        b.wash(np.ones_like(b.y), '#CFE1FA')
        for i in range(14):
            u = i / 14
            b.shape(b.uv([(u, 0), (u + .012, 0), (u + .035, 1), (u - .002, 1)]), '#9DB9E8')
        b.wash(b.v > .72, '#FFFFFF')
        b.wash((b.v > .68) & (b.v < .73), '#8CA4D4')

    def lower(b):
        y = b.y
        b.wash(np.ones_like(y), '#BAD5F7')
        tint(b, [(-170, -34, '#9FBEEC'), (-160, -62, '#83A3DC'), (-140, -96, '#7492CE')])
        b.wash(y > 39.06, '#7F9FD9')
        b.wash((y > 38.42) & (y < 39.06), '#23212E')
        b.wash((y > 38.26) & (y < 38.44), '#E6EEFB')
        b.wash((y > 38.2) & (y < 38.28), '#8CA4D4')
        b.line(on(b, [(120, 38.0), (118, 36.6), (122, 35.2)]), .06, '#8AA6DA', (.3, 1, 1))
        b.line(on(b, [(40, 37.7), (52, 37.2), (58, 36.4)]), .05, '#93AFE2', (.1, 1, .1))
        # a star of frost
        c = on(b, [(18, 36.62)])[0]
        for i in range(6):
            d = np.array([np.cos(i * PI / 3 + .5), np.sin(i * PI / 3 + .5)])
            p = np.array([-d[1], d[0]])
            b.line([c, c + d * .52 * b.k], .13, '#F7FBFF', (1, .8, .3), n=12)
            for w in (1, -1):
                b.line([c + d * .28 * b.k, c + (d * .44 + p * w * .17) * b.k], .075, '#F7FBFF', n=8)
        b.dot(c, .13, '#FFFFFF')
        b.wash(y < 35.10, '#FFFFFF')
        b.wash((y < 35.10) & (-s * b.a < -40) & (-s * b.a > -165), '#D3DFF6')
        b.wash(np.abs(y - 35.12) < .03, '#7E99D0')

    def glove(b):
        y = b.y
        b.wash(np.ones_like(y), '#2C2A38')
        tint(b, [(-170, -40, '#23212D'), (-150, -80, '#1A1823')])
        b.line(on(b, [(74, 34.9), (72, 33.4), (76, 31.7)]), .06, '#403D50', (.4, 1, 1))
        if s > 0:
            return
        # two little cogs joined by a rod
        def cog(a, h, r):
            c = on(b, [(a, h)])[0]
            t = np.linspace(0, 2 * PI, 49)
            q = r * (1 + .17 * np.sign(np.sin(t * 6)))
            b.line(c + np.stack([np.cos(t) * q, np.sin(t) * q], -1) * b.k, .085, '#F1F1FA', n=130)
            b.circle(c, r * .42, .06, '#D9DAEA')
            b.dot(c, .055, '#F1F1FA')
            return c
        p, q = cog(26, 33.95, .40), cog(22, 32.80, .27)
        d = (q - p) / np.linalg.norm(q - p)
        b.line([p + d * .47 * b.k, q - d * .33 * b.k], .09, '#F1F1FA', n=6)

    def palm(b):
        y = b.y
        b.wash(np.ones_like(y), '#2D2B39')
        tint(b, [(-150, -30, '#211F2B')])
        for a in (68, 90, 112):  # the seams over the back of the hand
            b.line(on(b, [(90 + (a - 90) * .5, 31.2), (90 + (a - 90) * .9, 30.4), (a, 29.6)]), .05, '#4A475B', (.2, 1, 1))
        b.line(on(b, [(-120, 30.9), (-95, 30.5), (-62, 30.7)]), .05, '#131119', (.2, 1, .2))
        b.line(on(b, [(-118, 30.2), (-90, 29.95), (-60, 30.1)]), .05, '#131119', (.2, 1, .2))
        b.wash((y < 31.72) & (y > 31.62), '#3F3C4F')
    return dict(upper=upper, flare=flare, lower=lower, glove=glove, palm=palm)


def sleeves():
    for n, s in SIDES:
        g, h, x = 'braco_' + n, 'antebraco_' + n, s * ARM_X
        paint = worn(s)
        solid('Braco', g, tube([(x, 46, ARM_Z), (x, 42, ARM_Z), (x, 38.4, ARM_Z)], [.8, 1.0, 1.1], sides=10), ('#A0C0EE', '#86A6DE', '#7F9FD9', '#718FCB'))
        v = rounds(x, [(47.98, .02, -.80), (47.92, .34, -.80), (47.7, .92, -.52), (47.0, 1.16, -.20), (46.2, 1.30, -.03), (45.4, 1.42, 0), (44.5, 1.55, 0), (43.6, 1.70, 0), (43.05, 1.78, 0), (42.72, 1.74, 0), (42.62, 1.52, 0), (41.62, 1.50, 0),
                       (41.5, 1.68, 0), (41.1, 1.95, .03), (40.5, 2.06, .06), (39.9, 1.98, .05), (39.3, 1.72, .02), (38.9, 1.40, 0), (38.6, .85, 0)], 20, s)
        # gathered cloth is not round
        k = np.arange(20)
        c = arr(x, 0, ARM_Z)
        for i, d in ((5, .015), (6, .03), (7, .04), (8, .04), (13, .03), (14, .05), (15, .045)):
            v[i] = c * [1, 0, 1] + (v[i] - c) * (1 + d * np.where((k + i) % 2 == 0, 1, -1))[:, None] ** np.array([1, 0, 1])
        sheet('Manga', g, v, None, BLUE, density=42, shade=0, ink=paint['upper'])
        # the flare of points over the elbow
        m = 14
        rows = rounds(x, [(40.1, 1.80, .04), (39.6, 1.98, .06), (39.35, 2.18, .08)], m, s)
        q = np.arange(m)
        tip = np.where(q % 2 == 0, 1.08, .93)
        rows[-1] = c * [1, 0, 1] + (rows[-1] - c * [1, 0, 1]) * tip[:, None] ** np.array([1, 0, 1]) + np.where(q % 2 == 0, -.22, .10)[:, None] * [0, 1, 0]
        for side in (False, True):
            sheet('Manga barra', g, rows - (unit((rows - c) * [1, 0, 1]) * .05 if side else 0), None, '#CFE1FA' if not side else '#8AAEE2', density=36 if not side else 6, inside=side, shade=0, ink=None if side else paint['flare'])
        sheet('Manga justa', h, rounds(x, [(40.24, .02, 0), (40.1, .55, 0), (39.75, .96, 0), (39.3, 1.20, 0), (38.9, 1.30, 0), (38.24, 1.32, 0), (38.18, 1.36, 0), (37.3, 1.32, 0), (36.0, 1.26, 0), (35.1, 1.26, 0), (34.72, 1.30, 0)], 18, s), None, BLUE, density=42,
              shade=0, ink=paint['lower'])
        sheet('Luva cano', h, rounds(x, [(34.95, 1.12, 0), (34.0, 1.06, 0), (33.0, .95, 0), (32.3, .87, 0), (31.86, .85, 0)], 16, s), None, '#2C2A38', density=44, shade=0, ink=paint['glove'])
        solid('Manga boca', h, (np.vstack([rounds(x, [(34.72, 1.30, 0)], 18, s)[0], rounds(x, [(34.85, 1.05, 0)], 18, s)[0]]), [(i, (i + 1) % 18, 18 + (i + 1) % 18, 18 + i) for i in range(18)]), WHITE, None)
        hand(n, s, x, paint)


def skin_of(s, back, nail=None):
    """A finger's skin: rosier toward the palm, a crease at the joint; nail: how long the piece is, where it carries one."""
    def draw(b):
        o = -s * b.a
        b.wash(np.ones_like(o), '#FCE7DD')
        d = np.abs((o - back + 180) % 360 - 180)
        b.wash(np.clip((d - 112) / 4 + .5, 0, 1), '#F4CFC5')
        b.wash(np.clip((d - 150) / 4 + .5, 0, 1), '#EFC0B6', .6)
        top, long = b.heights[0], b.heights[0] - b.heights[-1]
        if nail:
            c = b.ay([(-s * back, top - long * .82)])[0]
            b.dot(c, .155, '#E3A79E', .235)
            b.dot(c, .13, '#FFE9E4', .21)
            b.dot(c - (0, .07 * b.k), .10, '#FFF8F5', .10)
        else:
            b.line(b.ay([(-s * (back - 45), top - long * .80), (-s * back, top - long * .81), (-s * (back + 45), top - long * .80)]), .035, '#E6B2A8', (.1, 1, .1))
    return draw


def digits(n, s, x):
    """The fingers, built hanging straight; round at every joint, so that they bend without a gap."""
    from build import FINGERS, GROUPS, THUMB
    k = angles(12)

    def rod(at, rows):
        return np.array([around(k, r * .96, r, r, at[0], at[2], at[1] + y, 1) for y, r in rows])
    for name, (one, two, r) in dict({q: (f[1], f[2], f[3]) for q, f in FINGERS.items()}, polegar=THUMB[1:]).items():
        g = '%s_%s' % (name, n)
        o, p = np.array(GROUPS[g][1]), np.array(GROUPS[g.replace('_', '_ponta_')][1])
        back = 90 if name != 'polegar' else 60
        sheet('Dedo', g, rod(o, [(r * .3, r * .02), (r * .2, r * .7), (-r * .2, r * .97), (-one * .5, r * .94), (-one, r * .97), (-one - r * .45, r * .84), (-one - r * .8, r * .5), (-one - r * .93, r * .02)]), None, SKIN[1], density=40, shade=0, ink=skin_of(s, back))
        sheet('Dedo ponta', g.replace('_', '_ponta_'), rod(p, [(r * .93, r * .02), (r * .8, r * .5), (r * .45, r * .84), (0, r * .965), (-two * .5, r * .93), (-two * .76, r * .84), (-two * .92, r * .58), (-two * .99, r * .26), (-two, r * .02)]), None, SKIN[1], density=48,
              shade=0, ink=skin_of(s, back, True))
        cut = .40 if name != 'polegar' else .52  # the glove ends over the first bone

        def finger(b):
            b.wash(np.ones_like(b.y), '#2D2B39')
            d = np.abs((-s * b.a - back + 180) % 360 - 180)
            b.wash(np.clip((d - 100) / 4 + .5, 0, 1), '#211F2B')
            b.wash(b.v > .84, '#46435A')
        sheet('Dedo luva', g, rod(o, [(r * 1.12, r * .02), (r * .98, r * .55), (r * .5, r * 1.02), (0, r * 1.17), (-one * cut, r * 1.14), (-one * cut - .02, r * .90)]), None, '#2D2B39', density=36, shade=0, ink=finger)


def hand(n, s, x, paint):
    """A half glove: the ball of the wrist, a palm with its thickness, the mount of the thumb, a blue stone on the back."""
    g, z, w = 'mao_' + n, ARM_Z, 31.9
    solid('Pulseira', 'antebraco_' + n, tube([(x, w + .12, z), (x, w + .10, z), (x, w - .04, z), (x, w - .06, z)], [.76, .94, .94, .76], sides=20), ('#F6E3A6', '#D9BC72', '#A98A4C', '#7B6233'), light=metal)
    a = angles(20)
    rows = [(.56, .02, .02, 0), (.50, .32, .30, 0), (.32, .62, .58, 0), (.02, .82, .74, 0), (-.35, .82, .64, .01), (-.85, .92, .57, .03), (-1.45, 1.00, .52, .02), (-1.95, 1.00, .47, .01), (-2.25, .93, .42, 0), (-2.42, .78, .33, 0), (-2.50, .45, .18, 0), (-2.51, .02, .02, 0)]
    v = np.array([around(a, hx, hz, hz, x, z - mid, w + y, .84) for y, hz, hx, mid in rows])
    v[:, :, 0] -= s * (np.exp(-((v[:, :, 1] - (w - 1.5)) / .7) ** 2) * .06)  # a little hollow
    sheet('Luva', g, v, None, '#2D2B39', density=44, shade=0, ink=paint['palm'])
    from build import GROUPS
    o = np.array(GROUPS['polegar_' + n][1])
    solid('Luva polegar', g, tube([(x - s * .10, w - .38, z - .30), (x - s * .12, w - .62, z - .50), o + [0, .06, .02], o + [0, -.10, -.09], o + [0, -.18, -.15]], [.20, .40, .39, .32, .05], sides=10, up=(1, 0, 0)), ('#302E3C', '#2D2B39', '#24222E', '#1D1B26'))
    digits(n, s, x)
    solid('Luva pedra', g, gem((x + s * .56, w - 1.12, z), (s, .04, 0), .29, .34, 8), ('#E4F6FE', '#9AD3EE', '#5FA6D2', '#3E7CAB'))
    solid('Luva pedra', g, tube([(x + s * .50, w - 1.12, z), (x + s * .59, w - 1.12, z)], [.38, .35], sides=12, up=(0, 1, 0)), ('#F6E3A6', '#D9BC72', '#A98A4C', '#7B6233'), light=metal)


# ------------------------------------------------------------------ skirt and panels

#        y    half  front  back
SKIRT = [(37.4, 3.95, -4.55, 2.6), (36.6, 4.15, -4.72, 2.65), (35.6, 4.42, -4.88, 2.75), (34.4, 4.75, -5.05, 2.95), (33.0, 5.1, -5.22, 3.25), (31.0, 5.6, -5.5, 3.7), (29.0, 6.05, -5.76, 4.1), (27.0, 6.5, -6.05, 4.5),
         (25.9, 6.80, -6.22, 4.75), (24.6, 7.05, -6.42, 4.95), (23.6, 7.25, -6.6, 5.1), (22.4, 7.45, -6.8, 5.25)]


def pleated(b):
    """The black skirt: twelve pleats, a white line, a white frill; pearls and a pale strap hang from the belt."""
    from ink import ground
    y = 702 - 10 * b.y
    b.c[..., :3] = ground(y, [(330, (42, 40, 53)), (400, (38, 36, 48)), (458, (43, 41, 54))])
    ay = lambda q: b.ay([(a, H(v)) for a, v in q])  # noqa: E731
    for k in range(12):
        a = -165 + 30 * k
        b.shape(ay([(a + .4, 366), (a + 1.4, 372), (a + 5.4, 462), (a - 4.6, 462), (a - .6, 380)]), '#17151F')
        b.line(ay([(a + 1.4, 376), (a + 3.4, 420), (a + 5.6, 461)]), .06, '#45425A', (.1, .7, 1))
        b.shape(ay([(a + 13, 392), (a + 16, 461), (a + 9, 461)]), '#2F2C3C')
        # the white line, a small step at each pleat, darker cloth under it
        p, q = a + 4.6, a + 25.6
        b.shape(ay([(p, 447.4), (q, 446.2), (q, 460), (p, 460)]), '#201E2A')
        b.line(ay([(p, 444.6), (q, 443.2)]), .30, '#F5F4FB', n=6)
        b.line(ay([(p, 446.3), (q, 444.9)]), .05, '#A9A7C2', n=6)
        b.line(ay([(q - .2, 446.6), (p + 30.2 - .2, 446.0)]), .26, '#C4C4DC', n=6)
    # the frill
    m = y > 459.6
    b.wash(m, '#F9F9FE')
    for i in range(48):
        a = -180 + 7.5 * i + 1.1 * np.sin(i * 2.1)
        t = 1.2 * np.sin(i * 1.3)
        b.shape(ay([(a, 460), (a + 1.9, 460), (a + 3.0 + t, 480), (a - .3 + t, 480)]), '#CDD2EA', soft=0)
        b.line(ay([(a + 1.9, 460), (a + 3.0 + t, 479)]), .045, '#A5ABCF', (1, .6, .1), n=8)
    b.wash(np.abs(y - 460) < .7, '#8F93B8')
    b.wash((y > 460.6) & (y < 462.4), '#D9DCEF')
    a = np.linspace(-180, 180, 48 * 8 + 1)
    b.below(ay(np.stack([a, 476.6 - 2.3 * np.abs(np.sin(np.radians(a * 24)))], -1)))


def hung(b):
    """What hangs over the front of the skirt."""
    belt(b)
    pale, line = '#B9B9D6', '#7D7C9C'
    for q in ([(105, 341), (127, 351), (150, 361), (166, 368), (182, 375)], [(196, 344), (180, 349), (165, 355), (150, 361.4)]):
        b.line(b.see(0, q), .36, line)
        b.line(b.see(0, q), .27, pale)
        b.line(b.see(0, q) - (0, .06 * b.k), .07, '#E6E6F4')
    for q in ([(145.6, 336.6), (140, 345), (134, 356), (133, 358)], [(154.4, 336.6), (159, 344), (163.4, 355), (164.4, 357)]):
        b.beads(b.see(0, q), .235, .115, '#D9DAEA', '#FFFFFF')
    b.beads(b.see(0, [(103, 357), (109, 364), (117, 372), (123, 376.6), (131, 372), (139, 366.4), (147, 363.6)]), .33, .175, '#DDDEEE', '#FFFFFF')
    b.beads(b.see(0, [(196, 366), (186, 373), (177, 376.4), (168, 372), (160, 366.4), (152.4, 363.4)]), .33, .175, '#DDDEEE', '#FFFFFF')
    c = b.see(0, [(150, 361.6)])[0]
    b.dot(c, .30, '#6F6E8E')
    b.dot(c, .235, '#E9E9F6')
    b.dot(c, .13, '#59B9DC')
    b.dot(c - (.04 * b.k, .05 * b.k), .05, '#D8F6FF')


def skirt():
    a = angles(72)

    def cloth(off=0.0, rows=SKIRT):
        v = []
        for y, x, f, b in rows:
            deep = .045 * np.clip((35.5 - y) / 12, 0, 1)
            w = np.cos(a * 12) * deep + deep * .6
            v.append(section(a, x + off, f - off, b + off, y) * (1 + w)[:, None] ** np.array([1, 0, 1]))
        return np.array(v)

    def within(b):
        pleated(b)
        b.c[..., :3] *= [.62, .62, .72]
    sheet('Saia', 'saia', cloth(), None, DARK, density=42, shade=0, ink=lambda b: (pleated(b), hung(b)))
    sheet('Saia dentro', 'saia', cloth(-.10), None, '#16141E', density=20, inside=True, shade=0, ink=within)
    # fitted shorts beneath
    sheet('Short', 'quadril', torso([36.8, 35, 33, 31.5, 30.0], angles(16), -.25), None, '#201E2A', density=3)
    solid('Short fundo', 'quadril', tube([(0, 30.9, 2.4), (0, 29.7, 1.4), (0, 29.5, 0), (0, 29.8, -1.6), (0, 30.8, -2.9)], [2.3, 2.1, 2.0, 2.0, 2.0], .9, sides=6, up=(0, 1, 0)), BLACK)


def cloak(t, k):
    """A place on her right panel: t from its front edge (0) to the slit behind (1), k from the waist down to the end of the fringe."""
    t, k = np.broadcast_arrays(np.asarray(t, float), np.asarray(k, float))
    n = 60
    top = catmull([(4.12, 36.9, -1.2), (4.30, 36.9, .5), (3.52, 36.9, 2.3), (1.9, 36.9, 2.88), (.10, 36.9, 3.02)], n)
    end = catmull([(10.35, 3.6, -1.0), (13.75, 4.3, 1.3), (14.0, 5.9, 4.6), (11.6, 7.5, 8.3), (7.4, 8.9, 10.8), (2.85, 9.5, 11.7)], n)

    def on(c):
        return np.stack([np.interp(t, np.linspace(0, 1, n), c[:, i]) for i in range(3)], -1)
    a, b = on(top), on(end)
    belly = k + .7 * np.clip(k, 0, 1) ** 1.5 * (1 - k)  # it swells below the hips
    v = np.stack([a[..., 0] + (b - a)[..., 0] * (belly * (1 - t) + k * t), a[..., 1] + (b - a)[..., 1] * k, a[..., 2] + (b - a)[..., 2] * np.clip(k, 0, None) ** 1.08], -1)
    w = unit(np.stack([v[..., 0], 0 * k, v[..., 2] - .5], -1))
    return v + w * (.20 * k ** 2 * np.sin(t * PI * 9 + .4))[..., None]


def hanging(ts, ks, tassels, tone=(1, 1, 1), folds=(), waist=(), ends=((.826, .838, .866, .897, .921, .957), (.852, .864, .893, .926, .950, .974))):
    """Painter of a long blue cloth: folds that open downward, a white line, a white fringe with its slits. Places: (across, down) 0..1."""
    def paint(b):
        from ink import ground
        at = lambda q: np.stack([np.interp([t for t, _ in q], ts, b.us) * b.w, np.interp([k for _, k in q], ks, b.vs) * b.h], -1)  # noqa: E731
        t, k = np.interp(b.u, b.us, ts), np.interp(b.v, b.vs, ks)
        b.c[..., :3] = ground(k, [(0, (139, 174, 224)), (.35, (129, 165, 219)), (.86, (119, 155, 212))])
        for c, top, w, lean in folds:
            x = lambda q, side: c + lean * (q - top) + side * w * ((q - top) / (1 - top)) ** 1.15 / 2  # noqa: E731,B023
            qs = np.linspace(top, .95, 9)
            b.shape(at([(x(q, -1), q) for q in qs] + [(x(q, 1), q) for q in qs[::-1]]), '#5F83C3')
            b.line(at([(x(q, -1) - .010 - .012 * q, q) for q in np.linspace(top + .08, .95, 9)]), .10, '#6C90CE', (.1, .8, 1))
        for c, long, w in waist:  # gathered at the belt
            b.shape(at([(c - w * .5, 0), (c + w * .5, 0), (c + w * .35 + long * .02, long * .45), (c + long * .05, long)]), '#6489C9')
            b.line(at([(c + w * .9, 0), (c + w * .9 + long * .04, long * .7)]), .06, '#7094D2', (1, .7, .1))
        l0, l1, f0, h0, h1, s0 = [np.interp(t, [0, 1], [p, q]) for p, q in zip(*ends)]
        soft = lambda x: np.clip(x * b.h / b.k * 9 + .5, 0, 1)  # noqa: E731
        b.wash(soft(k - l1), '#6386C6', .75)
        b.wash(soft(k - l0) * soft(l1 - k), '#F3F6FF')
        b.wash(soft(k - f0), '#E9ECFA')
        u = t * tassels
        near = np.abs(u - np.round(u))
        fr = k > f0
        b.wash(fr & (u % 1 > .62) & (u % 1 < .90), '#CBD2EE')
        b.wash(fr & (k > s0 - .006) & (k < s0), '#A9B3DC')
        b.wash(fr & (k < f0 + .006), '#A9B8E2')
        hole = (near < .17) & (((k > h0) & (k < h1)) | (k > s0))
        b.c[..., 3] = np.where(hole, 0, b.c[..., 3])
        b.c[..., :3] *= tone
    return paint


FOLDS = ((.10, .60, .050, .02), (.20, .66, .075, .03), (.36, .44, .090, .04), (.47, .74, .030, .02), (.57, .50, .085, .03), (.68, .70, .028, .02), (.78, .46, .080, .02), (.88, .72, .030, .01), (.95, .62, .045, .01))
WAIST = ((.14, .16, .030), (.30, .25, .034), (.43, .14, .026), (.56, .27, .040), (.68, .19, .034), (.80, .24, .040), (.91, .13, .030))


def panels():
    """From the hips to the slit at the middle of the back, lowest at their front corners; a white fringe with open slits."""
    t = np.linspace(0, 1, 31)
    ks = np.concatenate([np.linspace(0, .86, 11), [.93, 1]])
    for n, s in SIDES:
        out = cloak(t[None], ks[:, None]) * [s, 1, 1]
        sheet('Painel ' + n, 'painel_' + n, out, None, '#7FA3DA', closed=False, density=40, out=(0, 20, 0), shade=0, ink=hanging(t, ks, 40, folds=FOLDS, waist=WAIST))
        low = out - unit((out - arr(0, 0, .5)) * [1, 0, 1]) * .08
        up = low + (np.interp(t, [0, .12, .45, 1], [0, 0, 1.5, 2.5])[None] * ks[:, None] ** 2)[..., None] * [0, 1, 0]  # seen from the front its far hem hangs higher
        sheet('Painel dentro ' + n, 'painel_' + n, up, None, '#6E95CD', closed=False, density=30, out=(0, 20, 0), inside=True, shade=0, ink=hanging(t, ks, 40, (.84, .87, .93), FOLDS[:9:2]))
        # the dark strap that crosses its top
        p = cloak(np.linspace(0, 1, 16), np.linspace(.110, .060, 16)) * [s, 1, 1]
        solid('Correia', 'painel_' + n, tube(p + unit((p - arr(0, 0, .5)) * [1, 0, 1]) * .05, .08, .19, sides=6, up=(0, 1, 0)), BLACK)
    # from the front the cloth closes between her legs; from behind the slit stays open
    ks = np.linspace(.35, 1, 8)
    v = []
    for k in ks:
        p = cloak(1.0, k)
        v.append([(x * p[0] * 1.04, p[1] + 2.5 * k ** 2, p[2] + .03) for x in np.linspace(-1, 1, 5)])
    e = (.852, .864, .893, .926, .950, .974)
    sheet('Painel meio', 'saia', np.array(v), None, '#6E95CD', closed=False, density=36, out=(0, 20, 40), shade=0, ink=hanging(np.linspace(0, 1, 5), ks, 7, (.80, .84, .92), ((.5, .5, .10, 0),), ends=(e, e)))


# ------------------------------------------------------------------ legs

def knee(rows, start, way):
    """Closes the end of a leg piece with half a ball round the joint."""
    end = rows[-1] if way < 0 else rows[0]
    c = (end.max(0) + end.min(0)) / 2
    caps = [c + (end - c) * f + [0, y - end[0, 1], 0] for y, f in start]
    return np.vstack([rows, caps]) if way < 0 else np.vstack([caps[::-1], rows])


def dressed(s):
    """Painters for a leg: skin, the band of the stocking (two and a lace on her left leg), the laced boot."""
    def side(b, stops):
        for a, z, c, k in stops:  # + outward
            d = np.abs((-s * b.a - (a + z) / 2 + 180) % 360 - 180)
            b.wash(np.clip(((z - a) / 2 - d) / 3 + .5, 0, 1), c, k)

    def thigh(b):
        y = 702 - 10 * b.y
        b.wash(np.ones_like(y), '#FCE7DC')
        side(b, [(-150, -48, '#F5CFC3', 1)])
        b.wash(np.clip((y - 468) / 1.5, 0, 1) * np.clip((478.5 - y) / 1.5, 0, 1), '#F0C4B9', .55)  # in the shade of the frill
        top = 489 if s > 0 else 497
        for a, z in ((489, 499),) if s > 0 else ((480, 489), (497, 506)):
            b.wash((y > a - 1.4) & (y <= a), '#FFF6F0')
        sock = y > top
        b.wash(sock, '#4B4249')
        d = np.abs(b.a)
        b.wash(sock & (d > 44), '#3E363F')
        b.wash(sock & (d > 72), '#332C36')
        b.wash(sock & (np.abs(np.abs(b.a) - 180) < 60), '#443B43')
        b.shape(b.ay([(-46, H(528)), (-24, H(531)), (0, H(531.6)), (24, H(531)), (46, H(528)), (30, H(536)), (8, H(540.5)), (-8, H(540.5)), (-30, H(536))]), '#393139')
        b.line(b.ay([(-22, H(534.6)), (0, H(537)), (22, H(534.6))]), .06, '#5B5059', (.1, 1, .1))
        for a, z in ((489, 499),) if s > 0 else ((480, 489), (497, 506)):
            m = (y > a) & (y < z)
            b.wash(m, '#262431')
            b.wash(m & (y < a + 1.1), '#3F3C4E')
            b.wash(m & (y > z - 1.3), '#15131C')
        if s > 0:
            return
        q = lambda pts: b.see(0, pts)  # noqa: E731
        c = '#F8F7FC'
        b.shape(q([(173, 479), (179.6, 486.6), (173, 495), (166.4, 486.6)]), c)  # the lace between the two bands
        b.shape(q([(173, 482), (177, 486.6), (173, 491.4), (169, 486.6)]), '#262431')
        b.shape(q([(173, 484), (175.2, 486.6), (173, 489.2), (170.8, 486.6)]), c)
        for m in (-1, 1):
            b.line(q([(173 + m * 6.4, 480.6), (173 + m * 4, 483.4)]), .10, c)
            b.line(q([(173 + m * 6.4, 492.4), (173 + m * 3.4, 489.4)]), .10, c)
            b.line(q([(173 - m * 4.4, 492.6), (173 + m * 3.6, 501.6)]), .12, c)
            b.line(q([(173 - m * 3.6, 501.6), (173 + m * 3.2, 508)]), .12, c)
            b.shape(q([(173, 505.6), (173 + m * 2.6, 507), (173 + m * 5, 516.4), (173 + m * 2.2, 514.6), (173, 516.2)]), c)
        b.shape(q([(173, 494), (176, 497.4), (173, 501), (170, 497.4)]), c)
        b.dot(q([(173, 506.4)])[0], .15, '#8ED3EC')

    def boot(b):
        y = 702 - 10 * b.y
        b.wash(np.ones_like(y), '#2E2C39')
        side(b, [(-160, -58, '#23212D', 1), (-140, -88, '#1B1923', 1)])
        d = np.abs(b.a)
        dip = np.interp(d, [0, 26, 27, 180], [5, 5, 0, 0])
        b.wash(y < 566.6 + dip, '#4B4249')
        b.wash((y < 566.6 + dip) & (d > 44), '#3E363F')
        b.wash((y < 566.6 + dip) & (d > 72), '#332C36')
        b.wash((y < 566.6 + dip) & (d > 120), '#443B43')
        for a, z, c in ((566.6, 576, '#1C1A25'), (576, 584.4, '#3D3A49'), (584.4, 592, '#1C1A25')):
            b.wash((y >= a + dip) & (y < z + dip * .8), c)
        b.wash(np.abs(y - 576 - dip) < .5, '#5A566A')
        q = lambda pts: b.ay([(a, H(v)) for a, v in pts])  # noqa: E731
        b.shape(q([(-17, 584), (17, 584), (17, 640), (-17, 640)]), '#16141D')
        for m in (-1, 1):  # the eyelet strips, the laces crossed between them
            b.shape(q([(m * 16, 583), (m * 36, 583), (m * 36, 634), (m * 28, 643), (m * 16, 641)]), '#3B3948')
            b.line(q([(m * 36.6, 584), (m * 36.6, 634), (m * 28, 643.6)]), .05, '#191720')
            b.line(q([(m * 16, 584), (m * 16, 641)]), .05, '#5A576B')
        for i, v in enumerate((588, 597, 606, 615, 624, 633)):
            for m in (-1, 1):
                b.dot(q([(m * 24, v)])[0], .115, '#8A879C')
                b.dot(q([(m * 24, v)])[0], .055, '#100E16')
                if v < 633:
                    b.line(q([(m * 23, v), (-m * 23, v + 9)]), .15, '#0F0D15', n=6)
                    b.line(q([(m * 23, v), (-m * 23, v + 9)]), .09, '#77748A', n=6)
        for m in (-1, 1):
            b.line(q([(0, 588), (m * 12, 584.4), (m * 17, 588), (m * 8, 590.4), (0, 588)]), .09, '#8E8BA2')
            b.line(q([(0, 588), (m * 7, 594), (m * 9, 599)]), .08, '#8E8BA2')
        b.wash(np.abs(y - 649.6) < .4, '#17151E')
        b.line(q([(180, 594), (180, 648)]), .05, '#17151E')
        b.wash(y > 655, '#24222E')

    def shoe(b):
        p = b.p
        x, y, z = np.abs(p[..., 0] - s * 2.27), p[..., 1], p[..., 2]
        b.wash(np.ones_like(y), '#262430')
        e = lambda v: np.clip(v * b.k * .7 + .5, 0, 1)  # noqa: E731
        b.wash(e(.92 - x), '#3A3846')
        b.wash(e(z + 1.55), '#2B2936')
        b.wash(e(-z - 3.75) * e(1.02 - x), '#444250')
        b.wash(e(.05 - np.abs(z + 3.72)) * (y > 1.4), '#13111A')
        b.wash(e(.52 - np.abs(z + 2.45)) * e(1.22 - x), '#17151E')  # the strap under the bars
        low = y - np.interp(z, [-.9, .2], [.72, 1.15])
        b.wash(e(.03 - np.abs(low - .42)), '#4A4759')
        b.wash(e(.20 - low), '#15131B')
        b.wash(e(.04 - np.abs(z - .55)) * (y > 1.62) * (y < 4.6), '#16141D')
    return thigh, boot, shoe


def legs():
    for n, s in SIDES:
        g, h, f = 'coxa_' + n, 'canela_' + n, 'pe_' + n
        a = angles(24)
        thigh, boot, shoe = dressed(s)
        sheet('Perna', g, knee(leg([31, 29, 27, 25, 23.6, 22.5, 21.6, 20.6, 19.4, 18.4, 17.4, 17.0], a, s), ((16.3, .92), (15.85, .74), (15.6, .42), (15.52, .03)), -1), None, SKIN[1], density=42, shade=0, ink=thigh)
        sheet('Bota', h, knee(leg([17.8, 17.2, 16.2, 15.2, 14.2, 13.4, 12.4, 11.2, 9.8, 8.4, 7.0, 5.8, 4.4], a, s, -.02), ((18.5, .92), (18.95, .74), (19.2, .42), (19.28, .03)), 1), None, '#2E2C39', density=42, shade=0, ink=boot)
        sheet('Short perna', g, leg([31.2, 29.5, 28, 26.6, 25.6, 25.45], a, s, .07), None, '#23212E', density=8, shade=0, ink=lambda b: b.wash(b.v > .86, '#3A3748'))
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
        sheet('Sapato', f, v, None, '#2F2D39', density=42, shade=0, ink=shoe)
        for z in (-2.20, -2.70):
            y1 = float(np.interp(-z, [2.3, 3.2], [4.05, 3.45])) + (.09 if z > -2.3 else .05)
            solid('Fivela', f, tube([(x - .80, y1 - .02, z), (x - .70, y1, z), (x + .70, y1, z), (x + .80, y1 - .02, z)], [.09, .14, .14, .09], sides=6, up=(0, 1, 0)), ('#FFFFFF', '#E3E4F0', '#A9AAC4', '#77789A'), light=metal)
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


# ------------------------------------------------------------------ gold

RIM = lambda a, b, z: [(a, .30 * z, .30), (a, .62 * z, .62), (a + (b - a) * .10, .80 * z, .97), (a + (b - a) * .22, .74 * z, .80), (a + (b - a) * .26, .58 * z, .16), (a + (b - a) * .32, .58 * z, .16),  # noqa: E731
                       (a + (b - a) * .38, .84 * z, .56), (a + (b - a) * .54, z, .76), (a + (b - a) * .72, .98 * z, .60), (a + (b - a) * .88, .78 * z, .44), (b, .42 * z, .26)]
EYE = lambda a, b, z: [(a, .40 * z, .18), (a, .80 * z, .30), (a + (b - a) * .16, z, .90), (a + (b - a) * .45, z, .70), (a + (b - a) * .80, .80 * z, .50), (b, .40 * z, .28)]  # noqa: E731


def key():
    """Over her right shoulder to her left calf: one stiff piece, its flat side a little turned from her back."""
    out = unit(arr(.28, -.034, 1))
    c = arr(1105.2, 445.7)
    o = arr((c[0] - 1195.3) / 10, (702 - c[1]) / 10, 8.72)
    k = Gold('Chave', 'chave', o, arr(1, 0, 0), out, 1.03)
    tip = arr(1326.5, 135.6)
    e = arr(tip[0] - c[0], c[1] - tip[1]) / 10 / [k.x[0], 1]
    d, whole = unit(e), float(np.linalg.norm(e)) / k.k
    s = arr(d[1], -d[0])  # to the right of it
    way = np.arctan2(d[1], d[0])

    r0, r1 = 3.95, 5.35
    eyes = [way + PI * .25 + i * PI / 2 for i in range(4)]
    k.hoop(0, 0, RIM(r0 - .30, r1, .62), 72, [(a, .19, .86) for a in eyes])
    for a in eyes:
        k.hoop(np.cos(a) * 5.22, np.sin(a) * 5.22, EYE(.66, 1.36, .50), 28)
    for i in (1, 2, 3):
        k.horn(0, 0, way + i * PI / 2, 4.9, 6.45, .36, .66, .34, .46)
    for i in range(4):
        a = way + i * PI / 2
        q = arr(np.cos(a), np.sin(a))
        k.lathe(q * 1.5, q * 3.85, [(0, .56, -.12), (.10, .50, 0), (.86, .47, 0), (1, .62, -.14)], 12, flat=.8)
    k.hoop(0, 0, EYE(1.36, 1.90, .60), 36)
    k.stone(0, 0, 1.44, .50)

    # the shaft from the rim to the ball at its end, with its collars
    rows = [(4.95, 1.18, -.10), (5.30, 1.20, 0), (5.36, 1.06, -.30), (5.52, 1.06, -.30), (5.58, 1.22, .06), (6.35, 1.20, 0), (6.45, 1.06, -.34), (6.62, 1.05, -.34), (6.70, 1.16, .05), (7.40, 1.14, 0), (7.48, .99, -.30), (7.60, .98, -.24), (7.66, 1.03, .06), (7.95, 1.02, 0), (8.05, .93, -.10),
            (12, .95, 0), (18.5, .97, 0), (22.6, .97, 0), (22.66, .98, -.28), (22.76, 1.13, .10), (23.10, 1.13, 0), (23.18, 1.00, -.28), (24.6, 1.04, 0), (25.35, 1.08, 0), (25.42, 1.20, .06), (25.80, 1.20, 0), (25.88, 1.03, -.34), (26.06, 1.03, -.34),
            (26.14, 1.07, .03), (30, 1.08, 0), (34.2, 1.08, 0), (34.28, 1.00, -.36), (34.44, 1.00, -.36), (34.52, 1.17, .06), (34.95, 1.16, 0), (35.35, 1.02, 0), (35.68, .74, 0), (35.84, .46, -.22), (35.98, .44, -.20), (36.12, .56, 0), (36.45, .68, .05), (36.80, .62, .05), (37.05, .38, .05), (37.14, .03, 0)]
    f = whole / 36.45
    k.lathe(d * 0, d * whole, [(t * f / whole, r, g) for t, r, g in rows], 20)
    k.thread(d * 23.25 * f, d * 25.32 * f, 1.05, .075, .85, .4)
    k.thread(d * 23.25 * f, d * 25.32 * f, 1.05, .075, -.85, 3.4)

    # the bit: its own measures are along the shaft (from its lower edge) and away from it
    base = 26.30 * f
    boxes = [(0, 1.0, .6, 10.35), (1.0, 3.45, .6, 6.95), (2.55, 3.45, 2.95, 9.35), (3.45, 4.35, .6, 5.35), (4.35, 5.05, .6, 8.05), (5.05, 6.55, .6, 5.35), (6.55, 7.45, .6, 6.75)]
    hole = (1.55, 6.45, 2.75, 3.55)
    cut = []
    for a, b, p, q in boxes:  # round the slot
        if b <= hole[0] or a >= hole[1]:
            cut.append((a, b, p, q))
            continue
        a1, b1 = max(a, hole[0]), min(b, hole[1])
        cut += [z for z in ((a, a1, p, q), (b1, b, p, q), (a1, b1, p, min(q, hole[2])), (a1, b1, max(p, hole[3]), q)) if z[1] > z[0] + 1e-6 and z[3] > z[2] + 1e-6]

    def draw(g, at, m):
        line = lambda pts, w, c: g.line([at(p) for p in pts], fill=c, width=max(int(w * m), 1))  # noqa: E731
        for a, b, p, q in boxes:
            g.rectangle([*at((a, p)), *at((b, q))], fill='#D19A32')
        g.rectangle([*at((-1, 5.6)), *at((9, 11))], fill='#CB922D')
        full = lambda x, y: any(a < x < b and p < y < q for a, b, p, q in cut)  # noqa: E731
        h = .05  # bright along its lower edges, dark along the upper ones
        for x in np.arange(-.2, 7.8, h):
            for y in np.arange(.4, 10.6, h):
                if not full(x, y):
                    continue
                c = '#FFE08C' if not full(x - .15, y) else '#F3C65A' if not full(x, y + .13) else '#8F5E18' if not full(x + .13, y) else '#A9721F' if not full(x, y - .13) else None
                if c:
                    g.rectangle([*at((x - h / 2, y - h / 2)), *at((x + h / 2, y + h / 2))], fill=c)
        line([(.16, 1.42), (7.3, 1.42)], .09, '#F6CE66')
        line([(.16, 1.60), (7.3, 1.60)], .06, '#9A691C')
        line([(.16, 1.78), (7.3, 1.78)], .07, '#F6CE66')
        line([(5.7, 1.0), (5.7, 2.62)], .08, '#F6CE66')
        line([(5.62, 3.7), (5.62, 5.25)], .08, '#F6CE66')
        for p in ((.5, 9.9), (.5, 8.9)):
            x, y = at(p)
            g.ellipse([x - .09 * m, y - .09 * m, x + .09 * m, y + .09 * m], fill='#8F5E18')
    k.plate(cut, lambda t, n: d * (base + t) - s * n, .34, draw, (-.1, .5, 7.6, 10.5), 26)


def wheel():
    """The little wheel at her left hip, turned halfway to her side."""
    t = np.radians(45)
    k = Gold('Roda', 'roda', arr(-4.72, 29.95, -4.42), arr(-np.cos(t), 0, np.sin(t)), arr(-np.sin(t), 0, -np.cos(t)))
    eyes = [np.radians(q) for q in (97, 7, -83, 187)]
    k.hoop(0, 0, RIM(2.02, 2.80, .27), 60, [(a, .19, .42) for a in eyes], .08)
    for a in eyes:
        k.hoop(np.cos(a) * 2.84, np.sin(a) * 2.84, EYE(.36, .74, .25), 22)
    for a in eyes:
        a += PI / 4
        d = arr(np.cos(a), np.sin(a))
        k.lathe(d * 2.6, d * 3.62, [(0, .17, -.1), (.30, .17, -.1), (.36, .28, 0), (.60, .30, .05), (.66, .19, -.15), (.72, .19, -.1), (.80, .25, .05), (.94, .20, .05), (1, .03, 0)], 10)
        k.lathe(d * .95, d * 2.12, [(0, .25, -.1), (.12, .21, 0), (.85, .20, 0), (1, .27, -.1)], 8, flat=.8)
    for a in (eyes[0], eyes[2]):
        d = arr(np.cos(a), np.sin(a))
        k.lathe(d * .95, d * 2.12, [(0, .09, 0), (1, .09, 0)], 6, bright=.1)
    k.hoop(0, 0, EYE(.76, 1.09, .27), 28)
    k.stone(0, 0, .81, .24)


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
