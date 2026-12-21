package com.fatgoats.tcg.network;

import com.fatgoats.tcg.client.ClientHooks;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Broadcast to tracking players AND the opener so everyone watches the card fly into the sky,
 * get inspected by the suit-wearing fairy, slide into a slab, get slapped spinning,
 * reveal its real PSA 1-10 grade & wear, and zoom back into the player's inventory!
 */
public record S2CGradingShowPacket(
        int entityId,
        String openerName,
        double x, double y, double z,
        float yawDeg,
        String cardId,
        boolean foil,
        int grade
) {
    public static void encode(S2CGradingShowPacket p, FriendlyByteBuf buf) {
        buf.writeVarInt(p.entityId);
        buf.writeUtf(p.openerName, 32);
        buf.writeDouble(p.x);
        buf.writeDouble(p.y);
        buf.writeDouble(p.z);
        buf.writeFloat(p.yawDeg);
        buf.writeUtf(p.cardId, 64);
        buf.writeBoolean(p.foil);
        buf.writeVarInt(p.grade);
    }

    public static S2CGradingShowPacket decode(FriendlyByteBuf buf) {
        return new S2CGradingShowPacket(
                buf.readVarInt(),
                buf.readUtf(32),
                buf.readDouble(), buf.readDouble(), buf.readDouble(),
                buf.readFloat(),
                buf.readUtf(64),
                buf.readBoolean(),
                buf.readVarInt()
        );
    }

    public static void handle(S2CGradingShowPacket pkt, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHooks.startGradingShow(pkt))
        );
        ctx.get().setPacketHandled(true);
    }
}
