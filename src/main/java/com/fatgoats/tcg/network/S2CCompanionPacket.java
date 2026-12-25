package com.fatgoats.tcg.network;

import com.fatgoats.tcg.client.render.CompanionRenderer;
import com.fatgoats.tcg.data.FlightSequence.Launch;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import java.util.UUID;
import java.util.function.Supplier;

public record S2CCompanionPacket(UUID owner,UUID link,String card,boolean foil,int grade,int sleeve,
                                 boolean returning,int age,Launch launch,int finish) {
    public static S2CCompanionPacket clear(UUID owner){
        return new S2CCompanionPacket(owner,owner,"",false,0,0,false,0,new Launch(0,0,true),0);
    }
    public static void encode(S2CCompanionPacket p,FriendlyByteBuf b){
        b.writeUUID(p.owner); b.writeUUID(p.link); b.writeUtf(p.card,64);
        b.writeBoolean(p.foil); b.writeVarInt(p.grade); b.writeVarInt(p.sleeve);
        b.writeBoolean(p.returning); b.writeVarInt(p.age);
        b.writeFloat(p.launch.yaw()); b.writeFloat(p.launch.pitch()); b.writeBoolean(p.launch.rightHand());
        b.writeVarInt(p.finish);
    }
    public static S2CCompanionPacket decode(FriendlyByteBuf b){
        return new S2CCompanionPacket(b.readUUID(),b.readUUID(),b.readUtf(64),b.readBoolean(),
                b.readVarInt(),b.readVarInt(),b.readBoolean(),b.readVarInt(),
                new Launch(b.readFloat(),b.readFloat(),b.readBoolean()), b.readVarInt());
    }
    public static void handle(S2CCompanionPacket p,Supplier<NetworkEvent.Context> ctx){
        ctx.get().enqueueWork(()-> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,()->()->CompanionRenderer.receive(p)));
        ctx.get().setPacketHandled(true);
    }
}
