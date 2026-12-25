package com.fatgoats.tcg.client.render;

import com.fatgoats.tcg.block.CardDisplayBlock;
import com.fatgoats.tcg.block.CardDisplayBlockEntity;
import com.fatgoats.tcg.block.DisplayType;
import com.fatgoats.tcg.data.CardDefinition;
import com.fatgoats.tcg.data.CardHelper;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

public class CardDisplayBlockEntityRenderer implements BlockEntityRenderer<CardDisplayBlockEntity> {

    public CardDisplayBlockEntityRenderer(BlockEntityRendererProvider.Context ctx) {}

    @Override
    public void render(CardDisplayBlockEntity be, float partialTick, PoseStack pose, MultiBufferSource buffers, int packedLight, int packedOverlay) {
        BlockState state = be.getBlockState();
        Direction facing = state.hasProperty(CardDisplayBlock.FACING) ? state.getValue(CardDisplayBlock.FACING) : Direction.NORTH;
        boolean lit = state.hasProperty(CardDisplayBlock.LIT) && state.getValue(CardDisplayBlock.LIT);
        DisplayType type = be.getDisplayType();
        float timeSec = com.fatgoats.tcg.client.screen.VaultTheme.seconds();
        int cardLight = lit ? CardRenderUtil.FULL_BRIGHT : packedLight;

        pose.pushPose();
        pose.translate(0.5f, 0.0f, 0.5f);
        float yRot = switch (facing) {
            case SOUTH -> 0f;
            case WEST -> 90f;
            case NORTH -> 180f;
            case EAST -> 270f;
            default -> 0f;
        };
        pose.mulPose(Axis.YP.rotationDegrees(-yRot));

        switch (type) {
            case STAND -> renderStand(be, pose, buffers, packedLight, cardLight, packedOverlay, lit, timeSec);
            case WALL -> renderWall(be, pose, buffers, packedLight, cardLight, packedOverlay, lit, timeSec);
            case GLASS_CASE -> renderGlassCase(be, pose, buffers, packedLight, cardLight, packedOverlay, lit, timeSec);
            case HOLOGRAM -> renderHologram(be, pose, buffers, packedLight, cardLight, packedOverlay, lit, timeSec);
            case SLAB_STAND -> renderSlabStand(be, pose, buffers, packedLight, cardLight, packedOverlay, lit, timeSec);
            case MULTI_CASE -> renderMultiCase(be, pose, buffers, packedLight, cardLight, packedOverlay, lit, timeSec);
            case BINDER -> renderOpenBinder(be, pose, buffers, packedLight, cardLight, packedOverlay, lit, timeSec);
            case HALL_OF_FAME -> renderHallOfFame(be, pose, buffers, packedLight, cardLight, packedOverlay, lit, timeSec);
        }

        // Custom glowing aura ring at base when configured in Display Studio!
        int aura = be.getAuraColor();
        if (aura > 0) {
            int rgb = CardDisplayBlockEntity.auraRgb(aura, timeSec);
            int ar = (rgb >> 16) & 0xFF;
            int ag = (rgb >> 8) & 0xFF;
            int ab = rgb & 0xFF;
            VertexConsumer avc = buffers.getBuffer(RenderType.entityTranslucent(CardRenderUtil.WHITE));
            pose.pushPose();
            // Stagger glints across adjacent exhibits, even in a long row.
            float phase = (be.getBlockPos().asLong() & 255)*.03125f;
            for(int i=0;i<6;i++) {
                float u = (timeSec*.33f+phase+i/6f)%1f;
                double angle = timeSec*1.6+phase+i*Math.PI/3;
                float x = (float)Math.cos(angle)*.40f;
                float z = (float)Math.sin(angle)*.40f;
                float y = .08f+u*.83f;
                float size = .017f*(float)Math.sin(u*Math.PI);
                CardRenderUtil.renderBox(avc,pose,x-size,y-size*2,z-size,x+size,y+size*2,z+size,
                        ar,ag,ab,185,CardRenderUtil.FULL_BRIGHT,OverlayTexture.NO_OVERLAY);
            }
            pose.translate(0f, 0.03f, 0f);
            pose.mulPose(Axis.YP.rotationDegrees(timeSec * 45f));
            CardRenderUtil.renderBox(avc, pose, -0.46f, 0f, -0.46f, 0.46f, 0.025f, -0.41f, ar, ag, ab, 175, CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            CardRenderUtil.renderBox(avc, pose, -0.46f, 0f, 0.41f, 0.46f, 0.025f, 0.46f, ar, ag, ab, 175, CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            CardRenderUtil.renderBox(avc, pose, -0.46f, 0f, -0.41f, -0.41f, 0.025f, 0.41f, ar, ag, ab, 175, CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            CardRenderUtil.renderBox(avc, pose, 0.41f, 0f, -0.41f, 0.46f, 0.025f, 0.41f, ar, ag, ab, 175, CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }

        // Optional crisp floating nameplate above the display!
        if (be.isShowLabel()) {
            ItemStack main = be.getCard(0);
            if (!CardHelper.isCard(main)) {
                for (int i = 1; i < 4; i++) {
                    if (CardHelper.isCard(be.getCard(i))) { main = be.getCard(i); break; }
                }
            }
            if (CardHelper.isCard(main)) {
                CardDefinition def = CardHelper.getDef(main);
                int grade = CardHelper.getGrade(main);
                String txt = def.name() + (grade > 0 ? " • PSA " + grade : "");
                Font font = Minecraft.getInstance().font;
                pose.pushPose();
                pose.translate(0f, 1.24f + (float) Math.sin(timeSec * 2.5f) * 0.025f, 0f);
                pose.scale(0.014f, -0.014f, 0.014f);
                font.drawInBatch(txt, -font.width(txt) / 2f, 0f, 0xFF000000 | def.rarity().rgb, true,
                        pose.last().pose(), buffers, Font.DisplayMode.NORMAL, 0x88080A12, CardRenderUtil.FULL_BRIGHT);
                pose.popPose();
            }
        }

        pose.popPose();
    }

    private float computeSpin(CardDisplayBlockEntity be, float t, float defaultDeg) {
        return switch (be.getSpinMode()) {
            case 1 -> (float) Math.sin(t * 1.1f) * 20f;
            case 2 -> t * 48f;
            case 3 -> t * 145f;
            default -> defaultDeg;
        };
    }

    private float computeBob(CardDisplayBlockEntity be, float t, float baseBob) {
        return be.isBobbing() ? ((float) Math.sin(t * 2.2f) * 0.085f + 0.06f) : baseBob + (float) Math.sin(t * 1.6f) * 0.018f;
    }

    private void renderStand(CardDisplayBlockEntity be, PoseStack pose, MultiBufferSource buffers, int light, int cardLight, int overlay, boolean lit, float t) {
        VertexConsumer walnut = buffers.getBuffer(RenderType.entitySolid(CardRenderUtil.WALNUT));
        VertexConsumer brass = buffers.getBuffer(RenderType.entitySolid(CardRenderUtil.BRASS));

        // Tiered walnut pedestal with brass inlay frame
        CardRenderUtil.renderBox(walnut, pose, -0.36f, 0.0f, -0.24f, 0.36f, 0.07f, 0.24f, 255, 255, 255, 255, light, overlay);
        CardRenderUtil.renderBox(walnut, pose, -0.31f, 0.07f, -0.18f, 0.31f, 0.11f, 0.18f, 255, 255, 255, 255, light, overlay);
        CardRenderUtil.renderBox(brass, pose, -0.33f, 0.11f, 0.13f, 0.33f, 0.145f, 0.19f, 255, 255, 255, 255, light, overlay);
        // Brass corner studs
        CardRenderUtil.renderBox(brass, pose, -0.36f, 0.0f, 0.21f, -0.31f, 0.075f, 0.245f, 255, 255, 255, 255, light, overlay);
        CardRenderUtil.renderBox(brass, pose, 0.31f, 0.0f, 0.21f, 0.36f, 0.075f, 0.245f, 255, 255, 255, 255, light, overlay);
        // Rear support easel
        pose.pushPose();
        pose.translate(0.0f, 0.44f, -0.10f);
        pose.mulPose(Axis.XP.rotationDegrees(-18f));
        CardRenderUtil.renderBox(walnut, pose, -0.11f, -0.38f, -0.025f, 0.11f, 0.30f, 0.025f, 255, 255, 255, 255, light, overlay);
        pose.popPose();

        if (lit) {
            VertexConsumer white = buffers.getBuffer(RenderType.entitySolid(CardRenderUtil.WHITE));
            CardRenderUtil.renderBox(white, pose, -0.26f, 0.111f, 0.11f, 0.26f, 0.125f, 0.14f, 255, 224, 150, 255, CardRenderUtil.FULL_BRIGHT, overlay);
        }

        ItemStack card = be.getCard(0);
        if (CardHelper.isCard(card)) {
            pose.pushPose();
            pose.translate(0.0f, 0.49f + computeBob(be, t, 0f), 0.04f);
            pose.mulPose(Axis.YP.rotationDegrees(computeSpin(be, t, 0f)));
            pose.mulPose(Axis.XP.rotationDegrees(be.getSpinMode() >= 2 ? 0f : -14f));
            pose.scale(0.74f, 0.74f, 0.74f);
            CardRenderUtil.renderCard3D(pose, buffers, CardHelper.getDef(card), CardHelper.isFlipped(card), CardHelper.isFoil(card), CardHelper.getGrade(card), cardLight, overlay, t);
            pose.popPose();
        }
    }

    private void renderWall(CardDisplayBlockEntity be, PoseStack pose, MultiBufferSource buffers, int light, int cardLight, int overlay, boolean lit, float t) {
        VertexConsumer oak = buffers.getBuffer(RenderType.entitySolid(CardRenderUtil.DARK_OAK));
        VertexConsumer brass = buffers.getBuffer(RenderType.entitySolid(CardRenderUtil.BRASS));

        // Framed gallery plaque with matte inner border & brass corners
        CardRenderUtil.renderBox(oak, pose, -0.40f, 0.06f, -0.50f, 0.40f, 0.98f, -0.42f, 255, 255, 255, 255, light, overlay);
        CardRenderUtil.renderBox(brass, pose, -0.40f, 0.93f, -0.43f, 0.40f, 0.98f, -0.40f, 255, 255, 255, 255, light, overlay);
        CardRenderUtil.renderBox(brass, pose, -0.40f, 0.06f, -0.43f, 0.40f, 0.11f, -0.40f, 255, 255, 255, 255, light, overlay);
        CardRenderUtil.renderBox(brass, pose, -0.40f, 0.11f, -0.43f, -0.35f, 0.93f, -0.405f, 255, 255, 255, 255, light, overlay);
        CardRenderUtil.renderBox(brass, pose, 0.35f, 0.11f, -0.43f, 0.40f, 0.93f, -0.405f, 255, 255, 255, 255, light, overlay);

        if (lit) {
            VertexConsumer white = buffers.getBuffer(RenderType.entitySolid(CardRenderUtil.WHITE));
            CardRenderUtil.renderBox(white, pose, -0.26f, 0.93f, -0.39f, 0.26f, 0.97f, -0.33f, 255, 232, 168, 255, CardRenderUtil.FULL_BRIGHT, overlay);
        }

        ItemStack card = be.getCard(0);
        if (CardHelper.isCard(card)) {
            pose.pushPose();
            pose.translate(0.0f, 0.52f + computeBob(be, t, 0f), -0.38f);
            pose.mulPose(Axis.YP.rotationDegrees(computeSpin(be, t, 0f)));
            pose.scale(0.72f, 0.72f, 0.72f);
            CardRenderUtil.renderCard3D(pose, buffers, CardHelper.getDef(card), CardHelper.isFlipped(card), CardHelper.isFoil(card), CardHelper.getGrade(card), cardLight, overlay, t);
            pose.popPose();
        }
    }

    private void renderGlassCase(CardDisplayBlockEntity be, PoseStack pose, MultiBufferSource buffers, int light, int cardLight, int overlay, boolean lit, float t) {
        VertexConsumer obs = buffers.getBuffer(RenderType.entitySolid(CardRenderUtil.OBSIDIAN_GOLD));
        VertexConsumer brass = buffers.getBuffer(RenderType.entitySolid(CardRenderUtil.BRASS));

        // Layered obsidian-gold museum plinth + top crown finial
        CardRenderUtil.renderBox(obs, pose, -0.39f, 0.0f, -0.39f, 0.39f, 0.15f, 0.39f, 255, 255, 255, 255, light, overlay);
        CardRenderUtil.renderBox(brass, pose, -0.36f, 0.15f, -0.36f, 0.36f, 0.19f, 0.36f, 255, 255, 255, 255, light, overlay);
        CardRenderUtil.renderBox(brass, pose, -0.37f, 0.94f, -0.37f, 0.37f, 0.99f, 0.37f, 255, 255, 255, 255, light, overlay);
        CardRenderUtil.renderBox(brass, pose, -0.10f, 0.99f, -0.10f, 0.10f, 1.04f, 0.10f, 255, 255, 255, 255, light, overlay);
        // 4 brass corner vertical pillars!
        float p = 0.33f;
        CardRenderUtil.renderBox(brass, pose, -p - 0.025f, 0.19f, -p - 0.025f, -p + 0.015f, 0.94f, -p + 0.015f, 255, 255, 255, 255, light, overlay);
        CardRenderUtil.renderBox(brass, pose, p - 0.015f, 0.19f, -p - 0.025f, p + 0.025f, 0.94f, -p + 0.015f, 255, 255, 255, 255, light, overlay);
        CardRenderUtil.renderBox(brass, pose, -p - 0.025f, 0.19f, p - 0.015f, -p + 0.015f, 0.94f, p + 0.025f, 255, 255, 255, 255, light, overlay);
        CardRenderUtil.renderBox(brass, pose, p - 0.015f, 0.19f, p - 0.015f, p + 0.025f, 0.94f, p + 0.025f, 255, 255, 255, 255, light, overlay);

        ItemStack card = be.getCard(0);
        if (CardHelper.isCard(card)) {
            pose.pushPose();
            float bob = computeBob(be, t, (float) Math.sin(t * 2.2f) * 0.025f);
            pose.translate(0.0f, 0.56f + bob, 0.0f);
            pose.mulPose(Axis.YP.rotationDegrees(computeSpin(be, t, (float) Math.sin(t * 0.7f) * 14f)));
            pose.scale(0.56f, 0.56f, 0.56f);
            CardRenderUtil.renderCard3D(pose, buffers, CardHelper.getDef(card), CardHelper.isFlipped(card), CardHelper.isFoil(card), CardHelper.getGrade(card), cardLight, overlay, t);
            pose.popPose();
        }

        VertexConsumer glass = buffers.getBuffer(RenderType.entityTranslucent(CardRenderUtil.GLASS));
        CardRenderUtil.renderBox(glass, pose, -0.34f, 0.19f, -0.34f, 0.34f, 0.94f, 0.34f, 210, 238, 255, 68, light, OverlayTexture.NO_OVERLAY);
    }

    private void renderHologram(CardDisplayBlockEntity be, PoseStack pose, MultiBufferSource buffers, int light, int cardLight, int overlay, boolean lit, float t) {
        VertexConsumer pad = buffers.getBuffer(RenderType.entitySolid(CardRenderUtil.HOLO_PAD));
        VertexConsumer brass = buffers.getBuffer(RenderType.entitySolid(CardRenderUtil.BRASS));
        // Upgraded metallic emitter base + 4 projector nodes
        CardRenderUtil.renderBox(pad, pose, -0.40f, 0.0f, -0.40f, 0.40f, 0.10f, 0.40f, 255, 255, 255, 255, CardRenderUtil.FULL_BRIGHT, overlay);
        CardRenderUtil.renderBox(brass, pose, -0.32f, 0.10f, -0.32f, 0.32f, 0.14f, 0.32f, 255, 255, 255, 255, CardRenderUtil.FULL_BRIGHT, overlay);

        int auraCol = be.getAuraColor() > 0 ? CardDisplayBlockEntity.auraRgb(be.getAuraColor(), t) : 0x52DCFF;
        int ar = (auraCol >> 16) & 0xFF;
        int ag = (auraCol >> 8) & 0xFF;
        int ab = auraCol & 0xFF;

        ItemStack card = be.getCard(0);
        if (CardHelper.isCard(card)) {
            pose.pushPose();
            float bob = computeBob(be, t, (float) Math.sin(t * 2.6f) * 0.038f);
            pose.translate(0.0f, 0.62f + bob, 0.0f);
            pose.mulPose(Axis.YP.rotationDegrees(computeSpin(be, t, t * 38f)));
            pose.scale(0.58f, 0.58f, 0.58f);
            CardRenderUtil.renderCard3D(pose, buffers, CardHelper.getDef(card), CardHelper.isFlipped(card), true, CardHelper.getGrade(card), CardRenderUtil.FULL_BRIGHT, overlay, t);
            pose.popPose();

            VertexConsumer beam = buffers.getBuffer(RenderType.entityTranslucent(CardRenderUtil.WHITE));
            // 4 vertical projection corner beams!
            float b = 0.27f;
            CardRenderUtil.renderBox(beam, pose, -b, 0.14f, -b, -b + 0.025f, 0.96f, -b + 0.025f, ar, ag, ab, 95, CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            CardRenderUtil.renderBox(beam, pose, b - 0.025f, 0.14f, -b, b, 0.96f, -b + 0.025f, ar, ag, ab, 95, CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            CardRenderUtil.renderBox(beam, pose, -b, 0.14f, b - 0.025f, -b + 0.025f, 0.96f, b, ar, ag, ab, 95, CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            CardRenderUtil.renderBox(beam, pose, b - 0.025f, 0.14f, b - 0.025f, b, 0.96f, b, ar, ag, ab, 95, CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            // Dual counter-scrolling scan rings!
            float ry1 = 0.16f + ((t * 0.45f) % 0.78f);
            float ry2 = 0.94f - ((t * 0.35f) % 0.78f);
            CardRenderUtil.renderBox(beam, pose, -0.31f, ry1, -0.31f, 0.31f, ry1 + 0.02f, 0.31f, ar, ag, ab, 105, CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            CardRenderUtil.renderBox(beam, pose, -0.26f, ry2, -0.26f, 0.26f, ry2 + 0.015f, 0.26f, 255, 224, 140, 85, CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        }
    }

    private void renderSlabStand(CardDisplayBlockEntity be, PoseStack pose, MultiBufferSource buffers, int light, int cardLight, int overlay, boolean lit, float t) {
        VertexConsumer obs = buffers.getBuffer(RenderType.entitySolid(CardRenderUtil.OBSIDIAN_GOLD));
        VertexConsumer brass = buffers.getBuffer(RenderType.entitySolid(CardRenderUtil.BRASS));
        CardRenderUtil.renderBox(obs, pose, -0.36f, 0.0f, -0.20f, 0.36f, 0.10f, 0.20f, 255, 255, 255, 255, light, overlay);
        CardRenderUtil.renderBox(brass, pose, -0.32f, 0.10f, 0.05f, 0.32f, 0.16f, 0.13f, 255, 255, 255, 255, light, overlay);
        // Side brass arms
        CardRenderUtil.renderBox(brass, pose, -0.34f, 0.10f, -0.05f, -0.29f, 0.22f, 0.05f, 255, 255, 255, 255, light, overlay);
        CardRenderUtil.renderBox(brass, pose, 0.29f, 0.10f, -0.05f, 0.34f, 0.22f, 0.05f, 255, 255, 255, 255, light, overlay);

        ItemStack card = be.getCard(0);
        if (CardHelper.isCard(card)) {
            int grade = CardHelper.getGrade(card);
            pose.pushPose();
            pose.translate(0.0f, 0.52f + computeBob(be, t, 0f), 0.02f);
            pose.mulPose(Axis.YP.rotationDegrees(computeSpin(be, t, 0f)));
            pose.mulPose(Axis.XP.rotationDegrees(be.getSpinMode() >= 2 ? 0f : -6f));
            pose.scale(0.66f, 0.66f, 0.66f);
            CardRenderUtil.renderCard3D(pose, buffers, CardHelper.getDef(card), CardHelper.isFlipped(card), CardHelper.isFoil(card), grade, cardLight, overlay, t);
            pose.popPose();
        }
    }

    private void renderMultiCase(CardDisplayBlockEntity be, PoseStack pose, MultiBufferSource buffers, int light, int cardLight, int overlay, boolean lit, float t) {
        VertexConsumer obs = buffers.getBuffer(RenderType.entitySolid(CardRenderUtil.OBSIDIAN_GOLD));
        VertexConsumer brass = buffers.getBuffer(RenderType.entitySolid(CardRenderUtil.BRASS));
        CardRenderUtil.renderBox(obs, pose, -0.48f, 0.0f, -0.24f, 0.48f, 0.10f, 0.24f, 255, 255, 255, 255, light, overlay);
        CardRenderUtil.renderBox(brass, pose, -0.48f, 0.94f, -0.24f, 0.48f, 0.99f, 0.24f, 255, 255, 255, 255, light, overlay);
        // Back velvet panel + side brass pillars + mid shelf bar
        CardRenderUtil.renderBox(obs, pose, -0.45f, 0.10f, -0.20f, 0.45f, 0.94f, -0.15f, 255, 255, 255, 255, light, overlay);
        CardRenderUtil.renderBox(brass, pose, -0.47f, 0.10f, 0.18f, -0.42f, 0.94f, 0.23f, 255, 255, 255, 255, light, overlay);
        CardRenderUtil.renderBox(brass, pose, 0.42f, 0.10f, 0.18f, 0.47f, 0.94f, 0.23f, 255, 255, 255, 255, light, overlay);
        CardRenderUtil.renderBox(brass, pose, -0.42f, 0.51f, -0.15f, 0.42f, 0.54f, 0.02f, 255, 255, 255, 255, light, overlay);

        float[][] slotPos = {
                {-0.21f, 0.74f}, {0.21f, 0.74f},
                {-0.21f, 0.31f}, {0.21f, 0.31f}
        };
        for (int i = 0; i < 4; i++) {
            ItemStack card = be.getCard(i);
            if (!CardHelper.isCard(card)) continue;
            pose.pushPose();
            pose.translate(slotPos[i][0], slotPos[i][1] + computeBob(be, t + i * 0.7f, 0f) * 0.35f, -0.04f);
            pose.mulPose(Axis.YP.rotationDegrees(computeSpin(be, t, 0f)));
            pose.scale(0.36f, 0.36f, 0.36f);
            CardRenderUtil.renderCard3D(pose, buffers, CardHelper.getDef(card), CardHelper.isFlipped(card), CardHelper.isFoil(card), CardHelper.getGrade(card), cardLight, overlay, t);
            pose.popPose();
        }

        VertexConsumer glass = buffers.getBuffer(RenderType.entityTranslucent(CardRenderUtil.GLASS));
        CardRenderUtil.renderBox(glass, pose, -0.44f, 0.10f, -0.14f, 0.44f, 0.94f, 0.20f, 210, 238, 255, 58, light, OverlayTexture.NO_OVERLAY);
    }

    private void renderOpenBinder(CardDisplayBlockEntity be, PoseStack pose, MultiBufferSource buffers, int light, int cardLight, int overlay, boolean lit, float t) {
        VertexConsumer oak = buffers.getBuffer(RenderType.entitySolid(CardRenderUtil.DARK_OAK));
        VertexConsumer brass = buffers.getBuffer(RenderType.entitySolid(CardRenderUtil.BRASS));
        VertexConsumer pages = buffers.getBuffer(RenderType.entitySolid(CardRenderUtil.WHITE));

        CardRenderUtil.renderBox(oak, pose, -0.42f, 0.0f, -0.26f, 0.42f, 0.09f, 0.26f, 255, 255, 255, 255, light, overlay);
        CardRenderUtil.renderBox(brass, pose, -0.43f, 0.08f, -0.27f, 0.43f, 0.10f, 0.27f, 255, 255, 255, 255, light, overlay);

        pose.pushPose();
        pose.translate(0.0f, 0.24f, 0.0f);
        pose.mulPose(Axis.XP.rotationDegrees(-42f));
        CardRenderUtil.renderBox(oak, pose, -0.47f, -0.35f, -0.04f, 0.47f, 0.35f, 0.0f, 255, 255, 255, 255, light, overlay);
        // Brass spine rings!
        CardRenderUtil.renderBox(brass, pose, -0.018f, -0.32f, 0.0f, 0.018f, 0.32f, 0.03f, 255, 255, 255, 255, light, overlay);
        CardRenderUtil.renderBox(pages, pose, -0.44f, -0.32f, 0.0f, -0.02f, 0.32f, 0.016f, 24, 26, 38, 255, light, overlay);
        CardRenderUtil.renderBox(pages, pose, 0.02f, -0.32f, 0.0f, 0.44f, 0.32f, 0.016f, 24, 26, 38, 255, light, overlay);

        float[][] slotPos = {
                {-0.22f, 0.15f}, {-0.22f, -0.15f},
                {0.22f, 0.15f}, {0.22f, -0.15f}
        };
        for (int i = 0; i < 4; i++) {
            ItemStack card = be.getCard(i);
            if (!CardHelper.isCard(card)) continue;
            pose.pushPose();
            pose.translate(slotPos[i][0], slotPos[i][1], 0.034f + (be.isBobbing() ? (float) Math.sin(t * 2.5f + i) * 0.025f : 0f));
            pose.mulPose(Axis.YP.rotationDegrees(computeSpin(be, t, 0f)));
            pose.scale(0.28f, 0.28f, 0.28f);
            CardRenderUtil.renderCard3D(pose, buffers, CardHelper.getDef(card), CardHelper.isFlipped(card), CardHelper.isFoil(card), CardHelper.getGrade(card), cardLight, overlay, t);
            pose.popPose();
        }
        pose.popPose();
    }

    /** #11 Hall of Fame Trophy Case — Towering obsidian-gold pedestal + sky-reaching beacon beam! */
    private void renderHallOfFame(CardDisplayBlockEntity be, PoseStack pose, MultiBufferSource buffers, int light, int cardLight, int overlay, boolean lit, float t) {
        VertexConsumer obs = buffers.getBuffer(RenderType.entitySolid(CardRenderUtil.OBSIDIAN_GOLD));
        VertexConsumer brass = buffers.getBuffer(RenderType.entitySolid(CardRenderUtil.BRASS));
        CardRenderUtil.renderBox(obs, pose, -0.45f, 0.0f, -0.45f, 0.45f, 0.16f, 0.45f, 255, 255, 255, 255, CardRenderUtil.FULL_BRIGHT, overlay);
        CardRenderUtil.renderBox(brass, pose, -0.38f, 0.16f, -0.38f, 0.38f, 0.24f, 0.38f, 255, 255, 255, 255, CardRenderUtil.FULL_BRIGHT, overlay);
        CardRenderUtil.renderBox(brass, pose, -0.42f, 0.96f, -0.42f, 0.42f, 1.02f, 0.42f, 255, 255, 255, 255, CardRenderUtil.FULL_BRIGHT, overlay);

        ItemStack card = be.getCard(0);
        if (CardHelper.isCard(card)) {
            CardDefinition def = CardHelper.getDef(card);
            pose.pushPose();
            pose.translate(0.0f, 0.66f + (float) Math.sin(t * 2.2f) * 0.06f, 0.0f);
            pose.mulPose(Axis.YP.rotationDegrees(computeSpin(be, t, t * 32f)));
            pose.scale(0.66f, 0.66f, 0.66f);
            CardRenderUtil.renderCard3D(pose, buffers, def, CardHelper.isFlipped(card), true, CardHelper.getGrade(card), CardRenderUtil.FULL_BRIGHT, overlay, t);
            pose.popPose();

            // Sky-reaching vertical beacon pillar!
            VertexConsumer beam = buffers.getBuffer(RenderType.entityTranslucent(CardRenderUtil.WHITE));
            int rgb = be.getAuraColor() > 0 ? CardDisplayBlockEntity.auraRgb(be.getAuraColor(), t) : 0xFFE07A;
            int ar = (rgb >> 16) & 0xFF, ag = (rgb >> 8) & 0xFF, ab = rgb & 0xFF;
            CardRenderUtil.renderBox(beam, pose, -0.14f, 0.24f, -0.14f, 0.14f, 32.0f, 0.14f, ar, ag, ab, 48, CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            CardRenderUtil.renderBox(beam, pose, -0.26f, 0.24f, -0.26f, 0.26f, 12.0f, 0.26f, ar, ag, ab, 24, CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);

            // Floating gold title
            Font font = Minecraft.getInstance().font;
            pose.pushPose();
            pose.translate(0f, 1.48f + (float) Math.sin(t * 2.0f) * 0.03f, 0f);
            pose.scale(0.020f, -0.020f, 0.020f);
            String title = "★ HALL OF FAME ★";
            font.drawInBatch(title, -font.width(title) / 2f, 0f, 0xFFFFE57F, true, pose.last().pose(), buffers, Font.DisplayMode.NORMAL, 0xCC080A12, CardRenderUtil.FULL_BRIGHT);
            pose.popPose();
        }
    }
}
