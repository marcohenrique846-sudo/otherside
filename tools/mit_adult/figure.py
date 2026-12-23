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

#        y    half width front back
TORSO = [(49.2, 1.3, .9, 1.4), (48.5, 1.65, 1.1, 1.75), (48.0, 2.9, 1.5, 2.05), (47.4, 4.2, 1.8, 2.4), (46.4, 4.8, 2.2, 2.75), (45.2, 4.65, 3.0, 2.95), (44.0, 4.35, 4.05, 2.95), (42.8, 4.2, 4.5, 2.85),
         (41.6, 3.9, 3.8, 2.6), (40.6, 3.55, 2.85, 2.4), (39.3, 3.38, 2.55, 2.25), (38.0, 3.5, 2.5, 2.3), (36.8, 3.8, 2.6, 2.5), (35.0, 4.3, 2.75, 2.95), (32.5, 4.7, 2.8, 3.25), (30.0, 4.75, 2.8, 3.2)]
#       y    rx    rz   cx    cz
LEG = [(31, 2.35, 2.5, 2.4, .1), (27, 2.3, 2.45, 2.5, .05), (23, 2.12, 2.25, 2.58, 0), (20, 1.95, 2.05, 2.62, 0), (17.2, 1.75, 1.85, 2.6, -.05), (15, 1.85, 2.0, 2.6, .25), (12, 1.62, 1.8, 2.52, .35),
       (9, 1.24, 1.4, 2.42, .3), (6.4, 1.06, 1.24, 2.36, .2), (4.5, 1.2, 1.4, 2.35, .2)]
SIDES = (('D', 1), ('E', -1))  # her right is +X


def angles(n):
    return np.linspace(-PI, PI, n, endpoint=False)


def around(a, rx, zf, zb, cx=0.0, cz=0.0, y=0.0, square=.9):
    a = np.asarray(a, float)
    s, c = np.sin(a), np.cos(a)
    s, c = np.sign(s) * np.abs(s) ** square, np.sign(c) * np.abs(c) ** square
    return np.stack([cx - s * rx, np.broadcast_to(y, a.shape).astype(float), cz - np.where(c > 0, c * zf, c * zb)], -1)


def torso(ys, a, off=0.0):
    ys = np.asarray(ys, float)
    v = np.stack([around(a, x + off, f + off, b + off, y=y) for y, (x, f, b) in zip(ys, lerp_rows(TORSO, ys))])
    # the fold between two soft rounds
    lift = np.exp(-((ys[:, None] - 42.9) / 1.5) ** 2)
    v[:, :, 2] -= lift * (.30 * np.exp(-((np.abs(a) - .52) / .3) ** 2) - .32 * np.exp(-(a / .17) ** 2)) * (np.cos(a) > 0)
    return v


def angle_of(x, y, off=0.0, square=.9):
    """The angle round the trunk of a place seen from the front."""
    rx = np.interp(y, [r[0] for r in TORSO[::-1]], [r[1] for r in TORSO[::-1]]) + off
    s = np.clip(-np.asarray(x, float) / rx, -1, 1)
    return np.arcsin(np.sign(s) * np.abs(s) ** (1 / square))


def body_at(px, py):
    return 9 - px / 50, 50.2 - py / 50


def face_at(px, py):
    return 6.02 - px / 60, 65.2 - py / 60


def leg(ys, a, side, off=0.0):
    return np.stack([around(a, x + off, z + off, z + off, side * cx, cz, y, .95) for y, (x, z, cx, cz) in zip(ys, lerp_rows(LEG, ys))])


# ------------------------------------------------------------------ the face

#        y     half   front  back   (their middle at z = CZ)
CZ = .6
HEAD = [(58.6, .5, .5, .6), (58.2, 1.6, 1.5, 1.8), (57.2, 2.6, 2.4, 3.0), (56.0, 3.15, 3.0, 3.6), (54.9, 3.35, 3.28, 3.8), (54.0, 3.38, 3.32, 3.7), (53.2, 3.33, 3.32, 3.4), (52.5, 3.2, 3.32, 3.0),
        (51.9, 3.0, 3.24, 2.5), (51.35, 2.7, 3.12, 2.0), (50.85, 2.28, 3.05, 1.5), (50.4, 1.8, 2.94, .9), (50.0, 1.22, 2.76, .2), (49.7, .64, 2.46, -.4), (49.5, .2, 2.1, -1.1)]
COLS = [0, .08, .2, .36, .54, .74, .96, 1.2, 1.48, 1.85, 2.4]
K, SS, FX, FY0, FY1 = 56, 3, 3.6, 49.2, 58.7


def relief(x, y):
    def hill(cx, cy, rx, ry):
        return np.exp(-((np.abs(x) - cx) / rx) ** 2 - ((y - cy) / ry) ** 2)
    return (-.52 * hill(0, 52.4, .24, .30) - .20 * hill(0, 53.0, .26, .8) + .14 * hill(1.8, 52.9, .8, .6) - .06 * hill(1.6, 51.3, .8, .5) - .08 * hill(0, 50.7, .5, .2) + .06 * hill(0, 50.35, .4, .15)
            - .08 * hill(0, 49.8, .4, .3))


def face_places(ys, a):
    v = np.stack([around(a, x, f, b, y=y, cz=CZ, square=.93) for y, (x, f, b) in zip(ys, lerp_rows(HEAD, ys))])
    v[:, :, 2] += relief(v[:, :, 0], v[:, :, 1]) * np.clip(np.cos(a) * 1.6, 0, 1)[None]
    return v


def face_chart(closed=False, talking=False):
    w, h = int(2 * FX * K), int((FY1 - FY0) * K)
    big = Image.new('RGBA', (w * SS, h * SS), rgb(SKIN[1]) + (255,))
    k = K * SS

    def at(px, py):
        x, y = face_at(px, py)
        return (FX - x) * k, (FY1 - y) * k

    d = ImageDraw.Draw(big)

    def poly(pts, color):
        d.polygon([at(*q) for q in pts], fill=rgb(color) + (255,))

    def curve(pts, n=24):
        return catmull([(x, y, 0) for x, y in pts], n)[:, :2]

    def stroke(pts, w0, w1, color, n=30):
        p = curve(pts, n)
        for i in range(n - 1):
            for t in np.linspace(0, 1, 8):
                q = p[i] + (p[i + 1] - p[i]) * t
                r = (w1 + (w0 - w1) * np.sin(PI * (i + t) / (n - 1)) ** .8) / 2 * k / 60
                x, y = at(*q)
                d.ellipse([x - r, y - r, x + r, y + r], fill=rgb(color) + (255,))
    # the fringe's rosy shade over the brow, a breath of colour on the cheeks
    top = FY1 + 1
    for col, dy in (('#FCE0D6', 26), ('#F9D2C8', 0)):
        poly([(140, 300), (600, 300), (600, 640 + dy), (560, 668 + dy), (520, 655 + dy), (470, 650 + dy), (425, 640 + dy), (405, 700 + dy), (360, 700 + dy), (330, 650 + dy), (290, 640 + dy), (250, 650 + dy), (200, 660 + dy),
              (140, 640 + dy)], col)
    for cx in (228, 502):
        lay = Image.new('RGBA', big.size, (0, 0, 0, 0))
        g = ImageDraw.Draw(lay)
        for i in range(10):
            r = 1 - i / 10
            x, y = at(cx, 815)
            g.ellipse([x - 42 * r * k / 60, y - 20 * r * k / 60, x + 42 * r * k / 60, y + 20 * r * k / 60], fill=(255, 176, 160, 5 + 5 * i))
        big.alpha_composite(lay)
    d = ImageDraw.Draw(big)
    ink = '#1F1B22'
    # mid: the middle of her face in the enlargement; the eyes are each other's mirror
    mid = 361

    def m(s, px, py):
        """px counted outward from the middle."""
        return mid + s * px, py
    for s in (1, -1):
        def pts(q):
            return [m(s, *z) for z in q]
        if closed:
            stroke(pts([(66, 738), (110, 752), (155, 748), (184, 728)]), 9, 4, ink)
            poly(pts([(176, 728), (200, 722), (182, 742)]), ink)
            poly(pts([(150, 746), (172, 762), (166, 742)]), ink)
            stroke(pts([(80, 712), (125, 720), (170, 708)]), 2.2, 1, '#A8787A')
        else:
            white = np.vstack([curve(pts([(62, 700), (110, 698), (160, 702), (184, 712)])), curve(pts([(186, 716), (176, 742), (160, 764), (128, 769), (92, 768), (70, 764), (61, 742), (61, 704)]))])
            mask = Image.new('L', big.size, 0)
            ImageDraw.Draw(mask).polygon([at(*q) for q in white], fill=255)
            inner = Image.new('RGBA', big.size, rgb('#FFFFFF') + (255,))
            q = ImageDraw.Draw(inner)

            def box(x0, y0, x1, y1, r, color):
                (a0, b0), (a1, b1) = at(*m(s, x0, y0)), at(*m(s, x1, y1))
                q.rounded_rectangle([min(a0, a1), min(b0, b1), max(a0, a1), max(b0, b1)], r * k / 60, fill=rgb(color) + (255,))
            # a tall amber iris looking a little inward, an oblong pupil, light on its outer half
            box(72, 684, 132, 775, 26, '#DDB548')
            box(74, 686, 130, 773, 25, '#F1D765')
            box(110, 690, 129, 770, 10, '#FAEDA6')
            box(75, 746, 126, 771, 13, '#FFF0A0')
            box(82, 712, 112, 764, 12, '#1F1719')
            lay = Image.new('RGBA', big.size, (0, 0, 0, 0))
            ImageDraw.Draw(lay).polygon([at(*z) for z in pts([(50, 690), (200, 690), (200, 724), (180, 716), (120, 711), (50, 712)])], fill=(120, 110, 170, 80))
            inner.alpha_composite(lay)
            big.paste(inner, (0, 0), mask)
            d = ImageDraw.Draw(big)
            # the heavy flat lid, its corner lashes, the short line below
            poly(np.vstack([curve(pts([(54, 699), (90, 693), (140, 692), (192, 700)])), curve(pts([(186, 718), (150, 709), (105, 705), (56, 703)]))]), ink)
            poly(pts([(172, 698), (206, 690), (188, 712)]), ink)
            poly(pts([(176, 704), (208, 712), (184, 722)]), ink)
            poly(pts([(178, 722), (196, 736), (176, 738)]), ink)
            stroke(pts([(124, 768), (150, 771), (172, 760)]), 6.5, 2.5, ink)
            poly(pts([(158, 764), (184, 768), (166, 774)]), ink)
        stroke(pts([(52, 640), (90, 628), (130, 630), (172, 648)]), 5.5, 2, '#9C8A95')
    stroke([(366, 764), (368, 771)], 6, 4, '#8E5A52')
    stroke([(352, 780), (364, 784)], 2.5, 1, '#E9B3A6')
    if talking:
        lip = np.vstack([curve([(338, 866), (364, 862), (390, 866)]), curve([(386, 876), (364, 896), (342, 876)])])
        poly(lip, '#7E3442')
        poly([(346, 866), (382, 866), (378, 871), (350, 871)], '#FFFFFF')
        poly([(350, 885), (364, 879), (378, 885), (364, 894)], '#EC8A8C')
    else:
        stroke([(341, 872), (355, 874), (372, 873), (388, 871)], 3.6, 2, '#8D5F62')
        stroke([(354, 888), (364, 890), (374, 888)], 2.5, 1, '#EFC0B4')
    c = Chart(w, h)
    c.img = big.resize((w, h), Image.LANCZOS)
    CHARTS.append(c)
    return c


def face_uv(p):
    return [((FX - q[0]) * K, (FY1 - q[1]) * K) for q in p]


def patch(name, group, chart, box, n, m, inside=.45):
    """A piece of the face with another painting, waiting inside the head for the animations."""
    (x0, y1), (x1, y0) = face_at(box[0], box[1]), face_at(box[2], box[3])
    v = []
    for y in np.linspace(y1, y0, m):
        rx = lerp_rows(HEAD, [y])[0][0]
        xs = np.clip(np.linspace(x0, x1, n), -rx * .97, rx * .97)
        v.append(face_places([y], -np.sign(xs) * np.arcsin((np.abs(xs) / rx) ** (1 / .93)))[0] + [0, 0, inside])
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
    solid('', '', (v, rest), SKIN, None, light=lambda q: np.full(np.asarray(q).shape[:-1], .7), mesh=m)
    shut = face_chart(closed=True)
    patch('Palpebra D', 'palpebras', shut, (150, 655, 305, 785), 8, 6)
    patch('Palpebra E', 'palpebras', shut, (417, 655, 572, 785), 8, 6)
    patch('Boca aberta', 'boca', face_chart(talking=True), (325, 850, 400, 905), 6, 5)
    for s in (1, -1):
        rim = np.array([(3.1, 53.6, .5), (3.6, 53.9, .8), (3.9, 53.5, 1.1), (3.8, 52.7, 1.0), (3.45, 52.0, .7), (3.05, 51.8, .5)]) * [s, 1, 1]
        back = rim.mean(0) + (rim - rim.mean(0)) * .6 + [0, 0, .5]
        k = len(rim)
        solid('Orelha', 'cabeca', (np.vstack([rim, back, rim.mean(0) + [0, 0, .15]]), [(j, (j + 1) % k, 2 * k) for j in range(k)] + [(j, (j + 1) % k, k + (j + 1) % k, k + j) for j in range(k)]), SKIN)
    solid('Pescoco', 'pescoco', tube([(0, 47.4, .5), (0, 48.6, .45), (0, 50.8, .5)], [1.7, 1.42, 1.45], sides=14), SKIN, light=lambda q: np.where(np.asarray(q)[..., 2] > -.3, .3, .7))
    # the choker, lace under it
    ringed = np.stack([around(angles(20), r, r, r, cz=z, y=y, square=1) for y, r, z in ((49.25, 1.56, .38), (48.85, 1.60, .36), (48.5, 1.70, .32))])

    def choker(p):
        p.rect(0, 0, 1, .62, '#312C40')
        p.rect(0, .10, 1, .14, '#46415A')
        p.scallops(.60, 1, 30, '#241F30', holes=False)
    sheet('Gargantilha', 'pescoco', ringed, choker, '#312C40', density=26, clear=True, shade=0)


def skin():
    sheet('Colo', 'tronco', torso([49.2, 48.7, 48.2, 47.8, 47.2, 46.4, 45.4], angles(24)), lambda p: [
        p.line([(p.u(s * .3), p.v(47.75)), (p.u(s * .8), p.v(47.55))], .09, '#F6CDC4') for s in (1, -1)], SKIN[1], density=14)


# ------------------------------------------------------------------ the hair: a short bob, white running to lilac at its points

#        y     half  front back
BOB = [(59.5, .35, .35, .4), (59.35, 1.3, 1.25, 1.45), (58.9, 2.35, 2.2, 2.7), (58.1, 3.35, 3.1, 3.8), (57.0, 4.1, 3.75, 4.55), (55.7, 4.6, 4.1, 5.0), (54.3, 4.88, 4.25, 5.2), (52.9, 5.05, 4.3, 5.25), (51.5, 5.15, 4.3, 5.15),
       (50.2, 5.05, 4.2, 4.9), (49.0, 4.75, 4.0, 4.5), (48.0, 4.4, 3.7, 4.1)]


SQ = 1.0


def bob(ys, a, off=0.0, ripple=0.0):
    a = np.asarray(a, float)
    v = np.stack([around(a, x + off, f + off, b + off, y=y, cz=CZ, square=SQ) for y, (x, f, b) in zip(ys, lerp_rows(BOB, ys))])
    # in front it draws in close to the cheeks
    c = np.cos(a)
    low = np.interp(ys, [51.5, 53, 55, 56.5], [4.6, 3.8, 1.9, 1.3])[:, None]
    front = np.array([(f + off) for f in lerp_rows(BOB, ys)[:, 1]])[:, None] * np.clip(c, 0, 1)[None] ** low
    v[:, :, 2] = np.where(c > 0, CZ - front, v[:, :, 2])
    if ripple:
        t = np.clip((57.5 - np.asarray(ys)) / 7, 0, 1)[:, None]
        k = 1 + ripple * t * (np.sin(a * 11 + .6) + .5 * np.sin(a * 23))
        c = arr(0, 0, CZ)
        v = np.where(np.array([1, 0, 1]) > 0, c + (v - c) * k[..., None], v)
    return v


def bob_angle(x, y):
    rx = np.interp(y, [r[0] for r in BOB[::-1]], [r[1] for r in BOB[::-1]])
    s = np.clip(-np.asarray(x, float) / rx, -1, 1)
    return np.arcsin(np.sign(s) * np.abs(s) ** (1 / SQ))


TONES = [(60, '#FCFCFF'), (56.6, '#F8F9FF'), (54.8, '#EFF1FD'), (53.2, '#E4E6FA'), (51.6, '#D9DBF7'), (50.0, '#CDCEF4'), (48.4, '#C1C1F0'), (47, '#BAB9ED')]


def hair_wash(p, drop=0.0):
    """Down the sheet from white to lilac."""
    y = np.linspace(TONES[0][0], TONES[-1][0], 90)
    c = np.array([rgb(t[1]) for t in TONES], float)
    for y0, y1 in zip(y[:-1], y[1:]):
        q = [np.interp(-(y0 - drop), [-t[0] for t in TONES], c[:, j]) for j in range(3)]
        p.band(y0, y1 - .05, '#%02X%02X%02X' % tuple(int(z) for z in q))


def cut(p, edge):
    """Takes away everything below a jagged edge of (angle, y)."""
    z = [(p.u(a), p.v(y)) for a, y in edge]
    p.poly(z + [(z[-1][0], 1.05), (z[0][0], 1.05)], None)


def strands(p, places, color, wide=.10):
    """Shades between two locks: a thin wedge that opens toward the edge. places: (angle, y above, angle below, y below)."""
    for a0, y0, a1, y1 in places:
        t = np.linspace(0, 1, 9)
        a = a0 + (a1 - a0) * t ** 1.4
        y = y0 + (y1 - y0) * t
        p.poly([(p.u(q), p.v(z)) for q, z in zip(a, y)] + [(p.u(q + wide * r), p.v(z)) for q, z, r in zip(a[::-1], y[::-1], t[::-1])], color)


def hair():
    rng = np.random.default_rng(3)
    # the whole head round, open over the face: locks that swell and curl to a point, each with its shade beside it
    a0 = .60
    a = np.linspace(a0, 2 * PI - a0, 61)
    ys = np.array([59.5, 59.35, 58.9, 58.1, 57.0, 55.7, 54.3, 52.9, 51.5, 50.2, 49.0, 48.0])
    half = [a0, .98, 1.36, 1.68, 2.10, 2.46, 2.80, PI]  # where the locks meet, from the face to the nape
    ends = half + [2 * PI - q for q in half[-2::-1]]
    n = len(ends) - 1
    ear = (3, n - 3)  # her ear and neck show in a gap between the front and the back
    valley = [53.3 if k in ear else 49.9 if k in (0, n) else 50.1 + rng.uniform(-.35, .5) for k in range(n + 1)]
    locks = []
    for k in range(n):
        q0, q1, w = ends[k], ends[k + 1], ends[k + 1] - ends[k]
        lean = -1 if (q0 + q1) / 2 < PI else 1  # the points curl forward, toward her face
        tip = (q0 + q1) / 2 + lean * w * (.30 if k + 1 not in ear and k not in ear else .22)
        if k in ear and lean < 0 or k + 1 in ear and lean > 0:
            tip = (q0 + q1) / 2 - lean * w * .12
        locks.append((q0, valley[k], q1, valley[k + 1], tip, 48.25 + rng.uniform(0, .75), lean))

    def bend(p0, c, p1, m=9):
        t = np.linspace(0, 1, m)[:, None]
        return [tuple(z) for z in (1 - t) ** 2 * np.array(p0) + 2 * t * (1 - t) * np.array(c) + t * t * np.array(p1)]

    def sides(lock):
        q0, y0, q1, y1, qt, yt, lean = lock
        w = q1 - q0
        left = bend((q0, y0), (q0 + w * (.02 if lean > 0 else .10), yt + (y0 - yt) * .25), (qt, yt))
        right = bend((qt, yt), (q1 - w * (.10 if lean > 0 else .02), yt + (y1 - yt) * .25), (q1, y1))
        return left, right
    edge = [z for k in locks for part in sides(k) for z in part]

    def leaf(p, q, y0, y1, w, lean, color):
        """A shade that is born as a line high in the hair and opens as it falls."""
        t = np.linspace(0, 1, 12)
        mid = q - lean * .06 * (1 - t) ** 2
        y = y0 + (y1 - y0) * t
        o = w * t ** 1.8
        p.poly([(p.u(m), p.v(h)) for m, h in zip(mid, y)] + [(p.u(m + lean * r), p.v(h)) for m, h, r in zip(mid[::-1], y[::-1], o[::-1])], color)

    def main(p):
        hair_wash(p)
        for q0, y0, q1, y1, qt, yt, lean in locks:
            w = q1 - q0
            q = q0 if lean > 0 else q1
            y = y0 if lean > 0 else y1
            y = max(y, 50.4)
            h = rng.uniform(2.6, 5.2)
            leaf(p, q, y + h, yt, w * .66, lean, '#C9CBF2')
            leaf(p, q, y + h * .72, yt, w * .46, lean, '#B1B1E7')
            leaf(p, q, y + h * .34, yt, w * .24, lean, '#9D9BDB')
            t = np.linspace(0, 1, 9)
            p.line([(p.u(q - lean * .09 * (1 - z) ** 2), p.v(y + h + .8 - (h + .6) * z)) for z in t], .05, '#C3C4EA')
        for s in (1, -1):  # the parting from her crown down before the ear
            at = PI + s * (PI - np.array([1.62, 1.50, 1.46, 1.52, 1.62]))
            p.line([(p.u(q), p.v(y)) for q, y in zip(at, (58.9, 57.6, 56.2, 54.6, 53.3))], .06, '#C9C9E2')
        cut(p, edge)
    v = bob(ys, a, 0, .010)
    sheet('Cabelo', 'cabeca', v, main, '#FAFAFF', closed=False, density=24, out=(0, 0, CZ), angles=a, tint=(.88, .89, .98))
    sheet('Cabelo dentro', 'cabeca', bob(ys[4:], a, -.14, .010), lambda p: (p.rect(0, 0, 1, 1, '#A9A5E0'), cut(p, edge)), '#A9A5E0', closed=False, density=12, out=(0, 0, CZ), angles=a, inside=True, shade=0)
    # the fringe, its points where the picture has them
    prof = [(120, 830), (165, 770), (190, 800), (204, 832), (190, 765), (192, 690), (244, 600), (268, 616), (290, 646), (318, 680), (350, 706), (352, 672), (372, 700), (398, 728), (396, 680), (410, 640), (424, 588), (450, 604), (478, 628),
            (512, 622), (526, 648), (572, 694), (576, 760), (560, 832), (582, 800), (600, 760), (640, 820)]
    fr = np.linspace(-1.30, 1.30, 27)
    ysf = np.array([59.4, 58.9, 58.1, 57.0, 55.7, 54.6, 53.4, 52.3, 51.2])

    def edge_at(px, py):
        x, y = face_at(px, py)
        return float(bob_angle(x, y)), y

    def fringe(p):
        hair_wash(p, .7)
        # the soft grey light on the crown
        for q in ([(268, 385), (318, 372), (290, 470), (165, 470), (205, 410)], [(405, 372), (470, 385), (540, 430), (562, 470), (438, 470)]):
            p.poly([(p.u(edge_at(*z)[0]), p.v(edge_at(*z)[1])) for z in q], '#E9E9F0')

        def poly(q, col):
            p.poly([(p.u(edge_at(*z)[0]), p.v(edge_at(*z)[1])) for z in q], col)
        for q in ([(300, 520), (330, 560), (398, 728), (350, 706), (290, 640), (300, 590)], [(412, 500), (424, 588), (398, 728), (396, 650)], [(168, 600), (176, 680), (212, 830), (196, 790), (172, 720)],
                  [(580, 580), (572, 700), (550, 830), (562, 700)]):
            poly(q, '#E3E4FB')
        for q in ([(318, 560), (340, 600), (396, 715), (352, 690)], [(176, 640), (208, 800), (188, 750)], [(440, 520), (462, 612), (450, 604), (430, 560)], [(500, 540), (520, 640), (500, 620)], [(250, 520), (262, 606), (250, 604)]):
            poly(q, '#D3D3F7')
        cut(p, [edge_at(*z) for z in prof])
    sheet('Franja', 'cabeca', bob(ysf, fr, .22), fringe, '#FAFAFF', closed=False, density=30, out=(0, 0, CZ), angles=fr, tint=(.90, .91, .99))
    sheet('Franja dentro', 'cabeca', bob(ysf[3:], fr, .12), lambda p: (p.rect(0, 0, 1, 1, '#B9B6EA'), cut(p, [edge_at(*z) for z in prof])), '#B9B6EA', closed=False, density=16, out=(0, 0, CZ), angles=fr, inside=True, shade=0)
    # points that flick out at the sides and the nape: born under the surface, only their ends stand free
    for q, y, out, drop, w in ((1.52, 54.8, 1.45, 2.2, .46), (1.72, 53.3, 1.15, 2.0, .42), (-1.50, 54.8, 1.5, 2.3, .46), (-1.70, 53.4, 1.2, 1.9, .42), (-2.10, 52.6, .7, 1.9, .34), (2.15, 52.6, .7, 1.9, .34),
                               (-2.75, 54.4, 1.7, 1.9, .40)):
        q = -q  # + is her right here
        p0, p1 = bob([y + 1.5, y], [q], -.22)[:, 0]
        o = unit((p1 - arr(0, y, CZ)) * [1, 0, 1])
        solid('Ponta', 'cabeca', blade([p0, p1 + o * .10, p1 + o * out * .45 - [0, drop * .62, 0], p1 + o * out - [0, drop, 0]], w, .15, 8, (.2, .8, 1, .6, 0)), ('#F0F1FD', '#E0E2F9', '#CDCEF3', '#BAB9EC'))
    # the curl that stands on her crown
    solid('Antena', 'cabeca', blade([(-.1, 59.2, .1), (-.22, 60.0, 0), (.12, 60.65, -.15), (.85, 60.98, -.75), (1.45, 60.55, -1.35)], .30, .20, 10, (.9, 1, .85, .55, 0), up=(0, .2, -1)), HAIR)
    # a pale blue cross pinned on her left
    q = bob([55.95], [float(bob_angle(-4.05, 55.95))], .30)[0, 0]
    out = unit((q - arr(0, 55, CZ)) * [1, 0, 1])
    side = unit(np.cross([0, 1, 0], out))
    for w, h in ((.66, .24), (.24, .62)):
        c = np.array([q + side * w * i + arr(0, h * j, 0) for i, j in ((-1, -1), (1, -1), (1, 1), (-1, 1))])
        solid('Presilha', 'cabeca', (np.vstack([c + out * .12, c - out * .12]), [(0, 1, 2, 3), (4, 5, 6, 7)] + [(i, (i + 1) % 4, 4 + (i + 1) % 4, 4 + i) for i in range(4)]), ('#D8FAFF', '#A9E6F7', '#7CC6E6', '#5AA5CF'), smooth=False)


def arms_skin(n, s, x, g, h, colors):
    solid('Braco', g, tube([(x, 46, 0), (x, 42, 0), (x, 38.6, 0)], [.8, 1.05, 1.15], sides=10), colors)
    solid('Antebraco', h, tube([(x, 39.4, 0), (x, 36, 0), (x, 30.6, 0)], [1.2, .95, .62], sides=10), colors)


__all__ = ['gem', 'star']
