package com.fatgoats.tcg.data;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * Persistent server-wide FatGoats TCG configuration controlled via the Ops-only Admin Command Book!
 */
public class FatGoatsConfig extends SavedData {
    private static final String DATA_NAME = "fatgoats_admin_config";

    public boolean questsEnabled = true;
    public boolean boosterSkyShow = true;
    public boolean gradingSkyShow = true;
    public boolean questCinematic = true;
    public boolean merchantNaturalSpawn = true;
    public int shardMultiplier = 1;       // 1, 2, 3, 5
    public int foilChanceBoost = 0;       // 0, 15, 30, 50, 100 (% added)
    public int minGradeFloor = 1;         // 1, 4, 7, 9, 10
    public int dropRateMultiplier = 1;    // 0, 1, 2, 4

    public static FatGoatsConfig get(MinecraftServer server) {
        if (server == null) return new FatGoatsConfig();
        return server.overworld().getDataStorage().computeIfAbsent(FatGoatsConfig::load, FatGoatsConfig::new, DATA_NAME);
    }

    public static FatGoatsConfig load(CompoundTag tag) {
        FatGoatsConfig c = new FatGoatsConfig();
        c.loadNBT(tag);
        return c;
    }

    public void loadNBT(CompoundTag tag) {
        questsEnabled = !tag.contains("QuestsEnabled") || tag.getBoolean("QuestsEnabled");
        boosterSkyShow = !tag.contains("BoosterSkyShow") || tag.getBoolean("BoosterSkyShow");
        gradingSkyShow = !tag.contains("GradingSkyShow") || tag.getBoolean("GradingSkyShow");
        questCinematic = !tag.contains("QuestCinematic") || tag.getBoolean("QuestCinematic");
        merchantNaturalSpawn = !tag.contains("MerchantNaturalSpawn") || tag.getBoolean("MerchantNaturalSpawn");
        shardMultiplier = tag.contains("ShardMult") ? Math.max(1, tag.getInt("ShardMult")) : 1;
        foilChanceBoost = tag.contains("FoilBoost") ? Math.max(0, Math.min(100, tag.getInt("FoilBoost"))) : 0;
        minGradeFloor = tag.contains("MinGrade") ? Math.max(1, Math.min(10, tag.getInt("MinGrade"))) : 1;
        dropRateMultiplier = tag.contains("DropMult") ? Math.max(0, tag.getInt("DropMult")) : 1;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putBoolean("QuestsEnabled", questsEnabled);
        tag.putBoolean("BoosterSkyShow", boosterSkyShow);
        tag.putBoolean("GradingSkyShow", gradingSkyShow);
        tag.putBoolean("QuestCinematic", questCinematic);
        tag.putBoolean("MerchantNaturalSpawn", merchantNaturalSpawn);
        tag.putInt("ShardMult", shardMultiplier);
        tag.putInt("FoilBoost", foilChanceBoost);
        tag.putInt("MinGrade", minGradeFloor);
        tag.putInt("DropMult", dropRateMultiplier);
        return tag;
    }

    public CompoundTag toNBT() {
        return save(new CompoundTag());
    }
}
