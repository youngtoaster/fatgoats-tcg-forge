package com.fatgoats.tcg.client.screen;

import com.fatgoats.tcg.client.ClientCache;
import com.fatgoats.tcg.client.render.CompanionRenderer;
import com.fatgoats.tcg.network.C2SCompanionPacket;
import net.minecraft.world.item.ItemStack;
import java.util.UUID;
import com.fatgoats.tcg.client.render.CardRenderUtil;
import com.fatgoats.tcg.data.CardDefinition;
import com.fatgoats.tcg.data.CardHelper;
import com.fatgoats.tcg.data.ModCards;
import com.fatgoats.tcg.network.C2SBinderActionPacket;
import com.fatgoats.tcg.network.ModNetwork;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

import java.util.List;

public class CardInspectorScreen extends VaultScreen {
    private final CardDefinition def;
    private final boolean initialFoil;
    private final int grade;
    private final boolean fromBinder;
    private final net.minecraft.client.gui.screens.Screen parent;
    private long salvageUntil;
    private final UUID receipt;
    private final boolean offhand;

    private ItemStack held() {
        var player=Minecraft.getInstance().player;
        return receipt==null || player==null ? ItemStack.EMPTY :
                offhand ? player.getOffhandItem() : player.getMainHandItem();
    }

    private boolean showBack = false;
    private float flipAngle = 0f; // animated 0 -> 180
    private float dragYaw = 0f;
    private float dragPitch = 0f;
    private boolean dragging = false;

    private int px, py, pw, ph;

    public CardInspectorScreen(String cardId, boolean foil, int grade, boolean fromBinder) {
        this(cardId,foil,grade,fromBinder,null,false);
    }

    public CardInspectorScreen(String cardId,boolean foil,int grade,boolean fromBinder,UUID receipt,boolean offhand) {
        super(Component.literal("Card Inspector"));
        this.receipt=receipt;
        this.offhand=offhand;
        var previous = Minecraft.getInstance().screen;
        this.parent = previous instanceof BinderScreen || previous instanceof MultiDisplayScreen ? previous : null;
        this.def = ModCards.get(cardId);
        this.initialFoil = foil;
        this.grade = grade;
        this.fromBinder = fromBinder;
    }

    @Override
    protected void layout() {
        pw = Math.min(460, width - 20);
        ph = Math.min(260, height - 16);
        px = (width - pw) / 2;
        py = (height - ph) / 2;
    }

    @Override
    protected void paint(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        VaultTheme.drawBackdrop(g, width, height);
        if (def == null) return;

        boolean unlocked = ClientCache.DATA.isUnlocked(def.id());
        boolean foil = initialFoil || (receipt==null && ClientCache.DATA.isFoil(def.id()));
        CardHelper.CardFinish finish = CardHelper.CardFinish.NONE;
        var heldFinish = held();
        if (CardHelper.getDef(heldFinish) == def) finish = CardHelper.getFinish(heldFinish);
        else if (fromBinder) finish = ClientCache.DATA.getFinish(def.id());
        int stored = ClientCache.DATA.getStoredCount(def.id());
        boolean inSquad = ClientCache.DATA.isInSquad(def.id());

        // Smooth 3D flip + spring-back tilt
        float targetFlip = showBack ? 180f : 0f;
        flipAngle = Mth.lerp(smooth(12), flipAngle, targetFlip);
        if (!dragging) {
            float idleYaw = (float) Math.sin(System.currentTimeMillis() * 0.0012) * 8f;
            float idlePitch = (float) Math.cos(System.currentTimeMillis() * 0.0009) * 4f;
            dragYaw = Mth.lerp(smooth(5), dragYaw, idleYaw);
            dragPitch = Mth.lerp(smooth(5), dragPitch, idlePitch);
        }

        VaultTheme.drawPanel(g, px, py, pw, ph, def.rarity().rgb);

        // Left: TRUE 3D Interactive Card Showcase!
        int cx = px + 88;
        int cy = py + 112;
        VaultTheme.drawSubPanel(g, px + 14, py + 16, 148, 196);

        CardRenderUtil.beginBrightGuiCard();
        PoseStack pose = g.pose();
        pose.pushPose();
        pose.translate(cx, cy, 180f);
        pose.scale(132f, -132f, 132f); // flip Y so +Y is up in 3D card space
        pose.mulPose(Axis.XP.rotationDegrees(dragPitch));
        pose.mulPose(Axis.YP.rotationDegrees(dragYaw + flipAngle));
        MultiBufferSource.BufferSource buf = g.bufferSource();
        float timeSec = com.fatgoats.tcg.client.screen.VaultTheme.seconds();
        var source=held();
        boolean valid=CardHelper.getDef(source)==def;
        boolean empty=valid && CompanionRenderer.vacant(source);
        CardRenderUtil.renderFace(pose,buf,def,!unlocked && fromBinder,foil,grade,grade>0?0:-1,
                CardRenderUtil.FULL_BRIGHT,OverlayTexture.NO_OVERLAY,timeSec,empty, finish);
        if(valid && grade==0 && CardHelper.getSleeve(source)>0)
            CardRenderUtil.renderSleeveOverlay(pose,buf,CardHelper.getSleeve(source),CardRenderUtil.FULL_BRIGHT);
        buf.endBatch();
        pose.popPose();
        CardRenderUtil.endBrightGuiCard();

        g.drawCenteredString(font, "Drag to tilt  /  Space to flip", cx, py + 201, VaultTheme.TEXT_MUTED);
        int flipY=py+(receipt==null?219:215);
        VaultTheme.drawStyledButton(g,font,px+14,flipY,148,16,showBack?"Show Front":"Flip Card",false,
                inRect(mouseX,mouseY,px+14,flipY,148,16));
        if(receipt!=null) {
            boolean busy=CompanionRenderer.busy();
            String label=!valid?"Hold this card":busy?"Rift in motion":empty?"Recall Card":"Summon Card";
            VaultTheme.drawStyledButton(g,font,px+14,py+236,148,18,label,valid && !busy,
                    valid && !busy && inRect(mouseX,mouseY,px+14,py+236,148,18));
        }

        // Right: Full 4-Stat RPG Profile, Badges, Lore & Actions
        int rx = px + 178;
        int rw = px + pw - rx - 16;
        int ry = py + 14;

        int titleRgb = finish == CardHelper.CardFinish.GOLD ? 0xFFD24A
                : finish == CardHelper.CardFinish.CHAOS ? 0xF04AD2
                : def.rarity().rgb;
        String titlePrefix = finish == CardHelper.CardFinish.GOLD ? "★ " : (finish == CardHelper.CardFinish.CHAOS ? "✧ " : (foil ? "✦ " : ""));
        g.drawString(font, titlePrefix + VaultTheme.truncate(font, def.name(), rw - 52), rx, ry, 0xFF000000 | titleRgb, false);
        ry += 12;
        VaultTheme.drawPill(g, font, rx, ry, def.rarity().shortLabel, def.rarity().rgb);
        int off = font.width(def.rarity().shortLabel) + 12;
        VaultTheme.drawPill(g, font, rx + off, ry, def.element().label.toUpperCase(), def.element().rgb);
        off += font.width(def.element().label.toUpperCase()) + 12;
        VaultTheme.drawPill(g, font, rx + off, ry, def.character(), 0xA2A8B8);
        ry += 16;

        // 4 Stat Bars in crisp 2x2 grid
        int hw = (rw - 10) / 2;
        drawMiniStat(g, rx, ry, hw, "HP", def.hp(), 3500f, 0x7CE08A);
        drawMiniStat(g, rx + hw + 10, ry, hw, "ATK", def.atk(), 3500f, 0xF06A6A);
        ry += 14;
        drawMiniStat(g, rx, ry, hw, "DEF", def.def(), 3500f, 0x62D6F5);
        drawMiniStat(g, rx + hw + 10, ry, hw, "SPD", def.spd(), 3500f, 0xF5D07A);
        ry += 16;

        if (!def.quote().isEmpty()) {
            g.drawString(font, "\"" + VaultTheme.truncate(font, def.quote(), rw) + "\"", rx, ry, VaultTheme.GOLD_BRIGHT, false);
            ry += 12;
        }

        // Lore box
        VaultTheme.drawSubPanel(g, rx - 2, ry - 2, rw + 4, 44);
        List<FormattedCharSequence> loreLines = font.split(Component.literal(def.lore()), rw - 4);
        for (int i = 0; i < Math.min(4, loreLines.size()); i++) {
            g.drawString(font, loreLines.get(i), rx + 1, ry + 1 + i * 10, VaultTheme.TEXT_WHITE, false);
        }
        ry += 49;

        // Ability
        List<FormattedCharSequence> abLines = font.split(Component.literal("Ability: " + def.ability()), rw);
        for (int i = 0; i < Math.min(2, abLines.size()); i++) {
            g.drawString(font, abLines.get(i), rx, ry + i * 10, VaultTheme.TEXT_AQUA, false);
        }
        ry += 22;

        // Quest / Vault status
        if (unlocked) {
            String st = "✔ UNLOCKED  •  Stored: " + stored + (foil ? "  •  ✦ FOIL" : "") + (grade > 0 ? "  •  " + CardHelper.gradeLabel(grade) : "");
            g.drawString(font, VaultTheme.truncate(font, st, rw), rx, ry, VaultTheme.TEXT_GREEN, false);
        } else {
            g.drawString(font, VaultTheme.truncate(font, "QUEST: " + def.questDesc(), rw), rx, ry, VaultTheme.GOLD_BRIGHT, false);
            g.drawString(font, VaultTheme.truncate(font, def.questHint(), rw), rx, ry + 10, VaultTheme.TEXT_MUTED, false);
        }

        // 2-row action bar
        int by1 = py + ph - 48;
        int by2 = py + ph - 26;
        int bw = (rw - 8) / 2;
        VaultTheme.drawStyledButton(g, font, rx, by1, bw, 17, "Withdraw", false, inRect(mouseX, mouseY, rx, by1, bw, 17));
        VaultTheme.drawStyledButton(g, font, rx + bw + 8, by1, bw, 17, "Deposit", false, inRect(mouseX, mouseY, rx + bw + 8, by1, bw, 17));

        int bw3 = (rw - 12) / 3;
        VaultTheme.drawStyledButton(g, font, rx, by2, bw3, 17, inSquad ? "♛ In Squad" : "+ Squad", inSquad, inRect(mouseX, mouseY, rx, by2, bw3, 17));
        VaultTheme.drawStyledButton(g, font, rx + bw3 + 6, by2, bw3, 17, net.minecraft.Util.getMillis()<salvageUntil ? "Confirm?" : "Salvage +" + def.rarity().salvageShards, false, inRect(mouseX, mouseY, rx + bw3 + 6, by2, bw3, 17));
        VaultTheme.drawStyledButton(g, font, rx + (bw3 + 6) * 2, by2, bw3, 17, foil ? "✦ Foil Held" : "Infuse Foil", foil, inRect(mouseX, mouseY, rx + (bw3 + 6) * 2, by2, bw3, 17));

        // Top-right back button
        VaultTheme.drawStyledButton(g, font, px + pw - 54, py + 8, 44, 14, parent!=null || fromBinder ? "← Back" : "Close", false, inRect(mouseX, mouseY, px + pw - 54, py + 8, 44, 14));
    }

    @Override public void onClose() {
        if (parent!=null) Minecraft.getInstance().setScreen(parent);
        else if (fromBinder) Minecraft.getInstance().setScreen(new BinderScreen());
        else super.onClose();
    }

    @Override public boolean keyPressed(int key, int scan, int modifiers) {
        if (key==org.lwjgl.glfw.GLFW.GLFW_KEY_SPACE) { showBack=!showBack; return true; }
        return super.keyPressed(key,scan,modifiers);
    }

    private void drawMiniStat(GuiGraphics g, int x, int y, int w, String label, int val, float max, int color) {
        g.drawString(font, label + " " + val, x, y, 0xFF000000 | color, false);
        VaultTheme.drawProgressBar(g, x + 52, y + 1, Math.max(20, w - 52), 6, val / max, color);
    }

    @Override
    protected boolean vaultClicked(double mx, double my, int button) {
        if (def == null) return false;
        if (inRect(mx, my, px + 14, py + 16, 148, 196)) {
            dragging = true;
            return true;
        }
        if(receipt!=null && inRect(mx,my,px+14,py+236,148,18)) {
            if(button==0 && !CompanionRenderer.busy() && CardHelper.getDef(held())==def) {
                ModNetwork.sendToServer(new C2SCompanionPacket(receipt));
                onClose();
            }
            return true;
        }
        if (inRect(mx, my, px + 14, py + (receipt==null?219:215), 148, 16)) {
            showBack = !showBack;
            return true;
        }
        int rx = px + 178;
        int rw = px + pw - rx - 16;
        int by1 = py + ph - 48;
        int by2 = py + ph - 26;
        int bw = (rw - 8) / 2;
        int bw3 = (rw - 12) / 3;

        if (inRect(mx, my, rx, by1, bw, 17)) { ModNetwork.sendToServer(new C2SBinderActionPacket(C2SBinderActionPacket.WITHDRAW_ONE, def.id(), 1)); return true; }
        if (inRect(mx, my, rx + bw + 8, by1, bw, 17)) { ModNetwork.sendToServer(new C2SBinderActionPacket(C2SBinderActionPacket.DEPOSIT_ONE, def.id(), 1)); return true; }
        if (inRect(mx, my, rx, by2, bw3, 17)) { ModNetwork.sendToServer(new C2SBinderActionPacket(C2SBinderActionPacket.TOGGLE_SQUAD, def.id(), 0)); return true; }
        if (inRect(mx, my, rx + bw3 + 6, by2, bw3, 17)) {
            long now=net.minecraft.Util.getMillis();
            if (now<salvageUntil) {
                salvageUntil=0;
                ModNetwork.sendToServer(new C2SBinderActionPacket(C2SBinderActionPacket.SALVAGE_ONE,def.id(),1));
            } else salvageUntil=now+3500;
            return true;
        }
        if (inRect(mx, my, rx + (bw3 + 6) * 2, by2, bw3, 17)) { ModNetwork.sendToServer(new C2SBinderActionPacket(C2SBinderActionPacket.INFUSE_FOIL, def.id(), 1)); return true; }

        if (inRect(mx, my, px + pw - 54, py + 8, 44, 14)) {
            onClose();
            return true;
        }
        return super.vaultClicked(mx, my, button);
    }

    @Override
    protected boolean vaultDragged(double mx, double my, int button, double dx, double dy) {
        if (dragging) {
            dragYaw = Mth.clamp(dragYaw + (float) dx * 0.9f, -55f, 55f);
            dragPitch = Mth.clamp(dragPitch + (float) dy * 0.9f, -35f, 35f);
            return true;
        }
        return super.vaultDragged(mx, my, button, dx, dy);
    }

    @Override
    protected boolean vaultReleased(double mx, double my, int button) {
        dragging = false;
        return super.vaultReleased(mx, my, button);
    }

    private boolean inRect(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
