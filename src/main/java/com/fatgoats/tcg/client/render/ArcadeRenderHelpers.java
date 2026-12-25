package com.fatgoats.tcg.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * Shared zero-Z-fight plaque, glow bezel, shockwave, shard burst & safe-buffer box helpers.
 * IMPORTANT: Always fetches a fresh VertexConsumer from MultiBufferSource right before each draw
 * so RenderType switches (Font / Card textures / Glass) NEVER invalidate or drop geometry!
 */
public final class ArcadeRenderHelpers {
    public static final ResourceLocation BOOSTER_TEX = new ResourceLocation("fatgoats", "textures/item/booster_pack.png");
    public static final ResourceLocation GOD_TEX = new ResourceLocation("fatgoats", "textures/item/god_pack.png");
    public static final ResourceLocation CHAOS_TEX = new ResourceLocation("fatgoats", "textures/item/chaos_pack.png");

    public static VertexConsumer solid(MultiBufferSource b) { return b.getBuffer(RenderType.entitySolid(CardRenderUtil.WHITE)); }
    public static VertexConsumer brass(MultiBufferSource b) { return b.getBuffer(RenderType.entitySolid(CardRenderUtil.BRASS)); }
    public static VertexConsumer obs(MultiBufferSource b) { return b.getBuffer(RenderType.entitySolid(CardRenderUtil.OBSIDIAN_GOLD)); }
    public static VertexConsumer walnut(MultiBufferSource b) { return b.getBuffer(RenderType.entitySolid(CardRenderUtil.WALNUT)); }
    public static VertexConsumer glass(MultiBufferSource b) { return b.getBuffer(RenderType.entityTranslucent(CardRenderUtil.GLASS)); }

    public static void boxSolid(MultiBufferSource b, PoseStack pose, float x1, float y1, float z1, float x2, float y2, float z2,
                                int r, int g, int bl, int light, int overlay) {
        CardRenderUtil.renderBox(solid(b), pose, x1, y1, z1, x2, y2, z2, r, g, bl, 255, light, overlay);
    }

    public static void boxBrass(MultiBufferSource b, PoseStack pose, float x1, float y1, float z1, float x2, float y2, float z2,
                                int r, int g, int bl, int light, int overlay) {
        CardRenderUtil.renderBox(brass(b), pose, x1, y1, z1, x2, y2, z2, r, g, bl, 255, light, overlay);
    }

    public static void boxObs(MultiBufferSource b, PoseStack pose, float x1, float y1, float z1, float x2, float y2, float z2,
                              int light, int overlay) {
        CardRenderUtil.renderBox(obs(b), pose, x1, y1, z1, x2, y2, z2, 255, 255, 255, 255, light, overlay);
    }

    public static void boxWalnut(MultiBufferSource b, PoseStack pose, float x1, float y1, float z1, float x2, float y2, float z2,
                                 int light, int overlay) {
        CardRenderUtil.renderBox(walnut(b), pose, x1, y1, z1, x2, y2, z2, 255, 255, 255, 255, light, overlay);
    }

    public static void boxGlass(MultiBufferSource b, PoseStack pose, float x1, float y1, float z1, float x2, float y2, float z2,
                                int r, int g, int bl, int a, int light) {
        CardRenderUtil.renderBox(glass(b), pose, x1, y1, z1, x2, y2, z2, r, g, bl, a, light, OverlayTexture.NO_OVERLAY);
    }

    public static void drawPlaque(Font font, PoseStack pose, MultiBufferSource buffers, String text,
                                  float x, float y, float z, float scale, int textColor, int bgColor) {
        if (text == null || text.isEmpty()) return;
        int tw = font.width(text);
        pose.pushPose();
        pose.translate(x, y, z);
        pose.scale(scale, -scale, 1.0f);
        if (bgColor != 0) {
            int ba = Math.max((bgColor >>> 24) & 255, 220);
            int br = (bgColor >> 16) & 255, bg = (bgColor >> 8) & 255, bb = bgColor & 255;
            VertexConsumer vc = buffers.getBuffer(RenderType.entitySolid(CardRenderUtil.WHITE));
            float px1 = -tw * 0.5f - 4f, px2 = tw * 0.5f + 4f, py1 = -6.5f, py2 = 6.5f;
            CardRenderUtil.quad(vc, pose, px1, py2, -0.025f, px2, py2, -0.025f, px2, py1, -0.025f, px1, py1, -0.025f,
                    0, 1, 1, 0, 0, 0, 1, br, bg, bb, ba, CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        }
        font.drawInBatch(text, -tw * 0.5f, -4f, textColor, false, pose.last().pose(), buffers,
                Font.DisplayMode.NORMAL, 0, CardRenderUtil.FULL_BRIGHT);
        pose.popPose();
    }

    public static void drawGlowFrame(MultiBufferSource buffers, PoseStack pose,
                                     float x1, float y1, float x2, float y2, float z, int rgb, float time) {
        float pulse = 0.58f + 0.42f * Mth.sin(time * 6.4f);
        int r = (rgb >> 16) & 255, g = (rgb >> 8) & 255, b = rgb & 255, a = (int) (245 * pulse);
        float w = 0.018f;
        VertexConsumer vc = buffers.getBuffer(RenderType.entityTranslucent(CardRenderUtil.WHITE));
        CardRenderUtil.renderBox(vc, pose, x1, y2 - w, z, x2, y2, z + 0.014f, r, g, b, a, CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        CardRenderUtil.renderBox(vc, pose, x1, y1, z, x2, y1 + w, z + 0.014f, r, g, b, a, CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        CardRenderUtil.renderBox(vc, pose, x1, y1, z, x1 + w, y2, z + 0.014f, r, g, b, a, CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        CardRenderUtil.renderBox(vc, pose, x2 - w, y1, z, x2, y2, z + 0.014f, r, g, b, a, CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
    }

    public static void drawShockwave(MultiBufferSource buffers, PoseStack pose,
                                     float cx, float cy, float cz, float radius, int rgb, int alpha, boolean horizontal) {
        if (alpha <= 4) return;
        VertexConsumer vc = buffers.getBuffer(RenderType.entityTranslucent(CardRenderUtil.WHITE));
        int r = (rgb >> 16) & 255, g = (rgb >> 8) & 255, b = rgb & 255;
        int segs = 16;
        float thick = 0.024f;
        pose.pushPose();
        pose.translate(cx, cy, cz);
        if (horizontal) pose.mulPose(Axis.XP.rotationDegrees(90f));
        for (int i = 0; i < segs; i++) {
            float a0 = i * (float) (Math.PI * 2.0 / segs);
            float x = Mth.cos(a0) * radius;
            float y = Mth.sin(a0) * radius;
            CardRenderUtil.renderBox(vc, pose, x - thick, y - thick, -thick * 0.5f, x + thick, y + thick, thick * 0.5f,
                    r, g, b, alpha, CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        }
        pose.popPose();
    }

    public static void drawShards(MultiBufferSource buffers, PoseStack pose, float cx, float cy, float cz,
                                  float p, int count, int colA, int colB, int overlay) {
        if (p <= 0f || p >= 1f) return;
        VertexConsumer vc = solid(buffers);
        float sz = 0.030f * (1f - p * 0.72f);
        for (int i = 0; i < count; i++) {
            float yaw = (i * (float) (Math.PI * 2.0 / count)) + 0.2f;
            float pitch = ((i % 3) - 1) * 0.55f;
            float dist = (0.10f + p * 0.85f) * (0.82f + 0.30f * (i % 2));
            float sx = cx + Mth.cos(yaw) * Mth.cos(pitch) * dist;
            float sy = cy + Mth.sin(pitch) * dist + p * 0.14f - p * p * 0.24f;
            float szPos = cz + Mth.sin(yaw) * Mth.cos(pitch) * dist;
            int col = (i % 2 == 0) ? colA : colB;
            pose.pushPose();
            pose.translate(sx, sy, szPos);
            pose.mulPose(Axis.YP.rotationDegrees(p * 360f + i * 24f));
            pose.mulPose(Axis.XP.rotationDegrees(p * 250f + i * 19f));
            CardRenderUtil.renderBox(vc, pose, -sz, -sz, -sz, sz, sz, sz,
                    (col >> 16) & 255, (col >> 8) & 255, col & 255, 255, CardRenderUtil.FULL_BRIGHT, overlay);
            pose.popPose();
        }
    }

    public static void drawMiniPack(MultiBufferSource buffers, PoseStack pose, ResourceLocation tex,
                                    float cx, float cy, float cz, float w, float h, float rotY, int light, int overlay) {
        float hw = w * 0.5f, hh = h * 0.5f, hd = 0.015f;
        pose.pushPose();
        pose.translate(cx, cy, cz);
        if (rotY != 0f) pose.mulPose(Axis.YP.rotationDegrees(rotY));
        VertexConsumer face = buffers.getBuffer(RenderType.entityCutoutNoCull(tex));
        CardRenderUtil.quad(face, pose, -hw, -hh, hd, hw, -hh, hd, hw, hh, hd, -hw, hh, hd,
                0, 1, 1, 0, 0, 0, 1, 255, 255, 255, 255, light, overlay);
        CardRenderUtil.quad(face, pose, hw, -hh, -hd, -hw, -hh, -hd, -hw, hh, -hd, hw, hh, -hd,
                0, 1, 1, 0, 0, 0, -1, 255, 255, 255, 255, light, overlay);
        CardRenderUtil.renderBox(solid(buffers), pose, -hw, -hh, -(hd - 0.003f), hw, hh, (hd - 0.003f), 218, 190, 114, 255, light, overlay);
        pose.popPose();
    }

    private ArcadeRenderHelpers() {}
}
