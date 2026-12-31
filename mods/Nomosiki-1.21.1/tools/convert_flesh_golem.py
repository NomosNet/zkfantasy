#!/usr/bin/env python3
"""Convert Flesh_Golem_Pack.bbmodel into GeckoLib geometry, animations and textures.

Usage: python tools/convert_flesh_golem.py
"""
from __future__ import annotations

import json
import shutil
import sys
from pathlib import Path

TOOLS = Path(__file__).resolve().parent
sys.path.insert(0, str(TOOLS))

import convert_figura_bbmodel as figura

MOD_ROOT = TOOLS.parent
REPO_ROOT = MOD_ROOT.parents[1]
ASSETS = MOD_ROOT / "src/main/resources/assets/nomosiki"
PACK = REPO_ROOT / "Flesh_Golem_Pack"
SOURCE = PACK / "Flesh_Golem_Pack.bbmodel"

NAME = "flesh_golem"
# Pack clips -> GeckoLib names used by BossMonsterEntity.
ANIMATIONS = {
    "idle": ("idle", True),
    "walk": ("walk", True),
    "sprint": ("sprint", True),
    "attack": ("smash", False),
}
DEATH_LENGTH = 1.4


def convert_animations(model, names):
    source = {a["name"]: a for a in model["animations"]}
    result = {}
    for target, (track, loop) in ANIMATIONS.items():
        anim = source[track]
        bones = {}
        for uuid, animator in anim.get("animators", {}).items():
            if uuid not in names:
                continue
            channels = {}
            for key in animator.get("keyframes", []):
                channels.setdefault(key["channel"], []).append(key)
            for channel, keys in channels.items():
                bones.setdefault(names[uuid], {})[channel] = figura.convert_channel(
                    keys, anim["length"], anim["length"]
                )
        result[target] = {
            "loop": loop,
            "animation_length": figura.num(anim["length"]),
            "bones": bones,
        }
    result["death"] = death_clip(result["idle"])
    return {"format_version": "1.8.0", "animations": result}


def first_vector(channel):
    if channel is None:
        return [0, 0, 0]
    if isinstance(channel, list):
        return list(channel)
    first = channel.get("0.0") or next(iter(channel.values()))
    if isinstance(first, dict):
        return list(first["vector"])
    return list(first)


def keyed(frames):
    out = {}
    for time, vector, smooth in frames:
        entry = {"vector": [figura.num(v) for v in vector]}
        if smooth:
            entry["easing"] = "catmullrom"
        out[f"{float(figura.num(time))}"] = entry
    return out


def death_clip(idle):
    """Collapse from the idle stance; the pack has no death track."""
    idle_bones = idle["bones"]

    def pose(bone, channel):
        return first_vector(idle_bones.get(bone, {}).get(channel))

    bones = {
        "Pelvis": {
            "position": keyed([
                (0.0, pose("Pelvis", "position"), True),
                (0.45, [0, -10, 3], True),
                (DEATH_LENGTH, [0, -24, 8], True),
            ]),
            "rotation": keyed([
                (0.0, pose("Pelvis", "rotation"), True),
                (0.45, [18, 0, 6], True),
                (DEATH_LENGTH, [78, 8, 12], True),
            ]),
        },
        "Torso": {
            "rotation": keyed([
                (0.0, pose("Torso", "rotation"), True),
                (0.5, [22, 4, 0], True),
                (DEATH_LENGTH, [28, 10, -8], True),
            ]),
        },
        "Head": {
            "rotation": keyed([
                (0.0, pose("Head", "rotation"), True),
                (0.5, [-8, 6, 4], True),
                (DEATH_LENGTH, [-18, 18, 10], True),
            ]),
        },
        "HeadJaw": {
            "rotation": keyed([
                (0.0, pose("HeadJaw", "rotation"), True),
                (DEATH_LENGTH, [22, 0, 0], True),
            ]),
        },
        "LeftArm": {
            "rotation": keyed([
                (0.0, pose("LeftArm", "rotation"), True),
                (DEATH_LENGTH, [12, 8, -28], True),
            ]),
        },
        "RightArm": {
            "rotation": keyed([
                (0.0, pose("RightArm", "rotation"), True),
                (DEATH_LENGTH, [18, -10, 32], True),
            ]),
        },
        "LeftForearm": {
            "rotation": keyed([
                (0.0, pose("LeftForearm", "rotation"), True),
                (DEATH_LENGTH, [18, 0, -8], True),
            ]),
        },
        "RightForearm": {
            "rotation": keyed([
                (0.0, pose("RightForearm", "rotation"), True),
                (DEATH_LENGTH, [24, 0, 10], True),
            ]),
        },
        "LeftThigh": {
            "rotation": keyed([
                (0.0, pose("LeftThigh", "rotation"), True),
                (DEATH_LENGTH, [28, 0, -8], True),
            ]),
        },
        "RightThigh": {
            "rotation": keyed([
                (0.0, pose("RightThigh", "rotation"), True),
                (DEATH_LENGTH, [22, 0, 10], True),
            ]),
        },
        "LeftShin": {
            "rotation": keyed([
                (0.0, pose("LeftShin", "rotation"), True),
                (DEATH_LENGTH, [-36, 0, 0], True),
            ]),
        },
        "RightShin": {
            "rotation": keyed([
                (0.0, pose("RightShin", "rotation"), True),
                (DEATH_LENGTH, [-30, 0, 0], True),
            ]),
        },
    }
    return {
        "loop": "hold_on_last_frame",
        "animation_length": figura.num(DEATH_LENGTH),
        "bones": bones,
    }


def main():
    model = json.loads(SOURCE.read_text(encoding="utf-8"))
    textures = {t["name"].removesuffix(".png"): i for i, t in enumerate(model["textures"])}
    base = textures["flesh_golem"]
    geometry, names = figura.convert_geometry(model, NAME, base)
    desc = geometry["minecraft:geometry"][0]["description"]
    desc["visible_bounds_width"] = 10
    desc["visible_bounds_height"] = 8
    desc["visible_bounds_offset"] = [0, 2.5, 0]

    figura.write_json(ASSETS / "geo" / f"{NAME}.geo.json", geometry)
    figura.write_json(ASSETS / "animations" / f"{NAME}.animation.json", convert_animations(model, names))

    tex_dir = ASSETS / "textures/entity"
    tex_dir.mkdir(parents=True, exist_ok=True)
    shutil.copyfile(PACK / "Textures" / "flesh_golem.png", tex_dir / "flesh_golem.png")
    shutil.copyfile(PACK / "Textures" / "flesh_golem_e.png", tex_dir / "flesh_golem_e.png")

    bones = geometry["minecraft:geometry"][0]["bones"]
    cubes = [c for b in bones for c in b.get("cubes", [])]
    top = max(c["origin"][1] + c["size"][1] for c in cubes)
    bottom = min(c["origin"][1] for c in cubes)
    print(
        f"{NAME}: {len(bones)} bones, {len(cubes)} cubes, "
        f"Y {bottom}..{top} ({(top - bottom) / 16:.3f} blocks native)"
    )
    print(f"scale for 4 blocks: {64.0 / (top - bottom):.4f}")
    missing = [name for name in ("Heart", "Pelvis", "Torso", "Head") if name not in names.values()]
    if missing:
        raise SystemExit(f"missing bones: {missing}")
    anims = json.loads((ASSETS / "animations" / f"{NAME}.animation.json").read_text(encoding="utf-8"))
    print("animations:", ", ".join(anims["animations"]))


if __name__ == "__main__":
    main()
