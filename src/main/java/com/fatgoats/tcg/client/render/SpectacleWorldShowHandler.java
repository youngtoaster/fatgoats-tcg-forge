package com.fatgoats.tcg.client.render;

import com.fatgoats.tcg.FatGoatsMod;
import com.fatgoats.tcg.client.screen.VaultTheme;
import com.fatgoats.tcg.data.CardDefinition;
import com.fatgoats.tcg.data.ModCards;
import com.fatgoats.tcg.item.SpectacleItems;
import com.fatgoats.tcg.network.S2CSpectacleShowPacket;
import com.fatgoats.tcg.registry.ModItems;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Iterator;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import static com.fatgoats.tcg.client.render.ArcadeRenderHelpers.*;

/**
 * Renders ALL world-space Grand Spectacle events & companions:
 *  - #3  Parachute Golden TCG Supply Crate descending from sky
 *  - #13 Blazing Cosmic Card Meteor streaking across sky & leaving glowing crystal pillar
 *  - #14 Orbiting Brass/Cyan Card Holo-Drone beside every player with an active Card Drone!
 *  - #15 All 5 Signature Ultimate Finisher Cutscenes (Crown / Lightning / Eclipse / Prism / Meteor)!
 */
@Mod.EventBusSubscriber(modid = FatGoatsMod.MODID, value = Dist.CLIENT)
public final class SpectacleWorldShowHandler {
    private record ActiveShow(S2CSpectacleShowPacket pkt, long startMs, long durationMs) {}
    private static final List<ActiveShow> SHOWS = new CopyOnWriteArrayList<>();

    public static void trigger(S2CSpectacleShowPacket pkt) {
        long dur = switch (pkt.kind()) {
            case S2CSpectacleShowPacket.KIND_AIRDROP -> 3800L;
            case S2CSpectacleShowPacket.KIND_METEOR -> 3400L;
            case S2CSpectacleShowPacket.KIND_FINISHER -> 2100L;
            case S2CSpectacleShowPacket.KIND_DRONE_ROLL -> 1400L;
            default -> 2400L;
        };
        SHOWS.add(new ActiveShow(pkt, System.currentTimeMillis(), dur));
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        SHOWS.clear();
    }

    @SubscribeEvent
    public static void onRenderWorld(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        Vec3 cam = event.getCamera().getPosition();
        float partial = event.getPartialTick();
        float time = VaultTheme.seconds();
        long now = System.currentTimeMillis();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        PoseStack pose = event.getPoseStack();
        boolean drew = false;
        int fb = CardRenderUtil.FULL_BRIGHT;
        int ov = OverlayTexture.NO_OVERLAY;

        // ── #14 Orbiting Card Holo-Drone on ALL players carrying an active CardDroneItem! ──
        for (Player p : mc.level.players()) {
            if (p == mc.player && mc.options.getCameraType().isFirstPerson()) continue;
            if (p.isInvisible() || p.distanceToSqr(cam) > 2304) continue;
            ItemStack drone = findActiveDrone(p);
            if (drone.isEmpty()) continue;

            boolean rolling = hasActiveDroneRoll(p.getId(), now);
            String cid = drone.hasTag() ? drone.getTag().getString(SpectacleItems.CardDroneItem.TAG_CARD) : "";
            CardDefinition def = !cid.isEmpty() ? ModCards.get(cid) : (ModCards.ALL.isEmpty() ? null : ModCards.ALL.get(0));
            Vec3 base = p.getPosition(partial);
            float orbit = time * 1.4f;
            float ox = (float) (base.x + Math.cos(orbit) * 0.95 - cam.x);
            float oy = (float) (base.y + 1.85 + Math.sin(time * 3.0f) * 0.14 - cam.y);
            float oz = (float) (base.z + Math.sin(orbit) * 0.95 - cam.z);

            pose.pushPose();
            pose.translate(ox, oy, oz);
            pose.mulPose(Axis.YP.rotationDegrees(-orbit * 57.3f));
            if (rolling) pose.mulPose(Axis.ZP.rotationDegrees((time * 520f) % 360f));
            boxObs(buffers, pose, -0.14f, -0.08f, -0.14f, 0.14f, 0.08f, 0.14f, fb, ov);
            boxBrass(buffers, pose, -0.22f, 0.08f, -0.03f, 0.22f, 0.12f, 0.03f, 255, 224, 140, fb, ov);
            boxSolid(buffers, pose, -0.08f, -0.04f, 0.13f, 0.08f, 0.04f, 0.17f, 99, 243, 225, fb, ov);
            if (def != null) {
                pose.translate(0f, 0.28f, 0f);
                pose.mulPose(Axis.YP.rotationDegrees(time * 80f));
                pose.scale(0.24f, 0.24f, 0.24f);
                CardRenderUtil.renderCard3D(pose, buffers, def, false, true, 0, fb, ov, time);
            }
            pose.popPose();
            drew = true;
        }

        // ── Active World Shows (#3 Airdrop, #13 Meteor, #15 Finishers) ──
        Iterator<ActiveShow> it = SHOWS.iterator();
        while (it.hasNext()) {
            ActiveShow s = it.next();
            long elapsed = now - s.startMs;
            if (elapsed >= s.durationMs) { SHOWS.remove(s); continue; }
            float p = elapsed / (float) s.durationMs;
            S2CSpectacleShowPacket pkt = s.pkt;
            Vec3 rel = new Vec3(pkt.x() - cam.x, pkt.y() - cam.y, pkt.z() - cam.z);

            switch (pkt.kind()) {
                case S2CSpectacleShowPacket.KIND_AIRDROP -> {
                    float fall = Math.min(1f, p / 0.65f);
                    float yOff = (1f - fall * fall) * 24f;
                    pose.pushPose();
                    pose.translate(rel.x, rel.y + yOff, rel.z);
                    pose.mulPose(Axis.YP.rotationDegrees(p * 180f));
                    // Golden parachute canopy while falling!
                    if (fall < 0.98f) {
                        boxSolid(buffers, pose, -1.1f, 2.2f, -1.1f, 1.1f, 2.55f, 1.1f, 255, 212, 86, fb, ov);
                        boxSolid(buffers, pose, -0.04f, 0.8f, -0.04f, 0.04f, 2.2f, 0.04f, 240, 240, 240, fb, ov);
                    }
                    // Heavy golden crate + 4 swinging side latch doors that burst open on touchdown!
                    float burst = fall >= 0.98f ? (p - 0.65f) / 0.35f : 0f;
                    boxGlass(buffers, pose, -0.14f, 0.96f, -0.14f, 0.14f, 10f, 0.14f, 255, 224, 96, (int) (72 * (1f - burst)), fb);
                    boxBrass(buffers, pose, -0.52f, 0f, -0.52f, 0.52f, 0.96f, 0.52f, 255, 218, 98, fb, ov);
                    float doorOpen = burst * 82f;
                    for (int side = 0; side < 4; side++) {
                        pose.pushPose();
                        pose.mulPose(Axis.YP.rotationDegrees(side * 90f));
                        pose.translate(0f, 0.06f, 0.52f);
                        pose.mulPose(Axis.XP.rotationDegrees(doorOpen));
                        boxSolid(buffers, pose, -0.44f, 0f, 0f, 0.44f, 0.80f, 0.06f, 28, 34, 58, fb, ov);
                        pose.popPose();
                    }
                    if (burst > 0f) {
                        drawShockwave(buffers, pose, 0f, 0.3f, 0f, 0.4f + burst * 2.8f, 0xFFD966, (int) (235 * (1f - burst)), true);
                        drawShards(buffers, pose, 0f, 0.8f, 0f, burst, 24, 0xFFD966, 0xFFF08CE8, ov);
                        drawPlaque(mc.font, pose, buffers, "✦ TOUCHDOWN! ✦", 0f, 2.0f, 0f, 0.014f, 0xFFFFD966, 0xEE0D0A1A);
                    }
                    pose.popPose();
                    drew = true;
                }
                case S2CSpectacleShowPacket.KIND_METEOR -> {
                    float fall = Math.min(1f, p / 0.45f);
                    float yOff = (1f - fall * fall) * 32f;
                    float xOff = (1f - fall) * 14f;
                    pose.pushPose();
                    pose.translate(rel.x + xOff, rel.y + yOff, rel.z);
                    if (fall < 0.99f) {
                        // Fiery comet tail cubes trailing behind meteor!
                        for (int ti = 1; ti <= 5; ti++) {
                            float off = ti * 1.1f;
                            float sz = 0.52f * (1f - ti * 0.14f);
                            boxSolid(buffers, pose, off * 0.45f - sz, off - sz, -sz, off * 0.45f + sz, off + sz, sz, 255, 160 - ti * 20, 48, fb, ov);
                        }
                        pose.mulPose(Axis.YP.rotationDegrees(time * 320f));
                        boxSolid(buffers, pose, -0.75f, -0.75f, -0.75f, 0.75f, 0.75f, 0.75f, 255, 118, 42, fb, ov);
                        boxSolid(buffers, pose, -0.48f, -0.48f, -0.48f, 0.48f, 0.48f, 0.48f, 255, 240, 128, fb, ov);
                    } else {
                        float bp = (p - 0.45f) / 0.55f;
                        // Pulsing Celestial Crater Crystal + sky pillar!
                        pose.pushPose();
                        pose.translate(0f, 0.95f, 0f);
                        pose.mulPose(Axis.YP.rotationDegrees(time * 90f));
                        pose.mulPose(Axis.XP.rotationDegrees(45f));
                        pose.mulPose(Axis.ZP.rotationDegrees(45f));
                        boxSolid(buffers, pose, -0.32f, -0.32f, -0.32f, 0.32f, 0.32f, 0.32f, 255, 212, 92, fb, ov);
                        pose.popPose();
                        boxGlass(buffers, pose, -0.35f, 0f, -0.35f, 0.35f, 12f, 0.35f, 255, 185, 86, (int) (130 * (1f - bp)), fb);
                        drawShockwave(buffers, pose, 0f, 0.25f, 0f, 0.5f + bp * 4.2f, 0xFF9654, (int) (240 * (1f - bp)), true);
                        drawShards(buffers, pose, 0f, 0.8f, 0f, bp, 28, 0xFF9654, 0xFFFFE57F, ov);
                        drawPlaque(mc.font, pose, buffers, "✦ METEOR IMPACT! ✦", 0f, 2.4f, 0f, 0.015f, 0xFFFF9654, 0xEE180C0A);
                    }
                    pose.popPose();
                    drew = true;
                }
                case S2CSpectacleShowPacket.KIND_FINISHER -> {
                    pose.pushPose();
                    pose.translate(rel.x, rel.y, rel.z);
                    renderFinisher(buffers, pose, pkt.subKind(), pkt.colorRgb(), p, time, fb, ov);
                    pose.popPose();
                    drawPlaque(mc.font, pose, buffers, "✦ " + pkt.label() + " ✦",
                            (float) rel.x, (float) rel.y + 3.2f, (float) rel.z, 0.016f, 0xFF000000 | pkt.colorRgb(), 0xEE0D0A1A);
                    drew = true;
                }
            }
        }
        if (drew) buffers.endBatch();
    }

    /** #15 The 5 distinct Signature Ultimate Finisher 3D VFX! */
    private static void renderFinisher(MultiBufferSource buffers, PoseStack pose, int fin, int rgb, float p, float time, int fb, int ov) {
        switch (fin) {
            case S2CSpectacleShowPacket.FIN_CROWN -> {
                float dropY = (1f - Math.min(1f, p * 2.2f)) * 5.0f + 0.8f;
                pose.pushPose();
                pose.translate(0f, dropY, 0f);
                pose.mulPose(Axis.YP.rotationDegrees(p * 360f));
                boxBrass(buffers, pose, -1.2f, 0f, -1.2f, 1.2f, 0.4f, 1.2f, 255, 224, 96, fb, ov);
                for (int i = 0; i < 4; i++) {
                    pose.pushPose();
                    pose.mulPose(Axis.YP.rotationDegrees(i * 90f));
                    boxBrass(buffers, pose, -0.35f, 0.4f, 0.9f, 0.35f, 1.2f, 1.2f, 255, 240, 140, fb, ov);
                    pose.popPose();
                }
                pose.popPose();
                drawShockwave(buffers, pose, 0f, 0.2f, 0f, 0.5f + p * 3.8f, 0xFFD966, (int) (240 * (1f - p)), true);
            }
            case S2CSpectacleShowPacket.FIN_LIGHTNING -> {
                for (int i = 0; i < 5; i++) {
                    float ry = i * 0.95f + p * 1.4f;
                    drawShockwave(buffers, pose, 0f, ry, 0f, 1.2f + 0.3f * Mth.sin(time * 16f + i), 0xFFE052, (int) (235 * (1f - p)), true);
                }
                boxGlass(buffers, pose, -0.35f, 0f, -0.35f, 0.35f, 6.5f, 0.35f, 255, 245, 110, (int) (180 * (1f - p)), fb);
            }
            case S2CSpectacleShowPacket.FIN_ECLIPSE -> {
                pose.pushPose();
                pose.translate(0f, 1.8f, 0f);
                pose.mulPose(Axis.ZP.rotationDegrees(45f + p * 220f));
                boxSolid(buffers, pose, -2.6f, -0.14f, -0.14f, 2.6f, 0.14f, 0.14f, 184, 72, 255, fb, ov);
                pose.mulPose(Axis.ZP.rotationDegrees(90f));
                boxSolid(buffers, pose, -2.6f, -0.14f, -0.14f, 2.6f, 0.14f, 0.14f, 45, 12, 82, fb, ov);
                pose.popPose();
                drawShockwave(buffers, pose, 0f, 1.8f, 0f, 0.6f + p * 3.4f, 0xB378F0, (int) (235 * (1f - p)), false);
            }
            case S2CSpectacleShowPacket.FIN_PRISM -> {
                int[] rainbow = {0xFF5C8A, 0xFFD966, 0x7CE08A, 0x62D6F5, 0xB378F0};
                for (int i = 0; i < rainbow.length; i++) {
                    drawShockwave(buffers, pose, 0f, 0.6f + i * 0.85f + p * 1.2f, 0f, 0.8f + p * 2.2f, rainbow[i], (int) (235 * (1f - p)), true);
                }
                boxGlass(buffers, pose, -0.45f, 0f, -0.45f, 0.45f, 7.2f, 0.45f, 255, 220, 255, (int) (140 * (1f - p)), fb);
            }
            default -> {
                drawShards(buffers, pose, 0f, 1.8f, 0f, p, 24, rgb, 0xFFFF9654, ov);
                drawShockwave(buffers, pose, 0f, 0.3f, 0f, 0.4f + p * 3.5f, rgb, (int) (235 * (1f - p)), true);
            }
        }
    }

    private static ItemStack findActiveDrone(Player p) {
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            ItemStack s = p.getInventory().getItem(i);
            if (s.is(ModItems.CARD_DRONE.get()) && s.hasTag() && s.getTag().getBoolean(SpectacleItems.CardDroneItem.TAG_ACTIVE)) {
                return s;
            }
        }
        return ItemStack.EMPTY;
    }

    private static boolean hasActiveDroneRoll(int entityId, long now) {
        for (ActiveShow s : SHOWS) {
            if (s.pkt.kind() == S2CSpectacleShowPacket.KIND_DRONE_ROLL
                    && s.pkt.entityId() == entityId && now - s.startMs < s.durationMs) return true;
        }
        return false;
    }

    private SpectacleWorldShowHandler() {}
}
