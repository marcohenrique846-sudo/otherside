#!/usr/bin/env python3
"""1.104.0: the pieces of the Ancient Blade's health bar, cut from Marco's sheet (assets/LaminaAncestralReferencia.webp, which has
its own transparency): the engraved frame with the groove emptied, its gems put out and the red light and sparks taken off it; the
gems lit; the sword of the medallion, its ring of runes and its swirl each apart (made whole where the sword hid them, so they can
turn); the dial behind the point, made whole; the burning energy as a strip that runs on without a seam, and its bright end.
No text: neither the title nor the percentage. What is drawn still is written at six sizes, so that one texel is one pixel of the
screen whatever the GUI scale. The places are used by client/cutscene/AncientBladeBossBar (canvas pixels: the sheet's less X0, Y0).
Run at the root: python tools/ancient_bar_1104.py [sheet]"""
import os
import sys
from collections import deque

import numpy as np
from PIL import Image, ImageDraw, ImageFilter

OUT = 'src/main/resources/assets/otherside/textures/gui/ancient_bar/'
X0, Y0, W, H = 54, 84, 1240, 272
SIZES = {100: 1.0, 75: 0.75, 62: 0.625, 50: 0.5, 38: 0.375, 25: 0.25}
MED = (194.5, 218.0)                                   # the medallion's middle (sheet)
DIAL = (1173.3, 218.3)
GROOVE = (198, 238)                                    # rows of the burning energy
# the gems: middle, half width, half height
GEMS = [(672.5, 173.5, 24, 30), (672.5, 264.5, 24, 30), (473, 241, 14, 17), (869.5, 241.5, 14, 17.5), (986.5, 175.5, 14.5, 17), (986.5, 260.5, 14.5, 17.5)]
MED_GEMS = [(194.5, 121, 9, 12), (291, 218, 12, 9), (194.5, 314, 9, 12), (98, 218, 12, 9)]
SWORD = [(137, 279), (139, 270), (146, 258), (159, 244), (171, 230), (185, 214), (191, 208), (190, 201), (198, 200), (203, 195), (207, 192), (194, 190), (194, 178), (207, 178), (208, 185),
         (213, 187), (220, 187), (236, 172), (237, 160), (252, 160), (252, 177), (243, 178), (227, 194), (226, 202), (231, 207), (237, 207), (237, 221), (224, 221), (223, 213), (218, 210), (216, 225),
         (206, 228), (197, 236), (186, 248), (172, 261), (156, 271), (141, 279)]


def polygon(points, shape, soft=0.0):
    k = 4
    im = Image.new('L', (shape[1] * k, shape[0] * k))
    ImageDraw.Draw(im).polygon([(x * k, y * k) for x, y in points], fill=255)
    im = im.resize((shape[1], shape[0]), Image.BOX)
    if soft:
        im = im.filter(ImageFilter.GaussianBlur(soft))
    return np.asarray(im).astype(float) / 255


def diamond(shape, g, grow=0.0):
    x, y, a, b = g
    return polygon([(x, y - b - grow), (x + a + grow, y), (x, y + b + grow), (x - a - grow, y)], shape)


def smooth(a, b, x):
    t = np.clip((x - a) / (b - a), 0, 1)
    return t * t * (3 - 2 * t)


def joined(alpha, seed):
    """What hangs together with the pixel {@code seed} (sparks and dots that float free are left out)."""
    solid = alpha > 0.12
    seen = np.zeros_like(solid)
    q = deque([seed])
    while q:
        y, x = q.popleft()
        if 0 <= y < solid.shape[0] and 0 <= x < solid.shape[1] and solid[y, x] and not seen[y, x]:
            seen[y, x] = True
            q.extend(((y + 1, x), (y - 1, x), (y, x + 1), (y, x - 1)))
    grown = np.asarray(Image.fromarray((seen * 255).astype(np.uint8)).filter(ImageFilter.MaxFilter(3))) > 0
    return grown


def sample(im, x, y):
    """Bilinear."""
    h, w = im.shape[:2]
    x, y = np.clip(x, 0, w - 1.001), np.clip(y, 0, h - 1.001)
    ix, iy = x.astype(int), y.astype(int)
    fx, fy = (x - ix)[..., None], (y - iy)[..., None]
    return (im[iy, ix] * (1 - fx) + im[iy, ix + 1] * fx) * (1 - fy) + (im[iy + 1, ix] * (1 - fx) + im[iy + 1, ix + 1] * fx) * fy


# What is only ever added to the picture: saved opaque, on black (the game's shader throws away whatever is less than a tenth opaque,
# which would cut a soft light to a disc).
ADDED = {'ring', 'swirl', 'warm', 'veins', 'burst', 'glow', 'star'}


def save(name, rgb, alpha, sizes=True, blur=False):
    """{@code rgb} 0..255, {@code alpha} 0..1; made smaller with the colours weighed by their alpha, so no edge turns dark or pale."""
    rgb, alpha = np.clip(rgb, 0, 255), np.clip(alpha, 0, 1)
    h, w = alpha.shape
    for label, k in (SIZES.items() if sizes else {'': 1.0}.items()):
        if k == 1.0:
            out, a = rgb, alpha
        else:
            size = (round(w * k), round(h * k))
            planes = [np.asarray(Image.fromarray(p.astype(np.float32)).resize(size, Image.LANCZOS)) for p in (*(rgb[..., i] * alpha for i in range(3)), alpha)]
            a = np.clip(planes[3], 0, 1)
            out = np.clip(np.dstack(planes[:3]) / np.maximum(a, 1e-3)[..., None], 0, 255)
        a8 = np.round(a * 255)
        a8[a8 < 3] = 0
        out = np.where(a8[..., None] > 0, out, 0)
        if name in ADDED:
            out, a8 = out * a[..., None], np.full_like(a8, 255)
        path = OUT + name + ('_%s' % label if label else '') + '.png'
        Image.fromarray(np.dstack([np.round(out), a8]).astype(np.uint8), 'RGBA').save(path, optimize=True)
        if blur:
            with open(path + '.mcmeta', 'w', newline='\n') as f:
                f.write('{\n  "texture": {\n    "blur": true\n  }\n}\n')


def light(rgb):
    """For what is added: the alpha carries the strength, the colour stays pure."""
    top = np.maximum(rgb.max(2), 1e-3)
    return rgb / top[..., None] * 255, np.clip(top / 255, 0, 1)


def main(path):
    sheet = np.asarray(Image.open(path).convert('RGBA')).astype(float)
    rgb, alpha = sheet[..., :3].copy(), sheet[..., 3] / 255
    shape = alpha.shape
    yy, xx = np.mgrid[0:shape[0], 0:shape[1]]
    cx, cy = xx + 0.5, yy + 0.5
    os.makedirs(OUT, exist_ok=True)

    def cut(a):
        return a[Y0:Y0 + H, X0:X0 + W]

    # --- the frame: what belongs to it
    own = alpha.copy()
    own[(cy < 138) & (cx > 320)] = 0
    gem = np.zeros(shape)
    for g in GEMS:
        gem = np.maximum(gem, diamond(shape, g, 1.0))
    spike = diamond(shape, (291, 218, 32.5, 21), 0.8) * (cx > 296)        # (the medallion's point that lies on the groove)
    gem = np.maximum(gem, spike)
    bare = ((cx > 815) & (cx < 1160)) & ((cy < 172.6) | (cy > 263.4)) & (gem < 0.5)
    own[bare] = 0
    for g in GEMS[4:]:  # (the red haze round them)
        x, y, a, b = g
        near = (np.abs(cx - x) < 20) & (np.abs(cy - y) < 24) & ((cy < 172.6) | (cy > 263.4))
        own[near] = (alpha * diamond(shape, g, 0.5))[near]
    point = polygon([(1100, 172.4), (1167, 172.4), (1180, 168), (1189.5, 157), (1192, 157), (1207, 186), (1214.5, 185), (1226, 199), (1229, 197), (1252, 217), (1252, 220), (1230, 239), (1226, 238),
                     (1215, 252), (1207, 252), (1191.5, 281.5), (1189, 281.5), (1178, 268), (1167, 263.6), (1100, 263.6)], shape)
    own[cx > 1120] = (own * (point > 0.3))[cx > 1120]
    own *= joined(own, (218, 1150)) | (cx < 320)

    # --- the red light off the metal: its red is brought down to what gold or steel has
    r, g, b = rgb[..., 0], rgb[..., 1], rgb[..., 2]
    base = rgb.copy()
    metal = (cx > 300) & (cx < 1165) & (gem < 0.5) & (cy > 170) & (cy < 266)
    excess = np.clip((r - g) - 1.25 * np.clip(g - b, 0, None) - 6, 0, None) * metal
    base[..., 0] -= excess
    # sparks and the plume of the edge: each row goes on as it is beside them
    lum = base.max(2)
    for y in list(range(172, 198)) + list(range(238, 264)):
        for x0, x1, s0, s1 in ((842, 908, 900, 912), (1012, 1040, 1046, 1060)):
            tone = np.median(base[y, s0:s1], axis=0)
            row = slice(x0, x1)
            bad = ((excess[y, row] > (26 if x0 < 1000 else 90)) | (lum[y, row] > tone.max() + (46 if x0 < 1000 else 130))) & (gem[y, row] < 0.5)
            bad = np.convolve(bad, np.ones(5), 'same') > 0
            bad &= gem[y, row] < 0.5
            base[y, row] = np.where(bad[:, None], tone, base[y, row])
    # the groove, empty: as it is at the right
    for y in range(GROOVE[0] - 1, GROOVE[1] + 1):
        tone = np.median(rgb[y, 1118:1160], axis=0)
        part = (xx[y] >= 300) & (xx[y] < 1165) & (gem[y] < 0.5)
        base[y] = np.where(part[:, None], tone, base[y])
    frame = base.copy()
    frame_a = own.copy()

    # --- the gems, put out: dark glass, with what is left of their light
    lit = np.zeros(shape)
    for n, g in enumerate(GEMS):
        x, y, a, b_ = g
        core = diamond(shape, (x, y, a * (0.50 if n < 2 else 0.62), b_ * (0.50 if n < 2 else 0.62)))
        v = rgb.max(2, keepdims=True)
        dark = np.array([0.34, 0.13, 0.15]) * v * 0.8 + np.array([12, 6, 8])
        frame = frame * (1 - core[..., None]) + dark * core[..., None]
        lit = np.maximum(lit, diamond(shape, g, 0.6 if n > 1 else -1))
    for g in MED_GEMS:
        core = diamond(shape, g)
        frame = frame * (1 - 0.42 * core[..., None])
        lit = np.maximum(lit, diamond(shape, g, 1.0))

    # --- the medallion's inside: an empty dark glass, then the ring, the swirl and the sword apart
    dx, dy = cx - MED[0], cy - MED[1]
    rad = np.hypot(dx, dy)
    sword = polygon(SWORD, shape)
    halo = polygon(SWORD, shape, 7.0)
    disc = smooth(84.5, 82.5, rad)
    # (smoky in the middle, near black by the rim)
    glass = np.dstack([np.interp(rad, (0, 22, 44, 62, 76, 90), t) for t in ((74, 66, 48, 33, 20, 15), (72, 65, 50, 36, 25, 20), (79, 72, 58, 45, 34, 28))])
    # (the cool light of the upper left and the warm one of the lower right)
    side = np.clip((dx + dy) / 90, -1, 1)[..., None]
    glass = glass + np.clip(-side, 0, 1) * np.array([-3, 8, 9]) + np.clip(side, 0, 1) * np.array([5, -3, -7])
    spikes = np.zeros(shape)  # (the points of the rim that reach over the glass stay)
    for px, py, qx, qy in ((194.5, 147, 21, 26), (269, 218, 26, 21), (194.5, 290, 21, 26), (120.5, 218, 26, 21)):
        ux, uy = np.sign(194.5 - px) if px != 194.5 else 0, np.sign(218 - py) if py != 218 else 0
        if ux == 0:
            spikes = np.maximum(spikes, polygon([(px, py + uy), (px - 24, py - uy * 28), (px + 24, py - uy * 28)], shape))
        else:
            spikes = np.maximum(spikes, polygon([(px + ux, py), (px - ux * 28, py - 24), (px - ux * 28, py + 24)], shape))
    inner = disc * (1 - spikes)
    over = np.clip(rgb - glass, 0, None)
    frame = frame * (1 - inner[..., None]) + glass * inner[..., None]

    # the ring: the two quarters the sword leaves free, each twice
    size = 148
    gy, gx = np.mgrid[0:size, 0:size] + 0.5
    gx, gy = gx - size / 2, gy - size / 2
    gr, ga = np.hypot(gx, gy), np.degrees(np.arctan2(gy, gx)) % 360   # 0 east, 90 south
    warmth = np.clip((over[..., 0] - over[..., 2] + 6) / 40, 0, 1)
    ring = np.zeros((size, size, 3))
    weight = np.zeros((size, size, 1))
    for middle, turns in ((225, (0, 90)), (45, (0, 90))):              # north-west, south-east
        for turn in turns:
            a = np.radians(ga - turn)
            got = sample(over * warmth[..., None], MED[0] + np.cos(a) * gr - 0.5, MED[1] + np.sin(a) * gr - 0.5)
            off = np.abs((ga - turn - middle + 180) % 360 - 180)
            k = smooth(47.5, 42.5, off)[..., None]
            ring += got * k
            weight += k
    ring = ring / np.maximum(weight, 1e-3)
    ring *= (smooth(36, 42, gr) * smooth(73, 67, gr))[..., None]
    c, a = light(np.clip(ring * 1.12 - 5, 0, 255))
    save('ring', c, a, blur=True)
    swirl = sample(over * (1 - sword[..., None]) * (1 - np.clip(halo * 2.2, 0, 1))[..., None], MED[0] + gx - 0.5, MED[1] + gy - 0.5)
    gold = np.clip((swirl[..., 0] - swirl[..., 2]) / 60, 0, 1)
    swirl = swirl + np.rot90(swirl * gold[..., None], 2, (0, 1))       # (the half behind the sword)
    swirl *= (smooth(38, 34, gr) * np.clip(gold + np.rot90(gold, 2), 0, 1))[..., None]
    c, a = light(np.clip(swirl * 0.95 - 14, 0, 255))
    save('swirl', c, a, blur=True)
    save('sword', cut(rgb)[40:232, 40:240], cut(sword)[40:232, 40:240])

    save('frame', cut(frame), cut(frame_a))
    front = np.maximum(diamond(shape, GEMS[2], 0.6), diamond(shape, GEMS[3], 0.6))
    front = np.maximum(front, spike)
    save('front', cut(frame), cut(front * own))
    save('lit', cut(rgb), cut(lit * own))

    # the red light on the metal, where its life burns under it: what was taken off it
    warm = np.zeros_like(rgb)
    rows = ((cy > 173) & (cy < 197.5)) | ((cy > 238.5) & (cy < 263))
    warm[..., 0] = excess * rows * (cx > 320) * (cx < 1012)
    warm[..., 1] = warm[..., 0] * 0.16
    warm[..., 2] = warm[..., 0] * 0.14
    strip = np.percentile(warm[:, 330:1000], 62, axis=1)
    c, a = light(np.repeat(strip[172:264, None, :], 8, axis=1))
    save('warm', c, a, sizes=False, blur=True)

    # --- the energy: a stretch of it whose ends melt into each other
    y0, y1 = GROOVE
    a0, a1, melt = 489, 838, 62
    part = rgb[y0:y1, a0:a1].copy()
    for y in (0, 1, 2, 3, 4, 35, 36, 37, 38, 39):                      # (the great gems' points)
        s0, s1 = 655 - a0, 690 - a0
        k = np.linspace(0, 1, s1 - s0)[:, None]
        part[y, s0:s1] = part[y, s0 - 3:s0].mean(0) * (1 - k) + part[y, s1:s1 + 3].mean(0) * k
    n = a1 - a0 - melt
    k = smooth(0, melt, np.arange(melt) + 0.5)[None, :, None]
    tile = part[:, :n].copy()
    tile[:, :melt] = part[:, :melt] * k + part[:, n:n + melt] * (1 - k)
    tile = np.asarray(Image.fromarray(tile.astype(np.uint8)).resize((288, 40), Image.LANCZOS)).astype(float)
    save('energy', tile, np.ones(tile.shape[:2]), sizes=False, blur=True)
    calm = np.percentile(tile, 45, axis=1, keepdims=True)
    c, a = light(np.clip(tile - calm, 0, None) * 1.1)
    save('veins', c, a, sizes=False, blur=True)

    # its end: the last stretch before the edge, and the light that leaps past it
    e0, e1 = 884, 1026
    head = rgb[y0:y1, e0:e1].copy()
    save('head', head, np.repeat(smooth(0, 74, np.arange(e1 - e0) + 0.5)[None, :], y1 - y0, axis=0), sizes=False, blur=True)
    u0, u1, v0, v1 = 980, 1072, 172, 264
    burst = rgb[v0:v1, u0:u1] * alpha[v0:v1, u0:u1, None]
    still = base[v0:v1, 1090:1091].repeat(u1 - u0, axis=1)
    burst = np.clip(burst - still - 8, 0, None)
    bx, by = np.arange(u0, u1) + 0.5, (np.arange(v0, v1) + 0.5)[:, None]
    keep = smooth(1002, 1020, bx)[None, :] * smooth(1070, 1046, bx)[None, :] * smooth(188, 199, by) * smooth(248, 237, by)
    calm = np.clip((burst[..., 0] - 90) / 90, 0, 1) ** 0.5
    c, a = light(burst * (keep * np.clip(calm + smooth(1027, 1029, bx)[None, :], 0, 1))[..., None])
    save('burst', c, a, sizes=False, blur=True)

    # --- the dial: its right half is free of the frame; the left is that half turned about
    size = 236
    gy, gx = np.mgrid[0:size, 0:size] + 0.5
    gx, gy = gx - size / 2, gy - size / 2
    pre = np.dstack([rgb * alpha[..., None], alpha * 255]) * (1 - (point > 0))[..., None]
    east = sample(pre, DIAL[0] + gx - 0.5, DIAL[1] + gy - 0.5)
    west = sample(pre, DIAL[0] - gx - 0.5, DIAL[1] - gy - 0.5)
    k = smooth(-1.5, 1.5, gx)[..., None]
    whole = east * k + west * (1 - k)
    gr = np.hypot(gx, gy)
    whole *= (smooth(60, 64, gr) * smooth(117, 114, gr))[..., None]
    a = whole[..., 3] / 255
    save('dial', whole[..., :3] / np.maximum(a, 1e-3)[..., None], a, blur=True)

    # soft lights
    gy, gx = np.mgrid[0:64, 0:64] - 31.5
    d = np.clip(1 - np.hypot(gx, gy) / 31.5, 0, 1)
    save('glow', np.full((64, 64, 3), 255.0), d ** 2.2, sizes=False, blur=True)
    star = np.clip(1 - np.abs(gx) / 31.5, 0, 1) ** 2 * np.exp(-np.abs(gy) / 1.6) + np.clip(1 - np.abs(gy) / 31.5, 0, 1) ** 2 * np.exp(-np.abs(gx) / 1.6) + d ** 6
    save('star', np.full((64, 64, 3), 255.0), np.clip(star, 0, 1), sizes=False, blur=True)
    print('canvas', W, H, 'gems', [(g[0] - X0, g[1] - Y0) for g in GEMS])


if __name__ == '__main__':
    main(sys.argv[1] if len(sys.argv) > 1 else 'F:/Mod/assets/LaminaAncestralReferencia.webp')
