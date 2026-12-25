package com.fatgoats.tcg.client.screen;

import com.fatgoats.tcg.client.ClientCache;
import com.fatgoats.tcg.client.render.CardRenderUtil;
import com.fatgoats.tcg.client.render.QuestUnlockAnimator;
import com.fatgoats.tcg.data.CardDefinition;
import com.fatgoats.tcg.data.ModCards;
import com.fatgoats.tcg.network.C2SBinderActionPacket;
import com.fatgoats.tcg.network.ModNetwork;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;

import java.util.List;

/**
 * Celebratory showcase menu opened after a quest-completion unlock cinematic finishes.
 * Uses strict bottom-anchored responsive layout so zero elements ever overlap at any GUI scale,
 * and symmetric front/back lighting so 3D card artwork renders bright and vivid.
 */
public class CardUnlockScreen extends VaultScreen {
    private final CardDefinition def;
    private final long openMs;
    private final int prevUnlockedCount;

    private float dragYaw = 0f;
    private float dragPitch = 0f;
    private boolean dragging = false;
    private boolean showBack = false;
    private float flipAngle = 0f;

    private int px, py, pw, ph;
    private int stageX, stageY, stageW, stageH;
    private int by1, by2;

    public CardUnlockScreen(String cardId) {
        super(Component.literal("New Card Unlocked"));
        this.def = ModCards.get(cardId);
        this.openMs = System.currentTimeMillis();
        this.prevUnlockedCount = Math.max(0, ClientCache.DATA.getUnlocked().size() - 1);
    }

    @Override
    protected void layout() {
        pw = Math.min(468, width - 16);
        ph = Math.min(266, height - 12);
        px = (width - pw) / 2;
        py = (height - ph) / 2;

        by2 = py + ph - 24;
        by1 = by2 - 20;

        stageX = px + 12;
        stageY = py + 34;
        stageW = Math.min(156, Math.max(116, pw / 3));
        stageH = Math.max(100, by2 - stageY - 6);

        Minecraft.getInstance().getSoundManager().play(
                SimpleSoundInstance.forUI(SoundEvents.AMETHYST_BLOCK_RESONATE, 1.25f, 0.7f));
    }

    @Override
    protected void paint(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        VaultTheme.drawBackdrop(g, width, height);
        if (def == null) {
            onClose();
            return;
        }

        long elapsed = System.currentTimeMillis() - openMs;
        float popT = Mth.clamp(elapsed / 520f, 0f, 1f);
        float easeOut = 1f - (1f - popT) * (1f - popT) * (1f - popT);
        float elasticScale = popT < 0.7f
                ? (popT / 0.7f) * 1.07f
                : 1.07f - ((popT - 0.7f) / 0.3f) * 0.07f;

        int accent = def.rarity().rgb;
        boolean foil = ClientCache.DATA.isFoil(def.id());
        boolean inSquad = ClientCache.DATA.isInSquad(def.id());
        int totalCards = Math.max(1, ModCards.ALL.size());
        int unlockedNow = ClientCache.DATA.getUnlocked().size();

        // Celebratory drifting rarity & gold confetti behind panel
        for (int i = 0; i < 28; i++) {
            float seed = i * 47.7f;
            float cx = ((seed * 19.3f + elapsed * (0.014f + (i % 4) * 0.004f)) % width);
            float cy = ((seed * 11.1f + elapsed * (0.022f + (i % 5) * 0.005f)) % height);
            int rgb = (i % 3 == 0) ? 0xF7D782 : (i % 3 == 1 ? accent : 0x62D6F5);
            int a = (int) (75 + 75 * Math.sin(elapsed * 0.005 + i * 1.3));
            int sz = (i % 4 == 0) ? 3 : 2;
            g.fill((int) cx, (int) cy, (int) cx + sz, (int) cy + Math.max(1, sz - 1), (a << 24) | (rgb & 0xFFFFFF));
        }

        // Main celebration frame
        VaultTheme.drawPanel(g, px, py, pw, ph, accent);

        // Top celebration header strip
        g.fill(px + 1, py + 1, px + pw - 1, py + 26, VaultTheme.PANEL_HEADER);
        g.fill(px + 1, py + 26, px + pw - 1, py + 27, 0xAA000000 | accent);
        int starCount = Math.min(5, def.rarity().stars);
        VaultTheme.drawRarityStars(g, px + 12, py + 11, starCount, accent);
        g.drawString(font, "NEW CARD UNLOCKED!", px + 16 + starCount * 7, py + 9, VaultTheme.GOLD_BRIGHT, false);

        int queued = QuestUnlockAnimator.getQueuedCount();
        String rewardTag = "+20 Shards" + (queued > 0 ? " • +" + queued + " more" : "");
        VaultTheme.drawPill(g, font, px + pw - 12 - VaultTheme.pillWidth(font, rewardTag), py + 8, rewardTag, 0x7CE08A);

        // Left Stage: Rotating Sunburst + Interactive Bright 3D Card
        VaultTheme.drawSubPanel(g, stageX, stageY, stageW, stageH, accent);
        int cardCx = stageX + stageW / 2;
        int cardCy = stageY + (stageH - 14) / 2;

        g.enableScissor(stageX, stageY, stageX + stageW, stageY + stageH);
        PoseStack pose = g.pose();
        float raySpin = (elapsed * 0.018f) % 360f;
        for (int r = 0; r < 12; r++) {
            pose.pushPose();
            pose.translate(cardCx, cardCy, 0f);
            pose.mulPose(Axis.ZP.rotationDegrees(raySpin + r * 30f));
            int rayColor = (r % 2 == 0) ? (0x26000000 | (accent & 0xFFFFFF)) : 0x18F7D782;
            g.fill(-6, -120, 6, 0, rayColor);
            pose.popPose();
        }
        g.disableScissor();
        g.flush();

        // Scale 3D card strictly to fit inside stage with crisp breathing margin
        float maxCardH = Math.max(60f, stageH - 26f);
        float maxCardW = (stageW - 22f) / 0.75f;
        float baseScale = Math.min(126f, Math.min(maxCardH, maxCardW));

        float targetFlip = showBack ? 180f : 0f;
        flipAngle = Mth.lerp(smooth(12), flipAngle, targetFlip);
        if (!dragging) {
            float idleYaw = (float) Math.sin(elapsed * 0.0016) * 12f;
            float idlePitch = (float) Math.cos(elapsed * 0.0012) * 4f;
            dragYaw = Mth.lerp(smooth(5), dragYaw, idleYaw);
            dragPitch = Mth.lerp(smooth(5), dragPitch, idlePitch);
        }
        float entrySpin = (1f - easeOut) * 180f;

        CardRenderUtil.beginBrightGuiCard();
        pose.pushPose();
        pose.translate(cardCx, cardCy, 190f);
        float s = baseScale * elasticScale;
        pose.scale(s, -s, s);
        pose.mulPose(Axis.XP.rotationDegrees(dragPitch));
        pose.mulPose(Axis.YP.rotationDegrees(dragYaw + flipAngle + entrySpin));
        MultiBufferSource.BufferSource buf = g.bufferSource();
        float timeSec = com.fatgoats.tcg.client.screen.VaultTheme.seconds();
        CardRenderUtil.renderCard3D(pose, buf, def, false, foil, 0,
                CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, timeSec, ClientCache.DATA.getFinish(def.id()));
        buf.endBatch();
        pose.popPose();
        CardRenderUtil.endBrightGuiCard();

        g.drawCenteredString(font, "Drag to rotate 3D", cardCx, stageY + stageH - 11, VaultTheme.TEXT_MUTED);
        VaultTheme.drawStyledButton(g, font, stageX, by2, stageW, 17,
                showBack ? "Show Front" : "Flip Card", false, inRect(mouseX, mouseY, stageX, by2, stageW, 17));

        // Right Column: Bottom-anchored progress + buttons, dynamic-height Lore box (ZERO overlap!)
        int rx = stageX + stageW + 14;
        int rw = px + pw - rx - 12;

        // Bottom-anchored collection progress & quest line
        int progBarY = by1 - 12;
        int progLabelY = progBarY - 10;
        int questY = progLabelY - 11;

        // Top-down identity + stats
        int ry = py + 34;
        g.drawString(font, VaultTheme.truncate(font, def.name(), rw), rx, ry, 0xFF000000 | accent, false);
        ry += 11;

        int pillX = rx;
        VaultTheme.drawPill(g, font, pillX, ry, def.rarity().shortLabel, accent);
        pillX += VaultTheme.pillWidth(font, def.rarity().shortLabel) + 4;
        String elText = def.element().label.toUpperCase();
        VaultTheme.drawPill(g, font, pillX, ry, elText, def.element().rgb);
        pillX += VaultTheme.pillWidth(font, elText) + 4;
        if (pillX + VaultTheme.pillWidth(font, def.character()) <= rx + rw) {
            VaultTheme.drawPill(g, font, pillX, ry, def.character(), 0x9EA6BA);
        }
        ry += 15;

        // Optional quote only when there's generous vertical room
        if (!def.quote().isEmpty() && (questY - (ry + 42)) >= 40) {
            g.drawString(font, "\"" + VaultTheme.truncate(font, def.quote(), rw - 6) + "\"", rx, ry, VaultTheme.GOLD_BRIGHT, false);
            ry += 11;
        }

        // Animated 4-Stat RPG Bars (2x2 clean grid)
        float statEase = Mth.clamp((elapsed - 140f) / 560f, 0f, 1f);
        statEase = 1f - (1f - statEase) * (1f - statEase);
        int hw = (rw - 10) / 2;
        drawStat(g, rx, ry, hw, "HP", def.hp(), 3500f, 0x7CE08A, statEase);
        drawStat(g, rx + hw + 10, ry, hw, "ATK", def.atk(), 3500f, 0xFF6B6B, statEase);
        ry += 13;
        drawStat(g, rx, ry, hw, "DEF", def.def(), 3500f, 0x62D6F5, statEase);
        drawStat(g, rx + hw + 10, ry, hw, "SPD", def.spd(), 3500f, 0xF7D782, statEase);
        ry += 15;

        // Flexible Ability & Lore Panel filling exact available space above quest line!
        int loreH = questY - ry - 5;
        if (loreH >= 20) {
            VaultTheme.drawSubPanel(g, rx, ry, rw, loreH);
            g.drawString(font, VaultTheme.truncate(font, "Ability: " + def.ability(), rw - 10), rx + 5, ry + 4, VaultTheme.TEXT_AQUA, false);
            int maxLoreLines = Math.max(0, (loreH - 17) / 9);
            if (maxLoreLines > 0) {
                List<FormattedCharSequence> loreLines = font.split(Component.literal(def.lore()), rw - 10);
                for (int i = 0; i < Math.min(maxLoreLines, loreLines.size()); i++) {
                    g.drawString(font, loreLines.get(i), rx + 5, ry + 15 + i * 9, VaultTheme.TEXT_WHITE, false);
                }
            }
        }

        // Quest Completed Badge (guaranteed clear of Lore & Progress!)
        g.drawString(font, VaultTheme.truncate(font, "Quest: " + def.questDesc(), rw), rx, questY, VaultTheme.TEXT_GREEN, false);

        // Animated Collection Progress Box
        float progT = Mth.clamp((elapsed - 220f) / 700f, 0f, 1f);
        float shownCount = Mth.lerp(progT * progT * (3f - 2f * progT), prevUnlockedCount, unlockedNow);
        int pct = Math.round((unlockedNow * 100f) / totalCards);
        String rank = VaultTheme.collectorRank(unlockedNow, totalCards);
        g.drawString(font, "Collection  " + unlockedNow + "/" + totalCards + " (" + pct + "%)", rx, progLabelY, VaultTheme.TEXT_WHITE, false);
        g.drawString(font, rank, rx + rw - font.width(rank), progLabelY, VaultTheme.collectorRankColor(unlockedNow, totalCards), false);
        VaultTheme.drawProgressBar(g, rx, progBarY, rw, 6, shownCount / totalCards, accent);

        // Action Bar (2 clean bottom-anchored rows)
        int bw3 = (rw - 12) / 3;
        VaultTheme.drawStyledButton(g, font, rx, by1, bw3, 16, inSquad ? "In Squad" : "+ Squad", inSquad, inRect(mouseX, mouseY, rx, by1, bw3, 16));
        VaultTheme.drawStyledButton(g, font, rx + bw3 + 6, by1, bw3, 16, "Inspect 3D", false, inRect(mouseX, mouseY, rx + bw3 + 6, by1, bw3, 16));
        VaultTheme.drawStyledButton(g, font, rx + (bw3 + 6) * 2, by1, bw3, 16, "Open Vault", false, inRect(mouseX, mouseY, rx + (bw3 + 6) * 2, by1, bw3, 16));

        String cta = queued > 0 ? "CLAIM & NEXT (" + queued + ")" : "CLAIM & CLOSE";
        VaultTheme.drawStyledButton(g, font, rx, by2, rw, 17, cta, true, inRect(mouseX, mouseY, rx, by2, rw, 17));

        // Brief radiant arrival flash
        if (elapsed < 340) {
            int alpha = (int) ((1f - elapsed / 340f) * 105);
            g.fill(0, 0, width, height, (alpha << 24) | (accent & 0xFFFFFF));
        }
    }

    private void drawStat(GuiGraphics g, int x, int y, int w, String label, int val, float max, int color, float ease) {
        int shownVal = Math.round(val * ease);
        g.drawString(font, label + " " + shownVal, x, y, 0xFF000000 | color, false);
        int barX = x + 48;
        int barW = Math.max(16, w - 48);
        VaultTheme.drawProgressBar(g, barX, y + 1, barW, 5, (val / max) * ease, color);
    }

    private void closeOrNext() {
        String next = QuestUnlockAnimator.pollNextQueuedCard();
        if (next != null) {
            Minecraft.getInstance().setScreen(new CardUnlockScreen(next));
        } else {
            onClose();
        }
    }

    @Override
    protected boolean vaultClicked(double mx, double my, int button) {
        if (def == null) return false;
        if (inRect(mx, my, stageX, stageY, stageW, stageH)) {
            dragging = true;
            return true;
        }
        if (inRect(mx, my, stageX, by2, stageW, 17)) {
            showBack = !showBack;
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.2f));
            return true;
        }
        int rx = stageX + stageW + 14;
        int rw = px + pw - rx - 12;
        int bw3 = (rw - 12) / 3;

        if (inRect(mx, my, rx, by1, bw3, 16)) {
            ModNetwork.sendToServer(new C2SBinderActionPacket(C2SBinderActionPacket.TOGGLE_SQUAD, def.id(), 0));
            return true;
        }
        if (inRect(mx, my, rx + bw3 + 6, by1, bw3, 16)) {
            Minecraft.getInstance().setScreen(new CardInspectorScreen(def.id(), ClientCache.DATA.isFoil(def.id()), 0, true));
            return true;
        }
        if (inRect(mx, my, rx + (bw3 + 6) * 2, by1, bw3, 16)) {
            Minecraft.getInstance().setScreen(new BinderScreen());
            return true;
        }
        if (inRect(mx, my, rx, by2, rw, 17)) {
            closeOrNext();
            return true;
        }
        return super.vaultClicked(mx, my, button);
    }

    @Override
    protected boolean vaultDragged(double mx, double my, int button, double dx, double dy) {
        if (dragging) {
            dragYaw += (float) dx * 1.1f;
            dragPitch = Mth.clamp(dragPitch + (float) dy * 0.9f, -40f, 40f);
            return true;
        }
        return super.vaultDragged(mx, my, button, dx, dy);
    }

    @Override
    protected boolean vaultReleased(double mx, double my, int button) {
        dragging = false;
        return super.vaultReleased(mx, my, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_SPACE || keyCode == GLFW.GLFW_KEY_ESCAPE) {
            closeOrNext();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private boolean inRect(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
