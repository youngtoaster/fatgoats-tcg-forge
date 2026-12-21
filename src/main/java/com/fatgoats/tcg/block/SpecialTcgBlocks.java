package com.fatgoats.tcg.block;

import com.fatgoats.tcg.network.ModNetwork;
import com.fatgoats.tcg.network.S2COpenScreenPacket;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Interactive 3D TCG Station Blocks:
 *   #8  VendingStandBlock  (full animated 3D card/pack vending cabinet!)
 *   #9  FusionAnvilBlock   (opens FusionAnvilScreen to fuse 2 same-rarity cards!)
 *   #10 GachaMachineBlock  (full animated 3D capsule gachapon cabinet!)
 */
public final class SpecialTcgBlocks {
    private static final VoxelShape TALL_MACHINE = Shapes.box(0.05, 0.0, 0.05, 0.95, 1.0, 0.95);

    /** #8 TCG Vending Stand — Stock cards, buy packs & sell cards with full 3D dispense animations! */
    public static class VendingStandBlock extends Block implements EntityBlock {
        public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

        public VendingStandBlock(Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
        }

        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING); }
        @Nullable @Override public BlockState getStateForPlacement(BlockPlaceContext ctx) { return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite()); }
        @Override public BlockState rotate(BlockState s, Rotation r) { return s.setValue(FACING, r.rotate(s.getValue(FACING))); }
        @Override public BlockState mirror(BlockState s, Mirror m) { return s.rotate(m.getRotation(s.getValue(FACING))); }
        @Override public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return TALL_MACHINE; }
        @Override public RenderShape getRenderShape(BlockState s) { return RenderShape.ENTITYBLOCK_ANIMATED; }
        @Nullable @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new StationMachineBlockEntity(pos, state); }

        @Override
        public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            if (!level.isClientSide && player instanceof ServerPlayer sp && level instanceof ServerLevel sl) {
                ModNetwork.sendToPlayer(sp, S2COpenScreenPacket.gachaOrSpecial(S2COpenScreenPacket.VENDING, pos));
                sl.playSound(null, pos, SoundEvents.WOODEN_BUTTON_CLICK_ON, SoundSource.BLOCKS, 0.7f, 1.25f);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
    }

    /** #9 Card Fusion Anvil — Fuse 2 same-rarity cards into a higher-rarity or Foil card! */
    public static class FusionAnvilBlock extends Block {
        public FusionAnvilBlock(Properties p) { super(p); }

        @Override
        public RenderShape getRenderShape(BlockState s) { return RenderShape.MODEL; }

        @Override
        public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            if (!level.isClientSide && player instanceof ServerPlayer sp) {
                level.playSound(null, pos, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 0.65f, 1.3f);
                ModNetwork.sendToPlayer(sp, S2COpenScreenPacket.gachaOrSpecial(S2COpenScreenPacket.FUSION, pos));
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
    }

    /** #10 Pack Gacha Machine — Full 3D spinning capsule gachapon cabinet! */
    public static class GachaMachineBlock extends Block implements EntityBlock {
        public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

        public GachaMachineBlock(Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
        }

        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING); }
        @Nullable @Override public BlockState getStateForPlacement(BlockPlaceContext ctx) { return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite()); }
        @Override public BlockState rotate(BlockState s, Rotation r) { return s.setValue(FACING, r.rotate(s.getValue(FACING))); }
        @Override public BlockState mirror(BlockState s, Mirror m) { return s.rotate(m.getRotation(s.getValue(FACING))); }
        @Override public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return TALL_MACHINE; }
        @Override public RenderShape getRenderShape(BlockState s) { return RenderShape.ENTITYBLOCK_ANIMATED; }
        @Nullable @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new StationMachineBlockEntity(pos, state); }

        @Override
        public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            if (!level.isClientSide && player instanceof ServerPlayer sp) {
                level.playSound(null, pos, SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.BLOCKS, 0.7f, 1.4f);
                ModNetwork.sendToPlayer(sp, S2COpenScreenPacket.gachaOrSpecial(S2COpenScreenPacket.GACHA, pos));
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
    }

    private SpecialTcgBlocks() {}
}
