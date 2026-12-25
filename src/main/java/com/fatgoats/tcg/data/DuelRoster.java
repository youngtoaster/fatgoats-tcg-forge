package com.fatgoats.tcg.data;

import com.fatgoats.tcg.capability.PlayerCardData;
import net.minecraft.world.entity.player.Player;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Physical cards (including trades) and permanent unlocks. Squad membership only affects ordering. */
public final class DuelRoster {
    private DuelRoster() {}

    /** Relay is a turn action, distinct from filling an empty slot after a knockout. */
    public static boolean canRelay(boolean myTurn, int charge, boolean used, String current) {
        return myTurn && charge >= 50 && !used && !current.isEmpty();
    }

    public static List<CardDefinition> available(Player player, PlayerCardData data) {
        Set<CardDefinition> owned = new LinkedHashSet<>();
        if (player != null) {
            var inventory = player.getInventory();
            for (int i = 0; i < inventory.getContainerSize(); i++) {
                var stack = inventory.getItem(i);
                if (CardHelper.isCard(stack) && !CardHelper.isTrophyPhoto(stack)) owned.add(CardHelper.getDef(stack));
            }
        }
        if (data != null) {
            for (String id : data.getSquad()) {
                if (data.isUnlocked(id)) owned.add(ModCards.get(id));
            }
            for (String id : data.getUnlocked()) owned.add(ModCards.get(id));
        }
        owned.remove(null);
        return List.copyOf(owned);
    }
}
