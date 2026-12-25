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
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Shared diegetic EntityBlock powering all 10 interactive animated 3D TCG Arcade & Collector objects!
 * Zero menu screens — every interaction maps directly onto physical buttons, levers, dials & mats.
 */
public class ArcadeObjectBlock extends Block implements EntityBlock {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    private final ArcadeObjectType type;
    private final VoxelShape shape;

    public ArcadeObjectBlock(Properties props, ArcadeObjectType type) {
        super(props);
        this.type = type;
        this.shape = Shapes.box(0.05, 0.0, 0.05, 0.95, type.shapeHeight, 0.95);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    public ArcadeObjectType getType() { return type; }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING); }
    @Nullable @Override public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        if (!PlaceableSupport.hasHeadroom(ctx.getLevel(), ctx.getClickedPos(), type.shapeHeight)) return null;
        return defaultBlockState().setValue(FACING, PlaceableSupport.facingPlayer(ctx));
    }
    @Override public BlockState rotate(BlockState s, Rotation r) { return s.setValue(FACING, r.rotate(s.getValue(FACING))); }
    @Override public BlockState mirror(BlockState s, Mirror m) { return s.rotate(m.getRotation(s.getValue(FACING))); }
    @Override public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return shape; }
    @Override public VoxelShape getCollisionShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return shape; }
    @Override public RenderShape getRenderShape(BlockState s) { return RenderShape.ENTITYBLOCK_ANIMATED; }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ArcadeObjectBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> beType) {
        if (level.isClientSide || type != ArcadeObjectType.AUCTION_PODIUM) return null;
        return beType == ModBlockEntities.ARCADE_OBJECT.get()
                ? (lvl, pos, st, be) -> ArcadeObjectBlockEntity.serverTick(lvl, pos, st, (ArcadeObjectBlockEntity) be)
                : null;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (!level.isClientSide && player instanceof ServerPlayer sp && level instanceof ServerLevel sl
                && sl.getBlockEntity(pos) instanceof ArcadeObjectBlockEntity be) {
            if (!sp.isAlive() || sp.isSpectator()) return InteractionResult.PASS;
            Direction facing = state.getValue(FACING);
            Vec3 local = SpecialTcgBlocks.toMachineLocal(pos, facing, hit.getLocation());
            ItemStack held = sp.getItemInHand(hand);
            sp.swing(hand, true);

            switch (type) {
                case CLAW_MACHINE -> {
                    // Joystick sits at y=0.76..0.94, x=-0.20; DROP button sits lower-right!
                    if (local.y < 1.05 && local.x < 0.0) {
                        int dx = local.x < -0.22 ? -1 : 1;
                        int dz = (local.y < 0.78) ? 1 : -1;
                        be.clawNudge(sp, sl, dx, dz);
                    } else if (sp.isShiftKeyDown()) {
                        be.clawNudge(sp, sl, 1, 0);
                    } else {
                        be.clawDrop(sp, sl);
                    }
                }
                case PRIZE_WHEEL -> be.spinWheel(sp, sl);
                case TRADE_TABLE -> {
                    int side = local.x < 0 ? 0 : 1;
                    boolean lockBtn = local.z > 0.16;
                    be.tradeInteract(sp, sl, side, lockBtn, held);
                }
                case CARD_VAULT -> be.vaultInteract(sp, sl, held, sp.isShiftKeyDown());
                case FOIL_CHAMBER -> be.foilInfuse(sp, sl, held);
                case AUCTION_PODIUM -> {
                    int step = (local.x > 0.08) ? 250 : 50;
                    be.auctionInteract(sp, sl, held, step);
                }
                case HOLO_DUMMY -> be.dummyLoadCard(sp, sl, held);
                case BOOSTER_RACK -> be.rackInteract(sp, sl, held);
                case APPRAISAL_DESK -> be.appraiseInteract(sp, sl, held);
                case PACK_RIPPER -> be.ripPack(sp, sl, held);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void attack(BlockState state, Level level, BlockPos pos, Player player) {
        if (!level.isClientSide && type == ArcadeObjectType.HOLO_DUMMY
                && player instanceof ServerPlayer sp && level instanceof ServerLevel sl
                && sl.getBlockEntity(pos) instanceof ArcadeObjectBlockEntity be) {
            be.dummyStrike(sp, sl, sp.getMainHandItem());
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (!state.is(newState.getBlock()) && !level.isClientSide
                && level.getBlockEntity(pos) instanceof ArcadeObjectBlockEntity be) {
            be.dropContents(level, pos);
        }
        super.onRemove(state, level, pos, newState, isMoving);
    }
}
