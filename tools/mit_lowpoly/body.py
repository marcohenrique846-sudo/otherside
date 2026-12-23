"""Her figure, after Marco's croquis (1 unit = 20 px of it): the measures everything else is cut on, and the face with its eyes."""
import numpy as np
from PIL import Image, ImageDraw

from low import CHARTS, PI, Chart, Mesh, arr, catmull, grid, lerp_rows, level_of, normal, oriented, rgb, sheet, swatch, tube

HAIR = ('#FFFFFF', '#F4F5FF', '#CDD1F6', '#A6A9E2')
GOLD = ('#FFF3B4', '#F7CB55', '#D3983C', '#9C6433')
BLACK = ('#5D6080', '#373950', '#28293E', '#1B1C2E')
BLUE = ('#C6E8FF', '#93C9F7', '#6CA1E2', '#5079C2')
DEEP = ('#5F8ADB', '#4166BC', '#304C9C', '#253C80')
WHITE = ('#FFFFFF', '#F7F8FF', '#D6DAF4', '#B1B6E0')
SKIN = ('#FFF0E4', '#FFE2D2', '#F3C2B6', '#DDA3A4')
GLOW = ('#E6FFFF', '#97F5F6', '#69DEEC', '#48C0DC')

#        y    half width  front  back
TORSO = [(49.3, 1.5, 1.25, 1.6), (48.4, 3.1, 1.6, 2.0), (47.4, 4.9, 2.1, 2.3), (45.6, 5.0, 2.85, 2.5), (43.9, 4.85, 3.4, 2.35), (42.3, 4.3, 3.0, 2.2),
         (40.5, 3.5, 2.25, 2.0), (38.6, 3.1, 2.0, 1.85), (36.8, 4.0, 2.2, 2.3), (34.6, 5.3, 2.5, 3.0), (32.5, 6.1, 2.7, 3.35), (30.5, 6.4, 2.7, 3.3)]
#       y    rx    rz    cx    cz
LEG = [(31.5, 3.2, 3.05, 3.15, .25), (29, 3.2, 3.05, 3.1, .15), (26.5, 2.85, 2.8, 2.9, 0), (24, 2.35, 2.4, 2.6, -.1), (21.6, 1.85, 1.95, 2.35, -.2), (19.4, 1.75, 1.9, 2.25, .1),
       (16.2, 1.95, 2.1, 2.2, .45), (12, 1.5, 1.65, 2.05, .4), (8, 1.15, 1.3, 1.95, .3), (4.5, 1.1, 1.35, 1.9, .3)]
#       y    r
ARM = [(47.6, 1.45), (45.5, 1.35), (42, 1.15), (39, .95), (36.5, 1.05), (33.5, .88), (30.6, .66)]
ARM_X = 5.65
SIDES = (('D', 1), ('E', -1))  # her right is +X


def angles(n):
    return np.linspace(-PI, PI, n, endpoint=False)


def around(a, rx, zf, zb, cx=0.0, cz=0.0, y=0.0, square=.86):
    """Points round a section; square < 1 makes it fuller than an ellipse."""
    a = np.asarray(a, float)
    s, c = np.sin(a), np.cos(a)
    s, c = np.sign(s) * np.abs(s) ** square, np.sign(c) * np.abs(c) ** square
    return np.stack([cx - s * rx, np.broadcast_to(y, a.shape).astype(float), cz - np.where(c > 0, c * zf, c * zb)], -1)


def torso(ys, a, off=0.0):
    r = lerp_rows(TORSO, ys)
    return np.stack([around(a, x + off, f + off, b + off, y=y) for y, (x, f, b) in zip(ys, r)])


def leg(ys, a, side, off=0.0):
    r = lerp_rows(LEG, ys)
    return np.stack([around(a, x + off, z + off, z + off, side * cx, cz, y, .95) for y, (x, z, cx, cz) in zip(ys, r)])


def arm(ys, a, side, off=0.0):
    r = lerp_rows(ARM, ys)[:, 0]
    return np.stack([around(a, q + off, q + off, q + off, side * ARM_X, 0, y, 1) for y, q in zip(ys, r)])


# ------------------------------------------------------------------ the head
# After Marco's two bases: a wide round skull, the cheeks running down to a small pointed chin, a small nose in relief,
# the eyes in shallow sockets, ears between the eyes and the nose.

#        y    half width front  back
HEAD = [(58.55, .5, .5, .6), (58.25, 1.35, 1.3, 1.55), (57.6, 2.15, 2.05, 2.5), (56.8, 2.72, 2.6, 3.1), (55.9, 3.02, 2.98, 3.4), (55.1, 3.10, 3.12, 3.45), (54.5, 3.08, 3.14, 3.4),
        (53.9, 3.0, 3.12, 3.2), (53.4, 2.86, 3.1, 2.9), (53.0, 2.70, 3.08, 2.6), (52.7, 2.55, 3.07, 2.35), (52.35, 2.34, 3.05, 2.05), (52.0, 2.08, 3.04, 1.75), (51.65, 1.76, 3.03, 1.4),
        (51.3, 1.40, 3.0, 1.0), (50.95, 1.0, 2.95, .5), (50.6, .58, 2.86, -.2), (50.35, .22, 2.7, -1.2)]
COLS = [0, .085, .2, .36, .54, .74, .96, 1.2, 1.48, 1.85, 2.35]
EYE = (1.46, 53.75)
K, SS = 56, 3
FX, FY0, FY1 = 3.3, 50.0, 58.8


def relief(x, y):
    """How far the face stands out (-) or in (+) at a place seen from the front."""
    def hill(cx, cy, rx, ry):
        return np.exp(-((np.abs(x) - cx) / rx) ** 2 - ((y - cy) / ry) ** 2)
    return (-.40 * hill(0, 52.72, .21, .27) - .15 * hill(0, 53.4, .24, .75) + .16 * hill(1.45, 53.85, .75, .6) - .07 * hill(1.5, 52.4, .7, .5)
            - .10 * hill(0, 51.72, .5, .22) + .08 * hill(0, 51.3, .45, .18) - .10 * hill(0, 50.7, .4, .3) + .05 * hill(0, 52.2, .3, .16))


def face_places(ys, a):
    r = lerp_rows(HEAD, ys)
    v = np.stack([around(a, x, f, b, y=y, square=.93) for y, (x, f, b) in zip(ys, r)])
    front = np.clip(np.cos(a) * 1.6, 0, 1)[None]
    v[:, :, 2] += relief(v[:, :, 0], v[:, :, 1]) * front
    return v


def face_chart(closed=False, talking=False):
    """The face as seen from the front; closed / talking: the ones the lids and the open mouth wear."""
    w, h = int(2 * FX * K), int((FY1 - FY0) * K)
    big = Image.new('RGBA', (w * SS, h * SS), rgb(SKIN[1]) + (255,))
    k = K * SS

    def at(x, y):
        return ((FX - x) * k, (FY1 - y) * k)

    def poly(d, pts, color):
        d.polygon([at(*q) for q in pts], fill=rgb(color) + (255,))

    def stroke(d, pts, w0, w1, color, n=30):
        """A brush stroke, w0 wide at its middle, w1 at its ends."""
        p = catmull([(x, y, 0) for x, y in pts], n)[:, :2]
        for i, (x, y) in enumerate(p):
            r = (w1 + (w0 - w1) * np.sin(PI * i / (n - 1)) ** .8) / 2 * k
            q = p[min(i + 1, n - 1)]
            for f in np.linspace(0, 1, 8):
                cx, cy = at(x + (q[0] - x) * f, y + (q[1] - y) * f)
                d.ellipse([cx - r, cy - r, cx + r, cy + r], fill=rgb(color) + (255,))

    d = ImageDraw.Draw(big)
    # the fringe's shade on the forehead
    poly(d, [(-3.3, 58.8), (3.3, 58.8), (3.3, 55.35), (2.2, 55.55), (1.2, 55.3), (.3, 55.6), (-.8, 55.3), (-2, 55.6), (-3.3, 55.35)], SKIN[2])
    for s in (1, -1):
        glow = Image.new('RGBA', big.size, (0, 0, 0, 0))
        g = ImageDraw.Draw(glow)
        for i in range(10):
            r = 1 - i / 10
            x, y = at(s * 1.75, 52.55)
            g.ellipse([x - .55 * r * k, y - .24 * r * k, x + .55 * r * k, y + .24 * r * k], fill=(255, 140, 140, 10 + 10 * i))
        big.alpha_composite(glow)
    d = ImageDraw.Draw(big)
    ink, brown = '#2A2136', '#7A5058'
    for s in (1, -1):
        def e(x, y):
            return (s * (EYE[0] + x), EYE[1] + y)
        if closed:
            stroke(d, [e(-.88, -.20), e(-.45, -.48), e(.1, -.56), e(.6, -.42), e(1.0, -.12)], .17, .05, ink)
            for a, b, c in (((.30, -.52), (.46, -.46), (.52, -.78)), ((.60, -.44), (.76, -.34), (.90, -.62)), ((.84, -.28), (.96, -.14), (1.22, -.32))):
                poly(d, [e(*a), e(*b), e(*c)], ink)
            stroke(d, [e(-.5, .02), e(.05, -.06), e(.6, .06)], .035, .01, brown)
        else:
            up = catmull([(-.92, -.36, 0), (-.80, .12, 0), (-.50, .50, 0), (0, .69, 0), (.50, .60, 0), (.86, .26, 0), (1.02, -.14, 0)], 24)[:, :2]
            low = catmull([(1.02, -.14, 0), (.86, -.50, 0), (.48, -.71, 0), (0, -.76, 0), (-.52, -.68, 0), (-.92, -.36, 0)], 20)[:, :2]
            mask = Image.new('L', big.size, 0)
            ImageDraw.Draw(mask).polygon([at(*e(*q)) for q in np.vstack([up, low])], fill=255)
            inside = Image.new('RGBA', big.size, rgb('#FFFFFF') + (255,))
            q = ImageDraw.Draw(inside)
            cx, cy = at(*e(-.02, 0))

            def disc(x, y, rx, ry, color):
                q.ellipse([cx - (x + rx) * k, cy - (y + ry) * k, cx - (x - rx) * k, cy - (y - ry) * k], fill=rgb(color) + (255,))
            # rings and rays, as in the base: dark rim, amber with lighter spokes, a light bowl below, the pupil
            disc(0, 0, .70, .77, '#5A2A16')
            disc(0, 0, .635, .705, '#C8701A')
            disc(0, -.05, .60, .63, '#E8982A')
            for j in range(28):
                t = 2 * PI * j / 28
                g0, g1 = (.34, .60) if j % 2 else (.34, .52)
                c0, s0 = np.cos(t), np.sin(t)
                q.line([(cx + c0 * g0 * k, cy + (s0 * g0 * 1.08 + .03) * k), (cx + c0 * g1 * k, cy + (s0 * g1 * 1.05 + .03) * k)],
                       fill=rgb('#FFD866' if s0 > .15 else '#F0AE3C' if s0 > -.35 else '#A9540F') + (255,), width=int(.045 * k))
            q.chord([cx - .60 * k, cy - .66 * k, cx + .60 * k, cy + .66 * k], 200, 340, fill=rgb('#A24F12') + (255,))
            q.chord([cx - .56 * k, cy - .62 * k, cx + .56 * k, cy + .64 * k], 38, 142, fill=rgb('#FFE07A') + (255,))
            disc(0, 0, .31, .36, '#2B1220')
            shade = Image.new('RGBA', big.size, (0, 0, 0, 0))
            ImageDraw.Draw(shade).polygon([at(*e(x, y)) for x, y in np.vstack([up, up[::-1] - [0, .20]])], fill=(70, 50, 110, 95))
            inside.alpha_composite(shade)
            q = ImageDraw.Draw(inside)
            disc(.25, .30, .20, .22, '#FFFFFF')
            disc(-.28, -.30, .11, .12, '#FFFFFF')
            disc(-.30, .16, .055, .06, '#FFFFFF')
            big.paste(inside, (0, 0), mask)
            d = ImageDraw.Draw(big)
            # a heavy upper lash, winged; a fine lower line
            thick = np.interp(np.linspace(0, 1, 24), [0, .2, .5, .8, 1], [.03, .12, .20, .20, .12])
            mid = up.mean(0) * [1, .2]
            out = np.array([q0 + (q0 - mid) / np.linalg.norm(q0 - mid) * w0 for q0, w0 in zip(up, thick)])
            poly(d, [e(*z) for z in np.vstack([up, out[::-1]])], ink)
            for tip, base in (((1.42, .22), ((.92, .30), (1.02, -.14))), ((1.26, .56), ((.78, .52), (.98, .22))), ((1.0, .80), ((.52, .74), (.76, .50)))):
                poly(d, [e(*base[0]), e(*tip), e(*base[1])], ink)
            stroke(d, [e(-.45, -.74), e(.05, -.80), e(.50, -.75), e(.92, -.44)], .055, .015, ink)
            for a, b, c in (((.50, -.76), (.60, -.72), (.68, -.92)), ((.72, -.64), (.82, -.55), (.97, -.74))):
                poly(d, [e(*a), e(*b), e(*c)], ink)
            stroke(d, [e(-.50, .80), e(0, .98), e(.5, .92), e(.88, .66)], .04, .01, brown)
        stroke(d, [e(-.80, 1.20), e(-.2, 1.40), e(.45, 1.40), e(1.05, 1.12)], .11, .02, '#8D88BC')
    # the nose: a touch of shade under its tip and a light on it
    stroke(d, [(.16, 52.50), (0, 52.42), (-.16, 52.50)], .06, .02, '#D08F88')
    stroke(d, [(.02, 52.86), (.02, 52.98)], .09, .05, '#FFF6EE')
    if talking:
        lip = catmull([(.46, 51.80, 0), (.2, 51.86, 0), (0, 51.82, 0), (-.2, 51.86, 0), (-.46, 51.80, 0), (-.30, 51.42, 0), (0, 51.28, 0), (.30, 51.42, 0), (.46, 51.80, 0)], 40)[:, :2]
        poly(d, lip, '#8E3A48')
        poly(d, [(.36, 51.81), (-.36, 51.81), (-.30, 51.70), (.30, 51.70)], '#FFFFFF')
        poly(d, [(.24, 51.44), (0, 51.52), (-.24, 51.44), (0, 51.31)], '#F0888C')
        stroke(d, [tuple(z) for z in lip[::4]] + [tuple(lip[0])], .04, .04, '#7A3440')
    else:
        poly(d, catmull([(.40, 51.74, 0), (.14, 51.84, 0), (0, 51.79, 0), (-.14, 51.84, 0), (-.40, 51.74, 0), (0, 51.69, 0), (.40, 51.74, 0)], 30)[:, :2], '#EFA59E')
        poly(d, catmull([(.36, 51.73, 0), (0, 51.69, 0), (-.36, 51.73, 0), (-.18, 51.55, 0), (0, 51.52, 0), (.18, 51.55, 0), (.36, 51.73, 0)], 30)[:, :2], '#F6B8AE')
        stroke(d, [(.50, 51.82), (.3, 51.72), (0, 51.69), (-.3, 51.72), (-.50, 51.82)], .055, .02, '#9C4B55')
    c = Chart(w, h)
    c.img = big.resize((w, h), Image.LANCZOS)
    CHARTS.append(c)
    return c


def face_uv(p):
    return [((FX - q[0]) * K, (FY1 - q[1]) * K) for q in p]


def mask_piece(name, group, chart, x0, x1, y0, y1, n, m, inside=.45):
    """A piece of the face with another painting, waiting inside the head: an animation brings it out for a moment."""
    ys = np.linspace(y1, y0, m)
    v = []
    for y in ys:
        rx, zf, zb = lerp_rows(HEAD, [y])[0]
        xs = np.clip(np.linspace(x0, x1, n), -rx * .965, rx * .965)
        a = -np.sign(xs) * np.arcsin(np.clip(np.abs(xs) / rx, 0, .999) ** (1 / .93))
        q = face_places([y], a)[0]
        v.append(q + [0, 0, inside])
    v = np.array(v).reshape(-1, 3)
    mesh = Mesh(name, group)
    mesh.add(v)
    for x in oriented(v, grid(m, n, False), None):
        x = x if normal(v[list(x)])[2] < 0 else x[::-1]
        mesh.f.append((x, chart, face_uv(v[list(x)])))


def head():
    ys = [r[0] for r in HEAD]
    a = np.array([-PI] + [-x for x in COLS[:0:-1]] + COLS)
    n = len(a)
    v = face_places(ys, a)
    f = grid(len(ys), n, True)
    v = np.vstack([v.reshape(-1, 3), [0, 58.65, .05], [0, 50.4, -2.0]])
    f += [(k, (k + 1) % n, len(v) - 2) for k in range(n)] + [((len(ys) - 1) * n + (k + 1) % n, (len(ys) - 1) * n + k, len(v) - 1) for k in range(n)]
    f = oriented(v, f, 'volume')
    m = Mesh('Cabeca', 'cabeca')
    m.add(v)
    c = face_chart()
    for x in f:
        p = v[list(x)]
        nn = normal(p)
        if nn[2] < -.30 and nn[1] > -.80:
            m.f.append((x, c, face_uv(p)))
        else:
            m.f.append((x, swatch(SKIN, 2 if nn[1] < -.45 and p[:, 2].mean() > -1.7 else 1), [(2, 2), (6, 2), (6, 6), (2, 6)][:len(x)]))
    shut = face_chart(closed=True)
    for s in (1, -1):
        mask_piece('Palpebra', 'palpebras', shut, s * (EYE[0] - 1.02), s * (EYE[0] + 1.5), 52.74, 54.82, 9, 6)
    mask_piece('Boca aberta', 'boca', face_chart(talking=True), -.62, .62, 51.15, 51.98, 7, 6)
    for s in (1, -1):  # ears: a rim, a hollow, a lobe
        rim = np.array([(2.85, 54.35, .1), (3.25, 54.75, .35), (3.62, 54.6, .62), (3.62, 53.9, .60), (3.35, 53.2, .38), (2.95, 52.75, .1), (2.75, 53.3, .0)]) * [s, 1, 1]
        c0 = rim.mean(0)
        hollow = c0 + (rim - c0) * .58 + [0, 0, .12]
        back = c0 + (rim - c0) * .7 + [0, 0, .5]
        k = len(rim)
        v2 = np.vstack([hollow, rim, back, hollow.mean(0)[None]])
        faces = [(j, (j + 1) % k, 3 * k) for j in range(k)] + [(j, (j + 1) % k, k + (j + 1) % k, k + j) for j in range(k)]
        faces += [(k + j, k + (j + 1) % k, 2 * k + (j + 1) % k, 2 * k + j) for j in range(k)]
        Mesh('Orelha', 'cabeca').solid((v2, faces), SKIN, level=lambda q: 2 if q[2] > -.2 and q[1] < .3 else 1)
    Mesh('Pescoco', 'pescoco').solid(tube([(0, 47.6, .5), (0, 49.6, .3), (0, 52.3, .15)], [1.6, 1.22, 1.25], sides=10), SKIN)


def skin():
    """The bare shoulders: the top of the trunk and the round of the arms."""
    sheet('Ombros', 'tronco', torso(np.array([49.5, 49.0, 48.4, 47.8, 47.2, 46.2, 45.0]), angles(16)), lambda p: [
        p.line([(p.u(s * .28), p.v(48.55)), (p.u(s * .75), p.v(48.25)), (p.u(s * 1.15), p.v(48.2))], .10, SKIN[2]) for s in (1, -1)], SKIN[1], density=14)
