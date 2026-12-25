package com.fatgoats.tcg.data;

import com.fatgoats.tcg.registry.ModItems;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/** Plan the split and consumption together so a full inventory cannot eat a card or a sleeve. */
public final class SleeveApplication {
    public static final int NO_SPACE = -1, MISSING_TOOL = -2, INVALID_CARD = -3;
    private SleeveApplication() {}

    public static int apply(Inventory inventory, int source, int color, boolean creative) {
        ItemStack raw = inventory.getItem(source);
        if (!CardHelper.isCard(raw) || CardHelper.isTrophyPhoto(raw) || CardHelper.getGrade(raw) != 0 || CardHelper.getSleeve(raw) != 0
                || color < 1 || color > 4) return INVALID_CARD;

        int tool = -1;
        if (!creative) {
            for (int i = 0; i < inventory.getContainerSize(); i++) {
                var stack = inventory.getItem(i);
                if (stack.is(ModItems.CARD_SLEEVE.get())) {
                    tool = i;
                    if (stack.getCount() == 1) break;
                }
            }
            if (tool < 0) return MISSING_TOOL;
        }

        ItemStack protectedCard = raw.copyWithCount(1);
        CardHelper.setSleeve(protectedCard, color);
        int destination = source;
        if (raw.getCount() > 1) {
            destination = inventory.getSlotWithRemainingSpace(protectedCard);
            if (destination < 0) destination = inventory.getFreeSlot();
            if (destination < 0 && tool >= 0 && inventory.getItem(tool).getCount() == 1) destination = tool;
            if (destination < 0) return NO_SPACE;
        }

        if (tool >= 0) inventory.getItem(tool).shrink(1);
        raw.shrink(1);
        if (inventory.getItem(destination).isEmpty()) inventory.setItem(destination, protectedCard);
        else inventory.getItem(destination).grow(1);
        inventory.setChanged();
        return destination;
    }
}
