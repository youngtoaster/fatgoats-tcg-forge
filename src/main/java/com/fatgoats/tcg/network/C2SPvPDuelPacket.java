package com.fatgoats.tcg.network;

import com.fatgoats.tcg.quest.PvPDuelManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record C2SPvPDuelPacket(int action, String cardId) {
    public static final int ATTACK = 0;
    public static final int GUARD = 1;
    public static final int ULTIMATE = 2;
    public static final int FORFEIT = 3;
    public static final int PLACE_CARD = 4;
    public static final int TOGGLE_MODE = 5;
    public static final int RELAY = 6;
    public static final int SKILL = 7;

    public C2SPvPDuelPacket(int action) {
        this(action, "");
    }

    public static void encode(C2SPvPDuelPacket p, FriendlyByteBuf buf) {
        buf.writeVarInt(p.action);
        buf.writeUtf(p.cardId, 64);
    }

    public static C2SPvPDuelPacket decode(FriendlyByteBuf buf) {
        return new C2SPvPDuelPacket(buf.readVarInt(), buf.readUtf(64));
    }

    public static void handle(C2SPvPDuelPacket pkt, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer sp = ctx.get().getSender();
            if (sp != null) PvPDuelManager.handleAction(sp, pkt.action, pkt.cardId);
        });
        ctx.get().setPacketHandled(true);
    }
}
