package com.fatgoats.tcg.network;

import com.fatgoats.tcg.capability.CapabilityEvents;
import com.fatgoats.tcg.capability.PlayerCardDataProvider;
import com.fatgoats.tcg.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.network.NetworkEvent;

import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

public record C2SDuelFinishPacket(boolean won, int difficulty) {
    private static final Random RNG = new Random();
    private static final Map<UUID, Long> LAST_FINISH_MS = new ConcurrentHashMap<>();

    public static void encode(C2SDuelFinishPacket pkt, FriendlyByteBuf buf) {
        buf.writeBoolean(pkt.won);
        buf.writeVarInt(pkt.difficulty);
    }

    public static C2SDuelFinishPacket decode(FriendlyByteBuf buf) {
        return new C2SDuelFinishPacket(buf.readBoolean(), buf.readVarInt());
    }

    public static void handle(C2SDuelFinishPacket pkt, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer sp = ctx.get().getSender();
            if (sp == null) return;

            // Server-side anti-spam cooldown (minimum 2.5s between completed duels)
            long now = System.currentTimeMillis();
            long last = LAST_FINISH_MS.getOrDefault(sp.getUUID(), 0L);
            if (now - last < 2500L) return;
            LAST_FINISH_MS.put(sp.getUUID(), now);

            int diff = Math.max(0, Math.min(2, pkt.difficulty));
            sp.getCapability(PlayerCardDataProvider.PLAYER_CARD_DATA).ifPresent(data -> {
                if (pkt.won) {
                    data.addDuelWin();
                    int emeralds = switch (diff) { case 1 -> 6; case 2 -> 12; default -> 3; };
                    int shards = switch (diff) { case 1 -> 60; case 2 -> 120; default -> 25; };
                    data.addShards(shards);
                    ItemStack emStack = new ItemStack(Items.EMERALD, emeralds);
                    if (!sp.getInventory().add(emStack)) sp.drop(emStack, false);

                    if (data.getWinStreak() % 3 == 0 || (diff == 2 && RNG.nextDouble() < 0.35)) {
                        ItemStack pack = new ItemStack(ModItems.BOOSTER_PACK.get(), 1);
                        if (!sp.getInventory().add(pack)) sp.drop(pack, false);
                        sp.sendSystemMessage(Component.literal("✦ BONUS! Received 1 Booster Pack (" + data.getWinStreak() + " win streak)!").withStyle(ChatFormatting.GOLD));
                    }
                    sp.level().playSound(null, sp.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.7f, 1.15f);
                } else {
                    data.addDuelLoss();
                    data.addShards(10);
                    sp.level().playSound(null, sp.blockPosition(), SoundEvents.VILLAGER_NO, SoundSource.PLAYERS, 0.7f, 0.9f);
                }
                CapabilityEvents.sync(sp);
            });
        });
        ctx.get().setPacketHandled(true);
    }
}
