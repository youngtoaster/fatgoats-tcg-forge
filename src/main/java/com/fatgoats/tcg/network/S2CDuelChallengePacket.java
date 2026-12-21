package com.fatgoats.tcg.network;

import com.fatgoats.tcg.client.ClientHooks;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Dual-purpose lobby/challenge packet:
 *   mode = 0 : Open DuelLobbyScreen with nearby players within 10 blocks (+ NPC Battle button)
 *   mode = 1 : Open DuelChallengeScreen popup on the challenged player ("FIGHT" / "FLEE")
 */
public record S2CDuelChallengePacket(int mode, BlockPos arenaPos, String challengerName, List<String> nearbyPlayers) {
    public static final int OPEN_LOBBY = 0;
    public static final int OPEN_CHALLENGE = 1;

    public static void encode(S2CDuelChallengePacket p, FriendlyByteBuf buf) {
        buf.writeVarInt(p.mode);
        buf.writeBlockPos(p.arenaPos);
        buf.writeUtf(p.challengerName, 32);
        buf.writeVarInt(p.nearbyPlayers.size());
        for (String s : p.nearbyPlayers) buf.writeUtf(s, 32);
    }

    public static S2CDuelChallengePacket decode(FriendlyByteBuf buf) {
        int mode = buf.readVarInt();
        BlockPos pos = buf.readBlockPos();
        String chall = buf.readUtf(32);
        int n = buf.readVarInt();
        List<String> list = new ArrayList<>();
        for (int i = 0; i < n; i++) list.add(buf.readUtf(32));
        return new S2CDuelChallengePacket(mode, pos, chall, list);
    }

    public static void handle(S2CDuelChallengePacket pkt, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHooks.openDuelPrompt(pkt))
        );
        ctx.get().setPacketHandled(true);
    }
}
