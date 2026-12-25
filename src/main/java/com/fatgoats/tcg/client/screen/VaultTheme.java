package com.fatgoats.tcg.client.screen;

import com.fatgoats.tcg.client.render.CardRenderUtil;
import com.fatgoats.tcg.data.CardDefinition;
import com.fatgoats.tcg.data.CardHelper;
import com.fatgoats.tcg.data.CardRarity;
import com.fatgoats.tcg.data.ModCards;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

import java.util.Set;

public final class VaultTheme {
    public static final int BG_DIM = 0xD805060A;
    public static final int PANEL_BG = 0xFF0B1021;
    public static final int PANEL_HEADER = 0xFF16223A;
    public static final int PANEL_INNER = 0xFF101B30;
    public static final int PANEL_ELEVATED = 0xFF1B2032;
    public static final int GOLD = 0xFFF5AD54;
    public static final int GOLD_BRIGHT = 0xFFFFDE8E;
    public static final int GOLD_DIM = 0xFF405578;
    public static final int TEXT_WHITE = 0xFFF8F4EA;
    public static final int TEXT_MUTED = 0xFFB2C6DD;
    public static final int TEXT_DIM = 0xFF8EA1BD;
    public static final int TEXT_GREEN = 0xFF7CE08A;
    public static final int TEXT_RED = 0xFFFF6B6B;
    public static final int RED_BG = 0xFF2B1217;
    public static final int RED_BG_HOVER = 0xFF421820;
    public static final int RED_BORDER = 0xFFE05252;
    public static final int TEXT_AQUA = 0xFF63F3E1;
    public static final int FOIL_PINK = 0xFFF08CE8;

    private static final long START = net.minecraft.Util.getMillis();
    public static float seconds() { return (net.minecraft.Util.getMillis() - START) / 1000f; }

    public static void drawBackdrop(GuiGraphics g, int width, int height) {
        g.fillGradient(0, 0, width, height, 0xF2080C18, 0xF61A1230);
        g.fillGradient(0, 0, width, 28, 0x66000000, 0x00000000);
        g.fillGradient(0, height - 28, width, height, 0x00000000, 0x88000000);
        float t = seconds();
        for (int i = 0; i < 72; i++) {
            int x = (int)((i * 71.37 + t * (1 + i % 3)) % width);
            int y = height - (int)((i * 41.97 + t * (5 + i % 7)) % height);
            int alpha = (int)(79 + 56 * Math.sin(t * 2.2 + i));
            int c = (alpha << 24) | (i % 3 == 0 ? 0x67F6DE : 0xFFD385);
            g.fill(x, y, x + 1, y + 1, c);
            if (i % 5 == 0) {
                g.fill(x-1,y,x+2,y+1,c);
                g.fill(x,y-2,x+1,y+3,c);
            }
        }
        g.fill(0, 0, width, 1, 0x66F5AD54);
        g.fill(0, height - 1, width, height, 0x66F5AD54);
    }

    public static void drawScreenHeader(GuiGraphics g, Font font, int x, int y, int w, String title, String subtitle, int accentRgb) {
        g.fill(x + 1, y + 1, x + w - 1, y + 36, PANEL_HEADER);
        g.fill(x + 1, y + 36, x + w - 1, y + 37, 0xFF000000 | (accentRgb & 0xFFFFFF));
        g.drawCenteredString(font, title, x + w / 2, y + 8, GOLD_BRIGHT);
        if (subtitle != null && !subtitle.isBlank()) {
            g.drawCenteredString(font, truncate(font, subtitle, w - 24), x + w / 2, y + 21, TEXT_MUTED);
        }
    }

    public static void drawFooterHint(GuiGraphics g, Font font, int x, int y, int w, String hint) {
        g.drawCenteredString(font, truncate(font, hint, w - 16), x + w / 2, y, TEXT_DIM);
    }

    public static void drawPanel(GuiGraphics g, int x, int y, int w, int h, int accentRgb) {
        int accent = accentRgb & 0xffffff;
        g.fill(x-3,y+4,x+w+4,y+h+6,0x88000000);
        g.fill(x-2,y-2,x+w+2,y+h+2,0xff070c18);
        g.fillGradient(x-1,y-1,x+w+1,y+h+1,0xff000000 | accent,0xff455878);
        g.fillGradient(x,y,x+w,y+h,0xff1a2744,PANEL_BG);
        g.fillGradient(x,y,x+w,y+Math.min(42,h),0x22000000|accent,accent);
        g.fill(x+8,y+h-2,x+w-8,y+h-1,0x33FFFFFF);
        for(int cx : new int[]{x, x+w}) for(int cy : new int[]{y, y+h}) {
            int dx = cx == x ? 1 : -1, dy = cy == y ? 1 : -1;
            g.fill(cx,cy,cx+dx*14,cy-dy*2,GOLD);
            g.fill(cx,cy,cx-dx*2,cy+dy*10,GOLD);
            g.fill(cx-2,cy-2,cx+2,cy+2,GOLD_BRIGHT);
            g.fill(cx-1,cy-1,cx+1,cy+1,0xff000000|accent);
        }
    }

    public static void drawSubPanel(GuiGraphics g, int x, int y, int w, int h) {
        drawSubPanel(g, x, y, w, h, GOLD_DIM);
    }

    public static void drawSubPanel(GuiGraphics g, int x, int y, int w, int h, int borderRgb) {
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, (0xFF000000 | (borderRgb & 0xFFFFFF)));
        g.fillGradient(x, y, x + w, y + h, PANEL_INNER, 0xff0a1122);
        g.fill(x, y, x + w, y + 1, 0x1AFFFFFF);
    }

    public static void drawPill(GuiGraphics g, Font font, int x, int y, String label, int rgb) {
        int pw = font.width(label) + 8;
        g.fill(x, y, x + pw, y + 11, (0x3A000000 | (rgb & 0xFFFFFF)));
        g.fill(x, y, x + pw, y + 1, 0xBB000000 | (rgb & 0xFFFFFF));
        g.fill(x, y + 10, x + pw, y + 11, 0xBB000000 | (rgb & 0xFFFFFF));
        g.fill(x, y, x + 1, y + 11, 0x88000000 | (rgb & 0xFFFFFF));
        g.fill(x + pw - 1, y, x + pw, y + 11, 0x88000000 | (rgb & 0xFFFFFF));
        g.drawString(font, label, x + 4, y + 2, 0xFF000000 | (rgb & 0xFFFFFF), false);
    }

    public static int pillWidth(Font font, String label) {
        return font.width(label) + 8;
    }

    public static void drawArenaBackdrop(GuiGraphics g, int width, int height) {
        g.fillGradient(0, 0, width, height, 0xF4060812, 0xF6121024);
        g.fillGradient(0, 0, width, 36, 0x88000000, 0x00000000);
        g.fillGradient(0, height - 40, width, height, 0x00000000, 0xAA000000);
        float t = seconds();
        for (int i = 0; i < 48; i++) {
            int x = (int) ((i * 83.1 + t * (2 + i % 4)) % width);
            int y = (int) ((i * 47.3 + t * (6 + i % 5)) % height);
            int col = i % 3 == 0 ? 0xAA62E6F5 : (i % 3 == 1 ? 0xAAFFD385 : 0xAAE856C4);
            g.fill(x, y, x + 1, y + 1, col);
        }
        g.fill(0, 0, width, 2, 0xCCF5AD54);
        g.fill(0, height - 2, width, height, 0xCC62E6F5);
    }

    public static void drawArenaPanel(GuiGraphics g, int x, int y, int w, int h, int accentRgb) {
        int accent = accentRgb & 0xFFFFFF;
        g.fill(x - 4, y + 5, x + w + 5, y + h + 7, 0x99000000);
        g.fill(x - 2, y - 2, x + w + 2, y + h + 2, 0xFF05070E);
        g.fillGradient(x - 1, y - 1, x + w + 1, y + h + 1, 0xFF000000 | accent, 0xFF3A4A68);
        g.fillGradient(x, y, x + w, y + h, 0xF2141C30, 0xF2080C18);
        g.fill(x, y, x + w, y + 2, 0xFF000000 | accent);
        g.fill(x, y + h - 2, x + w, y + h, 0x8862E6F5);
        for (int cx : new int[]{x, x + w}) for (int cy : new int[]{y, y + h}) {
            int dx = cx == x ? 1 : -1, dy = cy == y ? 1 : -1;
            g.fill(cx, cy, cx + dx * 16, cy - dy * 2, GOLD_BRIGHT);
            g.fill(cx, cy, cx - dx * 2, cy + dy * 12, GOLD);
        }
    }

    public static void drawGhostHpBar(GuiGraphics g, int x, int y, int w, int h, float shown, float actual, int color) {
        shown = Math.max(0f, Math.min(1f, shown));
        actual = Math.max(0f, Math.min(1f, actual));
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, 0xFF3A2A14);
        g.fill(x, y, x + w, y + h, 0xFF080A11);
        int ghost = Math.round(w * Math.max(shown, actual));
        int fill = Math.round(w * actual);
        if (ghost > 0) g.fill(x, y, x + ghost, y + h, 0xAAFFE08A);
        if (fill > 0) {
            g.fill(x, y, x + fill, y + h, 0xFF000000 | (color & 0xFFFFFF));
            g.fill(x, y, x + fill, y + Math.max(1, h / 3), 0x55FFFFFF);
        }
    }

    public static void drawPhaseBanner(GuiGraphics g, Font font, int cx, int y, String text, int rgb) {
        int tw = font.width(text) + 22;
        int x = cx - tw / 2;
        g.fill(x, y, x + tw, y + 14, 0xEE080C18);
        g.fill(x, y, x + tw, y + 1, 0xFF000000 | (rgb & 0xFFFFFF));
        g.fill(x, y + 13, x + tw, y + 14, 0xFF000000 | (rgb & 0xFFFFFF));
        g.drawCenteredString(font, text, cx, y + 3, 0xFF000000 | (rgb & 0xFFFFFF));
    }

    public static void drawEnergyPips(GuiGraphics g, int x, int y, int energy, int max, int rgb) {
        int pips = Math.max(1, Math.min(10, max / 10));
        int lit = Math.round(pips * Math.max(0f, Math.min(1f, energy / (float) Math.max(1, max))));
        for (int i = 0; i < pips; i++) {
            int px = x + i * 7;
            g.fill(px, y, px + 5, y + 6, i < lit ? (0xFF000000 | (rgb & 0xFFFFFF)) : 0xFF1A2030);
        }
    }

    public static void drawProgressBar(GuiGraphics g, int x, int y, int w, int h, float ratio, int color) {
        ratio = Math.max(0f, Math.min(1f, ratio));
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, GOLD_DIM);
        g.fill(x, y, x + w, y + h, 0xFF080A11);
        int fillW = Math.round(w * ratio);
        if (fillW > 0) {
            g.fill(x, y, x + fillW, y + h, 0xFF000000 | (color & 0xFFFFFF));
            g.fill(x, y, x + fillW, y + Math.max(1, h / 3), 0x50FFFFFF);
            long ms = System.currentTimeMillis();
            if (fillW > 18) {
                int sx = x + (int) ((ms * 0.055) % fillW);
                int sw = Math.min(12, x + fillW - sx);
                if (sw > 0) g.fill(sx, y, sx + sw, y + h, 0x3AFFFFFF);
            }
        }
    }

    /** Segmented collection progress bar colored by unlocked cards of each rarity tier. */
    public static void drawRarityProgressBar(GuiGraphics g, int x, int y, int w, int h, Set<String> unlockedIds) {
        int total = Math.max(1, ModCards.ALL.size());
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, GOLD_DIM);
        g.fill(x, y, x + w, y + h, 0xFF080A11);

        int cursor = x;
        CardRarity[] order = CardRarity.values();
        for (CardRarity rarity : order) {
            int count = 0;
            for (CardDefinition def : ModCards.ALL) {
                if (def.rarity() == rarity && unlockedIds.contains(def.id())) count++;
            }
            if (count <= 0) continue;
            int segW = Math.max(2, Math.round((count / (float) total) * w));
            if (cursor + segW > x + w) segW = (x + w) - cursor;
            if (segW > 0) {
                g.fill(cursor, y, cursor + segW, y + h, 0xFF000000 | rarity.rgb);
                g.fill(cursor, y, cursor + segW, y + Math.max(1, h / 3), 0x55FFFFFF);
                cursor += segW;
            }
        }
        // Subtle animated sheen across filled portion
        int filled = cursor - x;
        if (filled > 24) {
            int sx = x + (int) ((System.currentTimeMillis() * 0.06) % filled);
            int sw = Math.min(16, cursor - sx);
            if (sw > 0) g.fill(sx, y, sx + sw, y + h, 0x33FFFFFF);
        }
    }

    /** Crisp collector rank title derived from total unlocked cards. */
    public static String collectorRank(int unlocked, int total) {
        if (unlocked >= total) return "Astral Legend";
        float pct = unlocked / (float) Math.max(1, total);
        if (pct >= 0.75f) return "Grandmaster";
        if (pct >= 0.50f) return "High Curator";
        if (pct >= 0.25f) return "Archivist";
        if (pct >= 0.10f) return "Seeker";
        return "Rookie";
    }

    public static int collectorRankColor(int unlocked, int total) {
        if (unlocked >= total) return FOIL_PINK;
        float pct = unlocked / (float) Math.max(1, total);
        if (pct >= 0.75f) return 0xFFFF965E;
        if (pct >= 0.50f) return GOLD_BRIGHT;
        if (pct >= 0.25f) return 0xFFB378F0;
        if (pct >= 0.10f) return TEXT_AQUA;
        return TEXT_MUTED;
    }

    /** Draw compact crisp rarity stars (filled vs empty). */
    public static void drawRarityStars(GuiGraphics g, int x, int y, int stars, int rgb) {
        int sx = x;
        for (int i = 0; i < stars; i++) {
            // Crisp 5x5 diamond-star pixel icon
            g.fill(sx + 2, y, sx + 3, y + 5, 0xFF000000 | (rgb & 0xFFFFFF));
            g.fill(sx, y + 2, sx + 5, y + 3, 0xFF000000 | (rgb & 0xFFFFFF));
            g.fill(sx + 1, y + 1, sx + 4, y + 4, 0xFF000000 | (rgb & 0xFFFFFF));
            g.fill(sx + 2, y + 2, sx + 3, y + 3, 0xFFFFFFFF);
            sx += 7;
        }
    }

    /** Crisp geometric micro-icons (no emoji dependency). */
    public static void drawIconVault(GuiGraphics g, int x, int y, int col) {
        g.fill(x, y + 1, x + 8, y + 7, col);
        g.fill(x + 1, y + 2, x + 7, y + 6, PANEL_BG);
        g.fill(x + 2, y + 3, x + 4, y + 5, col);
        g.fill(x + 5, y + 3, x + 6, y + 4, col);
    }

    public static void drawIconTrophy(GuiGraphics g, int x, int y, int col) {
        g.fill(x + 1, y, x + 7, y + 4, col);
        g.fill(x, y + 1, x + 8, y + 2, col);
        g.fill(x + 3, y + 4, x + 5, y + 6, col);
        g.fill(x + 2, y + 6, x + 6, y + 7, col);
    }

    public static void drawIconForge(GuiGraphics g, int x, int y, int col) {
        g.fill(x + 1, y, x + 7, y + 3, col);
        g.fill(x + 3, y + 3, x + 5, y + 6, col);
        g.fill(x + 1, y + 5, x + 7, y + 7, col);
    }

    public static void drawIconQuest(GuiGraphics g, int x, int y, int col) {
        g.fill(x + 1, y, x + 7, y + 7, col);
        g.fill(x + 2, y + 1, x + 6, y + 6, PANEL_BG);
        g.fill(x + 3, y + 2, x + 5, y + 3, col);
        g.fill(x + 3, y + 4, x + 5, y + 5, col);
    }

    public static void drawIconWarning(GuiGraphics g, int x, int y, int col) {
        // Crisp 11x10 warning triangle
        g.fill(x + 5, y, x + 6, y + 1, col);
        g.fill(x + 4, y + 1, x + 7, y + 3, col);
        g.fill(x + 3, y + 3, x + 8, y + 5, col);
        g.fill(x + 2, y + 5, x + 9, y + 7, col);
        g.fill(x + 1, y + 7, x + 10, y + 9, col);
        g.fill(x, y + 9, x + 11, y + 10, col);
        // Dark exclamation mark
        g.fill(x + 5, y + 3, x + 6, y + 6, 0xFF1A090C);
        g.fill(x + 5, y + 7, x + 6, y + 8, 0xFF1A090C);
    }

    public static void drawIconTrash(GuiGraphics g, int x, int y, int col) {
        g.fill(x + 2, y, x + 6, y + 1, col);
        g.fill(x, y + 1, x + 8, y + 2, col);
        g.fill(x + 1, y + 2, x + 7, y + 7, col);
        g.fill(x + 2, y + 3, x + 3, y + 6, RED_BG);
        g.fill(x + 5, y + 3, x + 6, y + 6, RED_BG);
    }

    public static void drawIconLock(GuiGraphics g, int x, int y, int col) {
        g.fill(x + 2, y, x + 6, y + 1, col);
        g.fill(x + 1, y + 1, x + 2, y + 4, col);
        g.fill(x + 6, y + 1, x + 7, y + 4, col);
        g.fill(x, y + 3, x + 8, y + 8, col);
        g.fill(x + 3, y + 5, x + 5, y + 6, 0xFF111420);
    }

    public static void drawCardThumb(
            GuiGraphics g, Font font, CardDefinition def,
            int x, int y, int w, int h,
            boolean unlocked, boolean foil, int storedCount, int grade, boolean hovered
    ) {
        drawCardThumb(g, font, def, x, y, w, h, unlocked, foil, storedCount, grade, hovered, false, false);
    }

    public static void drawCardThumb(
            GuiGraphics g, Font font, CardDefinition def,
            int x, int y, int w, int h,
            boolean unlocked, boolean foil, int storedCount, int grade, boolean hovered, boolean inSquad
    ) {
        drawCardThumb(g, font, def, x, y, w, h, unlocked, foil, storedCount, grade, hovered, inSquad, false);
    }

    public static void drawCardThumb(
            GuiGraphics g, Font font, CardDefinition def,
            int x, int y, int w, int h,
            boolean unlocked, boolean foil, int storedCount, int grade, boolean hovered, boolean inSquad, boolean selected
    ) {
        drawCardThumb(g, font, def, x, y, w, h, unlocked, foil, storedCount, grade, hovered, inSquad, selected, CardHelper.CardFinish.NONE);
    }

    public static void drawCardThumb(
            GuiGraphics g, Font font, CardDefinition def,
            int x, int y, int w, int h,
            boolean unlocked, boolean foil, int storedCount, int grade, boolean hovered, boolean inSquad, boolean selected,
            CardHelper.CardFinish finish
    ) {
        if (finish == null) finish = CardHelper.CardFinish.NONE;
        int drawY = hovered ? y - 3 + Math.round((float)Math.sin(seconds()*5)) : y;
        if (selected) g.fill(x-3,drawY-3,x+w+3,drawY+h+3,0xff31a7ab);
        int finishBorder = finish == CardHelper.CardFinish.GOLD ? 0xFFFFD24A : (finish == CardHelper.CardFinish.CHAOS ? 0xFFF04AD2 : 0);
        int border = selected ? 0xFFFFFFFF : (hovered ? GOLD_BRIGHT : (inSquad ? 0xFF63F3E1 : (finishBorder != 0 && unlocked ? finishBorder : (foil && unlocked ? FOIL_PINK : (unlocked ? (0xFF000000 | def.rarity().rgb) : 0xFF282D40)))));

        if (hovered) {
            g.fill(x + 1, y + h, x + w + 1, y + h + 3, 0x55000000);
        }
        if (hovered || selected || (foil && unlocked) || inSquad) {
            g.fill(x - 2, drawY - 2, x + w + 2, drawY + h + 2, (0x4D000000 | (border & 0xFFFFFF)));
        }
        g.fill(x - 1, drawY - 1, x + w + 1, drawY + h + 1, border);
        if (unlocked) {
            if (finish == CardHelper.CardFinish.GOLD) g.setColor(1f, 0.78f, 0.28f, 1f);
            else if (finish == CardHelper.CardFinish.CHAOS) g.setColor(0.96f, 0.86f, 0.98f, 1f);
            g.blit(def.frontTexture(), x, drawY, 0, 0, w, h, w, h);
            g.setColor(1f, 1f, 1f, 1f);
            if (foil) {
                RenderSystem.enableBlend();
                float u = ((System.currentTimeMillis() % 3600L) / 3600f);
                g.setColor(1f, 1f, 1f, 0.25f);
                g.blit(CardDefinition.FOIL_TEXTURE, x, drawY, (int) (u * 64), 0, w, h, 64, 64);
                g.setColor(1f, 1f, 1f, 1f);
                RenderSystem.disableBlend();
            }
            drawFinishOverlay(g, x, drawY, w, h, finish);
        } else {
            g.fill(x, drawY, x + w, drawY + h, 0xFF121521);
            RenderSystem.enableBlend();
            g.setColor(0.24f, 0.27f, 0.38f, 0.55f);
            g.blit(CardDefinition.BACK_TEXTURE, x, drawY, 0, 0, w, h, w, h);
            g.setColor(1f, 1f, 1f, 1f);
            RenderSystem.disableBlend();
            drawIconLock(g, x + w / 2 - 4, drawY + h / 2 - 4, 0xFF6B7490);
        }

        // Element micro-dot (bottom-right)
        g.fill(x + w - 8, drawY + h - 8, x + w - 2, drawY + h - 2, 0xFF000000 | def.element().rgb);
        g.fill(x + w - 7, drawY + h - 7, x + w - 3, drawY + h - 3, 0x55FFFFFF);

        // Stored count pill
        if (storedCount > 0) {
            String badge = "x" + storedCount;
            int bw = font.width(badge) + 5;
            g.fill(x + w - bw - 1, drawY + 1, x + w - 1, drawY + 11, 0xE6090A10);
            g.drawString(font, badge, x + w - bw + 2, drawY + 2, GOLD_BRIGHT, false);
        }

        // Foil badge
        if (foil && unlocked) {
            g.fill(x + 1, drawY + 1, x + 11, drawY + 11, 0xE02A1134);
            g.drawString(font, "✦", x + 2, drawY + 2, FOIL_PINK, false);
        }
        if (unlocked && finish == CardHelper.CardFinish.GOLD) {
            g.fill(x + w - 11, drawY + 1, x + w - 1, drawY + 11, 0xE03A2A08);
            g.drawString(font, "★", x + w - 10, drawY + 2, GOLD_BRIGHT, false);
        } else if (unlocked && finish == CardHelper.CardFinish.CHAOS) {
            g.fill(x + w - 11, drawY + 1, x + w - 1, drawY + 11, 0xE02A1030);
            g.drawString(font, "✧", x + w - 10, drawY + 2, 0xFFF04AD2, false);
        }

        // Squad badge
        if (inSquad) {
            int sy = (foil && unlocked) ? 12 : 1;
            g.fill(x + 1, drawY + sy, x + 11, drawY + sy + 10, 0xE00A2334);
            g.drawString(font, "♛", x + 2, drawY + sy + 1, TEXT_AQUA, false);
        }

        // Grade pill + persistent wear overlay for damaged cards (PSA 1-8)
        if (grade > 0) {
            net.minecraft.resources.ResourceLocation wear = CardRenderUtil.wearTextureForGrade(grade);
            if (wear != null && unlocked) {
                RenderSystem.enableBlend();
                float wa = (grade <= 2) ? 0.92f : (grade <= 4 ? 0.78f : (grade <= 6 ? 0.62f : 0.45f));
                g.setColor(1f, 1f, 1f, wa);
                g.blit(wear, x, drawY, 0, 0, w, h, w, h);
                g.setColor(1f, 1f, 1f, 1f);
                RenderSystem.disableBlend();
            }
            String gl = (w < 39 ? "" : "PSA ") + grade;
            int gw = font.width(gl) + 4;
            g.fill(x + 1, drawY + h - 11, x + gw + 1, drawY + h - 1, 0xEE090A10);
            g.drawString(font, gl, x + 3, drawY + h - 10, CardHelper.gradeColor(grade), false);
        }
    }

    public static void drawStyledButton(GuiGraphics g, Font font, int x, int y, int w, int h, String label, boolean active, boolean hovered) {
        int border = hovered ? TEXT_AQUA : active ? GOLD : GOLD_DIM;
        int top = hovered ? 0xff235766 : active ? 0xff53354a : 0xff243654;
        int base = hovered ? 0xff113447 : active ? 0xff342036 : 0xff142037;
        g.fill(x-1,y,x+w+1,y+h+1,border);
        g.fill(x,y-1,x+w,y+h,border);
        g.fillGradient(x,y,x+w,y+h,top,base);
        g.fill(x+1,y,x+w-1,y+1,0x38ffffff);
        g.fill(x+1,y+h-1,x+w-1,y+h,0x33000000);
        if (hovered || active) {
            int m = x + w/2;
            int radius = Math.min(w/2, hovered ? 10 + (int)(3*Math.sin(seconds()*6)) : 5);
            g.fill(m-radius,y+h-1,m+radius,y+h+1,border);
        }
        int color = hovered ? TEXT_WHITE : active ? GOLD_BRIGHT : 0xffd3e2f5;
        g.drawCenteredString(font, truncate(font,label,w-3), x+w/2, y+(h-8)/2, color);
    }

    public static void drawDangerButton(GuiGraphics g, Font font, int x, int y, int w, int h, String label, boolean enabled, boolean hovered) {
        int bg = !enabled ? 0xFF1E1418 : (hovered ? RED_BG_HOVER : RED_BG);
        int border = !enabled ? 0xFF5A2A30 : (hovered ? 0xFFFF8888 : RED_BORDER);
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, border);
        g.fill(x, y, x + w, y + h, bg);
        if (enabled && hovered) g.fill(x, y, x + w, y + 1, 0x44FFFFFF);
        int color = !enabled ? 0xFF8A5D64 : (hovered ? 0xFFFFFFFF : TEXT_RED);
        g.drawCenteredString(font, truncate(font,label,w-3), x + w / 2, y + (h - 8) / 2, color);
    }

    public static void drawFinishOverlay(GuiGraphics g, int x, int y, int w, int h, CardHelper.CardFinish finish) {
        if (finish == null || finish == CardHelper.CardFinish.NONE) return;
        RenderSystem.enableBlend();
        var overlay = finish == CardHelper.CardFinish.GOLD ? CardRenderUtil.GOLD_OVERLAY : CardRenderUtil.CHAOS_OVERLAY;
        g.blit(overlay, x, y, 0, 0, w, h, w, h);
        var glint = finish == CardHelper.CardFinish.GOLD ? CardRenderUtil.GOLD_SHEEN : CardRenderUtil.CHAOS_GLINT;
        float u = ((System.currentTimeMillis() % 2800L) / 2800f);
        g.setColor(1f, 1f, 1f, finish == CardHelper.CardFinish.GOLD ? 0.28f : 0.34f);
        g.blit(glint, x, y, (int) (u * 64), 0, w, h, 64, 64);
        g.setColor(1f, 1f, 1f, 1f);
        RenderSystem.disableBlend();
    }

    public static String truncate(Font font, String s, int maxW) {
        if (s == null) return "";
        if (font.width(s) <= maxW) return s;
        String dots = "…";
        int target = maxW - font.width(dots);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            String next = sb.toString() + s.charAt(i);
            if (font.width(next) > target) break;
            sb.append(s.charAt(i));
        }
        return sb + dots;
    }

    private VaultTheme() {}
}
