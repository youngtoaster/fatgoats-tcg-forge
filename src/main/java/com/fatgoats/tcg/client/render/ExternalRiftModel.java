package com.fatgoats.tcg.client.render;

import com.fatgoats.tcg.data.FlightSequence;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.zip.GZIPInputStream;

/**
 * Renders the real textured GLB cosmic portal card & clawed demon hand
 * ({@code summon_rift.fgm.gz} + {@code summon_rift.png}) with animated hand reach,
 * claw grasp curl, pulsing vortex cone, and blazing magenta/cyan/gold flames
 * wrapping the trading card edges as it tears open the dimensional rift.
 */
public final class ExternalRiftModel {
    private static final Logger LOG = LoggerFactory.getLogger("FatGoats-Rift");
    private static final int MAGIC_FGM1 = 0x314D4746;
    private static final ResourceLocation MESH_LOC = new ResourceLocation("fatgoats", "summon/summon_rift.fgm.gz");
    private static final ResourceLocation TEX_LOC = new ResourceLocation("fatgoats", "textures/summon/summon_rift.png");

    // Palette extracted directly from the portal hand GLB texture.
    private static final int FIRE_MAGENTA = 0xFF2896;
    private static final int FIRE_CRIMSON = 0xFF3E4A;
    private static final int FIRE_GOLD    = 0xFFCC44;
    private static final int FIRE_CYAN    = 0x3CE8FF;

    private static boolean loadAttempted, failed, filterSet;
    private static float[] vx, vy, vz, vu, vv, px, py, pz;
    private static int[] vcol, indices;
    private static BufferBuilder sharedBuilder;
    private static VertexBuffer vbo;

    private ExternalRiftModel() {}

    /**
     * Renders the fiery burning-card aura and (when opening > 0) the real 3D portal & hand.
     * Caller's {@code pose} must be positioned at the card center facing the viewer (+Z),
     * already scaled to the card's world scale ({@code .51f + .97f * lift}).
     *
     * @return {@code true} if the GLB portal rendered successfully.
     */
    public static boolean render(PoseStack pose, float time, boolean returning, float age, int side) {
        if (!ensureLoaded()) return false;

        float open = FlightSequence.opening(returning, age);
        // Fire ignites slightly before the portal fully opens and fades smoothly after it closes.
        float fireIntensity = FlightSequence.ease(age, 5f, returning ? 16f : 15f)
                * (1f - FlightSequence.ease(age, returning ? 34f : 26f, returning ? 44f : 38f));

        if (open <= 0.002f && fireIntensity <= 0.002f) return true;

        // 1. Render blazing magenta/cyan/gold portal flames around the card perimeter!
        if (fireIntensity > 0.005f) {
            renderCardFire(pose, time, fireIntensity);
        }

        if (open <= 0.002f) return true;

        // 2. Smoothly animate the 3D portal frame, bulging vortex cone, and reaching clawed hand!
        float handExtend = returning
                ? (float) FlightSequence.reach(age)
                : (float) (0.28 + 0.42 * FlightSequence.ease(age, 12f, 22f)) * open;
        float clawClose = returning ? FlightSequence.grasp(age) : 0.15f * open;
        float pulse = 1.0f + (float) Math.sin(time * 7.5f) * 0.055f;

        for (int i = 0; i < vx.length; i++) {
            float x = vx[i], y = vy[i], z = vz[i];
            if (z > 0.02f) {
                // Clawed hand extends straight out toward +Z and curls claws inward when grabbing!
                float handW = smooth(0.02f, 0.14f, z);
                float tipW = smooth(0.24f, 0.48f, z);
                float extZ = z * (0.22f + 1.15f * handExtend);
                // Curl fingertips inward toward center grip on recall grab + menacing idle twitch.
                float twitch = (float) Math.sin(time * 6.5f + y * 5.0f + x * 4.0f) * 0.018f * handW;
                float curl = clawClose * 0.24f * tipW;
                px[i] = x * (1.0f - curl * 0.65f) + twitch;
                py[i] = y * (1.0f - curl * 0.55f) + (float) Math.cos(time * 5.0f + x * 3.0f) * 0.014f * handW;
                pz[i] = extZ - curl * 0.18f;
            } else if (z < -0.02f) {
                // Cosmic vortex cone bulges & pulses softly out the back.
                px[i] = x;
                py[i] = y;
                pz[i] = z * (0.35f + 0.85f * open) * pulse;
            } else {
                // Ornate burning card frame stays flush on the card face.
                px[i] = x;
                py[i] = y;
                pz[i] = z;
            }
        }

        sharedBuilder.begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_TEX_COLOR);
        for (int i = 0; i < indices.length; i++) {
            int k = indices[i];
            int rgb = vcol[k];
            sharedBuilder.vertex(px[k], py[k], pz[k])
                    .uv(vu[k], vv[k])
                    .color((rgb >> 16) & 255, (rgb >> 8) & 255, rgb & 255, 255)
                    .endVertex();
        }
        BufferBuilder.RenderedBuffer rendered = sharedBuilder.end();
        vbo.bind();
        vbo.upload(rendered);
        VertexBuffer.unbind();

        Minecraft mc = Minecraft.getInstance();
        AbstractTexture tex = mc.getTextureManager().getTexture(TEX_LOC);
        if (!filterSet && tex != null) {
            tex.bind();
            tex.setFilter(true, false);
            filterSet = true;
        }

        pose.pushPose();
        // Match card height (1.00) & slight mirror for left-hand casts; smoothly pop open!
        float frameScale = 0.88f + 0.18f * open;
        pose.scale(frameScale * (side < 0 ? -1.06f : 1.06f), frameScale * 1.02f, frameScale);
        pose.translate(0.0, 0.0, 0.022);

        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, TEX_LOC);
        RenderSystem.setShaderColor(1.06f, 1.02f, 1.06f, Math.min(1.0f, 0.35f + 0.65f * open));

        Matrix4f mv = new Matrix4f(RenderSystem.getModelViewMatrix()).mul(pose.last().pose());
        vbo.bind();
        vbo.drawWithShader(mv, RenderSystem.getProjectionMatrix(), GameRenderer.getPositionTexColorShader());
        VertexBuffer.unbind();

        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
        pose.popPose();
        return true;
    }

    /** Draws flickering magenta, crimson, cyan & gold flame tongues licking around all 4 card edges. */
    private static void renderCardFire(PoseStack pose, float time, float intensity) {
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);

        Matrix4f m = pose.last().pose();
        BufferBuilder b = Tesselator.getInstance().getBuilder();
        b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);

        // Card half-extents match CardRenderUtil (0.75 x 1.0 -> hw=0.38, hh=0.51).
        float hw = 0.385f, hh = 0.515f;
        int alpha = Math.min(255, Math.round(intensity * 230f));

        // Glowing rim border wrapping the card like it's superheating before tearing open.
        glowBorder(b, m, hw, hh, 0.045f + 0.025f * intensity, FIRE_MAGENTA, alpha);
        glowBorder(b, m, hw + 0.015f, hh + 0.015f, 0.025f, FIRE_CYAN, Math.round(alpha * 0.72f));

        // Flickering fire tongues rising off all 4 edges!
        int sideFlames = 7;
        for (int i = 0; i < sideFlames; i++) {
            float u = -1f + 2f * (i / (float) (sideFlames - 1));
            float flicker = 0.75f + 0.45f * (float) Math.sin(time * 13f + i * 2.1f);
            float fh = (0.14f + 0.08f * flicker) * intensity;
            int col = (i % 3 == 0) ? FIRE_GOLD : (i % 2 == 0) ? FIRE_MAGENTA : FIRE_CRIMSON;
            // Top & Bottom flames
            flame(b, m, u * hw, hh, 0.015f, 0.06f, fh, col, alpha);
            flame(b, m, u * hw, -hh, 0.015f, 0.055f, -fh * 0.65f, i % 2 == 0 ? FIRE_MAGENTA : FIRE_CYAN, Math.round(alpha * 0.85f));
            // Left & Right side licking flames
            float fv = -0.92f + 1.84f * (i / (float) (sideFlames - 1));
            float fw = (0.11f + 0.06f * flicker) * intensity;
            sideFlame(b, m, -hw, fv * hh, 0.018f, -fw, 0.065f, i % 2 == 0 ? FIRE_MAGENTA : FIRE_GOLD, alpha);
            sideFlame(b, m, hw, fv * hh, 0.018f, fw, 0.065f, i % 2 == 0 ? FIRE_CYAN : FIRE_MAGENTA, alpha);
        }

        // Rising burning embers around the card.
        for (int i = 0; i < 10; i++) {
            float p = (time * 0.9f + i * 0.13f) % 1.0f;
            float ang = i * 2.3999f + time * 1.1f;
            float ex = (float) Math.cos(ang) * (0.42f + p * 0.25f);
            float ey = -0.5f + p * 1.35f;
            float ez = 0.04f + (float) Math.sin(ang) * 0.12f;
            float sz = (0.032f * (1f - p * 0.7f)) * intensity;
            int col = (i % 3 == 0) ? FIRE_CYAN : (i % 2 == 0) ? FIRE_GOLD : FIRE_MAGENTA;
            int ea = Math.round(alpha * (1f - p));
            diamond(b, m, ex, ey, ez, sz, col, ea);
        }

        Tesselator.getInstance().end();
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }

    private static void glowBorder(BufferBuilder b, Matrix4f m, float hw, float hh, float w, int rgb, int a) {
        int r = (rgb >> 16) & 255, g = (rgb >> 8) & 255, bl = rgb & 255;
        // Top, Bottom, Left, Right strips
        b.vertex(m, -hw - w, hh + w, 0.012f).color(r, g, bl, 0).endVertex();
        b.vertex(m, -hw, hh, 0.012f).color(r, g, bl, a).endVertex();
        b.vertex(m, hw, hh, 0.012f).color(r, g, bl, a).endVertex();
        b.vertex(m, hw + w, hh + w, 0.012f).color(r, g, bl, 0).endVertex();

        b.vertex(m, -hw, -hh, 0.012f).color(r, g, bl, a).endVertex();
        b.vertex(m, -hw - w, -hh - w, 0.012f).color(r, g, bl, 0).endVertex();
        b.vertex(m, hw + w, -hh - w, 0.012f).color(r, g, bl, 0).endVertex();
        b.vertex(m, hw, -hh, 0.012f).color(r, g, bl, a).endVertex();

        b.vertex(m, -hw - w, hh + w, 0.012f).color(r, g, bl, 0).endVertex();
        b.vertex(m, -hw - w, -hh - w, 0.012f).color(r, g, bl, 0).endVertex();
        b.vertex(m, -hw, -hh, 0.012f).color(r, g, bl, a).endVertex();
        b.vertex(m, -hw, hh, 0.012f).color(r, g, bl, a).endVertex();

        b.vertex(m, hw, hh, 0.012f).color(r, g, bl, a).endVertex();
        b.vertex(m, hw, -hh, 0.012f).color(r, g, bl, a).endVertex();
        b.vertex(m, hw + w, -hh - w, 0.012f).color(r, g, bl, 0).endVertex();
        b.vertex(m, hw + w, hh + w, 0.012f).color(r, g, bl, 0).endVertex();
    }

    private static void flame(BufferBuilder b, Matrix4f m, float x, float y, float z, float w, float h, int rgb, int a) {
        int r = (rgb >> 16) & 255, g = (rgb >> 8) & 255, bl = rgb & 255;
        b.vertex(m, x - w, y, z).color(r, g, bl, a).endVertex();
        b.vertex(m, x + w, y, z).color(r, g, bl, a).endVertex();
        b.vertex(m, x + w * 0.25f, y + h, z + 0.01f).color(r, g, bl, 0).endVertex();
        b.vertex(m, x - w * 0.25f, y + h, z + 0.01f).color(r, g, bl, 0).endVertex();
    }

    private static void sideFlame(BufferBuilder b, Matrix4f m, float x, float y, float z, float w, float h, int rgb, int a) {
        int r = (rgb >> 16) & 255, g = (rgb >> 8) & 255, bl = rgb & 255;
        b.vertex(m, x, y - h, z).color(r, g, bl, a).endVertex();
        b.vertex(m, x, y + h, z).color(r, g, bl, a).endVertex();
        b.vertex(m, x + w, y + h * 0.35f + Math.abs(w) * 0.3f, z + 0.01f).color(r, g, bl, 0).endVertex();
        b.vertex(m, x + w, y - h * 0.25f + Math.abs(w) * 0.3f, z + 0.01f).color(r, g, bl, 0).endVertex();
    }

    private static void diamond(BufferBuilder b, Matrix4f m, float x, float y, float z, float s, int rgb, int a) {
        int r = (rgb >> 16) & 255, g = (rgb >> 8) & 255, bl = rgb & 255;
        b.vertex(m, x, y + s, z).color(r, g, bl, a).endVertex();
        b.vertex(m, x - s, y, z).color(r, g, bl, a).endVertex();
        b.vertex(m, x, y - s, z).color(r, g, bl, a).endVertex();
        b.vertex(m, x + s, y, z).color(r, g, bl, a).endVertex();
    }

    private static boolean ensureLoaded() {
        if (loadAttempted) return !failed;
        loadAttempted = true;
        try {
            InputStream raw = null;
            var res = Minecraft.getInstance().getResourceManager().getResource(MESH_LOC);
            if (res.isPresent()) {
                raw = res.get().open();
            } else {
                raw = ExternalRiftModel.class.getResourceAsStream("/assets/fatgoats/summon/summon_rift.fgm.gz");
            }
            if (raw == null) {
                LOG.warn("Missing summon_rift.fgm.gz");
                failed = true;
                return false;
            }
            byte[] bytes;
            try (InputStream in = new GZIPInputStream(new BufferedInputStream(raw))) {
                bytes = in.readAllBytes();
            }
            ByteBuffer bb = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN);
            if (bb.getInt() != MAGIC_FGM1) {
                LOG.error("Invalid FGM magic in summon_rift.fgm.gz");
                failed = true;
                return false;
            }
            int vertCount = bb.getInt();
            int triCount = bb.getInt();
            vx = new float[vertCount];
            vy = new float[vertCount];
            vz = new float[vertCount];
            vu = new float[vertCount];
            vv = new float[vertCount];
            px = new float[vertCount];
            py = new float[vertCount];
            pz = new float[vertCount];
            vcol = new int[vertCount];
            for (int i = 0; i < vertCount; i++) {
                vx[i] = bb.getFloat();
                vy[i] = bb.getFloat();
                vz[i] = bb.getFloat();
                float nx = bb.getFloat(), ny = bb.getFloat(), nz = bb.getFloat();
                vu[i] = bb.getFloat();
                vv[i] = bb.getFloat();
                float sun = Math.max(-1f, Math.min(1f, ny * 0.50f - nx * 0.25f + nz * 0.78f));
                float shade = 0.88f + 0.20f * (sun * 0.5f + 0.5f);
                int c = Math.min(255, Math.round(shade * 255f));
                vcol[i] = (c << 16) | (c << 8) | c;
            }
            indices = new int[triCount * 3];
            for (int i = 0; i < indices.length; i++) indices[i] = bb.getInt();
            sharedBuilder = new BufferBuilder(Math.max(1 << 18, indices.length * 32));
            vbo = new VertexBuffer(VertexBuffer.Usage.DYNAMIC);
            LOG.info("Loaded real GLB summon portal & hand: {} verts, {} tris", vertCount, triCount);
            return true;
        } catch (IOException | RuntimeException ex) {
            LOG.error("Failed to load summon_rift.fgm.gz", ex);
            failed = true;
            return false;
        }
    }

    private static float smooth(float e0, float e1, float x) {
        float t = Math.max(0f, Math.min(1f, (x - e0) / (e1 - e0)));
        return t * t * (3f - 2f * t);
    }
}
