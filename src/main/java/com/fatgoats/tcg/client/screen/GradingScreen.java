package com.fatgoats.tcg.client.screen;

import com.fatgoats.tcg.data.CardDefinition;
import com.fatgoats.tcg.data.CardHelper;
import com.fatgoats.tcg.data.ModCards;
import com.fatgoats.tcg.network.C2SGradeCardPacket;
import com.fatgoats.tcg.network.ModNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

public class GradingScreen extends VaultScreen {
    private final String resultCardId;
    private final int resultGrade;
    private final boolean resultFoil;
    private final int resultFinish;

    private int px, py, pw, ph;
    private final boolean golden;
    private InventoryPicker picker;

    public GradingScreen(String resultCardId, int resultGrade, boolean resultFoil, boolean golden) {
        this(resultCardId, resultGrade, resultFoil, golden, 0);
    }

    public GradingScreen(String resultCardId, int resultGrade, boolean resultFoil, boolean golden, int resultFinish) {
        super(Component.literal("PSA Grading Service"));
        this.resultCardId = resultCardId;
        this.resultGrade = resultGrade;
        this.resultFoil = resultFoil;
        this.golden = golden;
        this.resultFinish = resultFinish;
    }

    @Override
    protected void layout() {
        pw = Math.min(390, width - 24);
        ph = Math.min(220, height - 20);
        px = (width - pw) / 2;
        py = (height - ph) / 2;

        if (resultCardId == null) picker = new InventoryPicker(golden ? InventoryPicker.Mode.GOLD : InventoryPicker.Mode.GRADE);
    }

    @Override protected boolean vaultScrolled(double x,double y,double d) {
        if (picker!=null) picker.scroll(d);
        return true;
    }

    @Override
    protected void paint(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        if (picker!=null) { picker.paint(g,width,height,mouseX,mouseY); return; }
        VaultTheme.drawBackdrop(g, width, height);
        VaultTheme.drawPanel(g, px, py, pw, ph, 0xD9A441);

        VaultTheme.drawScreenHeader(g, font, px, py, pw, golden ? "GOLDEN SLAB GRADING" : "ACRYLIC SLAB GRADING",
                "Prestige, sleeves and foil stay with the card", 0xD9A441);

        if (resultCardId != null && resultGrade > 0) {
            CardDefinition def = ModCards.get(resultCardId);
            if (def != null) {
                int cw = 90, ch = 120;
                int cx = px + (pw - cw) / 2;
                int cy = py + 44;
                int gc = 0xff000000 | CardHelper.gradeColor(resultGrade);
                g.fill(cx - 4, cy - 16, cx + cw + 4, cy + ch + 4, gc);
                g.fill(cx - 2, cy - 14, cx + cw + 2, cy - 2, 0xFF10121B);
                g.drawCenteredString(font, CardHelper.gradeLabel(resultGrade), cx + cw / 2, cy - 12, gc);
                VaultTheme.drawCardThumb(g, font, def, cx, cy, cw, ch, true, resultFoil, 0, resultGrade, false,
                        false, false, CardHelper.CardFinish.fromId(resultFinish));
                g.drawCenteredString(font, def.name(), cx + cw / 2, cy + ch + 8, VaultTheme.TEXT_WHITE);
            }
            VaultTheme.drawStyledButton(g, font, px + pw / 2 - 50, py + ph - 26, 100, 18, "Grade Another", false, inRect(mouseX, mouseY, px + pw / 2 - 50, py + ph - 26, 100, 18));
            return;
        }

    }

    @Override
    protected boolean vaultClicked(double mx, double my, int button) {
        if (resultCardId != null && resultGrade > 0) {
            if (inRect(mx, my, px + pw / 2 - 50, py + ph - 26, 100, 18)) {
                Minecraft.getInstance().setScreen(new GradingScreen(null, 0, false, golden));
                return true;
            }
            return false;
        }
        if (button==0 && picker!=null && picker.closeOnClick(mx,my,(a,b) ->
                ModNetwork.sendToServer(new C2SGradeCardPacket(a,golden)))) onClose();
        return true;
    }

    private boolean inRect(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
