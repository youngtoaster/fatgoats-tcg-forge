package com.fatgoats.tcg.quest;

import com.fatgoats.tcg.FatGoatsMod;
import com.fatgoats.tcg.capability.CapabilityEvents;
import com.fatgoats.tcg.capability.PlayerCardDataProvider;
import com.fatgoats.tcg.data.CardDefinition;
import com.fatgoats.tcg.data.CardHelper;
import com.fatgoats.tcg.data.ModCards;
import com.fatgoats.tcg.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;
import java.util.Random;

/**
 * #15 Server-Wide Shiny Card Drop Event!
 * Launches a towering glowing meteor beacon near an online player with coordinates broadcast to chat.
 * First player to reach the beam claims 1 God Pack + 1 Foil PSA 10 Card + 100 Goat Shards!
 */
@Mod.EventBusSubscriber(modid = FatGoatsMod.MODID)
public final class MeteorDropManager {
    private static final Random RNG = new Random();
    private static ResourceKey<Level> activeDim = null;
    private static BlockPos activePos = null;
    private static long expiresAtTick = 0L;
    private static long nextAutoTick = 18000L; // ~15 mins

    public static void spawnNear(ServerPlayer anchor) {
        ServerLevel sl = anchor.serverLevel();
        int dx = (RNG.nextBoolean() ? 1 : -1) * (24 + RNG.nextInt(32));
        int dz = (RNG.nextBoolean() ? 1 : -1) * (24 + RNG.nextInt(32));
        int x = anchor.blockPosition().getX() + dx;
        int z = anchor.blockPosition().getZ() + dz;
        int y = sl.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);

        activeDim = sl.dimension();
        activePos = new BlockPos(x, y, z);
        expiresAtTick = sl.getGameTime() + 6000L; // 5 minutes to claim!

        sl.playSound(null, activePos, SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, SoundSource.AMBIENT, 1.5f, 0.8f);
        sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, x + 0.5, y + 1.0, z + 0.5, 2, 0, 0, 0, 0);
        for (ServerPlayer p : sl.getServer().getPlayerList().getPlayers()) {
            p.sendSystemMessage(Component.literal("★ SHINY METEOR DROP! ").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                    .append(Component.literal("A glowing card crate landed at [" + x + ", " + y + ", " + z + "]! First to reach it claims a GOD PACK & Foil PSA 10!").withStyle(ChatFormatting.AQUA)));
        }
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        MinecraftServer server = event.getServer();
        long now = server.overworld().getGameTime();

        if (activePos == null) {
            if (now >= nextAutoTick && !server.getPlayerList().getPlayers().isEmpty()) {
                nextAutoTick = now + 18000L + RNG.nextInt(6000);
                List<ServerPlayer> online = server.getPlayerList().getPlayers();
                spawnNear(online.get(RNG.nextInt(online.size())));
            }
            return;
        }

        ServerLevel sl = server.getLevel(activeDim);
        if (sl == null || sl.getGameTime() >= expiresAtTick) {
            activePos = null;
            activeDim = null;
            return;
        }

        // Tall sparkling beacon pillar soaring 26 blocks into the sky!
        if (sl.getGameTime() % 6 == 0) {
            double px = activePos.getX() + 0.5;
            double py = activePos.getY() + 0.5;
            double pz = activePos.getZ() + 0.5;
            for (int h = 0; h < 26; h += 2) {
                sl.sendParticles(ParticleTypes.END_ROD, px, py + h, pz, 1, 0.12, 0.25, 0.12, 0.01);
            }
            sl.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, px, py + 0.8, pz, 4, 0.5, 0.4, 0.5, 0.08);
        }

        // Check if any player claimed it!
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (!p.level().dimension().equals(activeDim)) continue;
            if (p.blockPosition().distSqr(activePos) <= 12.25) { // 3.5 block radius
                claim(sl, p);
                return;
            }
        }
    }

    private static void claim(ServerLevel sl, ServerPlayer winner) {
        BlockPos pos = activePos;
        activePos = null;
        activeDim = null;

        ItemStack godPack = new ItemStack(ModItems.GOD_PACK.get(), 1);
        CardDefinition bonus = ModCards.randomWeighted(RNG);
        ItemStack psa10 = CardHelper.createStack(bonus, true, 10);
        if (!winner.getInventory().add(godPack)) winner.drop(godPack, false);
        if (!winner.getInventory().add(psa10)) winner.drop(psa10, false);

        winner.getCapability(PlayerCardDataProvider.PLAYER_CARD_DATA).ifPresent(d -> {
            d.addShards(100);
            d.unlock(bonus.id());
            d.setFoil(bonus.id());
        });
        CapabilityEvents.sync(winner);

        sl.playSound(null, pos, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1.2f, 1.15f);
        sl.sendParticles(ParticleTypes.FIREWORK, pos.getX() + 0.5, pos.getY() + 2.0, pos.getZ() + 0.5, 65, 1.2, 1.2, 1.2, 0.35);
        for (ServerPlayer p : sl.getServer().getPlayerList().getPlayers()) {
            p.sendSystemMessage(Component.literal("✦ " + winner.getScoreboardName() + " claimed the Shiny Meteor Drop! (" + bonus.name() + " FOIL PSA 10 + God Pack!)").withStyle(ChatFormatting.GOLD));
        }
    }

    private MeteorDropManager() {}
}
