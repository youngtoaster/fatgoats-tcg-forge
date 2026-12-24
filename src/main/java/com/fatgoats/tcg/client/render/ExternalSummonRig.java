package com.fatgoats.tcg.client.render;

import java.util.Map;

/**
 * Smooth continuous anatomical auto-rigging and per-card animation choreography
 * for static textured GLB summon meshes. Uses C1 smoothstep weights so meshes bend
 * cleanly with zero tearing, grounded feet/couches, independent head/arm/wing/cape
 * motion, and distinct multi-stage attack motions for every GLB card.
 */
final class ExternalSummonRig {
    enum Archetype { FIGHTER, FLYER, SEATED }

    enum MoveStyle {
        FLAME_SLASH,    // toaster_brave_knight
        MAGMA_PUNCH,    // aaron
        RAINBOW_DIVE,   // camila
        FROG_SURGE,     // donovan
        SMOKE_BLAST,    // high_on_stealth
        BLOCK_SLAM,     // jacob_block_survivor
        MENORAH_WAVE,   // jacob_the_celebrant
        MARTINI_SPLASH, // lord_toaster_bedroom_vigilante
        COUCH_PULSE,    // mikey_bear
        SHOTGUN_BLAST,  // nickolas
        WIND_SPIN,      // stealth_lee_clan
        ROYAL_DECREE,   // toaster
        CRUMB_VORTEX,   // toaster_paper_bag_vigilante
        DUEL_BOLT,      // yungdueler
        DUEL_BURST      // yungdueler_new_kid
    }

    static final class Profile {
        final Archetype archetype;
        final MoveStyle move;
        final int colorA, colorB;
        final float torsoBaseY, shoulderY, headBaseY, armSplitX, capeZ, wingSpan;
        final float breathSpeed, breathAmp, swayAmp, lungeDist, slashYaw, bodyPitch;

        Profile(Archetype archetype, MoveStyle move, int colorA, int colorB,
                float torsoBaseY, float shoulderY, float headBaseY,
                float armSplitX, float capeZ, float wingSpan,
                float breathSpeed, float breathAmp, float swayAmp,
                float lungeDist, float slashYaw, float bodyPitch) {
            this.archetype = archetype;
            this.move = move;
            this.colorA = colorA;
            this.colorB = colorB;
            this.torsoBaseY = torsoBaseY;
            this.shoulderY = shoulderY;
            this.headBaseY = headBaseY;
            this.armSplitX = armSplitX;
            this.capeZ = capeZ;
            this.wingSpan = wingSpan;
            this.breathSpeed = breathSpeed;
            this.breathAmp = breathAmp;
            this.swayAmp = swayAmp;
            this.lungeDist = lungeDist;
            this.slashYaw = slashYaw;
            this.bodyPitch = bodyPitch;
        }
    }

    /** Individualized rig & attack tuning for all 15 real GLB summon models. */
    private static final Map<String, Profile> PROFILES = Map.ofEntries(
            Map.entry("toaster_brave_knight", new Profile(
                    Archetype.FIGHTER, MoveStyle.FLAME_SLASH, 0xFF6A10, 0xFFDC42,
                    0.34f, 0.96f, 1.06f, 0.22f, -0.06f, 0f,
                    2.1f, 0.024f, 3.0f, 0.48f, 34f, 18f)),
            Map.entry("aaron", new Profile(
                    Archetype.FIGHTER, MoveStyle.MAGMA_PUNCH, 0xFF3E0A, 0xFFC632,
                    0.38f, 0.98f, 1.08f, 0.20f, -0.10f, 0f,
                    2.6f, 0.026f, 3.5f, 0.56f, 40f, 20f)),
            Map.entry("camila", new Profile(
                    Archetype.FLYER, MoveStyle.RAINBOW_DIVE, 0xFF62C8, 0x58E8FF,
                    0.30f, 0.94f, 1.08f, 0.24f, -0.06f, 0.26f,
                    3.0f, 0.030f, 4.0f, 0.44f, 18f, 24f)),
            Map.entry("donovan", new Profile(
                    Archetype.FIGHTER, MoveStyle.FROG_SURGE, 0x4CE86A, 0xFFE052,
                    0.34f, 0.98f, 1.12f, 0.18f, -0.08f, 0f,
                    2.0f, 0.022f, 2.6f, 0.30f, 16f, 12f)),
            Map.entry("high_on_stealth", new Profile(
                    Archetype.SEATED, MoveStyle.SMOKE_BLAST, 0x5EFF8C, 0xC8FFE0,
                    0.40f, 0.80f, 0.90f, 0.18f, -0.14f, 0f,
                    1.7f, 0.020f, 2.2f, 0.22f, 12f, 16f)),
            Map.entry("jacob_block_survivor", new Profile(
                    Archetype.FIGHTER, MoveStyle.BLOCK_SLAM, 0x48F0E4, 0xA87038,
                    0.36f, 0.94f, 1.04f, 0.18f, -0.08f, 0f,
                    2.3f, 0.024f, 3.0f, 0.42f, 24f, 22f)),
            Map.entry("jacob_the_celebrant", new Profile(
                    Archetype.FIGHTER, MoveStyle.MENORAH_WAVE, 0xFFD84A, 0x62C8FF,
                    0.36f, 1.00f, 1.14f, 0.16f, -0.08f, 0f,
                    2.2f, 0.020f, 2.8f, 0.28f, 14f, 10f)),
            Map.entry("lord_toaster_bedroom_vigilante", new Profile(
                    Archetype.SEATED, MoveStyle.MARTINI_SPLASH, 0xFF4262, 0xFFD452,
                    0.36f, 0.68f, 0.78f, 0.16f, -0.16f, 0f,
                    1.8f, 0.018f, 2.4f, 0.20f, 14f, 14f)),
            Map.entry("mikey_bear", new Profile(
                    Archetype.SEATED, MoveStyle.COUCH_PULSE, 0x40DCFF, 0xFFD038,
                    0.36f, 0.74f, 0.84f, 0.20f, -0.14f, 0f,
                    1.9f, 0.020f, 2.2f, 0.22f, 10f, 14f)),
            Map.entry("nickolas", new Profile(
                    Archetype.FIGHTER, MoveStyle.SHOTGUN_BLAST, 0xFF9E2C, 0xFFF2B0,
                    0.36f, 0.96f, 1.10f, 0.18f, -0.08f, 0f,
                    2.0f, 0.018f, 2.2f, 0.22f, 18f, 8f)),
            Map.entry("stealth_lee_clan", new Profile(
                    Archetype.FIGHTER, MoveStyle.WIND_SPIN, 0x4EFF78, 0xD4FFE4,
                    0.32f, 0.94f, 1.08f, 0.20f, -0.08f, 0f,
                    2.8f, 0.026f, 4.0f, 0.56f, 36f, 22f)),
            Map.entry("toaster", new Profile(
                    Archetype.FIGHTER, MoveStyle.ROYAL_DECREE, 0xFFD23A, 0xFF6030,
                    0.36f, 0.98f, 1.12f, 0.20f, -0.10f, 0f,
                    2.1f, 0.022f, 3.0f, 0.34f, 20f, 12f)),
            Map.entry("toaster_paper_bag_vigilante", new Profile(
                    Archetype.FIGHTER, MoveStyle.CRUMB_VORTEX, 0xFFCC42, 0xE89828,
                    0.34f, 0.94f, 1.06f, 0.18f, -0.08f, 0f,
                    2.5f, 0.024f, 3.8f, 0.42f, 28f, 16f)),
            Map.entry("yungdueler", new Profile(
                    Archetype.FIGHTER, MoveStyle.DUEL_BOLT, 0xB858FF, 0xFFE052,
                    0.36f, 0.94f, 1.08f, 0.18f, -0.10f, 0f,
                    2.2f, 0.022f, 2.8f, 0.32f, 22f, 12f)),
            Map.entry("yungdueler_new_kid", new Profile(
                    Archetype.FIGHTER, MoveStyle.DUEL_BURST, 0x42BFFF, 0xFF4258,
                    0.32f, 0.84f, 0.96f, 0.18f, -0.06f, 0f,
                    2.4f, 0.024f, 3.2f, 0.34f, 20f, 14f))
    );

    private static final Profile DEFAULT_PROFILE = new Profile(
            Archetype.FIGHTER, MoveStyle.FLAME_SLASH, 0xFFD040, 0xFFFFFF,
            0.34f, 0.94f, 1.08f, 0.20f, -0.08f, 0f,
            2.2f, 0.022f, 2.8f, 0.38f, 22f, 14f);

    static Profile profileFor(String cardId) {
        return PROFILES.getOrDefault(cardId, DEFAULT_PROFILE);
    }

    /** Precomputed smooth vertex skinning weights for a single GLB mesh. */
    static final class Weights {
        final float[] torso, head, armR, armL, back, wing;
        final float centerX, shoulderPivotX, maxH;

        Weights(Profile p, float[] vx, float[] vy, float[] vz) {
            int n = vx.length;
            torso = new float[n];
            head = new float[n];
            armR = new float[n];
            armL = new float[n];
            back = new float[n];
            wing = new float[n];

            float minX = 1e9f, maxX = -1e9f, maxY = 0f;
            for (int i = 0; i < n; i++) {
                if (vx[i] < minX) minX = vx[i];
                if (vx[i] > maxX) maxX = vx[i];
                if (vy[i] > maxY) maxY = vy[i];
            }
            centerX = (minX + maxX) * 0.5f;
            shoulderPivotX = Math.max(0.14f, p.armSplitX * 0.85f);
            maxH = Math.max(0.5f, maxY);

            for (int i = 0; i < n; i++) {
                float x = vx[i] - centerX;
                float y = vy[i];
                float z = vz[i];

                // Seated meshes keep the couch/bed solidly anchored in place.
                float seatedFade = (p.archetype == Archetype.SEATED)
                        ? smooth(-0.22f, 0.02f, z)
                        : 1.0f;

                float wt = smooth(p.torsoBaseY - 0.14f, p.torsoBaseY + 0.18f, y) * seatedFade;
                torso[i] = wt;

                // Head zone floats above shoulders and near center axis.
                float headMaskX = 1.0f - smooth(0.20f, 0.42f, Math.abs(x));
                head[i] = smooth(p.headBaseY - 0.12f, p.headBaseY + 0.14f, y) * headMaskX * seatedFade;

                // Right & Left arms (softly feathered from shoulders outward, avoiding knees/feet).
                float armBandY = smooth(p.torsoBaseY + 0.06f, p.shoulderY - 0.14f, y) * seatedFade;
                armR[i] = smooth(-p.armSplitX + 0.06f, -p.armSplitX - 0.18f, x) * armBandY;
                armL[i] = smooth(p.armSplitX - 0.06f, p.armSplitX + 0.18f, x) * armBandY;

                // Back trailing cloth / cape / cloak / hair / energy ribbons.
                float backZ = smooth(p.capeZ + 0.06f, p.capeZ - 0.18f, z);
                back[i] = backZ * smooth(0.10f, 0.35f, y) * (p.archetype == Archetype.SEATED ? 0.35f * seatedFade : 1.0f);

                // Wing flap region (flyer archetype, outer span behind shoulder plane).
                if (p.archetype == Archetype.FLYER && p.wingSpan > 0.01f) {
                    float span = smooth(p.wingSpan - 0.06f, p.wingSpan + 0.24f, Math.abs(x));
                    float wingY = smooth(0.42f, 0.65f, y);
                    float wingZ = smooth(0.08f, -0.08f, z);
                    wing[i] = span * wingY * wingZ;
                }
            }
        }
    }

    /**
     * Evaluates the rigged vertex positions for the current animation frame.
     * Writes directly into pre-allocated {@code outX/outY/outZ} with zero heap allocations.
     */
    static void poseVertices(Profile p, Weights w,
                             float[] vx, float[] vy, float[] vz,
                             float[] outX, float[] outY, float[] outZ,
                             float time, float attack, float recoil, boolean defending) {
        final float RAD = (float) (Math.PI / 180.0);
        float wind = (float) Math.sin(Math.PI * Math.min(1.0, Math.max(0.0, attack / 0.31)));
        float strike = ease((attack - 0.16f) / 0.24f) * (1f - ease((attack - 0.49f) / 0.50f));
        float hit = Math.min(1f, Math.max(0f, recoil));
        float guard = defending ? 1f : 0f;

        // Idle oscillators
        float bWave = (float) Math.sin(time * p.breathSpeed);
        float sWave = (float) Math.sin(time * (p.breathSpeed * 0.65f));
        float hWave = (float) Math.sin(time * (p.breathSpeed * 0.48f) + 0.7f);

        // Torso twist / pitch / breathing expansion
        float torsoScale = 1.0f + bWave * 0.016f + strike * 0.025f;
        float torsoYaw = (sWave * p.swayAmp + strike * p.slashYaw * 0.55f - wind * p.slashYaw * 0.45f) * RAD;
        float torsoPitch = (bWave * 1.4f + strike * p.bodyPitch * 0.65f - wind * 10f - hit * 18f + guard * 7f) * RAD;
        float tySin = (float) Math.sin(torsoYaw), tyCos = (float) Math.cos(torsoYaw);
        float tpSin = (float) Math.sin(torsoPitch), tpCos = (float) Math.cos(torsoPitch);

        // Independent head look-around & anticipation nod
        float headYaw = (hWave * 7.5f - strike * 10f + wind * 8f) * RAD;
        float headPitch = ((float) Math.sin(time * p.breathSpeed * 0.8f) * 3.5f - strike * 8f - hit * 14f) * RAD;
        float hySin = (float) Math.sin(headYaw), hyCos = (float) Math.cos(headYaw);
        float hpSin = (float) Math.sin(headPitch), hpCos = (float) Math.cos(headPitch);

        // Right arm (primary weapon / punch / cast)
        float rArmPitch = (bWave * 4.5f - wind * 46f + strike * 58f + guard * 18f) * RAD;
        float rArmRoll = (sWave * 3.2f + wind * 18f - strike * 26f) * RAD;
        float rpSin = (float) Math.sin(rArmPitch), rpCos = (float) Math.cos(rArmPitch);
        float rrSin = (float) Math.sin(rArmRoll), rrCos = (float) Math.cos(rArmRoll);

        // Left arm (guard / shield / Duel Disk / counterbalance)
        float lArmPitch = (-bWave * 4.0f + wind * 16f - strike * 22f + guard * 42f) * RAD;
        float lArmRoll = (-sWave * 3.0f - guard * 16f + strike * 12f) * RAD;
        float lpSin = (float) Math.sin(lArmPitch), lpCos = (float) Math.cos(lArmPitch);
        float lrSin = (float) Math.sin(lArmRoll), lrCos = (float) Math.cos(lArmRoll);

        // Move-specific weapon flair
        float rThrustZ = switch (p.move) {
            case MAGMA_PUNCH, WIND_SPIN, DUEL_BOLT, DUEL_BURST -> strike * 0.24f - wind * 0.12f;
            case SHOTGUN_BLAST -> -strike * 0.14f; // crisp recoil kickback
            default -> strike * 0.12f - wind * 0.06f;
        };
        float lThrustZ = switch (p.move) {
            case DUEL_BOLT, DUEL_BURST -> strike * 0.20f + guard * 0.10f;
            case MARTINI_SPLASH, COUCH_PULSE, SMOKE_BLAST -> strike * 0.12f;
            default -> guard * 0.12f;
        };

        // Wing flap wave for flyers (camila)
        float wingFreq = 6.5f + strike * 6.5f;
        float wingAngle = (float) Math.sin(time * wingFreq) * (20f + strike * 14f) * RAD;

        // Cape / cloth flutter phase & amplitude
        float capeAmp = (0.018f + strike * 0.055f + wind * 0.025f + hit * 0.030f);
        float capeSpeed = 4.2f + strike * 6.0f;

        boolean groundLock = (p.archetype != Archetype.FLYER);
        float pivotX = w.shoulderPivotX;
        float shY = p.shoulderY;
        float tbY = p.torsoBaseY;
        float hbY = p.headBaseY;
        float cx0 = w.centerX;

        int n = vx.length;
        for (int i = 0; i < n; i++) {
            float x = vx[i];
            float y = vy[i];
            float z = vz[i];

            float wt = w.torso[i];
            float wh = w.head[i];
            float wr = w.armR[i];
            float wl = w.armL[i];
            float wb = w.back[i];
            float ww = w.wing[i];

            float dx = 0f, dy = 0f, dz = 0f;

            // 1. Torso breathe + twist + pitch around (cx0, tbY, 0)
            if (wt > 0.001f) {
                float lx = (x - cx0) * torsoScale;
                float ly = y - tbY;
                float lz = z * torsoScale;
                // pitch X
                float py = ly * tpCos - lz * tpSin;
                float pz = ly * tpSin + lz * tpCos;
                // yaw Y
                float rx = lx * tyCos + pz * tySin;
                float rz = -lx * tySin + pz * tyCos;
                dx += (rx + cx0 - x) * wt;
                dy += (py + tbY - y + bWave * p.breathAmp) * wt;
                dz += (rz - z) * wt;
            }

            // 2. Head look-around yaw + nod around (cx0, hbY, 0)
            if (wh > 0.001f) {
                float lx = x - cx0;
                float ly = y - hbY;
                float lz = z;
                float py = ly * hpCos - lz * hpSin;
                float pz = ly * hpSin + lz * hpCos;
                float rx = lx * hyCos + pz * hySin;
                float rz = -lx * hySin + pz * hyCos;
                dx += (rx + cx0 - x) * wh;
                dy += (py + hbY - y) * wh;
                dz += (rz - z) * wh;
            }

            // 3. Right arm (x < 0) around (-pivotX, shY, 0)
            if (wr > 0.001f) {
                float lx = x - (cx0 - pivotX);
                float ly = y - shY;
                float lz = z;
                // roll Z
                float rx = lx * rrCos - ly * rrSin;
                float ry = lx * rrSin + ly * rrCos;
                // pitch X
                float py = ry * rpCos - lz * rpSin;
                float pz = ry * rpSin + lz * rpCos;
                dx += (rx + (cx0 - pivotX) - x) * wr;
                dy += (py + shY - y) * wr;
                dz += (pz - z + rThrustZ) * wr;
            }

            // 4. Left arm (x > 0) around (+pivotX, shY, 0)
            if (wl > 0.001f) {
                float lx = x - (cx0 + pivotX);
                float ly = y - shY;
                float lz = z;
                float rx = lx * lrCos - ly * lrSin;
                float ry = lx * lrSin + ly * lrCos;
                float py = ry * lpCos - lz * lpSin;
                float pz = ry * lpSin + lz * lpCos;
                dx += (rx + (cx0 + pivotX) - x) * wl;
                dy += (py + shY - y) * wl;
                dz += (pz - z + lThrustZ) * wl;
            }

            // 5. Cape / cloak / ribbon / hair traveling wave flutter
            if (wb > 0.001f) {
                float phase = y * 4.5f + Math.abs(x - cx0) * 3.8f - time * capeSpeed;
                float flutter = (float) Math.sin(phase) * capeAmp;
                float swayB = (float) Math.cos(phase * 0.7f) * capeAmp * 0.45f;
                dx += swayB * wb;
                dz += (flutter - strike * 0.07f) * wb;
            }

            // 6. Butterfly wing flap hinge along back (camila)
            if (ww > 0.001f) {
                float side = x >= cx0 ? 1f : -1f;
                float ax = Math.abs(x - cx0) - (p.wingSpan * 0.55f);
                if (ax > 0f) {
                    float wa = wingAngle * (0.7f + 0.35f * ax);
                    float wSin = (float) Math.sin(wa), wCos = (float) Math.cos(wa);
                    float wz = z + 0.08f;
                    float nx = ax * wCos - wz * wSin;
                    float nz = ax * wSin + wz * wCos;
                    dx += (side * (nx + p.wingSpan * 0.55f) + cx0 - x) * ww;
                    dz += (nz - 0.08f - z) * ww;
                    dy += (float) Math.sin(time * wingFreq) * 0.03f * ax * ww;
                }
            }

            float ox = x + dx;
            float oy = y + dy;
            float oz = z + dz;
            if (groundLock && oy < 0.0f) oy = 0.0f;
            outX[i] = ox;
            outY[i] = oy;
            outZ[i] = oz;
        }
    }

    static float ease(float f) {
        float c = Math.max(0f, Math.min(1f, f));
        return c * c * (3f - 2f * c);
    }

    private static float smooth(float e0, float e1, float x) {
        float t = Math.max(0f, Math.min(1f, (x - e0) / (e1 - e0)));
        return t * t * (3f - 2f * t);
    }

    private ExternalSummonRig() {}
}
