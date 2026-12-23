"""Turned and cast gold: rigid pieces set on one flat plate, their tones worked out from their own form."""
import numpy as np
from PIL import Image, ImageDraw

from low import CHARTS, PI, Chart, Mesh, arr, catmull, frames, grid, normal, rgb, unit

STOPS = ((0, '#573509'), (.16, '#855414'), (.34, '#B67C22'), (.52, '#D79F35'), (.70, '#EABB4E'), (.86, '#FADB82'), (1, '#FFF5C8'))
WIDE = 256
_made = {}


def tones():
    if 'gold' not in _made:
        x = np.linspace(0, 1, WIDE)
        c = np.stack([np.interp(x, [s for s, _ in STOPS], [rgb(q)[i] for _, q in STOPS]) for i in range(3)], -1)
        ch = Chart(WIDE, 6)
        ch.img = Image.fromarray(np.repeat(c[None].astype(np.uint8), 6, 0), 'RGB').convert('RGBA')
        _made['gold'] = ch
        CHARTS.append(ch)
    return _made['gold']


def jewel():
    """The cut blue stone, as the sheet's: a dark rim, pale spots round a deep middle."""
    if 'gem' not in _made:
        n, s = 176, 4
        y, x = (np.mgrid[0:n * s, 0:n * s] + .5) / (n * s) * 2 - 1
        r, a = np.hypot(x, y), np.arctan2(-y, x)
        c = np.array(rgb('#38C6E6'), float) * np.ones((n * s, n * s, 1))

        def lay(m, color, k=1.0):
            m = np.clip(m, 0, 1)[..., None] * k
            c[:] = c * (1 - m) + np.array(rgb(color), float) * m
        lay((r - .52) / .4, '#1F9FC8')
        lay((np.hypot(x + .02, y + .30) < .62) & (r < .80), '#5CDDF2')
        lay(np.exp(-(((x + .12) / .30) ** 2 + ((y + .52) / .17) ** 2) ** 2), '#C9FBFF')
        for b in (-2.55, -.62, -1.75):
            lay(np.exp(-((((x - .60 * np.cos(b)) ** 2 + (y + .60 * np.sin(b)) ** 2)) / .024) ** 2), '#9DF1FB', .8)
        lay(r < .36, '#28B2DC')
        lay(r < .30, '#0F8FC2')
        lay(np.exp(-(((x + .08) / .11) ** 2 + ((y + .12) / .07) ** 2) ** 2), '#5BD2EE')
        for i in range(8):  # the edges of its cut
            t = np.abs(np.angle(np.exp(1j * (a - i * PI / 4 - .2))))
            lay((t * r < .012) & (r > .36) & (r < .84), '#BDF6FF', .55)
        lay(r > .84, '#0E7DA6')
        lay(r > .94, '#0A5C80')
        ch = Chart(n, n)
        ch.img = Image.fromarray(np.clip(c, 0, 255).astype(np.uint8), 'RGB').reduce(s).convert('RGBA')
        _made['gem'] = ch
        CHARTS.append(ch)
    return _made['gem']


class Gold:
    """Places are (right, up, over the plate) in units; o is the plate's middle, right/up/out its frame."""

    def __init__(self, name, group, o, right, out, scale=1.0):
        self.m = Mesh(name, group)
        self.n = unit(out)
        self.x = unit(right - self.n * (np.asarray(right) @ self.n))
        self.y = np.cross(self.n, self.x)
        if self.y[1] < 0:
            self.y = -self.y
        self.o, self.k = np.asarray(o, float), scale

    def world(self, v):
        v = np.asarray(v, float).reshape(-1, 3) * self.k
        return self.o + v[:, :1] * self.x + v[:, 1:2] * self.y + v[:, 2:3] * self.n

    def quads(self, v, f, tone, core):
        """tone: one for each corner of each face; core: a place inside, by face."""
        w, c = self.world(v), self.world(core)
        k = self.m.add(w)
        ch = tones()
        for x, t, q in zip(f, tone, c):
            keep = [i for i in range(len(x)) if not any(np.linalg.norm(w[x[i]] - w[x[j]]) < 1e-5 for j in range(i))]
            if len(keep) < 3:
                continue
            x, t = [x[i] for i in keep], [t[i] for i in keep]
            p = w[x]
            if normal(p) @ (p.mean(0) - q) < 0:
                x, t = x[::-1], t[::-1]
            self.m.f.append((tuple(i + k for i in x), ch, [(float(np.clip(g, .01, .99)) * WIDE, 1.5 + 3 * (i // 2 % 2)) for i, g in enumerate(t)]))

    def hoop(self, cx, cy, prof, seg=48, dips=(), light=.10):
        """A ring from its cut: (radius, height, tone) in turn; the same place twice changes the tone at once. Both faces alike.
        dips: (angle, half width, depth) where the outermost edge gives way."""
        a = np.arange(seg) * 2 * PI / seg
        prof = [(r, z, t) for r, z, t in prof] + [(r, -z, t) for r, z, t in prof[::-1]]
        n, mid = len(prof), (min(p[0] for p in prof) + max(p[0] for p in prof)) / 2
        far = max(p[0] for p in prof)
        v, tone = [], []
        for t in a:
            for r, z, g in prof:
                for b, w, d in dips:
                    if r > mid:
                        r = r - d * (r - mid) / (far - mid) * np.exp(-(np.angle(np.exp(1j * (t - b))) / w) ** 4)
                v.append((cx + np.cos(t) * r, cy + np.sin(t) * r, z))
                tone.append(g + light * np.cos(t - 1.05) * (1 if r > mid else -1))
        f = [(i * n + k, i * n + (k + 1) % n, ((i + 1) % seg) * n + (k + 1) % n, ((i + 1) % seg) * n + k) for i in range(seg) for k in range(n)]
        core = [(cx + np.cos(t + PI / seg) * mid, cy + np.sin(t + PI / seg) * mid, 0) for t in a for _ in range(n)]
        self.quads(v, f, [[tone[i] for i in x] for x in f], core)

    def lathe(self, p, q, rows, sides=16, z=0.0, flat=1.0, bright=0.0):
        """Turned round the line p-q of the plate: rows (how far along, radius, darker or brighter)."""
        p, q = arr(*p, z), arr(*q, z)
        d = unit(q - p)
        s = arr(d[1], -d[0], 0)
        if s[0] < 0:
            s = -s
        a = np.arange(sides) * 2 * PI / sides
        t, r, g = np.array(rows, float).T
        long = np.linalg.norm(q - p)
        lean = -np.gradient(r) / np.maximum(np.gradient(t * long), 1e-3)
        lean = lean / np.sqrt(1 + lean ** 2) * np.sign(d[1] or 1)
        v, tone = [], []
        for i in range(len(rows)):
            for b in a:
                v.append(p + (q - p) * t[i] + s * np.cos(b) * r[i] + arr(0, 0, np.sin(b) * r[i] * flat))
                e, up = np.cos(b), abs(np.sin(b))
                tone.append(.40 + .20 * (e * .55 + up * .5) + .46 * np.exp(-((np.arctan2(up, e) - 1.12) / .30) ** 2) + .14 * lean[i] + g[i] + bright)
        n = len(rows)
        f = grid(n, sides, True)
        core = [p + (q - p) * (t[i] + t[i + 1]) / 2 for i in range(n - 1) for _ in range(sides)]
        v += [p + (q - p) * t[0], p + (q - p) * t[-1]]
        tone += [tone[0], tone[-1]]
        mid = p + (q - p) * t.mean()
        k = n * sides
        f += [(j, (j + 1) % sides, k) for j in range(sides)] + [((n - 1) * sides + j, (n - 1) * sides + (j + 1) % sides, k + 1) for j in range(sides)]
        self.quads(v, f, [[tone[i] for i in x] for x in f], core + [mid] * (2 * sides))

    def thread(self, p, q, r, wire, turns, start, tone=.86, n=40):
        """A thin wire wound round the shaft."""
        p, q = arr(*p, 0), arr(*q, 0)
        d = unit(q - p)
        s = arr(d[1], -d[0], 0)
        t = np.linspace(0, 1, n)
        a = start + t * turns * 2 * PI
        line = p + (q - p) * t[:, None] + s * (np.cos(a) * r)[:, None] + arr(0, 0, 1) * (np.sin(a) * r)[:, None]
        _, e, u = frames(line, unit(line - (p + (q - p) * t[:, None])))
        b = np.arange(5) * 2 * PI / 5
        v = (line[:, None] + e[:, None] * (np.cos(b) * wire)[None, :, None] + u[:, None] * (np.sin(b) * wire)[None, :, None]).reshape(-1, 3)
        f = grid(n, 5, True)
        self.quads(v, f, [[tone - .35 * (1 - np.sin(b[i % 5])) / 2 for i in x] for x in f], [line[i] for i in range(n - 1) for _ in range(5)])

    def horn(self, cx, cy, angle, r0, r1, w0, w1, z0, z1):
        """A block that stands on a rim and widens outward, its end a little hollow."""
        d = arr(np.cos(angle), np.sin(angle), 0)
        s = arr(-d[1], d[0], 0)
        c = arr(cx, cy, 0)
        rows = [(r0, w0, z0, .42), (r0 + (r1 - r0) * .45, w0 * .92, z0, .52), (r1, w1, z1, .70)]
        v, tone = [], []
        for r, w, z, g in rows:
            for i, j in ((-1, -1), (1, -1), (1, 1), (-1, 1)):
                v.append(c + d * r + s * w * i + arr(0, 0, z * j))
        top = len(v)
        v.append(c + d * (r1 - .22 * (r1 - r0)))
        f, tone, core = [], [], []
        for k in range(2):
            for j in range(4):
                x = (k * 4 + j, k * 4 + (j + 1) % 4, k * 4 + 4 + (j + 1) % 4, k * 4 + 4 + j)
                f.append(x)
                side = {0: .0, 2: .0, 1: -.22, 3: .16}[j]
                tone.append([rows[i // 4][3] + side for i in x])
                core.append(c + d * (r0 + r1) / 2)
        for j in range(4):
            f.append((8 + j, 8 + (j + 1) % 4, top))
            tone.append([.92, .92, .62])
            core.append(c + d * r0)
        self.quads(v, f, tone, core)

    def stone(self, cx, cy, r, z):
        """A round cut stone on both faces."""
        ch = jewel()
        s = ch.img.size[0]
        a = np.arange(20) * 2 * PI / 20
        for w in (1, -1):
            v = [(cx + np.cos(t) * r * q, cy + np.sin(t) * r * q, w * z * h) for q, h in ((1, .4), (.80, .85), (.36, 1.0)) for t in a] + [(cx, cy, w * z)]
            p = self.world(v)
            k = self.m.add(p)
            for x in grid(3, 20, True) + [(40 + j, 40 + (j + 1) % 20, 60) for j in range(20)]:
                if normal(p[list(x)]) @ self.n * w < 0:
                    x = x[::-1]
                self.m.f.append((tuple(i + k for i in x), ch, [(s / 2 + w * (v[i][0] - cx) / r * s * .485, s / 2 - (v[i][1] - cy) / r * s * .485) for i in x]))

    def plate(self, boxes, place, thick, paint, frame, density):
        """Flat pieces of one plate, drawn on both faces: boxes (x0, x1, y0, y1) in its own places; place turns them to the frame's."""
        x0, y0, x1, y1 = frame
        ss = 3
        big = Image.new('RGBA', (int((x1 - x0) * density) * ss, int((y1 - y0) * density) * ss), rgb('#CE962F') + (255,))
        at = lambda p: ((p[0] - x0) * density * ss, (p[1] - y0) * density * ss)  # noqa: E731
        paint(ImageDraw.Draw(big), at, density * ss)
        ch = Chart(big.size[0] // ss, big.size[1] // ss)
        ch.img = big.reduce(ss)
        CHARTS.append(ch)
        full = lambda p: any(a < p[0] < b and c < p[1] < d for a, b, c, d in boxes)  # noqa: E731
        xs, ys = sorted({q for b in boxes for q in b[:2]}), sorted({q for b in boxes for q in b[2:]})
        for a, b in zip(xs, xs[1:]):
            for c, d in zip(ys, ys[1:]):
                m = ((a + b) / 2, (c + d) / 2)
                if not full(m):
                    continue
                ring = [(a, c), (b, c), (b, d), (a, d)]
                for w in (1, -1):
                    p = self.world([(*place(*q), w * thick) for q in ring])
                    k = self.m.add(p)
                    x = (0, 1, 2, 3) if normal(p) @ self.n * w > 0 else (3, 2, 1, 0)
                    self.m.f.append((tuple(i + k for i in x), ch, [tuple(z / ss for z in at(ring[i])) for i in x]))
                for i, o, g in ((0, (m[0], c - .01), .60), (1, (b + .01, m[1]), .80), (2, (m[0], d + .01), .34), (3, (a - .01, m[1]), .28)):
                    if not full(o):  # its thickness, where nothing goes on
                        p, q = ring[i], ring[(i + 1) % 4]
                        self.quads([(*place(*p), -thick), (*place(*q), -thick), (*place(*q), thick), (*place(*p), thick)], [(0, 1, 2, 3)], [[g] * 4], [(*place(*m), 0)])
