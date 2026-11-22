# 1.43.0: the texture of the thick cables in Saf's arena (from her monitor and her arms up to the ceiling), drawn as square
# tubes by client/renderer/SafCables: across (u) the four faces of the tube, 4 px each; along (v) one band, repeated.
# Dark rubber shaded at the edges, a cyan stripe on one face, and a steel ring at the top of each band. Run from the repo root.
import os
import random

from PIL import Image

OUT = os.path.join('src', 'main', 'resources', 'assets', 'otherside', 'textures', 'entity', 'saf_cable.png')


def main():
    random.seed(43)
    size = 16
    img = Image.new('RGBA', (size, size))
    px = img.load()
    for v in range(size):
        for u in range(size):
            face, x = divmod(u, 4)
            # rubber, lit on the top face, darker underneath, a crease at each face's edge
            base = [46, 50, 58][0] + (6 if face == 0 else -6 if face == 2 else 0)
            shade = -10 if x in (0, 3) else 0
            n = random.randint(-3, 3)
            c = base + shade + n
            colour = (c, c + 3, c + 8, 255)
            if face == 1 and x in (1, 2):
                # the stripe: cyan, a little brighter in the middle
                colour = (40 + n, 200 + n, 235, 255) if x == 1 else (70 + n, 225 + n, 250, 255)
            if v < 2:
                # the steel ring
                s = 150 + (20 if v == 0 else -15) + (-25 if x in (0, 3) else 0) + n
                colour = (s, s + 2, s + 6, 255)
            elif v == 2:
                # its shadow on the rubber
                colour = tuple(max(0, k - 18) for k in colour[:3]) + (255,)
            px[u, v] = colour
    img.save(OUT)
    print('wrote', OUT)


if __name__ == '__main__':
    main()
