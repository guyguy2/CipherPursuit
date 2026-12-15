#!/usr/bin/env python3
"""High-craft 16-bit SNES/Neo-Geo pixel-art sprite & key-art generator for Cipher Pursuit.

Produces crisp top-down vehicle/watercraft/aircraft/prop sprites on pure #FF00FF
magenta in ART_DIR (compatible with scripts/process_sprites.py) plus 9:16
bg_title_highway key art and 1024x1024 AppIcon-1024.png.
"""

from __future__ import annotations

import math
from pathlib import Path
from PIL import Image, ImageDraw

ART_DIR = Path("/Users/guy/.gemini/antigravity-cli/brain/00680d2f-4caf-45f7-bcb8-443bfe156afc")
REPO_ROOT = Path(__file__).resolve().parent.parent
IOS_ICON = REPO_ROOT / "ios" / "data" / "Assets.xcassets" / "AppIcon.appiconset" / "AppIcon-1024.png"
MAGENTA = (255, 0, 255)
OUTLINE = (14, 18, 28)


def px_canvas(gw: int, gh: int) -> tuple[Image.Image, ImageDraw.ImageDraw]:
    img = Image.new("RGB", (gw, gh), MAGENTA)
    return img, ImageDraw.Draw(img)


def finish_pixel_sprite(img: Image.Image, name: str, scale: int = 4) -> None:
    # Add crisp 1px dark outline around non-magenta pixels on low-res pixel grid
    w, h = img.size
    src = img.load()
    outlined = img.copy()
    dst = outlined.load()
    for y in range(h):
        for x in range(w):
            if src[x, y] != MAGENTA:
                continue
            has_nbr = False
            for dy, dx in ((-1, 0), (1, 0), (0, -1), (0, 1)):
                nx, ny = x + dx, y + dy
                if 0 <= nx < w and 0 <= ny < h and src[nx, ny] != MAGENTA:
                    has_nbr = True
                    break
            if has_nbr:
                dst[x, y] = OUTLINE
    up = outlined.resize((w * scale, h * scale), Image.Resampling.NEAREST)
    ART_DIR.mkdir(parents=True, exist_ok=True)
    up.save(ART_DIR / f"{name}_20261215.jpg", quality=98)


def shade_rect(draw: ImageDraw.ImageDraw, x0: int, y0: int, x1: int, y1: int, left_c: tuple[int, int, int], mid_c: tuple[int, int, int], right_c: tuple[int, int, int]) -> None:
    w = max(1, x1 - x0)
    for x in range(x0, x1 + 1):
        t = (x - x0) / float(w)
        if t < 0.35:
            c = left_c
        elif t > 0.72:
            c = right_c
        else:
            c = mid_c
        draw.line([(x, y0), (x, y1)], fill=c)


def draw_wheels(draw: ImageDraw.ImageDraw, x_left: int, x_right: int, ys: list[int], w: int = 4, h: int = 7) -> None:
    for wy in ys:
        draw.rectangle([x_left, wy, x_left + w, wy + h], fill=(24, 28, 36))
        draw.line([(x_left + 1, wy + 1), (x_left + 1, wy + h - 1)], fill=(58, 66, 82))
        draw.rectangle([x_right - w, wy, x_right, wy + h], fill=(24, 28, 36))
        draw.line([(x_right - 1, wy + 1), (x_right - 1, wy + h - 1)], fill=(58, 66, 82))


def make_cipher7() -> None:
    img, d = px_canvas(48, 68)
    draw_wheels(d, 11, 36, [15, 45])
    # Sleek tapered supercar body
    d.polygon([(19, 7), (28, 7), (33, 18), (34, 54), (30, 59), (17, 59), (13, 54), (14, 18)], fill=(170, 184, 206))
    shade_rect(d, 16, 10, 31, 57, (216, 228, 244), (156, 172, 194), (96, 110, 134))
    # Hood vents & cyan racing accent
    d.line([(23, 9), (23, 57)], fill=(34, 211, 238))
    d.line([(24, 9), (24, 57)], fill=(20, 150, 185))
    d.rectangle([19, 13, 21, 18], fill=(42, 52, 70))
    d.rectangle([26, 13, 28, 18], fill=(42, 52, 70))
    # Twin hood autocannons
    d.rectangle([17, 5, 18, 11], fill=(226, 232, 240))
    d.rectangle([29, 5, 30, 11], fill=(226, 232, 240))
    # Headlights
    d.rectangle([16, 8, 18, 9], fill=(224, 248, 255))
    d.rectangle([29, 8, 31, 9], fill=(224, 248, 255))
    # Cyan cockpit windshield
    d.polygon([(17, 23), (30, 23), (28, 35), (19, 35)], fill=(18, 128, 168))
    d.polygon([(18, 24), (27, 24), (25, 31), (19, 31)], fill=(56, 228, 248))
    # Rear louvers & tail lights
    for ly in (42, 45, 48):
        d.line([(18, ly), (29, ly)], fill=(50, 62, 82))
    d.rectangle([16, 57, 19, 58], fill=(251, 113, 133))
    d.rectangle([28, 57, 31, 58], fill=(251, 113, 133))
    finish_pixel_sprite(img, "car_cipher7")


def make_kestrel() -> None:
    img, d = px_canvas(48, 68)
    draw_wheels(d, 12, 35, [17, 45], w=3, h=7)
    # Narrow agile recon interceptor
    d.polygon([(22, 6), (25, 6), (32, 21), (32, 54), (27, 59), (20, 59), (15, 54), (15, 21)], fill=(20, 132, 138))
    shade_rect(d, 17, 13, 30, 57, (45, 212, 191), (20, 148, 136), (15, 86, 88))
    # Front canards
    d.rectangle([13, 14, 17, 17], fill=(34, 211, 238))
    d.rectangle([30, 14, 34, 17], fill=(34, 211, 238))
    # Twin cannons
    d.rectangle([19, 5, 20, 11], fill=(248, 250, 252))
    d.rectangle([27, 5, 28, 11], fill=(248, 250, 252))
    # Canopy
    d.polygon([(19, 22), (28, 22), (27, 37), (20, 37)], fill=(12, 74, 110))
    d.line([(21, 24), (25, 24)], fill=(103, 232, 249))
    d.rectangle([17, 56, 20, 58], fill=(245, 158, 11))
    d.rectangle([27, 56, 30, 58], fill=(245, 158, 11))
    finish_pixel_sprite(img, "car_kestrel")


def make_bastion() -> None:
    img, d = px_canvas(52, 70)
    draw_wheels(d, 9, 42, [14, 44], w=5, h=8)
    # Heavy armored wide interceptor
    d.rectangle([13, 8, 38, 60], fill=(71, 85, 105))
    shade_rect(d, 14, 9, 37, 59, (148, 163, 184), (82, 98, 120), (45, 55, 72))
    # Reinforced front ram bar
    d.rectangle([11, 6, 40, 10], fill=(203, 213, 225))
    d.rectangle([16, 4, 18, 7], fill=(248, 250, 252))
    d.rectangle([33, 4, 35, 7], fill=(248, 250, 252))
    # Amber armored visor slit
    d.rectangle([17, 23, 34, 31], fill=(30, 41, 59))
    d.rectangle([18, 24, 33, 27], fill=(245, 158, 11))
    # Roof armor plates + bolts
    d.rectangle([17, 35, 34, 52], fill=(64, 78, 98))
    d.point((19, 37), fill=(226, 232, 240))
    d.point((32, 37), fill=(226, 232, 240))
    d.rectangle([15, 58, 20, 60], fill=(251, 113, 133))
    d.rectangle([31, 58, 36, 60], fill=(251, 113, 133))
    finish_pixel_sprite(img, "car_bastion")


def make_hydrofoil() -> None:
    img, d = px_canvas(50, 68)
    # Outrigger hydrofoil vanes
    d.polygon([(8, 36), (17, 29), (17, 49), (10, 52)], fill=(34, 211, 238))
    d.polygon([(41, 36), (32, 29), (32, 49), (39, 52)], fill=(34, 211, 238))
    # Pointed speedboat hull
    d.polygon([(24, 5), (25, 5), (34, 25), (33, 56), (16, 56), (15, 25)], fill=(186, 204, 224))
    shade_rect(d, 17, 15, 32, 55, (241, 245, 249), (148, 163, 184), (71, 85, 105))
    # Cyan cockpit
    d.polygon([(20, 24), (29, 24), (28, 39), (21, 39)], fill=(14, 116, 144))
    d.rectangle([22, 25, 27, 30], fill=(103, 232, 249))
    # Twin rear jet nozzles
    d.rectangle([18, 56, 22, 60], fill=(51, 65, 85))
    d.rectangle([27, 56, 31, 60], fill=(51, 65, 85))
    d.rectangle([19, 59, 21, 61], fill=(56, 189, 248))
    d.rectangle([28, 59, 30, 61], fill=(56, 189, 248))
    finish_pixel_sprite(img, "boat_hydrofoil")


def make_vanguard_rig() -> None:
    img, d = px_canvas(60, 120)
    # Cab at top
    draw_wheels(d, 12, 47, [14, 34, 66, 90], w=4, h=8)
    d.rectangle([16, 7, 43, 30], fill=(51, 65, 85))
    shade_rect(d, 17, 8, 42, 29, (148, 163, 184), (71, 85, 105), (30, 41, 59))
    d.rectangle([19, 11, 40, 17], fill=(34, 211, 238))
    # Long armored weapons trailer
    d.rectangle([14, 32, 45, 96], fill=(30, 41, 59))
    shade_rect(d, 15, 33, 44, 95, (100, 116, 139), (51, 65, 85), (24, 34, 50))
    d.line([(29, 34), (29, 94)], fill=(34, 211, 238))
    # Lowered glowing cyan rear loading ramp bay
    d.polygon([(18, 96), (41, 96), (43, 114), (16, 114)], fill=(14, 116, 144))
    d.rectangle([20, 98, 39, 112], fill=(34, 211, 238))
    d.line([(24, 108), (29, 102), (35, 108)], fill=(248, 250, 252))
    d.line([(24, 103), (29, 97), (35, 103)], fill=(248, 250, 252))
    finish_pixel_sprite(img, "truck_vanguard_rig")


def make_enemy_rammer() -> None:
    img, d = px_canvas(48, 68)
    draw_wheels(d, 10, 37, [15, 44])
    d.polygon([(18, 8), (29, 8), (34, 20), (34, 55), (30, 59), (17, 59), (13, 55), (13, 20)], fill=(185, 28, 28))
    shade_rect(d, 15, 10, 32, 57, (244, 63, 94), (185, 28, 28), (110, 18, 26))
    # Racing hood stripe & side thrusters
    d.rectangle([22, 9, 25, 22], fill=(24, 24, 27))
    d.rectangle([12, 29, 14, 39], fill=(245, 158, 11))
    d.rectangle([33, 29, 35, 39], fill=(245, 158, 11))
    d.polygon([(18, 23), (29, 23), (28, 34), (19, 34)], fill=(30, 27, 36))
    d.rectangle([16, 56, 20, 58], fill=(251, 191, 36))
    d.rectangle([27, 56, 31, 58], fill=(251, 191, 36))
    finish_pixel_sprite(img, "enemy_rammer")


def make_enemy_blade() -> None:
    img, d = px_canvas(54, 68)
    draw_wheels(d, 13, 40, [15, 44])
    # Retractable metallic wheel blades
    d.polygon([(5, 18), (13, 15), (13, 23)], fill=(226, 232, 240))
    d.polygon([(48, 18), (40, 15), (40, 23)], fill=(226, 232, 240))
    d.polygon([(5, 47), (13, 44), (13, 52)], fill=(226, 232, 240))
    d.polygon([(48, 47), (40, 44), (40, 52)], fill=(226, 232, 240))
    # Body
    d.polygon([(21, 7), (32, 7), (37, 20), (36, 56), (17, 56), (16, 20)], fill=(51, 65, 85))
    shade_rect(d, 18, 9, 35, 55, (100, 116, 139), (51, 65, 85), (30, 41, 59))
    d.polygon([(20, 22), (33, 22), (31, 34), (22, 34)], fill=(225, 29, 72))
    finish_pixel_sprite(img, "enemy_blade")


def make_enemy_mine_van() -> None:
    img, d = px_canvas(54, 78)
    draw_wheels(d, 10, 43, [15, 53], w=4, h=9)
    d.rectangle([13, 8, 40, 68], fill=(77, 94, 64))
    shade_rect(d, 14, 9, 39, 67, (118, 138, 94), (77, 94, 64), (48, 60, 40))
    d.rectangle([17, 13, 36, 20], fill=(30, 41, 59))
    # Riveted rear armor hatch
    d.rectangle([16, 48, 37, 66], fill=(100, 116, 139))
    d.rectangle([20, 54, 33, 62], fill=(245, 158, 11))
    finish_pixel_sprite(img, "enemy_mine_van")


def make_enemy_gunship() -> None:
    img, d = px_canvas(68, 68)
    # Tail boom + stabilizer
    d.rectangle([32, 42, 35, 62], fill=(51, 65, 85))
    d.rectangle([25, 57, 42, 60], fill=(185, 28, 28))
    # Stub missile wings
    d.rectangle([12, 26, 55, 34], fill=(71, 85, 105))
    d.rectangle([14, 24, 17, 31], fill=(245, 158, 11))
    d.rectangle([50, 24, 53, 31], fill=(245, 158, 11))
    # Fuselage
    d.polygon([(30, 10), (37, 10), (42, 26), (39, 44), (28, 44), (25, 26)], fill=(38, 46, 58))
    shade_rect(d, 27, 12, 40, 42, (92, 104, 122), (45, 55, 70), (24, 30, 40))
    d.polygon([(29, 13), (38, 13), (39, 23), (28, 23)], fill=(244, 63, 94))
    # Static hub base (dynamic spinning blades drawn by renderer)
    d.rectangle([31, 27, 36, 32], fill=(226, 232, 240))
    finish_pixel_sprite(img, "enemy_gunship")


def make_enemy_barge() -> None:
    img, d = px_canvas(60, 82)
    # Twin hull rusted barge
    d.rectangle([12, 10, 47, 72], fill=(120, 53, 15))
    shade_rect(d, 13, 11, 46, 71, (180, 83, 9), (120, 53, 15), (78, 34, 12))
    d.rectangle([16, 15, 43, 62], fill=(68, 64, 60))
    # Explosive drums on deck
    for bx, by in ((19, 22), (32, 22), (19, 38), (32, 38)):
        d.rectangle([bx, by, bx + 8, by + 11], fill=(239, 68, 68))
        d.line([(bx + 1, by + 5), (bx + 7, by + 5)], fill=(251, 191, 36))
    # Bridge
    d.rectangle([20, 54, 39, 67], fill=(148, 163, 184))
    d.rectangle([22, 56, 37, 60], fill=(30, 41, 59))
    finish_pixel_sprite(img, "enemy_barge")


def make_enemy_torpedo_skiff() -> None:
    img, d = px_canvas(48, 66)
    d.polygon([(23, 6), (24, 6), (33, 24), (31, 56), (16, 56), (14, 24)], fill=(153, 27, 27))
    shade_rect(d, 16, 16, 31, 55, (239, 68, 68), (153, 27, 27), (90, 20, 24))
    d.rectangle([17, 13, 19, 21], fill=(203, 213, 225))
    d.rectangle([28, 13, 30, 21], fill=(203, 213, 225))
    d.polygon([(19, 27), (28, 27), (27, 40), (20, 40)], fill=(30, 41, 59))
    finish_pixel_sprite(img, "enemy_torpedo_skiff")


def make_boss_goliath() -> None:
    img, d = px_canvas(82, 120)
    draw_wheels(d, 8, 73, [16, 44, 72, 98], w=6, h=11)
    d.rectangle([14, 8, 67, 110], fill=(48, 56, 72))
    shade_rect(d, 15, 9, 66, 109, (100, 116, 139), (58, 70, 90), (30, 38, 52))
    # Heavy front plow
    d.polygon([(12, 16), (22, 6), (59, 6), (69, 16), (65, 22), (16, 22)], fill=(148, 163, 184))
    # Side turrets
    d.rectangle([9, 44, 17, 64], fill=(225, 29, 72))
    d.rectangle([64, 44, 72, 64], fill=(225, 29, 72))
    # Glowing amber core vents
    d.rectangle([30, 34, 51, 52], fill=(245, 158, 11))
    d.rectangle([34, 38, 47, 48], fill=(254, 240, 138))
    d.rectangle([24, 74, 57, 94], fill=(30, 41, 59))
    d.rectangle([28, 78, 53, 90], fill=(244, 63, 94))
    finish_pixel_sprite(img, "boss_goliath")


def make_boss_typhoon() -> None:
    img, d = px_canvas(86, 124)
    # Catamaran twin hulls
    d.polygon([(14, 10), (28, 10), (31, 112), (12, 112)], fill=(71, 85, 105))
    d.polygon([(57, 10), (71, 10), (73, 112), (54, 112)], fill=(71, 85, 105))
    # Central armored deck
    d.rectangle([20, 22, 65, 102], fill=(51, 65, 85))
    shade_rect(d, 22, 24, 63, 100, (120, 136, 158), (64, 78, 98), (32, 42, 58))
    # Forward twin guns & core reactor
    d.rectangle([24, 12, 27, 26], fill=(226, 232, 240))
    d.rectangle([58, 12, 61, 26], fill=(226, 232, 240))
    d.rectangle([33, 42, 52, 60], fill=(244, 63, 94))
    d.rectangle([37, 46, 48, 56], fill=(251, 191, 36))
    d.rectangle([28, 72, 57, 92], fill=(30, 41, 59))
    finish_pixel_sprite(img, "boss_typhoon")


def make_civilians() -> None:
    # Sedan blue
    img, d = px_canvas(46, 64)
    draw_wheels(d, 11, 34, [15, 42])
    d.rectangle([14, 9, 31, 54], fill=(59, 130, 246))
    shade_rect(d, 15, 10, 30, 53, (147, 197, 253), (59, 130, 246), (30, 64, 175))
    d.rectangle([16, 21, 29, 32], fill=(15, 23, 42))
    d.rectangle([16, 38, 29, 44], fill=(15, 23, 42))
    finish_pixel_sprite(img, "civ_sedan_blue")

    # Compact tan
    img, d = px_canvas(44, 60)
    draw_wheels(d, 11, 32, [14, 39])
    d.rectangle([14, 9, 29, 50], fill=(217, 119, 6))
    shade_rect(d, 15, 10, 28, 49, (253, 230, 138), (217, 170, 80), (146, 98, 32))
    d.rectangle([16, 20, 27, 30], fill=(30, 41, 59))
    finish_pixel_sprite(img, "civ_compact_tan")

    # Cruiser white
    img, d = px_canvas(48, 66)
    d.polygon([(23, 6), (24, 6), (33, 24), (31, 56), (16, 56), (14, 24)], fill=(226, 232, 240))
    shade_rect(d, 16, 16, 31, 55, (248, 250, 252), (226, 232, 240), (148, 163, 184))
    d.rectangle([18, 24, 29, 37], fill=(14, 116, 144))
    finish_pixel_sprite(img, "civ_cruiser_white")


def make_props() -> None:
    # Road mine
    img, d = px_canvas(24, 24)
    d.ellipse([4, 4, 19, 19], fill=(51, 65, 85))
    d.ellipse([7, 7, 16, 16], fill=(244, 63, 94))
    d.rectangle([10, 10, 13, 13], fill=(254, 205, 211))
    finish_pixel_sprite(img, "prop_road_mine")

    # Barrel
    img, d = px_canvas(24, 28)
    d.rectangle([5, 4, 18, 23], fill=(239, 68, 68))
    shade_rect(d, 6, 5, 17, 22, (252, 165, 165), (220, 38, 38), (127, 29, 29))
    d.line([(6, 10), (17, 10)], fill=(251, 191, 36))
    d.line([(6, 17), (17, 17)], fill=(251, 191, 36))
    finish_pixel_sprite(img, "prop_barrel")


def make_backdrop() -> None:
    # 9:16 pixel-art midnight viaduct & neon skyline (288x512 -> 576x1024)
    w, h = 288, 512
    img = Image.new("RGB", (w, h), (11, 16, 32))
    d = ImageDraw.Draw(img)

    # Sky gradient + stars
    for y in range(260):
        t = y / 260.0
        r = int(10 + 18 * t)
        g = int(16 + 24 * t)
        b = int(34 + 52 * t)
        d.line([(0, y), (w, y)], fill=(r, g, b))

    for sx, sy in ((26, 28), (74, 44), (122, 18), (190, 36), (242, 22), (266, 62), (46, 78), (160, 56)):
        d.point((sx, sy), fill=(226, 232, 240))

    # Distant neon coastal skyline silhouettes
    buildings = [
        (0, 145, 38, 240), (36, 118, 68, 240), (66, 156, 98, 240),
        (96, 104, 134, 240), (132, 134, 168, 240), (166, 112, 206, 240),
        (204, 148, 242, 240), (240, 122, 288, 240),
    ]
    for x0, y0, x1, y1 in buildings:
        d.rectangle([x0, y0, x1, y1], fill=(18, 26, 48))
        for wy in range(y0 + 10, y1 - 12, 10):
            for wx in range(x0 + 5, x1 - 5, 7):
                if (wx + wy) % 3 == 0:
                    col = (34, 211, 238) if (wx % 2 == 0) else (245, 158, 11)
                    d.rectangle([wx, wy, wx + 2, wy + 3], fill=col)

    # Neon horizon glow band
    d.rectangle([0, 236, w, 242], fill=(22, 78, 99))
    d.line([(0, 239), (w, 239)], fill=(34, 211, 238))

    # Perspective highway viaduct sweeping into lower dark foreground
    for y in range(242, h):
        p = (y - 242) / float(h - 242)
        half_rw = int(14 + p * 116)
        cx = w // 2
        d.line([(0, y), (w, y)], fill=(11, 16, 32))
        d.line([(cx - half_rw - 6, y), (cx + half_rw + 6, y)], fill=(30, 41, 59))
        d.line([(cx - half_rw, y), (cx + half_rw, y)], fill=(20, 28, 48))
        # Twin glowing cyan edge rails
        d.point((cx - half_rw, y), fill=(34, 211, 238))
        d.point((cx + half_rw, y), fill=(34, 211, 238))
        # Dashed center lane
        if (y // 12) % 2 == 0:
            d.line([(cx - 1, y), (cx + 1, y)], fill=(245, 158, 11))

    # Twin streaking spy headlights on viaduct
    d.polygon([(128, 270), (132, 270), (112, 345), (96, 345)], fill=(56, 189, 248))
    d.polygon([(156, 270), (160, 270), (192, 345), (176, 345)], fill=(56, 189, 248))

    up = img.resize((576, 1024), Image.Resampling.NEAREST)
    ART_DIR.mkdir(parents=True, exist_ok=True)
    up.save(ART_DIR / "bg_title_highway_20261215.jpg", quality=98)


def make_ios_icon() -> None:
    # Crisp 1024x1024 Cipher-7 emblem on #0B1020 dark navy using clean alpha-cut PNG
    s = 1024
    img = Image.new("RGB", (s, s), (11, 16, 32))
    d = ImageDraw.Draw(img)
    for rad, col in ((420, (24, 34, 61)), (330, (34, 211, 238))):
        d.ellipse([512 - rad, 512 - rad, 512 + rad, 512 + rad], outline=col, width=10)
    d.polygon([(220, 960), (410, 220), (614, 220), (804, 960)], fill=(22, 32, 56))
    d.line([(512, 240), (512, 920)], fill=(245, 158, 11), width=14)
    clean_png = REPO_ROOT / "app" / "src" / "main" / "assets" / "sprites" / "car_cipher7.png"
    car = Image.open(clean_png).convert("RGBA")
    target_h = 620
    nw = int(round(car.width * (target_h / float(car.height))))
    car = car.resize((nw, target_h), Image.Resampling.NEAREST)
    img.paste(car, ((s - nw) // 2, (s - target_h) // 2), car)
    IOS_ICON.parent.mkdir(parents=True, exist_ok=True)
    img.save(IOS_ICON, optimize=True)


def main() -> None:
    make_cipher7()
    make_kestrel()
    make_bastion()
    make_hydrofoil()
    make_vanguard_rig()
    make_enemy_rammer()
    make_enemy_blade()
    make_enemy_mine_van()
    make_enemy_gunship()
    make_enemy_barge()
    make_enemy_torpedo_skiff()
    make_boss_goliath()
    make_boss_typhoon()
    make_civilians()
    make_props()
    make_backdrop()
    make_ios_icon()
    print("Crafted all 19 16-bit sprites/backdrops and AppIcon-1024.png")


if __name__ == "__main__":
    main()
