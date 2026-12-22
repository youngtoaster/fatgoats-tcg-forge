package com.fatgoats.tcg.quest;

import com.fatgoats.tcg.data.CardHelper;
import com.fatgoats.tcg.data.SummonSequence;
import com.fatgoats.tcg.network.C2SPvPDuelPacket;
import com.fatgoats.tcg.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("fatgoats")
@PrefixGameTestTemplate(false)
public class PlaySequenceTest {
    @GameTest(template="empty",timeoutTicks=180)
    public static void stagedPlay(GameTestHelper h) {
        var center=new BlockPos(5,2,5);
        h.setBlock(center,ModBlocks.DUEL_ARENA.get());
        var pos=h.absolutePos(center);
        // Forge sends registry data on login. Vanilla's mock connection has no pipeline.
        var level=h.getLevel();
        var players=level.getServer().getPlayerList();
        var connection=new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND);
        var channel=new io.netty.channel.embedded.EmbeddedChannel(connection);
        var player=new net.minecraft.server.level.ServerPlayer(level.getServer(),level,
                new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"DuelTest"));
        players.placeNewPlayer(connection,player);
        player.setPos(Vec3.atBottomCenterOf(pos.west(4)));
        player.getInventory().setItem(0,CardHelper.createStack("camila",1,false,0));
        PvPDuelManager.startNpcDuel(player,pos,0);
        h.runAfterDelay(53,()->{
            var opening=PvPDuelManager.trackingPacket(player).state();
            h.assertTrue(opening.getBoolean("Shrunk") && opening.getInt("SummonSeqB")==1,"NPC opening");
            PvPDuelManager.handleAction(player,C2SPvPDuelPacket.PLACE_CARD,"camila");
            var play=PvPDuelManager.trackingPacket(player).state();
            h.assertTrue(play.getInt("SummonAgeA")==0 && play.getInt("SummonAgeB")>0
                    && play.getString("CardA").equals("camila"),"independent reveals");
            h.runAfterDelay(SummonSequence.READY-2,()->{
                PvPDuelManager.handleAction(player,C2SPvPDuelPacket.GUARD,"");
                var pending=PvPDuelManager.trackingPacket(player).state();
                h.assertTrue(pending.getBoolean("TurnA") && !pending.getBoolean("GuardA")
                        && pending.getInt("SummonAgeA")>=SummonSequence.TURN,"guard interrupted turn");
            });
            h.runAfterDelay(SummonSequence.READY+2,()->{
                PvPDuelManager.handleAction(player,C2SPvPDuelPacket.GUARD,"");
                var ready=PvPDuelManager.trackingPacket(player).state();
                h.assertTrue(!ready.getBoolean("TurnA") && ready.getBoolean("GuardA"),"action did not unlock");
                PvPDuelManager.handleAction(player,C2SPvPDuelPacket.FORFEIT,"");
                players.remove(player);
                channel.finishAndReleaseAll();
                h.succeed();
            });
        });
    }
}
