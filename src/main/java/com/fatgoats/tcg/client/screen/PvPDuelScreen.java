package com.fatgoats.tcg.client.screen;

import com.fatgoats.tcg.client.ClientCache;
import com.fatgoats.tcg.data.CardDefinition;
import com.fatgoats.tcg.data.DuelRoster;
import com.fatgoats.tcg.data.ModCards;
import com.fatgoats.tcg.network.C2SPvPDuelPacket;
import com.fatgoats.tcg.network.ModNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.List;

/**
 * Open-view Live Shrunk-Down Tabletop Duel HUD!
 * Intentionally skips the dark backdrop so the tiny duelist can see the entire 3D Duel Field,
 * hovering cards, opponent tiny player, giant spectators, AND overhead jumbotron holograms!
 * Drag anywhere on the open screen to look around at the giant outside world!
 */
public class PvPDuelScreen extends VaultScreen {
    private long forfeitUntil;
    private float shownLife, shownEnemy;
    private boolean pickerOpen = false;
    private int pickerPage = 0;
    private final List<CardDefinition> pickerCards = new ArrayList<>();
    private boolean draggingLook = false;

    public PvPDuelScreen() {
        super(Component.literal("Live Table Duel"));
    }

    @Override
    protected void layout() {
        shownLife = ClientCache.PVP_STATE.getInt("MyLp");
        shownEnemy = ClientCache.PVP_STATE.getInt("OppLp");
        rebuildPickerCards();
    }

    private void rebuildPickerCards() {
        pickerCards.clear();
        pickerCards.addAll(DuelRoster.available(Minecraft.getInstance().player, ClientCache.DATA));
        pickerPage = 0;
    }

    @Override
    protected void paint(GuiGraphics g, int mx, int my, float partialTick) {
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
        boolean myDefMode = t.getBoolean("MyDefMode");
        int hype = t.getInt("Hype");
        shownLife += (myLp-shownLife)*smooth(8);
        shownEnemy += (oppLp-shownEnemy)*smooth(8);
        String log = t.getString("Log");

        // === TOP COMPACT SCOREBOARD BAR (ZERO overlap across all window sizes!) ===
        int topW = Math.min(440, width - 16);
        int topX = (width - topW) / 2;
        int topY = 6;
        int barHalf = Math.min(118, (topW - 110) / 2);
        g.fill(topX - 1, topY - 1, topX + topW + 1, topY + 28, myTurn ? 0xFF7CE08A : 0xFFF5D07A);
        g.fill(topX, topY, topX + topW, topY + 27, 0xD80A0D16);

        g.drawString(font, "YOU " + myLp + " LP • " + myKo + " KO", topX + 8, topY + 4, 0xFF8CEEFF, true);
        VaultTheme.drawProgressBar(g, topX + 8, topY + 16, barHalf, 6, shownLife / 4000f, 0x62D6F5);

        String centerBadge = myTurn ? "YOUR TURN!" : opp.toUpperCase() + "'S TURN";
        g.drawCenteredString(font, VaultTheme.truncate(font, centerBadge, 110), width / 2, topY + 5, myTurn ? VaultTheme.TEXT_GREEN : VaultTheme.GOLD_BRIGHT);

        String oppLabel = VaultTheme.truncate(font,opp,78) + " " + oppLp + " LP • " + oppKo + " KO";
        g.drawString(font, oppLabel, topX + topW - 8 - font.width(oppLabel), topY + 4, 0xFFFF9EA6, true);
        VaultTheme.drawProgressBar(g, topX + topW - 8 - barHalf, topY + 16, barHalf, 6, shownEnemy / 4000f, 0xFF6B6B);

        // Separate slim action log + HYPE + MUSIC pill directly underneath top bar!
        String hypeMusic = "HYPE " + hype + "%";
        if (!log.isEmpty()) {
            String tLog = VaultTheme.truncate(font, hypeMusic + "  •  " + log, topW - 76);
            int lw = font.width(tLog) + 14;
            g.fill(width / 2 - lw / 2, topY + 29, width / 2 + lw / 2, topY + 41, 0xCC0A0D16);
            g.drawCenteredString(font, tLog, width / 2, topY + 31, hype >= 100 ? VaultTheme.FOIL_PINK : VaultTheme.TEXT_WHITE);
        }
        // One-click Music Mute toggle in top-right corner!
        int mxBtn = Math.min(width - 62, topX + topW - 58);
        boolean musicOn = com.fatgoats.tcg.client.DuelArenaAudio.musicEnabled;
        VaultTheme.drawStyledButton(g, font, mxBtn, topY + 30, 56, 13, musicOn ? "♪ ON" : "♪ OFF", musicOn, inRect(mx, my, mxBtn, topY + 30, 56, 13));

        // === OPTIONAL INLINE CARD PICKER DRAWER ===
        if (mcDef!=null) pickerOpen=false;
        if (pickerOpen) {
            renderPickerDrawer(g, mx, my);
        } else {
            String hint = mcDef==null ? "Choose a card to summon" : "Drag to look around";
            if (mcDef!=null && ocDef!=null) {
                float effect=mcDef.element().matchupAgainst(ocDef.element());
                hint=mcDef.element().label+" vs "+ocDef.element().label+"  /  "+Math.round(effect*100)+"% attack";
            }
            g.drawCenteredString(font,hint,width/2,height-73,VaultTheme.GOLD_BRIGHT);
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
        int gap = 4;
        int bw = (barW - 14 - gap * 5) / 6;
        int bx = barX + 7;
        VaultTheme.drawStyledButton(g, font, bx, by, bw, 18, mcDef != null ? "IN PLAY" : (pickerOpen ? "HIDE" : "SUMMON"), pickerOpen || mcDef == null, inRect(mx, my, bx, by, bw, 18));
        VaultTheme.drawStyledButton(g, font, bx + (bw + gap), by, bw, 18, "STRIKE", canAct, canAct && inRect(mx, my, bx + (bw + gap), by, bw, 18));
        VaultTheme.drawStyledButton(g, font, bx + (bw + gap) * 2, by, bw, 18, myDefMode ? "DEF" : "ATK", canAct, canAct && inRect(mx, my, bx + (bw + gap) * 2, by, bw, 18));
        VaultTheme.drawStyledButton(g, font, bx + (bw + gap) * 3, by, bw, 18, "GUARD", canAct, canAct && inRect(mx, my, bx + (bw + gap) * 3, by, bw, 18));
        VaultTheme.drawStyledButton(g, font, bx + (bw + gap) * 4, by, bw, 18, ult >= 100 ? "ULT!" : ult + "%", canAct && ult >= 100, canAct && ult >= 100 && inRect(mx, my, bx + (bw + gap) * 4, by, bw, 18));
        VaultTheme.drawDangerButton(g, font, bx + (bw + gap) * 5, by, bw, 18, net.minecraft.Util.getMillis() < forfeitUntil ? "Confirm?" : "Forfeit", true, inRect(mx, my, bx + (bw + gap) * 5, by, bw, 18));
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

        if (pickerCards.isEmpty()) {
            g.drawCenteredString(font, "Collect a card before summoning.", dx + dw / 2, dy + 50, VaultTheme.TEXT_AQUA);
        }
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
            if (hov) {
                String stats = def.element().code+"  HP "+def.hp()+"  ATK "+def.atk();
                g.drawString(font,stats,dx+dw-font.width(stats)-10,dy+7,VaultTheme.TEXT_AQUA,false);
            }
            VaultTheme.drawCardThumb(g, font, def, cx, gy, tw, th, true, ClientCache.DATA.isFoil(def.id()), 0, 0, hov);
            g.drawCenteredString(font, VaultTheme.truncate(font, def.name(), tw + 6), cx + tw / 2, gy + th + 4, 0xFF000000 | def.rarity().rgb);
        }

        String pg = "Page " + (pickerPage + 1) + "/" + pages;
        g.drawCenteredString(font, pg, dx + dw / 2, dy + dh - 14, VaultTheme.TEXT_MUTED);
        VaultTheme.drawStyledButton(g, font, dx + 10, dy + dh - 17, 24, 13, "<", pickerPage > 0, inRect(mx, my, dx + 10, dy + dh - 17, 24, 13));
        VaultTheme.drawStyledButton(g, font, dx + dw - 34, dy + dh - 17, 24, 13, ">", pickerPage + 1 < pages, inRect(mx, my, dx + dw - 34, dy + dh - 17, 24, 13));
    }

    @Override
    protected boolean vaultClicked(double mx, double my, int button) {
        if (button != 0) return super.vaultClicked(mx, my, button);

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

        // Music toggle button click
        int topW = Math.min(440, width - 16);
        int topX = (width - topW) / 2;
        int mxBtn = Math.min(width - 62, topX + topW - 58);
        if (inRect(mx, my, mxBtn, 36, 56, 13)) {
            com.fatgoats.tcg.client.DuelArenaAudio.musicEnabled = !com.fatgoats.tcg.client.DuelArenaAudio.musicEnabled;
            playClick();
            return true;
        }

        int barW = Math.min(460, width - 12);
        int barX = (width - barW) / 2;
        int barY = height - 34;
        int by = barY + 5;
        int gap = 4;
        int bw = (barW - 14 - gap * 5) / 6;
        int bx = barX + 7;
        if (inRect(mx, my, bx, by, bw, 18)) { if (!ClientCache.PVP_STATE.getString("MyCard").isEmpty()) return true; pickerOpen = !pickerOpen; if (pickerOpen) rebuildPickerCards(); playClick(); return true; }
        if (inRect(mx, my, bx + (bw + gap) * 5, by, bw, 18)) {
            long now = net.minecraft.Util.getMillis();
            if (now < forfeitUntil) ModNetwork.sendToServer(new C2SPvPDuelPacket(C2SPvPDuelPacket.FORFEIT));
            else forfeitUntil = now + 3000;
            playClick();
            return true;
        }
        if (my >= by && my < by + 18 && (!ClientCache.PVP_STATE.getBoolean("MyTurn") || ClientCache.PVP_STATE.getString("MyCard").isEmpty())) return true;
        if (inRect(mx, my, bx + (bw + gap), by, bw, 18)) { ModNetwork.sendToServer(new C2SPvPDuelPacket(C2SPvPDuelPacket.ATTACK)); playClick(); return true; }
        if (inRect(mx, my, bx + (bw + gap) * 2, by, bw, 18)) { ModNetwork.sendToServer(new C2SPvPDuelPacket(C2SPvPDuelPacket.TOGGLE_MODE)); playClick(); return true; }
        if (inRect(mx, my, bx + (bw + gap) * 3, by, bw, 18)) { ModNetwork.sendToServer(new C2SPvPDuelPacket(C2SPvPDuelPacket.GUARD)); playClick(); return true; }
        if (inRect(mx, my, bx + (bw + gap) * 4, by, bw, 18)) { if (ClientCache.PVP_STATE.getInt("MyUlt") < 100) return true; ModNetwork.sendToServer(new C2SPvPDuelPacket(C2SPvPDuelPacket.ULTIMATE)); playClick(); return true; }

        // Clicking open viewport lets the tiny duelist drag to look up at giant spectators!
        draggingLook = true;
        return true;
    }

    @Override
    protected boolean vaultDragged(double mx, double my, int button, double dx, double dy) {
        if (draggingLook && minecraft != null && minecraft.player != null) {
            minecraft.player.setYRot(minecraft.player.getYRot() + (float) dx * 0.45f);
            minecraft.player.setXRot(Mth.clamp(minecraft.player.getXRot() + (float) dy * 0.45f, -85f, 85f));
            return true;
        }
        return super.vaultDragged(mx, my, button, dx, dy);
    }

    @Override
    protected boolean vaultReleased(double mx, double my, int button) {
        draggingLook = false;
        return super.vaultReleased(mx, my, button);
    }

    @Override protected boolean vaultScrolled(double x,double y,double delta) {
        if (!pickerOpen) return false;
        pickerPage=Math.max(0,pickerPage-(int)Math.signum(delta));
        return true;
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
