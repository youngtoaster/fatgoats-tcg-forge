package com.fatgoats.tcg.client.render;

import com.fatgoats.tcg.FatGoatsMod;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import static com.fatgoats.tcg.client.render.ArcadeRenderHelpers.*;

/**
 * 1st-person interactive coin-scratch animation for the Lucky Scratch-Off Ticket (`scratch_ticket`)!
 * Displays the 3-panel golden ticket & swings a shiny 3D Golden Goat Coin scraping silver foil flakes!
 */
@Mod.EventBusSubscriber(modid = FatGoatsMod.MODID, value = Dist.CLIENT)
public final class ScratchTicketHandAnim {
    private static final long DURATION_MS = 780L;
    private static long startMs = 0L;
    private static int activePanel = 0;

    public static void trigger(int panelIndex) {
        startMs = System.currentTimeMillis();
        activePanel = Math.max(0, Math.min(2, panelIndex));
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        startMs = 0L;
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onRenderHand(RenderHandEvent event) {
        if (startMs == 0L || event.getHand() != InteractionHand.MAIN_HAND) return;
        long elapsed = System.currentTimeMillis() - startMs;
        if (elapsed < 0 || elapsed >= DURATION_MS) {
            startMs = 0L;
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) return;

        event.setCanceled(true);
        float p = elapsed / (float) DURATION_MS;
        boolean isRight = player.getMainArm() == HumanoidArm.RIGHT;
        float side = isRight ? 1f : -1f;
        int raw = event.getPackedLight();
        int fb = LightTexture.pack(Math.max(LightTexture.block(raw), 14), Math.max(LightTexture.sky(raw), 14));
        int ov = OverlayTexture.NO_OVERLAY;
        PoseStack pose = event.getPoseStack();
        MultiBufferSource buffers = event.getMultiBufferSource();

        // 1. Gleaming 3-panel golden scratch ticket lifted cleanly center-front!
        pose.pushPose();
        pose.translate(0.0f, -0.06f, -1.05f);
        pose.mulPose(Axis.XP.rotationDegrees(-12f));
        pose.mulPose(Axis.YP.rotationDegrees(side * -6f));
        boxBrass(buffers, pose, -0.28f, -0.17f, -0.015f, 0.28f, 0.17f, 0.015f, 255, 214, 92, fb, ov);
        boxSolid(buffers, pose, -0.25f, -0.14f, 0.012f, 0.25f, 0.14f, 0.022f, 26, 22, 42, fb, ov);
        for (int i = 0; i < 3; i++) {
            float px = -0.16f + i * 0.16f;
            boolean alreadyScratched = (i < activePanel) || (i == activePanel && p > 0.55f);
            int r = alreadyScratched ? (i == 2 ? 255 : 99) : 196;
            int g = alreadyScratched ? (i == 2 ? 224 : 243) : 204;
            int b = alreadyScratched ? (i == 2 ? 92 : 225) : 216;
            boxSolid(buffers, pose, px - 0.062f, -0.09f, 0.022f, px + 0.062f, 0.09f, 0.032f, r, g, b, fb, ov);
        }
        // Flying silver foil flakes scraped off the active panel!
        float panelX = -0.16f + activePanel * 0.16f;
        if (p > 0.18f && p < 0.90f) {
            drawShards(buffers, pose, panelX, 0f, 0.06f, (p - 0.18f) / 0.72f, 10, 0xDCE4F0, 0xFFFFE57F, ov);
        }
        pose.popPose();

        // 2. Shiny 3D Golden Goat Coin scrubbing rapidly back-and-forth across the active panel!
        float scrub = Mth.sin(p * (float) Math.PI * 6f) * 0.06f;
        float coinX = panelX + scrub;
        float coinY = -0.06f + Mth.cos(p * (float) Math.PI * 5f) * 0.04f;
        pose.pushPose();
        pose.translate(coinX, coinY, -0.96f);
        pose.mulPose(Axis.YP.rotationDegrees(side * -72f));
        pose.mulPose(Axis.ZP.rotationDegrees(p * 180f));
        pose.scale(0.08f, 0.08f, 0.08f);
        StationInteractAnimHandler.drawGoldenCoin3D(buffers, pose, fb, ov, activePanel == 2);
        pose.popPose();

        // 3. Player's actual skin hand following the scrubbing coin!
        if (!player.isInvisible()) {
            pose.pushPose();
            pose.translate(side * 0.30f + scrub, -0.34f + Mth.cos(p * (float) Math.PI * 5f) * 0.03f, -0.78f);
            pose.mulPose(Axis.XP.rotationDegrees(-18f));
            pose.mulPose(Axis.YP.rotationDegrees(side * 45f));
            pose.translate(side * -1f, 3.6f, 3.5f);
            pose.mulPose(Axis.ZP.rotationDegrees(side * 120f));
            pose.mulPose(Axis.XP.rotationDegrees(200f));
            pose.mulPose(Axis.YP.rotationDegrees(side * -135f));
            pose.translate(side * 5.6f, 0f, 0f);
            PlayerRenderer pr = (PlayerRenderer) mc.getEntityRenderDispatcher().getRenderer(player);
            if (isRight) pr.renderRightHand(pose, buffers, event.getPackedLight(), player);
            else pr.renderLeftHand(pose, buffers, event.getPackedLight(), player);
            pose.popPose();
        }
    }

    private ScratchTicketHandAnim() {}
}
