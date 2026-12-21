package com.fatgoats.tcg.client.render;

import com.fatgoats.tcg.FatGoatsMod;
import com.fatgoats.tcg.block.ArcadeObjectBlock;
import com.fatgoats.tcg.block.ArcadeObjectBlockEntity;
import com.fatgoats.tcg.block.SpecialTcgBlocks;
import com.fatgoats.tcg.data.CardDefinition;
import com.fatgoats.tcg.data.ModCards;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 1st-person, 3rd-person, AND multiplayer-visible Coin Insert / Card Slide / Lever Pull hand gestures
 * for all 10 Arcade & Collector's Hall objects!
 */
@Mod.EventBusSubscriber(modid = FatGoatsMod.MODID, value = Dist.CLIENT)
public final class ArcadeInteractAnimHandler {
    private static final long INTRO_MS = 560L;
    private static final long HAND_MS = 680L;

    private static final Map<BlockPos, Entry> ACTIVE = new ConcurrentHashMap<>();

    private record Entry(BlockPos pos, Direction facing, int animKind, int animSeq,
                         UUID actorUuid, String cardId, boolean foil, int color, long startMs) {}

    public static void track(ArcadeObjectBlockEntity be) {
        int kind = be.getAnimKind();
        if (kind == ArcadeObjectBlockEntity.ANIM_IDLE || kind == ArcadeObjectBlockEntity.ANIM_DUMMY_HIT
                || kind == ArcadeObjectBlockEntity.ANIM_AUCTION_SOLD) return;
        UUID actor = be.getActorUuid();
        if (actor == null) return;
        long elapsed = be.getClientAnimElapsedMs();
        if (elapsed >= HAND_MS) return;

        BlockPos pos = be.getBlockPos().immutable();
        Entry prev = ACTIVE.get(pos);
        if (prev != null && prev.animSeq == be.getAnimSeq()) return;

        Direction facing = be.getBlockState().hasProperty(ArcadeObjectBlock.FACING)
                ? be.getBlockState().getValue(ArcadeObjectBlock.FACING) : Direction.NORTH;
        ACTIVE.put(pos, new Entry(pos, facing, kind, be.getAnimSeq(), actor,
                be.getPrizeCardId(), be.isPrizeFoil(), be.getPrizeColor(), System.currentTimeMillis() - elapsed));
    }

    public static boolean isLocalHandBusy() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && !ACTIVE.isEmpty() && findForActor(mc.player.getUUID()) != null;
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        ACTIVE.clear();
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onRenderHand(RenderHandEvent event) {
        if (ACTIVE.isEmpty() || event.getHand() != InteractionHand.MAIN_HAND) return;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) return;

        Entry e = findForActor(player.getUUID());
        if (e == null) return;
        long elapsed = System.currentTimeMillis() - e.startMs;
        if (elapsed < 0 || elapsed >= HAND_MS) return;

        event.setCanceled(true);
        float p = elapsed / (float) HAND_MS;
        float lift = smooth(0f, 0.25f, p);
        float thrust = smooth(0.25f, 0.78f, p);
        float retract = smooth(0.78f, 1f, p);
        boolean isRight = player.getMainArm() == HumanoidArm.RIGHT;
        float side = isRight ? 1f : -1f;

        PoseStack pose = event.getPoseStack();
        MultiBufferSource buffers = event.getMultiBufferSource();
        int raw = event.getPackedLight();
        int bright = LightTexture.pack(Math.max(LightTexture.block(raw), 14), Math.max(LightTexture.sky(raw), 14));
        float time = com.fatgoats.tcg.client.screen.VaultTheme.seconds();

        boolean isCoin = (e.animKind == ArcadeObjectBlockEntity.ANIM_CLAW_DROP
                || e.animKind == ArcadeObjectBlockEntity.ANIM_WHEEL_SPIN
                || e.animKind == ArcadeObjectBlockEntity.ANIM_RACK_BUY
                || e.animKind == ArcadeObjectBlockEntity.ANIM_AUCTION_BID);
        boolean isCard = (e.animKind == ArcadeObjectBlockEntity.ANIM_FOIL_INFUSE
                || e.animKind == ArcadeObjectBlockEntity.ANIM_APPRAISE);

        if ((isCoin || isCard) && p < 0.80f) {
            float itemScale = p > 0.66f ? (1f - (p - 0.66f) / 0.14f) : 1f;
            pose.pushPose();
            pose.translate(side * Mth.lerp(thrust, 0.42f, 0.08f), Mth.lerp(lift, -0.34f, -0.05f), Mth.lerp(thrust, -0.78f, -1.25f));
            if (isCard) {
                CardDefinition def = ModCards.get(e.cardId);
                if (def != null) {
                    pose.mulPose(Axis.XP.rotationDegrees(Mth.lerp(thrust, -10f, -68f)));
                    float cs = 0.34f * itemScale;
                    pose.scale(cs, cs, cs);
                    CardRenderUtil.renderCard3D(pose, buffers, def, false, e.foil, 0, bright, OverlayTexture.NO_OVERLAY, time);
                }
            } else {
                pose.mulPose(Axis.YP.rotationDegrees(side * Mth.lerp(thrust, -35f, -84f)));
                pose.mulPose(Axis.ZP.rotationDegrees(p * 360f));
                float cs = 0.16f * itemScale;
                pose.scale(cs, cs, cs);
                StationInteractAnimHandler.drawGoldenCoin3D(buffers, pose, bright, OverlayTexture.NO_OVERLAY, e.color == 0xFFD966);
            }
            pose.popPose();
        }

        if (!player.isInvisible()) {
            pose.pushPose();
            pose.translate(side * Mth.lerp(thrust, 0.56f, 0.24f) + side * 0.28f * retract,
                    Mth.lerp(lift, -0.62f, -0.32f) - 0.30f * retract,
                    Mth.lerp(thrust, -0.62f, -1.04f) + 0.36f * retract);
            pose.mulPose(Axis.XP.rotationDegrees(Mth.lerp(thrust, 12f, -28f) + 18f * retract));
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

    @SubscribeEvent
    public static void onRenderWorld(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || ACTIVE.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        long now = System.currentTimeMillis();
        Vec3 cam = event.getCamera().getPosition();
        float partial = event.getPartialTick();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        PoseStack pose = event.getPoseStack();
        boolean drew = false;

        Iterator<Entry> it = ACTIVE.values().iterator();
        while (it.hasNext()) {
            Entry e = it.next();
            long elapsed = now - e.startMs;
            if (elapsed >= HAND_MS) { it.remove(); continue; }
            Player actor = mc.level.getPlayerByUUID(e.actorUuid);
            if (actor == null || (actor == mc.player && mc.options.getCameraType().isFirstPerson())) continue;

            boolean isCoin = (e.animKind == ArcadeObjectBlockEntity.ANIM_CLAW_DROP
                    || e.animKind == ArcadeObjectBlockEntity.ANIM_WHEEL_SPIN
                    || e.animKind == ArcadeObjectBlockEntity.ANIM_RACK_BUY
                    || e.animKind == ArcadeObjectBlockEntity.ANIM_AUCTION_BID);
            if (!isCoin) continue;

            float p = Mth.clamp(elapsed / (float) INTRO_MS, 0f, 1f);
            Vec3 base = actor.getPosition(partial);
            float yawRad = (float) Math.toRadians(Mth.lerp(partial, actor.yBodyRotO, actor.yBodyRot));
            Vec3 hand = base.add(-Math.sin(yawRad) * 0.42 + Math.cos(yawRad) * 0.30, actor.getBbHeight() * 0.72, Math.cos(yawRad) * 0.42 + Math.sin(yawRad) * 0.30);
            Vec3 target = SpecialTcgBlocks.toMachineWorld(e.pos, e.facing, 0.0, 1.05, 0.44);
            Vec3 cur = new Vec3(Mth.lerp(p, hand.x, target.x), Mth.lerp(p, hand.y, target.y) + 0.22 * Mth.sin(p * (float) Math.PI), Mth.lerp(p, hand.z, target.z)).subtract(cam);

            pose.pushPose();
            pose.translate(cur.x, cur.y, cur.z);
            pose.mulPose(Axis.YP.rotationDegrees(-e.facing.toYRot() + 90f));
            pose.mulPose(Axis.ZP.rotationDegrees(p * 720f));
            float sc = 0.14f * (p > 0.85f ? (1f - (p - 0.85f) / 0.15f * 0.6f) : 1f);
            pose.scale(sc, sc, sc);
            StationInteractAnimHandler.drawGoldenCoin3D(buffers, pose, CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, true);
            pose.popPose();
            drew = true;
        }
        if (drew) buffers.endBatch();
    }

    private static Entry findForActor(UUID actor) {
        long now = System.currentTimeMillis();
        for (Entry e : ACTIVE.values()) {
            if (actor.equals(e.actorUuid) && now - e.startMs < HAND_MS) return e;
        }
        return null;
    }

    private static float smooth(float e0, float e1, float x) {
        float t = Mth.clamp((x - e0) / (e1 - e0), 0f, 1f);
        return t * t * (3f - 2f * t);
    }

    private ArcadeInteractAnimHandler() {}
}
