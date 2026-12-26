#!/usr/bin/env python3
"""1.93.0: the tiger, after Marco's reference sheet (side, three-quarter, front, rear, snarling and isometric views).

Works out the boxes and paints the texture (one texel a unit, as on the sheet; the stripes of the flank, the legs and the face
are laid out below row by row as they are on it), and writes both to build/tiger/. Then, inside Blockbench,
tools/tiger_193_model.js builds the "modded entity" project from them, with its animations, and saves it to
blockbench/tiger.bbmodel; and
    python tools/bbmodel_to_java.py blockbench/tiger.bbmodel Tiger tiger
takes it (or whatever it was edited into by hand) to the mod. Running this and the .js again undoes edits made by hand.

Blockbench space: the front is -z, up is +y, the soles at y = 0. The tiger's left (+x) is "E", its right "D".
"""
import json
import math
import os

from PIL import Image

ROOT = os.path.normpath(os.path.join(os.path.dirname(__file__), ".."))
OUT = os.path.join(ROOT, "build", "tiger")

ORANGE = ["#8f4418", "#ab5519", "#c4691f", "#d47c26", "#de8a2f", "#e99e42"]
WHITE = ["#8d8784", "#aaa49e", "#c4beb5", "#d8d3c9", "#e9e5dc", "#f6f3ec"]
BLACK = ["#17110f", "#211815", "#30241e"]
CREAM = ["#b58a6a", "#cfa684", "#e2c3a4", "#efdac3"]
PINK = ["#8c4149", "#b05c66", "#c9757c"]
RED = ["#3a1015", "#5c1a21", "#832c34", "#a8474d"]
TOOTH = ["#d9cfb4", "#f4eedb"]
LEFT_OUT = "#ff00ff"


def h(*k):
    """A steady number in [0, 1) for a cell."""
    n = 2166136261
    for v in k:
        n = ((n ^ (int(v) & 0xFFFF)) * 16777619) & 0xFFFFFFFF
        n ^= n >> 13
    n = (n * 0x5BD1E995) & 0xFFFFFFFF
    return ((n ^ (n >> 15)) & 0xFFFFFF) / 0x1000000


def smooth(a, b, seed):
    i, j = math.floor(a), math.floor(b)
    u, v = a - i, b - j
    u, v = u * u * (3 - 2 * u), v * v * (3 - 2 * v)
    top = h(i, j, seed) * (1 - u) + h(i + 1, j, seed) * u
    low = h(i, j + 1, seed) * (1 - u) + h(i + 1, j + 1, seed) * u
    return top * (1 - v) + low * v


def tone(ramp, at, a, b, seed, much=1.0):
    """A tone of the ramp round {at}, in patches of a few texels."""
    n = ((smooth(a / 2.6, b / 3.4, seed) - 0.5) * 2.2 + (h(math.floor(a), math.floor(b / 2), seed + 9) - 0.5) * 0.7) * much
    return ramp[max(0, min(len(ramp) - 1, round(at + n)))]


def orange(a, b, seed=1, lift=0.0):
    return tone(ORANGE, 3.3 + lift, a, b, seed)


def white(a, b, seed=2, lift=0.0):
    return tone(WHITE, 3.7 + lift, a, b, seed)


def black(a, b, seed=3):
    return BLACK[1 if h(math.floor(a), math.floor(b / 2), seed) < 0.72 else 2]


def ink(c, a, b, seed=0, lift=0.0):
    """A letter of the maps below as a colour."""
    return {"o": lambda: orange(a, b, 1 + seed, lift), "d": lambda: orange(a, b, 1 + seed, lift - 1.4), "W": lambda: white(a, b, 2 + seed, lift),
            "w": lambda: white(a, b, 2 + seed, lift - 1.3), "#": lambda: black(a, b, 3 + seed), "k": lambda: BLACK[0], "c": lambda: CREAM[2], "C": lambda: CREAM[3],
            "b": lambda: CREAM[1], "p": lambda: PINK[2], "P": lambda: PINK[1], "q": lambda: PINK[0], "G": lambda: "#a6c93a", "Y": lambda: "#d9ea6c",
            "E": lambda: "#fbfaf4"}[c]()


# the left flank as on the sheet's side view: from the rump (z = 17) to the chest (z = -18), a row for each y
FLANK = {
    31: "ooo#o#oo#ooo#ooo#oo#ooo#oo#oo#ooo#oo",
    30: "ooo#o#oo#ooo#ooo#oo#ooo##oo#oo#oo#oo",
    29: "ooo#o#oo#ooo#ooo#oo#ooo##oo#oo#oo#oo",
    28: "oo#oo#oo#ooo#ooo#oo#ooo##oo#oo#oo#oo",
    27: "oo#oo#oo#oo#ooo##oo#oooo#oo#oo#ooo#o",
    26: "oo#oo#oo#oo#ooo#ooo#oooo#oo#oo#ooo#o",
    25: "oo#oo#oo#oo#oo##ooo#ooo##oo#oo#ooo#o",
    24: "oo#ooo#o#oo#oo#oooo#ooo#ooo#ooo#oo#o",
    23: "oo#o#o#oooo#oo#oo#ooooo#ooo#ooo#oo#o",
    22: "oo#o#oo#oooooo#oo#ooooo#ooo#oooo#o#o",
    21: "oo#oo#o#o#ooooooo#ooo#oooooo#ooo#oo#",
    20: "o#ooo#oo##oo#oooo#ooo#ooooooo#oo#oo#",
    19: "o#ooo##oo#oo#o#oooooo#oo#oooo#ooo#oo",
    18: "#ooooo#ooo#o#o#oooo#o#oo#oo#o#ooo#oo",
    17: "#ooo#o##oo##WW#oo#o##ooo#oo#oo#oo##o",
    16: "ooo#oo#ooo#WWW#W##WW#WWWW#oo#ooo#o#o",
    15: "ooo#ooo#ooo#WWW#WWWW#W#WWWoo#ooo#oo#",
    14: "oooo#ooo#oWWWWW#WWW##W#WWWoo#oooo#oo",
    13: "oooo##ooo#WWWWW#WWW#WW#WWWooo#oooooo",
    12: "##oooo#oooWWWWWWWWWWWWWWWWooo#oooooo",
    11: "oo##ooo#ooWWWWWWWWWWWWWWWWoooooooooo",
    10: "oooo#oooooWWWWWWWWWWWWWWWW##oooooooo",
    9: "#ooo##ooooWWWWWWWWWWWWWWWWoo##oooooo",
    8: "oo#ooo#oooWWWWWWWWWWWWWWWWoooo#ooooo",
    7: "ooo##oooooWWWWWWWWWWWWWWWW#ooooooooo",
    6: "#ooooooooWWWWWWWWWWWWWWWWWo#oooooooo",
    5: "o##ooooooWWWWWWWWWWWWWWWWWoooooooooo",
}


def flank(y, z):
    row = FLANK[max(5, min(31, math.floor(y)))]
    return row[max(0, min(35, 17 - math.floor(z)))]


def side(x, y, z, seed=0, lift=0.0):
    """The outer side of the body and the legs: the light falls off towards the belly."""
    return ink(flank(y, z), z, y, seed, lift + (0.4 if y > 27 else -0.3 if y < 17 else 0.0))


def back(x, z, edge=30):
    """The back: each stripe goes on over it from the flank, a step further on at a time, and some stop short of its middle."""
    a = abs(x)
    drift = math.floor(a / 2.6 + (0.5 if x > 0 else 0.9))
    over = 3 if x > 0 else 3
    at = z + (over - drift) * (1 if x > 0 else 0.6)
    c = flank(edge, max(-18, min(17, at)))
    if c == "#" and a < 2.2 and h(math.floor(at / 3), x > 0, 17) < 0.35:
        c = "o"
    return ink("#" if c == "#" else "o", z, x, 5, 0.9)


def under(x, z, seed=7):
    """The belly: white, with the ends of the stripes at its edges."""
    if abs(x) > 5 and flank(15, z) == "#":
        return black(z, x)
    return white(x, z, seed, -0.9)


def paint_body(x, y, z, n):
    if n == "up":
        return back(x, z)
    if n == "down":
        return under(x, z)
    if n in ("east", "west"):
        return side(x, y, z)
    return orange(x, y, 11, -0.6)


def paint_hip(x, y, z, n):
    """The rump, seen from behind: white between the haunches, orange above and at the sides."""
    if n == "south":
        a = abs(x)
        if a < 3.2 + (23 - y) * 0.12 and y < 24:
            return white(x, y, 12, -0.4 if a < 2 else 0)
        return black(x, y) if math.floor(y) % 4 == 1 and a > 3 and h(round(a), math.floor(y), 4) > 0.2 else orange(x, y, 13, -0.2)
    return paint_body(x, y, z, n)


def paint_chest(x, y, z, n):
    """The front: white, orange at the sides, a slanting line of black texels between them."""
    a = abs(x)
    if n == "north":
        line = 7.2 - (30 - y) * 0.06 if y > 22 else 6.8 - (22 - y) * 0.42
        if y < 17 and 3 <= a < 5 and math.floor(y) == 16:
            return black(x, y)
        if a > line + 1:
            return black(x, y) if math.floor(y) in (17, 20, 24) and a > 7 else orange(x, y, 14)
        if a > line:
            return black(x, y) if math.floor(y) % 3 != 2 else white(x, y, 15)
        return white(x, y, 15, -0.7 if a < 2 else -0.1)
    return paint_body(x, y, z, n)


def throat(z):
    """How high the white of the throat reaches on the neck's side."""
    return 20.5 + (-15 - z) * 0.95


def paint_neck(x, y, z, n):
    if n == "up":
        a = abs(x)
        k = math.floor(-z + a * 0.45)
        return black(z, x) if k % 4 == 1 and a > 0.6 else orange(z, x, 16, 0.7)
    if n in ("east", "west"):
        t = throat(z)
        if y < t:
            return white(z, y, 17, -0.2)
        if y < t + 1:
            return black(z, y) if math.floor(z) % 3 != 0 else orange(z, y, 18)
        k = math.floor(-z * 0.9 + (31 - y) * 0.42)
        return black(z, y) if k % 4 == 2 and h(math.floor(y / 2), k, 6) > 0.12 else orange(z, y, 18, 0.1)
    return orange(x, y, 19, -0.4) if n == "south" and y > 24 else white(x, y, 19, -0.7)


def matrix(rows, x, y, top, mirror=True):
    """A letter of a drawing whose middle column is x = 0 and whose first row ends at height {top}."""
    row = rows[max(0, min(len(rows) - 1, math.floor(top - y)))]
    return row[max(0, min(len(row) - 1, math.floor(x + len(row) / 2)))]


FACE = [
    "oo###oo#oo###oo",
    "oWWWWoo#ooWWWWo",
    "WWWWWo###oWWWWW",
    "#WWWWoo#ooWWWW#",
    "#o####ooo####o#",
    "##YkG#ooo#GkY##",
    "#oo###ooo###oo#",
    "#o#ooooooooo#o#",
    "W#WoooooooooW#W",
    "W#WWWWoooWWWW#W",
    "WW#WWWWWWWWW#WW",
    "WWW#WWWWWWW#WWW",
]
TEMPLE = [  # the side of the skull, from the front (z = -31) backwards
    "ooooooo#o",
    "ooo#ooo#o",
    "WWoo#oo#o",
    "WWWoo#ooo",
    "WWoo#o#oW",
    "#o#o#o#WW",
    "#o#W#o#WW",
    "#o#W#W#WW",
    "oo#W#W#WW",
    "Wo#W#W#WW",
    "WWW##WWWW",
    "WWWWW#WWW",
]
CROWN = [  # from above, from the front (z = -31) backwards
    "ooooooo#ooooooo",
    "oo####o#o####oo",
    "oooooo###oooooo",
    "o####oo#oo####o",
    "ooooo#o#o#ooooo",
    "####oo###oo####",
    "ooooooo#ooooooo",
    "oo####ooo####oo",
    "ooooooooooooooo",
]


def paint_skull(x, y, z, n):
    if n == "north":
        return ink(matrix(FACE, x, y, 35), x, y, 20)
    if n in ("east", "west"):
        return ink(TEMPLE[max(0, min(11, math.floor(35 - y)))][max(0, min(8, math.floor(z + 31)))], z, y, 21)
    if n == "up":
        return ink(CROWN[max(0, min(8, math.floor(z + 31)))][max(0, min(14, math.floor(x + 7.5)))], x, z, 22, 0.7)
    return white(x, y, 23, -1.0) if n == "down" else orange(x, y, 24)


def paint_brow(x, y, z, n):
    """The white over each eye, standing out, with its black dot."""
    a = abs(x)
    if n == "north" and math.floor(y) == 32 and 4.5 <= a < 5.5:
        return BLACK[2]
    if n in ("east", "west") and a > 5:
        return orange(z, y, 25) if y > 33 else white(z, y, 25, -0.3)
    if n == "up" or n == "north" and y > 33 and (a < 3.5 or a > 5.5):
        return orange(x, y, 26, 0.3)
    return white(x, y, 26, -0.6)


def paint_ruff(x, y, z, n):
    """The white whiskers of the cheeks."""
    if n in ("east", "west"):
        return black(z, y) if math.floor(z) == -26 and y > 24 else orange(z, y, 27) if y > 30 else white(z, y, 27, 0.1 if y > 24 else -0.6)
    if n == "south":
        return orange(x, y, 28, -0.4) if y > 29 else white(x, y, 28, -0.5)
    if n == "up":
        return orange(x, z, 28, 0.3)
    if n == "north" and y < 23:
        return black(x, y) if 6 <= abs(x) < 8 and math.floor(y) == 22 else white(x, y, 29, -0.7)
    return white(x, y, 29, -0.2)


def paint_bridge(x, y, z, n):
    if n == "up":
        return orange(x, z, 30, 0.6 if abs(x) < 1.6 else 0.0) if z > -35.5 else ORANGE[2]
    return orange(x if n == "north" else z, y, 31, -0.5)


SNOUT = ["oWWWkWWWo", "WWWWkWWWW", "WkWWkWWkW", "WW#####WW"]


def paint_snout(x, y, z, n):
    """The muzzle: white pads with the roots of the whiskers, a black lip below; the roof of the mouth."""
    a = abs(x)
    if n == "north":
        return ink(matrix(SNOUT, x, y, 28), x, y, 32, 0.4)
    if n in ("east", "west"):
        if y > 27:
            return orange(z, y, 33, -0.3)
        if math.floor(y) == 25 and math.floor(z) in (-34, -32) or math.floor(y) == 26 and math.floor(z) == -33:
            return BLACK[1]
        return black(z, y) if y < 25 and z > -33 else white(z, y, 34, 0.2)
    if n == "up":
        return orange(x, z, 35, 0.0) if a > 2 else ORANGE[3]
    if n == "down":
        return BLACK[0] if a > 3.6 or z < -34 else RED[2 if math.floor(z) % 2 else 1]
    return RED[0]


def paint_nose(x, y, z, n):
    if n == "up":
        return PINK[2]
    if n == "north":
        return BLACK[0] if y < 28 and abs(x) > 0.6 else PINK[1 if y < 28 else 2]
    return PINK[0]


def paint_jaw(x, y, z, n):
    """The lower jaw: white, black along the lip; the tongue and the gums on top."""
    a = abs(x)
    if n == "up":
        if a > 2.6 or z < -33:
            return BLACK[0]
        return RED[3] if a < 1.6 and z < -28 and z > -32.5 else RED[3 if a < 1 else 1]
    if n in ("east", "west") and y > 23 or n == "north" and y > 23 and a > 1.6:
        return BLACK[1]
    if n == "down":
        return white(x, z, 36, -1.0)
    return white(x if n == "north" else z, y, 37, 0.3 if y > 22 else -0.6)


def paint_tooth(x, y, z, n):
    return TOOTH[1 if n in ("north", "up", "down") else 0]


def paint_whisker(x, y, z, n):
    return WHITE[5] if n != "down" else WHITE[4]


def paint_ear(x, y, z, n):
    """Pale inside with a darker middle, black behind with a white spot."""
    a = abs(x)
    if n == "north":
        return "#a08d80" if 5.5 <= a < 6.5 and y < 36 else "#bcaa9b" if 5.5 <= a < 7.5 and y < 37 else white(x, y, 38, -0.4)
    if n == "south":
        return white(x, y, 39, 0.4) if 6 <= a < 8 and 35 <= y < 37 else BLACK[1]
    return white(x, y, 38, -0.3) if z < -24 and n != "up" else BLACK[1]


def paint_shoulder(x, y, z, n):
    if n == "north":
        a = abs(x)
        k = math.floor(y)
        return black(x, y) if (k, math.floor(a)) in ((24, 8), (20, 8), (19, 7), (16, 8)) else orange(x, y, 40)
    if n == "up":
        return ink("#" if flank(29, z) == "#" else "o", z, x, 5, 0.8)
    if n == "south":
        return orange(x, y, 41, -0.6)
    return side(x, y, z)


def leg_front(x, y, seed):
    """A front leg from the front: white along its inside, black texels slanting where the two colours meet."""
    a = abs(x)
    k = math.floor(y)
    if (k, math.floor(a)) in ((13, 5), (12, 5), (12, 4), (11, 4), (11, 3), (10, 3), (15, 7), (8, 8)):
        return black(x, y)
    return white(x, y, seed, -0.2) if a < 5 or y > 13 and a < 6 else orange(x, y, seed + 1)


def inner(z, y, seed):
    """The inside of a leg: white with a few bars."""
    if math.floor(y) in (5, 8, 11) and h(math.floor(z / 2), math.floor(y), seed) > 0.25:
        return black(z, y)
    return white(z, y, seed, -0.8)


def outer_side(x, n):
    return (n == "east") == (x > 0)


def paint_foreleg(x, y, z, n):
    if n == "north":
        return leg_front(x, y, 42)
    if n in ("east", "west"):
        if outer_side(x, n):
            return side(x, y, z) if y >= 5 else orange(z, y, 44)
        return inner(z, y, 45)
    if n == "south":
        a = abs(x)
        return black(x, y) if math.floor(y) in (6, 10) and a > 4 else white(x, y, 46, -0.8) if a < 5 else orange(x, y, 47, -0.5)
    return orange(x, z, 48, -0.4)


def paint_paw(x, y, z, n, front=-18):
    """A paw: cream, four toes with dark lines between them and the claws' tips."""
    a = abs(x)
    if n == "north":
        t = math.floor(a * 1.0)
        if y < 1 and t % 2 == 1:
            return BLACK[2]
        return CREAM[1] if t % 2 == 1 else CREAM[3 if y > 1 else 2]
    if n == "up":
        if z < front + 2:
            return CREAM[3 if math.floor(a) % 2 == 0 else 2]
        return orange(x, z, 49, 0.5)
    if n in ("east", "west"):
        if z < front + 2:
            return CREAM[2 if y > 1 else 1]
        return orange(z, y, 50, -0.2) if outer_side(x, n) else white(z, y, 51, -0.6)
    if n == "down":  # the sole: a broad pad and one under each toe
        toe = z < front + 2 and math.floor(a) % 2 == 0
        return PINK[0] if toe or front + 3 <= z < front + 6 and 4 <= a < 8 else CREAM[1]
    return orange(x, y, 52, -0.7)


def paint_haunch(x, y, z, n):
    if n in ("east", "west"):
        if outer_side(x, n):
            return side(x, y, z)
        return inner(z, y, 53) if y < 14 else white(z, y, 53, -0.9)
    a = abs(x)
    if n == "south":
        if a < 4.6:
            return white(x, y, 54, -0.3)
        return black(x, y) if math.floor(y) % 3 == 0 else orange(x, y, 55, -0.1)
    if n == "north":
        return black(x, y) if math.floor(y) % 4 == 1 and a > 5 else white(x, y, 56, -0.6) if a < 5 else orange(x, y, 57, -0.3)
    return back(x, z) if n == "up" else orange(x, z, 58, -0.9)


def paint_hock(x, y, z, n):
    if n in ("east", "west"):
        if outer_side(x, n):
            return black(z, y) if (math.floor(y), math.floor(z)) in ((6, 17), (5, 16), (5, 15), (7, 13), (3, 17)) else orange(z, y, 59)
        return inner(z, y, 60)
    a = abs(x)
    if n == "south":
        return black(x, y) if math.floor(y) in (4, 7) else orange(x, y, 61, -0.2) if a > 4 else white(x, y, 61, -0.4)
    return white(x, y, 62, -0.2) if a < 5 else orange(x, y, 63)


TAIL = [(17, 2), (21, 2), (25, 2), (29, 2), (33, 2), (37, 2), (41, 5)]


def paint_tail(x, y, z, n):
    """Rings of black, orange above and white below between them; only white near the tip, and that black."""
    for at, wide in TAIL:
        if at + 1 <= z <= at + 0.99 + wide:
            return black(x + y, z)
    if z >= 34 or n == "down":
        return white(x + y, z, 64, 0.2 if n == "up" else -0.3)
    low = n in ("east", "west") and y < 26.2
    return white(z, y, 65, -0.4) if low and z > 21 else orange(x + y, z, 66, 0.4 if n == "up" else 0.0)


def box(name, group, lo, hi, paint, inflate=0.0, rotation=None, pivot=None):
    return {"name": name, "group": group, "from": lo, "to": hi, "paint": paint, "inflate": inflate,
            "rotation": rotation or [0, 0, 0], "origin": pivot or [0, 0, 0]}


GROUPS = [
    # name, parent, pivot, rotation at rest
    ("tigre", None, [0, 0, 0], [0, 0, 0]),
    ("corpo", "tigre", [0, 22, 0], [0, 0, 0]),
    ("quadril", "corpo", [0, 24, 8], [0, 0, 0]),
    ("cauda_1", "quadril", [0, 27, 17], [68, 0, 0]),
    ("cauda_2", "cauda_1", [0, 27, 23], [4, 0, 0]),
    ("cauda_3", "cauda_2", [0, 27, 29], [-14, 0, 0]),
    ("cauda_4", "cauda_3", [0, 27, 35], [-34, 0, 0]),
    ("cauda_5", "cauda_4", [0, 27, 40], [-32, 0, 0]),
    ("peito", "corpo", [0, 24, -8], [0, 0, 0]),
    ("pescoco", "peito", [0, 26, -16], [0, 0, 0]),
    ("cabeca", "pescoco", [0, 28, -23], [0, 0, 0]),
    ("orelha_E", "cabeca", [6.5, 34, -24], [0, 0, 0]),
    ("orelha_D", "cabeca", [-6.5, 34, -24], [0, 0, 0]),
    ("mandibula", "cabeca", [0, 25, -26], [0, 0, 0]),
    ("frente_E", "peito", [6, 25, -13], [0, 0, 0]),
    ("frente_E_baixo", "frente_E", [6, 9, -13], [0, 0, 0]),
    ("frente_E_pata", "frente_E_baixo", [6, 2.5, -12], [0, 0, 0]),
    ("frente_D", "peito", [-6, 25, -13], [0, 0, 0]),
    ("frente_D_baixo", "frente_D", [-6, 9, -13], [0, 0, 0]),
    ("frente_D_pata", "frente_D_baixo", [-6, 2.5, -12], [0, 0, 0]),
    ("tras_E", "quadril", [5, 24, 12], [0, 0, 0]),
    ("tras_E_baixo", "tras_E", [5, 9, 14.5], [0, 0, 0]),
    ("tras_E_pata", "tras_E_baixo", [5, 2.5, 15.5], [0, 0, 0]),
    ("tras_D", "quadril", [-5, 24, 12], [0, 0, 0]),
    ("tras_D_baixo", "tras_D", [-5, 9, 14.5], [0, 0, 0]),
    ("tras_D_pata", "tras_D_baixo", [-5, 2.5, 15.5], [0, 0, 0]),
]


def boxes():
    out = [
        box("barriga", "corpo", [-7, 14, -9], [7, 30, 8], paint_body),
        box("ancas", "quadril", [-7, 14, 7], [7, 29, 18], paint_hip, 0.02),
        box("ancas_alto", "quadril", [-6, 29, 7], [6, 30, 15], paint_body, 0.01),
        box("torax", "peito", [-8, 14, -18], [8, 31, -8], paint_chest, 0.04),
        box("cernelha", "peito", [-6, 31, -17], [6, 32, -9], paint_body, 0.04),
        box("pescoco", "pescoco", [-7, 20, -25], [7, 33, -14], paint_neck, 0.0, [13, 0, 0], [0, 26, -15]),
        box("cranio", "cabeca", [-7.5, 23, -31], [7.5, 35, -22], paint_skull),
        box("topete", "cabeca", [-5.5, 35, -30], [5.5, 36, -23], paint_skull),
        box("suica", "cabeca", [-8.5, 21, -27], [8.5, 31, -23], paint_ruff),
        box("sobrancelha_E", "cabeca", [2.5, 31, -32], [6.5, 34, -31], paint_brow, -0.02),
        box("sobrancelha_D", "cabeca", [-6.5, 31, -32], [-2.5, 34, -31], paint_brow, -0.02),
        box("ponte", "cabeca", [-1.5, 28, -36], [1.5, 31, -30], paint_bridge, 0.0, [-21, 0, 0], [0, 31, -31]),
        box("ponte_larga", "cabeca", [-3.5, 27, -35], [3.5, 28, -30], paint_bridge, 0.0, [-7, 0, 0], [0, 28.6, -31]),
        box("focinho", "cabeca", [-4.5, 24, -35], [4.5, 28, -30], paint_snout),
        box("nariz", "cabeca", [-1.5, 27, -36], [1.5, 29, -34], paint_nose, -0.15),
        box("presa_E", "cabeca", [2, 22, -34], [3, 24, -33], paint_tooth, 0.0),
        box("presa_D", "cabeca", [-3, 22, -34], [-2, 24, -33], paint_tooth, 0.0),
        box("dentes", "cabeca", [-2, 23, -34], [2, 24, -33], paint_tooth, -0.1),
        box("queixo", "mandibula", [-3.5, 21, -34.5], [3.5, 24, -26.5], paint_jaw, 0.1),
        box("canino_E", "mandibula", [1.6, 24, -34], [2.6, 26, -33], paint_tooth, -0.1),
        box("canino_D", "mandibula", [-2.6, 24, -34], [-1.6, 26, -33], paint_tooth, -0.1),
    ]
    for s, k in ((1, "E"), (-1, "D")):
        def b(name, group, x0, x1, y0, y1, z0, z1, paint, inflate=0.0, rotation=None, pivot=None):
            lo, hi = (x0, x1) if s > 0 else (-x1, -x0)
            out.append(box(name + "_" + k, group, [lo, y0, z0], [hi, y1, z1], paint, inflate, rotation, pivot))
        b("orelha", "orelha_" + k, 4.5, 8.5, 34, 37, -25, -23, paint_ear, 0.0, [0, -s * 10, -s * 6], [s * 6.5, 34, -24])
        b("orelha_ponta", "orelha_" + k, 5.5, 8.5, 37, 38, -25, -23, paint_ear, 0.0, [0, -s * 10, -s * 6], [s * 6.5, 34, -24])
        for i, (y, up, sweep) in enumerate(((27.0, 8, 26), (25.8, -8, 22), (24.6, -24, 18))):
            b("bigode_%d" % (i + 1), "cabeca", 4.2, 10.2, y - 0.5, y + 0.5, -33.5, -32.5, paint_whisker, -0.34,
              [0, -s * sweep, s * up], [s * 4.5, y, -33])
        b("ombro", "frente_" + k, 3, 9, 14, 29, -17, -8, paint_shoulder, 0.0)
        b("braco", "frente_" + k, 3, 9, 8, 15, -16, -9, paint_foreleg, -0.02)
        b("antebraco", "frente_%s_baixo" % k, 3, 9, 2, 10, -16, -10, paint_foreleg, -0.05)
        b("pata_frente", "frente_%s_pata" % k, 2.5, 9.5, 0, 3, -18, -10, paint_paw, 0.0)
        b("coxa", "tras_" + k, 2, 8, 13, 27, 7, 18, paint_haunch, 0.03)
        b("joelho", "tras_" + k, 2, 8, 8, 14, 9, 17, paint_haunch, 0.0, [-9, 0, 0], [s * 5, 14, 13])
        b("canela", "tras_%s_baixo" % k, 2.5, 7.5, 2, 10, 13, 18, paint_hock, 0.0)
        b("pata_tras", "tras_%s_pata" % k, 2, 8, 0, 3, 10, 18, lambda x, y, z, n: paint_paw(x, y, z, n, 10), 0.1)
    for i, (z0, z1) in enumerate(((17, 24), (23, 30), (29, 36), (35, 41), (40, 46))):
        out.append(box("cauda_%d" % (i + 1), "cauda_%d" % (i + 1), [-1.5, 25.5, z0], [1.5, 28.5, z1], paint_tail, 0.12 - 0.04 * i))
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
    img.save(os.path.join(OUT, "tiger.png"))
    for b in items:
        del b["paint"]
    json.dump({"texture": [256, height], "groups": GROUPS, "boxes": items}, open(os.path.join(OUT, "tiger.json"), "w"), indent=1)
    print(len(items), "boxes, texture 256 x", height)


if __name__ == "__main__":
    main()
