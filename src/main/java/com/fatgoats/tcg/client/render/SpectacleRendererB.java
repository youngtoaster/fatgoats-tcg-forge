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

/** Animated 3D renderers for Spectacle blocks #8 Pack Cannon, #9 Holo Carousel, #10 Walkout Gate, #11 Streak Kiosk, #12 Photo Booth. */
public final class SpectacleRendererB {

    public static void renderPackCannon(Font font, SpectacleBlockEntity be, PoseStack pose, MultiBufferSource buffers,
                                        int light, int overlay, float time, boolean aimed) {
        int fb = CardRenderUtil.FULL_BRIGHT;
        int loaded = be.getStateTag().getInt("CannonPacks");
        boolean fired = be.getAnimKind() == SpectacleBlockEntity.ANIM_CANNON_FIRE && be.getClientAnimElapsedMs() < 1800L;
        float t = fired ? be.getClientAnimElapsedMs() / 1000f : 0f;
        float recoil = fired ? (-0.22f * Mth.sin(Math.min(1f, t * 4f) * (float) Math.PI) * (1f - t / 1.8f)) : 0f;

        // Wheeled brass carriage
        boxWalnut(buffers, pose, -0.34f, 0.08f, -0.32f, 0.34f, 0.42f, 0.32f, light, overlay);
        boxBrass(buffers, pose, -0.44f, 0f, -0.22f, -0.34f, 0.44f, 0.22f, 245, 206, 122, light, overlay);
        boxBrass(buffers, pose, 0.34f, 0f, -0.22f, 0.44f, 0.44f, 0.22f, 245, 206, 122, light, overlay);

        // Elevated crimson-and-brass mortar barrel!
        pose.pushPose();
        pose.translate(0f, 0.56f, recoil);
        pose.mulPose(Axis.XP.rotationDegrees(-36f + (fired ? 14f * (1f - t / 1.8f) : 0f)));
        boxSolid(buffers, pose, -0.20f, -0.20f, -0.36f, 0.20f, 0.20f, 0.48f, 178, 32, 48, light, overlay);
        boxBrass(buffers, pose, -0.23f, -0.23f, 0.38f, 0.23f, 0.23f, 0.50f, 255, 224, 140, fb, overlay);
        boxBrass(buffers, pose, -0.22f, -0.22f, -0.38f, 0.22f, 0.22f, -0.28f, 255, 224, 140, light, overlay);
        pose.popPose();

        if (fired) {
            drawShockwave(buffers, pose, 0f, 1.05f, 0.55f, 0.20f + t * 0.85f, 0xFFD966, (int) (230 * (1f - t / 1.8f)), false);
            drawShards(buffers, pose, 0f, 1.15f, 0.58f, Math.min(1f, t / 1.4f), 20, 0xFFD966, 0xFFF08CE8, overlay);
            drawPlaque(font, pose, buffers, "BOOM! " + be.getLabel(), 0f, 1.56f, 0.45f, 0.0085f, 0xFFFFD966, 0xEE180C0E);
        } else {
            drawPlaque(font, pose, buffers, "CANNON · " + loaded + "/8 PACKS", 0f, 1.18f, 0f, 0.0056f, loaded > 0 ? 0xFFFFD966 : 0xFFB2C6DD, 0xEE140C10);
            if (aimed) drawPlaque(font, pose, buffers, loaded > 0 ? "RMB EMPTY: FIRE!!" : "RMB WITH PACK: LOAD", 0f, 1.36f, 0f, 0.0050f, 0xFF63F3E1, 0xEE140C10);
        }
    }

    public static void renderShowcaseRing(Font font, SpectacleBlockEntity be, PoseStack pose, MultiBufferSource buffers,
                                          int light, int overlay, float time, boolean aimed) {
        int fb = CardRenderUtil.FULL_BRIGHT;
        ListTag items = be.getStateTag().getList("RingItems", Tag.TAG_COMPOUND);
        boolean focus = be.getAnimKind() == SpectacleBlockEntity.ANIM_CAROUSEL_FOCUS && be.getClientAnimElapsedMs() < 2600L;
        int focusIdx = be.getStateTag().getInt("FocusIdx");

        boxObs(buffers, pose, -0.48f, 0f, -0.48f, 0.48f, 0.42f, 0.48f, light, overlay);
        boxBrass(buffers, pose, -0.52f, 0.42f, -0.52f, 0.52f, 0.50f, 0.52f, 255, 224, 140, fb, overlay);
        drawShockwave(buffers, pose, 0f, 0.54f, 0f, 0.46f, 0x63F3E1, 140, true);

        int n = Math.min(items.size(), 6);
        for (int i = 0; i < n; i++) {
            ItemStack s = ItemStack.of(items.getCompound(i));
            CardDefinition def = CardHelper.getDef(s);
            if (def == null) continue;
            boolean isFocused = focus && i == focusIdx;
            float ang = i * (float) (Math.PI * 2.0 / Math.max(1, n)) + (focus ? 0f : time * 0.55f);
            float rad = isFocused ? 0.58f : 0.38f;
            float cx = Mth.cos(ang) * rad, cz = Mth.sin(ang) * rad;
            float cy = isFocused ? 1.18f : (0.98f + 0.04f * Mth.sin(time * 2.2f + i));
            pose.pushPose();
            pose.translate(cx, cy, cz);
            pose.mulPose(Axis.YP.rotation(-ang + (float) Math.PI * 0.5f));
            float sc = isFocused ? 0.48f : 0.30f;
            pose.scale(sc, sc, sc);
            CardRenderUtil.renderCard3D(pose, buffers, def, false, CardHelper.isFoil(s), CardHelper.getGrade(s), fb, overlay, time, CardHelper.getFinish(s));
            pose.popPose();
        }
        boxGlass(buffers, pose, -0.46f, 0.50f, -0.46f, 0.46f, 1.56f, 0.46f, 215, 240, 255, 42, fb);
        boxBrass(buffers, pose, -0.48f, 1.56f, -0.48f, 0.48f, 1.64f, 0.48f, 255, 224, 140, fb, overlay);
        drawPlaque(font, pose, buffers, focus ? be.getLabel() : ("CAROUSEL · " + n + "/6"), 0f, 1.76f, 0f, 0.0056f, 0xFFFFD966, 0xEE0B1021);
        if (aimed && !focus) drawPlaque(font, pose, buffers, "RMB CARD: ADD · EMPTY: SPOTLIGHT", 0f, 1.94f, 0f, 0.0046f, 0xFF63F3E1, 0xEE0B1021);
    }

    public static void renderWalkoutGate(Font font, SpectacleBlockEntity be, PoseStack pose, MultiBufferSource buffers,
                                         int light, int overlay, float time, boolean aimed) {
        int fb = CardRenderUtil.FULL_BRIGHT;
        boolean pyro = be.getAnimKind() == SpectacleBlockEntity.ANIM_WALKOUT && be.getClientAnimElapsedMs() < 5500L;
        float t = pyro ? be.getClientAnimElapsedMs() / 1000f : 0f;

        boxObs(buffers, pose, -0.58f, 0f, -0.18f, -0.40f, 2.38f, 0.18f, light, overlay);
        boxObs(buffers, pose, 0.40f, 0f, -0.18f, 0.58f, 2.38f, 0.18f, light, overlay);
        boxBrass(buffers, pose, -0.60f, 2.24f, -0.22f, 0.60f, 2.46f, 0.22f, 255, 224, 140, fb, overlay);
        // Twin pyro nozzles on floor
        boxSolid(buffers, pose, -0.52f, 0f, 0.20f, -0.36f, 0.18f, 0.36f, 184, 34, 56, light, overlay);
        boxSolid(buffers, pose, 0.36f, 0f, 0.20f, 0.52f, 0.18f, 0.36f, 184, 34, 56, light, overlay);

        if (pyro) {
            float fh = 1.6f + 0.6f * Mth.sin(t * 14f);
            boxGlass(buffers, pose, -0.48f, 0.18f, 0.24f, -0.40f, fh, 0.32f, 255, 212, 90, 175, fb);
            boxGlass(buffers, pose, 0.40f, 0.18f, 0.24f, 0.48f, fh, 0.32f, 255, 212, 90, 175, fb);
            // Sweeping overhead golden spotlights!
            for (float sx : new float[]{-0.46f, 0.46f}) {
                pose.pushPose();
                pose.translate(sx, 2.24f, 0.08f);
                pose.mulPose(Axis.ZP.rotationDegrees((sx < 0 ? 18f : -18f) + Mth.sin(t * 5f) * 10f));
                boxGlass(buffers, pose, -0.10f, -2.35f, -0.10f, 0.10f, 0f, 0.10f, 255, 232, 130, 52, fb);
                pose.popPose();
            }
            drawPlaque(font, pose, buffers, "NOW ENTERING", 0f, 2.74f, 0.26f, 0.0066f, 0xFFFFD966, 0xEE180D0A);
            drawPlaque(font, pose, buffers, be.getSubLabel(), 0f, 2.54f, 0.26f, 0.0094f, 0xFFFFFFFF, 0xEE180D0A);
        } else {
            drawPlaque(font, pose, buffers, "WALKOUT GATE", 0f, 2.36f, 0.24f, 0.0066f, 0xFFFFD966, 0xEE140C14);
        }
    }

    public static void renderStreakKiosk(Font font, SpectacleBlockEntity be, PoseStack pose, MultiBufferSource buffers,
                                         int light, int overlay, float time, boolean aimed) {
        int fb = CardRenderUtil.FULL_BRIGHT;
        boolean stamped = be.getAnimKind() == SpectacleBlockEntity.ANIM_STREAK_STAMP && be.getClientAnimElapsedMs() < 2800L;
        float t = stamped ? be.getClientAnimElapsedMs() / 1000f : 0f;

        boxObs(buffers, pose, -0.40f, 0f, -0.32f, 0.40f, 1.88f, 0.30f, light, overlay);
        boxBrass(buffers, pose, -0.42f, 1.82f, -0.34f, 0.42f, 1.92f, 0.34f, 255, 224, 140, fb, overlay);
        // 7 glowing Day Orbs synced to the LOCAL PLAYER'S real streak!
        int myStreak = 0;
        var localP = net.minecraft.client.Minecraft.getInstance().player;
        if (localP != null && be.getStateTag().contains("Streaks")) {
            var streaks = be.getStateTag().getCompound("Streaks");
            String uid = localP.getUUID().toString();
            if (streaks.contains(uid)) myStreak = streaks.getCompound(uid).getInt("Streak");
        }
        for (int i = 0; i < 7; i++) {
            float ox = -0.27f + i * 0.09f;
            boolean lit = (i < myStreak);
            boxSolid(buffers, pose, ox - 0.028f, 1.38f, 0.30f, ox + 0.028f, 1.44f, 0.33f,
                    lit ? (i == 6 ? 255 : 99) : 45, lit ? (i == 6 ? 215 : 243) : 55, lit ? (i == 6 ? 90 : 225) : 78, fb, overlay);
        }
        drawPlaque(font, pose, buffers, "STREAK: " + myStreak + "/7", 0f, 1.54f, 0.34f, 0.0046f,
                myStreak >= 7 ? 0xFFFFD966 : 0xFF63F3E1, 0xEE0A1020);
        // Brass punch stamper head chomping down!
        float stampY = stamped && t < 0.7f ? Mth.lerp(Mth.sin((t / 0.7f) * (float) Math.PI), 1.12f, 0.88f) : 1.12f;
        boxBrass(buffers, pose, -0.18f, stampY, 0.28f, 0.18f, stampY + 0.10f, 0.42f, 255, 224, 140, fb, overlay);
        boxSolid(buffers, pose, -0.26f, 0.76f, 0.28f, 0.26f, 0.84f, 0.40f, 24, 34, 52, light, overlay);

        drawPlaque(font, pose, buffers, "DAILY STREAK", 0f, 1.70f, 0.34f, 0.0068f, 0xFF63F3E1, 0xEE0A1020);
        if (stamped) {
            drawShards(buffers, pose, 0f, 1.15f, 0.45f, Math.min(1f, t / 1.8f), 18, 0xFFD966, 0xFF63F3E1, overlay);
            drawPlaque(font, pose, buffers, be.getLabel(), 0f, 2.08f, 0.36f, 0.0080f, 0xFF000000 | be.getAccentRgb(), 0xEE0A1020);
        } else if (aimed) {
            drawPlaque(font, pose, buffers, "RMB: STAMP DAILY CARD!", 0f, 2.06f, 0.34f, 0.0056f, 0xFFFFD966, 0xEE0A1020);
        }
    }

    public static void renderPhotoBooth(Font font, SpectacleBlockEntity be, PoseStack pose, MultiBufferSource buffers,
                                        int light, int overlay, float time, boolean aimed) {
        int fb = CardRenderUtil.FULL_BRIGHT;
        boolean snap = be.getAnimKind() == SpectacleBlockEntity.ANIM_PHOTO_FLASH && be.getClientAnimElapsedMs() < 3200L;
        float t = snap ? be.getClientAnimElapsedMs() / 1000f : 0f;

        // Red carpet + glossy pink/obsidian photo kiosk + ring light!
        boxSolid(buffers, pose, -0.44f, 0f, -0.42f, 0.44f, 0.06f, 0.48f, 178, 28, 52, light, overlay);
        boxObs(buffers, pose, -0.42f, 0.06f, -0.40f, 0.42f, 2.06f, -0.14f, light, overlay);
        boxBrass(buffers, pose, -0.44f, 2.02f, -0.42f, 0.44f, 2.12f, 0.02f, 255, 224, 140, fb, overlay);
        // Glowing camera ring light
        boolean flash = snap && t >= 1.5f && t <= 1.85f;
        drawShockwave(buffers, pose, 0f, 1.52f, -0.10f, 0.24f, flash ? 0xFFFFFF : 0xF08CE8, flash ? 255 : 210, false);
        // Shutter button on front side pillar
        boxSolid(buffers, pose, 0.24f, 1.02f, -0.16f, 0.38f, 1.16f, -0.06f, 255, 76, 98, fb, overlay);

        if (snap) {
            if (t < 1.5f) {
                int cd = 3 - Math.min(2, (int) (t * 2f));
                drawPlaque(font, pose, buffers, String.valueOf(cd), 0f, 1.52f, 0.10f, 0.018f, 0xFFFFD966, 0xEE140C1E);
            } else if (t < 1.85f) {
                boxGlass(buffers, pose, -0.60f, 0.0f, -0.25f, 0.60f, 2.25f, 0.60f, 255, 255, 255, 200, fb);
            } else {
                // Real sliding brass dispenser tray pushing out the framed Trophy Photo!
                float slide = Math.min(1f, (t - 1.85f) / 0.65f);
                boxBrass(buffers, pose, -0.22f, 0.54f, -0.14f, 0.22f, 0.60f, -0.02f + slide * 0.38f, 255, 224, 140, fb, overlay);
                CardDefinition def = ModCards.get(be.getCardId());
                if (def != null) {
                    pose.pushPose();
                    pose.translate(0f, 0.90f + slide * 0.28f, -0.04f + slide * 0.34f);
                    pose.scale(0.42f, 0.42f, 0.42f);
                    CardRenderUtil.renderCard3D(pose, buffers, def, false, be.isFoil(), be.getGrade(), fb, overlay, time);
                    pose.popPose();
                }
                drawPlaque(font, pose, buffers, "✦ PRINTED! ✦", 0f, 1.78f, 0.22f, 0.0080f, 0xFF63F3E1, 0xEE0B1021);
            }
        } else {
            drawPlaque(font, pose, buffers, "PHOTO BOOTH · 25◆", 0f, 2.18f, 0f, 0.0062f, 0xFFF08CE8, 0xEE140C24);
            if (aimed) drawPlaque(font, pose, buffers, "HOLD CARD -> SNAP TROPHY PHOTO", 0f, 1.24f, 0.12f, 0.0050f, 0xFFFFD966, 0xEE140C24);
        }
    }

    private SpectacleRendererB() {}
}
