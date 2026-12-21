package com.fatgoats.tcg.data;

public enum CardRarity {
    RARE("Rare", "RARE", 0x62D6F5, 3, 15, 60, 42),
    ULTRA_RARE("Ultra Rare", "ULTRA", 0xB378F0, 4, 30, 120, 28),
    LEGENDARY("Legendary", "LEGEND", 0xF5D07A, 5, 50, 220, 18),
    MYTHIC_RARE("Mythic Rare", "MYTHIC", 0xFF7B54, 6, 100, 420, 9),
    SECRET_RARE("Secret Rare", "SECRET", 0xF08CE8, 7, 200, 800, 3);

    public final String label;
    public final String shortLabel;
    public final int rgb;
    public final int stars;
    public final int salvageShards;
    public final int craftShards;
    public final int packWeight;

    CardRarity(String label, String shortLabel, int rgb, int stars, int salvageShards, int craftShards, int packWeight) {
        this.label = label;
        this.shortLabel = shortLabel;
        this.rgb = rgb;
        this.stars = stars;
        this.salvageShards = salvageShards;
        this.craftShards = craftShards;
        this.packWeight = packWeight;
    }

    public static CardRarity fromString(String s) {
        if (s == null) return LEGENDARY;
        return switch (s.toLowerCase()) {
            case "rare" -> RARE;
            case "ultra rare" -> ULTRA_RARE;
            case "mythic rare" -> MYTHIC_RARE;
            case "secret rare" -> SECRET_RARE;
            default -> LEGENDARY;
        };
    }
}
