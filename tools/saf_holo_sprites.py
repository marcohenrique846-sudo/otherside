"""Cuts Saf's pose sheet (the reference the user sent for 1.40.2: 14 poses on white, two rows of seven) into the
2D hologram's sprites: textures/entity/saf_holo/<pose>.png, each 128x256 with the feet at the bottom, all at the same
scale, the white background made transparent (flood fill from the edges, so her white shirt and shoes stay).

    python tools/saf_holo_sprites.py <sheet image>
"""
import sys
from collections import deque
from pathlib import Path

from PIL import Image

OUT = Path(__file__).resolve().parent.parent / 'src/main/resources/assets/otherside/textures/entity/saf_holo'
# By row, left to right
NAMES = [
    ['front', 'pocket', 'back', 'cross_legs', 'shy', 'arms_crossed', 'lean'],
    ['peace', 'thinking', 'annoyed', 'surprised', 'hands_head', 'crouch', 'pocket_lean'],
]
W, H = 128, 256


def background(im, tol=236):
    """A mask of the white background reached from the borders."""
    w, h = im.size
    px = im.load()
    seen = bytearray(w * h)
    q = deque()
    for x in range(w):
        q.append((x, 0))
        q.append((x, h - 1))
    for y in range(h):
        q.append((0, y))
        q.append((w - 1, y))
    while q:
        x, y = q.popleft()
        i = y * w + x
        if seen[i]:
            continue
        r, g, b, a = px[x, y]
        if a > 20 and min(r, g, b) < tol:
            continue
        seen[i] = 1
        if x > 0:
            q.append((x - 1, y))
        if x < w - 1:
            q.append((x + 1, y))
        if y > 0:
            q.append((x, y - 1))
        if y < h - 1:
            q.append((x, y + 1))
    return seen


def spans(cols, min_gap=6):
    """Runs of True in cols, joined across gaps narrower than min_gap."""
    out = []
    start = None
    gap = 0
    for i, c in enumerate(cols):
        if c:
            if start is None:
                start = i
            gap = 0
            end = i
        elif start is not None:
            gap += 1
            if gap >= min_gap:
                out.append((start, end))
                start = None
    if start is not None:
        out.append((start, end))
    return out


def main(path):
    im = Image.open(path).convert('RGBA')
    w, h = im.size
    bg = background(im)
    px = im.load()
    # soften the cut: pixels next to the background fade by how white they are
    for y in range(h):
        for x in range(w):
            i = y * w + x
            if bg[i]:
                px[x, y] = (255, 255, 255, 0)
    for y in range(1, h - 1):
        for x in range(1, w - 1):
            i = y * w + x
            if not bg[i] and (bg[i - 1] or bg[i + 1] or bg[i - w] or bg[i + w]):
                r, g, b, a = px[x, y]
                white = min(r, g, b) / 255.0
                px[x, y] = (r, g, b, int(a * (1.0 - 0.6 * max(0.0, white - 0.7) / 0.3)))
    # the rows nearly touch (feet over the next row's heads): split at the emptiest line near the middle
    count = [sum(1 for x in range(w) if not bg[y * w + x]) for y in range(h)]
    cut = min(range(h * 2 // 5, h * 3 // 5), key=lambda y: count[y])
    rows = []
    for a, b in ((0, cut), (cut + 1, h - 1)):
        ys = [y for y in range(a, b + 1) if count[y]]
        rows.append((ys[0], ys[-1]))
    # one scale for all: the tallest figure fills the sprite
    tallest = max(r[1] - r[0] + 1 for r in rows)
    scale = (H - 2) / tallest
    OUT.mkdir(parents=True, exist_ok=True)
    for (y0, y1), names in zip(rows, NAMES):
        cols = spans([any(not bg[y * w + x] for y in range(y0, y1 + 1, 2)) for x in range(w)], min_gap=10)
        cols = [c for c in cols if c[1] - c[0] > 40]
        cover = [sum(1 for y in range(y0, y1 + 1) if not bg[y * w + x]) for x in range(w)]
        while len(cols) < len(names):
            # two figures touch (hair): split the widest run at its thinnest column
            a, b = max(cols, key=lambda c: c[1] - c[0])
            mid = min(range(a + (b - a) * 3 // 10, a + (b - a) * 7 // 10), key=lambda x: cover[x])
            i = cols.index((a, b))
            cols[i:i + 1] = [(a, mid), (mid + 1, b)]
        assert len(cols) == len(names), (y0, cols)
        for (x0, x1), name in zip(cols, names):
            # the marks over the head (! and the anger sign) are inside the column; trim to what is drawn
            box = (x0, y0, x1 + 1, y1 + 1)
            fig = im.crop(box)
            # bits of the row above (its shoes) end up over a short figure: keep the longest run of drawn lines
            alpha = fig.getchannel('A')
            fw0, fh0 = fig.size
            apx = alpha.load()
            lines = [any(apx[x, y] > 40 for x in range(fw0)) for y in range(fh0)]
            ya, yb = max(spans(lines, min_gap=15), key=lambda r: r[1] - r[0])
            fig = fig.crop((0, ya, fw0, yb + 1))
            fig_bbox = fig.getbbox()
            fig = fig.crop(fig_bbox)
            fw, fh = fig.size
            sw, sh = max(1, round(fw * scale)), max(1, round(fh * scale))
            if sw > W - 2:
                k = (W - 2) / sw
                sw, sh = W - 2, round(sh * k)
            fig = fig.resize((sw, sh), Image.LANCZOS)
            canvas = Image.new('RGBA', (W, H), (0, 0, 0, 0))
            canvas.paste(fig, ((W - sw) // 2, H - 1 - sh), fig)
            canvas.save(OUT / f'{name}.png')
            print(name, (x0, y0, x1, y1), (sw, sh))


if __name__ == '__main__':
    main(sys.argv[1])
