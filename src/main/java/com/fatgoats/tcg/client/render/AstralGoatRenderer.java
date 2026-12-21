package com.fatgoats.tcg.client.render;

import com.fatgoats.tcg.entity.AstralGoatEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

public class AstralGoatRenderer extends EntityRenderer<AstralGoatEntity> {
    private static final ResourceLocation TEX = new ResourceLocation("fatgoats", "textures/entity/astral_goat.png");

    public AstralGoatRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    @Override
    public ResourceLocation getTextureLocation(AstralGoatEntity entity) {
        return TEX;
    }

    @Override
    public void render(AstralGoatEntity entity, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int packedLight) {
        float t = (entity.tickCount + partialTick) * 0.1f;
        float bob = (float) Math.sin(t) * 0.08f;
        float wingFlap = (float) Math.sin(t * 2.2f) * 18f;

        pose.pushPose();
        pose.translate(0.0f, 0.34f + bob, 0.0f);
        pose.mulPose(Axis.YP.rotationDegrees(-yaw));

        VertexConsumer white = buffers.getBuffer(RenderType.entitySolid(CardRenderUtil.WHITE));

        int fb = CardRenderUtil.FULL_BRIGHT;
        int ov = OverlayTexture.NO_OVERLAY;

        // Soft glowing astral body core + plush fleece collar
        CardRenderUtil.renderBox(white, pose, -0.17f, 0.0f, -0.26f, 0.17f, 0.28f, 0.26f, 248, 245, 255, 255, fb, ov);
        CardRenderUtil.renderBox(white, pose, -0.20f, 0.10f, 0.10f, 0.20f, 0.34f, 0.28f, 255, 248, 232, 255, fb, ov);
        pose.pushPose();
        pose.translate(0,.28f,.22f);
        pose.mulPose(Axis.YP.rotationDegrees((float)Math.sin(t*.8f)*15));
        pose.mulPose(Axis.ZP.rotationDegrees((float)Math.sin(t*.53f)*6));
        pose.translate(0,-.28f,-.22f);
        // Sculpted snout & glowing cyan eyes
        CardRenderUtil.renderBox(white, pose, -0.13f, 0.22f, 0.20f, 0.13f, 0.44f, 0.44f, 255, 252, 255, 255, fb, ov);
        CardRenderUtil.renderBox(white, pose, -0.09f, 0.22f, 0.44f, 0.09f, 0.33f, 0.54f, 242, 235, 250, 255, fb, ov);
        CardRenderUtil.renderBox(white, pose, -0.135f, 0.33f, 0.32f, -0.095f, 0.39f, 0.38f, 98, 214, 245, 255, fb, ov);
        CardRenderUtil.renderBox(white, pose, 0.095f, 0.33f, 0.32f, 0.135f, 0.39f, 0.38f, 98, 214, 245, 255, fb, ov);
        // Cute sculpted goatee
        CardRenderUtil.renderBox(white, pose, -0.04f, 0.14f, 0.42f, 0.04f, 0.22f, 0.48f, 245, 208, 122, 255, fb, ov);
        // Ears
        CardRenderUtil.renderBox(white, pose, -0.22f, 0.36f, 0.24f, -0.13f, 0.42f, 0.31f, 238, 228, 245, 255, fb, ov);
        CardRenderUtil.renderBox(white, pose, 0.13f, 0.36f, 0.24f, 0.22f, 0.42f, 0.31f, 238, 228, 245, 255, fb, ov);
        // Sweeping curved golden astral horns (2 segments each!)
        CardRenderUtil.renderBox(white, pose, -0.12f, 0.44f, 0.22f, -0.06f, 0.60f, 0.28f, 232, 178, 68, 255, fb, ov);
        CardRenderUtil.renderBox(white, pose, -0.13f, 0.56f, 0.14f, -0.05f, 0.65f, 0.24f, 255, 224, 132, 255, fb, ov);
        CardRenderUtil.renderBox(white, pose, 0.06f, 0.44f, 0.22f, 0.12f, 0.60f, 0.28f, 232, 178, 68, 255, fb, ov);
        CardRenderUtil.renderBox(white, pose, 0.05f, 0.56f, 0.14f, 0.13f, 0.65f, 0.24f, 255, 224, 132, 255, fb, ov);
        for(int side : new int[]{-1,1}) {
            float x = side*.085f;
            float eye = t%4.3f < .15f ? .008f : .049f;
            CardRenderUtil.renderBox(white,pose,x-.021f,.345f,.441f,x+.021f,.345f+eye,.449f,21,62,98,255,fb,ov);
        }
        pose.popPose();
        // Royal golden collar & tiny bell
        CardRenderUtil.renderBox(white, pose, -0.18f, 0.16f, 0.18f, 0.18f, 0.21f, 0.28f, 217, 164, 65, 255, fb, ov);
        CardRenderUtil.renderBox(white, pose, -0.04f, 0.09f, 0.27f, 0.04f, 0.16f, 0.34f, 255, 224, 120, 255, fb, ov);
        VertexConsumer glow = buffers.getBuffer(RenderType.entityTranslucent(CardRenderUtil.WHITE));
        // Ethereal animated wings!
        pose.pushPose();
        pose.translate(-0.18f, 0.22f, 0.02f);
        pose.mulPose(Axis.ZP.rotationDegrees(22f + wingFlap));
        CardRenderUtil.renderBox(glow, pose, -0.34f, -0.02f, -0.10f, 0.0f, 0.02f, 0.14f, 180, 230, 255, 135, fb, ov);
        CardRenderUtil.renderBox(glow, pose, -0.46f, -0.015f, -0.16f, -0.18f, 0.015f, 0.06f, 255, 230, 150, 115, fb, ov);
        pose.popPose();
        pose.pushPose();
        pose.translate(0.18f, 0.22f, 0.02f);
        pose.mulPose(Axis.ZP.rotationDegrees(-22f - wingFlap));
        CardRenderUtil.renderBox(glow, pose, 0.0f, -0.02f, -0.10f, 0.34f, 0.02f, 0.14f, 180, 230, 255, 135, fb, ov);
        CardRenderUtil.renderBox(glow, pose, 0.18f, -0.015f, -0.16f, 0.46f, 0.015f, 0.06f, 255, 230, 150, 115, fb, ov);
        pose.popPose();

        // Spinning golden crown halo!
        pose.pushPose();
        pose.translate(0.0f, 0.72f, 0.26f);
        pose.mulPose(Axis.YP.rotationDegrees(t * 28f));
        CardRenderUtil.renderBox(glow, pose, -0.18f, -0.015f, -0.18f, 0.18f, 0.015f, -0.14f, 255, 224, 120, 220, fb, ov);
        CardRenderUtil.renderBox(glow, pose, -0.18f, -0.015f, 0.14f, 0.18f, 0.015f, 0.18f, 255, 224, 120, 220, fb, ov);
        CardRenderUtil.renderBox(glow, pose, -0.18f, -0.015f, -0.14f, -0.14f, 0.015f, 0.14f, 255, 224, 120, 220, fb, ov);
        CardRenderUtil.renderBox(glow, pose, 0.14f, -0.015f, -0.14f, 0.18f, 0.015f, 0.14f, 255, 224, 120, 220, fb, ov);
        pose.popPose();

        white = buffers.getBuffer(RenderType.entitySolid(CardRenderUtil.WHITE));
        // Tucked golden hooves + bobbing fluffy tail
        CardRenderUtil.renderBox(white, pose, -0.15f, -0.14f, -0.22f, -0.06f, 0.0f, -0.13f, 217, 164, 65, 255, fb, ov);
        CardRenderUtil.renderBox(white, pose, 0.06f, -0.14f, -0.22f, 0.15f, 0.0f, -0.13f, 217, 164, 65, 255, fb, ov);
        CardRenderUtil.renderBox(white, pose, -0.15f, -0.14f, 0.12f, -0.06f, 0.0f, 0.21f, 217, 164, 65, 255, fb, ov);
        CardRenderUtil.renderBox(white, pose, 0.06f, -0.14f, 0.12f, 0.15f, 0.0f, 0.21f, 217, 164, 65, 255, fb, ov);
        CardRenderUtil.renderBox(white, pose, -0.05f, 0.24f, -0.34f, 0.05f, 0.34f, -0.25f, 255, 245, 220, 255, fb, ov);

        // Soft orbiting star cubelets
        glow = buffers.getBuffer(RenderType.entityTranslucent(CardRenderUtil.WHITE));
        for (int i = 0; i < 3; i++) {
            double ang = t * 1.6 + i * (Math.PI * 2 / 3);
            float sx = (float) Math.cos(ang) * 0.56f;
            float sy = 0.24f + (float) Math.sin(t * 2 + i) * 0.14f;
            float sz = (float) Math.sin(ang) * 0.56f;
            CardRenderUtil.renderBox(glow, pose, sx - 0.03f, sy - 0.03f, sz - 0.03f, sx + 0.03f, sy + 0.03f, sz + 0.03f, 255, 232, 150, 210, fb, ov);
        }

        pose.popPose();
        super.render(entity, yaw, partialTick, pose, buffers, packedLight);
    }
}
