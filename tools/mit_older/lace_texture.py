"""A strip of white lace that repeats sideways (1.90.1): python tools/mit_older/lace_texture.py out.png"""
import sys

from PIL import Image, ImageDraw

W, H, S = 256, 256, 4
img = Image.new('RGBA', (W * S, H * S), (232, 235, 250, 0))
d = ImageDraw.Draw(img)


def disc(x, y, r, c, ry=None):
    ry = ry or r
    for k in (-1, 0, 1):
        d.ellipse([(x - r + k * W) * S, (y - ry) * S, (x + r + k * W) * S, (y + ry) * S], fill=c)


white, edge, hole = (255, 255, 255, 255), (196, 203, 232, 255), (0, 0, 0, 0)
# (the strip hangs from the top of the picture)
d.rectangle([0, 0, W * S, 120 * S], fill=white)
for x in (0, 128):
    disc(x + 64, 140, 66, edge, 100)
for x in (0, 128):
    disc(x + 64, 140, 60, white, 94)
d.rectangle([0, 0, W * S, 30 * S], fill=white)
d.rectangle([0, 30 * S, W * S, 35 * S], fill=edge)
for k in range(8):
    disc(16 + k * 32, 56, 8, edge)
    disc(16 + k * 32, 56, 6, hole)
for x in (64, 192):
    for px, py in ((0, -34), (-26, -8), (26, -8), (-17, 24), (17, 24)):
        disc(x + px, 142 + py, 13, edge, 15)
        disc(x + px, 142 + py, 10, hole, 12)
    disc(x, 142, 7, edge)
    for k in range(-3, 4):
        disc(x + k * 16, 226 - abs(k) ** 1.7 * 6, 4.5, edge)
        disc(x + k * 16, 226 - abs(k) ** 1.7 * 6, 3, hole)
img = img.resize((W, H), Image.LANCZOS)
img.transpose(Image.FLIP_TOP_BOTTOM).transpose(Image.FLIP_TOP_BOTTOM).save(sys.argv[1])
