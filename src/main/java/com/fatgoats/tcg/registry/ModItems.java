package com.fatgoats.tcg.registry;

import com.fatgoats.tcg.FatGoatsMod;
import com.fatgoats.tcg.data.CardDefinition;
import com.fatgoats.tcg.data.ModCards;
import com.fatgoats.tcg.item.*;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.LinkedHashMap;
import java.util.Map;

public final class ModItems {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, FatGoatsMod.MODID);

    public static final Map<String, RegistryObject<Item>> CARDS = new LinkedHashMap<>();

    static {
        for (CardDefinition def : ModCards.ALL) {
            RegistryObject<Item> ro = ITEMS.register(def.itemId(), () -> new TradingCardItem(def));
            CARDS.put(def.id(), ro);
        }
    }

    public static final RegistryObject<Item> TRADING_CARD_BOOK = ITEMS.register("trading_card_book",
            () -> new BinderItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant()));

    public static final RegistryObject<Item> BOOSTER_PACK = ITEMS.register("booster_pack",
            () -> new BoosterPackItem(new Item.Properties().stacksTo(16).rarity(Rarity.RARE)));

    public static final RegistryObject<Item> CARD_SLAB = ITEMS.register("card_slab",
            () -> new CardSlabItem(new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON)));

    public static final RegistryObject<Item> ASTRAL_CROWN = ITEMS.register("astral_crown",
            () -> new AstralCrownItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant()));

    // Admin / Operator Command Book (only shown in Creative tab to OPs, server-gated >= 2!)
    public static final RegistryObject<Item> ADMIN_BOOK = ITEMS.register("admin_book",
            () -> new AdminBookItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant()));

    // 10 New Fun, Flashy TCG Items!
    public static final RegistryObject<Item> GOD_PACK = ITEMS.register("god_pack",
            () -> new SpecialTcgItems.GodPackItem(new Item.Properties().stacksTo(8).rarity(Rarity.EPIC)));
    public static final RegistryObject<Item> CHAOS_PACK = ITEMS.register("chaos_pack",
            () -> new SpecialTcgItems.ChaosPackItem(new Item.Properties().stacksTo(16).rarity(Rarity.RARE)));
    public static final RegistryObject<Item> GOLDEN_SLAB = ITEMS.register("golden_slab",
            () -> new SpecialTcgItems.GoldenSlabItem(new Item.Properties().stacksTo(16).rarity(Rarity.EPIC)));
    public static final RegistryObject<Item> CARD_RESTORER = ITEMS.register("card_restorer",
            () -> new SpecialTcgItems.CardRestorerItem(new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON)));
    public static final RegistryObject<Item> FOIL_SPRAY = ITEMS.register("foil_spray",
            () -> new SpecialTcgItems.FoilSprayItem(new Item.Properties().stacksTo(8).rarity(Rarity.RARE)));
    public static final RegistryObject<Item> SHARD_POUCH = ITEMS.register("shard_pouch",
            () -> new SpecialTcgItems.ShardPouchItem(new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON)));
    public static final RegistryObject<Item> MERCHANT_BELL = ITEMS.register("merchant_bell",
            () -> new SpecialTcgItems.MerchantBellItem(new Item.Properties().stacksTo(4).rarity(Rarity.RARE)));
    public static final RegistryObject<Item> CARD_MAGNET = ITEMS.register("card_magnet",
            () -> new SpecialTcgItems.CardMagnetItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE).fireResistant()));
    public static final RegistryObject<Item> PARTY_POPPER = ITEMS.register("party_popper",
            () -> new SpecialTcgItems.PartyPopperItem(new Item.Properties().stacksTo(32).rarity(Rarity.UNCOMMON)));

    // v6.0.0 New Tools & Station Block Items
    public static final RegistryObject<Item> CARD_CRACKER = ITEMS.register("card_cracker",
            () -> new SpecialTcgItems.CardCrackerItem(new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON)));
    public static final RegistryObject<Item> CARD_SLEEVE = ITEMS.register("card_sleeve",
            () -> new SpecialTcgItems.CardSleeveItem(new Item.Properties().stacksTo(32).rarity(Rarity.UNCOMMON)));
    public static final RegistryObject<Item> CARD_DUPLICATOR = ITEMS.register("card_duplicator",
            () -> new SpecialTcgItems.CardDuplicatorItem(new Item.Properties().stacksTo(4).rarity(Rarity.EPIC)));
    public static final RegistryObject<Item> RELIC_STAFF = ITEMS.register("relic_staff",
            () -> new RelicStaffItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant()));
    public static final RegistryObject<Item> TRADE_SCROLL = ITEMS.register("trade_scroll",
            () -> new TradeScrollItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));

    public static final RegistryObject<Item> HALL_OF_FAME = ITEMS.register("hall_of_fame",
            () -> new TcgBlockItem(ModBlocks.HALL_OF_FAME.get(), new Item.Properties().rarity(Rarity.EPIC)));
    public static final RegistryObject<Item> VENDING_STAND = ITEMS.register("vending_stand",
            () -> new TcgBlockItem(ModBlocks.VENDING_STAND.get(), new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> FUSION_ANVIL = ITEMS.register("fusion_anvil",
            () -> new TcgBlockItem(ModBlocks.FUSION_ANVIL.get(), new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> GACHA_MACHINE = ITEMS.register("gacha_machine",
            () -> new TcgBlockItem(ModBlocks.GACHA_MACHINE.get(), new Item.Properties().rarity(Rarity.RARE)));

    // Display Block Items
    public static final RegistryObject<Item> CARD_DISPLAY_STAND = ITEMS.register("card_display_stand",
            () -> new TcgBlockItem(ModBlocks.CARD_DISPLAY_STAND.get(), new Item.Properties()));
    public static final RegistryObject<Item> CARD_WALL_DISPLAY = ITEMS.register("card_wall_display",
            () -> new TcgBlockItem(ModBlocks.CARD_WALL_DISPLAY.get(), new Item.Properties()));
    public static final RegistryObject<Item> CARD_GLASS_CASE = ITEMS.register("card_glass_case",
            () -> new TcgBlockItem(ModBlocks.CARD_GLASS_CASE.get(), new Item.Properties().rarity(Rarity.UNCOMMON)));
    public static final RegistryObject<Item> CARD_HOLOGRAM_PROJECTOR = ITEMS.register("card_hologram_projector",
            () -> new TcgBlockItem(ModBlocks.CARD_HOLOGRAM_PROJECTOR.get(), new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> CARD_SLAB_DISPLAY = ITEMS.register("card_slab_display",
            () -> new TcgBlockItem(ModBlocks.CARD_SLAB_DISPLAY.get(), new Item.Properties().rarity(Rarity.UNCOMMON)));
    public static final RegistryObject<Item> CARD_MULTI_CASE = ITEMS.register("card_multi_case",
            () -> new TcgBlockItem(ModBlocks.CARD_MULTI_CASE.get(), new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> DISPLAY_BINDER = ITEMS.register("display_binder",
            () -> new TcgBlockItem(ModBlocks.DISPLAY_BINDER.get(), new Item.Properties().rarity(Rarity.UNCOMMON)));
    public static final RegistryObject<Item> DUEL_ARENA = ITEMS.register("duel_arena",
            () -> new TcgBlockItem(ModBlocks.DUEL_ARENA.get(), new Item.Properties().rarity(Rarity.RARE)));

    // v8.0.0 Grand Duel Arena Stadium Kit & 10 Custom Stadium Blocks
    public static final RegistryObject<Item> DUEL_STADIUM_KIT = ITEMS.register("duel_stadium_kit",
            () -> new DuelStadiumKitItem(new Item.Properties().stacksTo(4).rarity(Rarity.EPIC).fireResistant()));
    public static final RegistryObject<Item> ARENA_FLOOR_TILE = ITEMS.register("arena_floor_tile",
            () -> new TcgBlockItem(ModBlocks.ARENA_FLOOR_TILE.get(), new Item.Properties()));
    public static final RegistryObject<Item> ARENA_CARPET = ITEMS.register("arena_carpet",
            () -> new TcgBlockItem(ModBlocks.ARENA_CARPET.get(), new Item.Properties()));
    public static final RegistryObject<Item> ARENA_WALL_PANEL = ITEMS.register("arena_wall_panel",
            () -> new TcgBlockItem(ModBlocks.ARENA_WALL_PANEL.get(), new Item.Properties()));
    public static final RegistryObject<Item> ARENA_PILLAR = ITEMS.register("arena_pillar",
            () -> new TcgBlockItem(ModBlocks.ARENA_PILLAR.get(), new Item.Properties()));
    public static final RegistryObject<Item> ARENA_LIGHT_STRIP = ITEMS.register("arena_light_strip",
            () -> new TcgBlockItem(ModBlocks.ARENA_LIGHT_STRIP.get(), new Item.Properties()));
    public static final RegistryObject<Item> ARENA_BLEACHER = ITEMS.register("arena_bleacher",
            () -> new TcgBlockItem(ModBlocks.ARENA_BLEACHER.get(), new Item.Properties()));
    public static final RegistryObject<Item> ARENA_RAIL_GLASS = ITEMS.register("arena_rail_glass",
            () -> new TcgBlockItem(ModBlocks.ARENA_RAIL_GLASS.get(), new Item.Properties()));
    public static final RegistryObject<Item> ARENA_TRIM_GOLD = ITEMS.register("arena_trim_gold",
            () -> new TcgBlockItem(ModBlocks.ARENA_TRIM_GOLD.get(), new Item.Properties().rarity(Rarity.UNCOMMON)));
    public static final RegistryObject<Item> ARENA_JUMBOTRON_FRAME = ITEMS.register("arena_jumbotron_frame",
            () -> new TcgBlockItem(ModBlocks.ARENA_JUMBOTRON_FRAME.get(), new Item.Properties()));
    public static final RegistryObject<Item> ARENA_JUMBOTRON_CORE = ITEMS.register("arena_jumbotron_core",
            () -> new TcgBlockItem(ModBlocks.ARENA_JUMBOTRON_CORE.get(), new Item.Properties().rarity(Rarity.EPIC)));

    // v11.0.0 Arcade & Collector's Hall Items (10 Diegetic 3D Animated Objects!)
    public static final RegistryObject<Item> CLAW_MACHINE = ITEMS.register("claw_machine",
            () -> new TcgBlockItem(ModBlocks.CLAW_MACHINE.get(), new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> PRIZE_WHEEL = ITEMS.register("prize_wheel",
            () -> new TcgBlockItem(ModBlocks.PRIZE_WHEEL.get(), new Item.Properties().rarity(Rarity.EPIC)));
    public static final RegistryObject<Item> TRADE_TABLE = ITEMS.register("trade_table",
            () -> new TcgBlockItem(ModBlocks.TRADE_TABLE.get(), new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> CARD_VAULT = ITEMS.register("card_vault",
            () -> new TcgBlockItem(ModBlocks.CARD_VAULT.get(), new Item.Properties().rarity(Rarity.EPIC)));
    public static final RegistryObject<Item> FOIL_CHAMBER = ITEMS.register("foil_chamber",
            () -> new TcgBlockItem(ModBlocks.FOIL_CHAMBER.get(), new Item.Properties().rarity(Rarity.EPIC)));
    public static final RegistryObject<Item> AUCTION_PODIUM = ITEMS.register("auction_podium",
            () -> new TcgBlockItem(ModBlocks.AUCTION_PODIUM.get(), new Item.Properties().rarity(Rarity.EPIC)));
    public static final RegistryObject<Item> HOLO_DUMMY = ITEMS.register("holo_dummy",
            () -> new TcgBlockItem(ModBlocks.HOLO_DUMMY.get(), new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> BOOSTER_RACK = ITEMS.register("booster_rack",
            () -> new TcgBlockItem(ModBlocks.BOOSTER_RACK.get(), new Item.Properties().rarity(Rarity.UNCOMMON)));
    public static final RegistryObject<Item> APPRAISAL_DESK = ITEMS.register("appraisal_desk",
            () -> new TcgBlockItem(ModBlocks.APPRAISAL_DESK.get(), new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> PACK_RIPPER = ITEMS.register("pack_ripper",
            () -> new TcgBlockItem(ModBlocks.PACK_RIPPER.get(), new Item.Properties().rarity(Rarity.RARE)));

    // v12.0.0 Grand Spectacle (10 Block Items + 4 Animated Tool/Event Items!)
    public static final RegistryObject<Item> SUMMON_ALTAR = ITEMS.register("summon_altar", () -> new TcgBlockItem(ModBlocks.SUMMON_ALTAR.get(), new Item.Properties().rarity(Rarity.EPIC)));
    public static final RegistryObject<Item> TOURNAMENT_BOARD = ITEMS.register("tournament_board", () -> new TcgBlockItem(ModBlocks.TOURNAMENT_BOARD.get(), new Item.Properties().rarity(Rarity.EPIC)));
    public static final RegistryObject<Item> DECK_PORTAL = ITEMS.register("deck_portal", () -> new TcgBlockItem(ModBlocks.DECK_PORTAL.get(), new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> BOUNTY_BOARD = ITEMS.register("bounty_board", () -> new TcgBlockItem(ModBlocks.BOUNTY_BOARD.get(), new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> PRESTIGE_SHRINE = ITEMS.register("prestige_shrine", () -> new TcgBlockItem(ModBlocks.PRESTIGE_SHRINE.get(), new Item.Properties().rarity(Rarity.EPIC)));
    public static final RegistryObject<Item> PACK_CANNON = ITEMS.register("pack_cannon", () -> new TcgBlockItem(ModBlocks.PACK_CANNON.get(), new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> SHOWCASE_RING = ITEMS.register("showcase_ring", () -> new TcgBlockItem(ModBlocks.SHOWCASE_RING.get(), new Item.Properties().rarity(Rarity.EPIC)));
    public static final RegistryObject<Item> WALKOUT_GATE = ITEMS.register("walkout_gate", () -> new TcgBlockItem(ModBlocks.WALKOUT_GATE.get(), new Item.Properties().rarity(Rarity.EPIC)));
    public static final RegistryObject<Item> STREAK_KIOSK = ITEMS.register("streak_kiosk", () -> new TcgBlockItem(ModBlocks.STREAK_KIOSK.get(), new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> PHOTO_BOOTH = ITEMS.register("photo_booth", () -> new TcgBlockItem(ModBlocks.PHOTO_BOOTH.get(), new Item.Properties().rarity(Rarity.RARE)));

    public static final RegistryObject<Item> AIRDROP_FLARE = ITEMS.register("airdrop_flare", () -> new SpectacleItems.AirdropFlareItem(new Item.Properties().stacksTo(8).rarity(Rarity.EPIC)));
    public static final RegistryObject<Item> SCRATCH_TICKET = ITEMS.register("scratch_ticket", () -> new SpectacleItems.ScratchTicketItem(new Item.Properties().stacksTo(16).rarity(Rarity.RARE)));
    public static final RegistryObject<Item> METEOR_BEACON = ITEMS.register("meteor_beacon", () -> new SpectacleItems.MeteorBeaconItem(new Item.Properties().stacksTo(4).rarity(Rarity.EPIC)));
    public static final RegistryObject<Item> CARD_DRONE = ITEMS.register("card_drone", () -> new SpectacleItems.CardDroneItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant()));

    // Spawn Eggs
    public static final RegistryObject<Item> CARD_MERCHANT_SPAWN_EGG = ITEMS.register("card_merchant_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.CARD_MERCHANT, 0x1E2235, 0xD9A441, new Item.Properties()));

    private ModItems() {}
}
