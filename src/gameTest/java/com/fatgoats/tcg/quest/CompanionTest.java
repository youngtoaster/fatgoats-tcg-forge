package com.fatgoats.tcg.quest;

import com.fatgoats.tcg.data.CardHelper;
import com.fatgoats.tcg.data.FlightSequence;
import com.fatgoats.tcg.network.S2CCompanionPacket;
import io.netty.buffer.Unpooled;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("fatgoats")
@PrefixGameTestTemplate(false)
public class CompanionTest {
    @GameTest(template="empty",timeoutTicks=270)
    public static void summonSwapRecall(GameTestHelper h) {
        var level=h.getLevel();
        var players=level.getServer().getPlayerList();
        var connection=new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND);
        var channel=new io.netty.channel.embedded.EmbeddedChannel(connection);
        var p=new net.minecraft.server.level.ServerPlayer(level.getServer(),level,
                new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"RiftTest"));
        players.placeNewPlayer(connection,p);
        var inv=p.getInventory();
        inv.selected=0;
        var a=CardHelper.createStack("camila",3,true,0);
        CardHelper.setSleeve(a,3);
        var b=CardHelper.createStack("donovan",1,false,9);
        inv.setItem(0,a);inv.setItem(40,b);
        Runnable main=()->CompanionManager.select(p,CompanionManager.inspect(p,InteractionHand.MAIN_HAND).payload().getUUID("Receipt"));
        Runnable off=()->CompanionManager.select(p,CompanionManager.inspect(p,InteractionHand.OFF_HAND).payload().getUUID("Receipt"));
        var stale=CompanionManager.inspect(p,InteractionHand.MAIN_HAND).payload().getUUID("Receipt");
        inv.selected=1;
        CompanionManager.select(p,stale);
        inv.selected=0;
        CompanionManager.select(p,stale);
        h.assertTrue(CompanionManager.snapshot(p).card().isEmpty(),"stale inspector summoned");
        for(int i=1;i<36;i++)inv.setItem(i,new ItemStack(Items.STONE));
        main.run();
        h.assertTrue(a.getCount()==3 && CardHelper.flight(a)==null,"full inventory split a stack");
        inv.setItem(1,ItemStack.EMPTY);
        p.setYRot(67);p.setXRot(-12);
        main.run();
        var snapshot=CompanionManager.snapshot(p);
        var link=CardHelper.flight(a);
        h.assertTrue(snapshot.launch().equals(new FlightSequence.Launch(67,-12,true)),"incorrect launch");
        p.setYRot(-104);p.setXRot(55);
        h.runAfterDelay(17,()->{
            var mid=CompanionManager.snapshot(p);
            var buf=new FriendlyByteBuf(Unpooled.buffer());
            S2CCompanionPacket.encode(mid,buf);
            var tracked=S2CCompanionPacket.decode(buf);
            buf.release();
            h.assertTrue(tracked.equals(mid) && tracked.age()>0 && tracked.age()<FlightSequence.FLY
                    && tracked.launch().equals(snapshot.launch()),"late viewer missed cast direction");
        });
        h.assertTrue(snapshot.card().equals("camila") && snapshot.link().equals(link),"missing projection");
        h.assertTrue(a.getCount()==1 && inv.getItem(1).getCount()==2 && CardHelper.flight(inv.getItem(1))==null
                && CardHelper.getSleeve(inv.getItem(1))==3 && CardHelper.isFoil(inv.getItem(1)),"copy isolation");
        h.runAfterDelay(FlightSequence.FLY+3,()->{
            var packet=CompanionManager.snapshot(p);
            var buf=new FriendlyByteBuf(Unpooled.buffer());
            S2CCompanionPacket.encode(packet,buf);
            h.assertTrue(S2CCompanionPacket.decode(buf).equals(packet) && packet.age()==FlightSequence.FLY,"late track");
            buf.release();
            p.setYRot(-104);p.setXRot(55);
            off.run();
            h.assertTrue(CompanionManager.snapshot(p).launch().equals(new FlightSequence.Launch(-104,15,true)),
                    "recall must capture its own direction");
            h.assertTrue(CompanionManager.snapshot(p).returning() && CardHelper.flight(b)==null,"overlapping swap");
        });
        h.runAfterDelay(108,()->{
            var current=CompanionManager.snapshot(p);
            h.assertTrue(!current.launch().rightHand(),"offhand cast on wrong side");
            h.assertTrue(current.card().equals("donovan") && current.link().equals(CardHelper.flight(b))
                    && CardHelper.flight(a)==null && CardHelper.getSleeve(a)==3 && CardHelper.isFoil(a),"swap "+current+" source="+a.getTag()+" target="+b.getTag());
        });
        h.runAfterDelay(164,off);
        h.runAfterDelay(216,()->{
            h.assertTrue(CompanionManager.snapshot(p).card().isEmpty() && CardHelper.flight(b)==null
                && CardHelper.getGrade(b)==9,"recall");
            main.run();inv.setItem(0,ItemStack.EMPTY);
        });
        h.runAfterDelay(220,()->{
            h.assertTrue(CompanionManager.snapshot(p).card().isEmpty(),"missing source still projected");
            players.remove(p);channel.finishAndReleaseAll();h.succeed();
        });
    }
}
