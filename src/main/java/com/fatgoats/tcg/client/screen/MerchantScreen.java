package com.fatgoats.tcg.client.screen;

import com.fatgoats.tcg.network.C2SMerchantActionPacket;
import com.fatgoats.tcg.network.ModNetwork;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class MerchantScreen extends Screen {
    private int px, py, pw, ph;

    public MerchantScreen() {
        super(Component.literal("Wandering Card Merchant"));
    }

    @Override
    protected void init() {
        pw = 300;
        ph = 176;
        px = (width - pw) / 2;
        py = (height - ph) / 2;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        VaultTheme.drawBackdrop(g, width, height);
        VaultTheme.drawPanel(g, px, py, pw, ph, 0xD9A441);

        g.drawCenteredString(font, "✦ WANDERING CARD MERCHANT ✦", px + pw / 2, py + 12, VaultTheme.GOLD_BRIGHT);
        g.drawCenteredString(font, "Rare packs, graded slabs & card trades", px + pw / 2, py + 26, VaultTheme.TEXT_MUTED);

        String[] labels = {
                "Buy Booster Pack   —   8 Emeralds",
                "Sell Ungraded Card   —   +3 Emeralds",
                "Mystery Graded Slab (PSA 8-10)   —   24 Emeralds"
        };
        for (int i = 0; i < 3; i++) {
            int by = py + 50 + i * 32;
            VaultTheme.drawStyledButton(g, font, px + 22, by, pw - 44, 24, labels[i], i == 2,
                    inRect(mouseX, mouseY, px + 22, by, pw - 44, 24));
        }

        VaultTheme.drawStyledButton(g, font, px + pw / 2 - 40, py + ph - 26, 80, 17, "Close", false,
                inRect(mouseX, mouseY, px + pw / 2 - 40, py + ph - 26, 80, 17));
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        for (int i = 0; i < 3; i++) {
            int by = py + 50 + i * 32;
            if (inRect(mx, my, px + 22, by, pw - 44, 24)) {
                ModNetwork.sendToServer(new C2SMerchantActionPacket(i));
                return true;
            }
        }
        if (inRect(mx, my, px + pw / 2 - 40, py + ph - 26, 80, 17)) {
            onClose();
            return true;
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
