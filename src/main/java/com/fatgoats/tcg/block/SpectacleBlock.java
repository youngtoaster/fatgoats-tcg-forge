package com.fatgoats.tcg.block;

import com.fatgoats.tcg.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/** Diegetic animated EntityBlock powering all 10 v12.0.0 Grand Spectacle stations & walk-through gates! */
public class SpectacleBlock extends Block implements EntityBlock {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    private static final VoxelShape EMPTY = Shapes.empty();

    private final SpectacleBlockType type;
    private final VoxelShape shape;

    public SpectacleBlock(Properties props, SpectacleBlockType type) {
        super(props);
        this.type = type;
        this.shape = Shapes.box(0.04, 0.0, 0.04, 0.96, type.height, 0.96);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    public SpectacleBlockType getType() { return type; }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING); }
    @Nullable @Override public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        if (!PlaceableSupport.hasHeadroom(ctx.getLevel(), ctx.getClickedPos(), type.height)) return null;
        return defaultBlockState().setValue(FACING, PlaceableSupport.facingPlayer(ctx));
    }
    @Override public BlockState rotate(BlockState s, Rotation r) { return s.setValue(FACING, r.rotate(s.getValue(FACING))); }
    @Override public BlockState mirror(BlockState s, Mirror m) { return s.rotate(m.getRotation(s.getValue(FACING))); }
    @Override public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return shape; }
    @Override public VoxelShape getCollisionShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return type.walkThrough ? EMPTY : shape; }
    @Override public RenderShape getRenderShape(BlockState s) { return RenderShape.ENTITYBLOCK_ANIMATED; }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SpectacleBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> beType) {
        if (level.isClientSide) return null;
        if (type == SpectacleBlockType.DECK_PORTAL || type == SpectacleBlockType.WALKOUT_GATE) {
            return beType == ModBlockEntities.SPECTACLE.get()
                    ? (lvl, pos, st, be) -> SpectacleBlockEntity.serverTick(lvl, pos, st, (SpectacleBlockEntity) be)
                    : null;
        }
        return null;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (!level.isClientSide && player instanceof ServerPlayer sp && level instanceof ServerLevel sl
                && sl.getBlockEntity(pos) instanceof SpectacleBlockEntity be) {
            if (!sp.isAlive() || sp.isSpectator()) return InteractionResult.PASS;
            ItemStack held = sp.getItemInHand(hand);
            sp.swing(hand, true);
            switch (type) {
                case SUMMON_ALTAR -> be.summonInteract(sp, sl, held);
                case TOURNAMENT_BOARD -> be.tournamentInteract(sp, sl, sp.isShiftKeyDown());
                case DECK_PORTAL -> be.scanPlayer(sp, sl);
                case BOUNTY_BOARD -> be.bountyInteract(sp, sl, held);
                case PRESTIGE_SHRINE -> be.prestigeInteract(sp, sl, held);
                case PACK_CANNON -> be.cannonInteract(sp, sl, held);
                case SHOWCASE_RING -> be.carouselInteract(sp, sl, held);
                case WALKOUT_GATE -> be.triggerWalkout(sp, sl);
                case STREAK_KIOSK -> be.claimDailyStreak(sp, sl);
                case PHOTO_BOOTH -> be.takePhoto(sp, sl, held);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (!state.is(newState.getBlock()) && !level.isClientSide
                && level.getBlockEntity(pos) instanceof SpectacleBlockEntity be) {
            be.dropContents(level, pos);
        }
        super.onRemove(state, level, pos, newState, isMoving);
    }
}
