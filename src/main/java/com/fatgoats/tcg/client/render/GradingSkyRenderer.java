package com.fatgoats.tcg.client.render;

import com.fatgoats.tcg.FatGoatsMod;
import com.fatgoats.tcg.data.CardDefinition;
import com.fatgoats.tcg.data.CardHelper;
import com.fatgoats.tcg.data.ModCards;
import com.fatgoats.tcg.network.S2CGradingShowPacket;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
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
 * Full-immersion world-space 3D Grading Sky Show with a Suit-Wearing Fairy!
 * Visible to the opener AND every nearby player in multiplayer:
 *   0.00 - 1.05s : Card flies up into sky spinning & settles floating
 *   1.05 - 1.90s : Suited Fairy POOFS in beside the card
 *   1.90 - 3.80s : Fairy hovers & inspects the card with magnifying glass + cyan scan beam
 *   3.80 - 4.70s : Acrylic grading slab slides smoothly DOWN over the card & clicks shut
 *   4.70 - 4.90s : Fairy winds up...
 *   4.90s        : SLAP! Fairy slaps the slab spinning furiously & poofs away
 *   4.90 - 7.20s : Slab spins like a top, decelerates, & locks facing player revealing PSA 1-10 + real wear!
 *   7.20 - 8.90s : Graded slab hovers for everyone to admire
 *   8.90 - 9.70s : Graded slab flies straight back down into player's inventory
 */
@Mod.EventBusSubscriber(modid = FatGoatsMod.MODID, value = Dist.CLIENT)
public final class GradingSkyRenderer {
    private static final long LAUNCH_END_MS = 1050L;
    private static final long POOF_IN_MS = 1100L;
    private static final long INSPECT_START_MS = 1900L;
    private static final long SLAB_START_MS = 3800L;
    private static final long SLAB_SHUT_MS = 4700L;
    private static final long SLAP_MS = 4900L;
    private static final long REVEAL_MS = 7200L;
    private static final long RETURN_START_MS = 8900L;
    private static final long TOTAL_MS = 9700L;

    private record GradeShow(
            int entityId,
            String openerName,
            double startX, double startY, double startZ,
            double ax, double ay, double az,
            float yawDeg,
            String cardId,
            boolean foil,
            int grade,
            long startMs
    ) {}

    private static final List<GradeShow> SHOWS = new CopyOnWriteArrayList<>();

    public static void trigger(S2CGradingShowPacket pkt) {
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
        SHOWS.add(new GradeShow(
                pkt.entityId(), pkt.openerName(),
                sx, sy, sz, pkt.x(), pkt.y(), pkt.z(), pkt.yawDeg(),
                pkt.cardId(), pkt.foil(), pkt.grade(),
                System.currentTimeMillis()
        ));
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

        Iterator<GradeShow> it = SHOWS.iterator();
        while (it.hasNext()) {
            GradeShow s = it.next();
            long elapsed = now - s.startMs();
            if (elapsed >= TOTAL_MS) {
                SHOWS.remove(s);
                continue;
            }
            if (elapsed < 0) continue;

            CardDefinition def = ModCards.get(s.cardId());
            if (def == null) continue;

            // Live target player pos for smooth return-to-inventory flight!
            double retX = s.startX();
            double retY = s.startY();
            double retZ = s.startZ();
            Entity owner = mc.level.getEntity(s.entityId());
            if (owner != null) {
                retX = owner.getX();
                retY = owner.getY() + 1.15;
                retZ = owner.getZ();
            }

            pose.pushPose();
            pose.translate(s.ax() - camPos.x, s.ay() - camPos.y, s.az() - camPos.z);
            // Local frame: +Z faces opener, +X is RIGHT from opener's perspective, +Y is UP
            pose.mulPose(Axis.YP.rotationDegrees(180f - s.yawDeg()));

            // 1. Compute card position, rotation, scale & sliding slab offset!
            float cx = 0f, cy = 0f, cz = 0f;
            float cardYaw = 0f, cardRoll = 0f, cardScale = 1.85f;
            int shownGrade = 0;       // 0 = raw clean before slab snaps; s.grade() once slab starts sliding in!
            float slabOffsetY = -1f;  // <0 hidden

            if (elapsed < LAUNCH_END_MS) {
                float t = elapsed / (float) LAUNCH_END_MS;
                float ease = 1f - (1f - t) * (1f - t) * (1f - t);
                float[] rel = worldToLocal(s.startX() - s.ax(), s.startY() - s.ay(), s.startZ() - s.az(), s.yawDeg());
                cx = rel[0] * (1f - ease);
                cy = rel[1] * (1f - ease) + (float) Math.sin(t * Math.PI) * 0.65f;
                cz = rel[2] * (1f - ease);
                cardYaw = (1f - ease) * 720f;
                cardRoll = (1f - ease) * 20f;
                cardScale = Mth.lerp(ease, 0.55f, 1.85f);
            } else if (elapsed < SLAB_START_MS) {
                cy = (float) Math.sin(timeSec * 2.4f) * 0.08f;
                cardYaw = (float) Math.sin(timeSec * 1.1f) * 8f;
                // Show true card condition wear subtly as the fairy discovers it!
                if (elapsed >= INSPECT_START_MS + 900L && s.grade() <= 8) {
                    shownGrade = s.grade();
                    slabOffsetY = -1f;
                }
            } else if (elapsed < SLAP_MS) {
                cy = (float) Math.sin(timeSec * 2.2f) * 0.05f;
                shownGrade = s.grade();
                if (elapsed < SLAB_SHUT_MS) {
                    float st = (elapsed - SLAB_START_MS) / (float) (SLAB_SHUT_MS - SLAB_START_MS);
                    float ease = st * st * (3f - 2f * st);
                    slabOffsetY = Mth.lerp(ease, 1.45f, 0.0f);
                } else {
                    slabOffsetY = 0.0f;
                    // Brief snap bounce on click!
                    float bt = (elapsed - SLAB_SHUT_MS) / (float) (SLAP_MS - SLAB_SHUT_MS);
                    cardScale = 1.85f + (float) Math.sin(bt * Math.PI) * 0.08f;
                }
            } else if (elapsed < REVEAL_MS) {
                // SLAPPED! Spins furiously like a top, smoothly decelerating onto front face!
                float st = (elapsed - SLAP_MS) / (float) (REVEAL_MS - SLAP_MS);
                float easeOut = 1f - (float) Math.pow(1f - st, 3.2);
                // Three revolutions, settling EXACTLY at 0° facing the player!
                cardYaw = (1f - easeOut)*1080f - (float)Math.sin(st*Math.PI*3)*st*(1-st)*32f;
                cardRoll = (float) Math.sin(st * Math.PI * 6f) * (1f-st) * 12f;
                cy = (float) Math.sin(st * Math.PI) * 0.25f;
                shownGrade = s.grade();
                slabOffsetY = 0.0f;
                cardScale = 1.85f + (float) Math.sin(st * Math.PI) * 0.14f;
            } else if (elapsed < RETURN_START_MS) {
                // Majestic hover displaying the revealed grade!
                cy = (float) Math.sin(timeSec * 2.4f) * 0.09f;
                cardYaw = (float) Math.sin(timeSec * 1.4f) * 7f;
                shownGrade = s.grade();
                slabOffsetY = 0.0f;
                cardScale = 1.92f;
            } else {
                // Zip straight back down into the player's inventory!
                float rt = (elapsed - RETURN_START_MS) / (float) (TOTAL_MS - RETURN_START_MS);
                float ease = rt * rt;
                float[] rel = worldToLocal(retX - s.ax(), retY - s.ay(), retZ - s.az(), s.yawDeg());
                cx = rel[0] * ease;
                cy = rel[1] * ease + (float) Math.sin(rt * Math.PI) * 0.45f;
                cz = rel[2] * ease;
                cardYaw = ease * 360f;
                cardScale = Mth.lerp(ease, 1.92f, 0.22f);
                shownGrade = s.grade();
                slabOffsetY = 0.0f;
            }

            // 2. Render the solid 3D Card (+ sliding/snapped Slab + permanent wear & tear!)
            pose.pushPose();
            pose.translate(cx, cy, cz);
            pose.mulPose(Axis.YP.rotationDegrees(cardYaw));
            pose.mulPose(Axis.ZP.rotationDegrees(cardRoll));
            pose.scale(cardScale, cardScale, cardScale);
            CardRenderUtil.renderCard3D(pose, buffers, def, false, s.foil(), shownGrade, slabOffsetY,
                    CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, timeSec);
            pose.popPose();

            // 3. Stamp exact crisp grade text directly ON the top slab label once revealed/shut!
            if (elapsed >= SLAB_SHUT_MS) {
                int gc = 0xFF000000 | CardHelper.gradeColor(s.grade());
                pose.pushPose();
                pose.translate(cx, cy, cz);
                pose.mulPose(Axis.YP.rotationDegrees(cardYaw));
                pose.mulPose(Axis.ZP.rotationDegrees(cardRoll));
                pose.scale(cardScale, cardScale, cardScale);
                drawText(pose, buffers, font, "PSA " + s.grade() + "  " + CardHelper.gradeLabel(s.grade()),
                        0f, 0.605f, 0.044f, 0.0085f, gc, false);
                pose.popPose();
            }

            // 4. Render our Sculpted 3D SUIT-WEARING FAIRY (poofs in at 1.1s, slaps at 4.9s, poofs out at 5.65s!)
            if (elapsed >= POOF_IN_MS && elapsed < SLAP_MS + 750L) {
                renderSuitedFairy(pose, buffers, s, elapsed, timeSec, cx, cy, cz);
            }

            // 5. Translucent VFX layer (inspection scan beam, slap shockwave, reveal halo!)
            VertexConsumer glowVc = buffers.getBuffer(RenderType.entityTranslucent(CardRenderUtil.WHITE));

            // Cyan scanning laser bar sweeping up & down the card during fairy inspection!
            if (elapsed >= INSPECT_START_MS && elapsed < SLAB_START_MS) {
                float scanY = cy + (float) Math.sin((elapsed - INSPECT_START_MS) * 0.0065) * (cardScale * 0.45f);
                float hw = cardScale * 0.42f;
                CardRenderUtil.renderBox(glowVc, pose, cx - hw, scanY - 0.03f, cz + 0.04f, cx + hw, scanY + 0.03f, cz + 0.06f,
                        98, 224, 255, 195, CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            }

            // Expanding slap shockwave ring right at 4.9s!
            if (elapsed >= SLAP_MS && elapsed < SLAP_MS + 650L) {
                float st = (elapsed - SLAP_MS) / 650f;
                pose.pushPose();
                pose.translate(cx, cy, cz);
                renderRing(glowVc, pose, 0.35f + st * 2.5f, 0.08f * (1f - st * 0.5f), 255, 228, 120, (int) (235 * (1f - st)));
                pose.popPose();
            }

            // Reveal aura frame + radial celebration ring on grade reveal!
            if (elapsed >= REVEAL_MS && elapsed < RETURN_START_MS) {
                int gc = CardHelper.gradeColor(s.grade());
                int gr = (gc >> 16) & 0xFF;
                int gg = (gc >> 8) & 0xFF;
                int gb = gc & 0xFF;
                pose.pushPose();
                pose.translate(cx, cy, cz);
                pose.mulPose(Axis.YP.rotationDegrees(cardYaw));
                pose.scale(cardScale, cardScale, cardScale);
                renderAuraFrame(glowVc, pose, 0.44f, 0.61f, 0.045f, gr, gg, gb, 175);
                pose.popPose();

                long sinceRev = elapsed - REVEAL_MS;
                if (sinceRev < 900L) {
                    float rt = sinceRev / 900f;
                    pose.pushPose();
                    pose.translate(cx, cy, cz);
                    renderRing(glowVc, pose, 0.5f + rt * 3.1f, 0.09f * (1f - rt * 0.5f), gr, gg, gb, (int) (220 * (1f - rt)));
                    pose.popPose();
                }
            }

            // 6. Floating World-Space Comedy / Status / Reveal Text
            if (elapsed >= INSPECT_START_MS && elapsed < SLAB_START_MS) {
                String thought = (elapsed < INSPECT_START_MS + 950L)
                        ? "Inspecting corners..."
                        : (s.grade() >= 9 ? "Whoa... FLAWLESS!" : (s.grade() >= 7 ? "Pretty clean!" : (s.grade() >= 5 ? "Hmm... minor creases." : "Yikes... who chewed this?!")));
                drawText(pose, buffers, font, thought, cx + 1.05f, cy + 1.05f, cz + 0.1f, 0.020f, 0xFFF7D782, true);
            } else if (elapsed >= SLAB_START_MS && elapsed < SLAP_MS) {
                drawText(pose, buffers, font, "Sealing in Slab...", cx, cy + 1.48f, cz + 0.1f, 0.021f, 0xFF62D6F5, true);
            } else if (elapsed >= SLAP_MS && elapsed < SLAP_MS + 750L) {
                drawText(pose, buffers, font, "SLAP!", cx + 0.55f, cy + 1.15f, cz + 0.2f, 0.036f, 0xFFFF7A6A, true);
            } else if (elapsed >= REVEAL_MS && elapsed < RETURN_START_MS) {
                int gc = 0xFF000000 | CardHelper.gradeColor(s.grade());
                String title = s.openerName() + "'s GRADE: PSA " + s.grade() + " — " + CardHelper.gradeLabel(s.grade());
                drawText(pose, buffers, font, title, cx, cy + 1.52f, cz + 0.1f, 0.025f, gc, true);
                drawText(pose, buffers, font, CardHelper.conditionName(s.grade()), cx, cy - 1.24f, cz + 0.1f, 0.020f, 0xFFF8F4EA, true);
            }

            pose.popPose();
        }
        buffers.endBatch();
    }

    /**
     * Renders our adorable, sharply dressed 3D Fairy wearing a tailored charcoal business suit,
     * crisp white shirt, red power tie, dark business glasses, golden halo, translucent flapping wings,
     * and holding a magnifying glass!
     */
    private static void renderSuitedFairy(PoseStack pose, MultiBufferSource.BufferSource buffers,
                                          GradeShow s, long elapsed, float timeSec, float cx, float cy, float cz) {
        // Compute fairy position, facing & scale
        float fx = 1.12f;
        float fy = cy + 0.12f + (float) Math.sin(timeSec * 5.2f) * 0.08f;
        float fz = cz + 0.20f;
        float fScale = 0.85f;
        float fYaw = -28f;
        float rightArmPitch = -35f; // holding magnifying glass up!
        float headYaw = 0f;

        if (elapsed < POOF_IN_MS + 420L) {
            // Elastic pop-in scale
            float pt = (elapsed - POOF_IN_MS) / 420f;
            fScale = 0.85f * (pt < 0.7f ? (pt / 0.7f) * 1.22f : 1.22f - ((pt - 0.7f) / 0.3f) * 0.22f);
        } else if (elapsed >= INSPECT_START_MS && elapsed < SLAB_START_MS) {
            // Hover smoothly around the card inspecting top/bottom/sides!
            float it = (elapsed - INSPECT_START_MS) / (float) (SLAB_START_MS - INSPECT_START_MS);
            fx = (float) Math.cos(it * Math.PI * 1.2) * 1.12f;
            fy = cy + (float) Math.sin(it * Math.PI * 3.0) * 0.42f;
            fYaw = fx >= 0 ? -38f : 38f;
            rightArmPitch = -68f;
            // Shake head if low grade, nod happily if high grade!
            if (elapsed > INSPECT_START_MS + 900L && s.grade() <= 4) {
                headYaw = (float) Math.sin(elapsed * 0.025) * 26f;
            }
        } else if (elapsed >= SLAB_SHUT_MS && elapsed < SLAP_MS) {
            // Wind back for the BIG SLAP!
            float wt = (elapsed - SLAB_SHUT_MS) / (float) (SLAP_MS - SLAB_SHUT_MS);
            fx = Mth.lerp(wt, 1.12f, 1.45f);
            fy = cy + 0.15f;
            fYaw = -55f;
            rightArmPitch = -115f;
        } else if (elapsed >= SLAP_MS) {
            // Zoom forward through the slap, then poof away!
            float pt = (elapsed - SLAP_MS) / 750f;
            fx = Mth.lerp(Math.min(1f, pt * 3.2f), 0.35f, 1.2f);
            fy = cy + 0.15f + pt * 0.35f;
            rightArmPitch = -25f;
            fScale = 0.85f * Math.max(0.01f, 1f - pt);
        }

        pose.pushPose();
        pose.translate(fx, fy, fz);
        pose.mulPose(Axis.YP.rotationDegrees(fYaw));
        pose.scale(fScale, fScale, fScale);

        VertexConsumer vc = buffers.getBuffer(RenderType.entitySolid(CardRenderUtil.WHITE));
        int L = CardRenderUtil.FULL_BRIGHT;
        int O = OverlayTexture.NO_OVERLAY;

        // Polished tiny shoes & suit trousers
        CardRenderUtil.renderBox(vc, pose, -0.14f, -0.60f, -0.07f, -0.03f, -0.50f, 0.10f, 22, 22, 28, 255, L, O);
        CardRenderUtil.renderBox(vc, pose, 0.03f, -0.60f, -0.07f, 0.14f, -0.50f, 0.10f, 22, 22, 28, 255, L, O);
        CardRenderUtil.renderBox(vc, pose, -0.14f, -0.50f, -0.08f, -0.02f, -0.20f, 0.08f, 38, 42, 56, 255, L, O);
        CardRenderUtil.renderBox(vc, pose, 0.02f, -0.50f, -0.08f, 0.14f, -0.20f, 0.08f, 38, 42, 56, 255, L, O);

        // Tailored Charcoal Business Suit Jacket!
        CardRenderUtil.renderBox(vc, pose, -0.18f, -0.20f, -0.10f, 0.18f, 0.24f, 0.10f, 44, 48, 64, 255, L, O);
        // Crisp white dress shirt V-front
        CardRenderUtil.renderBox(vc, pose, -0.06f, 0.04f, 0.098f, 0.06f, 0.24f, 0.108f, 245, 245, 250, 255, L, O);
        // Bright RED silk power tie!
        CardRenderUtil.renderBox(vc, pose, -0.022f, -0.06f, 0.109f, 0.022f, 0.20f, 0.120f, 215, 42, 48, 255, L, O);
        // Gold pocket square accent
        CardRenderUtil.renderBox(vc, pose, 0.07f, 0.08f, 0.102f, 0.13f, 0.12f, 0.112f, 245, 210, 110, 255, L, O);

        // Left suit arm (resting smartly)
        CardRenderUtil.renderBox(vc, pose, -0.27f, -0.14f, -0.07f, -0.18f, 0.22f, 0.07f, 44, 48, 64, 255, L, O);
        CardRenderUtil.renderBox(vc, pose, -0.27f, -0.20f, -0.06f, -0.18f, -0.14f, 0.06f, 255, 218, 188, 255, L, O);

        // Right suit arm (animated! holds magnifying glass / slaps slab!)
        pose.pushPose();
        pose.translate(0.22f, 0.18f, 0.0f);
        pose.mulPose(Axis.XP.rotationDegrees(rightArmPitch));
        CardRenderUtil.renderBox(vc, pose, -0.045f, -0.30f, -0.06f, 0.045f, 0.04f, 0.06f, 44, 48, 64, 255, L, O);
        CardRenderUtil.renderBox(vc, pose, -0.045f, -0.37f, -0.055f, 0.045f, -0.30f, 0.055f, 255, 218, 188, 255, L, O);
        // Tiny golden magnifying glass during inspection!
        if (elapsed < SLAB_START_MS) {
            CardRenderUtil.renderBox(vc, pose, -0.02f, -0.52f, -0.015f, 0.02f, -0.37f, 0.015f, 230, 185, 78, 255, L, O);
            CardRenderUtil.renderBox(vc, pose, -0.11f, -0.72f, -0.02f, 0.11f, -0.52f, 0.02f, 245, 210, 110, 255, L, O);
            CardRenderUtil.renderBox(vc, pose, -0.08f, -0.69f, -0.025f, 0.08f, -0.55f, 0.025f, 130, 225, 255, 255, L, O);
        }
        pose.popPose();

        // Head + hair + sleek business glasses + golden fairy halo!
        pose.pushPose();
        pose.translate(0f, 0.38f, 0f);
        pose.mulPose(Axis.YP.rotationDegrees(headYaw));
        CardRenderUtil.renderBox(vc, pose, -0.16f, -0.14f, -0.14f, 0.16f, 0.16f, 0.14f, 255, 220, 190, 255, L, O);
        // Neat slicked-back golden blonde hair
        CardRenderUtil.renderBox(vc, pose, -0.17f, 0.09f, -0.15f, 0.17f, 0.19f, 0.14f, 242, 204, 108, 255, L, O);
        CardRenderUtil.renderBox(vc, pose, -0.17f, -0.04f, -0.16f, 0.17f, 0.14f, -0.06f, 232, 192, 96, 255, L, O);
        // Business glasses frames + tiny bright eyes
        CardRenderUtil.renderBox(vc, pose, -0.13f, -0.01f, 0.138f, -0.02f, 0.055f, 0.152f, 28, 32, 46, 255, L, O);
        CardRenderUtil.renderBox(vc, pose, 0.02f, -0.01f, 0.138f, 0.13f, 0.055f, 0.152f, 28, 32, 46, 255, L, O);
        CardRenderUtil.renderBox(vc, pose, -0.02f, 0.018f, 0.140f, 0.02f, 0.035f, 0.150f, 28, 32, 46, 255, L, O);
        // Glowing golden halo floating above head
        CardRenderUtil.renderBox(vc, pose, -0.15f, 0.25f, -0.12f, 0.15f, 0.28f, -0.09f, 255, 225, 115, 255, L, O);
        CardRenderUtil.renderBox(vc, pose, -0.15f, 0.25f, 0.09f, 0.15f, 0.28f, 0.12f, 255, 225, 115, 255, L, O);
        CardRenderUtil.renderBox(vc, pose, -0.15f, 0.25f, -0.12f, -0.12f, 0.28f, 0.12f, 255, 225, 115, 255, L, O);
        CardRenderUtil.renderBox(vc, pose, 0.12f, 0.25f, -0.12f, 0.15f, 0.28f, 0.12f, 255, 225, 115, 255, L, O);
        pose.popPose();

        // Translucent iridescent FLAPPING fairy wings on the back!
        VertexConsumer wingVc = buffers.getBuffer(RenderType.entityTranslucent(CardRenderUtil.WHITE));
        float flap = (float) Math.sin(timeSec * 30f) * 32f;
        // Left wing
        pose.pushPose();
        pose.translate(-0.08f, 0.12f, -0.11f);
        pose.mulPose(Axis.YP.rotationDegrees(25f + flap));
        CardRenderUtil.renderBox(wingVc, pose, -0.58f, -0.04f, -0.01f, 0.0f, 0.34f, 0.01f, 255, 195, 248, 175, L, O);
        CardRenderUtil.renderBox(wingVc, pose, -0.40f, -0.32f, -0.01f, -0.02f, -0.02f, 0.01f, 165, 232, 255, 165, L, O);
        pose.popPose();
        // Right wing
        pose.pushPose();
        pose.translate(0.08f, 0.12f, -0.11f);
        pose.mulPose(Axis.YP.rotationDegrees(-25f - flap));
        CardRenderUtil.renderBox(wingVc, pose, 0.0f, -0.04f, -0.01f, 0.58f, 0.34f, 0.01f, 255, 195, 248, 175, L, O);
        CardRenderUtil.renderBox(wingVc, pose, 0.02f, -0.32f, -0.01f, 0.40f, -0.02f, 0.01f, 165, 232, 255, 165, L, O);
        pose.popPose();

        pose.popPose();
    }

    private static float[] worldToLocal(double ox, double oy, double oz, float yawDeg) {
        double rad = Math.toRadians(-(180f - yawDeg));
        float lx = (float) (ox * Math.cos(rad) + oz * Math.sin(rad));
        float lz = (float) (-ox * Math.sin(rad) + oz * Math.cos(rad));
        return new float[]{lx, (float) oy, lz};
    }

    private static void drawText(PoseStack pose, MultiBufferSource buffers, Font font,
                                 String text, float x, float y, float z, float scale, int color, boolean bg) {
        pose.pushPose();
        pose.translate(x, y, z);
        pose.scale(scale, -scale, scale);
        float hw = font.width(text) / 2f;
        font.drawInBatch(text, -hw, 0f, color, true, pose.last().pose(), buffers,
                Font.DisplayMode.NORMAL, bg ? 0x66080A12 : 0, CardRenderUtil.FULL_BRIGHT);
        pose.popPose();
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

    private GradingSkyRenderer() {}
}
