package com.fatgoats.tcg.client.screen;

import com.fatgoats.tcg.client.ClientCache;
import com.fatgoats.tcg.data.CardDefinition;
import com.fatgoats.tcg.data.CardHelper;
import com.fatgoats.tcg.data.ModCards;
import com.fatgoats.tcg.network.C2STradePacket;
import com.fatgoats.tcg.network.ModNetwork;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;

public class TradeScreen extends VaultScreen {
    private InventoryPicker picker;
    private int px, py, pw, ph;

    public TradeScreen() {
        super(Component.literal("Live TCG Trade"));
    }

    @Override
    protected void layout() {
        pw = Math.min(430, width - 16);
        ph = Math.min(240, height - 14);
        px = (width - pw) / 2;
        py = (height - ph) / 2;
    }

    @Override
    protected void paint(GuiGraphics g, int mx, int my, float partialTick) {
        if (picker!=null) { picker.paint(g,width,height,mx,my); return; }
        VaultTheme.drawBackdrop(g, width, height);
        CompoundTag t = ClientCache.TRADE_STATE;
        boolean myReady = t.getBoolean("MyReady");
        boolean theirReady = t.getBoolean("TheirReady");
        VaultTheme.drawPanel(g, px, py, pw, ph, (myReady && theirReady) ? 0x7CE08A : 0xD9A441);

        String other = t.getString("OtherName");
        VaultTheme.drawScreenHeader(g, font, px, py, pw, "LIVE TCG TRADE",
                "You  vs  " + other, (myReady && theirReady) ? 0x7CE08A : 0xD9A441);

        int colW = (pw - 36) / 2;
        // Left: YOUR OFFER
        renderSide(g, px + 14, py + 28, colW, "YOUR OFFER", t.getList("MyOffer", Tag.TAG_COMPOUND), t.getInt("MyShards"), myReady, true);
        // Right: THEIR OFFER
        renderSide(g, px + 22 + colW, py + 28, colW, other + "'s OFFER", t.getList("TheirOffer", Tag.TAG_COMPOUND), t.getInt("TheirShards"), theirReady, false);

        int cy = py + ph - 52;
        VaultTheme.drawStyledButton(g, font, px + 14, cy, 88, 17, "+ Add Card", false, inRect(mx, my, px + 14, cy, 88, 17));
        VaultTheme.drawStyledButton(g, font, px + 106, cy, 46, 17, "+50", false, inRect(mx, my, px + 106, cy, 46, 17));
        VaultTheme.drawStyledButton(g, font, px + 156, cy, 46, 17, "-50", false, inRect(mx, my, px + 156, cy, 46, 17));

        int by = py + ph - 26;
        VaultTheme.drawStyledButton(g, font, px + 14, by, 140, 18, myReady ? "Undo ready" : "CONFIRM READY", myReady, inRect(mx, my, px + 14, by, 140, 18));
        VaultTheme.drawDangerButton(g, font, px + pw - 96, by, 82, 18, "Cancel Trade", true, inRect(mx, my, px + pw - 96, by, 82, 18));
    }

    private void renderSide(GuiGraphics g, int x, int y, int w, String title, ListTag list, int shards, boolean ready, boolean mine) {
        VaultTheme.drawSubPanel(g, x, y, w, 136, ready ? 0x7CE08A : 0x353B52);
        g.drawString(font, VaultTheme.truncate(font,title,w-92), x + 8, y + 6, ready ? VaultTheme.TEXT_GREEN : VaultTheme.GOLD_BRIGHT, false);
        String sh = shards + " Shards";
        g.drawString(font, sh, x + w - 8 - font.width(sh), y + 6, VaultTheme.TEXT_AQUA, false);
        if (ready) VaultTheme.drawPill(g, font, x + w / 2 - 18, y + 118, "READY", 0x7CE08A);

        int cw = 39, ch = 52, gap = 6;
        int sx = x + (w - (cw * 4 + gap * 3)) / 2;
        for (int i = 0; i < 4; i++) {
            int cx = sx + i * (cw + gap);
            int cy = y + 34;
            if (i < list.size()) {
                CompoundTag c = list.getCompound(i);
                CardDefinition def = ModCards.get(c.getString("Id"));
                if (def != null) {
                    VaultTheme.drawCardThumb(g, font, def, cx, cy, cw, ch, true, c.getBoolean("Foil"), 0, c.getInt("Grade"), false,
                            false, false, CardHelper.CardFinish.fromId(c.getInt("Finish")));
                    if (mine) g.drawCenteredString(font, "x", cx + cw / 2, cy + ch + 3, VaultTheme.TEXT_RED);
                    continue;
                }
            }
            VaultTheme.drawSubPanel(g, cx, cy, cw, ch);
        }
    }

    @Override
    protected boolean vaultScrolled(double x,double y,double d) {
        if (picker!=null) picker.scroll(d);
        return true;
    }

    @Override
    protected boolean vaultClicked(double mx, double my, int button) {
        if (button!=0) return false;
        if (picker!=null) {
            if (picker.closeOnClick(mx,my,(a,b)->ModNetwork.sendToServer(new C2STradePacket(C2STradePacket.ADD_SLOT_CARD,a)))) picker=null;
            return true;
        }
        int colW = (pw - 36) / 2;
        int cy = py + ph - 52;
        if (inRect(mx, my, px + 14, cy, 88, 17)) { picker=new InventoryPicker(InventoryPicker.Mode.TRADE); return true; }
        if (inRect(mx, my, px + 106, cy, 46, 17)) { ModNetwork.sendToServer(new C2STradePacket(C2STradePacket.ADJUST_SHARDS, 50)); return true; }
        if (inRect(mx, my, px + 156, cy, 46, 17)) { ModNetwork.sendToServer(new C2STradePacket(C2STradePacket.ADJUST_SHARDS, -50)); return true; }

        // Remove offered cards by clicking slot
        int cw = 39, ch = 52, gap = 6;
        int sx = px + 14 + (colW - (cw * 4 + gap * 3)) / 2;
        for (int i = 0; i < 4; i++) {
            if (inRect(mx, my, sx + i * (cw + gap), py + 62, cw, ch + 12)) {
                ModNetwork.sendToServer(new C2STradePacket(C2STradePacket.REMOVE_OFFER, i));
                return true;
            }
        }

        int by = py + ph - 26;
        if (inRect(mx, my, px + 14, by, 140, 18)) { ModNetwork.sendToServer(new C2STradePacket(C2STradePacket.TOGGLE_READY, 0)); return true; }
        if (inRect(mx, my, px + pw - 96, by, 82, 18)) { ModNetwork.sendToServer(new C2STradePacket(C2STradePacket.CANCEL, 0)); return true; }
        return super.vaultClicked(mx, my, button);
    }

    @Override
    public void onClose() {
        if (picker!=null) { picker=null; return; }
        ModNetwork.sendToServer(new C2STradePacket(C2STradePacket.CANCEL, 0));
        super.onClose();
    }

    private boolean inRect(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
