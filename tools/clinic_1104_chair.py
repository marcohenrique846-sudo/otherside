"""
1.104.0: the Surgery Table as the chair of Marco's sheet (F:/Mod/assets/CadeiraCyberReferencia.png: front, three quarters,
side, back): its shape is written down here in the sheet's own pixels (one is 0.75 of a pixel of a block), its faces are read
from the sheet where the sheet shows them straight on and painted in the same colours where it does not.

Axes: x across (the sheet's front view, left to right), y up from the floor, z toward the front of the chair.

Writes: textures/block/surgery_chair.png; models/block/surgery_table.json (only its crumbs); models/item/surgery_table.json
+ .obj (with the arms, at rest); mesh/surgery_chair.json (every part with its quads, for the chair in the world and in the
surgery's menu); blockbench/surgery_chair.bbmodel.

Run from the repo root: python tools/clinic_1104_chair.py [preview.png]
"""
import base64
import io
import json
import math
import os
import sys
import uuid

import numpy as np
from PIL import Image

A = 'src/main/resources/assets/otherside'
SHEET = 'F:/Mod/assets/CadeiraCyberReferencia.png'
SCALE = 0.75
SIZE = 128
S = 5.985                                   # the sheet's pixels to one of the model's
sheet = np.array(Image.open(SHEET).convert('RGB')).astype(float)
rng = np.random.default_rng(1104)

# ------------------------------------------------------------------ colours
STEEL = [(44, 44, 47), (58, 58, 61), (76, 76, 80), (94, 95, 98), (114, 116, 118), (142, 143, 146), (172, 172, 175)]
LEATHER = [(33, 27, 27), (43, 34, 34), (56, 46, 44), (66, 56, 53), (76, 66, 62), (88, 76, 71)]
COPPER = [(92, 48, 44), (126, 70, 58), (158, 92, 62), (188, 122, 72), (214, 154, 92), (232, 184, 122)]
GLASS = [(38, 74, 76), (56, 100, 100), (84, 128, 132), (118, 160, 168)]
RUBBER = [(26, 26, 28), (38, 38, 41), (52, 52, 56), (70, 70, 74)]
CYAN = [(64, 176, 184), (112, 226, 230), (176, 246, 246)]
REDS = [(96, 2, 6), (148, 10, 14), (214, 24, 24), (244, 120, 104)]


def patchy(w, h, tones, weights, cell=2):
    """Two or three near tones in clusters, as the sheet's plain surfaces have."""
    out = np.zeros((h, w, 3))
    gh, gw = h // cell + 2, w // cell + 2
    pick = rng.choice(len(tones), size=(gh, gw), p=weights)
    oy, ox = rng.integers(0, cell, 2)
    for y in range(h):
        for x in range(w):
            out[y, x] = tones[pick[(y + oy) // cell, (x + ox) // cell]]
    return out


def steel(w, h, mid=2, edge=True, rivet=False):
    t = patchy(w, h, [STEEL[mid], STEEL[mid + 1], STEEL[max(0, mid - 1)]], [0.6, 0.25, 0.15])
    if edge and w > 2 and h > 1:
        t[0, :] = STEEL[min(6, mid + 2)]
        t[:, 0] = STEEL[min(6, mid + 1)]
        t[:, -1] = STEEL[mid]
        if h > 2:
            t[-1, :] = STEEL[max(0, mid - 1)]
    if rivet and w > 3 and h > 2:
        cy, cx = h // 2, w // 2
        t[cy - 1:cy + 1, cx - 1:cx + 1] = STEEL[mid + 2]
        t[cy, cx] = STEEL[0]
    return t


def dark(w, h):
    return patchy(w, h, [STEEL[0], STEEL[1], (36, 35, 38)], [0.5, 0.3, 0.2])


def rails(w, h):
    """An arm's beam: a light rail on either side of a dark groove."""
    t = np.zeros((h, w, 3))
    for y in range(h):
        k = (y * 3 // max(1, h)) % 3
        lit = [STEEL[6], STEEL[5], STEEL[4]][k]
        for x in range(w):
            if x == 0:
                t[y, x] = lit
            elif x == w - 1:
                t[y, x] = [STEEL[5], STEEL[4], STEEL[4]][k]
            else:
                t[y, x] = STEEL[2] if (x + y // 2) % 3 else STEEL[1]
    return t


def copper(w, h, middle=None):
    t = patchy(w, h, [COPPER[3], COPPER[4], COPPER[2]], [0.6, 0.2, 0.2])
    t[0, :] = COPPER[4]
    if w > 1:
        t[:, 0] = COPPER[4]
        t[:, -1] = COPPER[3]
    if h > 1:
        t[-1, :] = COPPER[2]
    t[0, 0] = COPPER[5]
    if middle is not None and w > 2 and h > 2:
        t[1:-1, 1:-1] = COPPER[1]
        cy, cx = (h - 1) / 2, (w - 1) / 2
        for y in range(1, h - 1):
            for x in range(1, w - 1):
                if abs(y - cy) <= 0.5 and abs(x - cx) <= 0.5:
                    t[y, x] = middle[(x + y) % len(middle)]
                elif y == 1:
                    t[y, x] = COPPER[0]
    return t


def leather(w, h, cols=None, rows=None):
    """Padding, puffed between its seams, a stud where they cross."""
    t = patchy(w, h, [LEATHER[3], LEATHER[4], LEATHER[2]], [0.55, 0.25, 0.2])
    t[0, :] = LEATHER[4]
    t[-1, :] = LEATHER[1]
    t[:, 0] = LEATHER[2]
    t[:, -1] = LEATHER[2]
    for c in cols or []:
        t[:, c] = LEATHER[1]
    for r in rows or []:
        t[r, :] = LEATHER[1]
    for c in cols or []:
        for r in rows or []:
            t[r, c] = (82, 76, 71)
    return t


VIEWS = {'front': (162.0, 520.5, 1), 'side': (676.1, 520.0, 1), 'back': (896.9, 520.5, -1)}


def read(view, a0, a1, y0, y1, w=None, h=None, gain=1.12):
    """The sheet's own pixels of a box of a view (model coordinates), each the middle of its cell."""
    cx, ground, way = VIEWS[view]
    w = w or max(1, round(abs(a1 - a0)))
    h = h or max(1, round(y1 - y0))
    t = np.zeros((h, w, 3))
    xs = sorted((cx + way * a0 * S, cx + way * a1 * S))
    for r in range(h):
        for c in range(w):
            X0 = xs[0] + (xs[1] - xs[0]) * (c + 0.3) / w
            X1 = xs[0] + (xs[1] - xs[0]) * (c + 0.7) / w
            Y0 = ground - y1 * S + (y1 - y0) * S * (r + 0.3) / h
            Y1 = ground - y1 * S + (y1 - y0) * S * (r + 0.7) / h
            cell = sheet[int(Y0):int(Y1) + 1, int(X0):int(X1) + 1].reshape(-1, 3)
            t[r, c] = np.median(cell, axis=0)
    return np.clip(t * gain, 0, 255)


def flip(t):
    return t[:, ::-1]


def lit(t, rows, cols, tones):
    """Marks texels that shine: the texture takes their colour and {@code glow} remembers them."""
    t = np.array(t)
    g = np.zeros(t.shape[:2], bool)
    for i, r in enumerate(rows):
        for j, c in enumerate(cols):
            t[r, c] = tones[(i + j) % len(tones)]
            g[r, c] = True
    return t, g


# ------------------------------------------------------------------ shape
FACES = {
    'north': (lambda f, t: (t[0], t[1], f[2]), (-1, 0, 0), (0, -1, 0), (0, 0, -1), (0, 1)),
    'south': (lambda f, t: (f[0], t[1], t[2]), (1, 0, 0), (0, -1, 0), (0, 0, 1), (0, 1)),
    'east': (lambda f, t: (t[0], t[1], t[2]), (0, 0, -1), (0, -1, 0), (1, 0, 0), (2, 1)),
    'west': (lambda f, t: (f[0], t[1], f[2]), (0, 0, 1), (0, -1, 0), (-1, 0, 0), (2, 1)),
    'up': (lambda f, t: (f[0], t[1], f[2]), (1, 0, 0), (0, 0, 1), (0, 1, 0), (0, 2)),
    'down': (lambda f, t: (f[0], f[1], t[2]), (1, 0, 0), (0, 0, -1), (0, -1, 0), (0, 2)),
}
boxes = []


def box(group, name, f, t, paint, rot=None, at=None, **faces):
    """paint(face, w, h) -> texture (or (texture, glow)); faces: textures given by themselves; rot: degrees round x, y, z at ``at``."""
    boxes.append({'group': group, 'name': name, 'f': f, 't': t, 'rot': rot or (0, 0, 0), 'at': at or (0, 0, 0), 'paint': paint, 'faces': faces})


def both(group, name, x0, x1, y0, y1, z0, z1, paint, **faces):
    """The same at the left and, mirrored, at the right."""
    box(group, name + '_r', (x0, y0, z0), (x1, y1, z1), paint, **faces)
    swap = {'east': 'west', 'west': 'east'}
    box(group, name + '_l', (-x1, y0, z0), (-x0, y1, z1), paint, **{swap.get(k, k): v for k, v in faces.items()})


def sides(side, up=None, down=None):
    return lambda face, w, h: (up or side)(w, h) if face == 'up' else (down or dark)(w, h) if face == 'down' else side(w, h)


BACK = {'rot': (-3.7, 0, 0), 'at': (0, 17.6, -7)}


def shape():
    # the foot
    base = read('front', -8, 8, 0, 5.4, 16, 5)
    top = steel(16, 16, 2)
    top[1:-1, 1:-1] = patchy(14, 14, [STEEL[2], STEEL[3], STEEL[1]], [0.6, 0.25, 0.15])
    top[:, 0] = top[:, -1] = top[0, :] = top[-1, :] = STEEL[5]
    box('base', 'foot', (-8, 0, -8), (8, 5.4, 8), None, south=base, north=flip(base), east=base, west=flip(base), up=top, down=dark(16, 16))
    for turn in range(4):
        toe(turn)
    bel = lambda w, h: leather(w, h)
    box('base', 'bellows_low', (-4, 5.4, -4), (4, 8.8, 4), sides(bel))

    def glass(w, h):
        t = np.zeros((h, w, 3))
        for x in range(w):
            t[:, x] = GLASS[[0, 1, 2, 3, 2, 1, 0, 0][x]]
        t[0] *= 0.85
        return t
    box('base', 'glass', (-3, 8.8, -3), (3, 10.8, 3), lambda face, w, h: (glass(w, h), np.ones((h, w), bool)) if face in ('north', 'south', 'east', 'west') else dark(w, h))
    box('base', 'bellows_high', (-4, 10.8, -4), (4, 13.75, 4), sides(bel))
    for s in (-1, 1):
        x = 5.4 * s
        for y in (5.4, 11.35):
            end = read('front', x - 1.4, x + 1.4, y, y + 2.4, 3, 3)
            box('base', 'piston_end', (x - 1.4, y, 3.9), (x + 1.4, y + 2.4, 6.7), lambda face, w, h: end if h == 3 and face not in ('up', 'down') else copper(w, h, [COPPER[1]]))
        box('base', 'piston', (x - 0.75, 7.8, 4.55), (x + 0.75, 11.35, 6.05), lambda face, w, h: rails(max(2, w), h)[:, :w])

    # the seat
    sf = read('front', -8.85, 8.85, 13.75, 17.6, 18, 4)
    sfs = np.concatenate([sf[:, :9], sf[:, 8:9], sf[:, 9:]], axis=1)
    seat_top = steel(18, 19, 3)
    box('seat', 'frame', (-8.85, 13.75, -9.05), (8.85, 17.6, 9.7), None, south=sf, north=read('back', 8.85, -8.85, 13.75, 17.6, 18, 4),
        east=sfs, west=flip(sfs), up=seat_top, down=dark(18, 19))
    cushion = leather(16, 13, [5, 10], [4, 9])
    front = read('front', -7.9, 7.9, 17.6, 20.9, 16, 3)
    box('seat', 'cushion', (-7.9, 17.6, -4.5), (7.9, 20.8, 8.8), lambda face, w, h: leather(w, h, [4, 9] if face in ('east', 'west') else None), south=front, up=cushion)
    both('seat', 'post_back', 9.5, 11.2, 18.0, 23.7, -3.0, -1.1, lambda face, w, h: rails(max(3, w), h)[:, :w])
    both('seat', 'post_front', 9.5, 11.2, 18.0, 23.7, 2.0, 4.0, lambda face, w, h: rails(max(3, w), h)[:, :w])
    def joint(w, h):
        t = patchy(w, h, [COPPER[2], COPPER[1]], [0.7, 0.3])
        t[:, 1:-1] = COPPER[4]
        t[0, :] = COPPER[2]
        t[-1, 1:-1] = COPPER[3]
        return t
    light = lit(np.where(np.ones((4, 4, 3)), COPPER[2], 0), (1, 2), (1, 2), CYAN)
    light[0][0, :] = light[0][:, 0] = COPPER[3]
    both('seat', 'joint_back', 8.85, 11.7, 14.6, 18.4, -3.9, -0.35, sides(joint, lambda w, h: copper(w, h, [COPPER[1]])), east=light)
    both('seat', 'joint_front', 8.85, 11.7, 14.6, 18.4, 1.1, 4.65, sides(joint, lambda w, h: copper(w, h, [COPPER[1]])), east=light)
    both('seat', 'rest', 8.65, 12.05, 23.7, 25.6, -5.1, 5.9, sides(lambda w, h: steel(w, h, 3)))
    both('seat', 'rest_pad', 8.75, 11.95, 25.6, 26.75, -4.9, 5.9, sides(lambda w, h: leather(w, h), lambda w, h: leather(w, h)))
    knob = read('front', 8.6, 12.1, 23.7, 26.4, 4, 3)
    both('seat', 'rest_end', 8.6, 12.1, 23.7, 26.5, 5.9, 8.9, sides(copper, lambda w, h: copper(w, h, [COPPER[1], REDS[3]])), south=knob)

    # the back
    rear = read('back', 8, -8, 17.6, 39.3, 16, 22)
    plain = patchy(16, 22, [STEEL[0], (38, 36, 39), STEEL[1]], [0.5, 0.3, 0.2])
    rear[9:, 3:13] = plain[9:, 3:13]
    rear[2:9, 2:14] = plain[2:9, 2:14]
    side_plate = steel(4, 22, 3)
    side_plate[2:-2, 1:3] = patchy(2, 18, [STEEL[1], STEEL[2]], [0.6, 0.4])
    frame_top = steel(16, 4, 3)
    frame_top[1:3, 3:13] = patchy(10, 2, [STEEL[1], STEEL[2]], [0.5, 0.5])
    face = steel(16, 22, 3)
    box('back', 'frame', (-8, 17.6, -9.7), (8, 39.3, -5.6), None, **BACK, south=face, north=rear, east=side_plate, west=flip(side_plate), up=frame_top, down=dark(16, 4))
    pad = read('front', -7, 7, 21.3, 38.3, 14, 17)
    pad = np.concatenate([pad, pad[-4:] * 0.8], axis=0)
    box('back', 'pad', (-7, 17.7, -5.6), (7, 38.3, -3.85), sides(lambda w, h: leather(w, h, rows=[5, 12] if h > 8 else None), lambda w, h: leather(w, h)), **BACK, south=pad)
    box('back', 'housing', (-5, 18.8, -12.3), (5, 30.6, -9.7), sides(lambda w, h: steel(w, h, 1), lambda w, h: steel(w, h, 2)), **BACK, north=read('back', 5, -5, 18.8, 30.6, 10, 12))
    for s in (-1, 1):
        x = 4.55 * s
        v = read('back', x + 1.55, x - 1.55, 31.6, 37.4, 3, 6)
        g = np.zeros((6, 3), bool)
        g[1:5] = True
        v[1:5] = np.clip(v[1:5] * 1.15, 0, 255)
        box('back', 'vent', (x - 1.55, 31.6, -10.7), (x + 1.55, 37.4, -9.7), sides(copper), **BACK, north=(v, g))
    sp = read('back', 2.1, -2.1, 32.4, 44.2, 4, 12)
    edge = lambda w, h: steel(w, h, 2, edge=False)
    box('back', 'spine', (-2.1, 35.6, -13.7), (2.1, 41.5, -12.3), sides(edge), north=sp[3:9])
    box('back', 'spine_high', (-2.1, 41.0, -13.7), (2.1, 44.6, -12.3), sides(edge), rot=(38, 0, 0), at=(0, 41.3, -13.7), north=sp[0:3])
    box('back', 'spine_low', (-2.1, 32.2, -13.7), (2.1, 35.9, -12.3), sides(edge), rot=(-38, 0, 0), at=(0, 35.7, -13.7), north=sp[8:12])
    box('back', 'spine_root', (-2.5, 31.2, -12.6), (2.5, 34.6, -10.6), sides(lambda w, h: dark(w, h)))
    low = read('back', 4, -4, 13.75, 18.7, 8, 5)
    box('back', 'belly', (-4, 13.75, -11.2), (4, 18.8, -8.9), sides(dark), north=low)
    hose = sides(lambda w, h: patchy(w, h, RUBBER[:3], [0.4, 0.4, 0.2], 1), lambda w, h: patchy(w, h, RUBBER[1:], [0.4, 0.4, 0.2], 1))
    for (z0, z1), (y0, y1) in [((-10.3, -9.0), (12.5, 13.9)), ((-9.3, -8.0), (11.0, 12.9)), ((-8.2, -6.8), (9.9, 11.4)), ((-7.0, -5.0), (9.1, 10.3)), ((-5.3, -2.9), (9.0, 10.0))]:
        box('back', 'cable', (-0.65, y0, z0), (0.65, y1, z1), hose)
    both('back', 'axle', 7.9, 9.0, 33.6, 37.2, -10.2, -7.4, sides(lambda w, h: dark(w, h)))

    # the headrest
    hs = read('side', -11.2, -6.9, 40.9, 46.9, 4, 6)
    ht = steel(10, 4, 3)
    ht[1:3, 1:9] = patchy(8, 2, [STEEL[0], STEEL[1]], [0.5, 0.5])
    ht[2, :] = STEEL[5]
    ht[1, 1] = ht[1, 8] = COPPER[1]
    ht[2, 1] = ht[2, 8] = COPPER[2]
    hf = read('front', -5.25, 5.25, 40.9, 46.9, 10, 6)
    hb = read('back', 5.25, -5.25, 40.9, 46.9, 10, 6)
    hb[3:, 3:7] = patchy(4, 3, [STEEL[0], STEEL[1]], [0.5, 0.5])
    box('back', 'head', (-5.25, 40.9, -11.2), (5.25, 46.9, -6.9), None, south=hf, north=hb, west=hs, east=flip(hs), up=ht, down=dark(10, 4))
    hp = read('front', -4.25, 4.25, 41.0, 46.8, 8, 6)
    box('back', 'head_pad', (-4.25, 41.0, -6.9), (4.25, 46.8, -6.15), sides(lambda w, h: leather(w, h), lambda w, h: leather(w, h)), south=hp)
    box('back', 'neck', (-2, 39.1, -10.8), (2, 41.0, -9.0), sides(dark))

    # the shoulders (part of the back) and the arms, each part in a frame of its own: -y along the arm, +z the front
    for s, side in ((-1, 'l'), (1, 'r')):
        sh = read('front', 8.7 * s, 13.1 * s, 33.3, 37.7, 4, 4)
        shb = read('back', 13.1 * s, 8.7 * s, 33.3, 37.7, 4, 4)
        for t in (sh, shb):
            t[1:3, 1:3][t[1:3, 1:3].sum(-1) > 380] = (104, 112, 114)
        box('back', 'shoulder_' + side, (min(8.7 * s, 13.1 * s), 33.3, -11.05), (max(8.7 * s, 13.1 * s), 37.7, -6.35),
            sides(lambda w, h: copper(w, h, [STEEL[3]]), lambda w, h: copper(w, h, [REDS[3], COPPER[1]])), south=sh, north=shb)
        up = 'upper_' + side
        box(up, 'beam', (-1.5, -9.2, -1.7), (1.5, -1.2, 1.7), lambda face, w, h: rails(w, h) if h > 4 else dark(w, h))
        # the hose over the shoulder, on the arm's outer side
        for a0, a1, o0, o1 in ((0.5, 1.8, 1.5, 2.8), (1.4, 2.7, 2.5, 3.7), (2.6, 3.7, 2.9, 4.1), (3.4, 6.9, 3.5, 4.8), (6.6, 7.9, 2.5, 3.8), (7.7, 8.9, 1.9, 3.1), (8.5, 9.6, 0.9, 2.2)):
            lo, hi = (-o1, -o0) if s < 0 else (o0, o1)
            box(up, 'hose', (lo, -a1, -0.7), (hi, -a0, 0.7), hose)
        fo = 'fore_' + side
        elbow = lit(steel(5, 4, 3), (1, 2), (2,), CYAN)
        elbow[0][1:3, 1] = elbow[0][1:3, 3] = STEEL[1]
        wide = np.array(elbow[0])
        wide[1:3, 1:4] = STEEL[1]
        wide = lit(wide, (1, 2), (1, 2), CYAN)
        small = steel(5, 5, 2)
        box(fo, 'elbow', (-2.3, -2.05, -2.3), (2.3, 2.05, 2.3), None, south=wide, north=wide, east=elbow, west=elbow, up=small, down=dark(5, 5))
        box(fo, 'beam', (-1.8, -8.8, -1.7), (1.8, -2.0, 1.7), lambda face, w, h: rails(w, h) if h > 4 else dark(w, h))
        band = lambda w, h: np.array([[COPPER[5 if 0 < x < w - 1 else 4] for x in range(w)], [COPPER[2]] * w])[:h]
        box(fo, 'band', (-2.0, -10.3, -2.0), (2.0, -8.6, 2.0), lambda face, w, h: band(w, h) if h == 2 else copper(w, h))
        box(fo, 'neck', (-1.6, -11.0, -1.6), (1.6, -10.2, 1.6), lambda face, w, h: np.full((h, w, 3), COPPER[1], float))
        ha = 'hand_' + side
        box(ha, 'wrist', (-1.85, -14.3, -1.8), (1.85, -10.8, 1.8), sides(lambda w, h: copper(w, h, [STEEL[1]]), lambda w, h: copper(w, h), lambda w, h: copper(w, h, [STEEL[0]])))
    claw = lambda w, h: np.array([[STEEL[[5, 4][(y // 2) % 2]] if x < max(1, w - 1) else STEEL[3] for x in range(w)] for y in range(h)], float)
    box('finger', 'finger', (1.85, -17.6, -1.0), (3.45, -12.4, 1.0), sides(claw, lambda w, h: steel(w, h, 3, edge=False)))
    box('finger', 'knuckle', (1.95, -18.6, -0.9), (3.1, -17.6, 0.9), sides(lambda w, h: np.full((h, w, 3), STEEL[2], float)))
    box('finger', 'tip', (0.85, -19.3, -0.85), (2.3, -16.9, 0.85), sides(lambda w, h: np.array([[STEEL[2 if y == 0 else 1]] * w for y in range(h)], float)))


def toe(turn):
    """One of the four toes, at the front, then turned."""
    strip = lambda w, h: np.array([[COPPER[[4, 4, 3][min(2, y)]]] * w for y in range(h)], float)
    side = lambda w, h: np.array([[COPPER[[2, 1, 1][min(2, y)]] if (x + y) % 3 else COPPER[1] for x in range(w)] for y in range(h)], float)
    parts = [('plate', (-3, 0, 7.9), (3, 1.15, 12.3), sides(lambda w, h: steel(w, h, 1, edge=False), lambda w, h: steel(w, h, 3)), None, None),
             ('mid', (-1.9, 1.15, 7.9), (1.9, 2.9, 10.0), sides(lambda w, h: steel(w, h, 2)), None, None)]
    for x in (-3, 1.9):
        parts.append(('strip_low', (x, 1.15, 7.9), (x + 1.1, 2.3, 11.25), sides(side, strip), None, None))
        parts.append(('strip_top', (x + 0.02, 2.0, 7.9), (x + 1.08, 3.45, 9.1), sides(side, strip), None, None))
        parts.append(('strip', (x + 0.01, 2.1, 9.0), (x + 1.09, 3.3, 11.6), sides(side, strip), (29, 0, 0), (0, 3.45, 9.1)))
    for name, f, t, paint, rot, at in parts:
        b = {'group': 'base', 'name': 'toe_' + name, 'f': f, 't': t, 'rot': rot or (0, 0, 0), 'at': at or (0, 0, 0), 'paint': paint, 'faces': {}, 'turn': turn}
        if name == 'strip':     # laid down the slope from the top's edge
            b['f'], b['t'] = (f[0], 3.45 - 1.15, 9.1), (t[0], 3.45, 9.1 + 2.5)
        boxes.append(b)


# ------------------------------------------------------------------ geometry
def rx(d):
    c, s = math.cos(math.radians(d)), math.sin(math.radians(d))
    return np.array([[1, 0, 0], [0, c, -s], [0, s, c]])


def ry(d):
    c, s = math.cos(math.radians(d)), math.sin(math.radians(d))
    return np.array([[c, 0, s], [0, 1, 0], [-s, 0, c]])


def corners(b, face):
    f, t = np.array(b['f'], float), np.array(b['t'], float)
    at, u, v, n, axes = FACES[face]
    size = t - f
    p = np.array(at(f, t), float)
    U, V = np.array(u) * size[axes[0]], np.array(v) * size[axes[1]]
    pts = np.array([p, p + V, p + U + V, p + U])
    m = rx(b['rot'][0])
    o = np.array(b['at'], float)
    pts = (pts - o) @ m.T + o
    n = m @ np.array(n, float)
    if b.get('turn'):
        q = ry(90 * b['turn'])
        pts, n = pts @ q.T, q @ n
    return pts, n


SHOULDER = (10.9, 35.5, -8.7)
ELBOW = (17.5, 27.5, -8.6)
FORE = 29.0


def frame(d, front=(0, 0, 1)):
    y = -np.array(d, float)
    y /= np.linalg.norm(y)
    z = np.array(front, float)
    z -= y * (z @ y)
    z /= np.linalg.norm(z)
    return np.array([np.cross(y, z), y, z]).T


def rest(group):
    """A part's place with the arms at rest: (matrix, origin)."""
    if group[-2:] not in ('_l', '_r'):
        return np.eye(3), np.zeros(3)
    s = -1 if group.endswith('_l') else 1
    sh, el = np.array(SHOULDER) * (s, 1, 1), np.array(ELBOW) * (s, 1, 1)
    if group.startswith('upper'):
        return frame(el - sh), sh
    return frame((0, -math.cos(math.radians(FORE)), math.sin(math.radians(FORE)))), el


def fingers(side):
    return (0, 180, -90) if side == 'l' else (0, 180)


# ------------------------------------------------------------------ the texture
def build():
    shape()
    rects = []
    for i, b in enumerate(boxes):
        f, t = np.array(b['f'], float), np.array(b['t'], float)
        for face, d in FACES.items():
            w = max(1, int(round((t - f)[d[4][0]])))
            h = max(1, int(round((t - f)[d[4][1]])))
            tex = b['faces'].get(face)
            if tex is None:
                tex = b['paint'](face, w, h)
            tex, glow = tex if isinstance(tex, tuple) else (tex, None)
            tex = np.clip(np.array(tex, float), 0, 255)
            if face == 'down' and glow is None:
                tex = tex * 0.8
            rects.append([tex.shape[1], tex.shape[0], i, face, tex, glow])
    # identical faces share their texels
    seen = {}
    placed = {}
    for r in sorted(rects, key=lambda r: (-r[1], -r[0])):
        key = (r[0], r[1], r[4].round().astype(np.uint8).tobytes())
        seen.setdefault(key, []).append(r)
    atlas = np.zeros((SIZE, SIZE, 3))
    atlas[:] = STEEL[1]
    x = y = shelf = 0
    for key, rs in seen.items():
        w, h = key[0], key[1]
        if x + w > SIZE:
            x, y, shelf = 0, y + shelf, 0
        if y + h > SIZE:
            raise SystemExit('the faces do not fit')
        atlas[y:y + h, x:x + w] = rs[0][4]
        for r in rs:
            placed[(r[2], r[3])] = (x, y, w, h, r[5])
        x += w
        shelf = max(shelf, h)
    print('texture rows used', y + shelf)
    # for the implants' plates in the menu (SurgeryScreen.STEEL, BRASS)
    atlas[120:128, 0:8] = steel(8, 8, 3, rivet=True)
    atlas[120:128, 8:16] = copper(8, 8)
    shines = np.zeros((SIZE, SIZE), bool)
    for (gx, gy, w, h, glow) in placed.values():
        if glow is not None:
            shines[gy:gy + h, gx:gx + w] |= glow
    # a palette of its own takes the sheet's blur away (the lights keep their colours)
    out = np.where(shines[..., None], atlas, palette(np.where(shines[..., None], np.array(STEEL[1], float), atlas), 72))
    return placed, Image.fromarray(out.round().astype(np.uint8), 'RGB').convert('RGBA')


def palette(atlas, count):
    """Each texel's nearest of ``count`` colours found among them all (k-means, every colour counted once or so)."""
    flat = atlas.reshape(-1, 3)
    colours, back, times = np.unique(flat.round().astype(int), axis=0, return_inverse=True, return_counts=True)
    weight = np.sqrt(times)[:, None]
    c = colours[np.linspace(0, len(colours) - 1, count).astype(int)].astype(float)
    for _ in range(30):
        near = ((colours[:, None] - c[None]) ** 2).sum(-1).argmin(1)
        for k in range(count):
            own = near == k
            if own.any():
                c[k] = (colours[own] * weight[own]).sum(0) / weight[own].sum()
    near = ((colours[:, None] - c[None]) ** 2).sum(-1).argmin(1)
    return c[near][back.reshape(-1)].reshape(atlas.shape)


def quads(placed):
    """group -> [(points, normal, uvs, glow)]"""
    out = {}
    for i, b in enumerate(boxes):
        for face in FACES:
            pts, n = corners(b, face)
            x, y, w, h, glow = placed[(i, face)]
            e = 0.02
            uv = [(x + e, y + e), (x + e, y + h - e), (x + w - e, y + h - e), (x + w - e, y + e)]
            out.setdefault(b['group'], []).append((pts, n, [(u / SIZE, v / SIZE) for u, v in uv], False))
            if glow is not None and glow.any():
                rs, cs = np.where(glow)
                r0, r1, c0, c1 = rs.min(), rs.max() + 1, cs.min(), cs.max() + 1
                at = lambda c, r: pts[0] + (pts[3] - pts[0]) * c / w + (pts[1] - pts[0]) * r / h + n * 0.03
                gp = np.array([at(c0, r0), at(c0, r1), at(c1, r1), at(c1, r0)])
                guv = [(x + c0 + e, y + r0 + e), (x + c0 + e, y + r1 - e), (x + c1 - e, y + r1 - e), (x + c1 - e, y + r0 + e)]
                out[b['group']].append((gp, n, [(u / SIZE, v / SIZE) for u, v in guv], True))
    return out


def posed(parts):
    """Everything in the chair's place, the arms at rest."""
    out = []
    for group, qs in parts.items():
        if group == 'finger':
            continue
        m, o = rest(group)
        out += [(p @ m.T + o, m @ n, uv, g) for p, n, uv, g in qs]
        if group.startswith('hand'):
            for turn in fingers(group[-1]):
                q = m @ ry(turn)
                out += [(p @ q.T + o, q @ n, uv, g) for p, n, uv, g in parts['finger']]
    return out


def write(path, data):
    with open(path, 'w', encoding='utf-8', newline='\n') as f:
        f.write(data if isinstance(data, str) else json.dumps(data, indent=2) + '\n')


def obj(name, qs, mtl):
    out = ['# by tools/clinic_1104_chair.py', 'mtllib ' + mtl, 'o chair']
    n = 0
    for glowing in (False, True):
        out.append('usemtl ' + ('glow' if glowing else 'chair'))
        for p, _, uv, g in qs:
            if g != glowing:
                continue
            for v in p:
                w = v * SCALE / 16
                out.append('v %.5f %.5f %.5f' % (w[0] + 0.5, w[1], w[2] + 0.5))
            for u, v in uv:
                out.append('vt %.6f %.6f' % (u, v))
            out.append('f ' + ' '.join('%d/%d' % (n + k, n + k) for k in range(1, 5)))
            n += 4
    write(os.path.join(A, 'models', name + '.obj'), '\n'.join(out) + '\n')


DISPLAY = {
    'gui': {'rotation': [22, 325, 0], 'translation': [-0.3, -3.5, 0], 'scale': [0.39, 0.39, 0.39]},
    'ground': {'rotation': [0, 0, 0], 'translation': [0, 1, 0], 'scale': [0.22, 0.22, 0.22]},
    'fixed': {'rotation': [0, 180, 0], 'translation': [0, -5, 0], 'scale': [0.36, 0.36, 0.36]},
    'head': {'rotation': [0, 180, 0], 'translation': [0, 12, 0], 'scale': [0.6, 0.6, 0.6]},
    'thirdperson_righthand': {'rotation': [75, 45, 0], 'translation': [0, 1.5, 1], 'scale': [0.22, 0.22, 0.22]},
    'thirdperson_lefthand': {'rotation': [75, 45, 0], 'translation': [0, 1.5, 1], 'scale': [0.22, 0.22, 0.22]},
    'firstperson_righthand': {'rotation': [0, 325, 0], 'translation': [0, -1.5, 0], 'scale': [0.24, 0.24, 0.24]},
    'firstperson_lefthand': {'rotation': [0, 325, 0], 'translation': [0, -1.5, 0], 'scale': [0.24, 0.24, 0.24]},
}


def model(name, extra):
    return {'loader': 'neoforge:obj', 'model': 'otherside:models/' + name + '.obj', 'automatic_culling': False, 'shade_quads': True, 'flip_v': False,
            'emissive_ambient': True, 'render_type': 'minecraft:cutout', 'ambientocclusion': False,
            'textures': {'chair': 'otherside:block/surgery_chair', 'particle': 'otherside:block/surgery_chair'}, **extra}


def euler(m):
    """Blockbench's order (z, y, x)."""
    y = math.asin(-max(-1, min(1, m[2, 0])))
    return [math.degrees(math.atan2(m[2, 1], m[2, 2])), math.degrees(y), math.degrees(math.atan2(m[1, 0], m[0, 0]))]


def bbmodel(placed, img):
    buf = io.BytesIO()
    img.save(buf, 'PNG')
    groups, elements = {}, []
    uid = lambda *k: str(uuid.uuid5(uuid.NAMESPACE_URL, 'surgery_chair/' + '/'.join(map(str, k))))

    def group(name, origin, rotation):
        return groups.setdefault(name, {'name': name, 'origin': [float(v) for v in origin], 'rotation': [round(float(v), 4) for v in rotation], 'uuid': uid('g', name), 'export': True,
                                        'isOpen': False, 'visibility': True, 'autouv': 0, 'children': []})

    def add(i, b, name, m, o, moved):
        g = group(name, o, euler(m))
        f, t, at = [np.array(b[k], float) + (o if moved else 0) for k in ('f', 't', 'at')]
        rot = list(b['rot'])
        if b.get('turn'):
            g = group('toe_%d' % b['turn'], (0, 0, 0), (0, 90 * b['turn'], 0))
        e = {'name': b['name'], 'type': 'cube', 'uuid': uid('e', name, i), 'from': f.tolist(), 'to': t.tolist(), 'origin': at.tolist(), 'rotation': rot, 'autouv': 0, 'color': 0,
             'box_uv': False, 'faces': {}}
        for face in FACES:
            x, y, w, h, _ = placed[(i, face)]
            e['faces'][face] = {'uv': [x, y, x + w, y + h], 'texture': 0}
        elements.append(e)
        g['children'].append(e['uuid'])
    for i, b in enumerate(boxes):
        if b['group'] == 'finger':
            for s in 'lr':
                m, o = rest('hand_' + s)
                for k, turn in enumerate(fingers(s)):
                    add(i, b, 'finger_%s%d' % (s, k), m @ ry(turn), o, True)
        else:
            m, o = rest(b['group'])
            add(i, b, b['group'], m, o, True)
    write('blockbench/surgery_chair.bbmodel', json.dumps({
        'meta': {'format_version': '4.10', 'model_format': 'free', 'box_uv': False}, 'name': 'surgery_chair', 'visible_box': [4, 4, 0], 'resolution': {'width': SIZE, 'height': SIZE},
        'elements': elements, 'outliner': list(groups.values()),
        'textures': [{'name': 'surgery_chair', 'id': '0', 'width': SIZE, 'height': SIZE, 'uv_width': SIZE, 'uv_height': SIZE, 'uuid': uid('t'), 'render_mode': 'default',
                      'render_sides': 'auto', 'source': 'data:image/png;base64,' + base64.b64encode(buf.getvalue()).decode()}]}))


# ------------------------------------------------------------------ a look at it beside the sheet, without the game
def preview(path, qs, img):
    tex = np.array(img.convert('RGB')).astype(float)
    K = 6
    cam = {'front': np.eye(3), 'q': rx(25) @ ry(-32), 'side': ry(90), 'back': ry(180)}
    tiles = []
    for name, m in cam.items():
        W, H = 300, 320
        buf = np.full((H, W, 3), 250.0)
        depth = np.full((H, W), -1e9)
        for p, n, uv, g in qs:
            nn = m @ n
            if nn[2] <= 1e-6:
                continue
            q = (p @ m.T)
            sx, sy = W / 2 + q[:, 0] * K, H - 14 - q[:, 1] * K
            o = np.array([sx[0], sy[0]])
            e1, e2 = np.array([sx[3], sy[3]]) - o, np.array([sx[1], sy[1]]) - o
            det = e1[0] * e2[1] - e1[1] * e2[0]
            if abs(det) < 1e-6:
                continue
            x0, x1 = int(max(0, sx.min())), int(min(W - 1, sx.max() + 1))
            y0, y1 = int(max(0, sy.min())), int(min(H - 1, sy.max() + 1))
            if x1 < x0 or y1 < y0:
                continue
            X, Y = np.meshgrid(np.arange(x0, x1 + 1) + 0.5, np.arange(y0, y1 + 1) + 0.5)
            a = ((X - o[0]) * e2[1] - (Y - o[1]) * e2[0]) / det
            b = (e1[0] * (Y - o[1]) - e1[1] * (X - o[0])) / det
            z = q[0, 2] + a * (q[3, 2] - q[0, 2]) + b * (q[1, 2] - q[0, 2])
            ok = (a >= 0) & (a < 1) & (b >= 0) & (b < 1) & (z > depth[y0:y1 + 1, x0:x1 + 1])
            u = ((uv[0][0] + a * (uv[3][0] - uv[0][0])) * SIZE).astype(int).clip(0, SIZE - 1)
            v = ((uv[0][1] + b * (uv[1][1] - uv[0][1])) * SIZE).astype(int).clip(0, SIZE - 1)
            shade = 1.0 if g else 0.82 + 0.3 * max(0, n[1]) + 0.06 * abs(n[2]) - 0.15 * max(0, -n[1])
            col = np.clip(tex[v, u] * shade, 0, 255)
            buf[y0:y1 + 1, x0:x1 + 1][ok] = col[ok]
            depth[y0:y1 + 1, x0:x1 + 1][ok] = z[ok]
        tiles.append(buf)
    row = np.concatenate(tiles, axis=1).astype(np.uint8)
    ref = Image.open(SHEET).convert('RGB')
    line = Image.new('RGB', (1200, 320), 'white')
    for i, (x, w) in enumerate(((162, 300), (435, 300), (676, 300), (897, 300))):
        line.paste(ref.crop((x - 132, 214, x + 132 if i != 1 else x + 135, 534)), (300 * i + 18, 0))
    out = Image.new('RGB', (1200, 640), 'white')
    out.paste(line, (0, 0))
    out.paste(Image.fromarray(row), (0, 320))
    out.resize((1800, 960), Image.NEAREST).save(path)


def main():
    placed, img = build()
    parts = quads(placed)
    img.save(os.path.join(A, 'textures/block/surgery_chair.png'))
    every = posed(parts)
    obj('item/surgery_table', every, 'surgery_table.mtl')
    write(os.path.join(A, 'models/item/surgery_table.mtl'), 'newmtl chair\nmap_Kd #chair\nnewmtl glow\nKa 1 1 1\nmap_Kd #chair\n')
    # the block's own model is only its crumbs: the chair is drawn by SurgeryTableRenderer, still parts too, so that shader packs light it all as one
    write(os.path.join(A, 'models/block/surgery_table.json'), {'textures': {'particle': 'otherside:block/surgery_chair'}})
    write(os.path.join(A, 'models/item/surgery_table.json'), model('item/surgery_table', {'gui_light': 'side', 'display': DISPLAY}))
    mesh = {'scale': SCALE, 'shoulder': SHOULDER, 'elbow': ELBOW, 'parts': {
        g: [[round(float(c), 4) for p, t in zip(pts, uv) for c in (*p, *t)] + [round(float(c), 4) for c in n] + [int(glow)] for pts, n, uv, glow in qs] for g, qs in parts.items()}}
    write(os.path.join(A, 'mesh/surgery_chair.json'), json.dumps(mesh, separators=(',', ':')) + '\n')
    bbmodel(placed, img)
    print(len(boxes), 'boxes,', len(every), 'quads')
    if len(sys.argv) > 1:
        preview(sys.argv[1], every, img)


if __name__ == '__main__':
    main()
