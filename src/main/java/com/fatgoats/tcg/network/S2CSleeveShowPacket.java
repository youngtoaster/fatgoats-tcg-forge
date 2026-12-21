package com.fatgoats.tcg.network;

import com.fatgoats.tcg.client.render.SleeveAnimator;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Visual receipt only. The card is already safe in its destination slot. */
public record S2CSleeveShowPacket(int entityId, String cardId, boolean foil, int color, int source, int destination) {
    public static void encode(S2CSleeveShowPacket p, FriendlyByteBuf buf) {
        buf.writeVarInt(p.entityId);
        buf.writeUtf(p.cardId, 64);
        buf.writeBoolean(p.foil);
        buf.writeVarInt(p.color);
        buf.writeVarInt(p.source);
        buf.writeVarInt(p.destination);
    }

    public static S2CSleeveShowPacket decode(FriendlyByteBuf buf) {
        return new S2CSleeveShowPacket(buf.readVarInt(), buf.readUtf(64), buf.readBoolean(),
                buf.readVarInt(), buf.readVarInt(), buf.readVarInt());
    }

    public static void handle(S2CSleeveShowPacket pkt, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> SleeveAnimator.start(pkt)));
        ctx.get().setPacketHandled(true);
    }
}
