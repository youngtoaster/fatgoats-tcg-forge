package com.fatgoats.tcg.client.screen;

import com.fatgoats.tcg.data.CardDefinition;
import com.fatgoats.tcg.data.ModCards;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;

/**
 * Five-beat booster rip-open:
 * hold/shimmer, tear, light burst, fan/flip, showcase hold.
 */
public class BoosterPackScreen extends VaultScreen {
    private static final long HOLD_MS = 1200L;
    private static final long TEAR_MS = 2400L;
    private static final long BURST_MS = 3400L;
    private static final long REVEAL_MS = 5200L;
    private static final long SHOW_MS = 7000L;

    private final String[] ids = new String[3];
    private final boolean[] foils = new boolean[3];
    private final boolean[] isNew = new boolean[3];
    private final com.fatgoats.tcg.data.CardHelper.CardFinish[] finishes = new com.fatgoats.tcg.data.CardHelper.CardFinish[3];
    private final int shards;
    private final ResourceLocation packTex;
    private final long startMs = System.currentTimeMillis();
    private final int rareSlot;

    private boolean tearSound;
    private boolean burstSound;
    private final boolean[] flipSound = new boolean[3];
    private boolean rareSound;

    public BoosterPackScreen(CompoundTag payload) {
        super(Component.literal("Booster Pack Reveal"));
        shards = payload.getInt("Shards");
        String tex = payload.contains("PackTex") ? payload.getString("PackTex") : "booster_pack";
        packTex = new ResourceLocation("fatgoats", "textures/item/" + tex + ".png");
        ListTag list = payload.getList("Pulls", Tag.TAG_COMPOUND);
        int best = 0;
        int bestStars = -1;
        for (int i = 0; i < 3 && i < list.size(); i++) {
            CompoundTag t = list.getCompound(i);
            ids[i] = t.getString("Id");
            foils[i] = t.getBoolean("Foil");
            isNew[i] = t.getBoolean("IsNew");
            finishes[i] = t.getBoolean("Gold") ? com.fatgoats.tcg.data.CardHelper.CardFinish.GOLD
                    : (t.getBoolean("Chaos") ? com.fatgoats.tcg.data.CardHelper.CardFinish.CHAOS
                    : com.fatgoats.tcg.data.CardHelper.CardFinish.NONE);
            CardDefinition def = ModCards.get(ids[i]);
            int stars = def == null ? 0 : def.rarity().stars;
            if (stars >= bestStars) {
                bestStars = stars;
                best = i;
            }
        }
        rareSlot = best;
        for (int i = 0; i < 3; i++) {
            if (finishes[i] == null) finishes[i] = com.fatgoats.tcg.data.CardHelper.CardFinish.NONE;
        }
    }

    @Override
    protected void layout() {}

    private long elapsed() {
        return System.currentTimeMillis() - startMs;
    }

    @Override
    protected void paint(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        long t = elapsed();
        playCues(t);

        int shakeX = 0, shakeY = 0;
        if (t >= HOLD_MS && t < TEAR_MS) {
            float rip = (t - HOLD_MS) / (float) (TEAR_MS - HOLD_MS);
            shakeX = (int) (Math.sin(t * 0.09) * 3 * (1f - rip * 0.35f));
            shakeY = (int) (Math.cos(t * 0.11) * 2);
        }

        g.fill(0, 0, width, height, 0xF0080C18);
        PoseStack pose = g.pose();
        pose.pushPose();
        pose.translate(shakeX, shakeY, 0);

        int packW = 92;
        int packH = 128;
        int packX = width / 2 - packW / 2;
        int packY = height / 2 - packH / 2 + 8;

        if (t < HOLD_MS) {
            drawHold(g, t, packX, packY, packW, packH);
        } else if (t < TEAR_MS) {
            drawTear(g, t, packX, packY, packW, packH);
        } else if (t < BURST_MS) {
            drawBurst(g, t, packX, packY, packW, packH);
        } else {
            drawReveal(g, t, packX, packY, packW, packH);
        }

        pose.popPose();

        if (t >= SHOW_MS) {
            g.drawCenteredString(font, "+" + shards + " Goat Shards", width / 2, height - 36, VaultTheme.TEXT_AQUA);
            VaultTheme.drawStyledButton(g, font, width / 2 - 54, height - 24, 108, 18, "COLLECT", true,
                    inRect(mouseX, mouseY, width / 2 - 54, height - 24, 108, 18));
        } else {
            g.drawCenteredString(font, beatLabel(t), width / 2, 16, VaultTheme.GOLD_BRIGHT);
        }
    }

    private void drawHold(GuiGraphics g, long t, int x, int y, int w, int h) {
        float pop = Mth.clamp(t / 220f, 0f, 1f);
        float bob = Mth.sin(t * 0.0065f) * 4f;
        float tilt = t > 900 ? Mth.sin((t - 900) * 0.012f) * 7f : 0f;
        PoseStack pose = g.pose();
        pose.pushPose();
        pose.translate(x + w / 2f, y + h / 2f + bob, 0);
        pose.mulPose(Axis.ZP.rotationDegrees(tilt));
        pose.scale(0.72f + 0.28f * pop, 0.72f + 0.28f * pop, 1f);
        blitPack(g, -w / 2, -h / 2, w, h, false);
        drawSheen(g, -w / 2, -h / 2, w, h, (t % 900L) / 900f);
        pose.popPose();
    }

    private void drawTear(GuiGraphics g, long t, int x, int y, int w, int h) {
        float rip = (t - HOLD_MS) / (float) (TEAR_MS - HOLD_MS);
        blitPack(g, x, y, w, h, rip > 0.55f);
        int tearX = x + (int) (rip * w);
        g.fill(x, y + 10, tearX, y + 13, 0xEEFFF4C2);
        g.fill(tearX - 2, y + 8, tearX + 2, y + 15, 0xFFFFFFFF);
        for (int i = 0; i < 8; i++) {
            int sx = tearX - 6 + (i * 3) % 11;
            int sy = y + 6 + (int) (Math.sin(t * 0.04 + i) * 6);
            g.fill(sx, sy, sx + 2, sy + 2, i % 2 == 0 ? 0xFFFFE08A : 0xFF4EE6DC);
        }
        if (rip > 0.55f) {
            float fly = (rip - 0.55f) / 0.45f;
            PoseStack pose = g.pose();
            pose.pushPose();
            pose.translate(x + w * 0.55f + fly * 70f, y - fly * 46f, 0);
            pose.mulPose(Axis.ZP.rotationDegrees(fly * 48f));
            g.blit(packTex, -w / 2, 0, w, 18, 0, 0, 64, 18, 64, 64);
            pose.popPose();
        }
    }

    private void drawBurst(GuiGraphics g, long t, int x, int y, int w, int h) {
        float burst = (t - TEAR_MS) / (float) (BURST_MS - TEAR_MS);
        int drop = (int) (burst * 18);
        drawRays(g, width / 2, y + drop + 8, burst);
        blitPack(g, x, y + drop, w, h, true);
        for (int i = 0; i < 14; i++) {
            float rise = (burst + i * 0.07f) % 1f;
            int px = width / 2 - 28 + (i * 11) % 56;
            int py = y + drop - (int) (rise * 70);
            g.fill(px, py, px + 2, py + 2, i % 3 == 0 ? 0xFFFFE08A : 0xFF4EE6DC);
        }
        if (burst < 0.22f) {
            int alpha = (int) ((1f - burst / 0.22f) * 150);
            g.fill(0, 0, width, height, (alpha << 24) | 0xFFF2C2);
        }
    }

    private void drawReveal(GuiGraphics g, long t, int packX, int packY, int packW, int packH) {
        float reveal = Mth.clamp((t - BURST_MS) / (float) (REVEAL_MS - BURST_MS), 0f, 1f);
        float show = t >= REVEAL_MS ? (t - REVEAL_MS) / 1000f : 0f;
        drawRays(g, width / 2, packY + 10, 0.55f + 0.15f * Mth.sin(t * 0.004f));
        blitPack(g, packX, packY + 22, packW, packH, true);

        int cw = 78, ch = 108;
        for (int i = 0; i < 3; i++) {
            if (ids[i] == null) continue;
            CardDefinition def = ModCards.get(ids[i]);
            if (def == null) continue;

            float fan = Mth.clamp((reveal - i * 0.08f) / 0.28f, 0f, 1f);
            float angle = (i - 1) * 18f * fan;
            float slide = fan * 54f;
            float bob = t >= SHOW_MS ? Mth.sin(show * 2.2f + i) * 3f : 0f;

            float flipStart = 0.42f + (i == rareSlot ? 0.28f : i * 0.12f);
            float flip = Mth.clamp((reveal - flipStart) / 0.16f, 0f, 1f);
            if (t >= REVEAL_MS) flip = 1f;

            PoseStack pose = g.pose();
            pose.pushPose();
            pose.translate(width / 2f + (i - 1) * 70f * fan, packY + 36 - slide + bob, 0);
            pose.mulPose(Axis.ZP.rotationDegrees(angle));
            if (i == rareSlot && flip >= 1f) {
                float pop = t < REVEAL_MS ? 1.08f : 1.04f + 0.03f * Mth.sin(t * 0.008f);
                pose.scale(pop, pop, 1f);
            }
            float sx = Math.max(0.08f, Math.abs((float) Math.cos(Math.PI * flip)));
            pose.scale(sx, 1f, 1f);

            int border = finishes[i] == com.fatgoats.tcg.data.CardHelper.CardFinish.GOLD ? 0xFFFFD24A
                    : finishes[i] == com.fatgoats.tcg.data.CardHelper.CardFinish.CHAOS ? 0xFFF04AD2
                    : (foils[i] ? VaultTheme.FOIL_PINK : (0xFF000000 | def.rarity().rgb));
            g.fill(-cw / 2 - 2, -ch / 2 - 2, cw / 2 + 2, ch / 2 + 2, border);
            if (flip < 0.5f) {
                if (finishes[i] == com.fatgoats.tcg.data.CardHelper.CardFinish.GOLD) g.setColor(1f, 0.78f, 0.28f, 1f);
                g.blit(CardDefinition.BACK_TEXTURE, -cw / 2, -ch / 2, 0, 0, cw, ch, cw, ch);
                g.setColor(1f, 1f, 1f, 1f);
                VaultTheme.drawFinishOverlay(g, -cw / 2, -ch / 2, cw, ch, finishes[i]);
            } else {
                if (finishes[i] == com.fatgoats.tcg.data.CardHelper.CardFinish.GOLD) g.setColor(1f, 0.78f, 0.28f, 1f);
                else if (finishes[i] == com.fatgoats.tcg.data.CardHelper.CardFinish.CHAOS) g.setColor(0.96f, 0.86f, 0.98f, 1f);
                g.blit(def.frontTexture(), -cw / 2, -ch / 2, 0, 0, cw, ch, cw, ch);
                g.setColor(1f, 1f, 1f, 1f);
                if (foils[i] || i == rareSlot) {
                    RenderSystem.enableBlend();
                    float u = ((t + i * 180L) % 1800L) / 1800f;
                    g.setColor(1f, 1f, 1f, i == rareSlot ? 0.42f : 0.28f);
                    g.blit(CardDefinition.FOIL_TEXTURE, -cw / 2, -ch / 2, (int) (u * 64), 0, cw, ch, 64, 64);
                    g.setColor(1f, 1f, 1f, 1f);
                    RenderSystem.disableBlend();
                }
                VaultTheme.drawFinishOverlay(g, -cw / 2, -ch / 2, cw, ch, finishes[i]);
            }
            pose.popPose();

            if (flip >= 1f) {
                int labelY = packY + 36 - (int) slide + ch / 2 + 8;
                int nameCol = finishes[i] == com.fatgoats.tcg.data.CardHelper.CardFinish.GOLD ? 0xFFFFD24A
                        : finishes[i] == com.fatgoats.tcg.data.CardHelper.CardFinish.CHAOS ? 0xFFF04AD2
                        : (0xFF000000 | def.rarity().rgb);
                g.drawCenteredString(font, VaultTheme.truncate(font, def.name(), 90),
                        width / 2 + (i - 1) * 70, labelY, nameCol);
                if (isNew[i]) {
                    VaultTheme.drawPill(g, font, width / 2 + (i - 1) * 70 - 16, labelY + 12, "NEW!", 0x7CE08A);
                }
            }
        }

        if (reveal > 0.78f) {
            drawSparkles(g, width / 2 + (rareSlot - 1) * 70, packY - 10, t);
        }
    }

    private void blitPack(GuiGraphics g, int x, int y, int w, int h, boolean opened) {
        g.blit(packTex, x, y, w, h, 0, 0, 64, 64, 64, 64);
        if (opened) {
            g.fill(x + 8, y, x + w - 8, y + 12, 0xFF102040);
            for (int i = 0; i < 7; i++) {
                int jx = x + 10 + i * ((w - 20) / 6);
                int jy = y + 8 + (i % 2) * 4;
                g.fill(jx, y, jx + 6, jy, 0xFF1C58B0);
            }
        }
    }

    private void drawSheen(GuiGraphics g, int x, int y, int w, int h, float phase) {
        int band = x + (int) (phase * (w + 24)) - 12;
        for (int i = 0; i < 8; i++) {
            int sx = band + i;
            if (sx < x || sx > x + w) continue;
            g.fill(sx, y + 4, sx + 1, y + h - 4, 0x55FFFFFF);
        }
    }

    private void drawRays(GuiGraphics g, int cx, int cy, float strength) {
        int alpha = (int) (90 * Mth.clamp(strength, 0f, 1f));
        for (int i = 0; i < 9; i++) {
            float a = -1.15f + i * 0.28f;
            int x2 = cx + (int) (Math.sin(a) * 150);
            int y2 = cy - (int) (Math.cos(a) * 120);
            g.fill(Math.min(cx, x2), Math.min(cy, y2), Math.max(cx, x2) + 2, Math.max(cy, y2) + 2,
                    (alpha << 24) | 0xF5D07A);
        }
    }

    private void drawSparkles(GuiGraphics g, int cx, int cy, long t) {
        for (int i = 0; i < 12; i++) {
            float a = t * 0.004f + i * 0.52f;
            int x = cx + (int) (Math.cos(a) * (18 + i));
            int y = cy + (int) (Math.sin(a * 1.3f) * (12 + i / 2));
            int col = switch (i % 4) {
                case 0 -> 0xFFFFE08A;
                case 1 -> 0xFF4EE6DC;
                case 2 -> 0xFFF08CE8;
                default -> 0xFFFFFFFF;
            };
            g.fill(x, y, x + 2, y + 2, col);
        }
    }

    private void playCues(long t) {
        Minecraft mc = Minecraft.getInstance();
        if (!tearSound && t >= HOLD_MS) {
            tearSound = true;
            mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.6f));
        }
        if (!burstSound && t >= TEAR_MS) {
            burstSound = true;
            mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.FIREWORK_ROCKET_BLAST, 0.7f));
        }
        for (int i = 0; i < 3; i++) {
            long flipAt = BURST_MS + 700L + (i == rareSlot ? 700L : i * 280L);
            if (!flipSound[i] && t >= flipAt) {
                flipSound[i] = true;
                mc.getSoundManager().play(SimpleSoundInstance.forUI(
                        foils[i] ? SoundEvents.PLAYER_LEVELUP : SoundEvents.BOOK_PAGE_TURN, foils[i] ? 1.35f : 1.1f));
            }
        }
        if (!rareSound && t >= REVEAL_MS) {
            rareSound = true;
            mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.PLAYER_LEVELUP, 1.5f));
        }
    }

    private String beatLabel(long t) {
        if (t < HOLD_MS) return "HOLD & FOIL SHIMMER";
        if (t < TEAR_MS) return "TEAR & RIP";
        if (t < BURST_MS) return "PACK OPEN";
        if (t < REVEAL_MS) return "CARD REVEAL";
        return "SHOWCASE";
    }

    @Override
    protected boolean vaultClicked(double mx, double my, int button) {
        if (elapsed() < SHOW_MS) return true;
        if (inRect(mx, my, width / 2 - 54, height - 24, 108, 18) || button == 0) {
            onClose();
            return true;
        }
        return super.vaultClicked(mx, my, button);
    }

    private boolean inRect(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
