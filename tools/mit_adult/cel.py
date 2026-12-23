"""Soft cel shading over low.py: painted sheets shaded by their smooth normals, plain pieces coloured along a ramp."""
import numpy as np
from PIL import Image, ImageDraw

import os

from low import CHARTS, PI, Chart, Mesh, Paint, agreeing, arr, catmull, frames, grid, oriented, rgb, unit

RAMPS = {}


def glow(n):
    """How lit a place is. Front and back alike, as in the sheet Marco sent: only what looks down or aside is in shade."""
    n = np.asarray(n, float)
    return .85 * np.abs(n[..., 2]) + .42 * np.abs(n[..., 0]) + .08 * n[..., 0] + np.where(n[..., 1] > 0, .60, .55) * n[..., 1]


def metal(n):
    return np.maximum(np.asarray(n, float) @ unit(np.array([.35, .75, 0])) * .45 + .20 * np.abs(np.asarray(n)[..., 2]) + .50, .24)


def step(x, a, b):
    t = np.clip((x - a) / (b - a), 0, 1)
    return t * t * (3 - 2 * t)


def ramp(colors):
    """(shine, lit, shade, deep) along 96 texels: -0.4 .. 1.3 of light."""
    if colors not in RAMPS:
        x = np.linspace(-.4, 1.3, 96)[:, None]
        c = [np.array(rgb(q), float) for q in colors]
        v = c[3] + (c[2] - c[3]) * step(x, .02, .14) + (c[1] - c[2]) * step(x, .40, .50) + (c[0] - c[1]) * step(x, .93, 1.02)
        ch = Chart(96, 6)
        ch.img = Image.fromarray(np.repeat(np.clip(v, 0, 255)[None].astype(np.uint8), 6, 0), 'RGB').convert('RGBA')
        RAMPS[colors] = ch
        CHARTS.append(ch)
    return RAMPS[colors]


def face_normals(v, f):
    n = []
    for x in f:
        p = v[list(x)]
        q = np.cross(p[1] - p[0], p[2] - p[0])
        if len(p) == 4:
            q = q + np.cross(p[2] - p[0], p[3] - p[0])
        n.append(q)
    return np.array(n)


def solid(name, group, piece, colors, orient='volume', smooth=True, light=glow, mesh=None):
    v, f = piece
    v = np.asarray(v, float).reshape(-1, 3)
    f = oriented(v, f, orient)
    fn = face_normals(v, f)
    vn = np.zeros_like(v)
    for x, n in zip(f, fn):
        for i in x:
            vn[i] += n
    vn, fu = unit(vn), unit(fn)
    m = mesh or Mesh(name, group)
    k = m.add(v)
    c = ramp(tuple(colors))
    for x, n in zip(f, fu):
        q = [light(vn[i]) if smooth and vn[i] @ n > .5 else light(n) for i in x]
        # a little across the ramp, so no face is a line in the texture
        m.f.append((tuple(i + k for i in x), c, [(float(np.clip((g + .4) / 1.7 * 96, .5, 95.5)), 1.5 + 3 * ((j // 2) % 2)) for j, g in enumerate(q)]))
    return m


def grid_normals(p, closed):
    du = (np.roll(p, -1, 1) - np.roll(p, 1, 1)) if closed else np.gradient(p, axis=1)
    dv = np.gradient(p, axis=0)
    return unit(np.cross(du, dv))


FINE = .55 if os.environ.get('DRAFT') else 1  # a draft builds quicker, with a coarser picture


def sheet(name, group, rings, paint, base, closed=True, density=16, out=None, angles=None, shade=.17, clear=False, inside=False, tint=(.80, .84, .97), mesh=None, light=glow, flat=False, traced=None):
    """Rows x columns of places as one painted sheet. out: a point on its inner side (default: its middle). inside: seen from within."""
    p = np.asarray(rings, float)
    rows, cols = p.shape[:2]
    m = mesh or Mesh(name, group)
    q = np.concatenate([p, p[:, :1]], 1) if closed else p
    du = np.linalg.norm(np.diff(q, axis=1), axis=2)
    dv = np.linalg.norm(np.diff(p, axis=0), axis=2)
    us, vs = np.concatenate([[0], np.cumsum(du.mean(0))]), np.concatenate([[0], np.cumsum(dv.mean(1))])
    density *= FINE
    chart = Chart(du.sum(1).max() * density, max(vs[-1], .2) * density, None if clear else base)
    CHARTS.append(chart)
    w, h = chart.img.size
    # painted at twice the size, brought down for clean edges
    big = Image.new('RGBA', (w * 2, h * 2), (0, 0, 0, 0) if clear else rgb(base) + (255,))
    holder = Chart(2, 2)
    holder.img, holder.d = big, ImageDraw.Draw(big)
    us, vs = us / us[-1], vs / vs[-1]
    if angles is None:
        angles = np.linspace(-PI, PI, cols + 1) if closed else np.linspace(0, 1, cols)
    if paint:
        paint(Paint(holder, density * 2, us, vs, np.asarray(angles), p[:, :, 1].mean(1)))
    small = np.asarray(holder.img.resize((w, h), Image.BOX)).astype(float)
    n = grid_normals(p, closed)
    c0 = p.mean((0, 1)) if out is None else np.asarray(out, float)
    way = np.sum(n * (p - c0)) if out is None else np.sum(n * (p - c0) * [1, 0, 1])
    if way < 0:
        n = -n
    if shade and flat:
        # one tone for each facet, as cut paper
        nn = np.concatenate([n, n[:, :1]], 1) if closed else n
        g = light(unit(nn[:-1, :-1] + nn[1:, :-1] + nn[:-1, 1:] + nn[1:, 1:]))
        c = np.clip(np.searchsorted(us, (np.arange(w) + .5) / w) - 1, 0, g.shape[1] - 1)
        r = np.clip(np.searchsorted(vs, (np.arange(h) + .5) / h) - 1, 0, g.shape[0] - 1)
        lit = np.round(step(g[r][:, c], .15, .95) * 5)[..., None] / 5
        small[..., :3] *= np.array(tint) * (1 - lit) + lit
    elif shade:
        nn = np.concatenate([n, n[:, :1]], 1) if closed else n
        g = light(nn)
        x, y = (np.arange(w) + .5) / w, (np.arange(h) + .5) / h
        row = np.array([np.interp(x, us, r) for r in g])
        full = np.array([np.interp(y, vs, row[:, i]) for i in range(w)]).T
        lit = step(full, .40, .50)[..., None]
        deep = step(full, .02, .14)[..., None]
        t = np.array(tint)
        small[..., :3] *= t * (.86 + .14 * deep) * (1 - lit) + lit
    if traced:
        small = lay(small, p, n if out is None or not inside else n, us, vs, closed, group, **traced)
    small[..., 3] = np.where(small[..., 3] > 127, 255, 0)
    chart.img = Image.fromarray(np.clip(small, 0, 255).astype(np.uint8), 'RGBA')
    v = p.reshape(-1, 3)
    k = m.add(v)
    fn = n.reshape(-1, 3)
    for r in range(rows - 1):
        for c in range(cols if closed else cols - 1):
            d = (c + 1) % cols
            f = [r * cols + c, r * cols + d, (r + 1) * cols + d, (r + 1) * cols + c]
            uv = [(np.clip(us[a] * w, .3, w - .3), np.clip(vs[b] * h, .3, h - .3)) for a, b in ((c, r), (c + 1, r), (c + 1, r + 1), (c, r + 1))]
            keep = [i for i in range(4) if not any(np.linalg.norm(v[f[i]] - v[f[j]]) < 1e-6 for j in range(i))]
            if len(keep) < 3:
                continue
            f, uv = [f[i] for i in keep], [uv[i] for i in keep]
            nn = face_normals(v, [f])[0]
            if (nn @ fn[f].sum(0) < 0) != inside:
                f, uv = f[::-1], uv[::-1]
            m.f.append((tuple(i + k for i in f), chart, uv))
    return m


def spread(q, us, vs, w, h, closed, fold=None):
    """A grid's values for every texel of its chart. fold: only the front, this wide (0..1 across), said again and again round it."""
    q = np.concatenate([q, q[:, :1]], 1) if closed else q
    x, y = (np.arange(w) + .5) / w, (np.arange(h) + .5) / h
    if fold:
        x = .5 + fold * (1 - np.abs(((x - .5) / fold + 1) % 4 - 2))
    c = np.clip(np.searchsorted(us, x, 'right') - 1, 0, len(us) - 2)
    r = np.clip(np.searchsorted(vs, y, 'right') - 1, 0, len(vs) - 2)
    f = ((x - us[c]) / np.maximum(us[c + 1] - us[c], 1e-9))[None, :, None]
    g = ((y - vs[r]) / np.maximum(vs[r + 1] - vs[r], 1e-9))[:, None, None]
    a, b = q[r][:, c], q[r][:, c + 1]
    d, e = q[r + 1][:, c], q[r + 1][:, c + 1]
    return (a * (1 - f) + b * f) * (1 - g) + (d * (1 - f) + e * f) * g


def around_rows(c, ok):
    """What no view shows of a sleeve or a leg goes on round it: each row takes the nearest colour of its own (bands stay bands)."""
    h, w = ok.shape
    good = ok & np.roll(ok, 2, 1) & np.roll(ok, -2, 1)  # not the very edge, which is the outline
    at = np.arange(3 * w)
    g = np.tile(good, 3)
    left = np.maximum.accumulate(np.where(g, at, -10 ** 6), 1)
    right = np.minimum.accumulate(np.where(g, at, 10 ** 6)[:, ::-1], 1)[:, ::-1]
    near = np.where(at - left <= right - at, left, right)[:, w:2 * w]
    any_ = good.any(1)
    out = c[np.arange(h)[:, None], np.where(any_[:, None], near, 0) % w]
    c = np.where((good | ~any_[:, None])[..., None], c, out)
    return c, ok | any_[:, None]


def lay(small, p, n, us, vs, closed, group, kind, views, cut=None, fold=None, at=None, wash=1.0, after=None, tone=None, rows=False, **more):
    """The drawing laid over a painted sheet. cut(world places, how far down the sheet) says where what the drawing leaves empty is taken away."""
    from build import stance_of
    from tracing import fill, trace
    h, w = small.shape[:2]
    p = p if at is None else at  # the drawing's places, where the piece itself was moved
    q, m = spread(p, us, vs, w, h, closed, fold), unit(spread(n, us, vs, w, h, closed, fold))
    turned, moved = stance_of(group)
    q, m = q @ turned.T + moved, m @ turned.T
    c, ok, there = trace(q, m, kind, views, **more)
    if ok.any():
        if rows:
            c, ok = around_rows(c, ok)
        c = fill(c, ok)
        if tone is not None:
            c = c * np.array(tone)
        small[..., :3] = small[..., :3] * (1 - wash) + c * wash
    if cut is not None:
        gone = (cut(q, ((np.arange(h) + .5) / h)[:, None]) & (there < .5)).astype(np.float32)
        for _ in range(2 if FINE == 1 else 0):  # clean edges, no crumbs
            z = np.pad(gone, 3, mode='edge').cumsum(0).cumsum(1)
            z = np.pad(z, ((1, 0), (1, 0)))
            gone = ((z[7:, 7:] - z[:-7, 7:] - z[7:, :-7] + z[:-7, :-7]) > 24.5).astype(np.float32)
        small[..., 3] = np.where(gone > .5, 0, small[..., 3])
    if after:
        small = after(small, q)
    return small


def blade(path, width, thick, n=8, taper=(.6, 1, .9, .6, 0), up=None, center=(0, 54, .6)):
    """A lock of hair: a soft-edged pointed tube."""
    p = catmull(path, n)
    t = np.linspace(0, 1, n)
    w = np.interp(t, np.linspace(0, 1, len(taper)), taper)
    w[-1] = .02
    u = unit((p - np.asarray(center)) * [1, .2, 1]) if up is None else up
    _, s, nn = frames(p, u)
    a = np.linspace(0, 2 * PI, 6, endpoint=False)
    v = p[:, None] + s[:, None] * (np.cos(a)[None, :, None] * (w * width)[:, None, None]) + nn[:, None] * (np.sin(a)[None, :, None] * (w * thick)[:, None, None])
    k = n * 6
    f = grid(n, 6, True) + [(j, (j + 1) % 6, k) for j in range(6)] + [((n - 1) * 6 + j, (n - 1) * 6 + (j + 1) % 6, k + 1) for j in range(6)]
    return np.vstack([v.reshape(-1, 3), p[0], p[-1]]), f


__all__ = ['lay', 'spread', 'RAMPS', 'agreeing', 'arr', 'blade', 'glow', 'metal', 'ramp', 'sheet', 'solid', 'step']
