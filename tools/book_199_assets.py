"""The Adventure Book of 1.99.0: its pixel art (the item, cut from Marco's picture on its own grid; the open book's cover,
parchment, ribbons, stone buttons, boxes and ticks) and its texts.

    python tools/book_199_assets.py            the art and the texts
    python tools/book_199_assets.py texts      only the texts

The pieces are nine-slices: client/book/BookArt draws them at any size, one texel to one pixel of the menu, mirrored for
the right-hand page.
"""
import json
import os
import random
import sys
from collections import Counter

import numpy as np
from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'otherside')
GUI = os.path.join(RES, 'textures', 'gui', 'book')
ITEM = os.path.join(RES, 'textures', 'item')
PICTURE = 'F:/Mod/assets/Imagens/LivroItem.png'  # (Marco's picture of the closed book, one texel to 21 pixels)


def rgb(h):
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4)) + (255,)


# the cover, dark to light; the gold; the paper, dark to light
C = [rgb(h) for h in ('3a1508', '6b270a', '9a3c0c', 'c45510', 'e07519', 'f39a2c', 'ffc255')]
G = [rgb(h) for h in ('7a3d08', 'b56a10', 'e39a1c', 'f8c636', 'ffe57a', 'fff6c2')]
P = [rgb(h) for h in ('b86a22', 'd8923a', 'eab75c', 'f3cf79', 'f8dd8f', 'fbe7a4', 'fdefb9')]
INK = rgb('4a2410')


def new(w, h):
    return Image.new('RGBA', (w, h), (0, 0, 0, 0))


def save(img, name):
    path = os.path.join(GUI, name + '.png')
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img.save(path)


def item():
    """The item: each texel of the picture read at the middle of its square; the white round it taken off."""
    src = Image.open(PICTURE).convert('RGBA')
    white = Image.new('RGBA', src.size, (255, 255, 255, 255))
    white.alpha_composite(src)
    src = np.asarray(white.convert('RGB')).astype(int)
    cell = 21
    cols, rows = src.shape[1] // cell, src.shape[0] // cell
    out = np.zeros((rows, cols, 4), np.uint8)
    for r in range(rows):
        for c in range(cols):
            y, x = r * cell, c * cell
            part = src[y + 4:y + cell - 4, x + 4:x + cell - 4].reshape(-1, 3)
            # (a square cut in two by a slant: the colour most of it has)
            color = Counter(tuple(int(v) // 12 * 12 + 6 for v in p) for p in part).most_common(1)[0][0]
            near = part[np.abs(part - np.array(color)).sum(1) < 30]
            color = np.median(near if len(near) else part, 0)
            if color.min() < 236:
                out[r, c, :3] = color
                out[r, c, 3] = 255
    ys, xs = np.nonzero(out[..., 3])
    out = out[ys.min():ys.max() + 1, xs.min():xs.max() + 1]
    img = new(32, 32)
    cut = Image.fromarray(out)
    print('item', cut.size)
    img.paste(cut, ((32 - cut.width) // 2, (32 - cut.height) // 2))
    img.save(os.path.join(ITEM, 'adventure_book.png'))


def noise(w, h, cells, seed):
    """Smooth noise that goes on past every edge, 0 to 1."""
    rng = np.random.default_rng(seed)
    total = np.zeros((h, w))
    weight = 0
    for k, n in enumerate(cells):
        grid = rng.random((max(1, h // n), max(1, w // n)))
        gh, gw = grid.shape
        y = np.arange(h) / h * gh
        x = np.arange(w) / w * gw
        y0, x0 = y.astype(int), x.astype(int)
        fy, fx = (y - y0)[:, None], (x - x0)[None]
        fy, fx = fy * fy * (3 - 2 * fy), fx * fx * (3 - 2 * fx)
        at = lambda a, b: grid[(y0 + a)[:, None] % gh, (x0 + b)[None] % gw]
        total += (at(0, 0) * (1 - fx) + at(0, 1) * fx) * (1 - fy) + (at(1, 0) * (1 - fx) + at(1, 1) * fx) * fy
        weight += 1
    total /= weight
    return (total - total.min()) / (total.max() - total.min())


CORNER, MIDDLE = 40, 64
SIDE = CORNER * 2 + MIDDLE


def paper():
    """The left page, a nine-slice: 40 of corner, 64 that repeats. Its outer (left) and lower edges are the worn ones."""
    a = np.zeros((SIDE, SIDE))
    core = noise(MIDDLE, MIDDLE, (4, 8, 16), 4)
    a[:] = core[(np.arange(SIDE) - CORNER)[:, None] % MIDDLE, (np.arange(SIDE) - CORNER)[None] % MIDDLE]
    y, x = np.mgrid[0:SIDE, 0:SIDE]
    left, right, top, bottom = x, SIDE - 1 - x, y, SIDE - 1 - y
    rag = noise(MIDDLE, MIDDLE, (4, 8), 9)[(np.arange(SIDE) - CORNER)[:, None] % MIDDLE, (np.arange(SIDE) - CORNER)[None] % MIDDLE]
    edge = np.minimum(np.minimum(left, top + 1), bottom).astype(float)
    # the corners rounded off by the wear
    for cx, cy in ((left, top), (left, bottom)):
        edge = np.minimum(edge, np.hypot(np.minimum(cx, 14) - 14, np.minimum(cy, 14) - 14) * -1 + 14 + np.where((cx < 14) & (cy < 14), 0, 99))
    worn = edge - rag * 7
    out = new(SIDE, SIDE)
    px = out.load()
    for j in range(SIDE):
        for i in range(SIDE):
            w = worn[j, i]
            v = a[j, i]
            t = 5 if v < 0.8 else 6
            if v < 0.13:
                t = 4
            if w < 7:
                t = min(t, 5 if w >= 5 else 4)
            if w < 3:
                t = 3
            if w < 0.5:
                t = 2
            if edge[j, i] < 1:
                t = 1
            if edge[j, i] < 0:
                continue
            px[i, j] = P[t]
    save(out, 'page')


def cover_frame():
    """The left half of the cover round the page, a nine-slice of the same measure (its right side is the spine's)."""
    out = new(SIDE, SIDE)
    px = out.load()
    for j in range(SIDE):
        for i in range(SIDE):
            d = min(i, j, SIDE - 1 - j)  # from the outside, not from the spine
            corner = min(i, 99) + min(j, SIDE - 1 - j)
            if corner < 3:
                continue
            t = [0, 2, 4, 5, 3, 3, 2, 1][d] if d < 8 else None
            if d < 8:
                if j == d and 1 < d < 4:  # lit from above
                    t += 1
                if SIDE - 1 - j == d and d < 5:
                    t = max(0, t - 1)
                if corner == 3:
                    t = 0
            else:  # the edges of the pages under the one on top
                t = None
                px[i, j] = P[[1, 3, 0, 4, 1, 5][min(5, d - 8)]] if d < 13 else P[4]
                continue
            px[i, j] = C[min(6, t)]
    # the gold at the corners: a plate with a rivet
    for jy in (0, 1):
        for j in range(22):
            for i in range(22):
                s = i + j
                if s < 3 or s > 21 or (min(i, j) > 7):
                    continue
                y = SIDE - 1 - j if jy else j
                d = min(i, j)
                t = 0 if s == 3 or d == 0 or s == 21 or d == 7 else 4 if d in (2, 3) and not jy else 3 if d < 5 else 2
                if jy and t > 1:
                    t -= 1
                px[i, y] = G[t]
        for (i, j, t) in ((4, 4, 5), (5, 4, 4), (4, 5, 4), (5, 5, 1), (13, 3, 5), (14, 3, 1), (3, 13, 5), (3, 14, 1)):
            px[i, SIDE - 1 - j if jy else j] = G[t]
    save(out, 'cover')
    # the spine between the pages: seen past the pages above and below
    spine = new(14, SIDE)
    px = spine.load()
    for j in range(SIDE):
        d = min(j, SIDE - 1 - j)
        for i in range(14):
            e = min(i, 13 - i)
            t = [1, 2, 3, 4, 3, 2, 2][e]
            if d < 2 and e < 2:
                continue
            if d in (0, 1):
                t = 0 if d == 0 else 1
            if d in (6, 7) or d in (16, 17):
                px[i, j] = G[[1, 2, 3, 4, 4, 3, 3][e] if d % 2 == 0 else [0, 1, 1, 2, 2, 1, 1][e]]
                continue
            px[i, j] = C[t]
    save(spine, 'spine')


def closed():
    """The front of the closed book, 160 by 208: leather with gold at the corners, a frame, and an eye of the other side."""
    w, h = 160, 208
    n = noise(w, h, (8, 16, 32), 21)
    out = new(w, h)
    px = out.load()
    L = [rgb(x) for x in ('2c1009', '4a1d0e', '6a2c14', '86401c', 'a05426', 'b96a32')]
    for j in range(h):
        for i in range(w):
            d = min(i, j, w - 1 - i, h - 1 - j)
            if min(i, w - 1 - i) + min(j, h - 1 - j) < 4:
                continue
            v = n[j, i]
            t = 3 if v < 0.55 else 4 if v < 0.86 else 5
            if v < 0.16:
                t = 2
            if d < 1:
                t = 0
            elif d < 3:
                t = 5 if j < 4 or i < 4 else 1
            if i < 15:  # the hinge
                t = max(0, t - (2 if i in (12, 13) else 0))
            px[i, j] = L[t]

    def gold(i, j, t):
        if 0 <= i < w and 0 <= j < h:
            px[i, j] = G[t]
    # a double line round the leather, notched where the corners are
    for k, (m, a, b) in enumerate(((20, 3, 1), (24, 2, 0))):
        for i in range(m + 6, w - m + 3):
            gold(i, m - 6, a), gold(i, m - 5, b), gold(i, h - 1 - m + 6, b), gold(i, h - 2 - m + 6, a)
        for j in range(m, h - m):
            gold(m, j, a), gold(m + 1, j, b), gold(w - 1 - m + 6, j, b), gold(w - 2 - m + 6, j, a)
    # the corners
    for cx in (0, 1):
        for cy in (0, 1):
            for j in range(30):
                for i in range(30):
                    s = i + j
                    if s > 29 or s < 4:
                        continue
                    t = 0 if s in (4, 29) or min(i, j) == 0 else 4 if min(i, j) < 3 else 3 if s < 18 else 2
                    if s in (24, 25):
                        t = 1
                    if cy and t > 1:
                        t -= 1
                    gold(w - 1 - i if cx else i, h - 1 - j if cy else j, t)
            for (i, j, t) in ((8, 8, 5), (9, 8, 4), (8, 9, 4), (9, 9, 0)):
                gold(w - 1 - i if cx else i, h - 1 - j if cy else j, t)
    # the eye: an almond, a slit pupil, rays
    cx, cy = 86.5, 103.5
    for j in range(h):
        for i in range(w):
            x, y = i - cx, j - cy
            r = np.hypot(x, y)
            lid = 17 * (1 - (abs(x) / 36) ** 1.7) if abs(x) < 36 else -1
            if lid > 0 and abs(abs(y) - lid) < 1.6:
                gold(i, j, 4 if y < 0 else 2)
            elif lid > 0 and abs(y) < lid:
                if r < 12.5:
                    e = r > 11
                    slit = abs(x) < 3.4 * (1 - (y / 12.5) ** 2)
                    px[i, j] = G[1] if e else rgb('0c2a30') if slit else rgb('58e0d0') if (x + y) < -5 else rgb('27a8a6') if (x + y) < 6 else rgb('15707a')
                else:
                    px[i, j] = L[1]
            a = np.degrees(np.arctan2(y, x)) % 30
            if (28 < r < 46 if round(np.degrees(np.arctan2(y, x)) / 30) % 2 == 0 else 30 < r < 38) and min(a, 30 - a) * r / 57.3 < 1.1 and abs(y) > 20:
                gold(i, j, 4 if y < 0 else 2)
    for j, i in ((cy - 5, cx - 5), (cy - 5, cx - 4), (cy - 4, cx - 5)):
        px[int(i), int(j)] = G[5]
    save(out, 'closed')


def ribbon():
    """A ribbon out of the left edge: notched end 10, 16 that repeats, 8 where it goes under the page; two rows, the other chapters' and the open one's."""
    w, h = 34, 19
    out = new(w, h * 2)
    px = out.load()
    for row, tones in enumerate((('8a3506', 'c45a0c', 'e57c16', 'f59a2a', 'ffb648'), ('a86208', 'dd9416', 'f6bb2c', 'ffd64e', 'ffec8c'))):
        T = [rgb(t) for t in tones]
        for j in range(h):
            notch = 6 - abs(j - 9) * 6 // 9
            for i in range(w):
                if i < notch:
                    continue
                t = 2
                if j in (0, h - 1) or i == notch:
                    t = 0
                elif j in (1, 2):
                    t = 4 if j == 1 else 3
                elif j == h - 2:
                    t = 1
                elif j in (4, h - 5) and i > notch + 1:
                    t = 3 if (i // 2) % 2 == 0 else 1  # the stitching
                if i > w - 5 and t > 0:
                    t = max(0, t - 1 - (i > w - 3))  # in the shade of the page
                px[i, row * h + j] = T[t]
    save(out, 'ribbon')


def stone():
    """The stone buttons, a nine-slice of 6 and 20: resting, lit, off."""
    out = new(32, 32 * 3)
    px = out.load()
    n = noise(32, 32, (4, 8), 3)
    for row, tones in enumerate((('26262a', '4e4e54', '6c6c72', '7e7e84', 'a2a2a8'), ('2a2530', '66605e', '8a8078', 'a59a8a', 'dccfae'), ('26262a', '3a3a40', '48484e', '505056', '5e5e64'))):
        T = [rgb(t) for t in tones]
        for j in range(32):
            for i in range(32):
                t = 2 if n[j, i] < 0.6 else 3
                if i in (1, 2) or j in (1, 2):
                    t = 4 if min(i, j) == 1 else 3
                if i in (29, 30) or j in (29, 30):
                    t = 1
                if min(i, j, 31 - i, 31 - j) == 0:
                    t = 0
                px[i, row * 32 + j] = T[t]
    save(out, 'stone')


def marks():
    """A box to tick (11 by 11), and the tick drawing itself in 6 steps (each 15 by 15)."""
    out = new(15 * 7, 15)
    px = out.load()
    brown = rgb('6a3414')
    for i in range(11):
        for (a, b) in ((i, 0), (i, 10), (0, i), (10, i)):
            px[2 + a, 3 + b] = brown
    for i in range(1, 10):
        px[2 + i, 4] = P[2]
        px[3, 3 + i] = P[2]
    path = [(3, 7), (4, 8), (5, 9), (6, 10), (7, 9), (8, 8), (9, 7), (10, 6), (11, 5), (12, 4), (13, 3), (14, 2)]
    green = [rgb(t) for t in ('1c5a1c', '2f8a2a', '4fb63e')]
    for step in range(6):
        for k, (i, j) in enumerate(path[:(step + 1) * 2]):
            x = 15 * (step + 1) + i
            px[x, j] = green[1]
            if j + 1 < 15:
                px[x, j + 1] = green[0]
            if j > 0:
                px[x, j - 1] = green[2] if k > 3 else green[1]
    save(out, 'marks')


TEXTS = {
    'item.otherside.adventure_book': ('Livro de Aventuras', 'Adventure Book'),
    'item.otherside.adventure_book.tooltip': ('Missões, bestiário, itens, magias, implantes e a alma. Clique direito para abrir.',
                                              'Missions, bestiary, items, spells, implants and the soul. Right-click to open.'),
    'message.otherside.adventure_book': ('Você encontrou um Livro de Aventuras na mochila.', 'You found an Adventure Book in your pack.'),
    'message.otherside.magic_unlocked': ('Você aprendeu a magia! Ela está no Livro de Aventuras; V lança a magia escolhida.',
                                         'You learned magic! It is in the Adventure Book; V casts the chosen spell.'),
    'item.otherside.magic_book.desc2': ('Clique direito para ler: desbloqueia a magia (no Livro de Aventuras)', 'Right-click to read: unlocks magic (in the Adventure Book)'),
    'screen.otherside.book': ('Livro de Aventuras', 'Adventure Book'),
    'screen.otherside.book.done': ('Pronto', 'Done'),
    'screen.otherside.book.page': ('Pág. %s de %s', 'Page %s of %s'),
    'screen.otherside.book.tab.missions': ('Missões', 'Missions'),
    'screen.otherside.book.tab.beasts': ('Bestiário', 'Bestiary'),
    'screen.otherside.book.tab.items': ('Itens', 'Items'),
    'screen.otherside.book.tab.magic': ('Magias', 'Spells'),
    'screen.otherside.book.tab.body': ('Implantes', 'Implants'),
    'screen.otherside.book.tab.soul': ('Alma', 'Soul'),
    'screen.otherside.book.chapter': ('Capítulo %s: %s', 'Chapter %s: %s'),
    'screen.otherside.book.all_done': ('Todos os chefes caíram. As páginas em branco são suas.', 'Every boss has fallen. The blank pages are yours.'),
    'screen.otherside.book.unknown_boss': ('Ainda sem retrato', 'No portrait yet'),
    'screen.otherside.book.beasts_count': ('%s encontradas, %s derrotadas', '%s met, %s defeated'),
    'screen.otherside.book.beasts_hint': ('Clique num desenho para ler sobre a criatura.', 'Click a drawing to read about the creature.'),
    'screen.otherside.book.items_count': ('%s de %s encontrados', '%s of %s found'),
    'screen.otherside.book.my_spells': ('Minhas magias', 'My spells'),
    'screen.otherside.book.no_spells': ('Nenhuma magia aprendida ainda.', 'No spell learned yet.'),
    'screen.otherside.book.no_magic': ('Estas páginas estão em branco. Leia o Livro de Magia, guardado no castelo da Saf, para escrevê-las.',
                                       "These pages are blank. Read the Magic Book, kept in Saf's castle, to write them."),
    'screen.otherside.book.human': ('Você é humano. Na Mesa de Cirurgia, um implante transforma você num ciber-humano.',
                                    'You are human. At the Surgery Table, an implant makes you a cyber-human.'),
    'screen.otherside.book.cyber': ('Você é um ciber-humano.', 'You are a cyber-human.'),
    'screen.otherside.book.more': ('Continua na próxima página...', 'Continues on the next page...'),
    'screen.otherside.book.met_tag': ('Encontrado', 'Met'),
}
DROP = ('screen.otherside.magic.url.', 'screen.otherside.magic.sub.', 'screen.otherside.magic.tab', 'key.otherside.magic_screen',
        'screen.otherside.magic.hint3d', 'screen.otherside.magic.hint', 'screen.otherside.magic.my_spells')


def texts():
    for at, lang in enumerate(('pt_br', 'en_us')):
        path = os.path.join(RES, 'lang', lang + '.json')
        with open(path, encoding='utf-8') as f:
            data = json.load(f)
        data = {k: v for k, v in data.items() if not k.startswith(DROP)}
        for key, both in TEXTS.items():
            data[key] = both[at]
        with open(path, 'w', encoding='utf-8', newline='\n') as f:
            json.dump(data, f, ensure_ascii=False, indent=2)
            f.write('\n')


def model():
    with open(os.path.join(RES, 'models', 'item', 'adventure_book.json'), 'w', encoding='utf-8', newline='\n') as f:
        json.dump({'parent': 'minecraft:item/generated', 'textures': {'layer0': 'otherside:item/adventure_book'}}, f, indent=2)
        f.write('\n')
    with open(os.path.join(RES, '..', '..', 'data', 'otherside', 'recipe', 'adventure_book.json'), 'w', encoding='utf-8', newline='\n') as f:
        json.dump({'type': 'minecraft:crafting_shapeless', 'category': 'misc',
                   'ingredients': [{'item': 'minecraft:book'}, {'item': 'minecraft:gold_nugget'}, {'item': 'minecraft:feather'}],
                   'result': {'count': 1, 'id': 'otherside:adventure_book'}}, f, indent=2)
        f.write('\n')


if __name__ == '__main__':
    if len(sys.argv) < 2:
        item()
        paper()
        cover_frame()
        closed()
        ribbon()
        stone()
        marks()
        model()
    texts()
