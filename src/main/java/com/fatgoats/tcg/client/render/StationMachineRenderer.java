package com.fatgoats.tcg.client.render;

import com.fatgoats.tcg.block.SpecialTcgBlocks;
import com.fatgoats.tcg.block.StationMachineBlockEntity;
import com.fatgoats.tcg.client.screen.VaultTheme;
import com.fatgoats.tcg.data.CardDefinition;
import com.fatgoats.tcg.data.ModCards;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Full animated 3D BlockEntityRenderer for:
 *  - Gacha Machine (`gacha_machine`): Stepped crimson-gold arcade cabinet, translucent crystal globe,
 *    14 bouncing two-tone capsules, spinning brass turn-crank, chasing marquee lights, launch/crack
 *    prize capsule animation, shockwave rings, prism burst shards & floating zero-Z-fight prize label.
 *  - Vending Stand (`vending_stand`): Tall obsidian-brass smart vending cabinet with glowing LED
 *    chamber, 3 stocked shelves (God/Chaos/Booster 3D packs + live rotating FatGoats cards), moving
 *    3D robotic gantry arm, spinning spiral coils, hinged pickup flap, card-sale intake beam with
 *    actual sold 3D card animation, shard explosion burst & crisp floating labels.
 */
public class StationMachineRenderer implements BlockEntityRenderer<StationMachineBlockEntity> {
    private static final ResourceLocation BOOSTER_TEX = new ResourceLocation("fatgoats", "textures/item/booster_pack.png");
    private static final ResourceLocation GOD_TEX = new ResourceLocation("fatgoats", "textures/item/god_pack.png");
    private static final ResourceLocation CHAOS_TEX = new ResourceLocation("fatgoats", "textures/item/chaos_pack.png");

    private static final int[] CAPSULE_PALETTE = {
            0xFFD966, // Gold
            0x62D6F5, // Cyan
            0xF08CE8, // Magenta
            0x7CE08A, // Emerald
            0xFF6B6B, // Ruby
            0x8A9BFF, // Sapphire
            0xFFA64D, // Amber
            0xC084FC, // Violet
            0x63F3E1, // Aqua
            0xFFE57F, // Starlight
            0xFF7CA3, // Rose
            0x74E6B0, // Mint
            0xF5B942, // Brass Gold
            0x90E0FF  // Ice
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
        BlockState state = be.getBlockState();
        float time = VaultTheme.seconds();
        long elapsed = be.getClientAnimElapsedMs();
        int anim = be.getAnimKind();

        Direction facing = Direction.NORTH;
        if (state.hasProperty(SpecialTcgBlocks.GachaMachineBlock.FACING)) {
            facing = state.getValue(SpecialTcgBlocks.GachaMachineBlock.FACING);
        }

        pose.pushPose();
        // Center on block & orient local +Z outward toward facing direction
        pose.translate(0.5, 0.0, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(-facing.toYRot()));

        if (state.getBlock() instanceof SpecialTcgBlocks.GachaMachineBlock) {
            renderGachaMachine(be, pose, buffers, packedLight, overlay, time, anim, elapsed);
        } else {
            renderVendingMachine(be, pose, buffers, packedLight, overlay, time, anim, elapsed);
        }

        pose.popPose();
    }

    // ═══════════════════════════════════════════════════════════════════════════
    //  1. 3D ANIMATED GACHA MACHINE (~1.92 blocks tall)
    // ═══════════════════════════════════════════════════════════════════════════
    private void renderGachaMachine(StationMachineBlockEntity be, PoseStack pose, MultiBufferSource buffers,
                                    int light, int overlay, float time, int anim, long elapsed) {
        boolean spinning = (anim == StationMachineBlockEntity.ANIM_GACHA && elapsed < 3400L);
        float t = spinning ? (elapsed / 1000f) : 0f;
        int fb = CardRenderUtil.FULL_BRIGHT;

        VertexConsumer solid = buffers.getBuffer(RenderType.entitySolid(CardRenderUtil.WHITE));
        VertexConsumer brass = buffers.getBuffer(RenderType.entitySolid(CardRenderUtil.BRASS));
        VertexConsumer obs = buffers.getBuffer(RenderType.entitySolid(CardRenderUtil.OBSIDIAN_GOLD));

        // ── Stepped Obsidian-Crimson Plinth & Corner Feet ──
        CardRenderUtil.renderBox(obs, pose, -0.46f, 0.0f, -0.46f, 0.46f, 0.09f, 0.46f, 255, 255, 255, 255, light, overlay);
        CardRenderUtil.renderBox(brass, pose, -0.43f, 0.09f, -0.43f, 0.43f, 0.13f, 0.43f, 255, 232, 168, 255, light, overlay);

        // ── Lower Arcade Dispenser Cabinet ──
        CardRenderUtil.renderBox(solid, pose, -0.39f, 0.13f, -0.39f, 0.39f, 0.72f, 0.39f, 148, 24, 42, 255, light, overlay);
        // Dark obsidian recessed side panels
        CardRenderUtil.renderBox(solid, pose, -0.405f, 0.21f, -0.30f, -0.385f, 0.65f, 0.30f, 22, 24, 38, 255, light, overlay);
        CardRenderUtil.renderBox(solid, pose, 0.385f, 0.21f, -0.30f, 0.405f, 0.65f, 0.30f, 22, 24, 38, 255, light, overlay);
        // Back panel vent grille
        for (int i = 0; i < 4; i++) {
            float vy = 0.26f + i * 0.10f;
            CardRenderUtil.renderBox(solid, pose, -0.26f, vy, -0.405f, 0.26f, vy + 0.045f, -0.385f, 18, 20, 32, 255, light, overlay);
        }
        // Brass corner pillars
        for (float sx : new float[]{-0.395f, 0.345f}) {
            for (float sz : new float[]{-0.395f, 0.345f}) {
                CardRenderUtil.renderBox(brass, pose, sx, 0.13f, sz, sx + 0.05f, 0.74f, sz + 0.05f, 255, 220, 140, 255, light, overlay);
            }
        }
        // Upper gilded collar under the crystal globe
        CardRenderUtil.renderBox(brass, pose, -0.42f, 0.72f, -0.42f, 0.42f, 0.79f, 0.42f, 255, 232, 160, 255, light, overlay);
        CardRenderUtil.renderBox(solid, pose, -0.37f, 0.79f, -0.37f, 0.37f, 0.83f, 0.37f, 24, 28, 46, 255, light, overlay);

        // Front brass faceplate
        CardRenderUtil.renderBox(brass, pose, -0.32f, 0.19f, 0.38f, 0.32f, 0.68f, 0.415f, 232, 186, 98, 255, light, overlay);
        CardRenderUtil.renderBox(solid, pose, -0.28f, 0.23f, 0.395f, 0.28f, 0.64f, 0.422f, 16, 19, 32, 255, light, overlay);

        // ── Coin Slot & Pulsing "READY" Indicator ──
        CardRenderUtil.renderBox(brass, pose, 0.15f, 0.47f, 0.415f, 0.24f, 0.60f, 0.445f, 255, 224, 138, 255, light, overlay);
        CardRenderUtil.renderBox(solid, pose, 0.19f, 0.50f, 0.435f, 0.205f, 0.57f, 0.452f, 8, 8, 12, 255, light, overlay);
        float ledPulse = 0.65f + 0.35f * Mth.sin(time * (spinning ? 18f : 3.5f));
        int lr = spinning ? 255 : (int) (98 * ledPulse);
        int lg = spinning ? (int) (220 * ledPulse) : (int) (228 * ledPulse);
        int lb = spinning ? 90 : (int) (255 * ledPulse);
        CardRenderUtil.renderBox(solid, pose, -0.24f, 0.53f, 0.418f, -0.15f, 0.58f, 0.438f, lr, lg, lb, 255, fb, overlay);

        // ── Dispense Chute Cavity & Hinged Swinging Flap ──
        CardRenderUtil.renderBox(solid, pose, -0.20f, 0.19f, 0.39f, 0.20f, 0.39f, 0.425f, 6, 7, 12, 255, light, overlay);
        // Brass lip tray
        CardRenderUtil.renderBox(brass, pose, -0.23f, 0.17f, 0.38f, 0.23f, 0.21f, 0.51f, 245, 200, 108, 255, light, overlay);
        CardRenderUtil.renderBox(brass, pose, -0.23f, 0.17f, 0.485f, 0.23f, 0.26f, 0.51f, 245, 200, 108, 255, light, overlay);

        float flapAngle = 0f;
        if (spinning && t >= 1.35f && t <= 2.35f) {
            float p = (t - 1.35f) / 1.0f;
            flapAngle = -70f * Mth.sin(p * (float) Math.PI);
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
            float eased = 1f - (1f - p) * (1f - p);
            crankDeg = eased * 1080f; // 3 full rapid turns!
        } else {
            crankDeg = 12f * Mth.sin(time * 1.4f);
        }
        pose.pushPose();
        pose.translate(-0.02f, 0.49f, 0.425f);
        // Raised hub bezel
        CardRenderUtil.renderBox(brass, pose, -0.085f, -0.085f, -0.01f, 0.085f, 0.085f, 0.025f, 245, 204, 118, 255, light, overlay);
        pose.mulPose(Axis.ZP.rotationDegrees(crankDeg));
        CardRenderUtil.renderBox(brass, pose, -0.032f, -0.032f, 0.02f, 0.032f, 0.032f, 0.07f, 255, 224, 140, 255, light, overlay);
        // Crossbar handle
        CardRenderUtil.renderBox(solid, pose, -0.115f, -0.022f, 0.065f, 0.115f, 0.022f, 0.105f, 248, 212, 112, 255, fb, overlay);
        CardRenderUtil.renderBox(solid, pose, -0.125f, -0.032f, 0.058f, -0.095f, 0.032f, 0.112f, 215, 58, 76, 255, light, overlay);
        CardRenderUtil.renderBox(solid, pose, 0.095f, -0.032f, 0.058f, 0.125f, 0.032f, 0.112f, 215, 58, 76, 255, light, overlay);
        pose.popPose();

        // ── Crystal Capsule Globe Interior Lighting Core ──
        if (spinning && t < 1.55f) {
            float glow = Mth.sin((t / 1.55f) * (float) Math.PI);
            int ga = (int) (110 * glow);
            int pCol = be.getPrizeColor();
            CardRenderUtil.renderBox(buffers.getBuffer(RenderType.entityTranslucent(CardRenderUtil.WHITE)),
                    pose, -0.30f, 0.86f, -0.30f, 0.30f, 1.56f, 0.30f,
                    (pCol >> 16) & 255, (pCol >> 8) & 255, pCol & 255, ga, fb, OverlayTexture.NO_OVERLAY);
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
            drawCapsule(solid, pose, 0.072f, CAPSULE_PALETTE[i], fb, overlay);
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
        // Spinning golden crown jewel finial
        pose.pushPose();
        pose.translate(0.0f, 1.89f + 0.015f * Mth.sin(time * 3f), 0.0f);
        pose.mulPose(Axis.YP.rotationDegrees(time * (spinning ? 280f : 55f)));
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
            float phase = (spinning ? time * 14f : time * 3.5f) - i * 0.7f;
            boolean lit = Mth.sin(phase) > 0.1f;
            int col = (i % 2 == 0) ? (lit ? 0xFFD966 : 0x5E4A1D) : (lit ? 0xF08CE8 : 0x542352);
            if (spinning && lit) col = (i % 3 == 0) ? 0x62D6F5 : col;
            CardRenderUtil.renderBox(solid, pose, bx - 0.018f, 1.75f, 0.435f, bx + 0.018f, 1.785f, 0.46f,
                    (col >> 16) & 255, (col >> 8) & 255, col & 255, 255, fb, overlay);
        }

        // Crisp zero-Z-fight Marquee Text ("GACHA")
        drawPlaqueText(pose, buffers, "GACHA", 0.0f, 1.66f, 0.445f, 0.0115f,
                spinning ? 0xFFFFEA8A : 0xFFF5D07A, 0xFF14111F, false);

        // Mini cost tag below crank
        drawPlaqueText(pose, buffers, "60 SHARDS", 0.0f, 0.115f, 0.47f, 0.0052f,
                0xFF63F3E1, 0xFF0A1220, true);

        // ── ACTIVE ANIM_GACHA: Prize Capsule Ejection, Crack Open & Reveal! ──
        if (spinning && t >= 1.40f) {
            int prizeCol = be.getPrizeColor();
            int pr = (prizeCol >> 16) & 255;
            int pg = (prizeCol >> 8) & 255;
            int pb = prizeCol & 255;

            if (t < 2.15f) {
                // Launch arc + wobble + crack!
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

                // Opening shockwave ring & burst shards!
                if (p > 0.70f) {
                    float bp = (p - 0.70f) / 0.30f;
                    drawShockwaveRing(buffers, pose, 0.0f, py, pz, 0.18f + bp * 0.72f, prizeCol, (int) (220 * (1f - bp)));
                }
            } else {
                // Reveal phase (2.15s - 3.40s): Floating prize gem + halo + prism shards + label!
                float rp = (t - 2.15f) / 1.25f;
                float fade = rp > 0.78f ? (1f - (rp - 0.78f) / 0.22f) : 1f;
                float py = 1.32f + 0.08f * Mth.sin(rp * 8f);
                float pz = 0.86f;

                // Shockwave rings
                if (rp < 0.55f) {
                    float sp = rp / 0.55f;
                    drawShockwaveRing(buffers, pose, 0.0f, py, pz, 0.22f + sp * 0.90f, prizeCol, (int) (230 * (1f - sp)));
                    drawShockwaveRing(buffers, pose, 0.0f, py, pz, 0.12f + sp * 0.62f, 0xFFFFFF, (int) (200 * (1f - sp)));
                }

                // 18 radiating prism burst shards
                drawBurstShards(solid, pose, 0.0f, py, pz, rp, 18, prizeCol, 0xFFF5D07A, fb, overlay);

                // Orbiting golden halo + core prize star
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

                // Crisp Prize Name Plaque!
                String lbl = be.getPrizeLabel().isEmpty() ? "PRIZE UNLOCKED!" : be.getPrizeLabel();
                if (fade > 0.15f) {
                    drawPlaqueText(pose, buffers, "✦ " + lbl + " ✦", 0.0f, py + 0.42f, pz, 0.0085f,
                            0xFF000000 | prizeCol, 0xEE0A0E1C, true);
                }
            }
        }
    }

    // ═══════════════════════════════════════════════════════════════════════════
    //  2. 3D ANIMATED VENDING MACHINE (~2.02 blocks tall)
    // ═══════════════════════════════════════════════════════════════════════════
    private void renderVendingMachine(StationMachineBlockEntity be, PoseStack pose, MultiBufferSource buffers,
                                      int light, int overlay, float time, int anim, long elapsed) {
        boolean buyingPack = (anim == StationMachineBlockEntity.ANIM_BUY_PACK && elapsed < 2800L);
        boolean buyingGod = (anim == StationMachineBlockEntity.ANIM_BUY_GOD && elapsed < 2800L);
        boolean buying = buyingPack || buyingGod;
        boolean selling = (anim == StationMachineBlockEntity.ANIM_SELL_CARD && elapsed < 2800L);
        float t = (buying || selling) ? (elapsed / 1000f) : 0f;
        int fb = CardRenderUtil.FULL_BRIGHT;

        VertexConsumer solid = buffers.getBuffer(RenderType.entitySolid(CardRenderUtil.WHITE));
        VertexConsumer brass = buffers.getBuffer(RenderType.entitySolid(CardRenderUtil.BRASS));
        VertexConsumer obs = buffers.getBuffer(RenderType.entitySolid(CardRenderUtil.OBSIDIAN_GOLD));

        // ── Heavy Stepped Base & Sleek Obsidian Cabinet Shell ──
        CardRenderUtil.renderBox(obs, pose, -0.47f, 0.0f, -0.45f, 0.47f, 0.08f, 0.45f, 255, 255, 255, 255, light, overlay);
        CardRenderUtil.renderBox(brass, pose, -0.45f, 0.08f, -0.43f, 0.45f, 0.11f, 0.43f, 255, 224, 148, 255, light, overlay);

        // Back wall, left wall, right wall, roof overhang
        CardRenderUtil.renderBox(solid, pose, -0.44f, 0.11f, -0.42f, 0.44f, 1.94f, -0.18f, 18, 22, 36, 255, light, overlay);
        CardRenderUtil.renderBox(solid, pose, -0.44f, 0.11f, -0.18f, -0.38f, 1.94f, 0.36f, 24, 30, 48, 255, light, overlay);
        CardRenderUtil.renderBox(solid, pose, 0.20f, 0.11f, -0.18f, 0.44f, 1.94f, 0.38f, 24, 30, 48, 255, light, overlay);
        // Bottom lower plinth below window
        CardRenderUtil.renderBox(solid, pose, -0.44f, 0.11f, -0.18f, 0.22f, 0.50f, 0.36f, 20, 24, 40, 255, light, overlay);
        // Top crown overhang
        CardRenderUtil.renderBox(brass, pose, -0.47f, 1.92f, -0.45f, 0.47f, 1.99f, 0.43f, 255, 224, 148, 255, light, overlay);
        CardRenderUtil.renderBox(solid, pose, -0.44f, 1.99f, -0.42f, 0.44f, 2.04f, 0.38f, 16, 20, 34, 255, light, overlay);

        // Brass exterior framing rails
        CardRenderUtil.renderBox(brass, pose, -0.45f, 0.11f, 0.34f, -0.38f, 1.92f, 0.39f, 245, 206, 122, 255, light, overlay);
        CardRenderUtil.renderBox(brass, pose, 0.17f, 0.11f, 0.34f, 0.22f, 1.92f, 0.39f, 245, 206, 122, 255, light, overlay);
        CardRenderUtil.renderBox(brass, pose, 0.41f, 0.11f, 0.34f, 0.455f, 1.92f, 0.40f, 245, 206, 122, 255, light, overlay);

        // Side cooling vent louvers
        for (int i = 0; i < 6; i++) {
            float vy = 0.30f + i * 0.13f;
            CardRenderUtil.renderBox(solid, pose, -0.455f, vy, -0.25f, -0.435f, vy + 0.045f, 0.20f, 10, 12, 20, 255, light, overlay);
            CardRenderUtil.renderBox(solid, pose, 0.435f, vy, -0.25f, 0.455f, vy + 0.045f, 0.20f, 10, 12, 20, 255, light, overlay);
        }

        // ── Interior LED Backlight Chamber ──
        int ledR = buyingGod ? 255 : (buyingPack ? 70 : (selling ? 98 : 42));
        int ledG = buyingGod ? 215 : (buyingPack ? 235 : (selling ? 245 : 138));
        int ledB = buyingGod ? 95 : (buyingPack ? 195 : (selling ? 225 : 178));
        CardRenderUtil.renderBox(solid, pose, -0.37f, 0.52f, -0.175f, 0.17f, 1.66f, -0.16f, 16, 26, 44, 255, fb, overlay);
        // Side LED strip accents
        CardRenderUtil.renderBox(solid, pose, -0.375f, 0.54f, -0.12f, -0.355f, 1.64f, -0.09f, ledR, ledG, ledB, 255, fb, overlay);
        CardRenderUtil.renderBox(solid, pose, 0.155f, 0.54f, -0.12f, 0.175f, 1.64f, -0.09f, ledR, ledG, ledB, 255, fb, overlay);
        // Top header LED bar inside chamber
        CardRenderUtil.renderBox(solid, pose, -0.36f, 1.62f, 0.0f, 0.16f, 1.65f, 0.16f, ledR, ledG, ledB, 255, fb, overlay);

        // Sweeping idle LED scan bar
        float scanY = 0.58f + ((time * 0.45f) % 1.0f) * 1.02f;
        CardRenderUtil.renderBox(buffers.getBuffer(RenderType.entityTranslucent(CardRenderUtil.WHITE)),
                pose, -0.36f, scanY, -0.155f, 0.16f, scanY + 0.035f, -0.145f,
                98, 224, 255, 70, fb, OverlayTexture.NO_OVERLAY);

        // ── 3 Illuminated Display Shelves ──
        float[] shelfY = {1.30f, 0.94f, 0.58f};
        for (float sy : shelfY) {
            CardRenderUtil.renderBox(brass, pose, -0.37f, sy - 0.025f, -0.16f, 0.17f, sy, 0.16f, 228, 186, 108, 255, light, overlay);
            CardRenderUtil.renderBox(solid, pose, -0.36f, sy - 0.022f, 0.155f, 0.16f, sy - 0.004f, 0.172f,
                    ledR, ledG, ledB, 255, fb, overlay);
        }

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

        // ── Animated Robotic Gantry Dispenser Arm (buying!) ──
        float armY = 1.54f;
        float armX = -0.26f;
        if (buying) {
            float targetX = buyingGod ? colX[0] : colX[1];
            float targetY = buyingGod ? (shelfY[0] + 0.12f) : (shelfY[1] + 0.12f);
            if (t < 0.55f) {
                float p = t / 0.55f;
                armX = Mth.lerp(p, -0.26f, targetX);
                armY = Mth.lerp(p, 1.54f, targetY);
            } else if (t < 1.25f) {
                float p = (t - 0.55f) / 0.70f;
                armX = targetX;
                armY = Mth.lerp(p * p, targetY, 0.34f); // drops pack straight to pickup bay!
            } else {
                float p = Math.min(1f, (t - 1.25f) / 0.70f);
                armX = Mth.lerp(p, targetX, -0.26f);
                armY = Mth.lerp(p, 0.34f, 1.54f);
            }
        }
        // Horizontal rail + vertical gripper carriage
        CardRenderUtil.renderBox(solid, pose, -0.36f, armY - 0.015f, 0.18f, 0.16f, armY + 0.015f, 0.21f, 92, 108, 134, 255, fb, overlay);
        CardRenderUtil.renderBox(brass, pose, armX - 0.035f, armY - 0.035f, 0.15f, armX + 0.035f, armY + 0.035f, 0.23f, 255, 224, 140, 255, fb, overlay);

        // ── Crystal Front Showcase Glass ──
        VertexConsumer glass = buffers.getBuffer(RenderType.entityTranslucent(CardRenderUtil.GLASS));
        CardRenderUtil.renderBox(glass, pose, -0.38f, 0.50f, 0.32f, 0.18f, 1.66f, 0.345f,
                210, 238, 255, 62, fb, OverlayTexture.NO_OVERLAY);

        // ── Right Control Console: Shard Screen, Glowing Keypad & Card Intake Slot ──
        CardRenderUtil.renderBox(solid, pose, 0.22f, 0.52f, 0.36f, 0.42f, 1.64f, 0.41f, 14, 18, 30, 255, light, overlay);
        // Shard reader screen
        int scrR = buyingGod ? 255 : (buyingPack ? 95 : (selling ? 98 : 38));
        int scrG = buyingGod ? 215 : (buyingPack ? 250 : (selling ? 245 : 196));
        int scrB = buyingGod ? 82 : (buyingPack ? 140 : (selling ? 255 : 230));
        CardRenderUtil.renderBox(solid, pose, 0.245f, 1.32f, 0.405f, 0.395f, 1.54f, 0.42f, scrR, scrG, scrB, 255, fb, overlay);
        CardRenderUtil.renderBox(solid, pose, 0.26f, 1.345f, 0.418f, 0.38f, 1.515f, 0.425f, 10, 18, 32, 255, fb, overlay);
        // Glowing shard bar on screen
        float barW = 0.09f * (0.5f + 0.5f * Mth.sin(time * (buying || selling ? 12f : 2.8f)));
        CardRenderUtil.renderBox(solid, pose, 0.275f, 1.40f, 0.423f, 0.275f + barW, 1.45f, 0.428f, scrR, scrG, scrB, 255, fb, overlay);

        // 3x4 Keypad buttons
        for (int row = 0; row < 4; row++) {
            for (int col = 0; col < 3; col++) {
                float bx = 0.255f + col * 0.045f;
                float by = 1.00f + row * 0.055f;
                boolean flash = (buying && (int) (t * 14f + row + col) % 3 == 0);
                int br = flash ? scrR : 185;
                int bg = flash ? scrG : 205;
                int bb = flash ? scrB : 235;
                CardRenderUtil.renderBox(solid, pose, bx, by, 0.405f, bx + 0.032f, by + 0.036f, 0.426f, br, bg, bb, 255, fb, overlay);
            }
        }

        // Illuminated Card Sell Scanner Slot
        float slotGlow = selling ? 1.0f : (0.45f + 0.35f * Mth.sin(time * 3f));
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
        drawPlaqueText(pose, buffers, "FATGOATS TCG", 0.0f, 1.79f, 0.428f, 0.0086f,
                buyingGod ? 0xFFFFE57F : 0xFF63F3E1, 0xFF0A1020, false);

        // ── ACTIVE ANIM_BUY_PACK / ANIM_BUY_GOD: Drop + Flap Swing + Floating Pack Reveal! ──
        if (buying) {
            ResourceLocation packTex = buyingGod ? GOD_TEX : BOOSTER_TEX;
            int burstCol = buyingGod ? 0xFFD966 : 0x62D6F5;
            if (t >= 0.45f && t < 1.25f) {
                float p = (t - 0.45f) / 0.80f;
                float startX = buyingGod ? colX[0] : colX[1];
                float startY = buyingGod ? (shelfY[0] + 0.12f) : (shelfY[1] + 0.12f);
                float px = Mth.lerp(p, startX, -0.10f);
                float py = Mth.lerp(p * p, startY, 0.30f);
                drawMiniPack3D(buffers, pose, packTex, px, py, 0.14f, 0.18f, 0.28f, p * 45f, fb, overlay);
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
                            0xFF000000 | burstCol, 0xEE080D1A, true);
                }
            }
        }

        // ── ACTIVE ANIM_SELL_CARD: Actual Sold Card Scanned In + Shard Burst! ──
        if (selling) {
            CardDefinition sold = ModCards.get(be.getPrizeCardId());
            if (sold == null && !ModCards.ALL.isEmpty()) sold = ModCards.ALL.get(0);

            if (t < 1.35f) {
                float p = t / 1.35f;
                // Glowing cyan scan beam into card slot
                VertexConsumer beam = buffers.getBuffer(RenderType.entityTranslucent(CardRenderUtil.WHITE));
                CardRenderUtil.renderBox(beam, pose, 0.24f, 0.74f, 0.43f, 0.40f, 0.83f, 0.90f,
                        98, 232, 255, (int) (95 * (1f - p * 0.4f)), fb, OverlayTexture.NO_OVERLAY);

                // Card arcs from front toward the glowing scanner slot while shrinking!
                float cx = Mth.lerp(p * p, -0.05f, 0.32f);
                float cy = Mth.lerp(p, 1.18f, 0.785f);
                float cz = Mth.lerp(p, 0.90f, 0.44f);
                float sc = Mth.lerp(p * p, 0.56f, 0.14f);
                if (sold != null) {
                    pose.pushPose();
                    pose.translate(cx, cy, cz);
                    pose.mulPose(Axis.YP.rotationDegrees(p * 360f));
                    pose.mulPose(Axis.XP.rotationDegrees(p * 72f));
                    pose.scale(sc, sc, sc);
                    CardRenderUtil.renderCardDoubleSided3D(pose, buffers, sold, false, fb, overlay, time);
                    pose.popPose();
                }
            } else {
                float rp = (t - 1.35f) / 1.45f;
                float fade = rp > 0.78f ? (1f - (rp - 0.78f) / 0.22f) : 1f;
                drawShockwaveRing(buffers, pose, 0.32f, 0.85f, 0.56f, 0.12f + rp * 0.72f, 0x62D6F5, (int) (230 * (1f - rp)));
                drawBurstShards(solid, pose, 0.32f, 0.88f, 0.56f, rp, 16, 0x63F3E1, 0xFFD966, fb, overlay);

                String lbl = be.getPrizeLabel().isEmpty() ? "+SHARDS!" : be.getPrizeLabel();
                if (fade > 0.15f) {
                    drawPlaqueText(pose, buffers, "◆ " + lbl + " ◆", 0.15f, 1.30f + rp * 0.22f, 0.72f, 0.0085f,
                            0xFF63F3E1, 0xEE071220, true);
                }
            }
        }
    }

    // ═══════════════════════════════════════════════════════════════════════════
    //  Shared 3D Geometry & Zero-Z-Fight Text Helpers
    // ═══════════════════════════════════════════════════════════════════════════
    private void drawCapsule(VertexConsumer vc, PoseStack pose, float r, int topRgb, int light, int overlay) {
        drawCapsuleSplit(vc, pose, r, topRgb, 0f, light, overlay);
    }

    private void drawCapsuleSplit(VertexConsumer vc, PoseStack pose, float r, int topRgb, float split, int light, int overlay) {
        int tr = (topRgb >> 16) & 255;
        int tg = (topRgb >> 8) & 255;
        int tb = topRgb & 255;
        // Top colored dome half
        CardRenderUtil.renderBox(vc, pose, -r, split, -r, r, r + split, r, tr, tg, tb, 255, light, overlay);
        // Bottom pearl-white half
        CardRenderUtil.renderBox(vc, pose, -r, -r - split, -r, r, -split, r, 242, 244, 248, 255, light, overlay);
        // Equatorial brass seam ring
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

    /**
     * Zero-Z-fight world-space text with separate solid backing plaque strictly behind text,
     * `scaleZ = 1.0f`, `backgroundColor = 0`, and `dropShadow = false`.
     */
    private void drawPlaqueText(PoseStack pose, MultiBufferSource buffers, String text,
                                float x, float y, float z, float scale, int textColor, int bgColor, boolean billboard) {
        if (text == null || text.isEmpty()) return;
        int tw = font.width(text);
        pose.pushPose();
        pose.translate(x, y, z);
        if (billboard) {
            pose.mulPose(Axis.YP.rotationDegrees(0f));
        }
        pose.scale(scale, -scale, 1.0f);

        if (bgColor != 0) {
            int ba = (bgColor >>> 24) & 255;
            int br = (bgColor >> 16) & 255;
            int bg = (bgColor >> 8) & 255;
            int bb = bgColor & 255;
            VertexConsumer solid = buffers.getBuffer(RenderType.entitySolid(CardRenderUtil.WHITE));
            float px1 = -tw * 0.5f - 4f, px2 = tw * 0.5f + 4f;
            float py1 = -6.5f, py2 = 6.5f;
            // Solid plaque strictly behind text (z = -0.025f in local scaled space)
            CardRenderUtil.quad(solid, pose, px1, py2, -0.025f, px2, py2, -0.025f, px2, py1, -0.025f, px1, py1, -0.025f,
                    0, 1, 1, 0, 0, 0, 1, br, bg, bb, Math.max(ba, 220), CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        }

        font.drawInBatch(text, -tw * 0.5f, -4f, textColor, false, pose.last().pose(), buffers,
                Font.DisplayMode.NORMAL, 0, CardRenderUtil.FULL_BRIGHT);
        pose.popPose();
    }
}
