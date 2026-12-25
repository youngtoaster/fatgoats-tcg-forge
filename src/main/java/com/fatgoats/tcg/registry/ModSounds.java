package com.fatgoats.tcg.registry;

import com.fatgoats.tcg.FatGoatsMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, FatGoatsMod.MODID);

    public static final RegistryObject<SoundEvent> ARENA_SCORE = register("arena.score");
    public static final RegistryObject<SoundEvent> ARENA_STANDS = register("arena.stands");
    public static final RegistryObject<SoundEvent> ARENA_CHEER = register("arena.cheer");

    private static RegistryObject<SoundEvent> register(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(FatGoatsMod.MODID, name)));
    }

    private ModSounds() {}
}
