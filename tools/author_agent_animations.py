"""
Adds the Agent B-75 combat animations to a copy of the Blockbench model.

Usage: python tools/author_agent_animations.py <source.bbmodel> blockbench/agent_b75.bbmodel

Poses are written in Blockbench space (degrees / pixels). Every bone used by any pose of an
animation gets a keyframe at every pose time, so the result stays editable in Blockbench.
The original "parado" (idle) animation is kept untouched.
"""
import json
import sys
import uuid


def arms(x, z=0.0, fore=0.0):
    """Both arms: x = forward swing, z = raise sideways (outwards), fore = elbow bend."""
    return {"armR": {"rot": (x, 0, -z)}, "armL": {"rot": (x, 0, z)},
            "antebraco": {"rot": (fore, 0, 0)}, "antebraco2": {"rot": (fore, 0, 0)}}


def legs(thigh, knee=0.0, foot=0.0, spread=0.0):
    return {"legsR": {"rot": (thigh, 0, -spread)}, "legsL": {"rot": (thigh, 0, spread)},
            "bone2": {"rot": (knee, 0, 0)}, "bone3": {"rot": (knee, 0, 0)},
            "pe2": {"rot": (foot, 0, 0)}, "pe3": {"rot": (foot, 0, 0)}}


def pose(*parts, **bones):
    out = {}
    for p in parts:
        for k, v in p.items():
            out.setdefault(k, {}).update(v)
    for k, v in bones.items():
        out.setdefault(k, {}).update(v)
    return out


NEUTRAL = {}

# Cross-legged: thighs flat and splayed outwards, shins folded sideways so they cross in front.
SIT = pose(arms(14, 16, 32),
           legsR={"rot": (88, 48, 0)}, legsL={"rot": (92, -48, 0)},
           bone2={"rot": (0, 0, 138)}, bone3={"rot": (0, 0, -138)},
           pe2={"rot": (0, 0, 0)}, pe3={"rot": (0, 0, 0)},
           body={"pos": (0, -20, 0)}, up={"rot": (-6, 0, 0)}, head={"rot": (-28, 0, 0)})
SIT_BREATH = pose(SIT, up={"rot": (-4, 0, 0), "pos": (0, -0.4, 0)}, head={"rot": (-30, 0, 0)})

CROUCH_LEAP = pose(legs(55, -100, 45), arms(-45, 10, 0),
                   body={"pos": (0, -7, 0)}, up={"rot": (-30, 0, 0)}, head={"rot": (15, 0, 0)})
AIR = pose(legs(50, -80, 20), arms(170, 10, 20),
           body={"pos": (0, 0, 0)}, up={"rot": (10, 0, 0)}, head={"rot": (10, 0, 0)})
SMASH = pose(legs(45, -85, 40), arms(60, 5, 10),
             body={"pos": (0, -6, 0)}, up={"rot": (-40, 0, 0)}, head={"rot": (-10, 0, 0)})

LASER_AIM = pose(legs(0, 0, 0), {"legsR": {"rot": (-12, 0, 0)}, "legsL": {"rot": (12, 0, 0)}},
                 armR={"rot": (90, 0, 0)}, antebraco={"rot": (0, 0, 0)}, mao={"rot": (0, 0, 0)},
                 armL={"rot": (-10, 0, 12)}, up={"rot": (0, -15, 0)}, head={"rot": (0, -10, 0)})

EMP_CHARGE = pose(legs(15, -30, 15), arms(55, -35, 70),
                  body={"pos": (0, -3, 0)}, up={"rot": (-20, 0, 0)}, head={"rot": (-20, 0, 0)})
EMP_RELEASE = pose(legs(0, 0, 0), arms(-10, 85, 0),
                   body={"pos": (0, 1, 0)}, up={"rot": (15, 0, 0)}, head={"rot": (20, 0, 0)})

DRONES_UP = pose(arms(0, 110, 0), up={"rot": (8, 0, 0)}, head={"rot": (20, 0, 0)})
DRONES_HIGH = pose(arms(-10, 150, 0), up={"rot": (8, 0, 0)}, head={"rot": (25, 0, 0)})

ORBITAL_UP = pose(armR={"rot": (175, 0, -5)}, antebraco={"rot": (0, 0, 0)}, armL={"rot": (0, 0, 15)},
                  up={"rot": (10, 0, 0)}, head={"rot": (30, 0, 0)})

KNEEL = pose(legs(10, -95, 10, 5), arms(5, 8, 10),
             body={"pos": (0, -13, 0)}, up={"rot": (-10, 0, 0)}, head={"rot": (-20, 0, 0)})


def walk_pose(r_thigh, l_thigh, r_knee, l_knee, arm, twist, bob):
    return pose(legsR={"rot": (r_thigh, 0, 0)}, legsL={"rot": (l_thigh, 0, 0)},
                bone2={"rot": (r_knee, 0, 0)}, bone3={"rot": (l_knee, 0, 0)},
                armR={"rot": (-arm, 0, 0)}, armL={"rot": (arm, 0, 0)},
                antebraco={"rot": (15, 0, 0)}, antebraco2={"rot": (15, 0, 0)},
                up={"rot": (0, twist, 0)}, body={"pos": (0, bob, 0)})


PUNCH_HIT = pose(legsR={"rot": (-10, 0, 0)}, legsL={"rot": (10, 0, 0)}, armR={"rot": (85, 0, 8)},
                 antebraco={"rot": (5, 0, 0)}, up={"rot": (-10, -25, 0)}, head={"rot": (0, 15, 0)},
                 body={"pos": (0, -1, 0)})
KNEEL_SLUMP = pose(KNEEL, arms(-4, 7, 6), up={"rot": (-24, 0, 0)}, head={"rot": (-40, 0, 6)})


ANIMATIONS = {
    "sentado": dict(length=2.0, loop="loop", poses=[(0.0, SIT), (1.0, SIT_BREATH), (2.0, SIT)]),
    "levantar": dict(length=2.0, loop="hold", poses=[
        (0.0, SIT),
        (0.45, pose(legs(120, -90, -30, 6), arms(35, 14, 25), body={"pos": (0, -17, 0)},
                    up={"rot": (-32, 0, 0)}, head={"rot": (-12, 0, 0)})),
        (1.1, pose(legs(55, -100, 45), arms(-10, 15, 20), body={"pos": (0, -7, 0)},
                   up={"rot": (-30, 0, 0)}, head={"rot": (-5, 0, 0)})),
        (1.6, pose(legs(10, -15, 5), arms(0, 8, 0), body={"pos": (0, -1, 0)},
                   up={"rot": (8, 0, 0)}, head={"rot": (15, 0, 0)})),
        (1.8, pose(head={"rot": (5, -12, 0)})),
        (2.0, NEUTRAL)]),
    "andar": dict(length=1.0, loop="loop", poses=[
        (0.0, walk_pose(25, -25, -5, -30, 18, 4, 0)),
        (0.25, walk_pose(0, 0, -10, -45, 0, 0, 1)),
        (0.5, walk_pose(-25, 25, -30, -5, -18, -4, 0)),
        (0.75, walk_pose(0, 0, -45, -10, 0, 0, 1)),
        (1.0, walk_pose(25, -25, -5, -30, 18, 4, 0))]),
    "soco": dict(length=0.8, loop="once", poses=[
        (0.0, NEUTRAL),
        (0.25, pose(legsR={"rot": (-10, 0, 0)}, legsL={"rot": (10, 0, 0)}, armR={"rot": (-35, 0, 0)},
                    antebraco={"rot": (95, 0, 0)}, up={"rot": (0, 20, 0)}, head={"rot": (0, -15, 0)})),
        (0.4, PUNCH_HIT),
        (0.55, pose(PUNCH_HIT, armR={"rot": (80, 0, 8)}, antebraco={"rot": (10, 0, 0)}, up={"rot": (-8, -22, 0)})),
        (0.8, NEUTRAL)]),
    "laser": dict(length=3.0, loop="once", poses=[
        (0.0, NEUTRAL), (0.5, LASER_AIM), (2.6, LASER_AIM), (3.0, NEUTRAL)]),
    "drones": dict(length=1.6, loop="once", poses=[
        (0.0, NEUTRAL), (0.4, DRONES_UP), (0.6, DRONES_HIGH), (1.1, DRONES_HIGH), (1.6, NEUTRAL)]),
    "salto": dict(length=0.9, loop="hold", poses=[
        (0.0, NEUTRAL), (0.4, CROUCH_LEAP),
        (0.55, pose(legs(-10, 0, 0), arms(-70, 15, 0), body={"pos": (0, 1, 0)},
                    up={"rot": (-5, 0, 0)}, head={"rot": (5, 0, 0)})),
        (0.9, AIR)]),
    "pouso": dict(length=0.8, loop="once", poses=[
        (0.0, AIR), (0.12, SMASH),
        (0.45, pose(SMASH, body={"pos": (0, -5, 0)}, up={"rot": (-35, 0, 0)})), (0.8, NEUTRAL)]),
    "emp": dict(length=1.4, loop="once", poses=[
        (0.0, NEUTRAL), (0.6, EMP_CHARGE), (0.75, EMP_RELEASE), (1.0, EMP_RELEASE), (1.4, NEUTRAL)]),
    "orbital": dict(length=2.0, loop="once", poses=[
        (0.0, NEUTRAL), (0.4, ORBITAL_UP), (1.6, ORBITAL_UP), (2.0, NEUTRAL)]),
    "morte": dict(length=2.5, loop="hold", poses=[
        (0.0, NEUTRAL),
        (0.35, pose(arms(-25, 25, 0), up={"rot": (22, 0, 0)}, head={"rot": (30, 0, 0)})),
        (0.6, pose(legs(-8, -10, 0), arms(-15, 30, 10), up={"rot": (14, 8, 0)}, head={"rot": (20, 12, 0)})),
        (1.0, pose(KNEEL, body={"pos": (0, -14, 0)})),
        (1.15, KNEEL),
        (1.7, KNEEL_SLUMP),
        (1.9, pose(KNEEL_SLUMP, head={"rot": (-34, 0, -4)}, up={"rot": (-21, 0, 0)})),
        (2.5, KNEEL_SLUMP)]),
}


def fmt(v):
    v = round(float(v), 4)
    return str(int(v)) if v == int(v) else str(v)


def main(src, dst):
    model = json.load(open(src, encoding="utf-8"))
    root = model["outliner"][0]
    root_group = next(g for g in model["groups"] if g["uuid"] == root["uuid"])
    root_group["name"] = "agent"
    model["name"] = "agent_b75"
    groups = {g["name"]: g for g in model["groups"]}

    model["animations"] = [a for a in model["animations"] if a["name"] not in ANIMATIONS]
    for name, spec in ANIMATIONS.items():
        bones = sorted({b for _, p in spec["poses"] for b in p})
        animators = {}
        for bone in bones:
            keyframes = []
            for channel, key in (("rotation", "rot"), ("position", "pos")):
                if not any(key in p.get(bone, {}) for _, p in spec["poses"]):
                    continue
                for t, p in spec["poses"]:
                    x, y, z = p.get(bone, {}).get(key, (0, 0, 0))
                    keyframes.append({
                        "channel": channel,
                        "data_points": [{"x": fmt(x), "y": fmt(y), "z": fmt(z)}],
                        "uuid": str(uuid.uuid4()), "time": t, "color": -1,
                        "interpolation": "catmullrom" if spec["loop"] == "loop" else "linear",
                    })
            animators[groups[bone]["uuid"]] = {"name": bone, "type": "bone", "keyframes": keyframes}
        model["animations"].append({
            "uuid": str(uuid.uuid4()), "name": name, "loop": spec["loop"], "override": False,
            "length": spec["length"], "snapping": 24, "selected": False, "anim_time_update": "",
            "blend_weight": "", "start_delay": "", "loop_delay": "", "animators": animators,
        })

    with open(dst, "w", encoding="utf-8") as f:
        json.dump(model, f, ensure_ascii=False)
    print(f"wrote {dst} with animations: {[a['name'] for a in model['animations']]}")


if __name__ == "__main__":
    main(sys.argv[1], sys.argv[2])
