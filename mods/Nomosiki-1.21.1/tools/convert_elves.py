"""Run from the mod with python tools/convert_elves.py."""
import json
import shutil
from pathlib import Path

from PIL import Image

import convert_figura_bbmodel as bb

ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / "src/main/resources/assets/nomosiki"
SOURCE = ROOT.parents[1] / "idea/concepts/elves"


def emissive_atlas(name, model):
    """Build a separate UV map from the material labels in the Blockbench geometry."""
    resolution = model["resolution"]
    atlas = Image.new("RGBA", (resolution["width"], resolution["height"]))
    palette = {"gold": "#ffbf39", "light": "#fffac0"} if name == "ancient_ent" else {
        "gold": "#ffe383", "light": "#f8baff", "spark": "#b591ff"
    }
    for cube in model["elements"]:
        material = cube["name"].split("_")[0]
        if material not in palette:
            continue
        for face in cube["faces"].values():
            u, v, s, t = face["uv"]
            atlas.paste(palette[material], (min(u, s), min(v, t), max(u, s), max(v, t)))
    assert atlas.getbbox()
    atlas.save(ASSETS / f"textures/entity/{name}_e.png")


def convert(name, path, *, emissive=True):
    model = json.loads(path.read_text(encoding="utf-8"))
    geometry, names = bb.convert_geometry(model, name, 0)
    bones = geometry["minecraft:geometry"][0]["bones"]
    assert sum(len(b.get("cubes", [])) for b in bones) == len(model["elements"])
    animations = {}
    for clip in model["animations"]:
        tracks = {}
        for uid, animator in clip["animators"].items():
            channels = {}
            for key in animator["keyframes"]:
                channels.setdefault(key["channel"], []).append(key)
            tracks[names[uid]] = {
                channel: bb.convert_channel(keys, clip["length"], clip["length"])
                for channel, keys in channels.items()
            }
        animations[clip["name"]] = {
            "loop": clip["loop"] == "loop", "animation_length": clip["length"], "bones": tracks
        }
    bb.write_json(ASSETS / f"geo/{name}.geo.json", geometry)
    bb.write_json(ASSETS / f"animations/{name}.animation.json",
                  {"format_version": "1.8.0", "animations": animations})
    bb.write_texture(ASSETS / f"textures/entity/{name}.png", model["textures"][0])
    if emissive and name not in ("great_hunt", "riding_stag"):
        emissive_atlas(name, model)
    print(name, len(bones), len(animations))


if __name__ == "__main__":
    convert("ancient_ent", SOURCE / "Ancient_Ent/Ancient_Ent_Clean.bbmodel")
    convert("lunar_chimera", SOURCE / "lunar-chimera/Lunar_Chimera.bbmodel")
    convert("riding_stag", SOURCE / "riding-stag/Cavalry/Riding_Stag_Cavalry.bbmodel")
    convert("great_hunt", SOURCE / "great-hunt/Great_Hunt.bbmodel")
    shutil.copyfile(SOURCE / "great-hunt/great_hunt_emissive.png",
                    ASSETS / "textures/entity/great_hunt_e.png")
