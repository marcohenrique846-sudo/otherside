#!/usr/bin/env python3
"""1.92.0: the humpback whale, after Marco's reference sheet (side, three-quarter, front, top and bottom views).

Works out the boxes and paints the texture (one texel a unit, as on the sheet), and writes both to build/whale/. Then, inside
Blockbench, tools/whale_192_model.js builds the "modded entity" project from them, with its animations, and saves it to
blockbench/humpback_whale.bbmodel; and
    python tools/bbmodel_to_java.py blockbench/humpback_whale.bbmodel HumpbackWhale humpback_whale
takes it (or whatever it was edited into by hand) to the mod. Running this and the .js again undoes edits made by hand.

Blockbench space: the front is -z, up is +y, the belly at y = 0, the middle of the trunk at z = 0.
"""
import json
import math
import os

from PIL import Image

ROOT = os.path.normpath(os.path.join(os.path.dirname(__file__), ".."))
OUT = os.path.join(ROOT, "build", "whale")

BLUE = ["#263d58", "#2f4965", "#38546f", "#41627f", "#496b8c", "#507698", "#5b84a6", "#6b95b5", "#83abc6"]
WHITE = ["#8b9ca6", "#a3b2b9", "#b7c4c9", "#c6d1d5", "#d3dde1", "#e4edf0"]
SPOT, PALE = "#c4d6e1", "#8fb3cc"
BLACK, EYE = "#10151c", "#f4f8fa"


def h(*k):
    """A steady number in [0, 1) for a cell."""
    n = 2166136261
    for v in k:
        n = ((n ^ (int(v) & 0xFFFF)) * 16777619) & 0xFFFFFFFF
        n ^= n >> 13
    n = (n * 0x5BD1E995) & 0xFFFFFFFF
    return ((n ^ (n >> 15)) & 0xFFFFFF) / 0x1000000


def smooth(a, b, seed):
    """Value noise."""
    i, j = math.floor(a), math.floor(b)
    u, v = a - i, b - j
    u, v = u * u * (3 - 2 * u), v * v * (3 - 2 * v)
    top = h(i, j, seed) * (1 - u) + h(i + 1, j, seed) * u
    low = h(i, j + 1, seed) * (1 - u) + h(i + 1, j + 1, seed) * u
    return top * (1 - v) + low * v


def blue(a, b, seed, lift=0.0):
    """The hide: patches of a few texels in neighbouring tones (a runs along the whale, b across)."""
    n = (smooth(a / 3.4, b / 2.2, seed) - 0.5) * 2.4
    n += (h(math.floor(a / 2), math.floor(b), seed + 7) - 0.5) * 1.7
    return BLUE[max(0, min(7, round(4.1 + n + lift)))]


def white(a, b, seed, lift=0.0):
    n = (smooth(a / 3.0, b / 2.0, seed) - 0.5) * 1.8 + (h(math.floor(a / 2), math.floor(b), seed + 3) - 0.5) * 0.9
    return WHITE[max(1, min(5, round(3.6 + n + lift)))]


# where the white of the belly ends on the flanks: (from z, height)
FLANK = [(-22, 8), (-21, 7), (-20, 6), (-19, 5), (-14, 4), (-11, 3), (6, 4), (9, 5), (12, 6), (14, 4), (18, 5), (22, 6), (25, 7), (27, 6), (32, 7), (36, 8)]
JAW = [(-37, 10), (-25, 9), (-23, 8)]
# light spots: (how far along from the front of the trunk, height or distance from the middle, bright)
SIDE_SPOTS = {(2, 12): 1, (5, 13): 1, (9, 13): 1, (11, 12): 1, (13, 11): 1, (17, 13): 1, (20, 11): 1, (22, 14): 1, (24, 12): 1,
              (4, 12): 0, (5, 10): 0, (9, 9): 0, (15, 9): 0, (17, 10): 0, (21, 8): 0, (26, 10): 0, (3, 8): 0,
              (31, 13): 1, (34, 13): 0, (36, 12): 0, (38, 13): 0, (36, 8): 0, (30, 10): 0, (33, 9): 0,
              (-6, 11): 0, (-5, 11): 0, (-7, 13): 0}
TOP_SPOTS = {(5, 3): 0, (6, 5): 0, (11, 4): 1, (17, 3): 1, (17, 6): 0, (19, 3): 0, (21, 5): 1, (22, 3): 0, (25, 3): 1, (26, 6): 0,
             (30, 3): 1, (33, 4): 1, (36, 3): 1, (39, 2): 0,
             (-17, 3): 1, (-14, 4): 1, (-21, 2): 0, (-22, 4): 0, (-19, 3): 0, (-24, 3): 0, (-10, 4): 0}


def step(table, z):
    out = table[0][1]
    for at, value in table:
        if z >= at:
            out = value
    return out


def side(x, y, z, seed=11):
    """The flank at height y (texel middles)."""
    line = step(FLANK, z)
    if y < line:
        if z < -14 and math.floor(y) in (1, 3):
            return WHITE[1 + (h(math.floor(z / 3), y, 5) > 0.7)]
        return white(z, y, 21, -0.7 if y > line - 1 else 0.0)
    spot = SIDE_SPOTS.get((math.floor(z) + 14, math.floor(y)))
    if spot is not None:
        return SPOT if spot else BLUE[7]
    low = y - line
    return blue(z, y, seed, -1.7 if low < 1 else -1.1 if low < 2.2 else -0.4 if low < 4 else 0.0)


def top(x, z, seed=31):
    """The back: calm along the middle, mottled and spotted to its sides."""
    a = abs(x)
    spot = TOP_SPOTS.get((math.floor(z) + 14, round(a)))
    if spot is not None:
        return SPOT if spot else PALE
    calm = max(0.0, 1.0 - a / 3.0) if -14 < z < 14 else 0.0
    if calm > 0.3:
        return BLUE[5] if h(math.floor(z / 3), round(a), 41) > 0.12 else BLUE[4]
    return blue(z, a, seed, 0.5)


def bottom(x, z):
    """The belly: pleats from the chin to the middle of the trunk, then plain; blue coming in at the sides towards the tail."""
    a = abs(x)
    half = 7.5 if z < 14 else 5.5 if z < 27 else 3.5 if z < 35 else 2.5
    if z > 5:
        margin = 1 if z < 10 else 2 if z < 14 else 1 if z < 19 else 2 if z < 27 else 1 if z < 33 else 0
        if a > half - margin:
            return BLUE[3 - (h(z // 2, a, 3) > 0.6)]
    ends = 2 + round((h(round(a), 77) - 0.4) * 9)
    if round(a) % 2 == 1 and a < 6 and z < ends:
        return WHITE[1 + (h(math.floor(z / 4), round(a), 9) > 0.75)]
    return white(z, x, 51, 0.5)


def paint_trunk(x, y, z, n):
    return top(x, z) if n == "up" else bottom(x, z) if n == "down" else side(x, y, z) if n in ("east", "west") else \
        (white(x, y, 61, -1) if y < step(FLANK, z) else BLUE[2 + (h(math.floor(x / 2), y, 13) > 0.5)])


def paint_head(x, y, z, n):
    """The back of the head: the crown's outline runs on over it to the trunk."""
    if n == "up":
        if round(abs(x)) == 6:
            return BLUE[2]
        if abs(x) < 3 and -24 < z < -17:
            return BLUE[3]
        return top(x, z)
    if n == "down":
        return bottom(math.copysign(abs(x) - 0.5, x), z)  # (an even width: the pleats still run on into the trunk's)
    return paint_trunk(x, y, z, n)


def paint_core(x, y, z, n):
    """The upper jaw: a white lip along its lower edge."""
    if n in ("north", "east", "west") and y < 8:
        return WHITE[5] if h(math.floor((x + z) / 3), 4) > 0.3 else WHITE[4]
    if n == "north":
        if (round(abs(x)), math.floor(y)) in ((4, 9), (3, 10)):
            return BLUE[6]
        return blue(x if x > 0 else -x, y, 71, -0.9 if y < 9 else -0.2)
    if n == "down":
        return WHITE[2]
    return blue(z, y, 73, -0.6)


def paint_crown(x, y, z, n):
    if n == "up":
        a = abs(x)
        if a < 3 and z > -30 and round(a) == 3:
            return BLUE[3]
        if round(a) == 2 and -35 < z < -23:
            return BLUE[3 + (h(z // 2, 5) > 0.5)]
        return top(x, z)
    return blue(z if n != "north" else abs(x), y, 81, -1.2 if y < 13 else 0.2)


def paint_lip(x, y, z, n):
    return blue(z, y + x, 91, 0.3 if n == "up" else -0.5 if y > 11 else -1.5)


def paint_jaw(x, y, z, n):
    if n == "up":
        return BLUE[3]
    if n in ("east", "west") and y > step(JAW, z):
        return blue(z, y, 95, -1.6)
    return white(z, y, 97, 0.7)


def paint_pleats(x, y, z, n, rows):
    """The slanting underside of the lower jaw: pleats along it, starting a little behind the chin."""
    if n in ("east", "west"):
        if math.floor(y) in rows and z > -34 + rows[math.floor(y)]:
            return WHITE[1]
        return white(z, y, 99, 0.4)
    if n == "down":
        a = round(abs(x))
        return WHITE[1 + (h(math.floor(z / 4), a, 9) > 0.75)] if a % 2 == 1 and a < 6 and z > -37 else white(z, x, 51, 0.8)
    return white(x, y, 57, 0.8)


def paint_bump(x, y, z, n):
    if n == "up":
        if z > -23:  # the blowhole and its dark rim
            if abs(x) < 1 and -22 < z < -20:
                return BLACK
            if abs(x) < 2 and -23 < z < -19:
                return BLUE[1]
            return BLUE[6]
        return BLUE[6] if abs(x) < 2 else BLUE[5]
    return BLUE[3]


def paint_eye(x, y, z, n):
    return BLACK if z < -19 else EYE


def paint_fin(x, y, z, n):
    return blue(z, y, 111, -0.9 if n != "up" else 0.3)


def paint_flipper(x, y, z, n):
    """s: how far out along it; c: how far back from its leading edge."""
    s, c = abs(x) - 7.5, z + 12
    edge = 0 if s < 10 else 1 if s < 13 else 2 if s < 15 else 3
    if n == "down":
        return BLUE[3] if c < 1 and s < 11 or c < 2 and s < 5 else white(s, c, 121, 0.0)
    lead = s > 9.9 and c < edge + 1
    if s > 15.9 or lead or s > 14.9 and c > 5:
        return WHITE[5 if n == "up" else 3]
    if n != "up":
        return WHITE[3] if s > 11 else BLUE[1 + (h(s, c, 5) > 0.5)]
    if (math.floor(s), math.floor(c)) in ((3, 1), (6, 3), (9, 2), (12, 4), (8, 5)):
        return SPOT
    return blue(s, c, 125, 0.2 + s * 0.1)


def paint_flukes(x, y, z, n):
    a = abs(x)
    if n == "up":
        if a < 1 and z > 42:
            return BLUE[3]
        return blue(a, z, 131, 0.6 - (0.9 if z < 41 and a < 4 else 0))
    if n == "down":
        return WHITE[2] if a < 1 else white(a, z, 133, -0.2 if a < 9 else 0.3)
    return BLUE[2 + (h(a, z, 7) > 0.6)]


def box(name, group, lo, hi, paint, inflate=0.0, rotation=None, pivot=None, mirror=False):
    return {"name": name, "group": group, "from": lo, "to": hi, "paint": paint, "inflate": inflate,
            "rotation": rotation or [0, 0, 0], "origin": pivot or [0, 0, 0]}


SLANT = 18.8  # how steeply the chin rises (degrees)
GROUPS = [
    # name, parent, pivot, rotation at rest
    ("baleia", None, [0, 7, 0], [0, 0, 0]),
    ("cabeca", "baleia", [0, 7, -14], [0, 0, 0]),
    ("mandibula", "cabeca", [0, 9, -21], [0, 0, 0]),
    ("nadadeira_E", "baleia", [7.5, 5, -10], [0, -46, -44]),
    ("nadadeira_D", "baleia", [-7.5, 5, -10], [0, 46, 44]),
    ("traseiro", "baleia", [0, 8, 14], [0, 0, 0]),
    ("cauda", "traseiro", [0, 8, 27], [5, 0, 0]),
    ("cauda_ponta", "cauda", [0, 8.5, 35], [3, 0, 0]),
    ("leque", "cauda_ponta", [0, 7.5, 40], [-3, 0, 0]),
]


def boxes():
    out = [
        box("tronco", "baleia", [-7.5, 0, -14], [7.5, 15, 14], paint_trunk),
        box("barbatana_1", "baleia", [-0.5, 14, 10], [0.5, 16, 20], paint_fin, 0.29),
        box("barbatana_2", "baleia", [-0.5, 16, 13], [0.5, 17, 19], paint_fin, 0.25),
        box("barbatana_3", "baleia", [-0.5, 17, 16], [0.5, 18, 19], paint_fin, 0.21),
        box("nuca", "cabeca", [-7, 0, -22], [7, 14, -14], paint_head),
        box("focinho", "cabeca", [-5.5, 7, -40], [5.5, 12, -22], paint_core),
        box("beico", "cabeca", [-6.5, 7, -40], [6.5, 12, -36], paint_core, 0.12),
        box("coroa", "cabeca", [-5.5, 12, -39], [5.5, 14, -22], paint_crown),
        box("labio", "cabeca", [-6.5, 10, -36], [6.5, 12, -22], paint_lip, 0.1),
        box("espiraculo", "cabeca", [-2.5, 14, -23], [2.5, 15, -18], paint_bump),
        box("espiraculo_rampa", "cabeca", [-2.5, 13, -29], [2.5, 14, -23], paint_bump, 0.0, [-9.5, 0, 0], [0, 14, -29]),
        box("olho_E", "cabeca", [6.4, 8, -20], [7.4, 9, -18], paint_eye),
        box("olho_D", "cabeca", [-7.4, 8, -20], [-6.4, 9, -18], paint_eye),
        box("queixo_alto", "mandibula", [-6.5, 6, -37], [6.5, 12, -21], paint_jaw),
        box("queixo_fundo", "mandibula", [-6.5, 3, -29], [6.5, 6, -21], paint_jaw),
        box("papo_1", "mandibula", [-6.5, 0, -39], [6.5, 3, -22], lambda x, y, z, n: paint_pleats(x, y, z, n, {1: 0}), 0.04, [SLANT, 0, 0], [0, 0, -22]),
        box("papo_2", "mandibula", [-6.5, 3, -37], [6.5, 6, -22], lambda x, y, z, n: paint_pleats(x, y, z, n, {3: 2, 5: 6}), 0.03, [SLANT, 0, 0], [0, 0, -22]),
        box("lombo", "traseiro", [-5.5, 2, 14], [5.5, 14, 27], paint_trunk),
        box("cauda_1", "cauda", [-3.5, 4, 26], [3.5, 12, 35], paint_trunk),
        box("cauda_2", "cauda_ponta", [-2.5, 5, 34], [2.5, 12, 41], paint_trunk),
    ]
    # the flippers, laid flat: strips across, the tip stepping back
    for k, (s0, s1, c0, c1) in enumerate([(-1, 3, 0, 5), (3, 10, 0, 6), (10, 13, 1, 6), (13, 15, 2, 6), (15, 17, 3, 8)]):
        out.append(box("nadadeira_E%d" % (k + 1), "nadadeira_E", [7.5 + s0, 4.5, c0 - 12], [7.5 + s1, 5.5, c1 - 12], paint_flipper, 0.29 - 0.04 * (k % 2)))
        out.append(box("nadadeira_D%d" % (k + 1), "nadadeira_D", [-7.5 - s1, 4.5, c0 - 12], [-7.5 - s0, 5.5, c1 - 12], paint_flipper, 0.29 - 0.04 * (k % 2)))
    # the flukes: a middle, then steps out to the tips
    out.append(box("leque_meio", "leque", [-3, 7, 39], [3, 8, 45], paint_flukes, 0.28))
    for k, (a, b, z0, z1) in enumerate([(1, 3, 45, 46), (3, 5, 39, 47), (5, 7, 40, 47), (7, 8, 41, 47), (8, 9, 42, 47), (9, 10, 43, 49), (10, 11, 44, 49)]):
        out.append(box("leque_E%d" % (k + 1), "leque", [a, 7, z0], [b, 8, z1], paint_flukes, 0.24 - 0.04 * (k % 2)))
        out.append(box("leque_D%d" % (k + 1), "leque", [-b, 7, z0], [-a, 8, z1], paint_flukes, 0.24 - 0.04 * (k % 2)))
    return out


def pack(items, width):
    """Shelves: every box's unfolded sheet somewhere on the texture."""
    x = y = shelf = 0
    for b in sorted(items, key=lambda b: (-(b["size"][1] + b["size"][2]), -b["size"][0])):
        w, t, d = b["size"]
        bw, bh = 2 * (w + d), t + d
        if x + bw > width:
            x, y, shelf = 0, y + shelf, 0
        b["uv"] = [x, y]
        x, shelf = x + bw, max(shelf, bh)
    return y + shelf


def draw(img, b):
    w, t, d = b["size"]
    u, v = b["uv"]
    (x0, y0, z0), (x1, y1, z1) = b["from"], b["to"]
    put = lambda px, py, c: img.putpixel((px, py), tuple(int(c[i:i + 2], 16) for i in (1, 3, 5)) + (255,))
    p = b["paint"]
    for i in range(w):
        for k in range(d):
            put(u + d + i, v + k, p(x1 - i - 0.5, y1, z1 - k - 0.5, "up"))
            put(u + d + w + i, v + k, p(x1 - i - 0.5, y0, z1 - k - 0.5, "down"))
        for j in range(t):
            put(u + d + i, v + d + j, p(x1 - i - 0.5, y1 - j - 0.5, z0, "north"))
            put(u + 2 * d + w + i, v + d + j, p(x0 + i + 0.5, y1 - j - 0.5, z1, "south"))
    for k in range(d):
        for j in range(t):
            put(u + k, v + d + j, p(x1, y1 - j - 0.5, z1 - k - 0.5, "east"))
            put(u + d + w + k, v + d + j, p(x0, y1 - j - 0.5, z0 + k + 0.5, "west"))


def main():
    os.makedirs(OUT, exist_ok=True)
    items = boxes()
    for b in items:
        b["size"] = [round(b["to"][i] - b["from"][i]) for i in range(3)]
    height = pack(items, 256)
    height = next(s for s in (64, 128, 256) if s >= height)
    img = Image.new("RGBA", (256, height), (0, 0, 0, 0))
    for b in items:
        draw(img, b)
    img.save(os.path.join(OUT, "humpback_whale.png"))
    for b in items:
        del b["paint"]
    json.dump({"texture": [256, height], "groups": GROUPS, "boxes": items}, open(os.path.join(OUT, "humpback_whale.json"), "w"), indent=1)
    print(len(items), "boxes, texture 256 x", height)


if __name__ == "__main__":
    main()
