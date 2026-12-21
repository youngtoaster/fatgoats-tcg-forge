package com.fatgoats.tcg.capability;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;

import java.util.*;

public class PlayerCardData {
    private final Set<String> unlocked = new LinkedHashSet<>();
    private final Set<String> foil = new LinkedHashSet<>();
    private final Map<String, Integer> stored = new LinkedHashMap<>();
    private final List<String> squad = new ArrayList<>(); // Up to 3 cards for Tag-Team Duels!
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

    public int getStoredCount(String id) { return stored.getOrDefault(id, 0); }
    public void addStored(String id, int delta) {
        int next = Math.max(0, getStoredCount(id) + delta);
        if (next == 0) stored.remove(id);
        else stored.put(id, next);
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
        stored.clear();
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
    }

    public CompoundTag saveNBT() {
        CompoundTag tag = new CompoundTag();
        ListTag uList = new ListTag();
        for (String id : unlocked) uList.add(StringTag.valueOf(id));
        tag.put("Unlocked", uList);

        ListTag fList = new ListTag();
        for (String id : foil) fList.add(StringTag.valueOf(id));
        tag.put("Foil", fList);

        CompoundTag sTag = new CompoundTag();
        for (var e : stored.entrySet()) {
            if (e.getValue() > 0) sTag.putInt(e.getKey(), e.getValue());
        }
        tag.put("Stored", sTag);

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

        stored.clear();
        CompoundTag sTag = tag.getCompound("Stored");
        for (String k : sTag.getAllKeys()) {
            int v = sTag.getInt(k);
            if (v > 0) stored.put(k, v);
        }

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
