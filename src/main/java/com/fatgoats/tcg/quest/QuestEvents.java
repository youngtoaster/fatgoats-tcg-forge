package com.fatgoats.tcg.quest;

import com.fatgoats.tcg.FatGoatsMod;
import com.fatgoats.tcg.capability.CapabilityEvents;
import com.fatgoats.tcg.capability.PlayerCardData;
import com.fatgoats.tcg.capability.PlayerCardDataProvider;
import com.fatgoats.tcg.data.CardDefinition;
import com.fatgoats.tcg.data.CardHelper;
import com.fatgoats.tcg.data.CardRelicEffects;
import com.fatgoats.tcg.data.FatGoatsConfig;
import com.fatgoats.tcg.data.ModCards;
import com.fatgoats.tcg.entity.CardMerchantEntity;
import com.fatgoats.tcg.network.ModNetwork;
import com.fatgoats.tcg.network.S2CUnlockToastPacket;
import com.fatgoats.tcg.registry.ModEntities;
import com.fatgoats.tcg.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.ElderGuardian;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashSet;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Mod.EventBusSubscriber(modid = FatGoatsMod.MODID)
public class QuestEvents {
    private static final Random RNG = new Random();

    // Server-side cinematic levitation state per player (6.2s / 124 ticks total)
    private record CinematicState(long startTick, double baseY, String cardId) {}
    private static final Map<UUID, CinematicState> ACTIVE_CINEMATICS = new ConcurrentHashMap<>();
    private static final int LEVITATION_END_TICKS = 84;   // 4.2s floating + 3 orbits
    private static final int TOTAL_ANIM_TICKS = 124;      // 6.2s total

    public static void cancelCinematic(UUID uuid) {
        ACTIVE_CINEMATICS.remove(uuid);
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (!(event.player instanceof ServerPlayer sp)) return;

        // 0. Drive magical quest-unlock levitation & server-side swirling particle helix!
        CinematicState cin = ACTIVE_CINEMATICS.get(sp.getUUID());
        if (cin != null) {
            long elapsed = sp.level().getGameTime() - cin.startTick();
            if (elapsed >= TOTAL_ANIM_TICKS) {
                ACTIVE_CINEMATICS.remove(sp.getUUID());
            } else if (sp.level() instanceof ServerLevel sl) {
                sp.fallDistance = 0.0f;
                if (elapsed < LEVITATION_END_TICKS) {
                    // Gently lift & hover ~1.65 blocks above ground with smooth spring curve
                    double targetY = cin.baseY() + (elapsed < 22 ? 1.65 * (elapsed / 22.0) : 1.65 + Math.sin(elapsed * 0.14) * 0.16);
                    double dy = (targetY - sp.getY()) * 0.28;
                    double vx = sp.getDeltaMovement().x * 0.55;
                    double vz = sp.getDeltaMovement().z * 0.55;
                    sp.setDeltaMovement(vx, Math.max(-0.15, Math.min(0.45, dy)), vz);
                    sp.hurtMarked = true;
                    sp.hasImpulse = true;

                    // Choreographed sound cues
                    if (elapsed == 10) {
                        sl.playSound(null, sp.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.9f, 1.35f);
                    } else if (elapsed == 24) {
                        sl.playSound(null, sp.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 0.7f, 1.25f);
                    } else if (elapsed == 50) {
                        sl.playSound(null, sp.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 0.85f, 1.5f);
                    }

                    // Swirling golden/arcane particles visible to everyone nearby!
                    double ang = (elapsed - 14) * 0.30;
                    double r = 1.45;
                    double ox = sp.getX() + Math.cos(ang) * r;
                    double oz = sp.getZ() + Math.sin(ang) * r;
                    double oy = sp.getY() + 1.05 + Math.sin(ang * 2.0) * 0.32;
                    sl.sendParticles(ParticleTypes.END_ROD, ox, oy, oz, 1, 0.04, 0.04, 0.04, 0.01);
                    sl.sendParticles(ParticleTypes.ENCHANT, sp.getX(), sp.getY() + 0.9, sp.getZ(), 2, 0.75, 0.65, 0.75, 0.2);
                    if (elapsed % 3 == 0) {
                        sl.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, ox, oy, oz, 1, 0.08, 0.08, 0.08, 0.03);
                    }
                    // Rising ring beneath feet
                    if (elapsed % 2 == 0) {
                        double ba = elapsed * 0.6;
                        sl.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                                sp.getX() + Math.cos(ba) * 0.85,
                                sp.getY() + 0.1,
                                sp.getZ() + Math.sin(ba) * 0.85,
                                1, 0.02, 0.02, 0.02, 0.0);
                    }
                } else if (elapsed == LEVITATION_END_TICKS) {
                    // Hand catch swoop chime!
                    sl.playSound(null, sp.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.7f, 1.35f);
                    sl.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, sp.getX(), sp.getY() + 1.2, sp.getZ(), 22, 0.45, 0.45, 0.45, 0.10);
                } else if (elapsed == 106) {
                    // Absorb into inventory chime!
                    sl.playSound(null, sp.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.85f, 1.2f);
                }
            }
        }

        // 1. Apply active relic powers ONLY when holding an Elemental Relic Staff with a socketed card!
        if (sp.tickCount % 15 == 0) {
            ItemStack main = sp.getMainHandItem();
            ItemStack off = sp.getOffhandItem();
            if (main.getItem() instanceof com.fatgoats.tcg.item.RelicStaffItem) {
                CardDefinition def = com.fatgoats.tcg.item.RelicStaffItem.getSocketedDef(main);
                if (def != null) CardRelicEffects.apply(sp, def);
            }
            if (off.getItem() instanceof com.fatgoats.tcg.item.RelicStaffItem) {
                CardDefinition def = com.fatgoats.tcg.item.RelicStaffItem.getSocketedDef(off);
                if (def != null) CardRelicEffects.apply(sp, def);
            }
        }

        // 2. Rare natural Wandering Card Merchant encounter (respects Admin setting!)
        if (sp.tickCount % 6000 == 3000 && FatGoatsConfig.get(sp.server).merchantNaturalSpawn && RNG.nextDouble() < 0.22 && sp.level() instanceof ServerLevel sl) {
            AABB near = sp.getBoundingBox().inflate(48.0);
            if (sl.getEntitiesOfClass(CardMerchantEntity.class, near).isEmpty()) {
                double ang = RNG.nextDouble() * Math.PI * 2;
                double dist = 10 + RNG.nextDouble() * 8;
                CardMerchantEntity m = ModEntities.CARD_MERCHANT.get().create(sl);
                if (m != null) {
                    int mx = (int) Math.floor(sp.getX() + Math.cos(ang) * dist);
                    int mz = (int) Math.floor(sp.getZ() + Math.sin(ang) * dist);
                    var ground = sl.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                            new net.minecraft.core.BlockPos(mx, 0, mz));
                    if (sl.getBlockState(ground.below()).isSolid() && sl.getBlockState(ground).isAir()) {
                        m.moveTo(ground.getX() + 0.5, ground.getY(), ground.getZ() + 0.5, RNG.nextFloat() * 360f, 0);
                        sl.addFreshEntity(m);
                        sp.sendSystemMessage(Component.literal("✦ A Wandering Card Merchant has appeared nearby!").withStyle(ChatFormatting.GOLD));
                    }
                }
            }
        }

        // 3. Check quests every 20 ticks (1 second; respects Admin questsEnabled!)
        if (sp.tickCount % 20 != 0) return;
        if (!FatGoatsConfig.get(sp.server).questsEnabled) return;

        sp.getCapability(PlayerCardDataProvider.PLAYER_CARD_DATA).ifPresent(data -> {
            if (data.getUnlocked().size() >= ModCards.ALL.size()) return;

            Set<String> invIds = new HashSet<>();
            boolean hasFlower = false;
            for (int i = 0; i < sp.getInventory().getContainerSize(); i++) {
                ItemStack s = sp.getInventory().getItem(i);
                if (s.isEmpty()) continue;
                ResourceLocation key = BuiltInRegistries.ITEM.getKey(s.getItem());
                if (key != null) invIds.add(key.toString());
                if (!hasFlower && s.is(ItemTags.FLOWERS)) hasFlower = true;
            }

            if (!data.isUnlocked("toaster") && sp.getY() >= 90.0) {
                unlockCard(sp, data, "toaster");
                return;
            }
            if (!data.isUnlocked("stealth") && sp.isSprinting() && sp.hasEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SPEED)) {
                unlockCard(sp, data, "stealth");
                return;
            }
            if (!data.isUnlocked("camila") && hasFlower) {
                unlockCard(sp, data, "camila");
                return;
            }

            for (CardDefinition def : ModCards.ALL) {
                if (data.isUnlocked(def.id())) continue;
                if (def.questItems().isEmpty()) continue;
                for (String req : def.questItems()) {
                    if (invIds.contains(req)) {
                        unlockCard(sp, data, def.id());
                        return;
                    }
                }
            }
        });
    }

    @SubscribeEvent
    public static void onEntityDeath(LivingDeathEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer sp)) return;
        LivingEntity dead = event.getEntity();

        // Boss drops: guaranteed Booster Pack + Grading Slab + 100 Goat Shards! (scaled by Admin config!)
        FatGoatsConfig cfg = FatGoatsConfig.get(sp.server);
        if (dead instanceof EnderDragon || dead instanceof WitherBoss || dead instanceof ElderGuardian || dead instanceof Warden) {
            dead.spawnAtLocation(new ItemStack(ModItems.BOOSTER_PACK.get(), Math.max(1, cfg.dropRateMultiplier)));
            dead.spawnAtLocation(new ItemStack(ModItems.CARD_SLAB.get(), 1));
            int bossShards = 100 * cfg.shardMultiplier;
            sp.getCapability(PlayerCardDataProvider.PLAYER_CARD_DATA).ifPresent(d -> d.addShards(bossShards));
            CapabilityEvents.sync(sp);
            sp.sendSystemMessage(Component.literal("✦ Boss Bounty! Dropped Booster Pack(s), Grading Slab & +" + bossShards + " Goat Shards!").withStyle(ChatFormatting.GOLD));
        } else if (dead instanceof Monster) {
            // 2.5% * dropRateMultiplier lucky drop: Booster Pack + occasional Shards
            double r = RNG.nextDouble();
            double packChance = 0.025 * cfg.dropRateMultiplier;
            if (cfg.dropRateMultiplier > 0 && r < packChance) {
                dead.spawnAtLocation(new ItemStack(ModItems.BOOSTER_PACK.get(), 1));
                sp.displayClientMessage(Component.literal("✦ Lucky Drop! Booster Pack!").withStyle(ChatFormatting.LIGHT_PURPLE), true);
            } else if (cfg.dropRateMultiplier > 0 && r < packChance + 0.115 * cfg.dropRateMultiplier) {
                int gain = 5 * cfg.shardMultiplier;
                sp.getCapability(PlayerCardDataProvider.PLAYER_CARD_DATA).ifPresent(d -> d.addShards(gain));
                CapabilityEvents.sync(sp);
            }

            // Mikey shadow assassination quest
            if (sp.isCrouching()) {
                sp.getCapability(PlayerCardDataProvider.PLAYER_CARD_DATA).ifPresent(data -> {
                    if (!data.isUnlocked("mikey")) unlockCard(sp, data, "mikey");
                });
            }
        }
    }

    @SubscribeEvent
    public static void onBreakBlock(BlockEvent.BreakEvent event) {
        if (event.getPlayer() instanceof ServerPlayer sp && event.getState().is(Blocks.LILY_PAD)) {
            sp.getCapability(PlayerCardDataProvider.PLAYER_CARD_DATA).ifPresent(data -> {
                if (!data.isUnlocked("donovan")) unlockCard(sp, data, "donovan");
            });
        }
    }

    @SubscribeEvent
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getEntity() instanceof ServerPlayer sp)) return;
        if (event.getTarget() instanceof Goat && event.getItemStack().is(Items.WHEAT)) {
            sp.getCapability(PlayerCardDataProvider.PLAYER_CARD_DATA).ifPresent(data -> {
                if (!data.isUnlocked("toaster")) unlockCard(sp, data, "toaster");
            });
        } else if (event.getTarget() instanceof Villager) {
            sp.getCapability(PlayerCardDataProvider.PLAYER_CARD_DATA).ifPresent(data -> {
                if (!data.isUnlocked("black_mr_beast")) unlockCard(sp, data, "black_mr_beast");
            });
        }
    }

    public static void unlockCard(ServerPlayer sp, PlayerCardData data, String cardId) {
        CardDefinition def = ModCards.get(cardId);
        if (def == null || data.isUnlocked(cardId)) return;

        data.unlock(cardId);
        int shardGain = 20 * FatGoatsConfig.get(sp.server).shardMultiplier;
        data.addShards(shardGain);
        if (cardId.equals(data.getPinnedQuestId())) data.setPinnedQuestId("");

        ItemStack reward = CardHelper.createStack(def, false, 0);
        if (!sp.getInventory().add(reward)) {
            data.addStored(cardId, 1);
            sp.sendSystemMessage(Component.literal("Inventory full — card stored safely in your Collector's Vault!").withStyle(ChatFormatting.GOLD));
        }

        // Start magical floating + 3rd-person orbit cinematic (respects Admin toggle!)
        if (FatGoatsConfig.get(sp.server).questCinematic) {
            sp.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.SLOW_FALLING, 175, 0, true, false, false));
            ACTIVE_CINEMATICS.put(sp.getUUID(), new CinematicState(sp.level().getGameTime(), sp.getY(), cardId));

            if (sp.level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, sp.getX(), sp.getY() + 1.1, sp.getZ(), 32, 0.55, 0.65, 0.55, 0.14);
                sl.sendParticles(ParticleTypes.END_ROD, sp.getX(), sp.getY() + 1.2, sp.getZ(), 20, 0.45, 0.55, 0.45, 0.08);
                sl.playSound(null, sp.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.7f, 1.3f);
                sl.playSound(null, sp.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.75f, 1.05f);
            }

            // Broadcast to tracking players AND self so friends in multiplayer watch the floating card orbit!
            ModNetwork.sendToTrackingAndSelf(sp, new S2CUnlockToastPacket(cardId, sp.getId()));
        } else {
            sp.displayClientMessage(Component.literal("✦ Unlocked " + def.name() + "! (+" + shardGain + " Shards)").withStyle(ChatFormatting.GOLD), true);
        }

        if (!data.isCrownAwarded() && data.getUnlocked().size() >= ModCards.ALL.size()) {
            data.setCrownAwarded(true);
            ItemStack crown = new ItemStack(ModItems.ASTRAL_CROWN.get());
            if (!sp.getInventory().add(crown)) sp.drop(crown, false);
            sp.sendSystemMessage(Component.literal("✦ MASTER COLLECTOR! ").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                    .append(Component.literal("You unlocked all " + ModCards.ALL.size() + " FatGoats cards and earned the Astral Crown!").withStyle(ChatFormatting.YELLOW)));
            if (sp.level() instanceof ServerLevel sl) {
                sl.playSound(null, sp.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.0f, 1.2f);
            }
        }

        CapabilityEvents.sync(sp);
    }
}
