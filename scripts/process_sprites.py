#!/usr/bin/env python3
"""Alpha-cut, interior magenta cutout, JPEG despill, tight-crop, and contact-sheet QA
for Cipher Pursuit 16-bit sprites and title backdrop.
"""

from __future__ import annotations

import glob
import math
import os
from collections import deque
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw, ImageEnhance

ART_DIR = Path("/Users/guy/.gemini/antigravity-cli/brain/00680d2f-4caf-45f7-bcb8-443bfe156afc")
ROOT_DIR = Path(__file__).resolve().parent.parent
OUT_DIR = ROOT_DIR / "app" / "src" / "main" / "assets" / "sprites"
CONTACT_PATH = ART_DIR / "scratch" / "sprite_contact_sheet.png"

BACKDROPS = ["bg_title_highway"]
SPRITES = {
    "car_cipher7": 112,
    "car_kestrel": 110,
    "car_bastion": 116,
    "boat_hydrofoil": 114,
    "truck_vanguard_rig": 220,
    "enemy_rammer": 112,
    "enemy_blade": 112,
    "enemy_mine_van": 136,
    "enemy_gunship": 116,
    "enemy_barge": 148,
    "enemy_torpedo_skiff": 108,
    "boss_goliath": 220,
    "boss_typhoon": 228,
    "civ_sedan_blue": 102,
    "civ_compact_tan": 96,
    "civ_cruiser_white": 104,
    "prop_road_mine": 32,
    "prop_barrel": 36,
}


def find_latest(name: str) -> Path:
    matches = sorted(glob.glob(str(ART_DIR / f"{name}_*.jpg")))
    if not matches:
        matches = sorted(glob.glob(str(ART_DIR / f"{name}*.png")))
    if not matches:
        raise FileNotFoundError(f"Missing generated image for {name} in {ART_DIR}")
    return Path(matches[-1])


def process_backdrop(name: str) -> Image.Image:
    img = Image.open(find_latest(name)).convert("RGB")
    img = img.resize((576, 1024), Image.Resampling.LANCZOS)
    img = ImageEnhance.Brightness(img).enhance(0.72)
    arr = np.array(img, dtype=np.float32)
    h, w, _ = arr.shape
    yy, xx = np.mgrid[0:h, 0:w]
    nx = (xx / w - 0.5) * 2.0
    ny = (yy / h - 0.5) * 2.0
    vig = np.clip(1.0 - 0.32 * (nx * nx * 0.55 + ny * ny * 0.45), 0.52, 1.0)[..., None]
    out = Image.fromarray(np.clip(arr * vig, 0, 255).astype(np.uint8), mode="RGB")
    out.save(OUT_DIR / f"{name}.png", optimize=True)
    return out


def is_magenta_bg(r: int, g: int, b: int, ref_r: float, ref_g: float, ref_b: float) -> bool:
    dist = math.sqrt((r - ref_r) ** 2 + (g - ref_g) ** 2 + (b - ref_b) ** 2)
    if dist <= 78.0:
        return True
    return r > 150 and b > 150 and g < min(r, b) * 0.65 and abs(r - b) < 90


def process_sprite(name: str, target_h: int) -> Image.Image:
    arr = np.array(Image.open(find_latest(name)).convert("RGBA"), dtype=np.uint8)
    h, w, _ = arr.shape

    corners = [arr[2, 2, :3], arr[2, w - 3, :3], arr[h - 3, 2, :3], arr[h - 3, w - 3, :3]]
    ref_r, ref_g, ref_b = [float(np.median([c[i] for c in corners])) for i in range(3)]

    bg_mask = np.zeros((h, w), dtype=bool)
    visited = np.zeros((h, w), dtype=bool)
    q: deque[tuple[int, int]] = deque()

    for x in range(w):
        for y in (0, h - 1):
            r, g, b = int(arr[y, x, 0]), int(arr[y, x, 1]), int(arr[y, x, 2])
            if is_magenta_bg(r, g, b, ref_r, ref_g, ref_b):
                visited[y, x] = True
                q.append((y, x))
    for y in range(h):
        for x in (0, w - 1):
            if not visited[y, x]:
                r, g, b = int(arr[y, x, 0]), int(arr[y, x, 1]), int(arr[y, x, 2])
                if is_magenta_bg(r, g, b, ref_r, ref_g, ref_b):
                    visited[y, x] = True
                    q.append((y, x))

    while q:
        cy, cx = q.popleft()
        bg_mask[cy, cx] = True
        for dy, dx in ((-1, 0), (1, 0), (0, -1), (0, 1)):
            ny, nx = cy + dy, cx + dx
            if 0 <= ny < h and 0 <= nx < w and not visited[ny, nx]:
                visited[ny, nx] = True
                r, g, b = int(arr[ny, nx, 0]), int(arr[ny, nx, 1]), int(arr[ny, nx, 2])
                if is_magenta_bg(r, g, b, ref_r, ref_g, ref_b):
                    q.append((ny, nx))

    r_ch = arr[:, :, 0].astype(np.int16)
    g_ch = arr[:, :, 1].astype(np.int16)
    b_ch = arr[:, :, 2].astype(np.int16)
    min_rb = np.minimum(r_ch, b_ch)
    bg_mask |= (r_ch > 180) & (b_ch > 180) & (g_ch < min_rb * 0.55) & (np.abs(r_ch - b_ch) < 85)

    nbr_bg = (
        np.roll(bg_mask, -1, axis=0)
        | np.roll(bg_mask, 1, axis=0)
        | np.roll(bg_mask, -1, axis=1)
        | np.roll(bg_mask, 1, axis=1)
    )
    bg_mask |= nbr_bg & (r_ch > 165) & (b_ch > 165) & (g_ch < min_rb * 0.68) & (np.abs(r_ch - b_ch) < 95)
    arr[bg_mask, 3] = 0

    # 2-pixel edge despill
    dilated = bg_mask.copy()
    for _ in range(2):
        dilated = (
            dilated
            | np.roll(dilated, -1, axis=0)
            | np.roll(dilated, 1, axis=0)
            | np.roll(dilated, -1, axis=1)
            | np.roll(dilated, 1, axis=1)
        )
    ys, xs = np.where(dilated & (~bg_mask))
    for y, x in zip(ys, xs):
        r, g, b = int(arr[y, x, 0]), int(arr[y, x, 1]), int(arr[y, x, 2])
        if r > g + 28 and b > g + 28:
            lum = int(0.3 * r + 0.59 * g + 0.11 * b)
            arr[y, x, 0] = min(r, max(g, lum))
            arr[y, x, 2] = min(b, max(g, lum))
            if g < min(r, b) * 0.78 and (r + b) > 260:
                arr[y, x, 3] = 64

    out = Image.fromarray(arr, mode="RGBA")
    bbox = out.getbbox()
    if bbox:
        out = out.crop((max(0, bbox[0] - 2), max(0, bbox[1] - 2), min(w, bbox[2] + 2), min(h, bbox[3] + 2)))
    if out.height > 0:
        nw = max(1, int(round(out.width * (target_h / float(out.height)))))
        out = out.resize((nw, target_h), Image.Resampling.LANCZOS)
    out.save(OUT_DIR / f"{name}.png", optimize=True)
    return out


def build_contact_sheet(items: list[tuple[str, Image.Image]]) -> None:
    CONTACT_PATH.parent.mkdir(parents=True, exist_ok=True)
    cols = 5
    cell_w, cell_h = 220, 260
    rows = (len(items) + cols - 1) // cols
    sheet = Image.new("RGB", (cols * cell_w, rows * cell_h), (28, 20, 18))
    draw = ImageDraw.Draw(sheet)

    # Dark checkerboard background (#1C1412 / #2C201C)
    tile = 16
    for y in range(0, sheet.height, tile):
        for x in range(0, sheet.width, tile):
            if ((x // tile) + (y // tile)) % 2 == 1:
                draw.rectangle([x, y, x + tile - 1, y + tile - 1], fill=(44, 32, 28))

    for idx, (label, img) in enumerate(items):
        r, c = divmod(idx, cols)
        ox, oy = c * cell_w, r * cell_h
        preview = img.copy()
        preview.thumbnail((cell_w - 24, cell_h - 44), Image.Resampling.LANCZOS)
        px = ox + (cell_w - preview.width) // 2
        py = oy + (cell_h - 28 - preview.height) // 2
        if preview.mode == "RGBA":
            sheet.paste(preview, (px, py), preview)
        else:
            sheet.paste(preview, (px, py))
        draw.text((ox + 8, oy + cell_h - 22), f"{label} ({img.width}x{img.height})", fill=(248, 250, 252))

    sheet.save(CONTACT_PATH, optimize=True)
    print(f"Saved contact sheet: {CONTACT_PATH}")


def main() -> None:
    OUT_DIR.mkdir(parents=True, exist_ok=True)
    qa_items: list[tuple[str, Image.Image]] = []
    for name in BACKDROPS:
        qa_items.append((name, process_backdrop(name)))
    for name, target_h in SPRITES.items():
        qa_items.append((name, process_sprite(name, target_h)))
    build_contact_sheet(qa_items)
    print(f"Processed {len(qa_items)} assets into {OUT_DIR}")


if __name__ == "__main__":
    main()
