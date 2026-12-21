package com.fatgoats.tcg.network;

import com.fatgoats.tcg.capability.CapabilityEvents;
import com.fatgoats.tcg.capability.PlayerCardDataProvider;
import com.fatgoats.tcg.data.CardDefinition;
import com.fatgoats.tcg.data.CardHelper;
import com.fatgoats.tcg.data.FatGoatsConfig;
import com.fatgoats.tcg.data.ModCards;
import com.fatgoats.tcg.entity.AstralGoatEntity;
import com.fatgoats.tcg.entity.CardMerchantEntity;
import com.fatgoats.tcg.item.AstralCrownItem;
import com.fatgoats.tcg.quest.BoosterShowManager;
import com.fatgoats.tcg.quest.GradingShowManager;
import com.fatgoats.tcg.quest.QuestEvents;
import com.fatgoats.tcg.registry.ModEntities;
import com.fatgoats.tcg.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.Supplier;

public record C2SAdminActionPacket(int action, String targetPlayer, String arg) {
    private static final Random RNG = new Random();

    // Config toggles / cyclers
    public static final int TOGGLE_QUESTS = 0;
    public static final int TOGGLE_BOOSTER_SHOW = 1;
    public static final int TOGGLE_GRADING_SHOW = 2;
    public static final int TOGGLE_QUEST_CINEMATIC = 3;
    public static final int TOGGLE_MERCHANT_SPAWN = 4;
    public static final int CYCLE_SHARD_MULT = 5;
    public static final int CYCLE_FOIL_BOOST = 6;
    public static final int CYCLE_MIN_GRADE = 7;
    public static final int CYCLE_DROP_MULT = 8;
    public static final int RESET_CONFIG = 9;

    // Player controls
    public static final int UNLOCK_ALL = 10;
    public static final int RESET_PLAYER = 11;
    public static final int GIVE_SHARDS = 12;
    public static final int GIVE_ITEM = 13;
    public static final int TRIGGER_CINEMATIC = 14;

    // Spawns & Live Server Shows
    public static final int SUMMON_MERCHANT = 20;
    public static final int SUMMON_GOAT = 21;
    public static final int SKY_BOOSTER_EVENT = 22;
    public static final int TEST_FAIRY_GRADE = 23;
    public static final int SERVER_FIREWORKS = 24;

    public static void encode(C2SAdminActionPacket p, FriendlyByteBuf buf) {
        buf.writeVarInt(p.action);
        buf.writeUtf(p.targetPlayer, 32);
        buf.writeUtf(p.arg, 64);
    }

    public static C2SAdminActionPacket decode(FriendlyByteBuf buf) {
        return new C2SAdminActionPacket(buf.readVarInt(), buf.readUtf(32), buf.readUtf(64));
    }

    public static void handle(C2SAdminActionPacket pkt, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer sp = ctx.get().getSender();
            if (sp == null || !sp.hasPermissions(2)) return; // Strict OP-only gate!
            ServerLevel sl = sp.serverLevel();
            FatGoatsConfig cfg = FatGoatsConfig.get(sp.server);
            ServerPlayer target = pkt.targetPlayer.isEmpty() ? sp : sp.server.getPlayerList().getPlayerByName(pkt.targetPlayer);
            if (target == null) {
                sp.displayClientMessage(Component.literal("Player has gone offline. Select another player.").withStyle(ChatFormatting.RED),true);
                List<String> online = new ArrayList<>();
                for (ServerPlayer p : sp.server.getPlayerList().getPlayers()) online.add(p.getScoreboardName());
                ModNetwork.sendToPlayer(sp,new S2CSyncAdminConfigPacket(cfg.toNBT(),online,false));
                return;
            }

            switch (pkt.action) {
                case TOGGLE_QUESTS -> { cfg.questsEnabled = !cfg.questsEnabled; cfg.setDirty(); }
                case TOGGLE_BOOSTER_SHOW -> { cfg.boosterSkyShow = !cfg.boosterSkyShow; cfg.setDirty(); }
                case TOGGLE_GRADING_SHOW -> { cfg.gradingSkyShow = !cfg.gradingSkyShow; cfg.setDirty(); }
                case TOGGLE_QUEST_CINEMATIC -> { cfg.questCinematic = !cfg.questCinematic; cfg.setDirty(); }
                case TOGGLE_MERCHANT_SPAWN -> { cfg.merchantNaturalSpawn = !cfg.merchantNaturalSpawn; cfg.setDirty(); }
                case CYCLE_SHARD_MULT -> {
                    cfg.shardMultiplier = switch (cfg.shardMultiplier) {
                        case 1 -> 2; case 2 -> 3; case 3 -> 5; default -> 1;
                    };
                    cfg.setDirty();
                }
                case CYCLE_FOIL_BOOST -> {
                    cfg.foilChanceBoost = switch (cfg.foilChanceBoost) {
                        case 0 -> 15; case 15 -> 30; case 30 -> 50; case 50 -> 100; default -> 0;
                    };
                    cfg.setDirty();
                }
                case CYCLE_MIN_GRADE -> {
                    cfg.minGradeFloor = switch (cfg.minGradeFloor) {
                        case 1 -> 4; case 4 -> 7; case 7 -> 9; case 9 -> 10; default -> 1;
                    };
                    cfg.setDirty();
                }
                case CYCLE_DROP_MULT -> {
                    cfg.dropRateMultiplier = switch (cfg.dropRateMultiplier) {
                        case 0 -> 1; case 1 -> 2; case 2 -> 4; default -> 0;
                    };
                    cfg.setDirty();
                }
                case RESET_CONFIG -> {
                    cfg.questsEnabled = true;
                    cfg.boosterSkyShow = true;
                    cfg.gradingSkyShow = true;
                    cfg.questCinematic = true;
                    cfg.merchantNaturalSpawn = true;
                    cfg.shardMultiplier = 1;
                    cfg.foilChanceBoost = 0;
                    cfg.minGradeFloor = 1;
                    cfg.dropRateMultiplier = 1;
                    cfg.setDirty();
                    sp.displayClientMessage(Component.literal("✦ Reset all Admin settings to defaults.").withStyle(ChatFormatting.YELLOW), true);
                }
                case UNLOCK_ALL -> {
                    final ServerPlayer tp = target;
                    tp.getCapability(PlayerCardDataProvider.PLAYER_CARD_DATA).ifPresent(d -> {
                        for (CardDefinition def : ModCards.ALL) d.unlock(def.id());
                        CapabilityEvents.sync(tp);
                    });
                    sp.displayClientMessage(Component.literal("✦ Unlocked all " + ModCards.ALL.size() + " cards for " + tp.getScoreboardName()).withStyle(ChatFormatting.GREEN), true);
                }
                case RESET_PLAYER -> {
                    final ServerPlayer tp = target;
                    for (int i = 0; i < tp.getInventory().getContainerSize(); i++) {
                        ItemStack s = tp.getInventory().getItem(i);
                        if (CardHelper.isCard(s) || s.getItem() instanceof AstralCrownItem) {
                            tp.getInventory().setItem(i, ItemStack.EMPTY);
                        }
                    }
                    tp.getCapability(PlayerCardDataProvider.PLAYER_CARD_DATA).ifPresent(d -> {
                        d.reset();
                        d.setStarterBookGiven(true);
                        CapabilityEvents.sync(tp);
                    });
                    QuestEvents.cancelCinematic(tp.getUUID());
                    sp.displayClientMessage(Component.literal("✦ Reset collection & TCG inventory for " + tp.getScoreboardName()).withStyle(ChatFormatting.RED), true);
                }
                case GIVE_SHARDS -> {
                    int amt = 500;
                    try { amt = Integer.parseInt(pkt.arg); } catch (Exception ignored) {}
                    final int grant = amt;
                    final ServerPlayer tp = target;
                    tp.getCapability(PlayerCardDataProvider.PLAYER_CARD_DATA).ifPresent(d -> {
                        d.addShards(grant);
                        CapabilityEvents.sync(tp);
                    });
                    tp.playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 1.0f, 1.3f);
                    sp.displayClientMessage(Component.literal("✦ Granted +" + grant + " Shards to " + tp.getScoreboardName()).withStyle(ChatFormatting.AQUA), true);
                }
                case GIVE_ITEM -> givePreset(sp, target, pkt.arg);
                case TRIGGER_CINEMATIC -> {
                    CardDefinition pick = ModCards.randomWeighted(RNG);
                    ModNetwork.sendToTrackingAndSelf(target, new S2CUnlockToastPacket(pick.id(), target.getId()));
                    target.sendSystemMessage(Component.literal("✦ Admin triggered unlock cinematic: " + pick.name()).withStyle(ChatFormatting.GOLD));
                }
                case SUMMON_MERCHANT -> {
                    CardMerchantEntity m = ModEntities.CARD_MERCHANT.get().create(sl);
                    if (m != null) {
                        m.moveTo(sp.getX() + 1.5, sp.getY(), sp.getZ() + 1.5, sp.getYRot(), 0);
                        sl.addFreshEntity(m);
                        sl.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, m.getX(), m.getY() + 1.0, m.getZ(), 24, 0.4, 0.5, 0.4, 0.12);
                    }
                }
                case SUMMON_GOAT -> {
                    AstralGoatEntity g = ModEntities.ASTRAL_GOAT.get().create(sl);
                    if (g != null) {
                        g.setOwnerUUID(target.getUUID());
                        g.moveTo(target.getX() + 1.2, target.getY() + 1.2, target.getZ() + 1.2, target.getYRot(), 0);
                        sl.addFreshEntity(g);
                        sl.sendParticles(ParticleTypes.END_ROD, g.getX(), g.getY() + 0.8, g.getZ(), 24, 0.4, 0.4, 0.4, 0.1);
                    }
                }
                case SKY_BOOSTER_EVENT -> {
                    CardDefinition c0 = ModCards.randomWeighted(RNG);
                    CardDefinition c1 = ModCards.randomWeighted(RNG);
                    CardDefinition c2 = ModCards.randomWeighted(RNG);
                    float yaw = sp.getYRot();
                    double rad = Math.toRadians(yaw);
                    double ax = sp.getX() - Math.sin(rad) * 4.8;
                    double ay = sp.getY() + 2.8;
                    double az = sp.getZ() + Math.cos(rad) * 4.8;
                    String[] ids = {c0.id(), c1.id(), c2.id()};
                    boolean[] foils = {true, true, true};
                    BoosterShowManager.start(sl, sp.getX(), sp.getY() + 1.35, sp.getZ(), ax, ay, az, yaw, ids, foils);
                    ModNetwork.sendToTrackingAndSelf(sp, new S2CBoosterShowPacket(sp.getId(), "ADMIN EVENT",
                            ax, ay, az, yaw, ids[0], true, true, ids[1], true, true, ids[2], true, true));
                }
                case TEST_FAIRY_GRADE -> {
                    CardDefinition def = ModCards.randomWeighted(RNG);
                    int grade = "low".equals(pkt.arg) ? (1 + RNG.nextInt(3)) : 10;
                    ItemStack graded = CardHelper.createStack(def, grade == 10, grade);
                    float yaw = sp.getYRot();
                    double rad = Math.toRadians(yaw);
                    double ax = sp.getX() - Math.sin(rad) * 4.4;
                    double ay = sp.getY() + 2.35;
                    double az = sp.getZ() + Math.cos(rad) * 4.4;
                    GradingShowManager.start(sl, sp, ax, ay, az, def.id(), grade == 10, grade, graded);
                    ModNetwork.sendToTrackingAndSelf(sp, new S2CGradingShowPacket(sp.getId(), sp.getScoreboardName(), ax, ay, az, yaw, def.id(), grade == 10, grade));
                }
                case SERVER_FIREWORKS -> {
                    for (ServerPlayer p : sp.server.getPlayerList().getPlayers()) {
                        ServerLevel pl = p.serverLevel();
                        pl.playSound(null, p.blockPosition(), SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, SoundSource.PLAYERS, 1.0f, 1.1f);
                        pl.sendParticles(ParticleTypes.FIREWORK, p.getX(), p.getY() + 3.0, p.getZ(), 50, 2.0, 1.5, 2.0, 0.25);
                        pl.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, p.getX(), p.getY() + 2.0, p.getZ(), 32, 1.5, 1.0, 1.5, 0.2);
                        p.sendSystemMessage(Component.literal("✦ " + sp.getScoreboardName() + " fired a FatGoats Celebration!").withStyle(ChatFormatting.GOLD));
                    }
                }
            }

            // Re-sync updated config + online player list back to admin client
            List<String> online = new ArrayList<>();
            for (ServerPlayer p : sp.server.getPlayerList().getPlayers()) online.add(p.getScoreboardName());
            ModNetwork.sendToPlayer(sp, new S2CSyncAdminConfigPacket(cfg.toNBT(), online, false));
        });
        ctx.get().setPacketHandled(true);
    }

    private static void givePreset(ServerPlayer admin, ServerPlayer target, String key) {
        ItemStack stack = switch (key) {
            case "packs" -> new ItemStack(ModItems.BOOSTER_PACK.get(), 5);
            case "god_pack" -> new ItemStack(ModItems.GOD_PACK.get(), 2);
            case "chaos_pack" -> new ItemStack(ModItems.CHAOS_PACK.get(), 2);
            case "slabs" -> new ItemStack(ModItems.CARD_SLAB.get(), 5);
            case "golden_slab" -> new ItemStack(ModItems.GOLDEN_SLAB.get(), 2);
            case "restorer" -> new ItemStack(ModItems.CARD_RESTORER.get(), 5);
            case "foil_spray" -> new ItemStack(ModItems.FOIL_SPRAY.get(), 3);
            case "shard_pouch" -> new ItemStack(ModItems.SHARD_POUCH.get(), 3);
            case "merchant_bell" -> new ItemStack(ModItems.MERCHANT_BELL.get(), 1);
            case "card_magnet" -> new ItemStack(ModItems.CARD_MAGNET.get(), 1);
            case "party_popper" -> new ItemStack(ModItems.PARTY_POPPER.get(), 5);
            case "card_cracker" -> new ItemStack(ModItems.CARD_CRACKER.get(), 3);
            case "card_sleeve" -> new ItemStack(ModItems.CARD_SLEEVE.get(), 5);
            case "card_duplicator" -> new ItemStack(ModItems.CARD_DUPLICATOR.get(), 2);
            case "relic_staff" -> new ItemStack(ModItems.RELIC_STAFF.get(), 1);
            case "trade_scroll" -> new ItemStack(ModItems.TRADE_SCROLL.get(), 1);
            case "hall_of_fame" -> new ItemStack(ModItems.HALL_OF_FAME.get(), 1);
            case "gacha_machine" -> new ItemStack(ModItems.GACHA_MACHINE.get(), 1);
            case "fusion_anvil" -> new ItemStack(ModItems.FUSION_ANVIL.get(), 1);
            case "vending_stand" -> new ItemStack(ModItems.VENDING_STAND.get(), 1);
            case "meteor_drop" -> {
                com.fatgoats.tcg.quest.MeteorDropManager.spawnNear(target);
                yield ItemStack.EMPTY;
            }
            case "crown" -> new ItemStack(ModItems.ASTRAL_CROWN.get(), 1);
            case "psa10" -> CardHelper.createStack(ModCards.randomWeighted(RNG), true, 10);
            case "psa1" -> CardHelper.createStack(ModCards.randomWeighted(RNG), false, 1);
            case "holo" -> new ItemStack(ModItems.CARD_HOLOGRAM_PROJECTOR.get(), 2);
            case "multi_case" -> new ItemStack(ModItems.CARD_MULTI_CASE.get(), 2);
            default -> ItemStack.EMPTY;
        };
        if (!stack.isEmpty()) {
            if (!target.getInventory().add(stack)) target.drop(stack, false);
            admin.displayClientMessage(Component.literal("✦ Gave " + stack.getCount() + "x " + stack.getHoverName().getString() + " to " + target.getScoreboardName()).withStyle(ChatFormatting.GOLD), true);
        }
    }
}
