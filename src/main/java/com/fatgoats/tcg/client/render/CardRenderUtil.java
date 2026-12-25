package com.fatgoats.tcg.client.render;

import com.fatgoats.tcg.data.CardDefinition;
import com.fatgoats.tcg.data.CardHelper;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class CardRenderUtil {
    public static final ResourceLocation WHITE = new ResourceLocation("fatgoats", "textures/block/white.png");
    public static final ResourceLocation WALNUT = new ResourceLocation("fatgoats", "textures/block/walnut.png");
    public static final ResourceLocation DARK_OAK = new ResourceLocation("fatgoats", "textures/block/dark_oak.png");
    public static final ResourceLocation OBSIDIAN_GOLD = new ResourceLocation("fatgoats", "textures/block/obsidian_gold.png");
    public static final ResourceLocation BRASS = new ResourceLocation("fatgoats", "textures/block/brass.png");
    public static final ResourceLocation HOLO_PAD = new ResourceLocation("fatgoats", "textures/block/projector_pad.png");
    public static final ResourceLocation GLASS = new ResourceLocation("fatgoats", "textures/block/showcase_glass.png");

    public static final int FULL_BRIGHT = 0x00F000F0;

    private static final Vector3f BRIGHT_LIGHT_FRONT = new Vector3f(0.0f, 0.0f, 1.0f);
    private static final Vector3f BRIGHT_LIGHT_BACK = new Vector3f(0.0f, 0.0f, -1.0f);

    /** Sets symmetric front/back full-white lighting so 3D cards never appear dark inside GUI screens. */
    public static void beginBrightGuiCard() {
        RenderSystem.enableDepthTest();
        RenderSystem.setShaderLights(BRIGHT_LIGHT_FRONT, BRIGHT_LIGHT_BACK);
    }

    /** Restores standard Minecraft GUI 3D item lighting after rendering a 3D card in a screen. */
    public static void endBrightGuiCard() {
        RenderSystem.disableDepthTest();
        Lighting.setupFor3DItems();
    }

    public static final ResourceLocation WEAR_LIGHT = new ResourceLocation("fatgoats", "textures/card/wear/wear_light.png");
    public static final ResourceLocation WEAR_MEDIUM = new ResourceLocation("fatgoats", "textures/card/wear/wear_medium.png");
    public static final ResourceLocation WEAR_HEAVY = new ResourceLocation("fatgoats", "textures/card/wear/wear_heavy.png");
    public static final ResourceLocation CHAOS_OVERLAY = new ResourceLocation("fatgoats", "textures/finish/chaos_overlay.png");
    public static final ResourceLocation GOLD_OVERLAY = new ResourceLocation("fatgoats", "textures/finish/gold_overlay.png");
    public static final ResourceLocation CHAOS_GLINT = new ResourceLocation("fatgoats", "textures/finish/chaos_glint.png");
    public static final ResourceLocation GOLD_SHEEN = new ResourceLocation("fatgoats", "textures/finish/gold_sheen.png");

    public static ResourceLocation wearTextureForGrade(int grade) {
        if (grade <= 0 || grade >= 9) return null;
        if (grade >= 7) return WEAR_LIGHT;
        if (grade >= 4) return WEAR_MEDIUM;
        return WEAR_HEAVY;
    }

    /**
     * Renders a crisp, beveled 3D trading card centered at (0,0,0) facing +Z.
     * Exact 3:4 trading card proportions: width=0.75, height=1.0.
     * Automatically renders authentic age/wear/creases/folded corners for grades 1-8!
     */
    public static void renderCard3D(
            PoseStack pose, MultiBufferSource buffers,
            CardDefinition def, boolean flipped, boolean foil, int grade,
            int packedLight, int overlay, float timeSec
    ) {
        renderCard3D(pose, buffers, def, flipped, foil, grade, packedLight, overlay, timeSec, CardHelper.CardFinish.NONE);
    }

    public static void renderCard3D(
            PoseStack pose, MultiBufferSource buffers,
            CardDefinition def, boolean flipped, boolean foil, int grade,
            int packedLight, int overlay, float timeSec, CardHelper.CardFinish finish
    ) {
        renderCard3D(pose, buffers, def, flipped, foil, grade, grade > 0 ? 0.0f : -1.0f, packedLight, overlay, timeSec, finish);
    }

    public static void renderStackCard3D(
            PoseStack pose, MultiBufferSource buffers, net.minecraft.world.item.ItemStack card,
            int packedLight, int overlay, float timeSec
    ) {
        if (!CardHelper.isCard(card)) return;
        renderCard3D(pose, buffers, CardHelper.getDef(card), CardHelper.isFlipped(card), CardHelper.isFoil(card),
                CardHelper.getGrade(card), packedLight, overlay, timeSec, CardHelper.getFinish(card));
    }

    /**
     * Renders a double-sided 3D duel card with crisp FRONT ARTWORK on BOTH faces (+Z & -Z)
     * so both duelists can clearly read their own played card AND their opponent's!
     */
    public static void renderCardDoubleSided3D(
            PoseStack pose, MultiBufferSource buffers,
            CardDefinition def, boolean foil, int packedLight, int overlay, float timeSec
    ) {
        if (def == null) return;
        float hw = 0.375f, hh = 0.50f, hd = 0.014f;

        VertexConsumer frontVc = buffers.getBuffer(RenderType.entityCutoutNoCull(def.frontTexture()));
        // +Z face
        quad(frontVc, pose, -hw, -hh, hd, hw, -hh, hd, hw, hh, hd, -hw, hh, hd, 0, 1, 1, 0, 0, 0, 1, 255, 255, 255, 255, packedLight, overlay);
        // -Z face (mirrored cleanly so artwork reads left-to-right from the opposite side!)
        quad(frontVc, pose, hw, -hh, -hd, -hw, -hh, -hd, -hw, hh, -hd, hw, hh, -hd, 0, 1, 1, 0, 0, 0, -1, 255, 255, 255, 255, packedLight, overlay);

        int rRgb = def.rarity().rgb;
        int er = foil ? 245 : ((rRgb >> 16) & 0xFF);
        int eg = foil ? 225 : ((rRgb >> 8) & 0xFF);
        int eb = foil ? 140 : (rRgb & 0xFF);
        VertexConsumer edgeVc = buffers.getBuffer(RenderType.entitySolid(WHITE));
        quad(edgeVc, pose, -hw, hh, hd, hw, hh, hd, hw, hh, -hd, -hw, hh, -hd, 0, 1, 1, 0, 0, 1, 0, er, eg, eb, 255, packedLight, overlay);
        quad(edgeVc, pose, -hw, -hh, -hd, hw, -hh, -hd, hw, -hh, hd, -hw, -hh, hd, 0, 1, 1, 0, 0, -1, 0, er, eg, eb, 255, packedLight, overlay);
        quad(edgeVc, pose, -hw, -hh, -hd, -hw, -hh, hd, -hw, hh, hd, -hw, hh, -hd, 0, 1, 1, 0, -1, 0, 0, er, eg, eb, 255, packedLight, overlay);
        quad(edgeVc, pose, hw, -hh, hd, hw, -hh, -hd, hw, hh, -hd, hw, hh, hd, 0, 1, 1, 0, 1, 0, 0, er, eg, eb, 255, packedLight, overlay);

        if (foil) {
            float uShift = (timeSec * .24f + def.index()*.137f) % 1f;
            int intensity = 39 + (int)(16*Math.sin(timeSec * 2.3 + def.index()));
            VertexConsumer foilVc = buffers.getBuffer(RenderType.entityTranslucent(CardDefinition.FOIL_TEXTURE));
            float fz = hd + 0.0025f;
            quad(foilVc, pose, -hw, -hh, fz, hw, -hh, fz, hw, hh, fz, -hw, hh, fz,
                    uShift, 1, uShift + 0.7f, 0, 0, 0, 1, 255, 255, 255, intensity, FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            float bz = -hd - 0.0025f;
            quad(foilVc, pose, hw, -hh, bz, -hw, -hh, bz, -hw, hh, bz, hw, hh, bz,
                    uShift, 1, uShift + 0.7f, 0, 0, 0, -1, 255, 255, 255, intensity, FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        }
    }

    /**
     * Renders a 3D trading card with an optional animated sliding acrylic slab offset!
     * slabOffsetY < 0 hides the slab; slabOffsetY == 0 seats the slab cleanly around the card;
     * slabOffsetY > 0 slides the slab down from above during the fairy grading animation!
     */
    public static void renderCard3D(
            PoseStack pose, MultiBufferSource buffers,
            CardDefinition def, boolean flipped, boolean foil, int grade, float slabOffsetY,
            int packedLight, int overlay, float timeSec
    ) {
        renderCard3D(pose, buffers, def, flipped, foil, grade, slabOffsetY, packedLight, overlay, timeSec, CardHelper.CardFinish.NONE);
    }

    public static void renderCard3D(
            PoseStack pose, MultiBufferSource buffers,
            CardDefinition def, boolean flipped, boolean foil, int grade, float slabOffsetY,
            int packedLight, int overlay, float timeSec, CardHelper.CardFinish finish
    ) {
        renderFace(pose,buffers,def,flipped,foil,grade,slabOffsetY,packedLight,overlay,timeSec,false, finish);
    }

    public static void renderFace(PoseStack pose,MultiBufferSource buffers,CardDefinition def,boolean flipped,
                                  boolean foil,int grade,float slabOffsetY,int packedLight,int overlay,
                                  float timeSec,boolean vacant) {
        renderFace(pose, buffers, def, flipped, foil, grade, slabOffsetY, packedLight, overlay, timeSec, vacant, CardHelper.CardFinish.NONE);
    }

    public static void renderFace(PoseStack pose,MultiBufferSource buffers,CardDefinition def,boolean flipped,
                                  boolean foil,int grade,float slabOffsetY,int packedLight,int overlay,
                                  float timeSec,boolean vacant, CardHelper.CardFinish finish) {
        if (def == null) return;
        if (finish == null) finish = CardHelper.CardFinish.NONE;

        float hw = 0.375f;  // half width (0.75 total)
        float hh = 0.50f;   // half height (1.00 total)
        float hd = 0.014f;  // half thickness (physical card stock!)

        // Aged/yellowed paper tint on lower grades (grades 1-6)
        int tr = 255, tg = 255, tb = 255;
        if (grade >= 1 && grade <= 2) { tr = 214; tg = 194; tb = 160; }
        else if (grade >= 3 && grade <= 4) { tr = 234; tg = 222; tb = 198; }
        else if (grade >= 5 && grade <= 6) { tr = 247; tg = 241; tb = 226; }
        if (finish == CardHelper.CardFinish.GOLD) {
            tr = Math.min(255, (int) (tr * 1.00f));
            tg = Math.min(255, (int) (tg * 0.78f));
            tb = Math.min(255, (int) (tb * 0.28f));
        } else if (finish == CardHelper.CardFinish.CHAOS) {
            tr = Math.min(255, (int) (tr * 0.96f + 8));
            tg = Math.min(255, (int) (tg * 0.86f));
            tb = Math.min(255, (int) (tb * 0.98f + 10));
        }

        pose.pushPose();
        if (flipped) {
            pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(180f));
        }
        // Subtle warped bend tilt on badly damaged cards (grade 1-3)
        if (grade >= 1 && grade <= 3) {
            float warp = (grade == 1) ? 4.5f : (grade == 2 ? 2.8f : 1.5f);
            pose.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(warp));
        }

        // Front art face (+Z)
        if(vacant) landscape(pose,buffers,def,hd,tr,tg,tb,packedLight,overlay);
        else {
            var front=buffers.getBuffer(RenderType.entityCutoutNoCull(def.frontTexture()));
            quad(front,pose,-hw,-hh,hd,hw,-hh,hd,hw,hh,hd,-hw,hh,hd,0,1,1,0,0,0,1,tr,tg,tb,255,packedLight,overlay);
        }

        // Back art face (-Z)
        VertexConsumer backVc = buffers.getBuffer(RenderType.entityCutoutNoCull(CardDefinition.BACK_TEXTURE));
        quad(backVc, pose, hw, -hh, -hd, -hw, -hh, -hd, -hw, hh, -hd, hw, hh, -hd, 0, 1, 1, 0, 0, 0, -1, tr, tg, tb, 255, packedLight, overlay);

        // Beveled gilded / rarity-tinted edges (scuffed cardboard on low grades!)
        int rRgb = def.rarity().rgb;
        int er = (grade >= 1 && grade <= 4) ? 185 : (foil ? 245 : ((rRgb >> 16) & 0xFF));
        int eg = (grade >= 1 && grade <= 4) ? 168 : (foil ? 225 : ((rRgb >> 8) & 0xFF));
        int eb = (grade >= 1 && grade <= 4) ? 136 : (foil ? 140 : (rRgb & 0xFF));
        if (finish == CardHelper.CardFinish.GOLD) { er = 255; eg = 208; eb = 64; }
        else if (finish == CardHelper.CardFinish.CHAOS) { er = 232; eg = 42; eb = 168; }
        VertexConsumer edgeVc = buffers.getBuffer(RenderType.entitySolid(WHITE));
        quad(edgeVc, pose, -hw, hh, hd, hw, hh, hd, hw, hh, -hd, -hw, hh, -hd, 0, 1, 1, 0, 0, 1, 0, er, eg, eb, 255, packedLight, overlay);
        quad(edgeVc, pose, -hw, -hh, -hd, hw, -hh, -hd, hw, -hh, hd, -hw, -hh, hd, 0, 1, 1, 0, 0, -1, 0, er, eg, eb, 255, packedLight, overlay);
        quad(edgeVc, pose, -hw, -hh, -hd, -hw, -hh, hd, -hw, hh, hd, -hw, hh, -hd, 0, 1, 1, 0, -1, 0, 0, er, eg, eb, 255, packedLight, overlay);
        quad(edgeVc, pose, hw, -hh, hd, hw, -hh, -hd, hw, hh, -hd, hw, hh, hd, 0, 1, 1, 0, 1, 0, 0, er, eg, eb, 255, packedLight, overlay);

        // Physical wear, creases, whitening, coffee stains & dog-eared corners for grades 1-8!
        ResourceLocation wearTex = wearTextureForGrade(grade);
        if (wearTex != null) {
            VertexConsumer wearVc = buffers.getBuffer(RenderType.entityTranslucent(wearTex));
            float wz = hd + 0.0014f;
            int wa = (grade <= 2) ? 245 : (grade <= 4 ? 215 : (grade <= 6 ? 175 : 130));
            quad(wearVc, pose, -hw, -hh, wz, hw, -hh, wz, hw, hh, wz, -hw, hh, wz,
                    0, 1, 1, 0, 0, 0, 1, 255, 255, 255, wa, packedLight, OverlayTexture.NO_OVERLAY);
            float wbz = -hd - 0.0014f;
            quad(wearVc, pose, hw, -hh, wbz, -hw, -hh, wbz, -hw, hh, wbz, hw, hh, wbz,
                    0, 1, 1, 0, 0, 0, -1, 255, 255, 255, wa, packedLight, OverlayTexture.NO_OVERLAY);

            // Physical 3D popped folded-corner flap on worn cards (grades 1-5)!
            if (grade <= 5) {
                VertexConsumer foldVc = buffers.getBuffer(RenderType.entitySolid(WHITE));
                float fSize = (grade <= 2) ? 0.11f : (grade <= 4 ? 0.075f : 0.048f);
                pose.pushPose();
                pose.translate(hw - fSize * 0.5f, hh - fSize * 0.5f, hd + 0.008f);
                pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(-24f));
                pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees(22f));
                renderBox(foldVc, pose, -fSize * 0.5f, -fSize * 0.5f, -0.006f, fSize * 0.5f, fSize * 0.5f, 0.006f,
                        228, 214, 186, 255, packedLight, overlay);
                pose.popPose();
            }
            if (grade <= 3) {
                VertexConsumer foldVc = buffers.getBuffer(RenderType.entitySolid(WHITE));
                float fSize = (grade == 1) ? 0.10f : 0.07f;
                pose.pushPose();
                pose.translate(-hw + fSize * 0.5f, -hh + fSize * 0.5f, hd + 0.008f);
                pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(22f));
                pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees(-20f));
                renderBox(foldVc, pose, -fSize * 0.5f, -fSize * 0.5f, -0.006f, fSize * 0.5f, fSize * 0.5f, 0.006f,
                        218, 202, 172, 255, packedLight, overlay);
                pose.popPose();
            }
        }

        // Animated holographic foil iridescent sheen! (Gentle alpha so artwork stays crisp & bright)
        if (foil) {
            float uShift = (timeSec * .24f + def.index()*.137f) % 1f;
            int intensity = 39 + (int)(16*Math.sin(timeSec * 2.3 + def.index()));
            VertexConsumer foilVc = buffers.getBuffer(RenderType.entityTranslucent(CardDefinition.FOIL_TEXTURE));
            float fz = hd + 0.0025f;
            quad(foilVc, pose, -hw, -hh, fz, hw, -hh, fz, hw, hh, fz, -hw, hh, fz,
                    uShift, 1, uShift + 0.7f, 0, 0, 0, 1, 255, 255, 255, intensity, FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            float bz = -hd - 0.0025f;
            quad(foilVc, pose, hw, -hh, bz, -hw, -hh, bz, -hw, hh, bz, hw, hh, bz,
                    uShift, 1, uShift + 0.7f, 0, 0, 0, -1, 255, 255, 255, intensity, FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        }

        renderFinishLayers(pose, buffers, hw, hh, hd, finish, timeSec, def.index());

        // Translucent Acrylic PSA Slab encasing + gilded/color-coded top grade banner!
        if (grade > 0 && slabOffsetY >= 0.0f) {
            pose.pushPose();
            pose.translate(0.0f, slabOffsetY, 0.0f);
            int gc = CardHelper.gradeColor(grade);
            int gr = (gc >> 16) & 0xFF;
            int gg = (gc >> 8) & 0xFF;
            int gb = gc & 0xFF;

            float sw = hw + 0.055f;
            float sh = hh + 0.075f;
            float shTop = hh + 0.165f;
            float sd = hd + 0.025f;

            VertexConsumer labelVc = buffers.getBuffer(RenderType.entitySolid(WHITE));
            renderBox(labelVc, pose, -sw, sh - 0.02f, -sd, sw, shTop, sd, gr, gg, gb, 255, FULL_BRIGHT, overlay);
            renderBox(labelVc, pose, -sw + 0.02f, sh - 0.005f, -sd - 0.002f, sw - 0.02f, shTop - 0.015f, sd + 0.002f, 20, 22, 32, 255, FULL_BRIGHT, overlay);

            // Ten grade marks remain legible from either side of a slab.
            for (int i=0; i<10; i++) {
                float x = (i-4.5f)*.073f;
                boolean filled = i<grade;
                renderBox(labelVc,pose,x-.027f,sh+.018f,-sd-.004f,x+.027f,shTop-.032f,sd+.004f,
                        filled?gr:48,filled?gg:55,filled?gb:72,255,FULL_BRIGHT,overlay);
            }
            VertexConsumer glassVc = buffers.getBuffer(RenderType.entityTranslucent(GLASS));
            renderBox(glassVc, pose, -sw, -sh, -sd, sw, shTop, sd, 225, 240, 255, 56, packedLight, OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }

        pose.popPose();
    }

    private static void renderFinishLayers(PoseStack pose, MultiBufferSource buffers,
                                           float hw, float hh, float hd,
                                           CardHelper.CardFinish finish, float timeSec, int index) {
        if (finish == null || finish == CardHelper.CardFinish.NONE) return;
        boolean gold = finish == CardHelper.CardFinish.GOLD;
        ResourceLocation frame = gold ? GOLD_OVERLAY : CHAOS_OVERLAY;
        ResourceLocation glint = gold ? GOLD_SHEEN : CHAOS_GLINT;
        VertexConsumer frameVc = buffers.getBuffer(RenderType.entityTranslucent(frame));
        float fz = hd + 0.0032f;
        quad(frameVc, pose, -hw, -hh, fz, hw, -hh, fz, hw, hh, fz, -hw, hh, fz,
                0, 1, 1, 0, 0, 0, 1, 255, 255, 255, 255, FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        float bz = -hd - 0.0032f;
        quad(frameVc, pose, hw, -hh, bz, -hw, -hh, bz, -hw, hh, bz, hw, hh, bz,
                0, 1, 1, 0, 0, 0, -1, 255, 255, 255, 220, FULL_BRIGHT, OverlayTexture.NO_OVERLAY);

        float uShift = (timeSec * (gold ? 0.18f : 0.31f) + index * 0.137f) % 1f;
        int intensity = gold
                ? 48 + (int) (22 * Math.sin(timeSec * 2.1 + index))
                : 56 + (int) (28 * Math.sin(timeSec * 3.4 + index));
        VertexConsumer glintVc = buffers.getBuffer(RenderType.entityTranslucent(glint));
        float gz = hd + 0.0040f;
        int gr = gold ? 255 : 255;
        int gg = gold ? 226 : 92;
        int gb = gold ? 120 : 214;
        quad(glintVc, pose, -hw, -hh, gz, hw, -hh, gz, hw, hh, gz, -hw, hh, gz,
                uShift, 1, uShift + 0.7f, 0, 0, 0, 1, gr, gg, gb, intensity, FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
    }

    public static void renderSleeveOverlay(PoseStack pose, MultiBufferSource buffers, int sleeve, int packedLight) {
        if (sleeve <= 0) return;
        int col = CardHelper.sleeveColor(sleeve);
        int sr = (col >> 16) & 0xFF;
        int sg = (col >> 8) & 0xFF;
        int sb = col & 0xFF;
        VertexConsumer vc = buffers.getBuffer(RenderType.entityTranslucent(WHITE));
        float hw = 0.39f, hh = 0.515f, pad = 0.025f, hd = 0.017f;
        renderBox(vc, pose, -hw - pad, hh, -hd, hw + pad, hh + pad, hd, sr, sg, sb, 185, packedLight, OverlayTexture.NO_OVERLAY);
        renderBox(vc, pose, -hw - pad, -hh - pad, -hd, hw + pad, -hh, hd, sr, sg, sb, 185, packedLight, OverlayTexture.NO_OVERLAY);
        renderBox(vc, pose, -hw - pad, -hh, -hd, -hw, hh, hd, sr, sg, sb, 185, packedLight, OverlayTexture.NO_OVERLAY);
        renderBox(vc, pose, hw, -hh, -hd, hw + pad, hh, hd, sr, sg, sb, 185, packedLight, OverlayTexture.NO_OVERLAY);
    }

    public static void renderBox(
            VertexConsumer vc, PoseStack pose,
            float x1, float y1, float z1, float x2, float y2, float z2,
            int r, int g, int b, int a, int light, int overlay
    ) {
        // +Z
        quad(vc, pose, x1, y1, z2, x2, y1, z2, x2, y2, z2, x1, y2, z2, 0, 1, 1, 0, 0, 0, 1, r, g, b, a, light, overlay);
        // -Z
        quad(vc, pose, x2, y1, z1, x1, y1, z1, x1, y2, z1, x2, y2, z1, 0, 1, 1, 0, 0, 0, -1, r, g, b, a, light, overlay);
        // +Y
        quad(vc, pose, x1, y2, z2, x2, y2, z2, x2, y2, z1, x1, y2, z1, 0, 1, 1, 0, 0, 1, 0, r, g, b, a, light, overlay);
        // -Y
        quad(vc, pose, x1, y1, z1, x2, y1, z1, x2, y1, z2, x1, y1, z2, 0, 1, 1, 0, 0, -1, 0, r, g, b, a, light, overlay);
        // +X
        quad(vc, pose, x2, y1, z2, x2, y1, z1, x2, y2, z1, x2, y2, z2, 0, 1, 1, 0, 1, 0, 0, r, g, b, a, light, overlay);
        // -X
        quad(vc, pose, x1, y1, z1, x1, y1, z2, x1, y2, z2, x1, y2, z1, 0, 1, 1, 0, -1, 0, 0, r, g, b, a, light, overlay);
    }

    public static void quad(
            VertexConsumer vc, PoseStack pose,
            float x1, float y1, float z1,
            float x2, float y2, float z2,
            float x3, float y3, float z3,
            float x4, float y4, float z4,
            float u1, float v1, float u2, float v2,
            float nx, float ny, float nz,
            int r, int g, int b, int a,
            int light, int overlay
    ) {
        PoseStack.Pose p = pose.last();
        Matrix4f m = p.pose();
        Matrix3f n = p.normal();
        vc.vertex(m, x1, y1, z1).color(r, g, b, a).uv(u1, v1).overlayCoords(overlay).uv2(light).normal(n, nx, ny, nz).endVertex();
        vc.vertex(m, x2, y2, z2).color(r, g, b, a).uv(u2, v1).overlayCoords(overlay).uv2(light).normal(n, nx, ny, nz).endVertex();
        vc.vertex(m, x3, y3, z3).color(r, g, b, a).uv(u2, v2).overlayCoords(overlay).uv2(light).normal(n, nx, ny, nz).endVertex();
        vc.vertex(m, x4, y4, z4).color(r, g, b, a).uv(u1, v2).overlayCoords(overlay).uv2(light).normal(n, nx, ny, nz).endVertex();
    }

    private static final ResourceLocation[] LANDS={
        new ResourceLocation("fatgoats","textures/flight/lands_0.png"),
        new ResourceLocation("fatgoats","textures/flight/lands_1.png"),
        new ResourceLocation("fatgoats","textures/flight/lands_2.png"),
        new ResourceLocation("fatgoats","textures/flight/lands_3.png")
    };

    /** Retain the printed title, stats and the entire reverse. The illustration is
     * a separate unoccupied landscape, so the source PNG never needs to change. */
    private static void landscape(PoseStack pose,MultiBufferSource buffers,CardDefinition def,
                                  float z,int r,int g,int b,int light,int overlay) {
        int index=def.index();
        float header=switch(def.id()){
            case "yungdueler" -> .202f;
            case "stealth","high_on_stealth","mr_lean_party_king","nick_cameraman_chronicles","fatgoats_brotherhood" -> .215f;
            case "jacob_ark_survivor","yungdoor","devin_over_indulged" -> .231f;
            case "devin_rat_king","king_ritz","toaster_six_paths","toaster_tailed_beast","jacob_swashbuckler",
                 "royal_dickhead","lord_toaster_bedroom_vigilante","jacob_ritz_cracker","stealth_lee_clan",
                 "toaster_brave_knight","devin_pregame_boot" -> .25f;
            case "mikey_bear","black_mr_beast" -> .295f;
            case "devin_pregame_couch","aaron_faithful_wizard" -> .276f;
            default -> .263f;
        };
        float footer=.866f, top=.5f-header, base=.5f-footer;
        var print=buffers.getBuffer(RenderType.entityCutoutNoCull(def.frontTexture()));
        quad(print,pose,-.375f,top,z,.375f,top,z,.375f,.5f,z,-.375f,.5f,z,
                0,header,1,0,0,0,1,r,g,b,255,light,overlay);
        quad(print,pose,-.375f,-.5f,z,.375f,-.5f,z,.375f,base,z,-.375f,base,z,
                0,1,1,footer,0,0,1,r,g,b,255,light,overlay);
        float u=index%4*.25f,v=(index/4%4)*.25f;
        var art=buffers.getBuffer(RenderType.entityCutoutNoCull(LANDS[index/16]));
        quad(art,pose,-.375f,base,z,.375f,base,z,.375f,top,z,-.375f,top,z,
                u+.005f,v+.245f,u+.245f,v+.005f,0,0,1,r,g,b,255,light,overlay);
        var rim=buffers.getBuffer(RenderType.entitySolid(WHITE));
        for(int i=0;i<2;i++){
            float x=i==0?-.375f:.361f,y=i==0?base:top-.009f;
            renderBox(rim,pose,x,base,z,x+.014f,top,z+.00058f,94,55,35,255,light,overlay);
            renderBox(rim,pose,x+.004f,base,z+.0006f,x+.01f,top,z+.0008f,254,197,95,255,light,overlay);
            renderBox(rim,pose,-.375f,y,z,.375f,y+.009f,z+.00092f,251,196,102,255,light,overlay);
        }
    }

    private CardRenderUtil() {}
}
