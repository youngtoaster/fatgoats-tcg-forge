package com.fatgoats.tcg.client.screen;

import com.fatgoats.tcg.client.ClientCache;
import com.fatgoats.tcg.client.ClientSetup;
import com.fatgoats.tcg.data.CardDefinition;
import com.fatgoats.tcg.data.DuelRoster;
import com.fatgoats.tcg.network.C2SDuelLobbyPacket;
import com.fatgoats.tcg.network.ModNetwork;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

import java.util.List;

/**
 * Opened when right-clicking a Duel Arena table!
 * Displays the Solo NPC Battle option (with Rookie / Champion / Mythic tiers that launch
 * the FULL live shrunk-down 3D tabletop duel!) AND every player within a 10-block radius.
 */
public class DuelLobbyScreen extends VaultScreen {
    private static final String[] DIFF_LABELS = {"Rookie", "Champion", "Mythic"};
    private final BlockPos arenaPos;
    private final List<String> nearbyPlayers;
    private int scroll;
    private int selectedDiff = 0;
    private static final int WIDTH=462, HEIGHT=264, ROWS=5;
    private static final String[] PRIZES={"3 emeralds + 25 shards","6 emeralds + 60 shards","12 emeralds + 120 shards"};
    private static final String[] RIVALS={"Rookie Goat","Champion Goat","Mythic Boss"};
    private List<CardDefinition> available;
    private int px, py;

    public DuelLobbyScreen(BlockPos arenaPos, List<String> nearbyPlayers) {
        super(Component.literal("Eclipse Duel Lobby"));
        this.arenaPos = arenaPos;
        this.nearbyPlayers = nearbyPlayers;
    }

    @Override protected void layout() {
        px = (width-WIDTH)/2;
        py = (height-HEIGHT)/2;
        available = DuelRoster.available(minecraft.player,ClientCache.DATA);
    }

    @Override protected void paint(GuiGraphics g, int mx, int my, float partialTick) {
        VaultTheme.drawArenaBackdrop(g,width,height);
        VaultTheme.drawArenaPanel(g,px,py,WIDTH,HEIGHT,0xd5ae61);
        VaultTheme.drawPhaseBanner(g, font, px + WIDTH / 2, py + 8, "ECLIPSE COLOSSEUM", 0xFFD385);
        int left=px+14, right=px+235, top=py+82;
        g.drawString(font,"DUEL LOBBY",left,py+24,VaultTheme.GOLD_BRIGHT);
        var stats=ClientCache.DATA;
        String record=stats.getDuelsWon()+" W     "+stats.getDuelsLost()+" L     /     STREAK  "+stats.getWinStreak();
        g.drawString(font,record,px+448-font.width(record),py+24,0xffe6d7ff);
        g.fill(left,py+27,px+448,py+75,0xde090d21);
        String line=available.isEmpty() ? "Collect a card before dueling" : "RELAY    /    Swap once for 50% Ult";
        g.drawString(font,"READY   /   "+available.size()+" CARDS",left+9,py+36,VaultTheme.TEXT_AQUA);
        for (int i=0;i<Math.min(9,available.size());i++) {
            int x=px+439-Math.min(9,available.size())*26+i*26;
            var card=available.get(i);
            boolean hover=inRect(mx,my,x,py+35,24,32);
            int y=py+35-(hover?3:0);
            g.fill(x-1,y-1,x+25,y+33,0xff000000|card.rarity().rgb);
            g.blit(card.frontTexture(),x,y,0,0,24,32,24,32);
            if (hover) line=card.name();
        }
        g.drawString(font,VaultTheme.truncate(font,line,180),left+9,py+54,VaultTheme.TEXT_MUTED);
        VaultTheme.drawSubPanel(g,left,top,213,146,0x51deff);
        VaultTheme.drawSubPanel(g,right,top,213,146,0xff507e);
        g.drawString(font,"SOLO   /   "+RIVALS[selectedDiff],left+10,top+10,0xff89f6ff);
        for (int i=0;i<3;i++) {
            int x=left+9+i*66;
            VaultTheme.drawStyledButton(g,font,x,top+28,62,20,DIFF_LABELS[i],selectedDiff==i,inRect(mx,my,x,top+28,62,20));
            if (selectedDiff==i) g.fill(x+2,top+49,x+60,top+51,0xff61edff);
        }
        g.drawString(font,"VICTORY REWARD",left+10,top+64,VaultTheme.GOLD_BRIGHT);
        g.drawString(font,PRIZES[selectedDiff],left+10,top+79,VaultTheme.TEXT_WHITE);
        g.drawString(font,"Every third win earns a pack",left+10,top+92,VaultTheme.TEXT_MUTED);
        VaultTheme.drawStyledButton(g,font,left+9,top+112,195,24,"START DUEL",!available.isEmpty(),inRect(mx,my,left+9,top+112,195,24));
        String count=nearbyPlayers.size()>ROWS?(scroll+1)+"–"+(scroll+ROWS)+" / "+nearbyPlayers.size():String.valueOf(nearbyPlayers.size());
        g.drawString(font,"PVP   /   WITHIN 10 BLOCKS",right+10,top+10,0xffff90ba);
        g.drawString(font,count,right+203-font.width(count),top+10,VaultTheme.TEXT_MUTED);
        if (nearbyPlayers.isEmpty()) {
            g.drawCenteredString(font,"No rivals in range",right+106,top+58,VaultTheme.TEXT_WHITE);
            g.drawCenteredString(font,"Reopen when a friend is near",right+106,top+74,VaultTheme.TEXT_MUTED);
            g.drawCenteredString(font,"Victory   /   150 shards",right+106,top+113,VaultTheme.GOLD_BRIGHT);
        }
        for (int i=0;i<Math.min(ROWS,nearbyPlayers.size()-scroll);i++) {
            int y=top+26+i*23;
            boolean hover=inRect(mx,my,right+8,y,197,20);
            g.fill(right+8,y,right+205,y+20,hover?0x883d284a:0xbb100f22);
            g.drawString(font,VaultTheme.truncate(font,nearbyPlayers.get(i+scroll),116),right+14,y+6,VaultTheme.TEXT_WHITE);
            g.drawString(font,"Challenge  >",right+134,y+6,hover?0xffffd479:0xffff90ba);
        }
        String watch=ClientSetup.WATCH.getTranslatedKeyMessage().getString();
        g.drawString(font,VaultTheme.truncate(font,"["+watch+"]  Watch a live table nearby from the world",330),left,py+240,VaultTheme.TEXT_MUTED);
        VaultTheme.drawStyledButton(g,font,px+372,py+235,76,18,"Close",false,inRect(mx,my,px+372,py+235,76,18));
    }

    @Override protected boolean vaultClicked(double mx,double my,int button) {
        if (button!=0) return false;
        for (int i=0;i<3;i++) {
            if (inRect(mx,my,px+23+i*66,py+110,62,20)) {
                selectedDiff=i;
                playClick();
                return true;
            }
        }
        if (inRect(mx,my,px+372,py+235,76,18)) {
            playClick();
            onClose();
            return true;
        }
        if (available.isEmpty()) return false;
        if (inRect(mx,my,px+23,py+194,195,24)) return launch(C2SDuelLobbyPacket.NPC_BATTLE,String.valueOf(selectedDiff));
        for (int i=0;i<Math.min(ROWS,nearbyPlayers.size()-scroll);i++) {
            if (inRect(mx,my,px+243,py+108+i*23,197,20)) return launch(C2SDuelLobbyPacket.SEND_CHALLENGE,nearbyPlayers.get(i+scroll));
        }
        return false;
    }

    private boolean launch(int action,String target) {
        playClick();
        ModNetwork.sendToServer(new C2SDuelLobbyPacket(action,arenaPos,target));
        onClose();
        return true;
    }

    @Override protected boolean vaultScrolled(double x,double y,double d) {
        scroll=Math.max(0,Math.min(nearbyPlayers.size()-ROWS,scroll-(int)Math.signum(d)));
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
    public boolean isPauseScreen() {
        return false;
    }
}
