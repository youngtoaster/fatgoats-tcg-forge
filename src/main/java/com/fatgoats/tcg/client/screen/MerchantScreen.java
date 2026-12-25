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
        pw = 372;
        ph = 198;
        px = (width - pw) / 2;
        py = (height - ph) / 2;
    }

    @Override
    protected void paint(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        if (picker!=null) { picker.paint(g,width,height,mouseX,mouseY); return; }
        VaultTheme.drawBackdrop(g, width, height);
        VaultTheme.drawPanel(g, px, py, pw, ph, 0xD9A441);
        VaultTheme.drawScreenHeader(g, font, px, py, pw, "WANDERING CARD MERCHANT",
                "Emeralds for packs, raw cards and mystery slabs", 0xD9A441);

        String[] labels = {
                "Buy Booster Pack   —   8 Emeralds",
                "Sell a raw card   —   +3 Emeralds",
                "PSA 8-10 Mystery Slab   —   24 Emeralds"
        };
        for (int i = 0; i < 3; i++) {
            int by = py + 52 + i * 34;
            VaultTheme.drawStyledButton(g, font, px + 22, by, pw - 44, 26, labels[i], i == 2,
                    inRect(mouseX, mouseY, px + 22, by, pw - 44, 26));
            g.renderItem(new net.minecraft.world.item.ItemStack(switch(i) {
                case 0 -> com.fatgoats.tcg.registry.ModItems.BOOSTER_PACK.get();
                case 1 -> net.minecraft.world.item.Items.EMERALD;
                default -> com.fatgoats.tcg.registry.ModItems.CARD_SLAB.get();
            }),px+29,by+5);
        }

        VaultTheme.drawFooterHint(g, font, px, py + ph - 42, pw, "Photos, slabs and sleeves cannot be sold.");
        VaultTheme.drawStyledButton(g, font, px + pw / 2 - 40, py + ph - 28, 80, 18, "Close", false,
                inRect(mouseX, mouseY, px + pw / 2 - 40, py + ph - 28, 80, 18));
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
            int by = py + 52 + i * 34;
            if (inRect(mx, my, px + 22, by, pw - 44, 26)) {
                if (i==1) picker=new InventoryPicker(InventoryPicker.Mode.MERCHANT);
                else ModNetwork.sendToServer(new C2SMerchantActionPacket(i,entityId,-1));
                return true;
            }
        }
        if (inRect(mx, my, px + pw / 2 - 40, py + ph - 28, 80, 18)) {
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
