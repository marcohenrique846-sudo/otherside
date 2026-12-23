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
        p[:, 0] = p[:, 0] * side
        return p
    # 1.90.2: large round eyes: a tall opening, the iris reaching from the lid to the lower line
    upper = curve([(.0168, .0815), (.0186, .0930), (.0262, .1040), (.0385, .1085), (.0508, .1050), (.0592, .0965), (.0622, .0880)])
    lower = curve([(.0622, .0880), (.0598, .0792), (.0520, .0736), (.0400, .0718), (.0272, .0732), (.0194, .0768), (.0168, .0815)])
    opening = shape(m(np.vstack([upper, lower])))
    lay(img, opening, '#F7F6FF')
    cx, cy, rx, ry = .0392, .0902, .0150, .0190
    ball = lambda kx, ky, dx=0, dy=0: shape(m(ellipse(cx + dx, cy + dy, rx * kx, ry * ky)))
    iris = Image.new('RGB', img.size, rgb('#F7F6FF'))
    lay(iris, ball(1, 1), '#4E2710')
    lay(iris, ball(.925, .94), gradient([(0, '#7E4210'), (.38, '#CF851A'), (.66, '#FFC636'), (1, '#FFF3A6')], cy + ry, cy - ry))
    lay(iris, ball(.68, .70, 0, .001), gradient([(0, '#6E360D'), (.5, '#C07412'), (1, '#FFD250')], cy + ry * .7, cy - ry * .7), .0007, .75)
    for k in range(30):
        # little rays round the pupil
        q = k / 30 * 2 * np.pi
        r0, r1 = .50, .80 + .07 * (k % 3)
        lay(iris, stroke(m([(cx + np.cos(q) * rx * r0, cy + np.sin(q) * ry * r0), (cx + np.cos(q) * rx * r1, cy + np.sin(q) * ry * r1)]), [.0007, .0001]),
            '#FFF0A8' if np.sin(q) < 0 else '#A05A10', .0001, .6)
    lay(iris, ball(.36, .43, 0, .0004), '#251007')
    lay(iris, ImageChops.subtract(ball(.87, .89), ball(.96, .92, 0, .0042)), '#FFFBDD', .0004, .9)
    lay(iris, shape(m(ellipse(cx - .0052 * side, cy + .0072, .0040, .0050, .3))), '#FFFFFF')
    lay(iris, shape(m(ellipse(cx + .0062 * side, cy - .0068, .0021, .0026))), '#FFFFFF')
    lay(iris, shape(m(ellipse(cx + .0012 * side, cy - .0118, .0010, .0010))), '#CFFBFF')
    img.paste(iris, (0, 0), ImageChops.multiply(opening, ball(1, 1)))
    # the lid's shadow on it
    drop = shape(m(np.vstack([upper + [0, .002], (upper - [0, .0062])[::-1]])))
    lay(img, ImageChops.multiply(opening, drop.filter(ImageFilter.GaussianBlur(.0005 * W / WIDE))), Image.composite(Image.eval(img, lambda v: int(v * .72)), img, opening), 0, .85)
    # the lashes: a heavy arch over the eye, long ones swept out at its corner, a few short ones below
    ink = '#1B1726'
    lay(img, stroke(m([(.0160, .0790), (.0176, .0925), (.0256, .1052), (.0385, .1105), (.0516, .1068), (.0606, .0975), (.0634, .0880)]), [.0006, .0030, .0052, .0056, .0050, .0040, .0010]), ink)
    for pts, w in (([(.0555, .1030), (.0640, .1032), (.0722, .1000)], .0044), ([(.0600, .0965), (.0660, .0955), (.0702, .0928)], .0034), ([(.0490, .1085), (.0565, .1118), (.0628, .1122)], .0030),
                   ([(.0205, .0975), (.0178, .1008), (.0165, .1040)], .0018), ([(.0172, .0900), (.0150, .0922), (.0140, .0945)], .0014)):
        lay(img, stroke(m(pts), [w, w * .6, .0002]), ink)
    lay(img, stroke(m([(.0628, .0862), (.0600, .0785), (.0520, .0730), (.0420, .0712), (.0330, .0716)]), [.0014, .0018, .0014, .0008, .0001]), '#2E2032')
    for pts, w in (([(.0600, .0790), (.0640, .0768), (.0668, .0762)], .0018), ([(.0560, .0752), (.0592, .0722), (.0615, .0712)], .0016), ([(.0505, .0728), (.0525, .0700), (.0542, .0690)], .0012),
                   ([(.0235, .0742), (.0222, .0722)], .0007)):
        lay(img, stroke(m(pts), [w, w * .6, .0001]), '#2E2032')
    lay(img, stroke(m([(.0205, .1050), (.0310, .1140), (.0440, .1160), (.0560, .1112)]), [.0002, .0009, .0010, .0002]), '#B2736F')
    # the brow: thin, high, arched
    lay(img, stroke(m([(.0195, .1290), (.0320, .1342), (.0470, .1348), (.0620, .1275)]), [.0008, .0017, .0016, .0002]), '#8B8CB4')
    # warmth on the cheek
    lay(img, shape(m(ellipse(.0500, .0610, .0125, .0055))), '#F59A95', .0045, .42)
    for k in range(3):
        x = .0435 + k * .0045
        lay(img, stroke(m([(x, .0590), (x + .0022, .0630)]), [.0002, .0007]), '#EE8078', .0002, .55)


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
