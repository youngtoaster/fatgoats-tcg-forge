package com.fatgoats.tcg.quest;

import com.fatgoats.tcg.FatGoatsMod;
import com.fatgoats.tcg.data.CardDefinition;
import com.fatgoats.tcg.data.CardRarity;
import com.fatgoats.tcg.data.ModCards;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Iterator;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Server-side choreography for the multiplayer sky Booster Pack explosion showcase.
 * Emits purely visual particles & spatial sounds visible to everyone nearby (zero damage!).
 */
@Mod.EventBusSubscriber(modid = FatGoatsMod.MODID)
public final class BoosterShowManager {
    private record ActiveShow(
            ResourceKey<Level> dimension,
            long startTick,
            double startX, double startY, double startZ,
            double ax, double ay, double az,
            float yawDeg,
            String id0, boolean foil0,
            String id1, boolean foil1,
            String id2, boolean foil2
    ) {}

    private static final List<ActiveShow> SHOWS = new CopyOnWriteArrayList<>();

    public static void start(ServerLevel level, double sx, double sy, double sz,
                             double ax, double ay, double az, float yawDeg,
                             String[] ids, boolean[] foils) {
        SHOWS.add(new ActiveShow(level.dimension(), level.getGameTime(),
                sx, sy, sz, ax, ay, az, yawDeg,
                ids[0], foils[0], ids[1], foils[1], ids[2], foils[2]));
        level.playSound(null, BlockPos.containing(sx, sy, sz), SoundEvents.FIREWORK_ROCKET_LAUNCH, SoundSource.PLAYERS, 1.0f, 1.15f);
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (!(event.level instanceof ServerLevel sl)) return;
        if (SHOWS.isEmpty()) return;

        long now = sl.getGameTime();
        Iterator<ActiveShow> it = SHOWS.iterator();
        while (it.hasNext()) {
            ActiveShow s = it.next();
            if (!s.dimension().equals(sl.dimension())) continue;
            long t = now - s.startTick();

            if (t >= 188) {
                SHOWS.remove(s);
                continue;
            }

            // Phase 0: Ascending launch spark trail (0..21 ticks = 0..1.05s)
            if (t <= 21) {
                double p = t / 21.0;
                double ease = 1.0 - (1.0 - p) * (1.0 - p) * (1.0 - p);
                double cx = s.startX() + (s.ax() - s.startX()) * ease;
                double cz = s.startZ() + (s.az() - s.startZ()) * ease;
                double cy = s.startY() + (s.ay() - s.startY()) * ease + Math.sin(p * Math.PI) * 0.9;
                sl.sendParticles(ParticleTypes.FIREWORK, cx, cy, cz, 3, 0.08, 0.08, 0.08, 0.02);
                sl.sendParticles(ParticleTypes.END_ROD, cx, cy, cz, 1, 0.04, 0.04, 0.04, 0.01);
            }
            // Phase 1: Charge wobble & spiraling ring (22..37 ticks = 1.1..1.85s)
            else if (t < 38) {
                double ang = t * 0.75;
                double r = 1.65 - ((t - 22) / 16.0) * 1.1;
                sl.sendParticles(ParticleTypes.END_ROD, s.ax() + Math.cos(ang) * r, s.ay(), s.az() + Math.sin(ang) * r, 2, 0.03, 0.08, 0.03, 0.0);
                sl.sendParticles(ParticleTypes.ENCHANT, s.ax(), s.ay(), s.az(), 4, 0.55, 0.55, 0.55, 0.25);
                if (t == 22) {
                    sl.playSound(null, BlockPos.containing(s.ax(), s.ay(), s.az()), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.85f, 1.35f);
                } else if (t == 32) {
                    sl.playSound(null, BlockPos.containing(s.ax(), s.ay(), s.az()), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0f, 1.5f);
                }
            }
            // Phase 2: HUGE VISUAL EXPLOSION (tick 38 = 1.90s)! Zero block/entity damage!
            else if (t == 38) {
                BlockPos bp = BlockPos.containing(s.ax(), s.ay(), s.az());
                sl.playSound(null, bp, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 1.05f, 1.08f);
                sl.playSound(null, bp, SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, SoundSource.PLAYERS, 1.25f, 0.95f);
                sl.playSound(null, bp, SoundEvents.FIREWORK_ROCKET_TWINKLE, SoundSource.PLAYERS, 1.15f, 1.05f);
                sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, s.ax(), s.ay(), s.az(), 1, 0, 0, 0, 0);
                sl.sendParticles(ParticleTypes.FLASH, s.ax(), s.ay(), s.az(), 2, 0.2, 0.2, 0.2, 0);
                sl.sendParticles(ParticleTypes.FIREWORK, s.ax(), s.ay(), s.az(), 65, 0.45, 0.45, 0.45, 0.42);
                sl.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, s.ax(), s.ay(), s.az(), 48, 0.4, 0.4, 0.4, 0.36);
                sl.sendParticles(ParticleTypes.END_ROD, s.ax(), s.ay(), s.az(), 32, 0.3, 0.3, 0.3, 0.28);
            }
            // Phase 3: Sequential card reveals (ticks 54, 74, 96 = 2.7s, 3.7s, 4.8s)
            else if (t == 54) {
                revealBurst(sl, s, -1.95, 0.0, s.id0(), s.foil0());
            } else if (t == 74) {
                revealBurst(sl, s, 0.0, 0.35, s.id1(), s.foil1());
            } else if (t == 96) {
                // Slot 3 (guaranteed Ultra Rare+) gets extra huge finale burst!
                revealBurst(sl, s, 1.95, 0.0, s.id2(), s.foil2());
                BlockPos bp = BlockPos.containing(s.ax(), s.ay(), s.az());
                sl.playSound(null, bp, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.9f, 1.18f);
                sl.playSound(null, bp, SoundEvents.FIREWORK_ROCKET_TWINKLE_FAR, SoundSource.PLAYERS, 1.0f, 1.2f);
            }
            // Subtle ambient sparkles while cards hover in the sky
            else if (t > 54 && t < 176 && t % 5 == 0) {
                sl.sendParticles(ParticleTypes.END_ROD, s.ax(), s.ay(), s.az(), 2, 2.2, 0.9, 0.4, 0.01);
            }
        }
    }

    private static void revealBurst(ServerLevel sl, ActiveShow s, double localX, double localY, String cardId, boolean foil) {
        // Compute world offset matching BoosterSkyRenderer right vector
        double rad = Math.toRadians(s.yawDeg());
        double rx = -Math.cos(rad);
        double rz = -Math.sin(rad);
        double cx = s.ax() + rx * localX;
        double cy = s.ay() + localY;
        double cz = s.az() + rz * localX;

        CardDefinition def = ModCards.get(cardId);
        boolean big = foil || (def != null && (def.rarity() == CardRarity.LEGENDARY || def.rarity() == CardRarity.MYTHIC_RARE || def.rarity() == CardRarity.SECRET_RARE));
        BlockPos bp = BlockPos.containing(cx, cy, cz);
        sl.playSound(null, bp, big ? SoundEvents.PLAYER_LEVELUP : SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 0.95f, big ? 1.35f : 1.25f);
        sl.playSound(null, bp, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 0.9f, big ? 1.45f : 1.15f);
        sl.sendParticles(big ? ParticleTypes.TOTEM_OF_UNDYING : ParticleTypes.FIREWORK, cx, cy, cz, big ? 36 : 20, 0.35, 0.45, 0.35, 0.16);
        sl.sendParticles(ParticleTypes.END_ROD, cx, cy, cz, 12, 0.3, 0.4, 0.3, 0.08);
    }

    private BoosterShowManager() {}
}
