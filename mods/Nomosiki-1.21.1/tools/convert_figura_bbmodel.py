#!/usr/bin/env python3
"""Convert the Figura boss avatars (.bbmodel 4.x) into GeckoLib geometry, animations and textures.

Usage: python tools/convert_figura_bbmodel.py
"""
import base64
import json
from pathlib import Path

MOD_ROOT = Path(__file__).resolve().parents[1]
REPO_ROOT = MOD_ROOT.parents[1]
ASSETS = MOD_ROOT / "src/main/resources/assets/nomosiki"

SOURCES = {
    "soul_harvester": REPO_ROOT / "Soul_Harvester_[BOSS]" / "model.bbmodel",
    "fire_chaos": REPO_ROOT / "Fire_spirits_[BOSS]" / "model.bbmodel",
}

# GeckoLib name -> (Figura tracks played together, loop mode)
ANIMATIONS = {
    "idle": (("idle",), True),
    "walk": (("walk", "walk1"), True),
    "sprint": (("sprint", "sprint1"), True),
    "attack": (("attackR",), False),
    "death": (("pose1",), "hold_on_last_frame"),
}

FACE_AXES = {"east": 0, "west": 0, "up": 1, "down": 1, "north": 2, "south": 2}


def num(value):
    value = round(float(value), 4)
    if value == 0:
        return 0
    return int(value) if value.is_integer() else value


def vec(values):
    return [num(v) for v in values]


def pivot(p):
    return vec((-p[0], p[1], p[2]))


def rotation(r):
    return vec((-r[0], -r[1], r[2]))


def convert_cube(element, texture_index):
    if element.get("type", "cube") != "cube":
        raise ValueError(f"unsupported element type: {element.get('type')}")
    if element.get("box_uv"):
        raise ValueError("box UV is not supported")
    lo = [min(a, b) for a, b in zip(element["from"], element["to"])]
    hi = [max(a, b) for a, b in zip(element["from"], element["to"])]
    size = [b - a for a, b in zip(lo, hi)]
    inflate = element.get("inflate", 0)

    faces = {}
    for side, face in element["faces"].items():
        if face.get("texture") != texture_index:
            continue
        u1, v1, u2, v2 = face["uv"]
        if u1 == u2 or v1 == v2:
            continue
        # Drop the zero-area edges of flat planes.
        axis = FACE_AXES[side]
        if inflate == 0 and any(size[i] == 0 for i in range(3) if i != axis):
            continue
        if side in ("up", "down"):
            # Bedrock stores the top and bottom faces flipped on both axes.
            out = {"uv": vec((u2, v2)), "uv_size": vec((u1 - u2, v1 - v2))}
        else:
            out = {"uv": vec((u1, v1)), "uv_size": vec((u2 - u1, v2 - v1))}
        if face.get("rotation"):
            out["uv_rotation"] = face["rotation"]
        faces[side] = out
    if not faces:
        return None

    cube = {"origin": vec((-hi[0], lo[1], lo[2])), "size": vec(size)}
    if inflate:
        cube["inflate"] = num(inflate)
    rot = element.get("rotation") or [0, 0, 0]
    if any(rot):
        cube["pivot"] = pivot(element["origin"])
        cube["rotation"] = rotation(rot)
    cube["uv"] = faces
    return cube


def convert_geometry(model, name, texture_index):
    elements = {e["uuid"]: e for e in model["elements"]}
    bones = []
    names = {}

    def visit(group, parent):
        if group["name"] in names.values():
            raise ValueError(f"duplicate bone name: {group['name']}")
        names[group["uuid"]] = group["name"]
        bone = {"name": group["name"]}
        if parent:
            bone["parent"] = parent
        bone["pivot"] = pivot(group["origin"])
        rot = group.get("rotation") or [0, 0, 0]
        if any(rot):
            bone["rotation"] = rotation(rot)
        cubes = []
        for child in group.get("children", []):
            if isinstance(child, str) and child in elements:
                cube = convert_cube(elements[child], texture_index)
                if cube:
                    cubes.append(cube)
        if cubes:
            bone["cubes"] = cubes
        bones.append(bone)
        for child in group.get("children", []):
            if isinstance(child, dict):
                visit(child, group["name"])

    for node in model["outliner"]:
        if isinstance(node, dict):
            visit(node, None)

    texture = model["textures"][texture_index]
    geometry = {
        "format_version": "1.12.0",
        "minecraft:geometry": [{
            "description": {
                "identifier": f"geometry.{name}",
                "texture_width": texture.get("uv_width", model["resolution"]["width"]),
                "texture_height": texture.get("uv_height", model["resolution"]["height"]),
                "visible_bounds_width": 8,
                "visible_bounds_height": 8,
                "visible_bounds_offset": [0, 2.5, 0],
            },
            "bones": bones,
        }],
    }
    return geometry, names


def key_value(key):
    point = key["data_points"][0]
    return vec(point[axis] for axis in "xyz")


def convert_channel(keys, cycle, total):
    keys = sorted(keys, key=lambda k: k["time"])
    if len(keys) == 1:
        return key_value(keys[0])

    repeats = max(1, round(total / cycle)) if cycle > 0 else 1
    frames = []
    for i in range(repeats):
        offset = i * cycle
        for j, key in enumerate(keys):
            time = num(offset + key["time"])
            value = key_value(key)
            smooth = key.get("interpolation") == "catmullrom"
            if i and j == 0 and frames and frames[-1][0] == time:
                if frames[-1][1] == value:
                    continue
                time = num(time + 0.01)
            frames.append((time, value, smooth))

    out = {}
    for idx, (time, value, smooth) in enumerate(frames):
        # Blockbench smooths a segment when either end uses catmullrom; GeckoLib reads the end key.
        if smooth or (idx and frames[idx - 1][2]):
            out[f"{float(time)}"] = {"vector": value, "easing": "catmullrom"}
        else:
            out[f"{float(time)}"] = {"vector": value}
    return out


def convert_animations(model, names):
    source = {a["name"]: a for a in model["animations"]}
    result = {}
    for target, (tracks, loop) in ANIMATIONS.items():
        total = max(source[t]["length"] for t in tracks)
        bones = {}
        for track in tracks:
            anim = source[track]
            for uuid, animator in anim.get("animators", {}).items():
                if uuid not in names:
                    continue
                channels = {}
                for key in animator.get("keyframes", []):
                    channels.setdefault(key["channel"], []).append(key)
                for channel, keys in channels.items():
                    bones.setdefault(names[uuid], {})[channel] = convert_channel(keys, anim["length"], total)
        result[target] = {"loop": loop, "animation_length": num(total), "bones": bones}
    return {"format_version": "1.8.0", "animations": result}


def write_json(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, separators=(",", ":")) + "\n", encoding="utf-8", newline="\n")


def write_texture(path, texture):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_bytes(base64.b64decode(texture["source"].split(",", 1)[1]))


def main():
    for name, src in SOURCES.items():
        model = json.loads(src.read_text(encoding="utf-8"))
        textures = {t["name"].removesuffix(".png"): i for i, t in enumerate(model["textures"])}
        base = textures["boss"]
        geometry, names = convert_geometry(model, name, base)
        write_json(ASSETS / "geo" / f"{name}.geo.json", geometry)
        write_json(ASSETS / "animations" / f"{name}.animation.json", convert_animations(model, names))
        write_texture(ASSETS / "textures/entity" / f"{name}.png", model["textures"][base])
        write_texture(ASSETS / "textures/entity" / f"{name}_e.png", model["textures"][textures["boss_e"]])
        bones = geometry["minecraft:geometry"][0]["bones"]
        top = max(c["origin"][1] + c["size"][1] for b in bones for c in b.get("cubes", []))
        print(f"{name}: {len(bones)} bones, {sum(len(b.get('cubes', [])) for b in bones)} cubes, top {top}px")


if __name__ == "__main__":
    main()
