package com.fatgoats.tcg.client.render;

import com.fatgoats.tcg.FatGoatsMod;
import com.fatgoats.tcg.data.CardDefinition;
import com.fatgoats.tcg.data.ModCards;
import com.fatgoats.tcg.network.S2CCrackerShowPacket;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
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

import java.util.Iterator;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Full-immersion Thor's Hammer Card Cracker (De-Slaber) Cinematic!
 *   0.00 - 1.05s : Graded slab flies up into air; local player switches to 3rd person
 *   1.05 - 2.50s : Sculpted 3D Mjölnir (Thor's Hammer) rises & charges crackling cyan lightning!
 *   2.50s        : SLAM! Hammer smashes slab, lightning strikes, 32 glass shards shatter everywhere!
 *   2.50 - 4.70s : Freed raw card shines in the air with floating text
 *   4.70 - 6.20s : Restores 1st person camera; card swoops into hand/hotbar & absorbs into inventory!
 */
@Mod.EventBusSubscriber(modid = FatGoatsMod.MODID, value = Dist.CLIENT)
public final class CrackerSkyRenderer {
    private static final long LAUNCH_END_MS = 1050L;
    private static final long SLAM_MS = 2500L;
    private static final long FIRST_PERSON_MS = 4700L;
    private static final long TOTAL_MS = 6200L;

    private record CrackInstance(
            int entityId,
            double startX, double startY, double startZ,
            double ax, double ay, double az,
            float yawDeg,
            String cardId,
            boolean foil,
            int oldGrade,
            long startMs
    ) {}

    private static final List<CrackInstance> SHOWS = new CopyOnWriteArrayList<>();
    private static CameraType savedCamera = null;
    private static boolean cameraSwitched = false;

    public static void trigger(S2CCrackerShowPacket pkt) {
        Minecraft mc = Minecraft.getInstance();
        double sx = pkt.ax(), sy = pkt.ay() - 1.5, sz = pkt.az();
        if (mc.level != null) {
            Entity e = mc.level.getEntity(pkt.entityId());
            if (e != null) {
                sx = e.getX();
                sy = e.getY() + 1.35;
                sz = e.getZ();
            }
        }
        if (mc.player != null && mc.player.getId() == pkt.entityId() && !cameraSwitched) {
            savedCamera = mc.options.getCameraType();
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            cameraSwitched = true;
        }
        SHOWS.add(new CrackInstance(
                pkt.entityId(), sx, sy, sz,
                pkt.ax(), pkt.ay(), pkt.az(), pkt.yawDeg(),
                pkt.cardId(), pkt.foil(), pkt.oldGrade(),
                System.currentTimeMillis()
        ));
    }

    private static void restoreCamera() {
        if (cameraSwitched) {
            Minecraft mc = Minecraft.getInstance();
            if (savedCamera != null) mc.options.setCameraType(savedCamera);
            savedCamera = null;
            cameraSwitched = false;
        }
    }

    public static float getScreenFlashAlpha() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || SHOWS.isEmpty()) return 0f;
        long now = System.currentTimeMillis();
        float best = 0f;
        for (CrackInstance s : SHOWS) {
            long elapsed = now - s.startMs();
            if (elapsed >= SLAM_MS && elapsed < SLAM_MS + 380L) {
                double dist = mc.player.position().distanceTo(new Vec3(s.ax(), s.ay(), s.az()));
                if (dist > 28.0) continue;
                float falloff = (float) Math.max(0.25, 1.0 - dist / 28.0);
                float t = (elapsed - SLAM_MS) / 380f;
                best = Math.max(best, (1f - t) * (1f - t) * 0.75f * falloff);
            }
        }
        return best;
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            SHOWS.clear();
            restoreCamera();
            return;
        }
        int localId = mc.player.getId();
        long now = System.currentTimeMillis();
        boolean localStillThird = false;
        Iterator<CrackInstance> it = SHOWS.iterator();
        while (it.hasNext()) {
            CrackInstance s = it.next();
            long elapsed = now - s.startMs();
            if (s.entityId() == localId && elapsed < FIRST_PERSON_MS) localStillThird = true;
            if (elapsed >= TOTAL_MS) SHOWS.remove(s);
        }
        if (cameraSwitched && !localStillThird) restoreCamera();
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        SHOWS.clear();
        restoreCamera();
    }

    @SubscribeEvent
    public static void onRenderWorld(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) return;
        if (SHOWS.isEmpty()) return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;

        Vec3 camPos = event.getCamera().getPosition();
        float partialTick = event.getPartialTick();
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        Font font = mc.font;
        long now = System.currentTimeMillis();
        float timeSec = com.fatgoats.tcg.client.screen.VaultTheme.seconds();

        for (CrackInstance s : SHOWS) {
            long elapsed = now - s.startMs();
            if (elapsed < 0 || elapsed >= FIRST_PERSON_MS) continue;
            CardDefinition def = ModCards.get(s.cardId());
            if (def == null) continue;

            // Live player entity position so Thor's Hammer stays physically glued to the player's right hand!
            Entity owner = mc.level.getEntity(s.entityId());
            double pX = s.startX(), pY = s.startY() - 1.35, pZ = s.startZ();
            if (owner != null) {
                pX = Mth.lerp(partialTick, owner.xo, owner.getX());
                pY = Mth.lerp(partialTick, owner.yo, owner.getY());
                pZ = Mth.lerp(partialTick, owner.zo, owner.getZ());
            }

            // Render Thor's Hammer ATTACHED directly to the player's right hand/shoulder, bashing straight into the slab!
            if (elapsed >= 400L && elapsed < SLAM_MS + 900L) {
                renderHeldThorsHammer(pose, buffers, camPos, pX, pY, pZ, s.yawDeg(), elapsed, timeSec);
            }

            pose.pushPose();
            pose.translate(s.ax() - camPos.x, s.ay() - camPos.y, s.az() - camPos.z);
            pose.mulPose(Axis.YP.rotationDegrees(180f - s.yawDeg()));

            // 1. Compute card/slab motion
            float cx = 0f, cy = 0f, cz = 0f, cardYaw = 0f, cardRoll = 0f, cardScale = 1.18f;
            int shownGrade = elapsed < SLAM_MS ? s.oldGrade() : 0; // Glass shatters away AT SLAM!

            if (elapsed < LAUNCH_END_MS) {
                float t = elapsed / (float) LAUNCH_END_MS;
                float ease = 1f - (1f - t) * (1f - t) * (1f - t);
                double rad = Math.toRadians(-(180f - s.yawDeg()));
                double ox = (s.startX() - s.ax()) * (1.0 - ease);
                double oz = (s.startZ() - s.az()) * (1.0 - ease);
                cx = (float) (ox * Math.cos(rad) + oz * Math.sin(rad));
                cz = (float) (-ox * Math.sin(rad) + oz * Math.cos(rad));
                cy = (float) ((s.startY() - s.ay()) * (1.0 - ease) + Math.sin(t * Math.PI) * 0.55);
                cardYaw = (1f - ease) * 540f;
                cardScale = Mth.lerp(ease, 0.55f, 1.18f);
            } else if (elapsed < SLAM_MS) {
                float ct = (elapsed - LAUNCH_END_MS) / (float) (SLAM_MS - LAUNCH_END_MS);
                cx = (float) Math.sin(elapsed * 0.08) * (0.02f + ct * 0.05f);
                cy = (float) Math.sin(timeSec * 2.8f) * 0.05f;
                cardYaw = (float) Math.sin(elapsed * 0.025) * 8f;
            } else {
                float st = (elapsed - SLAM_MS) / (float) (FIRST_PERSON_MS - SLAM_MS);
                float pop = st < 0.18f ? (1f + (float) Math.sin((st / 0.18f) * Math.PI) * 0.30f) : 1f;
                cy = (float) Math.sin(timeSec * 2.6f) * 0.07f;
                cardYaw = (float) Math.sin(timeSec * 1.6f) * 10f;
                cardScale = 1.28f * pop;
            }

            // 2. Render solid 3D Card (slab before slam -> pristine raw card after slam!)
            pose.pushPose();
            pose.translate(cx, cy, cz);
            pose.mulPose(Axis.YP.rotationDegrees(cardYaw));
            pose.mulPose(Axis.ZP.rotationDegrees(cardRoll));
            pose.scale(cardScale, cardScale, cardScale);
            CardRenderUtil.renderCard3D(pose, buffers, def, false, s.foil(), shownGrade,
                    CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, timeSec);
            pose.popPose();

            // 4. Translucent Lightning Arcs, Shockwaves & 32 Shattering Acrylic Glass Shards!
            VertexConsumer glowVc = buffers.getBuffer(RenderType.entityTranslucent(CardRenderUtil.WHITE));

            // Jagged charging lightning beam from sky onto hammer before slam!
            if (elapsed >= LAUNCH_END_MS && elapsed < SLAM_MS + 280L) {
                float lx = 0f;
                for (int seg = 0; seg < 10; seg++) {
                    float y1 = 0.6f + seg * 1.1f;
                    float y2 = y1 + 1.15f;
                    float nx = ((float) Math.sin(elapsed * 0.05 + seg * 2.7)) * 0.32f;
                    CardRenderUtil.renderBox(glowVc, pose, Math.min(lx, nx) - 0.05f, y1, cz - 0.05f,
                            Math.max(lx, nx) + 0.05f, y2, cz + 0.05f, 125, 228, 255, 220,
                            CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
                    lx = nx;
                }
            }

            // HUGE Slam shockwaves & 32 spinning translucent glass shards!
            if (elapsed >= SLAM_MS) {
                long sinceSlam = elapsed - SLAM_MS;
                if (sinceSlam < 1400L) {
                    float et = sinceSlam / 1400f;
                    float alpha = Math.max(0f, (1f - et) * (1f - et));
                    pose.pushPose();
                    pose.translate(cx, cy, cz);
                    renderRing(glowVc, pose, 0.5f + et * 5.2f, 0.14f * (1f - et * 0.5f), 118, 228, 255, (int) (235 * alpha));
                    pose.mulPose(Axis.XP.rotationDegrees(72f));
                    renderRing(glowVc, pose, 0.4f + et * 4.2f, 0.10f * (1f - et * 0.5f), 255, 232, 130, (int) (220 * alpha));
                    pose.popPose();

                    // 32 bursting acrylic glass shards tumbling with gravity!
                    for (int k = 0; k < 32; k++) {
                        float theta = k * 2.39996f;
                        float phi = -0.6f + (k % 8) * 0.22f;
                        float speed = (2.8f + (k % 5) * 0.85f)*(1f-.26f*et);
                        float sx = (float) (Math.cos(theta) * Math.cos(phi)) * speed * et;
                        float sy = (float) Math.sin(phi) * speed * et + 1.1f * et - 2.6f * et * et;
                        float sz = (float) (Math.sin(theta) * Math.cos(phi)) * speed * et;
                        float sw = (0.12f + (k % 3) * 0.05f)*(1f-et*et);
                        pose.pushPose();
                        pose.translate(cx + sx, cy + sy, cz + sz);
                        pose.mulPose(Axis.XP.rotationDegrees(et * (280f + k * 22f)));
                        pose.mulPose(Axis.ZP.rotationDegrees(et * (190f + k * 17f)));
                        boolean goldTop = (k % 5 == 0);
                        CardRenderUtil.renderBox(glowVc, pose, -sw, -sw * 0.5f, -0.02f, sw, sw * 0.5f, 0.02f,
                                goldTop ? 255 : 210, goldTop ? 215 : 242, goldTop ? 102 : 255, (int) (220 * (1f - et * 0.6f)),
                                CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
                        pose.popPose();
                    }
                }

                // Glowing gold aura around the freed raw card!
                pose.pushPose();
                pose.translate(cx, cy, cz);
                pose.mulPose(Axis.YP.rotationDegrees(cardYaw));
                pose.scale(cardScale, cardScale, cardScale);
                float hw = 0.39f, hh = 0.515f, pad = 0.055f, hd = 0.020f;
                CardRenderUtil.renderBox(glowVc, pose, -hw - pad, hh, -hd, hw + pad, hh + pad, hd, 255, 224, 118, 175, CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
                CardRenderUtil.renderBox(glowVc, pose, -hw - pad, -hh - pad, -hd, hw + pad, -hh, hd, 255, 224, 118, 175, CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
                CardRenderUtil.renderBox(glowVc, pose, -hw - pad, -hh, -hd, -hw, hh, hd, 255, 224, 118, 175, CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
                CardRenderUtil.renderBox(glowVc, pose, hw, -hh, -hd, hw + pad, hh, hd, 255, 224, 118, 175, CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
                pose.popPose();
            }

            // 5. Crisp readable floating sky text!
            if (elapsed >= LAUNCH_END_MS && elapsed < SLAM_MS) {
                drawText(pose, buffers, font, "⚡ CRACKING PSA " + s.oldGrade() + " SLAB... ⚡", 0f, 1.55f, 0.2f, 0.026f, 0xFF8CE6FF);
            } else if (elapsed >= SLAM_MS) {
                drawText(pose, buffers, font, "⚡ SHATTERED! READY TO RE-GRADE! ⚡", 0f, 1.48f, 0.2f, 0.026f, 0xFFFFE57F);
                drawText(pose, buffers, font, def.name(), 0f, -1.16f, 0.2f, 0.024f, 0xFFFFFFFF);
            }

            pose.popPose();
        }
        buffers.endBatch();
    }

    /**
     * Sculpted 3D Mjölnir (Thor's Hammer) HELD directly in the player's right hand!
     * Raises back high over the player's head, then SWINGS straight FORWARD to physically
     * bash into the floating acrylic slab right at SLAM_MS!
     */
    private static void renderHeldThorsHammer(PoseStack pose, MultiBufferSource.BufferSource buffers,
                                              Vec3 camPos, double pX, double pY, double pZ,
                                              float yawDeg, long elapsed, float timeSec) {
        float pitch;
        float gripForward;
        float gripUp;
        float scale = 1.15f;

        if (elapsed < SLAM_MS - 240L) {
            // Wind back HIGH overhead behind the player's head while charging lightning!
            float wt = (elapsed - 400L) / (float) ((SLAM_MS - 240L) - 400L);
            float ease = 1f - (1f - wt) * (1f - wt);
            pitch = Mth.lerp(ease, 18f, -42f);
            gripForward = Mth.lerp(ease, 0.25f, 0.08f);
            gripUp = Mth.lerp(ease, 1.05f, 1.48f);
            scale = Mth.lerp(Math.min(1f, wt * 2.5f), 0.35f, 1.18f);
        } else if (elapsed < SLAM_MS) {
            // EXPLOSIVE OVERHEAD BASH STRAIGHT FORWARD INTO THE SLAB!
            float st = (elapsed - (SLAM_MS - 240L)) / 240f;
            float ease = st * st;
            pitch = Mth.lerp(ease, -42f, 88f); // +88° drives the steel head horizontally straight into slab!
            gripForward = Mth.lerp(ease, 0.08f, 0.58f);
            gripUp = Mth.lerp(ease, 1.48f, 1.24f);
            scale = 1.22f;
        } else {
            // Impact recoil & fade out into lightning!
            float rt = (elapsed - SLAM_MS) / 900f;
            pitch = Mth.lerp(Math.min(1f, rt * 2.2f), 88f, 48f);
            gripForward = 0.58f - rt * 0.25f;
            gripUp = 1.24f - rt * 0.15f;
            scale = 1.22f * Math.max(0.01f, 1f - rt);
        }

        // Local player-aligned frame: +Z points STRAIGHT from player toward the slab, -X is player's RIGHT hand!
        pose.pushPose();
        pose.translate(pX - camPos.x, pY - camPos.y, pZ - camPos.z);
        pose.mulPose(Axis.YP.rotationDegrees(-yawDeg));
        pose.translate(-0.36f, gripUp, gripForward); // Player's right hand grip anchor!
        pose.mulPose(Axis.XP.rotationDegrees(pitch));
        pose.scale(scale, scale, scale);

        VertexConsumer vc = buffers.getBuffer(RenderType.entitySolid(CardRenderUtil.WHITE));
        int L = CardRenderUtil.FULL_BRIGHT;
        int O = OverlayTexture.NO_OVERLAY;

        // Leather-wrapped handle extending from player's grip (y=0) UP to massive steel head (y=0.95)!
        CardRenderUtil.renderBox(vc, pose, -0.05f, -0.18f, -0.05f, 0.05f, 0.85f, 0.05f, 118, 76, 44, 255, L, O);
        // Golden pommel below hand + grip guard ring
        CardRenderUtil.renderBox(vc, pose, -0.075f, -0.26f, -0.075f, 0.075f, -0.18f, 0.075f, 238, 198, 86, 255, L, O);
        CardRenderUtil.renderBox(vc, pose, -0.065f, 0.18f, -0.065f, 0.065f, 0.24f, 0.065f, 238, 198, 86, 255, L, O);
        // Massive forged Uru-steel hammerhead right at end of handle (y=0.78..1.28)!
        CardRenderUtil.renderBox(vc, pose, -0.34f, 0.78f, -0.24f, 0.34f, 1.28f, 0.24f, 168, 178, 196, 255, L, O);
        CardRenderUtil.renderBox(vc, pose, -0.38f, 0.83f, -0.20f, -0.34f, 1.23f, 0.20f, 108, 118, 136, 255, L, O);
        CardRenderUtil.renderBox(vc, pose, 0.34f, 0.83f, -0.20f, 0.38f, 1.23f, 0.20f, 108, 118, 136, 255, L, O);
        // Glowing electric-cyan rune strip pulsing across hammerhead!
        int pulse = (int) (185 + 70 * Math.sin(timeSec * 16f));
        CardRenderUtil.renderBox(vc, pose, -0.35f, 0.99f, -0.25f, 0.35f, 1.07f, 0.25f, 110, Math.min(255, pulse + 40), 255, 255, L, O);
        pose.popPose();
    }

    /** Phases 4.7s..6.2s: Freed raw card swoops into first-person hand & absorbs into hotbar/inventory! */
    public static void renderHudAbsorb(GuiGraphics g, int screenW, int screenH) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || SHOWS.isEmpty()) return;
        int localId = mc.player.getId();
        long now = System.currentTimeMillis();

        for (CrackInstance s : SHOWS) {
            if (s.entityId() != localId) continue;
            long elapsed = now - s.startMs();
            if (elapsed < FIRST_PERSON_MS || elapsed >= TOTAL_MS) continue;
            CardDefinition def = ModCards.get(s.cardId());
            if (def == null) continue;

            float t = (elapsed - FIRST_PERSON_MS) / (float) (TOTAL_MS - FIRST_PERSON_MS);
            float ease = t * t;
            float drawX = Mth.lerp(ease, screenW * 0.68f, screenW * 0.50f);
            float drawY = Mth.lerp(ease, screenH * 0.42f, screenH - 18f) - (float) Math.sin(t * Math.PI) * 34f;
            float scale = Mth.lerp(ease, 1.15f, 0.14f);

            int cw = Math.max(4, (int) (78 * scale));
            int ch = Math.max(4, (int) (104 * scale));
            int x = (int) drawX - cw / 2;
            int y = (int) drawY - ch / 2;

            g.fill(x - 4, y - 4, x + cw + 4, y + ch + 4, 0xAAFFE57F);
            g.blit(def.frontTexture(), x, y, 0, 0, cw, ch, cw, ch);
            if (s.foil()) {
                RenderSystem.enableBlend();
                float u = (now % 2400L) / 2400f;
                g.setColor(1f, 1f, 1f, 0.30f);
                g.blit(CardDefinition.FOIL_TEXTURE, x, y, (int) (u * 64), 0, cw, ch, 64, 64);
                g.setColor(1f, 1f, 1f, 1f);
                RenderSystem.disableBlend();
            }
            if (t > 0.65f) {
                float bt = (t - 0.65f) / 0.35f;
                int rx = (int) (14 + bt * 52);
                int ry = Math.max(6, rx / 2);
                int col = ((int) ((1f - bt) * 220) << 24) | 0x8CE6FF;
                int cx = screenW / 2, cy = screenH - 18;
                g.fill(cx - rx, cy - ry, cx + rx, cy - ry + 2, col);
                g.fill(cx - rx, cy + ry - 2, cx + rx, cy + ry, col);
                g.fill(cx - rx, cy - ry, cx - rx + 2, cy + ry, col);
                g.fill(cx + rx - 2, cy - ry, cx + rx, cy + ry, col);
            }
            return;
        }
    }

    private static void drawText(PoseStack pose, MultiBufferSource buffers, Font font,
                                 String text, float x, float y, float z, float scale, int color) {
        pose.pushPose();
        pose.translate(x, y, z);
        float halfW = (font.width(text) * scale) / 2f + scale * 3.8f;
        VertexConsumer plaque = buffers.getBuffer(RenderType.entitySolid(CardRenderUtil.WHITE));
        CardRenderUtil.renderBox(plaque, pose, -halfW, -scale * 10.6f, -0.07f, halfW, scale * 2.6f, -0.03f,
                7, 9, 18, 255, CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        pose.scale(scale, -scale, 1.0f);
        font.drawInBatch(text, -font.width(text) / 2f, 0f, color, false, pose.last().pose(), buffers,
                Font.DisplayMode.NORMAL, 0, CardRenderUtil.FULL_BRIGHT);
        pose.popPose();
    }

    private static void renderRing(VertexConsumer vc, PoseStack pose, float radius, float thick, int r, int g, int b, int a) {
        int segs = 16;
        for (int i = 0; i < segs; i++) {
            float a1 = (float) (i * Math.PI * 2.0 / segs);
            float a2 = (float) ((i + 1) * Math.PI * 2.0 / segs);
            float mx = (float) Math.cos((a1 + a2) * 0.5f) * radius;
            float my = (float) Math.sin((a1 + a2) * 0.5f) * radius;
            float segLen = radius * (float) Math.PI / segs;
            pose.pushPose();
            pose.translate(mx, my, 0f);
            pose.mulPose(Axis.ZP.rotationDegrees((float) Math.toDegrees((a1 + a2) * 0.5f)));
            CardRenderUtil.renderBox(vc, pose, -thick, -segLen, -thick * 0.5f, thick, segLen, thick * 0.5f,
                    r, g, b, a, CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }
    }

    private CrackerSkyRenderer() {}
}
