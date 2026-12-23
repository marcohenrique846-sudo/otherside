"""
Shared pieces for painting cube models with baked ambient occlusion (since 1.52.0; first written for the Guardian Shield).

A model here is a list of Blockbench-style elements: {"from", "to", "origin", "rotation": [x, y, z], "faces": {...}},
plus any keys of one's own (a "name" to choose the paint by, say). The steps:

  placed = pack(elements, size)          every face its own rectangle in a size x size texture (1 texel a pixel)
  smp = samples(elements, placed, ...)   for every texel: its point and normal on the model and how open it is to the sky
  ... paint from smp ...
  json_elements(elements, placed, size)  the elements of a Minecraft block/item model with those UVs

Face conventions are Minecraft's (u runs along -x on the north face, +x on the south, -z on the east, +z on the west,
+x on up and down; v runs down the sides, +z on up, -z on down) and element rotations are right-handed like Blockbench's.
"""
import base64
import io
import json
import math

import numpy as np

RAYS = 40

# Face layout in the element's own space: (corner at uv 0,0, u direction, v direction, normal, size axes)
FACES = {
    "north": (lambda f, t: (t[0], t[1], f[2]), (-1, 0, 0), (0, -1, 0), (0, 0, -1), (0, 1)),
    "south": (lambda f, t: (f[0], t[1], t[2]), (1, 0, 0), (0, -1, 0), (0, 0, 1), (0, 1)),
    "east": (lambda f, t: (t[0], t[1], t[2]), (0, 0, -1), (0, -1, 0), (1, 0, 0), (2, 1)),
    "west": (lambda f, t: (f[0], t[1], f[2]), (0, 0, 1), (0, -1, 0), (-1, 0, 0), (2, 1)),
    "up": (lambda f, t: (f[0], t[1], f[2]), (1, 0, 0), (0, 0, 1), (0, 1, 0), (0, 2)),
    "down": (lambda f, t: (f[0], f[1], t[2]), (1, 0, 0), (0, 0, -1), (0, -1, 0), (0, 2)),
}


def rotation(e):
    rot = e.get("rotation") or [0, 0, 0]
    m = np.eye(3)
    for axis, deg in enumerate(rot):
        if not deg:
            continue
        c, s = math.cos(math.radians(deg)), math.sin(math.radians(deg))
        r = [np.array([[1, 0, 0], [0, c, -s], [0, s, c]]), np.array([[c, 0, s], [0, 1, 0], [-s, 0, c]]),
             np.array([[c, -s, 0], [s, c, 0], [0, 0, 1]])][axis]
        m = m @ r
    return m


def face_size(e, face, density=1):
    size = [abs(e["to"][k] - e["from"][k]) * density for k in range(3)]
    axes = FACES[face][4]
    return math.ceil(size[axes[0]] - 1e-6) or 1, math.ceil(size[axes[1]] - 1e-6) or 1


def pack(elements, size, density=1):
    """
    Gives every face of every element its own rectangle (density texels a pixel): tallest first, in shelves `size`
    texels wide.
    """
    rects = []
    for i, e in enumerate(elements):
        for face in FACES:
            if face in e["faces"] and e["faces"][face].get("texture") is not None:
                w, h = face_size(e, face, density)
                rects.append((w, h, i, face))
    rects.sort(key=lambda r: (-r[1], -r[0]))
    x = y = shelf = 0
    placed = {}
    for w, h, i, face in rects:
        if x + w > size:
            x, y, shelf = 0, y + shelf, 0
        placed[(i, face)] = (x, y, w, h)
        x += w
        shelf = max(shelf, h)
    if y + shelf > size:
        raise SystemExit(f"faces do not fit in {size}x{size} ({y + shelf} rows)")
    return placed


def boxes(elements):
    return [(np.array(e["from"], float), np.array(e["to"], float), np.array(e.get("origin", [8, 8, 8]), float),
             rotation(e)) for e in elements]


def occlusion(p, n, bxs, rng, reach=8.0, ground=None):
    """The share of cosine-weighted rays from p that leave without hitting any cube (or the ground) within reach."""
    t = np.cross(n, [0, 1, 0] if abs(n[1]) < 0.9 else [1, 0, 0])
    t /= np.linalg.norm(t)
    b = np.cross(n, t)
    r1, r2 = rng.random(RAYS), rng.random(RAYS)
    rr, phi = np.sqrt(r1), 2 * math.pi * r2
    dirs = (np.outer(rr * np.cos(phi), t) + np.outer(rr * np.sin(phi), b) + np.outer(np.sqrt(1 - r1), n))
    start = p + n * 0.02
    hit = np.zeros(RAYS, bool)
    for lo, hi, o, m in bxs:
        lp = (start - o) @ m + o          # into the box's own (unrotated) space: m^T (p - o) + o
        ld = dirs @ m
        with np.errstate(divide="ignore", invalid="ignore"):
            inv = 1.0 / ld
            t0 = (lo - lp) * inv
            t1 = (hi - lp) * inv
        tmin = np.nanmax(np.minimum(t0, t1), axis=1)
        tmax = np.nanmin(np.maximum(t0, t1), axis=1)
        hit |= (tmax >= np.maximum(tmin, 0.0)) & (tmin < reach)
    if ground is not None and start[1] > ground:
        with np.errstate(divide="ignore", invalid="ignore"):
            tg = (ground - start[1]) / dirs[:, 1]
        hit |= (dirs[:, 1] < 0) & (tg < reach)
    return 1.0 - hit.mean()


def samples(elements, placed, seed=1851, reach=8.0, ground=None):
    """(u, v, point, normal, ao, element index, face, a, b) for every texel; a, b run 0..1 across the face."""
    bxs = boxes(elements)
    rng = np.random.default_rng(seed)
    out = []
    for (i, face), (x0, y0, w, h) in placed.items():
        e = elements[i]
        f, t = e["from"], e["to"]
        corner, du, dv, nrm, axes = FACES[face]
        size = [abs(t[k] - f[k]) for k in range(3)]
        # a face thinner than a texel is stretched over it
        su = size[axes[0]] / w if size[axes[0]] else 0.0
        sv = size[axes[1]] / h if size[axes[1]] else 0.0
        c = np.array(corner(f, t), float)
        lo, hi, o, m = bxs[i]
        n = m @ np.array(nrm, float)
        for a in range(w):
            for bb in range(h):
                local = c + (a + 0.5) * su * np.array(du) + (bb + 0.5) * sv * np.array(dv)
                p = m @ (local - o) + o
                ao = occlusion(p, n, bxs, rng, reach, ground)
                out.append((x0 + a, y0 + bb, p, n, ao, i, face, (a + 0.5) / w, (bb + 0.5) / h))
    return out


def samples_fast(elements, placed, seed=1851, reach=8.0):
    """As samples (no ground), a whole face at a time: many times faster, its rays drawn in another order."""
    bxs = boxes(elements)
    rng = np.random.default_rng(seed)
    out = []
    for (i, face), (x0, y0, w, h) in placed.items():
        e = elements[i]
        f, t = e["from"], e["to"]
        corner, du, dv, nrm, axes = FACES[face]
        size = [abs(t[k] - f[k]) for k in range(3)]
        _, _, o, m = bxs[i]
        aa, bb = (v.ravel() for v in np.meshgrid((np.arange(w) + 0.5) / w, (np.arange(h) + 0.5) / h, indexing="ij"))
        local = np.array(corner(f, t), float) + np.outer(aa * size[axes[0]], du) + np.outer(bb * size[axes[1]], dv)
        p = (local - o) @ m.T + o
        n = m @ np.array(nrm, float)
        t1 = np.cross(n, [0, 1, 0] if abs(n[1]) < 0.9 else [1, 0, 0])
        t1 /= np.linalg.norm(t1)
        t2 = np.cross(n, t1)
        r1, phi = rng.random((len(p), RAYS)), 2 * math.pi * rng.random((len(p), RAYS))
        rr = np.sqrt(r1)
        dirs = (rr * np.cos(phi))[..., None] * t1 + (rr * np.sin(phi))[..., None] * t2 + np.sqrt(1 - r1)[..., None] * n
        start = p + n * 0.02
        hit = np.zeros((len(p), RAYS), bool)
        for lo, hi, bo, bm in bxs:
            lp = ((start - bo) @ bm + bo)[:, None]
            with np.errstate(divide="ignore", invalid="ignore"):
                inv = 1.0 / (dirs @ bm)
                a, b = (lo - lp) * inv, (hi - lp) * inv
            tmin, tmax = np.fmax.reduce(np.minimum(a, b), axis=2), np.fmin.reduce(np.maximum(a, b), axis=2)
            hit |= (tmax >= np.maximum(tmin, 0.0)) & (tmin < reach)
        ao = 1.0 - hit.mean(axis=1)
        for k in range(len(p)):
            out.append((x0 + k // h, y0 + k % h, p[k], n, ao[k], i, face, aa[k], bb[k]))
    return out


def set_uvs(elements, placed):
    for (i, face), (x0, y0, w, h) in placed.items():
        f = elements[i]["faces"][face]
        f["uv"] = [x0, y0, x0 + w, y0 + h]
        f.pop("rotation", None)
        f["texture"] = 0


def r(v):
    v = round(float(v), 3)
    return int(v) if v == int(v) else v


def json_elements(elements, size, texture="#0"):
    """The elements of a Minecraft model (UVs 0..16) from elements whose UVs are in texels of a size x size texture."""
    out = []
    for e in elements:
        el = {"from": [r(v) for v in e["from"]], "to": [r(v) for v in e["to"]], "faces": {}}
        axes = [(k, a) for k, a in enumerate(e.get("rotation") or [0, 0, 0]) if a]
        if axes:
            k, angle = axes[0]
            el["rotation"] = {"angle": r(angle), "axis": "xyz"[k], "origin": [r(v) for v in e["origin"]]}
        if e.get("shade") is False:
            el["shade"] = False
        for face, data in e["faces"].items():
            if data.get("texture") is None:
                continue
            el["faces"][face] = {"uv": [r(c * 16 / size) for c in data["uv"]], "texture": texture}
        out.append(el)
    return out


def bbmodel(name, elements, size, img, display=None, fmt="java_block"):
    """A Blockbench project of these elements with the texture embedded (to look at or keep working on in Blockbench)."""
    buf = io.BytesIO()
    img.save(buf, "PNG")
    els = []
    for k, e in enumerate(elements):
        el = {"name": e.get("name", "cube"), "type": "cube", "uuid": f"00000000-0000-4000-8000-{k:012d}",
              "from": e["from"], "to": e["to"], "origin": e.get("origin", [8, 8, 8]), "autouv": 0, "color": k % 8,
              "faces": {f: {"uv": d["uv"], "texture": 0} for f, d in e["faces"].items() if d.get("texture") is not None}}
        if any(e.get("rotation") or []):
            el["rotation"] = e["rotation"]
        els.append(el)
    model = {
        "meta": {"format_version": "4.10", "model_format": fmt, "box_uv": False},
        "name": name, "visible_box": [1, 1, 0], "resolution": {"width": size, "height": size},
        "elements": els, "outliner": [el["uuid"] for el in els],
        "textures": [{"name": name, "id": "0", "width": size, "height": size, "uv_width": size, "uv_height": size,
                      "uuid": "00000000-0000-4000-9000-000000000000", "render_mode": "default", "render_sides": "auto",
                      "source": "data:image/png;base64," + base64.b64encode(buf.getvalue()).decode()}],
    }
    if display:
        model["display"] = display
    return json.dumps(model, indent=1)
