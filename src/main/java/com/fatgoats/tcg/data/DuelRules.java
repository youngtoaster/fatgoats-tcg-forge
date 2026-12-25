package com.fatgoats.tcg.data;

import java.util.List;

/**
 * Pure, deterministic rule engine for FatGoats Duel Rules 2.0.
 * Shared by server (PvPDuelManager), client HUD (PvPDuelScreen), and RulesCheck tests.
 */
public final class DuelRules {
    public static final int MAX_ENERGY = 100;
    public static final int START_ENERGY = 50;
    public static final int ENERGY_PER_TURN = 25;
    public static final int GUARD_ENERGY_BONUS = 20;
    public static final int SKILL_COST = 30;
    public static final int SKILL_COOLDOWN = 2;
    public static final int MAX_KOS = 3;
    public static final int OVERTIME_ROUND = 12;
    public static final int WEATHER_SHIFT_ROUNDS = 4;

    public enum Weather {
        CLEAR("Clear Skies", "CLR", 0x9BB6D8, "Neutral battlefield"),
        SOLAR("Solar Flare", "SOL", 0xFF9C38, "Fire/Divine/Celestial +20% ATK · Water -10%"),
        MONSOON("Monsoon", "MON", 0x4EC8FF, "Water/Lightning/Wind +20% ATK · Fire -15%"),
        ECLIPSE("Eclipse", "ECL", 0xB862FF, "Dark/Shadow/Chaos +20% ATK · Arcane +10 Energy"),
        BLOOM("Verdant Bloom", "BLM", 0x62E87A, "Nature/Earth/Steel +150 Regen & +15% DEF");

        public final String label;
        public final String code;
        public final int rgb;
        public final String summary;

        Weather(String label, String code, int rgb, String summary) {
            this.label = label;
            this.code = code;
            this.rgb = rgb;
            this.summary = summary;
        }

        public float attackMult(CardElement el) {
            return switch (this) {
                case SOLAR -> (el == CardElement.FIRE || el == CardElement.DIVINE || el == CardElement.CELESTIAL)
                        ? 1.20f : (el == CardElement.WATER ? 0.90f : 1.0f);
                case MONSOON -> (el == CardElement.WATER || el == CardElement.LIGHTNING || el == CardElement.WIND)
                        ? 1.20f : (el == CardElement.FIRE ? 0.85f : 1.0f);
                case ECLIPSE -> (el == CardElement.DARK || el == CardElement.SHADOW || el == CardElement.CHAOS)
                        ? 1.20f : 1.0f;
                default -> 1.0f;
            };
        }

        public float defMult(CardElement el) {
            if (this == BLOOM && (el == CardElement.NATURE || el == CardElement.EARTH || el == CardElement.STEEL)) {
                return 1.15f;
            }
            return 1.0f;
        }

        public int bonusEnergy(CardElement el) {
            return (this == ECLIPSE && el == CardElement.ARCANE) ? 10 : 0;
        }

        public int bonusRegen(CardElement el) {
            return (this == BLOOM && (el == CardElement.NATURE || el == CardElement.EARTH || el == CardElement.STEEL))
                    ? 150 : 0;
        }

        public static Weather forRound(int round) {
            Weather[] all = values();
            return all[(Math.max(0, round - 1) / WEATHER_SHIFT_ROUNDS) % all.length];
        }

        public static Weather byCode(String code) {
            for (Weather w : values()) if (w.code.equals(code)) return w;
            return CLEAR;
        }
    }

    public record SkillSpec(String name, String desc, int color) {}

    /** Energy cost required to summon a card of the given rarity. */
    public static int summonCost(CardRarity rarity) {
        if (rarity == null) return 0;
        return switch (rarity) {
            case RARE -> 0;
            case ULTRA_RARE -> 15;
            case LEGENDARY -> 25;
            case MYTHIC_RARE -> 40;
            case SECRET_RARE -> 55;
        };
    }

    /** Effective summon cost — guarantees a player can NEVER be soft-locked with no affordable card. */
    public static int effectiveSummonCost(CardDefinition card, List<CardDefinition> roster, int energy) {
        int base = summonCost(card.rarity());
        if (energy >= base) return base;
        boolean anyAffordable = false;
        int cheapest = Integer.MAX_VALUE;
        for (CardDefinition c : roster) {
            int cost = summonCost(c.rarity());
            if (cost <= energy) anyAffordable = true;
            if (cost < cheapest) cheapest = cost;
        }
        return (!anyAffordable && base == cheapest) ? 0 : base;
    }

    /** Signature playable SKILL rule for every element. */
    public static SkillSpec skillFor(CardElement el) {
        if (el == null) el = CardElement.ARCANE;
        return switch (el) {
            case FIRE -> new SkillSpec("Inferno Burst", "Strike + BURN (180/turn, 3t)", 0xFF6B3A);
            case WATER -> new SkillSpec("Tidal Mend", "+520 HP & cleanse debuffs", 0x4DB8FF);
            case EARTH -> new SkillSpec("Fortress Wall", "SHIELD 600 + DEF stance", 0xC49A5A);
            case WIND -> new SkillSpec("Gale Strike", "Pierce Guard + HASTE (2t)", 0x8CE8B5);
            case LIGHTNING -> new SkillSpec("Volt Shock", "Strike + 38% STUN chance", 0xFFE052);
            case NATURE -> new SkillSpec("Bloom Restore", "+350 LP + REGEN (220/turn, 3t)", 0x62D96B);
            case DARK -> new SkillSpec("Shadow Siphon", "Drain 40% HP + CURSE (2t)", 0xA468E0);
            case SHADOW -> new SkillSpec("Nightfall Fang", "Drain 40% HP + CURSE (2t)", 0x7E8AB8);
            case ARCANE -> new SkillSpec("Arcane Surge", "Strike + +40% ULT & +25% HYPE", 0xC87CFF);
            case DIVINE -> new SkillSpec("Sacred Aegis", "Cleanse + SHIELD 450 + +300 LP", 0xFFF0A6);
            case CELESTIAL -> new SkillSpec("Starlight Ward", "Cleanse + SHIELD 450 + +300 LP", 0xFFD966);
            case CHAOS -> new SkillSpec("Wild Dice", "Random: 1.8× hit / Steal 30E / Debuff", 0xFF5C8A);
            case STEEL -> new SkillSpec("Iron Counter", "THORNS (40% reflect) + SHIELD 350", 0xB8C4D4);
        };
    }

    /** Squad Tag Synergy: playing a card sharing the previous card's character tag grants ATK & Energy bonus! */
    public static boolean hasSynergy(String prevTag, CardDefinition next) {
        return prevTag != null && !prevTag.isBlank() && next != null && prevTag.equalsIgnoreCase(next.character());
    }

    /** Computes damage incorporating ATK, DEF, element matchup, weather, stance, status effects, synergy & overtime. */
    public static int computeDamage(
            CardDefinition atkDef,
            CardDefinition defDef,
            Weather weather,
            boolean atkSynergy,
            boolean atkHaste,
            boolean atkCurse,
            boolean defGuarded,
            boolean defStance,
            boolean isUlt,
            boolean hypeCrit,
            boolean speedCrit,
            boolean pierceGuard,
            int round,
            float rngRoll
    ) {
        float mult = defDef != null ? atkDef.element().matchupAgainst(defDef.element()) : 1.0f;
        mult *= weather.attackMult(atkDef.element());
        if (atkSynergy) mult *= 1.15f;
        if (atkHaste) mult *= 1.20f;
        if (atkCurse) mult *= 0.80f;
        if (isUlt) mult *= 1.85f;
        if (hypeCrit) mult *= 1.25f;
        if (speedCrit) mult *= 1.20f;
        if (round >= OVERTIME_ROUND) mult *= 1.35f;

        // Real DEF mitigation: higher DEF cards genuinely soak more damage (up to ~34%!).
        float effDef = defDef != null ? defDef.def() * weather.defMult(defDef.element()) : 0f;
        float defFactor = 1.0f - Math.min(0.34f, effDef / 7200f);
        float guardMult = (defGuarded && !pierceGuard) ? 0.45f : 1.0f;
        float stanceMult = defStance ? 0.62f : 1.0f;

        float raw = atkDef.atk() * mult * defFactor * guardMult * stanceMult * (0.45f + 0.14f * rngRoll);
        return Math.max(140, Math.round(raw));
    }

    /** Chance for faster defender to quick-dodge an attack (0..0.22). */
    public static float dodgeChance(CardDefinition atkDef, CardDefinition defDef, boolean defHaste) {
        if (atkDef == null || defDef == null) return 0f;
        int diff = defDef.spd() - atkDef.spd();
        float base = diff > 0 ? Math.min(0.18f, diff / 2800f) : 0f;
        if (defHaste) base += 0.10f;
        return Math.min(0.24f, base);
    }

    /** True when attacker has a decisive speed advantage for a Speed Crit (+20% DMG). */
    public static boolean isSpeedCrit(CardDefinition atkDef, CardDefinition defDef) {
        return atkDef != null && defDef != null && (atkDef.spd() - defDef.spd()) >= 300;
    }

    private DuelRules() {}
}
