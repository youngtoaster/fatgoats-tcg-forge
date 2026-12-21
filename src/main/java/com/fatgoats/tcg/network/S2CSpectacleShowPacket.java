package com.fatgoats.tcg.network;

import com.fatgoats.tcg.client.ClientHooks;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Syncs world-space spectacles & cutscenes to all nearby players:
 *  - KIND_AIRDROP (0): Parachute Golden TCG Supply Crate descending from sky
 *  - KIND_METEOR  (1): Blazing Cosmic Card Meteor streaking across sky & crashing
 *  - KIND_FINISHER(2): Signature Ultimate Finisher Cutscene (5 distinct elemental 3D VFX!)
 *  - KIND_DRONE_ROLL(3): Joyful 360° barrel-roll spark celebration on player's Holo-Drone
 *  - KIND_SCAN    (4): Card-Scanner Archway holographic badge popup
 */
public record S2CSpectacleShowPacket(
        int kind, double x, double y, double z,
        int colorRgb, int subKind, int entityId, String label, String cardId
) {
    public static final int KIND_AIRDROP = 0;
    public static final int KIND_METEOR = 1;
    public static final int KIND_FINISHER = 2;
    public static final int KIND_DRONE_ROLL = 3;
    public static final int KIND_SCAN = 4;

    public static final int FIN_CROWN = 0;
    public static final int FIN_LIGHTNING = 1;
    public static final int FIN_ECLIPSE = 2;
    public static final int FIN_PRISM = 3;
    public static final int FIN_METEOR = 4;

    public static void encode(S2CSpectacleShowPacket p, FriendlyByteBuf buf) {
        buf.writeVarInt(p.kind);
        buf.writeDouble(p.x);
        buf.writeDouble(p.y);
        buf.writeDouble(p.z);
        buf.writeInt(p.colorRgb);
        buf.writeVarInt(p.subKind);
        buf.writeVarInt(p.entityId);
        buf.writeUtf(p.label == null ? "" : p.label, 96);
        buf.writeUtf(p.cardId == null ? "" : p.cardId, 64);
    }

    public static S2CSpectacleShowPacket decode(FriendlyByteBuf buf) {
        return new S2CSpectacleShowPacket(
                buf.readVarInt(), buf.readDouble(), buf.readDouble(), buf.readDouble(),
                buf.readInt(), buf.readVarInt(), buf.readVarInt(), buf.readUtf(96), buf.readUtf(64)
        );
    }

    public static void handle(S2CSpectacleShowPacket pkt, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHooks.startSpectacleShow(pkt))
        );
        ctx.get().setPacketHandled(true);
    }
}
