package com.fatgoats.tcg.network;

import com.fatgoats.tcg.data.CardHelper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record C2SFlipHeldCardPacket() {
    public static void encode(C2SFlipHeldCardPacket pkt, FriendlyByteBuf buf) {}
    public static C2SFlipHeldCardPacket decode(FriendlyByteBuf buf) { return new C2SFlipHeldCardPacket(); }

    public static void handle(C2SFlipHeldCardPacket pkt, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer sp = ctx.get().getSender();
            if (sp == null) return;
            ItemStack main = sp.getMainHandItem();
            if (CardHelper.isCard(main)) {
                boolean flipped = !CardHelper.isFlipped(main);
                CardHelper.setFlipped(main, flipped);
                sp.level().playSound(null, sp.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 0.85f, flipped ? 0.9f : 1.1f);
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
