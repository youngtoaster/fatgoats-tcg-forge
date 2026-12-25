package com.fatgoats.tcg.registry;

import com.fatgoats.tcg.FatGoatsMod;
import com.fatgoats.tcg.block.ArcadeObjectBlockEntity;
import com.fatgoats.tcg.block.ArenaJumbotronBlockEntity;
import com.fatgoats.tcg.block.SpectacleBlockEntity;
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
                    ModBlocks.ARENA_JUMBOTRON_CORE.get(), ModBlocks.ECLIPSE_ARENA.get()
            ).build(null));

    public static final RegistryObject<BlockEntityType<StationMachineBlockEntity>> STATION_MACHINE =
            BLOCK_ENTITIES.register("station_machine", () -> BlockEntityType.Builder.of(
                    StationMachineBlockEntity::new,
                    ModBlocks.GACHA_MACHINE.get(),
                    ModBlocks.VENDING_STAND.get(),
                    ModBlocks.FUSION_ANVIL.get()
            ).build(null));

    public static final RegistryObject<BlockEntityType<ArcadeObjectBlockEntity>> ARCADE_OBJECT =
            BLOCK_ENTITIES.register("arcade_object", () -> BlockEntityType.Builder.of(
                    ArcadeObjectBlockEntity::new,
                    ModBlocks.CLAW_MACHINE.get(),
                    ModBlocks.PRIZE_WHEEL.get(),
                    ModBlocks.TRADE_TABLE.get(),
                    ModBlocks.CARD_VAULT.get(),
                    ModBlocks.FOIL_CHAMBER.get(),
                    ModBlocks.AUCTION_PODIUM.get(),
                    ModBlocks.HOLO_DUMMY.get(),
                    ModBlocks.BOOSTER_RACK.get(),
                    ModBlocks.APPRAISAL_DESK.get(),
                    ModBlocks.PACK_RIPPER.get()
            ).build(null));

    public static final RegistryObject<BlockEntityType<SpectacleBlockEntity>> SPECTACLE =
            BLOCK_ENTITIES.register("spectacle", () -> BlockEntityType.Builder.of(
                    SpectacleBlockEntity::new,
                    ModBlocks.SUMMON_ALTAR.get(),
                    ModBlocks.TOURNAMENT_BOARD.get(),
                    ModBlocks.DECK_PORTAL.get(),
                    ModBlocks.BOUNTY_BOARD.get(),
                    ModBlocks.PRESTIGE_SHRINE.get(),
                    ModBlocks.PACK_CANNON.get(),
                    ModBlocks.SHOWCASE_RING.get(),
                    ModBlocks.WALKOUT_GATE.get(),
                    ModBlocks.STREAK_KIOSK.get(),
                    ModBlocks.PHOTO_BOOTH.get()
            ).build(null));

    private ModBlockEntities() {}
}
