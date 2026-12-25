#!/usr/bin/env python3
"""High-detail 64x64 FatGoats booster pack icons. Card faces are never touched."""
from __future__ import annotations

from pathlib import Path

from PIL import Image

OUT = Path(__file__).resolve().parents[1] / "src/main/resources/assets/fatgoats/textures/item"


class Pix:
    def __init__(self, size=64):
        self.size = size
        self.im = Image.new("RGBA", (size, size), (0, 0, 0, 0))
        self.p = self.im.load()

    def set(self, x, y, c):
        if 0 <= x < self.size and 0 <= y < self.size:
            self.p[x, y] = c

    def get(self, x, y):
        if 0 <= x < self.size and 0 <= y < self.size:
            return self.p[x, y]
        return (0, 0, 0, 0)

    def rect(self, x1, y1, x2, y2, c):
        for y in range(y1, y2 + 1):
            for x in range(x1, x2 + 1):
                self.set(x, y, c)

    def outline(self, color=(12, 10, 16, 255)):
        src = self.im.copy()
        sp = src.load()
        for y in range(self.size):
            for x in range(self.size):
                if sp[x, y][3]:
                    continue
                for dx, dy in ((-1, 0), (1, 0), (0, -1), (0, 1)):
                    nx, ny = x + dx, y + dy
                    if 0 <= nx < self.size and 0 <= ny < self.size and sp[nx, ny][3]:
                        self.p[x, y] = color
                        break


def mix(a, b, t):
    return tuple(int(a[i] + (b[i] - a[i]) * t) for i in range(3)) + (255,)


def paint_pack(path, body, body_hi, body_lo, crimp, seal, window, emblem, accent):
    p = Pix(64)
    # Tall foil pouch silhouette.
    x1, x2, y1, y2 = 16, 47, 4, 59
    for y in range(y1, y2 + 1):
        for x in range(x1, x2 + 1):
            # cylindrical foil shading
            u = (x - x1) / (x2 - x1)
            if u < 0.18:
                c = mix(body_hi, body, u / 0.18)
            elif u > 0.78:
                c = mix(body, body_lo, (u - 0.78) / 0.22)
            else:
                c = body
            # subtle vertical foil grain
            if (x + y * 3) % 11 == 0:
                c = mix(c, body_hi, 0.18)
            p.set(x, y, c)

    # Crimped foil teeth, top and bottom.
    for x in range(x1, x2 + 1):
        tooth = 2 if ((x - x1) // 2) % 2 == 0 else 0
        for y in range(y1, y1 + 6):
            p.set(x, y, crimp if y > y1 + tooth else mix(crimp, (255, 255, 255, 255), 0.25))
        for y in range(y2 - 5, y2 + 1):
            p.set(x, y, mix(crimp, body_lo, 0.25) if y < y2 - tooth else crimp)
        if (x - x1) % 4 == 0:
            p.set(x, y1 + 1, mix(crimp, (255, 255, 255, 255), 0.45))
            p.set(x, y2 - 1, mix(crimp, body_lo, 0.2))

    # Gold / accent seal line under the top crimp.
    p.rect(x1 + 1, 12, x2 - 1, 14, seal)
    p.rect(x1 + 1, 12, x2 - 1, 12, mix(seal, (255, 255, 255, 255), 0.35))

    # Side foil seams.
    for y in range(15, 54):
        p.set(x1, y, body_lo)
        p.set(x1 + 1, y, mix(body, body_hi, 0.35))
        p.set(x2, y, body_lo)
        p.set(x2 - 1, y, mix(body, body_lo, 0.4))

    # Window and thematic emblem.
    p.rect(23, 22, 40, 42, window)
    p.rect(24, 23, 39, 41, mix(window, (8, 12, 24, 255), 0.55))
    p.rect(23, 22, 40, 22, mix(window, (255, 255, 255, 255), 0.35))
    p.rect(23, 42, 40, 42, mix(window, (0, 0, 0, 255), 0.35))

    # Goat-head emblem: horns, ears, face, eyes.
    for x, y in emblem:
        p.set(x, y, accent)

    # Foil sparkles.
    for x, y in ((20, 18), (43, 20), (21, 48), (42, 50), (34, 17)):
        p.set(x, y, (255, 244, 196, 255))
        p.set(x + 1, y, mix(accent, (255, 255, 255, 255), 0.4))

    # Diagonal foil sheen baked lightly into the art.
    for i in range(18):
        x = 20 + i
        y = 16 + i // 2
        cur = p.get(x, y)
        if cur[3]:
            p.set(x, y, mix(cur, (255, 255, 255, 255), 0.22))

    p.outline()
    p.im.save(path)


def goat_emblem():
    pts = []
    # horns
    for x, y in ((27, 27), (28, 26), (29, 27), (34, 27), (35, 26), (36, 27)):
        pts.append((x, y))
    # ears
    for x, y in ((26, 29), (37, 29)):
        pts.append((x, y))
    # head
    for y in range(28, 36):
        for x in range(28, 36):
            if 29 <= x <= 34 or y >= 30:
                pts.append((x, y))
    # eyes / blaze
    pts.extend([(30, 31), (33, 31), (31, 33), (32, 33)])
    # beard
    pts.extend([(31, 36), (32, 36), (31, 37), (32, 37)])
    return pts


def crown_emblem():
    pts = []
    for x in range(27, 37):
        pts.append((x, 34))
        pts.append((x, 35))
    for x, y in ((27, 33), (29, 30), (31, 28), (33, 30), (35, 33), (36, 33)):
        pts.append((x, y))
    pts.extend([(31, 31), (32, 31), (31, 32), (32, 32)])
    return pts


def chaos_emblem():
    pts = []
    # die face
    for y in range(28, 37):
        for x in range(28, 36):
            if x in (28, 35) or y in (28, 36):
                pts.append((x, y))
    pts.extend([(30, 30), (33, 30), (31, 32), (32, 32), (30, 34), (33, 34)])
    return pts


def main():
    paint_pack(
        OUT / "booster_pack.png",
        body=(28, 86, 176, 255),
        body_hi=(78, 148, 220, 255),
        body_lo=(14, 42, 96, 255),
        crimp=(18, 52, 112, 255),
        seal=(232, 188, 72, 255),
        window=(64, 214, 206, 255),
        emblem=goat_emblem(),
        accent=(255, 226, 140, 255),
    )
    paint_pack(
        OUT / "god_pack.png",
        body=(196, 148, 42, 255),
        body_hi=(244, 210, 96, 255),
        body_lo=(120, 82, 18, 255),
        crimp=(140, 98, 24, 255),
        seal=(255, 236, 170, 255),
        window=(255, 226, 140, 255),
        emblem=crown_emblem(),
        accent=(255, 248, 220, 255),
    )
    paint_pack(
        OUT / "chaos_pack.png",
        body=(124, 42, 156, 255),
        body_hi=(186, 92, 210, 255),
        body_lo=(68, 18, 92, 255),
        crimp=(78, 22, 104, 255),
        seal=(255, 140, 220, 255),
        window=(232, 112, 196, 255),
        emblem=chaos_emblem(),
        accent=(255, 220, 120, 255),
    )
    print("Painted 64x64 booster, god, and chaos pack icons.")


if __name__ == "__main__":
    main()
