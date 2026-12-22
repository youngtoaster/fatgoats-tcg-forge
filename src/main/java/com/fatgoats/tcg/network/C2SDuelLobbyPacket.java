package com.fatgoats.tcg.network;

import com.fatgoats.tcg.quest.PvPDuelManager;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record C2SDuelLobbyPacket(int action, BlockPos arenaPos, String targetName) {
    public static final int NPC_BATTLE = 0;
    public static final int SEND_CHALLENGE = 1;
    public static final int ACCEPT = 2;
    public static final int FLEE = 3;

    public static void encode(C2SDuelLobbyPacket p, FriendlyByteBuf buf) {
        buf.writeVarInt(p.action);
        buf.writeBlockPos(p.arenaPos);
        buf.writeUtf(p.targetName, 32);
    }

    public static C2SDuelLobbyPacket decode(FriendlyByteBuf buf) {
        return new C2SDuelLobbyPacket(buf.readVarInt(), buf.readBlockPos(), buf.readUtf(32));
    }

    public static void handle(C2SDuelLobbyPacket pkt, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer sp = ctx.get().getSender();
            if (sp == null) return;
            if (pkt.action==NPC_BATTLE || pkt.action==SEND_CHALLENGE) {
                if (!pkt.arenaPos.closerToCenterThan(sp.position(),7) || !sp.level().hasChunkAt(pkt.arenaPos)
                        || !(sp.level().getBlockState(pkt.arenaPos).getBlock() instanceof com.fatgoats.tcg.block.DuelArenaBlock)) return;
            }
            switch (pkt.action) {
                case NPC_BATTLE -> {
                    int diff = 0;
                    try { diff = Math.max(0, Math.min(2, Integer.parseInt(pkt.targetName.trim()))); } catch (Exception ignored) {}
                    PvPDuelManager.startNpcDuel(sp, pkt.arenaPos, diff);
                }
                case SEND_CHALLENGE -> PvPDuelManager.sendChallenge(sp, pkt.arenaPos, pkt.targetName);
                case ACCEPT -> PvPDuelManager.acceptChallenge(sp);
                case FLEE -> PvPDuelManager.fleeChallenge(sp);
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
