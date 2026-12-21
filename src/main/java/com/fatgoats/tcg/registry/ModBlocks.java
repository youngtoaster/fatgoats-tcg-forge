package com.fatgoats.tcg.registry;

import com.fatgoats.tcg.FatGoatsMod;
import com.fatgoats.tcg.block.CardDisplayBlock;
import com.fatgoats.tcg.block.DisplayType;
import com.fatgoats.tcg.block.DuelArenaBlock;
import com.fatgoats.tcg.block.SpecialTcgBlocks;
import com.fatgoats.tcg.block.StadiumBlocks;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, FatGoatsMod.MODID);

    private static BlockBehaviour.Properties displayProps(SoundType sound) {
        return BlockBehaviour.Properties.of()
                .mapColor(MapColor.WOOD)
                .strength(1.5f, 3.0f)
                .sound(sound)
                .noOcclusion()
                .lightLevel(state -> state.hasProperty(CardDisplayBlock.LIT) && state.getValue(CardDisplayBlock.LIT) ? 12 : 0);
    }

    public static final RegistryObject<Block> CARD_DISPLAY_STAND = BLOCKS.register("card_display_stand",
            () -> new CardDisplayBlock(displayProps(SoundType.WOOD), DisplayType.STAND));
    public static final RegistryObject<Block> CARD_WALL_DISPLAY = BLOCKS.register("card_wall_display",
            () -> new CardDisplayBlock(displayProps(SoundType.WOOD), DisplayType.WALL));
    public static final RegistryObject<Block> CARD_GLASS_CASE = BLOCKS.register("card_glass_case",
            () -> new CardDisplayBlock(displayProps(SoundType.GLASS), DisplayType.GLASS_CASE));
    public static final RegistryObject<Block> CARD_HOLOGRAM_PROJECTOR = BLOCKS.register("card_hologram_projector",
            () -> new CardDisplayBlock(displayProps(SoundType.METAL)
                    .lightLevel(state -> state.getValue(CardDisplayBlock.LIT) ? 14 : 6), DisplayType.HOLOGRAM));
    public static final RegistryObject<Block> CARD_SLAB_DISPLAY = BLOCKS.register("card_slab_display",
            () -> new CardDisplayBlock(displayProps(SoundType.GLASS), DisplayType.SLAB_STAND));
    public static final RegistryObject<Block> CARD_MULTI_CASE = BLOCKS.register("card_multi_case",
            () -> new CardDisplayBlock(displayProps(SoundType.GLASS), DisplayType.MULTI_CASE));
    public static final RegistryObject<Block> DISPLAY_BINDER = BLOCKS.register("display_binder",
            () -> new CardDisplayBlock(displayProps(SoundType.WOOD), DisplayType.BINDER));

    public static final RegistryObject<Block> DUEL_ARENA = BLOCKS.register("duel_arena",
            () -> new DuelArenaBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_GREEN)
                    .strength(2.0f, 3.0f)
                    .sound(SoundType.WOOD)
                    .noOcclusion()));

    public static final RegistryObject<Block> HALL_OF_FAME = BLOCKS.register("hall_of_fame",
            () -> new CardDisplayBlock(displayProps(SoundType.GLASS)
                    .lightLevel(state -> 15), DisplayType.HALL_OF_FAME));
    public static final RegistryObject<Block> VENDING_STAND = BLOCKS.register("vending_stand",
            () -> new SpecialTcgBlocks.VendingStandBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.GOLD)
                    .strength(2.0f, 4.0f)
                    .sound(SoundType.METAL)
                    .noOcclusion()));
    public static final RegistryObject<Block> FUSION_ANVIL = BLOCKS.register("fusion_anvil",
            () -> new SpecialTcgBlocks.FusionAnvilBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_PURPLE)
                    .strength(2.5f, 6.0f)
                    .sound(SoundType.ANVIL)
                    .noOcclusion()));
    public static final RegistryObject<Block> GACHA_MACHINE = BLOCKS.register("gacha_machine",
            () -> new SpecialTcgBlocks.GachaMachineBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_RED)
                    .strength(2.0f, 4.0f)
                    .sound(SoundType.GLASS)
                    .noOcclusion()));

    // v8.0.0 Grand Duel Arena Stadium Blocks (10 custom blocks!)
    public static final RegistryObject<Block> ARENA_FLOOR_TILE = BLOCKS.register("arena_floor_tile",
            () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(2.5f, 6.0f).sound(SoundType.POLISHED_DEEPSLATE)));
    public static final RegistryObject<Block> ARENA_CARPET = BLOCKS.register("arena_carpet",
            () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED).strength(1.0f, 2.0f).sound(SoundType.WOOL)));
    public static final RegistryObject<Block> ARENA_WALL_PANEL = BLOCKS.register("arena_wall_panel",
            () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(3.0f, 8.0f).sound(SoundType.METAL)));
    public static final RegistryObject<Block> ARENA_PILLAR = BLOCKS.register("arena_pillar",
            () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.GOLD).strength(3.0f, 8.0f).sound(SoundType.POLISHED_DEEPSLATE)));
    public static final RegistryObject<Block> ARENA_LIGHT_STRIP = BLOCKS.register("arena_light_strip",
            () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_BLUE).strength(1.5f, 3.0f).sound(SoundType.GLASS).lightLevel(s -> 15)));
    public static final RegistryObject<Block> ARENA_BLEACHER = BLOCKS.register("arena_bleacher",
            () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLUE).strength(2.0f, 4.0f).sound(SoundType.WOOD)));
    public static final RegistryObject<Block> ARENA_RAIL_GLASS = BLOCKS.register("arena_rail_glass",
            () -> new StadiumBlocks.ArenaGlassBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_BLUE).strength(1.2f, 3.0f).sound(SoundType.GLASS).noOcclusion()));
    public static final RegistryObject<Block> ARENA_TRIM_GOLD = BLOCKS.register("arena_trim_gold",
            () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.GOLD).strength(2.5f, 6.0f).sound(SoundType.METAL).lightLevel(s -> 4)));
    public static final RegistryObject<Block> ARENA_JUMBOTRON_FRAME = BLOCKS.register("arena_jumbotron_frame",
            () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(3.0f, 8.0f).sound(SoundType.METAL)));
    public static final RegistryObject<Block> ARENA_JUMBOTRON_CORE = BLOCKS.register("arena_jumbotron_core",
            () -> new StadiumBlocks.ArenaJumbotronCoreBlock(BlockBehaviour.Properties.of().mapColor(MapColor.GOLD).strength(3.0f, 8.0f).sound(SoundType.METAL).lightLevel(s -> 12)));

    private ModBlocks() {}
}
