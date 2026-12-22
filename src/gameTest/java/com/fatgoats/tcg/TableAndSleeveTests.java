package com.fatgoats.tcg;

import com.fatgoats.tcg.block.DuelBoundary;
import com.fatgoats.tcg.capability.PlayerCardData;
import com.fatgoats.tcg.data.*;
import com.fatgoats.tcg.network.S2CSleeveShowPacket;
import com.fatgoats.tcg.registry.*;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.*;
import net.minecraftforge.gametest.*;

@GameTestHolder("fatgoats")
@PrefixGameTestTemplate(false)
public class TableAndSleeveTests {
    @GameTest(template="empty")
    public static void roster(GameTestHelper h) {
        var player = h.makeMockSurvivalPlayer();
        var data = new PlayerCardData();
        data.getSquad().add("aaron");
        h.assertTrue(DuelRoster.available(player, data).isEmpty(), "stale squad");
        player.getInventory().setItem(0,CardHelper.createStack("camila", 3, true, 0));
        var roster = DuelRoster.available(player, data);
        h.assertTrue(roster.size()==1 && roster.contains(ModCards.get("camila")), "carried card");
        data.unlock("camila");
        data.unlock("toaster");
        h.assertTrue(DuelRoster.available(player,data).size()==2, "dedupe and unlock");
        h.succeed();
    }

    @GameTest(template="empty")
    public static void sleeves(GameTestHelper h) {
        var inv = h.makeMockSurvivalPlayer().getInventory();
        inv.setItem(0,CardHelper.createStack("camila", 3, true, 0));
        h.assertTrue(SleeveApplication.apply(inv,0,3,false)==-2,"missing tool");
        inv.setItem(1,new ItemStack(ModItems.CARD_SLEEVE.get(),2));
        for(int i=2;i<36;i++) inv.setItem(i,new ItemStack(Items.STONE));
        h.assertTrue(SleeveApplication.apply(inv,0,3,false)==-1,"full inventory");
        h.assertTrue(inv.getItem(0).getCount()==3 && inv.getItem(1).getCount()==2,"atomic failure");
        inv.setItem(7,ItemStack.EMPTY);
        h.assertTrue(SleeveApplication.apply(inv,0,3,false)==7,"destination");
        h.assertTrue(inv.getItem(0).getCount()==2 && CardHelper.getSleeve(inv.getItem(0))==0,"only one raw");
        h.assertTrue(inv.getItem(1).getCount()==1 && CardHelper.getSleeve(inv.getItem(7))==3 && CardHelper.isFoil(inv.getItem(7)), "foil + sleeve");
        h.assertTrue(SleeveApplication.apply(inv,7,3,false)==-3,"already protected");
        h.assertTrue(SleeveApplication.apply(inv,0,2,false)==1, "last sleeve slot");
        h.assertTrue(SleeveApplication.apply(inv,0,4,true)==0, "single card");
        var receipt = new S2CSleeveShowPacket(14,"camila",true,3,0,7);
        var buffer = new FriendlyByteBuf(Unpooled.buffer());
        S2CSleeveShowPacket.encode(receipt,buffer);
        h.assertTrue(receipt.equals(S2CSleeveShowPacket.decode(buffer)) && !buffer.isReadable(),"receipt");
        buffer.release();
        h.succeed();
    }

    @GameTest(template="empty")
    public static void coliseum(GameTestHelper h) {
        var center=h.absolutePos(new BlockPos(5,2,5));
        var level=h.getLevel();
        var player=h.makeMockPlayer();
        player.getAbilities().instabuild=true;
        player.setPos(Vec3.atBottomCenterOf(center.west(3)));
        var marker=center.east(2);
        level.setBlockAndUpdate(marker,net.minecraft.world.level.block.Blocks.GOLD_BLOCK.defaultBlockState());
        ItemStack kit=new ItemStack(ModItems.DUEL_STADIUM_KIT.get());
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,kit);
        var hit=new BlockHitResult(Vec3.atBottomCenterOf(center),net.minecraft.core.Direction.UP,center.below(),false);
        var use=new net.minecraft.world.item.context.UseOnContext(player,net.minecraft.world.InteractionHand.MAIN_HAND,hit);
        h.assertTrue(kit.useOn(use).consumesAction(),"kit placement rejected");
        h.assertTrue(level.getBlockState(center).is(ModBlocks.ECLIPSE_ARENA.get()),"wrong center");
        h.assertTrue(level.getBlockEntity(center) instanceof com.fatgoats.tcg.block.ArenaJumbotronBlockEntity,"controller");
        h.assertTrue(level.getBlockState(marker).is(net.minecraft.world.level.block.Blocks.GOLD_BLOCK),"overwrote terrain");
        h.assertTrue(level.getBlockState(center.west()).isAir(),"unexpected arena blocks");
        level.destroyBlock(center,false);
        h.assertTrue(level.getBlockEntity(center)==null && level.getBlockState(marker).is(net.minecraft.world.level.block.Blocks.GOLD_BLOCK),"cleanup");
        h.succeed();
    }

    @GameTest(template="empty")
    public static void collision(GameTestHelper h) {
        BlockPos center = new BlockPos(5,2,5);
        h.setBlock(center, ModBlocks.DUEL_ARENA.get());
        var pos = h.absolutePos(center);
        h.assertTrue(h.getLevel().getBlockState(pos.west(2)).isAir(), "test floor must be below the field");
        var merchant = h.spawn(ModEntities.CARD_MERCHANT.get(), 3,2,5);
        var player = h.makeMockSurvivalPlayer();
        for (var e : new LivingEntity[]{merchant, player}) {
            e.setPos(pos.getX()-1, pos.getY(), pos.getZ()+0.5);
            e.move(MoverType.SELF,new Vec3(2,0,0));
            h.assertTrue(e.getBoundingBox().maxX <= pos.getX()+0.0001,"walked through table "+e);
            e.setPos(pos.getX()-1, pos.getY()+1.2, pos.getZ()+0.5);
            e.move(MoverType.SELF,new Vec3(2,0,0));
            h.assertTrue(e.getBoundingBox().maxX <= pos.getX()+0.0001,"jumped on table "+e);
            e.setPos(pos.getX()+0.5,pos.getY()+3,pos.getZ()+0.5);
            e.fallDistance=1.5f;
            e.move(MoverType.SELF,new Vec3(0,-2,0));
            h.assertTrue(!e.getBoundingBox().intersects(new AABB(pos).expandTowards(0,0.6,0)), "standing on table "+e);
            var bounds = DuelBoundary.field(pos);
            for (var offset : new Vec3[]{new Vec3(-2,0,0), new Vec3(2,0,0), new Vec3(0,0,2), new Vec3(0,0,-2)}) {
                e.setPos(Vec3.atBottomCenterOf(pos).add(offset));
                DuelBoundary.keepOutside(e,bounds);
                h.assertTrue(!e.getBoundingBox().intersects(bounds),"inside live field "+e);
            }
        }
        h.succeed();
    }
}
