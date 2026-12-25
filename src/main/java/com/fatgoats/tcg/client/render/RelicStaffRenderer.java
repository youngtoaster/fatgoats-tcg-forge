package com.fatgoats.tcg.client.render;

import com.fatgoats.tcg.FatGoatsMod;
import com.fatgoats.tcg.data.CardDefinition;
import com.fatgoats.tcg.data.CardElement;
import com.fatgoats.tcg.data.CardHelper;
import com.fatgoats.tcg.item.RelicStaffItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Recreated 3D Elemental Relic Staff Renderer!
 *  - First-person: Player's actual arm gripping a sculpted obsidian-and-brass staff whose ornate
 *    crescent-claw crown cradles the LIVE 3D socketed card (with foil shimmer & PSA slab/wear!)
 *    surrounded by rotating elemental energy rings, glowing runes, and rising power wisps.
 *  - Third-person (visible to ALL players): Renders the same 3D staff + equipped card in the
 *    player's hand AND wraps the wielder in a swirling full-body elemental power aura + particles!
 */
@Mod.EventBusSubscriber(modid = FatGoatsMod.MODID, value = Dist.CLIENT)
public final class RelicStaffRenderer {

    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent event) {
        ItemStack stack = event.getItemStack();
        if (!(stack.getItem() instanceof RelicStaffItem)) return;

        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) return;

        event.setCanceled(true);

        boolean mainHand = event.getHand() == InteractionHand.MAIN_HAND;
        HumanoidArm arm = mainHand ? player.getMainArm() : player.getMainArm().getOpposite();
        boolean isRight = (arm == HumanoidArm.RIGHT);
        float side = isRight ? 1.0f : -1.0f;

        float equip = event.getEquipProgress();
        float swing = event.getSwingProgress();
        float swingSqrt = Mth.sqrt(swing);
        float swingSin = Mth.sin(swing * swing * (float) Math.PI);
        float swingSqrtSin = Mth.sin(swingSqrt * (float) Math.PI);

        PoseStack pose = event.getPoseStack();
        MultiBufferSource buffers = event.getMultiBufferSource();
        int rawLight = event.getPackedLight();
        int staffLight = LightTexture.pack(Math.max(LightTexture.block(rawLight), 13), Math.max(LightTexture.sky(rawLight), 13));
        float timeSec = com.fatgoats.tcg.client.screen.VaultTheme.seconds();

        CardDefinition def = RelicStaffItem.getSocketedDef(stack);
        boolean foil = RelicStaffItem.getSocketedFoil(stack);
        int grade = RelicStaffItem.getSocketedGrade(stack);

        // Gentle breathing sway + cast/swing thrust!
        float swayY = Mth.sin(timeSec * 2.2f) * 0.012f;
        float swayR = Mth.sin(timeSec * 1.6f) * 1.5f;

        // 1. Render sculpted 3D Relic Staff angled prominently so player clearly sees the crown & equipped card!
        pose.pushPose();
        pose.translate(0.0f, equip * -0.45f + swayY, 0.0f);
        pose.translate(side * (-0.12f * swingSqrtSin), 0.14f * swingSqrtSin, -0.26f * swingSin);
        pose.translate(side * 0.56f, -0.32f, -0.96f);
        pose.mulPose(Axis.YP.rotationDegrees(side * -16f));
        pose.mulPose(Axis.XP.rotationDegrees(10f - swingSin * 28f));
        pose.mulPose(Axis.ZP.rotationDegrees(side * (9f + swayR)));
        pose.scale(0.62f, 0.62f, 0.62f);

        renderStaff3D(pose, buffers, def, foil, grade, RelicStaffItem.getSocketedFinish(stack), staffLight, timeSec, true);
        pose.popPose();

        // 2. Render player's actual skin hand gripping the lower leather-wrapped handle!
        if (!player.isInvisible()) {
            pose.pushPose();
            pose.translate(0.0f, equip * -0.45f + swayY, 0.0f);
            pose.translate(side * (-0.12f * swingSqrtSin), 0.14f * swingSqrtSin, -0.26f * swingSin);
            pose.translate(side * 0.08f, -0.10f, 0.04f);
            pose.translate(side * 0.64f, -0.60f, -0.72f);
            pose.mulPose(Axis.YP.rotationDegrees(side * 45.0f));
            pose.translate(side * -1.0f, 3.6f, 3.5f);
            pose.mulPose(Axis.ZP.rotationDegrees(side * 120.0f));
            pose.mulPose(Axis.XP.rotationDegrees(200.0f));
            pose.mulPose(Axis.YP.rotationDegrees(side * -135.0f));
            pose.translate(side * 5.6f, 0.0f, 0.0f);

            PlayerRenderer pr = (PlayerRenderer) mc.getEntityRenderDispatcher().getRenderer(player);
            if (isRight) pr.renderRightHand(pose, buffers, event.getPackedLight(), player);
            else pr.renderLeftHand(pose, buffers, event.getPackedLight(), player);
            pose.popPose();
        }
    }

    /** Renders held 3D Relic Staffs AND full-body elemental power auras in the world (for ALL players!). */
    @SubscribeEvent
    public static void onRenderWorld(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;

        Vec3 camPos = event.getCamera().getPosition();
        float pt = event.getPartialTick();
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        float timeSec = com.fatgoats.tcg.client.screen.VaultTheme.seconds();
        boolean localFirstPerson = mc.options.getCameraType() == CameraType.FIRST_PERSON;
        boolean anyRendered = false;

        for (Player p : mc.level.players()) {
            if (p.isInvisible() || p.isSpectator()) continue;
            if (p.distanceToSqr(camPos) > 48.0 * 48.0) continue;

            ItemStack main = p.getMainHandItem();
            ItemStack off = p.getOffhandItem();
            boolean hasMain = main.getItem() instanceof RelicStaffItem;
            boolean hasOff = off.getItem() instanceof RelicStaffItem;
            if (!hasMain && !hasOff) continue;

            boolean isLocal = (p == mc.player);
            boolean skip3DStaff = isLocal && localFirstPerson;
            boolean mainRight = p.getMainArm() == HumanoidArm.RIGHT;

            double pX = Mth.lerp(pt, p.xo, p.getX());
            double pY = Mth.lerp(pt, p.yo, p.getY());
            double pZ = Mth.lerp(pt, p.zo, p.getZ());
            float bodyYaw = Mth.lerp(pt, p.yBodyRotO, p.yBodyRot);

            // Detect equipped card for full-body aura (prefer main hand)
            ItemStack auraStaff = hasMain && RelicStaffItem.getSocketedDef(main) != null ? main
                    : (hasOff && RelicStaffItem.getSocketedDef(off) != null ? off : null);
            CardDefinition auraDef = auraStaff != null ? RelicStaffItem.getSocketedDef(auraStaff) : null;
            boolean auraFoil = auraStaff != null && RelicStaffItem.getSocketedFoil(auraStaff);

            // Scale held 3D staff & full-body aura smoothly if the player is shrunk on a Duel Table!
            float duelScale = DuelTableWorldRenderer.getActiveDuelScale(p.getUUID());

            // 1. Render 3rd-person 3D Staff + Equipped Card in hand(s)
            if (!skip3DStaff) {
                anyRendered = true;
                if (hasMain) {
                    renderWorldHeldStaff(pose, buffers, camPos, pX, pY, pZ, bodyYaw, mainRight,
                            main, p.getAttackAnim(pt), timeSec, duelScale);
                }
                if (hasOff) {
                    renderWorldHeldStaff(pose, buffers, camPos, pX, pY, pZ, bodyYaw, !mainRight,
                            off, 0f, timeSec, duelScale);
                }
            }

            // 2. Render full-body elemental POWER AURA when a card is equipped & held!
            if (auraDef != null) {
                anyRendered = true;
                renderPlayerPowerAura(pose, buffers, camPos, pX, pY, pZ, auraDef, auraFoil, timeSec, skip3DStaff, duelScale);
            }
        }

        if (anyRendered) {
            buffers.endBatch();
        }
    }

    /** Ambient live elemental particles rising from the player & held Relic Staff! */
    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.isPaused()) return;
        long gameTime = mc.level.getGameTime();
        if (gameTime % 4 != 0) return;

        for (Player p : mc.level.players()) {
            if (p.isInvisible() || p.distanceToSqr(mc.player != null ? mc.player : p) > 36.0 * 36.0) continue;
            ItemStack staff = p.getMainHandItem().getItem() instanceof RelicStaffItem ? p.getMainHandItem()
                    : (p.getOffhandItem().getItem() instanceof RelicStaffItem ? p.getOffhandItem() : ItemStack.EMPTY);
            if (staff.isEmpty()) continue;
            CardDefinition def = RelicStaffItem.getSocketedDef(staff);
            if (def == null) continue;

            ParticleOptions pt = particleFor(def.element());
            double ang = (gameTime * 0.35 + p.getId() * 1.7) % (Math.PI * 2.0);
            double rad = 0.62;
            mc.level.addParticle(pt,
                    p.getX() + Math.cos(ang) * rad,
                    p.getY() + 0.3 + ((gameTime * 0.08) % 1.4),
                    p.getZ() + Math.sin(ang) * rad,
                    0.0, 0.035, 0.0);
            // Extra sparkle around staff crown in 3rd-person
            if (p != mc.player || mc.options.getCameraType() != CameraType.FIRST_PERSON) {
                double yawRad = Math.toRadians(p.yBodyRot + 90f);
                double handOff = p.getMainArm() == HumanoidArm.RIGHT ? 0.38 : -0.38;
                double hx = p.getX() + Math.cos(yawRad - Math.PI / 2) * handOff + Math.cos(yawRad) * 0.35;
                double hz = p.getZ() + Math.sin(yawRad - Math.PI / 2) * handOff + Math.sin(yawRad) * 0.35;
                mc.level.addParticle(pt, hx, p.getY() + 1.55, hz, 0.0, 0.04, 0.0);
            }
        }
    }

    private static void renderWorldHeldStaff(
            PoseStack pose, MultiBufferSource buffers, Vec3 camPos,
            double pX, double pY, double pZ, float bodyYaw, boolean isRight,
            ItemStack staff, float swing, float timeSec, float duelScale
    ) {
        CardDefinition def = RelicStaffItem.getSocketedDef(staff);
        boolean foil = RelicStaffItem.getSocketedFoil(staff);
        int grade = RelicStaffItem.getSocketedGrade(staff);
        float side = isRight ? -1.0f : 1.0f; // In player-local frame (-yaw), -X is RIGHT hand!

        pose.pushPose();
        pose.translate(pX - camPos.x, pY - camPos.y, pZ - camPos.z);
        pose.scale(duelScale, duelScale, duelScale);
        pose.mulPose(Axis.YP.rotationDegrees(-bodyYaw));
        // Anchor directly to hand grip offset
        pose.translate(side * 0.38f, 0.88f, 0.28f);
        pose.mulPose(Axis.XP.rotationDegrees(18f + Mth.sin(swing * (float) Math.PI) * 58f));
        pose.mulPose(Axis.ZP.rotationDegrees(side * -6f));
        pose.scale(0.72f, 0.72f, 0.72f);

        renderStaff3D(pose, buffers, def, foil, grade, RelicStaffItem.getSocketedFinish(staff), CardRenderUtil.FULL_BRIGHT, timeSec, false);
        pose.popPose();
    }

    /**
     * Core sculpted 3D Relic Staff model!
     * Origin (0,0,0) = player's hand grip; shaft goes down to y=-0.46 and crown rises to y=+1.16!
     */
    private static void renderStaff3D(
            PoseStack pose, MultiBufferSource buffers,
            CardDefinition def, boolean foil, int grade, CardHelper.CardFinish finish, int light, float timeSec, boolean isFirstPerson
    ) {
        int L = light;
        int O = OverlayTexture.NO_OVERLAY;
        boolean equipped = (def != null);
        int elRgb = equipped ? (foil ? blendIridescent(def.element().rgb, timeSec) : def.element().rgb) : 0xF5D07A;
        int er = (elRgb >> 16) & 255;
        int eg = (elRgb >> 8) & 255;
        int eb = elRgb & 255;

        // ============================================================
        // PASS 1: EQUIPPED 3D CARD FIRST (solid-first so aura never z-occludes it!)
        // ============================================================
        float crownY = 1.00f;
        if (equipped) {
            pose.pushPose();
            pose.translate(0.0f, crownY + Mth.sin(timeSec * 3.1f) * 0.025f, 0.0f);
            // In 1st-person gently wobble facing player so artwork is readable; in 3rd-person spin majestically!
            float cardYaw = isFirstPerson ? (Mth.sin(timeSec * 1.4f) * 20f) : ((timeSec * 52f) % 360f);
            pose.mulPose(Axis.YP.rotationDegrees(cardYaw));
            float cardScale = grade > 0 ? 0.56f : 0.62f;
            pose.scale(cardScale, cardScale, cardScale);
            CardRenderUtil.renderCard3D(pose, buffers, def, false, foil, grade, L, O, timeSec, finish);
            pose.popPose();
        }

        // ============================================================
        // PASS 2: SCULPTED SOLID SHAFT, BRASS RINGS & CRESCENT CLAW CROWN
        // ============================================================
        VertexConsumer woodVc = buffers.getBuffer(RenderType.entitySolid(CardRenderUtil.OBSIDIAN_GOLD));
        // Main shaft
        CardRenderUtil.renderBox(woodVc, pose, -0.042f, -0.44f, -0.042f, 0.042f, 0.62f, 0.042f, 255, 255, 255, 255, L, O);

        VertexConsumer brassVc = buffers.getBuffer(RenderType.entitySolid(CardRenderUtil.BRASS));
        // Leather grip collar around hand (y = -0.08..0.14)
        VertexConsumer solidVc = buffers.getBuffer(RenderType.entitySolid(CardRenderUtil.WHITE));
        CardRenderUtil.renderBox(solidVc, pose, -0.052f, -0.10f, -0.052f, 0.052f, 0.14f, 0.052f, 92, 56, 36, 255, L, O);
        // Pommel cap & bottom glowing crystal
        CardRenderUtil.renderBox(brassVc, pose, -0.068f, -0.50f, -0.068f, 0.068f, -0.42f, 0.068f, 255, 255, 255, 255, L, O);
        CardRenderUtil.renderBox(solidVc, pose, -0.040f, -0.60f, -0.040f, 0.040f, -0.50f, 0.040f, er, eg, eb, 255, CardRenderUtil.FULL_BRIGHT, O);

        // Decorative brass grip bands & glowing rune strip along shaft!
        CardRenderUtil.renderBox(brassVc, pose, -0.058f, 0.14f, -0.058f, 0.058f, 0.20f, 0.058f, 255, 255, 255, 255, L, O);
        CardRenderUtil.renderBox(brassVc, pose, -0.064f, 0.42f, -0.064f, 0.064f, 0.48f, 0.064f, 255, 255, 255, 255, L, O);
        // Glowing elemental energy channel up the front/back of the shaft
        int pulse = (int) (170 + 80 * Math.sin(timeSec * 6.5f));
        CardRenderUtil.renderBox(solidVc, pose, -0.014f, 0.20f, -0.048f, 0.014f, 0.62f, 0.048f,
                Math.min(255, (er * pulse) / 255 + 45),
                Math.min(255, (eg * pulse) / 255 + 45),
                Math.min(255, (eb * pulse) / 255 + 45), 255, CardRenderUtil.FULL_BRIGHT, O);

        // Hexagonal halo crown cradling the card, with orbiting cyan nodes.
        CardRenderUtil.renderBox(brassVc, pose, -0.28f, 0.56f, -0.08f, 0.28f, 0.64f, 0.08f, 255, 255, 255, 255, L, O);
        CardRenderUtil.renderBox(brassVc, pose, -0.42f, 0.70f, -0.05f, -0.32f, 1.18f, 0.05f, 255, 255, 255, 255, L, O);
        CardRenderUtil.renderBox(brassVc, pose, 0.32f, 0.70f, -0.05f, 0.42f, 1.18f, 0.05f, 255, 255, 255, 255, L, O);
        CardRenderUtil.renderBox(brassVc, pose, -0.30f, 1.16f, -0.05f, 0.30f, 1.26f, 0.05f, 255, 255, 255, 255, L, O);
        CardRenderUtil.renderBox(brassVc, pose, -0.22f, 0.64f, -0.05f, -0.14f, 0.78f, 0.05f, 255, 255, 255, 255, L, O);
        CardRenderUtil.renderBox(brassVc, pose, 0.14f, 0.64f, -0.05f, 0.22f, 0.78f, 0.05f, 255, 255, 255, 255, L, O);
        CardRenderUtil.renderBox(solidVc, pose, -0.46f, 0.90f, -0.04f, -0.36f, 1.02f, 0.04f, er, eg, eb, 255, CardRenderUtil.FULL_BRIGHT, O);
        CardRenderUtil.renderBox(solidVc, pose, 0.36f, 0.90f, -0.04f, 0.46f, 1.02f, 0.04f, er, eg, eb, 255, CardRenderUtil.FULL_BRIGHT, O);
        CardRenderUtil.renderBox(solidVc, pose, -0.05f, 1.24f, -0.05f, 0.05f, 1.36f, 0.05f, er, eg, eb, 255, CardRenderUtil.FULL_BRIGHT, O);
        CardRenderUtil.renderBox(solidVc, pose, -0.07f, 0.54f, -0.09f, 0.07f, 0.66f, 0.09f, 78, 230, 220, 255, CardRenderUtil.FULL_BRIGHT, O);

        // ============================================================
        // PASS 3: TRANSLUCENT POWER AURA, ORBITING RINGS & WISPS!
        // ============================================================
        VertexConsumer glowVc = buffers.getBuffer(RenderType.entityTranslucent(CardRenderUtil.WHITE));

        if (!equipped) {
            // Subtle empty socket hint ring inside the empty claws
            pose.pushPose();
            pose.translate(0.0f, crownY, 0.0f);
            pose.mulPose(Axis.YP.rotationDegrees(timeSec * 40f));
            drawOrbitRing(glowVc, pose, 0.20f, 0.018f, 245, 210, 120, (int) (110 + 45 * Math.sin(timeSec * 4f)));
            pose.popPose();
            return;
        }

        // Luminous 4-bar elemental aura frame hugging the socketed card!
        pose.pushPose();
        pose.translate(0.0f, crownY + Mth.sin(timeSec * 3.1f) * 0.025f, 0.0f);
        float auraYaw = isFirstPerson ? (Mth.sin(timeSec * 1.4f) * 20f) : ((timeSec * 52f) % 360f);
        pose.mulPose(Axis.YP.rotationDegrees(auraYaw));
        drawAuraFrame(glowVc, pose, 0.255f, 0.335f, 0.026f, er, eg, eb, (int) (145 + 65 * Math.sin(timeSec * 5.5f)));
        pose.popPose();

        // Two counter-rotating elemental energy rings orbiting around the staff crown!
        pose.pushPose();
        pose.translate(0.0f, crownY, 0.0f);
        pose.mulPose(Axis.XP.rotationDegrees(62f));
        pose.mulPose(Axis.ZP.rotationDegrees(timeSec * 92f));
        drawOrbitRing(glowVc, pose, 0.44f, 0.022f, er, eg, eb, 185);
        pose.popPose();

        pose.pushPose();
        pose.translate(0.0f, crownY, 0.0f);
        pose.mulPose(Axis.XP.rotationDegrees(-58f));
        pose.mulPose(Axis.ZP.rotationDegrees(-timeSec * 74f));
        drawOrbitRing(glowVc, pose, 0.38f, 0.018f, 255, 240, 200, 145);
        pose.popPose();

        // 4 rising elemental power wisps swirling around the equipped card!
        for (int k = 0; k < 4; k++) {
            float phase = timeSec * 3.2f + k * (float) (Math.PI * 0.5);
            float wx = Mth.cos(phase) * 0.34f;
            float wz = Mth.sin(phase) * 0.34f;
            float cycle = (timeSec*.72f + k*.25f)%1f;
            float wy = crownY - .34f + cycle*.68f;
            float ws = 0.028f + 0.012f * Mth.sin(timeSec * 9f + k);
            ws *= Mth.sin(cycle*(float)Math.PI);
            CardRenderUtil.renderBox(glowVc, pose, wx - ws, wy - ws, wz - ws, wx + ws, wy + ws, wz + ws,
                    er, eg, eb, 215, CardRenderUtil.FULL_BRIGHT, O);
        }
    }

    /** Full-body swirling elemental power aura surrounding the player holding an equipped Relic Staff! */
    private static void renderPlayerPowerAura(
            PoseStack pose, MultiBufferSource buffers, Vec3 camPos,
            double pX, double pY, double pZ,
            CardDefinition def, boolean foil, float timeSec, boolean isFirstPersonLocal, float duelScale
    ) {
        int rgb = foil ? blendIridescent(def.element().rgb, timeSec) : def.element().rgb;
        int r = (rgb >> 16) & 255;
        int g = (rgb >> 8) & 255;
        int b = rgb & 255;
        VertexConsumer vc = buffers.getBuffer(RenderType.entityTranslucent(CardRenderUtil.WHITE));

        pose.pushPose();
        pose.translate(pX - camPos.x, pY - camPos.y, pZ - camPos.z);
        pose.scale(duelScale, duelScale, duelScale);

        // Ground rune halo pulsing smoothly under feet (always cool, even slightly visible in 1st person!)
        float pulseR = 0.66f + Mth.sin(timeSec * 3.4f) * 0.06f;
        drawGroundRingXZ(vc, pose, 0.06f, pulseR, 0.036f, r, g, b, isFirstPersonLocal ? 115 : 175);

        if (!isFirstPersonLocal) {
            // Secondary waist-height ascending aura ring!
            float waistY = 0.72f + Mth.sin(timeSec * 2.5f) * 0.16f;
            drawGroundRingXZ(vc, pose, waistY, 0.56f, 0.024f, r, g, b, 125);

            // 4 vertical elemental energy ribbons/wisps spiraling smoothly around the wielder!
            for (int i = 0; i < 4; i++) {
                float ang = timeSec * 2.1f + i * (float) (Math.PI * 0.5);
                float wx = Mth.cos(ang) * 0.58f;
                float wz = Mth.sin(ang) * 0.58f;
                float wy = 0.18f + ((timeSec * 0.85f + i * 0.4f) % 1.55f);
                float h = 0.16f;
                float s = 0.030f;
                CardRenderUtil.renderBox(vc, pose, wx - s, wy, wz - s, wx + s, wy + h, wz + s,
                        r, g, b, 185, CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            }
        }
        pose.popPose();
    }

    private static ParticleOptions particleFor(CardElement el) {
        return switch (el) {
            case FIRE -> ParticleTypes.FLAME;
            case WATER -> ParticleTypes.SPLASH;
            case LIGHTNING -> ParticleTypes.ELECTRIC_SPARK;
            case NATURE, EARTH -> ParticleTypes.HAPPY_VILLAGER;
            case DARK, SHADOW -> ParticleTypes.SMOKE;
            case DIVINE, CELESTIAL -> ParticleTypes.END_ROD;
            case CHAOS -> ParticleTypes.DRAGON_BREATH;
            case WIND -> ParticleTypes.CLOUD;
            case STEEL -> ParticleTypes.CRIT;
            default -> ParticleTypes.ENCHANT;
        };
    }

    private static int blendIridescent(int baseRgb, float timeSec) {
        float t = (Mth.sin(timeSec * 4.5f) + 1f) * 0.5f;
        int br = (baseRgb >> 16) & 255, bg = (baseRgb >> 8) & 255, bb = baseRgb & 255;
        int r = (int) Mth.lerp(t, br, 248);
        int g = (int) Mth.lerp(t, bg, 152);
        int b = (int) Mth.lerp(t, bb, 244);
        return (r << 16) | (g << 8) | b;
    }

    private static void drawAuraFrame(VertexConsumer vc, PoseStack pose, float hw, float hh, float pad, int r, int g, int b, int a) {
        float hd = 0.015f;
        CardRenderUtil.renderBox(vc, pose, -hw - pad, hh, -hd, hw + pad, hh + pad, hd, r, g, b, a, CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        CardRenderUtil.renderBox(vc, pose, -hw - pad, -hh - pad, -hd, hw + pad, -hh, hd, r, g, b, a, CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        CardRenderUtil.renderBox(vc, pose, -hw - pad, -hh, -hd, -hw, hh, hd, r, g, b, a, CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        CardRenderUtil.renderBox(vc, pose, hw, -hh, -hd, hw + pad, hh, hd, r, g, b, a, CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
    }

    private static void drawOrbitRing(VertexConsumer vc, PoseStack pose, float rad, float thick, int r, int g, int b, int a) {
        int segs = 14;
        for (int i = 0; i < segs; i++) {
            float a1 = (float) (i * Math.PI * 2.0 / segs);
            float x = Mth.cos(a1) * rad;
            float y = Mth.sin(a1) * rad;
            CardRenderUtil.renderBox(vc, pose, x - thick, y - thick, -thick * 0.6f, x + thick, y + thick, thick * 0.6f,
                    r, g, b, a, CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        }
    }

    private static void drawGroundRingXZ(VertexConsumer vc, PoseStack pose, float y, float rad, float thick, int r, int g, int b, int a) {
        int segs = 18;
        for (int i = 0; i < segs; i++) {
            float ang = (float) (i * Math.PI * 2.0 / segs);
            float x = Mth.cos(ang) * rad;
            float z = Mth.sin(ang) * rad;
            CardRenderUtil.renderBox(vc, pose, x - thick, y - thick * 0.4f, z - thick, x + thick, y + thick * 0.4f, z + thick,
                    r, g, b, a, CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        }
    }

    private RelicStaffRenderer() {}
}
