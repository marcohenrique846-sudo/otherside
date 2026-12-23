"""Clean line work on a sheet's own texture. Curves and shapes are given in the places of Marco's sheet (a view and its pixels), by the angle
round the form and the height, or by (across, down) 0..1; every edge is drawn at four times the size and brought down, so it stays sharp close by."""
import numpy as np
from PIL import Image, ImageDraw

from low import catmull, rgb, unit

SS = 4
#        middle, turn: in the sheet's pixels x = middle - 10 X cos + 10 Z sin, y = 702 - 10 Y
VIEWS = {0: (150., 0.), 1: (414., 37.), 2: (667., 90.), 4: (1195.3, 180.)}


def place(v, p):
    c, t = VIEWS[v]
    t = np.radians(t)
    return np.stack([c - 10 * p[..., 0] * np.cos(t) + 10 * p[..., 2] * np.sin(t), 702 - 10 * p[..., 1]], -1)


def toward(v):
    t = np.radians(VIEWS[v][1])
    return np.array([-np.sin(t), 0, -np.cos(t)])


def color_of(c):
    return np.array(rgb(c) if isinstance(c, str) else c, float)


def curve(pts, n=40):
    """A smooth line through places of the plane."""
    p = np.asarray(pts, float)
    return p if len(p) < 3 else catmull(np.c_[p, np.zeros(len(p))], n)[:, :2]


class Ink:
    def __init__(self, c, p, n, us, vs, closed, group, density, angles, spread):
        self.c, self.closed, self.k = c, closed, density
        self.h, self.w = c.shape[:2]
        self.us, self.vs, self.angles, self.heights = us, vs, np.degrees(angles), p[:, :, 1].mean(1)
        self._p, self._n, self._group, self._spread, self._pins = p, n, group, spread, {}

    # ------------------------------------------------ where every texel is

    @property
    def p(self):
        return self._spread(self._p, self.us, self.vs, self.w, self.h, self.closed)

    @property
    def y(self):
        return np.interp((np.arange(self.h) + .5) / self.h, self.vs, self.heights)[:, None] * np.ones(self.w)

    @property
    def a(self):
        return np.interp((np.arange(self.w) + .5) / self.w, self.us, self.angles)[None] * np.ones((self.h, 1))

    @property
    def u(self):
        return ((np.arange(self.w) + .5) / self.w)[None] * np.ones((self.h, 1))

    @property
    def v(self):
        return ((np.arange(self.h) + .5) / self.h)[:, None] * np.ones(self.w)

    # ------------------------------------------------ places -> texels

    def uv(self, pts):
        return np.asarray(pts, float) * [self.w, self.h]

    def ay(self, pts):
        """(degrees round it, + toward her left; height)."""
        q = np.asarray(pts, float)
        g = self.heights
        s = 1 if g[-1] > g[0] else -1
        return np.stack([np.interp(q[:, 0], self.angles, self.us) * self.w, np.interp(s * q[:, 1], s * g, self.vs) * self.h], -1)

    def see(self, view, pts, mirror=False):
        """Places of a view of the sheet -> where they fall on this piece, as she stands in it. mirror: her other side, the same."""
        key = (view, mirror)
        if key not in self._pins:
            from build import stance_of
            gw, gh = max(self.w // 5, 24), max(self.h // 5, 24)
            turned, moved = stance_of(self._group)
            p = self._spread(self._p, self.us, self.vs, gw, gh, self.closed) @ turned.T + moved
            n = unit(self._spread(self._n, self.us, self.vs, gw, gh, self.closed)) @ turned.T
            flip = np.array([-1 if mirror else 1, 1, 1])
            self._pins[key] = place(view, p * flip), (n * flip) @ toward(view) > .03, gw, gh
        at, seen, gw, gh = self._pins[key]
        out = []
        flat, idx = at[seen], np.argwhere(seen)
        for q in np.asarray(pts, float):
            i, j = idx[np.argmin(((flat - q) ** 2).sum(-1))].astype(float)
            for _ in range(4):  # between the texels
                a, b = int(np.clip(i, 1, gh - 2)), int(np.clip(j, 1, gw - 2))
                dj, di = (at[a, b + 1] - at[a, b - 1]) / 2, (at[a + 1, b] - at[a - 1, b]) / 2
                e = q - (at[a, b] + dj * (j - b) + di * (i - a))
                m = np.stack([dj, di], 1)
                if abs(np.linalg.det(m)) < 1e-4:
                    break
                s = np.clip(np.linalg.solve(m, e), -1.2, 1.2)
                j, i = np.clip(j + s[0], 0, gw - 1), np.clip(i + s[1], 0, gh - 1)
            out.append(((j + .5) / gw * self.w, (i + .5) / gh * self.h))
        return np.array(out)

    # ------------------------------------------------ drawing

    def wash(self, mask, color, alpha=1.0):
        m = np.clip(np.asarray(mask, float) * alpha, 0, 1)[..., None]
        self.c[..., :3] = self.c[..., :3] * (1 - m) + color_of(color) * m

    def _unrolled(self, q):
        q = np.array(q, float)
        if self.closed:
            d = np.diff(q[:, 0])
            q[1:, 0] -= np.cumsum(np.round(d / self.w)) * self.w
        return q

    def _mask(self, polys):
        """(x0, y0, coverage) of polygons in texels, or None."""
        q = np.vstack(polys)
        x0, y0 = np.floor(q.min(0)).astype(int) - 1
        x1, y1 = np.ceil(q.max(0)).astype(int) + 1
        x0, y0, x1, y1 = max(x0, 0), max(y0, 0), min(x1, self.w), min(y1, self.h)
        if x1 <= x0 or y1 <= y0:
            return None
        im = Image.new('L', ((x1 - x0) * SS, (y1 - y0) * SS), 0)
        d = ImageDraw.Draw(im)
        for r in polys:
            d.polygon([((x - x0) * SS, (y - y0) * SS) for x, y in r], fill=255)
        return x0, y0, np.asarray(im.reduce(SS)).astype(float) / 255

    def _lay(self, polys, color, alpha, fade):
        for off in ((-self.w, 0, self.w) if self.closed else (0,)):
            got = self._mask([r + [off, 0] for r in polys])
            if got is None:
                continue
            x, y, m = got
            m = m * alpha
            if fade is not None:  # clear at the first height, full at the second
                rows = (np.arange(m.shape[0]) + .5 + y)
                m = m * np.clip((rows - fade[0]) / (fade[1] - fade[0]), 0, 1)[:, None]
            box = self.c[y:y + m.shape[0], x:x + m.shape[1]]
            if color is None:
                box[..., 3] *= 1 - m
            else:
                box[..., :3] = box[..., :3] * (1 - m[..., None]) + color_of(color) * m[..., None]

    def shape(self, q, color, alpha=1.0, fade=None, soft=0):
        """A filled outline in texels (color None: cut away). soft: rounded through its corners with this many places."""
        q = self._unrolled(q)
        if soft:
            q = curve(np.vstack([q, q[:1]]), soft)
        self._lay([q], color, alpha, fade)

    def below(self, q, color=None):
        """Everything under a line that runs once across the piece: cut away, or filled with a colour."""
        q = np.asarray(q, float)
        q = q if q[0, 0] < q[-1, 0] else q[::-1]
        r = np.vstack([[[-9, q[0, 1]]], q, [[self.w + 9, q[-1, 1]], [self.w + 9, self.h + 9], [-9, self.h + 9]]])
        im = Image.new('L', (self.w * SS, self.h * SS), 0)
        ImageDraw.Draw(im).polygon([(x * SS, y * SS) for x, y in r], fill=255)
        m = np.asarray(im.reduce(SS)).astype(float) / 255
        if color is None:
            self.c[..., 3] *= 1 - m
        else:
            self.wash(m, color)

    def line(self, q, width, color, taper=(1, 1, 1), alpha=1.0, n=48, fade=None):
        """A brush stroke along texels; width in the form's units, times taper along it."""
        q = curve(self._unrolled(q), n) if len(q) > 2 else self._unrolled(q)
        if len(q) == 2:
            q = q[0] + (q[1] - q[0]) * np.linspace(0, 1, n)[:, None]
        t = np.gradient(q, axis=0)
        s = unit(np.stack([-t[:, 1], t[:, 0]], -1))
        r = np.interp(np.linspace(0, 1, len(q)), np.linspace(0, 1, len(taper)), taper) * width * self.k / 2
        r = np.maximum(r, .02)
        polys = [np.vstack([q + s * r[:, None], (q - s * r[:, None])[::-1]])]
        for i, end in ((0, 1), (-1, 1)):
            if r[i] > .6:
                polys.append(self._ring(q[i], r[i], r[i]))
        self._lay(polys, color, alpha, fade)

    @staticmethod
    def _ring(c, rx, ry, turn=0.0, n=28):
        a = np.linspace(0, 2 * np.pi, n, endpoint=False)
        x, y = np.cos(a) * rx, np.sin(a) * ry
        return np.stack([c[0] + x * np.cos(turn) - y * np.sin(turn), c[1] + x * np.sin(turn) + y * np.cos(turn)], -1)

    def dot(self, c, rx, color, ry=None, alpha=1.0, turn=0.0):
        """An oval round a place in texels, its half axes in units."""
        self._lay([self._ring(c, rx * self.k, (ry or rx) * self.k, turn)], color, alpha, None)

    def circle(self, c, r, width, color, tall=1.0, alpha=1.0):
        a = np.linspace(0, 2 * np.pi, 40)
        self.line(np.asarray(c) + np.stack([np.cos(a), np.sin(a) * tall], -1) * r * self.k, width, color, alpha=alpha, n=60)

    def beads(self, q, step, r, color, shine=None, ry=None):
        """A chain along texels."""
        q = curve(self._unrolled(q), 200)
        d = np.concatenate([[0], np.cumsum(np.linalg.norm(np.diff(q, axis=0), axis=1))])
        for s in np.arange(0, d[-1], step * self.k):
            c = np.array([np.interp(s, d, q[:, 0]), np.interp(s, d, q[:, 1])])
            self.dot(c, r, color, ry)
            if shine:
                self.dot(c - np.array([.25, .3]) * r * self.k, r * .5, shine)


def ground(y, stops):
    """Colours by height, straight between the stops (place, colour)."""
    k = np.array([s[0] for s in stops], float)
    c = np.array([color_of(s[1]) for s in stops])
    o = np.argsort(k)
    return np.stack([np.interp(y, k[o], c[o, i]) for i in range(3)], -1)
