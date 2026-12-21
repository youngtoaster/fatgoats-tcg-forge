package com.fatgoats.tcg.client.render;

import com.fatgoats.tcg.block.ArcadeObjectBlockEntity;
import com.fatgoats.tcg.data.CardDefinition;
import com.fatgoats.tcg.data.CardHelper;
import com.fatgoats.tcg.data.ModCards;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

import static com.fatgoats.tcg.client.render.ArcadeRenderHelpers.*;

/** Full animated 3D models for Arcade objects #1–#5: Claw Machine, Prize Wheel, Trade Table, Card Vault, Foil Chamber. */
public final class ArcadeShowcaseRenderers {

    // ── #1 CLAW MACHINE ──
    public static void renderClawMachine(Font font, ArcadeObjectBlockEntity be, PoseStack pose, MultiBufferSource buffers,
                                         int light, int overlay, float time, boolean aimed) {
        int fb = CardRenderUtil.FULL_BRIGHT;
        VertexConsumer solid = buffers.getBuffer(RenderType.entitySolid(CardRenderUtil.WHITE));
        VertexConsumer brass = buffers.getBuffer(RenderType.entitySolid(CardRenderUtil.BRASS));
        VertexConsumer obs = buffers.getBuffer(RenderType.entitySolid(CardRenderUtil.OBSIDIAN_GOLD));
        CompoundTag st = be.getStateTag();

        int anim = be.getAnimKind();
        long elapsed = be.getClientAnimElapsedMs();
        boolean nudging = (anim == ArcadeObjectBlockEntity.ANIM_CLAW_NUDGE && elapsed < 500L);
        boolean dropping = (anim == ArcadeObjectBlockEntity.ANIM_CLAW_DROP && elapsed < 3600L);
        float t = dropping ? (elapsed / 1000f) : 0f;

        // Stepped base & neon-pink/indigo cabinet shell
        CardRenderUtil.renderBox(obs, pose, -0.46f, 0f, -0.45f, 0.46f, 0.08f, 0.45f, 255, 255, 255, 255, light, overlay);
        CardRenderUtil.renderBox(solid, pose, -0.44f, 0.08f, -0.43f, 0.44f, 0.72f, 0.43f, 118, 28, 86, 255, light, overlay);
        CardRenderUtil.renderBox(brass, pose, -0.45f, 0.70f, -0.44f, 0.45f, 0.76f, 0.46f, 255, 224, 140, 255, light, overlay);
        // Corner glass pillars
        for (float sx : new float[]{-0.43f, 0.37f}) {
            for (float sz : new float[]{-0.42f, 0.36f}) {
                CardRenderUtil.renderBox(solid, pose, sx, 0.76f, sz, sx + 0.06f, 1.72f, sz + 0.06f, 240, 96, 178, 255, fb, overlay);
            }
        }
        // Top lighted canopy marquee
        CardRenderUtil.renderBox(solid, pose, -0.46f, 1.72f, -0.45f, 0.46f, 1.96f, 0.45f, 24, 16, 42, 255, fb, overlay);
        CardRenderUtil.renderBox(brass, pose, -0.47f, 1.94f, -0.46f, 0.47f, 1.98f, 0.46f, 255, 224, 140, 255, fb, overlay);
        drawPlaque(font, pose, buffers, "CLAW · 45◆", 0f, 1.84f, 0.465f, 0.0085f, 0xFFF08CE8, 0xFF140D22);

        // Chute opening front-left lower
        CardRenderUtil.renderBox(solid, pose, -0.35f, 0.16f, 0.41f, -0.05f, 0.46f, 0.45f, 8, 8, 16, 255, light, overlay);
        CardRenderUtil.renderBox(brass, pose, -0.37f, 0.14f, 0.40f, -0.03f, 0.18f, 0.48f, 245, 206, 122, 255, light, overlay);

        // Front control ledge: 3D Joystick (tilts when nudged!) + glowing DROP button!
        float joyTiltX = nudging ? 24f * Mth.sin((elapsed / 500f) * (float) Math.PI) : 0f;
        pose.pushPose();
        pose.translate(-0.20f, 0.76f, 0.43f);
        pose.mulPose(Axis.ZP.rotationDegrees(joyTiltX));
        CardRenderUtil.renderBox(solid, pose, -0.02f, 0f, -0.02f, 0.02f, 0.12f, 0.02f, 200, 210, 228, 255, light, overlay);
        CardRenderUtil.renderBox(solid, pose, -0.045f, 0.10f, -0.045f, 0.045f, 0.18f, 0.045f, 255, 86, 148, 255, fb, overlay);
        pose.popPose();

        // Big glowing DROP button
        float btnSink = (dropping && t < 0.35f) ? -0.025f : 0f;
        CardRenderUtil.renderBox(brass, pose, 0.14f, 0.74f, 0.39f, 0.32f, 0.78f, 0.49f, 245, 206, 122, 255, light, overlay);
        CardRenderUtil.renderBox(solid, pose, 0.16f, 0.77f + btnSink, 0.405f, 0.30f, 0.82f + btnSink, 0.475f,
                dropping ? 255 : 98, dropping ? 225 : 242, dropping ? 95 : 196, 255, fb, overlay);

        // 6 Floating Prize Packs & Slabs inside the pit!
        for (int i = 0; i < 6; i++) {
            float px = -0.26f + (i % 3) * 0.26f;
            float pz = -0.18f + (i / 3) * 0.32f;
            float py = 0.88f + 0.015f * Mth.sin(time * 2.2f + i);
            var tex = (i == 1) ? GOD_TEX : (i == 4 ? CHAOS_TEX : BOOSTER_TEX);
            drawMiniPack(buffers, pose, tex, px, py, pz, 0.17f, 0.24f, i * 18f, fb, overlay);
        }

        // Animated 3D Gantry & Descending 3-Prong Claw!
        float gx = -0.24f + st.getInt("ClawX") * 0.24f;
        float gz = -0.18f + st.getInt("ClawZ") * 0.18f;
        float clawY = 1.48f;
        float prongOpen = 28f;
        boolean carried = false;
        if (dropping) {
            if (t < 0.85f) {
                float p = t / 0.85f;
                clawY = Mth.lerp(p, 1.48f, 0.94f);
                prongOpen = Mth.lerp(p, 38f, 22f);
            } else if (t < 1.25f) {
                clawY = 0.94f;
                prongOpen = 10f; // clamps prize!
                carried = true;
            } else if (t < 2.15f) {
                float p = (t - 1.25f) / 0.90f;
                clawY = Mth.lerp(p, 0.94f, 1.46f);
                prongOpen = 12f;
                carried = be.isOutcomeSuccess() || p < 0.65f; // slips midair on fail!
            } else {
                float p = Math.min(1f, (t - 2.15f) / 0.75f);
                gx = Mth.lerp(p, gx, -0.22f);
                gz = Mth.lerp(p, gz, 0.22f);
                clawY = 1.46f;
                prongOpen = p > 0.75f ? 36f : 12f;
                carried = be.isOutcomeSuccess() && p < 0.75f;
            }
        }
        // Overhead rails & moving carriage
        CardRenderUtil.renderBox(solid, pose, -0.37f, 1.66f, gz - 0.025f, 0.37f, 1.70f, gz + 0.025f, 160, 178, 204, 255, fb, overlay);
        CardRenderUtil.renderBox(brass, pose, gx - 0.055f, 1.61f, gz - 0.055f, gx + 0.055f, 1.71f, gz + 0.055f, 255, 220, 128, 255, fb, overlay);
        // Retracting cable
        CardRenderUtil.renderBox(solid, pose, gx - 0.01f, clawY + 0.06f, gz - 0.01f, gx + 0.01f, 1.63f, gz + 0.01f, 210, 220, 235, 255, fb, overlay);
        // 3-Prong Brass Claw
        pose.pushPose();
        pose.translate(gx, clawY, gz);
        CardRenderUtil.renderBox(brass, pose, -0.05f, 0.0f, -0.05f, 0.05f, 0.06f, 0.05f, 255, 224, 140, 255, fb, overlay);
        for (int i = 0; i < 3; i++) {
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(i * 120f));
            pose.mulPose(Axis.ZP.rotationDegrees(prongOpen));
            CardRenderUtil.renderBox(solid, pose, -0.012f, -0.15f, -0.012f, 0.012f, 0.01f, 0.012f, 228, 236, 248, 255, fb, overlay);
            pose.popPose();
        }
        if (carried) {
            drawMiniPack(buffers, pose, be.isOutcomeSuccess() ? GOD_TEX : BOOSTER_TEX, 0f, -0.18f, 0f, 0.16f, 0.22f, time * 120f, fb, overlay);
        }
        pose.popPose();

        // Translucent cabinet glass
        VertexConsumer glass = buffers.getBuffer(RenderType.entityTranslucent(CardRenderUtil.GLASS));
        CardRenderUtil.renderBox(glass, pose, -0.37f, 0.76f, -0.36f, 0.37f, 1.72f, 0.36f, 225, 235, 255, 56, fb, OverlayTexture.NO_OVERLAY);

        if (dropping && t >= 2.6f) {
            float rp = (t - 2.6f) / 1.0f;
            int col = be.getPrizeColor();
            drawShockwave(buffers, pose, 0f, 1.1f, 0.78f, 0.14f + rp * 0.65f, col, (int) (220 * (1f - rp)), false);
            if (be.isOutcomeSuccess()) drawShards(solid, pose, 0f, 1.1f, 0.78f, rp, 14, col, 0xFFFFFFFF, overlay);
            drawPlaque(font, pose, buffers, (be.isOutcomeSuccess() ? "✦ " : "") + be.getPrizeLabel(), 0f, 1.48f, 0.80f, 0.0080f, 0xFF000000 | col, 0xEE100A1F);
        } else if (aimed) {
            drawGlowFrame(buffers, pose, -0.44f, 0.72f, 0.44f, 0.90f, 0.47f, 0xFFF08CE8, time);
            drawPlaque(font, pose, buffers, "L: NUDGE · R: DROP (45◆)", 0f, 2.14f, 0.46f, 0.0062f, 0xFFF08CE8, 0xEE120C22);
        }
    }

    // ── #2 WHEEL OF GOATS ──
    public static void renderPrizeWheel(Font font, ArcadeObjectBlockEntity be, PoseStack pose, MultiBufferSource buffers,
                                        int light, int overlay, float time, boolean aimed) {
        int fb = CardRenderUtil.FULL_BRIGHT;
        VertexConsumer solid = buffers.getBuffer(RenderType.entitySolid(CardRenderUtil.WHITE));
        VertexConsumer brass = buffers.getBuffer(RenderType.entitySolid(CardRenderUtil.BRASS));
        VertexConsumer obs = buffers.getBuffer(RenderType.entitySolid(CardRenderUtil.OBSIDIAN_GOLD));

        int anim = be.getAnimKind();
        long elapsed = be.getClientAnimElapsedMs();
        boolean spinning = (anim == ArcadeObjectBlockEntity.ANIM_WHEEL_SPIN && elapsed < 4400L);
        float t = spinning ? (elapsed / 1000f) : 0f;
        int targetWedge = be.getStateTag().getInt("WheelWedge");
        float restAngle = -(targetWedge * 45f);
        float wheelDeg = restAngle;
        float flapDeg = 0f;
        if (spinning && t < 3.1f) {
            float p = t / 3.1f;
            float eased = 1f - (float) Math.pow(1f - p, 3.4);
            wheelDeg = eased * (1440f + restAngle);
            flapDeg = -28f * Mth.abs(Mth.sin(wheelDeg * (float) (Math.PI / 45.0)));
        }

        // Tall golden pedestal stand & marquee base
        CardRenderUtil.renderBox(obs, pose, -0.44f, 0f, -0.34f, 0.44f, 0.14f, 0.34f, 255, 255, 255, 255, light, overlay);
        CardRenderUtil.renderBox(brass, pose, -0.14f, 0.14f, -0.18f, 0.14f, 1.18f, 0.02f, 245, 204, 118, 255, light, overlay);
        drawPlaque(font, pose, buffers, "WHEEL OF GOATS", 0f, 1.98f, 0.22f, 0.0076f, 0xFFFFD966, 0xEE14111E);

        // Rotating 8-Wedge Game-Show Wheel!
        pose.pushPose();
        pose.translate(0f, 1.18f, 0.08f);
        // Static golden backing ring
        CardRenderUtil.renderBox(obs, pose, -0.74f, -0.74f, -0.08f, 0.74f, 0.74f, -0.02f, 255, 255, 255, 255, light, overlay);
        // 16 chasing outer marquee bulbs
        for (int i = 0; i < 16; i++) {
            float ang = i * (float) (Math.PI * 2.0 / 16.0);
            float bx = Mth.cos(ang) * 0.76f;
            float by = Mth.sin(ang) * 0.76f;
            boolean lit = Mth.sin(time * (spinning ? 18f : 4f) - i * 0.8f) > 0f;
            CardRenderUtil.renderBox(solid, pose, bx - 0.032f, by - 0.032f, -0.01f, bx + 0.032f, by + 0.032f, 0.055f,
                    lit ? 255 : 95, lit ? 225 : 75, lit ? 110 : 35, 255, fb, overlay);
        }
        pose.mulPose(Axis.ZP.rotationDegrees(wheelDeg));
        for (int i = 0; i < 8; i++) {
            int col = ArcadeObjectBlockEntity.WHEEL_COLORS[i];
            pose.pushPose();
            pose.mulPose(Axis.ZP.rotationDegrees(i * 45f));
            CardRenderUtil.renderBox(solid, pose, -0.18f, 0.10f, -0.02f, 0.18f, 0.68f, 0.05f,
                    (col >> 16) & 255, (col >> 8) & 255, col & 255, 255, fb, overlay);
            // Brass divider spoke
            CardRenderUtil.renderBox(brass, pose, -0.018f, 0.08f, -0.02f, 0.018f, 0.70f, 0.07f, 255, 224, 140, 255, fb, overlay);
            pose.popPose();
        }
        // Center gilded goat hub
        CardRenderUtil.renderBox(brass, pose, -0.13f, -0.13f, -0.02f, 0.13f, 0.13f, 0.10f, 255, 225, 130, 255, fb, overlay);
        pose.popPose();

        // Top clicking brass flapper pointer!
        pose.pushPose();
        pose.translate(0f, 1.88f, 0.17f);
        pose.mulPose(Axis.ZP.rotationDegrees(flapDeg));
        CardRenderUtil.renderBox(solid, pose, -0.045f, -0.22f, -0.02f, 0.045f, 0.04f, 0.04f, 255, 232, 118, 255, fb, overlay);
        pose.popPose();

        if (spinning && t >= 3.1f) {
            float rp = (t - 3.1f) / 1.3f;
            int col = be.getPrizeColor();
            if (be.isOutcomeSuccess()) {
                drawShockwave(buffers, pose, 0f, 1.18f, 0.25f, 0.30f + rp * 0.90f, col, (int) (220 * (1f - rp)), false);
                drawShards(solid, pose, 0f, 1.18f, 0.28f, rp, 20, col, 0xFFFFFFFF, overlay);
            }
            drawPlaque(font, pose, buffers, (be.isOutcomeSuccess() ? "✦ " : "") + be.getPrizeLabel() + (be.isOutcomeSuccess() ? " ✦" : ""),
                    0f, 2.24f, 0.28f, 0.0095f, 0xFF000000 | col, 0xEE100D1E);
        } else if (aimed) {
            drawPlaque(font, pose, buffers, "RMB · SPIN WHEEL (50◆)", 0f, 2.24f, 0.26f, 0.0070f, 0xFFFFD966, 0xEE100D1E);
        }
    }

    // ── #3 DIEGETIC TRADE TABLE ──
    public static void renderTradeTable(Font font, ArcadeObjectBlockEntity be, PoseStack pose, MultiBufferSource buffers,
                                        int light, int overlay, float time, boolean aimed) {
        int fb = CardRenderUtil.FULL_BRIGHT;
        VertexConsumer solid = buffers.getBuffer(RenderType.entitySolid(CardRenderUtil.WHITE));
        VertexConsumer brass = buffers.getBuffer(RenderType.entitySolid(CardRenderUtil.BRASS));
        VertexConsumer obs = buffers.getBuffer(RenderType.entitySolid(CardRenderUtil.OBSIDIAN_GOLD));
        CompoundTag st = be.getStateTag();

        boolean swapping = (be.getAnimKind() == ArcadeObjectBlockEntity.ANIM_TRADE_SWAP && be.getClientAnimElapsedMs() < 2200L);
        float t = swapping ? (be.getClientAnimElapsedMs() / 1000f) : 0f;

        // Sleek illuminated glass trade table base & legs
        for (float sx : new float[]{-0.42f, 0.34f}) {
            for (float sz : new float[]{-0.40f, 0.32f}) {
                CardRenderUtil.renderBox(obs, pose, sx, 0f, sz, sx + 0.08f, 0.72f, sz + 0.08f, 255, 255, 255, 255, light, overlay);
            }
        }
        CardRenderUtil.renderBox(brass, pose, -0.48f, 0.72f, -0.46f, 0.48f, 0.80f, 0.46f, 245, 206, 122, 255, light, overlay);
        CardRenderUtil.renderBox(buffers.getBuffer(RenderType.entityTranslucent(CardRenderUtil.GLASS)),
                pose, -0.44f, 0.80f, -0.42f, 0.44f, 0.86f, 0.42f, 110, 232, 255, 110, fb, OverlayTexture.NO_OVERLAY);
        // Center divider strip
        CardRenderUtil.renderBox(solid, pose, -0.015f, 0.81f, -0.41f, 0.015f, 0.87f, 0.41f, 99, 243, 225, 255, fb, overlay);

        // Two glowing brass LOCK buttons front edge!
        boolean lockA = st.getBoolean("ALock"), lockB = st.getBoolean("BLock");
        CardRenderUtil.renderBox(solid, pose, -0.34f, 0.82f, 0.24f, -0.10f, 0.89f, 0.40f,
                lockA ? 96 : 220, lockA ? 235 : 155, lockA ? 130 : 62, 255, fb, overlay);
        CardRenderUtil.renderBox(solid, pose, 0.10f, 0.82f, 0.24f, 0.34f, 0.89f, 0.40f,
                lockB ? 96 : 220, lockB ? 235 : 155, lockB ? 130 : 62, 255, fb, overlay);
        drawPlaque(font, pose, buffers, lockA ? "LOCKED" : "LOCK A", -0.22f, 0.94f, 0.32f, 0.0040f, lockA ? 0xFF7CE08A : 0xFFFFFFFF, 0xEE0B1021);
        drawPlaque(font, pose, buffers, lockB ? "LOCKED" : "LOCK B", 0.22f, 0.94f, 0.32f, 0.0040f, lockB ? 0xFF7CE08A : 0xFFFFFFFF, 0xEE0B1021);

        // Render live 3D cards on Side A & Side B!
        if (st.contains("ACard")) {
            ItemStack a = ItemStack.of(st.getCompound("ACard"));
            CardDefinition da = CardHelper.getDef(a);
            if (da != null) {
                pose.pushPose();
                pose.translate(-0.23f, 1.08f + 0.025f * Mth.sin(time * 2.5f), -0.06f);
                pose.mulPose(Axis.YP.rotationDegrees(16f * Mth.sin(time * 1.4f)));
                pose.scale(0.32f, 0.32f, 0.32f);
                CardRenderUtil.renderCard3D(pose, buffers, da, false, CardHelper.isFoil(a), CardHelper.getGrade(a), fb, overlay, time);
                pose.popPose();
            }
        }
        if (st.contains("BCard")) {
            ItemStack b = ItemStack.of(st.getCompound("BCard"));
            CardDefinition db = CardHelper.getDef(b);
            if (db != null) {
                pose.pushPose();
                pose.translate(0.23f, 1.08f + 0.025f * Mth.cos(time * 2.5f), -0.06f);
                pose.mulPose(Axis.YP.rotationDegrees(-16f * Mth.sin(time * 1.4f)));
                pose.scale(0.32f, 0.32f, 0.32f);
                CardRenderUtil.renderCard3D(pose, buffers, db, false, CardHelper.isFoil(b), CardHelper.getGrade(b), fb, overlay, time);
                pose.popPose();
            }
        }

        if (swapping) {
            float p = t / 2.2f;
            drawShockwave(buffers, pose, 0f, 1.08f, 0f, 0.14f + p * 0.78f, 0x7CE08A, (int) (220 * (1f - p)), true);
            drawShards(solid, pose, 0f, 1.15f, 0f, p, 16, 0x7CE08A, 0xFFD966, overlay);
            drawPlaque(font, pose, buffers, "✦ TRADE COMPLETE! ✦", 0f, 1.56f, 0f, 0.0082f, 0xFF7CE08A, 0xEE091614);
        } else if (aimed) {
            drawPlaque(font, pose, buffers, "PLACE CARD · HIT LOCK", 0f, 1.46f, 0f, 0.0058f, 0xFF63F3E1, 0xEE0A1220);
        }
    }

    // ── #4 CARD VAULT SAFE ──
    public static void renderCardVault(Font font, ArcadeObjectBlockEntity be, PoseStack pose, MultiBufferSource buffers,
                                       int light, int overlay, float time, boolean aimed) {
        int fb = CardRenderUtil.FULL_BRIGHT;
        VertexConsumer solid = buffers.getBuffer(RenderType.entitySolid(CardRenderUtil.WHITE));
        VertexConsumer brass = buffers.getBuffer(RenderType.entitySolid(CardRenderUtil.BRASS));
        VertexConsumer obs = buffers.getBuffer(RenderType.entitySolid(CardRenderUtil.OBSIDIAN_GOLD));
        CompoundTag st = be.getStateTag();

        boolean isOpen = st.getBoolean("VaultOpen");
        boolean toggling = (be.getAnimKind() == ArcadeObjectBlockEntity.ANIM_VAULT_TOGGLE && be.getClientAnimElapsedMs() < 1200L);
        float p = toggling ? Mth.clamp(be.getClientAnimElapsedMs() / 850f, 0f, 1f) : 1f;
        float openFrac = isOpen ? p : (1f - p);
        float doorDeg = openFrac * -110f;
        float dialDeg = toggling ? (p * 540f) : 0f;

        // Thick armored obsidian safe body
        CardRenderUtil.renderBox(obs, pose, -0.45f, 0f, -0.45f, 0.45f, 1.84f, -0.34f, 255, 255, 255, 255, light, overlay);
        CardRenderUtil.renderBox(obs, pose, -0.45f, 0f, -0.34f, -0.34f, 1.84f, 0.42f, 255, 255, 255, 255, light, overlay);
        CardRenderUtil.renderBox(obs, pose, 0.34f, 0f, -0.34f, 0.45f, 1.84f, 0.42f, 255, 255, 255, 255, light, overlay);
        CardRenderUtil.renderBox(obs, pose, -0.34f, 0f, -0.34f, 0.34f, 0.14f, 0.42f, 255, 255, 255, 255, light, overlay);
        CardRenderUtil.renderBox(obs, pose, -0.34f, 1.70f, -0.34f, 0.34f, 1.84f, 0.42f, 255, 255, 255, 255, light, overlay);
        // Interior spotlight glow when open
        if (openFrac > 0.1f) {
            CardRenderUtil.renderBox(solid, pose, -0.28f, 1.66f, -0.15f, 0.28f, 1.70f, 0.18f, 255, 232, 160, 255, fb, overlay);
        }

        // Shelves holding up to 8 real stored 3D cards/slabs!
        ListTag items = st.getList("VaultItems", Tag.TAG_COMPOUND);
        for (int row = 0; row < 2; row++) {
            float sy = 0.42f + row * 0.64f;
            CardRenderUtil.renderBox(brass, pose, -0.33f, sy, -0.32f, 0.33f, sy + 0.04f, 0.24f + openFrac * 0.10f, 245, 206, 122, 255, light, overlay);
        }
        for (int i = 0; i < Math.min(items.size(), 8); i++) {
            ItemStack s = ItemStack.of(items.getCompound(i));
            CardDefinition def = CardHelper.getDef(s);
            if (def == null) continue;
            int row = i / 4, col = i % 4;
            pose.pushPose();
            pose.translate(-0.22f + col * 0.15f, 0.60f + row * 0.64f, -0.04f + openFrac * 0.22f);
            pose.scale(0.18f, 0.18f, 0.18f);
            CardRenderUtil.renderCard3D(pose, buffers, def, false, CardHelper.isFoil(s), CardHelper.getGrade(s), fb, overlay, time);
            pose.popPose();
        }

        // Hinged heavy bank door + spinning brass combination dial + 3 locking bolts!
        pose.pushPose();
        pose.translate(-0.34f, 0.14f, 0.38f);
        pose.mulPose(Axis.YP.rotationDegrees(doorDeg));
        CardRenderUtil.renderBox(solid, pose, 0f, 0f, -0.04f, 0.68f, 1.56f, 0.06f, 34, 38, 52, 255, light, overlay);
        CardRenderUtil.renderBox(brass, pose, 0.03f, 0.03f, 0.055f, 0.65f, 1.53f, 0.075f, 245, 206, 122, 255, light, overlay);
        CardRenderUtil.renderBox(solid, pose, 0.08f, 0.08f, 0.065f, 0.60f, 1.48f, 0.085f, 22, 26, 38, 255, light, overlay);
        // Spinning wheel dial
        pose.pushPose();
        pose.translate(0.34f, 0.78f, 0.10f);
        pose.mulPose(Axis.ZP.rotationDegrees(dialDeg));
        CardRenderUtil.renderBox(brass, pose, -0.18f, -0.035f, -0.02f, 0.18f, 0.035f, 0.04f, 255, 224, 140, 255, fb, overlay);
        CardRenderUtil.renderBox(brass, pose, -0.035f, -0.18f, -0.02f, 0.035f, 0.18f, 0.04f, 255, 224, 140, 255, fb, overlay);
        CardRenderUtil.renderBox(solid, pose, -0.07f, -0.07f, -0.02f, 0.07f, 0.07f, 0.06f, 255, 232, 120, 255, fb, overlay);
        pose.popPose();
        // Locking bolts
        for (int i = 0; i < 3; i++) {
            float by = 0.28f + i * 0.48f;
            float slide = openFrac * -0.06f;
            CardRenderUtil.renderBox(brass, pose, 0.64f + slide, by, -0.02f, 0.72f + slide, by + 0.08f, 0.04f, 245, 206, 122, 255, light, overlay);
        }
        pose.popPose();

        String status = items.size() + "/8" + (isOpen ? " · OPEN" : " · LOCKED");
        drawPlaque(font, pose, buffers, "VAULT · " + status, 0f, 1.96f, 0.40f, 0.0068f, isOpen ? 0xFF7CE08A : 0xFFFFD966, 0xEE0A0E1C);
        if (aimed) {
            drawPlaque(font, pose, buffers, isOpen ? "RMB: STORE/TAKE · SHIFT: CLOSE" : "RMB: UNLOCK VAULT",
                    0f, 2.18f, 0.40f, 0.0056f, 0xFFFFD966, 0xEE0A0E1C);
        }
    }

    // ── #5 FOIL INFUSION CHAMBER ──
    public static void renderFoilChamber(Font font, ArcadeObjectBlockEntity be, PoseStack pose, MultiBufferSource buffers,
                                         int light, int overlay, float time, boolean aimed) {
        int fb = CardRenderUtil.FULL_BRIGHT;
        VertexConsumer solid = buffers.getBuffer(RenderType.entitySolid(CardRenderUtil.WHITE));
        VertexConsumer brass = buffers.getBuffer(RenderType.entitySolid(CardRenderUtil.BRASS));
        VertexConsumer obs = buffers.getBuffer(RenderType.entitySolid(CardRenderUtil.OBSIDIAN_GOLD));

        boolean infusing = (be.getAnimKind() == ArcadeObjectBlockEntity.ANIM_FOIL_INFUSE && be.getClientAnimElapsedMs() < 3400L);
        float t = infusing ? (be.getClientAnimElapsedMs() / 1000f) : 0f;

        // Cylindrical sci-fi pedestal & canopy
        CardRenderUtil.renderBox(obs, pose, -0.44f, 0f, -0.44f, 0.44f, 0.34f, 0.44f, 255, 255, 255, 255, light, overlay);
        CardRenderUtil.renderBox(brass, pose, -0.40f, 0.34f, -0.40f, 0.40f, 0.40f, 0.40f, 255, 224, 140, 255, fb, overlay);
        CardRenderUtil.renderBox(obs, pose, -0.44f, 1.62f, -0.44f, 0.44f, 1.94f, 0.44f, 255, 255, 255, 255, light, overlay);
        CardRenderUtil.renderBox(brass, pose, -0.40f, 1.56f, -0.40f, 0.40f, 1.62f, 0.40f, 255, 224, 140, 255, fb, overlay);
        // Vertical glowing corner plasma coils
        for (float sx : new float[]{-0.39f, 0.33f}) {
            for (float sz : new float[]{-0.39f, 0.33f}) {
                CardRenderUtil.renderBox(solid, pose, sx, 0.40f, sz, sx + 0.06f, 1.56f, sz + 0.06f,
                        infusing ? 240 : 120, infusing ? 140 : 90, 232, 255, fb, overlay);
            }
        }

        // 3 Spinning Plasma Energy Rings!
        for (int i = 0; i < 3; i++) {
            float ry = 0.62f + i * 0.34f + (infusing ? 0.16f * Mth.sin(t * 7f + i * 2f) : 0.04f * Mth.sin(time * 2f + i));
            int col = (i == 1) ? 0xF08CE8 : (i == 2 ? 0xFFD966 : 0x62D6F5);
            pose.pushPose();
            pose.translate(0f, ry, 0f);
            pose.mulPose(Axis.YP.rotationDegrees(time * (infusing ? 260f : 40f) + i * 60f));
            drawShockwave(buffers, pose, 0f, 0f, 0f, 0.30f, col, infusing ? 235 : 135, true);
            pose.popPose();
        }

        // Translucent containment glass tube
        VertexConsumer glass = buffers.getBuffer(RenderType.entityTranslucent(CardRenderUtil.GLASS));
        CardRenderUtil.renderBox(glass, pose, -0.34f, 0.40f, -0.34f, 0.34f, 1.56f, 0.34f, 225, 195, 255, 62, fb, OverlayTexture.NO_OVERLAY);

        // Levitating card during infusion!
        if (infusing) {
            CardDefinition def = ModCards.get(be.getPrizeCardId());
            if (def != null) {
                pose.pushPose();
                pose.translate(0f, 0.98f + 0.08f * Mth.sin(t * 5f), 0f);
                pose.mulPose(Axis.YP.rotationDegrees(t * 340f));
                pose.scale(0.46f, 0.46f, 0.46f);
                CardRenderUtil.renderCard3D(pose, buffers, def, false, be.isOutcomeSuccess() && t > 1.6f, be.getPrizeGrade(), fb, overlay, time);
                pose.popPose();
            }
            if (t >= 1.6f) {
                float rp = (t - 1.6f) / 1.8f;
                int col = be.isOutcomeSuccess() ? 0xF08CE8 : 0x62D6F5;
                drawShockwave(buffers, pose, 0f, 1.0f, 0.45f, 0.16f + rp * 0.85f, col, (int) (235 * (1f - rp)), false);
                drawShards(solid, pose, 0f, 1.0f, 0.42f, rp, 18, col, 0xFFFFE57F, overlay);
                drawPlaque(font, pose, buffers, (be.isOutcomeSuccess() ? "✦ " : "") + be.getPrizeLabel(), 0f, 1.98f, 0.48f, 0.0085f, 0xFF000000 | col, 0xEE140C24);
            }
        } else {
            drawPlaque(font, pose, buffers, "FOIL CHAMBER", 0f, 1.80f, 0.46f, 0.0072f, 0xFFF08CE8, 0xEE140C24);
            if (aimed) {
                drawPlaque(font, pose, buffers, "RMB WITH CARD · 120◆ (80%)", 0f, 2.12f, 0.46f, 0.0058f, 0xFFF08CE8, 0xEE140C24);
            }
        }
    }

    private ArcadeShowcaseRenderers() {}
}
