package com.fatgoats.tcg.network;

import com.fatgoats.tcg.client.ClientHooks;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record S2CSyncTradePacket(CompoundTag state, boolean openScreen, boolean closeScreen) {
    public static void encode(S2CSyncTradePacket p, FriendlyByteBuf buf) {
        buf.writeNbt(p.state);
        buf.writeBoolean(p.openScreen);
        buf.writeBoolean(p.closeScreen);
    }

    public static S2CSyncTradePacket decode(FriendlyByteBuf buf) {
        CompoundTag t = buf.readNbt();
        return new S2CSyncTradePacket(t == null ? new CompoundTag() : t, buf.readBoolean(), buf.readBoolean());
    }

    public static void handle(S2CSyncTradePacket pkt, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHooks.syncTrade(pkt.state, pkt.openScreen, pkt.closeScreen))
        );
        ctx.get().setPacketHandled(true);
    }
}
