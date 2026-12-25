package com.fatgoats.tcg.client.screen;

import com.fatgoats.tcg.data.CardHelper;
import com.fatgoats.tcg.data.CardRarity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;

import static com.fatgoats.tcg.client.screen.VaultTheme.*;

/** A modal inventory view, so opening a picker never closes a live trade. */
final class InventoryPicker {
    enum Mode { TRADE, MERCHANT, SELL, FUSE, GRADE, GOLD, DISPLAY }
    private final Mode mode;
    private final List<Integer> slots = new ArrayList<>();
    private final ItemStack[] snapshot;
    private int page, first = -1, second = -1;
    private int x, y;
    private static final int PAGE = 14;

    InventoryPicker(Mode mode) {
        this.mode = mode;
        var inv = Minecraft.getInstance().player.getInventory();
        snapshot = new ItemStack[inv.getContainerSize()];
        for (int i = 0; i < snapshot.length; i++) {
            ItemStack s = inv.getItem(i);
            if (!CardHelper.isCard(s) || CardHelper.isTrophyPhoto(s)) continue;
            if ((mode == Mode.MERCHANT || mode == Mode.SELL || mode == Mode.FUSE) && !CardHelper.canConsumeAsMaterial(s)) continue;
            if ((mode == Mode.GRADE || mode == Mode.GOLD) && CardHelper.getGrade(s) > 0) continue;
            snapshot[i] = s.copy();
            slots.add(i);
        }
    }

    private boolean valid(int i) {
        return i >= 0 && ItemStack.matches(snapshot[i], Minecraft.getInstance().player.getInventory().getItem(i));
    }

    private boolean ready() { return valid(first) && (mode != Mode.FUSE || valid(second)); }
    private int pages() { return Math.max(1, (slots.size()+PAGE-1)/PAGE); }
    void scroll(double d) { page = Math.max(0, Math.min(pages()-1, page-(int)Math.signum(d))); }
    private int left(int i) { return x+17+i%7*55; }
    private int top(int i) { return y+38+i/7*74; }
    private boolean hit(double mx, double my, int l, int t, int w, int h) {
        return mx >= l && my >= t && mx < l+w && my < t+h;
    }

    private String action() {
        return switch (mode) {
            case DISPLAY -> "Insert in display";
            case GRADE -> "Use acrylic slab";
            case GOLD -> "Use golden slab";
            case TRADE -> "Add to offer";
            case MERCHANT -> "Sell for 3 emeralds";
            case SELL -> "Sell for " + CardHelper.getDef(snapshot[first]).rarity().salvageShards *
                    (CardHelper.isFoil(snapshot[first]) ? 2 : 1) + " shards";
            case FUSE -> {
                var tiers = CardRarity.values();
                int tier = CardHelper.getDef(snapshot[first]).rarity().ordinal();
                yield "Fuse into " + (tier == tiers.length-1 ? "Secret Foil" : tiers[tier+1].label);
            }
        };
    }

    void paint(GuiGraphics g, int width, int height, int mx, int my) {
        var font = Minecraft.getInstance().font;
        x = (width-410)/2;
        y = (height-238)/2;
        drawBackdrop(g,width,height);
        drawPanel(g,x,y,410,238,0x69eddb);
        String title = switch(mode) {
            case DISPLAY -> "CHOOSE A CARD TO DISPLAY";
            case GRADE -> "ACRYLIC GRADING";
            case GOLD -> "GOLDEN GRADING";
            case TRADE -> "CHOOSE A CARD TO OFFER";
            case MERCHANT -> "SELL A RAW CARD";
            case SELL -> "SELL A RAW CARD";
            case FUSE -> "FUSION  /  SAME RARITY";
        };
        String subtitle = switch(mode) {
            case DISPLAY -> "Trophy photos stay in your inventory";
            case GRADE -> "Select a raw card";
            case GOLD -> "Guaranteed PSA 8 to 10";
            case TRADE -> "Trophy photos cannot be traded";
            case MERCHANT -> "Ungraded, unsleeved copies only";
            case SELL -> "Photos, slabs and sleeves stay safe";
            case FUSE -> "Two raw cards of the same rarity";
        };
        drawScreenHeader(g,font,x,y,410,title,subtitle,0x69eddb);
        int hover = -1;
        for (int i=0; i<PAGE && page*PAGE+i<slots.size(); i++) {
            int slot = slots.get(page*PAGE+i);
            if (!valid(slot)) continue;
            ItemStack stack = snapshot[slot];
            boolean over = hit(mx,my,left(i),top(i),46,61);
            if (over) hover = slot;
            VaultTheme.drawCardThumb(g,font,CardHelper.getDef(stack),left(i),top(i),46,61,true,
                    CardHelper.isFoil(stack),stack.getCount()>1 ? stack.getCount() : 0,CardHelper.getGrade(stack),
                    over,false,slot==first || slot==second, CardHelper.getFinish(stack));
        }
        if (slots.isEmpty()) g.drawCenteredString(font,"No eligible cards in your inventory",x+205,y+94,TEXT_MUTED);
        int info = hover >= 0 ? hover : first;
        if (info >= 0) {
            var def = CardHelper.getDef(snapshot[info]);
            String detail = def.name()+"  /  "+def.rarity().label+"  /  "+CardHelper.conditionName(CardHelper.getGrade(snapshot[info]));
            if (CardHelper.isFoil(snapshot[info])) detail += "  /  Foil";
            if (CardHelper.getSleeve(snapshot[info]) > 0) detail += "  /  " + CardHelper.sleeveName(CardHelper.getSleeve(snapshot[info]));
            g.drawCenteredString(font,truncate(font,detail,390),x+205,y+184,valid(info) ? TEXT_WHITE : TEXT_RED);
        }
        int b = y+204;
        drawStyledButton(g,font,x+13,b,22,20,"<",page>0,hit(mx,my,x+13,b,22,20));
        g.drawCenteredString(font,(page+1)+"/"+pages(),x+58,b+6,TEXT_MUTED);
        drawStyledButton(g,font,x+80,b,22,20,">",page+1<pages(),hit(mx,my,x+80,b,22,20));
        drawStyledButton(g,font,x+114,b,180,20,ready()?action():mode==Mode.FUSE?"Select a matching pair":"Select a card",ready(),ready()&&hit(mx,my,x+114,b,180,20));
        drawStyledButton(g,font,x+306,b,90,20,"Back",false,hit(mx,my,x+306,b,90,20));
    }

    boolean closeOnClick(double mx, double my, BiConsumer<Integer,Integer> submit) {
        int b = y+204;
        if (hit(mx,my,x+306,b,90,20)) return true;
        if (hit(mx,my,x+13,b,22,20)) scroll(1);
        if (hit(mx,my,x+80,b,22,20)) scroll(-1);
        if (ready() && hit(mx,my,x+114,b,180,20)) {
            submit.accept(first,second);
            return true;
        }
        for (int i=0; i<PAGE && page*PAGE+i<slots.size(); i++) {
            if (!hit(mx,my,left(i),top(i),46,61)) continue;
            int slot = slots.get(page*PAGE+i);
            if (!valid(slot)) break;
            if (first==slot) { first=second; second=-1; }
            else if (second==slot) second=-1;
            else if (mode==Mode.FUSE && valid(first) &&
                    CardHelper.getDef(snapshot[first]).rarity()==CardHelper.getDef(snapshot[slot]).rarity()) second=slot;
            else { first=slot; second=-1; }
            break;
        }
        return false;
    }
}
