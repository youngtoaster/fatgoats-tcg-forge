package com.fatgoats.tcg.item;

import com.fatgoats.tcg.registry.ModBlocks;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import java.util.List;

public final class DuelStadiumKitItem extends BlockItem {
    public DuelStadiumKitItem(Properties properties) {
        super(ModBlocks.ECLIPSE_ARENA.get(), properties);
    }

    @Override
    protected boolean placeBlock(BlockPlaceContext context, BlockState state) {
        if (!super.placeBlock(context, state)) return false;
        if (context.getLevel() instanceof ServerLevel level) {
            var pos = context.getClickedPos();
            level.playSound(null, pos, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1.1f, .86f);
            level.sendParticles(ParticleTypes.END_ROD, pos.getX()+.5, pos.getY()+1, pos.getZ()+.5, 60, .5,.24,.5,.25);
        }
        return true;
    }

    @Override public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.literal("Place the center table to build Eclipse Coliseum").withStyle(ChatFormatting.GOLD));
        tip.add(Component.literal("Clear 31 × 31 space • 16 high • air only").withStyle(ChatFormatting.AQUA));
        tip.add(Component.literal("Right-click a gold seat • Sneak to stand").withStyle(ChatFormatting.GRAY));
        tip.add(Component.literal("Break the core to remove the stadium").withStyle(ChatFormatting.GRAY));
    }
}
