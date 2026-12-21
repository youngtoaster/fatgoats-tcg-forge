package com.fatgoats.tcg.network;

import com.fatgoats.tcg.client.ClientHooks;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record S2CSyncPvPDuelPacket(CompoundTag state, boolean open, boolean close) {
    public static void encode(S2CSyncPvPDuelPacket p, FriendlyByteBuf buf) {
        buf.writeNbt(p.state);
        buf.writeBoolean(p.open);
        buf.writeBoolean(p.close);
    }

    public static S2CSyncPvPDuelPacket decode(FriendlyByteBuf buf) {
        CompoundTag t = buf.readNbt();
        return new S2CSyncPvPDuelPacket(t == null ? new CompoundTag() : t, buf.readBoolean(), buf.readBoolean());
    }

    public static void handle(S2CSyncPvPDuelPacket pkt, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHooks.syncPvPDuel(pkt.state, pkt.open, pkt.close))
        );
        ctx.get().setPacketHandled(true);
    }
}
