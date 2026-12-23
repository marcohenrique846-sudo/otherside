"""Low poly meshes with painted textures, written as a Blockbench project (1.90.5): what the grown Mit is built with.

Blockbench's units, Y up, she looks toward -Z (north), her left is -X. An angle round a form is 0 at its front, + toward her left.
Every sheet or tube has its own piece of the texture (a chart) painted by a function in the form's own places; plain things
(gold, ribbons, hair) take flat swatches by the way each face looks, so every facet is one clean tone.
"""
import base64
import io
import json
import os
import uuid

import numpy as np
from PIL import Image, ImageDraw

SIZE = 4096
PI = np.pi
LIGHT = np.array([.42, .74, -.53])
LIGHT = LIGHT / np.linalg.norm(LIGHT)


def arr(*v):
    return np.array(v, dtype=float)


def unit(v):
    v = np.asarray(v, float)
    return v / np.maximum(np.linalg.norm(v, axis=-1, keepdims=True), 1e-12)


def smooth(a, b, x):
    t = np.clip((np.asarray(x, float) - a) / (b - a), 0, 1)
    return t * t * (3 - 2 * t)


def catmull(points, n):
    p = np.asarray(points, float)
    if len(p) == 2:
        t = np.linspace(0, 1, n)[:, None]
        return p[0] * (1 - t) + p[1] * t
    p = np.vstack([2 * p[0] - p[1], p, 2 * p[-1] - p[-2]])
    t = np.linspace(0, len(p) - 3 - 1e-9, n)
    i = t.astype(int)
    f = (t - i)[:, None]
    a, b, c, d = p[i], p[i + 1], p[i + 2], p[i + 3]
    return 0.5 * (2 * b + (c - a) * f + (2 * a - 5 * b + 4 * c - d) * f ** 2 + (3 * b - a - 3 * c + d) * f ** 3)


def lerp_rows(rows, q):
    """Rows (key, values...) read at the keys q, straight between them."""
    r = np.array(sorted(rows), float)
    return np.stack([np.interp(q, r[:, 0], r[:, k]) for k in range(1, r.shape[1])], -1)


def rgb(h):
    return tuple(int(h[i:i + 2], 16) for i in (1, 3, 5))


def level_of(n):
    """How a face stands to the light: 0 shining, 1 lit, 2 in half shade, 3 in shade."""
    d = float(np.dot(n, LIGHT))
    return 0 if d > .80 else 1 if d > .12 else 2 if d > -.45 else 3


TINT = {0: (1.05, 1.04, 1.02), 1: (1, 1, 1), 2: (.85, .87, .965), 3: (.69, .72, .90)}


class Chart:
    def __init__(self, w, h, fill=None):
        self.img = Image.new('RGBA', (max(int(w), 2), max(int(h), 2)), (0, 0, 0, 0) if fill is None else rgb(fill) + (255,))
        self.d = ImageDraw.Draw(self.img)
        self.at = None


CHARTS, MESHES, SWATCHES = [], [], {}


def swatch(colors, level):
    key = (tuple(colors), level)
    if key not in SWATCHES:
        c = Chart(8, 8, colors[level])
        SWATCHES[key] = c
        CHARTS.append(c)
    return SWATCHES[key]


class Mesh:
    def __init__(self, name, group, origin=None):
        self.name, self.group, self.v, self.f = name, group, [], []
        self.origin = origin
        MESHES.append(self)

    def add(self, verts):
        n = len(self.v)
        self.v += [np.asarray(v, float) for v in verts]
        return n

    def solid(self, piece, colors, orient='volume', level=level_of):
        """Plain faces: a swatch each, by the way they look."""
        v, f = piece
        v = np.asarray(v, float).reshape(-1, 3)
        f = oriented(v, f, orient)
        n = self.add(v)
        for x in f:
            p = v[list(x)]
            c = swatch(colors(p.mean(0)) if callable(colors) else colors, level(normal(p)))
            self.f.append((tuple(i + n for i in x), c, [(2, 2), (6, 2), (6, 6), (2, 6)][:len(x)]))
        return self


def normal(p):
    n = np.cross(p[1] - p[0], p[2] - p[0])
    if len(p) == 4:
        n = n + np.cross(p[2] - p[0], p[3] - p[0])
    l = np.linalg.norm(n)
    return n / l if l > 1e-9 else arr(0, 1, 0)


def agreeing(f):
    """The faces wound alike: across a shared edge two neighbours run opposite ways."""
    edges = {}
    for i, x in enumerate(f):
        for a, b in zip(x, x[1:] + x[:1]):
            edges.setdefault((min(a, b), max(a, b)), []).append((i, a < b))
    near = {}
    for e in edges.values():
        if len(e) == 2:
            (i, p), (j, q) = e
            near.setdefault(i, []).append((j, p == q))
            near.setdefault(j, []).append((i, p == q))
    turn = {}
    for start in range(len(f)):
        if start in turn:
            continue
        turn[start] = False
        todo = [start]
        while todo:
            i = todo.pop()
            for j, other in near.get(i, ()):
                if j not in turn:
                    turn[j] = turn[i] != other
                    todo.append(j)
    return [x[::-1] if turn[i] else x for i, x in enumerate(f)]


def oriented(v, f, how):
    f = agreeing([tuple(x) for x in f if len(set(x)) == len(x)])
    if isinstance(how, str):
        c = v.mean(0)
        s = 0
        for x in f:
            p = v[list(x)] - c
            for k in range(1, len(x) - 1):
                s += np.dot(p[0], np.cross(p[k], p[k + 1]))
        return [x[::-1] for x in f] if s < 0 else f
    if how is None:
        return f
    # outward from an axis point or a point given
    s = sum(np.dot(normal(v[list(x)]), v[list(x)].mean(0) - np.asarray(how, float)) for x in f)
    return [x[::-1] for x in f] if s < 0 else f


def grid(rows, cols, closed):
    return [(r * cols + c, r * cols + (c + 1) % cols, (r + 1) * cols + (c + 1) % cols, (r + 1) * cols + c)
            for r in range(rows - 1) for c in range(cols if closed else cols - 1)]


def fan(ring, center):
    m = len(ring)
    return [(ring[k], ring[(k + 1) % m], center) for k in range(m)]


class Paint:
    """The brush for one chart: places are (u, v), 0..1 across and down; sizes are in the form's units."""

    def __init__(self, chart, density, us, vs, angles, heights):
        self.c, self.k, self.us, self.vs, self.angles, self.heights = chart, density, us, vs, angles, heights
        self.w, self.h = chart.img.size
        self.d = chart.d

    def u(self, a):
        return np.interp(a, self.angles, self.us)

    def v(self, y):
        h = np.asarray(self.heights)
        return np.interp(y, h, self.vs) if h[-1] > h[0] else np.interp(-np.asarray(y, float), -h, self.vs)

    def px(self, pts):
        return [(float(u) * self.w, float(v) * self.h) for u, v in pts]

    def poly(self, pts, color):
        self.d.polygon(self.px(pts), fill=(rgb(color) + (255,)) if color else (0, 0, 0, 0))

    def rect(self, u0, v0, u1, v1, color):
        self.poly([(u0, v0), (u1, v0), (u1, v1), (u0, v1)], color)

    def band(self, y0, y1, color):
        self.rect(-.01, self.v(y0), 1.01, self.v(y1), color)

    def line(self, pts, width, color):
        p = self.px(pts)
        w = max(int(round(width * self.k)), 1)
        self.d.line(p, fill=rgb(color) + (255,), width=w)
        if w > 2:
            for x, y in p:
                self.d.ellipse([x - w / 2 + .5, y - w / 2 + .5, x + w / 2 - .5, y + w / 2 - .5], fill=rgb(color) + (255,))

    def dot(self, u, v, r, color, tall=1.0):
        x, y = u * self.w, v * self.h
        r = r * self.k
        self.d.ellipse([x - r, y - r * tall, x + r, y + r * tall], fill=(rgb(color) + (255,)) if color else (0, 0, 0, 0))

    def star(self, u, v, r, color, points=4, inner=.36):
        x, y, r = u * self.w, v * self.h, r * self.k
        a = np.arange(points * 2) * PI / points - PI / 2
        q = np.where(np.arange(points * 2) % 2 == 0, r, r * inner)
        self.d.polygon([(x + np.cos(t) * k, y + np.sin(t) * k) for t, k in zip(a, q)], fill=rgb(color) + (255,))

    def scallops(self, v0, v1, count, color, line=None, holes=True, phase=0.0):
        """Lace: a strip from v0 whose lower edge goes in round tongues to v1, pierced."""
        for k in range(-1, count + 1):
            u0, u1 = (k + phase) / count, (k + 1 + phase) / count
            a = np.linspace(0, PI, 9)
            mid = v0 + (v1 - v0) * .45
            edge = [((u0 + u1) / 2 - np.cos(t) * (u1 - u0) / 2, mid + np.sin(t) * (v1 - mid)) for t in a]
            self.poly([(u0, v0), (u1, v0)] + edge[::-1], color)
            if line:
                self.line(edge, 1 / self.k, line)
            if holes:
                c = (u0 + u1) / 2
                r = (u1 - u0) * self.w / self.k * .13
                self.dot(c, v0 + (v1 - v0) * .62, r, None)
                self.dot(c - (u1 - u0) * .26, v0 + (v1 - v0) * .40, r * .8, None)
                self.dot(c + (u1 - u0) * .26, v0 + (v1 - v0) * .40, r * .8, None)


def sheet(name, group, rings, paint, base='#FFFFFF', closed=True, density=16, caps=(None, None), orient=None, angles=None, shade=True, mesh=None, clear=False):
    """Rings (rows x columns x 3) as a painted sheet; closed ones begin and end at the back. caps: swatch colours or None."""
    p = np.asarray(rings, float)
    rows, cols = p.shape[:2]
    m = mesh or Mesh(name, group)
    q = np.concatenate([p, p[:, :1]], 1) if closed else p
    du = np.linalg.norm(np.diff(q, axis=1), axis=2)
    us = np.concatenate([[0], np.cumsum(du.mean(0))])
    dv = np.linalg.norm(np.diff(p, axis=0), axis=2).mean(1)
    vs = np.concatenate([[0], np.cumsum(dv)])
    wide = du.sum(1).max()
    chart = Chart(wide * density, vs[-1] * density, None if clear else base)
    CHARTS.append(chart)
    us, vs = us / us[-1], vs / vs[-1]
    if angles is None:
        angles = np.linspace(-PI, PI, cols + 1) if closed else np.linspace(0, 1, cols)
    if paint:
        paint(Paint(chart, density, us, vs, np.asarray(angles), p[:, :, 1].mean(1)))
    v = p.reshape(-1, 3)
    faces, coords = [], []
    w, h = chart.img.size
    e = .35
    for r in range(rows - 1):
        for c in range(cols if closed else cols - 1):
            d = (c + 1) % cols
            faces.append((r * cols + c, r * cols + d, (r + 1) * cols + d, (r + 1) * cols + c))
            x0, x1, y0, y1 = us[c] * w, us[c + 1] * w, vs[r] * h, vs[r + 1] * h
            coords.append([(max(x0, e), max(y0, e)), (min(x1, w - e), max(y0, e)), (min(x1, w - e), min(y1, h - e)), (max(x0, e), min(y1, h - e))])
    how = 'volume' if orient is None and closed else orient
    flip = oriented(v, faces, how)[0] != faces[0] if how is not None else False
    n = m.add(v)
    if shade:
        img = np.asarray(chart.img).astype(float).copy()
    for f, uv in zip(faces, coords):
        g, t = (f[::-1], uv[::-1]) if flip else (f, uv)
        pts = v[list(g)]
        # a face drawn to a point is a triangle
        keep = [k for k in range(4) if not any(np.linalg.norm(pts[k] - pts[j]) < 1e-6 for j in range(k))]
        if len(keep) < 3:
            continue
        m.f.append((tuple(g[k] + n for k in keep), chart, [t[k] for k in keep]))
        if shade:
            k = TINT[level_of(normal(pts))]
            x0, y0, x1, y1 = [int(round(z)) for z in (uv[0][0], uv[0][1], uv[2][0], uv[2][1])]
            img[y0:max(y1, y0 + 1) + 1, x0:max(x1, x0 + 1) + 1, 3] += 1000  # (each texel once)
            block = img[y0:max(y1, y0 + 1) + 1, x0:max(x1, x0 + 1) + 1]
            fresh = block[..., 3] < 2000
            block[..., :3] = np.where(fresh[..., None], np.minimum(block[..., :3] * k, 255), block[..., :3])
            block[..., 3] = np.where(fresh, block[..., 3], block[..., 3] - 1000)
    if shade:
        img[..., 3] = img[..., 3] % 1000
        chart.img = Image.fromarray(np.clip(img, 0, 255).astype(np.uint8), 'RGBA')
        chart.d = ImageDraw.Draw(chart.img)
    for which, colors in zip((0, rows - 1), caps):
        if colors:
            ring = p[which]
            m.solid((np.vstack([ring, ring.mean(0)[None]]), fan(list(range(cols)), cols)), colors, p.mean((0, 1)))
    return m


# ---------------------------------------------------------------- plain pieces

def frames(path, up):
    path = np.asarray(path, float)
    t = unit(np.gradient(path, axis=0))
    up = np.broadcast_to(np.asarray(up, float), path.shape)
    n = unit(up - t * np.sum(up * t, -1, keepdims=True))
    return t, np.cross(t, n), n


def tube(path, rs, rn=None, sides=5, up=(0, 0, -1), n=None, turn=0.0, caps=True):
    p = catmull(path, n) if n else np.asarray(path, float)
    m = len(p)
    rs = np.broadcast_to(np.asarray(rs, float), (m,))
    rn = rs if rn is None else np.broadcast_to(np.asarray(rn, float), (m,))
    t, s, nn = frames(p, up)
    a = np.linspace(0, 2 * PI, sides, endpoint=False) + turn
    v = p[:, None] + s[:, None] * (np.cos(a)[None, :, None] * rs[:, None, None]) + nn[:, None] * (np.sin(a)[None, :, None] * rn[:, None, None])
    f = grid(m, sides, True)
    v = v.reshape(-1, 3)
    if caps:
        k = len(v)
        v = np.vstack([v, p[0], p[-1]])
        f += fan(list(range(sides)), k) + fan(list(range((m - 1) * sides, m * sides)), k + 1)
    return v, f


def ring(center, nrm, r, wire, seg=12, sides=4, up=(0, 1, 0), tall=1.0, thick=None):
    n = unit(nrm)
    x = unit(np.cross(up, n))
    y = np.cross(n, x)
    a = np.linspace(0, 2 * PI, seg, endpoint=False) + PI / seg
    b = np.linspace(0, 2 * PI, sides, endpoint=False)
    out = x * np.cos(a)[:, None] + y * np.sin(a)[:, None]
    c = np.asarray(center) + x * np.cos(a)[:, None] * r + y * np.sin(a)[:, None] * r * tall
    v = c[:, None] + out[:, None] * np.cos(b)[None, :, None] * wire + n * np.sin(b)[None, :, None] * (thick or wire)
    f = []
    for i in range(seg):
        j = (i + 1) % seg
        f += [(i * sides + k, i * sides + (k + 1) % sides, j * sides + (k + 1) % sides, j * sides + k) for k in range(sides)]
    return v.reshape(-1, 3), f


def gem(center, nrm, r, depth=.5, seg=6, up=(0, 1, 0), tall=1.0):
    """A cut stone: a table, its slopes, a point behind."""
    n = unit(nrm)
    x = unit(np.cross(up, n))
    y = np.cross(n, x)
    a = np.linspace(0, 2 * PI, seg, endpoint=False) + PI / seg
    rim = np.asarray(center) + (x * np.cos(a)[:, None] + y * np.sin(a)[:, None] * tall) * r
    top = np.asarray(center) + n * r * depth + (rim - np.asarray(center)) * .55
    v = np.vstack([rim, top, np.asarray(center) + n * r * depth, np.asarray(center) - n * r * depth])
    f = [(i, (i + 1) % seg, seg + (i + 1) % seg, seg + i) for i in range(seg)] + fan(list(range(seg, 2 * seg)), 2 * seg) + fan(list(range(seg)), 2 * seg + 1)
    return v, f


def star(center, nrm, r, points=4, inner=.34, thick=.22, up=(0, 1, 0)):
    n = unit(nrm)
    x = unit(np.cross(up, n))
    y = np.cross(n, x)
    m = points * 2
    a = np.arange(m) * PI / points + PI / 2
    q = np.where(np.arange(m) % 2 == 0, r, r * inner)
    c = np.asarray(center, float)
    v = np.vstack([c + x * (np.cos(a) * q)[:, None] + y * (np.sin(a) * q)[:, None], c + n * r * thick, c - n * r * thick])
    return v, fan(list(range(m)), m) + fan(list(range(m)), m + 1)


def slab(corners, nrm, thick):
    """A flat plate over a (convex, up to 4 cornered) outline."""
    c = np.asarray(corners, float)
    n = unit(nrm) * thick / 2
    k = len(c)
    v = np.vstack([c + n, c - n])
    f = [tuple(range(k)), tuple(range(2 * k - 1, k - 1, -1))] + [(i, i + k, (i + 1) % k + k, (i + 1) % k) for i in range(k)]
    return v, f


# ---------------------------------------------------------------- the project

def ident(text):
    return str(uuid.uuid5(uuid.NAMESPACE_URL, 'mit-adult/' + text))


def pack():
    """Every chart into one texture, the tallest first, each as high up as it fits."""
    img = Image.new('RGBA', (SIZE, SIZE), (0, 0, 0, 0))
    sky = np.zeros(SIZE, int)  # how far down each column is taken
    for c in sorted(CHARTS, key=lambda c: (-c.img.size[1], -c.img.size[0])):
        w, h = c.img.size[0] + 2, c.img.size[1] + 2
        steps = np.concatenate([[0], np.nonzero(np.diff(sky))[0] + 1])
        steps = np.unique(np.clip(np.concatenate([steps, steps - w]), 0, SIZE - w))
        y, x = min((int(sky[x:x + w].max()), int(x)) for x in steps)
        if y + h > SIZE:
            raise SystemExit('the texture is full')
        # a border of its own edge, so nothing of the neighbour shows
        for dx, dy in ((0, 0), (2, 2), (0, 2), (2, 0), (1, 0), (0, 1), (2, 1), (1, 2), (1, 1)):
            img.paste(c.img, (x + dx, y + dy))
        c.at = (x + 1, y + 1)
        sky[x:x + w] = y + h
    print('texture filled to', sky.max(), 'of', SIZE)
    return img


def write(path, name, groups, animations, png=None):
    """groups: name -> (parent, origin, rotation)."""
    img = pack()
    if png:
        img.save(png)
    buf = io.BytesIO()
    img.save(buf, 'PNG', **(dict(compress_level=1) if os.environ.get('DRAFT') else dict(optimize=True)))
    res = 128
    k = res / SIZE
    elements, where = [], {}
    for i, m in enumerate(MESHES):
        o = np.asarray(m.origin if m.origin is not None else groups[m.group][1], float)
        verts = {'v%x' % j: [round(float(c), 4) for c in v - o] for j, v in enumerate(m.v)}
        faces = {}
        for j, (f, c, uv) in enumerate(m.f):
            ids = ['v%x' % q for q in f]
            faces['f%x' % j] = {'uv': {a: [round((c.at[0] + x) * k, 5), round((c.at[1] + y) * k, 5)] for a, (x, y) in zip(ids, uv)}, 'vertices': ids, 'texture': 0}
        u = ident('mesh/%d/%s' % (i, m.name))
        elements.append({'name': m.name, 'color': i % 8, 'origin': [round(float(c), 4) for c in o], 'rotation': [0, 0, 0], 'shading': 'flat', 'export': True, 'visibility': True,
                         'locked': False, 'render_order': 'default', 'scope': 0, 'allow_mirror_modeling': True, 'vertices': verts, 'faces': faces, 'type': 'mesh', 'uuid': u})
        where.setdefault(m.group, []).append(u)
    listed = [{'name': g, 'uuid': ident('group/' + g), 'export': True, 'locked': False, 'scope': 0, 'selected': False, 'visibility': True, 'origin': [round(float(c), 4) for c in o],
               'rotation': list(r), 'color': 0, 'children': [], 'reset': False, 'shade': True, 'mirror_uv': False, 'autouv': 0, 'isOpen': False} for g, (_, o, r) in groups.items()]

    def tree(parent):
        return [{'uuid': ident('group/' + g), 'isOpen': parent is None, 'children': where.get(g, []) + tree(g)} for g, (p, _, _) in groups.items() if p == parent]
    anims = []
    for a, length, loop, tracks in animations:
        an = {}
        for g, chans in tracks.items():
            keys = [{'channel': ch, 'data_points': [dict(zip('xyz', ['%.3f' % (c + 0.0) for c in v]))], 'uuid': ident('%s/%s/%s/%s' % (a, g, ch, t)), 'time': round(t, 4), 'color': -1,
                     'interpolation': 'step' if g in ('palpebras', 'boca') else 'catmullrom'} for ch, ks in chans.items() for t, v in ks]
            an[ident('group/' + g)] = {'name': g, 'type': 'bone', 'rotation_global': False, 'quaternion_interpolation': False, 'keyframes': keys}
        anims.append({'uuid': ident('anim/' + a), 'name': a, 'loop': loop, 'override': False, 'length': length, 'snapping': 24, 'selected': False, 'anim_time_update': '', 'blend_weight': '',
                      'start_delay': '', 'loop_delay': '', 'animators': an})
    project = {'meta': {'format_version': '5.0', 'model_format': 'free', 'box_uv': False}, 'name': name, 'model_identifier': '', 'visible_box': [4, 5, 2], 'variable_placeholders': '',
               'variable_placeholder_buttons': [], 'timeline_setups': [], 'unhandled_root_fields': {}, 'resolution': {'width': res, 'height': res}, 'elements': elements, 'groups': listed,
               'outliner': tree(None), 'textures': [{'name': 'mit_mais_velha.png', 'folder': '', 'namespace': '', 'id': '0', 'group': '', 'width': SIZE, 'height': SIZE, 'uv_width': res,
                                                     'uv_height': res, 'particle': False, 'use_as_default': False, 'layers_enabled': False, 'sync_to_project': '', 'render_mode': 'default',
                                                     'render_sides': 'front', 'pbr_channel': 'color', 'frame_time': 1, 'frame_order_type': 'loop', 'frame_order': '', 'frame_interpolate': False,
                                                     'visible': True, 'internal': True, 'saved': True, 'uuid': ident('texture'),
                                                     'source': 'data:image/png;base64,' + base64.b64encode(buf.getvalue()).decode()}], 'animations': anims}
    with open(path, 'w', encoding='utf-8') as f:
        json.dump(project, f)
    print(len(MESHES), 'meshes,', sum(len(m.v) for m in MESHES), 'vertices,', sum(len(m.f) for m in MESHES), 'faces,', len(buf.getvalue()) // 1024, 'kB of texture')
