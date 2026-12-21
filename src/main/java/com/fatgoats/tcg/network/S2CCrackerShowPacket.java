package com.fatgoats.tcg.network;

import com.fatgoats.tcg.client.ClientHooks;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Broadcast to tracking players AND the opener so everyone watches the player leap into 3rd person,
 * slam the floating graded slab with Thor's Hammer while lightning strikes and shatters the glass,
 * then return to 1st person as the raw card flies back into inventory!
 */
public record S2CCrackerShowPacket(
        int entityId,
        double ax, double ay, double az,
        float yawDeg,
        String cardId,
        boolean foil,
        int oldGrade
) {
    public static void encode(S2CCrackerShowPacket p, FriendlyByteBuf buf) {
        buf.writeVarInt(p.entityId);
        buf.writeDouble(p.ax);
        buf.writeDouble(p.ay);
        buf.writeDouble(p.az);
        buf.writeFloat(p.yawDeg);
        buf.writeUtf(p.cardId, 64);
        buf.writeBoolean(p.foil);
        buf.writeVarInt(p.oldGrade);
    }

    public static S2CCrackerShowPacket decode(FriendlyByteBuf buf) {
        return new S2CCrackerShowPacket(
                buf.readVarInt(),
                buf.readDouble(), buf.readDouble(), buf.readDouble(),
                buf.readFloat(),
                buf.readUtf(64),
                buf.readBoolean(),
                buf.readVarInt()
        );
    }

    public static void handle(S2CCrackerShowPacket pkt, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHooks.startCrackerShow(pkt))
        );
        ctx.get().setPacketHandled(true);
    }
}
