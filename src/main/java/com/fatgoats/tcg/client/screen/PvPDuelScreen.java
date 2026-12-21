package com.fatgoats.tcg.client.screen;

import com.fatgoats.tcg.client.ClientCache;
import com.fatgoats.tcg.data.CardDefinition;
import com.fatgoats.tcg.data.CardHelper;
import com.fatgoats.tcg.data.ModCards;
import com.fatgoats.tcg.network.C2SPvPDuelPacket;
import com.fatgoats.tcg.network.ModNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Open-view Live Shrunk-Down Tabletop Duel HUD!
 * Intentionally skips the dark backdrop so the tiny duelist can see the entire 3D Duel Field,
 * hovering cards, opponent tiny player, giant spectators, AND overhead jumbotron holograms!
 * Drag anywhere on the open screen to look around at the giant outside world!
 */
public class PvPDuelScreen extends Screen {
    private boolean pickerOpen = false;
    private int pickerPage = 0;
    private final List<CardDefinition> pickerCards = new ArrayList<>();
    private boolean draggingLook = false;

    public PvPDuelScreen() {
        super(Component.literal("Live Table Duel"));
    }

    @Override
    protected void init() {
        rebuildPickerCards();
    }

    private void rebuildPickerCards() {
        pickerCards.clear();
        Set<String> seen = new LinkedHashSet<>();
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            Inventory inv = mc.player.getInventory();
            for (int i = 0; i < inv.getContainerSize(); i++) {
                ItemStack s = inv.getItem(i);
                if (CardHelper.isCard(s)) {
                    CardDefinition def = CardHelper.getDef(s);
                    if (def != null && seen.add(def.id())) pickerCards.add(def);
                }
            }
        }
        for (String id : ClientCache.DATA.getSquad()) {
            CardDefinition def = ModCards.get(id);
            if (def != null && seen.add(def.id())) pickerCards.add(def);
        }
        for (String id : ClientCache.DATA.getUnlocked()) {
            CardDefinition def = ModCards.get(id);
            if (def != null && seen.add(def.id())) pickerCards.add(def);
        }
        if (pickerCards.isEmpty()) pickerCards.addAll(ModCards.ALL);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partialTick) {
        CompoundTag t = ClientCache.PVP_STATE;
        boolean myTurn = t.getBoolean("MyTurn");
        String opp = t.getString("OppName");
        String myCardId = t.getString("MyCard");
        String oppCardId = t.getString("OppCard");
        CardDefinition mcDef = myCardId.isEmpty() ? null : ModCards.get(myCardId);
        CardDefinition ocDef = oppCardId.isEmpty() ? null : ModCards.get(oppCardId);
        int myLp = t.getInt("MyLp");
        int oppLp = t.getInt("OppLp");
        int mySlotHp = t.getInt("MySlotHp");
        int oppSlotHp = t.getInt("OppSlotHp");
        int myKo = t.getInt("MyKo");
        int oppKo = t.getInt("OppKo");
        int ult = t.getInt("MyUlt");
        String log = t.getString("Log");

        // === TOP COMPACT SCOREBOARD BAR (ZERO overlap across all window sizes!) ===
        int topW = Math.min(440, width - 16);
        int topX = (width - topW) / 2;
        int topY = 6;
        int barHalf = Math.min(118, (topW - 110) / 2);
        g.fill(topX - 1, topY - 1, topX + topW + 1, topY + 28, myTurn ? 0xFF7CE08A : 0xFFF5D07A);
        g.fill(topX, topY, topX + topW, topY + 27, 0xD80A0D16);

        g.drawString(font, "YOU " + myLp + " LP • " + myKo + " KO", topX + 8, topY + 4, 0xFF8CEEFF, true);
        VaultTheme.drawProgressBar(g, topX + 8, topY + 16, barHalf, 6, myLp / 4000f, 0x62D6F5);

        String centerBadge = myTurn ? "YOUR TURN!" : opp.toUpperCase() + "'S TURN";
        g.drawCenteredString(font, VaultTheme.truncate(font, centerBadge, 110), width / 2, topY + 5, myTurn ? VaultTheme.TEXT_GREEN : VaultTheme.GOLD_BRIGHT);

        String oppLabel = opp + " " + oppLp + " LP • " + oppKo + " KO";
        g.drawString(font, oppLabel, topX + topW - 8 - font.width(oppLabel), topY + 4, 0xFFFF9EA6, true);
        VaultTheme.drawProgressBar(g, topX + topW - 8 - barHalf, topY + 16, barHalf, 6, oppLp / 4000f, 0xFF6B6B);

        // Separate slim action log pill directly underneath the top bar (zero collisions!)
        if (!log.isEmpty()) {
            String tLog = VaultTheme.truncate(font, log, topW - 16);
            int lw = font.width(tLog) + 14;
            g.fill(width / 2 - lw / 2, topY + 29, width / 2 + lw / 2, topY + 41, 0xCC0A0D16);
            g.drawCenteredString(font, tLog, width / 2, topY + 31, VaultTheme.TEXT_WHITE);
        }

        // === OPTIONAL INLINE CARD PICKER DRAWER ===
        if (pickerOpen) {
            renderPickerDrawer(g, mx, my);
        } else {
            g.drawCenteredString(font, "Drag empty sky to look around at the giant spectators", width / 2, height - 70, 0xAAFFFFFF);
        }

        // === BOTTOM COMPACT ACTION BAR (FULL card names cleanly readable above buttons!) ===
        int barW = Math.min(460, width - 12);
        int barX = (width - barW) / 2;
        int barY = height - 34;

        // Clean full-name active cards status pill right ABOVE the action bar so ZERO truncation!
        String slotTxt = "YOU: " + (mcDef == null ? "EMPTY SLOT" : mcDef.name() + " (" + mySlotHp + " HP)");
        String oppSlotTxt = "OPP: " + (ocDef == null ? "EMPTY" : ocDef.name() + " (" + oppSlotHp + " HP)");
        int maxPillW = Math.max(barW, font.width(slotTxt) + 16);
        maxPillW = Math.max(maxPillW, font.width(oppSlotTxt) + 16);
        maxPillW = Math.min(width - 12, maxPillW);
        int pillX = (width - maxPillW) / 2;
        int pillY = barY - 24;
        if (!pickerOpen) {
            g.fill(pillX - 1, pillY - 1, pillX + maxPillW + 1, pillY + 21, 0xFF3A4466);
            g.fill(pillX, pillY, pillX + maxPillW, pillY + 20, 0xD80A0D16);
            g.drawCenteredString(font, slotTxt, width / 2, pillY + 2, mcDef == null ? VaultTheme.GOLD_BRIGHT : VaultTheme.TEXT_AQUA);
            g.drawCenteredString(font, oppSlotTxt, width / 2, pillY + 11, 0xFFFFB2B8);
        }

        g.fill(barX - 1, barY - 1, barX + barW + 1, barY + 29, 0xFF5D4822);
        g.fill(barX, barY, barX + barW, barY + 28, 0xDE0A0D16);

        int by = barY + 5;
        boolean canAct = myTurn && mcDef != null;
        int gap = 5;
        int bw = (barW - 14 - gap * 4) / 5;
        int bx = barX + 7;
        VaultTheme.drawStyledButton(g, font, bx, by, bw, 18, pickerOpen ? "HIDE DECK" : "PLACE CARD", pickerOpen || mcDef == null, inRect(mx, my, bx, by, bw, 18));
        VaultTheme.drawStyledButton(g, font, bx + (bw + gap), by, bw, 18, "STRIKE", canAct, canAct && inRect(mx, my, bx + (bw + gap), by, bw, 18));
        VaultTheme.drawStyledButton(g, font, bx + (bw + gap) * 2, by, bw, 18, "GUARD", canAct, canAct && inRect(mx, my, bx + (bw + gap) * 2, by, bw, 18));
        VaultTheme.drawStyledButton(g, font, bx + (bw + gap) * 3, by, bw, 18, ult >= 100 ? "ULTIMATE!" : "ULT " + ult + "%", canAct && ult >= 100, canAct && ult >= 100 && inRect(mx, my, bx + (bw + gap) * 3, by, bw, 18));
        VaultTheme.drawDangerButton(g, font, bx + (bw + gap) * 4, by, bw, 18, "Forfeit", true, inRect(mx, my, bx + (bw + gap) * 4, by, bw, 18));
    }

    private int[] drawerRect() {
        int dw = Math.min(430, width - 20);
        int dh = 114;
        int dx = (width - dw) / 2;
        int dy = height - 40 - dh;
        return new int[]{dx, dy, dw, dh};
    }

    private void renderPickerDrawer(GuiGraphics g, int mx, int my) {
        int[] r = drawerRect();
        int dx = r[0], dy = r[1], dw = r[2], dh = r[3];
        VaultTheme.drawPanel(g, dx, dy, dw, dh, 0x62D6F5);
        g.drawString(font, "SUMMON A CARD TO YOUR FIELD SLOT", dx + 10, dy + 7, VaultTheme.GOLD_BRIGHT, false);

        int tw = 46, th = 61, gap = 8;
        int cols = Math.max(4, (dw - 28 + gap) / (tw + gap));
        int pages = Math.max(1, (int) Math.ceil(pickerCards.size() / (double) cols));
        pickerPage = Mth.clamp(pickerPage, 0, pages - 1);

        int start = pickerPage * cols;
        int gx = dx + (dw - (cols * tw + (cols - 1) * gap)) / 2;
        int gy = dy + 22;
        for (int i = 0; i < cols; i++) {
            int idx = start + i;
            if (idx >= pickerCards.size()) break;
            CardDefinition def = pickerCards.get(idx);
            int cx = gx + i * (tw + gap);
            boolean hov = inRect(mx, my, cx, gy, tw, th);
            VaultTheme.drawCardThumb(g, font, def, cx, gy, tw, th, true, false, 0, 0, hov);
            g.drawCenteredString(font, VaultTheme.truncate(font, def.name(), tw + 6), cx + tw / 2, gy + th + 4, 0xFF000000 | def.rarity().rgb);
        }

        String pg = "Page " + (pickerPage + 1) + "/" + pages;
        g.drawCenteredString(font, pg, dx + dw / 2, dy + dh - 14, VaultTheme.TEXT_MUTED);
        VaultTheme.drawStyledButton(g, font, dx + 10, dy + dh - 17, 24, 13, "<", pickerPage > 0, inRect(mx, my, dx + 10, dy + dh - 17, 24, 13));
        VaultTheme.drawStyledButton(g, font, dx + dw - 34, dy + dh - 17, 24, 13, ">", pickerPage + 1 < pages, inRect(mx, my, dx + dw - 34, dy + dh - 17, 24, 13));
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button != 0) return super.mouseClicked(mx, my, button);

        if (pickerOpen) {
            int[] r = drawerRect();
            int dx = r[0], dy = r[1], dw = r[2], dh = r[3];
            int tw = 46, th = 61, gap = 8;
            int cols = Math.max(4, (dw - 28 + gap) / (tw + gap));
            int pages = Math.max(1, (int) Math.ceil(pickerCards.size() / (double) cols));
            if (inRect(mx, my, dx + 10, dy + dh - 17, 24, 13) && pickerPage > 0) { pickerPage--; playClick(); return true; }
            if (inRect(mx, my, dx + dw - 34, dy + dh - 17, 24, 13) && pickerPage + 1 < pages) { pickerPage++; playClick(); return true; }
            int start = pickerPage * cols;
            int gx = dx + (dw - (cols * tw + (cols - 1) * gap)) / 2;
            int gy = dy + 22;
            for (int i = 0; i < cols; i++) {
                int idx = start + i;
                if (idx >= pickerCards.size()) break;
                int cx = gx + i * (tw + gap);
                if (inRect(mx, my, cx, gy, tw, th)) {
                    playClick();
                    ModNetwork.sendToServer(new C2SPvPDuelPacket(C2SPvPDuelPacket.PLACE_CARD, pickerCards.get(idx).id()));
                    pickerOpen = false;
                    return true;
                }
            }
            if (inRect(mx, my, dx, dy, dw, dh)) return true;
        }

        int barW = Math.min(460, width - 12);
        int barX = (width - barW) / 2;
        int barY = height - 34;
        int by = barY + 5;
        int gap = 5;
        int bw = (barW - 14 - gap * 4) / 5;
        int bx = barX + 7;
        if (inRect(mx, my, bx, by, bw, 18)) { pickerOpen = !pickerOpen; if (pickerOpen) rebuildPickerCards(); playClick(); return true; }
        if (inRect(mx, my, bx + (bw + gap), by, bw, 18)) { ModNetwork.sendToServer(new C2SPvPDuelPacket(C2SPvPDuelPacket.ATTACK)); playClick(); return true; }
        if (inRect(mx, my, bx + (bw + gap) * 2, by, bw, 18)) { ModNetwork.sendToServer(new C2SPvPDuelPacket(C2SPvPDuelPacket.GUARD)); playClick(); return true; }
        if (inRect(mx, my, bx + (bw + gap) * 3, by, bw, 18)) { ModNetwork.sendToServer(new C2SPvPDuelPacket(C2SPvPDuelPacket.ULTIMATE)); playClick(); return true; }
        if (inRect(mx, my, bx + (bw + gap) * 4, by, bw, 18)) { ModNetwork.sendToServer(new C2SPvPDuelPacket(C2SPvPDuelPacket.FORFEIT)); playClick(); return true; }

        // Clicking open viewport lets the tiny duelist drag to look up at giant spectators!
        draggingLook = true;
        return true;
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (draggingLook && minecraft != null && minecraft.player != null) {
            minecraft.player.setYRot(minecraft.player.getYRot() + (float) dx * 0.45f);
            minecraft.player.setXRot(Mth.clamp(minecraft.player.getXRot() + (float) dy * 0.45f, -85f, 85f));
            return true;
        }
        return super.mouseDragged(mx, my, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        draggingLook = false;
        return super.mouseReleased(mx, my, button);
    }

    private void playClick() {
        if (minecraft != null) {
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0f));
        }
    }

    private boolean inRect(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false; // Prevent accidental Esc disconnect during a live duel (use Forfeit button to exit)
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
