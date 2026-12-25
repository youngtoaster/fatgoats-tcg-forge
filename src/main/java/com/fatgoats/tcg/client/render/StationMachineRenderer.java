package com.fatgoats.tcg.client.render;

import com.fatgoats.tcg.block.SpecialTcgBlocks;
import com.fatgoats.tcg.block.StationMachineBlockEntity;
import com.fatgoats.tcg.client.ClientCache;
import com.fatgoats.tcg.client.screen.VaultTheme;
import com.fatgoats.tcg.data.CardDefinition;
import com.fatgoats.tcg.data.CardHelper;
import com.fatgoats.tcg.data.ModCards;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * Full animated 3D DIEGETIC BlockEntityRenderer for:
 *  - Gacha Machine (`gacha_machine`): The machine itself IS the menu! Hover highlights the coin slot
 *    & crank with live Shard affordability check, plays coin-insert intro -> rapid crank spin ->
 *    capsule launch/crack -> floating prize crystal & zero-Z-fight prize label.
 *  - Vending Stand (`vending_stand`): Built-in shelf price tags ("GOD 400◆", "PACK 75◆", "SELL → ◆"),
 *    live Shard balance reader screen, glowing aim-zone highlight frames directly on each shelf /
 *    scanner slot, robotic gantry arm, spiral coils, hinged flap & card-sale shard explosion!
 */
public class StationMachineRenderer implements BlockEntityRenderer<StationMachineBlockEntity> {
    private static final ResourceLocation BOOSTER_TEX = new ResourceLocation("fatgoats", "textures/item/booster_pack.png");
    private static final ResourceLocation GOD_TEX = new ResourceLocation("fatgoats", "textures/item/god_pack.png");
    private static final ResourceLocation CHAOS_TEX = new ResourceLocation("fatgoats", "textures/item/chaos_pack.png");

    private static final long INTRO_MS = StationMachineBlockEntity.COIN_INSERT_MS;

    private static final int[] CAPSULE_PALETTE = {
            0xFFD966, 0x62D6F5, 0xF08CE8, 0x7CE08A, 0xFF6B6B, 0x8A9BFF, 0xFFA64D,
            0xC084FC, 0x63F3E1, 0xFFE57F, 0xFF7CA3, 0x74E6B0, 0xF5B942, 0x90E0FF
    };

    private final Font font;

    public StationMachineRenderer(BlockEntityRendererProvider.Context ctx) {
        this.font = ctx.getFont();
    }

    @Override
    public boolean shouldRenderOffScreen(StationMachineBlockEntity be) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 64;
    }

    @Override
    public void render(StationMachineBlockEntity be, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int packedLight, int overlay) {
        // Feed active coin-insert / card-scan animations to the 1st/3rd-person handler!
        StationInteractAnimHandler.track(be);

        BlockState state = be.getBlockState();
        float time = VaultTheme.seconds();
        long elapsed = be.getClientAnimElapsedMs();
        int anim = be.getAnimKind();

        Direction facing = Direction.NORTH;
        if (state.hasProperty(SpecialTcgBlocks.GachaMachineBlock.FACING)) {
            facing = state.getValue(SpecialTcgBlocks.GachaMachineBlock.FACING);
        } else if (state.hasProperty(SpecialTcgBlocks.FusionAnvilBlock.FACING)) {
            facing = state.getValue(SpecialTcgBlocks.FusionAnvilBlock.FACING);
        }

        // Check if the local player is aiming directly at this machine!
        Minecraft mc = Minecraft.getInstance();
        boolean aimed = false;
        BlockHitResult bhr = null;
        if (mc.player != null && mc.screen == null && mc.hitResult instanceof BlockHitResult hit
                && hit.getType() == HitResult.Type.BLOCK
                && hit.getBlockPos().equals(be.getBlockPos())) {
            aimed = true;
            bhr = hit;
        }
        int myShards = ClientCache.DATA.getShards();
        ItemStack held = (mc.player != null) ? mc.player.getMainHandItem() : ItemStack.EMPTY;

        pose.pushPose();
        pose.translate(0.5, 0.0, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(-facing.toYRot()));

        if (state.getBlock() instanceof SpecialTcgBlocks.GachaMachineBlock) {
            renderGachaMachine(be, pose, buffers, packedLight, overlay, time, anim, elapsed, aimed, myShards);
        } else if (state.getBlock() instanceof SpecialTcgBlocks.FusionAnvilBlock) {
            renderFusionAnvil(be, pose, buffers, packedLight, overlay, time, anim, elapsed, aimed);
        } else {
            int hoverZone = (aimed && bhr != null)
                    ? SpecialTcgBlocks.resolveVendingZone(be.getBlockPos(), facing, bhr.getLocation(), held)
                    : SpecialTcgBlocks.ZONE_NONE;
            renderVendingMachine(be, pose, buffers, packedLight, overlay, time, anim, elapsed, hoverZone, held, myShards);
        }
        ArcadeObjectRenderer.drawIdleBaseGlow(buffers, pose, time, aimed, anim != StationMachineBlockEntity.ANIM_IDLE);

        pose.popPose();
    }

    // ═══════════════════════════════════════════════════════════════════════════
    //  1. 3D ANIMATED DIEGETIC GACHA MACHINE (~1.92 blocks tall)
    // ═══════════════════════════════════════════════════════════════════════════
    private void renderGachaMachine(StationMachineBlockEntity be, PoseStack pose, MultiBufferSource buffers,
                                    int light, int overlay, float time, int anim, long rawElapsed,
                                    boolean aimed, int myShards) {
        boolean active = (anim == StationMachineBlockEntity.ANIM_GACHA && rawElapsed < (INTRO_MS + 3400L));
        boolean inIntro = (active && rawElapsed < INTRO_MS);
        boolean spinning = (active && rawElapsed >= INTRO_MS);
        float t = spinning ? ((rawElapsed - INTRO_MS) / 1000f) : 0f;
        int fb = CardRenderUtil.FULL_BRIGHT;

        VertexConsumer solid = buffers.getBuffer(RenderType.entitySolid(CardRenderUtil.WHITE));
        VertexConsumer brass = buffers.getBuffer(RenderType.entitySolid(CardRenderUtil.BRASS));
        VertexConsumer obs = buffers.getBuffer(RenderType.entitySolid(CardRenderUtil.OBSIDIAN_GOLD));

        // ── Stepped Obsidian-Crimson Plinth & Corner Feet ──
        CardRenderUtil.renderBox(obs, pose, -0.46f, 0.0f, -0.46f, 0.46f, 0.09f, 0.46f, 255, 255, 255, 255, light, overlay);
        CardRenderUtil.renderBox(brass, pose, -0.43f, 0.09f, -0.43f, 0.43f, 0.13f, 0.43f, 255, 232, 168, 255, light, overlay);

        // ── Lower Arcade Dispenser Cabinet ──
        CardRenderUtil.renderBox(solid, pose, -0.39f, 0.13f, -0.39f, 0.39f, 0.72f, 0.39f, 148, 24, 42, 255, light, overlay);
        CardRenderUtil.renderBox(solid, pose, -0.405f, 0.21f, -0.30f, -0.385f, 0.65f, 0.30f, 22, 24, 38, 255, light, overlay);
        CardRenderUtil.renderBox(solid, pose, 0.385f, 0.21f, -0.30f, 0.405f, 0.65f, 0.30f, 22, 24, 38, 255, light, overlay);
        for (int i = 0; i < 4; i++) {
            float vy = 0.26f + i * 0.10f;
            CardRenderUtil.renderBox(solid, pose, -0.26f, vy, -0.405f, 0.26f, vy + 0.045f, -0.385f, 18, 20, 32, 255, light, overlay);
        }
        for (float sx : new float[]{-0.395f, 0.345f}) {
            for (float sz : new float[]{-0.395f, 0.345f}) {
                CardRenderUtil.renderBox(brass, pose, sx, 0.13f, sz, sx + 0.05f, 0.74f, sz + 0.05f, 255, 220, 140, 255, light, overlay);
            }
        }
        CardRenderUtil.renderBox(brass, pose, -0.42f, 0.72f, -0.42f, 0.42f, 0.79f, 0.42f, 255, 232, 160, 255, light, overlay);
        CardRenderUtil.renderBox(solid, pose, -0.37f, 0.79f, -0.37f, 0.37f, 0.83f, 0.37f, 24, 28, 46, 255, light, overlay);

        // Front brass faceplate
        CardRenderUtil.renderBox(brass, pose, -0.32f, 0.19f, 0.38f, 0.32f, 0.68f, 0.415f, 232, 186, 98, 255, light, overlay);
        CardRenderUtil.renderBox(solid, pose, -0.28f, 0.23f, 0.395f, 0.28f, 0.64f, 0.422f, 16, 19, 32, 255, light, overlay);

        // ── Coin Slot & Pulsing "INSERT" Indicator ──
        boolean coinLit = inIntro || (aimed && myShards >= 60);
        CardRenderUtil.renderBox(brass, pose, 0.15f, 0.47f, 0.415f, 0.24f, 0.60f, 0.445f,
                coinLit ? 255 : 230, coinLit ? 236 : 196, coinLit ? 120 : 122, 255, coinLit ? fb : light, overlay);
        CardRenderUtil.renderBox(solid, pose, 0.19f, 0.50f, 0.435f, 0.205f, 0.57f, 0.452f,
                inIntro ? 255 : 8, inIntro ? 225 : 8, inIntro ? 90 : 12, 255, inIntro ? fb : light, overlay);
        float ledPulse = 0.65f + 0.35f * Mth.sin(time * (active ? 18f : 3.5f));
        int lr = active ? 255 : (myShards >= 60 ? (int) (98 * ledPulse) : 255);
        int lg = active ? (int) (220 * ledPulse) : (myShards >= 60 ? (int) (235 * ledPulse) : (int) (95 * ledPulse));
        int lb = active ? 90 : (myShards >= 60 ? (int) (225 * ledPulse) : 95);
        CardRenderUtil.renderBox(solid, pose, -0.24f, 0.53f, 0.418f, -0.15f, 0.58f, 0.438f, lr, lg, lb, 255, fb, overlay);

        // ── Dispense Chute Cavity & Hinged Swinging Flap ──
        CardRenderUtil.renderBox(solid, pose, -0.20f, 0.19f, 0.39f, 0.20f, 0.39f, 0.425f, 6, 7, 12, 255, light, overlay);
        CardRenderUtil.renderBox(brass, pose, -0.23f, 0.17f, 0.38f, 0.23f, 0.21f, 0.51f, 245, 200, 108, 255, light, overlay);
        CardRenderUtil.renderBox(brass, pose, -0.23f, 0.17f, 0.485f, 0.23f, 0.26f, 0.51f, 245, 200, 108, 255, light, overlay);

        float flapAngle = 0f;
        if (spinning && t >= 1.35f && t <= 2.35f) {
            flapAngle = -70f * Mth.sin(((t - 1.35f) / 1.0f) * (float) Math.PI);
        }
        pose.pushPose();
        pose.translate(0.0f, 0.38f, 0.422f);
        pose.mulPose(Axis.XP.rotationDegrees(flapAngle));
        CardRenderUtil.renderBox(buffers.getBuffer(RenderType.entityTranslucent(CardRenderUtil.GLASS)),
                pose, -0.18f, -0.17f, -0.01f, 0.18f, 0.0f, 0.01f, 180, 232, 255, 130, fb, OverlayTexture.NO_OVERLAY);
        CardRenderUtil.renderBox(brass, pose, -0.18f, -0.02f, -0.012f, 0.18f, 0.0f, 0.012f, 255, 215, 120, 255, light, overlay);
        pose.popPose();

        // ── 3D Rotating Brass Turn-Crank Handle ──
        float crankDeg;
        if (spinning && t < 1.45f) {
            float p = t / 1.45f;
            crankDeg = com.fatgoats.tcg.block.PlaceableSupport.ease(p) * 1080f;
        } else {
            crankDeg = 12f * Mth.sin(time * 1.4f);
        }
        pose.pushPose();
        pose.translate(-0.02f, 0.49f, 0.425f);
        CardRenderUtil.renderBox(brass, pose, -0.085f, -0.085f, -0.01f, 0.085f, 0.085f, 0.025f, 245, 204, 118, 255, light, overlay);
        pose.mulPose(Axis.ZP.rotationDegrees(crankDeg));
        CardRenderUtil.renderBox(brass, pose, -0.032f, -0.032f, 0.02f, 0.032f, 0.032f, 0.07f, 255, 224, 140, 255, light, overlay);
        CardRenderUtil.renderBox(solid, pose, -0.115f, -0.022f, 0.065f, 0.115f, 0.022f, 0.105f, 248, 212, 112, 255, fb, overlay);
        CardRenderUtil.renderBox(solid, pose, -0.125f, -0.032f, 0.058f, -0.095f, 0.032f, 0.112f, 215, 58, 76, 255, light, overlay);
        CardRenderUtil.renderBox(solid, pose, 0.095f, -0.032f, 0.058f, 0.125f, 0.032f, 0.112f, 215, 58, 76, 255, light, overlay);
        pose.popPose();

        // ── Crystal Capsule Globe Interior Lighting Core ──
        if (spinning && t < 1.55f) {
            float glow = Mth.sin((t / 1.55f) * (float) Math.PI);
            int pCol = be.getPrizeColor();
            CardRenderUtil.renderBox(buffers.getBuffer(RenderType.entityTranslucent(CardRenderUtil.WHITE)),
                    pose, -0.30f, 0.86f, -0.30f, 0.30f, 1.56f, 0.30f,
                    (pCol >> 16) & 255, (pCol >> 8) & 255, pCol & 255, (int) (110 * glow), fb, OverlayTexture.NO_OVERLAY);
        }

        // ── 14 Vibrant Bouncing & Tornado-Swirling 3D Capsules ──
        for (int i = 0; i < CAPSULE_PALETTE.length; i++) {
            float seed = i * 1.97f;
            float baseAngle = i * (float) (Math.PI * 2.0 / CAPSULE_PALETTE.length);
            float cx, cy, cz, rx, ry;
            if (spinning && t < 1.55f) {
                float vortex = 6.5f + 8.0f * (t / 1.55f);
                float ang = baseAngle + t * vortex;
                float rad = 0.14f + 0.11f * Mth.sin(seed + t * 9f);
                cx = Mth.cos(ang) * rad;
                cz = Mth.sin(ang) * rad;
                cy = 0.96f + ((i * 0.11f + t * 1.7f) % 0.54f);
                rx = t * 480f + i * 35f;
                ry = t * 620f + i * 47f;
            } else {
                float layer = (i / 5) * 0.16f;
                float rad = (i >= 10) ? 0.10f : 0.21f;
                cx = Mth.cos(baseAngle + i * 0.25f) * rad;
                cz = Mth.sin(baseAngle + i * 0.25f) * rad;
                cy = 0.92f + layer + 0.022f * Mth.sin(time * 2.2f + seed);
                rx = 18f * Mth.sin(time * 1.4f + seed);
                ry = (time * 32f + i * 50f) % 360f;
            }
            pose.pushPose();
            pose.translate(cx, cy, cz);
            pose.mulPose(Axis.YP.rotationDegrees(ry));
            pose.mulPose(Axis.XP.rotationDegrees(rx));
            drawCapsuleSplit(solid, pose, 0.072f, CAPSULE_PALETTE[i], 0f, fb, overlay);
            pose.popPose();
        }

        // ── Translucent Crystal Globe Housing + Corner Brass Ribs ──
        VertexConsumer glass = buffers.getBuffer(RenderType.entityTranslucent(CardRenderUtil.GLASS));
        CardRenderUtil.renderBox(glass, pose, -0.36f, 0.83f, -0.36f, 0.36f, 1.60f, 0.36f,
                215, 240, 255, 76, fb, OverlayTexture.NO_OVERLAY);
        for (float sx : new float[]{-0.365f, 0.335f}) {
            for (float sz : new float[]{-0.365f, 0.335f}) {
                CardRenderUtil.renderBox(brass, pose, sx, 0.82f, sz, sx + 0.03f, 1.61f, sz + 0.03f,
                        255, 224, 145, 255, light, overlay);
            }
        }

        // ── Domed Crown Roof & Golden Finial Spire ──
        CardRenderUtil.renderBox(brass, pose, -0.40f, 1.60f, -0.40f, 0.40f, 1.66f, 0.40f, 255, 225, 148, 255, light, overlay);
        CardRenderUtil.renderBox(solid, pose, -0.34f, 1.66f, -0.34f, 0.34f, 1.75f, 0.34f, 162, 26, 46, 255, light, overlay);
        CardRenderUtil.renderBox(solid, pose, -0.22f, 1.75f, -0.22f, 0.22f, 1.82f, 0.22f, 184, 34, 56, 255, light, overlay);
        pose.pushPose();
        pose.translate(0.0f, 1.89f + 0.015f * Mth.sin(time * 3f), 0.0f);
        pose.mulPose(Axis.YP.rotationDegrees(time * (active ? 280f : 55f)));
        pose.mulPose(Axis.XP.rotationDegrees(45f));
        pose.mulPose(Axis.ZP.rotationDegrees(45f));
        CardRenderUtil.renderBox(solid, pose, -0.055f, -0.055f, -0.055f, 0.055f, 0.055f, 0.055f,
                255, 218, 92, 255, fb, overlay);
        pose.popPose();

        // ── Illuminated Marquee Sign + 10 Chasing Arcade Bulbs ──
        CardRenderUtil.renderBox(solid, pose, -0.39f, 1.56f, 0.38f, 0.39f, 1.76f, 0.435f, 14, 16, 28, 255, fb, overlay);
        CardRenderUtil.renderBox(brass, pose, -0.41f, 1.74f, 0.375f, 0.41f, 1.775f, 0.445f, 255, 224, 138, 255, fb, overlay);
        CardRenderUtil.renderBox(brass, pose, -0.41f, 1.545f, 0.375f, 0.41f, 1.58f, 0.445f, 255, 224, 138, 255, fb, overlay);

        for (int i = 0; i < 10; i++) {
            float bx = -0.34f + i * 0.075f;
            float phase = (active ? time * 14f : time * 3.5f) - i * 0.7f;
            boolean lit = Mth.sin(phase) > 0.1f;
            int col = (i % 2 == 0) ? (lit ? 0xFFD966 : 0x5E4A1D) : (lit ? 0xF08CE8 : 0x542352);
            if (active && lit) col = (i % 3 == 0) ? 0x62D6F5 : col;
            CardRenderUtil.renderBox(solid, pose, bx - 0.018f, 1.75f, 0.435f, bx + 0.018f, 1.785f, 0.46f,
                    (col >> 16) & 255, (col >> 8) & 255, col & 255, 255, fb, overlay);
        }

        drawPlaqueText(pose, buffers, "GACHA", 0.0f, 1.66f, 0.445f, 0.0115f,
                active ? 0xFFFFEA8A : 0xFFF5D07A, 0xFF14111F);
        drawPlaqueText(pose, buffers, "60 SHARDS", 0.0f, 0.115f, 0.47f, 0.0052f,
                0xFF63F3E1, 0xFF0A1220);

        // ── Live Diegetic Hover Frame & Prompt (No Menu Needed!) ──
        if (aimed && !active) {
            boolean afford = myShards >= 60;
            int hc = afford ? 0xFFFFD966 : 0xFFFF6B6B;
            drawGlowFrame(buffers, pose, -0.31f, 0.40f, 0.31f, 0.65f, 0.455f, hc, time);
            String prompt = afford ? "RMB · INSERT COIN (60◆)" : ("NEED 60◆ · HAVE " + myShards + "◆");
            drawPlaqueText(pose, buffers, prompt, 0.0f, 0.80f, 0.56f, 0.0068f, hc, 0xEE0A0E1C);
        }

        // ── ACTIVE ANIM_GACHA: Prize Capsule Ejection, Crack Open & Reveal! ──
        if (spinning && t >= 1.40f) {
            int prizeCol = be.getPrizeColor();
            int pr = (prizeCol >> 16) & 255;
            int pg = (prizeCol >> 8) & 255;
            int pb = prizeCol & 255;

            if (t < 2.15f) {
                float p = (t - 1.40f) / 0.75f;
                float pz = Mth.lerp(Math.min(1f, p * 1.4f), 0.36f, 0.88f);
                float bounce = Mth.abs(Mth.sin(p * (float) Math.PI * 1.65f)) * 0.42f * (1f - p * 0.35f);
                float py = 0.28f + p * 0.95f + bounce;
                float split = p > 0.72f ? ((p - 0.72f) / 0.28f) * 0.45f : 0f;
                float wobble = p > 0.50f ? Mth.sin(p * 42f) * 18f : p * 360f;

                pose.pushPose();
                pose.translate(0.0f, py, pz);
                pose.mulPose(Axis.YP.rotationDegrees(t * 280f));
                pose.mulPose(Axis.ZP.rotationDegrees(wobble));
                drawCapsuleSplit(solid, pose, 0.145f, prizeCol, split, fb, overlay);
                pose.popPose();

                if (p > 0.70f) {
                    float bp = (p - 0.70f) / 0.30f;
                    drawShockwaveRing(buffers, pose, 0.0f, py, pz, 0.18f + bp * 0.72f, prizeCol, (int) (220 * (1f - bp)));
                }
            } else {
                float rp = (t - 2.15f) / 1.25f;
                float fade = rp > 0.78f ? (1f - (rp - 0.78f) / 0.22f) : 1f;
                float py = 1.32f + 0.08f * Mth.sin(rp * 8f);
                float pz = 0.86f;

                if (rp < 0.55f) {
                    float sp = rp / 0.55f;
                    drawShockwaveRing(buffers, pose, 0.0f, py, pz, 0.22f + sp * 0.90f, prizeCol, (int) (230 * (1f - sp)));
                    drawShockwaveRing(buffers, pose, 0.0f, py, pz, 0.12f + sp * 0.62f, 0xFFFFFF, (int) (200 * (1f - sp)));
                }
                drawBurstShards(solid, pose, 0.0f, py, pz, rp, 18, prizeCol, 0xFFF5D07A, fb, overlay);

                pose.pushPose();
                pose.translate(0.0f, py, pz);
                pose.mulPose(Axis.YP.rotationDegrees(t * 200f));
                float coreScale = Mth.clamp(rp * 4.5f, 0.2f, 1.0f) * (0.85f + 0.15f * Mth.sin(t * 14f)) * fade;
                pose.scale(coreScale, coreScale, coreScale);
                pose.mulPose(Axis.XP.rotationDegrees(45f));
                pose.mulPose(Axis.ZP.rotationDegrees(45f));
                CardRenderUtil.renderBox(solid, pose, -0.11f, -0.11f, -0.11f, 0.11f, 0.11f, 0.11f, pr, pg, pb, 255, fb, overlay);
                CardRenderUtil.renderBox(solid, pose, -0.07f, -0.07f, -0.07f, 0.07f, 0.07f, 0.07f, 255, 255, 235, 255, fb, overlay);
                pose.popPose();

                String lbl = be.getPrizeLabel().isEmpty() ? "PRIZE UNLOCKED!" : be.getPrizeLabel();
                if (fade > 0.15f) {
                    drawPlaqueText(pose, buffers, "✦ " + lbl + " ✦", 0.0f, py + 0.42f, pz, 0.0085f,
                            0xFF000000 | prizeCol, 0xEE0A0E1C);
                }
            }
        }
    }

    // ═══════════════════════════════════════════════════════════════════════════
    //  2. 3D ANIMATED DIEGETIC VENDING MACHINE (~2.04 blocks tall)
    // ═══════════════════════════════════════════════════════════════════════════
    private void renderVendingMachine(StationMachineBlockEntity be, PoseStack pose, MultiBufferSource buffers,
                                      int light, int overlay, float time, int anim, long rawElapsed,
                                      int hoverZone, ItemStack held, int myShards) {
        boolean buyPackActive = (anim == StationMachineBlockEntity.ANIM_BUY_PACK && rawElapsed < (INTRO_MS + 2800L));
        boolean buyGodActive = (anim == StationMachineBlockEntity.ANIM_BUY_GOD && rawElapsed < (INTRO_MS + 2800L));
        boolean sellActive = (anim == StationMachineBlockEntity.ANIM_SELL_CARD && rawElapsed < (INTRO_MS + 2250L));
        boolean anyActive = buyPackActive || buyGodActive || sellActive;
        boolean buyingPack = (buyPackActive && rawElapsed >= INTRO_MS);
        boolean buyingGod = (buyGodActive && rawElapsed >= INTRO_MS);
        boolean buying = buyingPack || buyingGod;
        boolean selling = (sellActive && rawElapsed >= INTRO_MS);
        float t = (buying || selling) ? ((rawElapsed - INTRO_MS) / 1000f) : 0f;
        int fb = CardRenderUtil.FULL_BRIGHT;

        VertexConsumer solid = buffers.getBuffer(RenderType.entitySolid(CardRenderUtil.WHITE));
        VertexConsumer brass = buffers.getBuffer(RenderType.entitySolid(CardRenderUtil.BRASS));
        VertexConsumer obs = buffers.getBuffer(RenderType.entitySolid(CardRenderUtil.OBSIDIAN_GOLD));

        // ── Heavy Stepped Base & Sleek Obsidian Cabinet Shell ──
        CardRenderUtil.renderBox(obs, pose, -0.47f, 0.0f, -0.45f, 0.47f, 0.08f, 0.45f, 255, 255, 255, 255, light, overlay);
        CardRenderUtil.renderBox(brass, pose, -0.45f, 0.08f, -0.43f, 0.45f, 0.11f, 0.43f, 255, 224, 148, 255, light, overlay);
        for (float fx : new float[]{-0.46f, 0.38f}) {
            for (float fz : new float[]{-0.44f, 0.34f}) {
                CardRenderUtil.renderBox(brass, pose, fx, 0.0f, fz, fx + 0.08f, 0.06f, fz + 0.08f, 255, 214, 120, 255, light, overlay);
            }
        }
        CardRenderUtil.renderBox(solid, pose, -0.44f, 0.11f, -0.42f, 0.44f, 1.94f, -0.18f, 18, 22, 36, 255, light, overlay);
        CardRenderUtil.renderBox(solid, pose, -0.44f, 0.11f, -0.18f, -0.38f, 1.94f, 0.36f, 24, 30, 48, 255, light, overlay);
        CardRenderUtil.renderBox(solid, pose, 0.20f, 0.11f, -0.18f, 0.44f, 1.94f, 0.38f, 24, 30, 48, 255, light, overlay);
        CardRenderUtil.renderBox(solid, pose, -0.44f, 0.11f, -0.18f, 0.22f, 0.50f, 0.36f, 20, 24, 40, 255, light, overlay);
        CardRenderUtil.renderBox(brass, pose, -0.47f, 1.92f, -0.45f, 0.47f, 1.99f, 0.43f, 255, 224, 148, 255, light, overlay);
        CardRenderUtil.renderBox(solid, pose, -0.44f, 1.99f, -0.42f, 0.44f, 2.04f, 0.38f, 16, 20, 34, 255, light, overlay);

        CardRenderUtil.renderBox(brass, pose, -0.45f, 0.11f, 0.34f, -0.38f, 1.92f, 0.39f, 245, 206, 122, 255, light, overlay);
        CardRenderUtil.renderBox(brass, pose, 0.17f, 0.11f, 0.34f, 0.22f, 1.92f, 0.39f, 245, 206, 122, 255, light, overlay);
        CardRenderUtil.renderBox(brass, pose, 0.41f, 0.11f, 0.34f, 0.455f, 1.92f, 0.40f, 245, 206, 122, 255, light, overlay);

        for (int i = 0; i < 6; i++) {
            float vy = 0.30f + i * 0.13f;
            CardRenderUtil.renderBox(solid, pose, -0.455f, vy, -0.25f, -0.435f, vy + 0.045f, 0.20f, 10, 12, 20, 255, light, overlay);
            CardRenderUtil.renderBox(solid, pose, 0.435f, vy, -0.25f, 0.455f, vy + 0.045f, 0.20f, 10, 12, 20, 255, light, overlay);
        }

        // ── Interior LED Backlight Chamber ──
        int ledR = buyGodActive ? 255 : (buyPackActive ? 70 : (sellActive ? 98 : 42));
        int ledG = buyGodActive ? 215 : (buyPackActive ? 235 : (sellActive ? 245 : 138));
        int ledB = buyGodActive ? 95 : (buyPackActive ? 195 : (sellActive ? 225 : 178));
        CardRenderUtil.renderBox(solid, pose, -0.37f, 0.52f, -0.175f, 0.17f, 1.66f, -0.16f, 16, 26, 44, 255, fb, overlay);
        CardRenderUtil.renderBox(solid, pose, -0.375f, 0.54f, -0.12f, -0.355f, 1.64f, -0.09f, ledR, ledG, ledB, 255, fb, overlay);
        CardRenderUtil.renderBox(solid, pose, 0.155f, 0.54f, -0.12f, 0.175f, 1.64f, -0.09f, ledR, ledG, ledB, 255, fb, overlay);
        CardRenderUtil.renderBox(solid, pose, -0.36f, 1.62f, 0.0f, 0.16f, 1.65f, 0.16f, ledR, ledG, ledB, 255, fb, overlay);

        float scanY = 0.58f + ((time * 0.45f) % 1.0f) * 1.02f;
        CardRenderUtil.renderBox(buffers.getBuffer(RenderType.entityTranslucent(CardRenderUtil.WHITE)),
                pose, -0.36f, scanY, -0.155f, 0.16f, scanY + 0.035f, -0.145f,
                98, 224, 255, 70, fb, OverlayTexture.NO_OVERLAY);

        // ── 3 Illuminated Display Shelves + Built-in Price Tags! ──
        float[] shelfY = {1.30f, 0.94f, 0.58f};
        for (float sy : shelfY) {
            CardRenderUtil.renderBox(brass, pose, -0.37f, sy - 0.025f, -0.16f, 0.17f, sy, 0.16f, 228, 186, 108, 255, light, overlay);
            CardRenderUtil.renderBox(solid, pose, -0.36f, sy - 0.022f, 0.155f, 0.16f, sy - 0.004f, 0.172f,
                    ledR, ledG, ledB, 255, fb, overlay);
        }

        // Built-in always-readable shelf labels (the machine IS the menu!)
        drawPlaqueText(pose, buffers, "GOD · 400◆", -0.10f, 1.25f, 0.365f, 0.0046f, 0xFFFFD966, 0xEE0B1021);
        drawPlaqueText(pose, buffers, "PACK · 75◆", -0.10f, 0.89f, 0.365f, 0.0046f, 0xFF62D6F5, 0xEE0B1021);
        drawPlaqueText(pose, buffers, "SELL → ◆", 0.32f, 0.675f, 0.445f, 0.0040f, 0xFF63F3E1, 0xEE0B1021);

        // ── Top Shelf: 2 God Packs + 1 Chaos Pack ──
        float coilSpin = (buying && t < 1.3f) ? t * 720f : 0f;
        ResourceLocation[] topTex = {GOD_TEX, CHAOS_TEX, GOD_TEX};
        float[] colX = {-0.26f, -0.10f, 0.06f};
        for (int i = 0; i < 3; i++) {
            float bob = 0.008f * Mth.sin(time * 2.1f + i);
            drawSpiralCoil(brass, pose, colX[i], shelfY[0] + 0.08f, -0.09f, (buyingGod && i == 0) ? coilSpin : 0f, fb, overlay);
            boolean hideSelected = (buyingGod && i == 0 && t >= 0.45f && t < 2.8f);
            if (!hideSelected) {
                drawMiniPack3D(buffers, pose, topTex[i], colX[i], shelfY[0] + 0.125f + bob, 0.04f, 0.13f, 0.21f, 0f, fb, overlay);
            }
        }

        // ── Middle Shelf: 3 Booster Packs ──
        for (int i = 0; i < 3; i++) {
            float bob = 0.008f * Mth.sin(time * 2.3f + i * 1.4f);
            drawSpiralCoil(brass, pose, colX[i], shelfY[1] + 0.08f, -0.09f, (buyingPack && i == 1) ? coilSpin : 0f, fb, overlay);
            boolean hideSelected = (buyingPack && i == 1 && t >= 0.45f && t < 2.8f);
            if (!hideSelected) {
                drawMiniPack3D(buffers, pose, BOOSTER_TEX, colX[i], shelfY[1] + 0.125f + bob, 0.04f, 0.13f, 0.21f, 0f, fb, overlay);
            }
        }

        // ── Bottom Shelf: 3 Live Rotating Real FatGoats Trading Cards! ──
        if (!ModCards.ALL.isEmpty()) {
            int offset = ((int) (time * 0.22f)) % ModCards.ALL.size();
            for (int i = 0; i < 3; i++) {
                CardDefinition card = ModCards.ALL.get((offset + i * 7) % ModCards.ALL.size());
                pose.pushPose();
                pose.translate(colX[i], shelfY[2] + 0.13f + 0.01f * Mth.sin(time * 2.5f + i), 0.03f);
                pose.mulPose(Axis.YP.rotationDegrees(18f * Mth.sin(time * 1.6f + i * 1.1f)));
                pose.scale(0.18f, 0.18f, 0.18f);
                CardRenderUtil.renderCard3D(pose, buffers, card, false, (i == 1), (i == 2 ? 10 : 0), fb, overlay, time);
                pose.popPose();
            }
        }

        // ── Animated Robotic Gantry Dispenser Arm ──
        float armY = 1.54f;
        float armX = -0.26f;
        if (buying) {
            float targetX = buyingGod ? colX[0] : colX[1];
            float targetY = buyingGod ? (shelfY[0] + 0.12f) : (shelfY[1] + 0.12f);
            if (t < 0.55f) {
                float p = com.fatgoats.tcg.block.PlaceableSupport.ease(t / 0.55f);
                armX = Mth.lerp(p, -0.26f, targetX);
                armY = Mth.lerp(p, 1.54f, targetY);
            } else if (t < 1.25f) {
                float p = com.fatgoats.tcg.block.PlaceableSupport.ease((t - 0.55f) / 0.70f);
                armX = targetX;
                armY = Mth.lerp(p, targetY, 0.34f);
            } else {
                float p = com.fatgoats.tcg.block.PlaceableSupport.ease(Math.min(1f, (t - 1.25f) / 0.70f));
                armX = Mth.lerp(p, targetX, -0.26f);
                armY = Mth.lerp(p, 0.34f, 1.54f);
            }
        }
        CardRenderUtil.renderBox(solid, pose, -0.36f, armY - 0.015f, 0.18f, 0.16f, armY + 0.015f, 0.21f, 92, 108, 134, 255, fb, overlay);
        CardRenderUtil.renderBox(brass, pose, armX - 0.035f, armY - 0.035f, 0.15f, armX + 0.035f, armY + 0.035f, 0.23f, 255, 224, 140, 255, fb, overlay);

        // ── Crystal Front Showcase Glass ──
        VertexConsumer glass = buffers.getBuffer(RenderType.entityTranslucent(CardRenderUtil.GLASS));
        CardRenderUtil.renderBox(glass, pose, -0.38f, 0.50f, 0.32f, 0.18f, 1.66f, 0.345f,
                210, 238, 255, 62, fb, OverlayTexture.NO_OVERLAY);

        // ── Right Control Console: Live Shard Balance Screen, Keypad & Card Slot ──
        CardRenderUtil.renderBox(solid, pose, 0.22f, 0.52f, 0.36f, 0.42f, 1.64f, 0.41f, 14, 18, 30, 255, light, overlay);
        int scrR = buyGodActive ? 255 : (buyPackActive ? 95 : (sellActive ? 98 : 38));
        int scrG = buyGodActive ? 215 : (buyPackActive ? 250 : (sellActive ? 245 : 196));
        int scrB = buyGodActive ? 82 : (buyPackActive ? 140 : (sellActive ? 255 : 230));
        CardRenderUtil.renderBox(solid, pose, 0.245f, 1.32f, 0.405f, 0.395f, 1.54f, 0.42f, scrR, scrG, scrB, 255, fb, overlay);
        CardRenderUtil.renderBox(solid, pose, 0.26f, 1.345f, 0.418f, 0.38f, 1.515f, 0.425f, 10, 18, 32, 255, fb, overlay);
        // Live shard balance right on the machine screen!
        drawPlaqueText(pose, buffers, myShards + "◆", 0.32f, 1.43f, 0.432f, 0.0040f,
                0xFF000000 | ((scrR << 16) | (scrG << 8) | scrB), 0);

        // Coin Slot on console (target of flying coins for buy animations!)
        CardRenderUtil.renderBox(brass, pose, 0.28f, 1.12f, 0.408f, 0.36f, 1.22f, 0.432f, 245, 206, 122, 255, light, overlay);
        CardRenderUtil.renderBox(solid, pose, 0.312f, 1.145f, 0.428f, 0.328f, 1.195f, 0.440f,
                (buyPackActive || buyGodActive) ? 255 : 8, (buyPackActive || buyGodActive) ? 225 : 8, 12, 255,
                (buyPackActive || buyGodActive) ? fb : light, overlay);

        // Compact 3x3 Keypad buttons below coin slot
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 3; col++) {
                float bx = 0.255f + col * 0.045f;
                float by = 0.90f + row * 0.055f;
                boolean flash = (anyActive && (int) (time * 14f + row + col) % 3 == 0);
                int br = flash ? scrR : 185;
                int bg = flash ? scrG : 205;
                int bb = flash ? scrB : 235;
                CardRenderUtil.renderBox(solid, pose, bx, by, 0.405f, bx + 0.032f, by + 0.036f, 0.426f, br, bg, bb, 255, fb, overlay);
            }
        }

        // Illuminated Card Sell Scanner Slot
        float slotGlow = (sellActive || hoverZone == SpecialTcgBlocks.ZONE_SELL) ? 1.0f : (0.45f + 0.35f * Mth.sin(time * 3f));
        CardRenderUtil.renderBox(brass, pose, 0.245f, 0.72f, 0.405f, 0.395f, 0.85f, 0.43f, 245, 206, 122, 255, light, overlay);
        CardRenderUtil.renderBox(solid, pose, 0.26f, 0.775f, 0.422f, 0.38f, 0.795f, 0.438f,
                (int) (80 * slotGlow), (int) (242 * slotGlow), (int) (255 * slotGlow), 255, fb, overlay);

        // ── Lower Pickup Bay & Hinged Swinging Brass Flap ──
        CardRenderUtil.renderBox(solid, pose, -0.35f, 0.16f, 0.34f, 0.15f, 0.44f, 0.38f, 6, 8, 14, 255, light, overlay);
        CardRenderUtil.renderBox(brass, pose, -0.38f, 0.14f, 0.33f, 0.18f, 0.18f, 0.44f, 245, 206, 122, 255, light, overlay);
        float bayFlap = 0f;
        if (buying && t >= 1.15f && t <= 2.30f) {
            bayFlap = -78f * Mth.sin(((t - 1.15f) / 1.15f) * (float) Math.PI);
        }
        pose.pushPose();
        pose.translate(-0.10f, 0.43f, 0.375f);
        pose.mulPose(Axis.XP.rotationDegrees(bayFlap));
        CardRenderUtil.renderBox(buffers.getBuffer(RenderType.entityTranslucent(CardRenderUtil.GLASS)),
                pose, -0.24f, -0.25f, -0.01f, 0.24f, 0.0f, 0.01f, 175, 228, 255, 130, fb, OverlayTexture.NO_OVERLAY);
        CardRenderUtil.renderBox(brass, pose, -0.24f, -0.025f, -0.012f, 0.24f, 0.0f, 0.012f, 255, 220, 140, 255, light, overlay);
        pose.popPose();

        // ── Top Illuminated Header Marquee ("FATGOATS TCG") ──
        CardRenderUtil.renderBox(solid, pose, -0.43f, 1.67f, 0.36f, 0.43f, 1.91f, 0.415f, 12, 16, 28, 255, fb, overlay);
        CardRenderUtil.renderBox(solid, pose, -0.42f, 1.885f, 0.41f, 0.42f, 1.91f, 0.425f, ledR, ledG, ledB, 255, fb, overlay);
        CardRenderUtil.renderBox(solid, pose, -0.42f, 1.67f, 0.41f, 0.42f, 1.695f, 0.425f, ledR, ledG, ledB, 255, fb, overlay);
        for (int i = 0; i < 8; i++) {
            float bx = -0.35f + i * 0.10f;
            boolean lit = Mth.sin((anyActive ? time * 12f : time * 3.2f) - i * 0.65f) > 0.05f;
            int bulb = lit ? (buyGodActive ? 0xFFD966 : 0x63F3E1) : 0x3A4158;
            CardRenderUtil.renderBox(solid, pose, bx - 0.016f, 1.905f, 0.418f, bx + 0.016f, 1.938f, 0.448f,
                    (bulb >> 16) & 255, (bulb >> 8) & 255, bulb & 255, 255, fb, overlay);
        }
        pose.pushPose();
        pose.translate(-0.38f, 2.08f + 0.012f * Mth.sin(time * 2.4f), 0.0f);
        pose.mulPose(Axis.ZP.rotationDegrees(-18f));
        CardRenderUtil.renderBox(brass, pose, -0.03f, 0.0f, -0.03f, 0.03f, 0.16f, 0.03f, 255, 220, 130, 255, fb, overlay);
        pose.popPose();
        pose.pushPose();
        pose.translate(0.38f, 2.08f + 0.012f * Mth.sin(time * 2.4f + 1.2f), 0.0f);
        pose.mulPose(Axis.ZP.rotationDegrees(18f));
        CardRenderUtil.renderBox(brass, pose, -0.03f, 0.0f, -0.03f, 0.03f, 0.16f, 0.03f, 255, 220, 130, 255, fb, overlay);
        pose.popPose();
        drawPlaqueText(pose, buffers, "FATGOATS TCG", 0.0f, 1.79f, 0.428f, 0.0086f,
                buyGodActive ? 0xFFFFE57F : 0xFF63F3E1, 0xFF0A1020);

        // ── Live Diegetic Hover Zone Reticle & Prompt (No Menu Needed!) ──
        if (hoverZone != SpecialTcgBlocks.ZONE_NONE && !anyActive) {
            switch (hoverZone) {
                case SpecialTcgBlocks.ZONE_GOD -> {
                    boolean afford = myShards >= 400;
                    int hc = afford ? 0xFFFFD966 : 0xFFFF6B6B;
                    drawGlowFrame(buffers, pose, -0.37f, 1.29f, 0.17f, 1.61f, 0.365f, hc, time);
                    String p = afford ? "RMB · BUY GOD PACK (400◆)" : ("NEED 400◆ · HAVE " + myShards + "◆");
                    drawPlaqueText(pose, buffers, p, -0.05f, 2.18f, 0.48f, 0.0068f, hc, 0xEE0A0E1C);
                }
                case SpecialTcgBlocks.ZONE_PACK -> {
                    boolean afford = myShards >= 75;
                    int hc = afford ? 0xFF62D6F5 : 0xFFFF6B6B;
                    drawGlowFrame(buffers, pose, -0.37f, 0.93f, 0.17f, 1.25f, 0.365f, hc, time);
                    String p = afford ? "RMB · BUY BOOSTER (75◆)" : ("NEED 75◆ · HAVE " + myShards + "◆");
                    drawPlaqueText(pose, buffers, p, -0.05f, 2.18f, 0.48f, 0.0068f, hc, 0xEE0A0E1C);
                }
                case SpecialTcgBlocks.ZONE_SELL -> {
                    drawGlowFrame(buffers, pose, 0.23f, 0.70f, 0.41f, 0.87f, 0.445f, 0xFF63F3E1, time);
                    String p;
                    if (CardHelper.isCard(held)) {
                        CardDefinition d = CardHelper.getDef(held);
                        int val = d != null ? d.rarity().salvageShards * (CardHelper.isFoil(held) ? 2 : 1) : 0;
                        p = "RMB · SELL FOR +" + val + "◆";
                    } else {
                        p = "HOLD A CARD TO SELL";
                    }
                    drawPlaqueText(pose, buffers, p, 0.0f, 2.18f, 0.48f, 0.0068f, 0xFF63F3E1, 0xEE0A0E1C);
                }
            }
        }

        // ── ACTIVE BUY_PACK / BUY_GOD: Drop + Flap Swing + Floating Pack Reveal! ──
        if (buying) {
            ResourceLocation packTex = buyingGod ? GOD_TEX : BOOSTER_TEX;
            int burstCol = buyingGod ? 0xFFD966 : 0x62D6F5;
            if (t >= 0.45f && t < 1.25f) {
                float p = com.fatgoats.tcg.block.PlaceableSupport.ease((t - 0.45f) / 0.80f);
                float startX = buyingGod ? colX[0] : colX[1];
                float startY = buyingGod ? (shelfY[0] + 0.12f) : (shelfY[1] + 0.12f);
                float slideZ = Mth.lerp(p, 0.04f, 0.18f);
                drawMiniPack3D(buffers, pose, packTex, Mth.lerp(p, startX, -0.10f), Mth.lerp(p, startY, 0.30f),
                        slideZ, 0.18f, 0.28f, p * 28f, fb, overlay);
            } else if (t >= 1.25f) {
                float rp = (t - 1.25f) / 1.55f;
                float fade = rp > 0.78f ? (1f - (rp - 0.78f) / 0.22f) : 1f;
                float pop = Mth.clamp(rp * 3.5f, 0.1f, 1.0f);
                float px = -0.06f;
                float py = 0.30f + pop * 0.96f + 0.05f * Mth.sin(rp * 8f);
                float pz = 0.36f + pop * 0.46f;

                if (rp < 0.55f) {
                    float sp = rp / 0.55f;
                    drawShockwaveRing(buffers, pose, px, py, pz, 0.16f + sp * 0.78f, burstCol, (int) (220 * (1f - sp)));
                }
                drawBurstShards(solid, pose, px, py, pz, rp, 14, burstCol, 0xFFFFFFFF, fb, overlay);

                float pScale = (0.75f + 0.45f * pop) * fade;
                pose.pushPose();
                pose.translate(px, py, pz);
                pose.mulPose(Axis.YP.rotationDegrees(Mth.sin(t * 5f) * 28f + rp * 360f));
                pose.scale(pScale, pScale, pScale);
                drawMiniPack3D(buffers, pose, packTex, 0f, 0f, 0f, 0.24f, 0.36f, 0f, fb, overlay);
                pose.popPose();

                String lbl = be.getPrizeLabel().isEmpty() ? (buyingGod ? "GOD PACK!" : "BOOSTER PACK!") : be.getPrizeLabel();
                if (fade > 0.15f) {
                    drawPlaqueText(pose, buffers, "✦ +1 " + lbl + " ✦", px, py + 0.42f, pz, 0.0076f,
                            0xFF000000 | burstCol, 0xEE080D1A);
                }
            }
        }

        // Fusion renderer is dispatched separately.

        // ── ACTIVE SELL_CARD: Scanner Flash + 16 Shard Burst! (Card flew from hand during intro!) ──
        if (selling) {
            if (t < 0.75f) {
                float p = t / 0.75f;
                VertexConsumer beam = buffers.getBuffer(RenderType.entityTranslucent(CardRenderUtil.WHITE));
                CardRenderUtil.renderBox(beam, pose, 0.24f, 0.73f, 0.43f, 0.40f, 0.84f, 0.72f,
                        98, 242, 255, (int) (135 * (1f - p)), fb, OverlayTexture.NO_OVERLAY);
                drawShockwaveRing(buffers, pose, 0.32f, 0.785f, 0.48f, 0.06f + p * 0.32f, 0x63F3E1, (int) (235 * (1f - p)));
            } else {
                float rp = (t - 0.75f) / 1.50f;
                float fade = rp > 0.78f ? (1f - (rp - 0.78f) / 0.22f) : 1f;
                drawShockwaveRing(buffers, pose, 0.32f, 0.85f, 0.56f, 0.12f + rp * 0.72f, 0x62D6F5, (int) (230 * (1f - rp)));
                drawBurstShards(solid, pose, 0.32f, 0.88f, 0.56f, rp, 16, 0x63F3E1, 0xFFD966, fb, overlay);

                String lbl = be.getPrizeLabel().isEmpty() ? "+SHARDS!" : be.getPrizeLabel();
                if (fade > 0.15f) {
                    drawPlaqueText(pose, buffers, "◆ " + lbl + " ◆", 0.15f, 1.30f + rp * 0.22f, 0.72f, 0.0085f,
                            0xFF63F3E1, 0xEE071220);
                }
            }
        }
    }

    private void renderFusionAnvil(StationMachineBlockEntity be, PoseStack pose, MultiBufferSource buffers,
                                   int light, int overlay, float time, int anim, long rawElapsed, boolean aimed) {
        boolean forging = anim == StationMachineBlockEntity.ANIM_FUSION && rawElapsed < 2800L;
        float t = forging ? rawElapsed / 1000f : 0f;
        int fb = CardRenderUtil.FULL_BRIGHT;
        VertexConsumer solid = buffers.getBuffer(RenderType.entitySolid(CardRenderUtil.WHITE));
        VertexConsumer brass = buffers.getBuffer(RenderType.entitySolid(CardRenderUtil.BRASS));
        VertexConsumer obs = buffers.getBuffer(RenderType.entitySolid(CardRenderUtil.OBSIDIAN_GOLD));

        CardRenderUtil.renderBox(obs, pose, -0.42f, 0.0f, -0.38f, 0.42f, 0.16f, 0.38f, 255, 255, 255, 255, light, overlay);
        CardRenderUtil.renderBox(brass, pose, -0.36f, 0.16f, -0.32f, 0.36f, 0.24f, 0.32f, 255, 214, 120, 255, light, overlay);
        CardRenderUtil.renderBox(solid, pose, -0.28f, 0.24f, -0.24f, 0.28f, 0.58f, 0.24f, 42, 28, 62, 255, light, overlay);
        CardRenderUtil.renderBox(obs, pose, -0.38f, 0.58f, -0.30f, 0.38f, 0.78f, 0.30f, 255, 255, 255, 255, light, overlay);
        CardRenderUtil.renderBox(brass, pose, -0.40f, 0.76f, -0.18f, 0.40f, 0.84f, 0.18f, 255, 220, 130, 255, light, overlay);
        CardRenderUtil.renderBox(solid, pose, -0.22f, 0.78f, -0.16f, 0.22f, 0.82f, 0.16f, 18, 16, 28, 255, fb, overlay);

        float hammerY = 1.18f + 0.03f * Mth.sin(time * 2.2f);
        float hammerRot = 0f;
        if (forging) {
            if (t < 0.7f) hammerY = 1.18f + com.fatgoats.tcg.block.PlaceableSupport.ease(t / 0.7f) * 0.28f;
            else if (t < 1.15f) {
                float p = com.fatgoats.tcg.block.PlaceableSupport.ease((t - 0.7f) / 0.45f);
                hammerY = 1.46f - p * 0.52f;
                hammerRot = p * 18f;
            } else {
                hammerY = 0.94f + 0.04f * Mth.sin(t * 18f) * Math.max(0f, 1f - (t - 1.15f));
            }
        }
        pose.pushPose();
        pose.translate(0.0f, hammerY, 0.0f);
        pose.mulPose(Axis.ZP.rotationDegrees(hammerRot));
        CardRenderUtil.renderBox(brass, pose, -0.04f, -0.28f, -0.04f, 0.04f, 0.10f, 0.04f, 210, 170, 90, 255, light, overlay);
        CardRenderUtil.renderBox(solid, pose, -0.16f, 0.08f, -0.08f, 0.16f, 0.20f, 0.08f, 210, 214, 226, 255, fb, overlay);
        pose.popPose();

        if (forging) {
            int col = be.getPrizeColor();
            float glow = t < 1.15f ? t / 1.15f : Math.max(0f, 1f - (t - 1.15f) / 1.4f);
            CardRenderUtil.renderBox(buffers.getBuffer(RenderType.entityTranslucent(CardRenderUtil.WHITE)),
                    pose, -0.20f, 0.82f, -0.14f, 0.20f, 0.90f, 0.14f,
                    (col >> 16) & 255, (col >> 8) & 255, col & 255, (int) (160 * glow), fb, OverlayTexture.NO_OVERLAY);
            if (t > 1.05f) {
                float rp = (t - 1.05f) / 1.5f;
                drawShockwaveRing(buffers, pose, 0f, 0.92f, 0.22f, 0.12f + rp * 0.7f, col, (int) (220 * (1f - rp)));
                drawBurstShards(solid, pose, 0f, 1.05f, 0.18f, rp, 16, col, 0xFFD966, fb, overlay);
                if (!be.getPrizeCardId().isEmpty()) {
                    CardDefinition def = ModCards.get(be.getPrizeCardId());
                    if (def != null) {
                        pose.pushPose();
                        pose.translate(0f, 1.18f + 0.08f * Mth.sin(t * 6f), 0.28f);
                        pose.mulPose(Axis.YP.rotationDegrees(t * 80f));
                        pose.scale(0.42f, 0.42f, 0.42f);
                        CardRenderUtil.renderCard3D(pose, buffers, def, false, be.isPrizeFoil(), 0, fb, overlay, time);
                        pose.popPose();
                    }
                }
            }
        } else if (aimed) {
            drawGlowFrame(buffers, pose, -0.30f, 0.76f, 0.30f, 0.90f, 0.32f, 0xFFFFD966, time);
            drawPlaqueText(pose, buffers, "RMB · FUSE CARDS", 0f, 1.08f, 0.42f, 0.0064f, 0xFFFFD966, 0xEE0A0E1C);
        }
        drawPlaqueText(pose, buffers, "FUSION ANVIL", 0f, 0.40f, 0.28f, 0.0054f, 0xFFF5D07A, 0xEE0B1021);
    }

    // ═══════════════════════════════════════════════════════════════════════════
    //  Shared 3D Geometry, Glow Frames & Zero-Z-Fight Text Helpers
    // ═══════════════════════════════════════════════════════════════════════════
    private void drawGlowFrame(MultiBufferSource buffers, PoseStack pose,
                               float x1, float y1, float x2, float y2, float z, int rgb, float time) {
        float pulse = 0.72f + 0.28f * Mth.sin(time * 9f);
        int r = (rgb >> 16) & 255;
        int g = (rgb >> 8) & 255;
        int b = rgb & 255;
        int a = (int) (245 * pulse);
        float w = 0.018f;
        VertexConsumer vc = buffers.getBuffer(RenderType.entityTranslucent(CardRenderUtil.WHITE));
        CardRenderUtil.renderBox(vc, pose, x1, y2 - w, z, x2, y2, z + 0.014f, r, g, b, a, CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        CardRenderUtil.renderBox(vc, pose, x1, y1, z, x2, y1 + w, z + 0.014f, r, g, b, a, CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        CardRenderUtil.renderBox(vc, pose, x1, y1, z, x1 + w, y2, z + 0.014f, r, g, b, a, CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        CardRenderUtil.renderBox(vc, pose, x2 - w, y1, z, x2, y2, z + 0.014f, r, g, b, a, CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
    }

    private void drawCapsuleSplit(VertexConsumer vc, PoseStack pose, float r, int topRgb, float split, int light, int overlay) {
        CardRenderUtil.renderBox(vc, pose, -r, split, -r, r, r + split, r,
                (topRgb >> 16) & 255, (topRgb >> 8) & 255, topRgb & 255, 255, light, overlay);
        CardRenderUtil.renderBox(vc, pose, -r, -r - split, -r, r, -split, r, 242, 244, 248, 255, light, overlay);
        CardRenderUtil.renderBox(vc, pose, -r - 0.008f, split - 0.012f, -r - 0.008f, r + 0.008f, split + 0.012f, r + 0.008f,
                255, 224, 140, 255, light, overlay);
    }

    private void drawMiniPack3D(MultiBufferSource buffers, PoseStack pose, ResourceLocation tex,
                                float cx, float cy, float cz, float w, float h, float rotY, int light, int overlay) {
        float hw = w * 0.5f, hh = h * 0.5f, hd = 0.016f;
        pose.pushPose();
        pose.translate(cx, cy, cz);
        if (rotY != 0f) pose.mulPose(Axis.YP.rotationDegrees(rotY));

        VertexConsumer face = buffers.getBuffer(RenderType.entityCutoutNoCull(tex));
        CardRenderUtil.quad(face, pose, -hw, -hh, hd, hw, -hh, hd, hw, hh, hd, -hw, hh, hd,
                0, 1, 1, 0, 0, 0, 1, 255, 255, 255, 255, light, overlay);
        CardRenderUtil.quad(face, pose, hw, -hh, -hd, -hw, -hh, -hd, -hw, hh, -hd, hw, hh, -hd,
                0, 1, 1, 0, 0, 0, -1, 255, 255, 255, 255, light, overlay);
        VertexConsumer solid = buffers.getBuffer(RenderType.entitySolid(CardRenderUtil.WHITE));
        CardRenderUtil.renderBox(solid, pose, -hw, -hh, -(hd - 0.003f), hw, hh, (hd - 0.003f), 212, 184, 108, 255, light, overlay);
        pose.popPose();
    }

    private void drawSpiralCoil(VertexConsumer vc, PoseStack pose, float cx, float cy, float cz,
                                float spinDeg, int light, int overlay) {
        pose.pushPose();
        pose.translate(cx, cy, cz);
        pose.mulPose(Axis.ZP.rotationDegrees(spinDeg));
        for (int i = 0; i < 3; i++) {
            float z = i * 0.032f;
            CardRenderUtil.renderBox(vc, pose, -0.032f, -0.032f, z, 0.032f, -0.020f, z + 0.012f, 225, 200, 130, 255, light, overlay);
            CardRenderUtil.renderBox(vc, pose, 0.020f, -0.032f, z + 0.010f, 0.032f, 0.032f, z + 0.022f, 225, 200, 130, 255, light, overlay);
        }
        pose.popPose();
    }

    private void drawShockwaveRing(MultiBufferSource buffers, PoseStack pose,
                                   float cx, float cy, float cz, float radius, int rgb, int alpha) {
        if (alpha <= 4) return;
        VertexConsumer vc = buffers.getBuffer(RenderType.entityTranslucent(CardRenderUtil.WHITE));
        int r = (rgb >> 16) & 255;
        int g = (rgb >> 8) & 255;
        int b = rgb & 255;
        int segs = 16;
        float thick = 0.028f;
        pose.pushPose();
        pose.translate(cx, cy, cz);
        for (int i = 0; i < segs; i++) {
            float a0 = i * (float) (Math.PI * 2.0 / segs);
            float x = Mth.cos(a0) * radius;
            float y = Mth.sin(a0) * radius;
            CardRenderUtil.renderBox(vc, pose, x - thick, y - thick, -thick * 0.6f, x + thick, y + thick, thick * 0.6f,
                    r, g, b, alpha, CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        }
        pose.popPose();
    }

    private void drawBurstShards(VertexConsumer vc, PoseStack pose, float cx, float cy, float cz,
                                 float p, int count, int colA, int colB, int light, int overlay) {
        if (p <= 0f || p >= 1f) return;
        float sz = 0.032f * (1f - p * 0.72f);
        for (int i = 0; i < count; i++) {
            float yaw = (i * (float) (Math.PI * 2.0 / count)) + 0.25f;
            float pitch = ((i % 3) - 1) * 0.55f;
            float dist = (0.12f + p * 0.92f) * (0.85f + 0.30f * (i % 2));
            float sx = cx + Mth.cos(yaw) * Mth.cos(pitch) * dist;
            float sy = cy + Mth.sin(pitch) * dist + p * 0.16f - p * p * 0.28f;
            float szPos = cz + Mth.sin(yaw) * Mth.cos(pitch) * dist;
            int col = (i % 2 == 0) ? colA : colB;
            pose.pushPose();
            pose.translate(sx, sy, szPos);
            pose.mulPose(Axis.YP.rotationDegrees(p * 360f + i * 24f));
            pose.mulPose(Axis.XP.rotationDegrees(p * 260f + i * 19f));
            CardRenderUtil.renderBox(vc, pose, -sz, -sz, -sz, sz, sz, sz,
                    (col >> 16) & 255, (col >> 8) & 255, col & 255, 255, light, overlay);
            pose.popPose();
        }
    }

    /** Zero-Z-fight world-space text over a separate solid backing plaque (`scaleZ = 1.0f`, `backgroundColor = 0`, `dropShadow = false`). */
    private void drawPlaqueText(PoseStack pose, MultiBufferSource buffers, String text,
                                float x, float y, float z, float scale, int textColor, int bgColor) {
        if (text == null || text.isEmpty()) return;
        int tw = font.width(text);
        pose.pushPose();
        pose.translate(x, y, z);
        pose.scale(scale, -scale, 1.0f);

        if (bgColor != 0) {
            int ba = (bgColor >>> 24) & 255;
            int br = (bgColor >> 16) & 255;
            int bg = (bgColor >> 8) & 255;
            int bb = bgColor & 255;
            VertexConsumer solid = buffers.getBuffer(RenderType.entitySolid(CardRenderUtil.WHITE));
            float px1 = -tw * 0.5f - 4f, px2 = tw * 0.5f + 4f;
            float py1 = -6.5f, py2 = 6.5f;
            CardRenderUtil.quad(solid, pose, px1, py2, -0.025f, px2, py2, -0.025f, px2, py1, -0.025f, px1, py1, -0.025f,
                    0, 1, 1, 0, 0, 0, 1, br, bg, bb, Math.max(ba, 220), CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        }

        font.drawInBatch(text, -tw * 0.5f, -4f, textColor, false, pose.last().pose(), buffers,
                Font.DisplayMode.NORMAL, 0, CardRenderUtil.FULL_BRIGHT);
        pose.popPose();
    }
}
