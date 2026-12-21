package com.fatgoats.tcg.client.screen;

import com.fatgoats.tcg.client.ClientCache;
import com.fatgoats.tcg.data.FatGoatsConfig;
import com.fatgoats.tcg.network.C2SAdminActionPacket;
import com.fatgoats.tcg.network.ModNetwork;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

import java.util.List;

/**
 * Ops / Admin-only master control tome with 4 live tabs:
 *   SETTINGS : Global persistent server toggles, multipliers & grade floor
 *   PLAYERS  : Select any online player to unlock/reset/grant shards/trigger cinematic
 *   ITEMS    : Instant give presets for all 10 new items, packs, slabs, displays & PSA cards
 *   SHOWS    : Launch live sky booster explosions, fairy grading tests & server celebrations
 */
public class AdminBookScreen extends VaultScreen {
    private static final String[] TABS = {"SETTINGS", "PLAYERS", "ITEMS", "SHOWS"};
    private static final String[][] ITEM_BUTTONS = {
            {"5x Booster Packs", "packs"},
            {"2x God Packs", "god_pack"},
            {"2x Chaos Packs", "chaos_pack"},
            {"5x Grading Slabs", "slabs"},
            {"2x Golden Slabs", "golden_slab"},
            {"5x Mint Cream", "restorer"},
            {"3x Foil Spray", "foil_spray"},
            {"3x Shard Pouches", "shard_pouch"},
            {"Merchant Bell", "merchant_bell"},
            {"Card Magnet", "card_magnet"},
            {"5x Confetti Cannon", "party_popper"},
            {"Card Cracker", "card_cracker"},
            {"Card Sleeve", "card_sleeve"},
            {"Binder Bomb", "card_duplicator"},
            {"Relic Staff", "relic_staff"},
            {"Trade Scroll", "trade_scroll"},
            {"Hall of Fame", "hall_of_fame"},
            {"Gacha Machine", "gacha_machine"},
            {"Fusion Anvil", "fusion_anvil"},
            {"Vending Stand", "vending_stand"},
            {"Meteor Drop!", "meteor_drop"},
    };

    private String pending = "";
    private long confirmUntil;

    private boolean armed(String action) {
        return action.equals(pending) && net.minecraft.Util.getMillis()<confirmUntil;
    }

    private void confirm(int action, String target) {
        String key = action+"-"+target;
        if (armed(key)) {
            pending="";
            send(action,target,"");
        } else {
            pending=key;
            confirmUntil=net.minecraft.Util.getMillis()+4000;
        }
    }

    private int activeTab = 0;
    private int selectedPlayerIdx = 0;
    private int px, py, pw, ph;

    public AdminBookScreen() {
        super(Component.literal("FatGoats Admin Command Tome"));
    }

    @Override
    protected void layout() {
        pw = Math.min(460, width - 16);
        ph = Math.min(260, height - 14);
        px = (width - pw) / 2;
        py = (height - ph) / 2;
    }

    private String targetName() {
        List<String> list = ClientCache.ONLINE_PLAYERS;
        if (list.isEmpty()) return "";
        if (selectedPlayerIdx >= list.size()) selectedPlayerIdx = 0;
        return list.get(selectedPlayerIdx);
    }

    @Override
    protected void paint(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        VaultTheme.drawBackdrop(g, width, height);
        VaultTheme.drawPanel(g, px, py, pw, ph, 0xE05252);

        // Header
        g.fill(px + 1, py + 1, px + pw - 1, py + 46, 0xFF241016);
        g.fill(px + 1, py + 46, px + pw - 1, py + 47, VaultTheme.RED_BORDER);
        g.drawString(font, "FATGOATS ADMIN COMMAND TOME", px + 14, py + 8, VaultTheme.GOLD_BRIGHT, false);
        VaultTheme.drawPill(g, font, px + pw - 14 - VaultTheme.pillWidth(font, "OP LEVEL 2+"), py + 6, "OP LEVEL 2+", 0xFF6B6B);

        // Tabs
        int tx = px + 14;
        int tw = Math.min(88, (pw - 44) / 4);
        for (int i = 0; i < TABS.length; i++) {
            VaultTheme.drawStyledButton(g, font, tx, py + 24, tw, 17, TABS[i], i == activeTab, inRect(mouseX, mouseY, tx, py + 24, tw, 17));
            tx += tw + 5;
        }

        if (activeTab == 0) renderSettings(g, mouseX, mouseY);
        else if (activeTab == 1) renderPlayers(g, mouseX, mouseY);
        else if (activeTab == 2) renderItems(g, mouseX, mouseY);
        else renderShows(g, mouseX, mouseY);

        VaultTheme.drawStyledButton(g, font, px + pw - 66, py + ph - 24, 52, 16, "Close", false, inRect(mouseX, mouseY, px + pw - 66, py + ph - 24, 52, 16));
    }

    private void renderSettings(GuiGraphics g, int mx, int my) {
        FatGoatsConfig c = ClientCache.ADMIN_CONFIG;
        int cw = (pw - 36) / 2;
        int y = py + 56;
        int h = 22;
        int gap = 5;

        drawToggle(g, px + 14, y, cw, h, "Auto Quests", c.questsEnabled, mx, my);
        drawToggle(g, px + 22 + cw, y, cw, h, "Booster Sky Show", c.boosterSkyShow, mx, my);
        y += h + gap;
        drawToggle(g, px + 14, y, cw, h, "Fairy Grading Show", c.gradingSkyShow, mx, my);
        drawToggle(g, px + 22 + cw, y, cw, h, "Quest 3D Cinematic", c.questCinematic, mx, my);
        y += h + gap;
        drawToggle(g, px + 14, y, cw, h, "Natural Merchant Spawn", c.merchantNaturalSpawn, mx, my);
        VaultTheme.drawStyledButton(g, font, px + 22 + cw, y, cw, h, "Shard Mult: " + c.shardMultiplier + "x", c.shardMultiplier > 1, inRect(mx, my, px + 22 + cw, y, cw, h));
        y += h + gap;
        VaultTheme.drawStyledButton(g, font, px + 14, y, cw, h, "Foil Boost: +" + c.foilChanceBoost + "%", c.foilChanceBoost > 0, inRect(mx, my, px + 14, y, cw, h));
        VaultTheme.drawStyledButton(g, font, px + 22 + cw, y, cw, h, "Min PSA Grade: " + c.minGradeFloor, c.minGradeFloor > 1, inRect(mx, my, px + 22 + cw, y, cw, h));
        y += h + gap;
        VaultTheme.drawStyledButton(g, font, px + 14, y, cw, h, "Mob Drop Mult: " + c.dropRateMultiplier + "x", c.dropRateMultiplier != 1, inRect(mx, my, px + 14, y, cw, h));
        VaultTheme.drawDangerButton(g, font, px + 22 + cw, y, cw, h, armed(C2SAdminActionPacket.RESET_CONFIG+"-") ? "Click again to reset" : "Reset All Settings", true, inRect(mx, my, px + 22 + cw, y, cw, h));
    }

    private void drawToggle(GuiGraphics g, int x, int y, int w, int h, String label, boolean on, int mx, int my) {
        VaultTheme.drawStyledButton(g, font, x, y, w, h, label + ": " + (on ? "ON" : "OFF"), on, inRect(mx, my, x, y, w, h));
    }

    private void renderPlayers(GuiGraphics g, int mx, int my) {
        String name = targetName();
        int bw = pw - 28;
        VaultTheme.drawSubPanel(g, px + 14, py + 54, bw, 24);
        g.drawString(font, "Target Player: " + (name.isEmpty() ? "(Self)" : name), px + 22, py + 62, VaultTheme.GOLD_BRIGHT, false);
        VaultTheme.drawStyledButton(g, font, px + pw - 96, py + 58, 76, 16, "Next Player", false, inRect(mx, my, px + pw - 96, py + 58, 76, 16));

        int cw = (pw - 36) / 2;
        int y = py + 86;
        int h = 22;
        int gap = 6;
        VaultTheme.drawStyledButton(g, font, px + 14, y, cw, h, "Unlock All 48 Cards", true, inRect(mx, my, px + 14, y, cw, h));
        VaultTheme.drawDangerButton(g, font, px + 22 + cw, y, cw, h, armed(C2SAdminActionPacket.RESET_PLAYER+"-"+name) ? "Confirm wipe of "+name : "Wipe Player Collection", true, inRect(mx, my, px + 22 + cw, y, cw, h));
        y += h + gap;
        VaultTheme.drawStyledButton(g, font, px + 14, y, cw, h, "Grant +100 Shards", false, inRect(mx, my, px + 14, y, cw, h));
        VaultTheme.drawStyledButton(g, font, px + 22 + cw, y, cw, h, "Grant +1000 Shards", false, inRect(mx, my, px + 22 + cw, y, cw, h));
        y += h + gap;
        VaultTheme.drawStyledButton(g, font, px + 14, y, cw, h, "Trigger Unlock Cinematic", false, inRect(mx, my, px + 14, y, cw, h));
        VaultTheme.drawStyledButton(g, font, px + 22 + cw, y, cw, h, "Summon Astral Goat", false, inRect(mx, my, px + 22 + cw, y, cw, h));
    }

    private void renderItems(GuiGraphics g, int mx, int my) {
        int cols = 4;
        int gap = 4;
        int bw = (pw - 28 - gap * (cols - 1)) / cols;
        int bh = 20;
        int sy = py + 52;
        for (int i = 0; i < ITEM_BUTTONS.length; i++) {
            int r = i / cols;
            int c = i % cols;
            int x = px + 14 + c * (bw + gap);
            int y = sy + r * (bh + gap);
            if (y + bh > py + ph - 26) break;
            VaultTheme.drawStyledButton(g, font, x, y, bw, bh, VaultTheme.truncate(font, ITEM_BUTTONS[i][0], bw - 6), false, inRect(mx, my, x, y, bw, bh));
        }
        g.drawString(font, "Items are sent to target player: " + (targetName().isEmpty() ? "Self" : targetName()), px + 14, py + ph - 20, VaultTheme.TEXT_MUTED, false);
    }

    private void renderShows(GuiGraphics g, int mx, int my) {
        int cw = (pw - 36) / 2;
        int y = py + 60;
        int h = 28;
        int gap = 8;
        VaultTheme.drawStyledButton(g, font, px + 14, y, cw, h, "Sky God Booster Event", true, inRect(mx, my, px + 14, y, cw, h));
        VaultTheme.drawStyledButton(g, font, px + 22 + cw, y, cw, h, "Test Fairy: PSA 10", true, inRect(mx, my, px + 22 + cw, y, cw, h));
        y += h + gap;
        VaultTheme.drawStyledButton(g, font, px + 14, y, cw, h, "Test Fairy: Beat-Up PSA 1-3", false, inRect(mx, my, px + 14, y, cw, h));
        VaultTheme.drawStyledButton(g, font, px + 22 + cw, y, cw, h, "Server-Wide Fireworks!", true, inRect(mx, my, px + 22 + cw, y, cw, h));
        y += h + gap;
        VaultTheme.drawStyledButton(g, font, px + 14, y, cw, h, "Summon Card Merchant", false, inRect(mx, my, px + 14, y, cw, h));
        VaultTheme.drawStyledButton(g, font, px + 22 + cw, y, cw, h, "Summon Astral Goat", false, inRect(mx, my, px + 22 + cw, y, cw, h));
    }

    @Override
    protected boolean vaultClicked(double mx, double my, int button) {
        if (inRect(mx, my, px + pw - 66, py + ph - 24, 52, 16)) { onClose(); return true; }

        int tx = px + 14;
        int tw = Math.min(88, (pw - 44) / 4);
        for (int i = 0; i < TABS.length; i++) {
            if (inRect(mx, my, tx, py + 24, tw, 17)) { pending=""; activeTab = i; return true; }
            tx += tw + 5;
        }

        String tgt = targetName();
        int cw = (pw - 36) / 2;

        if (activeTab == 0) {
            int y = py + 56, h = 22, gap = 5;
            if (inRect(mx, my, px + 14, y, cw, h)) send(C2SAdminActionPacket.TOGGLE_QUESTS, "", "");
            else if (inRect(mx, my, px + 22 + cw, y, cw, h)) send(C2SAdminActionPacket.TOGGLE_BOOSTER_SHOW, "", "");
            y += h + gap;
            if (inRect(mx, my, px + 14, y, cw, h)) send(C2SAdminActionPacket.TOGGLE_GRADING_SHOW, "", "");
            else if (inRect(mx, my, px + 22 + cw, y, cw, h)) send(C2SAdminActionPacket.TOGGLE_QUEST_CINEMATIC, "", "");
            y += h + gap;
            if (inRect(mx, my, px + 14, y, cw, h)) send(C2SAdminActionPacket.TOGGLE_MERCHANT_SPAWN, "", "");
            else if (inRect(mx, my, px + 22 + cw, y, cw, h)) send(C2SAdminActionPacket.CYCLE_SHARD_MULT, "", "");
            y += h + gap;
            if (inRect(mx, my, px + 14, y, cw, h)) send(C2SAdminActionPacket.CYCLE_FOIL_BOOST, "", "");
            else if (inRect(mx, my, px + 22 + cw, y, cw, h)) send(C2SAdminActionPacket.CYCLE_MIN_GRADE, "", "");
            y += h + gap;
            if (inRect(mx, my, px + 14, y, cw, h)) send(C2SAdminActionPacket.CYCLE_DROP_MULT, "", "");
            else if (inRect(mx, my, px + 22 + cw, y, cw, h)) confirm(C2SAdminActionPacket.RESET_CONFIG,"");
            return true;
        } else if (activeTab == 1) {
            if (inRect(mx, my, px + pw - 96, py + 58, 76, 16) && !ClientCache.ONLINE_PLAYERS.isEmpty()) {
                selectedPlayerIdx = (selectedPlayerIdx + 1) % ClientCache.ONLINE_PLAYERS.size();
                return true;
            }
            int y = py + 86, h = 22, gap = 6;
            if (inRect(mx, my, px + 14, y, cw, h)) send(C2SAdminActionPacket.UNLOCK_ALL, tgt, "");
            else if (inRect(mx, my, px + 22 + cw, y, cw, h)) confirm(C2SAdminActionPacket.RESET_PLAYER,tgt);
            y += h + gap;
            if (inRect(mx, my, px + 14, y, cw, h)) send(C2SAdminActionPacket.GIVE_SHARDS, tgt, "100");
            else if (inRect(mx, my, px + 22 + cw, y, cw, h)) send(C2SAdminActionPacket.GIVE_SHARDS, tgt, "1000");
            y += h + gap;
            if (inRect(mx, my, px + 14, y, cw, h)) send(C2SAdminActionPacket.TRIGGER_CINEMATIC, tgt, "");
            else if (inRect(mx, my, px + 22 + cw, y, cw, h)) send(C2SAdminActionPacket.SUMMON_GOAT, tgt, "");
            return true;
        } else if (activeTab == 2) {
            int cols = 4, gap = 4;
            int bw = (pw - 28 - gap * (cols - 1)) / cols;
            int bh = 20, sy = py + 52;
            for (int i = 0; i < ITEM_BUTTONS.length; i++) {
                int r = i / cols, c = i % cols;
                int x = px + 14 + c * (bw + gap);
                int y = sy + r * (bh + gap);
                if (inRect(mx, my, x, y, bw, bh)) {
                    send(C2SAdminActionPacket.GIVE_ITEM, tgt, ITEM_BUTTONS[i][1]);
                    return true;
                }
            }
        } else if (activeTab == 3) {
            int y = py + 60, h = 28, gap = 8;
            if (inRect(mx, my, px + 14, y, cw, h)) send(C2SAdminActionPacket.SKY_BOOSTER_EVENT, tgt, "");
            else if (inRect(mx, my, px + 22 + cw, y, cw, h)) send(C2SAdminActionPacket.TEST_FAIRY_GRADE, tgt, "high");
            y += h + gap;
            if (inRect(mx, my, px + 14, y, cw, h)) send(C2SAdminActionPacket.TEST_FAIRY_GRADE, tgt, "low");
            else if (inRect(mx, my, px + 22 + cw, y, cw, h)) send(C2SAdminActionPacket.SERVER_FIREWORKS, tgt, "");
            y += h + gap;
            if (inRect(mx, my, px + 14, y, cw, h)) send(C2SAdminActionPacket.SUMMON_MERCHANT, tgt, "");
            else if (inRect(mx, my, px + 22 + cw, y, cw, h)) send(C2SAdminActionPacket.SUMMON_GOAT, tgt, "");
            return true;
        }
        return super.vaultClicked(mx, my, button);
    }

    private void send(int action, String target, String arg) {
        ModNetwork.sendToServer(new C2SAdminActionPacket(action, target, arg));
    }

    private boolean inRect(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
