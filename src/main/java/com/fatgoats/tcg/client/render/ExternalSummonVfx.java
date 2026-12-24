package com.fatgoats.tcg.client.render;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import org.joml.Matrix4f;

/**
 * Lightweight 3D elemental idle aura and signature attack VFX renderer for all
 * real GLB summon models (slash arcs, shockwave rings, fire bursts, wind blades,
 * muzzle flash, flying cards, musical sparks, energy shards).
 */
final class ExternalSummonVfx {
    private ExternalSummonVfx() {}

    static void render(PoseStack pose, ExternalSummonRig.Profile p, float time, float spawn, float attack) {
        float e = ExternalSummonRig.ease(spawn);
        boolean attacking = attack > 0.05f && attack < 0.99f;

        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(net.minecraft.client.renderer.GameRenderer::getPositionColorShader);

        Matrix4f m = pose.last().pose();
        BufferBuilder buf = Tesselator.getInstance().getBuilder();
        buf.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);

        // 1. Subtle signature idle aura motes (always alive, scaled by spawn).
        int moteCount = 6;
        for (int i = 0; i < moteCount; i++) {
            float a = time * (1.2f + (i % 3) * 0.25f) + i * 1.0472f;
            float r = (p.archetype == ExternalSummonRig.Archetype.SEATED ? 0.72f : 0.56f)
                    + (float) Math.sin(time * 1.7f + i) * 0.08f;
            float y = 0.22f + ((time * 0.28f + i * 0.19f) % 1.0f) * (p.headBaseY + 0.18f);
            float sz = (0.026f + 0.012f * (float) Math.sin(time * 4f + i * 2f)) * e;
            int col = (i % 2 == 0) ? p.colorA : p.colorB;
            diamond(buf, m, (float) Math.cos(a) * r, y, (float) Math.sin(a) * r * 0.7f, sz, col, 175);
        }

        // 2. Signature multi-stage attack VFX!
        if (attacking) {
            float prog = ExternalSummonRig.ease((attack - 0.14f) / 0.62f);
            float fade = (float) Math.sin(Math.PI * Math.min(1f, Math.max(0f, (attack - 0.10f) / 0.85f)));
            float zHit = 0.22f + prog * 1.28f;
            int alpha = Math.min(255, Math.round(fade * 235f));

            switch (p.move) {
                case FLAME_SLASH -> {
                    // Wide diagonal molten flame slash arc + trailing sparks!
                    slashArc(buf, m, 0f, 0.76f, zHit, 0.62f + prog * 0.28f, 0.13f, -38f, p.colorA, p.colorB, alpha);
                    for (int i = 0; i < 10; i++) {
                        float t = i / 9f;
                        float ang = (float) ((-1.15f + t * 2.3f));
                        float rad = 0.56f + prog * 0.36f + (float) Math.sin(time * 16f + i) * 0.06f;
                        diamond(buf, m, (float) Math.sin(ang) * rad, 0.76f + (float) Math.cos(ang) * rad * 0.5f, zHit + 0.06f, 0.048f * fade, i % 2 == 0 ? p.colorB : p.colorA, alpha);
                    }
                }
                case MAGMA_PUNCH, WIND_SPIN -> {
                    // Explosive shockwave ring + jagged impact rays + energy burst!
                    ring(buf, m, 0f, 0.74f, zHit, 0.16f + prog * 0.62f, 0.08f, p.colorA, alpha);
                    ring(buf, m, 0f, 0.74f, zHit - 0.08f, 0.10f + prog * 0.44f, 0.05f, p.colorB, alpha);
                    int rays = p.move == ExternalSummonRig.MoveStyle.WIND_SPIN ? 8 : 6;
                    for (int i = 0; i < rays; i++) {
                        float a = i * (float) (Math.PI * 2 / rays) + time * 9f;
                        float r0 = 0.14f + prog * 0.24f, r1 = r0 + 0.30f * fade;
                        beam(buf, m,
                                (float) Math.cos(a) * r0, 0.74f + (float) Math.sin(a) * r0, zHit,
                                (float) Math.cos(a) * r1, 0.74f + (float) Math.sin(a) * r1, zHit + 0.06f,
                                0.045f * fade, i % 2 == 0 ? p.colorB : p.colorA, alpha);
                    }
                }
                case RAINBOW_DIVE -> {
                    // Sweeping prism rings + sparkling rainbow stars!
                    int[] rainbow = {0xFF4E88, 0xFFB830, 0x52EE7E, 0x48CFFF, 0xB862FF};
                    for (int k = 0; k < 5; k++) {
                        ring(buf, m, 0f, 0.78f, zHit - k * 0.12f, 0.18f + prog * (0.48f - k * 0.05f), 0.042f, rainbow[k], alpha);
                    }
                    for (int i = 0; i < 8; i++) {
                        float a = time * 6f + i * 0.785f;
                        diamond(buf, m, (float) Math.cos(a) * (0.35f + prog * 0.30f), 0.78f + (float) Math.sin(a) * 0.32f, zHit + 0.05f, 0.048f * fade, rainbow[i % 5], alpha);
                    }
                }
                case SHOTGUN_BLAST -> {
                    // Crisp bright muzzle flash cone + flying fiery pellet streaks!
                    float mz = 0.48f + prog * 0.12f;
                    if (attack < 0.55f) {
                        float mFade = (float) Math.sin(Math.PI * Math.min(1f, (attack - 0.12f) / 0.42f));
                        diamond(buf, m, 0.08f, 0.80f, mz, 0.22f * mFade, 0xFFF2B0, Math.round(mFade * 255));
                        diamond(buf, m, 0.08f, 0.80f, mz + 0.05f, 0.14f * mFade, 0xFF8820, Math.round(mFade * 240));
                    }
                    for (int i = 0; i < 7; i++) {
                        float spreadX = ((i % 3) - 1) * 0.18f * prog;
                        float spreadY = ((i / 3) - 1) * 0.12f * prog;
                        beam(buf, m, 0.08f + spreadX * 0.4f, 0.80f + spreadY * 0.4f, mz + prog * 0.8f,
                                0.08f + spreadX, 0.80f + spreadY, mz + prog * 1.35f,
                                0.022f * fade, i % 2 == 0 ? 0xFFF2B0 : 0xFF9024, alpha);
                    }
                }
                case DUEL_BOLT, DUEL_BURST -> {
                    // Shooting glowing holographic card fan + energy pulse!
                    ring(buf, m, 0f, 0.72f, zHit, 0.16f + prog * 0.52f, 0.055f, p.colorA, alpha);
                    for (int i = -2; i <= 2; i++) {
                        float cx = i * (0.14f + prog * 0.16f);
                        float cy = 0.76f + (float) Math.sin(time * 8f + i) * 0.08f + (2 - Math.abs(i)) * 0.05f;
                        float cz = 0.35f + prog * 1.05f - Math.abs(i) * 0.06f;
                        cardQuad(buf, m, cx, cy, cz, 0.09f, 0.13f, p.colorA, p.colorB, alpha);
                    }
                }
                case BLOCK_SLAM -> {
                    // Flying cube shards + heavy diamond shockwave ring on the ground!
                    ring(buf, m, 0f, 0.08f, zHit * 0.7f, 0.20f + prog * 0.75f, 0.075f, p.colorA, alpha);
                    for (int i = 0; i < 8; i++) {
                        float a = i * 0.785f + 0.4f;
                        float r = 0.15f + prog * 0.58f;
                        float y = 0.15f + (float) Math.sin(prog * Math.PI) * (0.45f + (i % 2) * 0.25f);
                        diamond(buf, m, (float) Math.cos(a) * r, y, zHit * 0.65f + (float) Math.sin(a) * r * 0.5f, 0.055f, i % 2 == 0 ? p.colorA : p.colorB, alpha);
                    }
                }
                default -> {
                    // Radiant expanding arcane rings + spiraling elemental orb burst!
                    ring(buf, m, 0f, 0.72f, zHit, 0.15f + prog * 0.55f, 0.062f, p.colorA, alpha);
                    ring(buf, m, 0f, 0.72f, zHit - 0.12f, 0.10f + prog * 0.38f, 0.042f, p.colorB, alpha);
                    for (int i = 0; i < 8; i++) {
                        float a = time * 5.5f + i * 0.785f;
                        float rad = 0.24f + prog * 0.35f;
                        diamond(buf, m, (float) Math.cos(a) * rad, 0.72f + (float) Math.sin(a) * rad * 0.7f, zHit, 0.045f * fade, i % 2 == 0 ? p.colorB : p.colorA, alpha);
                    }
                }
            }
        }

        Tesselator.getInstance().end();
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }

    private static void diamond(BufferBuilder b, Matrix4f m, float x, float y, float z, float s, int rgb, int a) {
        int r = (rgb >> 16) & 255, g = (rgb >> 8) & 255, bl = rgb & 255;
        b.vertex(m, x, y + s, z).color(r, g, bl, a).endVertex();
        b.vertex(m, x - s, y, z).color(r, g, bl, a).endVertex();
        b.vertex(m, x, y - s, z).color(r, g, bl, a).endVertex();
        b.vertex(m, x + s, y, z).color(r, g, bl, a).endVertex();
        b.vertex(m, x, y + s, z).color(r, g, bl, a).endVertex();
        b.vertex(m, x, y, z - s).color(r, g, bl, a).endVertex();
        b.vertex(m, x, y - s, z).color(r, g, bl, a).endVertex();
        b.vertex(m, x, y, z + s).color(r, g, bl, a).endVertex();
    }

    private static void cardQuad(BufferBuilder b, Matrix4f m, float x, float y, float z, float w, float h, int border, int inner, int a) {
        int r1 = (border >> 16) & 255, g1 = (border >> 8) & 255, b1 = border & 255;
        b.vertex(m, x - w, y + h, z).color(r1, g1, b1, a).endVertex();
        b.vertex(m, x - w, y - h, z).color(r1, g1, b1, a).endVertex();
        b.vertex(m, x + w, y - h, z).color(r1, g1, b1, a).endVertex();
        b.vertex(m, x + w, y + h, z).color(r1, g1, b1, a).endVertex();
        int r2 = (inner >> 16) & 255, g2 = (inner >> 8) & 255, b2 = inner & 255;
        float iw = w * 0.72f, ih = h * 0.78f;
        b.vertex(m, x - iw, y + ih, z + 0.008f).color(r2, g2, b2, a).endVertex();
        b.vertex(m, x - iw, y - ih, z + 0.008f).color(r2, g2, b2, a).endVertex();
        b.vertex(m, x + iw, y - ih, z + 0.008f).color(r2, g2, b2, a).endVertex();
        b.vertex(m, x + iw, y + ih, z + 0.008f).color(r2, g2, b2, a).endVertex();
    }

    private static void beam(BufferBuilder b, Matrix4f m, float x0, float y0, float z0, float x1, float y1, float z1, float w, int rgb, int a) {
        int r = (rgb >> 16) & 255, g = (rgb >> 8) & 255, bl = rgb & 255;
        float dx = x1 - x0, dy = y1 - y0, len = (float) Math.sqrt(dx * dx + dy * dy);
        float px = len > 0.0001f ? -dy / len * w : w;
        float py = len > 0.0001f ? dx / len * w : 0f;
        b.vertex(m, x0 - px, y0 - py, z0).color(r, g, bl, a).endVertex();
        b.vertex(m, x0 + px, y0 + py, z0).color(r, g, bl, a).endVertex();
        b.vertex(m, x1 + px, y1 + py, z1).color(r, g, bl, a).endVertex();
        b.vertex(m, x1 - px, y1 - py, z1).color(r, g, bl, a).endVertex();
    }

    private static void ring(BufferBuilder b, Matrix4f m, float cx, float cy, float cz, float rad, float thick, int rgb, int a) {
        int segs = 20;
        int r = (rgb >> 16) & 255, g = (rgb >> 8) & 255, bl = rgb & 255;
        float inner = Math.max(0.01f, rad - thick), outer = rad + thick;
        for (int i = 0; i < segs; i++) {
            double a0 = i * Math.PI * 2 / segs, a1 = (i + 1) * Math.PI * 2 / segs;
            float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0);
            float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
            b.vertex(m, cx + c0 * inner, cy + s0 * inner, cz).color(r, g, bl, a).endVertex();
            b.vertex(m, cx + c0 * outer, cy + s0 * outer, cz).color(r, g, bl, Math.round(a * 0.65f)).endVertex();
            b.vertex(m, cx + c1 * outer, cy + s1 * outer, cz).color(r, g, bl, Math.round(a * 0.65f)).endVertex();
            b.vertex(m, cx + c1 * inner, cy + s1 * inner, cz).color(r, g, bl, a).endVertex();
        }
    }

    private static void slashArc(BufferBuilder b, Matrix4f m, float cx, float cy, float cz, float rad, float thick, float tiltDeg, int colA, int colB, int a) {
        int segs = 14;
        float tr = (float) Math.toRadians(tiltDeg), ct = (float) Math.cos(tr), st = (float) Math.sin(tr);
        int r1 = (colA >> 16) & 255, g1 = (colA >> 8) & 255, b1 = colA & 255;
        int r2 = (colB >> 16) & 255, g2 = (colB >> 8) & 255, b2 = colB & 255;
        for (int i = 0; i < segs; i++) {
            float u0 = -1.25f + (i / (float) segs) * 2.5f;
            float u1 = -1.25f + ((i + 1) / (float) segs) * 2.5f;
            float taper0 = (float) Math.sin(i / (float) segs * Math.PI);
            float taper1 = (float) Math.sin((i + 1) / (float) segs * Math.PI);
            float x0i = (float) Math.sin(u0) * (rad - thick * taper0), y0i = (float) Math.cos(u0) * rad * 0.45f;
            float x0o = (float) Math.sin(u0) * (rad + thick * taper0), y0o = y0i + thick * taper0 * 0.5f;
            float x1i = (float) Math.sin(u1) * (rad - thick * taper1), y1i = (float) Math.cos(u1) * rad * 0.45f;
            float x1o = (float) Math.sin(u1) * (rad + thick * taper1), y1o = y1i + thick * taper1 * 0.5f;
            b.vertex(m, cx + x0i * ct - y0i * st, cy + x0i * st + y0i * ct, cz).color(r1, g1, b1, a).endVertex();
            b.vertex(m, cx + x0o * ct - y0o * st, cy + x0o * st + y0o * ct, cz + 0.04f).color(r2, g2, b2, a).endVertex();
            b.vertex(m, cx + x1o * ct - y1o * st, cy + x1o * st + y1o * ct, cz + 0.04f).color(r2, g2, b2, a).endVertex();
            b.vertex(m, cx + x1i * ct - y1i * st, cy + x1i * st + y1i * ct, cz).color(r1, g1, b1, a).endVertex();
        }
    }
}
