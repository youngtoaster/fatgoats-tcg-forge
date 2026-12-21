package com.fatgoats.tcg.item;

import com.fatgoats.tcg.network.ModNetwork;
import com.fatgoats.tcg.network.S2COpenScreenPacket;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class CardSlabItem extends Item {
    public CardSlabItem(Properties props) {
        super(props);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (!level.isClientSide && player instanceof ServerPlayer sp) {
            ModNetwork.sendToPlayer(sp, S2COpenScreenPacket.grading());
        }
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("Summons the Suited Grading Fairy in the sky!").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.literal("Grades PSA 1 (beat up!) to GEM MT 10 (flawless!)").withStyle(ChatFormatting.LIGHT_PURPLE));
        tooltip.add(Component.literal("Foil cards receive a +1 grade bonus!").withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.literal("Right-click to open Grading Bench").withStyle(ChatFormatting.DARK_AQUA));
    }
}
