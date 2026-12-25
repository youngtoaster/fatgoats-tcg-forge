#!/usr/bin/env python3
"""Render a side-by-side preview of Normal vs Chaos vs Solid Gold card finishes."""
from __future__ import annotations

from pathlib import Path

from PIL import Image, ImageDraw, ImageEnhance, ImageFilter, ImageFont

ROOT = Path(__file__).resolve().parents[1]
CARDS = ROOT / "src/main/resources/assets/fatgoats/textures/card"
FINISH = ROOT / "src/main/resources/assets/fatgoats/textures/finish"
OUT = Path("/cursor/stores/bot/card_overlays_preview.png")

CARD_IDS = [
    ("toaster", "Toaster"),
    ("camila", "Camila"),
    ("king_ritz", "King Ritz"),
]
COLS = ["Normal", "Chaos Pack Overlay", "Gold Pack (All-Gold)"]


def font(size, bold=False):
    candidates = [
        "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf" if bold else "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf",
        "/usr/share/fonts/truetype/liberation/LiberationSans-Bold.ttf" if bold else "/usr/share/fonts/truetype/liberation/LiberationSans-Regular.ttf",
    ]
    for path in candidates:
        if Path(path).is_file():
            return ImageFont.truetype(path, size)
    return ImageFont.load_default()


def gold_duotone(card: Image.Image) -> Image.Image:
    src = card.convert("RGBA")
    px = src.load()
    w, h = src.size
    out = Image.new("RGBA", (w, h))
    op = out.load()
    for y in range(h):
        for x in range(w):
            r, g, b, a = px[x, y]
            lum = 0.2126 * r + 0.7152 * g + 0.0722 * b
            # Keep a little original chroma so faces and lettering stay recognizable.
            gold_r = min(255, lum * 1.08 + 28)
            gold_g = min(255, lum * 0.78 + 12)
            gold_b = min(255, lum * 0.22)
            mix = 0.82
            op[x, y] = (
                int(r * (1 - mix) + gold_r * mix),
                int(g * (1 - mix) + gold_g * mix),
                int(b * (1 - mix) + gold_b * mix),
                a,
            )
    return ImageEnhance.Contrast(out).enhance(1.08)


def apply_finish(card: Image.Image, kind: str) -> Image.Image:
    base = card.convert("RGBA")
    if kind == "gold":
        base = gold_duotone(base)
        overlay = Image.open(FINISH / "gold_overlay.png").convert("RGBA").resize(base.size, Image.Resampling.LANCZOS)
        return Image.alpha_composite(base, overlay)
    if kind == "chaos":
        overlay = Image.open(FINISH / "chaos_overlay.png").convert("RGBA").resize(base.size, Image.Resampling.LANCZOS)
        return Image.alpha_composite(base, overlay)
    return base


def rounded_card(img: Image.Image, radius=18) -> Image.Image:
    mask = Image.new("L", img.size, 0)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, img.size[0] - 1, img.size[1] - 1), radius=radius, fill=255)
    out = Image.new("RGBA", img.size, (0, 0, 0, 0))
    out.paste(img, mask=mask)
    return out


def main():
    card_w, card_h = 280, 374
    pad_x, pad_y = 36, 28
    header_h = 118
    label_h = 42
    row_gap = 34
    cols = 3
    rows = len(CARD_IDS)
    width = pad_x * 2 + cols * card_w + (cols - 1) * 28
    height = header_h + rows * (card_h + label_h + row_gap) + 36
    canvas = Image.new("RGB", (width, height), (10, 12, 22))
    draw = ImageDraw.Draw(canvas)

    draw.text((pad_x, 28), "FatGoats TCG  ·  Pack-Exclusive Card Finishes", font=font(30, True), fill=(255, 226, 150))
    draw.text((pad_x, 70), "Original card faces stay untouched. Chaos and Gold are overlay / tint layers.", font=font(16), fill=(168, 184, 210))

    kinds = ["normal", "chaos", "gold"]
    accents = [(180, 190, 210), (240, 74, 210), (255, 210, 74)]

    for r, (card_id, title) in enumerate(CARD_IDS):
        face = Image.open(CARDS / f"{card_id}.png").convert("RGBA").resize((card_w, card_h), Image.Resampling.LANCZOS)
        y = header_h + r * (card_h + label_h + row_gap)
        for c, kind in enumerate(kinds):
            x = pad_x + c * (card_w + 28)
            rendered = rounded_card(apply_finish(face, kind))
            shadow = Image.new("RGBA", (card_w + 16, card_h + 16), (0, 0, 0, 0))
            ImageDraw.Draw(shadow).rounded_rectangle((4, 6, card_w + 10, card_h + 12), radius=20, fill=(0, 0, 0, 110))
            canvas.paste(shadow, (x - 6, y - 4), shadow)
            canvas.paste(rendered, (x, y), rendered)
            caption = f"{title}  ·  {COLS[c]}"
            draw.text((x, y + card_h + 10), caption, font=font(15, True), fill=accents[c])

    OUT.parent.mkdir(parents=True, exist_ok=True)
    canvas.save(OUT, "PNG")
    print("Wrote", OUT, canvas.size)


if __name__ == "__main__":
    main()
