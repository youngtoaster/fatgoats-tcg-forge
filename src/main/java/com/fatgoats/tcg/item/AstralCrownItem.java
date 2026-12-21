package com.fatgoats.tcg.item;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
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

public class AstralCrownItem extends Item {
    public AstralCrownItem(Properties props) {
        super(props);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (level instanceof ServerLevel sl) {
            player.getCooldowns().addCooldown(this, 40);
            for (int i = 0; i < 18; i++) {
                double angle = i * Math.PI / 9;
                sl.sendParticles(ParticleTypes.END_ROD, player.getX() + 0.48 * Math.cos(angle),
                        player.getEyeY() + 0.5, player.getZ() + 0.48 * Math.sin(angle), 1, 0, 0, 0, 0.012);
            }
            sl.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.7f, 1.35f);
        }
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("Reward of the Master Collector (" + com.fatgoats.tcg.data.ModCards.ALL.size() + "/" + com.fatgoats.tcg.data.ModCards.ALL.size() + ")").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.literal("Right-click to light up a halo of stars").withStyle(ChatFormatting.GRAY));
    }
}
