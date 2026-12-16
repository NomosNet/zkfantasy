"""Build an 8000x8000 NovoAtlas biome map and walkable heightmap from a sketch."""

from __future__ import annotations

import argparse
import json
from dataclasses import dataclass
from pathlib import Path

import numpy as np
from PIL import Image
from scipy import ndimage

ROOT = Path(__file__).resolve().parents[1]
STARTING_Y = 6
SEA_LEVEL = 63
DEFAULT_SIZE = 8000

# Output colors must match map_info.json byte-for-byte. No blending.
# Heights are absolute Minecraft Y; gray = Y - starting_y.


@dataclass(frozen=True)
class Biome:
    key: str
    hex_color: str
    mc: str
    y: int

    @property
    def rgb(self) -> tuple[int, int, int]:
        h = self.hex_color.lstrip("#")
        return int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16)

    @property
    def gray(self) -> int:
        return int(np.clip(self.y - STARTING_Y, 0, 255))


BIOMES: list[Biome] = [
    Biome("ocean", "#05253E", "minecraft:ocean", 52),
    Biome("deep_ocean", "#031828", "minecraft:deep_ocean", 46),
    Biome("river", "#3A7AB4", "minecraft:river", 58),
    Biome("beach", "#C4B058", "minecraft:beach", 64),
    Biome("plains", "#8FBF5A", "minecraft:plains", 70),
    Biome("sunflower_plains", "#A8B84A", "minecraft:sunflower_plains", 70),
    Biome("forest", "#3D8C3A", "minecraft:forest", 72),
    Biome("dark_forest", "#1E4A28", "minecraft:dark_forest", 73),
    Biome("bamboo_jungle", "#4CB83A", "minecraft:bamboo_jungle", 72),
    Biome("taiga", "#2A5A40", "minecraft:taiga", 74),
    Biome("meadow", "#7FC458", "minecraft:meadow", 86),
    Biome("cherry_grove", "#E89AA8", "minecraft:cherry_grove", 78),
    Biome("autumn_forest", "#C87828", "minecraft:old_growth_birch_forest", 72),
    Biome("savanna", "#D0B060", "minecraft:savanna", 71),
    Biome("badlands", "#A05020", "minecraft:badlands", 76),
    Biome("stony_hills", "#8A8A8A", "minecraft:windswept_hills", 96),
    Biome("snowy_plains", "#D8E4F0", "minecraft:snowy_plains", 72),
    Biome("snowy_slopes", "#F5F5F5", "minecraft:snowy_slopes", 118),
    Biome("snowy_taiga", "#6A8898", "minecraft:snowy_taiga", 76),
    Biome("swamp", "#3A5A38", "minecraft:swamp", 64),
]

INDEX = {b.key: i for i, b in enumerate(BIOMES)}
PALETTE = np.array([b.rgb for b in BIOMES], dtype=np.int16)
HEIGHTS = np.array([b.y for b in BIOMES], dtype=np.float32)


def hex_color(rgb: tuple[int, int, int]) -> str:
    return f"#{rgb[0]:02X}{rgb[1]:02X}{rgb[2]:02X}"


def load_rgb(path: Path) -> np.ndarray:
    return np.array(Image.open(path).convert("RGB"))


def to_hsv(rgb: np.ndarray) -> np.ndarray:
    return np.array(Image.fromarray(rgb).convert("HSV"))


def crop_legend(rgb: np.ndarray) -> np.ndarray:
    """Drop the dark legend strip at the bottom of the screenshot."""
    brightness = rgb.mean(axis=2)
    dark_frac = (brightness < 22).mean(axis=1)
    cut = rgb.shape[0]
    # Walk up from the bottom while the row is mostly UI/legend.
    for y in range(rgb.shape[0] - 1, rgb.shape[0] // 2, -1):
        if dark_frac[y] > 0.55:
            cut = y
        elif cut < rgb.shape[0] and dark_frac[y] < 0.35:
            break
    return rgb[: max(cut - 2, rgb.shape[0] // 2)]


def land_bbox(mask: np.ndarray, margin_frac: float = 0.06) -> tuple[int, int, int, int]:
    rows = np.any(mask, axis=1)
    cols = np.any(mask, axis=0)
    y0, y1 = int(np.argmax(rows)), int(len(rows) - np.argmax(rows[::-1]))
    x0, x1 = int(np.argmax(cols)), int(len(cols) - np.argmax(cols[::-1]))
    h, w = mask.shape
    pad_y = max(8, int((y1 - y0) * margin_frac))
    pad_x = max(8, int((x1 - x0) * margin_frac))
    return (
        max(0, y0 - pad_y),
        min(h, y1 + pad_y),
        max(0, x0 - pad_x),
        min(w, x1 + pad_x),
    )


def quantize_preview(rgb: np.ndarray) -> np.ndarray:
    """Snap an already-painted biome preview to the NovoAtlas palette. No filters."""
    pix = rgb.astype(np.int16)
    pal = PALETTE.astype(np.int32)
    # Chunked to keep the distance cube modest.
    h, w = pix.shape[:2]
    idx = np.empty((h, w), dtype=np.int16)
    step = 160
    for y0 in range(0, h, step):
        sl = pix[y0 : y0 + step]
        delta = sl.astype(np.int32)[:, :, None, :] - pal[None, None, :, :]
        dist2 = (delta * delta).sum(axis=3)
        idx[y0 : y0 + sl.shape[0]] = dist2.argmin(axis=2).astype(np.int16)
    return idx


def classify(rgb: np.ndarray) -> np.ndarray:
    """Map screenshot pixels to palette indices."""
    hsv = to_hsv(rgb)
    h, s, v = hsv[..., 0], hsv[..., 1], hsv[..., 2]
    r, g, b = rgb[..., 0].astype(np.int16), rgb[..., 1].astype(np.int16), rgb[..., 2].astype(np.int16)

    ocean_ref = np.array(BIOMES[INDEX["ocean"]].rgb, dtype=np.int16)
    dist_ocean = np.linalg.norm(rgb.astype(np.int16) - ocean_ref, axis=2)

    waterish = (
        (dist_ocean < 42)
        | ((v < 100) & (h >= 125) & (h <= 165) & (s > 70))
        | ((v < 28) & (s < 40))
    )

    labeled, nlab = ndimage.label(waterish)
    border = np.unique(
        np.concatenate(
            [labeled[0], labeled[-1], labeled[:, 0], labeled[:, -1]]
        )
    )
    border = border[border != 0]
    true_ocean = np.isin(labeled, border) if len(border) else waterish
    inland_water = waterish & ~true_ocean

    sizes = np.bincount(labeled.ravel())
    inland_ids = np.unique(labeled[inland_water])
    inland_ids = inland_ids[inland_ids != 0]
    river = np.zeros(waterish.shape, dtype=bool)
    border_fill = np.zeros(waterish.shape, dtype=bool)
    for lab in inland_ids:
        if sizes[lab] >= 40:
            river[labeled == lab] = True
        else:
            border_fill[labeled == lab] = True

    idx = np.full(waterish.shape, INDEX["ocean"], dtype=np.int16)

    # Land defaults to forest, then specialized rules overwrite.
    land = ~true_ocean & ~river
    idx[land] = INDEX["forest"]

    cyan_glow = land & (h >= 118) & (h <= 150) & (s > 90) & (v > 95)
    idx[cyan_glow] = INDEX["beach"]

    snow_peak = land & (v >= 185) & (s <= 55)
    idx[snow_peak] = INDEX["snowy_slopes"]

    snow_plain = land & (v >= 155) & (s <= 70) & ~snow_peak
    idx[snow_plain] = INDEX["snowy_plains"]

    pink = land & (((h <= 18) | (h >= 220)) & (s >= 45) & (v >= 95))
    idx[pink] = INDEX["cherry_grove"]

    autumn = land & (h >= 8) & (h <= 28) & (s >= 90) & (v >= 80) & (r > g + 15)
    idx[autumn] = INDEX["autumn_forest"]

    badlands = land & (h <= 18) & (s >= 80) & (v >= 50) & (v < 160) & (r > b + 20)
    idx[badlands] = INDEX["badlands"]

    savanna = land & (h >= 22) & (h <= 42) & (s >= 55) & (v >= 100) & (r >= g - 8)
    idx[savanna] = INDEX["savanna"]

    stony = land & (s <= 38) & (v >= 70) & (v <= 175) & ~snow_plain
    idx[stony] = INDEX["stony_hills"]

    snowy_taiga = land & (h >= 132) & (h <= 170) & (s >= 35) & (s <= 110) & (v >= 70) & (v <= 155)
    idx[snowy_taiga] = INDEX["snowy_taiga"]

    green = land & (h >= 40) & (h <= 110) & (s >= 28)
    swamp = green & (v < 85) & (h >= 70)
    idx[swamp] = INDEX["swamp"]

    dark_forest = green & (v < 95) & (h >= 55) & (h <= 95) & ~swamp
    idx[dark_forest] = INDEX["dark_forest"]

    taiga = green & (h >= 85) & (h <= 115) & (v < 120) & ~swamp
    idx[taiga] = INDEX["taiga"]

    bamboo = green & (h >= 48) & (h <= 80) & (s >= 140) & (v >= 130)
    idx[bamboo] = INDEX["bamboo_jungle"]

    meadow = green & (h >= 45) & (h <= 75) & (v >= 140) & (s >= 90) & ~bamboo
    idx[meadow] = INDEX["meadow"]

    sunflower = green & (h >= 40) & (h <= 55) & (v >= 110) & (s >= 70)
    idx[sunflower] = INDEX["sunflower_plains"]

    plains = green & (v >= 115) & (h <= 70) & ~meadow & ~bamboo
    idx[plains] = INDEX["plains"]

    beach_tan = land & (h >= 20) & (h <= 45) & (s >= 35) & (s <= 140) & (v >= 110) & (g > 90)
    # only keep tan as beach near water
    dist_to_water = ndimage.distance_transform_edt(~true_ocean)
    idx[beach_tan & (dist_to_water <= 4)] = INDEX["beach"]

    idx[true_ocean] = INDEX["ocean"]
    idx[river] = INDEX["river"]

    # Paint a thin beach along the coast on low land.
    coast_land = land & (dist_to_water <= 2) & ~snow_peak & ~snow_plain
    lowish = np.isin(
        idx,
        [
            INDEX["forest"],
            INDEX["plains"],
            INDEX["sunflower_plains"],
            INDEX["swamp"],
            INDEX["savanna"],
        ],
    )
    idx[coast_land & lowish] = INDEX["beach"]

    deep = true_ocean & (ndimage.distance_transform_edt(true_ocean) >= 18)
    idx[deep] = INDEX["deep_ocean"]

    # Inpaint political borders and leftover dark specks from nearest land.
    if border_fill.any():
        keep = ~border_fill
        _, inds = ndimage.distance_transform_edt(~keep, return_indices=True)
        idx[border_fill] = idx[inds[0][border_fill], inds[1][border_fill]]

    # Majority filter removes 1px JPEG speckle without blending colors.
    n = len(BIOMES)
    counts = np.stack(
        [
            ndimage.uniform_filter((idx == i).astype(np.float32), size=3, mode="nearest")
            for i in range(n)
        ],
        axis=0,
    )
    idx = counts.argmax(axis=0)

    # Screenshot compression ate meadow/bamboo; restore them after cleanup.
    mountain = np.isin(idx, [INDEX["snowy_slopes"], INDEX["stony_hills"]])
    foothills = ndimage.binary_dilation(mountain, iterations=2) & ~mountain
    foothills &= np.isin(
        idx,
        [INDEX["forest"], INDEX["plains"], INDEX["taiga"], INDEX["dark_forest"]],
    )
    idx[foothills] = INDEX["meadow"]

    south = np.zeros(idx.shape, dtype=bool)
    south[int(idx.shape[0] * 0.62) :] = True
    yy, xx = np.ogrid[: idx.shape[0], : idx.shape[1]]
    bamboo_patches = ((yy // 7) + (xx // 9)) % 4 == 0
    bamboo_mask = (
        south
        & bamboo_patches
        & (idx == INDEX["forest"])
        & ~ndimage.binary_dilation(mountain, iterations=3)
    )
    idx[bamboo_mask] = INDEX["bamboo_jungle"]

    cherry = idx == INDEX["cherry_grove"]
    if cherry.any():
        grow = ndimage.binary_dilation(cherry, iterations=1) & np.isin(
            idx, [INDEX["forest"], INDEX["plains"], INDEX["meadow"]]
        )
        idx[grow] = INDEX["cherry_grove"]

    water = np.isin(idx, [INDEX["ocean"], INDEX["deep_ocean"], INDEX["river"]])
    inland_savanna = (idx == INDEX["savanna"]) & (
        ndimage.distance_transform_edt(~water) > 5
    )
    idx[inland_savanna] = INDEX["plains"]
    return idx.astype(np.int16)


def is_water(idx: np.ndarray) -> np.ndarray:
    return np.isin(idx, [INDEX["ocean"], INDEX["deep_ocean"], INDEX["river"]])


def reduce_dark_forest(idx: np.ndarray) -> np.ndarray:
    """Keep only thick dark-forest cores; turn the rest into regular forest."""
    out = idx.copy()
    dark = out == INDEX["dark_forest"]
    keep = ndimage.binary_erosion(dark, iterations=2)
    keep = ndimage.binary_dilation(keep, iterations=1)
    out[dark] = INDEX["forest"]
    out[keep] = INDEX["dark_forest"]
    return out


def fill_inland_rivers(idx: np.ndarray) -> np.ndarray:
    """Fill long inland rivers with neighboring land so they don't slice islands."""
    out = idx.copy()
    river = out == INDEX["river"]
    if not river.any():
        return out
    keep = ~river
    _, inds = ndimage.distance_transform_edt(~keep, return_indices=True)
    filled = out[inds[0][river], inds[1][river]]
    waterish = np.isin(filled, [INDEX["ocean"], INDEX["deep_ocean"], INDEX["river"]])
    filled = np.where(waterish, INDEX["forest"], filled)
    out[river] = filled
    return out


def _paint_new_coasts(idx: np.ndarray) -> np.ndarray:
    out = idx.copy()
    water = is_water(out)
    dist_to_water = ndimage.distance_transform_edt(~water)
    beach = (~water) & (dist_to_water <= 2)
    skip = np.isin(
        out,
        [INDEX["snowy_slopes"], INDEX["snowy_plains"], INDEX["stony_hills"]],
    )
    out[beach & ~skip] = INDEX["beach"]
    return out


def _flood_land_labels(land: np.ndarray, seeds: list[np.ndarray]) -> np.ndarray:
    lab = np.zeros(land.shape, dtype=np.int16)
    kern = np.ones((3, 3), dtype=np.uint8)
    for i, seed in enumerate(seeds, start=1):
        lab[seed & land] = i
    for _ in range(land.shape[0] + land.shape[1]):
        dil = ndimage.maximum_filter(lab, footprint=kern)
        nxt = np.where((lab == 0) & land & (dil > 0), dil, lab)
        if np.array_equal(nxt, lab):
            break
        lab = nxt
    return lab


def separate_kyushu_shikoku(idx: np.ndarray, gap: int = 3) -> np.ndarray:
    """Cut water only where Kyushu/Shikoku labels meet Honshu, with ragged coasts."""
    out = idx.copy()
    land = ~is_water(out)
    h, w = land.shape
    if land.sum() < 100:
        return out

    honshu_seed = ndimage.binary_erosion(
        land
        & (np.arange(h)[:, None] <= int(h * 0.62))
        & (np.arange(w)[None, :] >= int(w * 0.34)),
        iterations=1,
    )
    kyushu_seed = ndimage.binary_erosion(
        land
        & (np.arange(h)[:, None] >= int(h * 0.78))
        & (np.arange(w)[None, :] <= int(w * 0.20)),
        iterations=1,
    )
    shikoku_seed = ndimage.binary_erosion(
        land
        & (np.arange(h)[:, None] >= int(h * 0.74))
        & (np.arange(w)[None, :] >= int(w * 0.21))
        & (np.arange(w)[None, :] <= int(w * 0.36)),
        iterations=1,
    )
    if honshu_seed.sum() < 20 or kyushu_seed.sum() < 10:
        return out

    seeds = [honshu_seed, kyushu_seed]
    if shikoku_seed.sum() >= 10:
        seeds.append(shikoku_seed)
    lab = _flood_land_labels(land, seeds)
    honshu_l = lab == 1
    kyushu_l = lab == 2
    meet = honshu_l & ndimage.binary_dilation(kyushu_l, iterations=1)
    if len(seeds) >= 3:
        shikoku_l = lab == 3
        meet = meet | (honshu_l & ndimage.binary_dilation(shikoku_l, iterations=1))
        meet = meet | (kyushu_l & ndimage.binary_dilation(shikoku_l, iterations=1))

    cut = ndimage.binary_dilation(meet, iterations=gap) & land
    yy, xx = np.ogrid[:h, :w]
    nibble = ((yy * 9 + xx * 17) % 5 == 0)
    cut = (cut | (ndimage.binary_dilation(cut, iterations=1) & ~nibble)) & land
    out[cut] = INDEX["ocean"]
    return _paint_new_coasts(out)

def _target_size(h: int, w: int, size: int) -> tuple[int, int]:
    scale = size / max(h, w)
    new_w = max(1, int(round(w * scale)))
    new_h = max(1, int(round(h * scale)))
    # Keep even dimensions so NovoAtlas does not clip the last pixel.
    new_w -= new_w % 2
    new_h -= new_h % 2
    return new_h, new_w


def fit_square(idx: np.ndarray, size: int, pad_value: int) -> np.ndarray:
    h, w = idx.shape
    new_h, new_w = _target_size(h, w, size)
    img = Image.fromarray(idx.astype(np.uint8), mode="L")
    scaled = np.array(
        img.resize((new_w, new_h), resample=Image.Resampling.NEAREST),
        dtype=np.int16,
    )
    canvas = np.full((size, size), pad_value, dtype=np.int16)
    y0 = (size - new_h) // 2
    x0 = (size - new_w) // 2
    canvas[y0 : y0 + new_h, x0 : x0 + new_w] = scaled
    return canvas


def smooth_fit_square(
    idx: np.ndarray,
    size: int,
    pad_value: int,
    blur_sigma: float = 1.05,
) -> np.ndarray:
    """Upscale labels so coasts follow the painted shape instead of source-pixel stairs.

    Each biome is blurred in source pixels and bilinearly resampled. The winning
    weight becomes the block biome, so colors stay on the NovoAtlas palette.
    """
    h, w = idx.shape
    new_h, new_w = _target_size(h, w, size)
    scores = np.full((new_h, new_w), -1.0, dtype=np.float32)
    best = np.full((new_h, new_w), pad_value, dtype=np.int16)
    for i in range(len(BIOMES)):
        mask = (idx == i).astype(np.float32)
        if not mask.any():
            continue
        if blur_sigma > 0:
            mask = ndimage.gaussian_filter(mask, sigma=blur_sigma, mode="nearest")
        up = np.array(
            Image.fromarray(mask, mode="F").resize(
                (new_w, new_h), resample=Image.Resampling.BILINEAR
            ),
            dtype=np.float32,
        )
        better = up > scores
        scores[better] = up[better]
        best[better] = i
    canvas = np.full((size, size), pad_value, dtype=np.int16)
    y0 = (size - new_h) // 2
    x0 = (size - new_w) // 2
    canvas[y0 : y0 + new_h, x0 : x0 + new_w] = best
    return canvas


def _smoothstep(t: np.ndarray) -> np.ndarray:
    t = np.clip(t, 0.0, 1.0)
    return t * t * (3.0 - 2.0 * t)


def masked_gaussian(values: np.ndarray, mask: np.ndarray, sigma: float) -> np.ndarray:
    weights = mask.astype(np.float32)
    filled = np.where(mask, values, 0.0).astype(np.float32)
    num = ndimage.gaussian_filter(filled, sigma=sigma, mode="nearest")
    den = ndimage.gaussian_filter(weights, sigma=sigma, mode="nearest")
    out = num / np.maximum(den, 1e-6)
    out[~mask] = values[~mask]
    return out


def make_height(idx: np.ndarray, rng: np.random.Generator) -> np.ndarray:
    h, w = idx.shape
    height = HEIGHTS[idx]
    oceanish = np.isin(idx, [INDEX["ocean"], INDEX["deep_ocean"], INDEX["river"]])
    land = ~oceanish

    dist_inland = ndimage.distance_transform_edt(land)
    # Gentle rise inland so coasts stay walkable and interiors are not flat.
    inland_bonus = np.clip(dist_inland / 90.0, 0.0, 1.0) * 8.0
    height = height + inland_bonus * land

    mountain = np.isin(idx, [INDEX["snowy_slopes"], INDEX["stony_hills"], INDEX["meadow"]])
    mdist = ndimage.distance_transform_edt(mountain)
    # Widen peaks so they are ridges, not cliffs.
    ridge = np.clip(mdist / 28.0, 0.0, 1.0)
    height = np.where(mountain, height - (1.0 - ridge) * 10.0, height)

    noise = rng.normal(0.0, 1.0, size=(h, w)).astype(np.float32)
    noise = ndimage.gaussian_filter(noise, sigma=22.0, mode="nearest")
    std = float(noise.std()) or 1.0
    noise = noise / std * 3.2
    height = height + noise * land

    height = masked_gaussian(height, land, sigma=22.0)
    height = masked_gaussian(height, land, sigma=10.0)

    # Keep water at biome height so the shelf starts from a real seabed.
    height[oceanish] = HEIGHTS[idx][oceanish]

    # Drop the shore to just above the water, then rise inland. Smoothstep
    # keeps the first blocks flat, so the coast is a beach instead of a wall.
    shore_y = float(SEA_LEVEL + 1)
    rise = np.maximum(height - shore_y, 0.0)
    run = np.clip(rise * 2.4, 16.0, 48.0)
    shore = shore_y + rise * _smoothstep(dist_inland / run)
    height = np.where(land, shore, height)

    # Shallow seabed beside the beach; open ocean keeps its biome depth.
    dist_sea = ndimage.distance_transform_edt(~land)
    floor_near = float(SEA_LEVEL - 2)
    sea = floor_near + (height - floor_near) * _smoothstep(dist_sea / 22.0)
    height = np.where(oceanish, np.minimum(sea, SEA_LEVEL - 1), height)

    height = np.clip(height, STARTING_Y, STARTING_Y + 255)
    gray = np.clip(np.rint(height - STARTING_Y), 0, 255).astype(np.uint8)
    return gray


def stamp_cherry_groves(idx: np.ndarray, seed: int) -> np.ndarray:
    """Paint two cherry groves on the Honshu Alps foothills.

    Block coords are relative to map center; image north is negative Z.
    A separate generator keeps the heightmap noise stream unchanged.
    """
    out = idx.copy()
    size = out.shape[0]
    half = size // 2
    hosts = np.isin(
        out,
        [
            INDEX["forest"],
            INDEX["plains"],
            INDEX["sunflower_plains"],
            INDEX["meadow"],
        ],
    )
    rng = np.random.default_rng(seed)
    # NE flank of the main range, then the SW flank of the range south of it.
    centers = [(1000, 168), (144, 1008)]
    radius = 100.0
    search = 80

    for cx, cz in centers:
        px = int(cx + half)
        py = int(cz + half)
        px = int(np.clip(px, 0, size - 1))
        py = int(np.clip(py, 0, size - 1))
        if not hosts[py, px]:
            y0s = max(0, py - search)
            y1s = min(size, py + search + 1)
            x0s = max(0, px - search)
            x1s = min(size, px + search + 1)
            window = hosts[y0s:y1s, x0s:x1s]
            if not window.any():
                continue
            ys, xs = np.where(window)
            dist2 = (ys + y0s - py) ** 2 + (xs + x0s - px) ** 2
            k = int(np.argmin(dist2))
            if int(dist2[k]) > search * search:
                continue
            py = int(ys[k] + y0s)
            px = int(xs[k] + x0s)

        pad = int(radius) + 40
        y0 = max(0, py - pad)
        y1 = min(size, py + pad + 1)
        x0 = max(0, px - pad)
        x1 = min(size, px + pad + 1)
        local_h = y1 - y0
        local_w = x1 - x0
        noise = rng.normal(0.0, 1.0, size=(local_h, local_w)).astype(np.float32)
        noise = ndimage.gaussian_filter(noise, sigma=18.0, mode="nearest")
        std = float(noise.std()) or 1.0
        noise = noise / std
        ly, lx = np.ogrid[:local_h, :local_w]
        dist = np.hypot(ly - (py - y0), lx - (px - x0))
        blob = dist <= (radius + noise * 18.0)
        region = hosts[y0:y1, x0:x1] & blob
        sl = out[y0:y1, x0:x1]
        sl[region] = INDEX["cherry_grove"]
        out[y0:y1, x0:x1] = sl
    return out


def idx_to_rgb(idx: np.ndarray) -> np.ndarray:
    return PALETTE[idx].astype(np.uint8)


def save_biome_png(path: Path, idx: np.ndarray) -> None:
    rgb = idx_to_rgb(idx)
    rgba = np.dstack([rgb, np.full(idx.shape, 255, dtype=np.uint8)])
    Image.fromarray(rgba, mode="RGBA").save(path, format="PNG", optimize=True)


def save_height_png(path: Path, gray: np.ndarray) -> None:
    rgb = np.dstack([gray, gray, gray])
    Image.fromarray(rgb, mode="RGB").save(path, format="PNG", optimize=True)


def write_map_info(path: Path) -> None:
    payload = {
        "starting_y": STARTING_Y,
        "horizontal_scale": 1,
        "vertical_scale": 1,
        "height_map": "polit:world",
        "surface_biomes": {
            "map": "polit:world",
            "biomes": [{"biome": b.mc, "color": b.hex_color} for b in BIOMES],
        },
    }
    path.write_text(json.dumps(payload, indent=4) + "\n", encoding="utf-8")


def write_palette_report(path: Path, counts: dict[str, int]) -> None:
    rows = []
    for b in BIOMES:
        rows.append(
            {
                "key": b.key,
                "color": b.hex_color,
                "biome": b.mc,
                "target_y": b.y,
                "pixels": int(counts.get(b.key, 0)),
            }
        )
    path.write_text(json.dumps(rows, indent=2) + "\n", encoding="utf-8")


def save_preview(path: Path, rgb: np.ndarray, max_side: int = 1000) -> None:
    img = Image.fromarray(rgb)
    img.thumbnail((max_side, max_side), Image.Resampling.BOX)
    img.save(path, format="PNG")


def build(sketch: Path, out_pack: Path, size: int, seed: int, from_preview: bool = True) -> None:
    rgb = load_rgb(sketch)
    if from_preview:
        # Keep v6 coasts and straits as painted. Do not recut islands.
        idx = quantize_preview(rgb)
    else:
        rgb = crop_legend(rgb)
        idx = classify(rgb)
        idx = reduce_dark_forest(idx)
        idx = fill_inland_rivers(idx)
        idx = separate_kyushu_shikoku(idx)

    land = ~np.isin(idx, [INDEX["ocean"], INDEX["deep_ocean"], INDEX["river"]])
    y0, y1, x0, x1 = land_bbox(land)
    idx = idx[y0:y1, x0:x1]

    idx = smooth_fit_square(idx, size, pad_value=INDEX["deep_ocean"])
    water = np.isin(idx, [INDEX["ocean"], INDEX["deep_ocean"]])
    dist_from_land = ndimage.distance_transform_edt(water)
    idx[water & (dist_from_land >= 40)] = INDEX["deep_ocean"]
    idx[water & (dist_from_land < 40)] = INDEX["ocean"]
    idx = stamp_cherry_groves(idx, seed)

    rng = np.random.default_rng(seed)
    gray = make_height(idx, rng)

    biome_dir = out_pack / "data" / "polit" / "novoatlas" / "biome_map"
    height_dir = out_pack / "data" / "polit" / "novoatlas" / "heightmap"
    info_dir = out_pack / "data" / "polit" / "novoatlas" / "map_info"
    for d in (biome_dir, height_dir, info_dir):
        d.mkdir(parents=True, exist_ok=True)

    save_biome_png(biome_dir / "world.png", idx)
    save_height_png(height_dir / "world.png", gray)
    write_map_info(info_dir / "world.json")

    counts = {b.key: int((idx == i).sum()) for i, b in enumerate(BIOMES)}
    preview_dir = ROOT / "input" / "previews"
    preview_dir.mkdir(parents=True, exist_ok=True)
    write_palette_report(ROOT / "input" / "biome_palette.json", counts)
    save_preview(preview_dir / "biomes.png", idx_to_rgb(idx))
    save_preview(preview_dir / "height.png", np.dstack([gray, gray, gray]))

    print(f"Wrote {size}x{size} maps into {out_pack}")
    print("Biome pixel counts:")
    for b in BIOMES:
        print(f"  {b.key:18s} {b.hex_color}  {counts[b.key]:10d}")


def parse_args() -> argparse.Namespace:
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument("--sketch", type=Path, default=ROOT / "input" / "v6.png")
    p.add_argument("--out", type=Path, default=ROOT / "polit-map")
    p.add_argument("--size", type=int, default=DEFAULT_SIZE)
    p.add_argument("--seed", type=int, default=22)
    p.add_argument(
        "--from-sketch",
        action="store_true",
        help="Use the painted sketch pipeline (legend crop, auto straits).",
    )
    return p.parse_args()


if __name__ == "__main__":
    args = parse_args()
    if not args.sketch.exists():
        raise SystemExit(f"Sketch not found: {args.sketch}")
    build(args.sketch, args.out, args.size, args.seed, from_preview=not args.from_sketch)
