package com.fatgoats.tcg.client.render;

import com.fatgoats.tcg.FatGoatsMod;
import com.fatgoats.tcg.registry.ModItems;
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
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * First-person remake for packs, slabs, books and collector tools: the held object
 * bobs, tilts and catches a cyan rim light instead of sitting as a static sprite.
 */
@Mod.EventBusSubscriber(modid = FatGoatsMod.MODID, value = Dist.CLIENT)
public final class HeldCollectibleRenderer {

    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent event) {
        ItemStack stack = event.getItemStack();
        if (!isCollectible(stack.getItem())) return;

        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) return;

        event.setCanceled(true);

        boolean mainHand = event.getHand() == InteractionHand.MAIN_HAND;
        HumanoidArm arm = mainHand ? player.getMainArm() : player.getMainArm().getOpposite();
        boolean right = arm == HumanoidArm.RIGHT;
        float side = right ? 1f : -1f;
        float time = com.fatgoats.tcg.client.screen.VaultTheme.seconds();
        float equip = event.getEquipProgress();
        float swing = event.getSwingProgress();
        float swingSin = Mth.sin(Mth.sqrt(swing) * (float) Math.PI);

        PoseStack pose = event.getPoseStack();
        MultiBufferSource buffers = event.getMultiBufferSource();
        int light = LightTexture.pack(Math.max(LightTexture.block(event.getPackedLight()), 12),
                Math.max(LightTexture.sky(event.getPackedLight()), 12));

        pose.pushPose();
        pose.translate(side * 0.56f, -0.42f - equip * 0.55f + Mth.sin(time * 2.4f) * 0.018f, -0.72f);
        pose.mulPose(Axis.YP.rotationDegrees(side * (-28f + Mth.sin(time * 1.5f) * 6f)));
        pose.mulPose(Axis.XP.rotationDegrees(-12f - swingSin * 22f));
        pose.mulPose(Axis.ZP.rotationDegrees(side * (8f + Mth.sin(time * 2.0f) * 3f)));
        pose.scale(0.92f, 0.92f, 0.92f);
        mc.getItemRenderer().renderStatic(stack, right
                        ? net.minecraft.world.item.ItemDisplayContext.FIRST_PERSON_RIGHT_HAND
                        : net.minecraft.world.item.ItemDisplayContext.FIRST_PERSON_LEFT_HAND,
                light, OverlayTexture.NO_OVERLAY, pose, buffers, player.level(), 0);
        pose.popPose();

        if (!player.isInvisible()) {
            pose.pushPose();
            pose.translate(side * 0.62f, -0.58f - equip * 0.55f, -0.78f);
            pose.mulPose(Axis.YP.rotationDegrees(side * 45f));
            pose.translate(side * -1f, 3.6f, 3.5f);
            pose.mulPose(Axis.ZP.rotationDegrees(side * 120f));
            pose.mulPose(Axis.XP.rotationDegrees(200f));
            pose.mulPose(Axis.YP.rotationDegrees(side * -135f));
            pose.translate(side * 5.6f, 0f, 0f);
            PlayerRenderer pr = (PlayerRenderer) mc.getEntityRenderDispatcher().getRenderer(player);
            if (right) pr.renderRightHand(pose, buffers, event.getPackedLight(), player);
            else pr.renderLeftHand(pose, buffers, event.getPackedLight(), player);
            pose.popPose();
        }
    }

    private static boolean isCollectible(Item item) {
        return item == ModItems.BOOSTER_PACK.get()
                || item == ModItems.GOD_PACK.get()
                || item == ModItems.CHAOS_PACK.get()
                || item == ModItems.CARD_SLAB.get()
                || item == ModItems.GOLDEN_SLAB.get()
                || item == ModItems.TRADING_CARD_BOOK.get()
                || item == ModItems.ADMIN_BOOK.get()
                || item == ModItems.CARD_RESTORER.get()
                || item == ModItems.FOIL_SPRAY.get()
                || item == ModItems.SHARD_POUCH.get()
                || item == ModItems.MERCHANT_BELL.get()
                || item == ModItems.CARD_MAGNET.get()
                || item == ModItems.PARTY_POPPER.get()
                || item == ModItems.CARD_CRACKER.get()
                || item == ModItems.CARD_SLEEVE.get()
                || item == ModItems.CARD_DUPLICATOR.get()
                || item == ModItems.TRADE_SCROLL.get()
                || item == ModItems.ASTRAL_CROWN.get()
                || item == ModItems.AIRDROP_FLARE.get()
                || item == ModItems.METEOR_BEACON.get()
                || item == ModItems.CARD_DRONE.get()
                || item == ModItems.DUEL_STADIUM_KIT.get();
    }
}
