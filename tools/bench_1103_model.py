"""1.103.0: the Soul Bench's look, after Marco's sheet of six views: its textures are read off the sheet (F:/Mod/assets/BancadaDasAlmasReferencia.webp),
texel by texel on the grid it is drawn on, made even (each quarter the mirror of the next) and brought down to a few colours; its models are a box of
red-brown posts and beams, a panel with a rune, a foot of carved stone, and the cloth that hangs in points over them.

    python tools/bench_1103_model.py            (from the root of the repository; bench_1102_assets.py has its recipe, its loot and its texts)

One block of the bench is 16 units and 32 texels of its top. A quarter is drawn as the north-west one and turned by the block state; as the
pattern is the same mirrored, the quarters in between take it with its diagonal swapped (`_turned`).
"""
import os
import sys

import numpy as np
from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from violet_1102_assets import A, write  # noqa: E402

SHEET = 'F:/Mod/assets/BancadaDasAlmasReferencia.webp'
# where the sheet's top view (its middle and its texel) and its front view (its middle, its upper edge and its texel) lie
TOP = (528 + 575.5 / 4, 60 + 571.5 / 4, 34.6 / 4)
FRONT = (50 + 733 / 4, 480 + 45 / 4, 43.6 / 4, 45.8 / 4)
CELLS = 16


def sampled():
    img = np.array(Image.open(SHEET).convert('RGB')).astype(float)

    def cell(x0, y0, x1, y1):
        dx, dy = (x1 - x0) / 4, (y1 - y0) / 4
        a, b, c, d = round(x0 + dx), round(y0 + dy), round(x1 - dx), round(y1 - dy)
        return np.median(img[b:max(d, b + 1), a:max(c, a + 1)].reshape(-1, 3), axis=0)
    cx, cy, t = TOP
    top = np.array([[cell(cx + (i - 32) * t / 2, cy + (j - 32) * t / 2, cx + (i - 31) * t / 2, cy + (j - 31) * t / 2) for i in range(32)] for j in range(32)])
    fx, fy, tx, ty = FRONT
    front = np.array([[cell(fx + (i - 32) * tx / 2, fy + j * ty / 2, fx + (i - 31) * tx / 2, fy + (j + 1) * ty / 2) for i in range(64)] for j in range(32)])
    return top, front


def few(img, n):
    """Brought down to n colours: the nearest of n that the picture itself gathers round."""
    flat = img.reshape(-1, 3)
    order = np.argsort(flat @ [.3, .59, .11])
    middles = flat[order[np.linspace(0, len(order) - 1, n).astype(int)]].copy()
    for _ in range(24):
        near = ((flat[:, None] - middles[None]) ** 2).sum(2).argmin(1)
        for k in range(n):
            if (near == k).any():
                middles[k] = flat[near == k].mean(0)
    near = ((flat[:, None] - middles[None]) ** 2).sum(2).argmin(1)
    return middles[near].reshape(img.shape)


def lit(img, by, green=1.0):
    return np.clip(img * [by, by * green, by * green], 0, 255)


def save(rgb, name, alpha=None, folder='block'):
    a = np.full(rgb.shape[:2], 255.0) if alpha is None else np.asarray(alpha, float)
    if folder == 'entity':                                              # (added to what is behind: as dark as it is thin)
        rgb = rgb * (a / 255.0)[..., None]
    path = os.path.join(A, 'textures', folder, name + '.png')
    os.makedirs(os.path.dirname(path), exist_ok=True)
    Image.fromarray(np.dstack([np.clip(rgb, 0, 255), np.clip(a, 0, 255)]).round().astype('uint8'), 'RGBA').save(path)


def luma(img):
    return img @ [.3, .59, .11]


def pattern(top):
    """What stands out of the north-west quarter: the arc and the disc in the middle, cell by cell."""
    l = luma(top).reshape(16, 2, 16, 2).mean((1, 3))
    kind = [[None] * 16 for _ in range(16)]
    for y in range(16):
        for x in range(16):
            r = np.hypot(15.5 - x, 15.5 - y)
            if r < 4.6 and l[y, x] > 195:
                kind[y][x] = 'disc'
            elif r > 8.6 and l[y, x] > 130 and x > 0 and y > 0:
                kind[y][x] = 'arc'
    # (whole: no hole in it)
    for y in range(16):
        row = [x for x in range(16) if kind[y][x] == 'arc']
        for x in range(row[0], row[-1] + 1) if row else ():
            kind[y][x] = 'arc'
    return kind


def textures():
    top, front = sampled()
    kind = pattern(top)
    arc = np.kron(np.array([[k == 'arc' for k in row] for row in kind]), np.ones((2, 2))).astype(bool)
    disc = np.kron(np.array([[k == 'disc' for k in row] for row in kind]), np.ones((2, 2))).astype(bool)
    out = top.copy()
    out[arc] = few(top[arc][None], 7)[0]
    out[~arc] = few(top[~arc][None], 14)[0]
    out = lit(out, 1.06)
    # (a warm sun would turn the pale parts to cream: they are given cooler than the sheet shows them, to be seen as it does)
    out[arc] *= [0.84, 0.98, 1.0]
    out[disc] *= [0.72, 0.94, 0.96]
    save(out, 'soul_bench_top')
    save(out.transpose(1, 0, 2), 'soul_bench_top_turned')
    whole = np.concatenate([out, out[:, ::-1]], 1)
    whole = np.concatenate([whole, whole[::-1]], 0)
    small = whole.reshape(32, 2, 32, 2, 3).mean((1, 3))
    save(few(small, 14), 'soul_bench_alone')
    # what shines of it by itself, for the renderer: the runes and the rings round the disc; the arc's own scrolls; the disc
    l = luma(out)
    bright = lambda a, lo, hi: np.clip((a - lo) / (hi - lo), 0, 1) * 255
    glow = np.zeros((64, 64, 3)) + [110, 245, 240]
    y, x = np.mgrid[0:32, 0:32]
    rim = (x < 2) | (y < 2)
    runes = np.where(arc | disc | rim | (l > 200), 0, bright(l, 58, 135))
    full = lambda a: np.concatenate([np.concatenate([a, a[:, ::-1]], 1), np.concatenate([a[::-1], a[::-1, ::-1]], 1)], 0)
    save(glow, 'soul_bench_runes', full(runes), 'entity')
    save(np.where(full(disc.astype(float))[..., None] > 0, full(l)[..., None] * [0.55, 1.0, 1.0], 0), 'soul_bench_disc', full(np.where(disc, 255, 0)), 'entity')
    save(np.zeros((32, 32, 3)) + [170, 255, 246], 'soul_bench_arc', np.where(arc, 60 + bright(l, 150, 225) * 0.75, 0), 'entity')
    # the cloth: one of its four points, even, four times along a side
    one = front[:, 16:24]
    one = np.concatenate([one, one[:, ::-1]], 1)
    drop = [13, 13, 15, 15, 17, 17, 21, 21]
    drop = drop + drop[::-1]
    # (its thread: two texels deep, the light one above; four at the point)
    thread = [np.array(c, float) for c in ((172, 218, 216), (112, 186, 186), (144, 212, 206))]
    for x in range(16):
        end = drop[x]
        first = end - (3 if end == 21 else 1)
        for y in range(first, end + 1):
            one[y, x] = thread[0 if y == first else 2 if end == 21 and y > first + 1 and x in (6, 7) else 1]
        one[2:first, x] = np.where((luma(one[2:first, x]) > 150)[:, None] & (np.arange(2, first) > 10)[:, None], one[9, x], one[2:first, x])
    shown = np.array([[y <= drop[x] for x in range(16)] for y in range(32)])
    body = lit(one, 1.42)
    keep = np.array([[drop[x] - (3 if drop[x] == 21 else 1) <= y <= drop[x] for x in range(16)] for y in range(32)])
    body[keep] = lit(one, 1.14)[keep]
    cloth = np.concatenate([few(body, 13)] * 2, 1)
    save(np.where(np.concatenate([shown] * 2, 1)[..., None], cloth, 0), 'soul_bench_cloth_side', np.where(np.concatenate([shown] * 2, 1), 255, 0))
    eyes = np.where((luma(one) > 118) & ~keep & (np.arange(32) > 2)[:, None] & (np.arange(32) < 9)[:, None], 255, 0) + np.where((luma(one) > 52) & (np.arange(32) > 7)[:, None] & ~keep, 90, 0) * shown
    save(np.zeros((32, 32, 3)) + [120, 245, 240], 'soul_bench_eyes', np.concatenate([eyes] * 2, 1).astype(float), 'entity')
    # behind it: the panel with its rune and the carved foot (as the sheet has them; what the cloth's points hide is the panel's own dark)
    panel = np.concatenate([front[:, :32], front[:, :32][:, ::-1]], 1)
    dark = np.median(front[23:26, 12:18].reshape(-1, 3), axis=0)
    panel[:21] = dark
    panel[21:23] = np.where((luma(panel[21:23]) > 95)[..., None] & (abs(np.arange(64) - 31.5) > 6)[None, :, None], dark, panel[21:23])
    panel[21:27, :9] = panel[21:27, 55:] = dark
    panel[27:, :9] = panel[27:, 9:18]
    panel[27:, 55:] = panel[27:, 46:55]
    panel[:27] = few(lit(panel[:27], 1.75), 9)
    panel[27:] = few(lit(panel[27:], 1.5), 7)
    save(np.concatenate([panel, np.zeros((32, 64, 3)) + lit(dark, 1.4)], 0), 'soul_bench_panel')
    save(np.zeros((64, 64, 3)) + [110, 245, 240], 'soul_bench_panel_glow', np.concatenate([np.where((np.arange(32)[:, None] < 27) & (abs(np.arange(64) - 31.5) < 7), bright(luma(panel), 70, 190), 0),
                                                                                         np.zeros((32, 64))], 0), 'entity')
    # the wood: the sheet's red brown, in boards
    tones = [np.array(c, float) for c in ((52, 26, 30), (74, 38, 38), (96, 50, 47), (118, 64, 57), (142, 82, 69))]
    grain = ['3343333433333343', '2233332223333322', '2222222212222222', '0100110001100010',
             '3333433333343333', '3322223333222233', '2222122222222122', '1000110010001100',
             '3433333343333334', '2222333322223332', '2212222222212222', '0011000110001001',
             '3333343333333433', '2333222233332222', '2222222122222222', '1100010011000110']
    save(np.array([[tones[int(k)] for k in row] for row in grain]), 'soul_bench_wood')


# ------------------------------------------------------------------------------------------------------------------ the models

def el(lo, hi, **faces):
    return {'from': [round(v, 3) for v in lo], 'to': [round(v, 3) for v in hi], 'faces': {k: v for k, v in faces.items() if v}}


def wood(lo, hi, skip=()):
    faces = {}
    w, h, d = (hi[i] - lo[i] for i in range(3))
    for side in ('north', 'south', 'west', 'east', 'up', 'down'):
        a, b = (w, d) if side in ('up', 'down') else (w if side in ('north', 'south') else d, h)
        if side not in skip:
            u, v = (3, 0) if side in ('up', 'down') else (0, (16 - hi[1]) % 8)
            faces[side] = {'uv': [round(n, 3) for n in (u, v, min(16, u + a), min(16, v + b))], 'texture': '#wood'}
    return el(lo, hi, **faces)


def across(side, lo, hi, tex, width, y0, y1, rows, flip=False):
    """The face of a box on a side of the bench, taking its piece of a picture of the whole side. `width`: how many units the picture is wide; for
    the north-west quarter the west side is the picture's left half and the north side its right one."""
    k = 16.0 / width
    u = (lo[2] * k, hi[2] * k) if side == 'west' else ((width - hi[0]) * k, (width - lo[0]) * k)
    v = 16.0 / rows
    uv = [u[0], (16 - y1) * v, u[1], (16 - y0) * v]
    return {'uv': [round(min(16.0, max(0.0, n)), 3) for n in (uv[::1] if not flip else [uv[2], uv[1], uv[0], uv[3]])], 'texture': tex}


def relief(kind, turned):
    """A bar for each run of a kind in a row of the pattern: the arc stands out, and the disc a little more."""
    at = lambda x, y: kind[x][y] if turned else kind[y][x]
    out = []
    for y in range(16):
        x = 0
        while x < 16:
            k = at(x, y)
            if not k:
                x += 1
                continue
            end = x
            while end < 16 and at(end, y) == k:
                end += 1
            top = 16.6 if k == 'arc' else 16.75
            face = {'uv': [x, y, end, y + 1], 'texture': '#top'}
            faces = {'up': face}
            if x == 0 or at(x - 1, y) != k:
                faces['west'] = {'uv': [x, y, x + 1, y + 1], 'texture': '#top'}
            if end < 16 and at(end, y) != k:
                faces['east'] = {'uv': [end - 1, y, end, y + 1], 'texture': '#top'}
            if y == 0 or any(at(i, y - 1) != k for i in range(x, end)):
                faces['north'] = face
            if y < 15 and any(at(i, y + 1) != k for i in range(x, end)):
                faces['south'] = face
            out.append(el([x, 15.5, y], [end, top, y + 1], **faces))
            x = end
    return out


def cloth(side, lo, hi):
    """The cloth hanging before a side: four points to the whole bench, two to a block."""
    if side in ('north', 'south'):
        z = -0.3 if side == 'north' else 16.3
        face = {'uv': [0, 1, 16, 11], 'texture': '#cloth'}
        return el([lo, 5, z], [hi, 15, z], north=face, south=face)
    x = -0.3 if side == 'west' else 16.3
    face = {'uv': [0, 1, 16, 11], 'texture': '#cloth'}
    return el([x, 5, lo], [x, 15, hi], west=face, east=face)


def models():
    top, _ = sampled()
    kind = pattern(top)
    base = {'render_type': 'minecraft:cutout', 'parent': 'minecraft:block/block'}
    tex = {k: f'otherside:block/soul_bench_{v}' for k, v in (('wood', 'wood'), ('cloth', 'cloth_side'), ('panel', 'panel'), ('particle', 'wood'))}
    rim = {'uv': [0, 0, 16, 1], 'texture': '#cloth'}
    for turned in (False, True):
        it = []
        # the box: its panel, north and west; its floor
        lo, hi = [1.5, 0.6, 1.5], [16, 15, 16]
        it.append(el(lo, hi, north=across('north', lo, hi, '#panel', 32, 0.6, 15, 32), west=across('west', lo, hi, '#panel', 32, 0.6, 15, 32), down={'uv': [0, 8, 8, 16], 'texture': '#panel'}))
        # the carved foot
        lo, hi = [4.4, 0, 0.5], [16, 2.4, 1.5]
        it.append(el(lo, hi, north=across('north', lo, hi, '#panel', 32, 0, 2.4, 32), up={'uv': [4, 6.8, 8, 7.2], 'texture': '#panel'}, down={'uv': [4, 8, 8, 9], 'texture': '#panel'}))
        lo, hi = [0.5, 0, 4.4], [1.5, 2.4, 16]
        it.append(el(lo, hi, west=across('west', lo, hi, '#panel', 32, 0, 2.4, 32), up={'uv': [4, 6.8, 8, 7.2], 'texture': '#panel'}, down={'uv': [4, 8, 8, 9], 'texture': '#panel'}))
        # the post at the corner on its foot, and the beams from it under the cloth
        it.append(wood([0.2, 0, 0.2], [4.6, 2.4, 4.6]))
        it.append(wood([0.8, 2.4, 0.8], [4.1, 14.9, 4.1], ('up', 'down')))
        it.append(wood([0.5, 5.2, 0.5], [4.4, 6.2, 4.4]))
        it.append(wood([4.1, 6.2, 0.8], [16, 10.4, 1.5], ('south', 'east', 'west')))
        it.append(wood([0.8, 6.2, 4.1], [1.5, 10.4, 16], ('east', 'north', 'south')))
        # the board on top, with its teal rim, and the cloth
        # (1.106.0: its top a little under the block's: at a block's height, near its corners, the wind takes it for a plant; see tools/sway_scan.py)
        it.append(el([-0.5, 14.9, -0.5], [16, 15.6, 16], north=rim, west=rim, up={'uv': [0, 0, 16, 16], 'texture': '#top'}, down={'uv': [0, 8, 8, 16], 'texture': '#panel'}))
        it += [cloth('north', -0.3, 16), cloth('west', -0.3, 16)]
        it += relief(kind, turned)
        name = 'soul_bench_quarter' + ('_turned' if turned else '')
        write(os.path.join(A, 'models', 'block', name + '.json'), base | {'textures': tex | {'top': 'otherside:block/soul_bench_top' + ('_turned' if turned else '')}, 'elements': it})
    # alone: a small one of the same make, the whole pattern on it, two points of cloth to a side
    it = []
    half = lambda lo, hi, y0, y1: {'uv': [round(n, 3) for n in (4 + lo / 2, (16 - y1) / 2, 4 + hi / 2, (16 - y0) / 2)], 'texture': '#panel'}
    face = half(1.5, 14.5, 0.6, 15)
    it.append(el([1.5, 0.6, 1.5], [14.5, 15, 14.5], north=face, south=face, west=face, east=face, down={'uv': [0, 8, 8, 16], 'texture': '#panel'}))
    face = half(4, 12, 0, 2.4)
    up = {'uv': [4, 6.8, 8, 7.2], 'texture': '#panel'}
    down = {'uv': [4, 8, 8, 9], 'texture': '#panel'}
    it.append(el([4, 0, 0.6], [12, 2.4, 15.4], north=face, south=face, up=up, down=down))
    it.append(el([0.6, 0, 4], [15.4, 2.4, 12], west=face, east=face, up=up, down=down))
    for x in (0.2, 12.2):
        for z in (0.2, 12.2):
            it.append(wood([x, 0, z], [x + 3.6, 2.4, z + 3.6]))
            it.append(wood([x + 0.5, 2.4, z + 0.5], [x + 3.1, 14.9, z + 3.1], ('up', 'down')))
    it.append(wood([3.3, 6.2, 0.9], [12.7, 10.4, 15.1], ('up', 'east', 'west')))
    it.append(wood([0.9, 6.2, 3.3], [15.1, 10.4, 12.7], ('up', 'north', 'south')))
    it.append(el([-0.5, 14.9, -0.5], [16.5, 15.6, 16.5], north=rim, west=rim, south=rim, east=rim, up={'uv': [0, 0, 16, 16], 'texture': '#top'}, down={'uv': [0, 8, 8, 16], 'texture': '#panel'}))
    it += [cloth(s, -0.3, 16.3) for s in ('north', 'south', 'west', 'east')]
    write(os.path.join(A, 'models', 'block', 'soul_bench.json'), base | {'textures': tex | {'top': 'otherside:block/soul_bench_alone'}, 'elements': it})
    turns = {'north': 0, 'east': 90, 'south': 180, 'west': 270}
    write(os.path.join(A, 'blockstates', 'soul_bench.json'), {'variants': {
        f'facing={side},formed={formed}': {'model': 'otherside:block/soul_bench' + ('' if formed == 'false' else '_quarter' if y % 180 == 0 else '_quarter_turned')} | ({'y': y} if y and formed == 'true' else {})
        for side, y in turns.items() for formed in ('false', 'true')}})
    write(os.path.join(A, 'models', 'item', 'soul_bench.json'), {'parent': 'otherside:block/soul_bench'})


if __name__ == '__main__':
    textures()
    models()
