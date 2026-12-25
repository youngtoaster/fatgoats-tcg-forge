package com.fatgoats.tcg.quest;

import com.fatgoats.tcg.FatGoatsMod;
import com.fatgoats.tcg.data.CardHelper;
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
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Server-side choreography for the multiplayer Suit-Wearing Fairy Grading Sky Show!
 * Holds the graded ItemStack safely until the animation flies back into the player's inventory
 * (and delivers immediately on logout so a card can NEVER be lost).
 */
@Mod.EventBusSubscriber(modid = FatGoatsMod.MODID)
public final class GradingShowManager {
    private record ActiveGrade(
            UUID ownerId,
            ResourceKey<Level> dimension,
            long startTick,
            double startX, double startY, double startZ,
            double ax, double ay, double az,
            String cardId,
            boolean foil,
            int grade,
            ItemStack reward
    ) {}

    private static final List<ActiveGrade> SHOWS = new CopyOnWriteArrayList<>();

    public static void start(ServerLevel level, ServerPlayer owner,
                             double ax, double ay, double az,
                             String cardId, boolean foil, int grade, ItemStack reward) {
        SHOWS.add(new ActiveGrade(
                owner.getUUID(), level.dimension(), level.getGameTime(),
                owner.getX(), owner.getY() + 1.35, owner.getZ(),
                ax, ay, az, cardId, foil, grade, reward
        ));
        level.playSound(null, owner.blockPosition(), SoundEvents.FIREWORK_ROCKET_LAUNCH, SoundSource.PLAYERS, 0.85f, 1.3f);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer sp)) return;
        Iterator<ActiveGrade> it = SHOWS.iterator();
        while (it.hasNext()) {
            ActiveGrade g = it.next();
            if (g.ownerId().equals(sp.getUUID())) {
                if (!sp.getInventory().add(g.reward())) sp.drop(g.reward(), false);
                SHOWS.remove(g);
            }
        }
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (!(event.level instanceof ServerLevel sl) || SHOWS.isEmpty()) return;

        long now = sl.getGameTime();
        MinecraftServer server = sl.getServer();
        Iterator<ActiveGrade> it = SHOWS.iterator();
        while (it.hasNext()) {
            ActiveGrade g = it.next();
            if (!g.dimension().equals(sl.dimension())) continue;
            long t = now - g.startTick();
            BlockPos bp = BlockPos.containing(g.ax(), g.ay(), g.az());

            // 0..21 ticks (0..1.05s): Card zooms up into sky
            if (t <= 21 && t % 2 == 0) {
                double p = t / 21.0;
                double ease = 1.0 - (1.0 - p) * (1.0 - p) * (1.0 - p);
                double cx = g.startX() + (g.ax() - g.startX()) * ease;
                double cy = g.startY() + (g.ay() - g.startY()) * ease + Math.sin(p * Math.PI) * 0.55;
                double cz = g.startZ() + (g.az() - g.startZ()) * ease;
                sl.sendParticles(ParticleTypes.END_ROD, cx, cy, cz, 2, 0.04, 0.04, 0.04, 0.01);
            }
            // Tick 22 (1.10s): SUITED FAIRY POOFS IN!
            else if (t == 22) {
                sl.playSound(null, bp, SoundEvents.CHORUS_FRUIT_TELEPORT, SoundSource.PLAYERS, 0.9f, 1.35f);
                sl.playSound(null, bp, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.9f, 1.55f);
                sl.sendParticles(ParticleTypes.POOF, g.ax() + 1.05, g.ay() + 0.15, g.az(), 18, 0.3, 0.35, 0.3, 0.04);
                sl.sendParticles(ParticleTypes.END_ROD, g.ax() + 1.05, g.ay() + 0.15, g.az(), 16, 0.25, 0.35, 0.25, 0.06);
            }
            // Ticks 38..74 (1.9..3.7s): Fairy inspects with sparkles (or dust puff on bad grades!)
            else if (t > 38 && t < 74 && t % 6 == 0) {
                if (g.grade() <= 4) {
                    sl.sendParticles(ParticleTypes.SMOKE, g.ax(), g.ay(), g.az(), 2, 0.3, 0.35, 0.3, 0.02);
                } else {
                    sl.sendParticles(ParticleTypes.ENCHANT, g.ax(), g.ay() + 0.1, g.az(), 3, 0.35, 0.4, 0.35, 0.15);
                }
            }
            // Tick 94 (4.70s): Acrylic slab clicks shut around card!
            else if (t == 94) {
                sl.playSound(null, bp, SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.PLAYERS, 0.9f, 1.35f);
                sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, g.ax(), g.ay(), g.az(), 16, 0.45, 0.55, 0.35, 0.05);
            }
            // Tick 98 (4.90s): FAIRY SLAPS IT SPINNING!
            else if (t == 98) {
                sl.playSound(null, bp, SoundEvents.PLAYER_ATTACK_KNOCKBACK, SoundSource.PLAYERS, 1.1f, 1.15f);
                sl.playSound(null, bp, SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 0.95f, 1.35f);
                sl.sendParticles(ParticleTypes.CRIT, g.ax(), g.ay(), g.az(), 22, 0.4, 0.4, 0.4, 0.22);
                sl.sendParticles(ParticleTypes.POOF, g.ax() + 0.6, g.ay(), g.az(), 14, 0.25, 0.25, 0.25, 0.08);
            }
            // Tick 144 (7.20s): Spin stops — GRADE REVEALED!
            else if (t == 144) {
                if (g.grade() == 10) {
                    sl.playSound(null, bp, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1.1f, 1.15f);
                    sl.playSound(null, bp, SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, SoundSource.PLAYERS, 1.1f, 1.1f);
                    sl.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, g.ax(), g.ay(), g.az(), 55, 0.5, 0.5, 0.5, 0.32);
                    sl.sendParticles(ParticleTypes.FIREWORK, g.ax(), g.ay(), g.az(), 40, 0.4, 0.4, 0.4, 0.28);
                } else if (g.grade() >= 8) {
                    sl.playSound(null, bp, SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.95f, 1.35f);
                    sl.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, g.ax(), g.ay(), g.az(), 26, 0.4, 0.4, 0.4, 0.16);
                } else if (g.grade() >= 5) {
                    sl.playSound(null, bp, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 0.9f, 1.0f);
                    sl.sendParticles(ParticleTypes.END_ROD, g.ax(), g.ay(), g.az(), 14, 0.35, 0.35, 0.35, 0.08);
                } else {
                    // Comical sad grade sound + puff of smoke for grades 1-4!
                    sl.playSound(null, bp, SoundEvents.VILLAGER_NO, SoundSource.PLAYERS, 1.0f, 0.85f);
                    sl.playSound(null, bp, SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.6f, 0.72f);
                    sl.sendParticles(ParticleTypes.LARGE_SMOKE, g.ax(), g.ay(), g.az(), 16, 0.4, 0.4, 0.4, 0.04);
                }
            }
            // Tick 194 (9.70s): Graded slab zooms straight back into player's inventory!
            else if (t >= 194) {
                ServerPlayer owner = server.getPlayerList().getPlayer(g.ownerId());
                if (owner != null) {
                    if (!owner.getInventory().add(g.reward())) owner.drop(g.reward(), false);
                    owner.level().playSound(null, owner.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.9f, 1.15f);
                    owner.displayClientMessage(Component.literal("✦ Graded: PSA " + g.grade() + " — "
                            + CardHelper.gradeLabel(g.grade()) + " (" + CardHelper.conditionName(g.grade()) + ")!")
                            .withStyle(s -> s.withColor(CardHelper.gradeColor(g.grade()))), true);
                } else {
                    PendingDelivery.give(server, g.ownerId(), g.reward());
                }
                SHOWS.remove(g);
            }
        }
    }

    private GradingShowManager() {}
}
