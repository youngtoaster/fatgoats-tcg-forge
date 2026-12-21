package com.fatgoats.tcg.block;

import com.fatgoats.tcg.capability.CapabilityEvents;
import com.fatgoats.tcg.capability.PlayerCardDataProvider;
import com.fatgoats.tcg.data.CardHelper;
import com.fatgoats.tcg.network.ModNetwork;
import com.fatgoats.tcg.network.S2COpenScreenPacket;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Contains the 3 sleek interactive TCG Station Blocks:
 *   #8  VendingStandBlock  (right-click to stock/price or buy for Goat Shards!)
 *   #9  FusionAnvilBlock   (opens FusionAnvilScreen to fuse 2 same-rarity cards!)
 *   #10 GachaMachineBlock  (opens GachaScreen — spend 60 Shards for spinning gacha prizes!)
 */
public final class SpecialTcgBlocks {

    /** #8 TCG Vending Stand — Stock cards & sell them to friends for Goat Shards! */
    public static class VendingStandBlock extends Block {
        public VendingStandBlock(Properties p) { super(p); }

        @Override
        public RenderShape getRenderShape(BlockState s) { return RenderShape.MODEL; }

        @Override
        public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            if (!level.isClientSide && player instanceof ServerPlayer sp && level instanceof ServerLevel sl) {
                ItemStack held = sp.getItemInHand(hand);
                if (CardHelper.isCard(held) || held.isEmpty()) {
                    ModNetwork.sendToPlayer(sp, S2COpenScreenPacket.gachaOrSpecial(S2COpenScreenPacket.VENDING, pos));
                } else {
                    ModNetwork.sendToPlayer(sp, S2COpenScreenPacket.gachaOrSpecial(S2COpenScreenPacket.VENDING, pos));
                }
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

    /** #10 Pack Gacha Machine — Spin for 60 Goat Shards to win packs, slabs, creams, sprays & God Pack jackpot! */
    public static class GachaMachineBlock extends Block {
        public GachaMachineBlock(Properties p) { super(p); }

        @Override
        public RenderShape getRenderShape(BlockState s) { return RenderShape.MODEL; }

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
