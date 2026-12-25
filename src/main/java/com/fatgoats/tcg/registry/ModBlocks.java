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

    public static final RegistryObject<Block> COLISEUM_PART = BLOCKS.register("coliseum_part",
            () -> new com.fatgoats.tcg.block.ColiseumPartBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_PURPLE).strength(-1,3600000).sound(SoundType.METAL)
                    .pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)
                    .noOcclusion().isSuffocating((state,level,pos)->false)
                    .lightLevel(state->switch(state.getValue(com.fatgoats.tcg.block.ColiseumPartBlock.PART)){
                        case INLAY, PILLAR -> 12;
                        case NORTH, SOUTH, WEST, EAST -> 9;
                        default -> 0;
                    })));

    public static final RegistryObject<Block> ECLIPSE_ARENA = BLOCKS.register("eclipse_arena",
            () -> new com.fatgoats.tcg.block.EclipseArenaBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_PURPLE).strength(3.0f, 6.0f).pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK).sound(SoundType.AMETHYST)
                    .lightLevel(state -> 14).noOcclusion()));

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
            () -> new StadiumBlocks.ShapedArenaBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED).strength(1.0f, 2.0f).sound(SoundType.WOOL).noOcclusion(), StadiumBlocks.CARPET));
    public static final RegistryObject<Block> ARENA_WALL_PANEL = BLOCKS.register("arena_wall_panel",
            () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(3.0f, 8.0f).sound(SoundType.METAL)));
    public static final RegistryObject<Block> ARENA_PILLAR = BLOCKS.register("arena_pillar",
            () -> new StadiumBlocks.ShapedArenaBlock(BlockBehaviour.Properties.of().mapColor(MapColor.GOLD).strength(3.0f, 8.0f).sound(SoundType.POLISHED_DEEPSLATE).lightLevel(s -> 8).noOcclusion(), StadiumBlocks.PILLAR));
    public static final RegistryObject<Block> ARENA_LIGHT_STRIP = BLOCKS.register("arena_light_strip",
            () -> new StadiumBlocks.ShapedArenaBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_BLUE).strength(1.5f, 3.0f).sound(SoundType.GLASS).lightLevel(s -> 15).noOcclusion(), StadiumBlocks.LIGHT));
    public static final RegistryObject<Block> ARENA_BLEACHER = BLOCKS.register("arena_bleacher",
            () -> new StadiumBlocks.ShapedArenaBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLUE).strength(2.0f, 4.0f).sound(SoundType.WOOD).noOcclusion(), StadiumBlocks.BLEACHER));
    public static final RegistryObject<Block> ARENA_RAIL_GLASS = BLOCKS.register("arena_rail_glass",
            () -> new StadiumBlocks.ArenaGlassBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_BLUE).strength(1.2f, 3.0f).sound(SoundType.GLASS).noOcclusion()));
    public static final RegistryObject<Block> ARENA_TRIM_GOLD = BLOCKS.register("arena_trim_gold",
            () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.GOLD).strength(2.5f, 6.0f).sound(SoundType.METAL).lightLevel(s -> 4)));
    public static final RegistryObject<Block> ARENA_JUMBOTRON_FRAME = BLOCKS.register("arena_jumbotron_frame",
            () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(3.0f, 8.0f).sound(SoundType.METAL)));
    public static final RegistryObject<Block> ARENA_JUMBOTRON_CORE = BLOCKS.register("arena_jumbotron_core",
            () -> new StadiumBlocks.ArenaJumbotronCoreBlock(BlockBehaviour.Properties.of().mapColor(MapColor.GOLD).strength(3.0f, 8.0f).sound(SoundType.METAL).lightLevel(s -> 12)));

    // v11.0.0 Arcade & Collector's Hall (10 Diegetic 3D Animated Objects!)
    private static BlockBehaviour.Properties arcadeProps(MapColor color, SoundType sound, int light) {
        return BlockBehaviour.Properties.of().mapColor(color).strength(2.2f, 5.0f).sound(sound).noOcclusion().lightLevel(s -> light);
    }

    public static final RegistryObject<Block> CLAW_MACHINE = BLOCKS.register("claw_machine",
            () -> new com.fatgoats.tcg.block.ArcadeObjectBlock(arcadeProps(MapColor.COLOR_PINK, SoundType.GLASS, 8), com.fatgoats.tcg.block.ArcadeObjectType.CLAW_MACHINE));
    public static final RegistryObject<Block> PRIZE_WHEEL = BLOCKS.register("prize_wheel",
            () -> new com.fatgoats.tcg.block.ArcadeObjectBlock(arcadeProps(MapColor.GOLD, SoundType.METAL, 10), com.fatgoats.tcg.block.ArcadeObjectType.PRIZE_WHEEL));
    public static final RegistryObject<Block> TRADE_TABLE = BLOCKS.register("trade_table",
            () -> new com.fatgoats.tcg.block.ArcadeObjectBlock(arcadeProps(MapColor.COLOR_CYAN, SoundType.GLASS, 6), com.fatgoats.tcg.block.ArcadeObjectType.TRADE_TABLE));
    public static final RegistryObject<Block> CARD_VAULT = BLOCKS.register("card_vault",
            () -> new com.fatgoats.tcg.block.ArcadeObjectBlock(arcadeProps(MapColor.COLOR_BLACK, SoundType.NETHERITE_BLOCK, 4), com.fatgoats.tcg.block.ArcadeObjectType.CARD_VAULT));
    public static final RegistryObject<Block> FOIL_CHAMBER = BLOCKS.register("foil_chamber",
            () -> new com.fatgoats.tcg.block.ArcadeObjectBlock(arcadeProps(MapColor.COLOR_PURPLE, SoundType.GLASS, 12), com.fatgoats.tcg.block.ArcadeObjectType.FOIL_CHAMBER));
    public static final RegistryObject<Block> AUCTION_PODIUM = BLOCKS.register("auction_podium",
            () -> new com.fatgoats.tcg.block.ArcadeObjectBlock(arcadeProps(MapColor.GOLD, SoundType.WOOD, 8), com.fatgoats.tcg.block.ArcadeObjectType.AUCTION_PODIUM));
    public static final RegistryObject<Block> HOLO_DUMMY = BLOCKS.register("holo_dummy",
            () -> new com.fatgoats.tcg.block.ArcadeObjectBlock(arcadeProps(MapColor.COLOR_LIGHT_BLUE, SoundType.METAL, 6), com.fatgoats.tcg.block.ArcadeObjectType.HOLO_DUMMY));
    public static final RegistryObject<Block> BOOSTER_RACK = BLOCKS.register("booster_rack",
            () -> new com.fatgoats.tcg.block.ArcadeObjectBlock(arcadeProps(MapColor.COLOR_BLUE, SoundType.GLASS, 5), com.fatgoats.tcg.block.ArcadeObjectType.BOOSTER_RACK));
    public static final RegistryObject<Block> APPRAISAL_DESK = BLOCKS.register("appraisal_desk",
            () -> new com.fatgoats.tcg.block.ArcadeObjectBlock(arcadeProps(MapColor.COLOR_GREEN, SoundType.WOOD, 7), com.fatgoats.tcg.block.ArcadeObjectType.APPRAISAL_DESK));
    public static final RegistryObject<Block> PACK_RIPPER = BLOCKS.register("pack_ripper",
            () -> new com.fatgoats.tcg.block.ArcadeObjectBlock(arcadeProps(MapColor.COLOR_RED, SoundType.METAL, 6), com.fatgoats.tcg.block.ArcadeObjectType.PACK_RIPPER));

    // v12.0.0 Grand Spectacle (10 Animated Cutscene & Showcase Blocks!)
    public static final RegistryObject<Block> SUMMON_ALTAR = BLOCKS.register("summon_altar",
            () -> new com.fatgoats.tcg.block.SpectacleBlock(arcadeProps(MapColor.COLOR_PURPLE, SoundType.POLISHED_DEEPSLATE, 10), com.fatgoats.tcg.block.SpectacleBlockType.SUMMON_ALTAR));
    public static final RegistryObject<Block> TOURNAMENT_BOARD = BLOCKS.register("tournament_board",
            () -> new com.fatgoats.tcg.block.SpectacleBlock(arcadeProps(MapColor.GOLD, SoundType.METAL, 9), com.fatgoats.tcg.block.SpectacleBlockType.TOURNAMENT_BOARD));
    public static final RegistryObject<Block> DECK_PORTAL = BLOCKS.register("deck_portal",
            () -> new com.fatgoats.tcg.block.SpectacleBlock(arcadeProps(MapColor.COLOR_CYAN, SoundType.GLASS, 12), com.fatgoats.tcg.block.SpectacleBlockType.DECK_PORTAL));
    public static final RegistryObject<Block> BOUNTY_BOARD = BLOCKS.register("bounty_board",
            () -> new com.fatgoats.tcg.block.SpectacleBlock(arcadeProps(MapColor.WOOD, SoundType.WOOD, 5), com.fatgoats.tcg.block.SpectacleBlockType.BOUNTY_BOARD));
    public static final RegistryObject<Block> PRESTIGE_SHRINE = BLOCKS.register("prestige_shrine",
            () -> new com.fatgoats.tcg.block.SpectacleBlock(arcadeProps(MapColor.COLOR_MAGENTA, SoundType.AMETHYST, 13), com.fatgoats.tcg.block.SpectacleBlockType.PRESTIGE_SHRINE));
    public static final RegistryObject<Block> PACK_CANNON = BLOCKS.register("pack_cannon",
            () -> new com.fatgoats.tcg.block.SpectacleBlock(arcadeProps(MapColor.COLOR_RED, SoundType.METAL, 6), com.fatgoats.tcg.block.SpectacleBlockType.PACK_CANNON));
    public static final RegistryObject<Block> SHOWCASE_RING = BLOCKS.register("showcase_ring",
            () -> new com.fatgoats.tcg.block.SpectacleBlock(arcadeProps(MapColor.GOLD, SoundType.GLASS, 11), com.fatgoats.tcg.block.SpectacleBlockType.SHOWCASE_RING));
    public static final RegistryObject<Block> WALKOUT_GATE = BLOCKS.register("walkout_gate",
            () -> new com.fatgoats.tcg.block.SpectacleBlock(arcadeProps(MapColor.GOLD, SoundType.METAL, 12), com.fatgoats.tcg.block.SpectacleBlockType.WALKOUT_GATE));
    public static final RegistryObject<Block> STREAK_KIOSK = BLOCKS.register("streak_kiosk",
            () -> new com.fatgoats.tcg.block.SpectacleBlock(arcadeProps(MapColor.COLOR_LIGHT_BLUE, SoundType.METAL, 9), com.fatgoats.tcg.block.SpectacleBlockType.STREAK_KIOSK));
    public static final RegistryObject<Block> PHOTO_BOOTH = BLOCKS.register("photo_booth",
            () -> new com.fatgoats.tcg.block.SpectacleBlock(arcadeProps(MapColor.COLOR_PINK, SoundType.METAL, 10), com.fatgoats.tcg.block.SpectacleBlockType.PHOTO_BOOTH));

    private ModBlocks() {}
}
