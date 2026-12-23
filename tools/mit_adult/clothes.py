"""What she wears in Marco's sheet: laced corset over a white blouse, short blue jacket with puffed sleeves, black pleated skirt, the
two long blue panels with their fringe, stockings and garter, laced boots; the golden wheel, the great key, the halo and the stars."""
import os

import numpy as np
from PIL import Image

from cel import metal, sheet, solid
from figure import BAND, BLACK, SIDES, SKIN, SOCK, angle_of, angles, arms_skin, around, body_at, leg, torso
from low import CHARTS, PI, Chart, Mesh, arr, catmull, gem, grid, lerp_rows, normal, ring, tube, unit

HERE = os.path.dirname(os.path.abspath(__file__))
BLUE = ('#C4DEFB', '#A3C6F2', '#7FA6DC', '#6187C2')
COAT, COAT_IN = '#84ABDF', '#6E95CD'
WHITE = ('#FFFFFF', '#F6F7FD', '#D5D9EC', '#B3B9D6')
DARK, LINE, SILVER = '#2A2836', '#565466', '#C9CDE0'
STEEL = ('#FFFFFF', '#DDE1EF', '#A9AFC8', '#7C829E')
GEM = ('#B4F6FF', '#34C6E8', '#1290BE', '#0C6C9C')
GOLD = ('#FFE79A', '#EDBB4E', '#C48A2C', '#7E5318')
ARM_X = 5.05
SHADE = (.92, .95, .99)
CUT = (.76, .84, .95)


def corset():
    # the blouse above it, a ribbon bow painted on
    def blouse(p):
        def u(px, py):
            x, y = body_at(px, py)
            return p.u(angle_of(x, y, .06)), p.v(y)
        for q in ([(300, 185), (345, 176)], [(585, 175), (605, 190)], [(330, 250), (400, 236)], [(500, 240), (570, 250)]):
            p.line([u(*z) for z in q], .07, '#D9DDEE')
        for q in ([(450, 182), (430, 158), (360, 178), (392, 214), (450, 182)], [(450, 182), (474, 158), (542, 180), (510, 214), (450, 182)]):
            p.line([u(*z) for z in q], .21, '#262331')
        p.line([u(*z) for z in ((446, 184), (420, 225), (408, 272))], .20, '#262331')
        p.line([u(*z) for z in ((454, 184), (478, 225), (490, 272))], .20, '#262331')
        p.dot(*u(450, 183), .17, '#262331')
    sheet('Blusa', 'tronco', torso([47.05, 46.4, 45.6, 44.75, 44.1, 43.3], angles(32), .04), blouse, WHITE[1], density=24)
    a = angles(32)
    ys = [44.75, 44.1, 43.3, 42.4, 41.4, 40.4, 39.3, 38.2, 37.2, 36.6]
    v = torso(ys, a, .16)

    def paint(p):
        def u(px, py):
            x, y = body_at(px, py)
            return p.u(angle_of(x, y, .16)), p.v(y)
        for s in (1, -1):
            q = [(445 - s * 130, 292), (445 - s * 142, 380), (445 - s * 118, 480), (445 - s * 112, 640)]
            p.line([u(*z) for z in q], .09, LINE)
            for t in (1.25, 1.75, 2.4):
                p.line([(s * t / (2 * PI) + .5, 0), (s * (t - .1) / (2 * PI) + .5, 1)], .06, '#3B394A')
            # the round's own shadow
            p.line([u(*z) for z in ((445 - s * 50, 462), (445 - s * 120, 478), (445 - s * 185, 452))], .16, '#1C1A27')
        p.poly([u(*z) for z in ((418, 400), (472, 400), (466, 640), (424, 640))], '#1D1B28')
        for y in (438, 480, 526, 576, 618):  # the lacing
            p.line([u(416, y - 13), u(474, y + 13)], .11, '#F4F5FB')
            p.line([u(416, y + 13), u(474, y - 13)], .11, '#F4F5FB')
            p.dot(*u(445, y), .10, '#FFFFFF')
        # the white point of the blouse between two small bows
        p.poly([u(*z) for z in ((396, 292), (492, 292), (470, 350), (447, 420), (424, 350))], '#ECEEF8')
        p.poly([u(*z) for z in ((436, 300), (456, 300), (447, 410))], '#CDD2E6')
        for s in (1, -1):
            c = 445 - s * 30
            p.poly([u(*z) for z in ((c, 352), (c - 26, 332), (c - 24, 374))], '#FFFFFF')
            p.poly([u(*z) for z in ((c, 352), (c + 26, 332), (c + 24, 374))], '#FFFFFF')
            p.line([u(c, 354), u(c - s * 4, 386)], .10, '#FFFFFF')
            p.dot(*u(c, 353), .10, '#2A2836')
        # its heart-shaped upper edge
        top = [(-PI, 44.2), (-1.5, 44.3), (-1.05, 44.2), (-.72, 44.55), (-.42, 44.5), (-.12, 43.9), (0, 43.55), (.12, 43.9), (.42, 44.5), (.72, 44.55), (1.05, 44.2), (1.5, 44.3), (PI, 44.2)]
        z = [(p.u(q), p.v(y)) for q, y in top]
        p.poly([(0, -.1)] + z + [(1, -.1)], None)
    sheet('Espartilho', 'tronco', v, paint, DARK, density=24)
    # the ruffle along that edge
    a = np.linspace(-1.12, 1.12, 47)
    top = np.interp(a, [-1.35, -1.05, -.72, -.42, -.12, 0, .12, .42, .72, 1.05, 1.35], [44.35, 44.3, 44.65, 44.6, 44.0, 43.6, 44.0, 44.6, 44.65, 44.3, 44.35])
    rows = []
    for h, off in ((.62, .16), (.25, .30), (-.22, .30)):
        rows.append(np.array([torso([y + h], np.array([q]), off + .09 * (k % 2) * (h < .5))[0, 0] for k, (q, y) in enumerate(zip(a, top))]))
    sheet('Babado colo', 'tronco', rows, lambda p: (p.scallops(.35, 1, 22, WHITE[1], '#C9CEE4', holes=False), p.rect(0, 0, 1, .5, WHITE[1]), p.rect(0, .46, 1, .52, '#C9CEE4')), WHITE[1], closed=False, density=22, out=(0, 44, 0), clear=True)

    # the belt and its buckle
    def belt(p):
        for y in (.0, .30, .62, .90):
            p.rect(0, y, 1, y + .07, '#4C4A5C')
    sheet('Cinto', 'tronco', torso([37.75, 37.2, 36.6], angles(28), .30), belt, '#333243', density=22)
    z = torso([37.15], np.array([0.0]), .34)[0, 0]
    solid('Fivela', 'tronco', ring(z + arr(0, 0, -.06), (0, 0, -1), .62, .11, 4, 4, tall=1.0), STEEL, smooth=False)
    solid('Fivela pino', 'tronco', tube([z + arr(-.3, 0, -.08), z + arr(.3, 0, -.08)], .07, sides=4), STEEL)


def over(x, y, off):
    """A place on the front of her skirt."""
    r = lerp_rows(SKIRT, [y])[0]
    s = np.clip(x / (r[0] + off), -1, 1)
    return arr(x, y, -(r[1] + off) * np.sqrt(max(1 - s * s, 0)) ** .9)


SKIRT = [(37.0, 3.85, 2.75, 2.75), (35.6, 4.55, 3.2, 3.2), (33.5, 5.35, 3.8, 3.9), (30.5, 6.15, 4.45, 4.55), (27.5, 6.8, 5.0, 5.05), (24.3, 7.35, 5.45, 5.5)]


def skirt():
    pleats = 15
    a = angles(pleats * 4)
    wave = np.tile([0, 1, 1, -1], pleats)

    def cloth(rows, deep, off=0.0):
        v = []
        for y, x, f, b in rows:
            h = np.clip((37 - y) / 12.7, 0, 1.15)
            v.append(around(a, x + off, f + off, b + off, y=y, square=.96) * (1 + deep * h * wave)[:, None] ** np.array([1, 0, 1]))
        return np.array(v)

    def paint(p):
        for k in range(pleats):
            q = -PI + (k + .72) * 2 * PI / pleats
            p.poly([(p.u(q), .1), (p.u(q + .02), .1), (p.u(q + .15), 1), (p.u(q - .02), 1)], '#1D1B28')
            p.line([(p.u(q - .10), .2), (p.u(q - .12), 1)], .05, '#363444')
        p.band(26.15, 25.75, '#F3F4FB')
        for k in range(pleats):
            q = -PI + (k + .5) * 2 * PI / pleats
            if k % 2 == 0:
                for dy in (.42, -.42):
                    p.rect(p.u(q - .035), p.v(25.95 + dy + .16), p.u(q + .035), p.v(25.95 + dy - .16), '#F3F4FB')
                p.rect(p.u(q - .018), p.v(26.05), p.u(q + .018), p.v(25.85), DARK)
    sheet('Saia', 'saia', cloth(SKIRT, .035), paint, DARK, density=16)
    sheet('Saia dentro', 'saia', cloth(SKIRT[2:], .035, -.12), None, '#16141E', density=2, inside=True, shade=0)
    low = [(24.7, 7.2, 5.32, 5.38), (23.8, 7.42, 5.52, 5.58), (22.75, 7.6, 5.7, 5.75)]

    def frill(p):
        for k in range(pleats * 2):
            u0 = (k + .1) / (pleats * 2)
            p.poly([(u0, .12), (u0 + .010, .12), (u0 + .013, 1), (u0 - .002, 1)], '#CBD0E4' if k % 2 else '#DDE0EF')
        p.rect(0, .12, 1, .18, '#C3C9E0')
        p.scallops(.90, 1.02, pleats * 2, '#F6F7FD', holes=False)
    sheet('Saia babado', 'saia', cloth(low, .055), frill, '#F6F7FD', density=16)
    sheet('Saia babado dentro', 'saia', cloth(low, .055, -.1), None, '#C2C7DD', density=2, inside=True, shade=0)
    # fitted shorts beneath
    sheet('Short', 'quadril', torso([37, 35, 33, 31, 30.0], angles(16), -.05), None, '#201E2A', density=3)
    solid('Short fundo', 'quadril', tube([(0, 30.9, 2.4), (0, 29.7, 1.4), (0, 29.5, 0), (0, 29.8, -1.2), (0, 30.8, -2.2)], [2.3, 2.1, 2.0, 2.0, 2.0], .9, sides=6, up=(0, 1, 0)), BLACK)
    # the corset's skirt: a dark basque in two points, trimmed with white beads
    a2 = np.linspace(-1.75, 1.75, 41)
    low_edge = np.interp(np.abs(a2), [0, .12, .58, 1.1, 1.75], [33.9, 33.9, 32.45, 34.3, 35.2])
    rows = [[around(np.array([q]), *(lerp_rows(SKIRT, [37 + (e - 37) * h])[0] + .20), y=37 + (e - 37) * h, square=.96)[0] for q, e in zip(a2, low_edge)] for h in np.linspace(0, 1, 6)]

    def basque(p):
        for s in (1, -1):
            for t in (.26, .52, .80):
                p.line([(.5 + s * t * .28, 0), (.5 + s * t * .31, 1)], .07, LINE if t == .52 else '#3B394A')
    sheet('Aba espartilho', 'saia', np.array(rows), basque, DARK, closed=False, density=18, out=(0, 35, 0))
    edge = np.array(rows[-1])
    d = np.concatenate([[0], np.cumsum(np.linalg.norm(np.diff(edge, axis=0), axis=1))])
    beads = Mesh('Contas', 'saia')
    for t in np.arange(.1, d[-1], .34):
        c = np.array([np.interp(t, d, edge[:, j]) for j in range(3)])
        solid('', '', gem(c + [0, 0, -.05], unit(c * [1, 0, 1]), .17, .8, 5), WHITE, mesh=beads)
    # silver chains: two from the buckle, two bands crossed over the hips

    def chain(name, pts, r, flat=None, off=.42):
        q = catmull([over(9 - px / 50, 50.2 - py / 50, off) for px, py in pts], 12)
        if flat:
            solid(name, 'saia', tube(q, flat, .07, sides=4, up=unit(q * [1, 0, 1])), STEEL)
        else:
            m = Mesh(name, 'saia')
            e = np.concatenate([[0], np.cumsum(np.linalg.norm(np.diff(q, axis=0), axis=1))])
            for t in np.arange(0, e[-1], r * 1.8):
                c = np.array([np.interp(t, e, q[:, j]) for j in range(3)])
                solid('', '', gem(c, unit(c * [1, 0, 1]), r, .8, 4), STEEL, mesh=m)
    chain('Corrente D', [(430, 690), (405, 720), (385, 760), (378, 795)], .13)
    chain('Corrente E', [(468, 690), (492, 725), (510, 760), (520, 800)], .13)
    chain('Faixa D', [(222, 700), (330, 752), (450, 815), (600, 880)], 0, .17, .46)
    chain('Faixa E', [(668, 712), (560, 755), (480, 795), (425, 828)], 0, .15, .44)
    q = np.array([around(np.array([t]), *(lerp_rows(SKIRT, [36.0])[0] + .7), y=36.0 + .5 * np.sin(t * 2), square=.96)[0] for t in np.linspace(1.5, 4.8, 16)])
    solid('Corrente costas', 'saia', tube(q, .13, .08, sides=4, up=unit(q * [1, 0, 1])), STEEL)


def panels():
    """The two long panels: from the hips to the middle of the back, longest in front, a white fringe with open slits."""
    cols, rows = 23, 9
    t = np.linspace(0, 1, cols)
    for n, s in SIDES:
        top = catmull([(4.35, 36.9, -.5), (4.15, 36.9, 1.1), (2.6, 36.9, 2.75), (.35, 36.9, 3.35)], cols)
        end = catmull([(10.7, 3.9, -.9), (13.4, 5.0, 2.6), (12.6, 6.8, 7.4), (7.4, 8.6, 11.6), (1.3, 9.4, 12.9)], cols)
        out = []
        h = np.concatenate([np.linspace(0, .88, rows - 1), [1]])
        for k in h:
            v = top + (end - top) * k
            v[:, [0, 2]] = top[:, [0, 2]] + (end - top)[:, [0, 2]] * (k ** .93)
            w = unit(np.stack([v[:, 0], 0 * v[:, 0], v[:, 2] + .5], -1))
            v += w * (.36 * k ** 2 * np.sin(t * PI * 7 + .4))[:, None]
            out.append(v * [s, 1, 1])
        out = np.array(out)
        turn = 1 if s > 0 else 1

        def cloth(p, inner=False):
            for u, v0, w in ((.10, .52, .020), (.27, .30, .034), (.43, .60, .022), (.58, .38, .036), (.74, .55, .024), (.90, .34, .030)):  # folds
                p.poly([(u, v0), (u + w, .885), (u - w, .885)], '#7298D0' if not inner else '#6189C6')
                p.line([(u + w * .5, v0 + .05), (u + w * 1.5, .84)], .06, '#96BAEA' if not inner else '#86ABDF')
            p.rect(0, .845, 1, .885, '#6A91CB')
            p.rect(0, .835, 1, .846, '#F3F6FF')
            fringe(p)

        def fringe(p):
            p.rect(0, .885, 1, 1.01, '#E6E9F6')
            p.rect(0, .885, 1, .892, '#C5CCE2')
            k = 27
            for i in range(k):
                u = (i + .5) / k
                p.rect(u - .0045, .915, u + .0045, .938, None)
                p.rect(u - .0075, .960, u + .0075, 1.02, None)
                p.line([(u - .5 / k, .9), (u - .5 / k, .99)], .04, '#CDD3E8')
        sheet('Painel ' + n, 'saia', out, cloth, COAT, closed=False, density=13, out=(0, 20, 0))
        sheet('Painel dentro ' + n, 'saia', out - unit((out - arr(0, 0, .5)) * [1, 0, 1]) * .10, lambda p: cloth(p, True), COAT_IN, closed=False, density=13, out=(0, 20, 0), inside=True, shade=0)


def jacket():
    a0 = lambda y: np.interp(y, [38.0, 40, 42, 44, 45.6, 47.0, 48.2], [.88, .98, 1.10, 1.08, .90, .66, .62])  # noqa: E731
    ys = np.array([48.15, 47.6, 46.9, 46.0, 45.0, 43.8, 42.4, 41.0, 39.6, 38.3])
    turn = np.linspace(0, 1, 31)
    rows = []
    for y in ys:
        q = a0(y) + (2 * PI - 2 * a0(y)) * turn
        x, f, b = lerp_rows(TORSO_J, [y])[0]
        rows.append(around(q, x, f, b, y=y))
    rows = np.array(rows)

    def paint(p):
        def at(s, y):
            return s, p.v(y)
        # lace over the shoulders in front, the round collar behind
        for e in (0, 1):
            w = lambda t: t if e == 0 else 1 - t  # noqa: E731
            p.poly([(w(0), 0), (w(.20), 0), (w(.215), p.v(47.2)), (w(.12), p.v(46.2)), (w(.07), p.v(46.0)), (w(0), p.v(46.3))], '#EDF1FB')
            for k in range(6):
                p.dot(w(.05 + .026 * k), p.v(47.5 - .12 * k), .16, '#BFD0EE')
                p.dot(w(.04 + .024 * k), p.v(47.0 - .10 * k), .12, '#D2DEF3')
            p.line([(w(.20), 0), (w(.215), p.v(47.2)), (w(.12), p.v(46.2))], .08, '#7FA3D8')
            p.rect(w(0), 0, w(.022), 1, '#8FB4E8')
            p.line([(w(.024), 0), (w(.024), 1)], .06, '#6F96D0')
        p.rect(.26, 0, .74, .055, '#DCE8FA')
        p.rect(.26, .055, .74, .066, '#7196CE')
        p.line([(.5, .07), (.5, 1)], .06, '#7FA5DB')
        for s in (-1, 1):
            p.line([(.5 + s * .16, .30), (.5 + s * .13, .55), (.5 + s * .17, .75)], .06, '#86ABE0')
        p.rect(0, .965, 1, .98, '#7FA5DB')
    sheet('Jaqueta', 'tronco', rows, paint, BLUE[1], closed=False, density=18, out=(0, 43, 0), tint=SHADE)
    sheet('Jaqueta dentro', 'tronco', rows[1:] - unit(rows[1:] * [1, 0, 1]) * .12, None, '#7C9FD4', closed=False, density=2, out=(0, 43, 0), inside=True, shade=0)
    # a white frill down each front edge
    for e in (0, -1):
        s = 1 if e else -1
        line = np.vstack([catmull(rows[2:, e], 26)])
        w = np.where(np.arange(26) % 2 == 0, .62, .42)[:, None]
        inner = line + unit(np.array([[-np.sign(line[0, 0]), 0, -.55]])) * w
        lay = np.stack([line + [0, 0, .02], (line + inner) / 2 + [0, 0, -.12], inner], 1)
        for side in (False, True):
            sheet('Babado jaqueta', 'tronco', lay, lambda p: p.rect(.45, 0, .55, 1, '#D3D9EC'), WHITE[1], closed=False, density=8, out=(0, 43, 9), inside=side, shade=0)
        del s


TORSO_J = [(48.15, 2.75, 1.75, 2.2), (47.6, 4.1, 2.1, 2.65), (46.9, 4.85, 2.4, 2.95), (46.0, 5.05, 2.9, 3.15), (45.0, 4.95, 3.4, 3.25), (43.8, 4.75, 3.9, 3.3), (42.4, 4.7, 4.0, 3.3), (41.0, 4.7, 3.7, 3.3), (39.6, 4.75, 3.4, 3.35),
           (38.3, 4.85, 3.2, 3.45)]


# ------------------------------------------------------------------ arms

def round_rows(x, rows, n, s=1):
    a = angles(n)
    return np.array([around(a, r, r, r, x + s * c, 0, y, 1) for y, r, c in rows])


def sleeves():
    for n, s in SIDES:
        g, h, x = 'braco_' + n, 'antebraco_' + n, s * ARM_X
        arms_skin(n, s, x, g, h, BLUE)
        # first puff, the strap with its buckle, second puff with a pointed white hem

        def puff(p):
            for y, q0, q1 in ((45.9, -1.3, .1), (45.3, .5, 1.9), (44.9, -2.6, -1.2), (44.5, -.7, .6), (44.0, 1.2, 2.6), (43.9, -1.9, -.9)):
                p.line([(p.u(q0), p.v(y)), (p.u(q0 * .6 + q1 * .4), p.v(y - .10)), (p.u(q1), p.v(y + .16))], .06, '#83A8DC')
        v = round_rows(x, [(47.2, .3, -1.25), (46.95, .8, -.85), (46.3, 1.26, -.36), (45.3, 1.58, -.06), (44.1, 1.70, 0), (43.0, 1.56, 0)], 10, s)
        sheet('Manga', g, v, puff, BLUE[1], density=16, tint=CUT, flat=True)

        def strap(p):
            p.rect(0, 0, 1, .10, '#4A4860')
            p.rect(0, .90, 1, 1, '#4A4860')
        v = round_rows(x, [(43.35, 1.68, 0), (42.8, 1.62, 0), (42.25, 1.68, 0)], 12, s)
        sheet('Manga tira', g, v, strap, '#262433', density=16)
        z = arr(x - s * .35, 42.8, -1.64)  # its buckle on the inner side
        solid('Manga fivela', g, ring(z, (-s * .2, 0, -1), .50, .08, 4, 4, tall=1.15), STEEL, smooth=False)
        # the lower puff: a gathered barrel of facets

        def second(p):
            for k in range(9):
                q = -PI + (k + .5) * 2 * PI / 9
                p.poly([(p.u(q - .10), p.v(42.3)), (p.u(q + .10), p.v(42.3)), (p.u(q + .02), p.v(41.3))], '#84A9DD')
                p.poly([(p.u(q + .10), p.v(38.9)), (p.u(q + .44), p.v(38.9)), (p.u(q + .22), p.v(40.2))], '#84A9DD')
            p.line([(0, p.v(40.5)), (.3, p.v(40.75)), (.55, p.v(40.4)), (.8, p.v(40.7)), (1, p.v(40.5))], .06, '#8DB2E4')
        rows = round_rows(x, [(42.45, 1.46, 0), (41.7, 1.84, .04), (40.7, 2.0, .08), (39.7, 1.84, .05), (39.0, 1.42, 0)], 9, s)
        rows[1:4, ::2, 1] += np.array([.16, -.14, .18])[:, None]
        sheet('Manga 2', g, rows, second, BLUE[1], density=16, tint=CUT, flat=True)
        # a flare of points, and the dark tie under it
        k = 12
        rows = round_rows(x, [(39.35, 1.40, 0), (38.95, 1.72, .04), (38.6, 1.95, .08)], k, s)
        c = np.array([x, 0, 0])
        far = np.where(np.arange(k) % 3 == 0, 1.32, np.where(np.arange(k) % 3 == 1, 1.0, .94))[:, None]
        rows[-1] = c + (rows[-1] - c) * [1, 0, 1] * far + [0, 1, 0] * rows[-1] + np.where(np.arange(k) % 3 == 0, .55, -.15)[:, None] * [0, 1, 0]
        for side in (False, True):
            sheet('Manga barra', g, rows, lambda p: p.rect(0, .84, 1, 1, '#EEF3FD'), '#B2CFF6' if not side else '#86AAE0', density=16, inside=side, shade=0 if side else .1, tint=CUT, flat=True)
        sheet('Manga laco', g, round_rows(x, [(38.75, 1.42, 0), (38.45, 1.47, 0), (38.05, 1.40, 0)], 12, s), lambda p: (p.rect(0, 0, 1, .14, '#5A5872'), p.rect(0, .86, 1, 1, '#5A5872')), '#262433', density=16, shade=0)

        # the close sleeve below, cut in long panels, white at its end; a pale star on her right one
        def close(p):
            for k in range(8):
                q = -PI + (k + .5) * 2 * PI / 8
                if k % 2:
                    p.poly([(p.u(q - .30), .34), (p.u(q + .26), .30), (p.u(q + .22), .80), (p.u(q - .26), .84)], '#BCD7F9')
            p.rect(0, .91, 1, 1, '#FFFFFF')
            if s > 0:
                p.star(p.u(-.45), .56, .52, '#EDF4FF', 5, .5)
        sheet('Manga justa', h, round_rows(x, [(39.9, 1.10, 0), (39.0, 1.30, 0), (37.4, 1.32, 0), (35.9, 1.25, 0), (34.5, 1.30, 0)], 8), close, '#A9CBF5', density=18, tint=CUT, flat=True)

        def glove(p):
            p.rect(0, 0, 1, .02, '#3D3B4C')
            p.line([(0, .80), (.25, .82), (.5, .80), (.75, .82), (1, .80)], .13, '#C79A3C')
            if s < 0:  # a chain with two charms down the back of her left glove
                c = p.u(.45)
                for v0, r in ((.24, .50), (.58, .32)):
                    p.star(c, v0, r * 1.15, '#E3E6F2', 5, .72)
                    p.dot(c, v0, r * .62, '#1B1A28')
                    p.dot(c, v0, r * .28, '#E3E6F2')
                p.line([(c, .38), (c, .47)], .09, '#E3E6F2')
        sheet('Luva cano', h, round_rows(x, [(34.75, 1.16, 0), (33.6, 1.08, 0), (32.2, .92, 0), (30.9, .80, 0)], 10), glove, '#1F1D2A', density=20)
        hand(n, s, x)


def hand(n, s, x):
    g = 'mao_' + n
    solid('Luva', g, tube([(x, 31.5, 0), (x, 30.6, 0), (x, 29.7, 0), (x, 28.6, 0), (x, 28.2, 0)], [.80, .84, 1.0, .96, .90], [.78, .66, .52, .46, .42], sides=8, up=(1, 0, 0)), BLACK)
    solid('Luva pedra', g, gem((x + s * .50, 29.7, 0), (s, 0, 0), .30, .4, 6), GEM)
    fist = s < 0
    for k, z in enumerate((-.66, -.22, .22, .64)):
        l = (1.85, 2.05, 1.95, 1.6)[k]
        q = arr(x, 28.5, z)
        if fist:  # bent round the hip
            p = [q, q + arr(-s * .12, -l * .42, 0), q + arr(-s * .75, -l * .66, 0), q + arr(-s * 1.35, -l * .50, 0)]
        else:
            p = [q, q + arr(-s * .10, -l * .40, 0), q + arr(-s * .24, -l * .74, 0), q + arr(-s * .46, -l, 0)]
        p = np.array(p)
        solid('Dedo luva', g, tube(p[:2], [.27, .25], sides=6), BLACK)
        solid('Dedo', g, tube(np.vstack([p[:1] * .4 + p[1:2] * .6, p[1:]]), [.21, .22, .20, .13], sides=6), SKIN)
    solid('Polegar luva', g, tube([(x, 30.1, -.55), (x - s * .1, 29.3, -1.1)], [.36, .30], sides=6), BLACK)
    solid('Polegar', g, tube([(x - s * .08, 29.45, -1.0), (x - s * .2, 28.6, -1.3), (x - s * .38, 27.9, -1.32)], [.25, .23, .14], sides=6), SKIN)


# ------------------------------------------------------------------ legs

def legs():
    for n, s in SIDES:
        g, h = 'coxa_' + n, 'canela_' + n
        left = s < 0
        top = 21.4 if not left else 20.35
        a = angles(14)
        sheet('Perna', g, leg([30.8, 28, 25, 22.6, 20, 18.6], a, s, -.04), None, SKIN[1], density=6, tint=(.96, .82, .80))

        def sock(p):
            p.band(top + .1, top - 1.0, BAND)
            p.poly([(p.u(-.5), p.v(17.9)), (p.u(0), p.v(17.5)), (p.u(.5), p.v(17.9)), (p.u(.35), p.v(17.2)), (p.u(-.35), p.v(17.2))], '#40373F')
            for q in (-.95, .95):
                p.line([(p.u(q), p.v(top - 1.1)), (p.u(q), 1)], .10, '#554A52')
        sheet('Meia', g, leg([top, top - 1.0, 18.8, 17.6, 16.4], a, s, .05), sock, SOCK, density=14, tint=(.78, .78, .86))
        sheet('Meia canela', h, leg([18.2, 17.2, 16, 14.6, 13, 11], a, s, .03), sock, SOCK, density=14, tint=(.78, .78, .86))
        if left:
            sheet('Liga', g, leg([22.35, 21.8, 21.25], a, s, .08), None, BAND, density=8)
            # a charm hung over both bands
            m = Mesh('Liga enfeite', g)
            c = leg([21.8, 20.6, 19.6, 18.9], np.array([-.05]), s, .20)[:, 0]
            for q, r in zip(c, (.50, .22, .26, .30)):
                for t in range(4):
                    o = arr(np.cos(t * PI / 4), np.sin(t * PI / 4), 0)
                    solid('', '', tube([q - o * r, q + o * r], .075, sides=4, up=(0, 0, -1)), WHITE, mesh=m)
                solid('', '', gem(q + arr(0, 0, -.06), (0, 0, -1), r * .34, .5, 5), BLACK, mesh=m)
            solid('', '', tube(c, .05, sides=4, up=(0, 0, -1)), WHITE, mesh=m)

        def shaft(p):
            p.band(13.9, 13.0, '#23212D')
            p.poly([(p.u(-.42), 0), (p.u(.42), 0), (p.u(.42), p.v(12.6)), (p.u(-.42), p.v(12.6))], '#1C1A25')
            p.band(12.0, 11.65, '#23212D')
            p.poly([(p.u(-.62), p.v(12.4)), (p.u(.62), p.v(12.4)), (p.u(.80), p.v(5.0)), (p.u(-.80), p.v(5.0))], '#43414F')
            for i in range(13):  # crossed laces, a chequer of dark and grey
                y = 12.1 - i * .53
                for j in range(-2, 3):
                    if (i + j) % 2 == 0:
                        w = .20 + .012 * i
                        p.rect(p.u((j - .5) * w), p.v(y), p.u((j + .5) * w), p.v(y - .53), '#201E29')
                if i % 2:
                    p.dot(p.u(0), p.v(y - .26), .08, '#6A6877')
            p.line([(p.u(PI / 2), 0), (p.u(PI / 2), 1)], .06, '#24222E')
            p.line([(p.u(-PI / 2), 0), (p.u(-PI / 2), 1)], .06, '#24222E')
        sheet('Bota', h, leg([13.75, 12.6, 11, 9, 7, 5.4, 4.0], a, s, .08), shaft, '#373642', density=18)
        # the shoe: heel to toe, square in front, a strap with two silver bars, a grey sole
        x, f = s * 2.35, 'pe_' + n
        rows = [(1.95, 1.05, 3.6), (1.2, 1.30, 4.8), (.1, 1.34, 4.9), (-1.1, 1.38, 3.9), (-2.2, 1.44, 2.95), (-3.3, 1.44, 2.3), (-4.2, 1.34, 1.9), (-4.55, 1.12, 1.45)]
        v = []
        for z, w, y1 in rows:
            v.append([(x - w, .75, z), (x - w * 1.03, .75 + (y1 - .75) * .55, z), (x - w * .72, y1 - .08, z), (x, y1 + .06, z), (x + w * .72, y1 - .08, z), (x + w * 1.03, .75 + (y1 - .75) * .55, z), (x + w, .75, z)])
        k = len(rows)
        fc = grid(k, 7, True) + [(0, 1, 2, 3), (0, 3, 4, 5), (0, 5, 6)] + [tuple((k - 1) * 7 + j for j in q) for q in ((0, 1, 2, 3), (0, 3, 4, 5), (0, 5, 6))]
        solid('Sapato', f, (np.array(v, float).reshape(-1, 3), fc), ('#4C4A59', '#383744', '#292732', '#1D1B25'), smooth=False)
        v = []
        for z, w, _ in rows:
            w, z = w + .10, z * 1.02
            lift = .42 if -1.6 < z < .3 else 0
            v.append([(x - w, lift, z), (x + w, lift, z), (x + w, .80, z), (x - w, .80, z)])
        fc = grid(k, 4, True) + [(0, 1, 2, 3), tuple((k - 1) * 4 + j for j in range(4))]
        solid('Sola', f, (np.array(v, float).reshape(-1, 3), fc), ('#9A9BB0', '#7E8096', '#606278', '#494A5E'), smooth=False)
        for dz in (0, -.62):
            solid('Sapato fivela', f, tube([(x - .74, 3.58 + dz * .86, -1.62 + dz), (x + .74, 3.58 + dz * .86, -1.62 + dz)], .19, .10, sides=4, up=(0, 1, -.4)), ('#E4E7F2', '#B4B9CE', '#8E94AC', '#6A6F88'), smooth=False)


# ------------------------------------------------------------------ gold: the paint of the game's own key, laid on a body of its shape

ART = Image.open(os.path.join(HERE, 'key.png')).convert('RGBA')
PX = .0526
WHEEL = (141.0, 128.0)  # of the wheel's middle in the picture; the shaft's is x = 123.5
KEY = []


def key_chart():
    if not KEY:
        c = Chart(*ART.size)
        # where the picture is empty its nearest gold, so no edge shows through
        im = np.asarray(ART).copy()
        im[im[..., 3] < 200] = (196, 138, 44, 255)
        c.img = Image.fromarray(im, 'RGBA')
        CHARTS.append(c)
        KEY.append(c)
    return KEY[0]


class Forged:
    """Pieces in the plane of the picture (x right, y down, in its pixels; z toward the viewer, in units), set in the world."""

    def __init__(self, name, group, origin, right, down, scale):
        self.m = Mesh(name, group)
        self.o, self.r, self.d = np.asarray(origin, float), unit(right), unit(down)
        self.n = unit(np.cross(self.r, self.d))
        self.k = scale

    def world(self, v):
        v = np.asarray(v, float)
        return self.o + self.r * ((v[..., :1] - WHEEL[0]) * self.k) + self.d * ((v[..., 1:2] - WHEEL[1]) * self.k) + self.n * v[..., 2:3]

    def add(self, piece, orient='volume', squeeze=1.0, paint=None):
        v, f = piece
        v = np.asarray(v, float).reshape(-1, 3)
        w = self.world(v)
        v = v if paint is None else np.asarray(paint, float)
        from low import oriented
        f = oriented(w, f, orient)
        k = self.m.add(w)
        c = key_chart()
        from cel import ramp
        rc = ramp(GOLD)
        for x in f:
            nn = normal(w[list(x)])
            if abs(nn @ self.n) > .30:
                self.m.f.append((tuple(i + k for i in x), c, [(float(np.clip(124 + (v[i][0] - 124) * squeeze, .5, ART.size[0] - .5)), float(np.clip(v[i][1], .5, ART.size[1] - .5))) for i in x]))
            else:
                g = float(metal(nn))
                self.m.f.append((tuple(i + k for i in x), rc, [((g + .4) / 1.7 * 96, 1.5 + 3 * (j // 2 % 2)) for j in range(len(x))]))

    def hoop(self, cx, cy, r0, r1, thick, seg, shown=None):
        """A flat-backed ring with its rim rounded off."""
        a = np.linspace(0, 2 * PI, seg, endpoint=False) + PI / seg
        prof = [(r0, -thick * .5), (r0, thick * .5), (r0 + (r1 - r0) * .3, thick), (r0 + (r1 - r0) * .7, thick), (r1, thick * .5), (r1, -thick * .5), (r0 + (r1 - r0) * .7, -thick), (r0 + (r1 - r0) * .3, -thick)]
        v = [(cx + np.cos(t) * r, cy + np.sin(t) * r, z) for t in a for r, z in prof]
        n = len(prof)
        r2 = shown or (r0, r1)
        seen = [(cx + np.cos(t) * q, cy + np.sin(t) * q, z) for t in a for r, z in prof for q in [np.interp(r, (r0, r1), r2)]]
        self.add((v, [(i * n + k, i * n + (k + 1) % n, ((i + 1) % seg) * n + (k + 1) % n, ((i + 1) % seg) * n + k) for i in range(seg) for k in range(n)]), paint=seen)

    def rod(self, p, q, r, z, sides=6):
        p, q = np.array([*p, 0.0]), np.array([*q, 0.0])
        d = unit(q - p)
        s = np.array([-d[1], d[0], 0])
        a = np.linspace(0, 2 * PI, sides, endpoint=False) + PI / sides
        v = [c + s * np.cos(t) * r + np.array([0, 0, np.sin(t) * z]) for c in (p, q) for t in a]
        self.add((v, grid(2, sides, True) + [tuple(range(4)), (0, 3, 4, 5), (6, 7, 8, 9), (6, 9, 10, 11)][:4 if sides == 6 else 0]))

    def plate(self, x0, y0, x1, y1, z):
        b = min(3, (x1 - x0) / 3, (y1 - y0) / 3)
        v = [(x, y, w) for w, e in ((-z, 0), (-z * .7, 0), (z * .7, 0), (z, 0)) for x, y in ((x0, y0), (x1, y0), (x1, y1), (x0, y1))]
        v = np.array(v, float)
        for j in (0, 3):
            v[j * 4:j * 4 + 4, :2] += np.array([(b, b), (-b, b), (-b, -b), (b, -b)])
        self.add((v, grid(4, 4, True) + [(0, 1, 2, 3), (12, 13, 14, 15)]))

    def diamond(self, cx, cy, r, z, along):
        d = np.array([*along, 0.0])
        s = np.array([-d[1], d[0], 0])
        c = np.array([cx, cy, 0.0])
        v = [c - d * r, c + s * r * .9, c + d * r, c - s * r * .9, c + [0, 0, z], c - [0, 0, z]]
        self.add((v, [(i, (i + 1) % 4, 4) for i in range(4)] + [(i, (i + 1) % 4, 5) for i in range(4)]))

    def wheel(self, t, spokes=4):
        cx, cy = WHEEL[0] - 17, WHEEL[1]
        cx = 124.0
        self.hoop(cx, cy, 72, 95, t, 32, (82, 100))
        self.hoop(cx, cy, 67, 73, t * .75, 32, (77, 82))
        for sx in (1, -1):
            for sy in (1, -1):
                self.hoop(cx + sx * 75, cy + sy * 75, 12, 27, t * .8, 16, (10.5, 18.5))
        for d in ((0, -1), (1, 0), (-1, 0)):
            self.diamond(cx + d[0] * 100, cy + d[1] * 100, 17, t * .8, d)
        for d in ((0, -1), (0, 1), (1, 0), (-1, 0)):
            self.rod((cx + d[0] * 30, cy + d[1] * 30), (cx + d[0] * 80, cy + d[1] * 80), 9, t * .55)
        if spokes > 4:
            for sx in (.707, -.707):
                for sy in (.707, -.707):
                    self.rod((cx + sx * 30, cy + sy * 30), (cx + sx * 74, cy + sy * 74), 5.5, t * .45)
        self.hoop(cx, cy, 24, 34, t * 1.0, 16)
        # the stone, cut on both faces
        for z in (1, -1):
            c = self.world([(cx, cy, z * t * .55)])[0]
            solid('', '', gem(c, self.n * z, 27 * self.k, .42, 12, up=self.d), GEM, light=metal, smooth=False, mesh=self.m)


def key():
    a, b = arr(13.8, 55.8, 4.6), arr(-9.0, 26.2, 9.0)  # its tip over her right shoulder, the wheel by her left calf
    up = unit(a - b)
    side = unit(np.cross(up, [0, 0, 1]))
    if side[1] < 0:
        side = -side
    # seen from the front the bit points up and to her left
    k = Forged('Chave', 'chave', b, side, up, np.linalg.norm(a - b) / (846 - 128))
    global WHEEL
    old, WHEEL = WHEEL, (124.0, 128.0)
    k.wheel(.78)
    m = np.asarray(ART)[..., 3] > 128

    def lathe(rows, sides=10):
        v = [(c + np.cos(t) * r, y, np.sin(t) * r * k.k * 1.0) for y, r, c in rows for t in np.linspace(0, 2 * PI, sides, endpoint=False)]
        n = len(rows)
        i = len(v)
        v += [(rows[0][2], rows[0][0], 0), (rows[-1][2], rows[-1][0], 0)]
        k.add((v, grid(n, sides, True) + [(j, (j + 1) % sides, i) for j in range(sides)] + [((n - 1) * sides + j, (n - 1) * sides + (j + 1) % sides, i + 1) for j in range(sides)]), squeeze=.8)
    # the shaft turned from the picture's own outline
    ys = sorted({300, 312, 330, 400, 466, 472, 478, 484, 490, 498, 504, 520, 560, 594, 598, 602, 606, 610, 614, 700, 780, 792, 797, 802, 808, 814, 820, 826, 830, 836, 842, 846})
    rows = []
    for y in ys:
        x0 = np.median([np.where(m[q])[0].min() for q in range(max(y - 5, 6), min(y + 6, 845))]) if y < 800 else np.where(m[y])[0].min()
        rows.append((float(y), max(124 - x0, 3.0), 124.0))
    lathe(rows)
    # two smooth rings where it meets the wheel
    a = np.linspace(-PI, PI, 14, endpoint=False)
    rows = [(200, 15), (208, 24), (217, 28), (226, 26), (231, 20), (235, 20), (239, 27), (247, 30), (255, 28), (259, 21), (263, 21), (267, 26), (273, 28), (279, 26), (283, 21), (302, 21)]
    v = np.array([[(124 + np.cos(t) * r, y, np.sin(t) * r * k.k) for t in a] for y, r in rows])

    def turned(p):
        for u, w, c in ((.06, .07, '#F9D77E'), (.15, .10, '#D59C38'), (.30, .16, '#B67D28'), (.52, .06, '#F9D77E'), (.62, .10, '#D59C38'), (.80, .14, '#B67D28')):
            p.rect(u, 0, u + w, 1, c)
        for i in (4, 9, 14):  # the grooves between them
            p.rect(0, p.vs[i] - .012, 1, p.vs[min(i + 1, 15)] + .012 if i < 14 else p.vs[i] + .02, '#7E5318')
    sheet('Chave aneis', 'chave', k.world(v), turned, '#E9B548', density=16, shade=0)
    # the bit: its plates round the slit and three notches
    x0, sc = 90, 1 / 3
    for q in ((160, 108, 262, 568), (262, 108, 304, 206), (262, 526, 304, 568), (304, 108, 368, 568), (368, 108, 434, 326), (434, 108, 562, 176), (434, 254, 562, 326), (368, 374, 484, 568), (484, 374, 562, 408), (484, 502, 562, 568)):
        k.plate(x0 + q[0] * sc, 580 + q[1] * sc, x0 + q[2] * sc, 580 + q[3] * sc, .52)
    # the little wheel at her left hip
    n = unit(arr(-.62, .05, -.78))
    r = unit(np.cross([0, 1, 0], n))
    down = -unit(np.cross(n, r))
    r = -r if np.cross(-r, down) @ n > 0 else r
    w = Forged('Roda', 'roda', (-5.0, 30.4, -5.35), unit(r + down), unit(down - r), .0262)  # an eighth of a turn round
    w.wheel(.30, 8)
    WHEEL = old
    solid('Roda argola', 'roda', ring((-4.95, 33.6, -4.75), (1, 0, -.3), .42, .11, 8, 4), GOLD, light=metal)
    # a dark strap from it round the hip to the back
    q = catmull([(-4.6, 33.7, -4.35), (-5.45, 33.6, -2.7), (-5.62, 33.9, -.6), (-5.35, 34.3, 1.6), (-4.0, 34.8, 3.5)], 8)
    solid('Tira quadril', 'saia', tube(q, .22, .09, sides=4, up=unit(q * [1, 0, 1])), BLACK)


def halo():
    im = Image.open(os.path.join(HERE, 'halo.png')).convert('RGBA')
    c = Chart(*im.size)
    z = np.asarray(im).copy()
    z[..., :3] = (z[..., :3] * .68 + np.array(rgb_('#B4E4F8')) * .32).astype(np.uint8)
    z[..., 3] = np.where(z[..., 3] > 90, 255, 0)
    c.img = Image.fromarray(z, 'RGBA')
    CHARTS.append(c)
    n = unit(arr(0, .70, -.72))  # leaning back
    y = unit(arr(0, .72, .70)) * [1, 1, -1]
    x = arr(1, 0, 0)
    o = arr(0, 60.9, 4.6)
    s = 9.1 / 213
    m = Mesh('Aureola', 'halo')
    w, h = im.size
    for d in (.20, .07, -.07, -.20):
        q = [o + n * d + x * (111 - px) * s + y * (110 - py) * s for px, py in ((0, 0), (w, 0), (w, h), (0, h))]
        k = m.add(q)
        f, uv = (0, 1, 2, 3), [(0, 0), (w, 0), (w, h), (0, h)]
        if normal(np.array(q)) @ (n * d) < 0:
            f, uv = f[::-1], uv[::-1]
        m.f.append((tuple(i + k for i in f), c, uv))


def stars():
    """Stepped four-pointed lights: two crossed pictures each."""
    n = 25
    c = Chart(n, n)
    im = np.zeros((n, n, 4), np.uint8)
    for j in range(n):
        for i in range(n):
            x, y = abs(i - 12), abs(j - 12)
            a, b = max(x, y), min(x, y)
            half = 3 if a <= 3 else 2 if a <= 5 else 1 if a <= 8 else 0
            if b <= half and a <= 12:
                col = '#E8FEFF' if a + b <= 2 else '#7BE9FF' if b < half or a <= 4 else '#35B4DE'
                im[j, i] = (*rgb_(col), 255)
    c.img = Image.fromarray(im, 'RGBA')
    CHARTS.append(c)
    for i, (p, r) in enumerate((((-6.8, 59.6, 3.0), 1.0), ((-6.2, 55.1, 4.4), 1.6), ((11.6, 48.0, -1.0), 1.65))):
        m = Mesh('Estrela %d' % (i + 1), 'estrelas')
        p = np.array(p)
        for e in (arr(1, 0, 0), arr(0, 0, 1)):
            q = [p + e * r * sx + arr(0, r * 1.15 * sy, 0) for sx, sy in ((-1, 1), (1, 1), (1, -1), (-1, -1))]
            for f in ((0, 1, 2, 3), (3, 2, 1, 0)):
                k = m.add(q)
                uv = [(0, 0), (n, 0), (n, n), (0, n)]
                m.f.append((tuple(j + k for j in f), c, [uv[j] for j in f]))


def rgb_(h):
    return tuple(int(h[i:i + 2], 16) for i in (1, 3, 5))


def clothes():
    for f in (corset, skirt, panels, jacket, sleeves, legs, key, halo, stars):
        f()
