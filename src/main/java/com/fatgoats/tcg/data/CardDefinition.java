package com.fatgoats.tcg.data;

import net.minecraft.resources.ResourceLocation;

import java.util.List;

public record CardDefinition(
        int index,
        String id,
        String name,
        String title,
        String character,
        String type,
        CardRarity rarity,
        CardElement element,
        int hp,
        int atk,
        int def,
        int spd,
        int accentRgb,
        String quote,
        String lore,
        String ability,
        String questId,
        String questDesc,
        String questHint,
        List<String> questItems
) {
    public ResourceLocation frontTexture() {
        return new ResourceLocation("fatgoats", "textures/card/" + id + ".png");
    }

    public static final ResourceLocation BACK_TEXTURE = new ResourceLocation("fatgoats", "textures/card/card_back.png");
    public static final ResourceLocation FOIL_TEXTURE = new ResourceLocation("fatgoats", "textures/card/foil_overlay.png");

    public String itemId() {
        return "card_" + id;
    }

    public int powerScore() {
        return hp + atk + def + spd;
    }
}
