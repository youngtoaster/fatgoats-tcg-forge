#!/usr/bin/env python3
"""Generate recipes, tags, advancements, and refreshed item/block textures.

Card FACE textures under assets/fatgoats/textures/card are never touched.
"""
from __future__ import annotations

import json
from pathlib import Path

from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / "src/main/resources/assets/fatgoats"
DATA = ROOT / "src/main/resources/data"
RECIPES = DATA / "fatgoats/recipes"
ADV = DATA / "fatgoats/advancements/recipes"
TAGS = DATA / "minecraft/tags/blocks"

# Reward-only / creative-only items stay uncraftable.
SKIP_RECIPES = {
    "god_pack", "chaos_pack", "golden_slab", "foil_spray", "astral_crown",
    "admin_book", "card_merchant_spawn_egg", "card_donovan",
}

STATION_CORE = {
    "claw_machine": "minecraft:iron_bars",
    "prize_wheel": "minecraft:gold_block",
    "trade_table": "minecraft:emerald",
    "card_vault": "minecraft:iron_block",
    "foil_chamber": "minecraft:amethyst_block",
    "auction_podium": "minecraft:bell",
    "holo_dummy": "minecraft:armor_stand",
    "booster_rack": "minecraft:chest",
    "appraisal_desk": "minecraft:spyglass",
    "pack_ripper": "minecraft:shears",
    "summon_altar": "minecraft:crying_obsidian",
    "tournament_board": "minecraft:target",
    "deck_portal": "minecraft:ender_pearl",
    "bounty_board": "minecraft:oak_sign",
    "prestige_shrine": "minecraft:amethyst_cluster",
    "pack_cannon": "minecraft:tnt",
    "showcase_ring": "minecraft:end_rod",
    "walkout_gate": "minecraft:firework_rocket",
    "streak_kiosk": "minecraft:clock",
    "photo_booth": "minecraft:glass_pane",
    "duel_stadium_kit": "fatgoats:duel_arena",
}

TOOL_RECIPES = {
    "card_restorer": [("minecraft:honey_bottle",), ("minecraft:gold_nugget",), ("minecraft:glass_bottle",)],
    "shard_pouch": [("minecraft:leather",), ("minecraft:amethyst_shard",), ("minecraft:gold_nugget",)],
    "merchant_bell": [("minecraft:bell",), ("minecraft:emerald",), ("minecraft:gold_ingot",)],
    "card_magnet": [("minecraft:iron_ingot",), ("minecraft:redstone",), ("minecraft:gold_nugget",)],
    "party_popper": [("minecraft:paper",), ("minecraft:gunpowder",), ("minecraft:gold_nugget",)],
    "card_cracker": [("minecraft:iron_ingot",), ("minecraft:iron_ingot",), ("minecraft:stick",)],
    "card_sleeve": [("minecraft:paper",), ("minecraft:glass_pane",), ("minecraft:paper",)],
    "card_duplicator": [("minecraft:tnt",), ("minecraft:gold_ingot",), ("fatgoats:booster_pack",)],
    "relic_staff": [("minecraft:gold_ingot",), ("minecraft:amethyst_shard",), ("minecraft:blaze_rod",)],
    "trade_scroll": [("minecraft:paper",), ("minecraft:emerald",), ("minecraft:ink_sac",)],
    "airdrop_flare": [("minecraft:firework_rocket",), ("minecraft:gold_nugget",), ("minecraft:paper",)],
    "scratch_ticket": [("minecraft:paper",), ("minecraft:gold_nugget",), ("minecraft:paper",)],
    "meteor_beacon": [("minecraft:nether_star",), ("minecraft:gold_block",), ("minecraft:amethyst_shard",)],
    "card_drone": [("minecraft:phantom_membrane",), ("minecraft:gold_ingot",), ("minecraft:ender_eye",)],
}

ARENA_BATCH = {
    "arena_floor_tile": ("minecraft:polished_deepslate", 8),
    "arena_carpet": ("minecraft:red_carpet", 8),
    "arena_wall_panel": ("minecraft:blackstone", 8),
    "arena_pillar": ("minecraft:gold_block", 4),
    "arena_light_strip": ("minecraft:sea_lantern", 4),
    "arena_bleacher": ("minecraft:spruce_stairs", 8),
    "arena_rail_glass": ("minecraft:glass", 8),
    "arena_trim_gold": ("minecraft:gold_ingot", 8),
    "arena_jumbotron_frame": ("minecraft:iron_block", 4),
    "arena_jumbotron_core": ("minecraft:observer", 1),
}

PICKAXE = [
    "vending_stand", "fusion_anvil", "gacha_machine", "claw_machine", "prize_wheel",
    "card_vault", "foil_chamber", "holo_dummy", "pack_ripper", "summon_altar",
    "tournament_board", "deck_portal", "prestige_shrine", "pack_cannon", "showcase_ring",
    "walkout_gate", "streak_kiosk", "photo_booth", "duel_arena", "eclipse_arena",
    "hall_of_fame", "card_hologram_projector", "arena_floor_tile", "arena_wall_panel",
    "arena_pillar", "arena_light_strip", "arena_rail_glass", "arena_trim_gold",
    "arena_jumbotron_frame", "arena_jumbotron_core", "coliseum_part",
]
AXE = [
    "card_display_stand", "card_wall_display", "card_glass_case", "card_slab_display",
    "card_multi_case", "display_binder", "trade_table", "auction_podium", "booster_rack",
    "appraisal_desk", "bounty_board", "arena_bleacher",
]
HOE = ["arena_carpet"]

PALETTE = {
    "navy": (14, 18, 36, 255),
    "ink": (8, 10, 20, 255),
    "gold": (232, 184, 74, 255),
    "gold2": (255, 222, 142, 255),
    "teal": (78, 214, 206, 255),
    "pink": (240, 140, 232, 255),
    "red": (224, 82, 82, 255),
    "cream": (248, 244, 234, 255),
    "wood": (122, 78, 42, 255),
    "wood2": (168, 112, 62, 255),
}


def write_json(path: Path, doc) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(doc, indent=2) + "\n")


def shapeless(result: str, ingredients: list[str], count: int = 1) -> dict:
    return {
        "type": "minecraft:crafting_shapeless",
        "ingredients": [{"item": i} for i in ingredients],
        "result": {"item": f"fatgoats:{result}", "count": count},
    }


def station_recipe(result: str, core: str) -> dict:
    return {
        "type": "minecraft:crafting_shaped",
        "pattern": ["gXg", "IBI", "III"],
        "key": {
            "g": {"item": "minecraft:gold_ingot"},
            "X": {"item": core} if not core.startswith("#") else {"tag": core[1:]},
            "I": {"item": "minecraft:iron_ingot"},
            "B": {"item": "fatgoats:booster_pack"},
        },
        "result": {"item": f"fatgoats:{result}"},
    }


def advancement(recipe_id: str, icon: str) -> dict:
    return {
        "parent": "minecraft:recipes/root",
        "criteria": {
            "has_booster_pack": {
                "trigger": "minecraft:inventory_changed",
                "conditions": {"items": [{"items": ["fatgoats:booster_pack"]}]},
            },
            "has_the_recipe": {
                "trigger": "minecraft:recipe_unlocked",
                "conditions": {"recipe": recipe_id},
            },
        },
        "requirements": [["has_booster_pack", "has_the_recipe"]],
        "rewards": {"recipes": [recipe_id]},
    }


def px(draw: ImageDraw.ImageDraw, x, y, c, s=1):
    draw.rectangle([x, y, x + s - 1, y + s - 1], fill=c)


def new_icon() -> tuple[Image.Image, ImageDraw.ImageDraw]:
    img = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    return img, ImageDraw.Draw(img)


def frame(draw, color=PALETTE["gold"]):
    draw.rectangle([2, 2, 29, 29], outline=color)
    draw.rectangle([3, 3, 28, 28], outline=PALETTE["navy"])


def save_icon(name: str, painter) -> None:
    img, draw = new_icon()
    painter(draw)
    img.save(ASSETS / "textures/item" / f"{name}.png")


def paint_pack(draw, body, band):
    draw.rounded_rectangle([7, 3, 24, 28], radius=2, fill=body, outline=PALETTE["gold"])
    draw.rectangle([7, 12, 24, 18], fill=band)
    draw.rectangle([11, 14, 20, 16], fill=PALETTE["gold2"])
    px(draw, 9, 6, PALETTE["gold2"])
    px(draw, 22, 25, PALETTE["teal"])


def paint_book(draw):
    draw.rounded_rectangle([6, 4, 25, 28], radius=2, fill=(92, 28, 36, 255), outline=PALETTE["gold"])
    draw.rectangle([8, 6, 23, 26], fill=(48, 16, 28, 255))
    draw.polygon([(16, 10), (20, 16), (16, 22), (12, 16)], fill=PALETTE["gold"])
    px(draw, 15, 15, PALETTE["gold2"], 2)


def paint_slab(draw, gold=False):
    c = PALETTE["gold"] if gold else (180, 210, 230, 255)
    draw.rounded_rectangle([8, 3, 23, 28], radius=2, fill=(30, 40, 58, 255), outline=c)
    draw.rectangle([10, 8, 21, 24], fill=(18, 24, 40, 255), outline=PALETTE["teal"])
    draw.rectangle([11, 5, 20, 7], fill=c)


def paint_tool(draw, head, shaft=PALETTE["wood2"]):
    draw.rectangle([14, 8, 17, 28], fill=shaft)
    draw.polygon([(8, 10), (16, 3), (24, 10), (16, 14)], fill=head)
    px(draw, 15, 6, PALETTE["gold2"], 2)


def paint_machine(draw, body, accent):
    draw.rounded_rectangle([5, 4, 26, 28], radius=2, fill=body, outline=PALETTE["gold"])
    draw.rectangle([8, 8, 23, 18], fill=PALETTE["ink"], outline=accent)
    draw.rectangle([10, 21, 21, 25], fill=accent)
    px(draw, 22, 6, PALETTE["gold2"])


def paint_block_icon(draw, a, b):
    draw.polygon([(16, 4), (28, 10), (16, 16), (4, 10)], fill=a)
    draw.polygon([(4, 10), (16, 16), (16, 28), (4, 22)], fill=b)
    draw.polygon([(28, 10), (16, 16), (16, 28), (28, 22)], fill=tuple(max(0, v - 28) if i < 3 else v for i, v in enumerate(b)))


ITEM_PAINTERS = {}


def register_painters():
    ITEM_PAINTERS["trading_card_book"] = paint_book
    ITEM_PAINTERS["admin_book"] = lambda d: (paint_book(d), d.rectangle([10, 18, 21, 21], fill=PALETTE["gold"]))
    ITEM_PAINTERS["booster_pack"] = lambda d: paint_pack(d, (36, 92, 168, 255), (18, 48, 110, 255))
    ITEM_PAINTERS["god_pack"] = lambda d: paint_pack(d, (168, 132, 36, 255), (110, 78, 18, 255))
    ITEM_PAINTERS["chaos_pack"] = lambda d: paint_pack(d, (132, 42, 148, 255), (78, 18, 96, 255))
    ITEM_PAINTERS["card_slab"] = lambda d: paint_slab(d, False)
    ITEM_PAINTERS["golden_slab"] = lambda d: paint_slab(d, True)
    ITEM_PAINTERS["card_restorer"] = lambda d: paint_tool(d, PALETTE["teal"])
    ITEM_PAINTERS["foil_spray"] = lambda d: paint_tool(d, PALETTE["pink"], PALETTE["gold"])
    ITEM_PAINTERS["shard_pouch"] = lambda d: (
        d.polygon([(8, 12), (16, 6), (24, 12), (22, 26), (10, 26)], fill=(92, 58, 36, 255), outline=PALETTE["gold"]),
        d.polygon([(16, 14), (19, 18), (16, 22), (13, 18)], fill=PALETTE["teal"]),
    )
    ITEM_PAINTERS["merchant_bell"] = lambda d: (
        d.ellipse([9, 8, 22, 22], fill=PALETTE["gold"], outline=PALETTE["gold2"]),
        d.rectangle([14, 21, 17, 26], fill=PALETTE["wood"]),
        d.rectangle([12, 26, 19, 28], fill=PALETTE["gold"]),
    )
    ITEM_PAINTERS["card_magnet"] = lambda d: (
        d.arc([7, 7, 24, 26], 200, 340, fill=PALETTE["red"], width=4),
        d.rectangle([7, 16, 11, 24], fill=PALETTE["cream"]),
        d.rectangle([20, 16, 24, 24], fill=PALETTE["cream"]),
    )
    ITEM_PAINTERS["party_popper"] = lambda d: paint_tool(d, PALETTE["pink"], PALETTE["gold"])
    ITEM_PAINTERS["card_cracker"] = lambda d: paint_tool(d, (180, 188, 204, 255))
    ITEM_PAINTERS["card_sleeve"] = lambda d: (
        d.rounded_rectangle([8, 4, 23, 28], radius=2, outline=PALETTE["teal"], fill=(40, 70, 90, 180)),
        d.rectangle([11, 8, 20, 24], outline=PALETTE["gold"]),
    )
    ITEM_PAINTERS["card_duplicator"] = lambda d: paint_machine(d, (92, 28, 36, 255), PALETTE["gold"])
    ITEM_PAINTERS["relic_staff"] = lambda d: (
        d.rectangle([14, 8, 17, 29], fill=PALETTE["wood2"]),
        d.polygon([(16, 2), (24, 10), (16, 16), (8, 10)], fill=PALETTE["gold"], outline=PALETTE["gold2"]),
        d.ellipse([13, 7, 19, 13], fill=PALETTE["teal"]),
    )
    ITEM_PAINTERS["trade_scroll"] = lambda d: (
        d.rounded_rectangle([7, 6, 24, 26], radius=3, fill=(232, 214, 168, 255), outline=PALETTE["gold"]),
        d.line([11, 12, 20, 12], fill=PALETTE["navy"]),
        d.line([11, 16, 20, 16], fill=PALETTE["navy"]),
        d.line([11, 20, 17, 20], fill=PALETTE["navy"]),
    )
    ITEM_PAINTERS["astral_crown"] = lambda d: (
        d.polygon([(6, 20), (10, 8), (16, 16), (22, 8), (26, 20), (6, 20)], fill=PALETTE["gold"], outline=PALETTE["gold2"]),
        d.rectangle([6, 20, 26, 24], fill=PALETTE["gold"]),
        px(d, 15, 11, PALETTE["pink"], 2),
    )
    ITEM_PAINTERS["airdrop_flare"] = lambda d: paint_tool(d, PALETTE["red"], PALETTE["gold"])
    ITEM_PAINTERS["scratch_ticket"] = lambda d: (
        d.rounded_rectangle([5, 8, 26, 24], radius=2, fill=(48, 92, 72, 255), outline=PALETTE["gold"]),
        d.rectangle([8, 12, 23, 20], fill=PALETTE["gold2"]),
    )
    ITEM_PAINTERS["meteor_beacon"] = lambda d: (
        d.polygon([(16, 3), (26, 18), (16, 28), (6, 18)], fill=PALETTE["pink"], outline=PALETTE["gold"]),
        d.ellipse([12, 12, 20, 20], fill=PALETTE["gold2"]),
    )
    ITEM_PAINTERS["card_drone"] = lambda d: (
        d.ellipse([10, 10, 22, 22], fill=PALETTE["teal"], outline=PALETTE["gold"]),
        d.line([4, 16, 10, 16], fill=PALETTE["gold"], width=2),
        d.line([22, 16, 28, 16], fill=PALETTE["gold"], width=2),
        d.line([16, 4, 16, 10], fill=PALETTE["gold"], width=2),
    )
    ITEM_PAINTERS["duel_stadium_kit"] = lambda d: paint_machine(d, (48, 28, 78, 255), PALETTE["gold"])
    ITEM_PAINTERS["duel_arena"] = lambda d: paint_block_icon(d, (36, 110, 72, 255), (24, 78, 52, 255))
    machines = {
        "vending_stand": ((148, 42, 48, 255), PALETTE["gold"]),
        "fusion_anvil": ((72, 48, 96, 255), PALETTE["pink"]),
        "gacha_machine": ((168, 48, 64, 255), PALETTE["teal"]),
        "hall_of_fame": ((28, 28, 36, 255), PALETTE["gold"]),
        "claw_machine": ((168, 72, 128, 255), PALETTE["teal"]),
        "prize_wheel": ((168, 132, 36, 255), PALETTE["red"]),
        "trade_table": ((36, 92, 110, 255), PALETTE["teal"]),
        "card_vault": ((28, 28, 36, 255), PALETTE["gold"]),
        "foil_chamber": ((78, 42, 128, 255), PALETTE["pink"]),
        "auction_podium": ((122, 78, 42, 255), PALETTE["gold"]),
        "holo_dummy": ((36, 92, 128, 255), PALETTE["teal"]),
        "booster_rack": ((36, 64, 128, 255), PALETTE["gold"]),
        "appraisal_desk": ((48, 92, 58, 255), PALETTE["gold"]),
        "pack_ripper": ((128, 36, 42, 255), PALETTE["gold"]),
        "summon_altar": ((62, 36, 96, 255), PALETTE["pink"]),
        "tournament_board": ((92, 72, 28, 255), PALETTE["gold"]),
        "deck_portal": ((28, 78, 96, 255), PALETTE["teal"]),
        "bounty_board": ((122, 78, 42, 255), PALETTE["red"]),
        "prestige_shrine": ((128, 48, 110, 255), PALETTE["pink"]),
        "pack_cannon": ((128, 42, 36, 255), PALETTE["gold"]),
        "showcase_ring": ((92, 72, 28, 255), PALETTE["teal"]),
        "walkout_gate": ((92, 72, 28, 255), PALETTE["gold"]),
        "streak_kiosk": ((36, 78, 128, 255), PALETTE["teal"]),
        "photo_booth": ((148, 72, 128, 255), PALETTE["gold"]),
        "card_display_stand": ((122, 78, 42, 255), PALETTE["gold"]),
        "card_wall_display": ((92, 58, 36, 255), PALETTE["gold"]),
        "card_glass_case": ((80, 140, 160, 255), PALETTE["teal"]),
        "card_hologram_projector": ((36, 64, 96, 255), PALETTE["teal"]),
        "card_slab_display": ((70, 90, 110, 255), PALETTE["gold"]),
        "card_multi_case": ((48, 72, 96, 255), PALETTE["gold"]),
        "display_binder": ((92, 28, 36, 255), PALETTE["gold"]),
    }
    for name, (body, accent) in machines.items():
        ITEM_PAINTERS[name] = lambda d, b=body, a=accent: paint_machine(d, b, a)


def gen_block_textures():
    blocks = {
        "walnut": ((122, 78, 42), (92, 58, 30)),
        "dark_oak": ((78, 52, 32), (54, 36, 22)),
        "brass": ((184, 148, 62), (140, 108, 40)),
        "white": ((232, 228, 220), (200, 196, 188)),
        "duel_felt": ((28, 102, 68), (18, 78, 50)),
        "obsidian_gold": ((22, 18, 32), (196, 154, 58)),
        "holo_pad": ((36, 78, 110), (78, 214, 206)),
        "projector_pad": ((28, 36, 58), (120, 92, 210)),
        "showcase_glass": ((160, 210, 220), (90, 150, 170)),
        "arena_floor_tile": ((28, 30, 38), (48, 50, 62)),
        "arena_carpet": ((148, 32, 42), (110, 22, 32)),
        "arena_wall_panel": ((24, 24, 30), (42, 42, 52)),
        "arena_pillar": ((168, 132, 48), (120, 92, 32)),
        "arena_light_strip": ((90, 210, 230), (40, 140, 170)),
        "arena_bleacher": ((48, 62, 110), (32, 42, 82)),
        "arena_rail_glass": ((140, 200, 220), (70, 130, 160)),
        "arena_trim_gold": ((212, 170, 64), (160, 120, 36)),
        "arena_jumbotron_frame": ((18, 18, 24), (36, 36, 46)),
        "arena_jumbotron_core": ((48, 42, 28), (212, 170, 64)),
    }
    out = ASSETS / "textures/block"
    for name, (a, b) in blocks.items():
        img = Image.new("RGBA", (16, 16), a + (255,))
        draw = ImageDraw.Draw(img)
        for y in range(16):
            for x in range(16):
                if (x + y) % 4 == 0:
                    img.putpixel((x, y), b + (255,))
        draw.rectangle([0, 0, 15, 15], outline=tuple(min(255, v + 24) for v in a) + (255,))
        if name == "duel_felt":
            draw.ellipse([4, 4, 11, 11], outline=(232, 184, 74, 255))
        if name == "obsidian_gold":
            draw.rectangle([0, 0, 15, 1], fill=(232, 184, 74, 255))
            draw.rectangle([0, 14, 15, 15], fill=(232, 184, 74, 255))
        img.save(out / f"{name}.png")
        if name in ("holo_pad", "arena_light_strip"):
            meta = out / f"{name}.png.mcmeta"
            if not meta.exists():
                meta.write_text(json.dumps({"animation": {"frametime": 4}}, indent=2) + "\n")


def gen_recipes():
    # Remove the lily-pad exploit recipe.
    exploit = RECIPES / "card_donovan.json"
    if exploit.exists():
        exploit.unlink()

    existing = {p.stem for p in RECIPES.glob("*.json")}

    for name, core in STATION_CORE.items():
        write_json(RECIPES / f"{name}.json", station_recipe(name, core))

    for name, groups in TOOL_RECIPES.items():
        ingredients = [g[0] for g in groups]
        write_json(RECIPES / f"{name}.json", shapeless(name, ingredients))

    for name, (mat, count) in ARENA_BATCH.items():
        write_json(RECIPES / f"{name}.json", shapeless(name, [mat, "minecraft:gold_nugget"], count))

    # Keep original recipes; rewrite advancements for every remaining recipe.
    for path in RECIPES.glob("*.json"):
        if path.stem in SKIP_RECIPES:
            continue
        write_json(ADV / f"{path.stem}.json", advancement(f"fatgoats:{path.stem}", f"fatgoats:{path.stem}"))


def gen_tags():
    def tag(names):
        return {"replace": False, "values": [f"fatgoats:{n}" for n in names]}

    write_json(TAGS / "mineable/pickaxe.json", tag(PICKAXE))
    write_json(TAGS / "mineable/axe.json", tag(AXE))
    write_json(TAGS / "mineable/hoe.json", tag(HOE))


def gen_icons():
    register_painters()
    item_dir = ASSETS / "textures/item"
    for name, painter in ITEM_PAINTERS.items():
        save_icon(name, painter)
        # Ensure 32x32
        img = Image.open(item_dir / f"{name}.png")
        if img.size != (32, 32):
            img.resize((32, 32), Image.NEAREST).save(item_dir / f"{name}.png")


def main():
    gen_recipes()
    gen_tags()
    gen_block_textures()
    gen_icons()
    print("Generated recipes, tags, advancements, block textures and item icons.")
    print("Card face textures were left untouched.")


if __name__ == "__main__":
    main()
