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

HEAD = [(58.4, .35, .3, .4), (57.9, 1.7, 1.55, 1.9), (56.8, 2.6, 2.55, 3.0), (55.5, 3.0, 2.95, 3.3), (54.1, 3.03, 3.05, 3.2), (52.9, 2.8, 3.02, 2.7), (52.0, 2.25, 2.92, 2.0),
        (51.35, 1.45, 2.75, 1.2), (50.85, .55, 2.45, .3)]
EYE = (1.42, 53.85)
K, SS = 56, 4
FX, FY0, FY1 = 3.3, 50.5, 58.7


def face_chart():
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
            t = i / (n - 1)
            r = (w1 + (w0 - w1) * np.sin(PI * t) ** .8) / 2 * k
            q = p[min(i + 1, n - 1)]
            for f in np.linspace(0, 1, 8):
                cx, cy = at(x + (q[0] - x) * f, y + (q[1] - y) * f)
                d.ellipse([cx - r, cy - r, cx + r, cy + r], fill=rgb(color) + (255,))

    d = ImageDraw.Draw(big)
    # the shade of the fringe on the forehead, blush
    poly(d, [(-3.3, 58.7), (3.3, 58.7), (3.3, 55.0), (2.2, 55.3), (1.2, 55.0), (.3, 55.35), (-.8, 55.0), (-2, 55.35), (-3.3, 55.0)], SKIN[2])
    for s in (1, -1):
        glow = Image.new('RGBA', big.size, (0, 0, 0, 0))
        g = ImageDraw.Draw(glow)
        for i in range(10):
            r = (1 - i / 10)
            x, y = at(s * 1.72, 52.62)
            g.ellipse([x - .62 * r * k, y - .27 * r * k, x + .62 * r * k, y + .27 * r * k], fill=(255, 150, 150, 12 + 12 * i))
        big.alpha_composite(glow)
    d = ImageDraw.Draw(big)
    ink, brown = '#2A2136', '#6A4550'
    for s in (1, -1):
        def e(x, y):
            return (s * (EYE[0] + x), EYE[1] + y)
        up = catmull([(-.90, -.42, 0), (-.84, .10, 0), (-.56, .58, 0), (-.06, .80, 0), (.44, .72, 0), (.80, .36, 0), (.93, -.10, 0)], 24)[:, :2]
        low = catmull([(.93, -.10, 0), (.84, -.48, 0), (.48, -.74, 0), (0, -.80, 0), (-.50, -.74, 0), (-.90, -.42, 0)], 20)[:, :2]
        shape = [at(*e(*q)) for q in np.vstack([up, low])]
        mask = Image.new('L', big.size, 0)
        ImageDraw.Draw(mask).polygon(shape, fill=255)
        inside = Image.new('RGBA', big.size, rgb('#FFFFFF') + (255,))
        q = ImageDraw.Draw(inside)

        def disc(x, y, rx, ry, color, flip=True):
            c = at(*e(x, y)) if flip else at(s * EYE[0] + x, EYE[1] + y)
            q.ellipse([c[0] - rx * k, c[1] - ry * k, c[0] + rx * k, c[1] + ry * k], fill=rgb(color) + (255,))
        disc(0, .0, .72, .84, '#6B3215')
        top, bottom = np.array(rgb('#A9540F')), np.array(rgb('#FFD45A'))
        iris = Image.new('L', big.size, 0)
        cx, cy = at(*e(0, .0))
        ImageDraw.Draw(iris).ellipse([cx - .655 * k, cy - .775 * k, cx + .655 * k, cy + .775 * k], fill=255)
        t = np.clip((np.arange(big.size[1]) - (cy - .71 * k)) / (1.42 * k), 0, 1)[:, None, None]
        # four clean steps, not a blur: the look of the drawing's cels
        t = np.floor(t * 4.999) / 4
        ramp = np.broadcast_to(top + (bottom - top) * t, (big.size[1], big.size[0], 3)).astype(np.uint8)
        inside.paste(Image.fromarray(ramp, 'RGB').convert('RGBA'), (0, 0), iris)
        q = ImageDraw.Draw(inside)
        disc(0, .06, .27, .37, '#3A1820')
        disc(0, -.47, .33, .13, '#FFF0A6')
        # the lid's shade over white and iris
        shade = Image.new('RGBA', big.size, (0, 0, 0, 0))
        ImageDraw.Draw(shade).polygon([at(*e(x, y)) for x, y in np.vstack([up, up[::-1] - [0, .20]])], fill=(70, 50, 110, 90))
        inside.alpha_composite(shade)
        q = ImageDraw.Draw(inside)
        disc(.25, .33, .20, .24, '#FFFFFF', False)
        disc(-.27, -.30, .10, .12, '#FFFFFF', False)
        big.paste(inside, (0, 0), mask)
        d = ImageDraw.Draw(big)
        # the upper lashes: a heavy arch, swept out at the outer corner
        thick = np.interp(np.linspace(0, 1, 24), [0, .2, .5, .8, 1], [.03, .11, .19, .16, .07])
        mid = up.mean(0)
        out = np.array([q0 + (q0 - mid * [1, .3]) / np.linalg.norm(q0 - mid * [1, .3]) * w0 for q0, w0 in zip(up, thick)])
        poly(d, [e(*z) for z in np.vstack([up, out[::-1]])], ink)
        for tip, base in (((1.40, .10), ((.88, .22), (.94, -.02))), ((1.27, .46), ((.80, .50), (.90, .30)))):
            poly(d, [e(*base[0]), e(*tip), e(*base[1])], ink)
        stroke(d, [e(-.34, -.83), e(.1, -.85), (e(.52, -.79)), e(.86, -.52)], .055, .02, ink)
        for a, b, c in (((.48, -.80), (.58, -.77), (.64, -.96)), ((.70, -.68), (.80, -.60), (.96, -.80))):
            poly(d, [e(*a), e(*b), e(*c)], ink)
        stroke(d, [e(-.42, .98), e(0, 1.12), e(.5, 1.03), e(.86, .78)], .035, .01, brown)
        stroke(d, [e(-.78, 1.32), e(-.2, 1.56), e(.45, 1.56), e(1.0, 1.28)], .085, .02, '#8A86B4')
    # nose and mouth
    stroke(d, [(.10, 52.42), (.02, 52.30), (-.10, 52.34)], .05, .02, '#C27F7C')
    stroke(d, [(.42, 51.72), (.2, 51.62), (0, 51.66), (-.2, 51.62), (-.42, 51.72)], .055, .02, '#9C4B55')
    stroke(d, [(.14, 51.46), (0, 51.43), (-.14, 51.46)], .05, .02, '#EFA9A2')
    c = Chart(w, h)
    c.img = big.resize((w, h), Image.LANCZOS)
    CHARTS.append(c)
    return c


def head():
    ys = [58.4, 57.9, 56.8, 55.5, 54.1, 52.9, 52.0, 51.35, 50.85]
    r = lerp_rows(HEAD, ys)
    a = angles(16)
    v = np.stack([around(a, x, f, b, y=y, square=.9) for y, (x, f, b) in zip(ys, r)])
    n = len(a)
    f = grid(len(ys), n, True)
    v = np.vstack([v.reshape(-1, 3), [0, 58.5, 0], [0, 50.8, -1.2]])
    f += [(k, (k + 1) % n, len(v) - 2) for k in range(n)] + [((len(ys) - 1) * n + (k + 1) % n, (len(ys) - 1) * n + k, len(v) - 1) for k in range(n)]
    f = oriented(v, f, 'volume')
    m = Mesh('Cabeca', 'cabeca')
    m.add(v)
    c = face_chart()
    for x in f:
        p = v[list(x)]
        nn = normal(p)
        if nn[2] < -.22:
            m.f.append((x, c, [((FX - q[0]) * K, (FY1 - q[1]) * K) for q in p]))
        else:
            m.f.append((x, swatch(SKIN, max(level_of(nn), 1)), [(2, 2), (6, 2), (6, 6), (2, 6)][:len(x)]))
    for s in (1, -1):
        ear = Mesh('Orelha', 'cabeca')
        ear.solid(([(s * 2.8, 54.5, .1), (s * 3.45, 54.7, .55), (s * 3.3, 53.6, .5), (s * 2.75, 53.0, .1), (s * 2.8, 53.9, .9)], [(0, 1, 2), (0, 2, 3), (1, 4, 2), (0, 4, 1), (2, 4, 3), (0, 3, 4)]), SKIN)
    Mesh('Pescoco', 'pescoco').solid(tube([(0, 47.6, .5), (0, 49.6, .3), (0, 52.3, .15)], [1.6, 1.25, 1.3], sides=8), SKIN)
