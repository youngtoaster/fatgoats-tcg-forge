package com.fatgoats.tcg.client.render;

import com.fatgoats.tcg.block.ArcadeObjectBlockEntity;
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
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

import static com.fatgoats.tcg.client.render.ArcadeRenderHelpers.*;

/** Full animated 3D models for Arcade objects #6–#10: Auction Podium, Holo Dummy, Booster Rack, Appraisal Desk, Pack Ripper. */
public final class ArcadeShopRenderers {

    // ── #6 LIVE AUCTION PODIUM ──
    public static void renderAuctionPodium(Font font, ArcadeObjectBlockEntity be, PoseStack pose, MultiBufferSource buffers,
                                           int light, int overlay, float time, boolean aimed) {
        int fb = CardRenderUtil.FULL_BRIGHT;
        VertexConsumer solid = buffers.getBuffer(RenderType.entitySolid(CardRenderUtil.WHITE));
        VertexConsumer brass = buffers.getBuffer(RenderType.entitySolid(CardRenderUtil.BRASS));
        VertexConsumer obs = buffers.getBuffer(RenderType.entitySolid(CardRenderUtil.OBSIDIAN_GOLD));
        CompoundTag st = be.getStateTag();

        boolean active = st.contains("AucCard");
        boolean soldAnim = (be.getAnimKind() == ArcadeObjectBlockEntity.ANIM_AUCTION_SOLD && be.getClientAnimElapsedMs() < 2600L);
        float stime = soldAnim ? (be.getClientAnimElapsedMs() / 1000f) : 0f;

        // Royal velvet & gold podium
        CardRenderUtil.renderBox(obs, pose, -0.44f, 0f, -0.40f, 0.44f, 0.14f, 0.40f, 255, 255, 255, 255, light, overlay);
        CardRenderUtil.renderBox(solid, pose, -0.34f, 0.14f, -0.30f, 0.34f, 0.96f, 0.30f, 128, 22, 38, 255, light, overlay);
        CardRenderUtil.renderBox(brass, pose, -0.42f, 0.96f, -0.38f, 0.42f, 1.06f, 0.38f, 255, 224, 140, 255, light, overlay);
        // Two glowing bid paddles (+50 / +250) on front edge!
        CardRenderUtil.renderBox(solid, pose, -0.34f, 1.06f, 0.24f, -0.06f, 1.12f, 0.38f, 98, 214, 245, 255, fb, overlay);
        CardRenderUtil.renderBox(solid, pose, 0.06f, 1.06f, 0.24f, 0.34f, 1.12f, 0.38f, 255, 215, 92, 255, fb, overlay);
        drawPlaque(font, pose, buffers, "+50◆", -0.20f, 1.16f, 0.34f, 0.0040f, 0xFF62D6F5, 0xEE0B1021);
        drawPlaque(font, pose, buffers, "+250◆", 0.20f, 1.16f, 0.34f, 0.0040f, 0xFFFFD966, 0xEE0B1021);

        // Listed rotating 3D card + live countdown timer!
        if (active) {
            ItemStack listed = ItemStack.of(st.getCompound("AucCard"));
            CardDefinition def = CardHelper.getDef(listed);
            if (def != null) {
                pose.pushPose();
                pose.translate(0f, 1.48f + 0.05f * Mth.sin(time * 2.5f), 0f);
                pose.mulPose(Axis.YP.rotationDegrees(time * 48f));
                pose.scale(0.50f, 0.50f, 0.50f);
                CardRenderUtil.renderCard3D(pose, buffers, def, false, CardHelper.isFoil(listed), CardHelper.getGrade(listed), fb, overlay, time);
                pose.popPose();
            }
            long endTick = st.getLong("AucEndTick");
            long worldTick = Minecraft.getInstance().level != null ? Minecraft.getInstance().level.getGameTime() : 0L;
            int secs = (int) Math.max(0L, (endTick - worldTick) / 20L);
            drawPlaque(font, pose, buffers, st.getInt("AucBid") + "◆ · " + secs + "s", 0f, 1.98f, 0f, 0.0072f, 0xFFFFD966, 0xEE140C1C);
            drawPlaque(font, pose, buffers, st.getString("AucBidderName"), 0f, 1.84f, 0f, 0.0052f, 0xFF7CE08A, 0xEE0B1021);
        }

        // Giant floating brass Gavel slam on SOLD!
        if (soldAnim) {
            float swing = stime < 0.45f ? Mth.lerp(stime / 0.45f, -55f, 35f) : (35f - 10f * Mth.sin(stime * 14f) * (1f - Math.min(1f, stime / 1.5f)));
            pose.pushPose();
            pose.translate(0.32f, 1.42f, 0.10f);
            pose.mulPose(Axis.ZP.rotationDegrees(swing));
            CardRenderUtil.renderBox(solid, pose, -0.04f, -0.35f, -0.04f, 0.04f, 0.15f, 0.04f, 160, 108, 48, 255, fb, overlay);
            CardRenderUtil.renderBox(brass, pose, -0.22f, 0.06f, -0.10f, 0.22f, 0.26f, 0.10f, 255, 224, 130, 255, fb, overlay);
            pose.popPose();
            if (stime > 0.35f) {
                float rp = (stime - 0.35f) / 2.25f;
                drawShockwave(buffers, pose, 0f, 1.12f, 0f, 0.20f + rp * 0.90f, be.getPrizeColor(), (int) (230 * (1f - rp)), true);
                drawShards(solid, pose, 0f, 1.38f, 0f, rp, 18, be.getPrizeColor(), 0xFFFFFFFF, overlay);
                drawPlaque(font, pose, buffers, be.getPrizeLabel(), 0f, 1.88f, 0f, 0.0092f, 0xFF000000 | be.getPrizeColor(), 0xEE140C1C);
            }
        } else if (aimed && !active) {
            drawPlaque(font, pose, buffers, "HOLD CARD · START AUCTION", 0f, 1.54f, 0f, 0.0062f, 0xFFFFD966, 0xEE140C1C);
        }
    }

    // ── #7 HOLOGRAPHIC TRAINING BOT ──
    public static void renderHoloDummy(Font font, ArcadeObjectBlockEntity be, PoseStack pose, MultiBufferSource buffers,
                                       int light, int overlay, float time, boolean aimed) {
        int fb = CardRenderUtil.FULL_BRIGHT;
        VertexConsumer solid = buffers.getBuffer(RenderType.entitySolid(CardRenderUtil.WHITE));
        VertexConsumer brass = buffers.getBuffer(RenderType.entitySolid(CardRenderUtil.BRASS));
        VertexConsumer obs = buffers.getBuffer(RenderType.entitySolid(CardRenderUtil.OBSIDIAN_GOLD));
        CompoundTag st = be.getStateTag();

        boolean hit = (be.getAnimKind() == ArcadeObjectBlockEntity.ANIM_DUMMY_HIT && be.getClientAnimElapsedMs() < 1200L);
        float ht = hit ? (be.getClientAnimElapsedMs() / 1000f) : 0f;
        float recoil = hit ? (-22f * Mth.sin(Math.min(1f, ht * 4f) * (float) Math.PI) * (1f - ht / 1.2f)) : 0f;

        // Heavy arena target base
        CardRenderUtil.renderBox(obs, pose, -0.36f, 0f, -0.36f, 0.36f, 0.12f, 0.36f, 255, 255, 255, 255, light, overlay);
        CardRenderUtil.renderBox(brass, pose, -0.08f, 0.12f, -0.08f, 0.08f, 0.72f, 0.08f, 220, 186, 112, 255, light, overlay);

        // Spring-mounted torso & head
        pose.pushPose();
        pose.translate(0f, 0.72f, 0f);
        pose.mulPose(Axis.XP.rotationDegrees(recoil));
        CardRenderUtil.renderBox(solid, pose, -0.26f, 0f, -0.16f, 0.26f, 0.68f, 0.16f,
                hit ? 255 : 28, hit ? 96 : 38, hit ? 110 : 62, 255, hit ? fb : light, overlay);
        // Shoulders & glowing visor head
        CardRenderUtil.renderBox(brass, pose, -0.38f, 0.50f, -0.14f, -0.26f, 0.68f, 0.14f, 245, 206, 122, 255, light, overlay);
        CardRenderUtil.renderBox(brass, pose, 0.26f, 0.50f, -0.14f, 0.38f, 0.68f, 0.14f, 245, 206, 122, 255, light, overlay);
        CardRenderUtil.renderBox(solid, pose, -0.16f, 0.70f, -0.16f, 0.16f, 1.02f, 0.16f, 22, 30, 48, 255, light, overlay);
        CardRenderUtil.renderBox(solid, pose, -0.14f, 0.82f, 0.155f, 0.14f, 0.90f, 0.18f, hit ? 255 : 98, hit ? 105 : 242, hit ? 95 : 255, 255, fb, overlay);

        // Chest hologram projecting target card!
        String cid = st.getString("DummyCard");
        CardDefinition target = !cid.isEmpty() ? ModCards.get(cid) : (ModCards.ALL.isEmpty() ? null : ModCards.ALL.get(0));
        if (target != null) {
            pose.pushPose();
            pose.translate(0f, 0.34f, 0.20f + 0.02f * Mth.sin(time * 3f));
            pose.scale(0.36f, 0.36f, 0.36f);
            CardRenderUtil.renderCard3D(pose, buffers, target, false, st.getBoolean("DummyFoil"), 0, fb, overlay, time);
            pose.popPose();
        }
        pose.popPose();

        if (hit) {
            drawShockwave(buffers, pose, 0f, 1.15f, 0.28f, 0.12f + ht * 0.62f, be.getPrizeColor(), (int) (230 * (1f - ht / 1.2f)), false);
            drawPlaque(font, pose, buffers, be.getPrizeLabel(), 0f, 1.98f + ht * 0.45f, 0.25f, 0.0095f, 0xFF000000 | be.getPrizeColor(), 0xEE140A10);
        } else if (aimed) {
            drawPlaque(font, pose, buffers, "LMB: STRIKE · RMB CARD: SET TARGET", 0f, 2.02f, 0f, 0.0056f, 0xFF63F3E1, 0xEE0B1021);
        }
    }

    // ── #8 BOOSTER BOX DISPENSER ──
    public static void renderBoosterRack(Font font, ArcadeObjectBlockEntity be, PoseStack pose, MultiBufferSource buffers,
                                         int light, int overlay, float time, boolean aimed) {
        int fb = CardRenderUtil.FULL_BRIGHT;
        VertexConsumer solid = buffers.getBuffer(RenderType.entitySolid(CardRenderUtil.WHITE));
        VertexConsumer brass = buffers.getBuffer(RenderType.entitySolid(CardRenderUtil.BRASS));
        VertexConsumer obs = buffers.getBuffer(RenderType.entitySolid(CardRenderUtil.OBSIDIAN_GOLD));
        CompoundTag st = be.getStateTag();

        int count = st.getInt("PackCount");
        int earned = st.getInt("Earned");
        boolean bought = (be.getAnimKind() == ArcadeObjectBlockEntity.ANIM_RACK_BUY && be.getClientAnimElapsedMs() < 1600L);
        float t = bought ? (be.getClientAnimElapsedMs() / 1000f) : 0f;

        // Angled retail glass counter cabinet
        CardRenderUtil.renderBox(obs, pose, -0.46f, 0f, -0.42f, 0.46f, 0.56f, 0.42f, 255, 255, 255, 255, light, overlay);
        CardRenderUtil.renderBox(brass, pose, -0.48f, 0.54f, -0.44f, 0.48f, 0.60f, 0.44f, 245, 206, 122, 255, light, overlay);
        // Built-in brass cash tray showing earned Shard cubes!
        CardRenderUtil.renderBox(brass, pose, -0.26f, 0.22f, 0.40f, 0.26f, 0.36f, 0.49f, 225, 184, 96, 255, light, overlay);
        int shardCubes = Math.min(6, earned / 75);
        for (int i = 0; i < shardCubes; i++) {
            float sx = -0.18f + i * 0.072f;
            CardRenderUtil.renderBox(solid, pose, sx, 0.30f, 0.42f, sx + 0.05f, 0.38f, 0.47f, 99, 243, 225, 255, fb, overlay);
        }

        // Physical miniature packs stacked live inside display (up to 12!)
        for (int i = 0; i < Math.min(count, 12); i++) {
            int row = i / 4, col = i % 4;
            float px = -0.27f + col * 0.18f;
            float pz = -0.20f + row * 0.20f;
            drawMiniPack(buffers, pose, BOOSTER_TEX, px, 0.78f, pz, 0.15f, 0.24f, 0f, fb, overlay);
        }

        VertexConsumer glass = buffers.getBuffer(RenderType.entityTranslucent(CardRenderUtil.GLASS));
        CardRenderUtil.renderBox(glass, pose, -0.44f, 0.60f, -0.38f, 0.44f, 1.04f, 0.38f, 210, 238, 255, 58, fb, OverlayTexture.NO_OVERLAY);

        drawPlaque(font, pose, buffers, count + "/12 PACKS · 75◆", 0f, 1.16f, 0.36f, 0.0056f, count > 0 ? 0xFF62D6F5 : 0xFFFF6B6B, 0xEE0A1020);
        if (bought) {
            float rp = t / 1.6f;
            drawMiniPack(buffers, pose, BOOSTER_TEX, 0f, 0.85f + rp * 0.55f, 0.42f, 0.20f, 0.30f, rp * 360f, fb, overlay);
            drawPlaque(font, pose, buffers, "✦ +1 PACK ✦", 0f, 1.56f + rp * 0.18f, 0.42f, 0.0072f, 0xFF62D6F5, 0xEE0A1020);
        } else if (aimed && earned > 0) {
            drawPlaque(font, pose, buffers, "OWNER RMB: CLAIM +" + earned + "◆", 0f, 1.38f, 0.36f, 0.0050f, 0xFFFFD966, 0xEE0A1020);
        }
    }

    // ── #9 CARD APPRAISAL LAMP ──
    public static void renderAppraisalDesk(Font font, ArcadeObjectBlockEntity be, PoseStack pose, MultiBufferSource buffers,
                                           int light, int overlay, float time, boolean aimed) {
        int fb = CardRenderUtil.FULL_BRIGHT;
        VertexConsumer solid = buffers.getBuffer(RenderType.entitySolid(CardRenderUtil.WHITE));
        VertexConsumer walnut = buffers.getBuffer(RenderType.entitySolid(CardRenderUtil.WALNUT));
        VertexConsumer brass = buffers.getBuffer(RenderType.entitySolid(CardRenderUtil.BRASS));
        CompoundTag st = be.getStateTag();

        boolean hasCard = st.contains("AppCard");
        // Walnut desk legs + plush emerald velvet mat!
        for (float sx : new float[]{-0.42f, 0.34f}) {
            for (float sz : new float[]{-0.38f, 0.30f}) {
                CardRenderUtil.renderBox(walnut, pose, sx, 0f, sz, sx + 0.08f, 0.72f, sz + 0.08f, 255, 255, 255, 255, light, overlay);
            }
        }
        CardRenderUtil.renderBox(walnut, pose, -0.46f, 0.72f, -0.42f, 0.46f, 0.80f, 0.42f, 255, 255, 255, 255, light, overlay);
        CardRenderUtil.renderBox(solid, pose, -0.38f, 0.80f, -0.32f, 0.38f, 0.825f, 0.32f, 22, 92, 64, 255, light, overlay);

        // Articulated 2-joint brass magnifying lamp (swings down over card!)
        float armPitch = hasCard ? 38f : 12f;
        pose.pushPose();
        pose.translate(-0.32f, 0.82f, -0.26f);
        CardRenderUtil.renderBox(brass, pose, -0.06f, 0f, -0.06f, 0.06f, 0.05f, 0.06f, 245, 206, 122, 255, light, overlay);
        pose.mulPose(Axis.XP.rotationDegrees(armPitch));
        pose.mulPose(Axis.ZP.rotationDegrees(-26f));
        CardRenderUtil.renderBox(brass, pose, -0.02f, 0f, -0.02f, 0.02f, 0.56f, 0.02f, 245, 206, 122, 255, light, overlay);
        pose.translate(0f, 0.56f, 0f);
        pose.mulPose(Axis.ZP.rotationDegrees(26f));
        CardRenderUtil.renderBox(brass, pose, -0.14f, -0.03f, -0.14f, 0.14f, 0.03f, 0.14f, 255, 224, 140, 255, fb, overlay);
        CardRenderUtil.renderBox(buffers.getBuffer(RenderType.entityTranslucent(CardRenderUtil.GLASS)),
                pose, -0.11f, -0.04f, -0.11f, 0.11f, 0.04f, 0.11f, 255, 244, 195, 110, fb, OverlayTexture.NO_OVERLAY);
        pose.popPose();

        // Card flat on green velvet mat + glowing appraisal holograms!
        if (hasCard) {
            ItemStack s = ItemStack.of(st.getCompound("AppCard"));
            CardDefinition def = CardHelper.getDef(s);
            if (def != null) {
                pose.pushPose();
                pose.translate(0.02f, 0.86f, 0.02f);
                pose.mulPose(Axis.XP.rotationDegrees(-90f));
                pose.scale(0.46f, 0.46f, 0.46f);
                CardRenderUtil.renderCard3D(pose, buffers, def, false, CardHelper.isFoil(s), CardHelper.getGrade(s), fb, overlay, time);
                pose.popPose();
            }
            // Golden spotlight cone
            CardRenderUtil.renderBox(buffers.getBuffer(RenderType.entityTranslucent(CardRenderUtil.WHITE)),
                    pose, -0.20f, 0.84f, -0.20f, 0.24f, 1.18f, 0.24f, 255, 236, 150, 32, fb, OverlayTexture.NO_OVERLAY);
            drawPlaque(font, pose, buffers, st.getString("AppEst") + " · " + st.getInt("AppCenter") + "% CENTER", 0f, 1.38f, 0f, 0.0056f, 0xFFFFD966, 0xEE0D121E);
            drawPlaque(font, pose, buffers, "SALVAGE: " + st.getInt("AppVal") + "◆", 0f, 1.24f, 0f, 0.0050f, 0xFF63F3E1, 0xEE0D121E);
        } else if (aimed) {
            drawPlaque(font, pose, buffers, "HOLD CARD · APPRAISE", 0f, 1.26f, 0f, 0.0058f, 0xFFFFD966, 0xEE0D121E);
        }
    }

    // ── #10 PACK RIPPER GUILLOTINE ──
    public static void renderPackRipper(Font font, ArcadeObjectBlockEntity be, PoseStack pose, MultiBufferSource buffers,
                                        int light, int overlay, float time, boolean aimed) {
        int fb = CardRenderUtil.FULL_BRIGHT;
        VertexConsumer solid = buffers.getBuffer(RenderType.entitySolid(CardRenderUtil.WHITE));
        VertexConsumer brass = buffers.getBuffer(RenderType.entitySolid(CardRenderUtil.BRASS));
        VertexConsumer obs = buffers.getBuffer(RenderType.entitySolid(CardRenderUtil.OBSIDIAN_GOLD));
        CompoundTag st = be.getStateTag();

        boolean ripping = (be.getAnimKind() == ArcadeObjectBlockEntity.ANIM_RIP_PACK && be.getClientAnimElapsedMs() < 4200L);
        float t = ripping ? (be.getClientAnimElapsedMs() / 1000f) : 0f;

        // Brass-railed tabletop guillotine base
        CardRenderUtil.renderBox(obs, pose, -0.44f, 0f, -0.38f, 0.44f, 0.68f, 0.38f, 255, 255, 255, 255, light, overlay);
        CardRenderUtil.renderBox(brass, pose, -0.46f, 0.68f, -0.40f, 0.46f, 0.76f, 0.40f, 245, 206, 122, 255, light, overlay);
        // Laser blade arch uprights
        CardRenderUtil.renderBox(solid, pose, -0.36f, 0.76f, -0.06f, -0.30f, 1.24f, 0.06f, 162, 26, 46, 255, light, overlay);
        CardRenderUtil.renderBox(solid, pose, 0.30f, 0.76f, -0.06f, 0.36f, 1.24f, 0.06f, 162, 26, 46, 255, light, overlay);
        CardRenderUtil.renderBox(brass, pose, -0.38f, 1.22f, -0.08f, 0.38f, 1.28f, 0.08f, 255, 224, 140, 255, light, overlay);

        // Pulling side brass lever arm!
        float leverDeg = ripping && t < 0.75f ? Mth.sin((t / 0.75f) * (float) Math.PI) * 75f : 0f;
        pose.pushPose();
        pose.translate(0.42f, 0.80f, 0f);
        pose.mulPose(Axis.XP.rotationDegrees(leverDeg));
        CardRenderUtil.renderBox(brass, pose, -0.025f, 0f, -0.025f, 0.025f, 0.38f, 0.025f, 255, 224, 140, 255, fb, overlay);
        CardRenderUtil.renderBox(solid, pose, -0.05f, 0.34f, -0.05f, 0.05f, 0.44f, 0.05f, 255, 86, 112, 255, fb, overlay);
        pose.popPose();

        // Glowing cyan laser slice blade sweeping down!
        float bladeY = (ripping && t < 0.90f) ? Mth.lerp(Mth.sin((t / 0.90f) * (float) Math.PI), 1.18f, 0.80f) : 1.18f;
        CardRenderUtil.renderBox(solid, pose, -0.30f, bladeY, -0.015f, 0.30f, bladeY + 0.032f, 0.015f, 99, 243, 225, 255, fb, overlay);

        // Fanning out ALL pulled cards in midair during reveal!
        if (ripping) {
            int pk = st.getInt("RipKind");
            var packTex = pk == 2 ? GOD_TEX : (pk == 1 ? CHAOS_TEX : BOOSTER_TEX);
            if (t < 0.85f) {
                drawMiniPack(buffers, pose, packTex, 0f, 0.94f, 0f, 0.28f, 0.40f, 0f, fb, overlay);
            } else {
                ListTag pulled = st.getList("RipCards", Tag.TAG_COMPOUND);
                float rp = (t - 0.85f) / 3.35f;
                int n = pulled.size();
                for (int i = 0; i < n; i++) {
                    CompoundTag ct = pulled.getCompound(i);
                    CardDefinition def = ModCards.get(ct.getString("Id"));
                    if (def == null) continue;
                    float spread = (n <= 1) ? 0f : ((i / (float) (n - 1)) - 0.5f);
                    float cardDelay = i * 0.10f;
                    float localP = Mth.clamp((rp - cardDelay) * 2.5f, 0f, 1f);
                    pose.pushPose();
                    pose.translate(spread * 0.95f * localP, 1.38f + (1f - Math.abs(spread)) * 0.20f + 0.03f * Mth.sin(time * 3f + i), 0.12f);
                    pose.mulPose(Axis.YP.rotationDegrees(180f * (1f - localP)));
                    pose.mulPose(Axis.ZP.rotationDegrees(-spread * 18f * localP));
                    float cs = 0.22f + 0.14f * localP;
                    pose.scale(cs, cs, cs);
                    CardRenderUtil.renderCard3D(pose, buffers, def, false, ct.getBoolean("Foil"), 0, fb, overlay, time);
                    pose.popPose();
                }
                if (rp > 0.25f) {
                    drawPlaque(font, pose, buffers, "✦ " + be.getPrizeLabel() + " ✦", 0f, 2.02f, 0.15f, 0.0076f, 0xFF000000 | be.getPrizeColor(), 0xEE140C1C);
                }
            }
        } else if (aimed) {
            drawPlaque(font, pose, buffers, "HOLD PACK · PULL TO RIP!", 0f, 1.48f, 0f, 0.0060f, 0xFF63F3E1, 0xEE0B1021);
        }
    }

    private ArcadeShopRenderers() {}
}
