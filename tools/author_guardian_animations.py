"""
Adds the Portal Guardian's new animations to its Blockbench model (replacing them if already there), so they can be
opened and tweaked in Blockbench like the hand-made ones (levantando, parado, ataque escudo, cansado):

  andar     - heavy walk, 1.2 s loop: knees bend on the swing, feet roll, the upper body twists against the legs,
              the head counters it; the shield arm stays in guard and bobs with the steps
  correndo  - the charge, 0.6 s loop: long strides, leaning over the shield pushed forward
  pancada   - shield slam, 1.7 s (34 ticks, the hit at 1.0 s = tick 20): heaves the shield overhead, smashes it down
              in a crouch, rises back to guard
  espinhos  - stone spikes, 1.5 s (30 ticks, the cast at 0.75 s = tick 15): lifts the shield and drives it into the
              ground, then back to guard

Rotations are Blockbench's (degrees; on a leg, + swings the foot forward; on a shin, - bends the knee back).

Usage:  python tools/author_guardian_animations.py blockbench/portal_guardian.bbmodel
then:   python tools/bbmodel_to_java.py blockbench/portal_guardian.bbmodel PortalGuardian portal_guardian
"""
import json
import math
import sys
import uuid

# The guard pose of the shield arm (end of "levantando", held by "parado")
ARM = (37.5, 0.0, 0.0)
FOREARM = (11.57, -49.7409, 57.7508)
HAND = (0.0, 0.0, 17.5)


def kf(channel, t, xyz, interp="catmullrom"):
    return {"channel": channel, "data_points": [{"x": round(xyz[0], 4), "y": round(xyz[1], 4), "z": round(xyz[2], 4)}],
            "uuid": str(uuid.uuid4()), "time": round(t, 4), "color": -1, "interpolation": interp}


def sampled(length, steps, fn):
    """Keyframes of fn(phase in radians) every length/steps seconds, closing the loop."""
    out = []
    for i in range(steps + 1):
        t = length * i / steps
        out.append((t, fn(2.0 * math.pi * i / steps)))
    return out


def gait(length, steps, stride, lift, bob, twist, lean):
    """A walking/running cycle: phase 0 = right leg (leg1) fully forward."""
    def leg(p):
        return stride * math.cos(p)

    def knee(p):
        swing = max(0.0, -math.sin(p))  # the leg travelling back to front
        return -6.0 - lift * swing ** 1.3

    def foot(p):
        return -0.7 * (leg(p) + knee(p))

    tracks = {
        "leg1": [("rotation", t, (leg(p), 0, 0)) for t, p in sampled(length, steps, lambda p: p)],
        "bone2": [("rotation", t, (knee(p), 0, 0)) for t, p in sampled(length, steps, lambda p: p)],
        "pe": [("rotation", t, (foot(p), 0, 0)) for t, p in sampled(length, steps, lambda p: p)],
        "leg3": [("rotation", t, (leg(p + math.pi), 0, 0)) for t, p in sampled(length, steps, lambda p: p)],
        "bone5": [("rotation", t, (knee(p + math.pi), 0, 0)) for t, p in sampled(length, steps, lambda p: p)],
        "pe3": [("rotation", t, (foot(p + math.pi), 0, 0)) for t, p in sampled(length, steps, lambda p: p)],
        # lowest when the legs are spread (both feet down), highest passing over the standing leg
        "body": [("position", t, (0, bob * (0.45 - abs(math.cos(p))), 0)) for t, p in sampled(length, steps, lambda p: p)],
        "up": [("rotation", t, (lean, -twist * math.cos(p), 1.5 * math.cos(p))) for t, p in sampled(length, steps, lambda p: p)],
        "cabeca": [("rotation", t, (-lean * 0.5, twist * 0.8 * math.cos(p), 0)) for t, p in sampled(length, steps, lambda p: p)],
        "arm1": [("rotation", t, (ARM[0] + 2.5 * math.sin(2 * p) + lean * 0.5, ARM[1], ARM[2])) for t, p in sampled(length, steps, lambda p: p)],
        "antebraco": [("rotation", 0.0, FOREARM), ("rotation", length, FOREARM)],
        "mao": [("rotation", 0.0, HAND), ("rotation", length, HAND)],
    }
    return tracks


def keyed(frames):
    """frames: {bone: [(channel, time, xyz), ...]}"""
    return frames


def slam():
    up_arm = (155.0, 0.0, -12.0)
    down_arm = (12.0, 0.0, 0.0)
    squat = {"leg1": (22, 0, 0), "bone2": (-45, 0, 0), "pe": (18, 0, 0), "leg3": (22, 0, 0), "bone5": (-45, 0, 0), "pe3": (18, 0, 0)}
    frames = {
        "arm1": [("rotation", 0.0, ARM), ("rotation", 0.85, up_arm), ("rotation", 1.0, down_arm), ("rotation", 1.3, down_arm), ("rotation", 1.7, ARM)],
        "antebraco": [("rotation", 0.0, FOREARM), ("rotation", 1.7, FOREARM)],
        "mao": [("rotation", 0.0, HAND), ("rotation", 1.7, HAND)],
        "up": [("rotation", 0.0, (0, 0, 0)), ("rotation", 0.85, (12, 0, 0)), ("rotation", 1.0, (-32, 0, 0)), ("rotation", 1.3, (-30, 0, 0)), ("rotation", 1.7, (0, 0, 0))],
        "cabeca": [("rotation", 0.0, (0, 0, 0)), ("rotation", 0.85, (10, 0, 0)), ("rotation", 1.0, (14, 0, 0)), ("rotation", 1.7, (0, 0, 0))],
        "body": [("position", 0.0, (0, 0, 0)), ("position", 0.85, (0, 1.0, 0)), ("position", 1.0, (0, -3.5, 0)), ("position", 1.3, (0, -3.0, 0)), ("position", 1.7, (0, 0, 0))],
    }
    for bone, angle in squat.items():
        frames[bone] = [("rotation", 0.0, (0, 0, 0)), ("rotation", 0.85, (0, 0, 0)), ("rotation", 1.0, angle), ("rotation", 1.3, angle), ("rotation", 1.7, (0, 0, 0))]
    return frames


def spikes():
    lift = (85.0, 0.0, -6.0)
    drive = (-4.0, 0.0, 0.0)
    crouch = {"leg1": (14, 0, 0), "bone2": (-28, 0, 0), "pe": (12, 0, 0), "leg3": (-6, 0, 0), "bone5": (-20, 0, 0), "pe3": (16, 0, 0)}
    frames = {
        "arm1": [("rotation", 0.0, ARM), ("rotation", 0.6, lift), ("rotation", 0.75, drive), ("rotation", 1.1, drive), ("rotation", 1.5, ARM)],
        "antebraco": [("rotation", 0.0, FOREARM), ("rotation", 1.5, FOREARM)],
        "mao": [("rotation", 0.0, HAND), ("rotation", 1.5, HAND)],
        "up": [("rotation", 0.0, (0, 0, 0)), ("rotation", 0.6, (6, 0, 0)), ("rotation", 0.75, (-22, 0, 0)), ("rotation", 1.1, (-20, 0, 0)), ("rotation", 1.5, (0, 0, 0))],
        "body": [("position", 0.0, (0, 0, 0)), ("position", 0.6, (0, 0.5, 0)), ("position", 0.75, (0, -2.0, 0)), ("position", 1.1, (0, -2.0, 0)), ("position", 1.5, (0, 0, 0))],
    }
    for bone, angle in crouch.items():
        frames[bone] = [("rotation", 0.0, (0, 0, 0)), ("rotation", 0.6, (0, 0, 0)), ("rotation", 0.75, angle), ("rotation", 1.1, angle), ("rotation", 1.5, (0, 0, 0))]
    return frames


def animation(model, name, length, loop, frames):
    groups = {g["name"]: g["uuid"] for g in model["groups"]}
    animators = {}
    for bone, keys in frames.items():
        animators[groups[bone]] = {"name": bone, "type": "bone",
                                   "keyframes": [kf(channel, t, xyz) for channel, t, xyz in keys]}
    return {"uuid": str(uuid.uuid4()), "name": name, "loop": loop, "override": False, "length": length, "snapping": 24,
            "selected": False, "anim_time_update": "", "blend_weight": "", "start_delay": "", "loop_delay": "",
            "animators": animators}


def main(path):
    model = json.load(open(path, encoding="utf-8"))
    new = [
        animation(model, "andar", 1.2, "loop", gait(1.2, 12, stride=24.0, lift=42.0, bob=1.6, twist=5.0, lean=0.0)),
        animation(model, "correndo", 0.6, "loop", gait(0.6, 8, stride=38.0, lift=65.0, bob=2.4, twist=7.0, lean=-16.0)),
        animation(model, "pancada", 1.7, "once", slam()),
        animation(model, "espinhos", 1.5, "once", spikes()),
    ]
    names = {a["name"] for a in new}
    model["animations"] = [a for a in model.get("animations", []) if a["name"] not in names] + new
    json.dump(model, open(path, "w", encoding="utf-8"), separators=(",", ":"))
    print("animations:", [a["name"] for a in model["animations"]])


if __name__ == "__main__":
    main(sys.argv[1])
