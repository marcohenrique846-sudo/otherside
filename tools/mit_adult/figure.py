"""The grown Mit after the sheet Marco sent (five views, 1344 x 756): her measures, face, hair and skin.

1 unit = 10 px of that sheet; the ground is its line y = 702 and her middle its x = 150 (first view). Charts of the front are painted in the
places of two enlargements of it: face_at (6 x, from 90,50) and body_at (5 x, from 60,200)."""
import numpy as np
from PIL import Image, ImageDraw

from cel import blade, sheet, solid
from low import CHARTS, PI, Chart, Mesh, arr, catmull, gem, grid, lerp_rows, oriented, rgb, star, tube, unit

SKIN = ('#FFF4EC', '#FDE8DE', '#F6CDC4', '#E2A9A6')
HAIR = ('#FFFFFF', '#F6F6FF', '#D3D3F5', '#B5B2E8')
TIPS = ('#E4E3FC', '#CFCDF5', '#B4B0EA', '#9C97DD')
BLACK = ('#3A3949', '#2A2836', '#1C1A27', '#13111C')
CYAN = ('#C9FBFF', '#69E3FE', '#36B8E6', '#1C8FC9')
SOCK, BAND = '#4B4149', '#262532'

#        y    half  front  back   (places along z, measured in the front and the side view)
TORSO = [(48.9, 1.6, -.95, 2.15), (48.4, 1.95, -1.0, 2.3), (48.0, 3.1, -1.2, 2.45), (47.5, 4.3, -1.6, 2.7), (46.9, 4.75, -2.1, 2.9), (46.2, 4.75, -2.65, 3.0), (45.4, 4.6, -3.4, 3.0), (44.7, 4.45, -4.45, 3.0), (44.0, 4.35, -5.25, 3.0),
         (43.3, 4.3, -6.0, 2.95), (42.6, 4.3, -6.22, 2.9), (41.8, 4.2, -6.0, 2.8), (41.0, 3.85, -5.2, 2.7), (40.3, 3.6, -4.45, 2.6), (39.4, 3.47, -4.25, 2.5), (38.4, 3.5, -4.3, 2.45), (37.4, 3.7, -4.35, 2.5),
         (36.4, 3.95, -4.5, 2.7), (35.2, 4.25, -4.7, 3.0), (33.5, 4.55, -4.6, 3.3), (31.5, 4.75, -4.0, 3.4), (30.0, 4.75, -3.4, 3.3)]
#       y    half  middle front back
LEG = [(31, 2.35, 2.4, -3.0, 2.7), (27.5, 2.25, 2.42, -3.0, 2.5), (24.5, 2.12, 2.43, -2.98, 2.3), (22.5, 2.05, 2.43, -2.92, 2.2), (20.8, 1.92, 2.41, -2.82, 2.05), (19.2, 1.80, 2.38, -2.68, 1.85), (18.0, 1.80, 2.42, -2.55, 1.7),
       (17.0, 1.88, 2.5, -2.3, 1.65), (15.8, 1.90, 2.52, -1.98, 1.75), (14.4, 1.85, 2.5, -1.75, 1.9), (13.0, 1.72, 2.46, -1.6, 1.92), (11.6, 1.56, 2.4, -1.5, 1.85), (10.2, 1.41, 2.32, -1.42, 1.68), (8.6, 1.28, 2.27, -1.35, 1.48),
       (7.2, 1.16, 2.24, -1.3, 1.34), (5.9, 1.13, 2.23, -1.32, 1.3), (4.6, 1.2, 2.24, -1.5, 1.4)]
SIDES = (('D', 1), ('E', -1))  # her right is +X


def angles(n):
    return np.linspace(-PI, PI, n, endpoint=False)


def around(a, rx, zf, zb, cx=0.0, cz=0.0, y=0.0, square=.9):
    a = np.asarray(a, float)
    s, c = np.sin(a), np.cos(a)
    s, c = np.sign(s) * np.abs(s) ** square, np.sign(c) * np.abs(c) ** square
    return np.stack([cx - s * rx, np.broadcast_to(y, a.shape).astype(float), cz - np.where(c > 0, c * zf, c * zb)], -1)


def section(a, half, front, back, y, cx=0.0, square=.97):
    """A round through measured places: its middle between front and back."""
    z = np.clip(.7, front + .2, back - .2) if np.isscalar(front) else .7
    return around(a, half, z - front, back - z, cx, z, y, square)


def torso(ys, a, off=0.0):
    ys = np.asarray(ys, float)
    v = np.stack([section(a, x + off, f - off, b + off, y) for y, (x, f, b) in zip(ys, lerp_rows(TORSO, ys))])
    # the fold between two soft rounds
    lift = np.exp(-((ys[:, None] - 42.9) / 1.5) ** 2)
    v[:, :, 2] -= lift * (.12 * np.exp(-((np.abs(a) - .42) / .28) ** 2) - .55 * np.exp(-(a / .15) ** 2)) * (np.cos(a) > 0)
    return v


def leg(ys, a, side, off=0.0):
    out = []
    for y, (x, c, f, b) in zip(ys, lerp_rows(LEG, ys)):
        z = (f + b) / 2
        out.append(around(a, x + off, z - f + off, b - z + off, side * c, z, y, .92))
    return np.stack(out)


# ------------------------------------------------------------------ the face

CZ = .7
#        y     half   front   back   (front and back along z)
HEAD = [(58.6, .5, -.2, 1.5), (58.2, 1.7, -1.1, 2.8), (57.2, 2.75, -2.05, 4.0), (56.0, 3.3, -2.6, 4.6), (54.9, 3.5, -2.86, 4.7), (54.0, 3.52, -2.94, 4.5), (53.2, 3.48, -2.94, 4.1), (52.5, 3.36, -2.98, 3.6), (51.9, 3.16, -3.1, 3.1),
        (51.35, 2.9, -3.22, 2.7), (50.85, 2.54, -3.2, 2.3), (50.4, 2.12, -3.06, 1.9), (50.0, 1.55, -2.92, 1.5), (49.72, 1.0, -2.78, 1.1), (49.5, .42, -2.58, .6)]
COLS = [0, .07, .16, .28, .42, .58, .76, .96, 1.2, 1.48, 1.85, 2.4]
K, SS, FX, FY0, FY1, MID = 56, 3, 3.7, 49.2, 58.7, 150.65


def relief(x, y):
    def hill(cx, cy, rx, ry):
        return np.exp(-((np.abs(x) - cx) / rx) ** 2 - ((y - cy) / ry) ** 2)
    return (-.56 * hill(0, 51.78, .27, .30) - .22 * hill(0, 52.35, .24, .5) + .10 * hill(1.7, 52.7, .75, .55) - .05 * hill(1.7, 51.2, .8, .5) - .10 * hill(0, 50.75, .5, .16) + .07 * hill(0, 50.55, .4, .10)
            - .06 * hill(0, 50.35, .5, .12) - .08 * hill(0, 49.75, .45, .25))


def face_places(ys, a):
    v = np.stack([around(a, x, CZ - f, b - CZ, y=y, cz=CZ, square=.90) for y, (x, f, b) in zip(ys, lerp_rows(HEAD, ys))])
    v[:, :, 2] += relief(v[:, :, 0], v[:, :, 1]) * np.clip(np.cos(a) * 1.6, 0, 1)[None]
    return v


def sheet_at(px, py):
    """A place of the front view."""
    return (MID - px) / 10, (702 - py) / 10


_face = {}


def face_skin():
    """Her bare face as drawn, the places under hair and eyes filled from the skin around them."""
    if 'skin' not in _face:
        from tracing import fill, trace
        w, h = int(2 * FX * K), int((FY1 - FY0) * K)
        x, y = FX - (np.arange(w) + .5) / K, FY1 - (np.arange(h) + .5) / K
        p = np.zeros((h, w, 3))
        p[..., 0], p[..., 1] = x[None] + .065, y[:, None]
        n = np.zeros_like(p)
        n[..., 2] = -1
        eyes = {0: [[(117, 161), (142.5, 160), (142.5, 173), (139, 181), (119, 181)], [(159, 160), (185, 160), (185, 181), (162, 181), (159, 174)], [(144, 192), (157, 192), (157, 199), (144, 199)], [(148, 176), (153, 176), (153, 182), (148, 182)],
                    [(128, 150), (143, 150), (143, 158), (128, 158)], [(157, 152), (184, 152), (184, 165), (157, 159.5)]]}
        c, ok, _ = trace(p, n, 'skin', (0,), eyes, thin=5, mirror='all')
        # the rosy shade under the fringe, wide and soft, is painted; only what lies below the eyes is taken over
        c = fill(c, ok & (y[:, None] < 52.2) & (y[:, None] > 49.35))
        rose = np.array([250, 214, 205], np.float32)
        t = np.clip((y[:, None] - 53.6) / .5, 0, 1)[..., None]
        c = np.where(y[:, None, None] > 52.2, np.array([252, 231, 221], np.float32) * (1 - t) + rose * t, c)
        soft = Image.fromarray(np.clip(c, 0, 255).astype(np.uint8)).resize((w // 6, h // 6), Image.BOX).resize((w, h), Image.BICUBIC)
        _face['skin'] = soft
    return _face['skin']


def face_chart(closed=False, talking=False):
    skin = face_skin()
    w, h = skin.size
    big = skin.resize((w * SS, h * SS), Image.BICUBIC).convert('RGBA')
    k = K * SS

    def at(px, py):
        x, y = sheet_at(px, py)
        return (FX - x) * k, (FY1 - y) * k

    def e(x, y):
        """A place of the enlargement of her eyes."""
        return 112 + x / 19.74, 150 + (y + 150) / 19.74
    d = ImageDraw.Draw(big)

    def poly(pts, color, to=None):
        (to or d).polygon([at(*q) for q in pts], fill=(rgb(color) if isinstance(color, str) else color) + (255,))

    def curve(pts, n=24):
        return catmull([(x, y, 0) for x, y in pts], n)[:, :2]

    def stroke(pts, w0, w1, color, n=30, to=None):
        """w0 at its middle, w1 at its ends, in pixels of the sheet."""
        p = curve(pts, n)
        for i in range(n - 1):
            for t in np.linspace(0, 1, 8):
                q = p[i] + (p[i + 1] - p[i]) * t
                r = (w1 + (w0 - w1) * np.sin(PI * (i + t) / (n - 1)) ** .8) / 2 * k / 10
                x, y = at(*q)
                (to or d).ellipse([x - r, y - r, x + r, y + r], fill=rgb(color) + (255,))
    ink = '#0E0A0C'
    for s in (1, -1):
        def m(q):
            return [e(763.5 - s * (763.5 - x), y) for x, y in q]
        if closed:
            stroke(m([(170, 330), (260, 375), (370, 392), (480, 372), (560, 335)]), 1.5, .7, ink)
            stroke(m([(200, 350), (175, 385)]), .8, .3, ink)
            stroke(m([(250, 378), (232, 412)]), .8, .3, ink)
            continue
        white = np.vstack([curve(m([(172, 192), (260, 180), (430, 178), (566, 186)])), curve(m([(566, 190), (556, 300), (520, 402), (430, 436), (320, 428), (238, 392), (196, 320), (176, 230), (170, 196)]))])
        mask = Image.new('L', big.size, 0)
        ImageDraw.Draw(mask).polygon([at(*q) for q in white], fill=255)
        inner = Image.new('RGBA', big.size, rgb('#FFFEFA') + (255,))
        q = ImageDraw.Draw(inner)

        def oval(cx, cy, rx, ry, color, power=2.0):
            t = np.linspace(0, 2 * PI, 60)
            f = lambda z: np.sign(z) * np.abs(z) ** (2 / power)  # noqa: E731
            poly(m([(cx + rx * a, cy + ry * b) for a, b in zip(f(np.cos(t)), f(np.sin(t)))]), color, q)
        # a pale yellow iris without an outline, deeper on its outer side, cream where it meets the nose
        for i in range(12):
            t = i / 11
            c = np.array(rgb('#FFFCEB')) * (1 - t) + np.array(rgb('#F9F2C2')) * t
            oval(430, 318, 106 - 18 * t, 118 - 10 * t, tuple(int(z) for z in c), 2.6)
        for i in range(8):
            t = i / 7
            c = np.array(rgb('#F9F2C2')) * (1 - t) + np.array(rgb('#EDE096')) * t
            oval(376 - 6 * t, 300, 44 - 20 * t, 96 - 26 * t, tuple(int(z) for z in c), 2.4)
        oval(478, 335, 40, 84, '#FBF3BE', 2.2)
        oval(445, 320, 52, 82, '#3A1D10', 2.4)
        oval(443, 320, 47, 78, '#160907', 2.4)
        oval(462, 294, 15, 25, '#6B4124')
        oval(463, 290, 8, 13, '#A67A45')
        oval(432, 352, 9, 16, '#3B2013')
        # the lid's own shade
        lay = Image.new('RGBA', big.size, (0, 0, 0, 0))
        ImageDraw.Draw(lay).polygon([at(*z) for z in m([(140, 150), (600, 150), (600, 214), (430, 206), (250, 210), (140, 226)])], fill=(120, 112, 150, 90))
        inner.alpha_composite(lay)
        big.paste(inner, (0, 0), mask)
        d = ImageDraw.Draw(big)
        # the heavy flat lid with a step near its outer end, two loose lashes
        poly(np.vstack([curve(m([(150, 176), (190, 176), (232, 174), (262, 150), (345, 136), (455, 152), (586, 176)]), 40), curve(m([(586, 186), (470, 188), (350, 186), (258, 190), (222, 204), (160, 200), (150, 176)]), 40)]), ink)
        stroke(m([(166, 252), (186, 276), (212, 302)]), 1.35, .5, ink)
        stroke(m([(230, 368), (282, 390), (342, 399)]), 1.25, .55, ink)
    stroke([(131.5, 155), (136.5, 153.8), (141, 155.4)], .95, .5, '#A57A80')
    stroke([(158.6, 156.4), (166, 155.0), (173.5, 156.6), (180, 159.6)], .95, .4, '#A57A80')
    stroke([(150.6, 178.0), (150.8, 179.4)], .75, .45, '#B98A7C')
    stroke([(149.6, 180.6), (151.6, 180.5)], .3, .1, '#E9BFAE')
    if talking:
        lip = np.vstack([curve([(146.6, 195.0), (150.7, 194.4), (154.8, 195.0)]), curve([(154.2, 197.0), (150.7, 200.0), (147.2, 197.0)])])
        poly(lip, '#7E3442')
        poly([(147.9, 195.0), (153.5, 195.0), (152.9, 195.9), (148.5, 195.9)], '#FFFFFF')
        poly([(148.6, 198.2), (150.7, 197.3), (152.8, 198.2), (150.7, 199.6)], '#EC8A8C')
    else:
        stroke([(146.3, 195.6), (149, 195.35), (152, 195.4), (155.1, 195.5)], .62, .4, '#94807E')
        stroke([(149.2, 198.3), (150.8, 198.6), (152.4, 198.3)], .3, .12, '#EBC4B4')
    c = Chart(w, h)
    c.img = big.resize((w, h), Image.LANCZOS)
    CHARTS.append(c)
    return c


def face_uv(p):
    return [((FX - q[0]) * K, (FY1 - q[1]) * K) for q in p]


def patch(name, group, chart, box, n, m, inside=.45):
    """A piece of the face with another painting, waiting inside the head for the animations."""
    (x0, y1), (x1, y0) = sheet_at(box[0], box[1]), sheet_at(box[2], box[3])
    v = []
    for y in np.linspace(y1, y0, m):
        rx = lerp_rows(HEAD, [y])[0][0]
        xs = np.clip(np.linspace(x0, x1, n), -rx * .97, rx * .97)
        v.append(face_places([y], -np.sign(xs) * np.arcsin((np.abs(xs) / rx) ** (1 / .90)))[0] + [0, 0, inside])
    v = np.array(v).reshape(-1, 3)
    mesh = Mesh(name, group)
    mesh.add(v)
    for x in grid(m, n, False):
        p = v[list(x)]
        x = x if np.cross(p[1] - p[0], p[2] - p[0])[2] < 0 else x[::-1]
        mesh.f.append((x, chart, face_uv(v[list(x)])))


def head():
    ys = [r[0] for r in HEAD]
    a = np.array([-PI] + [-x for x in COLS[:0:-1]] + COLS)
    n = len(a)
    v = face_places(ys, a)
    v = np.vstack([v.reshape(-1, 3), [0, 58.7, CZ], [0, 49.7, -.9]])
    f = grid(len(ys), n, True) + [(k, (k + 1) % n, len(v) - 2) for k in range(n)] + [((len(ys) - 1) * n + (k + 1) % n, (len(ys) - 1) * n + k, len(v) - 1) for k in range(n)]
    f = oriented(v, f, 'volume')
    c = face_chart()
    m = Mesh('Cabeca', 'cabeca')
    m.add(v)
    rest = []
    for x in f:
        p = v[list(x)]
        nn = unit(np.cross(p[1] - p[0], p[2] - p[0]) + (np.cross(p[2] - p[0], p[3] - p[0]) if len(p) == 4 else 0))
        if nn[2] < -.12:
            m.f.append((x, c, face_uv(p)))
        else:
            rest.append(x)
    solid('', '', (v, rest), ('#FFF4EC', '#FBE3D8', '#F6CDC4', '#E2A9A6'), None, light=lambda q: np.full(np.asarray(q).shape[:-1], .7), mesh=m)
    shut = face_chart(closed=True)
    patch('Palpebra D', 'palpebras', shut, (119, 160.5, 142.5, 175.5), 8, 6)
    patch('Palpebra E', 'palpebras', shut, (158.8, 160.5, 182.3, 175.5), 8, 6)
    patch('Boca aberta', 'boca', face_chart(talking=True), (145, 192.5, 156.4, 202), 6, 5)
    for s in (1, -1):
        rim = np.array([(3.1, 53.6, .5), (3.6, 53.9, .8), (3.9, 53.5, 1.1), (3.8, 52.7, 1.0), (3.45, 52.0, .7), (3.05, 51.8, .5)]) * [s, 1, 1]
        back = rim.mean(0) + (rim - rim.mean(0)) * .6 + [0, 0, .5]
        k = len(rim)
        solid('Orelha', 'cabeca', (np.vstack([rim, back, rim.mean(0) + [0, 0, .15]]), [(j, (j + 1) % k, 2 * k) for j in range(k)] + [(j, (j + 1) % k, k + (j + 1) % k, k + j) for j in range(k)]), SKIN)
    # neck and choker

    def under(c, q):  # at the sides the collar hides what is under the choker
        c[(q[..., 1] < 48.45) & (np.abs(q[..., 0]) > .8), :3] = [249, 224, 214]
        return c
    rows = [(51.2, 1.36, -.70, 1.95), (49.4, 1.36, -.72, 1.95), (49.25, 1.38, -.75, 1.98), (49.2, 1.55, -.90, 2.12), (48.5, 1.57, -.93, 2.15), (48.45, 1.45, -.85, 2.05), (47.6, 1.6, -.95, 2.2)]
    sheet('Pescoco', 'pescoco', np.stack([section(angles(24), h, f, b, y, square=1) for y, h, f, b in rows]), lambda p: p.band(49.22, 48.47, '#262230'), '#F9D9CE', density=36, shade=0,
          traced=dict(kind='neck', views=(0, 2, 4), thin=2, after=under))


# ------------------------------------------------------------------ the hair: a short bob, white running to lilac at its points

#        y     half  front  back   (front and back along z)
BOB = [(59.45, .3, .3, 1.2), (59.38, 1.2, -.45, 2.2), (59.2, 2.1, -1.15, 2.95), (58.8, 3.02, -2.1, 3.72), (58.4, 3.42, -2.75, 4.25), (58.0, 3.75, -3.2, 4.62), (57.6, 4.02, -3.48, 4.9), (57.2, 4.24, -3.72, 5.1), (56.4, 4.58, -4.02, 5.42),
       (55.6, 4.84, -4.18, 5.55), (54.8, 5.02, -4.2, 5.62), (54.2, 5.08, -4.08, 5.65), (53.6, 5.06, -3.84, 5.70), (53.0, 5.02, -3.50, 5.78), (52.4, 5.02, -3.2, 5.85), (51.6, 5.12, -2.95, 5.95), (51.0, 5.18, -2.75, 6.0), (50.3, 5.08, -2.5, 5.75),
       (49.6, 4.85, -2.25, 5.3), (48.8, 4.5, -2.0, 4.8), (47.9, 4.1, -1.8, 4.3)]


#          y, how far forward it is beside the face
TEMPLE = [(59.5, -9), (56.6, -9), (56.4, -4.02), (55.6, -3.9), (54.8, -3.45), (54.2, -2.95), (53.6, -2.6), (53.0, -2.45), (51.0, -2.4), (49.6, -2.2), (47.9, -1.8)]


def bob(ys, a, off=0.0):
    v = np.stack([around(a, x + off, CZ - f + off, b - CZ + off, y=y, cz=CZ, square=1.0) for y, (x, f, b) in zip(ys, lerp_rows(BOB, ys))])
    # beside the face it lies closer to the cheek than the fringe before it
    f, s = lerp_rows(BOB, ys)[:, 1], np.maximum(lerp_rows(TEMPLE, ys)[:, 0], lerp_rows(BOB, ys)[:, 1])
    front = np.exp(-(np.abs(v[:, :, 0]) / 2.35) ** 4)
    k = ((CZ - s + off) / (CZ - f + off))[:, None]
    v[:, :, 2] = np.where(np.cos(a)[None] > 0, CZ + (v[:, :, 2] - CZ) * (k + (1 - k) * front), v[:, :, 2])
    return v


# what is not hair in the views, though white or pale too: eyes, stars, halo
NOT_HAIR = {0: [[(119, 166.4), (123.5, 166), (126, 164.4), (132, 164), (142.5, 165.2), (142.5, 174), (139, 181), (127, 180.5), (122.6, 175.5)], [(158.6, 165.4), (169, 164.4), (174, 165.4), (182, 166), (181, 173), (178.5, 177), (174, 181), (162, 181), (158.6, 174)]],
            2: [[(640, 163), (651.5, 163), (651.5, 180), (640, 180)], [(702, 137), (737, 137), (737, 163), (702, 163)], [(686, 96), (745, 96), (745, 131), (724, 131), (700, 108)]],
            4: [[(1140, 96), (1250, 96), (1250, 122), (1218, 134), (1172, 134), (1140, 122)]]}
NOT_HAIR[0] += [[(130.5, 153.2), (142, 153.2), (142, 155.8), (130.5, 156.4)], [(159, 154.6), (170, 154.2), (177, 157), (176.5, 159.4), (168, 157), (159, 157)]]  # her brows
NOT_HAIR[4].append([(1178, 116), (1213, 116), (1213, 141), (1178, 141)])  # the horns of the halo
for _v, _x in ((0, 0), (2, 570), (4, 1040)):  # what is below the points of her hair
    NOT_HAIR[_v].append([(_x, 214.6 - 2 * (_v == 2)), (_x + 310, 214.6 - 2 * (_v == 2)), (_x + 310, 720), (_x, 720)])


def hair():
    a = np.linspace(-PI, PI, 72, endpoint=False)
    ys = np.array([r[0] for r in BOB])
    way = dict(kind='hair', views=(0, 2, 4), skip=NOT_HAIR, far={**NOT_HAIR, 2: NOT_HAIR[2] + [[(652, 133), (672, 133), (672, 149), (652, 149)]]}, sharp=9, lead={0: 8})

    def bare(q, _):  # above this line the head is covered everywhere
        return q[..., 1] < np.where(q[..., 2] < -1.2, 55.35, 53.6)

    def pale(c, q):  # the back of the fringe, seen from the side under the other half of it
        k = np.clip((-1.6 - q[..., 2]) / 1.0, 0, 1)[..., None]
        c[..., :3] = c[..., :3] * (1 - k) + np.array([226, 226, 250]) * k
        return c
    v = bob(ys, a)
    sheet('Cabelo', 'cabeca', v, None, '#F4F4FE', density=40, shade=0, traced=dict(way, cut=bare))
    sheet('Cabelo dentro', 'cabeca', bob(ys[7:], a, -.10), None, '#B4B1E6', density=30, inside=True, shade=0, traced=dict(way, cut=bare, tone=(.80, .78, .93), after=pale))
    # points that flick out at the sides and the nape: born under the surface, only their ends stand free
    for q, y, out, drop, w in ((1.50, 54.9, 1.40, 1.8, .48), (1.62, 53.6, .90, 1.7, .40), (-1.50, 54.7, 1.60, 2.1, .48), (-1.64, 53.8, 1.30, 1.9, .42), (-2.95, 53.7, 1.85, 1.9, .44)):
        q = -q  # + is her right here
        p0, p1 = bob([y + 1.5, y], np.array([q]), -.42)[:, 0]
        o = unit((p1 - arr(0, y, CZ)) * [1, 0, 1])
        v, _ = blade([p0, p1 + o * .10, p1 + o * out * .45 - [0, drop * .62, 0], p1 + o * out - [0, drop, 0]], w * 1.2, .13, 9, (.1, .7, 1, .6, 0))
        sheet('Ponta', 'cabeca', v[:-2].reshape(9, 6, 3), None, '#ECEEFD', density=30, shade=0, traced=dict(way, sharp=5))
    # the middle lock of the fringe has a body of its own, just under the sheet
    for q in ([(-.35, 55.6, -3.9), (-.55, 54.4, -3.82), (-.8, 53.6, -3.5), (-1.02, 53.02, -3.2)], [(1.5, 55.9, -3.55), (1.55, 55.2, -3.5), (1.6, 54.7, -3.25)], [(-1.6, 55.9, -3.55), (-1.85, 55.3, -3.4), (-2.0, 54.9, -3.1)]):
        solid('Mecha', 'cabeca', blade(q, .42, .16, 8, (.8, 1, .8, .45, 0)), ('#F1F3FE', '#DCDFF8', '#C9CCF1', '#B9BBEA'))
    # the curl that stands on her crown
    solid('Antena', 'cabeca', blade([(.02, 59.0, -.98), (.02, 59.6, -.93), (.12, 60.12, -1.02), (.55, 60.50, -1.55), (1.25, 60.34, -2.25)], .24, .18, 14, (.8, 1, 1, .75, 0), up=(0, .3, -1)), HAIR)
