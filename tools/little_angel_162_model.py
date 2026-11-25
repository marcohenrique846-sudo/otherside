"""
1.62.0: the Little Angel remade (references in the Obsidian vault: a dark angel with ragged wings and the sword held before
him, a paladin in gold plate with a winged helm, sword and shield, and a white knight with a blue halo, hood and a sword
of blue light). Builds:

  blockbench/little_angel.bbmodel                          the model, to open and keep working on in Blockbench
  textures/entity/little_angel.png                         its texture (painted here, embedded in the .bbmodel too)
  textures/entity/little_angel_glow.png                    the glowing parts (visor, gems, halo, sword of light)

then run  python tools/bbmodel_to_java.py blockbench/little_angel.bbmodel LittleAngel little_angel
to regenerate client/model/LittleAngelGeometry.java (and the texture again from the .bbmodel).

Everything is written in Minecraft model space (y down, as in PartPose / addBox) and turned into Blockbench space here.
The bones keep the old pivots and names, so the animations in LittleAngelModel still fit.
"""
import base64
import io
import json
import math
import uuid
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parent.parent
TEX = ROOT / "src/main/resources/assets/otherside/textures/entity"
SIZE = 256

# --------------------------------------------------------------------------------------------
# The model: bones (name, parent, offset, rotation in radians) and their cubes
# cube: (uv key, x, y, z, w, h, d, material) ; the same uv key shares the texture (left side mirrored)
# --------------------------------------------------------------------------------------------

BONES = []


def bone(name, parent, offset, rot=(0.0, 0.0, 0.0), cubes=()):
    BONES.append({"name": name, "parent": parent, "offset": offset, "rot": rot, "cubes": list(cubes)})


def build():
    bone("body", None, (0, 4, 0), cubes=[
        ("suit", -5, -18, -3, 10, 17, 6, "suit"),
        ("chest", -6, -18.5, -3.5, 12, 9, 7, "chest"),
        ("gem", -1.5, -15.5, -4.3, 3, 3, 1, "gem"),
        ("abs", -4.5, -9.5, -3.2, 9, 6, 6.4, "abs"),
        ("belt", -5, -3.5, -3.6, 10, 2, 7.2, "darkgold"),
        ("buckle", -1.5, -4, -4.3, 3, 3, 1, "gem"),
        ("gorget", -4, -21, -3.2, 8, 3, 6.4, "gold"),
        ("cowl", -5, -22, 0.4, 10, 4, 3, "cloth"),
        ("tasset", -7, -2, -4, 4, 7, 8, "tasset"),
        ("tasset", 3, -2, -4, 4, 7, 8, "tasset", True),
        ("fauld", -4.5, -1.5, -4, 9, 5, 1, "fauld"),
    ])
    bone("tabard", "body", (0, 1.5, -4.1), cubes=[("tabard", -2.5, 0, -0.5, 5, 18, 1, "tabard")])
    bone("cape", "body", (0, -20, 3.6), (0.06, 0.0, 0.0))
    for i, (x, length) in enumerate(((-4.5, 37), (-1.5, 40), (1.5, 38), (4.5, 35))):
        bone(f"cape_{i}", "cape", (x, 0, 0), cubes=[(f"cape{i}", -1.5, 0, 0, 3, length, 1, "cape")])

    bone("head", "body", (0, -21, -0.5), cubes=[
        ("helm", -3.5, -8, -3.5, 7, 8, 7, "helm"),
        ("visor", -3, -6.5, -4.1, 6, 5, 1, "visor"),
        ("crest", -0.5, -10.5, -3, 1, 3, 8, "gold"),
        ("hood", -4.2, -9, -1.5, 8.4, 9.5, 6, "hood"),
    ])
    for side in (-1, 1):
        name = "right" if side < 0 else "left"
        mirror = side > 0
        bone(f"{name}_helm_wing", "head", (side * 3.9, -5.5, -1.5), (-0.45, side * -0.35, side * 0.55), cubes=[
            ("hw1", -0.5, -7.5, 0, 1, 7.5, 2.5, "gold", mirror),
            ("hw2", -0.5, -6, 2.5, 1, 6, 2, "gold", mirror),
            ("hw3", -0.5, -4.5, 4.5, 1, 4.5, 2, "gold", mirror),
        ])
    bone("halo", "head", (0, -4, 6.5))
    for i in range(16):
        a = i * 2 * math.pi / 16
        bone(f"halo_seg_{i}", "halo", (round(math.sin(a) * 7.5, 3), round(-math.cos(a) * 7.5, 3), 0), (0.0, 0.0, a),
             cubes=[("haloseg", -1.6, -0.6, 0, 3.2, 1.2, 0, "halo")])
    for i in range(8):
        a = (i + 0.5) * 2 * math.pi / 8
        bone(f"halo_ray_{i}", "halo", (round(math.sin(a) * 10, 3), round(-math.cos(a) * 10, 3), 0.1), (0.0, 0.0, a),
             cubes=[("haloray", -0.4, -1.8, 0, 0.8, 3.6, 0, "halo")])

    for side in (-1, 1):
        name = "right" if side < 0 else "left"
        mirror = side > 0

        def sx(x0, w):
            return x0 if side < 0 else -x0 - w

        bone(f"{name}_arm", "body", (side * 10, -18, 0), cubes=[
            ("upperarm", sx(-2, 4), -1, -2, 4, 8, 4, "suit", mirror),
            ("pauldron", sx(-5, 7), -4, -4, 7, 6, 8, "pauldron", mirror),
            ("pauldtop", sx(-4.5, 6), -5.5, -3.5, 6, 2, 7, "gold", mirror),
            ("pauldflare", sx(-6, 2), -1.5, -4.5, 2, 4, 9, "gold", mirror),
            ("bracer", -2.5, 6, -2.5, 5, 5.5, 5, "bracer", mirror),
            ("gauntlet", -2.5, 11, -2.5, 5, 4, 5, "gold", mirror),
        ])
        # wings of real feathers (an angel's arch): a gold-edged arm rising up and out from the shoulder blades, the flight
        # feathers hanging from it, short and straight down near the body, longer and swept out and up towards the tip;
        # a shorter layer of coverts over them
        wing = f"{name}_wing"
        bone(wing, "body", (side * 3, -15, 3.8))
        theta = 0.62
        reach = 31.0
        bone(f"{name}_wing_arm", wing, (0, 0, 0), (0.0, 0.0, round(side * theta, 4)),
             cubes=[("wingarm", -1.5, -reach, -1.2, 3, reach, 2.2, "covert", mirror)])

        def along(s_, z):
            return (round(side * math.sin(theta) * s_, 3), round(-math.cos(theta) * s_, 3), z)

        flights = 14
        for i in range(flights):
            t = i / (flights - 1)
            phi = 0.12 + (t ** 1.5) * 2.35
            length = round(20 + 19 * t, 1)
            bone(f"{name}_feather_{i}", wing, along(3 + 27.5 * t, round(0.5 + 0.11 * i, 3)),
                 (round(-0.12 * (1 - t), 3), 0.0, round(side * (math.pi - phi), 4)),
                 cubes=[(f"feather{i}", -4, -length, 0, 8, length, 1, "feather", mirror)])
        coverts = 10
        for i in range(coverts):
            t = i / (coverts - 1)
            phi = 0.15 + (t ** 1.5) * 2.1
            length = round(11 + 9 * t, 1)
            bone(f"{name}_covert_{i}", wing, along(2 + 26 * t, -0.3),
                 (0.0, 0.0, round(side * (math.pi - phi), 4)),
                 cubes=[(f"covert{i}", -4, -length, -0.4, 8, length, 1, "covert", mirror)])

        bone(f"{name}_leg", None, (side * 3, 4, 0), cubes=[
            ("thigh", -2, 0, -2, 4, 9, 4, "suit", mirror),
            ("cuisse", -2.4, 0.5, -2.6, 4.8, 7, 5, "plate", mirror),
            ("knee", -2.6, 7.5, -2.8, 5.2, 3.5, 5.2, "gold", mirror),
            ("kneespike", -0.5, 8, -4.6, 1, 2.5, 2, "gold", mirror),
            ("greave", -2.5, 11, -2.5, 5, 7, 5, "greave", mirror),
            ("sabaton", -2.5, 17, -4.5, 5, 3, 7, "gold", mirror),
        ])

    bone("right_sword", "right_arm", (0, 13.5, 0), cubes=[
        ("grip", -0.5, -0.5, -2.5, 1, 1, 5, "grip"),
        ("pommel", -1, -1, 2.5, 2, 2, 1.5, "gem"),
        ("guard", -3.5, -1, -3.5, 7, 2, 1, "gold"),
        ("guardtip", -4.5, -2.5, -3.5, 1, 2, 1, "gold"),
        ("guardtip", 3.5, -2.5, -3.5, 1, 2, 1, "gold", True),
        ("blade", -0.5, -1.5, -30, 1, 3, 26.5, "blade"),
    ])
    bone("left_shield", "left_arm", (3, 7, 0), cubes=[
        ("shield", 0, -9, -5, 1.2, 17, 10, "shield"),
        ("shieldridge", 1.2, -8, -1, 0.8, 15, 2, "gold"),
        ("shieldtip", 0, 8, -3.5, 1.2, 2, 7, "shieldtip"),
        ("shieldtip2", 0, 10, -1.5, 1.2, 1.5, 3, "gold"),
    ])


# --------------------------------------------------------------------------------------------
# Texture painting (box UV layout as in ModelPart.Cube)
# --------------------------------------------------------------------------------------------

def h(*v):
    x = 2166136261
    for n in v:
        x = ((x ^ (int(n) & 0xFFFFFFFF)) * 16777619) & 0xFFFFFFFF
    return (x % 1000) / 1000.0


def mix(c1, c2, t):
    return tuple(int(round(c1[i] + (c2[i] - c1[i]) * t)) for i in range(3))


def shade(c, k):
    return tuple(max(0, min(255, int(round(v * k)))) for v in c)


WHITE = (244, 245, 250)
WHITE_D = (200, 204, 222)
GOLD = (212, 166, 62)
GOLD_L = (252, 222, 128)
GOLD_D = (130, 88, 30)
SUIT = (36, 38, 54)
CLOTH = (248, 246, 240)
CLOTH_D = (214, 212, 206)
BLUE = (80, 196, 255)
DEEP = (40, 58, 120)
STEEL = (58, 70, 102)

# the game shades each face itself; only a touch here
FACE_LIGHT = {"top": 1.05, "bottom": 0.85, "front": 1.0, "back": 0.97, "right": 0.97, "left": 0.97}


def bevel(a, b, fw, fh, c):
    """Lighter top-left edge, darker bottom-right edge."""
    if fw >= 3 and fh >= 3:
        if b == 0 or a == 0:
            return shade(c, 1.12)
        if b == fh - 1 or a == fw - 1:
            return shade(c, 0.72)
    return c


def paint(mat, face, a, b, fw, fh, key):
    """Returns ((r, g, b, alpha), glow or None) for texel (a, b) of a face fw x fh (b counts downwards)."""
    k = FACE_LIGHT[face]
    n = h(a, b, sum(map(ord, key)), len(face) * 7)
    glow = None
    vertical = face not in ("top", "bottom")
    ao = 1.0 - (0.12 * b / max(1, fh - 1) if vertical else 0.0)

    if mat in ("plate", "chest", "pauldron", "bracer", "greave", "tasset"):
        c = mix(WHITE, WHITE_D, 0.25 * n)
        trim = (a == 0 or a == fw - 1 or b == 0 or b == fh - 1) and fw >= 3 and fh >= 3
        if trim:
            c = GOLD_L if (b == 0 or a == 0) else GOLD_D
        if mat == "chest" and face == "front":
            # sculpted breastplate: a gold keel down the middle, curving plate lines over the chest
            mid = (fw - 1) / 2.0
            if abs(a - mid) < 0.6 and 1 <= b <= fh - 2:
                c = GOLD
            elif b == 5 and 1 <= a <= fw - 2 and abs(a - mid) > 1:
                c = shade(WHITE_D, 0.9)
            elif b == 4 and 1 <= a <= fw - 2 and abs(a - mid) > 1:
                c = shade(WHITE, 1.08)
        if mat == "chest" and face == "back":
            if 2 <= a <= fw - 3 and b in (2, 5):
                c = GOLD_D
        if mat == "pauldron" and vertical and not trim:
            if b in (2, 4):
                c = shade(GOLD, 0.95) if a % 3 else GOLD_L
        if mat == "greave" and face == "front" and not trim:
            if abs(a - (fw - 1) / 2.0) < 0.6:
                c = GOLD
        if mat == "tasset" and vertical and not trim and b % 3 == 2:
            c = GOLD_D
        c = shade(bevel(a, b, fw, fh, c), k * ao)
        return (*c, 255), glow

    if mat in ("gold", "helm", "abs", "darkgold", "shieldtip"):
        base = mix(GOLD, GOLD_L, 0.35 * n) if mat != "darkgold" else mix(GOLD_D, GOLD, 0.4 + 0.3 * n)
        c = bevel(a, b, fw, fh, base)
        if mat == "abs" and vertical and b in (1, 3, 5):
            c = shade(GOLD_D, 1.05)
        if mat == "helm":
            if face == "top" and abs(a - (fw - 1) / 2.0) < 0.6:
                c = GOLD_L
            if vertical and b == fh - 2:
                c = GOLD_D
        c = shade(c, k * ao)
        return (*c, 255), glow

    if mat == "suit":
        c = mix(SUIT, shade(SUIT, 1.5), 0.5 * n)
        if (a + b) % 2 == 0:
            c = shade(c, 1.15)
        return (*shade(c, k * ao), 255), glow

    if mat in ("cloth", "hood", "cape", "tabard", "fauld"):
        fold = 0.5 + 0.5 * math.sin(a * 1.9 + (sum(map(ord, key)) % 7))
        c = mix(CLOTH, CLOTH_D, 0.55 * fold + 0.1 * n)
        if mat == "cape":
            if face == "front":  # the inside, toward the body: deep blue lining
                c = mix(DEEP, shade(DEEP, 1.4), 0.4 * fold)
            if b >= fh - 3 and face in ("back", "right", "left"):
                c = GOLD if b == fh - 3 else c
            # ragged hem: holes cut into the last texels
            if b >= fh - 4 + int(3 * h(a, key.__len__())):
                return (0, 0, 0, 0), None
        if mat == "tabard":
            if a == 0 or a == fw - 1:
                c = GOLD
            if face == "front":
                # a blue cross with wings near the top
                mid = (fw - 1) / 2.0
                if (abs(a - mid) < 0.6 and 2 <= b <= 7) or (b == 4 and 1 <= a <= fw - 2):
                    c = BLUE
                    glow = (60, 150, 255, 255)
            if b >= fh - 2:
                c = GOLD if b == fh - 2 else GOLD_D
        if mat == "fauld":
            if b == fh - 1:
                c = GOLD
            elif a % 3 == 0:
                c = CLOTH_D
        if mat == "hood":
            if face == "front":
                return (0, 0, 0, 0), None  # open at the front: the helm shows through
            if vertical and b == fh - 1:
                c = GOLD
        return (*shade(c, k * ao), 255), glow

    if mat == "visor":
        c = mix(WHITE, WHITE_D, 0.2 * n)
        if face == "front":
            mid = (fw - 1) / 2.0
            slit = (b == 1 and 0 < a < fw - 1) or (abs(a - mid) < 0.6 and 1 <= b <= 3)
            if slit:
                return (18, 30, 60, 255), (120, 220, 255, 255)
            if b == fh - 1:
                c = GOLD
        return (*shade(bevel(a, b, fw, fh, c), k), 255), glow

    if mat == "gem":
        c = GOLD
        inner = 0 < a < fw - 1 and 0 < b < fh - 1
        if inner or fw <= 2 or fh <= 2:
            if face in ("front", "back") or fw <= 2:
                return (*BLUE, 255), (90, 210, 255, 255)
        return (*shade(bevel(a, b, fw, fh, c), k), 255), glow

    if mat == "grip":
        c = (70, 44, 30) if (a + b) % 2 else (110, 74, 40)
        return (*shade(c, k), 255), glow

    if mat == "blade":
        edge = a == 0 or a == fw - 1 or b == 0 or b == fh - 1
        c = (220, 248, 255) if not edge else (120, 210, 255)
        return (*c, 255), ((150, 235, 255, 255) if not edge else (60, 170, 255, 255))

    if mat == "halo":
        return (0, 0, 0, 0), (120, 215, 255, 255)

    if mat == "shield":
        c = mix(STEEL, shade(STEEL, 1.3), 0.4 * n)
        border = a == 0 or a == fw - 1 or b == 0 or b == fh - 1
        if border:
            c = GOLD_L if (a == 0 or b == 0) else GOLD_D
        elif face == "left":  # the outer face (+x): a gold winged emblem round a blue gem
            cx, cy = (fw - 1) / 2.0, fh * 0.42
            dx, dy = abs(a - cx), b - cy
            if dx < 1.1 and abs(dy) < 1.1:
                return (*BLUE, 255), (90, 210, 255, 255)
            if abs(dy + dx * 0.55) < 0.7 and dx < 4.5:
                c = GOLD
            if abs(dy - 3.5 + dx * 0.25) < 0.6 and dx < 3.5:
                c = GOLD
            if dx < 0.6 and 2 <= dy <= 6:
                c = GOLD_D
        return (*shade(c, k), 255), glow

    if mat in ("feather", "covert", "scapular"):
        # one long feather, its tip at the top (b = 0): white, a pale quill, gold-edged; the tips ragged
        mid = (fw - 1) / 2.0
        t = b / max(1, fh - 1)
        if mat == "feather":
            c = mix((250, 250, 255), (205, 210, 232), 0.5 * t + 0.15 * n)
            if b < 3:
                c = mix(GOLD_L, (250, 250, 255), b / 3.0)
        elif mat == "covert":
            c = mix((246, 244, 238), (226, 214, 180), 0.4 * t + 0.1 * n)
            if b < 2:
                c = GOLD
        else:
            c = mix(GOLD, GOLD_L, 0.4 * n)
        if face in ("front", "back") and fw >= 3:
            if abs(a - mid) < 0.6 and b > 1:
                c = shade(c, 0.86)
            if a == 0 or a == fw - 1:
                c = shade(c, 0.9) if mat != "covert" else GOLD
            # ragged feather tip and a few nicks in the vanes
            if b < 2 and (a == 0 or a == fw - 1):
                return (0, 0, 0, 0), None
            if mat == "feather" and (a == 0 or a == fw - 1) and h(a, b, key.__len__()) < 0.07:
                return (0, 0, 0, 0), None
        # a faint inner light, so the white feathers stay bright in any light (stronger at the gold tips)
        glow = (110, 90, 40, 255) if b < 2 and mat == "feather" else (46, 46, 60, 255)
        return (*shade(c, k * (0.95 + 0.05 * n)), 255), glow

    raise ValueError(mat)


def faces(u, v, w, hgt, d):
    """The six regions of a box UV: name -> (x, y, width, height)."""
    return {
        "top": (u + d, v, w, d),
        "bottom": (u + d + w, v, w, d),
        "right": (u, v + d, d, hgt),
        "front": (u + d, v + d, w, hgt),
        "left": (u + d + w, v + d, d, hgt),
        "back": (u + d + w + d, v + d, w, hgt),
    }


def pack(keys):
    """Shelf packing of the box UV nets (sizes rounded up), tallest first."""
    items = sorted(keys.items(), key=lambda kv: -(math.ceil(kv[1][2]) + math.ceil(kv[1][1])))
    x = y = shelf = 0
    out = {}
    for key, (w, hgt, d) in items:
        nw = 2 * (math.ceil(w) + math.ceil(d))
        nh = math.ceil(d) + math.ceil(hgt)
        if x + nw > SIZE:
            x, y, shelf = 0, y + shelf, 0
        out[key] = (x, y)
        x += nw
        shelf = max(shelf, nh)
    if y + shelf > SIZE:
        raise SystemExit(f"texture full: {y + shelf} > {SIZE}")
    return out


def main():
    build()
    sizes = {}
    mats = {}
    for b in BONES:
        for c in b["cubes"]:
            key, w, hgt, d, mat = c[0], c[4], c[5], c[6], c[7]
            sizes[key] = (w, hgt, d)
            mats[key] = mat
    uv = pack(sizes)
    img = Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0))
    glow = Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0))
    for key, (u, v) in uv.items():
        w, hgt, d = (math.ceil(s) for s in sizes[key])
        for face, (fx, fy, fw, fh) in faces(u, v, w, hgt, d).items():
            for a in range(fw):
                for bb in range(fh):
                    col, gl = paint(mats[key], face, a, bb, fw, fh, key)
                    img.putpixel((fx + a, fy + bb), col)
                    if gl:
                        glow.putpixel((fx + a, fy + bb), gl)
    TEX.mkdir(parents=True, exist_ok=True)
    img.save(TEX / "little_angel.png")
    glow.save(TEX / "little_angel_glow.png")

    # ---- Blockbench project ----
    absolute = {}
    groups = []
    elements = []
    nodes = {}
    outliner = []
    for b in BONES:
        parent = absolute.get(b["parent"], (0, 0, 0))
        ab = tuple(parent[i] + b["offset"][i] for i in range(3))
        absolute[b["name"]] = ab
        rx, ry, rz = b["rot"]
        gid = str(uuid.uuid5(uuid.NAMESPACE_URL, "little_angel/" + b["name"]))
        origin = [-ab[0], 24 - ab[1], ab[2]]
        groups.append({
            "name": b["name"], "uuid": gid, "export": True, "locked": False, "scope": 0, "selected": False, "visibility": True,
            "origin": [round(o, 4) for o in origin],
            "rotation": [round(-math.degrees(rx), 3), round(-math.degrees(ry), 3), round(math.degrees(rz), 3)],
            "color": 0, "children": [], "reset": False, "shade": True, "mirror_uv": False, "autouv": 0, "isOpen": False,
        })
        node = {"uuid": gid, "isOpen": False, "children": []}
        nodes[b["name"]] = node
        (nodes[b["parent"]]["children"] if b["parent"] else outliner).append(node)
        for i, c in enumerate(b["cubes"]):
            key, x0, y0, z0, w, hgt, d, mat = c[:8]
            mirror = len(c) > 8 and c[8]
            to_x = -ab[0] - x0
            to_y = 24 - ab[1] - y0
            from_z = ab[2] + z0
            eid = str(uuid.uuid5(uuid.NAMESPACE_URL, f"little_angel/{b['name']}/{i}"))
            elements.append({
                "name": key, "box_uv": True, "rescale": False, "locked": False, "render_order": "default",
                "allow_mirror_modeling": True, "from": [round(to_x - w, 4), round(to_y - hgt, 4), round(from_z, 4)],
                "to": [round(to_x, 4), round(to_y, 4), round(from_z + d, 4)], "autouv": 0, "color": 0,
                "origin": [round(o, 4) for o in origin], "uv_offset": list(uv[key]), "mirror_uv": bool(mirror),
                "faces": {f: {"uv": [0, 0, 0, 0], "texture": 0} for f in ("north", "east", "south", "west", "up", "down")},
                "type": "cube", "uuid": eid, "export": True, "inflate": 0,
            })
            node["children"].append(eid)

    buf = io.BytesIO()
    img.save(buf, format="PNG")
    model = {
        "meta": {"format_version": "5.0", "model_format": "modded_entity", "box_uv": True},
        "name": "little_angel", "model_identifier": "", "modded_entity_entity_class": "", "modded_entity_version": "1.17",
        "modded_entity_flip_y": True, "visible_box": [3, 5, 1], "variable_placeholders": "", "variable_placeholder_buttons": [],
        "timeline_setups": [], "unhandled_root_fields": {},
        "resolution": {"width": SIZE, "height": SIZE},
        "elements": elements, "groups": groups, "outliner": outliner,
        "textures": [{
            "name": "little_angel", "path": "", "folder": "", "namespace": "", "id": "0", "group": "", "scope": 0,
            "width": SIZE, "height": SIZE, "uv_width": SIZE, "uv_height": SIZE, "particle": False, "use_as_default": False,
            "layers_enabled": False, "sync_to_project": "", "file_format": "png", "render_mode": "default", "render_sides": "auto",
            "wrap_mode": "limited", "pbr_channel": "color", "fps": 7, "force_translucent": False, "frame_time": 1,
            "frame_order_type": "loop", "frame_order": "", "frame_interpolate": False, "visible": True, "internal": True,
            "saved": False, "uuid": str(uuid.uuid5(uuid.NAMESPACE_URL, "little_angel/texture")),
            "source": "data:image/png;base64," + base64.b64encode(buf.getvalue()).decode(),
        }],
    }
    (ROOT / "blockbench/little_angel.bbmodel").write_text(json.dumps(model, indent=1), encoding="utf-8")
    print(f"{len(BONES)} bones, {len(elements)} cubes, {len(uv)} texture nets")


if __name__ == "__main__":
    main()
