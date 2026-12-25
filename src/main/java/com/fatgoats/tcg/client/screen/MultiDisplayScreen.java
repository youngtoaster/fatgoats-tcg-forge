package com.fatgoats.tcg.client.screen;

import com.fatgoats.tcg.block.CardDisplayBlock;
import com.fatgoats.tcg.block.CardDisplayBlockEntity;
import com.fatgoats.tcg.data.CardDefinition;
import com.fatgoats.tcg.data.CardHelper;
import com.fatgoats.tcg.network.C2SDisplayActionPacket;
import com.fatgoats.tcg.network.ModNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class MultiDisplayScreen extends VaultScreen {
    private static final String[] SLOT_NAMES = {"Top Left", "Top Right", "Bottom Left", "Bottom Right"};
    private final BlockPos pos;
    private InventoryPicker picker;
    private int destination;
    private int px, py, pw, ph;

    public MultiDisplayScreen(BlockPos pos) {
        super(Component.literal("Display Control"));
        this.pos = pos;
    }

    @Override
    protected void layout() {
        CardDisplayBlockEntity be = getBE();
        boolean single = be != null && be.getSlotCount() == 1;
        pw = Math.min(single ? 336 : 392, width - 16);
        ph = Math.min(single ? 206 : 254, height - 14);
        px = (width - pw) / 2;
        py = (height - ph) / 2;
    }

    private CardDisplayBlockEntity getBE() {
        if (Minecraft.getInstance().level == null) return null;
        BlockEntity be = Minecraft.getInstance().level.getBlockEntity(pos);
        return be instanceof CardDisplayBlockEntity d ? d : null;
    }

    @Override
    protected void paint(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        if (picker!=null) { picker.paint(g,width,height,mouseX,mouseY); return; }
        VaultTheme.drawBackdrop(g, width, height);
        CardDisplayBlockEntity be = getBE();
        if (be == null) return;
        int auraCol = be.getAuraColor() > 0 ? CardDisplayBlockEntity.auraRgb(be.getAuraColor(), VaultTheme.seconds()) : 0xD9A441;
        VaultTheme.drawPanel(g, px, py, pw, ph, auraCol);

        BlockState state = be.getBlockState();
        boolean lit = state.hasProperty(CardDisplayBlock.LIT) && state.getValue(CardDisplayBlock.LIT);
        boolean single = be.getSlotCount() == 1;

        g.drawCenteredString(font, single ? "DISPLAY STUDIO CONTROLS" : "4-SLOT SHOWCASE STUDIO", px + pw / 2, py + 9, VaultTheme.GOLD_BRIGHT);

        if (single) {
            ItemStack card = be.getCard(0);
            CardDefinition def = CardHelper.isCard(card) ? CardHelper.getDef(card) : null;
            int sx = px + 20, sy = py + 30, sw = 76, sh = 101;
            if (def != null) {
                VaultTheme.drawCardThumb(g, font, def, sx, sy, sw, sh, true, CardHelper.isFoil(card), 0, CardHelper.getGrade(card), inRect(mouseX, mouseY, sx, sy, sw, sh),
                        false, false, CardHelper.getFinish(card));
            } else {
                VaultTheme.drawSubPanel(g, sx, sy, sw, sh);
                g.drawCenteredString(font, "EMPTY", sx + sw / 2, sy + sh / 2 - 4, VaultTheme.TEXT_MUTED);
            }
            int bx = px + 112, bw = pw - 128;
            int bw2 = (bw - 6) / 2;
            VaultTheme.drawStyledButton(g, font, bx, py + 30, bw, 18, def != null ? "Take Card" : "Choose a card", false, inRect(mouseX, mouseY, bx, py + 30, bw, 18));
            if (def != null) {
                VaultTheme.drawStyledButton(g, font, bx, py + 53, bw2, 18, "Flip Card", false, inRect(mouseX, mouseY, bx, py + 53, bw2, 18));
                VaultTheme.drawStyledButton(g, font, bx + bw2 + 6, py + 53, bw2, 18, "Inspect 3D", true, inRect(mouseX, mouseY, bx + bw2 + 6, py + 53, bw2, 18));
            }
            VaultTheme.drawStyledButton(g, font, bx, py + 76, bw2, 18, lit ? "Light: ON" : "Light: OFF", lit, inRect(mouseX, mouseY, bx, py + 76, bw2, 18));
            VaultTheme.drawStyledButton(g, font, bx + bw2 + 6, py + 76, bw2, 18, "Spin: " + CardDisplayBlockEntity.spinModeName(be.getSpinMode()), be.getSpinMode() > 0, inRect(mouseX, mouseY, bx + bw2 + 6, py + 76, bw2, 18));

            VaultTheme.drawStyledButton(g, font, bx, py + 99, bw2, 18, be.isBobbing() ? "Float: ON" : "Float: OFF", be.isBobbing(), inRect(mouseX, mouseY, bx, py + 99, bw2, 18));
            VaultTheme.drawStyledButton(g, font, bx + bw2 + 6, py + 99, bw2, 18, "Aura: " + CardDisplayBlockEntity.auraName(be.getAuraColor()), be.getAuraColor() > 0, inRect(mouseX, mouseY, bx + bw2 + 6, py + 99, bw2, 18));

            VaultTheme.drawStyledButton(g, font, bx, py + 122, bw, 18, be.isShowLabel() ? "Floating Nameplate: ON" : "Floating Nameplate: OFF", be.isShowLabel(), inRect(mouseX, mouseY, bx, py + 122, bw, 18));
            VaultTheme.drawStyledButton(g, font, px + pw / 2 - 42, py + ph - 26, 84, 17, "Close", false, inRect(mouseX, mouseY, px + pw / 2 - 42, py + ph - 26, 84, 17));
            return;
        }

        int sw = 52, sh = 69;
        int col2X = px + pw / 2 + 12;
        int[][] coords = {
                {px + 22, py + 26}, {col2X, py + 26},
                {px + 22, py + 106}, {col2X, py + 106}
        };
        for (int i = 0; i < 4; i++) {
            int sx = coords[i][0], sy = coords[i][1];
            ItemStack card = be.getCard(i);
            CardDefinition def = CardHelper.isCard(card) ? CardHelper.getDef(card) : null;
            if (def != null) {
                VaultTheme.drawCardThumb(g, font, def, sx, sy, sw, sh, true, CardHelper.isFoil(card), 0, CardHelper.getGrade(card), inRect(mouseX, mouseY, sx, sy, sw, sh),
                        false, false, CardHelper.getFinish(card));
            } else {
                VaultTheme.drawSubPanel(g, sx, sy, sw, sh);
                g.drawCenteredString(font, "+", sx + sw / 2, sy + sh / 2 - 4, VaultTheme.TEXT_MUTED);
            }
            g.drawString(font, SLOT_NAMES[i], sx + sw + 7, sy + 2, VaultTheme.TEXT_WHITE, false);
            VaultTheme.drawStyledButton(g, font, sx + sw + 7, sy + 15, 76, 15, def != null ? "Take" : "Insert", false, inRect(mouseX, mouseY, sx + sw + 7, sy + 15, 76, 15));
            if (def != null) {
                VaultTheme.drawStyledButton(g, font, sx + sw + 7, sy + 33, 76, 15, "Flip", false, inRect(mouseX, mouseY, sx + sw + 7, sy + 33, 76, 15));
                VaultTheme.drawStyledButton(g, font, sx + sw + 7, sy + 51, 76, 15, "Inspect 3D", false, inRect(mouseX, mouseY, sx + sw + 7, sy + 51, 76, 15));
            }
        }

        // Upgraded Display Style Control Strip!
        int syCtrl = py + ph - 50;
        int cw = (pw - 44) / 4;
        VaultTheme.drawStyledButton(g, font, px + 16, syCtrl, cw, 16, "Spin: " + CardDisplayBlockEntity.spinModeName(be.getSpinMode()), be.getSpinMode() > 0, inRect(mouseX, mouseY, px + 16, syCtrl, cw, 16));
        VaultTheme.drawStyledButton(g, font, px + 20 + cw, syCtrl, cw, 16, be.isBobbing() ? "Float: ON" : "Float: OFF", be.isBobbing(), inRect(mouseX, mouseY, px + 20 + cw, syCtrl, cw, 16));
        VaultTheme.drawStyledButton(g, font, px + 24 + cw * 2, syCtrl, cw, 16, "Aura: " + CardDisplayBlockEntity.auraName(be.getAuraColor()), be.getAuraColor() > 0, inRect(mouseX, mouseY, px + 24 + cw * 2, syCtrl, cw, 16));
        VaultTheme.drawStyledButton(g, font, px + 28 + cw * 3, syCtrl, cw, 16, be.isShowLabel() ? "Label: ON" : "Label: OFF", be.isShowLabel(), inRect(mouseX, mouseY, px + 28 + cw * 3, syCtrl, cw, 16));

        int by = py + ph - 26;
        VaultTheme.drawStyledButton(g, font, px + 16, by, 80, 17, "Quick Fill", false, inRect(mouseX, mouseY, px + 16, by, 80, 17));
        VaultTheme.drawStyledButton(g, font, px + 102, by, 80, 17, "Take All", false, inRect(mouseX, mouseY, px + 102, by, 80, 17));
        VaultTheme.drawStyledButton(g, font, px + 188, by, 90, 17, lit ? "Light: ON" : "Light: OFF", lit, inRect(mouseX, mouseY, px + 188, by, 90, 17));
        VaultTheme.drawStyledButton(g, font, px + pw - 76, by, 60, 17, "Close", false, inRect(mouseX, mouseY, px + pw - 76, by, 60, 17));
    }

    @Override
    protected boolean vaultClicked(double mx, double my, int button) {
        if (button!=0) return false;
        if (picker!=null) {
            if (picker.closeOnClick(mx,my,(a,b)->ModNetwork.sendToServer(
                    new C2SDisplayActionPacket(pos,C2SDisplayActionPacket.TOGGLE_SLOT,destination,a)))) picker=null;
            return true;
        }
        CardDisplayBlockEntity be = getBE();
        if (be == null) return false;
        boolean single = be.getSlotCount() == 1;

        if (single) {
            ItemStack card = be.getCard(0);
            CardDefinition def = CardHelper.isCard(card) ? CardHelper.getDef(card) : null;
            int bx = px + 112, bw = pw - 128;
            int bw2 = (bw - 6) / 2;
            if (inRect(mx, my, bx, py + 30, bw, 18)) { send(C2SDisplayActionPacket.TOGGLE_SLOT, 0); return true; }
            if (def != null && inRect(mx, my, bx, py + 53, bw2, 18)) { send(C2SDisplayActionPacket.FLIP_SLOT, 0); return true; }
            if (def != null && inRect(mx, my, bx + bw2 + 6, py + 53, bw2, 18)) {
                Minecraft.getInstance().setScreen(new CardInspectorScreen(def.id(), CardHelper.isFoil(card), CardHelper.getGrade(card), false));
                return true;
            }
            if (inRect(mx, my, bx, py + 76, bw2, 18)) { send(C2SDisplayActionPacket.TOGGLE_LIGHT, 0); return true; }
            if (inRect(mx, my, bx + bw2 + 6, py + 76, bw2, 18)) { send(C2SDisplayActionPacket.CYCLE_SPIN, 0); return true; }
            if (inRect(mx, my, bx, py + 99, bw2, 18)) { send(C2SDisplayActionPacket.TOGGLE_BOB, 0); return true; }
            if (inRect(mx, my, bx + bw2 + 6, py + 99, bw2, 18)) { send(C2SDisplayActionPacket.CYCLE_AURA, 0); return true; }
            if (inRect(mx, my, bx, py + 122, bw, 18)) { send(C2SDisplayActionPacket.TOGGLE_LABEL, 0); return true; }
            if (inRect(mx, my, px + pw / 2 - 42, py + ph - 26, 84, 17)) { onClose(); return true; }
            return false;
        }

        int sw = 52, sh = 69;
        int col2X = px + pw / 2 + 12;
        int[][] coords = {
                {px + 22, py + 26}, {col2X, py + 26},
                {px + 22, py + 106}, {col2X, py + 106}
        };
        for (int i = 0; i < 4; i++) {
            int sx = coords[i][0], sy = coords[i][1];
            ItemStack card = be.getCard(i);
            CardDefinition def = CardHelper.isCard(card) ? CardHelper.getDef(card) : null;
            if (inRect(mx, my, sx, sy, sw, sh) || inRect(mx, my, sx + sw + 7, sy + 15, 76, 15)) { send(C2SDisplayActionPacket.TOGGLE_SLOT, i); return true; }
            if (def != null && inRect(mx, my, sx + sw + 7, sy + 33, 76, 15)) { send(C2SDisplayActionPacket.FLIP_SLOT, i); return true; }
            if (def != null && inRect(mx, my, sx + sw + 7, sy + 51, 76, 15)) {
                Minecraft.getInstance().setScreen(new CardInspectorScreen(def.id(), CardHelper.isFoil(card), CardHelper.getGrade(card), false));
                return true;
            }
        }
        int syCtrl = py + ph - 50;
        int cw = (pw - 44) / 4;
        if (inRect(mx, my, px + 16, syCtrl, cw, 16)) { send(C2SDisplayActionPacket.CYCLE_SPIN, 0); return true; }
        if (inRect(mx, my, px + 20 + cw, syCtrl, cw, 16)) { send(C2SDisplayActionPacket.TOGGLE_BOB, 0); return true; }
        if (inRect(mx, my, px + 24 + cw * 2, syCtrl, cw, 16)) { send(C2SDisplayActionPacket.CYCLE_AURA, 0); return true; }
        if (inRect(mx, my, px + 28 + cw * 3, syCtrl, cw, 16)) { send(C2SDisplayActionPacket.TOGGLE_LABEL, 0); return true; }

        int by = py + ph - 26;
        if (inRect(mx, my, px + 16, by, 80, 17)) { send(C2SDisplayActionPacket.QUICK_FILL, 0); return true; }
        if (inRect(mx, my, px + 102, by, 80, 17)) { send(C2SDisplayActionPacket.RETRIEVE_ALL, 0); return true; }
        if (inRect(mx, my, px + 188, by, 90, 17)) { send(C2SDisplayActionPacket.TOGGLE_LIGHT, 0); return true; }
        if (inRect(mx, my, px + pw - 76, by, 60, 17)) { onClose(); return true; }
        return super.vaultClicked(mx, my, button);
    }

    @Override public void onClose() {
        if (picker!=null) picker=null;
        else super.onClose();
    }

    @Override protected boolean vaultScrolled(double x,double y,double delta) {
        if (picker!=null) picker.scroll(delta);
        return true;
    }

    private void send(int action, int slot) {
        var be=getBE();
        if (be==null) return;
        if (action==C2SDisplayActionPacket.TOGGLE_SLOT && be.getCard(slot).isEmpty()) {
            destination=slot;
            picker=new InventoryPicker(InventoryPicker.Mode.DISPLAY);
            return;
        }
        ModNetwork.sendToServer(new C2SDisplayActionPacket(pos, action, slot, -1));
    }

    private boolean inRect(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
