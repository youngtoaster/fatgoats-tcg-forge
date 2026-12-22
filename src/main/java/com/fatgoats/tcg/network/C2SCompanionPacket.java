package com.fatgoats.tcg.network;

import com.fatgoats.tcg.quest.CompanionManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import java.util.UUID;
import java.util.function.Supplier;

/** Single-use receipt for the stack that opened the inspector. No client-specified card ID. */
public record C2SCompanionPacket(UUID receipt) {
    public static void encode(C2SCompanionPacket p,FriendlyByteBuf b){ b.writeUUID(p.receipt); }
    public static C2SCompanionPacket decode(FriendlyByteBuf b){return new C2SCompanionPacket(b.readUUID());}
    public static void handle(C2SCompanionPacket p,Supplier<NetworkEvent.Context> ctx){
        var context=ctx.get();
        context.enqueueWork(()->{
            var sender=context.getSender();
            if(sender!=null) CompanionManager.select(sender,p.receipt);
        });
        context.setPacketHandled(true);
    }
}
