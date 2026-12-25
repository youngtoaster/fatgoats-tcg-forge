#!/usr/bin/env python3
"""Compose the v27 arena + battle HUD preview. Card faces are read, never written."""
from __future__ import annotations

from pathlib import Path

from PIL import Image, ImageDraw, ImageFilter, ImageFont

ROOT = Path(__file__).resolve().parents[1]
BLOCK = ROOT / "src/main/resources/assets/fatgoats/textures/block"
CARD = ROOT / "src/main/resources/assets/fatgoats/textures/card"
OUT = Path("/cursor/stores/bot/arena_duel_preview.png")


def font(size, bold=False):
    path = (
        "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf"
        if bold
        else "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf"
    )
    return ImageFont.truetype(path, size) if Path(path).is_file() else ImageFont.load_default()


def tile(name, frame=0):
    im = Image.open(BLOCK / name).convert("RGBA")
    w, h = im.size
    if h > w:
        im = im.crop((0, frame * w, w, frame * w + w))
    return im


def stamp(dst, tex, x, y, size):
    dst.alpha_composite(tex.resize((size, size), Image.Resampling.NEAREST), (int(x), int(y)))


def rounded(draw, box, fill, outline=None, width=1, radius=10):
    draw.rounded_rectangle(box, radius=radius, fill=fill, outline=outline, width=width)


def card(name, w, h):
    return Image.open(CARD / name).convert("RGBA").resize((w, h), Image.Resampling.LANCZOS)


def glow(base, box, color, radius=18):
    overlay = Image.new("RGBA", base.size, (0, 0, 0, 0))
    ImageDraw.Draw(overlay).ellipse(box, fill=color)
    base.alpha_composite(overlay.filter(ImageFilter.GaussianBlur(radius)))


def iso_block(dst, top, left, right, x, y, s):
    """Cheap isometric cube using three face textures."""
    tw, th = s, s // 2
    top_im = top.resize((s, s), Image.Resampling.NEAREST)
    # diamond top
    diamond = Image.new("RGBA", (s, th), (0, 0, 0, 0))
    px = diamond.load()
    src = top_im.load()
    for yy in range(th):
        for xx in range(s):
            # map diamond
            u = xx / s
            v = yy / th
            if abs(u - 0.5) * 2 + abs(v - 0.5) * 2 <= 1.02:
                sx = int(u * (s - 1))
                sy = int(v * (s - 1))
                px[xx, yy] = src[sx, sy]
    dst.alpha_composite(diamond, (int(x), int(y)))
    # left face
    left_im = left.resize((s // 2, s // 2), Image.Resampling.NEAREST)
    face_l = Image.new("RGBA", (s // 2, s // 2 + th // 2), (0, 0, 0, 0))
    lp = face_l.load()
    ls = left_im.load()
    for yy in range(s // 2):
        for xx in range(s // 2):
            lp[xx, yy + xx // 2] = ls[xx, yy]
    dst.alpha_composite(face_l, (int(x), int(y + th // 2)))
    # right face
    right_im = right.resize((s // 2, s // 2), Image.Resampling.NEAREST)
    face_r = Image.new("RGBA", (s // 2, s // 2 + th // 2), (0, 0, 0, 0))
    rp = face_r.load()
    rs = right_im.load()
    for yy in range(s // 2):
        for xx in range(s // 2):
            rp[xx, yy + (s // 2 - xx) // 2] = rs[xx, yy]
    dst.alpha_composite(face_r, (int(x + s // 2), int(y + th // 2)))


def main():
    W, H = 1920, 1080
    img = Image.new("RGBA", (W, H), (5, 7, 14, 255))
    draw = ImageDraw.Draw(img)
    for y in range(H):
        t = y / H
        draw.line([(0, y), (W, y)], fill=(6 + int(8 * t), 8 + int(6 * t), 18 + int(16 * t), 255))

    floor = tile("arena_floor_tile.png", 0)
    carpet = tile("arena_carpet.png", 1)
    felt = tile("duel_felt.png", 0)
    pillar = tile("arena_pillar.png")
    wall = tile("arena_wall_panel.png")
    bleacher = tile("arena_bleacher.png")
    light = tile("arena_light_strip.png", 0)
    glass = tile("arena_rail_glass.png")
    gold = tile("arena_trim_gold.png")
    holo = tile("holo_pad.png", 0)
    jumbo = tile("arena_jumbotron_frame.png")
    slate = tile("obsidian_gold.png")

    # Arena stage background plate
    draw.rounded_rectangle((28, 28, 1008, 1052), 18, fill=(8, 10, 18, 255), outline=(212, 164, 68, 255), width=3)
    glow(img, (180, 80, 860, 420), (40, 170, 210, 40), 50)

    # Back wall
    for row in range(3):
        for col in range(14):
            stamp(img, wall, 70 + col * 64, 88 + row * 64, 64)
    # Jumbotron
    stamp(img, jumbo, 430, 96, 140)
    draw.rectangle((452, 118, 548, 196), fill=(6, 10, 18, 240))
    draw.text((500, 142), "LIVE", font=font(18, True), fill=(98, 230, 245), anchor="mm")
    draw.text((500, 168), "TOASTER vs RITZ", font=font(12, True), fill=(255, 214, 120), anchor="mm")

    # Floodlights and beams
    for x in (120, 300, 680, 860):
        stamp(img, light, x, 78, 56)
        beam = Image.new("RGBA", img.size, (0, 0, 0, 0))
        ImageDraw.Draw(beam).polygon([(x + 28, 130), (x - 40, 620), (x + 96, 620)], fill=(255, 206, 96, 42))
        img.alpha_composite(beam.filter(ImageFilter.GaussianBlur(10)))

    # Bleachers left/right
    for row in range(7):
        for col in range(3):
            stamp(img, bleacher, 48 + col * 36, 300 + row * 42, 48)
            stamp(img, bleacher, 900 - col * 36, 300 + row * 42, 48)

    # Isometric floor
    origin_x, origin_y, s = 250, 430, 72
    for row in range(7):
        for col in range(8):
            tex = carpet if 2 <= row <= 4 and 2 <= col <= 5 else floor
            x = origin_x + (col - row) * (s // 2)
            y = origin_y + (col + row) * (s // 4)
            iso_block(img, tex, slate, gold, x, y, s)

    # Pillars
    for x, y in ((168, 360), (820, 360), (210, 760), (780, 760)):
        stamp(img, pillar, x, y, 88)
        stamp(img, gold, x + 10, y - 8, 68)

    # Glass rails
    for i in range(9):
        stamp(img, glass, 230 + i * 62, 392, 48)

    # Duel table
    table = Image.new("RGBA", (560, 250), (0, 0, 0, 0))
    td = ImageDraw.Draw(table)
    td.rounded_rectangle((10, 40, 550, 236), 16, fill=(12, 16, 28, 255), outline=(212, 164, 68, 255), width=4)
    td.rounded_rectangle((36, 62, 524, 214), 12, fill=(8, 28, 36, 255), outline=(64, 232, 246, 200), width=2)
    table.alpha_composite(felt.resize((460, 130), Image.Resampling.NEAREST), (50, 78))
    for hx in (80, 240, 400):
        table.alpha_composite(holo.resize((52, 52), Image.Resampling.NEAREST), (hx, 112))
    img.alpha_composite(table, (238, 620))
    glow(img, (430, 640, 640, 820), (64, 232, 246, 70), 26)
    ring = Image.new("RGBA", img.size, (0, 0, 0, 0))
    rd = ImageDraw.Draw(ring)
    rd.ellipse((455, 668, 605, 768), outline=(255, 214, 120, 210), width=3)
    rd.ellipse((478, 682, 582, 754), outline=(64, 232, 246, 190), width=2)
    img.alpha_composite(ring)
    img.alpha_composite(card("toaster.png", 100, 134), (392, 628))
    img.alpha_composite(card("king_ritz.png", 100, 134), (548, 628))
    # light shaft
    shaft = Image.new("RGBA", img.size, (0, 0, 0, 0))
    ImageDraw.Draw(shaft).polygon([(500, 250), (470, 700), (560, 700)], fill=(186, 252, 255, 36))
    img.alpha_composite(shaft.filter(ImageFilter.GaussianBlur(8)))
    for i in range(36):
        mx = 260 + (i * 41) % 540
        my = 340 + (i * 23) % 420
        col = (64, 232, 246, 190) if i % 2 == 0 else (255, 196, 80, 180)
        draw.ellipse((mx, my, mx + 3, my + 3), fill=col)

    draw.text((56, 48), "FATGOATS  ·  ECLIPSE COLOSSEUM", font=font(26, True), fill=(255, 222, 142))
    draw.text((56, 82), "Obsidian, titanium, gold, and live holo-conduits", font=font(14), fill=(98, 230, 245))

    # ===== Battle HUD =====
    hud_x, hud_y, hud_w, hud_h = 1040, 28, 852, 1024
    rounded(draw, (hud_x, hud_y, hud_x + hud_w, hud_y + hud_h), (8, 12, 22, 245), (212, 164, 68, 255), 3, 16)
    draw.rectangle((hud_x, hud_y, hud_x + hud_w, hud_y + 4), fill=(98, 230, 245, 255))
    draw.text((hud_x + hud_w // 2, hud_y + 28), "LIVE TABLE DUEL", font=font(22, True), fill=(255, 222, 142), anchor="mm")

    rounded(draw, (hud_x + 24, hud_y + 56, hud_x + 400, hud_y + 150), (10, 16, 28, 255), (84, 236, 255, 255), 2, 10)
    rounded(draw, (hud_x + 452, hud_y + 56, hud_x + 828, hud_y + 150), (10, 16, 28, 255), (255, 80, 126, 255), 2, 10)
    draw.text((hud_x + 40, hud_y + 68), "YOU   3120 LP", font=font(16, True), fill=(149, 249, 255))
    draw.text((hud_x + 468, hud_y + 68), "KING RITZ   2480 LP", font=font(16, True), fill=(255, 163, 190))
    draw.rectangle((hud_x + 40, hud_y + 96, hud_x + 380, hud_y + 110), fill=(8, 10, 17, 255))
    draw.rectangle((hud_x + 40, hud_y + 96, hud_x + 318, hud_y + 110), fill=(255, 224, 138, 180))
    draw.rectangle((hud_x + 40, hud_y + 96, hud_x + 300, hud_y + 110), fill=(84, 236, 255, 255))
    draw.rectangle((hud_x + 468, hud_y + 96, hud_x + 808, hud_y + 110), fill=(8, 10, 17, 255))
    draw.rectangle((hud_x + 468, hud_y + 96, hud_x + 720, hud_y + 110), fill=(255, 224, 138, 180))
    draw.rectangle((hud_x + 468, hud_y + 96, hud_x + 682, hud_y + 110), fill=(255, 80, 126, 255))
    for i in range(10):
        draw.rectangle((hud_x + 40 + i * 16, hud_y + 122, hud_x + 52 + i * 16, hud_y + 136),
                       fill=(70, 230, 255, 255) if i < 7 else (26, 32, 48, 255))
        draw.rectangle((hud_x + 468 + i * 16, hud_y + 122, hud_x + 480 + i * 16, hud_y + 136),
                       fill=(70, 230, 255, 255) if i < 5 else (26, 32, 48, 255))

    rounded(draw, (hud_x + 310, hud_y + 168, hud_x + 542, hud_y + 198), (8, 12, 24, 255), (98, 230, 245, 255), 2, 8)
    draw.text((hud_x + 426, hud_y + 183), "YOUR TURN", font=font(16, True), fill=(98, 230, 245), anchor="mm")

    for i, label in enumerate(("LEFT LANE", "CENTER", "RIGHT LANE")):
        x = hud_x + 46 + i * 262
        rounded(draw, (x, hud_y + 220, x + 236, hud_y + 478), (12, 22, 34, 255),
                (98, 230, 245, 220) if i == 1 else (58, 74, 98, 255), 2, 12)
        draw.text((x + 118, hud_y + 236), label, font=font(12, True), fill=(178, 198, 221), anchor="mm")
    img.alpha_composite(card("king_ritz.png", 156, 208), (hud_x + 86, hud_y + 252))
    img.alpha_composite(card("toaster.png", 156, 208), (hud_x + 348, hud_y + 252))
    img.alpha_composite(card("camila.png", 156, 208), (hud_x + 610, hud_y + 252))
    draw.rounded_rectangle((hud_x + 80, hud_y + 246, hud_x + 248, hud_y + 466), 10, outline=(255, 214, 120, 220), width=3)
    draw.text((hud_x + 164, hud_y + 456), "VALID TARGET", font=font(11, True), fill=(255, 214, 120), anchor="mm")
    draw.text((hud_x + 164, hud_y + 268), "-640", font=font(28, True), fill=(255, 214, 90))

    fan = [("camila.png", -18), ("toaster.png", -8), ("king_ritz.png", 0), ("camila.png", 8), ("toaster.png", 18)]
    for i, (name, angle) in enumerate(fan):
        c = card(name, 122, 164).rotate(angle, expand=True, resample=Image.Resampling.BICUBIC)
        x = hud_x + 148 + i * 118
        y = hud_y + 560 - (18 if i == 2 else 0)
        if i == 2:
            glow(img, (x - 10, y - 10, x + 150, y + 190), (98, 230, 245, 80), 16)
        img.alpha_composite(c, (x, y))
    draw.text((hud_x + hud_w // 2, hud_y + 768), "HAND FAN  ·  hover lift  ·  playable glow", font=font(13), fill=(178, 198, 221), anchor="mm")

    rounded(draw, (hud_x + 24, hud_y + 800, hud_x + 828, hud_y + 872), (8, 12, 24, 255), (212, 164, 68, 255), 2, 10)
    labels = ["SUMMON", "STRIKE", "SKILL", "ATK", "GUARD", "ULT!", "QUIT"]
    for i, lab in enumerate(labels):
        x = hud_x + 40 + i * 112
        fill = (18, 48, 62, 255) if lab != "QUIT" else (62, 18, 24, 255)
        rounded(draw, (x, hud_y + 816, x + 100, hud_y + 856), fill,
                (98, 230, 245, 255) if lab != "QUIT" else (224, 82, 82, 255), 2, 6)
        draw.text((x + 50, hud_y + 836), lab, font=font(12, True), fill=(255, 244, 220), anchor="mm")

    rounded(draw, (hud_x + 24, hud_y + 892, hud_x + 828, hud_y + 996), (10, 14, 26, 255), (232, 86, 196, 255), 2, 10)
    draw.text((hud_x + 40, hud_y + 912), "ECLIPSE COLOSSEUM  ·  DUEL LOBBY", font=font(15, True), fill=(255, 222, 142))
    draw.text((hud_x + 40, hud_y + 942), "Solo  Rookie / Champion / Mythic     ·     PvP challenge nearby rivals", font=font(13), fill=(178, 198, 221))
    draw.text((hud_x + 40, hud_y + 966), "Obsidian-glass panels  ·  gold chamfer  ·  neon ready state", font=font(12), fill=(98, 230, 245))
    rounded(draw, (hud_x + 640, hud_y + 928, hud_x + 808, hud_y + 968), (18, 48, 62, 255), (98, 230, 245, 255), 2, 6)
    draw.text((hud_x + 724, hud_y + 948), "START DUEL", font=font(13, True), fill=(255, 244, 220), anchor="mm")

    OUT.parent.mkdir(parents=True, exist_ok=True)
    img.convert("RGB").save(OUT, quality=95)
    print(f"Wrote {OUT} {img.size}")


if __name__ == "__main__":
    main()
