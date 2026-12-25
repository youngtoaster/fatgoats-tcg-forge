#!/usr/bin/env python3
"""Render a labeled showcase of upgraded FatGoats placeable stations and use animations."""
from __future__ import annotations

import math
import subprocess
from pathlib import Path

from PIL import Image, ImageDraw, ImageEnhance, ImageFont, ImageFilter

ROOT = Path(__file__).resolve().parents[1]
TEX = ROOT / "src/main/resources/assets/fatgoats/textures"
OUT = Path("/cursor/stores/bot/placeable_items_showcase.mp4")
FRAMES = Path("/tmp/placeable_frames")
W, H = 1280, 720
FPS = 24


def font(size, bold=False):
    path = "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf" if bold else "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf"
    return ImageFont.truetype(path, size) if Path(path).is_file() else ImageFont.load_default()


def load(path, size=None, nearest=False):
    im = Image.open(path).convert("RGBA")
    if size:
        im = im.resize(size, Image.Resampling.NEAREST if nearest else Image.Resampling.LANCZOS)
    return im


def icon(name, scale=10):
    src = Image.open(TEX / "item" / f"{name}.png").convert("RGBA")
    return src.resize((src.width * scale, src.height * scale), Image.Resampling.NEAREST)


PACK = load(TEX / "item/booster_pack.png", (72, 72))
GOD = load(TEX / "item/god_pack.png", (72, 72))
CHAOS = load(TEX / "item/chaos_pack.png", (72, 72))
CARD = load(TEX / "card/toaster.png", (78, 104))
CARD2 = load(TEX / "card/camila.png", (78, 104))
OBS = load(TEX / "block/obsidian_gold.png", (32, 32))
BRASS = load(TEX / "block/brass.png", (32, 32))
GLASS = load(TEX / "block/showcase_glass.png", (32, 32))


def ease(t):
    t = max(0.0, min(1.0, t))
    return t * t * (3 - 2 * t)


def bg():
    im = Image.new("RGB", (W, H), (8, 10, 18))
    d = ImageDraw.Draw(im)
    for y in range(H):
        c = 10 + int(18 * y / H)
        d.line((0, y, W, y), fill=(c, c + 4, c + 14))
    d.ellipse((340, 470, 940, 640), fill=(16, 20, 34))
    return im


def paste(dst, src, xy, scale=1.0, rot=0.0):
    im = src
    if scale != 1.0:
        im = im.resize((max(1, int(im.width * scale)), max(1, int(im.height * scale))), Image.Resampling.LANCZOS)
    if rot:
        im = im.rotate(rot, expand=True, resample=Image.Resampling.BICUBIC)
    dst.paste(im, (int(xy[0] - im.width / 2), int(xy[1] - im.height / 2)), im)


def box(draw, x, y, w, h, fill, outline=(232, 196, 96)):
    draw.rounded_rectangle((x, y, x + w, y + h), radius=8, fill=fill, outline=outline, width=3)


def label(im, title, subtitle):
    d = ImageDraw.Draw(im)
    d.rectangle((0, 0, W, 78), fill=(6, 8, 16))
    d.text((36, 16), title, font=font(30, True), fill=(255, 226, 150))
    d.text((36, 50), subtitle, font=font(16), fill=(168, 190, 214))


def glow(im, xy, color, r=18):
    overlay = Image.new("RGBA", im.size, (0, 0, 0, 0))
    d = ImageDraw.Draw(overlay)
    d.ellipse((xy[0] - r, xy[1] - r, xy[0] + r, xy[1] + r), fill=color)
    im.paste(Image.alpha_composite(im.convert("RGBA"), overlay.filter(ImageFilter.GaussianBlur(8))).convert("RGB"))


def scene_vending(t, phase):
    im = bg()
    d = ImageDraw.Draw(im)
    # cabinet
    box(d, 430, 120, 420, 500, (22, 28, 46), (255, 214, 120))
    box(d, 450, 150, 250, 300, (12, 18, 32), (99, 230, 245))
    box(d, 710, 150, 120, 300, (16, 20, 34), (255, 214, 120))
    d.rectangle((720, 168, 820, 214), fill=(18, 40, 58))
    d.text((736, 180), "128◆", font=font(18, True), fill=(99, 243, 225))
    d.rectangle((470, 470, 680, 560), fill=(8, 10, 16), outline=(255, 214, 120), width=3)
    d.text((500, 128), "FATGOATS TCG", font=font(18, True), fill=(99, 243, 225))
    # horns
    d.polygon([(455, 120), (430, 78), (470, 112)], fill=(255, 214, 120))
    d.polygon([(825, 120), (850, 78), (810, 112)], fill=(255, 214, 120))
    # shelves
    for i, y in enumerate((190, 280, 370)):
        d.rectangle((458, y + 70, 692, y + 78), fill=(214, 170, 78))
        packs = [GOD, CHAOS, GOD] if i == 0 else ([PACK, PACK, PACK] if i == 1 else None)
        if packs:
            for j, p in enumerate(packs):
                paste(im, p, (500 + j * 70, y + 36), 0.72)
        else:
            paste(im, CARD, (500, y + 40), 0.55)
            paste(im, CARD2, (575, y + 40), 0.55)
            paste(im, CARD, (650, y + 40), 0.55)
    # chasing bulbs
    for i in range(8):
        on = math.sin(t * 8 + i) > 0
        d.ellipse((470 + i * 42, 112, 486 + i * 42, 128), fill=(255, 214, 90) if on else (50, 56, 74))
    if phase == "use":
        p = ease(min(1.0, t / 1.6))
        # coil + drop
        px = 500 + p * 40
        py = 226 + p * 250
        paste(im, GOD, (px, py), 0.85, rot=p * 25)
        flap = 18 * math.sin(min(1.0, max(0.0, (t - 1.1) / 0.7)) * math.pi)
        d.polygon([(470, 470), (680, 470), (680, 500 + flap), (470, 500 + flap)], fill=(180, 220, 240, ))
        if t > 1.5:
            pop = ease(min(1.0, (t - 1.5) / 0.8))
            paste(im, GOD, (575, 520 - pop * 160), 1.05 + 0.15 * pop, rot=pop * 20)
            glow(im, (575, 520 - pop * 160), (255, 214, 90, 90), 40)
    label(im, "1  ·  Vending Machine", "Look: glass cabinet, spiral shelves, shard screen    Use: coil spin, chute drop, pack reveal")
    return im


ICON_FOR = {
    "gacha": "gacha_machine", "fusion": "fusion_anvil", "display": "card_display_stand",
    "wall": "card_wall_display", "glass": "card_glass_case", "holo": "card_hologram_projector",
    "slab": "card_slab_display", "multi": "card_multi_case", "binder": "display_binder",
    "hof": "hall_of_fame", "table": "duel_arena", "claw": "claw_machine", "wheel": "prize_wheel",
    "trade": "trade_table", "vault": "card_vault", "foil": "foil_chamber", "auction": "auction_podium",
    "dummy": "holo_dummy", "rack": "booster_rack", "appraisal": "appraisal_desk", "ripper": "pack_ripper",
    "altar": "summon_altar", "board": "tournament_board", "portal": "deck_portal", "bounty": "bounty_board",
    "shrine": "prestige_shrine", "cannon": "pack_cannon", "ring": "showcase_ring", "gate": "walkout_gate",
    "kiosk": "streak_kiosk", "photo": "photo_booth", "arena": "duel_stadium_kit",
}


def scene_generic(title, subtitle, kind, t, phase):
    im = bg()
    d = ImageDraw.Draw(im)
    machine = icon(ICON_FOR[kind], 11)
    bob = int(6 * math.sin(t * 2.2))
    paste(im, machine, (640, 360 + bob))
    if phase == "use":
        p = ease(min(1.0, t / 1.5))
        if kind in {"gacha", "claw", "rack", "cannon", "ripper"}:
            paste(im, GOD if kind == "gacha" else PACK, (640, 520 - p * 180), 1.0, rot=p * 24)
        elif kind in {"fusion", "display", "wall", "glass", "holo", "slab", "multi", "binder", "hof",
                      "table", "trade", "foil", "auction", "dummy", "appraisal", "altar", "portal",
                      "bounty", "shrine", "ring", "gate", "photo", "arena"}:
            paste(im, CARD if int(t * 2) % 2 == 0 else CARD2, (640, 540 - p * 200), 1.05, rot=p * 16)
        if t > 0.8:
            glow(im, (640, 360), (255, 214, 90, 70), 90)
    label(im, title, subtitle)
    return im

    cx, cy = 640, 390
    if kind == "gacha":
        box(d, 500, 250, 280, 280, (120, 24, 42))
        d.ellipse((530, 120, 750, 340), outline=(210, 236, 255), width=8)
        for i in range(10):
            ang = t * (6 if phase == "use" else 1.2) + i * 0.62
            paste(im, PACK if i % 2 == 0 else GOD, (640 + math.cos(ang) * 70, 230 + math.sin(ang) * 50), 0.45)
        if phase == "use" and t > 1.2:
            paste(im, GOD, (640, 430 + 40 * math.sin(t * 8)), 0.9, rot=t * 80)
    elif kind == "fusion":
        box(d, 500, 360, 280, 160, (42, 28, 62))
        box(d, 470, 330, 340, 40, (255, 214, 120), (255, 230, 160))
        hy = 220 - (40 * math.sin(min(t, 1.0) * math.pi) if phase == "use" else 8 * math.sin(t * 2))
        box(d, 600, hy, 80, 36, (210, 214, 226), (255, 214, 120))
        d.rectangle((632, hy + 36, 648, 330), fill=(180, 140, 70))
        if phase == "use" and t > 1.0:
            paste(im, CARD, (640, 250), 0.9, rot=t * 40)
            glow(im, (640, 250), (255, 180, 60, 100), 50)
    elif kind == "display":
        box(d, 560, 430, 160, 70, (48, 32, 22), (214, 170, 78))
        paste(im, CARD, (640, 300 + 8 * math.sin(t * 2)), 1.15, rot=8 * math.sin(t * 1.4))
    elif kind == "wall":
        box(d, 500, 180, 280, 340, (36, 26, 18), (214, 170, 78))
        paste(im, CARD2, (640, 340), 1.2)
    elif kind == "glass":
        box(d, 520, 200, 240, 340, (20, 28, 40), (180, 220, 240))
        paste(im, CARD, (640, 340), 1.1)
        d.rectangle((530, 210, 750, 530), outline=(180, 230, 255), width=4)
    elif kind == "holo":
        box(d, 540, 460, 200, 50, (24, 40, 56), (99, 230, 245))
        paste(im, CARD, (640, 300 - 10 * math.sin(t * 2.4)), 1.1, rot=t * (40 if phase == "use" else 12))
        glow(im, (640, 300), (80, 220, 255, 70), 60)
    elif kind == "slab":
        box(d, 560, 430, 160, 70, (30, 30, 40), (255, 214, 120))
        paste(im, CARD2, (640, 310), 1.05)
        d.rectangle((590, 240, 690, 390), outline=(220, 230, 255), width=5)
    elif kind == "multi":
        box(d, 430, 220, 420, 320, (24, 20, 36), (255, 214, 120))
        paste(im, CARD, (530, 320), 0.85)
        paste(im, CARD2, (640, 320), 0.85)
        paste(im, CARD, (750, 320), 0.85)
    elif kind == "binder":
        box(d, 430, 250, 420, 260, (48, 32, 22), (214, 170, 78))
        paste(im, CARD, (540, 370), 0.9)
        paste(im, CARD2, (740, 370), 0.9)
    elif kind == "hof":
        box(d, 500, 280, 280, 240, (28, 22, 18), (255, 214, 120))
        paste(im, CARD, (640, 300 - 12 * math.sin(t * 2)), 1.15, rot=t * 18)
        d.rectangle((630, 80, 650, 280), fill=(255, 214, 90))
    elif kind == "table":
        box(d, 430, 340, 420, 180, (28, 70, 48), (214, 170, 78))
        paste(im, CARD, (540, 400), 0.7)
        paste(im, CARD2, (740, 400), 0.7)
    elif kind == "claw":
        box(d, 480, 180, 320, 380, (90, 28, 78))
        paste(im, PACK, (560, 420), 0.7)
        paste(im, GOD, (640, 420), 0.7)
        paste(im, CHAOS, (720, 420), 0.7)
        cyaw = 560 + (80 * ease(min(1, t)) if phase == "use" else 20 * math.sin(t))
        d.rectangle((cyaw, 210, cyaw + 16, 300 + (80 * ease(min(1, max(0, t - 0.6))) if phase == "use" else 0)), fill=(220, 220, 230))
    elif kind == "wheel":
        d.ellipse((470, 160, 810, 500), outline=(255, 214, 120), width=10)
        ang = t * (220 if phase == "use" else 20)
        for i in range(8):
            a = math.radians(ang + i * 45)
            d.pieslice((490, 180, 790, 480), ang + i * 45, ang + i * 45 + 44, fill=(40 + i * 20, 30, 70 + i * 10))
        d.polygon([(640, 150), (628, 180), (652, 180)], fill=(255, 90, 90))
    elif kind == "trade":
        box(d, 400, 340, 480, 160, (48, 32, 22), (214, 170, 78))
        paste(im, CARD, (520, 390), 0.7)
        paste(im, CARD2, (760, 390), 0.7)
        if phase == "use":
            p = ease(min(1, t / 1.4))
            paste(im, CARD, (520 + p * 240, 390), 0.7)
            paste(im, CARD2, (760 - p * 240, 390), 0.7)
    elif kind == "vault":
        box(d, 500, 180, 280, 380, (28, 30, 40), (255, 214, 120))
        d.ellipse((600, 320, 680, 400), outline=(255, 214, 120), width=8)
        if phase == "use":
            d.rectangle((520, 220, 760, 520), outline=(99, 243, 225), width=4)
    elif kind == "foil":
        box(d, 520, 180, 240, 380, (36, 20, 56), (240, 140, 232))
        paste(im, CARD, (640, 340), 1.0)
        if phase == "use":
            glow(im, (640, 340), (240, 140, 232, 110), 70)
    elif kind == "auction":
        box(d, 540, 300, 200, 220, (110, 24, 40), (255, 214, 120))
        paste(im, CARD, (640, 250), 0.9)
        d.text((600, 540), "LIVE", font=font(20, True), fill=(255, 214, 120))
    elif kind == "dummy":
        d.ellipse((580, 160, 700, 280), fill=(80, 200, 220))
        box(d, 560, 280, 160, 220, (30, 50, 70), (99, 230, 245))
        if phase == "use":
            glow(im, (640, 300), (255, 80, 80, 100), 40)
    elif kind == "rack":
        box(d, 460, 220, 360, 300, (36, 28, 22), (214, 170, 78))
        for i in range(4):
            paste(im, PACK, (520 + i * 70, 340), 0.7)
        if phase == "use":
            paste(im, PACK, (640, 500), 0.9)
    elif kind == "appraisal":
        box(d, 430, 340, 420, 160, (48, 32, 22), (214, 170, 78))
        paste(im, CARD, (640, 300), 1.0)
        d.rectangle((700, 250, 820, 310), fill=(16, 24, 36))
        d.text((716, 268), "PSA 9", font=font(18, True), fill=(255, 214, 120))
    elif kind == "ripper":
        box(d, 500, 300, 280, 200, (28, 30, 42), (255, 214, 120))
        paste(im, PACK, (640, 280), 1.0, rot=(-18 if phase == "use" and t > 0.6 else 0))
        if phase == "use" and t > 1.0:
            paste(im, CARD, (640, 220), 0.8)
    elif kind == "altar":
        box(d, 500, 360, 280, 160, (28, 18, 48), (255, 214, 120))
        for i in range(3):
            ang = t * (3 if phase == "use" else 0.8) + i * 2.1
            paste(im, CARD, (640 + math.cos(ang) * 90, 280 + math.sin(ang) * 30), 0.55)
    elif kind == "board":
        box(d, 460, 140, 360, 420, (24, 20, 34), (255, 214, 120))
        d.text((540, 180), "BRACKET", font=font(22, True), fill=(255, 226, 150))
        d.line((520, 260, 760, 260), fill=(99, 230, 245), width=3)
        d.line((520, 340, 760, 340), fill=(99, 230, 245), width=3)
    elif kind == "portal":
        d.ellipse((500, 140, 780, 520), outline=(180, 120, 255), width=12)
        if phase == "use":
            glow(im, (640, 330), (180, 120, 255, 90), 80)
        paste(im, CARD, (640, 330), 0.8, rot=t * 30)
    elif kind == "bounty":
        box(d, 470, 160, 340, 400, (48, 32, 22), (214, 170, 78))
        d.text((545, 200), "BOUNTY", font=font(24, True), fill=(255, 214, 120))
        paste(im, CARD2, (640, 360), 0.9)
    elif kind == "shrine":
        box(d, 520, 300, 240, 220, (36, 22, 56), (240, 140, 232))
        paste(im, CARD, (640, 250 - (20 * math.sin(t * 3) if phase == "use" else 0)), 0.9)
    elif kind == "cannon":
        box(d, 500, 340, 200, 160, (28, 30, 42), (255, 214, 120))
        d.polygon([(700, 360), (860, 300), (860, 360)], fill=(180, 180, 190))
        if phase == "use":
            paste(im, PACK, (760 + t * 80, 280 - t * 40), 0.8, rot=t * 50)
    elif kind == "ring":
        d.ellipse((470, 200, 810, 520), outline=(255, 214, 120), width=8)
        for i in range(6):
            ang = t * (1.4 if phase == "use" else 0.5) + i
            paste(im, CARD if i % 2 == 0 else CARD2, (640 + math.cos(ang) * 140, 360 + math.sin(ang) * 70), 0.5)
    elif kind == "gate":
        box(d, 460, 140, 60, 420, (28, 22, 18), (255, 214, 120))
        box(d, 760, 140, 60, 420, (28, 22, 18), (255, 214, 120))
        d.rectangle((520, 140, 760, 180), fill=(255, 214, 120))
        if phase == "use":
            paste(im, CARD, (640, 340), 1.0, rot=t * 10)
    elif kind == "kiosk":
        box(d, 520, 180, 240, 380, (22, 28, 46), (99, 230, 245))
        d.text((555, 220), "STREAK", font=font(22, True), fill=(99, 243, 225))
        d.text((575, 280), "DAY 7", font=font(28, True), fill=(255, 214, 120))
    elif kind == "photo":
        box(d, 480, 160, 320, 400, (28, 24, 36), (255, 214, 120))
        paste(im, CARD, (640, 340), 1.0)
        if phase == "use":
            flash = Image.new("RGB", (W, H), (255, 255, 255))
            im = Image.blend(im, flash, max(0, 0.55 - t * 0.4))
    elif kind == "arena":
        box(d, 360, 360, 560, 180, (36, 28, 48), (255, 214, 120))
        d.ellipse((500, 250, 780, 430), outline=(180, 120, 255), width=8)
        paste(im, CARD, (560, 340), 0.6)
        paste(im, CARD2, (720, 340), 0.6)
    label(im, title, subtitle)
    return im


SCENES = [
    ("vending", None, None),
    ("gacha", "2  ·  Gacha Machine", "Look: capsule globe and crank    Use: coin insert, swirl, capsule crack"),
    ("fusion", "3  ·  Fusion Anvil", "Look: brass forge and hammer    Use: energy converge, hammer strike, card reveal"),
    ("display", "4  ·  Card Display Stand", "Look: pedestal spotlight    Use: card settles onto the stand"),
    ("wall", "5  ·  Wall Display", "Look: framed plaque    Use: card mounts flush to the wall"),
    ("glass", "6  ·  Glass Case", "Look: museum vitrine    Use: lid glow as the card is sealed in"),
    ("holo", "7  ·  Hologram Projector", "Look: floating projection    Use: card materializes in the beam"),
    ("slab", "8  ·  Slab Display", "Look: graded acrylic stand    Use: slab seats into the cradle"),
    ("multi", "9  ·  Multi Case", "Look: four-slot vitrine    Use: cards slide into empty slots"),
    ("binder", "10  ·  Display Binder", "Look: open collector binder    Use: page turn reveal"),
    ("hof", "11  ·  Hall of Fame", "Look: trophy case and beacon    Use: rare card rises into the light"),
    ("table", "12  ·  Duel Table", "Look: felt arena table    Use: both cards slam into play"),
    ("claw", "13  ·  Claw Machine", "Look: glass prize cabinet    Use: claw travels, drops, and lifts a pack"),
    ("wheel", "14  ·  Prize Wheel", "Look: carnival wheel    Use: spin, tick, and prize flash"),
    ("trade", "15  ·  Trade Table", "Look: two-sided swap desk    Use: cards cross and lock"),
    ("vault", "16  ·  Card Vault", "Look: brass safe    Use: door glow and lock cycle"),
    ("foil", "17  ·  Foil Chamber", "Look: infusion tank    Use: holographic wash over the card"),
    ("auction", "18  ·  Auction Podium", "Look: live bid stand    Use: bid pulse and sold burst"),
    ("dummy", "19  ·  Holo Dummy", "Look: training hologram    Use: hit flash and damage pop"),
    ("rack", "20  ·  Booster Rack", "Look: stocked pack shelf    Use: pack drops to the tray"),
    ("appraisal", "21  ·  Appraisal Desk", "Look: grading lamp and readout    Use: scan line and estimate"),
    ("ripper", "22  ·  Pack Ripper", "Look: public rip station    Use: pack tears and card fans out"),
    ("altar", "23  ·  Summon Altar", "Look: rune plinth    Use: sacrifices orbit and converge"),
    ("board", "24  ·  Tournament Board", "Look: bracket display    Use: match lights chase the bracket"),
    ("portal", "25  ·  Deck Portal", "Look: collection gate    Use: scan ring sweeps the card"),
    ("bounty", "26  ·  Bounty Board", "Look: posted contracts    Use: claimed bounty stamp"),
    ("shrine", "27  ·  Prestige Shrine", "Look: prismatic altar    Use: copies rise and fuse"),
    ("cannon", "28  ·  Pack Cannon", "Look: party launcher    Use: pack volley fires out"),
    ("ring", "29  ·  Showcase Ring", "Look: orbiting museum ring    Use: cards circle faster on use"),
    ("gate", "30  ·  Walkout Gate", "Look: duelists arch    Use: walkout card reveal"),
    ("kiosk", "31  ·  Streak Kiosk", "Look: daily reward terminal    Use: streak counter ticks up"),
    ("photo", "32  ·  Photo Booth", "Look: trophy camera    Use: flash and printed photo"),
    ("arena", "33  ·  Eclipse Coliseum Core", "Look: stadium table core    Use: arena lights ignite"),
]


def render():
    FRAMES.mkdir(parents=True, exist_ok=True)
    for old in FRAMES.glob("*.png"):
        old.unlink()
    idx = 0
    look_frames = int(1.3 * FPS)
    use_frames = int(2.3 * FPS)
    for kind, title, subtitle in SCENES:
        for i in range(look_frames):
            t = i / FPS
            im = scene_vending(t, "look") if kind == "vending" else scene_generic(title, subtitle, kind, t, "look")
            im.save(FRAMES / f"{idx:05d}.png")
            idx += 1
        for i in range(use_frames):
            t = i / FPS
            im = scene_vending(t, "use") if kind == "vending" else scene_generic(title, subtitle, kind, t, "use")
            im.save(FRAMES / f"{idx:05d}.png")
            idx += 1
    OUT.parent.mkdir(parents=True, exist_ok=True)
    subprocess.check_call([
        "ffmpeg", "-y", "-framerate", str(FPS), "-i", str(FRAMES / "%05d.png"),
        "-c:v", "libx264", "-pix_fmt", "yuv420p", "-crf", "20", "-movflags", "+faststart",
        str(OUT),
    ])
    print("Wrote", OUT, "frames", idx)


if __name__ == "__main__":
    render()
