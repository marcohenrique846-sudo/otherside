"""1.105.0: the vault over the Crimson Eden, which lies inside the earth: textures/environment/eden_vault.png, seen from below in every direction
(across: all round; down: from straight overhead to the horizon). A ceiling of rock is made (ribs, terraces, hanging stone) and looked at ray by
ray, lit by the bright land under it, with crystals glowing in it. What is far off fades: the air lies before it. Since 1.107.0 the sun goes
on and sets, so its light is no longer painted on the rock, and the crystals have a picture of their own (eden_crystals.png), which shines by
night as stars do elsewhere.

    python tools/eden_1105_vault.py            (from the root of the repository; some twenty seconds)
"""
import os

import numpy as np
from PIL import Image

W, H = 1536, 384
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'otherside', 'textures', 'environment', 'eden_vault.png')
GEMS = os.path.join(os.path.dirname(OUT), 'eden_crystals.png')
RNG = np.random.default_rng(1105)
FAR = 7.0


def lattice(size):
    return RNG.random((size, size))


def noise(grid, x, y):
    n = grid.shape[0]
    i, j = np.floor(x).astype(int), np.floor(y).astype(int)
    u, v = x - i, y - j
    u, v = u * u * (3 - 2 * u), v * v * (3 - 2 * v)
    g = lambda a, b: grid[a % n, b % n]
    return (g(i, j) * (1 - u) + g(i + 1, j) * u) * (1 - v) + (g(i, j + 1) * (1 - u) + g(i + 1, j + 1) * u) * v


GRIDS = [lattice(64) for _ in range(6)]
# the hanging stones: in herds, a few of them huge
N = 5200
herd = RNG.random((70, 2)) * 2 * FAR - FAR
at = herd[RNG.integers(0, 70, N)] + RNG.normal(0, 0.42, (N, 2))
size = 0.016 + 0.070 * RNG.random(N) ** 4
long = size * (2.2 + 2.6 * RNG.random(N))
CELL = 0.14
BOXES = {}
for k in range(N):
    for a in range(int(np.floor((at[k, 0] - size[k]) / CELL)), int(np.floor((at[k, 0] + size[k]) / CELL)) + 1):
        for b in range(int(np.floor((at[k, 1] - size[k]) / CELL)), int(np.floor((at[k, 1] + size[k]) / CELL)) + 1):
            BOXES.setdefault((a, b), []).append(k)
MOST = max(map(len, BOXES.values()))
SIDE = int(2 * (FAR + 3) / CELL)
TABLE = np.full((SIDE, SIDE, MOST), -1, dtype=np.int32)
for (a, b), ks in BOXES.items():
    i, j = a + SIDE // 2, b + SIDE // 2
    if 0 <= i < SIDE and 0 <= j < SIDE:
        TABLE[i, j, :len(ks)] = ks


def drop(x, z):
    """How far the rock hangs down at a place of the ceiling."""
    warp = noise(GRIDS[0], x * 0.9 + 9, z * 0.9 + 9) - 0.5
    # ribs, like the roots of mountains seen from under them
    r = 1 - np.abs(noise(GRIDS[1], x * 1.5 + warp * 2.2 + 20, z * 1.5 - warp * 2.2 + 20) * 2 - 1)
    low = 0.20 * r ** 3 + 0.16 * noise(GRIDS[2], x * 0.55 + 5, z * 0.55 + 5)
    r2 = 1 - np.abs(noise(GRIDS[3], x * 5.2 + 40, z * 5.2 + 40) * 2 - 1)
    low += 0.040 * r2 ** 2 + 0.016 * noise(GRIDS[4], x * 15, z * 15)
    # (in steps, as the cliffs of the land below)
    low = low * 0.55 + 0.45 * (np.floor(low / 0.032) + np.clip((low / 0.032 % 1 - 0.55) / 0.45, 0, 1)) * 0.032
    i = np.clip((np.floor(x / CELL) + SIDE // 2).astype(int), 0, SIDE - 1)
    j = np.clip((np.floor(z / CELL) + SIDE // 2).astype(int), 0, SIDE - 1)
    best = np.zeros_like(x)
    for m in range(MOST):
        k = TABLE[i, j, m]
        ok = k >= 0
        if not ok.any():
            break
        d = np.hypot(x[ok] - at[k[ok], 0], z[ok] - at[k[ok], 1]) / size[k[ok]]
        best[ok] = np.maximum(best[ok], long[k[ok]] * np.clip(1 - d, 0, 1) ** 1.35)
    return low + best


def ceiling(x, z):
    # the vault comes down to the land far off
    r = np.hypot(x, z) / FAR
    return 1.0 - 0.55 * np.clip(r, 0, 1.3) ** 2 - drop(x, z)


def main():
    az = (np.arange(W) + 0.5) / W * 2 * np.pi
    el = np.pi / 2 * (1 - (np.arange(H) + 0.5) / H)
    az, el = np.meshgrid(az, el)
    dx, dy, dz = (np.cos(el) * np.cos(az)).ravel(), np.sin(el).ravel(), (np.cos(el) * np.sin(az)).ravel()
    t = np.full(dx.shape, 0.10)
    live = np.ones(dx.shape, bool)
    hit = np.zeros(dx.shape, bool)
    for _ in range(190):
        k = np.nonzero(live)[0]
        if not len(k):
            break
        gap = ceiling(dx[k] * t[k], dz[k] * t[k]) - dy[k] * t[k]
        done = gap < 0.0025 + 0.0008 * t[k]
        hit[k[done]] = True
        live[k[done]] = False
        k, gap = k[~done], gap[~done]
        t[k] += np.maximum(gap * 0.32, 0.003 + 0.003 * t[k])
        live[k[t[k] > FAR * 1.2]] = False
    x, z = dx * t, dz * t
    e = 0.006 + 0.004 * t
    nx = (ceiling(x + e, z) - ceiling(x - e, z)) / (2 * e)
    nz = (ceiling(x, z + e) - ceiling(x, z - e)) / (2 * e)
    ny = -np.ones_like(nx)  # (it looks down)
    ln = np.sqrt(nx * nx + 1 + nz * nz)
    # (the gradient points to where the ceiling rises: out of the rock is down, and towards the higher ceiling)
    nx, ny, nz = nx / ln, ny / ln, nz / ln
    under = np.clip(-ny, 0, 1)
    hollow = np.clip(drop(x, z) * 2.6, 0, 1)
    light = 0.17 + 0.24 * under + 0.38 * hollow
    grain = noise(GRIDS[5], x * 9, z * 9) * 0.5 + noise(GRIDS[4], x * 27, z * 27) * 0.5
    light += (grain - 0.5) * 0.16
    ramp = np.array([[92, 50, 66], [132, 74, 82], [176, 104, 100], [214, 142, 124], [240, 182, 152], [255, 220, 188], [255, 240, 216]], float)
    # (few tones, as everything else here is drawn)
    q = np.clip(light / 1.15, 0, 0.999) * (len(ramp) - 1)
    q = np.round(q * 2.5) / 2.5
    i = np.minimum(q.astype(int), len(ramp) - 2)
    c = ramp[i] * (1 - (q - i))[:, None] + ramp[i + 1] * (q - i)[:, None]
    # crystals: veins and nests of them in the rock, white in the middle
    nest = noise(GRIDS[3], x * 1.3 + 3, z * 1.3 + 3)
    vein = np.abs(noise(GRIDS[2], x * 3.4 + 50, z * 3.4 + 50) - 0.5)
    glow = np.clip((nest - 0.50) / 0.12, 0, 1) * np.clip(1 - vein / 0.045, 0, 1)
    star = (noise(GRIDS[0], x * 31, z * 31) > 0.86) & (nest > 0.42)
    glow = np.maximum(glow, star * 0.9)
    warm = np.array([255, 214, 170], float)
    rose = np.array([255, 150, 160], float)
    gem = warm * nest[:, None] + rose * (1 - nest[:, None])
    c = c * (1 - 0.85 * glow[:, None]) + (gem * 0.6 + 255 * 0.4) * 0.85 * glow[:, None]
    # the air: near the horizon nothing of it is left
    a = np.exp(-(t / 3.3) ** 1.5) * np.clip((dy - 0.02) / 0.10, 0, 1) * hit
    img = np.concatenate([np.clip(c, 0, 255), np.clip(a * 255, 0, 255)[:, None]], axis=1).reshape(H, W, 4).astype(np.uint8)
    im = Image.fromarray(img, 'RGBA')
    rgb = im.convert('RGB').quantize(96, method=Image.Quantize.MEDIANCUT, dither=Image.Dither.NONE).convert('RGB')
    rgb.putalpha(im.getchannel('A').point(lambda v: v // 12 * 12))
    os.makedirs(os.path.dirname(OUT), exist_ok=True)
    rgb.save(OUT, optimize=True)
    # by night: the same veins and nests, and many more single ones, each a little cross of light
    far = noise(GRIDS[1], x * 37 + 7, z * 37 + 7)
    some = np.where(far > 0.90, np.clip((far - 0.90) / 0.06, 0, 1) * (0.35 + 0.65 * noise(GRIDS[5], x * 3 + 11, z * 3 + 11)), 0)
    shine = np.maximum(glow, some)
    cool = np.array([214, 150, 255], float)
    tone = noise(GRIDS[4], x * 2.1 + 31, z * 2.1 + 31)[:, None]
    colour = (gem * (1 - 0.6 * tone) + cool * 0.6 * tone) * 0.75 + 255 * 0.25 * shine[:, None]
    img = np.concatenate([np.clip(colour, 0, 255), np.clip(shine * np.sqrt(a) * 255, 0, 255)[:, None]], axis=1).reshape(H, W, 4)
    # (a breath of light round each)
    alpha = img[..., 3]
    soft = alpha.copy()
    for _ in range(3):
        soft = (np.roll(soft, 1, 1) + np.roll(soft, -1, 1) + np.vstack([soft[:1], soft[:-1]]) + np.vstack([soft[1:], soft[-1:]]) + 2 * soft) / 6
    img[..., 3] = np.maximum(alpha, soft * 0.55)
    Image.fromarray(np.clip(img, 0, 255).astype(np.uint8) // 8 * 8, 'RGBA').save(GEMS, optimize=True)
    return rgb


if __name__ == '__main__':
    done = main()
    print(os.path.getsize(OUT) // 1024, 'KB')
