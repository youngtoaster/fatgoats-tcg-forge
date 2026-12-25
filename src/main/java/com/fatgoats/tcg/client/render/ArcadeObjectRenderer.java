package com.fatgoats.tcg.client.render;

import com.fatgoats.tcg.block.ArcadeObjectBlock;
import com.fatgoats.tcg.block.ArcadeObjectBlockEntity;
import com.fatgoats.tcg.client.screen.VaultTheme;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/** Dispatches rendering for all 10 animated diegetic 3D Arcade & Collector's Hall objects! */
public class ArcadeObjectRenderer implements BlockEntityRenderer<ArcadeObjectBlockEntity> {
    private final Font font;

    public ArcadeObjectRenderer(BlockEntityRendererProvider.Context ctx) {
        this.font = ctx.getFont();
    }

    @Override public boolean shouldRenderOffScreen(ArcadeObjectBlockEntity be) { return true; }
    @Override public int getViewDistance() { return 64; }

    @Override
    public void render(ArcadeObjectBlockEntity be, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int light, int overlay) {
        ArcadeInteractAnimHandler.track(be);

        BlockState state = be.getBlockState();
        Direction facing = state.hasProperty(ArcadeObjectBlock.FACING)
                ? state.getValue(ArcadeObjectBlock.FACING) : Direction.NORTH;
        float time = VaultTheme.seconds();

        Minecraft mc = Minecraft.getInstance();
        boolean aimed = mc.player != null && mc.screen == null
                && mc.hitResult instanceof BlockHitResult hit
                && hit.getType() == HitResult.Type.BLOCK
                && hit.getBlockPos().equals(be.getBlockPos());

        pose.pushPose();
        pose.translate(0.5, 0.0, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(-facing.toYRot()));

        switch (be.getObjectType()) {
            case CLAW_MACHINE -> ArcadeShowcaseRenderers.renderClawMachine(font, be, pose, buffers, light, overlay, time, aimed);
            case PRIZE_WHEEL -> ArcadeShowcaseRenderers.renderPrizeWheel(font, be, pose, buffers, light, overlay, time, aimed);
            case TRADE_TABLE -> ArcadeShowcaseRenderers.renderTradeTable(font, be, pose, buffers, light, overlay, time, aimed);
            case CARD_VAULT -> ArcadeShowcaseRenderers.renderCardVault(font, be, pose, buffers, light, overlay, time, aimed);
            case FOIL_CHAMBER -> ArcadeShowcaseRenderers.renderFoilChamber(font, be, pose, buffers, light, overlay, time, aimed);
            case AUCTION_PODIUM -> ArcadeShopRenderers.renderAuctionPodium(font, be, pose, buffers, light, overlay, time, aimed);
            case HOLO_DUMMY -> ArcadeShopRenderers.renderHoloDummy(font, be, pose, buffers, light, overlay, time, aimed);
            case BOOSTER_RACK -> ArcadeShopRenderers.renderBoosterRack(font, be, pose, buffers, light, overlay, time, aimed);
            case APPRAISAL_DESK -> ArcadeShopRenderers.renderAppraisalDesk(font, be, pose, buffers, light, overlay, time, aimed);
            case PACK_RIPPER -> ArcadeShopRenderers.renderPackRipper(font, be, pose, buffers, light, overlay, time, aimed);
        }
        drawIdleBaseGlow(buffers, pose, time, aimed, be.getAnimKind() != 0);

        pose.popPose();
    }

    static void drawIdleBaseGlow(MultiBufferSource buffers, PoseStack pose, float time, boolean aimed, boolean active) {
        float pulse = 0.55f + 0.45f * Mth.sin(time * (active ? 8f : 2.4f));
        int a = (int) ((aimed || active ? 150 : 70) * pulse);
        int r = active ? 255 : 99;
        int g = active ? 214 : 230;
        int b = active ? 110 : 245;
        var vc = buffers.getBuffer(RenderType.entityTranslucent(CardRenderUtil.WHITE));
        CardRenderUtil.renderBox(vc, pose, -0.48f, 0.0f, -0.48f, 0.48f, 0.018f, -0.44f, r, g, b, a, CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        CardRenderUtil.renderBox(vc, pose, -0.48f, 0.0f, 0.44f, 0.48f, 0.018f, 0.48f, r, g, b, a, CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        CardRenderUtil.renderBox(vc, pose, -0.48f, 0.0f, -0.44f, -0.44f, 0.018f, 0.44f, r, g, b, a, CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        CardRenderUtil.renderBox(vc, pose, 0.44f, 0.0f, -0.44f, 0.48f, 0.018f, 0.44f, r, g, b, a, CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
    }
}
