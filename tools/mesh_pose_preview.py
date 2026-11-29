"""Preview a Blockbench mesh (assets/otherside/mesh/<name>.json) in a pose, without starting the game (1.69.0).

Same bone math as client/model/BlockbenchMesh: parent * T(pivot) * Rz * Ry * Rx * T(-pivot) (the vector is turned about X
first), y up, the face looking to -Z. Draws flat-shaded quads coloured from the texture (painter's order) with PIL.

    python tools/mesh_pose_preview.py out.png            # rest pose, front/side/back
Used as a module: render(pose_dict, path) where pose_dict maps bone name -> (rx, ry, rz) radians.
"""
import json
import math
import sys

from PIL import Image, ImageDraw

ROOT = 'src/main/resources/assets/otherside/'


def load(name='mit'):
    d = json.load(open(ROOT + 'mesh/' + name + '.json', encoding='utf-8'))
    tex = Image.open(ROOT + 'textures/entity/' + name + '.png').convert('RGBA')
    return d['bones'], tex


def mat_mul(a, b):
    return [[sum(a[i][k] * b[k][j] for k in range(4)) for j in range(4)] for i in range(4)]


def T(x, y, z):
    return [[1, 0, 0, x], [0, 1, 0, y], [0, 0, 1, z], [0, 0, 0, 1]]


def Rx(t):
    c, s = math.cos(t), math.sin(t)
    return [[1, 0, 0, 0], [0, c, -s, 0], [0, s, c, 0], [0, 0, 0, 1]]


def Ry(t):
    c, s = math.cos(t), math.sin(t)
    return [[c, 0, s, 0], [0, 1, 0, 0], [-s, 0, c, 0], [0, 0, 0, 1]]


def Rz(t):
    c, s = math.cos(t), math.sin(t)
    return [[c, -s, 0, 0], [s, c, 0, 0], [0, 0, 1, 0], [0, 0, 0, 1]]


def matrices(bones, rot, move):
    out = []
    for i, b in enumerate(bones):
        m = out[b['parent']] if b['parent'] >= 0 else T(0, 0, 0)
        mv = move.get(b['name'], (0, 0, 0))
        m = mat_mul(m, T(*mv))
        r = rot.get(b['name'])
        if r:
            px, py, pz = b['pivot']
            m = mat_mul(m, T(px, py, pz))
            m = mat_mul(m, Rz(r[2]))
            m = mat_mul(m, Ry(r[1]))
            m = mat_mul(m, Rx(r[0]))
            m = mat_mul(m, T(-px, -py, -pz))
        out.append(m)
    return out


def apply(m, p):
    return [m[i][0] * p[0] + m[i][1] * p[1] + m[i][2] * p[2] + m[i][3] for i in range(3)]


def render(rot, path, move=None, views=(0, 90, 180, 35), size=360, name='mit'):
    bones, tex = load(name)
    mats = matrices(bones, rot, move or {})
    tw, th = tex.size
    polys = []
    for i, b in enumerate(bones):
        for q in b['quads']:
            pts = [apply(mats[i], q[k * 5:k * 5 + 3]) for k in range(4)]
            u = sum(q[k * 5 + 3] for k in range(4)) / 4
            v = sum(q[k * 5 + 4] for k in range(4)) / 4
            col = tex.getpixel((min(tw - 1, int(u * tw)), min(th - 1, int(v * th))))
            if col[3] < 30:
                continue
            polys.append((pts, col))
    img = Image.new('RGB', (size * len(views), size), (40, 44, 60))
    dr = ImageDraw.Draw(img)
    scale = size / 60.0
    light = (0.4, 0.8, -0.45)
    for vi, yaw in enumerate(views):
        a = math.radians(yaw)
        ca, sa = math.cos(a), math.sin(a)
        items = []
        for pts, col in polys:
            # turn the model by yaw about Y; the camera looks along +Z (sees the face at yaw 0, which looks to -Z)
            vp = [(p[0] * ca + p[2] * sa, p[1], -p[0] * sa + p[2] * ca) for p in pts]
            e1 = [vp[2][k] - vp[0][k] for k in range(3)]
            e2 = [vp[3][k] - vp[1][k] for k in range(3)]
            if sum(x * x for x in e2) < 1e-8:
                e2 = [vp[1][k] - vp[0][k] for k in range(3)]
            n = [e1[1] * e2[2] - e1[2] * e2[1], e1[2] * e2[0] - e1[0] * e2[2], e1[0] * e2[1] - e1[1] * e2[0]]
            ln = math.sqrt(sum(x * x for x in n)) or 1
            sh = 0.55 + 0.45 * abs(sum(n[k] / ln * light[k] for k in range(3)))
            depth = sum(p[2] for p in vp) / 4
            items.append((depth, vp, tuple(int(c * sh) for c in col[:3])))
        items.sort(key=lambda t: -t[0])
        ox = vi * size + size / 2
        for _, vp, c in items:
            # screen x: the camera at -Z looking to +Z sees model -x on its right
            dr.polygon([(ox - p[0] * scale, size - 8 - p[1] * scale * 1.0 + 0) for p in vp], fill=c)
    img.save(path)


if __name__ == '__main__':
    render({}, sys.argv[1] if len(sys.argv) > 1 else 'mesh_preview.png')
