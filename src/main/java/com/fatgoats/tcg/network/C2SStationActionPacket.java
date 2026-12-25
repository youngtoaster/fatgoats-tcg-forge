package com.fatgoats.tcg.network;

import com.fatgoats.tcg.capability.CapabilityEvents;
import com.fatgoats.tcg.capability.PlayerCardDataProvider;
import com.fatgoats.tcg.data.CardDefinition;
import com.fatgoats.tcg.data.CardHelper;
import com.fatgoats.tcg.data.CardRarity;
import com.fatgoats.tcg.data.ModCards;
import com.fatgoats.tcg.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.Supplier;

/**
 * Handles #9 Card Fusion Anvil (fuse 2 same-rarity cards -> higher rarity or Secret Foil!),
 * #10 Pack Gacha Machine (60 Shards spin!), and #8 Vending Stand buy/sell actions!
 */
public record C2SStationActionPacket(int action, int arg1, int arg2, net.minecraft.core.BlockPos pos) {
    public static final int FUSE_CARDS = 0;
    public static final int GACHA_SPIN = 1;
    public static final int VENDING_BUY_PACK = 2;
    public static final int VENDING_BUY_GOD = 3;
    public static final int VENDING_SELL_CARD = 4;

    private static final Random RNG = new Random();

    public static void encode(C2SStationActionPacket p, FriendlyByteBuf buf) {
        buf.writeVarInt(p.action);
        buf.writeVarInt(p.arg1);
        buf.writeVarInt(p.arg2);
        buf.writeBlockPos(p.pos);
    }

    public static C2SStationActionPacket decode(FriendlyByteBuf buf) {
        return new C2SStationActionPacket(buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readBlockPos());
    }

    public static void handle(C2SStationActionPacket pkt, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer sp = ctx.get().getSender();
            if (sp == null || !(sp.level() instanceof ServerLevel sl)) return;

            if (!pkt.pos.closerToCenterThan(sp.position(), 7) || !sl.hasChunkAt(pkt.pos)) return;
            var block = sl.getBlockState(pkt.pos).getBlock();
            boolean valid = switch (pkt.action) {
                case FUSE_CARDS -> block instanceof com.fatgoats.tcg.block.SpecialTcgBlocks.FusionAnvilBlock;
                case GACHA_SPIN -> block instanceof com.fatgoats.tcg.block.SpecialTcgBlocks.GachaMachineBlock;
                default -> block instanceof com.fatgoats.tcg.block.SpecialTcgBlocks.VendingStandBlock;
            };
            if (!valid || !sp.isAlive() || sp.isSpectator()) return;
            switch (pkt.action) {
                case FUSE_CARDS -> handleFusion(sp, sl, pkt.pos, pkt.arg1, pkt.arg2);
                case GACHA_SPIN -> handleGacha(sp, sl, pkt.pos);
                case VENDING_BUY_PACK -> buyWithShards(sp, sl, pkt.pos, 75, new ItemStack(ModItems.BOOSTER_PACK.get(), 1), false);
                case VENDING_BUY_GOD -> buyWithShards(sp, sl, pkt.pos, 400, new ItemStack(ModItems.GOD_PACK.get(), 1), true);
                case VENDING_SELL_CARD -> sellCard(sp, sl, pkt.pos, pkt.arg1);
            }
        });
        ctx.get().setPacketHandled(true);
    }

    private static void handleFusion(ServerPlayer sp, ServerLevel sl, net.minecraft.core.BlockPos pos, int slotA, int slotB) {
        if (slotA < 0 || slotB < 0 || slotA == slotB) return;
        int sz = sp.getInventory().getContainerSize();
        if (slotA >= sz || slotB >= sz) return;
        ItemStack a = sp.getInventory().getItem(slotA);
        ItemStack b = sp.getInventory().getItem(slotB);
        if (!CardHelper.canConsumeAsMaterial(a) || !CardHelper.canConsumeAsMaterial(b)) {
            sp.displayClientMessage(Component.literal("Fuse two raw, unprotected cards. Photos, slabs, sleeves and prismatic copies stay safe.").withStyle(ChatFormatting.RED), true);
            return;
        }
        CardDefinition da = CardHelper.getDef(a);
        CardDefinition db = CardHelper.getDef(b);
        if (da == null || db == null || da.rarity() != db.rarity()) {
            sp.displayClientMessage(Component.literal("Both cards must be the SAME rarity to fuse!").withStyle(ChatFormatting.RED), true);
            return;
        }
        CardRarity[] all = CardRarity.values();
        int nextOrd = Math.min(all.length - 1, da.rarity().ordinal() + 1);
        CardRarity targetRarity = all[nextOrd];
        boolean makeFoil = (da.rarity() == CardRarity.SECRET_RARE) || CardHelper.isFoil(a) || CardHelper.isFoil(b) || RNG.nextDouble() < 0.35;

        List<CardDefinition> pool = new ArrayList<>();
        for (CardDefinition d : ModCards.ALL) if (d.rarity() == targetRarity) pool.add(d);
        if (pool.isEmpty()) return;
        CardDefinition out = pool.get(RNG.nextInt(pool.size()));

        a.shrink(1);
        b.shrink(1);
        ItemStack reward = CardHelper.createStack(out, makeFoil, 0);
        if (!sp.getInventory().add(reward)) sp.drop(reward, false);
        sp.getCapability(PlayerCardDataProvider.PLAYER_CARD_DATA).ifPresent(d -> {
            d.unlock(out.id());
            if (makeFoil) d.setFoil(out.id());
        });
        CapabilityEvents.sync(sp);

        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(sl);
        if (bolt != null) { bolt.moveTo(sp.getX(), sp.getY() + 1.5, sp.getZ()); bolt.setVisualOnly(true); sl.addFreshEntity(bolt); }
        sl.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, sp.getX(), sp.getY() + 1.2, sp.getZ(), 42, 0.5, 0.6, 0.5, 0.25);
        sl.sendParticles(ParticleTypes.LAVA, pos.getX() + 0.5, pos.getY() + 0.85, pos.getZ() + 0.5, 18, 0.22, 0.18, 0.22, 0.02);
        sl.playSound(null, pos, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.9f, 1.15f);
        sl.playSound(null, sp.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.9f, 1.25f);
        if (sl.getBlockEntity(pos) instanceof com.fatgoats.tcg.block.StationMachineBlockEntity be) {
            be.triggerAnim(com.fatgoats.tcg.block.StationMachineBlockEntity.ANIM_FUSION, out.rarity().rgb,
                    out.name(), out.id(), makeFoil, sp.getUUID());
        }
        sp.displayClientMessage(Component.literal("✦ FUSED INTO " + (makeFoil ? "FOIL " : "") + out.name() + " (" + out.rarity().label + ")!")
                .withStyle(s -> s.withColor(out.rarity().rgb)), true);
    }

    public static void handleGacha(ServerPlayer sp, ServerLevel sl, net.minecraft.core.BlockPos pos) {
        int cost = 60;
        boolean[] paid = {false};
        sp.getCapability(PlayerCardDataProvider.PLAYER_CARD_DATA).ifPresent(d -> {
            if (d.getShards() >= cost) { d.addShards(-cost); paid[0] = true; }
        });
        if (!paid[0]) {
            sl.playSound(null, pos, SoundEvents.VILLAGER_NO, SoundSource.BLOCKS, 0.55f, 1.05f);
            sp.displayClientMessage(Component.literal("Need 60 Goat Shards to spin the Gacha Machine!").withStyle(ChatFormatting.RED), true);
            return;
        }
        double r = RNG.nextDouble();
        ItemStack prize;
        if (r < 0.05) prize = new ItemStack(ModItems.GOD_PACK.get(), 1);
        else if (r < 0.14) prize = new ItemStack(ModItems.CARD_DUPLICATOR.get(), 1);
        else if (r < 0.26) prize = new ItemStack(ModItems.GOLDEN_SLAB.get(), 1);
        else if (r < 0.38) prize = new ItemStack(ModItems.CHAOS_PACK.get(), 1);
        else if (r < 0.50) prize = new ItemStack(ModItems.FOIL_SPRAY.get(), 1);
        else if (r < 0.62) prize = new ItemStack(ModItems.CARD_CRACKER.get(), 1);
        else if (r < 0.74) prize = new ItemStack(ModItems.CARD_SLEEVE.get(), 1);
        else if (r < 0.87) prize = new ItemStack(ModItems.CARD_RESTORER.get(), 1);
        else prize = new ItemStack(ModItems.BOOSTER_PACK.get(), 1);

        String prizeName = prize.getHoverName().getString();
        int pCol = prize.is(ModItems.GOD_PACK.get()) ? 0xFFD966
                : (prize.is(ModItems.CARD_DUPLICATOR.get()) ? 0xFF9654
                : (prize.is(ModItems.GOLDEN_SLAB.get()) ? 0xFFE57F
                : (prize.is(ModItems.CHAOS_PACK.get()) ? 0xF08CE8
                : (prize.is(ModItems.FOIL_SPRAY.get()) ? 0xB378F0 : 0x62D6F5))));
        if (sl.getBlockEntity(pos) instanceof com.fatgoats.tcg.block.StationMachineBlockEntity be) {
            be.triggerAnim(com.fatgoats.tcg.block.StationMachineBlockEntity.ANIM_GACHA, pCol, prizeName, "", false, sp.getUUID());
        }
        // Zero menu popup — prize is revealed right on the machine!
        if (!sp.getInventory().add(prize)) sp.drop(prize, false);
        CapabilityEvents.sync(sp);
        sl.sendParticles(ParticleTypes.FIREWORK, pos.getX() + 0.5, pos.getY() + 1.8, pos.getZ() + 0.5, 34, 0.45, 0.45, 0.45, 0.22);
        sl.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.85f, 1.55f);
        sl.playSound(null, pos, SoundEvents.PLAYER_LEVELUP, SoundSource.BLOCKS, 0.8f, 1.35f);
        sp.displayClientMessage(Component.literal("✦ GACHA PRIZE: " + prizeName + "!").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), true);
    }

    public static void buyWithShards(ServerPlayer sp, ServerLevel sl, net.minecraft.core.BlockPos pos, int cost, ItemStack out, boolean isGod) {
        boolean[] paid = {false};
        sp.getCapability(PlayerCardDataProvider.PLAYER_CARD_DATA).ifPresent(d -> {
            if (d.getShards() >= cost) { d.addShards(-cost); paid[0] = true; }
        });
        if (!paid[0]) {
            sl.playSound(null, pos, SoundEvents.VILLAGER_NO, SoundSource.BLOCKS, 0.55f, 1.05f);
            sp.displayClientMessage(Component.literal("Need " + cost + " Goat Shards!").withStyle(ChatFormatting.RED), true);
            return;
        }
        String name = out.getHoverName().getString();
        if (sl.getBlockEntity(pos) instanceof com.fatgoats.tcg.block.StationMachineBlockEntity be) {
            be.triggerAnim(isGod ? com.fatgoats.tcg.block.StationMachineBlockEntity.ANIM_BUY_GOD
                    : com.fatgoats.tcg.block.StationMachineBlockEntity.ANIM_BUY_PACK,
                    isGod ? 0xFFD966 : 0x62D6F5, name, "", false, sp.getUUID());
        }
        if (!sp.getInventory().add(out)) sp.drop(out, false);
        CapabilityEvents.sync(sp);
        sl.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 16, 0.35, 0.35, 0.35, 0.08);
        sl.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.8f, 1.45f);
        sl.playSound(null, pos, SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.BLOCKS, 0.85f, 1.2f);
        sp.displayClientMessage(Component.literal("✦ Purchased " + name + "!").withStyle(ChatFormatting.GREEN), true);
    }

    public static void sellCard(ServerPlayer sp, ServerLevel sl, net.minecraft.core.BlockPos pos, int slot) {
        if (slot < 0 || slot >= sp.getInventory().getContainerSize()) return;
        ItemStack stack = sp.getInventory().getItem(slot);
        if (!CardHelper.canConsumeAsMaterial(stack)) {
            sp.displayClientMessage(Component.literal("Only raw, unprotected cards can be sold here.").withStyle(ChatFormatting.RED), true);
            return;
        }
        CardDefinition def = CardHelper.getDef(stack);
        boolean isFoil = CardHelper.isFoil(stack);
        int value = def.rarity().salvageShards * (isFoil ? 2 : 1);
        sp.getCapability(PlayerCardDataProvider.PLAYER_CARD_DATA).ifPresent(data -> {
            stack.shrink(1);
            data.addShards(value);
            if (sl.getBlockEntity(pos) instanceof com.fatgoats.tcg.block.StationMachineBlockEntity be) {
                be.triggerAnim(com.fatgoats.tcg.block.StationMachineBlockEntity.ANIM_SELL_CARD,
                        0x62D6F5, "+" + value + " SHARDS", def.id(), isFoil, sp.getUUID());
            }
            CapabilityEvents.sync(sp);
            sl.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5, 20, 0.35, 0.35, 0.35, 0.12);
            sl.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, .9f, 1.35f);
            sp.displayClientMessage(Component.literal("Sold " + def.name() + " for " + value + " shards").withStyle(ChatFormatting.AQUA), true);
        });
    }
}
