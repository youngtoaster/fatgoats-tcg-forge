package com.fatgoats.tcg.registry;

import com.fatgoats.tcg.FatGoatsMod;
import com.fatgoats.tcg.data.CardHelper;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public final class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, FatGoatsMod.MODID);

    public static final RegistryObject<CreativeModeTab> FATGOATS_TAB = TABS.register("fatgoats_tab", () ->
            CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.fatgoats"))
                    .icon(() -> new ItemStack(ModItems.TRADING_CARD_BOOK.get()))
                    .displayItems((params, output) -> {
                        output.accept(ModItems.TRADING_CARD_BOOK.get());
                        // Admin Book ONLY visible to operators / admins in Creative!
                        if (params.hasPermissions()) {
                            output.accept(ModItems.ADMIN_BOOK.get());
                        }
                        output.accept(ModItems.BOOSTER_PACK.get());
                        output.accept(ModItems.GOD_PACK.get());
                        output.accept(ModItems.CHAOS_PACK.get());
                        output.accept(ModItems.CARD_SLAB.get());
                        output.accept(ModItems.GOLDEN_SLAB.get());
                        output.accept(ModItems.CARD_RESTORER.get());
                        output.accept(ModItems.FOIL_SPRAY.get());
                        output.accept(ModItems.SHARD_POUCH.get());
                        output.accept(ModItems.MERCHANT_BELL.get());
                        output.accept(ModItems.CARD_MAGNET.get());
                        output.accept(ModItems.PARTY_POPPER.get());
                        output.accept(ModItems.CARD_CRACKER.get());
                        output.accept(ModItems.CARD_SLEEVE.get());
                        output.accept(ModItems.CARD_DUPLICATOR.get());
                        output.accept(ModItems.RELIC_STAFF.get());
                        output.accept(ModItems.TRADE_SCROLL.get());
                        output.accept(ModItems.ASTRAL_CROWN.get());

                        output.accept(ModItems.CARD_DISPLAY_STAND.get());
                        output.accept(ModItems.CARD_WALL_DISPLAY.get());
                        output.accept(ModItems.CARD_GLASS_CASE.get());
                        output.accept(ModItems.CARD_HOLOGRAM_PROJECTOR.get());
                        output.accept(ModItems.CARD_SLAB_DISPLAY.get());
                        output.accept(ModItems.CARD_MULTI_CASE.get());
                        output.accept(ModItems.DISPLAY_BINDER.get());
                        output.accept(ModItems.HALL_OF_FAME.get());
                        output.accept(ModItems.VENDING_STAND.get());
                        output.accept(ModItems.FUSION_ANVIL.get());
                        output.accept(ModItems.GACHA_MACHINE.get());
                        output.accept(ModItems.CLAW_MACHINE.get());
                        output.accept(ModItems.PRIZE_WHEEL.get());
                        output.accept(ModItems.TRADE_TABLE.get());
                        output.accept(ModItems.CARD_VAULT.get());
                        output.accept(ModItems.FOIL_CHAMBER.get());
                        output.accept(ModItems.AUCTION_PODIUM.get());
                        output.accept(ModItems.HOLO_DUMMY.get());
                        output.accept(ModItems.BOOSTER_RACK.get());
                        output.accept(ModItems.APPRAISAL_DESK.get());
                        output.accept(ModItems.PACK_RIPPER.get());
                        output.accept(ModItems.SUMMON_ALTAR.get());
                        output.accept(ModItems.TOURNAMENT_BOARD.get());
                        output.accept(ModItems.DECK_PORTAL.get());
                        output.accept(ModItems.BOUNTY_BOARD.get());
                        output.accept(ModItems.PRESTIGE_SHRINE.get());
                        output.accept(ModItems.PACK_CANNON.get());
                        output.accept(ModItems.SHOWCASE_RING.get());
                        output.accept(ModItems.WALKOUT_GATE.get());
                        output.accept(ModItems.STREAK_KIOSK.get());
                        output.accept(ModItems.PHOTO_BOOTH.get());
                        output.accept(ModItems.AIRDROP_FLARE.get());
                        output.accept(ModItems.SCRATCH_TICKET.get());
                        output.accept(ModItems.METEOR_BEACON.get());
                        output.accept(ModItems.CARD_DRONE.get());
                        output.accept(ModItems.DUEL_ARENA.get());
                        output.accept(ModItems.DUEL_STADIUM_KIT.get());
                        output.accept(ModItems.ARENA_FLOOR_TILE.get());
                        output.accept(ModItems.ARENA_CARPET.get());
                        output.accept(ModItems.ARENA_WALL_PANEL.get());
                        output.accept(ModItems.ARENA_PILLAR.get());
                        output.accept(ModItems.ARENA_LIGHT_STRIP.get());
                        output.accept(ModItems.ARENA_BLEACHER.get());
                        output.accept(ModItems.ARENA_RAIL_GLASS.get());
                        output.accept(ModItems.ARENA_TRIM_GOLD.get());
                        output.accept(ModItems.ARENA_JUMBOTRON_FRAME.get());
                        output.accept(ModItems.ARENA_JUMBOTRON_CORE.get());

                        output.accept(ModItems.CARD_MERCHANT_SPAWN_EGG.get());

                        // All registered cards
                        for (RegistryObject<Item> cardRo : ModItems.CARDS.values()) {
                            output.accept(cardRo.get());
                        }
                        // Bonus preview: Foil Toaster King & PSA 10 Donovan!
                        output.accept(CardHelper.createStack("toaster", 1, true, 0));
                        output.accept(CardHelper.createStack("donovan", 1, true, 10));
                        var chaosPreview = CardHelper.createStack("camila", 1, true, 0);
                        CardHelper.setChaos(chaosPreview, true);
                        output.accept(chaosPreview);
                        var goldPreview = CardHelper.createStack("king_ritz", 1, true, 0);
                        CardHelper.setGold(goldPreview, true);
                        output.accept(goldPreview);
                    })
                    .build()
    );

    private ModCreativeTabs() {}
}
