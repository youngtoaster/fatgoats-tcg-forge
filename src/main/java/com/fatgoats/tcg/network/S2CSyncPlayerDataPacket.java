package com.fatgoats.tcg.network;

import com.fatgoats.tcg.client.ClientHooks;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record S2CSyncPlayerDataPacket(CompoundTag data) {
    public static void encode(S2CSyncPlayerDataPacket pkt, FriendlyByteBuf buf) {
        buf.writeNbt(pkt.data);
    }

    public static S2CSyncPlayerDataPacket decode(FriendlyByteBuf buf) {
        CompoundTag tag = buf.readNbt();
        return new S2CSyncPlayerDataPacket(tag == null ? new CompoundTag() : tag);
    }

    public static void handle(S2CSyncPlayerDataPacket pkt, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHooks.syncData(pkt.data))
        );
        ctx.get().setPacketHandled(true);
    }
}
