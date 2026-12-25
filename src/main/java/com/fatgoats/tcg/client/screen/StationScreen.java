package com.fatgoats.tcg.client.screen;

import com.fatgoats.tcg.client.ClientCache;
import com.fatgoats.tcg.network.C2SStationActionPacket;
import com.fatgoats.tcg.network.ModNetwork;
import com.fatgoats.tcg.registry.ModItems;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import static com.fatgoats.tcg.client.screen.VaultTheme.*;
import static com.fatgoats.tcg.network.C2SStationActionPacket.*;

public class StationScreen extends VaultScreen {
    public static final int VENDING=0, FUSION=1, GACHA=2;
    private final int mode;
    private final BlockPos pos;
    private int x,y;
    private InventoryPicker picker;
    private long spin;
    private ItemStack prize = ItemStack.EMPTY;
    private final Item[] prizes = {ModItems.GOD_PACK.get(),ModItems.CARD_DUPLICATOR.get(),ModItems.GOLDEN_SLAB.get(),
            ModItems.CHAOS_PACK.get(),ModItems.FOIL_SPRAY.get(),ModItems.CARD_CRACKER.get(),ModItems.CARD_SLEEVE.get(),
            ModItems.CARD_RESTORER.get(),ModItems.BOOSTER_PACK.get()};

    public StationScreen(int mode, BlockPos pos) {
        super(Component.literal(mode==FUSION ? "Fusion Anvil" : mode==GACHA ? "Pack Gacha" : "Vending Stand"));
        this.mode=mode;
        this.pos=pos;
    }

    @Override protected void layout() {
        x=width/2-190;
        y=height/2-118;
        if (mode==FUSION && picker==null) picker=new InventoryPicker(InventoryPicker.Mode.FUSE);
    }

    private void send(int action,int a,int b) {
        ModNetwork.sendToServer(new C2SStationActionPacket(action,a,b,pos));
    }

    public void result(ItemStack stack) { prize=stack; }

    private boolean hover(double mx,double my,int row) {
        return mx>=x+32 && mx<x+348 && my>=y+54+row*38 && my<y+82+row*38;
    }

    private void row(GuiGraphics g,int mx,int my,int row,Item item,String label,boolean enabled) {
        int top=y+54+row*38;
        drawStyledButton(g,font,x+32,top,316,28,label,enabled,enabled&&hover(mx,my,row));
        g.renderItem(new ItemStack(item),x+40,top+6);
    }

    @Override protected void paint(GuiGraphics g,int mx,int my,float partial) {
        if (picker!=null) { picker.paint(g,width,height,mx,my); return; }
        int shards=ClientCache.DATA.getShards();
        drawBackdrop(g,width,height);
        drawPanel(g,x,y,380,236,mode==GACHA ? FOIL_PINK : TEXT_AQUA);
        String heading = mode==FUSION ? "FUSION ANVIL" : mode==GACHA ? "PACK GACHA" : "VENDING STAND";
        drawScreenHeader(g,font,x,y,380,heading,shards+" Goat Shards", mode==GACHA ? FOIL_PINK : TEXT_AQUA);
        if (mode==VENDING) {
            row(g,mx,my,0,ModItems.BOOSTER_PACK.get(),"Booster Pack   /   75 shards",shards>=75);
            row(g,mx,my,1,ModItems.GOD_PACK.get(),"Celestial God Pack   /   400 shards",shards>=400);
            row(g,mx,my,2,ModItems.SHARD_POUCH.get(),"Sell a raw card for shards",true);
            drawFooterHint(g,font,x,y+214,380,"Only raw, unprotected cards can be sold.");
        } else {
            long age=Util.getMillis()-spin;
            boolean spinning=spin!=0 && age<1450;
            boolean settled=!spinning && !prize.isEmpty();
            drawSubPanel(g,x+32,y+50,316,78,0x9965c7);
            int offset=spinning ? (int)(27*(1-Math.pow(1-age/1450.0,2))) : 0;
            for (int i=0;i<9;i++) {
                int ix=x+58+i*34;
                ItemStack stack=new ItemStack(prizes[(i+offset)%9]);
                boolean focus=settled ? prize.is(stack.getItem()) : i==4;
                if (focus) drawSubPanel(g,ix-12,y+62,26,26,FOIL_PINK);
                g.renderItem(stack,ix-8,y+66+(spinning?(int)(Math.sin(age*.024+i)*3):0));
            }
            String caption=settled ? "Won  /  "+prize.getHoverName().getString() : spinning ? "Drawing a prize..." : "God Pack 5%   /   Duplicator 9%   /   7 more prizes";
            g.drawCenteredString(font,truncate(font,caption,300),x+190,y+108,GOLD_BRIGHT);
            row(g,mx,my,2,ModItems.GACHA_MACHINE.get(),shards<60?"Need "+(60-shards)+" more shards":"Spin   /   60 shards",!spinning&&shards>=60);
            drawFooterHint(g,font,x,y+214,380,"The reel is decided on the server.");
        }
        drawStyledButton(g,font,x+150,y+196,80,20,"Close",false,mx>=x+150&&mx<x+230&&my>=y+196&&my<y+216);
    }

    @Override protected boolean vaultClicked(double mx,double my,int button) {
        if (button!=0) return false;
        if (picker!=null) {
            if (picker.closeOnClick(mx,my,(a,b)->send(mode==FUSION?FUSE_CARDS:VENDING_SELL_CARD,a,b))) onClose();
            return true;
        }
        if (mx>=x+150&&mx<x+230&&my>=y+196&&my<y+216) {onClose();return true;}
        int shards=ClientCache.DATA.getShards();
        if (mode==VENDING) {
            if (hover(mx,my,0)&&shards>=75) send(VENDING_BUY_PACK,0,0);
            else if (hover(mx,my,1)&&shards>=400) send(VENDING_BUY_GOD,0,0);
            else if (hover(mx,my,2)) picker=new InventoryPicker(InventoryPicker.Mode.SELL);
        } else if (hover(mx,my,2)&&shards>=60&&(spin==0||Util.getMillis()-spin>=1450)) {
            spin=Util.getMillis();
            prize=ItemStack.EMPTY;
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN,1.35f));
            send(GACHA_SPIN,0,0);
        }
        return true;
    }

    @Override public void onClose() {
        if (picker!=null&&mode==VENDING) picker=null;
        else super.onClose();
    }
    @Override protected boolean vaultScrolled(double x,double y,double d) {
        if (picker!=null) picker.scroll(d);
        return true;
    }
    @Override public boolean isPauseScreen() { return false; }
}
