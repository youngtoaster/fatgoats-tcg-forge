package com.fatgoats.tcg.item;

import com.fatgoats.tcg.capability.CapabilityEvents;
import com.fatgoats.tcg.capability.PlayerCardDataProvider;
import com.fatgoats.tcg.data.CardDefinition;
import com.fatgoats.tcg.data.CardHelper;
import com.fatgoats.tcg.data.CardRarity;
import com.fatgoats.tcg.data.FatGoatsConfig;
import com.fatgoats.tcg.data.ModCards;
import com.fatgoats.tcg.entity.CardMerchantEntity;
import com.fatgoats.tcg.network.C2SUseCardToolPacket;
import com.fatgoats.tcg.network.ModNetwork;
import com.fatgoats.tcg.network.S2CBoosterShowPacket;
import com.fatgoats.tcg.network.S2CGradingShowPacket;
import com.fatgoats.tcg.network.S2COpenScreenPacket;
import com.fatgoats.tcg.quest.BoosterShowManager;
import com.fatgoats.tcg.quest.GradingShowManager;
import com.fatgoats.tcg.registry.ModEntities;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Random;

/**
 * Collection of 10 fun, flashy, interactive FatGoats TCG utility, pack & party items!
 */
public final class SpecialTcgItems {
    private static final Random RNG = new Random();

    /** 1. Celestial God Pack — 3 guaranteed Legendary/Mythic/Secret ALL-FOIL cards + 50 Shards! */
    public static class GodPackItem extends Item {
        public GodPackItem(Properties p) { super(p); }

        @Override
        public boolean isFoil(ItemStack s) { return true; }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack pack = player.getItemInHand(hand);
            if (!level.isClientSide && player instanceof ServerPlayer sp && level instanceof ServerLevel sl) {
                if (!player.isCreative()) pack.shrink(1);
                FatGoatsConfig cfg = FatGoatsConfig.get(sp.server);
                String[] ids = new String[3];
                boolean[] foils = {true, true, true};
                boolean[] isNew = new boolean[3];
                for (int i = 0; i < 3; i++) {
                    CardDefinition def;
                    int tries = 0;
                    do {
                        def = ModCards.randomWeighted(RNG);
                        tries++;
                    } while ((def.rarity() == CardRarity.RARE || def.rarity() == CardRarity.ULTRA_RARE) && tries < 30);
                    ids[i] = def.id();
                    ItemStack st = CardHelper.createStack(def, true, 0);
                    CardHelper.setGold(st, true);
                    if (!sp.getInventory().add(st)) sp.drop(st, false);
                    final int idx = i;
                    final CardDefinition pulled = def;
                    sp.getCapability(PlayerCardDataProvider.PLAYER_CARD_DATA).ifPresent(d -> {
                        isNew[idx] = !d.isUnlocked(pulled.id());
                        d.unlock(pulled.id());
                        d.setFoil(pulled.id());
                        d.setGold(pulled.id());
                    });
                }
                int shardGain = 50 * cfg.shardMultiplier;
                sp.getCapability(PlayerCardDataProvider.PLAYER_CARD_DATA).ifPresent(d -> {
                    d.addPackOpened();
                    d.addShards(shardGain);
                });
                CapabilityEvents.sync(sp);

                var payload = new net.minecraft.nbt.CompoundTag();
                var pulls = new net.minecraft.nbt.ListTag();
                for (int i = 0; i < 3; i++) {
                    var card = new net.minecraft.nbt.CompoundTag();
                    card.putString("Id", ids[i]);
                    card.putBoolean("IsNew", isNew[i]);
                    card.putBoolean("Foil", true);
                    card.putBoolean("Gold", true);
                    pulls.add(card);
                }
                payload.put("Pulls", pulls);
                payload.putInt("Shards", shardGain);
                payload.putString("PackTex", "god_pack");
                ModNetwork.sendToPlayer(sp, com.fatgoats.tcg.network.S2COpenScreenPacket.booster(payload));
                if (cfg.boosterSkyShow) {
                    float yaw = sp.getYRot();
                    double rad = Math.toRadians(yaw);
                    double ax = sp.getX() - Math.sin(rad) * 4.8;
                    double ay = sp.getY() + 2.65;
                    double az = sp.getZ() + Math.cos(rad) * 4.8;
                    BoosterShowManager.start(sl, sp.getX(), sp.getY() + 1.35, sp.getZ(), ax, ay, az, yaw, ids, foils);
                    ModNetwork.sendToTrackingAndSelf(sp, new S2CBoosterShowPacket(sp.getId(), "★ GOD PACK ★",
                            ax, ay, az, yaw, ids[0], true, isNew[0], 2, ids[1], true, isNew[1], 2, ids[2], true, isNew[2], 2));
                }
                sp.displayClientMessage(Component.literal("✦ CELESTIAL GOD PACK! 3 ALL-FOIL LEGENDS! (+" + shardGain + " Shards)").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), true);
            }
            return InteractionResultHolder.sidedSuccess(pack, level.isClientSide);
        }

        @Override
        public void appendHoverText(ItemStack s, @Nullable Level l, List<Component> tip, TooltipFlag f) {
            tip.add(Component.literal("3 Guaranteed ALL-FOIL Legendary / Mythic / Secret!").withStyle(ChatFormatting.GOLD));
            tip.add(Component.literal("Every pull is a Solid Gold Edition.").withStyle(ChatFormatting.YELLOW));
            tip.add(Component.literal("+50 Goat Shards  •  Huge Sky Explosion!").withStyle(ChatFormatting.LIGHT_PURPLE));
        }
    }

    /** 2. Chaos Roulette Pack — 1 pre-graded card (PSA 1-10!), 1 foil, 1 wild card + 25 Shards! */
    public static class ChaosPackItem extends Item {
        public ChaosPackItem(Properties p) { super(p); }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack pack = player.getItemInHand(hand);
            if (!level.isClientSide && player instanceof ServerPlayer sp && level instanceof ServerLevel sl) {
                if (!player.isCreative()) pack.shrink(1);
                FatGoatsConfig cfg = FatGoatsConfig.get(sp.server);
                String[] ids = new String[3];
                boolean[] foils = new boolean[3];
                boolean[] isNew = new boolean[3];
                int rolledGrade = Math.max(cfg.minGradeFloor, 1 + RNG.nextInt(10));

                for (int i = 0; i < 3; i++) {
                    CardDefinition def = ModCards.randomWeighted(RNG);
                    ids[i] = def.id();
                    foils[i] = (i == 1) || RNG.nextDouble() < 0.30;
                    int grade = (i == 2) ? rolledGrade : 0;
                    ItemStack st = CardHelper.createStack(def, foils[i], grade);
                    CardHelper.setChaos(st, true);
                    if (!sp.getInventory().add(st)) sp.drop(st, false);
                    final int idx = i;
                    final CardDefinition pulled = def;
                    final boolean pf = foils[i];
                    sp.getCapability(PlayerCardDataProvider.PLAYER_CARD_DATA).ifPresent(d -> {
                        isNew[idx] = !d.isUnlocked(pulled.id());
                        d.unlock(pulled.id());
                        if (pf) d.setFoil(pulled.id());
                        d.setChaos(pulled.id());
                    });
                }
                int shardGain = 25 * cfg.shardMultiplier;
                sp.getCapability(PlayerCardDataProvider.PLAYER_CARD_DATA).ifPresent(d -> {
                    d.addPackOpened();
                    d.addShards(shardGain);
                });
                CapabilityEvents.sync(sp);

                var payload = new net.minecraft.nbt.CompoundTag();
                var pulls = new net.minecraft.nbt.ListTag();
                for (int i = 0; i < 3; i++) {
                    var card = new net.minecraft.nbt.CompoundTag();
                    card.putString("Id", ids[i]);
                    card.putBoolean("IsNew", isNew[i]);
                    card.putBoolean("Foil", foils[i]);
                    card.putBoolean("Chaos", true);
                    pulls.add(card);
                }
                payload.put("Pulls", pulls);
                payload.putInt("Shards", shardGain);
                payload.putString("PackTex", "chaos_pack");
                ModNetwork.sendToPlayer(sp, com.fatgoats.tcg.network.S2COpenScreenPacket.booster(payload));
                if (cfg.boosterSkyShow) {
                    float yaw = sp.getYRot();
                    double rad = Math.toRadians(yaw);
                    double ax = sp.getX() - Math.sin(rad) * 4.8;
                    double ay = sp.getY() + 2.55;
                    double az = sp.getZ() + Math.cos(rad) * 4.8;
                    BoosterShowManager.start(sl, sp.getX(), sp.getY() + 1.35, sp.getZ(), ax, ay, az, yaw, ids, foils);
                    ModNetwork.sendToTrackingAndSelf(sp, new S2CBoosterShowPacket(sp.getId(), "CHAOS PACK",
                            ax, ay, az, yaw, ids[0], foils[0], isNew[0], 1, ids[1], foils[1], isNew[1], 1, ids[2], foils[2], isNew[2], 1));
                }
                sp.displayClientMessage(Component.literal("✦ CHAOS PACK! Includes a pre-graded PSA " + rolledGrade + " card!").withStyle(ChatFormatting.LIGHT_PURPLE), true);
            }
            return InteractionResultHolder.sidedSuccess(pack, level.isClientSide);
        }

        @Override
        public void appendHoverText(ItemStack s, @Nullable Level l, List<Component> tip, TooltipFlag f) {
            tip.add(Component.literal("1 Pre-Graded (PSA 1-10) + 1 Foil + 1 Wild Card!").withStyle(ChatFormatting.LIGHT_PURPLE));
            tip.add(Component.literal("Every pull carries the Chaos Pack overlay.").withStyle(ChatFormatting.LIGHT_PURPLE));
            tip.add(Component.literal("+25 Goat Shards  •  Right-click to launch!").withStyle(ChatFormatting.GOLD));
        }
    }

    /** 3. Golden Master Slab — Auto-grades your offhand/first ungraded card guaranteeing PSA 8-10! */
    public static class GoldenSlabItem extends Item {
        public GoldenSlabItem(Properties p) { super(p); }

        @Override
        public boolean isFoil(ItemStack s) { return true; }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack slab = player.getItemInHand(hand);
            if (!level.isClientSide && player instanceof ServerPlayer sp && level instanceof ServerLevel sl) {
                var payload = new net.minecraft.nbt.CompoundTag();
                payload.putBoolean("Golden",true);
                ModNetwork.sendToPlayer(sp,new S2COpenScreenPacket(S2COpenScreenPacket.GRADING,payload));
            }
            return InteractionResultHolder.sidedSuccess(slab, level.isClientSide);
        }

        @Override
        public void appendHoverText(ItemStack s, @Nullable Level l, List<Component> tip, TooltipFlag f) {
            tip.add(Component.literal("Guaranteed PSA 8 - GEM MT 10 Fairy Grading!").withStyle(ChatFormatting.GOLD));
            tip.add(Component.literal("Right-click with an ungraded card in inventory").withStyle(ChatFormatting.AQUA));
        }
    }

    /** 4. Card Minting Cream — Opens interactive card picker to restore any damaged PSA 1-9 card by +1 grade! */
    public static class CardRestorerItem extends Item {
        public CardRestorerItem(Properties p) { super(p); }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            if (!level.isClientSide && player instanceof ServerPlayer sp) {
                ModNetwork.sendToPlayer(sp, S2COpenScreenPacket.cardToolPicker(C2SUseCardToolPacket.RESTORER));
            }
            return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
        }

        @Override
        public void appendHoverText(ItemStack s, @Nullable Level l, List<Component> tip, TooltipFlag f) {
            tip.add(Component.literal("Repairs creases & upgrades any PSA 1-9 card by +1!").withStyle(ChatFormatting.GREEN));
            tip.add(Component.literal("Right-click to choose which card to restore").withStyle(ChatFormatting.AQUA));
        }
    }

    /** 5. Holographic Foil Spray — Opens interactive card picker to spray-coat any un-foiled card in Foil! */
    public static class FoilSprayItem extends Item {
        public FoilSprayItem(Properties p) { super(p); }

        @Override
        public boolean isFoil(ItemStack s) { return true; }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            if (!level.isClientSide && player instanceof ServerPlayer sp) {
                ModNetwork.sendToPlayer(sp, S2COpenScreenPacket.cardToolPicker(C2SUseCardToolPacket.FOIL_SPRAY));
            }
            return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
        }

        @Override
        public void appendHoverText(ItemStack s, @Nullable Level l, List<Component> tip, TooltipFlag f) {
            tip.add(Component.literal("Coat any card in shimmering holographic Foil!").withStyle(ChatFormatting.LIGHT_PURPLE));
            tip.add(Component.literal("Right-click to choose which card to spray").withStyle(ChatFormatting.AQUA));
        }
    }

    /** 6. Goat Shard Pouch — Grants +100 Goat Shards (affected by Admin multiplier!). */
    public static class ShardPouchItem extends Item {
        public ShardPouchItem(Properties p) { super(p); }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack pouch = player.getItemInHand(hand);
            if (!level.isClientSide && player instanceof ServerPlayer sp && level instanceof ServerLevel sl) {
                if (!player.isCreative()) pouch.shrink(1);
                int gain = 100 * FatGoatsConfig.get(sp.server).shardMultiplier;
                sp.getCapability(PlayerCardDataProvider.PLAYER_CARD_DATA).ifPresent(d -> d.addShards(gain));
                CapabilityEvents.sync(sp);
                sl.sendParticles(ParticleTypes.END_ROD, sp.getX(), sp.getY() + 1.1, sp.getZ(), 22, 0.4, 0.4, 0.4, 0.1);
                sl.playSound(null, sp.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 1.0f, 1.25f);
                sp.displayClientMessage(Component.literal("✦ +" + gain + " Goat Shards!").withStyle(ChatFormatting.AQUA), true);
            }
            return InteractionResultHolder.sidedSuccess(pouch, level.isClientSide);
        }

        @Override
        public void appendHoverText(ItemStack s, @Nullable Level l, List<Component> tip, TooltipFlag f) {
            tip.add(Component.literal("Contains +100 Goat Shards!").withStyle(ChatFormatting.AQUA));
            tip.add(Component.literal("Right-click to crack open").withStyle(ChatFormatting.GRAY));
        }
    }

    /** 7. Merchant Summon Bell — Calls a Wandering Card Merchant right in front of you! */
    public static class MerchantBellItem extends Item {
        public MerchantBellItem(Properties p) { super(p); }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack bell = player.getItemInHand(hand);
            if (!level.isClientSide && player instanceof ServerPlayer sp && level instanceof ServerLevel sl) {
                if (!player.isCreative()) bell.shrink(1);
                float yaw = sp.getYRot();
                double mx = sp.getX() - Math.sin(Math.toRadians(yaw)) * 2.5;
                double mz = sp.getZ() + Math.cos(Math.toRadians(yaw)) * 2.5;
                CardMerchantEntity m = ModEntities.CARD_MERCHANT.get().create(sl);
                if (m != null) {
                    var ground = sl.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                            net.minecraft.core.BlockPos.containing(mx, sp.getY(), mz));
                    m.moveTo(ground.getX() + 0.5, ground.getY(), ground.getZ() + 0.5, yaw + 180f, 0);
                    sl.addFreshEntity(m);
                }
                sl.playSound(null, sp.blockPosition(), SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 1.0f, 1.2f);
                sl.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, mx, sp.getY() + 1.0, mz, 28, 0.4, 0.6, 0.4, 0.12);
                sp.displayClientMessage(Component.literal("✦ Summoned a Wandering Card Merchant!").withStyle(ChatFormatting.GOLD), true);
            }
            return InteractionResultHolder.sidedSuccess(bell, level.isClientSide);
        }

        @Override
        public void appendHoverText(ItemStack s, @Nullable Level l, List<Component> tip, TooltipFlag f) {
            tip.add(Component.literal("Summons a Wandering Card Merchant!").withStyle(ChatFormatting.GOLD));
            tip.add(Component.literal("Single-use golden summon bell").withStyle(ChatFormatting.GRAY));
        }
    }

    /** 9. Lucky Collector Magnet — Pulls dropped items in 16 blocks + gives Luck & Speed! */
    public static class CardMagnetItem extends Item {
        public CardMagnetItem(Properties p) { super(p); }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack magnet = player.getItemInHand(hand);
            if (!level.isClientSide && player instanceof ServerPlayer sp && level instanceof ServerLevel sl) {
                AABB box = sp.getBoundingBox().inflate(16.0);
                int pulled = 0;
                for (ItemEntity ie : sl.getEntitiesOfClass(ItemEntity.class, box)) {
                    ie.teleportTo(sp.getX(), sp.getY() + 0.3, sp.getZ());
                    ie.setNoPickUpDelay();
                    pulled++;
                }
                sp.addEffect(new MobEffectInstance(MobEffects.LUCK, 400, 0, true, false, true));
                sp.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 400, 0, true, false, true));
                sp.getCooldowns().addCooldown(this, 60);
                sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, sp.getX(), sp.getY() + 1.0, sp.getZ(), 22, 0.8, 0.6, 0.8, 0.1);
                sl.playSound(null, sp.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.7f, 1.5f);
                sp.displayClientMessage(Component.literal("✦ Pulled " + pulled + " item(s) + Luck & Speed!").withStyle(ChatFormatting.GOLD), true);
            }
            return InteractionResultHolder.sidedSuccess(magnet, level.isClientSide);
        }

        @Override
        public void appendHoverText(ItemStack s, @Nullable Level l, List<Component> tip, TooltipFlag f) {
            tip.add(Component.literal("Pulls all dropped items within 16 blocks!").withStyle(ChatFormatting.GOLD));
            tip.add(Component.literal("Grants Luck I & Speed I for 20s (3s cooldown)").withStyle(ChatFormatting.AQUA));
        }
    }

    /** 10. TCG Confetti Cannon — Blasts a massive harmless celebration fountain into the sky! */
    public static class PartyPopperItem extends Item {
        public PartyPopperItem(Properties p) { super(p); }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack pop = player.getItemInHand(hand);
            if (!level.isClientSide && player instanceof ServerPlayer sp && level instanceof ServerLevel sl) {
                if (!player.isCreative()) pop.shrink(1);
                double fx = sp.getX() - Math.sin(Math.toRadians(sp.getYRot())) * 1.4;
                double fy = sp.getY() + 1.8;
                double fz = sp.getZ() + Math.cos(Math.toRadians(sp.getYRot())) * 1.4;
                sl.playSound(null, sp.blockPosition(), SoundEvents.FIREWORK_ROCKET_LAUNCH, SoundSource.PLAYERS, 1.1f, 1.25f);
                sl.playSound(null, sp.blockPosition(), SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, SoundSource.PLAYERS, 1.1f, 1.15f);
                sl.playSound(null, sp.blockPosition(), SoundEvents.FIREWORK_ROCKET_TWINKLE, SoundSource.PLAYERS, 1.0f, 1.3f);
                sl.sendParticles(ParticleTypes.FIREWORK, fx, fy, fz, 75, 0.7, 1.2, 0.7, 0.42);
                sl.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, fx, fy, fz, 55, 0.5, 0.8, 0.5, 0.34);
                sl.sendParticles(ParticleTypes.END_ROD, fx, fy, fz, 35, 0.4, 0.6, 0.4, 0.25);
                sl.sendParticles(ParticleTypes.HEART, fx, fy + 0.5, fz, 12, 0.8, 0.6, 0.8, 0.08);
            }
            return InteractionResultHolder.sidedSuccess(pop, level.isClientSide);
        }

        @Override
        public void appendHoverText(ItemStack s, @Nullable Level l, List<Component> tip, TooltipFlag f) {
            tip.add(Component.literal("Fires a huge harmless confetti & firework fountain!").withStyle(ChatFormatting.YELLOW));
            tip.add(Component.literal("Great for celebrating PSA 10s & Duel wins!").withStyle(ChatFormatting.LIGHT_PURPLE));
        }
    }

    /** #1 Card Cracker (De-Slaber) — Opens picker to crack any graded slab back to raw! */
    public static class CardCrackerItem extends Item {
        public CardCrackerItem(Properties p) { super(p); }
        @Override
        public InteractionResultHolder<ItemStack> use(Level l, Player pl, InteractionHand h) {
            if (!l.isClientSide && pl instanceof ServerPlayer sp) ModNetwork.sendToPlayer(sp, S2COpenScreenPacket.cardToolPicker(C2SUseCardToolPacket.CRACKER));
            return InteractionResultHolder.sidedSuccess(pl.getItemInHand(h), l.isClientSide);
        }
        @Override
        public void appendHoverText(ItemStack s, @Nullable Level l, List<Component> tip, TooltipFlag f) {
            tip.add(Component.literal("Crack open any graded slab to re-grade it!").withStyle(ChatFormatting.YELLOW));
            tip.add(Component.literal("Right-click to choose which slab to crack").withStyle(ChatFormatting.AQUA));
        }
    }

    /** #2 Card Protector Sleeve — Protects raw cards from rolling below PSA 5 when graded! */
    public static class CardSleeveItem extends Item {
        public CardSleeveItem(Properties p) { super(p); }
        @Override
        public InteractionResultHolder<ItemStack> use(Level l, Player pl, InteractionHand h) {
            if (!l.isClientSide && pl instanceof ServerPlayer sp) ModNetwork.sendToPlayer(sp, S2COpenScreenPacket.cardToolPicker(C2SUseCardToolPacket.SLEEVE));
            return InteractionResultHolder.sidedSuccess(pl.getItemInHand(h), l.isClientSide);
        }
        @Override
        public void appendHoverText(ItemStack s, @Nullable Level l, List<Component> tip, TooltipFlag f) {
            tip.add(Component.literal("Wraps any raw card in a tinted protective sleeve!").withStyle(ChatFormatting.AQUA));
            tip.add(Component.literal("Guarantees minimum PSA 5 when graded!").withStyle(ChatFormatting.GOLD));
        }
    }

    /** #3 Binder Bomb (Card Duplicator) — Clones an exact copy of any card in your inventory! */
    public static class CardDuplicatorItem extends Item {
        public CardDuplicatorItem(Properties p) { super(p); }
        @Override public boolean isFoil(ItemStack s) { return true; }
        @Override
        public InteractionResultHolder<ItemStack> use(Level l, Player pl, InteractionHand h) {
            if (!l.isClientSide && pl instanceof ServerPlayer sp) ModNetwork.sendToPlayer(sp, S2COpenScreenPacket.cardToolPicker(C2SUseCardToolPacket.DUPLICATOR));
            return InteractionResultHolder.sidedSuccess(pl.getItemInHand(h), l.isClientSide);
        }
        @Override
        public void appendHoverText(ItemStack s, @Nullable Level l, List<Component> tip, TooltipFlag f) {
            tip.add(Component.literal("Clones an exact copy (keeps Foil, PSA & Sleeve)!").withStyle(ChatFormatting.GOLD));
            tip.add(Component.literal("Right-click to pick which card to duplicate").withStyle(ChatFormatting.LIGHT_PURPLE));
        }
    }

    private static ItemStack findCard(ServerPlayer sp, java.util.function.Predicate<ItemStack> pred) {
        ItemStack off = sp.getOffhandItem();
        if (CardHelper.isCard(off) && pred.test(off)) return off;
        for (int i = 0; i < sp.getInventory().getContainerSize(); i++) {
            ItemStack s = sp.getInventory().getItem(i);
            if (CardHelper.isCard(s) && pred.test(s)) return s;
        }
        return ItemStack.EMPTY;
    }

    private SpecialTcgItems() {}
}
