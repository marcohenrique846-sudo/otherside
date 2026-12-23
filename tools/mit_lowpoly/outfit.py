"""Her clothes, cut on the figure of body.py: blouse with a cravat, laced corset, star-gold bolero, fitted shorts, a starry
overskirt open in front in two layers, odd stockings, high boots, gloves and bell sleeves; the great key and the halo."""
import numpy as np

from body import ARM_X, BLACK, BLUE, DEEP, GLOW, GOLD, SIDES, SKIN, WHITE, angles, arm, around, leg, torso
from low import PI, Mesh, arr, catmull, gem, ring, sheet, slab, star, tube, unit

G, G2 = GOLD[1], GOLD[2]


def down(*v):
    return np.array(v, float)


# ------------------------------------------------------------------ the trunk

def blouse():
    def paint(p):
        for x in np.linspace(-1.9, 1.9, 9):  # pleats either side of the buttons
            if abs(x) > .3:
                p.line([(p.u(x * .55), p.v(48.2)), (p.u(x * .42), p.v(41))], .07, WHITE[2])
        p.rect(p.u(-.13), p.v(49), p.u(.13), p.v(40), '#FFFFFF')
        for s in (-1, 1):
            p.line([(p.u(s * .14), p.v(y)) for y in (48.5, 40.5)], .07, BLUE[1])
        for y in (46.0, 44.9, 43.8, 42.7, 41.7):
            p.dot(p.u(0), p.v(y), .17, G2)
            p.dot(p.u(0) - .0006, p.v(y + .04), .11, GOLD[0])
    ys = down(49.3, 48.4, 47.4, 45.6, 43.9, 42.3, 40.6)
    sheet('Blusa', 'tronco', torso(ys, angles(16), .06), paint, WHITE[1], density=18)
    # the standing collar, its edge gold, a black choker over it
    ring3 = np.stack([around(angles(10), r, r * .95, r, cz=z, y=y, square=1) for y, r, z in ((50.7, 1.55, .2), (50.0, 1.48, .25), (49.1, 1.72, .3))])

    def collar(p):
        p.band(50.9, 50.55, G)
        p.band(50.1, 49.72, BLACK[1])
    sheet('Gola', 'pescoco', ring3, collar, WHITE[1], density=20)
    # the cravat: two loops, three falls, a star-set stone
    for s in (1, -1):
        Mesh('Laco', 'tronco').solid(([(s * .25, 48.7, -2.3), (s * 2.1, 49.4, -2.2), (s * 2.3, 47.7, -2.6), (s * .25, 48.1, -2.5), (s * 1.3, 48.6, -3.25), (s * 1.2, 48.5, -2.0)],
                                      [(0, 1, 4), (1, 2, 4), (2, 3, 4), (3, 0, 4), (1, 0, 5), (2, 1, 5), (3, 2, 5), (0, 3, 5)]), DEEP)
        Mesh('Laco ponta', 'tronco').solid(slab([(s * .15, 48.2, -2.65), (s * .75, 48.1, -2.6), (s * 1.35, 45.5, -3.35), (s * .55, 45.0, -3.5)], (0, .2, -1), .16), DEEP)
    Mesh('Gravata', 'tronco').solid(slab([(-.42, 48.2, -2.75), (.42, 48.2, -2.75), (.62, 46.2, -3.45), (-.62, 46.2, -3.45)], (0, .3, -1), .14), WHITE)
    Mesh('Broche estrela', 'tronco').solid(star((0, 48.35, -2.95), (0, .1, -1), .85, 8, .55), GOLD)
    Mesh('Broche pedra', 'tronco').solid(gem((0, 48.35, -3.1), (0, .1, -1), .42, .6), GLOW)


def corset():
    ys = down(42.0, 41.2, 40.0, 38.6, 37.4, 36.4)
    a = angles(16)
    v = torso(ys, a, .16)
    v[0, :, 1] += .35 * np.cos(a * 2) * (np.abs(a) < 1.6)  # a shaped upper edge
    v[-1, :, 1] -= .75 * np.clip(np.cos(a), 0, 1) ** 4  # and a point below

    def paint(p):
        for s in (-1, 1):
            for x in (.62, 1.15, 1.75, 2.4):
                p.line([(p.u(s * x * 1.02), p.v(42)), (p.u(s * x * .86), p.v(39)), (p.u(s * x), p.v(36))], .09, G if x == .62 else BLACK[0])
        p.poly([(p.u(-.34), 0), (p.u(.34), 0), (p.u(.24), 1), (p.u(-.24), 1)], DEEP[2])
        hs = np.linspace(.10, .88, 6)
        for i, h in enumerate(hs):  # the lacing
            if i < 5:
                p.line([(p.u(-.24), h), (p.u(.24), hs[i + 1])], .12, '#FFFFFF')
                p.line([(p.u(.24), h), (p.u(-.24), hs[i + 1])], .12, '#FFFFFF')
            for s in (-1, 1):
                p.dot(p.u(s * .28), h, .13, G)
        p.rect(0, 0, 1, .05, G)
        p.rect(0, .955, 1, 1, G)
        for s in (-1, 1):  # a little star on each side
            p.star(p.u(s * 1.0), .30, .42, G)
    sheet('Espartilho', 'tronco', v, paint, BLACK[1], density=20)


def bolero():
    """The cropped jacket: open in front, pointed lapels, gold edges."""
    ys = down(49.0, 48.4, 47.4, 45.6, 43.9, 42.2, 41.2)
    turn = np.linspace(0, 1, 13)
    rows, inner = [], []
    for i, y in enumerate(ys):
        a0 = np.interp(y, [41.2, 43.9, 47, 49], [1.02, .86, .62, .62])
        a = a0 + (2 * PI - 2 * a0) * turn
        rows.append(torso([y], a, .42 + .10 * (i > 4))[0])
        inner.append(torso([y], a, .26)[0])
    rows, inner = np.array(rows), np.array(inner)
    dip = np.abs(turn - .5) * 2
    for r in (rows, inner):
        r[-1, :, 1] -= .9 * dip ** 3 - .1

    def paint(p):
        for y0, y1, c in ((41.9, 41.62, '#FFFFFF'), (41.42, 40, G)):
            p.band(y0, y1, c)
        for s0, s1 in ((0, .012), (.988, 1)):
            p.rect(s0, 0, s1, 1, G)
        for u in (.09, .91):
            p.star(u, .82, .5, G)
        p.star(.5, .55, 1.3, G, 8, .45)
        p.star(.5, .55, .8, WHITE[1])
    sheet('Bolero', 'tronco', rows, paint, BLUE[1], closed=False, density=16, orient=(0, 45, 0))
    m = sheet('Bolero forro', 'tronco', inner, None, DEEP[1], closed=False, density=2, orient=(0, 45, 0))
    m.f = [(f[::-1], c, uv[::-1]) for f, c, uv in m.f]
    for s in (1, -1):  # lapels, white with a gold rim
        z = [(s * 1.05, 49.1, -1.9), (s * 2.9, 48.35, -2.45), (s * 3.75, 45.9, -3.0), (s * 2.95, 44.3, -3.72), (s * 2.0, 46.6, -3.1)]
        q = np.array(z)
        Mesh('Lapela aro', 'tronco').solid(slab([q[0], q[1], q[2], q[3]], (s * .3, .1, -1), .14), GOLD)
        c = q[:4].mean(0)
        Mesh('Lapela', 'tronco').solid(slab(c + (q[:4] - c) * .84 + [0, 0, -.12], (s * .3, .1, -1), .16), WHITE)
        # a shoulder star with chains
        Mesh('Ombro estrela', 'braco_' + ('D' if s > 0 else 'E')).solid(star((s * 5.9, 47.9, -2.35), (s * .35, .35, -1), .75, 4, .4), GOLD)
    path = catmull([(3.4, 46.2, -3.25), (2.3, 44.9, -3.85), (.9, 45.0, -3.95), (.1, 46.1, -3.7)], 9)
    Mesh('Corrente', 'tronco').solid(tube(path, .07, sides=4), GOLD)


def shorts():
    ys = down(37.4, 36.0, 34.6, 33.2, 32.2, 30.9)

    def top(p):
        for s in (-1, 1):
            p.line([(p.u(s * .30), p.v(36)), (p.u(s * .55), p.v(30))], .08, BLACK[0])
            p.line([(p.u(s * PI / 2), p.v(37)), (p.u(s * PI / 2), p.v(30))], .16, G)
            p.line([(p.u(s * .62), p.v(35.2)), (p.u(s * 1.15), p.v(33.9))], .10, G)
        p.line([(p.u(0), p.v(36.5)), (p.u(0), p.v(30))], .07, BLACK[3])
        for y in (35.0, 34.1, 33.2):
            for s in (-1, 1):
                p.dot(p.u(s * .24), p.v(y), .16, G)
    sheet('Short', 'quadril', torso(ys, angles(16), .08), top, BLACK[1], density=16)
    # between the legs
    Mesh('Short fundo', 'quadril').solid(tube([(0, 31.6, 2.4), (0, 30.4, 1.5), (0, 30.1, 0), (0, 30.5, -1.0), (0, 31.7, -1.75)], [2.2, 1.9, 1.7, 1.7, 1.6], .7, sides=6, up=(0, 1, 0)), BLACK)
    for n, s in SIDES:
        g = 'coxa_' + n

        def paint(p):
            p.line([(p.u(-s * PI / 2), 0), (p.u(-s * PI / 2), 1)], .16, G)
            p.band(26.9, 26.55, G)
            p.band(26.35, 26.0, DEEP[1])
        ys = down(32.4, 31.2, 29.4, 27.6, 26.0)
        sheet('Short perna', g, leg(ys, angles(12), s, .14), paint, BLACK[1], density=16, caps=(BLACK, BLACK))
        # a thin white frill under it
        a = angles(20)
        v = leg(down(26.4, 25.2), a, s, .20)
        v[1] += (v[1] - v[1].mean(0)) * [.09, 0, .09] * (np.arange(20) % 2)[:, None]
        sheet('Babado', g, v, lambda p: p.rect(0, .72, 1, 1, BLUE[1]), WHITE[1], density=10)


def belts():
    a = angles(16)

    def belt(name, y, h, off, tilt, colors, extra=None):
        v = torso([y + h, y - h], a, off)
        v[:, :, 1] += np.sin(a) * tilt - np.abs(tilt) * .15 * np.cos(a)

        def paint(p):
            p.rect(0, 0, 1, .14, G)
            p.rect(0, .86, 1, 1, G)
            if extra:
                extra(p)
        sheet(name, 'quadril', v, paint, colors, density=16)

    def studs(p):
        for x in np.linspace(-3, 3, 19):
            p.dot(p.u(x), .5, .13, G)
    belt('Cinto', 36.5, .5, .30, 0, BLACK[2])
    belt('Cinto solto', 34.9, .42, .36, .95, DEEP[2], studs)
    Mesh('Fivela', 'quadril').solid(ring((0, 36.5, -2.7), (0, 0, -1), .85, .17, 4, 4, tall=.9), GOLD)
    Mesh('Fivela pedra', 'quadril').solid(gem((0, 36.5, -2.72), (0, 0, -1), .42, .6, 4), GLOW)
    # a pouch and a small key at her right side, chains across
    c = arr(5.55, 33.0, -1.5)
    out = unit(arr(.85, 0, -.5))
    side = unit(np.cross([0, 1, 0], out))

    def box(center, w, h, d, colors, name):
        q = [center + side * x * w + out * z * d + arr(0, y * h, 0) for x, y, z in ((-1, -1, -1), (1, -1, -1), (1, 1, -1), (-1, 1, -1), (-1, -1, 1), (1, -1, 1), (1, 1, 1), (-1, 1, 1))]
        Mesh(name, 'quadril').solid((q, [(0, 1, 2, 3), (4, 5, 6, 7), (0, 1, 5, 4), (2, 3, 7, 6), (0, 3, 7, 4), (1, 2, 6, 5)][:1] + [(5, 4, 7, 6), (1, 0, 4, 5), (3, 2, 6, 7), (0, 3, 7, 4)[::1], (2, 1, 5, 6)]), colors, center)
    box(c, 1.05, 1.15, .55, DEEP, 'Bolsa')
    box(c + arr(0, .62, 0) + out * .12, 1.15, .55, .6, WHITE, 'Bolsa aba')
    Mesh('Bolsa fecho', 'quadril').solid(star(c + arr(0, .15, 0) + out * .8, out, .5, 4, .4), GOLD)
    k = arr(-3.6, 33.0, -3.0)
    Mesh('Chavinha', 'quadril').solid(ring(k, (.3, 0, -1), .5, .13, 8, 4), GOLD)
    Mesh('Chavinha haste', 'quadril').solid(tube([k + arr(0, -.5, 0), k + arr(0, -2.4, 0)], .13, sides=4), GOLD)
    Mesh('Chavinha dente', 'quadril').solid(slab([k + arr(0, -1.7, 0), k + arr(-.65, -1.7, 0), k + arr(-.65, -2.3, 0), k + arr(0, -2.3, 0)], (0, 0, -1), .16), GOLD)
    for sag, z in ((1.0, .1), (1.7, .2)):
        Mesh('Corrente cinto', 'quadril').solid(tube(catmull([(2.0, 36.1, -2.75), (3.5, 35.4 - sag, -3.15 - z), (5.2, 35.2, -2.2)], 9), .09, sides=4), GOLD)


# ------------------------------------------------------------------ the overskirt

def panel(name, group, rows, open0, open1, cols, points, dip, fold, paint, base, lining, density, gap=.13):
    """An overskirt open in front. rows: (y, rx, front, back). open: half angle left free, above and below. points: tips along its hem."""
    t = np.linspace(0, 1, cols)
    out, inn = [], []
    n = len(rows)
    for i, (y, rx, f, b) in enumerate(rows):
        h = i / (n - 1)
        a0 = open0 + (open1 - open0) * h
        a = a0 + (2 * PI - 2 * a0) * t
        w = 1 + fold * h * np.where(np.arange(cols) % 2 == 0, 1, -1)
        v = around(a, rx, f, b, cz=.25, square=.95)
        v = v * w[:, None]
        rise = np.abs(((t * points) % 1) - .5) * 2  # 0 at a tip
        v[:, 1] = y - dip * h ** 3 * (1 - rise)
        # the corners in front swing up and back
        v[:, 1] += 5.0 * h ** 2 * np.clip(np.abs(t - .5) * 2 - .55, 0, 1) ** 1.3
        out.append(v)
        c = arr(0, 0, .25)
        inn.append(v - unit((v - c) * [1, 0, 1]) * gap)
    out, inn = np.array(out), np.array(inn)
    # the way out is away from the axis: checked on a row in the middle of the back
    sheet(name, group, out, paint, base, closed=False, density=density, orient=(0, out[:, :, 1].mean(), 0))
    m = sheet(name + ' forro', group, inn, lambda p: p.rect(0, .955, 1, 1, G), lining, closed=False, density=5, orient=(0, out[:, :, 1].mean(), 0))
    m.f = [(f[::-1], c, uv[::-1]) for f, c, uv in m.f]
    # a gold cord along the hem and the two edges
    edge = np.vstack([out[:, 0], out[-1, 1:-1], out[::-1, -1]]) - [0, .02, 0]
    Mesh(name + ' debrum', group).solid(tube(edge, .13, sides=4, up=(0, 1, .01)), GOLD)
    return out


def skirt():
    rng = np.random.default_rng(4)

    def night(p):
        """Day above, night toward the hem, in clean steps, with constellations."""
        steps = ['#93C9F7', '#7DB4EE', '#659BE2', '#4F80D2', '#3D66BC', '#304F9F']
        edges = [0, .20, .36, .52, .67, .81]
        for c, v0 in zip(steps, edges):
            z = [(u, v0 + (.012 if i % 2 else -.012) * (v0 > 0)) for i, u in enumerate(np.linspace(0, 1, 41))]
            p.poly(z + [(1, 1), (0, 1)], c)
        for group in range(7):
            u0, v0 = (group + .5) / 7, rng.uniform(.62, .80)
            q = [(u0 + dx, v0 + dy) for dx, dy in zip(np.linspace(-.05, .05, 5), rng.uniform(-.09, .09, 5))]
            p.line(q, .07, BLUE[0])
            for i, z in enumerate(q):
                p.star(*z, .75 if i % 2 else .5, GOLD[0] if i % 2 else '#FFFFFF')
        for _ in range(60):
            v = rng.uniform(.35, .93)
            p.dot(rng.uniform(.01, .99), v, .11 if rng.random() < .7 else .17, '#FFFFFF')
        p.rect(0, .925, 1, .945, '#FFFFFF')
        p.rect(0, .96, 1, .975, G)
    panel('Sobressaia', 'saia', [(37.0, 4.3, 2.5, 2.7), (34.6, 6.0, 3.1, 4.3), (30.5, 7.9, 3.7, 6.6), (25.5, 9.6, 4.4, 8.9), (20.0, 10.9, 5.0, 10.8), (15.0, 11.9, 5.4, 12.2)],
          1.12, 1.62, 25, 6, 3.6, .035, night, BLUE[1], DEEP[2], 11)

    def light(p):
        p.rect(0, .80, 1, .86, BLUE[1])
        p.rect(0, .90, 1, .93, G)
        for k in range(8):
            p.star((k + .5) / 8, .60, .6, BLUE[1])
    panel('Sobressaia curta', 'saia', [(37.2, 4.45, 2.65, 2.85), (35.0, 6.1, 3.3, 4.5), (31.4, 7.9, 4.0, 6.7), (27.6, 9.2, 4.5, 8.4)], 1.22, 1.60, 21, 5, 2.2, .04, light, WHITE[1], WHITE[2], 11)
    # two long ribbons from the belt, under the hair
    for s in (1, -1):
        q = catmull([(s * .6, 36.8, 3.2), (s * 1.9, 32.5, 7.3), (s * 3.2, 27.0, 9.6)], 5)
        Mesh('Fita costas', 'saia').solid(tube(q, [.45, .7, .85, .95, .9], .12, sides=4, up=(0, .4, 1)), DEEP)


# ------------------------------------------------------------------ legs

def legs():
    for n, s in SIDES:
        dark = s > 0

        def upper(p):
            if dark:
                p.line([(p.u(-s * 1.4), 0), (p.u(-s * 1.4), 1)], .12, BLACK[0])
                for y in (24.6, 23.0):
                    p.star(p.u(0), p.v(y), .34, G)
            else:
                for i in range(5):
                    y0 = 25.6 - i * 1.7
                    p.line([(p.u(-1.1), p.v(y0)), (p.u(1.1), p.v(y0 - 1.7))], .24, DEEP[1])
                    p.line([(p.u(1.1), p.v(y0)), (p.u(-1.1), p.v(y0 - 1.7))], .24, DEEP[1])

        def lower(p):
            if dark:
                p.line([(p.u(-s * 1.4), 0), (p.u(-s * 1.4), 1)], .12, BLACK[0])
            else:
                for i in range(6):
                    y0 = 21.6 - i * 1.7
                    p.line([(p.u(-1.1), p.v(y0)), (p.u(1.1), p.v(y0 - 1.7))], .24, DEEP[1])
                    p.line([(p.u(1.1), p.v(y0)), (p.u(-1.1), p.v(y0 - 1.7))], .24, DEEP[1])
        base = BLACK if dark else WHITE
        sheet('Meia coxa', 'coxa_' + n, leg(down(27, 25.4, 23.6, 21.8, 20.6), angles(10), s), upper, base[1], density=14, caps=(None, base))
        sheet('Meia canela', 'canela_' + n, leg(down(22.4, 21.4, 19.4, 17.4, 15.2, 12.5, 10), angles(10), s, .02), lower, base[1], density=14, caps=(base, None))
        # a garter with a stone for the dark one, a bow for the white one
        v = leg(down(25.1, 23.9), angles(12), s, .16)
        sheet('Liga', 'coxa_' + n, v, lambda p: (p.rect(0, 0, 1, .18, G), p.rect(0, .82, 1, 1, G)), GLOW[1] if dark else DEEP[1], density=12)
        z = v[:, 6].mean(0)
        if dark:
            Mesh('Liga pedra', 'coxa_D').solid(star(z + arr(0, 0, -.12), (0, 0, -1), .8, 4, .45), GOLD)
        else:
            for k in (1, -1):
                Mesh('Liga laco', 'coxa_E').solid(([z + arr(k * .1, .15, -.2), z + arr(k * 1.25, .6, -.1), z + arr(k * 1.25, -.6, -.15), z + arr(k * .1, -.15, -.2), z + arr(k * .7, 0, -.55), z + arr(k * .7, 0, .1)],
                                                   [(0, 1, 4), (1, 2, 4), (2, 3, 4), (3, 0, 4), (1, 0, 5), (2, 1, 5), (3, 2, 5), (0, 3, 5)]), DEEP)
            Mesh('Liga no', 'coxa_E').solid(gem(z + arr(0, 0, -.25), (0, 0, -1), .3, .8), GOLD)


def boots():
    for n, s in SIDES:
        g, f = 'canela_' + n, 'pe_' + n
        ys = down(13.2, 12.0, 9.6, 7.0, 4.6, 3.6)

        def shaft(p):
            p.line([(p.u(0), 0), (p.u(0), 1)], .5, BLACK[2])
            for i in range(5):
                y = 11.0 - i * 1.5
                p.line([(p.u(-.42), p.v(y)), (p.u(.42), p.v(y - .75))], .17, G)
                p.line([(p.u(.42), p.v(y)), (p.u(-.42), p.v(y - .75))], .17, G)
            p.band(4.6, 4.2, G)
        sheet('Bota cano', g, leg(ys, angles(10), s, .30), shaft, BLACK[1], density=14)
        # a turned-down cuff in points
        a = angles(12)
        v = leg(down(13.7, 13.5, 11.4), a, s, .42)
        v[2] += (v[2] - v[2].mean(0)) * [.16, 0, .16]
        v[2, :, 1] -= np.where(np.arange(12) % 2 == 0, .9, 0)
        sheet('Bota dobra', g, v, lambda p: p.rect(0, .86, 1, 1, G), WHITE[1], density=12)
        for y in (9.0, 6.4):
            v = leg(down(y + .33, y - .33), angles(10), s, .42)
            sheet('Bota tira', g, v, lambda p: None, DEEP[1], density=8)
            Mesh('Bota fivela', g).solid(ring((v[:, 0:1].mean((0, 1)) * 0) + arr(s * (abs(v[0, :, 0]).max() + .05), y, .35), (s, 0, 0), .45, .11, 4, 4), GOLD)
        # the foot: sections from heel to toe, on a gold-edged sole with a heel
        x = s * 1.9
        path = [(z, w, y0, y1) for z, w, y0, y1 in ((1.9, .75, 1.7, 4.0), (1.0, 1.15, 1.65, 5.0), (-.4, 1.2, 1.35, 4.9), (-1.9, 1.3, .75, 3.6), (-3.4, 1.28, .5, 2.5), (-4.5, .9, .5, 1.75), (-5.0, .35, .55, 1.25))]
        ringed = []
        for z, w, y0, y1 in path:
            ringed.append([(x - w, y0, z), (x + w, y0, z), (x + w * 1.04, y0 + (y1 - y0) * .5, z), (x + w * .55, y1, z), (x - w * .55, y1, z), (x - w * 1.04, y0 + (y1 - y0) * .5, z)])
        v = np.array(ringed, float).reshape(-1, 3)
        faces = [(r * 6 + c, r * 6 + (c + 1) % 6, (r + 1) * 6 + (c + 1) % 6, (r + 1) * 6 + c) for r in range(6) for c in range(6)] + [(0, 1, 2, 3), (0, 3, 4, 5), (36, 37, 38, 39), (36, 39, 40, 41)]
        k = 36
        faces = faces[:36] + [(0, 5, 4, 3), (0, 3, 2, 1), (k, k + 1, k + 2, k + 3), (k, k + 3, k + 4, k + 5)]
        Mesh('Bota pe', f).solid((v, faces), BLACK)
        sole = []
        for z, w, y0, _ in path:
            sole.append([(x - w - .1, y0 - .32, z), (x + w + .1, y0 - .32, z), (x + w + .1, y0 + .05, z), (x - w - .1, y0 + .05, z)])
        v = np.array(sole, float).reshape(-1, 3)
        v[-4:, 2] -= .12
        faces = [(r * 4 + c, r * 4 + (c + 1) % 4, (r + 1) * 4 + (c + 1) % 4, (r + 1) * 4 + c) for r in range(6) for c in range(4)] + [(3, 2, 1, 0), (24, 25, 26, 27)]
        Mesh('Bota sola', f).solid((v, faces), GOLD)
        Mesh('Bota salto', f).solid(tube([(x, 1.5, 1.15), (x, .7, 1.3), (x, 0, 1.35)], [.8, .55, .5], sides=6, up=(0, 0, 1)), BLACK)
        Mesh('Bota estrela', f).solid(star((x, 3.75, -2.05), (0, .8, -.75), .62, 4, .42), GOLD)


# ------------------------------------------------------------------ arms

def arms():
    for n, s in SIDES:
        g, h = 'braco_' + n, 'antebraco_' + n
        x = s * ARM_X
        Mesh('Braco', g).solid(tube([(x, 47, 0), (x, 42, 0), (x, 39.6, 0), (x, 38.2, 0)], [1.3, 1.12, .96, .92], sides=8), SKIN)
        Mesh('Antebraco', h).solid(tube([(x, 39.8, 0), (x, 38.2, 0), (x, 36, 0), (x, 30.4, 0)], [.9, .97, 1.0, .66], sides=8), SKIN)
        # the puffed sleeve, gathered in folds
        rows = [(48.5, .9, -.5), (47.9, 1.95, -.2), (46.6, 2.55, .1), (44.9, 2.6, .15), (43.3, 2.1, .05), (42.6, 1.5, 0), (42.0, 1.5, 0), (41.0, 1.95, 0)]
        a = angles(16)
        v = np.array([around(a, r, r, r, s * (ARM_X + c), 0, y, 1) for y, r, c in rows])
        for i in (2, 3, 4):
            v[i] = v[i].mean(0) + (v[i] - v[i].mean(0)) * np.where(np.arange(16) % 2 == 0, 1.05, .95)[:, None] * [1, 0, 1] + (v[i] - v[i].mean(0)) * [0, 1, 0]

        def puff(p):
            p.band(42.65, 41.95, BLACK[1])
            p.band(42.65, 42.5, G)
            p.band(42.1, 41.95, G)
            p.band(41.95, 40.9, WHITE[1])
            p.band(41.25, 40.9, BLUE[1])
            for k in range(8):
                p.star(p.u(-PI + (k + .5) * PI / 4), p.v(44.6), .42, WHITE[0])
        sheet('Manga bufante', g, v, puff, BLUE[1], density=14, caps=(BLUE, DEEP))
        # the bell sleeve below the elbow, tied, with a deep starry hem
        a = angles(14)
        rows = [(38.9, 1.22), (38.2, 1.22), (36.6, 1.45), (34.2, 2.0), (31.9, 2.9)]
        v = np.array([around(a, r, r, r * 1.15, x, .0, y, 1) for y, r in rows])
        v[-1, :, 1] += -1.0 * np.cos(a + PI) - np.where(np.arange(14) % 2 == 0, .35, 0)

        def bell(p):
            p.band(39, 38.55, BLACK[1])
            p.band(38.55, 38.3, G)
            p.rect(0, .70, 1, .74, '#FFFFFF')
            p.rect(0, .74, 1, .93, DEEP[1])
            p.rect(0, .93, 1, 1, G)
            for k in range(9):
                p.star((k + .5) / 9, .835, .36, '#FFFFFF')
        sheet('Manga sino', h, v, bell, BLUE[1], density=14)
        w = v[1:] - (v[1:] - v[1:].mean(1, keepdims=True)) * .06
        m = sheet('Manga sino forro', h, w, None, DEEP[2], density=3)
        m.f = [(f[::-1], c, uv[::-1]) for f, c, uv in m.f]
        Mesh('Manga pedra', h).solid(star((x, 38.55, -1.35), (0, 0, -1), .62, 4, .45), GOLD)
        hand(n, s, x)


def hand(n, s, x):
    g = 'mao_' + n
    # the palm faces the thigh; the thumb is in front
    Mesh('Luva', g).solid(tube([(x, 31.6, 0), (x, 30.5, 0), (x, 29.4, -.02), (x, 28.2, -.02)], [.98, .90, .98, .88], [.94, .80, .50, .42], sides=6, up=(1, 0, 0)), BLACK)
    Mesh('Luva punho', g).solid(tube([(x, 31.0, 0), (x, 30.6, 0)], 1.06, 1.0, sides=6, up=(1, 0, 0)), GOLD)
    Mesh('Luva pedra', g).solid(gem((x + s * .52, 29.3, 0), (s, 0, 0), .30, .4, 6), GLOW)
    for k, z in enumerate((-.63, -.21, .21, .61)):
        l = (1.75, 1.95, 1.8, 1.4)[k]
        q = arr(x, 28.4, z)
        curl = -s * (.10 + .06 * k)
        a, b, c = q, q + arr(curl * 1.2, -l * .55, 0), q + arr(curl * 4.2, -l, 0)
        Mesh('Dedo luva', g).solid(tube([a, b], [.25, .23], sides=4, turn=PI / 4), BLACK)
        Mesh('Dedo', g).solid(tube([a * .45 + b * .55, b, c], [.18, .19, .12], sides=4, turn=PI / 4), SKIN)
    Mesh('Polegar', g).solid(tube([(x, 29.9, -.6), (x - s * .15, 28.9, -1.15), (x - s * .30, 28.0, -1.2)], [.30, .25, .15], sides=4, turn=PI / 4), SKIN)


# ------------------------------------------------------------------ the great key, the halo, the stars

def key():
    a, b = arr(7.8, 53.5, 6.6), arr(-8.6, 23.5, 7.6 + 5.2)
    d = unit(b - a)
    nrm = unit(np.cross(np.cross(d, [0, 0, 1]), d))
    side = np.cross(d, nrm)

    def solid(name, piece, colors=GOLD):
        Mesh(name, 'chave').solid(piece, colors)
    solid('Chave haste', tube([a, b], .48, sides=6, up=nrm))
    for t, r in ((0, .95), (.05, .75), (.30, .72), (.56, .72), (.80, .95), (.84, .75)):
        c = a + (b - a) * t
        solid('Chave anel', tube([c - d * .35, c, c + d * .35], [r * .7, r, r * .7], sides=6, up=nrm))
    for u0, u1, l in ((1.8, 2.9, 4.2), (4.0, 5.1, 3.0), (6.2, 7.3, 4.2)):
        solid('Chave dente', slab([a + d * u0, a + d * u1, a + d * u1 + side * l, a + d * u0 + side * l], nrm, .75))
        solid('Chave dente ponta', slab([a + d * (u0 - .25) + side * (l - .8), a + d * (u1 + .25) + side * (l - .8), a + d * (u1 + .25) + side * l, a + d * (u0 - .25) + side * l], nrm, 1.0))
    c = b + d * 4.4
    solid('Chave roda', ring(c, nrm, 4.4, .5, 16, 4, up=d))
    solid('Chave roda 2', ring(c, nrm, 1.75, .3, 8, 4, up=d))
    for k in range(8):
        t = k * PI / 4
        o = d * np.cos(t) + side * np.sin(t)
        if k % 2 == 0:
            solid('Chave raio', tube([c + o * 1.7, c + o * 4.2], .26, sides=4, up=nrm))
        solid('Chave ponta', tube([c + o * 4.7, c + o * 5.2, c + o * 6.2], [.45, .5, .03], sides=4, up=nrm))
    solid('Chave pedra', gem(c, nrm, 1.45, .55, 8), GLOW)


def halo():
    c, n = arr(0, 57.4, 2.6), unit(arr(0, .10, 1))
    Mesh('Aureola', 'halo').solid(ring(c, n, 6.6, .24, 24, 4), GLOW)
    Mesh('Aureola fina', 'halo').solid(ring(c, n, 5.7, .10, 24, 4), GLOW)
    x = arr(1, 0, 0)
    y = np.cross(n, x)
    for k in range(12):
        t = k * PI / 6
        o = x * np.cos(t) + y * np.sin(t)
        l = 2.6 if k % 3 == 0 else 1.4
        Mesh('Aureola raio', 'halo').solid(tube([c + o * 6.5, c + o * 7.0, c + o * (6.9 + l)], [.2, .34, .02], sides=4, up=n), GLOW)


def stars():
    for i, (p, r) in enumerate((((11, 50, -2), 1.0), ((-11.5, 46, -1), 1.3), ((-12.5, 34, -3), .8), ((13, 30, -3), 1.1), ((10.5, 17, -5), .8), ((-10, 12, -5), .7), ((-9.5, 59, 2), .8), ((9, 62, 3), .7))):
        Mesh('Estrela %d' % (i + 1), 'estrelas').solid(star(p, (0, 0, -1), r, 4, .28, .3), GLOW)


def outfit():
    for f in (blouse, corset, bolero, shorts, belts, skirt, legs, boots, arms, key, halo, stars):
        f()
