package com.fatgoats.tcg.client.render;

import com.fatgoats.tcg.data.CardDefinition;
import com.fatgoats.tcg.data.ModCards;
import com.fatgoats.tcg.entity.CardMerchantEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

public class CardMerchantRenderer extends EntityRenderer<CardMerchantEntity> {
    private static final ResourceLocation TEX = new ResourceLocation("fatgoats", "textures/entity/card_merchant.png");

    public CardMerchantRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    @Override
    public ResourceLocation getTextureLocation(CardMerchantEntity entity) {
        return TEX;
    }

    @Override
    public void render(CardMerchantEntity entity, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int packedLight) {
        float t = (entity.tickCount + partialTick) * 0.08f;
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-yaw));
        VertexConsumer white = buffers.getBuffer(RenderType.entitySolid(CardRenderUtil.WHITE));
        int ov = OverlayTexture.NO_OVERLAY;

        // Polished leather boots
        CardRenderUtil.renderBox(white, pose, -0.22f, 0.0f, -0.13f, -0.04f, 0.18f, 0.14f, 44, 30, 20, 255, packedLight, ov);
        CardRenderUtil.renderBox(white, pose, 0.04f, 0.0f, -0.13f, 0.22f, 0.18f, 0.14f, 44, 30, 20, 255, packedLight, ov);
        // Tailored obsidian & burgundy velvet collector coat
        CardRenderUtil.renderBox(white, pose, -0.25f, 0.18f, -0.15f, 0.25f, 1.24f, 0.15f, 22, 24, 42, 255, packedLight, ov);
        // Crimson inner vest + gilded gold sash
        CardRenderUtil.renderBox(white, pose, -0.14f, 0.58f, 0.151f, 0.14f, 1.22f, 0.165f, 118, 28, 42, 255, packedLight, ov);
        CardRenderUtil.renderBox(white, pose, -0.26f, 0.62f, -0.16f, 0.26f, 0.70f, 0.17f, 217, 164, 65, 255, packedLight, ov);
        // Gold shoulder mantle
        CardRenderUtil.renderBox(white, pose, -0.29f, 1.06f, -0.18f, 0.29f, 1.27f, 0.18f, 217, 164, 65, 255, packedLight, ov);
        // Leather card satchel slung on hip
        CardRenderUtil.renderBox(white, pose, 0.25f, 0.42f, -0.14f, 0.36f, 0.72f, 0.12f, 108, 66, 34, 255, packedLight, ov);
        CardRenderUtil.renderBox(white, pose, 0.35f, 0.56f, -0.05f, 0.37f, 0.64f, 0.05f, 245, 208, 122, 255, packedLight, ov);
        // Sculpted head + eyes + golden monocle
        CardRenderUtil.renderBox(white, pose, -0.20f, 1.26f, -0.20f, 0.20f, 1.66f, 0.20f, 204, 156, 122, 255, packedLight, ov);
        CardRenderUtil.renderBox(white, pose, -0.13f, 1.44f, 0.201f, -0.06f, 1.50f, 0.215f, 28, 28, 38, 255, packedLight, ov);
        CardRenderUtil.renderBox(white, pose, 0.05f, 1.42f, 0.201f, 0.15f, 1.52f, 0.22f, 245, 208, 122, 255, CardRenderUtil.FULL_BRIGHT, ov);
        // Goatee / mustache
        CardRenderUtil.renderBox(white, pose, -0.12f, 1.32f, 0.201f, 0.12f, 1.38f, 0.225f, 52, 36, 26, 255, packedLight, ov);
        // Tall gilded velvet top-hat
        CardRenderUtil.renderBox(white, pose, -0.27f, 1.66f, -0.27f, 0.27f, 1.72f, 0.27f, 18, 20, 32, 255, packedLight, ov);
        CardRenderUtil.renderBox(white, pose, -0.18f, 1.72f, -0.18f, 0.18f, 2.02f, 0.18f, 24, 26, 42, 255, packedLight, ov);
        CardRenderUtil.renderBox(white, pose, -0.185f, 1.72f, -0.185f, 0.185f, 1.78f, 0.185f, 245, 208, 122, 255, packedLight, ov);
        // Arms + holding a floating glowing holographic showcase card!
        CardRenderUtil.renderBox(white, pose, -0.36f, 0.68f, -0.10f, -0.25f, 1.18f, 0.14f, 22, 24, 42, 255, packedLight, ov);
        CardRenderUtil.renderBox(white, pose, 0.25f, 0.68f, -0.10f, 0.36f, 1.18f, 0.14f, 22, 24, 42, 255, packedLight, ov);

        // Floating miniature foil card beside the merchant!
        CardDefinition showcase = ModCards.get("toaster");
        if (showcase != null) {
            pose.pushPose();
            pose.translate(-0.46f, 1.16f + (float) Math.sin(t * 2f) * 0.06f, 0.22f);
            pose.mulPose(Axis.YP.rotationDegrees(t * 32f));
            pose.scale(0.32f, 0.32f, 0.32f);
            CardRenderUtil.renderCard3D(pose, buffers, showcase, false, true, 0, CardRenderUtil.FULL_BRIGHT, ov, t);
            pose.popPose();
        }

        pose.popPose();
        super.render(entity, yaw, partialTick, pose, buffers, packedLight);
    }
}
