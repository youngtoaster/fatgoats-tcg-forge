package com.fatgoats.tcg.registry;

import com.fatgoats.tcg.FatGoatsMod;
import com.fatgoats.tcg.entity.SpectatorSeat;
import com.fatgoats.tcg.entity.CardMerchantEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, FatGoatsMod.MODID);

    public static final RegistryObject<EntityType<CardMerchantEntity>> CARD_MERCHANT =
            ENTITIES.register("card_merchant", () -> EntityType.Builder.of(CardMerchantEntity::new, MobCategory.CREATURE)
                    .sized(0.6f, 1.95f)
                    .clientTrackingRange(10)
                    .build("card_merchant"));

    public static final RegistryObject<EntityType<SpectatorSeat>> SPECTATOR_SEAT =
            ENTITIES.register("spectator_seat", () -> EntityType.Builder.<SpectatorSeat>of(SpectatorSeat::new,MobCategory.MISC)
                    .sized(.05f,.05f).noSave().noSummon().clientTrackingRange(10).build("spectator_seat"));

    private ModEntities() {}
}
