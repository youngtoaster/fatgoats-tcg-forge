package com.fatgoats.tcg.client;

/** Levels are linear gains, before the user's Records and Ambient sliders. */
public final class DuelArenaAudio {
    public static boolean musicEnabled = true;
    public static boolean crowdEnabled = true;
    // The reaction is 56 ticks long. Leave a short quiet interval between cheers.
    private static final int GAP = 64;
    private int remaining;

    public void tick() {
        if (remaining > 0) remaining--;
    }

    public void reset() { remaining = 0; }

    public static float distanceGain(double distance) {
        return (float)Math.min(1, Math.max(0, (24 - distance) / 10));
    }

    public float score(boolean live, boolean clutch) {
        if (!musicEnabled) return 0;
        float level = !live ? .09f : clutch ? .30f : .24f;
        return remaining > 24 ? level * .68f : level;
    }

    public float stands(boolean live) {
        if (!musicEnabled || !crowdEnabled) return 0;
        return remaining > 24 ? .065f : live ? .16f : .095f;
    }

    /** Tracking snapshots, repeated packets and the final blow cannot start an extra cheer.
     * The final blow has a dedicated cue when the match ends. */
    public static boolean reaction(int previous, int next, int kind, int lpA, int lpB) {
        return previous > 0 && next > previous && (kind == 3 || kind == 4) && lpA > 0 && lpB > 0;
    }

    public float cheer(boolean finale, boolean playing, double distance) {
        float gain = distanceGain(distance);
        if (!musicEnabled || !crowdEnabled || playing || remaining > 0 || gain <= 0) return 0;
        remaining = GAP;
        return gain * (finale ? .36f : .29f);
    }
}
