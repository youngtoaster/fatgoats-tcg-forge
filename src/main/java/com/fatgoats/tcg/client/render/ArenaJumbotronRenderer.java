package com.fatgoats.tcg.client.render;

import com.fatgoats.tcg.block.ArenaJumbotronBlockEntity;
import com.fatgoats.tcg.block.StadiumBlocks;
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
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;

import java.util.List;
import java.util.UUID;

/**
 * Renders the Duel Arena Stadium's 3 GIANT Overhead Live Camera Screens
 * + Floating Holograms projected directly BELOW them!
 *   - LEFT SCREEN  (CAM 1): Live 3D camera feed of Player A (real Minecraft skin avatar + LP/KO/Turn)
 *   - MIDDLE SCREEN(CAM 2): Live 3D camera feed of Cards at Play (both 3D cards + live battle VFX!)
 *   - RIGHT SCREEN (CAM 3): Live 3D camera feed of Player B / NPC Goat Duelist (+ LP/KO/Turn)
 *   - BELOW SCREENS       : Giant hovering Hologram Scoreboard + Left/Right Card Stat Holograms!
 */
public class ArenaJumbotronRenderer implements BlockEntityRenderer<ArenaJumbotronBlockEntity> {
    private static final float SCREEN_Z = 0.62f;
    private static final float HOLO_Z = 1.15f;
    private static final float LEFT_X = -6.0f;
    private static final float RIGHT_X = 6.0f;
    private static final long ANIM_MS = 1350L;

    public ArenaJumbotronRenderer(BlockEntityRendererProvider.Context ctx) {}

    @Override
    public boolean shouldRenderOffScreen(ArenaJumbotronBlockEntity be) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 96;
    }

    @Override
    public void render(ArenaJumbotronBlockEntity be, float pt, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (be.getLevel() == null) return;
        Minecraft mc = Minecraft.getInstance();
        Font font = mc.font;
        Direction facing = be.getBlockState().getValue(StadiumBlocks.ArenaJumbotronCoreBlock.FACING);
        long now = System.currentTimeMillis();
        float timeSec = com.fatgoats.tcg.client.screen.VaultTheme.seconds();

        // STRICTLY lock to the stadium's single center table when linked & register so table skips duplicate holograms!
        net.minecraft.core.BlockPos linked = be.getLinkedTablePos();
        DuelTableWorldRenderer.DuelSnapshot d = null;
        if (linked != null) {
            DuelTableWorldRenderer.LINKED_JUMBOTRON_TABLES.add(linked);
            d = DuelTableWorldRenderer.getDuelAtTable(linked);
        } else {
            List<DuelTableWorldRenderer.DuelSnapshot> nearby = DuelTableWorldRenderer.getActiveDuelsNear(be.getBlockPos(), 26.0);
            if (!nearby.isEmpty()) d = nearby.get(0);
        }

        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        // Local +Z points EXACTLY in facing direction for N/S/E/W!
        pose.mulPose(Axis.YP.rotationDegrees(-facing.toYRot()));

        if (d == null) {
            renderStandbyBroadcast(pose, buffers, font, timeSec);
        } else {
            renderLiveBroadcast(pose, buffers, font, mc, d, now, timeSec);
        }

        pose.popPose();
    }

    /** Sleek animated standby broadcast when no duel is currently running inside the stadium. */
    private void renderStandbyBroadcast(PoseStack pose, MultiBufferSource buffers, Font font, float timeSec) {
        VertexConsumer solid = buffers.getBuffer(RenderType.entitySolid(CardRenderUtil.WHITE));
        // Dark screen displays across all 3 bays
        drawScreenPanel(solid, pose, LEFT_X, 0.0f, SCREEN_Z, 2.45f, 1.95f, 12, 18, 34, 98, 214, 245);
        drawScreenPanel(solid, pose, 0.0f, 0.0f, SCREEN_Z, 2.60f, 2.05f, 14, 14, 28, 245, 206, 112);
        drawScreenPanel(solid, pose, RIGHT_X, 0.0f, SCREEN_Z, 2.45f, 1.95f, 28, 14, 22, 255, 112, 128);

        // Rotating featured showcase card on the middle screen!
        if (!ModCards.ALL.isEmpty()) {
            int idx = (int) (timeSec * 0.25f) % ModCards.ALL.size();
            CardDefinition feat = ModCards.ALL.get(idx);
            pose.pushPose();
            float beat = timeSec % 4f;
            float edge = Math.min(1f,Math.min(beat,4f-beat)/.42f);
            float sweep = 1f-edge*edge*(3f-2f*edge);
            pose.translate(0.0f, -0.05f + Mth.sin(timeSec*2f)*.085f, SCREEN_Z + 0.36f);
            pose.mulPose(Axis.YP.rotationDegrees((beat<2?1:-1)*sweep*90f));
            pose.mulPose(Axis.YP.rotationDegrees(Mth.sin(timeSec * 1.4f) * 22f * (1-sweep)));
            pose.scale(1.55f, 1.55f, 1.55f);
            CardRenderUtil.renderCard3D(pose, buffers, feat, false, true, 0,
                    CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, timeSec);
            pose.popPose();
        }

        // Subtle sweeping broadcast scanline glow strictly close to canvas (never touching text!)
        VertexConsumer glow = buffers.getBuffer(RenderType.entityTranslucent(CardRenderUtil.WHITE));
        float scanY = -1.75f + ((timeSec * 0.9f) % 3.5f);
        CardRenderUtil.renderBox(glow, pose, LEFT_X - 2.3f, scanY, SCREEN_Z + 0.02f, LEFT_X + 2.3f, scanY + 0.07f, SCREEN_Z + 0.03f, 98, 214, 245, 52, CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        CardRenderUtil.renderBox(glow, pose, -2.4f, scanY, SCREEN_Z + 0.02f, 2.4f, scanY + 0.07f, SCREEN_Z + 0.03f, 245, 206, 112, 52, CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        CardRenderUtil.renderBox(glow, pose, RIGHT_X - 2.3f, scanY, SCREEN_Z + 0.02f, RIGHT_X + 2.3f, scanY + 0.07f, SCREEN_Z + 0.03f, 255, 112, 128, 52, CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);

        // Projection rays down to standby holograms below the 3 screens!
        drawHoloProjectorBeams(glow, pose, timeSec);

        // Crisp high-contrast standby labels pulled well forward (zero Z-fighting!)
        drawText(pose, buffers, font, "● STANDBY • CAM 1", LEFT_X, 1.56f, SCREEN_Z + 0.34f, 0.032f, 0xFF8CEEFF, false);
        drawText(pose, buffers, font, "PLAYER A", LEFT_X, 0.25f, SCREEN_Z + 0.34f, 0.046f, 0xFFFFFFFF, false);
        drawText(pose, buffers, font, "READY", LEFT_X, -0.35f, SCREEN_Z + 0.34f, 0.038f, 0xFF8CFF9B, false);

        drawText(pose, buffers, font, "✦ FATGOATS STADIUM ✦", 0.0f, 1.66f, SCREEN_Z + 0.34f, 0.034f, 0xFFFFE57F, false);
        drawText(pose, buffers, font, "CENTER DUEL FIELD OPEN", 0.0f, -1.28f, SCREEN_Z + 0.34f, 0.029f, 0xFFFFFFFF, false);

        drawText(pose, buffers, font, "● STANDBY • CAM 3", RIGHT_X, 1.56f, SCREEN_Z + 0.34f, 0.032f, 0xFFFF9EA6, false);
        drawText(pose, buffers, font, "PLAYER B / NPC", RIGHT_X, 0.25f, SCREEN_Z + 0.34f, 0.038f, 0xFFFFFFFF, false);
        drawText(pose, buffers, font, "READY", RIGHT_X, -0.35f, SCREEN_Z + 0.34f, 0.038f, 0xFF8CFF9B, false);

        // Standby Hologram banner cleanly BELOW the 3 screens (solid backing plaque!)
        drawText(pose, buffers, font, "✦ GRAND DUEL ARENA ✦", 0.0f, -3.55f, HOLO_Z, 0.038f, 0xFFFFE57F, true);
        drawText(pose, buffers, font, "Right-click any table to challenge a player or battle an NPC!", 0.0f, -4.18f, HOLO_Z, 0.024f, 0xFFFFFFFF, true);
    }

    /** Full live 3-screen camera broadcast + projected holograms underneath! */
    private void renderLiveBroadcast(PoseStack pose, MultiBufferSource buffers, Font font,
                                     Minecraft mc, DuelTableWorldRenderer.DuelSnapshot d, long now, float timeSec) {
        CardDefinition defA = d.cardA().isEmpty() ? null : ModCards.get(d.cardA());
        CardDefinition defB = d.cardB().isEmpty() ? null : ModCards.get(d.cardB());
        long animElapsed = d.animKind() > 0 ? (now - d.animStartMs()) : ANIM_MS + 1;
        boolean animActive = animElapsed >= 0 && animElapsed < ANIM_MS;
        float at = animActive ? (animElapsed / (float) ANIM_MS) : 1f;

        // ============================================================
        // PASS 1: SOLID BACKGROUNDS, LIVE 3D CARDS & PLAYER CAM AVATARS
        // ============================================================
        VertexConsumer solid = buffers.getBuffer(RenderType.entitySolid(CardRenderUtil.WHITE));
        // Left: Player A Cam (active turn lights up bright cyan-gold!)
        drawScreenPanel(solid, pose, LEFT_X, 0.0f, SCREEN_Z, 2.45f, 1.95f,
                10, 20, 42, d.turnA() ? 124 : 72, d.turnA() ? 238 : 168, d.turnA() ? 255 : 225);
        // Middle: Cards at Play Cam
        drawScreenPanel(solid, pose, 0.0f, 0.0f, SCREEN_Z, 2.60f, 2.05f,
                14, 14, 28, 245, 206, 112);
        // Right: Player B / NPC Cam
        drawScreenPanel(solid, pose, RIGHT_X, 0.0f, SCREEN_Z, 2.45f, 1.95f,
                38, 12, 22, !d.turnA() ? 255 : 196, !d.turnA() ? 132 : 84, !d.turnA() ? 138 : 96);

        // CAM 1 — Live 3D Player A Avatar using REAL Minecraft player skin!
        boolean aAttacking = animActive && d.animFromA() && (d.animKind() == 1 || d.animKind() == 3);
        renderPlayerCamAvatar(pose, buffers, mc, d.idA(), false, 0,
                LEFT_X, -0.82f, SCREEN_Z + 0.56f, 0.92f, aAttacking, at, timeSec, 18f);

        // CAM 3 — Live 3D Player B Skin Avatar OR Animated 3D NPC Goat Duelist!
        boolean bAttacking = animActive && !d.animFromA() && (d.animKind() == 1 || d.animKind() == 3);
        renderPlayerCamAvatar(pose, buffers, mc, d.idB(), d.isNpc(), d.npcDiff(),
                RIGHT_X, -0.82f, SCREEN_Z + 0.56f, 0.92f, bAttacking, at, timeSec, -18f);

        // CAM 2 — Live 3D Cards at Play Action Camera (synchronized lunge/ultimate/KO!)
        float aOffX = 0f, aOffY = Mth.sin(timeSec * 2.5f) * 0.06f, bOffX = 0f, bOffY = Mth.sin(timeSec * 2.5f + 1.4f) * 0.06f;
        if (animActive) {
            float lunge = Mth.sin(Math.min(1f, at * 1.4f) * (float) Math.PI);
            if (d.animKind() == 1) {
                if (d.animFromA()) aOffX += lunge * 0.85f;
                else bOffX -= lunge * 0.85f;
            } else if (d.animKind() == 3) {
                float lift = Mth.sin(at * (float) Math.PI);
                if (d.animFromA()) { aOffY += lift * 0.28f; aOffX += lunge * 0.42f; }
                else { bOffY += lift * 0.28f; bOffX -= lunge * 0.42f; }
            } else if (d.animKind() == 4) {
                float shake = (1f - at) * 0.16f;
                if (d.animFromA()) bOffX += Mth.sin(timeSec * 45f) * shake;
                else aOffX += Mth.sin(timeSec * 45f) * shake;
            }
        }
        if (defA != null) {
            pose.pushPose();
            pose.translate(-1.22f + aOffX, -0.05f + aOffY, SCREEN_Z + 0.42f);
            pose.mulPose(Axis.YP.rotationDegrees(12f));
            pose.scale(1.38f, 1.38f, 1.38f);
            CardRenderUtil.renderCard3D(pose, buffers, defA, false, false, 0,
                    CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, timeSec);
            pose.popPose();
        }
        if (defB != null) {
            pose.pushPose();
            pose.translate(1.22f + bOffX, -0.05f + bOffY, SCREEN_Z + 0.42f);
            pose.mulPose(Axis.YP.rotationDegrees(-12f));
            pose.scale(1.38f, 1.38f, 1.38f);
            CardRenderUtil.renderCard3D(pose, buffers, defB, false, false, 0,
                    CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, timeSec);
            pose.popPose();
        }

        // Miniature 3D Cards inside the Hologram plaques BELOW the left & right screens!
        if (defA != null) {
            pose.pushPose();
            pose.translate(LEFT_X, -3.55f + Mth.sin(timeSec * 2.1f) * 0.05f, HOLO_Z);
            pose.mulPose(Axis.YP.rotationDegrees(Mth.sin(timeSec * 1.4f) * 18f));
            pose.scale(0.88f, 0.88f, 0.88f);
            CardRenderUtil.renderCard3D(pose, buffers, defA, false, false, 0,
                    CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, timeSec);
            pose.popPose();
        }
        if (defB != null) {
            pose.pushPose();
            pose.translate(RIGHT_X, -3.55f + Mth.sin(timeSec * 2.1f + 1.4f) * 0.05f, HOLO_Z);
            pose.mulPose(Axis.YP.rotationDegrees(-Mth.sin(timeSec * 1.4f) * 18f));
            pose.scale(0.88f, 0.88f, 0.88f);
            CardRenderUtil.renderCard3D(pose, buffers, defB, false, false, 0,
                    CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, timeSec);
            pose.popPose();
        }

        // ============================================================
        // PASS 2: TRANSLUCENT VFX (live battle beams, guards, holo rays!)
        // ============================================================
        VertexConsumer glow = buffers.getBuffer(RenderType.entityTranslucent(CardRenderUtil.WHITE));

        // Guard domes on middle camera feed!
        if (d.guardA() && defA != null) {
            CardRenderUtil.renderBox(glow, pose, -1.78f, -0.78f, SCREEN_Z + 0.14f, -0.66f, 0.68f, SCREEN_Z + 0.70f,
                    98, 224, 255, 80, CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        }
        if (d.guardB() && defB != null) {
            CardRenderUtil.renderBox(glow, pose, 0.66f, -0.78f, SCREEN_Z + 0.14f, 1.78f, 0.68f, SCREEN_Z + 0.70f,
                    98, 224, 255, 80, CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        }

        // Synchronized battle animation VFX on Middle Screen!
        if (animActive) {
            float inv = 1f - at;
            if (d.animKind() == 3) { // ULTIMATE laser beam right across the Jumbotron!
                float bw = 0.16f + inv * 0.20f;
                CardRenderUtil.renderBox(glow, pose, -1.1f, -0.05f - bw, SCREEN_Z + 0.56f, 1.1f, -0.05f + bw, SCREEN_Z + 0.74f,
                        255, 160, 248, (int) (225 * inv), CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            } else if (d.animKind() == 4) { // KO Crimson flash across defender card!
                float tx = d.animFromA() ? 1.22f : -1.22f;
                CardRenderUtil.renderBox(glow, pose, tx - 0.75f, -0.85f, SCREEN_Z + 0.58f, tx + 0.75f, 0.75f, SCREEN_Z + 0.78f,
                        255, 84, 84, (int) (200 * inv), CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            } else if (d.animKind() == 1) { // Strike flash!
                float tx = d.animFromA() ? 1.22f : -1.22f;
                CardRenderUtil.renderBox(glow, pose, tx - 0.52f, -0.52f, SCREEN_Z + 0.58f, tx + 0.52f, 0.52f, SCREEN_Z + 0.72f,
                        255, 224, 118, (int) (185 * inv), CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            }
        }

        // Holographic projection light cones descending from the 3 screens to the holograms BELOW!
        drawHoloProjectorBeams(glow, pose, timeSec);

        // ============================================================
        // PASS 3: CRISP BROADCAST TEXT & FLOATING HOLOGRAMS BELOW SCREENS
        // ============================================================
        // --- LEFT SCREEN TEXT (CAM 1: PLAYER A) — pulled well ahead of avatars & glass! ---
        drawText(pose, buffers, font, "● LIVE  •  CAM 1", LEFT_X, 1.66f, SCREEN_Z + 0.72f, 0.030f, 0xFFFF6E6E, false);
        drawText(pose, buffers, font, d.nameA(), LEFT_X, -1.04f, SCREEN_Z + 0.72f, 0.032f, 0xFF8CEEFF, false);
        drawText(pose, buffers, font, d.lpA() + " LP  •  " + d.koA() + " KO" + (d.guardA() ? "  • GUARD" : ""),
                LEFT_X, -1.46f, SCREEN_Z + 0.72f, 0.028f, d.turnA() ? 0xFF8CFF9B : 0xFFFFFFFF, false);

        // --- MIDDLE SCREEN TEXT (CAM 2: CARDS AT PLAY) ---
        drawText(pose, buffers, font, "● LIVE  •  CAM 2: CARDS AT PLAY", 0.0f, 1.72f, SCREEN_Z + 0.72f, 0.030f, 0xFFFFE57F, false);
        drawText(pose, buffers, font, "VS", 0.0f, 0.14f, SCREEN_Z + 0.78f, 0.044f, 0xFFFFE57F, true);
        if (animActive && d.animKind() > 0) {
            String pop = switch (d.animKind()) {
                case 2 -> "✦ GUARD! ✦";
                case 3 -> "★ ULTIMATE -" + d.animDmg() + " ★";
                case 4 -> "☠ KO! -" + d.animDmg();
                default -> "-" + d.animDmg() + " DMG";
            };
            drawText(pose, buffers, font, pop, 0.0f, 0.96f + at * 0.35f, SCREEN_Z + 0.88f, 0.038f, 0xFFFFE57F, true);
        }
        drawText(pose, buffers, font, trim(d.log(), 34), 0.0f, -1.48f, SCREEN_Z + 0.72f, 0.026f, 0xFFFFFFFF, false);

        // --- RIGHT SCREEN TEXT (CAM 3: PLAYER B / NPC) ---
        drawText(pose, buffers, font, "● LIVE  •  CAM 3", RIGHT_X, 1.66f, SCREEN_Z + 0.72f, 0.030f, 0xFFFF6E6E, false);
        drawText(pose, buffers, font, d.nameB(), RIGHT_X, -1.04f, SCREEN_Z + 0.72f, 0.032f, 0xFFFF9EA6, false);
        drawText(pose, buffers, font, d.lpB() + " LP  •  " + d.koB() + " KO" + (d.guardB() ? "  • GUARD" : ""),
                RIGHT_X, -1.46f, SCREEN_Z + 0.72f, 0.028f, !d.turnA() ? 0xFF8CFF9B : 0xFFFFFFFF, false);

        // --- PROJECTED STADIUM HOLOGRAMS DIRECTLY BELOW THE 3 SCREENS! ---
        drawText(pose, buffers, font, "✦ LIVE STADIUM SCOREBOARD ✦", 0.0f, -3.10f, HOLO_Z, 0.032f, 0xFFFFE57F, true);
        String score = d.nameA() + "  " + d.lpA() + " LP [" + d.koA() + "]   VS   [" + d.koB() + "] " + d.lpB() + " LP  " + d.nameB();
        drawText(pose, buffers, font, score, 0.0f, -3.68f, HOLO_Z, 0.025f, 0xFFFFFFFF, true);
        drawText(pose, buffers, font, (d.turnA() ? "◀ " + d.nameA() + "'s TURN" : d.nameB() + "'s TURN ▶"),
                0.0f, -4.24f, HOLO_Z, 0.026f, d.turnA() ? 0xFF8CEEFF : 0xFFFF9EA6, true);

        // Left Card Stat Hologram (beneath Cam 1!)
        renderBelowCardHolo(pose, buffers, font, LEFT_X, -4.26f, HOLO_Z, defA, d.slotHpA(), d.guardA(), 0xFF8CEEFF);
        // Right Card Stat Hologram (beneath Cam 3!)
        renderBelowCardHolo(pose, buffers, font, RIGHT_X, -4.26f, HOLO_Z, defB, d.slotHpB(), d.guardB(), 0xFFFF9EA6);
    }

    private void renderBelowCardHolo(PoseStack pose, MultiBufferSource buffers, Font font,
                                     float x, float y, float z, CardDefinition def, int slotHp, boolean guarding, int accentCol) {
        if (def == null) {
            drawText(pose, buffers, font, "[ NO CARD PLAYED ]", x, y, z, 0.023f, 0xFFD0D8EC, true);
            return;
        }
        drawText(pose, buffers, font, def.name(), x, y, z, 0.020f, accentCol, true);
        drawText(pose, buffers, font, def.rarity().shortLabel + " • " + def.element().code + (guarding ? " • GUARD" : ""),
                x, y - 0.38f, z, 0.021f, 0xFFFFE57F, true);
        drawText(pose, buffers, font, "HP " + slotHp + "/" + def.hp() + "  |  ATK " + def.atk(),
                x, y - 0.74f, z, 0.021f, 0xFF8CFF9B, true);
        drawText(pose, buffers, font, "DEF " + def.def() + "  |  SPD " + def.spd(),
                x, y - 1.08f, z, 0.020f, 0xFFFFFFFF, true);
    }

    /** Renders a live 3D rotating camera portrait of the player (REAL skin!) or NPC Goat Duelist! */
    private void renderPlayerCamAvatar(PoseStack pose, MultiBufferSource buffers, Minecraft mc,
                                       UUID playerId, boolean isNpc, int npcDiff,
                                       float x, float y, float z, float scale,
                                       boolean attacking, float at, float timeSec, float baseYaw) {
        if (isNpc) {
            VertexConsumer vc = buffers.getBuffer(RenderType.entitySolid(CardRenderUtil.WHITE));
            pose.pushPose();
            pose.translate(x, y, z);
            pose.mulPose(Axis.YP.rotationDegrees(baseYaw + 180f + Mth.sin(timeSec * 1.4f) * 16f));
            DuelTableWorldRenderer.renderNpcRivalAvatar(vc, pose, npcDiff, scale, 0f, attacking, at, timeSec);
            pose.popPose();
            return;
        }

        // Resolve player's ACTUAL skin texture if loaded in world!
        ResourceLocation skin = null;
        if (mc.level != null && playerId != null) {
            Player p = mc.level.getPlayerByUUID(playerId);
            if (p instanceof AbstractClientPlayer acp) {
                skin = acp.getSkinTextureLocation();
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
            // Classic Minecraft 64x64 player skin UV boxes (Head, Torso, Right/Left Arms, Right/Left Legs)
            drawSkinHead(skinVc, pose, L, O);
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
            // Crisp fallback stylized duelist silhouette if player is out of entity range
            VertexConsumer vc = buffers.getBuffer(RenderType.entitySolid(CardRenderUtil.WHITE));
            CardRenderUtil.renderBox(vc, pose, -0.24f, 0f, -0.13f, 0.24f, 0.72f, 0.13f, 40, 52, 78, 255, L, O);
            CardRenderUtil.renderBox(vc, pose, -0.28f, 0.72f, -0.14f, 0.28f, 1.44f, 0.14f, 64, 168, 224, 255, L, O);
            CardRenderUtil.renderBox(vc, pose, -0.24f, 1.44f, -0.24f, 0.24f, 1.92f, 0.24f, 228, 198, 164, 255, L, O);
        }
        pose.popPose();
    }

    private void drawSkinHead(VertexConsumer vc, PoseStack pose, int light, int overlay) {
        drawTexturedBox(vc, pose, -0.25f, 1.44f, -0.25f, 0.25f, 1.94f, 0.25f, 0, 0, 8, 8, 8, light, overlay);
    }

    private void drawTexturedBox(VertexConsumer vc, PoseStack pose,
                                 float x1, float y1, float z1, float x2, float y2, float z2,
                                 int u0, int v0, int w, int h, int d, int light, int overlay) {
        float tw = 64f, th = 64f;
        // Front (+Z)
        CardRenderUtil.quad(vc, pose, x1, y1, z2, x2, y1, z2, x2, y2, z2, x1, y2, z2,
                (u0 + d) / tw, (v0 + d + h) / th, (u0 + d + w) / tw, (v0 + d) / th, 0, 0, 1, 255, 255, 255, 255, light, overlay);
        // Back (-Z)
        CardRenderUtil.quad(vc, pose, x2, y1, z1, x1, y1, z1, x1, y2, z1, x2, y2, z1,
                (u0 + d + w + d) / tw, (v0 + d + h) / th, (u0 + d + w + d + w) / tw, (v0 + d) / th, 0, 0, -1, 255, 255, 255, 255, light, overlay);
        // Top (+Y)
        CardRenderUtil.quad(vc, pose, x1, y2, z2, x2, y2, z2, x2, y2, z1, x1, y2, z1,
                (u0 + d) / tw, (v0 + d) / th, (u0 + d + w) / tw, v0 / th, 0, 1, 0, 255, 255, 255, 255, light, overlay);
        // Right (+X)
        CardRenderUtil.quad(vc, pose, x2, y1, z2, x2, y1, z1, x2, y2, z1, x2, y2, z2,
                (u0 + d + w) / tw, (v0 + d + h) / th, (u0 + d + w + d) / tw, (v0 + d) / th, 1, 0, 0, 255, 255, 255, 255, light, overlay);
        // Left (-X)
        CardRenderUtil.quad(vc, pose, x1, y1, z1, x1, y1, z2, x1, y2, z2, x1, y2, z1,
                u0 / tw, (v0 + d + h) / th, (u0 + d) / tw, (v0 + d) / th, -1, 0, 0, 255, 255, 255, 255, light, overlay);
    }

    private void drawScreenPanel(VertexConsumer vc, PoseStack pose, float cx, float cy, float z,
                                 float hw, float hh, int br, int bg, int bb, int fr, int fg, int fb) {
        int L = CardRenderUtil.FULL_BRIGHT, O = OverlayTexture.NO_OVERLAY;
        // Dark matte LED screen canvas
        CardRenderUtil.renderBox(vc, pose, cx - hw, cy - hh, z - 0.08f, cx + hw, cy + hh, z, br, bg, bb, 255, L, O);
        // Glowing bezel frame edges
        float bt = 0.14f;
        CardRenderUtil.renderBox(vc, pose, cx - hw - bt, cy + hh, z - 0.10f, cx + hw + bt, cy + hh + bt, z + 0.06f, fr, fg, fb, 255, L, O);
        CardRenderUtil.renderBox(vc, pose, cx - hw - bt, cy - hh - bt, z - 0.10f, cx + hw + bt, cy - hh, z + 0.06f, fr, fg, fb, 255, L, O);
        CardRenderUtil.renderBox(vc, pose, cx - hw - bt, cy - hh, z - 0.10f, cx - hw, cy + hh, z + 0.06f, fr, fg, fb, 255, L, O);
        CardRenderUtil.renderBox(vc, pose, cx + hw, cy - hh, z - 0.10f, cx + hw + bt, cy + hh, z + 0.06f, fr, fg, fb, 255, L, O);
    }

    private void drawHoloProjectorBeams(VertexConsumer glow, PoseStack pose, float timeSec) {
        int pulse = (int) (36 + 18 * Math.sin(timeSec * 3.8f));
        // Subtle descending translucent energy emitters directly underneath all 3 screens!
        CardRenderUtil.renderBox(glow, pose, LEFT_X - 0.18f, -3.2f, SCREEN_Z + 0.25f, LEFT_X + 0.18f, -2.05f, HOLO_Z - 0.1f,
                98, 214, 245, pulse, CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        CardRenderUtil.renderBox(glow, pose, -0.24f, -3.1f, SCREEN_Z + 0.25f, 0.24f, -2.05f, HOLO_Z - 0.1f,
                245, 206, 112, pulse, CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        CardRenderUtil.renderBox(glow, pose, RIGHT_X - 0.18f, -3.2f, SCREEN_Z + 0.25f, RIGHT_X + 0.18f, -2.05f, HOLO_Z - 0.1f,
                255, 112, 128, pulse, CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
    }

    /**
     * Renders razor-sharp, zero-flicker, zero-Z-fight world text!
     * Always passes backgroundColor=0 to drawInBatch (no coplanar self-clipping!)
     * and keeps Z scale = 1.0f; optional solid dark backing plaque sits safely 0.08m behind.
     */
    private void drawText(PoseStack pose, MultiBufferSource buffers, Font font,
                          String text, float x, float y, float z, float scale, int color, boolean withPlaque) {
        pose.pushPose();
        pose.translate(x, y, z);
        if (withPlaque) {
            float halfW = (font.width(text) * scale) / 2f + 0.14f;
            float hh = scale * 6.2f;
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
