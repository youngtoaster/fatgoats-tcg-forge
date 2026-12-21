package com.fatgoats.tcg.registry;

import com.fatgoats.tcg.FatGoatsMod;
import com.fatgoats.tcg.entity.AstralGoatEntity;
import com.fatgoats.tcg.entity.CardMerchantEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, FatGoatsMod.MODID);

    public static final RegistryObject<EntityType<AstralGoatEntity>> ASTRAL_GOAT =
            ENTITIES.register("astral_goat", () -> EntityType.Builder.of(AstralGoatEntity::new, MobCategory.CREATURE)
                    .sized(0.7f, 0.9f)
                    .clientTrackingRange(10)
                    .build("astral_goat"));

    public static final RegistryObject<EntityType<CardMerchantEntity>> CARD_MERCHANT =
            ENTITIES.register("card_merchant", () -> EntityType.Builder.of(CardMerchantEntity::new, MobCategory.CREATURE)
                    .sized(0.6f, 1.95f)
                    .clientTrackingRange(10)
                    .build("card_merchant"));

    private ModEntities() {}
}
