package com.fatgoats.tcg.client.render;

import com.fatgoats.tcg.block.SpectacleBlock;
import com.fatgoats.tcg.block.SpectacleBlockEntity;
import com.fatgoats.tcg.client.screen.VaultTheme;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/** Dispatches rendering for all 10 animated v12.0.0 Grand Spectacle stations & walk-through gates! */
public class SpectacleBlockEntityRenderer implements BlockEntityRenderer<SpectacleBlockEntity> {
    private final Font font;

    public SpectacleBlockEntityRenderer(BlockEntityRendererProvider.Context ctx) {
        this.font = ctx.getFont();
    }

    @Override public boolean shouldRenderOffScreen(SpectacleBlockEntity be) { return true; }
    @Override public int getViewDistance() { return 72; }

    @Override
    public void render(SpectacleBlockEntity be, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int light, int overlay) {
        BlockState state = be.getBlockState();
        Direction facing = state.hasProperty(SpectacleBlock.FACING)
                ? state.getValue(SpectacleBlock.FACING) : Direction.NORTH;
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
            case SUMMON_ALTAR -> SpectacleRendererA.renderSummonAltar(font, be, pose, buffers, light, overlay, time, aimed);
            case TOURNAMENT_BOARD -> SpectacleRendererA.renderTournamentBoard(font, be, pose, buffers, light, overlay, time, aimed);
            case DECK_PORTAL -> SpectacleRendererA.renderDeckPortal(font, be, pose, buffers, light, overlay, time, aimed);
            case BOUNTY_BOARD -> SpectacleRendererA.renderBountyBoard(font, be, pose, buffers, light, overlay, time, aimed);
            case PRESTIGE_SHRINE -> SpectacleRendererA.renderPrestigeShrine(font, be, pose, buffers, light, overlay, time, aimed);
            case PACK_CANNON -> SpectacleRendererB.renderPackCannon(font, be, pose, buffers, light, overlay, time, aimed);
            case SHOWCASE_RING -> SpectacleRendererB.renderShowcaseRing(font, be, pose, buffers, light, overlay, time, aimed);
            case WALKOUT_GATE -> SpectacleRendererB.renderWalkoutGate(font, be, pose, buffers, light, overlay, time, aimed);
            case STREAK_KIOSK -> SpectacleRendererB.renderStreakKiosk(font, be, pose, buffers, light, overlay, time, aimed);
            case PHOTO_BOOTH -> SpectacleRendererB.renderPhotoBooth(font, be, pose, buffers, light, overlay, time, aimed);
        }
        ArcadeObjectRenderer.drawIdleBaseGlow(buffers, pose, time, aimed, be.getAnimKind() != 0);

        pose.popPose();
    }
}
