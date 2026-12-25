package com.fatgoats.tcg.quest;

import com.fatgoats.tcg.FatGoatsMod;
import com.fatgoats.tcg.block.DuelBoundary;
import com.fatgoats.tcg.capability.CapabilityEvents;
import com.fatgoats.tcg.capability.PlayerCardDataProvider;
import com.fatgoats.tcg.data.CardDefinition;
import com.fatgoats.tcg.data.CardElement;
import com.fatgoats.tcg.data.DuelRoster;
import com.fatgoats.tcg.data.DuelRules;
import com.fatgoats.tcg.data.SummonSequence;
import com.fatgoats.tcg.data.ModCards;
import com.fatgoats.tcg.network.*;
import com.fatgoats.tcg.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * #12 Live Shrunk-Down Tabletop Card Duels (BOTH PvP AND NPC Battles!).
 *  - Right-click Duel Arena -> lists players within 10 blocks + NPC Battle (Rookie / Champion / Mythic)
 *  - PvP target receives a popup FIGHT / FLEE challenge notification
 *  - On start (PvP OR NPC!): player(s) enter 3rd person, float in magic vortex, SHRINK down to tiny size,
 *    and get pulled onto their own sides of the Duel Field Table!
 *  - NPC Battles spawn a live animated tiny 3D Rival Duelist across the table who plays cards,
 *    guards, strikes, and unleashes Ultimates with the exact same 3D animations, scoreboard & holograms!
 */
@Mod.EventBusSubscriber(modid = FatGoatsMod.MODID)
public final class PvPDuelManager {
    private static final Random RNG = new Random();
    private static final int STARTING_LP = 4000;
    private static final int SHRINK_TICKS = 48; // 2.4s float + shrink into table
    private static final int NPC_DELAY_TICKS = 28; // 1.4s pause so player sees their own attack before NPC counters!
    public static final UUID NPC_UUID = new UUID(0L, 0xF4760475L);
    private static final String[] NPC_NAMES = {"Rookie Goat", "Champion Goat", "Mythic Boss"};
    private static final float[] NPC_MULT = {0.82f, 1.05f, 1.30f};

    private record PendingChallenge(UUID challengerId, UUID targetId, BlockPos arenaPos, long expireTick) {}

    private record ExitingPlayer(UUID id, ResourceKey<Level> dim, Vec3 start, Vec3 dest, boolean winner, long startTick) {}
    private static final int EXIT_TICKS = 22; // 1.1s shoot-out arc back to origPos!
    private static final List<ExitingPlayer> EXITING = new java.util.concurrent.CopyOnWriteArrayList<>();

    private static class Duel {
        final String duelId = UUID.randomUUID().toString();
        final ResourceKey<Level> dimension;
        final BlockPos arenaPos;
        final boolean isNpc;
        final int npcDiff;
        final UUID idA, idB;
        final String nameA, nameB;
        final Vec3 origPosA, origPosB;
        final long startTick;
        final List<String> npcDeck = new ArrayList<>();

        boolean shrunkIntoTable = false;
        long npcNextActionTick = -1L;
        String cardA = "", cardB = "";
        int slotHpA = 0, slotHpB = 0;
        int lpA = STARTING_LP, lpB = STARTING_LP;
        int energyA = DuelRules.START_ENERGY, energyB = DuelRules.START_ENERGY;
        int skillCdA = 0, skillCdB = 0;
        int shieldA = 0, shieldB = 0;
        int burnA = 0, burnB = 0;
        int regenA = 0, regenB = 0;
        int curseA = 0, curseB = 0;
        int hasteA = 0, hasteB = 0;
        boolean stunA = false, stunB = false;
        boolean thornsA = false, thornsB = false;
        String lastTagA = "", lastTagB = "";
        boolean synA = false, synB = false;
        DuelRules.Weather lastWeather = DuelRules.Weather.CLEAR;
        int ultA = 0, ultB = 0;
        int koA = 0, koB = 0;
        int round = 1;
        boolean relayA, relayB;
        boolean anchored;
        boolean guardA = false, guardB = false;
        boolean defModeA = false, defModeB = false;
        int hype = 0;
        int summonSeqA = 0, summonSeqB = 0;
        long placedA = -1, placedB = -1;

        boolean summoning(long tick) {
            return SummonSequence.elapsed(Math.max(placedA,placedB),tick)<SummonSequence.READY;
        }

        void play(boolean sideA, boolean relay, long tick) {
            if(sideA) { summonSeqA++; placedA=tick; }
            else { summonSeqB++; placedB=tick; }
            animKind=relay?6:5;
            animSeq++;
            animFromA=sideA;
            animDmg=0;
        }
        boolean turnA = true;
        int animKind = 0;       // 0=none, 1=strike, 2=guard, 3=ultimate, 4=ko
        boolean animFromA = true;
        int animDmg = 0;
        int animSeq = 0;
        String lastLog = "Place a card onto your field!";

        Duel(ResourceKey<Level> dim, BlockPos pos, ServerPlayer a, ServerPlayer b, long startTick) {
            this.dimension = dim;
            this.arenaPos = pos;
            this.anchored = a.level().getBlockState(pos).getBlock() instanceof com.fatgoats.tcg.block.DuelArenaBlock;
            this.isNpc = false;
            this.npcDiff = 0;
            this.idA = a.getUUID();
            this.idB = b.getUUID();
            this.nameA = a.getScoreboardName();
            this.nameB = b.getScoreboardName();
            this.origPosA = a.position();
            this.origPosB = b.position();
            this.startTick = startTick;
        }

        Duel(ResourceKey<Level> dim, BlockPos pos, ServerPlayer a, int npcDiff, long startTick) {
            this.dimension = dim;
            this.arenaPos = pos;
            this.anchored = a.level().getBlockState(pos).getBlock() instanceof com.fatgoats.tcg.block.DuelArenaBlock;
            this.isNpc = true;
            this.npcDiff = Math.max(0, Math.min(2, npcDiff));
            this.idA = a.getUUID();
            this.idB = NPC_UUID;
            this.nameA = a.getScoreboardName();
            this.nameB = NPC_NAMES[this.npcDiff];
            this.origPosA = a.position();
            this.origPosB = tablePadPos(pos, false);
            this.startTick = startTick;
            for (int i = 0; i < 8; i++) {
                CardDefinition c = this.npcDiff >= 1 ? ModCards.randomWeighted(RNG) : ModCards.random(RNG);
                npcDeck.add(c.id());
            }
        }
    }

    private static final Map<UUID, PendingChallenge> CHALLENGES_BY_TARGET = new ConcurrentHashMap<>();
    private static final Map<UUID, Duel> BY_PLAYER = new ConcurrentHashMap<>();
    private static final Set<Duel> ACTIVE_DUELS = ConcurrentHashMap.newKeySet();

    private static List<CardDefinition> available(ServerPlayer player) {
        return DuelRoster.available(player, player.getCapability(PlayerCardDataProvider.PLAYER_CARD_DATA).orElse(null));
    }

    private static boolean ready(ServerPlayer player, ServerPlayer opponent) {
        if (!available(player).isEmpty()) return true;
        player.displayClientMessage(Component.literal("Collect a card before starting a duel.").withStyle(ChatFormatting.YELLOW), true);
        if (opponent != null) opponent.displayClientMessage(Component.literal(player.getScoreboardName() + " needs a card to duel."), true);
        return false;
    }

    private static boolean fieldFree(ServerPlayer player, BlockPos pos) {
        var field = DuelBoundary.field(pos);
        for (Duel duel : ACTIVE_DUELS) {
            if (duel.dimension.equals(player.level().dimension()) && field.intersects(DuelBoundary.field(duel.arenaPos))) {
                player.displayClientMessage(Component.literal("A duel is already using this space."), true);
                return false;
            }
        }
        return true;
    }

    public static void openLobby(ServerPlayer sp, BlockPos arenaPos) {
        if (!fieldFree(sp, arenaPos) || !ready(sp, null)) return;
        List<String> nearby = new ArrayList<>();
        for (ServerPlayer other : sp.serverLevel().players()) {
            if (other == sp) continue;
            if (other.blockPosition().distSqr(arenaPos) <= 100.0 || other.distanceToSqr(sp) <= 100.0) {
                nearby.add(other.getScoreboardName());
            }
        }
        ModNetwork.sendToPlayer(sp, new S2CDuelChallengePacket(S2CDuelChallengePacket.OPEN_LOBBY, arenaPos, "", nearby));
    }

    public static void sendChallenge(ServerPlayer challenger, BlockPos arenaPos, String targetName) {
        ServerPlayer target = challenger.server.getPlayerList().getPlayerByName(targetName);
        if (target == null || target == challenger || target.level()!=challenger.level()
                || (target.distanceToSqr(challenger)>100 && target.blockPosition().distSqr(arenaPos)>100)) {
            challenger.displayClientMessage(Component.literal("Player not found nearby: " + targetName).withStyle(ChatFormatting.RED), true);
            return;
        }
        if (BY_PLAYER.containsKey(challenger.getUUID()) || BY_PLAYER.containsKey(target.getUUID())) {
            challenger.displayClientMessage(Component.literal("One of you is already in a duel!").withStyle(ChatFormatting.YELLOW), true);
            return;
        }
        if (!fieldFree(challenger, arenaPos) || !ready(challenger, null) || !ready(target, challenger)) return;
        long expire = challenger.level().getGameTime() + 400L; // 20s to answer
        CHALLENGES_BY_TARGET.put(target.getUUID(), new PendingChallenge(challenger.getUUID(), target.getUUID(), arenaPos, expire));
        target.level().playSound(null, target.blockPosition(), SoundEvents.RAID_HORN.get(), SoundSource.PLAYERS, 0.7f, 1.35f);
        ModNetwork.sendToPlayer(target, new S2CDuelChallengePacket(
                S2CDuelChallengePacket.OPEN_CHALLENGE, arenaPos, challenger.getScoreboardName(), List.of()));
        challenger.displayClientMessage(Component.literal("✦ Challenged " + target.getScoreboardName() + "! Waiting for response...").withStyle(ChatFormatting.GOLD), true);
    }

    public static void acceptChallenge(ServerPlayer target) {
        PendingChallenge ch = CHALLENGES_BY_TARGET.remove(target.getUUID());
        if (ch == null) return;
        ServerPlayer challenger = target.server.getPlayerList().getPlayer(ch.challengerId());
        if (challenger == null) {
            target.displayClientMessage(Component.literal("Challenger is no longer online.").withStyle(ChatFormatting.RED), true);
            return;
        }
        if (target.level()!=challenger.level() || target.level().getGameTime()>ch.expireTick()
                || BY_PLAYER.containsKey(target.getUUID()) || BY_PLAYER.containsKey(challenger.getUUID())
                || !ch.arenaPos().closerToCenterThan(challenger.position(),7)
                || (target.distanceToSqr(challenger)>100 && target.blockPosition().distSqr(ch.arenaPos())>100)
                || !(target.level().getBlockState(ch.arenaPos()).getBlock() instanceof com.fatgoats.tcg.block.DuelArenaBlock)) {
            target.displayClientMessage(Component.literal("Challenge expired or table unavailable"),true);
            return;
        }
        startDuelAt(challenger, target, ch.arenaPos());
    }

    public static void fleeChallenge(ServerPlayer target) {
        PendingChallenge ch = CHALLENGES_BY_TARGET.remove(target.getUUID());
        if (ch == null) return;
        ServerPlayer challenger = target.server.getPlayerList().getPlayer(ch.challengerId());
        if (challenger != null) {
            challenger.displayClientMessage(Component.literal(target.getScoreboardName() + " fled from your duel challenge!").withStyle(ChatFormatting.YELLOW), true);
        }
        target.displayClientMessage(Component.literal("You fled from the duel challenge.").withStyle(ChatFormatting.GRAY), true);
    }

    /** Backwards-compatible shortcut for /fatgoats pvp <player> */
    public static void startDuel(ServerPlayer a, ServerPlayer b) {
        startDuelAt(a, b, a.blockPosition());
    }

    /** Starts a full Live Shrunk-Down Tabletop Duel against an AI NPC rival! */
    public static void startNpcDuel(ServerPlayer a, BlockPos arenaPos, int difficulty) {
        if (BY_PLAYER.containsKey(a.getUUID()) || !fieldFree(a, arenaPos) || !ready(a, null)) return;
        Duel d = new Duel(a.level().dimension(), arenaPos, a, difficulty, a.level().getGameTime());
        ACTIVE_DUELS.add(d);
        BY_PLAYER.put(a.getUUID(), d);

        a.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 120, 0, true, false, false));
        a.setNoGravity(true);
        a.fallDistance = 0f;
        if (a.level() instanceof ServerLevel sl) {
            sl.playSound(null, arenaPos, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, .40f, 1.25f);
            sl.sendParticles(ParticleTypes.ENCHANT, a.getX(), a.getY() + 1.0, a.getZ(), 28, 0.5, 0.6, 0.5, 0.3);
            Vec3 npcPad = tablePadPos(arenaPos, false);
            sl.sendParticles(ParticleTypes.PORTAL, npcPad.x, npcPad.y + 0.5, npcPad.z, 26, 0.35, 0.45, 0.35, 0.25);
        }
        broadcastTable(a.server, d, false);
        syncPvPHud(a.server, d, false, false);
    }

    public static void startDuelAt(ServerPlayer a, ServerPlayer b, BlockPos arenaPos) {
        if (a == b || a.level() != b.level() || BY_PLAYER.containsKey(a.getUUID()) || BY_PLAYER.containsKey(b.getUUID())) return;
        if (!fieldFree(a, arenaPos) || !ready(a, b) || !ready(b, a)) return;

        Duel d = new Duel(a.level().dimension(), arenaPos, a, b, a.level().getGameTime());
        ACTIVE_DUELS.add(d);
        BY_PLAYER.put(a.getUUID(), d);
        BY_PLAYER.put(b.getUUID(), d);

        a.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 120, 0, true, false, false));
        b.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 120, 0, true, false, false));
        a.setNoGravity(true);
        b.setNoGravity(true);
        a.fallDistance = 0f;
        b.fallDistance = 0f;

        if (a.level() instanceof ServerLevel sl) {
            sl.playSound(null, arenaPos, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, .40f, 1.25f);
            sl.sendParticles(ParticleTypes.ENCHANT, a.getX(), a.getY() + 1.0, a.getZ(), 28, 0.5, 0.6, 0.5, 0.3);
            sl.sendParticles(ParticleTypes.ENCHANT, b.getX(), b.getY() + 1.0, b.getZ(), 28, 0.5, 0.6, 0.5, 0.3);
        }
        broadcastTable(a.server, d, false);
        syncPvPHud(a.server, d, false, false);
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        MinecraftServer server = event.getServer();
        long now = server.overworld().getGameTime();

        CHALLENGES_BY_TARGET.entrySet().removeIf(e -> {
            if (now <= e.getValue().expireTick()) return false;
            ServerPlayer target = server.getPlayerList().getPlayer(e.getKey());
            ServerPlayer challenger = server.getPlayerList().getPlayer(e.getValue().challengerId());
            if (target != null) target.displayClientMessage(Component.literal("Duel challenge expired.").withStyle(ChatFormatting.GRAY), true);
            if (challenger != null) challenger.displayClientMessage(Component.literal("Your duel challenge expired.").withStyle(ChatFormatting.GRAY), true);
            return true;
        });

        // Animate ejected duelists shooting out of the Duel Field in a parabolic arc!
        if (!EXITING.isEmpty()) {
            for (ExitingPlayer ex : new ArrayList<>(EXITING)) {
                ServerLevel sl = server.getLevel(ex.dim());
                ServerPlayer p = server.getPlayerList().getPlayer(ex.id());
                if (sl == null || p == null) {
                    EXITING.remove(ex);
                    continue;
                }
                long dt = sl.getGameTime() - ex.startTick();
                if (dt >= EXIT_TICKS) {
                    EXITING.remove(ex);
                    p.setNoGravity(false);
                    p.setDeltaMovement(Vec3.ZERO);
                    p.fallDistance = 0f;
                    p.teleportTo(sl, ex.dest().x, ex.dest().y, ex.dest().z, p.getYRot(), p.getXRot());
                    if (ex.winner()) {
                        sl.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, p.getX(), p.getY() + 1.2, p.getZ(), 36, 0.7, 0.8, 0.7, 0.22);
                    } else {
                        sl.sendParticles(ParticleTypes.LARGE_SMOKE, p.getX(), p.getY() + 0.9, p.getZ(), 18, 0.5, 0.5, 0.5, 0.05);
                    }
                    continue;
                }
                double u = dt / (double) EXIT_TICKS;
                double x = ex.start().x + (ex.dest().x - ex.start().x) * u;
                double z = ex.start().z + (ex.dest().z - ex.start().z) * u;
                double baseY = ex.start().y + (ex.dest().y - ex.start().y) * u;
                double arcY = baseY + Math.sin(u * Math.PI) * 3.1; // High heroic shoot-out arc!
                p.setNoGravity(true);
                p.setDeltaMovement(Vec3.ZERO);
                p.fallDistance = 0f;
                p.teleportTo(sl, x, arcY, z, p.getYRot(), p.getXRot());
                sl.sendParticles(ex.winner() ? ParticleTypes.END_ROD : ParticleTypes.SMOKE, x, arcY + 0.5, z, 3, 0.2, 0.2, 0.2, 0.04);
            }
        }

        if (ACTIVE_DUELS.isEmpty()) return;
        for (Duel d : new ArrayList<>(ACTIVE_DUELS)) {
            ServerLevel sl = server.getLevel(d.dimension);
            ServerPlayer a = server.getPlayerList().getPlayer(d.idA);
            ServerPlayer b = d.isNpc ? null : server.getPlayerList().getPlayer(d.idB);
            if (sl == null || a == null || (!d.isNpc && b == null)) {
                if (a != null) endFor(a, b);
                else if (b != null) endFor(b, a);
                else ACTIVE_DUELS.remove(d);
                continue;
            }
            if (d.anchored && !(sl.getBlockState(d.arenaPos).getBlock() instanceof com.fatgoats.tcg.block.DuelArenaBlock)) {
                cleanupAndRestore(server, d, null);
                continue;
            }
            var field = DuelBoundary.field(d.arenaPos);
            for (var visitor : sl.getEntitiesOfClass(LivingEntity.class, field)) {
                if (visitor != a && visitor != b) DuelBoundary.keepOutside(visitor, field);
            }
            long t = sl.getGameTime() - d.startTick;

            if (!d.shrunkIntoTable) {
                if (t < SHRINK_TICKS) {
                    double lift = Math.min(1.0, t / 28.0);
                    double targetYA = d.origPosA.y + 1.85 * lift;
                    if (t > 28) {
                        double pull = (t - 28.0) / (SHRINK_TICKS - 28.0);
                        Vec3 padA = tablePadPos(d.arenaPos, true);
                        a.teleportTo(sl,
                                d.origPosA.x + (padA.x - d.origPosA.x) * pull,
                                targetYA + (padA.y - targetYA) * pull,
                                d.origPosA.z + (padA.z - d.origPosA.z) * pull, 0f, 15f);
                        if (b != null) {
                            double targetYB = d.origPosB.y + 1.85 * lift;
                            Vec3 padB = tablePadPos(d.arenaPos, false);
                            b.teleportTo(sl,
                                    d.origPosB.x + (padB.x - d.origPosB.x) * pull,
                                    targetYB + (padB.y - targetYB) * pull,
                                    d.origPosB.z + (padB.z - d.origPosB.z) * pull, 180f, 15f);
                        }
                    } else {
                        a.setDeltaMovement(0, (targetYA - a.getY()) * 0.3, 0);
                        a.hurtMarked = true;
                        if (b != null) {
                            double targetYB = d.origPosB.y + 1.85 * lift;
                            b.setDeltaMovement(0, (targetYB - b.getY()) * 0.3, 0);
                            b.hurtMarked = true;
                        }
                    }
                    a.fallDistance = 0f;
                    if (b != null) b.fallDistance = 0f;
                    if (t % 3 == 0) {
                        sl.sendParticles(ParticleTypes.END_ROD, a.getX(), a.getY() + 0.6, a.getZ(), 2, 0.35, 0.45, 0.35, 0.02);
                        if (b != null) sl.sendParticles(ParticleTypes.END_ROD, b.getX(), b.getY() + 0.6, b.getZ(), 2, 0.35, 0.45, 0.35, 0.02);
                        sl.sendParticles(ParticleTypes.PORTAL, d.arenaPos.getX() + 0.5, d.arenaPos.getY() + 1.0, d.arenaPos.getZ() + 0.5, 4, 0.6, 0.3, 0.6, 0.1);
                    }
                } else {
                    // Seat shrunk tiny duelist(s) cleanly onto the Duel Field Table!
                    d.shrunkIntoTable = true;
                    Vec3 padA = tablePadPos(d.arenaPos, true);
                    a.teleportTo(sl, padA.x, padA.y, padA.z, 0f, 8f);
                    a.refreshDimensions();
                    if (b != null) {
                        Vec3 padB = tablePadPos(d.arenaPos, false);
                        b.teleportTo(sl, padB.x, padB.y, padB.z, 180f, 8f);
                        b.refreshDimensions();
                    }
                    if (d.isNpc) {
                        summonNpcCard(d, sl);
                        d.lastLog = d.nameB + " summoned " + (ModCards.get(d.cardB) != null ? ModCards.get(d.cardB).name() : "a card") + "! Place yours!";
                    }
                    sl.playSound(null, d.arenaPos, SoundEvents.CHORUS_FRUIT_TELEPORT, SoundSource.PLAYERS, 0.9f, 1.45f);
                    broadcastTable(server, d, false);
                    syncPvPHud(server, d, true, false);
                }
            } else {
                Vec3 padA = tablePadPos(d.arenaPos, true);
                a.setNoGravity(true);
                a.setDeltaMovement(Vec3.ZERO);
                a.fallDistance = 0f;
                if (a.position().distanceToSqr(padA) > 0.0025) a.teleportTo(sl, padA.x, padA.y, padA.z, a.getYRot(), a.getXRot());
                if (b != null) {
                    Vec3 padB = tablePadPos(d.arenaPos, false);
                    b.setNoGravity(true);
                    b.setDeltaMovement(Vec3.ZERO);
                    b.fallDistance = 0f;
                    if (b.position().distanceToSqr(padB) > 0.0025) b.teleportTo(sl, padB.x, padB.y, padB.z, b.getYRot(), b.getXRot());
                }

                // Let the card settle before the sound and light appear at the actual slot.
                for(int side=0;side<2;side++) {
                    if(SummonSequence.elapsed(side==0?d.placedA:d.placedB,sl.getGameTime())!=SummonSequence.RISE) continue;
                    int sign=side==0?-1:1;
                    sl.sendParticles(ParticleTypes.END_ROD, d.arenaPos.getX()+.5+sign*SummonSequence.SLOT_X,
                            d.arenaPos.getY()+.91, d.arenaPos.getZ()+.5+sign*SummonSequence.SLOT_Z,
                            16,.23,.06,.23,.045);
                    sl.playSound(null,d.arenaPos,SoundEvents.AMETHYST_BLOCK_CHIME,SoundSource.PLAYERS,.85f,side==0?1.35f:1.15f);
                }
                // Drive scheduled NPC turn with full 3D animations!
                if (d.isNpc && !d.turnA && d.npcNextActionTick > 0 && sl.getGameTime() >= d.npcNextActionTick && !d.summoning(sl.getGameTime())) {
                    d.npcNextActionTick = -1L;
                    performNpcTurn(server, sl, d, a);
                }
            }
        }
    }

    private static void summonNpcCard(Duel d, ServerLevel sl) {
        List<CardDefinition> npcRoster = new ArrayList<>();
        for (String deckId : d.npcDeck) {
            CardDefinition c = ModCards.get(deckId);
            if (c != null) npcRoster.add(c);
        }
        if (npcRoster.isEmpty()) npcRoster.add(ModCards.randomWeighted(RNG));
        CardDefinition def = npcRoster.get(0);
        int cost = DuelRules.effectiveSummonCost(def, npcRoster, d.energyB);
        if (cost > d.energyB) {
            def = npcRoster.stream().min(java.util.Comparator.comparingInt(c -> DuelRules.summonCost(c.rarity()))).orElse(def);
            cost = DuelRules.effectiveSummonCost(def, npcRoster, d.energyB);
        }
        d.npcDeck.remove(def.id());
        d.energyB = Math.max(0, d.energyB - cost);
        d.cardB = def.id();
        d.slotHpB = Math.max(400, Math.round(def.hp() * NPC_MULT[d.npcDiff]));
        d.defModeB = false;
        d.play(false,false,sl.getGameTime());
        d.hype = Math.min(100, d.hype + 15);
        sl.playSound(null,d.arenaPos,SoundEvents.BOOK_PAGE_TURN,SoundSource.PLAYERS,.8f,.94f);
    }

    private static String statusString(Duel d, boolean a) {
        StringBuilder sb = new StringBuilder();
        int sh = a ? d.shieldA : d.shieldB;
        int brn = a ? d.burnA : d.burnB;
        int rgn = a ? d.regenA : d.regenB;
        int crs = a ? d.curseA : d.curseB;
        int hst = a ? d.hasteA : d.hasteB;
        boolean stn = a ? d.stunA : d.stunB;
        boolean thn = a ? d.thornsA : d.thornsB;
        boolean syn = a ? d.synA : d.synB;
        if (syn) sb.append("SYN ");
        if (sh > 0) sb.append("SHD:").append(sh).append(' ');
        if (brn > 0) sb.append("BRN:").append(brn).append(' ');
        if (rgn > 0) sb.append("RGN:").append(rgn).append(' ');
        if (hst > 0) sb.append("HST:").append(hst).append(' ');
        if (crs > 0) sb.append("CRS:").append(crs).append(' ');
        if (stn) sb.append("STUN ");
        if (thn) sb.append("THN ");
        return sb.toString().trim();
    }

    private static void clearDebuffs(Duel d, boolean a) {
        if (a) { d.burnA = 0; d.curseA = 0; d.stunA = false; }
        else { d.burnB = 0; d.curseB = 0; d.stunB = false; }
    }

    private static void resetStatuses(Duel d, boolean a) {
        if (a) { d.shieldA = 0; d.burnA = 0; d.regenA = 0; d.curseA = 0; d.hasteA = 0; d.stunA = false; d.thornsA = false; d.skillCdA = 0; }
        else { d.shieldB = 0; d.burnB = 0; d.regenB = 0; d.curseB = 0; d.hasteB = 0; d.stunB = false; d.thornsB = false; d.skillCdB = 0; }
    }

    private static int applyDamageToSide(Duel d, boolean targetA, int rawDmg, boolean directIfEmpty) {
        int dmg = Math.max(0, rawDmg);
        int sh = targetA ? d.shieldA : d.shieldB;
        if (sh > 0) {
            int absorbed = Math.min(sh, dmg);
            if (targetA) d.shieldA -= absorbed; else d.shieldB -= absorbed;
            dmg -= absorbed;
        }
        if (dmg <= 0) return 0;
        String cardId = targetA ? d.cardA : d.cardB;
        if (!cardId.isEmpty()) {
            if (targetA) {
                d.slotHpA = Math.max(0, d.slotHpA - dmg);
                boolean ko = d.slotHpA <= 0;
                if (ko) {
                    CardDefinition old = ModCards.get(d.cardA);
                    if (old != null) d.lastTagA = old.character();
                    d.cardA = ""; d.defModeA = false; d.synA = false; resetStatuses(d, true);
                    d.koB++; d.hype = Math.min(100, d.hype + 30);
                }
                d.lpA = Math.max(0, d.lpA - (ko ? dmg : Math.round(dmg * 0.60f)));
                return ko ? -dmg : dmg;
            } else {
                d.slotHpB = Math.max(0, d.slotHpB - dmg);
                boolean ko = d.slotHpB <= 0;
                if (ko) {
                    CardDefinition old = ModCards.get(d.cardB);
                    if (old != null) d.lastTagB = old.character();
                    d.cardB = ""; d.defModeB = false; d.synB = false; resetStatuses(d, false);
                    d.koA++; d.hype = Math.min(100, d.hype + 30);
                }
                d.lpB = Math.max(0, d.lpB - (ko ? dmg : Math.round(dmg * 0.60f)));
                return ko ? -dmg : dmg;
            }
        } else if (directIfEmpty) {
            if (targetA) d.lpA = Math.max(0, d.lpA - dmg);
            else d.lpB = Math.max(0, d.lpB - dmg);
            return dmg;
        }
        return 0;
    }

    private static void advanceTurn(MinecraftServer server, ServerLevel sl, Duel d) {
        d.turnA = !d.turnA;
        DuelRules.Weather weather = DuelRules.Weather.forRound(d.round);
        if (weather != d.lastWeather) {
            d.lastWeather = weather;
            d.lastLog = "Weather shifted: " + weather.label.toUpperCase() + "! " + weather.summary;
            sl.playSound(null, d.arenaPos, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 0.35f, 1.35f);
        }
        boolean activeA = d.turnA;
        CardDefinition activeDef = ModCards.get(activeA ? d.cardA : d.cardB);
        int bonusE = activeDef != null ? weather.bonusEnergy(activeDef.element()) : 0;
        if (activeA) {
            d.energyA = Math.min(DuelRules.MAX_ENERGY, d.energyA + DuelRules.ENERGY_PER_TURN + bonusE);
            if (d.skillCdA > 0) d.skillCdA--;
            if (d.hasteA > 0) d.hasteA--;
            if (d.curseA > 0) d.curseA--;
            if (d.burnA > 0) {
                d.burnA--;
                if (!d.cardA.isEmpty()) applyDamageToSide(d, true, 180, false);
            }
            if (activeDef != null && !d.cardA.isEmpty()) {
                int heal = (d.regenA > 0 ? 220 : 0) + weather.bonusRegen(activeDef.element());
                if (d.regenA > 0) d.regenA--;
                if (heal > 0) d.slotHpA = Math.min(activeDef.hp(), d.slotHpA + heal);
            }
        } else {
            d.energyB = Math.min(DuelRules.MAX_ENERGY, d.energyB + DuelRules.ENERGY_PER_TURN + bonusE);
            if (d.skillCdB > 0) d.skillCdB--;
            if (d.hasteB > 0) d.hasteB--;
            if (d.curseB > 0) d.curseB--;
            if (d.burnB > 0) {
                d.burnB--;
                if (!d.cardB.isEmpty()) applyDamageToSide(d, false, 180, false);
            }
            if (activeDef != null && !d.cardB.isEmpty()) {
                int heal = (d.regenB > 0 ? 220 : 0) + weather.bonusRegen(activeDef.element());
                if (d.regenB > 0) d.regenB--;
                if (heal > 0) d.slotHpB = Math.min(activeDef.hp(), d.slotHpB + heal);
            }
        }
        // Check burn-KO / win condition immediately.
        if (d.lpA <= 0 || d.lpB <= 0 || d.koA >= DuelRules.MAX_KOS || d.koB >= DuelRules.MAX_KOS) {
            boolean aWon = (d.koA >= DuelRules.MAX_KOS) || (d.lpB <= 0 && d.koB < DuelRules.MAX_KOS);
            ServerPlayer winner = aWon ? server.getPlayerList().getPlayer(d.idA) : (d.isNpc ? null : server.getPlayerList().getPlayer(d.idB));
            ServerPlayer loser = aWon ? (d.isNpc ? null : server.getPlayerList().getPlayer(d.idB)) : server.getPlayerList().getPlayer(d.idA);
            finishMatch(server, d, winner, loser);
            return;
        }
        if (d.isNpc && !d.turnA) {
            d.npcNextActionTick = sl.getGameTime() + NPC_DELAY_TICKS;
        }
    }

    private static void performNpcTurn(MinecraftServer server, ServerLevel sl, Duel d, ServerPlayer player) {
        if (d.cardB.isEmpty()) {
            summonNpcCard(d, sl);
            d.lastLog = d.nameB + " summoned " + ModCards.get(d.cardB).name() + "!";
            d.npcNextActionTick = sl.getGameTime() + SummonSequence.READY + 3;
            broadcastTable(server, d, false);
            syncPvPHud(server, d, false, false);
            return;
        }
        if (d.stunB) {
            d.stunB = false;
            d.round++;
            d.lastLog = d.nameB + " is STUNNED and skips their attack!";
            advanceTurn(server, sl, d);
            broadcastTable(server, d, false);
            syncPvPHud(server, d, false, false);
            return;
        }
        CardDefinition atkDef = ModCards.get(d.cardB);
        CardDefinition defDef = d.cardA.isEmpty() ? null : ModCards.get(d.cardA);
        if (atkDef == null) {
            advanceTurn(server, sl, d);
            broadcastTable(server, d, false);
            syncPvPHud(server, d, false, false);
            return;
        }

        d.round++;
        DuelRules.Weather weather = DuelRules.Weather.forRound(d.round);
        boolean canSkill = d.energyB >= DuelRules.SKILL_COST && d.skillCdB == 0;
        boolean doSkill = canSkill && RNG.nextFloat() < (d.npcDiff >= 1 ? 0.45f : 0.30f);
        boolean doGuard = !doSkill && d.ultB < 100 && RNG.nextFloat() < 0.16f;
        d.defModeB = doGuard || (!doSkill && d.slotHpB > 0 && d.slotHpB < 650 && RNG.nextFloat() < 0.30f);

        if (doSkill) {
            executeSkill(server, sl, d, false, d.nameB, atkDef, defDef, weather);
            if (!ACTIVE_DUELS.contains(d)) return;
        } else if (doGuard) {
            d.guardB = true;
            d.ultB = Math.min(100, d.ultB + 25);
            d.energyB = Math.min(DuelRules.MAX_ENERGY, d.energyB + DuelRules.GUARD_ENERGY_BONUS);
            d.hype = Math.min(100, d.hype + 15);
            d.animKind = 2; d.animFromA = false; d.animDmg = 0; d.animSeq++;
            d.lastLog = d.nameB + " raised Energy Guard! (+25% ULT, +20E)";
            sl.playSound(null, d.arenaPos, SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 0.9f, 1.25f);
        } else {
            executeStrike(server, sl, d, false, d.nameB, atkDef, defDef, weather, d.ultB >= 100, false);
            if (!ACTIVE_DUELS.contains(d)) return;
        }
        advanceTurn(server, sl, d);
        if (!ACTIVE_DUELS.contains(d)) return;
        broadcastTable(server, d, false);
        syncPvPHud(server, d, false, false);
    }

    private static void executeStrike(MinecraftServer server, ServerLevel sl, Duel d, boolean isA,
                                      String actorName, CardDefinition atkDef, CardDefinition defDef,
                                      DuelRules.Weather weather, boolean isUlt, boolean pierceGuard) {
        boolean hypeCrit = d.hype >= 100;
        boolean spdCrit = DuelRules.isSpeedCrit(atkDef, defDef);
        float dodge = isUlt ? 0f : DuelRules.dodgeChance(atkDef, defDef, isA ? d.hasteB > 0 : d.hasteA > 0);
        boolean dodged = RNG.nextFloat() < dodge;

        if (isUlt) {
            if (isA) d.ultA = 0; else d.ultB = 0;
        } else {
            if (isA) d.ultA = Math.min(100, d.ultA + 35);
            else d.ultB = Math.min(100, d.ultB + 35);
        }
        if (hypeCrit) d.hype = 0;
        else d.hype = Math.min(100, d.hype + (isUlt ? 35 : 20));

        int dmg = DuelRules.computeDamage(
                atkDef, defDef, weather,
                isA ? d.synA : d.synB,
                isA ? d.hasteA > 0 : d.hasteB > 0,
                isA ? d.curseA > 0 : d.curseB > 0,
                isA ? d.guardB : d.guardA,
                isA ? d.defModeB : d.defModeA,
                isUlt, hypeCrit, spdCrit, pierceGuard, d.round, RNG.nextFloat());
        if (dodged) dmg = Math.max(90, Math.round(dmg * 0.50f));
        if (isA) d.guardB = false; else d.guardA = false;

        boolean targetThorns = isA ? d.thornsB : d.thornsA;
        if (isA) d.thornsB = false; else d.thornsA = false;

        int res = applyDamageToSide(d, !isA, dmg, true);
        boolean ko = res < 0;
        int dealt = Math.abs(res);
        if (targetThorns && dealt > 0) {
            int refl = Math.round(dealt * 0.40f);
            applyDamageToSide(d, isA, refl, false);
        }

        float eff = defDef != null ? atkDef.element().matchupAgainst(defDef.element()) : 1.0f;
        String tag = (eff > 1.1f ? " SUPER!" : (eff < 0.9f ? " (resist)" : ""))
                + (spdCrit ? " SPD!" : "") + (dodged ? " DODGE" : "") + (ko ? " KO!" : "")
                + (targetThorns ? " THORNS" : "");
        d.animKind = ko ? 4 : (isUlt ? 3 : 1);
        d.animFromA = isA; d.animDmg = dmg; d.animSeq++;
        d.lastLog = actorName + (isUlt ? " ULT" : (hypeCrit ? " HYPE CRIT" : " struck")) + " " + dmg + tag;

        sl.playSound(null, d.arenaPos, isUlt ? SoundEvents.TRIDENT_HIT : SoundEvents.PLAYER_ATTACK_STRONG,
                SoundSource.PLAYERS, .48f, isUlt ? 1.15f : (eff > 1.1f ? 1.25f : 1.0f));
        sl.sendParticles(isUlt ? ParticleTypes.TOTEM_OF_UNDYING : ParticleTypes.CRIT,
                d.arenaPos.getX() + 0.5, d.arenaPos.getY() + 1.15, d.arenaPos.getZ() + 0.5,
                isUlt ? 34 : 18, 0.4, 0.3, 0.4, 0.18);

        if (d.lpA <= 0 || d.lpB <= 0 || d.koA >= DuelRules.MAX_KOS || d.koB >= DuelRules.MAX_KOS) {
            boolean aWon = (d.koA >= DuelRules.MAX_KOS) || (d.lpB <= 0 && d.koB < DuelRules.MAX_KOS);
            ServerPlayer winner = aWon ? server.getPlayerList().getPlayer(d.idA) : (d.isNpc ? null : server.getPlayerList().getPlayer(d.idB));
            ServerPlayer loser = aWon ? (d.isNpc ? null : server.getPlayerList().getPlayer(d.idB)) : server.getPlayerList().getPlayer(d.idA);
            finishMatch(server, d, winner, loser);
        }
    }

    private static void executeSkill(MinecraftServer server, ServerLevel sl, Duel d, boolean isA,
                                     String actorName, CardDefinition atkDef, CardDefinition defDef,
                                     DuelRules.Weather weather) {
        if (isA) { d.energyA -= DuelRules.SKILL_COST; d.skillCdA = DuelRules.SKILL_COOLDOWN; }
        else { d.energyB -= DuelRules.SKILL_COST; d.skillCdB = DuelRules.SKILL_COOLDOWN; }
        d.hype = Math.min(100, d.hype + 20);
        CardElement el = atkDef.element();
        DuelRules.SkillSpec spec = DuelRules.skillFor(el);

        switch (el) {
            case FIRE -> {
                if (isA) d.burnB = 3; else d.burnA = 3;
                executeStrike(server, sl, d, isA, actorName + " [" + spec.name() + "]", atkDef, defDef, weather, false, false);
            }
            case WATER -> {
                clearDebuffs(d, isA);
                if (isA) d.slotHpA = Math.min(atkDef.hp(), d.slotHpA + 520);
                else d.slotHpB = Math.min(atkDef.hp(), d.slotHpB + 520);
                d.animKind = 2; d.animFromA = isA; d.animDmg = 0; d.animSeq++;
                d.lastLog = actorName + " used Tidal Mend! +520 HP & Cleansed!";
                sl.sendParticles(ParticleTypes.SPLASH, d.arenaPos.getX() + 0.5, d.arenaPos.getY() + 1.1, d.arenaPos.getZ() + 0.5, 24, 0.4, 0.3, 0.4, 0.12);
            }
            case EARTH -> {
                if (isA) { d.shieldA += 600; d.defModeA = true; }
                else { d.shieldB += 600; d.defModeB = true; }
                d.animKind = 2; d.animFromA = isA; d.animDmg = 0; d.animSeq++;
                d.lastLog = actorName + " raised Fortress Wall! SHIELD +600!";
                sl.playSound(null, d.arenaPos, SoundEvents.ANVIL_PLACE, SoundSource.PLAYERS, 0.45f, 1.3f);
            }
            case WIND -> {
                if (isA) d.hasteA = 2; else d.hasteB = 2;
                executeStrike(server, sl, d, isA, actorName + " [Gale]", atkDef, defDef, weather, false, true);
            }
            case LIGHTNING -> {
                boolean stunned = RNG.nextFloat() < 0.38f;
                if (stunned) { if (isA) d.stunB = true; else d.stunA = true; }
                executeStrike(server, sl, d, isA, actorName + (stunned ? " [STUN!]" : " [Volt]"), atkDef, defDef, weather, false, false);
            }
            case NATURE -> {
                if (isA) { d.regenA = 3; d.lpA = Math.min(STARTING_LP, d.lpA + 350); }
                else { d.regenB = 3; d.lpB = Math.min(STARTING_LP, d.lpB + 350); }
                d.animKind = 2; d.animFromA = isA; d.animDmg = 0; d.animSeq++;
                d.lastLog = actorName + " cast Bloom Restore! +350 LP & REGEN (3t)!";
                sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, d.arenaPos.getX() + 0.5, d.arenaPos.getY() + 1.1, d.arenaPos.getZ() + 0.5, 22, 0.45, 0.35, 0.45, 0.1);
            }
            case DARK, SHADOW -> {
                int dmg = Math.max(220, Math.round(atkDef.atk() * 0.42f));
                if (isA) d.curseB = 2; else d.curseA = 2;
                int heal = Math.round(dmg * 0.40f);
                if (isA) { d.slotHpA = Math.min(atkDef.hp(), d.slotHpA + heal); d.lpA = Math.min(STARTING_LP, d.lpA + heal); }
                else { d.slotHpB = Math.min(atkDef.hp(), d.slotHpB + heal); d.lpB = Math.min(STARTING_LP, d.lpB + heal); }
                int res = applyDamageToSide(d, !isA, dmg, true);
                d.animKind = res < 0 ? 4 : 1; d.animFromA = isA; d.animDmg = dmg; d.animSeq++;
                d.lastLog = actorName + " Shadow Siphon: " + dmg + " DMG, +" + heal + " drain & CURSE!";
            }
            case ARCANE -> {
                if (isA) d.ultA = Math.min(100, d.ultA + 40);
                else d.ultB = Math.min(100, d.ultB + 40);
                d.hype = Math.min(100, d.hype + 25);
                executeStrike(server, sl, d, isA, actorName + " [Arcane +40% ULT]", atkDef, defDef, weather, false, false);
            }
            case DIVINE, CELESTIAL -> {
                clearDebuffs(d, isA);
                if (isA) { d.shieldA += 450; d.lpA = Math.min(STARTING_LP, d.lpA + 300); d.hasteA = 1; }
                else { d.shieldB += 450; d.lpB = Math.min(STARTING_LP, d.lpB + 300); d.hasteB = 1; }
                d.animKind = 2; d.animFromA = isA; d.animDmg = 0; d.animSeq++;
                d.lastLog = actorName + " cast " + spec.name() + "! Cleanse, SHIELD +450 & +300 LP!";
                sl.sendParticles(ParticleTypes.END_ROD, d.arenaPos.getX() + 0.5, d.arenaPos.getY() + 1.2, d.arenaPos.getZ() + 0.5, 24, 0.4, 0.35, 0.4, 0.12);
            }
            case CHAOS -> {
                int roll = RNG.nextInt(3);
                if (roll == 0) {
                    if (isA) d.burnB = 3; else d.burnA = 3;
                    executeStrike(server, sl, d, isA, actorName + " [CHAOS BURN!]", atkDef, defDef, weather, false, true);
                } else if (roll == 1) {
                    int steal = Math.min(30, isA ? d.energyB : d.energyA);
                    if (isA) { d.energyB -= steal; d.energyA = Math.min(DuelRules.MAX_ENERGY, d.energyA + steal); d.curseB = 2; }
                    else { d.energyA -= steal; d.energyB = Math.min(DuelRules.MAX_ENERGY, d.energyB + steal); d.curseA = 2; }
                    d.animKind = 3; d.animFromA = isA; d.animDmg = 0; d.animSeq++;
                    d.lastLog = actorName + " Wild Dice: stole " + steal + "E & CURSED rival!";
                } else {
                    if (isA) d.stunB = true; else d.stunA = true;
                    executeStrike(server, sl, d, isA, actorName + " [CHAOS STUN!]", atkDef, defDef, weather, false, false);
                }
            }
            case STEEL -> {
                if (isA) { d.thornsA = true; d.shieldA += 350; }
                else { d.thornsB = true; d.shieldB += 350; }
                d.animKind = 2; d.animFromA = isA; d.animDmg = 0; d.animSeq++;
                d.lastLog = actorName + " raised Iron Counter! THORNS + SHIELD 350!";
                sl.playSound(null, d.arenaPos, SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 0.9f, 0.85f);
            }
        }
        if (d.lpA <= 0 || d.lpB <= 0 || d.koA >= DuelRules.MAX_KOS || d.koB >= DuelRules.MAX_KOS) {
            boolean aWon = (d.koA >= DuelRules.MAX_KOS) || (d.lpB <= 0 && d.koB < DuelRules.MAX_KOS);
            ServerPlayer winner = aWon ? server.getPlayerList().getPlayer(d.idA) : (d.isNpc ? null : server.getPlayerList().getPlayer(d.idB));
            ServerPlayer loser = aWon ? (d.isNpc ? null : server.getPlayerList().getPlayer(d.idB)) : server.getPlayerList().getPlayer(d.idA);
            if (ACTIVE_DUELS.contains(d)) finishMatch(server, d, winner, loser);
        }
    }

    public static boolean isShrunkOnTable(UUID uuid) {
        Duel d = BY_PLAYER.get(uuid);
        return d != null && d.shrunkIntoTable;
    }

    @SubscribeEvent
    public static void onEntitySizeServer(EntityEvent.Size event) {
        if (event.getEntity().level().isClientSide) return;
        if (!(event.getEntity() instanceof ServerPlayer sp)) return;
        if (!isShrunkOnTable(sp.getUUID())) return;
        event.setNewSize(net.minecraft.world.entity.EntityDimensions.scalable(0.22f, 0.36f));
        event.setNewEyeHeight(0.30f);
    }

    public static Vec3 tablePadPos(BlockPos arenaPos, boolean sideA) {
        // Seated cleanly on TOP of the grand 5.2 x 6.0 Duel Field deck (y + 0.80, dz = ±2.45)!
        return new Vec3(arenaPos.getX() + 0.5, arenaPos.getY() + 0.80, arenaPos.getZ()+.5+(sideA?-SummonSequence.PAD:SummonSequence.PAD));
    }

    public static void handleAction(ServerPlayer sp, int action, String cardId) {
        Duel d = BY_PLAYER.get(sp.getUUID());
        if (d == null) return;
        boolean isA = d.idA.equals(sp.getUUID());

        if (action == C2SPvPDuelPacket.FORFEIT) {
            ServerPlayer other = d.isNpc ? null : sp.server.getPlayerList().getPlayer(isA ? d.idB : d.idA);
            endFor(sp, other);
            return;
        }
        if (!d.shrunkIntoTable) return;

        // An empty opposing slot can still be filled concurrently. Never lock forfeit.
        if(action!=C2SPvPDuelPacket.PLACE_CARD && d.summoning(sp.level().getGameTime())) return;
        boolean relay = action == C2SPvPDuelPacket.RELAY;
        if (action == C2SPvPDuelPacket.PLACE_CARD || relay) {
            CardDefinition def = ModCards.get(cardId);
            String current = isA ? d.cardA : d.cardB;
            if (def == null || current.equals(cardId)) return;
            if (relay) {
                if (!DuelRoster.canRelay(isA == d.turnA, isA ? d.ultA : d.ultB,
                        isA ? d.relayA : d.relayB, current)) return;
            } else if (!current.isEmpty()) return;
            List<CardDefinition> roster = available(sp);
            if (!roster.contains(def)) {
                sp.displayClientMessage(Component.literal("You haven't collected this card.").withStyle(ChatFormatting.RED), true);
                return;
            }
            int myEnergy = isA ? d.energyA : d.energyB;
            int cost = relay ? 0 : DuelRules.effectiveSummonCost(def, roster, myEnergy);
            if (cost > myEnergy) {
                sp.displayClientMessage(Component.literal("Need " + cost + " Energy to summon " + def.rarity().label + "!").withStyle(ChatFormatting.YELLOW), true);
                return;
            }
            String prevTag = isA ? d.lastTagA : d.lastTagB;
            boolean synergy = DuelRules.hasSynergy(prevTag, def);
            if (isA) {
                d.energyA = Math.min(DuelRules.MAX_ENERGY, d.energyA - cost + (synergy ? 15 : 0));
                d.cardA = def.id(); d.slotHpA = def.hp(); d.defModeA = false;
                d.synA = synergy; d.lastTagA = def.character(); resetStatuses(d, true);
            } else {
                d.energyB = Math.min(DuelRules.MAX_ENERGY, d.energyB - cost + (synergy ? 15 : 0));
                d.cardB = def.id(); d.slotHpB = def.hp(); d.defModeB = false;
                d.synB = synergy; d.lastTagB = def.character(); resetStatuses(d, false);
            }
            d.hype = Math.min(100, d.hype + 15);
            if (relay) {
                if (isA) { d.ultA -= 50; d.relayA = true; d.guardA = false; }
                else { d.ultB -= 50; d.relayB = true; d.guardB = false; }
                d.round++;
                if (sp.level() instanceof ServerLevel sl) advanceTurn(sp.server, sl, d);
            }
            d.play(isA, relay, sp.level().getGameTime());
            d.lastLog = sp.getScoreboardName() + (relay ? " relayed " : " summoned ") + def.name()
                    + (cost > 0 ? " (-" + cost + "E)" : "") + (synergy ? " [SYNERGY +15%!]" : "!");
            sp.level().playSound(null, d.arenaPos, SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, .8f, synergy ? 1.35f : 1.1f);
            broadcastTable(sp.server, d, false);
            syncPvPHud(sp.server, d, false, false);
            return;
        }

        if (action == C2SPvPDuelPacket.TOGGLE_MODE) {
            if (isA != d.turnA) return;
            if ((isA ? d.cardA : d.cardB).isEmpty()) return;
            boolean newDef;
            if (isA) { d.defModeA = !d.defModeA; newDef = d.defModeA; }
            else { d.defModeB = !d.defModeB; newDef = d.defModeB; }
            d.lastLog = sp.getScoreboardName() + " switched to " + (newDef ? "DEFENSE POSITION!" : "ATTACK POSITION!");
            sp.level().playSound(null, d.arenaPos, SoundEvents.ARMOR_EQUIP_GOLD, SoundSource.PLAYERS, 0.9f, newDef ? 0.9f : 1.3f);
            broadcastTable(sp.server, d, false);
            syncPvPHud(sp.server, d, false, false);
            return;
        }

        if (isA != d.turnA) return;
        boolean validAction = (action >= C2SPvPDuelPacket.ATTACK && action <= C2SPvPDuelPacket.ULTIMATE)
                || action == C2SPvPDuelPacket.SKILL;
        if (!validAction) return;
        if (action == C2SPvPDuelPacket.ULTIMATE && (isA ? d.ultA : d.ultB) < 100) return;
        if (action == C2SPvPDuelPacket.SKILL) {
            int e = isA ? d.energyA : d.energyB;
            int cd = isA ? d.skillCdA : d.skillCdB;
            if (e < DuelRules.SKILL_COST || cd > 0) {
                sp.displayClientMessage(Component.literal(cd > 0 ? "Skill cooling down (" + cd + "t)" : "Need 30 Energy for Skill!").withStyle(ChatFormatting.YELLOW), true);
                return;
            }
        }
        String myId = isA ? d.cardA : d.cardB;
        String oppId = isA ? d.cardB : d.cardA;
        if (myId.isEmpty()) {
            sp.displayClientMessage(Component.literal("Place a card onto your field first!").withStyle(ChatFormatting.YELLOW), true);
            return;
        }
        CardDefinition atkDef = ModCards.get(myId);
        CardDefinition defDef = oppId.isEmpty() ? null : ModCards.get(oppId);
        if (atkDef == null || !(sp.level() instanceof ServerLevel sl)) return;

        // If stunned, clear stun and forfeit this action cleanly!
        if (isA ? d.stunA : d.stunB) {
            if (isA) d.stunA = false; else d.stunB = false;
            d.round++;
            d.lastLog = sp.getScoreboardName() + " is STUNNED and loses their turn!";
            advanceTurn(sp.server, sl, d);
            broadcastTable(sp.server, d, false);
            syncPvPHud(sp.server, d, false, false);
            return;
        }

        d.round++;
        DuelRules.Weather weather = DuelRules.Weather.forRound(d.round);
        if (action == C2SPvPDuelPacket.GUARD) {
            if (isA) { d.guardA = true; d.ultA = Math.min(100, d.ultA + 25); d.energyA = Math.min(DuelRules.MAX_ENERGY, d.energyA + DuelRules.GUARD_ENERGY_BONUS); }
            else { d.guardB = true; d.ultB = Math.min(100, d.ultB + 25); d.energyB = Math.min(DuelRules.MAX_ENERGY, d.energyB + DuelRules.GUARD_ENERGY_BONUS); }
            d.hype = Math.min(100, d.hype + 15);
            d.animKind = 2; d.animFromA = isA; d.animDmg = 0; d.animSeq++;
            d.lastLog = sp.getScoreboardName() + " raised Energy Guard! (+25% ULT, +20E)";
            sl.playSound(null, d.arenaPos, SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 0.9f, 1.25f);
        } else if (action == C2SPvPDuelPacket.SKILL) {
            executeSkill(sp.server, sl, d, isA, sp.getScoreboardName(), atkDef, defDef, weather);
            if (!ACTIVE_DUELS.contains(d)) return;
        } else {
            boolean isUlt = (action == C2SPvPDuelPacket.ULTIMATE) && (isA ? d.ultA >= 100 : d.ultB >= 100);
            executeStrike(sp.server, sl, d, isA, sp.getScoreboardName(), atkDef, defDef, weather, isUlt, false);
            if (!ACTIVE_DUELS.contains(d)) return;
        }
        advanceTurn(sp.server, sl, d);
        if (!ACTIVE_DUELS.contains(d)) return;
        broadcastTable(sp.server, d, false);
        syncPvPHud(sp.server, d, false, false);
    }

    private static void finishMatch(MinecraftServer server, Duel d, ServerPlayer winner, ServerPlayer loser) {
        boolean aWon = d.koA >= DuelRules.MAX_KOS || (d.lpB <= 0 && d.koB < DuelRules.MAX_KOS);
        if (winner != null) aWon = winner.getUUID().equals(d.idA);
        d.lastLog = (aWon ? d.nameA : d.nameB) + " wins!";
        broadcastTable(server, d, false);
        cleanupAndRestore(server, d, winner != null ? winner.getUUID() : null);
        if (winner != null) {
            if (d.isNpc) {
                int diff = d.npcDiff;
                winner.getCapability(PlayerCardDataProvider.PLAYER_CARD_DATA).ifPresent(pd -> {
                    pd.addDuelWin();
                    int em = switch (diff) { case 1 -> 6; case 2 -> 12; default -> 3; };
                    int sh = switch (diff) { case 1 -> 60; case 2 -> 120; default -> 25; };
                    pd.addShards(sh);
                    ItemStack emStack = new ItemStack(Items.EMERALD, em);
                    if (!winner.getInventory().add(emStack)) winner.drop(emStack, false);
                    if (pd.getWinStreak() % 3 == 0 || (diff == 2 && RNG.nextDouble() < 0.35)) {
                        ItemStack pack = new ItemStack(ModItems.BOOSTER_PACK.get(), 1);
                        if (!winner.getInventory().add(pack)) winner.drop(pack, false);
                        winner.sendSystemMessage(Component.literal("✦ BONUS! Received 1 Booster Pack (" + pd.getWinStreak() + " win streak)!").withStyle(ChatFormatting.GOLD));
                    }
                    winner.sendSystemMessage(Component.literal("✦ " + NPC_NAMES[diff].toUpperCase() + " DEFEATED! +" + em + " Emeralds & +" + sh + " Goat Shards!").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
                });
            } else {
                winner.getCapability(PlayerCardDataProvider.PLAYER_CARD_DATA).ifPresent(pd -> { pd.addDuelWin(); pd.addShards(150); });
                winner.sendSystemMessage(Component.literal("✦ TABLE DUEL VICTORY! +150 Goat Shards!").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
            }
            CapabilityEvents.sync(winner);
            if (winner.level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.FIREWORK, winner.getX(), winner.getY() + 1.8, winner.getZ(), 50, 0.9, 0.9, 0.9, 0.28);
                sl.playSound(null, winner.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, .32f, 1.2f);
            }
        }
        if (loser != null) {
            loser.getCapability(PlayerCardDataProvider.PLAYER_CARD_DATA).ifPresent(pd -> {
                pd.addDuelLoss();
                if (d.isNpc) pd.addShards(10);
            });
            CapabilityEvents.sync(loser);
            loser.sendSystemMessage(Component.literal(d.isNpc
                    ? "Defeated by " + d.nameB + "! (+10 consolation Goat Shards)"
                    : "Defeated on the Duel Field! Better luck next match.").withStyle(ChatFormatting.RED));
        }
    }

    private static void endFor(ServerPlayer leaver, ServerPlayer other) {
        Duel d = BY_PLAYER.get(leaver.getUUID());
        if (d == null) return;
        cleanupAndRestore(leaver.server, d, other != null ? other.getUUID() : null);
        if (other != null) other.sendSystemMessage(Component.literal("Opponent forfeited the Duel!").withStyle(ChatFormatting.YELLOW));
    }

    private static void cleanupAndRestore(MinecraftServer server, Duel d, UUID winnerId) {
        ACTIVE_DUELS.remove(d);
        BY_PLAYER.remove(d.idA);
        if (!d.isNpc) BY_PLAYER.remove(d.idB);
        ServerLevel sl = server.getLevel(d.dimension);
        ServerPlayer a = server.getPlayerList().getPlayer(d.idA);
        ServerPlayer b = d.isNpc ? null : server.getPlayerList().getPlayer(d.idB);
        if (a != null && sl != null) {
            a.refreshDimensions();
            ModNetwork.sendToPlayer(a, new S2CSyncPvPDuelPacket(new CompoundTag(), false, true));
            ModNetwork.sendToTrackingAndSelf(a, new S2CTableDuelPacket(d.duelId, new CompoundTag(), true));
            if (d.shrunkIntoTable) {
                boolean winA = a.getUUID().equals(winnerId);
                Vec3 start = tablePadPos(d.arenaPos, true);
                ModNetwork.sendToTrackingAndSelf(a, new S2CDuelExitShowPacket(
                        a.getId(), a.getUUID().toString(), winA,
                        start.x, start.y, start.z, d.origPosA.x, d.origPosA.y, d.origPosA.z));
                EXITING.add(new ExitingPlayer(a.getUUID(), d.dimension, start, d.origPosA, winA, sl.getGameTime()));
                sl.playSound(null, a.blockPosition(), SoundEvents.FIREWORK_ROCKET_LAUNCH, SoundSource.PLAYERS, .20f, winA ? 1.25f : 0.85f);
            } else {
                a.setNoGravity(false);
                a.fallDistance = 0f;
                a.teleportTo(sl, d.origPosA.x, d.origPosA.y, d.origPosA.z, a.getYRot(), a.getXRot());
            }
        }
        if (b != null && sl != null) {
            b.refreshDimensions();
            ModNetwork.sendToPlayer(b, new S2CSyncPvPDuelPacket(new CompoundTag(), false, true));
            ModNetwork.sendToTrackingAndSelf(b, new S2CTableDuelPacket(d.duelId, new CompoundTag(), true));
            if (d.shrunkIntoTable) {
                boolean winB = b.getUUID().equals(winnerId);
                Vec3 start = tablePadPos(d.arenaPos, false);
                ModNetwork.sendToTrackingAndSelf(b, new S2CDuelExitShowPacket(
                        b.getId(), b.getUUID().toString(), winB,
                        start.x, start.y, start.z, d.origPosB.x, d.origPosB.y, d.origPosB.z));
                EXITING.add(new ExitingPlayer(b.getUUID(), d.dimension, start, d.origPosB, winB, sl.getGameTime()));
                sl.playSound(null, b.blockPosition(), SoundEvents.FIREWORK_ROCKET_LAUNCH, SoundSource.PLAYERS, .20f, winB ? 1.25f : 0.85f);
            } else {
                b.setNoGravity(false);
                b.fallDistance = 0f;
                b.teleportTo(sl, d.origPosB.x, d.origPosB.y, d.origPosB.z, b.getYRot(), b.getXRot());
            }
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            Duel d = BY_PLAYER.get(sp.getUUID());
            if (d != null) {
                ServerPlayer other = d.isNpc ? null : sp.server.getPlayerList().getPlayer(d.idA.equals(sp.getUUID()) ? d.idB : d.idA);
                endFor(sp, other);
            }
        }
    }

    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getEntity() instanceof ServerPlayer viewer && event.getTarget() instanceof ServerPlayer player) {
            if(viewer.level()!=player.level()) return;
            S2CTableDuelPacket current=trackingPacket(player);
            if(current!=null) ModNetwork.sendToPlayer(viewer,current);
        }
    }

    static S2CTableDuelPacket trackingPacket(ServerPlayer player) {
        Duel duel=BY_PLAYER.get(player.getUUID());
        if(duel==null || !player.level().dimension().equals(duel.dimension)) return null;
        return new S2CTableDuelPacket(duel.duelId,tableTag(duel,player.level().getGameTime()),false);
    }

    private static void broadcastTable(MinecraftServer server, Duel d, boolean ended) {
        ServerLevel level=server.getLevel(d.dimension);
        if(level==null) return;
        CompoundTag t = tableTag(d,level.getGameTime());
        ServerPlayer a = server.getPlayerList().getPlayer(d.idA);
        ServerPlayer b = d.isNpc ? null : server.getPlayerList().getPlayer(d.idB);
        if (a != null) ModNetwork.sendToTrackingAndSelf(a, new S2CTableDuelPacket(d.duelId, t, ended));
        if (b != null) ModNetwork.sendToTrackingAndSelf(b, new S2CTableDuelPacket(d.duelId, t, ended));
    }

    private static void syncPvPHud(MinecraftServer server, Duel d, boolean open, boolean close) {
        ServerPlayer a = server.getPlayerList().getPlayer(d.idA);
        ServerPlayer b = d.isNpc ? null : server.getPlayerList().getPlayer(d.idB);
        if (a != null) ModNetwork.sendToPlayer(a, new S2CSyncPvPDuelPacket(hudTag(d, true), open, close));
        if (b != null) ModNetwork.sendToPlayer(b, new S2CSyncPvPDuelPacket(hudTag(d, false), open, close));
    }

    private static CompoundTag tableTag(Duel d,long now) {
        CompoundTag t = new CompoundTag();
        t.putString("Dimension", d.dimension.location().toString());
        t.putInt("X", d.arenaPos.getX());
        t.putInt("Y", d.arenaPos.getY());
        t.putInt("Z", d.arenaPos.getZ());
        t.putBoolean("IsNpc", d.isNpc);
        t.putInt("NpcDiff", d.npcDiff);
        t.putString("IdA", d.idA.toString());
        t.putString("IdB", d.idB.toString());
        t.putString("NameA", d.nameA);
        t.putString("NameB", d.nameB);
        t.putBoolean("Shrunk", d.shrunkIntoTable);
        t.putString("CardA", d.cardA);
        t.putString("CardB", d.cardB);
        t.putInt("SlotHpA", d.slotHpA);
        t.putInt("SlotHpB", d.slotHpB);
        t.putInt("UltA", d.ultA);
        t.putInt("UltB", d.ultB);
        t.putInt("Turn", d.round);
        t.putInt("LpA", d.lpA);
        t.putInt("LpB", d.lpB);
        t.putInt("KoA", d.koA);
        t.putInt("KoB", d.koB);
        t.putBoolean("GuardA", d.guardA);
        t.putBoolean("GuardB", d.guardB);
        t.putBoolean("DefModeA", d.defModeA);
        t.putBoolean("DefModeB", d.defModeB);
        t.putInt("Hype", d.hype);
        t.putInt("EnergyA", d.energyA);
        t.putInt("EnergyB", d.energyB);
        t.putString("StatusA", statusString(d, true));
        t.putString("StatusB", statusString(d, false));
        t.putString("Weather", DuelRules.Weather.forRound(d.round).code);
        t.putInt("SummonAgeA",SummonSequence.elapsed(d.placedA,now));
        t.putInt("SummonAgeB",SummonSequence.elapsed(d.placedB,now));
        t.putInt("SummonSeqA", d.summonSeqA);
        t.putInt("SummonSeqB", d.summonSeqB);
        t.putBoolean("TurnA", d.turnA);
        t.putInt("AnimKind", d.animKind);
        t.putBoolean("AnimFromA", d.animFromA);
        t.putInt("AnimDmg", d.animDmg);
        t.putInt("AnimSeq", d.animSeq);
        t.putString("Log", d.lastLog);
        return t;
    }

    private static CompoundTag hudTag(Duel d, boolean forA) {
        CompoundTag t = new CompoundTag();
        t.putString("OppName", forA ? d.nameB : d.nameA);
        t.putString("MyCard", forA ? d.cardA : d.cardB);
        t.putString("OppCard", forA ? d.cardB : d.cardA);
        t.putInt("MyLp", forA ? d.lpA : d.lpB);
        t.putInt("OppLp", forA ? d.lpB : d.lpA);
        t.putInt("MySlotHp", forA ? d.slotHpA : d.slotHpB);
        t.putInt("OppSlotHp", forA ? d.slotHpB : d.slotHpA);
        t.putInt("MyKo", forA ? d.koA : d.koB);
        t.putInt("OppKo", forA ? d.koB : d.koA);
        t.putInt("MyUlt", forA ? d.ultA : d.ultB);
        t.putInt("OppUlt", forA ? d.ultB : d.ultA);
        t.putInt("MyEnergy", forA ? d.energyA : d.energyB);
        t.putInt("OppEnergy", forA ? d.energyB : d.energyA);
        t.putInt("MyCd", forA ? d.skillCdA : d.skillCdB);
        t.putInt("OppCd", forA ? d.skillCdB : d.skillCdA);
        t.putString("MyStatus", statusString(d, forA));
        t.putString("OppStatus", statusString(d, !forA));
        t.putString("Weather", DuelRules.Weather.forRound(d.round).code);
        t.putBoolean("Overtime", d.round >= DuelRules.OVERTIME_ROUND);
        t.putInt("Turn", d.round);
        t.putBoolean("RelayUsed", forA ? d.relayA : d.relayB);
        t.putBoolean("MyGuard", forA ? d.guardA : d.guardB);
        t.putBoolean("OppGuard", forA ? d.guardB : d.guardA);
        t.putBoolean("MyDefMode", forA ? d.defModeA : d.defModeB);
        t.putBoolean("OppDefMode", forA ? d.defModeB : d.defModeA);
        t.putInt("Hype", d.hype);
        t.putBoolean("MyTurn", forA == d.turnA);
        t.putString("Log", d.lastLog);
        return t;
    }

    private PvPDuelManager() {}
}
