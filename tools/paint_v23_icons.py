#!/usr/bin/env python3
"""Hand-crafted v23 item icons. Card face textures are never touched."""
from __future__ import annotations

from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parents[1]
OUT = ROOT / "src/main/resources/assets/fatgoats/textures/item"

# Shared ink outline and lighting.
K = (18, 16, 22, 255)
W = (248, 244, 232, 255)
G1 = (255, 226, 140, 255)
G2 = (232, 184, 72, 255)
G3 = (168, 120, 36, 255)
C1 = (170, 250, 242, 255)
C2 = (64, 214, 206, 255)
C3 = (24, 128, 132, 255)


class Pix:
    def __init__(self):
        self.im = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
        self.p = self.im.load()

    def set(self, x, y, c):
        if 0 <= x < 32 and 0 <= y < 32 and c[3]:
            self.p[x, y] = c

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

    def line(self, x1, y1, x2, y2, c):
        dx, dy = abs(x2 - x1), abs(y2 - y1)
        sx = 1 if x1 < x2 else -1
        sy = 1 if y1 < y2 else -1
        err = dx - dy
        while True:
            self.set(x1, y1, c)
            if x1 == x2 and y1 == y2:
                break
            e2 = 2 * err
            if e2 > -dy:
                err -= dy
                x1 += sx
            if e2 < dx:
                err += dx
                y1 += sy

    def circ(self, cx, cy, r, c, fill=True):
        for y in range(cy - r, cy + r + 1):
            for x in range(cx - r, cx + r + 1):
                d = (x - cx) ** 2 + (y - cy) ** 2
                if fill and d <= r * r + r:
                    self.set(x, y, c)
                elif not fill and abs(d - r * r) <= r + 1:
                    self.set(x, y, c)

    def outline(self, color=K):
        src = self.im.copy()
        sp = src.load()
        for y in range(32):
            for x in range(32):
                if sp[x, y][3]:
                    continue
                for dx, dy in ((-1, 0), (1, 0), (0, -1), (0, 1)):
                    nx, ny = x + dx, y + dy
                    if 0 <= nx < 32 and 0 <= ny < 32 and sp[nx, ny][3]:
                        self.p[x, y] = color
                        break

    def save(self, name):
        self.outline()
        self.im.save(OUT / f"{name}.png")


def card(p: Pix, x, y, w=7, h=10, face=(236, 214, 150, 255), back=(48, 72, 128, 255)):
    p.rect(x, y, x + w - 1, y + h - 1, back)
    p.rect(x + 1, y + 1, x + w - 2, y + h - 2, face)
    p.hline(x + 2, x + w - 3, y + 3, (196, 92, 72, 255))
    p.hline(x + 2, x + w - 4, y + 5, (92, 72, 48, 255))


def pack(p: Pix, body, band, seal, mark):
    p.rect(9, 3, 22, 28, body)
    p.rect(10, 4, 21, 6, band)
    p.hline(10, 21, 8, seal)
    p.rect(12, 12, 19, 22, mark)
    p.set(11, 5, W)
    p.set(20, 26, G1)


# --- tools / handhelds -------------------------------------------------------

def trading_card_book(p):
    p.rect(7, 4, 25, 28, (112, 36, 52, 255))
    p.rect(9, 6, 23, 26, (148, 48, 64, 255))
    p.rect(7, 4, 11, 28, G2)
    p.circ(9, 9, 1, G3)
    p.circ(9, 16, 1, G3)
    p.circ(9, 23, 1, G3)
    p.rect(13, 8, 22, 20, (40, 56, 88, 255))
    card(p, 14, 9, 8, 10)
    p.hline(13, 22, 22, G1)
    p.set(20, 24, C2)


def admin_book(p):
    p.rect(6, 5, 25, 27, (36, 28, 72, 255))
    p.rect(8, 7, 23, 25, (52, 40, 104, 255))
    p.rect(6, 5, 9, 27, G2)
    p.rect(12, 10, 21, 16, W)
    p.hline(13, 20, 12, (40, 40, 80, 255))
    p.hline(13, 19, 14, (40, 40, 80, 255))
    p.circ(17, 22, 2, G1)
    p.set(17, 22, (180, 40, 48, 255))


def booster_pack(p):
    pack(p, (28, 86, 168, 255), (16, 52, 112, 255), G1, C2)
    p.rect(13, 14, 18, 20, (20, 48, 96, 255))
    p.set(15, 16, G1)
    p.set(16, 17, G1)
    p.set(21, 3, (0, 0, 0, 0))
    p.set(22, 4, G1)
    p.line(18, 3, 22, 7, W)


def god_pack(p):
    pack(p, (176, 132, 36, 255), (120, 84, 20, 255), W, G1)
    p.rect(12, 2, 19, 5, G2)
    p.set(13, 1, G1)
    p.set(16, 0, W)
    p.set(19, 1, G1)
    p.rect(13, 14, 18, 20, G3)
    p.set(15, 16, W)
    p.set(16, 17, W)


def chaos_pack(p):
    pack(p, (124, 40, 156, 255), (76, 20, 104, 255), (255, 140, 220, 255), (72, 20, 96, 255))
    p.set(9, 3, (124, 40, 156, 255))
    p.set(22, 4, (0, 0, 0, 0))
    p.set(21, 3, (255, 140, 220, 255))
    p.set(14, 15, W)
    p.set(17, 15, W)
    p.set(15, 18, (255, 140, 220, 255))
    p.set(16, 18, (255, 140, 220, 255))
    p.set(13, 20, C1)
    p.set(18, 20, G1)
    p.line(11, 10, 20, 12, (255, 140, 220, 255))


def card_slab(p):
    p.rect(8, 2, 23, 29, (176, 214, 226, 230))
    p.rect(10, 4, 21, 22, (36, 52, 84, 255))
    card(p, 11, 6, 10, 14)
    p.rect(10, 23, 21, 27, (28, 36, 52, 255))
    p.hline(12, 19, 25, G1)
    p.set(9, 3, W)
    p.set(22, 3, W)


def golden_slab(p):
    p.rect(8, 2, 23, 29, G2)
    p.rect(10, 4, 21, 22, (120, 84, 20, 255))
    card(p, 11, 6, 10, 14, face=G1, back=G3)
    p.rect(10, 23, 21, 27, G3)
    p.hline(12, 19, 25, W)
    p.set(9, 3, W)
    p.circ(16, 5, 1, W)


def card_restorer(p):
    p.rect(12, 14, 19, 28, (48, 140, 132, 255))
    p.rect(13, 15, 18, 27, C2)
    p.rect(11, 10, 20, 15, (236, 220, 188, 255))
    p.circ(16, 8, 4, (244, 232, 204, 255))
    p.circ(16, 8, 2, C1)
    p.set(14, 6, W)


def foil_spray(p):
    p.rect(12, 11, 20, 28, (196, 64, 140, 255))
    p.rect(13, 12, 19, 27, (232, 96, 168, 255))
    p.rect(13, 6, 18, 11, G2)
    p.rect(18, 7, 24, 9, C2)
    p.set(25, 6, C1)
    p.set(26, 8, G1)
    p.set(24, 11, (255, 160, 220, 255))
    p.hline(14, 18, 18, W)


def shard_pouch(p):
    p.rect(8, 12, 23, 27, (108, 64, 40, 255))
    p.rect(9, 13, 22, 26, (140, 84, 48, 255))
    p.rect(10, 8, 21, 13, (92, 52, 32, 255))
    p.hline(11, 20, 9, G2)
    p.circ(16, 19, 3, C2)
    p.set(16, 18, C1)
    p.set(12, 22, C3)
    p.set(20, 21, G1)


def merchant_bell(p):
    p.rect(14, 3, 17, 6, G3)
    p.circ(16, 6, 2, G2)
    p.rect(10, 8, 21, 12, G2)
    p.rect(8, 12, 23, 20, G2)
    p.rect(7, 19, 24, 22, G3)
    p.hline(9, 22, 10, G1)
    p.circ(16, 23, 2, (80, 48, 16, 255))
    p.set(12, 13, G1)


def card_magnet(p):
    p.rect(7, 8, 12, 22, (196, 48, 56, 255))
    p.rect(19, 8, 24, 22, (196, 48, 56, 255))
    p.rect(7, 8, 24, 13, (196, 48, 56, 255))
    p.rect(7, 20, 12, 25, (220, 220, 228, 255))
    p.rect(19, 20, 24, 25, (220, 220, 228, 255))
    p.hline(8, 11, 9, (240, 120, 120, 255))
    p.set(16, 10, C1)


def party_popper(p):
    p.rect(6, 22, 12, 28, (196, 64, 140, 255))
    p.line(10, 22, 20, 8, (232, 96, 168, 255))
    p.line(12, 23, 22, 9, (196, 64, 140, 255))
    p.rect(18, 5, 25, 12, G2)
    p.rect(19, 6, 24, 10, G1)
    p.set(27, 4, G1)
    p.set(28, 8, C1)
    p.set(26, 13, (255, 140, 220, 255))
    p.set(29, 15, G2)
    p.set(24, 16, C2)
    p.set(22, 3, W)


def card_cracker(p):
    p.rect(6, 22, 12, 28, (92, 56, 32, 255))
    p.rect(19, 22, 25, 28, (92, 56, 32, 255))
    p.line(9, 22, 14, 12, (176, 184, 196, 255))
    p.line(22, 22, 17, 12, (176, 184, 196, 255))
    p.rect(12, 8, 19, 13, G2)
    p.rect(13, 6, 18, 9, (196, 48, 56, 255))
    p.set(15, 10, W)
    p.set(16, 7, G1)


def card_sleeve(p):
    p.rect(9, 6, 22, 28, (150, 220, 230, 90))
    p.rect(10, 7, 21, 27, (180, 236, 240, 70))
    card(p, 12, 9, 8, 15)
    p.hline(9, 22, 6, W)
    p.set(11, 8, (220, 244, 255, 200))
    p.set(20, 26, C1)
    p.set(8, 5, (150, 220, 230, 120))
    p.set(23, 5, (150, 220, 230, 120))


def card_duplicator(p):
    card(p, 7, 8, 9, 13, face=(220, 196, 140, 255), back=(72, 36, 48, 255))
    card(p, 15, 11, 9, 13, face=(236, 214, 150, 255), back=(48, 72, 128, 255))
    p.set(24, 7, G1)
    p.set(26, 9, C1)
    p.set(23, 5, (255, 140, 220, 255))


def relic_staff(p):
    p.rect(14, 13, 17, 29, (92, 56, 32, 255))
    p.rect(15, 13, 16, 29, (128, 80, 44, 255))
    p.rect(12, 19, 19, 21, G2)
    p.rect(10, 8, 13, 14, G2)
    p.rect(18, 8, 21, 14, G2)
    p.rect(11, 6, 20, 9, G2)
    p.circ(16, 10, 3, C2)
    p.set(16, 9, C1)
    p.set(12, 7, G1)
    p.set(19, 7, G1)


def trade_scroll(p):
    p.rect(7, 8, 24, 24, (236, 220, 176, 255))
    p.rect(7, 6, 24, 9, (196, 168, 112, 255))
    p.rect(7, 23, 24, 26, (196, 168, 112, 255))
    p.hline(10, 21, 12, (72, 56, 40, 255))
    p.hline(10, 21, 15, (72, 56, 40, 255))
    p.hline(10, 18, 18, (72, 56, 40, 255))
    p.circ(21, 20, 2, (168, 36, 44, 255))


def astral_crown(p):
    p.rect(6, 18, 25, 24, G2)
    p.rect(7, 19, 24, 22, G1)
    for x, h in ((8, 10), (13, 7), (16, 5), (19, 7), (24, 10)):
        p.rect(x, h, x + 2, 18, G2)
        p.set(x + 1, h, W)
    p.circ(16, 16, 2, C2)
    p.set(9, 20, C1)
    p.set(22, 20, C1)


def airdrop_flare(p):
    p.rect(13, 16, 18, 29, (188, 44, 52, 255))
    p.rect(14, 17, 17, 28, (220, 64, 68, 255))
    p.rect(12, 14, 19, 17, G2)
    p.rect(14, 8, 17, 14, (255, 196, 64, 255))
    p.set(15, 6, W)
    p.set(16, 5, (255, 220, 96, 255))
    p.set(13, 9, (255, 120, 48, 255))
    p.set(18, 8, (255, 120, 48, 255))
    p.set(20, 4, (210, 210, 210, 180))
    p.set(22, 2, (180, 180, 180, 140))
    p.hline(14, 17, 22, G1)


def scratch_ticket(p):
    p.rect(4, 9, 27, 23, (36, 112, 88, 255))
    p.rect(6, 11, 25, 21, (196, 204, 196, 255))
    p.rect(8, 13, 14, 19, G2)
    p.rect(17, 13, 23, 19, G2)
    p.hline(9, 13, 16, G3)
    p.set(20, 15, G1)
    p.set(5, 10, W)


def meteor_beacon(p):
    p.line(6, 26, 16, 8, (255, 160, 64, 255))
    p.line(8, 27, 18, 10, (255, 96, 48, 255))
    p.circ(20, 12, 6, (132, 72, 196, 255))
    p.circ(20, 12, 3, C2)
    p.set(20, 11, C1)
    p.set(10, 22, G1)


def card_drone(p):
    p.circ(16, 16, 5, (36, 148, 156, 255))
    p.circ(16, 16, 2, C1)
    p.rect(4, 14, 11, 17, G2)
    p.rect(21, 14, 28, 17, G2)
    p.circ(6, 16, 3, C3, fill=False)
    p.circ(26, 16, 3, C3, fill=False)
    p.rect(14, 21, 18, 24, G3)
    card(p, 13, 24, 6, 6)


def duel_stadium_kit(p):
    p.rect(6, 12, 25, 27, (120, 76, 40, 255))
    p.rect(7, 13, 24, 26, (156, 100, 52, 255))
    p.hline(6, 25, 18, G2)
    p.vline(16, 12, 27, G3)
    p.rect(12, 6, 19, 12, (48, 72, 128, 255))
    p.set(15, 8, G1)
    p.set(16, 9, G1)


def duel_arena(p):
    p.rect(4, 10, 27, 24, (28, 108, 72, 255))
    p.rect(6, 12, 25, 22, (36, 132, 86, 255))
    p.rect(4, 10, 27, 12, G2)
    p.rect(4, 22, 27, 24, G3)
    p.circ(16, 17, 4, (24, 88, 60, 255), fill=False)
    card(p, 8, 14, 5, 7)
    card(p, 19, 14, 5, 7)


# --- stations / displays: unique silhouettes --------------------------------

def vending_stand(p):
    p.rect(7, 3, 24, 28, (168, 40, 52, 255))
    p.rect(9, 5, 22, 18, (24, 28, 40, 255))
    p.rect(10, 6, 14, 11, (48, 96, 168, 255))
    p.rect(16, 6, 21, 11, G2)
    p.rect(10, 13, 14, 17, C2)
    p.rect(16, 13, 21, 17, (196, 64, 140, 255))
    p.rect(10, 20, 21, 24, (40, 40, 48, 255))
    p.rect(13, 25, 18, 27, G2)


def fusion_anvil(p):
    p.rect(6, 20, 25, 27, (48, 40, 64, 255))
    p.rect(9, 14, 22, 20, (72, 56, 96, 255))
    p.rect(4, 12, 27, 16, (88, 68, 112, 255))
    p.rect(2, 13, 6, 17, G2)
    p.rect(25, 13, 29, 17, G2)
    card(p, 10, 6, 6, 7)
    card(p, 16, 6, 6, 7)
    p.set(16, 10, C1)


def gacha_machine(p):
    p.rect(8, 16, 23, 28, (176, 48, 64, 255))
    p.circ(16, 12, 9, (220, 220, 230, 180))
    p.circ(16, 12, 7, (40, 48, 72, 255))
    p.circ(13, 11, 2, G2)
    p.circ(18, 13, 2, C2)
    p.circ(16, 9, 2, (232, 96, 168, 255))
    p.rect(13, 20, 18, 24, G2)
    p.circ(22, 22, 2, G3)


def hall_of_fame(p):
    p.rect(9, 24, 22, 28, G3)
    p.rect(12, 20, 19, 24, G2)
    p.rect(10, 8, 21, 18, G2)
    p.rect(11, 9, 20, 16, G1)
    p.rect(6, 10, 10, 16, G2)
    p.rect(21, 10, 25, 16, G2)
    p.set(8, 12, G3)
    p.set(23, 12, G3)
    p.circ(16, 12, 2, C2)
    p.set(16, 11, W)


def claw_machine(p):
    p.rect(6, 4, 25, 28, (168, 72, 128, 255))
    p.rect(8, 6, 23, 18, (160, 210, 230, 160))
    p.rect(14, 6, 17, 10, G2)
    p.line(16, 10, 12, 15, G3)
    p.line(16, 10, 20, 15, G3)
    p.circ(12, 16, 1, G2)
    p.circ(20, 16, 1, G2)
    p.rect(9, 20, 14, 25, C2)
    p.rect(17, 20, 22, 25, G2)
    p.rect(10, 26, 21, 27, G3)


def prize_wheel(p):
    p.circ(16, 15, 11, G3)
    p.circ(16, 15, 9, G2)
    p.line(16, 15, 16, 6, (196, 48, 56, 255))
    p.line(16, 15, 24, 15, C2)
    p.line(16, 15, 16, 24, (48, 96, 168, 255))
    p.line(16, 15, 8, 15, (232, 96, 168, 255))
    p.circ(16, 15, 2, W)
    p.rect(14, 26, 18, 29, G3)
    p.set(16, 4, (196, 48, 56, 255))


def trade_table(p):
    p.rect(4, 16, 27, 20, (120, 76, 40, 255))
    p.rect(6, 20, 9, 28, (92, 56, 32, 255))
    p.rect(22, 20, 25, 28, (92, 56, 32, 255))
    card(p, 8, 8, 7, 9)
    card(p, 17, 8, 7, 9)
    p.set(16, 12, C1)
    p.hline(5, 26, 16, G2)


def card_vault(p):
    p.rect(6, 6, 25, 27, (36, 40, 52, 255))
    p.rect(8, 8, 23, 25, (52, 56, 72, 255))
    p.circ(16, 16, 5, G2)
    p.circ(16, 16, 2, G3)
    p.rect(22, 15, 25, 18, G2)
    p.rect(7, 6, 10, 9, G3)
    p.rect(21, 6, 24, 9, G3)
    p.set(16, 16, W)


def foil_chamber(p):
    p.rect(8, 18, 23, 28, (72, 40, 112, 255))
    p.rect(10, 6, 21, 18, (160, 120, 220, 140))
    p.rect(12, 8, 19, 16, (88, 48, 140, 255))
    card(p, 13, 9, 6, 7, face=C1, back=(72, 40, 112, 255))
    p.hline(9, 22, 18, G2)
    p.set(11, 8, C1)
    p.set(20, 10, (255, 160, 220, 255))


def auction_podium(p):
    p.rect(8, 16, 23, 28, (120, 76, 40, 255))
    p.rect(6, 14, 25, 17, G2)
    p.rect(10, 8, 21, 14, (156, 100, 52, 255))
    p.line(20, 6, 26, 12, (92, 56, 32, 255))
    p.rect(24, 10, 28, 13, G2)
    p.set(12, 10, G1)


def holo_dummy(p):
    p.rect(10, 26, 21, 29, (28, 56, 72, 255))
    p.circ(16, 8, 4, (80, 200, 220, 200))
    p.rect(12, 13, 20, 22, (64, 176, 196, 190))
    p.rect(8, 14, 12, 20, (64, 176, 196, 170))
    p.rect(20, 14, 24, 20, (64, 176, 196, 170))
    p.rect(13, 22, 15, 26, (48, 140, 160, 190))
    p.rect(17, 22, 19, 26, (48, 140, 160, 190))
    p.set(15, 7, W)
    p.set(17, 7, W)
    p.set(16, 16, C1)


def booster_rack(p):
    p.rect(5, 6, 26, 28, (36, 64, 128, 255))
    p.rect(7, 8, 24, 12, (24, 40, 88, 255))
    p.rect(8, 13, 12, 25, (28, 86, 168, 255))
    p.rect(14, 13, 18, 25, G2)
    p.rect(20, 13, 24, 25, (124, 40, 156, 255))
    p.hline(8, 12, 16, G1)
    p.hline(14, 18, 16, W)
    p.hline(20, 24, 16, (255, 140, 220, 255))


def appraisal_desk(p):
    p.rect(5, 18, 26, 22, (120, 76, 40, 255))
    p.rect(7, 22, 10, 28, (92, 56, 32, 255))
    p.rect(21, 22, 24, 28, (92, 56, 32, 255))
    card(p, 8, 10, 7, 9)
    p.circ(21, 12, 5, C2, fill=False)
    p.line(24, 16, 28, 21, G2)
    p.set(20, 11, W)


def pack_ripper(p):
    p.rect(6, 20, 25, 28, (92, 36, 40, 255))
    p.rect(8, 8, 12, 20, (168, 176, 188, 255))
    p.rect(19, 8, 23, 20, (168, 176, 188, 255))
    p.rect(8, 6, 23, 9, G2)
    p.rect(13, 12, 18, 20, (28, 86, 168, 255))
    p.line(16, 9, 16, 20, W)
    p.set(15, 14, G1)


def summon_altar(p):
    p.rect(6, 20, 25, 28, (48, 32, 72, 255))
    p.rect(9, 16, 22, 20, (72, 44, 108, 255))
    p.circ(16, 12, 6, (132, 72, 196, 255), fill=False)
    p.circ(16, 12, 3, C2)
    p.set(16, 11, C1)
    p.rect(8, 18, 10, 20, G2)
    p.rect(21, 18, 23, 20, G2)


def tournament_board(p):
    p.rect(5, 5, 26, 24, (120, 76, 40, 255))
    p.rect(7, 7, 24, 22, (236, 220, 176, 255))
    p.hline(9, 14, 10, (72, 56, 40, 255))
    p.hline(17, 22, 10, (72, 56, 40, 255))
    p.vline(14, 10, 14, (72, 56, 40, 255))
    p.vline(17, 10, 14, (72, 56, 40, 255))
    p.hline(14, 17, 14, (72, 56, 40, 255))
    p.vline(16, 14, 18, (72, 56, 40, 255))
    p.rect(13, 18, 18, 20, G2)
    p.rect(14, 24, 17, 28, (92, 56, 32, 255))


def deck_portal(p):
    p.rect(6, 6, 10, 28, (36, 88, 112, 255))
    p.rect(21, 6, 25, 28, (36, 88, 112, 255))
    p.rect(6, 4, 25, 8, G2)
    p.circ(16, 16, 6, C2, fill=False)
    p.circ(16, 16, 3, (132, 72, 196, 255))
    p.set(16, 15, C1)
    card(p, 13, 22, 6, 6)


def bounty_board(p):
    p.rect(5, 5, 26, 24, (120, 76, 40, 255))
    p.rect(8, 8, 23, 21, (236, 220, 176, 255))
    p.circ(16, 13, 3, (196, 48, 56, 255))
    p.hline(10, 21, 18, (72, 56, 40, 255))
    p.set(16, 7, (196, 48, 56, 255))
    p.rect(14, 24, 17, 28, (92, 56, 32, 255))


def prestige_shrine(p):
    p.rect(7, 20, 24, 28, (112, 48, 104, 255))
    p.rect(10, 14, 21, 20, (148, 64, 132, 255))
    p.rect(13, 8, 18, 14, G2)
    card(p, 8, 10, 5, 7)
    card(p, 19, 10, 5, 7)
    p.circ(16, 6, 2, C1)
    p.set(16, 11, G1)


def pack_cannon(p):
    p.rect(6, 18, 14, 27, (72, 72, 80, 255))
    p.circ(10, 24, 3, (40, 40, 48, 255))
    p.rect(12, 12, 26, 18, (168, 48, 52, 255))
    p.rect(24, 11, 28, 19, G2)
    p.rect(16, 13, 21, 17, (28, 86, 168, 255))
    p.set(27, 14, G1)


def showcase_ring(p):
    p.circ(16, 16, 11, G2, fill=False)
    p.circ(16, 16, 9, G3, fill=False)
    p.circ(16, 16, 4, C2)
    card(p, 13, 12, 6, 8)
    p.rect(14, 26, 17, 29, G3)
    p.set(16, 6, C1)


def walkout_gate(p):
    p.rect(4, 10, 8, 28, G2)
    p.rect(23, 10, 27, 28, G2)
    p.rect(4, 6, 27, 11, G2)
    p.rect(8, 4, 23, 7, G1)
    p.rect(9, 12, 22, 28, (28, 20, 36, 255))
    p.rect(11, 16, 13, 22, (255, 140, 48, 255))
    p.rect(15, 14, 17, 22, G1)
    p.rect(19, 17, 21, 23, (255, 96, 48, 255))
    p.set(16, 12, W)
    p.set(12, 14, (255, 200, 80, 255))
    p.set(20, 15, C1)


def streak_kiosk(p):
    p.rect(9, 6, 22, 28, (36, 84, 140, 255))
    p.rect(11, 8, 20, 16, (20, 28, 48, 255))
    p.circ(16, 12, 3, (255, 140, 48, 255))
    p.set(16, 10, G1)
    p.rect(12, 18, 19, 21, G2)
    p.rect(13, 23, 18, 26, C2)
    p.set(16, 12, W)


def photo_booth(p):
    p.rect(6, 5, 25, 28, (168, 64, 120, 255))
    p.rect(8, 7, 23, 18, (32, 28, 48, 255))
    p.circ(16, 12, 4, (48, 48, 64, 255))
    p.circ(16, 12, 2, C2)
    p.set(16, 12, W)
    p.rect(8, 19, 23, 22, (232, 96, 168, 255))
    p.rect(10, 23, 21, 26, G2)


def card_display_stand(p):
    p.rect(8, 22, 23, 27, (120, 76, 40, 255))
    p.rect(10, 20, 21, 22, G2)
    p.line(16, 20, 16, 12, (92, 56, 32, 255))
    card(p, 11, 5, 10, 13)
    p.set(16, 21, G1)


def card_wall_display(p):
    p.rect(6, 5, 25, 26, (92, 56, 32, 255))
    p.rect(8, 7, 23, 24, G2)
    p.rect(10, 9, 21, 22, (48, 40, 36, 255))
    card(p, 12, 10, 8, 11)
    p.set(7, 6, G1)


def card_glass_case(p):
    p.rect(7, 23, 24, 28, (48, 40, 64, 255))
    p.rect(8, 21, 23, 23, G2)
    p.circ(16, 14, 9, (150, 214, 230, 130))
    p.rect(8, 14, 24, 21, (150, 214, 230, 110))
    card(p, 12, 10, 8, 11)
    p.set(11, 9, W)
    p.set(12, 8, (220, 244, 255, 200))


def card_hologram_projector(p):
    p.rect(8, 22, 23, 28, (28, 40, 72, 255))
    p.rect(10, 20, 21, 22, C3)
    p.circ(16, 20, 3, C2)
    card(p, 12, 6, 8, 11, face=C1, back=(24, 64, 96, 180))
    p.set(16, 4, C1)
    p.set(11, 8, (170, 250, 242, 160))
    p.set(21, 10, (170, 250, 242, 160))


def card_slab_display(p):
    p.rect(8, 23, 23, 28, (56, 64, 80, 255))
    p.rect(10, 21, 21, 23, G2)
    p.rect(10, 3, 21, 21, (176, 214, 226, 220))
    card(p, 12, 5, 8, 12)
    p.rect(12, 18, 19, 20, (28, 36, 52, 255))
    p.hline(13, 18, 19, G1)


def card_multi_case(p):
    p.rect(4, 8, 27, 27, (40, 56, 80, 255))
    p.rect(5, 9, 26, 26, (150, 214, 230, 100))
    card(p, 6, 11, 5, 8)
    card(p, 12, 11, 5, 8)
    card(p, 18, 11, 5, 8)
    card(p, 12, 18, 5, 7)
    p.hline(5, 26, 9, G2)


def display_binder(p):
    p.rect(4, 10, 15, 24, (112, 36, 52, 255))
    p.rect(16, 10, 27, 24, (112, 36, 52, 255))
    p.rect(14, 10, 17, 24, G2)
    card(p, 6, 12, 7, 9)
    card(p, 19, 12, 7, 9)
    p.rect(8, 24, 23, 28, (92, 56, 32, 255))
    p.hline(9, 22, 25, G2)


PAINTERS = {
    "trading_card_book": trading_card_book,
    "admin_book": admin_book,
    "booster_pack": booster_pack,
    "god_pack": god_pack,
    "chaos_pack": chaos_pack,
    "card_slab": card_slab,
    "golden_slab": golden_slab,
    "card_restorer": card_restorer,
    "foil_spray": foil_spray,
    "shard_pouch": shard_pouch,
    "merchant_bell": merchant_bell,
    "card_magnet": card_magnet,
    "party_popper": party_popper,
    "card_cracker": card_cracker,
    "card_sleeve": card_sleeve,
    "card_duplicator": card_duplicator,
    "relic_staff": relic_staff,
    "trade_scroll": trade_scroll,
    "astral_crown": astral_crown,
    "airdrop_flare": airdrop_flare,
    "scratch_ticket": scratch_ticket,
    "meteor_beacon": meteor_beacon,
    "card_drone": card_drone,
    "duel_stadium_kit": duel_stadium_kit,
    "duel_arena": duel_arena,
    "vending_stand": vending_stand,
    "fusion_anvil": fusion_anvil,
    "gacha_machine": gacha_machine,
    "hall_of_fame": hall_of_fame,
    "claw_machine": claw_machine,
    "prize_wheel": prize_wheel,
    "trade_table": trade_table,
    "card_vault": card_vault,
    "foil_chamber": foil_chamber,
    "auction_podium": auction_podium,
    "holo_dummy": holo_dummy,
    "booster_rack": booster_rack,
    "appraisal_desk": appraisal_desk,
    "pack_ripper": pack_ripper,
    "summon_altar": summon_altar,
    "tournament_board": tournament_board,
    "deck_portal": deck_portal,
    "bounty_board": bounty_board,
    "prestige_shrine": prestige_shrine,
    "pack_cannon": pack_cannon,
    "showcase_ring": showcase_ring,
    "walkout_gate": walkout_gate,
    "streak_kiosk": streak_kiosk,
    "photo_booth": photo_booth,
    "card_display_stand": card_display_stand,
    "card_wall_display": card_wall_display,
    "card_glass_case": card_glass_case,
    "card_hologram_projector": card_hologram_projector,
    "card_slab_display": card_slab_display,
    "card_multi_case": card_multi_case,
    "display_binder": display_binder,
}


def main():
    files = sorted(p.stem for p in OUT.glob("*.png"))
    missing = [n for n in files if n not in PAINTERS]
    extra = [n for n in PAINTERS if n not in files]
    if missing or extra:
        raise SystemExit(f"painter mismatch missing={missing} extra={extra}")
    for name, painter in PAINTERS.items():
        pix = Pix()
        painter(pix)
        pix.save(name)
        im = Image.open(OUT / f"{name}.png")
        if im.size != (32, 32):
            raise SystemExit(f"{name} is {im.size}")
    print(f"Painted {len(PAINTERS)} item icons.")


if __name__ == "__main__":
    main()
