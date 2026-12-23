"""
The two books of the galaxy, remade in 1.91.0.

* The Star Atlas: a thick tome in midnight-blue leather, gold rails along its boards, filigree on its corners, a rounded spine
  with raised bands, and on its front a gold ring round a disc of night sky with a little ringed world in the middle.
* The Radiant Atlas: the same book as the older Mit leaves it (world/OlderMitQuest): pearl-white leather, rose gold, crystals
  on its corners and spine, wings spread from a wheel like the one on her key, a great cyan crystal in the middle and leaves
  that shine with the aurora.

Each is built here (Blockbench-style elements, front toward +z, the spine on the left), every face given its own texels (3 a
pixel) and the texture painted with baked ambient occlusion (tools/ao_bake.py).

Writes, for star_atlas and radiant_atlas:
  blockbench/<name>.bbmodel                  to look at or keep working on in Blockbench
  models/item/<name>.json                    the item model (what shines drawn full bright over the faces)
  textures/item/<name>.png and _glow.png
  mesh/<name>.json                           the same book jointed (cover, back, spine, leaves), to open in the cutscene

Run from the repo root: python tools/star_atlas_model.py [star_atlas] [radiant_atlas]
"""
import json
import math
import sys
from pathlib import Path

import numpy as np
from PIL import Image

sys.path.insert(0, str(Path(__file__).resolve().parent))
from ao_bake import FACES, bbmodel, json_elements, pack, rotation, samples_fast, set_uvs  # noqa: E402
from bbmodel_item_to_json import glow_overlays  # noqa: E402
from portal_guardian_texture import fbm, hash3, mix, scale  # noqa: E402

ROOT = Path(__file__).resolve().parent.parent
ASSETS = ROOT / "src/main/resources/assets/otherside"
SIZE = 256
DENSITY = 3
CX, CY = 8.1, 8.0
MIDDLE = 7.5  # where the book opens
HINGE = 2.0

LOOKS = {
    "star_atlas": dict(
        leather=[(13, 16, 44), (21, 28, 66), (33, 45, 98), (52, 70, 134)], panel=[(18, 24, 60), (30, 42, 92), (44, 60, 120), (66, 88, 156)],
        gold=[(122, 74, 32), (186, 126, 44), (232, 180, 70), (255, 234, 150)], pages=[(176, 142, 96), (222, 204, 160), (244, 234, 204)],
        sky=[(12, 14, 46), (40, 36, 104), (108, 74, 178)], star=(222, 238, 255), gem=[(92, 48, 170), (170, 104, 240), (236, 206, 255)],
        ribbon=[(120, 20, 38), (184, 38, 50), (226, 86, 78)], ink=(92, 70, 60), line=(150, 116, 84)),
    "radiant_atlas": dict(
        leather=[(150, 140, 190), (198, 192, 226), (232, 230, 246), (252, 251, 255)], panel=[(126, 168, 214), (164, 206, 238), (202, 232, 250), (238, 250, 255)],
        gold=[(168, 92, 66), (222, 148, 92), (250, 200, 128), (255, 243, 200)], pages=[(130, 170, 226), (206, 226, 252), (246, 250, 255)],
        sky=[(20, 40, 104), (54, 92, 190), (150, 120, 236)], star=(255, 255, 255), gem=[(22, 128, 196), (70, 214, 246), (222, 255, 255)],
        ribbon=[(66, 60, 170), (112, 104, 224), (170, 170, 255)], ink=(66, 96, 190), line=(120, 160, 232)),
}


def cube(kind, part, f, t, turn=0, about=None):
    e = {"name": kind, "part": part, "from": [round(v, 4) for v in f], "to": [round(v, 4) for v in t],
         "origin": [round(v, 4) for v in (about or [8, 8, 8])],
         "faces": {k: {"texture": 0} for k in ("north", "south", "east", "west", "up", "down")}}
    if turn:
        e["rotation"] = [0, 0, turn]
    return e


def elements(radiant):
    els = []

    def add(*a, **k):
        els.append(cube(*a, **k))

    # ---- the boards, each with gold rails along its three free edges and a panel let into it
    for part, z0, z1, out in (("capa", 9.7, 10.6, 1), ("contracapa", 4.4, 5.3, -1)):
        add("leather", part, [2, 1, z0], [14.2, 15, z1])
        lo, hi = (z0 - .1, z1 + .2) if out > 0 else (z0 - .2, z1 + .1)
        add("gold", part, [2.4, 14.6, lo], [14.5, 15.2, hi])
        add("gold", part, [2.4, .8, lo], [14.5, 1.4, hi])
        add("gold", part, [13.9, 1.4, lo], [14.5, 14.6, hi])
        a, b = (z1, z1 + .2) if out > 0 else (z0 - .2, z0)
        add("panel", part, [3.3, 2.3, a], [12.9, 13.7, b])
        # filigree on the corners: an L, stepped, and a stone set across it
        for x, sx in ((14.5, -1), (2.4, 1)):
            for y, sy in ((15.2, -1), (.8, 1)):
                for w, h in ((3.0, 1.1), (1.1, 3.0), (2.0, 2.0)):
                    p, q = sorted((x, x + sx * w)), sorted((y, y + sy * h))
                    d = .42 if w == h else .34
                    add("gold", part, [p[0], q[0], z1 if out > 0 else z0 - d], [p[1], q[1], z1 + d if out > 0 else z0])
                if out > 0:
                    mx, my = x + sx * 1.05, y + sy * 1.05
                    s = .62 if radiant else .45
                    add("gem", part, [mx - s, my - s, z1 + .3], [mx + s, my + s, z1 + (1.0 if radiant else .75)], 45, [mx, my, z1])
    # ---- the spine: two rounds, raised bands
    add("leather", "lombada", [1, 1.1, 4.8], [2.2, 14.9, 10.2])
    add("leather", "lombada", [.5, 1.4, 5.7], [1, 14.6, 9.3])
    for y, h in ((1.0, .9), (4.4, .6), (7.7, .6), (11.0, .6), (14.1, .9)):
        add("gold", "lombada", [.7, y, 4.6], [2.3, y + h, 10.4])
        add("gold", "lombada", [.2, y, 5.5], [.8, y + h, 9.5])
    if radiant:
        for y in (3.15, 6.35, 9.65, 12.55):
            add("gem", "lombada", [-.1, y - .55, 6.95], [.6, y + .55, 8.05])
    # ---- the leaves, in two halves that part where the book opens
    add("pages", "folhas_D", [2.2, 1.6, 5.3], [13.4, 14.4, MIDDLE])
    add("pages", "folhas_E", [2.2, 1.6, MIDDLE], [13.4, 14.4, 9.7])
    # ribbons between them
    add("ribbon", "folhas_D", [9.4, -1.4, 7.2], [10.4, 1.6, 7.45])
    add("ribbon", "folhas_D", [7.3, -.5, 6.5], [8.1, 1.6, 6.7])
    # ---- the clasp on the free edge, half on each board
    add("gold", "capa", [13.2, 6.9, MIDDLE], [15.0, 9.1, 10.95])
    add("gold", "contracapa", [13.6, 6.9, 4.1], [15.0, 9.1, MIDDLE])
    add("gem", "capa", [13.75, 7.55, 10.95], [14.65, 8.45, 11.3])

    # ---- the emblem: a ring of eight bars round a disc of sky
    z = 10.8
    side = 3.15
    for k, turn in enumerate((0, 45, 22.5, -22.5)):
        add("sky", "capa", [CX - 2.75, CY - 2.75, z], [CX + 2.75, CY + 2.75, z + .18 - .02 * k], turn, [CX, CY, z])
    for turn in (0, 45, -45):
        for s in (1, -1):
            ys = sorted((CY + s * side, CY + s * (side + .85)))
            add("ring", "capa", [CX - 1.65, ys[0], z], [CX + 1.65, ys[1], z + .7], turn, [CX, CY, z])
    for s in (1, -1):
        xs = sorted((CX + s * side, CX + s * (side + .85)))
        add("ring", "capa", [xs[0], CY - 1.65, z], [xs[1], CY + 1.65, z + .7], 0, [CX, CY, z])
    # points of a compass, long and short
    for s in (1, -1):
        ys = sorted((CY + s * 4.0, CY + s * 5.35))
        add("gold", "capa", [CX - .32, ys[0], z], [CX + .32, ys[1], z + .45])
        if not radiant:
            xs = sorted((CX + s * 4.0, CX + s * 4.95))
            add("gold", "capa", [xs[0], CY - .32, z], [xs[1], CY + .32, z + .45])
    if not radiant:
        # a little world with its ring
        for turn in (0, 45):
            add("world", "capa", [CX - 1.15, CY - 1.15, z + .18], [CX + 1.15, CY + 1.15, z + 1.3], turn, [CX, CY, z])
        add("ring", "capa", [CX - 2.5, CY - .2, z + .7], [CX + 2.5, CY + .2, z + .95], 22.5, [CX, CY, z])
        # moons on the ring
        for x, y, s in ((-2.15, 1.75, .4), (2.2, -1.6, .5), (1.5, 2.2, .3)):
            add("gem", "capa", [CX + x - s, CY + y - s, z + .18], [CX + x + s, CY + y + s, z + .7])
    else:
        # the wheel of her key, its spokes and the great crystal
        for turn in (0, 45, -45, 90):
            box = ([CX - 3.2, CY - .22, z + .1], [CX + 3.2, CY + .22, z + .5]) if turn != 90 else ([CX - .22, CY - 3.2, z + .1], [CX + .22, CY + 3.2, z + .5])
            add("gold", "capa", *box, 0 if turn == 90 else turn, [CX, CY, z])
        for turn in (0, 45):
            add("ring", "capa", [CX - 1.45, CY - 1.45, z + .2], [CX + 1.45, CY + 1.45, z + .85], turn, [CX, CY, z])
            add("gem", "capa", [CX - 1.1, CY - 1.1, z + .85], [CX + 1.1, CY + 1.1, z + 1.55], turn, [CX, CY, z])
        add("gem", "capa", [CX - .65, CY - .65, z + 1.55], [CX + .65, CY + .65, z + 2.05], 45, [CX, CY, z])
        # wings, three rows of feathers a side, past the edges of the board
        for s in (1, -1):
            # (turn, height of its root, how far out the root is, length, width, layer)
            for turn, y, out, long, wide, layer in ((45, 1.55, 2.6, 6.6, 1.55, 0), (22.5, 1.75, 2.7, 6.5, 1.75, 1), (22.5, .55, 3.1, 5.6, 1.6, 2), (0, .15, 3.2, 5.3, 1.45, 3),
                                                    (0, -.95, 3.2, 4.2, 1.3, 4), (-22.5, -1.55, 3.1, 3.3, 1.2, 5), (45, 1.2, 2.7, 3.4, 1.3, 7), (22.5, .75, 3.0, 3.2, 1.4, 8), (0, -.3, 3.2, 2.5, 1.2, 9)):
                x0 = CX + s * out
                xs = sorted((x0, x0 + s * long))
                d = .05 * layer
                add("wing", "capa", [xs[0], CY + y - wide / 2, z + .02 + d], [xs[1], CY + y + wide / 2, z + .24 + d], s * turn, [x0, CY + y, z])
        # crystals growing at the head of the book, and motes that float round it
        for x, h, w in ((8.1, 2.3, .55), (6.9, 1.4, .42), (9.3, 1.5, .42)):
            add("gem", "capa", [x - w, 15.2, 9.75], [x + w, 15.2 + h, 9.75 + 2 * w])
    return els


def ramp(colours, k):
    k = max(0.0, min(1.0, k)) * (len(colours) - 1)
    i = min(int(k), len(colours) - 2)
    return mix(colours[i], colours[i + 1], k - i)


def steps(k, n=4):
    """In flat bands, as pixel art is shaded."""
    return min(n - 1, max(0, int(k * n))) / (n - 1)


def sky_texel(look, x, y, u, v):
    d = math.hypot(x - CX, y - CY)
    col = ramp(look["sky"], 1.0 - d / 3.4 + .2 * (fbm(x * .7, y * .7, 3.0, 77) - .5))
    a = math.atan2(y - CY, x - CX)
    for arm in range(2):
        want = arm * math.pi + math.log(d / .6 + 1) * 2.3
        off = (a - want + math.pi) % (2 * math.pi) - math.pi
        if d > 1.2 and abs(off) * d < .32 and hash3(u, v, 3, 17) > .4:
            return col, look["star"]
    return col, mix(look["star"], (120, 170, 255), .4) if hash3(u, v, 9, 4) > .94 else None


def chart(look, radiant, x, y, left):
    """The leaves the book opens at: a map of the worlds on the right, writing and a figure on the left."""
    col = look["pages"][2]
    edge = min(x - 2.2, 13.4 - x, y - 1.6, 14.4 - y)
    col = mix(col, look["pages"][1], max(0.0, 1.0 - edge / 1.5) * .8 + .15 * fbm(x, y, 1.0 if left else 5.0, 9))
    glow = None
    ink = look["ink"]
    if .62 < edge < .95:
        col = look["line"]
    mx, my = 7.8, 8.0
    if left:
        # a figure at the head of the leaf and lines of writing beneath it
        d = math.hypot(x - mx, y - 10.8)
        if abs(d - 1.9) < .17 or abs(d - .7) < .2 or d < 1.9 and min(abs(x - mx), abs(y - 10.8)) < .13:
            col, glow = ink, ink
        for k in range(5):
            row = 7.6 - k * 1.05
            if abs(y - row) < .2 and 3.6 < x < 12.2 - 2.5 * hash3(k, 4, 2, 2) and hash3(int(x * 2.2), k, 6, 3) > .2:
                col, glow = mix(ink, col, .25), ink
    else:
        # orbits round a sun, a world on each, joined by the way one goes
        d = math.hypot((x - mx) / 1.0, (y - my) / 1.12)
        if any(abs(d - o) < .1 for o in (1.7, 2.9, 4.1, 5.0)):
            col, glow = look["line"], look["line"]
        if d < .75:
            col = glow = look["gold"][3]
        for k, o in enumerate((1.7, 2.9, 4.1, 5.0, 4.1, 2.9)):
            a = k * 2.2 + .7
            if math.hypot(x - mx - o * math.cos(a), y - my - o * 1.12 * math.sin(a)) < .46:
                col = glow = [(66, 150, 235), (146, 92, 235), (238, 176, 70), (70, 200, 160), (236, 120, 170), (110, 210, 245)][k]
    if radiant:
        # the aurora washes over the leaf
        w = .5 + .5 * math.sin(x * .55 + y * .35 + 1.5 * fbm(x * .3, y * .3, 2, 5))
        col = mix(col, mix((130, 226, 246), (206, 160, 250), w), .28)
    return col, glow if radiant else None


def paint(look, radiant, els, smp):
    img = Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0))
    glow = Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0))
    for u, v, p, n, ao, i, face, a, b in smp:
        x, y, z = p
        nx, ny, nz = n
        e = els[i]
        kind = e["name"]
        g = None
        lit = .5 + .5 * (.30 * nx + .72 * ny + .52 * nz) / .94
        soft = ao ** 1.2
        shaded = True
        edge = min(a * (e["to"][0] - e["from"][0] if face in ("north", "south", "up", "down") else e["to"][2] - e["from"][2]),
                   (1 - a) * (e["to"][0] - e["from"][0] if face in ("north", "south", "up", "down") else e["to"][2] - e["from"][2]),
                   b * (e["to"][1] - e["from"][1] if face not in ("up", "down") else e["to"][2] - e["from"][2]),
                   (1 - b) * (e["to"][1] - e["from"][1] if face not in ("up", "down") else e["to"][2] - e["from"][2]))
        if kind == "leather":
            grain = fbm(x * .55, y * .55, z * .55, 31)
            k = .18 + .42 * grain + .30 * (lit - .5) + (.10 if y > 8 else 0)
            col = ramp(look["leather"], steps(k, 5))
        elif kind == "panel":
            grain = fbm(x * .5, y * .5, z * .5, 44)
            k = .16 + .40 * grain + .28 * (y - 2) / 12
            col = ramp(look["panel"], steps(k, 5))
            if face in ("north", "south") and edge < .34:
                col = look["gold"][1 if y < 8 else 2]
            elif face in ("north", "south"):
                # tooled in the leather: little stars at the four quarters and rays from the emblem
                d = math.hypot(x - CX, y - CY)
                ang = math.atan2(y - CY, x - CX)
                if d > 4.5 and abs(math.sin(ang * 8)) < .12:
                    col = mix(col, look["gold"][2], .55)
                for sx, sy in ((3.6, 4.4), (-3.6, 4.4), (3.6, -4.4), (-3.6, -4.4)):
                    q = (abs(x - CX - sx), abs(y - CY - sy))
                    if min(q) < .18 and max(q) < .75 or max(q) < .36:
                        col = look["gold"][3]
                        g = look["gold"][3] if radiant else None
        elif kind == "pages":
            inner = kind == "pages" and (face == "south" and e["part"] == "folhas_D" or face == "north" and e["part"] == "folhas_E")
            if inner:
                col, g = chart(look, radiant, x, y, e["part"] == "folhas_E")
                shaded = False
            else:
                line = int((z - 5.3) * 3) % 2 if face in ("east", "west", "up", "down") else 0
                col = ramp(look["pages"], .85 - .45 * line - .25 * fbm(x, y * .7, z, 12))
                if radiant and face in ("east", "up", "down") and line:
                    w = .5 + .5 * math.sin((x + y) * .5)
                    col = mix((112, 226, 246), (210, 160, 252), w)
                    g = scale(col, .8)
        elif kind in ("gold", "ring"):
            k = .34 + .36 * lit + .16 * fbm(x * .9, y * .9, z * .9, 51)
            if edge < .28 and (face == "up" or (b < .5 and face not in ("down",))):
                k += .28
            if edge < .28 and b > .6 and face not in ("up",):
                k -= .20
            if kind == "ring" and face == "south" and .28 < edge < .5:
                k -= .25
            col = ramp(look["gold"], steps(k, 5))
        elif kind == "wing":
            along = (x - CX) if x > CX else (CX - x)
            k = .45 + .35 * (1 - b) + .1 * lit
            col = ramp(look["leather"], steps(k, 5))
            tip = a if els[i]["from"][0] >= CX else 1 - a
            if tip > .84:
                col = look["gold"][2]
            elif abs(b - .5) < .12:
                col = look["gold"][3] if tip > .5 else look["leather"][1]
            elif along > 0 and int(tip * 9) % 3 == 2 and b > .5:
                col = look["leather"][1]
        elif kind == "sky":
            col, star = sky_texel(look, x, y, u, v)
            shaded = False
            if star:
                col = g = star
            elif radiant:
                g = scale(col, .55)
        elif kind == "world":
            w = fbm(x * .9 + 3, y * .9, z * .9, 61)
            land = w > .52
            k = steps(.2 + .55 * lit + .2 * (1 - math.hypot(x - CX + .5, y - CY - .5) / 2), 4)
            col = ramp([(22, 78, 74), (54, 150, 110), (130, 214, 150)] if land else [(18, 52, 128), (44, 116, 206), (120, 200, 250)], k)
        elif kind == "gem":
            k = .25 + .55 * (1 - b) * (1.15 - a) + .25 * lit
            if a + b < .55 and edge > .1:
                k = 1.0
            col = ramp(look["gem"], steps(k, 5))
            g = scale(col, .9 if radiant else .55)
            shaded = False
        elif kind == "ribbon":
            col = ramp(look["ribbon"], steps(.25 + .6 * (1 - abs(a - .4) * 1.4), 4))
            if face in ("south", "north") and b > .86 and abs(a - .5) < (b - .86) * 3.4:
                col = (0, 0, 0)
        else:
            col = (255, 0, 255)
        if shaded and col != (0, 0, 0):
            # shade turns to violet rather than to grey
            col = mix(mix(col, (42, 26, 92), .55), col, max(0.0, min(1.0, .20 + .95 * soft)))
        alpha = 0 if col == (0, 0, 0) else 255
        img.putpixel((u, v), tuple(max(0, min(255, int(round(c)))) for c in col) + (alpha,))
        if g:
            glow.putpixel((u, v), tuple(max(0, min(255, int(c))) for c in g) + (255,))
    return img, glow


HAND = {"rotation": [0, 90, -20], "translation": [0, 2.5, 1.5], "scale": [.5, .5, .5]}
FIRST = {"rotation": [0, -20, 5], "translation": [1.5, 3.5, 1], "scale": [.4, .4, .4]}
DISPLAY = {
    "thirdperson_righthand": HAND, "thirdperson_lefthand": HAND, "firstperson_righthand": FIRST, "firstperson_lefthand": FIRST,
    "ground": {"rotation": [0, 0, 0], "translation": [0, 2, 0], "scale": [.5, .5, .5]},
    "gui": {"rotation": [15, -30, 0], "translation": [0, 0, 0], "scale": [.85, .85, .85]},
    "head": {"rotation": [0, 0, 0], "translation": [0, 12, 0], "scale": [.9, .9, .9]},
    "fixed": {"rotation": [0, 0, 0], "translation": [0, 0, 0], "scale": [.9, .9, .9]},
}
LEAVES = 6


def mesh(name, els, glow):
    """The jointed book for BlockbenchMesh: bones raiz, lombada, capa, contracapa, folhas_E, folhas_D and loose leaves."""
    bones = [{"name": "raiz", "parent": -1, "pivot": [8, 8, MIDDLE], "quads": [], "glow": []}]
    for part in ("lombada", "contracapa", "folhas_D", "folhas_E", "capa"):
        z = MIDDLE  # everything turns about the gutter
        bones.append({"name": part, "parent": 0, "pivot": [HINGE, 8, z], "quads": [], "glow": []})
    index = {b["name"]: b for b in bones}
    leaf = {}
    for e in els:
        lo, hi, m, o = e["from"], e["to"], rotation(e), np.array(e["origin"], float)
        for face, (corner, du, dv, _, axes) in FACES.items():
            uv = e["faces"][face]["uv"]
            c = np.array(corner(lo, hi), float)
            su, sv = hi[axes[0]] - lo[axes[0]], hi[axes[1]] - lo[axes[1]]
            q = []
            for a, b in ((0, 0), (0, 1), (1, 1), (1, 0)):
                p = m @ (c + a * su * np.array(du) + b * sv * np.array(dv) - o) + o
                q += [round(float(t), 4) for t in p] + [round((uv[0] + a * (uv[2] - uv[0])) / SIZE, 5), round((uv[1] + b * (uv[3] - uv[1])) / SIZE, 5)]
            bone = index[e["part"]]
            bone["quads"].append(q)
            if glow.crop(tuple(int(t) for t in uv)).getbbox():
                bone["glow"].append(q)
            if e["name"] == "pages" and (face, e["part"]) in (("south", "folhas_D"), ("north", "folhas_E")):
                leaf[face] = q
    for k in range(LEAVES):
        # a leaf shows a chart on its face and writing on its back: the two halves' own, a hair apart
        quads = [[(MIDDLE + s if i % 5 == 2 else t) for i, t in enumerate(leaf[f])] for f, s in (("south", .01), ("north", -.01))]
        bones.append({"name": "folha_%d" % (k + 1), "parent": 0, "pivot": [HINGE, 8, MIDDLE], "quads": quads, "glow": quads if glow.crop((0, 0, 1, 1)) and name == "radiant_atlas" else []})
    (ASSETS / "mesh" / f"{name}.json").write_text(json.dumps({"name": name, "texture": [SIZE, SIZE], "bones": bones}), encoding="utf-8")


def main():
    for name, look in LOOKS.items():
        if len(sys.argv) > 1 and name not in sys.argv[1:]:
            continue
        radiant = name == "radiant_atlas"
        els = elements(radiant)
        placed = pack(els, SIZE, DENSITY)
        set_uvs(els, placed)
        img, glow = paint(look, radiant, els, samples_fast(els, placed, seed=1520, reach=4.0))
        img.save(ASSETS / f"textures/item/{name}.png")
        glow.save(ASSETS / f"textures/item/{name}_glow.png")
        (ROOT / f"blockbench/{name}.bbmodel").write_text(bbmodel(name, els, SIZE, img, DISPLAY), encoding="utf-8")
        out = json_elements(els, SIZE)
        out += glow_overlays(out, ASSETS / f"textures/item/{name}_glow.png", SIZE, SIZE)
        model = {
            "credit": "Built and painted by tools/star_atlas_model.py",
            "texture_size": [SIZE, SIZE],
            "textures": {"0": f"otherside:item/{name}", "glow": f"otherside:item/{name}_glow", "particle": f"otherside:item/{name}"},
            "elements": out,
            "display": DISPLAY,
        }
        (ASSETS / f"models/item/{name}.json").write_text(json.dumps(model, indent=1) + "\n", encoding="utf-8")
        mesh(name, els, glow)
        print(f"{name}: {len(els)} cubes, {len(out) - len(els)} glowing faces")


if __name__ == "__main__":
    main()
