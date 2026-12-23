package com.fatgoats.tcg.block;

import com.fatgoats.tcg.entity.SpectatorSeat;
import com.fatgoats.tcg.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import java.util.HashSet;

/** One kit, one owner. Build only into air and remember exactly which cells were supplied. */
public final class EclipseArenaBlock extends DuelArenaBlock implements EntityBlock {
    private static final int FLAGS=Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    public EclipseArenaBlock(Properties properties) { super(properties); }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ArenaJumbotronBlockEntity(pos, state);
    }

    @Override public void setPlacedBy(Level level,BlockPos pos,BlockState state,LivingEntity placer,ItemStack stack){
        super.setPlacedBy(level,pos,state,placer,stack);
        if(level instanceof ServerLevel server)build(server,pos,state);
    }

    // Legacy tables schedule this once on load, outside chunk deserialization.
    @Override public void tick(BlockState state,ServerLevel level,BlockPos pos,RandomSource random){
        build(level,pos,state);
    }

    private static void build(ServerLevel level,BlockPos core,BlockState state){
        if(!(level.getBlockEntity(core) instanceof ArenaJumbotronBlockEntity owner) || owner.parts!=null)return;
        owner.parts=new HashSet<>();
        var base=ModBlocks.COLISEUM_PART.get().defaultBlockState();
        for(var cell:ColiseumPlan.structure(state.getValue(FACING).getAxis()==Direction.Axis.X)){
            BlockPos pos=core.offset(cell.x(),cell.y(),cell.z());
            if(level.isOutsideBuildHeight(pos) || !level.getWorldBorder().isWithinBounds(pos))continue;
            var old=level.getBlockState(pos);
            if(!old.isAir())continue;
            var next=base.setValue(ColiseumPartBlock.PART,cell.part());
            Block.pushEntitiesUp(old,next,level,pos);
            if(level.setBlock(pos,next,FLAGS))owner.parts.add(pos.subtract(core).asLong());
        }
        owner.setChanged();
    }

    @Override public void onRemove(BlockState state,Level level,BlockPos core,BlockState replacement,boolean moving){
        if(!level.isClientSide && !state.is(replacement.getBlock())
                && level.getBlockEntity(core) instanceof ArenaJumbotronBlockEntity owner && owner.parts!=null){
            for(long key:owner.parts){
                BlockPos delta=BlockPos.of(key);
                if(Math.abs(delta.getX())>15 || Math.abs(delta.getZ())>15 || delta.getY()<0 || delta.getY()>11)continue;
                BlockPos pos=core.offset(delta);
                var part=level.getBlockState(pos);
                if(!part.is(ModBlocks.COLISEUM_PART.get()))continue;
                if(part.getValue(ColiseumPartBlock.PART).seat()){
                    for(var seat:level.getEntitiesOfClass(SpectatorSeat.class,new AABB(pos))){
                        seat.ejectPassengers();
                        seat.discard();
                    }
                }
                level.setBlock(pos,Blocks.AIR.defaultBlockState(),FLAGS);
            }
        }
        super.onRemove(state,level,core,replacement,moving);
    }
}
