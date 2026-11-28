"""
Converts a Blockbench "Java block/item" model into a Minecraft item model:
  * models/item/<name>.json           -> elements, per-face UVs and the display transforms of the .bbmodel
  * models/item/<name>_blocking.json  -> (with --blocking) the same model held up while blocking (shield)
  * textures/item/<texture>.png       -> the embedded texture

Usage:
  python tools/bbmodel_item_to_json.py blockbench/guardian_shield_item.bbmodel sentinel_shield guardian_shield --blocking --glow

With --glow, textures/item/<texture>_glow.png (transparent but for the glowing pixels) is laid over every face that
has a glowing pixel, a hair in front of it and drawn full bright (NeoForge's per-face "neoforge_data" light).
"""
import base64
import json
import math
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
MODELS = ROOT / "src/main/resources/assets/otherside/models/item"
TEXTURES = ROOT / "src/main/resources/assets/otherside/textures/item"
DISPLAY_KEYS = ("thirdperson_righthand", "thirdperson_lefthand", "firstperson_righthand", "firstperson_lefthand",
                "gui", "head", "ground", "fixed")

# First person: the model's own spot (17 px below the hand) left the shield out of view, and at full size the
# 28 px shield filled a third of the screen: raised into view and drawn smaller
HELD = {
    "firstperson_righthand": {"translation": [3.0, -5.0, 0], "scale": [0.55, 0.55, 0.55]},
    "firstperson_lefthand": {"translation": [3.0, -5.0, 0], "scale": [0.55, 0.55, 0.55]},
}

# Shield held up while blocking: the same place and angle as the vanilla shield's blocking pose
# (models/item/shield_blocking.json), worked out for this model by vanilla_pose() below
VANILLA_BLOCKING = {
    "thirdperson_righthand": ([45, 155, 0], [-3.49, 11, -2], 1.0),
    "thirdperson_lefthand": ([45, 155, 0], [11.51, 7, 2.5], 1.0),
    "firstperson_righthand": ([0, 180, -5], [-15, 5, -11], 1.25),
    "firstperson_lefthand": ([0, 180, -5], [5, 5, -11], 1.25),
}
# The vanilla shield (builtin/entity) is a 12x22 plate centred on the item's origin corner, (0, 0, 1.5) px, facing +z
VANILLA_CENTRE = (0.0, 0.0, 1.5)
# Ours, relative to its own size: 0.75 keeps it a little bigger than the vanilla plate
BLOCKING_SIZE = 0.75


def _rot(axis, deg):
    c, s_ = math.cos(math.radians(deg)), math.sin(math.radians(deg))
    if axis == 0:
        return [[1, 0, 0], [0, c, -s_], [0, s_, c]]
    if axis == 1:
        return [[c, 0, s_], [0, 1, 0], [-s_, 0, c]]
    return [[c, -s_, 0], [s_, c, 0], [0, 0, 1]]


def _mul(a, b):
    return [[sum(a[i][k] * b[k][j] for k in range(3)) for j in range(3)] for i in range(3)]


def _apply(m, v):
    return [sum(m[i][k] * v[k] for k in range(3)) for i in range(3)]


def _xyz(rotation):
    """ItemTransform's rotation: Rx * Ry * Rz (degrees)."""
    return _mul(_mul(_rot(0, rotation[0]), _rot(1, rotation[1])), _rot(2, rotation[2]))


def _euler_xyz(m):
    b = math.asin(max(-1.0, min(1.0, m[0][2])))
    a = math.atan2(-m[1][2], m[2][2])
    c = math.atan2(-m[0][1], m[0][0])
    return [math.degrees(a), math.degrees(b), math.degrees(c)]


def vanilla_pose(key, centre):
    """
    The display transform that puts this model where the vanilla shield's blocking pose puts the vanilla plate:
    a display maps a model point p (px) to t + R*s*(p - 8); our front faces -z, so it is turned half round first.
    Left-hand displays are mirrored by the game (x translation, y and z rotation flipped), so they are worked out
    mirrored and stored unmirrored.
    """
    rotation, translation, scale = VANILLA_BLOCKING[key]
    left = key.endswith("lefthand")
    if left:
        rotation = [rotation[0], -rotation[1], -rotation[2]]
        translation = [-translation[0], translation[1], translation[2]]
    rv = _xyz(rotation)
    r_ = _mul(rv, _rot(1, 180))
    s_ = scale * BLOCKING_SIZE
    a = _apply(rv, [scale * (VANILLA_CENTRE[i] - 8) for i in range(3)])
    b = _apply(r_, [s_ * (8 - centre[i]) for i in range(3)])
    t = [translation[i] + a[i] + b[i] for i in range(3)]
    rot = _euler_xyz(r_)
    if left:
        rot = [rot[0], -rot[1], -rot[2]]
        t = [-t[0], t[1], t[2]]
    return {"rotation": [r(v) for v in rot], "translation": [r(v) for v in t], "scale": [r(s_)] * 3}


def r(v):
    v = round(float(v), 3)
    return int(v) if v == int(v) else v


# Which way each face looks: (axis, side), side 0 = the element's "from" plane
FACE_PLANE = {"north": (2, 0), "south": (2, 1), "west": (0, 0), "east": (0, 1), "down": (1, 0), "up": (1, 1)}


def glow_overlays(elements, glow, tw, th):
    """Flat copies of the faces that have glowing pixels, 0.01 px in front of them, textured with the glow map."""
    from PIL import Image
    img = Image.open(glow).convert("RGBA")
    sx, sy = img.width / tw, img.height / th
    out = []
    for el in elements:
        for face, f in el["faces"].items():
            u0, v0, u1, v1 = [c * tw / 16 for c in f["uv"]]
            box = (int(min(u0, u1) * sx), int(min(v0, v1) * sy), int(max(u0, u1) * sx), int(max(v0, v1) * sy))
            if not img.crop(box).getbbox():
                continue
            axis, side = FACE_PLANE[face]
            lo, hi = list(el["from"]), list(el["to"])
            plane = (hi if side else lo)[axis] + (0.01 if side else -0.01)
            lo[axis] = hi[axis] = r(plane)
            over = {"from": lo, "to": hi, "shade": False,
                    "faces": {face: {**f, "texture": "#glow", "neoforge_data": {"block_light": 15, "sky_light": 15}}}}
            if "rotation" in el:
                over["rotation"] = el["rotation"]
            out.append(over)
    return out


def main(src, name, texture, blocking, glow=False):
    model = json.load(open(src, encoding="utf-8"))
    tw = model["resolution"]["width"]
    th = model["resolution"]["height"]
    tex_ref = f"otherside:item/{texture}"
    elements = []
    for e in model["elements"]:
        if e.get("export") is False:
            continue
        el = {"from": [r(v) for v in e["from"]], "to": [r(v) for v in e["to"]], "faces": {}}
        rot = e.get("rotation") or [0, 0, 0]
        axes = [(i, a) for i, a in enumerate(rot) if a]
        if axes:
            i, angle = axes[0]
            el["rotation"] = {"angle": r(angle), "axis": "xyz"[i], "origin": [r(v) for v in e["origin"]]}
        for face, data in e["faces"].items():
            if data.get("texture") is None:
                continue
            u0, v0, u1, v1 = data["uv"]
            f = {"uv": [r(u0 * 16 / tw), r(v0 * 16 / th), r(u1 * 16 / tw), r(v1 * 16 / th)], "texture": "#0"}
            if data.get("rotation"):
                f["rotation"] = data["rotation"]
            el["faces"][face] = f
        elements.append(el)
    textures = {"0": tex_ref, "particle": tex_ref}
    if glow:
        textures["glow"] = f"{tex_ref}_glow"
        elements += glow_overlays(elements, TEXTURES / f"{texture}_glow.png", tw, th)
    display = {k: v for k, v in model.get("display", {}).items() if k in DISPLAY_KEYS}
    if blocking:
        # the shield's own first-person spot (1.66.0: only for it; the combat weapons keep their own displays)
        for key, change in HELD.items():
            display[key] = {**display.get(key, {}), **change}
    out = {
        "credit": f"Made with Blockbench; converted by tools/bbmodel_item_to_json.py from {Path(src).name}",
        "texture_size": [tw, th],
        "textures": textures,
        "elements": elements,
        "display": display,
    }
    if model.get("front_gui_light"):
        out["gui_light"] = "front"
    if blocking:
        out["overrides"] = [{"predicate": {"minecraft:blocking": 1}, "model": f"otherside:item/{name}_blocking"}]
        held = {"parent": f"otherside:item/{name}", "display": {}}
        lo = [min(min(e["from"][i], e["to"][i]) for e in model["elements"]) for i in range(3)]
        hi = [max(max(e["from"][i], e["to"][i]) for e in model["elements"]) for i in range(3)]
        centre = [(lo[i] + hi[i]) / 2 for i in range(3)]
        for key in VANILLA_BLOCKING:
            held["display"][key] = vanilla_pose(key, centre)
        (MODELS / f"{name}_blocking.json").write_text(json.dumps(held, indent=2) + "\n", encoding="utf-8")
    (MODELS / f"{name}.json").write_text(json.dumps(out, indent=2) + "\n", encoding="utf-8")
    TEXTURES.mkdir(parents=True, exist_ok=True)
    (TEXTURES / f"{texture}.png").write_bytes(base64.b64decode(model["textures"][0]["source"].split(",", 1)[1]))
    print(f"Generated models/item/{name}.json ({len(elements)} elements){' + blocking' if blocking else ''} and textures/item/{texture}.png")


if __name__ == "__main__":
    main(sys.argv[1], sys.argv[2], sys.argv[3], "--blocking" in sys.argv[4:], "--glow" in sys.argv[4:])
