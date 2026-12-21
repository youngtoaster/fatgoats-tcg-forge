package com.fatgoats.tcg.client.screen;

import com.fatgoats.tcg.network.C2SDuelLobbyPacket;
import com.fatgoats.tcg.network.ModNetwork;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

import java.util.List;

/**
 * Opened when right-clicking a Duel Arena table!
 * Displays the Solo NPC Battle option (with Rookie / Champion / Mythic tiers that launch
 * the FULL live shrunk-down 3D tabletop duel!) AND every player within a 10-block radius.
 */
public class DuelLobbyScreen extends VaultScreen {
    private static final String[] DIFF_LABELS = {"Rookie", "Champion", "Mythic"};
    private final BlockPos arenaPos;
    private final List<String> nearbyPlayers;
    private int scroll;
    private int selectedDiff = 0;
    private int px, py, pw, ph;

    public DuelLobbyScreen(BlockPos arenaPos, List<String> nearbyPlayers) {
        super(Component.literal("Duel Field Lobby"));
        this.arenaPos = arenaPos;
        this.nearbyPlayers = nearbyPlayers;
    }

    @Override
    protected void layout() {
        pw = Math.min(352, width - 20);
        ph = Math.min(252, height - 20);
        px = (width - pw) / 2;
        py = (height - ph) / 2;
    }

    @Override
    protected void paint(GuiGraphics g, int mx, int my, float partialTick) {
        VaultTheme.drawBackdrop(g, width, height);
        VaultTheme.drawPanel(g, px, py, pw, ph, 0xF5D07A);

        g.drawCenteredString(font, "✦ DUEL FIELD LOBBY ✦", px + pw / 2, py + 11, VaultTheme.GOLD_BRIGHT);
        g.drawCenteredString(font, "Play solo or challenge a nearby collector", px + pw / 2, py + 24, VaultTheme.TEXT_MUTED);
        g.fill(px + 14, py + 36, px + pw - 14, py + 37, VaultTheme.GOLD_DIM);

        // NPC Battle panel with difficulty pills + PLAY launch button
        int nx = px + 18, ny = py + 43, nw = pw - 36, nh = 54;
        VaultTheme.drawSubPanel(g, nx, ny, nw, nh, 0xF5D07A);
        g.drawString(font, "NPC TABLE BATTLE (Solo)", nx + 10, ny + 7, VaultTheme.GOLD_BRIGHT, false);
        g.drawString(font, new String[]{"3 emeralds + 25 shards","6 emeralds + 60 shards","12 emeralds + 120 shards"}[selectedDiff], nx + 10, ny + 18, VaultTheme.TEXT_MUTED, false);

        int pillY = ny + 32;
        int pillW = 62;
        for (int i = 0; i < 3; i++) {
            int bx = nx + 10 + i * (pillW + 5);
            VaultTheme.drawStyledButton(g, font, bx, pillY, pillW, 15, DIFF_LABELS[i], i == selectedDiff, inRect(mx, my, bx, pillY, pillW, 15));
        }
        int playX = nx + nw - 76, playY = ny + 17;
        VaultTheme.drawStyledButton(g, font, playX, playY, 66, 22, "PLAY!", true, inRect(mx, my, playX, playY, 66, 22));

        // Nearby players section
        int listTitleY = py + 107;
        g.drawString(font, "PLAYERS WITHIN 10 BLOCKS (" + nearbyPlayers.size() + ")", px + 18, listTitleY, VaultTheme.TEXT_AQUA, false);
        int rowY = listTitleY + 13;
        int maxRows = Math.max(1, (py + ph - 38 - rowY) / 26);

        if (nearbyPlayers.size()>maxRows) g.drawString(font,"Scroll  "+(scroll+1)+"-"+(scroll+maxRows),px+pw-98,listTitleY,VaultTheme.TEXT_MUTED,false);
        if (nearbyPlayers.isEmpty()) {
            VaultTheme.drawSubPanel(g, nx, rowY, nw, 46, 0x2F3752);
            g.drawCenteredString(font, "No other players within 10 blocks.", px + pw / 2, rowY + 12, VaultTheme.TEXT_MUTED);
            g.drawCenteredString(font, "Invite a friend closer or battle an NPC above!", px + pw / 2, rowY + 25, VaultTheme.TEXT_DIM);
        } else {
            for (int i = 0; i < Math.min(maxRows, nearbyPlayers.size()-scroll); i++) {
                String name = nearbyPlayers.get(i+scroll);
                int ry = rowY + i * 26;
                boolean hov = inRect(mx, my, nx, ry, nw, 22);
                VaultTheme.drawSubPanel(g, nx, ry, nw, 22, hov ? 0x62D6F5 : 0x2D3550);
                if (hov) g.fill(nx, ry, nx + nw, ry + 22, 0x2062D6F5);
                g.drawString(font, name, nx + 10, ry + 7, VaultTheme.TEXT_WHITE, false);
                VaultTheme.drawPill(g, font, nx + nw - 74, ry + 5, "CHALLENGE", 0xF08CE8);
            }
        }

        // Close button
        int bx = px + pw / 2 - 42, by = py + ph - 28;
        VaultTheme.drawStyledButton(g, font, bx, by, 84, 18, "Close", false, inRect(mx, my, bx, by, 84, 18));
    }

    @Override
    protected boolean vaultClicked(double mx, double my, int button) {
        if (button != 0) return super.vaultClicked(mx, my, button);
        int nx = px + 18, ny = py + 43, nw = pw - 36;
        int pillY = ny + 32;
        int pillW = 62;
        for (int i = 0; i < 3; i++) {
            int bx = nx + 10 + i * (pillW + 5);
            if (inRect(mx, my, bx, pillY, pillW, 15)) {
                selectedDiff = i;
                playClick();
                return true;
            }
        }
        int playX = nx + nw - 76, playY = ny + 17;
        if (inRect(mx, my, playX, playY, 66, 22)) {
            playClick();
            ModNetwork.sendToServer(new C2SDuelLobbyPacket(C2SDuelLobbyPacket.NPC_BATTLE, arenaPos, String.valueOf(selectedDiff)));
            onClose();
            return true;
        }
        int rowY = py + 120;
        int maxRows = Math.max(1, (py + ph - 38 - rowY) / 26);
        for (int i = 0; i < Math.min(maxRows, nearbyPlayers.size()-scroll); i++) {
            int ry = rowY + i * 26;
            if (inRect(mx, my, nx, ry, nw, 22)) {
                playClick();
                ModNetwork.sendToServer(new C2SDuelLobbyPacket(C2SDuelLobbyPacket.SEND_CHALLENGE, arenaPos, nearbyPlayers.get(i+scroll)));
                onClose();
                return true;
            }
        }
        int bx = px + pw / 2 - 42, by = py + ph - 28;
        if (inRect(mx, my, bx, by, 84, 18)) {
            playClick();
            onClose();
            return true;
        }
        return super.vaultClicked(mx, my, button);
    }

    @Override protected boolean vaultScrolled(double x,double y,double d) {
        int rows = Math.max(1,(ph-158)/26);
        scroll = Math.max(0, Math.min(nearbyPlayers.size()-rows, scroll-(int)Math.signum(d)));
        return true;
    }

    private void playClick() {
        if (minecraft != null) {
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0f));
        }
    }

    private boolean inRect(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
