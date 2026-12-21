package com.fatgoats.tcg.client.render;

import com.fatgoats.tcg.data.CardDefinition;
import com.fatgoats.tcg.data.ModCards;
import com.fatgoats.tcg.entity.CardMerchantEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * Overhauled Royal Arcane TCG Dealer renderer for the Wandering Card Merchant!
 * Features articulated walking boots, flared velvet trench coat, swaying crimson cape,
 * collector's card backpack with peeking foil cards, dealer's crystal cane, monocle chain,
 * grand top-hat with tucked ace card & feather, and a floating 3-card holographic fan!
 */
public class CardMerchantRenderer extends EntityRenderer<CardMerchantEntity> {
    private static final ResourceLocation TEX = new ResourceLocation("fatgoats", "textures/entity/card_merchant.png");
    private final Font font;

    public CardMerchantRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.font = ctx.getFont();
    }

    @Override
    public ResourceLocation getTextureLocation(CardMerchantEntity entity) {
        return TEX;
    }

    @Override
    public void render(CardMerchantEntity entity, float yaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int packedLight) {
        float t = (entity.tickCount + partialTick) * 0.08f;
        float speed = Math.min(1f, (float) entity.getDeltaMovement().horizontalDistance() * 8f);
        float walk = Mth.sin(t * 7.5f) * 24f * speed;
        float bob = Mth.abs(Mth.sin(t * 7.5f)) * 0.03f * speed + Mth.sin(t * 1.8f) * 0.012f;
        float capeSway = 10f + 16f * speed + Mth.sin(t * 2.2f) * 6f;
        int ov = OverlayTexture.NO_OVERLAY;
        int fb = CardRenderUtil.FULL_BRIGHT;

        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-yaw));
        VertexConsumer vc = buffers.getBuffer(RenderType.entitySolid(CardRenderUtil.WHITE));

        // ── Articulated Walking Legs & Buckled Leather Boots ──
        for (int side : new int[]{-1, 1}) {
            pose.pushPose();
            pose.translate(side * 0.13f, 0.56f, 0f);
            pose.mulPose(Axis.XP.rotationDegrees(side * walk));
            // Trousers
            CardRenderUtil.renderBox(vc, pose, -0.09f, -0.36f, -0.10f, 0.09f, 0.02f, 0.10f, 28, 30, 48, 255, packedLight, ov);
            // Tall cuffed boot + toe + brass buckle
            CardRenderUtil.renderBox(vc, pose, -0.098f, -0.56f, -0.115f, 0.098f, -0.32f, 0.145f, 48, 30, 20, 255, packedLight, ov);
            CardRenderUtil.renderBox(vc, pose, -0.045f, -0.40f, 0.142f, 0.045f, -0.34f, 0.16f, 245, 204, 108, 255, packedLight, ov);
            pose.popPose();
        }

        // ── Flared Tailored Obsidian & Burgundy Collector's Trench Coat ──
        pose.pushPose();
        pose.translate(0f, bob, 0f);

        // Split lower coat-tails with gilded hem trim
        for (int side : new int[]{-1, 1}) {
            float x1 = side < 0 ? -0.28f : 0.02f;
            float x2 = side < 0 ? -0.02f : 0.28f;
            CardRenderUtil.renderBox(vc, pose, x1, 0.22f, -0.17f, x2, 0.64f, 0.16f, 24, 24, 44, 255, packedLight, ov);
            CardRenderUtil.renderBox(vc, pose, x1 - 0.005f, 0.21f, -0.175f, x2 + 0.005f, 0.26f, 0.165f, 235, 186, 86, 255, packedLight, ov);
        }
        // Main upper torso coat
        CardRenderUtil.renderBox(vc, pose, -0.26f, 0.62f, -0.16f, 0.26f, 1.26f, 0.16f, 24, 24, 44, 255, packedLight, ov);
        // Crimson satin inner vest + crisp white collar + emerald cravat jewel!
        CardRenderUtil.renderBox(vc, pose, -0.14f, 0.66f, 0.155f, 0.14f, 1.24f, 0.175f, 134, 26, 44, 255, packedLight, ov);
        CardRenderUtil.renderBox(vc, pose, -0.11f, 1.15f, 0.165f, 0.11f, 1.28f, 0.19f, 242, 238, 226, 255, packedLight, ov);
        CardRenderUtil.renderBox(vc, pose, -0.035f, 1.09f, 0.185f, 0.035f, 1.17f, 0.21f, 99, 243, 225, 255, fb, ov);
        // Gilded lapel trim + double-breasted brass buttons
        CardRenderUtil.renderBox(vc, pose, -0.175f, 0.66f, 0.16f, -0.13f, 1.25f, 0.182f, 245, 204, 108, 255, packedLight, ov);
        CardRenderUtil.renderBox(vc, pose, 0.13f, 0.66f, 0.16f, 0.175f, 1.25f, 0.182f, 245, 204, 108, 255, packedLight, ov);
        for (int i = 0; i < 3; i++) {
            float by = 0.78f + i * 0.11f;
            CardRenderUtil.renderBox(vc, pose, -0.09f, by, 0.172f, -0.055f, by + 0.035f, 0.192f, 255, 220, 120, 255, fb, ov);
            CardRenderUtil.renderBox(vc, pose, 0.055f, by, 0.172f, 0.09f, by + 0.035f, 0.192f, 255, 220, 120, 255, fb, ov);
        }
        // Ornate gilded waist sash & buckle
        CardRenderUtil.renderBox(vc, pose, -0.275f, 0.61f, -0.175f, 0.275f, 0.70f, 0.185f, 218, 168, 68, 255, packedLight, ov);
        CardRenderUtil.renderBox(vc, pose, -0.055f, 0.60f, 0.182f, 0.055f, 0.71f, 0.205f, 255, 232, 130, 255, fb, ov);
        // Sculpted gilded shoulder mantle / pauldrons
        CardRenderUtil.renderBox(vc, pose, -0.34f, 1.12f, -0.19f, 0.34f, 1.29f, 0.19f, 218, 168, 68, 255, packedLight, ov);
        CardRenderUtil.renderBox(vc, pose, -0.36f, 1.16f, -0.15f, -0.28f, 1.28f, 0.15f, 134, 26, 44, 255, packedLight, ov);
        CardRenderUtil.renderBox(vc, pose, 0.28f, 1.16f, -0.15f, 0.36f, 1.28f, 0.15f, 134, 26, 44, 255, packedLight, ov);

        // ── Swaying Royal Crimson Cape ──
        pose.pushPose();
        pose.translate(0f, 1.24f, -0.17f);
        pose.mulPose(Axis.XP.rotationDegrees(capeSway));
        CardRenderUtil.renderBox(vc, pose, -0.29f, -1.04f, -0.04f, 0.29f, 0.0f, 0.0f, 138, 24, 42, 255, packedLight, ov);
        CardRenderUtil.renderBox(vc, pose, -0.30f, -1.07f, -0.045f, 0.30f, -1.00f, 0.005f, 245, 204, 108, 255, packedLight, ov);
        pose.popPose();

        // ── Collector's Leather Card Backpack with Peeking Foil Cards! ──
        CardRenderUtil.renderBox(vc, pose, -0.22f, 0.72f, -0.34f, 0.22f, 1.18f, -0.16f, 104, 62, 30, 255, packedLight, ov);
        CardRenderUtil.renderBox(vc, pose, -0.23f, 0.86f, -0.35f, 0.23f, 0.94f, -0.15f, 245, 204, 108, 255, packedLight, ov);
        // 3 peeking colorful foil cards sticking out of top of pack!
        int[] peekCols = {0x62D6F5, 0xFFD966, 0xF08CE8};
        for (int i = 0; i < 3; i++) {
            pose.pushPose();
            pose.translate(-0.11f + i * 0.11f, 1.24f, -0.25f);
            pose.mulPose(Axis.ZP.rotationDegrees((i - 1) * 14f));
            int pc = peekCols[i];
            CardRenderUtil.renderBox(vc, pose, -0.06f, -0.06f, -0.01f, 0.06f, 0.12f, 0.01f,
                    (pc >> 16) & 255, (pc >> 8) & 255, pc & 255, 255, fb, ov);
            pose.popPose();
        }

        // ── Leather Card Satchel on Right Hip ──
        CardRenderUtil.renderBox(vc, pose, 0.25f, 0.42f, -0.14f, 0.38f, 0.72f, 0.14f, 108, 66, 34, 255, packedLight, ov);
        CardRenderUtil.renderBox(vc, pose, 0.365f, 0.56f, -0.05f, 0.39f, 0.64f, 0.05f, 255, 220, 120, 255, fb, ov);

        // ── Right Arm Holding Brass-and-Crystal Dealer's Cane! ──
        pose.pushPose();
        pose.translate(0.32f, 1.18f, 0f);
        pose.mulPose(Axis.XP.rotationDegrees(-18f + Mth.sin(t * 1.9f) * 6f - walk * 0.5f));
        CardRenderUtil.renderBox(vc, pose, -0.065f, -0.50f, -0.07f, 0.065f, 0.04f, 0.07f, 24, 24, 44, 255, packedLight, ov);
        CardRenderUtil.renderBox(vc, pose, -0.075f, -0.54f, -0.08f, 0.075f, -0.48f, 0.08f, 248, 200, 96, 255, packedLight, ov);
        CardRenderUtil.renderBox(vc, pose, -0.068f, -0.64f, -0.075f, 0.068f, -0.54f, 0.075f, 244, 240, 232, 255, packedLight, ov);
        // Ornate cane shaft + spinning crystal finial!
        CardRenderUtil.renderBox(vc, pose, -0.022f, -1.18f, 0.08f, 0.022f, -0.36f, 0.125f, 245, 204, 108, 255, packedLight, ov);
        pose.pushPose();
        pose.translate(0f, -0.28f, 0.102f);
        pose.mulPose(Axis.YP.rotationDegrees(t * 48f));
        pose.mulPose(Axis.XP.rotationDegrees(45f));
        pose.mulPose(Axis.ZP.rotationDegrees(45f));
        CardRenderUtil.renderBox(vc, pose, -0.06f, -0.06f, -0.06f, 0.06f, 0.06f, 0.06f, 99, 243, 225, 255, fb, ov);
        pose.popPose();
        pose.popPose();

        // ── Left Arm Gesturing Toward Floating 3-Card Holographic Fan! ──
        pose.pushPose();
        pose.translate(-0.32f, 1.18f, 0f);
        pose.mulPose(Axis.XP.rotationDegrees(-28f + Mth.sin(t * 2.1f) * 8f + walk * 0.4f));
        pose.mulPose(Axis.ZP.rotationDegrees(10f));
        CardRenderUtil.renderBox(vc, pose, -0.065f, -0.48f, -0.07f, 0.065f, 0.04f, 0.07f, 24, 24, 44, 255, packedLight, ov);
        CardRenderUtil.renderBox(vc, pose, -0.075f, -0.52f, -0.08f, 0.075f, -0.46f, 0.08f, 248, 200, 96, 255, packedLight, ov);
        CardRenderUtil.renderBox(vc, pose, -0.068f, -0.62f, -0.075f, 0.068f, -0.52f, 0.075f, 244, 240, 232, 255, packedLight, ov);
        pose.popPose();

        // ── Sculpted Head, Expressive Eyes, Glowing Monocle + Chain & Grand Top Hat! ──
        pose.pushPose();
        pose.translate(0f, 1.28f, 0f);
        pose.mulPose(Axis.YP.rotationDegrees(Mth.sin(t * 0.75f) * 14f));
        pose.mulPose(Axis.XP.rotationDegrees(Mth.sin(t * 1.6f) * 4f));
        pose.translate(0f, -1.28f, 0f);

        CardRenderUtil.renderBox(vc, pose, -0.21f, 1.28f, -0.21f, 0.21f, 1.68f, 0.21f, 214, 166, 130, 255, packedLight, ov);
        // Dark sculpted side hair/sideburns
        CardRenderUtil.renderBox(vc, pose, -0.22f, 1.44f, -0.22f, 0.22f, 1.68f, -0.10f, 44, 30, 22, 255, packedLight, ov);
        CardRenderUtil.renderBox(vc, pose, -0.22f, 1.40f, -0.12f, -0.19f, 1.64f, 0.08f, 44, 30, 22, 255, packedLight, ov);
        CardRenderUtil.renderBox(vc, pose, 0.19f, 1.40f, -0.12f, 0.22f, 1.64f, 0.08f, 44, 30, 22, 255, packedLight, ov);
        // Left eye + white glint + brow
        CardRenderUtil.renderBox(vc, pose, -0.14f, 1.46f, 0.211f, -0.06f, 1.52f, 0.225f, 24, 24, 36, 255, packedLight, ov);
        CardRenderUtil.renderBox(vc, pose, -0.12f, 1.49f, 0.222f, -0.095f, 1.515f, 0.23f, 255, 255, 255, 255, fb, ov);
        CardRenderUtil.renderBox(vc, pose, -0.15f, 1.54f, 0.212f, -0.05f, 1.565f, 0.228f, 44, 30, 22, 255, packedLight, ov);
        // Glowing golden monocle + cyan crystal lens + dangling gold chain!
        CardRenderUtil.renderBox(vc, pose, 0.045f, 1.43f, 0.211f, 0.16f, 1.545f, 0.232f, 255, 218, 112, 255, fb, ov);
        CardRenderUtil.renderBox(vc, pose, 0.062f, 1.448f, 0.228f, 0.142f, 1.526f, 0.238f, 99, 243, 225, 255, fb, ov);
        CardRenderUtil.renderBox(vc, pose, 0.15f, 1.28f, 0.215f, 0.168f, 1.43f, 0.228f, 245, 204, 108, 255, fb, ov);
        // Styled mustache & pointed goatee
        CardRenderUtil.renderBox(vc, pose, -0.14f, 1.35f, 0.211f, 0.14f, 1.40f, 0.238f, 48, 32, 22, 255, packedLight, ov);
        CardRenderUtil.renderBox(vc, pose, -0.06f, 1.28f, 0.211f, 0.06f, 1.35f, 0.232f, 48, 32, 22, 255, packedLight, ov);

        // Tall gilded velvet top-hat + band + tucked Ace card + aqua plume feather!
        CardRenderUtil.renderBox(vc, pose, -0.30f, 1.67f, -0.30f, 0.30f, 1.73f, 0.30f, 18, 18, 34, 255, packedLight, ov);
        CardRenderUtil.renderBox(vc, pose, -0.20f, 1.73f, -0.20f, 0.20f, 2.08f, 0.20f, 24, 24, 46, 255, packedLight, ov);
        CardRenderUtil.renderBox(vc, pose, -0.208f, 1.73f, -0.208f, 0.208f, 1.81f, 0.208f, 248, 206, 108, 255, fb, ov);
        // Tucked miniature golden card on right side of hatband
        pose.pushPose();
        pose.translate(0.18f, 1.90f, 0.06f);
        pose.mulPose(Axis.ZP.rotationDegrees(-18f));
        CardRenderUtil.renderBox(vc, pose, -0.01f, -0.10f, -0.07f, 0.02f, 0.10f, 0.07f, 255, 246, 220, 255, fb, ov);
        CardRenderUtil.renderBox(vc, pose, 0.015f, -0.04f, -0.03f, 0.025f, 0.04f, 0.03f, 218, 42, 58, 255, fb, ov);
        pose.popPose();
        // Glowing aqua plume feather!
        pose.pushPose();
        pose.translate(-0.18f, 1.86f, -0.04f);
        pose.mulPose(Axis.ZP.rotationDegrees(26f + Mth.sin(t * 2.5f) * 5f));
        CardRenderUtil.renderBox(vc, pose, -0.025f, 0f, -0.04f, 0.025f, 0.34f, 0.04f, 99, 243, 225, 255, fb, ov);
        pose.popPose();
        pose.popPose(); // end head

        // ── Floating 3-Card Holographic Foil Fan beside left hand! ──
        if (!ModCards.ALL.isEmpty()) {
            int baseIdx = Math.floorMod(entity.tickCount / 100 + entity.getId(), ModCards.ALL.size());
            pose.pushPose();
            pose.translate(-0.56f, 1.24f + Mth.sin(t * 2.0f) * 0.06f, 0.28f);
            pose.mulPose(Axis.YP.rotationDegrees(t * 22f));
            for (int i = -1; i <= 1; i++) {
                CardDefinition card = ModCards.ALL.get((baseIdx + i + ModCards.ALL.size()) % ModCards.ALL.size());
                pose.pushPose();
                pose.translate(i * 0.16f, (i == 0 ? 0.06f : 0f), Math.abs(i) * -0.04f);
                pose.mulPose(Axis.ZP.rotationDegrees(-i * 18f));
                pose.scale(0.24f, 0.24f, 0.24f);
                CardRenderUtil.renderCard3D(pose, buffers, card, false, true, i == 0 ? 10 : 0, fb, ov, t);
                pose.popPose();
            }
            pose.popPose();
        }

        pose.popPose(); // end bob

        // Floating crisp Merchant nameplate when close!
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && entity.distanceToSqr(mc.player) < 196.0) {
            pose.pushPose();
            pose.translate(0f, 2.38f, 0f);
            pose.mulPose(Axis.YP.rotationDegrees(-mc.player.getYRot() + yaw + 180f));
            ArcadeRenderHelpers.drawPlaque(font, pose, buffers, "✦ CARD MERCHANT ✦", 0f, 0f, 0f, 0.0115f, 0xFFFFD966, 0xEE120E1E);
            pose.popPose();
        }

        pose.popPose();
        super.render(entity, yaw, partialTick, pose, buffers, packedLight);
    }
}
