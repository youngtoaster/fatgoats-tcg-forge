package com.fatgoats.tcg.client.render;

import com.fatgoats.tcg.block.ArenaJumbotronBlockEntity;
import com.fatgoats.tcg.block.StadiumBlocks;
import com.fatgoats.tcg.client.screen.VaultTheme;
import com.fatgoats.tcg.data.CardDefinition;
import com.fatgoats.tcg.data.ModCards;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;

import java.util.List;
import java.util.UUID;

/**
 * Millennium Colosseum Broadcast & Live Atmosphere Renderer!
 *  - 3 Enhanced Live Broadcast Camera Screens (CAM 1: Duelist A | CAM 2: Cards at Play | CAM 3: Duelist B)
 *    with [ ] reticle corners, live 3D LP gauges, ATK/DEF stance badges, turn glow, and ON AIR pulsing dot!
 *  - Projected Millennium Scoreboard + HYPE Meter + Full Card Stat Holograms directly BELOW the 3 screens!
 *  - 48+ Animated 3D Crowd Fans seated across all 3 bleacher tiers waving glowing light-sticks
 *    (performing stadium waves when idle and erupting on Strikes, Ultimates & KOs!)
 *  - 4 Sweeping Volumetric Stadium Spotlights + floating Millennium Pyramid Eye emblem!
 */
public class ArenaJumbotronRenderer implements BlockEntityRenderer<ArenaJumbotronBlockEntity> {
    private final java.util.Map<ArenaJumbotronBlockEntity,Long> reveals = new java.util.WeakHashMap<>();
    private static final float SCREEN_Z = 0.64f;
    private static final float HOLO_Z = 1.25f;
    private static final float LEFT_X = -6.6f;
    private static final float RIGHT_X = 6.6f;
    private static final long ANIM_MS = 1350L;

    private static final int[][] JERSEY_COLS = {
            {62, 186, 245}, {245, 198, 72}, {235, 76, 92},
            {178, 96, 242}, {88, 224, 138}, {238, 238, 248}
    };

    public ArenaJumbotronRenderer(BlockEntityRendererProvider.Context ctx) {}

    @Override
    public boolean shouldRenderOffScreen(ArenaJumbotronBlockEntity be) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 112;
    }

    @Override
    public void render(ArenaJumbotronBlockEntity be, float pt, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (be.getLevel() == null) return;
        Minecraft mc = Minecraft.getInstance();
        Font font = mc.font;
        Direction facing = be.getBlockState().getValue(StadiumBlocks.ArenaJumbotronCoreBlock.FACING);
        long now = System.currentTimeMillis();
        float timeSec = VaultTheme.seconds();

        if (be.getBlockState().getBlock() instanceof com.fatgoats.tcg.block.EclipseArenaBlock) {
            renderColiseum(be,pose,buffers,mc,facing,now,timeSec);
            return;
        }
        BlockPos linked = be.getLinkedTablePos();
        DuelTableWorldRenderer.DuelSnapshot d = null;
        if (linked != null) {
            DuelTableWorldRenderer.LINKED_JUMBOTRON_TABLES.add(linked);
            d = DuelTableWorldRenderer.getDuelAtTable(linked);
        } else {
            List<DuelTableWorldRenderer.DuelSnapshot> nearby = DuelTableWorldRenderer.getActiveDuelsNear(be.getBlockPos(), 32.0);
            if (!nearby.isEmpty()) d = nearby.get(0);
        }

        boolean hypedAction = false;
        if (d != null && d.animKind() > 0) {
            long age = now - d.animStartMs();
            hypedAction = age >= 0 && age < ANIM_MS;
        }
        int hype = d != null ? d.hype() : 0;

        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(-facing.toYRot()));

        // Render the 3 giant screens & holograms below
        if (d == null) {
            renderStandbyBroadcast(pose, buffers, font, timeSec);
        } else {
            renderLiveBroadcast(pose, buffers, font, mc, d, now, timeSec);
        }

        // Render the PACKED ANIMATED 3D CROWD across all 3 stepped bleacher tiers!
        renderAnimatedCrowd(pose, buffers, timeSec, d != null, hypedAction, hype);

        // Render 4 sweeping volumetric Colosseum spotlights + floating golden Millennium Eye crown!
        renderSpotlightsAndCrest(pose, buffers, timeSec, d != null, hype >= 100);

        pose.popPose();
    }

    private void renderColiseum(ArenaJumbotronBlockEntity be, PoseStack pose, MultiBufferSource buffers,
                                 Minecraft mc, Direction facing, long now, float time) {
        var pos = be.getBlockPos();
        var duel = DuelTableWorldRenderer.getDuelAtTable(pos);
        ArenaAudio.visible(be);
        float distance = (float)Math.sqrt(pos.distToCenterSqr(mc.gameRenderer.getMainCamera().getPosition()));
        if (distance>56) return;
        long start = reveals.computeIfAbsent(be, core -> now);
        float progress = Mth.clamp((now-start)/1550f,0,1);
        float rise = progress*progress*(3-2*progress);
        pose.pushPose();
        pose.translate(.5,0,.5);
        // The seating bowl unfurls first, then the suspended screens rise into place.
        pose.mulPose(Axis.YP.rotationDegrees(16*(1-rise)));
        float spread=.58f+.42f*Mth.sin(progress*Mth.HALF_PI);
        pose.scale(spread,.04f+.96f*rise,spread);
        pose.mulPose(Axis.YP.rotationDegrees(-facing.toYRot()));
        EclipseStage.venue(pose,buffers,time,distance,duel,now);
        if (progress < .55f) { pose.popPose(); return; }
        // Inward-facing scoreboards serve opposite sides. Both are bound to this exact anchor.
        for (int bank=0;bank<2;bank++) {
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(bank*180));
            pose.translate(0,9.12,-10.5);
            pose.scale(.94f,.94f*Math.min(1,(progress-.54f)*3),.94f);
            String winner = ArenaAudio.winner(pos);
            if (duel == null) {
                renderStandbyBroadcast(pose,buffers,mc.font,time);
                if (winner != null) drawText(pose,buffers,mc.font,winner,0,3.48f,1.23f,.077f,0xffffdc80,true);
            } else {
                renderLiveBroadcast(pose,buffers,mc.font,mc,duel,now,time);
                var key = com.fatgoats.tcg.client.ClientSetup.WATCH.getTranslatedKeyMessage().getString();
                drawText(pose,buffers,mc.font,"TURN " + duel.turn() + "    /    [" + key + "] WATCH LIVE",
                        0,3.15f,1.23f,.046f,0xffffdc80,true);
            }
            pose.popPose();
        }
        pose.popPose();
    }

    private void renderStandbyBroadcast(PoseStack pose, MultiBufferSource buffers, Font font, float timeSec) {
        VertexConsumer solid = buffers.getBuffer(RenderType.entitySolid(CardRenderUtil.WHITE));
        drawScreenPanel(solid, pose, LEFT_X, 0.0f, SCREEN_Z, 2.75f, 2.15f, 10, 16, 30, 98, 214, 245);
        drawScreenPanel(solid, pose, 0.0f, 0.0f, SCREEN_Z, 2.95f, 2.25f, 12, 12, 26, 245, 206, 112);
        drawScreenPanel(solid, pose, RIGHT_X, 0.0f, SCREEN_Z, 2.75f, 2.15f, 30, 12, 22, 255, 112, 128);

        if (!ModCards.ALL.isEmpty()) {
            int idx = (int) (timeSec * 0.25f) % ModCards.ALL.size();
            CardDefinition feat = ModCards.ALL.get(idx);
            pose.pushPose();
            float beat = timeSec % 4f;
            float edge = Math.min(1f, Math.min(beat, 4f - beat) / 0.42f);
            float sweep = 1f - edge * edge * (3f - 2f * edge);
            pose.translate(0.0f, -0.05f + Mth.sin(timeSec * 2f) * 0.08f, SCREEN_Z + 0.40f);
            pose.mulPose(Axis.YP.rotationDegrees((beat < 2 ? 1 : -1) * sweep * 90f));
            pose.scale(1.65f, 1.65f, 1.65f);
            CardRenderUtil.renderCard3D(pose, buffers, feat, false, true, 0,
                    CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, timeSec);
            pose.popPose();
        }

        VertexConsumer glow = buffers.getBuffer(RenderType.entityTranslucent(CardRenderUtil.WHITE));
        float scanY = -1.9f + ((timeSec * 1.1f) % 3.8f);
        CardRenderUtil.renderBox(glow, pose, LEFT_X - 2.6f, scanY, SCREEN_Z + 0.02f, LEFT_X + 2.6f, scanY + 0.08f, SCREEN_Z + 0.03f, 98, 214, 245, 52, CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        CardRenderUtil.renderBox(glow, pose, -2.8f, scanY, SCREEN_Z + 0.02f, 2.8f, scanY + 0.08f, SCREEN_Z + 0.03f, 245, 206, 112, 52, CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        CardRenderUtil.renderBox(glow, pose, RIGHT_X - 2.6f, scanY, SCREEN_Z + 0.02f, RIGHT_X + 2.6f, scanY + 0.08f, SCREEN_Z + 0.03f, 255, 112, 128, 52, CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        drawHoloProjectorBeams(glow, pose, timeSec);

        // Standby labels (zero z-fight, dropShadow=false!)
        drawText(pose, buffers, font, "● STANDBY • CAM 1", LEFT_X, 1.72f, SCREEN_Z + 0.36f, 0.034f, 0xFF8CEEFF, false);
        drawText(pose, buffers, font, "DUELIST A", LEFT_X, 0.25f, SCREEN_Z + 0.36f, 0.048f, 0xFFFFFFFF, false);
        drawText(pose, buffers, font, "READY", LEFT_X, -0.38f, SCREEN_Z + 0.36f, 0.038f, 0xFF8CFF9B, false);

        drawText(pose, buffers, font, "✦ ECLIPSE COLISEUM ✦", 0.0f, 1.84f, SCREEN_Z + 0.36f, 0.036f, 0xFFFFE57F, false);
        drawText(pose, buffers, font, "CENTER DUEL FIELD OPEN", 0.0f, -1.42f, SCREEN_Z + 0.36f, 0.030f, 0xFFFFFFFF, false);

        drawText(pose, buffers, font, "● STANDBY • CAM 3", RIGHT_X, 1.72f, SCREEN_Z + 0.36f, 0.034f, 0xFFFF9EA6, false);
        drawText(pose, buffers, font, "DUELIST B / NPC", RIGHT_X, 0.25f, SCREEN_Z + 0.36f, 0.042f, 0xFFFFFFFF, false);
        drawText(pose, buffers, font, "READY", RIGHT_X, -0.38f, SCREEN_Z + 0.36f, 0.038f, 0xFF8CFF9B, false);

        drawText(pose, buffers, font, "✦ ECLIPSE COLISEUM ✦", 0.0f, -3.55f, HOLO_Z, 0.040f, 0xFFFFE57F, true);
        drawText(pose, buffers, font, "Right-click the center table to begin", 0.0f, -4.22f, HOLO_Z, 0.026f, 0xFFFFFFFF, true);
    }

    private void renderLiveBroadcast(PoseStack pose, MultiBufferSource buffers, Font font,
                                     Minecraft mc, DuelTableWorldRenderer.DuelSnapshot d, long now, float timeSec) {
        CardDefinition defA = d.cardA().isEmpty() ? null : ModCards.get(d.cardA());
        CardDefinition defB = d.cardB().isEmpty() ? null : ModCards.get(d.cardB());
        long animElapsed = d.animKind() > 0 ? (now - d.animStartMs()) : ANIM_MS + 1;
        boolean animActive = animElapsed >= 0 && animElapsed < ANIM_MS;
        float at = animActive ? (animElapsed / (float) ANIM_MS) : 1f;
        boolean blinkOnAir = ((now / 450L) % 2L) == 0;

        // ============================================================
        // PASS 1: SOLID SCREENS, 3D LP BARS, AVATARS & LIVE 3D CARDS
        // ============================================================
        VertexConsumer solid = buffers.getBuffer(RenderType.entitySolid(CardRenderUtil.WHITE));
        drawScreenPanel(solid, pose, LEFT_X, 0.0f, SCREEN_Z, 2.75f, 2.15f,
                10, 18, 38, d.turnA() ? 255 : 78, d.turnA() ? 228 : 186, d.turnA() ? 98 : 240);
        drawScreenPanel(solid, pose, 0.0f, 0.0f, SCREEN_Z, 2.95f, 2.25f,
                14, 12, 28, d.hype() >= 100 ? 255 : 245, d.hype() >= 100 ? 118 : 206, d.hype() >= 100 ? 245 : 112);
        drawScreenPanel(solid, pose, RIGHT_X, 0.0f, SCREEN_Z, 2.75f, 2.15f,
                38, 12, 24, !d.turnA() ? 255 : 210, !d.turnA() ? 228 : 88, !d.turnA() ? 98 : 102);

        // 3D Live LP energy bars embedded right inside Cam 1 & Cam 3!
        draw3DBar(solid, pose, LEFT_X, -1.78f, SCREEN_Z + 0.14f, 4.4f, 0.22f, d.lpA() / 4000f, 98, 224, 255);
        draw3DBar(solid, pose, RIGHT_X, -1.78f, SCREEN_Z + 0.14f, 4.4f, 0.22f, d.lpB() / 4000f, 255, 102, 118);
        draw3DBar(solid,pose,LEFT_X,-2f,SCREEN_Z+.16f,4.4f,.067f,d.ultA()/100f,255,204,100);
        draw3DBar(solid,pose,RIGHT_X,-2f,SCREEN_Z+.16f,4.4f,.067f,d.ultB()/100f,255,204,100);
        // Live HYPE bar embedded right inside Cam 2 bottom!
        draw3DBar(solid, pose, 0.0f, -1.90f, SCREEN_Z + 0.14f, 4.8f, 0.20f, d.hype() / 100f,
                d.hype() >= 100 ? 255 : 245, d.hype() >= 100 ? 115 : 202, d.hype() >= 100 ? 248 : 86);

        // Camera [ ] Reticle Corner Brackets on all 3 screens
        drawReticles(solid, pose, LEFT_X, 0f, SCREEN_Z + 0.12f, 2.48f, 1.88f, 98, 224, 255);
        drawReticles(solid, pose, 0f, 0f, SCREEN_Z + 0.12f, 2.68f, 1.98f, 245, 214, 112);
        drawReticles(solid, pose, RIGHT_X, 0f, SCREEN_Z + 0.12f, 2.48f, 1.88f, 255, 112, 128);

        // CAM 1 — Live 3D Duelist A Avatar (REAL Minecraft skin!) on mini pedestal
        boolean aAtk = animActive && d.animFromA() && (d.animKind() == 1 || d.animKind() == 3);
        CardRenderUtil.renderBox(solid, pose, LEFT_X - 0.72f, -0.96f, SCREEN_Z + 0.24f, LEFT_X + 0.72f, -0.82f, SCREEN_Z + 0.96f, 38, 120, 178, 255, CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        renderPlayerCamAvatar(pose, buffers, mc, d.idA(), false, 0,
                LEFT_X, -0.82f, SCREEN_Z + 0.56f, 0.98f, aAtk, at, timeSec, 16f);

        // CAM 3 — Live 3D Duelist B / NPC Goat Duelist Avatar on mini pedestal
        boolean bAtk = animActive && !d.animFromA() && (d.animKind() == 1 || d.animKind() == 3);
        solid = buffers.getBuffer(RenderType.entitySolid(CardRenderUtil.WHITE));
        CardRenderUtil.renderBox(solid, pose, RIGHT_X - 0.72f, -0.96f, SCREEN_Z + 0.24f, RIGHT_X + 0.72f, -0.82f, SCREEN_Z + 0.96f, 172, 48, 62, 255, CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        renderPlayerCamAvatar(pose, buffers, mc, d.idB(), d.isNpc(), d.npcDiff(),
                RIGHT_X, -0.82f, SCREEN_Z + 0.56f, 0.98f, bAtk, at, timeSec, -16f);

        // Alternate the face close-up and the actual character meshes. Cut to the action on a strike.
        boolean action = animActive && (d.animKind()==1 || d.animKind()==3 || d.animKind()==4);
        boolean cast = d.playing();
        boolean fighters = action || cast || ((int)(timeSec / 5) & 1) == 0;
        for (int side=-1;side<=1;side+=2) {
            boolean a = side < 0;
            CardDefinition def = a ? defA : defB;
            if (def == null) continue;
            boolean active = a==d.animFromA();
            boolean defense = a?d.defModeA():d.defModeB();
            float rush = action && active ? Mth.sin(Mth.PI*Mth.clamp(at*1.4f,0,1)) : 0;
            float hit = action && !active ? Math.max(0,Mth.sin((at-.23f)*Mth.PI*1.4f)) : 0;
            var play=a?d.playA():d.playB();
            pose.pushPose();
            pose.translate(side*(1.32f-.68f*rush+.15f*hit),0,SCREEN_Z+1.08f);
            float targetYaw=-side*42+Mth.sin(timeSec*1.3f)*10;
            if (play.active()) {
                // The live close-up follows the same card, even if both players open together.
                pose.pushPose();
                pose.translate(0,.04f-1.10f*play.slide(),0);
                pose.mulPose(Axis.XP.rotationDegrees(play.tilt()));
                float scale=play.scale()*(1.48f-.45f*play.slide());
                pose.scale(scale,scale,scale);
                CardRenderUtil.renderCard3D(pose,buffers,def,false,false,0,CardRenderUtil.FULL_BRIGHT,OverlayTexture.NO_OVERLAY,timeSec);
                pose.popPose();
            }
            if (fighters && play.visible()) {
                pose.translate(0,-1.03f,0);
                pose.mulPose(Axis.YP.rotationDegrees(play.turn()*targetYaw));
                float zoom = 1.10f + .16f*rush;
                pose.scale(zoom,zoom,zoom);
                CardCharacterModels.render(buffers,pose,def,timeSec,play.spawn(),
                        action && active ? at : 0, hit, defense || (a ? d.guardA() : d.guardB()),true);
            } else if(!play.active()) {
                pose.translate(0,.04f,0);
                pose.mulPose(Axis.YP.rotationDegrees(-side*12+Mth.sin(timeSec*1.3f)*10));
                if (defense) pose.mulPose(Axis.ZP.rotationDegrees(90));
                pose.scale(1.78f,1.78f,1.78f);
                CardRenderUtil.renderCard3D(pose,buffers,def,false,false,0,CardRenderUtil.FULL_BRIGHT,OverlayTexture.NO_OVERLAY,timeSec);
            }
            pose.popPose();
        }

        // Hologram mini 3D cards directly beneath Cam 1 & Cam 3
        if (defA != null) {
            pose.pushPose();
            pose.translate(LEFT_X, -3.55f + Mth.sin(timeSec * 2.1f) * 0.05f, HOLO_Z);
            pose.mulPose(Axis.YP.rotationDegrees(Mth.sin(timeSec * 1.4f) * 18f));
            if (d.defModeA()) pose.mulPose(Axis.ZP.rotationDegrees(90f));
            pose.scale(0.86f, 0.86f, 0.86f);
            CardRenderUtil.renderCard3D(pose, buffers, defA, false, false, 0,
                    CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, timeSec);
            pose.popPose();
        }
        if (defB != null) {
            pose.pushPose();
            pose.translate(RIGHT_X, -3.55f + Mth.sin(timeSec * 2.1f + 1.4f) * 0.05f, HOLO_Z);
            pose.mulPose(Axis.YP.rotationDegrees(-Mth.sin(timeSec * 1.4f) * 18f));
            if (d.defModeB()) pose.mulPose(Axis.ZP.rotationDegrees(-90f));
            pose.scale(0.86f, 0.86f, 0.86f);
            CardRenderUtil.renderCard3D(pose, buffers, defB, false, false, 0,
                    CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, timeSec);
            pose.popPose();
        }

        // ============================================================
        // PASS 2: TRANSLUCENT VFX (lasers, shields, projector rays!)
        // ============================================================
        VertexConsumer glow = buffers.getBuffer(RenderType.entityTranslucent(CardRenderUtil.WHITE));
        if (d.guardA() && defA != null) {
            CardRenderUtil.renderBox(glow, pose, -1.92f, -0.82f, SCREEN_Z + 0.14f, -0.72f, 0.78f, SCREEN_Z + 0.72f,
                    98, 224, 255, 85, CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        }
        if (d.guardB() && defB != null) {
            CardRenderUtil.renderBox(glow, pose, 0.72f, -0.82f, SCREEN_Z + 0.14f, 1.92f, 0.78f, SCREEN_Z + 0.72f,
                    98, 224, 255, 85, CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        }
        if (animActive) {
            float inv = 1f - at;
            if (d.animKind() == 3) {
                float bw = 0.18f + inv * 0.24f;
                CardRenderUtil.renderBox(glow, pose, -1.2f, -bw, SCREEN_Z + 0.56f, 1.2f, bw, SCREEN_Z + 0.78f,
                        255, 160, 248, (int) (235 * inv), CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            } else if (d.animKind() == 4) {
                float tx = d.animFromA() ? 1.32f : -1.32f;
                CardRenderUtil.renderBox(glow, pose, tx - 0.85f, -0.92f, SCREEN_Z + 0.58f, tx + 0.85f, 0.85f, SCREEN_Z + 0.80f,
                        255, 84, 84, (int) (210 * inv), CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            } else if (d.animKind() == 1) {
                float tx = d.animFromA() ? 1.32f : -1.32f;
                CardRenderUtil.renderBox(glow, pose, tx - 0.56f, -0.56f, SCREEN_Z + 0.58f, tx + 0.56f, 0.56f, SCREEN_Z + 0.74f,
                        255, 224, 118, (int) (190 * inv), CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            }
        }
        drawHoloProjectorBeams(glow, pose, timeSec);

        // ============================================================
        // PASS 3: ULTRA-CRISP FULL-NAME BROADCAST TEXT & HOLOGRAMS
        // ============================================================
        drawText(pose, buffers, font, (blinkOnAir ? "● ON AIR" : "○ ON AIR") + "  •  CAM 1", LEFT_X, 1.82f, SCREEN_Z + 0.78f, 0.030f, 0xFFFF6E6E, false);
        drawText(pose, buffers, font, d.nameA(), LEFT_X, -1.04f, SCREEN_Z + 0.78f, 0.030f, 0xFF8CEEFF, false);
        drawText(pose, buffers, font, d.lpA() + " LP • " + d.koA() + " KO • " + (d.defModeA() ? "DEF" : "ATK"),
                LEFT_X, -1.42f, SCREEN_Z + 0.78f, 0.025f, d.turnA() ? 0xFFFFE57F : 0xFFFFFFFF, false);

        drawText(pose, buffers, font, (blinkOnAir ? "● LIVE" : "○ LIVE") + (cast ? "  /  "+(d.featuredA()?d.playA():d.playB()).phase() : fighters ? "  /  FIELD CAM" : "  /  CARD CAM"), 0.0f, 1.88f, SCREEN_Z + 0.78f, 0.030f, 0xFFFFE57F, false);
        drawText(pose, buffers, font, "VS", 0.0f, 0.14f, SCREEN_Z + 0.84f, 0.048f, 0xFFFFE57F, true);
        if (animActive && d.animKind() > 0 && d.animKind()<5) {
            String pop = switch (d.animKind()) {
                case 2 -> "✦ COUNTER SHIELD! ✦";
                case 3 -> "★ ULTIMATE -" + d.animDmg() + " ★";
                case 4 -> "☠ KO! -" + d.animDmg();
                default -> "-" + d.animDmg() + " DMG";
            };
            drawText(pose, buffers, font, pop, 0.0f, 1.05f + at * 0.35f, SCREEN_Z + 0.92f, 0.038f, 0xFFFFE57F, true);
        }
        drawText(pose, buffers, font, d.hype() >= 100 ? "★ MAX HYPE! NEXT HIT +25% ★" : "HYPE " + d.hype() + "%  •  " + trim(d.log(), 28),
                0.0f, -1.52f, SCREEN_Z + 0.78f, 0.022f, d.hype() >= 100 ? 0xFFFFA8F5 : 0xFFFFFFFF, false);

        drawText(pose, buffers, font, (blinkOnAir ? "● ON AIR" : "○ ON AIR") + "  •  CAM 3", RIGHT_X, 1.82f, SCREEN_Z + 0.78f, 0.030f, 0xFFFF6E6E, false);
        drawText(pose, buffers, font, d.nameB(), RIGHT_X, -1.04f, SCREEN_Z + 0.78f, 0.030f, 0xFFFF9EA6, false);
        drawText(pose, buffers, font, d.lpB() + " LP • " + d.koB() + " KO • " + (d.defModeB() ? "DEF" : "ATK"),
                RIGHT_X, -1.42f, SCREEN_Z + 0.78f, 0.025f, !d.turnA() ? 0xFFFFE57F : 0xFFFFFFFF, false);

        // Projected Millennium Holograms directly BELOW the 3 screens!
        drawText(pose, buffers, font, "✦ ECLIPSE  /  LIVE ✦", 0.0f, -3.10f, HOLO_Z, 0.032f, 0xFFFFE57F, true);
        String score = d.nameA() + "  " + d.lpA() + " LP [" + d.koA() + "]   VS   [" + d.koB() + "] " + d.lpB() + " LP  " + d.nameB();
        drawText(pose, buffers, font, score, 0.0f, -3.68f, HOLO_Z, 0.024f, 0xFFFFFFFF, true);
        drawText(pose, buffers, font, (d.turnA() ? "◀ " + d.nameA() + "'s TURN" : d.nameB() + "'s TURN ▶") + "  •  HYPE " + d.hype() + "%",
                0.0f, -4.24f, HOLO_Z, 0.023f, d.hype() >= 100 ? 0xFFFFA8F5 : (d.turnA() ? 0xFF8CEEFF : 0xFFFF9EA6), true);

        renderBelowCardHolo(pose, buffers, font, LEFT_X, -4.28f, HOLO_Z, defA, d.slotHpA(), d.guardA(), d.defModeA(), 0xFF8CEEFF);
        renderBelowCardHolo(pose, buffers, font, RIGHT_X, -4.28f, HOLO_Z, defB, d.slotHpB(), d.guardB(), d.defModeB(), 0xFFFF9EA6);
    }

    /** 48+ animated 3D cheering spectators seated across ALL 3 stepped bleacher tiers! */
    private void renderAnimatedCrowd(PoseStack pose, MultiBufferSource buffers, float timeSec,
                                     boolean duelActive, boolean hypedAction, int hype) {
        VertexConsumer vc = buffers.getBuffer(RenderType.entitySolid(CardRenderUtil.WHITE));
        VertexConsumer stickVc = vc;
        int L = CardRenderUtil.FULL_BRIGHT, O = OverlayTexture.NO_OVERLAY;

        float excitement = hypedAction ? 2.8f : (duelActive ? (1.2f + hype / 100f) : 0.45f);
        // Left & Right bleacher bowls (3 tiers x 7 fans per side = 42 fans!)
        for (int side = -1; side <= 1; side += 2) {
            for (int tier = 0; tier < 3; tier++) {
                float x = side * (10.5f + tier * 1.0f);
                float baseY = -7.0f + tier * 1.0f;
                for (int i = 0; i < 7; i++) {
                    float z = 3.5f + i * 2.15f;
                    int seed = (side + 2) * 31 + tier * 13 + i * 7;
                    float wave = Mth.sin(timeSec * (hypedAction ? 10f : 3.2f) + i * 0.65f + tier * 0.4f);
                    float jump = Math.max(0f, wave) * (hypedAction ? 0.32f : 0.09f * excitement);
                    drawCrowdFan(vc, stickVc, pose, x, baseY + jump, z, side < 0 ? 90f : -90f, seed, wave, excitement, L, O);
                }
            }
        }
        // Rear upper balcony fans (12 fans flanking the entrance!)
        for (int i = 0; i < 6; i++) {
            float rx = -9.2f + i * 1.15f;
            float rx2 = 4.2f + i * 1.15f;
            float wave = Mth.sin(timeSec * (hypedAction ? 10f : 3.4f) + i * 0.7f);
            float jump = Math.max(0f, wave) * (hypedAction ? 0.30f : 0.08f * excitement);
            drawCrowdFan(vc, stickVc, pose, rx, -6.0f + jump, 19.5f, 180f, 100 + i * 9, wave, excitement, L, O);
            drawCrowdFan(vc, stickVc, pose, rx2, -6.0f + jump, 19.5f, 180f, 200 + i * 11, wave, excitement, L, O);
        }
    }

    private void drawCrowdFan(VertexConsumer vc, VertexConsumer stickVc, PoseStack pose,
                              float x, float y, float z, float yawDeg, int seed, float wave, float excitement, int L, int O) {
        int[] j = JERSEY_COLS[Math.abs(seed) % JERSEY_COLS.length];
        int skinR = 175 + (seed * 17 & 63), skinG = 130 + (seed * 13 & 47), skinB = 96 + (seed * 7 & 31);
        pose.pushPose();
        pose.translate(x, y, z);
        pose.mulPose(Axis.YP.rotationDegrees(yawDeg));
        // Torso
        CardRenderUtil.renderBox(vc, pose, -0.22f, 0.25f, -0.14f, 0.22f, 0.85f, 0.14f, j[0], j[1], j[2], 255, L, O);
        // Head
        CardRenderUtil.renderBox(vc, pose, -0.19f, 0.85f, -0.19f, 0.19f, 1.23f, 0.19f, skinR, skinG, skinB, 255, L, O);
        // Waving cheering arm holding a glowing light-stick!
        float armDeg = -35f - Math.max(0f, wave) * (35f + 22f * excitement);
        pose.pushPose();
        pose.translate(-0.28f, 0.82f, 0f);
        pose.mulPose(Axis.XP.rotationDegrees(armDeg));
        CardRenderUtil.renderBox(vc, pose, -0.07f, -0.45f, -0.07f, 0.07f, 0.06f, 0.07f, j[0], j[1], j[2], 255, L, O);
        if (seed % 2 == 0) {
            int sr = seed % 4 == 0 ? 98 : 255, sg = seed % 4 == 0 ? 228 : 212, sb = seed % 4 == 0 ? 255 : 88;
            CardRenderUtil.renderBox(stickVc, pose, -0.04f, -0.82f, -0.04f, 0.04f, -0.42f, 0.04f, sr, sg, sb, 235, L, O);
        }
        pose.popPose();
        pose.popPose();
    }

    /** 4 sweeping volumetric Colosseum spotlights + floating golden Millennium Eye crest! */
    private void renderSpotlightsAndCrest(PoseStack pose, MultiBufferSource buffers, float timeSec,
                                          boolean active, boolean maxHype) {
        VertexConsumer glow = buffers.getBuffer(RenderType.entityTranslucent(CardRenderUtil.WHITE));
        int L = CardRenderUtil.FULL_BRIGHT, O = OverlayTexture.NO_OVERLAY;

        float[][] corners = {{-12f, 6.2f, 1.5f}, {12f, 6.2f, 1.5f}, {-12f, 6.2f, 20.5f}, {12f, 6.2f, 20.5f}};
        for (int i = 0; i < 4; i++) {
            float sx = corners[i][0], sy = corners[i][1], sz = corners[i][2];
            float sweep = Mth.sin(timeSec * (maxHype ? 2.8f : 0.95f) + i * 1.57f) * 26f;
            int r = maxHype ? 255 : (i % 2 == 0 ? 98 : 255);
            int g = maxHype ? (i % 2 == 0 ? 228 : 118) : (i % 2 == 0 ? 224 : 214);
            int b = maxHype ? (i % 2 == 0 ? 92 : 248) : (i % 2 == 0 ? 255 : 98);
            int a = active ? (maxHype ? 42 : 26) : 16;

            pose.pushPose();
            pose.translate(sx, sy, sz);
            pose.mulPose(Axis.YP.rotationDegrees((i % 2 == 0 ? 45f : -45f) + sweep));
            pose.mulPose(Axis.XP.rotationDegrees(i < 2 ? 32f : -32f));
            CardRenderUtil.renderBox(glow, pose, -0.45f, -13.5f, -0.45f, 0.45f, 0f, 0.45f, r, g, b, a, L, O);
            pose.popPose();
        }

        // Floating golden Millennium Eye emblem hovering above the middle Jumbotron screen!
        pose.pushPose();
        pose.translate(0.0f, 4.9f + Mth.sin(timeSec * 2.2f) * 0.14f, SCREEN_Z + 0.5f);
        pose.mulPose(Axis.YP.rotationDegrees(timeSec * 28f));
        CardRenderUtil.renderBox(glow, pose, -0.78f, -0.78f, -0.10f, 0.78f, 0.78f, 0.10f, 255, 214, 72, 130, L, O);
        pose.mulPose(Axis.ZP.rotationDegrees(45f));
        CardRenderUtil.renderBox(glow, pose, -0.42f, -0.42f, -0.14f, 0.42f, 0.42f, 0.14f, 110, 232, 255, 200, L, O);
        pose.popPose();
    }

    private void renderBelowCardHolo(PoseStack pose, MultiBufferSource buffers, Font font,
                                     float x, float y, float z, CardDefinition def, int slotHp,
                                     boolean guarding, boolean defMode, int accentCol) {
        if (def == null) {
            drawText(pose, buffers, font, "[ NO CARD PLAYED ]", x, y, z, 0.023f, 0xFFD0D8EC, true);
            return;
        }
        drawText(pose, buffers, font, def.name(), x, y, z, 0.020f, accentCol, true);
        drawText(pose, buffers, font, def.rarity().shortLabel + " • " + def.element().code + " • " + (defMode ? "DEF MODE" : "ATK MODE") + (guarding ? " • SHIELD" : ""),
                x, y - 0.38f, z, 0.019f, defMode ? 0xFF8CEEFF : 0xFFFFE57F, true);
        drawText(pose, buffers, font, "HP " + slotHp + "/" + def.hp() + "  |  ATK " + def.atk(),
                x, y - 0.74f, z, 0.021f, 0xFF8CFF9B, true);
        drawText(pose, buffers, font, "DEF " + def.def() + "  |  SPD " + def.spd(),
                x, y - 1.08f, z, 0.020f, 0xFFFFFFFF, true);
    }

    private void renderPlayerCamAvatar(PoseStack pose, MultiBufferSource buffers, Minecraft mc,
                                       UUID playerId, boolean isNpc, int npcDiff,
                                       float x, float y, float z, float scale,
                                       boolean attacking, float at, float timeSec, float baseYaw) {
        if (isNpc) {
            VertexConsumer vc = buffers.getBuffer(RenderType.entitySolid(CardRenderUtil.WHITE));
            pose.pushPose();
            pose.translate(x, y, z);
            pose.mulPose(Axis.YP.rotationDegrees(baseYaw + Mth.sin(timeSec * 1.4f) * 16f));
            DuelTableWorldRenderer.renderNpcRivalAvatar(vc, pose, npcDiff, scale, 0f, attacking, at, timeSec);
            pose.popPose();
            return;
        }
        float yaw = 0, pitch = 0;
        ResourceLocation skin = null;
        if (mc.level != null && playerId != null) {
            Player p = mc.level.getPlayerByUUID(playerId);
            if (p instanceof AbstractClientPlayer acp) {
                skin = acp.getSkinTextureLocation();
                yaw = Mth.clamp(Mth.wrapDegrees(acp.getYHeadRot()-acp.yBodyRot),-55,55);
                pitch = Mth.clamp(acp.getXRot(),-40,40);
            }
        }
        float bob = Mth.sin(timeSec * 2.6f) * 0.04f;
        float armPitch = attacking ? -72f * Mth.sin(Math.min(1f, at * 1.4f) * (float) Math.PI) : (Mth.sin(timeSec * 2.0f) * 8f);
        int L = CardRenderUtil.FULL_BRIGHT, O = OverlayTexture.NO_OVERLAY;

        pose.pushPose();
        pose.translate(x, y + bob, z);
        pose.mulPose(Axis.YP.rotationDegrees(baseYaw + Mth.sin(timeSec * 1.3f) * 16f));
        pose.scale(scale, scale, scale);

        if (skin != null) {
            VertexConsumer skinVc = buffers.getBuffer(RenderType.entityCutoutNoCull(skin));
            pose.pushPose();
            pose.translate(0,1.44,0);
            pose.mulPose(Axis.YP.rotationDegrees(-yaw));
            pose.mulPose(Axis.XP.rotationDegrees(pitch));
            pose.translate(0,-1.44,0);
            drawTexturedBox(skinVc, pose, -0.25f, 1.44f, -0.25f, 0.25f, 1.94f, 0.25f, 0, 0, 8, 8, 8, L, O);
            pose.popPose();
            drawTexturedBox(skinVc, pose, -0.25f, 0.72f, -0.13f, 0.25f, 1.44f, 0.13f, 16, 16, 8, 12, 4, L, O);
            pose.pushPose();
            pose.translate(-0.37f, 1.38f, 0f);
            pose.mulPose(Axis.XP.rotationDegrees(armPitch));
            drawTexturedBox(skinVc, pose, -0.12f, -0.66f, -0.12f, 0.12f, 0.06f, 0.12f, 40, 16, 4, 12, 4, L, O);
            pose.popPose();
            pose.pushPose();
            pose.translate(0.37f, 1.38f, 0f);
            pose.mulPose(Axis.XP.rotationDegrees(-armPitch * 0.3f));
            drawTexturedBox(skinVc, pose, -0.12f, -0.66f, -0.12f, 0.12f, 0.06f, 0.12f, 32, 48, 4, 12, 4, L, O);
            pose.popPose();
            drawTexturedBox(skinVc, pose, -0.24f, 0f, -0.12f, -0.01f, 0.72f, 0.12f, 0, 16, 4, 12, 4, L, O);
            drawTexturedBox(skinVc, pose, 0.01f, 0f, -0.12f, 0.24f, 0.72f, 0.12f, 16, 48, 4, 12, 4, L, O);
        } else {
            VertexConsumer vc = buffers.getBuffer(RenderType.entitySolid(CardRenderUtil.WHITE));
            CardRenderUtil.renderBox(vc, pose, -0.24f, 0f, -0.13f, 0.24f, 0.72f, 0.13f, 40, 52, 78, 255, L, O);
            CardRenderUtil.renderBox(vc, pose, -0.28f, 0.72f, -0.14f, 0.28f, 1.44f, 0.14f, 64, 168, 224, 255, L, O);
            CardRenderUtil.renderBox(vc, pose, -0.24f, 1.44f, -0.24f, 0.24f, 1.92f, 0.24f, 228, 198, 164, 255, L, O);
        }
        pose.popPose();
    }

    private void draw3DBar(VertexConsumer vc, PoseStack pose, float cx, float cy, float z, float w, float h,
                           float pct, int r, int g, int b) {
        pct = Mth.clamp(pct, 0f, 1f);
        float hw = w * 0.5f, hh = h * 0.5f;
        CardRenderUtil.renderBox(vc, pose, cx - hw, cy - hh, z - 0.02f, cx + hw, cy + hh, z, 18, 22, 34, 255, CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        if (pct > 0.01f) {
            CardRenderUtil.renderBox(vc, pose, cx - hw, cy - hh, z, cx - hw + w * pct, cy + hh, z + 0.03f, r, g, b, 255, CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        }
    }

    private void drawReticles(VertexConsumer vc, PoseStack pose, float cx, float cy, float z, float hw, float hh,
                              int r, int g, int b) {
        float len = 0.42f, t = 0.045f;
        int L = CardRenderUtil.FULL_BRIGHT, O = OverlayTexture.NO_OVERLAY;
        for (int sx : new int[]{-1, 1}) {
            for (int sy : new int[]{-1, 1}) {
                float ox = cx + sx * hw, oy = cy + sy * hh;
                CardRenderUtil.renderBox(vc, pose, Math.min(ox, ox - sx * len), oy - t, z, Math.max(ox, ox - sx * len), oy + t, z + 0.02f, r, g, b, 255, L, O);
                CardRenderUtil.renderBox(vc, pose, ox - t, Math.min(oy, oy - sy * len), z, ox + t, Math.max(oy, oy - sy * len), z + 0.02f, r, g, b, 255, L, O);
            }
        }
    }

    private void drawTexturedBox(VertexConsumer vc, PoseStack pose,
                                 float x1, float y1, float z1, float x2, float y2, float z2,
                                 int u0, int v0, int w, int h, int d, int light, int overlay) {
        float tw = 64f, th = 64f;
        CardRenderUtil.quad(vc, pose, x1, y1, z2, x2, y1, z2, x2, y2, z2, x1, y2, z2,
                (u0 + d) / tw, (v0 + d + h) / th, (u0 + d + w) / tw, (v0 + d) / th, 0, 0, 1, 255, 255, 255, 255, light, overlay);
        CardRenderUtil.quad(vc, pose, x2, y1, z1, x1, y1, z1, x1, y2, z1, x2, y2, z1,
                (u0 + d + w + d) / tw, (v0 + d + h) / th, (u0 + d + w + d + w) / tw, (v0 + d) / th, 0, 0, -1, 255, 255, 255, 255, light, overlay);
        CardRenderUtil.quad(vc, pose, x1, y2, z2, x2, y2, z2, x2, y2, z1, x1, y2, z1,
                (u0 + d) / tw, (v0 + d) / th, (u0 + d + w) / tw, v0 / th, 0, 1, 0, 255, 255, 255, 255, light, overlay);
        CardRenderUtil.quad(vc, pose, x2, y1, z2, x2, y1, z1, x2, y2, z1, x2, y2, z2,
                (u0 + d + w) / tw, (v0 + d + h) / th, (u0 + d + w + d) / tw, (v0 + d) / th, 1, 0, 0, 255, 255, 255, 255, light, overlay);
        CardRenderUtil.quad(vc, pose, x1, y1, z1, x1, y1, z2, x1, y2, z2, x1, y2, z1,
                u0 / tw, (v0 + d + h) / th, (u0 + d) / tw, (v0 + d) / th, -1, 0, 0, 255, 255, 255, 255, light, overlay);
    }

    private void drawScreenPanel(VertexConsumer vc, PoseStack pose, float cx, float cy, float z,
                                 float hw, float hh, int br, int bg, int bb, int fr, int fg, int fb) {
        int L = CardRenderUtil.FULL_BRIGHT, O = OverlayTexture.NO_OVERLAY;
        CardRenderUtil.renderBox(vc, pose, cx - hw, cy - hh, z - 0.08f, cx + hw, cy + hh, z, br, bg, bb, 255, L, O);
        float bt = 0.16f;
        CardRenderUtil.renderBox(vc, pose, cx - hw - bt, cy + hh, z - 0.10f, cx + hw + bt, cy + hh + bt, z + 0.07f, fr, fg, fb, 255, L, O);
        CardRenderUtil.renderBox(vc, pose, cx - hw - bt, cy - hh - bt, z - 0.10f, cx + hw + bt, cy - hh, z + 0.07f, fr, fg, fb, 255, L, O);
        CardRenderUtil.renderBox(vc, pose, cx - hw - bt, cy - hh, z - 0.10f, cx - hw, cy + hh, z + 0.07f, fr, fg, fb, 255, L, O);
        CardRenderUtil.renderBox(vc, pose, cx + hw, cy - hh, z - 0.10f, cx + hw + bt, cy + hh, z + 0.07f, fr, fg, fb, 255, L, O);
    }

    private void drawHoloProjectorBeams(VertexConsumer glow, PoseStack pose, float timeSec) {
        int pulse = (int) (36 + 18 * Math.sin(timeSec * 3.8f));
        CardRenderUtil.renderBox(glow, pose, LEFT_X - 0.22f, -3.2f, SCREEN_Z + 0.25f, LEFT_X + 0.22f, -2.15f, HOLO_Z - 0.1f, 98, 214, 245, pulse, CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        CardRenderUtil.renderBox(glow, pose, -0.28f, -3.1f, SCREEN_Z + 0.25f, 0.28f, -2.15f, HOLO_Z - 0.1f, 245, 206, 112, pulse, CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        CardRenderUtil.renderBox(glow, pose, RIGHT_X - 0.22f, -3.2f, SCREEN_Z + 0.25f, RIGHT_X + 0.22f, -2.15f, HOLO_Z - 0.1f, 255, 112, 128, pulse, CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
    }

    private void drawText(PoseStack pose, MultiBufferSource buffers, Font font,
                          String text, float x, float y, float z, float scale, int color, boolean withPlaque) {
        pose.pushPose();
        pose.translate(x, y, z);
        if (withPlaque) {
            float halfW = (font.width(text) * scale) / 2f + 0.14f;
            VertexConsumer plaque = buffers.getBuffer(RenderType.entitySolid(CardRenderUtil.WHITE));
            CardRenderUtil.renderBox(plaque, pose, -halfW, -scale * 11.4f, -0.09f, halfW, scale * 2.8f, -0.05f,
                    8, 11, 20, 255, CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        }
        pose.scale(scale, -scale, 1.0f);
        font.drawInBatch(text, -font.width(text) / 2f, 0f, color, false, pose.last().pose(), buffers,
                Font.DisplayMode.NORMAL, 0, CardRenderUtil.FULL_BRIGHT);
        pose.popPose();
    }

    private static String trim(String s, int max) {
        if (s == null || s.length() <= max) return s == null ? "" : s;
        return s.substring(0, max - 1) + "…";
    }
}
