package com.fatgoats.tcg.network;

import com.fatgoats.tcg.client.ClientHooks;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Broadcast to tracking spectators AND both duelists whenever a table duel updates!
 * Powers tiny player shrinking, floating table card slots, 3D battle animations,
 * tabletop scoreboard, AND giant outside-world stat/LP holograms!
 */
public record S2CTableDuelPacket(String duelId, CompoundTag state, boolean ended) {
    public static void encode(S2CTableDuelPacket p, FriendlyByteBuf buf) {
        buf.writeUtf(p.duelId, 48);
        buf.writeNbt(p.state);
        buf.writeBoolean(p.ended);
    }

    public static S2CTableDuelPacket decode(FriendlyByteBuf buf) {
        String id = buf.readUtf(48);
        CompoundTag t = buf.readNbt();
        return new S2CTableDuelPacket(id, t == null ? new CompoundTag() : t, buf.readBoolean());
    }

    public static void handle(S2CTableDuelPacket pkt, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHooks.syncTableDuel(pkt.duelId, pkt.state, pkt.ended))
        );
        ctx.get().setPacketHandled(true);
    }
}
