package com.fatgoats.tcg.network;

import com.fatgoats.tcg.client.ClientHooks;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public record S2CSyncAdminConfigPacket(CompoundTag configTag, List<String> onlinePlayers, boolean openScreen) {
    public static void encode(S2CSyncAdminConfigPacket p, FriendlyByteBuf buf) {
        buf.writeNbt(p.configTag);
        buf.writeVarInt(p.onlinePlayers.size());
        for (String name : p.onlinePlayers) buf.writeUtf(name, 32);
        buf.writeBoolean(p.openScreen);
    }

    public static S2CSyncAdminConfigPacket decode(FriendlyByteBuf buf) {
        CompoundTag tag = buf.readNbt();
        int n = buf.readVarInt();
        List<String> list = new ArrayList<>();
        for (int i = 0; i < n; i++) list.add(buf.readUtf(32));
        boolean open = buf.readBoolean();
        return new S2CSyncAdminConfigPacket(tag == null ? new CompoundTag() : tag, list, open);
    }

    public static void handle(S2CSyncAdminConfigPacket pkt, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHooks.syncAdminConfig(pkt.configTag, pkt.onlinePlayers, pkt.openScreen))
        );
        ctx.get().setPacketHandled(true);
    }
}
