package com.fatgoats.tcg.quest;

import com.fatgoats.tcg.FatGoatsMod;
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
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Server-side choreography for the Thor's Hammer Card Cracker (De-Slaber) cinematic!
 * Holds the raw ungraded card safely until the animation ends and returns it to the player's inventory
 * (immediately on disconnect so a card can NEVER be lost).
 */
@Mod.EventBusSubscriber(modid = FatGoatsMod.MODID)
public final class CrackerShowManager {
    private record ActiveCrack(
            UUID ownerId,
            ResourceKey<Level> dimension,
            long startTick,
            double baseY,
            double ax, double ay, double az,
            String cardName,
            int oldGrade,
            ItemStack rawReward
    ) {}

    private static final List<ActiveCrack> SHOWS = new CopyOnWriteArrayList<>();

    public static void start(ServerLevel level, ServerPlayer owner,
                             double ax, double ay, double az,
                             String cardName, int oldGrade, ItemStack rawReward) {
        owner.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 160, 0, true, false, false));
        SHOWS.add(new ActiveCrack(
                owner.getUUID(), level.dimension(), level.getGameTime(),
                owner.getY(), ax, ay, az, cardName, oldGrade, rawReward
        ));
        level.playSound(null, owner.blockPosition(), SoundEvents.FIREWORK_ROCKET_LAUNCH, SoundSource.PLAYERS, 0.9f, 1.3f);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer sp)) return;
        Iterator<ActiveCrack> it = SHOWS.iterator();
        while (it.hasNext()) {
            ActiveCrack c = it.next();
            if (c.ownerId().equals(sp.getUUID())) {
                if (!sp.getInventory().add(c.rawReward())) sp.drop(c.rawReward(), false);
                SHOWS.remove(c);
            }
        }
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (!(event.level instanceof ServerLevel sl) || SHOWS.isEmpty()) return;

        long now = sl.getGameTime();
        MinecraftServer server = sl.getServer();
        Iterator<ActiveCrack> it = SHOWS.iterator();
        while (it.hasNext()) {
            ActiveCrack c = it.next();
            if (!c.dimension().equals(sl.dimension())) continue;
            long t = now - c.startTick();
            ServerPlayer owner = server.getPlayerList().getPlayer(c.ownerId());
            BlockPos bp = BlockPos.containing(c.ax(), c.ay(), c.az());

            // 1. Gently lift player right up beside the floating slab so Thor's Hammer connects directly! (ticks 10..50)
            if (owner != null && t >= 10 && t < 50) {
                owner.fallDistance = 0.0f;
                double targetY = c.baseY() + (t < 30 ? 1.15 * ((t - 10) / 20.0) : 1.15 + Math.sin(t * 0.25) * 0.08);
                double dy = (targetY - owner.getY()) * 0.32;
                owner.setDeltaMovement(owner.getDeltaMovement().x * 0.4, Math.max(-0.1, Math.min(0.45, dy)), owner.getDeltaMovement().z * 0.4);
                owner.hurtMarked = true;
                owner.hasImpulse = true;
            }
            // Trigger player's actual right-arm swing right as hammer bashes into the slab!
            if (owner != null && t == 46) {
                owner.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true);
            }

            // Storm charge sparks & rising hum!
            if (t >= 20 && t < 50 && t % 2 == 0) {
                sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, c.ax(), c.ay() + 1.2, c.az(), 5, 0.85, 0.9, 0.85, 0.06);
                sl.sendParticles(ParticleTypes.ENCHANT, c.ax(), c.ay(), c.az(), 4, 0.7, 0.7, 0.7, 0.2);
                if (t == 24) {
                    sl.playSound(null, bp, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.9f, 1.35f);
                } else if (t == 38) {
                    sl.playSound(null, bp, SoundEvents.TRIDENT_RETURN, SoundSource.PLAYERS, 1.0f, 0.85f);
                }
            }

            // Tick 50 (2.50s): THOR'S HAMMER SLAMS + LIGHTNING STRIKES + GLASS SHATTERS!
            if (t == 50) {
                LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(sl);
                if (bolt != null) {
                    bolt.moveTo(c.ax(), c.ay() - 0.5, c.az());
                    bolt.setVisualOnly(true);
                    sl.addFreshEntity(bolt);
                }
                sl.playSound(null, bp, SoundEvents.TRIDENT_THUNDER, SoundSource.PLAYERS, 1.4f, 1.05f);
                sl.playSound(null, bp, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 1.1f, 1.15f);
                sl.playSound(null, bp, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.4f, 1.05f);
                sl.playSound(null, bp, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.2f, 0.82f);
                sl.playSound(null, bp, SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.95f, 1.25f);

                sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, c.ax(), c.ay(), c.az(), 1, 0, 0, 0, 0);
                sl.sendParticles(ParticleTypes.FLASH, c.ax(), c.ay(), c.az(), 2, 0.1, 0.1, 0.1, 0);
                sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, c.ax(), c.ay(), c.az(), 60, 0.5, 0.5, 0.5, 0.45);
                sl.sendParticles(ParticleTypes.CRIT, c.ax(), c.ay(), c.az(), 40, 0.45, 0.45, 0.45, 0.35);
                sl.sendParticles(ParticleTypes.END_ROD, c.ax(), c.ay(), c.az(), 30, 0.4, 0.4, 0.4, 0.25);

                // Drop player cleanly onto ground with slam impulse!
                if (owner != null) {
                    owner.setDeltaMovement(owner.getDeltaMovement().x * 0.5, -0.55, owner.getDeltaMovement().z * 0.5);
                    owner.hurtMarked = true;
                    owner.hasImpulse = true;
                }
            }

            // Tick 94 (4.70s): Back to first person chime
            if (t == 94) {
                sl.playSound(null, bp, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.9f, 1.35f);
            }

            // Tick 124 (6.20s): Deliver freed raw card back into player's inventory!
            if (t >= 124) {
                if (owner != null) {
                    if (!owner.getInventory().add(c.rawReward())) owner.drop(c.rawReward(), false);
                    owner.level().playSound(null, owner.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.95f, 1.2f);
                    owner.displayClientMessage(Component.literal("✦ SHATTERED PSA " + c.oldGrade() + " slab! "
                            + c.cardName() + " is raw & ready to re-grade!").withStyle(ChatFormatting.YELLOW), true);
                } else {
                    PendingDelivery.give(server, c.ownerId(), c.rawReward());
                }
                SHOWS.remove(c);
            }
        }
    }

    private CrackerShowManager() {}
}
