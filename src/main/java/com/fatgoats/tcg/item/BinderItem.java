package com.fatgoats.tcg.item;

import com.fatgoats.tcg.network.ModNetwork;
import com.fatgoats.tcg.network.S2COpenScreenPacket;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class BinderItem extends Item {
    public BinderItem(Properties props) {
        super(props);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (!level.isClientSide && player instanceof ServerPlayer sp) {
            level.playSound(null, player.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 0.9f, 1.05f);
            ModNetwork.sendToPlayer(sp, S2COpenScreenPacket.binder());
        }
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("Soulbound vault holding all " + com.fatgoats.tcg.data.ModCards.ALL.size() + " cards").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.literal("Browse • Deposit • Withdraw • Infuse Foil • Quests").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal("Right-click or press [B] to open").withStyle(ChatFormatting.DARK_AQUA));
    }
}
