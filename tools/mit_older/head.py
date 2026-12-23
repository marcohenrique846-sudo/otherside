"""The older Mit's head: face, ears, neck, and her hair, grown to the hips."""
from kit import *

CHIN = 1.455
H = 0.245
BACK = 0.004  # the skull's middle line

# t (chin 0 .. crown 1): half width, front y, back y, y of the widest place, squareness
HEAD = np.array([
    [0.000, .0060, -.0800, -.0660, -.0730, 2.0],
    [0.015, .0165, -.0828, -.0500, -.0670, 2.0],
    [0.050, .0290, -.0838, -.0220, -.0560, 2.0],
    [0.100, .0440, -.0835, .0060, -.0420, 2.0],
    [0.170, .0590, -.0835, .0300, -.0260, 2.05],
    [0.250, .0705, -.0838, .0520, -.0120, 2.15],
    [0.340, .0790, -.0838, .0740, -.0040, 2.25],
    [0.430, .0835, -.0842, .0900, .0020, 2.30],
    [0.520, .0860, -.0880, .1000, .0040, 2.25],
    [0.620, .0880, -.0915, .1050, .0040, 2.15],
    [0.720, .0880, -.0895, .1040, .0040, 2.10],
    [0.810, .0825, -.0815, .0950, .0040, 2.05],
    [0.890, .0700, -.0660, .0790, .0050, 2.0],
    [0.950, .0500, -.0450, .0570, .0060, 2.0],
    [0.985, .0280, -.0230, .0350, .0070, 2.0],
    [1.000, .0010, .0060, .0080, .0070, 2.0]])


def skull(t, a, off=0.0):
    """The head's skin at height t and angle a (0 = the face, + her left), stood off."""
    t, a, off = np.broadcast_arrays(np.asarray(t, float), np.asarray(a, float), np.asarray(off, float))
    v = pchip(HEAD[:, 0], HEAD[:, 1:], t.ravel()).reshape(t.shape + (5,))
    s, c = np.sin(a), np.cos(a)
    e = 2 / v[..., 4]
    grow = 1 + off / 0.09
    x = v[..., 0] * spow(s, e)
    ym = v[..., 3]
    y = np.where(c > 0, ym + (v[..., 1] - ym) * spow(np.abs(c), e), ym + (v[..., 2] - ym) * spow(np.abs(c), e))
    z = CHIN + t * H
    mid = CHIN + 0.55 * H
    return np.stack([x * grow, BACK + (y - BACK) * grow, mid + (z - mid) * grow], -1)


def face_shape(p):
    """Nose, lips, the hollows of the eyes, on the front of the head."""
    p = p.copy()
    x, y, z = p[..., 0], p[..., 1], p[..., 2] - CHIN
    front = smooth(-.045, -.070, y)
    nose = .0105 * np.exp(-(x / .0062) ** 2) * np.where(z < .0565, np.exp(-((z - .0565) / .0052) ** 2), np.exp(-((z - .0565) / .017) ** 2))
    bridge = .0035 * np.exp(-(x / .009) ** 2) * np.exp(-((z - .082) / .018) ** 2)
    lips = .0022 * np.exp(-(x / .012) ** 2) * (np.exp(-((z - .0365) / .0035) ** 2) + 1.1 * np.exp(-((z - .0275) / .0042) ** 2))
    line = -.0010 * np.exp(-(x / .014) ** 2) * np.exp(-((z - .0322) / .0018) ** 2)
    eyes = -.0050 * np.exp(-((np.abs(x) - .039) / .019) ** 2) * np.exp(-((z - .091) / .014) ** 2)
    cheek = .0025 * np.exp(-((np.abs(x) - .045) / .02) ** 2) * np.exp(-((z - .060) / .018) ** 2)
    p[..., 1] = y - front * (nose + bridge + lips + line + eyes + cheek)
    return p


def build_face(skin, texture_skin, dark):
    rows, cols = 150, 168
    # closer rows over the face, closer columns at the front
    t = np.concatenate([np.linspace(0, .04, 12, endpoint=False), np.linspace(.04, .60, 104, endpoint=False), np.linspace(.60, 1, 34)])
    b = np.linspace(-1, 1, cols, endpoint=False)
    a = np.pi * (0.62 * b + 0.38 * b ** 3)
    tt, aa = np.meshgrid(t, a, indexing='ij')
    p = face_shape(skull(tt, aa))
    uv = np.stack([(p[..., 0] + .11) / .22, (p[..., 2] - CHIN + .01) / .27], -1)
    uv[p[..., 1] > -.01] = (0.5, 0.97)
    f = [x[::-1] for x in grid(rows, cols, True)]
    f = [x[::-1] for x in f]
    n = rows * cols
    f.append(tuple(range(cols))[::-1])
    ob = make('Rosto', p.reshape(-1, 3), f, texture_skin, bones=('cabeca',), outline=.0010, uv=uv.reshape(-1, 2), doubles=False)
    ob['soft'] = 5
    # the light runs over the face as over an egg: no little shadows by the nose
    me = ob.data
    co = np.array([v.co for v in me.vertices])
    egg = unit((co - arr(0, .012, CHIN + .115)) / arr(.088, .098, .150))
    real = np.array([v.normal for v in me.vertices])
    w = (smooth(.02, -.03, co[:, 1]) * smooth(CHIN - .002, CHIN + .012, co[:, 2]) * .85)[:, None]
    me.normals_split_custom_set_from_vertices([tuple(v) for v in unit(egg * w + real * (1 - w))])

    for s in (1, -1):
        # an ear: a leaf with a rolled rim
        c = arr(.0835 * s, .012, CHIN + .092)
        out = unit(arr(.55 * s, .50, .0))
        up = unit(arr(.10 * s, .18, 1))
        across = unit(np.cross(up, out)) * s
        rim = []
        for k in np.linspace(0, 1, 40):
            q = 2 * np.pi * k
            h = np.cos(q)
            wv = np.sin(q) * (.0125 + .0035 * h)
            rim.append(c + up * (h * .0275) + out * (.0065 + wv * .9) + across * (wv * .25))
        rim = np.array(rim)
        mid = rim.mean(0) - out * .004
        layers = np.array([mid + (rim - mid) * k - across * 0 + out * o for k, o in ((.02, -.002), (.55, -.003), (.8, .001), (1.0, .0025), (1.04, .0), (.9, -.006), (.5, -.010))])
        sheet('Orelha.' + 'ED'[s < 0], layers, skin, closed=True, bones=('cabeca',), outline=.0008, flip=None)
        # a little gold star for an earring, and a drop of cyan
    neck = Loft([(1.360, 0, .018, .062, .042, .050, 2), (1.385, 0, .018, .049, .040, .046, 2), (1.42, 0, .012, .0425, .041, .043, 2),
                 (1.47, 0, .008, .0415, .041, .043, 2), (1.515, 0, .008, .043, .040, .046, 2)])
    sheet('Pescoco', neck.skin(1.36, 1.515, 30, 48), skin, closed=True, bones=('pescoco', 'peito', 'cabeca'), outline=.0010)['soft'] = 6
    return neck


# ---------------------------------------------------------------- hair

LOCKS = []


def lock(path, width, thick=.011, up=None, n=44, root=.14, belly=.45, lens=1.0, seg=10, sharp=1.6, rise=.35):
    """One lock: wide at its belly, ending in a point, its outside round and its inside nearly flat; `up` faces outward."""
    p = catmull(path, n)
    s = np.linspace(0, 1, n)
    w = np.where(s < belly, root + (1 - root) * np.sin(np.clip(s / belly, 0, 1) * np.pi / 2), (1 - np.clip((s - belly) / (1 - belly), 0, 1) ** sharp) ** .9)
    w = np.maximum(w, .02) * width / 2
    th = np.minimum((.12 + .88 * smooth(0, rise, s)) * thick / 2, w * .9)
    t, side, nor = frames(p, up if up is not None else p - arr(0, BACK, CHIN + .13))
    a = np.linspace(0, 2 * np.pi, seg, endpoint=False)
    c, q = np.cos(a), np.sin(a)
    q = np.where(q > 0, q, q * .35)
    v = p[:, None] + side[:, None] * c[None, :, None] * w[:, None, None] + nor[:, None] * q[None, :, None] * th[:, None, None]
    # the edges curl in to what is under them
    v = v - nor[:, None] * (c ** 2)[None, :, None] * (w ** 2 * 5.5 * lens)[:, None, None]
    f = [x[::-1] for x in grid(n, seg, True)] + [tuple(range(seg)), tuple(range((n - 1) * seg, n * seg))[::-1]]
    uv = np.stack(np.meshgrid(np.linspace(0, 1, seg), s), -1).reshape(-1, 2)
    LOCKS.append((v.reshape(-1, 3), f, uv, np.repeat(s, seg)))


def flush(name, mat, bones, outline=.0011, along=(0.0, 1.0)):
    v, f, uv, al, ids, n = [], [], [], [], [], 0
    for i, (a, b, c, d) in enumerate(LOCKS):
        v.append(a)
        f += [tuple(k + n for k in x) for x in b]
        uv.append(c)
        al.append(along[0] + (along[1] - along[0]) * d)
        ids.append(np.full(len(a), (i * .618) % 1))
        n += len(a)
    LOCKS.clear()
    ob = make(name, np.vstack(v), f, mat, bones=bones, outline=outline, uv=np.vstack(uv), doubles=False)
    for key, val in (('along', np.concatenate(al)), ('lock', np.concatenate(ids))):
        ob.data.attributes.new(key, 'FLOAT', 'POINT').data.foreach_set('value', val.astype(np.float32))
    ob['soft'] = 3
    return ob


def over(a, ts, off):
    """A way over the skull at angle a, through heights ts, stood off by off (one or one each)."""
    return [skull(t, a, o) for t, o in zip(ts, np.broadcast_to(off, len(ts)))]


def build_hair(hair):
    rng = np.random.default_rng(11)
    d = np.radians
    # the cap that all of it grows from
    t = np.linspace(.20, 1, 40)
    a = np.linspace(-np.pi, np.pi, 96, endpoint=False)
    tt, aa = np.meshgrid(t, a, indexing='ij')
    line = np.interp(np.abs(aa), d([0, 40, 62, 80, 100, 130, 180]), [.80, .76, .62, .50, .34, .20, .16])
    ob = sheet('Cabelo base', skull(line + (1 - line) * (tt - .20) / .80, aa, .006), hair, closed=True, bones=('cabeca',), outline=.0010)
    for key in ('along', 'lock'):
        ob.data.attributes.new(key, 'FLOAT', 'POINT')
    whorl = skull(.998, 0, .010) + arr(0, 0, .010)

    def up_top(t, p):
        """The hair stands a little off the crown: a rounder head."""
        return p + arr(0, 0, .012) * smooth(.72, 1, t)

    # ---- the bangs, as she has always worn them: a lock between the eyes, longer to the sides
    def bang(ang, end, width, drift=0.0, off=.014, thick=.013, start=1.0, flick=.0, sharp=1.7):
        pts = [up_top(tq, skull(tq, d(ang * k), off * m)) for tq, k, m in ((start, .8, .55), (.955, .85, .7), (.86, .92, .9), (.74, 1, 1), (.63, 1, 1.15))]
        for q in (.4, .75, 1.0):
            h = .63 + (end - .63) * q
            pts.append(skull(max(h, .10), d(ang + drift * q ** 1.6), off * 1.2 + .003 * q + flick * q ** 2))
        lock(pts, width, thick, n=50, belly=.62, sharp=sharp)

    # under: a full fringe; over it the big points
    for ang, end, w in ((-34, .50, .046), (-14, .52, .044), (6, .53, .044), (25, .51, .046), (-52, .44, .044), (45, .45, .046)):
        bang(ang, end, w, drift=ang * .12, off=.010, thick=.010)
    bang(1, .40, .036, drift=4, off=.018, flick=.002)
    bang(-17, .455, .046, drift=-8, off=.016)
    bang(20, .44, .048, drift=9, off=.016)
    bang(-38, .395, .050, drift=-9, off=.017)
    bang(41, .375, .050, drift=9, off=.017)
    bang(-60, .315, .050, drift=-5, off=.015)
    bang(62, .30, .050, drift=5, off=.015)
    # the parted small points between them
    for ang, end, w, dr in ((-8, .47, .014, 6), (10.5, .455, .013, -5), (-28, .415, .014, 8), (31, .405, .013, -7), (-49, .36, .014, 6), (52, .35, .013, -6)):
        bang(ang, end, w, drift=dr, off=.021, thick=.006, sharp=1.2)
    flush('Cabelo franja', hair, ('cabeca',), along=(0, .30))

    def fall(ang, zend, width, x1, y1, off, bend=0.0, thick=.013, tip=0.0, n=80, belly=.55, wave=.0, phase=0.0, lens=.8, low=.40, sharp=1.7):
        """From the whorl over the skull, then down by (x1, y1) to zend; bend: how far it bellies out, tip: how its end turns out."""
        s = 1 if ang >= 0 else -1
        pts = [up_top(tq, skull(tq, d(ang) * k, off * m)) for tq, k, m in ((1.0, .85, .5), (.95, .9, .75), (.84, .97, 1), (.70, 1, 1.1), (.55, 1, 1.2), (low, 1, 1.25))]
        p0 = pts[-1]
        for q in (.16, .34, .54, .76, 1.0):
            z = p0[2] + (zend - p0[2]) * q
            k = smooth(0, .60, q)
            x = p0[0] + (x1 - p0[0]) * k + s * (bend * np.sin(q * np.pi) + tip * q ** 3)
            y = p0[1] + (y1 - p0[1]) * k + wave * np.sin(q * 5 + phase) * q + abs(tip) * .5 * q ** 3 * np.sign(y1 + .02)
            pts.append(arr(x + wave * np.sin(q * 5.6 + phase * 1.7) * q, y, z))
        m = catmull(pts, n)
        round_ = unit(m - arr(0, BACK, CHIN + .13))
        flat = unit(np.stack([m[:, 0] * 1.6, m[:, 1] * .9 + .02, np.zeros(n)], -1))
        k = smooth(CHIN + .13, CHIN - .02, m[:, 2])[:, None]
        lock(pts, width, thick, up=unit(round_ * (1 - k) + flat * k), n=n, belly=belly, lens=lens, seg=12, rise=.25, sharp=sharp)

    # ---- the locks that frame the face, to the chest
    for s in (1, -1):
        e = 0 if s > 0 else 1
        fall(s * 78, 1.235 + .03 * e, .044, .100 * s, -.060, .016, bend=.006, tip=-.012, belly=.42)
        fall(s * 70, 1.330 - .02 * e, .030, .088 * s, -.076, .020, bend=.006, tip=-.010, thick=.010, belly=.42)
        fall(s * 92, 1.290 - .03 * e, .046, .112 * s, -.030, .014, bend=.006, tip=.010, belly=.45)
        fall(s * 84, 1.180 + .05 * e, .016, .106 * s, -.066, .022, bend=.004, tip=.008, thick=.007, belly=.45)
    flush('Cabelo mechas', hair, ('cabeca',), along=(0, .8))

    # ---- the back: layers over the shoulder blades, down to the hips, ending in points that turn out
    def layer(count, first, zend, jag, width, spread, depth, off, tip, wave, thick, seed, belly=.62, sharp=2.4):
        for i, ang in enumerate(np.linspace(first, 360 - first, count)):
            g = ang if ang <= 180 else ang - 360
            x, c = np.sin(d(ang)), -np.cos(d(ang))
            j = ((i * 5 + seed) % 7 - 3) / 3
            fall(g, zend + jag * j + .05 * abs(x), width * (1 + .15 * j), spread * x, depth * (.45 + .55 * c), off, bend=.010, tip=tip * (.5 + abs(x)), wave=wave, phase=i * 1.9 + seed,
                 thick=thick, belly=belly, sharp=sharp)

    layer(11, 102, .90, .040, .098, .165, .118, .008, .034, .012, .018, 0)
    layer(9, 110, 1.02, .050, .088, .175, .140, .014, .044, .014, .018, 3)
    layer(7, 116, 1.17, .045, .072, .168, .152, .019, .040, .014, .014, 1)
    layer(7, 106, .97, .070, .020, .200, .150, .021, .055, .020, .008, 5, sharp=1.5)
    layer(6, 120, 1.34, .030, .046, .120, .135, .021, .034, .006, .011, 2, belly=.55, sharp=1.8)
    flush('Cabelo longo', hair, ('cabeca', 'cabelo1', 'cabelo2'), along=(0, 1))

    # ---- the lock that will not lie down
    lock([whorl + arr(0, .004, -.012), whorl + arr(.002, -.002, .018), whorl + arr(.012, -.014, .042), whorl + arr(.034, -.030, .050), whorl + arr(.050, -.044, .034)],
         .017, .007, up=arr(-.4, .2, 1), n=34, root=.7, belly=.35)
    lock([whorl + arr(0, .006, -.012), whorl + arr(-.006, .004, .014), whorl + arr(-.020, .008, .026), whorl + arr(-.034, .010, .020)],
         .010, .005, up=arr(.4, .2, 1), n=24, root=.7, belly=.35)
    flush('Cabelo rebelde', hair, ('cabeca',), along=(0, .4))
