package com.fatgoats.tcg.client.render;

import com.fatgoats.tcg.FatGoatsMod;
import com.fatgoats.tcg.data.CardDefinition;
import com.fatgoats.tcg.data.ModCards;
import com.fatgoats.tcg.network.S2CBoosterShowPacket;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Iterator;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Full-immersion world-space 3D Sky Booster Pack Explosion Renderer!
 * Visible to the opener AND every nearby player in multiplayer with ZERO boxy GUI:
 *   0.0 - 1.05s : Pack rockets upward from opener's hands into the sky
 *   1.05 - 1.90s: Pack vibrates & charges with shrinking glowing rings
 *   1.90s       : HUGE shockwave + 36-shard radial explosion! (Zero block/entity damage)
 *   1.90 - 2.60s: 3 giant 3D beveled cards shoot outward in a dramatic sky arc
 *   2.70 / 3.70 / 4.80s: Cards flip & reveal one by one with radiant halos & floating sky text
 *   4.80 - 8.60s: Majestic hover in the open sky for everyone to admire
 *   8.60 - 9.60s: Dissolve upward in golden sparkles
 */
@Mod.EventBusSubscriber(modid = FatGoatsMod.MODID, value = Dist.CLIENT)
public final class BoosterSkyRenderer {
    private static final ResourceLocation PACK_TEX = new ResourceLocation("fatgoats", "textures/item/booster_pack.png");

    private static final long LAUNCH_END_MS = 1100L;
    private static final long EXPLODE_MS = 2100L;
    private static final long REVEAL0_MS = 2900L;
    private static final long REVEAL1_MS = 3900L;
    private static final long REVEAL2_MS = 5100L;
    private static final long FADE_START_MS = 9800L;
    private static final long TOTAL_MS = 11200L;

    private static final float[] SLOT_X = {-2.85f, 0.0f, 2.85f};
    private static final float[] SLOT_Y = {0.12f, 0.58f, 0.12f};
    private static final long[] REVEAL_TIMES = {REVEAL0_MS, REVEAL1_MS, REVEAL2_MS};

    private record ShowInstance(
            int entityId,
            String openerName,
            double startX, double startY, double startZ,
            double ax, double ay, double az,
            float yawDeg,
            String[] ids,
            boolean[] foils,
            boolean[] isNew,
            int[] finishes,
            long startMs
    ) {}

    private static final List<ShowInstance> SHOWS = new CopyOnWriteArrayList<>();

    public static void trigger(S2CBoosterShowPacket pkt) {
        Minecraft mc = Minecraft.getInstance();
        double sx = pkt.x();
        double sy = pkt.y() - 1.5;
        double sz = pkt.z();
        if (mc.level != null) {
            Entity e = mc.level.getEntity(pkt.entityId());
            if (e != null) {
                sx = e.getX();
                sy = e.getY() + 1.35;
                sz = e.getZ();
            }
        }
        SHOWS.add(new ShowInstance(
                pkt.entityId(), pkt.openerName(),
                sx, sy, sz, pkt.x(), pkt.y(), pkt.z(), pkt.yawDeg(),
                new String[]{pkt.id0(), pkt.id1(), pkt.id2()},
                new boolean[]{pkt.foil0(), pkt.foil1(), pkt.foil2()},
                new boolean[]{pkt.new0(), pkt.new1(), pkt.new2()},
                new int[]{pkt.finish0(), pkt.finish1(), pkt.finish2()},
                System.currentTimeMillis()
        ));
    }

    /** Brief subtle screen flash intensity (0..1) when a nearby pack detonates. */
    public static float getScreenFlashAlpha() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || SHOWS.isEmpty()) return 0f;
        long now = System.currentTimeMillis();
        float best = 0f;
        for (ShowInstance s : SHOWS) {
            long elapsed = now - s.startMs();
            if (elapsed >= EXPLODE_MS && elapsed < EXPLODE_MS + 420L) {
                double dist = mc.player.position().distanceTo(new Vec3(s.ax(), s.ay(), s.az()));
                if (dist > 28.0) continue;
                float falloff = (float) Math.max(0.25, 1.0 - dist / 28.0);
                float t = (elapsed - EXPLODE_MS) / 420f;
                best = Math.max(best, (1f - t) * (1f - t) * 0.65f * falloff);
            }
        }
        return best;
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        SHOWS.clear();
    }

    @SubscribeEvent
    public static void onRenderWorld(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) return;
        if (SHOWS.isEmpty()) return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;

        Vec3 camPos = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        Font font = mc.font;
        long now = System.currentTimeMillis();
        float timeSec = com.fatgoats.tcg.client.screen.VaultTheme.seconds();

        Iterator<ShowInstance> it = SHOWS.iterator();
        while (it.hasNext()) {
            ShowInstance s = it.next();
            long elapsed = now - s.startMs();
            if (elapsed >= TOTAL_MS) {
                SHOWS.remove(s);
                continue;
            }
            if (elapsed < 0) continue;

            pose.pushPose();
            pose.translate(s.ax() - camPos.x, s.ay() - camPos.y, s.az() - camPos.z);
            // Local space: +Z faces opener, +X points RIGHT from opener's perspective, +Y points UP!
            pose.mulPose(Axis.YP.rotationDegrees(180f - s.yawDeg()));

            if (elapsed < EXPLODE_MS) {
                renderLaunchAndCharge(pose, buffers, font, s, elapsed, timeSec, camPos);
            } else {
                renderExplosionAndCards(pose, buffers, font, s, elapsed, timeSec);
            }

            pose.popPose();
        }
        buffers.endBatch();
    }

    private static void renderLaunchAndCharge(PoseStack pose, MultiBufferSource.BufferSource buffers, Font font,
                                              ShowInstance s, long elapsed, float timeSec, Vec3 camPos) {
        float px, py, pz, scale, spinY, shakeX = 0f, shakeY = 0f;

        if (elapsed < LAUNCH_END_MS) {
            float t = elapsed / (float) LAUNCH_END_MS;
            float ease = 1f - (1f - t) * (1f - t) * (1f - t);
            // Compute start offset in rotated anchor space by translating in world first
            double ox = (s.startX() - s.ax()) * (1.0 - ease);
            double oy = (s.startY() - s.ay()) * (1.0 - ease) + Math.sin(t * Math.PI) * 0.9;
            double oz = (s.startZ() - s.az()) * (1.0 - ease);

            // Rotate offset cleanly by inverse of (180 - yaw)
            double rad = Math.toRadians(-(180f - s.yawDeg()));
            px = (float) (ox * Math.cos(rad) + oz * Math.sin(rad));
            pz = (float) (-ox * Math.sin(rad) + oz * Math.cos(rad));
            py = (float) oy;
            scale = Mth.lerp(ease, 0.55f, 1.85f);
            spinY = (1f - ease) * 540f;
        } else {
            // Rapid escalating wobble & swell before detonation!
            float ct = (elapsed - LAUNCH_END_MS) / (float) (EXPLODE_MS - LAUNCH_END_MS);
            float amp = 0.04f + ct * ct * 0.16f;
            shakeX = (float) Math.sin(elapsed * 0.09) * amp;
            shakeY = (float) Math.cos(elapsed * 0.12) * amp;
            px = shakeX;
            py = shakeY + (float) Math.sin(ct * Math.PI) * 0.18f;
            pz = 0f;
            scale = 1.85f + ct * 0.42f;
            spinY = (float) Math.sin(elapsed * 0.03) * (10f + ct * 22f);
        }

        // 1. Solid 3D Booster Pack Packet first!
        pose.pushPose();
        pose.translate(px, py, pz);
        pose.mulPose(Axis.YP.rotationDegrees(spinY));
        pose.scale(scale, scale, scale);
        renderPack3D(pose, buffers, timeSec);
        pose.popPose();

        // 2. Swirling rising launch trail OR supernova charging vortex rings + inner sphere!
        VertexConsumer glowVc = buffers.getBuffer(RenderType.entityTranslucent(CardRenderUtil.WHITE));
        if (elapsed < LAUNCH_END_MS) {
            float lt = elapsed / (float) LAUNCH_END_MS;
            for (int k = 0; k < 8; k++) {
                float ang = timeSec * 12f + k * 0.785f;
                float tr = 0.28f + (1f - lt) * 0.16f;
                float tx = px + Mth.cos(ang) * tr;
                float ty = py - k * 0.24f;
                float tz = pz + Mth.sin(ang) * tr;
                float ts = 0.08f * (1f - k * 0.09f);
                CardRenderUtil.renderBox(glowVc, pose, tx - ts, ty - ts, tz - ts, tx + ts, ty + ts, tz + ts,
                        255, k % 2 == 0 ? 228 : 140, k % 2 == 0 ? 110 : 255, 220 - k * 20,
                        CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            }
        } else {
            float ct = (elapsed - LAUNCH_END_MS) / (float) (EXPLODE_MS - LAUNCH_END_MS);
            float ringR = Mth.lerp(ct, 2.6f, 0.75f);
            pose.pushPose();
            pose.translate(px, py, pz);
            // Pulsing glowing supernova core sphere building tension!
            float core = 0.35f + ct * ct * 0.95f;
            CardRenderUtil.renderBox(glowVc, pose, -core * 0.5f, -core * 0.5f, -core * 0.5f,
                    core * 0.5f, core * 0.5f, core * 0.5f, 255, 240, 175, (int) (70 + ct * 110),
                    CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            pose.mulPose(Axis.ZP.rotationDegrees(timeSec * 240f));
            renderRing(glowVc, pose, ringR, 0.065f, 255, 215, 110, (int) (145 + ct * 105));
            pose.mulPose(Axis.XP.rotationDegrees(58f));
            pose.mulPose(Axis.ZP.rotationDegrees(-timeSec * 380f));
            renderRing(glowVc, pose, ringR * 0.72f, 0.050f, 195, 120, 255, (int) (165 + ct * 85));
            pose.mulPose(Axis.YP.rotationDegrees(62f));
            renderRing(glowVc, pose, ringR * 0.52f, 0.042f, 110, 232, 255, (int) (175 + ct * 75));
            pose.popPose();

            String txt = ct > 0.62f ? "★ BREAKING OPEN! ★" : "CHARGING PACK...";
            drawFloatingText(pose, buffers, font, txt, 0f, py + scale * 0.74f + 0.36f, 0.10f, 0.032f, 0xFFFFE57F);
        }
    }

    private static void renderExplosionAndCards(PoseStack pose, MultiBufferSource.BufferSource buffers, Font font,
                                                ShowInstance s, long elapsed, float timeSec) {
        long sinceExplode = elapsed - EXPLODE_MS;
        float fadeOut = elapsed > FADE_START_MS ? Math.max(0f, 1f - (elapsed - FADE_START_MS) / (float) (TOTAL_MS - FADE_START_MS)) : 1f;
        float fadeScale = elapsed > FADE_START_MS ? (0.4f + 0.6f * fadeOut) : 1f;

        // 1. Render all 3 GIANT 3D beveled cards FIRST so glows never z-occlude artwork!
        float shootT = Mth.clamp(sinceExplode / 560f, 0f, 1f);
        float shootEase = 1f - (1f - shootT) * (1f - shootT) * (1f - shootT);

        CardDefinition[] defs = new CardDefinition[3];
        float[] cxArr = new float[3];
        float[] cyArr = new float[3];
        float[] czArr = new float[3];
        float[] scArr = new float[3];

        for (int i = 0; i < 3; i++) {
            CardDefinition def = ModCards.get(s.ids()[i]);
            defs[i] = def;
            if (def == null) continue;

            float flight = Mth.clamp((sinceExplode-65f*i)/480f,0f,1f);
            float spread = 1-(1-flight)*(1-flight)*(1-flight);
            float bob = (float) Math.sin(timeSec * 2.1f + i * 1.4f) * 0.11f;
            float rise = elapsed > FADE_START_MS ? (1f - fadeOut) * 1.15f : 0f;
            cxArr[i] = SLOT_X[i] * spread;
            cyArr[i] = SLOT_Y[i]*spread + bob*spread + rise + (float)Math.sin(flight*Math.PI)*(.42f+i*.12f);
            czArr[i] = (i == 1 ? 0.35f : 0.0f) * shootEase;

            boolean revealed = elapsed >= REVEAL_TIMES[i];
            float flipProgress = revealed ? Mth.clamp((elapsed - REVEAL_TIMES[i]) / 480f, 0f, 1f) : 0f;
            float flipEase = flipProgress*flipProgress*(3-2*flipProgress);
            // Spring overshoot lunge forward toward the player on flip reveal!
            float pop = (flipProgress > 0f && flipProgress < 1f) ? (1f + (float) Math.sin(flipProgress * Math.PI) * 0.30f) : 1f;
            float lungeZ = (flipProgress > 0f && flipProgress < 1f) ? ((float) Math.sin(flipProgress * Math.PI) * 0.95f) : 0f;
            czArr[i] += lungeZ;
            // Dramatic 540° spin-in on card back, then snappy 540° -> 0° heroic flip!
            float yawAngle = revealed ? (540f * (1f - flipEase)) : (180f + (1f - shootEase) * 720f);
            float cardTiltY = (i == 0 ? 12f : (i == 2 ? -12f : 0f)) * shootEase;
            float cardRoll = (float) Math.sin(timeSec * 1.6f + i)*2.2f*spread + (i-1)*18f*Mth.sin(flight*(float)Math.PI);

            scArr[i] = (i == 2 ? 1.92f : 1.76f) * Mth.lerp(shootEase, 0.35f, 1.0f) * pop * fadeScale;

            pose.pushPose();
            pose.translate(cxArr[i], cyArr[i], czArr[i]);
            pose.mulPose(Axis.YP.rotationDegrees(yawAngle + cardTiltY));
            pose.mulPose(Axis.ZP.rotationDegrees(cardRoll));
            pose.scale(scArr[i], scArr[i], scArr[i]);
            CardRenderUtil.renderCard3D(pose, buffers, def, false, s.foils()[i], 0,
                    CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, timeSec,
                    com.fatgoats.tcg.data.CardHelper.CardFinish.fromId(s.finishes()[i]));
            pose.popPose();
        }

        // 2. Translucent VFX layer (shockwaves, radial explosion shards, rarity aura frames!)
        VertexConsumer glowVc = buffers.getBuffer(RenderType.entityTranslucent(CardRenderUtil.WHITE));

        // HUGE TRIPLE shockwave + sky light pillar + 56 bursting 3D prism shards on explosion!
        if (sinceExplode < 1450L) {
            float et = sinceExplode / 1450f;
            float waveAlpha = Math.max(0f, (1f - et) * (1f - et));
            float r1 = 0.6f + et * 6.8f;
            float r2 = 0.4f + et * 5.2f;
            float r3 = 0.2f + et * 4.0f;

            // Vertical supernova sky pillar fading smoothly!
            float pw = (0.35f + (1f - et) * 0.95f);
            CardRenderUtil.renderBox(glowVc, pose, -pw, -3.5f, -pw * 0.6f, pw, 8.5f, pw * 0.6f,
                    255, 232, 145, (int) (135 * waveAlpha), CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);

            pose.pushPose();
            pose.mulPose(Axis.ZP.rotationDegrees(timeSec * 72f));
            renderRing(glowVc, pose, r1, 0.16f * (1f - et * 0.55f), 255, 224, 130, (int) (230 * waveAlpha));
            pose.mulPose(Axis.XP.rotationDegrees(62f));
            renderRing(glowVc, pose, r2, 0.13f * (1f - et * 0.55f), 195, 130, 255, (int) (220 * waveAlpha));
            pose.mulPose(Axis.YP.rotationDegrees(68f));
            renderRing(glowVc, pose, r3, 0.11f * (1f - et * 0.55f), 108, 232, 255, (int) (215 * waveAlpha));
            pose.popPose();

            // 56 radial flying prism shards!
            for (int k = 0; k < 56; k++) {
                float theta = (float) (k * 2.39996);
                float phi = -0.9f + (k % 10) * 0.2f;
                float speed = 3.6f + (k % 6) * 0.85f;
                float sx = (float) (Math.cos(theta) * Math.cos(phi)) * speed * et;
                float sy = (float) (Math.sin(phi)) * speed * et + (1.0f * et) - (1.9f * et * et);
                float sz = (float) (Math.sin(theta) * Math.cos(phi)) * speed * et * 0.6f;
                float szBox = (0.14f + (k % 3) * 0.055f) * (1f - et * 0.72f);
                int r = (k % 3 == 0) ? 255 : (k % 3 == 1 ? 105 : 245);
                int g = (k % 3 == 0) ? 228 : (k % 3 == 1 ? 232 : 138);
                int b = (k % 3 == 0) ? 115 : (k % 3 == 1 ? 255 : 240);
                CardRenderUtil.renderBox(glowVc, pose, sx - szBox, sy - szBox, sz - szBox,
                        sx + szBox, sy + szBox, sz + szBox, r, g, b, (int) (240 * waveAlpha),
                        CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            }
        }

        // Luminous 4-bar rarity aura frame around each revealed card + flip shockwave ring!
        for (int i = 0; i < 3; i++) {
            CardDefinition def = defs[i];
            if (def == null) continue;
            long sinceRev = elapsed - REVEAL_TIMES[i];
            // Anticipation flash beam right before each card flips!
            if (sinceRev < 0) {
                if (sinceRev > -420L) {
                    float bt = 1f + sinceRev / 420f;
                    int rCol = def.rarity().rgb;
                    CardRenderUtil.renderBox(glowVc, pose, cxArr[i] - 0.14f, -2.5f, czArr[i] - 0.08f,
                            cxArr[i] + 0.14f, 4.8f, czArr[i] + 0.08f,
                            (rCol >> 16) & 255, (rCol >> 8) & 255, rCol & 255, (int) (145 * bt),
                            CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
                } else if (i == 2) {
                    pose.pushPose();
                    pose.translate(cxArr[i], cyArr[i], czArr[i]);
                    pose.mulPose(Axis.YP.rotationDegrees(-12f));
                    pose.scale(scArr[i], scArr[i], scArr[i]);
                    renderAuraFrame(glowVc, pose, 0.39f, 0.52f, 0.05f, 185, 115, 255, (int) (130 * fadeOut));
                    pose.popPose();
                }
                continue;
            }
            int rgb = s.foils()[i] ? 0xF08CE8 : def.rarity().rgb;
            int ar = (rgb >> 16) & 0xFF;
            int ag = (rgb >> 8) & 0xFF;
            int ab = rgb & 0xFF;
            float cardTiltY = (i == 0 ? 12f : (i == 2 ? -12f : 0f)) * shootEase;

            pose.pushPose();
            pose.translate(cxArr[i], cyArr[i], czArr[i]);
            pose.mulPose(Axis.YP.rotationDegrees(cardTiltY));
            pose.scale(scArr[i], scArr[i], scArr[i]);
            renderAuraFrame(glowVc, pose, 0.39f, 0.52f, 0.055f, ar, ag, ab, (int) (185 * fadeOut));
            pose.popPose();

            // Extra-epic glowing sky pillar + orbiting crown halo for rare/foil pulls!
            if (s.foils()[i] || def.rarity().stars >= 4) {
                CardRenderUtil.renderBox(glowVc, pose, cxArr[i] - 0.16f, cyArr[i] + 0.8f, czArr[i] - 0.08f,
                        cxArr[i] + 0.16f, 5.2f, czArr[i] + 0.08f,
                        ar, ag, ab, (int) (56 * fadeOut), CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
                pose.pushPose();
                pose.translate(cxArr[i], cyArr[i] + scArr[i] * 0.58f + 0.12f, czArr[i]);
                pose.mulPose(Axis.XP.rotationDegrees(72f));
                pose.mulPose(Axis.ZP.rotationDegrees(timeSec * 110f + i * 90f));
                renderRing(glowVc, pose, 0.52f, 0.040f, ar, ag, ab, (int) (185 * fadeOut));
                pose.popPose();
            }

            // Double reveal pop shockwave ring + 16 starburst shards!
            if (sinceRev < 780L) {
                float rt = sinceRev / 780f;
                float rInv = 1f - rt;
                pose.pushPose();
                pose.translate(cxArr[i], cyArr[i], czArr[i]);
                renderRing(glowVc, pose, 0.45f + rt * 2.25f, 0.07f * (1f - rt * 0.45f), ar, ag, ab, (int) (235 * rInv * rInv));
                renderRing(glowVc, pose, 0.25f + rt * 1.45f, 0.05f * (1f - rt * 0.45f), 255, 255, 255, (int) (200 * rInv * rInv));
                for (int k = 0; k < 16; k++) {
                    float ang = (float) (k * Math.PI * 2.0 / 16.0);
                    float d = (0.65f + (k % 3) * 0.35f) * rt * 2.1f;
                    float sx = Mth.cos(ang) * d;
                    float sy = Mth.sin(ang) * d;
                    float ssz = 0.085f * rInv;
                    CardRenderUtil.renderBox(glowVc, pose, sx - ssz, sy - ssz, -ssz, sx + ssz, sy + ssz, ssz,
                            ar, ag, ab, (int) (240 * rInv), CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
                }
                pose.popPose();
            }
        }

        // 3. Razor-sharp ZERO-Z-fight Floating Sky Text with FULL card names!
        if (fadeOut > 0.15f) {
            String shardLabel = s.openerName().contains("GOD") ? "+50" : (s.openerName().contains("CHAOS") ? "+25" : "+15");
            String header = s.openerName() + "'s PULLS  •  " + shardLabel + " Shards";
            drawFloatingText(pose, buffers, font, header, 0f, 2.52f, 0.35f, 0.036f, 0xFFFFE57F);

            for (int i = 0; i < 3; i++) {
                CardDefinition def = defs[i];
                if (def == null) continue;
                float textTopY = cyArr[i] + scArr[i] * 0.58f + 0.42f;
                float textBotY = cyArr[i] - scArr[i] * 0.58f - 0.16f;

                if (elapsed >= REVEAL_TIMES[i]) {
                    if (s.isNew()[i]) {
                        drawFloatingText(pose, buffers, font, "★ NEW! ★", cxArr[i], textTopY, czArr[i] + 0.35f, 0.032f, 0xFF8CFF9B);
                    } else if (s.foils()[i]) {
                        drawFloatingText(pose, buffers, font, "✦ FOIL ✦", cxArr[i], textTopY, czArr[i] + 0.35f, 0.032f, 0xFFFFA8F5);
                    }
                    int nameCol = s.foils()[i] ? 0xFFFFC8FA : brightenRgb(def.rarity().rgb);
                    // FULL card name — never truncated!
                    drawFloatingText(pose, buffers, font, def.name(), cxArr[i], textBotY, czArr[i] + 0.35f, 0.023f, nameCol);
                    String finishTag = s.finishes()[i] == 2 ? "GOLD • " : (s.finishes()[i] == 1 ? "CHAOS • " : "");
                    String sub = finishTag + (s.foils()[i] ? "FOIL • " : "") + def.rarity().shortLabel + " • " + def.element().code;
                    drawFloatingText(pose, buffers, font, sub, cxArr[i], textBotY - 0.32f, czArr[i] + 0.35f, 0.021f, 0xFFFFFFFF);
                    String st = "HP " + def.hp() + "  /  ATK " + def.atk();
                    drawFloatingText(pose, buffers, font, st, cxArr[i], textBotY - 0.60f, czArr[i] + 0.35f, 0.020f, 0xFF94ECFF);
                } else {
                    String hid = i == 2 ? "★ ULTRA RARE+ ★" : "???";
                    drawFloatingText(pose, buffers, font, hid, cxArr[i], textBotY, czArr[i] + 0.35f, 0.026f, i == 2 ? 0xFFE5B8FF : 0xFFFFE58A);
                }
            }
        }
    }

    private static int brightenRgb(int rgb) {
        int r = Math.min(255, ((rgb >> 16) & 0xFF) + 60);
        int g = Math.min(255, ((rgb >> 8) & 0xFF) + 60);
        int b = Math.min(255, (rgb & 0xFF) + 60);
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    private static String trimText(String s, int maxChars) {
        if (s == null || s.length() <= maxChars) return s == null ? "" : s;
        return s.substring(0, maxChars - 1) + "…";
    }

    /** Zero-Z-fight sky text: solid obsidian backing plaque behind text + crisp single-pass letters! */
    private static void drawFloatingText(PoseStack pose, MultiBufferSource buffers, Font font,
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

    private static void renderPack3D(PoseStack pose, MultiBufferSource buffers, float timeSec) {
        float hw = 0.40f;
        float hh = 0.54f;
        float hd = 0.06f;

        VertexConsumer faceVc = buffers.getBuffer(RenderType.entityCutoutNoCull(PACK_TEX));
        // Front (+Z)
        CardRenderUtil.quad(faceVc, pose, -hw, -hh, hd, hw, -hh, hd, hw, hh, hd, -hw, hh, hd, 0, 1, 1, 0, 0, 0, 1, 255, 255, 255, 255, CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        // Back (-Z)
        CardRenderUtil.quad(faceVc, pose, hw, -hh, -hd, -hw, -hh, -hd, -hw, hh, -hd, hw, hh, -hd, 0, 1, 1, 0, 0, 0, -1, 255, 255, 255, 255, CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);

        // Metallic gilded pack edges
        VertexConsumer edgeVc = buffers.getBuffer(RenderType.entitySolid(CardRenderUtil.WHITE));
        CardRenderUtil.quad(edgeVc, pose, -hw, hh, hd, hw, hh, hd, hw, hh, -hd, -hw, hh, -hd, 0, 1, 1, 0, 0, 1, 0, 245, 210, 115, 255, CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        CardRenderUtil.quad(edgeVc, pose, -hw, -hh, -hd, hw, -hh, -hd, hw, -hh, hd, -hw, -hh, hd, 0, 1, 1, 0, 0, -1, 0, 245, 210, 115, 255, CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        CardRenderUtil.quad(edgeVc, pose, -hw, -hh, -hd, -hw, -hh, hd, -hw, hh, hd, -hw, hh, -hd, 0, 1, 1, 0, -1, 0, 0, 245, 210, 115, 255, CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        CardRenderUtil.quad(edgeVc, pose, hw, -hh, hd, hw, -hh, -hd, hw, hh, -hd, hw, hh, hd, 0, 1, 1, 0, 1, 0, 0, 245, 210, 115, 255, CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
    }

    private static void renderAuraFrame(VertexConsumer vc, PoseStack pose, float hw, float hh, float pad, int r, int g, int b, int a) {
        float hd = 0.020f;
        CardRenderUtil.renderBox(vc, pose, -hw - pad, hh, -hd, hw + pad, hh + pad, hd, r, g, b, a, CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        CardRenderUtil.renderBox(vc, pose, -hw - pad, -hh - pad, -hd, hw + pad, -hh, hd, r, g, b, a, CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        CardRenderUtil.renderBox(vc, pose, -hw - pad, -hh, -hd, -hw, hh, hd, r, g, b, a, CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        CardRenderUtil.renderBox(vc, pose, hw, -hh, -hd, hw + pad, hh, hd, r, g, b, a, CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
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

    private BoosterSkyRenderer() {}
}
