"""The older Mit's face, painted (1.90.1). Run with a Python that has Pillow: python tools/mit_older/face_texture.py out.png [mouth]

The picture is the front of the head: 0.22 m wide and 0.27 m tall, from 1 cm under the chin; painted white where the skin's own colour
is (the material multiplies it).
"""
import sys

import numpy as np
from PIL import Image, ImageChops, ImageDraw, ImageFilter

SIZE, SS = 2048, 2
W = SIZE * SS
WIDE, TALL, LOW = 0.22, 0.27, -0.01


def px(p):
    p = np.asarray(p, float)
    return [(float((x + WIDE / 2) / WIDE * W), float((1 - (y - LOW) / TALL) * W)) for x, y in p]


def curve(points, n=24):
    p = np.asarray(points, float)
    q = np.vstack([2 * p[0] - p[1], p, 2 * p[-1] - p[-2]])
    out = []
    for i in range(1, len(q) - 2):
        for t in np.linspace(0, 1, n, endpoint=False):
            a, b, c, d = q[i - 1:i + 3]
            out.append(0.5 * (2 * b + (c - a) * t + (2 * a - 5 * b + 4 * c - d) * t ** 2 + (3 * b - a - 3 * c + d) * t ** 3))
    return np.array(out + [p[-1]])


def shape(points, closed_curve=False):
    m = Image.new('L', (W, W), 0)
    ImageDraw.Draw(m).polygon(px(points), fill=255)
    return m


def stroke(points, widths):
    """A brush line whose width changes along it."""
    c = curve(points)
    w = np.interp(np.linspace(0, 1, len(c)), np.linspace(0, 1, len(widths)), widths)
    t = np.gradient(c, axis=0)
    t /= np.maximum(np.linalg.norm(t, axis=1, keepdims=True), 1e-12)
    n = np.stack([-t[:, 1], t[:, 0]], 1) * w[:, None] / 2
    return shape(np.vstack([c + n, (c - n)[::-1]]))


def rgb(h):
    return tuple(int(h[i:i + 2], 16) for i in (1, 3, 5))


def lay(img, mask, color, blur=0, strength=1.0):
    if blur:
        mask = mask.filter(ImageFilter.GaussianBlur(blur * W / WIDE))
    if strength < 1:
        mask = mask.point(lambda v: int(v * strength))
    img.paste(Image.new('RGB', img.size, rgb(color)) if isinstance(color, str) else color, (0, 0), mask)


def ellipse(cx, cy, rx, ry, turn=0.0, n=160):
    a = np.linspace(0, 2 * np.pi, n)
    x, y = np.cos(a) * rx, np.sin(a) * ry
    return np.stack([cx + x * np.cos(turn) - y * np.sin(turn), cy + x * np.sin(turn) + y * np.cos(turn)], 1)


def gradient(stops, top, bottom):
    """Rows of colour between two heights."""
    y = (1 - np.arange(W) / W) * TALL + LOW
    t = np.clip((top - y) / (top - bottom), 0, 1)
    c = np.stack([np.interp(t, [s for s, _ in stops], [rgb(h)[i] for _, h in stops]) for i in range(3)], -1)
    return Image.fromarray(np.repeat(c[:, None, :], W, 1).astype(np.uint8))


def eye(img, side):
    """One eye; drawn as her left (+x), mirrored for the other."""
    def m(pts):
        p = np.array(pts, float)
        p[:, 0] = (p[:, 0] - .037) * 1.20 + .0395
        p[:, 1] = (p[:, 1] - .0915) * (1.16 - .10 * np.clip((p[:, 1] - .0915) / .012, 0, 1)) + .0905
        p[:, 0] = p[:, 0] * side
        return p
    # the opening: inner corner, the lid's arch, the outer corner lifted, the lower lid
    upper = curve([(.0185, .0885), (.0225, .0985), (.0320, .1050), (.0430, .1050), (.0520, .0990), (.0560, .0925)])
    lower = curve([(.0560, .0925), (.0515, .0835), (.0420, .0785), (.0300, .0785), (.0220, .0825), (.0185, .0885)])
    opening = shape(m(np.vstack([upper, lower])))
    lay(img, opening, '#F7F6FF')
    white = Image.new('RGB', img.size, rgb('#F7F6FF'))
    # the iris: gold, deep under the lid and bright below, a dark ring, an upright pupil
    cx, cy, rx, ry = .0365, .0915, .0112, .0148
    iris = Image.new('RGB', img.size, rgb('#F7F6FF'))
    lay(iris, shape(m(ellipse(cx, cy, rx, ry))), '#5A2E12')
    lay(iris, shape(m(ellipse(cx, cy, rx * .915, ry * .93))), gradient([(0, '#8A4A12'), (.35, '#D98E1C'), (.62, '#FFC93A'), (1, '#FFF2A0')], cy + ry, cy - ry))
    lay(iris, shape(m(ellipse(cx, cy + .0010, rx * .66, ry * .70))), gradient([(0, '#7A3C0E'), (.5, '#C67A14'), (1, '#FFD452')], cy + ry * .7, cy - ry * .7), .0006, .75)
    for k in range(26):
        # little rays round the pupil
        a = k / 26 * 2 * np.pi
        r0, r1 = .50, .80 + .08 * (k % 3)
        lay(iris, stroke([(cx + np.cos(a) * rx * r0, cy + np.sin(a) * ry * r0), (cx + np.cos(a) * rx * r1, cy + np.sin(a) * ry * r1)], [.0006, .0001]) if side > 0 else
            stroke(m([(cx + np.cos(a) * rx * r0, cy + np.sin(a) * ry * r0), (cx + np.cos(a) * rx * r1, cy + np.sin(a) * ry * r1)]), [.0006, .0001]),
            '#FFF0A8' if np.sin(a) < 0 else '#A85C10', .0001, .65)
    lay(iris, shape(m(ellipse(cx, cy + .0002, rx * .36, ry * .46))), '#2A1208')
    # a cyan breath of her magic at the bottom of the iris
    lay(iris, ImageChops.subtract(shape(m(ellipse(cx, cy, rx * .86, ry * .88))), shape(m(ellipse(cx, cy + .0035, rx * .95, ry * .90)))), '#FFFBDD', .0003, .9)
    lay(iris, shape(m(ellipse(cx - .0030 * side, cy + .0062, .0030, .0036, .3))), '#FFFFFF')
    lay(iris, shape(m(ellipse(cx + .0044 * side, cy - .0058, .0015, .0018))), '#FFFFFF')
    lay(iris, shape(m(ellipse(cx + .0008 * side, cy - .0088, .0008, .0008))), '#CFFBFF')
    img.paste(iris, (0, 0), ImageChops.multiply(opening, shape(m(ellipse(cx, cy, rx, ry)))))
    # the lid's shadow on it
    drop = shape(m(np.vstack([upper + [0, .002], (upper - [0, .0052])[::-1]])))
    lay(img, ImageChops.multiply(opening, drop.filter(ImageFilter.GaussianBlur(.0004 * W / WIDE))), Image.composite(Image.eval(img, lambda v: int(v * .72)), img, opening), 0, .85)
    # the lashes: a thick lid line with a wing, three lashes, a fold over it, a thin lower line
    ink = '#1B1726'
    lay(img, stroke(m([(.0172, .0868), (.0222, .0990), (.0320, .1062), (.0435, .1063), (.0535, .1005), (.0608, .0945)]), [.0008, .0022, .0032, .0040, .0050, .0006]), ink)
    lay(img, stroke(m([(.0530, .0985), (.0585, .0975), (.0640, .0985)]), [.0040, .0024, .0002]), ink)
    lay(img, stroke(m([(.0500, .1040), (.0560, .1055), (.0608, .1085)]), [.0032, .0020, .0002]), ink)
    lay(img, stroke(m([(.0545, .0960), (.0572, .0905), (.0578, .0865)]), [.0030, .0016, .0003]), ink)
    lay(img, stroke(m([(.0565, .0862), (.0520, .0815), (.0440, .0783), (.0360, .0773)]), [.0016, .0013, .0008, .0001]), '#3A2A3C')
    lay(img, stroke(m([(.0535, .0828), (.0568, .0806)]), [.0011, .0002]), '#3A2A3C')
    lay(img, stroke(m([(.0245, .1062), (.0330, .1120), (.0440, .1126), (.0545, .1078)]), [.0002, .0009, .0010, .0002]), '#B2736F')
    # the brow: slender, calm, a little stern
    lay(img, stroke(m([(.0165, .1195), (.0270, .1245), (.0420, .1275), (.0585, .1215)]), [.0016, .0030, .0026, .0004]), '#8B8CB4')
    # warmth on the cheek
    lay(img, shape(m(ellipse(.0480, .0655, .0125, .0060))), '#F59A95', .0045, .42)
    for k in range(3):
        x = .0435 + k * .0045
        lay(img, stroke(m([(x, .0632), (x + .0022, .0672)]), [.0002, .0007]), '#EE8078', .0002, .55)


def main(out, mouth='calm'):
    img = Image.new('RGB', (W, W), (255, 255, 255))
    for side in (1, -1):
        eye(img, side)
    # the nose: a touch of shadow at its side and a spark on its tip
    lay(img, shape(curve([(-.0008, .0585), (.0030, .0548), (.0022, .0522), (-.0022, .0520), (-.0008, .0585)])), '#E59A90', .0004, .8)
    lay(img, shape(ellipse(-.0008, .0588, .0011, .0016)), '#FFFFFF', .0003, .9)
    # the mouth: a quiet smile that knows something
    if mouth == 'calm':
        lay(img, stroke([(-.0125, .0338), (-.0070, .0318), (0, .0324), (.0070, .0318), (.0135, .0348)], [.0006, .0013, .0010, .0013, .0005]), '#9C3F4C')
        lay(img, stroke([(-.0138, .0330), (-.0125, .0350)], [.0002, .0007]), '#9C3F4C')
        lay(img, stroke([(.0128, .0338), (.0148, .0362)], [.0008, .0002]), '#9C3F4C')
        lay(img, shape(ellipse(0, .0270, .0056, .0016)), '#F0A29C', .0008, .75)
    img.resize((SIZE, SIZE), Image.LANCZOS).save(out)


if __name__ == '__main__':
    main(*sys.argv[1:])
