package com.fatgoats.tcg.client.screen;

import com.fatgoats.tcg.network.C2SMerchantActionPacket;
import com.fatgoats.tcg.network.ModNetwork;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

public class MerchantScreen extends VaultScreen {
    private InventoryPicker picker;
    private int px, py, pw, ph;

    private final int entityId;

    public MerchantScreen(int entityId) {
        super(Component.literal("Wandering Card Merchant"));
        this.entityId=entityId;
    }

    @Override
    protected void layout() {
        pw = 348;
        ph = 176;
        px = (width - pw) / 2;
        py = (height - ph) / 2;
    }

    @Override
    protected void paint(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        if (picker!=null) { picker.paint(g,width,height,mouseX,mouseY); return; }
        VaultTheme.drawBackdrop(g, width, height);
        VaultTheme.drawPanel(g, px, py, pw, ph, 0xD9A441);

        g.drawCenteredString(font, "✦ WANDERING CARD MERCHANT ✦", px + pw / 2, py + 12, VaultTheme.GOLD_BRIGHT);
        g.drawCenteredString(font, "Choose a card to sell or pay with emeralds", px + pw / 2, py + 26, VaultTheme.TEXT_MUTED);

        String[] labels = {
                "Buy Booster Pack   —   8 Emeralds",
                "Sell Ungraded Card   —   +3 Emeralds",
                "PSA 8-10 Mystery Slab   —   24 Emeralds"
        };
        for (int i = 0; i < 3; i++) {
            int by = py + 50 + i * 32;
            VaultTheme.drawStyledButton(g, font, px + 22, by, pw - 44, 24, labels[i], i == 2,
                    inRect(mouseX, mouseY, px + 22, by, pw - 44, 24));
            g.renderItem(new net.minecraft.world.item.ItemStack(switch(i) {
                case 0 -> com.fatgoats.tcg.registry.ModItems.BOOSTER_PACK.get();
                case 1 -> net.minecraft.world.item.Items.EMERALD;
                default -> com.fatgoats.tcg.registry.ModItems.GOLDEN_SLAB.get();
            }),px+29,by+4);
        }

        VaultTheme.drawStyledButton(g, font, px + pw / 2 - 40, py + ph - 26, 80, 17, "Close", false,
                inRect(mouseX, mouseY, px + pw / 2 - 40, py + ph - 26, 80, 17));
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
            if (picker.closeOnClick(mx,my,(a,b)->ModNetwork.sendToServer(new C2SMerchantActionPacket(1,entityId,a)))) picker=null;
            return true;
        }
        for (int i = 0; i < 3; i++) {
            int by = py + 50 + i * 32;
            if (inRect(mx, my, px + 22, by, pw - 44, 24)) {
                if (i==1) picker=new InventoryPicker(InventoryPicker.Mode.MERCHANT);
                else ModNetwork.sendToServer(new C2SMerchantActionPacket(i,entityId,-1));
                return true;
            }
        }
        if (inRect(mx, my, px + pw / 2 - 40, py + ph - 26, 80, 17)) {
            onClose();
            return true;
        }
        return super.vaultClicked(mx, my, button);
    }

    @Override public void onClose() {
        if (picker!=null) picker=null;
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
