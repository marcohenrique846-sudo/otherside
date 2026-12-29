"""1.99.0: the Dune Guardian's health bar and her title card. The bar is cut from Marco's picture (F:/Mod/assets/Imagens/BarraEgipcia.png):
the frame (its lettering wiped off, its groove open), the two medallions and an orb; what moves (molten gold, sand) is drawn here.
Writes textures/gui/dune_bar/*.png and textures/gui/cutscene/dune_guardian_title.png. Places in it are {@code DuneBossBar}'s.
Run at the root: python tools/dune_199_assets.py [texts]"""
import json
import os
import sys

import numpy as np
from PIL import Image, ImageDraw, ImageFilter, ImageFont



class ndimage:
    """The few filters needed, on numpy alone."""

    @staticmethod
    def gaussian_filter(a, sigma, mode='nearest'):
        a = np.asarray(a, float)
        sigma = sigma if isinstance(sigma, tuple) else (sigma,) * min(a.ndim, 2)
        for axis, s in enumerate(sigma):
            if s > 0:
                r = max(1, int(s * 3 + 0.5))
                k = np.exp(-0.5 * (np.arange(-r, r + 1) / s) ** 2)
                k /= k.sum()
                pad = [(0, 0)] * a.ndim
                pad[axis] = (r, r)
                b = np.pad(a, pad, mode='wrap' if mode == 'wrap' else 'edge')
                n = a.shape[axis]
                a = sum(k[i] * np.take(b, np.arange(i, i + n), axis=axis) for i in range(2 * r + 1))
        return a

    @staticmethod
    def spread(mask, turns):
        for _ in range(turns):
            b = np.pad(mask, 1)
            mask = b[1:-1, 1:-1] | b[:-2, 1:-1] | b[2:, 1:-1] | b[1:-1, :-2] | b[1:-1, 2:]
        return mask

    @staticmethod
    def sample(a, y, x):
        """The value between four neighbours, going round."""
        h, w = a.shape
        y0, x0 = np.floor(y).astype(int), np.floor(x).astype(int)
        fy, fx = y - y0, x - x0
        at = lambda j, i: a[j % h, i % w]
        return (at(y0, x0) * (1 - fx) + at(y0, x0 + 1) * fx) * (1 - fy) + (at(y0 + 1, x0) * (1 - fx) + at(y0 + 1, x0 + 1) * fx) * fy


SRC = 'F:/Mod/assets/Imagens/BarraEgipcia.png'
OUT = 'src/main/resources/assets/otherside/textures/gui/'
FONT = 'C:/Windows/Fonts/palab.ttf'
# the part of the picture that is the bar
X0, Y0, X1, Y1 = 56, 232, 1286, 496
S = 4

LEFT = [(350, 13), (372, 60), (385, 105), (410, 104), (425, 60), (443, 13), (463, 60), (471, 112), (468, 136), (520, 143), (575, 170), (630, 238), (604, 262), (632, 300), (660, 300),
        (702, 236), (728, 187), (744, 215), (741, 235), (759, 233), (758, 262), (770, 265), (767, 300), (770, 322), (757, 345), (754, 370), (741, 387), (744, 410), (718, 430),
        (720, 450), (692, 462), (692, 480), (657, 492), (647, 511), (640, 560), (596, 577), (615, 622), (578, 667), (540, 682), (500, 706), (446, 717), (454, 746), (406, 771),
        (394, 771), (339, 742), (346, 714), (262, 690), (222, 664), (180, 622), (206, 600), (168, 552), (156, 512), (128, 512), (123, 490), (93, 481), (96, 462), (66, 449), (70, 425),
        (43, 406), (53, 381), (26, 346), (40, 330), (23, 292), (43, 290), (36, 250), (60, 253), (58, 214), (70, 187), (97, 235), (122, 284), (158, 306), (165, 285), (190, 260),
        (165, 238), (230, 168), (290, 142), (329, 133), (323, 113), (330, 70)]
RIGHT = [(808, 124), (846, 138), (868, 180), (860, 214), (890, 206), (926, 224), (932, 162), (951, 190), (964, 175), (985, 200), (1001, 213), (1002, 240), (1019, 264), (1012, 290), (1020, 320),
         (1006, 345), (1010, 370), (987, 390), (987, 420), (962, 430), (957, 460), (937, 480), (919, 550), (812, 640), (699, 556), (674, 480), (648, 430), (638, 400), (618, 390),
         (613, 350), (603, 335), (606, 300), (598, 275), (609, 255), (606, 235), (628, 218), (638, 184), (659, 195), (690, 161), (697, 200), (694, 215), (746, 196), (748, 170), (757, 146), (778, 128)]
PLATE = [(262, 330), (290, 310), (312, 303), (345, 313), (360, 298), (388, 262), (394, 252), (948, 252), (960, 262), (984, 294), (1012, 311), (1110, 308), (1135, 300), (1160, 320), (1180, 455), (1020, 456), (1008, 452),
         (1004, 441), (915, 438), (402, 438), (388, 440), (366, 455), (262, 454), (236, 430)]
ORBS = [(1031, 333), (1067, 333), (1102.5, 333)]
NOTCH = [369, 520, 671.5, 823, 975]
GROOVE = (296, 361.5, 1137, 403.5)


def mask(points, soft=0.6):
    m = Image.new('L', ((X1 - X0) * S, (Y1 - Y0) * S))
    ImageDraw.Draw(m).polygon([((x - X0) * S, (y - Y0) * S) for x, y in points], fill=255)
    return m.resize((X1 - X0, Y1 - Y0), Image.BOX).filter(ImageFilter.GaussianBlur(soft))


def arr(m):
    return np.asarray(m, float) / 255.0


def wipe(rgb, hole, turns=260):
    """What is in the hole flows in from round it, then is given the grain of stone."""
    out = rgb.copy()
    known = ~hole
    # first from the nearest known row by row, so that the flow need not go far
    left = hole.copy()
    while left.any():
        w = (~left).astype(float)[..., None]
        num = ndimage.gaussian_filter(out * w, 1.0)
        den = ndimage.gaussian_filter(np.repeat(w, 3, axis=2), 1.0)
        ready = left & (den[..., 0] > 0.02)
        out[ready] = (num / np.maximum(den, 1e-6))[ready]
        left &= ~ready
    for _ in range(turns // 10):
        out[hole] = ndimage.gaussian_filter(out, 1.6)[hole]
    rough = ndimage.gaussian_filter(np.random.default_rng(7).normal(0, 1, hole.shape), 0.8)
    out[hole] += (rough / rough.std() * 3.5)[hole][:, None]
    assert known.any()
    return out


def save(name, rgb, a):
    im = np.dstack([np.clip(rgb, 0, 255), np.clip(a, 0, 1) * 255]).astype('uint8')
    path = OUT + name
    os.makedirs(os.path.dirname(path), exist_ok=True)
    Image.fromarray(im, 'RGBA').save(path)


def cut():
    whole = np.asarray(Image.open(SRC).convert('RGB').crop((X0, Y0, X1, Y1)), float)
    h, w = whole.shape[:2]
    yy, xx = np.mgrid[0:h, 0:w]
    lum = whole.mean(axis=2)
    # the letters: brighter than the panel they stand on, and their shadows
    letters = np.zeros((h, w), bool)
    box = (slice(286 - Y0, 337 - Y0), slice(408 - X0, 938 - X0))
    panel = np.median(lum[box], axis=1, keepdims=True)
    letters[box] = np.abs(lum[box] - np.minimum(panel, 62)) > 13
    letters = ndimage.spread(letters, 3)
    letters &= (yy >= 284 - Y0) & (yy < 338 - Y0) & (xx > 404 - X0) & (xx < 942 - X0)
    frame = wipe(whole, letters)
    left, right = mask([(55 + x / 3, 235 + y / 3) for x, y in LEFT]), mask([(900 + x / 2.692, 235 + y / 2.692) for x, y in RIGHT])
    plate = arr(mask(PLATE, 0.8))
    # the groove is open, but for the teeth over and under it
    gx0, gy0, gx1, gy1 = GROOVE
    g = Image.new('L', (w * S, h * S))
    d = ImageDraw.Draw(g)
    p = lambda x, y: ((x - X0) * S, (y - Y0) * S)
    d.polygon([p(250, gy0), p(1104, gy0), p(1137, gy0 + 1), p(1137, 391), p(1125, gy1), p(250, gy1)], fill=255)
    for x in NOTCH:
        d.polygon([p(x - 13, gy0 - 1), p(x + 13, gy0 - 1), p(x, 375)], fill=0)
        d.polygon([p(x - 12, gy1 + 1), p(x + 12, gy1 + 1), p(x, 392.5)], fill=0)
    groove = arr(g.resize((w, h), Image.BOX))
    # the orbs: their light on its own, their sockets dark
    orb = None
    for ox, oy in ORBS:
        r = np.hypot(xx - (ox - X0), yy - (oy - Y0))
        inside = np.clip(10.6 - r, 0, 1)
        if orb is None:
            cx, cy = int(round(ox - X0)), int(round(oy - Y0))
            orb = (whole[cy - 14:cy + 14, cx - 14:cx + 14].copy(), inside[cy - 14:cy + 14, cx - 14:cx + 14].copy())
        dark = np.stack([26 + 16 * np.clip((yy - oy + Y0) / 10, -1, 1), 14 + 8 * np.clip((yy - oy + Y0) / 10, -1, 1), np.full((h, w), 14.0)], axis=2)
        frame = frame * (1 - inside[..., None]) + dark * inside[..., None]
    # (what the medallions covered of the plate stays dark behind them)
    save('dune_bar/frame.png', frame, plate * (1 - groove))
    save('dune_bar/orb.png', *orb)
    l, r = arr(left), arr(right)
    save('dune_bar/anubis.png', whole[:, :260], l[:, :260])
    save('dune_bar/scarab.png', whole[:, w - 172:], r[:, w - 172:])


def tiled(w, h, cells, seed):
    """Smooth noise that repeats both ways."""
    r = np.random.default_rng(seed)
    out = np.zeros((h, w))
    amp = 1.0
    yy, xx = np.mgrid[0:h, 0:w].astype(float)
    ease = lambda v: np.floor(v) + (v % 1) ** 2 * (3 - 2 * (v % 1))
    for cx, cy in cells:
        out += amp * ndimage.sample(r.random((cy, cx)), ease(yy / h * cy), ease(xx / w * cx))
        amp *= 0.55
    return (out - out.min()) / (out.max() - out.min())


def moving():
    # molten gold: bright threads in a slow glow
    w, h = 256, 64
    a, b = tiled(w, h, [(5, 2), (10, 4), (20, 8), (40, 16)], 3), tiled(w, h, [(4, 2), (8, 4), (16, 8)], 9)
    yy, xx = np.mgrid[0:h, 0:w]
    warp = ndimage.sample(a, yy + b * 26, xx + a * 40)
    thread = np.exp(-np.abs(warp - 0.5) * 26)
    wide = np.exp(-np.abs(warp - 0.5) * 7)
    light = np.clip(thread * 0.85 + wide * 0.35, 0, 1)
    rgb = np.dstack([np.full((h, w), 255.0), 190 + 60 * thread, 90 + 130 * thread])
    save('dune_bar/molten.png', rgb, light)
    # sand on the wind: long streaks of grains (v runs across the ribbon)
    w, h = 256, 64
    r = np.random.default_rng(4)
    long = ndimage.gaussian_filter(r.random((h, w)), (0.7, 14), mode='wrap')
    long = (long - long.min()) / (long.max() - long.min())
    grains = (r.random((h, w)) > 0.965) * r.random((h, w))
    grains = ndimage.gaussian_filter(grains, (0.45, 0.7), mode='wrap') * 2.6
    across = np.exp(-((np.linspace(-1, 1, h)) / 0.42) ** 2)[:, None]
    body = np.clip((long - 0.35) * 1.5, 0, 1) * across
    alpha = np.clip(body * 0.75 + grains * (0.25 + across), 0, 1) * np.clip(1.15 - np.abs(np.linspace(-1, 1, h))[:, None], 0, 1)
    save('dune_bar/sand.png', np.dstack([np.full((h, w), 232.0) + 20 * long, 190 + 40 * long, 122 + 50 * long]), alpha)
    # a soft light
    n = 64
    yy, xx = np.mgrid[0:n, 0:n]
    d = np.hypot(xx - n / 2 + 0.5, yy - n / 2 + 0.5) / (n / 2)
    save('dune_bar/glow.png', np.full((n, n, 3), 255.0), np.clip(1 - d, 0, 1) ** 2.2)


def lettering(lines, w, h, path, deep):
    """Words of gold, lit from above, cut into bronze: lines of (text, size, middle y)."""
    k = 4
    m = Image.new('L', (w * k, h * k))
    d = ImageDraw.Draw(m)
    for text, size, y in lines:
        # small capitals, like the picture's
        x, run = 0, []
        for word in text.split(' '):
            for i, c in enumerate(word):
                f = ImageFont.truetype(FONT, int((size if (i == 0 and word[0].isupper()) or c.isdigit() else size * 0.8) * k))
                run.append((c.upper(), f, x))
                x += f.getlength(c.upper()) + size * 0.035 * k
            x += size * 0.3 * k
        x -= size * 0.3 * k
        squeeze = min(1.0, (w - 8) * k / x)
        base = int((y + size * 0.36) * k)
        line = Image.new('L', (int(x) + 40, h * k))
        ld = ImageDraw.Draw(line)
        for c, f, at in run:
            ld.text((at + 10, base), c, font=f, fill=255, anchor='ls')
        line = line.resize((int(line.width * squeeze), h * k), Image.LANCZOS)
        m.paste(255, (int((w * k - line.width) / 2), 0), line)
    a = np.asarray(m, float) / 255
    hh, ww = a.shape
    inner = ndimage.gaussian_filter(a, deep * k * 0.5)
    gy, gx = np.gradient(inner)
    light = np.clip(0.5 + (gy * 0.8 + gx * 0.5) * deep * k * 1.6, 0, 1)
    tone = np.array([[58, 26, 10], [150, 84, 22], [226, 158, 52], [252, 218, 116], [255, 250, 214]], float)
    pos = np.clip(light * 0.8 + 0.12 + 0.1 * np.sin(np.arange(hh) / hh * 3.1)[:, None], 0, 1) * 4
    i = np.clip(pos.astype(int), 0, 3)
    f = (pos - i)[..., None]
    rgb = tone[i] * (1 - f) + tone[i + 1] * f
    grain = ndimage.gaussian_filter(np.random.default_rng(2).normal(0, 1, (hh, ww)), k * 0.6)
    rgb += (grain / grain.std() * 6)[..., None]
    edge = np.clip(ndimage.gaussian_filter(a, k * deep * 0.35) * 3.2, 0, 1)
    shade = np.clip(ndimage.gaussian_filter(np.roll(a, int(k * deep * 0.8), 0), k * deep) * 1.6, 0, 1) * 0.85
    full = np.maximum(np.maximum(a, edge), shade)
    rgb = rgb * a[..., None] + np.array([40, 18, 8.0]) * (1 - a[..., None])
    pm = np.dstack([rgb * full[..., None], full * 255])
    im = np.stack([np.asarray(Image.fromarray(pm[..., c].astype('float32'), 'F').resize((w, h), Image.BOX)) for c in range(4)], axis=2)
    al = im[..., 3] / 255
    save(path, im[..., :3] / np.maximum(al, 1e-3)[..., None], al)


TEXTS = {  # (English, Portuguese)
    'block.otherside.sun_throne': ('Sun Throne', 'Trono do Sol'),
    'block.otherside.dune_bricks': ('Dune Bricks', 'Tijolos das Dunas'),
    'block.otherside.dune_glyphs': ('Dune Glyphs', 'Hieróglifos das Dunas'),
    'block.otherside.dune_trim': ('Lotus Frieze', 'Friso de Lótus'),
    'block.otherside.dune_tile': ('Dune Tile', 'Ladrilho das Dunas'),
    'block.otherside.dune_pillar': ('Dune Pillar', 'Pilar das Dunas'),
    'block.otherside.dune_lamp': ('Sun Lamp', 'Lâmpada do Sol'),
    'message.otherside.throne_empty': ('The throne is empty. The Dune Guardian has fallen, and will not return.', 'O trono está vazio. A Guardiã das Areias caiu, e não volta.'),
    'message.otherside.pyramid_guarded': ('The pyramid will not yield while the Dune Guardian lives.', 'A pirâmide não cede enquanto a Guardiã das Areias viver.'),
    'message.otherside.guardian_enraged': ('The Dune Guardian burns with the sun!', 'A Guardiã das Areias arde com o sol!'),
    'mission.otherside.dune_guardian.hint': ('She sleeps on her throne in the great hall of the Pyramid of the Sun, in the desert.', 'Ela dorme no trono do grande salão da Pirâmide do Sol, no deserto.'),
    'cutscene.otherside.dune_guardian.subtitle': ('Sovereign of the Golden Tomb', 'A Soberana da Tumba Dourada'),
    'bossbar.otherside.lettering': ('en', 'pt'),
}
GONE = ['block.otherside.dune_altar', 'message.otherside.altar_awakened', 'message.otherside.altar_dormant', 'message.otherside.altar_busy']
# in Portuguese she is "ela"
HER = [('Guardião das Dunas', 'Guardião das Areias'), ('O Guardião das Areias', 'A Guardiã das Areias'), ('o Guardião das Areias', 'a Guardiã das Areias'), ('do Guardião das Areias', 'da Guardiã das Areias'),
       ('ao Guardião das Areias', 'à Guardiã das Areias'), ('pelo Guardião das Areias', 'pela Guardiã das Areias'), ('no Guardião das Areias', 'na Guardiã das Areias'), ('Guardião das Areias', 'Guardiã das Areias')]


def texts():
    for i, lang in enumerate(('en_us', 'pt_br')):
        path = 'src/main/resources/assets/otherside/lang/%s.json' % lang
        with open(path, encoding='utf-8') as f:
            data = json.load(f)
        for k in GONE:
            data.pop(k, None)
        for k in [k for k in data if 'item.dune_altar' in k]:
            del data[k]
        if i == 1:
            for k in data:
                for a, b in HER:
                    data[k] = data[k].replace(a, b)
        else:
            data['atlas.otherside.leaf.guardians.body'] = data['atlas.otherside.leaf.guardians.body'].replace('sleeps under the sand until it hears the altar', 'sleeps on her throne until someone crosses her hall')
        data['atlas.otherside.leaf.guardians.body'] = data['atlas.otherside.leaf.guardians.body'].replace('dorme sob a areia até ouvir o altar', 'dorme no trono até alguém cruzar o salão')
        for k, v in TEXTS.items():
            data[k] = v[i]
        with open(path, 'w', encoding='utf-8', newline='\n') as f:
            json.dump(data, f, ensure_ascii=False, indent=2)
            f.write('\n')


def main():
    texts()
    if 'texts' in sys.argv:
        return
    cut()
    moving()
    lettering([('Dune Guardian', 34, 20), ('Sovereign of the Golden Tomb', 17, 48)], 560, 60, 'dune_bar/title_en.png', 1.4)
    lettering([('Guardiã das Areias', 34, 20), ('Soberana da Tumba Dourada', 17, 48)], 560, 60, 'dune_bar/title_pt.png', 1.4)
    lettering([('The Dune Guardian', 118, 74)], 1024, 150, 'cutscene/dune_guardian_title.png', 3.4)
    # a look at it all
    b = Image.new('RGBA', (1230, 700), (30, 34, 40, 255))
    for n, x, y in (('frame', 0, 0), ('anubis', 0, 0), ('scarab', 1230 - 172, 0)):
        t = Image.open(OUT + 'dune_bar/%s.png' % n)
        b.paste(t, (x, y), t)
    y = 280
    for n in ('dune_bar/title_en', 'dune_bar/title_pt', 'cutscene/dune_guardian_title', 'dune_bar/molten', 'dune_bar/sand'):
        t = Image.open(OUT + n + '.png')
        b.paste(t, (20, y), t)
        y += t.height + 6
    b.save('F:/Mod/.gradle-tmp/dunebar.png')


if __name__ == '__main__':
    main()
