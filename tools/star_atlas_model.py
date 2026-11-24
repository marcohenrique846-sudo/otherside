"""
The Star Atlas in 3D (1.52.0): a thick tome bound in midnight-blue leather, gold on its corners, spine and clasp, and on its
front a gold compass rose framing a little chart of the sky whose stars glow in the dark, with an amethyst in the middle.
A red ribbon hangs from its pages.

The model is built here (Blockbench-style elements, front toward +z, the spine on the left), every face given its own
texels (2 a pixel) and the texture painted with baked ambient occlusion (tools/ao_bake.py).

Writes:
  blockbench/star_atlas.bbmodel                 to look at or keep working on in Blockbench
  models/item/star_atlas.json                   the item model (the glowing stars drawn full bright over the faces)
  textures/item/star_atlas.png and _glow.png

Run from the repo root: python tools/star_atlas_model.py
"""
import json
import math
import sys
from pathlib import Path

from PIL import Image

sys.path.insert(0, str(Path(__file__).resolve().parent))
from ao_bake import bbmodel, json_elements, pack, samples, set_uvs  # noqa: E402
from bbmodel_item_to_json import glow_overlays  # noqa: E402
from portal_guardian_texture import fbm, hash3, mix, scale  # noqa: E402

ROOT = Path(__file__).resolve().parent.parent
ASSETS = ROOT / "src/main/resources/assets/otherside"
SIZE = 128
DENSITY = 2

LEATHER = (34, 44, 96)
LEATHER_DARK = (20, 25, 58)
GOLD = (222, 172, 62)
GOLD_LIGHT = (255, 230, 140)
PAGES = (226, 214, 178)
SKY = (18, 22, 64)
SKY_MID = (96, 62, 160)
STAR = (220, 238, 255)
GEM = (196, 130, 255)
RIBBON = (176, 34, 44)


def cube(name, f, t, rot=None, origin=None):
    e = {"name": name, "from": list(f), "to": list(t), "origin": list(origin or [8, 8, 8]),
         "faces": {k: {"texture": 0} for k in ("north", "south", "east", "west", "up", "down")}}
    if rot:
        e["rotation"] = rot
    return e


def elements():
    els = [
        # the boards, the pages between them and the rounded spine on the left
        cube("back", [2, 1, 4.5], [14, 15, 5.5]),
        cube("pages", [2, 1.5, 5.5], [13.5, 14.5, 9.5]),
        cube("front", [2, 1, 9.5], [14, 15, 10.5]),
        cube("spine", [1, 1, 4.5], [2, 15, 10.5]),
        # gold bands round the spine
        cube("gold", [0.5, 2.5, 4.25], [2.25, 3.5, 10.75]),
        cube("gold", [0.5, 7.5, 4.25], [2.25, 8.5, 10.75]),
        cube("gold", [0.5, 12.5, 4.25], [2.25, 13.5, 10.75]),
        # the clasp round the page edge on the right, and its catch on the front
        cube("gold", [13.5, 7, 4.25], [14.5, 9, 10.75]),
        cube("gold", [12, 7.25, 10.5], [14.25, 8.75, 11]),
        # the compass rose: a square and the same square turned an eighth, both in gold, and the sky inside them
        cube("rose", [4.5, 4.5, 10.5], [11.5, 11.5, 11]),
        cube("rose", [4.5, 4.5, 10.5], [11.5, 11.5, 11], [0, 0, 45], [8, 8, 10.75]),
        cube("sky", [5.25, 5.25, 11], [10.75, 10.75, 11.25]),
        cube("sky", [5.25, 5.25, 11], [10.75, 10.75, 11.25], [0, 0, 45], [8, 8, 11.125]),
        cube("gem", [7.25, 7.25, 11.25], [8.75, 8.75, 12]),
        # the ribbon from between the pages
        cube("ribbon", [9, -1.5, 7], [10, 1.5, 7.5]),
    ]
    # gold corners on both boards
    for x0, x1 in ((11.75, 14.25), (2, 4.25)):
        for y0, y1 in ((0.75, 3), (13, 15.25)):
            els.append(cube("corner", [x0, y0, 10.5], [x1, y1, 10.75]))
            els.append(cube("corner", [x0, y0, 4.25], [x1, y1, 4.5]))
    return els


def sky_texel(x, y, u, v):
    """The little chart: a violet glow in the middle of deep blue, a spiral of stars round it. None for no star."""
    d = math.hypot(x - 8, y - 8)
    col = mix(SKY, SKY_MID, max(0.0, 1.0 - d / 3.2))
    a = math.atan2(y - 8, x - 8)
    star = None
    for arm in range(2):
        # a logarithmic spiral arm: the angle grows with the log of the distance
        want = arm * math.pi + math.log(d / 0.6 + 1) * 2.3
        off = (a - want + math.pi) % (2 * math.pi) - math.pi
        if d > 0.9 and abs(off) * d < 0.35 and hash3(u, v, 3, 17) > 0.35:
            star = STAR
    if star is None and hash3(u, v, 9, 4) > 0.93:
        star = (150, 196, 255)
    return col, star


def paint(els, smp):
    img = Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0))
    glow = Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0))
    for u, v, p, n, ao, i, face, a, b in smp:
        x, y, z = p
        nx, ny, nz = n
        kind = els[i]["name"]
        g = None
        grain = hash3(u, v, i, 5) - 0.5
        if kind in ("back", "front", "spine"):
            # leather: mottled, scuffed lighter toward the edges and corners
            nse = fbm(x * 0.6, y * 0.6, z * 0.6, 31)
            col = scale(mix(LEATHER_DARK, LEATHER, 0.35 + 0.65 * nse), 1.0 + 0.10 * grain)
            edge = min(a, 1 - a, b, 1 - b)
            if face in ("north", "south") and edge < 0.06:
                col = mix(col, (70, 82, 140), 0.5)
            if kind == "front" and face == "south":
                # a tooled gold line inset round the board
                inset = min(x - 2, 14 - x, y - 1, 15 - y)
                if 0.6 < inset < 1.4:
                    col = scale(GOLD, 0.85)
            if kind == "spine" and face == "west" and abs(y - 5.5) < 1.6 or kind == "spine" and face == "west" and abs(y - 10.5) < 1.6:
                # little gold stars tooled between the bands
                if hash3(u, v, 2, 8) > 0.8:
                    col = GOLD_LIGHT
        elif kind == "pages":
            # the edges of many leaves: fine lines across the thickness, yellowed toward the outside
            col = PAGES
            if face in ("east", "up", "down"):
                line = int((z - 5.5) * 4) % 2
                col = scale(col, 0.88 if line else 1.0)
                col = mix(col, (200, 170, 110), 0.25 * fbm(x * 0.8, y * 0.8, z, 12))
            col = scale(col, 1.0 + 0.05 * grain)
        elif kind in ("gold", "corner", "rose"):
            # gold: bright where it faces up and out, a worn sheen
            sheen = 0.5 + 0.5 * fbm(x * 0.9, y * 0.9, z * 0.9, 51)
            col = mix(GOLD, GOLD_LIGHT, 0.15 + 0.35 * sheen * max(0.0, ny * 0.6 + nz * 0.5 + 0.3))
            if kind == "rose" and face == "south":
                # the points of the rose engraved toward the middle
                if abs(abs(x - 8) - abs(y - 8)) < 0.4 or min(abs(x - 8), abs(y - 8)) < 0.3:
                    col = scale(col, 0.72)
        elif kind == "sky":
            col, star = sky_texel(x, y, u, v)
            if face == "south" and star:
                col = g = star
            elif face != "south":
                col = scale(GOLD, 0.8)
        elif kind == "gem":
            col = mix(GEM, (255, 230, 255), max(0.0, ny * 0.5 + nz * 0.3))
            if face == "south":
                col = g = GEM if (a - 0.5) ** 2 + (b - 0.5) ** 2 > 0.06 else (240, 210, 255)
        elif kind == "ribbon":
            col = scale(RIBBON, 1.0 + 0.12 * grain)
            if b > 0.88 and face in ("south", "north") and (u + v) % 2:
                col = (0, 0, 0)
        else:
            col = (255, 0, 255)
        if g is None:
            lam = 0.80 + 0.20 * (0.35 * nx + 0.85 * ny + 0.40 * nz)
            col = scale(col, lam * (0.35 + 0.65 * ao ** 1.3))
        alpha = 0 if col == (0, 0, 0) else 255
        img.putpixel((u, v), tuple(max(0, min(255, int(round(c)))) for c in col) + (alpha,))
        if g:
            glow.putpixel((u, v), tuple(int(c) for c in g) + (255,))
    return img, glow


DISPLAY = {
    "thirdperson_righthand": {"rotation": [0, 90, -20], "translation": [0, 2.5, 1.5], "scale": [0.5, 0.5, 0.5]},
    "thirdperson_lefthand": {"rotation": [0, 90, -20], "translation": [0, 2.5, 1.5], "scale": [0.5, 0.5, 0.5]},
    "firstperson_righthand": {"rotation": [0, -20, 5], "translation": [1.5, 3.5, 1], "scale": [0.4, 0.4, 0.4]},
    "firstperson_lefthand": {"rotation": [0, -20, 5], "translation": [1.5, 3.5, 1], "scale": [0.4, 0.4, 0.4]},
    "ground": {"rotation": [0, 0, 0], "translation": [0, 2, 0], "scale": [0.5, 0.5, 0.5]},
    "gui": {"rotation": [15, -30, 0], "translation": [0, 0, 0], "scale": [0.85, 0.85, 0.85]},
    "head": {"rotation": [0, 0, 0], "translation": [0, 12, 0], "scale": [0.9, 0.9, 0.9]},
    "fixed": {"rotation": [0, 0, 0], "translation": [0, 0, 0], "scale": [0.9, 0.9, 0.9]},
}


def main():
    els = elements()
    placed = pack(els, SIZE, DENSITY)
    set_uvs(els, placed)
    img, glow = paint(els, samples(els, placed, seed=1520, reach=6.0))
    img.save(ASSETS / "textures/item/star_atlas.png")
    glow.save(ASSETS / "textures/item/star_atlas_glow.png")
    (ROOT / "blockbench/star_atlas.bbmodel").write_text(bbmodel("star_atlas", els, SIZE, img, DISPLAY), encoding="utf-8")
    elements_json = json_elements(els, SIZE)
    elements_json += glow_overlays(elements_json, ASSETS / "textures/item/star_atlas_glow.png", SIZE, SIZE)
    model = {
        "credit": "Built and painted by tools/star_atlas_model.py",
        "texture_size": [SIZE, SIZE],
        "textures": {"0": "otherside:item/star_atlas", "glow": "otherside:item/star_atlas_glow",
                     "particle": "otherside:item/star_atlas"},
        "elements": elements_json,
        "display": DISPLAY,
    }
    (ASSETS / "models/item/star_atlas.json").write_text(json.dumps(model, indent=2) + "\n", encoding="utf-8")
    print(f"star atlas: {len(els)} cubes, {len(elements_json) - len(els)} glowing faces")


if __name__ == "__main__":
    main()
