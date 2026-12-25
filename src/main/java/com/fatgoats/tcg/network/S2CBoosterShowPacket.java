package com.fatgoats.tcg.network;

import com.fatgoats.tcg.client.ClientHooks;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Broadcast to tracking players AND the opener so everyone nearby watches the
 * booster pack get tossed into the sky, explode, shoot out 3 giant 3D cards, and reveal them!
 */
public record S2CBoosterShowPacket(
        int entityId,
        String openerName,
        double x, double y, double z,
        float yawDeg,
        String id0, boolean foil0, boolean new0, int finish0,
        String id1, boolean foil1, boolean new1, int finish1,
        String id2, boolean foil2, boolean new2, int finish2
) {
    public static void encode(S2CBoosterShowPacket p, FriendlyByteBuf buf) {
        buf.writeVarInt(p.entityId);
        buf.writeUtf(p.openerName, 32);
        buf.writeDouble(p.x);
        buf.writeDouble(p.y);
        buf.writeDouble(p.z);
        buf.writeFloat(p.yawDeg);
        buf.writeUtf(p.id0, 64);
        buf.writeBoolean(p.foil0);
        buf.writeBoolean(p.new0);
        buf.writeVarInt(p.finish0);
        buf.writeUtf(p.id1, 64);
        buf.writeBoolean(p.foil1);
        buf.writeBoolean(p.new1);
        buf.writeVarInt(p.finish1);
        buf.writeUtf(p.id2, 64);
        buf.writeBoolean(p.foil2);
        buf.writeBoolean(p.new2);
        buf.writeVarInt(p.finish2);
    }

    public static S2CBoosterShowPacket decode(FriendlyByteBuf buf) {
        return new S2CBoosterShowPacket(
                buf.readVarInt(),
                buf.readUtf(32),
                buf.readDouble(), buf.readDouble(), buf.readDouble(),
                buf.readFloat(),
                buf.readUtf(64), buf.readBoolean(), buf.readBoolean(), buf.readVarInt(),
                buf.readUtf(64), buf.readBoolean(), buf.readBoolean(), buf.readVarInt(),
                buf.readUtf(64), buf.readBoolean(), buf.readBoolean(), buf.readVarInt()
        );
    }

    public static void handle(S2CBoosterShowPacket pkt, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHooks.startBoosterShow(pkt))
        );
        ctx.get().setPacketHandled(true);
    }
}
