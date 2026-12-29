"""The black and white drawings of the Adventure Book (1.99.0): pen and ink made from photographs of the creatures.

    ./gradlew runClient -PcutsceneDemo=sketch      photographs every creature into run/sketch
    python tools/book_199_sketches.py [name...]    turns them into drawings

A drawing is one texture: three large ones side by side (96 by 96) over three small ones (40 by 40), each with its lines
a little elsewhere, which the book shows in turn so that the line lives. Three tones: paper white, a grey wash, ink.
"""
import glob
import os
import sys
from concurrent.futures import ProcessPoolExecutor

import numpy as np
from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
PHOTOS = os.path.join(ROOT, 'run', 'sketch')
OUT = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'otherside', 'textures', 'gui', 'book', 'sketch')
WHITE, WASH, DARK, INK = (250, 246, 236), (176, 170, 160), (92, 87, 82), (26, 23, 24)


def blur(a, r):
    if r < 0.3:
        return a
    n = int(r * 3) + 1
    k = np.exp(-np.arange(-n, n + 1) ** 2 / (2 * r * r))
    k /= k.sum()
    pad = np.pad(a, n, mode='edge')
    pad = np.apply_along_axis(lambda v: np.convolve(v, k, 'valid'), 0, pad)
    return np.apply_along_axis(lambda v: np.convolve(v, k, 'valid'), 1, pad)


def smooth_noise(n, cells, rng):
    g = rng.random((cells + 1, cells + 1)) * 2 - 1
    x = np.arange(n) / n * cells
    i = x.astype(int)
    f = x - i
    f = f * f * (3 - 2 * f)
    top = g[i][:, i] * (1 - f)[None] + g[i][:, i + 1] * f[None]
    low = g[i + 1][:, i] * (1 - f)[None] + g[i + 1][:, i + 1] * f[None]
    return top * (1 - f)[:, None] + low * f[:, None]


def shrink(a, n):
    """The mean over each of n by n cells."""
    return np.asarray(Image.fromarray(a.astype(np.float32), 'F').resize((n, n), Image.BOX))


def neighbours(m):
    p = np.pad(m, 1)
    return p[:-2, 1:-1], p[2:, 1:-1], p[1:-1, :-2], p[1:-1, 2:]


def drawing(photo, n, frame, seed):
    """One drawing n by n."""
    inner = n - (6 if n > 60 else 4)
    src = photo.resize((inner * 4, inner * 4), Image.BOX if photo.width > inner * 4 else Image.BICUBIC)
    a = np.asarray(src).astype(float)
    alpha = a[..., 3] / 255
    rgb = a[..., :3]
    lum = rgb @ np.array([0.30, 0.55, 0.15]) / 255
    m = alpha > 0.35
    if not m.any():
        return None
    # its own range of tones, stretched to the whole of paper to ink
    lo, hi = np.percentile(lum[m], (4, 95))
    lum = np.clip((lum - lo) / max(0.10, hi - lo), 0, 1)
    lum = 0.12 + 0.88 * lum ** 0.85
    lum = np.where(m, lum, 1.0)
    # the pen trembles: everything a little elsewhere in each frame
    rng = np.random.default_rng(seed * 7 + frame)
    size = inner * 4
    amp = 2.0 if n > 60 else 1.1
    dy = smooth_noise(size, 7, rng) * amp
    dx = smooth_noise(size, 7, rng) * amp
    yy, xx = np.mgrid[0:size, 0:size]
    sy = np.clip(np.round(yy + dy), 0, size - 1).astype(int)
    sx = np.clip(np.round(xx + dx), 0, size - 1).astype(int)
    lum, solid = lum[sy, sx], m[sy, sx]
    col = np.where(solid[..., None], rgb[sy, sx] / 255, 1.0)
    # the lines within: where tone or colour steps
    edge = np.zeros((size, size))
    for c in range(3):
        g = blur(col[..., c], 1.6)
        edge = np.maximum(edge, np.hypot(np.gradient(g, axis=0), np.gradient(g, axis=1)))
    span = max(0.12, hi - lo)
    edge = shrink(edge / span, inner)
    mask = shrink(solid.astype(float), inner) > 0.45
    tone = shrink(lum, inner)
    pad = (n - inner) // 2
    grow = lambda v, fill: np.pad(v, pad, constant_values=fill)
    edge, mask, tone = grow(edge, 0), grow(mask, False), grow(tone, 1.0)
    # thin lines: only the crest of each
    up, down, left, right = neighbours(edge)
    crest = ((edge >= up) & (edge >= down)) | ((edge >= left) & (edge >= right))
    line = mask & crest & (edge > (0.105 if n > 60 else 0.15))
    # no lone dots
    u, d, l, r = neighbours(line)
    p = np.pad(line, 1)
    diag = p[:-2, :-2] | p[2:, 2:] | p[:-2, 2:] | p[2:, :-2]
    line &= u | d | l | r | diag
    u, d, l, r = neighbours(mask)
    outline = mask & ~(u & d & l & r)
    # hatching, denser the darker
    y, x = np.mgrid[0:n, 0:n]
    step = 4 if n > 60 else 3
    one = (x + y + frame) % step == 0
    two = (x - y) % step == 0
    out = np.zeros((n, n, 4), np.uint8)

    def ink(where, color):
        out[where, :3] = color
        out[where, 3] = 255
    ink(mask, WHITE)
    ink(mask & (tone < 0.62), WASH)
    ink(mask & (tone < 0.80) & (tone >= 0.62) & one, WASH)
    ink(mask & (tone < 0.62) & one, DARK)
    ink(mask & (tone < 0.44), DARK)
    ink(mask & (tone < 0.44) & (one | two), INK)
    ink(mask & (tone < 0.26), INK)
    ink(mask & (tone < 0.26) & two & (tone > 0.16), DARK)
    ink(line & (tone >= 0.26), INK)
    ink(line & (tone < 0.26), DARK)
    ink(outline, INK)
    # a few strokes of shade on the ground, to the right of it
    ys, xs = np.nonzero(mask)
    if n > 60:
        foot = ys.max()
        x0, x1 = xs[ys > foot - 6].min(), xs[ys > foot - 6].max()
        for k in range(3):
            yy0 = foot - 2 + k * 2
            if 0 <= yy0 < n:
                a0 = int(x0 + (x1 - x0) * (0.35 + 0.12 * k) + rng.integers(-1, 2))
                a1 = int(x1 + 9 - 3 * k + rng.integers(-1, 2))
                for i in range(max(0, a0), min(n, a1)):
                    if out[yy0, i, 3] == 0 and (i + k) % 9:
                        out[yy0, i] = (*DARK, 255)
    return out


def make(path):
    rel = os.path.relpath(path, PHOTOS)
    photo = Image.open(path).convert('RGBA')
    seed = sum(rel.encode())
    sheet = np.zeros((96 + 40, 96 * 3, 4), np.uint8)
    for f in range(3):
        big, small = drawing(photo, 96, f, seed), drawing(photo, 40, f, seed)
        if big is None:
            return rel + ': empty'
        sheet[:96, f * 96:(f + 1) * 96] = big
        sheet[96:, f * 40:(f + 1) * 40] = small
    to = os.path.join(OUT, rel)
    os.makedirs(os.path.dirname(to), exist_ok=True)
    Image.fromarray(sheet).quantize(16, method=Image.FASTOCTREE).save(to, optimize=True)
    return None


if __name__ == '__main__':
    paths = sorted(glob.glob(os.path.join(PHOTOS, '**', '*.png'), recursive=True))
    if len(sys.argv) > 1:
        paths = [p for p in paths if os.path.basename(p)[:-4] in sys.argv[1:]]
    with ProcessPoolExecutor(6) as pool:
        for said in pool.map(make, paths):
            if said:
                print(said)
    print(len(paths), 'drawings')
