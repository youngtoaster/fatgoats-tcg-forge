package com.fatgoats.tcg.client.screen;

import com.fatgoats.tcg.client.ClientCache;
import com.fatgoats.tcg.data.CardDefinition;
import com.fatgoats.tcg.data.CardHelper;
import com.fatgoats.tcg.network.C2SStationActionPacket;
import com.fatgoats.tcg.network.ModNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Clean station UI covering #8 Vending Stand, #9 Card Fusion Anvil, and #10 Pack Gacha Machine!
 */
public class StationScreen extends Screen {
    public static final int VENDING = 0;
    public static final int FUSION = 1;
    public static final int GACHA = 2;

    private final int mode;
    private int px, py, pw, ph;
    private int slotA = -1, slotB = -1;
    private final List<Integer> cardSlots = new ArrayList<>();

    public StationScreen(int mode) {
        super(Component.literal(mode == FUSION ? "Card Fusion Anvil" : (mode == GACHA ? "Pack Gacha Machine" : "TCG Vending Stand")));
        this.mode = mode;
    }

    @Override
    protected void init() {
        pw = Math.min(390, width - 16);
        ph = Math.min(228, height - 14);
        px = (width - pw) / 2;
        py = (height - ph) / 2;
        refreshSlots();
    }

    private void refreshSlots() {
        cardSlots.clear();
        if (Minecraft.getInstance().player == null) return;
        Inventory inv = Minecraft.getInstance().player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            if (CardHelper.isCard(inv.getItem(i))) cardSlots.add(i);
        }
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partialTick) {
        VaultTheme.drawBackdrop(g, width, height);
        int accent = mode == FUSION ? 0xC87CFF : (mode == GACHA ? 0xFF6B6B : 0xF5D07A);
        VaultTheme.drawPanel(g, px, py, pw, ph, accent);
        String title = mode == FUSION ? "CARD FUSION ANVIL" : (mode == GACHA ? "PACK GACHA MACHINE" : "TCG VENDING STAND");
        g.drawCenteredString(font, title, px + pw / 2, py + 10, 0xFF000000 | accent);
        g.drawCenteredString(font, ClientCache.DATA.getShards() + " Goat Shards", px + pw / 2, py + 23, VaultTheme.TEXT_AQUA);

        if (mode == VENDING) {
            VaultTheme.drawStyledButton(g, font, px + 36, py + 52, pw - 72, 24, "Buy Booster Pack (75 Shards)", ClientCache.DATA.getShards() >= 75, inRect(mx, my, px + 36, py + 52, pw - 72, 24));
            VaultTheme.drawStyledButton(g, font, px + 36, py + 84, pw - 72, 24, "Buy Celestial God Pack (400 Shards)", ClientCache.DATA.getShards() >= 400, inRect(mx, my, px + 36, py + 84, pw - 72, 24));
            VaultTheme.drawStyledButton(g, font, px + 36, py + 116, pw - 72, 24, "Sell First Inventory Card for Shards", !cardSlots.isEmpty(), inRect(mx, my, px + 36, py + 116, pw - 72, 24));
        } else if (mode == GACHA) {
            g.drawCenteredString(font, "Prizes: God Pack (Jackpot!), Binder Bomb, Golden Slab,", px + pw / 2, py + 52, VaultTheme.TEXT_WHITE);
            g.drawCenteredString(font, "Chaos Pack, Foil Spray, Cracker, Sleeve, Cream & Booster!", px + pw / 2, py + 66, VaultTheme.TEXT_MUTED);
            long ms = System.currentTimeMillis();
            String[] spin = {"GOD PACK!", "DUPLICATOR!", "GOLDEN SLAB", "FOIL SPRAY", "CRACKER", "SLEEVE", "MINT CREAM", "CHAOS PACK"};
            String shown = spin[(int) ((ms / 180L) % spin.length)];
            VaultTheme.drawSubPanel(g, px + 70, py + 90, pw - 140, 32, accent);
            g.drawCenteredString(font, "★ " + shown + " ★", px + pw / 2, py + 102, VaultTheme.GOLD_BRIGHT);
            VaultTheme.drawStyledButton(g, font, px + 84, py + 140, pw - 168, 26, "SPIN GACHA! (60 Shards)", ClientCache.DATA.getShards() >= 60, inRect(mx, my, px + 84, py + 140, pw - 168, 26));
        } else {
            g.drawCenteredString(font, "Pick 2 cards of the SAME rarity to fuse higher!", px + pw / 2, py + 38, VaultTheme.TEXT_MUTED);
            Inventory inv = Minecraft.getInstance().player != null ? Minecraft.getInstance().player.getInventory() : null;
            if (inv != null) {
                int cols = 6, tw = 42, th = 56, gap = 6;
                int sx = px + (pw - (cols * tw + (cols - 1) * gap)) / 2;
                int sy = py + 54;
                for (int i = 0; i < Math.min(12, cardSlots.size()); i++) {
                    int slot = cardSlots.get(i);
                    CardDefinition def = CardHelper.getDef(inv.getItem(slot));
                    if (def == null) continue;
                    int x = sx + (i % cols) * (tw + gap);
                    int y = sy + (i / cols) * (th + gap);
                    boolean sel = (slot == slotA || slot == slotB);
                    VaultTheme.drawCardThumb(g, font, def, x, y, tw, th, true, CardHelper.isFoil(inv.getItem(slot)), 0, CardHelper.getGrade(inv.getItem(slot)), inRect(mx, my, x, y, tw, th), false, sel);
                }
            }
            boolean ready = slotA >= 0 && slotB >= 0 && slotA != slotB;
            VaultTheme.drawStyledButton(g, font, px + 92, py + ph - 50, pw - 184, 20, ready ? "FUSE SELECTED CARDS!" : "Select 2 Cards", ready, ready && inRect(mx, my, px + 92, py + ph - 50, pw - 184, 20));
        }
        VaultTheme.drawStyledButton(g, font, px + pw / 2 - 40, py + ph - 24, 80, 16, "Close", false, inRect(mx, my, px + pw / 2 - 40, py + ph - 24, 80, 16));
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (inRect(mx, my, px + pw / 2 - 40, py + ph - 24, 80, 16)) { onClose(); return true; }
        if (mode == VENDING) {
            if (inRect(mx, my, px + 36, py + 52, pw - 72, 24)) { ModNetwork.sendToServer(new C2SStationActionPacket(C2SStationActionPacket.VENDING_BUY_PACK, 0, 0)); return true; }
            if (inRect(mx, my, px + 36, py + 84, pw - 72, 24)) { ModNetwork.sendToServer(new C2SStationActionPacket(C2SStationActionPacket.VENDING_BUY_GOD, 0, 0)); return true; }
            if (inRect(mx, my, px + 36, py + 116, pw - 72, 24)) { ModNetwork.sendToServer(new C2SStationActionPacket(C2SStationActionPacket.VENDING_SELL_CARD, 0, 0)); refreshSlots(); return true; }
        } else if (mode == GACHA) {
            if (inRect(mx, my, px + 84, py + 140, pw - 168, 26)) { ModNetwork.sendToServer(new C2SStationActionPacket(C2SStationActionPacket.GACHA_SPIN, 0, 0)); return true; }
        } else {
            int cols = 6, tw = 42, th = 56, gap = 6;
            int sx = px + (pw - (cols * tw + (cols - 1) * gap)) / 2;
            int sy = py + 54;
            for (int i = 0; i < Math.min(12, cardSlots.size()); i++) {
                int x = sx + (i % cols) * (tw + gap);
                int y = sy + (i / cols) * (th + gap);
                if (inRect(mx, my, x, y, tw, th)) {
                    int s = cardSlots.get(i);
                    if (slotA == s) slotA = -1;
                    else if (slotB == s) slotB = -1;
                    else if (slotA < 0) slotA = s;
                    else slotB = s;
                    return true;
                }
            }
            if (slotA >= 0 && slotB >= 0 && inRect(mx, my, px + 92, py + ph - 50, pw - 184, 20)) {
                ModNetwork.sendToServer(new C2SStationActionPacket(C2SStationActionPacket.FUSE_CARDS, slotA, slotB));
                slotA = -1;
                slotB = -1;
                onClose();
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    private boolean inRect(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
