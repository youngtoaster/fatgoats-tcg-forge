package com.fatgoats.tcg.data;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

public final class CardRelicEffects {

    private static void eff(ServerPlayer p, MobEffect effect, int ticks, int amp) {
        p.addEffect(new MobEffectInstance(effect, ticks, amp, true, false, true));
    }

    private static void trail(ServerPlayer p, ParticleOptions particle) {
        if (p.level() instanceof ServerLevel sl) {
            sl.sendParticles(particle, p.getX(), p.getY() + 0.6, p.getZ(), 2, 0.25, 0.35, 0.25, 0.02);
        }
    }

    public static void apply(ServerPlayer p, CardDefinition def) {
        if (p == null || def == null) return;
        boolean sprinting = p.isSprinting();
        boolean sneaking = p.isCrouching();
        boolean inWater = p.isInWater() || p.isSwimming();

        switch (def.id()) {
            case "donovan" -> {
                if (inWater) {
                    eff(p, MobEffects.WATER_BREATHING, 45, 0);
                    eff(p, MobEffects.DOLPHINS_GRACE, 45, 0);
                    eff(p, MobEffects.CONDUIT_POWER, 45, 0);
                }
            }
            case "yungdueler" -> eff(p, MobEffects.HERO_OF_THE_VILLAGE, 45, 0);
            case "yungdueler_new_kid" -> {
                eff(p, MobEffects.DAMAGE_RESISTANCE, 45, 1);
                eff(p, MobEffects.ABSORPTION, 45, 0);
            }
            case "aaron" -> eff(p, MobEffects.DAMAGE_RESISTANCE, 45, 1);
            case "toaster" -> {
                eff(p, MobEffects.FIRE_RESISTANCE, 45, 0);
                eff(p, MobEffects.REGENERATION, 45, 0);
            }
            case "toaster_ranger" -> {
                eff(p, MobEffects.DAMAGE_BOOST, 45, 1);
                eff(p, MobEffects.FIRE_RESISTANCE, 45, 0);
                eff(p, MobEffects.JUMP, 45, 1);
            }
            case "cyrus" -> {
                if (inWater) {
                    eff(p, MobEffects.DOLPHINS_GRACE, 45, 1);
                    eff(p, MobEffects.NIGHT_VISION, 220, 0);
                }
            }
            case "mikey" -> {
                if (sneaking) {
                    eff(p, MobEffects.NIGHT_VISION, 220, 0);
                    eff(p, MobEffects.MOVEMENT_SPEED, 45, 1);
                }
            }
            case "mikey_bear" -> {
                eff(p, MobEffects.SATURATION, 45, 0);
                eff(p, MobEffects.REGENERATION, 45, 0);
                if (sneaking) eff(p, MobEffects.DAMAGE_RESISTANCE, 45, 1);
            }
            case "stealth" -> {
                eff(p, MobEffects.MOVEMENT_SPEED, 45, 1);
                eff(p, MobEffects.DIG_SPEED, 45, 0);
                if (sprinting) trail(p, ParticleTypes.ELECTRIC_SPARK);
            }
            case "black_mr_beast" -> {
                eff(p, MobEffects.HERO_OF_THE_VILLAGE, 45, 1);
                eff(p, MobEffects.LUCK, 45, 1);
            }
            case "rupert" -> {
                eff(p, MobEffects.DIG_SPEED, 45, 1);
                eff(p, MobEffects.JUMP, 45, 0);
                eff(p, MobEffects.MOVEMENT_SPEED, 45, 0);
            }
            case "camila" -> {
                eff(p, MobEffects.SLOW_FALLING, 45, 0);
                eff(p, MobEffects.JUMP, 45, 1);
                eff(p, MobEffects.MOVEMENT_SPEED, 45, 0);
                if (sprinting || !p.onGround()) trail(p, ParticleTypes.CHERRY_LEAVES);
            }
            case "dylan" -> {
                eff(p, MobEffects.DAMAGE_RESISTANCE, 45, 0);
                eff(p, MobEffects.NIGHT_VISION, 220, 0);
                if (sprinting) trail(p, ParticleTypes.DRAGON_BREATH);
            }
            case "syd" -> {
                eff(p, MobEffects.DIG_SPEED, 45, 1);
                eff(p, MobEffects.MOVEMENT_SPEED, 45, 1);
                if (sprinting) trail(p, ParticleTypes.CAMPFIRE_COSY_SMOKE);
            }
            case "nkosi" -> {
                eff(p, MobEffects.JUMP, 45, 1);
                eff(p, MobEffects.MOVEMENT_SPEED, 45, 0);
                if (sprinting) trail(p, ParticleTypes.CLOUD);
            }
            case "nickolas" -> {
                eff(p, MobEffects.DAMAGE_BOOST, 45, 1);
                eff(p, MobEffects.DAMAGE_RESISTANCE, 45, 0);
                if (sprinting) trail(p, ParticleTypes.SMOKE);
            }
            case "royal_dickhead" -> {
                eff(p, MobEffects.SATURATION, 45, 0);
                eff(p, MobEffects.DAMAGE_RESISTANCE, 45, 1);
                if (sprinting) trail(p, ParticleTypes.HAPPY_VILLAGER);
            }
            case "bdlap" -> {
                eff(p, MobEffects.DAMAGE_BOOST, 45, 1);
                eff(p, MobEffects.MOVEMENT_SPEED, 45, 1);
                if (sprinting) trail(p, ParticleTypes.FIREWORK);
            }
            case "berry_host" -> {
                eff(p, MobEffects.LUCK, 45, 1);
                eff(p, MobEffects.HERO_OF_THE_VILLAGE, 45, 0);
                if (sprinting) trail(p, ParticleTypes.TOTEM_OF_UNDYING);
            }
            case "berry_camo" -> {
                if (sneaking) eff(p, MobEffects.INVISIBILITY, 45, 0);
                eff(p, MobEffects.MOVEMENT_SPEED, 45, 0);
                eff(p, MobEffects.DAMAGE_RESISTANCE, 45, 0);
                if (sprinting) trail(p, ParticleTypes.SPORE_BLOSSOM_AIR);
            }
            case "berry_ninja" -> {
                eff(p, MobEffects.DAMAGE_BOOST, 45, 1);
                eff(p, MobEffects.NIGHT_VISION, 220, 0);
                if (sprinting) trail(p, ParticleTypes.FLAME);
            }
            case "toaster_sage_toads" -> {
                eff(p, MobEffects.JUMP, 45, 1);
                eff(p, MobEffects.DAMAGE_RESISTANCE, 45, 1);
                eff(p, MobEffects.ABSORPTION, 45, 0);
                if (sprinting) trail(p, ParticleTypes.SPORE_BLOSSOM_AIR);
            }
            case "toaster_tailed_beast" -> {
                eff(p, MobEffects.FIRE_RESISTANCE, 45, 0);
                eff(p, MobEffects.MOVEMENT_SPEED, 45, 1);
                eff(p, MobEffects.REGENERATION, 45, 0);
                if (sprinting) trail(p, ParticleTypes.FLAME);
            }
            case "toaster_six_paths" -> {
                eff(p, MobEffects.SLOW_FALLING, 45, 0);
                eff(p, MobEffects.DAMAGE_BOOST, 45, 2);
                eff(p, MobEffects.ABSORPTION, 45, 1);
                if (sprinting) trail(p, ParticleTypes.TOTEM_OF_UNDYING);
            }
            case "toaster_ninja_hero" -> {
                eff(p, MobEffects.DIG_SPEED, 45, 1);
                eff(p, MobEffects.MOVEMENT_SPEED, 45, 0);
                if (sprinting) trail(p, ParticleTypes.CLOUD);
            }
            case "dueler_kame_hero" -> {
                eff(p, MobEffects.DAMAGE_BOOST, 45, 1);
                eff(p, MobEffects.MOVEMENT_SPEED, 45, 1);
                eff(p, MobEffects.JUMP, 45, 0);
                if (sprinting) trail(p, ParticleTypes.ELECTRIC_SPARK);
            }
            case "aaron_faithful_wizard" -> {
                eff(p, MobEffects.REGENERATION, 45, 0);
                eff(p, MobEffects.FIRE_RESISTANCE, 45, 0);
                if (sprinting) trail(p, ParticleTypes.ELECTRIC_SPARK);
            }
            case "toaster_brave_knight" -> {
                eff(p, MobEffects.DAMAGE_RESISTANCE, 45, 1);
                eff(p, MobEffects.FIRE_RESISTANCE, 45, 0);
                eff(p, MobEffects.DAMAGE_BOOST, 45, 1);
                if (sprinting) trail(p, ParticleTypes.FLAME);
            }
            case "toaster_paper_bag_vigilante" -> {
                eff(p, MobEffects.MOVEMENT_SPEED, 45, 1);
                eff(p, MobEffects.DIG_SPEED, 45, 1);
                eff(p, MobEffects.SATURATION, 45, 0);
                if (sprinting) trail(p, ParticleTypes.TOTEM_OF_UNDYING);
            }
            case "devin_colorado_kid" -> {
                eff(p, MobEffects.DAMAGE_RESISTANCE, 45, 0);
                eff(p, MobEffects.FIRE_RESISTANCE, 45, 0);
                if (sprinting) trail(p, ParticleTypes.SNOWFLAKE);
            }
            case "jacob_block_survivor" -> {
                eff(p, MobEffects.DIG_SPEED, 45, 1);
                eff(p, MobEffects.DAMAGE_RESISTANCE, 45, 1);
                if (sprinting) trail(p, ParticleTypes.CRIT);
            }
            case "jacob_the_celebrant", "jewcob_the_celebrant" -> {
                eff(p, MobEffects.REGENERATION, 45, 0);
                eff(p, MobEffects.ABSORPTION, 45, 1);
                eff(p, MobEffects.HERO_OF_THE_VILLAGE, 45, 1);
                if (sprinting) trail(p, ParticleTypes.TOTEM_OF_UNDYING);
            }
            case "jacob_ark_survivor" -> {
                eff(p, MobEffects.NIGHT_VISION, 220, 0);
                eff(p, MobEffects.DAMAGE_BOOST, 45, 1);
                eff(p, MobEffects.MOVEMENT_SPEED, 45, 1);
                if (sprinting) trail(p, ParticleTypes.ELECTRIC_SPARK);
            }
            case "mr_lean_party_king" -> {
                eff(p, MobEffects.MOVEMENT_SPEED, 45, 1);
                eff(p, MobEffects.JUMP, 45, 1);
                if (sprinting) trail(p, ParticleTypes.END_ROD);
            }
            case "lord_toaster_bedroom_vigilante" -> {
                eff(p, MobEffects.REGENERATION, 45, 0);
                eff(p, MobEffects.DAMAGE_RESISTANCE, 45, 0);
                if (sprinting) trail(p, ParticleTypes.HEART);
            }
            case "jacob_ritz_cracker" -> {
                eff(p, MobEffects.SATURATION, 45, 0);
                eff(p, MobEffects.REGENERATION, 45, 0);
                if (sprinting) trail(p, ParticleTypes.TOTEM_OF_UNDYING);
            }
            case "devin_rat_king" -> {
                eff(p, MobEffects.NIGHT_VISION, 220, 0);
                eff(p, MobEffects.MOVEMENT_SPEED, 45, 1);
                if (sprinting) trail(p, ParticleTypes.SMOKE);
            }
            case "king_ritz" -> {
                eff(p, MobEffects.ABSORPTION, 45, 1);
                eff(p, MobEffects.DAMAGE_RESISTANCE, 45, 1);
                eff(p, MobEffects.DAMAGE_BOOST, 45, 1);
                if (sprinting) trail(p, ParticleTypes.FLAME);
            }
            case "stealth_lee_clan" -> {
                if (sneaking) eff(p, MobEffects.INVISIBILITY, 45, 0);
                eff(p, MobEffects.MOVEMENT_SPEED, 45, 1);
                eff(p, MobEffects.JUMP, 45, 1);
                if (sprinting) trail(p, ParticleTypes.CHERRY_LEAVES);
            }
            case "yungdoor" -> {
                eff(p, MobEffects.DAMAGE_RESISTANCE, 45, 2);
                eff(p, MobEffects.ABSORPTION, 45, 1);
                if (sprinting) trail(p, ParticleTypes.PORTAL);
            }
            case "fatgoats_brotherhood" -> {
                eff(p, MobEffects.DAMAGE_BOOST, 45, 2);
                eff(p, MobEffects.MOVEMENT_SPEED, 45, 1);
                eff(p, MobEffects.DAMAGE_RESISTANCE, 45, 1);
                eff(p, MobEffects.REGENERATION, 45, 0);
                eff(p, MobEffects.ABSORPTION, 45, 1);
                if (sprinting) trail(p, ParticleTypes.END_ROD);
            }
            case "high_on_stealth" -> {
                eff(p, MobEffects.SLOW_FALLING, 45, 0);
                eff(p, MobEffects.REGENERATION, 45, 0);
                if (sprinting) trail(p, ParticleTypes.CAMPFIRE_COSY_SMOKE);
            }
            case "devin_pregame_boot" -> {
                eff(p, MobEffects.DAMAGE_BOOST, 45, 1);
                eff(p, MobEffects.MOVEMENT_SPEED, 45, 1);
                if (sprinting) trail(p, ParticleTypes.FIREWORK);
            }
            case "devin_pregame_couch" -> {
                eff(p, MobEffects.DAMAGE_RESISTANCE, 45, 1);
                eff(p, MobEffects.SATURATION, 45, 0);
                if (sprinting) trail(p, ParticleTypes.HAPPY_VILLAGER);
            }
            case "devin_over_indulged" -> {
                eff(p, MobEffects.REGENERATION, 45, 0);
                eff(p, MobEffects.FIRE_RESISTANCE, 45, 0);
                if (sprinting) trail(p, ParticleTypes.SPLASH);
            }
            case "nick_cameraman_chronicles" -> {
                eff(p, MobEffects.NIGHT_VISION, 220, 0);
                eff(p, MobEffects.MOVEMENT_SPEED, 45, 0);
                eff(p, MobEffects.DIG_SPEED, 45, 0);
                if (sprinting) trail(p, ParticleTypes.ELECTRIC_SPARK);
            }
            case "jacob_swashbuckler" -> {
                eff(p, MobEffects.MOVEMENT_SPEED, 45, 1);
                eff(p, MobEffects.JUMP, 45, 1);
                eff(p, MobEffects.DAMAGE_BOOST, 45, 0);
                if (sprinting) trail(p, ParticleTypes.CRIT);
            }
            case "darren_holiday_cheerlord" -> {
                eff(p, MobEffects.REGENERATION, 45, 0);
                eff(p, MobEffects.FIRE_RESISTANCE, 45, 0);
                eff(p, MobEffects.LUCK, 45, 0);
                if (sprinting) trail(p, ParticleTypes.HAPPY_VILLAGER);
            }
            case "darren_dapper_tycoon" -> {
                eff(p, MobEffects.DAMAGE_RESISTANCE, 45, 0);
                eff(p, MobEffects.LUCK, 45, 1);
                eff(p, MobEffects.HERO_OF_THE_VILLAGE, 45, 0);
                if (sprinting) trail(p, ParticleTypes.WAX_ON);
            }
            case "darren_culinary_master" -> {
                eff(p, MobEffects.FIRE_RESISTANCE, 45, 0);
                eff(p, MobEffects.SATURATION, 45, 0);
                eff(p, MobEffects.DIG_SPEED, 45, 0);
                if (sprinting) trail(p, ParticleTypes.FLAME);
            }
            default -> {}
        }
    }

    private CardRelicEffects() {}
}
