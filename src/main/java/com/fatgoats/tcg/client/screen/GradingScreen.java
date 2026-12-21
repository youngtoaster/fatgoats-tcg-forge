package com.fatgoats.tcg.client.screen;

import com.fatgoats.tcg.data.CardDefinition;
import com.fatgoats.tcg.data.CardHelper;
import com.fatgoats.tcg.data.ModCards;
import com.fatgoats.tcg.network.C2SGradeCardPacket;
import com.fatgoats.tcg.network.ModNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

public class GradingScreen extends Screen {
    private final String resultCardId;
    private final int resultGrade;
    private final boolean resultFoil;

    private int px, py, pw, ph;
    private final List<Integer> eligibleSlots = new ArrayList<>();

    public GradingScreen(String resultCardId, int resultGrade, boolean resultFoil) {
        super(Component.literal("PSA Grading Service"));
        this.resultCardId = resultCardId;
        this.resultGrade = resultGrade;
        this.resultFoil = resultFoil;
    }

    @Override
    protected void init() {
        pw = Math.min(390, width - 24);
        ph = Math.min(220, height - 20);
        px = (width - pw) / 2;
        py = (height - ph) / 2;

        eligibleSlots.clear();
        Inventory inv = Minecraft.getInstance().player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (CardHelper.isCard(s) && CardHelper.getGrade(s) == 0) {
                eligibleSlots.add(i);
            }
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        VaultTheme.drawBackdrop(g, width, height);
        VaultTheme.drawPanel(g, px, py, pw, ph, 0xD9A441);

        g.drawCenteredString(font, "◆ ACRYLIC SLAB GRADING BENCH ◆", px + pw / 2, py + 12, VaultTheme.GOLD_BRIGHT);

        if (resultCardId != null && resultGrade > 0) {
            CardDefinition def = ModCards.get(resultCardId);
            if (def != null) {
                int cw = 90, ch = 120;
                int cx = px + (pw - cw) / 2;
                int cy = py + 44;
                int gc = CardHelper.gradeColor(resultGrade);
                g.fill(cx - 4, cy - 16, cx + cw + 4, cy + ch + 4, gc);
                g.fill(cx - 2, cy - 14, cx + cw + 2, cy - 2, 0xFF10121B);
                g.drawCenteredString(font, CardHelper.gradeLabel(resultGrade), cx + cw / 2, cy - 12, gc);
                VaultTheme.drawCardThumb(g, font, def, cx, cy, cw, ch, true, resultFoil, 0, resultGrade, false);
                g.drawCenteredString(font, def.name(), cx + cw / 2, cy + ch + 8, VaultTheme.TEXT_WHITE);
            }
            VaultTheme.drawStyledButton(g, font, px + pw / 2 - 50, py + ph - 26, 100, 18, "Grade Another", false, inRect(mouseX, mouseY, px + pw / 2 - 50, py + ph - 26, 100, 18));
            return;
        }

        g.drawCenteredString(font, "Select an ungraded card from your inventory (uses 1 Slab):", px + pw / 2, py + 28, VaultTheme.TEXT_MUTED);
        Inventory inv = Minecraft.getInstance().player.getInventory();
        if (eligibleSlots.isEmpty()) {
            g.drawCenteredString(font, "No ungraded cards found in your inventory!", px + pw / 2, py + ph / 2 - 4, VaultTheme.TEXT_RED);
        } else {
            int cols = 5, tw = 56, th = 75, gap = 10;
            int sx = px + (pw - (cols * tw + (cols - 1) * gap)) / 2;
            int sy = py + 46;
            for (int i = 0; i < Math.min(10, eligibleSlots.size()); i++) {
                int slot = eligibleSlots.get(i);
                ItemStack s = inv.getItem(slot);
                CardDefinition def = CardHelper.getDef(s);
                if (def == null) continue;
                int x = sx + (i % cols) * (tw + gap);
                int y = sy + (i / cols) * (th + gap + 6);
                boolean hov = inRect(mouseX, mouseY, x, y, tw, th);
                VaultTheme.drawCardThumb(g, font, def, x, y, tw, th, true, CardHelper.isFoil(s), 0, 0, hov);
                if (hov) {
                    g.renderTooltip(font, Component.literal("Grade " + def.name()), mouseX, mouseY);
                }
            }
        }
        VaultTheme.drawStyledButton(g, font, px + pw - 66, py + ph - 24, 52, 16, "Close", false, inRect(mouseX, mouseY, px + pw - 66, py + ph - 24, 52, 16));
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (resultCardId != null && resultGrade > 0) {
            if (inRect(mx, my, px + pw / 2 - 50, py + ph - 26, 100, 18)) {
                Minecraft.getInstance().setScreen(new GradingScreen(null, 0, false));
                return true;
            }
            return false;
        }
        if (inRect(mx, my, px + pw - 66, py + ph - 24, 52, 16)) {
            onClose();
            return true;
        }
        int cols = 5, tw = 56, th = 75, gap = 10;
        int sx = px + (pw - (cols * tw + (cols - 1) * gap)) / 2;
        int sy = py + 46;
        for (int i = 0; i < Math.min(10, eligibleSlots.size()); i++) {
            int x = sx + (i % cols) * (tw + gap);
            int y = sy + (i / cols) * (th + gap + 6);
            if (inRect(mx, my, x, y, tw, th)) {
                ModNetwork.sendToServer(new C2SGradeCardPacket(eligibleSlots.get(i)));
                onClose(); // Close immediately so you watch your card fly up into the sky!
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
