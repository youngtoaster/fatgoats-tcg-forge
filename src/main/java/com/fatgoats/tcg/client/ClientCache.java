package com.fatgoats.tcg.client;

import com.fatgoats.tcg.capability.PlayerCardData;
import com.fatgoats.tcg.data.FatGoatsConfig;

import java.util.ArrayList;
import java.util.List;

public final class ClientCache {
    public static final PlayerCardData DATA = new PlayerCardData();
    public static final FatGoatsConfig ADMIN_CONFIG = new FatGoatsConfig();
    public static List<String> ONLINE_PLAYERS = new ArrayList<>();
    public static net.minecraft.nbt.CompoundTag TRADE_STATE = new net.minecraft.nbt.CompoundTag();
    public static net.minecraft.nbt.CompoundTag PVP_STATE = new net.minecraft.nbt.CompoundTag();

    // Cinematic unlock toast state (top-right notification)
    public static String toastCardId = null;
    public static long toastStartMs = 0L;
    public static final long TOAST_DURATION_MS = 5800L;

    public static void triggerToast(String cardId) {
        toastCardId = cardId;
        toastStartMs = System.currentTimeMillis();
    }

    private ClientCache() {}
}
