package com.fatgoats.tcg.client.render;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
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
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.zip.GZIPInputStream;

/**
 * GPU-cached loader and articulated vertex-skinned renderer for real high-detail
 * textured 3D summon meshes (.fgm.gz) exported directly from GLB models.
 * Features smooth per-card rigging (head/torso/arms/wings/cape), grounded idle
 * breathing, signature multi-stage attack motions, and custom 3D elemental VFX.
 */
public final class ExternalSummonModels {
    private static final Logger LOG = LoggerFactory.getLogger("FatGoats-GLB");
    private static final int MAGIC_FGM1 = 0x314D4746; // "FGM1" little-endian

    /** Cards that ship with a real GLB-exported textured 3D mesh. */
    private static final Set<String> REGISTERED = Set.of(
            "toaster_brave_knight",
            "yungdueler_new_kid",
            "aaron",
            "camila",
            "lord_toaster_bedroom_vigilante",
            "stealth_lee_clan",
            "jacob_the_celebrant",
            "donovan",
            "high_on_stealth",
            "jacob_block_survivor",
            "mikey_bear",
            "nickolas",
            "toaster",
            "toaster_paper_bag_vigilante",
            "yungdueler"
    );

    private static final class Entry {
        final ExternalSummonRig.Profile profile;
        final ExternalSummonRig.Weights weights;
        final VertexBuffer vbo;
        final ResourceLocation texture;
        final float[] vx, vy, vz, vu, vv;
        final float[] px, py, pz;
        final int[] vcol, indices;
        boolean filterSet;
        boolean hasPose;
        float lastTime, lastAttack, lastRecoil;
        boolean lastDefending;

        Entry(ExternalSummonRig.Profile profile, ExternalSummonRig.Weights weights,
              ResourceLocation texture,
              float[] vx, float[] vy, float[] vz, float[] vu, float[] vv,
              int[] vcol, int[] indices) {
            this.profile = profile;
            this.weights = weights;
            this.texture = texture;
            this.vx = vx;
            this.vy = vy;
            this.vz = vz;
            this.vu = vu;
            this.vv = vv;
            this.vcol = vcol;
            this.indices = indices;
            this.px = new float[vx.length];
            this.py = new float[vy.length];
            this.pz = new float[vz.length];
            this.vbo = new VertexBuffer(VertexBuffer.Usage.DYNAMIC);
        }

        void updatePoseIfNeeded(float time, float attack, float recoil, boolean defending) {
            boolean stateChanged = !hasPose
                    || defending != lastDefending
                    || Math.abs(attack - lastAttack) > 0.004f
                    || Math.abs(recoil - lastRecoil) > 0.01f;
            boolean timeChanged = Math.abs(time - lastTime) > 0.025f; // ~40 Hz smooth pose update shared across table + screens
            if (!stateChanged && !timeChanged) return;

            ExternalSummonRig.poseVertices(profile, weights, vx, vy, vz, px, py, pz, time, attack, recoil, defending);
            SHARED_BUILDER.begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_TEX_COLOR);
            for (int i = 0; i < indices.length; i++) {
                int k = indices[i];
                int rgb = vcol[k];
                SHARED_BUILDER.vertex(px[k], py[k], pz[k])
                        .uv(vu[k], vv[k])
                        .color((rgb >> 16) & 255, (rgb >> 8) & 255, rgb & 255, 255)
                        .endVertex();
            }
            BufferBuilder.RenderedBuffer rendered = SHARED_BUILDER.end();
            vbo.bind();
            vbo.upload(rendered);
            VertexBuffer.unbind();

            hasPose = true;
            lastTime = time;
            lastAttack = attack;
            lastRecoil = recoil;
            lastDefending = defending;
        }
    }

    private static final BufferBuilder SHARED_BUILDER = new BufferBuilder(1 << 21);
    private static final Map<String, Entry> CACHE = new HashMap<>();
    private static final Set<String> FAILED = new java.util.HashSet<>();

    private ExternalSummonModels() {}

    public static boolean has(String cardId) {
        return REGISTERED.contains(cardId) && !FAILED.contains(cardId);
    }

    /**
     * Renders the rigged, animated textured 3D mesh and signature attack VFX for {@code cardId}.
     * Returns {@code true} if rendered, or {@code false} to fall back to procedural rendering.
     */
    public static boolean render(String cardId, PoseStack pose,
                                 float time, float spawn, float attack, float recoil, boolean defending) {
        if (!has(cardId)) return false;

        Entry entry = CACHE.get(cardId);
        if (entry == null) {
            entry = load(cardId);
            if (entry == null) {
                FAILED.add(cardId);
                return false;
            }
            CACHE.put(cardId, entry);
        }

        // Update smooth articulated vertex skinning once per frame (reused across table & video walls).
        entry.updatePoseIfNeeded(time, attack, recoil, defending);

        ExternalSummonRig.Profile p = entry.profile;
        float e = ExternalSummonRig.ease(spawn);
        float vanish = 1f - e;
        float wind = (float) Math.sin(Math.PI * Math.min(1.0, attack / 0.31));
        float strike = ExternalSummonRig.ease((attack - 0.16f) / 0.24f)
                * (1f - ExternalSummonRig.ease((attack - 0.49f) / 0.50f));
        float hit = Math.min(1f, Math.max(0f, recoil));
        float guard = defending ? 1f : 0f;

        boolean flyer = p.archetype == ExternalSummonRig.Archetype.FLYER;
        boolean seated = p.archetype == ExternalSummonRig.Archetype.SEATED;
        float hoverY = flyer ? (0.14f + (float) Math.sin(time * 2.8f) * 0.08f + strike * 0.10f) : 0f;
        float bob = (flyer || seated) ? 0f : (float) Math.sin(time * p.breathSpeed) * 0.012f;
        float sway = seated ? 0f : (float) Math.sin(time * (p.breathSpeed * 0.6f)) * (flyer ? 3.5f : 1.8f);
        float spawnJump = (float) Math.sin(Math.PI * e) * 0.14f;
        float scale = 0.04f + 0.96f * e;
        float landing = (float) Math.sin(Math.PI * e) * vanish;

        pose.pushPose();
        // Root world choreography: spawn arc, flight bob, lunge dash, recoil knockback, guard brace.
        pose.translate(
                flyer ? (float) Math.sin(time * 1.4f) * 0.08f : 0.0,
                spawnJump + (hoverY + bob) * e - guard * (seated ? 0.02f : 0.055f),
                strike * p.lungeDist - wind * (seated ? 0.04f : 0.12f) - hit * (seated ? 0.06f : 0.16f));
        pose.mulPose(Axis.YP.rotationDegrees(
                sway * e + (seated ? 0f : strike * (p.slashYaw * 0.45f) - wind * (p.slashYaw * 0.35f))));
        pose.mulPose(Axis.XP.rotationDegrees(
                (seated ? strike * 4f - hit * 6f : strike * (p.bodyPitch * 0.55f) - wind * 6f - hit * 16f - guard * 5f)));
        pose.mulPose(Axis.ZP.rotationDegrees(
                hit * (seated ? 3f : 8f) + (flyer ? (float) Math.cos(time * 1.4f) * 5.0f : sway * 0.35f * e)));
        pose.scale(
                scale * (1f - 0.16f * landing),
                scale * (1f + 0.28f * landing),
                scale * (1f - 0.16f * landing));

        // Crisp impact / strike tint without darkening PBR colors.
        float rTint = 1.0f, gTint = 1.0f, bTint = 1.0f;
        if (hit > 0.01f) {
            gTint = 1.0f - 0.45f * hit;
            bTint = 1.0f - 0.45f * hit;
        } else if (strike > 0.01f) {
            rTint = Math.min(1.18f, 1.0f + 0.16f * strike);
            gTint = Math.min(1.08f, 1.0f + 0.08f * strike);
            bTint = Math.min(1.06f, 1.0f + 0.04f * strike);
        }

        Minecraft mc = Minecraft.getInstance();
        AbstractTexture tex = mc.getTextureManager().getTexture(entry.texture);
        if (!entry.filterSet && tex != null) {
            tex.bind();
            tex.setFilter(true, false);
            entry.filterSet = true;
        }

        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, entry.texture);
        RenderSystem.setShaderColor(rTint, gTint, bTint, 1.0f);

        Matrix4f modelView = new Matrix4f(RenderSystem.getModelViewMatrix()).mul(pose.last().pose());
        entry.vbo.bind();
        entry.vbo.drawWithShader(modelView, RenderSystem.getProjectionMatrix(), GameRenderer.getPositionTexColorShader());
        VertexBuffer.unbind();

        // Restore clean render state before VFX overlay.
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();

        // Render signature elemental idle motes and multi-stage attack VFX.
        ExternalSummonVfx.render(pose, p, time, spawn, attack);

        pose.popPose();
        return true;
    }

    private static Entry load(String cardId) {
        ResourceLocation meshLoc = new ResourceLocation("fatgoats", "summon/" + cardId + ".fgm.gz");
        ResourceLocation texLoc = new ResourceLocation("fatgoats", "textures/summon/" + cardId + ".png");
        try {
            InputStream raw = null;
            var res = Minecraft.getInstance().getResourceManager().getResource(meshLoc);
            if (res.isPresent()) {
                raw = res.get().open();
            } else {
                raw = ExternalSummonModels.class.getResourceAsStream("/assets/fatgoats/summon/" + cardId + ".fgm.gz");
            }
            if (raw == null) {
                LOG.warn("Missing external summon mesh: {}", meshLoc);
                return null;
            }
            byte[] bytes;
            try (InputStream in = new GZIPInputStream(new BufferedInputStream(raw))) {
                bytes = in.readAllBytes();
            }
            ByteBuffer bb = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN);
            int magic = bb.getInt();
            if (magic != MAGIC_FGM1) {
                LOG.error("Invalid FGM magic in {}: 0x{}", meshLoc, Integer.toHexString(magic));
                return null;
            }
            int vertCount = bb.getInt();
            int triCount = bb.getInt();
            if (vertCount <= 0 || triCount <= 0 || vertCount > 500_000 || triCount > 500_000) {
                LOG.error("Suspicious FGM counts in {}: verts={}, tris={}", meshLoc, vertCount, triCount);
                return null;
            }

            float[] vx = new float[vertCount];
            float[] vy = new float[vertCount];
            float[] vz = new float[vertCount];
            int[] vcol = new int[vertCount];
            float[] vu = new float[vertCount];
            float[] vv = new float[vertCount];

            for (int i = 0; i < vertCount; i++) {
                vx[i] = bb.getFloat();
                vy[i] = bb.getFloat();
                vz[i] = bb.getFloat();
                float nx = bb.getFloat();
                float ny = bb.getFloat();
                float nz = bb.getFloat();
                vu[i] = bb.getFloat();
                vv[i] = bb.getFloat();

                float sun = Math.max(-1f, Math.min(1f, ny * 0.62f - nx * 0.34f + nz * 0.68f));
                float shade = 0.78f + 0.24f * (sun * 0.5f + 0.5f);
                float rim = Math.max(0f, 1f - Math.abs(nz)) * 0.08f;
                int cr = Math.min(255, Math.round((shade + rim) * 255f));
                int cg = Math.min(255, Math.round((shade + rim * 0.96f) * 255f));
                int cb = Math.min(255, Math.round((shade + rim * 1.04f + Math.max(0f, -sun) * 0.04f) * 255f));
                vcol[i] = (cr << 16) | (cg << 8) | cb;
            }

            int idxCount = triCount * 3;
            int[] indices = new int[idxCount];
            for (int i = 0; i < idxCount; i++) {
                indices[i] = bb.getInt();
            }

            ExternalSummonRig.Profile profile = ExternalSummonRig.profileFor(cardId);
            ExternalSummonRig.Weights weights = new ExternalSummonRig.Weights(profile, vx, vy, vz);
            LOG.info("Loaded rigged GLB summon '{}': {} verts, {} tris ({}, {})",
                    cardId, vertCount, triCount, profile.archetype, profile.move);
            return new Entry(profile, weights, texLoc, vx, vy, vz, vu, vv, vcol, indices);
        } catch (IOException | RuntimeException ex) {
            LOG.error("Failed to load external summon mesh '{}'", cardId, ex);
            return null;
        }
    }
}
