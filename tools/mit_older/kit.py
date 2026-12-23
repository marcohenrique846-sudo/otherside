"""The older Mit (1.90.1): what the parts are built with: smooth curves, lofts, tubes, ribbons, and the anime materials.

Metres, Z up, she looks toward -Y, her left is +X.
"""
import math
import os

import bmesh
import bpy
import numpy as np
from mathutils import Vector
from mathutils.bvhtree import BVHTree

PARTS = []  # (object, bones it may follow, outline width)
COLLECTION = [None]


def arr(*v):
    return np.array(v, dtype=float)


def unit(v):
    v = np.asarray(v, dtype=float)
    return v / np.maximum(np.linalg.norm(v, axis=-1, keepdims=True), 1e-12)


def catmull(points, n):
    """n points on a smooth way through the given ones (rows of any width)."""
    p = np.asarray(points, dtype=float)
    if len(p) == 2:
        t = np.linspace(0, 1, n)[:, None]
        return p[0] * (1 - t) + p[1] * t
    p = np.vstack([2 * p[0] - p[1], p, 2 * p[-1] - p[-2]])
    t = np.linspace(0, len(p) - 3 - 1e-9, n)
    i = t.astype(int)
    f = (t - i)[:, None]
    a, b, c, d = p[i], p[i + 1], p[i + 2], p[i + 3]
    return 0.5 * (2 * b + (c - a) * f + (2 * a - 5 * b + 4 * c - d) * f ** 2 + (3 * b - a - 3 * c + d) * f ** 3)


def pchip(x, y, q):
    """Through the points without swinging past them; x rising, y rows of any width."""
    x = np.asarray(x, float)
    y = np.asarray(y, float)
    flat = y.ndim == 1
    if flat:
        y = y[:, None]
    h = np.diff(x)[:, None]
    s = np.diff(y, axis=0) / h
    d = np.zeros_like(y)
    d[0], d[-1] = s[0], s[-1]
    for k in range(1, len(x) - 1):
        ok = s[k - 1] * s[k] > 0
        w1, w2 = 2 * h[k] + h[k - 1], h[k] + 2 * h[k - 1]
        with np.errstate(divide='ignore', invalid='ignore'):
            d[k] = np.where(ok, (w1 + w2) / (w1 / s[k - 1] + w2 / s[k]), 0)
    q = np.clip(np.atleast_1d(np.asarray(q, float)), x[0], x[-1])
    i = np.clip(np.searchsorted(x, q, side='right') - 1, 0, len(x) - 2)
    t = ((q - x[i]) / h[i, 0])[:, None]
    r = (y[i] * (2 * t ** 3 - 3 * t ** 2 + 1) + h[i] * d[i] * (t ** 3 - 2 * t ** 2 + t)
         + y[i + 1] * (-2 * t ** 3 + 3 * t ** 2) + h[i] * d[i + 1] * (t ** 3 - t ** 2))
    return r[:, 0] if flat else r


def smooth(a, b, x):
    t = np.clip((np.asarray(x, float) - a) / (b - a), 0, 1)
    return t * t * (3 - 2 * t)


def spow(v, e):
    return np.sign(v) * np.abs(v) ** e


# ---------------------------------------------------------------- meshes

def make(name, verts, faces, mat, bones=(), outline=0.0011, uv=None, smooth_shade=True, flip=False, doubles=True):
    me = bpy.data.meshes.new(name)
    me.from_pydata([tuple(map(float, v)) for v in verts], [], [tuple(int(i) for i in f) for f in faces])
    if uv is not None:
        layer = me.uv_layers.new(name='UVMap')
        idx = np.empty(len(me.loops), dtype=np.int32)
        me.loops.foreach_get('vertex_index', idx)
        layer.data.foreach_set('uv', np.asarray(uv, dtype=np.float32)[idx].ravel())
    bm = bmesh.new()
    bm.from_mesh(me)
    if doubles:
        bmesh.ops.remove_doubles(bm, verts=bm.verts, dist=1e-6)
    if flip is None:
        bmesh.ops.recalc_face_normals(bm, faces=bm.faces)
    elif flip:
        bmesh.ops.reverse_faces(bm, faces=bm.faces)
    bm.to_mesh(me)
    bm.free()
    me.polygons.foreach_set('use_smooth', [smooth_shade] * len(me.polygons))
    ob = bpy.data.objects.new(name, me)
    COLLECTION[0].objects.link(ob)
    me.materials.append(mat)
    PARTS.append((ob, tuple(bones), outline))
    return ob


def grid(rows, cols, closed, start=0):
    """Faces of a sheet of rows x cols points (its columns closing into a ring if asked)."""
    f = []
    for r in range(rows - 1):
        for c in range(cols if closed else cols - 1):
            d = (c + 1) % cols
            f.append((start + r * cols + c, start + r * cols + d, start + (r + 1) * cols + d, start + (r + 1) * cols + c))
    return f


def sheet(name, p, mat, closed=False, caps=(False, False), uv=True, **k):
    """A sheet p[row][col] = point."""
    p = np.asarray(p, float)
    rows, cols = p.shape[:2]
    faces = grid(rows, cols, closed)
    verts = p.reshape(-1, 3)
    if caps[0]:
        faces.append(tuple(range(cols))[::-1])
    if caps[1]:
        faces.append(tuple(range((rows - 1) * cols, rows * cols)))
    coords = None
    if uv:
        u, v = np.meshgrid(np.linspace(0, 1, cols), np.linspace(0, 1, rows))
        coords = np.stack([u, v], -1).reshape(-1, 2)
    return make(name, verts, faces, mat, uv=coords, **k)


def join(name, pieces, mat, **k):
    """Many (verts, faces) as one object."""
    v, f, n = [], [], 0
    for a, b in pieces:
        a = np.asarray(a, float).reshape(-1, 3)
        v.append(a)
        f += [tuple(i + n for i in x) for x in b]
        n += len(a)
    return make(name, np.vstack(v), f, mat, **k)


def frames(path, up=None):
    """Tangent, side and normal along a way: carried along it, or with the normal kept near `up` (one vector or one a point)."""
    path = np.asarray(path, float)
    t = unit(np.gradient(path, axis=0))
    if up is not None:
        up = np.broadcast_to(np.asarray(up, float), path.shape)
        n = unit(up - t * np.sum(up * t, -1, keepdims=True))
        return t, np.cross(t, n), n
    a = arr(0, 0, 1) if abs(t[0][2]) < 0.9 else arr(0, 1, 0)
    n = [unit(a - t[0] * np.dot(a, t[0]))]
    for i in range(1, len(path)):
        q = n[-1] - t[i] * np.dot(n[-1], t[i])
        n.append(unit(q))
    n = np.array(n)
    return t, np.cross(t, n), n


def ringed(path, side, normal, rs, rn, seg=12, power=2.0, caps=True):
    """A tube's verts and faces: rs, rn its half sizes along side and normal at each point."""
    path = np.asarray(path, float)
    n = len(path)
    rs = np.broadcast_to(np.asarray(rs, float), (n,))[:, None, None]
    rn = np.broadcast_to(np.asarray(rn, float), (n,))[:, None, None]
    a = np.linspace(0, 2 * np.pi, seg, endpoint=False)
    c, s = spow(np.cos(a), 2 / power)[None, :, None], spow(np.sin(a), 2 / power)[None, :, None]
    p = path[:, None, :] + side[:, None, :] * c * rs + normal[:, None, :] * s * rn
    f = [x[::-1] for x in grid(n, seg, True)]
    if caps:
        f.append(tuple(range(seg)))
        f.append(tuple(range((n - 1) * seg, n * seg))[::-1])
    return p.reshape(-1, 3), f


def tube_piece(points, r, n=None, seg=10, up=None, rn=None, power=2.0, closed=False):
    p = np.asarray(points, float)
    if closed:
        m = len(p)
        t = unit(np.roll(p, -1, 0) - np.roll(p, 1, 0))
        u = np.broadcast_to(np.asarray(up, float), p.shape)
        nn = unit(u - t * np.sum(u * t, -1, keepdims=True))
        v, _ = ringed(p, np.cross(t, nn), nn, r, r if rn is None else rn, seg, power, False)
        return v, [x[::-1] for x in _wrap(m, seg)]
    if n:
        p = catmull(p, n)
    t, s, nn = frames(p, up)
    return ringed(p, s, nn, r, r if rn is None else rn, seg, power)


def _wrap(rows, seg):
    f = []
    for r in range(rows):
        q = (r + 1) % rows
        for c in range(seg):
            d = (c + 1) % seg
            f.append((r * seg + c, r * seg + d, q * seg + d, q * seg + c))
    return f


def ball_piece(center, r, seg=14, squash=(1, 1, 1), axes=None):
    rows = seg // 2 + 1
    a = np.linspace(0, 2 * np.pi, seg, endpoint=False)
    b = np.linspace(0, np.pi, rows)
    p = np.stack([np.outer(np.sin(b), np.cos(a)), np.outer(np.sin(b), np.sin(a)), np.outer(np.cos(b), np.ones(seg))], -1) * r * np.asarray(squash)
    if axes is not None:
        p = p @ np.asarray(axes)
    return (p + np.asarray(center)).reshape(-1, 3), [x[::-1] for x in grid(rows, seg, True)]


class Loft:
    """A standing form. Rows: z, middle x, middle y, half width, front depth, back depth, squareness."""

    def __init__(self, rows, more=None):
        r = np.array(sorted(rows), float)
        self.z, self.v = r[:, 0], r[:, 1:]
        self.more = more  # (z, a, x, y) -> x, y: whatever else shapes it

    def at(self, z, a, off=0.0):
        """Points at heights z and angles a (0 = front, + toward her left), stood off by `off`."""
        z, a, off = np.broadcast_arrays(np.asarray(z, float), np.asarray(a, float), np.asarray(off, float))
        v = pchip(self.z, self.v, z.ravel()).reshape(z.shape + (6,))
        s, c = np.sin(a), np.cos(a)
        e = 2 / v[..., 5]
        rx, ry = v[..., 2] + off, np.where(c > 0, v[..., 3], v[..., 4]) + off
        x, y = v[..., 0] + rx * spow(s, e), v[..., 1] - ry * spow(c, e)
        if self.more:
            x, y = self.more(z, a, x, y)
        return np.stack([x, y, z], -1)

    def out(self, z, a):
        d = 1e-3
        u = self.at(z, np.asarray(a) + d) - self.at(z, np.asarray(a) - d)
        w = self.at(np.asarray(z) + d, a) - self.at(np.asarray(z) - d, a)
        return unit(np.cross(u, w))

    def skin(self, z0, z1, rows, seg, off=0.0, a0=None, a1=None):
        z = np.linspace(z0, z1, rows)
        if a0 is None:
            a = np.linspace(-np.pi, np.pi, seg, endpoint=False)
        else:
            a = np.linspace(a0, a1, seg)
        zz, aa = np.meshgrid(z, a, indexing='ij')
        return self.at(zz, aa, off)


class Limb:
    """A form along a way: points with half sizes (side, front) at each, `up` its front."""

    def __init__(self, points, radii, up, n=120):
        full = catmull(np.hstack([np.asarray(points, float), np.asarray(radii, float).reshape(len(points), -1)]), n)
        self.p, self.r = full[:, :3], full[:, 3:]
        if self.r.shape[1] == 1:
            self.r = np.repeat(self.r, 2, 1)
        self.t, self.s, self.n = frames(self.p, up)
        self.u = np.linspace(0, 1, n)

    def _at(self, table, s):
        s = np.asarray(s, float)
        return np.stack([np.interp(s, self.u, table[:, i]) for i in range(table.shape[1])], -1)

    def at(self, s, a, off=0.0):
        """s along it (0..1), a round it (0 = its front, + toward its side)."""
        s, a, off = np.broadcast_arrays(np.asarray(s, float), np.asarray(a, float), np.asarray(off, float))
        r = self._at(self.r, s)
        return (self._at(self.p, s) + unit(self._at(self.n, s)) * (np.cos(a) * (r[..., 1] + off))[..., None]
                + unit(self._at(self.s, s)) * (np.sin(a) * (r[..., 0] + off))[..., None])

    def out(self, s, a):
        return unit(unit(self._at(self.n, s)) * np.cos(np.asarray(a))[..., None] + unit(self._at(self.s, s)) * np.sin(np.asarray(a))[..., None])

    def skin(self, s0, s1, rows, seg, off=0.0):
        a = np.linspace(0, 2 * np.pi, seg, endpoint=False)
        ss, aa = np.meshgrid(np.linspace(s0, s1, rows), a, indexing='ij')
        if callable(off):
            off = off(ss, aa)
        return self.at(ss, aa, off)


def band(name, form, where, width, mat, thick=0.003, off=0.001, a0=None, a1=None, seg=72, tilt=None, puff=0.0, **k):
    """A strap round a form at height (or place along) `where`, `width` tall, with rounded edges."""
    a = np.linspace(-np.pi, np.pi, seg, endpoint=False) if a0 is None else np.linspace(a0, a1, seg)
    prof = [(-.5, 0), (-.5, .6), (-.42, 1), (0, 1 + puff), (.42, 1), (.5, .6), (.5, 0)]
    rows = []
    for h, o in prof:
        w = where + h * width + (tilt(a) if tilt else 0)
        rows.append(form.at(w, a, off + o * thick))
    p = np.array(rows)
    return sheet(name, p, mat, closed=a0 is None, flip=None, **k)


# ---------------------------------------------------------------- materials

LIGHT = 'Luz da Mit'
OUTLINES = {}


def lin(h):
    h = h.lstrip('#')
    c = [int(h[i:i + 2], 16) / 255 for i in (0, 2, 4)]
    return tuple(x / 12.92 if x <= 0.04045 else ((x + 0.055) / 1.055) ** 2.4 for x in c) + (1.0,)


class Nodes:
    """Shader nodes, written like sums."""

    def __init__(self, tree):
        self.t = tree

    def new(self, kind, **k):
        n = self.t.nodes.new(kind)
        for a, b in k.items():
            setattr(n, a, b)
        return n

    def plug(self, value, socket):
        if hasattr(value, 'node'):
            self.t.links.new(value, socket)
        elif value is not None:
            socket.default_value = value

    def math(self, op, a, b=None, c=None, clamp=False):
        n = self.new('ShaderNodeMath', operation=op, use_clamp=clamp)
        for i, v in enumerate((a, b, c)):
            self.plug(v, n.inputs[i])
        return n.outputs[0]

    def vec(self, op, a, b=None, out=0):
        n = self.new('ShaderNodeVectorMath', operation=op)
        self.plug(a, n.inputs[0])
        self.plug(b, n.inputs[1])
        return n.outputs[out]

    def step(self, x, a, b):
        n = self.new('ShaderNodeMapRange', interpolation_type='SMOOTHSTEP')
        self.plug(x, n.inputs[0])
        self.plug(a, n.inputs[1])
        self.plug(b, n.inputs[2])
        return n.outputs[0]

    def mix(self, f, a, b, blend='MIX'):
        n = self.new('ShaderNodeMix', data_type='RGBA', blend_type=blend)
        ins = [s for s in n.inputs if s.enabled]
        self.plug(f, ins[0])
        self.plug(a, ins[1])
        self.plug(b, ins[2])
        return [s for s in n.outputs if s.enabled][0]


def light_group():
    """The way to the light (from the empty LIGHT, wherever it is moved), as a node group."""
    g = bpy.data.node_groups.get('Mit luz')
    if g:
        return g
    g = bpy.data.node_groups.new('Mit luz', 'ShaderNodeTree')
    g.interface.new_socket('Vector', in_out='OUTPUT', socket_type='NodeSocketVector')
    n = Nodes(g)
    xyz = n.new('ShaderNodeCombineXYZ')
    lamp = bpy.data.objects[LIGHT]
    for i, ax in enumerate('XYZ'):
        d = xyz.inputs[i].driver_add('default_value').driver
        d.type = 'SUM'
        v = d.variables.new()
        v.type = 'TRANSFORMS'
        v.targets[0].id = lamp
        v.targets[0].transform_type = 'LOC_' + ax
        v.targets[0].transform_space = 'WORLD_SPACE'
    mid = n.vec('SUBTRACT', xyz.outputs[0], (0, 0, 1.2))
    out = n.new('NodeGroupOutput')
    g.links.new(n.vec('NORMALIZE', mid), out.inputs[0])
    return g


def toon(name, lit, shade, deep=None, edge=0.5, soft=0.02, spec=0.0, spec_size=0.9, spec_color='#FFFFFF', rim=0.25, metal=False,
         image=None, alpha=False, ao=0.75, strands=None, tip=None, line=None, glow=0.0, pattern=None, matt=False):
    """An anime material: a lit and a shaded colour with a clean edge, deep creases (from the painted "ao"), gleam and rim."""
    m = bpy.data.materials.new('Mit ' + name)
    m.use_nodes = True
    t = m.node_tree
    t.nodes.clear()
    n = Nodes(t)
    out = n.new('ShaderNodeOutputMaterial')
    geo = n.new('ShaderNodeNewGeometry')
    nor, view = geo.outputs['Normal'], geo.outputs['Incoming']
    lg = n.new('ShaderNodeGroup')
    lg.node_tree = light_group()
    sun = lg.outputs[0]
    half = n.math('MULTIPLY_ADD', n.vec('DOT_PRODUCT', nor, sun, 1), 0.5, 0.5)
    occ = n.new('ShaderNodeAttribute', attribute_name='ao').outputs['Fac']
    f = n.math('ADD', half, n.math('MULTIPLY', n.math('SUBTRACT', occ, 1.0), ao))
    a, b = lin(lit), lin(shade)
    c = lin(deep) if deep else tuple(x * y for x, y in zip(b, lin('#C9C4E0')))
    uv = n.new('ShaderNodeUVMap').outputs[0]
    if strands:
        # hair: fine strands along each lock
        sep = n.new('ShaderNodeSeparateXYZ')
        n.plug(uv, sep.inputs[0])
        com = n.new('ShaderNodeCombineXYZ')
        n.plug(n.math('MULTIPLY', sep.outputs[0], strands), com.inputs[0])
        n.plug(n.math('MULTIPLY', sep.outputs[1], 0.7), com.inputs[1])
        info = n.new('ShaderNodeAttribute', attribute_name='lock')
        n.plug(n.math('MULTIPLY', info.outputs['Fac'], 57.0), com.inputs[2])
        noise = n.new('ShaderNodeTexNoise', noise_dimensions='3D')
        n.plug(com.outputs[0], noise.inputs['Vector'])
        noise.inputs['Scale'].default_value = 1.0
        noise.inputs['Detail'].default_value = 1.0
        f = n.math('ADD', f, n.math('MULTIPLY', n.math('SUBTRACT', noise.outputs[0], 0.5), 0.30))
        along = n.new('ShaderNodeAttribute', attribute_name='along').outputs['Fac']
        if tip:
            w = n.step(along, 0.45, 1.0)
            a = n.mix(w, a, lin(tip[0]))
            b = n.mix(w, b, lin(tip[1]))
            c = n.mix(w, c, lin(tip[2]))
    picture = None
    if image:
        picture = n.new('ShaderNodeTexImage', image=image, extension='CLIP' if not alpha else 'REPEAT', interpolation='Cubic')
        n.plug(uv, picture.inputs[0])
        a = n.mix(1.0, a, picture.outputs[0], 'MULTIPLY')
        b = n.mix(1.0, b, picture.outputs[0], 'MULTIPLY')
        c = n.mix(1.0, c, picture.outputs[0], 'MULTIPLY')
    day = n.step(f, edge - soft, edge + soft)
    dark = n.step(f, edge - 0.30 - soft * 2, edge - 0.30 + soft * 2)
    col = n.mix(day, n.mix(dark, c, b), a)
    if metal:
        # a metal: bands of a make-believe room, by where the surface looks
        refl = n.vec('REFLECT', n.vec('SCALE', view, None), nor)
        t.nodes[-1]
        s = n.new('ShaderNodeSeparateXYZ')
        n.plug(refl, s.inputs[0])
        up = n.math('ADD', s.outputs[2], n.math('MULTIPLY', s.outputs[0], 0.35))
        band_ = n.math('MULTIPLY', n.step(up, 0.05, 0.12), n.math('SUBTRACT', 1.0, n.step(up, 0.42, 0.50)))
        col = n.mix(n.math('MULTIPLY', band_, 0.55), col, lin(spec_color))
        low = n.math('SUBTRACT', 1.0, n.step(up, -0.62, -0.50))
        col = n.mix(n.math('MULTIPLY', low, 0.45), col, b)
    if spec > 0:
        h = n.vec('NORMALIZE', n.vec('ADD', sun, view))
        g = n.step(n.vec('DOT_PRODUCT', nor, h, 1), spec_size, spec_size + 0.015)
        col = n.mix(n.math('MULTIPLY', n.math('MULTIPLY', g, n.math('ADD', n.math('MULTIPLY', day, 0.7), 0.3)), spec), col, lin(spec_color))
    if rim > 0:
        face = n.math('SUBTRACT', 1.0, n.math('ABSOLUTE', n.vec('DOT_PRODUCT', nor, view, 1)))
        r = n.math('MULTIPLY', n.step(face, 0.70, 0.78), n.math('MULTIPLY', n.step(half, 0.40, 0.60), rim))
        col = n.mix(r, col, (1, 1, 1, 1), 'SCREEN')
    em = n.new('ShaderNodeEmission')
    n.plug(col, em.inputs[0])
    em.inputs[1].default_value = 1.0 + glow
    last = em.outputs[0]
    if alpha:
        clear = n.new('ShaderNodeBsdfTransparent')
        mx = n.new('ShaderNodeMixShader')
        n.plug(picture.outputs[1], mx.inputs[0])
        n.plug(clear.outputs[0], mx.inputs[1])
        n.plug(last, mx.inputs[2])
        last = mx.outputs[0]
    n.plug(last, out.inputs[0])
    m.diffuse_color = lin(lit)
    m['line'] = line or ''
    return m


def glow(name, color, core=None, strength=1.0):
    m = bpy.data.materials.new('Mit ' + name)
    m.use_nodes = True
    t = m.node_tree
    t.nodes.clear()
    n = Nodes(t)
    geo = n.new('ShaderNodeNewGeometry')
    f = n.vec('DOT_PRODUCT', geo.outputs['Normal'], geo.outputs['Incoming'], 1)
    em = n.new('ShaderNodeEmission')
    n.plug(n.mix(n.step(f, 0.45, 0.62), lin(color), lin(core or color)), em.inputs[0])
    em.inputs[1].default_value = strength
    n.plug(em.outputs[0], n.new('ShaderNodeOutputMaterial').inputs[0])
    m.diffuse_color = lin(color)
    m['line'] = ''
    return m


def line_material(color):
    """The drawn line: the inside of a shell a little bigger than the part."""
    if color in OUTLINES:
        return OUTLINES[color]
    m = bpy.data.materials.new('Mit contorno ' + color)
    m.use_nodes = True
    m.use_backface_culling = True
    t = m.node_tree
    t.nodes.clear()
    n = Nodes(t)
    em = n.new('ShaderNodeEmission')
    em.inputs[0].default_value = lin(color)
    geo = n.new('ShaderNodeNewGeometry')
    mx = n.new('ShaderNodeMixShader')
    n.plug(geo.outputs['Backfacing'], mx.inputs[0])
    n.plug(em.outputs[0], mx.inputs[1])
    n.plug(n.new('ShaderNodeBsdfTransparent').outputs[0], mx.inputs[2])
    n.plug(mx.outputs[0], n.new('ShaderNodeOutputMaterial').inputs[0])
    OUTLINES[color] = m
    return m


def outline_all():
    for ob, _, width in PARTS:
        mat = ob.data.materials[0]
        color = mat.get('line')
        if not color or width <= 0:
            continue
        ob.data.materials.append(line_material(color))
        s = ob.modifiers.new('Contorno', 'SOLIDIFY')
        s.thickness = width
        s.offset = 1.0
        s.use_flip_normals = True
        s.use_rim = False
        s.use_quality_normals = True
        s.material_offset = 1
        s.show_in_editmode = False


# ---------------------------------------------------------------- her proportions

RISE = .118  # 1.90.2: how much higher the hips stand than the clothes were first cut for
SMALL = .955  # and how much smaller the head


def tall(z):
    """1.90.2: the legs drawn out (all of it between ankle and hip), what is above only lifted: some seven and a half heads tall."""
    return pchip([-1, .10, .40, .70, .86, 3], [-1, .10, .40 + RISE * .40, .70 + RISE * .82, .86 + RISE, 3 + RISE], np.asarray(z, float).ravel()).reshape(np.shape(z))


def grown(p, name=''):
    """Where a point of the first cut goes on the taller body; the key and the stars are only lifted, whole."""
    p = np.array(p, dtype=float)
    if name.startswith(('Chave', 'chave', 'Estrelas', 'estrelas')) and not name.startswith('Chaves'):
        p[..., 2] += RISE * .8
        return p
    if name.startswith(('Rosto', 'Orelha', 'Cabelo', 'Aureola', 'cabelo', 'aureola')):
        c = arr(0, .006, 1.462)
        p = c + (p - c) * SMALL
    p[..., 2] = tall(p[..., 2])
    return p


def grow_all():
    for ob, _, _ in PARTS:
        me = ob.data
        co = np.empty(len(me.vertices) * 3)
        me.vertices.foreach_get('co', co)
        me.vertices.foreach_set('co', grown(co.reshape(-1, 3), ob.name).ravel().astype(np.float32))
        me.update()


# ---------------------------------------------------------------- creases

def paint_creases(light, reach=0.10, rays=28):
    """The "ao" of every vertex: how much of the air above it, the light's side counting more, is free. The shading leans on it."""
    solid = [ob for ob, _, _ in PARTS if not ob.get('ghost')]
    verts, faces, n = [], [], 0
    for ob in solid:
        me = ob.data
        co = np.empty(len(me.vertices) * 3)
        me.vertices.foreach_get('co', co)
        verts += [tuple(v) for v in co.reshape(-1, 3)]
        faces += [tuple(i + n for i in p.vertices) for p in me.polygons]
        n += len(me.vertices)
    tree = BVHTree.FromPolygons(verts, faces)
    rng = np.random.default_rng(3)
    d = unit(rng.normal(size=(rays, 3)))
    sun = unit(np.asarray(light) - arr(0, 0, 1.2))
    for ob, _, _ in PARTS:
        me = ob.data
        out = np.ones(len(me.vertices))
        if rays and not ob.get('ghost'):
            for i, v in enumerate(me.vertices):
                no = np.array(v.normal)
                w = d * np.sign(d @ no)[:, None]
                w = unit(w + no * 0.35 + sun * 0.45)
                w = w[(w @ no) > 0.08]
                at = v.co + v.normal * 0.0025
                free = 0.0
                for r in w:
                    hit = tree.ray_cast(at, Vector(r), reach)[3]
                    free += 1.0 if hit is None else 0.55 * (hit / reach) ** 1.5
                out[i] = free / max(len(w), 1)
        # smoothed over the surface, so that the edge of a shadow is a clean line
        e = np.empty(len(me.edges) * 2, dtype=np.int64)
        me.edges.foreach_get('vertices', e)
        e = e.reshape(-1, 2)
        for _ in range(int(ob.get('soft', 2))):
            s, c = out.copy(), np.ones(len(out))
            np.add.at(s, e[:, 0], out[e[:, 1]])
            np.add.at(s, e[:, 1], out[e[:, 0]])
            np.add.at(c, e.ravel(), 1)
            out = s / c
        layer = me.attributes.get('ao') or me.attributes.new('ao', 'FLOAT', 'POINT')
        layer.data.foreach_set('value', out.astype(np.float32))
