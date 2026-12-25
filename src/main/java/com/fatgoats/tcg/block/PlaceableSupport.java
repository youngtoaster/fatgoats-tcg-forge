package com.fatgoats.tcg.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** Shared placement rules for FatGoats stations, machines, displays and fixtures. */
public final class PlaceableSupport {
    private PlaceableSupport() {}

    public static Direction facingPlayer(BlockPlaceContext ctx) {
        return ctx.getHorizontalDirection().getOpposite();
    }

    public static boolean hasHeadroom(Level level, BlockPos pos, double height) {
        int extra = Math.max(0, (int) Math.ceil(height) - 1);
        for (int i = 1; i <= extra; i++) {
            BlockPos above = pos.above(i);
            BlockState state = level.getBlockState(above);
            if (!state.canBeReplaced()) return false;
        }
        return true;
    }

    public static void playPlaceFx(Level level, BlockPos pos) {
        level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_PLACE, SoundSource.BLOCKS, 0.85f, 1.12f);
        if (level instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 0.55, pos.getZ() + 0.5,
                    10, 0.28, 0.22, 0.28, 0.01);
            sl.sendParticles(ParticleTypes.WAX_ON, pos.getX() + 0.5, pos.getY() + 0.2, pos.getZ() + 0.5,
                    8, 0.32, 0.08, 0.32, 0.0);
        }
    }

    public static float ease(float t) {
        t = Math.max(0f, Math.min(1f, t));
        return t * t * (3f - 2f * t);
    }
}
