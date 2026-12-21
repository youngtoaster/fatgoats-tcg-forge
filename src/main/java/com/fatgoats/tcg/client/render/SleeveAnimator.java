package com.fatgoats.tcg.client.render;

import com.fatgoats.tcg.FatGoatsMod;
import com.fatgoats.tcg.data.CardHelper;
import com.fatgoats.tcg.data.ModCards;
import com.fatgoats.tcg.network.S2CSleeveShowPacket;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;

import static com.fatgoats.tcg.client.render.CardRenderUtil.FULL_BRIGHT;
import static net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY;

/** Local view follows the actual inventory slots. Nearby players see the same sequence above the hand. */
@Mod.EventBusSubscriber(modid = FatGoatsMod.MODID, value = Dist.CLIENT)
public final class SleeveAnimator {
    private static final int DURATION = 62;
    private static final Map<Integer, Show> SHOWS = new HashMap<>();
    private static final class Show {
        final S2CSleeveShowPacket packet;
        final Player owner;
        int ticks;
        Show(S2CSleeveShowPacket packet, Player owner) {
            this.packet = packet;
            this.owner = owner;
        }
    }

    public static void start(S2CSleeveShowPacket packet) {
        var level = Minecraft.getInstance().level;
        if (level == null || ModCards.get(packet.cardId()) == null) return;
        if (level.getEntity(packet.entityId()) instanceof Player owner) {
            SHOWS.put(owner.getId(), new Show(packet, owner));
        }
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        SHOWS.clear();
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.phase != TickEvent.Phase.END || SHOWS.isEmpty() || mc.isPaused()) return;
        SHOWS.values().removeIf(show -> {
            if (show.owner.level() != mc.level || show.owner.isRemoved() || ++show.ticks >= DURATION) return true;
            if (show.owner == mc.player) {
                switch (show.ticks) {
                    case 21 -> mc.player.playSound(SoundEvents.ARMOR_EQUIP_LEATHER, 0.65f, 1.45f);
                    case 37 -> mc.player.playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.85f, 1.6f);
                    case 58 -> mc.player.playSound(SoundEvents.ITEM_PICKUP, 0.5f, 1.2f);
                }
            }
            return false;
        });
    }

    public static boolean inFlight(Player player, int slot, String cardId) {
        Show show = SHOWS.get(player.getId());
        return show != null && show.packet.destination() == slot && show.packet.cardId().equals(cardId);
    }

    private static float ease(float ticks, float start, float end) {
        float x = Mth.clamp((ticks - start) / (end - start), 0, 1);
        return x * x * (3 - 2 * x);
    }

    private static float slotX(int slot, int width, Player player) {
        if (slot < 9) return width / 2 + (slot - 4) * 20;
        if (slot == 40) return width / 2 + (player.getMainArm() == net.minecraft.world.entity.HumanoidArm.RIGHT ? -104 : 104);
        return width / 2f;
    }

    public static void drawHud(GuiGraphics g, int w, int h, float partial) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || mc.screen != null) return;
        Show show = SHOWS.get(mc.player.getId());
        if (show == null) return;
        var packet = show.packet;
        float age = show.ticks + partial;
        float lift = ease(age, 0, 16), back = ease(age, 47, 60);
        float travel = lift - back;
        float x = Mth.lerp(lift, slotX(packet.source(), w, mc.player), w * 0.5f);
        x = Mth.lerp(back, x, slotX(packet.destination(), w, mc.player));
        float y = Mth.lerp(travel, h - 11f, h * 0.46f) - Mth.sin(back * Mth.PI) * h * 0.09f;
        float scale = Mth.lerp(travel, 15, Math.min(h * 0.34f, 145f));
        int color = CardHelper.sleeveColor(packet.color());
        if (age >= 37 && age < 52) {
            g.drawCenteredString(mc.font, CardHelper.sleeveName(packet.color()) + "  •  PSA 5+",
                    w / 2, (int)(h * 0.46f + scale * 0.69f), 0xff000000 | color);
        }
        if (age >= 60) return;
        g.flush();
        CardRenderUtil.beginBrightGuiCard();
        PoseStack pose = g.pose();
        pose.pushPose();
        pose.translate(x, y, 210);
        pose.scale(scale, -scale, scale);
        draw(pose, g.bufferSource(), packet, age);
        g.bufferSource().endBatch();
        pose.popPose();
        CardRenderUtil.endBrightGuiCard();
    }

    @SubscribeEvent
    public static void renderWorld(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || SHOWS.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        Vec3 camera = event.getCamera().getPosition();
        var buffers = mc.renderBuffers().bufferSource();
        boolean rendered = false;
        for (Show show : SHOWS.values()) {
            Player owner = show.owner;
            if (owner == mc.player || owner.isInvisible() || owner.level() != mc.level || owner.distanceToSqr(camera) > 1024) continue;
            float age = show.ticks + event.getPartialTick();
            float travel = ease(age, 0, 16) - ease(age, 47, 60);
            if (travel <= 0) continue;
            Vec3 pos = owner.getPosition(event.getPartialTick()).subtract(camera)
                    .add(Vec3.directionFromRotation(0, owner.yBodyRot).scale(0.55 + travel * 0.5));
            PoseStack pose = event.getPoseStack();
            pose.pushPose();
            pose.translate(pos.x, pos.y + 1 + 0.88 * travel, pos.z);
            pose.mulPose(event.getCamera().rotation());
            float scale = travel * 0.8f;
            pose.scale(scale, scale, scale);
            draw(pose, buffers, show.packet, age);
            pose.popPose();
            rendered = true;
        }
        if (rendered) buffers.endBatch();
    }

    private static void draw(PoseStack pose, MultiBufferSource buffers, S2CSleeveShowPacket p, float age) {
        float lift = ease(age, 0, 16), open = ease(age, 9, 21), insert = ease(age, 21, 37);
        float seal = ease(age, 37, 46), back = ease(age, 47, 60);
        float gap = 0.57f * lift * (1 - insert);
        pose.mulPose(Axis.ZP.rotationDegrees(-22 * (1 - lift) + 16 * Mth.sin(back * Mth.PI)));
        pose.mulPose(Axis.YP.rotationDegrees(10 * Mth.sin(seal * Mth.PI) - 24 * back));
        pose.pushPose();
        pose.translate(0, gap, 0);
        pose.mulPose(Axis.YP.rotationDegrees(180 * (1 - lift)));
        CardRenderUtil.renderCard3D(pose, buffers, ModCards.get(p.cardId()), false, p.foil(), 0,
                FULL_BRIGHT, NO_OVERLAY, age / 20);
        pose.popPose();
        if (open <= 0) return;

        // Open pocket with a raised front lip. The card travels between the two sheets.
        pose.pushPose();
        pose.translate(0.86 * (1 - open), -gap - 0.3 * (1 - open), 0);
        pose.mulPose(Axis.ZP.rotationDegrees(-27 * (1 - open)));
        pose.scale(open, open, open);
        int rgb = CardHelper.sleeveColor(p.color());
        var glass = buffers.getBuffer(RenderType.entityTranslucent(CardRenderUtil.WHITE));
        strip(glass, pose, -.41f, -.54f, -.032f, .41f, .54f, rgb, 65);
        strip(glass, pose, -.41f, -.54f, .024f, .41f, .46f + seal * .08f, rgb, 18);
        strip(glass, pose, -.41f, -.54f, .028f, -.38f, .54f, rgb, 225);
        strip(glass, pose, .38f, -.54f, .028f, .41f, .54f, rgb, 225);
        strip(glass, pose, -.38f, -.54f, .028f, .38f, -.51f, rgb, 225);
        strip(glass, pose, -.38f, .444f + seal * .08f, .030f, .38f, .46f + seal * .08f, 0xffffff, 220);
        if (seal > 0 && seal < 1) {
            float y = .49f - seal * 1.02f;
            strip(glass, pose, -.38f, y, .034f, .38f, y + .036f, 0xffffff, 97);
            for (int i = 0; i < 10; i++) {
                float a = i * Mth.TWO_PI / 10, r = .55f + .31f * seal;
                float x = Mth.cos(a) * r, sy = Mth.sin(a) * r * 1.16f, s = .045f * Mth.sin(Mth.PI * seal);
                strip(glass, pose, x - s, sy - s / 4, .04f, x + s, sy + s / 4, rgb, 240);
                strip(glass, pose, x - s / 4, sy - s, .04f, x + s / 4, sy + s, 0xffffff, 225);
            }
        }
        pose.popPose();
    }

    private static void strip(VertexConsumer vc, PoseStack pose, float x1, float y1, float z, float x2, float y2, int rgb, int alpha) {
        CardRenderUtil.renderBox(vc, pose, x1, y1, z, x2, y2, z + .002f,
                rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, alpha, FULL_BRIGHT, NO_OVERLAY);
    }
}
