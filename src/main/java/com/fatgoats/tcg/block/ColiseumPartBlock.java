package com.fatgoats.tcg.block;

import com.fatgoats.tcg.entity.SpectatorSeat;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import com.fatgoats.tcg.block.ColiseumPlan.Part;

/** Internal structure pieces. Only the kit has an item or drops. */
public final class ColiseumPartBlock extends Block {
    public static final EnumProperty<Part> PART=EnumProperty.create("part",Part.class);
    private static final VoxelShape FLOOR=box(0,0,0,16,2,16), HALF=box(0,0,0,16,8,16),
            FAN=box(2,0,2,14,20,14), X=box(6,0,0,10,16,16), Z=box(0,0,6,16,16,10);
    private static final VoxelShape NORTH=Shapes.or(HALF,box(0,8,14,16,16,16),box(0,8,2,2,10,14),box(14,8,2,16,10,14));
    private static final VoxelShape SOUTH=Shapes.or(HALF,box(0,8,0,16,16,2),box(0,8,2,2,10,14),box(14,8,2,16,10,14));
    private static final VoxelShape WEST=Shapes.or(HALF,box(14,8,0,16,16,16),box(2,8,0,14,10,2),box(2,8,14,14,10,16));
    private static final VoxelShape EAST=Shapes.or(HALF,box(0,8,0,2,16,16),box(2,8,0,14,10,2),box(2,8,14,14,10,16));
    public ColiseumPartBlock(Properties props){super(props);}
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder){
        builder.add(PART);
    }
    @Override public RenderShape getRenderShape(BlockState state){
        return switch(state.getValue(PART)){
            case SCREEN_X,SCREEN_Z,FAN->RenderShape.INVISIBLE;
            default->RenderShape.MODEL;
        };
    }
    @Override public VoxelShape getShape(BlockState state,BlockGetter level,BlockPos pos,CollisionContext ctx){
        return switch(state.getValue(PART)){
            case FLOOR,INLAY->FLOOR;
            case HALF->HALF;
            case NORTH->NORTH;
            case SOUTH->SOUTH;
            case WEST->WEST;
            case EAST->EAST;
            case FAN->FAN;
            case SCREEN_X->X;
            case SCREEN_Z->Z;
            default->Shapes.block();
        };
    }
    @Override public InteractionResult use(BlockState state,Level level,BlockPos pos,Player player,InteractionHand hand,BlockHitResult hit){
        if(!state.getValue(PART).seat() || player.isShiftKeyDown())return InteractionResult.PASS;
        if(!level.isClientSide)SpectatorSeat.sit(level,pos,player,state.getValue(PART));
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
