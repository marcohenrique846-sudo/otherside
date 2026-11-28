"""
1.66.0: 3D models for the combat mode's weapons (Longsword, Greatsword, Spear, Daggers), built as Blockbench projects.

Writes blockbench/<weapon>.bbmodel (Java block/item format, 64x64 texture embedded, display transforms set), then
tools/bbmodel_item_to_json.py turns each one into models/item/<weapon>.json and textures/item/<weapon>_3d.png:

    python tools/combat_weapons_166_model.py

Every weapon is modelled standing up along +y, centred on x = z = 8, with the hand's grip at y = HAND_Y. The display
transforms then tip it 45 degrees so it sits in the hand exactly where the vanilla handheld sprite would be (the
sprite's blade runs from the bottom-left corner to the top-right, the hand near (3, 3)): each vanilla rotation
Rx*Ry*Rz(a) becomes Rx*Ry*Rz(a - 45) (z is the innermost turn, so the tilt folds into it), and the hand point, 6.9 px
from the centre along the diagonal, is y = 1 on the upright model.

Blades are pixel steps (cubes cannot taper): a wide, thin bright "edge" cube under a narrower, thicker steel core, so
the flat shows the bevel; a darker strip a hair proud of the core is the fuller.
"""
import base64
import io
import json
import math
import uuid
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parent.parent
OUT = ROOT / "blockbench"
SIZE = 64
STRIP = 8
HAND_Y = 1.0
_UIDS = [0]


def _uid(name):
    """Stable ids, so running the script again does not rewrite every line of the projects."""
    _UIDS[0] += 1
    return str(uuid.uuid5(uuid.NAMESPACE_URL, "otherside/%s/%d" % (name, _UIDS[0])))

# ---------------------------------------------------------------------------
# The texture: one vertical strip of 8 x 64 texels per material
# ---------------------------------------------------------------------------
MATERIALS = ["steel", "edge", "dark", "leather", "gold", "wood", "iron", "gem"]


def _hash(x, y, salt):
    h = (x * 374761393 + y * 668265263 + salt * 2147483647) & 0xFFFFFFFF
    h = ((h ^ (h >> 13)) * 1274126177) & 0xFFFFFFFF
    return (h ^ (h >> 16)) / 0xFFFFFFFF


def _shade(c, k):
    return tuple(max(0, min(255, int(round(v * k)))) for v in c) + (255,)


def texel(material, u, v):
    n = _hash(u, v, MATERIALS.index(material)) - 0.5
    if material == "steel":
        # brushed along the blade: a column tone and a faint streak
        col = 0.94 + 0.06 * math.sin(u * 2.1) + (0.03 if _hash(u, v // 5, 9) > 0.8 else 0.0)
        return _shade((198, 204, 216), col + n * 0.04)
    if material == "edge":
        return _shade((236, 240, 248), 1.0 + n * 0.03)
    if material == "dark":
        return _shade((116, 122, 138), 1.0 + n * 0.06)
    if material == "leather":
        # a wrap spiralling round the grip
        band = (u + v) % 3
        return _shade((104, 62, 40) if band else (62, 36, 24), 1.0 + n * 0.08)
    if material == "gold":
        base = (248, 208, 100)
        if u % STRIP == 1:
            base = (255, 238, 160)
        elif u % STRIP >= 6:
            base = (206, 150, 52)
        return _shade(base, 1.0 + n * 0.08)
    if material == "wood":
        grain = (u * 5 + v // 7) % 4 == 0
        return _shade((116, 78, 46) if grain else (148, 102, 62), 1.0 + n * 0.06)
    if material == "iron":
        return _shade((84, 86, 98), 1.0 + n * 0.08)
    if material == "gem":
        bright = (v % 4 in (1, 2)) and (u % STRIP in (3, 4))
        return _shade((190, 255, 255) if bright else (80, 210, 232), 1.0 + n * 0.05)
    raise ValueError(material)


def texture_png():
    img = Image.new("RGBA", (SIZE, SIZE))
    px = img.load()
    for i, m in enumerate(MATERIALS):
        for u in range(i * STRIP, (i + 1) * STRIP):
            for v in range(SIZE):
                px[u, v] = texel(m, u, v)
    buf = io.BytesIO()
    img.save(buf, "PNG")
    return buf.getvalue()


# ---------------------------------------------------------------------------
# Cubes
# ---------------------------------------------------------------------------
def sym(width, y0, y1, thick, material, name=None, x=8.0):
    """A cube centred on the weapon's axis: width across the blade (x), thickness through it (z)."""
    return (name or material, [x - width / 2, y0, 8 - thick / 2], [x + width / 2, y1, 8 + thick / 2], material)


def box(x0, x1, y0, y1, thick, material, name=None):
    return (name or material, [x0, y0, 8 - thick / 2], [x1, y1, 8 + thick / 2], material)


def face_uv(material, w, h, salt):
    """A w x h patch of the material's strip (one texel per pixel), turned 90 degrees when it is wider than the strip."""
    u0 = MATERIALS.index(material) * STRIP
    rot = 0
    if w > STRIP:
        w, h, rot = h, w, 90
    room_v = max(0.0, SIZE - h)
    v0 = round(_hash(int(salt), 7, 3) * room_v * 2) / 2
    du = max(0.0, (STRIP - w) / 2)
    return [u0 + du, v0, u0 + du + w, v0 + h], rot


def element(cube, index):
    name, lo, hi, material = cube
    sx, sy, sz = (hi[i] - lo[i] for i in range(3))
    sizes = {"north": (sx, sy), "south": (sx, sy), "east": (sz, sy), "west": (sz, sy), "up": (sx, sz), "down": (sx, sz)}
    faces = {}
    for k, (face, (w, h)) in enumerate(sizes.items()):
        uv, rot = face_uv(material, w, h, index * 6 + k + 1)
        faces[face] = {"uv": uv, "texture": 0}
        if rot:
            faces[face]["rotation"] = rot
    return {
        "name": name, "box_uv": False, "render_order": "default", "rescale": False, "locked": False, "shade": True,
        "light_emission": 0, "export": True, "scope": 0, "allow_mirror_modeling": True,
        "from": lo, "to": hi, "autouv": 0, "color": MATERIALS.index(material), "origin": [8, HAND_Y, 8],
        "faces": faces, "type": "cube", "uuid": _uid(name),
    }


# ---------------------------------------------------------------------------
# The four weapons
# ---------------------------------------------------------------------------
def longsword():
    """A slender two-handed blade: gold pommel with a soul gem, a long leather grip, a gold cross with upturned tips."""
    return {
        "handle": [
            sym(2.5, -6, -4, 2.5, "gold", "pommel"),
            sym(1, -5.5, -4.5, 2.7, "gem", "pommel gem"),
            sym(1.25, -4, 3, 1.25, "leather", "grip"),
            sym(1.75, -1.5, -1, 1.75, "gold", "grip ring"),
        ],
        "guard": [
            sym(2.5, 2.5, 4.5, 2.25, "gold", "guard block"),
            box(3, 13, 3, 4, 1.5, "gold", "cross"),
            box(3, 4, 4, 5, 1.25, "gold", "cross tip left"),
            box(12, 13, 4, 5, 1.25, "gold", "cross tip right"),
        ],
        "blade": [
            sym(4, 4.5, 20, 0.5, "edge", "blade edge"),
            sym(2, 4.5, 20, 1.0, "steel", "blade core"),
            sym(0.75, 5, 15, 1.1, "dark", "fuller"),
            sym(3, 20, 21.5, 0.75, "steel", "tip 1"),
            sym(2, 21.5, 23, 0.6, "edge", "tip 2"),
            sym(1, 23, 24, 0.5, "edge", "tip 3"),
        ],
    }


def greatsword():
    """A huge, wide blade: a heavy gold guard bent down at the ends, a dark ricasso, a deep fuller, a gem in the pommel."""
    return {
        "handle": [
            sym(3, -6, -4, 3, "gold", "pommel"),
            sym(1.5, -5.5, -4.5, 3.2, "gem", "pommel gem"),
            sym(1.5, -4, 3, 1.5, "leather", "grip"),
            sym(2, -1.5, -1, 2, "gold", "grip ring"),
        ],
        "guard": [
            sym(3.5, 2.5, 5, 2.75, "gold", "guard block"),
            box(1.5, 14.5, 3, 4.5, 2, "gold", "cross"),
            box(1.5, 3, 2, 3, 1.75, "gold", "cross end left"),
            box(13, 14.5, 2, 3, 1.75, "gold", "cross end right"),
        ],
        "blade": [
            sym(3, 5, 7, 1.75, "dark", "ricasso"),
            sym(6, 7, 25, 0.75, "edge", "blade edge"),
            sym(4, 7, 25, 1.5, "steel", "blade core"),
            sym(1, 7.5, 20, 1.6, "dark", "fuller"),
            sym(5, 25, 26.5, 1.1, "steel", "tip 1"),
            sym(3.5, 26.5, 28, 0.9, "edge", "tip 2"),
            sym(2, 28, 29.5, 0.75, "edge", "tip 3"),
            sym(1, 29.5, 30.5, 0.6, "edge", "tip 4"),
        ],
    }


def spear():
    """A long ash shaft with an iron butt, a leather wrap where the hands go, iron bands, small lugs and a leaf-shaped head."""
    return {
        "handle": [
            sym(1.75, -13, -11.5, 1.75, "iron", "butt cap"),
            sym(1.25, -11.5, 21, 1.25, "wood", "shaft"),
            sym(1.5, -2, 4, 1.5, "leather", "wrap"),
            sym(1.75, 18, 19, 1.75, "iron", "band"),
        ],
        "guard": [
            sym(1.5, 19, 23, 1.5, "dark", "socket"),
            sym(3.5, 21.25, 22, 1.1, "iron", "lugs"),
        ],
        "blade": [
            sym(2, 23, 24, 0.75, "steel", "head 1"),
            sym(3, 24, 26, 0.75, "steel", "head 2"),
            sym(4, 26, 28, 0.7, "edge", "head 3"),
            sym(3, 28, 30, 0.7, "edge", "head 4"),
            sym(2, 30, 31, 0.6, "edge", "head 5"),
            sym(1, 31, 32, 0.5, "edge", "head 6"),
            sym(0.75, 23, 30.5, 1.0, "steel", "midrib"),
        ],
    }


def daggers():
    """One of the pair (the other is drawn in the empty off hand): a short leaf blade, a gold guard and pommel."""
    return {
        "handle": [
            sym(1.5, -3.5, -2.5, 1.5, "gold", "pommel"),
            sym(1, -2.5, 2.5, 1, "leather", "grip"),
        ],
        "guard": [
            sym(1.75, 2.25, 3.75, 1.5, "gold", "guard block"),
            sym(5, 2.5, 3.25, 1.25, "gold", "cross"),
        ],
        "blade": [
            sym(2.25, 3.75, 9.5, 0.5, "edge", "blade edge"),
            sym(1, 3.75, 10, 0.8, "steel", "blade core"),
            sym(1.25, 10, 11, 0.5, "edge", "tip 1"),
            sym(0.5, 11, 12, 0.4, "edge", "tip 2"),
        ],
    }


WEAPONS = {"longsword": longsword, "greatsword": greatsword, "spear": spear, "daggers": daggers}


# ---------------------------------------------------------------------------
# Display transforms
# ---------------------------------------------------------------------------
def r(v):
    v = round(float(v), 3)
    return int(v) if v == int(v) else v


def display(bottom, top):
    """Vanilla handheld transforms with the 45 degree tilt folded in; gui, ground and frame fit the whole length."""
    length = top - bottom
    mid = (top + bottom) / 2
    fit = min(1.0, 21.0 / length)
    k = (mid - 8) * math.sqrt(0.5)
    return {
        "thirdperson_righthand": {"rotation": [0, -90, 10], "translation": [0, 4, 0.5], "scale": [0.85] * 3},
        "thirdperson_lefthand": {"rotation": [0, 90, -10], "translation": [0, 4, 0.5], "scale": [0.85] * 3},
        "firstperson_righthand": {"rotation": [0, -90, -20], "translation": [1.13, 3.2, 1.13], "scale": [0.68] * 3},
        "firstperson_lefthand": {"rotation": [0, 90, 20], "translation": [1.13, 3.2, 1.13], "scale": [0.68] * 3},
        "gui": {"rotation": [0, 0, -45], "translation": [r(-k * fit), r(-k * fit), 0], "scale": [r(fit)] * 3},
        "ground": {"rotation": [0, 0, -45], "translation": [r(-k * fit * 0.5), r(2 - k * fit * 0.5), 0], "scale": [r(fit * 0.5)] * 3},
        "fixed": {"rotation": [0, 180, -45], "translation": [r(k * fit), r(-k * fit), 0], "scale": [r(fit)] * 3},
    }


def project(name, parts):
    cubes = [c for group in parts.values() for c in group]
    elements = [element(c, i) for i, c in enumerate(cubes)]
    groups, outliner, at = [], [], 0
    for gname, group in parts.items():
        gid = _uid(name + "/" + gname)
        ids = [e["uuid"] for e in elements[at:at + len(group)]]
        at += len(group)
        groups.append({"name": gname, "uuid": gid, "export": True, "locked": False, "scope": 0, "selected": False,
                       "visibility": True, "origin": [8, HAND_Y, 8], "rotation": [0, 0, 0], "color": 0,
                       "children": [], "reset": False, "shade": True, "mirror_uv": False, "autouv": 0, "isOpen": True})
        outliner.append({"uuid": gid, "isOpen": True, "children": ids})
    bottom = min(c[1][1] for c in cubes)
    top = max(c[2][1] for c in cubes)
    for c in cubes:
        for i in range(3):
            assert -16 <= c[1][i] <= 32 and -16 <= c[2][i] <= 32, (name, c)
    return {
        "meta": {"format_version": "5.0", "model_format": "java_block", "box_uv": False},
        "name": name, "parent": "", "java_block_version": "1.9.0", "ambientocclusion": False, "front_gui_light": True,
        "visible_box": [1, 1, 0], "variable_placeholders": "", "multi_file_ruleset": "", "variable_placeholder_buttons": [],
        "unhandled_root_fields": {}, "resolution": {"width": SIZE, "height": SIZE},
        "elements": elements, "groups": groups, "outliner": outliner,
        "textures": [{"name": name + "_3d", "path": "", "folder": "item", "namespace": "", "id": "0", "group": "",
                      "scope": 0, "width": SIZE, "height": SIZE, "uv_width": SIZE, "uv_height": SIZE, "particle": True,
                      "use_as_default": False, "layers_enabled": False, "sync_to_project": "", "file_format": "png",
                      "render_mode": "default", "render_sides": "auto", "wrap_mode": "limited", "pbr_channel": "color",
                      "fps": 7, "force_translucent": False, "frame_time": 1, "frame_order_type": "loop", "frame_order": "",
                      "frame_interpolate": False, "visible": True, "internal": True, "saved": False,
                      "uuid": _uid(name + "/texture"),
                      "source": "data:image/png;base64," + base64.b64encode(texture_png()).decode()}],
        "display": display(bottom, top),
    }


def main():
    import subprocess
    import sys
    for name, build in WEAPONS.items():
        _UIDS[0] = 0
        path = OUT / f"{name}.bbmodel"
        path.write_text(json.dumps(project(name, build()), indent=1) + "\n", encoding="utf-8")
        subprocess.run([sys.executable, str(ROOT / "tools/bbmodel_item_to_json.py"), str(path), name, name + "_3d"], check=True)


if __name__ == "__main__":
    main()
