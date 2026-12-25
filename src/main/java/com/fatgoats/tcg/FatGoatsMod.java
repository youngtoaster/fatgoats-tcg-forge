package com.fatgoats.tcg;

import com.fatgoats.tcg.entity.CardMerchantEntity;
import com.fatgoats.tcg.network.ModNetwork;
import com.fatgoats.tcg.registry.*;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.MissingMappingsEvent;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

@Mod(FatGoatsMod.MODID)
public class FatGoatsMod {
    public static final String MODID = "fatgoats";
    public static final Logger LOGGER = LogManager.getLogger(MODID);

    public FatGoatsMod() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();

        ModBlocks.BLOCKS.register(modEventBus);
        ModItems.ITEMS.register(modEventBus);
        ModBlockEntities.BLOCK_ENTITIES.register(modEventBus);
        ModEntities.ENTITIES.register(modEventBus);
        ModCreativeTabs.TABS.register(modEventBus);
        ModSounds.SOUNDS.register(modEventBus);

        modEventBus.addListener(this::commonSetup);
        modEventBus.addListener(this::onEntityAttributes);

        MinecraftForge.EVENT_BUS.addListener(this::retirePets);
    }

    // Only the retired pet and its egg may be silently dropped from older worlds.
    private void retirePets(MissingMappingsEvent event) {
        event.getMappings(ForgeRegistries.Keys.ENTITY_TYPES, MODID).stream()
                .filter(m -> m.getKey().getPath().equals("astral_goat")).forEach(m -> m.ignore());
        event.getMappings(ForgeRegistries.Keys.ITEMS, MODID).stream()
                .filter(m -> m.getKey().getPath().equals("astral_goat_spawn_egg")).forEach(m -> m.ignore());
    }

    private void commonSetup(final FMLCommonSetupEvent event) {
        event.enqueueWork(ModNetwork::register);
        LOGGER.info("FatGoats TCG Forge 1.20.1 initialized with {} cards!", com.fatgoats.tcg.data.ModCards.ALL.size());
    }

    private void onEntityAttributes(final EntityAttributeCreationEvent event) {
        event.put(ModEntities.CARD_MERCHANT.get(), CardMerchantEntity.createAttributes().build());
    }
}
