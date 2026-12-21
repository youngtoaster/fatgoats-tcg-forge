package com.fatgoats.tcg.network;

import com.fatgoats.tcg.quest.TradeManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record C2STradePacket(int action, int arg) {
    public static final int ADD_FIRST_CARD = 0;
    public static final int ADD_SLOT_CARD = 1;
    public static final int REMOVE_OFFER = 2;
    public static final int ADJUST_SHARDS = 3;
    public static final int TOGGLE_READY = 4;
    public static final int CANCEL = 5;

    public static void encode(C2STradePacket p, FriendlyByteBuf buf) {
        buf.writeVarInt(p.action);
        buf.writeVarInt(p.arg);
    }

    public static C2STradePacket decode(FriendlyByteBuf buf) {
        return new C2STradePacket(buf.readVarInt(), buf.readVarInt());
    }

    public static void handle(C2STradePacket pkt, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer sp = ctx.get().getSender();
            if (sp != null) TradeManager.handleAction(sp, pkt.action, pkt.arg);
        });
        ctx.get().setPacketHandled(true);
    }
}
