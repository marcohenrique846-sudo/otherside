"""
The Surgery Table remade (1.52.0), after the ripperdoc's chair of the user's reference: a reclined chair padded in pale
blue quilted leather on a heavy gunmetal base, a vent housing under the leg rest, padded armrests on consoles (a control
pad with lit buttons on the left, a small screen on the right), cables running to the floor, the posts of the two
robotic arms (drawn by SurgeryTableRenderer, with the monitor) with cyan status lights.

The model is built here (Blockbench-style elements; the head at the north, like the old one, so the renderer's arms and
monitor still fit), every face given its own texels and the texture painted with baked ambient occlusion
(tools/ao_bake.py), the floor included. Lights and screens are drawn full bright over the faces.

Writes:
  blockbench/surgery_table.bbmodel            to look at or keep working on in Blockbench
  models/block/surgery_table.json
  textures/block/surgery_table.png and _glow.png

Run from the repo root: python tools/surgery_table_model.py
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

METAL = (62, 68, 78)
METAL_DARK = (36, 40, 47)
CHROME = (176, 186, 198)
PAD = (196, 222, 232)
SEAM = (128, 156, 170)
GRIME = (120, 112, 96)
STAIN = (110, 30, 34)
RUBBER = (26, 27, 30)
GLASS = (8, 22, 28)
CYAN = (70, 230, 255)
GREEN = (90, 255, 150)
RED = (255, 70, 70)
AMBER = (255, 190, 70)

BACK = [45, 0, 0]
BACK_O = [8, 11, 7]
LEGS = [22.5, 0, 0]
LEGS_O = [8, 12.5, 12.5]


def cube(name, f, t, rot=None, origin=None):
    e = {"name": name, "from": list(f), "to": list(t), "origin": list(origin or [8, 8, 8]),
         "faces": {k: {"texture": 0} for k in ("north", "south", "east", "west", "up", "down")}}
    if rot:
        e["rotation"] = list(rot)
    return e


def elements():
    els = [
        # the base: a plinth, the column with its piston, the vent housing under the leg rest
        cube("plinth", [2, 0, 3], [14, 1.5, 15]),  # z 3, not 2: a corner on the diagonal sways like a plant
        cube("frame", [4.5, 1.5, 4], [11.5, 7.5, 11]),
        cube("chrome", [7, 7.5, 7], [9, 8.5, 9]),
        cube("grille", [2.5, 1.5, 11], [13.5, 7, 17]),
        # the seat
        cube("frame", [1, 8, 6], [15, 10.5, 13]),
        cube("pad_seat", [2, 10.5, 6.5], [14, 12.5, 13]),
        # the backrest, reclined toward the north, with its headrest pillow
        cube("frame", [1, 9.5, -2], [15, 12, 7], BACK, BACK_O),
        cube("pad_back", [2, 12, -2], [14, 14, 7], BACK, BACK_O),
        cube("frame", [4.5, 10.5, -6], [11.5, 12, -2], BACK, BACK_O),
        cube("pad_head", [4, 12, -6.5], [12, 15, -2.5], BACK, BACK_O),
        # the leg rest, sloping down toward the feet, and the chrome foot bar at its end
        cube("frame", [1, 8, 12.5], [15, 10.5, 18.5], LEGS, LEGS_O),
        cube("pad_legs", [2, 10.5, 12.5], [14, 12.5, 18.5], LEGS, LEGS_O),
        cube("chrome", [1.5, 8.5, 18.5], [14.5, 10, 19.5], LEGS, LEGS_O),
        # the armrests on their consoles
        cube("frame", [-0.5, 10, 6.5], [2, 13, 13]),
        cube("frame", [14, 10, 6.5], [16.5, 13, 13]),
        cube("pad_arm", [-0.25, 13, 7], [1.75, 14, 12.5]),
        cube("pad_arm", [14.25, 13, 7], [16.25, 14, 12.5]),
        # the left console's pad of buttons, the right one's screen turned up toward the doctor
        cube("buttons", [-1.5, 10.5, 9], [-0.5, 12.5, 12]),
        cube("screen", [16.5, 10.5, 8], [17.5, 13, 11.5], [0, 0, 22.5], [16.5, 10.5, 9.75]),
        # cables from under the seat to the floor
        cube("cable", [0.5, 0, 10], [1.25, 8, 10.75]),
        cube("cable", [14.75, 0, 8], [15.5, 8, 8.75]),
        cube("cable", [3, 0.25, 15.5], [3.75, 1, 19.5]),
        cube("cable", [12, 0.25, -1], [12.75, 1, 3]),
        # the posts of the robotic arms, one at each side, with chrome collars
        cube("frame", [-3, 0, 6], [1, 1, 10]),
        cube("frame", [15, 0, 6], [19, 1, 10]),
        cube("post_l", [-2, 1, 7], [0, 15, 9]),
        cube("post_r", [16, 1, 7], [18, 15, 9]),
    ]
    for x0, x1 in ((-2.25, 0.25), (15.75, 18.25)):
        for y in (4.5, 10.5):
            els.append(cube("chrome", [x0, y, 6.75], [x1, y + 1, 9.25]))
    return els


def pad_texel(e, x, y, z, face, a, b, u, v):
    """Quilted leather: tubes across the chair (a seam every 3 px along it), puffed in the middle, a stain here and there."""
    if face == "up":
        # along the element's own length (its z), so the reclined backrest is quilted along its slope
        along = b * abs(e["to"][2] - e["from"][2])
        t = (along % 3.0) / 3.0
        puff = math.sin(t * math.pi)
        col = scale(PAD, 0.78 + 0.28 * puff)
        if t < 0.12 or t > 0.92:
            col = SEAM
        # a stitched line down the middle and along the sides
        if abs(x - 8) < 0.5 and hash3(int(along * 2), 0, 1, 2) > 0.4 and e["name"] != "pad_arm":
            col = scale(col, 0.85)
        if x < 2.8 or x > 13.2:
            col = scale(col, 0.88)
    else:
        col = scale(PAD, 0.82 + 0.1 * (b < 0.5))
        if b > 0.8:
            col = SEAM
    # wear: the leather greyed by use, a few dried stains
    grime = fbm(x * 0.45, y * 0.45, z * 0.45, 61)
    col = mix(col, GRIME, max(0.0, grime - 0.55) * 1.2)
    if fbm(x * 0.9, y * 0.9, z * 0.9, 88) > 0.8 and hash3(u, v, 4, 4) > 0.5:
        col = mix(col, STAIN, 0.55)
    return col


def metal_texel(x, y, z, face, a, b, u, v, n, dark=False):
    """Gunmetal: panel seams, scratches, a lit top edge, bolts in the corners of the bigger faces."""
    base = METAL_DARK if dark else METAL
    nse = fbm(x * 0.7, y * 0.7, z * 0.7, 13)
    col = scale(base, 0.88 + 0.24 * nse + 0.06 * (hash3(u, v, 1, 9) - 0.5))
    if hash3(u, v, 7, 3) > 0.985:
        col = scale(col, 1.45)  # a scratch
    if face not in ("up", "down"):
        if b < 0.08:
            col = mix(col, CHROME, 0.55)  # the lit edge on top
        elif b > 0.92:
            col = scale(col, 0.7)
    return col


def paint(els, smp):
    img = Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0))
    glow = Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0))
    for u, v, p, n, ao, i, face, a, b in smp:
        x, y, z = p
        nx, ny, nz = n
        kind = els[i]["name"]
        g = None
        if kind.startswith("pad"):
            col = pad_texel(els[i], x, y, z, face, a, b, u, v)
        elif kind in ("frame", "plinth"):
            col = metal_texel(x, y, z, face, a, b, u, v, n, dark=kind == "plinth")
            if kind == "frame" and face in ("east", "west") and 0.45 < b < 0.55 and 0.15 < a < 0.85 and y > 7:
                col = g = CYAN  # the thin light along the chair's sides, like the reference's trim
        elif kind == "grille":
            col = metal_texel(x, y, z, face, a, b, u, v, n, dark=True)
            if face == "south" and 0.08 < a < 0.92 and 0.12 < b < 0.9:
                # slots across, lit on their upper lips
                row = int(y * 2) % 3
                col = (12, 14, 17) if row == 0 else scale(METAL, 1.15) if row == 1 else METAL_DARK
            if face == "south" and b > 0.9 and 0.45 < a < 0.55:
                col = g = AMBER  # a power light
        elif kind == "chrome":
            col = mix(CHROME, (235, 242, 250), max(0.0, ny * 0.5 + 0.2 * (hash3(u, v, 2, 5) - 0.5)))
        elif kind == "cable":
            col = scale(RUBBER, 0.9 + 0.3 * (hash3(u, v, 3, 3) - 0.3))
        elif kind == "buttons":
            col = metal_texel(x, y, z, face, a, b, u, v, n, dark=True)
            if face == "west" and 0.15 < a < 0.85 and 0.15 < b < 0.85:
                # three rows of buttons, some lit
                cell = (int(a * 6), int(b * 4))
                if cell[0] % 2 == 1 or cell[1] % 2 == 1:
                    col = (20, 22, 26)
                else:
                    lit = [GREEN, RED, AMBER, CYAN][(cell[0] + cell[1] * 3) % 4]
                    col = g = lit
        elif kind == "screen":
            col = metal_texel(x, y, z, face, a, b, u, v, n, dark=True)
            if face == "east" and 0.1 < a < 0.9 and 0.12 < b < 0.88:
                col = GLASS
                # a pulse line, bars and a header, the doctor's readout
                aa = (a - 0.1) / 0.8
                bb = (b - 0.12) / 0.76
                wave = 0.42 + 0.18 * math.sin(aa * 20.0) * (1.0 if 0.35 < aa < 0.65 else 0.2)
                if abs(bb - wave) < 0.07:
                    col = g = GREEN
                elif bb < 0.12:
                    col = g = CYAN
                elif bb > 0.7 and int(aa * 8) % 2 == 0 and bb > 1.0 - 0.3 * hash3(int(aa * 8), 0, 5, 5):
                    col = g = CYAN
        elif kind in ("post_l", "post_r"):
            col = metal_texel(x, y, z, face, a, b, u, v, n)
            outer = "west" if kind == "post_l" else "east"
            if face == outer and 0.35 < a < 0.65 and 0.12 < b < 0.6:
                col = g = CYAN if int(b * 20) % 3 else (30, 120, 140)
        else:
            col = (255, 0, 255)
        if g is None:
            lam = 0.80 + 0.20 * (0.35 * nx + 0.85 * ny - 0.30 * nz)
            col = scale(col, lam * (0.30 + 0.70 * ao ** 1.3))
        img.putpixel((u, v), tuple(max(0, min(255, int(round(c)))) for c in col) + (255,))
        if g:
            glow.putpixel((u, v), tuple(int(c) for c in g) + (255,))
    return img, glow


DISPLAY = {
    "gui": {"rotation": [30, 225, 0], "translation": [0, 0, 0], "scale": [0.45, 0.45, 0.45]},
    "ground": {"rotation": [0, 0, 0], "translation": [0, 3, 0], "scale": [0.25, 0.25, 0.25]},
    "fixed": {"rotation": [0, 0, 0], "translation": [0, 0, 0], "scale": [0.42, 0.42, 0.42]},
    "thirdperson_righthand": {"rotation": [75, 45, 0], "translation": [0, 2.5, 0], "scale": [0.28, 0.28, 0.28]},
    "thirdperson_lefthand": {"rotation": [75, 45, 0], "translation": [0, 2.5, 0], "scale": [0.28, 0.28, 0.28]},
    "firstperson_righthand": {"rotation": [0, 45, 0], "translation": [0, 0, 0], "scale": [0.28, 0.28, 0.28]},
    "firstperson_lefthand": {"rotation": [0, 225, 0], "translation": [0, 0, 0], "scale": [0.28, 0.28, 0.28]},
}


def main():
    els = elements()
    placed = pack(els, SIZE)
    set_uvs(els, placed)
    img, glow = paint(els, samples(els, placed, seed=1521, reach=8.0, ground=0.0))
    img.save(ASSETS / "textures/block/surgery_table.png")
    glow.save(ASSETS / "textures/block/surgery_table_glow.png")
    (ROOT / "blockbench/surgery_table.bbmodel").write_text(bbmodel("surgery_table", els, SIZE, img, DISPLAY), encoding="utf-8")
    elements_json = json_elements(els, SIZE)
    elements_json += glow_overlays(elements_json, ASSETS / "textures/block/surgery_table_glow.png", SIZE, SIZE)
    model = {
        "credit": "Built and painted by tools/surgery_table_model.py",
        "parent": "minecraft:block/block",
        "render_type": "minecraft:cutout",
        "ambientocclusion": False,
        "texture_size": [SIZE, SIZE],
        "textures": {"0": "otherside:block/surgery_table", "glow": "otherside:block/surgery_table_glow",
                     "particle": "otherside:block/surgery_table"},
        "elements": elements_json,
        "display": DISPLAY,
    }
    (ASSETS / "models/block/surgery_table.json").write_text(json.dumps(model, indent=2) + "\n", encoding="utf-8")
    print(f"surgery table: {len(els)} cubes, {len(elements_json) - len(els)} glowing faces")


if __name__ == "__main__":
    main()
