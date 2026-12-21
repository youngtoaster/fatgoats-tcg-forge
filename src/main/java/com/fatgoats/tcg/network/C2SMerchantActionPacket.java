package com.fatgoats.tcg.network;

import com.fatgoats.tcg.capability.CapabilityEvents;
import com.fatgoats.tcg.capability.PlayerCardDataProvider;
import com.fatgoats.tcg.data.CardDefinition;
import com.fatgoats.tcg.data.CardHelper;
import com.fatgoats.tcg.data.ModCards;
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

import java.util.Random;
import java.util.function.Supplier;

public record C2SMerchantActionPacket(int action, int entityId, int slot) {
    public static final int BUY_PACK = 0;
    public static final int SELL_CARD = 1;
    public static final int BUY_GRADED_SLAB = 2;

    private static final Random RNG = new Random();

    public static void encode(C2SMerchantActionPacket pkt, FriendlyByteBuf buf) {
        buf.writeVarInt(pkt.action);
        buf.writeVarInt(pkt.entityId);
        buf.writeVarInt(pkt.slot);
    }

    public static C2SMerchantActionPacket decode(FriendlyByteBuf buf) {
        return new C2SMerchantActionPacket(buf.readVarInt(), buf.readVarInt(), buf.readVarInt());
    }

    public static void handle(C2SMerchantActionPacket pkt, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer sp = ctx.get().getSender();
            if (sp == null || !sp.isAlive() || sp.isSpectator()) return;
            if (!(sp.level().getEntity(pkt.entityId) instanceof com.fatgoats.tcg.entity.CardMerchantEntity merchant)
                    || !merchant.isAlive() || sp.distanceToSqr(merchant) > 49) return;
            switch (pkt.action) {
                case BUY_PACK -> {
                    if (!sp.isCreative() && !C2SBinderActionPacket.consumeItem(sp, Items.EMERALD, 8)) {
                        sp.displayClientMessage(Component.literal("Need 8 Emeralds to buy a Booster Pack!").withStyle(ChatFormatting.RED), true);
                        return;
                    }
                    ItemStack pack = new ItemStack(ModItems.BOOSTER_PACK.get(), 1);
                    if (!sp.getInventory().add(pack)) sp.drop(pack, false);
                    sp.level().playSound(null, sp.blockPosition(), SoundEvents.VILLAGER_TRADE, SoundSource.PLAYERS, 0.9f, 1.15f);
                }
                case SELL_CARD -> {
                    if (pkt.slot < 0 || pkt.slot >= sp.getInventory().getContainerSize()) return;
                    ItemStack selected = sp.getInventory().getItem(pkt.slot);
                    if (!CardHelper.isCard(selected) || CardHelper.getGrade(selected) != 0) return;
                    selected.shrink(1);
                    ItemStack em = new ItemStack(Items.EMERALD, 3);
                    if (!sp.getInventory().add(em)) sp.drop(em, false);
                    sp.level().playSound(null, sp.blockPosition(), SoundEvents.VILLAGER_TRADE, SoundSource.PLAYERS, 0.9f, 1.0f);
                }
                case BUY_GRADED_SLAB -> {
                    if (!sp.isCreative() && !C2SBinderActionPacket.consumeItem(sp, Items.EMERALD, 24)) {
                        sp.displayClientMessage(Component.literal("Need 24 Emeralds for a Graded Mystery Slab!").withStyle(ChatFormatting.RED), true);
                        return;
                    }
                    CardDefinition def = ModCards.random(RNG);
                    int grade = RNG.nextDouble() < 0.25 ? 10 : (RNG.nextBoolean() ? 9 : 8);
                    boolean foil = RNG.nextDouble() < 0.4;
                    ItemStack slab = CardHelper.createStack(def, foil, grade);
                    if (!sp.getInventory().add(slab)) sp.drop(slab, false);
                    sp.getCapability(PlayerCardDataProvider.PLAYER_CARD_DATA).ifPresent(d -> {
                        d.unlock(def.id());
                        if (foil) d.setFoil(def.id());
                    });
                    CapabilityEvents.sync(sp);
                    sp.level().playSound(null, sp.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8f, 1.3f);
                }
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
