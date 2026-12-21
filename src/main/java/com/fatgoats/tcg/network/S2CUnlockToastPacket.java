package com.fatgoats.tcg.network;

import com.fatgoats.tcg.client.ClientHooks;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record S2CUnlockToastPacket(String cardId, int entityId) {
    public static void encode(S2CUnlockToastPacket pkt, FriendlyByteBuf buf) {
        buf.writeUtf(pkt.cardId, 64);
        buf.writeVarInt(pkt.entityId);
    }

    public static S2CUnlockToastPacket decode(FriendlyByteBuf buf) {
        return new S2CUnlockToastPacket(buf.readUtf(64), buf.readVarInt());
    }

    public static void handle(S2CUnlockToastPacket pkt, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHooks.showUnlockCinematic(pkt.cardId, pkt.entityId))
        );
        ctx.get().setPacketHandled(true);
    }
}
