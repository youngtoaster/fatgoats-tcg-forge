package com.fatgoats.tcg.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** The table is the only physical block. All scenery lives and unloads with this anchor. */
public final class EclipseArenaBlock extends DuelArenaBlock implements EntityBlock {
    public EclipseArenaBlock(Properties properties) {
        super(properties);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ArenaJumbotronBlockEntity(pos, state);
    }
}
