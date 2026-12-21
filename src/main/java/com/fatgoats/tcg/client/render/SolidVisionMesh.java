package com.fatgoats.tcg.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/**
 * Smooth-shaded procedural 3D mesh primitive library for Yu-Gi-Oh!-style Solid-Vision card summons!
 * Uses real curved UV-tessellated ellipsoids, tapered cylinders, cones, torus halos & curved blades
 * with smooth analytical vertex normals — NOT blocky Minecraft cubes!
 */
public final class SolidVisionMesh {
    private static final int OV = OverlayTexture.NO_OVERLAY;

    private static void emit(VertexConsumer vc, Matrix4f m, Matrix3f n,
                             float x, float y, float z, float nx, float ny, float nz,
                             int r, int g, int b, int a, int light) {
        vc.vertex(m, x, y, z).color(r, g, b, a).uv(0.5f, 0.5f)
                .overlayCoords(OV).uv2(light).normal(n, nx, ny, nz).endVertex();
    }

    /** Smooth-shaded ellipsoid centered at (cx, cy, cz) with radii (rx, ry, rz). */
    public static void ellipsoid(VertexConsumer vc, PoseStack pose,
                                 float cx, float cy, float cz, float rx, float ry, float rz,
                                 int stacks, int slices, int rgb, int alpha, int light) {
        int r = (rgb >> 16) & 255, g = (rgb >> 8) & 255, b = rgb & 255;
        PoseStack.Pose p = pose.last();
        Matrix4f m = p.pose();
        Matrix3f n = p.normal();
        for (int i = 0; i < stacks; i++) {
            float v0 = (float) Math.PI * i / stacks;
            float v1 = (float) Math.PI * (i + 1) / stacks;
            float sv0 = Mth.sin(v0), cv0 = Mth.cos(v0);
            float sv1 = Mth.sin(v1), cv1 = Mth.cos(v1);
            for (int j = 0; j < slices; j++) {
                float u0 = (float) (Math.PI * 2.0) * j / slices;
                float u1 = (float) (Math.PI * 2.0) * (j + 1) / slices;
                float cu0 = Mth.cos(u0), su0 = Mth.sin(u0);
                float cu1 = Mth.cos(u1), su1 = Mth.sin(u1);

                float nx00 = sv0 * cu0, ny00 = cv0, nz00 = sv0 * su0;
                float nx01 = sv0 * cu1, ny01 = cv0, nz01 = sv0 * su1;
                float nx11 = sv1 * cu1, ny11 = cv1, nz11 = sv1 * su1;
                float nx10 = sv1 * cu0, ny10 = cv1, nz10 = sv1 * su0;

                // Subtle rim-shading tint across top vs underside so curves read clearly at full-bright!
                float s0 = 0.78f + 0.22f * ny00;
                float s1 = 0.78f + 0.22f * ny10;
                int r0 = (int) (r * s0), g0 = (int) (g * s0), b0 = (int) (b * s0);
                int r1 = (int) (r * s1), g1 = (int) (g * s1), b1 = (int) (b * s1);

                emit(vc, m, n, cx + nx00 * rx, cy + ny00 * ry, cz + nz00 * rz, nx00, ny00, nz00, r0, g0, b0, alpha, light);
                emit(vc, m, n, cx + nx10 * rx, cy + ny10 * ry, cz + nz10 * rz, nx10, ny10, nz10, r1, g1, b1, alpha, light);
                emit(vc, m, n, cx + nx11 * rx, cy + ny11 * ry, cz + nz11 * rz, nx11, ny11, nz11, r1, g1, b1, alpha, light);
                emit(vc, m, n, cx + nx01 * rx, cy + ny01 * ry, cz + nz01 * rz, nx01, ny01, nz01, r0, g0, b0, alpha, light);
            }
        }
    }

    /** Smooth-shaded tapered vertical cylinder from y0 (radius r0) to y1 (radius r1). */
    public static void cylinder(VertexConsumer vc, PoseStack pose,
                                float y0, float y1, float r0, float r1, int slices,
                                int rgb, int alpha, int light) {
        int r = (rgb >> 16) & 255, g = (rgb >> 8) & 255, b = rgb & 255;
        PoseStack.Pose p = pose.last();
        Matrix4f m = p.pose();
        Matrix3f n = p.normal();
        for (int j = 0; j < slices; j++) {
            float u0 = (float) (Math.PI * 2.0) * j / slices;
            float u1 = (float) (Math.PI * 2.0) * (j + 1) / slices;
            float c0 = Mth.cos(u0), s0 = Mth.sin(u0);
            float c1 = Mth.cos(u1), s1 = Mth.sin(u1);
            float lit = 0.80f + 0.20f * ((c0 + s0) * 0.5f + 0.5f);
            int lr = Math.min(255, (int) (r * lit));
            int lg = Math.min(255, (int) (g * lit));
            int lb = Math.min(255, (int) (b * lit));

            emit(vc, m, n, c0 * r0, y0, s0 * r0, c0, 0f, s0, lr, lg, lb, alpha, light);
            emit(vc, m, n, c0 * r1, y1, s0 * r1, c0, 0f, s0, lr, lg, lb, alpha, light);
            emit(vc, m, n, c1 * r1, y1, s1 * r1, c1, 0f, s1, lr, lg, lb, alpha, light);
            emit(vc, m, n, c1 * r0, y0, s1 * r0, c1, 0f, s1, lr, lg, lb, alpha, light);
        }
    }

    /** Smooth-shaded cone from base (y0, radius r0) to tip (y1, radius 0). */
    public static void cone(VertexConsumer vc, PoseStack pose,
                            float y0, float y1, float r0, int slices,
                            int rgb, int alpha, int light) {
        cylinder(vc, pose, y0, y1, r0, 0.002f, slices, rgb, alpha, light);
    }

    /** Smooth horizontal torus ring (halo, Ki aura, magic seal, Truth-Seeking orbit, crown base). */
    public static void torusXZ(VertexConsumer vc, PoseStack pose,
                               float cy, float majorR, float minorR, int segs, int tubeSegs,
                               int rgb, int alpha, int light) {
        int r = (rgb >> 16) & 255, g = (rgb >> 8) & 255, b = rgb & 255;
        PoseStack.Pose p = pose.last();
        Matrix4f m = p.pose();
        Matrix3f n = p.normal();
        for (int i = 0; i < segs; i++) {
            float u0 = (float) (Math.PI * 2.0) * i / segs;
            float u1 = (float) (Math.PI * 2.0) * (i + 1) / segs;
            float cu0 = Mth.cos(u0), su0 = Mth.sin(u0);
            float cu1 = Mth.cos(u1), su1 = Mth.sin(u1);
            for (int j = 0; j < tubeSegs; j++) {
                float v0 = (float) (Math.PI * 2.0) * j / tubeSegs;
                float v1 = (float) (Math.PI * 2.0) * (j + 1) / tubeSegs;
                float cv0 = Mth.cos(v0), sv0 = Mth.sin(v0);
                float cv1 = Mth.cos(v1), sv1 = Mth.sin(v1);

                float x00 = (majorR + minorR * cv0) * cu0, y00 = cy + minorR * sv0, z00 = (majorR + minorR * cv0) * su0;
                float x10 = (majorR + minorR * cv0) * cu1, y10 = cy + minorR * sv0, z10 = (majorR + minorR * cv0) * su1;
                float x11 = (majorR + minorR * cv1) * cu1, y11 = cy + minorR * sv1, z11 = (majorR + minorR * cv1) * su1;
                float x01 = (majorR + minorR * cv1) * cu0, y01 = cy + minorR * sv1, z01 = (majorR + minorR * cv1) * su0;

                emit(vc, m, n, x00, y00, z00, cv0 * cu0, sv0, cv0 * su0, r, g, b, alpha, light);
                emit(vc, m, n, x10, y10, z10, cv0 * cu1, sv0, cv0 * su1, r, g, b, alpha, light);
                emit(vc, m, n, x11, y11, z11, cv1 * cu1, sv1, cv1 * su1, r, g, b, alpha, light);
                emit(vc, m, n, x01, y01, z01, cv1 * cu0, sv1, cv1 * su0, r, g, b, alpha, light);
            }
        }
    }

    /** Smooth curved wing/cape/ribbon quad panel (double-sided). */
    public static void wingPanel(VertexConsumer vc, PoseStack pose,
                                 float x1, float y1, float z1, float x2, float y2, float z2,
                                 float x3, float y3, float z3, float x4, float y4, float z4,
                                 int rgb, int alpha, int light) {
        int r = (rgb >> 16) & 255, g = (rgb >> 8) & 255, b = rgb & 255;
        PoseStack.Pose p = pose.last();
        Matrix4f m = p.pose();
        Matrix3f n = p.normal();
        emit(vc, m, n, x1, y1, z1, 0f, 0f, 1f, r, g, b, alpha, light);
        emit(vc, m, n, x2, y2, z2, 0f, 0f, 1f, r, g, b, alpha, light);
        emit(vc, m, n, x3, y3, z3, 0f, 0f, 1f, r, g, b, alpha, light);
        emit(vc, m, n, x4, y4, z4, 0f, 0f, 1f, r, g, b, alpha, light);
        // Back face so wings & capes read crisply from BOTH sides of the duel table!
        emit(vc, m, n, x4, y4, z4, 0f, 0f, -1f, (int) (r * 0.85f), (int) (g * 0.85f), (int) (b * 0.85f), alpha, light);
        emit(vc, m, n, x3, y3, z3, 0f, 0f, -1f, (int) (r * 0.85f), (int) (g * 0.85f), (int) (b * 0.85f), alpha, light);
        emit(vc, m, n, x2, y2, z2, 0f, 0f, -1f, (int) (r * 0.85f), (int) (g * 0.85f), (int) (b * 0.85f), alpha, light);
        emit(vc, m, n, x1, y1, z1, 0f, 0f, -1f, (int) (r * 0.85f), (int) (g * 0.85f), (int) (b * 0.85f), alpha, light);
    }

    /** Smooth energy beam stretching along +Z from (0,0,0) to (0,0,length). */
    public static void energyBeamZ(VertexConsumer vc, PoseStack pose,
                                   float length, float rStart, float rEnd, int rgb, int alpha, int light) {
        pose.pushPose();
        pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees(90f));
        cylinder(vc, pose, 0f, length, rStart, rEnd, 10, rgb, alpha, light);
        pose.popPose();
    }

    private SolidVisionMesh() {}
}
