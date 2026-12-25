#!/usr/bin/env python3
"""High-craft Arcane-Esports colosseum block textures. Card faces are never touched."""
from __future__ import annotations

from pathlib import Path

from PIL import Image

OUT = Path(__file__).resolve().parents[1] / "src/main/resources/assets/fatgoats/textures/block"


def C(r, g, b, a=255):
    return (int(r), int(g), int(b), int(a))


def mix(a, b, t):
    t = max(0.0, min(1.0, t))
    return C(a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t, a[2] + (b[2] - a[2]) * t, a[3] + (b[3] - a[3]) * t)


def shade(c, f):
    return C(c[0] * f, c[1] * f, c[2] * f, c[3])


class Pix:
    def __init__(self, w, h, fill=(0, 0, 0, 0)):
        self.w, self.h = w, h
        self.im = Image.new("RGBA", (w, h), fill)
        self.p = self.im.load()

    def set(self, x, y, c):
        if 0 <= x < self.w and 0 <= y < self.h:
            self.p[x, y] = c

    def get(self, x, y):
        return self.p[x, y] if 0 <= x < self.w and 0 <= y < self.h else (0, 0, 0, 0)

    def rect(self, x1, y1, x2, y2, c):
        for y in range(y1, y2 + 1):
            for x in range(x1, x2 + 1):
                self.set(x, y, c)

    def hline(self, x1, x2, y, c):
        for x in range(x1, x2 + 1):
            self.set(x, y, c)

    def vline(self, x, y1, y2, c):
        for y in range(y1, y2 + 1):
            self.set(x, y, c)

    def save(self, name):
        self.im.save(OUT / name)


SLATE = C(16, 20, 30)
SLATE_HI = C(46, 56, 74)
SLATE_LO = C(8, 10, 16)
TITAN = C(38, 46, 62)
TITAN_HI = C(92, 108, 132)
TITAN_LO = C(18, 22, 32)
GOLD = C(212, 164, 68)
GOLD_HI = C(255, 228, 148)
GOLD_LO = C(118, 78, 22)
GOLD_MID = C(176, 124, 40)
CYAN = C(64, 232, 246)
CYAN_HI = C(186, 252, 255)
CYAN_LO = C(18, 92, 112)
AMBER = C(255, 176, 58)
MAGENTA = C(228, 78, 196)
MAGENTA_LO = C(92, 22, 78)
OBSIDIAN = C(12, 14, 22)


def grain(x, y, seed=0):
    n = (x * 17 + y * 31 + seed * 13) & 15
    return (n - 7) / 48.0


def stone(x, y, base=SLATE, seed=0):
    return mix(base, SLATE_HI if grain(x, y, seed) > 0 else SLATE_LO, abs(grain(x, y, seed)))


def gold_pixel(x, y, lit=0.55):
    spec = 0.35 + 0.65 * max(0.0, 1.0 - abs(((x + y) % 8) - 3) / 4.0)
    return mix(GOLD_LO, GOLD_HI, min(1.0, lit * spec + 0.15))


def bevel_rect(p, x1, y1, x2, y2, fill, hi, lo):
    p.rect(x1, y1, x2, y2, fill)
    p.hline(x1, x2, y1, hi)
    p.vline(x1, y1, y2, hi)
    p.hline(x1, x2, y2, lo)
    p.vline(x2, y1, y2, lo)


def floor_frame(phase):
    p = Pix(32, 32, OBSIDIAN)
    for y in range(32):
        for x in range(32):
            p.set(x, y, stone(x, y, SLATE, 2))
    # four inlaid plates
    for ty in (2, 17):
        for tx in (2, 17):
            bevel_rect(p, tx, ty, tx + 12, ty + 12, mix(SLATE, TITAN, 0.35), SLATE_HI, SLATE_LO)
            p.rect(tx + 2, ty + 2, tx + 10, ty + 10, mix(OBSIDIAN, SLATE, 0.4))
    # gold grout
    for i in range(32):
        p.set(i, 0, gold_pixel(i, 0, 0.9))
        p.set(i, 15, gold_pixel(i, 15, 0.7))
        p.set(i, 16, gold_pixel(i, 16, 0.45))
        p.set(i, 31, gold_pixel(i, 31, 0.35))
        p.set(0, i, gold_pixel(0, i, 0.85))
        p.set(15, i, gold_pixel(15, i, 0.65))
        p.set(16, i, gold_pixel(16, i, 0.4))
        p.set(31, i, gold_pixel(31, i, 0.3))
    # holographic circuit chase
    traces = [
        (4, 8, 12, 8), (8, 4, 8, 12),
        (19, 8, 27, 8), (23, 4, 23, 12),
        (4, 23, 12, 23), (8, 19, 8, 27),
        (19, 23, 27, 23), (23, 19, 23, 27),
        (12, 15, 19, 16),
    ]
    for i, (x1, y1, x2, y2) in enumerate(traces):
        on = ((i + phase) % 4) != 0
        core = CYAN_HI if on else CYAN_LO
        glow = CYAN if on else mix(CYAN_LO, OBSIDIAN, 0.4)
        if x1 == x2:
            for y in range(min(y1, y2), max(y1, y2) + 1):
                p.set(x1, y, core)
                p.set(x1 - 1, y, glow)
                p.set(x1 + 1, y, mix(glow, OBSIDIAN, 0.45))
        else:
            for x in range(min(x1, x2), max(x1, x2) + 1):
                p.set(x, y1, core)
                p.set(x, y1 - 1, glow)
                p.set(x, y1 + 1, mix(glow, OBSIDIAN, 0.45))
    # pulsing center emblem
    pulse = 1.0 if phase % 2 == 0 else 0.72
    emblem = mix(GOLD, GOLD_HI, pulse)
    p.rect(13, 13, 18, 18, GOLD_LO)
    p.rect(14, 14, 17, 17, emblem)
    p.set(15, 15, CYAN_HI if phase % 2 == 0 else AMBER)
    p.set(16, 16, CYAN if phase % 2 else MAGENTA)
    p.set(14, 14, GOLD_HI)
    p.set(17, 17, GOLD_LO)
    return p


def carpet_frame(phase):
    p = Pix(32, 32, MAGENTA_LO)
    for y in range(32):
        for x in range(32):
            weave = 0.18 if ((x + y) & 1) == 0 else 0.0
            nap = 0.08 if ((x * 3 + y + phase) % 5) == 0 else 0.0
            p.set(x, y, mix(C(58, 16, 52), C(96, 28, 78), 0.35 + weave + nap))
    # gold border with bevel
    for i in range(32):
        p.set(i, 0, gold_pixel(i, 0, 0.95))
        p.set(i, 1, gold_pixel(i, 1, 0.7))
        p.set(i, 30, gold_pixel(i, 30, 0.4))
        p.set(i, 31, gold_pixel(i, 31, 0.3))
        p.set(0, i, gold_pixel(0, i, 0.9))
        p.set(1, i, gold_pixel(1, i, 0.65))
        p.set(30, i, gold_pixel(30, i, 0.38))
        p.set(31, i, gold_pixel(31, i, 0.28))
    # duel zone diamonds
    for cx, cy, col in ((8, 8, CYAN), (23, 8, AMBER), (8, 23, AMBER), (23, 23, CYAN)):
        for dy in range(-3, 4):
            for dx in range(-3, 4):
                if abs(dx) + abs(dy) <= 3:
                    p.set(cx + dx, cy + dy, mix(col, MAGENTA_LO, abs(dx) + abs(dy) / 5))
        p.set(cx, cy, CYAN_HI if (phase + cx) % 2 == 0 else GOLD_HI)
    # center emblem
    p.rect(13, 13, 18, 18, GOLD_LO)
    p.rect(14, 14, 17, 17, GOLD if phase % 2 == 0 else GOLD_HI)
    p.set(15, 15, MAGENTA)
    p.set(16, 16, CYAN_HI)
    # traveling stitch
    p.set((6 + phase * 3) % 32, 15, CYAN_HI)
    p.set(16, (6 + phase * 2) % 32, AMBER)
    return p


def felt_frame(phase):
    p = Pix(32, 32, C(8, 22, 28))
    for y in range(32):
        for x in range(32):
            felt = 0.12 if ((x + y * 2) % 3) == 0 else 0.0
            p.set(x, y, mix(C(10, 32, 40), C(18, 58, 68), 0.4 + felt + grain(x, y, 4) * 0.4))
    # metallic rim
    for i in range(32):
        p.set(i, 0, gold_pixel(i, 0, 0.8))
        p.set(i, 31, gold_pixel(i, 31, 0.3))
        p.set(0, i, mix(CYAN, GOLD, 0.25))
        p.set(31, i, CYAN_LO)
    # circuit lanes
    for lane in (6, 15, 16, 25):
        on = ((lane + phase) % 3) != 0
        col = CYAN_HI if on else CYAN_LO
        p.hline(2, 29, lane, col)
        p.hline(2, 29, lane + 1 if lane < 30 else lane, mix(col, C(8, 22, 28), 0.45))
    # zone boxes
    for x1, y1 in ((3, 3), (19, 3), (3, 19), (19, 19)):
        bevel_rect(p, x1, y1, x1 + 9, y1 + 9, C(12, 40, 50), CYAN, CYAN_LO)
        p.rect(x1 + 2, y1 + 2, x1 + 7, y1 + 7, C(8, 26, 34))
    p.rect(13, 13, 18, 18, GOLD_LO)
    p.rect(14, 14, 17, 17, GOLD_HI if phase % 2 == 0 else AMBER)
    p.set(15, 15, CYAN_HI)
    return p


def pillar():
    p = Pix(32, 32, SLATE)
    for y in range(32):
        for x in range(32):
            # cylindrical lighting
            nx = (x - 15.5) / 15.5
            lit = 0.42 + 0.5 * (1.0 - abs(nx + 0.18))
            p.set(x, y, mix(SLATE_LO, SLATE_HI, lit + grain(x, y, 1) * 0.15))
    # recessed cyan conduits
    for x in (6, 7, 24, 25):
        for y in range(4, 28):
            core = CYAN_HI if x in (7, 24) else CYAN
            p.set(x, y, core if (y + x) % 5 else CYAN_LO)
            p.set(x - 1 if x < 16 else x + 1, y, mix(CYAN_LO, SLATE, 0.35))
    # gold fluting
    for x in (11, 12, 19, 20):
        for y in range(3, 29):
            p.set(x, y, gold_pixel(x, y, 0.55 + 0.2 * ((y // 4) % 2)))
    # capital and base bands
    for y in range(0, 4):
        for x in range(32):
            p.set(x, y, gold_pixel(x, y, 0.95 - y * 0.08))
    for y in range(28, 32):
        for x in range(32):
            p.set(x, y, gold_pixel(x, y, 0.4 + (31 - y) * 0.08))
    p.hline(0, 31, 4, GOLD_HI)
    p.hline(0, 31, 27, GOLD_LO)
    # crown jewel
    p.rect(14, 1, 17, 2, CYAN_HI)
    return p


def wall():
    p = Pix(32, 32, SLATE)
    for y in range(32):
        for x in range(32):
            p.set(x, y, stone(x, y, mix(SLATE, TITAN, 0.25), 3))
    # titanium frame
    bevel_rect(p, 0, 0, 31, 31, mix(TITAN, SLATE, 0.3), TITAN_HI, TITAN_LO)
    bevel_rect(p, 3, 3, 28, 28, SLATE, SLATE_HI, SLATE_LO)
    # recessed panel
    for y in range(5, 27):
        for x in range(5, 27):
            p.set(x, y, mix(OBSIDIAN, SLATE, 0.35 + grain(x, y, 8) * 0.2))
    # gold rivets
    for x, y in ((2, 2), (29, 2), (2, 29), (29, 29), (15, 2), (15, 29), (2, 15), (29, 15)):
        p.set(x, y, GOLD_HI)
        p.set(x + 1, y, GOLD)
        p.set(x, y + 1, GOLD_LO)
    # emissive conduit
    p.hline(6, 25, 15, CYAN)
    p.hline(6, 25, 16, CYAN_HI)
    p.hline(6, 25, 17, CYAN_LO)
    p.set(8, 16, AMBER)
    p.set(23, 16, MAGENTA)
    return p


def bleacher():
    p = Pix(32, 32, C(42, 22, 28))
    for y in range(32):
        band = y // 8
        base = mix(C(48, 24, 30), C(86, 46, 40), 0.25 + band * 0.18)
        for x in range(32):
            seat = mix(base, C(28, 16, 20), 0.15 if (x % 8) in (0, 7) else 0.0)
            p.set(x, y, mix(seat, C(110, 62, 48), grain(x, y, 6) * 0.2 + 0.1))
    for y in (0, 8, 16, 24):
        for x in range(32):
            p.set(x, y, gold_pixel(x, y, 0.9))
            p.set(x, y + 1, gold_pixel(x, y + 1, 0.55))
            p.set(x, min(31, y + 7), C(22, 12, 16))
    # seat cushions
    for y in (3, 11, 19, 27):
        for x in range(1, 31):
            if x % 8 not in (0, 1):
                p.set(x, y, mix(C(92, 28, 48), MAGENTA, 0.25))
                p.set(x, y + 1, C(64, 18, 36))
    return p


def light_strip():
    p = Pix(32, 64)
    for frame in range(2):
        oy = frame * 32
        for y in range(32):
            for x in range(32):
                p.set(x, oy + y, mix(TITAN_LO, TITAN, 0.3 + grain(x, y, frame) * 0.2))
        # housing bevel
        bevel_rect(p, 0, oy, 31, oy + 31, TITAN, TITAN_HI, TITAN_LO)
        p.rect(3, oy + 3, 28, oy + 28, OBSIDIAN)
        # gold yoke
        p.rect(1, oy + 1, 30, oy + 3, GOLD)
        p.rect(1, oy + 28, 30, oy + 30, GOLD_LO)
        # lamp core
        glow = AMBER if frame == 0 else GOLD_HI
        for y in range(oy + 8, oy + 24):
            for x in range(6, 26):
                d = abs(x - 15.5) / 10 + abs(y - (oy + 15.5)) / 9
                p.set(x, y, mix(C(255, 248, 220), glow, min(1.0, d)))
        p.rect(12, oy + 12, 19, oy + 19, C(255, 252, 236))
        # cyan/magenta status lamps
        p.rect(4, oy + 14, 5, oy + 17, CYAN_HI)
        p.rect(26, oy + 14, 27, oy + 17, MAGENTA)
        # specular
        p.hline(8, 14, oy + 9, C(255, 255, 255))
    return p


def glass():
    p = Pix(32, 32)
    for y in range(32):
        for x in range(32):
            streak = 0.35 if ((x + y * 2) % 9) == 0 else 0.0
            a = 48 + int(40 * streak) + (8 if 4 < x < 27 and 4 < y < 27 else 0)
            p.set(x, y, C(150, 214, 232, a))
    # neon trim
    for i in range(32):
        p.set(i, 0, C(64, 232, 246, 230))
        p.set(i, 1, C(186, 252, 255, 160))
        p.set(i, 30, C(18, 92, 112, 200))
        p.set(i, 31, C(212, 164, 68, 230))
        p.set(0, i, C(255, 228, 148, 220))
        p.set(31, i, C(118, 78, 22, 220))
    # specular slash
    for i in range(6, 22):
        p.set(i, 8 + (i - 6) // 3, C(255, 255, 255, 170))
        p.set(i + 1, 8 + (i - 6) // 3, C(220, 250, 255, 90))
    return p


def gold_trim():
    p = Pix(32, 32, GOLD)
    for y in range(32):
        for x in range(32):
            brushed = 0.15 * (((x * 2 + y) % 5) - 2)
            spec = 0.55 + 0.4 * max(0.0, 1.0 - abs(((x + y * 2) % 10) - 4) / 5.0)
            p.set(x, y, mix(GOLD_LO, GOLD_HI, min(1.0, spec + brushed)))
    p.hline(0, 31, 0, GOLD_HI)
    p.hline(0, 31, 1, mix(GOLD_HI, GOLD, 0.4))
    p.hline(0, 31, 30, GOLD_LO)
    p.hline(0, 31, 31, shade(GOLD_LO, 0.7))
    p.vline(0, 0, 31, GOLD_HI)
    p.vline(31, 0, 31, GOLD_LO)
    # rivets
    for x, y in ((4, 4), (27, 4), (4, 27), (27, 27), (15, 15)):
        p.set(x, y, C(255, 244, 200))
        p.set(x + 1, y + 1, GOLD_LO)
    return p


def jumbo_frame():
    p = Pix(32, 32, TITAN)
    for y in range(32):
        for x in range(32):
            p.set(x, y, mix(TITAN_LO, TITAN_HI, 0.25 + grain(x, y, 9) * 0.2))
    bevel_rect(p, 0, 0, 31, 31, TITAN, GOLD_HI, GOLD_LO)
    bevel_rect(p, 3, 3, 28, 28, OBSIDIAN, CYAN, CYAN_LO)
    p.rect(5, 5, 26, 26, C(6, 10, 18))
    p.hline(6, 25, 6, CYAN_HI)
    p.hline(6, 25, 25, MAGENTA)
    for x, y in ((1, 1), (30, 1), (1, 30), (30, 30)):
        p.set(x, y, GOLD_HI)
    return p


def jumbo_core():
    p = Pix(32, 32, OBSIDIAN)
    for y in range(32):
        for x in range(32):
            d = ((x - 15.5) ** 2 + (y - 15.5) ** 2) ** 0.5
            p.set(x, y, mix(CYAN_HI, MAGENTA, min(1.0, d / 18)))
    bevel_rect(p, 0, 0, 31, 31, mix(CYAN, MAGENTA, 0.4), GOLD_HI, GOLD_LO)
    p.rect(11, 11, 20, 20, GOLD)
    p.rect(13, 13, 18, 18, GOLD_HI)
    p.set(15, 15, C(255, 255, 255))
    p.set(16, 16, CYAN_HI)
    return p


def holo_pad():
    p = Pix(32, 64)
    for frame in range(2):
        oy = frame * 32
        for y in range(32):
            for x in range(32):
                p.set(x, oy + y, mix(C(6, 14, 24), C(12, 28, 40), 0.4 + grain(x, y, frame)))
        bevel_rect(p, 1, oy + 1, 30, oy + 30, C(10, 22, 34), GOLD, GOLD_LO)
        ring = CYAN_HI if frame == 0 else MAGENTA
        for i in range(6, 26):
            p.set(i, oy + 6, ring)
            p.set(i, oy + 25, ring)
            p.set(6, oy + i, ring)
            p.set(25, oy + i, ring)
        p.rect(12, oy + 12, 19, oy + 19, GOLD_LO)
        p.rect(13, oy + 13, 18, oy + 18, GOLD_HI if frame == 0 else AMBER)
        p.set(15, oy + 15, CYAN_HI)
        p.set(16, oy + 16, ring)
    return p


def obsidian_gold():
    p = Pix(32, 32, OBSIDIAN)
    for y in range(32):
        for x in range(32):
            p.set(x, y, stone(x, y, OBSIDIAN, 11))
    bevel_rect(p, 0, 0, 31, 31, mix(OBSIDIAN, SLATE, 0.3), SLATE_HI, SLATE_LO)
    for i in range(32):
        p.set(i, 0, gold_pixel(i, 0, 0.9))
        p.set(i, 31, gold_pixel(i, 31, 0.3))
        p.set(0, i, gold_pixel(0, i, 0.85))
        p.set(31, i, gold_pixel(31, i, 0.28))
    p.hline(4, 27, 15, CYAN)
    p.hline(4, 27, 16, CYAN_LO)
    p.rect(14, 14, 17, 17, GOLD_HI)
    return p


def brass():
    p = Pix(32, 32, GOLD_MID)
    for y in range(32):
        for x in range(32):
            brushed = ((x + y * 3) % 6) / 8.0
            p.set(x, y, mix(C(96, 68, 28), C(214, 168, 78), 0.35 + brushed))
    p.hline(0, 31, 0, GOLD_HI)
    p.hline(0, 31, 31, GOLD_LO)
    return p


def write_anim(name, frametime=3):
    (OUT / f"{name}.png.mcmeta").write_text(
        '{\n  "animation": {\n    "frametime": %d,\n    "interpolate": true\n  }\n}\n' % frametime
    )


def stack_frames(frames, name):
    w, h = frames[0].w, frames[0].h
    sheet = Image.new("RGBA", (w, h * len(frames)))
    for i, fr in enumerate(frames):
        sheet.paste(fr.im, (0, i * h))
    sheet.save(OUT / name)


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    stack_frames([floor_frame(i) for i in range(4)], "arena_floor_tile.png")
    write_anim("arena_floor_tile", 3)
    stack_frames([carpet_frame(i) for i in range(4)], "arena_carpet.png")
    write_anim("arena_carpet", 3)
    stack_frames([felt_frame(i) for i in range(4)], "duel_felt.png")
    write_anim("duel_felt", 4)
    pillar().save("arena_pillar.png")
    wall().save("arena_wall_panel.png")
    bleacher().save("arena_bleacher.png")
    light_strip().save("arena_light_strip.png")
    glass().save("arena_rail_glass.png")
    gold_trim().save("arena_trim_gold.png")
    jumbo_frame().save("arena_jumbotron_frame.png")
    jumbo_core().save("arena_jumbotron_core.png")
    holo_pad().save("holo_pad.png")
    obsidian_gold().save("obsidian_gold.png")
    brass().save("brass.png")
    print("Wrote v27 arena textures")


if __name__ == "__main__":
    main()
