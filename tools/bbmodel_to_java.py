"""
Converts a Blockbench "modded entity" model into NeoForge 1.21.1 Java code:
  * <Name>Geometry.java   -> LayerDefinition (accepts a CubeDeformation, e.g. for an energy shield layer)
  * <Name>Animations.java -> vanilla AnimationDefinitions (one per Blockbench animation)
  * the embedded texture   -> textures/entity/<texture>.png

Usage:
  python tools/bbmodel_to_java.py blockbench/agent_b75.bbmodel AgentB75 agent_b75

Blockbench -> Minecraft model space is a 180 degree turn around Z:
  position (x, y, z) -> (-x, 24 - y, z), rotation (rx, ry, rz) -> (-rx, -ry, rz).
"""
import base64
import json
import math
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
JAVA = ROOT / "src/main/java/com/marco/otherside/client"
TEXTURES = ROOT / "src/main/resources/assets/otherside/textures/entity"


def f(v):
    v = round(float(v), 4)
    if v == 0:
        v = 0.0
    return f"{v}F"


def num(s):
    s = str(s).strip()
    return float(s) if s else 0.0


def ident(name):
    name = re.sub(r"\W", "_", name)
    return "_" + name if name[:1].isdigit() else name


class Geometry:
    def __init__(self, model):
        self.elements = {e["uuid"]: e for e in model["elements"]}
        self.groups = {g["uuid"]: g for g in model["groups"]}
        self.lines = []
        self.rot_counter = {}

    def part_pose(self, origin, parent_origin, rotation):
        if parent_origin is None:
            off = (-origin[0], 24 - origin[1], origin[2])
        else:
            off = (-(origin[0] - parent_origin[0]), -(origin[1] - parent_origin[1]), origin[2] - parent_origin[2])
        rx, ry, rz = rotation or (0, 0, 0)
        if rx or ry or rz:
            return (f"PartPose.offsetAndRotation({f(off[0])}, {f(off[1])}, {f(off[2])}, "
                    f"{f(math.radians(-rx))}, {f(math.radians(-ry))}, {f(math.radians(rz))})")
        return f"PartPose.offset({f(off[0])}, {f(off[1])}, {f(off[2])})"

    @staticmethod
    def box(e, origin):
        fr, to = e["from"], e["to"]
        u, v = e.get("uv_offset") or (0, 0)
        size = [to[i] - fr[i] for i in range(3)]
        x0, y0, z0 = origin[0] - to[0], origin[1] - to[1], fr[2] - origin[2]
        deform = f"def.extend({f(e['inflate'])})" if e.get("inflate") else "def"
        mirror = e.get("mirror_uv")
        s = f".texOffs({u}, {v})"
        s += ".mirror()" if mirror else ""
        s += f".addBox({f(x0)}, {f(y0)}, {f(z0)}, {f(size[0])}, {f(size[1])}, {f(size[2])}, {deform})"
        s += ".mirror(false)" if mirror else ""
        return s

    def emit_group(self, node, parent_var, parent_origin):
        g = self.groups[node["uuid"]]
        name = g["name"]
        var = ident(name)
        origin = g["origin"]
        plain = []
        rotated = []
        for child in node["children"]:
            if isinstance(child, str):
                e = self.elements[child]
                if e.get("export") is False:
                    continue
                if any(e.get("rotation") or (0, 0, 0)):
                    rotated.append(e)
                else:
                    plain.append(e)
        cubes = "".join(self.box(e, origin) for e in plain)
        self.lines.append(f'        PartDefinition {var} = {parent_var}.addOrReplaceChild("{name}", '
                          f'CubeListBuilder.create(){cubes}, {self.part_pose(origin, parent_origin, g.get("rotation"))});')
        for e in rotated:
            n = self.rot_counter.get(name, 0) + 1
            self.rot_counter[name] = n
            pivot = e["origin"]
            self.lines.append(f'        {var}.addOrReplaceChild("{name}_r{n}", CubeListBuilder.create(){self.box(e, pivot)}, '
                              f'{self.part_pose(pivot, origin, e["rotation"])});')
        for child in node["children"]:
            if not isinstance(child, str):
                self.emit_group(child, var, origin)

    def build(self, outliner):
        for node in outliner:
            if not isinstance(node, str):
                self.emit_group(node, "root", None)
        return "\n".join(self.lines)


INTERP = {"catmullrom": "CATMULLROM"}


def animations_java(model):
    groups = {g["uuid"]: g["name"] for g in model["groups"]}
    out = []
    for anim in model.get("animations", []):
        const = ident(anim["name"]).upper()
        builder = f"AnimationDefinition.Builder.withLength({f(anim['length'])})"
        if anim.get("loop") == "loop":
            builder += ".looping()"
        channels = []
        for uid, animator in anim.get("animators", {}).items():
            bone = groups.get(uid, animator.get("name"))
            by_channel = {}
            for kf in animator.get("keyframes", []):
                by_channel.setdefault(kf["channel"], []).append(kf)
            for channel, kfs in by_channel.items():
                if channel not in ("rotation", "position", "scale"):
                    continue
                frames = []
                for kf in sorted(kfs, key=lambda k: k["time"]):
                    dp = kf["data_points"][0]
                    x, y, z = num(dp.get("x", 0)), num(dp.get("y", 0)), num(dp.get("z", 0))
                    if channel == "rotation":
                        vec = f"KeyframeAnimations.degreeVec({f(-x)}, {f(-y)}, {f(z)})"
                        target = "ROTATION"
                    elif channel == "position":
                        vec = f"KeyframeAnimations.posVec({f(-x)}, {f(y)}, {f(z)})"
                        target = "POSITION"
                    else:
                        vec = f"KeyframeAnimations.scaleVec({f(x)}, {f(y)}, {f(z)})"
                        target = "SCALE"
                    interp = INTERP.get(kf.get("interpolation"), "LINEAR")
                    frames.append(f"                    new Keyframe({f(kf['time'])}, {vec}, AnimationChannel.Interpolations.{interp})")
                channels.append(f'            .addAnimation("{bone}", new AnimationChannel(AnimationChannel.Targets.{target},\n'
                                + ",\n".join(frames) + "))")
        out.append(f"    public static final AnimationDefinition {const} = {builder}\n" + "\n".join(channels) + "\n            .build();")
    return "\n\n".join(out)


HEADER = "// GENERATED by tools/bbmodel_to_java.py from {src} - edit the .bbmodel and re-run instead of editing by hand.\n"


def main(src, class_prefix, texture_name):
    model = json.load(open(src, encoding="utf-8"))
    res = model.get("resolution", {"width": 64, "height": 64})
    geo = Geometry(model).build(model["outliner"])
    header = HEADER.format(src=Path(src).as_posix())

    (JAVA / "model").mkdir(parents=True, exist_ok=True)
    (JAVA / "model" / f"{class_prefix}Geometry.java").write_text(f"""{header}package com.marco.otherside.client.model;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

public final class {class_prefix}Geometry {{

    public static LayerDefinition create(CubeDeformation def) {{
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
{geo}
        return LayerDefinition.create(mesh, {res['width']}, {res['height']});
    }}

    private {class_prefix}Geometry() {{
    }}
}}
""", encoding="utf-8")

    (JAVA / "animation").mkdir(parents=True, exist_ok=True)
    (JAVA / "animation" / f"{class_prefix}Animations.java").write_text(f"""{header}package com.marco.otherside.client.animation;

import net.minecraft.client.animation.AnimationChannel;
import net.minecraft.client.animation.AnimationDefinition;
import net.minecraft.client.animation.Keyframe;
import net.minecraft.client.animation.KeyframeAnimations;

public final class {class_prefix}Animations {{

{animations_java(model)}

    private {class_prefix}Animations() {{
    }}
}}
""", encoding="utf-8")

    tex = model["textures"][0]["source"]
    TEXTURES.mkdir(parents=True, exist_ok=True)
    (TEXTURES / f"{texture_name}.png").write_bytes(base64.b64decode(tex.split(",", 1)[1]))
    print(f"Generated {class_prefix}Geometry, {class_prefix}Animations and {texture_name}.png "
          f"({len(model.get('animations', []))} animations)")


if __name__ == "__main__":
    main(sys.argv[1], sys.argv[2], sys.argv[3])
