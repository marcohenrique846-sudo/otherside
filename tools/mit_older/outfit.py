"""The older Mit's clothes: her old ones grown up. A white blouse with a bow, a black laced corset, the blue coat with puffed
sleeves and a long tail, black shorts, one white stocking crossed by ribbons and one black with a cyan band, heeled boots, gloves;
the great key, the halo of thorns, stars."""
from kit import *

PI = np.pi


def bust(z, a, x, y):
    f = np.where(np.cos(a) > 0, 1.0, 0.0) * smooth(0, .35, np.cos(a))
    return x, y - f * .024 * np.exp(-((np.abs(x) - .056) / .044) ** 2) * np.exp(-((z - 1.232) / np.where(z > 1.232, .060, .040)) ** 2)


TORSO = Loft([
    (0.80, 0, .006, .140, .078, .098, 2.2), (0.84, 0, .006, .152, .086, .110, 2.2), (0.90, 0, .005, .157, .091, .114, 2.2),
    (0.97, 0, .002, .143, .089, .097, 2.15), (1.03, 0, 0, .118, .079, .076, 2.1), (1.07, 0, -.002, .109, .075, .068, 2.1),
    (1.12, 0, -.002, .113, .078, .070, 2.1), (1.17, 0, -.002, .124, .086, .076, 2.15), (1.235, 0, 0, .137, .092, .086, 2.2),
    (1.30, 0, .004, .147, .080, .088, 2.3), (1.345, 0, .008, .138, .064, .078, 2.2), (1.375, 0, .014, .094, .050, .062, 2.0),
    (1.395, 0, .016, .062, .045, .052, 2), (1.43, 0, .012, .047, .045, .047, 2)], bust)


def side_name(s):
    return '.E' if s > 0 else '.D'


def strap_piece(form, pts, width, thick=.003, off=.001, n=40, power=5.0, seg=10):
    q = catmull(np.asarray(pts, float), n)
    p = form.at(q[:, 0], q[:, 1], off + thick / 2)
    o = form.out(q[:, 0], q[:, 1])
    t, s, nn = frames(p, o)
    return ringed(p, s, nn, width / 2, thick / 2, seg, power)


def ring_piece(center, normal, r, wire, seg=28, wseg=8, up=(0, 0, 1), squash=1.0, power=2.0):
    n = unit(normal)
    x = unit(np.cross(up, n)) if abs(np.dot(unit(up), n)) < .98 else arr(1, 0, 0)
    y = np.cross(n, x)
    a = np.linspace(0, 2 * PI, seg, endpoint=False)
    p = np.asarray(center) + x * spow(np.cos(a), 2 / power)[:, None] * r + y * spow(np.sin(a), 2 / power)[:, None] * r * squash
    return tube_piece(p, wire, seg=wseg, up=n, closed=True)


def star_piece(center, normal, r, points=4, inner=.32, thick=.25, up=(0, 0, 1)):
    n = unit(normal)
    x = unit(np.cross(up, n)) if abs(np.dot(unit(up), n)) < .98 else arr(1, 0, 0)
    y = np.cross(n, x)
    m = points * 2
    a = np.linspace(0, 2 * PI, m, endpoint=False) + PI / 2
    rr = np.where(np.arange(m) % 2 == 0, r, r * inner)
    c = np.asarray(center, float)
    v = [c + x * np.cos(q) * k + y * np.sin(q) * k for q, k in zip(a, rr)] + [c + n * r * thick, c - n * r * thick]
    f = [(i, (i + 1) % m, m) for i in range(m)] + [((i + 1) % m, i, m + 1) for i in range(m)]
    return np.array(v), f


def gem_piece(center, normal, r, squash=.55, up=(0, 0, 1), tall=1.0):
    n = unit(normal)
    x = unit(np.cross(up, n)) if abs(np.dot(unit(up), n)) < .98 else arr(1, 0, 0)
    y = np.cross(n, x)
    return ball_piece(center, r, 20, (1, tall, squash), (x, y, n))


def bow(name, center, out, size, mat, bones, up=(0, 0, 1), tails=1.0, knot=None):
    """A ribbon tied in a bow: two puffed loops, a knot, two tails."""
    o = unit(out)
    u = unit(np.asarray(up, float) - o * np.dot(up, o))
    x = np.cross(u, o)
    c = np.asarray(center, float)
    pieces = []
    for s in (1, -1):
        rows = []
        for q in np.linspace(0, 1, 18):
            w = size * (.10 + .34 * np.sin(min(q * 1.25, 1) * PI / 2) - .10 * smooth(.8, 1, q))
            th = size * (.07 + .13 * np.sin(q * PI) ** .7)
            m = c + x * s * size * q * .95 + u * size * (.16 * q ** 1.4) + o * size * (.10 + .10 * np.sin(q * PI))
            a = np.linspace(0, 2 * PI, 20, endpoint=False)
            pinch = 1 - .25 * np.exp(-((np.abs(np.sin(a))) / .25) ** 2) * (1 - q)
            rows.append(m + u * (np.sin(a) * w * pinch)[:, None] + o * (np.cos(a) * th * pinch)[:, None])
        p = np.array(rows)
        pieces.append((p, [f if s < 0 else f[::-1] for f in grid(18, 20, True)] + [tuple(range(20)), tuple(range(17 * 20, 18 * 20))]))
        if tails:
            path = [c + o * size * .08, c + x * s * size * .22 - u * size * .45 * tails + o * size * .16, c + x * s * size * .36 - u * size * 1.0 * tails + o * size * .10,
                    c + x * s * size * .56 - u * size * 1.55 * tails + o * size * .16]
            pp = catmull(path, 22)
            t, sd, nn = frames(pp, o)
            pieces.append(ringed(pp, sd, nn, size * np.linspace(.07, .22, 22), size * .022, 8, 5))
    pieces.append(ball_piece(c + o * size * .14, size * .17, 16, (1, 1, .8), (x, u, o)))
    return join(name, pieces, mat, bones=bones, outline=.0009, flip=None)


def ruffle(name, base, out, down, depth, waves, amp, mat, closed=False, rows=6, phase=0.0, **k):
    """A gathered strip hanging from the line `base`, waving out more toward its edge."""
    base, out, down = (np.asarray(v, float) for v in (base, out, down))
    n = len(base)
    u = np.linspace(0, 1, n, endpoint=not closed)
    p = []
    for v in np.linspace(0, 1, rows):
        w = np.sin(u * 2 * PI * waves + phase) * amp * v ** .8
        p.append(base + down * depth * v + out * (w + amp * .7 * v)[:, None])
    p = np.array(p)
    uv = np.stack(np.meshgrid(u * waves / 2, 1 - np.linspace(0, 1, rows)), -1).reshape(-1, 2)
    if closed:
        # (the seam: the last column again, so the pattern does not run back)
        p = np.concatenate([p, p[:, :1]], 1)
        uv = np.stack(np.meshgrid(np.linspace(0, 1, n + 1) * round(waves / 2), 1 - np.linspace(0, 1, rows)), -1).reshape(-1, 2)
    return make(name, p.reshape(-1, 3), grid(rows, p.shape[1], False), mat, uv=uv, outline=0, doubles=False, **k)


def buckle(center, normal, w, h, up=(0, 0, 1), wire=.0016):
    n = unit(normal)
    u = unit(np.asarray(up, float) - n * np.dot(up, n))
    x = np.cross(u, n)
    c = np.asarray(center, float)
    a = np.linspace(0, 2 * PI, 32, endpoint=False)
    p = c + x * (spow(np.cos(a), .3) * w / 2)[:, None] + u * (spow(np.sin(a), .3) * h / 2)[:, None]
    return [tube_piece(p, wire, seg=8, up=n, closed=True), tube_piece([c - x * w * .5 + n * .001, c + x * w * .15 + n * .002], wire * .8, n=4, seg=6, up=n)]


def chain_pieces(points, link=.009, wire=.0011):
    p = catmull(points, 200)
    s = np.concatenate([[0], np.cumsum(np.linalg.norm(np.diff(p, axis=0), axis=1))])
    m = max(int(s[-1] / (link * .78)), 2)
    out = []
    for i, q in enumerate(np.linspace(0, s[-1], m)):
        c = np.array([np.interp(q, s, p[:, k]) for k in range(3)])
        e = np.array([np.interp(min(q + 1e-3, s[-1]), s, p[:, k]) - np.interp(max(q - 1e-3, 0), s, p[:, k]) for k in range(3)])
        t = unit(e)
        n = unit(np.cross(t, arr(0, 1, 0) if i % 2 else arr(.7, .1, .7)))
        out.append(ring_piece(c, n, link * .34, wire, 12, 6, up=t, squash=1.65))
    return out


def small_key(top, down, normal, size):
    d, n = unit(down), unit(normal)
    x = np.cross(d, n)
    c = np.asarray(top, float)
    r = size * .20
    out = [ring_piece(c + d * r, n, r, size * .05, 20, 8, up=d), tube_piece([c + d * 2 * r, c + d * size], size * .05, n=6, seg=8)]
    for k in (.80, .94):
        out.append(tube_piece([c + d * size * k, c + d * size * k + x * size * .22], size * .05, n=3, seg=6, power=4))
    return out


# ---------------------------------------------------------------- the parts

ARM = {}
LEG = {}


def limbs():
    for s in (1, -1):
        ARM[s] = Limb([(.108 * s, .012, 1.350), (.158 * s, .010, 1.326), (.236 * s, .008, 1.232), (.312 * s, .004, 1.135), (.378 * s, -.010, 1.036), (.440 * s, -.028, .938)],
                      [(.034, .040), (.042, .044), (.037, .039), (.030, .032), (.031, .031), (.0205, .024)], arr(0, -1, 0))
        LEG[s] = Limb([(.080 * s, .006, .930), (.080 * s, .002, .84), (.079 * s, -.004, .69), (.075 * s, -.008, .50), (.073 * s, .008, .36), (.070 * s, .020, .21), (.069 * s, .022, .09)],
                      [(.078, .088), (.078, .086), (.068, .074), (.0485, .051), (.0495, .053), (.036, .040), (.030, .034)], arr(0, -1, 0))


def leg_s(s, z):
    p = LEG[s]
    return float(np.interp(-z, -p.p[:, 2], p.u))


def build(M, ink):
    W = 'peito', 'coluna'
    limbs()
    lace_img = bpy.data.images.load(os.path.join(os.path.dirname(OUT_DIR[0]), 'lace.png'))
    lace_img.pack()
    white = toon('tecido branco', '#FCFCFF', '#C8CDE8', '#A2A8D2', line='#53507C', edge=.44)
    blue = toon('tecido azul', '#ACD0F6', '#7299DA', '#5273BE', line='#263866', edge=.46)
    navy = toon('forro azul', '#6C8DD2', '#4967B2', '#354C90', line='#263866', edge=.50, rim=.1)
    black = toon('tecido preto', '#3B384A', '#22202D', '#15131D', line='#0C0A14', edge=.52, rim=.35)
    leather = toon('couro preto', '#35323F', '#1C1A26', '#100F17', line='#0A0810', edge=.52, spec=.55, spec_size=.955, spec_color='#A9B4E6', rim=.45)
    stock = toon('meia preta', '#3A3547', '#23202E', '#17141F', line='#0C0A14', edge=.50, rim=.55)
    gold = toon('ouro', '#F7CB57', '#C98A26', '#8A5618', line='#4A2A0C', edge=.50, metal=True, spec=.9, spec_size=.94, spec_color='#FFF6C8', ao=.45)
    silver = toon('prata', '#E9EDF7', '#A3ABC6', '#6F7796', line='#2B2B42', edge=.50, metal=True, spec=.9, spec_size=.95, ao=.45)
    cyan = glow('ciano', '#45D3F7', '#C9FAFF')
    lace = toon('renda', '#FFFFFF', '#D3D8F0', '#B4BADC', image=lace_img, alpha=True, edge=.42, rim=0)
    line_w = toon('costura branca', '#F4F6FF', '#BFC6E6', line=None, edge=.42, rim=0)
    skin = M['skin']
    M.update(white=white, blue=blue, navy=navy, black=black, leather=leather, gold=gold, silver=silver, cyan=cyan, lace=lace)

    blouse(M, white, black, gold, cyan, lace, line_w, W)
    corset(M, black, leather, white, gold, silver, cyan, lace, line_w)
    coat(M, blue, navy, white, black, leather, gold, silver, cyan, lace, line_w, skin)
    lower(M, black, leather, stock, white, gold, silver, cyan, lace, line_w)
    for s in (1, -1):
        hand(s, skin, leather, gold, cyan, M)
    great_key(gold, cyan)
    halo(cyan)


OUT_DIR = [None]


def blouse(M, white, black, gold, cyan, lace, line_w, W):
    B = ('peito', 'coluna', 'pescoco')
    sheet('Blusa', TORSO.skin(1.04, 1.412, 70, 128, .003), white, closed=True, bones=('peito', 'coluna'), outline=.0010)
    # pin tucks down the front, small buttons
    tucks = [strap_piece(TORSO, [(z, a * (1 + .4 * (1.38 - z))) for z in np.linspace(1.372, 1.17, 8)], .0016, .0014, .003, 40, 2, 6) for a in (-.52, -.40, .40, .52)]
    join('Blusa pregas', tucks, line_w, bones=W, outline=0, flip=None)
    # the frill either side of the buttons
    for s in (1, -1):
        for k, (wide, lift, ph) in enumerate(((.036, .0030, 0), (.022, .0062, 1.4))):
            z = np.linspace(1.374, 1.178, 150)
            rows = []
            for v in np.linspace(0, 1, 8):
                x = (.006 + wide * v * (1 - .25 * (1.374 - z) / .2)) / .13
                rows.append(TORSO.at(z - .006 * v, s * x, .003 + lift * min(v * 4, 1) + .0055 * v + .0042 * v * np.sin((1.374 - z) * 2 * PI * 46 + ph)))
            sheet('Jabo %d' % k + side_name(s), rows, white, bones=W, outline=.0007, flip=None)
            join('Jabo vivo %d' % k + side_name(s), [tube_piece(rows[-1], .0011, seg=6)], M['blue'], bones=W, outline=.0003, flip=None)
    join('Botoes', [ball_piece(TORSO.at(z, 0, .005), .0042, 12, (1, .6, 1)) for z in (1.335, 1.300, 1.265, 1.230, 1.195)], gold, bones=W, outline=.0006, flip=None)
    # a standing collar with lace at its edge
    a = np.linspace(-PI, PI, 72, endpoint=False)
    rows = [TORSO.at(np.full(72, z), a, o) for z, o in ((1.392, .003), (1.40, .006), (1.415, .0075), (1.430, .0085), (1.430, .0060), (1.41, .003))]
    sheet('Gola', rows, white, closed=True, bones=('pescoco', 'peito'), outline=.0009, flip=None)
    ruffle('Gola renda', TORSO.at(np.full(180, 1.4275), np.linspace(0, 2 * PI, 180, endpoint=False), .0075), TORSO.out(np.full(180, 1.42), np.linspace(0, 2 * PI, 180, endpoint=False)),
           np.tile(arr(0, 0, 1.0), (180, 1)), .015, 24, .0016, lace, closed=True, bones=('pescoco', 'peito'), flip=None)
    # the choker with its star
    neck = Loft([(1.36, 0, .012, .0425, .041, .043, 2), (1.42, 0, .012, .0425, .041, .043, 2), (1.47, 0, .008, .0415, .041, .043, 2), (1.5, 0, .008, .0415, .041, .043, 2)])
    band('Gargantilha', neck, 1.4515, .012, black, .0022, .0006, bones=('pescoco',), outline=.0007)
    c = neck.at(1.4505, 0, .004)
    join('Gargantilha estrela', [star_piece(c, (0, -1, .1), .0135, 4, .36, .30)], gold, bones=('pescoco',), outline=.0007, flip=None, smooth_shade=False)
    join('Gargantilha gema', [gem_piece(c + arr(0, -.0035, 0), (0, -1, 0), .0036)], cyan, bones=('pescoco',), outline=0, flip=None)
    # the black bow under the collar, a gold and cyan brooch in its knot
    at = TORSO.at(1.372, 0, .013)
    bow('Laco', at, (0, -1, .25), .056, black, W, tails=1.25)
    k = at + unit(arr(0, -1, .25)) * .0175
    join('Broche', [ring_piece(k, (0, -1, .2), .0085, .0019, 24, 8), star_piece(k + arr(0, .001, 0), (0, -1, .2), .0165, 8, .55, .10)], gold, bones=W, outline=.0007, flip=None)
    join('Broche gema', [gem_piece(k + arr(0, -.002, 0), (0, -1, .2), .0068)], cyan, bones=W, outline=0, flip=None)


def corset(M, black, leather, white, gold, silver, cyan, lace, line_w):
    B = ('coluna', 'peito', 'quadril')
    a = np.linspace(-PI, PI, 160, endpoint=False)
    top = lambda q: 1.172 + .010 * np.cos(q * 2) - .012 * np.exp(-(q / .22) ** 2)
    low = lambda q: 1.026 - .030 * np.exp(-(q / .45) ** 2) + .004 * np.cos(q * 2)
    v = np.linspace(0, 1, 30)
    rows = [TORSO.at(low(a) + (top(a) - low(a)) * k, a, .0085 + .002 * np.sin(k * PI)) for k in v]
    sheet('Espartilho', [TORSO.at(low(a), a, .001)] + rows + [TORSO.at(top(a), a, .002)], black, closed=True, bones=B, outline=.0011, flip=None)
    bones_ = []
    for q in (.42, .78, 1.15, 1.6, 2.1, 2.65):
        for s in (1, -1):
            zz = np.linspace(low(q * s) + .004, top(q * s) - .004, 12)
            bones_.append(strap_piece(TORSO, [(z, s * (q + .10 * ((z - 1.08) / .08) ** 2 * (1 if q < 1.6 else 0))) for z in zz], .0040, .0024, .0092, 30, 2.5, 8))
    join('Espartilho barbatanas', bones_, leather, bones=B, outline=.0005, flip=None)
    q = np.linspace(-PI, PI, 200, endpoint=False)
    join('Espartilho debrum', [tube_piece(TORSO.at(f(q), q, .0095), .0021, seg=8, up=TORSO.out(f(q), q), closed=True) for f in (top, low)], gold, bones=B, outline=.0006, flip=None)
    q = np.linspace(0, 2 * PI, 300, endpoint=False)
    ruffle('Espartilho renda', TORSO.at(top(q), q, .0075), TORSO.out(top(q), q), np.tile(arr(0, 0, 1.0), (300, 1)), .016, 30, .0012, lace, closed=True, bones=B, flip=None)
    # laced up the front in white, through gold eyes
    eyes, cords = [], []
    zs = np.linspace(1.028, 1.146, 7)
    pt = lambda z, s, o=.0125: TORSO.at(z, .150 * s, o)
    for i, z in enumerate(zs):
        for s in (1, -1):
            eyes.append(ring_piece(pt(z, s, .0112), TORSO.out(z, .15 * s), .0036, .0011, 16, 6))
            if i < 6:
                m = TORSO.at((z + zs[i + 1]) / 2, 0, .0150 + .0010 * s)
                cords.append(tube_piece([pt(z, s), m, pt(zs[i + 1], -s)], .0014, n=14, seg=6))
    join('Ilhoses', eyes, gold, bones=B, outline=.0004, flip=None)
    join('Cadarco', cords, white, bones=B, outline=.0005, flip=None)
    bow('Cadarco laco', TORSO.at(1.156, 0, .012), (0, -1, .1), .019, white, B, tails=1.3)
    # the belt, its buckle, and a second one hanging aslant with the small keys she looks after
    band('Cinto', TORSO, 1.012, .021, leather, .0040, .0095, bones=('quadril', 'coluna'), outline=.0009)
    c = TORSO.at(1.012, .30, .0155)
    join('Fivela', buckle(c, TORSO.out(1.012, .30), .032, .030, wire=.0024), gold, bones=('quadril', 'coluna'), outline=.0007, flip=None)
    band('Cinto solto', TORSO, .965, .015, leather, .0032, .0125, bones=('quadril',), outline=.0008, tilt=lambda q: -.030 * np.sin(q) - .012 * np.cos(q))
    slack = lambda q: .965 - .030 * np.sin(q) - .012 * np.cos(q)
    studs = [ball_piece(TORSO.at(slack(q), q, .0165), .0030, 10, (1, 1, 1)) for q in np.linspace(-2.4, 2.4, 17) if abs(q - 1.05) > .25]
    join('Cinto tachas', studs, gold, bones=('quadril',), outline=.0004, flip=None)
    hook = TORSO.at(slack(1.05), 1.05, .020)
    out = TORSO.out(slack(1.05), 1.05)
    parts = [ring_piece(hook, np.cross(out, arr(0, 0, 1)), .010, .0016, 20, 8)]
    for k, (dx, ln) in enumerate(((-.016, .058), (.002, .072), (.018, .050))):
        side = unit(np.cross(arr(0, 0, 1), out))
        parts += small_key(hook + side * dx * .4 - arr(0, 0, .010), side * dx * 8 - arr(0, 0, 1), out, ln)
    join('Chaves pequenas', parts, gold, bones=('quadril',), outline=.0006, flip=None)
    # a chain across from belt to belt on the other side, a cyan drop on it
    p0, p1 = TORSO.at(1.004, -.45, .018), TORSO.at(slack(-1.35), -1.35, .020)
    for sag in (.045, .080):
        mid = (p0 + p1) / 2 + arr(-.012, -.018, -sag)
        join('Corrente %d' % (sag * 1000), chain_pieces([p0, mid, p1]), silver, bones=('quadril',), outline=.0004, flip=None)
    drop = (p0 + p1) / 2 + arr(-.012, -.020, -.095)
    join('Pingente', [gem_piece(drop, (-.4, -1, 0), .0085, .6, tall=1.5)], cyan, bones=('quadril',), outline=0, flip=None)
    join('Pingente aro', [ring_piece(drop, (-.4, -1, 0), .0098, .0015, 24, 8, squash=1.45)], gold, bones=('quadril',), outline=.0005, flip=None)


def coat(M, blue, navy, white, black, leather, gold, silver, cyan, lace, line_w, skin):
    T = ('peito', 'coluna')
    edge = lambda z: np.interp(z, [1.05, 1.12, 1.20, 1.28, 1.34, 1.39], [1.18, .98, .82, .74, .66, .52])
    zs = np.linspace(1.075, 1.388, 44)

    def body(off, z0=0):
        rows = []
        for z in zs:
            e = edge(z)
            a = np.linspace(e, 2 * PI - e, 110)
            zz = z - (.022 * np.exp(-((a - PI) / .8) ** 2) if z == zs[0] else 0)
            rows.append(TORSO.at(zz, a, off + .004 * smooth(1.18, 1.08, z)))
        return np.array(rows)
    outer, inner = body(.0165), body(.0125)
    sheet('Casaco', outer, blue, bones=T, outline=.0012, flip=None)
    sheet('Casaco forro', inner, navy, bones=T, outline=0, flip=None)['ghost'] = 1
    # its white edge, with a gold thread beside it
    for s, col_ in ((1, 0), (-1, -1)):
        w = outer[:, col_]
        join('Casaco debrum' + side_name(s), [tube_piece(w, .0042, n=60, seg=8, rn=.0036)], white, bones=T, outline=.0007, flip=None)
        q = [(z, (edge(z) + .085) * s) for z in np.linspace(1.085, 1.378, 14)]
        join('Casaco fio' + side_name(s), [strap_piece(TORSO, q, .0028, .0018, .0168 + .001, 60, 2, 6)], gold, bones=T, outline=.0003, flip=None)
    join('Casaco barra', [tube_piece(outer[0], .0042, n=140, seg=8, rn=.0036)], white, bones=T, outline=.0007, flip=None)
    # seams in the back
    join('Casaco costuras', [strap_piece(TORSO, [(z, PI + s * (.42 + .5 * (z - 1.08))) for z in np.linspace(1.09, 1.37, 10)], .0014, .0012, .0168, 50, 2, 6) for s in (1, -1)], navy, bones=T, outline=0, flip=None)
    # a wide collar lying open over the shoulders, coming to a point on each side of the chest
    a = np.linspace(.50, 2 * PI - .50, 160)
    w = np.minimum(a, 2 * PI - a)
    deep = .036 + .080 * np.exp(-((w - .62) / .17) ** 2) + .045 * np.exp(-((w - PI) / .55) ** 2)
    rows = []
    for v in np.linspace(0, 1, 16):
        z = 1.408 - deep * v
        q = np.maximum(w, edge(z) - .03 * (1 - v)) * np.where(a > PI, -1, 1)
        rows.append(TORSO.at(z, q, .0105 + .0135 * smooth(0, .35, v) + .0035 * v))
    rows = np.array(rows)
    sheet('Casaco gola', rows, blue, bones=('peito',), outline=.0011, flip=None)
    sheet('Casaco gola avesso', rows[:, ::2] - arr(0, 0, .0025), navy, bones=('peito',), outline=0, flip=None)['ghost'] = 1
    rim = np.vstack([rows[2:, 0], rows[-1, 1:-1], rows[2:, -1][::-1]])
    join('Casaco gola debrum', [tube_piece(rim, .0030, n=260, seg=8)], white, bones=('peito',), outline=.0006, flip=None)
    join('Casaco gola fio', [tube_piece(rows[-4][4:-4] + arr(0, 0, .0015), .0012, n=200, seg=6)], gold, bones=('peito',), outline=.0003, flip=None)

    for s in (1, -1):
        A, nm = ARM[s], side_name(s)
        ab = ('braco' + nm, 'antebraco' + nm)
        up = ('ombro' + nm, 'braco' + nm)
        sheet('Braco' + nm, A.skin(.25, .99, 90, 36), skin, closed=True, bones=ab + ('mao' + nm,), outline=.0010)['soft'] = 6

        # the puffed sleeve: gathered at the shoulder, in a strap round its middle and in the one over the elbow
        def puff(ss, aa):
            v = np.clip((ss - .06) / .40, 0, 1)
            tie = np.exp(-((v - .56) / .055) ** 2)
            hill = np.sin(v * PI) ** .60 * (1 - .22 * v)
            return .004 + .031 * hill * (1 - .34 * tie) + .0034 * np.cos(aa * 15) * np.sin(v * PI) ** .5 * (np.exp(-((v - .56) / .22) ** 2) + .4) * (1 - .8 * tie)
        sheet('Manga' + nm, A.skin(.06, .46, 90, 180, puff), blue, closed=True, bones=up, outline=.0012, flip=None)
        w = .06 + .40 * .56
        ring_ = lambda t: np.full(np.shape(t), float(puff(np.array(w), np.array(0.0))) + .0022)
        a = np.linspace(-PI, PI, 72, endpoint=False)
        sheet('Manga tira meio' + nm, [A.at(w + h * .040, a, ring_(a) + o * .0036) for h, o in ((-.5, 0), (-.5, .7), (-.4, 1), (0, 1.05), (.4, 1), (.5, .7), (.5, 0))], leather, closed=True, bones=up, outline=.0008, flip=None)
        band('Manga tira' + nm, A, .455, .040, leather, .0040, .0065, bones=up, outline=.0008)
        for k, (at_, pf) in enumerate(((w, float(ring_(np.array(.5 * s))) + .0045), (.455, .0115))):
            t = .5 * s
            join('Manga fivela %d' % k + nm, buckle(A.at(at_, t, pf), A.out(at_, t), .017, .020, up=A._at(A.t, at_), wire=.0017), gold, bones=up, outline=.0005, flip=None)
        q = np.linspace(0, 2 * PI, 180, endpoint=False)
        along = np.tile(unit(A._at(A.t, .47)), (180, 1))
        ruffle('Manga renda' + nm, A.at(.472, q, .006), A.out(np.full(180, .47), q), along, .022, 16, .0030, lace, closed=True, bones=up, flip=None)

        # the lower sleeve: close at the elbow, opening like a bell over the glove
        bell = lambda ss, aa: .0045 + .034 * smooth(.60, .95, ss) ** 1.3 + .0045 * np.cos(aa * 9) * smooth(.68, .95, ss)
        sheet('Manga baixa' + nm, A.skin(.60, .93, 44, 144, bell), blue, closed=True, bones=('antebraco' + nm,), outline=.0011, flip=None)
        sheet('Manga baixa forro' + nm, A.skin(.61, .929, 30, 144, lambda x, y: bell(x, y) - .0028), navy, closed=True, bones=('antebraco' + nm,), outline=0, flip=None)
        along = np.tile(unit(A._at(A.t, .92)), (180, 1))
        ruffle('Manga baixa renda' + nm, A.at(.926, q, bell(np.full(180, .926), q) - .001), A.out(np.full(180, .92), q), along, .026, 18, .0028, lace, closed=True, bones=('antebraco' + nm,), flip=None)
        ring = lambda w, o: tube_piece(A.at(np.full(180, w), q, bell(np.full(180, w), q) + o), .0018, seg=6, up=A.out(np.full(180, w), q), closed=True)
        join('Manga baixa fio' + nm, [ring(.905, .0008)], gold, bones=('antebraco' + nm,), outline=.0004, flip=None)
        join('Manga baixa barra' + nm, [ring(.928, 0), ring(.885, .0004)], white, bones=('antebraco' + nm,), outline=.0004, flip=None)
        band('Manga baixa tira' + nm, A, .605, .038, leather, .0035, .0045, bones=('antebraco' + nm,), outline=.0008)
        # the gold flower with a cyan heart on the outside of the forearm
        w, o = .755, .95 * s
        c = A.at(w, o, bell(np.array(w), np.array(o)) + .003)
        n = A.out(w, o)
        join('Flor' + nm, [star_piece(c, n, .019, 8, .62, .16, up=A._at(A.t, w)), ring_piece(c + n * .0015, n, .0088, .0018, 24, 8)], gold, bones=('antebraco' + nm,), outline=.0006, flip=None)
        join('Flor gema' + nm, [gem_piece(c + n * .0015, n, .0070)], cyan, bones=('antebraco' + nm,), outline=0, flip=None)
        # a gold star on the shoulder, two thin chains to the bow
        c = A.at(.155, .15 * s, .044)
    # the tail of the coat
    S = ('quadril', 'saia1.E', 'saia1.D', 'saia1.T', 'saia2.E', 'saia2.D', 'saia2.T')

    def tail(v, a, off, short=0.0):
        """v down it (0 the belt, 1 the hem), a round it."""
        v, a = np.broadcast_arrays(np.asarray(v, float), np.asarray(a, float))
        back = (1 - np.cos(a)) / 2  # 0 before, 1 behind
        hem = .60 - .27 * smooth(.25, 1, back) if not short else .84 - .10 * smooth(.25, 1, back)
        z = 1.030 + (hem - 1.030) * v
        rx = pchip([0, .12, .3, .65, 1, 1.2], [.122, .150, .183, .232, .285, .312], v.ravel()).reshape(v.shape)
        rb = pchip([0, .12, .3, .65, 1, 1.2], [.086, .118, .152, .205, .285, .320], v.ravel()).reshape(v.shape)
        rf = pchip([0, .12, .3, .65, 1, 1.2], [.086, .100, .108, .120, .135, .140], v.ravel()).reshape(v.shape)
        if short:
            q = 1 + .10 * v
            rx, rb, rf = (.140 + .078 * v ** .55) * q, (.102 + .092 * v ** .55) * q, (.100 + .044 * v ** .55) * q
        fold = np.cos(a * (13 if not short else 21) + .6 * np.sin(a * 3) + 1.2 * v) * (.004 + (.020 if not short else .012) * v) * smooth(0, .12, v)
        fold = fold + .006 * v * np.cos(a * 29 + 2)
        x = np.sin(a) * (rx + off + fold)
        y = .002 - np.where(np.cos(a) > 0, rf, rb) * np.cos(a) - np.cos(a) * (off + fold)
        return np.stack([x, y, np.broadcast_to(z, v.shape)], -1)

    def cloth(name, short, a0, mat, lining, rows, cols, lace_depth):
        a = np.linspace(a0, 2 * PI - a0, cols)
        vv, aa = np.meshgrid(np.linspace(0, 1, rows), a, indexing='ij')
        sheet(name, tail(vv, aa, 0, short), mat, bones=S, outline=.0012, flip=None)
        sheet(name + ' forro', tail(vv, aa, -.0035, short), lining, bones=S, outline=0, flip=None)['ghost'] = 1
        strip = lambda v0, v1, o: sheet(name + ' faixa %d' % (v0 * 100), tail(*np.meshgrid(np.linspace(v0, v1, 4), a, indexing='ij'), o, short), white if v1 - v0 < .02 else navy, bones=S, outline=0, flip=None)
        if not short:
            strip(.895, .945, .0010)
            strip(.878, .887, .0012)
            strip(.953, .962, .0012)
        else:
            strip(.86, .878, .0010)
        join(name + ' fio', [tube_piece(tail(np.full(400, 1.0 if short else .974), np.linspace(a0, 2 * PI - a0, 400), .0014, short), .0019 if short else .0014, seg=6)], gold, bones=S, outline=.0004, flip=None)
        fine = np.linspace(a0, 2 * PI - a0, 700)
        base, nxt = tail(np.full(700, .998), fine, -.001, short), tail(np.full(700, 1.04), fine, .001, short)
        down = unit(nxt - base)
        m = 44 if not short else 36
        uv = np.stack(np.meshgrid(np.linspace(0, 1, 700) * m / 2, [1, .66, .33, 0]), -1).reshape(-1, 2)
        p = np.array([base + down * lace_depth * k for k in (0, .33, .66, 1)])
        make(name + ' renda', p.reshape(-1, 3), grid(4, 700, False), lace, uv=uv, bones=S, outline=0, doubles=False, flip=None)
        for s, q in ((1, a0), (-1, 2 * PI - a0)):
            join(name + ' borda' + side_name(s), [tube_piece(tail(np.linspace(0, 1, 60), np.full(60, q), 0, short), .0034, seg=8)], white, bones=S, outline=.0006, flip=None)

    cloth('Cauda', 0, .98, blue, navy, 60, 420, .050)
    cloth('Cauda curta', 1, .80, white, white, 30, 360, .026)


def lower(M, black, leather, stock, white, gold, silver, cyan, lace, line_w):
    a = np.linspace(-PI, PI, 120, endpoint=False)
    z = np.linspace(.838, 1.03, 30)
    sheet('Short', np.array([TORSO.at(np.full(120, k), a, .003) for k in z]), black, closed=True, bones=('quadril', 'coxa.E', 'coxa.D'), outline=0, flip=None)['ghost'] = 1
    # two rows of small gold buttons and the seams of the flap between them
    join('Short botoes', [ball_piece(TORSO.at(k, s * .42, .0045), .0052, 14, (1, .5, 1)) for k in (.925, .898, .871) for s in (1, -1)], gold, bones=('quadril',), outline=.0005, flip=None)
    join('Short costuras', [strap_piece(TORSO, [(k, s * (.30 + .5 * (.95 - k))) for k in np.linspace(.945, .850, 6)], .0014, .0012, .003, 24, 2, 6) for s in (1, -1)], leather, bones=('quadril',), outline=0, flip=None)
    for s in (1, -1):
        L, nm = LEG[s], side_name(s)
        th, bt = ('quadril', 'coxa' + nm), ('coxa' + nm, 'perna' + nm, 'pe' + nm)
        S = lambda z_: leg_s(s, z_)
        q = np.linspace(0, 2 * PI, 180, endpoint=False)
        sheet('Short perna' + nm, L.skin(S(.905), S(.705), 34, 72, lambda ss, aa: .004 + .0045 * smooth(S(.80), S(.705), ss)), black, closed=True, bones=th, outline=.0011, flip=None)['ghost'] = 1
        down = np.tile(unit(L._at(L.t, S(.70))), (180, 1))
        ruffle('Short renda' + nm, L.at(S(.708), q, .0070), L.out(np.full(180, S(.70)), q), down, .026, 18, .0022, lace, closed=True, bones=th, flip=None)
        join('Short vivo' + nm, [tube_piece(L.at(np.full(120, S(.712)), np.linspace(0, 2 * PI, 120, endpoint=False), .0090), .0016, seg=6, up=L.out(np.full(120, S(.7)), np.linspace(0, 2 * PI, 120, endpoint=False)), closed=True),
                                strap_piece(L, [(S(k), 1.35 * s) for k in np.linspace(.88, .72, 8)], .0022, .0016, .0075, 30, 2, 6)], gold, bones=th, outline=.0004, flip=None)
        sheet('Meia' + nm, L.skin(S(.75), S(.09), 110, 72, .0012), white if s > 0 else stock, closed=True, bones=bt, outline=.0011, flip=None)['soft'] = 5
        if s > 0:
            # ribbons crossing over the white one, tied in a bow above the knee
            cross = []
            for turn in (1, -1):
                w = np.linspace(0, 1, 90)
                cross.append(strap_piece(L, np.stack([np.interp(w, [0, 1], [S(.655), S(.235)]), turn * w * PI * 6 + PI / 2 * 0], -1), .0085, .0018, .0014, 260, 4, 8))
            join('Fitas' + nm, cross, black, bones=bt, outline=.0006, flip=None)
            band('Fita alta' + nm, L, S(.660), .018, black, .0028, .0014, bones=bt, outline=.0007)
            bow('Fita laco' + nm, L.at(S(.660), .25, .005), L.out(S(.66), .25), .036, black, ('coxa' + nm,), tails=1.1)
        else:
            # the cyan band with the little heart, held to the shorts by a strap
            band('Faixa' + nm, L, S(.640), .040, white, .0024, .0014, bones=bt, outline=.0007)
            band('Faixa ciano' + nm, L, S(.640), .016, cyan, .0022, .0030, bones=bt, outline=0)
            join('Faixa ligas' + nm, [strap_piece(L, [(S(k), t) for k in np.linspace(.72, .650, 5)], .010, .0022, .0030, 16, 5, 8) for t in (.45, -1.0)], leather, bones=bt, outline=.0006, flip=None)
            n = L.out(S(.64), .45)
            c = L.at(S(.640), .45, .0075)
            u = arr(0, 0, 1)
            x = np.cross(u, n)
            t = np.linspace(0, 2 * PI, 40, endpoint=False)
            hx, hy = 16 * np.sin(t) ** 3 / 17, (13 * np.cos(t) - 5 * np.cos(2 * t) - 2 * np.cos(3 * t) - np.cos(4 * t)) / 17
            outline = c + x * (hx * .0125)[:, None] + u * (hy * .0125)[:, None]
            v = np.vstack([outline - n * .002, outline + n * .002, c + (outline - c) * .6 + n * .0042])
            join('Coracao' + nm, [(v, grid(3, 40, True) + [tuple(range(80, 120))])], gold, bones=bt, outline=.0007, flip=None)
            join('Coracao gema' + nm, [gem_piece(c + n * .0035, n, .0052)], cyan, bones=bt, outline=0, flip=None)
        boot(s, L, S, nm, leather, white, gold, silver, cyan, black)


def boot(s, L, S, nm, leather, white, gold, silver, cyan, black):
    B = ('perna' + nm, 'pe' + nm)
    turn = np.radians(9) * s
    ax = arr(np.sin(turn), -np.cos(turn), 0)  # toward the toes
    sx = arr(np.cos(turn), np.sin(turn), 0)
    root = arr(.069 * s, .020, 0)
    sheet('Bota cano' + nm, L.skin(S(.300), S(.095), 40, 72, lambda ss, aa: .0062 + .006 * smooth(S(.24), S(.30), ss) + .003 * smooth(S(.13), S(.095), ss)), leather, closed=True, bones=B, outline=.0012, flip=None)
    # sections from the heel to the toes: how far on, the middle's height, half width, half height
    sec = np.array([[-.046, .098, .006, .010], [-.040, .096, .022, .030], [-.020, .098, .0325, .044], [.010, .092, .0345, .045], [.045, .072, .0355, .040], [.080, .054, .0385, .033],
                    [.115, .040, .0410, .026], [.145, .034, .0370, .021], [.168, .030, .0260, .016], [.180, .027, .0100, .009]])
    f = catmull(sec, 60)
    q = np.linspace(0, 2 * PI, 40, endpoint=False)
    rows = []
    for y, h, w, t in f:
        up_ = np.sin(q)
        rows.append(root + ax * y + sx * (spow(np.cos(q), .85) * w)[:, None] + arr(0, 0, 1) * (h + np.where(up_ > 0, up_ * t, spow(up_, .55) * t * .8))[:, None])
    sheet('Bota pe' + nm, rows, leather, closed=True, caps=(True, True), bones=('pe' + nm,), outline=.0012, flip=None)
    # the white sole follows it, over a slender heel with a gold foot
    for name, m, g, z0, z1 in (('Bota sola', white, .0018, .011, -.001), ('Bota sola fio', gold, .0024, .0128, .0108)):
        ring = []
        for d in (z1, z0):
            pts = [root + ax * (y * 1.0) + sx * (w + g) * k + arr(0, 0, h - t * .8 - .010 + d) for k, part in ((1, f), (-1, f[::-1])) for y, h, w, t in part]
            ring.append(pts)
        r = np.array(ring)
        n = r.shape[1]
        make(name + nm, r.reshape(-1, 3), grid(2, n, True) + [tuple(range(n))[::-1], tuple(range(n, 2 * n))], m, bones=('pe' + nm,), outline=.0007, flip=None)
    heel = [(root - ax * .022 + arr(0, 0, z)) for z in (.060, .040, .020, .008)]
    join('Bota salto' + nm, [tube_piece(heel, np.linspace(.024, .0125, 16), n=16, seg=20, up=ax, rn=np.linspace(.022, .0115, 16), power=2.6)], leather, bones=('pe' + nm,), outline=.0010, flip=None)
    join('Bota salto pe' + nm, [tube_piece([root - ax * .022 + arr(0, 0, .010), root - ax * .022], .0140, n=4, seg=20, up=ax, power=2.6)], gold, bones=('pe' + nm,), outline=.0007, flip=None)
    # the white cuff turned down, straps, buckles, a star at the ankle
    q = np.linspace(-PI, PI, 72, endpoint=False)
    cuff = [L.at(S(h), q, o + .0035 * np.cos(q) * 0) for h, o in ((.292, .0065), (.306, .0100), (.309, .0140), (.300, .0175), (.275, .0190), (.262, .0190), (.262, .0165), (.285, .0130))]
    dip = .018 * np.exp(-(q / .5) ** 2)
    for r in cuff[4:7]:
        r[:, 2] -= dip
    sheet('Bota punho' + nm, cuff, white, closed=True, bones=('perna' + nm,), outline=.0010, flip=None)
    join('Bota punho fio' + nm, [tube_piece(np.array(cuff[5]) + arr(0, 0, .005), .0013, seg=6, up=L.out(np.full(72, S(.262)), q), closed=True)], gold, bones=('perna' + nm,), outline=.0004, flip=None)
    for h in (.215, .165):
        band('Bota tira %d' % (h * 1000) + nm, L, S(h), .022, black, .0032, .0068, bones=B, outline=.0008, tilt=lambda t: .008 * np.cos(t))
        join('Bota fivela %d' % (h * 1000) + nm, buckle(L.at(S(h) + .006, .85 * s, .0125), L.out(S(h), .85 * s), .017, .020, wire=.0018), gold, bones=B, outline=.0005, flip=None)
    c = root + ax * .062 + arr(0, 0, .105)
    n = unit(ax * .45 + arr(0, 0, 1))
    c = root + ax * .070 + arr(0, 0, .0945)
    bow('Bota laco' + nm, c, n, .026, white if s < 0 else black, ('pe' + nm,), up=-ax, tails=.6)


def hand(s, skin, leather, gold, cyan, M):
    nm = side_name(s)
    A = ARM[s]
    B = ('mao' + nm,)
    w = A.p[-1]
    d = unit(A.t[-1] + arr(.02 * s, -.10, -.12))  # along the hand
    th = arr(0, -1, 0)
    th = unit(th - d * np.dot(th, d))  # toward the thumb: she holds her palms to her sides
    pn = unit(np.cross(th, d)) * s  # out of the back of the hand
    if pn[0] * s < 0:
        pn = -pn
    P = lambda x, y, z: w + d * x + th * y + pn * z
    # the palm in its glove
    sec = np.array([[-.040, .0245, .0225, 0], [-.012, .0215, .0190, 0], [.008, .0240, .0165, 0], [.030, .0315, .0150, 0], [.055, .0360, .0135, .001], [.078, .0355, .0115, .001], [.088, .0320, .0080, 0]])
    f = catmull(sec, 36)
    q = np.linspace(0, 2 * PI, 32, endpoint=False)
    rows = [w + d * x + th * (spow(np.cos(q), .85) * a)[:, None] + pn * (np.sin(q) * b + c)[:, None] for x, a, b, c in f]
    sheet('Luva' + nm, rows, leather, closed=True, caps=(True, True), bones=B + ('antebraco' + nm,), outline=.0009, flip=None)
    fingers, gloves, nails = [], [], []
    for y, x, ln, r, curl in ((.0265, .080, .074, .0080, .30), (.0090, .085, .083, .0083, .42), (-.0085, .083, .076, .0079, .55), (-.0250, .076, .060, .0070, .72)):
        pts, a, at = [P(x - .010, y, 0)], .10 + curl * .15, P(x, y * 1.05, .000)
        pts.append(at)
        for part, k in ((.45, .4), (.30, .75), (.25, .55)):
            dr = d * np.cos(a) - pn * np.sin(a) + th * y * 1.5
            for _ in range(2):
                at = at + dr * ln * part / 2
                pts.append(at)
            a += curl * k
        p = catmull(pts, 34)
        u = np.linspace(0, 1, 34)
        rr = r * (1.05 - .24 * u) * (1 - .06 * np.exp(-((u - .35) / .06) ** 2)) * np.sqrt(np.clip(1 - np.clip((u - .93) / .072, 0, 1) ** 2, .02, 1))
        fingers.append(tube_piece(p, rr, seg=14, up=pn))
        gloves.append(tube_piece(p[:16], rr[:16] + .0013, seg=14, up=pn))
        nails.append(ball_piece(p[-4] + pn * rr[-6] * .78, .0040, 12, (.95, 1.5, .34), (th, unit(p[-2] - p[-8]), pn)))
    pts = [P(.012, .016, -.002), P(.030, .032, -.007), P(.052, .046, -.012), P(.074, .052, -.017), P(.092, .052, -.022)]
    p = catmull(pts, 30)
    u = np.linspace(0, 1, 30)
    rr = np.interp(u, [0, .3, .6, .85, 1], [.0120, .0102, .0086, .0080, .0076]) * np.sqrt(np.clip(1 - np.clip((u - .92) / .082, 0, 1) ** 2, .02, 1))
    fingers.append(tube_piece(p, rr, seg=14, up=pn))
    gloves.append(tube_piece(p[:16], rr[:16] + .0013, seg=14, up=pn))
    tn = unit(pn * .5 + th * .85)
    nails.append(ball_piece(p[-4] + tn * rr[-6] * .78, .0045, 12, (.95, 1.5, .34), (unit(np.cross(d, tn)), d, tn)))
    join('Dedos' + nm, fingers, skin, bones=B, outline=.0008, flip=None)
    join('Luva dedos' + nm, gloves, leather, bones=B, outline=.0006, flip=None)
    if 'nail' not in M:
        M['nail'] = toon('unha', '#BFE9FF', '#86BCEB', line=None, spec=.8, spec_size=.97, rim=0)
    join('Unhas' + nm, nails, M['nail'], bones=B, outline=0, flip=None)
    # gold round the wrist and a cyan stone on the back of the hand
    c = P(.046, 0, .0155)
    join('Luva ouro' + nm, [ring_piece(c, pn, .0098, .0018, 24, 8, up=d), star_piece(c - pn * .001, pn, .0195, 4, .45, .10, up=d)], gold, bones=B, outline=.0006, flip=None)
    join('Luva gema' + nm, [gem_piece(c, pn, .0078, up=d)], cyan, bones=B, outline=0, flip=None)


def great_key(gold, cyan):
    """The key she guards, floating aslant behind her: its ring low at her left, its teeth over her right shoulder."""
    axis = unit(arr(-.62, 0, .80))  # from the ring to the teeth
    n = arr(0, -1, 0)
    x = np.cross(axis, n)
    c0 = arr(.40, .285, .70)
    P = lambda u, v=0, w=0: c0 + axis * u + x * v + n * w
    k = []
    R = .135
    k.append(ring_piece(c0, n, R, .017, 72, 14, up=axis))
    k.append(ring_piece(c0, n, R - .024, .006, 72, 10, up=axis))
    k.append(ring_piece(c0, n, R + .020, .005, 72, 10, up=axis))
    for i in range(36):
        a = i / 36 * 2 * PI
        k.append(ball_piece(c0 + (axis * np.cos(a) + x * np.sin(a)) * R + n * .016, .0055, 10))
    for i in range(4):
        a = i * PI / 2
        o = axis * np.cos(a) + x * np.sin(a)
        k.append(tube_piece([c0 + o * .034, c0 + o * .075, c0 + o * (R - .014)], np.interp(np.linspace(0, 1, 20), [0, .3, .5, .7, 1], [.012, .008, .012, .008, .012]), n=20, seg=12))
        if i != 0:
            k.append(tube_piece([c0 + o * (R + .012), c0 + o * (R + .030), c0 + o * (R + .062)], np.interp(np.linspace(0, 1, 16), [0, .3, .55, 1], [.010, .006, .017, .001]), n=16, seg=12))
        b = a + PI / 4
        o = axis * np.cos(b) + x * np.sin(b)
        k.append(ring_piece(c0 + o * (R + .036), n, .024, .008, 32, 10, up=axis))
        k.append(ball_piece(c0 + o * (R + .036 + .034), .0085, 12))
    k.append(ring_piece(c0, n, .036, .009, 40, 12, up=axis))
    # the stem: collars, a twist cut round it, the ward and its teeth
    L0, L1 = R + .014, 1.15
    u = np.linspace(L0, L1, 260)
    r = np.full(260, .0185)
    for at, h, w in ((L0 + .02, .026, .016), (L0 + .055, .016, .008), (L0 + .085, .020, .010), (.52, .018, .010), (.545, .012, .008), (.57, .018, .010), (.86, .018, .010), (.885, .011, .008), (1.105, .012, .008), (1.13, .016, .008)):
        r += h * .75 * np.exp(-((u - at) / w) ** 2)
    k.append(tube_piece(P(0) + axis * u[:, None], r, seg=24, up=n))
    for lo, hi in ((L0 + .115, .50), (.59, .84)):
        w = np.linspace(0, 1, 170)
        for ph in (0, PI):
            a = w * (hi - lo) / .11 * 2 * PI * .5 + ph
            k.append(tube_piece(P(0) + axis * (lo + (hi - lo) * w)[:, None] + (x * np.cos(a)[:, None] + n * np.sin(a)[:, None]) * .0185, .0042, seg=8))
    k.append(ball_piece(P(L1 + .018), .021, 18))
    k.append(ball_piece(P(L1 + .045), .010, 14))

    def slab(u0, u1, v0, v1, t=.0125):
        a = np.linspace(0, 2 * PI, 24, endpoint=False)
        m, h = ((u0 + u1) / 2, (v0 + v1) / 2), ((u1 - u0) / 2, (v1 - v0) / 2)
        rows = []
        for g, w in ((1, -1), (1, 1)):
            for shrink, lift in (((.004, 0),) if False else (((0.0, .75), (.003, 1)) if w > 0 else ((.003, 1), (0.0, .75)))):
                rows.append([P(m[0] + spow(np.cos(q), .22) * (h[0] - shrink), m[1] + spow(np.sin(q), .22) * (h[1] - shrink), w * t * lift) for q in a])
        k.append((np.array(rows).reshape(-1, 3), grid(4, 24, True) + [tuple(range(24)), tuple(range(72, 96))]))
    # (teeth outward from her)
    e = 1
    for u0, u1, v0, v1 in ((.900, .934, .012, .165), (.934, 1.066, .012, .046), (.950, .968, .06, .150), (1.066, 1.095, .012, .165), (1.000, 1.030, .040, .165), (.934, .985, .135, .165), (1.045, 1.095, .135, .165)):
        slab(u0, u1, v0 * e, v1 * e)
    join('Chave', k, gold, bones=('chave',), outline=.0016, flip=None)
    join('Chave gema', [gem_piece(c0 + n * .004, n, .031, .75)], cyan, bones=('chave',), outline=0, flip=None)


def halo(cyan):
    """The halo of thorns, standing behind her head."""
    c, n = arr(0, .105, 1.735), unit(arr(0, -1, .10))
    up = unit(arr(0, .10, 1))
    x = np.cross(up, n)
    R = .150
    k = [ring_piece(c, n, R, .0055, 96, 10, up=up), ring_piece(c, n, R - .015, .0020, 96, 8, up=up)]
    rng = np.random.default_rng(5)
    for i in range(18):
        a = i / 18 * 2 * PI + rng.uniform(-.05, .05)
        o = up * np.cos(a) + x * np.sin(a)
        side = up * -np.sin(a) + x * np.cos(a)
        ln = (.060 if i % 3 == 0 else .034) * rng.uniform(.9, 1.1)
        bend = rng.uniform(-.25, .25)
        k.append(tube_piece([c + o * R, c + o * (R + ln * .5) + side * ln * bend * .3, c + o * (R + ln) + side * ln * bend], np.linspace(.0062, .0004, 10), n=10, seg=8))
        if i % 3 == 1:
            k.append(tube_piece([c + o * R, c + o * (R - .036) + side * .008], np.linspace(.0045, .0004, 8), n=8, seg=8))
    join('Aureola', k, cyan, bones=('aureola',), outline=0, flip=None)
    stars = []
    for p, r in (((-.42, -.25, 1.62), .040), ((.47, -.18, 1.50), .030), ((-.56, -.12, 1.18), .026), ((.60, -.22, 1.05), .038), ((-.38, -.32, .74), .030), ((.36, -.30, .42), .024),
                 ((-.50, .10, .40), .034), ((.30, .12, 1.93), .026), ((-.25, .20, 1.98), .018), ((.55, .18, .20), .020), ((-.22, -.36, .22), .018), ((.24, -.38, 1.70), .014)):
        stars.append(star_piece(p, (0, -1, 0), r, 4, .20, .16))
        stars.append(star_piece(np.array(p) + arr(0, .001, 0), (0, -1, 0), r * .55, 4, .30, .16, up=(1, 0, 1)))
    join('Estrelas', stars, cyan, bones=('estrelas',), outline=0, flip=None, smooth_shade=False)
