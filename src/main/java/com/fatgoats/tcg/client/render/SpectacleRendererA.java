package com.fatgoats.tcg.client.render;

import com.fatgoats.tcg.block.SpectacleBlockEntity;
import com.fatgoats.tcg.data.CardDefinition;
import com.fatgoats.tcg.data.CardHelper;
import com.fatgoats.tcg.data.ModCards;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

import static com.fatgoats.tcg.client.render.ArcadeRenderHelpers.*;

/** Animated 3D renderers for Spectacle blocks #1 Summon Altar, #2 Tournament Board, #4 Deck Portal, #6 Bounty Board, #7 Prestige Shrine. */
public final class SpectacleRendererA {

    public static void renderSummonAltar(Font font, SpectacleBlockEntity be, PoseStack pose, MultiBufferSource buffers,
                                         int light, int overlay, float time, boolean aimed) {
        int fb = CardRenderUtil.FULL_BRIGHT;
        boolean ritual = be.getAnimKind() == SpectacleBlockEntity.ANIM_SUMMON && be.getClientAnimElapsedMs() < 4200L;
        float t = ritual ? be.getClientAnimElapsedMs() / 1000f : 0f;
        ListTag sacs = be.getStateTag().getList("Sacs", Tag.TAG_COMPOUND);

        // Stepped obsidian-gold summoning plinth
        boxObs(buffers, pose, -0.48f, 0f, -0.48f, 0.48f, 0.22f, 0.48f, light, overlay);
        boxBrass(buffers, pose, -0.42f, 0.22f, -0.42f, 0.42f, 0.30f, 0.42f, 255, 224, 130, light, overlay);
        boxSolid(buffers, pose, -0.30f, 0.30f, -0.30f, 0.30f, 0.88f, 0.30f, 28, 18, 48, light, overlay);
        boxBrass(buffers, pose, -0.38f, 0.88f, -0.38f, 0.38f, 0.96f, 0.38f, 255, 224, 140, fb, overlay);

        // 3 Orbiting sacrifice rune pillars
        for (int i = 0; i < 3; i++) {
            float ang = i * (float) (Math.PI * 2.0 / 3.0) + time * (ritual ? 4.5f : 0.7f);
            float rad = ritual ? Mth.lerp(Math.min(1f, t / 1.8f), 0.72f, 0.08f) : 0.70f;
            float rx = Mth.cos(ang) * rad, rz = Mth.sin(ang) * rad;
            float ry = 1.05f + 0.08f * Mth.sin(time * 2.4f + i * 2f) + (ritual ? t * 0.25f : 0f);
            boxSolid(buffers, pose, rx - 0.06f, 0.25f, rz - 0.06f, rx + 0.06f, ry - 0.15f, rz + 0.06f, 180, 108, 255, fb, overlay);
            if (i < sacs.size()) {
                ItemStack s = ItemStack.of(sacs.getCompound(i));
                CardDefinition def = CardHelper.getDef(s);
                if (def != null) {
                    pose.pushPose();
                    pose.translate(rx, ry + 0.12f, rz);
                    pose.mulPose(Axis.YP.rotationDegrees(time * 75f + i * 120f));
                    pose.scale(0.28f, 0.28f, 0.28f);
                    CardRenderUtil.renderCard3D(pose, buffers, def, false, CardHelper.isFoil(s), CardHelper.getGrade(s), fb, overlay, time, CardHelper.getFinish(s));
                    pose.popPose();
                }
            }
        }

        // Rotating golden magic circle on floor
        drawShockwave(buffers, pose, 0f, 0.34f, 0f, ritual ? 0.85f + 0.25f * Mth.sin(t * 6f) : 0.68f,
                ritual ? be.getAccentRgb() : 0xFFD966, ritual ? 240 : 140, true);

        if (ritual) {
            // Sky summoning pillar + erupting Mythic/Secret card!
            boxGlass(buffers, pose, -0.22f, 0.96f, -0.22f, 0.22f, 4.8f, 0.22f,
                    (be.getAccentRgb() >> 16) & 255, (be.getAccentRgb() >> 8) & 255, be.getAccentRgb() & 255, 85, fb);
            CardDefinition def = ModCards.get(be.getCardId());
            if (def != null && t > 1.2f) {
                float rp = (t - 1.2f) / 3.0f;
                pose.pushPose();
                pose.translate(0f, 1.55f + 0.25f * Mth.sin(rp * 4f), 0f);
                pose.mulPose(Axis.YP.rotationDegrees(rp * 540f));
                float sc = 0.25f + Math.min(1f, rp * 3f) * 0.48f;
                pose.scale(sc, sc, sc);
                CardRenderUtil.renderCard3D(pose, buffers, def, false, be.isFoil(), 0, fb, overlay, time);
                pose.popPose();
                drawShards(buffers, pose, 0f, 1.6f, 0f, Math.min(1f, rp * 1.4f), 22, be.getAccentRgb(), 0xFFFFE57F, overlay);
                drawPlaque(font, pose, buffers, "✦ " + be.getLabel() + " ✦", 0f, 2.38f, 0f, 0.0085f, 0xFF000000 | be.getAccentRgb(), 0xEE120A1F);
            }
        } else {
            drawPlaque(font, pose, buffers, "SUMMON ALTAR · " + sacs.size() + "/3", 0f, 1.50f, 0f, 0.0062f, 0xFFFFD966, 0xEE120A1F);
            if (aimed) drawPlaque(font, pose, buffers, "HOLD CARD · OFFER SACRIFICE", 0f, 1.68f, 0f, 0.0052f, 0xFFF08CE8, 0xEE120A1F);
        }
    }

    public static void renderTournamentBoard(Font font, SpectacleBlockEntity be, PoseStack pose, MultiBufferSource buffers,
                                             int light, int overlay, float time, boolean aimed) {
        int fb = CardRenderUtil.FULL_BRIGHT;
        CompoundTag st = be.getStateTag();
        boolean celebrate = be.getAnimKind() == SpectacleBlockEntity.ANIM_TOURNAMENT && be.getClientAnimElapsedMs() < 5200L;
        float t = celebrate ? be.getClientAnimElapsedMs() / 1000f : 0f;

        boxObs(buffers, pose, -0.44f, 0f, -0.18f, 0.44f, 0.14f, 0.18f, light, overlay);
        boxBrass(buffers, pose, -0.40f, 0.14f, -0.12f, -0.32f, 1.96f, 0.08f, 245, 206, 122, light, overlay);
        boxBrass(buffers, pose, 0.32f, 0.14f, -0.12f, 0.40f, 1.96f, 0.08f, 245, 206, 122, light, overlay);
        boxObs(buffers, pose, -0.82f, 0.68f, -0.06f, 0.82f, 1.88f, 0.08f, light, overlay);
        boxBrass(buffers, pose, -0.85f, 1.86f, -0.08f, 0.85f, 1.92f, 0.10f, 255, 224, 140, fb, overlay);
        boxBrass(buffers, pose, -0.85f, 0.64f, -0.08f, 0.85f, 0.70f, 0.10f, 255, 224, 140, fb, overlay);

        // Spinning 3D Championship Cup above the bracket board!
        pose.pushPose();
        pose.translate(0f, 2.22f + 0.06f * Mth.sin(time * 2.5f), 0.02f);
        pose.mulPose(Axis.YP.rotationDegrees(time * (celebrate ? 180f : 38f)));
        boxBrass(buffers, pose, -0.09f, -0.16f, -0.09f, 0.09f, -0.10f, 0.09f, 255, 224, 120, fb, overlay);
        boxBrass(buffers, pose, -0.04f, -0.10f, -0.04f, 0.04f, 0.02f, 0.04f, 245, 204, 110, fb, overlay);
        boxBrass(buffers, pose, -0.16f, 0.02f, -0.12f, 0.16f, 0.24f, 0.12f, 255, 234, 130, fb, overlay);
        pose.popPose();

        // Bracket connector bars & live names!
        String champ = st.getString("TournChamp");
        ListTag roster = st.getList("TournPlayers", Tag.TAG_STRING);
        boxBrass(buffers, pose, -0.60f, 1.24f, 0.09f, 0.60f, 1.27f, 0.11f, 255, 224, 130, fb, overlay);
        boxBrass(buffers, pose, -0.015f, 1.04f, 0.09f, 0.015f, 1.48f, 0.11f, 255, 224, 130, fb, overlay);
        drawPlaque(font, pose, buffers, "TOURNAMENT BRACKET", 0f, 1.76f, 0.11f, 0.0068f, 0xFFFFD966, 0xEE0B1021);
        if (!champ.isEmpty()) {
            drawPlaque(font, pose, buffers, "FINAL: " + st.getString("TournSemi1") + " vs " + st.getString("TournSemi2"),
                    0f, 1.42f, 0.115f, 0.0052f, 0xFF62D6F5, 0xEE0B1021);
            drawPlaque(font, pose, buffers, "♛ " + champ, 0f, 1.02f, 0.125f, 0.0076f, 0xFFFFD966, 0xEE181020);
        } else {
            drawPlaque(font, pose, buffers, "SEATS: " + roster.size() + "/4", 0f, 1.54f, 0.115f, 0.0056f, 0xFF63F3E1, 0xEE0B1021);
            for (int i = 0; i < 4; i++) {
                String slotName = (i < roster.size()) ? roster.getString(i) : "OPEN / NPC";
                float sx = (i < 2) ? -0.44f : 0.44f;
                float sy = (i % 2 == 0) ? 1.32f : 1.06f;
                drawPlaque(font, pose, buffers, slotName, sx, sy, 0.118f, 0.0044f,
                        (i < roster.size()) ? 0xFF7CE08A : 0xFFB2C6DD, 0xEE0B1021);
            }
        }
        if (celebrate) {
            float rp = t / 5.2f;
            drawShockwave(buffers, pose, 0f, 2.22f, 0.10f, 0.24f + (rp % 0.5f) * 1.4f, 0xFFD966, 220, false);
            drawShards(buffers, pose, 0f, 2.15f, 0.15f, Math.min(1f, rp * 1.8f), 20, 0xFFD966, 0xFF63F3E1, overlay);
        } else if (aimed) {
            drawPlaque(font, pose, buffers, "RMB: JOIN · SHIFT: START BRACKET", 0f, 0.50f, 0.18f, 0.0050f, 0xFFFFD966, 0xEE0B1021);
        }
    }

    public static void renderDeckPortal(Font font, SpectacleBlockEntity be, PoseStack pose, MultiBufferSource buffers,
                                        int light, int overlay, float time, boolean aimed) {
        int fb = CardRenderUtil.FULL_BRIGHT;
        boolean scan = be.getAnimKind() == SpectacleBlockEntity.ANIM_SCAN && be.getClientAnimElapsedMs() < 3600L;
        float t = scan ? be.getClientAnimElapsedMs() / 1000f : 0f;
        int col = scan ? be.getAccentRgb() : 0x63F3E1;
        int r = (col >> 16) & 255, g = (col >> 8) & 255, b = col & 255;

        // Open walk-through sci-fi scanner archway!
        boxObs(buffers, pose, -0.56f, 0f, -0.18f, -0.40f, 2.30f, 0.18f, light, overlay);
        boxObs(buffers, pose, 0.40f, 0f, -0.18f, 0.56f, 2.30f, 0.18f, light, overlay);
        boxObs(buffers, pose, -0.58f, 2.18f, -0.22f, 0.58f, 2.42f, 0.22f, light, overlay);
        boxSolid(buffers, pose, -0.42f, 0.08f, -0.06f, -0.37f, 2.18f, 0.06f, r, g, b, fb, overlay);
        boxSolid(buffers, pose, 0.37f, 0.08f, -0.06f, 0.42f, 2.18f, 0.06f, r, g, b, fb, overlay);
        boxBrass(buffers, pose, -0.60f, 2.40f, -0.24f, 0.60f, 2.45f, 0.24f, 255, 224, 140, fb, overlay);

        // Sweeping cyan/element laser curtain head-to-toe during scan!
        float scanY = scan ? (2.10f - (t % 1.2f) * 1.65f) : (1.15f + 0.80f * Mth.sin(time * 2.2f));
        boxGlass(buffers, pose, -0.37f, Math.max(0.06f, scanY), -0.02f, 0.37f, Math.max(0.14f, scanY + 0.08f), 0.02f, r, g, b, scan ? 190 : 85, fb);

        drawPlaque(font, pose, buffers, scan ? be.getLabel().toUpperCase() : "CARD SCANNER", 0f, 2.30f, 0.25f, 0.0068f, 0xFF000000 | col, 0xEE08101E);
        if (scan) {
            drawPlaque(font, pose, buffers, be.getSubLabel(), 0f, 2.58f, 0.25f, 0.0056f, 0xFFFFFFFF, 0xEE08101E);
            CardDefinition def = ModCards.get(be.getCardId());
            if (def != null) {
                pose.pushPose();
                pose.translate(0f, 2.95f, 0.12f);
                pose.mulPose(Axis.YP.rotationDegrees(time * 90f));
                pose.scale(0.32f, 0.32f, 0.32f);
                CardRenderUtil.renderCard3D(pose, buffers, def, false, true, 0, fb, overlay, time);
                pose.popPose();
            }
        }
    }

    public static void renderBountyBoard(Font font, SpectacleBlockEntity be, PoseStack pose, MultiBufferSource buffers,
                                         int light, int overlay, float time, boolean aimed) {
        int fb = CardRenderUtil.FULL_BRIGHT;
        boolean claimed = be.getAnimKind() == SpectacleBlockEntity.ANIM_BOUNTY_CLAIM && be.getClientAnimElapsedMs() < 2600L;
        float t = claimed ? be.getClientAnimElapsedMs() / 1000f : 0f;

        boxWalnut(buffers, pose, -0.44f, 0f, -0.14f, -0.36f, 1.92f, 0.08f, light, overlay);
        boxWalnut(buffers, pose, 0.36f, 0f, -0.14f, 0.44f, 1.92f, 0.08f, light, overlay);
        boxWalnut(buffers, pose, -0.78f, 0.72f, -0.10f, 0.78f, 1.88f, 0.04f, light, overlay);
        boxSolid(buffers, pose, -0.70f, 0.80f, 0.03f, 0.70f, 1.80f, 0.06f, 148, 108, 66, light, overlay);
        // 3 Tilted wanted posters pinned on corkboard!
        float[] px = {-0.44f, 0f, 0.44f};
        float[] rot = {-6f, 2f, 5f};
        int activeIdx = be.getStateTag().getInt("BountyIdx") % 3;
        for (int i = 0; i < 3; i++) {
            pose.pushPose();
            pose.translate(px[i], 1.28f, 0.08f);
            pose.mulPose(Axis.ZP.rotationDegrees(rot[i]));
            boxSolid(buffers, pose, -0.17f, -0.24f, 0f, 0.17f, 0.24f, 0.02f, i == activeIdx ? 255 : 226, i == activeIdx ? 240 : 210, 178, light, overlay);
            boxSolid(buffers, pose, -0.025f, 0.18f, 0.015f, 0.025f, 0.23f, 0.045f, 215, 52, 66, fb, overlay);
            pose.popPose();
        }
        String[] descs = {"1 DIAMOND", "3 EMERALDS", "FOIL (KEPT)"};
        drawPlaque(font, pose, buffers, "WANTED BOUNTY", 0f, 1.98f, 0.12f, 0.0072f, 0xFFFFD966, 0xEE180D0A);
        drawPlaque(font, pose, buffers, descs[activeIdx], px[activeIdx], 1.24f, 0.14f, 0.0044f, 0xFF1A1008, 0xFFEED8A8);
        if (claimed) {
            // Slamming 3D red rubber stamp block!
            float stampZ = t < 0.35f ? Mth.lerp(t / 0.35f, 0.56f, 0.16f) : Mth.lerp(Math.min(1f, (t - 0.35f) / 0.5f), 0.16f, 0.38f);
            if (t < 0.9f) {
                boxSolid(buffers, pose, -0.18f, 1.16f, stampZ, 0.18f, 1.36f, stampZ + 0.08f, 218, 42, 58, fb, overlay);
                boxWalnut(buffers, pose, -0.06f, 1.20f, stampZ + 0.08f, 0.06f, 1.32f, stampZ + 0.28f, fb, overlay);
            }
            drawShards(buffers, pose, 0f, 1.32f, 0.24f, Math.min(1f, t / 1.8f), 16, 0xFFD966, 0xFFFF6B6B, overlay);
            drawPlaque(font, pose, buffers, "CLAIMED! " + be.getLabel(), 0f, 1.56f, 0.28f, 0.0085f, 0xFFFF6B6B, 0xEE180A0A);
        } else if (aimed) {
            drawPlaque(font, pose, buffers, "RMB WITH ITEM TO CLAIM", 0f, 0.60f, 0.16f, 0.0052f, 0xFFFFD966, 0xEE180D0A);
        }
    }

    public static void renderPrestigeShrine(Font font, SpectacleBlockEntity be, PoseStack pose, MultiBufferSource buffers,
                                            int light, int overlay, float time, boolean aimed) {
        int fb = CardRenderUtil.FULL_BRIGHT;
        boolean asc = be.getAnimKind() == SpectacleBlockEntity.ANIM_PRESTIGE && be.getClientAnimElapsedMs() < 4000L;
        float t = asc ? be.getClientAnimElapsedMs() / 1000f : 0f;

        boxObs(buffers, pose, -0.44f, 0f, -0.44f, 0.44f, 0.26f, 0.44f, light, overlay);
        boxSolid(buffers, pose, -0.26f, 0.26f, -0.26f, 0.26f, 0.92f, 0.26f, 78, 32, 118, fb, overlay);
        boxBrass(buffers, pose, -0.34f, 0.92f, -0.34f, 0.34f, 1.00f, 0.34f, 255, 224, 140, fb, overlay);

        // Orbiting rainbow diamond halo rings!
        for (int i = 0; i < 2; i++) {
            pose.pushPose();
            pose.translate(0f, 1.48f, 0f);
            pose.mulPose(Axis.XP.rotationDegrees(i == 0 ? 28f : -28f));
            pose.mulPose(Axis.YP.rotationDegrees(time * (asc ? 320f : 55f) + i * 90f));
            drawShockwave(buffers, pose, 0f, 0f, 0f, 0.48f, i == 0 ? 0xF08CE8 : 0x63F3E1, asc ? 240 : 150, true);
            pose.popPose();
        }
        if (asc) {
            CardDefinition def = ModCards.get(be.getCardId());
            if (def != null) {
                pose.pushPose();
                pose.translate(0f, 1.56f + 0.14f * Mth.sin(t * 5f), 0f);
                pose.mulPose(Axis.YP.rotationDegrees(t * 420f));
                pose.scale(0.46f, 0.46f, 0.46f);
                CardRenderUtil.renderCard3D(pose, buffers, def, false, true, be.getGrade(), fb, overlay, time);
                pose.popPose();
            }
            drawShards(buffers, pose, 0f, 1.56f, 0f, Math.min(1f, t / 2.2f), 22, 0xF08CE8, 0xFFFFE57F, overlay);
            drawPlaque(font, pose, buffers, "✦ " + be.getLabel() + " ✦", 0f, 2.34f, 0f, 0.0086f, 0xFFF08CE8, 0xEE140C24);
        } else {
            drawPlaque(font, pose, buffers, "PRESTIGE SHRINE", 0f, 1.18f, 0.36f, 0.0062f, 0xFFF08CE8, 0xEE140C24);
            if (aimed) drawPlaque(font, pose, buffers, "3x SAME CARD -> PRISMATIC ★", 0f, 2.08f, 0f, 0.0056f, 0xFFFFD966, 0xEE140C24);
        }
    }

    private SpectacleRendererA() {}
}
