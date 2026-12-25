package com.fatgoats.tcg.client.screen;

import com.fatgoats.tcg.client.ClientCache;
import com.fatgoats.tcg.client.DuelArenaAudio;
import com.fatgoats.tcg.client.render.ArenaAudio;
import org.lwjgl.glfw.GLFW;
import com.fatgoats.tcg.client.render.DuelTableWorldRenderer;
import com.fatgoats.tcg.data.SummonSequence;
import com.fatgoats.tcg.data.CardDefinition;
import com.fatgoats.tcg.data.DuelRoster;
import com.fatgoats.tcg.data.DuelRules;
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
    private boolean pickerOpen = false, relayPicker = false, rulesOpen = false;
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
        int myEnergy = t.contains("MyEnergy") ? t.getInt("MyEnergy") : DuelRules.START_ENERGY;
        int oppEnergy = t.contains("OppEnergy") ? t.getInt("OppEnergy") : DuelRules.START_ENERGY;
        int myCd = t.getInt("MyCd");
        int oppCd = t.getInt("OppCd");
        String myStatus = t.getString("MyStatus");
        String oppStatus = t.getString("OppStatus");
        DuelRules.Weather weather = DuelRules.Weather.byCode(t.getString("Weather"));
        boolean overtime = t.getBoolean("Overtime");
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
        g.fill(topX-2,topY-2,topX+442,topY+37,0xFF3A2A14);
        g.fill(topX,topY,topX+440,topY+35,0xF2080C18);
        g.fill(topX,topY,topX+148,topY+2,0xff51f1fd);
        g.fill(topX+292,topY,topX+440,topY+2,0xffff507e);
        if (myTurn) g.fill(topX, topY, topX + 3, topY + 35, 0xFF62E6F5);
        else g.fill(topX + 437, topY, topX + 440, topY + 35, 0xFFFF507E);
        g.drawString(font,"YOU "+myLp+" LP · "+myKo+"/"+DuelRules.MAX_KOS+" KO",topX+6,topY+4,0xff95f9ff);
        String rival=VaultTheme.truncate(font,opp,58)+" "+oppLp+" LP · "+oppKo+"/"+DuelRules.MAX_KOS+" KO";
        g.drawString(font,rival,topX+434-font.width(rival),topY+4,0xffffa3be);
        VaultTheme.drawGhostHpBar(g,topX+6,topY+14,142,5,shownLife/4000f,myLp/4000f, myLp < 1200 ? 0xFF6B6B : 0x54ecff);
        VaultTheme.drawGhostHpBar(g,topX+292,topY+14,142,5,shownEnemy/4000f,oppLp/4000f,0xff507e);
        VaultTheme.drawProgressBar(g,topX+6,topY+21,142,3,ult/100f,0xffc76a);
        VaultTheme.drawProgressBar(g,topX+292,topY+21,142,3,t.getInt("OppUlt")/100f,0xffc76a);
        VaultTheme.drawEnergyPips(g,topX+6,topY+26,myEnergy,DuelRules.MAX_ENERGY,0x46e6ff);
        g.drawString(font,myEnergy+"E",topX+122,topY+24,0xff8cf2ff);
        VaultTheme.drawEnergyPips(g,topX+322,topY+26,oppEnergy,DuelRules.MAX_ENERGY,0x46e6ff);
        g.drawString(font,oppEnergy+"E",topX+294,topY+24,0xff8cf2ff);
        VaultTheme.drawPhaseBanner(g, font, width/2, topY+2,
                overtime ? "OVERTIME" : (myTurn ? "YOUR TURN" : "RIVAL TURN"),
                overtime ? 0xFF6E6E : (myTurn ? 0x62E6F5 : 0xFFA3BE));
        g.drawCenteredString(font,weather.label.toUpperCase(),width/2,topY+17,0xff000000|weather.rgb);
        g.drawCenteredString(font,hype==100?"MAX HYPE +25%":"HYPE "+hype+"%",width/2,topY+24,VaultTheme.GOLD_BRIGHT);
        VaultTheme.drawProgressBar(g,width/2-60,topY+32,120,2,hype/100f,0xe893ff);
        boolean expanded=net.minecraft.client.gui.screens.Screen.hasShiftDown() && !pickerOpen;
        int line=0;
        for (String entry:history) {
            int y=topY+37+line*13;
            g.fill(topX+59,y,topX+379,y+13,0xdd080c20);
            g.drawCenteredString(font,VaultTheme.truncate(font,entry,310),width/2,y+2,line==0?0xfffaf4e3:0xffadbad6);
            if (!expanded) break;
            line++;
        }
        g.drawString(font,"Shift Log",topX,topY+39,0xffbac8e3);
        var play=DuelTableWorldRenderer.localPlay(false);
        boolean relayReady = !play.active() && DuelRoster.canRelay(myTurn,ult,t.getBoolean("RelayUsed"),myCardId);
        // Right utility buttons: Music, Crowd, Rules cheat-sheet
        int mxBtn = soundX();
        boolean musicOn = DuelArenaAudio.musicEnabled;
        VaultTheme.drawStyledButton(g, font, mxBtn, topY + 37, 56, 13, musicOn ? "M ♪ ON" : "M ♪ OFF", musicOn, inRect(mx, my, mxBtn, topY + 37, 56, 13));
        VaultTheme.drawStyledButton(g, font, mxBtn, topY + 51, 72, 13,
                DuelArenaAudio.crowdEnabled ? "C Crowd ON" : "C Crowd OFF",
                DuelArenaAudio.crowdEnabled, inRect(mx, my, mxBtn, topY + 51, 72, 13));
        VaultTheme.drawStyledButton(g, font, mxBtn, topY + 65, 56, 13, rulesOpen ? "R Hide" : "R Rules", rulesOpen, inRect(mx, my, mxBtn, topY + 65, 56, 13));

        if (rulesOpen) {
            renderRulesOverlay(g, weather);
        }

        // === BOTTOM COMPACT ACTION BAR (7 buttons including SKILL!) ===
        int barW = Math.min(484, width - 12);
        int barX = (width - barW) / 2;
        int barY = height - 34;
        int by = barY + 5;
        int gap = 4;
        int bw = (barW - 14 - gap * 6) / 7;
        int bx = barX + 7;
        boolean canAct = !play.active() && myTurn && mcDef != null;
        boolean canSkill = canAct && myEnergy >= DuelRules.SKILL_COST && myCd == 0;

        // === OPTIONAL INLINE CARD PICKER DRAWER ===
        if (pickerOpen && (relayPicker ? !relayReady : mcDef!=null)) pickerOpen=false;
        if (pickerOpen) {
            renderPickerDrawer(g, mx, my);
        } else {
            String hint = mcDef==null ? "Choose a card to summon (Start: 50E)" : "Drag sky to look around · [R] Rules";
            if (mcDef!=null && ocDef!=null) {
                float effect=mcDef.element().matchupAgainst(ocDef.element());
                hint=mcDef.element().label+" vs "+ocDef.element().label+" ("+Math.round(effect*100)+"%) · "+weather.summary;
            }
            if (inRect(mx, my, width/2-110, topY+12, 220, 12)) {
                hint = weather.label + ": " + weather.summary;
            }
            if (inRect(mx, my, bx + (bw + gap) * 2, by, bw, 18) && mcDef != null) {
                var sk = DuelRules.skillFor(mcDef.element());
                hint = sk.name() + " (" + DuelRules.SKILL_COST + "E): " + sk.desc();
            }
            if (inRect(mx, my, bx, by, bw, 18) && mcDef != null)
                hint = t.getBoolean("RelayUsed") ? "Relay used this match" : "Relay once · Switch card for 50% ULT · Ends turn";
            if (inRect(mx, my, bx + (bw + gap) * 3, by, bw, 18) && mcDef != null)
                hint = "Switch stance · Defense cuts incoming hit by 38%";
            if (inRect(mx, my, bx + (bw + gap) * 4, by, bw, 18) && mcDef != null)
                hint = "Guard · -55% next hit, +25% ULT, +20 Energy";
            if(play.active()) {
                hint=play.phase()+(mcDef==null?" · Pick your card":"");
                VaultTheme.drawProgressBar(g,width/2-55,height-64,110,2,play.age()/SummonSequence.READY,0xf8c572);
            }
            g.drawCenteredString(font,VaultTheme.truncate(font,hint,Math.min(460,width-20)),width/2,height-73,VaultTheme.GOLD_BRIGHT);
        }

        if (!pickerOpen) {
            cardPlate(g,barX,barY-28,mcDef,mySlotHp,t.getBoolean("MyGuard"),myDefMode,myStatus,0x54ecff);
            cardPlate(g,barX+barW-232,barY-28,ocDef,oppSlotHp,t.getBoolean("OppGuard"),t.getBoolean("OppDefMode"),
                    (oppCd > 0 ? "CD:" + oppCd + " " : "") + oppStatus,0xff507e);
            renderHandFan(g, mx, my, barY);
        }

        g.fill(barX - 2, barY - 2, barX + barW + 2, barY + 30, 0xFFD5AE61);
        g.fill(barX, barY, barX + barW, barY + 28, 0xF2080C18);
        g.fill(barX, barY, barX + barW, barY + 1, 0xFF62E6F5);

        VaultTheme.drawStyledButton(g, font, bx, by, bw, 18, pickerOpen ? "HIDE" : mcDef == null ? "SUMMON" : t.getBoolean("RelayUsed") ? "PLAYED" : "RELAY", relayReady || pickerOpen || mcDef == null, inRect(mx, my, bx, by, bw, 18));
        VaultTheme.drawStyledButton(g, font, bx + (bw + gap), by, bw, 18, "STRIKE", canAct, canAct && inRect(mx, my, bx + (bw + gap), by, bw, 18));
        String skillLabel = myCd > 0 ? "CD:" + myCd : (myEnergy < DuelRules.SKILL_COST ? "30E" : "SKILL");
        VaultTheme.drawStyledButton(g, font, bx + (bw + gap) * 2, by, bw, 18, skillLabel, canSkill, canSkill && inRect(mx, my, bx + (bw + gap) * 2, by, bw, 18));
        VaultTheme.drawStyledButton(g, font, bx + (bw + gap) * 3, by, bw, 18, myDefMode ? "DEF" : "ATK", canAct, canAct && inRect(mx, my, bx + (bw + gap) * 3, by, bw, 18));
        VaultTheme.drawStyledButton(g, font, bx + (bw + gap) * 4, by, bw, 18, "GUARD", canAct, canAct && inRect(mx, my, bx + (bw + gap) * 4, by, bw, 18));
        VaultTheme.drawStyledButton(g, font, bx + (bw + gap) * 5, by, bw, 18, ult >= 100 ? "ULT!" : ult + "%", canAct && ult >= 100, canAct && ult >= 100 && inRect(mx, my, bx + (bw + gap) * 5, by, bw, 18));
        VaultTheme.drawDangerButton(g, font, bx + (bw + gap) * 6, by, bw, 18, net.minecraft.Util.getMillis() < forfeitUntil ? "Sure?" : "Quit", true, inRect(mx, my, bx + (bw + gap) * 6, by, bw, 18));
    }

    private void renderRulesOverlay(GuiGraphics g, DuelRules.Weather activeWeather) {
        int pw = Math.min(340, width - 24), ph = 136;
        int px = (width - pw) / 2, py = (height - ph) / 2 - 10;
        VaultTheme.drawPanel(g, px, py, pw, ph, activeWeather.rgb);
        g.drawString(font, "DUEL RULES 2.0  (First to 3 KOs or 0 LP)", px + 10, py + 8, VaultTheme.GOLD_BRIGHT);
        g.drawString(font, "Summon Cost: Rare 0E · Ultra 15E · Legend 25E · Mythic 40E · Secret 55E", px + 10, py + 22, 0xFFD9E6FF);
        g.drawString(font, "Energy: Start 50E · +25E/turn · Guard +20E · Skill 30E (2t CD)", px + 10, py + 34, 0xFF8CF2FF);
        g.drawString(font, "Stats: DEF cuts DMG (up to 34%) · SPD grants Crit (+20%) & Dodge", px + 10, py + 46, 0xFFE6F0FF);
        g.drawString(font, "Synergy: Same Squad Tag as last card = +15% ATK & +15E", px + 10, py + 58, 0xFFFFD86B);
        g.drawString(font, "Statuses: BRN (180/t) · RGN (+220/t) · CRS (-20%) · HST (+20%)", px + 10, py + 72, 0xFFFFA870);
        g.drawString(font, "          SHD (absorbs DMG) · THN (40% reflect) · STUN (skip)", px + 10, py + 83, 0xFFFFD088);
        g.drawString(font, "Weather (shifts every 4t): " + activeWeather.label + " — " + activeWeather.summary, px + 10, py + 98, 0xFF000000 | activeWeather.rgb);
        g.drawString(font, "Overtime: After Round 12, ALL damage +35%!", px + 10, py + 112, 0xFFFF7A7A);
        g.drawCenteredString(font, "Press [R] to close", px + pw / 2, py + ph - 12, VaultTheme.TEXT_MUTED);
    }

    private void cardPlate(GuiGraphics g, int x, int y, CardDefinition card, int hp, boolean guarded, boolean defense, String statuses, int rgb) {
        g.fill(x-1,y-1,x+233,y+27,0xFF3A2A14);
        g.fill(x,y,x+232,y+26,0xF2080C18);
        g.fill(x,y,x+3,y+26,0xff000000|rgb);
        if (card==null) {
            g.drawCenteredString(font,"Awaiting summon",x+116,y+9,VaultTheme.TEXT_MUTED);
            return;
        }
        g.blit(card.frontTexture(),x+5,y+3,0,0,15,20,15,20);
        String status=(guarded?"GRD ":"")+(defense?"DEF":"ATK");
        g.drawString(font,VaultTheme.truncate(font,card.name(),122),x+24,y+2,0xff000000|rgb);
        g.drawString(font,status,x+226-font.width(status),y+2,0xffffd579);
        VaultTheme.drawProgressBar(g,x+24,y+13,128,4,Math.min(1,hp/(float)card.hp()),rgb);
        g.drawString(font,hp+" HP",x+158,y+11,0xffeaf3ff);
        if (statuses != null && !statuses.isBlank()) {
            g.drawString(font,VaultTheme.truncate(font,statuses,202),x+24,y+18,0xffffd46b);
        }
    }

    private void renderHandFan(GuiGraphics g, int mx, int my, int barY) {
        if (pickerCards.isEmpty()) rebuildPickerCards();
        int n = Math.min(7, pickerCards.size());
        if (n == 0) return;
        int tw = 34, th = 46;
        int span = Math.min(width - 40, n * 28 + tw);
        int startX = (width - span) / 2;
        int baseY = barY - 86;
        for (int i = 0; i < n; i++) {
            CardDefinition def = pickerCards.get(i);
            float mid = (n - 1) / 2f;
            int x = startX + i * Math.max(22, (span - tw) / Math.max(1, n - 1));
            int y = baseY + (int) (Math.abs(i - mid) * 3);
            boolean hov = inRect(mx, my, x, y - 10, tw, th + 10);
            int drawY = y - (hov ? 10 : 0);
            int myE = ClientCache.PVP_STATE.contains("MyEnergy") ? ClientCache.PVP_STATE.getInt("MyEnergy") : DuelRules.START_ENERGY;
            boolean afford = myE >= DuelRules.effectiveSummonCost(def, pickerCards, myE);
            if (afford) g.fill(x - 1, drawY - 1, x + tw + 1, drawY + th + 1, hov ? 0xAA62E6F5 : 0x5562E6F5);
            VaultTheme.drawCardThumb(g, font, def, x, drawY, tw, th, afford, ClientCache.DATA.isFoil(def.id()), 0, 0, hov);
        }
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
            int drawY = gy - (hov ? 6 : 0);
            int myE = ClientCache.PVP_STATE.contains("MyEnergy") ? ClientCache.PVP_STATE.getInt("MyEnergy") : DuelRules.START_ENERGY;
            int cost = relayPicker ? 0 : DuelRules.effectiveSummonCost(def, pickerCards, myE);
            boolean afford = myE >= cost;
            if (hov) {
                var enemy=ModCards.get(ClientCache.PVP_STATE.getString("OppCard"));
                String bonus=enemy==null?"":" "+Math.round(def.element().matchupAgainst(enemy.element())*100)+"%";
                var sk = DuelRules.skillFor(def.element());
                String stats = def.element().code+" HP"+def.hp()+" ATK"+def.atk()+" DEF"+def.def()+" SPD"+def.spd()+bonus+" | "+sk.name();
                g.drawString(font,VaultTheme.truncate(font,stats,dw-140),dx+dw-Math.min(dw-140,font.width(stats))-10,dy+7,VaultTheme.TEXT_AQUA,false);
            }
            if (afford) g.fill(cx - 2, drawY - 2, cx + tw + 2, drawY + th + 2, hov ? 0x8862E6F5 : 0x4462E6F5);
            VaultTheme.drawCardThumb(g, font, def, cx, drawY, tw, th, afford, ClientCache.DATA.isFoil(def.id()), 0, 0, hov);
            String badge = cost == 0 ? "FREE" : cost + "E";
            g.fill(cx + 1, drawY + 1, cx + 26, drawY + 10, afford ? 0xCC0A1224 : 0xDD4A1218);
            g.drawString(font, badge, cx + 3, drawY + 2, afford ? 0xFF8CF2FF : 0xFFFF8888, false);
            g.drawCenteredString(font, VaultTheme.truncate(font, def.name(), tw + 6), cx + tw / 2, drawY + th + 4, 0xFF000000 | def.rarity().rgb);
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
        int topY = 6;
        if (inRect(mx, my, mxBtn, topY + 65, 56, 13)) {
            rulesOpen = !rulesOpen;
            playClick();
            return true;
        }
        if (inRect(mx, my, mxBtn, topY + 51, 72, 13)) {
            ArenaAudio.toggleCrowd();
            playClick();
            return true;
        }
        if (inRect(mx, my, mxBtn, topY + 37, 56, 13)) {
            ArenaAudio.toggleSound();
            playClick();
            return true;
        }

        int barW = Math.min(484, width - 12);
        int barX = (width - barW) / 2;
        int barY = height - 34;
        int by = barY + 5;
        int gap = 4;
        int bw = (barW - 14 - gap * 6) / 7;
        int bx = barX + 7;
        if (!pickerOpen && pickerCards.isEmpty()) rebuildPickerCards();
        if (!pickerOpen) {
            int n = Math.min(7, pickerCards.size());
            int tw = 34, th = 46;
            int span = Math.min(width - 40, n * 28 + tw);
            int startX = (width - span) / 2;
            int baseY = barY - 86;
            for (int i = 0; i < n; i++) {
                float mid = (n - 1) / 2f;
                int x = startX + i * Math.max(22, (span - tw) / Math.max(1, n - 1));
                int y = baseY + (int) (Math.abs(i - mid) * 3);
                if (inRect(mx, my, x, y - 10, tw, th + 10)) {
                    var state = ClientCache.PVP_STATE;
                    boolean canSummon = state.getString("MyCard").isEmpty() && state.getBoolean("MyTurn")
                            && !DuelTableWorldRenderer.localPlay(false).active();
                    if (canSummon) {
                        playClick();
                        ModNetwork.sendToServer(new C2SPvPDuelPacket(C2SPvPDuelPacket.PLACE_CARD, pickerCards.get(i).id()));
                    } else {
                        pickerOpen = true;
                        rebuildPickerCards();
                        playClick();
                    }
                    return true;
                }
            }
        }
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
        if (inRect(mx, my, bx + (bw + gap) * 6, by, bw, 18)) {
            long now = net.minecraft.Util.getMillis();
            if (now < forfeitUntil) ModNetwork.sendToServer(new C2SPvPDuelPacket(C2SPvPDuelPacket.FORFEIT));
            else forfeitUntil = now + 3000;
            playClick();
            return true;
        }
        if (my >= by && my <= by + 18 && (DuelTableWorldRenderer.localPlay(false).active() || !ClientCache.PVP_STATE.getBoolean("MyTurn") || ClientCache.PVP_STATE.getString("MyCard").isEmpty())) return true;
        if (inRect(mx, my, bx + (bw + gap), by, bw, 18)) { ModNetwork.sendToServer(new C2SPvPDuelPacket(C2SPvPDuelPacket.ATTACK)); playClick(); return true; }
        if (inRect(mx, my, bx + (bw + gap) * 2, by, bw, 18)) {
            int myE = ClientCache.PVP_STATE.contains("MyEnergy") ? ClientCache.PVP_STATE.getInt("MyEnergy") : DuelRules.START_ENERGY;
            if (myE < DuelRules.SKILL_COST || ClientCache.PVP_STATE.getInt("MyCd") > 0) return true;
            ModNetwork.sendToServer(new C2SPvPDuelPacket(C2SPvPDuelPacket.SKILL)); playClick(); return true;
        }
        if (inRect(mx, my, bx + (bw + gap) * 3, by, bw, 18)) { ModNetwork.sendToServer(new C2SPvPDuelPacket(C2SPvPDuelPacket.TOGGLE_MODE)); playClick(); return true; }
        if (inRect(mx, my, bx + (bw + gap) * 4, by, bw, 18)) { ModNetwork.sendToServer(new C2SPvPDuelPacket(C2SPvPDuelPacket.GUARD)); playClick(); return true; }
        if (inRect(mx, my, bx + (bw + gap) * 5, by, bw, 18)) { if (ClientCache.PVP_STATE.getInt("MyUlt") < 100) return true; ModNetwork.sendToServer(new C2SPvPDuelPacket(C2SPvPDuelPacket.ULTIMATE)); playClick(); return true; }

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
        else if(key==GLFW.GLFW_KEY_R) rulesOpen = !rulesOpen;
        else return super.keyPressed(key,scan,mods);
        return true;
    }

    private void playClick() {
        if (minecraft != null) {
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK.value(), 1.0f, .22f));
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
