"""
Adds the Agent B-75 combat animations to a copy of the Blockbench model.

Usage: python tools/author_agent_animations.py F:/Mod/assets/AgentB75Entity.bbmodel blockbench/agent_b75.bbmodel

Poses are written in Blockbench space (degrees / pixels). Every bone used by any pose of an
animation gets a keyframe at every pose time, so the result stays editable in Blockbench.
The user's own animations are kept untouched: "parado" (idle, played under every other one while
standing), "sentado" (sitting, "Sentado" in the source) and "cansado" (tired). Both of those are whole
poses, played alone; "levantar" (standing up) and "sentar" (sitting down) go between the user's sitting
pose and the standing stance of "parado", so they are whole poses too.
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

# The user's animations, kept as they are (source name -> name in the mod)
USER = {"parado": "parado", "Sentado": "sentado", "cansado": "cansado"}

# The user's sitting pose ("Sentado" at 0 s) and the standing stance ("parado" at 0 s), as whole poses
SIT = pose(body={"rot": (0, 7.5, 0), "pos": (0, -20, 0)},
           legsR={"rot": (90, 0, 0)}, legsL={"rot": (148.3217, -13.2722, -7.053)},
           bone3={"rot": (-95, 0, 0)}, pe3={"rot": (-44.8349, 2.1973, 4.6577)},
           armR={"rot": (9.851, 1.728, -9.8511)}, armL={"rot": (20.5647, -15.7752, 6.3989)},
           antebraco={"rot": (7.5, -22.5, 0)}, antebraco2={"rot": (100.4756, 48.9582, 49.785)},
           mao2={"rot": (0, 0, -22.5)}, head={"rot": (-5, 0, 0)})
STANCE = pose(legsR={"rot": (0, 10, 0), "pos": (-1, 0, 0)}, legsL={"rot": (0, -15, 0), "pos": (1, 0, 0)},
              armR={"rot": (0, 10, 0)}, armL={"rot": (0, -12.5, 0)})

# Getting up, step by step: leaning on the knee, the feet planted, a crouch, rising, a look around
SIT_LEAN = pose(SIT, up={"rot": (-18, 0, 0)}, head={"rot": (-15, 0, 0)},
                armL={"rot": (40, -10, 5)}, antebraco2={"rot": (60, 20, 20)})
PLANT = pose(body={"rot": (0, 4, 0), "pos": (0, -15, 0)},
             legsR={"rot": (85, 5, 0)}, bone2={"rot": (-110, 0, 0)}, pe2={"rot": (25, 0, 0)},
             legsL={"rot": (80, -8, 0)}, bone3={"rot": (-110, 0, 0)}, pe3={"rot": (28, 0, 0)},
             up={"rot": (-35, 0, 0)}, head={"rot": (5, 0, 0)},
             armR={"rot": (-20, 0, -15)}, antebraco={"rot": (30, 0, 0)},
             armL={"rot": (-20, 0, 15)}, antebraco2={"rot": (30, 0, 0)})
CROUCH = pose(body={"pos": (0, -7, 0)},
              legsR={"rot": (50, 8, 0), "pos": (-1, 0, 0)}, bone2={"rot": (-90, 0, 0)}, pe2={"rot": (40, 0, 0)},
              legsL={"rot": (50, -12, 0), "pos": (1, 0, 0)}, bone3={"rot": (-90, 0, 0)}, pe3={"rot": (40, 0, 0)},
              up={"rot": (-28, 0, 0)}, head={"rot": (10, 0, 0)},
              armR={"rot": (-10, 0, -10)}, antebraco={"rot": (25, 0, 0)},
              armL={"rot": (-10, 0, 10)}, antebraco2={"rot": (25, 0, 0)})
RISE = pose(STANCE, body={"pos": (0, -1, 0)},
            legsR={"rot": (10, 10, 0), "pos": (-1, 0, 0)}, bone2={"rot": (-15, 0, 0)}, pe2={"rot": (5, 0, 0)},
            legsL={"rot": (10, -15, 0), "pos": (1, 0, 0)}, bone3={"rot": (-15, 0, 0)}, pe3={"rot": (5, 0, 0)},
            up={"rot": (6, 0, 0)}, head={"rot": (14, 0, 0)},
            armR={"rot": (5, 10, -8)}, armL={"rot": (5, -12.5, 8)})
SETTLE = pose(STANCE, up={"rot": (-3, 0, 0)}, head={"rot": (-6, -12, 0)})
LOOK_DOWN = pose(STANCE, up={"rot": (-8, 0, 0)}, head={"rot": (-15, 0, 0)})

CROUCH_LEAP = pose(legs(58, -105, 48), arms(-50, 12, 0),
                   body={"pos": (0, -8, 0)}, up={"rot": (-34, 0, 0)}, head={"rot": (18, 0, 0)})
AIR = pose(legs(50, -80, 20), arms(170, 10, 20),
           body={"pos": (0, 0, 0)}, up={"rot": (10, 0, 0)}, head={"rot": (10, 0, 0)})
SMASH = pose(legs(48, -90, 42), arms(62, 8, 10),
             body={"pos": (0, -7, 0)}, up={"rot": (-44, 0, 0)}, head={"rot": (-8, 0, 0)})

# The laser: the right arm straight at the target, the left hand bracing it, a kick on every pulse
LASER_AIM = pose(legs(0, 0, 0), {"legsR": {"rot": (-14, 0, 0)}, "legsL": {"rot": (14, 0, 0)}},
                 armR={"rot": (90, 0, 0)}, antebraco={"rot": (0, 0, 0)}, mao={"rot": (0, 0, 0)},
                 armL={"rot": (62, 0, -26)}, antebraco2={"rot": (28, 0, 0)},
                 up={"rot": (0, -15, 0)}, head={"rot": (0, -10, 0)}, body={"pos": (0, -1, 0)})
LASER_KICK = pose(LASER_AIM, armR={"rot": (96, 0, 2)}, up={"rot": (3, -13, 0)}, body={"pos": (0, -0.5, 0)})

EMP_CHARGE = pose(legs(22, -42, 20), arms(58, -38, 75),
                  body={"pos": (0, -4.5, 0)}, up={"rot": (-24, 0, 0)}, head={"rot": (-22, 0, 0)})
EMP_SHAKE = pose(EMP_CHARGE, up={"rot": (-22, 3, 2)}, head={"rot": (-20, -3, 0)})
EMP_RELEASE = pose(legs(0, 0, 0), arms(-12, 88, 0),
                   body={"pos": (0, 1, 0)}, up={"rot": (16, 0, 0)}, head={"rot": (22, 0, 0)})

DRONES_UP = pose(arms(0, 110, 0), up={"rot": (8, 0, 0)}, head={"rot": (20, 0, 0)}, body={"pos": (0, 0.5, 0)})
DRONES_HIGH = pose(arms(-10, 152, 0), up={"rot": (10, 0, 0)}, head={"rot": (26, 0, 0)}, body={"pos": (0, 1, 0)})

# The orbital strike: the right arm called to the sky, the left pointing down at the marks
ORBITAL_UP = pose(armR={"rot": (175, 0, -5)}, antebraco={"rot": (0, 0, 0)},
                  armL={"rot": (55, 0, 20)}, antebraco2={"rot": (10, 0, 0)},
                  up={"rot": (10, 0, 0)}, head={"rot": (30, 0, 0)})
ORBITAL_DOWN = pose(ORBITAL_UP, head={"rot": (-12, 0, 0)}, up={"rot": (-4, 0, 0)}, armL={"rot": (70, 0, 16)})

KNEEL = pose(legs(10, -95, 10, 5), arms(5, 8, 10),
             body={"pos": (0, -13, 0)}, up={"rot": (-10, 0, 0)}, head={"rot": (-20, 0, 0)})


def walk_pose(r_thigh, l_thigh, r_knee, l_knee, arm, twist, bob):
    return pose(legsR={"rot": (r_thigh, 0, 0)}, legsL={"rot": (l_thigh, 0, 0)},
                bone2={"rot": (r_knee, 0, 0)}, bone3={"rot": (l_knee, 0, 0)},
                armR={"rot": (-arm, 0, 0)}, armL={"rot": (arm, 0, 0)},
                antebraco={"rot": (15, 0, 0)}, antebraco2={"rot": (15, 0, 0)},
                up={"rot": (3, twist, 0)}, body={"pos": (0, bob, 0)})


# The punch: a long wind-up (the hit lands at 0.6 s), then the whole body behind it
PUNCH_WIND = pose(legsR={"rot": (-8, 0, 0)}, legsL={"rot": (14, 0, 0)}, armR={"rot": (-50, 0, 10)},
                  antebraco={"rot": (105, 0, 0)}, armL={"rot": (25, 0, -10)}, antebraco2={"rot": (40, 0, 0)},
                  up={"rot": (4, 32, 0)}, head={"rot": (0, -22, 0)}, body={"pos": (0, -1.5, 0)})
PUNCH_HIT = pose(legsR={"rot": (-20, 0, 0)}, legsL={"rot": (16, 0, 0)}, armR={"rot": (88, 0, 6)},
                 antebraco={"rot": (4, 0, 0)}, mao={"rot": (-10, 0, 0)}, armL={"rot": (-20, 0, -12)},
                 antebraco2={"rot": (60, 0, 0)}, up={"rot": (-12, -30, 0)}, head={"rot": (0, 18, 0)},
                 body={"pos": (0, -2, 0)})
KNEEL_SLUMP = pose(KNEEL, arms(-4, 7, 6), up={"rot": (-24, 0, 0)}, head={"rot": (-40, 0, 6)})


ANIMATIONS = {
    "levantar": dict(length=2.0, loop="hold", interp="catmullrom", poses=[
        (0.0, SIT), (0.35, SIT_LEAN), (0.8, PLANT), (1.25, CROUCH), (1.65, RISE), (1.85, SETTLE), (2.0, STANCE)]),
    "sentar": dict(length=2.0, loop="hold", interp="catmullrom", poses=[
        (0.0, STANCE), (0.3, LOOK_DOWN), (0.75, CROUCH), (1.2, PLANT), (1.6, SIT_LEAN), (2.0, SIT)]),
    "andar": dict(length=1.0, loop="loop", poses=[
        (0.0, walk_pose(25, -25, -5, -30, 20, 5, 0)),
        (0.25, walk_pose(0, 0, -10, -45, 0, 0, 1.2)),
        (0.5, walk_pose(-25, 25, -30, -5, -20, -5, 0)),
        (0.75, walk_pose(0, 0, -45, -10, 0, 0, 1.2)),
        (1.0, walk_pose(25, -25, -5, -30, 20, 5, 0))]),
    "soco": dict(length=1.0, loop="once", poses=[
        (0.0, NEUTRAL),
        (0.3, PUNCH_WIND),
        (0.5, pose(PUNCH_WIND, armR={"rot": (-58, 0, 12)}, up={"rot": (6, 36, 0)})),
        (0.6, PUNCH_HIT),
        (0.72, pose(PUNCH_HIT, armR={"rot": (80, 0, 8)}, antebraco={"rot": (12, 0, 0)}, up={"rot": (-9, -26, 0)})),
        (1.0, NEUTRAL)]),
    "laser": dict(length=3.0, loop="once", poses=[
        (0.0, NEUTRAL), (0.5, LASER_AIM), (0.7, LASER_KICK), (0.9, LASER_AIM), (1.4, LASER_KICK), (1.6, LASER_AIM),
        (2.1, LASER_KICK), (2.3, LASER_AIM), (2.6, LASER_AIM), (3.0, NEUTRAL)]),
    "drones": dict(length=1.6, loop="once", poses=[
        (0.0, NEUTRAL), (0.4, DRONES_UP), (0.6, DRONES_HIGH), (1.1, DRONES_HIGH), (1.6, NEUTRAL)]),
    "salto": dict(length=0.9, loop="hold", poses=[
        (0.0, NEUTRAL), (0.45, CROUCH_LEAP),
        (0.58, pose(legs(-10, 0, 0), arms(-70, 15, 0), body={"pos": (0, 1, 0)},
                    up={"rot": (-5, 0, 0)}, head={"rot": (5, 0, 0)})),
        (0.9, AIR)]),
    "pouso": dict(length=0.8, loop="once", poses=[
        (0.0, AIR), (0.12, SMASH),
        (0.45, pose(SMASH, body={"pos": (0, -6, 0)}, up={"rot": (-38, 0, 0)})), (0.8, NEUTRAL)]),
    "emp": dict(length=1.4, loop="once", poses=[
        (0.0, NEUTRAL), (0.4, EMP_CHARGE), (0.5, EMP_SHAKE), (0.6, EMP_CHARGE), (0.75, EMP_RELEASE),
        (1.0, EMP_RELEASE), (1.4, NEUTRAL)]),
    "orbital": dict(length=2.0, loop="once", poses=[
        (0.0, NEUTRAL), (0.4, ORBITAL_UP), (1.2, ORBITAL_UP), (1.6, ORBITAL_DOWN), (2.0, NEUTRAL)]),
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

    kept = []
    for anim in model["animations"]:
        if anim["name"] in USER:
            anim["name"] = USER[anim["name"]]
            kept.append(anim)
    model["animations"] = kept
    for name, spec in ANIMATIONS.items():
        bones = sorted({b for _, p in spec["poses"] for b in p})
        interp = spec.get("interp", "catmullrom" if spec["loop"] == "loop" else "linear")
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
                        "interpolation": interp,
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
