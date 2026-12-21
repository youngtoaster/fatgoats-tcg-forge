package com.fatgoats.tcg.data;

public enum CardElement {
    FIRE("Fire", "FIR", 0xFF6B4A),
    WATER("Water", "WTR", 0x4DB8FF),
    EARTH("Earth", "ERT", 0xC49A5A),
    WIND("Wind", "WND", 0x8CE8B5),
    LIGHTNING("Lightning", "LTG", 0xFFE052),
    NATURE("Nature", "NAT", 0x62D96B),
    DARK("Dark", "DRK", 0xA468E0),
    SHADOW("Shadow", "SHD", 0x6D789C),
    ARCANE("Arcane", "ARC", 0xC87CFF),
    DIVINE("Divine", "DIV", 0xFFF0A6),
    CELESTIAL("Celestial", "CEL", 0xFFD966),
    CHAOS("Chaos", "CHS", 0xFF5C8A),
    STEEL("Steel", "STL", 0xB8C4D4);

    public final String label;
    public final String code;
    public final int rgb;

    CardElement(String label, String code, int rgb) {
        this.label = label;
        this.code = code;
        this.rgb = rgb;
    }

    public static CardElement fromString(String s) {
        if (s == null) return ARCANE;
        for (CardElement e : values()) {
            if (e.name().equalsIgnoreCase(s)) return e;
        }
        return ARCANE;
    }

    /**
     * Tactical affinity multiplier when attacker strikes defender.
     * Returns 1.35f (Super Effective), 0.78f (Resisted), or 1.0f (Neutral).
     */
    public float matchupAgainst(CardElement defender) {
        if (defender == null || this == defender) return 1.0f;
        return switch (this) {
            case FIRE -> (defender == NATURE || defender == EARTH) ? 1.35f : (defender == WATER ? 0.78f : 1.0f);
            case WATER -> (defender == FIRE || defender == EARTH) ? 1.35f : (defender == LIGHTNING || defender == NATURE ? 0.78f : 1.0f);
            case NATURE -> (defender == WATER || defender == EARTH) ? 1.35f : (defender == FIRE || defender == WIND ? 0.78f : 1.0f);
            case EARTH -> (defender == LIGHTNING || defender == FIRE) ? 1.35f : (defender == WATER || defender == NATURE ? 0.78f : 1.0f);
            case LIGHTNING -> (defender == WATER || defender == WIND) ? 1.35f : (defender == EARTH ? 0.78f : 1.0f);
            case WIND -> (defender == NATURE || defender == EARTH) ? 1.35f : (defender == LIGHTNING ? 0.78f : 1.0f);
            case DARK, SHADOW -> (defender == ARCANE || defender == DIVINE) ? 1.35f : (defender == CELESTIAL ? 0.78f : 1.0f);
            case DIVINE, CELESTIAL -> (defender == DARK || defender == SHADOW || defender == CHAOS) ? 1.35f : 1.0f;
            case ARCANE -> (defender == CHAOS || defender == WIND) ? 1.35f : (defender == SHADOW ? 0.78f : 1.0f);
            case CHAOS -> (defender == DIVINE || defender == EARTH) ? 1.35f : (defender == CELESTIAL ? 0.78f : 1.0f);
            case STEEL -> (defender == NATURE || defender == EARTH || defender == WIND) ? 1.35f : ((defender == FIRE || defender == LIGHTNING) ? 0.78f : 1.0f);
        };
    }
}
