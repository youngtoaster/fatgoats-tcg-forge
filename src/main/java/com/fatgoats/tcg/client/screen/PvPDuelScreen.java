package com.fatgoats.tcg.client.screen;

import com.fatgoats.tcg.client.ClientCache;
import com.fatgoats.tcg.client.DuelArenaAudio;
import com.fatgoats.tcg.client.render.ArenaAudio;
import org.lwjgl.glfw.GLFW;
import com.fatgoats.tcg.client.render.DuelTableWorldRenderer;
import com.fatgoats.tcg.data.SummonSequence;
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
    private boolean pickerOpen = false, relayPicker = false;
    private final java.util.Deque<String> history = new java.util.ArrayDeque<>();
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
        if (relayPicker) pickerCards.removeIf(c -> c.id().equals(ClientCache.PVP_STATE.getString("MyCard")));
        var opponent = ModCards.get(ClientCache.PVP_STATE.getString("OppCard"));
        if (opponent != null) pickerCards.sort(java.util.Comparator.<CardDefinition>comparingDouble(
                c -> c.element().matchupAgainst(opponent.element())).reversed());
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

        if (!log.isBlank() && !log.equals(history.peekFirst())) {
            history.addFirst(log);
            if (history.size()>6) history.removeLast();
        }
        int topX=width/2-220, topY=6;
        g.fill(topX,topY,topX+440,topY+28,0xea080c20);
        g.fill(topX,topY,topX+148,topY+2,0xff51f1fd);
        g.fill(topX+292,topY,topX+440,topY+2,0xffff507e);
        g.drawString(font,"YOU   "+myLp+" LP   "+myKo+" KO",topX+6,topY+4,0xff95f9ff);
        String rival=VaultTheme.truncate(font,opp,62)+"   "+oppLp+" LP   "+oppKo+" KO";
        g.drawString(font,rival,topX+434-font.width(rival),topY+4,0xffffa3be);
        VaultTheme.drawProgressBar(g,topX+6,topY+15,142,5,shownLife/4000f,0x54ecff);
        VaultTheme.drawProgressBar(g,topX+292,topY+15,142,5,shownEnemy/4000f,0xff507e);
        VaultTheme.drawProgressBar(g,topX+6,topY+22,142,3,ult/100f,0xffc76a);
        VaultTheme.drawProgressBar(g,topX+292,topY+22,142,3,t.getInt("OppUlt")/100f,0xffc76a);
        g.drawCenteredString(font,"TURN "+t.getInt("Turn")+"   /   "+(myTurn?"YOUR MOVE":"RIVAL"),width/2,topY+4,
                myTurn?VaultTheme.TEXT_AQUA:0xffffa3be);
        g.drawCenteredString(font,hype==100?"MAX HYPE   +25%":"HYPE   "+hype+"%",width/2,topY+15,VaultTheme.GOLD_BRIGHT);
        VaultTheme.drawProgressBar(g,width/2-60,topY+25,120,3,hype/100f,0xe893ff);
        boolean expanded=net.minecraft.client.gui.screens.Screen.hasShiftDown() && !pickerOpen;
        int line=0;
        for (String entry:history) {
            int y=topY+30+line*13;
            g.fill(topX+59,y,topX+379,y+13,0xdd080c20);
            g.drawCenteredString(font,VaultTheme.truncate(font,entry,310),width/2,y+2,line==0?0xfffaf4e3:0xffadbad6);
            if (!expanded) break;
            line++;
        }
        g.drawString(font,"Shift  Log",topX,topY+33,0xffbac8e3);
        var play=DuelTableWorldRenderer.localPlay(false);
        boolean relayReady = !play.active() && DuelRoster.canRelay(myTurn,ult,t.getBoolean("RelayUsed"),myCardId);
        // One-click Music Mute toggle in top-right corner!
        int mxBtn = soundX();
        boolean musicOn = DuelArenaAudio.musicEnabled;
        VaultTheme.drawStyledButton(g, font, mxBtn, topY + 30, 56, 13, musicOn ? "M ♪ ON" : "M ♪ OFF", musicOn, inRect(mx, my, mxBtn, topY + 30, 56, 13));

        VaultTheme.drawStyledButton(g,font,mxBtn-16,50,72,13,
                DuelArenaAudio.crowdEnabled ? "C Crowd ON" : "C Crowd OFF",
                musicOn && DuelArenaAudio.crowdEnabled,inRect(mx,my,mxBtn-16,50,72,13));

        // === OPTIONAL INLINE CARD PICKER DRAWER ===
        if (pickerOpen && (relayPicker ? !relayReady : mcDef!=null)) pickerOpen=false;
        if (pickerOpen) {
            renderPickerDrawer(g, mx, my);
        } else {
            String hint = mcDef==null ? "Choose a card to summon" : "Drag to look around";
            if (mcDef!=null && ocDef!=null) {
                float effect=mcDef.element().matchupAgainst(ocDef.element());
                hint=mcDef.element().label+" vs "+ocDef.element().label+"  /  "+Math.round(effect*100)+"% attack";
            }
            if (mx >= width/2-223 && mx<width/2-152 && my>=height-29 && my<height-11 && mcDef!=null)
                hint = t.getBoolean("RelayUsed") ? "Relay used this match" : "Relay once • Switch card for 50% Ultimate • Ends your turn";
            if (mx >= width/2-75 && mx<width/2-4 && my>=height-29 && my<height-11 && mcDef!=null)
                hint = "Switch stance • Defense reduces incoming damage";
            if(play.active()) {
                hint=play.phase()+(mcDef==null?"   /   Pick your card":"");
                VaultTheme.drawProgressBar(g,width/2-55,height-64,110,2,play.age()/SummonSequence.READY,0xf8c572);
            }
            g.drawCenteredString(font,hint,width/2,height-73,VaultTheme.GOLD_BRIGHT);
        }

        // === BOTTOM COMPACT ACTION BAR (FULL card names cleanly readable above buttons!) ===
        int barW = Math.min(460, width - 12);
        int barX = (width - barW) / 2;
        int barY = height - 34;

        if (!pickerOpen) {
            cardPlate(g,barX,barY-26,mcDef,mySlotHp,t.getBoolean("MyGuard"),myDefMode,0x54ecff);
            cardPlate(g,barX+barW-227,barY-26,ocDef,oppSlotHp,t.getBoolean("OppGuard"),t.getBoolean("OppDefMode"),0xff507e);
        }

        g.fill(barX - 1, barY - 1, barX + barW + 1, barY + 29, 0xFF5D4822);
        g.fill(barX, barY, barX + barW, barY + 28, 0xDE0A0D16);

        int by = barY + 5;
        boolean canAct = !play.active() && myTurn && mcDef != null;
        int gap = 4;
        int bw = (barW - 14 - gap * 5) / 6;
        int bx = barX + 7;
        VaultTheme.drawStyledButton(g, font, bx, by, bw, 18, pickerOpen ? "HIDE" : mcDef == null ? "SUMMON" : t.getBoolean("RelayUsed") ? "IN PLAY" : "RELAY", relayReady || pickerOpen || mcDef == null, inRect(mx, my, bx, by, bw, 18));
        VaultTheme.drawStyledButton(g, font, bx + (bw + gap), by, bw, 18, "STRIKE", canAct, canAct && inRect(mx, my, bx + (bw + gap), by, bw, 18));
        VaultTheme.drawStyledButton(g, font, bx + (bw + gap) * 2, by, bw, 18, myDefMode ? "DEF" : "ATK", canAct, canAct && inRect(mx, my, bx + (bw + gap) * 2, by, bw, 18));
        VaultTheme.drawStyledButton(g, font, bx + (bw + gap) * 3, by, bw, 18, "GUARD", canAct, canAct && inRect(mx, my, bx + (bw + gap) * 3, by, bw, 18));
        VaultTheme.drawStyledButton(g, font, bx + (bw + gap) * 4, by, bw, 18, ult >= 100 ? "ULT!" : ult + "%", canAct && ult >= 100, canAct && ult >= 100 && inRect(mx, my, bx + (bw + gap) * 4, by, bw, 18));
        VaultTheme.drawDangerButton(g, font, bx + (bw + gap) * 5, by, bw, 18, net.minecraft.Util.getMillis() < forfeitUntil ? "Confirm?" : "Forfeit", true, inRect(mx, my, bx + (bw + gap) * 5, by, bw, 18));
    }

    private void cardPlate(GuiGraphics g, int x, int y, CardDefinition card, int hp, boolean guarded, boolean defense, int rgb) {
        g.fill(x,y,x+227,y+24,0xe3080b1b);
        g.fill(x,y,x+2,y+24,0xff000000|rgb);
        if (card==null) {
            g.drawCenteredString(font,"Awaiting summon",x+113,y+8,VaultTheme.TEXT_MUTED);
            return;
        }
        g.blit(card.frontTexture(),x+5,y+2,0,0,15,20,15,20);
        String status=(guarded?"GUARD  ":"")+(defense?"DEF":"ATK");
        g.drawString(font,VaultTheme.truncate(font,card.name(),134),x+24,y+3,0xff000000|rgb);
        g.drawString(font,status,x+221-font.width(status),y+3,0xffffd579);
        VaultTheme.drawProgressBar(g,x+24,y+15,136,5,Math.min(1,hp/(float)card.hp()),rgb);
        g.drawString(font,hp+" HP",x+166,y+13,0xffeaf3ff);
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
        g.drawString(font, relayPicker ? "RELAY   /   50% ULT   /   END TURN" : ClientCache.PVP_STATE.getString("OppCard").isEmpty() ? "SUMMON   /   YOUR CARDS" : "SUMMON   /   BEST MATCHUPS FIRST", dx + 10, dy + 7, VaultTheme.GOLD_BRIGHT, false);

        if (pickerCards.isEmpty()) {
            g.drawCenteredString(font, relayPicker ? "You need a different card to relay." : "Collect a card before summoning.", dx + dw / 2, dy + 50, VaultTheme.TEXT_AQUA);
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
                var enemy=ModCards.get(ClientCache.PVP_STATE.getString("OppCard"));
                String bonus=enemy==null?"":"   "+Math.round(def.element().matchupAgainst(enemy.element())*100)+"%";
                String stats = def.element().code+"  HP "+def.hp()+"  ATK "+def.atk()+bonus;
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
                    ModNetwork.sendToServer(new C2SPvPDuelPacket(relayPicker ? C2SPvPDuelPacket.RELAY : C2SPvPDuelPacket.PLACE_CARD, pickerCards.get(idx).id()));
                    pickerOpen = false;
                    return true;
                }
            }
            if (inRect(mx, my, dx, dy, dw, dh)) return true;
        }

        int mxBtn = soundX();
        if (inRect(mx,my,mxBtn-16,50,72,13)) {
            ArenaAudio.toggleCrowd();
            playClick();
            return true;
        }
        if (inRect(mx, my, mxBtn, 36, 56, 13)) {
            ArenaAudio.toggleSound();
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
        if (inRect(mx, my, bx, by, bw, 18)) {
            var state=ClientCache.PVP_STATE;
            relayPicker=!state.getString("MyCard").isEmpty();
            if (relayPicker && DuelTableWorldRenderer.localPlay(false).active()) return true;
            if (relayPicker && !DuelRoster.canRelay(state.getBoolean("MyTurn"),state.getInt("MyUlt"),
                    state.getBoolean("RelayUsed"),state.getString("MyCard"))) return true;
            pickerOpen=!pickerOpen;
            if (pickerOpen) rebuildPickerCards();
            playClick();
            return true;
        }
        if (inRect(mx, my, bx + (bw + gap) * 5, by, bw, 18)) {
            long now = net.minecraft.Util.getMillis();
            if (now < forfeitUntil) ModNetwork.sendToServer(new C2SPvPDuelPacket(C2SPvPDuelPacket.FORFEIT));
            else forfeitUntil = now + 3000;
            playClick();
            return true;
        }
        if (my >= by && my <= by + 18 && (DuelTableWorldRenderer.localPlay(false).active() || !ClientCache.PVP_STATE.getBoolean("MyTurn") || ClientCache.PVP_STATE.getString("MyCard").isEmpty())) return true;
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

    private int soundX() { return Math.min(width-62,width/2+162); }

    @Override public boolean keyPressed(int key,int scan,int mods) {
        if(key==GLFW.GLFW_KEY_C) ArenaAudio.toggleCrowd();
        else if(key==GLFW.GLFW_KEY_M) ArenaAudio.toggleSound();
        else return super.keyPressed(key,scan,mods);
        return true;
    }

    private void playClick() {
        if (minecraft != null) {
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0f, .22f));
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
