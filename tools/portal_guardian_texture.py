"""
Paints the Portal Guardian statue texture (128x128, box UV) from texel samples baked in Blockbench.

Input: a JSON list of samples, one per texel of every cube face, exported from the live Blockbench project:
  [u, v, x, y, z, nx, ny, nz, ao, group, face, a, b, cube]
where (x, y, z) is the texel's position on the model in Blockbench space (front = -z), (nx, ny, nz) its normal,
ao the ambient light reaching it (1 = open sky, 0 = buried; rays cast against every cube and the ground),
and (a, b) where it sits inside its face (0..1).

Output: textures/entity/portal_guardian.png and the two glow maps (eyes, runes and the glowing crack in its back).

Usage:
  python tools/portal_guardian_texture.py <samples.json>
"""
import json
import math
import random
import sys
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parent.parent
OUT = ROOT / "src/main/resources/assets/otherside/textures/entity"
SIZE = 128

STONE = (141, 140, 133)
STONE_HEAD = (150, 149, 142)
CLOTH = (112, 110, 104)
MOSS = (96, 116, 78)
LICHEN = (150, 152, 120)
DIRT = (92, 84, 72)
CRACK_DARK = (22, 24, 30)
CRACK_GLOW = (110, 255, 240)
CRACK_HOT = (170, 255, 248)
EYE = (120, 255, 245)
RUNE = (80, 235, 225)

# The crack running down the statue's back, in Blockbench (x, y): from the left shoulder blade to the waist.
CRACK = [(-5.5, 48.5), (-3.5, 46.0), (-4.0, 43.5), (-1.5, 41.0), (-2.0, 38.0), (0.5, 35.5), (0.0, 33.0), (2.0, 30.5),
         (1.5, 27.5)]
BRANCHES = [
    [(-3.5, 46.0), (-1.0, 47.5), (1.5, 47.0), (3.5, 48.5)],
    [(-1.5, 41.0), (1.5, 41.5), (3.0, 40.0)],
    [(-2.0, 38.0), (-4.0, 36.5), (-4.5, 34.0)],
    [(0.0, 33.0), (2.5, 34.0)],
]


def hash3(ix, iy, iz, seed):
    h = (ix * 374761393 + iy * 668265263 + iz * 2147483647 + seed * 144269504) & 0xFFFFFFFF
    h = (h ^ (h >> 13)) * 1274126177 & 0xFFFFFFFF
    return ((h ^ (h >> 16)) & 0xFFFF) / 65535.0


def smooth(t):
    return t * t * (3 - 2 * t)


def noise3(x, y, z, seed):
    ix, iy, iz = math.floor(x), math.floor(y), math.floor(z)
    fx, fy, fz = smooth(x - ix), smooth(y - iy), smooth(z - iz)
    acc = 0.0
    for dx in (0, 1):
        for dy in (0, 1):
            for dz in (0, 1):
                w = (fx if dx else 1 - fx) * (fy if dy else 1 - fy) * (fz if dz else 1 - fz)
                acc += w * hash3(ix + dx, iy + dy, iz + dz, seed)
    return acc


def fbm(x, y, z, seed, octaves=3):
    total, amp, norm = 0.0, 1.0, 0.0
    for o in range(octaves):
        total += amp * noise3(x, y, z, seed + o * 31)
        norm += amp
        x, y, z, amp = x * 2.03, y * 2.03, z * 2.03, amp * 0.5
    return total / norm


def seg_dist(px, py, ax, ay, bx, by):
    vx, vy = bx - ax, by - ay
    t = max(0.0, min(1.0, ((px - ax) * vx + (py - ay) * vy) / (vx * vx + vy * vy)))
    return math.hypot(px - ax - t * vx, py - ay - t * vy)


def poly_dist(px, py, line):
    return min(seg_dist(px, py, *line[i], *line[i + 1]) for i in range(len(line) - 1))


def mix(c1, c2, t):
    return tuple(a + (b - a) * t for a, b in zip(c1, c2))


def scale(c, k):
    return tuple(v * k for v in c)


def crack_amount(s):
    """0 outside, else (distance, width) for back-facing texels of the torso near the crack."""
    x, y, z, nx, ny, nz, group = s[2], s[3], s[4], s[5], s[6], s[7], s[9]
    if nz < 0.45 or group not in ("up", "body", "down") or z < 3.5:
        return None
    d = poly_dist(x, y, CRACK)
    width = 0.85
    for b in BRANCHES:
        bd = poly_dist(x, y, b) + 0.25  # branches are thinner
        if bd < d:
            d, width = bd, 0.6
    return d, width


def paint(samples):
    rnd = random.Random(1849)
    acc = {}
    glow = {}
    for s in samples:
        u, v, x, y, z, nx, ny, nz, ao, group, face, a, b, cube = s
        if not (0 <= u < SIZE and 0 <= v < SIZE):
            continue
        # base stone, varied over the body in 3D so faces meet without seams
        base = STONE_HEAD if group == "cabeca" else CLOTH if group in ("bone", "bone3") else STONE
        n = fbm(x * 0.35, y * 0.35, z * 0.35, 7)
        grain = hash3(int(u), int(v), cube, 3) - 0.5
        col = scale(base, 0.90 + 0.20 * n + 0.07 * grain)
        # weathering: lichen on the tops and moss settling into the crevices, dirt climbing the feet
        lich = fbm(x * 0.5 + 9, y * 0.5, z * 0.5, 21)
        if ny > 0.5 and lich > 0.55:
            col = mix(col, LICHEN, min(1.0, (lich - 0.55) * 4))
        moss = fbm(x * 0.4, y * 0.4 + 3, z * 0.4, 44) + (1 - ao) * 0.9 + max(0.0, ny) * 0.25
        if moss > 1.05:
            col = mix(col, scale(MOSS, 0.85 + 0.3 * n), min(0.85, (moss - 1.05) * 3))
        if y < 7:
            col = mix(col, DIRT, (7 - y) / 7 * 0.55)
        # hairline chisel cracks scattered over the stone
        vein = abs(fbm(x * 0.22, y * 0.22, z * 0.22, 77) - 0.5)
        if vein < 0.008:
            col = scale(col, 0.74)
        # light from above and the front-left, then the baked ambient occlusion
        lam = 0.80 + 0.20 * (0.35 * nx + 0.85 * ny - 0.40 * nz)
        col = scale(col, lam * (0.30 + 0.70 * ao ** 1.4))
        # bevel: worn top edges catch the light, bottom edges fall into shadow
        if abs(ny) < 0.5:
            if b < 0.12:
                col = scale(col, 1.12)
            elif b > 0.9:
                col = scale(col, 0.84)
        elif a < 0.08 or a > 0.92 or b < 0.08 or b > 0.92:
            col = scale(col, 1.06 if ny > 0 else 0.9)
        g = None
        # the crack in its back: a glowing core, a burnt dark rim and chipped pale lips
        ck = crack_amount(s)
        if ck:
            d, width = ck
            if d < width * 0.45:
                col = CRACK_HOT if d < width * 0.18 else CRACK_GLOW
                g = col
            elif d < width:
                col = CRACK_DARK
            elif d < width + 0.9:
                col = scale(col, 0.62)
            elif d < width + 1.6 and hash3(int(u), int(v), 5, 9) > 0.55:
                col = scale(col, 1.18)
        # the eyes: three diamonds under the brow
        if group == "cabeca" and nz < -0.9 and z < -1.4 and 53.3 < y < 55.2:
            for ex in (-2.5, 0.0, 2.5):
                dd = abs(x - ex) + abs(y - 54.5) * 1.0
                if dd < 1.05:
                    col = EYE if dd > 0.5 else CRACK_HOT
                    g = col
        # runes carved into the loincloth's hem
        if group in ("bone", "bone3") and 15.0 < y < 17.0:
            k = int(math.floor(x + 4))
            if (k % 3 != 1) and hash3(k, int(y), 1, 2) > 0.3:
                col = RUNE
                g = col
        acc.setdefault((u, v), []).append(col)
        if g:
            glow[(u, v)] = g
    img = Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0))
    for (u, v), cols in acc.items():
        c = [sum(ch) / len(cols) for ch in zip(*cols)]
        img.putpixel((u, v), tuple(max(0, min(255, int(round(ch)))) for ch in c) + (255,))
    glow_img = Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0))
    fury_img = Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0))
    for (u, v), c in glow.items():
        glow_img.putpixel((u, v), tuple(int(ch) for ch in c) + (255,))
        heat = min(255, 60 + int(max(c) - 170))
        fury_img.putpixel((u, v), (255, heat, 24, 255))
    return img, glow_img, fury_img


def main(path):
    samples = json.loads(Path(path).read_text())
    img, glow, fury = paint(samples)
    img.save(OUT / "portal_guardian.png")
    glow.save(OUT / "portal_guardian_glow.png")
    fury.save(OUT / "portal_guardian_glow_fury.png")
    print("wrote", OUT / "portal_guardian.png")


if __name__ == "__main__":
    main(sys.argv[1])
