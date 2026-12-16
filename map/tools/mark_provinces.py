"""Pick province-marker sites on the NovoAtlas Japan map and draw them.

Nomos-city places a province on the marker block. The default district radius
is 96 (config defaultRadius). Workers and ships are counted inside that radius.
Markers are admin-only. This script spaces centers at least 400 blocks apart so
the default disks do not overlap, and keeps each marker on flat dry ground.
"""

from __future__ import annotations

import json
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw, ImageFont
from scipy import ndimage
from scipy.signal import fftconvolve

ROOT = Path(__file__).resolve().parents[1]
BIOME_PNG = ROOT / "polit-map" / "data" / "polit" / "novoatlas" / "biome_map" / "world.png"
HEIGHT_PNG = ROOT / "polit-map" / "data" / "polit" / "novoatlas" / "heightmap" / "world.png"
OUT_DIR = ROOT / "province-sites"

SIZE = 8000
CENTER = SIZE // 2
STARTING_Y = 6
DS = 4  # scoring grid: 1 cell = 4 blocks
RADIUS = 96  # CityConfig.defaultRadius
SPACING = 400  # > 2 * RADIUS, so default districts stay apart
MIN_ISLAND = 18_000
MIN_SCORE = 1.55

BIOMES = [
    ("ocean", (5, 37, 62), "океан"),
    ("deep_ocean", (3, 24, 40), "глубокий океан"),
    ("river", (58, 122, 180), "река"),
    ("beach", (196, 176, 88), "пляж"),
    ("plains", (143, 191, 90), "равнины"),
    ("sunflower_plains", (168, 184, 74), "подсолнухи"),
    ("forest", (61, 140, 58), "лес"),
    ("dark_forest", (30, 74, 40), "тёмный лес"),
    ("bamboo_jungle", (76, 184, 58), "бамбук"),
    ("taiga", (42, 90, 64), "тайга"),
    ("meadow", (127, 196, 88), "луг"),
    ("cherry_grove", (232, 154, 168), "сакура"),
    ("autumn_forest", (200, 120, 40), "осенний лес"),
    ("savanna", (208, 176, 96), "саванна"),
    ("badlands", (160, 80, 32), "бесплодные земли"),
    ("stony_hills", (138, 138, 138), "холмы"),
    ("snowy_plains", (216, 228, 240), "снежные равнины"),
    ("snowy_slopes", (245, 245, 245), "снежные склоны"),
    ("snowy_taiga", (106, 136, 152), "снежная тайга"),
    ("swamp", (58, 90, 56), "болото"),
]
NAME = {i: name for i, (name, _, _) in enumerate(BIOMES)}
RU = {i: ru for i, (_, _, ru) in enumerate(BIOMES)}
OPEN = {NAME_I for NAME_I in (
    next(i for i, (n, _, _) in enumerate(BIOMES) if n == "plains"),
    next(i for i, (n, _, _) in enumerate(BIOMES) if n == "sunflower_plains"),
    next(i for i, (n, _, _) in enumerate(BIOMES) if n == "meadow"),
    next(i for i, (n, _, _) in enumerate(BIOMES) if n == "cherry_grove"),
)}
FOREST = {
    next(i for i, (n, _, _) in enumerate(BIOMES) if n == key)
    for key in ("forest", "dark_forest", "bamboo_jungle", "taiga", "cherry_grove", "autumn_forest")
}
HILLS = {
    next(i for i, (n, _, _) in enumerate(BIOMES) if n == key)
    for key in ("stony_hills", "snowy_slopes")
}
WATER = {
    next(i for i, (n, _, _) in enumerate(BIOMES) if n == key)
    for key in ("ocean", "deep_ocean", "river")
}
SWAMP = next(i for i, (n, _, _) in enumerate(BIOMES) if n == "swamp")
PLAINS_I = next(i for i, (n, _, _) in enumerate(BIOMES) if n == "plains")
SUNFLOWER_I = next(i for i, (n, _, _) in enumerate(BIOMES) if n == "sunflower_plains")
MEADOW_I = next(i for i, (n, _, _) in enumerate(BIOMES) if n == "meadow")
CHERRY_I = next(i for i, (n, _, _) in enumerate(BIOMES) if n == "cherry_grove")


def load_index(path: Path) -> np.ndarray:
    rgb = np.asarray(Image.open(path).convert("RGB"))
    keys = (
        rgb[:, :, 0].astype(np.uint32) * 65536
        + rgb[:, :, 1].astype(np.uint32) * 256
        + rgb[:, :, 2].astype(np.uint32)
    )
    idx = np.full(keys.shape, -1, np.int16)
    for i, (_, color, _) in enumerate(BIOMES):
        packed = color[0] * 65536 + color[1] * 256 + color[2]
        idx[keys == packed] = i
    missing = int((idx < 0).sum())
    if missing:
        raise SystemExit(f"{missing} biome pixels did not match the palette")
    return idx


def disk_mean(mask: np.ndarray, radius_px: int) -> np.ndarray:
    r = int(radius_px)
    yy, xx = np.ogrid[-r : r + 1, -r : r + 1]
    kernel = ((yy * yy + xx * xx) <= r * r).astype(np.float32)
    acc = fftconvolve(mask.astype(np.float32), kernel, mode="same")
    return acc / float(kernel.sum())


def pick_sites(score: np.ndarray, spacing_px: int) -> list[tuple[int, int, float]]:
    work = score.copy()
    sites: list[tuple[int, int, float]] = []
    r = int(spacing_px)
    while True:
        flat = int(np.argmax(work))
        best = float(work.flat[flat])
        if best < MIN_SCORE:
            break
        cy, cx = np.unravel_index(flat, work.shape)
        sites.append((int(cy), int(cx), best))
        y0 = max(0, cy - r)
        y1 = min(work.shape[0], cy + r + 1)
        x0 = max(0, cx - r)
        x1 = min(work.shape[1], cx + r + 1)
        yy, xx = np.ogrid[y0:y1, x0:x1]
        wipe = (yy - cy) ** 2 + (xx - cx) ** 2 <= r * r
        region = work[y0:y1, x0:x1]
        region[wipe] = -1.0
        work[y0:y1, x0:x1] = region
    return sites


def refine(idx: np.ndarray, surface: np.ndarray, py: int, px: int) -> tuple[int, int]:
    """Snap a coarse cell to a flat open pixel. py/px are full-resolution."""
    reach = 56
    y0 = max(1, py - reach)
    y1 = min(SIZE - 1, py + reach + 1)
    x0 = max(1, px - reach)
    x1 = min(SIZE - 1, px + reach + 1)
    window_i = idx[y0:y1, x0:x1]
    window_y = surface[y0:y1, x0:x1]
    rank = np.zeros(window_i.shape, np.float32)
    rank[window_i == PLAINS_I] = 5.0
    rank[window_i == SUNFLOWER_I] = 4.8
    rank[window_i == MEADOW_I] = 4.2
    rank[window_i == CHERRY_I] = 3.6
    ok = (rank > 0) & (window_y >= 66) & (window_y <= 94)
    if not ok.any():
        return py, px
    # Local slope: reject pixels whose neighbors jump more than a few blocks.
    slope = np.maximum(
        np.abs(window_y[1:-1, 1:-1] - window_y[:-2, 1:-1]),
        np.abs(window_y[1:-1, 1:-1] - window_y[1:-1, :-2]),
    )
    core = ok[1:-1, 1:-1] & (slope <= 3)
    if not core.any():
        core = ok[1:-1, 1:-1]
    ys, xs = np.nonzero(core)
    dist2 = (ys + 1 + y0 - py) ** 2 + (xs + 1 + x0 - px) ** 2
    quality = rank[1:-1, 1:-1][ys, xs] - dist2 / 900.0 - slope[ys, xs] * 0.35
    k = int(np.argmax(quality))
    return int(ys[k] + 1 + y0), int(xs[k] + 1 + x0)


def island_labels(idx: np.ndarray) -> tuple[np.ndarray, dict[int, str]]:
    """Label land at 2-block resolution so real straits stay open.

    Hokkaido shares a component with Honshu: the neck between them is land.
    Hokkaido is split later by latitude, north of that neck.
    """
    sub = idx[::2, ::2]
    land = ~np.isin(sub, list(WATER))
    labels, n = ndimage.label(land)
    area = np.bincount(labels.ravel(), minlength=n + 1) * 4
    names = {i: "остров" for i in range(1, n + 1)}
    names[0] = ""
    big = [i for i in range(1, n + 1) if area[i] >= 80_000]
    if not big:
        return labels, names

    def centroid(i: int) -> tuple[float, float]:
        ys, xs = np.nonzero(labels == i)
        return float(xs.mean() * 2 - CENTER), float(ys.mean() * 2 - CENTER)

    main = max(big, key=lambda i: area[i])
    names[main] = "Хонсю"
    others = [i for i in big if i != main]
    if others:
        kyushu = min(others, key=lambda i: centroid(i)[0])
        names[kyushu] = "Кюсю"
        for i in others:
            if i != kyushu:
                names[i] = "Сикоку"
    return labels, names


def region_name(island: str, x: int, z: int) -> str:
    """Hokkaido is the north end of the main landmass, above the narrow neck."""
    if island == "Кюсю":
        return "Кюсю"
    if island == "Сикоку":
        return "Сикоку"
    if island != "Хонсю":
        return "остров"
    if z < -1500:
        return "Хоккайдо"
    if z < 50:
        return "Тохоку"
    if x <= -1700:
        return "Тюгоку"
    if x <= -300:
        return "Кансай"
    if z > 1050 and -100 < x < 800:
        return "Канто"
    if x >= 500 and z >= 600:
        return "Канто"
    if x >= 1200:
        return "Тохоку"
    return "Тюбу"


def font(size: int, bold: bool = False) -> ImageFont.FreeTypeFont:
    path = r"C:\Windows\Fonts\segoeuib.ttf" if bold else r"C:\Windows\Fonts\segoeui.ttf"
    return ImageFont.truetype(path, size)


def text_on_map(draw: ImageDraw.ImageDraw, xy: tuple[int, int], value: str, fill: tuple, size: int, bold: bool = False) -> None:
    f = font(size, bold)
    x, y = xy
    for dx, dy in ((-1, 0), (1, 0), (0, -1), (0, 1)):
        draw.text((x + dx, y + dy), value, font=f, fill=(20, 16, 12))
    draw.text((x, y), value, font=f, fill=fill)


def main() -> None:
    idx = load_index(BIOME_PNG)
    gray = np.asarray(Image.open(HEIGHT_PNG).convert("L"))
    surface = gray.astype(np.int16) + STARTING_Y

    idx_ds = idx[::DS, ::DS]
    y_ds = surface[::DS, ::DS].astype(np.float32)
    land = ~np.isin(idx_ds, list(WATER))
    water_dist_blocks = ndimage.distance_transform_edt(land) * DS

    r96 = RADIUS // DS
    r160 = 160 // DS
    land_frac = disk_mean(land, r96)
    open_frac = disk_mean(np.isin(idx_ds, list(OPEN)), r96)
    forest_frac = disk_mean(np.isin(idx_ds, list(FOREST)), r96)
    swamp_frac = disk_mean(idx_ds == SWAMP, r96)
    hill_frac = disk_mean(np.isin(idx_ds, list(HILLS)), r160)

    mean = ndimage.uniform_filter(y_ds, size=7)
    mean2 = ndimage.uniform_filter(y_ds * y_ds, size=7)
    flat_std = np.sqrt(np.clip(mean2 - mean * mean, 0, None))
    flat = np.clip(1.0 - (flat_std - 1.2) / 5.5, 0.0, 1.0)

    # Peak just inland: a port town, not a beach block and not a deep mountain valley only.
    inland = np.clip((water_dist_blocks - 28.0) / 24.0, 0.0, 1.0)
    coast = np.exp(-0.5 * ((water_dist_blocks - 100.0) / 80.0) ** 2)

    center_open = np.isin(idx_ds, list(OPEN))
    center_ok = center_open & (y_ds >= 66) & (y_ds <= 94) & (water_dist_blocks >= 32)

    score = (
        1.35 * flat
        + 1.15 * np.clip(open_frac / 0.40, 0, 1)
        + 0.65 * np.clip(forest_frac / 0.16, 0, 1)
        + 0.40 * np.clip(hill_frac / 0.06, 0, 1)
        + 0.50 * coast
        + 0.35 * np.clip((land_frac - 0.50) / 0.35, 0, 1)
        - 0.85 * np.clip(swamp_frac / 0.22, 0, 1)
    )
    score = score * inland
    score[~center_ok] = 0
    score[land_frac < 0.58] = 0
    score[flat < 0.28] = 0
    labels_ds, _ = ndimage.label(land)
    area_blocks = np.bincount(labels_ds.ravel()) * (DS * DS)
    too_small = area_blocks[labels_ds] < MIN_ISLAND
    score[too_small] = 0
    score = ndimage.gaussian_filter(score, sigma=2.2)
    score[~center_ok] = 0
    score[too_small] = 0

    coarse = pick_sites(score, SPACING // DS)
    labels2, island_of = island_labels(idx)
    sites = []
    for cy, cx, raw in coarse:
        py, px = refine(idx, surface, cy * DS + DS // 2, cx * DS + DS // 2)
        biome = int(idx[py, px])
        sy = int(surface[py, px])
        comp = int(labels2[min(py // 2, labels2.shape[0] - 1), min(px // 2, labels2.shape[1] - 1)])
        island = island_of.get(comp, "остров")
        wx = int(px - CENTER)
        wz = int(py - CENTER)
        dist_w = float(water_dist_blocks[cy, cx])
        sites.append(
            {
                "n": 0,
                "x": wx,
                "z": wz,
                "surface_y": sy,
                "block_y": sy + 1,
                "biome": NAME.get(biome, "?"),
                "biome_ru": RU.get(biome, "?"),
                "island": island,
                "region": region_name(island, wx, wz),
                "score": round(raw, 2),
                "land_frac": round(float(land_frac[cy, cx]), 2),
                "water_blocks": round(dist_w),
                "coastal": dist_w <= 170,
                "best": False,
                "tp": f"/tp @s {wx} {sy + 1} {wz}",
            }
        )

    # Number from north to south so the list follows the map.
    sites.sort(key=lambda s: (s["z"], s["x"]))
    best_score: dict[str, float] = {}
    for site in sites:
        best_score[site["region"]] = max(best_score.get(site["region"], 0.0), site["score"])
    for i, site in enumerate(sites, start=1):
        site["n"] = i
        site["best"] = site["score"] == best_score[site["region"]]

    OUT_DIR.mkdir(parents=True, exist_ok=True)
    (OUT_DIR / "sites.json").write_text(json.dumps(sites, ensure_ascii=False, indent=2), encoding="utf-8")
    draw_map(idx, sites)
    print(f"sites: {len(sites)}")
    for site in sites:
        coast = "берег" if site["coastal"] else "суша"
        print(
            f"{site['n']:02d}  {site['region']:<10} {site['x']:5d} {site['z']:5d}  "
            f"Y{site['block_y']:<3d} {site['biome_ru']:<16} {coast}  {site['tp']}"
        )


def draw_map(idx: np.ndarray, sites: list[dict]) -> None:
    land = ~np.isin(idx, list(WATER))
    ys, xs = np.nonzero(land)
    pad = 180
    y0 = max(0, int(ys.min()) - pad)
    y1 = min(SIZE, int(ys.max()) + pad)
    x0 = max(0, int(xs.min()) - pad)
    x1 = min(SIZE, int(xs.max()) + pad)
    crop = idx[y0:y1, x0:x1]
    rgb = np.zeros(crop.shape + (3,), np.uint8)
    for i, (_, color, _) in enumerate(BIOMES):
        rgb[crop == i] = color

    long_edge = 1680
    scale = long_edge / max(crop.shape)
    map_w = int(round(crop.shape[1] * scale))
    map_h = int(round(crop.shape[0] * scale))
    base = Image.fromarray(rgb, "RGB").resize((map_w, map_h), Image.Resampling.NEAREST)

    margin = 24
    columns = 2
    rows = (len(sites) + columns - 1) // columns
    legend_h = 210 + rows * 26
    sheet_w = map_w + margin * 2
    sheet_h = map_h + margin * 2 + legend_h
    sheet = Image.new("RGB", (sheet_w, sheet_h), (10, 20, 32))
    sheet.paste(base, (margin, margin))

    def to_px(x: int, z: int) -> tuple[float, float]:
        return (x + CENTER - x0) * scale, (z + CENTER - y0) * scale

    overlay = Image.new("RGBA", (map_w, map_h), (0, 0, 0, 0))
    draw_o = ImageDraw.Draw(overlay)
    radius_px = RADIUS * scale
    for site in sites:
        cx, cy = to_px(site["x"], site["z"])
        width = 4 if site["best"] else 2
        draw_o.ellipse(
            (cx - radius_px, cy - radius_px, cx + radius_px, cy + radius_px),
            outline=(255, 214, 90, 230) if site["best"] else (230, 186, 70, 200),
            width=width,
        )
    sheet.paste(Image.alpha_composite(base.convert("RGBA"), overlay).convert("RGB"), (margin, margin))
    draw = ImageDraw.Draw(sheet)

    for site in sites:
        cx, cy = to_px(site["x"], site["z"])
        cx += margin
        cy += margin
        r = 13 if site["best"] else 11
        fill = (176, 48, 36) if site["coastal"] else (28, 86, 148)
        draw.ellipse((cx - r - 2, cy - r - 2, cx + r + 2, cy + r + 2), fill=(255, 248, 230))
        draw.ellipse((cx - r, cy - r, cx + r, cy + r), fill=fill)
        label = str(site["n"])
        f = font(12 if site["n"] < 10 else 11, bold=True)
        bbox = draw.textbbox((0, 0), label, font=f)
        tw, th = bbox[2] - bbox[0], bbox[3] - bbox[1]
        draw.text((cx - tw / 2, cy - th / 2 - 1), label, font=f, fill=(255, 248, 230))

    ax, ay = margin + 34, margin + 18
    draw.polygon([(ax, ay + 42), (ax - 9, ay + 14), (ax + 9, ay + 14)], fill=(255, 248, 230))
    draw.rectangle((ax - 3, ay + 14, ax + 3, ay + 36), fill=(255, 248, 230))
    text_on_map(draw, (ax + 16, ay + 4), "С", (255, 248, 230), 22, bold=True)
    bar = 500 * scale
    bx, by = margin + 22, map_h + margin - 28
    draw.rectangle((bx, by, bx + bar, by + 5), fill=(255, 248, 230))
    text_on_map(draw, (bx, by - 24), "500 блоков", (255, 248, 230), 16, bold=True)

    card = (244, 239, 228)
    top = map_h + margin + 8
    draw.rectangle((margin, top, sheet_w - margin, sheet_h - margin), fill=card)
    ink = (28, 24, 18)
    muted = (70, 62, 48)
    gold = (120, 84, 18)
    f_title = font(26, bold=True)
    f_note = font(16)
    f_row = font(18)
    f_head = font(18, bold=True)
    tx = margin + 20
    ty = top + 14
    draw.text((tx, ty), "Куда ставить метку провинции", font=f_title, fill=ink)
    ty += 40
    notes = [
        "Блок province_marker ставит только администратор. Жёлтый круг — район по умолчанию, радиус 96.",
        "Центры разведены минимум на 400 блоков, поэтому эти круги не пересекаются. Радиус можно поднять примерно до 200.",
        "Красная точка — берег ближе 170 блоков, туда достают корабли. Синяя — глубже в суше. Толстый круг и звезда — лучшая точка региона.",
        "Команда: /tp @s X Y Z. Y — высота самого блока, на один выше поверхности. Север на карте сверху.",
    ]
    for line in notes:
        draw.text((tx, ty), line, font=f_note, fill=muted)
        ty += 22
    ty += 10
    col_w = (sheet_w - margin * 2 - 40) // columns
    for col in range(columns):
        chunk = sites[col * rows : (col + 1) * rows]
        x = tx + col * col_w
        y = ty
        draw.text((x, y), "№   регион        X        Z      Y    место", font=f_head, fill=gold)
        y += 28
        for site in chunk:
            where = "берег" if site["coastal"] else "суша"
            mark = "★" if site["best"] else "·"
            line = f"{mark} {site['n']:02d}  {site['region']:<9} {site['x']:6d} {site['z']:6d}  {site['block_y']:<3d} {site['biome_ru']}, {where}"
            draw.text((x, y), line, font=f_row, fill=ink)
            y += 24

    out = OUT_DIR / "world-provinces.png"
    sheet.save(out, "PNG")
    print(f"wrote {out} {sheet.size}")


if __name__ == "__main__":
    main()
