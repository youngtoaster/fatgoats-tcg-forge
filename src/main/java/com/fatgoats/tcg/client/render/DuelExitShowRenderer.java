package com.fatgoats.tcg.client.render;

import com.fatgoats.tcg.FatGoatsMod;
import com.fatgoats.tcg.network.S2CDuelExitShowPacket;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Post-Duel Shoot-Out Grow-Back Animation + 15-Second WINNER / LOSER Aura & Overhead Sign!
 *  - 0.00 - 1.15s : Player shoots out of the duel table in a glowing arc & GROWS back (0.18x -> 1.14x -> 1.0x!)
 *  - 0.00 - 16.15s:
 *      * WINNER: Crazy bright radiant GOLD aura (double ground rings, rising golden light column,
 *                10 orbiting star wisps, totem/end_rod sparks) + huge floating "★ WINNER! ★" crown sign!
 *      * LOSER : Dramatic brooding RED aura (crimson ground ring, rising red ember wisps, smoke sparks)
 *                + huge floating "✖ LOSER ✖" sign above their head!
 */
@Mod.EventBusSubscriber(modid = FatGoatsMod.MODID, value = Dist.CLIENT)
public final class DuelExitShowRenderer {
    private static final long GROW_MS = 1150L;
    private static final long TOTAL_MS = 16150L; // ~1.15s shoot-out + full 15s WINNER/LOSER aura (3rd-person the whole time!)

    private record ExitShow(
            int entityId,
            UUID uuid,
            boolean isWinner,
            Vec3 startPos,
            Vec3 destPos,
            long startMs
    ) {}

    private static final Map<UUID, ExitShow> ACTIVE = new ConcurrentHashMap<>();
    private static final ThreadLocal<Deque<Boolean>> SCALE_STACK = ThreadLocal.withInitial(ArrayDeque::new);
    private static CameraType savedCamera = null;
    private static boolean cameraSwitched = false;

    public static void trigger(S2CDuelExitShowPacket pkt) {
        UUID uuid;
        try { uuid = UUID.fromString(pkt.uuidStr()); } catch (Exception e) { return; }
        ExitShow show = new ExitShow(
                pkt.entityId(), uuid, pkt.isWinner(),
                new Vec3(pkt.startX(), pkt.startY(), pkt.startZ()),
                new Vec3(pkt.destX(), pkt.destY(), pkt.destZ()),
                System.currentTimeMillis()
        );
        ACTIVE.put(uuid, show);

        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && mc.player.getUUID().equals(uuid)) {
            mc.player.setNoGravity(false);
            mc.player.refreshDimensions(); // Restore full 1.62m eye height cleanly as player grows back!
            if (!cameraSwitched) {
                savedCamera = mc.options.getCameraType();
                cameraSwitched = true;
            }
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        }
    }

    private static void restoreCamera() {
        if (cameraSwitched) {
            Minecraft mc = Minecraft.getInstance();
            if (savedCamera != null) mc.options.setCameraType(savedCamera);
            savedCamera = null;
            cameraSwitched = false;
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        ACTIVE.clear();
        restoreCamera();
    }

    /** Smoothly grows the ejected player back from tiny 0.18x -> 1.14x pop -> 1.0x! */
    @SubscribeEvent
    public static void onRenderPlayerPre(RenderPlayerEvent.Pre event) {
        if (ACTIVE.isEmpty()) {
            SCALE_STACK.get().push(false);
            return;
        }
        ExitShow s = ACTIVE.get(event.getEntity().getUUID());
        if (s == null) {
            SCALE_STACK.get().push(false);
            return;
        }
        long elapsed = System.currentTimeMillis() - s.startMs();
        if (elapsed >= GROW_MS) {
            SCALE_STACK.get().push(false);
            return;
        }
        float t = Mth.clamp(elapsed / (float) GROW_MS, 0f, 1f);
        float scale;
        if (t < 0.78f) {
            float u = t / 0.78f;
            float ease = 1f - (1f - u) * (1f - u);
            scale = Mth.lerp(ease, 0.18f, 1.15f); // Dramatic grow + slight heroic overshoot!
        } else {
            float u = (t - 0.78f) / 0.22f;
            scale = Mth.lerp(u, 1.15f, 1.0f);
        }
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.scale(scale, scale, scale);
        SCALE_STACK.get().push(true);
    }

    @SubscribeEvent
    public static void onRenderPlayerPost(RenderPlayerEvent.Post event) {
        Deque<Boolean> st = SCALE_STACK.get();
        if (!st.isEmpty() && st.pop()) {
            event.getPoseStack().popPose();
        }
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || ACTIVE.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            ACTIVE.clear();
            restoreCamera();
            return;
        }
        long now = System.currentTimeMillis();
        Iterator<Map.Entry<UUID, ExitShow>> it = ACTIVE.entrySet().iterator();
        while (it.hasNext()) {
            ExitShow s = it.next().getValue();
            long elapsed = now - s.startMs();
            if (elapsed >= TOTAL_MS) {
                if (mc.player.getUUID().equals(s.uuid())) restoreCamera();
                it.remove();
                continue;
            }
            // Keep player in 3rd-person throughout the entire 15s win/lose aura!
            if (mc.player.getUUID().equals(s.uuid()) && mc.options.getCameraType() == CameraType.FIRST_PERSON) {
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            }
            // Spawn dazzling ambient world particles around winner / loser!
            Player p = mc.level.getPlayerByUUID(s.uuid());
            if (p != null && mc.level.getGameTime() % 2 == 0) {
                double ang = (now * 0.008) % (Math.PI * 2.0);
                double rad = s.isWinner() ? 0.72 : 0.62;
                if (s.isWinner()) {
                    mc.level.addParticle(ParticleTypes.TOTEM_OF_UNDYING,
                            p.getX() + Math.cos(ang) * rad, p.getY() + 0.4 + Math.random() * 1.4, p.getZ() + Math.sin(ang) * rad,
                            0, 0.08, 0);
                    mc.level.addParticle(ParticleTypes.END_ROD,
                            p.getX() - Math.cos(ang) * rad, p.getY() + 0.3 + Math.random() * 1.6, p.getZ() - Math.sin(ang) * rad,
                            0, 0.05, 0);
                } else {
                    mc.level.addParticle(ParticleTypes.SMOKE,
                            p.getX() + Math.cos(ang) * rad, p.getY() + 0.25 + Math.random() * 1.3, p.getZ() + Math.sin(ang) * rad,
                            0, 0.03, 0);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onRenderWorld(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || ACTIVE.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;

        Vec3 camPos = event.getCamera().getPosition();
        float camYaw = event.getCamera().getYRot();
        float pt = event.getPartialTick();
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        Font font = mc.font;
        long now = System.currentTimeMillis();
        float timeSec = com.fatgoats.tcg.client.screen.VaultTheme.seconds();

        for (ExitShow s : ACTIVE.values()) {
            long elapsed = now - s.startMs();
            if (elapsed >= TOTAL_MS) continue;
            Player p = mc.level.getPlayerByUUID(s.uuid());
            if (p == null) continue;

            double pX = Mth.lerp(pt, p.xo, p.getX());
            double pY = Mth.lerp(pt, p.yo, p.getY());
            double pZ = Mth.lerp(pt, p.zo, p.getZ());
            if (camPos.distanceToSqr(pX, pY, pZ) > 64.0 * 64.0) continue;

            float fade = elapsed > TOTAL_MS - 1500L ? Math.max(0f, (TOTAL_MS - elapsed) / 1500f) : 1f;
            boolean win = s.isWinner();

            pose.pushPose();
            pose.translate(pX - camPos.x, pY - camPos.y, pZ - camPos.z);

            VertexConsumer glow = buffers.getBuffer(RenderType.entityTranslucent(CardRenderUtil.WHITE));

            // 1. Shoot-out launch shockwave & rocket comet burst during the first 1.15s!
            if (elapsed < GROW_MS) {
                float gt = elapsed / (float) GROW_MS;
                gt=1-(1-gt)*(1-gt);
                float inv = 1f - gt;
                int cr = win ? 255 : 255;
                int cg = win ? 228 : 64;
                int cb = win ? 92 : 64;
                drawRingXZ(glow, pose, 0.08f, 0.35f + gt * 1.95f, 0.08f, cr, cg, cb, (int) (235 * inv));
                drawRingXZ(glow, pose, 0.85f, 0.32f + gt * 1.35f, 0.06f, 255, win ? 248 : 110, win ? 175 : 110, (int) (210 * inv));
            }

            // 2. Full-Body Aura (15 seconds!)
            if (win) {
                // CRAZY BRIGHT GOLD AURA wrapping the Winner!
                float pulse = 0.85f + 0.15f * Mth.sin(timeSec * 8f);
                drawRingXZ(glow, pose, 0.06f, 0.84f * pulse, 0.055f, 255, 224, 68, (int) (235 * fade));
                drawRingXZ(glow, pose, 0.10f, 1.14f * pulse, 0.042f, 255, 248, 175, (int) (185 * fade));
                // Ascending translucent golden pillar enveloping the player
                float pillarW = 0.58f + 0.05f * Mth.sin(timeSec * 6f);
                CardRenderUtil.renderBox(glow, pose, -pillarW, 0.04f, -pillarW, pillarW, 2.38f, pillarW,
                        255, 226, 92, (int) (46 * fade), CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
                // 2 rising rotating gold waist halos
                drawRingXZ(glow, pose, 0.55f + Mth.sin(timeSec * 3.8f) * 0.25f, 0.72f, 0.036f, 255, 240, 120, (int) (215 * fade));
                drawRingXZ(glow, pose, 1.35f + Mth.cos(timeSec * 3.8f) * 0.25f, 0.68f, 0.036f, 255, 210, 56, (int) (215 * fade));
                // 10 radiant spinning golden/white star wisps!
                for (int k = 0; k < 10; k++) {
                    float ang = timeSec * 3.2f + k * (float) (Math.PI * 0.2);
                    float rad = 0.74f + (k % 2) * 0.18f;
                    float wx = Mth.cos(ang) * rad;
                    float wz = Mth.sin(ang) * rad;
                    float wy = 0.18f + ((timeSec * 1.15f + k * 0.22f) % 2.1f);
                    float ws = 0.048f;
                    CardRenderUtil.renderBox(glow, pose, wx - ws, wy - ws, wz - ws, wx + ws, wy + ws, wz + ws,
                            255, k % 2 == 0 ? 250 : 214, k % 2 == 0 ? 190 : 58, (int) (245 * fade),
                            CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
                }
            } else {
                // DRAMATIC RED AURA wrapping the Loser!
                float pulse = 0.92f + 0.08f * Mth.sin(timeSec * 5f);
                drawRingXZ(glow, pose, 0.06f, 0.78f * pulse, 0.048f, 235, 42, 48, (int) (210 * fade));
                CardRenderUtil.renderBox(glow, pose, -0.52f, 0.04f, -0.52f, 0.52f, 2.08f, 0.52f,
                        220, 32, 38, (int) (38 * fade), CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
                drawRingXZ(glow, pose, 0.95f + Mth.sin(timeSec * 2.8f) * 0.22f, 0.64f, 0.032f, 255, 62, 62, (int) (185 * fade));
                for (int k = 0; k < 6; k++) {
                    float ang = -timeSec * 2.1f + k * (float) (Math.PI / 3.0);
                    float wx = Mth.cos(ang) * 0.66f;
                    float wz = Mth.sin(ang) * 0.66f;
                    float wy = 0.14f + ((timeSec * 0.75f + k * 0.30f) % 1.85f);
                    float ws = 0.042f;
                    CardRenderUtil.renderBox(glow, pose, wx - ws, wy - ws, wz - ws, wx + ws, wy + ws, wz + ws,
                            255, 58, 58, (int) (220 * fade), CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
                }
            }

            // 3. Crisp Overhead "★ WINNER! ★" / "✖ LOSER ✖" Sign (ZERO z-fighting!)
            boolean isSelfFirstPerson = (mc.player != null && mc.player.getUUID().equals(s.uuid())
                    && mc.options.getCameraType() == CameraType.FIRST_PERSON);
            if (!isSelfFirstPerson && fade > 0.1f) {
                pose.pushPose();
                pose.translate(0.0f, 2.72f + Mth.sin(timeSec * 3.5f) * 0.08f, 0.0f);
                pose.mulPose(Axis.YP.rotationDegrees(180f - camYaw));

                String label = win ? "★ WINNER! ★" : "✖ LOSER ✖";
                float txtScale = win ? 0.044f : 0.036f;
                float halfW = (font.width(label) * txtScale) / 2f + 0.14f;
                float hh = win ? 0.24f : 0.20f;

                // Separate solid backing plaque safely BEHIND the text (zero depth clipping!)
                VertexConsumer plaque = buffers.getBuffer(RenderType.entitySolid(CardRenderUtil.WHITE));
                CardRenderUtil.renderBox(plaque, pose, -halfW, -hh, -0.05f, halfW, hh, -0.02f,
                        win ? 48 : 42, win ? 34 : 10, win ? 6 : 12, 255, CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
                // Bright outer trim border
                float bt = 0.03f;
                int br = win ? 255 : 235, bg = win ? 214 : 52, bb = win ? 62 : 52;
                CardRenderUtil.renderBox(plaque, pose, -halfW - bt, hh, -0.05f, halfW + bt, hh + bt, -0.01f, br, bg, bb, 255, CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
                CardRenderUtil.renderBox(plaque, pose, -halfW - bt, -hh - bt, -0.05f, halfW + bt, -hh, -0.01f, br, bg, bb, 255, CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);

                // Crisp text cleanly IN FRONT (z = +0.06f, backgroundColor = 0 so ZERO self-z-fight!)
                pose.pushPose();
                pose.translate(0f, 0.17f, 0.06f);
                pose.scale(txtScale, -txtScale, 1.0f);
                font.drawInBatch(label, -font.width(label) / 2f, 0f, win ? 0xFFFFEB70 : 0xFFFF6666,
                        false, pose.last().pose(), buffers, Font.DisplayMode.NORMAL, 0, CardRenderUtil.FULL_BRIGHT);
                pose.popPose();
                pose.popPose();
            }

            pose.popPose();
        }
        buffers.endBatch();
    }

    private static void drawRingXZ(VertexConsumer vc, PoseStack pose, float y, float rad, float thick, int r, int g, int b, int a) {
        int segs = 18;
        for (int i = 0; i < segs; i++) {
            float ang = (float) (i * Math.PI * 2.0 / segs);
            float x = Mth.cos(ang) * rad;
            float z = Mth.sin(ang) * rad;
            CardRenderUtil.renderBox(vc, pose, x - thick, y - thick * 0.4f, z - thick, x + thick, y + thick * 0.4f, z + thick,
                    r, g, b, a, CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        }
    }

    private DuelExitShowRenderer() {}
}
