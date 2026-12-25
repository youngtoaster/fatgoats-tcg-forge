#!/usr/bin/env python3
"""v22 visual remake: item icons, block textures, 3D item/block models.

Card FACE textures under assets/fatgoats/textures/card are never touched.
"""
from __future__ import annotations

import json
from pathlib import Path

from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / "src/main/resources/assets/fatgoats"
ITEM_TEX = ASSETS / "textures/item"
BLOCK_TEX = ASSETS / "textures/block"
ITEM_MODELS = ASSETS / "models/item"
BLOCK_MODELS = ASSETS / "models/block"

# Midnight lacquer / champagne / ion cyan — new v22 palette.
INK = (10, 12, 20, 255)
LACQUER = (22, 26, 40, 255)
NAVY = (18, 42, 78, 255)
GOLD = (232, 188, 86, 255)
GOLD2 = (255, 226, 150, 255)
BRASS = (176, 132, 52, 255)
CYAN = (78, 230, 220, 255)
TEAL = (36, 168, 176, 255)
PINK = (236, 112, 176, 255)
RED = (214, 62, 74, 255)
CREAM = (244, 232, 204, 255)
WOOD = (118, 74, 42, 255)
WOOD2 = (78, 48, 28, 255)
GLASS = (150, 214, 230, 180)
WHITE = (246, 244, 238, 255)
PURPLE = (132, 86, 214, 255)
GREEN = (72, 196, 118, 255)


def px(draw, x, y, color, s=1):
    draw.rectangle([x, y, x + s - 1, y + s - 1], fill=color)


def outline_rect(draw, box, fill, outline):
    draw.rectangle(box, fill=fill, outline=outline)


def save_icon(name: str, painter):
    img = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    painter(ImageDraw.Draw(img), img)
    img.save(ITEM_TEX / f"{name}.png")


def grain(img, a, b, step=3):
    for y in range(img.size[1]):
        for x in range(img.size[0]):
            if (x * 3 + y * 5) % step == 0:
                img.putpixel((x, y), b)


def paint_pack(draw, body, band, seal):
    draw.rounded_rectangle([7, 2, 24, 29], radius=2, fill=body, outline=GOLD)
    draw.rectangle([7, 8, 24, 12], fill=band)
    draw.polygon([(16, 14), (21, 20), (16, 26), (11, 20)], fill=seal, outline=GOLD2)
    draw.rectangle([10, 4, 21, 6], fill=GOLD2)
    px(draw, 22, 3, CYAN, 2)


def paint_book(draw, cover, gem):
    draw.rounded_rectangle([5, 4, 26, 28], radius=2, fill=cover, outline=GOLD)
    draw.rectangle([8, 4, 10, 28], fill=GOLD)
    draw.rectangle([12, 9, 23, 11], fill=CREAM)
    draw.rectangle([12, 14, 21, 16], fill=CREAM)
    draw.polygon([(17, 18), (21, 22), (17, 26), (13, 22)], fill=gem, outline=GOLD2)


def paint_tool(draw, shaft, head, tip=CYAN):
    draw.polygon([(8, 26), (12, 28), (24, 8), (20, 6)], fill=shaft, outline=WOOD2)
    draw.polygon([(18, 4), (27, 8), (23, 14), (15, 9)], fill=head, outline=GOLD)
    px(draw, 24, 5, tip, 2)


def paint_machine_icon(draw, body, screen, accent, glyph="gem"):
    draw.rounded_rectangle([4, 3, 27, 29], radius=2, fill=body, outline=GOLD)
    draw.rectangle([7, 6, 24, 16], fill=INK, outline=accent)
    draw.rectangle([9, 8, 22, 14], fill=screen)
    draw.rectangle([8, 19, 23, 24], fill=accent)
    draw.rectangle([6, 26, 25, 28], fill=BRASS)
    px(draw, 24, 4, GOLD2, 2)
    if glyph == "claw":
        draw.polygon([(16, 8), (20, 13), (12, 13)], fill=GOLD2)
    elif glyph == "wheel":
        draw.ellipse([11, 8, 20, 15], outline=GOLD2)
        px(draw, 15, 11, CREAM, 2)
    elif glyph == "vault":
        draw.ellipse([12, 8, 19, 15], outline=GOLD2)
        px(draw, 15, 11, CYAN, 2)
    elif glyph == "portal":
        draw.ellipse([11, 8, 20, 15], outline=CYAN)
        draw.ellipse([13, 10, 18, 13], fill=PURPLE)
    elif glyph == "cannon":
        draw.rectangle([10, 10, 22, 13], fill=GOLD2)
        draw.polygon([(22, 9), (26, 11), (22, 14)], fill=RED)
    elif glyph == "gate":
        draw.rectangle([11, 8, 13, 15], fill=GOLD2)
        draw.rectangle([18, 8, 20, 15], fill=GOLD2)
        draw.rectangle([11, 8, 20, 10], fill=GOLD)
    elif glyph == "camera":
        draw.rectangle([11, 9, 20, 14], fill=INK, outline=GOLD2)
        draw.ellipse([13, 10, 18, 14], fill=CYAN)
    elif glyph == "card":
        draw.rectangle([13, 8, 18, 15], fill=CREAM, outline=GOLD)
    elif glyph == "star":
        draw.polygon([(16, 8), (17, 11), (20, 11), (18, 13), (19, 15), (16, 13), (13, 15), (14, 13), (12, 11), (15, 11)], fill=GOLD2)
    else:
        draw.polygon([(16, 8), (19, 11), (16, 14), (13, 11)], fill=GOLD2)


def paint_block_iso(draw, top, left, right):
    draw.polygon([(16, 3), (29, 10), (16, 17), (3, 10)], fill=top, outline=GOLD)
    draw.polygon([(3, 10), (16, 17), (16, 29), (3, 22)], fill=left)
    draw.polygon([(29, 10), (16, 17), (16, 29), (29, 22)], fill=right)


ITEM_PAINTERS = {}


def register_painters():
    ITEM_PAINTERS["trading_card_book"] = lambda d, im: paint_book(d, (92, 28, 48, 255), CYAN)
    ITEM_PAINTERS["admin_book"] = lambda d, im: paint_book(d, (28, 24, 56, 255), GOLD2)
    ITEM_PAINTERS["booster_pack"] = lambda d, im: paint_pack(d, (28, 78, 148, 255), (16, 48, 102, 255), CYAN)
    ITEM_PAINTERS["god_pack"] = lambda d, im: paint_pack(d, (168, 124, 36, 255), (112, 78, 18, 255), GOLD2)
    ITEM_PAINTERS["chaos_pack"] = lambda d, im: paint_pack(d, (118, 36, 148, 255), (72, 16, 96, 255), PINK)
    ITEM_PAINTERS["card_slab"] = lambda d, im: (
        d.rounded_rectangle([8, 3, 23, 29], radius=2, fill=(48, 62, 82, 255), outline=CYAN),
        d.rectangle([11, 7, 20, 24], fill=NAVY, outline=GOLD),
        d.rectangle([12, 25, 19, 27], fill=GOLD2),
    )
    ITEM_PAINTERS["golden_slab"] = lambda d, im: (
        d.rounded_rectangle([8, 3, 23, 29], radius=2, fill=(168, 124, 36, 255), outline=GOLD2),
        d.rectangle([11, 7, 20, 24], fill=(92, 64, 16, 255), outline=GOLD),
        d.polygon([(16, 10), (19, 16), (16, 22), (13, 16)], fill=GOLD2),
    )
    ITEM_PAINTERS["card_restorer"] = lambda d, im: (
        d.ellipse([8, 4, 23, 18], fill=CREAM, outline=GOLD),
        d.rectangle([13, 16, 18, 28], fill=TEAL, outline=GOLD),
        d.ellipse([12, 8, 19, 14], fill=CYAN),
    )
    ITEM_PAINTERS["foil_spray"] = lambda d, im: (
        d.rounded_rectangle([11, 10, 21, 28], radius=2, fill=PINK, outline=GOLD),
        d.rectangle([13, 4, 19, 11], fill=BRASS),
        d.polygon([(20, 6), (28, 3), (27, 8)], fill=CYAN),
        px(d, 26, 10, GOLD2),
        px(d, 24, 13, PINK),
    )
    ITEM_PAINTERS["shard_pouch"] = lambda d, im: (
        d.polygon([(7, 12), (16, 5), (25, 12), (23, 27), (9, 27)], fill=(86, 48, 92, 255), outline=GOLD),
        d.polygon([(16, 13), (20, 18), (16, 23), (12, 18)], fill=CYAN, outline=GOLD2),
    )
    ITEM_PAINTERS["merchant_bell"] = lambda d, im: (
        d.polygon([(8, 20), (16, 6), (24, 20)], fill=GOLD, outline=GOLD2),
        d.ellipse([7, 18, 25, 25], fill=BRASS, outline=GOLD),
        d.rectangle([14, 24, 17, 28], fill=WOOD),
        px(d, 15, 12, CYAN, 2),
    )
    ITEM_PAINTERS["card_magnet"] = lambda d, im: (
        d.arc([6, 5, 25, 26], 200, 340, fill=RED, width=5),
        d.rectangle([6, 16, 11, 25], fill=CREAM, outline=GOLD),
        d.rectangle([20, 16, 25, 25], fill=CREAM, outline=GOLD),
        px(d, 15, 8, CYAN, 2),
    )
    ITEM_PAINTERS["party_popper"] = lambda d, im: (
        d.polygon([(6, 24), (12, 28), (22, 10), (16, 6)], fill=PINK, outline=GOLD),
        d.polygon([(18, 4), (28, 8), (22, 12)], fill=GOLD2),
        px(d, 26, 14, CYAN),
        px(d, 24, 18, GOLD),
        px(d, 28, 20, PINK),
    )
    ITEM_PAINTERS["card_cracker"] = lambda d, im: paint_tool(d, (168, 176, 196, 255), GOLD, RED)
    ITEM_PAINTERS["card_sleeve"] = lambda d, im: (
        d.rounded_rectangle([8, 3, 23, 29], radius=2, fill=(28, 78, 96, 200), outline=CYAN),
        d.rectangle([11, 7, 20, 25], outline=GOLD),
        d.line([12, 10, 19, 10], fill=GOLD2),
    )
    ITEM_PAINTERS["card_duplicator"] = lambda d, im: (
        paint_machine_icon(d, (92, 28, 48, 255), PINK, GOLD),
        d.rectangle([12, 9, 16, 13], fill=CYAN),
        d.rectangle([17, 9, 21, 13], fill=CYAN),
    )
    ITEM_PAINTERS["relic_staff"] = lambda d, im: (
        d.rectangle([14, 10, 17, 29], fill=WOOD2, outline=GOLD),
        d.polygon([(16, 2), (26, 10), (16, 16), (6, 10)], fill=GOLD, outline=GOLD2),
        d.ellipse([12, 7, 20, 15], fill=CYAN, outline=GOLD2),
        d.rectangle([13, 18, 18, 21], fill=BRASS),
    )
    ITEM_PAINTERS["trade_scroll"] = lambda d, im: (
        d.rounded_rectangle([6, 5, 25, 27], radius=3, fill=CREAM, outline=GOLD),
        d.rectangle([6, 5, 25, 9], fill=WOOD),
        d.line([10, 13, 21, 13], fill=NAVY),
        d.line([10, 17, 21, 17], fill=NAVY),
        d.line([10, 21, 18, 21], fill=TEAL),
        px(d, 22, 22, RED, 3),
    )
    ITEM_PAINTERS["astral_crown"] = lambda d, im: (
        d.polygon([(5, 20), (9, 7), (16, 15), (23, 7), (27, 20)], fill=GOLD, outline=GOLD2),
        d.rectangle([5, 20, 27, 25], fill=BRASS, outline=GOLD),
        px(d, 15, 11, CYAN, 3),
        px(d, 8, 16, PINK, 2),
        px(d, 22, 16, PINK, 2),
    )
    ITEM_PAINTERS["airdrop_flare"] = lambda d, im: (
        d.rectangle([13, 12, 18, 28], fill=RED, outline=GOLD),
        d.polygon([(10, 12), (16, 3), (22, 12)], fill=GOLD2, outline=GOLD),
        px(d, 15, 6, WHITE, 2),
    )
    ITEM_PAINTERS["scratch_ticket"] = lambda d, im: (
        d.rounded_rectangle([4, 8, 27, 24], radius=2, fill=(28, 92, 78, 255), outline=GOLD),
        d.rectangle([7, 12, 24, 20], fill=GOLD2),
        d.line([9, 16, 22, 16], fill=BRASS),
        px(d, 24, 9, CYAN, 2),
    )
    ITEM_PAINTERS["meteor_beacon"] = lambda d, im: (
        d.polygon([(16, 2), (27, 16), (16, 30), (5, 16)], fill=PURPLE, outline=GOLD),
        d.ellipse([11, 11, 21, 21], fill=CYAN, outline=GOLD2),
        px(d, 15, 14, WHITE, 2),
    )
    ITEM_PAINTERS["card_drone"] = lambda d, im: (
        d.ellipse([10, 11, 22, 23], fill=TEAL, outline=GOLD),
        d.rectangle([4, 14, 10, 18], fill=BRASS),
        d.rectangle([22, 14, 28, 18], fill=BRASS),
        d.ellipse([2, 12, 8, 20], outline=CYAN),
        d.ellipse([24, 12, 30, 20], outline=CYAN),
        px(d, 15, 15, GOLD2, 2),
    )
    ITEM_PAINTERS["duel_stadium_kit"] = lambda d, im: (
        d.rounded_rectangle([5, 8, 26, 26], radius=2, fill=WOOD, outline=GOLD),
        d.rectangle([8, 11, 23, 18], fill=NAVY),
        d.polygon([(16, 4), (22, 10), (10, 10)], fill=GOLD2, outline=GOLD),
        px(d, 15, 20, CYAN, 2),
    )
    ITEM_PAINTERS["duel_arena"] = lambda d, im: paint_block_iso(d, (28, 112, 78, 255), (18, 78, 54, 255), (14, 58, 42, 255))

    machines = {
        "vending_stand": ((148, 36, 52, 255), CYAN, GOLD),
        "fusion_anvil": ((72, 42, 108, 255), PINK, GOLD2),
        "gacha_machine": ((176, 48, 72, 255), GOLD2, CYAN),
        "hall_of_fame": ((24, 24, 36, 255), GOLD2, CYAN),
        "claw_machine": ((168, 64, 128, 255), PINK, CYAN),
        "prize_wheel": ((168, 124, 36, 255), RED, GOLD2),
        "trade_table": ((28, 96, 112, 255), CYAN, GOLD),
        "card_vault": ((22, 24, 34, 255), GOLD, CYAN),
        "foil_chamber": ((78, 36, 132, 255), PINK, CYAN),
        "auction_podium": ((122, 78, 42, 255), GOLD2, CYAN),
        "holo_dummy": ((28, 88, 128, 255), CYAN, GOLD),
        "booster_rack": ((28, 58, 128, 255), GOLD, CYAN),
        "appraisal_desk": ((36, 96, 62, 255), GOLD2, CYAN),
        "pack_ripper": ((132, 32, 42, 255), GOLD, RED),
        "summon_altar": ((62, 32, 108, 255), PINK, CYAN),
        "tournament_board": ((96, 72, 28, 255), GOLD2, CYAN),
        "deck_portal": ((22, 78, 102, 255), CYAN, PURPLE),
        "bounty_board": ((122, 78, 42, 255), RED, GOLD),
        "prestige_shrine": ((128, 42, 112, 255), PINK, GOLD2),
        "pack_cannon": ((132, 42, 36, 255), GOLD, RED),
        "showcase_ring": ((92, 68, 28, 255), CYAN, GOLD2),
        "walkout_gate": ((92, 68, 28, 255), GOLD2, CYAN),
        "streak_kiosk": ((28, 78, 132, 255), CYAN, GOLD),
        "photo_booth": ((148, 64, 128, 255), PINK, GOLD),
        "card_display_stand": ((122, 74, 42, 255), GOLD, CYAN),
        "card_wall_display": ((78, 48, 32, 255), GOLD2, CYAN),
        "card_glass_case": ((48, 112, 132, 255), CYAN, GOLD),
        "card_hologram_projector": ((28, 52, 96, 255), CYAN, PURPLE),
        "card_slab_display": ((56, 72, 96, 255), GOLD, CYAN),
        "card_multi_case": ((36, 64, 96, 255), GOLD2, CYAN),
        "display_binder": ((92, 28, 48, 255), GOLD, CYAN),
    }
    glyphs = {
        "claw_machine": "claw", "prize_wheel": "wheel", "card_vault": "vault",
        "deck_portal": "portal", "pack_cannon": "cannon", "walkout_gate": "gate",
        "photo_booth": "camera", "card_display_stand": "card", "card_wall_display": "card",
        "card_glass_case": "card", "card_slab_display": "card", "card_multi_case": "card",
        "display_binder": "card", "hall_of_fame": "star", "prestige_shrine": "star",
        "summon_altar": "star", "showcase_ring": "wheel", "foil_chamber": "portal",
        "gacha_machine": "wheel", "vending_stand": "card", "booster_rack": "card",
        "pack_ripper": "card", "trade_table": "card", "auction_podium": "star",
        "tournament_board": "star", "bounty_board": "star", "streak_kiosk": "wheel",
        "holo_dummy": "portal", "appraisal_desk": "card", "fusion_anvil": "star",
        "card_hologram_projector": "portal",
    }
    for name, (body, screen, accent) in machines.items():
        glyph = glyphs.get(name, "gem")
        ITEM_PAINTERS[name] = lambda d, im, b=body, s=screen, a=accent, g=glyph: paint_machine_icon(d, b, s, a, g)


def gen_icons():
    register_painters()
    missing = []
    for path in sorted(ITEM_TEX.glob("*.png")):
        name = path.stem
        painter = ITEM_PAINTERS.get(name)
        if painter is None:
            missing.append(name)
            continue
        save_icon(name, painter)
    if missing:
        raise SystemExit(f"no painter for item icons: {missing}")


def save_block(name, painter, size=32):
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    painter(img, ImageDraw.Draw(img))
    img.save(BLOCK_TEX / f"{name}.png")


def gen_block_textures():
    def fill(img, color):
        img.paste(Image.new("RGBA", img.size, color))

    def walnut(img, d):
        fill(img, WOOD)
        grain(img, WOOD, WOOD2, 4)
        d.rectangle([0, 0, 31, 31], outline=GOLD)

    def dark_oak(img, d):
        fill(img, WOOD2)
        grain(img, WOOD2, (48, 28, 16, 255), 3)
        d.rectangle([0, 0, 31, 31], outline=BRASS)

    def brass(img, d):
        fill(img, BRASS)
        for i in range(0, 32, 4):
            d.line([i, 0, i, 31], fill=GOLD)
        d.rectangle([0, 0, 31, 31], outline=GOLD2)

    def white(img, d):
        fill(img, (248, 246, 240, 255))
        for y in range(32):
            for x in range(32):
                if (x + y) % 7 == 0:
                    img.putpixel((x, y), (236, 232, 224, 255))

    def duel_felt(img, d):
        fill(img, (18, 92, 64, 255))
        d.ellipse([6, 6, 25, 25], outline=GOLD, width=2)
        d.ellipse([12, 12, 19, 19], outline=CYAN)

    def obsidian_gold(img, d):
        fill(img, (14, 12, 22, 255))
        grain(img, (14, 12, 22, 255), (28, 24, 40, 255), 5)
        d.rectangle([0, 0, 31, 2], fill=GOLD)
        d.rectangle([0, 29, 31, 31], fill=GOLD)
        d.rectangle([0, 0, 2, 31], fill=BRASS)
        d.rectangle([29, 0, 31, 31], fill=BRASS)

    def projector_pad(img, d):
        fill(img, (16, 22, 40, 255))
        d.ellipse([4, 4, 27, 27], outline=PURPLE, width=2)
        d.ellipse([10, 10, 21, 21], fill=CYAN)

    def showcase_glass(img, d):
        fill(img, (120, 196, 214, 140))
        d.line([2, 28, 28, 2], fill=(220, 244, 255, 180), width=2)
        d.rectangle([0, 0, 31, 31], outline=(180, 230, 240, 200))

    def arena_floor(img, d):
        fill(img, (22, 24, 34, 255))
        d.rectangle([2, 2, 29, 29], outline=(48, 52, 68, 255))
        d.line([0, 16, 31, 16], fill=GOLD)
        d.line([16, 0, 16, 31], fill=BRASS)

    def arena_carpet(img, d):
        fill(img, (148, 28, 42, 255))
        for y in range(0, 32, 4):
            d.line([0, y, 31, y], fill=(112, 18, 30, 255))
        d.rectangle([0, 0, 31, 31], outline=GOLD)

    def arena_wall(img, d):
        fill(img, (18, 18, 26, 255))
        d.rectangle([3, 3, 28, 28], outline=BRASS)
        d.rectangle([8, 8, 23, 23], outline=GOLD)

    def arena_pillar(img, d):
        fill(img, BRASS)
        d.rectangle([6, 0, 25, 31], fill=GOLD)
        d.rectangle([10, 0, 21, 31], fill=GOLD2)

    def arena_bleacher(img, d):
        fill(img, (36, 52, 108, 255))
        d.rectangle([0, 20, 31, 31], fill=(24, 34, 72, 255))
        d.rectangle([0, 10, 31, 19], fill=(42, 60, 120, 255))
        d.line([0, 10, 31, 10], fill=GOLD)
        d.line([0, 20, 31, 20], fill=GOLD)

    def arena_rail(img, d):
        fill(img, (120, 196, 214, 120))
        d.rectangle([0, 0, 31, 4], fill=GOLD)
        d.rectangle([0, 27, 31, 31], fill=GOLD)
        d.line([4, 6, 27, 25], fill=(220, 244, 255, 160))

    def arena_trim(img, d):
        fill(img, GOLD)
        d.rectangle([0, 12, 31, 19], fill=GOLD2)
        d.rectangle([0, 0, 31, 31], outline=BRASS)

    def jumbo_frame(img, d):
        fill(img, (12, 12, 18, 255))
        d.rectangle([2, 2, 29, 29], outline=GOLD, width=2)
        d.rectangle([6, 6, 25, 25], outline=BRASS)

    def jumbo_core(img, d):
        fill(img, (28, 24, 16, 255))
        d.rectangle([3, 3, 28, 28], fill=(18, 42, 58, 255), outline=CYAN)
        d.polygon([(16, 8), (24, 16), (16, 24), (8, 16)], fill=GOLD2)

    painters = {
        "walnut": walnut,
        "dark_oak": dark_oak,
        "brass": brass,
        "white": white,
        "duel_felt": duel_felt,
        "obsidian_gold": obsidian_gold,
        "projector_pad": projector_pad,
        "showcase_glass": showcase_glass,
        "arena_floor_tile": arena_floor,
        "arena_carpet": arena_carpet,
        "arena_wall_panel": arena_wall,
        "arena_pillar": arena_pillar,
        "arena_bleacher": arena_bleacher,
        "arena_rail_glass": arena_rail,
        "arena_trim_gold": arena_trim,
        "arena_jumbotron_frame": jumbo_frame,
        "arena_jumbotron_core": jumbo_core,
    }
    for name, painter in painters.items():
        save_block(name, painter)

    # Animated strips: 32x256 (8 frames)
    holo = Image.new("RGBA", (32, 256), (0, 0, 0, 0))
    light = Image.new("RGBA", (32, 256), (0, 0, 0, 0))
    for frame in range(8):
        tile = Image.new("RGBA", (32, 32), (16, 28, 48, 255))
        d = ImageDraw.Draw(tile)
        shift = frame * 4
        d.rectangle([0, 0, 31, 31], outline=CYAN)
        d.ellipse([4, 4, 27, 27], outline=GOLD)
        d.line([0, (shift) % 32, 31, (shift + 12) % 32], fill=CYAN, width=2)
        holo.paste(tile, (0, frame * 32))

        strip = Image.new("RGBA", (32, 32), (18, 48, 62, 255))
        sd = ImageDraw.Draw(strip)
        glow = 140 + frame * 12
        sd.rectangle([0, 10, 31, 21], fill=(min(255, glow), 230, 236, 255))
        sd.rectangle([0, 0, 31, 31], outline=GOLD)
        light.paste(strip, (0, frame * 32))
    holo.save(BLOCK_TEX / "holo_pad.png")
    light.save(BLOCK_TEX / "arena_light_strip.png")
    (BLOCK_TEX / "holo_pad.png.mcmeta").write_text(json.dumps({"animation": {"frametime": 3, "interpolate": True}}, indent=2) + "\n")
    (BLOCK_TEX / "arena_light_strip.png.mcmeta").write_text(json.dumps({"animation": {"frametime": 2, "interpolate": True}}, indent=2) + "\n")


def cube(frm, to, tex, faces=None):
    faces = faces or ["north", "south", "east", "west", "up", "down"]
    return {
        "from": frm,
        "to": to,
        "faces": {face: {"texture": tex} for face in faces},
    }


def write_json(path: Path, doc):
    path.write_text(json.dumps(doc, indent=2) + "\n")


HANDHELD_DISPLAY = {
    "thirdperson_righthand": {"rotation": [0, -90, 55], "translation": [0, 4.0, 0.5], "scale": [0.85, 0.85, 0.85]},
    "thirdperson_lefthand": {"rotation": [0, 90, -55], "translation": [0, 4.0, 0.5], "scale": [0.85, 0.85, 0.85]},
    "firstperson_righthand": {"rotation": [0, -90, 25], "translation": [1.13, 3.2, 1.13], "scale": [0.68, 0.68, 0.68]},
    "firstperson_lefthand": {"rotation": [0, 90, -25], "translation": [1.13, 3.2, 1.13], "scale": [0.68, 0.68, 0.68]},
    "gui": {"rotation": [30, 225, 0], "translation": [0, 1.5, 0], "scale": [0.72, 0.72, 0.72]},
    "ground": {"translation": [0, 3, 0], "scale": [0.35, 0.35, 0.35]},
    "fixed": {"rotation": [0, 180, 0], "scale": [0.7, 0.7, 0.7]},
    "head": {"translation": [0, 14.5, 0], "scale": [1.1, 1.1, 1.1]},
}

BLOCK_ITEM_DISPLAY = {
    "thirdperson_righthand": {"rotation": [75, 45, 0], "translation": [0, 2.5, 0], "scale": [0.375, 0.375, 0.375]},
    "thirdperson_lefthand": {"rotation": [75, 45, 0], "translation": [0, 2.5, 0], "scale": [0.375, 0.375, 0.375]},
    "firstperson_righthand": {"rotation": [0, 45, 0], "translation": [0, 2.2, 0], "scale": [0.40, 0.40, 0.40]},
    "firstperson_lefthand": {"rotation": [0, 225, 0], "translation": [0, 2.2, 0], "scale": [0.40, 0.40, 0.40]},
    "gui": {"rotation": [30, 225, 0], "scale": [0.625, 0.625, 0.625]},
    "ground": {"translation": [0, 3, 0], "scale": [0.25, 0.25, 0.25]},
    "fixed": {"scale": [0.5, 0.5, 0.5]},
}

CARD_DISPLAY = {
    "thirdperson_righthand": {"rotation": [0, 20, 8], "translation": [0, 3.2, 1.2], "scale": [0.62, 0.62, 0.62]},
    "thirdperson_lefthand": {"rotation": [0, -20, -8], "translation": [0, 3.2, 1.2], "scale": [0.62, 0.62, 0.62]},
    "firstperson_righthand": {"rotation": [8, -18, 6], "translation": [1.8, 3.4, -0.4], "scale": [0.78, 0.78, 0.78]},
    "firstperson_lefthand": {"rotation": [8, 18, -6], "translation": [-1.8, 3.4, -0.4], "scale": [0.78, 0.78, 0.78]},
    "ground": {"translation": [0, 4.0, 0], "scale": [0.58, 0.58, 0.58]},
    "gui": {"rotation": [0, 0, 0], "translation": [0, 0, 0], "scale": [1.05, 1.05, 1.05]},
    "fixed": {"rotation": [0, 180, 0], "translation": [0, 0, -0.4], "scale": [1.0, 1.0, 1.0]},
}


def tool_model(name, kind):
    tex = f"fatgoats:item/{name}"
    elements = []
    if kind == "staff":
        elements = [
            cube([7, 0, 7], [9, 12, 9], "#tex"),
            cube([6, 11, 6], [10, 13, 10], "#tex"),
            cube([5, 13, 7], [11, 16, 9], "#tex"),
        ]
    elif kind == "pack":
        elements = [
            cube([5, 1, 6], [11, 15, 10], "#tex"),
            cube([5.5, 12, 5.8], [10.5, 14.5, 10.2], "#tex"),
        ]
    elif kind == "book":
        elements = [
            cube([3, 2, 6], [13, 14, 10], "#tex"),
            cube([3, 2, 5.6], [4.2, 14, 10.4], "#tex"),
        ]
    elif kind == "slab":
        elements = [
            cube([5, 1, 7], [11, 15, 9], "#tex"),
            cube([4.6, 0.6, 6.6], [11.4, 15.4, 9.4], "#tex"),
        ]
    elif kind == "spray":
        elements = [
            cube([6, 1, 6], [10, 11, 10], "#tex"),
            cube([7, 11, 7], [9, 14, 9], "#tex"),
            cube([9, 12, 7.4], [13, 13.2, 8.6], "#tex"),
        ]
    elif kind == "pouch":
        elements = [
            cube([5, 2, 5], [11, 12, 11], "#tex"),
            cube([6, 12, 6], [10, 14, 10], "#tex"),
        ]
    elif kind == "bell":
        elements = [
            cube([6, 4, 6], [10, 10, 10], "#tex"),
            cube([5, 3, 5], [11, 5, 11], "#tex"),
            cube([7.2, 10, 7.2], [8.8, 13, 8.8], "#tex"),
        ]
    elif kind == "ticket":
        elements = [cube([3, 5, 7.4], [13, 11, 8.6], "#tex")]
    elif kind == "sleeve":
        elements = [cube([5, 1, 7.2], [11, 15, 8.8], "#tex")]
    elif kind == "crown":
        elements = [
            cube([4, 6, 6], [12, 9, 10], "#tex"),
            cube([4, 9, 7], [6, 13, 9], "#tex"),
            cube([10, 9, 7], [12, 13, 9], "#tex"),
            cube([7, 9, 7], [9, 14, 9], "#tex"),
        ]
    elif kind == "drone":
        elements = [
            cube([6, 6, 6], [10, 10, 10], "#tex"),
            cube([2, 7.2, 7.2], [6, 8.8, 8.8], "#tex"),
            cube([10, 7.2, 7.2], [14, 8.8, 8.8], "#tex"),
        ]
    else:
        elements = [
            cube([7, 1, 7], [9, 12, 9], "#tex"),
            cube([5, 11, 6], [11, 15, 10], "#tex"),
        ]
    return {
        "textures": {"tex": tex, "particle": tex},
        "elements": elements,
        "display": HANDHELD_DISPLAY,
        "gui_light": "front",
    }


def mini_block_item(name, tall=False):
    tex = f"fatgoats:item/{name}"
    h = 14 if tall else 10
    return {
        "textures": {"tex": tex, "gold": "fatgoats:block/brass", "dark": "fatgoats:block/obsidian_gold", "particle": tex},
        "elements": [
            cube([1, 0, 1], [15, 2, 15], "#dark"),
            cube([2, 2, 2], [14, h, 14], "#tex"),
            cube([1.5, h, 1.5], [14.5, h + 1.4, 14.5], "#gold"),
            cube([6, h + 1.4, 6], [10, h + 3.2, 10], "#gold"),
        ],
        "display": BLOCK_ITEM_DISPLAY,
        "gui_light": "side",
    }


BLOCK_ITEMS = {
    "appraisal_desk", "auction_podium", "booster_rack", "bounty_board", "card_display_stand",
    "card_glass_case", "card_hologram_projector", "card_multi_case", "card_slab_display",
    "card_vault", "card_wall_display", "claw_machine", "deck_portal", "display_binder",
    "duel_arena", "foil_chamber", "fusion_anvil", "gacha_machine", "hall_of_fame",
    "holo_dummy", "pack_cannon", "pack_ripper", "photo_booth", "prestige_shrine",
    "prize_wheel", "showcase_ring", "streak_kiosk", "summon_altar", "tournament_board",
    "trade_table", "vending_stand", "walkout_gate", "duel_stadium_kit",
}

TOOL_KINDS = {
    "trading_card_book": "book",
    "admin_book": "book",
    "booster_pack": "pack",
    "god_pack": "pack",
    "chaos_pack": "pack",
    "card_slab": "slab",
    "golden_slab": "slab",
    "card_restorer": "tool",
    "foil_spray": "spray",
    "shard_pouch": "pouch",
    "merchant_bell": "bell",
    "card_magnet": "tool",
    "party_popper": "tool",
    "card_cracker": "tool",
    "card_sleeve": "sleeve",
    "card_duplicator": "tool",
    "trade_scroll": "ticket",
    "astral_crown": "crown",
    "airdrop_flare": "tool",
    "scratch_ticket": "ticket",
    "meteor_beacon": "tool",
    "card_drone": "drone",
}


def gen_item_models():
    for name, kind in TOOL_KINDS.items():
        write_json(ITEM_MODELS / f"{name}.json", tool_model(name, kind))

    # Relic staff stays hidden in third person because RelicStaffRenderer draws it.
    staff = tool_model("relic_staff", "staff")
    staff["display"]["thirdperson_righthand"] = {"scale": [0, 0, 0]}
    staff["display"]["thirdperson_lefthand"] = {"scale": [0, 0, 0]}
    write_json(ITEM_MODELS / "relic_staff.json", staff)

    for name in BLOCK_ITEMS:
        write_json(ITEM_MODELS / f"{name}.json", mini_block_item(name, tall=name in {
            "gacha_machine", "vending_stand", "claw_machine", "card_vault", "photo_booth", "summon_altar"
        }))

    for path in ITEM_MODELS.glob("card_*.json"):
        if path.stem in {"card_cracker", "card_display_stand", "card_drone", "card_duplicator",
                         "card_glass_case", "card_hologram_projector", "card_magnet", "card_multi_case",
                         "card_restorer", "card_slab", "card_slab_display", "card_sleeve",
                         "card_vault", "card_wall_display"}:
            continue
        doc = json.loads(path.read_text())
        if doc.get("parent") == "builtin/entity":
            doc["display"] = CARD_DISPLAY
            doc["gui_light"] = "front"
            write_json(path, doc)

    # Arena block items keep parenting the remade block models, with new hand transforms.
    for name in [
        "arena_floor_tile", "arena_carpet", "arena_wall_panel", "arena_pillar", "arena_light_strip",
        "arena_bleacher", "arena_rail_glass", "arena_trim_gold", "arena_jumbotron_frame",
        "arena_jumbotron_core", "coliseum_part", "eclipse_arena",
    ]:
        parent = f"fatgoats:block/{'duel_arena' if name == 'eclipse_arena' else name}"
        write_json(ITEM_MODELS / f"{name}.json", {"parent": parent, "display": BLOCK_ITEM_DISPLAY})


def block_model(textures, elements):
    return {"parent": "minecraft:block/block", "textures": textures, "elements": elements}


def gen_block_models():
    # Fusion anvil: stepped obsidian base, brass horn, cyan strike plate.
    write_json(BLOCK_MODELS / "fusion_anvil.json", block_model(
        {
            "particle": "fatgoats:block/obsidian_gold",
            "base": "fatgoats:block/obsidian_gold",
            "gold": "fatgoats:block/brass",
            "felt": "fatgoats:block/duel_felt",
            "lamp": "fatgoats:block/arena_light_strip",
        },
        [
            cube([1, 0, 1], [15, 3, 15], "#base"),
            cube([3, 3, 3], [13, 7, 13], "#base"),
            cube([2, 7, 4], [14, 10, 12], "#gold"),
            cube([0, 8, 6], [3, 11, 10], "#gold"),
            cube([13, 8, 6], [16, 11, 10], "#gold"),
            cube([5, 10, 5], [11, 11, 11], "#felt"),
            cube([6, 11, 6], [10, 12, 10], "#lamp"),
        ],
    ))

    # Arena pieces: distinctive silhouettes, still occupying their block space.
    write_json(BLOCK_MODELS / "arena_floor_tile.json", block_model(
        {"particle": "fatgoats:block/arena_floor_tile", "all": "fatgoats:block/arena_floor_tile", "gold": "fatgoats:block/arena_trim_gold"},
        [cube([0, 0, 0], [16, 15, 16], "#all"), cube([0, 15, 0], [16, 16, 16], "#gold")],
    ))
    write_json(BLOCK_MODELS / "arena_carpet.json", block_model(
        {"particle": "fatgoats:block/arena_carpet", "all": "fatgoats:block/arena_carpet", "gold": "fatgoats:block/arena_trim_gold"},
        [cube([0, 0, 0], [16, 1, 16], "#all"), cube([0, 1, 0], [16, 1.4, 16], "#gold")],
    ))
    write_json(BLOCK_MODELS / "arena_wall_panel.json", block_model(
        {"particle": "fatgoats:block/arena_wall_panel", "all": "fatgoats:block/arena_wall_panel", "gold": "fatgoats:block/brass"},
        [cube([0, 0, 0], [16, 16, 16], "#all"), cube([1, 1, 0], [15, 15, 0.4], "#gold"), cube([1, 1, 15.6], [15, 15, 16], "#gold")],
    ))
    write_json(BLOCK_MODELS / "arena_pillar.json", block_model(
        {"particle": "fatgoats:block/arena_pillar", "all": "fatgoats:block/arena_pillar", "gold": "fatgoats:block/arena_trim_gold"},
        [cube([3, 0, 3], [13, 16, 13], "#all"), cube([2, 0, 2], [14, 2, 14], "#gold"), cube([2, 14, 2], [14, 16, 14], "#gold")],
    ))
    write_json(BLOCK_MODELS / "arena_light_strip.json", block_model(
        {"particle": "fatgoats:block/arena_light_strip", "all": "fatgoats:block/arena_light_strip", "gold": "fatgoats:block/brass"},
        [cube([0, 6, 0], [16, 10, 16], "#all"), cube([0, 5, 0], [16, 6, 16], "#gold"), cube([0, 10, 0], [16, 11, 16], "#gold")],
    ))
    write_json(BLOCK_MODELS / "arena_bleacher.json", block_model(
        {"particle": "fatgoats:block/arena_bleacher", "all": "fatgoats:block/arena_bleacher", "gold": "fatgoats:block/arena_trim_gold"},
        [cube([0, 0, 8], [16, 8, 16], "#all"), cube([0, 8, 0], [16, 16, 8], "#all"), cube([0, 7.6, 7.6], [16, 8.4, 8.4], "#gold")],
    ))
    write_json(BLOCK_MODELS / "arena_rail_glass.json", block_model(
        {"particle": "fatgoats:block/arena_rail_glass", "all": "fatgoats:block/arena_rail_glass", "gold": "fatgoats:block/arena_trim_gold"},
        [cube([0, 0, 7], [16, 2, 9], "#gold"), cube([0, 2, 7.4], [16, 16, 8.6], "#all"), cube([0, 15, 7], [16, 16, 9], "#gold")],
    ))
    write_json(BLOCK_MODELS / "arena_trim_gold.json", block_model(
        {"particle": "fatgoats:block/arena_trim_gold", "all": "fatgoats:block/arena_trim_gold"},
        [cube([0, 0, 0], [16, 16, 16], "#all")],
    ))
    write_json(BLOCK_MODELS / "arena_jumbotron_frame.json", block_model(
        {"particle": "fatgoats:block/arena_jumbotron_frame", "all": "fatgoats:block/arena_jumbotron_frame", "gold": "fatgoats:block/brass"},
        [cube([0, 0, 0], [16, 16, 16], "#all"), cube([1, 1, 0], [15, 15, 0.5], "#gold")],
    ))
    write_json(BLOCK_MODELS / "arena_jumbotron_core.json", block_model(
        {"particle": "fatgoats:block/arena_jumbotron_core", "all": "fatgoats:block/arena_jumbotron_core", "lamp": "fatgoats:block/arena_light_strip"},
        [cube([0, 0, 0], [16, 16, 16], "#all"), cube([2, 2, 0], [14, 14, 0.4], "#lamp")],
    ))

    # Duel table: remade felt, gold rim, cyan lamps.
    write_json(BLOCK_MODELS / "duel_arena.json", block_model(
        {
            "particle": "fatgoats:block/obsidian_gold",
            "frame": "fatgoats:block/obsidian_gold",
            "rim": "fatgoats:block/arena_trim_gold",
            "trim": "fatgoats:block/brass",
            "pad": "fatgoats:block/holo_pad",
            "light": "fatgoats:block/arena_light_strip",
            "deck": "fatgoats:block/duel_felt",
            "rail": "fatgoats:block/arena_wall_panel",
        },
        [
            cube([0, 0, 0], [16, 2, 16], "#frame"),
            cube([1, 2, 1], [15, 10, 15], "#rail"),
            cube([0.5, 10, 0.5], [15.5, 11.2, 15.5], "#rim"),
            cube([2, 11.2, 2], [14, 12, 14], "#deck"),
            cube([6.5, 12, 6.5], [9.5, 12.4, 9.5], "#pad"),
            cube([1, 11.2, 1], [3, 13, 3], "#light"),
            cube([13, 11.2, 1], [15, 13, 3], "#light"),
            cube([1, 11.2, 13], [3, 13, 15], "#light"),
            cube([13, 11.2, 13], [15, 13, 15], "#light"),
        ],
    ))


def main():
    gen_icons()
    gen_block_textures()
    gen_item_models()
    gen_block_models()
    print("Remade item icons, block textures, 3D item models, and placed block models.")
    print("Card face textures were left untouched.")


if __name__ == "__main__":
    main()
