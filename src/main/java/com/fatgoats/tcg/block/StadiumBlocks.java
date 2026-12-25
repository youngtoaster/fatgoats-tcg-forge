package com.fatgoats.tcg.block;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

public final class StadiumBlocks {
    public static final VoxelShape CARPET = Shapes.box(0, 0, 0, 1, 0.125, 1);
    public static final VoxelShape PILLAR = Shapes.or(
            Shapes.box(0.0625, 0, 0.0625, 0.9375, 0.1875, 0.9375),
            Shapes.box(0.1875, 0.1875, 0.1875, 0.8125, 0.8125, 0.8125),
            Shapes.box(0.125, 0.8125, 0.125, 0.875, 1, 0.875));
    public static final VoxelShape LIGHT = Shapes.or(
            Shapes.box(0.0625, 0.5, 0.0625, 0.9375, 0.9375, 0.9375),
            Shapes.box(0.3125, 0.25, 0.3125, 0.6875, 0.5, 0.6875));
    public static final VoxelShape BLEACHER = Shapes.or(
            Shapes.box(0, 0, 0.5, 1, 0.5, 1),
            Shapes.box(0, 0.5, 0, 1, 0.95, 0.5));
    public static final VoxelShape RAIL = Shapes.box(0, 0, 0.40625, 1, 1, 0.59375);

    /** Non-cube stadium piece whose collision matches the remade silhouette. */
    public static class ShapedArenaBlock extends Block {
        private final VoxelShape shape;

        public ShapedArenaBlock(Properties props, VoxelShape shape) {
            super(props);
            this.shape = shape;
        }

        @Override
        public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
            return shape;
        }

        @Override
        public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
            return shape;
        }
    }

    /** Crystal-clear reinforced stadium spectator balcony glass. */
    public static class ArenaGlassBlock extends AbstractGlassBlock {
        public ArenaGlassBlock(Properties props) {
            super(props);
        }

        @Override
        public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
            return RAIL;
        }

        @Override
        public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
            return RAIL;
        }
    }

    /**
     * Central Jumbotron Camera Controller block seated in the stadium's overhead gantry.
     * Right-click to cycle the 3 giant screens between AUTO and Duel Tables #1..#4!
     */
    public static class ArenaJumbotronCoreBlock extends Block implements EntityBlock {
        public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

        public ArenaJumbotronCoreBlock(Properties props) {
            super(props);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.SOUTH));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(FACING);
        }

        @Nullable
        @Override
        public BlockState getStateForPlacement(BlockPlaceContext ctx) {
            return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
        }

        @Override
        public BlockState rotate(BlockState state, Rotation rot) {
            return state.setValue(FACING, rot.rotate(state.getValue(FACING)));
        }

        @Override
        public BlockState mirror(BlockState state, Mirror mirror) {
            return state.rotate(mirror.getRotation(state.getValue(FACING)));
        }

        @Override
        public RenderShape getRenderShape(BlockState state) {
            return RenderShape.MODEL;
        }

        @Nullable
        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new ArenaJumbotronBlockEntity(pos, state);
        }

        @Override
        public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            if (!level.isClientSide && level.getBlockEntity(pos) instanceof ArenaJumbotronBlockEntity be) {
                BlockPos link = be.getLinkedTablePos();
                level.playSound(null, pos, SoundEvents.UI_BUTTON_CLICK.get(), SoundSource.BLOCKS, 0.7f, 1.3f);
                if (link != null) {
                    player.displayClientMessage(Component.literal("✦ Jumbotron locked to Center Duel Table (" + link.getX() + ", " + link.getY() + ", " + link.getZ() + ")").withStyle(ChatFormatting.AQUA), true);
                } else {
                    player.displayClientMessage(Component.literal("✦ Jumbotron auto-monitoring nearest Duel Table.").withStyle(ChatFormatting.AQUA), true);
                }
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
    }

    private StadiumBlocks() {}
}
