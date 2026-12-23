package com.fatgoats.tcg.block;

import com.fatgoats.tcg.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

/**
 * Controller block entity powering the Duel Arena Stadium's 3 giant overhead camera screens
 * and floating holograms directly underneath them — STRICTLY linked to the single center table!
 */
public class ArenaJumbotronBlockEntity extends BlockEntity {
    @Nullable
    private BlockPos linkedTablePos = null;

    @Nullable java.util.Set<Long> parts;

    @Override public void onLoad(){
        super.onLoad();
        if(level!=null && !level.isClientSide && parts==null && getBlockState().getBlock() instanceof EclipseArenaBlock)
            level.scheduleTick(worldPosition,getBlockState().getBlock(),1);
    }

    public ArenaJumbotronBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ARENA_JUMBOTRON.get(), pos, state);
    }

    @Nullable
    public BlockPos getLinkedTablePos() {
        return linkedTablePos;
    }

    public void setLinkedTablePos(@Nullable BlockPos pos) {
        this.linkedTablePos = pos;
        setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if(parts!=null)tag.putLongArray("ColiseumCells",parts.stream().mapToLong(Long::longValue).toArray());
        if (linkedTablePos != null) {
            tag.putBoolean("HasLink", true);
            tag.putInt("LinkX", linkedTablePos.getX());
            tag.putInt("LinkY", linkedTablePos.getY());
            tag.putInt("LinkZ", linkedTablePos.getZ());
        } else {
            tag.putBoolean("HasLink", false);
        }
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        parts=null;
        if(tag.contains("ColiseumCells")){
            parts=new java.util.HashSet<>();
            for(long key:tag.getLongArray("ColiseumCells"))parts.add(key);
        }
        if (tag.getBoolean("HasLink")) {
            linkedTablePos = new BlockPos(tag.getInt("LinkX"), tag.getInt("LinkY"), tag.getInt("LinkZ"));
        } else {
            linkedTablePos = null;
        }
    }

    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag tag = super.getUpdateTag();
        saveAdditional(tag);
        tag.remove("ColiseumCells");
        return tag;
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public AABB getRenderBoundingBox() {
        return new AABB(worldPosition).inflate(17.0, 17.0, 17.0);
    }
}
