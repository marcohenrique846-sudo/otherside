"""Marco's own drawing laid on the meshes: each texel finds its place in the views of the sheet that see it, and takes its colour there.

sheet/view0 (front), view1 (front, from her left), view2 (her left side), view4 (back): the sheet cleaned into flat tones at 4 texels a
pixel, from its row 60 down. In sheet pixels x = C - 10 X cos + 10 Z sin (the view's turn), y = 702 - 10 Y; her right arm and side, hidden in the
side view, take the other side's. What hides a piece there (key, wheel, hands) is told by its colour, and filled from around."""
import os

import numpy as np
from PIL import Image, ImageDraw

HERE = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'sheet')
TOP, K = 60, 4
#        left edge, middle, turn
VIEWS = {0: (0, 150., 0.), 1: (290, 414., 37.), 2: (570, 667., 90.), 4: (1040, 1195.3, 180.)}
_img, _ok, _veil = {}, {}, {}


def image(v):
    if v not in _img:
        _img[v] = np.asarray(Image.open(os.path.join(HERE, 'view%d.png' % v)).convert('RGB')).astype(np.float32)
    return _img[v]


def place(v, p):
    _, c, t = VIEWS[v]
    t = np.radians(t)
    return c - 10 * p[..., 0] * np.cos(t) + 10 * p[..., 2] * np.sin(t), 702 - 10 * p[..., 1]


def toward(v):
    """From her to the eye."""
    t = np.radians(VIEWS[v][2])
    return np.array([-np.sin(t), 0, -np.cos(t)])


def kinds(a):
    r, g, b = a[..., 0], a[..., 1], a[..., 2]
    hi, lo = a.max(-1), a.min(-1)
    back = hi < 24
    if back.ndim > 1:  # black lines inside the drawing are ink; only broad black is the empty sheet
        back = back & ~worn(~worn(back, 5), 7)
    gold = (r - b > 48) & (g - b > 22) & (r > 80)
    cyan = (b - r > 55) & (g - r > 48) & (hi > 90)
    skin = (r - b > 9) & (r > 190) & (g > 150) & ~gold
    return back, gold, cyan, skin, hi, lo, r, g, b


def accepts(kind, a):
    back, gold, cyan, skin, hi, lo, r, g, b = kinds(a)
    if kind == 'hair':
        return (lo > 118) & (b >= r - 8) & ~cyan
    if kind == 'skin':
        return skin | (r - b > 9) & (r > 170) & (g > 120) & ~gold
    if kind == 'neck':
        return (skin | (hi < 90) & ~gold & (hi > 20)) & ~back
    if kind == 'blue':
        return (hi > 95) & (b - r > 14) & ~cyan | (lo > 205) & (b >= r - 4)
    if kind == 'sleeve':
        return ~back & ~gold & ~cyan & ~skin
    if kind == 'corset':
        return ~back & ~gold & ~cyan & ~((b - r > 50) & (hi > 110))
    if kind == 'cloth':
        return ~back & ~gold & ~cyan & ~skin & (hi > 105)
    if kind == 'dark':
        return ~back & ~gold & ~cyan & ~skin & ~((b - r > 40) & (hi > 110))
    if kind == 'leg':
        return ~back & ~gold & ~cyan & ~((b - r > 26) & (hi > 80))
    if kind == 'boot':  # no fringe, no trim
        return ~back & ~gold & ~cyan & (hi < 112) & ~((b - r > 26) & (hi > 80))
    if kind == 'gold':
        return gold | cyan & (b > 90)
    if kind == 'metal':
        return (r > b + 14) & (hi > 45) & ~skin | cyan
    if kind == 'any':
        return ~back
    raise KeyError(kind)


def worn(m, n):
    """The mask n texels thinner."""
    for _ in range(n):
        q = np.pad(m, 1, mode='edge')
        m = q[1:-1, 1:-1] & q[:-2, 1:-1] & q[2:, 1:-1] & q[1:-1, :-2] & q[1:-1, 2:]
    return m


def allowed(v, kind, skip, thin):
    key = (v, kind, str(skip), thin)
    if key not in _ok:
        a = image(v)
        if (v, kind, thin) not in _ok:
            m = accepts(kind, a)
            _ok[v, kind, thin] = worn(m, thin), m
        m, whole = _ok[v, kind, thin]
        for q in (skip or {}).get(v, ()):
            im = Image.new('L', (a.shape[1], a.shape[0]), 0)
            ImageDraw.Draw(im).polygon([((x - VIEWS[v][0]) * K, (y - TOP) * K) for x, y in q], fill=255)
            hole = np.asarray(im) > 0
            m, whole = m & ~hole, whole & ~hole
        _ok[key] = m & ~whole_veil(v) if kind != 'gold' else m, whole
    return _ok[key]


EYES = {0: (114, 156, 188, 180), 2: (634, 158, 656, 182)}


def whole_veil(v):
    """Where the key, a wheel, the halo or a star stands before her."""
    if v not in _veil:
        _, gold, cyan, *_ = kinds(image(v))
        m = gold | cyan
        if v in EYES:  # her eyes are golden too, and stand before nothing
            x0, y0, x1, y1 = EYES[v]
            m[int((y0 - TOP) * K):int((y1 - TOP) * K), int((x0 - VIEWS[v][0]) * K):int((x1 - VIEWS[v][0]) * K)] = False
        _veil[v] = ~worn(~m, 13)
    return _veil[v]


def look(v, x, y, kind, skip, thin):
    a = image(v)
    ok, whole = allowed(v, kind, skip, thin)
    x, y = (x - VIEWS[v][0]) * K - .5, (y - TOP) * K - .5
    inside = (x >= 0) & (y >= 0) & (x < a.shape[1] - 1) & (y < a.shape[0] - 1)
    x, y = np.clip(x, 0, a.shape[1] - 1.01), np.clip(y, 0, a.shape[0] - 1.01)
    i, j = x.astype(int), y.astype(int)
    f, g = (x - i)[..., None], (y - j)[..., None]
    c = (a[j, i] * (1 - f) + a[j, i + 1] * f) * (1 - g) + (a[j + 1, i] * (1 - f) + a[j + 1, i + 1] * f) * g
    n, m = np.rint(y).astype(int), np.rint(x).astype(int)
    return c, ok[n, m] & inside, whole[n, m] & inside, ~whole_veil(v)[n, m] & inside


def trace(p, n, kind, views, skip=None, thin=3, mirror=True, sharp=7, least=.10, lead=None, far=None):
    """Colours for places p looking along n: (rgb, how sure, whether the drawing has this piece there)."""
    shape = p.shape[:-1]
    p, n = p.reshape(-1, 3).astype(np.float32), n.reshape(-1, 3).astype(np.float32)
    num, den = np.zeros(p.shape, np.float32), np.zeros(len(p), np.float32)
    here, seen = np.zeros_like(den), np.zeros_like(den)

    def add(v, turn, spots, skip, num, den, here, seen):
        flip = np.array([-1 if turn else 1, 1, 1], np.float32)
        f = (n[spots] * flip) @ toward(v).astype(np.float32)
        see = f > least
        spots, w = spots[see], f[see] ** sharp
        if len(spots):
            c, ok, whole, open_ = look(v, *place(v, p[spots] * flip), kind, skip, thin)
            num[spots] += c * (w * ok)[:, None]
            den[spots] += w * ok
            g = w * (lead or {}).get(v, 1) * open_
            here[spots] += g * whole
            seen[spots] += g
    every = np.arange(len(p))
    for v in views:
        add(v, 0, every, skip, num, den, here, seen)
        if mirror and v not in (0, 4):
            add(v, 1, every, far if far and v == 2 else skip, num, den, here, seen)
    if mirror:  # the front and the back have both halves: the other one only where this is hidden
        spots = np.nonzero((den < 1e-6) | (seen < 1e-6))[0]
        num2, den2, here2, seen2 = np.zeros_like(num), np.zeros_like(den), np.zeros_like(den), np.zeros_like(den)
        for v in views:
            if v in (0, 4):
                add(v, 1, spots, skip, num2, den2, here2, seen2)
        use = den < 1e-6
        num[use], den[use] = num2[use], den2[use]
        use = seen < 1e-6
        here[use], seen[use] = here2[use], seen2[use]
    here[seen < 1e-6] = 1e-9  # nobody can tell: it stays
    return (num / np.maximum(den, 1e-9)[:, None]).reshape(*shape, 3), (den > 1e-6).reshape(shape), (here / np.maximum(seen, 1e-9)).reshape(shape)


def fill(c, ok):
    """Unseen places take what lies around them: the picture halved until nothing is missing, then brought back."""
    c, ok = c.astype(np.float32) * ok[..., None], ok.astype(np.float32)
    stack = []
    while min(ok.shape) > 1 and (ok < .5).any() and len(stack) < 12:
        stack.append((c, ok))
        h, w = ok.shape
        q, o = np.pad(c, ((0, h % 2), (0, w % 2), (0, 0)), mode='edge'), np.pad(ok, ((0, h % 2), (0, w % 2)), mode='edge')
        s = o.reshape(o.shape[0] // 2, 2, -1, 2).sum((1, 3))
        z = q.reshape(q.shape[0] // 2, 2, -1, 2, 3).sum((1, 3))
        c, ok = z / np.maximum(s, 1)[..., None], (s > 0).astype(np.float32)
        c = c * ok[..., None]
    for d, o in stack[::-1]:
        h, w = o.shape
        up = np.asarray([np.asarray(Image.fromarray(c[..., k]).resize((w, h), Image.BILINEAR)) for k in range(3)]).transpose(1, 2, 0)
        c = np.where(o[..., None] > .5, d, up)
    return c
