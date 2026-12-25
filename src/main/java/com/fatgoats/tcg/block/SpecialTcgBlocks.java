package com.fatgoats.tcg.block;

import com.fatgoats.tcg.data.CardHelper;
import com.fatgoats.tcg.network.C2SStationActionPacket;
import com.fatgoats.tcg.network.ModNetwork;
import com.fatgoats.tcg.network.S2COpenScreenPacket;
import com.fatgoats.tcg.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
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
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Interactive 3D TCG Station Blocks — ZERO menu screens required for Gacha & Vending!
 *   #8  VendingStandBlock  (diegetic shelf buttons: God Pack, Booster Pack, Card Sell Scanner!)
 *   #9  FusionAnvilBlock   (opens FusionAnvilScreen to fuse 2 same-rarity cards!)
 *   #10 GachaMachineBlock  (direct coin-insert & crank spin right on the machine!)
 */
public final class SpecialTcgBlocks {
    private static final VoxelShape GACHA_SHAPE = Shapes.box(0.05, 0.0, 0.05, 0.95, 1.88, 0.95);
    private static final VoxelShape VENDING_SHAPE = Shapes.box(0.04, 0.0, 0.05, 0.96, 1.96, 0.95);

    public static final int ZONE_NONE = 0;
    public static final int ZONE_PACK = 1;
    public static final int ZONE_GOD = 2;
    public static final int ZONE_SELL = 3;
    public static final int ZONE_GACHA = 4;

    /** Transforms a world-space hit point into machine-local coordinates matching StationMachineRenderer (+Z = front). */
    public static Vec3 toMachineLocal(BlockPos pos, Direction facing, Vec3 worldHit) {
        double wx = worldHit.x - (pos.getX() + 0.5);
        double wy = worldHit.y - pos.getY();
        double wz = worldHit.z - (pos.getZ() + 0.5);
        double rad = Math.toRadians(-facing.toYRot());
        double cos = Math.cos(rad);
        double sin = Math.sin(rad);
        double lx = wx * cos - wz * sin;
        double lz = wx * sin + wz * cos;
        return new Vec3(lx, wy, lz);
    }

    /** Transforms a machine-local point (+Z = front) back to world space. */
    public static Vec3 toMachineWorld(BlockPos pos, Direction facing, double lx, double ly, double lz) {
        double rad = Math.toRadians(-facing.toYRot());
        double cos = Math.cos(rad);
        double sin = Math.sin(rad);
        double wx = lx * cos + lz * sin;
        double wz = -lx * sin + lz * cos;
        return new Vec3(pos.getX() + 0.5 + wx, pos.getY() + ly, pos.getZ() + 0.5 + wz);
    }

    /** Determines which physical zone on the Vending Stand the player is aiming at. */
    public static int resolveVendingZone(BlockPos pos, Direction facing, Vec3 hitPos, ItemStack held) {
        if (CardHelper.isCard(held)) return ZONE_SELL;
        Vec3 local = toMachineLocal(pos, facing, hitPos);
        if (local.x > 0.19 && local.y >= 0.62 && local.y <= 0.98) {
            return ZONE_SELL;
        }
        if ((local.x <= 0.21 && local.y >= 1.15) || (local.x > 0.19 && local.y >= 1.24)) {
            return ZONE_GOD;
        }
        return ZONE_PACK;
    }

    /** #8 TCG Vending Stand — Direct diegetic on-machine shopping with coin-insert & card-scan animations! */
    public static class VendingStandBlock extends Block implements EntityBlock {
        public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

        public VendingStandBlock(Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
        }

        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING); }
        @Nullable @Override public BlockState getStateForPlacement(BlockPlaceContext ctx) {
            if (!PlaceableSupport.hasHeadroom(ctx.getLevel(), ctx.getClickedPos(), 2.04)) return null;
            return defaultBlockState().setValue(FACING, PlaceableSupport.facingPlayer(ctx));
        }
        @Override public BlockState rotate(BlockState s, Rotation r) { return s.setValue(FACING, r.rotate(s.getValue(FACING))); }
        @Override public BlockState mirror(BlockState s, Mirror m) { return s.rotate(m.getRotation(s.getValue(FACING))); }
        @Override public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return VENDING_SHAPE; }
        @Override public VoxelShape getCollisionShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return VENDING_SHAPE; }
        @Override public RenderShape getRenderShape(BlockState s) { return RenderShape.ENTITYBLOCK_ANIMATED; }
        @Nullable @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new StationMachineBlockEntity(pos, state); }

        @Override
        public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            if (!level.isClientSide && player instanceof ServerPlayer sp && level instanceof ServerLevel sl) {
                if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
                if (!sp.isAlive() || sp.isSpectator()) return InteractionResult.PASS;
                Direction facing = state.getValue(FACING);
                ItemStack held = sp.getItemInHand(hand);
                int zone = resolveVendingZone(pos, facing, hit.getLocation(), held);

                sp.swing(hand, true);
                if (sp.isShiftKeyDown()) {
                    ModNetwork.sendToPlayer(sp, S2COpenScreenPacket.gachaOrSpecial(S2COpenScreenPacket.VENDING, pos));
                    return InteractionResult.sidedSuccess(level.isClientSide);
                }
                switch (zone) {
                    case ZONE_SELL -> {
                        if (CardHelper.isCard(held)) {
                            C2SStationActionPacket.sellCard(sp, sl, pos, sp.getInventory().selected);
                        } else {
                            sl.playSound(null, pos, SoundEvents.VILLAGER_NO, SoundSource.BLOCKS, 0.55f, 1.1f);
                            sp.displayClientMessage(Component.literal("Hold a FatGoats card to sell it here!").withStyle(ChatFormatting.AQUA), true);
                        }
                    }
                    case ZONE_GOD -> C2SStationActionPacket.buyWithShards(sp, sl, pos, 400, new ItemStack(ModItems.GOD_PACK.get(), 1), true);
                    default -> C2SStationActionPacket.buyWithShards(sp, sl, pos, 75, new ItemStack(ModItems.BOOSTER_PACK.get(), 1), false);
                }
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
    }

    /** #9 Card Fusion Anvil — Fuse 2 same-rarity cards into a higher-rarity or Foil card! */
    public static class FusionAnvilBlock extends Block implements EntityBlock {
        public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
        private static final VoxelShape ANVIL_SHAPE = Shapes.or(
                Shapes.box(0.08, 0.0, 0.12, 0.92, 0.28, 0.88),
                Shapes.box(0.18, 0.28, 0.22, 0.82, 0.62, 0.78),
                Shapes.box(0.12, 0.62, 0.18, 0.88, 0.92, 0.82)
        );

        public FusionAnvilBlock(Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
        }

        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING); }
        @Nullable @Override public BlockState getStateForPlacement(BlockPlaceContext ctx) {
            return defaultBlockState().setValue(FACING, PlaceableSupport.facingPlayer(ctx));
        }
        @Override public BlockState rotate(BlockState s, Rotation r) { return s.setValue(FACING, r.rotate(s.getValue(FACING))); }
        @Override public BlockState mirror(BlockState s, Mirror m) { return s.rotate(m.getRotation(s.getValue(FACING))); }
        @Override public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return ANVIL_SHAPE; }
        @Override public VoxelShape getCollisionShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return ANVIL_SHAPE; }
        @Override public RenderShape getRenderShape(BlockState s) { return RenderShape.ENTITYBLOCK_ANIMATED; }
        @Nullable @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new StationMachineBlockEntity(pos, state); }

        @Override
        public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            if (!level.isClientSide && player instanceof ServerPlayer sp) {
                level.playSound(null, pos, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 0.65f, 1.3f);
                ModNetwork.sendToPlayer(sp, S2COpenScreenPacket.gachaOrSpecial(S2COpenScreenPacket.FUSION, pos));
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
    }

    /** #10 Pack Gacha Machine — Direct coin-insert & crank spin right on the cabinet! No menu screen! */
    public static class GachaMachineBlock extends Block implements EntityBlock {
        public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

        public GachaMachineBlock(Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
        }

        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING); }
        @Nullable @Override public BlockState getStateForPlacement(BlockPlaceContext ctx) {
            if (!PlaceableSupport.hasHeadroom(ctx.getLevel(), ctx.getClickedPos(), 1.92)) return null;
            return defaultBlockState().setValue(FACING, PlaceableSupport.facingPlayer(ctx));
        }
        @Override public BlockState rotate(BlockState s, Rotation r) { return s.setValue(FACING, r.rotate(s.getValue(FACING))); }
        @Override public BlockState mirror(BlockState s, Mirror m) { return s.rotate(m.getRotation(s.getValue(FACING))); }
        @Override public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return GACHA_SHAPE; }
        @Override public VoxelShape getCollisionShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return GACHA_SHAPE; }
        @Override public RenderShape getRenderShape(BlockState s) { return RenderShape.ENTITYBLOCK_ANIMATED; }
        @Nullable @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new StationMachineBlockEntity(pos, state); }

        @Override
        public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            if (!level.isClientSide && player instanceof ServerPlayer sp && level instanceof ServerLevel sl) {
                if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
                if (!sp.isAlive() || sp.isSpectator()) return InteractionResult.PASS;
                sp.swing(hand, true);
                if (sp.isShiftKeyDown()) {
                    ModNetwork.sendToPlayer(sp, S2COpenScreenPacket.gachaOrSpecial(S2COpenScreenPacket.GACHA, pos));
                } else {
                    C2SStationActionPacket.handleGacha(sp, sl, pos);
                }
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
    }

    private SpecialTcgBlocks() {}
}
