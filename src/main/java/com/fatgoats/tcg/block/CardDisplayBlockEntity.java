package com.fatgoats.tcg.block;

import com.fatgoats.tcg.data.CardHelper;
import com.fatgoats.tcg.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class CardDisplayBlockEntity extends BlockEntity {
    private final NonNullList<ItemStack> slots = NonNullList.withSize(4, ItemStack.EMPTY);
    // Upgraded display customization settings (saved & synced per block!)
    private int spinMode = 0;       // 0=Static, 1=Gentle Sway, 2=Showcase Spin, 3=Turbo Spin
    private boolean bobbing = false;
    private int auraColor = 0;      // 0=Off, 1=Gold, 2=Cyan, 3=Pink, 4=Emerald, 5=Crimson, 6=Rainbow
    private boolean showLabel = false;

    public int getSpinMode() { return spinMode; }
    public void cycleSpinMode() { spinMode = (spinMode + 1) % 4; sync(); }
    public boolean isBobbing() { return bobbing; }
    public void toggleBobbing() { bobbing = !bobbing; sync(); }
    public int getAuraColor() { return auraColor; }
    public void cycleAuraColor() { auraColor = (auraColor + 1) % 7; sync(); }
    public boolean isShowLabel() { return showLabel; }
    public void toggleShowLabel() { showLabel = !showLabel; sync(); }

    public static String spinModeName(int m) {
        return switch (m) {
            case 1 -> "Sway";
            case 2 -> "Spin";
            case 3 -> "Turbo";
            default -> "Static";
        };
    }

    public static String auraName(int a) {
        return switch (a) {
            case 1 -> "Gold";
            case 2 -> "Cyan";
            case 3 -> "Pink";
            case 4 -> "Emerald";
            case 5 -> "Crimson";
            case 6 -> "Rainbow";
            default -> "Off";
        };
    }

    public static int auraRgb(int a, float timeSec) {
        return switch (a) {
            case 1 -> 0xF5D07A;
            case 2 -> 0x62D6F5;
            case 3 -> 0xF08CE8;
            case 4 -> 0x7CE08A;
            case 5 -> 0xFF5A6A;
            case 6 -> java.awt.Color.HSBtoRGB((timeSec * 0.25f) % 1.0f, 0.78f, 1.0f) & 0xFFFFFF;
            default -> 0;
        };
    }

    public CardDisplayBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.CARD_DISPLAY.get(), pos, state);
    }

    public DisplayType getDisplayType() {
        if (getBlockState().getBlock() instanceof CardDisplayBlock cdb) {
            return cdb.getDisplayType();
        }
        return DisplayType.STAND;
    }

    public int getSlotCount() {
        return getDisplayType().slotCount;
    }

    public ItemStack getCard(int slot) {
        if (slot < 0 || slot >= 4) return ItemStack.EMPTY;
        return slots.get(slot);
    }

    public void setCard(int slot, ItemStack stack) {
        if (slot < 0 || slot >= 4) return;
        if (!stack.isEmpty()) {
            ItemStack single = stack.copy();
            single.setCount(1);
            slots.set(slot, single);
        } else {
            slots.set(slot, ItemStack.EMPTY);
        }
        sync();
    }

    public void flipCard(int slot) {
        ItemStack s = getCard(slot);
        if (!s.isEmpty() && CardHelper.isCard(s)) {
            CardHelper.setFlipped(s, !CardHelper.isFlipped(s));
            sync();
        }
    }

    public void dropContents() {
        if (level == null || level.isClientSide) return;
        for (int i = 0; i < 4; i++) {
            ItemStack s = slots.get(i);
            if (!s.isEmpty()) {
                Containers.dropItemStack(level, worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5, s.copy());
                slots.set(i, ItemStack.EMPTY);
            }
        }
    }

    public void sync() {
        setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, slots);
        tag.putInt("SpinMode", spinMode);
        tag.putBoolean("Bobbing", bobbing);
        tag.putInt("AuraColor", auraColor);
        tag.putBoolean("ShowLabel", showLabel);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        for (int i = 0; i < slots.size(); i++) slots.set(i, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, slots);
        spinMode = tag.getInt("SpinMode");
        bobbing = tag.getBoolean("Bobbing");
        auraColor = tag.getInt("AuraColor");
        showLabel = tag.getBoolean("ShowLabel");
    }

    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag tag = super.getUpdateTag();
        saveAdditional(tag);
        return tag;
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void onDataPacket(Connection net, ClientboundBlockEntityDataPacket pkt) {
        CompoundTag tag = pkt.getTag();
        if (tag != null) load(tag);
    }

    @Override
    public net.minecraft.world.phys.AABB getRenderBoundingBox() {
        return new net.minecraft.world.phys.AABB(worldPosition).inflate(1.0, 1.5, 1.0);
    }
}
