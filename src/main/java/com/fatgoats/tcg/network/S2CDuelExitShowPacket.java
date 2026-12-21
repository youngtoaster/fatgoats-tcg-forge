package com.fatgoats.tcg.network;

import com.fatgoats.tcg.client.ClientHooks;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Triggers the Duel Exit shoot-out grow-back cinematic (0.18x -> 1.0x!)
 * AND the 15-second overhead WINNER (crazy bright gold aura!) / LOSER (red aura!) sign!
 */
public record S2CDuelExitShowPacket(
        int entityId,
        String uuidStr,
        boolean isWinner,
        double startX, double startY, double startZ,
        double destX, double destY, double destZ
) {
    public static void encode(S2CDuelExitShowPacket p, FriendlyByteBuf buf) {
        buf.writeVarInt(p.entityId);
        buf.writeUtf(p.uuidStr, 48);
        buf.writeBoolean(p.isWinner);
        buf.writeDouble(p.startX);
        buf.writeDouble(p.startY);
        buf.writeDouble(p.startZ);
        buf.writeDouble(p.destX);
        buf.writeDouble(p.destY);
        buf.writeDouble(p.destZ);
    }

    public static S2CDuelExitShowPacket decode(FriendlyByteBuf buf) {
        return new S2CDuelExitShowPacket(
                buf.readVarInt(),
                buf.readUtf(48),
                buf.readBoolean(),
                buf.readDouble(), buf.readDouble(), buf.readDouble(),
                buf.readDouble(), buf.readDouble(), buf.readDouble()
        );
    }

    public static void handle(S2CDuelExitShowPacket pkt, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHooks.startDuelExitShow(pkt))
        );
        ctx.get().setPacketHandled(true);
    }
}
