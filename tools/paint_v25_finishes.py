#!/usr/bin/env python3
"""Paint Chaos Pack and God Pack card-finish overlays.

These sit on top of the original card faces. The face PNGs themselves stay frozen.
"""
from __future__ import annotations

import math
from pathlib import Path

from PIL import Image, ImageDraw, ImageFilter

ROOT = Path(__file__).resolve().parents[1]
OUT = ROOT / "src/main/resources/assets/fatgoats/textures/finish"
W, H = 256, 342  # 3:4 trading-card ratio


def clamp(v, lo=0, hi=255):
    return max(lo, min(hi, int(v)))


def mix(a, b, t):
    return tuple(clamp(a[i] + (b[i] - a[i]) * t) for i in range(len(a)))


def put(px, x, y, color):
    if 0 <= x < W and 0 <= y < H:
        px[x, y] = color


def blend(px, x, y, color):
    if not (0 <= x < W and 0 <= y < H):
        return
    src = px[x, y]
    sa = color[3] / 255.0
    da = src[3] / 255.0
    out_a = sa + da * (1 - sa)
    if out_a <= 0:
        px[x, y] = (0, 0, 0, 0)
        return
    rgb = []
    for i in range(3):
        rgb.append(clamp((color[i] * sa + src[i] * da * (1 - sa)) / out_a))
    px[x, y] = (rgb[0], rgb[1], rgb[2], clamp(out_a * 255))


def dist_to_edge(x, y):
    return min(x, y, W - 1 - x, H - 1 - y)


def paint_gold():
    img = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    px = img.load()
    gold = (232, 186, 64)
    gold_hi = (255, 236, 168)
    gold_lo = (138, 92, 18)
    gold_deep = (92, 58, 10)

    for y in range(H):
        for x in range(W):
            d = dist_to_edge(x, y)
            # Outer ornate metal frame
            if d <= 18:
                t = d / 18.0
                bevel = 0.35 + 0.65 * abs(math.sin((x + y) * 0.045))
                if d <= 2:
                    col = gold_deep + (255,)
                elif d <= 5:
                    col = mix(gold_hi, gold, 0.25) + (255,)
                elif d <= 12:
                    shine = 0.55 + 0.45 * math.sin(x * 0.11 + y * 0.07)
                    col = mix(gold_lo, gold_hi, shine * bevel) + (255,)
                else:
                    col = mix(gold, gold_lo, t) + (clamp(220 - t * 80),)
                put(px, x, y, col)
            # Inner hairline rim so the art stays readable
            elif d <= 22:
                put(px, x, y, gold_hi + (170,))

    draw = ImageDraw.Draw(img)
    # Corner cartouches
    corners = [(18, 18), (W - 19, 18), (18, H - 19), (W - 19, H - 19)]
    for cx, cy in corners:
        draw.ellipse((cx - 16, cy - 16, cx + 16, cy + 16), outline=gold_hi + (255,), width=2)
        draw.ellipse((cx - 10, cy - 10, cx + 10, cy + 10), outline=gold + (255,), width=2)
        draw.regular_polygon((cx, cy, 6), 4, rotation=45, fill=gold_hi + (255,))
        for a in range(0, 360, 45):
            rad = math.radians(a)
            x2 = cx + math.cos(rad) * 14
            y2 = cy + math.sin(rad) * 14
            draw.line((cx, cy, x2, y2), fill=gold_lo + (220,), width=1)

    # Filigree ticks along the frame
    for x in range(28, W - 28, 10):
        draw.polygon([(x, 8), (x + 4, 14), (x, 20), (x - 4, 14)], fill=gold_hi + (230,))
        draw.polygon([(x, H - 9), (x + 4, H - 15), (x, H - 21), (x - 4, H - 15)], fill=gold_hi + (230,))
    for y in range(32, H - 32, 12):
        draw.polygon([(8, y), (14, y + 4), (20, y), (14, y - 4)], fill=gold_hi + (230,))
        draw.polygon([(W - 9, y), (W - 15, y + 4), (W - 21, y), (W - 15, y - 4)], fill=gold_hi + (230,))

    # Soft inner gold wash, stronger at the edges
    wash = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    wp = wash.load()
    for y in range(H):
        for x in range(W):
            d = dist_to_edge(x, y)
            if d > 22:
                edge = max(0.0, 1.0 - (d - 22) / 70.0)
                a = clamp(8 + edge * 22)
                wp[x, y] = (255, 206, 78, a)
    img = Image.alpha_composite(img, wash)

    # Diagonal collector sheen
    sheen = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    sp = sheen.load()
    for y in range(H):
        for x in range(W):
            band = abs((x * 0.72 + y * 0.38) - 150)
            if band < 18:
                a = clamp((1.0 - band / 18.0) * 70)
                sp[x, y] = (255, 244, 196, a)
    img = Image.alpha_composite(img, sheen)
    return img


def crack(draw, x, y, ang, length, color, width=2):
    pts = [(x, y)]
    cx, cy, a = x, y, ang
    for i in range(length):
        a += math.sin(i * 1.7 + x * 0.05) * 0.45
        cx += math.cos(a) * 3.2
        cy += math.sin(a) * 3.2
        pts.append((cx, cy))
    if len(pts) > 1:
        draw.line(pts, fill=color, width=width)


def paint_chaos():
    img = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    px = img.load()
    void = (18, 4, 22)
    crimson = (196, 18, 64)
    magenta = (232, 46, 196)
    rift = (255, 92, 214)
    hot = (255, 186, 236)

    for y in range(H):
        for x in range(W):
            d = dist_to_edge(x, y)
            jag = 3.2 * math.sin(x * 0.21 + y * 0.17) + 2.4 * math.sin(x * 0.07 - y * 0.13)
            if d <= 16 + jag:
                t = max(0.0, min(1.0, d / 18.0))
                pulse = 0.5 + 0.5 * math.sin(x * 0.19 + y * 0.11)
                if d <= 3:
                    col = void + (255,)
                elif d <= 8:
                    col = mix(crimson, magenta, pulse) + (255,)
                else:
                    col = mix(magenta, void, t) + (clamp(230 - t * 90),)
                put(px, x, y, col)
            elif d <= 24 + jag:
                put(px, x, y, rift + (120,))

    draw = ImageDraw.Draw(img)
    # Chaotic rift cracks cutting inward from the frame
    cracks = [
        (8, 40, 0.4, 18), (W - 10, 70, 3.4, 16), (30, 8, 1.4, 14),
        (W - 40, H - 10, 4.2, 18), (12, H - 50, 5.4, 16), (W // 2, 10, 1.6, 12),
        (W // 2 + 20, H - 12, 4.6, 14), (18, H // 2, 0.2, 15), (W - 16, H // 2 + 20, 3.1, 15),
    ]
    for x, y, ang, length in cracks:
        crack(draw, x, y, ang, length, hot + (230,), 2)
        crack(draw, x + 1, y + 1, ang + 0.2, length - 2, magenta + (180,), 1)

    # Corner void shards
    shards = [(22, 22), (W - 23, 22), (22, H - 23), (W - 23, H - 23)]
    for cx, cy in shards:
        draw.polygon(
            [(cx, cy - 14), (cx + 11, cy), (cx, cy + 14), (cx - 11, cy)],
            outline=hot + (255,),
        )
        draw.polygon(
            [(cx, cy - 7), (cx + 6, cy), (cx, cy + 7), (cx - 6, cy)],
            fill=magenta + (220,),
        )

    # Magenta energy wash near the rim
    wash = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    wp = wash.load()
    for y in range(H):
        for x in range(W):
            d = dist_to_edge(x, y)
            if 10 < d < 48:
                a = clamp((1.0 - (d - 10) / 38.0) * 55)
                wp[x, y] = (210, 28, 150, a)
    img = Image.alpha_composite(img, wash)

    # Sparse inner sparks so the overlay feels alive without covering the art
    spark = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    sp = spark.load()
    for i in range(70):
        x = 28 + (i * 37) % (W - 56)
        y = 28 + (i * 53) % (H - 56)
        if dist_to_edge(x, y) < 36:
            continue
        blend(sp, x, y, hot + (90,))
        blend(sp, x + 1, y, magenta + (50,))
    img = Image.alpha_composite(img, spark)
    img = img.filter(ImageFilter.SMOOTH)
    return img


def paint_gold_sheen():
    img = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    px = img.load()
    for y in range(64):
        for x in range(64):
            band = abs(((x + y * 0.35) % 64) - 32)
            a = clamp(max(0, 1.0 - band / 10.0) * 180)
            px[x, y] = (255, 228, 120, a)
    return img


def paint_chaos_glint():
    img = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    px = img.load()
    for y in range(64):
        for x in range(64):
            band = abs(((x * 1.2 - y * 0.4) % 64) - 32)
            a = clamp(max(0, 1.0 - band / 8.0) * 160)
            pulse = 0.6 + 0.4 * math.sin(x * 0.4 + y * 0.3)
            px[x, y] = (clamp(180 + 70 * pulse), clamp(30 + 40 * pulse), clamp(160 + 80 * pulse), a)
    return img


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    paint_gold().save(OUT / "gold_overlay.png")
    paint_chaos().save(OUT / "chaos_overlay.png")
    paint_gold_sheen().save(OUT / "gold_sheen.png")
    paint_chaos_glint().save(OUT / "chaos_glint.png")
    print("Wrote finish overlays to", OUT)


if __name__ == "__main__":
    main()
