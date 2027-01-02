"""1.107.0: draws the Secret Garden's plan (./gradlew gardenReport) without the game, in perspective, a ray for every pixel:

    python tools/garden_report.py out.png [view ...]     views: front left right back under sea, or ex,ey,ez,tx,ty,tz
"""
import sys

import numpy as np
from PIL import Image

D = 'build/garden/'
COLOURS = {
    'golden_turf': 'd9b040', 'dirt': '7d5a3e', 'stone_bricks': '8b8a88', 'cracked_stone_bricks': '7f7e7c', 'andesite': '93938f', 'cobblestone': '828180', 'stone': '86858a', 'tuff': '6c6d66',
    'granite': '97705f', 'brown_terracotta': '6b4a35', 'packed_mud': '8e6a50', 'cobbled_deepslate': '55555a', 'goldwillow_leaves': 'e0b030', 'golden_hedge': 'c08a1e', 'water': '45b4d0', 'glass': 'd5edf0',
    'yellow_stained_glass': 'e6dc80', 'dirt_path': 'b09058', 'gravel': '8d8885', 'coarse_dirt': '80603f', 'goldwillow_log': '77654a', 'goldwillow_wood': '77654a', 'goldwillow_planks': 'd9ae60',
    'golden_vine': 'efc545', 'golden_vine_plant': 'e9bb38', 'golden_ivy': 'd8a428', 'golden_grass': 'eec64a', 'tall_golden_grass': 'f2d060', 'sunpetal': 'ffd030', 'honeybell': 'fff2c0',
    'golden_petals': 'ffe070', 'lantern': 'ffcf70', 'lume': 'ffe9ac', 'glowstone': 'ffd080', 'yellow_wool': 'f5c528', 'white_wool': 'f0f0ec', 'yellow_carpet': 'f5c528', 'sand': 'e0d2a0',
    'gold_block': 'ffe04a', 'chest': 'a8742a', 'polished_andesite': '8e908e', 'chiseled_stone_bricks': '858482', 'golden_lily': 'e8c040'}
VIEWS = {'front': (-62, 118, 158, 0, 40, -4), 'left': (-165, 110, 40, -10, 42, -6), 'right': (150, 100, 90, 8, 42, -4), 'back': (40, 120, -165, 0, 44, -6), 'under': (-90, -40, 150, 0, 22, 0),
         'sea': (120, -84, 150, 30, 0, 10), 'top': (0, 250, 30, 0, 44, -2)}


def load(D=D):
    raw = open(D + 'plan.bin', 'rb').read()
    x0, x1, y0, y1, z0, z1 = np.frombuffer(raw[:24], '>i4')
    grid = np.frombuffer(raw[24:], '>i2').reshape(x1 - x0 + 1, z1 - z0 + 1, y1 - y0 + 1).astype(np.int32)
    names = open(D + 'names.txt', encoding='utf-8').read().split('\n')
    colours = np.zeros((len(names), 3))
    for i, n in enumerate(names):
        key = n.split('[')[0].replace('otherside:', '').replace('minecraft:', '')
        for end in ('_slab', '_stairs', '_wall', '_fence'):
            if key.endswith(end):
                key = key[:-len(end)]
                key = {'stone_brick': 'stone_bricks', 'goldwillow': 'goldwillow_planks'}.get(key, key)
        c = COLOURS.get(key, '9a9a9a')
        colours[i] = [int(c[k:k + 2], 16) for k in (0, 2, 4)]
    return grid, names, colours, (x0, z0, y0)


def march(grid, org, way, far):
    """The first full cell along each ray: its indices, the side it was met on, how far."""
    shape = np.array(grid.shape)
    pos = org.copy()
    inv = 1 / np.where(np.abs(way) < 1e-9, 1e-9, way)
    near = ((np.where(way > 0, 0, shape) - org) * inv).max(1).clip(0)
    last = ((np.where(way > 0, shape, 0) - org) * inv).min(1)
    alive = np.nonzero(near < np.minimum(last, far))[0]
    cell = np.floor(org + way * (near[:, None] + 1e-4)).astype(np.int64)
    step = np.sign(way).astype(np.int64)
    edge = (cell + (way > 0) - org) * inv
    axis = np.zeros(len(org), np.int64)
    dist = near.copy()
    hit = np.zeros(len(org), np.int64)
    side = np.argmax((np.where(way > 0, 0, shape) - org) * inv, 1)
    axis[:] = side
    while len(alive):
        c = cell[alive]
        ok = ((c >= 0) & (c < shape)).all(1)
        alive, c = alive[ok], c[ok]
        v = grid[c[:, 0], c[:, 1], c[:, 2]]
        hit[alive] = v
        alive = alive[v == 0]
        if not len(alive):
            break
        e = edge[alive]
        a = np.argmin(e, 1)
        d = e[np.arange(len(a)), a]
        keep = d < far
        alive, a, d = alive[keep], a[keep], d[keep]
        dist[alive] = d
        axis[alive] = a
        cell[alive, a] += step[alive, a]
        edge[alive, a] += np.abs(inv[alive, a])
    return hit, cell, axis, dist


def view(data, eye, to, w=900, h=560, fov=52):
    grid, names, colours, org = data
    # (x, z, y) as the grid has them
    e = np.array([eye[0], eye[2], eye[1]], float) - org
    t = np.array([to[0], to[2], to[1]], float) - org
    f = (t - e) / np.linalg.norm(t - e)
    up = np.array([0, 0, 1.0]) if abs(f[2]) < 0.98 else np.array([0, -1.0, 0])
    r = np.cross(f, up)
    r /= np.linalg.norm(r)
    # (x right, z towards one: left handed)
    r = -r
    u = np.cross(r, f)
    u = u if u[2] >= 0 or abs(f[2]) > 0.98 else -u
    k = np.tan(np.radians(fov / 2))
    px, py = np.meshgrid((np.arange(w) + 0.5) / w * 2 - 1, 1 - (np.arange(h) + 0.5) / h * 2)
    way = (f + r * (px.ravel() * k * w / h)[:, None] + u * (py.ravel() * k)[:, None])
    way /= np.linalg.norm(way, axis=1)[:, None]
    o = np.repeat(e[None], len(way), 0)
    hit, cell, axis, dist = march(grid, o, way, 600)
    sky = np.array([250, 214, 200]) * (1 - 0.25 * (py.ravel()[:, None] * 0.5 + 0.5)) + np.array([200, 130, 140]) * 0.25 * (py.ravel()[:, None] * 0.5 + 0.5)
    out = colours[hit]
    shade = np.where(axis == 2, np.where(way[:, 2] < 0, 1.0, 0.5), np.where(axis == 1, 0.80, 0.66))
    jitter = ((cell[:, 0] * 73 ^ cell[:, 1] * 151 ^ cell[:, 2] * 29) % 17) / 17 * 0.12 + 0.94
    found = np.nonzero(hit)[0]
    # the sun: from the left, in front
    at = o[found] + way[found] * (dist[found] - 0.02)[:, None]
    sun = np.array([-0.5, 0.45, 0.74])
    sun /= np.linalg.norm(sun)
    dark, *_ = march(grid, at, np.repeat(sun[None], len(found), 0), 90)
    shade[found] *= np.where(dark > 0, 0.62, 1.08)
    out = out * (shade * jitter)[:, None]
    fog = np.clip(dist / 700, 0, 0.4)[:, None]
    out = out * (1 - fog) + sky * fog
    out[hit == 0] = sky[hit == 0]
    return Image.fromarray(out.reshape(h, w, 3).clip(0, 255).astype(np.uint8))


if __name__ == '__main__':
    data = load()
    which = sys.argv[2:] or ['front', 'left', 'right', 'back']
    pictures = []
    for v in which:
        n = VIEWS[v] if v in VIEWS else tuple(float(q) for q in v.split(','))
        pictures.append(view(data, n[:3], n[3:]))
    cols = 1 if len(pictures) == 1 else 2
    w, h = pictures[0].size
    sheet = Image.new('RGB', (w * cols, h * ((len(pictures) + cols - 1) // cols)))
    for i, p in enumerate(pictures):
        sheet.paste(p, (i % cols * w, i // cols * h))
    sheet.save(sys.argv[1])
