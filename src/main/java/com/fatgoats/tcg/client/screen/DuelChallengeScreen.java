package com.fatgoats.tcg.client.screen;

import com.fatgoats.tcg.network.C2SDuelLobbyPacket;
import com.fatgoats.tcg.network.ModNetwork;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

/**
 * Dramatic challenge notification popup displayed to the targeted player!
 * Options: FIGHT (accept & get lifted/shrunk onto the duel table!) or FLEE (decline).
 */
public class DuelChallengeScreen extends Screen {
    private static final long TIMEOUT_MS = 20000L;

    private final BlockPos arenaPos;
    private final String challengerName;
    private final long openMs = System.currentTimeMillis();
    private boolean answered = false;
    private int px, py, pw, ph;

    public DuelChallengeScreen(BlockPos arenaPos, String challengerName) {
        super(Component.literal("Duel Challenge!"));
        this.arenaPos = arenaPos;
        this.challengerName = challengerName;
    }

    @Override
    protected void init() {
        pw = Math.min(316, width - 24);
        ph = 148;
        px = (width - pw) / 2;
        py = (height - ph) / 2;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partialTick) {
        long elapsed = System.currentTimeMillis() - openMs;
        if (elapsed >= TIMEOUT_MS && !answered) {
            answer(false);
            return;
        }
        float remain = 1f - (elapsed / (float) TIMEOUT_MS);

        VaultTheme.drawBackdrop(g, width, height);
        VaultTheme.drawPanel(g, px, py, pw, ph, 0xF08CE8);

        g.drawCenteredString(font, "⚔ YOU'VE BEEN CHALLENGED! ⚔", px + pw / 2, py + 14, VaultTheme.GOLD_BRIGHT);
        g.fill(px + 18, py + 29, px + pw - 18, py + 30, VaultTheme.GOLD_DIM);

        g.drawCenteredString(font, challengerName, px + pw / 2, py + 44, VaultTheme.TEXT_AQUA);
        g.drawCenteredString(font, "has challenged you to a Live Table Duel!", px + pw / 2, py + 58, VaultTheme.TEXT_WHITE);
        g.drawCenteredString(font, "Accept to shrink onto the Duel Field!", px + pw / 2, py + 72, VaultTheme.TEXT_MUTED);

        // Countdown bar
        VaultTheme.drawProgressBar(g, px + 24, py + 89, pw - 48, 6, remain, remain > 0.35f ? 0xF5D07A : 0xFF6B6B);

        int by = py + ph - 36;
        int bw = 114;
        int fightX = px + pw / 2 - bw - 8;
        int fleeX = px + pw / 2 + 8;
        VaultTheme.drawStyledButton(g, font, fightX, by, bw, 22, "⚔ FIGHT!", true, inRect(mx, my, fightX, by, bw, 22));
        VaultTheme.drawDangerButton(g, font, fleeX, by, bw, 22, "FLEE", true, inRect(mx, my, fleeX, by, bw, 22));
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button != 0) return super.mouseClicked(mx, my, button);
        int by = py + ph - 36;
        int bw = 114;
        int fightX = px + pw / 2 - bw - 8;
        int fleeX = px + pw / 2 + 8;
        if (inRect(mx, my, fightX, by, bw, 22)) { answer(true); return true; }
        if (inRect(mx, my, fleeX, by, bw, 22)) { answer(false); return true; }
        return super.mouseClicked(mx, my, button);
    }

    private void answer(boolean accept) {
        if (answered) return;
        answered = true;
        if (minecraft != null) {
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(
                    accept ? SoundEvents.RAID_HORN.get() : SoundEvents.UI_BUTTON_CLICK.get(), accept ? 1.2f : 0.9f));
        }
        ModNetwork.sendToServer(new C2SDuelLobbyPacket(
                accept ? C2SDuelLobbyPacket.ACCEPT : C2SDuelLobbyPacket.FLEE, arenaPos, challengerName));
        if (minecraft != null) minecraft.setScreen(null);
    }

    @Override
    public void onClose() {
        if (!answered) answer(false);
        else super.onClose();
    }

    private boolean inRect(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
