"""1.85.0: the atlas of the Rebirth Core's heart robot (run from the project root, before heart_185_model.js)."""
import random
from PIL import Image

OUT = 'src/main/resources/assets/otherside/textures/entity/rebirth_heart.png'
# tile: (base colour, noise); the order is the TILE table of heart_185_model.js
TILES = [(0xA62A22, 20), (0x741712, 14), (0x8A5A38, 26), (0x35363C, 8), (0x3AA8FF, 22), (0xFF8A22, 22),
         (0x9A9CA0, 12), (0x101820, 3), (0xB08A4A, 16), (0x17161A, 5), (0xFFE070, 20), (0xC24638, 18)]

r = random.Random(185)
img = Image.new('RGBA', (64, 64), (0, 0, 0, 0))
for i, (c, n) in enumerate(TILES):
    ox, oy = i % 4 * 16, i // 4 * 16
    for x in range(16):
        for y in range(16):
            d = r.randint(-n, n) + (r.randint(-n, n) if (x // 3 + y // 3) % 2 else 0) // 2
            p = [max(0, min(255, (c >> s & 255) + d)) for s in (16, 8, 0)]
            if i == 2 and r.random() < 0.18:  # rust eating the metal
                p = [150, 80 + r.randint(0, 20), 40]
            if i == 6 and (x % 6 == 1 and y % 6 == 1):  # rivets
                p = [225, 228, 232]
            if i in (0, 1, 11) and (x * 3 + y * 5) % 13 == 0:  # muscle fibres
                p = [max(0, v - 34) for v in p]
            img.putpixel((ox + x, oy + y), (*p, 255))
# the lens (tile 7): a ring and a green-cyan pupil, within its first 4 x 4 pixels
for x in range(4):
    for y in range(4):
        edge = x in (0, 3) or y in (0, 3)
        img.putpixel((48 + x, 16 + y), (30, 44, 52, 255) if edge else (60, 255, 220, 255))
img.putpixel((49, 17), (235, 255, 255, 255))
img.save(OUT)
print('wrote', OUT)
