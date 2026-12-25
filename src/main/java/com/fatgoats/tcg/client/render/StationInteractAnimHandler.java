package com.fatgoats.tcg.client.render;

import com.fatgoats.tcg.FatGoatsMod;
import com.fatgoats.tcg.block.SpecialTcgBlocks;
import com.fatgoats.tcg.block.StationMachineBlockEntity;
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
import net.minecraft.sounds.SoundEvents;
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
 * Renders live 1st-person, 3rd-person, AND multiplayer-visible Coin Insert & Card Scan animations
 * whenever a player directly interacts with the Gacha Machine or Vending Stand!
 *
 * Driven directly by the synced StationMachineBlockEntity state (no extra packets required).
 */
@Mod.EventBusSubscriber(modid = FatGoatsMod.MODID, value = Dist.CLIENT)
public final class StationInteractAnimHandler {
    private static final long INTRO_MS = StationMachineBlockEntity.COIN_INSERT_MS;
    private static final long HAND_MS = 920L;
    private static final long WORLD_MS = 980L;

    private static final Map<BlockPos, ActiveInsert> ACTIVE = new ConcurrentHashMap<>();

    private static final class ActiveInsert {
        final BlockPos pos;
        final Direction facing;
        final boolean isGacha;
        final int animKind;
        final int animSeq;
        final UUID actorUuid;
        final String cardId;
        final boolean foil;
        final int prizeColor;
        final long startMs;
        boolean playedClink = false;

        ActiveInsert(BlockPos pos, Direction facing, boolean isGacha, int animKind, int animSeq,
                     UUID actorUuid, String cardId, boolean foil, int prizeColor, long startMs) {
            this.pos = pos;
            this.facing = facing;
            this.isGacha = isGacha;
            this.animKind = animKind;
            this.animSeq = animSeq;
            this.actorUuid = actorUuid;
            this.cardId = cardId;
            this.foil = foil;
            this.prizeColor = prizeColor;
            this.startMs = startMs;
        }
    }

    /** Called by StationMachineRenderer on the client whenever a machine BE is rendered. */
    public static void track(StationMachineBlockEntity be) {
        if (be.getAnimKind() == StationMachineBlockEntity.ANIM_IDLE) return;
        UUID actor = be.getActorUuid();
        if (actor == null) return;
        long elapsed = be.getClientAnimElapsedMs();
        if (elapsed >= WORLD_MS) return;

        BlockPos pos = be.getBlockPos().immutable();
        ActiveInsert prev = ACTIVE.get(pos);
        if (prev != null && prev.animSeq == be.getAnimSeq()) return;

        boolean isGacha = be.getBlockState().getBlock() instanceof SpecialTcgBlocks.GachaMachineBlock;
        Direction facing = Direction.NORTH;
        if (be.getBlockState().hasProperty(SpecialTcgBlocks.GachaMachineBlock.FACING)) {
            facing = be.getBlockState().getValue(SpecialTcgBlocks.GachaMachineBlock.FACING);
        }
        long startMs = System.currentTimeMillis() - elapsed;
        ACTIVE.put(pos, new ActiveInsert(pos, facing, isGacha, be.getAnimKind(), be.getAnimSeq(),
                actor, be.getPrizeCardId(), be.isPrizeFoil(), be.getPrizeColor(), startMs));
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        ACTIVE.clear();
    }

    /** True while the local player's main hand is performing a coin-insert or card-scan animation. */
    public static boolean isLocalHandBusy() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && !ACTIVE.isEmpty() && findForActor(mc.player.getUUID(), HAND_MS) != null;
    }

    /**
     * 1st-Person Coin Insert / Card Scan Hand Gesture!
     * Replaces the player's main hand for ~0.78s while they reach forward and slip a
     * chunky 3D Golden Goat Coin (or the actual sold card!) straight into the machine!
     */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onRenderHand(RenderHandEvent event) {
        if (ACTIVE.isEmpty() || event.getHand() != InteractionHand.MAIN_HAND) return;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) return;

        ActiveInsert mine = findForActor(player.getUUID(), HAND_MS);
        if (mine == null) return;

        long elapsed = System.currentTimeMillis() - mine.startMs;
        if (elapsed < 0 || elapsed >= HAND_MS) return;

        event.setCanceled(true);

        float p = elapsed / (float) HAND_MS;
        // Play subtle metallic coin-drop clink right when the coin enters the slot!
        if (!mine.playedClink && elapsed >= INTRO_MS - 30L) {
            mine.playedClink = true;
            player.playSound(mine.animKind == StationMachineBlockEntity.ANIM_SELL_CARD
                    ? SoundEvents.AMETHYST_BLOCK_CHIME : SoundEvents.CHAIN_PLACE, 0.7f, 1.55f);
        }

        // Smooth 3-stage reach animation: Lift (0..0.24) -> Thrust into slot (0.24..0.76) -> Withdraw (0.76..1.0)
        float lift = smoothstep(0.0f, 0.24f, p);
        float thrust = smoothstep(0.24f, 0.74f, p);
        float retract = smoothstep(0.76f, 1.0f, p);

        HumanoidArm arm = player.getMainArm();
        boolean isRight = (arm == HumanoidArm.RIGHT);
        float side = isRight ? 1.0f : -1.0f;

        PoseStack pose = event.getPoseStack();
        MultiBufferSource buffers = event.getMultiBufferSource();
        int rawLight = event.getPackedLight();
        int bright = LightTexture.pack(Math.max(LightTexture.block(rawLight), 14), Math.max(LightTexture.sky(rawLight), 14));
        float time = com.fatgoats.tcg.client.screen.VaultTheme.seconds();

        // 1. Render the Coin or Sold Card held in the player's fingers pushing straight forward!
        boolean isSell = (mine.animKind == StationMachineBlockEntity.ANIM_SELL_CARD);
        if (p < 0.80f) {
            float itemScale = p > 0.68f ? (1.0f - (p - 0.68f) / 0.12f) : 1.0f;
            float ox = side * Mth.lerp(thrust, 0.42f, 0.08f);
            float oy = Mth.lerp(lift, -0.34f, -0.04f) - 0.06f * thrust;
            float oz = Mth.lerp(thrust, -0.78f, -1.28f);

            pose.pushPose();
            pose.translate(ox, oy, oz);
            if (isSell) {
                CardDefinition def = ModCards.get(mine.cardId);
                if (def == null && !ModCards.ALL.isEmpty()) def = ModCards.ALL.get(0);
                pose.mulPose(Axis.XP.rotationDegrees(Mth.lerp(thrust, -12f, -72f)));
                pose.mulPose(Axis.YP.rotationDegrees(side * Mth.lerp(thrust, -18f, 0f)));
                float cs = 0.34f * itemScale;
                pose.scale(cs, cs, cs);
                if (def != null) {
                    CardRenderUtil.renderCard3D(pose, buffers, def, false, mine.foil, 0, bright, OverlayTexture.NO_OVERLAY, time);
                }
            } else {
                // Edge-on vertical coin insert orientation + gentle shimmer roll!
                pose.mulPose(Axis.YP.rotationDegrees(Mth.lerp(thrust, side * -38f, side * -84f)));
                pose.mulPose(Axis.ZP.rotationDegrees(p * 340f));
                pose.mulPose(Axis.XP.rotationDegrees(8f * Mth.sin(p * (float) Math.PI)));
                float cs = 0.16f * itemScale;
                pose.scale(cs, cs, cs);
                drawGoldenCoin3D(buffers, pose, bright, OverlayTexture.NO_OVERLAY, mine.animKind == StationMachineBlockEntity.ANIM_BUY_GOD);
            }
            pose.popPose();
        }

        // 2. Render the player's actual skin hand reaching up & forward!
        if (!player.isInvisible()) {
            pose.pushPose();
            float hx = side * Mth.lerp(thrust, 0.56f, 0.24f) + side * 0.28f * retract;
            float hy = Mth.lerp(lift, -0.62f, -0.34f) - 0.30f * retract;
            float hz = Mth.lerp(thrust, -0.62f, -1.04f) + 0.38f * retract;
            pose.translate(hx, hy, hz);
            pose.mulPose(Axis.XP.rotationDegrees(Mth.lerp(thrust, 12f, -26f) + 18f * retract));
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

    /**
     * 3rd-Person (F5) & Multiplayer-Visible Flying Coin / Sold Card Arc from Player Hand → Machine Slot!
     */
    @SubscribeEvent
    public static void onRenderWorld(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || ACTIVE.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;

        long now = System.currentTimeMillis();
        Vec3 cam = event.getCamera().getPosition();
        float partial = event.getPartialTick();
        float time = com.fatgoats.tcg.client.screen.VaultTheme.seconds();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        PoseStack pose = event.getPoseStack();
        boolean drewAny = false;

        Iterator<ActiveInsert> it = ACTIVE.values().iterator();
        while (it.hasNext()) {
            ActiveInsert a = it.next();
            long elapsed = now - a.startMs;
            if (elapsed >= WORLD_MS) {
                it.remove();
                continue;
            }
            Player actor = mc.level.getPlayerByUUID(a.actorUuid);
            if (actor == null) continue;

            // Play slot clink for bystanders watching another player!
            if (!a.playedClink && elapsed >= INTRO_MS - 30L) {
                a.playedClink = true;
                Vec3 slotSound = slotWorldPos(a);
                mc.level.playLocalSound(slotSound.x, slotSound.y, slotSound.z,
                        a.animKind == StationMachineBlockEntity.ANIM_SELL_CARD
                                ? SoundEvents.AMETHYST_BLOCK_CHIME : SoundEvents.CHAIN_PLACE,
                        net.minecraft.sounds.SoundSource.BLOCKS, 0.55f, 1.5f, false);
            }

            // Skip flying world coin ONLY in the acting player's 1st-person view (they already see their 1st-person hand!)
            boolean skipCoinForLocalFp = (actor == mc.player && mc.options.getCameraType().isFirstPerson());
            if (skipCoinForLocalFp) continue;

            Vec3 slotPos = slotWorldPos(a);
            float p = Mth.clamp(elapsed / (float) INTRO_MS, 0.0f, 1.0f);
            boolean isSell = (a.animKind == StationMachineBlockEntity.ANIM_SELL_CARD);

            if (p < 1.0f) {
                // Compute actor's actual right-hand world position from yBodyRot + eyePos
                Vec3 base = actor.getPosition(partial);
                float yawRad = (float) Math.toRadians(Mth.lerp(partial, actor.yBodyRotO, actor.yBodyRot));
                double fwdX = -Math.sin(yawRad);
                double fwdZ = Math.cos(yawRad);
                double sideX = Math.cos(yawRad);
                double sideZ = Math.sin(yawRad);
                double sideSign = (actor.getMainArm() == HumanoidArm.RIGHT) ? 1.0 : -1.0;
                Vec3 handStart = base.add(
                        fwdX * 0.42 + sideX * 0.34 * sideSign,
                        actor.getBbHeight() * 0.72,
                        fwdZ * 0.42 + sideZ * 0.34 * sideSign
                );

                // Smooth curved arc into the machine's coin/card slot!
                float arcY = 0.24f * Mth.sin(p * (float) Math.PI);
                Vec3 cur = new Vec3(
                        Mth.lerp(p, handStart.x, slotPos.x),
                        Mth.lerp(p, handStart.y, slotPos.y) + arcY,
                        Mth.lerp(p, handStart.z, slotPos.z)
                ).subtract(cam);

                // Sparkling trailing dust cubes behind the flying coin/card!
                VertexConsumer solid = buffers.getBuffer(RenderType.entitySolid(CardRenderUtil.WHITE));
                int trailRgb = isSell ? 0x63F3E1 : 0xFFD966;
                for (int i = 1; i <= 5; i++) {
                    float tp = Math.max(0f, p - i * 0.07f);
                    float tArc = 0.24f * Mth.sin(tp * (float) Math.PI);
                    Vec3 tPos = new Vec3(
                            Mth.lerp(tp, handStart.x, slotPos.x),
                            Mth.lerp(tp, handStart.y, slotPos.y) + tArc,
                            Mth.lerp(tp, handStart.z, slotPos.z)
                    ).subtract(cam);
                    float sz = 0.022f * (1f - i * 0.14f);
                    pose.pushPose();
                    pose.translate(tPos.x, tPos.y, tPos.z);
                    pose.mulPose(Axis.YP.rotationDegrees(time * 240f + i * 45f));
                    CardRenderUtil.renderBox(solid, pose, -sz, -sz, -sz, sz, sz, sz,
                            (trailRgb >> 16) & 255, (trailRgb >> 8) & 255, trailRgb & 255, 255,
                            CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
                    pose.popPose();
                }

                // Render the flying 3D Golden Goat Coin OR Actual Sold 3D Card!
                pose.pushPose();
                pose.translate(cur.x, cur.y, cur.z);
                float endShrink = p > 0.85f ? (1f - (p - 0.85f) / 0.15f * 0.65f) : 1f;
                if (isSell) {
                    CardDefinition def = ModCards.get(a.cardId);
                    if (def == null && !ModCards.ALL.isEmpty()) def = ModCards.ALL.get(0);
                    pose.mulPose(Axis.YP.rotationDegrees(-a.facing.toYRot() + (1f - p) * 240f));
                    pose.mulPose(Axis.XP.rotationDegrees(p * 68f));
                    float cs = 0.36f * endShrink;
                    pose.scale(cs, cs, cs);
                    if (def != null) {
                        CardRenderUtil.renderCardDoubleSided3D(pose, buffers, def, a.foil,
                                CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, time);
                    }
                } else {
                    pose.mulPose(Axis.YP.rotationDegrees(-a.facing.toYRot() + 90f));
                    pose.mulPose(Axis.ZP.rotationDegrees(p * 720f));
                    float cs = 0.14f * endShrink;
                    pose.scale(cs, cs, cs);
                    drawGoldenCoin3D(buffers, pose, CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY,
                            a.animKind == StationMachineBlockEntity.ANIM_BUY_GOD);
                }
                pose.popPose();
                drewAny = true;
            } else {
                // Slot insertion flash ring (0.65s..0.82s)!
                float fp = (elapsed - INTRO_MS) / (float) Math.max(1L, WORLD_MS - INTRO_MS);
                Vec3 rel = slotPos.subtract(cam);
                int col = isSell ? 0x63F3E1 : 0xFFE57F;
                pose.pushPose();
                pose.translate(rel.x, rel.y, rel.z);
                pose.mulPose(Axis.YP.rotationDegrees(-a.facing.toYRot()));
                float rad = 0.05f + fp * 0.24f;
                int alpha = (int) (235 * (1f - fp));
                VertexConsumer vc = buffers.getBuffer(RenderType.entityTranslucent(CardRenderUtil.WHITE));
                for (int i = 0; i < 12; i++) {
                    float ang = i * (float) (Math.PI * 2.0 / 12.0);
                    float rx = Mth.cos(ang) * rad;
                    float ry = Mth.sin(ang) * rad;
                    float s = 0.018f;
                    CardRenderUtil.renderBox(vc, pose, rx - s, ry - s, -0.01f, rx + s, ry + s, 0.01f,
                            (col >> 16) & 255, (col >> 8) & 255, col & 255, alpha,
                            CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
                }
                pose.popPose();
                drewAny = true;
            }
        }
        if (drewAny) buffers.endBatch();
    }

    /** Chunky beveled 3D Golden Goat Coin (8-sided medallion + inner brass ring + glowing aqua/gold emblem core). */
    public static void drawGoldenCoin3D(MultiBufferSource buffers, PoseStack pose, int light, int overlay, boolean royalGod) {
        VertexConsumer solid = buffers.getBuffer(RenderType.entitySolid(CardRenderUtil.WHITE));
        VertexConsumer brass = buffers.getBuffer(RenderType.entitySolid(CardRenderUtil.BRASS));

        // Octagonal coin rim (two overlapping boxes rotated 45°)
        CardRenderUtil.renderBox(brass, pose, -0.68f, -0.68f, -0.16f, 0.68f, 0.68f, 0.16f, 255, 214, 92, 255, light, overlay);
        pose.pushPose();
        pose.mulPose(Axis.ZP.rotationDegrees(45f));
        CardRenderUtil.renderBox(brass, pose, -0.68f, -0.68f, -0.15f, 0.68f, 0.68f, 0.15f, 245, 198, 76, 255, light, overlay);
        pose.popPose();

        // Raised inner face disc
        int cr = royalGod ? 255 : 255;
        int cg = royalGod ? 236 : 226;
        int cb = royalGod ? 140 : 122;
        CardRenderUtil.renderBox(solid, pose, -0.50f, -0.50f, -0.19f, 0.50f, 0.50f, 0.19f, cr, cg, cb, 255, light, overlay);

        // Glowing Goat diamond crest on both faces
        int er = royalGod ? 240 : 99;
        int eg = royalGod ? 140 : 243;
        int eb = royalGod ? 232 : 225;
        pose.pushPose();
        pose.mulPose(Axis.ZP.rotationDegrees(45f));
        CardRenderUtil.renderBox(solid, pose, -0.24f, -0.24f, -0.215f, 0.24f, 0.24f, 0.215f, er, eg, eb, 255, light, overlay);
        pose.popPose();
    }

    private static Vec3 slotWorldPos(ActiveInsert a) {
        if (a.isGacha) {
            return SpecialTcgBlocks.toMachineWorld(a.pos, a.facing, 0.195, 0.535, 0.45);
        } else if (a.animKind == StationMachineBlockEntity.ANIM_SELL_CARD) {
            return SpecialTcgBlocks.toMachineWorld(a.pos, a.facing, 0.32, 0.785, 0.44);
        } else {
            return SpecialTcgBlocks.toMachineWorld(a.pos, a.facing, 0.32, 1.15, 0.42);
        }
    }

    private static ActiveInsert findForActor(UUID actor, long maxAgeMs) {
        long now = System.currentTimeMillis();
        ActiveInsert best = null;
        for (ActiveInsert a : ACTIVE.values()) {
            if (!actor.equals(a.actorUuid)) continue;
            long age = now - a.startMs;
            if (age < 0 || age >= maxAgeMs) continue;
            if (best == null || a.startMs > best.startMs) best = a;
        }
        return best;
    }

    private static float smoothstep(float e0, float e1, float x) {
        float t = Mth.clamp((x - e0) / (e1 - e0), 0f, 1f);
        return t * t * (3f - 2f * t);
    }

    private StationInteractAnimHandler() {}
}
