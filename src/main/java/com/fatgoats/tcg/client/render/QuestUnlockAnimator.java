package com.fatgoats.tcg.client.render;

import com.fatgoats.tcg.FatGoatsMod;
import com.fatgoats.tcg.client.screen.CardUnlockScreen;
import com.fatgoats.tcg.data.CardDefinition;
import com.fatgoats.tcg.data.ModCards;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Mod.EventBusSubscriber(modid = FatGoatsMod.MODID, value = Dist.CLIENT)
public final class QuestUnlockAnimator {
    public static final long PHASE1_PULL_END_MS = 1100L;    // Pull card out of thin air rift
    public static final long PHASE2_ORBIT_END_MS = 4200L;   // 3 magical orbital loops around floating player
    public static final long PHASE3_HAND_END_MS = 5200L;    // Back in 1st-person -> drop into hand
    public static final long TOTAL_DURATION_MS = 6200L;     // Absorb smoothly into inventory

    private record AnimInstance(String cardId, int entityId, long startMs, float startYawDeg) {}

    private static final Map<Integer, AnimInstance> ACTIVE = new ConcurrentHashMap<>();
    private static final Deque<String> LOCAL_QUEUE = new ArrayDeque<>();

    private static CameraType savedCamera = null;
    private static boolean cameraSwitched = false;

    public static void trigger(String cardId, int entityId) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        Entity e = mc.level.getEntity(entityId);
        float yaw = e != null ? e.getYRot() : 0f;

        if (mc.player != null && mc.player.getId() == entityId) {
            if (ACTIVE.containsKey(entityId)) {
                LOCAL_QUEUE.addLast(cardId);
                return;
            }
            if (!cameraSwitched) {
                savedCamera = mc.options.getCameraType();
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                cameraSwitched = true;
            }
        }
        ACTIVE.put(entityId, new AnimInstance(cardId, entityId, System.currentTimeMillis(), yaw));
    }

    public static int getQueuedCount() {
        return LOCAL_QUEUE.size();
    }

    public static String pollNextQueuedCard() {
        return LOCAL_QUEUE.pollFirst();
    }

    public static void clearLocal() {
        ACTIVE.clear();
        LOCAL_QUEUE.clear();
        restoreCamera();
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
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            ACTIVE.clear();
            LOCAL_QUEUE.clear();
            restoreCamera();
            return;
        }

        long now = System.currentTimeMillis();
        int localId = mc.player.getId();

        Iterator<Map.Entry<Integer, AnimInstance>> it = ACTIVE.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Integer, AnimInstance> entry = it.next();
            AnimInstance inst = entry.getValue();
            long elapsed = now - inst.startMs();

            // Return local player back to first-person right as the card swoops toward their hand!
            if (entry.getKey() == localId && elapsed >= PHASE2_ORBIT_END_MS && cameraSwitched) {
                restoreCamera();
            }

            if (elapsed >= TOTAL_DURATION_MS) {
                it.remove();
                if (entry.getKey() == localId) {
                    if (mc.screen == null) {
                        mc.setScreen(new CardUnlockScreen(inst.cardId()));
                    } else if (!LOCAL_QUEUE.isEmpty()) {
                        String nextCard = LOCAL_QUEUE.pollFirst();
                        if (nextCard != null) trigger(nextCard, localId);
                    }
                }
            }
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        ACTIVE.clear();
        LOCAL_QUEUE.clear();
        restoreCamera();
    }

    /**
     * Renders the 3D magical portal rift, pulled card, 3 flowing orbital loops,
     * golden light ribbon trail, and floating foot magic circle in world space!
     */
    @SubscribeEvent
    public static void onRenderWorld(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) return;
        if (ACTIVE.isEmpty()) return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;

        Vec3 camPos = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        float partialTick = event.getPartialTick();
        long now = System.currentTimeMillis();
        float timeSec = com.fatgoats.tcg.client.screen.VaultTheme.seconds();

        for (AnimInstance inst : ACTIVE.values()) {
            long elapsed = now - inst.startMs();
            if (elapsed < 0 || elapsed >= PHASE2_ORBIT_END_MS) continue;

            Entity target = mc.level.getEntity(inst.entityId());
            if (target == null) continue;
            CardDefinition def = ModCards.get(inst.cardId());
            if (def == null) continue;

            double px = Mth.lerp(partialTick, target.xo, target.getX());
            double py = Mth.lerp(partialTick, target.yo, target.getY());
            double pz = Mth.lerp(partialTick, target.zo, target.getZ());

            int accent = def.rarity().rgb;
            int ar = (accent >> 16) & 0xFF;
            int ag = (accent >> 8) & 0xFF;
            int ab = accent & 0xFF;

            pose.pushPose();
            pose.translate(px - camPos.x, py - camPos.y, pz - camPos.z);

            // 1. Compute card position, rotation & scale for Phase 1 (Pull from Thin Air) & Phase 2 (3 Flowing Orbits)
            float startRad = (float) Math.toRadians(inst.startYawDeg() + 90f); // directly in front of player
            float cardX, cardY, cardZ, cardYawDeg, cardRollDeg, cardScale;
            boolean showPortal = false;
            float portalX = 0f, portalZ = 0f, portalSize = 0f;
            float orbitT = -1f;

            if (elapsed < PHASE1_PULL_END_MS) {
                float t = elapsed / (float) PHASE1_PULL_END_MS;
                float easeOut = 1f - (1f - t) * (1f - t) * (1f - t);

                // Glowing thin-air portal rift directly in front of player!
                portalX = (float) Math.cos(startRad) * 1.65f;
                portalZ = (float) Math.sin(startRad) * 1.65f;
                portalSize = (t < 0.72f ? easeOut : (1f - (t - 0.72f) / 0.28f)) * 0.90f;
                showPortal = portalSize > 0.02f;

                // Pull card out of the rift toward orbit radius 1.55, front art facing player & 3rd-person back camera!
                cardX = portalX * (0.95f + 0.06f * easeOut);
                cardZ = portalZ * (0.95f + 0.06f * easeOut);
                cardY = 1.35f + (float) Math.sin(t * Math.PI) * 0.15f;
                cardYawDeg = 180f - inst.startYawDeg() + (1f - easeOut) * 360f;
                cardRollDeg = (1f - easeOut) * 18f;
                cardScale = easeOut < 0.75f ? (easeOut / 0.75f) * 1.04f : 1.04f - ((easeOut - 0.75f) / 0.25f) * 0.14f;
            } else {
                // Phase 2: 3 FULL MAGICAL FLOWING ORBITAL LOOPS around the floating player!
                float ot = (elapsed - PHASE1_PULL_END_MS) / (float) (PHASE2_ORBIT_END_MS - PHASE1_PULL_END_MS);
                orbitT = ot;
                // Smooth start & gentle finish across 3 full revolutions (6π rad)
                float loops = 3.0f;
                float orbitProgress = ot - .095f*(float)Math.sin(ot*Math.PI*2);
                float angle = startRad + orbitProgress * loops * (float) (Math.PI * 2.0);
                // Subtle breathing radius that gracefully tightens near the end
                float radius = 1.55f + (float) Math.sin(ot * Math.PI * 3.0) * 0.22f - (ot > 0.85f ? ((ot - 0.85f) / 0.15f) * 0.45f : 0f);
                cardX = (float) Math.cos(angle) * radius;
                cardZ = (float) Math.sin(angle) * radius;
                cardY = 1.25f + (float) Math.sin(angle * 2.0 - startRad) * 0.36f + (float) Math.sin(ot * Math.PI) * 0.28f;
                // Seamless match with Phase 1 end (180° - yawDeg), facing inward toward player across the orbit
                cardYawDeg = (float) -Math.toDegrees(angle) - 90f;
                cardRollDeg = (float) Math.sin(ot * Math.PI * 6.0) * 14f;
                cardScale = 0.90f + (float) Math.sin(ot * Math.PI) * 0.12f;
            }

            // 2. Render the crisp, solid 3D beveled holographic card FIRST so translucent glows never occlude it!
            pose.pushPose();
            pose.translate(cardX, cardY, cardZ);
            pose.mulPose(Axis.YP.rotationDegrees(cardYawDeg));
            pose.mulPose(Axis.ZP.rotationDegrees(cardRollDeg));
            pose.scale(cardScale, cardScale, cardScale);
            CardRenderUtil.renderCard3D(pose, buffers, def, false, true, 0,
                    CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, timeSec);
            pose.popPose();

            // 3. Acquire translucent glow buffer AFTER solid card geometry is submitted
            VertexConsumer glowVc = buffers.getBuffer(RenderType.entityTranslucent(CardRenderUtil.WHITE));

            // 3a. Luminous 4-bar perimeter halo framing the card without clouding or clipping its art
            pose.pushPose();
            pose.translate(cardX, cardY, cardZ);
            pose.mulPose(Axis.YP.rotationDegrees(cardYawDeg));
            pose.mulPose(Axis.ZP.rotationDegrees(cardRollDeg));
            pose.scale(cardScale, cardScale, cardScale);
            renderCardAuraFrame(glowVc, pose, 0.385f, 0.51f, 0.055f, ar, ag, ab, 150);
            pose.popPose();

            // 3b. Spinning arcane circle ring underneath floating player's feet!
            float ringAlpha = elapsed < 400 ? (elapsed / 400f) : (elapsed > PHASE2_ORBIT_END_MS - 400 ? ((PHASE2_ORBIT_END_MS - elapsed) / 400f) : 1f);
            float ringScale = 0.95f + (float) Math.sin(timeSec * 4.5f) * 0.08f;
            pose.pushPose();
            pose.translate(0.0f, 0.05f, 0.0f);
            pose.mulPose(Axis.YP.rotationDegrees(timeSec * 85f));
            renderArcaneRing(glowVc, pose, 0.95f * ringScale, 0.04f, ar, ag, ab, (int) (185 * ringAlpha));
            pose.mulPose(Axis.YP.rotationDegrees(-timeSec * 165f));
            renderArcaneRing(glowVc, pose, 0.62f * ringScale, 0.03f, 255, 224, 130, (int) (200 * ringAlpha));
            pose.popPose();

            // 3c. Thin-air portal rift (Phase 1)
            if (showPortal) {
                pose.pushPose();
                pose.translate(portalX, 1.35f, portalZ);
                pose.mulPose(Axis.YP.rotationDegrees(-inst.startYawDeg()));
                pose.mulPose(Axis.ZP.rotationDegrees(timeSec * 190f));
                renderArcaneRing(glowVc, pose, portalSize, 0.055f, ar, ag, ab, 230);
                pose.mulPose(Axis.ZP.rotationDegrees(-timeSec * 310f));
                renderArcaneRing(glowVc, pose, portalSize * 0.62f, 0.035f, 255, 235, 160, 240);
                pose.popPose();
            }

            // 3d. Flowing golden/rarity light ribbon trail behind the orbiting card (Phase 2)
            if (orbitT >= 0f) {
                float loops = 3.0f;
                for (int s = 1; s <= 18; s++) {
                    float backT = orbitT - s * 0.011f;
                    if (backT < 0f) break;
                    float ba = startRad + backT * loops * (float) (Math.PI * 2.0);
                    float br = 1.55f + (float) Math.sin(backT * Math.PI * 3.0) * 0.22f - (backT > 0.85f ? ((backT - 0.85f) / 0.15f) * 0.45f : 0f);
                    float tx = (float) Math.cos(ba) * br;
                    float tz = (float) Math.sin(ba) * br;
                    float ty = 1.25f + (float) Math.sin(ba * 2.0 - startRad) * 0.36f + (float) Math.sin(backT * Math.PI) * 0.28f;
                    float fade = 1f - (s / 19f);
                    float sz = 0.05f + fade * 0.08f;
                    int ta = (int) (180 * fade * fade);
                    boolean gold = (s % 2 == 0);
                    CardRenderUtil.renderBox(glowVc, pose, tx - sz, ty - sz * 0.6f, tz - sz, tx + sz, ty + sz * 0.6f, tz + sz,
                            gold ? 255 : ar, gold ? 225 : ag, gold ? 130 : ab, ta, CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
                }
            }

            pose.popPose();
        }
        buffers.endBatch();
    }

    private static void renderCardAuraFrame(VertexConsumer vc, PoseStack pose, float hw, float hh, float pad, int r, int g, int b, int a) {
        float hd = 0.018f;
        // Top & bottom luminous bars
        CardRenderUtil.renderBox(vc, pose, -hw - pad, hh, -hd, hw + pad, hh + pad, hd, r, g, b, a, CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        CardRenderUtil.renderBox(vc, pose, -hw - pad, -hh - pad, -hd, hw + pad, -hh, hd, r, g, b, a, CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        // Left & right luminous bars
        CardRenderUtil.renderBox(vc, pose, -hw - pad, -hh, -hd, -hw, hh, hd, r, g, b, a, CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        CardRenderUtil.renderBox(vc, pose, hw, -hh, -hd, hw + pad, hh, hd, r, g, b, a, CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
    }

    private static void renderArcaneRing(VertexConsumer vc, PoseStack pose, float radius, float thick, int r, int g, int b, int a) {
        int segs = 12;
        for (int i = 0; i < segs; i++) {
            float a1 = (float) (i * Math.PI * 2.0 / segs);
            float a2 = (float) ((i + 1) * Math.PI * 2.0 / segs);
            float mx = (float) Math.cos((a1 + a2) * 0.5f) * radius;
            float mz = (float) Math.sin((a1 + a2) * 0.5f) * radius;
            float segLen = radius * (float) Math.PI / segs;
            pose.pushPose();
            pose.translate(mx, 0f, mz);
            pose.mulPose(Axis.YP.rotationDegrees((float) -Math.toDegrees((a1 + a2) * 0.5f)));
            CardRenderUtil.renderBox(vc, pose, -thick, -thick * 0.5f, -segLen, thick, thick * 0.5f, segLen,
                    r, g, b, a, CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }
    }

    /**
     * Renders Phase 3 (card drops cleanly into player's first-person hand!)
     * and Phase 4 (shrinks & curves smoothly into the player's hotbar/inventory with flash burst!).
     */
    public static void renderHudCatchAndAbsorb(GuiGraphics g, int screenW, int screenH) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        AnimInstance inst = ACTIVE.get(mc.player.getId());
        if (inst == null) return;

        long elapsed = System.currentTimeMillis() - inst.startMs();
        if (elapsed < PHASE2_ORBIT_END_MS || elapsed >= TOTAL_DURATION_MS) return;

        CardDefinition def = ModCards.get(inst.cardId());
        if (def == null) return;

        float handX = screenW * 0.72f;
        float handY = screenH * 0.58f;
        float hotbarX = screenW * 0.50f;
        float hotbarY = screenH - 18f;

        float drawX, drawY, scale, glowAlpha;
        if (elapsed < PHASE3_HAND_END_MS) {
            // Phase 3: Drop smoothly from upper-center right into the player's hand!
            float t = (elapsed - PHASE2_ORBIT_END_MS) / (float) (PHASE3_HAND_END_MS - PHASE2_ORBIT_END_MS);
            float ease = 1f - (1f - t) * (1f - t) * (1f - t);
            drawX = Mth.lerp(ease, screenW * 0.52f, handX);
            drawY = Mth.lerp(ease, -45f, handY);
            scale = Mth.lerp(ease, 1.35f, 1.0f);
            glowAlpha = 0.35f + 0.35f * (1f - t);
        } else {
            // Phase 4: Pulse bright, curve down into the hotbar/inventory, shrink & absorb!
            float t = (elapsed - PHASE3_HAND_END_MS) / (float) (TOTAL_DURATION_MS - PHASE3_HAND_END_MS);
            float ease = t * t;
            drawX = Mth.lerp(ease, handX, hotbarX);
            drawY = Mth.lerp(ease, handY, hotbarY) - (float) Math.sin(t * Math.PI) * 32f;
            scale = Mth.lerp(ease, 1.0f, 0.12f);
            glowAlpha = (float) Math.sin(t * Math.PI) * 0.85f;

            // Expanding golden absorption pulse ring right over hotbar near end!
            if (t > 0.65f) {
                float bt = (t - 0.65f) / 0.35f;
                int rx = (int) (14 + bt * 56);
                int ry = Math.max(6, rx / 2);
                int alpha = (int) ((1f - bt) * 220);
                int rgb = (alpha << 24) | (def.rarity().rgb & 0xFFFFFF);
                int goldRgb = ((int) ((1f - bt) * 200) << 24) | 0xFFE88A;
                int cx = (int) hotbarX;
                int cy = (int) hotbarY;
                int th = 2;
                g.fill(cx - rx, cy - ry, cx + rx, cy - ry + th, rgb);
                g.fill(cx - rx, cy + ry - th, cx + rx, cy + ry, rgb);
                g.fill(cx - rx, cy - ry, cx - rx + th, cy + ry, rgb);
                g.fill(cx + rx - th, cy - ry, cx + rx, cy + ry, rgb);
                int irx = Math.max(4, rx - 8);
                int iry = Math.max(3, ry - 4);
                g.fill(cx - irx, cy - iry, cx + irx, cy - iry + 1, goldRgb);
                g.fill(cx - irx, cy + iry - 1, cx + irx, cy + iry, goldRgb);
            }
        }

        int cw = Math.max(4, (int) (78 * scale));
        int ch = Math.max(4, (int) (104 * scale));
        int x = (int) drawX - cw / 2;
        int y = (int) drawY - ch / 2;

        // Luminous aura behind caught card
        int ga = (int) (Mth.clamp(glowAlpha, 0f, 1f) * 180);
        g.fill(x - 5, y - 5, x + cw + 5, y + ch + 5, (ga << 24) | (def.rarity().rgb & 0xFFFFFF));
        g.fill(x - 2, y - 2, x + cw + 2, y + ch + 2, 0xFF000000 | def.rarity().rgb);
        g.blit(def.frontTexture(), x, y, 0, 0, cw, ch, cw, ch);

        RenderSystem.enableBlend();
        float u = (System.currentTimeMillis() % 2400L) / 2400f;
        g.setColor(1f, 1f, 1f, 0.32f);
        g.blit(CardDefinition.FOIL_TEXTURE, x, y, (int) (u * 64), 0, cw, ch, 64, 64);
        g.setColor(1f, 1f, 1f, 1f);
        RenderSystem.disableBlend();
    }

    private QuestUnlockAnimator() {}
}
