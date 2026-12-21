package com.fatgoats.tcg.capability;

import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraftforge.common.capabilities.*;
import net.minecraftforge.common.util.INBTSerializable;
import net.minecraftforge.common.util.LazyOptional;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class PlayerCardDataProvider implements ICapabilityProvider, INBTSerializable<CompoundTag> {
    public static Capability<PlayerCardData> PLAYER_CARD_DATA = CapabilityManager.get(new CapabilityToken<>() {});

    private PlayerCardData data = null;
    private final LazyOptional<PlayerCardData> optional = LazyOptional.of(this::create);

    private PlayerCardData create() {
        if (this.data == null) this.data = new PlayerCardData();
        return this.data;
    }

    @Override
    public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
        if (cap == PLAYER_CARD_DATA) return optional.cast();
        return LazyOptional.empty();
    }

    @Override
    public CompoundTag serializeNBT() {
        return create().saveNBT();
    }

    @Override
    public void deserializeNBT(CompoundTag nbt) {
        create().loadNBT(nbt);
    }
}
