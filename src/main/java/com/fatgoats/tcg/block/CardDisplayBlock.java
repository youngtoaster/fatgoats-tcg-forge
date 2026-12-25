package com.fatgoats.tcg.block;

import com.fatgoats.tcg.data.CardHelper;
import com.fatgoats.tcg.network.ModNetwork;
import com.fatgoats.tcg.network.S2COpenScreenPacket;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

public class CardDisplayBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty LIT = BlockStateProperties.LIT;

    private final DisplayType displayType;

    public CardDisplayBlock(Properties props, DisplayType displayType) {
        super(props);
        this.displayType = displayType;
        registerDefaultState(stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(LIT, displayType == DisplayType.HOLOGRAM));
    }

    public DisplayType getDisplayType() {
        return displayType;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, LIT);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        Direction dir = PlaceableSupport.facingPlayer(ctx);
        if (displayType == DisplayType.WALL && ctx.getClickedFace().getAxis().isHorizontal()) {
            dir = ctx.getClickedFace();
        }
        double height = displayType == DisplayType.HALL_OF_FAME ? 1.55 : (displayType == DisplayType.HOLOGRAM ? 1.15 : 1.0);
        if (!PlaceableSupport.hasHeadroom(ctx.getLevel(), ctx.getClickedPos(), height)) return null;
        return defaultBlockState().setValue(FACING, dir).setValue(LIT, displayType == DisplayType.HOLOGRAM);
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
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return displayType.shape(state.getValue(FACING));
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CardDisplayBlockEntity(pos, state);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        BlockEntity be = level.getBlockEntity(pos);
        if (!(be instanceof CardDisplayBlockEntity display)) return InteractionResult.PASS;

        ItemStack held = player.getItemInHand(hand);

        // Sneak + Right-click opens full Display Control UI (no unreachable Flip/Spotlight controls!)
        if (player.isCrouching()) {
            if (player instanceof ServerPlayer sp) {
                ModNetwork.sendToPlayer(sp, S2COpenScreenPacket.multiDisplay(pos));
            }
            return InteractionResult.SUCCESS;
        }

        // 4-slot Multi displays: quick-insert held card or open control UI
        if (displayType.slotCount > 1) {
            if (CardHelper.isCard(held)) {
                for (int i = 0; i < displayType.slotCount; i++) {
                    if (display.getCard(i).isEmpty()) {
                        display.setCard(i, held);
                        if (!player.isCreative()) held.shrink(1);
                        level.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 0.9f, 1.1f);
                        return InteractionResult.SUCCESS;
                    }
                }
            }
            if (player instanceof ServerPlayer sp) {
                ModNetwork.sendToPlayer(sp, S2COpenScreenPacket.multiDisplay(pos));
            }
            return InteractionResult.SUCCESS;
        }

        // Single-slot displays: crisp direct tactile interaction!
        ItemStack existing = display.getCard(0);
        if (CardHelper.isCard(held)) {
            if (!existing.isEmpty()) {
                ItemStack toGive = existing.copy();
                if (!player.getInventory().add(toGive)) player.drop(toGive, false);
            }
            display.setCard(0, held);
            if (!player.isCreative()) held.shrink(1);
            level.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 0.9f, 1.05f);
            return InteractionResult.SUCCESS;
        }

        if (!existing.isEmpty()) {
            ItemStack out = existing.copy();
            display.setCard(0, ItemStack.EMPTY);
            if (!player.getInventory().add(out)) player.drop(out, false);
            level.playSound(null, pos, SoundEvents.ITEM_FRAME_REMOVE_ITEM, SoundSource.BLOCKS, 0.9f, 1.0f);
            return InteractionResult.SUCCESS;
        }

        player.displayClientMessage(Component.literal("Right-click with any card to display  •  Sneak + Right-click for Flip / Spotlight / Menu")
                .withStyle(ChatFormatting.GRAY), true);
        return InteractionResult.SUCCESS;
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (!state.is(newState.getBlock())) {
            BlockEntity be = level.getBlockEntity(pos);
            if (be instanceof CardDisplayBlockEntity display) {
                display.dropContents();
            }
        }
        super.onRemove(state, level, pos, newState, isMoving);
    }
}
