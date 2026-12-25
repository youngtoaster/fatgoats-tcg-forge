package com.fatgoats.tcg.capability;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;

import java.util.*;

public class PlayerCardData {
    private final Set<String> unlocked = new LinkedHashSet<>();
    private final Set<String> foil = new LinkedHashSet<>();
    private final Set<String> chaos = new LinkedHashSet<>();
    private final Set<String> gold = new LinkedHashSet<>();
    private final Map<String, Integer> stored = new LinkedHashMap<>();
    private final Map<String, Integer> storedFoil = new LinkedHashMap<>();
    private final List<String> squad = new ArrayList<>(); // Up to 3 cards for Tag-Team Duels!
    private final List<CompoundTag> pendingItems = new ArrayList<>();
    private int pendingShards;
    private final Set<Integer> claimedMilestones = new LinkedHashSet<>();
    private int shards;
    private int duelsWon;
    private int duelsLost;
    private int winStreak;
    private int bestStreak;
    private int packsOpened;
    private boolean crownAwarded;
    private boolean starterBookGiven;
    private String pinnedQuestId = "";

    public Set<String> getUnlocked() { return unlocked; }
    public Set<String> getFoil() { return foil; }
    public Map<String, Integer> getStored() { return stored; }
    public List<String> getSquad() { return squad; }
    public Set<Integer> getClaimedMilestones() { return claimedMilestones; }

    public boolean isUnlocked(String id) { return unlocked.contains(id); }
    public void unlock(String id) { unlocked.add(id); }
    public boolean isFoil(String id) { return foil.contains(id); }
    public void setFoil(String id) { foil.add(id); }
    public boolean isChaos(String id) { return chaos.contains(id); }
    public void setChaos(String id) { chaos.add(id); }
    public boolean isGold(String id) { return gold.contains(id); }
    public void setGold(String id) { gold.add(id); }

    public com.fatgoats.tcg.data.CardHelper.CardFinish getFinish(String id) {
        if (gold.contains(id)) return com.fatgoats.tcg.data.CardHelper.CardFinish.GOLD;
        if (chaos.contains(id)) return com.fatgoats.tcg.data.CardHelper.CardFinish.CHAOS;
        return com.fatgoats.tcg.data.CardHelper.CardFinish.NONE;
    }

    public void rememberFinish(ItemStack stack) {
        var def = com.fatgoats.tcg.data.CardHelper.getDef(stack);
        if (def == null) return;
        if (com.fatgoats.tcg.data.CardHelper.isFoil(stack)) setFoil(def.id());
        if (com.fatgoats.tcg.data.CardHelper.isChaos(stack)) setChaos(def.id());
        if (com.fatgoats.tcg.data.CardHelper.isGold(stack)) setGold(def.id());
    }

    public int getStoredCount(String id) { return stored.getOrDefault(id, 0); }
    public int getStoredFoilCount(String id) { return Math.min(getStoredCount(id), storedFoil.getOrDefault(id, 0)); }
    public int getStoredPlainCount(String id) { return Math.max(0, getStoredCount(id) - getStoredFoilCount(id)); }

    public void addStored(String id, int delta) {
        addStored(id, delta, false);
    }

    public void addStored(String id, int delta, boolean foilCopy) {
        int next = Math.max(0, getStoredCount(id) + delta);
        if (next == 0) stored.remove(id);
        else stored.put(id, next);
        if (foilCopy) {
            int foilNext = Math.max(0, getStoredFoilCount(id) + delta);
            if (foilNext == 0) storedFoil.remove(id);
            else storedFoil.put(id, Math.min(foilNext, Math.max(next, 0)));
        } else if (delta < 0) {
            int foilNow = storedFoil.getOrDefault(id, 0);
            if (foilNow > next) {
                if (next == 0) storedFoil.remove(id);
                else storedFoil.put(id, next);
            }
        }
        if (getStoredFoilCount(id) <= 0) storedFoil.remove(id);
    }

    /** Withdraw one stored copy, preferring a non-foil copy so vaulted foils stay protected.
     *  @return 1 if the withdrawn copy was foil, 0 if plain, -1 if none were stored. */
    public int withdrawStored(String id) {
        if (getStoredCount(id) <= 0) return -1;
        boolean foil = getStoredPlainCount(id) <= 0;
        addStored(id, -1, foil);
        return foil ? 1 : 0;
    }

    public void queueItem(CompoundTag stackTag) {
        if (stackTag != null && !stackTag.isEmpty()) pendingItems.add(stackTag.copy());
    }

    public void queueShards(int amount) {
        if (amount > 0) pendingShards += amount;
    }

    public List<CompoundTag> drainPendingItems() {
        List<CompoundTag> out = new ArrayList<>(pendingItems);
        pendingItems.clear();
        return out;
    }

    public int drainPendingShards() {
        int n = pendingShards;
        pendingShards = 0;
        return n;
    }

    public boolean hasPending() {
        return pendingShards > 0 || !pendingItems.isEmpty();
    }

    public int getTotalStored() {
        int sum = 0;
        for (int v : stored.values()) sum += v;
        return sum;
    }

    public boolean isInSquad(String id) { return squad.contains(id); }
    public boolean toggleSquad(String id) {
        if (squad.contains(id)) {
            squad.remove(id);
            return false;
        }
        if (squad.size() >= 3) squad.remove(0);
        squad.add(id);
        return true;
    }

    public boolean isMilestoneClaimed(int tier) { return claimedMilestones.contains(tier); }
    public void claimMilestone(int tier) { claimedMilestones.add(tier); }

    public int getShards() { return shards; }
    public void addShards(int delta) { shards = Math.max(0, shards + delta); }

    public int getDuelsWon() { return duelsWon; }
    public void addDuelWin() {
        duelsWon++;
        winStreak++;
        if (winStreak > bestStreak) bestStreak = winStreak;
    }
    public int getDuelsLost() { return duelsLost; }
    public void addDuelLoss() {
        duelsLost++;
        winStreak = 0;
    }
    public int getWinStreak() { return winStreak; }
    public int getBestStreak() { return bestStreak; }
    public int getPacksOpened() { return packsOpened; }
    public void addPackOpened() { packsOpened++; }
    public boolean isCrownAwarded() { return crownAwarded; }
    public void setCrownAwarded(boolean awarded) { this.crownAwarded = awarded; }
    public boolean isStarterBookGiven() { return starterBookGiven; }
    public void setStarterBookGiven(boolean given) { this.starterBookGiven = given; }
    public String getPinnedQuestId() { return pinnedQuestId; }
    public void setPinnedQuestId(String id) { this.pinnedQuestId = id == null ? "" : id; }

    public void reset() {
        unlocked.clear();
        foil.clear();
        chaos.clear();
        gold.clear();
        stored.clear();
        storedFoil.clear();
        squad.clear();
        claimedMilestones.clear();
        shards = 0;
        duelsWon = 0;
        duelsLost = 0;
        winStreak = 0;
        bestStreak = 0;
        packsOpened = 0;
        crownAwarded = false;
        pinnedQuestId = "";
        pendingItems.clear();
        pendingShards = 0;
    }

    public CompoundTag saveNBT() {
        CompoundTag tag = new CompoundTag();
        ListTag uList = new ListTag();
        for (String id : unlocked) uList.add(StringTag.valueOf(id));
        tag.put("Unlocked", uList);

        ListTag fList = new ListTag();
        for (String id : foil) fList.add(StringTag.valueOf(id));
        tag.put("Foil", fList);

        ListTag cList = new ListTag();
        for (String id : chaos) cList.add(StringTag.valueOf(id));
        tag.put("Chaos", cList);

        ListTag gList = new ListTag();
        for (String id : gold) gList.add(StringTag.valueOf(id));
        tag.put("Gold", gList);

        CompoundTag sTag = new CompoundTag();
        for (var e : stored.entrySet()) {
            if (e.getValue() > 0) sTag.putInt(e.getKey(), e.getValue());
        }
        tag.put("Stored", sTag);

        CompoundTag fStored = new CompoundTag();
        for (var e : storedFoil.entrySet()) {
            if (e.getValue() > 0) fStored.putInt(e.getKey(), e.getValue());
        }
        tag.put("StoredFoil", fStored);

        ListTag pending = new ListTag();
        for (CompoundTag item : pendingItems) pending.add(item.copy());
        tag.put("PendingItems", pending);
        tag.putInt("PendingShards", pendingShards);

        ListTag sqList = new ListTag();
        for (String id : squad) sqList.add(StringTag.valueOf(id));
        tag.put("Squad", sqList);

        tag.putIntArray("Milestones", claimedMilestones.stream().mapToInt(Integer::intValue).toArray());
        tag.putInt("Shards", shards);
        tag.putInt("DuelsWon", duelsWon);
        tag.putInt("DuelsLost", duelsLost);
        tag.putInt("WinStreak", winStreak);
        tag.putInt("BestStreak", bestStreak);
        tag.putInt("PacksOpened", packsOpened);
        tag.putBoolean("CrownAwarded", crownAwarded);
        tag.putBoolean("StarterBookGiven", starterBookGiven);
        tag.putString("PinnedQuest", pinnedQuestId);
        return tag;
    }

    public void loadNBT(CompoundTag tag) {
        unlocked.clear();
        ListTag uList = tag.getList("Unlocked", Tag.TAG_STRING);
        for (int i = 0; i < uList.size(); i++) unlocked.add(uList.getString(i));

        foil.clear();
        ListTag fList = tag.getList("Foil", Tag.TAG_STRING);
        for (int i = 0; i < fList.size(); i++) foil.add(fList.getString(i));

        chaos.clear();
        ListTag cList = tag.getList("Chaos", Tag.TAG_STRING);
        for (int i = 0; i < cList.size(); i++) chaos.add(cList.getString(i));

        gold.clear();
        ListTag gList = tag.getList("Gold", Tag.TAG_STRING);
        for (int i = 0; i < gList.size(); i++) gold.add(gList.getString(i));

        stored.clear();
        storedFoil.clear();
        CompoundTag sTag = tag.getCompound("Stored");
        for (String k : sTag.getAllKeys()) {
            int v = sTag.getInt(k);
            if (v > 0) stored.put(k, v);
        }
        if (tag.contains("StoredFoil")) {
            CompoundTag fTag = tag.getCompound("StoredFoil");
            for (String k : fTag.getAllKeys()) {
                int v = fTag.getInt(k);
                if (v > 0) storedFoil.put(k, Math.min(v, stored.getOrDefault(k, 0)));
            }
        } else {
            // Legacy worlds stored a single foil flag per card id. Treat existing vaulted copies as foil.
            for (String id : foil) {
                int count = stored.getOrDefault(id, 0);
                if (count > 0) storedFoil.put(id, count);
            }
        }
        pendingItems.clear();
        ListTag pending = tag.getList("PendingItems", Tag.TAG_COMPOUND);
        for (int i = 0; i < pending.size(); i++) pendingItems.add(pending.getCompound(i).copy());
        pendingShards = Math.max(0, tag.getInt("PendingShards"));

        squad.clear();
        ListTag sqList = tag.getList("Squad", Tag.TAG_STRING);
        for (int i = 0; i < sqList.size() && i < 3; i++) squad.add(sqList.getString(i));

        claimedMilestones.clear();
        for (int m : tag.getIntArray("Milestones")) claimedMilestones.add(m);

        shards = tag.getInt("Shards");
        duelsWon = tag.getInt("DuelsWon");
        duelsLost = tag.getInt("DuelsLost");
        winStreak = tag.getInt("WinStreak");
        bestStreak = tag.getInt("BestStreak");
        packsOpened = tag.getInt("PacksOpened");
        crownAwarded = tag.getBoolean("CrownAwarded");
        starterBookGiven = tag.getBoolean("StarterBookGiven");
        pinnedQuestId = tag.getString("PinnedQuest");
    }

    public void copyFrom(PlayerCardData other) {
        loadNBT(other.saveNBT());
    }
}
