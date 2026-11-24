"""1.54.0 assets: the drizzle's fine drops (textures/environment/drizzle.png).

Run from the repository root: python tools/otherside_154_assets.py
The texture is laid over a one-block-wide sheet of rain like the game's rain.png (64 px across a block, 64 px down it,
tiling down the column): a scatter of short, thin, soft drops, far apart.
"""
import random
from pathlib import Path

from PIL import Image

OUT = Path("src/main/resources/assets/otherside/textures/environment/drizzle.png")
W, H = 64, 256


def main():
    rnd = random.Random(1540)
    img = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    px = img.load()
    taken = []
    drops = 0
    while drops < 34:
        x = rnd.randrange(2, W - 2)
        y = rnd.randrange(0, H)
        # not too close to another drop (a drizzle is sparse)
        if any(abs(x - tx) < 4 and min(abs(y - ty), H - abs(y - ty)) < 14 for tx, ty in taken):
            continue
        taken.append((x, y))
        drops += 1
        length = rnd.randint(3, 6)
        peak = rnd.randint(150, 215)
        for i in range(length):
            # brightest at the bottom (the head of the falling drop), fading up its short tail
            k = (i + 1) / length
            a = int(peak * (0.35 + 0.65 * k))
            yy = (y + i) % H
            px[x, yy] = (225, 235, 255, a)
    OUT.parent.mkdir(parents=True, exist_ok=True)
    img.save(OUT)
    print("wrote", OUT)


if __name__ == "__main__":
    main()
