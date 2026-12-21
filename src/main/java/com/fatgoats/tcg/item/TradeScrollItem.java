package com.fatgoats.tcg.item;

import com.fatgoats.tcg.quest.TradeManager;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** #6 Trade Contract Scroll — Right-click another player to open a live safe 2-player trade! */
public class TradeScrollItem extends Item {
    public TradeScrollItem(Properties props) {
        super(props);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (!player.level().isClientSide && player instanceof ServerPlayer sp && target instanceof ServerPlayer other) {
            TradeManager.openTrade(sp, other);
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.literal("Right-click any player to start a live TCG trade!").withStyle(ChatFormatting.GOLD));
        tip.add(Component.literal("Swap cards & Goat Shards safely with dual Ready lock").withStyle(ChatFormatting.AQUA));
    }
}
