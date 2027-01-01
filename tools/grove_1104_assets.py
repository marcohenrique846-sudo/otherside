"""1.104.0: the banana plant of flora/BananaPlant.java, drawn and modelled again: a stem of overlapping sheaths that narrows upward, crowns of
long arching leaves torn along their veins, bunches in tiers over their purple bud, and young plants with leaves of their own. It and the
pineapple grow in jungles only. (1.101.0 made the first ones: tools/flora_1101_assets.py; do not run its banana parts again.)

The models are small meshes (.obj) of flat quads; BananaPlant knows the parts of the stem by the names used here.

    python tools/grove_1104_assets.py            (from the root of the repository)
"""
import json
import math
import os
import random

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = os.path.join(ROOT, 'src', 'main', 'resources')
A = os.path.join(RES, 'assets', 'otherside')
D = os.path.join(RES, 'data', 'otherside')


def write(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8', newline='\n') as f:
        f.write(data if isinstance(data, str) else json.dumps(data, indent=2, ensure_ascii=False) + '\n')


def rgb(h):
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4)) + (255,)


# ----------------------------------------------------------------------------------------------------------------- textures

LEAF = [rgb(c) for c in ('123c30', '1d5733', '2c7635', '459739', '6cb944', '9fd75c', 'd8ee9c')]      # the deep tones lean to blue, the light to yellow
YOUNG = [rgb(c) for c in ('1f5c30', '2f7d34', '4a9f3a', '71bf45', '9ad957', 'c6eb80', 'eaf7b8')]
DRY = [rgb(c) for c in ('36221c', '573620', '7d5429', 'a67a3c', 'c9a25a', 'e2c888')]
STEM = [rgb(c) for c in ('33392a', '4f5f2c', '6f8735', '93ac44', 'b7cb5c', 'dbe38c')]


def leaf_rows():
    """Four leaves of 48x16 texels, one over another, foot at the left: two grown and torn, one young and whole, one dead."""
    img = Image.new('RGBA', (64, 64))
    # where the wind tore it, counted in veins from the foot: (vein, how deep, how wide at the edge), over and under the rib
    torn = [
        ({2: (3, 1), 4: (6, 2), 5: (3, 1), 7: (5, 1), 9: (6, 3)}, {3: (5, 2), 4: (2, 1), 6: (6, 1), 8: (4, 2)}),
        ({1: (2, 1), 3: (6, 2), 6: (6, 3), 8: (3, 1), 9: (5, 1)}, {2: (6, 1), 5: (6, 3), 7: (4, 1), 9: (4, 2)}),
        ({6: (3, 1)}, {8: (3, 1)}),
        ({2: (4, 1), 4: (4, 2), 6: (5, 1), 8: (4, 2)}, {3: (4, 2), 5: (5, 1), 7: (4, 1), 9: (4, 1)})]
    wide = [7.6, 7.6, 6.2, 5.0]
    for row in range(4):
        ramp = [LEAF, LEAF, YOUNG, DRY][row]
        top = len(ramp) - 1
        for x in range(48):
            t = (x - 7) / 40
            if t < 0:
                half = 0.0
            else:
                half = wide[row] * min(1.0, (t / 0.20) ** 0.55) * (1.0 if t < 0.62 else max(0.0, 1 - ((t - 0.62) / 0.40) ** 2.0) ** 0.6)
            for s in (0, 1):
                y0 = row * 16 + (7 if s == 0 else 8)
                up = -1 if s == 0 else 1
                # the rib: two texels, lit above, in its own shade below
                img.putpixel((x, y0), ramp[top if s == 0 else top - 1] if x < 44 else ramp[top - 2])
                for i in range(1, 8):
                    if i > half:
                        break
                    along = x - 7 - i * 0.55                       # the veins lean to the tip
                    vein, at = divmod(along, 4)
                    cut = torn[row][s].get(int(vein))
                    if cut and i > half - cut[0] and at < min(4, (cut[1] * (i - half + cut[0]) / cut[0]) + 0.35):
                        continue
                    strip = [0, 1, 0, 0, 1][int(vein) % 5]
                    tone = top - 3 + strip - (1 if s else 0)
                    if at < 1:
                        tone -= 1                                  # the furrow of the vein
                    elif at >= 2 and at < 3 and i < half - 2 and strip:
                        tone += 1
                    if i == 1:
                        tone = top - 4 if s else top - 3           # beside the rib
                    if i > half - 1.0:
                        tone -= 1
                    c = ramp[max(0, min(top - 1, tone))]
                    if row < 2 and cut and i > half - 1.2:
                        c = DRY[3]                                 # a dry rim where it is torn
                    img.putpixel((x, y0 + up * i), c)
        for x in range(9):                                         # the stalk, a channel
            for y, c in ((6, top - 3), (7, top - 1), (8, top - 2), (9, max(0, top - 5))):
                if y in (7, 8) or x < 5:
                    img.putpixel((x, row * 16 + y), ramp[c])
    return img


def stem_sheet():
    """32 texels round by 16 high for each part: foot, middle, upper, top (the middle one goes on over itself). Seams of the sheaths run up at the
    same texels at the ends of every part; within it they wander, and the lip of a sheath crosses from one seam to the next, dry and brown."""
    img = Image.new('RGBA', (32, 64))
    wander = [0, 0, 0, 1, 1, 1, 1, 1, 0, 0, 0, -1, -1, -1, 0, 0]
    seams = (2, 10, 18, 26)
    # the lips: which sheath, where it starts and ends (texels from the top)
    lips = [[(0, 2, 9), (1, 8, 3), (2, 5, 12), (3, 11, 6)], [(0, 4, 11), (2, 10, 3)], [(1, 3, 10), (3, 12, 6)], [(0, 9, 3), (2, 4, 10)]]
    blots = [[(5, 11, 3, 3), (13, 12, 2, 3), (21, 2, 3, 2), (29, 1, 2, 3)], [(13, 5, 2, 4), (21, 12, 3, 2), (29, 6, 2, 3)], [(4, 11, 2, 3), (22, 6, 2, 2)], [(14, 11, 2, 2)]]
    for part in range(4):
        for y in range(16):
            for x in range(32):
                n = max(range(4), key=lambda k: (x - seams[k] - wander[(y + k * 5) % 16]) % 32 * -1)
                u = (x - seams[n] - wander[(y + n * 5) % 16]) % 32
                u = min(7, u)
                tone = [1, 3, 4, 4, 3, 3, 2, 2][u]
                if part == 0 and u not in (2, 3):
                    tone -= 1
                if part == 3 and y < 8 and u in (2, 3):
                    tone += 1
                c = STEM[max(0, min(5, tone))]
                lip = next((l for l in lips[part] if l[0] == n), None)
                if lip:
                    edge = lip[1] + (lip[2] - lip[1]) * u / 7
                    if edge - 1 <= y < edge:
                        c = DRY[4 if u in (2, 3) else 3]           # the dry lip, lit from above
                    elif edge <= y < edge + 1:
                        c = DRY[2 if part else 1]
                    elif edge - 2 <= y < edge - 1:
                        c = STEM[0]                                # what is under it, in shade
                    elif part == 0 and edge + 1 <= y < edge + 4 and u in (1, 2, 4, 6):
                        c = DRY[2 if u != 2 else 3]
                for bx, by, bw, bh in blots[part]:
                    if bx <= x < bx + bw and by <= y < by + bh and not (x == bx + bw - 1 and y == by):
                        c = DRY[1 if (x == bx + bw - 1 or y == by + bh - 1) else 2]
                img.putpixel((x, part * 16 + y), c)
    return img


def cut_end():
    """A stem cut across: the sheaths one inside another."""
    img = Image.new('RGBA', (16, 16))
    for y in range(16):
        for x in range(16):
            r = math.hypot(x - 7.5, y - 7.5)
            ring = int(r + (0.6 if x > y else 0))
            img.putpixel((x, y), [STEM[5], STEM[4], STEM[2], STEM[5], STEM[4], STEM[2], STEM[3], DRY[2], DRY[2], DRY[1], DRY[1]][min(10, ring)])
    return img


FRUIT = [[rgb(c) for c in r] for r in (('1f4a2c', '357034', '57973d', '8cbf52'), ('3c6a2c', '7a9a30', 'b9bd3c', 'e2d968'), ('93501a', 'd48d1c', 'f6c62c', 'ffec7a'))]
PETAL = [rgb(c) for c in ('2a0f33', '4c1a4a', '78295c', 'a9426a', 'd87a7c')]


def bunch_sheet():
    """Bananas 8 texels round by 8 long for each of three ages, the stalk, and the petals of the bud."""
    img = Image.new('RGBA', (32, 32))
    for k, r in enumerate(FRUIT):
        for y in range(8):
            for x in range(8):
                tone = [2, 3, 2, 1, 1, 0, 1, 2][x]
                if y == 7:
                    c = rgb('4a3322') if k else r[0]               # the dry tip of the flower
                elif y == 0:
                    c = FRUIT[max(0, k - 1)][1] if k else r[1]     # greener at the stalk
                else:
                    c = r[max(0, tone - (1 if y == 6 else 0))]
                    if k == 1 and y <= 2:
                        c = FRUIT[0][min(3, tone + 1)]
                img.putpixel((k * 8 + x, y), c)
    spot = [(18, 5), (22, 3)]
    for x, y in spot:
        img.putpixel((x, y), FRUIT[2][0])
    for y in range(16):                                            # the stalk: rings where hands of bananas were
        for x in range(8):
            c = STEM[[3, 4, 3, 2, 1, 1, 2, 3][x]]
            if y % 5 == 4:
                c = DRY[1 if x in (4, 5) else 2]
            img.putpixel((24 + x, y), c)
    for y in range(8):                                             # petals, closed one over another
        for x in range(16):
            u = (x + (2 if (y // 4) % 2 else 0)) % 4
            tone = [2, 3, 2, 1][u]
            if y % 4 == 3:
                tone = 1 if u != 1 else 4
            img.putpixel((x, 8 + y), PETAL[tone])
    for y in range(8):                                             # the petal that lifts, its red inside
        for x in range(8):
            inside = (x - 3.5) ** 2 / 14 + (y - 3.0) ** 2 / 20 < 1
            if inside:
                img.putpixel((16 + x, 8 + y), [rgb('b04a4a'), rgb('d06a58'), rgb('e89a78')][min(2, max(0, 2 - abs(x - 3)))])
    return img


# ------------------------------------------------------------------------------------------------------------------- meshes

class Mesh:
    """Flat quads, in texels of a block (16 to a block, 8,0,8 in the middle of its floor)."""

    def __init__(self):
        self.parts = {}
        self.quads = []

    def quad(self, tex, points, uv, shade=1.0, normal=None):
        self.quads.append((tex, [tuple(p) for p in points], [tuple(a) for a in uv], shade, normal))

    def both(self, tex, points, uv, over=1.0, under=0.74):
        """A leaf: seen from both sides, always lit as from above, so that its underside is never black."""
        self.quad(tex, points, uv, over, (0, 1, 0))
        self.quad(tex, points[::-1], uv[::-1], under, (0, 1, 0))

    def text(self, name):
        out = [f'mtllib {name}.mtl', 'o plant']
        shades = sorted({q[3] for q in self.quads})
        out += ['vc %.3f %.3f %.3f 1.0' % (s, s, s) for s in shades]
        v = t = n = 0
        last = None
        for tex, points, uv, shade, normal in self.quads:
            if tex != last:
                out.append('usemtl ' + tex)
                last = tex
            if normal is None:
                a, b, c = points[0], points[1], points[2]
                if math.dist(a, b) < 1e-4:
                    b = points[3]
                    b, c = c, b
                e, f = [b[i] - a[i] for i in range(3)], [c[i] - a[i] for i in range(3)]
                normal = (e[1] * f[2] - e[2] * f[1], e[2] * f[0] - e[0] * f[2], e[0] * f[1] - e[1] * f[0])
                size = math.sqrt(sum(k * k for k in normal)) or 1.0
                normal = tuple(k / size for k in normal)
            out += ['v %.4f %.4f %.4f' % tuple(k / 16 for k in p) for p in points]
            out += ['vt %.5f %.5f' % a for a in uv]
            out.append('vn %.3f %.3f %.3f' % tuple(normal))
            out.append('f ' + ' '.join(f'{v + i}/{t + i}/{n + 1}/{shades.index(shade) + 1}' for i in range(1, 5)))
            v += 4
            t += 4
            n += 1
        return '\n'.join(out) + '\n'

    def save(self, name, particle, **textures):
        folder = os.path.join(A, 'models', 'block')
        write(os.path.join(folder, name + '.obj'), self.text(name))
        write(os.path.join(folder, name + '.mtl'), '\n'.join(f'newmtl {t}\nmap_Kd #{t}' for t in textures) + '\n')
        write(os.path.join(folder, name + '.json'), {
            'parent': 'minecraft:block/block', 'loader': 'neoforge:obj', 'model': f'otherside:models/block/{name}.obj', 'automatic_culling': False, 'shade_quads': True,
            'flip_v': False, 'render_type': 'minecraft:cutout', 'ambientocclusion': False,
            'textures': {k: 'otherside:block/' + v for k, v in textures.items()} | {'particle': 'otherside:block/' + particle}})


def ring(m, tex, at, rings, sides, uv, turn=0.0, caps=(None, None)):
    """A round of flat sides between rings (y, radius, v): uv(side, v) gives the texture."""
    for (y0, r0, v0), (y1, r1, v1) in zip(rings, rings[1:]):
        for i in range(sides):
            a0, a1 = turn + i * math.tau / sides, turn + (i + 1) * math.tau / sides
            p = lambda a, r, y: (at[0] + math.cos(a) * r, y, at[1] + math.sin(a) * r)
            # (counter-clockwise from outside)
            m.quad(tex, [p(a0, r0, y0), p(a0, r1, y1), p(a1, r1, y1), p(a1, r0, y0)], [uv(i, v0), uv(i, v1), uv(i + 1, v1), uv(i + 1, v0)])
    for cap, (y, r, _), up in ((caps[0], rings[0], False), (caps[1], rings[-1], True)):
        if cap and sides == 8:
            p = [(at[0] + math.cos(turn + i * math.tau / 8) * r, y, at[1] + math.sin(turn + i * math.tau / 8) * r) for i in range(8)]
            c = [((8 + (a[0] - at[0])) / 16, (8 + (a[2] - at[1])) / 16) for a in p]
            for q in ((0, 1, 2, 3), (0, 3, 4, 7), (4, 5, 6, 7)):
                q = q[::-1] if up else q
                m.quad(cap, [p[i] for i in q], [c[i] for i in q])


EIGHTH = math.pi / 8
# (how wide each part is at its foot and at its top)
GIRTH = {'foot': (5.8, 4.6), 'mid': (4.6, 4.6), 'upper': (4.6, 3.8), 'top': (3.8, 3.1)}


def stem_part(name, flaps=(), suckers=()):
    m = Mesh()
    row = list(GIRTH).index(name)
    lo, hi = GIRTH[name]
    rings = [(0, lo, 16), (16, hi, 0)] if name != 'foot' else [(0, 6.6, 16), (3, 5.6, 13), (16, hi, 0)]
    ring(m, 'stem', (8, 8), rings, 8, lambda i, v: (i / 8, (row * 16 + v) / 64), EIGHTH, ('end', 'end'))
    for turn, low, high, lean in flaps:                            # strips of dead sheath that hang loose
        a = math.radians(turn)
        out, side = (math.cos(a), math.sin(a)), (-math.sin(a), math.cos(a))
        r = lo + (hi - lo) * high / 16 + 0.15
        w = 1.6
        pts = [(8 + out[0] * rr + side[0] * s * w, y, 8 + out[1] * rr + side[1] * s * w) for rr, y, s in ((r, high, -1), (r + lean, low, -1), (r + lean, low, 1), (r, high, 1))]
        m.both('leaf', pts, [(0.42, 50 / 64), (0.62, 50 / 64), (0.62, 55 / 64), (0.42, 55 / 64)], 0.95, 0.7)
    for x, z, size, turn in suckers:
        shoot(m, (x, z), size, turn)
    return m


def leaf(m, foot, turn, length, steep, bend, row, half=7.6, seed=0, parts=5, droop=(2.0, 5.5), ease=1.25, off=0.0):
    """A leaf from foot (x, y, z): it rises at steep degrees and bends by bend over its length; its halves hang from the rib, each torn part by its own."""
    rnd = random.Random(seed)
    a = math.radians(turn)
    out, side = (math.cos(a), math.sin(a)), (-math.sin(a), math.cos(a))
    r, y = off, foot[1]
    rib = [(r, y)]
    for i in range(parts):
        ang = math.radians(steep - bend * ((i + 0.5) / parts) ** ease)
        r += math.cos(ang) * length / parts
        y += math.sin(ang) * length / parts
        rib.append((r, y))
    sway = rnd.uniform(-2.5, 2.5)                                  # (no leaf lies in one plane)
    at = lambda j: (foot[0] + out[0] * rib[j][0] + side[0] * sway * (j / parts) ** 2, rib[j][1], foot[2] + out[1] * rib[j][0] + side[1] * sway * (j / parts) ** 2)
    for i in range(parts):
        p0, p1 = at(i), at(i + 1)
        for s in (-1, 1):
            k = i / parts
            drop0 = droop[0] + (droop[1] - droop[0]) * k + rnd.uniform(-0.9, 0.9)
            drop1 = droop[0] + (droop[1] - droop[0]) * (i + 1) / parts + rnd.uniform(-0.9, 0.9)
            q = [p0, p1, (p1[0] + side[0] * half * s, p1[1] - drop1, p1[2] + side[1] * half * s), (p0[0] + side[0] * half * s, p0[1] - drop0, p0[2] + side[1] * half * s)]
            u0, u1 = i / parts * 0.75, (i + 1) / parts * 0.75
            mid, edge = (row * 16 + 8) / 64, (row * 16 + (0 if s < 0 else 16)) / 64
            uv = [(u0, mid), (u1, mid), (u1, edge), (u0, edge)]
            if s > 0:
                q, uv = q[::-1], uv[::-1]
            m.both('leaf', q, uv, 1.0 if s < 0 else 0.94, 0.76)


def furled(m, x, z, y, high, turn=0.0, lean=1.2):
    """The newest leaf, still rolled: a pale spear."""
    for k in range(2):
        a = math.radians(turn + k * 90)
        d = (math.cos(a) * 1.5, math.sin(a) * 1.5)
        pts = [(x - d[0], y, z - d[1]), (x - d[0] * 0.4 + lean, y + high, z - d[1] * 0.4), (x + d[0] * 0.4 + lean, y + high, z + d[1] * 0.4), (x + d[0], y, z + d[1])]
        m.both('leaf', pts, [(0.2, 35 / 64), (0.62, 37 / 64), (0.62, 41 / 64), (0.2, 42 / 64)], 1.0, 0.9)


def shoot(m, at, size, turn):
    """A sucker: a little stem and three or four narrow leaves."""
    x, z = at
    high = 5.0 * size
    ring(m, 'stem', (x, z), [(0, 1.7 * size, 62), (high, 0.9 * size, 50)], 4, lambda i, v: (i / 8 + 0.05, v / 64), math.pi / 4)
    for i, (t, long, steep, bend) in enumerate(((0, 13, 72, 70), (125, 11, 64, 85), (235, 12, 78, 60))):
        leaf(m, (x, high - 0.6, z), turn + t, long * size, steep, bend, 2, 3.4 * size, seed=i + int(turn), parts=3, droop=(0.5, 1.4))


CROWNS = [
    # turn, length, steep, bend, height of the foot, which leaf
    [(6, 43, 62, 128, 5, 0), (78, 39, 50, 112, 3, 1), (141, 45, 66, 138, 6, 1), (205, 38, 46, 104, 3, 0), (268, 42, 60, 122, 5, 1), (325, 36, 44, 110, 2, 0),
     (40, 31, 80, 74, 8, 2), (172, 33, 82, 86, 8, 0), (292, 29, 84, 52, 8, 2)],
    [(20, 45, 64, 132, 6, 1), (95, 37, 42, 98, 3, 0), (150, 42, 58, 126, 4, 0), (222, 44, 66, 120, 6, 1), (283, 35, 48, 118, 3, 0), (342, 39, 54, 104, 4, 1),
     (62, 32, 82, 80, 8, 0), (250, 30, 78, 60, 8, 2)],
    [(0, 38, 48, 108, 3, 0), (52, 44, 64, 136, 6, 1), (118, 41, 56, 116, 4, 0), (188, 45, 62, 122, 5, 1), (240, 34, 44, 120, 2, 0), (300, 42, 66, 140, 6, 0),
     (25, 29, 84, 58, 8, 2), (152, 33, 80, 90, 8, 1), (272, 31, 82, 70, 8, 2)]]
DEAD = [[(112, 27, 3, 1)], [(312, 25, 2, 2), (55, 21, 3, 3)], [(215, 28, 3, 4)]]


def crown(n):
    m = Mesh()
    # the neck: leaf stalks still one round another
    ring(m, 'stem', (8, 8), [(0, 3.1, 62), (5, 2.5, 57), (9, 1.6, 51)], 8, lambda i, v: (i / 8, v / 64), EIGHTH)
    for i, (turn, length, steep, bend, y, row) in enumerate(CROWNS[n]):
        leaf(m, (8, y, 8), turn, length * 1.16, steep + 6, bend, row, 9.0 if row != 2 else 7.2, seed=n * 31 + i, parts=5, droop=(1.6, 5.2), off=1.0)
    furled(m, 8.2, 7.8, 8, 21, 20 + n * 30, 1.0 + n * 0.5)
    for i, (turn, length, y, seed) in enumerate(DEAD[n]):          # dead ones, hanging along the stem
        leaf(m, (8, y, 8), turn, length, 20, 128, 3, 4.6, seed=seed, parts=4, droop=(1.0, 2.0), ease=0.55, off=2.4)
    return m


def banana(m, at, y, turn, r, size, k):
    """One banana of a hand: out from the stalk and up at its end. k: which ripeness."""
    a = math.radians(turn)
    out, side = (math.cos(a), math.sin(a)), (-math.sin(a), math.cos(a))
    w = 0.82 * size
    # along its middle: how far out, how high
    line = [(r, y), (r + 2.0 * size, y + 0.3 * size), (r + 2.9 * size, y + 2.4 * size), (r + 2.7 * size, y + 4.3 * size)]
    wide = [0.7, 1.0, 1.0, 0.45]
    thick = [(0.2, 1), (0.75, 0.75), (1, 0.1), (0.9, -0.2)]        # which way its back faces at each
    pts = []
    for (rr, yy), ww, (nx, ny) in zip(line, wide, thick):
        h = w * ww
        back, front = (rr + nx * h, yy - ny * h), (rr - nx * h, yy + ny * h)
        corner = lambda q, s: (at[0] + out[0] * q[0] + side[0] * s * h, q[1], at[1] + out[1] * q[0] + side[1] * s * h)
        pts.append([corner(back, -1), corner(back, 1), corner(front, 1), corner(front, -1)])
    vs = [0.4, 2.5, 5, 8]
    for j in range(3):
        for f, (i0, i1, u) in enumerate(((0, 1, 1), (1, 2, 3), (3, 0, 6), (2, 3, 4))):
            if f == 3 and j == 0:
                continue                                           # (nobody sees under the hand)
            u0, u1 = (k * 8 + u) / 32, (k * 8 + u + 2) / 32
            m.quad('bunch', [pts[j][i0], pts[j][i1], pts[j + 1][i1], pts[j + 1][i0]][::-1], [(u0, vs[j] / 32), (u1, vs[j] / 32), (u1, vs[j + 1] / 32), (u0, vs[j + 1] / 32)][::-1])


def bunch(age):
    """It hangs beside the stem (which is to the north), from a stalk that comes over out of the crown."""
    m = Mesh()
    k = max(0, age - 1)
    uv = lambda lo, hi: [((24 + lo) / 32, v / 32) for v in hi]
    low = {0: 5.5, 1: 2.4, 2: 1.0, 3: 0.6}[age]                    # where the hands end
    line = [(8, 21, -6.5), (8, 21.5, -1.5), (8, 19, 4.0), (8, 14, 7.2), (8, low, 8.4), (8, low - 2.5, 8.6)]
    w = [1.3, 1.25, 1.2, 1.1, 0.8, 0.6]
    for i in range(len(line) - 1):
        (_, y0, z0), (_, y1, z1) = line[i], line[i + 1]
        dy, dz = y1 - y0, z1 - z0
        size = math.hypot(dy, dz)
        ny, nz = -dz / size, dy / size                              # across it, in the plane it bends in
        sec = lambda y, z, h: [(8 - h, y + ny * h, z + nz * h), (8 + h, y + ny * h, z + nz * h), (8 + h, y - ny * h, z - nz * h), (8 - h, y - ny * h, z - nz * h)]
        a, b = sec(y0, z0, w[i]), sec(y1, z1, w[i + 1])
        v0, v1 = (i * 3) % 12, (i * 3) % 12 + 4
        for j in range(4):
            jj = (j + 1) % 4
            u0, u1 = (24 + j * 2) / 32, (26 + j * 2) / 32
            m.quad('bunch', [a[j], a[jj], b[jj], b[j]][::-1], [(u0, v0 / 32), (u1, v0 / 32), (u1, v1 / 32), (u0, v1 / 32)][::-1])
    if age:
        size, hands = {1: (0.72, 3), 2: (1.0, 4), 3: (1.08, 4)}[age]
        top = {1: 11.0, 2: 11.2, 3: 11.0}[age]
        step = {1: 2.9, 2: 3.1, 3: 3.1}[age]
        for h in range(hands):
            y = top - h * step
            z = 7.2 + (14 - y) / 14 * 1.3
            count = 8 if h < hands - 1 else 7
            s = size * (1.0 - 0.09 * h)
            for i in range(count):
                turn = i * 360 / count + h * 25 + (i * 37 % 11 - 5)
                banana(m, (8, z), y + (i * 53 % 7 - 3) * 0.08, turn, 0.55, s, k)
    else:
        for i in range(5):                                          # the first hand, no longer than a nail
            banana(m, (8, 8.0), 8.6, i * 72 + 10, 0.4, 0.42, 0)
    bud = low - 2.0
    big = 1.35 if age == 0 else 1.0
    ring(m, 'bunch', (8, 8.7), [(bud, 0.9 * big, 8), (bud - 1.6 * big, 2.1 * big, 10), (bud - 3.8 * big, 1.9 * big, 13), (bud - 6.0 * big, 0.25, 16)][::-1], 6,
         lambda i, v: (i * 16 / 6 / 32, v / 32))
    for turn in ((35,) if age else (20, 170)):                      # a petal lifting off it
        a = math.radians(turn)
        out, side = (math.cos(a), math.sin(a)), (-math.sin(a), math.cos(a))
        y, r, h = bud - 1.2 * big, 1.9 * big, 1.7 * big
        pts = [(8 + out[0] * rr + side[0] * s * h, yy, 8.7 + out[1] * rr + side[1] * s * h) for rr, yy, s in ((r - 0.5, y, -1), (r + 1.9, y + 0.4, -1), (r + 1.9, y + 0.4, 1), (r - 0.5, y, 1))]
        pts[1] = (pts[1][0], pts[1][1] + 0.5, pts[1][2])
        pts[2] = (pts[2][0], pts[2][1] + 0.5, pts[2][2])
        m.both('bunch', pts, [(16 / 32, 8 / 32), (16 / 32, 16 / 32), (24 / 32, 16 / 32), (24 / 32, 8 / 32)], 0.95, 0.8)
    return m


def young(stage, n):
    """0: a shoot just up. 1: knee high. 2: as high as one's chest; the next is a plant that bears."""
    m = Mesh()
    if stage == 0:
        ring(m, 'stem', (8, 8), [(0, 1.5, 62), (4.5, 0.8, 52)], 4, lambda i, v: (i / 8 + 0.05, v / 64), math.pi / 4)
        for i, (t, long, steep, bend) in enumerate(((10, 10, 74, 62), (200, 8.5, 62, 80))):
            leaf(m, (8, 4, 8), t, long, steep, bend, 2, 3.0, seed=i, parts=3, droop=(0.5, 1.2))
        furled(m, 8, 8, 4, 9.5, 30, 0.6)
    elif stage == 1:
        ring(m, 'stem', (8, 8), [(0, 2.3, 62), (7, 1.5, 52)], 8, lambda i, v: (i / 8, v / 64), EIGHTH)
        for i, (t, long, steep, bend) in enumerate(((15, 17, 66, 96), (105, 15, 52, 92), (190, 18, 70, 104), (285, 15, 58, 84))):
            leaf(m, (8, 6.4, 8), t + n * 40, long, steep, bend, 2, 4.6, seed=i + 7 * n, parts=4, droop=(0.8, 2.2))
        furled(m, 8, 8, 6.5, 12, 30, 0.8)
    else:
        ring(m, 'stem', (8, 8), [(0, 3.9, 46), (4, 3.2, 42), (15, 2.1, 32)], 8, lambda i, v: (i / 8, v / 64), EIGHTH)
        for i, (t, long, steep, bend, row) in enumerate(((0, 27, 66, 116, 1), (70, 24, 54, 104, 2), (135, 28, 68, 122, 0), (212, 25, 56, 100, 2), (285, 27, 64, 118, 1))):
            leaf(m, (8, 14, 8), t + n * 33, long, steep, bend, row, 6.0, seed=i + 7 * n, parts=4, droop=(1.2, 3.6))
        leaf(m, (8, 11, 8), 250 + n * 33, 15, 10, 110, 3, 3.6, seed=3, parts=3, droop=(0.8, 1.6), ease=0.6, off=1.6)
        furled(m, 8, 8, 14, 17, 40, 1.2)
    return m


STEMS = {
    'banana_stem_foot_0': ('foot', [(40, 3, 12, 1.6)], []),
    'banana_stem_foot_1': ('foot', [(200, 2, 11, 1.8), (320, 6, 14, 1.2)], [(15.2, 12.2, 1.0, 30)]),
    'banana_stem_foot_2': ('foot', [(110, 4, 13, 1.5)], [(1.0, 13.6, 1.25, 120), (14.6, 1.4, 0.8, 300)]),
    'banana_stem': ('mid', [], []),
    'banana_stem_mid_1': ('mid', [(70, 3, 11, 1.3)], []),
    'banana_stem_upper': ('upper', [(160, 5, 13, 1.2)], []),
    'banana_stem_top': ('top', [], [])}


def models():
    T = {'stem': 'banana_stem', 'end': 'banana_stem_top', 'leaf': 'banana_leaf'}
    made = {}
    for name, (part, flaps, suckers) in STEMS.items():
        made[name] = stem_part(part, flaps, suckers)
        made[name].save(name, 'banana_stem', **T)
    for n in range(3):
        made[f'banana_crown_{n}'] = crown(n)
        made[f'banana_crown_{n}'].save(f'banana_crown_{n}', 'banana_leaf_piece', stem='banana_stem', leaf='banana_leaf')
    for age in range(4):
        made[f'banana_bunch_{age}'] = bunch(age)
        made[f'banana_bunch_{age}'].save(f'banana_bunch_{age}', 'banana_bunch', bunch='banana_bunch')
    for stage in range(3):
        for n in range(1 if stage == 0 else 2):
            name = f'banana_sapling_{stage}' + (f'_{n}' if stage else '')
            made[name] = young(stage, n)
            made[name].save(name, 'banana_leaf_piece', stem='banana_stem', leaf='banana_leaf')
    for old in ('banana_crown.obj', 'banana_crown.mtl', 'banana_crown.json', 'banana_sapling.json'):
        path = os.path.join(A, 'models', 'block', old)
        if os.path.exists(path):
            os.remove(path)

    state = lambda name, variants: write(os.path.join(A, 'blockstates', name + '.json'), {'variants': variants})
    turned = lambda *names: [{'model': 'otherside:block/' + n} | ({'y': y} if y else {}) for n in names for y in (0, 90, 180, 270)]
    heavy = lambda entries, w: [e | {'weight': w} for e in entries]
    state('banana_stem', {
        'part=foot': heavy(turned('banana_stem_foot_0'), 3) + heavy(turned('banana_stem_foot_1', 'banana_stem_foot_2'), 1),
        'part=mid': turned('banana_stem', 'banana_stem_mid_1'), 'part=upper': turned('banana_stem_upper'), 'part=top': turned('banana_stem_top')})
    state('banana_crown', {'': turned('banana_crown_0', 'banana_crown_1', 'banana_crown_2')})
    state('banana_sapling', {'stage=0': turned('banana_sapling_0'), 'stage=1': turned('banana_sapling_1_0', 'banana_sapling_1_1'), 'stage=2': turned('banana_sapling_2_0', 'banana_sapling_2_1')})
    side = {'north': 0, 'east': 90, 'south': 180, 'west': 270}
    state('banana_bunch', {f'age={age},facing={s}': {'model': f'otherside:block/banana_bunch_{age}'} | ({'y': y} if y else {}) for age in range(4) for s, y in side.items()})
    write(os.path.join(A, 'models', 'item', 'banana_stem.json'), {'parent': 'otherside:block/banana_stem'})
    return made


def sapling_icon():
    """In the hand: a shoot, 16x16."""
    img = Image.new('RGBA', (16, 16))
    art = """
        .......66.......
        ......6554......
        .44...655...44..
        45543.644.45543.
        .345542544554...
        ...34543455443..
        .2..3454453.344.
        ....234443..233.
        ......342....2..
        ......342.......
        .......3........
        .......cb.......
        ......dcb.......
        ......dcba......
        .....edcba......
        .....edcbba....."""
    pal = {str(i): YOUNG[i] for i in range(7)} | {'a': STEM[1], 'b': STEM[2], 'c': STEM[3], 'd': STEM[4], 'e': DRY[2]}
    for y, row in enumerate(art.split()):
        for x, ch in enumerate(row):
            if ch != '.':
                img.putpixel((x, y), pal[ch])
    return img


def textures():
    made = {'banana_leaf': leaf_rows(), 'banana_stem': stem_sheet(), 'banana_stem_top': cut_end(), 'banana_bunch': bunch_sheet(), 'banana_sapling': sapling_icon()}
    made['banana_leaf_piece'] = made['banana_leaf'].crop((20, 0, 36, 16))              # (what flies off when it breaks)
    for name, img in made.items():
        img.save(os.path.join(A, 'textures', 'block', name + '.png'))
    return made


# --------------------------------------------------------------------------------------------------------------------- data

def data():
    """Jungles only: the thin growth on savannas, beaches and swamps is gone."""
    W = os.path.join(D, 'worldgen')
    for gone in (os.path.join(D, 'neoforge', 'biome_modifier', 'fruit_warm.json'), os.path.join(D, 'tags', 'worldgen', 'biome', 'has_some_fruit.json'),
                 os.path.join(W, 'placed_feature', 'banana_grove_rare.json'), os.path.join(W, 'placed_feature', 'pineapple_rare.json')):
        if os.path.exists(gone):
            os.remove(gone)
    write(os.path.join(D, 'neoforge', 'biome_modifier', 'fruit_jungle.json'), {
        'type': 'neoforge:add_features', 'biomes': '#otherside:has_much_fruit', 'features': ['otherside:banana_grove_jungle', 'otherside:pineapple_jungle'], 'step': 'vegetal_decoration'})
    write(os.path.join(D, 'tags', 'worldgen', 'biome', 'has_much_fruit.json'), {'replace': False, 'values': ['#minecraft:is_jungle']})


if __name__ == '__main__':
    textures()
    meshes = models()
    data()
    print('quads:', {k: len(m.quads) for k, m in meshes.items()})
