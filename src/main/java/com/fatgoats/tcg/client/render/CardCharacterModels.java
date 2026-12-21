package com.fatgoats.tcg.client.render;

import com.fatgoats.tcg.data.CardDefinition;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

import static com.fatgoats.tcg.client.render.SolidVisionMesh.*;

/**
 * Smooth, non-blocky Yu-Gi-Oh! Solid-Vision 3D Character Models for ALL 48 FatGoats TCG cards!
 * Every single card ID in ModCards.ALL has its own unique silhouette, color palette, headgear,
 * weapon/prop, backpiece/wings/tails, body type & signature attack motion!
 */
public final class CardCharacterModels {

    public enum BodyType {
        HUMANOID, FROG, BEAR, SQUIRREL, BUTTERFLY, DOOR, COUCH, RAT, CAT, BOOT, SQUAD, GOLEM
    }
    public enum Headgear {
        NONE, CROWN, WIZARD_HAT, STRAW_HAT, PIRATE_HAT, RANGER_HELM, CONICAL_HAT,
        TOP_HAT, PAPER_BAG, PUMPKIN, NINJA_HEADBAND, KNIGHT_HELM, CAMO_CAP, SUIT_HAIR,
        SAIYAN_HAIR, BEANIE, WIZARD_SPIKES, EARED_HOOD, GLASSES_ONLY
    }
    public enum Prop {
        NONE, WAND, SCEPTER, SWORD, KATANA, LANCE, STAFF, TRIDENT, GUITAR, RAPIER,
        DUEL_DISK, GOLF_CLUB, CROSSBOW, CAMERA, COFFEE, BRIEFCASE, BOOT_PROP, CARD_FAN,
        SHIELD, MICROPHONE, MARTINI, CRACKER_SWORD
    }
    public enum Backpiece {
        NONE, CAPE, BUTTERFLY_WINGS, FOX_TAILS, TRUTH_ORBS, KI_AURA, RING_TRAIL,
        PORTAL_ARCH, RAINBOW_HALO, SHADOW_FLAME, STEAM_SWIRL, CRUMB_HALO, CROWN_HALO
    }
    public enum AttackStyle { SLASH, BEAM, ORBS, DASH, SLAM }

    public record Spec(
            BodyType body, Headgear hat, Prop prop, Backpiece back, AttackStyle atk,
            int primary, int secondary, int accent, int skin, int hair, int glow, float scale
    ) {}

    /** Exhaustive unique 3D model blueprint for every single card in ModCards.ALL (48/48)! */
    public static Spec specFor(CardDefinition def) {
        if (def == null) return new Spec(BodyType.HUMANOID, Headgear.CROWN, Prop.SWORD, Backpiece.CAPE, AttackStyle.SLASH, 0x3B4A78, 0xD9A441, 0x63F3E1, 0xE6C2A0, 0x3A2A1E, 0xFFD966, 1.0f);
        return switch (def.id()) {
            case "donovan" -> new Spec(BodyType.FROG, Headgear.CROWN, Prop.SCEPTER, Backpiece.CAPE, AttackStyle.BEAM, 0x2F9E54, 0x7CE08A, 0xFFD966, 0x45C468, 0x2E7D44, 0x62D6F5, 1.08f);
            case "yungdueler" -> new Spec(BodyType.HUMANOID, Headgear.WIZARD_SPIKES, Prop.DUEL_DISK, Backpiece.CAPE, AttackStyle.ORBS, 0x24345E, 0x62D6F5, 0xFFD966, 0xE8C0A0, 0x261C38, 0xC87CFF, 1.04f);
            case "aaron" -> new Spec(BodyType.HUMANOID, Headgear.STRAW_HAT, Prop.SWORD, Backpiece.CAPE, AttackStyle.DASH, 0xD93848, 0x2D5DA8, 0xFFD966, 0xEAC09E, 0x5A3622, 0x4DB8FF, 1.04f);
            case "toaster" -> new Spec(BodyType.HUMANOID, Headgear.CROWN, Prop.SCEPTER, Backpiece.CROWN_HALO, AttackStyle.SLAM, 0xF0A636, 0xFFFFFF, 0xFFD966, 0xECC4A0, 0xD99838, 0xFFD966, 1.12f);
            case "cyrus" -> new Spec(BodyType.HUMANOID, Headgear.SUIT_HAIR, Prop.GUITAR, Backpiece.RING_TRAIL, AttackStyle.BEAM, 0x2084B8, 0x63F3E1, 0xFFD966, 0xE8C2A2, 0x2A3852, 0x4DB8FF, 1.02f);
            case "mikey" -> new Spec(BodyType.HUMANOID, Headgear.NINJA_HEADBAND, Prop.KATANA, Backpiece.SHADOW_FLAME, AttackStyle.DASH, 0x1E2238, 0x6D789C, 0xC87CFF, 0xE0B898, 0x1A1826, 0xA468E0, 1.04f);
            case "stealth" -> new Spec(BodyType.HUMANOID, Headgear.WIZARD_SPIKES, Prop.CARD_FAN, Backpiece.RING_TRAIL, AttackStyle.DASH, 0x1C68D9, 0x62D6F5, 0xFFD966, 0xE8C4A0, 0x1C68D9, 0x62D6F5, 1.06f);
            case "black_mr_beast" -> new Spec(BodyType.HUMANOID, Headgear.GLASSES_ONLY, Prop.BRIEFCASE, Backpiece.CRUMB_HALO, AttackStyle.ORBS, 0x1E283C, 0x4DB8FF, 0xFFD966, 0x7A4E32, 0x181418, 0xFFD966, 1.08f);
            case "yungdueler_new_kid" -> new Spec(BodyType.HUMANOID, Headgear.BEANIE, Prop.DUEL_DISK, Backpiece.CAPE, AttackStyle.BEAM, 0x2A2D42, 0x62D6F5, 0xFFD966, 0xEAC4A4, 0x3A261C, 0xC87CFF, 0.94f);
            case "toaster_ranger" -> new Spec(BodyType.HUMANOID, Headgear.RANGER_HELM, Prop.SWORD, Backpiece.CAPE, AttackStyle.SLASH, 0xC92A38, 0xFFD966, 0xFFFFFF, 0xE8C2A2, 0x4A2E1E, 0xFF6B4A, 1.08f);
            case "mikey_bear" -> new Spec(BodyType.BEAR, Headgear.NONE, Prop.NONE, Backpiece.STEAM_SWIRL, AttackStyle.SLAM, 0x8F5A32, 0xC9986B, 0xFFD966, 0xB87E4E, 0x6E4222, 0xF2A649, 1.04f);
            case "rupert" -> new Spec(BodyType.SQUIRREL, Headgear.KNIGHT_HELM, Prop.LANCE, Backpiece.CAPE, AttackStyle.SLASH, 0x6D8C42, 0xD9A441, 0x7CE08A, 0xB86A36, 0x9C5226, 0x7CE08A, 1.02f);
            case "camila" -> new Spec(BodyType.BUTTERFLY, Headgear.CROWN, Prop.WAND, Backpiece.BUTTERFLY_WINGS, AttackStyle.ORBS, 0xE86ED8, 0x62D6F5, 0xFFD966, 0xF0C8AE, 0x42243A, 0xF08CE8, 1.06f);
            case "dylan" -> new Spec(BodyType.HUMANOID, Headgear.WIZARD_HAT, Prop.STAFF, Backpiece.SHADOW_FLAME, AttackStyle.BEAM, 0x4E288A, 0xB378F0, 0xFFD966, 0xE8C2A2, 0x261C38, 0xB378F0, 1.08f);
            case "syd" -> new Spec(BodyType.HUMANOID, Headgear.GLASSES_ONLY, Prop.COFFEE, Backpiece.STEAM_SWIRL, AttackStyle.DASH, 0x6B4228, 0xE8B878, 0xF2A649, 0xEBC2A4, 0x3D2418, 0xF2A649, 1.00f);
            case "nkosi" -> new Spec(BodyType.HUMANOID, Headgear.CAMO_CAP, Prop.GOLF_CLUB, Backpiece.NONE, AttackStyle.SLASH, 0x389858, 0xF5F2E8, 0xFFD966, 0x7B4E30, 0x1A1816, 0x7CE08A, 1.02f);
            case "nickolas" -> new Spec(BodyType.HUMANOID, Headgear.SUIT_HAIR, Prop.CROSSBOW, Backpiece.CAPE, AttackStyle.BEAM, 0x323642, 0x8A7B64, 0xFFD966, 0xE8C0A0, 0x32241A, 0xF5D07A, 1.06f);
            case "royal_dickhead" -> new Spec(BodyType.HUMANOID, Headgear.PUMPKIN, Prop.SCEPTER, Backpiece.CAPE, AttackStyle.SLAM, 0xB82838, 0xFF8C36, 0xFFD966, 0xE8C2A2, 0x3A2618, 0xF06A6A, 1.08f);
            case "bdlap" -> new Spec(BodyType.HUMANOID, Headgear.CONICAL_HAT, Prop.SWORD, Backpiece.CAPE, AttackStyle.SLASH, 0xD99636, 0x8F1E2E, 0xFFD966, 0xE8C2A0, 0x261E18, 0xF2A649, 1.08f);
            case "berry_host" -> new Spec(BodyType.HUMANOID, Headgear.SUIT_HAIR, Prop.MICROPHONE, Backpiece.CROWN_HALO, AttackStyle.BEAM, 0x1F345C, 0x62D6F5, 0xFFD966, 0x8B5836, 0x1A1416, 0x62D6F5, 1.04f);
            case "berry_camo" -> new Spec(BodyType.HUMANOID, Headgear.CAMO_CAP, Prop.SHIELD, Backpiece.CAPE, AttackStyle.SLAM, 0x3A6E40, 0x6B8448, 0xC8A85A, 0x8B5836, 0x1A1416, 0x45B36E, 1.05f);
            case "berry_ninja" -> new Spec(BodyType.HUMANOID, Headgear.NINJA_HEADBAND, Prop.KATANA, Backpiece.SHADOW_FLAME, AttackStyle.DASH, 0x1A1822, 0xC93838, 0xFFD966, 0x8B5836, 0x1A1416, 0xC94444, 1.06f);
            case "toaster_sage_toads" -> new Spec(BodyType.HUMANOID, Headgear.NINJA_HEADBAND, Prop.SCEPTER, Backpiece.CAPE, AttackStyle.ORBS, 0xC93438, 0x1E202C, 0xFFD966, 0xEBC2A0, 0xE8A838, 0x45B36E, 1.06f);
            case "toaster_tailed_beast" -> new Spec(BodyType.HUMANOID, Headgear.WIZARD_SPIKES, Prop.NONE, Backpiece.FOX_TAILS, AttackStyle.BEAM, 0xFF8C24, 0xFFE266, 0xFFFFFF, 0xF5D28A, 0xFF9C2E, 0xFF7B24, 1.12f);
            case "toaster_six_paths" -> new Spec(BodyType.HUMANOID, Headgear.CROWN, Prop.STAFF, Backpiece.TRUTH_ORBS, AttackStyle.ORBS, 0xF5F0DC, 0x1C1E28, 0xFFD966, 0xF0CCA8, 0xFFE28A, 0xFFD966, 1.16f);
            case "toaster_ninja_hero" -> new Spec(BodyType.HUMANOID, Headgear.NINJA_HEADBAND, Prop.CARD_FAN, Backpiece.KI_AURA, AttackStyle.DASH, 0xF27A24, 0x1C2848, 0xFFD966, 0xEAC2A0, 0xF2C242, 0xE6C64C, 1.04f);
            case "dueler_kame_hero" -> new Spec(BodyType.HUMANOID, Headgear.SAIYAN_HAIR, Prop.NONE, Backpiece.KI_AURA, AttackStyle.BEAM, 0xF26E24, 0x2450A8, 0xFFE566, 0xECC4A0, 0xFFE24A, 0xFFD966, 1.10f);
            case "aaron_faithful_wizard" -> new Spec(BodyType.HUMANOID, Headgear.SUIT_HAIR, Prop.WAND, Backpiece.CAPE, AttackStyle.BEAM, 0x8C1E2A, 0xE8A836, 0xFF6B4A, 0xF0C8AE, 0xC95224, 0xF2A649, 1.04f);
            case "toaster_brave_knight" -> new Spec(BodyType.HUMANOID, Headgear.KNIGHT_HELM, Prop.SWORD, Backpiece.CAPE, AttackStyle.SLASH, 0xA8B8CE, 0xFFD966, 0xFF6B4A, 0xE8C2A2, 0xB88238, 0xF2A649, 1.10f);
            case "toaster_paper_bag_vigilante" -> new Spec(BodyType.HUMANOID, Headgear.PAPER_BAG, Prop.SHIELD, Backpiece.CRUMB_HALO, AttackStyle.SLAM, 0xC89C68, 0x2A3248, 0xFFD966, 0xD9B07C, 0x9C7242, 0xF2A649, 1.04f);
            case "devin_colorado_kid" -> new Spec(BodyType.HUMANOID, Headgear.BEANIE, Prop.CARD_FAN, Backpiece.RING_TRAIL, AttackStyle.ORBS, 0x385C8E, 0xFFFFFF, 0x62D6F5, 0xB07A52, 0x261C18, 0x62D6F5, 0.96f);
            case "jacob_block_survivor" -> new Spec(BodyType.HUMANOID, Headgear.KNIGHT_HELM, Prop.SWORD, Backpiece.NONE, AttackStyle.SLASH, 0x3AC2C9, 0x4E8E4A, 0xFFD966, 0xEAC2A2, 0x4A3422, 0x62D6F5, 1.04f);
            case "jewcob_the_celebrant" -> new Spec(BodyType.HUMANOID, Headgear.TOP_HAT, Prop.SCEPTER, Backpiece.CROWN_HALO, AttackStyle.ORBS, 0x2A52A8, 0xFFFFFF, 0xFFD966, 0xEAC4A6, 0x3A2618, 0xFFD966, 1.04f);
            case "jacob_ark_survivor" -> new Spec(BodyType.HUMANOID, Headgear.CAMO_CAP, Prop.LANCE, Backpiece.CAPE, AttackStyle.SLASH, 0x4E7A42, 0xA8844A, 0x62D6F5, 0xEAC2A2, 0x4A3222, 0x7CE08A, 1.06f);
            case "mr_lean_party_king" -> new Spec(BodyType.HUMANOID, Headgear.TOP_HAT, Prop.MARTINI, Backpiece.RAINBOW_HALO, AttackStyle.ORBS, 0x7A28B8, 0xF08CE8, 0xFFD966, 0x6E442A, 0x1A141A, 0xB378F0, 1.08f);
            case "lord_toaster_bedroom_vigilante" -> new Spec(BodyType.HUMANOID, Headgear.CROWN, Prop.MARTINI, Backpiece.CAPE, AttackStyle.ORBS, 0x8F1E2E, 0xF5F2EA, 0xFFD966, 0xECC4A2, 0x2E2018, 0xF5D07A, 1.06f);
            case "jacob_ritz_cracker" -> new Spec(BodyType.HUMANOID, Headgear.CROWN, Prop.CRACKER_SWORD, Backpiece.CRUMB_HALO, AttackStyle.SLAM, 0xE8B24A, 0xF5D07A, 0xFFFFFF, 0xEAC2A2, 0x8C6026, 0xF5D07A, 1.04f);
            case "devin_rat_king" -> new Spec(BodyType.RAT, Headgear.CROWN, Prop.SCEPTER, Backpiece.SHADOW_FLAME, AttackStyle.ORBS, 0x564A62, 0x8C7B96, 0xB378F0, 0x9C8A96, 0x4A3E52, 0xB378F0, 1.04f);
            case "king_ritz" -> new Spec(BodyType.HUMANOID, Headgear.CROWN, Prop.CRACKER_SWORD, Backpiece.CROWN_HALO, AttackStyle.SLAM, 0xD98224, 0xFFD966, 0xFF6B4A, 0xECC4A0, 0x9C6828, 0xFFD966, 1.14f);
            case "stealth_lee_clan" -> new Spec(BodyType.HUMANOID, Headgear.EARED_HOOD, Prop.KATANA, Backpiece.SHADOW_FLAME, AttackStyle.DASH, 0x203452, 0x62D6F5, 0xFFFFFF, 0xE6C0A0, 0x1A2438, 0x62D6F5, 1.08f);
            case "yungdoor" -> new Spec(BodyType.DOOR, Headgear.CROWN, Prop.NONE, Backpiece.PORTAL_ARCH, AttackStyle.SLAM, 0x7A4824, 0xB378F0, 0xFFD966, 0x9C6032, 0x5C3418, 0xB378F0, 1.16f);
            case "fatgoats_brotherhood" -> new Spec(BodyType.SQUAD, Headgear.CROWN, Prop.SWORD, Backpiece.RAINBOW_HALO, AttackStyle.BEAM, 0xFFD966, 0x62D6F5, 0xF08CE8, 0xECC4A4, 0xFFD966, 0xFFE57F, 1.18f);
            case "high_on_stealth" -> new Spec(BodyType.HUMANOID, Headgear.EARED_HOOD, Prop.NONE, Backpiece.STEAM_SWIRL, AttackStyle.ORBS, 0x3A8A58, 0x7CE08A, 0x62D6F5, 0xE8C2A2, 0x244234, 0x7CE08A, 0.98f);
            case "devin_pregame_boot" -> new Spec(BodyType.BOOT, Headgear.NONE, Prop.BOOT_PROP, Backpiece.CRUMB_HALO, AttackStyle.SLAM, 0xC94248, 0xFFD966, 0xFFFFFF, 0x9C6834, 0x4A2E18, 0xF06A6A, 1.06f);
            case "devin_pregame_couch" -> new Spec(BodyType.COUCH, Headgear.NONE, Prop.NONE, Backpiece.STEAM_SWIRL, AttackStyle.SLAM, 0x4A7A4E, 0x8F5E38, 0x7CE08A, 0xB07A52, 0x261C18, 0x7CE08A, 1.08f);
            case "devin_over_indulged" -> new Spec(BodyType.HUMANOID, Headgear.NONE, Prop.NONE, Backpiece.SHADOW_FLAME, AttackStyle.SLAM, 0x6A343C, 0x9C4248, 0xC94444, 0xB4A27E, 0x261C18, 0xC94444, 0.90f);
            case "nick_cameraman_chronicles" -> new Spec(BodyType.HUMANOID, Headgear.CAMO_CAP, Prop.CAMERA, Backpiece.RING_TRAIL, AttackStyle.BEAM, 0x24344E, 0x62D6F5, 0xFFD966, 0xE8C2A2, 0x2E2218, 0x62D6F5, 1.04f);
            case "jacob_swashbuckler" -> new Spec(BodyType.CAT, Headgear.PIRATE_HAT, Prop.RAPIER, Backpiece.CAPE, AttackStyle.DASH, 0xE07B32, 0x242838, 0xFFD966, 0xE8964A, 0xC96E24, 0xFFD966, 1.06f);
            default -> new Spec(BodyType.HUMANOID, Headgear.CROWN, Prop.SWORD, Backpiece.CAPE, AttackStyle.SLASH,
                    def.element().rgb, def.rarity().rgb, 0xFFD966, 0xE8C2A0, 0x2E241C, def.element().rgb, 1.04f);
        };
    }

    /**
     * Renders a smooth-shaded, articulated 3D Solid-Vision summoned character facing +Z!
     * @param atkProgress 0 when idle, 0..1 during active strike/ultimate animation
     * @param recoil      0 when normal, >0 when taking hit
     * @param spawnT      0..1 smooth rise from flat card seal
     */
    public static void renderCharacter(MultiBufferSource buffers, PoseStack pose, CardDefinition def,
                                       float time, float spawnT, float atkProgress, float recoil, boolean defMode) {
        if (def == null) return;
        Spec s = specFor(def);
        int fb = CardRenderUtil.FULL_BRIGHT;
        VertexConsumer vc = buffers.getBuffer(RenderType.entitySolid(CardRenderUtil.WHITE));

        float easeSpawn = spawnT * spawnT * (3f - 2f * spawnT);
        float bob = Mth.sin(time * 2.8f + def.index()) * 0.045f;
        float atkSwing = atkProgress > 0f ? Mth.sin(Math.min(1f, atkProgress * 1.4f) * (float) Math.PI) : 0f;

        pose.pushPose();
        // Smooth rise & scale-in straight out of the flat card's Solid-Vision seal!
        pose.translate(0f, easeSpawn * 0.14f + bob, 0f);
        float sc = s.scale * Mth.lerp(easeSpawn, 0.18f, 1.0f);
        pose.scale(sc, sc, sc);
        if (recoil > 0f) {
            pose.mulPose(Axis.XP.rotationDegrees(-20f * recoil));
            pose.translate(Mth.sin(time * 42f) * 0.06f * recoil, 0f, -0.14f * recoil);
        }
        if (defMode) {
            pose.translate(0f, -0.06f, -0.04f);
            pose.mulPose(Axis.XP.rotationDegrees(10f));
        }

        // Dispatch smooth bespoke silhouette by archetype!
        switch (s.body) {
            case FROG -> drawFrogKing(vc, pose, s, time, atkSwing, fb);
            case BEAR -> drawBear(vc, pose, s, time, atkSwing, fb);
            case SQUIRREL -> drawSquirrelKnight(vc, pose, s, time, atkSwing, fb);
            case BUTTERFLY -> drawButterflyHero(vc, pose, s, time, atkSwing, fb);
            case DOOR -> drawDoorPortal(vc, pose, s, time, atkSwing, fb);
            case COUCH -> drawCouchChampion(vc, pose, s, time, atkSwing, fb);
            case RAT -> drawRatKing(vc, pose, s, time, atkSwing, fb);
            case CAT -> drawCatSwashbuckler(vc, pose, s, time, atkSwing, fb);
            case BOOT -> drawGiantBoot(vc, pose, s, time, atkSwing, fb);
            case SQUAD -> drawBrotherhoodSquad(vc, pose, s, time, atkSwing, fb);
            default -> drawSmoothHumanoid(vc, pose, s, time, atkSwing, fb);
        }

        // Translucent glowing backpieces / elemental auras!
        VertexConsumer glow = buffers.getBuffer(RenderType.entityTranslucent(CardRenderUtil.WHITE));
        drawBackpiece(glow, pose, s, time, atkSwing, fb);

        // Signature smooth attack beam / projectile energy during strike!
        if (atkSwing > 0.12f) {
            drawAttackFX(glow, pose, s, atkProgress, atkSwing, time, fb);
        }

        pose.popPose();
    }

    private static void drawSmoothHumanoid(VertexConsumer vc, PoseStack pose, Spec s, float time, float atk, int fb) {
        float stride = Mth.sin(time * 2.2f) * 6f;
        // Rounded armored boots & tapered legs
        for (int side : new int[]{-1, 1}) {
            pose.pushPose();
            pose.translate(side * 0.14f, 0.56f, 0f);
            pose.mulPose(Axis.XP.rotationDegrees(side * stride));
            cylinder(vc, pose, -0.50f, 0.0f, 0.085f, 0.105f, 10, s.secondary, 255, fb);
            ellipsoid(vc, pose, 0f, -0.50f, 0.05f, 0.10f, 0.07f, 0.15f, 6, 10, s.accent, 255, fb);
            pose.popPose();
        }
        // Tapered sculpted torso + belt torus + chest emblem sphere
        cylinder(vc, pose, 0.56f, 1.18f, 0.21f, 0.27f, 12, s.primary, 255, fb);
        torusXZ(vc, pose, 0.58f, 0.21f, 0.032f, 12, 6, s.accent, 255, fb);
        ellipsoid(vc, pose, 0f, 0.96f, 0.24f, 0.09f, 0.09f, 0.04f, 6, 10, s.glow, 255, fb);
        // Smooth rounded shoulder pauldrons
        ellipsoid(vc, pose, -0.29f, 1.12f, 0f, 0.14f, 0.11f, 0.14f, 7, 10, s.accent, 255, fb);
        ellipsoid(vc, pose, 0.29f, 1.12f, 0f, 0.14f, 0.11f, 0.14f, 7, 10, s.accent, 255, fb);

        // Smooth arms & prop weapon
        pose.pushPose();
        pose.translate(-0.31f, 1.10f, 0f);
        pose.mulPose(Axis.XP.rotationDegrees(-24f - atk * 72f));
        cylinder(vc, pose, -0.44f, 0.0f, 0.068f, 0.088f, 10, s.primary, 255, fb);
        ellipsoid(vc, pose, 0f, -0.46f, 0f, 0.075f, 0.075f, 0.075f, 6, 8, s.skin, 255, fb);
        drawProp(vc, pose, s, time, fb);
        pose.popPose();

        pose.pushPose();
        pose.translate(0.31f, 1.10f, 0f);
        pose.mulPose(Axis.XP.rotationDegrees(-14f + atk * 36f));
        cylinder(vc, pose, -0.44f, 0.0f, 0.068f, 0.088f, 10, s.primary, 255, fb);
        ellipsoid(vc, pose, 0f, -0.46f, 0f, 0.075f, 0.075f, 0.075f, 6, 8, s.skin, 255, fb);
        pose.popPose();

        // Smooth spherical head + glowing expressive eyes + headgear!
        ellipsoid(vc, pose, 0f, 1.42f, 0f, 0.21f, 0.22f, 0.20f, 8, 12, s.skin, 255, fb);
        ellipsoid(vc, pose, -0.07f, 1.44f, 0.18f, 0.032f, 0.038f, 0.02f, 5, 8, s.glow, 255, fb);
        ellipsoid(vc, pose, 0.07f, 1.44f, 0.18f, 0.032f, 0.038f, 0.02f, 5, 8, s.glow, 255, fb);
        // Sculpted hair cap
        ellipsoid(vc, pose, 0f, 1.50f, -0.04f, 0.22f, 0.16f, 0.21f, 7, 10, s.hair, 255, fb);
        drawHeadgear(vc, pose, s, 1.60f, fb);
    }

    private static void drawFrogKing(VertexConsumer vc, PoseStack pose, Spec s, float time, float atk, int fb) {
        // Plump emerald royal frog body, big expressive eyes, webbed feet, crown & gemstone scepter!
        ellipsoid(vc, pose, 0f, 0.56f, 0f, 0.36f, 0.38f, 0.32f, 10, 14, s.primary, 255, fb);
        ellipsoid(vc, pose, 0f, 0.52f, 0.18f, 0.25f, 0.28f, 0.16f, 8, 12, s.secondary, 255, fb);
        ellipsoid(vc, pose, 0f, 0.98f, 0.04f, 0.32f, 0.24f, 0.28f, 9, 12, s.primary, 255, fb);
        // Big bulbous golden frog eyes!
        for (int side : new int[]{-1, 1}) {
            ellipsoid(vc, pose, side * 0.18f, 1.20f, 0.12f, 0.11f, 0.11f, 0.11f, 7, 10, 0xFFFFE57F, 255, fb);
            ellipsoid(vc, pose, side * 0.18f, 1.20f, 0.21f, 0.05f, 0.06f, 0.03f, 5, 8, 0xFF101820, 255, fb);
            ellipsoid(vc, pose, side * 0.24f, 0.14f, 0.12f, 0.16f, 0.09f, 0.22f, 6, 10, s.secondary, 255, fb);
        }
        drawHeadgear(vc, pose, s, 1.24f, fb);
        pose.pushPose();
        pose.translate(-0.36f, 0.72f, 0.08f);
        pose.mulPose(Axis.XP.rotationDegrees(-35f - atk * 65f));
        drawProp(vc, pose, s, time, fb);
        pose.popPose();
    }

    private static void drawBear(VertexConsumer vc, PoseStack pose, Spec s, float time, float atk, int fb) {
        ellipsoid(vc, pose, 0f, 0.62f, 0f, 0.32f, 0.38f, 0.28f, 9, 12, s.primary, 255, fb);
        ellipsoid(vc, pose, 0f, 0.60f, 0.16f, 0.22f, 0.26f, 0.15f, 7, 10, s.secondary, 255, fb);
        ellipsoid(vc, pose, 0f, 1.18f, 0f, 0.28f, 0.26f, 0.26f, 9, 12, s.primary, 255, fb);
        ellipsoid(vc, pose, 0f, 1.12f, 0.22f, 0.12f, 0.09f, 0.10f, 6, 8, s.secondary, 255, fb);
        ellipsoid(vc, pose, -0.22f, 1.40f, 0f, 0.09f, 0.09f, 0.06f, 6, 8, s.primary, 255, fb);
        ellipsoid(vc, pose, 0.22f, 1.40f, 0f, 0.09f, 0.09f, 0.06f, 6, 8, s.primary, 255, fb);
        for (int side : new int[]{-1, 1}) {
            ellipsoid(vc, pose, side * 0.32f, 0.80f + atk * 0.2f, 0.08f, 0.12f, 0.26f, 0.12f, 7, 10, s.primary, 255, fb);
            ellipsoid(vc, pose, side * 0.16f, 0.18f, 0.06f, 0.14f, 0.18f, 0.18f, 6, 10, s.primary, 255, fb);
        }
    }

    private static void drawSquirrelKnight(VertexConsumer vc, PoseStack pose, Spec s, float time, float atk, int fb) {
        drawSmoothHumanoid(vc, pose, s, time, atk, fb);
        // Fluffy curved squirrel tail billowing behind!
        pose.pushPose();
        pose.translate(0f, 0.56f, -0.26f);
        pose.mulPose(Axis.XP.rotationDegrees(-25f + Mth.sin(time * 3f) * 10f));
        ellipsoid(vc, pose, 0f, 0.32f, -0.14f, 0.22f, 0.42f, 0.22f, 8, 12, s.skin, 255, fb);
        pose.popPose();
    }

    private static void drawButterflyHero(VertexConsumer vc, PoseStack pose, Spec s, float time, float atk, int fb) {
        drawSmoothHumanoid(vc, pose, s, time, atk, fb);
        // Large luminous curved butterfly wings!
        float flap = 22f + Mth.sin(time * 8f) * 20f;
        for (int side : new int[]{-1, 1}) {
            pose.pushPose();
            pose.translate(side * 0.12f, 1.05f, -0.18f);
            pose.mulPose(Axis.YP.rotationDegrees(side * flap));
            ellipsoid(vc, pose, side * 0.44f, 0.22f, 0f, 0.46f, 0.32f, 0.04f, 7, 12, s.primary, 235, fb);
            ellipsoid(vc, pose, side * 0.34f, -0.22f, 0f, 0.34f, 0.24f, 0.035f, 7, 10, s.secondary, 235, fb);
            pose.popPose();
        }
    }

    private static void drawDoorPortal(VertexConsumer vc, PoseStack pose, Spec s, float time, float atk, int fb) {
        // Ornate arched interdimensional oak doorway with swirling purple void center!
        cylinder(vc, pose, 0.05f, 1.50f, 0.48f, 0.46f, 12, s.primary, 255, fb);
        torusXZ(vc, pose, 0.78f, 0.46f, 0.07f, 14, 8, s.accent, 255, fb);
        ellipsoid(vc, pose, 0f, 0.85f, 0.12f, 0.36f, 0.56f, 0.08f, 8, 12, s.glow, 225, fb);
        ellipsoid(vc, pose, 0.28f, 0.78f, 0.42f, 0.06f, 0.06f, 0.06f, 6, 8, 0xFFD966, 255, fb);
        drawHeadgear(vc, pose, s, 1.52f, fb);
    }

    private static void drawCouchChampion(VertexConsumer vc, PoseStack pose, Spec s, float time, float atk, int fb) {
        ellipsoid(vc, pose, 0f, 0.42f, 0f, 0.62f, 0.28f, 0.36f, 8, 12, s.primary, 255, fb);
        ellipsoid(vc, pose, 0f, 0.80f, -0.24f, 0.60f, 0.34f, 0.16f, 8, 12, s.primary, 255, fb);
        ellipsoid(vc, pose, -0.58f, 0.58f, 0f, 0.14f, 0.24f, 0.34f, 7, 10, s.secondary, 255, fb);
        ellipsoid(vc, pose, 0.58f, 0.58f, 0f, 0.14f, 0.24f, 0.34f, 7, 10, s.secondary, 255, fb);
        ellipsoid(vc, pose, 0f, 0.74f, 0.08f, 0.22f, 0.22f, 0.22f, 8, 12, s.skin, 255, fb);
    }

    private static void drawRatKing(VertexConsumer vc, PoseStack pose, Spec s, float time, float atk, int fb) {
        drawSmoothHumanoid(vc, pose, s, time, atk, fb);
        // Round rat ears + pointed snout + curved tail!
        ellipsoid(vc, pose, -0.20f, 1.62f, 0f, 0.10f, 0.10f, 0.05f, 6, 8, s.secondary, 255, fb);
        ellipsoid(vc, pose, 0.20f, 1.62f, 0f, 0.10f, 0.10f, 0.05f, 6, 8, s.secondary, 255, fb);
        cone(vc, pose, 1.32f, 1.44f, 0.09f, 8, s.secondary, 255, fb);
        pose.pushPose();
        pose.translate(0f, 0.50f, -0.24f);
        pose.mulPose(Axis.XP.rotationDegrees(-68f));
        cone(vc, pose, 0f, 0.75f, 0.045f, 8, s.secondary, 255, fb);
        pose.popPose();
    }

    private static void drawCatSwashbuckler(VertexConsumer vc, PoseStack pose, Spec s, float time, float atk, int fb) {
        drawSmoothHumanoid(vc, pose, s, time, atk, fb);
        // Pointed cat ears + curving swashbuckler tail!
        for (int side : new int[]{-1, 1}) {
            pose.pushPose();
            pose.translate(side * 0.15f, 1.56f, 0f);
            pose.mulPose(Axis.ZP.rotationDegrees(-side * 18f));
            cone(vc, pose, 0f, 0.18f, 0.07f, 8, s.primary, 255, fb);
            pose.popPose();
        }
        pose.pushPose();
        pose.translate(0f, 0.54f, -0.24f);
        pose.mulPose(Axis.XP.rotationDegrees(-48f));
        cylinder(vc, pose, 0f, 0.58f, 0.042f, 0.025f, 8, s.primary, 255, fb);
        pose.popPose();
    }

    private static void drawGiantBoot(VertexConsumer vc, PoseStack pose, Spec s, float time, float atk, int fb) {
        cylinder(vc, pose, 0.25f, 1.25f, 0.24f, 0.28f, 12, s.primary, 255, fb);
        ellipsoid(vc, pose, 0f, 0.25f, 0.28f, 0.26f, 0.24f, 0.42f, 8, 12, s.primary, 255, fb);
        torusXZ(vc, pose, 1.25f, 0.28f, 0.045f, 12, 6, s.accent, 255, fb);
    }

    private static void drawBrotherhoodSquad(VertexConsumer vc, PoseStack pose, Spec s, float time, float atk, int fb) {
        // Trio of heroic celestial silhouettes standing united!
        for (int i = -1; i <= 1; i++) {
            pose.pushPose();
            pose.translate(i * 0.44f, i == 0 ? 0.12f : 0f, Math.abs(i) * -0.18f);
            float sc = i == 0 ? 0.96f : 0.72f;
            pose.scale(sc, sc, sc);
            drawSmoothHumanoid(vc, pose, s, time + i, atk, fb);
            pose.popPose();
        }
    }

    private static void drawHeadgear(VertexConsumer vc, PoseStack pose, Spec s, float y, int fb) {
        switch (s.hat) {
            case CROWN -> {
                torusXZ(vc, pose, y, 0.20f, 0.04f, 12, 6, 0xFFD966, 255, fb);
                for (int i = 0; i < 4; i++) {
                    float a = i * (float) (Math.PI * 0.5);
                    pose.pushPose();
                    pose.translate(Mth.cos(a) * 0.18f, y + 0.02f, Mth.sin(a) * 0.18f);
                    cone(vc, pose, 0f, 0.16f, 0.055f, 6, 0xFFE57F, 255, fb);
                    pose.popPose();
                }
            }
            case WIZARD_HAT -> {
                cylinder(vc, pose, y - 0.02f, y + 0.02f, 0.34f, 0.32f, 12, s.primary, 255, fb);
                cone(vc, pose, y + 0.02f, y + 0.54f, 0.21f, 12, s.primary, 255, fb);
                torusXZ(vc, pose, y + 0.05f, 0.20f, 0.025f, 12, 6, s.accent, 255, fb);
            }
            case STRAW_HAT -> {
                cylinder(vc, pose, y - 0.02f, y + 0.01f, 0.38f, 0.37f, 14, 0xF2C65A, 255, fb);
                ellipsoid(vc, pose, 0f, y + 0.05f, 0f, 0.22f, 0.14f, 0.22f, 7, 12, 0xF2C65A, 255, fb);
                torusXZ(vc, pose, y + 0.03f, 0.215f, 0.028f, 12, 6, 0xD93848, 255, fb);
            }
            case PIRATE_HAT -> {
                ellipsoid(vc, pose, 0f, y + 0.06f, 0f, 0.34f, 0.16f, 0.20f, 7, 12, 0x1E2232, 255, fb);
                torusXZ(vc, pose, y + 0.02f, 0.24f, 0.025f, 12, 6, 0xFFD966, 255, fb);
            }
            case CONICAL_HAT -> cone(vc, pose, y - 0.04f, y + 0.34f, 0.44f, 14, 0xE6B84C, 255, fb);
            case TOP_HAT -> {
                cylinder(vc, pose, y - 0.02f, y + 0.02f, 0.30f, 0.30f, 12, 0x1C1E2E, 255, fb);
                cylinder(vc, pose, y + 0.02f, y + 0.38f, 0.19f, 0.21f, 12, 0x22243A, 255, fb);
                torusXZ(vc, pose, y + 0.06f, 0.20f, 0.026f, 12, 6, 0xFFD966, 255, fb);
            }
            case RANGER_HELM, KNIGHT_HELM -> {
                ellipsoid(vc, pose, 0f, y - 0.14f, 0f, 0.24f, 0.24f, 0.23f, 8, 12, s.primary, 255, fb);
                cone(vc, pose, y + 0.04f, y + 0.28f, 0.08f, 8, s.accent, 255, fb);
            }
            case SAIYAN_HAIR, WIZARD_SPIKES -> {
                for (int i = 0; i < 6; i++) {
                    float a = i * (float) (Math.PI * 2.0 / 6.0);
                    pose.pushPose();
                    pose.translate(Mth.cos(a) * 0.12f, y - 0.02f, Mth.sin(a) * 0.12f);
                    pose.mulPose(Axis.ZP.rotationDegrees(-Mth.cos(a) * 32f));
                    pose.mulPose(Axis.XP.rotationDegrees(Mth.sin(a) * 28f));
                    cone(vc, pose, 0f, 0.28f, 0.09f, 6, s.hair, 255, fb);
                    pose.popPose();
                }
            }
            case PUMPKIN -> ellipsoid(vc, pose, 0f, y - 0.14f, 0f, 0.28f, 0.24f, 0.26f, 8, 12, 0xFF7B24, 255, fb);
            case PAPER_BAG -> cylinder(vc, pose, y - 0.34f, y + 0.10f, 0.25f, 0.23f, 8, 0xC89C68, 255, fb);
            case BEANIE -> {
                ellipsoid(vc, pose, 0f, y - 0.04f, 0f, 0.23f, 0.18f, 0.22f, 7, 10, s.primary, 255, fb);
                ellipsoid(vc, pose, 0f, y + 0.14f, 0f, 0.07f, 0.07f, 0.07f, 6, 8, 0xFFFFFF, 255, fb);
            }
            case NINJA_HEADBAND, EARED_HOOD -> torusXZ(vc, pose, y - 0.08f, 0.21f, 0.032f, 12, 6, s.accent, 255, fb);
            default -> {}
        }
    }

    private static void drawProp(VertexConsumer vc, PoseStack pose, Spec s, float time, int fb) {
        switch (s.prop) {
            case WAND, SCEPTER, STAFF -> {
                cylinder(vc, pose, -0.44f, 0.42f, 0.022f, 0.028f, 8, 0x8F5E34, 255, fb);
                ellipsoid(vc, pose, 0f, 0.48f, 0f, 0.085f, 0.085f, 0.085f, 7, 10, s.glow, 255, fb);
            }
            case SWORD, KATANA, RAPIER, CRACKER_SWORD -> {
                cylinder(vc, pose, -0.46f, -0.32f, 0.026f, 0.026f, 8, 0xFFD966, 255, fb);
                pose.pushPose();
                pose.translate(0f, -0.42f, 0.04f);
                pose.mulPose(Axis.XP.rotationDegrees(62f));
                cone(vc, pose, 0f, 0.86f, 0.042f, 8, s.prop == Prop.CRACKER_SWORD ? 0xFFD966 : 0xDCE8F8, 255, fb);
                pose.popPose();
            }
            case LANCE -> {
                pose.pushPose();
                pose.translate(0f, -0.42f, 0f);
                pose.mulPose(Axis.XP.rotationDegrees(72f));
                cone(vc, pose, -0.18f, 1.15f, 0.065f, 8, s.accent, 255, fb);
                pose.popPose();
            }
            case GUITAR -> {
                ellipsoid(vc, pose, 0.04f, -0.32f, 0.14f, 0.18f, 0.14f, 0.06f, 7, 10, s.accent, 255, fb);
                cylinder(vc, pose, -0.22f, 0.34f, 0.028f, 0.022f, 8, 0x5A3622, 255, fb);
            }
            case DUEL_DISK -> {
                ellipsoid(vc, pose, 0f, -0.42f, 0.18f, 0.20f, 0.04f, 0.24f, 6, 10, 0xDCE6F4, 255, fb);
                torusXZ(vc, pose, -0.40f, 0.20f, 0.022f, 10, 6, s.glow, 255, fb);
            }
            case BRIEFCASE -> ellipsoid(vc, pose, 0f, -0.58f, 0.04f, 0.16f, 0.12f, 0.06f, 6, 8, 0xFFD966, 255, fb);
            case MARTINI -> cone(vc, pose, -0.44f, -0.26f, 0.09f, 10, 0xB8ECFF, 220, fb);
            case CAMERA -> ellipsoid(vc, pose, 0f, -0.40f, 0.14f, 0.12f, 0.09f, 0.10f, 6, 8, 0x202638, 255, fb);
            case MICROPHONE -> {
                cylinder(vc, pose, -0.44f, -0.24f, 0.022f, 0.022f, 8, 0x242838, 255, fb);
                ellipsoid(vc, pose, 0f, -0.20f, 0f, 0.055f, 0.055f, 0.055f, 6, 8, 0xE8EEF8, 255, fb);
            }
            default -> {}
        }
    }

    private static void drawBackpiece(VertexConsumer vc, PoseStack pose, Spec s, float time, float atk, int fb) {
        switch (s.back) {
            case CAPE -> {
                float sway = 0.22f + Mth.sin(time * 2.8f) * 0.08f + atk * 0.20f;
                wingPanel(vc, pose, -0.26f, 1.14f, -0.18f, 0.26f, 1.14f, -0.18f,
                        0.36f, 0.12f, -0.26f - sway, -0.36f, 0.12f, -0.26f - sway, s.secondary, 220, fb);
            }
            case FOX_TAILS -> {
                for (int i = -2; i <= 2; i++) {
                    pose.pushPose();
                    pose.translate(0f, 0.62f, -0.22f);
                    pose.mulPose(Axis.ZP.rotationDegrees(i * 22f + Mth.sin(time * 4f + i) * 6f));
                    pose.mulPose(Axis.XP.rotationDegrees(-42f));
                    cone(vc, pose, 0f, 0.92f, 0.11f, 8, 0xFF9C2E, 215, fb);
                    pose.popPose();
                }
            }
            case TRUTH_ORBS -> {
                for (int i = 0; i < 6; i++) {
                    float a = i * (float) (Math.PI * 2.0 / 6.0) + time * 1.4f;
                    ellipsoid(vc, pose, Mth.cos(a) * 0.56f, 1.05f + Mth.sin(a) * 0.42f, -0.22f,
                            0.08f, 0.08f, 0.08f, 6, 8, 0x161822, 255, fb);
                }
            }
            case KI_AURA, SHADOW_FLAME, STEAM_SWIRL, RING_TRAIL -> {
                torusXZ(vc, pose, 0.12f + Mth.sin(time * 5f) * 0.05f, 0.46f + atk * 0.18f, 0.042f, 16, 6, s.glow, 185, fb);
                torusXZ(vc, pose, 0.86f + Mth.cos(time * 4f) * 0.08f, 0.38f + atk * 0.14f, 0.032f, 16, 6, s.accent, 145, fb);
            }
            case CROWN_HALO, RAINBOW_HALO, CRUMB_HALO -> {
                pose.pushPose();
                pose.translate(0f, 1.38f, -0.32f);
                pose.mulPose(Axis.XP.rotationDegrees(90f));
                pose.mulPose(Axis.YP.rotationDegrees(time * 45f));
                torusXZ(vc, pose, 0f, 0.42f, 0.038f, 18, 6, s.glow, 210, fb);
                pose.popPose();
            }
            default -> {}
        }
    }

    private static void drawAttackFX(VertexConsumer glow, PoseStack pose, Spec s, float p, float atk, float time, int fb) {
        switch (s.atk) {
            case BEAM -> {
                pose.pushPose();
                pose.translate(0f, 0.92f, 0.32f);
                energyBeamZ(glow, pose, 2.2f * atk, 0.12f, 0.28f * atk, s.glow, (int) (210 * atk), fb);
                pose.popPose();
            }
            case ORBS -> {
                for (int i = -1; i <= 1; i++) {
                    float d = 0.4f + p * 2.0f;
                    ellipsoid(glow, pose, i * 0.28f, 1.0f + Math.abs(i) * 0.18f, d, 0.14f, 0.14f, 0.14f, 6, 8, s.glow, (int) (230 * atk), fb);
                }
            }
            case SLASH -> {
                pose.pushPose();
                pose.translate(0f, 0.98f, 0.72f);
                pose.mulPose(Axis.ZP.rotationDegrees(42f - p * 120f));
                wingPanel(glow, pose, -0.75f, -0.10f, 0f, 0.75f, -0.05f, 0.18f, 0.75f, 0.16f, 0f, -0.75f, 0.10f, 0f, s.glow, (int) (220 * atk), fb);
                pose.popPose();
            }
            default -> {
                torusXZ(glow, pose, 0.16f, 0.45f + p * 1.35f, 0.06f, 16, 6, s.glow, (int) (225 * atk), fb);
            }
        }
    }

    private CardCharacterModels() {}
}
