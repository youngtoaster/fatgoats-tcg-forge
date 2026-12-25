package com.fatgoats.tcg.client.render;

import com.fatgoats.tcg.FatGoatsMod;
import com.fatgoats.tcg.data.CardDefinition;
import com.fatgoats.tcg.data.CardHelper;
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
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Custom first-person held card renderer:
 * - Zooms out so 100% of the card is clearly visible above the hotbar.
 * - Renders the player's actual skin arm/hand gripping just the very bottom-right corner
 *   (mirrored for offhand) so almost the entire card artwork stays unobstructed!
 */
@Mod.EventBusSubscriber(modid = FatGoatsMod.MODID, value = Dist.CLIENT)
public final class HeldCardHandRenderer {

    private static final Turn[] turns = {new Turn(), new Turn()};

    private static final class Turn {
        String id;
        float start, end;
        long since;

        float angle(String next, boolean back) {
            long now = net.minecraft.Util.getMillis();
            float target = back ? 180 : 0;
            if (!next.equals(id) || now-since>5000 && target==end) {
                id=next;
                start=end=target;
                since=now;
            }
            float u = Math.min(1f,(now-since)/340f);
            float current = Mth.lerp(u*u*(3-2*u),start,end);
            if (target!=end) {
                start=current;
                end=target;
                since=now;
            }
            return current;
        }
    }

    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent event) {
        ItemStack stack = event.getItemStack();
        if (!CardHelper.isCard(stack)) return;

        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) return;

        CardDefinition def = CardHelper.getDef(stack);
        if (def == null) return;

        event.setCanceled(true);

        boolean mainHand = event.getHand() == InteractionHand.MAIN_HAND;
        if (mainHand && (StationInteractAnimHandler.isLocalHandBusy() || ArcadeInteractAnimHandler.isLocalHandBusy())) return;
        if (CompanionRenderer.hidingHand(stack)) return;
        if (SleeveAnimator.inFlight(player, mainHand ? player.getInventory().selected : 40, def.id())) return;
        HumanoidArm arm = mainHand ? player.getMainArm() : player.getMainArm().getOpposite();
        boolean isRight = (arm == HumanoidArm.RIGHT);
        float side = isRight ? 1.0f : -1.0f;

        float equip = event.getEquipProgress();
        float swing = event.getSwingProgress();
        float swingSqrt = Mth.sqrt(swing);
        float swingSin = Mth.sin(swing * swing * (float) Math.PI);
        float swingSqrtSin = Mth.sin(swingSqrt * (float) Math.PI);

        PoseStack pose = event.getPoseStack();
        MultiBufferSource buffers = event.getMultiBufferSource();
        int rawLight = event.getPackedLight();
        int cardLight = LightTexture.pack(Math.max(LightTexture.block(rawLight), 12), Math.max(LightTexture.sky(rawLight), 12));
        float timeSec = com.fatgoats.tcg.client.screen.VaultTheme.seconds();

        boolean flipped = CardHelper.isFlipped(stack);
        boolean foil = CardHelper.isFoil(stack);
        int grade = CardHelper.getGrade(stack);

        // 1. Render the full zoomed-out trading card cleanly above the hotbar!
        pose.pushPose();
        // Base equip / swing motion
        pose.translate(0.0f, equip * -0.45f, 0.0f);
        pose.translate(side * (-0.18f * swingSqrtSin), 0.10f * swingSqrtSin, -0.18f * swingSin);
        // Position card zoomed-out so 100% is visible and its very bottom-outer corner sits right in the player's hand
        float scale = grade > 0 ? 0.48f : 0.54f;
        pose.translate(side * 0.62f, -0.21f, -1.25f);
        pose.mulPose(Axis.YP.rotationDegrees(side * -14.0f));
        pose.mulPose(Axis.ZP.rotationDegrees(side * 2.5f));
        pose.mulPose(Axis.XP.rotationDegrees(-3.0f));
        float angle=turns[mainHand?0:1].angle(def.id(),flipped);
        float lift=Mth.sin(angle*Mth.DEG_TO_RAD);
        pose.translate(0, .045f*lift+.006f*Mth.sin(timeSec*2f), -.09f*lift);
        pose.mulPose(Axis.ZP.rotationDegrees(side*lift*9f));
        pose.mulPose(Axis.YP.rotationDegrees(side*angle));
        pose.scale(scale, scale, scale);

        CardRenderUtil.renderFace(pose,buffers,def,false,foil,grade,grade>0?0:-1,
                cardLight,OverlayTexture.NO_OVERLAY,timeSec,CompanionRenderer.vacant(stack), CardHelper.getFinish(stack));
        int sleeve = CardHelper.getSleeve(stack);
        if (sleeve > 0 && grade == 0) CardRenderUtil.renderSleeveOverlay(pose, buffers, sleeve, cardLight);
        pose.popPose();

        // 2. Render player's actual skin hand gripping ONLY the very bottom-right/left corner!
        if (!player.isInvisible()) {
            pose.pushPose();
            pose.translate(0.0f, equip * -0.45f, 0.0f);
            pose.translate(side * (-0.18f * swingSqrtSin), 0.10f * swingSqrtSin, -0.18f * swingSin);
            // Position fingertips right onto the card's very bottom-outer corner, arm trailing off-screen
            pose.translate(side * 0.14f, 0.02f, -0.02f);
            // Vanilla first-person bare arm orientation
            pose.translate(side * 0.64f, -0.60f, -0.72f);
            pose.mulPose(Axis.YP.rotationDegrees(side * 45.0f));
            pose.translate(side * -1.0f, 3.6f, 3.5f);
            pose.mulPose(Axis.ZP.rotationDegrees(side * 120.0f));
            pose.mulPose(Axis.XP.rotationDegrees(200.0f));
            pose.mulPose(Axis.YP.rotationDegrees(side * -135.0f));
            pose.translate(side * 5.6f, 0.0f, 0.0f);

            PlayerRenderer pr = (PlayerRenderer) mc.getEntityRenderDispatcher().getRenderer(player);
            if (isRight) pr.renderRightHand(pose, buffers, event.getPackedLight(), player);
            else pr.renderLeftHand(pose, buffers, event.getPackedLight(), player);
            pose.popPose();
        }
    }

    private HeldCardHandRenderer() {}
}
