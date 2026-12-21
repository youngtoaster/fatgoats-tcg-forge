package com.fatgoats.tcg.registry;

import com.fatgoats.tcg.FatGoatsMod;
import com.fatgoats.tcg.block.ArenaJumbotronBlockEntity;
import com.fatgoats.tcg.block.CardDisplayBlockEntity;
import com.fatgoats.tcg.block.StationMachineBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, FatGoatsMod.MODID);

    public static final RegistryObject<BlockEntityType<CardDisplayBlockEntity>> CARD_DISPLAY =
            BLOCK_ENTITIES.register("card_display", () -> BlockEntityType.Builder.of(
                    CardDisplayBlockEntity::new,
                    ModBlocks.CARD_DISPLAY_STAND.get(),
                    ModBlocks.CARD_WALL_DISPLAY.get(),
                    ModBlocks.CARD_GLASS_CASE.get(),
                    ModBlocks.CARD_HOLOGRAM_PROJECTOR.get(),
                    ModBlocks.CARD_SLAB_DISPLAY.get(),
                    ModBlocks.CARD_MULTI_CASE.get(),
                    ModBlocks.DISPLAY_BINDER.get(),
                    ModBlocks.HALL_OF_FAME.get()
            ).build(null));

    public static final RegistryObject<BlockEntityType<ArenaJumbotronBlockEntity>> ARENA_JUMBOTRON =
            BLOCK_ENTITIES.register("arena_jumbotron", () -> BlockEntityType.Builder.of(
                    ArenaJumbotronBlockEntity::new,
                    ModBlocks.ARENA_JUMBOTRON_CORE.get()
            ).build(null));

    public static final RegistryObject<BlockEntityType<StationMachineBlockEntity>> STATION_MACHINE =
            BLOCK_ENTITIES.register("station_machine", () -> BlockEntityType.Builder.of(
                    StationMachineBlockEntity::new,
                    ModBlocks.GACHA_MACHINE.get(),
                    ModBlocks.VENDING_STAND.get()
            ).build(null));

    private ModBlockEntities() {}
}
