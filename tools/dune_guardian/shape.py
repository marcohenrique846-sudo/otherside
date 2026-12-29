"""1.98.0: the shapes the Dune Guardian is made of (a Generic Model of Blockbench: free meshes, no box grid) and the colours they
take from Marco's sheet (F:/Mod/assets/DuneGuardianFolha.png).

Space: the front is -z, up +y, the soles at y = 0, the figure's own right hand at +x; one unit is two pixels of the sheet, and a
texel is one pixel of it. A face is painted texel by texel by a painter f(x, y, z, side), side one of f b r l u d."""
import math

import numpy as np
from PIL import Image

SHEET = 'F:/Mod/assets/DuneGuardianFolha.png'
DENSITY = 2

RAMP = {
    'pele': ['#77503f', '#9d705c', '#b98b75', '#cea089', '#deb49c', '#ecc9b2'],
    'ouro': ['#4a2f16', '#6f4a22', '#956a34', '#b98c49', '#d3ac65', '#e6c988', '#f6e6b6'],
    'teal': ['#0d2a33', '#12434c', '#1c6068', '#2a807f', '#57a795', '#a6d6bf'],
    'couro': ['#130d10', '#211719', '#302326', '#413033', '#564144', '#6d5658'],
    'cabelo': ['#0a0a0f', '#121219', '#1b1b25', '#272733', '#363645', '#4a4a5a'],
    'linho': ['#6b5f55', '#8f8374', '#aea28f', '#c9beaa', '#dfd6c4', '#f0eadb'],
    'chifre': ['#1b1114', '#2b1d20', '#3d2b2e', '#503a3d', '#684f51', '#816668'],
    'teia': ['#1f1512', '#33231d', '#4a3427', '#6b4b2c', '#936a34', '#bd9046', '#dcb665'],
}


def rgb(c):
    return tuple(int(c[i:i + 2], 16) for i in (1, 3, 5))


RAMP = {k: [rgb(c) for c in v] for k, v in RAMP.items()}


def h(*k):
    n = 2166136261
    for v in k:
        n = ((n ^ (int(v) & 0xFFFF)) * 16777619) & 0xFFFFFFFF
        n ^= n >> 13
    n = (n * 0x5BD1E995) & 0xFFFFFFFF
    return ((n ^ (n >> 15)) & 0xFFFFFF) / 0x1000000


def soft(a, b, seed):
    i, j = math.floor(a), math.floor(b)
    u, v = a - i, b - j
    u, v = u * u * (3 - 2 * u), v * v * (3 - 2 * v)
    return (h(i, j, seed) * (1 - u) + h(i + 1, j, seed) * u) * (1 - v) + (h(i, j + 1, seed) * (1 - u) + h(i + 1, j + 1, seed) * u) * v


def tone(name, at):
    r = RAMP[name]
    return r[max(0, min(len(r) - 1, math.floor(at + 0.5)))]


def cloth(name, at, grain=1.2, sx=2.5, sy=2.5, seed=3):
    """A plain stuff in soft patches, lighter above and darker below."""
    def paint(x, y, z, n):
        a, b = (x, y) if n in 'fb' else (z, y) if n in 'rl' else (x, z)
        lift = {'u': 0.8, 'd': -1.2, 'b': -0.3}.get(n, 0)
        return tone(name, at + lift + grain * (soft(a / sx, b / sy, seed) - 0.5))
    return paint


# ---------------------------------------------------------------- the sheet

IMAGE = np.asarray(Image.open(SHEET).convert('RGB')).astype(float)


def _classes():
    r, g, b = [IMAGE[..., i] / 255 for i in range(3)]
    v = IMAGE.max(-1) / 255
    s = np.where(v > 0, (v - IMAGE.min(-1) / 255) / np.maximum(v, 1e-6), 0)
    d = np.maximum(v * s, 1e-6)
    hue = np.where(v == r, ((g - b) / d) % 6, np.where(v == g, (b - r) / d + 2, (r - g) / d + 4)) * 60
    back = (v < 0.17) & (np.abs(r - b) < 0.05)
    out = {}
    out['teal'] = (hue > 120) & (hue < 215) & (s > 0.22) & (v > 0.22)
    out['pele'] = ((hue < 34) | (hue > 340)) & (s > 0.14) & (s < 0.46) & (v > 0.52)
    out['ouro'] = (hue > 20) & (hue < 66) & (s > 0.30) & (v > 0.36) & ~out['pele']
    out['linho'] = (s < 0.30) & (v > 0.45)
    out['escuro'] = (v < 0.46) & ~out['teal']
    out['cabelo'] = (v < 0.40) & (s < 0.55)
    out['tudo'] = v > 0.2
    return out


CLASS = _classes()
_CACHE = {}


def _outside():
    """What is not her on the sheet: the dark ground, reached from its border, and the blurred pixel along her outline."""
    dark = (IMAGE.max(-1) < 36)
    out = np.zeros_like(dark)
    out[0], out[-1], out[:, 0], out[:, -1] = True, True, True, True
    while True:
        p = np.pad(out, 1)
        more = (p[:-2, 1:-1] | p[2:, 1:-1] | p[1:-1, :-2] | p[1:-1, 2:]) & dark & ~out
        if not more.any():
            break
        out |= more
    p = np.pad(out, 1)
    return out, out | p[:-2, 1:-1] | p[2:, 1:-1] | p[1:-1, :-2] | p[1:-1, 2:]


GROUND, EDGE = _outside()


def _crisp():
    """The sheet as pixel art: her colours carried a little over her outline, her edges sharpened, her colours few."""
    from PIL import ImageFilter
    a, known = IMAGE.copy(), ~EDGE
    for _ in range(9):
        p, k = np.pad(a, ((1, 1), (1, 1), (0, 0))), np.pad(known, 1)
        n, c = np.zeros(known.shape), np.zeros(a.shape)
        for y, x in ((0, 1), (2, 1), (1, 0), (1, 2)):
            q = k[y:y + a.shape[0], x:x + a.shape[1]]
            n += q
            c += p[y:y + a.shape[0], x:x + a.shape[1]] * q[..., None]
        new = ~known & (n > 0)
        a[new] = c[new] / n[new][:, None]
        known = known | new
    a = np.asarray(Image.fromarray(a.astype('uint8')).filter(ImageFilter.UnsharpMask(0.9, 75, 0))).astype(float)
    grey = a @ [0.3, 0.59, 0.11]
    a = (a - grey[..., None]) * 1.10 + grey[..., None]
    a = np.clip(a * 1.05 + 1, 0, 255)
    few = Image.fromarray(a[known].astype('uint8')[None]).quantize(96, Image.Quantize.MEDIANCUT, kmeans=3, dither=Image.Dither.NONE)
    a[known] = np.asarray(few.convert('RGB'))[0]
    return a


ART = _crisp()
CLASS['corpo'] = ~GROUND
CLASS['qualquer'] = IMAGE.max(-1) >= 0


def filled(allowed, box):
    """The sheet with only {allowed} stuffs kept inside {box} (x0, y0, x1, y1); every other pixel takes the nearest one kept."""
    key = (allowed, box)
    if key not in _CACHE:
        keep = np.zeros(IMAGE.shape[:2], bool)
        for c in allowed.strip('!').split():
            keep |= CLASS[c]
        inside = np.zeros_like(keep)
        inside[box[1]:box[3], box[0]:box[2]] = True
        keep &= inside
        # a pixel with hardly a neighbour of its kind is a stray
        pad = np.pad(keep.astype(int), 1)
        near = sum(pad[1 + i:pad.shape[0] - 1 + i, 1 + j:pad.shape[1] - 1 + j] for i in (-1, 0, 1) for j in (-1, 0, 1))
        if not allowed.startswith('!') and 'qualquer' not in allowed:
            keep &= near >= 4
        assert keep.any(), key
        img = ART.copy()
        ky, kx = np.nonzero(keep)
        ys, xs = np.nonzero(inside & ~keep)
        for i in range(0, len(ys), 400):
            d = (ys[i:i + 400, None] - ky[None]) ** 2 + (xs[i:i + 400, None] - kx[None]) ** 2
            at = d.argmin(1)
            img[ys[i:i + 400], xs[i:i + 400]] = ART[ky[at], kx[at]]
        _CACHE[key] = img
    return _CACHE[key]


# the middle of the figure and its soles in each view
VIEW = {'f': (69.8, 366.0), 's': (257.0, 364.0), 'b': (443.0, 363.4)}


def sheet(view, allowed, box, half=None, dy=0.0, dx=0.0, gain=1.0, back=0):
    """Takes the colour from a view of the sheet. {half}: 'L' or 'R', the half of the picture that both sides of her take.
    {back}: how much darker away from the light."""
    img = filled(allowed, box)
    cx, sole = VIEW[view]

    def paint(x, y, z, n):
        if view == 's':
            u = cx + 2 * z
        else:
            u = cx - 2 * x if view == 'f' else cx + 2 * x
            if half:
                u = cx + (2 if half == 'R' else -2) * abs(x)
        px, py = int(math.floor(u + dx)), int(math.floor(sole - 2 * (y + dy)))
        px, py = max(box[0], min(box[2] - 1, px)), max(box[1], min(box[3] - 1, py))
        return tuple(int(max(0, min(255, v * gain - back))) for v in img[py, px])
    return paint


def sides(f=None, b=None, s=None, u=None, d=None, other=None):
    """One painter for each side of a shape."""
    def paint(x, y, z, n):
        p = {'f': f, 'b': b, 'r': s, 'l': s, 'u': u, 'd': d}[n] or other
        return p(x, y, z, n)
    return paint


# ---------------------------------------------------------------- the shapes

PARTS = []


def _side(n):
    a = np.abs(n)
    k = int(np.argmax(a + np.array([0, 1e-6, 2e-6])))
    return ('r' if n[0] > 0 else 'l') if k == 0 else ('u' if n[1] > 0 else 'd') if k == 1 else ('b' if n[2] > 0 else 'f')


def mesh(name, group, verts, faces, paint, outward=True, side=None, tex=None):
    """faces: lists of 3 or 4 places in verts, turned outward from the middle of the shape unless told not to."""
    verts = [np.array(v, float) for v in verts]
    mid = sum(verts) / len(verts)
    out = []
    for f in faces:
        f = list(f)
        p = [verts[i] for i in f]
        n = np.cross(p[1] - p[0], p[2] - p[0]) if len(p) == 3 else np.cross(p[2] - p[0], p[3] - p[1])
        if np.linalg.norm(n) < 1e-9:
            continue
        n = n / np.linalg.norm(n)
        if outward and np.dot(n, sum(p) / len(p) - mid) < 0:
            f, n = f[::-1], -n
        if side and n @ np.array({'f': (0, 0, -1), 'b': (0, 0, 1), 'u': (0, 1, 0), 'd': (0, -1, 0), 'r': (1, 0, 0), 'l': (-1, 0, 0)}[side], float) < 0:
            f, n = f[::-1], -n  # (one-sided in the game: it must look the way it is said to)
        out.append({'v': f, 'n': n, 'side': side or _side(n)})
    PARTS.append({'name': name, 'group': group, 'verts': verts, 'faces': out, 'paint': paint})
    return PARTS[-1]


CUBE = [(0, 1, 2, 3), (4, 5, 6, 7), (0, 1, 5, 4), (1, 2, 6, 5), (2, 3, 7, 6), (3, 0, 4, 7)]


def ring(x0, x1, y, z0, z1):
    return [(x0, y, z0), (x1, y, z0), (x1, y, z1), (x0, y, z1)]


def box(name, group, lo, hi, paint, top=None, turn=None, at=None):
    """A box, or a tapered one with {top} = (x0, x1, z0, z1) of its upper side; {turn}: degrees about z, then x, round {at}."""
    t = top or (lo[0], hi[0], lo[2], hi[2])
    v = ring(lo[0], hi[0], lo[1], lo[2], hi[2]) + ring(t[0], t[1], hi[1], t[2], t[3])
    if turn:
        v = [tuple(rotate(p, turn, at or [(lo[i] + hi[i]) / 2 for i in range(3)])) for p in v]
    return mesh(name, group, v, CUBE, paint)


def rotate(p, turn, at):
    p = np.array(p, float) - np.array(at, float)
    rx, ry, rz = [math.radians(a) for a in turn]
    x, y, z = p
    y, z = y * math.cos(rx) - z * math.sin(rx), y * math.sin(rx) + z * math.cos(rx)
    x, z = x * math.cos(ry) + z * math.sin(ry), -x * math.sin(ry) + z * math.cos(ry)
    x, y = x * math.cos(rz) - y * math.sin(rz), x * math.sin(rz) + y * math.cos(rz)
    return np.array([x, y, z]) + np.array(at, float)


def tube(name, group, path, paint, yaw=0.0, caps=True):
    """A square stick along {path}: points (x, y, z, half across, half deep). {yaw}: its section turned about its own length."""
    pts = [np.array(p[:3], float) for p in path]
    v = []
    for i, p in enumerate(pts):
        d = pts[min(i + 1, len(pts) - 1)] - pts[max(i - 1, 0)]
        d = d / np.linalg.norm(d)
        ref = np.array([0, 0, 1.0]) if abs(d[2]) < 0.8 else np.array([0, 1.0, 0])
        a = np.cross(ref, d)
        a /= np.linalg.norm(a)
        b = np.cross(d, a)
        c, s = math.cos(math.radians(yaw)), math.sin(math.radians(yaw))
        a, b = a * c + b * s, b * c - a * s
        hw, hd = path[i][3], path[i][4] if len(path[i]) > 4 else path[i][3]
        v += [p - a * hw - b * hd, p + a * hw - b * hd, p + a * hw + b * hd, p - a * hw + b * hd]
    parts = []
    for i in range(len(pts) - 1):
        k = i * 4
        seg = [v[k + j] for j in range(8)]
        parts.append(seg)
    faces, verts = [], v
    for i in range(len(pts) - 1):
        k = i * 4
        mid = sum(verts[k:k + 8]) / 8
        for j in range(4):
            f = [k + j, k + (j + 1) % 4, k + 4 + (j + 1) % 4, k + 4 + j]
            p = [verts[q] for q in f]
            n = np.cross(p[2] - p[0], p[3] - p[1])
            faces.append(f if np.dot(n, sum(p) / 4 - mid) > 0 else f[::-1])
    if caps:
        for f, to in (([0, 1, 2, 3], pts[0] - pts[1]), ([len(v) - 4 + j for j in range(4)], pts[-1] - pts[-2])):
            p = [verts[q] for q in f]
            faces.append(f if np.dot(np.cross(p[2] - p[0], p[3] - p[1]), to) > 0 else f[::-1])
    return mesh(name, group, verts, faces, paint, outward=False)


def skin(name, group, rows, paint, inner=None, closed=False, away=None):
    """A cloth hung on rows of points, each row as long as the next; {inner} paints the other side of it (None: not there)."""
    w = len(rows[0])
    v = [np.array(p, float) for r in rows for p in r]
    faces = []
    for i in range(len(rows) - 1):
        for j in range(w - (0 if closed else 1)):
            k = (j + 1) % w
            faces.append([i * w + j, i * w + k, (i + 1) * w + k, (i + 1) * w + j])
    if away is not None:
        # (one-sided in the game: every face must look away from {away})
        for i, f in enumerate(faces):
            p = [v[k] for k in f]
            if np.dot(np.cross(p[2] - p[0], p[3] - p[1]), sum(p) / 4 - np.array(away, float)) < 0:
                faces[i] = f[::-1]
    mesh(name, group, v, faces, paint, outward=False)
    if inner:
        mesh(name + '_avesso', group, v, [f[::-1] for f in faces], inner, outward=False)


def sprite(name, group, grid, cell, corner, across, down, thick, edge=None):
    """A picture cut out and given thickness, like an item in the hand. grid: rows of colours (None: nothing); {corner}: the
    place of its top left; {across}, {down}: the ways of a column and a row; {thick}: from its front to its back."""
    corner, across, down, thick = [np.array(q, float) for q in (corner, across, down, thick)]
    H, W = len(grid), len(grid[0])
    P = lambda i, j, t=0: corner + across * (j * cell) + down * (i * cell) + thick * t
    edge = edge or (lambda c, k: tuple(int(q * (0.72 if k in 'dr' else 0.95)) for q in c))
    verts, faces, colours = [], [], []

    def quad(ps, c):
        k = len(verts)
        verts.extend(ps)
        faces.append([k, k + 1, k + 2, k + 3])
        colours.append(c)
    on = lambda i, j: 0 <= i < H and 0 <= j < W and grid[i][j] is not None
    n = np.cross(across, down)
    flip = np.dot(n, thick) > 0
    order = (lambda q: q[::-1]) if flip else (lambda q: q)
    quad(order([P(0, 0), P(0, W), P(H, W), P(H, 0)]), 'face')
    quad(order([P(0, 0, 1), P(H, 0, 1), P(H, W, 1), P(0, W, 1)]), 'face')
    # the rims, a run of cells at a time
    for i in range(H + 1):
        for up in (True, False):
            j = 0
            while j < W:
                t = (lambda q: on(i, q) and not on(i - 1, q)) if up else (lambda q: on(i - 1, q) and not on(i, q))
                if t(j):
                    e = j
                    while e < W and t(e):
                        e += 1
                    q = [P(i, j), P(i, j, 1), P(i, e, 1), P(i, e)]
                    quad(order(q if up else q[::-1]), ('h', i if up else i - 1, j, e, 'u' if up else 'd'))
                    j = e
                else:
                    j += 1
    for j in range(W + 1):
        for left in (True, False):
            i = 0
            while i < H:
                t = (lambda q: on(q, j) and not on(q, j - 1)) if left else (lambda q: on(q, j - 1) and not on(q, j))
                if t(i):
                    e = i
                    while e < H and t(e):
                        e += 1
                    q = [P(i, j), P(e, j), P(e, j, 1), P(i, j, 1)]
                    quad(order(q if left else q[::-1]), ('v', j if left else j - 1, i, e, 'l' if left else 'r'))
                    i = e
                else:
                    i += 1
    m = mesh(name, group, verts, faces, None, outward=False)
    m['sprite'] = {'grid': grid, 'cell': cell, 'corner': corner, 'across': across, 'down': down, 'what': colours, 'edge': edge}
    return m


# ---------------------------------------------------------------- the skin of it all

def unfold(width=512):
    """Lays every face on one picture and paints it. Gives the picture; each face gets its 'uv'."""
    todo = []
    for p in PARTS:
        for i, f in enumerate(p['faces']):
            q = [p['verts'][k] for k in f['v']]
            if 'sprite' in p:
                s = p['sprite']
                what = s['what'][i]
                if what == 'face':
                    if i == 0:
                        s['slot'] = {'w': len(s['grid'][0]), 'h': len(s['grid']), 'draw': (lambda a, b, s=s: s['grid'][b][a] if 0 <= b < len(s['grid']) and 0 <= a < len(s['grid'][0]) else None)}
                        todo.append(s['slot'])
                    f['uv'] = (s['slot'], [((v - s['corner']) @ s['across'] / s['cell'], (v - s['corner']) @ s['down'] / s['cell']) for v in q])
                else:
                    kind, line, a, b, k = what
                    s_ = s

                    def draw(u, v, s=s_, kind=kind, line=line, a=a, b=b, k=k):
                        at = max(a, min(b - 1, a + u))
                        c = s['grid'][line][at] if kind == 'h' else s['grid'][at][line]
                        return s['edge'](c, k)
                    slot = {'w': b - a, 'h': 1, 'draw': draw}
                    todo.append(slot)
                    way = s['across'] if kind == 'h' else s['down']
                    f['uv'] = (slot, [((v - s['corner']) @ way / s['cell'] - a, 0.15 if j in (0, 3) else 0.85) for j, v in enumerate(q)])
                continue
            n = f['n']
            # upright across the face: rows of texels level, so that what is taken from the sheet stays crisp
            up = np.array([0, 1.0, 0]) if abs(n[1]) < 0.9 else np.array([0, 0, 1.0])
            v_ = up - n * (up @ n)
            v_ /= np.linalg.norm(v_)
            u_ = np.cross(v_, n)
            at = [(c @ u_, -(c @ v_)) for c in q]
            u0, v0 = min(a[0] for a in at), min(a[1] for a in at)
            # texels start on the sheet's own pixels
            u0, v0 = math.floor(u0 * DENSITY) / DENSITY, math.floor(v0 * DENSITY) / DENSITY
            u1, v1 = max(a[0] for a in at), max(a[1] for a in at)
            base = n * (q[0] @ n)

            def draw(a, b, paint=p['paint'], u_=u_, v_=v_, u0=u0, v0=v0, base=base, k=f['side']):
                c = base + u_ * (u0 + (a + 0.5) / DENSITY) - v_ * (v0 + (b + 0.5) / DENSITY)
                return paint(float(c[0]), float(c[1]), float(c[2]), k)
            slot = {'w': max(1, math.ceil((u1 - u0) * DENSITY - 1e-6)), 'h': max(1, math.ceil((v1 - v0) * DENSITY - 1e-6)), 'draw': draw}
            todo.append(slot)
            f['uv'] = (slot, [((a[0] - u0) * DENSITY, (a[1] - v0) * DENSITY) for a in at])
    x = y = shelf = 0
    for s in sorted(todo, key=lambda s: (-s['h'], -s['w'])):
        if x + s['w'] + 2 > width:
            x, y, shelf = 0, y + shelf, 0
        s['at'] = (x + 1, y + 1)
        x, shelf = x + s['w'] + 2, max(shelf, s['h'] + 2)
    height = next(k for k in (128, 256, 512, 1024) if k >= y + shelf)
    img = Image.new('RGBA', (width, height), (0, 0, 0, 0))
    for s in todo:
        ox, oy = s['at']
        for b in range(-1, s['h'] + 1):
            for a in range(-1, s['w'] + 1):
                c = s['draw'](a, b)
                if c is not None:
                    img.putpixel((ox + a, oy + b), tuple(c) + (255,) if len(c) == 3 else tuple(c))
    for p in PARTS:
        for f in p['faces']:
            s, uv = f['uv']
            f['uv'] = [(round(s['at'][0] + a, 3), round(s['at'][1] + b, 3)) for a, b in uv]
    return img
