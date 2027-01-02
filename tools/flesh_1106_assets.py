"""1.106.0: the Flesh Amalgam's sounds (the game's own recordings), loot and texts, the blood it spits and throws on the screen, its health
bar and its title. Its model: flesh_amalgam_1106_model.*; its theme: make_boss_theme.py.

    python tools/flesh_1106_assets.py            (from the root of the repository)
"""
import json
import math
import os
import sys

import numpy as np
from PIL import Image, ImageDraw, ImageFilter, ImageFont

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import flora_1101_assets as flora  # noqa: E402
from beasts_1101_assets import drop, event  # noqa: E402
from flora_1101_assets import A, D, write  # noqa: E402

TEX = os.path.join(A, 'textures')
FLESH = ['2b0812', '4f1220', '7c2233', 'a63d4c', 'c9626c', 'e2918f', 'f4c2b6']
BONE = ['5b4036', '9a7c60', 'cfb58c', 'eedfb8', 'fdf6dc']
BLOOD = ['2a0006', '52000c', '7e0612', 'aa1219', 'd32a26', 'f0584a']

SOUNDS = {
    'ambient': ('geme e borbulha', 'groans and bubbles', [event('entity.hoglin.ambient', 1.0, 0.4), event('entity.warden.ambient', 0.8, 0.7), event('block.bubble_column.upwards_inside', 1.0, 0.5)]),
    'hurt': ('se fere', 'hurts', [event('entity.slime.hurt', 1.0, 0.5), event('entity.ravager.hurt', 0.8, 0.7)]),
    'death': ('agoniza', 'is dying', [event('entity.ravager.death', 1.0, 0.5)]),
    'roar': ('ruge', 'roars', [event('entity.ravager.roar', 1.0, 0.5)]),
    'swell': ('incha', 'swells', [event('block.honey_block.slide', 1.0, 0.5), event('entity.slime.squish', 1.0, 0.5)]),
    'burst': ('explode em sangue', 'bursts in blood', [event('entity.warden.death', 1.0, 0.8), event('entity.generic.explode', 0.8, 0.6)]),
    'gulp': ('engole', 'gulps', [event('entity.strider.eat', 1.0, 0.5), event('entity.generic.drink', 1.0, 0.45)]),
    'spit': ('cospe sangue', 'spits blood', [event('entity.llama.spit', 1.0, 0.5)]),
    'splat': ('Sangue se espalha', 'Blood splatters', [event('entity.slime.squish_small', 1.0, 0.7), event('block.slime_block.break', 1.0, 0.7)]),
    'lash': ('Tentáculo estala', 'Tentacle cracks', [event('entity.ender_dragon.flap', 0.9, 0.9), event('block.slime_block.fall', 1.0, 0.6)]),
    'slam': ('Carne desaba', 'Flesh crashes down', [event('item.mace.smash_ground_heavy', 1.0, 0.6)]),
}


def rgb(h):
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))


def noise(w, h, cell, seed, wrap=False):
    """Smooth noise, 0 to 1."""
    r = np.random.default_rng(seed)
    gw, gh = int(math.ceil(w / cell)) + 2, int(math.ceil(h / cell)) + 2
    g = r.random((gh, gw))
    if wrap:
        n = max(1, round(w / cell))
        g = np.concatenate([g[:, :n], g[:, :n], g[:, :n]], 1)[:, :n + 2]
    ys, xs = np.mgrid[0:h, 0:w] / cell
    x0, y0 = xs.astype(int), ys.astype(int)
    fx, fy = xs - x0, ys - y0
    fx, fy = fx * fx * (3 - 2 * fx), fy * fy * (3 - 2 * fy)
    return (g[y0, x0] * (1 - fx) + g[y0, x0 + 1] * fx) * (1 - fy) + (g[y0 + 1, x0] * (1 - fx) + g[y0 + 1, x0 + 1] * fx) * fy


def ramp(v, colours):
    c = np.array([rgb(h) for h in colours], float)
    return c[np.clip((v * len(c)).astype(int), 0, len(c) - 1)]


def put(path, a):
    os.makedirs(os.path.dirname(os.path.join(TEX, path)), exist_ok=True)
    Image.fromarray(np.clip(a, 0, 255).astype('uint8'), 'RGBA').save(os.path.join(TEX, path))


# ------------------------------------------------------------------------------------------------------------------ its blood

def splats():
    """Four splashes of blood for the screen."""
    out = np.zeros((128, 128, 4))
    for kind in range(4):
        r = np.random.default_rng(40 + kind)
        k = 4
        im = Image.new('L', (64 * k, 64 * k))
        d = ImageDraw.Draw(im)
        cx, cy = 32 + r.uniform(-3, 3), 27 + r.uniform(-3, 3)

        def dot(x, y, s, t=None):
            t = t or s
            d.ellipse([(x - s) * k, (y - t) * k, (x + s) * k, (y + t) * k], fill=255)
        for _ in range(9):
            a, f = r.uniform(0, math.tau), r.uniform(0, 7)
            dot(cx + math.cos(a) * f, cy + math.sin(a) * f, r.uniform(5, 8.5))
        for i in range(15):
            # jets: a neck that thins, and its drop beyond
            a = i / 15 * math.tau + r.uniform(-0.2, 0.2)
            far = r.uniform(13, 26)
            for s in np.linspace(0, 1, 24):
                dot(cx + math.cos(a) * far * s, cy + math.sin(a) * far * s, max(0.5, 3.0 * (1 - s) ** 1.6))
            dot(cx + math.cos(a) * far, cy + math.sin(a) * far, r.uniform(0.9, 2.6))
            if r.random() < 0.6:
                dot(cx + math.cos(a) * (far + 4), cy + math.sin(a) * (far + 4), r.uniform(0.5, 1.1))
        for _ in range(4):
            # and what runs down from it
            x, y = cx + r.uniform(-10, 10), cy + 6
            end = r.uniform(12, 27)
            for s in np.linspace(0, 1, 30):
                dot(x + math.sin(s * 3 + kind) * 0.5, y + end * s, 1.2 - 0.5 * s)
            dot(x + math.sin(3 + kind) * 0.5, y + end, 1.7, 2.2)
        m = np.asarray(im.resize((64, 64), Image.BOX), float) / 255
        soft = np.asarray(im.filter(ImageFilter.GaussianBlur(2.6 * k)).resize((64, 64), Image.BOX), float) / 255
        gy, gx = np.gradient(soft)
        v = 0.40 + 0.20 * (1 - soft) + np.clip((gy + gx) * 2.4, -0.3, 0.42) + 0.08 * noise(64, 64, 5, kind)
        out[64 * (kind // 2):64 * (kind // 2) + 64, 64 * (kind % 2):64 * (kind % 2) + 64] = np.dstack([ramp(v, BLOOD), np.where(m > 0.45, 232, 0)])
    put('gui/blood_splat.png', out)


def clot():
    v = 0.28 + 0.5 * noise(64, 32, 3.2, 9) + 0.16 * noise(64, 32, 1.6, 10)
    a = np.dstack([ramp(v, BLOOD), np.full((32, 64), 255)])
    put('entity/blood_clot.png', a)


# ------------------------------------------------------------------------------------------------------------------ its bar

W, H = 212, 40
TX, TY, TW, TH = 15, 17, 182, 11


def skin(w, h, seed, depth):
    """Flesh: lit from above, lumpy, with veins. {@code depth}: how far inside its edge each texel is."""
    lump = noise(w, h, 7, seed) * 0.6 + noise(w, h, 3.2, seed + 1) * 0.4
    gy, gx = np.gradient(lump + np.minimum(depth, 4) * 0.11)
    v = 0.52 + (gy + gx * 0.5) * 2.0 + (lump - 0.5) * 0.25
    vein = np.abs(noise(w, h, 9, seed + 5) - 0.5)
    v = np.where(vein < 0.022, v - 0.2, v)
    return np.clip(v, 0.16, 0.99)


def bar():
    out = np.zeros((256, 256, 4))
    ys, xs = np.mgrid[0:H, 0:W].astype(float)
    # the gullet: how far each texel is from the tube, its wall thicker here and there
    dx = np.maximum(np.maximum(TX - xs, xs - (TX + TW - 1)), 0)
    dy = np.maximum(np.maximum(TY - ys, ys - (TY + TH - 1)), 0)
    away = np.hypot(dx * 0.62, dy)
    bump = noise(W, 1, 11, 3)[0] * 3.2 + noise(W, 1, 5, 4)[0] * 1.6
    low = noise(W, 1, 13, 5)[0] * 3.0 + noise(W, 1, 6, 6)[0] * 1.5
    wall = np.where(ys < TY + TH / 2, 4.2 + bump, 3.6 + low)
    mid = np.exp(-((xs - W / 2) / 15) ** 2) * np.where(ys < TY, 7.5, 1.0)
    wall = wall + mid
    body = (away > 0) & (away <= wall)
    edge = body & (away > wall - 1.25)
    v = skin(W, H, 11, np.minimum(away, wall - away))
    col = ramp(v, FLESH)
    col[edge] = rgb(FLESH[0])
    inner = (away > 0) & (away < 1.2)
    col[inner] = rgb(FLESH[1])
    # inside: dark, ribbed
    tube = away == 0
    ribs = 0.10 + 0.10 * ((xs + np.sin(ys * 0.7) * 1.4) % 9 < 1.4) + 0.08 * (ys > TY + TH - 4)
    col[tube] = ramp(ribs, FLESH)[tube] * 0.7
    out[:H, :W] = np.dstack([col, np.where(body | tube, 255, 0)])
    # boils that shine on the wall
    r = np.random.default_rng(8)
    for _ in range(16):
        x = int(r.uniform(6, W - 8))
        y = TY - int(r.uniform(3, 5)) if r.random() < 0.6 else TY + TH + int(r.uniform(1, 3))
        for (ax, ay), c in {(0, 0): 5, (1, 0): 4, (0, 1): 4, (1, 1): 3, (2, 1): 2, (1, 2): 2}.items():
            if out[y + ay, x + ax, 3] > 0 and not (TY <= y + ay < TY + TH and TX <= x + ax < TX + TW):
                out[y + ay, x + ax, :3] = rgb(FLESH[c])
    # the front: teeth over the tube, rooted in the wall
    front = np.zeros((38, W, 4))

    def tooth(x, wide, long, up):
        for i in range(long + 2):
            half = wide / 2 * (1 - max(0, i - 1) / (long + 1)) ** 0.8
            y = TY - 2 + i if up else TY + TH + 1 - i
            lean = math.sin(x * 1.7) * i * 0.14
            lo, hi = x - half + lean, x + half + lean
            for px in range(int(round(lo)), max(int(round(lo)) + 1, int(round(hi)))):
                if 0 <= px < W:
                    k = (px + 0.5 - lo) / max(1, hi - lo)
                    c = 0 if i == 0 else 1 if k > 0.78 or i == long + 1 else 4 if k < 0.35 and i > 1 else 3 if k < 0.6 else 2
                    front[y, px] = (*rgb(BONE[c]), 255)
    for up in (True, False):
        x = TX + 3.0
        while x < TX + TW - 2:
            wide = r.uniform(3, 5.6)
            if abs(x - W / 2) > (11 if up else 3) and r.random() < 0.86:
                tooth(x, wide, int(r.uniform(2, 5.4)), up)
            x += wide + r.uniform(0.6, 4.0)
    # its two ends, mouths closed on it
    for side in (0, 1):
        for y in range(38):
            for i in range(24):
                x = i if side == 0 else W - 1 - i
                d = math.hypot((i - 9) / 9.5, (y - TY - TH / 2 + 0.5) / 11.5)
                n = noise(W, 40, 4, 21)[y, x] * 0.24
                if d + n < 1.02 and i < 19 - 3 * math.sin(y * 0.9):
                    lit = 0.66 - (y - 12) * 0.022 + (noise(W, 40, 3, 23)[y, x] - 0.5) * 0.35 - (0.2 if d + n > 0.9 else 0)
                    front[y, x] = (*rgb(FLESH[int(np.clip(lit * 7, 0, 6)) if d + n < 0.97 else 0]), 255)
        for (i, y) in [(8, 11), (11, 13), (6, 15), (9, 17), (12, 19), (7, 21), (10, 24), (8, 27), (11, 30)]:
            # a stitched seam
            for k in range(3):
                x = i + k - 1 if side == 0 else W - 1 - (i + k - 1)
                front[y + (k == 1), x] = (*rgb(FLESH[0]), 255)
    out[H:H + 38, :W] = front
    # blood that flows, blood that rages, and what was just lost
    for at, colours, seed in ((78, BLOOD, 31), (90, ['5a0008', '8c0a10', 'c21a16', 'ee4526', 'ff8a3c', 'ffd27a'], 32)):
        n = (noise(64, TH, 8, seed, True) * 0.6 + noise(64, TH, 4, seed + 4, True) * 0.4)
        y = np.arange(TH)[:, None]
        v = 0.34 + n * 0.5 + np.where(y < 2, 0.16, 0) - np.where(y > TH - 4, 0.14, 0)
        out[at:at + TH, :64] = np.dstack([ramp(v, colours), np.full((TH, 64), 255)])
    n = noise(TW, TH, 6, 41)
    out[102:102 + TH, :TW] = np.dstack([ramp(0.45 + 0.5 * n, ['8a4a42', 'b87868', 'd9a88e', 'f0d2b4']), np.full((TH, TW), 210)])
    # the eye, its pupils (at rest; struck), its lid
    for at, shut in ((0, False), (48, True)):
        for y in range(24):
            for x in range(24):
                d = math.hypot((x - 11.5) / 11.4, (y - 11.5) / 10.8)
                ball = math.hypot((x - 11.5) / 7.6, (y - 11.5) / 6.6)
                if d >= 1:
                    continue
                lit = 0.70 - y * 0.018 + (noise(24, 24, 4, 51)[y, x] - 0.5) * 0.3
                c = rgb(FLESH[0]) if d > 0.9 else rgb(FLESH[int(np.clip(lit * 7, 1, 6))])
                if not shut and ball < 1:
                    white = 0.95 - 0.35 * max(0, (y - 11) / 7) - 0.25 * (ball > 0.8)
                    c = ramp(np.array([[white]]), ['6e2a2e', 'b06a5c', 'dcb296', 'f3e2c4', 'fffaea'])[0, 0]
                    if noise(24, 24, 3, 57)[y, x] > 0.74 and ball > 0.5:
                        c = rgb('c0302c')
                elif not shut and ball < 1.16:
                    c = rgb(FLESH[1])
                if shut and abs(y - 12 - 1.6 * math.cos((x - 11.5) / 5)) < 0.8 and abs(x - 11.5) < 8:
                    c = rgb(FLESH[0])
                out[116 + y, at + x] = (*c, 255)
    for at, small in ((24, 0), (34, 1)):
        for y in range(8):
            for x in range(8):
                d = math.hypot(x - 3.5, y - 3.5)
                if d < 4.0:
                    c = '140406' if d < (1.3 if small else 2.3) or abs(x - 3.5) < 1 and d < 3.2 - small else 'ffb52e' if y < 4 else 'd5671c'
                    if (x, y) in ((2, 2), (2, 1)):
                        c = 'fff6d8'
                    out[116 + y, at + x] = (*rgb(c if d < 3.6 else '5a1210'), 255)
    put('gui/flesh_bar.png', out)


# ------------------------------------------------------------------------------------------------------------------ its name

def title():
    """THE FLESH AMALGAM: raw letters, wet, with drops that run from them."""
    w, h, k = 1024, 150, 3
    im = Image.new('L', (w * k, h * k))
    d = ImageDraw.Draw(im)
    x = 0
    run = []
    for word in ('The', 'Flesh', 'Amalgam'):
        for i, c in enumerate(word):
            f = ImageFont.truetype('C:/Windows/Fonts/palab.ttf', int((96 if i == 0 else 78) * k))
            run.append((c.upper(), f, x))
            x += f.getlength(c.upper()) + 3 * k
        x += 26 * k
    x -= 26 * k
    sq = min(1.0, (w - 40) * k / x)
    line = Image.new('L', (int(x) + 20 * k, h * k))
    ld = ImageDraw.Draw(line)
    for c, f, at in run:
        ld.text((at + 6 * k, 100 * k), c, font=f, fill=255, anchor='ls')
    line = line.resize((int(line.width * sq), h * k), Image.LANCZOS)
    im.paste(line, ((w * k - line.width) // 2, 0))
    # swollen here, eaten there
    a = np.asarray(im.filter(ImageFilter.GaussianBlur(2.2 * k)), float) / 255
    n = noise(w * k, h * k, 9 * k, 61) * 0.6 + noise(w * k, h * k, 4 * k, 62) * 0.4
    m = Image.fromarray(((a > 0.30 + 0.34 * n) * 255).astype('uint8'))
    d = ImageDraw.Draw(m)
    r = np.random.default_rng(66)
    solid = np.asarray(m)
    for _ in range(70):
        px = int(r.uniform(20, w - 20) * k)
        col = np.nonzero(solid[60 * k:118 * k, px])[0]
        if len(col) == 0:
            continue
        top = 60 * k + col[-1] - 2 * k
        long = r.uniform(5, 30) ** 1.05 * k
        for s in np.linspace(0, 1, 40):
            q = (2.6 - 1.5 * s) * k
            d.ellipse([px - q, top + long * s - q, px + q, top + long * s + q], fill=255)
        q = r.uniform(1.8, 2.8) * k
        d.ellipse([px - q, top + long - q, px + q, top + long + q * 1.5], fill=255)
    m = m.filter(ImageFilter.GaussianBlur(0.8 * k))
    a = np.asarray(m, float) / 255
    a = np.clip((a - 0.35) * 4, 0, 1)
    deep = np.asarray(m.filter(ImageFilter.GaussianBlur(3.0 * k)), float) / 255
    fine = np.asarray(m.filter(ImageFilter.GaussianBlur(1.5 * k)), float) / 255
    gy, gx = np.gradient(deep)
    fy, fx = np.gradient(fine)
    hh, ww = a.shape
    fibre = noise(ww, hh, 5 * k, 63) * 0.5 + noise(ww, hh, 2 * k, 64) * 0.5
    light = 0.44 + (gy * 0.9 + gx * 0.5) * 3.0 * k * 1.9 + (fy + fx * 0.5) * 1.5 * k * 0.7 + (fibre - 0.5) * 0.3
    light -= np.clip((np.arange(hh)[:, None] / k - 84) / 60, 0, 0.3)
    tone = np.array([rgb(c) for c in ['1c0208', '4a0a16', '8a1a28', 'bc3a42', 'd9706a', 'f3b3a0', 'fff0e0']], float)
    pos = np.clip(light, 0, 1) * 5.99
    i = pos.astype(int)
    f = (pos - i)[..., None]
    col = tone[i] * (1 - f) + tone[np.minimum(i + 1, 6)] * f
    vein = np.abs(noise(ww, hh, 14 * k, 65) - 0.5) < 0.012
    col[vein] *= 0.62
    halo = np.clip(np.asarray(m.filter(ImageFilter.MaxFilter(2 * (k * 2) + 1)).filter(ImageFilter.GaussianBlur(1.4 * k)), float) / 255 * 1.3, 0, 1)
    full = np.maximum(a, halo * 0.95)
    col = col * a[..., None] + np.array([14, 2, 5.0]) * (1 - a[..., None])
    pm = np.dstack([col * full[..., None], full * 255])
    small = np.stack([np.asarray(Image.fromarray(pm[..., c].astype('float32'), 'F').resize((w, h), Image.BOX)) for c in range(4)], 2)
    al = np.maximum(small[..., 3:] / 255, 1e-3)
    put('gui/cutscene/flesh_amalgam_title.png', np.dstack([small[..., :3] / al, small[..., 3]]))


flora.TEXTS = {
    'entity.otherside.flesh_amalgam': ('Amálgama de Carne', 'Flesh Amalgam'),
    'entity.otherside.blood_clot': ('Coágulo de Sangue', 'Blood Clot'),
    'item.otherside.flesh_amalgam_spawn_egg': ('Ovo Gerador de Amálgama de Carne', 'Flesh Amalgam Spawn Egg'),
    'item.otherside.flesh_tentacle': ('Tentáculo de Carne', 'Flesh Tentacle'),
    'cutscene.otherside.flesh_amalgam.subtitle': ('O que comeu tudo que havia no tanque', 'What ate all there was in the tank'),
}
for name, (pt, en, _) in SOUNDS.items():
    whole = pt[0].isupper()
    flora.TEXTS['subtitles.otherside.flesh_amalgam.' + name] = (pt if whole else 'Amálgama de Carne ' + pt, en if whole else 'Flesh Amalgam ' + en)


def main():
    path = os.path.join(A, 'sounds.json')
    s = open(path, encoding='utf-8', newline='').read()
    nl = '\r\n' if '\r\n' in s else '\n'
    data = json.loads(s)
    for name, (_, _, sounds) in SOUNDS.items():
        data['flesh_amalgam.' + name] = {'subtitle': 'subtitles.otherside.flesh_amalgam.' + name, 'sounds': sounds}
    data['music.flesh_amalgam'] = {'sounds': [{'name': 'otherside:music/flesh_amalgam_intro', 'stream': True}]}
    with open(path, 'w', encoding='utf-8', newline='') as f:
        f.write((json.dumps(data, indent=2, ensure_ascii=False) + ('\n' if s.endswith('\n') else '')).replace('\n', nl))
    write(os.path.join(D, 'loot_table', 'entities', 'flesh_amalgam.json'), {'type': 'minecraft:entity', 'pools': [
        {'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': 'otherside:flesh_tentacle', 'functions': [{'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': 2, 'max': 4}}]}]},
        drop('minecraft:beef', 8, 14, 3), drop('minecraft:rotten_flesh', 10, 18, 3), drop('minecraft:bone', 8, 14, 3)]})
    write(os.path.join(A, 'models', 'item', 'flesh_amalgam_spawn_egg.json'), {'parent': 'minecraft:item/template_spawn_egg'})
    write(os.path.join(A, 'models', 'item', 'flesh_tentacle.json'), {'parent': 'minecraft:item/generated', 'textures': {'layer0': 'otherside:item/flesh_tentacle'}})
    flora.texts()
    splats()
    clot()
    bar()
    title()
    print('done')


if __name__ == '__main__':
    main()
