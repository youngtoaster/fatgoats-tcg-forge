package com.fatgoats.tcg.client.render;

import com.fatgoats.tcg.client.ClientCache;
import com.fatgoats.tcg.client.screen.CardUnlockScreen;
import com.fatgoats.tcg.client.screen.VaultTheme;
import com.fatgoats.tcg.data.CardDefinition;
import com.fatgoats.tcg.data.ModCards;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

public class UnlockToastOverlay implements IGuiOverlay {
    public static final UnlockToastOverlay INSTANCE = new UnlockToastOverlay();

    @Override
    public void render(ForgeGui gui, GuiGraphics g, float partialTick, int screenWidth, int screenHeight) {
        Minecraft mc = Minecraft.getInstance();
        Font font = mc.font;

        // 0. First-person Hand Catch -> Hotbar/Inventory Absorb animation (Phases 3 & 4)!
        QuestUnlockAnimator.renderHudCatchAndAbsorb(g, screenWidth, screenHeight);
        CrackerSkyRenderer.renderHudAbsorb(g, screenWidth, screenHeight);
        SleeveAnimator.drawHud(g, screenWidth, screenHeight, partialTick);

        // 0b. Brief radiant sky booster pack explosion flash!
        float flash = BoosterSkyRenderer.getScreenFlashAlpha();
        if (flash > 0.01f) {
            int fa = (int) (Math.min(1f, flash) * 110);
            g.fill(0, 0, screenWidth, screenHeight, (fa << 24) | 0xFFF2BE);
        }
        // 0c. Brief electric lightning slam flash from Thor's Hammer Card Cracker!
        float cFlash = CrackerSkyRenderer.getScreenFlashAlpha();
        if (cFlash > 0.01f) {
            int ca = (int) (Math.min(1f, cFlash) * 120);
            g.fill(0, 0, screenWidth, screenHeight, (ca << 24) | 0xB8EEFF);
        }

        // Hide overlays cleanly while the celebratory unlock menu is on screen
        if (mc.screen instanceof CardUnlockScreen) return;

        // 1. Pinned Quest Tracker Pill (top-left, subtle & unobtrusive)
        String pinnedId = ClientCache.DATA.getPinnedQuestId();
        if (pinnedId != null && !pinnedId.isEmpty() && !ClientCache.DATA.isUnlocked(pinnedId) && mc.screen == null) {
            CardDefinition pDef = ModCards.get(pinnedId);
            if (pDef != null) {
                int qx = 10, qy = 10;
                int qw = Math.min(224, Math.max(154, font.width(pDef.questDesc()) + 46));
                VaultTheme.drawPanel(g, qx, qy, qw, 34, pDef.rarity().rgb);
                g.blit(pDef.frontTexture(), qx + 5, qy + 4, 0, 0, 19, 26, 19, 26);
                g.drawString(font, "TRACKED QUEST", qx + 30, qy + 5, VaultTheme.GOLD_BRIGHT, false);
                g.drawString(font, VaultTheme.truncate(font, pDef.questDesc(), qw - 38), qx + 30, qy + 18, VaultTheme.TEXT_WHITE, false);
            }
        }

        // 2. Cinematic Unlock Toast (top-right sliding banner)
        String id = ClientCache.toastCardId;
        if (id == null) return;
        long elapsed = System.currentTimeMillis() - ClientCache.toastStartMs;
        if (elapsed > ClientCache.TOAST_DURATION_MS) {
            ClientCache.toastCardId = null;
            return;
        }

        CardDefinition def = ModCards.get(id);
        if (def == null) return;

        float slide;
        if (elapsed < 380) {
            float t = elapsed / 380f;
            slide = 1f - (1f - t) * (1f - t);
        } else if (elapsed > ClientCache.TOAST_DURATION_MS - 420) {
            float t = (ClientCache.TOAST_DURATION_MS - elapsed) / 420f;
            slide = Math.max(0f, t * t);
        } else {
            slide = 1f;
        }

        int w = 244;
        int h = 72;
        int x = screenWidth - (int) ((w + 14) * slide);
        int y = screenHeight < 280 && pinnedId!=null && !pinnedId.isEmpty() ? 58 : 14;

        VaultTheme.drawPanel(g, x, y, w, h, def.rarity().rgb);
        g.fill(x + 5, y + 4, x + 51, y + 66, 0xFF000000 | def.rarity().rgb);
        g.blit(def.frontTexture(), x + 7, y + 6, 0, 0, 42, 58, 42, 58);

        g.drawString(font, "CARD UNLOCKED! +20 Shards", x + 56, y + 8, VaultTheme.GOLD_BRIGHT, false);
        g.drawString(font, VaultTheme.truncate(font, def.name(), w - 64), x + 56, y + 21, VaultTheme.TEXT_WHITE, false);
        VaultTheme.drawPill(g, font, x + 56, y + 34, def.rarity().shortLabel, def.rarity().rgb);
        VaultTheme.drawPill(g, font, x + 56 + VaultTheme.pillWidth(font, def.rarity().shortLabel) + 4, y + 34, def.element().code, def.element().rgb);
        VaultTheme.drawRarityStars(g, x + 56, y + 51, Math.min(5, def.rarity().stars), def.rarity().rgb);
        VaultTheme.drawProgressBar(g,x+56,y+64,w-66,2,1f-elapsed/(float)ClientCache.TOAST_DURATION_MS,def.rarity().rgb);
        String stats = "HP " + def.hp() + "  ATK " + def.atk();
        g.drawString(font, stats, x + w - 8 - font.width(stats), y + 50, VaultTheme.TEXT_MUTED, false);
    }
}
