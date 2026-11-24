"""
Paints the Guardian Shield (the Portal Guardian statue's stone tower shield) with baked ambient occlusion.

The Blockbench model shared texture space between mirrored parts, which cannot hold per-face shadow, so every face
first gets its own spot in the 64x64 texture (shelf packing, one texel per pixel of the model). Then, for every texel,
its point and normal on the model are worked out (Minecraft face conventions, element rotations included) and
40 cosine-weighted rays are cast against every cube to measure how much open sky it sees. The stone is painted like
the statue's (tools/portal_guardian_texture.py): weathered grey, lichen on the tops, moss in the crevices, worn edges,
and a glowing cyan cross carved into the front with cracks running out of it.

Output:
  * the .bbmodel rewritten with the new UVs and the new texture embedded
  * textures/item/guardian_shield_glow.png: the glowing pixels only (drawn full bright by the item model)

Usage:
  python tools/guardian_shield_texture.py <in.bbmodel> [out.bbmodel]
then
  python tools/bbmodel_item_to_json.py blockbench/guardian_shield_item.bbmodel sentinel_shield guardian_shield --blocking --glow
"""
import base64
import io
import json
import sys
from pathlib import Path

from PIL import Image

sys.path.insert(0, str(Path(__file__).resolve().parent))
from ao_bake import pack, samples  # noqa: E402
from portal_guardian_texture import (CRACK_DARK, CRACK_GLOW, CRACK_HOT, LICHEN, MOSS, STONE, fbm, hash3, mix,  # noqa: E402
                                     poly_dist, scale)

ROOT = Path(__file__).resolve().parent.parent
GLOW_OUT = ROOT / "src/main/resources/assets/otherside/textures/item/guardian_shield_glow.png"
SIZE = 64

SLAB = (124, 124, 119)     # the carved front slab, a shade darker than the frame
STUD = (98, 97, 93)

# The cross on the slab's front and the cracks spreading from it, in model (x, y)
CROSS_V = [(8.0, 10.0), (8.0, 22.0)]
CROSS_H = [(4.0, 19.0), (12.0, 19.0)]
CRACKS = [
    [(8.0, 10.0), (9.0, 8.5), (10.5, 7.5), (11.5, 6.0)],
    [(4.0, 19.0), (3.5, 20.5), (3.0, 22.5)],
    [(12.0, 19.0), (12.5, 16.5), (13.0, 15.0)],
    [(8.0, 22.0), (7.0, 23.5), (6.5, 25.0)],
]


def role(e):
    size = [abs(e["to"][k] - e["from"][k]) for k in range(3)]
    if size[0] >= 11 and size[1] >= 20:
        return "slab"
    if (e.get("rotation") or [0, 0, 0])[1] and size[1] <= 2:
        return "stud"
    return "stone"


def paint(elements, smp):
    img = Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0))
    glow = Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0))
    for u, v, p, n, ao, i, face, a, b in smp:
        x, y, z = p
        nx, ny, nz = n
        kind = role(elements[i])
        base = SLAB if kind == "slab" else STUD if kind == "stud" else STONE
        nse = fbm(x * 0.35, y * 0.35, z * 0.35, 7)
        grain = hash3(u, v, i, 3) - 0.5
        col = scale(base, 0.90 + 0.20 * nse + 0.07 * grain)
        lich = fbm(x * 0.5 + 9, y * 0.5, z * 0.5, 21)
        if ny > 0.5 and lich > 0.5:
            col = mix(col, LICHEN, min(1.0, (lich - 0.5) * 4))
        moss = fbm(x * 0.4, y * 0.4 + 3, z * 0.4, 44) + (1 - ao) * 0.9 + max(0.0, ny) * 0.25
        if moss > 1.05:
            col = mix(col, scale(MOSS, 0.85 + 0.3 * nse), min(0.85, (moss - 1.05) * 3))
        vein = abs(fbm(x * 0.3, y * 0.3, z * 0.3, 77) - 0.5)
        if vein < 0.01:
            col = scale(col, 0.74)
        lam = 0.80 + 0.20 * (0.35 * nx + 0.85 * ny - 0.40 * nz)
        col = scale(col, lam * (0.30 + 0.70 * ao ** 1.4))
        if abs(ny) < 0.5:
            if b < 0.12 and kind != "slab":
                col = scale(col, 1.12)
            elif b > 0.9 and kind != "slab":
                col = scale(col, 0.84)
        elif a < 0.1 or a > 0.9 or b < 0.1 or b > 0.9:
            col = scale(col, 1.06 if ny > 0 else 0.9)
        g = None
        if kind == "slab" and face == "south":
            # two carved bands across the back, where it is strapped to the forearm: lit top edge, shadowed bottom
            for top in (20.0, 11.0):
                if top - 2.0 < y < top:
                    col = scale(col, 1.14 if y > top - 0.6 else 0.62 if y < top - 1.4 else 0.84)
        if kind == "slab" and face == "north":
            d_cross = min(poly_dist(x, y, CROSS_V), poly_dist(x, y, CROSS_H))
            d_crack = min(poly_dist(x, y, c) for c in CRACKS)
            if d_cross < 0.75:
                col = g = CRACK_HOT if d_cross < 0.3 and abs(y - 19) < 1.2 and abs(x - 8) < 1.2 else CRACK_GLOW
            elif d_crack < 0.45:
                col = g = CRACK_GLOW
            elif d_cross < 1.6 or d_crack < 1.0:
                col = CRACK_DARK if d_cross < 1.6 else scale(col, 0.55)
            elif d_cross < 2.3 and hash3(u, v, 5, 9) > 0.5:
                col = scale(col, 1.15)
        img.putpixel((u, v), tuple(max(0, min(255, int(round(ch)))) for ch in col) + (255,))
        if g:
            glow.putpixel((u, v), tuple(int(ch) for ch in g) + (255,))
    return img, glow


def main(src, dst):
    model = json.load(open(src, encoding="utf-8"))
    model["resolution"] = {"width": SIZE, "height": SIZE}
    elements = model["elements"]
    placed = pack(elements, SIZE)
    for (i, face), (x0, y0, w, h) in placed.items():
        f = elements[i]["faces"][face]
        f["uv"] = [x0, y0, x0 + w, y0 + h]
        f.pop("rotation", None)
        f["texture"] = 0
    img, glow = paint(elements, samples(elements, placed))
    buf = io.BytesIO()
    img.save(buf, "PNG")
    tex = model["textures"][0]
    tex["source"] = "data:image/png;base64," + base64.b64encode(buf.getvalue()).decode()
    tex["name"] = "guardian_shield"
    for k in ("width", "height", "uv_width", "uv_height"):
        if k in tex:
            tex[k] = SIZE
    Path(dst).write_text(json.dumps(model, indent=1), encoding="utf-8")
    glow.save(GLOW_OUT)
    print("wrote", dst, "and", GLOW_OUT)


if __name__ == "__main__":
    main(sys.argv[1], sys.argv[2] if len(sys.argv) > 2 else sys.argv[1])
